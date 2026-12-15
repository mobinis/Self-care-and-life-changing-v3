package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.CompoundingMetric
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.ExerciseItem
import com.selfcarehero.nativeapp.domain.ExercisePersonalBest
import com.selfcarehero.nativeapp.domain.ExplorationItem
import com.selfcarehero.nativeapp.domain.ExplorationSubtask
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.MeasurableTarget
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RelationshipContact
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.RoadmapStep
import com.selfcarehero.nativeapp.domain.ScreenTimeAppUsage
import com.selfcarehero.nativeapp.domain.TargetMilestone
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.WorkoutExerciseLog
import com.selfcarehero.nativeapp.domain.WorkoutRoutineExercise
import com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine
import com.selfcarehero.nativeapp.domain.EcosystemRippleEvent
import com.selfcarehero.nativeapp.domain.WorkoutRoutineTemplate
import com.selfcarehero.nativeapp.domain.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WholeAppSynergyAndOverhaulTest {

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(File("native/app"), File("."), File("app"), File("../app"))
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory")
    }

    private fun readMainSource(relativePath: String): String {
        val file = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/$relativePath")
        assertTrue("Expected source file to exist: $relativePath", file.exists())
        return file.readText()
    }

    @Test
    fun computeTargetStatusHandlesAccumulationAndReductionCeilings() {
        val accum = MeasurableTarget(
            id = "t_acc",
            title = "Daily Deep Reading",
            type = "quantity",
            unit = "pages",
            targetValue = 20.0,
            currentProgress = 15.0
        )
        val accumEval = CrossHubSynergyEngine.computeTargetStatus(accum)
        assertFalse(accumEval.isReduction)
        assertEquals(75, accumEval.pct)
        assertFalse(accumEval.isReached)

        val underCeiling = MeasurableTarget(
            id = "t_red_ok",
            title = "Unplanned Screen Time Ceiling",
            type = "reduction",
            unit = "min",
            targetValue = 45.0,
            currentProgress = 30.0,
            isReductionTarget = true
        )
        val underEval = CrossHubSynergyEngine.computeTargetStatus(underCeiling)
        assertTrue(underEval.isReduction)
        assertTrue(underEval.isUnderCeiling)
        assertTrue(underEval.isReached)

        val overCeiling = underCeiling.copy(currentProgress = 60.0)
        val overEval = CrossHubSynergyEngine.computeTargetStatus(overCeiling)
        assertFalse(overEval.isUnderCeiling)
        assertFalse(overEval.isReached)
    }

    @Test
    fun workoutCompletionDetectsPrAndUpdatesTargetsCompoundingSkillAndTimeBlock() {
        val today = "2026-12-14"
        val nowMs = 1_765_700_000_000L
        val ex = ExerciseItem(
            id = "ex_pushup",
            name = "Push-Ups",
            pattern = "push",
            personalBest = ExercisePersonalBest(maxReps = 12, maxWeightKg = 0.0, bestVolumeKg = 0.0)
        )
        val tpl = WorkoutRoutineTemplate(
            id = "wt_push",
            name = "Push Strength",
            linkedSkillId = "sk_str",
            linkedTargetId = "tgt_reps",
            exercises = listOf(WorkoutRoutineExercise(exerciseId = "ex_pushup", sets = 2, targetReps = 15))
        )
        val tgt = MeasurableTarget(
            id = "tgt_reps",
            title = "Push Volume",
            category = "fitness",
            unit = "reps",
            targetValue = 50.0,
            currentProgress = 10.0,
            milestones = listOf(TargetMilestone("m1", "Hit 30 reps", 30.0))
        )
        val comp = CompoundingMetric(id = "cm_1", goalId = "Strength reps", unit = "reps", targetValue = 100.0, currentValue = 10.0)
        val skill = NodeItem(id = "sk_str", n = "Calisthenics")
        val tb = TimeBlockTask(
            id = "tb_wo",
            title = "Push Strength",
            category = "health",
            date = today,
            scheduledTime = "08:00",
            estimatedDurationMinutes = 30,
            linkedEntityType = "workout_template",
            linkedEntityId = "wt_push"
        )
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(AppState()).copy(tasks = listOf(tb))
        val initial = TimeBlockingEngine.syncTimeBlockingToAppState(
            tbState,
            AppState(
                exerciseLibrary = listOf(ex),
                workoutTemplates = listOf(tpl),
                measurableTargets = listOf(tgt),
                compoundingMetrics = listOf(comp),
                nodes = listOf(skill)
            ),
            nowMs
        )

        val logs = listOf(
            WorkoutExerciseLog(
                exerciseId = "ex_pushup",
                exerciseName = "Push-Ups",
                sets = listOf(
                    WorkoutSet(setNumber = 1, reps = 16, weightKg = 0.0, isCompleted = true),
                    WorkoutSet(setNumber = 2, reps = 14, weightKg = 0.0, isCompleted = true)
                )
            )
        )
        val res = CrossHubSynergyEngine.applyWorkoutCompletedCascade(
            state = initial,
            routineName = "Push Strength",
            routineId = "wt_push",
            durationMinutes = 32,
            exercises = logs,
            notes = "Felt crisp",
            overallRpe = 8.0,
            todayStr = today,
            nowMs = nowMs
        )

        val next = res.nextState
        assertEquals(16, next.exerciseLibrary.first().personalBest?.maxReps)
        assertTrue(res.triggeredLinks.any { it.contains("New PR") })
        assertEquals(40.0, next.measurableTargets.first().currentProgress, 0.01)
        assertTrue(next.measurableTargets.first().milestones.first().isCompleted)
        assertEquals(40.0, next.compoundingMetrics.orEmpty().first().currentValue, 0.01)
        assertTrue(next.ev.any { it.n == "sk_str" && it.d == today })
        assertTrue(next.timeBlocks.orEmpty().first().completed)
    }

    @Test
    fun readingRoadmapDigitalAndImpactCascadesSyncLinkedEntities() {
        val today = "2026-12-14"
        val nowMs = 1_765_700_000_000L
        val book = BookResourceItem(id = "bk_1", title = "Deep Work", totalPages = 200, pagesRead = 20, status = "reading")
        val readTarget = MeasurableTarget(id = "t_read", title = "Daily Reading", category = "reading", unit = "pages", targetValue = 30.0)
        val readHabit = NodeItem(id = "n_read", n = "Daily Reading")
        val rmGoal = RoadmapGoal(id = "rg_1", title = "Ship Focus System", status = "planned")
        val rmStep = RoadmapStep(id = "rs_1", goalId = "rg_1", title = "Outline chapters")
        val rmTarget = MeasurableTarget(id = "t_rm", title = "Roadmap Steps", category = "learning", unit = "steps", targetValue = 3.0, linkedRoadmapGoalId = "rg_1")
        val screenApp = ScreenTimeAppUsage(id = "app_yt", name = "YouTube", dailyCeilingMinutes = 30, isDoomscrollRisk = true)
        val screenTarget = MeasurableTarget(id = "t_scr", title = "Screen Ceiling", category = "digital", type = "reduction", unit = "min", targetValue = 45.0, isReductionTarget = true)
        val contact = RelationshipContact(id = "rel_1", name = "Amina", targetCadenceDays = 7, lastCheckInDate = "")
        val impactTarget = MeasurableTarget(id = "t_imp", title = "Daily Kindness", category = "impact", unit = "deeds", targetValue = 3.0)

        val base = AppState(
            bookResources = listOf(book),
            measurableTargets = listOf(readTarget, rmTarget, screenTarget, impactTarget),
            nodes = listOf(readHabit),
            roadmapGoals = listOf(rmGoal),
            roadmapSteps = listOf(rmStep),
            screenTimeApps = listOf(screenApp),
            relationshipContacts = listOf(contact)
        )

        val afterRead = CrossHubSynergyEngine.applyReadingLoggedCascade(base, "bk_1", 25, 30, "Clarity precedes mastery", today, nowMs).nextState
        assertEquals(45, afterRead.bookResources.first().pagesRead)
        assertEquals(25.0, afterRead.measurableTargets.first { it.id == "t_read" }.currentProgress, 0.01)
        assertTrue(afterRead.ev.any { it.n == "n_read" && it.d == today })

        val afterStep = CrossHubSynergyEngine.applyRoadmapStepToggleCascade(afterRead, "rs_1", today, nowMs + 100).nextState
        assertTrue(afterStep.roadmapSteps.first().isCompleted)
        assertEquals("completed", afterStep.roadmapGoals.first().status)
        assertEquals(1.0, afterStep.measurableTargets.first { it.id == "t_rm" }.currentProgress, 0.01)

        val screenRes = CrossHubSynergyEngine.applyDigitalSessionCascade(afterStep, "YouTube", 25, false, "Boredom", null, today, nowMs + 200)
        assertTrue(screenRes.urgeRiskTriggered)
        assertEquals(25.0, screenRes.nextState.measurableTargets.first { it.id == "t_scr" }.currentProgress, 0.01)

        val afterRel = CrossHubSynergyEngine.applyRelationshipCheckInCascade(screenRes.nextState, "rel_1", "call", "Caught up", today, nowMs + 300).nextState
        assertEquals(today, afterRel.relationshipContacts.first().lastCheckInDate)
        assertEquals(1, afterRel.relationshipContacts.first().totalCheckIns)
        assertEquals(1.0, afterRel.measurableTargets.first { it.id == "t_imp" }.currentProgress, 0.01)

        val afterDeed = CrossHubSynergyEngine.applyGoodDeedCascade(afterRel, "Helped neighbor", "community", "Sam", null, 5, today, nowMs + 400).nextState
        assertEquals(2.0, afterDeed.measurableTargets.first { it.id == "t_imp" }.currentProgress, 0.01)
    }

    @Test
    fun timeBlockBackCascadeAndExplorationMultiConvertWorkCleanly() {
        val today = "2026-12-14"
        val nowMs = 1_765_700_000_000L
        val exp = ExplorationItem(
            id = "exp_1",
            title = "Learn Sketching",
            description = "Perspective basics",
            timeEstimateMinutes = 25,
            subtasks = listOf(ExplorationSubtask("sub_1", "Buy sketchbook", completed = false))
        )
        val blockExp = TimeBlockTask(
            id = "tb_exp",
            title = "Sketch prep",
            date = today,
            linkedEntityType = "exploration",
            linkedEntityId = "exp_1"
        )
        val state = AppState(explorationItems = listOf(exp))

        val backRes = CrossHubSynergyEngine.applyTimeBlockCompletedBackCascade(state, blockExp, today, nowMs).nextState
        assertTrue(backRes.explorationItems.orEmpty().first().subtasks.first().completed)
        assertEquals("active", backRes.explorationItems.orEmpty().first().status)

        val convertedRoadmap = CrossHubSynergyEngine.applyExplorationMultiConvert(backRes, "exp_1", "roadmap_goal", nowMs + 10, today).nextState
        assertTrue(convertedRoadmap.roadmapGoals.any { it.id == "rg_exp_exp_1" })

        val state2 = AppState(explorationItems = listOf(exp.copy(id = "exp_2")))
        val convertedTarget = CrossHubSynergyEngine.applyExplorationMultiConvert(state2, "exp_2", "progression_target", nowMs + 20, today).nextState
        assertTrue(convertedTarget.measurableTargets.any { it.title == "Learn Sketching" })
    }

    @Test
    fun todayActionsInsightsCorrelationsAndScreenOverhaulContractsExist() {
        val today = "2026-12-14"
        val sample = AppState(
            bookResources = listOf(BookResourceItem(id = "b1", title = "Make It Stick", totalPages = 100, pagesRead = 20, status = "reading")),
            roadmapGoals = listOf(RoadmapGoal(id = "rg1", title = "Memory")),
            roadmapSteps = listOf(RoadmapStep(id = "rs1", goalId = "rg1", title = "Quiz ch1")),
            jr = listOf(JournalEntry(id = "j1", d = today, m = 4, t = "Strong morning")),
            ev = listOf(EventRecord(t = 1L, d = today, n = "n1", c = 1, x = 10))
        )
        val actions = CrossHubSynergyEngine.computeTodayCrossHubActions(sample, today)
        assertTrue(actions.any { it.routeKind == "reading" })
        assertTrue(actions.any { it.routeKind == "roadmap" })
        val correlations = CrossHubSynergyEngine.computeCrossDomainCorrelations(sample, today)
        assertTrue(correlations.isNotEmpty())

        val roadmapSrc = readMainSource("ui/screens/RoadmapHubOverhaul.kt")
        assertTrue(roadmapSrc.contains("RoadmapGoalEditorDialog("))
        assertTrue(roadmapSrc.contains("ScheduleEntityBlockDialog("))

        val labSrc = readMainSource("ui/screens/ProgressionLabOverhaul.kt")
        assertTrue(labSrc.contains("TargetEditorDialog("))

        val wellbeingSrc = readMainSource("ui/screens/ElevatedWellbeingAndImpactHubs.kt")
        assertTrue(wellbeingSrc.contains("DigitalWellbeingFullHubSection("))
        assertTrue(wellbeingSrc.contains("ImpactAndRelationshipsFullHubSection("))

        val growthSrc = readMainSource("ui/screens/GrowthScreen.kt")
        assertTrue(growthSrc.contains("saveVideoStudyNote("))
        assertTrue(growthSrc.contains("convertExplorationToKind("))

        val todaySrc = readMainSource("ui/screens/TodayScreen.kt")
        assertTrue(todaySrc.contains("cross-hub-actions"))

        val tbModalsSrc = readMainSource("ui/screens/TimeBlockingModals.kt")
        assertTrue(tbModalsSrc.contains("Import Planned Action"))

        val insightsSrc = readMainSource("ui/screens/InsightsScreen.kt")
        assertTrue(insightsSrc.contains("insights_cross_domain_correlations"))
    }

    @Test
    fun ecosystemCascadesAndUndoEngineWorksAcrossHubs() {
        val today = "2026-12-14"
        val nowMs = 1770000000000L
        val habitNode = NodeItem(
            id = "h1",
            p = "root",
            e = "💧",
            n = "Hydrate",
            k = "habit",
            g = 1,
            nature = "build",
            importance = "high"
        )
        val linkedTarget = MeasurableTarget(
            id = "t1",
            title = "Hydration Target",
            type = "quantity",
            unit = "cups",
            targetValue = 8.0,
            currentProgress = 2.0,
            linkedSkillId = "h1"
        )
        val initial = AppState(
            nodes = listOf(habitNode),
            measurableTargets = listOf(linkedTarget),
            ev = emptyList(),
            coins = 10,
            ecosystemFeed = emptyList()
        )

        // 1. Habit toggled cascade
        val habitCascade = EcosystemCascadeAndUndoEngine.applyHabitToggledCascade(
            state = initial,
            habitId = "h1",
            customXp = 25,
            nowMs = nowMs,
            todayStr = today
        )
        assertTrue(habitCascade.ripple.xpDelta >= 25)
        assertEquals(1, habitCascade.nextState.ecosystemFeed.orEmpty().size)
        val ripple = habitCascade.nextState.ecosystemFeed!!.first()
        assertEquals("habit", ripple.sourceHub)
        assertTrue(ripple.affectedHubs.contains("habits"))
        assertTrue(ripple.affectedHubs.contains("targets"))
        assertTrue(habitCascade.nextState.ev.isNotEmpty())

        // 2. Undo rollback
        val snapshot = EcosystemCascadeAndUndoEngine.capturePreRippleSnapshot(initial, ripple.id)
        val undoneState = EcosystemCascadeAndUndoEngine.applyUndoSnapshot(
            currentState = habitCascade.nextState,
            snapshot = snapshot,
            rippleId = ripple.id
        )
        assertEquals(0, undoneState.ev.size)
        assertTrue(undoneState.ecosystemFeed.orEmpty().first().isUndone)

        // 3. Focus Session Completed Cascade with linked block
        val block = TimeBlockTask(
            id = "tb1",
            title = "Deep Writing",
            date = today,
            category = "work",
            scheduledTime = "10:00",
            estimatedDurationMinutes = 30,
            actualDurationMinutes = 0
        )
        val stateWithBlock = initial.copy(timeBlocks = listOf(block))
        val focusCascade = EcosystemCascadeAndUndoEngine.applyFocusSessionCompletedCascade(
            state = stateWithBlock,
            blockId = "tb1",
            focusMinutes = 25,
            title = "Deep Writing",
            targetMinutes = 25,
            outcome = "completed",
            nowMs = nowMs + 1000,
            todayStr = today
        )
        assertTrue(focusCascade.nextState.timeBlocks.orEmpty().first().completed)
        assertEquals(25, focusCascade.nextState.timeBlocks.orEmpty().first().actualDurationMinutes)
        assertEquals("focus", focusCascade.ripple.sourceHub)
        assertTrue(focusCascade.nextState.ecosystemFeed.orEmpty().any { it.sourceHub == "focus" })

        // 4. Low-energy day adaptation
        val tb1 = TimeBlockTask(id = "b1", title = "Light reading", date = today, category = "study", scheduledTime = "14:00", minimumTitle = "Read 1 page", standardTitle = "Read 20 pages", completed = false)
        val tb2 = TimeBlockTask(id = "b2", title = "Heavy gym", date = today, category = "body", scheduledTime = "16:00", completed = true)
        val stateWithBlocks = initial.copy(timeBlocks = listOf(tb1, tb2))
        val adapted = EcosystemCascadeAndUndoEngine.applyLowEnergyDayAdaptation(
            state = stateWithBlocks,
            enableLowEnergy = true,
            nowMs = nowMs + 2000,
            todayStr = today
        )
        assertTrue(adapted.mvdModeEnabled == true)
        val adaptedB1 = adapted.timeBlocks.orEmpty().first { it.id == "b1" }
        assertEquals("Read 1 page", adaptedB1.title)
        val restored = EcosystemCascadeAndUndoEngine.applyLowEnergyDayAdaptation(
            state = adapted,
            enableLowEnergy = false,
            nowMs = nowMs + 2500,
            todayStr = today
        )
        assertEquals("Read 20 pages", restored.timeBlocks.orEmpty().first { it.id == "b1" }.title)
    }

    @Test
    fun habitDeltaBreathRecallAndEveningDigestWorkCleanlyWithModels() {
        val today = "2026-12-14"
        val nowMs = 1_770_000_000_000L
        val habitNode = NodeItem(id = "h_water", p = "root", n = "Hydrate", k = "count", g = 4)
        val base = AppState(
            nodes = listOf(habitNode),
            roadmapSteps = listOf(
                RoadmapStep(id = "rs_done", goalId = "g1", title = "Finish outline", isCompleted = true, updatedAt = nowMs)
            )
        )

        val plusTwo = EcosystemCascadeAndUndoEngine.applyHabitDeltaCascade(base, "h_water", delta = 2, nowMs = nowMs, todayStr = today)
        assertEquals(2, plusTwo.nextState.ev.filter { it.n == "h_water" && it.d == today }.sumOf { it.c })
        assertTrue(plusTwo.ripple.xpDelta >= 10)

        val minusOne = EcosystemCascadeAndUndoEngine.applyHabitDeltaCascade(plusTwo.nextState, "h_water", delta = -1, nowMs = nowMs + 100, todayStr = today)
        assertEquals(1, minusOne.nextState.ev.filter { it.n == "h_water" && it.d == today }.sumOf { it.c })

        val breath = EcosystemCascadeAndUndoEngine.applyBreathPacerCascade(minusOne.nextState, cycleCount = 1, xpReward = 10, nowMs = nowMs + 200, todayStr = today)
        assertEquals("breath", breath.ripple.sourceHub)
        assertTrue(breath.nextState.ev.any { it.n == "breath_pacer" && it.x == 10 })

        val recall = EcosystemCascadeAndUndoEngine.applyRecallReviewedCascade(breath.nextState, topicId = "missing_id", score = 5, topicTitleOverride = "Chunking", nowMs = nowMs + 300, todayStr = today)
        assertEquals("recall", recall.ripple.sourceHub)
        assertTrue(recall.ripple.summary.contains("Chunking"))

        val digest = EcosystemCascadeAndUndoEngine.buildEveningReflectionDigest(recall.nextState, todayStr = today)
        assertTrue(digest.contains("Today's Ecosystem Highlights ($today)"))
    }
}
