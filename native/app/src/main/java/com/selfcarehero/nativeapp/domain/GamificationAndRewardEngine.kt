package com.selfcarehero.nativeapp.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Unified subtle-gamification engine for Cairn:
 * 1) Daily XP & Coin Limiter (soft taper + hard cap + anti-farm idempotency + clean reversals)
 * 2) Canonical XP & Coin Reward Table across all hubs
 * 3) Reward Store (starter catalog, CRUD, cooldowns, Rest-Day Shield redemption, history)
 * 4) Weekly Quests (weekly cycle generation, cross-hub increments, claiming)
 * 5) Habit Commitment Contracts & Vault (stake, rest-day shield protection, payout/forfeit)
 */
enum class RewardActionKind(
    val actionKey: String,
    val maxPerDay: Int? = null,
    val isMilestoneExempt: Boolean = false
) {
    HABIT_CHECK("habit_check"),
    HABIT_DELTA("habit_delta"),
    PILLAR_CHECK("pillar_check"),
    FOCUS_SESSION("focus_session"),
    TIME_BLOCK_CREATE("time_block_create", maxPerDay = 0),
    TIME_BLOCK_COMPLETE("time_block_complete"),
    TIME_BLOCK_CHECKIN("time_block_checkin"),
    LIFE_SYSTEM_ACTION("life_system_action"),
    LIFE_SYSTEM_REVIEW("life_system_review", maxPerDay = 4),
    LIFE_SYSTEM_WEEKLY_REVIEW("life_system_weekly_review", isMilestoneExempt = true),
    WORKOUT_COMPLETE("workout_complete"),
    READING_LOG("reading_log"),
    COURSE_LESSON("course_lesson"),
    COURSE_COMPLETE("course_complete", isMilestoneExempt = true),
    ROADMAP_STEP("roadmap_step"),
    TARGET_PROGRESS("target_progress"),
    COMPOUNDING_DELTA("compounding_delta"),
    RELATIONSHIP_CHECKIN("relationship_checkin"),
    GOOD_DEED("good_deed"),
    RECALL_REVIEW("recall_review"),
    FEYNMAN_CAPTURE("feynman_capture", maxPerDay = 5),
    FEYNMAN_MASTERY("feynman_mastery"),
    JOURNAL_ENTRY("journal_entry", maxPerDay = 4),
    VIRTUE_TOGGLE("virtue_toggle", maxPerDay = 13),
    VIRTUE_REFLECTION("virtue_reflection", maxPerDay = 1),
    URGE_SURF("urge_surf", maxPerDay = 5),
    ANTIGOAL_CLEAN_DAY("antigoal_clean_day"),
    BREATH_PACER("breath_pacer", maxPerDay = 3),
    ROUTINE_COMPLETE("routine_complete"),
    ALARM_COMPLETE("alarm_complete"),
    PERIOD_REVIEW("period_review", isMilestoneExempt = true),
    TRANSFORMATION_CYCLE("transformation_cycle", isMilestoneExempt = true),
    WEEKLY_QUEST_CLAIM("weekly_quest_claim", isMilestoneExempt = true),
    CONTRACT_PAYOUT("contract_payout", isMilestoneExempt = true),
    COMEBACK_BONUS("comeback_bonus", isMilestoneExempt = true)
}

data class DailyPaceSnapshot(
    val dateStr: String,
    val rawXpToday: Int,
    val awardedXpToday: Int,
    val softCap: Int,
    val hardCap: Int,
    val multiplierPercent: Int,
    val coinsToday: Int,
    val coinCap: Int,
    val tierLabel: String,
    val isCapReached: Boolean
)

data class RewardGrantOutcome(
    val nextState: AppState,
    val xpAwarded: Int,
    val coinsAwarded: Int,
    val rawXpRequested: Int,
    val rawCoinsRequested: Int,
    val multiplierPercent: Int,
    val paceLabel: String,
    val limitReason: String? = null
)

data class RewardActionSpec(
    val baseXp: Int,
    val baseCoins: Int
)

data class RewardStoreActionResult(
    val nextState: AppState,
    val success: Boolean,
    val message: String,
    val entry: RewardRedemptionEntry? = null
)

data class WeeklyQuestClaimResult(
    val nextState: AppState,
    val success: Boolean,
    val message: String,
    val xpAwarded: Int = 0,
    val coinsAwarded: Int = 0
)

data class HabitContractOutcome(
    val nextState: AppState,
    val success: Boolean,
    val message: String,
    val bonusCoinsEarned: Int = 0
)

object GamificationAndRewardEngine {

    const val DEFAULT_DAILY_XP_SOFT_CAP: Int = 150
    const val DEFAULT_DAILY_XP_HARD_CAP: Int = 300
    const val DEFAULT_DAILY_COIN_SOFT_CAP: Int = 20
    const val DEFAULT_DAILY_COIN_HARD_CAP: Int = 30
    const val MAX_LEDGER_DAYS: Int = 45
    const val MAX_REWARD_HISTORY: Int = 60

    fun resolveSoftCap(state: AppState): Int =
        (state.dailyXpSoftCap ?: DEFAULT_DAILY_XP_SOFT_CAP).coerceIn(60, 600)

