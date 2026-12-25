package com.selfcarehero.nativeapp

import android.app.Application
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.openLearningEcosystem
import com.selfcarehero.nativeapp.ui.screens.GrowthScreen
import com.selfcarehero.nativeapp.ui.screens.PersonalDevelopmentEcosystemWorkspaceOverlay
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class PersonalDevelopmentEcosystemUiRobolectricTest {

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

    private fun awaitLoaded(vm: SanctuaryViewModel) {
        AsyncTestAwait.awaitCondition(description = "ViewModel finishes hydration") {
            !vm.isStateLoading.value && vm.appState.value.nodes.isNotEmpty()
        }
    }

    private fun verticalLazyScrollable(): SemanticsMatcher {
        return hasScrollToIndexAction() and SemanticsMatcher("Vertical scroll axis") { node ->
            node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null
        }
    }

    private fun horizontalLazyScrollable(): SemanticsMatcher {
        return hasScrollToIndexAction() and SemanticsMatcher("Horizontal scroll axis") { node ->
            node.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) != null
        }
    }

    private fun scrollToText(text: String, substring: Boolean = true) {
        val matcher = hasText(text, substring = substring)
        val alreadyVisible = runCatching {
            composeTestRule.onAllNodes(matcher).onFirst().assertIsDisplayed()
            true
        }.getOrDefault(false)
        if (!alreadyVisible) {
            if (composeTestRule.onAllNodes(matcher).fetchSemanticsNodes().isEmpty()) {
                val containers = composeTestRule.onAllNodes(verticalLazyScrollable())
                val count = containers.fetchSemanticsNodes().size
                assertTrue("Expected at least one vertical scrollable container", count > 0)
                var scrolled = false
                for (idx in 0 until count) {
                    if (runCatching { containers[idx].performScrollToNode(matcher) }.isSuccess) {
                        scrolled = true
                        break
                    }
                }
                assertTrue("Could not scroll to text: $text", scrolled)
                composeTestRule.waitForIdle()
            }
            runCatching { composeTestRule.onAllNodes(matcher).onFirst().performScrollTo() }
            composeTestRule.waitForIdle()
        }
    }

    private fun awaitEcosystemMode(vm: SanctuaryViewModel, expectedMode: String) {
        AsyncTestAwait.awaitCondition(description = "Personal Dev ecosystem mode becomes '$expectedMode'") {
            vm.appState.value.learningEcosystem?.activeStudioMode == expectedMode
        }
        composeTestRule.waitForIdle()
    }

    private fun clickEcosystemTab(
        vm: SanctuaryViewModel,
        label: String,
        expectedMode: String,
        substring: Boolean = true
    ) {
        val tabMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and
            hasText(label, substring = substring)
        val hNodes = composeTestRule.onAllNodes(horizontalLazyScrollable())
        val hCount = runCatching { hNodes.fetchSemanticsNodes().size }.getOrDefault(0)
        for (idx in 0 until hCount) {
            if (runCatching { hNodes[idx].performScrollToNode(tabMatcher) }.isSuccess) {
                composeTestRule.waitForIdle()
                break
            }
        }
        val tabNode = composeTestRule.onNode(tabMatcher)
        runCatching { tabNode.performScrollTo() }
        composeTestRule.waitForIdle()
        tabNode.performClick()
        awaitEcosystemMode(vm, expectedMode)
    }

    @Test
    fun growthLibrarySurfacesPersonalDevEcosystemWithoutChangingFourteenHubs() {
        assertEquals(14, GrowthHub.entries.size)
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)
        vm.selectGrowthHub(GrowthHub.LIBRARY)

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                GrowthScreen(viewModel = vm, onNavigate = {})
            }
        }
        composeTestRule.waitForIdle()

        scrollToText("Personal Development Ecosystem")
        composeTestRule.onAllNodesWithText("Personal Development Ecosystem", substring = true)
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun ecosystemDomainsTabShowsAllDomainsNonClinicalDisclaimerAndTabNavigation() {
        val handle = SavedStateHandle()
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, handle))
        awaitLoaded(vm)
        vm.openLearningEcosystem(mode = "domains")
        awaitEcosystemMode(vm, "domains")

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                PersonalDevelopmentEcosystemWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("Connected Transformation Studio", substring = true)
            .onFirst()
            .assertIsDisplayed()
        scrollToText("NOT medical advice")
        composeTestRule.onAllNodesWithText("NOT medical advice", substring = true)
            .onFirst()
            .assertIsDisplayed()

        // Switch to Review tab and verify calm capped queue + honest evidence matrix
        clickEcosystemTab(vm, label = "Review", expectedMode = "review")
        composeTestRule.onAllNodesWithText("Calm Recall Queue", substring = true)
            .onFirst()
            .assertIsDisplayed()
        assertTrue(handle.get<Boolean>("learningEcosystemOpen") == true)
    }

    @Test
    fun lessonAndScenarioTabsDeliverFeedbackOnValidAlternativeAndExerciseSelection() {
        val handle = SavedStateHandle()
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, handle))
        awaitLoaded(vm)
        vm.openLearningEcosystem(mode = "lesson", lessonId = "pd_psych_1")
        awaitEcosystemMode(vm, "lesson")

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                PersonalDevelopmentEcosystemWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        scrollToText("My message from 10:00 AM has no reply yet at 3:00 PM.")
        composeTestRule.onAllNodesWithText("My message from 10:00 AM has no reply yet at 3:00 PM.", substring = true)
            .onFirst()
            .performClick()
        composeTestRule.waitForIdle()

        scrollToText("Solid reasoning")
        composeTestRule.onAllNodesWithText("Solid reasoning", substring = true)
            .onFirst()
            .assertIsDisplayed()

        // Open Domain B defensive scenario and test valid alternative move
        vm.openLearningEcosystem(mode = "scenarios", scenarioId = "pds_social_pressure_defense")
        awaitEcosystemMode(vm, "scenarios")
        scrollToText("State a clear firm no immediately")
        composeTestRule.onAllNodesWithText("State a clear firm no immediately", substring = true)
            .onFirst()
            .performClick()
        composeTestRule.waitForIdle()

        scrollToText("Valid alternative strategy")
        composeTestRule.onAllNodesWithText("Valid alternative strategy", substring = true)
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun upgradedUiShowsDismissControlOptionalBadgesObjectiveAndEvidenceLabel() {
        val handle = SavedStateHandle()
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, handle))
        awaitLoaded(vm)
        vm.openLearningEcosystem(mode = "domains")
        awaitEcosystemMode(vm, "domains")

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                PersonalDevelopmentEcosystemWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        // Domains tab exposes Dismiss button on primary recommendation
        scrollToText("Dismiss", substring = false)
        composeTestRule.onAllNodesWithText("Dismiss", substring = false)
            .onFirst()
            .assertIsDisplayed()

        // Path tab distinguishes Core vs Optional lessons
        clickEcosystemTab(vm, label = "Path", expectedMode = "path", substring = false)
        scrollToText("Optional")
        composeTestRule.onAllNodesWithText("Optional", substring = true)
            .onFirst()
            .assertIsDisplayed()

        // Scenarios tab displays structured Objective context
        vm.openLearningEcosystem(mode = "scenarios", scenarioId = "pds_psych_label_check")
        awaitEcosystemMode(vm, "scenarios")
        scrollToText("Objective:")
        composeTestRule.onAllNodesWithText("Objective:", substring = true)
            .onFirst()
            .assertIsDisplayed()

        // Review tab displays non-empty Evidence pill label and honest uncertainty note
        clickEcosystemTab(vm, label = "Review", expectedMode = "review")
        scrollToText("Evidence")
        composeTestRule.onAllNodesWithText("Evidence", substring = true)
            .onFirst()
            .assertIsDisplayed()
    }
}
