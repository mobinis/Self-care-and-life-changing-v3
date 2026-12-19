package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AiContextGraphBuilder
import com.selfcarehero.nativeapp.domain.AiContextScope
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.EmotionalWeather
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.GoodDeedEntry
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RelationshipContact
import com.selfcarehero.nativeapp.domain.SanctuaryDepthEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SanctuarySyncIntegrationTest {

    private val today = "2026-12-18"
    private val yesterday = "2026-12-17"

    @Test
    fun readPersistedWeatherRespectsDateFreshnessAndFallback() {
        val empty = AppState()
        assertEquals(EmotionalWeather.BREEZY, SanctuaryDepthEngine.readPersistedWeather(empty, today))
        assertFalse(SanctuaryDepthEngine.hasWeatherCheckInToday(empty, today))

        val loggedToday = AppState(
            userSettings = buildJsonObject {
                put(SanctuaryDepthEngine.USER_SETTING_WEATHER_ID, JsonPrimitive("rainy"))
                put(SanctuaryDepthEngine.USER_SETTING_WEATHER_DATE, JsonPrimitive(today))
            }
        )
        assertEquals(EmotionalWeather.RAINY, SanctuaryDepthEngine.readPersistedWeather(loggedToday, today))
        assertTrue(SanctuaryDepthEngine.hasWeatherCheckInToday(loggedToday, today))

        val staleYesterday = AppState(
            userSettings = buildJsonObject {
                put(SanctuaryDepthEngine.USER_SETTING_WEATHER_ID, JsonPrimitive("tender"))
                put(SanctuaryDepthEngine.USER_SETTING_WEATHER_DATE, JsonPrimitive(yesterday))
            }
        )
        assertEquals(EmotionalWeather.BREEZY, SanctuaryDepthEngine.readPersistedWeather(staleYesterday, today))
        assertFalse(SanctuaryDepthEngine.hasWeatherCheckInToday(staleYesterday, today))

        val unknownId = AppState(
            userSettings = buildJsonObject {
                put(SanctuaryDepthEngine.USER_SETTING_WEATHER_ID, JsonPrimitive("tornado"))
                put(SanctuaryDepthEngine.USER_SETTING_WEATHER_DATE, JsonPrimitive(today))
            }
        )
        assertEquals(EmotionalWeather.BREEZY, SanctuaryDepthEngine.readPersistedWeather(unknownId, today))
        assertTrue(SanctuaryDepthEngine.hasWeatherCheckInToday(unknownId, today))
    }

    @Test
    fun cairnStonesCarryNavigableSourceKindsAndEntityIds() {
        val emptyStack = SanctuaryDepthEngine.computeTodayCairnStack(AppState(), today)
        assertEquals("foundation", emptyStack.stones.single().sourceKind)

        val state = AppState(
            nodes = listOf(NodeItem(id = "h_walk", p = "Body", n = "Morning walk", nature = "habit")),
            ev = listOf(EventRecord(t = 1000L, d = today, n = "h_walk", c = 1, x = 15)),
            timeBlocks = listOf(
                TimeBlockTask(id = "tb_write", title = "Deep writing", category = "deep-work", date = today, completed = true, estimatedDurationMinutes = 40)
            ),
            goodDeeds = listOf(
                GoodDeedEntry(id = "gd_tea", d = today, tm = "11:00", target = "self", text = "Made warm tea")
            ),
            jr = listOf(
                JournalEntry(id = "jr_am", d = today, m = 4, t = "Steady morning", g = listOf("morning"))
            ),
            relationshipContacts = listOf(
                RelationshipContact(id = "rel_maya", name = "Maya", relationshipType = "friend", lastCheckInDate = today)
            )
        )
        val stack = SanctuaryDepthEngine.computeTodayCairnStack(state, today)
        val byKind = stack.stones.associateBy { it.sourceKind }
        assertEquals("h_walk", byKind["habit"]?.entityId)
        assertEquals("tb_write", byKind["timeblock"]?.entityId)
        assertEquals("gd_tea", byKind["kindness"]?.entityId)
        assertEquals("jr_am", byKind["reflect"]?.entityId)
        assertEquals("rel_maya", byKind["relationship"]?.entityId)
    }

    @Test
    fun buildEcosystemPulseSummaryReportsSyncedState() {
        val state = AppState(
            userSettings = buildJsonObject {
                put(SanctuaryDepthEngine.USER_SETTING_WEATHER_ID, JsonPrimitive("tender"))
                put(SanctuaryDepthEngine.USER_SETTING_WEATHER_DATE, JsonPrimitive(today))
            },
            relationshipContacts = listOf(
                RelationshipContact(id = "rel_1", name = "Alex", relationshipType = "friend", lastCheckInDate = "2026-12-01", targetCadenceDays = 7)
            )
        )
        val summary = SanctuaryDepthEngine.buildEcosystemPulseSummary(state, todayIso = today, hourOfDay = 19)
        assertTrue(summary.contains("DaySeason=Lantern Dusk"))
        assertTrue(summary.contains("InnerWeather=Tender (logged today)"))
        assertTrue(summary.contains("CairnStones=0"))
        assertTrue(summary.contains("Needs=["))
        assertTrue(summary.contains("QuietestNeed="))
        assertTrue(summary.contains("DueConnections=1"))
    }

    @Test
    fun crossHubSynergyEmitsCompassionOnTenderDayAndClosureForOpenLoops() {
        val rainyState = AppState(
            userSettings = buildJsonObject {
                put(SanctuaryDepthEngine.USER_SETTING_WEATHER_ID, JsonPrimitive("rainy"))
                put(SanctuaryDepthEngine.USER_SETTING_WEATHER_DATE, JsonPrimitive(today))
            },
            timeBlocks = listOf(
                TimeBlockTask(id = "tb_open", title = "Read chapter", date = today, completed = false)
            )
        )
        val rainyActions = CrossHubSynergyEngine.computeTodayCrossHubActions(rainyState, today)
        assertTrue(rainyActions.any { it.routeKind == "compassion" })

        val afterCompassion = rainyState.copy(
            jr = listOf(
                JournalEntry(id = "jr_c", d = today, m = 3, t = "Self-kindness break", g = listOf("compassion"))
            )
        )
        val afterActions = CrossHubSynergyEngine.computeTodayCrossHubActions(afterCompassion, today)
        assertFalse(afterActions.any { it.routeKind == "compassion" })
        assertTrue(afterActions.any { it.routeKind == "evening_closure" })

        val afterClosure = afterCompassion.copy(
            jr = afterCompassion.jr + JournalEntry(id = "jr_e", d = today, m = 4, t = "Day closed", g = listOf("evening-closure"))
        )
        val closedActions = CrossHubSynergyEngine.computeTodayCrossHubActions(afterClosure, today)
        assertFalse(closedActions.any { it.routeKind == "evening_closure" })
    }

    @Test
    fun aiContextGraphIncludesEcosystemPulseWithoutLeakingPrivateJournals() {
        val privateSecret = "ultra private reflection secret phrase 987"
        val state = AppState(
            userSettings = buildJsonObject {
                put(SanctuaryDepthEngine.USER_SETTING_WEATHER_ID, JsonPrimitive("sunny"))
                put(SanctuaryDepthEngine.USER_SETTING_WEATHER_DATE, JsonPrimitive(today))
            },
            jr = listOf(
                JournalEntry(id = "jr_priv", d = today, m = 5, t = privateSecret, g = listOf("private"))
            )
        )
        val bundle = AiContextGraphBuilder.buildContextBundle(
            state = state,
            routeId = "insights",
            scope = AiContextScope(includeUrgesAndMood = true),
            todayStr = today,
            nowMinutes = 12 * 60
        )
        assertTrue(bundle.promptPrefix.contains("InnerWeather=Sunny (logged today)"))
        assertTrue(bundle.promptPrefix.contains("QuietestNeed="))
        assertTrue(bundle.promptPrefix.contains("CairnStones="))
        assertFalse(bundle.promptPrefix.contains(privateSecret))
    }
}
