package com.selfcarehero.nativeapp.domain

import kotlin.math.max

object EcosystemCascadeAndUndoEngine {

    data class CascadeResult(
        val nextState: AppState,
        val ripple: EcosystemRippleEvent
    )

    data class PreRippleSnapshot(
        val rippleId: String,
        val timestampMs: Long,
        val previousState: AppState
    )

    fun capturePreRippleSnapshot(
        state: AppState,
        rippleId: String,
        nowMs: Long = System.currentTimeMillis()
    ): PreRippleSnapshot {
        return PreRippleSnapshot(
            rippleId = rippleId,
            timestampMs = nowMs,
            previousState = state
        )
    }

    fun applyUndoSnapshot(
        currentState: AppState,
        snapshot: PreRippleSnapshot,
        rippleId: String
    ): AppState {
        val prev = snapshot.previousState
        val updatedFeed = (currentState.ecosystemFeed.orEmpty()).map {
            if (it.id == rippleId) it.copy(isUndone = true) else it
        }
        return prev.copy(
            ecosystemFeed = updatedFeed
        )
    }

    fun applyHabitToggledCascade(
        state: AppState,
        habitId: String,
        customXp: Int = 15,
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr()
    ): CascadeResult {
        val habitNode = state.nodes.firstOrNull { it.id == habitId }
        val habitName = habitNode?.n ?: "Habit"
        val wasDoneBefore = state.ev.any { it.n == habitId && it.d == todayStr }
        val stateAfterHabit = XpAndStreakEngine.toggleHabit(
            state = state,
            habitId = habitId,
            customXp = customXp,
            todayStr = todayStr,
            nowMs = nowMs
        )

        val affected = mutableListOf("habits")
        var bonusXp = 0
        var bonusCoins = 0

        if (wasDoneBefore) {
            val rippleId = "rip_${nowMs}_${habitId.take(8)}"
            val ripple = EcosystemRippleEvent(
                id = rippleId,
                dateStr = todayStr,
                timestampMs = nowMs,
                sourceHub = "habit",
                actionTitle = "Habit: $habitName",
                summary = "Unchecked '$habitName' for today",
                affectedHubs = affected,
                xpDelta = 0,
                coinsDelta = 0,
                isUndone = false,
                metadata = mapOf("habitId" to habitId, "unchecked" to "true")
            )
            return CascadeResult(
                nextState = stateAfterHabit.copy(
                    ecosystemFeed = listOf(ripple) + (stateAfterHabit.ecosystemFeed.orEmpty()).take(99)
                ),
                ripple = ripple
            )
        }

        // Cascade to Measurable Targets linked to this habit
        val updatedTargets = stateAfterHabit.measurableTargets.map { target ->
            if (target.linkedSkillId == habitId || target.tagIds.contains(habitId)) {
                affected.add("targets")
                bonusXp += 10
                val nextProg = target.currentProgress + 1.0
                val updatedMilestones = target.milestones.map { m ->
                    val milestoneVal = m.targetValue
                    if (!m.isCompleted && milestoneVal != null && nextProg >= milestoneVal) {
                        bonusXp += 25
                        bonusCoins += 5
                        m.copy(isCompleted = true, completedAt = nowMs)
                    } else m
                }
                val nextStatus = if (target.isReductionTarget != true && nextProg >= target.targetValue) {
                    "completed"
                } else target.status
                target.copy(
                    currentProgress = nextProg,
                    milestones = updatedMilestones,
                    status = nextStatus,
                    lastLoggedAt = nowMs,
                    updatedAt = nowMs
                )
            } else target
        }

        // Cascade to Compounding Metrics matching this habit
        val updatedCompounding = stateAfterHabit.compoundingMetrics.orEmpty().map { comp ->
            val matches = comp.id == habitId ||
                comp.goalId.equals(habitId, ignoreCase = true) ||
                (habitName.isNotBlank() && comp.goalId.contains(habitName, ignoreCase = true))
            if (matches) {
                affected.add("compounding")
                val nextVal = comp.currentValue + 1.0
                comp.copy(
                    currentValue = nextVal,
                    cumulativeHistory = comp.cumulativeHistory + CumulativeHistoryPoint(
                        date = todayStr,
                        delta = 1.0,
                        value = nextVal
                    )
                )
            } else comp
        }

        val totalXpDelta = customXp + bonusXp
        val baseToggleCoins = 2
        val totalCoinsDelta = baseToggleCoins + bonusCoins
        val rippleId = "rip_${nowMs}_${habitId.take(8)}"
        val summary = "Completed '$habitName' (+$totalXpDelta XP" +
            (if (affected.contains("targets")) ", updated linked targets" else "") + ")"

        val ripple = EcosystemRippleEvent(
            id = rippleId,
            dateStr = todayStr,
            timestampMs = nowMs,
            sourceHub = "habit",
            actionTitle = "Habit: $habitName",
            summary = summary,
            affectedHubs = affected.distinct(),
            xpDelta = totalXpDelta,
            coinsDelta = totalCoinsDelta,
            isUndone = false,
            metadata = mapOf("habitId" to habitId)
        )

        val finalState = stateAfterHabit.copy(
            measurableTargets = updatedTargets,
            compoundingMetrics = updatedCompounding,
            coins = stateAfterHabit.coins + bonusCoins,
            ecosystemFeed = listOf(ripple) + (stateAfterHabit.ecosystemFeed.orEmpty()).take(99)
        )

        return CascadeResult(finalState, ripple)
    }

