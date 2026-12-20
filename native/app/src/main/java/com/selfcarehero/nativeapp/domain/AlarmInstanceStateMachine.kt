package com.selfcarehero.nativeapp.domain

import java.util.Locale

/**
 * Pure alarm occurrence state machine adapted from AOSP DeskClock's AlarmInstance pattern
 * (Apache-2.0 License): SCHEDULED -> RINGING -> SNOOZED -> DISMISSED | MISSED.
 */
enum class AlarmInstanceState {
    SCHEDULED,
    RINGING,
    SNOOZED,
    DISMISSED,
    MISSED;

    companion object {
        fun fromRaw(raw: String?): AlarmInstanceState {
            return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SCHEDULED
        }
    }
}

data class AlarmInstanceRecord(
    val instanceId: String,
    val sourceId: String,
    val uniqueKey: String,
    val sourceType: String,
    val title: String,
    val message: String,
    val state: AlarmInstanceState,
    val deliveryMode: String,
    val plannedTriggerMs: Long,
    val snoozeUntilMs: Long? = null,
    val snoozeMinutes: Int = 10,
    val soundPreset: String = "chime",
    val customAudioUrl: String? = null,
    val vibrationPattern: String = "pulse",
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    val effectiveTriggerMs: Long
        get() = if (state == AlarmInstanceState.SNOOZED && snoozeUntilMs != null) {
            snoozeUntilMs
        } else {
            plannedTriggerMs
        }
}

data class RebootRecoveryPlan(
    val activeToSchedule: List<AlarmInstanceRecord>,
    val transitionedToMissed: List<AlarmInstanceRecord>
)

data class SameMinuteCollisionResolution(
    val winner: AlarmInstanceRecord,
    val superseded: List<AlarmInstanceRecord>
)

object AlarmInstanceStateMachine {
    const val DEFAULT_MISSED_GRACE_MS = 15 * 60_000L

    fun isValidTransition(from: AlarmInstanceState, to: AlarmInstanceState): Boolean {
        return when (from) {
            AlarmInstanceState.SCHEDULED -> to in setOf(
                AlarmInstanceState.SCHEDULED,
                AlarmInstanceState.RINGING,
                AlarmInstanceState.DISMISSED,
                AlarmInstanceState.MISSED
            )
            AlarmInstanceState.RINGING -> to in setOf(
                AlarmInstanceState.SNOOZED,
                AlarmInstanceState.DISMISSED,
                AlarmInstanceState.MISSED,
                AlarmInstanceState.SCHEDULED
            )
            AlarmInstanceState.SNOOZED -> to in setOf(
                AlarmInstanceState.RINGING,
                AlarmInstanceState.SNOOZED,
                AlarmInstanceState.DISMISSED,
                AlarmInstanceState.MISSED,
                AlarmInstanceState.SCHEDULED
            )
            AlarmInstanceState.DISMISSED -> to in setOf(
                AlarmInstanceState.SCHEDULED,
                AlarmInstanceState.DISMISSED
            )
            AlarmInstanceState.MISSED -> to in setOf(
                AlarmInstanceState.SCHEDULED,
                AlarmInstanceState.DISMISSED,
                AlarmInstanceState.MISSED
            )
        }
    }

    fun createScheduled(
        instance: ScheduledAlarmInstance,
        nowMs: Long
    ): AlarmInstanceRecord {
        return AlarmInstanceRecord(
            instanceId = instance.uniqueKey,
            sourceId = instance.sourceId,
            uniqueKey = instance.uniqueKey,
            sourceType = instance.sourceType,
            title = instance.title,
            message = instance.message,
            state = AlarmInstanceState.SCHEDULED,
            deliveryMode = instance.deliveryMode,
            plannedTriggerMs = instance.triggerAtEpochMs,
            snoozeUntilMs = null,
            snoozeMinutes = instance.snoozeDurationMinutes,
            soundPreset = instance.soundPreset,
            customAudioUrl = instance.customAudioUrl,
            vibrationPattern = instance.vibrationPattern,
            createdAtMs = nowMs,
            updatedAtMs = nowMs
        )
    }

