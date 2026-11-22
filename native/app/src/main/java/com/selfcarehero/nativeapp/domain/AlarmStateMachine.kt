package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable

enum class AlarmInstanceState {
    SCHEDULED,
    RINGING,
    SNOOZED,
    DISMISSED,
    MISSED
}

@Serializable
data class AlarmInstanceRecord(
    val instanceKey: String,
    val sourceId: String,
    val sourceType: String,
    val title: String,
    val deliveryMode: String,
    val state: AlarmInstanceState,
    val plannedTimeMs: Long,
    val triggerTimeMs: Long,
    val snoozeUntilMs: Long? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

data class SameMinuteCollisionResolution(
    val winner: AlarmInstanceRecord,
    val superseded: List<AlarmInstanceRecord>
)

object AlarmInstanceStateMachine {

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
                AlarmInstanceState.RINGING,
                AlarmInstanceState.DISMISSED
            )
            AlarmInstanceState.MISSED -> to in setOf(
                AlarmInstanceState.SCHEDULED,
                AlarmInstanceState.RINGING,
                AlarmInstanceState.DISMISSED,
                AlarmInstanceState.MISSED
            )
        }
    }

    /**
     * Schedules a planned instance or preserves an active future SNOOZED instance across reschedules/reboots.
     */
    fun scheduleOrPreserveSnooze(
        existing: AlarmInstanceRecord?,
        scheduled: ScheduledAlarmInstance,
        nowMs: Long
    ): AlarmInstanceRecord {
        if (existing != null &&
            existing.state == AlarmInstanceState.SNOOZED &&
            (existing.snoozeUntilMs ?: 0L) > nowMs
        ) {
            return existing.copy(
                title = scheduled.title,
                deliveryMode = scheduled.deliveryMode,
                triggerTimeMs = existing.snoozeUntilMs ?: scheduled.triggerAtEpochMs,
                updatedAtMs = nowMs
            )
        }
        return AlarmInstanceRecord(
            instanceKey = scheduled.uniqueKey,
            sourceId = scheduled.sourceId,
            sourceType = scheduled.sourceType,
            title = scheduled.title,
            deliveryMode = scheduled.deliveryMode,
            state = AlarmInstanceState.SCHEDULED,
            plannedTimeMs = scheduled.triggerAtEpochMs,
            triggerTimeMs = scheduled.triggerAtEpochMs,
            snoozeUntilMs = null,
            createdAtMs = existing?.createdAtMs ?: nowMs,
            updatedAtMs = nowMs
        )
    }

    fun transitionToRinging(
        existing: AlarmInstanceRecord?,
        instanceKey: String,
        sourceId: String,
        sourceType: String,
        title: String,
        deliveryMode: String,
        plannedTimeMs: Long,
        nowMs: Long
    ): AlarmInstanceRecord {
        return AlarmInstanceRecord(
            instanceKey = instanceKey,
            sourceId = sourceId,
            sourceType = sourceType,
            title = title,
            deliveryMode = deliveryMode,
            state = AlarmInstanceState.RINGING,
            plannedTimeMs = existing?.plannedTimeMs ?: plannedTimeMs,
            triggerTimeMs = nowMs,
            snoozeUntilMs = null,
            createdAtMs = existing?.createdAtMs ?: nowMs,
            updatedAtMs = nowMs
        )
    }

    fun transitionToSnoozed(
        existing: AlarmInstanceRecord?,
        instanceKey: String,
        sourceId: String,
        sourceType: String,
        title: String,
        deliveryMode: String,
        snoozeMinutes: Int,
        nowMs: Long
    ): AlarmInstanceRecord {
        val snoozeUntil = AlarmNextTriggerCalculator.computeSnoozeTriggerMs(nowMs, snoozeMinutes)
        return AlarmInstanceRecord(
            instanceKey = instanceKey,
            sourceId = sourceId,
            sourceType = sourceType,
            title = title,
            deliveryMode = deliveryMode,
            state = AlarmInstanceState.SNOOZED,
            plannedTimeMs = existing?.plannedTimeMs ?: snoozeUntil,
            triggerTimeMs = snoozeUntil,
            snoozeUntilMs = snoozeUntil,
            createdAtMs = existing?.createdAtMs ?: nowMs,
            updatedAtMs = nowMs
        )
    }

    fun transitionToDismissed(existing: AlarmInstanceRecord, nowMs: Long): AlarmInstanceRecord {
        return existing.copy(
            state = AlarmInstanceState.DISMISSED,
            snoozeUntilMs = null,
            updatedAtMs = nowMs
        )
    }

    fun transitionToMissed(existing: AlarmInstanceRecord, nowMs: Long): AlarmInstanceRecord {
        return existing.copy(
            state = AlarmInstanceState.MISSED,
            snoozeUntilMs = null,
            updatedAtMs = nowMs
        )
    }

    private fun deliveryModeRank(mode: String): Int {
        return when (mode.trim().lowercase()) {
            "hard", "intrusive" -> 0
            "normal" -> 1
            else -> 2
        }
    }

    /**
     * Resolves multiple alarms firing in the same minute or replacing an already-ringing alarm.
     * Priority order: hard > normal > nudge, snoozed > fresh, earlier trigger, earlier creation.
     */
    fun resolveSameMinuteCollision(
        candidates: List<AlarmInstanceRecord>,
        activeRinging: List<AlarmInstanceRecord> = emptyList(),
        nowMs: Long
    ): SameMinuteCollisionResolution? {
        if (candidates.isEmpty()) return null
        val targetMinute = candidates.minOf { it.triggerTimeMs / 60_000L }
        val activeOnly = activeRinging.filter { it.state == AlarmInstanceState.RINGING }
        val sameMinuteActive = activeOnly.filter {
            kotlin.math.abs((it.triggerTimeMs / 60_000L) - targetMinute) <= 1L
        }
        val staleActive = activeOnly.filter { existing ->
            sameMinuteActive.none { it.instanceKey == existing.instanceKey }
        }
        val pool = (candidates + sameMinuteActive).distinctBy { it.instanceKey }
        val sorted = pool.sortedWith(
            compareBy<AlarmInstanceRecord>(
                { deliveryModeRank(it.deliveryMode) },
                { if (it.state == AlarmInstanceState.SNOOZED || it.instanceKey.startsWith("snooze:")) 0 else 1 },
                { it.triggerTimeMs },
                { it.createdAtMs },
                { it.instanceKey }
            )
        )
        val primary = sorted.first().copy(
            state = AlarmInstanceState.RINGING,
            snoozeUntilMs = null,
            updatedAtMs = nowMs
        )
        val supersededFromPool = sorted.drop(1)
            .filter { it.instanceKey != primary.instanceKey }
            .map { transitionToMissed(it, nowMs) }
        val supersededStale = staleActive
            .filter { it.instanceKey != primary.instanceKey }
            .map { transitionToMissed(it, nowMs) }
        return SameMinuteCollisionResolution(
            winner = primary,
            superseded = supersededStale + supersededFromPool
        )
    }

    /**
     * Recovers persisted instances after reboot / process death:
     * - Future SNOOZED instances survive untouched so snooze persists across reboot
     * - Any active RINGING across a reboot becomes MISSED
     * - Past-due SCHEDULED or expired SNOOZED older than overdueGraceMs become MISSED
     */
    fun recoverAfterReboot(
        instances: List<AlarmInstanceRecord>,
        nowMs: Long,
        overdueGraceMs: Long = 2 * 60_000L
    ): List<AlarmInstanceRecord> {
        return instances.map { item ->
            when (item.state) {
                AlarmInstanceState.RINGING -> transitionToMissed(item, nowMs)
                AlarmInstanceState.SNOOZED -> {
                    val until = item.snoozeUntilMs ?: item.triggerTimeMs
                    if (until + overdueGraceMs < nowMs) {
                        transitionToMissed(item, nowMs)
                    } else {
                        item
                    }
                }
                AlarmInstanceState.SCHEDULED -> {
                    if (item.triggerTimeMs + overdueGraceMs < nowMs) {
                        transitionToMissed(item, nowMs)
                    } else {
                        item
                    }
                }
                AlarmInstanceState.DISMISSED, AlarmInstanceState.MISSED -> item
            }
        }
    }
}
