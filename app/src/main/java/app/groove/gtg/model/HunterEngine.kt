package app.groove.gtg.model

import java.time.LocalDate
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

object HunterEngine {

    const val XP_PER_EXERCISE = 15
    const val XP_QUEST_CLEAR_BONUS = 50
    const val XP_FEEDBACK_BONUS = 10
    const val XP_PER_LEVEL = 200

    fun defaultExercises(todayEpochDay: Long = LocalDate.now().toEpochDay()): List<Exercise> = listOf(
        Exercise(
            id = "ex_pushups",
            name = "Push-ups",
            iconKey = "pushups",
            category = ExerciseCategory.PUSH,
            unit = ExerciseUnit.REPS,
            dailyTarget = 20,
            startingTarget = 20,
            goalTarget = 50,
            targetHistory = listOf(TargetRecord(todayEpochDay, 20))
        ),
        Exercise(
            id = "ex_pullups",
            name = "Pull-ups",
            iconKey = "pullups",
            category = ExerciseCategory.PULL,
            unit = ExerciseUnit.REPS,
            dailyTarget = 5,
            startingTarget = 5,
            goalTarget = 15,
            targetHistory = listOf(TargetRecord(todayEpochDay, 5))
        ),
        Exercise(
            id = "ex_chinups",
            name = "Chin-ups",
            iconKey = "chinups",
            category = ExerciseCategory.PULL,
            unit = ExerciseUnit.REPS,
            dailyTarget = 6,
            startingTarget = 6,
            goalTarget = 18,
            targetHistory = listOf(TargetRecord(todayEpochDay, 6))
        ),
        Exercise(
            id = "ex_pike_pushups",
            name = "Pike Push-ups",
            iconKey = "pike_pushups",
            category = ExerciseCategory.PUSH,
            unit = ExerciseUnit.REPS,
            dailyTarget = 8,
            startingTarget = 8,
            goalTarget = 20,
            targetHistory = listOf(TargetRecord(todayEpochDay, 8))
        ),
        Exercise(
            id = "ex_squats",
            name = "Squats",
            iconKey = "squats",
            category = ExerciseCategory.LEGS,
            unit = ExerciseUnit.REPS,
            dailyTarget = 30,
            startingTarget = 30,
            goalTarget = 75,
            targetHistory = listOf(TargetRecord(todayEpochDay, 30))
        ),
        Exercise(
            id = "ex_reverse_crunch",
            name = "Reverse Crunch",
            iconKey = "reverse_crunch",
            category = ExerciseCategory.CORE,
            unit = ExerciseUnit.REPS,
            dailyTarget = 15,
            startingTarget = 15,
            goalTarget = 35,
            targetHistory = listOf(TargetRecord(todayEpochDay, 15))
        ),
        Exercise(
            id = "ex_hanging_knee_raise",
            name = "Hanging Knee Raise",
            iconKey = "hanging_knee_raise",
            category = ExerciseCategory.CORE,
            unit = ExerciseUnit.REPS,
            dailyTarget = 10,
            startingTarget = 10,
            goalTarget = 25,
            targetHistory = listOf(TargetRecord(todayEpochDay, 10))
        ),
        Exercise(
            id = "ex_plank",
            name = "Plank",
            iconKey = "plank",
            category = ExerciseCategory.CORE,
            unit = ExerciseUnit.SECONDS,
            dailyTarget = 45,
            startingTarget = 45,
            goalTarget = 120,
            targetHistory = listOf(TargetRecord(todayEpochDay, 45))
        )
    )

    fun defaultState(todayEpochDay: Long = LocalDate.now().toEpochDay()): HunterState {
        return HunterState(
            exercises = defaultExercises(todayEpochDay),
            questEntries = emptyList(),
            dailySessions = emptyList(),
            totalXp = 0,
            reminderHour = 15, // 3:00 PM daily default
            reminderMinute = 0,
            remindersEnabled = true,
            darkTheme = true
        )
    }

