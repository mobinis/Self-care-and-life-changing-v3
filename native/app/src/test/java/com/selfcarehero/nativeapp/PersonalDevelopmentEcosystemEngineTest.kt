package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.EnglishPracticeStudioState
import com.selfcarehero.nativeapp.domain.EnglishStudioLessonProgress
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.LearningEcosystemState
import com.selfcarehero.nativeapp.domain.LearningReviewItem
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentCurriculumCatalog
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentEcosystemEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalDevelopmentEcosystemEngineTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun curriculumIntegrityPassesAllStructuralEpistemicAndDagChecks() {
        val errors = PersonalDevelopmentCurriculumCatalog.validateCurriculumIntegrity()
        assertTrue("Expected zero curriculum errors, got: $errors", errors.isEmpty())
        assertEquals(6, PersonalDevelopmentCurriculumCatalog.DOMAINS.size)
        assertEquals(6, PersonalDevelopmentCurriculumCatalog.PATHWAYS.size)
        assertEquals(18, PersonalDevelopmentCurriculumCatalog.MODULES.size)
        assertEquals(48, PersonalDevelopmentCurriculumCatalog.LESSONS.size)
        assertEquals(6, PersonalDevelopmentCurriculumCatalog.LESSONS.count { it.isOptional })
        assertEquals(42, PersonalDevelopmentCurriculumCatalog.LESSONS.count { !it.isOptional })
        assertEquals(12, PersonalDevelopmentCurriculumCatalog.SCENARIOS.size)
        assertTrue(PersonalDevelopmentCurriculumCatalog.DOMAINS.flatMap { it.crossDomainLinks }.all { it.educationalReason.isNotBlank() })
    }

    @Test
    fun cycleDetectorCatchesCircularPrerequisiteOrCrossDomainGraphs() {
        val cyclic = PersonalDevelopmentCurriculumCatalog.detectGraphCycles(
            nodes = listOf("a", "b", "c"),
            neighbors = { id ->
                when (id) {
                    "a" -> listOf("b")
                    "b" -> listOf("c")
                    "c" -> listOf("a")
                    else -> emptyList()
                }
            }
        )
        assertTrue("Expected cycle detection to flag circular graph", cyclic.isNotEmpty())

        val acyclic = PersonalDevelopmentCurriculumCatalog.detectGraphCycles(
            nodes = listOf("a", "b", "c"),
            neighbors = { id ->
                when (id) {
                    "a" -> listOf("b")
                    "b" -> listOf("c")
                    else -> emptyList()
                }
            }
        )
        assertTrue("Expected acyclic graph to return empty", acyclic.isEmpty())
    }

    @Test
    fun domainFCarriesExplicitNonClinicalDisclaimerAndDomainBIsDefensive() {
        val emotion = PersonalDevelopmentCurriculumCatalog.domainById("dom_emotion")
        assertNotNull(emotion)
        assertTrue(emotion!!.nonClinicalDisclaimer.orEmpty().contains("NOT medical advice", ignoreCase = true))

        val social = PersonalDevelopmentCurriculumCatalog.domainById("dom_social")
        assertNotNull(social)
        assertTrue(social!!.ethicalNote.orEmpty().contains("never exploitation", ignoreCase = true))

        val comm = PersonalDevelopmentCurriculumCatalog.domainById("dom_comm")
        assertNotNull(comm)
        assertTrue(comm!!.linksToEnglishStudio)
        val linkedLessons = PersonalDevelopmentCurriculumCatalog.lessonsForDomain("dom_comm")
            .filter { it.englishStudioScenarioId != null }
        assertTrue("Expected Domain C to cross-link to Phase 4 English Studio scenarios", linkedLessons.size >= 4)
    }

    @Test
    fun openingLessonOnlyMarksExploredAndNeverUnlocksCompletionOrMastery() {
        val start = LearningEcosystemState()
        val explored = PersonalDevelopmentEcosystemEngine.markLessonExplored(start, "pd_psych_1", nowMs = 1000L)
        assertEquals(true, explored.lessonProgressById["pd_psych_1"]?.explored)
        assertEquals(false, explored.lessonProgressById["pd_psych_1"]?.completed)
        assertFalse(PersonalDevelopmentEcosystemEngine.hasMinimumEvidenceToCompleteLesson(explored, "pd_psych_1"))

        val appState = AppState(learningEcosystem = explored)
        val refused = PersonalDevelopmentEcosystemEngine.completeLessonCascade(
            state = appState,
            lessonId = "pd_psych_1",
            todayStr = "2026-12-22",
            nowMs = 1001L
        )
        assertFalse(refused.accepted)

        val comps = PersonalDevelopmentEcosystemEngine.computeCompetencySnapshots(explored, "dom_psych")
        val triggerComp = comps.first { it.competency.id == "comp_psych_triggers" }
        assertEquals("Explored", triggerComp.evidenceStage)
    }

    @Test
    fun exerciseEvaluationSupportsCorrectIncorrectBlankRewriteAndPrivateReflection() {
        val eco = LearningEcosystemState()

        val blank = PersonalDevelopmentEcosystemEngine.evaluateExerciseSubmission(
            eco = eco,
            lessonId = "pd_psych_1",
            exerciseId = "ex_psych_1_a",
            submittedInput = "   ",
            todayStr = "2026-12-22"
        )
        assertFalse(blank.accepted)

        val wrong = PersonalDevelopmentEcosystemEngine.evaluateExerciseSubmission(
            eco = eco,
            lessonId = "pd_psych_1",
            exerciseId = "ex_psych_1_a",
            submittedInput = "0",
            todayStr = "2026-12-22"
        )
        assertTrue(wrong.accepted)
        assertFalse(wrong.isCorrect)
        assertTrue(wrong.addedReviewItem)

        val right = PersonalDevelopmentEcosystemEngine.evaluateExerciseSubmission(
            eco = wrong.nextEcosystem,
            lessonId = "pd_psych_1",
            exerciseId = "ex_psych_1_a",
            submittedInput = "1",
            clientSubmissionId = "sub_unique_1",
            todayStr = "2026-12-22"
        )
        assertTrue(right.accepted)
        assertTrue(right.isCorrect)

        // Duplicate submission key must be ignored idempotently
        val dup = PersonalDevelopmentEcosystemEngine.evaluateExerciseSubmission(
            eco = right.nextEcosystem,
            lessonId = "pd_psych_1",
            exerciseId = "ex_psych_1_a",
            submittedInput = "1",
            clientSubmissionId = "sub_unique_1",
            todayStr = "2026-12-22"
        )
        assertFalse(dup.accepted)

        // Rewrite prompt validates word-boundary signals
        val rewrite = PersonalDevelopmentEcosystemEngine.evaluateExerciseSubmission(
            eco = right.nextEcosystem,
            lessonId = "pd_psych_4",
            exerciseId = "ex_psych_4_a",
            submittedInput = "This week I missed my queue when meetings ran late",
            todayStr = "2026-12-22"
        )
        assertTrue(rewrite.isCorrect)

        // Private personal reflection is stored separately and NEVER graded as a wrong/right score
        val refl = PersonalDevelopmentEcosystemEngine.evaluateExerciseSubmission(
            eco = rewrite.nextEcosystem,
            lessonId = "pd_psych_1",
            exerciseId = "ex_psych_1_b",
            submittedInput = "I assumed silence meant annoyance until we spoke later.",
            todayStr = "2026-12-22"
        )
        assertTrue(refl.accepted)
        assertTrue(refl.isNonGradedReflection)
        assertNull(refl.nextEcosystem.lessonProgressById["pd_psych_1"]?.exerciseCorrect?.get("ex_psych_1_b"))
        assertTrue(
            refl.nextEcosystem.lessonProgressById["pd_psych_1"]?.privateReflectionNote.orEmpty().contains("silence")
        )
    }

    @Test
    fun lessonCompletionCreatesRecallCardAndSwitchingDomainsPreservesProgress() {
        val afterEx = PersonalDevelopmentEcosystemEngine.evaluateExerciseSubmission(
            eco = LearningEcosystemState(),
            lessonId = "pd_psych_1",
            exerciseId = "ex_psych_1_a",
            submittedInput = "1",
            todayStr = "2026-12-22"
        ).nextEcosystem

        val complete = PersonalDevelopmentEcosystemEngine.completeLessonCascade(
            state = AppState(learningEcosystem = afterEx),
            lessonId = "pd_psych_1",
            confidenceRating = 4,
            saveToRecallCard = true,
            clientSubmissionId = "complete_1",
            todayStr = "2026-12-22",
            nowMs = 5000L
        )
        assertTrue(complete.accepted)
        assertTrue(complete.nextState.learnedItems.orEmpty().any { it.sourceType == "personal_dev_studio" })
        assertTrue(complete.nextState.learningEcosystem!!.reviewQueue.any { it.lessonId == "pd_psych_1" })

        // Repeat completion with same submission key is ignored cleanly
        val repeat = PersonalDevelopmentEcosystemEngine.completeLessonCascade(
            state = complete.nextState,
            lessonId = "pd_psych_1",
            clientSubmissionId = "complete_1",
            todayStr = "2026-12-22"
        )
        assertTrue(repeat.duplicateIgnored)

        // Switching to Domain D must preserve Domain A progress completely
        val switched = complete.nextState.learningEcosystem!!.copy(activeDomainId = "dom_habits")
        val sanitized = PersonalDevelopmentEcosystemEngine.sanitizeState(switched)
        assertEquals("dom_habits", sanitized.activeDomainId)
        assertEquals(true, sanitized.lessonProgressById["pd_psych_1"]?.completed)
    }

    @Test
    fun scenariosAcceptMultipleValidAlternativesAndDetectWeakMoves() {
        val t1Alt = PersonalDevelopmentEcosystemEngine.advanceScenarioTurn(
            eco = LearningEcosystemState(),
            scenarioId = "pds_social_pressure_defense",
            optionId = "o2",
            todayStr = "2026-12-22"
        )
        assertTrue(t1Alt.accepted)
        assertTrue(t1Alt.isStrongOrValidAlternative)
        assertTrue(t1Alt.usedValidAlternative)
        assertFalse(t1Alt.scenarioCompletedNow)

        val t2Strong = PersonalDevelopmentEcosystemEngine.advanceScenarioTurn(
            eco = t1Alt.nextEcosystem,
            scenarioId = "pds_social_pressure_defense",
            optionId = "o4",
            todayStr = "2026-12-22"
        )
        assertTrue(t2Strong.scenarioCompletedNow)
        assertEquals(1, t2Strong.nextEcosystem.scenarioProgressById["pds_social_pressure_defense"]?.alternativeMovesCount)

        // Risky choice adds gentle review item
        val risky = PersonalDevelopmentEcosystemEngine.advanceScenarioTurn(
            eco = LearningEcosystemState(),
            scenarioId = "pds_social_pressure_defense",
            optionId = "o3",
            todayStr = "2026-12-22"
        )
        assertFalse(risky.isStrongOrValidAlternative)
        assertTrue(risky.addedReviewItem)
    }

    @Test
    fun competencyStageAdvancesHonestlyFromAppliedToConsistentAcrossTwoWeeks() {
        var state = AppState()
        val s1 = PersonalDevelopmentEcosystemEngine.logAppliedChallengeCascade(
            state = state,
            lessonId = "pd_comm_1",
            domainId = "dom_comm",
            contextLabel = "Team sync",
            outcomeNote = "Summarized teammate's point before proposing options.",
            todayStr = "2026-12-01",
            nowMs = 1L
        )
        assertTrue(s1.accepted)
        state = s1.nextState
        var comp = PersonalDevelopmentEcosystemEngine.computeCompetencySnapshots(state.learningEcosystem!!, "dom_comm")
            .first { it.competency.id == "comp_comm_listening" }
        assertEquals("Applied", comp.evidenceStage)

        state = PersonalDevelopmentEcosystemEngine.logAppliedChallengeCascade(
            state = state,
            lessonId = "pd_comm_1",
            domainId = "dom_comm",
            contextLabel = "Family chat",
            outcomeNote = "Asked whether they wanted listening or brainstorming.",
            todayStr = "2026-12-08",
            nowMs = 2L
        ).nextState
        state = PersonalDevelopmentEcosystemEngine.logAppliedChallengeCascade(
            state = state,
            lessonId = "pd_comm_1",
            domainId = "dom_comm",
            contextLabel = "1:1 call",
            outcomeNote = "Paraphrased their concern cleanly before sharing mine.",
            todayStr = "2026-12-16",
            nowMs = 3L
        ).nextState
        comp = PersonalDevelopmentEcosystemEngine.computeCompetencySnapshots(state.learningEcosystem!!, "dom_comm")
            .first { it.competency.id == "comp_comm_listening" }
        assertEquals("Consistent", comp.evidenceStage)
    }

    @Test
    fun journalBridgeSuggestsGentlePracticeAndRespectsDismissalAndLowEnergy() {
        val state = AppState(
            journal = listOf(
                JournalEntry(
                    id = "j1",
                    d = "2026-12-21",
                    m = 3,
                    t = "Felt awkward during my English conversation today",
                    g = listOf("speaking", "english")
                )
            )
        )
        val summary = PersonalDevelopmentEcosystemEngine.computeEcosystemSummary(state, todayStr = "2026-12-22")
        assertTrue(summary.journalSuggestions.isNotEmpty())
        assertEquals("journal_bridge", summary.primaryRecommendation.kind)

        // Dismiss hides suggestion immediately
        val dismissed = PersonalDevelopmentEcosystemEngine.dismissJournalSuggestion(
            LearningEcosystemState(),
            summary.journalSuggestions.first().id
        )
        val afterDismiss = PersonalDevelopmentEcosystemEngine.computeEcosystemSummary(
            state.copy(learningEcosystem = dismissed),
            todayStr = "2026-12-22"
        )
        assertTrue(afterDismiss.journalSuggestions.isEmpty())

        // Low-Energy Mode prioritizes 2-min minimum and caps daily recall at 0
        val low = PersonalDevelopmentEcosystemEngine.computeEcosystemSummary(
            state.copy(lowEnergyMode = true),
            todayStr = "2026-12-22"
        )
        assertTrue(low.primaryRecommendation.isLowEnergyAdapted)
        assertEquals(0, low.cappedDueReviewCount)
    }

    @Test
    fun preferredDomainsAndWeakCompetenciesDriveExplainableRecommendations() {
        val preferred = PersonalDevelopmentEcosystemEngine.togglePreferredDomain(
            LearningEcosystemState(),
            "dom_critical"
        )
        val prefSummary = PersonalDevelopmentEcosystemEngine.computeEcosystemSummary(
            AppState(learningEcosystem = preferred),
            todayStr = "2026-12-22"
        )
        assertEquals("dom_critical", prefSummary.primaryRecommendation.targetDomainId)
        assertTrue(prefSummary.primaryRecommendation.reason.contains("priority domain", ignoreCase = true))

        // Weak competency check (2 graded attempts, 0 correct)
        var eco = LearningEcosystemState()
        eco = PersonalDevelopmentEcosystemEngine.evaluateExerciseSubmission(eco, "pd_psych_2", "ex_psych_2_a", "0", todayStr = "2026-12-22").nextEcosystem
        eco = PersonalDevelopmentEcosystemEngine.evaluateExerciseSubmission(eco, "pd_psych_2", "ex_psych_2_b", "2", todayStr = "2026-12-22").nextEcosystem
        val weak = PersonalDevelopmentEcosystemEngine.computeCompetencySnapshots(eco, "dom_psych")
            .first { it.competency.id == "comp_psych_triggers" }
        assertTrue(weak.isWeakArea)
    }

    @Test
    fun phase4EnglishProgressBridgesReadOnlyWithoutConflatingDomainCSkills() {
        val appState = AppState(
            englishPracticeStudio = EnglishPracticeStudioState(
                lessonProgressById = mapOf(
                    "l_1_greet_open" to EnglishStudioLessonProgress(lessonId = "l_1_greet_open", completed = true)
                )
            )
        )
        val summary = PersonalDevelopmentEcosystemEngine.computeEcosystemSummary(appState, todayStr = "2026-12-22")
        assertEquals(1, summary.englishStudioCompletedLessons)
        val commSnap = summary.domainSnapshots.first { it.domain.id == "dom_comm" }
        // Domain C's own interpersonal lessons remain 0 completed until practised directly!
        assertEquals(0, commSnap.completedLessons)
        assertTrue(commSnap.englishStudioBridgeNote.orEmpty().contains("separate language fluency"))
    }

    @Test
    fun sanitizeAndInvariantsClampCorruptedQueuesDatesAndEaseFactors() {
        val corrupt = LearningEcosystemState(
            activeDomainId = "nonexistent_domain",
            activeStudioMode = "bogus_mode",
            dailyReviewCap = 999,
            streakDays = -4,
            reviewQueue = listOf(
                LearningReviewItem(
                    id = "r1",
                    easeFactor = Double.NaN,
                    intervalDays = -5,
                    repetitions = -2,
                    dueDateStr = "not-a-date"
                )
            )
        )
        val clean = PersonalDevelopmentEcosystemEngine.sanitizeState(corrupt)
        val errors = PersonalDevelopmentEcosystemEngine.validateStateInvariants(clean)
        assertTrue("Expected zero invariant errors after sanitize, got: $errors", errors.isEmpty())
        assertEquals(PersonalDevelopmentEcosystemEngine.MAX_DAILY_REVIEW_CAP, clean.dailyReviewCap)
        assertEquals(0, clean.streakDays)
        assertEquals("domains", clean.activeStudioMode)
    }

    @Test
    fun appStateJsonRoundTripPreservesPhase5AndLegacyNullSafely() {
        val eco = PersonalDevelopmentEcosystemEngine.markLessonExplored(
            LearningEcosystemState(preferredDomainIds = listOf("dom_psych", "dom_critical")),
            "pd_psych_1"
        )
        val full = AppState(
            englishPracticeStudio = EnglishPracticeStudioState(selectedLevelId = "level_1_foundations"),
            learningEcosystem = eco
        )
        val encoded = json.encodeToString(full)
        val decoded = json.decodeFromString<AppState>(encoded)
        assertNotNull(decoded.learningEcosystem)
        assertNotNull(decoded.englishPracticeStudio)
        assertEquals(listOf("dom_psych", "dom_critical"), decoded.learningEcosystem!!.preferredDomainIds)
        assertEquals(true, decoded.learningEcosystem!!.lessonProgressById["pd_psych_1"]?.explored)

        // Legacy payload without learningEcosystem deserializes to null safely
        val legacy = json.decodeFromString<AppState>("{}")
        assertNull(legacy.learningEcosystem)
    }

    @Test
    fun schedulePracticeTimeBlockAndSm2LabelsWorkCleanly() {
        assertEquals("Blanked", PersonalDevelopmentEcosystemEngine.sm2RatingLabel(1))
        assertEquals("Fuzzy", PersonalDevelopmentEcosystemEngine.sm2RatingLabel(2))
        assertEquals("Got It", PersonalDevelopmentEcosystemEngine.sm2RatingLabel(4))
        assertEquals("Effortless", PersonalDevelopmentEcosystemEngine.sm2RatingLabel(5))

        val scheduled = PersonalDevelopmentEcosystemEngine.schedulePracticeTimeBlock(
            state = AppState(),
            lessonId = "pd_habits_1",
            durationMinutes = 10,
            todayStr = "2026-12-22",
            nowMs = 9999L
        )
        assertTrue(scheduled.accepted)
        assertTrue(scheduled.triggeredLinks.any { it.contains("Time Blocking") })
    }

    @Test
    fun assessmentEngineHandlesArgumentAuditMultiStepAndFivePartFeedback() {
        var eco = LearningEcosystemState()
        val argRes = PersonalDevelopmentEcosystemEngine.evaluateExerciseSubmission(
            eco = eco,
            lessonId = "pd_crit_7",
            exerciseId = "ex_crit_7_a",
            submittedInput = "0",
            todayStr = "2026-12-22",
            nowMs = 100L
        )
        assertTrue(argRes.accepted)
        assertTrue(argRes.isCorrect)
        assertTrue(argRes.structuredFeedback.understoodCorrectly.isNotBlank())
        assertTrue(argRes.structuredFeedback.evaluationMethod.contains("rubric", ignoreCase = true))
        eco = argRes.nextEcosystem

        val shortMulti = PersonalDevelopmentEcosystemEngine.evaluateExerciseSubmission(
            eco = eco,
            lessonId = "pd_psych_7",
            exerciseId = "ex_psych_7_b",
            submittedInput = "just focus",
            todayStr = "2026-12-22",
            nowMs = 200L
        )
        assertTrue(shortMulti.accepted)
        assertFalse(shortMulti.isCorrect)
        assertTrue(shortMulti.structuredFeedback.whatWasMissing.contains("2"))

        val goodMulti = PersonalDevelopmentEcosystemEngine.evaluateExerciseSubmission(
            eco = shortMulti.nextEcosystem,
            lessonId = "pd_psych_7",
            exerciseId = "ex_psych_7_b",
            submittedInput = "1. Outcome: draft outline\n2. List 3 loose notes\n3. Next 5-minute action: write intro",
            todayStr = "2026-12-22",
            nowMs = 300L
        )
        assertTrue(goodMulti.accepted)
        assertTrue(goodMulti.isCorrect)
        // Retries must keep append-only assessmentHistory intact
        val retried = PersonalDevelopmentEcosystemEngine.retryExerciseWithoutLosingHistory(
            goodMulti.nextEcosystem,
            "pd_psych_7",
            "ex_psych_7_b"
        )
        assertEquals(2, retried.lessonProgressById["pd_psych_7"]?.assessmentHistory?.size)
    }

    @Test
    fun versionedCompletionPreservesHistoryAndMultiFacetCompetencyHonesty() {
        val oldCompleted = LearningEcosystemState(
            lessonProgressById = mapOf(
                "pd_psych_1" to com.selfcarehero.nativeapp.domain.LearningLessonProgress(
                    lessonId = "pd_psych_1",
                    explored = true,
                    completed = true,
                    completedDateStr = "2026-11-01",
                    completedContentVersion = 1,
                    contentVersion = 1,
                    lastTouchedAtMs = 500L
                )
            )
        )
        val preserved = com.selfcarehero.nativeapp.domain.PersonalDevelopmentAssessmentEngine.preserveCompletionHistory(
            existing = oldCompleted.lessonProgressById["pd_psych_1"]!!,
            currentLessonVersion = 2,
            newCompletedDateStr = "2026-12-22",
            newLowEnergyAdapted = false,
            nowMs = 999L
        )
        assertEquals(2, preserved.completedContentVersion)
        assertEquals(1, preserved.archivedCompletionHistory.size)
        assertEquals(1, preserved.archivedCompletionHistory.first().contentVersion)
        assertEquals("2026-11-01", preserved.completedDateStr)

        // Reading alone must never claim real-world application or repeated demonstration
        val comp = PersonalDevelopmentEcosystemEngine.computeCompetencySnapshots(oldCompleted, "dom_psych")
            .first { it.competency.id == "comp_psych_triggers" }
        assertTrue(comp.contentCompleted)
        assertFalse(comp.skillPracticed)
        assertFalse(comp.realWorldApplicationObserved)
        assertTrue(comp.confidenceNote.contains("Reading completed only", ignoreCase = true))
    }

    @Test
    fun dismissAndRestoreRecommendationsRespectsUserPriority() {
        val initial = PersonalDevelopmentEcosystemEngine.computeEcosystemSummary(AppState(), todayStr = "2026-12-22")
        val firstId = initial.primaryRecommendation.id
        val dismissed = PersonalDevelopmentEcosystemEngine.dismissRecommendation(LearningEcosystemState(), firstId)
        val after = PersonalDevelopmentEcosystemEngine.computeEcosystemSummary(
            AppState(learningEcosystem = dismissed),
            todayStr = "2026-12-22"
        )
        assertTrue(after.primaryRecommendation.id != firstId)
        assertEquals(1, after.dismissedRecommendationsCount)

        val restored = PersonalDevelopmentEcosystemEngine.restoreDismissedRecommendations(dismissed)
        val afterRestore = PersonalDevelopmentEcosystemEngine.computeEcosystemSummary(
            AppState(learningEcosystem = restored),
            todayStr = "2026-12-22"
        )
        assertEquals(firstId, afterRestore.primaryRecommendation.id)
        assertEquals(0, afterRestore.dismissedRecommendationsCount)
    }

    @Test
    fun upgradedLessonsEnforceNonverbalCaveatsGaslightingPatternAndNonClinicalBoundaries() {
        val nonverbal = PersonalDevelopmentCurriculumCatalog.lessonById("pd_comm_7")
        assertNotNull(nonverbal)
        assertTrue(nonverbal!!.coreExplanation.contains("NEVER reliably reveal hidden lies", ignoreCase = true))

        val gaslighting = PersonalDevelopmentCurriculumCatalog.lessonById("pd_social_7")
        assertNotNull(gaslighting)
        assertTrue(gaslighting!!.coreExplanation.contains("repeated pattern", ignoreCase = true))
        assertTrue(gaslighting.coreExplanation.contains("NOT proof of malicious gaslighting", ignoreCase = true))

        val emoLimits = PersonalDevelopmentCurriculumCatalog.lessonById("pd_emo_8")
        assertNotNull(emoLimits)
        assertTrue(emoLimits!!.isOptional)
        assertTrue(emoLimits.researchNote.contains("non-clinical", ignoreCase = true))
    }

    @Test
    fun sanitizeBoundsAssessmentAndArchiveHistorySafely() {
        val oversizedAttempts = (1..80).map { i ->
            com.selfcarehero.nativeapp.domain.LearningAssessmentAttempt(
                id = "a_$i",
                exerciseId = "ex_psych_1_a",
                exerciseKind = "choice",
                submittedSummary = "opt",
                dateStr = "2026-12-22",
                timestampMs = i.toLong()
            )
        }
        val oversizedArchive = (1..20).map { i ->
            com.selfcarehero.nativeapp.domain.LearningCompletionSnapshot(
                contentVersion = i,
                completedDateStr = "2026-12-22",
                timestampMs = i.toLong()
            )
        }
        val dirty = LearningEcosystemState(
            lessonProgressById = mapOf(
                "pd_psych_1" to com.selfcarehero.nativeapp.domain.LearningLessonProgress(
                    lessonId = "pd_psych_1",
                    assessmentHistory = oversizedAttempts,
                    archivedCompletionHistory = oversizedArchive
                )
            )
        )
        val clean = PersonalDevelopmentEcosystemEngine.sanitizeState(dirty)
        assertTrue(PersonalDevelopmentEcosystemEngine.validateStateInvariants(clean).isEmpty())
        assertEquals(
            com.selfcarehero.nativeapp.domain.PersonalDevelopmentAssessmentEngine.MAX_ATTEMPT_HISTORY_PER_LESSON,
            clean.lessonProgressById["pd_psych_1"]?.assessmentHistory?.size
        )
        assertEquals(
            com.selfcarehero.nativeapp.domain.PersonalDevelopmentAssessmentEngine.MAX_ARCHIVED_COMPLETIONS_PER_LESSON,
            clean.lessonProgressById["pd_psych_1"]?.archivedCompletionHistory?.size
        )
    }
}
