package app.groove.gtg.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import app.groove.gtg.data.GtgStorage
import app.groove.gtg.model.AdjustmentResult
import app.groove.gtg.model.DailyQuestEntry
import app.groove.gtg.model.DailySessionLog
import app.groove.gtg.model.Exercise
import app.groove.gtg.model.ExerciseCategory
import app.groove.gtg.model.ExerciseUnit
import app.groove.gtg.model.HunterEngine
import app.groove.gtg.model.HunterState
import app.groove.gtg.model.SessionFeeling
import app.groove.gtg.model.TargetRecord
import app.groove.gtg.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

class GtgViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = GtgStorage(application)

    private val _state = MutableStateFlow(storage.load())
    val state: StateFlow<HunterState> = _state.asStateFlow()

    init {
        val current = _state.value
        if (current.remindersEnabled) {
            ReminderScheduler.scheduleDailyReminder(
                application,
                current.reminderHour,
                current.reminderMinute
            )
        }
    }

    private fun commit(updated: HunterState) {
        _state.value = updated
        storage.save(updated)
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
            isDone = markDone
        )
    }

    fun completeTimedExercise(exercise: Exercise, secondsCompleted: Int): Boolean {
        return updateQuestProgress(
            exercise = exercise,
            completedValue = secondsCompleted.coerceAtLeast(1),
            isDone = secondsCompleted >= exercise.dailyTarget
        )
    }

    fun updateQuestProgress(
        exercise: Exercise,
        completedValue: Int,
        isDone: Boolean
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
            timestampMillis = System.currentTimeMillis()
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

        commit(
            current.copy(
                questEntries = nextEntries,
                dailySessions = nextSessions.sortedBy { it.epochDay },
                totalXp = (current.totalXp + xpDelta).coerceAtLeast(0)
            )
        )
        return nowClearedAll && !wasClearedAll
    }

    fun submitDailyFeedback(feeling: SessionFeeling): Pair<List<AdjustmentResult>, Int> {
        val today = LocalDate.now().toEpochDay()
        val (nextState, results, xpBonus) = HunterEngine.applyDailyFeedback(
            state = _state.value,
            todayEpochDay = today,
            feeling = feeling
        )
        commit(nextState)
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
        val current = _state.value
        commit(current.copy(exercises = current.exercises + exercise))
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
        val current = _state.value
        val updated = current.exercises.map { ex ->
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
        commit(current.copy(exercises = updated))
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
        val current = _state.value
        commit(current.copy(darkTheme = !current.darkTheme))
    }
}
