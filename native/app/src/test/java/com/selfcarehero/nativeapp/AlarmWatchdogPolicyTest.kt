package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AlarmInstanceRecord
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import com.selfcarehero.nativeapp.domain.AlarmWatchdogPolicy
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmWatchdogPolicyTest {

    private fun planInstance(key: String, triggerMs: Long, mode: String = "hard") = ScheduledAlarmInstance(
        uniqueKey = key,
        sourceId = key,
        sourceType = "multi_day_alarm",
        requestCode = key.hashCode(),
        title = "Alarm $key",
        message = "Check in",
        triggerAtEpochMs = triggerMs,
        deliveryMode = mode,
        snoozeDurationMinutes = 5,
        category = "routine",
        soundPreset = "chime",
        customAudioUrl = null,
        vibrationPattern = "continuous"
    )

    private fun record(
        key: String,
        triggerMs: Long,
        state: AlarmInstanceState = AlarmInstanceState.SCHEDULED,
        mode: String = "hard"
    ) = AlarmInstanceRecord(
        instanceId = key,
        sourceId = key,
        uniqueKey = key,
        sourceType = "multi_day_alarm",
        title = "Alarm $key",
        message = "Check in",
        state = state,
        deliveryMode = mode,
        plannedTriggerMs = triggerMs,
        snoozeUntilMs = if (state == AlarmInstanceState.SNOOZED) triggerMs else null,
        snoozeMinutes = 5,
        soundPreset = "chime",
        customAudioUrl = null,
        vibrationPattern = "continuous",
        createdAtMs = triggerMs - 60_000L,
        updatedAtMs = triggerMs - 60_000L
    )

    @Test
    fun detectsOverdueUnfiredAlarmAndFlagsMissedAndReschedule() {
        val now = 1_700_000_000_000L
        val overdue = record("mda:morning:0", triggerMs = now - 5 * 60_000L)
        val future = planInstance("mda:evening:0", triggerMs = now + 3_600_000L, mode = "hard")

        val decision = AlarmWatchdogPolicy.evaluateWatchdog(
            persistedRecords = listOf(overdue),
            expectedPlan = listOf(future),
            nextSystemAlarmClockMs = null,
            nowMs = now
        )

        assertEquals(listOf("mda:morning:0"), decision.overdueMissedRecords.map { it.uniqueKey })
        assertEquals(listOf("mda:evening:0"), decision.missingPlanKeys)
        assertTrue(decision.hardClockDesynced)
        assertTrue(decision.needsReschedule)
    }

    @Test
    fun detectsMissingSystemAlarmClockDesyncAndHealthySyncedState() {
        val now = 1_700_000_000_000L
        val futureMs = now + 1_800_000L
        val futurePlan = listOf(planInstance("mda:wake:0", triggerMs = futureMs, mode = "hard"))
        val persisted = listOf(record("mda:wake:0", triggerMs = futureMs))

        // OS dropped AlarmClock (e.g. battery wipe or revoke)
        val desynced = AlarmWatchdogPolicy.evaluateWatchdog(
            persistedRecords = persisted,
            expectedPlan = futurePlan,
            nextSystemAlarmClockMs = null,
            nowMs = now
        )
        assertTrue(desynced.hardClockDesynced)
        assertTrue(desynced.needsReschedule)

        // Healthy matching AlarmClock within tolerance
        val healthy = AlarmWatchdogPolicy.evaluateWatchdog(
            persistedRecords = persisted,
            expectedPlan = futurePlan,
            nextSystemAlarmClockMs = futureMs,
            nowMs = now
        )
        assertFalse(healthy.hardClockDesynced)
        assertTrue(healthy.overdueMissedRecords.isEmpty())
        assertTrue(healthy.staleRingingRecords.isEmpty())
        assertTrue(healthy.missingPlanKeys.isEmpty())
        assertFalse(healthy.needsReschedule)
    }

    @Test
    fun detectsStaleRingingPastTimeoutWhileIgnoringFreshDueAlarm() {
        val now = 1_700_000_000_000L
        val justDue = record("mda:justdue", triggerMs = now - 30_000L, state = AlarmInstanceState.SCHEDULED)
        val strandedRinging = record(
            key = "mda:stuck",
            triggerMs = now - AlarmWatchdogPolicy.STALE_RINGING_GRACE_MS - 60_000L,
            state = AlarmInstanceState.RINGING
        ).copy(updatedAtMs = now - AlarmWatchdogPolicy.STALE_RINGING_GRACE_MS - 1_000L)

        val decision = AlarmWatchdogPolicy.evaluateWatchdog(
            persistedRecords = listOf(justDue, strandedRinging),
            expectedPlan = emptyList(),
            nextSystemAlarmClockMs = null,
            nowMs = now
        )

        assertTrue(decision.overdueMissedRecords.isEmpty())
        assertEquals(listOf("mda:stuck"), decision.staleRingingRecords.map { it.uniqueKey })
        assertTrue(decision.needsReschedule)
    }
}
