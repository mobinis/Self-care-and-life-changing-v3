package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CognitiveTrap
import com.selfcarehero.nativeapp.domain.CourseItem
import com.selfcarehero.nativeapp.domain.CourseLesson
import com.selfcarehero.nativeapp.domain.CourseModule
import com.selfcarehero.nativeapp.domain.DaySeason
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.GoodDeedEntry
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RelationshipContact
import com.selfcarehero.nativeapp.domain.SanctuaryDepthEngine
import com.selfcarehero.nativeapp.domain.ThoughtReframeDraft
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SanctuaryDepthEngineTest {

    @Test
    fun resolveDaySeasonCoversEntire24HourClock() {
        assertEquals(DaySeason.FIRST_LIGHT, SanctuaryDepthEngine.resolveDaySeason(7))
        assertEquals(DaySeason.GOLDEN_HOUR, SanctuaryDepthEngine.resolveDaySeason(12))
        assertEquals(DaySeason.STEADY_TIDE, SanctuaryDepthEngine.resolveDaySeason(15))
        assertEquals(DaySeason.LANTERN_DUSK, SanctuaryDepthEngine.resolveDaySeason(19))
        assertEquals(DaySeason.QUIET_HEARTH, SanctuaryDepthEngine.resolveDaySeason(23))
        assertEquals(DaySeason.QUIET_HEARTH, SanctuaryDepthEngine.resolveDaySeason(2))
    }

    @Test
    fun computeTodayCairnStackHonorsEmptyStateAndBuildsTaperedGlowStack() {
        val today = "2026-12-18"
        val empty = SanctuaryDepthEngine.computeTodayCairnStack(AppState(), today)
        assertEquals(0, empty.totalRealActs)
        assertEquals(1, empty.stones.size)
        assertEquals("foundation", empty.stones.first().id)
        assertFalse(empty.hasWarmthGlow)

        val rich = AppState(
            nodes = listOf(NodeItem(id = "h1", p = "Body", n = "Morning walk", nature = "habit")),
            ev = listOf(EventRecord(t = 1000L, d = today, n = "h1", c = 1, x = 15)),
            timeBlocks = listOf(
                TimeBlockTask(id = "b1", title = "Deep writing", category = "deep-work", date = today, completed = true, estimatedDurationMinutes = 45)
            ),
            goodDeeds = listOf(
                GoodDeedEntry(id = "g1", d = today, tm = "12:00", target = "self", text = "Rested guilt-free")
            ),
            jr = listOf(
                JournalEntry(id = "j1", d = today, m = 5, t = "Gentle afternoon", g = listOf("self-compassion"))
            ),
            relationshipContacts = listOf(
                RelationshipContact(id = "c1", name = "Maya", relationshipType = "friend", lastCheckInDate = today)
            )
        )
        val stack = SanctuaryDepthEngine.computeTodayCairnStack(rich, today)
        assertTrue(stack.hasWarmthGlow)
        assertEquals(5, stack.totalRealActs)
        assertEquals(5, stack.stones.size)
        // Base stone should be wider than crown stone
        assertTrue(stack.stones.first().widthRatio > stack.stones.last().widthRatio)
        assertTrue(stack.stones.all { it.widthRatio in 0.40f..0.88f })
    }

    @Test
    fun computeSdtNourishmentPulseIdentifiesLowestNeedAndBoundsScores() {
        val today = "2026-12-18"
        val state = AppState(
            ev = listOf(
                EventRecord(d = today, n = "h1", c = 1, x = 15),
                EventRecord(d = "2026-12-17", n = "h1", c = 1, x = 15)
            ),
            timeBlocks = listOf(
                TimeBlockTask(id = "b1", title = "Craft", category = "deep-work", date = today, completed = true),
                TimeBlockTask(id = "b2", title = "Study", category = "learning", date = "2026-12-17", completed = true)
            ),
            systems = listOf(LifeSystem(id = "s1", name = "Focus", status = "active")),
            jr = listOf(JournalEntry(id = "j1", d = today, m = 4, t = "Good"))
        )
        val pulse = SanctuaryDepthEngine.computeSdtNourishmentPulse(state, today)
        assertEquals(3, pulse.gauges.size)
        pulse.gauges.forEach { g ->
            assertTrue("${g.id} score out of bounds: ${g.score}", g.score in 0..100)
        }
        assertEquals("relatedness", pulse.lowestNeed.id)
    }

    @Test
    fun computeStrengthMirrorAggregatesRealEvidenceAcrossFiveStrengths() {
        val state = AppState(
            ev = listOf(EventRecord(d = "2026-12-18", n = "h1", c = 1, x = 15)),
            timeBlocks = listOf(TimeBlockTask(id = "b1", title = "Focus", completed = true)),
            goodDeeds = listOf(GoodDeedEntry(id = "g1", d = "2026-12-18", text = "Helped")),
            relationshipContacts = listOf(RelationshipContact(id = "c1", name = "Leo", totalCheckIns = 3)),
            learnedItems = listOf(LearnedItem(id = "l1", title = "Spaced repetition")),
            courses = listOf(
                CourseItem(
                    id = "co1",
                    title = "Calm Craft",
                    modules = listOf(
                        CourseModule(
                            id = "m1",
                            title = "Start",
                            lessons = listOf(
                                CourseLesson(id = "ls1", title = "L1", completed = true),
                                CourseLesson(id = "ls2", title = "L2", completed = false)
                            )
                        )
                    )
                )
            ),
            jr = listOf(JournalEntry(id = "j1", d = "2026-12-18", m = 4, t = "Reframed", g = listOf("reframe")))
        )
        val mirror = SanctuaryDepthEngine.computeStrengthMirror(state)
        assertEquals(5, mirror.size)
        val byId = mirror.associateBy { it.id }
        assertEquals(2, byId["consistency"]?.count)
        assertEquals(4, byId["kindness"]?.count)
        assertEquals(2, byId["curiosity"]?.count)
        assertEquals(1, byId["presence"]?.count)
        assertEquals(1, byId["courage"]?.count)
    }

    @Test
    fun computeCareCorrelationsReturnsRealDeltaAndSkipsSparseData() {
        assertTrue(SanctuaryDepthEngine.computeCareCorrelations(AppState()).isEmpty())

        val state = AppState(
            jr = listOf(
                JournalEntry(id = "j1", d = "2026-12-18", m = 5, t = "Great"),
                JournalEntry(id = "j2", d = "2026-12-17", m = 2, t = "Low")
            ),
            goodDeeds = listOf(GoodDeedEntry(id = "g1", d = "2026-12-18", text = "Kind note"))
        )
        val insights = SanctuaryDepthEngine.computeCareCorrelations(state)
        assertTrue(insights.isNotEmpty())
        val kindInsight = insights.firstOrNull { it.id == "kindness" }
        assertEquals(3.0, kindInsight?.moodDelta ?: 0.0, 0.05)
    }

    @Test
    fun thoughtReframeAndConversationStartersAndEveningShutdownFormatProperly() {
        val reframe = SanctuaryDepthEngine.buildThoughtReframeEntry(
            ThoughtReframeDraft(
                harshThought = "I failed today",
                trap = CognitiveTrap.ALL_OR_NOTHING,
                groundedReframe = "I moved one steady step today.",
                beliefAfterPercent = 85
            )
        )
        assertTrue(reframe.contains("All-or-nothing"))
        assertTrue(reframe.contains("85%"))

        val starters = SanctuaryDepthEngine.buildConversationStarters(
            RelationshipContact(id = "c1", name = "Hannah", relationshipType = "family", preferredChannel = "call")
        )
        assertEquals(4, starters.size)
        assertTrue(starters.all { it.message.contains("Hannah") })

        val today = "2026-12-18"
        val openBlocks = SanctuaryDepthEngine.collectOpenTodayBlocks(
            AppState(
                timeBlocks = listOf(
                    TimeBlockTask(id = "a", title = "Open task", date = today, completed = false),
                    TimeBlockTask(id = "b", title = "Done task", date = today, completed = true)
                )
            ),
            today
        )
        assertEquals(1, openBlocks.size)
        assertEquals("Open task", openBlocks.first().title)

        val shutdown = SanctuaryDepthEngine.buildEveningShutdownEntry(
            gratitudes = listOf("Warm tea", " ", "Quiet sunset"),
            carriedTitles = listOf("Open task"),
            releasedTitles = listOf("Extra chore"),
            closingIntention = "Rest deeply."
        )
        assertTrue(shutdown.contains("Warm tea"))
        assertTrue(shutdown.contains("Open task"))
        assertTrue(shutdown.contains("Extra chore"))
        assertTrue(shutdown.contains("Rest deeply."))
    }

    @Test
    fun breathingPhaseCyclesThroughAllFourBoxPhases() {
        assertEquals(0, SanctuaryDepthEngine.breathingPhaseAtSecond(0).phaseIndex)
        assertEquals(1, SanctuaryDepthEngine.breathingPhaseAtSecond(5).phaseIndex)
        assertEquals(2, SanctuaryDepthEngine.breathingPhaseAtSecond(9).phaseIndex)
        assertEquals(3, SanctuaryDepthEngine.breathingPhaseAtSecond(13).phaseIndex)
        assertEquals(0, SanctuaryDepthEngine.breathingPhaseAtSecond(16).phaseIndex)
    }
}
