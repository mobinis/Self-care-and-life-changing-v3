package com.selfcarehero.nativeapp

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Real Compose navigation behavioral suite for Phase 3.1:
 * - Bottom-bar route switching and distinct Reflect vs Insights destinations.
 * - Multi-step navigation history & header Back button popping through TodayNavigationEngine.
 * - Intent extra sanitization and safe fallback for unknown routes / plugin:// deep links.
 * - StateRestorationTester verification across Compose state recreation.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class ComposeNavigationAndDeepLinkRobolectricTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeTestRule = createComposeRule()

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

    private fun scrollVerticalLazyToText(text: String) {
        val matcher = hasText(text, substring = true)
        if (composeTestRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()) return
        val verticalLazy = hasScrollToIndexAction() and SemanticsMatcher("Vertical scroll axis") { node ->
            node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null
        }
        val containers = composeTestRule.onAllNodes(verticalLazy)
        val count = containers.fetchSemanticsNodes().size
        for (idx in 0 until count) {
            if (runCatching { containers[idx].performScrollToNode(matcher) }.isSuccess) {
                composeTestRule.waitForIdle()
                return
            }
        }
    }

    private fun createLoadedViewModel(handle: SavedStateHandle = SavedStateHandle()): SanctuaryViewModel {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, handle))
        AsyncTestAwait.awaitCondition(description = "ViewModel ready for Compose navigation test") {
            !vm.isStateLoading.value
        }
        return vm
    }

    @Test
    fun bottomBarRoutesAndMoreMenuInsightsNavigateToDistinctDestinations() {
        val vm = createLoadedViewModel()
        composeTestRule.setContent {
            SanctuaryAppRoot(viewModel = vm)
        }

        composeTestRule.waitUntilAtLeastOneExists(hasContentDescription("More Options"), timeoutMillis = 8_000L)
        composeTestRule.onNodeWithText("Cairn").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Today").assertIsSelected()

        composeTestRule.onNodeWithContentDescription("Plan").performClick()
        composeTestRule.waitUntilAtLeastOneExists(hasText("Plan"), timeoutMillis = 5_000L)
        composeTestRule.onNodeWithContentDescription("Plan").assertIsSelected()
        composeTestRule.onNodeWithContentDescription("Back to Home").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Learn").performClick()
        scrollVerticalLazyToText("Continue Learning")
        composeTestRule.waitUntilAtLeastOneExists(hasText("Continue Learning"), timeoutMillis = 5_000L)
        scrollVerticalLazyToText("Personal Development & Psychology")
        composeTestRule.waitUntilAtLeastOneExists(hasText("Personal Development & Psychology"), timeoutMillis = 5_000L)
        composeTestRule.onNodeWithContentDescription("Learn").assertIsSelected()

        composeTestRule.onNodeWithContentDescription("Vault").performClick()
        composeTestRule.waitUntilAtLeastOneExists(hasText("Notes, records & resources"), timeoutMillis = 5_000L)
        composeTestRule.onNodeWithContentDescription("Vault").assertIsSelected()
        composeTestRule.onNodeWithText("Inbox, notes, resources & playbooks").assertIsDisplayed()
        // Back from a primary tab returns to the actual previous tab (Learn), not always Home.
        composeTestRule.onNodeWithContentDescription("Back to Learn").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back to Learn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Learn").assertIsSelected()
        composeTestRule.onNodeWithContentDescription("Vault").performClick()
        composeTestRule.waitUntilAtLeastOneExists(hasText("Notes, records & resources"), timeoutMillis = 5_000L)

        composeTestRule.onNodeWithContentDescription("You").performClick()
        composeTestRule.waitUntilAtLeastOneExists(hasText("Money & Venture Pillar"), timeoutMillis = 5_000L)
        composeTestRule.onNodeWithContentDescription("You").assertIsSelected()

        // More Options -> Insights & Analytics must route to INSIGHTS under YOU, distinct from REFLECT
        composeTestRule.onNodeWithContentDescription("More Options").performClick()
        composeTestRule.waitUntilAtLeastOneExists(hasText("Tools & Settings"), timeoutMillis = 5_000L)
        composeTestRule.mainClock.advanceTimeBy(1_000L)
        composeTestRule.waitForIdle()
        val sheetInsightsRow = hasText("Insights & Analytics") and hasText("Trends, consistency", substring = true)
        composeTestRule.waitUntilAtLeastOneExists(sheetInsightsRow, timeoutMillis = 5_000L)
        composeTestRule.onNode(sheetInsightsRow).performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(sheetInsightsRow).performClick()
        composeTestRule.waitForIdle()
        if (composeTestRule.onAllNodesWithText("Tools & Settings").fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onNode(sheetInsightsRow).performSemanticsAction(SemanticsActions.OnClick)
            composeTestRule.waitForIdle()
        }
        composeTestRule.waitUntilDoesNotExist(hasText("Tools & Settings"), timeoutMillis = 3_000L)
        composeTestRule.waitUntilAtLeastOneExists(hasText("Insights"), timeoutMillis = 5_000L)
        composeTestRule.onNodeWithContentDescription("You").assertIsSelected()

        composeTestRule.onNodeWithContentDescription("Today").performClick()
        composeTestRule.waitUntilAtLeastOneExists(hasText("Cairn"), timeoutMillis = 5_000L)
        composeTestRule.onNodeWithContentDescription("Today").assertIsSelected()
    }

    @Test
    fun headerBackNavigationPopsMultiStepHistoryInOrder() {
        val vm = createLoadedViewModel()
        var pendingRoute by mutableStateOf<String?>(SanctuaryRoute.PLAN.route)
        var pendingHub by mutableStateOf<String?>(null)

        composeTestRule.setContent {
            SanctuaryAppRoot(
                viewModel = vm,
                pendingRoute = pendingRoute,
                pendingHub = pendingHub,
                onConsumePendingRoute = {
                    pendingRoute = null
                    pendingHub = null
                }
            )
        }

        composeTestRule.waitUntilAtLeastOneExists(hasText("Plan"), timeoutMillis = 8_000L)
        composeTestRule.onNodeWithContentDescription("Back to Home").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Learn").performClick()
        scrollVerticalLazyToText("Continue Learning")
        composeTestRule.waitUntilAtLeastOneExists(hasText("Continue Learning"), timeoutMillis = 5_000L)
        scrollVerticalLazyToText("Personal Development & Psychology")
        composeTestRule.waitUntilAtLeastOneExists(hasText("Personal Development & Psychology"), timeoutMillis = 5_000L)
        composeTestRule.onNodeWithContentDescription("Back to Plan").assertIsDisplayed()

        // Back button must pop to Plan, then back to Home ("Cairn")
        composeTestRule.onNodeWithContentDescription("Back to Plan").performClick()
        composeTestRule.waitUntilAtLeastOneExists(hasText("Plan"), timeoutMillis = 5_000L)
        composeTestRule.onNodeWithContentDescription("Back to Home").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Back to Home").performClick()
        composeTestRule.waitUntilAtLeastOneExists(hasText("Cairn"), timeoutMillis = 5_000L)
        assertTrue(composeTestRule.onAllNodesWithContentDescription("Back to Home").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun pendingDeepLinkSanitizerAndUnavailableRoutesFallBackSafely() {
        assertEquals("growth", MainActivity.sanitizeNavExtra("  growth  "))
        assertEquals("plugin://study.companion/home", MainActivity.sanitizeNavExtra("plugin://study.companion/home"))
        assertNull(MainActivity.sanitizeNavExtra("../../etc/passwd"))
        assertNull(MainActivity.sanitizeNavExtra("javascript:alert(1)"))
        assertNull(MainActivity.sanitizeNavExtra("plugin://../escape"))
        assertNull(MainActivity.sanitizeNavExtra("bad\u0000route"))
        assertNull(MainActivity.sanitizeNavExtra("   "))

        val vm = createLoadedViewModel()
        var pendingRoute by mutableStateOf<String?>("plugin://nonexistent.plugin/main")
        var consumedCount = 0

        composeTestRule.setContent {
            SanctuaryAppRoot(
                viewModel = vm,
                pendingRoute = pendingRoute,
                pendingHub = null,
                onConsumePendingRoute = {
                    consumedCount += 1
                    pendingRoute = null
                }
            )
        }

        composeTestRule.waitUntilAtLeastOneExists(hasContentDescription("More Options"), timeoutMillis = 8_000L)
        composeTestRule.waitUntil(timeoutMillis = 5_000L) { consumedCount >= 1 }
        composeTestRule.onNodeWithText("Cairn").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithText("Encrypted Vault Attention Needed").fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun stateRestorationPreservesSelectedRouteAndGrowthHubAcrossRecreation() {
        val handle = SavedStateHandle()
        val vm = createLoadedViewModel(handle)
        val restorationTester = StateRestorationTester(composeTestRule)
        var pendingRoute by mutableStateOf<String?>(SanctuaryRoute.GROWTH.route)
        var pendingHub by mutableStateOf<String?>(GrowthHub.VIRTUES.id)

        restorationTester.setContent {
            SanctuaryAppRoot(
                viewModel = vm,
                pendingRoute = pendingRoute,
                pendingHub = pendingHub,
                onConsumePendingRoute = {
                    pendingRoute = null
                    pendingHub = null
                }
            )
        }

        composeTestRule.waitUntilAtLeastOneExists(hasText("Franklin Virtues"), timeoutMillis = 8_000L)
        composeTestRule.onNodeWithContentDescription("Back to Home").assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()
        composeTestRule.waitUntilAtLeastOneExists(hasText("Franklin Virtues"), timeoutMillis = 8_000L)
        composeTestRule.onNodeWithContentDescription("More Options").assertIsDisplayed()
        assertEquals(GrowthHub.VIRTUES.id, handle.get<String>("growthHub"))
    }
}