    fun applyHabitDeltaCascade(
        state: AppState,
        habitId: String,
        delta: Int,
        xpDeltaOverride: Int? = null,
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr()
    ): CascadeResult {
        val habitNode = state.nodes.firstOrNull { it.id == habitId }
        val habitName = habitNode?.n ?: "Habit"
        val resolvedXp = xpDeltaOverride ?: if (delta > 0) max(5, delta * 10) else 0
        val coinsEarned = if (delta > 0) 1 else 0
        val stateAfterHabit = XpAndStreakEngine.recordHabitDelta(
            state = state,
            habitId = habitId,
            delta = delta,
            xpDelta = resolvedXp,
            todayStr = todayStr,
            timestamp = nowMs
        )

        val affected = mutableListOf("habits")
        val updatedTargets = if (delta > 0) {
            stateAfterHabit.measurableTargets.map { target ->
                if (target.linkedSkillId == habitId || target.tagIds.contains(habitId)) {
                    affected.add("targets")
                    val nextProg = target.currentProgress + delta.toDouble()
                    val updatedMilestones = target.milestones.map { m ->
                        val milestoneVal = m.targetValue
                        if (!m.isCompleted && milestoneVal != null && nextProg >= milestoneVal) {
                            m.copy(isCompleted = true, completedAt = nowMs)
                        } else m
                    }
                    target.copy(
                        currentProgress = nextProg,
                        milestones = updatedMilestones,
                        lastLoggedAt = nowMs,
                        updatedAt = nowMs
                    )
                } else target
            }
        } else stateAfterHabit.measurableTargets

        val rippleId = "rip_${nowMs}_${habitId.take(8)}"
        val summary = if (delta >= 0) {
            "Logged +$delta for '$habitName' (+$resolvedXp XP)"
        } else {
            "Adjusted $delta for '$habitName'"
        }

        val ripple = EcosystemRippleEvent(
            id = rippleId,
            dateStr = todayStr,
            timestampMs = nowMs,
            sourceHub = "habit",
            actionTitle = "Habit Delta: $habitName",
            summary = summary,
            affectedHubs = affected.distinct(),
            xpDelta = max(0, resolvedXp),
            coinsDelta = coinsEarned,
            isUndone = false,
            metadata = mapOf("habitId" to habitId, "delta" to delta.toString())
        )

        val finalState = stateAfterHabit.copy(
            measurableTargets = updatedTargets,
            coins = stateAfterHabit.coins + coinsEarned,
            ecosystemFeed = listOf(ripple) + (stateAfterHabit.ecosystemFeed.orEmpty()).take(99)
        )

        return CascadeResult(finalState, ripple)
    }

