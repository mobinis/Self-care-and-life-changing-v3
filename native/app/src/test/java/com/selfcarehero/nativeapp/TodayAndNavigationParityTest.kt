package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BottomNavGroupId
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.NavDestinationRecord
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.SystemActionLevel
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.domain.TodayScheduleStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayAndNavigationParityTest {

    private val today = "2026-12-01"
    private val now1015 = 10 * 60 + 15 // 10:15
    private val nowMs = 1796148900000L

    @Test
    fun resolveRouteMetaCoversAllEightRoutesAndTwelveGrowthHubs() {
        val routes = listOf(
            "today" to "Cairn",
            "plan" to "Plan",
            "timeblocking" to "Time Blocking",
            "vault" to "Vault",
            "insights" to "Insights",
            "reflect" to "Reflect & Journal",
            "urge" to "Urge Surfing",
            "reminders" to "Alarms & Reminders",
            "settings" to "Settings"
        )
        routes.forEach { (routeId, expectedTitle) ->
            val meta = TodayNavigationEngine.resolveRouteMeta(routeId)
            assertEquals("Unexpected title for $routeId", expectedTitle, meta.title)
            assertTrue("Subtitle missing for $routeId", meta.subtitle.isNotBlank())
        }

        val hubs = listOf(
            "domains" to "Domains & Skills",
            "systems" to "Life Systems",
            "things_learned" to "Things I Learned",
            "roadmap" to "Roadmap",
            "mindmap" to "Mind Map",
            "body" to "Calisthenics & Body",
            "studio" to "Transformation Studio",
            "lab" to "Progression Lab",
            "recall" to "Feynman Recall",
            "library" to "Library",
            "exploration" to "Explorations",
            "compounding" to "Compounding",
            "virtues" to "Franklin Virtues",
            "life_atlas" to "Life Atlas"
        )
        assertEquals(14, hubs.size)
        hubs.forEach { (hubId, expectedTitle) ->
            val meta = TodayNavigationEngine.resolveRouteMeta("growth", hubId)
            val resolvedTitle = if (hubId == "domains") "Whole-Life Domains" else expectedTitle
            assertEquals("Unexpected title for growth:$hubId", resolvedTitle, meta.title)
            assertTrue("Subtitle missing for growth:$hubId", meta.subtitle.isNotBlank())
        }
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveRouteMeta("growth", "systems").navGroup)
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveRouteMeta("growth", "roadmap").navGroup)
        assertEquals(BottomNavGroupId.LEARN, TodayNavigationEngine.resolveRouteMeta("growth", "recall").navGroup)
        assertEquals(BottomNavGroupId.LEARN, TodayNavigationEngine.resolveRouteMeta("growth", "library").navGroup)
        assertEquals(BottomNavGroupId.LEARN, TodayNavigationEngine.resolveRouteMeta("growth", "mindmap").navGroup)
        assertEquals(BottomNavGroupId.LEARN, TodayNavigationEngine.resolveRouteMeta("growth", "things_learned").navGroup)
        assertEquals(BottomNavGroupId.YOU, TodayNavigationEngine.resolveRouteMeta("growth", "domains").navGroup)
        assertEquals(BottomNavGroupId.YOU, TodayNavigationEngine.resolveRouteMeta("growth", "body").navGroup)
        assertEquals(BottomNavGroupId.YOU, TodayNavigationEngine.resolveRouteMeta("growth", "life_atlas").navGroup)
    }

    @Test
    fun bottomNavGroupReturnsNullForSettingsAndRemindersSoNoTabFalselyHighlights() {
        assertEquals(BottomNavGroupId.TODAY, TodayNavigationEngine.resolveBottomNavGroup("today"))
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveBottomNavGroup("plan"))
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveBottomNavGroup("timeblocking"))
        assertEquals(BottomNavGroupId.LEARN, TodayNavigationEngine.resolveBottomNavGroup("learn"))
        assertEquals(BottomNavGroupId.LEARN, TodayNavigationEngine.resolveBottomNavGroup("growth"))
        assertEquals(BottomNavGroupId.VAULT, TodayNavigationEngine.resolveBottomNavGroup("vault"))
        assertEquals(BottomNavGroupId.YOU, TodayNavigationEngine.resolveBottomNavGroup("reflect"))
        assertEquals(BottomNavGroupId.YOU, TodayNavigationEngine.resolveBottomNavGroup("you"))
        assertEquals(BottomNavGroupId.YOU, TodayNavigationEngine.resolveBottomNavGroup("insights"))
        assertEquals(BottomNavGroupId.TODAY, TodayNavigationEngine.resolveBottomNavGroup("urge"))

        assertNull(TodayNavigationEngine.resolveBottomNavGroup("settings"))
        assertNull(TodayNavigationEngine.resolveBottomNavGroup("reminders"))
    }

    @Test
    fun backHistorySupportsMultiStepTraversalDedupBoundAndSaveableSerialization() {
        var current = NavDestinationRecord("today")
        var history = emptyList<NavDestinationRecord>()

        fun go(route: String, hub: String? = null) {
            val next = TodayNavigationEngine.normalizeDestination(route, hub)
            history = TodayNavigationEngine.pushNavHistory(history, current, next)
            current = next
        }

        go("growth", "domains")
        go("growth", "domains") // duplicate no-op
        go("growth", "recall")
        go("settings")

        assertEquals(
            listOf(
                NavDestinationRecord("today", null),
                NavDestinationRecord("growth", "domains"),
                NavDestinationRecord("growth", "recall")
            ),
            history
        )
        assertEquals(
            "Back to Feynman Recall",
            TodayNavigationEngine.getBackButtonLabel(
                TodayNavigationEngine.resolveBackDestination(history, current).target
            )
        )

        // Round-trip saveable serialization (survives configuration change & process death)
        val raw = TodayNavigationEngine.serializeNavHistory(history)
        val restored = TodayNavigationEngine.deserializeNavHistory(raw)
        assertEquals(history, restored)

        val step1 = TodayNavigationEngine.resolveBackDestination(restored, current)
        assertFalse(step1.shouldExitApp)
        assertEquals(NavDestinationRecord("growth", "recall"), step1.target)
        assertEquals(2, step1.nextHistory.size)

        val step2 = TodayNavigationEngine.resolveBackDestination(step1.nextHistory, step1.target!!)
        assertFalse(step2.shouldExitApp)
        assertEquals(NavDestinationRecord("growth", "domains"), step2.target)
        assertEquals(1, step2.nextHistory.size)

        val step3 = TodayNavigationEngine.resolveBackDestination(step2.nextHistory, step2.target!!)
        assertFalse(step3.shouldExitApp)
        assertEquals(NavDestinationRecord("today", null), step3.target)
        assertTrue(step3.nextHistory.isEmpty())

        val onToday = TodayNavigationEngine.resolveBackDestination(step3.nextHistory, step3.target!!)
        assertTrue(onToday.shouldExitApp)
        assertNull(onToday.target)

        // Visiting Today explicitly clears accumulated history
        val seeded = listOf(NavDestinationRecord("growth", "recall"))
        val cleared = TodayNavigationEngine.pushNavHistory(
            seeded,
            NavDestinationRecord("settings"),
            NavDestinationRecord("today")
        )
        assertTrue(cleared.isEmpty())

        // History is bounded to MAX_NAV_HISTORY = 16
        var longHistory = emptyList<NavDestinationRecord>()
        var prev = NavDestinationRecord("today")
        for (i in 1..25) {
            val next = if (i % 2 == 0) NavDestinationRecord("insights") else NavDestinationRecord("reflect")
            longHistory = TodayNavigationEngine.pushNavHistory(longHistory, prev, next)
            prev = next
        }
        assertTrue(longHistory.size <= 16)

        // Empty-history deterministic fallbacks
        val urgeBack = TodayNavigationEngine.resolveBackDestination(emptyList(), NavDestinationRecord("urge"))
        assertEquals(NavDestinationRecord("today"), urgeBack.target)
        assertEquals("Back to Home", TodayNavigationEngine.getBackButtonLabel(urgeBack.target))

        val settingsBack = TodayNavigationEngine.resolveBackDestination(emptyList(), NavDestinationRecord("settings"))
        assertEquals(NavDestinationRecord("you"), settingsBack.target)
        assertEquals("Back to You", TodayNavigationEngine.getBackButtonLabel(settingsBack.target))

        val tbBack = TodayNavigationEngine.resolveBackDestination(emptyList(), NavDestinationRecord("timeblocking"))
        assertEquals(NavDestinationRecord("plan"), tbBack.target)
        assertEquals("Back to Plan", TodayNavigationEngine.getBackButtonLabel(tbBack.target))

        val planBack = TodayNavigationEngine.resolveBackDestination(emptyList(), NavDestinationRecord("plan"))
        assertEquals(NavDestinationRecord("today"), planBack.target)
        assertEquals("Back to Home", TodayNavigationEngine.getBackButtonLabel(planBack.target))
    }

    @Test
    fun buildsAllSixTodayScheduleStatusesWithoutDuplicatingBlocksAcrossBuckets() {
        // 1. EMPTY
        val emptyCmd = TodayNavigationEngine.buildTodayCommandCenterState(
            state = AppState(),
            todayStr = today,
            nowMinutes = now1015,
            nowMs = nowMs
        )
        assertEquals(TodayScheduleStatus.EMPTY, emptyCmd.scheduleStatus)
        assertNull(emptyCmd.nowBlock)
        assertNull(emptyCmd.nextBlock)
        assertTrue(emptyCmd.plannedBlocks.isEmpty())

        // 2. ACTIVE (plus UPCOMING, RECOVERY, UNSCHEDULED, COMPLETED, SKIPPED)
        val activeState = AppState(
            timeBlocks = listOf(
                TimeBlockTask(id = "tb_done", title = "Morning meditation", date = today, scheduledTime = "07:00", estimatedDurationMinutes = 15, inTimeline = true, completed = true, outcome = "completed"),
                TimeBlockTask(id = "tb_skip", title = "Skipped errands", date = today, scheduledTime = "07:30", estimatedDurationMinutes = 15, inTimeline = true, status = "skipped", outcome = "skipped"),
                TimeBlockTask(id = "tb_missed", title = "Missed standup prep", date = today, scheduledTime = "08:00", estimatedDurationMinutes = 30, inTimeline = true),
                TimeBlockTask(id = "tb_now", title = "Deep architecture block", date = today, scheduledTime = "10:00", estimatedDurationMinutes = 60, inTimeline = true),
                TimeBlockTask(id = "tb_next", title = "Midday review", date = today, scheduledTime = "13:00", estimatedDurationMinutes = 30, inTimeline = true),
                TimeBlockTask(id = "tb_later", title = "Evening wrap-up", date = today, scheduledTime = "19:00", estimatedDurationMinutes = 30, inTimeline = true),
                TimeBlockTask(id = "tb_pool", title = "Backlog research", date = today, scheduledTime = "", estimatedDurationMinutes = 25, inTimeline = false)
            ),
            systems = listOf(
                LifeSystem(
                    id = "sys_1",
                    name = "Deep Engineering System",
                    status = "active",
                    minimum = SystemActionLevel(level = "minimum", title = "10m draft")
                )
            ),
            learnedItems = listOf(
                LearnedItem(id = "li_1", title = "Spaced Retrieval", nextReviewDate = "2026-11-30")
            ),
            jr = listOf(JournalEntry(id = "j_1", d = today, m = 4, t = "Steady morning.")),
            nodes = listOf(
                NodeItem(id = "pillar_1", p = "0", n = "Build"),
                NodeItem(id = "hab_1", p = "pillar_1", n = "Hydrate", k = "check")
            )
        )
        val activeCmd = TodayNavigationEngine.buildTodayCommandCenterState(
            state = activeState,
            todayStr = today,
            nowMinutes = now1015,
            nowMs = nowMs,
            activeAlertsCount = 2
        )
        assertEquals(TodayScheduleStatus.ACTIVE, activeCmd.scheduleStatus)
        assertEquals("tb_now", activeCmd.nowBlock?.block?.id)
        assertEquals("tb_next", activeCmd.nextBlock?.block?.id)
        assertEquals(listOf("tb_later"), activeCmd.plannedBlocks.map { it.block.id })
        assertEquals(listOf("tb_missed"), activeCmd.recoveryBlocks.map { it.block.id })
        assertEquals(listOf("tb_pool"), activeCmd.unscheduledBlocks.map { it.block.id })
        assertEquals(listOf("tb_done"), activeCmd.completedBlocks.map { it.block.id })
        assertEquals(1, activeCmd.skippedBlocksCount)
        assertEquals(1, activeCmd.quickStats.activeSystems)
        assertEquals(1, activeCmd.quickStats.journalTodayCount)
        assertEquals(2, activeCmd.quickStats.pendingAlerts)
        assertTrue(activeCmd.dueRecallCount >= 1)

        // Ensure zero overlap between nowBlock, nextBlock, plannedBlocks, completedBlocks
        val bucketIds = listOfNotNull(activeCmd.nowBlock?.block?.id, activeCmd.nextBlock?.block?.id) +
            activeCmd.plannedBlocks.map { it.block.id } +
            activeCmd.completedBlocks.map { it.block.id }
        assertEquals(bucketIds.size, bucketIds.toSet().size)

        // 3. UPCOMING
        val upcomingCmd = TodayNavigationEngine.buildTodayCommandCenterState(
            state = AppState(
                timeBlocks = listOf(
                    TimeBlockTask(id = "u_1", title = "Afternoon walk", date = today, scheduledTime = "14:00", estimatedDurationMinutes = 30, inTimeline = true),
                    TimeBlockTask(id = "u_2", title = "Night journal", date = today, scheduledTime = "20:00", estimatedDurationMinutes = 20, inTimeline = true)
                )
            ),
            todayStr = today,
            nowMinutes = now1015,
            nowMs = nowMs
        )
        assertEquals(TodayScheduleStatus.UPCOMING, upcomingCmd.scheduleStatus)
        assertNull(upcomingCmd.nowBlock)
        assertEquals("u_1", upcomingCmd.nextBlock?.block?.id)
        assertEquals(listOf("u_2"), upcomingCmd.plannedBlocks.map { it.block.id })

        // 4. RECOVERY_ONLY
        val recoveryCmd = TodayNavigationEngine.buildTodayCommandCenterState(
            state = AppState(
                timeBlocks = listOf(
                    TimeBlockTask(id = "r_1", title = "Missed check-in", date = today, scheduledTime = "08:00", estimatedDurationMinutes = 30, inTimeline = true),
                    TimeBlockTask(id = "r_2", title = "Missed reading", date = today, scheduledTime = "09:00", estimatedDurationMinutes = 20, inTimeline = true)
                )
            ),
            todayStr = today,
            nowMinutes = now1015,
            nowMs = nowMs
        )
        assertEquals(TodayScheduleStatus.RECOVERY_ONLY, recoveryCmd.scheduleStatus)
        assertEquals("r_1", recoveryCmd.primaryBlock?.block?.id)
        assertEquals(listOf("r_2"), recoveryCmd.remainingRecoveryBlocks.map { it.block.id })

        // 5. UNSCHEDULED_ONLY
        val unschedCmd = TodayNavigationEngine.buildTodayCommandCenterState(
            state = AppState(
                timeBlocks = listOf(
                    TimeBlockTask(id = "p_1", title = "Unscheduled prep", date = today, scheduledTime = "", estimatedDurationMinutes = 30, inTimeline = false)
                )
            ),
            todayStr = today,
            nowMinutes = now1015,
            nowMs = nowMs
        )
        assertEquals(TodayScheduleStatus.UNSCHEDULED_ONLY, unschedCmd.scheduleStatus)
        assertEquals(1, unschedCmd.unscheduledBlocks.size)

        // 6. ALL_DONE
        val allDoneCmd = TodayNavigationEngine.buildTodayCommandCenterState(
            state = AppState(
                timeBlocks = listOf(
                    TimeBlockTask(id = "d_1", title = "Morning workout", date = today, scheduledTime = "07:00", estimatedDurationMinutes = 30, inTimeline = true, completed = true, outcome = "completed")
                )
            ),
            todayStr = today,
            nowMinutes = now1015,
            nowMs = nowMs
        )
        assertEquals(TodayScheduleStatus.ALL_DONE, allDoneCmd.scheduleStatus)
        assertEquals(1, allDoneCmd.completedBlocks.size)
        assertTrue(allDoneCmd.stateHeadline.contains("All 1 scheduled block completed"))
    }

    @Test
    fun lowEnergyMvdModeCapsHabitsAndCompletingNextBlockMovesItIntoCompletedArchive() {
        val habits = (1..6).map { i ->
            NodeItem(
                id = "h_$i",
                p = "pillar_1",
                n = "Habit $i",
                k = "check",
                importance = if (i <= 2) "critical" else "low"
            )
        }
        val state = AppState(
            lowEnergyMode = false,
            mvdModeEnabled = true,
            lowEnergyEssentialIds = listOf("h_1", "h_2", "h_3", "h_4", "h_5"),
            nodes = listOf(NodeItem(id = "pillar_1", p = "0", n = "Vitality")) + habits,
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "tb_focus",
                    title = "Essential sprint",
                    date = today,
                    scheduledTime = "14:00",
                    estimatedDurationMinutes = 25,
                    inTimeline = true
                )
            )
        )

        val before = TodayNavigationEngine.buildTodayCommandCenterState(
            state = state,
            todayStr = today,
            nowMinutes = now1015,
            nowMs = nowMs
        )
        assertTrue(before.lowEnergyMode)
        assertEquals("Low-Energy Mode", before.stateHeadline)
        assertTrue(before.visibleHabitsCapped.size <= 3)
        assertEquals(TodayScheduleStatus.UPCOMING, before.scheduleStatus)
        assertEquals("tb_focus", before.nextBlock?.block?.id)

        // Simulate tapping Complete on nextBlock using real TimeBlockLifecycleEngine transition
        val completion = TimeBlockLifecycleEngine.completeOrReopenTimeBlock(
            tasks = state.timeBlocks!!,
            blockId = "tb_focus",
            nowIso = "2026-12-01T10:15:00Z"
        )
        assertTrue(completion.becameCompleted)

        val after = TodayNavigationEngine.buildTodayCommandCenterState(
            state = state.copy(timeBlocks = completion.tasks),
            todayStr = today,
            nowMinutes = now1015,
            nowMs = nowMs
        )
        assertEquals(TodayScheduleStatus.ALL_DONE, after.scheduleStatus)
        assertNull(after.nextBlock)
        assertEquals(1, after.completedBlocks.size)
        assertEquals(CanonicalBlockState.COMPLETED, after.completedBlocks.first().derived.canonicalState)
        assertEquals(1, after.quickStats.completedBlocks)
        assertEquals(0, after.quickStats.openBlocks)
    }

    @Test
    fun nextBestStepComputesAccurateRecommendationsAcrossAllFivePhases() {
        // Phase 1: Active Timer
        val activeTimerState = AppState(
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "active_1",
                    title = "Deep Synthesis",
                    date = today,
                    scheduledTime = "10:00",
                    estimatedDurationMinutes = 45,
                    inTimeline = true
                )
            ),
            activeTimeBlockTimer = com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession(
                sessionId = "tm_test_active",
                linkedBlockId = "active_1",
                title = "Deep Synthesis",
                category = "deep-work",
                phase = "work",
                targetWorkSeconds = 45 * 60,
                phaseStartedAtEpochMs = nowMs - (15 * 60 * 1000L),
                startedAtEpochMs = nowMs - (15 * 60 * 1000L)
            )
        )
        val cmdActive = TodayNavigationEngine.buildTodayCommandCenterState(
            state = activeTimerState,
            todayStr = today,
            nowMinutes = now1015,
            nowMs = nowMs
        )
        assertEquals("Deep Synthesis", cmdActive.nextBestStep.targetBlock?.title)
        assertEquals("In Progress", cmdActive.nextBestStep.badge)
        assertEquals("focus", cmdActive.nextBestStep.actionType)
        assertTrue(cmdActive.nextBestStep.reason.isNotBlank())

        // Paused Timer phase resolves to non-punitive resume recommendation
        val pausedTimerState = activeTimerState.copy(
            activeTimeBlockTimer = activeTimerState.activeTimeBlockTimer!!.copy(
                phase = "paused",
                prePausePhase = "work"
            )
        )
        val cmdPaused = TodayNavigationEngine.buildTodayCommandCenterState(
            state = pausedTimerState,
            todayStr = today,
            nowMinutes = now1015,
            nowMs = nowMs
        )
        assertEquals("Deep Synthesis", cmdPaused.nextBestStep.targetBlock?.title)
        assertEquals("Paused", cmdPaused.nextBestStep.badge)
        assertEquals("resume", cmdPaused.nextBestStep.actionType)
        assertTrue(cmdPaused.nextBestStep.reason.isNotBlank())

        // Phase 2: Slip / Overdue Recovery (10:15 now, block scheduled at 08:00–08:30 not completed)
        val overdueState = AppState(
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "overdue_1",
                    title = "Morning Writing",
                    date = today,
                    scheduledTime = "08:00",
                    estimatedDurationMinutes = 30,
                    inTimeline = true,
                    completed = false
                )
            )
        )
        val cmdOverdue = TodayNavigationEngine.buildTodayCommandCenterState(
            state = overdueState,
            todayStr = today,
            nowMinutes = now1015,
            nowMs = nowMs
        )
        assertEquals("overdue_1", cmdOverdue.nextBestStep.targetBlock?.id)
        assertEquals("Recover 15m", cmdOverdue.nextBestStep.badge)
        assertEquals("recover15m", cmdOverdue.nextBestStep.actionType)
        assertTrue(cmdOverdue.nextBestStep.reason.isNotBlank())

        // Phase 3: Upcoming Focus (10:15 now, block scheduled at 10:30–11:00)
        val upcomingState = AppState(
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "upcoming_1",
                    title = "Algorithmic Design",
                    date = today,
                    scheduledTime = "10:30",
                    estimatedDurationMinutes = 30,
                    inTimeline = true,
                    completed = false
                )
            )
        )
        val cmdUpcoming = TodayNavigationEngine.buildTodayCommandCenterState(
            state = upcomingState,
            todayStr = today,
            nowMinutes = now1015,
            nowMs = nowMs
        )
        assertEquals("upcoming_1", cmdUpcoming.nextBestStep.targetBlock?.id)
        assertEquals("Next Best", cmdUpcoming.nextBestStep.badge)
        assertEquals("start", cmdUpcoming.nextBestStep.actionType)
        assertTrue(cmdUpcoming.nextBestStep.reason.isNotBlank())

        // Phase 4: Unscheduled inbox item when timeline is clear
        val unscheduledState = AppState(
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "pool_1",
                    title = "Review Architecture Doc",
                    date = today,
                    inTimeline = false,
                    completed = false
                )
            )
        )
        val cmdUnscheduled = TodayNavigationEngine.buildTodayCommandCenterState(
            state = unscheduledState,
            todayStr = today,
            nowMinutes = now1015,
            nowMs = nowMs
        )
        assertEquals("pool_1", cmdUnscheduled.nextBestStep.targetBlock?.id)
        assertEquals("Unscheduled", cmdUnscheduled.nextBestStep.badge)
        assertEquals("next_slot", cmdUnscheduled.nextBestStep.actionType)
        assertTrue(cmdUnscheduled.nextBestStep.reason.isNotBlank())

        // Phase 5: Day complete
        val completedState = AppState(
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "done_1",
                    title = "Daily Kickoff",
                    date = today,
                    scheduledTime = "09:00",
                    estimatedDurationMinutes = 25,
                    inTimeline = true,
                    completed = true
                )
            )
        )
        val cmdDone = TodayNavigationEngine.buildTodayCommandCenterState(
            state = completedState,
            todayStr = today,
            nowMinutes = now1015,
            nowMs = nowMs
        )
        assertNull(cmdDone.nextBestStep.targetBlock)
        assertEquals("Complete", cmdDone.nextBestStep.badge)
        assertEquals("plan", cmdDone.nextBestStep.actionType)
        assertTrue(cmdDone.nextBestStep.reason.isNotBlank())
    }

    @Test
    fun growthHubOwnerActionsAndBottomNavOverloadCoverAll14Hubs() {
        val grouped = TodayNavigationEngine.listGrowthHubIdsByOwner()
        val allGroupedIds = grouped.values.flatten()
        assertEquals(14, allGroupedIds.size)
        assertEquals(14, allGroupedIds.toSet().size)

        val expectedOwners = mapOf(
            "systems" to BottomNavGroupId.PLAN,
            "roadmap" to BottomNavGroupId.PLAN,
            "recall" to BottomNavGroupId.LEARN,
            "library" to BottomNavGroupId.LEARN,
            "exploration" to BottomNavGroupId.LEARN,
            "things_learned" to BottomNavGroupId.LEARN,
            "mindmap" to BottomNavGroupId.LEARN,
            "life_atlas" to BottomNavGroupId.YOU,
            "domains" to BottomNavGroupId.YOU,
            "body" to BottomNavGroupId.YOU,
            "studio" to BottomNavGroupId.YOU,
            "lab" to BottomNavGroupId.YOU,
            "compounding" to BottomNavGroupId.YOU,
            "virtues" to BottomNavGroupId.YOU
        )
        assertEquals(expectedOwners.keys, allGroupedIds.toSet())

        val seenHints = mutableSetOf<String>()
        expectedOwners.forEach { (hubId, expectedOwner) ->
            val meta = TodayNavigationEngine.resolveGrowthHubMeta(hubId)
            assertTrue("Subtitle/purpose missing for $hubId", meta.subtitle.isNotBlank())
            val ownerAction = TodayNavigationEngine.resolveGrowthHubOwnerAction(hubId)
            assertEquals("Owner group mismatch for $hubId", expectedOwner, ownerAction.navGroup)
            assertTrue("Owner label missing for $hubId", ownerAction.ownerLabel.isNotBlank())
            assertTrue("Action label missing for $hubId", ownerAction.actionLabel.startsWith("Open in "))
            assertTrue("Section hint missing for $hubId", ownerAction.sectionHint.isNotBlank())
            assertTrue("Section hint must be distinct for $hubId: ${ownerAction.sectionHint}", seenHints.add(ownerAction.sectionHint))

            assertEquals(
                "2-arg bottom nav group mismatch for $hubId",
                expectedOwner,
                TodayNavigationEngine.resolveBottomNavGroup("growth", hubId)
            )

            // Back navigation with empty history must land on the canonical owner primary destination
            val back = TodayNavigationEngine.resolveBackDestination(
                history = emptyList(),
                current = NavDestinationRecord("growth", hubId)
            )
            assertFalse(back.shouldExitApp)
            assertEquals(ownerAction.routeId, back.target?.routeId)
        }

        // 1-arg legacy overload stays compatible (returns LEARN for generic growth route)
        assertEquals(BottomNavGroupId.LEARN, TodayNavigationEngine.resolveBottomNavGroup("growth"))
        assertNull(TodayNavigationEngine.resolveBottomNavGroup("settings", "systems"))

        // Serialized history round-trips intact; Vault is a canonical root destination
        val raw = TodayNavigationEngine.serializeNavHistory(
            listOf(
                NavDestinationRecord("learn", null),
                NavDestinationRecord("growth", "library"),
                NavDestinationRecord("vault", null),
                NavDestinationRecord("growth", "life_atlas")
            )
        )
        assertEquals(
            listOf(
                NavDestinationRecord("learn", null),
                NavDestinationRecord("growth", "library"),
                NavDestinationRecord("vault", null),
                NavDestinationRecord("growth", "life_atlas")
            ),
            TodayNavigationEngine.deserializeNavHistory(raw)
        )
    }
}
