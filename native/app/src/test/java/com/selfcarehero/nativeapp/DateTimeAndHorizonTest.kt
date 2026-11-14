package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.DateTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class DateTimeAndHorizonTest {
    private val utcZone = ZoneId.of("UTC")
    private val fixedClock = Clock.fixed(Instant.parse("2026-05-15T10:30:00Z"), utcZone)

    @Test
    fun todayAndRelativeDatesComputeAccurately() {
        assertEquals("2026-05-15", DateTimeUtils.todayStr(fixedClock))
        assertEquals("2026-05-14", DateTimeUtils.daysAgoStr(1, fixedClock))
        assertEquals("2026-05-20", DateTimeUtils.daysFromNowStr(5, fixedClock))
        assertEquals("2026-05-16", DateTimeUtils.getTomorrowStr("2026-05-15", fixedClock))
        assertEquals("2026-06-01", DateTimeUtils.addDays("2026-05-31", 1))
        assertEquals(5, DateTimeUtils.daysBetween("2026-05-10", "2026-05-15"))
    }

    @Test
    fun parseLocalDateTimeEpochRespectsLocalZoneWithoutUtcDrift() {
        val nyZone = ZoneId.of("America/New_York")
        val epoch = DateTimeUtils.parseLocalDateTimeEpoch("2026-07-10", "08:30", nyZone)
        val roundTrip = DateTimeUtils.formatEpochToLocalDate(epoch, nyZone)
        assertEquals("2026-07-10", roundTrip)
        val zdt = Instant.ofEpochMilli(epoch).atZone(nyZone)
        assertEquals(8, zdt.hour)
        assertEquals(30, zdt.minute)
    }

    @Test
    fun calculateAdvanceReminderClampsMonthEndOnNonLeapAndLeapYears() {
        // Non-leap year: 2026-03-31 minus 1 month -> 2026-02-28
        val mar31NonLeap = DateTimeUtils.parseLocalDateTimeEpoch("2026-03-31", "09:00", utcZone)
        val febNonLeap = DateTimeUtils.calculateAdvanceReminderTimestamp(mar31NonLeap, 1, "months", utcZone)
        assertEquals("2026-02-28", DateTimeUtils.formatEpochToLocalDate(febNonLeap, utcZone))

        // Leap year: 2028-03-31 minus 1 month -> 2028-02-29
        val mar31Leap = DateTimeUtils.parseLocalDateTimeEpoch("2028-03-31", "09:00", utcZone)
        val febLeap = DateTimeUtils.calculateAdvanceReminderTimestamp(mar31Leap, 1, "months", utcZone)
        assertEquals("2028-02-29", DateTimeUtils.formatEpochToLocalDate(febLeap, utcZone))
    }

    @Test
    fun calculateAdvanceReminderSupportsWeeksDaysHoursAndDefaults() {
        val base = DateTimeUtils.parseLocalDateTimeEpoch("2026-05-20", "14:00", utcZone)
        val minus1w = DateTimeUtils.calculateAdvanceReminderTimestamp(base, 1, "weeks", utcZone)
        val minus3d = DateTimeUtils.calculateAdvanceReminderTimestamp(base, 3, "days", utcZone)
        val minus2h = DateTimeUtils.calculateAdvanceReminderTimestamp(base, 2, "hours", utcZone)

        assertEquals("2026-05-13", DateTimeUtils.formatEpochToLocalDate(minus1w, utcZone))
        assertEquals("2026-05-17", DateTimeUtils.formatEpochToLocalDate(minus3d, utcZone))
        assertEquals(base - 2 * 3_600_000L, minus2h)

        val defaults = DateTimeUtils.createDefaultAdvanceOffsets()
        assertEquals(5, defaults.size)
        assertTrue(defaults.any { it.offsetUnit == "hours" && it.intensity == "hard" })
    }

    @Test
    fun timeSlotsAndJsDayOfWeekMatchParitySpec() {
        assertEquals("09:45", DateTimeUtils.calculateEndTime("09:00", 45))
        assertEquals("9:00 AM", DateTimeUtils.formatTimeSlotLabel("09:00"))
        assertEquals("2:30 PM", DateTimeUtils.formatTimeSlotLabel("14:30"))
        val slots = DateTimeUtils.generateCustomSlots(startHour = 6, endHour = 23, stepMinutes = 60)
        assertEquals(18, slots.size)
        assertEquals("06:00", slots.first())
        assertEquals("23:00", slots.last())
        // 2026-05-17 is Sunday (JS index 0)
        val sun = DateTimeUtils.parseDateISO("2026-05-17")
        assertEquals(0, DateTimeUtils.toJsDayOfWeek(sun))
    }
}
