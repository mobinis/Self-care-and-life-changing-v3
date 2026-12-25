package com.selfcarehero.nativeapp

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.PinAttemptLimiter
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.testutil.CairnUiTestDriver
import com.selfcarehero.nativeapp.testutil.SyntheticQaHarness
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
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
            val expectedMeta = TodayNavigationEngine.resolveRouteMeta(
                routeId = route.route,
                growthHubId = if (route == SanctuaryRoute.GROWTH) GrowthHub.DOMAINS.id else null
            )
            ActivityScenario.launch<MainActivity>(
                CairnUiTestDriver.routeIntent(context, route.route)
            ).use { scenario ->
                CairnUiTestDriver.waitForHomeChrome(composeRule)
                composeRule.waitUntilAtLeastOneExists(hasText(expectedMeta.title), timeoutMillis = 12_000L)
                if (route != SanctuaryRoute.TODAY) {
                    composeRule.waitUntilAtLeastOneExists(
                        hasContentDescription("Back to ", substring = true),
                        timeoutMillis = 6_000L
                    )
                }
                scenario.recreate()
                composeRule.waitForIdle()
                CairnUiTestDriver.waitForHomeChrome(composeRule, timeoutMs = 10_000L)
                composeRule.waitUntilAtLeastOneExists(hasText(expectedMeta.title), timeoutMillis = 10_000L)
                composeRule.waitForIdle()
            }
        }
    }

    @Test
    fun allFourteenGrowthHubsLaunchRenderAndSurviveRecreation() {
        GrowthHub.entries.forEach { hub ->
            val expectedMeta = TodayNavigationEngine.resolveRouteMeta(SanctuaryRoute.GROWTH.route, hub.id)
            ActivityScenario.launch<MainActivity>(
                CairnUiTestDriver.routeIntent(context, SanctuaryRoute.GROWTH.route, hub.id)
            ).use { scenario ->
                CairnUiTestDriver.waitForHomeChrome(composeRule)
                composeRule.waitUntilAtLeastOneExists(hasText(expectedMeta.title), timeoutMillis = 10_000L)
                composeRule.waitUntilAtLeastOneExists(
                    hasContentDescription("Back to ", substring = true),
                    timeoutMillis = 6_000L
                )
                scenario.recreate()
                composeRule.waitForIdle()
                CairnUiTestDriver.waitForHomeChrome(composeRule, timeoutMs = 10_000L)
                composeRule.waitUntilAtLeastOneExists(hasText(expectedMeta.title), timeoutMillis = 10_000L)
                composeRule.waitForIdle()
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
            composeRule.waitForIdle()
        }
    }

    @Test
    fun timeBlockingAllFiveAlmanacTabsAndDateNavigationVariations() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.TIME_BLOCK.route)
        ).use { scenario ->
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            val almanacTabExpectations = listOf(
                Triple("today", "Today", "24h Grid"),
                Triple("week", "Week", "Week schedule"),
                Triple("month", "Month", "Month grid"),
                Triple("review", "Review", "Day Summary"),
                Triple("inbox", "Inbox", "Task capture")
            )
            almanacTabExpectations.forEach { (tabId, _, expectedHeading) ->
                val tabTag = "almanac_tab_$tabId"
                composeRule.waitUntilAtLeastOneExists(hasTestTag(tabTag), timeoutMillis = 6_000L)
                composeRule.onNode(hasTestTag(tabTag)).performClick()
                composeRule.waitForIdle()
                CairnUiTestDriver.requireTextVisible(composeRule, expectedHeading, timeoutMs = 6_000L)
                composeRule.waitUntil(timeoutMillis = 5_000L) {
                    composeRule.onAllNodes(hasTestTag(tabTag) and isSelected())
                        .fetchSemanticsNodes().isNotEmpty()
                }
            }

            // Toggle Month grid / Year heatmap inside Month tab
            composeRule.onNode(hasTestTag("almanac_tab_month")).performClick()
            composeRule.waitForIdle()
            CairnUiTestDriver.requireClickText(composeRule, "Year heatmap")
            CairnUiTestDriver.requireClickText(composeRule, "Month grid")

            // Return to Today & exercise date navigation forward/back
            composeRule.onNode(hasTestTag("almanac_tab_today")).performClick()
            composeRule.waitForIdle()
            CairnUiTestDriver.requireTextVisible(composeRule, "24h Grid", timeoutMs = 6_000L)
            repeat(2) { CairnUiTestDriver.requireClickContentDesc(composeRule, "Next date") }
            repeat(2) { CairnUiTestDriver.requireClickContentDesc(composeRule, "Previous date") }

            scenario.recreate()
            composeRule.waitForIdle()
            assertTrue(composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isNotEmpty())
            composeRule.waitForIdle()
        }
    }

    @Test
    fun square24HourDayGridOccupiedAndOpenHourInteractionOpensSheetsSafely() {
        val repo = SanctuaryRepository(context)
        val today = DateTimeUtils.todayStr()
        val base = SeedDataFactory.createInitialState()
        val seededState = base.copy(
            timeBlocks = base.timeBlocks.orEmpty().filterNot { it.date == today && it.scheduledTime?.startsWith("10:") == true } +
                TimeBlockTask(
                    id = "grid_probe_10",
                    title = "Grid Probe Block",
                    date = today,
                    scheduledTime = "10:00",
                    estimatedDurationMinutes = 45
                )
        )
        runBlocking { repo.persistFullState(seededState) }

        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.TIME_BLOCK.route)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            composeRule.waitUntilAtLeastOneExists(hasTestTag("almanac_tab_today"), timeoutMillis = 6_000L)
            composeRule.onNode(hasTestTag("almanac_tab_today")).performClick()
            composeRule.waitForIdle()
            CairnUiTestDriver.requireClickTab(composeRule, "24h Grid")
            assertTrue(
                "Square24HourDayGrid summary bar ('planned') must render",
                CairnUiTestDriver.assertTextVisibleOrScroll(composeRule, "planned", substring = true)
            )
            // Tap an open hour slot to open inline scratchpad, verify it opened, then close it cleanly
            assertTrue(
                "Expected at least one open hour tile inside Square24HourDayGrid",
                CairnUiTestDriver.clickContentDescOrScroll(composeRule, "open hour", substring = true)
            )
            composeRule.waitUntilAtLeastOneExists(hasText("Add block at ", substring = true), timeoutMillis = 5_000L)
            CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
            composeRule.waitUntilDoesNotExist(hasText("Add block at ", substring = true), timeoutMillis = 5_000L)

            // Tap seeded occupied hour block and verify HourDetailBottomSheet opens & closes cleanly
            assertTrue(
                "Expected seeded occupied tile 'Grid Probe Block' in Square24HourDayGrid",
                CairnUiTestDriver.clickContentDescOrScroll(composeRule, "Grid Probe Block", substring = true)
            )
            composeRule.waitUntilAtLeastOneExists(hasContentDescription("Close hour details"), timeoutMillis = 5_000L)
            CairnUiTestDriver.requireClickContentDesc(composeRule, "Close hour details")
            composeRule.waitUntilDoesNotExist(hasContentDescription("Close hour details"), timeoutMillis = 5_000L)
            assertTrue(composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isNotEmpty())
            composeRule.waitForIdle()
        }
    }

    @Test
    fun growthAllFourPillarsAndNestedSubTabsCycleCleanly() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.GROWTH.route)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            CairnUiTestDriver.requireClickText(composeRule, "All 14 areas")
            listOf("Owned by Plan", "Owned by Learn", "Owned by You").forEach { ownerHeading ->
                CairnUiTestDriver.requireTextVisible(composeRule, ownerHeading, timeoutMs = 6_000L)
            }
            listOf("Life Atlas", "Life Systems", "Domains", "Mind Map", "Compounding").forEach { hubLabel ->
                CairnUiTestDriver.requireClickText(composeRule, hubLabel, substring = false)
                composeRule.waitForIdle()
                if (hubLabel != "Compounding") {
                    CairnUiTestDriver.requireClickText(composeRule, "All 14 areas")
                }
            }
            composeRule.waitForIdle()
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
            composeRule.waitForIdle()
        }

        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.GROWTH.route, GrowthHub.BODY.id)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            listOf("Muscle Map", "Fuel & Nutrition", "Weekly Split", "Routines", "Exercises", "History").forEach { tab ->
                CairnUiTestDriver.requireClickTab(composeRule, tab, substring = true)
            }
            composeRule.waitForIdle()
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
            composeRule.waitForIdle()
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
                CairnUiTestDriver.requireClickTab(composeRule, horizon)
            }
            listOf("All Insights", "Wellness & Fuel", "Habits & Mood", "Targets & Growth").forEach { sub ->
                CairnUiTestDriver.requireClickTab(composeRule, sub)
            }
            composeRule.waitForIdle()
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
            composeRule.waitForIdle()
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
            composeRule.waitForIdle()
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
            composeRule.waitForIdle()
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
            composeRule.waitForIdle()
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
            "Insights & Analytics",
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
                    composeRule.waitUntilAtLeastOneExists(
                        hasContentDescription("Minimum Viable Day active", substring = true),
                        timeoutMillis = 6_000L
                    )
                } else {
                    CairnUiTestDriver.requireClickText(composeRule, target)
                    val destinationMatcher = when (target) {
                        "Breath Pacer" -> hasText("Box (4-4-4-4)", substring = true)
                        "Pocket Wins" -> hasContentDescription("Close Pocket Wins Jar")
                        "Thought Reframe" -> hasContentDescription("Close Thought Reframe")
                        "Life Toolkit" -> hasContentDescription("Close Life Toolkit")
                        "Evening Closure" -> hasContentDescription("Close Evening Closure")
                        "Living Life Web" -> hasContentDescription("Close Life Constellation")
                        "Insights & Analytics" -> hasText("Insights")
                        "Settings & Controls" -> hasText("Settings")
                        "Export & Backups" -> hasText("SAF Backup & Restore")
                        else -> hasContentDescription("More Options")
                    }
                    composeRule.waitUntilAtLeastOneExists(destinationMatcher, timeoutMillis = 6_000L)
                }
                composeRule.waitForIdle()
                CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
                CairnUiTestDriver.requireClickContentDesc(composeRule, "Today")
                CairnUiTestDriver.assertOnHomeToday(composeRule, "More Options -> '$target'")
            }
            // Restore Low-Energy Mode off cleanly (fails loudly if toggle disappeared)
            composeRule.onNodeWithContentDescription("More Options").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Tools & Settings"), timeoutMillis = 6_000L)
            CairnUiTestDriver.requireClickText(composeRule, "Low-Energy On")
            CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
            composeRule.waitForIdle()
        }
    }

    private fun waitForLockedPinScreen(timeoutMs: Long = 12_000L) {
        composeRule.waitUntilAtLeastOneExists(hasContentDescription("Locked"), timeoutMillis = timeoutMs)
        composeRule.waitUntilAtLeastOneExists(hasText("Enter your 4-digit PIN to unlock"), timeoutMillis = 8_000L)
        composeRule.waitUntilAtLeastOneExists(hasText("2") and isEnabled(), timeoutMillis = 8_000L)
        composeRule.waitForIdle()
    }

    private fun enterPinDigitsSafely(digits: List<String>): String {
        var sawFour = false
        var sawVerifying = false
        var sawIncorrect = false
        var sawLockout = false
        var sawUnlocked = false
        digits.forEachIndexed { idx, d ->
            val expectedCount = idx + 1
            var accepted = false
            for (attempt in 0 until 2) {
                composeRule.waitUntilAtLeastOneExists(hasText(d) and isEnabled(), timeoutMillis = 6_000L)
                composeRule.onNodeWithText(d).performClick()
                composeRule.waitForIdle()
                val progressed = runCatching {
                    composeRule.waitUntil(timeoutMillis = 2_000L) {
                        val hasNextCount = composeRule.onAllNodesWithContentDescription(
                            "PIN entry $expectedCount of 4 digits"
                        ).fetchSemanticsNodes().isNotEmpty()
                        if (expectedCount < 4) {
                            hasNextCount
                        } else {
                            val unlockedNow = composeRule.onAllNodesWithContentDescription("Locked")
                                .fetchSemanticsNodes().isEmpty()
                            val verifyingNow = composeRule.onAllNodes(hasText("Verifying PIN..."))
                                .fetchSemanticsNodes().isNotEmpty()
                            val incorrectNow = composeRule.onAllNodes(hasText("Incorrect PIN", substring = true))
                                .fetchSemanticsNodes().isNotEmpty()
                            val lockoutNow = composeRule.onAllNodes(
                                hasText("Too many incorrect attempts", substring = true)
                            ).fetchSemanticsNodes().isNotEmpty()
                            if (hasNextCount) sawFour = true
                            if (verifyingNow) sawVerifying = true
                            if (incorrectNow) sawIncorrect = true
                            if (lockoutNow) sawLockout = true
                            if (unlockedNow) sawUnlocked = true
                            hasNextCount || unlockedNow || verifyingNow || incorrectNow || lockoutNow
                        }
                    }
                    true
                }.getOrDefault(false)
                if (progressed) {
                    accepted = true
                    break
                }
            }
            assertTrue(
                "Expected PIN digit #${expectedCount} tap to advance entry progress (${collectVisibleUiDiagnostics()})",
                accepted
            )
        }
        return "sawFour=$sawFour,sawVerifying=$sawVerifying,sawIncorrect=$sawIncorrect,sawLockout=$sawLockout,sawUnlocked=$sawUnlocked"
    }

    private fun collectVisibleUiDiagnostics(): String {
        val nodes = runCatching {
            composeRule.onAllNodes(SemanticsMatcher("all nodes") { true }, useUnmergedTree = false)
                .fetchSemanticsNodes()
        }.getOrElse { emptyList() }
        val summary = nodes.mapNotNull { node ->
            val desc = node.config.getOrNull(SemanticsProperties.ContentDescription)
                ?.joinToString(",").orEmpty()
            val text = node.config.getOrNull(SemanticsProperties.Text)
                ?.joinToString(",") { it.text }.orEmpty()
            if (desc.isBlank() && text.isBlank()) {
                null
            } else {
                val safeText = if (text.length == 4 && text.all { it.isDigit() }) "<redacted-4>" else text
                "desc=[$desc] text=[$safeText]"
            }
        }.distinct().take(25)
        return "nodes=${nodes.size}: ${summary.joinToString(" | ")}"
    }

    private fun collectSafeVmPinDiagnostics(
        scenario: ActivityScenario<MainActivity>?,
        expectedHash: String? = null
    ): String {
        if (scenario == null) return "vm=unavailable"
        var summary = "vm=error"
        runCatching {
            scenario.onActivity { activity ->
                val vm = ViewModelProvider(activity)[SanctuaryViewModel::class.java]
                val st = vm.appState.value
                val p = vm.prefs.value
                val lockedOut = PinAttemptLimiter.isLockedOut(
                    PinLockoutState(p.pinFailedAttempts, p.pinLockedUntilEpochMs)
                )
                val hashMatches = if (expectedHash != null) st.pinHash == expectedHash else null
                summary = buildString {
                    append("isUnlocked=").append(vm.isUnlocked.value)
                    append(",pinEnabled=").append(st.pinLockEnabled)
                    append(",lockLaunch=").append(st.lockAppLaunch)
                    append(",hashPresent=").append(st.pinHash.isNotBlank())
                    if (hashMatches != null) append(",hashMatchesSeed=").append(hashMatches)
                    append(",prefsFailed=").append(p.pinFailedAttempts)
                    append(",lockedOut=").append(lockedOut)
                    append(",vault=").append(vm.vaultLoadState.value::class.simpleName)
                    append(",loading=").append(vm.isStateLoading.value)
                    append(",actId=").append(System.identityHashCode(activity))
                    append(",vmId=").append(System.identityHashCode(vm))
                    append(",state=").append(activity.lifecycle.currentState.name)
                    append(",fin=").append(activity.isFinishing)
                    append(",des=").append(activity.isDestroyed)
                }
            }
        }.onFailure { err ->
            summary = "vm=err(${err::class.simpleName})"
        }
        return summary
    }

    private fun waitForHomeChromeWithDiagnostics(
        phase: String,
        timeoutMs: Long = 20_000L,
        scenario: ActivityScenario<MainActivity>? = null,
        expectedHash: String? = null,
        entryTrace: String? = null
    ) {
        try {
            CairnUiTestDriver.waitForHomeChrome(composeRule, timeoutMs = timeoutMs)
        } catch (err: Throwable) {
            val vmDiag = collectSafeVmPinDiagnostics(scenario, expectedHash)
            val tracePart = if (entryTrace != null) "; entryTrace=[$entryTrace]" else ""
            throw AssertionError(
                "Home chrome missing during $phase after ${timeoutMs}ms; uiSnapshot=[${collectVisibleUiDiagnostics()}]; vm=[$vmDiag]$tracePart; cause=${err.message}",
                err
            )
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
            waitForLockedPinScreen()
            assertTrue(
                "Protected Home chrome must be inaccessible while locked at launch",
                composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isEmpty()
            )

            // Wrong PIN must remain locked without exposing Home
            enterPinDigitsSafely(listOf("0", "0", "0", "0"))
            composeRule.waitUntilAtLeastOneExists(hasText("Incorrect PIN", substring = true), timeoutMillis = 6_000L)
            assertTrue(
                "Protected Home chrome must remain inaccessible after wrong PIN",
                composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isEmpty()
            )
            composeRule.waitUntilAtLeastOneExists(hasText("Enter your 4-digit PIN to unlock"), timeoutMillis = 5_000L)
            composeRule.waitForIdle()

            // Correct PIN unlocks Home
            val initialTrace = enterPinDigitsSafely(listOf("2", "4", "6", "8"))
            waitForHomeChromeWithDiagnostics(
                phase = "initial_unlock",
                timeoutMs = 20_000L,
                scenario = scenario,
                expectedHash = hash,
                entryTrace = initialTrace
            )

            // Explicit Lock App Now re-locks Home immediately
            composeRule.onNodeWithContentDescription("More Options").performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Lock App Now"), timeoutMillis = 6_000L)
            CairnUiTestDriver.requireClickText(composeRule, "Lock App Now")
            waitForLockedPinScreen(timeoutMs = 10_000L)
            assertTrue(
                "Protected Home chrome must be inaccessible after tapping Lock App Now",
                composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isEmpty()
            )

            // Activity recreation while locked must preserve locked state
            scenario.recreate()
            composeRule.waitForIdle()
            waitForLockedPinScreen(timeoutMs = 12_000L)
            assertTrue(
                "Protected Home chrome must remain inaccessible after recreation while locked",
                composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isEmpty()
            )

            // Unlock again cleanly after Activity recreation
            val postRecreateTrace = enterPinDigitsSafely(listOf("2", "4", "6", "8"))
            waitForHomeChromeWithDiagnostics(
                phase = "post_recreate_unlock",
                timeoutMs = 20_000L,
                scenario = scenario,
                expectedHash = hash,
                entryTrace = postRecreateTrace
            )
            composeRule.waitForIdle()
        }

        // Fresh Activity launch with app-launch lock enabled must require authentication again
        ActivityScenario.launch(MainActivity::class.java).use {
            waitForLockedPinScreen()
            assertTrue(
                "Protected Home chrome must be inaccessible on fresh launch with app-launch lock enabled",
                composeRule.onAllNodesWithContentDescription("More Options").fetchSemanticsNodes().isEmpty()
            )
            composeRule.waitForIdle()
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
            "Add Resource",
            "Reminders & Cues",
            "Reward Store"
        )
        assertTrue("Expected 12 unique Quick Actions tiles", tileLabels.toSet().size == 12)
        ActivityScenario.launch(MainActivity::class.java).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            tileLabels.forEach { label ->
                composeRule.onAllNodesWithContentDescription("Quick Add").onFirst().performClick()
                composeRule.waitUntilAtLeastOneExists(hasText("Quick Actions"), timeoutMillis = 6_000L)
                CairnUiTestDriver.requireClickText(composeRule, label)
                composeRule.waitUntilDoesNotExist(hasText("Quick Actions"), timeoutMillis = 6_000L)

                when (label) {
                    "Add Resource" -> {
                        composeRule.waitUntilAtLeastOneExists(hasText("Add & Import Resources"), timeoutMillis = 8_000L)
                        composeRule.waitUntilAtLeastOneExists(hasContentDescription("Close resource capture"), timeoutMillis = 6_000L)
                    }
                    "Life Toolkit" -> composeRule.waitUntilAtLeastOneExists(hasContentDescription("Close Life Toolkit"), timeoutMillis = 8_000L)
                    "Fieldbook" -> composeRule.waitUntilAtLeastOneExists(
                        hasContentDescription("Fieldbook layout and display options"),
                        timeoutMillis = 8_000L
                    )
                    "Life Atlas" -> {
                        composeRule.waitUntilAtLeastOneExists(hasText("Life Atlas"), timeoutMillis = 8_000L)
                        composeRule.waitUntilAtLeastOneExists(hasContentDescription("Back to ", substring = true), timeoutMillis = 6_000L)
                    }
                    "Focus Timer" -> composeRule.waitUntilAtLeastOneExists(hasText("Work & Rest Timer"), timeoutMillis = 8_000L)
                    "Time Block" -> {
                        composeRule.waitUntilAtLeastOneExists(hasText("Time Blocking"), timeoutMillis = 8_000L)
                        composeRule.waitUntilAtLeastOneExists(hasContentDescription("Back to ", substring = true), timeoutMillis = 6_000L)
                    }
                    "Log Workout" -> {
                        composeRule.waitUntilAtLeastOneExists(hasText("Calisthenics & Body"), timeoutMillis = 8_000L)
                        composeRule.waitUntilAtLeastOneExists(hasContentDescription("Back to ", substring = true), timeoutMillis = 6_000L)
                    }
                    "Reflect & Journal" -> {
                        composeRule.waitUntilAtLeastOneExists(hasText("Reflect & Journal"), timeoutMillis = 8_000L)
                        composeRule.waitUntilAtLeastOneExists(hasContentDescription("Back to ", substring = true), timeoutMillis = 6_000L)
                    }
                    "Breath Pacer" -> composeRule.waitUntilAtLeastOneExists(
                        hasText("Box (4-4-4-4)", substring = true),
                        timeoutMillis = 8_000L
                    )
                    "Urge Surfing" -> {
                        composeRule.waitUntilAtLeastOneExists(hasText("Urge Surfing"), timeoutMillis = 8_000L)
                        composeRule.waitUntilAtLeastOneExists(hasContentDescription("Back to ", substring = true), timeoutMillis = 6_000L)
                    }
                    "Reminders & Cues" -> {
                        composeRule.waitUntilAtLeastOneExists(hasText("Alarms & Reminders"), timeoutMillis = 8_000L)
                        composeRule.waitUntilAtLeastOneExists(hasContentDescription("Back to ", substring = true), timeoutMillis = 6_000L)
                    }
                    "Reward Store" -> composeRule.waitUntilAtLeastOneExists(hasContentDescription("Close Reward Store"), timeoutMillis = 8_000L)
                }

                composeRule.waitForIdle()
                CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
                CairnUiTestDriver.requireClickContentDesc(composeRule, "Today")
                CairnUiTestDriver.assertOnHomeToday(composeRule, "Quick Actions tile '$label'")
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
            CairnUiTestDriver.requireClickText(composeRule, "Universal Quick Add")
            composeRule.waitUntilAtLeastOneExists(hasContentDescription("Close quick add"), timeoutMillis = 6_000L)
            composeRule.onNodeWithContentDescription("Close quick add").performClick()
            composeRule.waitUntilDoesNotExist(hasContentDescription("Close quick add"), timeoutMillis = 5_000L)
            composeRule.waitForIdle()
        }
    }

    @Test
    fun learnAndYouHubsRenderFieldbookAndPrivacySafeJournalEntryPoints() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.LEARN.route)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            CairnUiTestDriver.requireTextVisible(composeRule, "Fieldbook", timeoutMs = 12_000L)
            CairnUiTestDriver.requireTextVisible(composeRule, "Things I Learned", timeoutMs = 8_000L)
            CairnUiTestDriver.requireTextVisible(composeRule, "Mind Map", timeoutMs = 8_000L)
            composeRule.waitForIdle()
        }
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.YOU.route)
        ).use {
            CairnUiTestDriver.waitForHomeChrome(composeRule)
            CairnUiTestDriver.requireTextVisible(composeRule, "Reflect & Journal", timeoutMs = 12_000L)
            CairnUiTestDriver.requireTextVisible(composeRule, "Life Atlas", timeoutMs = 8_000L)
            CairnUiTestDriver.requireTextVisible(composeRule, "Plugins & Builder", timeoutMs = 8_000L)
            composeRule.waitForIdle()
        }
    }

    @Test
    fun pluginHubAllFourTabsAndStudioCanvasV3ControlsRender() {
        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.PLUGINS.route)
        ).use {
            composeRule.waitUntilAtLeastOneExists(hasText("Plugins & Builder"), timeoutMillis = 12_000L)
            listOf("Templates", "Triggers", "Permissions", "Installed").forEach { tab ->
                CairnUiTestDriver.requireClickTab(composeRule, tab, substring = true)
            }
            composeRule.waitForIdle()
        }

        ActivityScenario.launch<MainActivity>(
            CairnUiTestDriver.routeIntent(context, SanctuaryRoute.PLUGIN_EDITOR.route)
        ).use {
            composeRule.waitUntil(timeoutMillis = 12_000L) {
                composeRule.onAllNodes(hasText("Builder", substring = true)).fetchSemanticsNodes().isNotEmpty()
            }
            listOf("Palette", "Inspect", "Preview", "Code", "Canvas").forEach { pane ->
                CairnUiTestDriver.requireClickTab(composeRule, pane)
            }
            CairnUiTestDriver.requireClickText(composeRule, "Templates")
            composeRule.waitUntilAtLeastOneExists(hasText("Offline Workspace Templates"), timeoutMillis = 5_000L)
            CairnUiTestDriver.dismissOpenOverlayIfAny(composeRule)
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodes(hasText("Offline Workspace Templates")).fetchSemanticsNodes().isEmpty()
            }
            CairnUiTestDriver.requireClickText(composeRule, "Plugins Hub")
            CairnUiTestDriver.requireTextVisible(composeRule, "Plugins & Builder", timeoutMs = 8_000L)
            composeRule.waitForIdle()
        }
    }
}
