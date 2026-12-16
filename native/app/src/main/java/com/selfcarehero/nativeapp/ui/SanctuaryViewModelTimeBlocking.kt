package com.selfcarehero.nativeapp.ui

import androidx.lifecycle.viewModelScope
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine
import com.selfcarehero.nativeapp.domain.EntityRelationEngine
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.FocusSessionEngine
import com.selfcarehero.nativeapp.domain.FocusSessionOutcome
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import android.os.SystemClock
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTimerEngine
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingSettings
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlin.math.max

fun SanctuaryViewModel.openFocusSession(linkedBlockId: String? = null) {
    _focusLinkedBlockId.value = linkedBlockId
    _showFocusSession.value = true
}

fun SanctuaryViewModel.closeFocusSession() {
    _showFocusSession.value = false
    _focusLinkedBlockId.value = null
}

fun SanctuaryViewModel.completeFocusSession(
    blockId: String?,
    durationMinutes: Int,
    title: String,
    targetMinutes: Int = durationMinutes,
    outcome: String = FocusSessionOutcome.COMPLETED.id
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    val safeActual = max(1, durationMinutes)
    val safePlanned = max(1, targetMinutes)
    val outcomeEnum = FocusSessionOutcome.fromId(outcome)

    updateStateWithRipple(nowMs = now) { s ->
        EcosystemCascadeAndUndoEngine.applyFocusSessionCompletedCascade(
            state = s,
            blockId = blockId,
            focusMinutes = safeActual,
            title = title.ifBlank { "Deep Focus Sprint" },
            targetMinutes = safePlanned,
            outcome = outcomeEnum.id,
            nowMs = now,
            todayStr = today
        )
    }
}

internal fun SanctuaryViewModel.syncMonotonicAnchor(session: ActiveTimeBlockTimerSession?) {
    if (session == null || session.phase == "ended") {
        timerMonotonicSessionId = null
        timerMonotonicPhase = null
        timerMonotonicAnchorMs = 0L
        return
    }
    timerMonotonicSessionId = session.sessionId
    timerMonotonicPhase = session.phase
    timerMonotonicAnchorMs = SystemClock.elapsedRealtime()
}

private fun SanctuaryViewModel.monotonicDeltaSecondsOrNull(session: ActiveTimeBlockTimerSession): Int? {
    if (timerMonotonicSessionId != session.sessionId ||
        timerMonotonicPhase != session.phase ||
        timerMonotonicAnchorMs <= 0L
    ) {
        return null
    }
    return ((SystemClock.elapsedRealtime() - timerMonotonicAnchorMs) / 1000L).toInt().coerceIn(0, 12 * 3600)
}

fun SanctuaryViewModel.startPersistedTimer(
    blockId: String? = null,
    title: String? = null,
    targetMinutes: Int? = null,
    variant: String? = null
) {
    val nowMs = System.currentTimeMillis()
    val nowTime = DateTimeUtils.nowTimeStr()
    val today = DateTimeUtils.todayStr()
    lastTimerFinalizeSessionId = null
    updateState(rescheduleAlarms = false, toast = "Focus timer running") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val linked = blockId?.let { id -> tbState.tasks.firstOrNull { it.id == id } }
        val chosenVariant = variant ?: linked?.activeScopeVariant ?: "standard"
        val resolvedTitle = title?.trim()?.takeIf { it.isNotEmpty() }
            ?: linked?.let { TimeBlockLifecycleEngine.resolveEffectiveBlockTitle(it) }
            ?: "Deep Focus Sprint"
        val resolvedDuration = targetMinutes?.coerceIn(1, 240)
            ?: linked?.let { TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(it) }
            ?: 25
        val shortRest = (tbState.settings.shortRestMinutes ?: 5).coerceIn(1, 60)
        val session = TimeBlockTimerEngine.startSession(
            linkedBlockId = linked?.id,
            title = resolvedTitle,
            category = linked?.category ?: "deep-work",
            targetWorkMinutes = resolvedDuration,
            shortRestMinutes = shortRest,
            variant = chosenVariant,
            nowEpochMs = nowMs
        )
        syncMonotonicAnchor(session)
        val updatedTasks = if (linked != null) {
            TimeBlockLifecycleEngine.startTimeBlock(
                tasks = tbState.tasks,
                blockId = linked.id,
                nowTimeStr = nowTime,
                todayStr = today
            )
        } else {
            tbState.tasks
        }
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updatedTasks), s, nowMs)
            .copy(activeTimeBlockTimer = session)
    }
}

