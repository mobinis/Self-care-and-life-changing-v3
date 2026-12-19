package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DomainBaseline
import com.selfcarehero.nativeapp.domain.EcosystemNodeKind
import com.selfcarehero.nativeapp.domain.EmotionalWeather
import com.selfcarehero.nativeapp.domain.GoodDeedEntry
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RelationshipContact
import com.selfcarehero.nativeapp.domain.SelfCarePsychologyEngine
import com.selfcarehero.nativeapp.domain.SelfCompassionDraft
import com.selfcarehero.nativeapp.domain.SystemActionLevel
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.ToolkitTab
import com.selfcarehero.nativeapp.domain.TransformationDomain
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SelfCarePsychologyEngineTest {

    @Test
    fun resolveWeatherCoversAllFiveStatesAndDefaultsToBreezy() {
        assertEquals(5, EmotionalWeather.entries.size)
        EmotionalWeather.entries.forEach { w ->
            assertEquals(w, SelfCarePsychologyEngine.resolveWeather(w.id.uppercase(Locale.ROOT)))
            assertTrue(w.affirmation.isNotBlank())
            assertTrue(w.gentleAction.isNotBlank())
        }
        assertEquals(EmotionalWeather.BREEZY, SelfCarePsychologyEngine.resolveWeather(null))
        assertEquals(EmotionalWeather.BREEZY, SelfCarePsychologyEngine.resolveWeather("unknown-mood"))
        assertTrue(EmotionalWeather.RAINY.suggestLowEnergy)
        assertTrue(EmotionalWeather.TENDER.suggestLowEnergy)
        assertEquals(ToolkitTab.COMPASSION, EmotionalWeather.TENDER.suggestedTab)
    }

    @Test
    fun buildSelfCompassionLetterFormatsThreeStepsAndUsesWarmFallbacks() {
        val custom = SelfCarePsychologyEngine.buildSelfCompassionLetter(
            SelfCompassionDraft(
                moment = "Missed a deadline and felt discouraged",
                humanTruth = "Everyone hits hard weeks",
                kindWords = "Rest tonight and start fresh tomorrow"
            )
        )
        assertTrue(custom.contains("Self-Compassion Pause"))
        assertTrue(custom.contains("What I notice: Missed a deadline and felt discouraged"))
        assertTrue(custom.contains("Shared humanity: Everyone hits hard weeks"))
        assertTrue(custom.contains("Kindness to myself: Rest tonight and start fresh tomorrow"))

        val blank = SelfCarePsychologyEngine.buildSelfCompassionLetter(SelfCompassionDraft())
        assertTrue(blank.contains(SelfCarePsychologyEngine.COMMON_HUMANITY_REMINDERS.first()))
    }

    @Test
    fun boundaryScriptsHaveUniqueIdsAndWarmCopy() {
        val scripts = SelfCarePsychologyEngine.BOUNDARY_SCRIPTS
        assertEquals(4, scripts.size)
        assertEquals(scripts.size, scripts.map { it.id }.toSet().size)
        scripts.forEach { script ->
            assertTrue(script.title.isNotBlank())
            assertTrue(script.situation.isNotBlank())
            assertTrue(script.script.length >= 40)
            assertTrue(script.gentleTip.isNotBlank())
        }
    }

    @Test
    fun collectPocketWinsPullsLiveDataAndFallsBackWhenSparse() {
        val emptyWins = SelfCarePsychologyEngine.collectPocketWins(AppState())
        assertTrue("Expected at least 3 warm fallback wins", emptyWins.size >= 3)
        assertTrue(emptyWins.any { it.source == "affirmation" })

        val richState = AppState(
            jr = listOf(
                JournalEntry(id = "j1", d = "2026-12-17", m = 5, t = "Warm tea by the sunlit window", g = listOf("gratitude")),
                JournalEntry(id = "j2", d = "2026-12-16", m = 2, t = "Low mood entry should be excluded", g = emptyList())
            ),
            goodDeeds = listOf(
                GoodDeedEntry(id = "g1", d = "2026-12-17", tm = "14:00", target = "self", text = "Took an unhurried lunch break")
            ),
            timeBlocks = listOf(
                TimeBlockTask(id = "b1", title = "Sketch UI flow", estimatedDurationMinutes = 40, date = "2026-12-17", completed = true, category = "deep-work"),
                TimeBlockTask(id = "b2", title = "Unfinished block", estimatedDurationMinutes = 30, date = "2026-12-17", completed = false, category = "systems")
            ),
            learnedItems = listOf(
                LearnedItem(id = "l1", title = "Tiny stones beat heroic bursts")
            )
        )
        val wins = SelfCarePsychologyEngine.collectPocketWins(richState)
        assertEquals(4, wins.size)
        assertTrue(wins.any { it.label == "Saved gratitude" && it.detail.contains("Warm tea") })
        assertTrue(wins.none { it.detail.contains("Low mood entry") })
        assertTrue(wins.any { it.source == "deed" && it.label.contains("Self") })
        assertTrue(wins.any { it.source == "block" && it.detail.contains("40m") })
        assertTrue(wins.any { it.source == "learning" && it.detail.contains("Tiny stones") })
    }

    @Test
    fun computeLifeEcosystemGraphBuildsUniqueNodesValidEdgesAndCrossLinks() {
        val today = "2026-12-18"
        val state = AppState(
            relationshipContacts = listOf(
                RelationshipContact(id = "c1", name = "Elena", relationshipType = "friend", targetCadenceDays = 7, lastCheckInDate = "2026-12-01"),
                RelationshipContact(id = "c2", name = "Sam", relationshipType = "family", targetCadenceDays = 7, lastCheckInDate = "2026-12-17")
            ),
            connectedDomains = listOf(
                TransformationDomain(
                    id = "d1",
                    key = "health",
                    name = "Vitality",
                    whyItMatters = "Energy for the people I love",
                    baseline = DomainBaseline(currentScore = 6, targetScore = 9),
                    habitIds = listOf("h1")
                )
            ),
            systems = listOf(
                LifeSystem(
                    id = "s1",
                    name = "Morning Anchor",
                    domainId = "d1",
                    practiceIds = listOf("h1"),
                    minimum = SystemActionLevel(level = "minimum", title = "Drink water", description = "", kind = "check"),
                    preferredTime = "morning",
                    status = "active"
                )
            ),
            nodes = listOf(
                NodeItem(id = "h1", p = "Body", n = "Morning walk", nature = "habit")
            ),
            learnedItems = listOf(
                LearnedItem(id = "l1", title = "Self-compassion beats shame", nextReviewDate = "2026-12-18")
            )
        )

        val graph = SelfCarePsychologyEngine.computeLifeEcosystemGraph(state, todayIso = today)
        val nodeIds = graph.nodes.map { it.id }.toSet()

        assertEquals(graph.nodes.size, nodeIds.size)
        assertTrue(nodeIds.contains("self:center"))
        assertEquals(1, graph.duePeopleCount)
        assertNotNull(graph.primaryDuePerson)
        assertEquals("Elena", graph.primaryDuePerson?.name)

        graph.nodes.forEach { node ->
            assertTrue("nx out of bounds for ${node.id}: ${node.nx}", node.nx in 0f..1f)
            assertTrue("ny out of bounds for ${node.id}: ${node.ny}", node.ny in 0f..1f)
        }
        graph.edges.forEach { edge ->
            assertTrue("Invalid fromId ${edge.fromId}", edge.fromId in nodeIds)
            assertTrue("Invalid toId ${edge.toId}", edge.toId in nodeIds)
        }

        // Cross-links: habit -> domain, habit -> system, system -> domain
        assertTrue(graph.edges.any { it.fromId == "habit:h1" && it.toId == "domain:d1" })
        assertTrue(graph.edges.any { it.fromId == "habit:h1" && it.toId == "system:s1" })
        assertTrue(graph.edges.any { it.fromId == "system:s1" && it.toId == "domain:d1" })

        val wisdomNode = graph.nodes.firstOrNull { it.kind == EcosystemNodeKind.WISDOM }
        assertNotNull(wisdomNode)
        assertTrue(wisdomNode!!.isDue)
    }
}
