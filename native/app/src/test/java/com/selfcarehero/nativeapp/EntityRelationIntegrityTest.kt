package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession
import com.selfcarehero.nativeapp.domain.AdvancedReminder
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.CompoundingMetric
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.ConnectedTimeBlock
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EntityRelationEngine
import com.selfcarehero.nativeapp.domain.ExplorationChecklistItem
import com.selfcarehero.nativeapp.domain.ExplorationItem
import com.selfcarehero.nativeapp.domain.HabitContract
import com.selfcarehero.nativeapp.domain.HabitStackLink
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.MeasurableTarget
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.ReadingSessionRecord
import com.selfcarehero.nativeapp.domain.RelationshipEngine
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.RoadmapStep
import com.selfcarehero.nativeapp.domain.SystemActionLevel
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class EntityRelationIntegrityTest {

    @Test
    fun collectSubtreeAndDeleteNodeCascadeCleansDescendantsLinksAndRefundsVault() {
        val state = AppState(
            coins = 25,
            penaltyVaultCoins = 60,
            activeMomentumHabitId = "n3",
            lowEnergyEssentialIds = listOf("n1", "n2", "keep_node"),
            mvdEssentialTaskIds = listOf("n2", "keep_node"),
            nodes = listOf(
                NodeItem(id = "root_cat", p = "0", n = "Build"),
                NodeItem(id = "n1", p = "root_cat", n = "Parent Skill"),
                NodeItem(id = "n2", p = "n1", n = "Child Habit"),
                NodeItem(id = "n3", p = "n2", n = "Grandchild Step"),
                NodeItem(id = "keep_node", p = "root_cat", n = "Keep")
            ),
            habitStacks = listOf(
                HabitStackLink(triggerHabitId = "n1", followUpHabitId = "keep_node"),
                HabitStackLink(triggerHabitId = "keep_node", followUpHabitId = "n3"),
                HabitStackLink(triggerHabitId = "keep_node", followUpHabitId = "root_cat")
            ),
            systems = listOf(
                LifeSystem(
                    id = "sys1",
                    name = "Daily System",
                    practiceIds = listOf("n1", "n2", "keep_node"),
                    minimum = SystemActionLevel(linkedPracticeIds = listOf("n2", "keep_node")),
                    standard = SystemActionLevel(linkedPracticeIds = listOf("n1", "n3")),
                    stretch = SystemActionLevel(linkedPracticeIds = listOf("n3", "keep_node"))
                )
            ),
            connectedTasks = listOf(
                ConnectedTask(id = "t1", title = "Linked Task", skillId = "n2"),
                ConnectedTask(id = "t2", title = "Other Task", skillId = "keep_node")
            ),
            connectedTimeBlocks = listOf(
                ConnectedTimeBlock(
                    id = "cb1",
                    date = "2026-12-12",
                    startTime = "09:00",
                    endTime = "09:30",
                    linkedEntityType = "habit",
                    linkedEntityId = "n3",
                    linkedSkillId = "n1",
                    title = "Practice"
                )
            ),
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "tb1",
                    title = "Practice",
                    date = "2026-12-12",
                    scheduledTime = "09:00",
                    linkedEntityType = "skill",
                    linkedEntityId = "n2"
                )
            ),
            habitContracts = listOf(
                HabitContract(id = "hc1", targetHabitId = "n2", targetHabitName = "Child Habit", stakedCoins = 40, status = "active"),
                HabitContract(id = "hc2", targetHabitId = "keep_node", targetHabitName = "Keep", stakedCoins = 20, status = "active")
            ),
            roadmapGoals = listOf(
                RoadmapGoal(id = "rg1", title = "Skill Goal", linkedSkillId = "n1")
            ),
            measurableTargets = listOf(
                MeasurableTarget(id = "mt1", title = "Reps", linkedSkillId = "n3")
            )
        )

        val subtree = EntityRelationEngine.collectSubtreeNodeIds(state.nodes, "n1")
        assertEquals(setOf("n1", "n2", "n3"), subtree)

        val cleaned = EntityRelationEngine.deleteNodeSubtreeAndCascade(state, "n1", nowMs = 1000L)
        assertEquals(listOf("root_cat", "keep_node"), cleaned.nodes.map { it.id })
        assertEquals(1, cleaned.habitStacks.size)
        assertEquals("keep_node", cleaned.habitStacks.first().triggerHabitId)

        val sys = cleaned.systems!!.first()
        assertEquals(listOf("keep_node"), sys.practiceIds)
        assertEquals(listOf("keep_node"), sys.minimum.linkedPracticeIds)
        assertEquals(emptyList<String>(), sys.standard.linkedPracticeIds)
        assertEquals(listOf("keep_node"), sys.stretch!!.linkedPracticeIds)

        assertNull(cleaned.connectedTasks!!.first { it.id == "t1" }.skillId)
        assertEquals("keep_node", cleaned.connectedTasks!!.first { it.id == "t2" }.skillId)

        val cb = cleaned.connectedTimeBlocks!!.first()
        assertNull(cb.linkedSkillId)
        assertEquals("standalone", cb.linkedEntityType)
        assertNull(cb.linkedEntityId)

        val tb = cleaned.timeBlocks!!.first()
        assertEquals("standalone", tb.linkedEntityType)
        assertNull(tb.linkedEntityId)

        assertEquals(listOf("hc2"), cleaned.habitContracts.map { it.id })
        assertEquals(65, cleaned.coins)
        assertEquals(20, cleaned.penaltyVaultCoins)

        assertEquals(listOf("keep_node"), cleaned.mvdEssentialTaskIds)
        assertEquals(listOf("keep_node"), cleaned.lowEnergyEssentialIds)
        assertNull(cleaned.roadmapGoals.first().linkedSkillId)
        assertNull(cleaned.measurableTargets.first().linkedSkillId)
        assertNull(cleaned.activeMomentumHabitId)
    }

    @Test
    fun deleteTimeBlockCascadeClearsBlocksBacklogsTasksUnlinksSystemsAndStopsActiveTimer() {
        val state = AppState(
            timeBlocks = listOf(
                TimeBlockTask(id = "b1", title = "Deep Work", scheduledTime = "09:00", date = "2026-12-12", inTimeline = true),
                TimeBlockTask(id = "b2", title = "Walk", scheduledTime = "12:00", date = "2026-12-12", inTimeline = true)
            ),
            connectedTimeBlocks = listOf(
                ConnectedTimeBlock(id = "b1", date = "2026-12-12", startTime = "09:00", endTime = "10:00", title = "Deep Work"),
                ConnectedTimeBlock(id = "b2", date = "2026-12-12", startTime = "12:00", endTime = "12:30", title = "Walk")
            ),
            connectedTasks = listOf(
                ConnectedTask(id = "t1", title = "Write Spec", timeBlockId = "b1", isBacklog = false),
                ConnectedTask(id = "t2", title = "Stretch", timeBlockId = "b2", isBacklog = false)
            ),
            systems = listOf(
                LifeSystem(id = "sys1", name = "Focus", linkedTimeBlockIds = listOf("b1", "b2"))
            ),
            activeTimeBlockTimer = ActiveTimeBlockTimerSession(sessionId = "sess1", linkedBlockId = "b1")
        )

        val updated = EntityRelationEngine.deleteTimeBlockAndCascade(state, "b1", nowMs = 2000L)
        assertEquals(listOf("b2"), updated.timeBlocks!!.map { it.id })
        assertEquals(listOf("b2"), updated.connectedTimeBlocks!!.map { it.id })
        val t1 = updated.connectedTasks!!.first { it.id == "t1" }
        assertNull(t1.timeBlockId)
        assertTrue(t1.isBacklog)
        assertEquals("b2", updated.connectedTasks!!.first { it.id == "t2" }.timeBlockId)
        assertEquals(listOf("b2"), updated.systems!!.first().linkedTimeBlockIds)
        assertNull(updated.activeTimeBlockTimer)
    }

    @Test
    fun deleteGoalsCascadeResetsConvertedExplorationsDetachesTasksAndCleansStepsTargets() {
        val state = AppState(
            connectedGoals = listOf(ConnectedGoal(id = "cg1", title = "Launch App")),
            roadmapGoals = listOf(RoadmapGoal(id = "rg1", title = "Roadmap Launch")),
            roadmapSteps = listOf(
                RoadmapStep(id = "s1", goalId = "rg1", title = "Ship Beta"),
                RoadmapStep(id = "s2", goalId = "other", title = "Keep")
            ),
            connectedTasks = listOf(
                ConnectedTask(id = "t1", title = "Polish", goalId = "cg1", isBacklog = false)
            ),
            explorationItems = listOf(
                ExplorationItem(id = "e1", title = "Idea", status = "converted_to_goal", linkedGoalId = "cg1")
            ),
            systems = listOf(
                LifeSystem(id = "sys1", name = "Craft", linkedGoalIds = listOf("cg1", "rg1", "keep"))
            ),
            measurableTargets = listOf(
                MeasurableTarget(id = "mt1", title = "Milestones", linkedRoadmapGoalId = "rg1")
            ),
            connectedTimeBlocks = listOf(
                ConnectedTimeBlock(
                    id = "cb1",
                    date = "2026-12-12",
                    startTime = "10:00",
                    endTime = "11:00",
                    linkedEntityType = "goal",
                    linkedEntityId = "cg1",
                    linkedGoalId = "cg1"
                ),
                ConnectedTimeBlock(
                    id = "cb2",
                    date = "2026-12-12",
                    startTime = "11:00",
                    endTime = "12:00",
                    linkedEntityType = "goal",
                    linkedEntityId = "rg1",
                    linkedGoalId = "rg1"
                )
            )
        )

        val afterCg = EntityRelationEngine.deleteConnectedGoalAndCascade(state, "cg1", nowMs = 3000L)
        assertTrue(afterCg.connectedGoals!!.isEmpty())
        assertNull(afterCg.connectedTasks!!.first().goalId)
        assertTrue(afterCg.connectedTasks!!.first().isBacklog)
        val exp = afterCg.explorationItems!!.first()
        assertNull(exp.linkedGoalId)
        assertEquals("idea", exp.status)
        assertEquals(listOf("rg1", "keep"), afterCg.systems!!.first().linkedGoalIds)
        assertEquals("standalone", afterCg.connectedTimeBlocks!!.first { it.id == "cb1" }.linkedEntityType)
        assertNull(afterCg.connectedTimeBlocks!!.first { it.id == "cb1" }.linkedGoalId)

        val afterRg = EntityRelationEngine.deleteRoadmapGoalAndCascade(afterCg, "rg1", nowMs = 4000L)
        assertTrue(afterRg.roadmapGoals.isEmpty())
        assertEquals(listOf("s2"), afterRg.roadmapSteps.map { it.id })
        assertNull(afterRg.measurableTargets.first().linkedRoadmapGoalId)
        assertEquals(listOf("keep"), afterRg.systems!!.first().linkedGoalIds)
        assertEquals("standalone", afterRg.connectedTimeBlocks!!.first { it.id == "cb2" }.linkedEntityType)
    }

    @Test
    fun deleteSystemLearnExplorationCompoundingAndBookCascadeProperly() {
        val state = AppState(
            systems = listOf(LifeSystem(id = "sys1", name = "Evening")),
            timeBlocks = listOf(TimeBlockTask(id = "tb1", title = "Wind down", linkedSystemId = "sys1")),
            learnedItems = listOf(LearnedItem(id = "l1", title = "Feynman"), LearnedItem(id = "l2", title = "SM-2")),
            explorationItems = listOf(ExplorationItem(id = "ex1", title = "Sketching")),
            connectedTimeBlocks = listOf(
                ConnectedTimeBlock(id = "cb1", linkedEntityType = "exploration", linkedEntityId = "ex1", title = "Sketch")
            ),
            compoundingMetrics = listOf(CompoundingMetric(id = "cm1", unit = "pages")),
            bookResources = listOf(
                BookResourceItem(id = "b1", title = "Custom", isCustom = true),
                BookResourceItem(id = "b2", title = "Sample")
            ),
            readingSessions = listOf(
                ReadingSessionRecord(id = "r1", bookId = "b1", pagesRead = 15),
                ReadingSessionRecord(id = "r2", bookId = "b2", pagesRead = 20)
            )
        )

        val s1 = EntityRelationEngine.deleteLifeSystemAndCascade(state, "sys1")
        assertTrue(s1.systems!!.isEmpty())
        assertNull(s1.timeBlocks!!.first().linkedSystemId)

        val s2 = EntityRelationEngine.deleteLearnedItemAndCascade(s1, "l1")
        assertEquals(listOf("l2"), s2.learnedItems!!.map { it.id })

        val s3 = EntityRelationEngine.deleteExplorationAndCascade(s2, "ex1")
        assertTrue(s3.explorationItems!!.isEmpty())
        assertEquals("standalone", s3.connectedTimeBlocks!!.first().linkedEntityType)
        assertNull(s3.connectedTimeBlocks!!.first().linkedEntityId)

        val s4 = EntityRelationEngine.deleteCompoundingMetricAndCascade(s3, "cm1")
        assertTrue(s4.compoundingMetrics!!.isEmpty())

        val s5 = EntityRelationEngine.deleteBookResourceAndCascade(s4, "b1")
        assertEquals(listOf("b2"), s5.bookResources.map { it.id })
        assertEquals(listOf("r2"), s5.readingSessions.map { it.id })
    }

    @Test
    fun convertExplorationToGoalIsIdempotentAcrossRepeatedCalls() {
        val state = AppState(
            explorationItems = listOf(
                ExplorationItem(
                    id = "exp_piano",
                    title = "Learn Jazz Voicings",
                    checklist = listOf(ExplorationChecklistItem(id = "c1", title = "Major 7th"))
                )
            )
        )

        val (afterFirst, createdFirst) = EntityRelationEngine.convertExplorationToGoalIdempotent(state, "exp_piano", nowMs = 5000L)
        assertNotNull(createdFirst)
        assertEquals(1, afterFirst.connectedGoals!!.size)
        assertEquals("converted_to_goal", afterFirst.explorationItems!!.first().status)

        val (afterSecond, createdSecond) = EntityRelationEngine.convertExplorationToGoalIdempotent(afterFirst, "exp_piano", nowMs = 6000L)
        assertNull(createdSecond)
        assertEquals(1, afterSecond.connectedGoals!!.size)
        assertEquals(afterFirst, afterSecond)
    }

    @Test
    fun clearPlaceholdersAndRepairReferentialIntegrityHealsCyclesAndDanglingLinks() {
        val state = AppState(
            nodes = listOf(
                NodeItem(id = "cat", p = "0", n = "Mind"),
                NodeItem(id = "good", p = "cat", n = "Meditation"),
                NodeItem(id = "sample_n", p = "cat", n = "Sample habit"),
                NodeItem(id = "orphan", p = "missing_parent", n = "Orphan"),
                NodeItem(id = "cyc1", p = "cyc2", n = "Cycle A"),
                NodeItem(id = "cyc2", p = "cyc1", n = "Cycle B")
            ),
            habitStacks = listOf(
                HabitStackLink(triggerHabitId = "good", followUpHabitId = "orphan")
            ),
            timeBlocks = listOf(
                TimeBlockTask(id = "tb_ok", title = "Deep Study", scheduledTime = "09:00", date = "2026-12-12", inTimeline = true, linkedSystemId = "missing_sys"),
                TimeBlockTask(id = "tb_bad", title = "Test TODO block", scheduledTime = "10:00", date = "2026-12-12", inTimeline = true)
            ),
            connectedTimeBlocks = listOf(
                ConnectedTimeBlock(id = "tb_ok", date = "2026-12-12", startTime = "09:00", endTime = "10:00", title = "Deep Study", linkedSkillId = "orphan", linkedGoalId = "missing_goal")
            ),
            connectedTasks = listOf(
                ConnectedTask(id = "task1", title = "Valid Task", timeBlockId = "tb_bad", goalId = "missing_goal", skillId = "cyc1", isBacklog = false)
            ),
            advancedReminders = listOf(
                AdvancedReminder(id = "ar1", title = "Dummy check"),
                AdvancedReminder(id = "ar2", title = "Evening Stretch")
            ),
            multiDayAlarms = listOf(
                MultiDayAlarm(id = "ma1", label = "Placeholder alarm"),
                MultiDayAlarm(id = "ma2", label = "Morning Bell")
            )
        )

        val repaired = EntityRelationEngine.clearPlaceholdersAndCascade(state, nowMs = 7000L)
        assertEquals(listOf("cat", "good"), repaired.nodes.map { it.id })
        assertTrue(repaired.habitStacks.isEmpty())
        assertEquals(listOf("tb_ok"), repaired.timeBlocks!!.map { it.id })
        assertNull(repaired.timeBlocks!!.first().linkedSystemId)
        val cleanCb = repaired.connectedTimeBlocks!!.first()
        assertNull(cleanCb.linkedSkillId)
        assertNull(cleanCb.linkedGoalId)
        val cleanTask = repaired.connectedTasks!!.first()
        assertNull(cleanTask.timeBlockId)
        assertTrue(cleanTask.isBacklog)
        assertNull(cleanTask.goalId)
        assertNull(cleanTask.skillId)
        assertEquals(listOf("ar2"), repaired.advancedReminders!!.map { it.id })
        assertEquals(listOf("ma2"), repaired.multiDayAlarms!!.map { it.id })
    }

    @Test
    fun crossEntityTaskCompletionAndBidirectionalTimeBlockingSyncPreserveData() {
        val state = AppState(
            connectedTasks = listOf(
                ConnectedTask(id = "task1", title = "Write Docs", status = "todo", timeBlockId = "blk1", isBacklog = false, scheduledDate = "2026-12-12"),
                ConnectedTask(id = "task_backlog", title = "Read Paper", status = "todo", isBacklog = true, scheduledDate = "2026-12-12")
            ),
            connectedTimeBlocks = listOf(
                ConnectedTimeBlock(id = "blk1", date = "2026-12-12", startTime = "09:00", endTime = "09:45", linkedEntityType = "task", linkedEntityId = "task1", title = "Write Docs")
            ),
            timeBlocks = listOf(
                TimeBlockTask(id = "blk1", title = "Write Docs", date = "2026-12-12", scheduledTime = "09:00", inTimeline = true, linkedEntityType = "task", linkedEntityId = "task1")
            )
        )

        val (completedState, xp, coins) = RelationshipEngine.handleCrossEntityCompletion(state, "task", "task1", todayDate = "2026-12-12", nowMs = 8000L)
        assertEquals(20, xp)
        assertEquals(5, coins)
        assertEquals("done", completedState.connectedTasks!!.first { it.id == "task1" }.status)
        assertEquals("completed", completedState.connectedTimeBlocks!!.first().outcome)
        assertTrue(completedState.timeBlocks!!.first().completed)

        val syncedTb = TimeBlockingEngine.syncTimeBlockingFromAppState(completedState)
        assertEquals(2, syncedTb.tasks.size)
        assertTrue(syncedTb.tasks.any { it.id == "task_backlog" && !it.inTimeline })

        val roundTripped = TimeBlockingEngine.syncTimeBlockingToAppState(syncedTb, completedState, nowMs = 9000L)
        assertEquals(2, roundTripped.connectedTasks!!.size)
        assertEquals(1, roundTripped.connectedTimeBlocks!!.size)
        assertEquals("done", roundTripped.connectedTasks!!.first { it.id == "task1" }.status)
    }

    @Test
    fun malformedDatesFallBackSafelyWithoutCrashing() {
        val fixedClock = Clock.fixed(Instant.parse("2026-12-12T10:00:00Z"), ZoneOffset.UTC)
        assertEquals("2026-12-12", DateTimeUtils.formatDateISO(DateTimeUtils.parseDateISO("not-a-date", fixedClock)))
        assertEquals("bad-date", DateTimeUtils.addDays("bad-date", 3))
        assertFalse(CloudAiHubEngine.isValidYmdDate("2026-99-99"))
        assertEquals(0L, CloudAiHubEngine.zonedDateTimeToEpochMs("bad-date", "bad-time", "Invalid/Zone"))
    }
}
