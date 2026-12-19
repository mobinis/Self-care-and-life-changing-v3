package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.BecomingEngine
import com.selfcarehero.nativeapp.domain.CalisthenicsEngine
import com.selfcarehero.nativeapp.domain.CompoundingMetric
import com.selfcarehero.nativeapp.domain.CourseAndLearningProgressionEngine
import com.selfcarehero.nativeapp.domain.CumulativeHistoryPoint
import com.selfcarehero.nativeapp.domain.ExplorationItem
import com.selfcarehero.nativeapp.domain.FeynmanEngine
import com.selfcarehero.nativeapp.domain.FeynmanReviewChoice
import com.selfcarehero.nativeapp.domain.GamificationAndRewardEngine
import com.selfcarehero.nativeapp.domain.GrowthScienceEngine
import com.selfcarehero.nativeapp.domain.LifeAtlasCatalog
import com.selfcarehero.nativeapp.domain.LifeAtlasEngine
import com.selfcarehero.nativeapp.domain.LifeCadence
import com.selfcarehero.nativeapp.domain.LifePriority
import com.selfcarehero.nativeapp.domain.LifeRealm
import com.selfcarehero.nativeapp.domain.LifeSystemEngine
import com.selfcarehero.nativeapp.domain.LifeTrackerType
import com.selfcarehero.nativeapp.domain.MindMapEngine
import com.selfcarehero.nativeapp.domain.RewardActionKind
import com.selfcarehero.nativeapp.domain.SM2ReviewInput
import com.selfcarehero.nativeapp.domain.SharedTag
import com.selfcarehero.nativeapp.domain.SpacedRepetitionEngine
import com.selfcarehero.nativeapp.domain.VirtueEngine
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.ui.GrowthHub
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GrowthLabAll14HubsAndLearningTest {

    @Test
    fun allFourteenGrowthHubsHaveDistinctIdsAndDomainCoverage() {
        assertEquals(14, GrowthHub.entries.size)
        assertEquals(14, GrowthHub.entries.map { it.id }.toSet().size)
        val expectedIds = setOf(
            "domains",
            "systems",
            "things_learned",
            "roadmap",
            "mindmap",
            "body",
            "studio",
            "lab",
            "recall",
            "library",
            "exploration",
            "compounding",
            "virtues",
            "life_atlas"
        )
        assertEquals(expectedIds, GrowthHub.entries.map { it.id }.toSet())
    }

    @Test
    fun domainsRoadmapBodyLabExplorationAndTagsWorkCohesivelyInSeededState() {
        val state = CairnTestFixtures.freshState()
        val today = CairnTestFixtures.FIXED_TODAY

        // 1. DOMAINS
        val domains = state.domains.orEmpty()
        val cycles = state.transformationCycles.orEmpty()
        val goals = state.connectedGoals.orEmpty()
        val scienceSummary = GrowthScienceEngine.computeTransformationScience(domains, cycles, goals)
        assertEquals(domains.size, scienceSummary.totalDomains)
        assertTrue(scienceSummary.stageOfChange.isNotBlank())

        // 2. ROADMAP
        assertTrue(goals.isNotEmpty() || state.nodes.isNotEmpty())

        // 3. BODY (Calisthenics)
        val bodyTracks = CalisthenicsEngine.SKILLS
        assertTrue(bodyTracks.isNotEmpty())

        // 4. LAB (Progression Lab & Rewards)
        val rewarded = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.HABIT_TOGGLE,
            rawXp = 25,
            rawCoins = 5,
            eventNodeId = "b1",
            idempotencyKey = "lab_check_$today",
            todayStr = today,
            nowMs = CairnTestFixtures.FIXED_EPOCH_MS
        )
        assertTrue(rewarded.nextState.xp > state.xp)

        // 5. EXPLORATION
        val exp = ExplorationItem(
            id = "exp_test_1",
            title = "Chronobiology Experiment",
            createdAt = CairnTestFixtures.FIXED_EPOCH_MS,
            updatedAt = CairnTestFixtures.FIXED_EPOCH_MS
        )
        assertEquals("Chronobiology Experiment", exp.title)

        // Reusable shared tags consistency
        val tag = SharedTag(id = "tag_1", name = "DeepFocus", color = "#3D7A5A", scope = "universal")
        assertEquals("DeepFocus", tag.name)
    }

    @Test
    fun systemsSpacedRepetitionRecallLibraryAndVirtuesComputeAccurateProgression() {
        val state = CairnTestFixtures.freshState()
        val today = CairnTestFixtures.FIXED_TODAY

        // SYSTEMS
        val sys = state.systems.orEmpty().firstOrNull()
        assertNotNull(sys)
        val normalized = LifeSystemEngine.normalizeLifeSystem(sys!!, nowMs = CairnTestFixtures.FIXED_EPOCH_MS)
        assertTrue(normalized.minimum.title.isNotBlank())

        // THINGS_LEARNED (SM-2)
        val rep1 = SpacedRepetitionEngine.calculateSM2(SM2ReviewInput(grade = 5), fromDateStr = today)
        assertEquals(1, rep1.repetitions)
        assertEquals(1, rep1.intervalDays)
        val rep2 = SpacedRepetitionEngine.calculateSM2(
            SM2ReviewInput(grade = 5, repetitions = rep1.repetitions, easeFactor = rep1.easeFactor, intervalDays = rep1.intervalDays),
            fromDateStr = rep1.nextReviewDate
        )
        assertEquals(2, rep2.repetitions)
        assertEquals(6, rep2.intervalDays)
        val lapse = SpacedRepetitionEngine.calculateSM2(
            SM2ReviewInput(grade = 1, repetitions = rep2.repetitions, easeFactor = rep2.easeFactor, intervalDays = rep2.intervalDays),
            fromDateStr = rep2.nextReviewDate
        )
        assertEquals(0, lapse.repetitions)
        assertEquals(1, lapse.intervalDays)

        // RECALL (Feynman)
        assertTrue(FeynmanEngine.PROMPT_MODES.isNotEmpty())
        assertEquals(4, FeynmanReviewChoice.entries.size)

        // LIBRARY
        val starterCourses = CourseAndLearningProgressionEngine.starterCourses(CairnTestFixtures.FIXED_EPOCH_MS)
        assertTrue(starterCourses.isNotEmpty())
        val firstCourse = starterCourses.first()
        val incompleteLesson = firstCourse.modules.flatMap { it.lessons }.first { !it.completed }
        val lessonOutcome = CourseAndLearningProgressionEngine.toggleCourseLesson(
            state = state.copy(courses = starterCourses),
            courseId = firstCourse.id,
            lessonId = incompleteLesson.id,
            todayStr = today,
            nowMs = CairnTestFixtures.FIXED_EPOCH_MS
        )
        assertTrue(lessonOutcome.nextState.xp >= state.xp)

        // VIRTUES
        val afterToggle = VirtueEngine.toggleVirtueInRecords(state.virtueRecords, today, "temperance", CairnTestFixtures.FIXED_EPOCH_MS)
        assertTrue(afterToggle.newlyUpheld)
        val matrix = VirtueEngine.buildFranklinWeeklyMatrix(afterToggle.nextRecords, today)
        assertEquals(13, matrix.rows.size)
        assertTrue(matrix.totalMarks >= 1)
    }

    @Test
    fun mindMapStudioCompoundingAndLifeAtlasEnforceInvariantsAndEdgeBoundaries() {
        val state = CairnTestFixtures.freshState()
        val today = CairnTestFixtures.FIXED_TODAY

        // MINDMAP: cycle prevention & ancestor breadcrumbs
        val rootPillar = MindMapEngine.createRootPillar(state.nodes, "Systems Thinking", nowMs = CairnTestFixtures.FIXED_EPOCH_MS)
        assertNotNull(rootPillar.second)
        val childRes = MindMapEngine.addChildNode(rootPillar.first, rootPillar.second!!.id, "Feedback Loops", nowMs = CairnTestFixtures.FIXED_EPOCH_MS)
        assertNotNull(childRes.second)
        val grandChildRes = MindMapEngine.addChildNode(childRes.first, childRes.second!!.id, "Delay Modeling", nowMs = CairnTestFixtures.FIXED_EPOCH_MS)
        assertNotNull(grandChildRes.second)

        val cycleBlocked = MindMapEngine.canMoveNodeToParent(
            nodes = grandChildRes.first,
            nodeId = rootPillar.second!!.id,
            newParentId = grandChildRes.second!!.id
        )
        assertFalse(cycleBlocked.valid)
        val breadcrumb = MindMapEngine.buildParentBreadcrumb(grandChildRes.first, grandChildRes.second!!.id)
        assertTrue(breadcrumb.contains("Systems Thinking"))

        // STUDIO (Becoming)
        val nextBecoming = BecomingEngine.applyPracticeAction(
            store = state.becoming ?: com.selfcarehero.nativeapp.domain.BecomingStore(),
            pathwayId = "clarity",
            actionTitle = "Morning quiet audit",
            dateStr = today,
            dedupeSameDayPractice = true
        )
        assertTrue(nextBecoming.totalPracticeCount >= 1)

        // COMPOUNDING: 0-target guard & multi-point analytics
        val emptyMetric = CompoundingMetric(id = "cm_0", goalId = "Focus", unit = "min", baselineValue = 0.0, targetValue = 0.0, currentValue = 0.0)
        val zeroAnalytics = GrowthScienceEngine.computeCompoundingAnalytics(emptyMetric, today)
        assertEquals(0, zeroAnalytics.progressPct)
        assertNull(zeroAnalytics.estimatedDaysToTarget)
        assertEquals(2, zeroAnalytics.sparklinePoints.size)

        val activeMetric = CompoundingMetric(
            id = "cm_1",
            goalId = "Deep Hours",
            unit = "hours",
            baselineValue = 2.0,
            targetValue = 20.0,
            currentValue = 10.0,
            cumulativeHistory = listOf(
                CumulativeHistoryPoint(date = "2026-12-16", delta = 4.0, value = 6.0),
                CumulativeHistoryPoint(date = "2026-12-18", delta = 4.0, value = 10.0)
            )
        )
        val activeAnalytics = GrowthScienceEngine.computeCompoundingAnalytics(activeMetric, today)
        assertEquals(50, activeAnalytics.progressPct)
        assertTrue((activeAnalytics.estimatedDaysToTarget ?: 0) > 0)

        // LIFE_ATLAS
        val atlasItem = LifeAtlasEngine.createItem(
            id = "atlas_1",
            title = "Annual Dental Checkup",
            realm = LifeRealm.DOCS_ADMIN,
            trackerType = LifeTrackerType.CADENCE_DUE,
            cadence = LifeCadence.CUSTOM_DAYS,
            cadenceDays = 180,
            priority = LifePriority.ACTIVE,
            todayStr = today,
            nowMs = CairnTestFixtures.FIXED_EPOCH_MS
        )
        val outcome = LifeAtlasEngine.logProgress(
            items = listOf(atlasItem),
            logs = emptyList(),
            itemId = atlasItem.id,
            todayStr = today,
            nowMs = CairnTestFixtures.FIXED_EPOCH_MS
        )
        assertNotNull(outcome)
        assertTrue(LifeAtlasCatalog.starterPacks.isNotEmpty())
    }

    @Test
    fun xpAndStreakEnginePreservesProtectedRestDayContinuityAcrossSkippedDay() {
        val state = CairnTestFixtures.freshState()
        val habit = state.nodes.first { it.p != "0" }
        val twoDaysAgo = com.selfcarehero.nativeapp.domain.DateTimeUtils.addDays(CairnTestFixtures.FIXED_TODAY, -2)
        val yesterday = com.selfcarehero.nativeapp.domain.DateTimeUtils.addDays(CairnTestFixtures.FIXED_TODAY, -1)

        val withHistory = state.copy(
            ev = state.ev + com.selfcarehero.nativeapp.domain.EventRecord(
                t = CairnTestFixtures.FIXED_EPOCH_MS - 172_800_000L,
                d = twoDaysAgo,
                n = habit.id,
                c = 1,
                x = 15
            ),
            protectedRestDays = state.protectedRestDays.orEmpty() + yesterday
        )

        val streak = com.selfcarehero.nativeapp.domain.XpAndStreakEngine.calculateStreak(
            events = withHistory.ev,
            nodeId = habit.id,
            goal = habit.g,
            protectedRestDays = withHistory.protectedRestDays.orEmpty(),
            clock = CairnTestFixtures.utcClock
        )
        assertTrue(streak >= 1)
    }

    @Test
    fun relationshipEngineCreatesQuickAddTaskWithOptionalLinkedTimeBlock() {
        val (task, block) = com.selfcarehero.nativeapp.domain.RelationshipEngine.createQuickAddTask(
            com.selfcarehero.nativeapp.domain.QuickAddTaskParams(
                title = "Draft Weekly Synthesis",
                pillar = "learn",
                estimatedDurationMinutes = 40,
                scheduledDate = CairnTestFixtures.FIXED_TODAY
            ),
            nowMs = CairnTestFixtures.FIXED_EPOCH_MS
        )
        assertEquals("Draft Weekly Synthesis", task.title)
        assertEquals("learn", task.pillar)
        assertTrue(block == null || block.title == "Draft Weekly Synthesis")
    }
}