    fun resolveHardCap(state: AppState): Int {
        val soft = resolveSoftCap(state)
        return (state.dailyXpHardCap ?: DEFAULT_DAILY_XP_HARD_CAP).coerceIn(soft + 50, 1200)
    }

    fun baseRewardFor(kind: RewardActionKind, modifierInt: Int = 0, flag: Boolean = false): RewardActionSpec {
        return when (kind) {
            RewardActionKind.HABIT_CHECK -> RewardActionSpec(baseXp = if (modifierInt > 0) modifierInt else 15, baseCoins = 2)
            RewardActionKind.HABIT_DELTA -> RewardActionSpec(
                baseXp = if (modifierInt > 0) modifierInt else 10,
                baseCoins = 1
            )
            RewardActionKind.PILLAR_CHECK -> RewardActionSpec(baseXp = 15, baseCoins = 1)
            RewardActionKind.FOCUS_SESSION -> RewardActionSpec(
                baseXp = max(5, modifierInt),
                baseCoins = if (flag) 3 else 1
            )
            RewardActionKind.TIME_BLOCK_CREATE -> RewardActionSpec(baseXp = 0, baseCoins = 0)
            RewardActionKind.TIME_BLOCK_COMPLETE -> RewardActionSpec(baseXp = 15, baseCoins = 2)
            RewardActionKind.TIME_BLOCK_CHECKIN -> RewardActionSpec(baseXp = 20, baseCoins = 3)
            RewardActionKind.LIFE_SYSTEM_ACTION -> when (modifierInt) {
                3 -> RewardActionSpec(baseXp = 35, baseCoins = 3)
                2 -> RewardActionSpec(baseXp = 25, baseCoins = 1)
                else -> RewardActionSpec(baseXp = 15, baseCoins = 1)
            }
            RewardActionKind.LIFE_SYSTEM_REVIEW -> RewardActionSpec(baseXp = 15, baseCoins = 3)
            RewardActionKind.LIFE_SYSTEM_WEEKLY_REVIEW -> RewardActionSpec(baseXp = 25, baseCoins = 5)
            RewardActionKind.WORKOUT_COMPLETE -> RewardActionSpec(
                baseXp = max(25, modifierInt),
                baseCoins = if (flag) 7 else 5
            )
            RewardActionKind.READING_LOG -> RewardActionSpec(
                baseXp = max(15, 10 + modifierInt / 2),
                baseCoins = 3
            )
            RewardActionKind.COURSE_LESSON -> RewardActionSpec(
                baseXp = max(18, 12 + modifierInt / 3),
                baseCoins = 3
            )
            RewardActionKind.COURSE_COMPLETE -> RewardActionSpec(baseXp = 50, baseCoins = 10)
            RewardActionKind.ROADMAP_STEP -> RewardActionSpec(baseXp = 15, baseCoins = 0)
            RewardActionKind.TARGET_PROGRESS -> RewardActionSpec(baseXp = 15, baseCoins = 2)
            RewardActionKind.COMPOUNDING_DELTA -> RewardActionSpec(baseXp = 15, baseCoins = 0)
            RewardActionKind.RELATIONSHIP_CHECKIN -> RewardActionSpec(baseXp = 15, baseCoins = 2)
            RewardActionKind.GOOD_DEED -> RewardActionSpec(baseXp = 15, baseCoins = 2)
            RewardActionKind.RECALL_REVIEW -> RewardActionSpec(baseXp = max(10, modifierInt), baseCoins = if (flag) 3 else 2)
            RewardActionKind.FEYNMAN_CAPTURE -> RewardActionSpec(baseXp = 10, baseCoins = 2)
            RewardActionKind.FEYNMAN_MASTERY -> RewardActionSpec(baseXp = 15, baseCoins = 2)
            RewardActionKind.JOURNAL_ENTRY -> RewardActionSpec(baseXp = 20, baseCoins = 2)
            RewardActionKind.VIRTUE_TOGGLE -> RewardActionSpec(baseXp = 5, baseCoins = 0)
            RewardActionKind.VIRTUE_REFLECTION -> RewardActionSpec(baseXp = 15, baseCoins = 0)
            RewardActionKind.URGE_SURF -> RewardActionSpec(
                baseXp = if (flag) 25 else 10,
                baseCoins = if (flag) 4 else 1
            )
            RewardActionKind.ANTIGOAL_CLEAN_DAY -> RewardActionSpec(baseXp = 10, baseCoins = 1)
            RewardActionKind.BREATH_PACER -> RewardActionSpec(baseXp = 10, baseCoins = 1)
            RewardActionKind.ROUTINE_COMPLETE -> RewardActionSpec(baseXp = 30, baseCoins = 5)
            RewardActionKind.ALARM_COMPLETE -> RewardActionSpec(baseXp = 20, baseCoins = 3)
            RewardActionKind.PERIOD_REVIEW -> RewardActionSpec(baseXp = 50, baseCoins = 10)
            RewardActionKind.TRANSFORMATION_CYCLE -> RewardActionSpec(baseXp = 50, baseCoins = 10)
            RewardActionKind.WEEKLY_QUEST_CLAIM -> RewardActionSpec(baseXp = 45, baseCoins = 10)
            RewardActionKind.CONTRACT_PAYOUT -> RewardActionSpec(baseXp = 30, baseCoins = max(0, modifierInt))
            RewardActionKind.COMEBACK_BONUS -> RewardActionSpec(baseXp = 30, baseCoins = 5)
        }
    }

