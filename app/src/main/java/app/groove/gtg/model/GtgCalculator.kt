package app.groove.gtg.model

import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

object GtgCalculator {

    const val RETEST_INTERVAL_DAYS = 14L
    const val MIN_WORKING_PERCENT = 30
    const val MAX_WORKING_PERCENT = 65
    const val GRINDY_EXTRA_REST_MINUTES = 15

    fun targetReps(maxReps: Int, workingPercent: Int): Int {
        val safeMax = maxReps.coerceAtLeast(1)
        val safePercent = workingPercent.coerceIn(MIN_WORKING_PERCENT, MAX_WORKING_PERCENT)
        val computed = floor(safeMax * (safePercent / 100.0)).toInt().coerceAtLeast(1)
        return if (safeMax >= 2) computed.coerceAtMost(safeMax - 1) else 1
    }

    fun isHighEffortWarning(reps: Int, maxReps: Int): Boolean {
        if (maxReps < 3) return false
        val threshold = ceil(maxReps * 0.7).toInt()
        return reps > threshold
    }

    fun effectiveRestMinutes(exercise: Exercise, lastSet: SetEntry?): Int {
        val base = exercise.restMinutes.coerceAtLeast(5)
        return if (lastSet?.freshness == Freshness.GRINDY) {
            base + GRINDY_EXTRA_REST_MINUTES
        } else {
            base
        }
    }

    fun cooldownRemainingMillis(
        lastSetTimestampMillis: Long?,
        restMinutes: Int,
        nowMillis: Long
    ): Long {
        if (lastSetTimestampMillis == null) return 0L
        val targetMillis = lastSetTimestampMillis + restMinutes.coerceAtLeast(1) * 60_000L
        return (targetMillis - nowMillis).coerceAtLeast(0L)
    }

    fun cooldownProgress(
        lastSetTimestampMillis: Long?,
        restMinutes: Int,
        nowMillis: Long
    ): Float {
        if (lastSetTimestampMillis == null) return 1f
        val total = restMinutes.coerceAtLeast(1) * 60_000L
        val elapsed = (nowMillis - lastSetTimestampMillis).coerceIn(0L, total)
        return elapsed.toFloat() / total.toFloat()
    }

    fun freshnessScorePercent(logs: List<SetEntry>): Int {
        if (logs.isEmpty()) return 100
        val freshCount = logs.count { it.freshness == Freshness.SNAPPY || it.freshness == Freshness.SOLID }
        return ((freshCount.toFloat() / logs.size.toFloat()) * 100f).roundToInt()
    }

    fun hasConsecutiveGrindySetsToday(
        logs: List<SetEntry>,
        exerciseId: String,
        todayEpochDay: Long
    ): Boolean {
        val latestTwo = logs
            .asSequence()
            .filter { it.exerciseId == exerciseId && it.epochDay == todayEpochDay }
            .sortedByDescending { it.timestampMillis }
            .take(2)
            .toList()
        return latestTwo.size == 2 && latestTwo.all { it.freshness == Freshness.GRINDY }
    }

    fun computeCurrentStreak(
        logs: List<SetEntry>,
        todayEpochDay: Long,
        exerciseId: String? = null
    ): Int {
        val activeDays = logs
            .asSequence()
            .filter { exerciseId == null || it.exerciseId == exerciseId }
            .map { it.epochDay }
            .toSet()

        if (activeDays.isEmpty()) return 0

        var cursor = if (todayEpochDay in activeDays) {
            todayEpochDay
        } else if ((todayEpochDay - 1) in activeDays) {
            todayEpochDay - 1
        } else {
            return 0
        }

        var streak = 0
        while (cursor in activeDays) {
            streak++
            cursor--
        }
        return streak
    }

    fun computeBestStreak(
        logs: List<SetEntry>,
        exerciseId: String? = null
    ): Int {
        val sortedDays = logs
            .asSequence()
            .filter { exerciseId == null || it.exerciseId == exerciseId }
            .map { it.epochDay }
            .distinct()
            .sorted()
            .toList()

        if (sortedDays.isEmpty()) return 0

        var best = 1
        var run = 1
        for (i in 1 until sortedDays.size) {
            if (sortedDays[i] == sortedDays[i - 1] + 1) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }
        return best
    }

