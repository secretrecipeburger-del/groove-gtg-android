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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GtgLogicTest {

    @Test
    fun defaultExercises_containAllEightBalancedMovements() {
        val list = HunterEngine.defaultExercises(todayEpochDay = 100)
        assertEquals(8, list.size)
        val plank = list.first { it.name == "Plank" }
        assertEquals(ExerciseUnit.SECONDS, plank.unit)
        assertEquals(45, plank.dailyTarget)
    }

    @Test
    fun autoProgression_respectsSpeedAndFeedback() {
        val push = HunterEngine.defaultExercises(100).first { it.id == "ex_pushups" }
        val (gentle, _) = HunterEngine.computeAdjustment(push, SessionFeeling.EASY, 100, ProgressionSpeed.GENTLE)
        val (balanced, _) = HunterEngine.computeAdjustment(push, SessionFeeling.EASY, 100, ProgressionSpeed.BALANCED)
        val (steady, _) = HunterEngine.computeAdjustment(push, SessionFeeling.EASY, 100, ProgressionSpeed.STEADY)
        assertEquals(21, gentle.dailyTarget)
        assertEquals(22, balanced.dailyTarget)
        assertEquals(23, steady.dailyTarget)

        val (hard, _) = HunterEngine.computeAdjustment(push, SessionFeeling.HARD, 100, ProgressionSpeed.BALANCED)
        assertEquals(18, hard.dailyTarget)
    }

    @Test
    fun radarMetricsAndScrollableCalendar_buildProperDimensions() {
        val state = HunterEngine.defaultState(todayEpochDay = 500)
        val radar = HunterEngine.buildRadarMetrics(state, todayEpochDay = 500)
        assertEquals(5, radar.size)
        assertEquals(listOf("STR", "PULL", "AGI", "VIT", "DISC"), radar.map { it.code })
        assertTrue(radar.all { it.value in 0.1f..1f })

        val sessions = (0..6).map { offset ->
            DailySessionLog(500L - offset, 8, 8, true, SessionFeeling.PERFECT, "Steady", 180)
        }
        val calendar = HunterEngine.buildScrollableCalendar(sessions, todayEpochDay = 500, weeks = 16)
        assertEquals(112, calendar.size)
        assertEquals(3, calendar.last().intensityLevel)
        assertEquals(1, HunterEngine.graceShieldsAvailable(sessions))
    }

    @Test
    fun bodySimulator_scalesWithOffsetAndForecastDays() {
        val base = HunterEngine.defaultState(todayEpochDay = 500)
        val simNow = HunterEngine.buildBodySimulation(base, todayEpochDay = 500, previewDays = 0)
        val simFuture = HunterEngine.buildBodySimulation(base, todayEpochDay = 500, previewDays = 180)
        val simBoosted = HunterEngine.buildBodySimulation(
            base.copy(bodyProfile = BodyProfile(weightKg = 74f, heightCm = 175f, visualBuildOffset = 3)),
            todayEpochDay = 500,
            previewDays = 0
        )

        assertTrue(simFuture.stage >= simNow.stage)
        assertTrue(simFuture.shoulderFactor > simNow.shoulderFactor)
        assertTrue(simBoosted.stage >= simNow.stage)
        assertEquals(24.16f, simBoosted.bmi, 0.2f)
    }

    @Test
    fun achievementsAndCsvExport_generateValidOutputs() {
        val state = HunterEngine.defaultState(todayEpochDay = 500).copy(
            totalXp = 450,
            questEntries = listOf(
                DailyQuestEntry(500, "ex_pushups", 20, 20, true, 1_700_000_000_000L)
            ),
            dailySessions = listOf(
                DailySessionLog(500, 8, 8, true, SessionFeeling.EASY, "Push-ups +2", 180)
            )
        )
        val achievements = HunterEngine.buildAchievements(state, todayEpochDay = 500)
        assertTrue(achievements.first { it.id == "first_quest" }.unlocked)
        assertTrue(achievements.first { it.id == "day_clear" }.unlocked)
        assertTrue(achievements.first { it.id == "rank_d" }.unlocked)

        val csv = HunterEngine.generateCsv(state)
        assertTrue(csv.startsWith("date,exercise,category,unit,target,completed,done,session_feeling,xp_earned,timestamp"))
        assertTrue(csv.contains("\"Push-ups\""))
        assertTrue(csv.contains("Easy"))
    }

    @Test
    fun jsonCodec_roundTripsV3ProfileAndSettings() {
        val original = HunterEngine.defaultState(todayEpochDay = 300).copy(
            totalXp = 620,
            bodyProfile = BodyProfile(weightKg = 68f, heightCm = 176f, visualBuildOffset = 2),
            progressionSpeed = ProgressionSpeed.STEADY,
            autoSaveCsv = false,
            lastCsvExportMillis = 99999L,
            questEntries = listOf(
                DailyQuestEntry(300, "ex_plank", 45, 45, true, 123456L)
            ),
            dailySessions = listOf(
                DailySessionLog(300, 1, 8, false, SessionFeeling.PERFECT, "Steady!", 25)
            )
        )
        val decoded = HunterJsonCodec.decode(HunterJsonCodec.encode(original))
        assertNotNull(decoded)
        assertEquals(original, decoded)
        assertEquals(ExerciseCategory.CORE, decoded!!.exercises.first { it.id == "ex_plank" }.category)
    }
}
