package com.selfcarehero.nativeapp.domain

import kotlin.math.abs

data class WatchdogAuditInput(
    val instances: List<AlarmInstanceRecord>,
    val plannedSchedules: List<ScheduledAlarmInstance>,
    val nextAlarmClockTriggerMs: Long?,
    val nowMs: Long,
    val missedGraceMs: Long = 120_000L
)

data class WatchdogAuditResult(
    val newlyMissed: List<AlarmInstanceRecord>,
    val staleRingingTimeout: List<AlarmInstanceRecord>,
    val needsReschedule: Boolean,
    val reason: String? = null
)

/**
 * Pure watchdog logic comparing stored alarm instances and planned schedules against
 * the OS AlarmManager.nextAlarmClock() readout.
 */
object AlarmWatchdogEvaluator {

    fun evaluate(input: WatchdogAuditInput): WatchdogAuditResult {
        val now = input.nowMs
        val grace = input.missedGraceMs.coerceAtLeast(30_000L)

        // 1. Instances that were due cleanly in the past and never reached RINGING or DISMISSED
        val newlyMissed = input.instances
            .filter { rec ->
                when (rec.state) {
                    AlarmInstanceState.SCHEDULED -> rec.triggerTimeMs + grace < now
                    AlarmInstanceState.SNOOZED -> (rec.snoozeUntilMs ?: rec.triggerTimeMs) + grace < now
                    else -> false
                }
            }
            .map { rec -> AlarmInstanceStateMachine.transitionToMissed(rec, now) }

        // 2. Orphaned RINGING instances stuck beyond ring timeout
        val staleRinging = input.instances
            .filter { rec ->
                rec.state == AlarmInstanceState.RINGING &&
                    (rec.updatedAtMs + AlarmRingTimeoutPolicy.DEFAULT_RING_TIMEOUT_MS + grace < now)
            }
            .map { rec -> AlarmInstanceStateMachine.transitionToMissed(rec, now) }

        // 3. Verify next AlarmManager.AlarmClock matches earliest upcoming hard alarm
        val earliestPlannedHard = input.plannedSchedules
            .filter {
                it.triggerAtEpochMs > now &&
                    (it.deliveryMode == "hard" || it.deliveryMode == "intrusive")
            }
            .minByOrNull { it.triggerAtEpochMs }

        val clockDriftDetected = when {
            earliestPlannedHard != null && input.nextAlarmClockTriggerMs == null -> true
            earliestPlannedHard != null && input.nextAlarmClockTriggerMs != null ->
                abs(input.nextAlarmClockTriggerMs - earliestPlannedHard.triggerAtEpochMs) > 60_000L
            else -> false
        }

        // Also reschedule if future non-hard planned items aren't represented in active SCHEDULED instances
        val activeScheduledKeys = input.instances
            .filter { it.state == AlarmInstanceState.SCHEDULED || it.state == AlarmInstanceState.SNOOZED }
            .map { it.instanceKey }
            .toSet()
        val missingFutureInstances = input.plannedSchedules.any {
            it.triggerAtEpochMs > now && it.uniqueKey !in activeScheduledKeys
        }

        val needsReschedule = clockDriftDetected || missingFutureInstances || newlyMissed.isNotEmpty()
        val reason = when {
            clockDriftDetected -> "system_next_alarm_clock_mismatch"
            missingFutureInstances -> "missing_scheduled_instance_records"
            newlyMissed.isNotEmpty() -> "missed_alarm_recovery"
            else -> null
        }

        return WatchdogAuditResult(
            newlyMissed = newlyMissed,
            staleRingingTimeout = staleRinging,
            needsReschedule = needsReschedule,
            reason = reason
        )
    }
}