fun SanctuaryViewModel.pausePersistedTimer() {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false, toast = "Timer paused — paused time is excluded from work") { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val paused = TimeBlockTimerEngine.pauseSession(cur, nowMs, monoDelta)
        syncMonotonicAnchor(paused)
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val nextTasks = if (!paused.linkedBlockId.isNullOrBlank()) {
            TimeBlockLifecycleEngine.pauseTimeBlock(tbState.tasks, paused.linkedBlockId, "Timer paused calmly")
        } else {
            tbState.tasks
        }
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
            .copy(activeTimeBlockTimer = paused)
    }
}

fun SanctuaryViewModel.resumePersistedTimer() {
    val nowMs = System.currentTimeMillis()
    val nowTime = DateTimeUtils.nowTimeStr()
    val today = DateTimeUtils.todayStr()
    updateState(rescheduleAlarms = false, toast = "Timer resumed") { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val resumed = TimeBlockTimerEngine.resumeSession(cur, nowMs, monoDelta)
            .copy(recoveredFromRestart = false)
        syncMonotonicAnchor(resumed)
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val nextTasks = if (!resumed.linkedBlockId.isNullOrBlank()) {
            TimeBlockLifecycleEngine.resumeTimeBlock(tbState.tasks, resumed.linkedBlockId, nowTime, today)
        } else {
            tbState.tasks
        }
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
            .copy(activeTimeBlockTimer = resumed)
    }
}

fun SanctuaryViewModel.startPersistedTimerRest(restKind: String, restMinutes: Int = 5) {
    val nowMs = System.currentTimeMillis()
    val label = when (restKind) {
        "long_rest" -> "Long rest started"
        "custom_rest" -> "Custom rest (${restMinutes}m) started"
        else -> "Short rest (${restMinutes}m) started"
    }
    updateState(rescheduleAlarms = false, toast = label) { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val rested = TimeBlockTimerEngine.startRestPhase(cur, restKind, restMinutes, nowMs, monoDelta)
        syncMonotonicAnchor(rested)
        s.copy(activeTimeBlockTimer = rested)
    }
}

fun SanctuaryViewModel.resumeWorkFromRest() {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false, toast = "Back to work interval") { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val resumed = TimeBlockTimerEngine.resumeWorkFromRest(cur, nowMs, monoDelta)
        syncMonotonicAnchor(resumed)
        s.copy(activeTimeBlockTimer = resumed)
    }
}

fun SanctuaryViewModel.extendPersistedTimer(extraMinutes: Int) {
    val safeExtra = extraMinutes.coerceIn(1, 120)
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false, toast = "Extended work interval by +${safeExtra}m") { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val extended = TimeBlockTimerEngine.extendWorkSession(cur, safeExtra, nowMs, monoDelta)
        syncMonotonicAnchor(extended)
        s.copy(activeTimeBlockTimer = extended)
    }
}

fun SanctuaryViewModel.switchTimerToSmallerVersion(smallerMinutes: Int = 15, smallerTitle: String? = null) {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false, toast = "Switched to smaller ${smallerMinutes}m scope") { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val linked = cur.linkedBlockId?.let { id -> tbState.tasks.firstOrNull { it.id == id } }
        val targetMins = smallerMinutes.coerceIn(5, 120)
        val targetTitle = smallerTitle?.takeIf { it.isNotBlank() }
            ?: linked?.minimumTitle?.takeIf { it.isNotBlank() }
            ?: cur.title
        val updatedTimer = TimeBlockTimerEngine.switchToSmallerVersion(
            session = cur,
            smallerMinutes = targetMins,
            smallerTitle = targetTitle,
            nowEpochMs = nowMs,
            monotonicElapsedDeltaSeconds = monoDelta
        )
        syncMonotonicAnchor(updatedTimer)
        val nextTasks = if (linked != null) {
            tbState.tasks.map { tb ->
                if (tb.id == linked.id) tb.copy(activeScopeVariant = "minimum", estimatedDurationMinutes = targetMins) else tb
            }
        } else {
            tbState.tasks
        }
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
            .copy(activeTimeBlockTimer = updatedTimer)
    }
}

fun SanctuaryViewModel.logTimerInterruption(reason: String, pauseTimer: Boolean = true) {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false, toast = if (pauseTimer) "Interruption logged & timer paused" else "Interruption logged") { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val updated = TimeBlockTimerEngine.logInterruption(cur, reason, pauseTimer, nowMs, monoDelta)
        syncMonotonicAnchor(updated)
        s.copy(activeTimeBlockTimer = updated)
    }
}

