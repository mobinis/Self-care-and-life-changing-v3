package com.selfcarehero.nativeapp.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class FocusSessionOutcome(val id: String, val label: String) {
    COMPLETED("completed", "Completed"),
    PARTLY_DONE("partly_done", "Partly done"),
    INTERRUPTED("interrupted", "Interrupted");

    companion object {
        fun fromId(raw: String?): FocusSessionOutcome {
            return entries.firstOrNull { it.id == raw } ?: COMPLETED
        }
    }
}

data class FocusRewardResult(
    val xp: Int,
    val coins: Int
)

data class WoopSummaryResult(
    val isComplete: Boolean,
    val ifThenStatement: String?,
    val outcomeText: String?
)

object FocusSessionEngine {

    fun calculateFocusRewards(
        durationMinutes: Int,
        outcome: FocusSessionOutcome
    ): FocusRewardResult {
        val baseMinutes = max(5, durationMinutes)
        return when (outcome) {
            FocusSessionOutcome.COMPLETED -> FocusRewardResult(
                xp = min(60, (baseMinutes * 0.5).roundToInt() + 15),
                coins = min(10, max(3, (baseMinutes / 15.0).roundToInt()))
            )
            FocusSessionOutcome.PARTLY_DONE -> FocusRewardResult(
                xp = max(5, (baseMinutes * 0.3).roundToInt()),
                coins = max(1, (baseMinutes / 30.0).roundToInt())
            )
            FocusSessionOutcome.INTERRUPTED -> FocusRewardResult(xp = 5, coins = 0)
        }
    }

    fun computePlannedVsActualComparison(
        plannedDurationMinutes: Int,
        actualDurationMinutes: Int,
        outcome: String = "completed",
        userNotes: String? = null
    ): PlannedVsActualComparison {
        val diff = actualDurationMinutes - plannedDurationMinutes
        val diffLabel = when {
            diff < 0 -> "${abs(diff)}m under planned duration"
            diff > 0 -> "${diff}m over planned duration"
            else -> "On schedule"
        }
        val cleanNotes = userNotes?.trim()?.takeIf { it.isNotEmpty() } ?: "None"
        return PlannedVsActualComparison(
            plannedDurationMinutes = plannedDurationMinutes,
            actualDurationMinutes = actualDurationMinutes,
            differenceMinutes = diff,
            differenceLabel = diffLabel,
            outcome = outcome.ifBlank { "completed" },
            notes = cleanNotes
        )
    }

    /**
     * Formats optional WOOP (Wish, Outcome, Obstacle, Plan — Oettingen, 2014)
     * into a concise implementation intention string.
     */
    fun buildWoopImplementationIntention(
        woopOutcome: String? = null,
        woopObstacle: String? = null,
        woopPlan: String? = null
    ): WoopSummaryResult {
        val outcome = woopOutcome.orEmpty().trim()
        val obstacle = woopObstacle.orEmpty().trim()
        val plan = woopPlan.orEmpty().trim()
        val ifThen = if (obstacle.isNotEmpty() && plan.isNotEmpty()) {
            "If \"$obstacle\", then I will \"$plan\"."
        } else {
            null
        }
        return WoopSummaryResult(
            isComplete = outcome.isNotEmpty() && obstacle.isNotEmpty() && plan.isNotEmpty(),
            ifThenStatement = ifThen,
            outcomeText = outcome.ifBlank { null }
        )
    }

    /**
     * Recommends an ultradian/vigilance restorative break proportional to focused session minutes.
     * Grounded in Kleitman (1963) Basic Rest-Activity Cycle and Ariga & Lleras (2011).
     */
    fun getRestorativeBreakRecommendation(minutesCompleted: Int): RestorativeBreakRecommendation {
        return HabitAutomaticityAndCbtEngine.getRestorativeBreakRecommendation(minutesCompleted)
    }
}