    fun rankInfo(totalXp: Int): HunterRankInfo {
        val safeXp = totalXp.coerceAtLeast(0)
        val level = 1 + (safeXp / XP_PER_LEVEL)
        val xpInLevel = safeXp % XP_PER_LEVEL
        val (rank, title) = when {
            level >= 22 -> "S-RANK" to "Shadow Monarch"
            level >= 15 -> "A-RANK" to "Elite Vanguard"
            level >= 10 -> "B-RANK" to "Iron Body"
            level >= 6 -> "C-RANK" to "Rising Fighter"
            level >= 3 -> "D-Rank" to "Steady Grinder"
            else -> "E-RANK" to "Awakened Hunter"
        }
        return HunterRankInfo(
            rankLabel = rank.uppercase(Locale.US),
            title = title,
            level = level,
            xpInLevel = xpInLevel,
            xpPerLevel = XP_PER_LEVEL,
            progress = xpInLevel.toFloat() / XP_PER_LEVEL.toFloat()
        )
    }

    /**
     * Adjusts an exercise's next daily target safely for 7-day continuous training (no rest days).
     */
    fun computeAdjustment(
        exercise: Exercise,
        feeling: SessionFeeling,
        todayEpochDay: Long
    ): Pair<Exercise, AdjustmentResult> {
        val old = exercise.dailyTarget
        var nextStreak = exercise.perfectStreak
        val delta: Int

        when (feeling) {
            SessionFeeling.EASY -> {
                nextStreak = 0
                delta = when {
                    exercise.unit == ExerciseUnit.SECONDS -> 5
                    old >= 15 -> 2
                    else -> 1
                }
            }

            SessionFeeling.PERFECT -> {
                nextStreak += 1
                // Gentle micro-progression calibrated for DAILY training (no rest days)
                val intervalDays = when {
                    exercise.unit == ExerciseUnit.SECONDS -> 2
                    old >= 15 -> 2
                    else -> 3 // Harder pulls/chins/pike need slower tendon adaptation
                }
                if (nextStreak >= intervalDays) {
                    nextStreak = 0
                    delta = if (exercise.unit == ExerciseUnit.SECONDS) 5 else 1
                } else {
                    delta = 0
                }
            }

            SessionFeeling.HARD -> {
                nextStreak = 0
                delta = when {
                    exercise.unit == ExerciseUnit.SECONDS -> if (old > 15) -5 else 0
                    old >= 15 -> -2
                    old > 1 -> -1
                    else -> 0
                }
            }
        }

        val minFloor = if (exercise.unit == ExerciseUnit.SECONDS) 15 else 1
        val newTarget = (old + delta).coerceAtLeast(minFloor)
        val actualDelta = newTarget - old
        val updatedHistory = (exercise.targetHistory.filterNot { it.epochDay == todayEpochDay + 1 } +
            TargetRecord(todayEpochDay + 1, newTarget))
            .sortedBy { it.epochDay }
            .takeLast(60)

        val updatedExercise = exercise.copy(
            dailyTarget = newTarget,
            perfectStreak = nextStreak,
            lastDelta = actualDelta,
            targetHistory = updatedHistory
        )

        return updatedExercise to AdjustmentResult(
            exerciseId = exercise.id,
            name = exercise.name,
            unit = exercise.unit,
            oldTarget = old,
            newTarget = newTarget,
            delta = actualDelta
        )
    }

