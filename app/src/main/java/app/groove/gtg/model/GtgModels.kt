package app.groove.gtg.model

import java.util.UUID

enum class ExerciseUnit(val label: String, val shortLabel: String) {
    REPS("Reps", "reps"),
    SECONDS("Timer (sec)", "sec")
}

enum class ExerciseCategory(val label: String, val hunterStat: String) {
    PUSH("Push", "STR"),
    PULL("Pull", "BACK"),
    LEGS("Legs", "AGI"),
    CORE("Core", "VIT")
}

enum class SessionFeeling(val label: String, val subtitle: String) {
    EASY("Easy", "Bump tomorrow's count up gently"),
    PERFECT("Perfect", "Steady daily micro-progression"),
    HARD("Hard", "Auto-ease tomorrow to recover")
}

data class TargetRecord(
    val epochDay: Long,
    val targetValue: Int
)

data class Exercise(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val iconKey: String = "custom",
    val category: ExerciseCategory = ExerciseCategory.PUSH,
    val unit: ExerciseUnit = ExerciseUnit.REPS,
    val dailyTarget: Int,
    val startingTarget: Int = dailyTarget,
    val goalTarget: Int? = null,
    val perfectStreak: Int = 0,
    val lastDelta: Int = 0,
    val targetHistory: List<TargetRecord> = emptyList()
)

data class DailyQuestEntry(
    val epochDay: Long,
    val exerciseId: String,
    val completedValue: Int,
    val targetAtTime: Int,
    val isDone: Boolean,
    val timestampMillis: Long
)

data class DailySessionLog(
    val epochDay: Long,
    val completedCount: Int,
    val totalCount: Int,
    val clearedAll: Boolean,
    val feeling: SessionFeeling? = null,
    val adjustmentSummary: String? = null,
    val xpEarned: Int = 0
)

data class HunterRankInfo(
    val rankLabel: String,
    val title: String,
    val level: Int,
    val xpInLevel: Int,
    val xpPerLevel: Int,
    val progress: Float
)

data class AdjustmentResult(
    val exerciseId: String,
    val name: String,
    val unit: ExerciseUnit,
    val oldTarget: Int,
    val newTarget: Int,
    val delta: Int
)

data class ProjectionPoint(
    val dayOffset: Int,
    val value: Float,
    val isForecast: Boolean
)

data class HeatmapDay(
    val epochDay: Long,
    val completedCount: Int,
    val totalCount: Int,
    val intensityLevel: Int // 0 = missed, 1 = partial, 2 = strong, 3 = quest cleared
)

data class CategoryStat(
    val category: ExerciseCategory,
    val progressPercent: Int,
    val exerciseCount: Int,
    val completedToday: Int
)

data class HunterState(
    val exercises: List<Exercise>,
    val questEntries: List<DailyQuestEntry>,
    val dailySessions: List<DailySessionLog>,
    val totalXp: Int = 0,
    val reminderHour: Int = 15,
    val reminderMinute: Int = 0,
    val remindersEnabled: Boolean = true,
    val darkTheme: Boolean = true
)