data class TimerSessionSnapshot(
    val phase: String,
    val phaseLabel: String,
    val workSeconds: Int,
    val pausedSeconds: Int,
    val restSeconds: Int,
    val totalElapsedSeconds: Int,
    val phaseElapsedSeconds: Int,
    val phaseTargetSeconds: Int,
    val remainingSeconds: Int,
    val isOvertime: Boolean,
    val overtimeSeconds: Int,
    val formattedRemaining: String,
    val formattedWork: String,
    val formattedPaused: String,
    val formattedRest: String,
    val formattedTotal: String
)

data class TimerFinalizedSummary(
    val linkedBlockId: String?,
    val title: String,
    val actualWorkMinutes: Int,
    val plannedWorkMinutes: Int,
    val workSeconds: Int,
    val pausedSeconds: Int,
    val restSeconds: Int,
    val totalElapsedSeconds: Int,
    val extensionMinutesTotal: Int,
    val interruptionsCount: Int,
    val activeVariant: String,
    val outcome: String, // completed | partly_done | interrupted | overran | cancelled
    val notes: String?
)

/**
 * Pure deterministic work/rest interval timer engine backed by epoch timestamps in AppState.activeTimeBlockTimer.
 * Keeps work time strictly separate from paused time and rest time, and survives process death cleanly.
 * Distinct from deep OS alarms / HardAlarmActivity.
 */
object TimeBlockTimerEngine {