    fun applyDailyFeedback(
        state: HunterState,
        todayEpochDay: Long,
        feeling: SessionFeeling
    ): Triple<HunterState, List<AdjustmentResult>, Int> {
        val existingSession = state.dailySessions.find { it.epochDay == todayEpochDay }
        val alreadyRated = existingSession?.feeling != null

        val results = mutableListOf<AdjustmentResult>()
        val updatedExercises = if (alreadyRated) {
            state.exercises
        } else {
            state.exercises.map { ex ->
                val (nextEx, result) = computeAdjustment(ex, feeling, todayEpochDay)
                results.add(result)
                nextEx
            }
        }

        val summary = when {
            alreadyRated -> existingSession?.adjustmentSummary ?: "Already calibrated for today."
            results.all { it.delta == 0 } && feeling == SessionFeeling.PERFECT ->
                "Targets held steady to protect recovery — next micro-boost in 1–2 days!"
            else -> {
                val changed = results.filter { it.delta != 0 }
                if (changed.isEmpty()) {
                    "Targets kept at recovery floor."
                } else {
                    changed.joinToString(" · ") { r ->
                        val sign = if (r.delta > 0) "+${r.delta}" else "${r.delta}"
                        val u = if (r.unit == ExerciseUnit.SECONDS) "s" else ""
                        "${r.name} ${r.oldTarget}$u→${r.newTarget}$u ($sign)"
                    }
                }
            }
        }

        val doneToday = state.questEntries.count { it.epochDay == todayEpochDay && it.isDone }
        val bonusXp = if (alreadyRated) 0 else XP_FEEDBACK_BONUS

        val session = DailySessionLog(
            epochDay = todayEpochDay,
            completedCount = doneToday,
            totalCount = state.exercises.size,
            clearedAll = state.exercises.isNotEmpty() && doneToday >= state.exercises.size,
            feeling = feeling,
            adjustmentSummary = summary,
            xpEarned = (existingSession?.xpEarned ?: 0) + bonusXp
        )

        val updatedSessions = state.dailySessions
            .filterNot { it.epochDay == todayEpochDay } + session

        val nextState = state.copy(
            exercises = updatedExercises,
            dailySessions = updatedSessions.sortedBy { it.epochDay },
            totalXp = state.totalXp + bonusXp
        )
        return Triple(nextState, results, bonusXp)
    }

    fun computeCurrentStreak(sessions: List<DailySessionLog>, todayEpochDay: Long): Int {
        val activeDays = sessions
            .filter { it.completedCount > 0 }
            .map { it.epochDay }
            .toSet()
        if (activeDays.isEmpty()) return 0

        var cursor = when {
            todayEpochDay in activeDays -> todayEpochDay
            (todayEpochDay - 1) in activeDays -> todayEpochDay - 1
            else -> return 0
        }
        var streak = 0
        while (cursor in activeDays) {
            streak++
            cursor--
        }
        return streak
    }

    fun computeBestStreak(sessions: List<DailySessionLog>): Int {
        val days = sessions
            .filter { it.completedCount > 0 }
            .map { it.epochDay }
            .distinct()
            .sorted()
        if (days.isEmpty()) return 0
        var best = 1
        var run = 1
        for (i in 1 until days.size) {
            if (days[i] == days[i - 1] + 1) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }
        return best
    }

    /**
     * Conservative daily-mode growth rate (units/day) calibrated for 7-day/week training.
     * Uses measured target history when available (>=7 day span), otherwise gentle micro-progression.
     */
    fun dailyGrowthRate(exercise: Exercise): Float {
        val sorted = exercise.targetHistory.sortedBy { it.epochDay }
        if (sorted.size >= 2) {
            val first = sorted.first()
            val last = sorted.last()
            val span = (last.epochDay - first.epochDay).coerceAtLeast(1L)
            val diff = last.targetValue - first.targetValue
            if (span >= 7L && diff > 0) {
                val measured = diff.toFloat() / span.toFloat()
                val cap = if (exercise.unit == ExerciseUnit.SECONDS) 2.5f else 1.2f
                return measured.coerceIn(0.08f, cap)
            }
        }
        return when {
            exercise.unit == ExerciseUnit.SECONDS -> 1.1f // ~+30s/month at steady daily pace
            exercise.dailyTarget >= 15 -> 0.40f          // ~+12 reps/month (micro-load)
            else -> 0.16f                                // ~+5 reps/month for pulls/chins/pike
        }
    }

