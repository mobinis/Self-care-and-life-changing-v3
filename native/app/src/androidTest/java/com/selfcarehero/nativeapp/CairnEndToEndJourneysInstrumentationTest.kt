package com.selfcarehero.nativeapp

import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.data.SettingsDataStore
import com.selfcarehero.nativeapp.testutil.CairnUiTestDriver
import com.selfcarehero.nativeapp.testutil.SyntheticQaHarness
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class CairnEndToEndJourneysInstrumentationTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun resetSyntheticFixtureState() {
        SyntheticQaHarness.resetSharedAppStorage(context)
    }

    @Test
    fun coldLaunchHomeNavigatesAcrossAllPrimaryTabsWithoutError() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilExactlyOneExists(hasContentDescription("More Options"), timeoutMillis = 12_000L)
            composeRule.onNodeWithContentDescription("Today").assertExists()
            composeRule.onNodeWithContentDescription("Plan").assertExists()
            composeRule.onNodeWithContentDescription("Learn").assertExists()
            composeRule.onNodeWithContentDescription("Vault").assertExists()
            composeRule.onNodeWithContentDescription("You").assertExists()

            composeRule.onNodeWithContentDescription("Plan").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Plan"), timeoutMillis = 8_000L)

            composeRule.onNodeWithContentDescription("Learn").performClick()
            CairnUiTestDriver.requireTextVisible(composeRule, "Personal Development & Psychology", timeoutMs = 8_000L)

            composeRule.onNodeWithContentDescription("Vault").performClick()
            CairnUiTestDriver.requireTextVisible(composeRule, "Notes, records & resources", timeoutMs = 8_000L)

            composeRule.onNodeWithContentDescription("You").performClick()
            CairnUiTestDriver.requireTextVisible(composeRule, "Money & Venture Pillar", timeoutMs = 8_000L)
            CairnUiTestDriver.requireTextVisible(composeRule, "Reflect & Journal", timeoutMs = 8_000L)

            composeRule.onNodeWithContentDescription("Today").performClick()
            CairnUiTestDriver.assertOnHomeToday(composeRule, "Primary tab cycle return to Today")
            composeRule.waitForIdle()
        }
    }

    @Test
    fun quickAddSpeedDialAndMoreOptionsSheetRouteToSettings() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilExactlyOneExists(hasContentDescription("More Options"), timeoutMillis = 12_000L)

            // Quick Add opens via floating FAB; click first Quick Add control safely.
            composeRule.onAllNodesWithContentDescription("Quick Add").onFirst().performClick()
            composeRule.waitUntilAtLeastOneExists(hasContentDescription("Close action sheet"), timeoutMillis = 6_000L)
            composeRule.onNodeWithContentDescription("Close action sheet").performClick()
            composeRule.waitUntilDoesNotExist(hasContentDescription("Close action sheet"), timeoutMillis = 5_000L)

            composeRule.onNodeWithContentDescription("More Options").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Tools & Settings"), timeoutMillis = 6_000L)
            composeRule.onNodeWithText("Breath Pacer").assertExists()
            composeRule.onNodeWithText("Settings & Controls").performScrollTo().performClick()

            composeRule.waitUntilAtLeastOneExists(hasText("Settings"), timeoutMillis = 8_000L)
            composeRule.waitForIdle()
        }
    }

    @Test
    fun themeTogglePersistsAcrossRecreationAndDeepLinkOpensAiHub() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitUntilExactlyOneExists(hasContentDescription("Switch to Dark Mode"), timeoutMillis = 12_000L)
            composeRule.onNodeWithContentDescription("Switch to Dark Mode").performClick()
            composeRule.waitUntilExactlyOneExists(hasContentDescription("Switch to Light Mode"), timeoutMillis = 6_000L)

            scenario.recreate()
            composeRule.waitUntilExactlyOneExists(hasContentDescription("Switch to Light Mode"), timeoutMillis = 10_000L)
            composeRule.waitForIdle()
        }

        val persistedPrefs = runBlocking { SettingsDataStore(context).getSnapshot() }
        assertTrue("Dark mode preference must persist across recreation", persistedPrefs.isDarkMode == true)

        val deepLinkIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_ROUTE, "plugins")
        }
        ActivityScenario.launch<MainActivity>(deepLinkIntent).use {
            composeRule.waitUntilAtLeastOneExists(hasText("Plugins & Builder"), timeoutMillis = 10_000L)
            composeRule.waitForIdle()
        }
    }

    @Test
    fun primaryRoutesSatisfyCanonicalContractsAndAdversarialDeepLinksFallBackSafely() {
        val primaryIds = listOf("today", "plan", "learn", "vault", "you")
        primaryIds.forEach { routeId ->
            val contract = com.selfcarehero.nativeapp.domain.QaContractRegistry.contractForRoute(routeId)
                ?: throw AssertionError("Missing QaScreenContract for route '$routeId'")
            ActivityScenario.launch<MainActivity>(
                com.selfcarehero.nativeapp.testutil.CairnUiTestDriver.routeIntent(context, routeId)
            ).use {
                com.selfcarehero.nativeapp.testutil.CairnUiTestDriver.waitForHomeChrome(composeRule)
                com.selfcarehero.nativeapp.testutil.CairnUiTestDriver.requireVerifyContract(composeRule, contract)
                composeRule.waitForIdle()
            }
        }

        val adversarialPayloads = listOf(
            "",
            "nonexistent_route_xyz",
            "../../etc/passwd",
            "javascript:alert(1)",
            "<script>alert(1)</script>",
            "plugin://nonexistent/screen"
        )
        adversarialPayloads.forEach { payload ->
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, payload)
            }
            ActivityScenario.launch<MainActivity>(intent).use {
                CairnUiTestDriver.waitForHomeChrome(composeRule)
                CairnUiTestDriver.assertOnHomeToday(composeRule, "Adversarial payload '$payload'")
                composeRule.waitForIdle()
            }
        }
    }

    @Test
    fun uiPersistedFixtureTagAndThemeSurviveColdRelaunchWithExactValues() {
        val repo = com.selfcarehero.nativeapp.data.SanctuaryRepository(context)
        val fixtureTagId = "e2e_qa_fixture_tag_10"
        val fixtureTagName = "QaPersistCheck"
        kotlinx.coroutines.runBlocking {
            val base = repo.ensureInitialized()
            repo.withStateLock {
                repo.persistFullState(
                    base.copy(
                        sharedTags = base.sharedTags + com.selfcarehero.nativeapp.domain.SharedTag(
                            id = fixtureTagId,
                            name = fixtureTagName,
                            color = "#5F8D4E",
                            scope = "universal",
                            createdAt = 1_797_600_000_000L
                        )
                    )
                )
            }
        }

        // Toggle theme via real UI and verify persisted exact state survives a fresh Activity launch
        // (Note: external `am kill` process death is verified by run-aggressive-emulator-chaos.sh so the
        // in-process instrumentation runner itself is not terminated.)
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilExactlyOneExists(hasContentDescription("Switch to Dark Mode"), timeoutMillis = 12_000L)
            composeRule.onNodeWithContentDescription("Switch to Dark Mode").performClick()
            composeRule.waitUntilExactlyOneExists(hasContentDescription("Switch to Light Mode"), timeoutMillis = 6_000L)
            composeRule.waitForIdle()
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilExactlyOneExists(hasContentDescription("Switch to Light Mode"), timeoutMillis = 12_000L)
            composeRule.waitForIdle()
        }

        val reloadedState = kotlinx.coroutines.runBlocking { repo.getCurrentAppStateSync() }
        val reloadedPrefs = kotlinx.coroutines.runBlocking { SettingsDataStore(context).getSnapshot() }
        assertTrue("Dark mode must remain persisted after cold relaunch", reloadedPrefs.isDarkMode == true)
        assertTrue(
            "Fixture tag '$fixtureTagId' with exact name '$fixtureTagName' must survive cold relaunch",
            reloadedState.sharedTags.any { it.id == fixtureTagId && it.name == fixtureTagName }
        )
    }
}
