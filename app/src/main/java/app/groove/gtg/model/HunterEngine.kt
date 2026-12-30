package app.groove.gtg.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

object HunterEngine {

    const val XP_PER_EXERCISE = 15
    const val XP_QUEST_CLEAR_BONUS = 50
    const val XP_FEEDBACK_BONUS = 10
    const val XP_PER_LEVEL = 200

    private val systemQuotes = listOf(
        "Small daily signals beat heroic once-a-week exhaustion.",
        "Clean form today programs stronger reps tomorrow.",
        "The System rewards showing up, especially when motivation is quiet.",
        "Leave ego at the door — let micro-progression do the heavy lifting.",
        "Every completed quest rewires your nervous system one step higher.",
        "Discipline compounds faster than soreness.",
        "Win today's 3:00 PM block. Tomorrow takes care of itself.",
        "Sub-maximal quality builds steel tendons for daily training."
    )

    fun dailySystemQuote(epochDay: Long): String {
        val index = ((epochDay % systemQuotes.size) + systemQuotes.size).toInt() % systemQuotes.size
        return systemQuotes[index]
    }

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
            reminderHour = 15,
            reminderMinute = 0,
            remindersEnabled = true,
            darkTheme = true,
            bodyProfile = BodyProfile(),
            weightHistory = listOf(WeightEntry(todayEpochDay, 70f)),
            claimedAchievementIds = emptySet(),
            progressionSpeed = ProgressionSpeed.BALANCED,
            autoSaveCsv = true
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
            level >= 3 -> "D-RANK" to "Steady Grinder"
            else -> "E-RANK" to "Awakened Hunter"
        }
        return HunterRankInfo(
            rankLabel = rank,
            title = title,
            level = level,
            xpInLevel = xpInLevel,
            xpPerLevel = XP_PER_LEVEL,
            progress = xpInLevel.toFloat() / XP_PER_LEVEL.toFloat()
        )
    }

    /**
     * Real Grace Shield streak protection:
     * Earn 1 shield for every 7 cleared days (up to 2 active reserve).
     * When walking backward from today (or yesterday), a single missed day can be
     * bridged automatically by an earned shield so momentum stays unbroken.
     */
    fun computeStreakStatus(
        sessions: List<DailySessionLog>,
        todayEpochDay: Long
    ): StreakStatus {
        val activeDays = sessions
            .filter { it.completedCount > 0 }
            .map { it.epochDay }
            .toSet()

        val clearedDaysCount = sessions.count { it.clearedAll }
        val shieldsEarnedTotal = (clearedDaysCount / 7).coerceAtMost(2)

        if (activeDays.isEmpty()) {
            return StreakStatus(
                currentStreak = 0,
                bestStreak = 0,
                shieldsAvailable = shieldsEarnedTotal,
                shieldsEarnedTotal = shieldsEarnedTotal,
                shieldsUsed = 0,
                shieldedEpochDays = emptySet(),
                protectedRecently = false
            )
        }

        val shielded = mutableSetOf<Long>()
        var remainingShields = shieldsEarnedTotal
        var cursor = todayEpochDay
        var currentStreak = 0

        if (cursor !in activeDays) {
            if ((cursor - 1) in activeDays) {
                // Today just isn't done yet; don't consume a shield for today!
                cursor -= 1
            } else if ((cursor - 2) in activeDays && remainingShields > 0) {
                // Yesterday was missed, bridge it with a Grace Shield!
                remainingShields -= 1
                shielded.add(cursor - 1)
                currentStreak += 1 // count shielded day as protected continuity
                cursor -= 2
            } else {
                cursor = Long.MIN_VALUE
            }
        }

        while (cursor != Long.MIN_VALUE) {
            if (cursor in activeDays) {
                currentStreak += 1
                cursor -= 1
            } else if ((cursor - 1) in activeDays && remainingShields > 0) {
                remainingShields -= 1
                shielded.add(cursor)
                currentStreak += 1
                cursor -= 1
            } else {
                break
            }
        }

        val shieldsUsed = shieldsEarnedTotal - remainingShields
        val protectedRecently = shielded.any { it >= todayEpochDay - 2 }

        return StreakStatus(
            currentStreak = currentStreak,
            bestStreak = max(currentStreak, computeBestStreak(sessions)),
            shieldsAvailable = remainingShields,
            shieldsEarnedTotal = shieldsEarnedTotal,
            shieldsUsed = shieldsUsed,
            shieldedEpochDays = shielded,
            protectedRecently = protectedRecently
        )
    }

    fun graceShieldsAvailable(sessions: List<DailySessionLog>): Int {
        val cleared = sessions.count { it.clearedAll }
        return (cleared / 7).coerceAtMost(2)
    }

    fun computeAdjustment(
        exercise: Exercise,
        feeling: SessionFeeling,
        todayEpochDay: Long,
        speed: ProgressionSpeed = ProgressionSpeed.BALANCED
    ): Pair<Exercise, AdjustmentResult> {
        val old = exercise.dailyTarget
        var nextStreak = exercise.perfectStreak
        val delta: Int

        when (feeling) {
            SessionFeeling.EASY -> {
                nextStreak = 0
                delta = when {
                    exercise.unit == ExerciseUnit.SECONDS ->
                        if (speed == ProgressionSpeed.GENTLE) 3 else 5
                    old >= 15 -> when (speed) {
                        ProgressionSpeed.GENTLE -> 1
                        ProgressionSpeed.BALANCED -> 2
                        ProgressionSpeed.STEADY -> 3
                    }
                    else -> if (speed == ProgressionSpeed.STEADY && old >= 10) 2 else 1
                }
            }

            SessionFeeling.PERFECT -> {
                nextStreak += 1
                val baseInterval = when {
                    exercise.unit == ExerciseUnit.SECONDS -> 2
                    old >= 15 -> 2
                    else -> 3
                }
                val intervalDays = when (speed) {
                    ProgressionSpeed.GENTLE -> baseInterval + 1
                    ProgressionSpeed.BALANCED -> baseInterval
                    ProgressionSpeed.STEADY -> (baseInterval - 1).coerceAtLeast(1)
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
            .takeLast(120)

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

    /**
     * Calibrates a single exercise independently for today (preventing double-adjustment).
     */
    fun applyExerciseFeedback(
        state: HunterState,
        exerciseId: String,
        todayEpochDay: Long,
        feeling: SessionFeeling
    ): Pair<HunterState, AdjustmentResult?> {
        val ex = state.exercises.find { it.id == exerciseId } ?: return state to null
        val existingEntry = state.questEntries.find {
            it.epochDay == todayEpochDay && it.exerciseId == exerciseId
        }
        if (existingEntry?.calibrated == true) {
            return state to null
        }

        val (updatedEx, result) = computeAdjustment(ex, feeling, todayEpochDay, state.progressionSpeed)
        val updatedExercises = state.exercises.map { if (it.id == exerciseId) updatedEx else it }
        val updatedEntry = (existingEntry ?: DailyQuestEntry(
            epochDay = todayEpochDay,
            exerciseId = exerciseId,
            completedValue = ex.dailyTarget,
            targetAtTime = ex.dailyTarget,
            isDone = true,
            timestampMillis = System.currentTimeMillis()
        )).copy(
            feeling = feeling,
            calibrated = true
        )
        val updatedEntries = state.questEntries
            .filterNot { it.epochDay == todayEpochDay && it.exerciseId == exerciseId } + updatedEntry

        val nextState = state.copy(
            exercises = updatedExercises,
            questEntries = updatedEntries
        )
        return nextState to result
    }

    /**
     * Calibrates all exercises that have not already been individually rated today.
     */
    fun applyDailyFeedback(
        state: HunterState,
        todayEpochDay: Long,
        feeling: SessionFeeling
    ): Triple<HunterState, List<AdjustmentResult>, Int> {
        val existingSession = state.dailySessions.find { it.epochDay == todayEpochDay }
        val alreadyRated = existingSession?.feeling != null

        val entryMap = state.questEntries
            .filter { it.epochDay == todayEpochDay }
            .associateBy { it.exerciseId }

        val results = mutableListOf<AdjustmentResult>()
        val updatedExercises = if (alreadyRated) {
            state.exercises
        } else {
            state.exercises.map { ex ->
                val exEntry = entryMap[ex.id]
                if (exEntry?.calibrated == true) {
                    ex // Respect per-exercise feeling already applied!
                } else {
                    val (nextEx, result) = computeAdjustment(ex, feeling, todayEpochDay, state.progressionSpeed)
                    results.add(result)
                    nextEx
                }
            }
        }

        val summary = when {
            alreadyRated -> existingSession?.adjustmentSummary ?: "Already calibrated for today."
            results.isEmpty() -> "All exercises already individually calibrated today!"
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

    /**
     * Checks and awards XP for newly unlocked achievements that have not been claimed yet.
     */
    fun claimNewAchievements(
        state: HunterState,
        todayEpochDay: Long
    ): Pair<HunterState, List<AchievementItem>> {
        val achievements = buildAchievements(state, todayEpochDay)
        val newlyUnlocked = achievements.filter { it.unlocked && it.id !in state.claimedAchievementIds }
        if (newlyUnlocked.isEmpty()) return state to emptyList()

        val xpGain = newlyUnlocked.sumOf { it.xpReward }
        val nextClaimed = state.claimedAchievementIds + newlyUnlocked.map { it.id }
        val nextState = state.copy(
            totalXp = state.totalXp + xpGain,
            claimedAchievementIds = nextClaimed
        )
        return nextState to newlyUnlocked
    }

    fun computeCurrentStreak(sessions: List<DailySessionLog>, todayEpochDay: Long): Int {
        return computeStreakStatus(sessions, todayEpochDay).currentStreak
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

    fun dailyGrowthRate(
        exercise: Exercise,
        speed: ProgressionSpeed = ProgressionSpeed.BALANCED
    ): Float {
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
        val base = when {
            exercise.unit == ExerciseUnit.SECONDS -> 1.1f
            exercise.dailyTarget >= 15 -> 0.40f
            else -> 0.16f
        }
        return base * speed.rateMultiplier
    }

    fun buildProjectionPoints(
        exercise: Exercise,
        todayEpochDay: Long,
        horizonDays: Int = 90,
        speed: ProgressionSpeed = ProgressionSpeed.BALANCED
    ): List<ProjectionPoint> {
        val history = exercise.targetHistory
            .sortedBy { it.epochDay }
            .takeLast(30)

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
        val rate = dailyGrowthRate(exercise, speed)
        val bridge = if (actuals.last().dayOffset < 0) {
            listOf(ProjectionPoint(0, current, false))
        } else emptyList()

        val steps = listOf(14, 30, 45, 60, 75, horizonDays)
            .filter { it <= horizonDays }
            .distinct()
            .sorted()
        val forecasts = steps.map { day ->
            val effDays = if (day <= 30) day.toFloat() else 30f + (day - 30) * 0.72f
            ProjectionPoint(
                dayOffset = day,
                value = current + rate * effDays,
                isForecast = true
            )
        }
        return actuals + bridge + forecasts
    }

    fun estimateDaysToGoal(
        exercise: Exercise,
        speed: ProgressionSpeed = ProgressionSpeed.BALANCED
    ): Int? {
        val goal = exercise.goalTarget ?: return null
        if (goal <= exercise.dailyTarget) return 0
        val rate = dailyGrowthRate(exercise, speed).coerceAtLeast(0.08f)
        return ceil((goal - exercise.dailyTarget).toFloat() / rate).toInt().coerceAtMost(365)
    }

    fun buildScrollableCalendar(
        sessions: List<DailySessionLog>,
        todayEpochDay: Long,
        weeks: Int = 16
    ): List<HeatmapDay> {
        val totalDays = weeks.coerceIn(4, 24) * 7
        val map = sessions.associateBy { it.epochDay }
        val shieldedDays = computeStreakStatus(sessions, todayEpochDay).shieldedEpochDays
        return ((totalDays - 1) downTo 0).map { offset ->
            val day = todayEpochDay - offset
            val session = map[day]
            val done = session?.completedCount ?: 0
            val total = session?.totalCount ?: 0
            val isShielded = day in shieldedDays
            val level = when {
                done == 0 -> 0
                session?.clearedAll == true -> 3
                total > 0 && done >= ceil(total * 0.5).toInt() -> 2
                else -> 1
            }
            HeatmapDay(day, done, total, level, shielded = isShielded)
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

    fun buildRadarMetrics(state: HunterState, todayEpochDay: Long): List<RadarMetric> {
        val stats = buildCategoryStats(state, todayEpochDay).associateBy { it.category }
        val streak = computeCurrentStreak(state.dailySessions, todayEpochDay)
        val cleared = state.dailySessions.count { it.clearedAll }
        val disciplineScore = ((streak * 0.08f) + (cleared * 0.03f) + 0.18f).coerceIn(0.15f, 1f)

        fun catVal(cat: ExerciseCategory): Float {
            val pct = stats[cat]?.progressPercent ?: 15
            return (pct / 100f).coerceIn(0.15f, 1f)
        }

        return listOf(
            RadarMetric("STR", "Push", catVal(ExerciseCategory.PUSH)),
            RadarMetric("PULL", "Pull", catVal(ExerciseCategory.PULL)),
            RadarMetric("AGI", "Legs", catVal(ExerciseCategory.LEGS)),
            RadarMetric("VIT", "Core", catVal(ExerciseCategory.CORE)),
            RadarMetric("DISC", "Focus", disciplineScore)
        )
    }

    fun computeBmi(weightKg: Float, heightCm: Float): Float {
        val meters = (heightCm.coerceIn(120f, 230f)) / 100f
        return weightKg.coerceIn(30f, 200f) / (meters * meters)
    }

    fun bmiCategory(bmi: Float): String = when {
        bmi < 18.5f -> "Lean / Light"
        bmi < 25f -> "Balanced"
        bmi < 30f -> "Solid / Heavy"
        else -> "Power Build"
    }

    fun buildBodySimulation(
        state: HunterState,
        todayEpochDay: Long,
        previewDays: Int = 0
    ): BodySimulation {
        val bmi = computeBmi(state.bodyProfile.weightKg, state.bodyProfile.heightCm)
        val rank = rankInfo(state.totalXp)
        val stats = buildCategoryStats(state, todayEpochDay).associateBy { it.category }

        val futureGain = (previewDays / 180f) * 0.48f
        val offsetGain = state.bodyProfile.visualBuildOffset * 0.09f
        val baseProgress = stats.values.map { it.progressPercent / 100f }.average().toFloat().takeIf { !it.isNaN() } ?: 0.1f

        val pushScore = (((stats[ExerciseCategory.PUSH]?.progressPercent ?: 15) / 100f) + futureGain + offsetGain).coerceIn(0f, 1.3f)
        val pullScore = (((stats[ExerciseCategory.PULL]?.progressPercent ?: 15) / 100f) + futureGain + offsetGain).coerceIn(0f, 1.3f)
        val legsScore = (((stats[ExerciseCategory.LEGS]?.progressPercent ?: 15) / 100f) + futureGain + offsetGain).coerceIn(0f, 1.3f)
        val coreScore = (((stats[ExerciseCategory.CORE]?.progressPercent ?: 15) / 100f) + futureGain + offsetGain).coerceIn(0f, 1.3f)

        val bmiFrameShift = ((bmi - 22f) / 28f).coerceIn(-0.18f, 0.28f)
        val rawStage = 1f + (baseProgress * 5f) + (rank.level * 0.22f) + (futureGain * 7f) + (state.bodyProfile.visualBuildOffset * 0.7f)
        val stage = rawStage.roundToInt().coerceIn(1, 10)

        val buildLabel = when {
            stage >= 9 -> "Peak Calisthenics"
            stage >= 7 -> "Athletic V-Taper"
            stage >= 5 -> "Defined Frame"
            stage >= 3 -> "Toning Up"
            else -> "Starting Frame"
        }

        return BodySimulation(
            stage = stage,
            bmi = bmi,
            bmiLabel = bmiCategory(bmi),
            buildLabel = buildLabel,
            previewDays = previewDays,
            shoulderFactor = (0.94f + pushScore * 0.18f + pullScore * 0.14f + bmiFrameShift * 0.35f).coerceIn(0.84f, 1.38f),
            armFactor = (0.90f + pushScore * 0.20f + pullScore * 0.16f + bmiFrameShift * 0.35f).coerceIn(0.80f, 1.40f),
            chestFactor = (0.92f + pushScore * 0.20f + bmiFrameShift * 0.4f).coerceIn(0.82f, 1.38f),
            waistFactor = (1.02f + bmiFrameShift * 0.75f - coreScore * 0.11f).coerceIn(0.80f, 1.32f),
            legFactor = (0.94f + legsScore * 0.20f + bmiFrameShift * 0.45f).coerceIn(0.82f, 1.38f),
            coreDefinition = (0.18f + coreScore * 0.65f + (stage / 18f)).coerceIn(0.10f, 1.0f)
        )
    }

    fun buildAchievements(state: HunterState, todayEpochDay: Long): List<AchievementItem> {
        val totalDoneEntries = state.questEntries.count { it.isDone }
        val clearedDays = state.dailySessions.count { it.clearedAll }
        val streakInfo = computeStreakStatus(state.dailySessions, todayEpochDay)
        val bestStreak = streakInfo.bestStreak
        val ratedDays = state.dailySessions.count { it.feeling != null }
        val pushupsMax = state.exercises.find { it.id == "ex_pushups" }?.dailyTarget ?: 0
        val pullupsMax = state.exercises.find { it.id == "ex_pullups" }?.dailyTarget ?: 0
        val plankMax = state.exercises.find { it.id == "ex_plank" }?.dailyTarget ?: 0
        val rank = rankInfo(state.totalXp)

        return listOf(
            AchievementItem(
                id = "first_quest",
                title = "First Blood",
                subtitle = "Complete your first exercise",
                currentText = "${totalDoneEntries.coerceAtMost(1)} / 1",
                progress = if (totalDoneEntries >= 1) 1f else 0f,
                unlocked = totalDoneEntries >= 1,
                xpReward = 25
            ),
            AchievementItem(
                id = "day_clear",
                title = "Daily Hunter",
                subtitle = "Clear all exercises in one day",
                currentText = "${clearedDays.coerceAtMost(1)} / 1",
                progress = if (clearedDays >= 1) 1f else 0f,
                unlocked = clearedDays >= 1,
                xpReward = 50
            ),
            AchievementItem(
                id = "streak_7",
                title = "7-Day Iron Will",
                subtitle = "Train 7 consecutive days",
                currentText = "${bestStreak.coerceAtMost(7)} / 7d",
                progress = (bestStreak / 7f).coerceIn(0f, 1f),
                unlocked = bestStreak >= 7,
                xpReward = 100
            ),
            AchievementItem(
                id = "streak_30",
                title = "Shadow Discipline",
                subtitle = "Hit a 30-day unbroken streak",
                currentText = "${bestStreak.coerceAtMost(30)} / 30d",
                progress = (bestStreak / 30f).coerceIn(0f, 1f),
                unlocked = bestStreak >= 30,
                xpReward = 250
            ),
            AchievementItem(
                id = "calibrated_5",
                title = "Tuned Engine",
                subtitle = "Rate 5 sessions Easy/Perfect/Hard",
                currentText = "${ratedDays.coerceAtMost(5)} / 5",
                progress = (ratedDays / 5f).coerceIn(0f, 1f),
                unlocked = ratedDays >= 5,
                xpReward = 75
            ),
            AchievementItem(
                id = "rank_d",
                title = "D-Rank Awakening",
                subtitle = "Reach Hunter Level 3",
                currentText = "LV.${rank.level.coerceAtMost(3)} / 3",
                progress = (rank.level / 3f).coerceIn(0f, 1f),
                unlocked = rank.level >= 3,
                xpReward = 100
            ),
            AchievementItem(
                id = "push_40",
                title = "Push-up Vanguard",
                subtitle = "Reach 40 daily push-ups",
                currentText = "$pushupsMax / 40",
                progress = (pushupsMax / 40f).coerceIn(0f, 1f),
                unlocked = pushupsMax >= 40,
                xpReward = 120
            ),
            AchievementItem(
                id = "pull_10",
                title = "10 Pull-up Club",
                subtitle = "Reach 10 daily pull-ups",
                currentText = "$pullupsMax / 10",
                progress = (pullupsMax / 10f).coerceIn(0f, 1f),
                unlocked = pullupsMax >= 10,
                xpReward = 150
            ),
            AchievementItem(
                id = "plank_90",
                title = "Core of Steel",
                subtitle = "Hold a 90s daily plank",
                currentText = "${plankMax}s / 90s",
                progress = (plankMax / 90f).coerceIn(0f, 1f),
                unlocked = plankMax >= 90,
                xpReward = 120
            )
        )
    }

    fun personalRecords(state: HunterState): List<PersonalRecord> {
        return state.exercises.map { ex ->
            val maxLogged = state.questEntries
                .filter { it.exerciseId == ex.id }
                .maxOfOrNull { it.completedValue } ?: 0
            val best = max(ex.dailyTarget, maxLogged)
            PersonalRecord(
                exerciseId = ex.id,
                name = ex.name,
                iconKey = ex.iconKey,
                bestValue = best,
                unit = ex.unit
            )
        }
    }

    fun generateCsv(state: HunterState): String {
        val sb = StringBuilder()
        sb.appendLine("date,exercise,category,unit,target,completed,done,exercise_feeling,session_feeling,xp_earned,timestamp")
        val exMap = state.exercises.associateBy { it.id }
        val sessMap = state.dailySessions.associateBy { it.epochDay }
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss")

        val sortedEntries = state.questEntries.sortedWith(
            compareBy<DailyQuestEntry> { it.epochDay }.thenBy { it.timestampMillis }
        )

        sortedEntries.forEach { entry ->
            val ex = exMap[entry.exerciseId]
            val date = LocalDate.ofEpochDay(entry.epochDay).toString()
            val exName = (ex?.name ?: entry.exerciseId).replace(",", " ")
            val category = ex?.category?.label ?: "Custom"
            val unit = ex?.unit?.shortLabel ?: "reps"
            val exFeeling = entry.feeling?.label ?: ""
            val feeling = sessMap[entry.epochDay]?.feeling?.label ?: ""
            val xp = sessMap[entry.epochDay]?.xpEarned ?: 0
            val ts = if (entry.timestampMillis > 0L) {
                Instant.ofEpochMilli(entry.timestampMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalTime()
                    .format(timeFmt)
            } else ""

            sb.appendLine("$date,\"$exName\",$category,$unit,${entry.targetAtTime},${entry.completedValue},${entry.isDone},$exFeeling,$feeling,$xp,$ts")
        }

        val entryDays = sortedEntries.map { it.epochDay }.toSet()
        state.dailySessions
            .filter { it.epochDay !in entryDays }
            .sortedBy { it.epochDay }
            .forEach { s ->
                val date = LocalDate.ofEpochDay(s.epochDay).toString()
                sb.appendLine("$date,\"Daily Summary\",ALL,sets,${s.totalCount},${s.completedCount},${s.clearedAll},,${s.feeling?.label ?: ""},${s.xpEarned},")
            }

        return sb.toString()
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
        return String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
    }

    fun formatReminderTime(hour24: Int, minute: Int): String {
        val amPm = if (hour24 >= 12) "PM" else "AM"
        val h12 = if (hour24 % 12 == 0) 12 else hour24 % 12
        return String.format(Locale.US, "%d:%02d %s", h12, minute, amPm)
    }
}