fun SanctuaryViewModel.finishPersistedTimer(outcomeOverride: String? = null, notes: String? = null) {
    val today = DateTimeUtils.todayStr()
    val nowMs = System.currentTimeMillis()
    val nowIso = java.time.Instant.ofEpochMilli(nowMs).toString()
    val nowTime = DateTimeUtils.nowTimeStr()
    updateStateWithRipple(rescheduleAlarms = true, toastOverride = "Focus interval saved", nowMs = nowMs) { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateStateWithRipple null
        if (cur.phase == "ended" || lastTimerFinalizeSessionId == cur.sessionId) {
            return@updateStateWithRipple null
        }
        lastTimerFinalizeSessionId = cur.sessionId
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val summary = TimeBlockTimerEngine.finalizeSession(
            session = cur,
            outcomeOverride = outcomeOverride,
            notesOverride = notes,
            nowEpochMs = nowMs,
            monotonicElapsedDeltaSeconds = monoDelta
        )
        syncMonotonicAnchor(null)
        val safeOutcome = when (summary.outcome) {
            "partly_done" -> FocusSessionOutcome.PARTLY_DONE
            "interrupted" -> FocusSessionOutcome.INTERRUPTED
            else -> FocusSessionOutcome.COMPLETED
        }
        val actualMins = max(1, summary.actualWorkMinutes)
        val rewards = FocusSessionEngine.calculateFocusRewards(actualMins, safeOutcome)
        var matchedCategory = "focus"
        var backTriggered = emptyList<String>()
        val affectedHubs = mutableListOf("focus", "progression")

        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = matchedCategory,
            actionTitle = "Focus: ${cur.title}",
            summary = "Completed ${actualMins}m '${cur.title}' (+${rewards.xp} XP)",
            affectedHubs = affectedHubs,
            xpDelta = rewards.xp,
            coinsDelta = rewards.coins,
            nowMs = nowMs,
            todayStr = today
        ) { base ->
            var nextState = base.copy(
                ev = base.ev + EventRecord(
                    t = nowMs,
                    d = today,
                    n = "focus_${summary.linkedBlockId ?: nowMs}",
                    c = 1,
                    x = rewards.xp
                ),
                coins = base.coins + rewards.coins,
                activeTimeBlockTimer = null
            )
            if (!summary.linkedBlockId.isNullOrBlank()) {
                val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(nextState)
                val isDone = summary.outcome == "completed" || summary.outcome == "overran"
                val nextTasks = tbState.tasks.map { tb ->
                    if (tb.id == summary.linkedBlockId) {
                        matchedCategory = when (tb.category) {
                            "body", "fitness", "health" -> "workout"
                            "study", "learn", "reading" -> "reading"
                            else -> "focus"
                        }
                        tb.copy(
                            completed = isDone,
                            completedAt = if (isDone) nowIso else tb.completedAt,
                            actualEndTime = nowTime,
                            actualDurationMinutes = actualMins,
                            outcome = summary.outcome,
                            status = if (isDone) "done" else if (summary.outcome == "interrupted") "paused" else "planned",
                            actualNotes = summary.notes ?: tb.actualNotes,
                            checkInStatus = "resolved",
                            checkInCompletedAt = nowIso
                        )
                    } else tb
                }
                affectedHubs.add("time_blocking")
                nextState = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), nextState, nowMs)
                if (isDone) {
                    val completedBlock = nextTasks.firstOrNull { it.id == summary.linkedBlockId }
                    if (completedBlock != null) {
                        val back = CrossHubSynergyEngine.applyTimeBlockCompletedBackCascade(nextState, completedBlock, today, nowMs)
                        backTriggered = back.triggeredLinks
                        nextState = back.nextState
                    }
                }
            }
            nextState
        }.let { wrapped ->
            if (matchedCategory != "focus" || backTriggered.isNotEmpty()) {
                val suffix = if (backTriggered.isNotEmpty()) " • ${backTriggered.joinToString(", ")}" else ""
                val updatedRipple = wrapped.ripple.copy(
                    sourceHub = matchedCategory,
                    summary = "${wrapped.ripple.summary}$suffix",
                    affectedHubs = (wrapped.ripple.affectedHubs + affectedHubs).distinct()
                )
                wrapped.copy(
                    nextState = wrapped.nextState.copy(
                        ecosystemFeed = listOf(updatedRipple) + wrapped.nextState.ecosystemFeed.orEmpty().drop(1)
                    ),
                    ripple = updatedRipple
                )
            } else wrapped
        }
    }
}

