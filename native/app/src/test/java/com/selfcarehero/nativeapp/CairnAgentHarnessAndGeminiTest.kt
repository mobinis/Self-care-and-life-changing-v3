package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AgentConversationTurn
import com.selfcarehero.nativeapp.domain.AgentFlightMode
import com.selfcarehero.nativeapp.domain.AiContextGraphBuilder
import com.selfcarehero.nativeapp.domain.AiContextScope
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CairnAgentHarnessEngine
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.DirectAiTransportClient
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.LifeAtlasEngine
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.ToolRiskTier
import com.selfcarehero.nativeapp.domain.WholeAppControlRegistry
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class CairnAgentHarnessAndGeminiTest {

    private fun resolveAppJavaRoot(): File {
        val candidates = listOf(File("native/app/src/main/java"), File("src/main/java"), File("app/src/main/java"))
        return candidates.first { it.exists() }
    }

    @Test
    fun geminiPayloadAndHeadersKeepKeyOutOfUrlAndUseLowercaseSchemas() {
        val url = DirectAiTransportClient.buildGeminiUrl(
            baseUrl = "https://generativelanguage.googleapis.com/",
            modelId = "gemini-4-hydrogen"
        )
        assertEquals("https://generativelanguage.googleapis.com/v1beta/models/gemini-4-hydrogen:generateContent", url)
        assertFalse("API key must never appear in query URL", url.contains("key="))

        val headers = DirectAiTransportClient.buildGeminiHeaders("secret-gem-key-123")
        assertEquals("secret-gem-key-123", headers["x-goog-api-key"])

        val payload = DirectAiTransportClient.buildGeminiGenerateContentPayload(
            systemPrompt = "Be concise",
            turns = listOf(AgentConversationTurn(role = "user", text = "Plan a 30m focus block")),
            tools = WholeAppControlRegistry.TOOLS
        )
        assertNotNull(payload["system_instruction"])
        val fnDecls = payload["tools"]!!.jsonArray.first().jsonObject["functionDeclarations"]!!.jsonArray
        assertEquals(WholeAppControlRegistry.TOOLS.size, fnDecls.size)
        val firstParamsType = fnDecls.first().jsonObject["parameters"]!!.jsonObject["type"]!!.jsonPrimitive.content
        assertEquals("object", firstParamsType)
    }

    @Test
    fun freefallAutoExecutesLowRiskEditsWithUndoWhileStagingConsequentialEdits() {
        val base = SeedDataFactory.createInitialState()
        val bundle = AiContextGraphBuilder.buildContextBundle(base, routeId = "timeblocking")
        val callCount = AtomicInteger(0)

        val outcome = CairnAgentHarnessEngine.runAgentLoop(
            initialState = base,
            userPrompt = "Add a 25m focus block and a gentle reminder at 16:30",
            flightMode = AgentFlightMode.FREEFALL,
            providerKind = DirectAiProviderKind.GOOGLE_GEMINI,
            baseUrl = "https://generativelanguage.googleapis.com",
            modelId = "gemini-4-hydrogen",
            apiKey = "test-gem-key",
            contextBundle = bundle,
            priorConversation = emptyList(),
            todayStr = "2026-12-18",
            httpExecutor = { url, headers, _, _ ->
                assertEquals("test-gem-key", headers["x-goog-api-key"])
                assertTrue(url.contains("gemini-4-hydrogen:generateContent"))
                val step = callCount.incrementAndGet()
                if (step == 1) {
                    Result.success(
                        """
                        {
                          "candidates": [{
                            "content": {
                              "parts": [
                                {"functionCall": {"name": "create_time_block", "args": {"title": "Deep Write", "durationMinutes": 25, "startTime": "14:00"}}},
                                {"functionCall": {"name": "create_gentle_reminder", "args": {"title": "Stretch", "timeHm": "16:30", "deliveryMode": "normal"}}}
                              ]
                            }
                          }]
                        }
                        """.trimIndent()
                    )
                } else {
                    Result.success(
                        """{"candidates":[{"content":{"parts":[{"text":"Scheduled Deep Write at 14:00 and staged the reminder."}]}}]}"""
                    )
                }
            }
        )

        val updated = outcome.updatedState
        assertNotNull("Freefall must commit LOW_RISK time block automatically", updated)
        assertTrue(updated!!.timeBlocks.orEmpty().any { it.title == "Deep Write" })
        assertEquals(1, outcome.executedActions.size)
        assertNotNull(outcome.executedActions.first().beforeStateJson)

        val restored = WholeAppControlRegistry.decodeSnapshot(outcome.executedActions.first().beforeStateJson)
        assertNotNull(restored)
        assertFalse(restored!!.timeBlocks.orEmpty().any { it.title == "Deep Write" })

        assertEquals("CONSEQUENTIAL gentle reminder must be staged for approval", 1, outcome.newProposals.size)
        assertEquals("create_gentle_reminder", outcome.newProposals.first().toolName)
    }

    @Test
    fun openSkyStagesLowRiskWhileSpacediveChainsCrossHubReads() {
        val base = SeedDataFactory.createInitialState()
        val bundle = AiContextGraphBuilder.buildContextBundle(base, routeId = "growth", growthHubId = "roadmap")

        // OpenSky holds even LOW_RISK writes
        val openSky = CairnAgentHarnessEngine.runOfflineDeterministicHarness(
            initialState = base,
            userPrompt = "Schedule \"Deep Focus\" for 40 min",
            flightMode = AgentFlightMode.OPENSKY,
            contextBundle = bundle,
            todayStr = "2026-12-18"
        )
        assertNull("OpenSky must never auto-mutate state", openSky.updatedState)
        assertTrue(openSky.newProposals.any { it.toolName == "create_time_block" })

        // Spacedive chains multi-hub READ_ONLY tools up to 6 turns
        val hopCounter = AtomicInteger(0)
        val spacedive = CairnAgentHarnessEngine.runAgentLoop(
            initialState = base,
            userPrompt = "Deep audit across all hubs",
            flightMode = AgentFlightMode.SPACEDIVE,
            providerKind = DirectAiProviderKind.GOOGLE_GEMINI,
            baseUrl = "https://generativelanguage.googleapis.com",
            modelId = "gemini-4-neon",
            apiKey = "test-key",
            contextBundle = bundle,
            priorConversation = emptyList(),
            httpExecutor = { _, _, _, _ ->
                when (hopCounter.incrementAndGet()) {
                    1 -> Result.success("""{"candidates":[{"content":{"parts":[{"functionCall":{"name":"inspect_today_overview","args":{}}}]}}]}""")
                    2 -> Result.success("""{"candidates":[{"content":{"parts":[{"functionCall":{"name":"find_free_time_windows","args":{"minMinutes":30}}}]}}]}""")
                    3 -> Result.success("""{"candidates":[{"content":{"parts":[{"functionCall":{"name":"list_life_systems","args":{}}}]}}]}""")
                    4 -> Result.success("""{"candidates":[{"content":{"parts":[{"functionCall":{"name":"list_due_recall_and_learning","args":{}}}]}}]}""")
                    5 -> Result.success("""{"candidates":[{"content":{"parts":[{"functionCall":{"name":"inspect_life_atlas","args":{"filter":"due"}}}]}}]}""")
                    else -> Result.success("""{"candidates":[{"content":{"parts":[{"text":"Synthesized cross-hub briefing across all 5 hubs."}]}}]}""")
                }
            }
        )
        assertEquals(6, hopCounter.get())
        assertTrue(spacedive.assistantMessage.traceSteps.count { it.phase == "read" } >= 5)
    }

    @Test
    fun hardAlarmSafetyBoundaryIsStrictlyEnforcedAcrossAllModes() {
        val base = SeedDataFactory.createInitialState().copy(
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "tb_meds",
                    title = "Morning Medicine",
                    category = "admin",
                    estimatedDurationMinutes = 10,
                    scheduledTime = "08:00",
                    date = "2026-12-18",
                    hardAlarmEnabled = true,
                    inTimeline = true
                )
            )
        )

        val blockedResched = WholeAppControlRegistry.executeTool(
            state = base,
            toolName = "reschedule_time_block",
            args = buildJsonObject { put("blockQuery", "tb_meds"); put("startTime", "09:00") },
            allowWrite = true
        )
        assertFalse(blockedResched.ok)
        assertTrue(blockedResched.rejectedReason?.contains("protected") == true)

        val blockedHardRem = WholeAppControlRegistry.executeTool(
            state = base,
            toolName = "create_gentle_reminder",
            args = buildJsonObject { put("title", "Wake"); put("timeHm", "06:30"); put("deliveryMode", "hard") },
            allowWrite = true
        )
        assertFalse(blockedHardRem.ok)
    }

    @Test
    fun contextGraphRedactsSecretsCalculatesFreeWindowsAndCoversAll33Tools() {
        val state = SeedDataFactory.createInitialState().copy(
            pinHash = "SUPER_SECRET_HASH_9999",
            jr = listOf(JournalEntry(id = "j1", d = "2026-12-18", m = 3, t = "Call Jordan at secretword", g = emptyList()))
        )
        val bundle = AiContextGraphBuilder.buildContextBundle(
            state = state,
            routeId = "growth",
            growthHubId = "systems",
            scope = AiContextScope(
                selectedJournalEntryIds = listOf("j1"),
                customRedactions = listOf("secretword")
            ),
            todayStr = "2026-12-18",
            nowMinutes = 9 * 60
        )
        assertFalse(bundle.promptPrefix.contains("SUPER_SECRET_HASH_9999"))
        assertFalse(bundle.promptPrefix.contains("secretword"))
        assertEquals(33, WholeAppControlRegistry.TOOLS.size)
        assertEquals(13, WholeAppControlRegistry.TOOLS.count { it.riskTier == ToolRiskTier.READ_ONLY })
        assertTrue(AiContextGraphBuilder.computeFreeWindows(state, "2026-12-18", 9 * 60).isNotEmpty())
    }

    @Test
    fun courseAndLibraryRegistryToolsExecuteAndSearchWorkspaceFindsCourses() {
        val base = SeedDataFactory.createInitialState()
        val listed = WholeAppControlRegistry.executeTool(
            state = base,
            toolName = "list_courses_and_library",
            args = buildJsonObject { put("filter", "courses") },
            todayStr = "2026-12-18",
            nowMs = 10_000L
        )
        assertTrue(listed.ok)
        assertTrue(listed.outputJson["courses"]!!.jsonArray.isNotEmpty())

        val searched = WholeAppControlRegistry.executeTool(
            state = base,
            toolName = "search_workspace",
            args = buildJsonObject { put("query", "Deep Focus") },
            todayStr = "2026-12-18",
            nowMs = 10_001L
        )
        assertTrue(searched.ok)
        assertTrue(searched.outputJson["hits"]!!.jsonArray.any {
            it.jsonPrimitive.content.contains("course[") && it.jsonPrimitive.content.contains("Deep Focus")
        })

        val toggled = WholeAppControlRegistry.executeTool(
            state = base,
            toolName = "toggle_course_lesson",
            args = buildJsonObject { put("courseQuery", "Deep Focus") },
            todayStr = "2026-12-18",
            nowMs = 10_002L,
            allowWrite = true
        )
        assertTrue(toggled.ok)
        assertNotNull(toggled.nextState)

        val scheduled = WholeAppControlRegistry.executeTool(
            state = toggled.nextState!!,
            toolName = "schedule_learning_block",
            args = buildJsonObject {
                put("entityType", "course")
                put("query", "Deep Focus")
                put("durationMinutes", 30)
            },
            todayStr = "2026-12-18",
            nowMs = 10_003L,
            allowWrite = true
        )
        assertTrue(scheduled.ok)
        assertTrue(scheduled.nextState!!.timeBlocks.orEmpty().any {
            it.linkedEntityType == "course" || it.linkedEntityType == "course_lesson"
        })
    }

    @Test
    fun androidKeystoreCipherFailsClosedOnAndroidBuilds() {
        val src = File(resolveAppJavaRoot(), "com/selfcarehero/nativeapp/data/AndroidKeystoreJournalCipher.kt").readText()
        assertFalse("Must never silently fall back to plaintext BASE64_ENC on Android", src.contains("BASE64_ENC"))
        assertTrue(src.contains("throw IllegalStateException"))
    }
}