    fun buildLast7DaysVolume(
        logs: List<SetEntry>,
        todayEpochDay: Long,
        exerciseId: String? = null,
        locale: Locale = Locale.getDefault()
    ): List<DayVolume> {
        val filtered = logs.filter { exerciseId == null || it.exerciseId == exerciseId }
        val grouped = filtered.groupBy { it.epochDay }
        return (6 downTo 0).map { offset ->
            val day = todayEpochDay - offset
            val dayLogs = grouped[day].orEmpty()
            val label = if (offset == 0) {
                "Today"
            } else {
                LocalDate.ofEpochDay(day).dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                    .take(3)
            }
            DayVolume(
                epochDay = day,
                label = label,
                totalReps = dayLogs.sumOf { it.reps },
                totalSets = dayLogs.size
            )
        }
    }

    fun build28DayHeatmap(
        logs: List<SetEntry>,
        todayEpochDay: Long,
        exerciseId: String? = null,
        targetSetsPerDay: Int = 6
    ): List<HeatmapDay> {
        val filtered = logs.filter { exerciseId == null || it.exerciseId == exerciseId }
        val grouped = filtered.groupBy { it.epochDay }
        val safeTarget = targetSetsPerDay.coerceAtLeast(1)

        return (27 downTo 0).map { offset ->
            val day = todayEpochDay - offset
            val dayLogs = grouped[day].orEmpty()
            val sets = dayLogs.size
            val level = when {
                sets == 0 -> 0
                sets >= safeTarget -> 3
                sets >= ceil(safeTarget * 0.5).toInt() -> 2
                else -> 1
            }
            HeatmapDay(
                epochDay = day,
                setsCount = sets,
                repsCount = dayLogs.sumOf { it.reps },
                intensityLevel = level
            )
        }
    }

    fun buildWeeklyComparison(
        logs: List<SetEntry>,
        todayEpochDay: Long,
        exerciseId: String? = null
    ): WeeklyComparison {
        val filtered = logs.filter { exerciseId == null || it.exerciseId == exerciseId }
        val thisWeek = filtered.filter { it.epochDay in (todayEpochDay - 6)..todayEpochDay }
        val lastWeek = filtered.filter { it.epochDay in (todayEpochDay - 13)..(todayEpochDay - 7) }
        return WeeklyComparison(
            thisWeekReps = thisWeek.sumOf { it.reps },
            lastWeekReps = lastWeek.sumOf { it.reps },
            thisWeekSets = thisWeek.size,
            activeDaysThisWeek = thisWeek.map { it.epochDay }.distinct().size,
            freshnessPercent = freshnessScorePercent(thisWeek)
        )
    }

    /**
     * Estimates conservative daily gain rate in reps/day for GtG skill adaptation.
     * Uses measured retest velocity when >=2 retests span at least 7 days (clamped to realistic bounds),
     * otherwise falls back to a gentle beginner neural-adaptation baseline (~18% gain over 30 days).
     */
    fun estimateDailyGrowthRate(exercise: Exercise): Float {
        val sorted = exercise.retestHistory.sortedBy { it.epochDay }
        if (sorted.size >= 2) {
            val first = sorted.first()
            val last = sorted.last()
            val spanDays = (last.epochDay - first.epochDay).coerceAtLeast(1L)
            val delta = last.maxReps - first.maxReps
            if (spanDays >= 7L && delta > 0) {
                val measured = delta.toFloat() / spanDays.toFloat()
                return measured.coerceIn(0.05f, 0.75f)
            }
        }
        // Conservative default baseline (~18% gain in 30 days, minimum ~0.08 reps/day)
        return max(0.08f, (exercise.maxReps * 0.18f) / 30f).coerceAtMost(0.45f)
    }

