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
import com.selfcarehero.nativeapp.ui.openMoneyPillar
import com.selfcarehero.nativeapp.ui.screens.GrowthScreen
import com.selfcarehero.nativeapp.ui.screens.MoneyPillarWorkspaceOverlay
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
class MoneyPillarUiRobolectricTest {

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

    private fun scrollHorizontalIfPresent(text: String, substring: Boolean = true) {
        val matcher = hasText(text, substring = substring)
        val hNodes = composeTestRule.onAllNodes(horizontalLazyScrollable())
        val count = runCatching { hNodes.fetchSemanticsNodes().size }.getOrDefault(0)
        for (idx in 0 until count) {
            if (runCatching { hNodes[idx].performScrollToNode(matcher) }.isSuccess) {
                composeTestRule.waitForIdle()
                return
            }
        }
    }

    private fun awaitMoneyState(vm: SanctuaryViewModel, description: String, predicate: () -> Boolean) {
        AsyncTestAwait.awaitCondition(description = description) {
            predicate()
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun growthLibrarySurfacesMoneyPillarCardWithoutChangingFourteenHubs() {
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

        scrollToText("Money & Venture Pillar")
        composeTestRule.onAllNodesWithText("Money & Venture Pillar", substring = true)
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun primaryAndSecondaryNavigationOpensAllSectionsAndTogglesPrivacyMask() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)
        vm.openMoneyPillar("overview")
        awaitMoneyState(vm, "Money pillar opens overview") {
            vm.appState.value.moneyPillar?.activeTab == "overview"
        }

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                MoneyPillarWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        // Privacy mask toggles cleanly
        composeTestRule.onNodeWithText("Mask").performClick()
        awaitMoneyState(vm, "Privacy mask enabled") {
            vm.appState.value.moneyPillar?.privacyMasked == true
        }
        assertTrue(vm.appState.value.moneyPillar?.privacyMasked == true)
        composeTestRule.onNodeWithText("Show").assertIsDisplayed()

        // Overview surfaces explicit Personal vs Business isolation first
        composeTestRule.onNodeWithText("Personal vs Business", substring = true).assertIsDisplayed()

        // Ledger opens with labeled subsections
        composeTestRule.onNodeWithText("Ledger").performClick()
        awaitMoneyState(vm, "Ledger tab active") {
            vm.appState.value.moneyPillar?.activeTab == "ledger"
        }
        assertEquals("ledger", vm.appState.value.moneyPillar?.activeTab)
        composeTestRule.onNodeWithText("Ledger Records").assertIsDisplayed()
        scrollHorizontalIfPresent("Accounts (")
        composeTestRule.onNodeWithText("Accounts (", substring = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Accounts & Wallets", substring = true).assertIsDisplayed()
        scrollHorizontalIfPresent("Budgets (")
        composeTestRule.onNodeWithText("Budgets (", substring = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Monthly Budget Caps", substring = true).assertIsDisplayed()
        scrollHorizontalIfPresent("Commitments (")
        composeTestRule.onNodeWithText("Commitments (", substring = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Recurring Commitments", substring = true).assertIsDisplayed()

        // Ventures & Business Models secondary distinction
        composeTestRule.onNodeWithText("Ventures").performClick()
        awaitMoneyState(vm, "Ventures tab active") {
            vm.appState.value.moneyPillar?.activeTab == "ventures"
        }
        assertEquals("ventures", vm.appState.value.moneyPillar?.activeTab)
        composeTestRule.onNodeWithText("Ventures & Models").assertIsDisplayed()
        scrollHorizontalIfPresent("Business Models")
        composeTestRule.onNodeWithText("Business Models").performClick()
        awaitMoneyState(vm, "Models tab active") {
            vm.appState.value.moneyPillar?.activeTab == "models"
        }
        assertEquals("models", vm.appState.value.moneyPillar?.activeTab)

        // Learn & Tools -> Lessons, Programmes, Plan & Tools
        composeTestRule.onNodeWithText("Learn & Tools").performClick()
        awaitMoneyState(vm, "Learn tab active") {
            vm.appState.value.moneyPillar?.activeTab == "learn"
        }
        assertEquals("learn", vm.appState.value.moneyPillar?.activeTab)
        composeTestRule.onNodeWithText("Education & Planning", substring = true).assertIsDisplayed()
        scrollHorizontalIfPresent("Programmes")
        composeTestRule.onNodeWithText("Programmes").performClick()
        awaitMoneyState(vm, "Programmes tab active") {
            vm.appState.value.moneyPillar?.activeTab == "programs"
        }
        assertEquals("programs", vm.appState.value.moneyPillar?.activeTab)
        scrollToText("90-Day Short-Form Editing Path")
        composeTestRule.onNodeWithText("90-Day Short-Form Editing Path", substring = true).assertIsDisplayed()
        scrollHorizontalIfPresent("Plan & Tools")
        composeTestRule.onNodeWithText("Plan & Tools").performClick()
        awaitMoneyState(vm, "Tools tab active") {
            vm.appState.value.moneyPillar?.activeTab == "tools"
        }
        assertEquals("tools", vm.appState.value.moneyPillar?.activeTab)
    }

    @Test
    fun ledgerTransactionFormShowsInlineValidationErrorWhenAmountInvalid() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)
        vm.openMoneyPillar("ledger")
        awaitMoneyState(vm, "Money pillar opens ledger") {
            vm.appState.value.moneyPillar?.activeTab == "ledger"
        }

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                MoneyPillarWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        scrollToText("Save Entry", substring = false)
        composeTestRule.onNodeWithText("Save Entry").performClick()
        composeTestRule.waitForIdle()
        scrollToText("Enter a valid positive amount")
        composeTestRule.onNodeWithText("Enter a valid positive amount", substring = true).assertIsDisplayed()
    }

    @Test
    fun modelsTabShowsBusinessPlaybooksAndAddsVentureAsEvaluatingWithValidationCard() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)
        vm.openMoneyPillar("models")
        awaitMoneyState(vm, "Money pillar opens models") {
            vm.appState.value.moneyPillar?.activeTab == "models"
        }

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                MoneyPillarWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        scrollToText("Employment & Career Growth")
        composeTestRule.onNodeWithText("Employment & Career Growth", substring = true).assertIsDisplayed()
        scrollToText("Start Evaluating as Venture", substring = false)
        composeTestRule.onAllNodesWithText("Start Evaluating as Venture").onFirst().performClick()
        awaitMoneyState(vm, "Venture created and switched to ventures tab") {
            vm.appState.value.moneyPillar?.ventures?.size == 1 &&
                vm.appState.value.moneyPillar?.activeTab == "ventures"
        }

        val ventures = vm.appState.value.moneyPillar?.ventures.orEmpty()
        assertEquals(1, ventures.size)
        assertEquals("ventures", vm.appState.value.moneyPillar?.activeTab)
        scrollToText("Validation Status —")
        composeTestRule.onAllNodesWithText("Validation Status —", substring = true)
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun learnTabDisplaysTracksAndCompetencyMatrix() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)
        vm.openMoneyPillar("learn")
        awaitMoneyState(vm, "Money pillar opens learn") {
            vm.appState.value.moneyPillar?.activeTab == "learn"
        }

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                MoneyPillarWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        scrollToText("Financial Awareness & Mindset")
        composeTestRule.onNodeWithText("Financial Awareness & Mindset", substring = true).assertIsDisplayed()
        scrollToText("Check Answer", substring = false)
        composeTestRule.onNodeWithText("Check Answer").assertIsDisplayed()
    }

    @Test
    fun planAndToolsDisplaysBaselineBiasesAndUnitEconomics() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)
        vm.openMoneyPillar("tools")
        awaitMoneyState(vm, "Money pillar opens tools") {
            vm.appState.value.moneyPillar?.activeTab == "tools"
        }

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                MoneyPillarWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        scrollToText("Financial Baseline, Self-Understanding & Runway")
        composeTestRule.onNodeWithText("Financial Baseline, Self-Understanding & Runway", substring = true).assertIsDisplayed()
        scrollToText("Save Essential Burn Baseline", substring = false)
        composeTestRule.onNodeWithText("Save Essential Burn Baseline").assertIsDisplayed()
        scrollToText("Unit Economics Calculator")
        scrollToText("Calculate Unit Economics", substring = false)
        composeTestRule.onNodeWithText("Calculate Unit Economics").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun narrow320dpScreenDisplaysAllFourPrimaryDestinationsWithoutClipping() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)
        vm.openMoneyPillar("overview")
        awaitMoneyState(vm, "Money pillar opens overview") {
            vm.appState.value.moneyPillar?.activeTab == "overview"
        }

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                MoneyPillarWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Overview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ledger").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ventures").assertIsDisplayed()
        composeTestRule.onNodeWithText("Learn & Tools").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun compact360dpScreenDisplaysAllFourPrimaryDestinationsAndNavigates() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)
        vm.openMoneyPillar("overview")
        awaitMoneyState(vm, "Money pillar opens overview") {
            vm.appState.value.moneyPillar?.activeTab == "overview"
        }

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                MoneyPillarWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Overview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ledger").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ventures").assertIsDisplayed()
        composeTestRule.onNodeWithText("Learn & Tools").assertIsDisplayed()
        composeTestRule.onNodeWithText("Learn & Tools").performClick()
        awaitMoneyState(vm, "Learn tab active on compact 360dp") {
            vm.appState.value.moneyPillar?.activeTab == "learn"
        }
        scrollHorizontalIfPresent("Lessons", substring = false)
        composeTestRule.onNodeWithText("Lessons").assertIsDisplayed()
        scrollHorizontalIfPresent("Programmes", substring = false)
        composeTestRule.onNodeWithText("Programmes").assertIsDisplayed()
        scrollHorizontalIfPresent("Plan & Tools", substring = false)
        composeTestRule.onNodeWithText("Plan & Tools").assertIsDisplayed()
    }
}