    fun formatDurationSeconds(totalSeconds: Int): String {
        val safe = max(0, totalSeconds)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(java.util.Locale.US, hours, mins, secs)
        } else {
            "%02d:%02d".format(java.util.Locale.US, mins, secs)
        }
    }

    fun startSession(
        linkedBlockId: String? = null,
        title: String = "Deep Focus Sprint",
        category: String = "deep-work",
        targetWorkMinutes: Int = 25,
        shortRestMinutes: Int = 5,
        variant: String = "standard",
        nowEpochMs: Long = System.currentTimeMillis()
    ): ActiveTimeBlockTimerSession {
        val safeWorkMin = targetWorkMinutes.coerceIn(1, 240)
        val safeRestMin = shortRestMinutes.coerceIn(1, 60)
        val cleanVariant = variant.trim().lowercase().takeIf { it in setOf("minimum", "standard", "stretch") } ?: "standard"
        return ActiveTimeBlockTimerSession(
            sessionId = "tbt_$nowEpochMs",
            linkedBlockId = linkedBlockId?.takeIf { it.isNotBlank() },
            title = title.trim().ifBlank { "Deep Focus Sprint" },
            category = category.ifBlank { "deep-work" },
            phase = "work",
            prePausePhase = "work",
            targetWorkSeconds = safeWorkMin * 60,
            targetRestSeconds = safeRestMin * 60,
            accumulatedWorkSeconds = 0,
            accumulatedPausedSeconds = 0,
            accumulatedRestSeconds = 0,
            phaseStartedAtEpochMs = nowEpochMs,
            startedAtEpochMs = nowEpochMs,
            extensionMinutesTotal = 0,
            interruptionsCount = 0,
            interruptionLog = emptyList(),
            activeVariant = cleanVariant,
            notes = null,
            recoveredFromRestart = false
        )
    }

    private fun phaseDeltaSeconds(
        session: ActiveTimeBlockTimerSession,
        nowEpochMs: Long,
        monotonicElapsedDeltaSeconds: Int? = null
    ): Int {
        if (session.phase == "ended") return 0
        if (monotonicElapsedDeltaSeconds != null) {
            return monotonicElapsedDeltaSeconds.coerceIn(0, 12 * 3600)
        }
        if (session.phaseStartedAtEpochMs <= 0L) return 0
        return ((nowEpochMs - session.phaseStartedAtEpochMs) / 1000L).coerceIn(0L, 12L * 3600L).toInt()
    }

    fun commitActivePhaseDelta(
        session: ActiveTimeBlockTimerSession,
        nowEpochMs: Long,
        monotonicElapsedDeltaSeconds: Int? = null
    ): ActiveTimeBlockTimerSession {
        val delta = phaseDeltaSeconds(session, nowEpochMs, monotonicElapsedDeltaSeconds)
        return when (session.phase) {
            "work" -> session.copy(
                accumulatedWorkSeconds = session.accumulatedWorkSeconds + delta,
                phaseStartedAtEpochMs = nowEpochMs
            )
            "paused" -> session.copy(
                accumulatedPausedSeconds = session.accumulatedPausedSeconds + delta,
                phaseStartedAtEpochMs = nowEpochMs
            )
            "short_rest", "long_rest", "custom_rest" -> session.copy(
                accumulatedRestSeconds = session.accumulatedRestSeconds + delta,
                phaseStartedAtEpochMs = nowEpochMs
            )
            else -> session.copy(phaseStartedAtEpochMs = nowEpochMs)
        }
    }

    fun pauseSession(
        session: ActiveTimeBlockTimerSession,
        nowEpochMs: Long = System.currentTimeMillis(),
        monotonicElapsedDeltaSeconds: Int? = null
    ): ActiveTimeBlockTimerSession {
        if (session.phase == "paused" || session.phase == "ended") return session
        val committed = commitActivePhaseDelta(session, nowEpochMs, monotonicElapsedDeltaSeconds)
        return committed.copy(
            prePausePhase = session.phase,
            phase = "paused",
            phaseStartedAtEpochMs = nowEpochMs
        )
    }

    fun resumeSession(
        session: ActiveTimeBlockTimerSession,
        nowEpochMs: Long = System.currentTimeMillis(),
        monotonicElapsedDeltaSeconds: Int? = null
    ): ActiveTimeBlockTimerSession {
        if (session.phase != "paused") return session
        val committed = commitActivePhaseDelta(session, nowEpochMs, monotonicElapsedDeltaSeconds)
        val nextPhase = session.prePausePhase.takeIf {
            it in setOf("work", "short_rest", "long_rest", "custom_rest")
        } ?: "work"
        return committed.copy(
            phase = nextPhase,
            phaseStartedAtEpochMs = nowEpochMs
        )
    }

    fun startRestPhase(
        session: ActiveTimeBlockTimerSession,
        restKind: String = "short_rest",
        restMinutes: Int = 5,
        nowEpochMs: Long = System.currentTimeMillis(),
        monotonicElapsedDeltaSeconds: Int? = null
    ): ActiveTimeBlockTimerSession {
        if (session.phase == "ended") return session
        val committed = commitActivePhaseDelta(session, nowEpochMs, monotonicElapsedDeltaSeconds)
        val resolvedKind = restKind.trim().lowercase().takeIf {
            it in setOf("short_rest", "long_rest", "custom_rest")
        } ?: "short_rest"
        val defaultMins = when (resolvedKind) {
            "long_rest" -> 15
            "short_rest" -> 5
            else -> restMinutes
        }
        val safeRestMins = (if (restMinutes > 0) restMinutes else defaultMins).coerceIn(1, 90)
        return committed.copy(
            phase = resolvedKind,
            prePausePhase = resolvedKind,
            targetRestSeconds = safeRestMins * 60,
            phaseStartedAtEpochMs = nowEpochMs
        )
    }

    fun resumeWorkFromRest(
        session: ActiveTimeBlockTimerSession,
        nowEpochMs: Long = System.currentTimeMillis(),
        monotonicElapsedDeltaSeconds: Int? = null
    ): ActiveTimeBlockTimerSession {
        if (session.phase == "ended") return session
        val committed = commitActivePhaseDelta(session, nowEpochMs, monotonicElapsedDeltaSeconds)
        return committed.copy(
            phase = "work",
            prePausePhase = "work",
            phaseStartedAtEpochMs = nowEpochMs
        )
    }

    /**
     * Explicit extension only (e.g. +5m, +10m, +15m). Never auto-extends silently.
     */
    fun extendWorkSession(
        session: ActiveTimeBlockTimerSession,
        extraMinutes: Int,
        nowEpochMs: Long = System.currentTimeMillis(),
        monotonicElapsedDeltaSeconds: Int? = null
    ): ActiveTimeBlockTimerSession {
        if (session.phase == "ended") return session
        val safeExtra = extraMinutes.coerceIn(1, 120)
        val committed = commitActivePhaseDelta(session, nowEpochMs, monotonicElapsedDeltaSeconds)
        val resumed = if (committed.phase == "paused") {
            committed.copy(phase = "work", prePausePhase = "work")
        } else {
            committed
        }
        return resumed.copy(
            targetWorkSeconds = resumed.targetWorkSeconds + safeExtra * 60,
            extensionMinutesTotal = resumed.extensionMinutesTotal + safeExtra,
            phaseStartedAtEpochMs = nowEpochMs
        )
    }

    fun switchToSmallerVersion(
        session: ActiveTimeBlockTimerSession,
        smallerMinutes: Int = 15,
        smallerTitle: String? = null,
        nowEpochMs: Long = System.currentTimeMillis(),
        monotonicElapsedDeltaSeconds: Int? = null
    ): ActiveTimeBlockTimerSession {
        if (session.phase == "ended") return session
        val committed = commitActivePhaseDelta(session, nowEpochMs, monotonicElapsedDeltaSeconds)
        val safeMin = smallerMinutes.coerceIn(5, max(5, session.targetWorkSeconds / 60))
        val cleanTitle = smallerTitle?.trim()?.takeIf { it.isNotEmpty() } ?: committed.title
        return committed.copy(
            title = cleanTitle,
            phase = "work",
            prePausePhase = "work",
            activeVariant = "minimum",
            targetWorkSeconds = safeMin * 60,
            phaseStartedAtEpochMs = nowEpochMs
        )
    }

    fun logInterruption(
        session: ActiveTimeBlockTimerSession,
        reason: String,
        pauseTimer: Boolean = true,
        nowEpochMs: Long = System.currentTimeMillis(),
        monotonicElapsedDeltaSeconds: Int? = null
    ): ActiveTimeBlockTimerSession {
        if (session.phase == "ended") return session
        val cleanReason = reason.trim().ifBlank { "External interruption" }
        val base = if (pauseTimer) {
            pauseSession(session, nowEpochMs, monotonicElapsedDeltaSeconds)
        } else {
            commitActivePhaseDelta(session, nowEpochMs, monotonicElapsedDeltaSeconds)
        }
        return base.copy(
            interruptionsCount = base.interruptionsCount + 1,
            interruptionLog = (base.interruptionLog + cleanReason).takeLast(15)
        )
    }

    fun recoverSessionAfterRestart(
        session: ActiveTimeBlockTimerSession?,
        nowEpochMs: Long = System.currentTimeMillis()
    ): ActiveTimeBlockTimerSession? {
        if (session == null || session.phase == "ended") return null
        val safeAnchor = if (session.phaseStartedAtEpochMs > nowEpochMs) {
            session.copy(phaseStartedAtEpochMs = nowEpochMs)
        } else {
            session
        }
        val committed = commitActivePhaseDelta(safeAnchor, nowEpochMs)
        return committed.copy(recoveredFromRestart = true)
    }

    fun computeSnapshot(
        session: ActiveTimeBlockTimerSession,
        nowEpochMs: Long = System.currentTimeMillis(),
        monotonicElapsedDeltaSeconds: Int? = null
    ): TimerSessionSnapshot {
        val delta = phaseDeltaSeconds(session, nowEpochMs, monotonicElapsedDeltaSeconds)
        val workSecs = session.accumulatedWorkSeconds + if (session.phase == "work") delta else 0
        val pausedSecs = session.accumulatedPausedSeconds + if (session.phase == "paused") delta else 0
        val restSecs = session.accumulatedRestSeconds +
            if (session.phase in setOf("short_rest", "long_rest", "custom_rest")) delta else 0
        val totalSecs = workSecs + pausedSecs + restSecs

        val isRestPhase = session.phase in setOf("short_rest", "long_rest", "custom_rest")
        val activeElapsedForPhase = when {
            isRestPhase -> restSecs
            else -> workSecs
        }
        val targetForPhase = if (isRestPhase) max(60, session.targetRestSeconds) else max(60, session.targetWorkSeconds)
        val rawRemaining = targetForPhase - activeElapsedForPhase
        val isOvertime = rawRemaining < 0 && session.phase != "paused" && session.phase != "ended"
        val overtimeSecs = max(0, -rawRemaining)
        val remainingSecs = max(0, rawRemaining)

        val phaseLabel = when (session.phase) {
            "work" -> if (isOvertime) "Work · Overtime" else "Active Work"
            "short_rest" -> "Short Rest"
            "long_rest" -> "Long Rest"
            "custom_rest" -> "Custom Rest"
            "paused" -> "Paused (not counted as work)"
            else -> "Completed"
        }

        val formattedRemaining = if (isOvertime) {
            "+${formatDurationSeconds(overtimeSecs)}"
        } else {
            formatDurationSeconds(remainingSecs)
        }

        return TimerSessionSnapshot(
            phase = session.phase,
            phaseLabel = phaseLabel,
            workSeconds = workSecs,
            pausedSeconds = pausedSecs,
            restSeconds = restSecs,
            totalElapsedSeconds = totalSecs,
            phaseElapsedSeconds = activeElapsedForPhase,
            phaseTargetSeconds = targetForPhase,
            remainingSeconds = remainingSecs,
            isOvertime = isOvertime,
            overtimeSeconds = overtimeSecs,
            formattedRemaining = formattedRemaining,
            formattedWork = formatDurationSeconds(workSecs),
            formattedPaused = formatDurationSeconds(pausedSecs),
            formattedRest = formatDurationSeconds(restSecs),
            formattedTotal = formatDurationSeconds(totalSecs)
        )
    }

    fun finalizeSession(
        session: ActiveTimeBlockTimerSession,
        outcomeOverride: String? = null,
        notesOverride: String? = null,
        nowEpochMs: Long = System.currentTimeMillis(),
        monotonicElapsedDeltaSeconds: Int? = null
    ): TimerFinalizedSummary {
        val snap = computeSnapshot(session, nowEpochMs, monotonicElapsedDeltaSeconds)
        val plannedMins = max(1, session.targetWorkSeconds / 60)
        val actualWorkMins = if (snap.workSeconds <= 0) 0 else max(1, (snap.workSeconds + 30) / 60)
        val resolvedOutcome = outcomeOverride?.trim()?.lowercase()?.takeIf {
            it in setOf("completed", "partly_done", "interrupted", "overran", "cancelled")
        } ?: when {
            session.extensionMinutesTotal > 0 || snap.workSeconds > session.targetWorkSeconds + 60 -> "overran"
            actualWorkMins < plannedMins -> "partly_done"
            else -> "completed"
        }
        return TimerFinalizedSummary(
            linkedBlockId = session.linkedBlockId,
            title = session.title,
            actualWorkMinutes = actualWorkMins,
            plannedWorkMinutes = plannedMins,
            workSeconds = snap.workSeconds,
            pausedSeconds = snap.pausedSeconds,
            restSeconds = snap.restSeconds,
            totalElapsedSeconds = snap.totalElapsedSeconds,
            extensionMinutesTotal = session.extensionMinutesTotal,
            interruptionsCount = session.interruptionsCount,
            activeVariant = session.activeVariant,
            outcome = resolvedOutcome,
            notes = notesOverride?.trim()?.takeIf { it.isNotEmpty() } ?: session.notes
        )
    }
}

