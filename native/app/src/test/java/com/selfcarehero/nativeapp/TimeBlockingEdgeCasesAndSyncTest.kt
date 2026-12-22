package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.CircadianSleepEngine
import com.selfcarehero.nativeapp.domain.ConsecutiveBlockSegmentInput
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.RescheduleTarget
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
import java.io.File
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

        assertEquals(CanonicalBlockState.ACTIVE, derived.canonicalState)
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

    @Test
    fun p3Tb01_dstSpringForwardAndFallBackWallDurationsMatchRealElapsedMinutes() {
        val nyZone = ZoneId.of("America/New_York")
        // Spring forward (2026-03-08): 02:00 jumps to 03:00 -> 01:30..03:30 is 60 real minutes, not 120
        assertEquals(
            60,
            DateTimeUtils.wallDurationMinutesBetween("2026-03-08", "01:30", "2026-03-08", "03:30", nyZone)
        )
        // Fall back (2026-11-01): 02:00 falls back to 01:00 -> 00:30..02:30 is 180 real minutes, not 120
        assertEquals(
            180,
            DateTimeUtils.wallDurationMinutesBetween("2026-11-01", "00:30", "2026-11-01", "02:30", nyZone)
        )
        // Overnight active elapsed unwrapping
        assertEquals(35, DateTimeUtils.computeOvernightElapsedMinutes(23 * 60 + 40, 15))
        assertEquals(25, DateTimeUtils.computeOvernightElapsedMinutes(10 * 60 + 5, 10 * 60 + 30))
    }

    @Test
    fun p3Tb01_overnightSplitAdvancesPart2DateAndSortingUnwrapsMidnightEnd() {
        val late = TimeBlockTask(
            id = "tb_late",
            title = "Night Deep Work",
            category = "deep-work",
            estimatedDurationMinutes = 60,
            actualDurationMinutes = 60,
            scheduledTime = "23:30",
            plannedEndTime = "00:30",
            date = "2026-12-21",
            inTimeline = true,
            status = "planned"
        )
        val shorter = late.copy(
            id = "tb_short",
            title = "Night Sprint",
            estimatedDurationMinutes = 25,
            actualDurationMinutes = 25,
            plannedEndTime = "23:55"
        )
        val sorted = TimeBlockingEngine.sortTimeBlockTasksChronologically(listOf(late, shorter))
        assertEquals(listOf("tb_short", "tb_late"), sorted.map { it.id })

        val split = TimeBlockLifecycleEngine.splitTimeBlock(listOf(late), "tb_late", nowMs = 1_000L)
        assertEquals(2, split.size)
        val part1 = split.firstOrNull { it.id == "tb_late" }
        val part2 = split.firstOrNull { it.id != "tb_late" }
        assertNotNull(part1)
        assertNotNull(part2)
        assertEquals("2026-12-21", part1?.date)
        assertEquals("00:00", part1?.plannedEndTime)
        assertEquals("2026-12-22", part2?.date)
        assertEquals("00:00", part2?.scheduledTime)
        assertEquals("00:30", part2?.plannedEndTime)

        // Consecutive series duration clamp guards against zero/negative segments
        val clamped = TimeBlockingEngine.createConsecutiveBlockSeries(
            parentRangeId = "rng_1",
            startSlot = "23:50",
            date = "2026-12-21",
            segments = listOf(ConsecutiveBlockSegmentInput(title = "Tiny", durationMinutes = 0, category = "admin")),
            nowMs = 2_000L
        )
        assertEquals(5, clamped.firstOrNull()?.estimatedDurationMinutes)
        assertEquals("23:55", clamped.firstOrNull()?.plannedEndTime)
    }

    @Test
    fun p3Tb01_dailyShutdownNeverRollsOverSkippedCancelledOrRetiredBlocks() {
        val done = TimeBlockTask(id = "d1", title = "Done", date = "2026-12-21", scheduledTime = "09:00", inTimeline = true, completed = true, outcome = "completed")
        val pending = TimeBlockTask(id = "p1", title = "Open", date = "2026-12-21", scheduledTime = "10:00", inTimeline = true, status = "planned")
        val skipped = TimeBlockTask(id = "s1", title = "Skipped", date = "2026-12-21", scheduledTime = "11:00", inTimeline = true, status = "skipped", outcome = "skipped")
        val cancelled = TimeBlockTask(id = "c1", title = "Cancelled", date = "2026-12-21", scheduledTime = "12:00", inTimeline = true, status = "cancelled", outcome = "cancelled")
        val retired = TimeBlockTask(id = "r1", title = "Retired", date = "2026-12-21", scheduledTime = "13:00", inTimeline = true, status = "retired", retiredAt = "2026-12-21T12:00:00Z")

        val res = TimeBlockingEngine.prepareDailyShutdownRollover(
            tasks = listOf(done, pending, skipped, cancelled, retired),
            dateStr = "2026-12-21",
            rolloverToTomorrow = true,
            tomorrowStr = "2026-12-22"
        )
        assertEquals(1, res.completedCount)
        assertEquals(1, res.rolledOverCount)
        assertEquals(50, res.focusScorePercent)
        assertEquals("2026-12-22", res.updatedTasks.firstOrNull { it.id == "p1" }?.date)
        assertEquals("2026-12-21", res.updatedTasks.firstOrNull { it.id == "s1" }?.date)
        assertEquals("2026-12-21", res.updatedTasks.firstOrNull { it.id == "c1" }?.date)
        assertEquals("2026-12-21", res.updatedTasks.firstOrNull { it.id == "r1" }?.date)
    }

    @Test
    fun p3Tb01_resizeAndReschedulePreserveRecordedActualsOnCompletedBlocks() {
        val done = TimeBlockTask(
            id = "tb_done",
            title = "Study",
            date = "2026-12-21",
            scheduledTime = "09:00",
            plannedEndTime = "10:00",
            estimatedDurationMinutes = 60,
            actualDurationMinutes = 42,
            completed = true,
            status = "done",
            outcome = "completed",
            inTimeline = true
        )
        val resized = TimeBlockLifecycleEngine.resizeTimeBlock(listOf(done), "tb_done", 90).firstOrNull()
        assertEquals(90, resized?.estimatedDurationMinutes)
        assertEquals(42, resized?.actualDurationMinutes)

        val rescheduled = TimeBlockLifecycleEngine.rescheduleTimeBlock(
            tasks = listOf(done),
            blockId = "tb_done",
            target = RescheduleTarget.Time(dateStr = "2026-12-22", startTime = "10:00", durationMinutes = 75)
        ).firstOrNull()
        assertEquals(75, rescheduled?.estimatedDurationMinutes)
        assertEquals(42, rescheduled?.actualDurationMinutes)
    }

    @Test
    fun p3Tb01_overlapAutoSlotAndCircadianFitIgnoreInactiveBlocksAndCatchSpillover() {
        val prevSpill = TimeBlockTask(
            id = "prev_late",
            title = "Late Reading",
            date = "2026-12-20",
            scheduledTime = "23:30",
            plannedEndTime = "00:30",
            estimatedDurationMinutes = 60,
            inTimeline = true,
            status = "planned"
        )
        val skipped = TimeBlockTask(
            id = "skip_night",
            title = "Cancelled Deep Work",
            date = "2026-12-21",
            scheduledTime = "09:00",
            plannedEndTime = "10:00",
            estimatedDurationMinutes = 60,
            category = "deep-work",
            inTimeline = true,
            status = "skipped",
            outcome = "skipped"
        )
        val overlap = TimeBlockingEngine.checkUnplannedTimeOverlap(
            date = "2026-12-21",
            startTime = "00:10",
            endTime = "00:25",
            durationMinutes = 15,
            plannedTasks = listOf(prevSpill, skipped)
        )
        assertTrue(overlap.hasConflict)
        assertEquals(listOf("prev_late"), overlap.conflictingTasks.map { it.id })

        val noSkippedOverlap = TimeBlockingEngine.checkUnplannedTimeOverlap(
            date = "2026-12-21",
            startTime = "09:15",
            endTime = "09:45",
            durationMinutes = 30,
            plannedTasks = listOf(skipped)
        )
        assertFalse(noSkippedOverlap.hasConflict)

        val fit = CircadianSleepEngine.computeCircadianFitPercent(
            tasks = listOf(skipped.copy(scheduledTime = "22:30", plannedEndTime = "23:30"))
        )
        assertEquals(100, fit)
    }

    @Test
    fun p3Tb01_journalDayNoteUpdateClampsMoodAndMidnightActiveElapsedUnwraps() {
        val base = AppState(v = 24)
        val first = TimeBlockingEngine.syncDayNoteToJournal(base, "2026-12-21", "Good session", moodRating = 9, nowMs = 100L)
        assertEquals(1, first.jr.size)
        assertEquals(4, first.jr.firstOrNull()?.m)

        val updated = TimeBlockingEngine.syncDayNoteToJournal(first, "2026-12-21", "Updated note", moodRating = -5, nowMs = 200L)
        assertEquals(1, updated.jr.size)
        assertEquals(0, updated.jr.firstOrNull()?.m)
        assertEquals("Updated note", updated.jr.firstOrNull()?.t)

        val overnightActive = TimeBlockTask(
            id = "tb_ov",
            title = "Late Writing",
            category = "deep-work",
            estimatedDurationMinutes = 60,
            scheduledTime = "23:40",
            actualStartTime = "23:40",
            date = "2026-12-21",
            inTimeline = true,
            status = "inProgress"
        )
        val elapsed = TimeBlockLifecycleEngine.computePlannedVsElapsed(overnightActive, nowMinutes = 15, isToday = true)
        assertEquals(35, elapsed.elapsedMinutes)
        assertEquals(25, elapsed.remainingMinutes)
    }

    @Test
    fun p3Tb01_viewModelTimeBlockingResyncsAlarmsOnStartResumeRecoveryAndVariantSwitch() {
        val candidates = listOf(File("native/app"), File("."), File("app"), File("../app"))
        val appDir = candidates.firstOrNull { File(it, "src/main/AndroidManifest.xml").exists() }
            ?: error("Unable to locate native/app directory")
        val vmFile = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModelTimeBlocking.kt")
        assertTrue("Missing SanctuaryViewModelTimeBlocking.kt", vmFile.exists())
        val source = vmFile.readText()

        assertTrue(source.contains("""updateState(rescheduleAlarms = true, toast = "Block started")"""))
        assertTrue(source.contains("""updateState(rescheduleAlarms = true, toast = "Resumed block")"""))
        assertTrue(source.contains("toast = \"Created recovery block — original kept in ledger\""))
        val recoveryIdx = source.indexOf("fun SanctuaryViewModel.createRecoveryAdaptationBlock")
        assertTrue(recoveryIdx >= 0)
        val recoverySlice = source.substring(recoveryIdx, minOf(source.length, recoveryIdx + 400))
        assertTrue("createRecoveryAdaptationBlock must set rescheduleAlarms = true", recoverySlice.contains("rescheduleAlarms = true"))
        assertTrue(source.contains("""updateState(rescheduleAlarms = true, toast = "Switched block to ${'$'}clean scope")"""))
    }
}
