package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.HabitStackLink
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.RoadmapStep
import com.selfcarehero.nativeapp.domain.SkillFreshnessState
import com.selfcarehero.nativeapp.domain.SkillMasteryLedgerEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SkillMasteryLedgerEngineTest {

    private fun resolveNativeAppDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return when {
            File(cwd, "src/main/java").exists() -> cwd
            File(cwd, "app/src/main/java").exists() -> File(cwd, "app")
            File(cwd, "native/app/src/main/java").exists() -> File(cwd, "native/app")
            else -> cwd
        }
    }

    @Test
    fun parentSkillAutoRollsUpMasteryFromSubSkillsAndAggregatesWholeAppSync() {
        val today = "2026-12-17"
        val nodes = listOf(
            NodeItem(id = "build", p = "0", n = "Build"),
            NodeItem(id = "sk_sys", p = "build", n = "System Design", nature = "skill", masteryLevel = 2, linkedGoalId = "rg_staff"),
            NodeItem(id = "sub_cache", p = "sk_sys", n = "Caching Patterns", nature = "technique", masteryLevel = 6, importance = "high", practiceMinutesTotal = 180, lastPracticedDate = "2026-12-01"),
            NodeItem(id = "sub_sql", p = "sk_sys", n = "Database Sharding", nature = "technique", masteryLevel = 8, importance = "medium", practiceMinutesTotal = 240, lastPracticedDate = today),
            NodeItem(id = "sub_habit", p = "sk_sys", n = "Architecture Sketch", nature = "habit", masteryLevel = 7, importance = "medium", practiceMinutesTotal = 90, lastPracticedDate = today),
            NodeItem(id = "sk_sql_core", p = "build", n = "SQL Fundamentals", nature = "skill", masteryLevel = 9)
        )

        val state = AppState(
            nodes = nodes,
            ev = listOf(
                EventRecord(t = 1L, d = "2026-12-16", n = "sub_habit", c = 1, x = 10),
                EventRecord(t = 2L, d = today, n = "sub_habit", c = 1, x = 10)
            ),
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "tb_sys_1",
                    title = "System Design Deep Study",
                    date = "2026-12-18",
                    scheduledTime = "09:00",
                    estimatedDurationMinutes = 50,
                    linkedEntityType = "skill",
                    linkedEntityId = "sk_sys",
                    inTimeline = true
                )
            ),
            roadmapGoals = listOf(
                RoadmapGoal(id = "rg_staff", title = "Staff Engineer Prep", status = "in_progress", linkedSkillId = "sk_sys")
            ),
            roadmapSteps = listOf(
                RoadmapStep(id = "rs1", goalId = "rg_staff", title = "Design doc", isCompleted = true),
                RoadmapStep(id = "rs2", goalId = "rg_staff", title = "Mock interview", isCompleted = false)
            ),
            learnedItems = listOf(
                LearnedItem(
                    id = "lrn_cache",
                    title = "Write-through vs Write-back Caching Patterns",
                    tags = listOf("sub_cache"),
                    nextReviewDate = today
                )
            ),
            bookResources = listOf(
                BookResourceItem(id = "bk_ddia", title = "Designing Data-Intensive Applications", linkedSkillId = "sk_sys")
            ),
            jr = listOf(
                JournalEntry(id = "j1", d = today, t = "Reflected on System Design tradeoffs for caching")
            ),
            habitStacks = listOf(
                HabitStackLink(triggerHabitId = "sk_sql_core", followUpHabitId = "sk_sys", promptMessage = "Builds on")
            )
        )

        val ledger = SkillMasteryLedgerEngine.buildLedgerState(
            appState = state,
            todayStr = today,
            nowEpochMs = 1_700_000_000_000L
        )

        assertEquals(1, ledger.pillars.size)
        val sysSkill = ledger.pillars.first().skills.first { it.node.id == "sk_sys" }

        // Auto-rollup mastery from 6 (high 1.2), 8 (med 1.0), 7 (med 1.0) => ~7/10 (70%)
        assertTrue(sysSkill.isAutoRolledUp)
        assertEquals(7, sysSkill.effectiveMastery)
        assertEquals(70, sysSkill.masteryPercent)

        // Sub-skill recall-due detection
        val cachingSub = sysSkill.subSkills.first { it.node.id == "sub_cache" }
        assertEquals(SkillFreshnessState.DUE_RECALL, cachingSub.freshness)
        assertEquals(1, cachingSub.dueRecallCount)

        // Whole-app sync summary
        assertEquals(1, sysSkill.sync.linkedTimeBlocks.size)
        assertTrue(sysSkill.sync.nextTimeBlockLabel.contains("Tomorrow"))
        assertEquals("Architecture Sketch", sysSkill.sync.primaryHabitTitle)
        assertEquals(2, sysSkill.sync.primaryHabitStreakDays)
        assertEquals("Staff Engineer Prep", sysSkill.sync.primaryGoalTitle)
        assertEquals("1 of 2 milestones", sysSkill.sync.primaryGoalProgressLabel)
        assertEquals(1, sysSkill.sync.dueRecallCount)
        assertEquals(1, sysSkill.sync.linkedBooks.size)
        assertEquals(1, sysSkill.sync.linkedJournalEntries.size)
        assertEquals(1, sysSkill.sync.prerequisites.size)
        assertEquals("SQL Fundamentals", sysSkill.sync.prerequisites.first().title)

        // Active Skill Focus prioritizes the due sub-skill
        assertNotNull(ledger.activeFocus)
        assertEquals("sub_cache", ledger.activeFocus?.targetNodeId)
    }

    @Test
    fun loggingSubSkillPracticePersistsEventUpdatesMinutesAndRollsUpParentMastery() {
        val today = "2026-12-17"
        val state = AppState(
            nodes = listOf(
                NodeItem(id = "build", p = "0", n = "Build"),
                NodeItem(id = "sk_parent", p = "build", n = "Kotlin Architecture", masteryLevel = 4),
                NodeItem(id = "sub_a", p = "sk_parent", n = "Coroutines", masteryLevel = 4, practiceMinutesTotal = 0),
                NodeItem(id = "sub_b", p = "sk_parent", n = "Compose State", masteryLevel = 6, practiceMinutesTotal = 60)
            )
        )

        val result = SkillMasteryLedgerEngine.applyPracticeLog(
            state = state,
            nodeId = "sub_a",
            minutes = 25,
            todayStr = today,
            nowMs = 1_700_000_000_000L,
            drillNote = "Structured concurrency drill"
        )

        assertNotNull(result)
        val logged = result!!
        assertEquals(25, logged.updatedNode.practiceMinutesTotal)
        assertEquals(today, logged.updatedNode.lastPracticedDate)
        assertEquals(5, logged.updatedNode.masteryLevel) // nudged from 4 -> 5 on first 25m session
        assertEquals(1, logged.nextState.ev.size)
        assertEquals("sub_a", logged.nextState.ev.first().n)
        // Parent mastery rolled up from (5 + 6) / 2 = 5.5 -> 6
        assertEquals(6, logged.rolledUpParentMastery)
        assertEquals(6, logged.nextState.nodes.first { it.id == "sk_parent" }.masteryLevel)
    }

    @Test
    fun skillWorkspaceAndMindMapSectionRespectInkEmberAndCopyContracts() {
        val workspaceFile = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui/screens/SkillWorkspaceAndLedgerViews.kt")
        val mindMapFile = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui/screens/MindMapSection.kt")
        assertTrue(workspaceFile.exists())
        assertTrue(mindMapFile.exists())

        val wsSrc = workspaceFile.readText()
        val mmSrc = mindMapFile.readText()

        listOf(wsSrc, mmSrc).forEach { src ->
            assertFalse(src.contains("Color.White"))
            assertFalse(src.contains("Color.Black"))
            assertFalse(src.contains("Color(0x"))
            assertFalse(src.contains("FontWeight.Black"))
            assertFalse(src.contains("BloomQuest"))
        }

        assertTrue(wsSrc.contains("Active Skill Focus"))
        assertTrue(wsSrc.contains("Synchronized Across Cairn"))
        assertTrue(wsSrc.contains("Prerequisites & Links"))
        assertTrue(wsSrc.contains("SkillMasteryLedgerView"))
        assertTrue(wsSrc.contains("SkillWorkspaceView"))
        assertTrue(mmSrc.contains("SkillMasteryLedgerView("))
        assertTrue(mmSrc.contains("SkillWorkspaceView("))
        assertTrue(mmSrc.contains("remember {"))
        assertTrue(mmSrc.contains("Paint()"))
        assertTrue(mmSrc.contains("contentDescription"))
    }
}
