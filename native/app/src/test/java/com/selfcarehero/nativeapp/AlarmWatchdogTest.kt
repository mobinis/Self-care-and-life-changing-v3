package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AlarmInstanceRecord
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import com.selfcarehero.nativeapp.domain.AlarmWatchdogEvaluator
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import com.selfcarehero.nativeapp.domain.WatchdogAuditInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmWatchdogTest {

    @Test
    fun detectsOverdueScheduledAndExpiredRingingAndMissingAlarmClock() {
        val now = 1_700_000_000_000L
        val overdueScheduled = AlarmInstanceRecord(
            instanceKey = "rm:water",
            sourceId = "water",
            sourceType = "alert_item",
            title = "Drink Water",
            deliveryMode = "normal",
            state = AlarmInstanceState.SCHEDULED,
            plannedTimeMs = now - 300_000L,
            triggerTimeMs = now - 300_000L, // 5 mins overdue (> 2m grace)
            createdAtMs = now - 900_000L,
            updatedAtMs = now - 900_000L
        )
        val orphanedRinging = overdueScheduled.copy(
            instanceKey = "mda:stuck",
            sourceId = "stuck",
            deliveryMode = "hard",
            state = AlarmInstanceState.RINGING,
            updatedAtMs = now - 900_000L // stuck 15 mins (> 10m + 2m)
        )
        val upcomingHard = ScheduledAlarmInstance(
            uniqueKey = "mda:wake",
            sourceId = "wake",
            sourceType = "multi_day_alarm",
            requestCode = 42,
            title = "Morning Wake",
            message = "Stand up",
            triggerAtEpochMs = now + 3_600_000L,
            deliveryMode = "hard",
            snoozeDurationMinutes = 5,
            category = "routine",
            soundPreset = "chime",
            customAudioUrl = null,
            vibrationPattern = "continuous"
        )

        val result = AlarmWatchdogEvaluator.evaluate(
            WatchdogAuditInput(
                instances = listOf(overdueScheduled, orphanedRinging),
                plannedSchedules = listOf(upcomingHard),
                nextAlarmClockTriggerMs = null, // dropped by OEM / clock drift
                nowMs = now
            )
        )

        assertEquals(listOf("rm:water"), result.newlyMissed.map { it.instanceKey })
        assertTrue(result.newlyMissed.all { it.state == AlarmInstanceState.MISSED })
        assertEquals(listOf("mda:stuck"), result.staleRingingTimeout.map { it.instanceKey })
        assertTrue(result.needsReschedule)
    }

    @Test
    fun healthyUpcomingScheduleProducesNoRescheduleOrMissedAlerts() {
        val now = 1_700_000_000_000L
        val futureMs = now + 1_800_000L
        val upcomingHard = ScheduledAlarmInstance(
            uniqueKey = "mda:wake",
            sourceId = "wake",
            sourceType = "multi_day_alarm",
            requestCode = 42,
            title = "Morning Wake",
            message = "Stand up",
            triggerAtEpochMs = futureMs,
            deliveryMode = "hard",
            snoozeDurationMinutes = 5,
            category = "routine",
            soundPreset = "chime",
            customAudioUrl = null,
            vibrationPattern = "continuous"
        )
        val armedInstance = AlarmInstanceRecord(
            instanceKey = "mda:wake",
            sourceId = "wake",
            sourceType = "multi_day_alarm",
            title = "Morning Wake",
            deliveryMode = "hard",
            state = AlarmInstanceState.SCHEDULED,
            plannedTimeMs = futureMs,
            triggerTimeMs = futureMs,
            createdAtMs = now - 60_000L,
            updatedAtMs = now - 60_000L
        )

        val result = AlarmWatchdogEvaluator.evaluate(
            WatchdogAuditInput(
                instances = listOf(armedInstance),
                plannedSchedules = listOf(upcomingHard),
                nextAlarmClockTriggerMs = futureMs,
                nowMs = now
            )
        )

        assertTrue(result.newlyMissed.isEmpty())
        assertTrue(result.staleRingingTimeout.isEmpty())
        assertFalse(result.needsReschedule)
    }
}
