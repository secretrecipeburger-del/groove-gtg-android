package app.groove.gtg.model

import java.util.UUID

enum class ExerciseUnit(val label: String, val shortLabel: String) {
    REPS("Reps", "reps"),
    SECONDS("Timer (sec)", "sec")
}

enum class ExerciseCategory(val label: String, val hunterStat: String) {
    PUSH("Push", "STR"),
    PULL("Pull", "PULL"),
    LEGS("Legs", "AGI"),
    CORE("Core", "VIT")
}

enum class SessionFeeling(val label: String, val subtitle: String) {
    EASY("Easy", "Bump tomorrow's count up gently"),
    PERFECT("Perfect", "Steady daily micro-progression"),
    HARD("Hard", "Auto-ease tomorrow to recover")
}

enum class ProgressionSpeed(val label: String, val subtitle: String, val rateMultiplier: Float) {
    GENTLE("Gentle", "Slower pace, extra joint recovery", 0.7f),
    BALANCED("Balanced", "Ideal daily 7d/wk progression", 1.0f),
    STEADY("Steady", "Slightly faster when feeling strong", 1.25f)
}

data class BodyProfile(
    val weightKg: Float = 70f,
    val heightCm: Float = 173f,
    val visualBuildOffset: Int = 0 // -3 (slimmer) .. 0 (BMI baseline) .. +5 (more muscular)
)

data class WeightEntry(
    val epochDay: Long,
    val weightKg: Float
)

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
    val timestampMillis: Long,
    val feeling: SessionFeeling? = null,
    val calibrated: Boolean = false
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

data class StreakStatus(
    val currentStreak: Int,
    val bestStreak: Int,
    val shieldsAvailable: Int,
    val shieldsEarnedTotal: Int,
    val shieldsUsed: Int,
    val shieldedEpochDays: Set<Long>,
    val protectedRecently: Boolean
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
    val intensityLevel: Int, // 0 = missed, 1 = partial, 2 = strong, 3 = quest cleared
    val shielded: Boolean = false
)

data class CategoryStat(
    val category: ExerciseCategory,
    val progressPercent: Int,
    val exerciseCount: Int,
    val completedToday: Int
)

data class RadarMetric(
    val code: String,
    val label: String,
    val value: Float // 0.0..1.0
)

data class AchievementItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val currentText: String,
    val progress: Float, // 0..1
    val unlocked: Boolean,
    val xpReward: Int
)

data class BodySimulation(
    val stage: Int, // 1..10
    val bmi: Float,
    val bmiLabel: String,
    val buildLabel: String,
    val previewDays: Int,
    val shoulderFactor: Float,
    val armFactor: Float,
    val chestFactor: Float,
    val waistFactor: Float,
    val legFactor: Float,
    val coreDefinition: Float // 0..1
)

data class PersonalRecord(
    val exerciseId: String,
    val name: String,
    val iconKey: String,
    val bestValue: Int,
    val unit: ExerciseUnit
)

data class HunterState(
    val exercises: List<Exercise>,
    val questEntries: List<DailyQuestEntry>,
    val dailySessions: List<DailySessionLog>,
    val totalXp: Int = 0,
    val reminderHour: Int = 15,
    val reminderMinute: Int = 0,
    val remindersEnabled: Boolean = true,
    val darkTheme: Boolean = true,
    val bodyProfile: BodyProfile = BodyProfile(),
    val weightHistory: List<WeightEntry> = emptyList(),
    val claimedAchievementIds: Set<String> = emptySet(),
    val progressionSpeed: ProgressionSpeed = ProgressionSpeed.BALANCED,
    val autoSaveCsv: Boolean = true,
    val lastCsvExportMillis: Long? = null
)
