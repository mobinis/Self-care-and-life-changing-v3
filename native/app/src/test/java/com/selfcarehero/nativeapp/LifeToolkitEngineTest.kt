package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.LifeToolkitEngine
import com.selfcarehero.nativeapp.domain.MatrixQuadrant
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.ToolkitTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeToolkitEngineTest {

    @Test
    fun parseBrainDumpLinesStripsBulletsFiltersBlanksAndCapsAt12() {
        val raw = """
            - Walk outside for 20m
            *   
            1. Finish architecture spec
            2) Call mom
            • Tidy desk
            
            6. Line six
            7. Line seven
            8. Line eight
            9. Line nine
            10. Line ten
            11. Line eleven
            12. Line twelve
            13. Line thirteen
            14. Line fourteen
        """.trimIndent()

        val parsed = LifeToolkitEngine.parseBrainDumpLines(raw)
        assertEquals(12, parsed.size)
        assertEquals("Walk outside for 20m", parsed[0])
        assertEquals("Finish architecture spec", parsed[1])
        assertEquals("Call mom", parsed[2])
        assertEquals("Tidy desk", parsed[3])
        assertEquals("Line thirteen", parsed[11])
    }

    @Test
    fun inferQuickBlockMetaCoversAllSixCanonicalCategories() {
        val health = LifeToolkitEngine.inferQuickBlockMeta("Morning walk and stretch")
        assertEquals("health", health.category)
        assertEquals("calm", health.energy)
        assertEquals(30, health.durationMinutes)

        val learning = LifeToolkitEngine.inferQuickBlockMeta("Study chapter 3 course notes")
        assertEquals("learning", learning.category)
        assertEquals("steady", learning.energy)
        assertEquals(30, learning.durationMinutes)

        val relationships = LifeToolkitEngine.inferQuickBlockMeta("Call mom for quick check-in")
        assertEquals("relationships", relationships.category)
        assertEquals("calm", relationships.energy)
        assertEquals(20, relationships.durationMinutes)

        val rest = LifeToolkitEngine.inferQuickBlockMeta("Evening journal and breath reset")
        assertEquals("rest", rest.category)
        assertEquals("calm", rest.energy)
        assertEquals(20, rest.durationMinutes)

        val systems = LifeToolkitEngine.inferQuickBlockMeta("Pay invoices and clean desk")
        assertEquals("systems", systems.category)
        assertEquals("steady", systems.energy)
        assertEquals(25, systems.durationMinutes)

        val deepWork = LifeToolkitEngine.inferQuickBlockMeta("Write quarterly design proposal")
        assertEquals("deep-work", deepWork.category)
        assertEquals("deep", deepWork.energy)
        assertEquals(45, deepWork.durationMinutes)
    }

    @Test
    fun inferHabitCategoryKeySpotChecks() {
        assertEquals("health", LifeToolkitEngine.inferHabitCategoryKey("Body", "Daylight walk"))
        assertEquals("learning", LifeToolkitEngine.inferHabitCategoryKey("Mind", "Feynman recall"))
        assertEquals("relationships", LifeToolkitEngine.inferHabitCategoryKey("People", "Warm check-in"))
        assertEquals("rest", LifeToolkitEngine.inferHabitCategoryKey("Calm", "Evening shutdown"))
        assertEquals("deep-work", LifeToolkitEngine.inferHabitCategoryKey("Craft", "Deep focus sprint"))
        assertEquals("systems", LifeToolkitEngine.inferHabitCategoryKey("Order", "Weekly review"))
    }

    @Test
    fun presetsCriteriaTabsAndDefaultMatrixAreComplete() {
        assertEquals(6, ToolkitTab.entries.size)
        assertEquals(4, MatrixQuadrant.entries.size)

        assertEquals(5, LifeToolkitEngine.RESET_PRESETS.size)
        LifeToolkitEngine.RESET_PRESETS.forEach { preset ->
            assertTrue("Preset ${preset.id} minutes must be > 0", preset.minutes > 0)
            assertEquals("Preset ${preset.id} must have 3 steps", 3, preset.steps.size)
            assertTrue(preset.mood.isNotBlank())
        }

        assertEquals(4, LifeToolkitEngine.DECISION_CRITERIA.size)
        val defaults = LifeToolkitEngine.defaultMatrixItems()
        assertEquals(3, defaults.size)
        assertEquals(MatrixQuadrant.DO, defaults[0].quadrant)
        assertEquals(MatrixQuadrant.SCHEDULE, defaults[1].quadrant)
        assertEquals(MatrixQuadrant.BATCH, defaults[2].quadrant)
    }

    @Test
    fun computeDecisionResultComputesWeightedScoresAndNearTie() {
        // Default A: 4*1.0 + 4*1.3 + 4*1.2 + 3*0.9 = 4.0 + 5.2 + 4.8 + 2.7 = 16.7
        // Default B: 3*1.0 + 3*1.3 + 4*1.2 + 5*0.9 = 3.0 + 3.9 + 4.8 + 4.5 = 16.2
        val diffRes = LifeToolkitEngine.computeDecisionResult(
            optA = "Stay focused",
            optB = "Pivot early",
            scoresA = LifeToolkitEngine.defaultScoresA(),
            scoresB = LifeToolkitEngine.defaultScoresB()
        )
        assertEquals(16.7, diffRes.totalA, 0.001)
        assertEquals(16.2, diffRes.totalB, 0.001)
        assertFalse(diffRes.isNearTie)
        assertEquals("Stay focused", diffRes.winnerLabel)
        assertTrue(diffRes.pctA in 0..100)

        // Exact tie -> near tie message
        val tied = mapOf("energy" to 3, "growth" to 3, "values" to 3, "reversible" to 3)
        val tieRes = LifeToolkitEngine.computeDecisionResult("Plan A", "Plan B", tied, tied)
        assertTrue(tieRes.isNearTie)
        assertEquals(50, tieRes.pctA)
        assertEquals("Near tie — run a small 48h test", tieRes.winnerLabel)
    }

    @Test
    fun formatDecisionJournalTextUsesFallbacksAndOneDecimalScores() {
        val result = LifeToolkitEngine.computeDecisionResult(
            optA = " ",
            optB = " ",
            scoresA = mapOf("energy" to 5, "growth" to 5, "values" to 5, "reversible" to 5),
            scoresB = mapOf("energy" to 1, "growth" to 1, "values" to 1, "reversible" to 1)
        )
        val formatted = LifeToolkitEngine.formatDecisionJournalText(" ", " ", " ", result)
        assertEquals(
            "Decision check: \"Option A vs Option B\" — Option A (22.0) vs Option B (4.4). Leaning: Option A.",
            formatted
        )
    }

    @Test
    fun planBrainDumpCapturesSupportsInboxAndAutoSlotWithoutOverlap() {
        val lines = listOf(
            "Morning walk",
            "Study design patterns",
            "Pay utility bill"
        )
        val today = "2026-12-18"
        val inboxResult = LifeToolkitEngine.planBrainDumpCaptures(
            lines = lines,
            existingTasks = emptyList(),
            autoSlot = false,
            todayStr = today,
            nowMinutes = 9 * 60,
            nowMs = 1_700_000_000_000L
        )
        assertEquals(3, inboxResult.first.size)
        assertEquals(0, inboxResult.second)
        assertTrue(inboxResult.first.all { !it.inTimeline })

        val autoResult = LifeToolkitEngine.planBrainDumpCaptures(
            lines = lines,
            existingTasks = emptyList<TimeBlockTask>(),
            autoSlot = true,
            todayStr = today,
            nowMinutes = 9 * 60,
            nowMs = 1_700_000_000_000L
        )
        assertEquals(3, autoResult.first.size)
        assertEquals(3, autoResult.second)
        assertTrue(autoResult.first.all { it.inTimeline })

        // Verify scheduled ranges do not overlap
        val ranges = autoResult.first.map { task ->
            val parts = task.scheduledTime.split(":")
            val start = parts[0].toInt() * 60 + parts[1].toInt()
            start until (start + task.estimatedDurationMinutes)
        }.sortedBy { it.first }
        for (i in 0 until ranges.size - 1) {
            assertTrue(
                "Expected non-overlapping slots, got ${ranges[i]} and ${ranges[i + 1]}",
                ranges[i].last < ranges[i + 1].first
            )
        }
    }
}
