package com.selfcarehero.nativeapp.domain

import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

object DateTimeUtils {
    private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val idSequence = AtomicLong(0L)

    fun nextUniqueId(prefix: String, nowMs: Long = System.currentTimeMillis()): String {
        val cleanPrefix = prefix.trim().ifBlank { "id" }
        return "${cleanPrefix}_${nowMs}_${idSequence.incrementAndGet()}"
    }

    fun todayStr(clock: Clock = Clock.systemDefaultZone()): String {
        return LocalDate.now(clock).format(DATE_FMT)
    }

    fun nowTimeStr(clock: Clock = Clock.systemDefaultZone()): String {
        val t = LocalTime.now(clock)
        return "%02d:%02d".format(Locale.US, t.hour, t.minute)
    }

    fun daysAgoStr(days: Int, clock: Clock = Clock.systemDefaultZone()): String {
        return LocalDate.now(clock).minusDays(days.toLong()).format(DATE_FMT)
    }

    fun daysFromNowStr(days: Int, clock: Clock = Clock.systemDefaultZone()): String {
        return LocalDate.now(clock).plusDays(days.toLong()).format(DATE_FMT)
    }

    fun addDays(dateStr: String, days: Int): String {
        return try {
            LocalDate.parse(dateStr, DATE_FMT).plusDays(days.toLong()).format(DATE_FMT)
        } catch (_: Exception) {
            dateStr
        }
    }

    fun getTomorrowStr(dateStr: String? = null, clock: Clock = Clock.systemDefaultZone()): String {
        val base = if (!dateStr.isNullOrBlank()) {
            try {
                LocalDate.parse(dateStr, DATE_FMT)
            } catch (_: Exception) {
                LocalDate.now(clock)
            }
        } else {
            LocalDate.now(clock)
        }
        return base.plusDays(1).format(DATE_FMT)
    }

    fun getCurrentTimeSlot(clock: Clock = Clock.systemDefaultZone()): String {
        val h = LocalTime.now(clock).hour
        val clamped = h.coerceIn(6, 23)
        return "%02d:00".format(Locale.US, clamped)
    }

