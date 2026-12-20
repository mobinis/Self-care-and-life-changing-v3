package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudAiHubEngineTest {

    @Test
    fun `default catalog marks providers unconfigured with zero fake local outputs`() {
        val cat = CloudAiHubEngine.defaultCatalog()
        assertFalse(cat.serverProxyActive)
        assertTrue(cat.providers.isNotEmpty())
        assertTrue(cat.providers.none { it.configured })
        assertTrue(cat.providers.all { it.models.isNotEmpty() })
    }

    @Test
    fun `SSRF guard blocks metadata endpoints and unsafe clear-text remote hosts`() {
        assertTrue(CloudAiHubEngine.isSafeServerBaseUrl("https://cairn.example.com"))
        assertTrue(CloudAiHubEngine.isSafeServerBaseUrl("http://127.0.0.1:3000"))
        assertTrue(CloudAiHubEngine.isSafeServerBaseUrl("http://10.0.2.2:3000"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("http://169.254.169.254/latest"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://169.254.169.254"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://10.0.0.1:8443"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://192.168.1.1:8443"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://172.16.0.1:8443"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://127.0.0.1:8443"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://localhost:8443"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://[::1]:8443"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://[0:0:0:0:0:0:0:1]:8443"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://[::ffff:7f00:1]:8443"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://[::ffff:a9fe:a9fe]"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://[::127.0.0.1]"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://2130706433"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://0177.0.0.1"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://127.1"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://localhost.:8443"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://service.internal"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("http://remote.example.com"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("file:///etc/passwd"))
        // N-005: Trailing dots, bare hostnames, zoned IPv6, internal domains, and special-use IPv4/IPv6 ranges
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://api.example.com."))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://intranet"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://metadata"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://host.localdomain"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://router.home.arpa"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://[fe80::1%25eth0]"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://[64:ff9b::127.0.0.1]"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://[64:ff9b:1::1]"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://[100::1]"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://[2001::1]"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://[2001:2::1]"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://[2001:db8::1]"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://[2002:7f00:1::]"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://192.88.99.1"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://198.51.100.1"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://203.0.113.1"))
        assertTrue(CloudAiHubEngine.isSafeServerBaseUrl("https://[2606:2800:220:1:248:1893:25c8:1946]"))
    }

    @Test
    fun `preflight redaction diff excludes secrets, PIN hashes, journal archive and applies custom filters`() {
        val state = AppState(
            connectedGoals = listOf(
                ConnectedGoal(
                    id = "g1",
                    title = "Discuss with alex@example.com about key sk-proj-secret1234567890",
                    priority = "high"
                )
            ),
            jr = listOf(
                JournalEntry(id = "j1", d = "2026-12-12", m = 2, t = "ULTRA PRIVATE DIARY SECRET")
            )
        )
        val defaultPolicy = CloudContextSharePolicy(customRedactions = listOf("alex@example.com", "Alex"))
        val defaultDiff = CloudAiHubEngine.buildPreflightContextDiff(state, defaultPolicy)
        assertFalse(defaultDiff.outgoingText.contains("sk-proj-secret1234567890"))
        assertFalse(defaultDiff.outgoingText.contains("alex@example.com"))
        assertFalse(defaultDiff.outgoingText.contains("ULTRA PRIVATE DIARY SECRET"))
        assertTrue(defaultDiff.excludedDefaults.any { it.contains("PIN") })

        val optInPolicy = defaultPolicy.copy(includeGoalsAndRoadmap = true)
        val diff = CloudAiHubEngine.buildPreflightContextDiff(state, optInPolicy)

        assertTrue(diff.totalRedactedCount >= 2)
        assertFalse(diff.outgoingText.contains("sk-proj-secret1234567890"))
        assertFalse(diff.outgoingText.contains("alex@example.com"))
        assertFalse(diff.outgoingText.contains("ULTRA PRIVATE DIARY SECRET"))
        assertTrue(diff.excludedDefaults.any { it.contains("PIN") })
    }

    @Test
    fun `mid-chat switching preserves visible messages and cancels in-flight task with honest notice`() {
        val initial = CloudAiHubSessionState(
            selectedProviderId = "google_gemini",
            selectedModelId = "gemini-4-hydrogen",
            inFlightRequestId = "req_99",
            messages = listOf(CloudChatMessage(id = "m1", role = "user", text = "Hello", timestamp = 1L)),
            draftPrompt = "Draft waiting"
        )
        val blocked = CloudAiHubEngine.switchCloudChatTarget(
            session = initial,
            nextProviderId = "openai",
            nextModelId = "gpt-4o-mini",
            nextModelLabel = "GPT-4o mini",
            finishFirstIfBusy = true
        )
        assertFalse(blocked.switched)
        assertNotNull(blocked.blockedReason)

        val cancelled = CloudAiHubEngine.switchCloudChatTarget(
            session = initial,
            nextProviderId = "openai",
            nextModelId = "gpt-4o-mini",
            nextModelLabel = "GPT-4o mini",
            finishFirstIfBusy = false
        )
        assertTrue(cancelled.switched)
        assertTrue(cancelled.cancelledInFlight)
        assertEquals("openai", cancelled.session.selectedProviderId)
        assertEquals("Draft waiting", cancelled.session.draftPrompt)
        assertTrue(cancelled.session.messages.any { it.text == "Hello" })
        assertTrue(cancelled.session.messages.any { it.text.contains("Hidden provider reasoning tokens are not transferred") })
    }

    @Test
    fun `goal adjustment apply and undo cleanly restores AppState`() {
        val initialState = AppState(
            connectedGoals = listOf(ConnectedGoal(id = "g1", title = "Base Goal", priority = "medium"))
        )
        val (valid, errors, preview) = CloudAiHubEngine.validateGoalAdjustmentArgs(
            targetKindRaw = "goal",
            operationRaw = "update",
            titleRaw = "Refined Goal",
            targetId = "g1",
            priorityRaw = "high",
            state = initialState
        )
        assertTrue(valid)
        assertTrue(errors.isEmpty())

        val applied = CloudAiHubEngine.applyGoalAdjustmentProposal(preview, initialState, nowMs = 1000L)
        assertTrue(applied.ok)
        val nextState = applied.nextState!!
        assertEquals("Refined Goal", nextState.connectedGoals?.firstOrNull()?.title)

        val initialProp = AgentToolProposal(
            id = "prop_1",
            toolName = "propose_goal_or_roadmap_adjustment",
            status = "approved_applied",
            undoSnapshotId = applied.undoSnapshot!!.id
        )
        val sessionWithUndo = CloudAiHubSessionState(
            undoStack = listOf(applied.undoSnapshot!!),
            proposals = listOf(initialProp)
        )
        val (restored, nextSession, revertedState) = CloudAiHubEngine.undoLastGoalRoadmapChange(sessionWithUndo, nextState)
        assertTrue(restored)
        assertEquals("Base Goal", revertedState.connectedGoals?.firstOrNull()?.title)
        assertTrue(nextSession.undoStack.isEmpty())
        assertEquals("undone", nextSession.proposals.first().status)
    }

    @Test
    fun `default context share policy excludes goals, roadmap, habits and skills by default`() {
        val policy = CloudContextSharePolicy()
        assertTrue(policy.includeTodaySummary)
        assertFalse(policy.includeGoalsAndRoadmap)
        assertFalse(policy.includeHabitsAndSkills)
        assertFalse(policy.includeTimeBlocks)
    }

    @Test
    fun `reminder validation checks date time timezone and creates MultiDayAlarm only from validated args`() {
        val (badOk, badErrors, _) = CloudAiHubEngine.validateReminderScheduleArgs(
            titleRaw = "Hydrate",
            dateYmdRaw = "2026-15-99",
            timeHmRaw = "25:99",
            timezoneRaw = "Invalid/Zone"
        )
        assertFalse(badOk)
        assertTrue(badErrors.size >= 3)

        val (goodOk, goodErrors, preview) = CloudAiHubEngine.validateReminderScheduleArgs(
            titleRaw = "Deep Work Start",
            dateYmdRaw = "2026-12-15",
            timeHmRaw = "09:30",
            timezoneRaw = "America/New_York",
            deliveryModeRaw = "hard"
        )
        assertTrue(goodOk)
        assertTrue(goodErrors.isEmpty())
        val alarm = CloudAiHubEngine.buildMultiDayAlarmFromProposal(preview, nowMs = 5000L)
        assertEquals("Deep Work Start", alarm.label)
        assertEquals("2026-12-15", alarm.startDate)
        assertEquals(listOf("09:30"), alarm.times)
        assertEquals("hard", alarm.deliveryMode)
    }

    @Test
    fun `journal selection rewrite validates range and merges only highlighted portion`() {
        val full = "Intro text. Keep this unchanged. Replace this middle part carefully. Ending text."
        val start = full.indexOf("Replace this")
        val end = full.indexOf(" Ending")

        val (ok, errs, preview) = CloudAiHubEngine.validateJournalSelectionRewrite(
            entryId = "jr_1",
            fullBody = full,
            selectionStart = start,
            selectionEnd = end,
            rewrittenSelection = "Refine only the middle thought."
        )
        assertTrue(ok)
        assertTrue(errs.isEmpty())
        assertTrue(preview.mergedFullBody.startsWith("Intro text. Keep this unchanged."))
        assertTrue(preview.mergedFullBody.endsWith(" Ending text."))
        assertTrue(preview.diffLines.any { it.kind == "removed" })
        assertTrue(preview.diffLines.any { it.kind == "added" })
    }

    @Test
    fun `declarative plugin draft generator rejects denied capabilities and validates valid blocks`() {
        val nodes = buildJsonArray {
            add(buildJsonObject {
                put("nodeId", "n1")
                put("type", "card")
                put("title", "Calm Card")
                put("body", "Pause and breathe.")
            })
        }
        val (blockedOk, blockedErrs, _) = CloudAiHubEngine.buildAndValidatePluginDraft(
            pluginIdRaw = "org.cairn.bad",
            displayNameRaw = "Unsafe Plugin",
            descriptionRaw = "Should fail",
            nodesArray = nodes,
            requestedCapabilities = listOf("shell")
        )
        assertFalse(blockedOk)
        assertTrue(blockedErrs.any { it.contains("shell") })

        val (validOk, validErrs, pair) = CloudAiHubEngine.buildAndValidatePluginDraft(
            pluginIdRaw = "org.cairn.calm.card",
            displayNameRaw = "Calm Card",
            descriptionRaw = "Gentle evening prompt",
            nodesArray = nodes
        )
        assertTrue(validErrs.joinToString("; "), validOk)
        assertNotNull(pair.second)
        assertTrue(pair.second!!.valid)

        val complexNodes = buildJsonArray {
            add(buildJsonObject {
                put("nodeId", "n_list")
                put("type", "record_list")
                put("title", "Saved Checkins")
                put("recordCollection", "checkins")
            })
            add(buildJsonObject {
                put("nodeId", "n_timer")
                put("type", "timer_countdown")
                put("title", "Focus Breath")
                put("durationMinutes", 10)
            })
        }
        val (complexOk, complexErrs, complexPair) = CloudAiHubEngine.buildAndValidatePluginDraft(
            pluginIdRaw = "org.cairn.calm.timer",
            displayNameRaw = "Calm Timer & List",
            descriptionRaw = "Timer and record list draft",
            nodesArray = complexNodes
        )
        assertTrue(complexErrs.joinToString("; "), complexOk)
        assertNotNull(complexPair.first)
        assertTrue(complexPair.first!!.requestedCapabilities.contains("plugin.storage"))
    }

    @Test
    fun `universal default catalog includes Qwen, DeepSeek, OpenRouter, xAI, Mistral, Groq, Together and Ollama`() {
        val cat = CloudAiHubEngine.defaultCatalog()
        val ids = cat.providers.map { it.id }
        listOf(
            "google_gemini",
            "qwen_dashscope",
            "deepseek",
            "openai",
            "anthropic",
            "openrouter",
            "xai_grok",
            "mistral",
            "groq",
            "together_ai",
            "ollama_local"
        ).forEach { expected ->
            assertTrue("Missing provider $expected", expected in ids)
        }
        assertEquals("2.0.0-polyglot-react", cat.harnessVersion)
        assertTrue(cat.supportsCustomPlatforms)
    }

    @Test
    fun `custom platform and model registry guards raw API keys and merges newer or legacy models safely`() {
        assertTrue(CloudAiHubEngine.isSafeEnvVarName("MY_QWEN_KEY"))
        assertTrue(CloudAiHubEngine.isSafeEnvVarName("NONE"))
        assertFalse(CloudAiHubEngine.isSafeEnvVarName("sk-proj-secret1234567890"))
        assertFalse(CloudAiHubEngine.isSafeEnvVarName("AIzaSySecret1234567890"))

        val (_, rejectedErr) = CloudAiHubEngine.buildCustomPlatformSpec(
            labelRaw = "LM Studio",
            protocolRaw = "openai_compatible",
            baseUrlRaw = "http://127.0.0.1:1234/v1",
            apiKeyEnvVarRaw = "sk-1234567890",
            defaultModelIdRaw = "qwen2.5-7b-instruct"
        )
        assertNotNull(rejectedErr)

        val (built, okErr) = CloudAiHubEngine.buildCustomPlatformSpec(
            labelRaw = "LM Studio Local",
            protocolRaw = "openai_compatible",
            baseUrlRaw = "http://127.0.0.1:1234/v1",
            apiKeyEnvVarRaw = "NONE",
            defaultModelIdRaw = "qwen3-14b",
            supportsToolCalls = false
        )
        assertEquals(null, okErr)
        assertNotNull(built)

        val merged = CloudAiHubEngine.mergeCatalogWithCustomRegistry(
            baseCatalog = CloudAiHubEngine.defaultCatalog(),
            customPlatforms = listOf(built!!),
            customModels = listOf(
                CustomCloudModelEntry(
                    providerId = "openai",
                    id = "gpt-3.5-turbo-0125",
                    label = "GPT-3.5 Legacy Snapshot",
                    supportsToolCalls = false,
                    supportsStructuredOutput = false,
                    contextWindow = 16385
                )
            )
        )
        val customProv = merged.providers.firstOrNull { it.id == built.id }
        assertNotNull(customProv)
        assertTrue(customProv!!.configured)
        assertEquals("qwen3-14b", customProv.models.first().id)

        val openaiProv = merged.providers.firstOrNull { it.id == "openai" }
        assertNotNull(openaiProv)
        assertTrue(openaiProv!!.models.any { it.id == "gpt-3.5-turbo-0125" })

        assertTrue(merged.supportsGoogleAccountIdentity)
        assertTrue(merged.supportsLocalNoKeyEndpoints)
        assertTrue(merged.supportsSelfHostedAccountBridge)
        assertTrue(merged.supportsAddApiLater)
        assertTrue(CloudAiHubEngine.getPlatformAuthGuidance(customProv).contains("No API key", ignoreCase = true))
        val geminiProv = merged.providers.first { it.id == "google_gemini" }
        assertTrue("account_oauth_ready" in geminiProv.authModes)
    }
}

