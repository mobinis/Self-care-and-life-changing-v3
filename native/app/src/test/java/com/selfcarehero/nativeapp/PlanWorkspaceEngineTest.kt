package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BottomNavGroupId
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.ConnectedTimeBlock
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.FutureChecklistItem
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.GoalMilestone
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.NavDestinationRecord
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.PlanInitiativeKind
import com.selfcarehero.nativeapp.domain.PlanWorkspaceEngine
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.RoadmapStep
import com.selfcarehero.nativeapp.domain.RoutineFlow
import com.selfcarehero.nativeapp.domain.RoutineStep
import com.selfcarehero.nativeapp.domain.SystemActionLevel
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.domain.TransformationCycle
import com.selfcarehero.nativeapp.domain.WeeklyReviewEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying the distinct Plan workspace route, navigation semantics,
 * canonical data reuse, task/time-block synchronization, and honest empty states.
 */
class PlanWorkspaceEngineTest {

    private val today = "2026-12-10"
    private val nowMinutes = 10 * 60 + 30
    private val nowMs = 1_796_900_000_000L

    @Test
    fun planRouteIsDistinctFromTimeBlockingAndLegacyAliasesRemainStable() {
        val planDest = TodayNavigationEngine.normalizeDestination("plan")
        val tbDest = TodayNavigationEngine.normalizeDestination("timeblocking")
        val legacyAlias1 = TodayNavigationEngine.normalizeDestination("timeblock")
        val legacyAlias2 = TodayNavigationEngine.normalizeDestination("time_block")

        assertEquals("plan", planDest.routeId)
        assertEquals("timeblocking", tbDest.routeId)
        assertNotEquals(planDest.routeId, tbDest.routeId)
        assertEquals("timeblocking", legacyAlias1.routeId)
        assertEquals("timeblocking", legacyAlias2.routeId)

        val planMeta = TodayNavigationEngine.resolveRouteMeta("plan")
        val tbMeta = TodayNavigationEngine.resolveRouteMeta("timeblocking")
        assertEquals("Plan", planMeta.title)
        assertEquals("Time Blocking", tbMeta.title)
    }

