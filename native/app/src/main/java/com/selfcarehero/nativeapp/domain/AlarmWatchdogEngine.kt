package com.selfcarehero.nativeapp.domain

import kotlin.math.abs

data class WatchdogAuditReport(
    val overdueUnfired: List<AlarmInstanceRecord>,
    val staleRinging: List<AlarmInstanceRecord>,
    val missedToNotify: List<AlarmInstanceRecord>,
    val nextExpectedHardTriggerMs: Long?,
    val systemAlarmClockMissing: Boolean,
    val missingScheduledCount: Int,
    val needsReschedule: Boolean
)

/**
 * Pure JVM-testable reconciliation engine for [AlarmWatchdogWorker] and app-open audits.
 * Detects:
 * 1) Due SCHEDULED / SNOOZED instances that never transitioned to RINGING ([MISSED_DUE_GRACE_MS]).
 * 2) Stale RINGING instances stranded past the 10-minute timeout.
 * 3) Mismatches between expected hard alarms and Android's `AlarmManager.getNextAlarmClock()`.
 * 4) Expected Room schedule keys missing or drifted out of AlarmManager bookkeeping.
 */
object AlarmWatchdogEngine {
    const val MISSED_DUE_GRACE_MS = 2 * 60_000L
    const val STALE_RINGING_GRACE_MS = AlarmRingingPolicy.MAX_RING_DURATION_MS + 60_000L
    const val CLOCK_DRIFT_TOLERANCE_MS = 65_000L

    fun audit(
        persisted: List<AlarmInstanceRecord>,
        expectedPlan: List<ScheduledAlarmInstance>,
        nextSystemAlarmClockMs: Long?,
        nowMs: Long,
        missedDueGraceMs: Long = MISSED_DUE_GRACE_MS,
        staleRingingGraceMs: Long = STALE_RINGING_GRACE_MS
    ): WatchdogAuditReport {
        val overdueUnfired = mutableListOf<AlarmInstanceRecord>()
        val staleRinging = mutableListOf<AlarmInstanceRecord>()
        val missedToNotify = mutableListOf<AlarmInstanceRecord>()

        persisted.forEach { record ->
            when (record.state) {
                AlarmInstanceState.SCHEDULED,
                AlarmInstanceState.SNOOZED -> {
                    if (nowMs - record.effectiveTriggerMs >= missedDueGraceMs) {
                        val missed = AlarmInstanceStateMachine.transitionToMissed(record, nowMs)
                        overdueUnfired.add(missed)
                        missedToNotify.add(missed)
                    }
                }
                AlarmInstanceState.RINGING -> {
                    if (nowMs - record.updatedAtMs >= staleRingingGraceMs) {
                        val missed = AlarmInstanceStateMachine.transitionToMissed(record, nowMs)
                        staleRinging.add(missed)
                        missedToNotify.add(missed)
                    }
                }
                AlarmInstanceState.DISMISSED,
                AlarmInstanceState.MISSED -> Unit
            }
        }

        val futureHardInstances = expectedPlan
            .filter {
                it.triggerAtEpochMs > nowMs &&
                    (it.deliveryMode.equals("hard", ignoreCase = true) ||
                        it.deliveryMode.equals("intrusive", ignoreCase = true))
            }
            .sortedBy { it.triggerAtEpochMs }

        val nextExpectedHardTriggerMs = futureHardInstances.firstOrNull()?.triggerAtEpochMs
        val systemAlarmClockMissing = if (nextExpectedHardTriggerMs != null) {
            nextSystemAlarmClockMs == null ||
                abs(nextSystemAlarmClockMs - nextExpectedHardTriggerMs) > CLOCK_DRIFT_TOLERANCE_MS
        } else {
            false
        }

        val activeByKey = persisted
            .filter { it.state == AlarmInstanceState.SCHEDULED || it.state == AlarmInstanceState.SNOOZED }
            .associateBy { it.uniqueKey }

        val missingScheduledCount = expectedPlan.count { expected ->
            val persistedRow = activeByKey[expected.uniqueKey]
            persistedRow == null ||
                abs(persistedRow.effectiveTriggerMs - expected.triggerAtEpochMs) > CLOCK_DRIFT_TOLERANCE_MS
        }

        val needsReschedule = systemAlarmClockMissing ||
            missingScheduledCount > 0 ||
            overdueUnfired.isNotEmpty() ||
            staleRinging.isNotEmpty()

        return WatchdogAuditReport(
            overdueUnfired = overdueUnfired,
            staleRinging = staleRinging,
            missedToNotify = missedToNotify,
            nextExpectedHardTriggerMs = nextExpectedHardTriggerMs,
            systemAlarmClockMissing = systemAlarmClockMissing,
            missingScheduledCount = missingScheduledCount,
            needsReschedule = needsReschedule
        )
    }
}
