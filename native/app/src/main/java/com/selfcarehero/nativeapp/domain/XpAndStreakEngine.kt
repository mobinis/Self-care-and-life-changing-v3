package com.selfcarehero.nativeapp.domain

import java.time.Clock
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class XpProgressionSummary(
    val totalXp: Int,
    val level: Int,
    val currentXp: Int,
    val neededXp: Int,
    val rankTitle: String
)

data class FocusChecklistItem(
    val id: String,
    val text: String,
    val completed: Boolean = false
)

data class FocusSessionState(
    val title: String = "Deep Focus Sprint",
    val category: String = "deep-work",
    val targetMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val status: String = "idle", // 'idle' | 'running' | 'paused' | 'ended'
    val checklist: List<FocusChecklistItem> = emptyList(),
    val notes: String = "",
    val linkedBlockId: String? = null,
    val startedAt: Long? = null,
    val endedAt: Long? = null,
    val outcome: String? = null
)

data class FocusRewards(
    val xp: Int,
    val coins: Int
)

data class PlannedVsActualComparison(
    val plannedDurationMinutes: Int,
    val actualDurationMinutes: Int,
    val differenceMinutes: Int,
    val differenceLabel: String,
    val outcome: String,
    val notes: String
)

data class FocusPresetConfig(
    val key: String,
    val label: String,
    val minutes: Int,
    val icon: String,
    val description: String
)

object XpAndStreakEngine {
    val RANK_TITLES = listOf(
        "Novice Sentinel",
        "Apprentice Bloom",
        "Mindful Adept",
        "Keystone Warden",
        "Somatic Guardian",
        "Equanimity Master",
        "Sage Architect"
    )

    val FOCUS_PRESET_CONFIGS = mapOf(
        "pomodoro" to FocusPresetConfig(
            key = "pomodoro",
            label = "Pomodoro",
            minutes = 25,
            icon = "🍅",
            description = "High-intensity 25m sprint for rapid execution and task clearing."
        ),
        "deep_sprint" to FocusPresetConfig(
            key = "deep_sprint",
            label = "Deep Sprint",
            minutes = 45,
            icon = "⚡",
            description = "Deep cognitive immersion for complex programming, writing, or analysis."
        ),
        "ultradian" to FocusPresetConfig(
            key = "ultradian",
            label = "Ultradian Flow",
            minutes = 90,
            icon = "🌊",
            description = "Full 90m biological ultradian rhythm for peak creative flow."
        ),
        "custom" to FocusPresetConfig(
            key = "custom",
            label = "Custom Block",
            minutes = 30,
            icon = "⏱️",
            description = "Custom duration matched directly to your scheduled block."
        )
    )

    /**
     * Exact AppContext runtime XP & level formula:
     * totalXp = events.fold(35) { acc, e -> acc + e.x }
     * level = (totalXp / 100) + 1
     * currentXp = totalXp % 100
     * neededXp = 100
     */
    fun computeProgression(events: List<EventRecord>): XpProgressionSummary {
        val totalXp = events.fold(35) { sum, e -> sum + e.x }
        val safeTotal = max(0, totalXp)
        val level = (safeTotal / 100) + 1
        val currentXp = safeTotal % 100
        val neededXp = 100
        val rankTitle = RANK_TITLES[min(level - 1, RANK_TITLES.lastIndex)]
        return XpProgressionSummary(
            totalXp = totalXp,
            level = level,
            currentXp = currentXp,
            neededXp = neededXp,
            rankTitle = rankTitle
        )
    }

    /**
     * Evaluates whether a daily habit check/uncheck crosses a level boundary.
     */
    fun crossedLevelUp(eventsBefore: List<EventRecord>, deltaXp: Int): Pair<Boolean, XpProgressionSummary> {
        val before = computeProgression(eventsBefore)
        val after = computeProgression(eventsBefore + EventRecord(t = 0L, d = "", n = "delta", c = 1, x = deltaXp))
        return (after.level > before.level) to after
    }

