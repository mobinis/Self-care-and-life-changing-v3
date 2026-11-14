package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.ConnectedTimeBlock
import com.selfcarehero.nativeapp.domain.ConsecutiveBlockSegmentInput
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TimeBlockingEngineTest {

    @Test
    fun chronologicalSortOrdersByStartTimeRegardlessOfCreationOrder() {
        val unordered = listOf(
            TimeBlockTask(id = "c", title = "Afternoon", scheduledTime = "14:00", estimatedDurationMinutes = 30),
            TimeBlockTask(id = "a", title = "Early", scheduledTime = "07:00", estimatedDurationMinutes = 30),
            TimeBlockTask(id = "b2", title = "Longer 09", scheduledTime = "09:00", estimatedDurationMinutes = 60),
            TimeBlockTask(id = "b1", title = "Shorter 09", scheduledTime = "09:00", estimatedDurationMinutes = 30)
        )
        val sorted = TimeBlockingEngine.sortTimeBlockTasksChronologically(unordered)
        assertEquals(listOf("a", "b1", "b2", "c"), sorted.map { it.id })
    }

    @Test
    fun plannedVsActualComputesExactVarianceAndFallbackNone() {
        val sample = TimeBlockTask(
            id = "tb_ref_learn_programming",
            title = "Learn programming",
            estimatedDurationMinutes = 60,
            actualDurationMinutes = 45,
            scheduledTime = "09:00",
            plannedEndTime = "10:00",
            completed = true,
            notes = "",
            actualNotes = ""
        )
        val pva = TimeBlockingEngine.computeTaskPlannedVsActual(sample)
        assertEquals(-15, pva.differenceMinutes)
        assertEquals("15m under planned duration", pva.differenceLabel)
        assertEquals("None", pva.notes)
        assertEquals("09:00", pva.plannedStartTime)
        assertEquals("10:00", pva.plannedEndTime)
    }

    @Test
    fun consecutiveSeriesChainsEndTimesAndRecalculatesOnResize() {
        val series = TimeBlockingEngine.createConsecutiveBlockSeries(
            parentRangeId = "series_1",
            startSlot = "09:00",
            date = "2026-05-15",
            segments = listOf(
                ConsecutiveBlockSegmentInput(id = "s1", title = "Prep", durationMinutes = 15, category = "admin"),
                ConsecutiveBlockSegmentInput(id = "s2", title = "Deep", durationMinutes = 45, category = "deep-work", hardAlarmEnabled = true),
                ConsecutiveBlockSegmentInput(id = "s3", title = "Wrap", durationMinutes = 20, category = "recovery")
            )
        )
        assertEquals(listOf("09:00", "09:15", "10:00"), series.map { it.scheduledTime })
        assertEquals(listOf("09:15", "10:00", "10:20"), series.map { it.plannedEndTime })
        assertTrue(series[1].hardAlarmEnabled == true)

        val resized = TimeBlockingEngine.recalculateConsecutiveBlockSeries(
            listOf(series[0].copy(estimatedDurationMinutes = 30), series[1], series[2])
        )
        assertEquals(listOf("09:00", "09:30", "10:15"), resized.map { it.scheduledTime })
        assertEquals(listOf("09:30", "10:15", "10:35"), resized.map { it.plannedEndTime })
    }

    @Test
    fun overlapsGapsFreeSlotsAndUnplannedConflictsDetectAccurately() {
        val blocks = listOf(
            ConnectedTimeBlock(id = "b1", date = "2026-05-15", startTime = "08:00", endTime = "09:00", estimatedDurationMinutes = 60),
            ConnectedTimeBlock(id = "b2", date = "2026-05-15", startTime = "08:45", endTime = "09:30", estimatedDurationMinutes = 45),
            ConnectedTimeBlock(id = "b3", date = "2026-05-15", startTime = "10:00", endTime = "11:00", estimatedDurationMinutes = 60)
        )
        val overlaps = TimeBlockingEngine.detectTimeBlockOverlaps(blocks)
        assertEquals(1, overlaps.size)
        assertEquals(15, overlaps.first().overlapMinutes)

        val nonOverlapping = listOf(blocks[0], blocks[2])
        val gaps = TimeBlockingEngine.findTimelineGaps(nonOverlapping, startHour = 6, endHour = 12)
        assertEquals("06:00", gaps.first().startTime)
        assertEquals(120, gaps.first().durationMinutes)

        val nextSlot = TimeBlockingEngine.findNextFreeSlot(nonOverlapping, durationMinutes = 90, startHour = 6, endHour = 12)
        assertEquals("06:00" to "07:30", nextSlot)

        val planned = listOf(
            TimeBlockTask(id = "t1", title = "Sprint", date = "2026-05-15", scheduledTime = "10:00", estimatedDurationMinutes = 60, inTimeline = true)
        )
        val conflict = TimeBlockingEngine.checkUnplannedTimeOverlap("2026-05-15", "10:15", "10:45", null, planned)
        assertTrue(conflict.hasConflict)
        assertEquals(1, conflict.conflictingTasks.size)

        val clean = TimeBlockingEngine.checkUnplannedTimeOverlap("2026-05-15", "12:00", "12:30", null, planned)
        assertFalse(clean.hasConflict)
    }

    @Test
    fun weekWorkloadCategoryCrudAndBidirectionalSyncWorkCorrectly() {
        val monday = LocalDate.of(2026, 5, 11)
        val week = (0..6).map { monday.plusDays(it.toLong()) }
        val tasks = listOf(
            TimeBlockTask(id = "1", title = "Mon Block", date = "2026-05-11", scheduledTime = "09:00", estimatedDurationMinutes = 390, actualDurationMinutes = 390, completed = true, inTimeline = true),
            TimeBlockTask(id = "2", title = "Tue Block", date = "2026-05-12", scheduledTime = "10:00", estimatedDurationMinutes = 60, actualDurationMinutes = 60, completed = false, inTimeline = true)
        )
        val workload = TimeBlockingEngine.computeWeekWorkload(tasks, week)
        assertEquals(1, workload.overloadedDayCount)
        assertEquals(7.5, workload.totalWeekHours, 0.01)

        var tbState = TimeBlockingEngine.createInitialSeedState()
        val (added, cat) = TimeBlockingEngine.addCustomCategory(tbState, "Research")
        tbState = TimeBlockingEngine.renameCategory(added, cat.id, "Deep Research")
        tbState = TimeBlockingEngine.archiveCategory(tbState, cat.id, true)
        assertTrue(tbState.categories.any { it.id == cat.id && it.name == "Deep Research" && it.isArchived == true })

        val syncedApp = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = tasks), AppState(v = 24), nowMs = 999L)
        assertEquals(2, syncedApp.connectedTimeBlocks?.size)
        val roundTrippedTb = TimeBlockingEngine.syncTimeBlockingFromAppState(syncedApp)
        assertNotNull(roundTrippedTb.tasks.firstOrNull { it.id == "1" })
        assertEquals(listOf("1", "2"), roundTrippedTb.tasks.map { it.id })

        val groupProg = TimeBlockingEngine.calculateGroupedBlockProgress(
            listOf("ct1", "ct2"),
            listOf(ConnectedTask(id = "ct1", status = "done"), ConnectedTask(id = "ct2", status = "todo"))
        )
        assertEquals(50, groupProg.percent)
    }
}
