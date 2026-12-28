package app.groove.gtg.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.groove.gtg.data.GtgStorage
import app.groove.gtg.model.Exercise
import app.groove.gtg.model.Freshness
import app.groove.gtg.model.GtgCalculator
import app.groove.gtg.model.GtgData
import app.groove.gtg.model.RetestRecord
import app.groove.gtg.model.SetEntry
import app.groove.gtg.notifications.ReminderScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class GtgViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = GtgStorage(application)

    private val _state = MutableStateFlow(storage.load())
    val state: StateFlow<GtgData> = _state.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                delay(1_000L)
                _nowMillis.value = System.currentTimeMillis()
            }
        }
    }

    private fun commit(updated: GtgData) {
        _state.value = updated
        storage.save(updated)
    }

    fun selectExercise(exerciseId: String) {
        val current = _state.value
        if (current.selectedExerciseId == exerciseId) return
        commit(current.copy(selectedExerciseId = exerciseId))
    }

    fun logSet(exerciseId: String, reps: Int, freshness: Freshness): SetEntry? {
        val current = _state.value
        val exercise = current.exercises.find { it.id == exerciseId } ?: return null
        val now = System.currentTimeMillis()
        val today = LocalDate.now().toEpochDay()
        val safeReps = reps.coerceAtLeast(1)

        val entry = SetEntry(
            exerciseId = exerciseId,
            reps = safeReps,
            freshness = freshness,
            timestampMillis = now,
            epochDay = today
        )

        val updated = current.copy(logs = current.logs + entry)
        commit(updated)
        _nowMillis.value = now

        if (current.remindersEnabled) {
            val restMinutes = GtgCalculator.effectiveRestMinutes(exercise, entry)
            val triggerAt = now + restMinutes * 60_000L
            ReminderScheduler.scheduleReminder(
                context = getApplication(),
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                targetReps = GtgCalculator.targetReps(exercise.maxReps, exercise.workingPercent),
                triggerAtMillis = triggerAt
            )
        }
        return entry
    }

    fun deleteSet(entryId: String) {
        val current = _state.value
        val removed = current.logs.find { it.id == entryId } ?: return
        val remaining = current.logs.filterNot { it.id == entryId }
        commit(current.copy(logs = remaining))

        val exercise = current.exercises.find { it.id == removed.exerciseId }
        if (exercise != null && current.remindersEnabled) {
            val latest = remaining
                .filter { it.exerciseId == exercise.id }
                .maxByOrNull { it.timestampMillis }
            if (latest == null) {
                ReminderScheduler.cancelReminder(getApplication(), exercise.id)
            } else {
                val restMinutes = GtgCalculator.effectiveRestMinutes(exercise, latest)
                val triggerAt = latest.timestampMillis + restMinutes * 60_000L
                if (triggerAt > System.currentTimeMillis()) {
                    ReminderScheduler.scheduleReminder(
                        context = getApplication(),
                        exerciseId = exercise.id,
                        exerciseName = exercise.name,
                        targetReps = GtgCalculator.targetReps(exercise.maxReps, exercise.workingPercent),
                        triggerAtMillis = triggerAt
                    )
                } else {
                    ReminderScheduler.cancelReminder(getApplication(), exercise.id)
                }
            }
        }
    }

    fun addExercise(
        name: String,
        emoji: String,
        maxReps: Int,
        goalMaxReps: Int?,
        workingPercent: Int,
        restMinutes: Int,
        dailyTargetSets: Int
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val today = LocalDate.now().toEpochDay()
        val safeMax = maxReps.coerceAtLeast(1)
        val safeGoal = goalMaxReps?.takeIf { it > 0 }
        val exercise = Exercise(
            name = cleanName,
            emoji = emoji.ifBlank { "💪" },
            maxReps = safeMax,
            goalMaxReps = safeGoal,
            workingPercent = workingPercent.coerceIn(
                GtgCalculator.MIN_WORKING_PERCENT,
                GtgCalculator.MAX_WORKING_PERCENT
            ),
            restMinutes = restMinutes.coerceIn(10, 180),
            dailyTargetSets = dailyTargetSets.coerceIn(1, 20),
            createdEpochDay = today,
            lastRetestEpochDay = today
        )
        val current = _state.value
        commit(
            current.copy(
                exercises = current.exercises + exercise,
                selectedExerciseId = exercise.id
            )
        )
    }

    fun updateExercise(
        exerciseId: String,
        name: String,
        emoji: String,
        maxReps: Int,
        goalMaxReps: Int?,
        workingPercent: Int,
        restMinutes: Int,
        dailyTargetSets: Int
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val current = _state.value
        val updatedExercises = current.exercises.map { ex ->
            if (ex.id == exerciseId) {
                ex.copy(
                    name = cleanName,
                    emoji = emoji.ifBlank { "💪" },
                    maxReps = maxReps.coerceAtLeast(1),
                    goalMaxReps = goalMaxReps?.takeIf { it > 0 },
                    workingPercent = workingPercent.coerceIn(
                        GtgCalculator.MIN_WORKING_PERCENT,
                        GtgCalculator.MAX_WORKING_PERCENT
                    ),
                    restMinutes = restMinutes.coerceIn(10, 180),
                    dailyTargetSets = dailyTargetSets.coerceIn(1, 20)
                )
            } else {
                ex
            }
        }
        commit(current.copy(exercises = updatedExercises))
    }

    fun logRetest(exerciseId: String, newMaxReps: Int) {
        val safeMax = newMaxReps.coerceAtLeast(1)
        val today = LocalDate.now().toEpochDay()
        val current = _state.value
        val updatedExercises = current.exercises.map { ex ->
            if (ex.id == exerciseId) {
                val nextHistory = ex.retestHistory
                    .filterNot { it.epochDay == today } + RetestRecord(today, safeMax)
                ex.copy(
                    maxReps = safeMax,
                    lastRetestEpochDay = today,
                    retestHistory = nextHistory.sortedBy { it.epochDay }
                )
            } else {
                ex
            }
        }
        commit(current.copy(exercises = updatedExercises))
    }

    fun deleteExercise(exerciseId: String) {
        val current = _state.value
        val remainingExercises = current.exercises.filterNot { it.id == exerciseId }
        val remainingLogs = current.logs.filterNot { it.exerciseId == exerciseId }
        val nextSelected = if (current.selectedExerciseId == exerciseId) {
            remainingExercises.firstOrNull()?.id
        } else {
            current.selectedExerciseId
        }
        ReminderScheduler.cancelReminder(getApplication(), exerciseId)
        commit(
            current.copy(
                exercises = remainingExercises,
                logs = remainingLogs,
                selectedExerciseId = nextSelected
            )
        )
    }

    fun setRemindersEnabled(enabled: Boolean) {
        val current = _state.value
        commit(current.copy(remindersEnabled = enabled))
        val now = System.currentTimeMillis()
        current.exercises.forEach { exercise ->
            if (!enabled) {
                ReminderScheduler.cancelReminder(getApplication(), exercise.id)
            } else {
                val latest = current.logs
                    .filter { it.exerciseId == exercise.id }
                    .maxByOrNull { it.timestampMillis }
                if (latest != null) {
                    val rest = GtgCalculator.effectiveRestMinutes(exercise, latest)
                    val triggerAt = latest.timestampMillis + rest * 60_000L
                    if (triggerAt > now) {
                        ReminderScheduler.scheduleReminder(
                            context = getApplication(),
                            exerciseId = exercise.id,
                            exerciseName = exercise.name,
                            targetReps = GtgCalculator.targetReps(
                                exercise.maxReps,
                                exercise.workingPercent
                            ),
                            triggerAtMillis = triggerAt
                        )
                    }
                }
            }
        }
    }
}