fun SanctuaryViewModel.cancelPersistedTimer() {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false, toast = "Timer cancelled — scheduled block kept") { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        syncMonotonicAnchor(null)
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val nextTasks = if (!cur.linkedBlockId.isNullOrBlank()) {
            tbState.tasks.map { tb ->
                if (tb.id == cur.linkedBlockId && tb.status == "inProgress") {
                    tb.copy(status = "planned", actualStartTime = null)
                } else tb
            }
        } else {
            tbState.tasks
        }
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
            .copy(activeTimeBlockTimer = null)
    }
}

fun SanctuaryViewModel.dismissTimerRecoveredNotice() {
    updateState(rescheduleAlarms = false) { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        s.copy(activeTimeBlockTimer = cur.copy(recoveredFromRestart = false))
    }
}
// === TIME BLOCKING ===
fun SanctuaryViewModel.saveTimeBlock(task: TimeBlockTask) {
    updateState(rescheduleAlarms = true, toast = "Saved block '${task.title}'") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val exists = tbState.tasks.any { it.id == task.id }
        val nextTasks = if (exists) tbState.tasks.map { if (it.id == task.id) task else it } else tbState.tasks + task
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s)
    }
}

fun SanctuaryViewModel.deleteTimeBlock(blockId: String) {
    val now = System.currentTimeMillis()
    scheduler.clearPendingSnooze(blockId)
    updateState(rescheduleAlarms = true, toast = "Block removed") { s ->
        EntityRelationEngine.deleteTimeBlockAndCascade(s, blockId, now)
    }
}

fun SanctuaryViewModel.quickCreateTimeBlock(
    input: QuickCreateBlockInput,
    currentMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())
) {
    val cleanTitle = input.title.trim()
    if (cleanTitle.isEmpty()) {
        showToast("Enter a block title before adding")
        return
    }
    val today = DateTimeUtils.todayStr()
    val nowMs = System.currentTimeMillis()
    viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            stateMutationMutex.withLock {
                val current = repository.getCurrentAppStateSync()
                val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(current)
                val liveRes = TimeBlockLifecycleEngine.createTimeBlockTask(
                    existingTasks = tbState.tasks,
                    input = input.copy(title = cleanTitle),
                    todayStr = today,
                    nowMinutes = currentMinutes,
                    nowMs = nowMs
                )
                val synced = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = liveRes.tasks), current, nowMs)
                val next = synced.copy(ev = synced.ev + EventRecord(t = nowMs, d = today, n = liveRes.created.id, c = 1, x = 5))
                val beforeLvl = XpAndStreakEngine.computeProgression(current.ev).level
                val afterProg = XpAndStreakEngine.computeProgression(next.ev)
                repository.persistFullState(next)
                val shouldRescheduleAlarms = liveRes.created.inTimeline &&
                    (liveRes.created.reminderEnabled == true || liveRes.created.hardAlarmEnabled == true)
                if (shouldRescheduleAlarms) {
                    scheduler.scheduleAllFromRoom()
                    refreshAlarmHealth()
                }
                val slotSuffix = if (liveRes.created.inTimeline && liveRes.created.scheduledTime.isNotBlank()) {
                    " at ${liveRes.created.scheduledTime}"
                } else {
                    " to Unscheduled pool"
                }
                if (afterProg.level > beforeLvl) {
                    showToast("🎉 Level Up! You reached Level ${afterProg.level} (${afterProg.rankTitle})!")
                } else {
                    showToast("Added '${liveRes.created.title}'$slotSuffix (+5 XP)")
                }
                sendWidgetUpdateBroadcast()
            }
        }.onFailure { err ->
            showToast("Could not save change locally: ${err.message ?: "try again"}")
        }
    }
}

fun SanctuaryViewModel.startTimeBlock(blockId: String) {
    val today = DateTimeUtils.todayStr()
    val nowTime = DateTimeUtils.nowTimeStr()
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false, toast = "Block started") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val nextTasks = TimeBlockLifecycleEngine.startTimeBlock(
            tasks = tbState.tasks,
            blockId = blockId,
            nowTimeStr = nowTime,
            todayStr = today
        )
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
    }
}

fun SanctuaryViewModel.pauseTimeBlock(blockId: String, reason: String = "Paused calmly") {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false, toast = "Block paused — history preserved") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val nextTasks = TimeBlockLifecycleEngine.pauseTimeBlock(tbState.tasks, blockId, reason)
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
    }
}

