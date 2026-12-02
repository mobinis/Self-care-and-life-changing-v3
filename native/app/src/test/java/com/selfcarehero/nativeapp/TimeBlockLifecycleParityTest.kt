package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.DayPeriodKey
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeBlockLifecycleParityTest {

    private val today = "2026-12-01"
    private val now1015 = 10 * 60 + 15 // 10:15

    @Test
    fun derivesAllSixCanonicalBlockStatesAndPausedFlagAccurately() {
        val scheduled = TimeBlockTask(
            id = "b_sched",
            title = "Write specs",
            date = today,
            scheduledTime = "14:00",
            estimatedDurationMinutes = 45,
            inTimeline = true
        )
        val activeWindow = TimeBlockTask(
            id = "b_active_win",
            title = "Deep focus sprint",
            date = today,
            scheduledTime = "10:00",
            estimatedDurationMinutes = 60,
            inTimeline = true
        )
        val activeManual = TimeBlockTask(
            id = "b_active_manual",
            title = "Early sprint",
            date = today,
            scheduledTime = "15:00",
            estimatedDurationMinutes = 30,
            inTimeline = true,
            status = "inProgress"
        )
        val completed = TimeBlockTask(
            id = "b_done",
            title = "Morning breathwork",
            date = today,
            scheduledTime = "07:00",
            estimatedDurationMinutes = 20,
            inTimeline = true,
            completed = true,
            outcome = "completed"
        )
        val skipped = TimeBlockTask(
            id = "b_skip",
            title = "Optional webinar",
            date = today,
            scheduledTime = "16:00",
            estimatedDurationMinutes = 30,
            inTimeline = true,
            status = "skipped",
            outcome = "skipped"
        )
        val missed = TimeBlockTask(
            id = "b_missed",
            title = "Overdue review",
            date = today,
            scheduledTime = "08:00",
            estimatedDurationMinutes = 45,
            inTimeline = true
        )
        val pausedUnscheduled = TimeBlockTask(
            id = "b_unsched_paused",
            title = "Backlog draft",
            date = today,
            scheduledTime = "",
            estimatedDurationMinutes = 25,
            inTimeline = false,
            status = "paused",
            outcome = "interrupted"
        )

        val dSched = TimeBlockLifecycleEngine.deriveCanonicalBlockState(scheduled, today, today, now1015)
        val dActiveWin = TimeBlockLifecycleEngine.deriveCanonicalBlockState(activeWindow, today, today, now1015)
        val dActiveManual = TimeBlockLifecycleEngine.deriveCanonicalBlockState(activeManual, today, today, now1015)
        val dDone = TimeBlockLifecycleEngine.deriveCanonicalBlockState(completed, today, today, now1015)
        val dSkip = TimeBlockLifecycleEngine.deriveCanonicalBlockState(skipped, today, today, now1015)
        val dMissed = TimeBlockLifecycleEngine.deriveCanonicalBlockState(missed, today, today, now1015)
        val dUnsched = TimeBlockLifecycleEngine.deriveCanonicalBlockState(pausedUnscheduled, today, today, now1015)

        assertEquals(CanonicalBlockState.SCHEDULED, dSched.canonicalState)
        assertEquals(CanonicalBlockState.ACTIVE, dActiveWin.canonicalState)
        assertTrue(dActiveWin.isCurrentWindow)
        assertEquals(CanonicalBlockState.ACTIVE, dActiveManual.canonicalState)
        assertEquals("Active · Timer running", dActiveManual.stateLabel)
        assertEquals(CanonicalBlockState.COMPLETED, dDone.canonicalState)
        assertEquals(CanonicalBlockState.SKIPPED, dSkip.canonicalState)
        assertEquals(CanonicalBlockState.MISSED, dMissed.canonicalState)
        assertTrue(dMissed.isLate)
        assertEquals(CanonicalBlockState.UNSCHEDULED, dUnsched.canonicalState)
        assertTrue(dUnsched.isPaused)
    }

    @Test
    fun buildsHierarchicalDayTimelineWithPeriodsFocalUpNextRecoveryAndGaps() {
        val blocks = listOf(
            TimeBlockTask(id = "done_1", title = "Morning sun", date = today, scheduledTime = "07:00", estimatedDurationMinutes = 20, inTimeline = true, completed = true),
            TimeBlockTask(id = "missed_1", title = "Missed inbox", date = today, scheduledTime = "08:00", estimatedDurationMinutes = 30, inTimeline = true),
            TimeBlockTask(id = "active_1", title = "Core engineering", date = today, scheduledTime = "10:00", estimatedDurationMinutes = 60, inTimeline = true),
            TimeBlockTask(id = "next_1", title = "Afternoon walk", date = today, scheduledTime = "13:00", estimatedDurationMinutes = 30, inTimeline = true),
            TimeBlockTask(id = "eve_1", title = "Evening reading", date = today, scheduledTime = "19:30", estimatedDurationMinutes = 40, inTimeline = true),
            TimeBlockTask(id = "skip_1", title = "Skipped meeting", date = today, scheduledTime = "16:00", estimatedDurationMinutes = 30, inTimeline = true, status = "skipped"),
            TimeBlockTask(id = "pool_1", title = "Future brainstorm", date = today, scheduledTime = "", estimatedDurationMinutes = 25, inTimeline = false)
        )

        val timeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(
            tasks = blocks,
            selectedDate = today,
            todayStr = today,
            nowMinutes = now1015,
            lowEnergyMode = false
        )

        assertEquals("active_1", timeline.focalBlock?.block?.id)
        assertEquals("next_1", timeline.upNextAfterFocal?.block?.id)
        assertEquals(1, timeline.recoveryBlocks.size)
        assertEquals("missed_1", timeline.recoveryBlocks.first().block.id)

        // Periods: Morning (missed_1, active_1), Afternoon (next_1), Evening (eve_1)
        assertEquals(listOf(DayPeriodKey.MORNING, DayPeriodKey.AFTERNOON, DayPeriodKey.EVENING), timeline.timelinePeriods.map { it.key })

        // Gap before 13:00 after 11:00 should be 120 minutes starting at 11:00
        val afternoonFirst = timeline.timelinePeriods.first { it.key == DayPeriodKey.AFTERNOON }.entries.first()
        assertEquals(120, afternoonFirst.gapBeforeMinutes)
        assertEquals("11:00", afternoonFirst.gapStartTime)

        assertEquals(1, timeline.unscheduledBlocks.size)
        assertEquals(2, timeline.archiveBlocks.size) // done_1 + skip_1
        assertEquals(2, timeline.counts.scheduled) // next_1 + eve_1
        assertEquals(1, timeline.counts.active)
        assertEquals(1, timeline.counts.missed)
        assertEquals(1, timeline.counts.completed)
        assertEquals(1, timeline.counts.skipped)
        assertEquals(1, timeline.counts.unscheduled)
    }

    @Test
    fun nextFreeSlotRespectsNowAndSkipsSkippedBlocksAndValidationCatchesErrors() {
        assertNotNull(TimeBlockLifecycleEngine.validateTimeBlockDraft("  ", true, "09:00", 30))
        assertNotNull(TimeBlockLifecycleEngine.validateTimeBlockDraft("Read", true, "25:99", 30))
        assertNotNull(TimeBlockLifecycleEngine.validateTimeBlockDraft("Read", true, "09:00", 2))
        assertNull(TimeBlockLifecycleEngine.validateTimeBlockDraft("Read", true, "09:00", 25))
        assertNull(TimeBlockLifecycleEngine.validateTimeBlockDraft("Read backlog", false, "", 25))

        val existing = listOf(
            TimeBlockTask(id = "busy_now", title = "Call", date = today, scheduledTime = "10:00", plannedEndTime = "10:45", estimatedDurationMinutes = 45, inTimeline = true),
            TimeBlockTask(id = "skipped_free", title = "Skipped", date = today, scheduledTime = "10:45", plannedEndTime = "11:30", estimatedDurationMinutes = 45, inTimeline = true, status = "skipped")
        )
        // At 10:15, busy_now blocks until 10:45; skipped_free should NOT block 10:45
        val slot = TimeBlockLifecycleEngine.findNextFreeTimeSlot(
            tasks = existing,
            selectedDate = today,
            durationMinutes = 30,
            todayStr = today,
            nowMinutes = now1015
        )
        assertNotNull(slot)
        assertEquals("10:45", slot!!.startTime)
        assertEquals("11:15", slot.endTime)
    }

    @Test
    fun nonCascadingLifecycleAndRescheduleTransitionsPreserveSiblingsAndHistory() {
        val b1 = TimeBlockTask(id = "b1", title = "First block", date = today, scheduledTime = "09:00", plannedEndTime = "09:45", estimatedDurationMinutes = 45, inTimeline = true)
        val b2 = TimeBlockTask(id = "b2", title = "Sibling block", date = today, scheduledTime = "13:00", plannedEndTime = "14:00", estimatedDurationMinutes = 60, inTimeline = true)

        val quick = TimeBlockLifecycleEngine.createTimeBlockTask(
            existingTasks = listOf(b1, b2),
            input = QuickCreateBlockInput(
                title = "Quick note",
                date = today,
                durationMinutes = 15,
                placement = QuickPlacement.NOW,
                energy = "low"
            ),
            todayStr = today,
            nowMinutes = now1015,
            nowMs = 1700000000000L
        )
        assertEquals(3, quick.tasks.size)
        assertEquals("10:15", quick.created.scheduledTime)
        assertEquals("inProgress", quick.created.status)
        assertEquals("low", TimeBlockLifecycleEngine.energyFromTags(quick.created.tags))

        val started = TimeBlockLifecycleEngine.startTimeBlock(quick.tasks, "b1", nowTimeStr = "10:15", todayStr = today)
        assertEquals("inProgress", started.first { it.id == "b1" }.status)

        val paused = TimeBlockLifecycleEngine.pauseTimeBlock(started, "b1")
        assertEquals("paused", paused.first { it.id == "b1" }.status)
        assertEquals("13:00", paused.first { it.id == "b2" }.scheduledTime) // sibling untouched

        val resumed = TimeBlockLifecycleEngine.resumeTimeBlock(paused, "b1", nowTimeStr = "10:20", todayStr = today)
        assertEquals("inProgress", resumed.first { it.id == "b1" }.status)

        val completedRes = TimeBlockLifecycleEngine.completeOrReopenTimeBlock(resumed, "b1", "2026-12-01T10:30:00Z")
        assertTrue(completedRes.becameCompleted)
        assertTrue(completedRes.tasks.first { it.id == "b1" }.completed)

        val reopenedRes = TimeBlockLifecycleEngine.completeOrReopenTimeBlock(completedRes.tasks, "b1", "2026-12-01T10:31:00Z")
        assertFalse(reopenedRes.becameCompleted)
        assertFalse(reopenedRes.tasks.first { it.id == "b1" }.completed)

        val skipped = TimeBlockLifecycleEngine.skipTimeBlock(reopenedRes.tasks, "b1")
        assertEquals("skipped", skipped.first { it.id == "b1" }.status)
        assertFalse(skipped.first { it.id == "b1" }.completed)

        val shifted = TimeBlockLifecycleEngine.rescheduleTimeBlock(skipped, "b1", RescheduleTarget.OffsetMinutes(30, todayStr = today))
        assertEquals("09:30", shifted.first { it.id == "b1" }.scheduledTime)
        assertEquals("13:00", shifted.first { it.id == "b2" }.scheduledTime) // strictly non-cascading

        val recovered = TimeBlockLifecycleEngine.rescheduleTimeBlock(shifted, "b1", RescheduleTarget.Recover15m(todayStr = today, nowMinutes = now1015))
        assertEquals(15, recovered.first { it.id == "b1" }.estimatedDurationMinutes)
        assertEquals("10:15", recovered.first { it.id == "b1" }.scheduledTime)

        val toTomorrow = TimeBlockLifecycleEngine.rescheduleTimeBlock(recovered, "b1", RescheduleTarget.Tomorrow(todayStr = today))
        assertEquals("2026-12-02", toTomorrow.first { it.id == "b1" }.date)
        assertEquals("13:00", toTomorrow.first { it.id == "b2" }.scheduledTime)
    }

    @Test
    fun backupRoundTripPreservesLifecycleFieldsAndEnergyTags() {
        val state = AppState(
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "tb_rt",
                    title = "Calm recovery",
                    category = "recovery",
                    estimatedDurationMinutes = 15,
                    scheduledTime = "16:30",
                    plannedEndTime = "16:45",
                    date = today,
                    inTimeline = true,
                    status = "paused",
                    outcome = "interrupted",
                    linkedSystemId = "sys_1",
                    tags = TimeBlockLifecycleEngine.withEnergyTag(listOf("focus"), "low")
                )
            )
        )
        val json = SanctuaryJson.encodeToString(state)
        val decoded = BackupEngine.migrateToLatest(SanctuaryJson.decodeFromString(AppState.serializer(), json))
        val rt = decoded.timeBlocks!!.first { it.id == "tb_rt" }
        assertEquals("paused", rt.status)
        assertEquals("interrupted", rt.outcome)
        assertEquals("sys_1", rt.linkedSystemId)
        assertEquals("low", TimeBlockLifecycleEngine.energyFromTags(rt.tags))
    }
}
