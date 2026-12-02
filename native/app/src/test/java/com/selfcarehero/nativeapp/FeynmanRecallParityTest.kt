package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.FeynmanEngine
import com.selfcarehero.nativeapp.domain.FeynmanPromptModeId
import com.selfcarehero.nativeapp.domain.FeynmanReviewChoice
import com.selfcarehero.nativeapp.domain.LearnItem
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.RecallAttempt
import com.selfcarehero.nativeapp.domain.RecallCaptureCategoryId
import com.selfcarehero.nativeapp.domain.RecallCategoryFilter
import com.selfcarehero.nativeapp.domain.RecallStatusFilter
import com.selfcarehero.nativeapp.domain.RecallTopicStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FeynmanRecallParityTest {

    private val today = "2026-12-01"

    @Test
    fun deckClassifiesAllSixLifecycleStatesDeterministically() {
        val newlyCaptured = LearnedItem(
            id = "li_new",
            title = "Spaced Retrieval",
            takeaway = "Testing yourself beats rereading.",
            repetitions = 0,
            nextReviewDate = today
        )
        val learning = LearnedItem(
            id = "li_learning",
            title = "Dual Coding",
            takeaway = "Pair verbal and visual traces.",
            repetitions = 1,
            intervalDays = 2,
            nextReviewDate = "2026-12-02",
            masteryLevel = "familiar",
            lastReviewedDate = today
        )
        val due = LearnedItem(
            id = "li_due",
            title = "Interleaving",
            takeaway = "Mix categories during recall.",
            repetitions = 2,
            intervalDays = 4,
            nextReviewDate = today,
            masteryLevel = "retained",
            lastReviewedDate = "2026-11-27"
        )
        val recalled = LearnedItem(
            id = "li_recalled",
            title = "Desirable Difficulty",
            takeaway = "Moderate struggle boosts durable encoding.",
            repetitions = 3,
            intervalDays = 7,
            nextReviewDate = "2026-12-08",
            masteryLevel = "retained",
            lastReviewedDate = today
        )
        val needsReview = LearnedItem(
            id = "li_fuzzy",
            title = "State Dependent Memory",
            takeaway = "Context cues help retrieval.",
            repetitions = 1,
            intervalDays = 1,
            nextReviewDate = "2026-11-28",
            lastReviewedDate = "2026-11-27"
        )
        val mastered = LearnedItem(
            id = "li_mastered",
            title = "Working Memory Limits",
            takeaway = "Chunking overcomes 4-slot cap.",
            repetitions = 6,
            intervalDays = 60,
            nextReviewDate = "2027-01-30",
            masteryLevel = "mastered",
            lastReviewedDate = today
        )

        val deck = FeynmanEngine.buildFeynmanTopicDeck(
            learnedItems = listOf(newlyCaptured, learning, due, recalled, needsReview, mastered),
            learnStack = emptyList(),
            recallAttempts = listOf(
                RecallAttempt(
                    id = "att_1",
                    topicId = "li_fuzzy",
                    difficulty = "hard",
                    createdAt = "2026-11-30T10:00:00Z"
                )
            ),
            localDateStr = today
        )

        val byId = deck.associateBy { it.id }
        assertEquals(RecallTopicStatus.NEWLY_CAPTURED, byId.getValue("li_new").status)
        assertEquals(RecallTopicStatus.LEARNING, byId.getValue("li_learning").status)
        assertEquals(RecallTopicStatus.DUE, byId.getValue("li_due").status)
        assertEquals(RecallTopicStatus.RECALLED, byId.getValue("li_recalled").status)
        assertEquals(RecallTopicStatus.NEEDS_REVIEW, byId.getValue("li_fuzzy").status)
        assertEquals(RecallTopicStatus.COMPLETED, byId.getValue("li_mastered").status)

        // Urgent needs_review leads sorted deck
        assertEquals("li_fuzzy", deck.first().id)

        val counts = FeynmanEngine.getRecallStatusCounts(deck)
        assertEquals(6, counts[RecallStatusFilter.ALL])
        assertEquals(1, counts[RecallStatusFilter.NEWLY_CAPTURED])
        assertEquals(1, counts[RecallStatusFilter.LEARNING])
        assertEquals(1, counts[RecallStatusFilter.DUE])
        assertEquals(1, counts[RecallStatusFilter.RECALLED])
        assertEquals(1, counts[RecallStatusFilter.NEEDS_REVIEW])
        assertEquals(1, counts[RecallStatusFilter.COMPLETED])
    }

    @Test
    fun quickCaptureValidatesTitleAndSupportsMinimalFrictionWithoutReference() {
        val emptyErr = FeynmanEngine.validateQuickCaptureInput("   ")
        assertFalse(emptyErr.valid)
        assertNotNull(emptyErr.error)

        val tooLong = FeynmanEngine.validateQuickCaptureInput("a".repeat(141))
        assertFalse(tooLong.valid)

        val ok = FeynmanEngine.validateQuickCaptureInput("Zero-friction capture")
        assertTrue(ok.valid)
        assertNull(ok.error)

        val captured = FeynmanEngine.buildQuickCaptureLearnedItem(
            title = "  Zeigarnik Effect ",
            categoryId = RecallCaptureCategoryId.BIAS,
            referenceAnswer = "",
            promptQuestion = "",
            todayStr = today,
            nowMs = 1796148900000L,
            id = "li_zeig"
        )
        assertEquals("li_zeig", captured.id)
        assertEquals("Zeigarnik Effect", captured.title)
        assertEquals("Cognitive Bias", captured.category)
        assertEquals("mind", captured.pillarId)
        assertEquals("other", captured.sourceType)
        assertEquals(today, captured.nextReviewDate)
        assertEquals("seedling", captured.masteryLevel)
        assertNull(captured.recallAnswer)
    }

    @Test
    fun filtersSearchAndLowEnergyPriorityQueueBehaveCorrectly() {
        val deck = FeynmanEngine.buildFeynmanTopicDeck(
            learnedItems = listOf(
                LearnedItem(
                    id = "1",
                    title = "Fundamental Attribution Error",
                    domain = "Cognitive Bias",
                    takeaway = "Overweight personality over situation.",
                    nextReviewDate = today
                ),
                LearnedItem(
                    id = "2",
                    title = "Nonviolent Requests",
                    domain = "Communication",
                    takeaway = "Ask specifically without demand.",
                    nextReviewDate = "2026-12-09",
                    repetitions = 3,
                    intervalDays = 8,
                    masteryLevel = "retained",
                    lastReviewedDate = today
                ),
                LearnedItem(
                    id = "3",
                    title = "Deep Work Rituals",
                    domain = "Reading Note",
                    sourceType = "book",
                    takeaway = "Environment triggers focus.",
                    nextReviewDate = "2026-11-29",
                    repetitions = 1,
                    lastReviewedDate = "2026-11-28"
                ),
                LearnedItem(
                    id = "4",
                    title = "Micro-Habits",
                    domain = "Habits & Craft",
                    takeaway = "Two-minute start rule.",
                    nextReviewDate = today
                )
            ),
            learnStack = emptyList(),
            recallAttempts = emptyList(),
            localDateStr = today
        )

        val biasOnly = FeynmanEngine.filterFeynmanDeck(
            topics = deck,
            categoryFilter = RecallCategoryFilter.BIAS
        )
        assertEquals(listOf("1"), biasOnly.map { it.id })

        val readingSearch = FeynmanEngine.filterFeynmanDeck(
            topics = deck,
            categoryFilter = RecallCategoryFilter.READING,
            searchQuery = "rituals"
        )
        assertEquals(listOf("3"), readingSearch.map { it.id })

        val lowEnergy = FeynmanEngine.getLowEnergyRecallDeck(deck, maxItems = 3)
        assertEquals(3, lowEnergy.size)
        assertTrue(lowEnergy.none { it.status == RecallTopicStatus.RECALLED })
        assertEquals("3", lowEnergy.first().id) // Overdue needs_review first
    }

    @Test
    fun editMasteredAndRecallSyncPreserveFieldsAndSupportTeachBack() {
        val initialLearned = listOf(
            LearnedItem(
                id = "li_1",
                title = "Old Title",
                category = "Concept",
                takeaway = "Old takeaway",
                nextReviewDate = today
            )
        )
        val editedLearned = FeynmanEngine.applyLearnedItemEdit(
            items = initialLearned,
            topicId = "li_1",
            title = "Revised Title",
            categoryId = RecallCaptureCategoryId.READING,
            referenceAnswer = "New book insight",
            promptQuestion = "What is the key mechanism?",
            nowMs = 2000L
        )
        assertEquals("Revised Title", editedLearned.first().title)
        assertEquals("book", editedLearned.first().sourceType)
        assertEquals("New book insight", editedLearned.first().recallAnswer)
        assertEquals("What is the key mechanism?", editedLearned.first().recallPrompt)

        val initialStack = listOf(
            LearnItem(
                id = "ls_1",
                title = "Stack Old",
                category = "concept",
                summary = "Draft summary",
                whyNote = "Old why",
                learnedDate = today
            )
        )
        val editedStack = FeynmanEngine.applyLearnStackTopicEdit(
            learnStack = initialStack,
            topicId = "ls_1",
            title = "Feynman Technique",
            category = "communication",
            summary = "Expose gaps by teaching simply.",
            whyNote = "Prevents fluency illusion"
        )
        assertEquals("Feynman Technique", editedStack.first().title)
        assertEquals("communication", editedStack.first().category)

        // Recall attempt updates both models coherently ("hard" vs "ok" vs "easy")
        val updatedStackHard = FeynmanEngine.computeUpdatedLearnStackFromRecall(
            item = editedStack.first(),
            userAnswer = "My plain explanation",
            missingPieceNote = "Forgot edge condition",
            difficulty = "hard",
            reviewChoice = FeynmanReviewChoice.SOON,
            nextReviewDate = "2026-12-02",
            todayStr = today,
            nowMs = 3000L
        )
        assertEquals(1, updatedStackHard.masteryRating)
        assertEquals("Forgot edge condition", updatedStackHard.teachBackNote)
        assertEquals("My plain explanation", updatedStackHard.userExplanation)

        val updatedLearnedEasy = FeynmanEngine.computeUpdatedLearnedItemFromRecall(
            item = editedLearned.first(),
            difficulty = "easy",
            reviewChoice = FeynmanReviewChoice.NEXT_WEEK,
            nextReviewDate = "2026-12-08",
            intervalDays = 7,
            todayStr = today,
            nowMs = 4000L
        )
        assertEquals(1, updatedLearnedEasy.repetitions)
        assertEquals(7, updatedLearnedEasy.intervalDays)
        assertEquals("retained", updatedLearnedEasy.masteryLevel)

        val mastered = FeynmanEngine.buildMasteredLearnedItem(updatedLearnedEasy, today, 5000L)
        assertEquals("mastered", mastered.masteryLevel)
        assertEquals(60, mastered.intervalDays)
        assertTrue(mastered.repetitions >= 6)
    }

    @Test
    fun nextActionGuidanceAndNextRecallSlotSuggestionWork() {
        val newly = FeynmanEngine.buildCustomFeynmanTopic("Test Concept")
        val guidance = FeynmanEngine.getRecallNextActionGuidance(newly, today)
        assertTrue(guidance.isUrgent)
        assertTrue(guidance.reviewStatusLabel.contains("Newly captured"))

        assertEquals("10:30", FeynmanEngine.suggestNextRecallStartTime(10 * 60 + 11))
        assertEquals("22:00", FeynmanEngine.suggestNextRecallStartTime(23 * 60))

        val modesFeedback = FeynmanEngine.evaluateFeynmanAttempt(
            modeId = FeynmanPromptModeId.EXPLAIN_SIMPLY,
            topicTitle = "Active Recall",
            answer = "Testing memory builds stronger pathways than passive rereading.",
            referenceAnswer = "Retrieval practice strengthens memory.",
            confidence = 3
        )
        assertTrue(modesFeedback.hasReference)
        assertNull(modesFeedback.confidenceNotice)
    }

    @Test
    fun dec013PreservesModelsWithoutAddingIsArchivedToLearnedOrLearnItem() {
        val candidates = listOf(
            File("app/src/main/java/com/selfcarehero/nativeapp/domain/Models.kt"),
            File("native/app/src/main/java/com/selfcarehero/nativeapp/domain/Models.kt")
        )
        val modelsFile = candidates.firstOrNull { it.exists() }
        if (modelsFile != null) {
            val content = modelsFile.readText()
            val learnBlock = content.substringAfter("data class LearnItem(").substringBefore(")")
            val learnedBlock = content.substringAfter("data class LearnedItem(").substringBefore(")")
            assertFalse("DEC-013: LearnItem must not add isArchived", learnBlock.contains("isArchived"))
            assertFalse("DEC-013: LearnedItem must not add isArchived", learnedBlock.contains("isArchived"))
        }
    }
}
