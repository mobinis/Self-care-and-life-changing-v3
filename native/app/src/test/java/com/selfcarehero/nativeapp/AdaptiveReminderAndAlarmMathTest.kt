package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AdaptiveReminderEngine
import com.selfcarehero.nativeapp.domain.AdaptiveReminderSettings
import com.selfcarehero.nativeapp.domain.AdvanceReminderOffset
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CircadianConfig
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.QuietHourSchedule
import com.selfcarehero.nativeapp.domain.RelationshipContact
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class AdaptiveReminderAndAlarmMathTest {
    private val utcZone = ZoneId.of("UTC")

    private fun epoch(isoDateTime: String): Long {
        return LocalDateTime.parse(isoDateTime).atZone(utcZone).toInstant().toEpochMilli()
    }

    @Test
    fun quietHoursDetectOvernightAndMultiScheduleBypasses() {
        val settings = AdaptiveReminderSettings(quietHoursStart = "22:30", quietHoursEnd = "07:00")
        assertTrue(AdaptiveReminderEngine.isWithinQuietHours(settings, epoch("2026-05-15T23:15:00"), utcZone))
        assertTrue(AdaptiveReminderEngine.isWithinQuietHours(settings, epoch("2026-05-16T06:30:00"), utcZone))
        assertFalse(AdaptiveReminderEngine.isWithinQuietHours(settings, epoch("2026-05-15T14:00:00"), utcZone))

        val schedules = listOf(
            QuietHourSchedule(
                id = "q_night",
                name = "Night",
                daysOfWeek = listOf(0, 1, 2, 3, 4, 5, 6),
                startTime = "23:00",
                endTime = "07:00",
                enabled = true,
                allowedAlertLevels = listOf("high_priority"),
                allowedCategories = listOf("emergency")
            )
        )
        assertTrue(AdaptiveReminderEngine.isWithinMultiScheduleQuietHours(schedules, epoch("2026-05-15T23:45:00"), "normal", "routine", utcZone).isQuiet)
        assertFalse(AdaptiveReminderEngine.isWithinMultiScheduleQuietHours(schedules, epoch("2026-05-15T23:45:00"), "high_priority", "routine", utcZone).isQuiet)
        assertFalse(AdaptiveReminderEngine.isWithinMultiScheduleQuietHours(schedules, epoch("2026-05-15T23:45:00"), "normal", "emergency", utcZone).isQuiet)
    }

    @Test
    fun generateAdaptiveRemindersEmitsCircadianAndRelationshipAlerts() {
        val state = AppState(
            v = 24,
            circadianConfig = CircadianConfig(bedTimeStr = "23:00", screenCurfewHoursBeforeSleep = 2, enabled = true),
            relationshipContacts = listOf(
                RelationshipContact(id = "c1", name = "Mom", lastCheckInDate = "2026-05-01", targetCadenceDays = 7)
            ),
            adaptiveReminderSettings = AdaptiveReminderEngine.DEFAULT_SETTINGS
        )
        val items = AdaptiveReminderEngine.generateAdaptiveReminders(state, epoch("2026-05-15T21:45:00"), utcZone)
        assertTrue(items.any { it.category == "screen_curfew" })
        assertTrue(items.any { it.category == "relationship" && it.title.contains("Mom") })
    }

    @Test
    fun nextTriggerCalculatorHandlesDailyMultipleTimesAndCutoffRollover() {
        val alarm = MultiDayAlarm(
            id = "a_multi",
            label = "Hydrate",
            times = listOf("08:00", "14:00", "20:00"),
            intervalDays = 1,
            startDate = "2026-05-15",
            enabled = true
        )
        // At 10:00 -> picks 14:00 same day
        assertEquals(
            epoch("2026-05-15T14:00:00"),
            AlarmNextTriggerCalculator.computeNextTriggerMs(alarm, epoch("2026-05-15T10:00:00"), utcZone)
        )
        // At 21:00 -> rolls to next day 08:00
        assertEquals(
            epoch("2026-05-16T08:00:00"),
            AlarmNextTriggerCalculator.computeNextTriggerMs(alarm, epoch("2026-05-15T21:00:00"), utcZone)
        )
    }

    @Test
    fun nextTriggerCalculatorHandlesIntervalDaysWeekdaysAndPerDayVariations() {
        // Every 3 days anchored to 2026-05-10 -> valid on May 10, 13, 16, 19...
        val intervalAlarm = MultiDayAlarm(
            id = "a_int3",
            label = "Every 3 Days",
            times = listOf("09:00"),
            intervalDays = 3,
            startDate = "2026-05-10",
            enabled = true
        )
        // Now = May 14 10:00 -> next valid day is May 16 09:00
        assertEquals(
            epoch("2026-05-16T09:00:00"),
            AlarmNextTriggerCalculator.computeNextTriggerMs(intervalAlarm, epoch("2026-05-14T10:00:00"), utcZone)
        )

        // Weekends only with Sunday override: 2026-05-15 is Friday -> skips to Saturday 09:30 or Sunday 10:30
        val perDayAlarm = MultiDayAlarm(
            id = "a_weekend",
            label = "Weekend Shift",
            times = listOf("07:00"),
            perDayTimes = mapOf(6 to listOf("09:30"), 0 to listOf("10:30")),
            daysOfWeek = listOf(0, 6), // Sun & Sat
            intervalDays = 1,
            startDate = "2026-05-15",
            enabled = true
        )
        // Friday 2026-05-15 12:00 -> Saturday 2026-05-16 09:30
        assertEquals(
            epoch("2026-05-16T09:30:00"),
            AlarmNextTriggerCalculator.computeNextTriggerMs(perDayAlarm, epoch("2026-05-15T12:00:00"), utcZone)
        )
        // Saturday 2026-05-16 10:00 -> Sunday 2026-05-17 10:30
        assertEquals(
            epoch("2026-05-17T10:30:00"),
            AlarmNextTriggerCalculator.computeNextTriggerMs(perDayAlarm, epoch("2026-05-16T10:00:00"), utcZone)
        )
    }

    @Test
    fun nextTriggerCalculatorHandlesOneShotTargetDateAndReschedulePlan() {
        val futureOneShot = MultiDayAlarm(
            id = "a_once",
            label = "Flight",
            times = listOf("06:30"),
            targetDate = "2026-05-20",
            enabled = true
        )
        assertEquals(
            epoch("2026-05-20T06:30:00"),
            AlarmNextTriggerCalculator.computeNextTriggerMs(futureOneShot, epoch("2026-05-15T08:00:00"), utcZone)
        )
        // Past one-shot returns null
        assertNull(
            AlarmNextTriggerCalculator.computeNextTriggerMs(futureOneShot, epoch("2026-05-21T08:00:00"), utcZone)
        )

        val plan = AlarmNextTriggerCalculator.buildReschedulePlan(
            multiDayAlarms = listOf(futureOneShot.copy(deliveryMode = "hard")),
            alerts = listOf(AlertItem(id = "rm1", n = "Water", active = true, tm = "14:00")),
            timeBlocks = listOf(
                TimeBlockTask(id = "tb1", title = "Focus", date = "2026-05-15", scheduledTime = "16:00", hardAlarmEnabled = true, inTimeline = true)
            ),
            horizonPlans = listOf(
                FutureHorizonPlan(
                    id = "hz1",
                    title = "Visa Interview",
                    startDate = "2026-05-25",
                    startTime = "09:00",
                    advanceReminders = listOf(AdvanceReminderOffset(id = "off1", offsetUnit = "days", offsetValue = 3, enabled = true, intensity = "hard"))
                )
            ),
            nowEpochMs = epoch("2026-05-15T10:00:00"),
            zoneId = utcZone
        )
        assertEquals(4, plan.size)
        assertEquals("rm:rm1", plan.first().uniqueKey) // 2026-05-15T14:00 comes first
        assertTrue(plan.any { it.sourceType == "horizon_offset" && it.triggerAtEpochMs == epoch("2026-05-22T09:00:00") })
        assertTrue(plan.all { it.requestCode >= 0 })
    }
}