    fun computeDailyPaceStatus(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr()
    ): DailyPaceSnapshot {
        val softCap = resolveSoftCap(state)
        val hardCap = resolveHardCap(state)
        val day = state.xpLimiterLedger.orEmpty()[todayStr] ?: XpLimiterLedgerDay(dateStr = todayStr)
        val awarded = day.awardedXp.coerceAtLeast(0)
        val taperStart = softCap + ((hardCap - softCap) * 0.6).roundToInt()

        val (mult, label) = when {
            awarded >= hardCap -> 0 to "Daily Cap Reached"
            awarded >= taperStart -> 25 to "Deep Rest Wind-Down"
            awarded >= softCap -> 50 to "Gentle Taper"
            else -> 100 to "Calm Pace"
        }
        return DailyPaceSnapshot(
            dateStr = todayStr,
            rawXpToday = day.rawXpEarned.coerceAtLeast(0),
            awardedXpToday = awarded,
            softCap = softCap,
            hardCap = hardCap,
            multiplierPercent = mult,
            coinsToday = day.coinsEarned.coerceAtLeast(0),
            coinCap = DEFAULT_DAILY_COIN_HARD_CAP,
            tierLabel = label,
            isCapReached = awarded >= hardCap
        )
    }

    /**
     * Evaluates daily pacing limits + per-day action limits + idempotency keys,
     * emits an EventRecord if awardedXp > 0 (when [emitEventRecord] = true),
     * increments state.coins safely, and records exact granted amounts in xpLimiterLedger.
     */
    fun evaluateAndApplyReward(
        state: AppState,
        kind: RewardActionKind,
        rawXp: Int,
        rawCoins: Int,
        eventNodeId: String,
        idempotencyKey: String? = null,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis(),
        emitEventRecord: Boolean = true,
        eventCount: Int = 1
    ): RewardGrantOutcome {
        val safeRawXp = rawXp.coerceAtLeast(0)
        val safeRawCoins = rawCoins.coerceAtLeast(0)
        val currentLedger = state.xpLimiterLedger.orEmpty().toMutableMap()
        val day = currentLedger[todayStr] ?: XpLimiterLedgerDay(dateStr = todayStr)
        val pace = computeDailyPaceStatus(state, todayStr)

        if (!idempotencyKey.isNullOrBlank() && idempotencyKey in day.awardedKeys) {
            return RewardGrantOutcome(
                nextState = state,
                xpAwarded = 0,
                coinsAwarded = 0,
                rawXpRequested = safeRawXp,
                rawCoinsRequested = safeRawCoins,
                multiplierPercent = pace.multiplierPercent,
                paceLabel = pace.tierLabel,
                limitReason = "Already rewarded today"
            )
        }

        val actionCount = day.actionCounts[kind.actionKey] ?: 0
        val actionLimit = kind.maxPerDay
        if (actionLimit != null && actionCount >= actionLimit) {
            val updatedKeys = if (!idempotencyKey.isNullOrBlank()) (day.awardedKeys + idempotencyKey).distinct() else day.awardedKeys
            val nextDay = day.copy(awardedKeys = updatedKeys)
            currentLedger[todayStr] = nextDay
            return RewardGrantOutcome(
                nextState = state.copy(xpLimiterLedger = pruneLedger(currentLedger)),
                xpAwarded = 0,
                coinsAwarded = 0,
                rawXpRequested = safeRawXp,
                rawCoinsRequested = safeRawCoins,
                multiplierPercent = pace.multiplierPercent,
                paceLabel = pace.tierLabel,
                limitReason = "Calm daily pacing limit reached for ${kind.actionKey.replace('_', ' ')}"
            )
        }

        val (awardedXp, awardedCoins, reason) = if (kind.isMilestoneExempt) {
            Triple(safeRawXp, safeRawCoins, null)
        } else {
            val xpRoom = (pace.hardCap - pace.awardedXpToday).coerceAtLeast(0)
            val scaledXp = if (safeRawXp == 0 || pace.multiplierPercent == 0 || xpRoom == 0) {
                0
            } else {
                max(1, ((safeRawXp * pace.multiplierPercent) / 100.0).roundToInt()).coerceAtMost(xpRoom)
            }

            val coinRoom = (DEFAULT_DAILY_COIN_HARD_CAP - pace.coinsToday).coerceAtLeast(0)
            val scaledCoins = when {
                safeRawCoins == 0 || coinRoom == 0 -> 0
                pace.coinsToday >= DEFAULT_DAILY_COIN_SOFT_CAP -> min(1, safeRawCoins).coerceAtMost(coinRoom)
                pace.multiplierPercent == 0 -> 0
                else -> safeRawCoins.coerceAtMost(coinRoom)
            }
            val limitMsg = when {
                xpRoom == 0 && safeRawXp > 0 -> "Daily XP cap reached (${pace.hardCap} XP) — saved without grind"
                pace.multiplierPercent < 100 && safeRawXp > 0 -> "${pace.tierLabel} (${pace.multiplierPercent}% XP)"
                else -> null
            }
            Triple(scaledXp, scaledCoins, limitMsg)
        }

        val nextActionCounts = day.actionCounts.toMutableMap().apply {
            put(kind.actionKey, actionCount + 1)
        }
        val nextKeys = if (!idempotencyKey.isNullOrBlank()) (day.awardedKeys + idempotencyKey).distinct() else day.awardedKeys
        val nextXpByKey = if (!idempotencyKey.isNullOrBlank()) {
            day.awardedXpByKey + (idempotencyKey to awardedXp)
        } else day.awardedXpByKey
        val nextCoinsByKey = if (!idempotencyKey.isNullOrBlank()) {
            day.awardedCoinsByKey + (idempotencyKey to awardedCoins)
        } else day.awardedCoinsByKey

        val nextDay = day.copy(
            rawXpEarned = day.rawXpEarned + safeRawXp,
            awardedXp = day.awardedXp + if (kind.isMilestoneExempt) 0 else awardedXp,
            coinsEarned = day.coinsEarned + if (kind.isMilestoneExempt) 0 else awardedCoins,
            actionCounts = nextActionCounts,
            awardedKeys = nextKeys,
            awardedXpByKey = nextXpByKey,
            awardedCoinsByKey = nextCoinsByKey
        )
        currentLedger[todayStr] = nextDay

        val nextEv = if (emitEventRecord && (awardedXp > 0 || kind == RewardActionKind.HABIT_CHECK || kind == RewardActionKind.HABIT_DELTA || kind == RewardActionKind.PILLAR_CHECK)) {
            state.ev + EventRecord(
                t = nowMs,
                d = todayStr,
                n = eventNodeId,
                c = eventCount.coerceAtLeast(1),
                x = awardedXp
            )
        } else {
            state.ev
        }

        val nextState = state.copy(
            ev = nextEv,
            coins = max(0, state.coins + awardedCoins),
            xpLimiterLedger = pruneLedger(currentLedger)
        )
        return RewardGrantOutcome(
            nextState = nextState,
            xpAwarded = awardedXp,
            coinsAwarded = awardedCoins,
            rawXpRequested = safeRawXp,
            rawCoinsRequested = safeRawCoins,
            multiplierPercent = if (kind.isMilestoneExempt) 100 else pace.multiplierPercent,
            paceLabel = pace.tierLabel,
            limitReason = reason
        )
    }