fun SanctuaryViewModel.resumeTimeBlock(blockId: String) {
    val today = DateTimeUtils.todayStr()
    val nowTime = DateTimeUtils.nowTimeStr()
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false, toast = "Resumed block") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val nextTasks = TimeBlockLifecycleEngine.resumeTimeBlock(
            tasks = tbState.tasks,
            blockId = blockId,
            nowTimeStr = nowTime,
            todayStr = today
        )
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
    }
}

fun SanctuaryViewModel.toggleCompleteTimeBlock(blockId: String) {
    val today = DateTimeUtils.todayStr()
    val nowMs = System.currentTimeMillis()
    val nowIso = java.time.Instant.ofEpochMilli(nowMs).toString()
    updateState(rescheduleAlarms = true) { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val toggled = TimeBlockLifecycleEngine.completeOrReopenTimeBlock(tbState.tasks, blockId, nowIso)
        val synced = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = toggled.tasks), s, nowMs)
        if (toggled.becameCompleted) {
            scheduler.clearPendingSnooze(blockId)
            val completedBlock = toggled.tasks.firstOrNull { it.id == blockId }
            val blockTitle = completedBlock?.title ?: "Time Block"
            var backSummary = ""
            var backTriggered = emptyList<String>()
            val wrapped = EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "focus",
                actionTitle = "Block: $blockTitle",
                summary = "Completed block '$blockTitle' (+15 XP)",
                affectedHubs = listOf("focus", "time_blocking", "progression"),
                xpDelta = 15,
                coinsDelta = 2,
                nowMs = nowMs,
                todayStr = today
            ) { _ ->
                val baseDone = synced.copy(
                    ev = synced.ev + EventRecord(t = nowMs, d = today, n = "tb_done_$blockId", c = 1, x = 15),
                    coins = synced.coins + 2
                )
                if (completedBlock != null) {
                    val cascade = CrossHubSynergyEngine.applyTimeBlockCompletedBackCascade(baseDone, completedBlock, today, nowMs)
                    backSummary = cascade.summaryToast
                    backTriggered = cascade.triggeredLinks
                    cascade.nextState
                } else baseDone
            }
            val finalToast = if (backSummary.isNotBlank()) "Block completed (+15 XP) • $backSummary" else "Block completed (+15 XP, +2 🪙)"
            val finalRipple = if (backTriggered.isNotEmpty()) {
                wrapped.ripple.copy(summary = finalToast)
            } else wrapped.ripple
            val finalState = wrapped.nextState.copy(
                ecosystemFeed = listOf(finalRipple) + wrapped.nextState.ecosystemFeed.orEmpty().drop(1)
            )
            recordUndoSnapshot(
                EcosystemCascadeAndUndoEngine.capturePreRippleSnapshot(s, finalRipple.id, nowMs)
            )
            showUndoableRippleToast(finalToast, finalRipple.id)
            finalState
        } else {
            showToast("Block reopened")
            synced
        }
    }
}

fun SanctuaryViewModel.skipTimeBlock(blockId: String, reason: String = "Skipped intentionally; history preserved") {
    val nowMs = System.currentTimeMillis()
    scheduler.clearPendingSnooze(blockId)
    updateState(rescheduleAlarms = true, toast = "Block skipped — history preserved") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val nextTasks = TimeBlockLifecycleEngine.skipTimeBlock(tbState.tasks, blockId, reason)
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
    }
}

fun SanctuaryViewModel.rescheduleTimeBlock(blockId: String, target: RescheduleTarget) {
    val nowMs = System.currentTimeMillis()
    val label = when (target) {
        is RescheduleTarget.Tomorrow -> "Moved block to tomorrow"
        is RescheduleTarget.Unscheduled -> "Moved block to Unscheduled pool"
        is RescheduleTarget.Recover15m -> "Switched to 15m recovery block"
        is RescheduleTarget.NextFree -> "Placed into next open slot"
        is RescheduleTarget.OffsetMinutes -> if (target.offsetMinutes >= 0) "Shifted +${target.offsetMinutes}m" else "Shifted ${target.offsetMinutes}m"
        is RescheduleTarget.Time -> "Rescheduled to ${target.startTime}"
    }
    updateState(rescheduleAlarms = true, toast = label) { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val nextTasks = TimeBlockLifecycleEngine.rescheduleTimeBlock(tbState.tasks, blockId, target)
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
    }
}

