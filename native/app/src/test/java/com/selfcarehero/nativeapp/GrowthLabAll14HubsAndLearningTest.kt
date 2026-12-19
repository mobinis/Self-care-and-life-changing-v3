package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.BecomingEngine
import com.selfcarehero.nativeapp.domain.BecomingPractice
import com.selfcarehero.nativeapp.domain.CompoundingMetric
import com.selfcarehero.nativeapp.domain.CourseAndLearningProgressionEngine
import com.selfcarehero.nativeapp.domain.CumulativeHistoryPoint
import com.selfcarehero.nativeapp.domain.DateTimeUtils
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
import com.selfcarehero.nativeapp.domain.MajorMuscleGroup
import com.selfcarehero.nativeapp.domain.MindMapEngine
import com.selfcarehero.nativeapp.domain.QuickAddTaskParams
import com.selfcarehero.nativeapp.domain.RelationshipEngine
import com.selfcarehero.nativeapp.domain.RewardActionKind
import com.selfcarehero.nativeapp.domain.RpeIntensityZone
import com.selfcarehero.nativeapp.domain.SM2ReviewInput
import com.selfcarehero.nativeapp.domain.SharedTag
import com.selfcarehero.nativeapp.domain.SpacedRepetitionEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingAlmanacEngine
import com.selfcarehero.nativeapp.domain.UnplannedTimeLog
import com.selfcarehero.nativeapp.domain.VirtueEngine
import com.selfcarehero.nativeapp.domain.WorkoutExerciseLog
import com.selfcarehero.nativeapp.domain.WorkoutScienceEngine
import com.selfcarehero.nativeapp.domain.WorkoutSessionRecord
import com.selfcarehero.nativeapp.domain.WorkoutSet
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.ui.GrowthHub
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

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
        val domains = state.connectedDomains.orEmpty()
        val cycles = state.transformationCycles.orEmpty()
        val goals = state.connectedGoals.orEmpty()
        val scienceSummary = GrowthScienceEngine.computeTransformationScience(domains, cycles, goals)
        assertEquals(domains.size, scienceSummary.totalDomains)
        assertTrue(scienceSummary.stageOfChange.isNotBlank())

        // 2. ROADMAP
        assertTrue(goals.isNotEmpty() || state.nodes.isNotEmpty())

        // 3. BODY (Calisthenics & WorkoutScienceEngine)
        assertTrue(state.exerciseLibrary.isNotEmpty() || state.workoutTemplates.isNotEmpty())
        val workoutReport = WorkoutScienceEngine.evaluateWeeklyMuscleBalance(
            sessions = listOf(
                WorkoutSessionRecord(
                    id = "ws_1",
                    date = DateTimeUtils.addDays(today, -2),
                    timestamp = CairnTestFixtures.FIXED_EPOCH_MS - 172_800_000L,
                    routineName = "Upper Balance",
                    durationMinutes = 35,
                    exercises = listOf(
                        WorkoutExerciseLog(
                            exerciseId = "ex_push",
                            exerciseName = "Push-ups",
                            pattern = "push",
                            sets = listOf(
                                WorkoutSet(setNumber = 1, reps = 12, isCompleted = true),
                                WorkoutSet(setNumber = 2, reps = 12, isCompleted = true)
                            )
                        )
                    )
                ),
                WorkoutSessionRecord(
                    id = "ws_2",
                    date = today,
                    timestamp = CairnTestFixtures.FIXED_EPOCH_MS,
                    routineName = "Pull Focus",
                    durationMinutes = 30,
                    exercises = listOf(
                        WorkoutExerciseLog(
                            exerciseId = "ex_pull",
                            exerciseName = "Inverted Row",
                            pattern = "pull",
                            sets = listOf(
                                WorkoutSet(setNumber = 1, reps = 10, isCompleted = true),
                                WorkoutSet(setNumber = 2, reps = 10, isCompleted = true)
                            )
                        )
                    )
                )
            ),
            nowMs = CairnTestFixtures.FIXED_EPOCH_MS,
            zoneId = ZoneOffset.UTC
        )
        assertTrue(workoutReport.meetsWhoStrengthGuideline)
        assertEquals(2, workoutReport.pushSets)
        assertEquals(2, workoutReport.pullSets)
        assertTrue(workoutReport.groups.any { it.group == MajorMuscleGroup.CHEST && it.weeklySets >= 2 })
        assertEquals(RpeIntensityZone.PRODUCTIVE_RIR, WorkoutScienceEngine.getRpeAutoregulationGuidance(8.0).intensityZone)

        // 4. LAB (Progression Lab & Rewards)
        val initialXp = XpAndStreakEngine.computeProgression(state.ev).totalXp
        val rewarded = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state,
            kind = RewardActionKind.HABIT_CHECK,
            rawXp = 25,
            rawCoins = 5,
            eventNodeId = "b1",
            idempotencyKey = "lab_check_$today",
            todayStr = today,
            nowMs = CairnTestFixtures.FIXED_EPOCH_MS
        )
        assertTrue(rewarded.xpAwarded > 0)
        assertTrue(rewarded.coinsAwarded > 0)
        assertTrue(XpAndStreakEngine.computeProgression(rewarded.nextState.ev).totalXp > initialXp)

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
        val initialXp = XpAndStreakEngine.computeProgression(state.ev).totalXp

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
        assertTrue(FeynmanEngine.FEYNMAN_PROMPT_MODES.isNotEmpty())
        assertEquals(4, FeynmanReviewChoice.entries.size)

        // LIBRARY
        val starterCourses = CourseAndLearningProgressionEngine.starterCourses(CairnTestFixtures.FIXED_EPOCH_MS)
        assertTrue(starterCourses.isNotEmpty())
        val firstCourse = starterCourses.first()
        val incompleteLesson = firstCourse.modules.flatMap { it.lessons }.first { !it.completed }
        val lessonOutcome = CourseAndLearningProgressionEngine.applyCourseLessonToggleCascade(
            state = state.copy(courses = starterCourses),
            courseId = firstCourse.id,
            lessonId = incompleteLesson.id,
            todayStr = today,
            nowMs = CairnTestFixtures.FIXED_EPOCH_MS
        )
        assertTrue(lessonOutcome.xpDelta > 0)
        assertTrue(XpAndStreakEngine.computeProgression(lessonOutcome.nextState.ev).totalXp > initialXp)
        assertTrue(lessonOutcome.nextState.courses.orEmpty().first { it.id == firstCourse.id }.studyMinutesLogged > firstCourse.studyMinutesLogged)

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
        val withPathway = BecomingEngine.createPathway(
            state = state,
            domainKey = "clarity",
            domainName = "Clarity & Presence",
            icon = "sparkles",
            meaningFocus = "habits",
            valuesWhy = "Calm morning grounding",
            directionStatement = "Practice brief daily stillness before screens",
            boundaryNote = "No pressure on rest days",
            initialPractice = BecomingPractice(
                id = "bp_clarity_1",
                title = "Morning quiet audit",
                minimumAction = "Take 3 slow breaths at desk",
                standardAction = "10m quiet desk audit",
                durationMinutes = 10
            ),
            todayStr = today,
            nowMs = CairnTestFixtures.FIXED_EPOCH_MS
        )
        val pathway = withPathway.becomingPathways.orEmpty().first { it.domainKey == "clarity" }
        val firstOutcome = BecomingEngine.applyPracticeAction(
            state = withPathway,
            pathwayId = pathway.id,
            practiceId = "bp_clarity_1",
            actionType = "done",
            todayStr = today,
            nowMs = CairnTestFixtures.FIXED_EPOCH_MS + 1_000L,
            dedupeSameDayPractice = true
        )
        assertNotNull(firstOutcome)
        assertTrue(firstOutcome!!.xpAwarded > 0)
        assertEquals(1, firstOutcome.nextState.becomingLogs.orEmpty().count { it.pathwayId == pathway.id })
        val dedupedOutcome = BecomingEngine.applyPracticeAction(
            state = firstOutcome.nextState,
            pathwayId = pathway.id,
            practiceId = "bp_clarity_1",
            actionType = "done",
            todayStr = today,
            nowMs = CairnTestFixtures.FIXED_EPOCH_MS + 2_000L,
            dedupeSameDayPractice = true
        )
        assertNotNull(dedupedOutcome)
        assertEquals(0, dedupedOutcome!!.xpAwarded)
        assertEquals(firstOutcome.nextState.becomingLogs.orEmpty().size, dedupedOutcome.nextState.becomingLogs.orEmpty().size)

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
        val twoDaysAgo = DateTimeUtils.addDays(CairnTestFixtures.FIXED_TODAY, -2)
        val yesterday = DateTimeUtils.addDays(CairnTestFixtures.FIXED_TODAY, -1)

        val baseWithTokens = state.copy(restDayTokens = 2, usedRestDays = emptyList())
        val afterRest = XpAndStreakEngine.useRestDayToken(baseWithTokens, yesterday)
        assertNotNull(afterRest)
        assertEquals(1, afterRest!!.restDayTokens)
        assertTrue(afterRest.usedRestDays.contains(yesterday))
        assertTrue(afterRest.dailyThreeStreak.cur >= baseWithTokens.dailyThreeStreak.cur + 1)

        // Re-using a token for the same date is a safe no-op without burning a second token
        val idempotentRest = XpAndStreakEngine.useRestDayToken(afterRest, yesterday)
        assertEquals(1, idempotentRest?.restDayTokens)

        val heatmap = TimeBlockingAlmanacEngine.buildYearHeatmap(
            tasks = listOf(
                TimeBlockTask(
                    id = "tb_two_days_ago",
                    title = "Deep Focus Session",
                    category = "deep-work",
                    estimatedDurationMinutes = 30,
                    actualDurationMinutes = 30,
                    scheduledTime = "09:00",
                    date = twoDaysAgo,
                    inTimeline = true,
                    completed = true,
                    status = "completed"
                )
            ),
            todayStr = CairnTestFixtures.FIXED_TODAY,
            unplannedLogs = listOf(
                UnplannedTimeLog(
                    id = "upl_rest_yesterday",
                    date = yesterday,
                    durationMinutes = 0,
                    title = "Protected Rest Day",
                    outcome = "recovery"
                )
            ),
            numWeeks = 12
        )
        assertEquals(1, heatmap.protectedRestDays)
        assertTrue(heatmap.currentContinuityStreak >= 2)
    }

    @Test
    fun relationshipEngineCreatesQuickAddTaskWithOptionalLinkedTimeBlock() {
        val (task, block) = RelationshipEngine.createQuickAddTask(
            QuickAddTaskParams(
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
