package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.ClxLearningEngine
import com.selfcarehero.nativeapp.domain.ClxLibraryState
import com.selfcarehero.nativeapp.domain.ClxPackageProgress
import com.selfcarehero.nativeapp.domain.CourseItem
import com.selfcarehero.nativeapp.domain.CourseLesson
import com.selfcarehero.nativeapp.domain.CourseModule
import com.selfcarehero.nativeapp.domain.EnglishFlagshipCurriculumCatalog
import com.selfcarehero.nativeapp.domain.EnglishPracticeStudioState
import com.selfcarehero.nativeapp.domain.EnglishReviewMistakeEntry
import com.selfcarehero.nativeapp.domain.EnglishStudioLessonProgress
import com.selfcarehero.nativeapp.domain.ExplorationItem
import com.selfcarehero.nativeapp.domain.LearnCompletionFilter
import com.selfcarehero.nativeapp.domain.LearnContinueKind
import com.selfcarehero.nativeapp.domain.LearnLibraryTypeFilter
import com.selfcarehero.nativeapp.domain.LearnWorkspaceEngine
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.LearningEcosystemState
import com.selfcarehero.nativeapp.domain.LearningLessonProgress
import com.selfcarehero.nativeapp.domain.LearningReviewItem
import com.selfcarehero.nativeapp.domain.LearningScenarioProgress
import com.selfcarehero.nativeapp.domain.MoneyLessonProgress
import com.selfcarehero.nativeapp.domain.MoneyPillarCurriculumCatalog
import com.selfcarehero.nativeapp.domain.MoneyPillarState
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentCurriculumCatalog
import com.selfcarehero.nativeapp.domain.SavedResource
import com.selfcarehero.nativeapp.domain.VideoResourceItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnWorkspaceEngineTest {

    private val today = "2026-12-22"

    @Test
    fun emptyState_neverFabricatesContinueItemsOrProgress() {
        val snap = LearnWorkspaceEngine.buildSnapshot(AppState(), todayStr = today)
        assertTrue(snap.continueItems.isEmpty())
        assertFalse(snap.hasRealSavedProgress)
        assertEquals(0, snap.practiceSummary.totalDueNow)
        assertEquals(6, snap.domainDetails.size)
        snap.domainDetails.forEach { d ->
            assertEquals(0, d.evidenceCounts.lessonsCompleted)
            assertEquals(0, d.evidenceCounts.scenariosCompleted)
            assertEquals(0, d.evidenceCounts.realWorldApplied)
            assertFalse(d.isAdvancedAvailable)
        }
    }

    @Test
    fun unselectedDefaultEcosystemAndEnglish_doNotAppearAsInProgress() {
        val firstPdLesson = PersonalDevelopmentCurriculumCatalog.orderedLessons().first()
        val firstEngLesson = EnglishFlagshipCurriculumCatalog.orderedLessons().first()
        val state = AppState(
            learningEcosystem = LearningEcosystemState(
                activeDomainId = firstPdLesson.domainId,
                activeLessonId = firstPdLesson.id
            ),
            englishPracticeStudio = EnglishPracticeStudioState(
                activeLessonId = firstEngLesson.id
            )
        )
        val snap = LearnWorkspaceEngine.buildSnapshot(state, todayStr = today)
        assertTrue("Default unselected pathways must not appear in Continue Learning", snap.continueItems.isEmpty())
        assertFalse(snap.hasRealSavedProgress)
    }

    @Test
    fun realUnfinishedItemsAcrossAllSources_surfaceInContinueLearning() {
        val pdLesson = PersonalDevelopmentCurriculumCatalog.orderedLessons().first()
        val pdScenario = PersonalDevelopmentCurriculumCatalog.SCENARIOS.first()
        val engLesson = EnglishFlagshipCurriculumCatalog.orderedLessons().first()
        val moneyLesson = MoneyPillarCurriculumCatalog.lessons.first()
        val clxDefault = ClxLearningEngine.defaultLibraryState()
        val firstPkg = clxDefault.packages.values.first()
        val firstUnit = ClxLearningEngine.listUnits(firstPkg).first()

        val state = AppState(
            learningEcosystem = LearningEcosystemState(
                activeDomainId = pdLesson.domainId,
                activeLessonId = pdLesson.id,
                lessonProgressById = mapOf(
                    pdLesson.id to LearningLessonProgress(
                        lessonId = pdLesson.id,
                        explored = true,
                        completed = false,
                        attemptsCount = 1,
                        exerciseSubmitted = mapOf("ex1" to true),
                        lastTouchedAtMs = 1000L
                    )
                ),
                scenarioProgressById = mapOf(
                    pdScenario.id to LearningScenarioProgress(
                        scenarioId = pdScenario.id,
                        completed = false,
                        totalMovesCount = 1,
                        lastUpdatedAtMs = 1000L
                    )
                )
            ),
            englishPracticeStudio = EnglishPracticeStudioState(
                activeLessonId = engLesson.id,
                lessonProgressById = mapOf(
                    engLesson.id to EnglishStudioLessonProgress(
                        lessonId = engLesson.id,
                        masteryStatus = "practising",
                        attemptsCount = 1,
                        completed = false
                    )
                )
            ),
            moneyPillar = MoneyPillarState(
                lessonProgress = mapOf(
                    moneyLesson.id to MoneyLessonProgress(
                        lessonId = moneyLesson.id,
                        explored = true,
                        exercisePassed = false,
                        lastAttemptMs = 1000L
                    )
                )
            ),
            courses = listOf(
                CourseItem(
                    id = "c1",
                    title = "Systems Thinking 101",
                    status = "active",
                    modules = listOf(
                        CourseModule(
                            id = "m1",
                            title = "Core Loops",
                            lessons = listOf(
                                CourseLesson(id = "l1", moduleId = "m1", title = "Feedback Loops", completed = false)
                            )
                        )
                    )
                )
            ),
            bookResources = listOf(
                BookResourceItem(
                    id = "b1",
                    title = "Atomic Habits",
                    author = "James Clear",
                    status = "reading",
                    pagesRead = 60,
                    totalPages = 300
                )
            ),
            clxLibrary = ClxLibraryState(
                packages = clxDefault.packages,
                progressByPackage = mapOf(
                    firstPkg.manifest.packageId to ClxPackageProgress(
                        completedUnitIds = listOf(firstUnit.id)
                    )
                )
            )
        )

        val snap = LearnWorkspaceEngine.buildSnapshot(state, todayStr = today)
        assertTrue(snap.hasRealSavedProgress)
        val kinds = snap.continueItems.map { it.kind }.toSet()
        assertTrue(LearnContinueKind.PERSONAL_DEV_ASSESSMENT in kinds)
        assertTrue(LearnContinueKind.PERSONAL_DEV_SCENARIO in kinds)
        assertTrue(LearnContinueKind.ENGLISH_LESSON in kinds)
        assertTrue(LearnContinueKind.MONEY_LESSON in kinds)
        assertTrue(LearnContinueKind.COURSE_LESSON in kinds)
        assertTrue(LearnContinueKind.BOOK in kinds)
        assertTrue(LearnContinueKind.CLX_UNIT in kinds)
    }

    @Test
    fun allSixDomainsAndCurriculumDepthReport_matchCatalogHonestly() {
        val snap = LearnWorkspaceEngine.buildSnapshot(AppState(), todayStr = today)
        val ids = snap.domainDetails.map { it.snapshot.domain.id }.toSet()
        assertEquals(
            setOf("dom_psych", "dom_social", "dom_comm", "dom_habits", "dom_critical", "dom_emotion"),
            ids
        )
        val report = snap.curriculumReport
        assertEquals(6, report.totalDomains)
        assertEquals(report.totalLessons, report.coreLessons + report.optionalLessons)
        assertFalse(report.hasAdvancedContent)
        assertEquals(3, report.validatedConceptLessons)
        assertEquals(45, report.frameworkLessons)
        assertTrue(report.coverageNote.contains("not yet available", ignoreCase = true))
    }

    @Test
    fun financialLiteracyCategory_routesToMoneyLearnAndSeparatesLedger() {
        val snap = LearnWorkspaceEngine.buildSnapshot(AppState(), todayStr = today)
        val finCat = snap.categories.firstOrNull { it.id == "cat_finlit" }
        assertNotNull(finCat)
        assertEquals("money_learn", finCat!!.targetKind)
        assertTrue(finCat.subtitle.contains("You → Money"))
        assertEquals(MoneyPillarCurriculumCatalog.lessons.size, snap.moneyLessonsTotal)
    }

    @Test
    fun libraryFiltering_enforcesMetadataAndRejectsUnsafeUrls() {
        val state = AppState(
            bookResources = listOf(
                BookResourceItem(
                    id = "b1",
                    title = "Thinking Fast and Slow",
                    author = "Daniel Kahneman",
                    category = "Psychology",
                    status = "reading",
                    pagesRead = 50,
                    totalPages = 500,
                    linkedDomainId = "dom_psych",
                    externalUrl = "https://example.com/book"
                )
            ),
            videoResources = listOf(
                VideoResourceItem(
                    id = "v1",
                    title = "Unsafe Link Video",
                    category = "Psychology",
                    url = "javascript:alert(1)",
                    linkedDomainId = "dom_psych"
                )
            ),
            courses = listOf(
                CourseItem(
                    id = "c1",
                    title = "Clear Writing",
                    category = "Communication",
                    difficulty = "intermediate",
                    status = "planned",
                    modules = listOf(
                        CourseModule(
                            id = "cm1",
                            title = "Basics",
                            lessons = listOf(CourseLesson(id = "cl1", moduleId = "cm1", title = "Structure", completed = false))
                        )
                    )
                )
            ),
            explorationItems = listOf(
                ExplorationItem(
                    id = "e1",
                    title = "Sleep Architecture",
                    status = "active",
                    savedResources = listOf(SavedResource(title = "Bad", url = "file:///etc/passwd"))
                )
            )
        )
        val snap = LearnWorkspaceEngine.buildSnapshot(state, todayStr = today)

        val unsafeVid = snap.libraryItems.first { it.id == "vid_v1" }
        assertNull(unsafeVid.externalUrl)

        val expItem = snap.libraryItems.first { it.id == "exp_e1" }
        assertNull(expItem.externalUrl)

        val booksOnly = LearnWorkspaceEngine.filterLibraryItems(
            snap.libraryItems,
            typeFilter = LearnLibraryTypeFilter.BOOK,
            domainFilter = "dom_psych",
            completionFilter = LearnCompletionFilter.IN_PROGRESS
        )
        assertEquals(1, booksOnly.size)
        assertEquals("book_b1", booksOnly.first().id)

        val intermediate = LearnWorkspaceEngine.filterLibraryItems(
            snap.libraryItems,
            difficultyFilter = "intermediate"
        )
        assertEquals(1, intermediate.size)
        assertEquals("course_c1", intermediate.first().id)
    }

    @Test
    fun practiceSummary_aggregatesCanonicalQueuesWithoutDuplicateSm2() {
        val state = AppState(
            learningEcosystem = LearningEcosystemState(
                reviewQueue = listOf(
                    LearningReviewItem(
                        id = "r1",
                        domainId = "dom_psych",
                        dueDateStr = today,
                        resolved = false
                    )
                )
            ),
            englishPracticeStudio = EnglishPracticeStudioState(
                reviewQueue = listOf(
                    EnglishReviewMistakeEntry(
                        id = "er1",
                        dueDateStr = today,
                        resolved = false
                    )
                )
            ),
            learnedItems = listOf(
                LearnedItem(
                    id = "li1",
                    title = "Chunking",
                    nextReviewDate = today
                )
            )
        )
        val snap = LearnWorkspaceEngine.buildSnapshot(state, todayStr = today)
        assertEquals(1, snap.practiceSummary.pdDueReviews)
        assertEquals(1, snap.practiceSummary.englishDueReviews)
        assertEquals(1, snap.practiceSummary.feynmanDueRecall)
        assertEquals(3, snap.practiceSummary.totalDueNow)
        assertTrue(snap.continueItems.any { it.kind == LearnContinueKind.DUE_RECALL })
    }
}
