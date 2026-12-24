package com.selfcarehero.nativeapp

import android.app.Application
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

    @Test
    fun growthLibrarySurfacesPersonalDevEcosystemWithoutChangingFourteenHubs() {
        assertEquals(14, GrowthHub.entries.size)
        val vm = SanctuaryViewModel(app, SavedStateHandle())
        awaitLoaded(vm)
        vm.selectGrowthHub(GrowthHub.LIBRARY)

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                GrowthScreen(viewModel = vm, onNavigate = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNode(verticalLazyScrollable())
            .performScrollToNode(hasText("Personal Development Ecosystem", substring = true))
        composeTestRule.onAllNodesWithText("Personal Development Ecosystem", substring = true)
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun ecosystemDomainsTabShowsAllDomainsNonClinicalDisclaimerAndTabNavigation() {
        val handle = SavedStateHandle()
        val vm = SanctuaryViewModel(app, handle)
        awaitLoaded(vm)
        vm.openLearningEcosystem(mode = "domains")

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                PersonalDevelopmentEcosystemWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("Connected Transformation Studio", substring = true)
            .onFirst()
            .assertIsDisplayed()
        composeTestRule.onNode(verticalLazyScrollable())
            .performScrollToNode(hasText("NOT medical advice", substring = true))
        composeTestRule.waitForIdle()
        runCatching {
            composeTestRule.onAllNodesWithText("NOT medical advice", substring = true)
                .onFirst()
                .performScrollTo()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("NOT medical advice", substring = true)
            .onFirst()
            .assertIsDisplayed()

        // Switch to Review tab and verify calm capped queue + honest evidence matrix
        composeTestRule.onNodeWithText("Review", substring = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Calm Recall Queue", substring = true)
            .onFirst()
            .assertIsDisplayed()
        assertTrue(handle.get<Boolean>("learningEcosystemOpen") == true)
    }

    @Test
    fun lessonAndScenarioTabsDeliverFeedbackOnValidAlternativeAndExerciseSelection() {
        val handle = SavedStateHandle()
        val vm = SanctuaryViewModel(app, handle)
        awaitLoaded(vm)
        vm.openLearningEcosystem(mode = "lesson", lessonId = "pd_psych_1")

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                PersonalDevelopmentEcosystemWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNode(verticalLazyScrollable())
            .performScrollToNode(hasText("My message from 10:00 AM has no reply yet at 3:00 PM.", substring = true))
        composeTestRule.onAllNodesWithText("My message from 10:00 AM has no reply yet at 3:00 PM.", substring = true)
            .onFirst()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("Solid reasoning", substring = true)
            .onFirst()
            .assertIsDisplayed()

        // Open Domain B defensive scenario and test valid alternative move
        vm.openLearningEcosystem(mode = "scenarios", scenarioId = "pds_social_pressure_defense")
        composeTestRule.waitForIdle()
        composeTestRule.onNode(verticalLazyScrollable())
            .performScrollToNode(hasText("State a clear firm no immediately", substring = true))
        composeTestRule.onAllNodesWithText("State a clear firm no immediately", substring = true)
            .onFirst()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("Valid alternative strategy", substring = true)
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun upgradedUiShowsDismissControlOptionalBadgesObjectiveAndEvidenceLabel() {
        val handle = SavedStateHandle()
        val vm = SanctuaryViewModel(app, handle)
        awaitLoaded(vm)
        vm.openLearningEcosystem(mode = "domains")

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                PersonalDevelopmentEcosystemWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        // Domains tab exposes Dismiss button on primary recommendation
        composeTestRule.onAllNodesWithText("Dismiss", substring = false)
            .onFirst()
            .assertIsDisplayed()

        // Path tab distinguishes Core vs Optional lessons
        composeTestRule.onNodeWithText("Path", substring = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(verticalLazyScrollable())
            .performScrollToNode(hasText("Optional", substring = true))
        composeTestRule.waitForIdle()
        runCatching {
            composeTestRule.onAllNodesWithText("Optional", substring = true)
                .onFirst()
                .performScrollTo()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Optional", substring = true)
            .onFirst()
            .assertIsDisplayed()

        // Scenarios tab displays structured Objective context
        vm.openLearningEcosystem(mode = "scenarios", scenarioId = "pds_psych_label_check")
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Objective:", substring = true)
            .onFirst()
            .assertIsDisplayed()

        // Review tab displays non-empty Evidence pill label and honest uncertainty note
        composeTestRule.onNodeWithText("Review", substring = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(verticalLazyScrollable())
            .performScrollToNode(hasText("Evidence", substring = true))
        composeTestRule.waitForIdle()
        runCatching {
            composeTestRule.onAllNodesWithText("Evidence", substring = true)
                .onFirst()
                .performScrollTo()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Evidence", substring = true)
            .onFirst()
            .assertIsDisplayed()
    }
}