    fun createOrUpdateScheduled(
        existing: AlarmInstanceRecord?,
        instance: ScheduledAlarmInstance,
        nowMs: Long
    ): AlarmInstanceRecord {
        if (existing == null) return createScheduled(instance, nowMs)
        return existing.copy(
            sourceId = instance.sourceId,
            uniqueKey = instance.uniqueKey,
            sourceType = instance.sourceType,
            title = instance.title,
            message = instance.message,
            state = AlarmInstanceState.SCHEDULED,
            deliveryMode = instance.deliveryMode,
            plannedTriggerMs = instance.triggerAtEpochMs,
            snoozeUntilMs = null,
            snoozeMinutes = instance.snoozeDurationMinutes,
            soundPreset = instance.soundPreset,
            customAudioUrl = instance.customAudioUrl,
            vibrationPattern = instance.vibrationPattern,
            updatedAtMs = nowMs
        )
    }

    fun transitionToRinging(
        record: AlarmInstanceRecord,
        nowMs: Long
    ): AlarmInstanceRecord {
        val next = when (record.state) {
            AlarmInstanceState.SCHEDULED,
            AlarmInstanceState.SNOOZED,
            AlarmInstanceState.RINGING -> AlarmInstanceState.RINGING
            AlarmInstanceState.DISMISSED,
            AlarmInstanceState.MISSED -> return record
        }
        return record.copy(state = next, updatedAtMs = nowMs)
    }

    fun transitionToSnoozed(
        record: AlarmInstanceRecord,
        snoozeMinutes: Int,
        nowMs: Long
    ): AlarmInstanceRecord {
        if (!isValidTransition(record.state, AlarmInstanceState.SNOOZED)) return record
        val clampedMins = snoozeMinutes.coerceIn(1, 24 * 60)
        val snoozeUntil = AlarmNextTriggerCalculator.computeSnoozeTriggerMs(nowMs, clampedMins)
        return record.copy(
            state = AlarmInstanceState.SNOOZED,
            snoozeUntilMs = snoozeUntil,
            snoozeMinutes = clampedMins,
            updatedAtMs = nowMs
        )
    }

    fun transitionToDismissed(
        record: AlarmInstanceRecord,
        nowMs: Long
    ): AlarmInstanceRecord {
        return record.copy(
            state = AlarmInstanceState.DISMISSED,
            snoozeUntilMs = null,
            updatedAtMs = nowMs
        )
    }

    fun transitionToMissed(
        record: AlarmInstanceRecord,
        nowMs: Long
    ): AlarmInstanceRecord {
        if (!isValidTransition(record.state, AlarmInstanceState.MISSED)) return record
        return record.copy(
            state = AlarmInstanceState.MISSED,
            updatedAtMs = nowMs
        )
    }

    fun handleConcurrentRing(
        currentlyRinging: AlarmInstanceRecord,
        incoming: AlarmInstanceRecord,
        nowMs: Long
    ): Pair<AlarmInstanceRecord, AlarmInstanceRecord> {
        val prevOutcome = if (currentlyRinging.uniqueKey != incoming.uniqueKey) {
            transitionToMissed(currentlyRinging, nowMs)
        } else {
            transitionToRinging(currentlyRinging, nowMs)
        }
        val nextOutcome = transitionToRinging(incoming, nowMs)
        return prevOutcome to nextOutcome
    }

    private fun deliveryModeRank(mode: String): Int {
        return when (mode.trim().lowercase(Locale.ROOT)) {
            "hard", "intrusive" -> 0
            "normal" -> 1
            else -> 2
        }
    }