    fun getDayLabel(dateStr: String): String {
        return try {
            val d = LocalDate.parse(dateStr, DATE_FMT)
            val wd = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)
            "$wd ${d.dayOfMonth}"
        } catch (_: Exception) {
            dateStr
        }
    }

    fun daysBetween(d1: String, d2: String): Int {
        return try {
            val date1 = LocalDate.parse(d1, DATE_FMT)
            val date2 = LocalDate.parse(d2, DATE_FMT)
            ChronoUnit.DAYS.between(date1, date2)
                .coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong())
                .toInt()
        } catch (_: Exception) {
            0
        }
    }

    fun getDatesBetween(startDateStr: String, endDateStr: String, maxDays: Int = 3660): List<String> {
        return try {
            var cur = LocalDate.parse(startDateStr, DATE_FMT)
            val end = LocalDate.parse(endDateStr, DATE_FMT)
            if (cur.isAfter(end)) return emptyList()
            val safeCap = maxDays.coerceIn(1, 36_600)
            val out = mutableListOf<String>()
            while (!cur.isAfter(end) && out.size < safeCap) {
                out.add(cur.format(DATE_FMT))
                cur = cur.plusDays(1)
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun currentWeekMondayStr(clock: Clock = Clock.systemDefaultZone()): String {
        val today = LocalDate.now(clock)
        val monday = today.with(DayOfWeek.MONDAY)
        // Note: if today is Sunday, DayOfWeek.MONDAY in ISO week is previous Monday because ISO week is Mon..Sun
        return monday.format(DATE_FMT)
    }

    fun daysRemainingInWeek(clock: Clock = Clock.systemDefaultZone()): Int {
        return when (LocalDate.now(clock).dayOfWeek) {
            DayOfWeek.SUNDAY -> 0
            DayOfWeek.MONDAY -> 6
            DayOfWeek.TUESDAY -> 5
            DayOfWeek.WEDNESDAY -> 4
            DayOfWeek.THURSDAY -> 3
            DayOfWeek.FRIDAY -> 2
            DayOfWeek.SATURDAY -> 1
        }
    }

    fun parseDateISO(dateStr: String, clock: Clock = Clock.systemDefaultZone()): LocalDate {
        return try {
            LocalDate.parse(dateStr, DATE_FMT)
        } catch (_: Exception) {
            LocalDate.now(clock)
        }
    }

    fun formatDateISO(date: LocalDate): String = date.format(DATE_FMT)

    fun formatEpochToLocalDate(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate().format(DATE_FMT)
    }

    fun getWeekDays(baseDate: LocalDate): List<LocalDate> {
        val monday = baseDate.with(DayOfWeek.MONDAY)
        return (0..6).map { monday.plusDays(it.toLong()) }
    }

    fun getThreeDays(baseDate: LocalDate): List<LocalDate> {
        return (0..2).map { baseDate.plusDays(it.toLong()) }
    }

    fun getMonthGridDays(year: Int, monthOneBased: Int): List<LocalDate> {
        val safeMonth = monthOneBased.coerceIn(1, 12)
        val firstOfMonth = LocalDate.of(year, safeMonth, 1)
        val startGrid = firstOfMonth.with(DayOfWeek.MONDAY)
        return (0 until 35).map { startGrid.plusDays(it.toLong()) }
    }

    fun formatMonthTitle(d: LocalDate): String {
        val mName = d.month.getDisplayName(TextStyle.FULL, Locale.US)
        return "$mName ${d.year}"
    }

    fun parseTimeMinutes(timeStr: String?): Int {
        if (timeStr.isNullOrBlank()) return 9 * 60 // default 09:00
        val parts = timeStr.split(":")
        val h = (parts.getOrNull(0)?.trim()?.toIntOrNull() ?: 0).coerceIn(0, 23)
        val m = (parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0).coerceIn(0, 59)
        return h * 60 + m
    }

    fun formatMinutesToTime(totalMins: Int): String {
        val safe = ((totalMins % 1440) + 1440) % 1440
        val h = safe / 60
        val m = safe % 60
        return "%02d:%02d".format(Locale.US, h, m)
    }

    fun calculateEndTime(startSlot: String, durationMinutes: Int): String {
        if (startSlot.isBlank()) return ""
        val parts = startSlot.split(":")
        val h = (parts.getOrNull(0)?.trim()?.toIntOrNull() ?: 0).coerceIn(0, 23)
        val m = (parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0).coerceIn(0, 59)
        val endMins = h * 60 + m + durationMinutes
        return formatMinutesToTime(endMins)
    }

    fun formatTimeSlotLabel(slot: String): String {
        val parts = slot.split(":")
        val h = (parts.getOrNull(0)?.trim()?.toIntOrNull() ?: 0).coerceIn(0, 23)
        val mNum = (parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0).coerceIn(0, 59)
        val m = "%02d".format(Locale.US, mNum)
        val ampm = if (h >= 12) "PM" else "AM"
        val displayH = if (h % 12 == 0) 12 else h % 12
        return "$displayH:$m $ampm"
    }

    fun generateCustomSlots(
        startHour: Int = 6,
        endHour: Int = 23,
        stepMinutes: Int = 60
    ): List<String> {
        val sH = startHour.coerceIn(0, 23)
        val eH = endHour.coerceIn(sH, 23)
        val out = mutableListOf<String>()
        for (h in sH..eH) {
            out.add("%02d:00".format(Locale.US, h))
            if (stepMinutes == 30) {
                out.add("%02d:30".format(Locale.US, h))
            }
        }
        return out
    }

    /**
     * JS-compatible day-of-week index where 0=Sunday .. 6=Saturday.
     */
    fun toJsDayOfWeek(date: LocalDate): Int {
        return when (date.dayOfWeek) {
            DayOfWeek.SUNDAY -> 0
            DayOfWeek.MONDAY -> 1
            DayOfWeek.TUESDAY -> 2
            DayOfWeek.WEDNESDAY -> 3
            DayOfWeek.THURSDAY -> 4
            DayOfWeek.FRIDAY -> 5
            DayOfWeek.SATURDAY -> 6
        }
    }

    /**
     * Parses local YYYY-MM-DD and HH:mm into epoch milliseconds without UTC midnight drift.
     */
    fun parseLocalDateTimeEpoch(
        dateStr: String,
        timeStr: String = "09:00",
        zoneId: ZoneId = ZoneId.systemDefault(),
        clock: Clock = Clock.system(zoneId)
    ): Long {
        val parts = dateStr.split("-")
        val fallbackDate = LocalDate.now(clock)
        val y = parts.getOrNull(0)?.toIntOrNull()
        val m = parts.getOrNull(1)?.toIntOrNull()
        val d = parts.getOrNull(2)?.toIntOrNull()
        val date = if (y != null && m != null && d != null && y > 1970 && m in 1..12 && d in 1..31) {
            try {
                LocalDate.of(y, m, d)
            } catch (_: Exception) {
                fallbackDate
            }
        } else {
            fallbackDate
        }

        val timeParts = timeStr.ifBlank { "09:00" }.split(":")
        val hh = (timeParts.getOrNull(0)?.toIntOrNull() ?: 9).coerceIn(0, 23)
        val mm = (timeParts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)
        return LocalDateTime.of(date, LocalTime.of(hh, mm, 0, 0)).atZone(zoneId).toInstant().toEpochMilli()
    }

    /**
     * Safely subtracts offset from targetEpochMs while clamping month-end dates (e.g., Mar 31 - 1 month -> Feb 28/29).
     */
    fun calculateAdvanceReminderTimestamp(
        targetEpochMs: Long,
        offsetValue: Int,
        offsetUnit: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val targetZdt = Instant.ofEpochMilli(targetEpochMs).atZone(zoneId)
        val resultZdt = when (offsetUnit) {
            "months" -> {
                val originalDay = targetZdt.dayOfMonth
                val firstOfTarget = targetZdt.toLocalDate().withDayOfMonth(1).minusMonths(offsetValue.toLong())
                val maxDays = YearMonth.of(firstOfTarget.year, firstOfTarget.month).lengthOfMonth()
                val clampedDate = firstOfTarget.withDayOfMonth(minOf(originalDay, maxDays))
                LocalDateTime.of(clampedDate, targetZdt.toLocalTime()).atZone(zoneId)
            }
            "weeks" -> targetZdt.minusWeeks(offsetValue.toLong())
            "days" -> targetZdt.minusDays(offsetValue.toLong())
            "hours" -> targetZdt.minusHours(offsetValue.toLong())
            else -> targetZdt
        }
        return resultZdt.toInstant().toEpochMilli()
    }

    /**
     * Computes actual elapsed minutes between two local wall date/time pairs in [zoneId],
     * accurately accounting for DST spring-forward and fall-back transitions.
     */
    fun wallDurationMinutesBetween(
        startDateStr: String,
        startTime: String,
        endDateStr: String,
        endTime: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        val startMs = parseLocalDateTimeEpoch(startDateStr, startTime, zoneId)
        val endMs = parseLocalDateTimeEpoch(endDateStr, endTime, zoneId)
        return ((endMs - startMs) / 60_000L)
            .coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong())
            .toInt()
    }

    /**
     * Unwraps elapsed minutes for an active block that began in the evening and runs past midnight.
     */
    fun computeOvernightElapsedMinutes(startMinute: Int, nowMinute: Int): Int {
        val safeStart = ((startMinute % 1440) + 1440) % 1440
        val safeNow = ((nowMinute % 1440) + 1440) % 1440
        return if (safeNow < safeStart && safeStart >= 18 * 60 && safeNow < 6 * 60) {
            (safeNow + 1440) - safeStart
        } else {
            safeNow - safeStart
        }
    }

    fun formatOffsetLabel(offsetValue: Int, offsetUnit: String): String {
        val unitSingular = offsetUnit.removeSuffix("s")
        val unitText = if (offsetValue == 1) unitSingular else offsetUnit
        return "$offsetValue $unitText before"
    }

    fun createDefaultAdvanceOffsets(): List<AdvanceReminderOffset> {
        return listOf(
            AdvanceReminderOffset(id = "adv_1m", offsetUnit = "months", offsetValue = 1, enabled = false, intensity = "normal"),
            AdvanceReminderOffset(id = "adv_1w", offsetUnit = "weeks", offsetValue = 1, enabled = true, intensity = "normal"),
            AdvanceReminderOffset(id = "adv_3d", offsetUnit = "days", offsetValue = 3, enabled = true, intensity = "normal"),
            AdvanceReminderOffset(id = "adv_1d", offsetUnit = "days", offsetValue = 1, enabled = true, intensity = "hard"),
            AdvanceReminderOffset(id = "adv_2h", offsetUnit = "hours", offsetValue = 2, enabled = true, intensity = "hard")
        )
    }
}
