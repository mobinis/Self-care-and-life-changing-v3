package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.AutomaticityPhase
import com.selfcarehero.nativeapp.domain.BreathPhase
import com.selfcarehero.nativeapp.domain.BreathProtocolEngine
import com.selfcarehero.nativeapp.domain.BreathTechniqueId
import com.selfcarehero.nativeapp.domain.CalibrationStatus
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.FeynmanEngine
import com.selfcarehero.nativeapp.domain.FeynmanPromptModeId
import com.selfcarehero.nativeapp.domain.FeynmanReviewChoice
import com.selfcarehero.nativeapp.domain.FocusSessionEngine
import com.selfcarehero.nativeapp.domain.HabitAutomaticityAndCbtEngine
import com.selfcarehero.nativeapp.domain.FocusSessionOutcome
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.LearnItem
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.RecallAttempt
import com.selfcarehero.nativeapp.domain.ReviewPeriodSummary
import com.selfcarehero.nativeapp.domain.RpeIntensityZone
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.WeeklyReviewEntry
import com.selfcarehero.nativeapp.domain.WeeklyStimulusZone
import com.selfcarehero.nativeapp.domain.WorkoutExerciseLog
import com.selfcarehero.nativeapp.domain.WorkoutScienceEngine
import com.selfcarehero.nativeapp.domain.WorkoutSet
import com.selfcarehero.nativeapp.domain.WorkoutSessionRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ScienceEnginesParityTest {

    @Test
    fun breathProtocolsTickThroughFullCyclicSighCycle() {
        val protocol = BreathProtocolEngine.getBreathProtocol(BreathTechniqueId.SIGH)
        assertTrue(protocol.citation.contains("Balban"))
        var state = BreathProtocolEngine.createInitialBreathState(BreathTechniqueId.SIGH)
        assertEquals(BreathPhase.INHALE, state.phase)
        assertEquals(2, state.secondsRemaining)

        // 10 total seconds in Cyclic Sigh: 2s inhale + 1s top-up + 6s exhale + 1s pause
        var completed = false
        for (i in 1..10) {
            val tick = BreathProtocolEngine.tickBreathState(state, BreathTechniqueId.SIGH)
            state = tick.nextState
            if (tick.cycleCompleted) completed = true
        }
        assertTrue("Full 10s Cyclic Sigh should complete 1 cycle", completed)
        assertEquals(1, state.cyclesCompleted)
        assertEquals(BreathPhase.INHALE, state.phase)
        assertEquals(4, BreathProtocolEngine.BREATH_PROTOCOLS.size)
    }

    @Test
    fun workoutScienceEvaluatesWhoDaysSchoenfeldZonesPushPullAndRpe() {
        val nowMs = 1_730_000_000_000L
        val day1 = nowMs - 2 * 86_400_000L
        val day2 = nowMs - 1 * 86_400_000L

        val completed5 = (1..5).map { WorkoutSet(setNumber = it, reps = 10, isCompleted = true) }
        val completed6 = (1..6).map { WorkoutSet(setNumber = it, reps = 8, isCompleted = true) }

        val sessions = listOf(
            WorkoutSessionRecord(
                id = "w1",
                date = "2026-10-24",
                timestamp = day1,
                routineName = "Push A",
                durationMinutes = 35,
                exercises = listOf(
                    WorkoutExerciseLog(exerciseId = "e1", exerciseName = "Push-Up", pattern = "push", sets = completed6),
                    WorkoutExerciseLog(exerciseId = "e2", exerciseName = "Dip", pattern = "push", sets = completed5)
                )
            ),
            WorkoutSessionRecord(
                id = "w2",
                date = "2026-10-25",
                timestamp = day2,
                routineName = "Pull B",
                durationMinutes = 30,
                exercises = listOf(
                    WorkoutExerciseLog(exerciseId = "e3", exerciseName = "Row", pattern = "pull", sets = completed5)
                )
            )
        )

        val report = WorkoutScienceEngine.evaluateWeeklyMuscleBalance(sessions, nowMs = nowMs)
        assertTrue(report.meetsWhoStrengthGuideline)
        assertEquals(2, report.activeStrengthDays)
        assertEquals(11, report.pushSets)
        assertEquals(5, report.pullSets)
        assertTrue((report.pushPullRatio ?: 0.0) > 1.5)
        assertTrue(report.pushPullGuidance.contains("Push-heavy"))

        val chest = report.groups.first { it.label == "Chest" }
        assertEquals(WeeklyStimulusZone.OPTIMAL_10_20, chest.stimulusZone)
        val legs = report.groups.first { it.label == "Legs" }
        assertEquals(WeeklyStimulusZone.UNTRAINED, legs.stimulusZone)

        val warm = WorkoutScienceEngine.getRpeAutoregulationGuidance(5.5)
        assertEquals(RpeIntensityZone.WARMUP, warm.intensityZone)
        val prod = WorkoutScienceEngine.getRpeAutoregulationGuidance(8.0)
        assertEquals(RpeIntensityZone.PRODUCTIVE_RIR, prod.intensityZone)
        val limit = WorkoutScienceEngine.getRpeAutoregulationGuidance(10.0)
        assertEquals(RpeIntensityZone.MAX_EFFORT, limit.intensityZone)
    }

    @Test
    fun feynmanEngineCovers18ModesInterleavingHonestFeedbackAndDunloskyCalibration() {
        assertEquals(18, FeynmanEngine.FEYNMAN_PROMPT_MODES.size)
        assertEquals(6, FeynmanEngine.RECOMMENDED_FEYNMAN_MODES.size)
        assertEquals(12, FeynmanEngine.MORE_FEYNMAN_MODES.size)
        assertEquals(5, FeynmanEngine.SIMPLE_REVIEW_OPTIONS.size)

        val prompt = FeynmanEngine.buildFeynmanPromptText(FeynmanPromptModeId.HOW, "Spaced Repetition")
        assertTrue(prompt.contains("Spaced Repetition"))

        val noRefFeedback = FeynmanEngine.evaluateFeynmanAttempt(
            modeId = FeynmanPromptModeId.DEFINITION,
            topicTitle = "Vagal Tone",
            answer = "Short phrase",
            referenceAnswer = null,
            confidence = 5
        )
        assertFalse(noRefFeedback.hasReference)
        assertNull(noRefFeedback.referenceText)
        assertTrue(noRefFeedback.referenceBanner.contains("Reflection prompt"))
        assertNotNull(noRefFeedback.confidenceNotice)

        val nextDate = FeynmanEngine.computeSimpleNextReviewDate(FeynmanReviewChoice.FEW_DAYS, "2026-11-26")
        assertEquals("2026-11-29", nextDate.nextReviewDate)
        assertEquals(3, nextDate.intervalDays)

        val deck = FeynmanEngine.buildFeynmanTopicDeck(
            learnedItems = listOf(
                LearnedItem(id = "l1", title = "Alpha", domain = "Math", takeaway = "A", nextReviewDate = "2026-11-26"),
                LearnedItem(id = "l2", title = "Beta", domain = "Math", takeaway = "B", nextReviewDate = "2026-11-26"),
                LearnedItem(id = "l3", title = "Gamma", domain = "Bio", takeaway = "C", nextReviewDate = "2026-11-26")
            ),
            learnStack = listOf(
                LearnItem(id = "s1", title = "Delta", category = "Bio", summary = "D", nextReviewDue = "2026-11-26")
            ),
            recallAttempts = emptyList(),
            localDateStr = "2026-11-26"
        )
        val interleaved = FeynmanEngine.interleaveTopicDeck(deck)
        assertEquals(4, interleaved.size)
        assertEquals("Alpha", interleaved[0].title)
        assertEquals("Gamma", interleaved[1].title) // Bio interleaved ahead of second Math card

        val overconfident = listOf(
            RecallAttempt(id = "r1", topicId = "l1", confidence = 5, difficulty = "hard", createdAt = "2026-11-26T08:00:00Z"),
            RecallAttempt(id = "r2", topicId = "l2", confidence = 4, difficulty = "hard", createdAt = "2026-11-26T09:00:00Z"),
            RecallAttempt(id = "r3", topicId = "l3", confidence = 3, difficulty = "ok", createdAt = "2026-11-26T10:00:00Z")
        )
        val cal = FeynmanEngine.computeMetacognitiveCalibration(overconfident)
        assertEquals(CalibrationStatus.WATCH_ILLUSION_OF_KNOWING, cal.status)
        assertEquals(2, cal.overconfidentCount)
    }

    @Test
    fun focusRewardsPlannedVsActualAndWoopIntentionAreDeterministic() {
        val completed = FocusSessionEngine.calculateFocusRewards(45, FocusSessionOutcome.COMPLETED)
        val partly = FocusSessionEngine.calculateFocusRewards(45, FocusSessionOutcome.PARTLY_DONE)
        val interrupted = FocusSessionEngine.calculateFocusRewards(45, FocusSessionOutcome.INTERRUPTED)
        assertTrue(completed.xp > partly.xp)
        assertTrue(partly.xp >= interrupted.xp)
        assertEquals(0, interrupted.coins)

        val comp = FocusSessionEngine.computePlannedVsActualComparison(60, 45, "completed", "Done early")
        assertEquals(-15, comp.differenceMinutes)
        assertEquals("15m under planned duration", comp.differenceLabel)

        val woop = FocusSessionEngine.buildWoopImplementationIntention(
            woopOutcome = "Finish prototype cleanly",
            woopObstacle = "Check social feed mid-morning",
            woopPlan = "Close tab and start 25m timer"
        )
        assertTrue(woop.isComplete)
        assertEquals(
            "If \"Check social feed mid-morning\", then I will \"Close tab and start 25m timer\".",
            woop.ifThenStatement
        )
    }

    @Test
    fun reviewMarkdownExportUsesCairnBrandingAndModelsRoundTripSafely() {
        assertTrue(AnalyticsAndReviewEngine.FRICTION_TAG_OPTIONS.contains("#procrastination"))
        assertTrue(AnalyticsAndReviewEngine.FRICTION_TAG_OPTIONS.contains("#digital_drift"))

        val entry = WeeklyReviewEntry(
            id = "rev_1",
            periodType = "weekly",
            weekStartDate = "2026-11-20",
            weekEndDate = "2026-11-26",
            completedAt = 1_730_000_000_000L,
            winsText = "Kept 5-5 resonance breathing daily",
            frictionTags = listOf("#fatigue"),
            frictionNotes = "Late caffeine on Tuesday",
            vitalityRating = 4,
            nextPeriodCommitments = "Protect morning deep work",
            summary = ReviewPeriodSummary(
                periodType = "weekly",
                startDate = "2026-11-20",
                endDate = "2026-11-26",
                focusMinutesPlanned = 300,
                focusMinutesCompleted = 240,
                focusCompletionRate = 80,
                tasksCompletedCount = 12,
                goalsCompletedCount = 2,
                habitConsistencyPercent = 85,
                bestHabitStreak = 6,
                workoutSessionsCount = 3,
                readingPagesCount = 45,
                screenTimeMinutesTotal = 180,
                intentionalScreenTimePercent = 90,
                averageMoodScore = 3.5
            )
        )
        val md = AnalyticsAndReviewEngine.generateReviewMarkdownExport(entry)
        assertTrue(md.contains("Cairn Offline Life Operating System"))
        assertTrue(md.contains("Kept 5-5 resonance breathing daily"))
        assertFalse("Legacy branding must never appear in markdown export", md.contains("BloomQuest", ignoreCase = true))
        assertFalse("Legacy branding must never appear in markdown export", md.contains("Sanctuary", ignoreCase = true))

        val stateWithNewFields = AppState(
            recallAttempts = listOf(
                RecallAttempt(id = "ra_1", topicId = "t_1", topicTitle = "WOOP", modeId = "how", confidence = 4, difficulty = "ok")
            ),
            futureHorizonPlans = listOf(
                FutureHorizonPlan(
                    id = "fhp_1",
                    title = "Half Marathon",
                    startDate = "2026-12-20",
                    woopOutcome = "Run comfortably",
                    woopObstacle = "Cold mornings",
                    woopPlan = "Lay gear out the night before"
                )
            )
        )
        val encoded = SanctuaryJson.encodeToString(AppState.serializer(), stateWithNewFields)
        val decoded = SanctuaryJson.decodeFromString(AppState.serializer(), encoded)
        assertEquals(1, decoded.recallAttempts?.size)
        assertEquals("Cold mornings", decoded.futureHorizonPlans?.first()?.woopObstacle)

        // Old backup without recallAttempts / woop fields still decodes cleanly
        val legacyStateJson = """{"xp":100,"coins":10}"""
        val legacyDecoded = SanctuaryJson.decodeFromString(AppState.serializer(), legacyStateJson)
        assertNull(legacyDecoded.recallAttempts)
        assertEquals(10, legacyDecoded.coins)
    }

    @Test
    fun staticAppShortcutsXmlAndManifestMetaDataExistAndRouteToMainActivity() {
        val candidates = listOf(File("native/app"), File("."), File("app"), File("../app"))
        val appDir = candidates.first {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        }
        val shortcutsXml = File(appDir, "src/main/res/xml/shortcuts.xml")
        assertTrue("shortcuts.xml must exist", shortcutsXml.exists())
        val shortcutsText = shortcutsXml.readText()
        assertTrue(shortcutsText.contains("android:shortcutId=\"add_block\""))
        assertTrue(shortcutsText.contains("android:shortcutId=\"life_systems\""))
        assertTrue(shortcutsText.contains("android:shortcutId=\"today_check\""))
        assertTrue(shortcutsText.contains("android:shortcutId=\"alarm_health\""))
        assertTrue(shortcutsText.contains("io.github.mobinis.cairn"))

        val manifestText = File(appDir, "src/main/AndroidManifest.xml").readText()
        assertTrue(manifestText.contains("android.app.shortcuts"))
        assertTrue(manifestText.contains("@xml/shortcuts"))
    }

    @Test
    fun lallyAutomaticityAndGollwitzerIntentionsParityTest() {
        val singleGapEvents = listOf(
            EventRecord(d = "2026-11-24", n = "h_water", c = 1)
        )
        val onGapDay = HabitAutomaticityAndCbtEngine.computeHabitAutomaticity(
            singleGapEvents,
            "h_water",
            "2026-11-26"
        )
        assertTrue(onGapDay.singleMissResilient)
        assertTrue(onGapDay.scienceNote.contains("Missing 1 day does not reset habit automaticity", ignoreCase = true))

        val full66 = (0 until 66).map { i ->
            val dateStr = java.time.LocalDate.parse("2026-11-26").minusDays(i.toLong()).toString()
            EventRecord(d = dateStr, n = "h_water", c = 1)
        }
        val asymptotic = HabitAutomaticityAndCbtEngine.computeHabitAutomaticity(full66, "h_water", "2026-11-26")
        assertEquals(66, asymptotic.activeDays66)
        assertEquals(AutomaticityPhase.ASYMPTOTIC, asymptotic.phase)
        assertTrue(asymptotic.automaticityPct >= 95)
        assertTrue(onGapDay.automaticityPct < asymptotic.automaticityPct)

        val formatted = HabitAutomaticityAndCbtEngine.formatImplementationIntention(
            cue = "after morning coffee",
            action = "walk for 10 minutes",
            locationOrTime = "Kitchen"
        )
        assertEquals("If after morning coffee (Kitchen) -> Then walk for 10 minutes", formatted)
    }

    @Test
    fun cbtDistortionFamiliesAndAffectLabelingParityTest() {
        val sample = "Today is a total failure and worst case disaster. It always happens to me. I should have been perfect. Everyone thinks I am behind, I only notice what went wrong, I feel like a failure, and it is all my fault."
        val matches = HabitAutomaticityAndCbtEngine.analyzeJournalThoughtPatterns(sample)
        assertEquals(8, matches.size)

        val tagged = HabitAutomaticityAndCbtEngine.appendAffectLabelPrefix(
            "Working through backlog",
            HabitAutomaticityAndCbtEngine.AFFECT_LABELS[0]
        )
        assertEquals("Affect label: Overwhelmed — Working through backlog", tagged)

        val replaced = HabitAutomaticityAndCbtEngine.appendAffectLabelPrefix(
            tagged,
            HabitAutomaticityAndCbtEngine.AFFECT_LABELS[6]
        )
        assertEquals("Affect label: Steady — Working through backlog", replaced)
    }

    @Test
    fun ultradianAndVigilanceRestorativeBreakParityTest() {
        assertEquals(5, FocusSessionEngine.getRestorativeBreakRecommendation(25).breakMinutes)
        assertEquals(15, FocusSessionEngine.getRestorativeBreakRecommendation(55).breakMinutes)
        assertEquals(20, FocusSessionEngine.getRestorativeBreakRecommendation(95).breakMinutes)
        assertEquals("essential", FocusSessionEngine.getRestorativeBreakRecommendation(95).urgency)
    }
}

