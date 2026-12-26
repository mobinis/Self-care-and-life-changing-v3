package com.selfcarehero.nativeapp

import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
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
import com.selfcarehero.nativeapp.domain.DateTimeUtils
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
            val moreTargets = listOf("Breath Pacer", "Life Toolkit", "Settings & Controls", "Export & Backups")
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
    fun pluginsAndBuilderStayOfflineWithoutLegacyAiOrMcpPanels() {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_ROUTE, "plugins")
        }
        ActivityScenario.launch<MainActivity>(intent).use {
            composeRule.waitUntilAtLeastOneExists(hasText("Plugins & Builder"), timeoutMillis = 12_000L)
            assertTrue(
                "MCP Bridges tab must remain removed from unified offline Plugin Hub",
                composeRule.onAllNodesWithText("MCP Bridges").fetchSemanticsNodes().isEmpty()
            )
            assertTrue(
                "Legacy V1 toggle must remain removed from unified offline Plugin Hub",
                composeRule.onAllNodesWithText("Legacy V1 Plugin View").fetchSemanticsNodes().isEmpty()
            )
            listOf("Templates", "Triggers", "Permissions", "Installed").forEach { tab ->
                CairnUiTestDriver.requireClickTab(composeRule, tab, substring = true)
            }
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
            composeRule.waitUntilAtLeastOneExists(hasText("Choose icon"), timeoutMillis = 5_000L)
            assertTrue(
                "Encrypted Vault error dialog must not appear after icon picker click",
                composeRule.onAllNodesWithText("Encrypted Vault Attention Needed").fetchSemanticsNodes().isEmpty()
            )
            assertTrue(composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun timeBlocking24hSquareGridSurvivesRapidTabAndDateStress() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, "timeblocking")
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            CairnUiTestDriver.requireTextVisible(composeRule, "Time Blocking", timeoutMs = 8_000L)
            composeRule.waitUntilAtLeastOneExists(hasTestTag("almanac_tab_today"), timeoutMillis = 6_000L)
            composeRule.onNode(hasTestTag("almanac_tab_today")).performClick()
            composeRule.waitForIdle()
            CairnUiTestDriver.requireClickTab(composeRule, "24h Grid")
            CairnUiTestDriver.requireTextVisible(composeRule, "planned", substring = true, timeoutMs = 6_000L)
            repeat(4) {
                CairnUiTestDriver.requireClickContentDesc(composeRule, "Next date")
            }
            repeat(4) {
                CairnUiTestDriver.requireClickContentDesc(composeRule, "Previous date")
            }
        }
    }

    @Test
    fun heavyDatasetStressRendersHomePlanAndReflectWithoutOomOrAnr() {
        val repo = SanctuaryRepository(context)
        val today = DateTimeUtils.todayStr()
        val heavyState = SeedDataFactory.createInitialState().copy(
            coins = 12_345,
            jr = (0 until 40).map { i ->
                JournalEntry(
                    id = "heavy_j_$i",
                    d = today,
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
                    date = today,
                    scheduledTime = "%02d:%02d".format(i % 24, (i * 10) % 60),
                    estimatedDurationMinutes = 25
                )
            }
        )
        runBlocking { repo.persistFullState(heavyState) }

        ActivityScenario.launch(MainActivity::class.java).use {
            CairnUiTestDriver.assertOnHomeToday(composeRule, "Heavy dataset launch")

            // Verify heavy time blocks render & scroll inside Plan -> Calendar and Time Blocking
            composeRule.onNodeWithContentDescription("Plan").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Goals, tasks & reviews"), timeoutMillis = 8_000L)
            CairnUiTestDriver.requireClickText(composeRule, "Calendar")
            assertTrue(
                "Plan Calendar must render seeded 'Heavy Block #' items",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Heavy Block #", substring = true)
            )
            CairnUiTestDriver.requireClickText(composeRule, "Open Time Blocking")
            composeRule.waitUntilAtLeastOneExists(hasText("Time Blocking"), timeoutMillis = 8_000L)
            assertTrue(
                "Time Blocking timeline must render seeded 'Heavy Block #' items",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Heavy Block #", substring = true)
            )

            // Quick Add FAB is intentionally hidden on Time Blocking; return Home Today first.
            composeRule.onNodeWithContentDescription("Today").performClick()
            CairnUiTestDriver.assertOnHomeToday(composeRule, "Heavy dataset return before Quick Add")

            // Verify heavy reminders render & scroll inside Reminders -> Alarms -> Quick Alerts
            composeRule.onAllNodesWithContentDescription("Quick Add").onFirst().performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Quick Actions"), timeoutMillis = 6_000L)
            CairnUiTestDriver.requireClickText(composeRule, "Reminders & Cues")
            composeRule.waitUntilAtLeastOneExists(hasText("Alarms & Reminders"), timeoutMillis = 8_000L)
            CairnUiTestDriver.requireClickTab(composeRule, "Alarms", substring = true)
            CairnUiTestDriver.requireClickTab(composeRule, "Quick Alerts", substring = true)
            assertTrue(
                "Reminders Quick Alerts must render seeded 'Stress Reminder #' items",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Stress Reminder #", substring = true)
            )

            // Verify heavy journal entries render & scroll inside You -> Reflect & Journal -> Entries
            composeRule.onNodeWithContentDescription("You").performClick()
            CairnUiTestDriver.requireTextVisible(composeRule, "Reflect & Journal", timeoutMs = 8_000L)
            CairnUiTestDriver.requireClickText(composeRule, "Open Reflect & Journal")
            composeRule.waitUntilAtLeastOneExists(hasText("Reflect & Journal"), timeoutMillis = 8_000L)
            CairnUiTestDriver.requireClickTab(composeRule, "Entries", substring = true)
            assertTrue(
                "Reflect Entries must render seeded 'Stress reflection #' items",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Stress reflection #", substring = true)
            )

            // Verify UI stays responsive on return to Home Today
            composeRule.onNodeWithContentDescription("Today").performClick()
            CairnUiTestDriver.assertOnHomeToday(composeRule, "Heavy dataset return to Today")
            composeRule.onNodeWithContentDescription("More Options").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Tools & Settings"), timeoutMillis = 6_000L)
            CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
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