    /**
     * Reverses XP & Coins granted under [idempotencyKey] cleanly when an item is unchecked/reopened.
     */
    fun reverseAwardedAction(
        state: AppState,
        kind: RewardActionKind,
        idempotencyKey: String,
        todayStr: String = DateTimeUtils.todayStr(),
        fallbackCoinsToSubtract: Int = 0
    ): AppState {
        val currentLedger = state.xpLimiterLedger.orEmpty().toMutableMap()
        val day = currentLedger[todayStr]
        if (day == null) {
            return state.copy(coins = max(0, state.coins - fallbackCoinsToSubtract.coerceAtLeast(0)))
        }
        val recordedXp = day.awardedXpByKey[idempotencyKey] ?: 0
        val recordedCoins = day.awardedCoinsByKey[idempotencyKey] ?: fallbackCoinsToSubtract.coerceAtLeast(0)
        val prevCount = day.actionCounts[kind.actionKey] ?: 0
        val nextCounts = day.actionCounts.toMutableMap().apply {
            if (prevCount > 1) put(kind.actionKey, prevCount - 1) else remove(kind.actionKey)
        }
        val nextDay = day.copy(
            awardedXp = max(0, day.awardedXp - recordedXp),
            coinsEarned = max(0, day.coinsEarned - recordedCoins),
            actionCounts = nextCounts,
            awardedKeys = day.awardedKeys.filterNot { it == idempotencyKey },
            awardedXpByKey = day.awardedXpByKey - idempotencyKey,
            awardedCoinsByKey = day.awardedCoinsByKey - idempotencyKey
        )
        currentLedger[todayStr] = nextDay
        return state.copy(
            coins = max(0, state.coins - recordedCoins),
            xpLimiterLedger = pruneLedger(currentLedger)
        )
    }

    private fun pruneLedger(map: Map<String, XpLimiterLedgerDay>): Map<String, XpLimiterLedgerDay> {
        if (map.size <= MAX_LEDGER_DAYS) return map
        val keepKeys = map.keys.sortedDescending().take(MAX_LEDGER_DAYS).toSet()
        return map.filterKeys { it in keepKeys }
    }

