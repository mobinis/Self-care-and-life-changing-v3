package com.selfcarehero.nativeapp.domain

/**
 * Pure JVM-testable watchdog & missed-alarm reconciliation engine.
 * Compares persisted [AlarmInstanceRecord] state + expected reschedule plan + Android's
 * `AlarmManager.nextAlarmClock` timestamp to catch dropped or overdue alarms.
 */
object AlarmWatchdogPolicy {
    const val OVERDUE_GRACE_MS: Long = 2 * 60_000L
    const val CLOCK_DRIFT_TOLERANCE_MS: Long = 10_000L

    data class WatchdogDecision(
        val overdueMissedRecords: List<AlarmInstanceRecord>,
        val missingPlanKeys: List<String>,
        val hardClockDesynced: Boolean,
        val needsReschedule: Boolean
    ) {
        val reason: String
            get() = buildList {
                if (overdueMissedRecords.isNotEmpty()) add("overdue=${overdueMissedRecords.size}")
                if (missingPlanKeys.isNotEmpty()) add("missing=${missingPlanKeys.size}")
                if (hardClockDesynced) add("clock_desynced")
            }.ifEmpty { listOf("in_sync") }.joinToString(",")
    }

    fun evaluateWatchdog(
        persistedRecords: List<AlarmInstanceRecord>,
        expectedPlan: List<ScheduledAlarmInstance>,
        nextSystemAlarmClockMs: Long?,
        nowMs: Long,
        overdueGraceMs: Long = OVERDUE_GRACE_MS
    ): WatchdogDecision {
        // 1. Any SCHEDULED/SNOOZED instance whose effective trigger elapsed past grace without ringing/dismissing
        val overdueMissed = persistedRecords.filter { rec ->
            (rec.state == AlarmInstanceState.SCHEDULED || rec.state == AlarmInstanceState.SNOOZED) &&
                rec.effectiveTriggerMs + overdueGraceMs < nowMs
        }

        // 2. Active future instances expected by the reschedule plan that are missing from persisted active state
        val persistedActiveKeys = persistedRecords
            .filter {
                it.state == AlarmInstanceState.SCHEDULED ||
                    it.state == AlarmInstanceState.SNOOZED ||
                    it.state == AlarmInstanceState.RINGING
            }
            .map { it.uniqueKey }
            .toSet()

        val futurePlan = expectedPlan.filter { it.triggerAtEpochMs > nowMs }
        val missingPlanKeys = futurePlan
            .map { it.uniqueKey }
            .filter { it !in persistedActiveKeys }

        // 3. Compare expected earliest hard alarm with AlarmManager.nextAlarmClock
        val earliestHardTrigger = futurePlan
            .filter { it.deliveryMode == "hard" || it.deliveryMode == "intrusive" }
            .minByOrNull { it.triggerAtEpochMs }
            ?.triggerAtEpochMs

        val hardClockDesynced = if (earliestHardTrigger != null) {
            nextSystemAlarmClockMs == null ||
                kotlin.math.abs(nextSystemAlarmClockMs - earliestHardTrigger) > CLOCK_DRIFT_TOLERANCE_MS
        } else {
            false
        }

        val needsReschedule = overdueMissed.isNotEmpty() || missingPlanKeys.isNotEmpty() || hardClockDesynced
        return WatchdogDecision(
            overdueMissedRecords = overdueMissed,
            missingPlanKeys = missingPlanKeys,
            hardClockDesynced = hardClockDesynced,
            needsReschedule = needsReschedule
        )
    }
}