    fun buildProjectionPoints(
        exercise: Exercise,
        todayEpochDay: Long,
        horizonDays: Int = 60
    ): List<ProjectionPoint> {
        val history = exercise.targetHistory
            .sortedBy { it.epochDay }
            .takeLast(12)

        val actuals = if (history.isEmpty()) {
            listOf(ProjectionPoint(0, exercise.dailyTarget.toFloat(), false))
        } else {
            history.map {
                ProjectionPoint(
                    dayOffset = (it.epochDay - todayEpochDay).toInt().coerceAtMost(0),
                    value = it.targetValue.toFloat(),
                    isForecast = false
                )
            }
        }

        val current = exercise.dailyTarget.toFloat()
        val rate = dailyGrowthRate(exercise)
        val bridge = if (actuals.last().dayOffset < 0) {
            listOf(ProjectionPoint(0, current, false))
        } else emptyList()

        val steps = listOf(14, 30, 45, horizonDays).distinct().sorted()
        val forecasts = steps.map { day ->
            // Gentle taper past day 30 for realistic daily adaptation
            val effDays = if (day <= 30) day.toFloat() else 30f + (day - 30) * 0.75f
            ProjectionPoint(
                dayOffset = day,
                value = current + rate * effDays,
                isForecast = true
            )
        }
        return actuals + bridge + forecasts
    }

    fun estimateDaysToGoal(exercise: Exercise): Int? {
        val goal = exercise.goalTarget ?: return null
        if (goal <= exercise.dailyTarget) return 0
        val rate = dailyGrowthRate(exercise).coerceAtLeast(0.08f)
        val rem = (goal - exercise.dailyTarget).toFloat()
        return ceil(rem / rate).toInt().coerceAtMost(365)
    }

    fun build28DayHeatmap(
        sessions: List<DailySessionLog>,
        todayEpochDay: Long
    ): List<HeatmapDay> {
        val map = sessions.associateBy { it.epochDay }
        return (27 downTo 0).map { offset ->
            val day = todayEpochDay - offset
            val session = map[day]
            val done = session?.completedCount ?: 0
            val total = session?.totalCount ?: 0
            val level = when {
                done == 0 -> 0
                session?.clearedAll == true -> 3
                total > 0 && done >= ceil(total * 0.5).toInt() -> 2
                else -> 1
            }
            HeatmapDay(day, done, total, level)
        }
    }

    fun buildCategoryStats(state: HunterState, todayEpochDay: Long): List<CategoryStat> {
        val doneTodayIds = state.questEntries
            .filter { it.epochDay == todayEpochDay && it.isDone }
            .map { it.exerciseId }
            .toSet()

        return ExerciseCategory.entries.map { cat ->
            val list = state.exercises.filter { it.category == cat }
            val avgGoalProgress = if (list.isEmpty()) {
                0
            } else {
                list.map { ex ->
                    val goal = ex.goalTarget ?: max(ex.startingTarget + 10, ex.dailyTarget)
                    val span = (goal - (ex.startingTarget - 1).coerceAtLeast(0)).coerceAtLeast(1)
                    val current = (ex.dailyTarget - (ex.startingTarget - 1).coerceAtLeast(0)).coerceAtLeast(0)
                    ((current.toFloat() / span.toFloat()) * 100f).coerceIn(10f, 100f)
                }.average().roundToInt()
            }
            CategoryStat(
                category = cat,
                progressPercent = avgGoalProgress,
                exerciseCount = list.size,
                completedToday = list.count { it.id in doneTodayIds }
            )
        }
    }

    fun formatTarget(value: Int, unit: ExerciseUnit): String {
        return if (unit == ExerciseUnit.SECONDS) {
            if (value >= 60 && value % 60 == 0) {
                "${value / 60}m"
            } else if (value >= 60) {
                "${value / 60}m ${value % 60}s"
            } else {
                "${value}s"
            }
        } else {
            "$value reps"
        }
    }

    fun formatTimer(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        val m = s / 60
        val r = s % 60
        return String.format(Locale.US, "%02d:%02d", m, r)
    }

    fun formatReminderTime(hour24: Int, minute: Int): String {
        val amPm = if (hour24 >= 12) "PM" else "AM"
        val h12 = when (val mod = hour24 % 12) {
            0 -> 12
            else -> mod
        }
        return String.format(Locale.US, "%d:%02d %s", h12, minute, amPm)
    }
}
