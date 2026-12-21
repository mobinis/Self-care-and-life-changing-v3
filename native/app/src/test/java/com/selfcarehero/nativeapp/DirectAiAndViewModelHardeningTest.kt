package com.selfcarehero.nativeapp

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.domain.AgentConversationTurn
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.DirectAiTransportClient
import com.selfcarehero.nativeapp.domain.GoalAdjustmentPreview
import com.selfcarehero.nativeapp.domain.LifeCadence
import com.selfcarehero.nativeapp.domain.LifeRealm
import com.selfcarehero.nativeapp.domain.LifeTrackerType
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.duplicateFieldbookGuide
import com.selfcarehero.nativeapp.ui.ensureFieldbookInitializedIfNeeded
import com.selfcarehero.nativeapp.ui.saveLifeAtlasItem
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DirectAiAndViewModelHardeningTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    @After
    fun tearDown() {
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    @Test
    fun nBug09DispatchTurnUsesProviderDefaultModelInsteadOfBlankOrWrongFallback() {
        val sampleTurns = listOf(AgentConversationTurn(role = "user", text = "Plan my morning"))

        // 1. GOOGLE_GEMINI with blank modelId must target providerKind.defaultModelId
        var geminiUrl = ""
        val geminiRes = DirectAiTransportClient.dispatchTurn(
            providerKind = DirectAiProviderKind.GOOGLE_GEMINI,
            baseUrl = "https://generativelanguage.googleapis.com",
            modelId = "   ",
            apiKey = "AIzaTestKeyForUnitCheck12345",
            systemPrompt = "Calm coach.",
            turns = sampleTurns,
            tools = emptyList(),
            httpExecutor = { url, _, _, _ ->
                geminiUrl = url
                Result.success("""{"candidates":[{"content":{"parts":[{"text":"Ready."}]}}]}""")
            }
        )
        assertTrue(geminiRes.isSuccess)
        assertEquals(DirectAiProviderKind.GOOGLE_GEMINI.defaultModelId, geminiRes.getOrThrow().modelUsed)
        assertTrue(
            "Expected Gemini URL to contain ${DirectAiProviderKind.GOOGLE_GEMINI.defaultModelId}, got $geminiUrl",
            geminiUrl.contains(DirectAiProviderKind.GOOGLE_GEMINI.defaultModelId)
        )

        // 2. LOCAL_OLLAMA with empty modelId must send llama3.2 (never hardcoded gpt-4o-mini)
        var ollamaBody = ""
        val ollamaRes = DirectAiTransportClient.dispatchTurn(
            providerKind = DirectAiProviderKind.LOCAL_OLLAMA,
            baseUrl = "http://127.0.0.1:11434",
            modelId = "",
            apiKey = "",
            systemPrompt = "Calm coach.",
            turns = sampleTurns,
            tools = emptyList(),
            httpExecutor = { _, _, body, _ ->
                ollamaBody = body
                Result.success("""{"choices":[{"message":{"content":"Ready."}}]}""")
            }
        )
        assertTrue(ollamaRes.isSuccess)
        assertEquals(DirectAiProviderKind.LOCAL_OLLAMA.defaultModelId, ollamaRes.getOrThrow().modelUsed)
        assertTrue(ollamaBody.contains(""""model":"${DirectAiProviderKind.LOCAL_OLLAMA.defaultModelId}""""))
        assertFalse(ollamaBody.contains("gpt-4o-mini"))

        // 3. OPENROUTER with empty modelId must send OpenRouter free default model
        var openRouterBody = ""
        val orRes = DirectAiTransportClient.dispatchTurn(
            providerKind = DirectAiProviderKind.OPENROUTER,
            baseUrl = "https://openrouter.ai/api",
            modelId = "  ",
            apiKey = "sk-or-test-12345",
            systemPrompt = "Calm coach.",
            turns = sampleTurns,
            tools = emptyList(),
            httpExecutor = { _, _, body, _ ->
                openRouterBody = body
                Result.success("""{"choices":[{"message":{"content":"Ready."}}]}""")
            }
        )
        assertTrue(orRes.isSuccess)
        assertEquals(DirectAiProviderKind.OPENROUTER.defaultModelId, orRes.getOrThrow().modelUsed)
        assertTrue(openRouterBody.contains(DirectAiProviderKind.OPENROUTER.defaultModelId))

        // 4. ANTHROPIC_MESSAGES with empty modelId uses claude default
        var anthropicBody = ""
        val antRes = DirectAiTransportClient.dispatchTurn(
            providerKind = DirectAiProviderKind.ANTHROPIC_MESSAGES,
            baseUrl = "https://api.anthropic.com",
            modelId = "",
            apiKey = "sk-ant-test-12345",
            systemPrompt = "Calm coach.",
            turns = sampleTurns,
            tools = emptyList(),
            httpExecutor = { _, _, body, _ ->
                anthropicBody = body
                Result.success("""{"content":[{"type":"text","text":"Ready."}]}""")
            }
        )
        assertTrue(antRes.isSuccess)
        assertEquals(DirectAiProviderKind.ANTHROPIC_MESSAGES.defaultModelId, antRes.getOrThrow().modelUsed)
        assertTrue(anthropicBody.contains(DirectAiProviderKind.ANTHROPIC_MESSAGES.defaultModelId))

        // 5. CAIRN_GATEWAY with empty modelId uses cairn_gateway default
        var gatewayBody = ""
        val gwRes = DirectAiTransportClient.dispatchTurn(
            providerKind = DirectAiProviderKind.CAIRN_GATEWAY,
            baseUrl = "https://cairn.example.com",
            modelId = "",
            apiKey = "",
            systemPrompt = "Calm coach.",
            turns = sampleTurns,
            tools = emptyList(),
            httpExecutor = { _, _, body, _ ->
                gatewayBody = body
                Result.success("""{"replyText":"Ready."}""")
            }
        )
        assertTrue(gwRes.isSuccess)
        assertEquals(DirectAiProviderKind.CAIRN_GATEWAY.defaultModelId, gwRes.getOrThrow().modelUsed)
        assertTrue(gatewayBody.contains(DirectAiProviderKind.CAIRN_GATEWAY.defaultModelId))
    }

    @Test
    fun nBug08MonotonicIdsPreventRapidSameMillisecondCollisionsAcrossViewModels() {
        val rapidIds = (1..250).map { DateTimeUtils.nextUniqueId("probe", 1_700_000_000_000L) }.toSet()
        assertEquals(250, rapidIds.size)

        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        AsyncTestAwait.awaitCondition(description = "ViewModel finishes hydration") {
            !vm.isStateLoading.value && vm.appState.value.nodes.isNotEmpty()
        }

        repeat(4) { idx ->
            vm.saveLifeAtlasItem(
                title = "Rapid Tracker $idx",
                realm = LifeRealm.MONEY_ASSETS,
                trackerType = LifeTrackerType.COUNTER,
                cadence = LifeCadence.WEEKLY
            )
        }
        vm.ensureFieldbookInitializedIfNeeded()
        val firstGuideId = vm.appState.value.fieldbookGuides.orEmpty().first().id
        val dupIds = listOfNotNull(
            vm.duplicateFieldbookGuide(firstGuideId),
            vm.duplicateFieldbookGuide(firstGuideId),
            vm.duplicateFieldbookGuide(firstGuideId)
        )

        AsyncTestAwait.awaitCondition(description = "All rapid creations commit to appState") {
            vm.appState.value.lifeAtlasItems.orEmpty().count { it.title.startsWith("Rapid Tracker") } == 4 &&
                dupIds.all { dId -> vm.appState.value.fieldbookGuides.orEmpty().any { it.id == dId } }
        }

        val atlasIds = vm.appState.value.lifeAtlasItems.orEmpty()
            .filter { it.title.startsWith("Rapid Tracker") }
            .map { it.id }
            .toSet()
        assertEquals(4, atlasIds.size)
        assertEquals(3, dupIds.toSet().size)
    }

    @Test
    fun nBug10DomainEnginesGenerateUniqueIdsAtIdenticalTimestamp() {
        val fixedNow = 1_766_290_000_000L
        val today = "2026-12-20"

        val (goalA, stepsA) = CrossHubSynergyEngine.buildRoadmapTemplate("book_mastery", fixedNow, today)
        val (goalB, stepsB) = CrossHubSynergyEngine.buildRoadmapTemplate("book_mastery", fixedNow, today)
        assertNotEquals(goalA.id, goalB.id)
        assertEquals(stepsA.size, stepsB.size)
        assertTrue(stepsA.map { it.id }.intersect(stepsB.map { it.id }.toSet()).isEmpty())

        val targetA = CrossHubSynergyEngine.buildTargetPreset("screen_ceiling", today, fixedNow)
        val targetB = CrossHubSynergyEngine.buildTargetPreset("screen_ceiling", today, fixedNow)
        assertNotEquals(targetA.id, targetB.id)

        val preview = GoalAdjustmentPreview(
            targetKind = "goal",
            operation = "add",
            afterTitle = "Daily Walk"
        )
        val resA = CloudAiHubEngine.applyGoalAdjustmentProposal(preview, AppState(), fixedNow)
        val resB = CloudAiHubEngine.applyGoalAdjustmentProposal(preview, AppState(), fixedNow)
        assertTrue(resA.ok && resB.ok)
        assertNotEquals(resA.undoSnapshot?.id, resB.undoSnapshot?.id)
        val createdIdA = resA.nextState?.connectedGoals?.firstOrNull()?.id
        val createdIdB = resB.nextState?.connectedGoals?.firstOrNull()?.id
        assertNotEquals(createdIdA, createdIdB)
    }
}

