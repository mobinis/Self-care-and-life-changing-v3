package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.CalmRecoveryChoiceId
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.DayPeriodKey
import com.selfcarehero.nativeapp.domain.NowPrimaryActionKind
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingAnalytics
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingMode
import com.selfcarehero.nativeapp.domain.TimeBlockingState
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TimeBlockLifecycleParityTest {

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(
            File("native/app"),
            File("."),
            File("app"),
            File("../app")
        )
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory from working dir=${File("").absolutePath}")
    }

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

    @Test
    fun slice1NormalizeModeMapsLegacyAndCanonicalTabsToNowPlanReview() {
        assertEquals(TimeBlockingMode.NOW, TimeBlockLifecycleEngine.normalizeMode("now"))
        assertEquals(TimeBlockingMode.NOW, TimeBlockLifecycleEngine.normalizeMode("today"))
        assertEquals(TimeBlockingMode.NOW, TimeBlockLifecycleEngine.normalizeMode("  TODAY "))
        assertEquals(TimeBlockingMode.PLAN, TimeBlockLifecycleEngine.normalizeMode("plan"))
        assertEquals(TimeBlockingMode.PLAN, TimeBlockLifecycleEngine.normalizeMode("timeline"))
        assertEquals(TimeBlockingMode.REVIEW, TimeBlockLifecycleEngine.normalizeMode("review"))
        assertEquals(TimeBlockingMode.REVIEW, TimeBlockLifecycleEngine.normalizeMode("week"))
        assertEquals(TimeBlockingMode.NOW, TimeBlockLifecycleEngine.normalizeMode("unknown"))
        assertEquals(TimeBlockingMode.NOW, TimeBlockLifecycleEngine.normalizeMode(null))
    }

    @Test
    fun slice1DeriveNowPrimaryActionEnforcesOneClearPrimaryCta() {
        val activeTask = TimeBlockTask(
            id = "act_1",
            title = "Deep draft",
            date = today,
            scheduledTime = "10:00",
            estimatedDurationMinutes = 45,
            inTimeline = true,
            status = "inProgress"
        )
        val pausedTask = TimeBlockTask(
            id = "pause_1",
            title = "Paused research",
            date = today,
            scheduledTime = "10:00",
            estimatedDurationMinutes = 45,
            inTimeline = true,
            status = "paused"
        )
        val scheduledTask = TimeBlockTask(
            id = "sched_1",
            title = "Afternoon sync",
            date = today,
            scheduledTime = "14:00",
            estimatedDurationMinutes = 30,
            inTimeline = true
        )

        val activeTimeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(listOf(activeTask), today, today, now1015)
        val activeAction = TimeBlockLifecycleEngine.deriveNowPrimaryAction(activeTimeline.focalBlock, hasCategoryFilter = false)
        assertEquals(NowPrimaryActionKind.COMPLETE, activeAction.kind)
        assertEquals("Finish", activeAction.label)
        assertEquals("act_1", activeAction.blockId)

        val pausedEntry = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(listOf(pausedTask), today, today, now1015).recoveryBlocks.first()
        val pausedAction = TimeBlockLifecycleEngine.deriveNowPrimaryAction(pausedEntry, hasCategoryFilter = false)
        assertEquals(NowPrimaryActionKind.RESUME, pausedAction.kind)
        assertEquals("Resume", pausedAction.label)
        assertEquals("pause_1", pausedAction.blockId)

        val schedTimeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(listOf(scheduledTask), today, today, now1015)
        val schedAction = TimeBlockLifecycleEngine.deriveNowPrimaryAction(schedTimeline.focalBlock, hasCategoryFilter = false)
        assertEquals(NowPrimaryActionKind.START, schedAction.kind)
        assertEquals("Start", schedAction.label)
        assertEquals("sched_1", schedAction.blockId)

        val emptyFiltered = TimeBlockLifecycleEngine.deriveNowPrimaryAction(null, hasCategoryFilter = true)
        assertEquals(NowPrimaryActionKind.CLEAR_FILTER, emptyFiltered.kind)
        assertNull(emptyFiltered.blockId)

        val emptyOpen = TimeBlockLifecycleEngine.deriveNowPrimaryAction(null, hasCategoryFilter = false)
        assertEquals(NowPrimaryActionKind.SCHEDULE_FIRST, emptyOpen.kind)
        assertNull(emptyOpen.blockId)
    }

    @Test
    fun slice1ComputePlannedVsElapsedAndCalmRecoveryChoices() {
        val scheduled = TimeBlockTask(
            id = "tb_sched",
            title = "Write spec",
            date = today,
            scheduledTime = "14:00",
            estimatedDurationMinutes = 45,
            inTimeline = true
        )
        val schedSummary = TimeBlockLifecycleEngine.computePlannedVsElapsed(scheduled, now1015, isToday = true)
        assertEquals(0, schedSummary.elapsedMinutes)
        assertEquals(45, schedSummary.plannedMinutes)
        assertEquals(45, schedSummary.remainingMinutes)
        assertEquals("0m elapsed · 45m planned", schedSummary.displayLabel)

        val active = TimeBlockTask(
            id = "tb_act",
            title = "Focus block",
            date = today,
            scheduledTime = "10:00",
            estimatedDurationMinutes = 60,
            inTimeline = true,
            status = "inProgress",
            actualStartTime = "10:00"
        )
        val activeSummary = TimeBlockLifecycleEngine.computePlannedVsElapsed(active, now1015, isToday = true)
        assertEquals(15, activeSummary.elapsedMinutes)
        assertEquals(60, activeSummary.plannedMinutes)
        assertEquals(45, activeSummary.remainingMinutes)
        assertEquals("15m elapsed · 60m planned", activeSummary.displayLabel)

        val completed = TimeBlockTask(
            id = "tb_done",
            title = "Done block",
            date = today,
            scheduledTime = "08:00",
            estimatedDurationMinutes = 30,
            actualDurationMinutes = 25,
            inTimeline = true,
            completed = true,
            outcome = "completed"
        )
        val doneSummary = TimeBlockLifecycleEngine.computePlannedVsElapsed(completed, now1015, isToday = true)
        assertEquals(25, doneSummary.elapsedMinutes)
        assertEquals(30, doneSummary.plannedMinutes)

        val missedChoices = TimeBlockLifecycleEngine.calmRecoveryChoices(isPaused = false)
        assertEquals(
            listOf(CalmRecoveryChoiceId.RECOVER_15M, CalmRecoveryChoiceId.NEXT_FREE, CalmRecoveryChoiceId.SKIP),
            missedChoices.map { it.id }
        )
        assertEquals(listOf("Recover 15m", "Move slot", "Let go"), missedChoices.map { it.label })

        val pausedChoices = TimeBlockLifecycleEngine.calmRecoveryChoices(isPaused = true)
        assertEquals(listOf("Resume", "Move slot", "Let go"), pausedChoices.map { it.label })
    }

    @Test
    fun slice1EmptyCompletedMissedActiveAndRecoveryTimelineStatesAreDeterministic() {
        // 1. Empty state
        val emptyTimeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(emptyList(), today, today, now1015)
        assertNull(emptyTimeline.focalBlock)
        assertTrue(emptyTimeline.recoveryBlocks.isEmpty())
        assertEquals(0, emptyTimeline.counts.completed)
        assertEquals(0, emptyTimeline.counts.totalActionable)

        // 2. Completed day state
        val doneOnly = listOf(
            TimeBlockTask(id = "d1", title = "Walk", date = today, scheduledTime = "08:00", estimatedDurationMinutes = 20, inTimeline = true, completed = true)
        )
        val completedTimeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(doneOnly, today, today, now1015)
        assertNull(completedTimeline.focalBlock)
        assertTrue(completedTimeline.recoveryBlocks.isEmpty())
        assertEquals(1, completedTimeline.counts.completed)

        // 3. Missed & paused recovery state without active focal block
        val missedOnly = listOf(
            TimeBlockTask(id = "m1", title = "Missed task", date = today, scheduledTime = "08:00", estimatedDurationMinutes = 30, inTimeline = true),
            TimeBlockTask(id = "p1", title = "Paused task", date = today, scheduledTime = "13:00", estimatedDurationMinutes = 30, inTimeline = true, status = "paused")
        )
        val recoveryTimeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(missedOnly, today, today, now1015)
        assertEquals(2, recoveryTimeline.recoveryBlocks.size)
        assertTrue(recoveryTimeline.recoveryBlocks.any { it.derived.canonicalState == CanonicalBlockState.MISSED })
        assertTrue(recoveryTimeline.recoveryBlocks.any { it.derived.isPaused })
    }

    @Test
    fun slice1UiContractsEnforceNowPlanReviewCalmAmberMissedAndSingleCta() {
        val screenFile = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingScreen.kt")
        val reviewAndWeekFile = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingReviewAndWeek.kt")
        val unifiedHorizonFile = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingUnifiedAndHorizon.kt")
        assertTrue(screenFile.exists())
        assertTrue(reviewAndWeekFile.exists())
        assertTrue(unifiedHorizonFile.exists())

        val screenSrc = screenFile.readText()
        val rwSrc = reviewAndWeekFile.readText()
        val uhSrc = unifiedHorizonFile.readText()

        // Current Almanac architecture: Today, Week, Month, Inbox, and Review.
        assertTrue(screenSrc.contains("AlmanacTab.TODAY"))
        assertTrue(screenSrc.contains("AlmanacTab.WEEK"))
        assertTrue(screenSrc.contains("AlmanacTab.MONTH"))
        assertTrue(screenSrc.contains("AlmanacTab.INBOX"))
        assertTrue(screenSrc.contains("AlmanacTab.REVIEW"))
        assertTrue(screenSrc.contains("AlmanacBottomTabBar("))
        assertTrue(screenSrc.contains("AlmanacTodayTabContent("))
        assertTrue(screenSrc.contains("AlmanacWeekTabContent("))
        assertTrue(screenSrc.contains("AlmanacMonthTabContent("))
        assertTrue(screenSrc.contains("AlmanacInboxTabContent("))
        assertTrue(screenSrc.contains("TimeBlockingReviewTabSection("))

        // Planning and review surfaces remain split into focused, composable sections.
        assertTrue(rwSrc.contains("fun TimeBlockingReviewTabSection("))
        assertTrue(rwSrc.contains("Day Summary"))
        assertTrue(rwSrc.contains("Week & 28-Day Patterns"))
        assertTrue(uhSrc.contains("Next best step"))
        assertTrue(uhSrc.contains("Low energy"))
        assertTrue(uhSrc.contains("Quick add"))
        assertTrue(uhSrc.contains("Log past time"))
        assertTrue(uhSrc.contains("Plan your day"))
        assertTrue(uhSrc.contains("Find open time"))
        assertTrue(uhSrc.contains("Flexible"))
        assertTrue(uhSrc.contains("Open time"))

        val almanacViews = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingAlmanacViews.kt").readText()
        assertTrue(almanacViews.contains("Role.Tab"))
        assertTrue(almanacViews.contains("heightIn(min = 54.dp)"))

        // Missed/paused block styling must use calm warm amber (CairnStatusWarn) rather than punitive CairnTimeAlertRed
        val canonicalPillBlock = rwSrc.substringAfter("fun CanonicalStatePill(").substringBefore("private fun HierarchicalTimelineBlockCard(")
        assertTrue(canonicalPillBlock.contains("CairnStatusWarn"))
        assertFalse(canonicalPillBlock.contains("CairnTimeAlertRed"))

        val blockCardHeader = rwSrc.substringAfter("private fun HierarchicalTimelineBlockCard(").substringBefore("CanonicalStatePill(derived = derived)")
        assertTrue(blockCardHeader.contains("CairnStatusWarn"))
        assertFalse(blockCardHeader.contains("CairnTimeAlertRed"))
        assertFalse(uhSrc.contains("CairnTimeAlertRed"))
    }

    @Test
    fun slice2PastTimeLoggingSupportsExactAndApproximateNonDestructiveLinkageEditHistoryAndOrphans() {
        val today = "2026-12-03"
        val plannedBlock = TimeBlockTask(
            id = "tb_planned_1",
            title = "Write Architecture Spec",
            category = "deep-work",
            estimatedDurationMinutes = 60,
            scheduledTime = "09:00",
            plannedEndTime = "10:00",
            date = today,
            inTimeline = true,
            notes = "Original block note"
        )
        val originalCopy = plannedBlock.copy()

        // 1. Approximate past log with no fake 09:00/12:00 timestamps, non-destructively linked to planned block
        val approxDraft = TimeBlockLifecycleEngine.PastTimeLogDraft(
            date = today,
            title = "Drafted Architecture Spec (interrupted)",
            category = "deep-work",
            timePrecision = "approximate",
            timePeriod = "afternoon",
            durationMinutes = 40,
            origin = "planned",
            linkedBlockId = plannedBlock.id,
            whatWasDone = "Finished core schema & migration section",
            outcome = "partly_done",
            partialCompletionPercent = 65,
            interrupted = true,
            frictionTags = listOf("urgent_request", "context_switch"),
            frictionReason = "Urgent team question",
            nextAdjustment = "Silence chat during afternoon deep blocks"
        )
        assertNull(TimeBlockLifecycleEngine.validatePastTimeLogDraft(approxDraft))

        val (logsAfterCreate, approxLog) = TimeBlockLifecycleEngine.upsertPastTimeLog(
            existingLogs = emptyList(),
            draft = approxDraft,
            plannedTasks = listOf(plannedBlock),
            todayStr = today,
            nowIso = "2026-12-03T16:10:00Z",
            nowMs = 1764778200000L
        )
        assertEquals("", approxLog.startTime)
        assertEquals("", approxLog.endTime)
        assertEquals("approximate", approxLog.timePrecision)
        assertEquals("afternoon", approxLog.timePeriod)
        assertEquals("~Afternoon (~40m)", TimeBlockLifecycleEngine.formatPastTimeWindowLabel(approxLog))
        assertEquals(65, approxLog.partialCompletionPercent)
        assertEquals(false, approxLog.hasConflictWithPlanned)
        assertEquals(originalCopy, plannedBlock) // strict immutability

        // Approximate log must NOT invent 09:00 or overlap planned blocks, yet counts toward daily total
        assertFalse(
            TimeBlockingEngine.checkUnplannedTimeOverlap(
                date = today,
                startTime = approxLog.startTime,
                endTime = approxLog.endTime,
                durationMinutes = approxLog.durationMinutes,
                plannedTasks = listOf(plannedBlock)
            ).hasOverlap
        )
        assertNull(TimeBlockingAnalytics.resolveLogIntervalOrNull(approxLog))

        val tbState = TimeBlockingState(tasks = listOf(plannedBlock), unplannedTimeLogs = logsAfterCreate)
        val dayOverview = TimeBlockingAnalytics.computeDayTimeSpentOverview(tbState, today)
        assertEquals(40, dayOverview.unplannedMinutesRaw)
        assertEquals(40, dayOverview.unplannedMinutesDeduplicated)
        assertEquals(40, dayOverview.totalMinutesSpent)

        val segments = TimeBlockingAnalytics.buildDayAllocationSegments(tbState, today)
        assertFalse(segments.any { it.kind == "unplanned" }) // no fake pinned block on 24h bar

        // 2. Edit appends audit entry & updatedAt while preserving createdAt
        val editDraft = approxDraft.copy(
            existingLogId = approxLog.id,
            durationMinutes = 55,
            outcome = "overran"
        )
        val (logsAfterEdit, editedLog) = TimeBlockLifecycleEngine.upsertPastTimeLog(
            existingLogs = logsAfterCreate,
            draft = editDraft,
            plannedTasks = listOf(plannedBlock),
            todayStr = today,
            nowIso = "2026-12-03T18:00:00Z",
            nowMs = 1764784800000L
        )
        assertEquals(1, logsAfterEdit.size)
        assertEquals("2026-12-03T16:10:00Z", editedLog.createdAt)
        assertEquals("2026-12-03T18:00:00Z", editedLog.updatedAt)
        assertEquals(1, editedLog.editHistory?.size)
        assertTrue(editedLog.editHistory!!.first().summary.contains("40m"))

        // 3. Orphan resolution preserves history calmly when linked item is deleted
        val linkLive = TimeBlockLifecycleEngine.resolvePastTimeLinkStatus(editedLog, listOf(plannedBlock))
        assertFalse(linkLive.isOrphaned)
        assertTrue(linkLive.displayLabel.contains("Write Architecture Spec"))

        val linkOrphaned = TimeBlockLifecycleEngine.resolvePastTimeLinkStatus(editedLog, emptyList())
        assertTrue(linkOrphaned.isOrphaned)
        assertEquals("Original item removed", linkOrphaned.displayLabel)

        // 4. Validation catches invalid exact HH:mm and end <= start cleanly
        assertNotNull(
            TimeBlockLifecycleEngine.validatePastTimeLogDraft(
                approxDraft.copy(timePrecision = "exact", startTime = "invalid", endTime = "10:00")
            )
        )
        assertNotNull(
            TimeBlockLifecycleEngine.validatePastTimeLogDraft(
                approxDraft.copy(timePrecision = "exact", startTime = "15:00", endTime = "14:00")
            )
        )

        // 5. Slice 2 UI & ViewModel wiring checks
        val modalsSrc = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingModals.kt").readText()
        val rwSrc = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingReviewAndWeek.kt").readText()
        val screenSrc = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingScreen.kt").readText()
        assertTrue(modalsSrc.contains("Approximate window"))
        assertTrue(modalsSrc.contains("Original item removed"))
        assertTrue(rwSrc.contains("formatPastTimeWindowLabel"))
        assertTrue(rwSrc.contains("resolvePastTimeLinkStatus"))
        assertTrue(screenSrc.contains("savePastTimeLog"))
    }

    @Test
    fun splitTimeBlockAndBufferProjectionAndCopyDayPlanMaintainParityContracts() {
        val original = TimeBlockTask(
            id = "tb_split_src",
            title = "Deep Architecture",
            category = "deep-work",
            estimatedDurationMinutes = 60,
            scheduledTime = "09:00",
            plannedEndTime = "10:00",
            date = today,
            inTimeline = true,
            bufferMinutes = 15,
            hardAlarmEnabled = true
        )
        val sibling = TimeBlockTask(
            id = "tb_sib",
            title = "Team Sync",
            category = "admin",
            estimatedDurationMinutes = 30,
            scheduledTime = "13:00",
            plannedEndTime = "13:30",
            date = today,
            inTimeline = true
        )
        val shortBlock = TimeBlockTask(
            id = "tb_short",
            title = "Micro check",
            category = "admin",
            estimatedDurationMinutes = 5,
            scheduledTime = "15:00",
            plannedEndTime = "15:05",
            date = today,
            inTimeline = true
        )

        // Short (<10m) block should remain unsplit
        val unsplit = TimeBlockLifecycleEngine.splitTimeBlock(listOf(original, sibling, shortBlock), "tb_short", 1700000000000L)
        assertEquals(3, unsplit.size)

        // 60m block splits cleanly into two non-overlapping 30m halves with buffer kept at the tail
        val splitResult = TimeBlockLifecycleEngine.splitTimeBlock(listOf(original, sibling), "tb_split_src", 1700000000000L)
        assertEquals(3, splitResult.size)
        val part1 = splitResult.first { it.id == "tb_split_src" }
        val part2 = splitResult.first { it.id != "tb_split_src" && it.id.contains("_split_") }
        val untouched = splitResult.first { it.id == "tb_sib" }
        assertEquals("Deep Architecture (Part 1)", part1.title)
        assertEquals("09:00", part1.scheduledTime)
        assertEquals("09:30", part1.plannedEndTime)
        assertEquals(30, part1.estimatedDurationMinutes)
        assertNull(part1.bufferMinutes)
        assertEquals("Deep Architecture (Part 2)", part2.title)
        assertEquals("09:30", part2.scheduledTime)
        assertEquals("10:00", part2.plannedEndTime)
        assertEquals(30, part2.estimatedDurationMinutes)
        assertEquals(15, part2.bufferMinutes)
        assertEquals("13:00", untouched.scheduledTime)

        // Multi-day copyDayPlan skips exact duplicates cleanly
        val nextDay = "2026-12-03"
        val (copiedOnce, added1) = TimeBlockLifecycleEngine.copyDayPlan(splitResult, today, nextDay, nowMs = 1700000001000L)
        assertEquals(3, added1)
        val (_, added2) = TimeBlockLifecycleEngine.copyDayPlan(copiedOnce, today, nextDay, nowMs = 1700000002000L)
        assertEquals(0, added2)

        // UI checks: Horizon indicators, Copy day plan, and preserved wave/dial & full-day grid
        val waveDialSrc = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingWaveAndDial.kt").readText()
        val screenSrc = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingScreen.kt").readText()
        val uhSrc = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingUnifiedAndHorizon.kt").readText()
        assertTrue(waveDialSrc.contains("Buffer Cushion"))
        assertTrue(waveDialSrc.contains("onSplitBlock"))
        assertTrue(waveDialSrc.contains("Find Open Time"))
        assertTrue(uhSrc.contains("\"Morning\""))
        assertTrue(uhSrc.contains("\"Afternoon\""))
        assertTrue(uhSrc.contains("\"Evening\""))
        assertTrue(uhSrc.contains("onCopyDayPlan"))
        assertTrue(uhSrc.contains("Find open time"))
        assertTrue(screenSrc.contains("AlmanacTodayTabContent("))
        assertTrue(screenSrc.contains("AlmanacWeekTabContent("))
        assertFalse(screenSrc.contains("GOOGLE-STYLE HOURLY GRID"))
    }
}
