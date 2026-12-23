package com.selfcarehero.nativeapp

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

    @Test
    fun growthLibrarySurfacesMoneyPillarCardWithoutChangingFourteenHubs() {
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

        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("Money & Venture Pillar", substring = true))
        composeTestRule.onAllNodesWithText("Money & Venture Pillar", substring = true)
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun primaryAndSecondaryNavigationOpensAllSectionsAndTogglesPrivacyMask() {
        val vm = SanctuaryViewModel(app, SavedStateHandle())
        awaitLoaded(vm)
        vm.openMoneyPillar("overview")

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                MoneyPillarWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        // Privacy mask toggles cleanly
        composeTestRule.onNodeWithText("Mask").performClick()
        composeTestRule.waitForIdle()
        assertTrue(vm.appState.value.moneyPillar?.privacyMasked == true)
        composeTestRule.onNodeWithText("Show").assertIsDisplayed()

        // Overview surfaces explicit Personal vs Business isolation first
        composeTestRule.onNodeWithText("Personal vs Business", substring = true).assertIsDisplayed()

        // Ledger opens with labeled subsections
        composeTestRule.onNodeWithText("Ledger").performClick()
        composeTestRule.waitForIdle()
        assertEquals("ledger", vm.appState.value.moneyPillar?.activeTab)
        composeTestRule.onNodeWithText("Ledger Records").assertIsDisplayed()
        composeTestRule.onNodeWithText("Accounts (", substring = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Accounts & Wallets", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Budgets (", substring = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Monthly Budget Caps", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Commitments (", substring = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Recurring Commitments", substring = true).assertIsDisplayed()

        // Ventures & Business Models secondary distinction
        composeTestRule.onNodeWithText("Ventures").performClick()
        composeTestRule.waitForIdle()
        assertEquals("ventures", vm.appState.value.moneyPillar?.activeTab)
        composeTestRule.onNodeWithText("Ventures & Models").assertIsDisplayed()
        composeTestRule.onNodeWithText("Business Models").performClick()
        composeTestRule.waitForIdle()
        assertEquals("models", vm.appState.value.moneyPillar?.activeTab)

        // Learn & Tools -> Lessons, Programmes, Plan & Tools
        composeTestRule.onNodeWithText("Learn & Tools").performClick()
        composeTestRule.waitForIdle()
        assertEquals("learn", vm.appState.value.moneyPillar?.activeTab)
        composeTestRule.onNodeWithText("Education & Planning", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Programmes").performClick()
        composeTestRule.waitForIdle()
        assertEquals("programs", vm.appState.value.moneyPillar?.activeTab)
        composeTestRule.onNodeWithText("90-Day Short-Form Editing Path", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Plan & Tools").performClick()
        composeTestRule.waitForIdle()
        assertEquals("tools", vm.appState.value.moneyPillar?.activeTab)
    }

    @Test
    fun ledgerTransactionFormShowsInlineValidationErrorWhenAmountInvalid() {
        val vm = SanctuaryViewModel(app, SavedStateHandle())
        awaitLoaded(vm)
        vm.openMoneyPillar("ledger")

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                MoneyPillarWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save Entry").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Enter a valid positive amount", substring = true).assertIsDisplayed()
    }

    @Test
    fun modelsTabShowsBusinessPlaybooksAndAddsVentureAsEvaluatingWithValidationCard() {
        val vm = SanctuaryViewModel(app, SavedStateHandle())
        awaitLoaded(vm)
        vm.openMoneyPillar("models")

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                MoneyPillarWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Employment & Career Growth", substring = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Start Evaluating as Venture").onFirst().performClick()
        composeTestRule.waitForIdle()

        val ventures = vm.appState.value.moneyPillar?.ventures.orEmpty()
        assertEquals(1, ventures.size)
        assertEquals("ventures", vm.appState.value.moneyPillar?.activeTab)
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("Validation & Evidence", substring = true))
        composeTestRule.onAllNodesWithText("Validation & Evidence", substring = true)
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun learnTabDisplaysTracksAndCompetencyMatrix() {
        val vm = SanctuaryViewModel(app, SavedStateHandle())
        awaitLoaded(vm)
        vm.openMoneyPillar("learn")

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                MoneyPillarWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Financial Awareness & Mindset", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Check Answer").assertIsDisplayed()
    }

    @Test
    fun planAndToolsDisplaysBaselineBiasesAndUnitEconomics() {
        val vm = SanctuaryViewModel(app, SavedStateHandle())
        awaitLoaded(vm)
        vm.openMoneyPillar("tools")

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                MoneyPillarWorkspaceOverlay(viewModel = vm, onClose = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Financial Baseline, Self-Understanding & Runway", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Save Essential Burn Baseline").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("Unit Economics Calculator", substring = true))
        composeTestRule.onNodeWithText("Calculate Unit Economics").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun narrow320dpScreenDisplaysAllFourPrimaryDestinationsWithoutClipping() {
        val vm = SanctuaryViewModel(app, SavedStateHandle())
        awaitLoaded(vm)
        vm.openMoneyPillar("overview")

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
        val vm = SanctuaryViewModel(app, SavedStateHandle())
        awaitLoaded(vm)
        vm.openMoneyPillar("overview")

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
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Lessons").assertIsDisplayed()
        composeTestRule.onNodeWithText("Programmes").assertIsDisplayed()
        composeTestRule.onNodeWithText("Plan & Tools").assertIsDisplayed()
    }
}
