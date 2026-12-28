package app.groove.gtg.model

import java.util.UUID

enum class Freshness(val label: String, val hint: String) {
    SNAPPY("Snappy", "Crisp, fast, plenty in reserve"),
    SOLID("Solid", "Good form, stayed sub-max"),
    GRINDY("Grindy", "Slowed down — rest longer or drop 1 rep")
}

object ExerciseEmojis {
    val curated = listOf(
        "💪", "🧗", "🤸", "🏋️", "🦵", "🔥", "⚡", "🎯",
        "🦾", "🧘", "🏃", "🪑", "🧱", "🫀", "🛡️", "🌟"
    )
}

data class RetestRecord(
    val epochDay: Long,
    val maxReps: Int
)

data class Exercise(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val emoji: String = "💪",
    val maxReps: Int,
    val goalMaxReps: Int? = null,
    val workingPercent: Int = 50,
    val restMinutes: Int = 30,
    val dailyTargetSets: Int = 6,
    val createdEpochDay: Long,
    val lastRetestEpochDay: Long,
    val retestHistory: List<RetestRecord> = listOf(RetestRecord(lastRetestEpochDay, maxReps))
)

data class SetEntry(
    val id: String = UUID.randomUUID().toString(),
    val exerciseId: String,
    val reps: Int,
    val freshness: Freshness,
    val timestampMillis: Long,
    val epochDay: Long
)

data class DayVolume(
    val epochDay: Long,
    val label: String,
    val totalReps: Int,
    val totalSets: Int
)

data class HeatmapDay(
    val epochDay: Long,
    val setsCount: Int,
    val repsCount: Int,
    val intensityLevel: Int // 0 = rest, 1 = light, 2 = solid, 3 = target met
)

data class ProjectionPoint(
    val dayOffset: Int, // negative or 0 for past/now, positive for future forecast
    val reps: Float,
    val isForecast: Boolean
)

data class WeeklyComparison(
    val thisWeekReps: Int,
    val lastWeekReps: Int,
    val thisWeekSets: Int,
    val activeDaysThisWeek: Int,
    val freshnessPercent: Int
)

data class MilestoneBadge(
    val id: String,
    val emoji: String,
    val title: String,
    val subtitle: String,
    val unlocked: Boolean,
    val progress: Float // 0f..1f
)

data class GtgData(
    val exercises: List<Exercise>,
    val logs: List<SetEntry>,
    val selectedExerciseId: String?,
    val remindersEnabled: Boolean = true
)
