package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DailyThreeStreakInfo
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.SM2Algorithm
import com.selfcarehero.nativeapp.domain.SM2ReviewInput
import com.selfcarehero.nativeapp.domain.SM2State
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.SpacedRepetitionEngine
import com.selfcarehero.nativeapp.domain.WeeklyQuest
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class XpStreakAndSm2Test {
    private val fixedClock = Clock.fixed(Instant.parse("2026-05-15T12:00:00Z"), ZoneId.of("UTC"))

    @Test
    fun xpProgressionUsesInitial35OffsetAndLevel100Step() {
        val empty = XpAndStreakEngine.computeProgression(emptyList())
        assertEquals(35, empty.totalXp)
        assertEquals(1, empty.level)
        assertEquals(35, empty.currentXp)
        assertEquals(100, empty.neededXp)
        assertEquals("Novice Sentinel", empty.rankTitle)

        val levelUpCheck = XpAndStreakEngine.crossedLevelUp(
            listOf(EventRecord(t = 1L, d = "2026-05-15", n = "w", c = 1, x = 60)),
            deltaXp = 15
        )
        assertTrue(levelUpCheck.first)
        assertEquals(2, levelUpCheck.second.level)
        assertEquals("Apprentice Bloom", levelUpCheck.second.rankTitle)
    }

    @Test
    fun togglePillarIncrementsDailyThreeOncePerDayAndSupportsToggleOff() {
        var state = AppState(
            v = 24,
            nodes = SeedDataFactory.initialNodes(),
            dailyThreeStreak = DailyThreeStreakInfo(cur = 2, best = 5, lastCompletedDate = "2026-05-14")
        )
        state = XpAndStreakEngine.togglePillar(state, "learn", "2026-05-15", 1000L)
        state = XpAndStreakEngine.togglePillar(state, "build", "2026-05-15", 2000L)
        assertEquals(2, state.dailyThreeStreak.cur)

        state = XpAndStreakEngine.togglePillar(state, "body", "2026-05-15", 3000L)
        assertEquals(3, state.dailyThreeStreak.cur)
        assertEquals("2026-05-15", state.dailyThreeStreak.lastCompletedDate)

        // Repeating same day should NOT double-increment streak
        state = XpAndStreakEngine.togglePillar(state, "body", "2026-05-15", 4000L) // off
        state = XpAndStreakEngine.togglePillar(state, "body", "2026-05-15", 5000L) // on
        assertEquals(3, state.dailyThreeStreak.cur)
    }

    @Test
    fun toggleHabitAndRestDayAndMvdFilteringWorkAsSpecified() {
        var state = AppState(
            v = 24,
            nodes = SeedDataFactory.initialNodes(),
            restDayTokens = 1,
            mvdModeEnabled = true,
            mvdEssentialTaskIds = listOf("w", "j"),
            weeklyQuests = listOf(
                WeeklyQuest(id = "q1", title = "Vitality", targetCount = 1, questType = "vitality")
            )
        )
        state = XpAndStreakEngine.toggleHabit(state, "w", customXp = 15, todayStr = "2026-05-15", nowMs = 100L)
        assertEquals(1, state.ev.size)
        assertTrue(state.weeklyQuests.first().isCompleted)

        // Toggle off removes today's event
        state = XpAndStreakEngine.toggleHabit(state, "w", customXp = 15, todayStr = "2026-05-15", nowMs = 200L)
        assertTrue(state.ev.isEmpty())

        // Rest day token increments streak & spends token
        val afterShield = XpAndStreakEngine.useRestDayToken(state, "2026-05-15")
        assertNotNull(afterShield)
        assertEquals(0, afterShield!!.restDayTokens)
        assertNull(XpAndStreakEngine.useRestDayToken(afterShield, "2026-05-16"))

        // MVD filters down to essential IDs + critical importance
        val mvdNodes = XpAndStreakEngine.getVisibleHabitsForMode(state)
        assertTrue(mvdNodes.any { it.id == "w" })
        assertTrue(mvdNodes.any { it.id == "j" })
        assertFalse(mvdNodes.any { it.id == "b3" }) // low importance, not essential
    }

    @Test
    fun comebackBonusTriggersAtTwoOrMoreMissedDays() {
        assertNull(XpAndStreakEngine.evaluateComebackBonus("2026-05-14", "2026-05-15"))
        val bonus = XpAndStreakEngine.evaluateComebackBonus("2026-05-12", "2026-05-15")
        assertNotNull(bonus)
        assertEquals(3, bonus!!.missedDays)
        assertEquals(45, bonus.bonusXp)
        assertEquals(9, bonus.bonusCoins)
    }

    @Test
    fun sm2AlgorithmAndSpacedRepetitionEngineMatchFormulas() {
        val r1 = SM2Algorithm.calculate(SM2State(), grade = 5, clock = fixedClock)
        assertEquals(1, r1.repetitions)
        assertEquals(1, r1.intervalDays)
        assertEquals(2.6, r1.easeFactor, 0.001)

        val r2 = SM2Algorithm.calculate(
            SM2State(repetitions = r1.repetitions, intervalDays = r1.intervalDays, easeFactor = r1.easeFactor),
            grade = 4,
            clock = fixedClock
        )
        assertEquals(2, r2.repetitions)
        assertEquals(6, r2.intervalDays)

        val failed = SM2Algorithm.calculate(
            SM2State(repetitions = 4, intervalDays = 30, easeFactor = 2.5),
            grade = 1,
            clock = fixedClock
        )
        assertEquals(0, failed.repetitions)
        assertEquals(1, failed.intervalDays)

        val masteryOut = SpacedRepetitionEngine.calculateSM2(
            SM2ReviewInput(grade = 5, repetitions = 5, easeFactor = 2.5, intervalDays = 30),
            fromDateStr = "2026-05-15",
            clock = fixedClock
        )
        assertEquals("mastered", masteryOut.masteryLevel)
        assertTrue(masteryOut.intervalDays >= 60)

        val dueItems = SpacedRepetitionEngine.getDueLearnedItems(
            listOf(
                LearnedItem(id = "due", nextReviewDate = "2026-05-15"),
                LearnedItem(id = "future", nextReviewDate = "2026-05-20")
            ),
            todayStr = "2026-05-15",
            clock = fixedClock
        )
        assertEquals(listOf("due"), dueItems.map { it.id })
    }

    @Test
    fun focusSessionRewardsAndPlannedVsActualMatchSpec() {
        val rewards = XpAndStreakEngine.calculateFocusRewards(45, "completed")
        assertEquals(38, rewards.xp)
        assertEquals(3, rewards.coins)

        val cmp = XpAndStreakEngine.computePlannedVsActualComparison(60, 45, "completed", null)
        assertEquals(-15, cmp.differenceMinutes)
        assertEquals("15m under planned duration", cmp.differenceLabel)
        assertEquals("None", cmp.notes)

        assertEquals("05:09", XpAndStreakEngine.formatTimeRemaining(309))
    }
}
