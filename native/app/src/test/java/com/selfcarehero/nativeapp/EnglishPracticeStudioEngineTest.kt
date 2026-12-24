package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.EnglishFlagshipCurriculumCatalog
import com.selfcarehero.nativeapp.domain.EnglishPracticeStudioEngine
import com.selfcarehero.nativeapp.domain.EnglishPracticeStudioState
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EnglishPracticeStudioEngineTest {

    @Test
    fun flagshipCurriculumHasCoherentSixLevelsTwelveModulesTwelveScenariosAndSixteenPlaybooks() {
        assertEquals(6, EnglishFlagshipCurriculumCatalog.LEVELS.size)
        assertEquals(12, EnglishFlagshipCurriculumCatalog.MODULES.size)
        assertEquals(25, EnglishFlagshipCurriculumCatalog.LESSONS.size)
        assertEquals(12, EnglishFlagshipCurriculumCatalog.CONVERSATION_SCENARIOS.size)
        assertEquals(16, EnglishFlagshipCurriculumCatalog.PLAYBOOK_GUIDES.size)
        assertEquals(6, EnglishFlagshipCurriculumCatalog.DIMENSIONS.size)

        val integrityIssues = EnglishFlagshipCurriculumCatalog.validateCurriculumIntegrity()
        assertTrue("Curriculum integrity issues: $integrityIssues", integrityIssues.isEmpty())

        EnglishFlagshipCurriculumCatalog.LESSONS.forEach { lesson ->
            assertTrue("Objective required for ${lesson.id}", lesson.objective.isNotBlank())
            assertTrue("Examples required for ${lesson.id}", lesson.examples.isNotEmpty())
            assertTrue("Mistake contrasts required for ${lesson.id}", lesson.commonMistakes.isNotEmpty())
            assertTrue("Speaking cue model lines required for ${lesson.id}", lesson.speakingCue.modelLines.isNotEmpty())
            assertTrue("Exercises required for ${lesson.id}", lesson.exercises.isNotEmpty())
            assertTrue("Low energy tip required for ${lesson.id}", lesson.lowEnergyTip.isNotBlank())
        }

        EnglishFlagshipCurriculumCatalog.CONVERSATION_SCENARIOS.forEach { scenario ->
            assertTrue("At least 3 turns required in ${scenario.id}", scenario.turns.size >= 3)
            scenario.turns.forEach { turn ->
                assertTrue("At least 1 choice required in ${scenario.id} turn ${turn.turnIndex}", turn.choices.isNotEmpty())
                assertTrue("At least 1 strong choice required in ${scenario.id} turn ${turn.turnIndex}", turn.choices.any { it.isStrongChoice })
            }
        }
    }

    @Test
    fun exerciseEvaluationRequiresValidInputQueuesMistakesAndRetryPreservesHistory() {
        val initial = EnglishPracticeStudioState()
        val blankRes = EnglishPracticeStudioEngine.evaluateExerciseSubmission(
            studio = initial,
            lessonId = "l_1_greet_open",
            exerciseId = "ex_l1_1_c",
            submittedInput = "   ",
            todayStr = "2026-12-22",
            nowMs = 1_000L
        )
        assertFalse(blankRes.isCorrect)
        assertFalse(blankRes.addedReviewItem)

        // Wrong choice triggers honest feedback + queues review item
        val wrongRes = EnglishPracticeStudioEngine.evaluateExerciseSubmission(
            studio = initial,
            lessonId = "l_1_greet_open",
            exerciseId = "ex_l1_1_c",
            submittedInput = "a",
            todayStr = "2026-12-22",
            nowMs = 2_000L
        )
        assertFalse(wrongRes.isCorrect)
        assertTrue(wrongRes.addedReviewItem)
        assertEquals(1, wrongRes.nextStudio.reviewQueue.size)
        assertEquals(1, wrongRes.nextStudio.lessonProgressById["l_1_greet_open"]?.attemptsCount)

        // Retry clears current answer without deleting review history or attemptsCount
        val retried = EnglishPracticeStudioEngine.retryExerciseWithoutLosingHistory(
            studio = wrongRes.nextStudio,
            lessonId = "l_1_greet_open",
            exerciseId = "ex_l1_1_c"
        )
        assertNull(retried.lessonProgressById["l_1_greet_open"]?.exerciseAnswers?.get("ex_l1_1_c"))
        assertEquals(1, retried.lessonProgressById["l_1_greet_open"]?.attemptsCount)
        assertEquals(1, retried.reviewQueue.size)

        // Submitting correct choice passes cleanly
        val rightRes = EnglishPracticeStudioEngine.evaluateExerciseSubmission(
            studio = retried,
            lessonId = "l_1_greet_open",
            exerciseId = "ex_l1_1_c",
            submittedInput = "b",
            todayStr = "2026-12-22",
            nowMs = 3_000L
        )
        assertTrue(rightRes.isCorrect)
        assertEquals(2, rightRes.nextStudio.lessonProgressById["l_1_greet_open"]?.attemptsCount)
    }

    @Test
    fun lessonCompletionCascadeUpdatesCursorAwardsXpAndCreatesSm2RecallCard() {
        // Real-evidence invariant: opening a lesson without attempting anything MUST be refused.
        val blankBase = AppState(coins = 10)
        val refused = EnglishPracticeStudioEngine.completeLessonCascade(
            state = blankBase,
            lessonId = "l_1_greet_open",
            confidenceRating = 4,
            lowEnergyAdapted = false,
            notes = "Skipped exercises",
            saveToRecallCard = true,
            todayStr = "2026-12-22",
            nowMs = 4_000L
        )
        assertEquals(0, refused.xpDelta)
        assertFalse(refused.nextState.englishPracticeStudio?.lessonProgressById?.get("l_1_greet_open")?.completed == true)

        // Attempt 1 exercise first to satisfy real-evidence requirement.
        val withAttempt = EnglishPracticeStudioEngine.evaluateExerciseSubmission(
            studio = EnglishPracticeStudioState(),
            lessonId = "l_1_greet_open",
            exerciseId = "ex_l1_1_c",
            submittedInput = "b",
            todayStr = "2026-12-22",
            nowMs = 4_500L
        ).nextStudio
        val base = blankBase.copy(englishPracticeStudio = withAttempt)
        val res = EnglishPracticeStudioEngine.completeLessonCascade(
            state = base,
            lessonId = "l_1_greet_open",
            confidenceRating = 4,
            lowEnergyAdapted = false,
            notes = "Keep greetings concise.",
            saveToRecallCard = true,
            todayStr = "2026-12-22",
            nowMs = 5_000L
        )
        val nextStudio = res.nextState.englishPracticeStudio
        assertNotNull(nextStudio)
        assertTrue(nextStudio!!.lessonProgressById["l_1_greet_open"]?.completed == true)
        assertEquals("l_1_small_anchors", nextStudio.activeLessonId)
        assertEquals(1, nextStudio.streakDays)
        assertTrue(res.xpDelta > 0)
        assertEquals(1, res.nextState.learnedItems.orEmpty().count { it.sourceType == "english_studio" })
        assertTrue(res.nextState.activityRecords.any { it.title.contains("Warm Greetings") })

        // Repeat completion grants 0 extra XP (idempotency guard).
        val repeat = EnglishPracticeStudioEngine.completeLessonCascade(
            state = res.nextState,
            lessonId = "l_1_greet_open",
            confidenceRating = 5,
            lowEnergyAdapted = false,
            todayStr = "2026-12-22",
            nowMs = 6_000L
        )
        assertEquals(0, repeat.xpDelta)
    }

    @Test
    fun spokenDraftTextEvaluatorFlagsRealErrorsAndKeepsHonestNonAudioDisclaimer() {
        val flawDraft = EnglishPracticeStudioEngine.evaluateSpokenDraftText(
            draftText = "Sorry my English is bad, because I slept late so I missed it.",
            lesson = EnglishFlagshipCurriculumCatalog.lessonById("l_2_because_so_but")
        )
        assertFalse(flawDraft.passedStructureCheck)
        assertTrue(flawDraft.suggestions.any { it.contains("because", ignoreCase = true) })
        assertTrue(flawDraft.suggestions.any { it.contains("apologizing", ignoreCase = true) })
        assertTrue(flawDraft.disclaimer.contains("does NOT evaluate spoken voice", ignoreCase = true))

        val cleanDraft = EnglishPracticeStudioEngine.evaluateSpokenDraftText(
            draftText = "The train ran late, so I walked over cleanly. How's your morning going?",
            lesson = EnglishFlagshipCurriculumCatalog.lessonById("l_2_because_so_but")
        )
        assertTrue(cleanDraft.passedStructureCheck)
    }

    @Test
    fun speakingPracticeRecordingAndEvidenceBasedWeakAreasBehaveHonestly() {
        val emptyState = AppState()
        val initialComps = EnglishPracticeStudioEngine.computeDimensionCompetencies(
            EnglishPracticeStudioEngine.sanitizeState(emptyState.englishPracticeStudio)
        )
        assertTrue(initialComps.all { it.evidenceStage == "Not enough evidence yet" })
        assertTrue(initialComps.none { it.isWeakArea })

        // Log a difficult speaking practice session with low clarity/pacing scores
        val cascade = EnglishPracticeStudioEngine.recordSpeakingPracticeCascade(
            state = emptyState,
            lessonId = "l_2_stress_pausing",
            promptTitle = "Pause at slashes",
            durationSeconds = 60,
            lowEnergyAdapted = false,
            usedModelAudio = true,
            micCapabilityStatus = "manifest_gated",
            spokenDraftText = "Before we wrap up let's choose one step.",
            selfCheckPacing = 2,
            selfCheckClarity = 2,
            selfCheckPauseControl = 2,
            flagDifficultForReview = true,
            todayStr = "2026-12-22",
            nowMs = 9_000L
        )
        val studio = cascade.nextState.englishPracticeStudio!!
        assertEquals(1, studio.speakingHistory.size)
        assertEquals("manifest_gated", studio.speakingHistory.first().micCapabilityStatus)
        assertEquals(1, studio.reviewQueue.size)

        val summary = EnglishPracticeStudioEngine.computeStudioSummary(cascade.nextState, "2026-12-22")
        assertTrue(summary.weakDimensions.any { it.dimension.id == "pronunciation_rhythm" })
        assertEquals("due_review", summary.primaryRecommendation.kind)
    }

    @Test
    fun conversationScenarioBranchingAdvancesCompletesAndResetsCleanly() {
        var studio = EnglishPracticeStudioState()
        val scenarioId = "sc_introduce_self"

        val t0 = EnglishPracticeStudioEngine.advanceConversationTurn(studio, scenarioId, "b", todayStr = "2026-12-22", nowMs = 100L)
        assertTrue(t0.isStrongMove)
        assertFalse(t0.scenarioCompletedNow)
        studio = t0.nextStudio

        // Picking weak option logs review entry without blocking turn progression
        val t1 = EnglishPracticeStudioEngine.advanceConversationTurn(studio, scenarioId, "b", todayStr = "2026-12-22", nowMs = 200L)
        assertFalse(t1.isStrongMove)
        assertTrue(t1.addedReviewItem)
        studio = t1.nextStudio

        val t2 = EnglishPracticeStudioEngine.advanceConversationTurn(studio, scenarioId, "a", todayStr = "2026-12-22", nowMs = 300L)
        assertTrue(t2.isStrongMove)
        assertTrue(t2.scenarioCompletedNow)
        assertEquals(1, t2.nextStudio.scenarioProgressById[scenarioId]?.completedCount)

        val reset = EnglishPracticeStudioEngine.resetConversationScenario(t2.nextStudio, scenarioId, nowMs = 400L)
        assertEquals(0, reset.scenarioProgressById[scenarioId]?.currentTurnIndex)
        assertEquals(1, reset.scenarioProgressById[scenarioId]?.completedCount)
    }

    @Test
    fun spacedReviewUsesSm2IntervalsAndLowEnergyRecommendationAdapts() {
        val withMistake = EnglishPracticeStudioEngine.evaluateExerciseSubmission(
            studio = EnglishPracticeStudioState(),
            lessonId = "l_3_open_followups",
            exerciseId = "ex_l3_1_u",
            submittedInput = "a",
            todayStr = "2026-12-22",
            nowMs = 100L
        ).nextStudio

        val stateLowEnergy = AppState(
            lowEnergyMode = true,
            englishPracticeStudio = withMistake
        )
        val rec = EnglishPracticeStudioEngine.computeNextRecommendation(stateLowEnergy, "2026-12-22")
        assertTrue(rec.isLowEnergyAdapted)
        assertEquals(2, rec.estimatedMinutes)

        val revId = withMistake.reviewQueue.first().id
        val firstReview = EnglishPracticeStudioEngine.reviewMistakeQueueItem(
            state = stateLowEnergy,
            reviewId = revId,
            qualityGrade = 4,
            retryDraft = "Oh fun! What did you make?",
            todayStr = "2026-12-22",
            nowMs = 200L
        )
        val entryAfter1 = firstReview.nextState.englishPracticeStudio!!.reviewQueue.first { it.id == revId }
        assertEquals(1, entryAfter1.repetitions)
        assertFalse("Needs 2 strong repetitions before marking fully resolved", entryAfter1.resolved)

        val secondReview = EnglishPracticeStudioEngine.reviewMistakeQueueItem(
            state = firstReview.nextState,
            reviewId = revId,
            qualityGrade = 5,
            todayStr = entryAfter1.dueDateStr,
            nowMs = 300L
        )
        val entryAfter2 = secondReview.nextState.englishPracticeStudio!!.reviewQueue.first { it.id == revId }
        assertTrue(entryAfter2.resolved)
        assertTrue(entryAfter2.intervalDays > 1)
    }

    @Test
    fun appStateWithEnglishStudioSerializesAndLegacyVaultRemainsCompatible() {
        val legacyJson = SanctuaryJson.encodeToString(AppState.serializer(), AppState(coins = 42))
        val decodedLegacy = SanctuaryJson.decodeFromString(AppState.serializer(), legacyJson)
        assertNull(decodedLegacy.englishPracticeStudio)

        val withAttempt = EnglishPracticeStudioEngine.evaluateExerciseSubmission(
            studio = EnglishPracticeStudioState(),
            lessonId = "l_1_greet_open",
            exerciseId = "ex_l1_1_c",
            submittedInput = "b",
            todayStr = "2026-12-22",
            nowMs = 450L
        ).nextStudio
        val completedState = EnglishPracticeStudioEngine.completeLessonCascade(
            state = AppState(coins = 42, englishPracticeStudio = withAttempt),
            lessonId = "l_1_greet_open",
            confidenceRating = 5,
            notes = "Clear opening.",
            todayStr = "2026-12-22",
            nowMs = 500L
        ).nextState

        val encoded = SanctuaryJson.encodeToString(AppState.serializer(), completedState)
        val decoded = SanctuaryJson.decodeFromString(AppState.serializer(), encoded)
        assertNotNull(decoded.englishPracticeStudio)
        assertTrue(decoded.englishPracticeStudio!!.lessonProgressById["l_1_greet_open"]?.completed == true)
        assertEquals("l_1_small_anchors", decoded.englishPracticeStudio!!.activeLessonId)
    }

    @Test
    fun timeBlockingAndPlaybookBridgeCreateValidSyncedArtifacts() {
        val base = AppState()
        val tbRes = EnglishPracticeStudioEngine.schedulePracticeTimeBlock(
            state = base,
            lessonId = "l_1_greet_open",
            durationMinutes = 15,
            todayStr = "2026-12-22",
            nowMs = 700L
        )
        assertEquals(1, tbRes.nextState.timeBlocks.orEmpty().size)
        assertEquals("english_studio", tbRes.nextState.timeBlocks!!.first().linkedEntityType)

        val pbRes = EnglishPracticeStudioEngine.markPlaybookPracticedCascade(
            state = tbRes.nextState,
            playbookId = "pb-say-no-warmly",
            saveToRecall = true,
            todayStr = "2026-12-22",
            nowMs = 800L
        )
        assertTrue("pb-say-no-warmly" in pbRes.nextState.englishPracticeStudio!!.completedPlaybookIds)
        assertEquals(1, pbRes.nextState.learnedItems.orEmpty().count { it.sourceType == "english_playbook" })
    }

    @Test
    fun newExerciseTypesOrderFillBlankAndErrorCorrectionEvaluateAccurately() {
        val studio = EnglishPracticeStudioState()

        // order_words exact vs misplaced chunk feedback
        val ordLesson = EnglishFlagshipCurriculumCatalog.lessonById("l_1_greet_open")!!
        val ordEx = ordLesson.exercises.first { it.kind == "order_words" }
        val wrongOrder = ordEx.expectedOrderTokens.reversed().joinToString(EnglishPracticeStudioEngine.TOKEN_SEPARATOR)
        val wrongOrdOutcome = EnglishPracticeStudioEngine.evaluateExerciseSubmission(
            studio, ordLesson.id, ordEx.id, wrongOrder, "2026-12-22", 1_000L
        )
        assertFalse(wrongOrdOutcome.isCorrect)
        assertTrue(wrongOrdOutcome.detailedFeedback.contains("chunk #1", ignoreCase = true))

        val rightOrder = ordEx.expectedOrderTokens.joinToString(EnglishPracticeStudioEngine.TOKEN_SEPARATOR)
        val rightOrdOutcome = EnglishPracticeStudioEngine.evaluateExerciseSubmission(
            wrongOrdOutcome.nextStudio, ordLesson.id, ordEx.id, rightOrder, "2026-12-22", 1_100L
        )
        assertTrue(rightOrdOutcome.isCorrect)

        // fill_blank with case normalization
        val fbLesson = EnglishFlagshipCurriculumCatalog.lessonById("l_6_audience_adaptation")!!
        val fbEx = fbLesson.exercises.first { it.kind == "fill_blank" }
        val fbRight = EnglishPracticeStudioEngine.evaluateExerciseSubmission(
            studio, fbLesson.id, fbEx.id, fbEx.acceptedAlternatives.first().uppercase(), "2026-12-22", 1_200L
        )
        assertTrue(fbRight.isCorrect)

        // error_correction rejects unchanged erroneous sentence and accepts natural rewrite
        val errLesson = EnglishFlagshipCurriculumCatalog.lessonById("l_1_requests_help")!!
        val errEx = errLesson.exercises.first { it.kind == "error_correction" }
        val unchangedErr = EnglishPracticeStudioEngine.evaluateExerciseSubmission(
            studio, errLesson.id, errEx.id, errEx.erroneousSentence, "2026-12-22", 1_300L
        )
        assertFalse(unchangedErr.isCorrect)
        val fixedErr = EnglishPracticeStudioEngine.evaluateExerciseSubmission(
            studio, errLesson.id, errEx.id, errEx.sampleStrongResponse, "2026-12-22", 1_400L
        )
        assertTrue(fixedErr.isCorrect)

        // sentence_build in Level 6
        val sbEx = fbLesson.exercises.first { it.kind == "sentence_build" }
        val sbOutcome = EnglishPracticeStudioEngine.evaluateExerciseSubmission(
            studio, fbLesson.id, sbEx.id, sbEx.sampleStrongResponse, "2026-12-22", 1_500L
        )
        assertTrue(sbOutcome.isCorrect)
    }

    @Test
    fun speakingDurationGuardIdempotencyPlacementAndRealWorldConsistencyWorkHonestly() {
        val base = AppState()

        // Speaking duration < 5s rejected (never fabricates 60s)
        val tooShort = EnglishPracticeStudioEngine.recordSpeakingPracticeCascade(
            state = base,
            lessonId = "l_1_greet_open",
            promptTitle = "Short test",
            durationSeconds = 2,
            lowEnergyAdapted = false,
            usedModelAudio = false,
            micCapabilityStatus = "manifest_gated",
            spokenDraftText = "",
            selfCheckPacing = 3,
            selfCheckClarity = 3,
            selfCheckPauseControl = 3,
            flagDifficultForReview = false,
            clientSubmissionId = "sub_short",
            todayStr = "2026-12-22",
            nowMs = 1_000L
        )
        assertEquals(0, tooShort.xpDelta)
        assertEquals(0, tooShort.nextState.englishPracticeStudio?.speakingHistory?.size ?: 0)

        // Valid speaking save with clientSubmissionId dedupes double-taps
        val firstSave = EnglishPracticeStudioEngine.recordSpeakingPracticeCascade(
            state = base,
            lessonId = "l_1_greet_open",
            promptTitle = "Real drill",
            durationSeconds = 20,
            lowEnergyAdapted = false,
            usedModelAudio = true,
            micCapabilityStatus = "manifest_gated",
            spokenDraftText = "Hey, I'm Sam — how's your afternoon going?",
            selfCheckPacing = 4,
            selfCheckClarity = 4,
            selfCheckPauseControl = 4,
            flagDifficultForReview = false,
            clientSubmissionId = "sub_unique_1",
            todayStr = "2026-12-22",
            nowMs = 2_000L
        )
        assertEquals(1, firstSave.nextState.englishPracticeStudio!!.speakingHistory.size)
        val duplicateSave = EnglishPracticeStudioEngine.recordSpeakingPracticeCascade(
            state = firstSave.nextState,
            lessonId = "l_1_greet_open",
            promptTitle = "Real drill",
            durationSeconds = 20,
            lowEnergyAdapted = false,
            usedModelAudio = true,
            micCapabilityStatus = "manifest_gated",
            spokenDraftText = "Hey, I'm Sam — how's your afternoon going?",
            selfCheckPacing = 4,
            selfCheckClarity = 4,
            selfCheckPauseControl = 4,
            flagDifficultForReview = false,
            clientSubmissionId = "sub_unique_1",
            todayStr = "2026-12-22",
            nowMs = 2_100L
        )
        assertEquals(1, duplicateSave.nextState.englishPracticeStudio!!.speakingHistory.size)
        assertEquals(0, duplicateSave.xpDelta)

        // Self-baseline placement calibrates starting level cleanly
        val placed = EnglishPracticeStudioEngine.applySelfBaselinePlacement(
            studio = duplicateSave.nextState.englishPracticeStudio!!,
            confidenceKey = "one_on_one",
            goalContext = "Team stand-ups"
        )
        assertTrue(placed.placementCompleted)
        assertEquals("level_3_conversation", placed.placementBaselineLevelId)
        val level3 = EnglishFlagshipCurriculumCatalog.LEVELS.first { it.id == "level_3_conversation" }
        assertTrue(EnglishPracticeStudioEngine.isLevelUnlockedByPlacement(placed, level3))

        // Real-world applications advance Applied -> Consistent across >= 3 logs on >= 2 distinct dates
        var state = duplicateSave.nextState.copy(englishPracticeStudio = placed)
        state = EnglishPracticeStudioEngine.logRealWorldApplicationCascade(
            state, "l_1_greet_open", "Café", "Greeted barista warmly", 4, "2026-12-22", 3_000L
        ).nextState
        assertEquals("applied", state.englishPracticeStudio!!.lessonProgressById["l_1_greet_open"]?.masteryStatus)
        state = EnglishPracticeStudioEngine.logRealWorldApplicationCascade(
            state, "l_1_greet_open", "Work call", "Opened stand-up clearly", 4, "2026-12-22", 3_500L
        ).nextState
        state = EnglishPracticeStudioEngine.logRealWorldApplicationCascade(
            state, "l_1_greet_open", "Group chat", "Checked in with new colleague", 5, "2026-12-23", 4_000L
        ).nextState
        assertEquals("consistent", state.englishPracticeStudio!!.lessonProgressById["l_1_greet_open"]?.masteryStatus)
        val dimComps = EnglishPracticeStudioEngine.computeDimensionCompetencies(state.englishPracticeStudio!!)
        assertEquals("Consistent", dimComps.first { it.dimension.id == "clarity_pacing" }.evidenceStage)
    }

    @Test
    fun sanitizeStateAndValidateInvariantsRejectCorruptValues() {
        val corrupt = EnglishPracticeStudioState(
            selectedLevelId = "missing_level",
            activeLessonId = "missing_lesson",
            activeScenarioId = "missing_scenario",
            preferredSpeechRate = 9.0f,
            streakDays = -4,
            lastPracticedDate = "not-a-date"
        )
        val sanitized = EnglishPracticeStudioEngine.sanitizeState(corrupt)
        val violations = EnglishPracticeStudioEngine.validateStateInvariants(sanitized)
        assertTrue("Expected zero invariant violations after sanitize, got: $violations", violations.isEmpty())
        assertEquals("level_1_foundations", sanitized.selectedLevelId)
        assertEquals("", sanitized.lastPracticedDate)
        assertEquals(0, sanitized.streakDays)
        assertTrue(sanitized.preferredSpeechRate in 0.75f..1.25f)
    }
}
