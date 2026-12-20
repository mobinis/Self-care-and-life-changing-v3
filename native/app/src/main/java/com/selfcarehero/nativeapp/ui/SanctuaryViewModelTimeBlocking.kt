package com.selfcarehero.nativeapp.ui

import androidx.lifecycle.viewModelScope
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine
import com.selfcarehero.nativeapp.domain.EntityRelationEngine
import com.selfcarehero.nativeapp.domain.FocusSessionEngine
import com.selfcarehero.nativeapp.domain.FocusSessionOutcome
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.GamificationAndRewardEngine
import com.selfcarehero.nativeapp.domain.RewardActionKind
import android.os.SystemClock
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTimerEngine
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingSettings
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

fun SanctuaryViewModel.openCreateTimeBlockAtSlot(slot: String) {
    _pendingCreateTimeBlockSlot.value = slot.ifBlank { "09:00" }
}

fun SanctuaryViewModel.consumePendingCreateTimeBlockSlot(): String? {
    val slot = _pendingCreateTimeBlockSlot.value
    if (slot != null) _pendingCreateTimeBlockSlot.value = null
    return slot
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
    updateState(
        rescheduleAlarms = false,
        toast = "Focus timer running",
        onCommitted = { _, after ->
            lastTimerFinalizeSessionId = null
            syncMonotonicAnchor(after.activeTimeBlockTimer)
        }
    ) { s ->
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
    updateState(
        rescheduleAlarms = false,
        toast = "Timer paused — paused time is excluded from work",
        onCommitted = { _, after -> syncMonotonicAnchor(after.activeTimeBlockTimer) }
    ) { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val paused = TimeBlockTimerEngine.pauseSession(cur, nowMs, monoDelta)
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
    updateState(
        rescheduleAlarms = false,
        toast = "Timer resumed",
        onCommitted = { _, after -> syncMonotonicAnchor(after.activeTimeBlockTimer) }
    ) { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val resumed = TimeBlockTimerEngine.resumeSession(cur, nowMs, monoDelta)
            .copy(recoveredFromRestart = false)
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
    updateState(
        rescheduleAlarms = false,
        toast = label,
        onCommitted = { _, after -> syncMonotonicAnchor(after.activeTimeBlockTimer) }
    ) { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val rested = TimeBlockTimerEngine.startRestPhase(cur, restKind, restMinutes, nowMs, monoDelta)
        s.copy(activeTimeBlockTimer = rested)
    }
}

fun SanctuaryViewModel.resumeWorkFromRest() {
    val nowMs = System.currentTimeMillis()
    updateState(
        rescheduleAlarms = false,
        toast = "Back to work interval",
        onCommitted = { _, after -> syncMonotonicAnchor(after.activeTimeBlockTimer) }
    ) { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val resumed = TimeBlockTimerEngine.resumeWorkFromRest(cur, nowMs, monoDelta)
        s.copy(activeTimeBlockTimer = resumed)
    }
}

fun SanctuaryViewModel.extendPersistedTimer(extraMinutes: Int) {
    val safeExtra = extraMinutes.coerceIn(1, 120)
    val nowMs = System.currentTimeMillis()
    updateState(
        rescheduleAlarms = false,
        toast = "Extended work interval by +${safeExtra}m",
        onCommitted = { _, after -> syncMonotonicAnchor(after.activeTimeBlockTimer) }
    ) { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val extended = TimeBlockTimerEngine.extendWorkSession(cur, safeExtra, nowMs, monoDelta)
        s.copy(activeTimeBlockTimer = extended)
    }
}

fun SanctuaryViewModel.switchTimerToSmallerVersion(smallerMinutes: Int = 15, smallerTitle: String? = null) {
    val nowMs = System.currentTimeMillis()
    updateState(
        rescheduleAlarms = false,
        toast = "Switched to smaller ${smallerMinutes}m scope",
        onCommitted = { _, after -> syncMonotonicAnchor(after.activeTimeBlockTimer) }
    ) { s ->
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
    updateState(
        rescheduleAlarms = false,
        toast = if (pauseTimer) "Interruption logged & timer paused" else "Interruption logged",
        onCommitted = { _, after -> syncMonotonicAnchor(after.activeTimeBlockTimer) }
    ) { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val updated = TimeBlockTimerEngine.logInterruption(cur, reason, pauseTimer, nowMs, monoDelta)
        s.copy(activeTimeBlockTimer = updated)
    }
}

fun SanctuaryViewModel.finishPersistedTimer(outcomeOverride: String? = null, notes: String? = null) {
    val today = DateTimeUtils.todayStr()
    val nowMs = System.currentTimeMillis()
    val nowIso = java.time.Instant.ofEpochMilli(nowMs).toString()
    val nowTime = DateTimeUtils.nowTimeStr()
    updateStateWithRipple(
        rescheduleAlarms = true,
        nowMs = nowMs,
        onCommitted = { before, _ ->
            lastTimerFinalizeSessionId = before.activeTimeBlockTimer?.sessionId
            syncMonotonicAnchor(null)
        }
    ) { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateStateWithRipple null
        if (cur.phase == "ended" || lastTimerFinalizeSessionId == cur.sessionId) {
            return@updateStateWithRipple null
        }
        val monoDelta = monotonicDeltaSecondsOrNull(cur)
        val summary = TimeBlockTimerEngine.finalizeSession(
            session = cur,
            outcomeOverride = outcomeOverride,
            notesOverride = notes,
            nowEpochMs = nowMs,
            monotonicElapsedDeltaSeconds = monoDelta
        )
        val safeOutcome = when (summary.outcome) {
            "partly_done" -> FocusSessionOutcome.PARTLY_DONE
            "interrupted" -> FocusSessionOutcome.INTERRUPTED
            else -> FocusSessionOutcome.COMPLETED
        }
        val actualMins = max(1, summary.actualWorkMinutes)
        val rewards = FocusSessionEngine.calculateFocusRewards(actualMins, safeOutcome)

        val tbStateBefore = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val linkedBefore = summary.linkedBlockId?.let { bid -> tbStateBefore.tasks.firstOrNull { it.id == bid } }
        val matchedCategory = when (linkedBefore?.category) {
            "body", "fitness", "health" -> "workout"
            "study", "learn", "reading" -> "reading"
            else -> "focus"
        }
        val affectedHubs = mutableListOf("focus", "progression")
        if (linkedBefore != null) affectedHubs.add("time_blocking")

        val rewardOutcome = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = s.copy(activeTimeBlockTimer = null),
            kind = RewardActionKind.FOCUS_SESSION,
            rawXp = rewards.xp,
            rawCoins = rewards.coins,
            eventNodeId = "focus_${summary.linkedBlockId ?: nowMs}",
            idempotencyKey = summary.linkedBlockId?.takeIf { it.isNotBlank() }?.let { "focus_blk_${it}_$today" },
            todayStr = today,
            nowMs = nowMs,
            emitEventRecord = true
        )
        var workingState = if (safeOutcome != FocusSessionOutcome.INTERRUPTED) {
            GamificationAndRewardEngine.recordQuestProgress(
                state = rewardOutcome.nextState,
                questTypes = setOf("focus"),
                amount = 1,
                todayStr = today
            )
        } else {
            rewardOutcome.nextState
        }

        var backTriggered = emptyList<String>()
        if (!summary.linkedBlockId.isNullOrBlank()) {
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(workingState)
            val isDone = summary.outcome == "completed" || summary.outcome == "overran"
            val nextTasks = tbState.tasks.map { tb ->
                if (tb.id == summary.linkedBlockId) {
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
            workingState = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), workingState, nowMs)
            if (isDone) {
                val completedBlock = nextTasks.firstOrNull { it.id == summary.linkedBlockId }
                if (completedBlock != null) {
                    val back = CrossHubSynergyEngine.applyTimeBlockCompletedBackCascade(workingState, completedBlock, today, nowMs)
                    backTriggered = back.triggeredLinks
                    workingState = back.nextState
                }
            }
        }
        val backSuffix = if (backTriggered.isNotEmpty()) " • ${backTriggered.joinToString(", ")}" else ""
        val summaryText = "Completed ${actualMins}m '${cur.title}' ${GamificationAndRewardEngine.formatRewardSuffix(rewardOutcome)}$backSuffix"

        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = matchedCategory,
            actionTitle = "Focus: ${cur.title}",
            summary = summaryText,
            affectedHubs = affectedHubs.distinct(),
            xpDelta = rewardOutcome.xpAwarded,
            coinsDelta = rewardOutcome.coinsAwarded,
            nowMs = nowMs,
            todayStr = today
        ) { workingState }
    }
}

fun SanctuaryViewModel.cancelPersistedTimer() {
    val nowMs = System.currentTimeMillis()
    updateState(
        rescheduleAlarms = false,
        toast = "Timer cancelled — scheduled block kept",
        onCommitted = { _, _ -> syncMonotonicAnchor(null) }
    ) { s ->
        val cur = s.activeTimeBlockTimer ?: return@updateState s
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
        if (!cur.recoveredFromRestart) return@updateState s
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
    updateState(
        rescheduleAlarms = true,
        toast = "Block removed",
        onCommitted = { _, _ -> scheduler.clearPendingSnooze(blockId) }
    ) { s ->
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
                val liveRes = repository.withStateLock {
                    val current = repository.getCurrentAppStateSync()
                    val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(current)
                    val res = TimeBlockLifecycleEngine.createTimeBlockTask(
                        existingTasks = tbState.tasks,
                        input = input.copy(title = cleanTitle),
                        todayStr = today,
                        nowMinutes = currentMinutes,
                        nowMs = nowMs
                    )
                    val next = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = res.tasks), current, nowMs)
                    repository.persistFullState(next)
                    res
                }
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
                showToast("Added '${liveRes.created.title}'$slotSuffix")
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
    val idempotencyKey = "tb_done_${blockId}_$today"
    viewModelScope.launch(Dispatchers.IO) {
        var pendingRipple: EcosystemCascadeAndUndoEngine.CascadeResult? = null
        var pendingRippleToast: String? = null
        var pendingPlainToast: String? = null
        var clearedSnooze = false
        val committed = updateStateLocked(rescheduleAlarms = true) { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val toggled = TimeBlockLifecycleEngine.completeOrReopenTimeBlock(tbState.tasks, blockId, nowIso)
            val synced = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = toggled.tasks), s, nowMs)
            if (toggled.becameCompleted) {
                clearedSnooze = true
                val completedBlock = toggled.tasks.firstOrNull { it.id == blockId }
                val blockTitle = completedBlock?.title ?: "Time Block"
                val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                    state = synced,
                    kind = RewardActionKind.TIME_BLOCK_COMPLETE,
                    rawXp = 15,
                    rawCoins = 2,
                    eventNodeId = "tb_done_$blockId",
                    idempotencyKey = idempotencyKey,
                    todayStr = today,
                    nowMs = nowMs
                )
                var working = GamificationAndRewardEngine.recordQuestProgress(
                    state = reward.nextState,
                    questTypes = setOf("focus"),
                    amount = 1,
                    todayStr = today
                )
                var backSummary = ""
                if (completedBlock != null) {
                    val cascade = CrossHubSynergyEngine.applyTimeBlockCompletedBackCascade(working, completedBlock, today, nowMs)
                    backSummary = cascade.summaryToast
                    working = cascade.nextState
                }
                val rewardTag = GamificationAndRewardEngine.formatRewardSuffix(reward)
                val finalToast = if (backSummary.isNotBlank()) "Block completed $rewardTag • $backSummary" else "Block completed $rewardTag"
                val wrapped = EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                    state = s,
                    sourceHub = "focus",
                    actionTitle = "Block: $blockTitle",
                    summary = finalToast,
                    affectedHubs = listOf("focus", "time_blocking", "progression"),
                    xpDelta = reward.xpAwarded,
                    coinsDelta = reward.coinsAwarded,
                    nowMs = nowMs,
                    todayStr = today
                ) { working }
                pendingRipple = wrapped
                pendingRippleToast = finalToast
                pendingPlainToast = null
                wrapped.nextState
            } else {
                clearedSnooze = false
                pendingRipple = null
                pendingRippleToast = null
                val withoutEv = synced.copy(
                    ev = synced.ev.filterNot { (it.n == "tb_done_$blockId" || it.n == blockId) && it.d == today }
                )
                val reversed = GamificationAndRewardEngine.reverseAwardedAction(
                    state = withoutEv,
                    kind = RewardActionKind.TIME_BLOCK_COMPLETE,
                    idempotencyKey = idempotencyKey,
                    todayStr = today
                )
                val decremented = GamificationAndRewardEngine.recordQuestProgress(
                    state = reversed,
                    questTypes = setOf("focus"),
                    amount = -1,
                    todayStr = today
                )
                pendingPlainToast = "Block reopened"
                decremented
            }
        }
        if (committed != null && committed.first != committed.second) {
            if (clearedSnooze) scheduler.clearPendingSnooze(blockId)
            val wrapped = pendingRipple
            val rippleToast = pendingRippleToast
            if (wrapped != null && rippleToast != null) {
                recordUndoSnapshot(
                    EcosystemCascadeAndUndoEngine.capturePreRippleSnapshot(committed.first, wrapped.ripple.id, nowMs)
                )
                showUndoableRippleToast(rippleToast, wrapped.ripple.id)
            } else {
                pendingPlainToast?.let { showToast(it) }
            }
        }
    }
}