    fun applyLifeSystemActionCascade(
        state: AppState,
        systemId: String,
        level: String, // 'minimum' | 'standard' | 'stretch'
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr()
    ): CascadeResult {
        val sys = state.systems.orEmpty().firstOrNull { it.id == systemId }
        val sysName = sys?.name ?: "System"
        val xpDelta = when (level) {
            "stretch" -> 35
            "standard" -> 25
            else -> 15
        }
        val coinsDelta = if (level == "stretch") 3 else 1
        val affected = mutableListOf("systems", "progression")

        val extraEvents = mutableListOf(
            EventRecord(
                t = nowMs,
                d = todayStr,
                n = "sys_$systemId",
                c = 1,
                x = xpDelta
            )
        )

        // Sync first linked practice for this tier so LifeSystemEngine status updates cleanly
        if (sys != null) {
            val actionSpec = when (level) {
                "stretch" -> sys.stretch
                "standard" -> sys.standard
                else -> sys.minimum
            }
            val candidateIds = actionSpec?.linkedPracticeIds?.takeIf { it.isNotEmpty() } ?: sys.practiceIds
            val practiceId = candidateIds.firstOrNull { it.isNotBlank() }
            if (practiceId != null) {
                val targetVal = (actionSpec?.targetValue ?: 1).coerceAtLeast(1)
                val currentVal = LifeSystemEngine.getEventValueForPractice(state.ev, practiceId, todayStr)
                if (currentVal < targetVal) {
                    affected.add("habits")
                    extraEvents.add(
                        EventRecord(
                            t = nowMs + 1,
                            d = todayStr,
                            n = practiceId,
                            c = targetVal - currentVal,
                            x = 0
                        )
                    )
                }
            }
        }

        // If system is linked to targets, update them
        val updatedTargets = state.measurableTargets.map { target ->
            if (sys?.linkedTargetIds?.contains(target.id) == true) {
                affected.add("targets")
                val nextProg = target.currentProgress + 1.0
                val updatedMilestones = target.milestones.map { m ->
                    val milestoneVal = m.targetValue
                    if (!m.isCompleted && milestoneVal != null && nextProg >= milestoneVal) {
                        m.copy(isCompleted = true, completedAt = nowMs)
                    } else m
                }
                target.copy(
                    currentProgress = nextProg,
                    milestones = updatedMilestones,
                    lastLoggedAt = nowMs,
                    updatedAt = nowMs
                )
            } else target
        }

        val rippleId = "rip_${nowMs}_${systemId.take(8)}"
        val summary = "Completed $level action for '$sysName' (+$xpDelta XP)"

        val ripple = EcosystemRippleEvent(
            id = rippleId,
            dateStr = todayStr,
            timestampMs = nowMs,
            sourceHub = "system",
            actionTitle = "System Action: $sysName",
            summary = summary,
            affectedHubs = affected.distinct(),
            xpDelta = xpDelta,
            coinsDelta = coinsDelta,
            isUndone = false,
            metadata = mapOf("systemId" to systemId, "level" to level)
        )

        val finalState = state.copy(
            ev = state.ev + extraEvents,
            measurableTargets = updatedTargets,
            coins = state.coins + coinsDelta,
            ecosystemFeed = listOf(ripple) + (state.ecosystemFeed.orEmpty()).take(99)
        )

        return CascadeResult(finalState, ripple)
    }

    fun applyFocusSessionCompletedCascade(
        state: AppState,
        blockId: String?,
        focusMinutes: Int,
        title: String,
        targetMinutes: Int,
        outcome: String,
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr()
    ): CascadeResult {
        val effectiveMins = max(1, focusMinutes)
        val xpDelta = max(10, effectiveMins)
        val coinsDelta = max(1, effectiveMins / 15)
        val affected = mutableListOf("focus", "progression")

        // Update time blocks if blockId is linked
        var sourceHubTag = "focus"
        val updatedBlocks = state.timeBlocks.orEmpty().map { tb ->
            if (tb.id == blockId || (blockId == null && tb.title.equals(title, ignoreCase = true) && tb.date == todayStr)) {
                affected.add("time_blocking")
                sourceHubTag = when (tb.category) {
                    "body", "fitness", "health" -> "workout"
                    "study", "learn", "reading" -> "reading"
                    else -> "focus"
                }
                tb.copy(
                    completed = true,
                    actualDurationMinutes = tb.actualDurationMinutes + effectiveMins,
                    outcome = outcome,
                    status = "done"
                )
            } else tb
        }

        val event = EventRecord(
            t = nowMs,
            d = todayStr,
            n = blockId ?: "focus_session",
            c = 1,
            x = xpDelta
        )

        val rippleId = "rip_${nowMs}_focus"
        val summary = "Completed ${effectiveMins}m focus sprint '$title' (+$xpDelta XP)"

        val ripple = EcosystemRippleEvent(
            id = rippleId,
            dateStr = todayStr,
            timestampMs = nowMs,
            sourceHub = sourceHubTag,
            actionTitle = "Focus: $title",
            summary = summary,
            affectedHubs = affected.distinct(),
            xpDelta = xpDelta,
            coinsDelta = coinsDelta,
            isUndone = false,
            metadata = mapOf("blockId" to (blockId ?: ""), "minutes" to effectiveMins.toString())
        )

        val finalState = state.copy(
            timeBlocks = updatedBlocks,
            ev = state.ev + event,
            coins = state.coins + coinsDelta,
            activeTimeBlockTimer = null,
            ecosystemFeed = listOf(ripple) + (state.ecosystemFeed.orEmpty()).take(99)
        )

        return CascadeResult(finalState, ripple)
    }

