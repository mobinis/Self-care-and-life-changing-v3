package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AlmanacTab
import com.selfcarehero.nativeapp.domain.CircadianConfig
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingAlmanacEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeBlockingAlmanacEngineTest {

    private val defaultSettings = TimeBlockingSettings(startHour = 6, endHour = 22)
    private val defaultCircadian = CircadianConfig()

    @Test
    fun normalizeTabMapsLegacyModesCleanly() {
        assertEquals(AlmanacTab.TODAY, TimeBlockingAlmanacEngine.normalizeTab("now"))
        assertEquals(AlmanacTab.WEEK, TimeBlockingAlmanacEngine.normalizeTab("plan"))
        assertEquals(AlmanacTab.MONTH, TimeBlockingAlmanacEngine.normalizeTab("month"))
        assertEquals(AlmanacTab.INBOX, TimeBlockingAlmanacEngine.normalizeTab("inbox"))
        assertEquals(AlmanacTab.REVIEW, TimeBlockingAlmanacEngine.normalizeTab("review"))
        assertEquals(AlmanacTab.TODAY, TimeBlockingAlmanacEngine.normalizeTab("anything-else"))
    }

    @Test
    fun detectOverlapsFlagsIntersectingBlocksAndIgnoresSkipped() {
        val tasks = listOf(
            TimeBlockTask(id = "a", title = "Deep", date = "2026-12-18", scheduledTime = "09:00", estimatedDurationMinutes = 60, inTimeline = true),
            TimeBlockTask(id = "b", title = "Overlap", date = "2026-12-18", scheduledTime = "09:30", estimatedDurationMinutes = 45, inTimeline = true),
            TimeBlockTask(id = "c", title = "Clear", date = "2026-12-18", scheduledTime = "11:00", estimatedDurationMinutes = 30, inTimeline = true),
            TimeBlockTask(id = "d", title = "Skipped", date = "2026-12-18", scheduledTime = "09:15", estimatedDurationMinutes = 30, inTimeline = true, status = "skipped")
        )
        val overlaps = TimeBlockingAlmanacEngine.detectOverlaps(tasks, "2026-12-18")
        assertTrue("a" in overlaps)
        assertTrue("b" in overlaps)
        assertFalse("c" in overlaps)
        assertFalse("d" in overlaps)
    }

    @Test
    fun dayRhythmAndCategoryBreakdownCalculatePlannedAndFocusedHonestly() {
        val tasks = listOf(
            TimeBlockTask(id = "a", title = "Craft", category = "work", date = "2026-12-18", scheduledTime = "09:00", estimatedDurationMinutes = 90, actualDurationMinutes = 80, completed = true, inTimeline = true),
            TimeBlockTask(id = "b", title = "Rest", category = "rest", date = "2026-12-18", scheduledTime = "14:00", estimatedDurationMinutes = 30, completed = true, inTimeline = true)
        )
        val rhythm = TimeBlockingAlmanacEngine.computeDayRhythm(tasks, "2026-12-18", defaultSettings, defaultCircadian)
        assertEquals(120, rhythm.plannedMinutes)
        assertEquals(110, rhythm.focusedMinutes)
        assertEquals(30, rhythm.recoveryMinutes)
        assertEquals(2, rhythm.completedCount)
        assertEquals("1h 50m", TimeBlockingAlmanacEngine.formatHoursMins(rhythm.focusedMinutes))

        val breakdown = TimeBlockingAlmanacEngine.computeCategoryBreakdown(tasks, "2026-12-18")
        assertEquals("work", breakdown.first().categoryId)
        assertEquals(75, breakdown.first().sharePct)
    }

    @Test
    fun monthMatrixProduces42CellsAndYearHeatmapProtectsRestDays() {
        val tasks = listOf(
            TimeBlockTask(id = "1", title = "Focus", date = "2026-12-15", estimatedDurationMinutes = 60, actualDurationMinutes = 60, completed = true, inTimeline = true),
            TimeBlockTask(id = "2", title = "Rest Recovery", category = "rest", date = "2026-12-16", estimatedDurationMinutes = 25, completed = true, inTimeline = true),
            TimeBlockTask(id = "3", title = "Deep", date = "2026-12-17", estimatedDurationMinutes = 120, actualDurationMinutes = 120, completed = true, inTimeline = true)
        )
        val month = TimeBlockingAlmanacEngine.buildMonthCalendarMatrix(tasks, "2026-12-18", "2026-12-18")
        assertEquals(42, month.size)
        val restCell = month.firstOrNull { it.date == "2026-12-16" }
        assertNotNull(restCell)
        assertTrue(restCell!!.hasRestProtection)

        val heatmap = TimeBlockingAlmanacEngine.buildYearHeatmap(tasks, "2026-12-18", numWeeks = 52)
        assertEquals(52, heatmap.weeks.size)
        assertEquals(3, heatmap.activeDays)
        assertEquals(3, heatmap.currentContinuityStreak)
        assertEquals(3, heatmap.bestContinuityStreak)
    }

    @Test
    fun suggestBestGapFindsOpenSlotAfterBusyMorning() {
        val tasks = listOf(
            TimeBlockTask(id = "busy", title = "Call", date = "2026-12-18", scheduledTime = "09:00", estimatedDurationMinutes = 60, inTimeline = true)
        )
        val inboxTask = TimeBlockTask(id = "inbox", title = "Read", category = "learning", date = "2026-12-18", scheduledTime = "", estimatedDurationMinutes = 45, inTimeline = false)
        val suggestion = TimeBlockingAlmanacEngine.suggestBestGapForTask(inboxTask, tasks, "2026-12-18", defaultSettings, defaultCircadian, nowMinutes = 540)
        assertEquals("2026-12-18", suggestion.date)
        assertEquals("10:00", suggestion.startTime)
        assertEquals("10:45", suggestion.endTime)
    }

    @Test
    fun layoutOverlappingBlocksPacksSideBySideAndSeparatesClusters() {
        val tasks = listOf(
            TimeBlockTask(id = "a", title = "Write", date = "2026-12-18", scheduledTime = "09:00", estimatedDurationMinutes = 90, inTimeline = true),
            TimeBlockTask(id = "b", title = "Sync", date = "2026-12-18", scheduledTime = "09:30", estimatedDurationMinutes = 45, inTimeline = true),
            TimeBlockTask(id = "c", title = "Review", date = "2026-12-18", scheduledTime = "10:15", estimatedDurationMinutes = 30, inTimeline = true),
            TimeBlockTask(id = "d", title = "Walk", date = "2026-12-18", scheduledTime = "12:00", estimatedDurationMinutes = 45, inTimeline = true),
            TimeBlockTask(id = "e", title = "Skipped", date = "2026-12-18", scheduledTime = "09:15", estimatedDurationMinutes = 30, inTimeline = true, status = "skipped")
        )
        val laid = TimeBlockingAlmanacEngine.layoutOverlappingBlocks(tasks, "2026-12-18")
        assertEquals(4, laid.size)
        val byId = laid.associateBy { it.task.id }
        assertEquals(0, byId["a"]?.columnIndex)
        assertEquals(2, byId["a"]?.totalColumns)
        assertTrue(byId["a"]?.hasOverlap == true)
        assertEquals(1, byId["b"]?.columnIndex)
        assertEquals(1, byId["c"]?.columnIndex)
        assertEquals(2, byId["c"]?.totalColumns)
        assertEquals(0, byId["d"]?.columnIndex)
        assertEquals(1, byId["d"]?.totalColumns)
        assertFalse(byId["d"]?.hasOverlap == true)
    }

    @Test
    fun categoryKeyAndChapterBucketsWork() {
        assertEquals("deep-work", TimeBlockingAlmanacEngine.canonicalCategoryKey("work"))
        assertEquals("health", TimeBlockingAlmanacEngine.canonicalCategoryKey("body"))
        assertEquals("learning", TimeBlockingAlmanacEngine.canonicalCategoryKey("study"))
        assertEquals("relationships", TimeBlockingAlmanacEngine.canonicalCategoryKey("people"))
        assertEquals("rest", TimeBlockingAlmanacEngine.canonicalCategoryKey("recovery"))
        assertEquals("Morning", TimeBlockingAlmanacEngine.dayChapterForMinute(480))
        assertEquals("Afternoon", TimeBlockingAlmanacEngine.dayChapterForMinute(720))
        assertEquals("Evening", TimeBlockingAlmanacEngine.dayChapterForMinute(1140))
    }
}

