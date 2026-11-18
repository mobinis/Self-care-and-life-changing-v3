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
import com.selfcarehero.nativeapp.domain.PendingSnoozeRecord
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

    @Test
    fun minLeadGuardPreventsImmediateRefireLoopWhenWakingEarlyOrOnExactMinute() {
        val dailyAlarm = MultiDayAlarm(
            id = "a_refire",
            label = "Morning Pillar",
            times = listOf("08:00"),
            intervalDays = 1,
            startDate = "2026-05-15",
            enabled = true
        )
        // Wakes up 2 seconds BEFORE 08:00:00 (07:59:58) -> with minLeadMs = 65_000L must skip to May 16 08:00!
        val wokenEarly = epoch("2026-05-15T07:59:58")
        assertEquals(
            epoch("2026-05-16T08:00:00"),
            AlarmNextTriggerCalculator.computeNextTriggerMs(dailyAlarm, wokenEarly, utcZone, minLeadMs = 65_000L)
        )
        // Wakes up exactly at 08:00:00 -> still advances to May 16 08:00
        assertEquals(
            epoch("2026-05-16T08:00:00"),
            AlarmNextTriggerCalculator.computeNextTriggerMs(dailyAlarm, epoch("2026-05-15T08:00:00"), utcZone, minLeadMs = 65_000L)
        )
        // Legacy AlertItem respects minLeadMs as well
        val alert = AlertItem(id = "med1", n = "Vitamin D", active = true, tm = "08:00")
        assertEquals(
            epoch("2026-05-16T08:00:00"),
            AlarmNextTriggerCalculator.computeNextTriggerMs(alert, wokenEarly, utcZone, minLeadMs = 65_000L)
        )
    }

    @Test
    fun dstSpringForwardAndFallBackProduceExactLocalClockTriggers() {
        val nyZone = ZoneId.of("America/New_York")
        // Spring-forward: Sunday 2026-03-08 clocks jump 02:00 -> 03:00 EDT
        val morningAlarm = MultiDayAlarm(
            id = "a_dst",
            label = "DST Alarm",
            times = listOf("02:30", "07:00"),
            intervalDays = 1,
            startDate = "2026-03-07",
            enabled = true
        )
        val beforeSpringMidnight = LocalDateTime.parse("2026-03-08T00:30:00").atZone(nyZone).toInstant().toEpochMilli()
        val springTrigger = AlarmNextTriggerCalculator.computeNextTriggerMs(morningAlarm, beforeSpringMidnight, nyZone)!!
        val springZdt = Instant.ofEpochMilli(springTrigger).atZone(nyZone)
        assertEquals(2026, springZdt.year)
        assertEquals(3, springZdt.monthValue)
        assertEquals(8, springZdt.dayOfMonth)
        // In New York on 2026-03-08, 02:30 local gap resolves to 03:30 EDT cleanly (before 07:00)
        assertEquals(3, springZdt.hour)
        assertEquals(30, springZdt.minute)

        // Fall-back: Sunday 2026-11-01 01:00-02:00 repeats; after 07:00 trigger rolls cleanly to Nov 2
        val nov1After = LocalDateTime.parse("2026-11-01T08:00:00").atZone(nyZone).toInstant().toEpochMilli()
        val nov2Trigger = AlarmNextTriggerCalculator.computeNextTriggerMs(
            morningAlarm.copy(times = listOf("07:00")),
            nov1After,
            nyZone
        )!!
        val nov2Zdt = Instant.ofEpochMilli(nov2Trigger).atZone(nyZone)
        assertEquals(11, nov2Zdt.monthValue)
        assertEquals(2, nov2Zdt.dayOfMonth)
        assertEquals(7, nov2Zdt.hour)
    }

    @Test
    fun timezoneShiftReschedulesAtNewLocalTimeForSameInstant() {
        val alarm = MultiDayAlarm(
            id = "a_tz",
            label = "Evening Wind-Down",
            times = listOf("21:00"),
            intervalDays = 1,
            startDate = "2026-05-01",
            enabled = true
        )
        val instant = Instant.parse("2026-05-15T12:00:00Z").toEpochMilli()
        val laTrigger = AlarmNextTriggerCalculator.computeNextTriggerMs(alarm, instant, ZoneId.of("America/Los_Angeles"))!!
        val tokyoTrigger = AlarmNextTriggerCalculator.computeNextTriggerMs(alarm, instant, ZoneId.of("Asia/Tokyo"))!!

        val laZdt = Instant.ofEpochMilli(laTrigger).atZone(ZoneId.of("America/Los_Angeles"))
        val tokyoZdt = Instant.ofEpochMilli(tokyoTrigger).atZone(ZoneId.of("Asia/Tokyo"))
        assertEquals(21, laZdt.hour)
        assertEquals(21, tokyoZdt.hour)
        // Tokyo 21:00 JST on May 15 already passed at 12:00Z! Wait: 12:00Z = 21:00 JST exactly, so strict > skips to May 16 21:00 JST
        assertEquals(16, tokyoZdt.dayOfMonth)
        assertEquals(15, laZdt.dayOfMonth)
    }

    @Test
    fun sparseIntervalPlusWeekdayIntersectionFindsYearBoundaryMatch() {
        // 2026-05-17 is Sunday; interval=14 + Sundays only -> lands on Sundays every 2 weeks, including across Dec->Jan
        val biweeklySunday = MultiDayAlarm(
            id = "a_biweekly",
            label = "Biweekly Review",
            times = listOf("18:00"),
            intervalDays = 14,
            daysOfWeek = listOf(0),
            startDate = "2026-05-17",
            enabled = true
        )
        val trigger = AlarmNextTriggerCalculator.computeNextTriggerMs(
            biweeklySunday,
            epoch("2026-12-21T10:00:00"),
            utcZone
        )
        // 2026-05-17 + 210 days (15 * 14) = 2026-12-13; +14d = 2026-12-27 (Sunday)
        assertEquals(epoch("2026-12-27T18:00:00"), trigger)
    }

    @Test
    fun allowHardAlarmsDowngradeAndSnoozeMathClampSafely() {
        val plan = AlarmNextTriggerCalculator.buildReschedulePlan(
            multiDayAlarms = listOf(
                MultiDayAlarm(
                    id = "m_hard",
                    label = "Wake",
                    times = listOf("07:00"),
                    deliveryMode = "hard",
                    customAudioUrl = "/data/user/0/custom.mp3",
                    vibrationPattern = "sos",
                    startDate = "2026-05-15",
                    enabled = true
                )
            ),
            timeBlocks = listOf(
                TimeBlockTask(id = "tb_h", title = "Deep Work", date = "2026-05-16", scheduledTime = "10:00", hardAlarmEnabled = true, inTimeline = true)
            ),
            horizonPlans = listOf(
                FutureHorizonPlan(
                    id = "hz_h",
                    title = "Flight",
                    startDate = "2026-05-20",
                    startTime = "08:00",
                    advanceReminders = listOf(AdvanceReminderOffset(id = "o1", offsetUnit = "hours", offsetValue = 2, enabled = true, intensity = "intrusive"))
                )
            ),
            nowEpochMs = epoch("2026-05-15T12:00:00"),
            zoneId = utcZone,
            allowHardAlarms = false
        )
        assertEquals(3, plan.size)
        assertTrue(plan.all { it.deliveryMode == "normal" })
        val mda = plan.first { it.uniqueKey == "mda:m_hard" }
        assertEquals("/data/user/0/custom.mp3", mda.customAudioUrl)
        assertEquals("sos", mda.vibrationPattern)

        // Snooze clamping: <=0 -> 1 min, normal -> exact mins, huge -> capped at 24h (1440m)
        val base = 1_700_000_000_000L
        assertEquals(base + 60_000L, AlarmNextTriggerCalculator.computeSnoozeTriggerMs(base, 0))
        assertEquals(base + 10 * 60_000L, AlarmNextTriggerCalculator.computeSnoozeTriggerMs(base, 10))
        assertEquals(base + 1440 * 60_000L, AlarmNextTriggerCalculator.computeSnoozeTriggerMs(base, 9999))
    }

    @Test
    fun pendingSnoozePruningDeduplicatesDropsExpiredAndRestoresInstances() {
        val now = 1_700_000_000_000L
        val records = listOf(
            PendingSnoozeRecord(
                uniqueKey = "snooze:expired",
                sourceId = "expired",
                sourceType = "multi_day_alarm",
                title = "Old (Snoozed 5m)",
                message = "Old",
                triggerAtEpochMs = now - 1_000L,
                deliveryMode = "hard",
                snoozeDurationMinutes = 5
            ),
            PendingSnoozeRecord(
                uniqueKey = "snooze:a1",
                sourceId = "a1",
                sourceType = "multi_day_alarm",
                title = "Stretch (Snoozed 5m)",
                message = "Time to stretch",
                triggerAtEpochMs = now + 120_000L,
                deliveryMode = "hard",
                snoozeDurationMinutes = 5
            ),
            PendingSnoozeRecord(
                uniqueKey = "snooze:a1",
                sourceId = "a1",
                sourceType = "multi_day_alarm",
                title = "Stretch (Snoozed 10m)",
                message = "Time to stretch",
                triggerAtEpochMs = now + 600_000L,
                deliveryMode = "hard",
                snoozeDurationMinutes = 10,
                customAudioUrl = "/data/user/0/bell.mp3",
                vibrationPattern = "sos"
            ),
            PendingSnoozeRecord(
                uniqueKey = "snooze:a2",
                sourceId = "a2",
                sourceType = "alert_item",
                title = "Water (Snoozed 5m)",
                message = "Hydrate",
                triggerAtEpochMs = now + 300_000L,
                deliveryMode = "normal",
                snoozeDurationMinutes = 5
            )
        )

        val pruned = AlarmNextTriggerCalculator.pruneActiveSnoozes(records, nowEpochMs = now)
        assertEquals(2, pruned.size)
        // Sorted chronologically: a2 (+300s) before latest a1 (+600s)
        assertEquals("snooze:a2", pruned[0].uniqueKey)
        assertEquals("snooze:a1", pruned[1].uniqueKey)
        assertEquals(now + 600_000L, pruned[1].triggerAtEpochMs)

        // Downgrades hard snooze to normal if allowHardAlarms=false, preserving audio & vibration
        val restored = AlarmNextTriggerCalculator.toScheduledInstance(pruned[1], allowHardAlarms = false)
        assertEquals("normal", restored.deliveryMode)
        assertEquals("snoozed", restored.category)
        assertEquals("/data/user/0/bell.mp3", restored.customAudioUrl)
        assertEquals("sos", restored.vibrationPattern)
        assertEquals(AlarmNextTriggerCalculator.stableRequestCode("snooze:a1"), restored.requestCode)
    }

    @Test
    fun alarmInstanceRouterDispatchesEachDeliveryModeToExpectedGatewayMethod() {
        val calls = mutableListOf<String>()
        val fakeGateway = object : com.selfcarehero.nativeapp.alarms.AlarmScheduleGateway {
            override fun scheduleAlarmClock(instance: com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance) {
                calls.add("alarmClock:${instance.uniqueKey}")
            }

            override fun scheduleExactAllowWhileIdle(instance: com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance) {
                calls.add("exact:${instance.uniqueKey}")
            }

            override fun scheduleNudge(instance: com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance, delayMs: Long) {
                calls.add("nudge:${instance.uniqueKey}:$delayMs")
            }

            override fun scheduleInexactFallback(instance: com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance) {
                calls.add("inexact:${instance.uniqueKey}")
            }

            override fun cancelScheduled(uniqueKey: String, requestCode: Int) {
                calls.add("cancel:$uniqueKey:$requestCode")
            }
        }
        val fixedNow = 1_700_000_000_000L
        val router = com.selfcarehero.nativeapp.alarms.AlarmInstanceRouter(fakeGateway) { fixedNow }

        fun makeInstance(key: String, mode: String) = com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance(
            uniqueKey = key,
            sourceId = key,
            sourceType = "multi_day_alarm",
            requestCode = AlarmNextTriggerCalculator.stableRequestCode(key),
            title = "Test $mode",
            message = "msg",
            triggerAtEpochMs = fixedNow + 90_000L,
            deliveryMode = mode,
            snoozeDurationMinutes = 5,
            category = "routine",
            soundPreset = "chime",
            customAudioUrl = null,
            vibrationPattern = "pulse"
        )

        assertEquals(
            com.selfcarehero.nativeapp.alarms.ScheduleDispatchMethod.ALARM_CLOCK,
            router.schedule(makeInstance("k_hard", "hard"), canScheduleExactAlarms = true)
        )
        assertEquals(
            com.selfcarehero.nativeapp.alarms.ScheduleDispatchMethod.ALARM_CLOCK,
            router.schedule(makeInstance("k_intrusive", "intrusive"), canScheduleExactAlarms = true)
        )
        assertEquals(
            com.selfcarehero.nativeapp.alarms.ScheduleDispatchMethod.EXACT_ALLOW_WHILE_IDLE,
            router.schedule(makeInstance("k_normal", "normal"), canScheduleExactAlarms = true)
        )
        assertEquals(
            com.selfcarehero.nativeapp.alarms.ScheduleDispatchMethod.NUDGE_WORK,
            router.schedule(makeInstance("k_nudge", "nudge"), canScheduleExactAlarms = true)
        )
        assertEquals(
            com.selfcarehero.nativeapp.alarms.ScheduleDispatchMethod.INEXACT_FALLBACK,
            router.schedule(makeInstance("k_denied", "hard"), canScheduleExactAlarms = false)
        )

        assertEquals(
            listOf(
                "alarmClock:k_hard",
                "alarmClock:k_intrusive",
                "exact:k_normal",
                "nudge:k_nudge:90000",
                "inexact:k_denied"
            ),
            calls
        )
    }

    @Test
    fun nextTriggerCalculatorHandlesLeapDayMonthEndAndDstFallBackOverlap() {
        // 1. Month end: Jan 31 -> Feb 1, and Feb 28 in non-leap year 2026 -> Mar 1
        val daily = MultiDayAlarm(
            id = "a_month_end",
            label = "Night Routine",
            times = listOf("22:00"),
            intervalDays = 1,
            startDate = "2026-01-01",
            enabled = true
        )
        assertEquals(
            epoch("2026-02-01T22:00:00"),
            AlarmNextTriggerCalculator.computeNextTriggerMs(daily, epoch("2026-01-31T22:30:00"), utcZone)
        )
        assertEquals(
            epoch("2026-03-01T22:00:00"),
            AlarmNextTriggerCalculator.computeNextTriggerMs(daily, epoch("2026-02-28T22:30:00"), utcZone)
        )

        // 2. Leap day 2028-02-29 resolves cleanly and rolls to 2028-03-01
        assertEquals(
            epoch("2028-02-29T22:00:00"),
            AlarmNextTriggerCalculator.computeNextTriggerMs(daily, epoch("2028-02-28T22:30:00"), utcZone)
        )
        assertEquals(
            epoch("2028-03-01T22:00:00"),
            AlarmNextTriggerCalculator.computeNextTriggerMs(daily, epoch("2028-02-29T22:30:00"), utcZone)
        )

        // 3. DST Fall-back overlap hour (America/New_York 2026-11-01 01:00..02:00 happens twice: -04:00 then -05:00)
        // Before first 01:30 EDT, trigger selects first occurrence cleanly
        val nyZone = ZoneId.of("America/New_York")
        val earlyNightAlarm = MultiDayAlarm(
            id = "a_overlap",
            label = "Overlap Check",
            times = listOf("01:30"),
            intervalDays = 1,
            startDate = "2026-10-31",
            enabled = true
        )
        val beforeOverlapMs = LocalDateTime.parse("2026-11-01T00:30:00").atZone(nyZone).toInstant().toEpochMilli()
        val firstOverlapTrigger = AlarmNextTriggerCalculator.computeNextTriggerMs(earlyNightAlarm, beforeOverlapMs, nyZone)!!
        val firstZdt = Instant.ofEpochMilli(firstOverlapTrigger).atZone(nyZone)
        assertEquals(1, firstZdt.hour)
        assertEquals(30, firstZdt.minute)
        assertEquals("-04:00", firstZdt.offset.id)
    }
}