    fun applyRecallReviewedCascade(
        state: AppState,
        topicId: String,
        score: Int, // 1..5
        topicTitleOverride: String? = null,
        xpDeltaOverride: Int? = null,
        coinsDeltaOverride: Int? = null,
        emitEventRecord: Boolean = true,
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr()
    ): CascadeResult {
        val learnedTopic = state.learnedItems.orEmpty().firstOrNull { it.id == topicId }
        val promptTopic = state.activeRecallPrompts?.firstOrNull { it.id == topicId }
        val topicTitle = topicTitleOverride?.takeIf { it.isNotBlank() }
            ?: learnedTopic?.title?.takeIf { it.isNotBlank() }
            ?: promptTopic?.question?.takeIf { it.isNotBlank() }
            ?: "Retrieval Practice"
        val xpDelta = xpDeltaOverride ?: max(10, score * 5)
        val coinsDelta = coinsDeltaOverride ?: if (score >= 4) 2 else 1
        val affected = listOf("recall", "progression")

        val extraEv = if (emitEventRecord) {
            listOf(
                EventRecord(
                    t = nowMs,
                    d = todayStr,
                    n = "recall_$topicId",
                    c = 1,
                    x = xpDelta
                )
            )
        } else emptyList()

        val rippleId = "rip_${nowMs}_recall"
        val summary = "Feynman retrieval practice on '$topicTitle' (score $score/5, +$xpDelta XP)"

        val ripple = EcosystemRippleEvent(
            id = rippleId,
            dateStr = todayStr,
            timestampMs = nowMs,
            sourceHub = "recall",
            actionTitle = "Recall: $topicTitle",
            summary = summary,
            affectedHubs = affected,
            xpDelta = xpDelta,
            coinsDelta = coinsDelta,
            isUndone = false,
            metadata = mapOf("topicId" to topicId, "score" to score.toString())
        )

        val finalState = state.copy(
            ev = state.ev + extraEv,
            coins = state.coins + coinsDelta,
            ecosystemFeed = listOf(ripple) + (state.ecosystemFeed.orEmpty()).take(99)
        )

        return CascadeResult(finalState, ripple)
    }

    fun applyBreathPacerCascade(
        state: AppState,
        cycleCount: Int = 1,
        xpReward: Int? = null,
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr()
    ): CascadeResult {
        val safeCycles = max(1, cycleCount)
        val safeXp = (xpReward ?: (safeCycles * BreathSessionEngine.DEFAULT_BREATH_XP)).coerceIn(1, 50)
        val affected = listOf("mind", "progression")

        val event = EventRecord(
            t = nowMs,
            d = todayStr,
            n = BreathSessionEngine.BREATH_EVENT_ID,
            c = safeCycles,
            x = safeXp
        )

        val rippleId = "rip_${nowMs}_breath"
        val summary = "Completed breath calming cycle (+$safeXp XP)"

        val ripple = EcosystemRippleEvent(
            id = rippleId,
            dateStr = todayStr,
            timestampMs = nowMs,
            sourceHub = "breath",
            actionTitle = "Mind: Breath Pacer",
            summary = summary,
            affectedHubs = affected,
            xpDelta = safeXp,
            coinsDelta = 1,
            isUndone = false,
            metadata = mapOf("cycles" to safeCycles.toString())
        )

        val finalState = state.copy(
            ev = state.ev + event,
            coins = state.coins + 1,
            ecosystemFeed = listOf(ripple) + (state.ecosystemFeed.orEmpty()).take(99)
        )

        return CascadeResult(finalState, ripple)
    }