fun SanctuaryViewModel.completeTimeBlockWithCheckIn(
    blockId: String,
    outcome: String,
    actualDurationMinutes: Int,
    actualActivity: String?,
    actualNotes: String?,
    contextReason: String?
) {
    val nowIso = java.time.Instant.now().toString()
    val today = DateTimeUtils.todayStr()
    val nowMs = System.currentTimeMillis()
    if (outcome == "completed" || outcome == "overran") {
        scheduler.clearPendingSnooze(blockId)
    }
    updateState(rescheduleAlarms = true, toast = "Check-in recorded ($outcome)") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val isCompleted = outcome == "completed" || outcome == "overran"
        val nextTasks = tbState.tasks.map { tb ->
            if (tb.id == blockId) {
                tb.copy(
                    completed = isCompleted,
                    completedAt = if (isCompleted) nowIso else tb.completedAt,
                    outcome = outcome,
                    actualDurationMinutes = max(1, actualDurationMinutes),
                    actualActivity = actualActivity?.takeIf { it.isNotBlank() } ?: tb.title,
                    actualNotes = actualNotes?.takeIf { it.isNotBlank() },
                    contextReason = contextReason?.takeIf { it.isNotBlank() },
                    checkInStatus = "resolved",
                    checkInCompletedAt = nowIso
                )
            } else tb
        }
        val synced = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
        if (isCompleted) {
            val resolvedBlock = nextTasks.firstOrNull { it.id == blockId }
            val blockTitle = resolvedBlock?.title ?: "Time Block"
            val wrapped = EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "focus",
                actionTitle = "Check-In: $blockTitle",
                summary = "Checked in '$blockTitle' ($outcome, +20 XP)",
                affectedHubs = listOf("focus", "time_blocking", "progression"),
                xpDelta = 20,
                coinsDelta = 3,
                nowMs = nowMs,
                todayStr = today
            ) { _ ->
                val baseDone = synced.copy(
                    ev = synced.ev + EventRecord(t = nowMs, d = today, n = blockId, c = 1, x = 20),
                    coins = synced.coins + 3
                )
                if (resolvedBlock != null) {
                    CrossHubSynergyEngine.applyTimeBlockCompletedBackCascade(baseDone, resolvedBlock, today, nowMs).nextState
                } else baseDone
            }
            recordUndoSnapshot(
                EcosystemCascadeAndUndoEngine.capturePreRippleSnapshot(s, wrapped.ripple.id, nowMs)
            )
            showUndoableRippleToast(wrapped.ripple.summary, wrapped.ripple.id)
            wrapped.nextState
        } else synced
    }
}

fun SanctuaryViewModel.splitConsecutiveRange(
    dateStr: String,
    startTime: String,
    endTime: String = "",
    segments: List<com.selfcarehero.nativeapp.domain.ConsecutiveBlockSegmentInput>
) {
    val now = System.currentTimeMillis()
    updateState(rescheduleAlarms = true, toast = "Split range into ${segments.size} sequential blocks") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val created = TimeBlockingEngine.createConsecutiveBlockSeries(
            parentRangeId = "rng_$now",
            startSlot = startTime,
            date = dateStr,
            segments = segments,
            nowMs = now
        )
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = tbState.tasks + created), s, now)
    }
}

fun SanctuaryViewModel.savePastTimeLog(draft: TimeBlockLifecycleEngine.PastTimeLogDraft) {
    val validationError = TimeBlockLifecycleEngine.validatePastTimeLogDraft(draft)
    if (validationError != null) {
        showToast(validationError)
        return
    }
    val now = System.currentTimeMillis()
    val submitKey = listOf(
        draft.existingLogId ?: "new",
        draft.date.trim(),
        draft.title.trim().lowercase(),
        draft.timePrecision,
        draft.startTime.trim(),
        draft.endTime.trim(),
        draft.durationMinutes.toString(),
        draft.origin,
        draft.linkedBlockId ?: "",
        draft.linkedTaskId ?: "",
        draft.outcome
    ).joinToString("|")
    if (draft.existingLogId == null && lastPastLogSubmitKey == submitKey && (now - lastPastLogSubmitAtMs) < 900L) {
        return
    }
    lastPastLogSubmitKey = submitKey
    lastPastLogSubmitAtMs = now

    val nowIso = java.time.Instant.ofEpochMilli(now).toString()
    val isEditing = !draft.existingLogId.isNullOrBlank()
    updateState(toast = if (isEditing) "Updated past time log" else "Saved past time log") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val today = DateTimeUtils.todayStr()
        val (nextLogs, _) = TimeBlockLifecycleEngine.upsertPastTimeLog(
            existingLogs = tbState.unplannedTimeLogs,
            draft = draft,
            plannedTasks = tbState.tasks,
            todayStr = today,
            nowIso = nowIso,
            nowMs = now
        )
        // Strict separation: never mutate planned TimeBlockTask items when saving past-time logs
        val nextTb = tbState.copy(unplannedTimeLogs = nextLogs)
        TimeBlockingEngine.syncTimeBlockingToAppState(nextTb, s, now)
    }
}

