package app.groove.gtg.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import app.groove.gtg.data.GtgStorage
import app.groove.gtg.model.AchievementItem
import app.groove.gtg.model.AdjustmentResult
import app.groove.gtg.model.DailyQuestEntry
import app.groove.gtg.model.DailySessionLog
import app.groove.gtg.model.Exercise
import app.groove.gtg.model.ExerciseCategory
import app.groove.gtg.model.ExerciseUnit
import app.groove.gtg.model.HunterEngine
import app.groove.gtg.model.HunterState
import app.groove.gtg.model.ProgressionSpeed
import app.groove.gtg.model.SessionFeeling
import app.groove.gtg.model.TargetRecord
import app.groove.gtg.model.WeightEntry
import app.groove.gtg.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.time.LocalDate

data class LevelUpNotice(
    val newLevel: Int,
    val rankLabel: String,
    val title: String
)

class GtgViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = GtgStorage(application)

    private val _state = MutableStateFlow(storage.load())
    val state: StateFlow<HunterState> = _state.asStateFlow()

    private val _levelUpNotice = MutableStateFlow<LevelUpNotice?>(null)
    val levelUpNotice: StateFlow<LevelUpNotice?> = _levelUpNotice.asStateFlow()

    private val _achievementNotice = MutableStateFlow<AchievementItem?>(null)
    val achievementNotice: StateFlow<AchievementItem?> = _achievementNotice.asStateFlow()

    init {
        val current = _state.value
        if (current.remindersEnabled) {
            ReminderScheduler.scheduleDailyReminder(
                application,
                current.reminderHour,
                current.reminderMinute
            )
        }
        // Silently sync any already-unlocked achievements from prior versions
        val (claimedState, _) = HunterEngine.claimNewAchievements(current, LocalDate.now().toEpochDay())
        if (claimedState != current) {
            _state.value = claimedState
            storage.save(claimedState)
        }
    }

    fun dismissLevelUpNotice() {
        _levelUpNotice.value = null
    }

    fun dismissAchievementNotice() {
        _achievementNotice.value = null
    }

    private fun commit(updated: HunterState, exportCsv: Boolean = false, checkAchievements: Boolean = false) {
        val today = LocalDate.now().toEpochDay()
        val oldRank = HunterEngine.rankInfo(_state.value.totalXp)

        var finalState = updated
        if (checkAchievements) {
            val (withBadges, newlyUnlocked) = HunterEngine.claimNewAchievements(finalState, today)
            finalState = withBadges
            if (newlyUnlocked.isNotEmpty()) {
                _achievementNotice.value = newlyUnlocked.first()
            }
        }

        val newRank = HunterEngine.rankInfo(finalState.totalXp)
        if (exportCsv && finalState.autoSaveCsv) {
            val file = storage.writeAutoCsv(finalState)
            if (file != null) {
                finalState = finalState.copy(lastCsvExportMillis = System.currentTimeMillis())
            }
        }

        _state.value = finalState
        storage.save(finalState)

        if (newRank.level > oldRank.level) {
            _levelUpNotice.value = LevelUpNotice(
                newLevel = newRank.level,
                rankLabel = newRank.rankLabel,
                title = newRank.title
            )
        }
    }

    fun toggleQuestItem(exercise: Exercise): Boolean {
        val today = LocalDate.now().toEpochDay()
        val current = _state.value
        val existing = current.questEntries.find {
            it.epochDay == today && it.exerciseId == exercise.id
        }
        val markDone = !(existing?.isDone ?: false)
        return updateQuestProgress(
            exercise = exercise,
            completedValue = if (markDone) exercise.dailyTarget else 0,
            isDone = markDone,
            feeling = existing?.feeling
        )
    }

    fun updateQuestProgress(
        exercise: Exercise,
        completedValue: Int,
        isDone: Boolean,
        feeling: SessionFeeling? = null
    ): Boolean {
        val today = LocalDate.now().toEpochDay()
        val current = _state.value
        val existing = current.questEntries.find {
            it.epochDay == today && it.exerciseId == exercise.id
        }
        val wasDone = existing?.isDone ?: false
        val wasClearedAll = current.dailySessions.find { it.epochDay == today }?.clearedAll ?: false

        val updatedEntry = DailyQuestEntry(
            epochDay = today,
            exerciseId = exercise.id,
            completedValue = completedValue.coerceAtLeast(0),
            targetAtTime = exercise.dailyTarget,
            isDone = isDone,
            timestampMillis = System.currentTimeMillis(),
            feeling = existing?.feeling,
            calibrated = existing?.calibrated ?: false
        )
        val nextEntries = current.questEntries
            .filterNot { it.epochDay == today && it.exerciseId == exercise.id } + updatedEntry

        val doneCount = nextEntries.count { it.epochDay == today && it.isDone }
        val totalCount = current.exercises.size
        val nowClearedAll = totalCount > 0 && doneCount >= totalCount

        var xpDelta = 0
        if (isDone && !wasDone) xpDelta += HunterEngine.XP_PER_EXERCISE
        if (!isDone && wasDone) xpDelta -= HunterEngine.XP_PER_EXERCISE
        if (nowClearedAll && !wasClearedAll) xpDelta += HunterEngine.XP_QUEST_CLEAR_BONUS
        if (!nowClearedAll && wasClearedAll) xpDelta -= HunterEngine.XP_QUEST_CLEAR_BONUS

        val existingSession = current.dailySessions.find { it.epochDay == today }
        val updatedSession = DailySessionLog(
            epochDay = today,
            completedCount = doneCount,
            totalCount = totalCount,
            clearedAll = nowClearedAll,
            feeling = existingSession?.feeling,
            adjustmentSummary = existingSession?.adjustmentSummary,
            xpEarned = ((existingSession?.xpEarned ?: 0) + xpDelta).coerceAtLeast(0)
        )
        val nextSessions = current.dailySessions
            .filterNot { it.epochDay == today } + updatedSession

        var nextState = current.copy(
            questEntries = nextEntries,
            dailySessions = nextSessions.sortedBy { it.epochDay },
            totalXp = (current.totalXp + xpDelta).coerceAtLeast(0)
        )

        if (feeling != null) {
            val (calibratedState, _) = HunterEngine.applyExerciseFeedback(
                state = nextState,
                exerciseId = exercise.id,
                todayEpochDay = today,
                feeling = feeling
            )
            nextState = calibratedState
        }

        commit(nextState, exportCsv = true, checkAchievements = true)
        return nowClearedAll && !wasClearedAll
    }

    fun submitExerciseFeedback(exerciseId: String, feeling: SessionFeeling): AdjustmentResult? {
        val today = LocalDate.now().toEpochDay()
        val (nextState, result) = HunterEngine.applyExerciseFeedback(
            state = _state.value,
            exerciseId = exerciseId,
            todayEpochDay = today,
            feeling = feeling
        )
        if (result != null) {
            commit(nextState, exportCsv = true, checkAchievements = true)
        }
        return result
    }

    fun submitDailyFeedback(feeling: SessionFeeling): Pair<List<AdjustmentResult>, Int> {
        val today = LocalDate.now().toEpochDay()
        val (nextState, results, xpBonus) = HunterEngine.applyDailyFeedback(
            state = _state.value,
            todayEpochDay = today,
            feeling = feeling
        )
        commit(nextState, exportCsv = true, checkAchievements = true)
        return results to xpBonus
    }

    fun addExercise(
        name: String,
        iconKey: String,
        category: ExerciseCategory,
        unit: ExerciseUnit,
        dailyTarget: Int,
        goalTarget: Int?
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val today = LocalDate.now().toEpochDay()
        val safeTarget = dailyTarget.coerceAtLeast(1)
        val exercise = Exercise(
            name = cleanName,
            iconKey = iconKey,
            category = category,
            unit = unit,
            dailyTarget = safeTarget,
            startingTarget = safeTarget,
            goalTarget = goalTarget?.takeIf { it > 0 },
            targetHistory = listOf(TargetRecord(today, safeTarget))
        )
        commit(_state.value.copy(exercises = _state.value.exercises + exercise))
    }

    fun updateExercise(
        exerciseId: String,
        name: String,
        iconKey: String,
        category: ExerciseCategory,
        unit: ExerciseUnit,
        dailyTarget: Int,
        goalTarget: Int?
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val today = LocalDate.now().toEpochDay()
        val safeTarget = dailyTarget.coerceAtLeast(1)
        val updated = _state.value.exercises.map { ex ->
            if (ex.id == exerciseId) {
                val history = (ex.targetHistory.filterNot { it.epochDay == today } +
                    TargetRecord(today, safeTarget)).sortedBy { it.epochDay }
                ex.copy(
                    name = cleanName,
                    iconKey = iconKey,
                    category = category,
                    unit = unit,
                    dailyTarget = safeTarget,
                    goalTarget = goalTarget?.takeIf { it > 0 },
                    targetHistory = history
                )
            } else {
                ex
            }
        }
        commit(_state.value.copy(exercises = updated))
    }

    fun deleteExercise(exerciseId: String) {
        val current = _state.value
        commit(
            current.copy(
                exercises = current.exercises.filterNot { it.id == exerciseId },
                questEntries = current.questEntries.filterNot { it.exerciseId == exerciseId }
            )
        )
    }

    fun updateBodyMetrics(weightKg: Float, heightCm: Float) {
        val current = _state.value
        val today = LocalDate.now().toEpochDay()
        val safeWeight = weightKg.coerceIn(30f, 200f)
        val safeHeight = heightCm.coerceIn(120f, 230f)
        val nextHistory = (current.weightHistory.filterNot { it.epochDay == today } +
            WeightEntry(today, safeWeight))
            .sortedBy { it.epochDay }
            .takeLast(120)

        commit(
            current.copy(
                bodyProfile = current.bodyProfile.copy(
                    weightKg = safeWeight,
                    heightCm = safeHeight
                ),
                weightHistory = nextHistory
            )
        )
    }

    fun logTodayWeight(weightKg: Float) {
        updateBodyMetrics(weightKg, _state.value.bodyProfile.heightCm)
    }

    fun adjustBodyVisualOffset(delta: Int) {
        val current = _state.value
        val nextOffset = (current.bodyProfile.visualBuildOffset + delta).coerceIn(-3, 5)
        commit(
            current.copy(
                bodyProfile = current.bodyProfile.copy(visualBuildOffset = nextOffset)
            )
        )
    }

    fun setProgressionSpeed(speed: ProgressionSpeed) {
        commit(_state.value.copy(progressionSpeed = speed))
    }

    fun setAutoSaveCsv(enabled: Boolean) {
        commit(_state.value.copy(autoSaveCsv = enabled), exportCsv = enabled)
    }

    fun exportCsvToUri(uri: Uri): Boolean {
        val ok = storage.writeCsvToUri(uri, _state.value)
        if (ok) {
            commit(_state.value.copy(lastCsvExportMillis = System.currentTimeMillis()))
        }
        return ok
    }

    fun backupJsonToUri(uri: Uri): Boolean {
        return storage.writeJsonBackupToUri(uri, _state.value)
    }

    fun restoreJsonFromUri(uri: Uri): Boolean {
        val restored = storage.readJsonBackupFromUri(uri) ?: return false
        _state.value = restored
        storage.save(restored)
        if (restored.remindersEnabled) {
            ReminderScheduler.scheduleDailyReminder(
                getApplication(),
                restored.reminderHour,
                restored.reminderMinute
            )
        } else {
            ReminderScheduler.cancelDailyReminder(getApplication())
        }
        return true
    }

    fun prepareCsvFileForShare(): File? {
        val file = storage.writeAutoCsv(_state.value)
        if (file != null) {
            commit(_state.value.copy(lastCsvExportMillis = System.currentTimeMillis()))
        }
        return file
    }

    fun setReminderTime(hour: Int, minute: Int) {
        val current = _state.value
        val next = current.copy(
            reminderHour = hour.coerceIn(0, 23),
            reminderMinute = minute.coerceIn(0, 59)
        )
        commit(next)
        if (next.remindersEnabled) {
            ReminderScheduler.scheduleDailyReminder(getApplication(), next.reminderHour, next.reminderMinute)
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        val current = _state.value
        commit(current.copy(remindersEnabled = enabled))
        if (enabled) {
            ReminderScheduler.scheduleDailyReminder(
                getApplication(),
                current.reminderHour,
                current.reminderMinute
            )
        } else {
            ReminderScheduler.cancelDailyReminder(getApplication())
        }
    }

    fun toggleTheme() {
        commit(_state.value.copy(darkTheme = !_state.value.darkTheme))
    }

    fun resetProgress() {
        commit(HunterEngine.defaultState().copy(darkTheme = _state.value.darkTheme))
    }
}