    /**
     * Resolves multiple alarms firing in the same minute or replacing an already-ringing alarm.
     * Priority order: hard/intrusive > normal > nudge, snoozed > fresh, earlier trigger, earlier creation.
     */
    fun resolveSameMinuteCollision(
        candidates: List<AlarmInstanceRecord>,
        activeRinging: List<AlarmInstanceRecord> = emptyList(),
        nowMs: Long
    ): SameMinuteCollisionResolution? {
        if (candidates.isEmpty()) return null
        val targetMinute = candidates.minOf { it.effectiveTriggerMs / 60_000L }
        val activeOnly = activeRinging.filter { it.state == AlarmInstanceState.RINGING }
        val sameMinuteActive = activeOnly.filter {
            kotlin.math.abs((it.effectiveTriggerMs / 60_000L) - targetMinute) <= 1L
        }
        val staleActive = activeOnly.filter { existing ->
            sameMinuteActive.none { it.uniqueKey == existing.uniqueKey }
        }
        val pool = (candidates + sameMinuteActive).distinctBy { it.uniqueKey }
        val sorted = pool.sortedWith(
            compareBy<AlarmInstanceRecord>(
                { deliveryModeRank(it.deliveryMode) },
                { if (it.state == AlarmInstanceState.SNOOZED || it.uniqueKey.startsWith("snooze:")) 0 else 1 },
                { it.effectiveTriggerMs },
                { it.createdAtMs },
                { it.uniqueKey }
            )
        )
        val primary = sorted.first().copy(
            state = AlarmInstanceState.RINGING,
            snoozeUntilMs = null,
            updatedAtMs = nowMs
        )
        val supersededFromPool = sorted.drop(1)
            .filter { it.uniqueKey != primary.uniqueKey }
            .map { transitionToMissed(it, nowMs) }
        val supersededStale = staleActive
            .filter { it.uniqueKey != primary.uniqueKey }
            .map { transitionToMissed(it, nowMs) }
        return SameMinuteCollisionResolution(
            winner = primary,
            superseded = supersededStale + supersededFromPool
        )
    }

    fun mergeActiveSnoozes(
        roomRecords: List<AlarmInstanceRecord>,
        prefSnoozes: List<PendingSnoozeRecord>,
        nowMs: Long
    ): List<PendingSnoozeRecord> {
        val fromRoom = roomRecords
            .filter { it.state == AlarmInstanceState.SNOOZED && it.effectiveTriggerMs > nowMs }
            .map { rec ->
                PendingSnoozeRecord(
                    uniqueKey = rec.uniqueKey,
                    sourceId = rec.sourceId,
                    sourceType = rec.sourceType,
                    title = rec.title,
                    message = rec.message,
                    triggerAtEpochMs = rec.effectiveTriggerMs,
                    deliveryMode = rec.deliveryMode,
                    snoozeDurationMinutes = rec.snoozeMinutes.coerceAtLeast(1),
                    soundPreset = rec.soundPreset,
                    customAudioUrl = rec.customAudioUrl,
                    vibrationPattern = rec.vibrationPattern
                )
            }
        val fromPrefs = prefSnoozes.filter { it.triggerAtEpochMs > nowMs }
        val byKey = linkedMapOf<String, PendingSnoozeRecord>()
        fromPrefs.forEach { byKey[it.uniqueKey] = it }
        fromRoom.forEach { byKey[it.uniqueKey] = it }
        return byKey.values.sortedBy { it.triggerAtEpochMs }
    }

    /**
     * Reconciles persisted instances after a reboot, crash, or clock shift:
     * - Future SCHEDULED and SNOOZED instances remain active and are rescheduled cleanly.
     * - RINGING instances interrupted by power-off become MISSED unless in [excludeLiveRingingKeys].
     * - Past-due SCHEDULED/SNOOZED older than [missedGraceMs] become MISSED.
     * - Past-due SCHEDULED/SNOOZED within [missedGraceMs] remain scheduled for immediate catch-up.
     */
    fun reconcileAfterReboot(
        persisted: List<AlarmInstanceRecord>,
        nowMs: Long,
        missedGraceMs: Long = DEFAULT_MISSED_GRACE_MS,
        excludeLiveRingingKeys: Set<String> = emptySet(),
        catchUpLeadMs: Long = 1_500L
    ): RebootRecoveryPlan {
        val toSchedule = mutableListOf<AlarmInstanceRecord>()
        val missed = mutableListOf<AlarmInstanceRecord>()
        val safeCatchUpLeadMs = catchUpLeadMs.coerceAtLeast(1_500L)

        persisted.forEach { record ->
            when (record.state) {
                AlarmInstanceState.RINGING -> {
                    if (record.uniqueKey !in excludeLiveRingingKeys) {
                        missed.add(transitionToMissed(record, nowMs))
                    }
                }
                AlarmInstanceState.SCHEDULED,
                AlarmInstanceState.SNOOZED -> {
                    val targetMs = record.effectiveTriggerMs
                    if (targetMs > nowMs) {
                        toSchedule.add(record)
                    } else if (nowMs - targetMs <= missedGraceMs) {
                        toSchedule.add(
                            if (record.state == AlarmInstanceState.SNOOZED) {
                                record.copy(snoozeUntilMs = nowMs + safeCatchUpLeadMs, updatedAtMs = nowMs)
                            } else {
                                record.copy(plannedTriggerMs = nowMs + safeCatchUpLeadMs, updatedAtMs = nowMs)
                            }
                        )
                    } else {
                        missed.add(transitionToMissed(record, nowMs))
                    }
                }
                AlarmInstanceState.DISMISSED,
                AlarmInstanceState.MISSED -> Unit
            }
        }

        return RebootRecoveryPlan(
            activeToSchedule = toSchedule.sortedBy { it.effectiveTriggerMs },
            transitionedToMissed = missed
        )
    }

