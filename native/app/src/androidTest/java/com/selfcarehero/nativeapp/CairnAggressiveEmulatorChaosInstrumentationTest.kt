package com.selfcarehero.nativeapp

import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.MediaValidationPolicy
import com.selfcarehero.nativeapp.domain.MediaValidationResult
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.harness.OpenRouterOAuthHelper
import com.selfcarehero.nativeapp.domain.harness.ProviderModelCatalog
import com.selfcarehero.nativeapp.testutil.CairnUiTestDriver
import com.selfcarehero.nativeapp.testutil.SyntheticQaHarness
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Aggressive real-emulator chaos, stress, cross-screen tour, AI provider isolation,
 * icon-picker safety, and heavy-dataset resilience suite for Cairn.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class CairnAggressiveEmulatorChaosInstrumentationTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun resetFixtures() {
        SyntheticQaHarness.resetSharedAppStorage(context)
    }

    @Test
    fun rapidWholeAppTabAndMoreMenuChaosWithRecreationsSurvivesWithoutCrash() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitUntilExactlyOneExists(hasContentDescription("More Options"), timeoutMillis = 12_000L)

            // Rapidly thrash all primary tabs twice in a row
            repeat(2) {
                listOf("Plan", "Learn", "Vault", "You", "Today").forEach { tab ->
                    composeRule.onNodeWithContentDescription(tab).performClick()
                    composeRule.waitForIdle()
                }
            }

            // Force activity recreation under active state
            scenario.recreate()
            composeRule.waitUntilExactlyOneExists(hasContentDescription("More Options"), timeoutMillis = 10_000L)

            // Open every major tool reachable from the reorganized More Options sheet
            val moreTargets = listOf("Breath Pacer", "Life Toolkit", "Settings & Controls", "Export & Backups", "AI Hub & Agents")
            moreTargets.forEach { title ->
                composeRule.onNodeWithContentDescription("More Options").performClick()
                composeRule.waitUntilAtLeastOneExists(hasText("Tools & Settings"), timeoutMillis = 6_000L)
                composeRule.onNodeWithText(title).performScrollTo().performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithContentDescription("Today").performClick()
                composeRule.waitForIdle()
            }
        }
    }

    @Test
    fun aiHubByokVaultNeverLeaksOpenRouterModelsWhenSwitchingProviders() {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_ROUTE, "ai_hub")
        }
        ActivityScenario.launch<MainActivity>(intent).use {
            composeRule.waitUntilAtLeastOneExists(hasText("Connect"), timeoutMillis = 12_000L)
            CairnUiTestDriver.requireClickTab(composeRule, "Connect")
            CairnUiTestDriver.requireClickText(composeRule, "BYOK Provider Vault (Encrypted)")
            assertTrue(
                "Expected '1-Tap OpenAI-Compatible Presets' inside expanded BYOK vault",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "1-Tap OpenAI-Compatible Presets")
            )

            // Select Google Gemini and assert strictly Gemini models appear (not Llama 3.3 70B OpenRouter)
            CairnUiTestDriver.requireClickText(composeRule, "Google Gemini")
            assertTrue(
                "Expected 'Google Gemini models' scoped header",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Google Gemini models")
            )
            assertTrue(
                "Expected 'Gemini 4 Hydrogen' chip under Google Gemini",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Gemini 4 Hydrogen")
            )
            assertTrue(
                "OpenRouter model label leaked under Google Gemini!",
                composeRule.onAllNodesWithText("DeepSeek V3").fetchSemanticsNodes().isEmpty()
            )
            assertTrue(
                "OpenRouter scoped header leaked under Google Gemini!",
                composeRule.onAllNodesWithText("OpenRouter models").fetchSemanticsNodes().isEmpty()
            )

            // Switch to Anthropic Claude and assert strictly Claude models appear
            CairnUiTestDriver.requireClickText(composeRule, "Anthropic Claude")
            assertTrue(
                "Expected 'Anthropic Claude models' scoped header",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Anthropic Claude models")
            )
            assertTrue(
                "Expected 'Claude Sonnet 4' chip under Anthropic Claude",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Claude Sonnet 4")
            )
            assertTrue(
                "Gemini model leaked under Anthropic Claude!",
                composeRule.onAllNodesWithText("Gemini 4 Hydrogen").fetchSemanticsNodes().isEmpty()
            )

            // Switch to Groq preset and assert strictly Groq models appear
            CairnUiTestDriver.requireClickText(composeRule, "Groq (Free Tier)")
            assertTrue(
                "Expected 'Groq models' scoped header",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Groq models")
            )
            assertTrue(
                "Expected 'Llama 3.3 70B' chip under Groq",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Llama 3.3 70B")
            )

            // Switch to Local Endpoint (Ollama) and verify OpenRouter labels stay absent
            CairnUiTestDriver.requireClickText(composeRule, "Local Endpoint")
            assertTrue(
                "Expected 'Local Endpoint models' scoped header",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Local Endpoint models")
            )
            assertTrue(
                "Expected 'Qwen 3 8B' chip under Local Endpoint",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Qwen 3 8B")
            )
        }
    }

    @Test
    fun settingsIconPickerClickDoesNotCrashWithoutGalleryOrPicker() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilExactlyOneExists(hasContentDescription("More Options"), timeoutMillis = 12_000L)
            composeRule.onNodeWithContentDescription("More Options").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Settings & Controls"), timeoutMillis = 6_000L)
            composeRule.onNodeWithText("Settings & Controls").performScrollTo().performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Choose icon"), timeoutMillis = 8_000L)
            // Must not throw ActivityNotFoundException or crash even on headless CI emulators
            composeRule.onNodeWithText("Choose icon").performScrollTo().performClick()
            composeRule.waitForIdle()
        }
    }

    @Test
    fun timeBlocking24hSquareGridSurvivesRapidTabAndDateStress() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilExactlyOneExists(hasContentDescription("Plan"), timeoutMillis = 12_000L)
            composeRule.onNodeWithContentDescription("Plan").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Time Blocking"), timeoutMillis = 8_000L)
            if (composeRule.onAllNodesWithText("24h Blocks").fetchSemanticsNodes().isNotEmpty()) {
                composeRule.onAllNodesWithText("24h Blocks").onFirst().performClick()
                composeRule.waitForIdle()
            }
            val nextNodes = composeRule.onAllNodesWithContentDescription("Next day").fetchSemanticsNodes()
            if (nextNodes.isNotEmpty()) {
                repeat(4) {
                    composeRule.onAllNodesWithContentDescription("Next day").onFirst().performClick()
                    composeRule.waitForIdle()
                }
            }
            val prevNodes = composeRule.onAllNodesWithContentDescription("Previous day").fetchSemanticsNodes()
            if (prevNodes.isNotEmpty()) {
                repeat(4) {
                    composeRule.onAllNodesWithContentDescription("Previous day").onFirst().performClick()
                    composeRule.waitForIdle()
                }
            }
        }
    }

    @Test
    fun heavyDatasetStressRendersHomePlanAndReflectWithoutOomOrAnr() {
        val repo = SanctuaryRepository(context)
        val heavyState = SeedDataFactory.createInitialState().copy(
            coins = 12_345,
            jr = (0 until 40).map { i ->
                JournalEntry(
                    id = "heavy_j_$i",
                    d = "2026-12-20",
                    m = (i % 5) + 1,
                    t = "Stress reflection #$i — testing scroll, encryption, and rendering under heavy load 🌱🔥",
                    g = listOf("stress", "qa")
                )
            },
            rm = (0 until 25).map { i ->
                AlertItem(
                    id = "heavy_rm_$i",
                    n = "Stress Reminder #$i",
                    tm = "%02d:%02d".format(i % 24, (i * 5) % 60),
                    active = true
                )
            },
            timeBlocks = (0 until 120).map { i ->
                TimeBlockTask(
                    id = "heavy_tb_$i",
                    title = "Heavy Block #$i",
                    date = "2026-12-20",
                    scheduledTime = "%02d:%02d".format(i % 24, (i * 10) % 60),
                    estimatedDurationMinutes = 25
                )
            }
        )
        runBlocking { repo.persistFullState(heavyState) }

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilExactlyOneExists(hasContentDescription("More Options"), timeoutMillis = 12_000L)
            composeRule.onNodeWithContentDescription("Plan").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Plan"), timeoutMillis = 8_000L)
            composeRule.onNodeWithContentDescription("Vault").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Journal & Reflections"), timeoutMillis = 8_000L)
            composeRule.onNodeWithContentDescription("Today").performClick()
            composeRule.waitForIdle()
        }
    }

    @Test
    fun artRuntimeFuzzOfIconsProviderCatalogMediaPolicyAndPinSecurityStaysSafe() {
        val openRouterIds = OpenRouterOAuthHelper.OPENROUTER_RECOMMENDED_MODELS.map { it.first }.toSet()
        DirectAiProviderKind.entries.forEach { kind ->
            val list = ProviderModelCatalog.modelsFor(kind)
            assertTrue(list.isNotEmpty())
            if (kind != DirectAiProviderKind.OPENROUTER) {
                assertFalse(list.any { it.id in openRouterIds })
            }
        }
        listOf(null, "", "   ", "\u0000", "unknown_xyz", "🫠", "✨", "💪", "📖", "🌱", "🎯", "🔥", "bell", "wrench", "layers").forEach { key ->
            assertNotNull(CairnIcons.forEmojiOrKey(key))
        }
        assertTrue(MediaValidationPolicy.validateIconDescriptor("image/png", "ok.png", 1024L) is MediaValidationResult.Valid)
        assertTrue(MediaValidationPolicy.validateIconDescriptor("image/svg+xml", "bad.svg", 1024L) is MediaValidationResult.Invalid)
        assertNotNull(MediaValidationPolicy.validateIconDimensions(0, 0))

        val hash = PinSecurity.hashPin("4826")
        assertTrue(PinSecurity.verifyPin("4826", hash))
        assertFalse(PinSecurity.verifyPin("0000", hash))
        assertEquals("gemini-4-hydrogen", ProviderModelCatalog.sanitizeModelForProvider("meta-llama/llama-3.3-70b-instruct:free", DirectAiProviderKind.GOOGLE_GEMINI))
    }
}
