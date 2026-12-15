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
        val stateAfterHabit = XpAndStreakEngine.toggleHabit(state, habitId, customXp = customXp)

        val affected = mutableListOf("habits")
        var bonusXp = 0
        var bonusCoins = 0

        // Cascade to Measurable Targets linked to this habit
        val updatedTargets = stateAfterHabit.measurableTargets.map { target ->
            if (target.linkedSkillId == habitId || target.tagIds.contains(habitId)) {
                affected.add("targets")
                bonusXp += 10
                val nextProg = target.currentProgress + 1.0
                val updatedMilestones = target.milestones.map { m ->
                    if (!m.completed && nextProg >= m.targetValue) {
                        bonusXp += 25
                        bonusCoins += 5
                        m.copy(completed = true, completedDate = todayStr)
                    } else m
                }
                target.copy(
                    currentProgress = nextProg,
                    milestones = updatedMilestones,
                    updatedAt = nowMs
                )
            } else target
        }

        // Cascade to Compounding Metrics
        val updatedCompounding = stateAfterHabit.compoundingMetrics.orEmpty().map { comp ->
            if (comp.linkedEntityId == habitId || comp.domainId == habitNode?.nature) {
                affected.add("compounding")
                comp.copy(
                    currentValue = comp.currentValue + 1.0,
                    history = comp.history + CompoundingDataPoint(date = todayStr, value = comp.currentValue + 1.0)
                )
            } else comp
        }

        val totalXpDelta = customXp + bonusXp
        val totalCoinsDelta = (if (bonusCoins > 0) bonusCoins else 0)
        val rippleId = "rip_${nowMs}_${habitId.take(8)}"
        val summary = "Toggled '$habitName' (+${totalXpDelta} XP" +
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
            coins = stateAfterHabit.coins + totalCoinsDelta,
            ecosystemFeed = listOf(ripple) + (stateAfterHabit.ecosystemFeed.orEmpty()).take(99)
        )

        return CascadeResult(finalState, ripple)
    }

    fun applyHabitDeltaCascade(
        state: AppState,
        habitId: String,
        delta: Int,
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr()
    ): CascadeResult {
        val habitNode = state.nodes.firstOrNull { it.id == habitId }
        val habitName = habitNode?.n ?: "Habit"
        val stateAfterHabit = XpAndStreakEngine.recordHabitDelta(state, habitId, delta = delta, todayStr = todayStr, timestamp = nowMs)

        val affected = mutableListOf("habits")
        val xpDelta = max(5, delta * 10)
        val rippleId = "rip_${nowMs}_${habitId.take(8)}"
        val summary = "Logged +$delta for '$habitName' (+$xpDelta XP)"

        val ripple = EcosystemRippleEvent(
            id = rippleId,
            dateStr = todayStr,
            timestampMs = nowMs,
            sourceHub = "habit",
            actionTitle = "Habit Delta: $habitName",
            summary = summary,
            affectedHubs = affected,
            xpDelta = xpDelta,
            coinsDelta = 1,
            isUndone = false,
            metadata = mapOf("habitId" to habitId, "delta" to delta.toString())
        )

        val finalState = stateAfterHabit.copy(
            coins = stateAfterHabit.coins + 1,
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

        val completionEvent = EventRecord(
            t = nowMs,
            d = todayStr,
            n = "sys_$systemId",
            c = 1,
            x = xpDelta
        )

        // If system is linked to a target, update it
        val updatedTargets = state.measurableTargets.map { target ->
            if (sys?.linkedTargetIds?.contains(target.id) == true) {
                affected.add("targets")
                target.copy(
                    currentProgress = target.currentProgress + 1.0,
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
            ev = state.ev + completionEvent,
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
                    "body", "fitness" -> "workout"
                    "study", "learn" -> "reading"
                    else -> "focus"
                }
                tb.copy(
                    completed = true,
                    actualDurationMinutes = tb.actualDurationMinutes + effectiveMins,
                    outcome = outcome
                )
            } else tb
        }

        // Add EventRecord for XP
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
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr()
    ): CascadeResult {
        val topic = state.activeRecallPrompts?.firstOrNull { it.id == topicId }
        val topicTitle = topic?.prompt ?: "Retrieval Practice"
        val xpDelta = max(10, score * 5)
        val affected = listOf("recall", "progression")

        val event = EventRecord(
            t = nowMs,
            d = todayStr,
            n = "recall_$topicId",
            c = 1,
            x = xpDelta
        )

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
            coinsDelta = if (score >= 4) 2 else 1,
            isUndone = false,
            metadata = mapOf("topicId" to topicId, "score" to score.toString())
        )

        val finalState = state.copy(
            ev = state.ev + event,
            coins = state.coins + (if (score >= 4) 2 else 1),
            ecosystemFeed = listOf(ripple) + (state.ecosystemFeed.orEmpty()).take(99)
        )

        return CascadeResult(finalState, ripple)
    }

    fun applyBreathPacerCascade(
        state: AppState,
        cycleCount: Int = 1,
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr()
    ): CascadeResult {
        val xpDelta = cycleCount * 15
        val affected = listOf("mind", "progression")

        val event = EventRecord(
            t = nowMs,
            d = todayStr,
            n = "breath_pacer",
            c = cycleCount,
            x = xpDelta
        )

        val rippleId = "rip_${nowMs}_breath"
        val summary = "Completed breath calming cycle (+$xpDelta XP)"

        val ripple = EcosystemRippleEvent(
            id = rippleId,
            dateStr = todayStr,
            timestampMs = nowMs,
            sourceHub = "breath",
            actionTitle = "Mind: Breath Pacer",
            summary = summary,
            affectedHubs = affected,
            xpDelta = xpDelta,
            coinsDelta = 1,
            isUndone = false,
            metadata = mapOf("cycles" to cycleCount.toString())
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
                if (enableLowEnergy && !b.minimumStepDescription.isNullOrBlank()) {
                    b.copy(title = b.minimumStepDescription)
                } else if (!enableLowEnergy && !b.standardStepDescription.isNullOrBlank()) {
                    b.copy(title = b.standardStepDescription)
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
            affectedHubs = affectedHubs,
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
            .filter { it.completedDate == todayStr && it.status == "completed" }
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
            if (completedBlocks.isEmpty() && completedHabits.isEmpty() && todayWorkouts.isEmpty() && todayReadings.isEmpty()) {
                append("\n• Showed up with presence and mindful commitment.")
            }
        }
    }
}
