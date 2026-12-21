package com.selfcarehero.nativeapp

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.domain.SeedDataFactory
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
 * Relentless whole-app screen, sub-tab, hub, sheet, Square 24h Grid, and modal traversal suite.
 * Uses strict Role.Tab and required click assertions so broken tabs or missing views fail immediately.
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
                CairnUiTestDriver.requireClickTab(composeRule, "Agenda", substring = true)
                CairnUiTestDriver.requireClickTab(composeRule, "Pulse")
                CairnUiTestDriver.requireClickTab(composeRule, "Hubs")
                CairnUiTestDriver.requireClickTab(composeRule, "Now")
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
            listOf("Today", "Week", "Month", "Review").forEach { tabLabel ->
                CairnUiTestDriver.requireClickTab(composeRule, tabLabel)
            }
            CairnUiTestDriver.requireClickTab(composeRule, "Inbox", substring = true)

            // Toggle Month grid / Year heatmap inside Month tab
            CairnUiTestDriver.requireClickTab(composeRule, "Month")
            CairnUiTestDriver.requireClickText(composeRule, "Year heatmap")
            CairnUiTestDriver.requireClickText(composeRule, "Month grid")

            // Return to Today & exercise date navigation forward/back
            CairnUiTestDriver.requireClickTab(composeRule, "Today")
            repeat(2) { CairnUiTestDriver.requireClickContentDesc(composeRule, "Next date") }
            repeat(2) { CairnUiTestDriver.requireClickContentDesc(composeRule, "Previous date") }

            scenario.recreate()
            composeRule.waitForIdle()
            assertTrue(composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun square24HourDayGridOccupiedAndOpenHourInteractionOpensSheetsSafely() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.TIME_BLOCK.route)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            CairnUiTestDriver.requireClickTab(composeRule, "Today")
            CairnUiTestDriver.requireClickTab(composeRule, "24h Grid")
            assertTrue(
                "Square24HourDayGrid summary bar ('planned') must render",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "planned", substring = true)
            )
            // Tap an open hour slot to open block creator modal, verify & close it cleanly
            assertTrue(
                "Expected at least one open hour tile inside Square24HourDayGrid",
                CairnUiTestDriver.clickContentDescOrScroll(composeRule, "open hour", substring = true)
            )
            composeRule.waitForIdle()
            CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)

            // If seed data includes occupied hour blocks, open HourDetailBottomSheet and verify Close button
            if (CairnUiTestDriver.clickContentDescOrScroll(composeRule, "minutes", substring = true)) {
                composeRule.waitForIdle()
                CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
            }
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
                CairnUiTestDriver.requireClickTab(composeRule, pillar)
            }
            CairnUiTestDriver.requireClickTab(composeRule, "Atlas & Systems")
            listOf("Life Atlas", "Life Systems", "Domains", "Mind Map", "Compounding").forEach { hubLabel ->
                CairnUiTestDriver.requireClickTab(composeRule, hubLabel, substring = true)
            }
        }
    }

    @Test
    fun growthLibraryAllSixSubTabsAndBodyAllSixSubTabsCycleCleanly() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.GROWTH.route, GrowthHub.LIBRARY.id)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            listOf("All", "Courses", "Books", "Videos", "Queue", "Notes").forEach { tab ->
                CairnUiTestDriver.requireClickTab(composeRule, tab, substring = true)
            }
        }

        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.GROWTH.route, GrowthHub.BODY.id)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            listOf("Muscle Map", "Fuel & Nutrition", "Weekly Split", "Routines", "Exercises", "History").forEach { tab ->
                CairnUiTestDriver.requireClickTab(composeRule, tab, substring = true)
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
                CairnUiTestDriver.requireClickTab(composeRule, tab, substring = true)
            }
            CairnUiTestDriver.requireClickTab(composeRule, "Journal", substring = true)
            CairnUiTestDriver.requireClickTab(composeRule, "Entries", substring = true)
            CairnUiTestDriver.requireClickTab(composeRule, "Write", substring = true)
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
                CairnUiTestDriver.requireClickTab(composeRule, tab)
            }

            // Deep Analytics horizon chips and focus sub-tabs
            CairnUiTestDriver.requireClickTab(composeRule, "Deep Analytics")
            listOf("7D", "14D", "30D", "90D").forEach { horizon ->
                CairnUiTestDriver.requireClickText(composeRule, horizon)
            }
            listOf("All Insights", "Wellness & Fuel", "Habits & Mood", "Targets & Growth").forEach { sub ->
                CairnUiTestDriver.requireClickTab(composeRule, sub)
            }
        }
    }

    @Test
    fun urgeSurfingAllThreeTabsAndChipInteractionsCycleCleanly() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.URGE.route)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            listOf("Wave & Breathe", "Mindful Log", "Anti-Goals & Stats").forEach { tab ->
                CairnUiTestDriver.requireClickTab(composeRule, tab, substring = true)
            }
            CairnUiTestDriver.requireClickTab(composeRule, "Mindful Log", substring = true)
            listOf("Clenched Jaw", "Racing Thoughts", "Work Stress", "Screen Trigger").forEach { chip ->
                CairnUiTestDriver.requireClickText(composeRule, chip)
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
                CairnUiTestDriver.requireClickTab(composeRule, tab, substring = true)
            }
            CairnUiTestDriver.requireClickTab(composeRule, "Alarms", substring = true)
            listOf("All", "Recurring", "Quick Alerts").forEach { filter ->
                CairnUiTestDriver.requireClickTab(composeRule, filter, substring = true)
            }
            CairnUiTestDriver.requireClickTab(composeRule, "Health Check", substring = true)
            CairnUiTestDriver.requireClickText(composeRule, "Default: Hard Lockscreen")
            CairnUiTestDriver.requireClickText(composeRule, "Default: Normal Alert")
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
                CairnUiTestDriver.requireClickTab(composeRule, tab)
            }
            CairnUiTestDriver.requireClickTab(composeRule, "Resilience")
            CairnUiTestDriver.requireClickTab(composeRule, "Friction Patterns", substring = true)
            CairnUiTestDriver.requireClickTab(composeRule, "MVD Essentials", substring = true)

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
            CairnUiTestDriver.requireClickTab(composeRule, "Appearance")
            listOf("Theme & Colors", "Fonts & Feel", "Screens & Tags").forEach { sub ->
                CairnUiTestDriver.requireClickTab(composeRule, sub, substring = true)
            }
            CairnUiTestDriver.requireClickTab(composeRule, "Data & Privacy")
            listOf("Backup & Export", "Safe Restore", "Encrypted Vault", "PIN & Biometrics", "Data Hygiene").forEach { sub ->
                CairnUiTestDriver.requireClickTab(composeRule, sub)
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
                if (target == "Low-Energy Mode") {
                    val clicked = CairnUiTestDriver.clickTextIfPresent(composeRule, "Low-Energy Mode") ||
                        CairnUiTestDriver.clickTextIfPresent(composeRule, "Low-Energy On")
                    assertTrue("Low-Energy toggle must exist inside Tools & Settings", clicked)
                } else {
                    CairnUiTestDriver.requireClickText(composeRule, target)
                }
                composeRule.waitForIdle()
                CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
                CairnUiTestDriver.requireClickContentDesc(composeRule, "Home")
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
        val repo = SanctuaryRepository(context)
        val hash = PinSecurity.hashPin("2468")
        runBlocking {
            repo.persistFullState(
                SeedDataFactory.createInitialState().copy(
                    pinLockEnabled = true,
                    pinHash = hash,
                    lockAppLaunch = true
                )
            )
        }

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitUntilAtLeastOneExists(hasContentDescription("Locked"), timeoutMillis = 12_000L)
            composeRule.waitUntilAtLeastOneExists(hasText("Enter your 4-digit PIN to unlock"), timeoutMillis = 6_000L)
            composeRule.waitUntilAtLeastOneExists(hasText("2"), timeoutMillis = 6_000L)
            assertTrue(
                "Protected Home chrome must be inaccessible while locked at launch",
                composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isEmpty()
            )

            // Wrong PIN must remain locked without exposing Home
            repeat(4) { composeRule.onNodeWithText("0").performClick() }
            composeRule.waitUntilAtLeastOneExists(hasText("Incorrect PIN. Try again."), timeoutMillis = 5_000L)
            assertTrue(
                "Protected Home chrome must remain inaccessible after wrong PIN",
                composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isEmpty()
            )
            composeRule.waitUntilAtLeastOneExists(hasText("Enter your 4-digit PIN to unlock"), timeoutMillis = 4_000L)

            // Correct PIN unlocks Home
            listOf("2", "4", "6", "8").forEach { d ->
                composeRule.onNodeWithText(d).performClick()
            }
            CairnUiTestDriver.waitForHomeChrome(composeRule)

            // Explicit Lock App Now re-locks Home immediately
            composeRule.onNodeWithContentDescription("More Options").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Lock App Now"), timeoutMillis = 6_000L)
            CairnUiTestDriver.requireClickText(composeRule, "Lock App Now")
            composeRule.waitUntilAtLeastOneExists(hasContentDescription("Locked"), timeoutMillis = 8_000L)
            composeRule.waitUntilAtLeastOneExists(hasText("Enter your 4-digit PIN to unlock"), timeoutMillis = 6_000L)
            composeRule.waitUntilAtLeastOneExists(hasText("2"), timeoutMillis = 6_000L)
            assertTrue(
                "Protected Home chrome must be inaccessible after tapping Lock App Now",
                composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isEmpty()
            )

            // Activity recreation while locked must preserve locked state
            scenario.recreate()
            composeRule.waitUntilAtLeastOneExists(hasContentDescription("Locked"), timeoutMillis = 10_000L)
            composeRule.waitUntilAtLeastOneExists(hasText("Enter your 4-digit PIN to unlock"), timeoutMillis = 6_000L)
            assertTrue(
                "Protected Home chrome must remain inaccessible after recreation while locked",
                composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isEmpty()
            )

            // Unlock again cleanly
            listOf("2", "4", "6", "8").forEach { d ->
                composeRule.onNodeWithText(d).performClick()
            }
            CairnUiTestDriver.waitForHomeChrome(composeRule)
        }

        // Fresh Activity launch with app-launch lock enabled must require authentication again
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilAtLeastOneExists(hasContentDescription("Locked"), timeoutMillis = 12_000L)
            composeRule.waitUntilAtLeastOneExists(hasText("Enter your 4-digit PIN to unlock"), timeoutMillis = 6_000L)
            assertTrue(
                "Protected Home chrome must be inaccessible on fresh launch with app-launch lock enabled",
                composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isEmpty()
            )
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
                CairnUiTestDriver.requireClickText(composeRule, label)
                composeRule.waitForIdle()
                CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
                CairnUiTestDriver.requireClickContentDesc(composeRule, "Home")
            }
        }
    }

    @Test
    fun universalQuickAddSheetOpensAndClosesCleanly() {
        ActivityScenario.launch(MainActivity::class.java).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            composeRule.onAllNodesWithContentDescription("Quick Add").onFirst().performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Universal Quick Add"), timeoutMillis = 6_000L)
            CairnUiTestDriver.requireClickText(composeRule, "Universal Quick Add")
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
                CairnUiTestDriver.requireClickTab(composeRule, tab, substring = true)
            }
            listOf("/help", "/status", "/tools").forEach { cmd ->
                CairnUiTestDriver.requireClickText(composeRule, cmd)
            }
        }
    }

    @Test
    fun pluginHubAllFourTabsAndStudioCanvasV3ControlsRender() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.PLUGINS.route)
        ).use {
            composeRule.waitUntilAtLeastOneExists(hasText("Plugins & Extensions"), timeoutMillis = 12_000L)
            listOf("Discover", "Permissions", "MCP Bridges", "Installed").forEach { tab ->
                CairnUiTestDriver.requireClickTab(composeRule, tab, substring = true)
            }
        }

        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.PLUGIN_EDITOR.route)
        ).use {
            composeRule.waitUntil(timeoutMillis = 12_000L) {
                composeRule.onAllNodes(hasText("Studio", substring = true)).fetchSemanticsNodes().isNotEmpty()
            }
            listOf("Palette", "Inspect", "Preview", "Code", "Canvas").forEach { pane ->
                CairnUiTestDriver.requireClickTab(composeRule, pane)
            }
            CairnUiTestDriver.requireClickText(composeRule, "Templates")
            CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
            CairnUiTestDriver.requireClickText(composeRule, "Plugins Hub")
        }
    }
}