fun SanctuaryViewModel.deleteUnplannedTimeLog(logId: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Past time record removed") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val nextTb = tbState.copy(unplannedTimeLogs = tbState.unplannedTimeLogs.filterNot { it.id == logId })
        TimeBlockingEngine.syncTimeBlockingToAppState(nextTb, s, now)
    }
}

fun SanctuaryViewModel.addCustomCategory(name: String, icon: String, hexColor: String) {
    updateState(toast = "Added category '$name'") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val (nextTb, _) = TimeBlockingEngine.addCustomCategory(tbState, name, icon = icon, hexColor = hexColor)
        TimeBlockingEngine.syncTimeBlockingToAppState(nextTb, s)
    }
}

fun SanctuaryViewModel.renameCustomCategory(categoryId: String, newName: String) {
    updateState(toast = "Renamed category") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val nextTb = TimeBlockingEngine.renameCategory(tbState, categoryId, newName)
        TimeBlockingEngine.syncTimeBlockingToAppState(nextTb, s)
    }
}

fun SanctuaryViewModel.archiveCustomCategory(categoryId: String, archived: Boolean) {
    updateState(toast = if (archived) "Archived category" else "Restored category") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val nextTb = TimeBlockingEngine.archiveCategory(tbState, categoryId, archived)
        TimeBlockingEngine.syncTimeBlockingToAppState(nextTb, s)
    }
}

fun SanctuaryViewModel.syncWholeSessionDayNote(dateStr: String, noteText: String) {
    updateState(toast = "Day note synced with Journal") { s ->
        TimeBlockingEngine.syncDayNoteToJournal(s, dateStr, noteText)
    }
}

fun SanctuaryViewModel.performDailyShutdown(dateStr: String, rolloverToTomorrow: Boolean) {
    val tomorrowStr = DateTimeUtils.addDays(dateStr, 1)
    updateState(rescheduleAlarms = true, toast = "Daily Shutdown complete!") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val res = TimeBlockingEngine.prepareDailyShutdownRollover(
            tbState.tasks,
            dateStr = dateStr,
            rolloverToTomorrow = rolloverToTomorrow,
            tomorrowStr = tomorrowStr
        )
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = res.updatedTasks), s)
    }
}

fun SanctuaryViewModel.updateTimeBlockingSettings(settings: TimeBlockingSettings) {
    val sanitized = settings.copy(
        startHour = settings.startHour.coerceIn(0, 21),
        endHour = settings.endHour.coerceIn(settings.startHour.coerceIn(0, 21) + 2, 24),
        slotInterval = if (settings.slotInterval == 30) 30 else 60,
        trackingPreference = when (settings.trackingPreference) {
            "ask_minutes", "auto_planned", "timer" -> settings.trackingPreference
            else -> "ask_minutes"
        }
    )
    updateState(rescheduleAlarms = false, toast = "Time blocking settings saved") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(settings = sanitized), s)
    }
}

fun SanctuaryViewModel.resizeTimeBlock(blockId: String, newDurationMinutes: Int) {
    val nowMs = System.currentTimeMillis()
    val safeDur = newDurationMinutes.coerceIn(5, 480)
    updateState(rescheduleAlarms = true, toast = "Resized block to ${safeDur}m") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val updated = TimeBlockLifecycleEngine.resizeTimeBlock(tbState.tasks, blockId, safeDur)
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
    }
}

fun SanctuaryViewModel.combineAdjacentTimeBlocks(firstBlockId: String, secondBlockId: String) {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = true, toast = "Combined adjacent blocks") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val updated = TimeBlockLifecycleEngine.combineAdjacentBlocks(tbState.tasks, firstBlockId, secondBlockId)
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
    }
}

fun SanctuaryViewModel.splitTimeBlock(blockId: String) {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = true, toast = "Split block into 2 halves") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val updated = TimeBlockLifecycleEngine.splitTimeBlock(tbState.tasks, blockId, nowMs)
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
    }
}

fun SanctuaryViewModel.duplicateTimeBlock(blockId: String, targetDate: String? = null) {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = true, toast = "Duplicated block") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val updated = TimeBlockLifecycleEngine.duplicateTimeBlock(tbState.tasks, blockId, targetDate, nowMs)
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
    }
}

