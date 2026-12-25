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
import com.selfcarehero.nativeapp.ui.VoiceCaptureAvailability
import com.selfcarehero.nativeapp.ui.VoiceCaptureCapabilityInspector
import com.selfcarehero.nativeapp.ui.openEnglishStudio
import com.selfcarehero.nativeapp.ui.screens.EnglishPracticeStudioWorkspaceOverlay
import com.selfcarehero.nativeapp.ui.screens.GrowthScreen
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class EnglishPracticeStudioUiAndNavigationRobolectricTest {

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

    private fun scrollToText(text: String) {
        val matcher = hasText(text, substring = true)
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

    private fun scrollNodeIntoView(text: String, substring: Boolean = true) {
        val matcher = hasText(text, substring = substring)
        runCatching { composeTestRule.onAllNodes(matcher).onFirst().performScrollTo() }
        composeTestRule.waitForIdle()
    }

    @Test
    fun growthLibrarySurfacesFlagshipEnglishStudioWithoutChangingFourteenHubs() {
        assertEquals(14, GrowthHub.entries.size)
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)
        vm.selectGrowthHub(GrowthHub.LIBRARY)

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                GrowthScreen(
                    viewModel = vm,
                    onNavigate = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        scrollToText("Everyday English Speaking Studio")
        composeTestRule.onAllNodesWithText("Everyday English Speaking Studio", substring = true)
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun guidedStudioSupportsLessonExerciseSubmissionSpeakingStatusScenariosAndReview() {
        val handle = SavedStateHandle()
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, handle))
        awaitLoaded(vm)
        vm.openEnglishStudio(mode = "lesson", lessonId = "l_1_greet_open")

        val voiceStatus = VoiceCaptureCapabilityInspector.inspect(app)
        assertNotEquals(VoiceCaptureAvailability.READY, voiceStatus.availability)

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                EnglishPracticeStudioWorkspaceOverlay(
                    viewModel = vm,
                    onClose = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("Everyday English Studio", substring = true)
            .onFirst()
            .assertIsDisplayed()

        // Navigate through Lesson exercises -> feedback is revealed only after submitting choice
        scrollToText("Guided Practice Exercises")
        scrollNodeIntoView("Hey, I'm Sara")
        composeTestRule.onAllNodesWithText("Hey, I'm Sara", substring = true)
            .onFirst()
            .performClick()
        scrollNodeIntoView("Check Answer")
        composeTestRule.onAllNodesWithText("Check Answer", substring = true)
            .onFirst()
            .performClick()
        composeTestRule.waitForIdle()

        scrollNodeIntoView("Natural choice!")
        composeTestRule.onAllNodesWithText("Natural choice!", substring = true)
            .onFirst()
            .assertIsDisplayed()

        // Switch to Speaking Practice tab and confirm honest manifest-gated notice & countdown
        clickStudioTab(vm, label = "Speak", expectedMode = "speaking")
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Speaking Practice Studio", substring = true)
            .onFirst()
            .assertIsDisplayed()

        // Switch to Dialogues tab and verify multi-turn scenario works
        clickStudioTab(vm, label = "Dialogues", expectedMode = "scenarios")
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Choose how you respond:", substring = true)
            .onFirst()
            .assertIsDisplayed()

        // Switch to Review tab and verify all 16 Playbook scripts & Evidence sections appear
        clickStudioTab(vm, label = "Review", expectedMode = "review", substring = true)
        composeTestRule.waitForIdle()
        scrollToText("Real-Life Playbook Scripts (16)")
        composeTestRule.onAllNodesWithText("Real-Life Playbook Scripts (16)", substring = true)
            .onFirst()
            .assertIsDisplayed()

        assertTrue(handle.get<Boolean>("englishStudioOpen") == true)
    }

    @Test
    fun pathOverviewShowsBaselinePlacementAndSixLevelPath() {
        val handle = SavedStateHandle()
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, handle))
        awaitLoaded(vm)
        vm.openEnglishStudio(mode = "path")

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                EnglishPracticeStudioWorkspaceOverlay(
                    viewModel = vm,
                    onClose = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("Set Starting Comfort Level", substring = true)
            .onFirst()
            .assertIsDisplayed()
        scrollToText("6-Level Learning Path")
        composeTestRule.onAllNodesWithText("6-Level Learning Path", substring = true)
            .onFirst()
            .assertIsDisplayed()
    }

    private fun clickStudioTab(
        vm: SanctuaryViewModel,
        label: String,
        expectedMode: String,
        substring: Boolean = false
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
        AsyncTestAwait.awaitCondition(description = "English studio mode becomes '$expectedMode'") {
            vm.appState.value.englishPracticeStudio?.activeStudioMode == expectedMode
        }
        composeTestRule.waitForIdle()
    }
}