    fun createSnoozed(
        instance: ScheduledAlarmInstance,
        snoozeMinutes: Int,
        nowMs: Long
    ): AlarmInstanceRecord {
        return AlarmInstanceRecord(
            instanceId = instance.uniqueKey,
            sourceId = instance.sourceId,
            uniqueKey = instance.uniqueKey,
            sourceType = instance.sourceType,
            title = instance.title,
            message = instance.message,
            state = AlarmInstanceState.SNOOZED,
            deliveryMode = instance.deliveryMode,
            plannedTriggerMs = instance.triggerAtEpochMs,
            snoozeUntilMs = instance.triggerAtEpochMs,
            snoozeMinutes = snoozeMinutes.coerceIn(1, 24 * 60),
            soundPreset = instance.soundPreset,
            customAudioUrl = instance.customAudioUrl,
            vibrationPattern = instance.vibrationPattern,
            createdAtMs = nowMs,
            updatedAtMs = nowMs
        )
    }

    /**
     * Merges a newly computed schedule slot against an existing persisted record so that:
     * - An actively RINGING occurrence is never overwritten mid-ring by background rescheduling.
     * - An active future SNOOZED record retains its SNOOZED state and snoozeUntilMs.
     */
    fun createFromScheduledOrExisting(
        instance: ScheduledAlarmInstance,
        existing: AlarmInstanceRecord?,
        nowMs: Long
    ): AlarmInstanceRecord {
        if (existing != null &&
            existing.state == AlarmInstanceState.RINGING &&
            kotlin.math.abs(nowMs - existing.updatedAtMs) < DEFAULT_MISSED_GRACE_MS
        ) {
            return existing
        }
        if (existing != null &&
            existing.state == AlarmInstanceState.SNOOZED &&
            (existing.snoozeUntilMs ?: 0L) > nowMs &&
            instance.uniqueKey.startsWith("snooze:")
        ) {
            return existing.copy(
                deliveryMode = instance.deliveryMode,
                snoozeUntilMs = instance.triggerAtEpochMs,
                updatedAtMs = nowMs
            )
        }
        val createdAt = existing?.createdAtMs ?: nowMs
        return if (instance.uniqueKey.startsWith("snooze:")) {
            createSnoozed(instance, instance.snoozeDurationMinutes, nowMs).copy(createdAtMs = createdAt)
        } else {
            createScheduled(instance, nowMs).copy(createdAtMs = createdAt)
        }
    }

    fun toScheduledAlarmInstance(
        record: AlarmInstanceRecord,
        allowHardAlarms: Boolean = true
    ): ScheduledAlarmInstance {
        val rawMode = record.deliveryMode
        val effectiveMode = if (!allowHardAlarms && (rawMode == "hard" || rawMode == "intrusive")) {
            "normal"
        } else {
            rawMode
        }
        return ScheduledAlarmInstance(
            uniqueKey = record.uniqueKey,
            sourceId = record.sourceId,
            sourceType = record.sourceType,
            requestCode = AlarmNextTriggerCalculator.stableRequestCode(record.uniqueKey),
            title = record.title,
            message = record.message,
            triggerAtEpochMs = record.effectiveTriggerMs,
            deliveryMode = effectiveMode,
            snoozeDurationMinutes = record.snoozeMinutes.coerceAtLeast(1),
            category = if (record.state == AlarmInstanceState.SNOOZED) "snoozed" else "routine",
            soundPreset = record.soundPreset,
            customAudioUrl = record.customAudioUrl,
            vibrationPattern = record.vibrationPattern
        )
    }
}

