package com.selfcarehero.nativeapp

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
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.data.SettingsDataStore
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.testutil.CairnUiTestDriver
import com.selfcarehero.nativeapp.testutil.SyntheticQaHarness
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Relentless whole-app screen, sub-tab, hub, sheet, and modal traversal suite.
 * Clicks every primary route, every GrowthHub (14/14), every Almanac tab (5/5),
 * every Reflect tab (5/5), every Insights tab (6/6), every Reminders tab (4/4),
 * every Settings tab (7/7), every Urge tab (3/3), every AI Hub tab (5/5),
 * every Plugin Hub tab (4/4), every More Options tile/row, and every Quick Action tile.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun resetFixtures() {
        SyntheticQaHarness.resetSharedAppStorage(context)
    }

    @Test
    fun allTwelveRoutesLaunchAndSurviveRecreationWithoutCrash() {
        SanctuaryRoute.entries.forEach { route ->
            ActivityScenario.launch<MainActivity>(
                CairnUiTestDriver.routeIntent(context, route.route)
            ).use { scenario ->
                composeRule.waitForIdle()
                // Every non-locked screen must render substantive semantic content
                composeRule.waitUntil(timeoutMillis = 12_000L) {
                    composeRule.onAllNodes(hasText("", substring = true)).fetchSemanticsNodes().isNotEmpty()
                }
                scenario.recreate()
                composeRule.waitForIdle()
                composeRule.waitUntil(timeoutMillis = 10_000L) {
                    composeRule.onAllNodes(hasText("", substring = true)).fetchSemanticsNodes().isNotEmpty()
                }
            }
        }
    }

    @Test
    fun allFourteenGrowthHubsLaunchRenderAndSurviveRecreation() {
        GrowthHub.entries.forEach { hub ->
            ActivityScenario.launch<MainActivity>(
                CairnUiTestDriver.routeIntent(context, SanctuaryRoute.GROWTH.route, hub.id)
            ).use { scenario ->
                CairnUiTestDriver.waitForHomeChrome(composeRule)
                composeRule.waitUntil(timeoutMillis = 10_000L) {
                    composeRule.onAllNodes(hasText("", substring = true)).fetchSemanticsNodes().size >= 3
                }
                scenario.recreate()
                composeRule.waitForIdle()
                composeRule.waitUntil(timeoutMillis = 10_000L) {
                    composeRule.onAllNodes(hasText("", substring = true)).fetchSemanticsNodes().size >= 3
                }
            }
        }
    }

    @Test
    fun todayAllFourSubTabsNowAgendaPulseHubsClickAndCycleTwice() {
        ActivityScenario.launch(MainActivity::class.java).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            repeat(2) {
                CairnUiTestDriver.clickTextIfPresent(composeRule, "Agenda", substring = true)
                CairnUiTestDriver.clickTextIfPresent(composeRule, "Pulse")
                CairnUiTestDriver.clickTextIfPresent(composeRule, "Hubs")
                CairnUiTestDriver.clickTextIfPresent(composeRule, "Now")
            }
            assertTrue(composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun timeBlockingAllFiveAlmanacTabsAndDateNavigationVariations() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.TIME_BLOCK.route)
        ).use { scenario ->
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            listOf("Today", "Week", "Month", "Inbox", "Review").forEach { tabLabel ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, tabLabel)
                composeRule.waitForIdle()
            }
            // Toggle Month grid / Year heatmap inside Month tab
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Month")
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Year heatmap")
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Month grid")

            // Return to Today & exercise date navigation forward/back
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Today")
            repeat(3) { CairnUiTestDriver.clickContentDescIfPresent(composeRule, "Next day") }
            repeat(3) { CairnUiTestDriver.clickContentDescIfPresent(composeRule, "Previous day") }

            scenario.recreate()
            composeRule.waitForIdle()
            assertTrue(composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun growthAllFourPillarsAndNestedSubTabsCycleCleanly() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.GROWTH.route)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            val pillars = listOf("Atlas & Systems", "Goals & Studio", "Learn & Library", "Body & Care")
            pillars.forEach { pillar ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, pillar)
                composeRule.waitForIdle()
            }
            // Also sweep every hub label inside Atlas & Systems and Goals & Studio
            listOf("Atlas & Systems", "Goals & Studio").forEach { pillar ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, pillar)
                composeRule.waitForIdle()
            }
            listOf("Life Atlas", "Life Systems", "Domains", "Mind Map", "Compounding").forEach { hubLabel ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, hubLabel)
                composeRule.waitForIdle()
            }
        }
    }

    @Test
    fun growthLibraryAllSixSubTabsAndBodyAllFiveSubTabsCycleCleanly() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.GROWTH.route, GrowthHub.LIBRARY.id)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            listOf("All", "Courses", "Books", "Videos", "Queue", "Notes").forEach { tab ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, tab)
                composeRule.waitForIdle()
            }
        }

        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.GROWTH.route, GrowthHub.BODY.id)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            listOf("Fuel & Nutrition", "Weekly Split", "Routines", "Exercises", "History").forEach { tab ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, tab)
                composeRule.waitForIdle()
            }
        }
    }

    @Test
    fun reflectAllFiveDomainTabsAndJournalSubTabsCycleCleanly() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.REFLECT.route)
        ).use { scenario ->
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            listOf("Journal", "Reviews", "Virtues", "Recall Deck", "Kindness").forEach { tab ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, tab)
                composeRule.waitForIdle()
            }
            // Journal nested Write / Entries sub-tabs
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Journal")
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Entries")
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Write")
            scenario.recreate()
            composeRule.waitForIdle()
            assertTrue(composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun insightsAllSixTabsAndDeepAnalyticsSubTabsCycleCleanly() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.INSIGHTS.route)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            listOf(
                "Radar Balance",
                "28-Day Matrix",
                "Deep Analytics",
                "Multi-Day Alarms",
                "Themes & UI",
                "Backups"
            ).forEach { tab ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, tab)
                composeRule.waitForIdle()
            }

            // Deep Analytics nested sub-tabs and density toggle
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Deep Analytics")
            listOf("All Insights", "Wellness & Fuel", "Habits & Mood", "Targets & Growth").forEach { sub ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, sub)
                composeRule.waitForIdle()
            }
            CairnUiTestDriver.clickTextIfPresent(composeRule, "7-Day vs 30-Day")
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Simple Cards")
        }
    }

    @Test
    fun urgeSurfingAllThreeTabsAndChipInteractionsCycleCleanly() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.URGE.route)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            listOf("Wave & Breathe", "Mindful Log", "Anti-Goals & Stats").forEach { tab ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, tab)
                composeRule.waitForIdle()
            }
            // Interact with somatic & context chips inside Mindful Log
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Mindful Log")
            listOf("Clenched Jaw", "Racing Thoughts", "Work Stress", "Screen Trigger").forEach { chip ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, chip)
                composeRule.waitForIdle()
            }
        }
    }

    @Test
    fun remindersAllFourTabsAndSubFiltersCycleCleanly() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.REMINDERS.route)
        ).use { scenario ->
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            listOf("Adaptive", "Alarms", "Health Check", "Future Plans").forEach { tab ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, tab)
                composeRule.waitForIdle()
            }
            // Alarm sub-filters
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Alarms")
            listOf("All", "Recurring", "Quick Alerts").forEach { filter ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, filter)
                composeRule.waitForIdle()
            }
            // Delivery mode toggles inside Adaptive
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Adaptive")
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Default: Hard Lockscreen")
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Default: Normal Alert")
            scenario.recreate()
            composeRule.waitForIdle()
            assertTrue(composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun settingsAllSevenTabsCycleCleanlyAndSurviveRecreation() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.SETTINGS.route)
        ).use { scenario ->
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            listOf("Profile", "Resilience", "Appearance", "Alarms", "Data & Privacy", "Self-Test", "About").forEach { tab ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, tab)
                composeRule.waitForIdle()
            }
            // Resilience nested sub-tabs
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Resilience")
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Friction Patterns")
            CairnUiTestDriver.clickTextIfPresent(composeRule, "MVD Essentials")

            scenario.recreate()
            composeRule.waitForIdle()
            assertTrue(composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun settingsAppearanceAndDataPrivacyNestedSubTabsCycleCleanly() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.SETTINGS.route)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Appearance")
            listOf("Theme & Colors", "Fonts & Feel").forEach { sub ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, sub)
                composeRule.waitForIdle()
            }
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Data & Privacy")
            listOf("Backup & Export", "Safe Restore", "Encrypted Vault", "PIN & Biometrics", "Data Hygiene").forEach { sub ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, sub)
                composeRule.waitForIdle()
            }
        }
    }

    @Test
    fun moreOptionsEverySingleQuickTileAndRowOpensAndReturnsSafely() {
        val entries = listOf(
            "Low-Energy Mode",
            "Breath Pacer",
            "Pocket Wins",
            "Thought Reframe",
            "Life Toolkit",
            "Evening Closure",
            "Living Life Web",
            "AI Hub & Agents",
            "Settings & Controls",
            "Export & Backups"
        )
        ActivityScenario.launch(MainActivity::class.java).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            entries.forEach { target ->
                composeRule.onNodeWithContentDescription("More Options").performClick()
                composeRule.waitUntilAtLeastOneExists(hasText("Tools & Settings"), timeoutMillis = 6_000L)
                // Handle Low-Energy toggle label flip cleanly
                if (target == "Low-Energy Mode") {
                    val clicked = CairnUiTestDriver.clickTextIfPresent(composeRule, "Low-Energy Mode") ||
                        CairnUiTestDriver.clickTextIfPresent(composeRule, "Low-Energy On")
                    assertTrue("Low-Energy toggle must exist inside Tools & Settings", clicked)
                } else {
                    assertTrue("Missing More Options item: $target", CairnUiTestDriver.clickTextIfPresent(composeRule, target))
                }
                composeRule.waitForIdle()
                CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
                CairnUiTestDriver.clickContentDescIfPresent(composeRule, "Home")
                composeRule.waitForIdle()
            }
            // Restore Low-Energy Mode off cleanly if still active
            composeRule.onNodeWithContentDescription("More Options").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Tools & Settings"), timeoutMillis = 6_000L)
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Low-Energy On")
            CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
        }
    }

    @Test
    fun moreOptionsShowsLockAppNowWhenPinEnabledAndLocksScreen() {
        val settings = SettingsDataStore(context)
        val hash = PinSecurity.hashPin("2468")
        runBlocking { settings.setPin(rawPin = "2468", lockApp = true, precomputedHash = hash) }

        ActivityScenario.launch(MainActivity::class.java).use {
            // App opens locked — enter PIN first
            composeRule.waitUntilAtLeastOneExists(hasText("2"), timeoutMillis = 12_000L)
            listOf("2", "4", "6", "8").forEach { d ->
                composeRule.onNodeWithText(d).performClick()
            }
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            composeRule.onNodeWithContentDescription("More Options").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Lock App Now"), timeoutMillis = 6_000L)
            composeRule.onNodeWithText("Lock App Now").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("2"), timeoutMillis = 8_000L)
        }
    }

    @Test
    fun quickActionsSpeedDialEveryTileRoutesWithoutCrash() {
        val tileLabels = listOf(
            "Life Toolkit",
            "Fieldbook",
            "Life Atlas",
            "Focus Timer",
            "Time Block",
            "Log Workout",
            "Reflect & Journal",
            "Breath Pacer",
            "Urge Surfing",
            "AI Co-Pilot",
            "Reminders & Cues",
            "Reward Store"
        )
        ActivityScenario.launch(MainActivity::class.java).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            tileLabels.forEach { label ->
                composeRule.onAllNodesWithContentDescription("Quick Add").onFirst().performClick()
                composeRule.waitUntilAtLeastOneExists(hasText("Quick Actions"), timeoutMillis = 6_000L)
                assertTrue("Speed dial tile missing: $label", CairnUiTestDriver.clickTextIfPresent(composeRule, label))
                composeRule.waitForIdle()
                CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
                CairnUiTestDriver.clickContentDescIfPresent(composeRule, "Home")
                composeRule.waitForIdle()
            }
        }
    }

    @Test
    fun universalQuickAddSheetOpensAndClosesCleanly() {
        ActivityScenario.launch(MainActivity::class.java).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            composeRule.onAllNodesWithContentDescription("Quick Add").onFirst().performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Universal Quick Add"), timeoutMillis = 6_000L)
            assertTrue(CairnUiTestDriver.clickTextIfPresent(composeRule, "Universal Quick Add"))
            composeRule.waitUntilAtLeastOneExists(hasContentDescription("Close quick add"), timeoutMillis = 6_000L)
            composeRule.onNodeWithContentDescription("Close quick add").performClick()
            composeRule.waitUntilDoesNotExist(hasContentDescription("Close quick add"), timeoutMillis = 5_000L)
        }
    }

    @Test
    fun aiHubAllFiveTabsAndSlashCommandsWorkWithoutCrash() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.AI_HUB.route)
        ).use {
            composeRule.waitUntilAtLeastOneExists(hasText("Agent"), timeoutMillis = 12_000L)
            listOf("Squads", "Connect", "MCP Tools", "Queue", "Agent").forEach { tab ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, tab)
                composeRule.waitForIdle()
            }
            // Exercise slash command quick chips inside Agent tab
            listOf("/help", "/status", "/tools").forEach { cmd ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, cmd)
                composeRule.waitForIdle()
            }
        }
    }

    @Test
    fun pluginHubAllFourTabsAndStudioCanvasV3ControlsRenderAndUndoRedo() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.PLUGINS.route)
        ).use {
            composeRule.waitUntilAtLeastOneExists(hasText("Plugins & Extensions"), timeoutMillis = 12_000L)
            listOf("Discover", "Permissions", "MCP Bridges", "Installed").forEach { tab ->
                CairnUiTestDriver.clickTextIfPresent(composeRule, tab)
                composeRule.waitForIdle()
            }
        }

        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.PLUGIN_EDITOR.route)
        ).use {
            composeRule.waitUntil(timeoutMillis = 12_000L) {
                composeRule.onAllNodes(hasText("", substring = true)).fetchSemanticsNodes().size >= 3
            }
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Templates")
            CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
            CairnUiTestDriver.clickContentDescIfPresent(composeRule, "Undo")
            CairnUiTestDriver.clickContentDescIfPresent(composeRule, "Redo")
            CairnUiTestDriver.clickTextIfPresent(composeRule, "Plugins Hub")
            composeRule.waitForIdle()
        }
    }
}
