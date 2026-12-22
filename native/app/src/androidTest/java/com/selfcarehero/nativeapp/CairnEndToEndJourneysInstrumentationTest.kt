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
            composeRule.waitUntilAtLeastOneExists(hasText("Personal Development & Psychology"), timeoutMillis = 8_000L)

            composeRule.onNodeWithContentDescription("Vault").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Journal & Reflections"), timeoutMillis = 8_000L)

            composeRule.onNodeWithContentDescription("You").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Money & Venture Pillar"), timeoutMillis = 8_000L)

            composeRule.onNodeWithContentDescription("Today").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Cairn"), timeoutMillis = 8_000L)
        }
    }

    @Test
    fun quickAddSpeedDialAndMoreOptionsSheetRouteToAiCopilot() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilExactlyOneExists(hasContentDescription("More Options"), timeoutMillis = 12_000L)

            // Today screen has its own Quick Add card plus center BottomNav FAB; click first Quick Add control safely.
            composeRule.onAllNodesWithContentDescription("Quick Add").onFirst().performClick()
            composeRule.waitUntilAtLeastOneExists(hasContentDescription("Close action sheet"), timeoutMillis = 6_000L)
            composeRule.onNodeWithContentDescription("Close action sheet").performClick()
            composeRule.waitUntilDoesNotExist(hasContentDescription("Close action sheet"), timeoutMillis = 5_000L)

            composeRule.onNodeWithContentDescription("More Options").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Tools & Settings"), timeoutMillis = 6_000L)
            composeRule.onNodeWithText("Breath Pacer").assertExists()
            composeRule.onNodeWithText("AI Hub & Agents").performScrollTo().performClick()

            composeRule.waitUntilAtLeastOneExists(hasText("AI Co-Pilot"), timeoutMillis = 8_000L)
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
        }

        val persistedPrefs = runBlocking { SettingsDataStore(context).getSnapshot() }
        assertTrue("Dark mode preference must persist across recreation", persistedPrefs.isDarkMode == true)

        val deepLinkIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_ROUTE, "ai_hub")
        }
        ActivityScenario.launch<MainActivity>(deepLinkIntent).use {
            composeRule.waitUntilAtLeastOneExists(hasText("AI Co-Pilot"), timeoutMillis = 10_000L)
        }
    }
}