    @Test
    fun bottomNavHighlightsPlanForBothPlanAndTimeBlocking() {
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveBottomNavGroup("plan"))
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveBottomNavGroup("timeblocking"))
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveBottomNavGroup("timeblock"))
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveBottomNavGroup("time_block"))
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveRouteMeta("growth", "systems").navGroup)
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveRouteMeta("growth", "roadmap").navGroup)
    }

    @Test
    fun backNavigationReturnsPlanFromTimeBlockingAndTodayFromPlan() {
        val fromTbNoHistory = TodayNavigationEngine.resolveBackDestination(
            history = emptyList(),
            current = NavDestinationRecord("timeblocking")
        )
        assertEquals(NavDestinationRecord("plan"), fromTbNoHistory.target)
        assertEquals("Back to Plan", TodayNavigationEngine.getBackButtonLabel(fromTbNoHistory.target))

        val fromPlanNoHistory = TodayNavigationEngine.resolveBackDestination(
            history = emptyList(),
            current = NavDestinationRecord("plan")
        )
        assertEquals(NavDestinationRecord("today"), fromPlanNoHistory.target)
        assertEquals("Back to Home", TodayNavigationEngine.getBackButtonLabel(fromPlanNoHistory.target))

        val history = TodayNavigationEngine.pushNavHistory(
            history = emptyList(),
            from = NavDestinationRecord("today"),
            to = NavDestinationRecord("plan")
        )
        val history2 = TodayNavigationEngine.pushNavHistory(
            history = history,
            from = NavDestinationRecord("plan"),
            to = NavDestinationRecord("timeblocking")
        )
        val serialized = TodayNavigationEngine.serializeNavHistory(history2)
        val restored = TodayNavigationEngine.deserializeNavHistory(serialized)
        assertEquals(history2, restored)

        val step1 = TodayNavigationEngine.resolveBackDestination(restored, NavDestinationRecord("timeblocking"))
        assertEquals(NavDestinationRecord("plan"), step1.target)
        val step2 = TodayNavigationEngine.resolveBackDestination(step1.nextHistory, NavDestinationRecord("plan"))
        assertEquals(NavDestinationRecord("today"), step2.target)
    }

    @Test
    fun goalsDeduplicateLinkedTasksAndRecomputeMilestoneProgress() {
        val t1 = ConnectedTask(id = "t1", title = "Draft outline", goalId = "g1", status = "done", scheduledDate = today)
        val t2 = ConnectedTask(id = "t2", title = "Write chapter", goalId = "g1", status = "todo", scheduledDate = today)
        val goal = ConnectedGoal(
            id = "g1",
            title = "Publish Guide",
            priority = "high",
            targetDate = "2026-12-20",
            taskIds = listOf("t1", "t2"),
            milestones = listOf(
                GoalMilestone(id = "m1", title = "Outline done", isCompleted = true),
                GoalMilestone(id = "m2", title = "Draft done", isCompleted = false)
            )
        )
        val state = AppState(connectedGoals = listOf(goal), connectedTasks = listOf(t1, t2))
        val snap = PlanWorkspaceEngine.buildSnapshot(state, today, nowMinutes)

        assertEquals(1, snap.goals.size)
        val gSummary = snap.goals.first()
        assertEquals(2, gSummary.linkedTasks.size) // no duplicate even though both goalId and taskIds reference t1/t2
        assertEquals(1, gSummary.completedTasksCount)
        assertEquals(1, gSummary.completedMilestonesCount)
        assertEquals(50, gSummary.computedProgressPercent)
        assertEquals("Short-Term", gSummary.horizonLabel)

        val toggled = PlanWorkspaceEngine.toggleGoalMilestone(state, "g1", "m2", nowMs)
        val updatedGoal = toggled.connectedGoals!!.first()
        assertTrue(updatedGoal.milestones.first { it.id == "m2" }.isCompleted)
        assertEquals(75, updatedGoal.progressPercent)
    }

    @Test
    fun tasksPartitionAccuratelyAndCompletionWritesDoneAndSyncsTimeBlocks() {
        val tb = TimeBlockTask(
            id = "tb_task_1",
            title = "Prepare deck",
            date = today,
            scheduledTime = "11:00",
            estimatedDurationMinutes = 30,
            inTimeline = true,
            completed = false,
            outcome = "scheduled",
            status = "scheduled",
            linkedEntityType = "task",
            linkedEntityId = "t_today"
        )
        val cb = ConnectedTimeBlock(
            id = "tb_task_1",
            date = today,
            startTime = "11:00",
            endTime = "11:30",
            isCompleted = false,
            outcome = "scheduled",
            linkedEntityType = "task",
            linkedEntityId = "t_today",
            title = "Prepare deck"
        )
        val state = AppState(
            connectedTasks = listOf(
                ConnectedTask(id = "t_overdue", title = "Tax form", priority = "high", status = "todo", scheduledDate = "2026-12-08"),
                ConnectedTask(id = "t_today", title = "Prepare deck", priority = "critical", status = "todo", scheduledDate = today, timeBlockId = "tb_task_1"),
                ConnectedTask(id = "t_upcoming", title = "Book flight", priority = "low", status = "todo", scheduledDate = "2026-12-15"),
                ConnectedTask(id = "t_unsched", title = "Organize notes", priority = "medium", status = "todo", scheduledDate = null),
                ConnectedTask(id = "t_done", title = "Legacy completed", priority = "low", status = "completed", scheduledDate = today)
            ),
            timeBlocks = listOf(tb),
            connectedTimeBlocks = listOf(cb)
        )

        val snap = PlanWorkspaceEngine.buildSnapshot(state, today, nowMinutes)
        assertEquals(listOf("t_overdue"), snap.tasks.overdue.map { it.id })
        assertEquals(listOf("t_today"), snap.tasks.today.map { it.id })
        assertEquals(listOf("t_upcoming"), snap.tasks.upcoming.map { it.id })
        assertEquals(listOf("t_unsched"), snap.tasks.unscheduled.map { it.id })
        assertEquals(listOf("t_today", "t_overdue"), snap.tasks.priority.map { it.id })
        assertEquals(listOf("t_done"), snap.tasks.completed.map { it.id })

        val afterToggle = PlanWorkspaceEngine.toggleConnectedTaskCompletion(state, "t_today", nowMs)
        val updatedTask = afterToggle.connectedTasks!!.first { it.id == "t_today" }
        assertEquals("done", updatedTask.status)
        assertTrue(afterToggle.timeBlocks!!.first { it.id == "tb_task_1" }.completed)
        assertEquals("completed", afterToggle.timeBlocks!!.first { it.id == "tb_task_1" }.outcome)
        assertEquals(true, afterToggle.connectedTimeBlocks!!.first { it.id == "tb_task_1" }.isCompleted)

        val syncedTb = TimeBlockingEngine.syncTimeBlockingFromAppState(afterToggle)
        assertTrue(syncedTb.tasks.first { it.id == "tb_task_1" }.completed)
    }

    @Test
    fun initiativesDeriveFromExistingStoresWithoutFabricatingProjects() {
        val state = AppState(
            roadmapGoals = listOf(
                RoadmapGoal(id = "rg1", title = "Launch Portfolio", status = "active", targetCompletionDate = "2026-12-01")
            ),
            roadmapSteps = listOf(
                RoadmapStep(id = "rs1", goalId = "rg1", title = "Write bio", isCompleted = true, order = 0),
                RoadmapStep(id = "rs2", goalId = "rg1", title = "Deploy site", isCompleted = false, order = 1, plannedDate = "2026-12-05")
            ),
            connectedGoals = listOf(
                ConnectedGoal(
                    id = "cg1",
                    title = "Run 5K",
                    status = "active",
                    milestones = listOf(GoalMilestone(id = "cm1", title = "Run 3K", isCompleted = false))
                )
            ),
            transformationCycles = listOf(
                TransformationCycle(id = "tc1", startDate = "2026-11-01", endDate = "2026-12-05", status = "active")
            ),
            futureHorizonPlans = listOf(
                FutureHorizonPlan(
                    id = "hp1",
                    title = "Spring Trip",
                    status = "planned",
                    startDate = "2027-04-01",
                    checklistItems = listOf(FutureChecklistItem(id = "hc1", text = "Compare dates", completed = false))
                )
            )
        )

        val snap = PlanWorkspaceEngine.buildSnapshot(state, today, nowMinutes)
        assertEquals(4, snap.initiatives.size)
        assertTrue(snap.initiatives.any { it.kind == PlanInitiativeKind.ROADMAP_GOAL && it.id == "rg1" && it.needsAttention })
        assertTrue(snap.initiatives.any { it.kind == PlanInitiativeKind.GOAL_INITIATIVE && it.id == "cg1" && it.needsAttention })
        assertTrue(snap.initiatives.any { it.kind == PlanInitiativeKind.TRANSFORMATION_CYCLE && it.id == "tc1" && it.needsAttention })
        assertTrue(snap.initiatives.any { it.kind == PlanInitiativeKind.HORIZON_PLAN && it.id == "hp1" && !it.needsAttention })
    }

    @Test
    fun habitsRoutinesReviewsAndEmptyStateNeverFabricateRecords() {
        val emptySnap = PlanWorkspaceEngine.buildSnapshot(AppState(), today, nowMinutes)
        assertTrue(emptySnap.goals.isEmpty())
        assertTrue(emptySnap.initiatives.isEmpty())
        assertTrue(emptySnap.habits.isEmpty())
        assertTrue(emptySnap.routines.isEmpty())
        assertTrue(emptySnap.reviewsSorted.isEmpty())
        assertEquals("open", emptySnap.nextAction.kind)

        val state = AppState(
            nodes = listOf(
                NodeItem(id = "pillar_1", p = "0", n = "Health", nature = "pillar"),
                NodeItem(id = "h_done", p = "pillar_1", n = "Walk", nature = "habit"),
                NodeItem(id = "h_todo", p = "pillar_1", n = "Stretch", nature = "habit")
            ),
            routines = listOf(
                RoutineFlow(id = "r_morn", name = "Morning Reset", targetTime = "morning", steps = listOf(RoutineStep(id = "s1", name = "Water"))),
                RoutineFlow(id = "r_eve", name = "Evening Wind-Down", targetTime = "evening")
            ),
            ev = listOf(
                EventRecord(n = "h_done", d = today, c = 1),
                EventRecord(n = "routine_r_morn", d = today, c = 1)
            ),
            systems = listOf(
                LifeSystem(
                    id = "sys_due",
                    name = "Deep Work",
                    status = "active",
                    nextReviewDate = today,
                    minimum = SystemActionLevel(level = "minimum", title = "10m focus")
                )
            ),
            weeklyReviews = listOf(
                WeeklyReviewEntry(id = "rev_1", weekStartDate = "2026-12-01", weekEndDate = "2026-12-07", completedAt = 100L, winsText = "Consistent"),
                WeeklyReviewEntry(id = "rev_2", weekStartDate = "2026-12-08", weekEndDate = "2026-12-14", completedAt = 200L, winsText = "Focused")
            )
        )

        val snap = PlanWorkspaceEngine.buildSnapshot(state, today, nowMinutes)
        assertTrue(snap.habits.first { it.node.id == "h_done" }.doneToday)
        assertFalse(snap.habits.first { it.node.id == "h_todo" }.doneToday)
        assertTrue(snap.routines.first { it.routine.id == "r_morn" }.doneToday)
        assertFalse(snap.routines.first { it.routine.id == "r_eve" }.doneToday)
        assertEquals(listOf("sys_due"), snap.systemsDueForReview.map { it.system.id })
        assertEquals(listOf("rev_2", "rev_1"), snap.reviewsSorted.map { it.id })
        assertNull(snap.nextAction.targetId?.takeIf { it == "fake" })
    }
}
