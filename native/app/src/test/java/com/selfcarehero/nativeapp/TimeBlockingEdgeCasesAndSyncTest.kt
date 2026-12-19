package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class TimeBlockingEdgeCasesAndSyncTest {

    @Test
    fun nonUtcTimezonesAndDstTransitionsAvoidDateDriftAndPreserveLocalWallTime() {
        val nyZone = ZoneId.of("America/New_York")
        val tokyoZone = ZoneId.of("Asia/Tokyo")

        assertEquals("2026-12-18", DateTimeUtils.todayStr(CairnTestFixtures.utcClock))
        assertEquals("2026-12-18", DateTimeUtils.todayStr(CairnTestFixtures.newYorkClock))
        assertEquals("2026-12-18", DateTimeUtils.todayStr(CairnTestFixtures.tokyoClock))

        // Late-evening UTC crossing midnight into Tokyo next calendar day
        val lateUtcMs = Instant.parse("2026-12-18T20:30:00Z").toEpochMilli()
        assertEquals("2026-12-18", DateTimeUtils.formatEpochToLocalDate(lateUtcMs, ZoneId.of("UTC")))
        assertEquals("2026-12-19", DateTimeUtils.formatEpochToLocalDate(lateUtcMs, tokyoZone))

        // DST spring-forward boundary (2026-03-08 in New York): 1 day before 2026-03-09 09:00 must stay 09:00 local time
        val targetAfterSpring = DateTimeUtils.parseLocalDateTimeEpoch("2026-03-09", "09:00", nyZone)
        val oneDayBeforeMs = DateTimeUtils.calculateAdvanceReminderTimestamp(
            targetEpochMs = targetAfterSpring,
            offsetValue = 1,
            offsetUnit = "days",
            zoneId = nyZone
        )
        val oneDayBeforeZdt = Instant.ofEpochMilli(oneDayBeforeMs).atZone(nyZone)
        assertEquals("2026-03-08", DateTimeUtils.formatEpochToLocalDate(oneDayBeforeMs, nyZone))
        assertEquals(9, oneDayBeforeZdt.hour)
        assertEquals(0, oneDayBeforeZdt.minute)

        // Month-end clamp: 1 month before 2026-03-31 -> 2026-02-28
        val march31 = DateTimeUtils.parseLocalDateTimeEpoch("2026-03-31", "09:00", nyZone)
        val oneMonthBeforeMs = DateTimeUtils.calculateAdvanceReminderTimestamp(
            targetEpochMs = march31,
            offsetValue = 1,
            offsetUnit = "months",
            zoneId = nyZone
        )
        assertEquals("2026-02-28", DateTimeUtils.formatEpochToLocalDate(oneMonthBeforeMs, nyZone))
    }

    @Test
    fun midnightCrossingTimeBlockUnwrapsEndMinuteAndDetectsUnplannedOverlap() {
        val lateBlock = TimeBlockTask(
            id = "tb_night",
            title = "Night Wind-Down",
            category = "rest",
            estimatedDurationMinutes = 60,
            scheduledTime = "23:30",
            plannedEndTime = "00:30",
            date = "2026-12-18",
            inTimeline = true,
            status = "planned"
        )
        val derived = TimeBlockLifecycleEngine.deriveCanonicalBlockState(
            task = lateBlock,
            todayStr = "2026-12-18",
            selectedDate = "2026-12-18",
            nowMinutes = 23 * 60 + 40
        )

        assertEquals(CanonicalBlockState.SCHEDULED, derived.canonicalState)
        assertEquals(23 * 60 + 30, derived.startMinute)
        assertEquals(24 * 60 + 30, derived.endMinute)
        assertEquals("23:30 - 00:30", derived.timeRangeLabel)

        val overlap = TimeBlockingEngine.checkUnplannedTimeOverlap(
            date = "2026-12-18",
            startTime = "23:45",
            endTime = "00:15",
            durationMinutes = 30,
            plannedTasks = listOf(lateBlock)
        )
        assertTrue(overlap.hasConflict)
        assertEquals(1, overlap.conflictingTasks.size)
    }

    @Test
    fun quickPlacementModesAllocateNonOverlappingSlotsAndDistinctIds() {
        val existing = listOf(
            TimeBlockTask(
                id = "tb_morning",
                title = "Morning Block",
                category = "deep-work",
                estimatedDurationMinutes = 60,
                scheduledTime = "09:00",
                plannedEndTime = "10:00",
                date = "2026-12-18",
                inTimeline = true,
                status = "planned"
            )
        )

        val specific = TimeBlockLifecycleEngine.createTimeBlockTask(
            existingTasks = existing,
            input = QuickCreateBlockInput(
                title = "Exact Block",
                date = "2026-12-18",
                durationMinutes = 30,
                placement = QuickPlacement.SPECIFIC_TIME,
                startTime = "07:30"
            ),
            todayStr = "2026-12-18",
            nowMinutes = 8 * 60,
            nowMs = 1_797_595_200_000L
        )
        assertEquals("07:30", specific.created.scheduledTime)
        assertEquals("08:00", specific.created.plannedEndTime)
        assertTrue(specific.created.inTimeline)

        val nextFree = TimeBlockLifecycleEngine.createTimeBlockTask(
            existingTasks = specific.tasks,
            input = QuickCreateBlockInput(
                title = "Next Free Block",
                date = "2026-12-18",
                durationMinutes = 30,
                placement = QuickPlacement.NEXT_FREE
            ),
            todayStr = "2026-12-18",
            nowMinutes = 9 * 60 + 5,
            nowMs = 1_797_595_200_000L
        )
        assertEquals("10:00", nextFree.created.scheduledTime)
        assertEquals("10:30", nextFree.created.plannedEndTime)
        assertNotEquals(specific.created.id, nextFree.created.id)

        val activeNow = TimeBlockLifecycleEngine.createTimeBlockTask(
            existingTasks = nextFree.tasks,
            input = QuickCreateBlockInput(
                title = "Now Block",
                date = "2026-12-18",
                durationMinutes = 25,
                placement = QuickPlacement.NOW
            ),
            todayStr = "2026-12-18",
            nowMinutes = 11 * 60 + 15,
            nowMs = 1_797_595_200_000L
        )
        assertEquals("inProgress", activeNow.created.status)
        assertEquals("11:15", activeNow.created.actualStartTime)

        val unscheduled = TimeBlockLifecycleEngine.createTimeBlockTask(
            existingTasks = activeNow.tasks,
            input = QuickCreateBlockInput(
                title = "Inbox Candidate",
                date = "2026-12-18",
                durationMinutes = 20,
                placement = QuickPlacement.UNSCHEDULED
            ),
            todayStr = "2026-12-18",
            nowMinutes = 11 * 60 + 15,
            nowMs = 1_797_595_200_000L
        )
        assertFalse(unscheduled.created.inTimeline)
        assertEquals("", unscheduled.created.scheduledTime)
        assertNull(unscheduled.created.plannedEndTime)
    }

    @Test
    fun consecutiveSeriesRecalculationAndTimelineOrderingPreserveChronology() {
        val part1 = TimeBlockTask(
            id = "sub_2",
            title = "Drafting",
            category = "deep-work",
            estimatedDurationMinutes = 30,
            scheduledTime = "14:00",
            date = "2026-12-18",
            inTimeline = true,
            parentRangeId = "range_1",
            orderInSeries = 2
        )
        val part0 = TimeBlockTask(
            id = "sub_1",
            title = "Outline",
            category = "deep-work",
            estimatedDurationMinutes = 20,
            scheduledTime = "09:00",
            date = "2026-12-18",
            inTimeline = true,
            parentRangeId = "range_1",
            orderInSeries = 1
        )
        val recalc = TimeBlockingEngine.recalculateConsecutiveBlockSeries(listOf(part1, part0), "08:30")
        assertEquals("08:30", recalc[0].scheduledTime)
        assertEquals("08:50", recalc[0].plannedEndTime)
        assertEquals("08:50", recalc[1].scheduledTime)
        assertEquals("09:20", recalc[1].plannedEndTime)
        assertEquals(2, recalc[0].seriesTotalBlocks)

        val eveningBlock = TimeBlockTask(
            id = "ev_1",
            title = "Reading",
            category = "learn",
            estimatedDurationMinutes = 40,
            scheduledTime = "19:30",
            plannedEndTime = "20:10",
            date = "2026-12-18",
            inTimeline = true,
            status = "planned"
        )
        val timeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(
            tasks = recalc + eveningBlock,
            selectedDate = "2026-12-18",
            todayStr = "2026-12-18",
            nowMinutes = 8 * 60 + 40
        )
        assertEquals(3, timeline.timelineEntries.size)
        assertEquals("sub_1", timeline.timelineEntries[0].block.id)
        assertEquals("ev_1", timeline.timelineEntries[2].block.id)
        assertTrue(timeline.timelineEntries[2].gapBeforeMinutes > 500)
        assertEquals(2, timeline.timelinePeriods.size)
    }

    @Test
    fun plannedVsElapsedAndPastTimeDraftValidationHandleBoundariesSafely() {
        val active = TimeBlockTask(
            id = "tb_run",
            title = "Active Writing",
            category = "deep-work",
            estimatedDurationMinutes = 50,
            scheduledTime = "10:00",
            actualStartTime = "10:05",
            date = "2026-12-18",
            inTimeline = true,
            status = "inProgress"
        )
        val summary = TimeBlockLifecycleEngine.computePlannedVsElapsed(active, nowMinutes = 10 * 60 + 30, isToday = true)
        assertEquals(50, summary.plannedMinutes)
        assertEquals(25, summary.elapsedMinutes)
        assertEquals(25, summary.remainingMinutes)

        val invalidTimeOrder = TimeBlockLifecycleEngine.validatePastTimeLogDraft(
            TimeBlockLifecycleEngine.PastTimeLogDraft(
                date = "2026-12-18",
                title = "Retroactive Work",
                timePrecision = "exact",
                startTime = "14:00",
                endTime = "13:00",
                durationMinutes = 30
            )
        )
        assertNotNull(invalidTimeOrder)

        val normalized = TimeBlockLifecycleEngine.normalizePastTimeLog(
            com.selfcarehero.nativeapp.domain.UnplannedTimeLog(
                id = "",
                date = "invalid-date",
                title = "  Deep Review  ",
                timePrecision = "exact",
                startTime = "bad-time",
                durationMinutes = 2000
            ),
            todayStr = "2026-12-18",
            fallbackId = "upl_fallback"
        )
        assertEquals("upl_fallback", normalized.id)
        assertEquals("2026-12-18", normalized.date)
        assertEquals("approximate", normalized.timePrecision)
        assertEquals(1440, normalized.durationMinutes)
    }
}