    fun applyLowEnergyDayAdaptation(
        state: AppState,
        enableLowEnergy: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr()
    ): AppState {
        val updatedBlocks = state.timeBlocks.orEmpty().map { b ->
            if (b.date == todayStr && !b.completed) {
                if (enableLowEnergy && !b.minimumTitle.isNullOrBlank()) {
                    b.copy(
                        standardTitle = b.standardTitle ?: b.title,
                        title = b.minimumTitle
                    )
                } else if (!enableLowEnergy && !b.standardTitle.isNullOrBlank()) {
                    b.copy(title = b.standardTitle)
                } else b
            } else b
        }
        return state.copy(
            mvdModeEnabled = enableLowEnergy,
            lowEnergyMode = enableLowEnergy,
            timeBlocks = updatedBlocks
        )
    }

    fun wrapExistingCascadeWithRipple(
        state: AppState,
        sourceHub: String,
        actionTitle: String,
        summary: String,
        affectedHubs: List<String>,
        xpDelta: Int,
        coinsDelta: Int,
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr(),
        transform: (AppState) -> AppState
    ): CascadeResult {
        val transformed = transform(state)
        val rippleId = "rip_${nowMs}_${sourceHub}"
        val ripple = EcosystemRippleEvent(
            id = rippleId,
            dateStr = todayStr,
            timestampMs = nowMs,
            sourceHub = sourceHub,
            actionTitle = actionTitle,
            summary = summary,
            affectedHubs = affectedHubs.distinct(),
            xpDelta = xpDelta,
            coinsDelta = coinsDelta,
            isUndone = false
        )
        val finalState = transformed.copy(
            ecosystemFeed = listOf(ripple) + (transformed.ecosystemFeed.orEmpty()).take(99)
        )
        return CascadeResult(finalState, ripple)
    }

    fun buildEveningReflectionDigest(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr()
    ): String {
        val completedHabits = state.ev
            .filter { it.d == todayStr }
            .mapNotNull { ev -> state.nodes.firstOrNull { it.id == ev.n }?.n }
            .distinct()

        val completedBlocks = state.timeBlocks.orEmpty()
            .filter { it.date == todayStr && (it.completed || it.outcome == "completed") }
            .map { it.title }

        val todayWorkouts = state.workoutSessions
            .filter { it.date == todayStr }
            .map { it.routineName }

        val todayReadings = state.readingSessions
            .filter { it.date == todayStr }
            .map { "${it.pagesRead} pages of '${it.bookTitle}'" }

        val todaySteps = state.roadmapSteps
            .filter {
                it.isCompleted && it.updatedAt > 0L &&
                    DateTimeUtils.formatEpochToLocalDate(it.updatedAt) == todayStr
            }
            .map { it.title }

        val deeds = state.impactDeeds
            .filter { it.date == todayStr }
            .map { it.title }

        return buildString {
            append("Today's Ecosystem Highlights ($todayStr):")
            if (completedBlocks.isNotEmpty()) {
                append("\n• Focus Blocks: ${completedBlocks.joinToString(", ")}")
            }
            if (completedHabits.isNotEmpty()) {
                append("\n• Habits Anchored: ${completedHabits.joinToString(", ")}")
            }
            if (todayWorkouts.isNotEmpty()) {
                append("\n• Body & Fitness: ${todayWorkouts.joinToString(", ")}")
            }
            if (todayReadings.isNotEmpty()) {
                append("\n• Reading & Mind: ${todayReadings.joinToString(", ")}")
            }
            if (todaySteps.isNotEmpty()) {
                append("\n• Roadmap Progress: ${todaySteps.joinToString(", ")}")
            }
            if (deeds.isNotEmpty()) {
                append("\n• Good Deeds & Touchpoints: ${deeds.joinToString(", ")}")
            }
            if (completedBlocks.isEmpty() && completedHabits.isEmpty() && todayWorkouts.isEmpty() &&
                todayReadings.isEmpty() && todaySteps.isEmpty() && deeds.isEmpty()
            ) {
                append("\n• Showed up with presence and mindful commitment.")
            }
        }
    }
}