    fun formatRewardSuffix(outcome: RewardGrantOutcome): String {
        val xpPart = if (outcome.xpAwarded > 0) "+${outcome.xpAwarded} XP" else "0 XP (daily cap)"
        val coinPart = if (outcome.coinsAwarded > 0) ", +${outcome.coinsAwarded} 🪙" else ""
        val paceTag = if (outcome.multiplierPercent in 1..99 && outcome.xpAwarded > 0) {
            " · ${outcome.multiplierPercent}% pace"
        } else ""
        return "($xpPart$coinPart$paceTag)"
    }

    // === REWARD STORE ENGINE ===

    fun starterRewardsCatalog(): List<RewardItem> = listOf(
        RewardItem(
            id = "rw_starter_shield",
            title = "Rest-Day Streak Shield",
            cost = 15,
            icon = "🛡️",
            redeemedCount = 0,
            description = "Protect your streak on low-energy, travel, or recovery days without losing momentum.",
            category = "utility",
            effectKey = "rest_shield",
            cooldownHours = 0,
            isStarter = true
        ),
        RewardItem(
            id = "rw_starter_tea",
            title = "Mindful Tea or Coffee Ritual",
            cost = 8,
            icon = "☕",
            redeemedCount = 0,
            description = "Ten unhurried minutes with a warm drink and zero screens.",
            category = "ritual",
            cooldownHours = 12,
            isStarter = true
        ),
        RewardItem(
            id = "rw_starter_break",
            title = "Guilt-Free 30m Unplugged Break",
            cost = 12,
            icon = "🌿",
            redeemedCount = 0,
            description = "Step away for music, a walk outside, or quiet rest.",
            category = "treat",
            cooldownHours = 12,
            isStarter = true
        ),
        RewardItem(
            id = "rw_starter_evening",
            title = "Evening Movie or Game Pass",
            cost = 25,
            icon = "🎬",
            redeemedCount = 0,
            description = "Unrestricted evening entertainment earned by today's follow-through.",
            category = "treat",
            cooldownHours = 24,
            isStarter = true
        ),
        RewardItem(
            id = "rw_starter_slow_morning",
            title = "Weekend Slow Morning",
            cost = 35,
            icon = "🌅",
            redeemedCount = 0,
            description = "Protected slow morning with zero non-essential alarms.",
            category = "milestone",
            cooldownHours = 72,
            isStarter = true
        )
    )

    fun ensureStarterCatalogIfEmpty(state: AppState): AppState {
        if (state.rewardShop.isNotEmpty() || state.starterRewardsInitialized == true) {
            return state
        }
        return state.copy(
            rewardShop = starterRewardsCatalog(),
            starterRewardsInitialized = true
        )
    }

    fun saveRewardItem(
        state: AppState,
        id: String?,
        title: String,
        cost: Int,
        icon: String,
        description: String?,
        category: String,
        cooldownHours: Int,
        nowMs: Long = System.currentTimeMillis()
    ): RewardStoreActionResult {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return RewardStoreActionResult(state, false, "Enter a reward title")
        }
        val safeCost = cost.coerceIn(1, 999)
        val safeCat = category.trim().lowercase().takeIf { it in setOf("utility", "treat", "ritual", "milestone") } ?: "treat"
        val safeCooldown = cooldownHours.coerceIn(0, 720)
        val existing = id?.let { rid -> state.rewardShop.firstOrNull { it.id == rid } }

