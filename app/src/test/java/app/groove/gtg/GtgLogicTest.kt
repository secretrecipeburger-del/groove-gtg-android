package app.groove.gtg

import app.groove.gtg.data.HunterJsonCodec
import app.groove.gtg.model.BodyProfile
import app.groove.gtg.model.DailyQuestEntry
import app.groove.gtg.model.DailySessionLog
import app.groove.gtg.model.ExerciseCategory
import app.groove.gtg.model.ExerciseUnit
import app.groove.gtg.model.HunterEngine
import app.groove.gtg.model.ProgressionSpeed
import app.groove.gtg.model.SessionFeeling
import app.groove.gtg.model.WeightEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GtgLogicTest {

    @Test
    fun graceShield_protectsSingleMissedDayInStreak() {
        // 7 cleared days (days 492..498) -> earns 1 Grace Shield
        // Day 499 missed! Day 500 completed!
        val sessions = (492L..498L).map { day ->
            DailySessionLog(day, 8, 8, true, SessionFeeling.PERFECT, "Steady", 180)
        } + DailySessionLog(500L, 8, 8, true, SessionFeeling.PERFECT, "Back!", 180)

        val status = HunterEngine.computeStreakStatus(sessions, todayEpochDay = 500L)
        assertEquals(1, status.shieldsEarnedTotal)
        assertEquals(1, status.shieldsUsed)
        assertEquals(0, status.shieldsAvailable)
        assertTrue(status.shieldedEpochDays.contains(499L))
        assertTrue(status.protectedRecently)
        assertEquals(9, status.currentStreak) // 7 + 1 shielded + 1 today!
    }

    @Test
    fun perExerciseFeedback_calibratesIndependentlyWithoutDoubleAdjustment() {
        val base = HunterEngine.defaultState(todayEpochDay = 200L)
        // Rate Push-ups EASY (+2 -> 22) and Pull-ups HARD (-1 -> 4)
        val (s1, pushRes) = HunterEngine.applyExerciseFeedback(base, "ex_pushups", 200L, SessionFeeling.EASY)
        assertEquals(2, pushRes?.delta)
        val (s2, pullRes) = HunterEngine.applyExerciseFeedback(s1, "ex_pullups", 200L, SessionFeeling.HARD)
        assertEquals(-1, pullRes?.delta)

        // Overall daily rating EASY should NOT double-bump Push-ups or reverse Pull-ups!
        val (s3, remainingResults, bonusXp) = HunterEngine.applyDailyFeedback(s2, 200L, SessionFeeling.EASY)
        assertEquals(HunterEngine.XP_FEEDBACK_BONUS, bonusXp)
        assertEquals(6, remainingResults.size) // Only the 6 unrated exercises!
        assertEquals(22, s3.exercises.first { it.id == "ex_pushups" }.dailyTarget)
        assertEquals(4, s3.exercises.first { it.id == "ex_pullups" }.dailyTarget)
        assertEquals(7, s3.exercises.first { it.id == "ex_chinups" }.dailyTarget) // Chin-ups bumped 6->7
    }

    @Test
    fun claimNewAchievements_awardsXpOnlyOnce() {
        val state = HunterEngine.defaultState(todayEpochDay = 500L).copy(
            totalXp = 100,
            questEntries = listOf(
                DailyQuestEntry(500L, "ex_pushups", 20, 20, true, 1000L)
            ),
            dailySessions = listOf(
                DailySessionLog(500L, 8, 8, true, SessionFeeling.EASY, "Nice", 180)
            )
        )
        val (claimed, unlocked) = HunterEngine.claimNewAchievements(state, todayEpochDay = 500L)
        assertTrue(unlocked.any { it.id == "first_quest" })
        assertTrue(unlocked.any { it.id == "day_clear" })
        assertEquals(175, claimed.totalXp) // 100 + 25 + 50

        // Calling again must not double-award XP
        val (secondPass, secondUnlocked) = HunterEngine.claimNewAchievements(claimed, todayEpochDay = 500L)
        assertTrue(secondUnlocked.isEmpty())
        assertEquals(175, secondPass.totalXp)
    }

    @Test
    fun radarBodySimulatorAndCalendar_workCorrectly() {
        val base = HunterEngine.defaultState(todayEpochDay = 500L)
        val radar = HunterEngine.buildRadarMetrics(base, todayEpochDay = 500L)
        assertEquals(5, radar.size)

        val simNow = HunterEngine.buildBodySimulation(base, todayEpochDay = 500L, previewDays = 0)
        val simFuture = HunterEngine.buildBodySimulation(base, todayEpochDay = 500L, previewDays = 180)
        assertTrue(simFuture.stage >= simNow.stage)
        assertTrue(simFuture.shoulderFactor > simNow.shoulderFactor)

        val calendar = HunterEngine.buildScrollableCalendar(emptyList(), todayEpochDay = 500L, weeks = 16)
        assertEquals(112, calendar.size)
    }

    @Test
    fun csvAndJsonBackup_roundTripAllV31Fields() {
        val original = HunterEngine.defaultState(todayEpochDay = 300L).copy(
            totalXp = 620,
            bodyProfile = BodyProfile(weightKg = 68.5f, heightCm = 176f, visualBuildOffset = 2),
            weightHistory = listOf(WeightEntry(293L, 70f), WeightEntry(300L, 68.5f)),
            claimedAchievementIds = setOf("first_quest", "day_clear"),
            progressionSpeed = ProgressionSpeed.STEADY,
            autoSaveCsv = false,
            lastCsvExportMillis = 99999L,
            questEntries = listOf(
                DailyQuestEntry(300L, "ex_plank", 45, 45, true, 123456L, feeling = SessionFeeling.PERFECT, calibrated = true)
            ),
            dailySessions = listOf(
                DailySessionLog(300L, 1, 8, false, SessionFeeling.PERFECT, "Steady!", 25)
            )
        )
        val decoded = HunterJsonCodec.decode(HunterJsonCodec.encode(original))
        assertNotNull(decoded)
        assertEquals(original, decoded)
        assertEquals(ExerciseCategory.CORE, decoded!!.exercises.first { it.id == "ex_plank" }.category)

        val csv = HunterEngine.generateCsv(original)
        assertTrue(csv.contains("exercise_feeling"))
        assertTrue(csv.contains("Plank"))
        assertTrue(csv.contains("Perfect"))
    }
}
