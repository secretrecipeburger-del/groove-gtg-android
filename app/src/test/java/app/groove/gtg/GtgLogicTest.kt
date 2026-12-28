package app.groove.gtg

import app.groove.gtg.data.HunterJsonCodec
import app.groove.gtg.model.DailyQuestEntry
import app.groove.gtg.model.DailySessionLog
import app.groove.gtg.model.ExerciseCategory
import app.groove.gtg.model.ExerciseUnit
import app.groove.gtg.model.HunterEngine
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
        val names = list.map { it.name }.toSet()
        assertTrue(names.contains("Push-ups"))
        assertTrue(names.contains("Pull-ups"))
        assertTrue(names.contains("Chin-ups"))
        assertTrue(names.contains("Pike Push-ups"))
        assertTrue(names.contains("Squats"))
        assertTrue(names.contains("Reverse Crunch"))
        assertTrue(names.contains("Hanging Knee Raise"))
        assertTrue(names.contains("Plank"))

        val plank = list.first { it.name == "Plank" }
        assertEquals(ExerciseUnit.SECONDS, plank.unit)
        assertEquals(45, plank.dailyTarget)

        val pushups = list.first { it.name == "Push-ups" }
        val pullups = list.first { it.name == "Pull-ups" }
        val squats = list.first { it.name == "Squats" }
        assertTrue(squats.dailyTarget > pushups.dailyTarget)
        assertTrue(pushups.dailyTarget > pullups.dailyTarget)
    }

    @Test
    fun autoProgression_adjustsDailyTargetsForEasyPerfectAndHard() {
        val basePushups = HunterEngine.defaultExercises(100).first { it.id == "ex_pushups" } // 20 reps
        val basePullups = HunterEngine.defaultExercises(100).first { it.id == "ex_pullups" } // 5 reps
        val basePlank = HunterEngine.defaultExercises(100).first { it.id == "ex_plank" }     // 45 sec

        // EASY bumps up immediately
        val (easyPush, easyPushRes) = HunterEngine.computeAdjustment(basePushups, SessionFeeling.EASY, 100)
        assertEquals(22, easyPush.dailyTarget)
        assertEquals(2, easyPushRes.delta)

        val (easyPull, _) = HunterEngine.computeAdjustment(basePullups, SessionFeeling.EASY, 100)
        assertEquals(6, easyPull.dailyTarget)

        val (easyPlank, _) = HunterEngine.computeAdjustment(basePlank, SessionFeeling.EASY, 100)
        assertEquals(50, easyPlank.dailyTarget)

        // HARD auto-eases gently for recovery
        val (hardPush, _) = HunterEngine.computeAdjustment(basePushups, SessionFeeling.HARD, 100)
        assertEquals(18, hardPush.dailyTarget)

        val (hardPull, _) = HunterEngine.computeAdjustment(basePullups, SessionFeeling.HARD, 100)
        assertEquals(4, hardPull.dailyTarget)

        val (hardPlank, _) = HunterEngine.computeAdjustment(basePlank, SessionFeeling.HARD, 100)
        assertEquals(40, hardPlank.dailyTarget)

        // PERFECT uses safe daily micro-progression (every 2nd day for high-rep, every 3rd for low-rep)
        val (p1, r1) = HunterEngine.computeAdjustment(basePushups, SessionFeeling.PERFECT, 100)
        assertEquals(0, r1.delta)
        val (p2, r2) = HunterEngine.computeAdjustment(p1, SessionFeeling.PERFECT, 101)
        assertEquals(1, r2.delta)
        assertEquals(21, p2.dailyTarget)

        val (pull1, _) = HunterEngine.computeAdjustment(basePullups, SessionFeeling.PERFECT, 100)
        val (pull2, _) = HunterEngine.computeAdjustment(pull1, SessionFeeling.PERFECT, 101)
        val (pull3, pr3) = HunterEngine.computeAdjustment(pull2, SessionFeeling.PERFECT, 102)
        assertEquals(0, pull1.lastDelta)
        assertEquals(0, pull2.lastDelta)
        assertEquals(1, pr3.delta)
        assertEquals(6, pull3.dailyTarget)
    }

    @Test
    fun dailyFeedback_calibratesOncePerDayAndAwardsXp() {
        val state = HunterEngine.defaultState(todayEpochDay = 200)
        val (nextState, results, xpBonus) = HunterEngine.applyDailyFeedback(
            state = state,
            todayEpochDay = 200,
            feeling = SessionFeeling.EASY
        )
        assertEquals(8, results.size)
        assertEquals(HunterEngine.XP_FEEDBACK_BONUS, xpBonus)
        assertEquals(22, nextState.exercises.first { it.id == "ex_pushups" }.dailyTarget)

        // Second submission same day does not double-bump targets
        val (repeatState, _, repeatXp) = HunterEngine.applyDailyFeedback(
            state = nextState,
            todayEpochDay = 200,
            feeling = SessionFeeling.EASY
        )
        assertEquals(0, repeatXp)
        assertEquals(22, repeatState.exercises.first { it.id == "ex_pushups" }.dailyTarget)
    }

    @Test
    fun rankStreaksAndFormatting_workCorrectly() {
        val eRank = HunterEngine.rankInfo(0)
        assertEquals("E-RANK", eRank.rankLabel)
        assertEquals(1, eRank.level)

        val dRank = HunterEngine.rankInfo(450)
        assertEquals("D-RANK", dRank.rankLabel)
        assertEquals(3, dRank.level)

        val sessions = listOf(
            DailySessionLog(10, 8, 8, true),
            DailySessionLog(11, 8, 8, true),
            DailySessionLog(12, 5, 8, false),
            DailySessionLog(14, 8, 8, true),
            DailySessionLog(15, 8, 8, true)
        )
        assertEquals(2, HunterEngine.computeCurrentStreak(sessions, todayEpochDay = 15))
        assertEquals(3, HunterEngine.computeBestStreak(sessions))

        assertEquals("45s", HunterEngine.formatTarget(45, ExerciseUnit.SECONDS))
        assertEquals("1m 15s", HunterEngine.formatTarget(75, ExerciseUnit.SECONDS))
        assertEquals("00:45", HunterEngine.formatTimer(45))
        assertEquals("3:00 PM", HunterEngine.formatReminderTime(15, 0))
    }

    @Test
    fun projectionAndJsonRoundTrip_preserveState() {
        val base = HunterEngine.defaultState(todayEpochDay = 300)
        val pushups = base.exercises.first { it.id == "ex_pushups" }
        val points = HunterEngine.buildProjectionPoints(pushups, todayEpochDay = 300, horizonDays = 60)
        assertTrue(points.any { it.isForecast && it.dayOffset == 30 && it.value > 20f })
        assertTrue(HunterEngine.estimateDaysToGoal(pushups)!! > 0)

        val populated = base.copy(
            totalXp = 240,
            reminderHour = 15,
            reminderMinute = 30,
            questEntries = listOf(
                DailyQuestEntry(300, "ex_pushups", 20, 20, true, 1234567L)
            ),
            dailySessions = listOf(
                DailySessionLog(300, 1, 8, false, SessionFeeling.PERFECT, "Steady!", 25)
            )
        )
        val decoded = HunterJsonCodec.decode(HunterJsonCodec.encode(populated))
        assertNotNull(decoded)
        assertEquals(populated, decoded)
        assertEquals(ExerciseCategory.CORE, decoded!!.exercises.first { it.id == "ex_plank" }.category)
    }
}