fun SanctuaryViewModel.skipTimeBlock(blockId: String, reason: String = "Skipped intentionally; history preserved") {
    val nowMs = System.currentTimeMillis()
    updateState(
        rescheduleAlarms = true,
        toast = "Block skipped — history preserved",
        onCommitted = { _, _ -> scheduler.clearPendingSnooze(blockId) }
    ) { s ->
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
    val shouldClearSnooze = outcome == "completed" || outcome == "overran"
    viewModelScope.launch(Dispatchers.IO) {
        var pendingRipple: EcosystemCascadeAndUndoEngine.CascadeResult? = null
        var pendingPlainToast: String? = null
        val committed = updateStateLocked(rescheduleAlarms = true) { s ->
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
                val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                    state = synced,
                    kind = RewardActionKind.TIME_BLOCK_CHECKIN,
                    rawXp = 20,
                    rawCoins = 3,
                    eventNodeId = blockId,
                    idempotencyKey = "tb_done_${blockId}_$today",
                    todayStr = today,
                    nowMs = nowMs
                )
                val withQuests = GamificationAndRewardEngine.recordQuestProgress(
                    state = reward.nextState,
                    questTypes = setOf("focus"),
                    amount = 1,
                    todayStr = today
                )
                val afterBack = if (resolvedBlock != null) {
                    CrossHubSynergyEngine.applyTimeBlockCompletedBackCascade(withQuests, resolvedBlock, today, nowMs).nextState
                } else withQuests
                val wrapped = EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                    state = s,
                    sourceHub = "focus",
                    actionTitle = "Check-In: $blockTitle",
                    summary = "Checked in '$blockTitle' ($outcome, ${GamificationAndRewardEngine.formatRewardSuffix(reward)})",
                    affectedHubs = listOf("focus", "time_blocking", "progression"),
                    xpDelta = reward.xpAwarded,
                    coinsDelta = reward.coinsAwarded,
                    nowMs = nowMs,
                    todayStr = today
                ) { afterBack }
                pendingRipple = wrapped
                pendingPlainToast = null
                wrapped.nextState
            } else {
                pendingRipple = null
                pendingPlainToast = "Check-in recorded ($outcome)"
                synced
            }
        }
        if (committed != null && committed.first != committed.second) {
            if (shouldClearSnooze) scheduler.clearPendingSnooze(blockId)
            val wrapped = pendingRipple
            if (wrapped != null) {
                recordUndoSnapshot(
                    EcosystemCascadeAndUndoEngine.capturePreRippleSnapshot(committed.first, wrapped.ripple.id, nowMs)
                )
                showUndoableRippleToast(wrapped.ripple.summary, wrapped.ripple.id)
            } else {
                pendingPlainToast?.let { showToast(it) }
            }
        }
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
    updateState(
        rescheduleAlarms = false,
        toast = "Created recovery block — original kept in ledger",
        onCommitted = { before, after ->
            if (after.activeTimeBlockTimer != null && before.activeTimeBlockTimer == null) {
                lastTimerFinalizeSessionId = null
                syncMonotonicAnchor(after.activeTimeBlockTimer)
            }
        }
    ) { s ->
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
    var toastText: String? = null
    updateState(
        rescheduleAlarms = true,
        onCommitted = { _, _ -> toastText?.let { showToast(it) } }
    ) { s ->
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
        toastText = "Slotted '${target.title}' at $slotTime ($bandLabel window)"
        TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
    }
}


