package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.data.toEntity
import com.selfcarehero.nativeapp.data.toRecord
import com.selfcarehero.nativeapp.domain.AlarmInstanceRecord
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import com.selfcarehero.nativeapp.domain.AlarmInstanceStateMachine
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmStateMachineTest {

    @Test
    fun fullLifecycleTransitionsAndMapperRoundTripWork() {
        val t0 = 1_700_000_000_000L
        val planned = t0 + 600_000L
        val scheduled = ScheduledAlarmInstance(
            uniqueKey = "mda:morning",
            sourceId = "morning",
            sourceType = "multi_day_alarm",
            requestCode = 123,
            title = "Morning Breathwork",
            message = "Stand up",
            triggerAtEpochMs = planned,
            deliveryMode = "hard",
            snoozeDurationMinutes = 5,
            category = "routine",
            soundPreset = "chime",
            customAudioUrl = null,
            vibrationPattern = "continuous"
        )

        val instScheduled = AlarmInstanceStateMachine.scheduleOrPreserveSnooze(null, scheduled, t0)
        assertEquals(AlarmInstanceState.SCHEDULED, instScheduled.state)
        assertEquals(planned, instScheduled.plannedTimeMs)

        // Entity round-trip fidelity
        val roundTripped = instScheduled.toEntity().toRecord()
        assertEquals(instScheduled, roundTripped)

        // Fires -> RINGING
        assertTrue(AlarmInstanceStateMachine.isValidTransition(instScheduled.state, AlarmInstanceState.RINGING))
        val ringing = AlarmInstanceStateMachine.transitionToRinging(
            existing = instScheduled,
            instanceKey = instScheduled.instanceKey,
            sourceId = instScheduled.sourceId,
            sourceType = instScheduled.sourceType,
            title = instScheduled.title,
            deliveryMode = instScheduled.deliveryMode,
            plannedTimeMs = planned,
            nowMs = planned
        )
        assertEquals(AlarmInstanceState.RINGING, ringing.state)

        // Snoozed -> SNOOZED (+5m)
        assertTrue(AlarmInstanceStateMachine.isValidTransition(ringing.state, AlarmInstanceState.SNOOZED))
        val snoozed = AlarmInstanceStateMachine.transitionToSnoozed(
            existing = ringing,
            instanceKey = "snooze:morning",
            sourceId = "morning",
            sourceType = "multi_day_alarm",
            title = "Morning Breathwork (Snoozed 5m)",
            deliveryMode = "hard",
            snoozeMinutes = 5,
            nowMs = planned + 10_000L
        )
        assertEquals(AlarmInstanceState.SNOOZED, snoozed.state)
        assertEquals(planned + 10_000L + 5 * 60_000L, snoozed.snoozeUntilMs)

        // Dismissed & Missed transitions
        val dismissed = AlarmInstanceStateMachine.transitionToDismissed(ringing, planned + 20_000L)
        assertEquals(AlarmInstanceState.DISMISSED, dismissed.state)
        assertNull(dismissed.snoozeUntilMs)

        val missed = AlarmInstanceStateMachine.transitionToMissed(ringing, planned + 600_000L)
        assertEquals(AlarmInstanceState.MISSED, missed.state)
    }

    @Test
    fun rebootWhileSnoozedPreservesFutureSnoozeAndMarksOrphansMissed() {
        val bootNow = 1_700_001_000_000L
        val futureSnooze = AlarmInstanceRecord(
            instanceKey = "snooze:wake",
            sourceId = "wake",
            sourceType = "multi_day_alarm",
            title = "Wake Up (Snoozed 10m)",
            deliveryMode = "hard",
            state = AlarmInstanceState.SNOOZED,
            plannedTimeMs = bootNow - 120_000L,
            triggerTimeMs = bootNow + 480_000L,
            snoozeUntilMs = bootNow + 480_000L,
            createdAtMs = bootNow - 300_000L,
            updatedAtMs = bootNow - 120_000L
        )
        val orphanedRinging = futureSnooze.copy(
            instanceKey = "mda:crashed",
            sourceId = "crashed",
            state = AlarmInstanceState.RINGING,
            snoozeUntilMs = null
        )
        val missedPastScheduled = futureSnooze.copy(
            instanceKey = "rm:overdue",
            sourceId = "overdue",
            state = AlarmInstanceState.SCHEDULED,
            triggerTimeMs = bootNow - 600_000L,
            snoozeUntilMs = null
        )

        val recovered = AlarmInstanceStateMachine.recoverAfterReboot(
            instances = listOf(futureSnooze, orphanedRinging, missedPastScheduled),
            nowMs = bootNow
        )

        assertEquals(AlarmInstanceState.SNOOZED, recovered.first { it.instanceKey == "snooze:wake" }.state)
        assertEquals(AlarmInstanceState.MISSED, recovered.first { it.instanceKey == "mda:crashed" }.state)
        assertEquals(AlarmInstanceState.MISSED, recovered.first { it.instanceKey == "rm:overdue" }.state)

        // Rescheduling the snooze key preserves its snooze trigger rather than resetting to SCHEDULED
        val preserved = AlarmInstanceStateMachine.scheduleOrPreserveSnooze(
            existing = futureSnooze,
            scheduled = ScheduledAlarmInstance(
                uniqueKey = "snooze:wake",
                sourceId = "wake",
                sourceType = "multi_day_alarm",
                requestCode = 999,
                title = "Wake Up (Snoozed 10m)",
                message = "Still due",
                triggerAtEpochMs = bootNow + 900_000L,
                deliveryMode = "hard",
                snoozeDurationMinutes = 10,
                category = "snoozed",
                soundPreset = "chime",
                customAudioUrl = null,
                vibrationPattern = "continuous"
            ),
            nowMs = bootNow
        )
        assertEquals(AlarmInstanceState.SNOOZED, preserved.state)
        assertEquals(bootNow + 480_000L, preserved.triggerTimeMs)
    }

    @Test
    fun sameMinuteCollisionRespectsDeliveryPriorityAndSupersedesCleanly() {
        val minuteBase = 1_700_040_000_000L // aligned base

        val normalFresh = AlarmInstanceRecord(
            instanceKey = "rm:water",
            sourceId = "water",
            sourceType = "alert_item",
            title = "Drink Water",
            deliveryMode = "normal",
            state = AlarmInstanceState.SCHEDULED,
            plannedTimeMs = minuteBase,
            triggerTimeMs = minuteBase,
            createdAtMs = minuteBase - 60_000L,
            updatedAtMs = minuteBase - 60_000L
        )
        val hardAlarm = normalFresh.copy(
            instanceKey = "mda:meds",
            sourceId = "meds",
            sourceType = "multi_day_alarm",
            title = "Take Meds",
            deliveryMode = "hard",
            createdAtMs = minuteBase - 30_000L
        )
        val hardSnoozed = hardAlarm.copy(
            instanceKey = "snooze:workout",
            sourceId = "workout",
            title = "Workout (Snoozed 5m)",
            state = AlarmInstanceState.SNOOZED,
            snoozeUntilMs = minuteBase,
            createdAtMs = minuteBase - 10_000L
        )

        // 1. Two candidates firing at the exact same minute: hard snoozed > hard fresh > normal
        val res1 = AlarmInstanceStateMachine.resolveSameMinuteCollision(
            candidates = listOf(normalFresh, hardAlarm, hardSnoozed),
            activeRinging = emptyList(),
            nowMs = minuteBase + 2_000L
        )
        assertNotNull(res1)
        assertEquals("snooze:workout", res1!!.winner.instanceKey)
        assertEquals(AlarmInstanceState.RINGING, res1.winner.state)
        assertEquals(2, res1.superseded.size)
        assertTrue(res1.superseded.all { it.state == AlarmInstanceState.MISSED })

        // 2. Incoming normal reminder at same minute while hard alarm is already RINGING: hard stays winner!
        val activeHard = hardAlarm.copy(state = AlarmInstanceState.RINGING)
        val res2 = AlarmInstanceStateMachine.resolveSameMinuteCollision(
            candidates = listOf(normalFresh),
            activeRinging = listOf(activeHard),
            nowMs = minuteBase + 5_000L
        )
        assertNotNull(res2)
        assertEquals("mda:meds", res2!!.winner.instanceKey)
        assertEquals(listOf("rm:water"), res2.superseded.map { it.instanceKey })

        // 3. New alarm fires 5 minutes AFTER an older lingering alarm: newer alarm wins, stale alarm marked MISSED
        val laterAlarm = normalFresh.copy(
            instanceKey = "rm:later",
            triggerTimeMs = minuteBase + 5 * 60_000L
        )
        val res3 = AlarmInstanceStateMachine.resolveSameMinuteCollision(
            candidates = listOf(laterAlarm),
            activeRinging = listOf(activeHard),
            nowMs = minuteBase + 5 * 60_000L
        )
        assertEquals("rm:later", res3!!.winner.instanceKey)
        assertEquals("mda:meds", res3.superseded.single().instanceKey)
    }
}