        val updatedList = if (existing != null) {
            state.rewardShop.map { rw ->
                if (rw.id == existing.id) {
                    rw.copy(
                        title = cleanTitle,
                        cost = safeCost,
                        icon = icon.ifBlank { rw.icon },
                        description = description?.trim()?.takeIf { it.isNotEmpty() },
                        category = safeCat,
                        cooldownHours = safeCooldown
                    )
                } else rw
            }
        } else {
            val newItem = RewardItem(
                id = DateTimeUtils.nextUniqueId("rw", nowMs),
                title = cleanTitle,
                cost = safeCost,
                icon = icon.ifBlank { "🎁" },
                redeemedCount = 0,
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                category = safeCat,
                effectKey = null,
                cooldownHours = safeCooldown,
                isStarter = false
            )
            listOf(newItem) + state.rewardShop
        }
        return RewardStoreActionResult(
            nextState = state.copy(rewardShop = updatedList, starterRewardsInitialized = true),
            success = true,
            message = if (existing != null) "Updated reward '$cleanTitle'" else "Added '$cleanTitle' to Reward Store"
        )
    }

    fun deleteRewardItem(state: AppState, rewardId: String): RewardStoreActionResult {
        val target = state.rewardShop.firstOrNull { it.id == rewardId }
            ?: return RewardStoreActionResult(state, false, "Reward not found")
        return RewardStoreActionResult(
            nextState = state.copy(
                rewardShop = state.rewardShop.filterNot { it.id == rewardId },
                starterRewardsInitialized = true
            ),
            success = true,
            message = "Removed '${target.title}' from Reward Store"
        )
    }

    fun cooldownRemainingHours(reward: RewardItem, nowMs: Long = System.currentTimeMillis()): Int {
        val cd = (reward.cooldownHours ?: 0).coerceAtLeast(0)
        val last = reward.lastRedeemedAtMs ?: return 0
        if (cd <= 0 || last <= 0L) return 0
        val elapsedMs = nowMs - last
        val cdMs = cd * 3_600_000L
        if (elapsedMs >= cdMs) return 0
        val remMs = cdMs - elapsedMs
        return ((remMs + 3_599_999L) / 3_600_000L).toInt().coerceAtLeast(1)
    }

    fun redeemReward(
        state: AppState,
        rewardId: String,
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr(),
        note: String? = null
    ): RewardStoreActionResult {
        val reward = state.rewardShop.firstOrNull { it.id == rewardId }
            ?: return RewardStoreActionResult(state, false, "Reward not found")
        val remHours = cooldownRemainingHours(reward, nowMs)
        if (remHours > 0) {
            return RewardStoreActionResult(state, false, "'${reward.title}' cools down in ${remHours}h")
        }
        if (state.coins < reward.cost) {
            return RewardStoreActionResult(state, false, "Need ${reward.cost - state.coins} more coins")
        }

        val isShield = reward.effectKey == "rest_shield" ||
            reward.title.contains("Rest", ignoreCase = true) && reward.title.contains("Shield", ignoreCase = true)

        val nextShop = state.rewardShop.map { rw ->
            if (rw.id == rewardId) {
                rw.copy(
                    redeemedCount = (rw.redeemedCount ?: 0) + 1,
                    lastRedeemedAtMs = nowMs
                )
            } else rw
        }
        val entry = RewardRedemptionEntry(
            id = DateTimeUtils.nextUniqueId("rwh", nowMs),
            rewardId = reward.id,
            title = reward.title,
            icon = reward.icon,
            cost = reward.cost,
            category = reward.category ?: "treat",
            redeemedAtMs = nowMs,
            dateStr = todayStr,
            note = note?.trim()?.takeIf { it.isNotEmpty() }
        )
        val nextHistory = (listOf(entry) + state.rewardHistory.orEmpty()).take(MAX_REWARD_HISTORY)
        val nextTokens = state.restDayTokens + if (isShield) 1 else 0
        val nextState = state.copy(
            coins = max(0, state.coins - reward.cost),
            restDayTokens = nextTokens,
            rewardShop = nextShop,
            rewardHistory = nextHistory
        )
        val msg = if (isShield) {
            "🛡️ Redeemed '${reward.title}' (+1 Shield · -${reward.cost} 🪙)"
        } else {
            "🎁 Enjoy '${reward.title}' (-${reward.cost} 🪙)"
        }
        return RewardStoreActionResult(nextState, true, msg, entry)
    }

    // === WEEKLY QUESTS ENGINE ===

    fun generateWeeklyQuests(weekMondayStr: String): List<WeeklyQuest> = listOf(
        WeeklyQuest(
            id = "wq_${weekMondayStr}_consistency",
            title = "Steady Footing",
            description = "Complete 10 habits or practice marks this week.",
            icon = "🪨",
            category = "consistency",
            targetCount = 10,
            currentProgress = 0,
            rewardCoins = 12,
            rewardXp = 50,
            isCompleted = false,
            isClaimed = false,
            weekStartDate = weekMondayStr,
            questType = "consistency"
        ),
        WeeklyQuest(
            id = "wq_${weekMondayStr}_focus",
            title = "Deep Attention",
            description = "Complete 3 focused sprints or scheduled time blocks.",
            icon = "⏱️",
            category = "focus",
            targetCount = 3,
            currentProgress = 0,
            rewardCoins = 10,
            rewardXp = 45,
            isCompleted = false,
            isClaimed = false,
            weekStartDate = weekMondayStr,
            questType = "focus"
        ),
        WeeklyQuest(
            id = "wq_${weekMondayStr}_vitality",
            title = "Vitality & Movement",
            description = "Log 5 movement workouts or core vitality habits.",
            icon = "💪",
            category = "vitality",
            targetCount = 5,
            currentProgress = 0,
            rewardCoins = 12,
            rewardXp = 50,
            isCompleted = false,
            isClaimed = false,
            weekStartDate = weekMondayStr,
            questType = "vitality"
        ),
        WeeklyQuest(
            id = "wq_${weekMondayStr}_reflect",
            title = "Clear Mirror",
            description = "Capture 3 journal reflections, virtues, or recall reviews.",
            icon = "📓",
            category = "reflect",
            targetCount = 3,
            currentProgress = 0,
            rewardCoins = 10,
            rewardXp = 40,
            isCompleted = false,
            isClaimed = false,
            weekStartDate = weekMondayStr,
            questType = "reflect"
        )
    )

    fun ensureWeeklyQuestsForCurrentWeek(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr()
    ): AppState {
        val currentMonday = try {
            val d = DateTimeUtils.parseDateISO(todayStr)
            DateTimeUtils.formatDateISO(d.with(java.time.DayOfWeek.MONDAY))
        } catch (_: Exception) {
            todayStr
        }
        val activeCustomOrWeekQuests = state.weeklyQuests.filter {
            it.weekStartDate == currentMonday || it.weekStartDate.isBlank()
        }
        if (activeCustomOrWeekQuests.isNotEmpty()) return state

        // Preserve any unclaimed completed quests from previous weeks so users don't lose earned claims
        val carriedOverUnclaimed = state.weeklyQuests.filter { it.isCompleted && !it.isClaimed }
        val generated = generateWeeklyQuests(currentMonday)
        return state.copy(weeklyQuests = carriedOverUnclaimed + generated)
    }

    fun recordQuestProgress(
        state: AppState,
        questTypes: Set<String>,
        amount: Int = 1,
        todayStr: String = DateTimeUtils.todayStr()
    ): AppState {
        if (amount == 0 || questTypes.isEmpty()) return state
        val synced = ensureWeeklyQuestsForCurrentWeek(state, todayStr)
        val nextQuests = synced.weeklyQuests.map { q ->
            if (!q.isClaimed && q.questType in questTypes) {
                val np = (q.currentProgress + amount).coerceIn(0, max(1, q.targetCount))
                q.copy(
                    currentProgress = np,
                    isCompleted = np >= q.targetCount
                )
            } else q
        }
        return synced.copy(weeklyQuests = nextQuests)
    }

    fun claimWeeklyQuest(
        state: AppState,
        questId: String,
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr()
    ): WeeklyQuestClaimResult {
        val quest = state.weeklyQuests.firstOrNull { it.id == questId }
            ?: return WeeklyQuestClaimResult(state, false, "Quest not found")
        if (!quest.isCompleted) {
            return WeeklyQuestClaimResult(state, false, "Quest progress ${quest.currentProgress}/${quest.targetCount} — not complete yet")
        }
        if (quest.isClaimed) {
            return WeeklyQuestClaimResult(state, false, "Quest already claimed")
        }

        val updatedQuests = state.weeklyQuests.map { q ->
            if (q.id == questId) q.copy(isClaimed = true) else q
        }
        val base = state.copy(weeklyQuests = updatedQuests)
        val rewardOutcome = evaluateAndApplyReward(
            state = base,
            kind = RewardActionKind.WEEKLY_QUEST_CLAIM,
            rawXp = quest.rewardXp,
            rawCoins = quest.rewardCoins,
            eventNodeId = "quest_${quest.id}",
            idempotencyKey = "quest_claim_${quest.id}",
            todayStr = todayStr,
            nowMs = nowMs
        )
        return WeeklyQuestClaimResult(
            nextState = rewardOutcome.nextState,
            success = true,
            message = "Claimed '${quest.title}' (+${rewardOutcome.xpAwarded} XP, +${rewardOutcome.coinsAwarded} 🪙)",
            xpAwarded = rewardOutcome.xpAwarded,
            coinsAwarded = rewardOutcome.coinsAwarded
        )
    }

    // === HABIT COMMITMENT CONTRACTS & VAULT ===

    fun createHabitContract(
        state: AppState,
        habitId: String,
        targetDays: Int = 7,
        stakedCoins: Int = 10,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): HabitContractOutcome {
        val habit = state.nodes.firstOrNull { it.id == habitId }
            ?: return HabitContractOutcome(state, false, "Select a valid habit or practice")
        val safeDays = targetDays.coerceIn(3, 30)
        val safeStake = stakedCoins.coerceIn(5, 100)
        if (state.coins < safeStake) {
            return HabitContractOutcome(state, false, "Need $safeStake coins to stake this contract")
        }
        val alreadyActive = state.habitContracts.any { it.targetHabitId == habitId && it.status == "active" }
        if (alreadyActive) {
            return HabitContractOutcome(state, false, "'${habit.n}' already has an active contract")
        }

        val multiplier = when {
            safeDays >= 21 -> 2.0
            safeDays >= 14 -> 1.75
            else -> 1.5
        }
        val doneToday = state.ev.any { it.n == habitId && it.d == todayStr }
        val contract = HabitContract(
            id = DateTimeUtils.nextUniqueId("hc", nowMs),
            targetHabitId = habitId,
            targetHabitName = habit.n,
            stakedCoins = safeStake,
            startDateStr = todayStr,
            targetDays = safeDays,
            status = "active",
            multiplierReward = multiplier,
            daysCompleted = if (doneToday) 1 else 0,
            lastLoggedDate = if (doneToday) todayStr else "",
            completedDates = if (doneToday) listOf(todayStr) else emptyList()
        )
        val nextState = state.copy(
            coins = state.coins - safeStake,
            penaltyVaultCoins = state.penaltyVaultCoins + safeStake,
            habitContracts = listOf(contract) + state.habitContracts
        )
        return HabitContractOutcome(
            nextState = nextState,
            success = true,
            message = "Contract locked: '${habit.n}' for ${safeDays}d (${safeStake} 🪙 staked -> ${multiplier}x)"
        )
    }

    fun recordHabitContractProgress(
        state: AppState,
        habitId: String,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        var nextState = state
        val updatedContracts = mutableListOf<HabitContract>()
        var payoutCoinsTotal = 0
        var payoutXpTotal = 0
        var vaultReleased = 0

        for (c in nextState.habitContracts) {
            if (c.status != "active" || c.targetHabitId != habitId) {
                updatedContracts.add(c)
                continue
            }
            if (todayStr in c.completedDates) {
                updatedContracts.add(c)
                continue
            }
            val nextDates = (c.completedDates + todayStr).distinct()
            val nextDays = nextDates.size
            if (nextDays >= c.targetDays) {
                val grossPayout = (c.stakedCoins * c.multiplierReward).roundToInt().coerceAtLeast(c.stakedCoins + 2)
                payoutCoinsTotal += grossPayout
                payoutXpTotal += 35
                vaultReleased += min(c.stakedCoins, nextState.penaltyVaultCoins - vaultReleased).coerceAtLeast(0)
                updatedContracts.add(
                    c.copy(
                        status = "won",
                        daysCompleted = nextDays,
                        lastLoggedDate = todayStr,
                        completedDates = nextDates
                    )
                )
            } else {
                updatedContracts.add(
                    c.copy(
                        daysCompleted = nextDays,
                        lastLoggedDate = todayStr,
                        completedDates = nextDates
                    )
                )
            }
        }

        nextState = nextState.copy(
            habitContracts = updatedContracts,
            penaltyVaultCoins = max(0, nextState.penaltyVaultCoins - vaultReleased)
        )
        if (payoutCoinsTotal > 0) {
            nextState = evaluateAndApplyReward(
                state = nextState,
                kind = RewardActionKind.CONTRACT_PAYOUT,
                rawXp = payoutXpTotal,
                rawCoins = payoutCoinsTotal,
                eventNodeId = "contract_won_$habitId",
                idempotencyKey = "contract_won_${habitId}_$todayStr",
                todayStr = todayStr,
                nowMs = nowMs
            ).nextState
        }
        return nextState
    }

    fun reverseHabitContractDay(
        state: AppState,
        habitId: String,
        todayStr: String = DateTimeUtils.todayStr()
    ): AppState {
        if (state.habitContracts.none { it.status == "active" && it.targetHabitId == habitId && todayStr in it.completedDates }) {
            return state
        }
        return state.copy(
            habitContracts = state.habitContracts.map { c ->
                if (c.status == "active" && c.targetHabitId == habitId && todayStr in c.completedDates) {
                    val rem = c.completedDates.filterNot { it == todayStr }
                    c.copy(
                        completedDates = rem,
                        daysCompleted = rem.size,
                        lastLoggedDate = rem.lastOrNull() ?: ""
                    )
                } else c
            }
        )
    }

    /**
     * Evaluates active contracts at day change/open:
     * Protects days covered by Rest-Day Shields (`usedRestDays`) and allows 1 grace day;
     * forfeits if >1 unprotected consecutive days elapsed with zero logged completion.
     */
    fun evaluateHabitContracts(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr()
    ): AppState {
        if (state.habitContracts.none { it.status == "active" }) return state
        val restSet = state.usedRestDays.toSet()
        var vaultReleased = 0
        val nextContracts = state.habitContracts.map { c ->
            if (c.status != "active") return@map c
            val anchor = c.lastLoggedDate.ifBlank { c.startDateStr }
            if (anchor.isBlank()) return@map c
            val gap = DateTimeUtils.daysBetween(anchor, todayStr)
            if (gap <= 1) return@map c

            val yesterdayStr = DateTimeUtils.addDays(todayStr, -1)
            val missingDays = DateTimeUtils.getDatesBetween(DateTimeUtils.addDays(anchor, 1), yesterdayStr)
            val unprotectedMisses = missingDays.filterNot { d ->
                d in c.completedDates || d in c.protectedDates || d in restSet
            }
            val newlyProtected = missingDays.filter { it in restSet && it !in c.protectedDates }
            if (unprotectedMisses.size >= 2) {
                vaultReleased += min(c.stakedCoins, state.penaltyVaultCoins - vaultReleased).coerceAtLeast(0)
                c.copy(status = "forfeited", protectedDates = (c.protectedDates + newlyProtected).distinct())
            } else if (newlyProtected.isNotEmpty()) {
                c.copy(protectedDates = (c.protectedDates + newlyProtected).distinct())
            } else c
        }
        return state.copy(
            habitContracts = nextContracts,
            penaltyVaultCoins = max(0, state.penaltyVaultCoins - vaultReleased)
        )
    }

    fun cancelHabitContract(state: AppState, contractId: String): HabitContractOutcome {
        val target = state.habitContracts.firstOrNull { it.id == contractId && it.status == "active" }
            ?: return HabitContractOutcome(state, false, "Active contract not found")
        // Compassionate cancellation refunds 50% of staked coins (minimum 1) back from penalty vault
        val refund = (target.stakedCoins / 2).coerceAtLeast(1)
        val released = min(target.stakedCoins, state.penaltyVaultCoins).coerceAtLeast(0)
        return HabitContractOutcome(
            nextState = state.copy(
                coins = state.coins + refund,
                penaltyVaultCoins = max(0, state.penaltyVaultCoins - released),
                habitContracts = state.habitContracts.filterNot { it.id == contractId }
            ),
            success = true,
            message = "Contract ended early — refunded $refund 🪙 from vault"
        )
    }
}
