package com.selfcarehero.nativeapp

import android.appwidget.AppWidgetManager
import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.alarms.AlarmReceiver
import com.selfcarehero.nativeapp.alarms.BootReceiver
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.MediaValidationPolicy
import com.selfcarehero.nativeapp.domain.MediaValidationResult
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.testutil.CairnUiTestDriver
import com.selfcarehero.nativeapp.testutil.SyntheticQaHarness
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.widget.SelfCareHeroWidgetProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Relentless chaos, receiver hardening, intent fuzzing, rapid double-tap stress,
 * dark/light switching across routes, heavy dataset stress, and media/icon fuzzing suite.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class CairnWholeAppChaosReceiversAndAccessibilityInstrumentationTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun resetFixtures() {
        SyntheticQaHarness.resetSharedAppStorage(context)
    }

    @Test
    fun allTwelveRoutesSurviveDoubleTapAndBackNavigationStress() {
        ActivityScenario.launch(MainActivity::class.java).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            // Double-tap primary tabs rapidly to expose race/IndexOutOfBounds bugs
            repeat(3) {
                listOf("Plan", "Learn", "Vault", "You", "Today").forEach { tab ->
                    composeRule.onAllNodesWithContentDescription(tab).onFirst().performClick()
                    composeRule.onAllNodesWithContentDescription(tab).onFirst().performClick()
                }
                composeRule.waitForIdle()
            }
            // Rapidly open & close More Options and Quick Actions back to back
            repeat(3) {
                composeRule.onNodeWithContentDescription("More Options").performClick()
                composeRule.waitForIdle()
                CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)

                composeRule.onAllNodesWithContentDescription("Quick Add").onFirst().performClick()
                composeRule.waitForIdle()
                CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
            }
            assertTrue(composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun intentExtrasFuzzMatrixOnMainActivityNeverCrashes() {
        val hostileRoutes = listOf(
            "",
            "   ",
            "nonexistent_route_xyz",
            "../../etc/passwd",
            "javascript:alert(1)",
            "<script>alert(1)</script>",
            "\u0000nullbyte",
            "A".repeat(2_048)
        )
        hostileRoutes.forEach { badRoute ->
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, badRoute)
                putExtra(MainActivity.EXTRA_OPEN_HUB, badRoute)
            }
            ActivityScenario.launch<MainActivity>(intent).use {
                CairnUiTestDriver.waitForHomeChrome(composeRule, timeoutMs = 10_000L)
                composeRule.waitUntilAtLeastOneExists(hasText("Cairn"), timeoutMillis = 6_000L)
                assertTrue(
                    "Invalid/hostile route '$badRoute' must not trigger vault error overlay",
                    composeRule.onAllNodes(hasText("Encrypted Vault Attention Needed")).fetchSemanticsNodes().isEmpty()
                )
            }
        }
    }

    @Test
    fun alarmReceiverIgnoresSpoofedActionsAndMissingExtrasSafely() {
        val receiver = AlarmReceiver()
        val badIntents = listOf(
            Intent(),
            Intent("com.evil.SPOOFED_ALARM"),
            Intent(AlarmReceiver.ACTION_MARK_DONE),
            Intent(AlarmReceiver.ACTION_SNOOZE),
            Intent(AlarmReceiver.ACTION_DISMISS)
        )
        val failures = mutableListOf<String>()
        badIntents.forEach { badIntent ->
            try {
                receiver.onReceive(context, badIntent)
            } catch (t: Throwable) {
                failures += "${badIntent.action ?: "<null>"} -> ${t::class.java.simpleName}: ${t.message}"
            }
        }
        assertTrue(
            "AlarmReceiver threw on malformed/spoofed broadcasts: ${failures.joinToString("; ")}",
            failures.isEmpty()
        )
    }

    @Test
    fun bootReceiverIgnoresSpoofedActionsAndMissingExtrasSafely() {
        val receiver = BootReceiver()
        val badIntents = listOf(
            Intent(),
            Intent("com.evil.SPOOFED_BOOT"),
            Intent(Intent.ACTION_VIEW)
        )
        val failures = mutableListOf<String>()
        badIntents.forEach { badIntent ->
            try {
                receiver.onReceive(context, badIntent)
            } catch (t: Throwable) {
                failures += "${badIntent.action ?: "<null>"} -> ${t::class.java.simpleName}: ${t.message}"
            }
        }
        assertTrue(
            "BootReceiver threw on malformed/spoofed broadcasts: ${failures.joinToString("; ")}",
            failures.isEmpty()
        )
    }

    @Test
    fun widgetProviderIgnoresSpoofedActionsAndHandlesUpdateSafely() {
        val provider = SelfCareHeroWidgetProvider()
        val badIntents = listOf(
            Intent(),
            Intent("com.evil.SPOOFED_WIDGET"),
            Intent(AppWidgetManager.ACTION_APPWIDGET_ENABLED),
            Intent(SelfCareHeroWidgetProvider.ACTION_WIDGET_UPDATE)
        )
        val failures = mutableListOf<String>()
        badIntents.forEach { badIntent ->
            try {
                provider.onReceive(context, badIntent)
            } catch (t: Throwable) {
                failures += "${badIntent.action ?: "<null>"} -> ${t::class.java.simpleName}: ${t.message}"
            }
        }
        assertTrue(
            "SelfCareHeroWidgetProvider threw on malformed/spoofed broadcasts: ${failures.joinToString("; ")}",
            failures.isEmpty()
        )
    }

    @Test
    fun darkModeAndLightModeToggleStressAcrossMultipleRoutes() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            // Switch to dark mode
            if (composeRule.onAllNodesWithContentDescription("Switch to Dark Mode").fetchSemanticsNodes().isNotEmpty()) {
                composeRule.onNodeWithContentDescription("Switch to Dark Mode").performClick()
                composeRule.waitForIdle()
            }
            listOf("Plan", "Learn", "Vault", "You", "Today").forEach { tab ->
                composeRule.onNodeWithContentDescription(tab).performClick()
                composeRule.waitForIdle()
            }
            scenario.recreate()
            composeRule.waitForIdle()
            // Switch back to light mode
            if (composeRule.onAllNodesWithContentDescription("Switch to Light Mode").fetchSemanticsNodes().isNotEmpty()) {
                composeRule.onNodeWithContentDescription("Switch to Light Mode").performClick()
                composeRule.waitForIdle()
            }
            assertTrue(composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun heavyMultiDomainDatasetRendersEveryPrimaryRouteWithoutCrash() {
        val repo = SanctuaryRepository(context)
        val heavy = SeedDataFactory.createInitialState().copy(
            coins = 50_000,
            jr = (0 until 80).map { i ->
                JournalEntry(
                    id = "hd_j_$i",
                    d = "2026-12-20",
                    m = (i % 5) + 1,
                    t = "Heavy stress journal #$i — unicode 日本語 🌱🔥 and multi-line\ncontent",
                    g = listOf("stress", "heavy")
                )
            },
            rm = (0 until 40).map { i ->
                AlertItem(
                    id = "hd_rm_$i",
                    n = "Heavy Reminder #$i",
                    tm = "%02d:%02d".format(i % 24, (i * 3) % 60),
                    active = true,
                    deliveryMode = if (i % 3 == 0) "hard" else "normal"
                )
            },
            timeBlocks = (0 until 150).map { i ->
                TimeBlockTask(
                    id = "hd_tb_$i",
                    title = "Heavy Block #$i",
                    date = "2026-12-20",
                    scheduledTime = "%02d:%02d".format(i % 24, (i * 7) % 60),
                    estimatedDurationMinutes = 15 + (i % 45),
                    completed = i % 2 == 0
                )
            }
        )
        runBlocking { repo.persistFullState(heavy) }

        listOf(
            SanctuaryRoute.TODAY.route,
            SanctuaryRoute.TIME_BLOCK.route,
            SanctuaryRoute.GROWTH.route,
            SanctuaryRoute.INSIGHTS.route,
            SanctuaryRoute.REFLECT.route,
            SanctuaryRoute.REMINDERS.route,
            SanctuaryRoute.SETTINGS.route
        ).forEach { route ->
            ActivityScenario.launch<MainActivity>(
                CairnUiTestDriver.routeIntent(context, route)
            ).use {
                CairnUiTestDriver.waitForHomeChrome(composeRule)
            }
        }
    }

    @Test
    fun iconCatalogFuzzCoversEveryEmojiNullBlankControlAndLongKey() {
        val keys = listOf(
            null, "", "   ", "\u0000", "\n\t", "A".repeat(512), "unknown_xyz",
            "🫠", "✨", "💪", "📖", "🌱", "🎯", "🔥", "⚖️", "🧠", "💎", "🧭", "🗂️",
            "bell", "wrench", "layers", "home", "clock", "heart", "shield", "bot"
        )
        keys.forEach { k ->
            assertNotNull("CairnIcons.forEmojiOrKey must never return null for '$k'", CairnIcons.forEmojiOrKey(k))
        }
    }

    @Test
    fun mediaValidationPolicyFuzzCoversAudioIconsAndExtremeDimensions() {
        assertTrue(MediaValidationPolicy.validateIconDescriptor("image/png", "icon.png", 1024L) is MediaValidationResult.Valid)
        assertTrue(MediaValidationPolicy.validateIconDescriptor("image/jpeg", "icon.jpg", 2048L) is MediaValidationResult.Valid)
        assertTrue(MediaValidationPolicy.validateIconDescriptor("image/webp", "icon.webp", 2048L) is MediaValidationResult.Valid)
        assertTrue(MediaValidationPolicy.validateIconDescriptor("image/svg+xml", "xss.svg", 1024L) is MediaValidationResult.Invalid)
        assertTrue(MediaValidationPolicy.validateIconDescriptor("text/html", "evil.html", 1024L) is MediaValidationResult.Invalid)
        assertTrue(MediaValidationPolicy.validateIconDescriptor("image/png", "empty.png", 0L) is MediaValidationResult.Invalid)
        assertTrue(MediaValidationPolicy.validateIconDescriptor("image/png", "huge.png", 500L * 1024L * 1024L) is MediaValidationResult.Invalid)

        assertNotNull(MediaValidationPolicy.validateIconDimensions(0, 0))
        assertNotNull(MediaValidationPolicy.validateIconDimensions(-10, 100))
        assertNotNull(MediaValidationPolicy.validateIconDimensions(50_000, 50_000))
        assertTrue(MediaValidationPolicy.validateIconDimensions(256, 256) == null)

        assertTrue(MediaValidationPolicy.validateAudioDescriptor("audio/mpeg", "bell.mp3", 4096L) is MediaValidationResult.Valid)
        assertTrue(MediaValidationPolicy.validateAudioDescriptor("application/x-sh", "bad.sh", 1024L) is MediaValidationResult.Invalid)
        assertNotNull(MediaValidationPolicy.validateAudioDurationMs(-1L))
        assertNotNull(MediaValidationPolicy.validateAudioDurationMs(99_999_999L))
    }

    @Test
    fun aiHubRapidProviderSwitchingLoopNeverLeaksOpenRouterOrCrashes() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.AI_HUB.route)
        ).use {
            composeRule.waitUntilAtLeastOneExists(hasText("Connect"), timeoutMillis = 12_000L)
            CairnUiTestDriver.requireClickTab(composeRule, "Connect")
            CairnUiTestDriver.requireClickText(composeRule, "BYOK Provider Vault (Encrypted)")

            repeat(2) {
                CairnUiTestDriver.requireClickText(composeRule, "Google Gemini")
                assertTrue(
                    "Expected 'Google Gemini models' scoped header",
                    CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Google Gemini models")
                )
                assertTrue(
                    "Expected Gemini 4 Hydrogen chip under Google Gemini",
                    CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Gemini 4 Hydrogen")
                )
                assertTrue(
                    "Scoped header must not display OpenRouter models under Google Gemini",
                    composeRule.onAllNodes(hasText("OpenRouter models")).fetchSemanticsNodes().isEmpty()
                )

                CairnUiTestDriver.requireClickText(composeRule, "Anthropic Claude")
                assertTrue(
                    "Expected 'Anthropic Claude models' scoped header",
                    CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Anthropic Claude models")
                )

                CairnUiTestDriver.requireClickText(composeRule, "Groq (Free Tier)")
                assertTrue(
                    "Expected 'Groq models' scoped header",
                    CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "Groq models")
                )
            }
            assertTrue(DirectAiProviderKind.entries.isNotEmpty())
        }
    }

    @Test
    fun pluginDeepLinkRouteFuzzOnMainActivityNeverCrashes() {
        listOf(
            "plugin://nonexistent",
            "plugin://nonexistent/screen",
            "plugin://",
            "plugin://../escape",
            "plugin://valid_id/sub/extra"
        ).forEach { uri ->
            ActivityScenario.launch<MainActivity>(
                CairnUiTestDriver.routeIntent(context, uri)
            ).use {
                CairnUiTestDriver.waitForHomeChrome(composeRule, timeoutMs = 10_000L)
                composeRule.waitUntilAtLeastOneExists(hasText("Cairn"), timeoutMillis = 6_000L)
                assertTrue(
                    "Unknown/malformed plugin deep link '$uri' must fall back safely without vault error overlay",
                    composeRule.onAllNodes(hasText("Encrypted Vault Attention Needed")).fetchSemanticsNodes().isEmpty()
                )
            }
        }
    }
}
