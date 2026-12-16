package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine
import com.selfcarehero.nativeapp.domain.GamificationAndRewardEngine
import com.selfcarehero.nativeapp.domain.RewardActionKind
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.RoadmapStep
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.domain.XpLimiterLedgerDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GamificationLimiterAndStoreTest {

    private val today = "2026-06-15" // Monday
    private val nowMs = 1_781_520_000_000L

    @Test
    fun dailyXpLimiterTapersThroughCalmGentleWindDownAndHardCap() {
        var state = AppState(
            v = 24,
            nodes = SeedDataFactory.initialNodes(),
            dailyXpSoftCap = 100,
            dailyXpHardCap = 200
        )

        // 0 XP awarded -> 100% Calm Pace
        val pace0 = GamificationAndRewardEngine.computeDailyPaceStatus(state, today)
        assertEquals(100, pace0.multiplierPercent)
        assertEquals("Calm Pace", pace0.tierLabel)

        val g1 = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.WORKOUT_COMPLETE,
            rawXp = 100,
            rawCoins = 5,
            eventNodeId = "wo_1",
            idempotencyKey = "wo_1",
            todayStr = today,
            nowMs = nowMs
        )
        assertEquals(100, g1.xpAwarded)
        assertEquals(5, g1.coinsAwarded)
        state = g1.nextState

        // At 100 (>= softCap 100, < taperStart 160) -> 50% Gentle Taper
        val pace1 = GamificationAndRewardEngine.computeDailyPaceStatus(state, today)
        assertEquals(50, pace1.multiplierPercent)
        assertEquals("Gentle Taper", pace1.tierLabel)

        val g2 = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.WORKOUT_COMPLETE,
            rawXp = 120,
            rawCoins = 4,
            eventNodeId = "wo_2",
            idempotencyKey = "wo_2",
            todayStr = today,
            nowMs = nowMs + 1000L
        )
        assertEquals(60, g2.xpAwarded)
        state = g2.nextState

        // At 160 (>= taperStart 160, < hardCap 200) -> 25% Deep Rest Wind-Down
        val pace2 = GamificationAndRewardEngine.computeDailyPaceStatus(state, today)
        assertEquals(25, pace2.multiplierPercent)
        assertEquals("Deep Rest Wind-Down", pace2.tierLabel)

        // Exhaust remaining 40 XP room up to hardCap 200
        val g3 = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.WORKOUT_COMPLETE,
            rawXp = 200,
            rawCoins = 4,
            eventNodeId = "wo_3",
            idempotencyKey = "wo_3",
            todayStr = today,
            nowMs = nowMs + 2000L
        )
        assertEquals(40, g3.xpAwarded)
        state = g3.nextState

        // At 200 (>= hardCap) -> 0% Daily Cap Reached
        val pace3 = GamificationAndRewardEngine.computeDailyPaceStatus(state, today)
        assertEquals(0, pace3.multiplierPercent)
        assertTrue(pace3.isCapReached)

        val capped = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.JOURNAL_ENTRY,
            rawXp = 20,
            rawCoins = 2,
            eventNodeId = "j_capped",
            idempotencyKey = "j_capped",
            todayStr = today,
            nowMs = nowMs + 3000L
        )
        assertEquals(0, capped.xpAwarded)
        assertEquals(0, capped.coinsAwarded)
        assertNotNull(capped.limitReason)

        // Milestone-exempt reward still grants full XP & Coins without inflating daily awardedXp
        val milestone = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = capped.nextState,
            kind = RewardActionKind.PERIOD_REVIEW,
            rawXp = 50,
            rawCoins = 10,
            eventNodeId = "pr_1",
            idempotencyKey = "pr_1",
            todayStr = today,
            nowMs = nowMs + 4000L
        )
        assertEquals(50, milestone.xpAwarded)
        assertEquals(10, milestone.coinsAwarded)
        assertEquals(200, GamificationAndRewardEngine.computeDailyPaceStatus(milestone.nextState, today).awardedXpToday)
    }

    @Test
    fun coinSoftAndHardCapsAndPerActionLimitsAndIdempotencyEnforced() {
        var state = AppState(
            v = 24,
            nodes = SeedDataFactory.initialNodes(),
            xpLimiterLedger = mapOf(
                today to XpLimiterLedgerDay(
                    dateStr = today,
                    rawXpEarned = 60,
                    awardedXp = 60,
                    coinsEarned = 20 // at DEFAULT_DAILY_COIN_SOFT_CAP
                )
            )
        )

        // Above coin soft cap (20): rawCoins=5 gets throttled to 1 coin
        val g1 = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.WORKOUT_COMPLETE,
            rawXp = 30,
            rawCoins = 5,
            eventNodeId = "wo_coin_taper",
            idempotencyKey = "same_key_once",
            todayStr = today,
            nowMs = nowMs
        )
        assertEquals(1, g1.coinsAwarded)
        assertEquals(30, g1.xpAwarded)
        state = g1.nextState

        // Same idempotencyKey blocked
        val duplicate = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.WORKOUT_COMPLETE,
            rawXp = 30,
            rawCoins = 5,
            eventNodeId = "wo_coin_taper",
            idempotencyKey = "same_key_once",
            todayStr = today,
            nowMs = nowMs + 500L
        )
        assertEquals(0, duplicate.xpAwarded)
        assertEquals(0, duplicate.coinsAwarded)

        // BREATH_PACER allows max 3/day
        repeat(3) { idx ->
            val bp = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = state,
                kind = RewardActionKind.BREATH_PACER,
                rawXp = 10,
                rawCoins = 1,
                eventNodeId = "bp_$idx",
                todayStr = today,
                nowMs = nowMs + 1000L + idx
            )
            assertEquals(10, bp.xpAwarded)
            state = bp.nextState
        }
        val fourthBreath = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.BREATH_PACER,
            rawXp = 10,
            rawCoins = 1,
            eventNodeId = "bp_4",
            todayStr = today,
            nowMs = nowMs + 2000L
        )
        assertEquals(0, fourthBreath.xpAwarded)
        assertEquals(0, fourthBreath.coinsAwarded)

        // TIME_BLOCK_CREATE has maxPerDay = 0 (anti-farm)
        val tbCreate = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.TIME_BLOCK_CREATE,
            rawXp = 15,
            rawCoins = 2,
            eventNodeId = "tb_c",
            todayStr = today,
            nowMs = nowMs + 3000L
        )
        assertEquals(0, tbCreate.xpAwarded)
        assertEquals(0, tbCreate.coinsAwarded)
    }

    @Test
    fun uncheckingHabitsPillarsAndRoadmapStepsReversesXpCoinsAndLedgerCleanly() {
        var state = AppState(
            v = 24,
            nodes = SeedDataFactory.initialNodes(),
            coins = 10,
            roadmapGoals = listOf(RoadmapGoal(id = "rg1", title = "Ship Milestone", status = "planned")),
            roadmapSteps = listOf(RoadmapStep(id = "rs1", goalId = "rg1", title = "Draft Spec", isCompleted = false))
        )
        state = GamificationAndRewardEngine.ensureWeeklyQuestsForCurrentWeek(state, today)

        // Habit toggle on + toggle off -> zero net XP, coins, or event leak
        val afterHabitOn = EcosystemCascadeAndUndoEngine.applyHabitToggledCascade(
            state = state,
            habitId = "w",
            customXp = 15,
            nowMs = nowMs,
            todayStr = today
        ).nextState
        assertTrue(afterHabitOn.ev.any { it.n == "w" && it.d == today })
        assertTrue(afterHabitOn.coins > 10)
        assertTrue(GamificationAndRewardEngine.computeDailyPaceStatus(afterHabitOn, today).awardedXpToday > 0)

        val afterHabitOff = EcosystemCascadeAndUndoEngine.applyHabitToggledCascade(
            state = afterHabitOn,
            habitId = "w",
            customXp = 15,
            nowMs = nowMs + 1000L,
            todayStr = today
        ).nextState
        assertFalse(afterHabitOff.ev.any { it.n == "w" && it.d == today })
        assertEquals(10, afterHabitOff.coins)
        assertEquals(0, GamificationAndRewardEngine.computeDailyPaceStatus(afterHabitOff, today).awardedXpToday)
        assertEquals(0, afterHabitOff.weeklyQuests.first { it.questType == "consistency" }.currentProgress)

        // Pillar toggle on + off
        val afterPillarOn = XpAndStreakEngine.togglePillar(afterHabitOff, "learn", today, nowMs + 2000L)
        assertEquals(11, afterPillarOn.coins)
        assertEquals(15, GamificationAndRewardEngine.computeDailyPaceStatus(afterPillarOn, today).awardedXpToday)
        val afterPillarOff = XpAndStreakEngine.togglePillar(afterPillarOn, "learn", today, nowMs + 3000L)
        assertEquals(10, afterPillarOff.coins)
        assertEquals(0, GamificationAndRewardEngine.computeDailyPaceStatus(afterPillarOff, today).awardedXpToday)

        // Roadmap step toggle on + off
        val rmOn = CrossHubSynergyEngine.applyRoadmapStepToggleCascade(afterPillarOff, "rs1", today, nowMs + 4000L)
        assertEquals(15, rmOn.xpDelta)
        assertTrue(rmOn.nextState.roadmapSteps.first().isCompleted)
        val rmOff = CrossHubSynergyEngine.applyRoadmapStepToggleCascade(rmOn.nextState, "rs1", today, nowMs + 5000L)
        assertFalse(rmOff.nextState.roadmapSteps.first().isCompleted)
        assertFalse(rmOff.nextState.ev.any { it.n == "rs1" && it.d == today })
        assertEquals(0, GamificationAndRewardEngine.computeDailyPaceStatus(rmOff.nextState, today).awardedXpToday)
    }

    @Test
    fun rewardStoreCrudCooldownShieldRedemptionAndHistoryWorkEndToEnd() {
        var state = GamificationAndRewardEngine.ensureStarterCatalogIfEmpty(
            AppState(v = 24, coins = 50, restDayTokens = 0)
        )
        assertEquals(5, state.rewardShop.size)
        assertTrue(state.starterRewardsInitialized == true)

        // Validation rejects empty title
        val invalidSave = GamificationAndRewardEngine.saveRewardItem(
            state = state,
            id = null,
            title = "   ",
            cost = 10,
            icon = "🎁",
            description = null,
            category = "treat",
            cooldownHours = 0,
            nowMs = nowMs
        )
        assertFalse(invalidSave.success)

        // Create custom reward with 12h cooldown
        val created = GamificationAndRewardEngine.saveRewardItem(
            state = state,
            id = null,
            title = "Vinyl Listening Hour",
            cost = 12,
            icon = "🎧",
            description = "Uninterrupted album session",
            category = "ritual",
            cooldownHours = 12,
            nowMs = nowMs
        )
        assertTrue(created.success)
        state = created.nextState
        val customId = state.rewardShop.first { it.title == "Vinyl Listening Hour" }.id

        // Redeem custom reward -> deducts coins, records history, starts 12h cooldown
        val redeemed = GamificationAndRewardEngine.redeemReward(state, customId, nowMs + 10_000L, today)
        assertTrue(redeemed.success)
        state = redeemed.nextState
        assertEquals(38, state.coins)
        assertEquals(1, state.rewardHistory.orEmpty().size)

        // Immediate repeat blocked by cooldown
        val blockedCooldown = GamificationAndRewardEngine.redeemReward(state, customId, nowMs + 20_000L, today)
        assertFalse(blockedCooldown.success)
        assertTrue(blockedCooldown.message.contains("cools down"))

        // After 13h cooldown clears
        val afterWait = GamificationAndRewardEngine.redeemReward(
            state,
            customId,
            nowMs + 13L * 3_600_000L,
            today
        )
        assertTrue(afterWait.success)
        state = afterWait.nextState
        assertEquals(26, state.coins)

        // Redeem Rest-Day Shield -> increments restDayTokens
        val shieldRedeem = GamificationAndRewardEngine.redeemReward(
            state = state,
            rewardId = "rw_starter_shield",
            nowMs = nowMs + 14L * 3_600_000L,
            todayStr = today
        )
        assertTrue(shieldRedeem.success)
        state = shieldRedeem.nextState
        assertEquals(1, state.restDayTokens)
        assertEquals(11, state.coins)

        // Delete custom reward & ensure starter catalog stays non-repopulated if deleted
        val deleted = GamificationAndRewardEngine.deleteRewardItem(state, customId)
        assertTrue(deleted.success)
        assertFalse(deleted.nextState.rewardShop.any { it.id == customId })
    }

    @Test
    fun weeklyQuestsAndHabitCommitmentContractsCompleteProtectAndSettleCleanly() {
        var state = AppState(
            v = 24,
            nodes = SeedDataFactory.initialNodes(),
            coins = 40,
            usedRestDays = listOf("2026-06-16")
        )
        state = GamificationAndRewardEngine.ensureWeeklyQuestsForCurrentWeek(state, today)
        assertEquals(4, state.weeklyQuests.size)

        // Advance focus quest (target 3) and claim idempotently
        val focusQuest = state.weeklyQuests.first { it.questType == "focus" }
        state = GamificationAndRewardEngine.recordQuestProgress(state, setOf("focus"), amount = 3, todayStr = today)
        assertTrue(state.weeklyQuests.first { it.id == focusQuest.id }.isCompleted)

        val claim = GamificationAndRewardEngine.claimWeeklyQuest(state, focusQuest.id, nowMs, today)
        assertTrue(claim.success)
        assertEquals(focusQuest.rewardXp, claim.xpAwarded)
        assertEquals(focusQuest.rewardCoins, claim.coinsAwarded)
        state = claim.nextState
        assertFalse(GamificationAndRewardEngine.claimWeeklyQuest(state, focusQuest.id, nowMs + 1000L, today).success)

        // Habit Commitment Contract: stake 10 coins for 3 days (1.5x multiplier -> 15 coins gross)
        val coinsBeforeStake = state.coins
        val createdContract = GamificationAndRewardEngine.createHabitContract(
            state = state,
            habitId = "w",
            targetDays = 3,
            stakedCoins = 10,
            todayStr = today,
            nowMs = nowMs
        )
        assertTrue(createdContract.success)
        state = createdContract.nextState
        assertEquals(coinsBeforeStake - 10, state.coins)
        assertEquals(10, state.penaltyVaultCoins)

        // Day 1 complete
        state = GamificationAndRewardEngine.recordHabitContractProgress(state, "w", "2026-06-15", nowMs)
        // Day 2 ("2026-06-16") is in usedRestDays -> evaluate on Day 3 stays active & protected!
        state = GamificationAndRewardEngine.evaluateHabitContracts(state, "2026-06-17")
        assertEquals("active", state.habitContracts.first().status)
        assertTrue("2026-06-16" in state.habitContracts.first().protectedDates)

        // Complete Days 2 & 3 -> contract wins & releases vault with 1.5x payout (15 coins)
        state = GamificationAndRewardEngine.recordHabitContractProgress(state, "w", "2026-06-17", nowMs + 10_000L)
        state = GamificationAndRewardEngine.recordHabitContractProgress(state, "w", "2026-06-18", nowMs + 20_000L)
        assertEquals("won", state.habitContracts.first().status)
        assertEquals(0, state.penaltyVaultCoins)
        assertEquals(coinsBeforeStake + 5, state.coins) // -10 staked + 15 gross = +5 net profit

        // Second contract forfeit after 2 unprotected missed days
        val c2 = GamificationAndRewardEngine.createHabitContract(state, "j", targetDays = 7, stakedCoins = 10, todayStr = "2026-06-18", nowMs = nowMs + 30_000L)
        assertTrue(c2.success)
        val after3DaysMissing = GamificationAndRewardEngine.evaluateHabitContracts(c2.nextState, "2026-06-21")
        assertEquals("forfeited", after3DaysMissing.habitContracts.first().status)
        assertEquals(0, after3DaysMissing.penaltyVaultCoins)

        // Compassionate cancellation refunds 50%
        val c3 = GamificationAndRewardEngine.createHabitContract(after3DaysMissing, "j", targetDays = 7, stakedCoins = 10, todayStr = "2026-06-21", nowMs = nowMs + 40_000L)
        assertTrue(c3.success)
        val cancelled = GamificationAndRewardEngine.cancelHabitContract(c3.nextState, c3.nextState.habitContracts.first().id)
        assertTrue(cancelled.success)
        assertEquals(after3DaysMissing.coins - 5, cancelled.nextState.coins)
        assertEquals(0, cancelled.nextState.penaltyVaultCoins)
    }
}
