package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AlarmInstanceRecord
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.AlarmRingingPolicy
import com.selfcarehero.nativeapp.domain.AlarmWatchdogEngine
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmWatchdogEngineTest {

    private fun instance(
        key: String,
        triggerMs: Long,
        mode: String = "hard"
    ): ScheduledAlarmInstance {
        return ScheduledAlarmInstance(
            uniqueKey = key,
            sourceId = key.substringAfter(":"),
            sourceType = "multi_day_alarm",
            requestCode = AlarmNextTriggerCalculator.stableRequestCode(key),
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
    }

    private fun persisted(
        key: String,
        triggerMs: Long,
        state: AlarmInstanceState = AlarmInstanceState.SCHEDULED,
        updatedAtMs: Long = triggerMs
    ): AlarmInstanceRecord {
        return AlarmInstanceRecord(
            instanceId = key,
            sourceId = key.substringAfter(":"),
            uniqueKey = key,
            sourceType = "multi_day_alarm",
            title = "Alarm $key",
            message = "Check in",
            state = state,
            deliveryMode = "hard",
            plannedTriggerMs = triggerMs,
            snoozeUntilMs = if (state == AlarmInstanceState.SNOOZED) triggerMs else null,
            snoozeMinutes = 5,
            createdAtMs = triggerMs - 60_000L,
            updatedAtMs = updatedAtMs
        )
    }

    @Test
    fun missingNextAlarmClockTriggersRescheduleAndZeroFalseMisses() {
        val nowMs = 1_800_000_000_000L
        val futureTrigger = nowMs + 600_000L
        val plan = listOf(instance("mda:morning", futureTrigger, mode = "hard"))
        val rows = listOf(persisted("mda:morning", futureTrigger))

        val report = AlarmWatchdogEngine.audit(
            persisted = rows,
            expectedPlan = plan,
            nextSystemAlarmClockMs = null, // OS dropped or user force-stopped earlier
            nowMs = nowMs
        )

        assertTrue(report.systemAlarmClockMissing)
        assertTrue(report.needsReschedule)
        assertTrue(report.missedToNotify.isEmpty())
        assertEquals(futureTrigger, report.nextExpectedHardTriggerMs)
    }

    @Test
    fun detectsOverdueUnfiredAlarmAndStaleRingingAsMissed() {
        val nowMs = 1_800_000_000_000L
        val unfiredDue = persisted("mda:missed1", nowMs - 3 * 60_000L, AlarmInstanceState.SCHEDULED)
        val withinTolerance = persisted("mda:justdue", nowMs - 30_000L, AlarmInstanceState.SCHEDULED)
        val strandedRinging = persisted(
            key = "mda:stuck",
            triggerMs = nowMs - (AlarmRingingPolicy.DEFAULT_RING_TIMEOUT_MS + 120_000L),
            state = AlarmInstanceState.RINGING,
            updatedAtMs = nowMs - (AlarmRingingPolicy.DEFAULT_RING_TIMEOUT_MS + 90_000L)
        )

        val report = AlarmWatchdogEngine.audit(
            persisted = listOf(unfiredDue, withinTolerance, strandedRinging),
            expectedPlan = emptyList(),
            nextSystemAlarmClockMs = null,
            nowMs = nowMs
        )

        assertEquals(listOf("mda:missed1"), report.overdueUnfired.map { it.uniqueKey })
        assertEquals(listOf("mda:stuck"), report.staleRinging.map { it.uniqueKey })
        assertEquals(setOf("mda:missed1", "mda:stuck"), report.missedToNotify.map { it.uniqueKey }.toSet())
        assertTrue(report.missedToNotify.all { it.state == AlarmInstanceState.MISSED })
        assertTrue(report.needsReschedule)
    }

    @Test
    fun healthySynchronizedScheduleNeedsNoRescheduleOrNotification() {
        val nowMs = 1_800_000_000_000L
        val futureTrigger = nowMs + 600_000L
        val plan = listOf(instance("mda:morning", futureTrigger, mode = "hard"))
        val rows = listOf(persisted("mda:morning", futureTrigger))

        val report = AlarmWatchdogEngine.audit(
            persisted = rows,
            expectedPlan = plan,
            nextSystemAlarmClockMs = futureTrigger,
            nowMs = nowMs
        )

        assertFalse(report.systemAlarmClockMissing)
        assertEquals(0, report.missingScheduledCount)
        assertFalse(report.needsReschedule)
        assertTrue(report.missedToNotify.isEmpty())
    }
}