fun SanctuaryViewModel.copyDayPlan(sourceDate: String, targetDate: String) {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = true, toast = "Copied plan to $targetDate") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val (updated, _) = TimeBlockLifecycleEngine.copyDayPlan(tbState.tasks, sourceDate, targetDate, includeCompleted = true, nowMs = nowMs)
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
    }
}

fun SanctuaryViewModel.createRecoveryAdaptationBlock(sourceBlockId: String, useMinimumVariant: Boolean = true) {
    val nowMs = System.currentTimeMillis()
    val today = DateTimeUtils.todayStr()
    val nowTime = DateTimeUtils.nowTimeStr()
    updateState(rescheduleAlarms = false, toast = "Created recovery block — original kept in ledger") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val (updated, adapted) = TimeBlockLifecycleEngine.createRecoveryAdaptationBlock(
            tasks = tbState.tasks,
            sourceBlockId = sourceBlockId,
            useMinimumVariant = useMinimumVariant,
            nowTimeStr = nowTime,
            todayStr = today,
            nowMs = nowMs
        )
        var nextState = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
        if (adapted != null && s.activeTimeBlockTimer == null) {
            val shortRest = (tbState.settings.shortRestMinutes ?: 5).coerceIn(1, 60)
            val session = TimeBlockTimerEngine.startSession(
                linkedBlockId = adapted.id,
                title = adapted.title,
                category = adapted.category,
                targetWorkMinutes = adapted.estimatedDurationMinutes,
                shortRestMinutes = shortRest,
                variant = adapted.activeScopeVariant ?: "minimum",
                nowEpochMs = nowMs
            )
            nextState = nextState.copy(activeTimeBlockTimer = session)
        }
        nextState
    }
}

fun SanctuaryViewModel.pauseOrRetireTimeBlock(blockId: String, action: String, reason: String? = null) {
    val nowMs = System.currentTimeMillis()
    val nowIso = java.time.Instant.ofEpochMilli(nowMs).toString()
    val label = if (action == "retire") "Retired plan intentionally" else "Paused plan back to pool"
    updateState(rescheduleAlarms = true, toast = label) { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val updated = TimeBlockLifecycleEngine.pauseOrRetirePlanBlock(tbState.tasks, blockId, action, reason, nowIso)
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
    }
}

fun SanctuaryViewModel.switchBlockScopeVariant(blockId: String, variant: String) {
    val nowMs = System.currentTimeMillis()
    val clean = variant.trim().lowercase().takeIf { it in setOf("minimum", "standard", "stretch") } ?: "standard"
    updateState(rescheduleAlarms = false, toast = "Switched block to $clean scope") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val updated = tbState.tasks.map { tb ->
            if (tb.id != blockId) tb else {
                val temp = tb.copy(activeScopeVariant = clean)
                val dur = TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(temp)
                val nextEnd = if (tb.inTimeline && tb.isFlexible != true && TimeBlockLifecycleEngine.isValidHHMM(tb.scheduledTime)) {
                    DateTimeUtils.calculateEndTime(tb.scheduledTime, dur)
                } else tb.plannedEndTime
                temp.copy(estimatedDurationMinutes = dur, plannedEndTime = nextEnd)
            }
        }
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
    }
}

fun SanctuaryViewModel.autoSlotTimeBlockToSkyWindow(
    blockId: String,
    targetDate: String = DateTimeUtils.todayStr()
) {
    val nowMs = System.currentTimeMillis()
    var feedback = "Auto-slotted onto Sky Calendar"
    updateState(rescheduleAlarms = true) { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val target = tbState.tasks.firstOrNull { it.id == blockId } ?: return@updateState s
        val dur = max(15, target.estimatedDurationMinutes)
        val (slotTime, bandLabel) = TimeBlockingEngine.autoSlotBestSkyWindow(
            tasks = tbState.tasks,
            dateStr = targetDate,
            durationMinutes = dur,
            category = target.category,
            config = s.circadianConfig ?: com.selfcarehero.nativeapp.domain.CircadianConfig()
        )
        val nextEnd = DateTimeUtils.calculateEndTime(slotTime, dur)
        feedback = "Slotted '${target.title}' at $slotTime ($bandLabel window)"
        val updated = tbState.tasks.map { tb ->
            if (tb.id == blockId) {
                tb.copy(
                    date = targetDate,
                    scheduledTime = slotTime,
                    plannedEndTime = nextEnd,
                    inTimeline = true
                )
            } else tb
        }
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
    }
    showToast(feedback)
}