    /**
     * Pure Daily Three Streak update when a core pillar event is secured today.
     * Matches AppContext.tsx togglePillar logic.
     */
    fun togglePillar(
        state: AppState,
        pillarId: String,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val isDone = state.ev.any { it.n == pillarId && it.d == todayStr }
        val idempotencyKey = "pillar_${pillarId}_$todayStr"
        return if (isDone) {
            val withoutEv = state.copy(
                ev = state.ev.filterNot { it.n == pillarId && it.d == todayStr }
            )
            GamificationAndRewardEngine.reverseAwardedAction(
                state = withoutEv,
                kind = RewardActionKind.PILLAR_CHECK,
                idempotencyKey = idempotencyKey,
                todayStr = todayStr,
                fallbackCoinsToSubtract = 1
            )
        } else {
            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = state,
                kind = RewardActionKind.PILLAR_CHECK,
                rawXp = 15,
                rawCoins = 1,
                eventNodeId = pillarId,
                idempotencyKey = idempotencyKey,
                todayStr = todayStr,
                nowMs = nowMs,
                emitEventRecord = true
            )
            val nextEv = reward.nextState.ev
            val hasLearn = nextEv.any { it.n == "learn" && it.d == todayStr }
            val hasBuild = nextEv.any { it.n == "build" && it.d == todayStr }
            val hasBody = nextEv.any { it.n == "body" && it.d == todayStr }

            val nextStreak = if (hasLearn && hasBuild && hasBody && reward.nextState.dailyThreeStreak.lastCompletedDate != todayStr) {
                val nextCur = reward.nextState.dailyThreeStreak.cur + 1
                reward.nextState.dailyThreeStreak.copy(
                    cur = nextCur,
                    best = max(nextCur, reward.nextState.dailyThreeStreak.best),
                    lastCompletedDate = todayStr
                )
            } else {
                reward.nextState.dailyThreeStreak
            }
            reward.nextState.copy(dailyThreeStreak = nextStreak)
        }
    }

    /**
     * Toggle a daily habit symmetrically (uncheck removes today's event, reverses awarded coins/XP,
     * reverses contract day, and decrements active quest progress cleanly).
     */
    fun toggleHabit(
        state: AppState,
        habitId: String,
        customXp: Int = 15,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val idempotencyKey = "habit_${habitId}_$todayStr"
        val vitalityIds = setOf("w", "m1", "m2", "c1", "c2")
        val questTypes = buildSet {
            add("consistency")
            if (habitId in vitalityIds) add("vitality")
        }
        val existingIdx = state.ev.indexOfFirst { it.n == habitId && it.d == todayStr }
        if (existingIdx >= 0) {
            val withoutEv = state.copy(
                ev = state.ev.filterIndexed { index, _ -> index != existingIdx }
            )
            val reversedReward = GamificationAndRewardEngine.reverseAwardedAction(
                state = withoutEv,
                kind = RewardActionKind.HABIT_CHECK,
                idempotencyKey = idempotencyKey,
                todayStr = todayStr,
                fallbackCoinsToSubtract = 2
            )
            val reversedContract = GamificationAndRewardEngine.reverseHabitContractDay(
                state = reversedReward,
                habitId = habitId,
                todayStr = todayStr
            )
            return GamificationAndRewardEngine.recordQuestProgress(
                state = reversedContract,
                questTypes = questTypes,
                amount = -1,
                todayStr = todayStr
            )
        }
        val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.HABIT_CHECK,
            rawXp = customXp,
            rawCoins = 2,
            eventNodeId = habitId,
            idempotencyKey = idempotencyKey,
            todayStr = todayStr,
            nowMs = nowMs,
            emitEventRecord = true
        )
        val withQuests = GamificationAndRewardEngine.recordQuestProgress(
            state = reward.nextState,
            questTypes = questTypes,
            amount = 1,
            todayStr = todayStr
        )
        return GamificationAndRewardEngine.recordHabitContractProgress(
            state = withQuests,
            habitId = habitId,
            todayStr = todayStr,
            nowMs = nowMs
        )
    }

    /**
     * Adjust a daily habit count by [delta] (+1 / -1 etc.) symmetrically.
     * Positive delta logs a fresh EventRecord; negative delta subtracts from today's events.
     */
    fun recordHabitDelta(
        state: AppState,
        habitId: String,
        delta: Int,
        xpDelta: Int = if (delta > 0) max(5, delta * 10) else 0,
        todayStr: String = DateTimeUtils.todayStr(),
        timestamp: Long = System.currentTimeMillis()
    ): AppState {
        if (delta == 0) return state
        if (delta > 0) {
            val newEvent = EventRecord(
                t = timestamp,
                d = todayStr,
                n = habitId,
                c = delta,
                x = max(0, xpDelta)
            )
            return state.copy(ev = state.ev + newEvent)
        }
        var remainingToRemove = -delta
        val updatedReversed = mutableListOf<EventRecord>()
        for (ev in state.ev.asReversed()) {
            if (remainingToRemove > 0 && ev.n == habitId && ev.d == todayStr) {
                val evCount = max(1, ev.c)
                if (evCount <= remainingToRemove) {
                    remainingToRemove -= evCount
                } else {
                    val ratio = (evCount - remainingToRemove).toDouble() / evCount.toDouble()
                    updatedReversed.add(
                        ev.copy(
                            c = evCount - remainingToRemove,
                            x = max(0, (ev.x * ratio).roundToInt())
                        )
                    )
                    remainingToRemove = 0
                }
            } else {
                updatedReversed.add(ev)
            }
        }
        return state.copy(ev = updatedReversed.asReversed())
    }

    /**
     * Protect streak by consuming 1 Rest-Day Shield Token.
     */
    fun useRestDayToken(
        state: AppState,
        dateStr: String = DateTimeUtils.todayStr()
    ): AppState? {
        if (state.restDayTokens <= 0) return null
        if (state.usedRestDays.contains(dateStr)) return state
        val nextCur = state.dailyThreeStreak.cur + 1
        return state.copy(
            restDayTokens = state.restDayTokens - 1,
            usedRestDays = state.usedRestDays + dateStr,
            dailyThreeStreak = state.dailyThreeStreak.copy(
                cur = nextCur,
                best = max(nextCur, state.dailyThreeStreak.best),
                lastCompletedDate = dateStr
            )
        )
    }

    /**
     * Evaluate Comeback Bonus after missed days.
     */
    fun evaluateComebackBonus(lastVisitDate: String, todayStr: String = DateTimeUtils.todayStr()): ComebackBonusInfo? {
        if (lastVisitDate.isBlank()) return null
        val missed = DateTimeUtils.daysBetween(lastVisitDate, todayStr)
        if (missed < 2) return null
        val bonusXp = min(60, missed * 15)
        val bonusCoins = min(15, missed * 3)
        return ComebackBonusInfo(
            pending = true,
            missedDays = missed,
            bonusXp = bonusXp,
            bonusCoins = bonusCoins,
            welcomeMessage = "Welcome back after $missed days away. Zero guilt — claim a fresh start boost!"
        )
    }

    /**
     * Filter nodes to MVD (Minimum Viable Day) or Low-Energy essentials.
     */
    fun getVisibleHabitsForMode(state: AppState): List<NodeItem> {
        val activeHabits = state.nodes.filter { it.p != "0" && it.isArchived != true }
        val isMvd = state.mvdModeEnabled == true
        val isLowEnergy = state.lowEnergyMode
        if (!isMvd && !isLowEnergy) return activeHabits

        val essentialIds = buildSet {
            addAll(state.mvdEssentialTaskIds.orEmpty())
            addAll(state.lowEnergyEssentialIds)
        }
        return activeHabits.filter { node ->
            node.id in essentialIds || node.importance == "critical"
        }
    }

    /**
     * Weekday goal lookup for NodeItem (0=Sun..6=Sat).
     */
    fun getGoalForDate(node: NodeItem, clock: Clock = Clock.systemDefaultZone()): Int {
        val wg = node.weekdayGoals
        if (wg != null && wg.size == 7) {
            val jsDow = DateTimeUtils.toJsDayOfWeek(java.time.LocalDate.now(clock))
            val custom = wg.getOrNull(jsDow)
            if (custom != null && custom >= 0) return custom
        }
        return node.g
    }

    // === Focus Session Engine (focusSessionEngine.ts) ===

    fun calculateFocusRewards(durationMinutes: Int, outcome: String): FocusRewards {
        val result = FocusSessionEngine.calculateFocusRewards(
            durationMinutes = durationMinutes,
            outcome = FocusSessionOutcome.fromId(outcome)
        )
        return FocusRewards(xp = result.xp, coins = result.coins)
    }

    fun computePlannedVsActualComparison(
        plannedDurationMinutes: Int,
        actualDurationMinutes: Int,
        outcome: String = "completed",
        userNotes: String? = null
    ): PlannedVsActualComparison = FocusSessionEngine.computePlannedVsActualComparison(
        plannedDurationMinutes = plannedDurationMinutes,
        actualDurationMinutes = actualDurationMinutes,
        outcome = outcome,
        userNotes = userNotes
    )

    fun evaluateFocusOutcome(
        elapsedSeconds: Int,
        targetSeconds: Int,
        isExplicitlyFinished: Boolean = false
    ): String {
        if (targetSeconds <= 0 || isExplicitlyFinished) return "completed"
        val ratio = elapsedSeconds.toDouble() / targetSeconds.toDouble()
        return when {
            ratio >= 0.9 -> "completed"
            ratio >= 0.3 -> "partly_done"
            else -> "interrupted"
        }
    }

    fun formatTimeRemaining(seconds: Int): String {
        val safeSeconds = max(0, seconds)
        val mins = safeSeconds / 60
        val secs = safeSeconds % 60
        return "%02d:%02d".format(java.util.Locale.US, mins, secs)
    }

    fun createInitialFocusSession(
        title: String = "Deep Focus Sprint",
        durationMinutes: Int = 25,
        category: String = "deep-work",
        linkedBlockId: String? = null,
        initialChecklist: List<String> = emptyList(),
        nowMs: Long = System.currentTimeMillis()
    ): FocusSessionState {
        return FocusSessionState(
            title = title,
            category = category,
            targetMinutes = durationMinutes,
            remainingSeconds = durationMinutes * 60,
            status = "idle",
            checklist = initialChecklist.mapIndexed { idx, text ->
                FocusChecklistItem(id = "item_${nowMs}_$idx", text = text, completed = false)
            },
            notes = "",
            linkedBlockId = linkedBlockId
        )
    }
}
