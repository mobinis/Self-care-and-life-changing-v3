package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CompoundingMetric
import com.selfcarehero.nativeapp.domain.CumulativeHistoryPoint
import com.selfcarehero.nativeapp.domain.DomainBaseline
import com.selfcarehero.nativeapp.domain.ExplorationItem
import com.selfcarehero.nativeapp.domain.GrowthScienceEngine
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.ResearchQuestion
import com.selfcarehero.nativeapp.domain.TransformationDomain
import com.selfcarehero.nativeapp.domain.VirtueEngine
import com.selfcarehero.nativeapp.domain.VirtueRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GrowthScienceAndVirtueTest {

    @Test
    fun franklinVirtuesCycleAndWeeklyMatrixMatchWebContract() {
        assertEquals(13, VirtueEngine.FRANKLIN_VIRTUES.size)
        val keys = (0 until 13).map { VirtueEngine.getWeeklyFocusVirtue("2026-01-01", it).virtue.key }.toSet()
        assertEquals(13, keys.size)

        val today = "2026-12-12"
        var records = VirtueEngine.toggleVirtueInRecords(emptyList(), today, "temperance", 1000L).nextRecords
        records = VirtueEngine.toggleVirtueInRecords(records, "2026-12-11", "temperance", 1001L).nextRecords
        records = VirtueEngine.saveVirtueReflectionInRecords(records, today, "Kept steady calm before sleep.", 1002L)

        val matrix = VirtueEngine.buildFranklinWeeklyMatrix(records, today)
        assertEquals(7, matrix.weekDates.size)
        assertEquals(2, matrix.totalMarks)
        assertEquals("temperance", matrix.strongestVirtueKey)
        assertEquals("Kept steady calm before sleep.", records.first { it.date == today }.eveningReflection)
    }

    @Test
    fun compoundingTransformationExplorationAndRetentionScienceMatchWebContract() {
        val metric = CompoundingMetric(
            id = "cmp_1",
            goalId = "Deep Writing",
            unit = "pages",
            baselineValue = 0.0,
            targetValue = 100.0,
            currentValue = 28.0,
            cumulativeHistory = listOf(
                CumulativeHistoryPoint("2026-12-06", 4.0, 4.0),
                CumulativeHistoryPoint("2026-12-08", 6.0, 10.0),
                CumulativeHistoryPoint("2026-12-10", 8.0, 18.0),
                CumulativeHistoryPoint("2026-12-12", 10.0, 28.0)
            )
        )
        val analytics = GrowthScienceEngine.computeCompoundingAnalytics(metric, "2026-12-12")
        assertEquals(28, analytics.progressPct)
        assertEquals(4, analytics.activeDaysLogged)
        assertEquals(1.35, analytics.clear1PctMultiplier30d, 0.01)
        assertEquals(18, analytics.estimatedDaysToTarget)
        assertEquals(4, analytics.sparklinePoints.size)

        val domains = listOf(
            TransformationDomain(
                id = "dom_health",
                key = "health",
                name = "Vitality",
                baseline = DomainBaseline(status = "measured"),
                goalIds = listOf("g1")
            )
        )
        val trScience = GrowthScienceEngine.computeTransformationScience(domains, emptyList(), emptyList())
        assertEquals("Preparation", trScience.stageOfChange)
        assertEquals(100, trScience.sdtNeeds.autonomyVitalityPct)

        val expScience = GrowthScienceEngine.computeExplorationScience(
            listOf(
                ExplorationItem(
                    id = "exp_1",
                    title = "Breathwork",
                    status = "researching",
                    researchQuestions = listOf(
                        ResearchQuestion("q1", "Why?", "CO2", resolved = true),
                        ResearchQuestion("q2", "How?", null, resolved = false)
                    )
                )
            )
        )
        assertEquals(50, expScience.curiosityClosurePct)
        assertEquals("High Exploration", expScience.ambidexterityLabel)

        val mem = GrowthScienceEngine.computeMemoryRetentionScience(
            listOf(
                LearnedItem(
                    id = "l1",
                    title = "Spacing",
                    repetitions = 3,
                    intervalDays = 14,
                    easeFactor = 2.6,
                    masteryLevel = "retained",
                    nextReviewDate = "2026-12-20"
                )
            ),
            "2026-12-12"
        )
        assertEquals(0, mem.dueNowCount)
        assertEquals(1, mem.retainedCount)
        assertTrue(mem.retentionIndexPct in 50..99)
    }

    @Test
    fun journalHubResolvesVirtueExplorationAndLessonTargets() {
        val state = AppState(
            virtueRecords = listOf(VirtueRecord(date = "2026-12-12", virtues = mapOf("order" to true))),
            explorationItems = listOf(ExplorationItem(id = "e1", title = "Acoustic Guitar")),
            learnedItems = listOf(LearnedItem(id = "l1", title = "Zettelkasten"))
        )
        val virtueLink = JournalHubEngine.resolveLinkLabel(JournalEntityLink("virtue", "order", "Order"), state)
        val expLink = JournalHubEngine.resolveLinkLabel(JournalEntityLink("exploration", "e1", "Old"), state)
        val deadLink = JournalHubEngine.resolveLinkLabel(JournalEntityLink("lesson", "missing", "Gone"), state)

        assertTrue(virtueLink.exists)
        assertEquals("Order", virtueLink.resolvedLabel)
        assertTrue(expLink.exists)
        assertEquals("Acoustic Guitar", expLink.resolvedLabel)
        assertFalse(deadLink.exists)
    }

    @Test
    fun seedDataFactorySeedsLatestBooksVideosExplorationsAndLearnedItems() {
        val initial = com.selfcarehero.nativeapp.domain.SeedDataFactory.createInitialState()
        assertEquals(4, initial.bookResources.size)
        assertEquals(7, initial.videoResources.size)
        assertEquals(1, initial.explorationItems.orEmpty().size)
        assertTrue(initial.learnedItems.orEmpty().isNotEmpty())
        assertTrue(initial.systems.orEmpty().isNotEmpty())

        val prunedBooks = com.selfcarehero.nativeapp.domain.LibraryResourceEngine.removeSeededSampleBooks(initial.bookResources)
        val prunedVideos = com.selfcarehero.nativeapp.domain.LibraryResourceEngine.removeSeededSampleVideos(initial.videoResources)
        assertEquals(0, prunedBooks.size)
        assertEquals(0, prunedVideos.size)
    }
}