    fun buildProjectionPoints(
        exercise: Exercise,
        todayEpochDay: Long,
        horizonDays: Int = 60
    ): List<ProjectionPoint> {
        val sortedHistory = exercise.retestHistory
            .sortedBy { it.epochDay }
            .takeLast(6)

        val actuals = if (sortedHistory.isEmpty()) {
            listOf(ProjectionPoint(dayOffset = 0, reps = exercise.maxReps.toFloat(), isForecast = false))
        } else {
            sortedHistory.map { record ->
                ProjectionPoint(
                    dayOffset = (record.epochDay - todayEpochDay).toInt(),
                    reps = record.maxReps.toFloat(),
                    isForecast = false
                )
            }
        }

        val currentOffset = actuals.last().dayOffset.coerceAtMost(0)
        val currentReps = exercise.maxReps.toFloat()
        val rate = estimateDailyGrowthRate(exercise)

        // Slight diminishing taper as neural gains mature past 30 days
        val forecastSteps = listOf(14, 30, 45, horizonDays).distinct().sorted()
        val forecasts = forecastSteps.map { day ->
            val effectiveDays = if (day <= 30) day.toFloat() else 30f + (day - 30) * 0.72f
            val projected = currentReps + rate * effectiveDays
            ProjectionPoint(
                dayOffset = day,
                reps = projected,
                isForecast = true
            )
        }

        val bridge = if (currentOffset < 0) {
            listOf(ProjectionPoint(dayOffset = 0, reps = currentReps, isForecast = false))
        } else {
            emptyList()
        }

        return actuals + bridge + forecasts
    }

    fun estimateDaysToGoal(exercise: Exercise): Int? {
        val goal = exercise.goalMaxReps ?: return null
        if (goal <= exercise.maxReps) return 0
        val rate = estimateDailyGrowthRate(exercise).coerceAtLeast(0.05f)
        val remaining = (goal - exercise.maxReps).toFloat()
        return ceil(remaining / rate).toInt().coerceAtMost(365)
    }

    fun computeMilestones(
        data: GtgData,
        todayEpochDay: Long
    ): List<MilestoneBadge> {
        val totalReps = data.logs.sumOf { it.reps }
        val totalSets = data.logs.size
        val week = buildWeeklyComparison(data.logs, todayEpochDay)
        val hasPr = data.exercises.any { ex ->
            val first = ex.retestHistory.minByOrNull { it.epochDay }?.maxReps ?: ex.maxReps
            ex.maxReps > first
        }
        val bestStreak = computeBestStreak(data.logs)

        return listOf(
            MilestoneBadge(
                id = "first_set",
                emoji = "🌱",
                title = "First Groove",
                subtitle = "Log your first fresh set",
                unlocked = totalSets >= 1,
                progress = if (totalSets >= 1) 1f else 0f
            ),
            MilestoneBadge(
                id = "hundred_reps",
                emoji = "💯",
                title = "100 Reps",
                subtitle = "$totalReps / 100 cumulative reps",
                unlocked = totalReps >= 100,
                progress = (totalReps / 100f).coerceIn(0f, 1f)
            ),
            MilestoneBadge(
                id = "fresh_week",
                emoji = "💎",
                title = "Crisp Form",
                subtitle = "Keep ≥85% fresh sets (5+ sets/wk)",
                unlocked = week.thisWeekSets >= 5 && week.freshnessPercent >= 85,
                progress = if (week.thisWeekSets < 5) {
                    (week.thisWeekSets / 5f).coerceIn(0f, 1f)
                } else {
                    (week.freshnessPercent / 85f).coerceIn(0f, 1f)
                }
            ),
            MilestoneBadge(
                id = "rhythm_5",
                emoji = "📆",
                title = "5-Day Rhythm",
                subtitle = "${week.activeDaysThisWeek} / 5 active days this week",
                unlocked = week.activeDaysThisWeek >= 5,
                progress = (week.activeDaysThisWeek / 5f).coerceIn(0f, 1f)
            ),
            MilestoneBadge(
                id = "five_hundred_reps",
                emoji = "🧱",
                title = "500 Bricks",
                subtitle = "$totalReps / 500 cumulative reps",
                unlocked = totalReps >= 500,
                progress = (totalReps / 500f).coerceIn(0f, 1f)
            ),
            MilestoneBadge(
                id = "first_pr",
                emoji = "🏆",
                title = "Level Up PR",
                subtitle = "Beat your starting max on a retest",
                unlocked = hasPr,
                progress = if (hasPr) 1f else if (bestStreak >= 7) 0.7f else (bestStreak / 10f).coerceIn(0f, 0.7f)
            )
        )
    }

    fun needsRetest(exercise: Exercise, todayEpochDay: Long): Boolean {
        return (todayEpochDay - exercise.lastRetestEpochDay) >= RETEST_INTERVAL_DAYS
    }

    fun formatCountdown(remainingMillis: Long): String {
        val totalSeconds = ceil(remainingMillis.coerceAtLeast(0L) / 1000.0).toLong()
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}
