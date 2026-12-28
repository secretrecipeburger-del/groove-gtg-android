package app.groove.gtg

import app.groove.gtg.data.GtgJsonCodec
import app.groove.gtg.model.Exercise
import app.groove.gtg.model.Freshness
import app.groove.gtg.model.GtgCalculator
import app.groove.gtg.model.GtgData
import app.groove.gtg.model.RetestRecord
import app.groove.gtg.model.SetEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class GtgLogicTest {

    @Test
    fun targetReps_respectsSubMaxRules() {
        assertEquals(5, GtgCalculator.targetReps(maxReps = 10, workingPercent = 50))
        assertEquals(4, GtgCalculator.targetReps(maxReps = 9, workingPercent = 50))
        assertEquals(1, GtgCalculator.targetReps(maxReps = 1, workingPercent = 50))
        assertEquals(1, GtgCalculator.targetReps(maxReps = 2, workingPercent = 65))
        assertEquals(12, GtgCalculator.targetReps(maxReps = 24, workingPercent = 50))
    }

    @Test
    fun highEffortWarning_triggersAboveSeventyPercent() {
        assertFalse(GtgCalculator.isHighEffortWarning(reps = 5, maxReps = 10))
        assertFalse(GtgCalculator.isHighEffortWarning(reps = 7, maxReps = 10))
        assertTrue(GtgCalculator.isHighEffortWarning(reps = 8, maxReps = 10))
        assertFalse(GtgCalculator.isHighEffortWarning(reps = 2, maxReps = 2))
    }

    @Test
    fun cooldown_addsExtraRestAfterGrindySet() {
        val exercise = Exercise(
            id = "ex1",
            name = "Pull-ups",
            emoji = "🧗",
            maxReps = 10,
            restMinutes = 30,
            createdEpochDay = 100,
            lastRetestEpochDay = 100
        )
        val snappy = SetEntry("s1", "ex1", 5, Freshness.SNAPPY, 1_000_000L, 100)
        val grindy = SetEntry("s2", "ex1", 5, Freshness.GRINDY, 1_000_000L, 100)

        assertEquals(30, GtgCalculator.effectiveRestMinutes(exercise, snappy))
        assertEquals(45, GtgCalculator.effectiveRestMinutes(exercise, grindy))

        val remaining = GtgCalculator.cooldownRemainingMillis(
            lastSetTimestampMillis = 1_000_000L,
            restMinutes = 30,
            nowMillis = 1_000_000L + 10 * 60_000L
        )
        assertEquals(20 * 60_000L, remaining)
        assertEquals("20:00", GtgCalculator.formatCountdown(remaining))
        assertEquals(1f / 3f, GtgCalculator.cooldownProgress(1_000_000L, 30, 1_000_000L + 10 * 60_000L), 0.001f)
    }

    @Test
    fun freshnessScoreAndConsecutiveGrindyGuardrail() {
        val logs = listOf(
            SetEntry("1", "ex1", 5, Freshness.SNAPPY, 1000L, 50),
            SetEntry("2", "ex1", 5, Freshness.SOLID, 2000L, 50),
            SetEntry("3", "ex1", 5, Freshness.GRINDY, 3000L, 50),
            SetEntry("4", "ex1", 5, Freshness.GRINDY, 4000L, 50)
        )
        assertEquals(50, GtgCalculator.freshnessScorePercent(logs))
        assertTrue(GtgCalculator.hasConsecutiveGrindySetsToday(logs, "ex1", 50))
        assertFalse(GtgCalculator.hasConsecutiveGrindySetsToday(logs.take(3), "ex1", 50))
    }

    @Test
    fun streaksVolumeAndHeatmap_computeCorrectly() {
        val logs = listOf(
            SetEntry("1", "ex1", 5, Freshness.SNAPPY, 1L, 10),
            SetEntry("2", "ex1", 5, Freshness.SNAPPY, 2L, 11),
            SetEntry("3", "ex1", 5, Freshness.SOLID, 3L, 12),
            SetEntry("4", "ex1", 5, Freshness.SNAPPY, 4L, 15),
            SetEntry("5", "ex1", 6, Freshness.SNAPPY, 5L, 16)
        )
        assertEquals(2, GtgCalculator.computeCurrentStreak(logs, todayEpochDay = 16, exerciseId = "ex1"))
        assertEquals(2, GtgCalculator.computeCurrentStreak(logs, todayEpochDay = 17, exerciseId = "ex1"))
        assertEquals(0, GtgCalculator.computeCurrentStreak(logs, todayEpochDay = 18, exerciseId = "ex1"))
        assertEquals(3, GtgCalculator.computeBestStreak(logs, exerciseId = "ex1"))

        val sevenDays = GtgCalculator.buildLast7DaysVolume(logs, todayEpochDay = 16, exerciseId = "ex1", locale = Locale.US)
        assertEquals(7, sevenDays.size)
        assertEquals("Today", sevenDays.last().label)
        assertEquals(6, sevenDays.last().totalReps)

        val heatmap = GtgCalculator.build28DayHeatmap(logs, todayEpochDay = 16, exerciseId = "ex1", targetSetsPerDay = 2)
        assertEquals(28, heatmap.size)
        assertEquals(1, heatmap.last().setsCount)
        assertEquals(2, heatmap.last().intensityLevel)
        assertEquals(0, heatmap.first().setsCount)
    }

    @Test
    fun projectionAndDaysToGoal_useMeasuredTrendOrBaseline() {
        val measured = Exercise(
            id = "ex_push",
            name = "Push-ups",
            emoji = "💪",
            maxReps = 24,
            goalMaxReps = 36,
            createdEpochDay = 100,
            lastRetestEpochDay = 114,
            retestHistory = listOf(RetestRecord(100, 20), RetestRecord(114, 24))
        )
        val rate = GtgCalculator.estimateDailyGrowthRate(measured)
        assertEquals(4f / 14f, rate, 0.01f)

        val points = GtgCalculator.buildProjectionPoints(measured, todayEpochDay = 114, horizonDays = 60)
        assertTrue(points.any { !it.isForecast && it.reps == 20f })
        assertTrue(points.any { it.isForecast && it.dayOffset == 30 && it.reps > 24f })
        assertTrue(points.any { it.isForecast && it.dayOffset == 60 })

        val etaDays = GtgCalculator.estimateDaysToGoal(measured)
        assertNotNull(etaDays)
        assertTrue(etaDays!! in 35..50)
    }

    @Test
    fun milestones_trackUnlockedStateAndProgress() {
        val ex = Exercise(
            id = "ex1",
            name = "Push-ups",
            emoji = "💪",
            maxReps = 24,
            goalMaxReps = 40,
            createdEpochDay = 100,
            lastRetestEpochDay = 114,
            retestHistory = listOf(RetestRecord(100, 20), RetestRecord(114, 24))
        )
        val logs = (0..4).map { dayOffset ->
            SetEntry("s_$dayOffset", "ex1", 25, Freshness.SNAPPY, 1000L + dayOffset, 110L + dayOffset)
        }
        val data = GtgData(listOf(ex), logs, "ex1", true)
        val badges = GtgCalculator.computeMilestones(data, todayEpochDay = 114)

        assertTrue(badges.first { it.id == "first_set" }.unlocked)
        assertTrue(badges.first { it.id == "hundred_reps" }.unlocked)
        assertTrue(badges.first { it.id == "fresh_week" }.unlocked)
        assertTrue(badges.first { it.id == "rhythm_5" }.unlocked)
        assertTrue(badges.first { it.id == "first_pr" }.unlocked)
        assertFalse(badges.first { it.id == "five_hundred_reps" }.unlocked)
    }

    @Test
    fun needsRetest_triggersAfterFourteenDays() {
        val ex = Exercise(
            id = "ex1",
            name = "Push-ups",
            maxReps = 20,
            createdEpochDay = 100,
            lastRetestEpochDay = 100
        )
        assertFalse(GtgCalculator.needsRetest(ex, todayEpochDay = 113))
        assertTrue(GtgCalculator.needsRetest(ex, todayEpochDay = 114))
    }

    @Test
    fun jsonCodec_roundTripsStateWithEmojiAndGoal() {
        val ex = Exercise(
            id = "ex_test",
            name = "Dips",
            emoji = "🔥",
            maxReps = 16,
            goalMaxReps = 30,
            workingPercent = 50,
            restMinutes = 40,
            dailyTargetSets = 5,
            createdEpochDay = 200,
            lastRetestEpochDay = 214,
            retestHistory = listOf(RetestRecord(200, 12), RetestRecord(214, 16))
        )
        val entry = SetEntry("set_1", "ex_test", 8, Freshness.SOLID, 9_999_000L, 214)
        val original = GtgData(
            exercises = listOf(ex),
            logs = listOf(entry),
            selectedExerciseId = "ex_test",
            remindersEnabled = false
        )

        val encoded = GtgJsonCodec.encode(original)
        val decoded = GtgJsonCodec.decode(encoded)

        assertNotNull(decoded)
        assertEquals(original, decoded)
    }
}
