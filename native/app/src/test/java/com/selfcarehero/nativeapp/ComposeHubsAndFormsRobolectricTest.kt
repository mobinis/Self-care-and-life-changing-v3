package com.selfcarehero.nativeapp

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.domain.LifeAtlasEngine
import com.selfcarehero.nativeapp.domain.LifeAtlasViewFilter
import com.selfcarehero.nativeapp.domain.LifeRealm
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.screens.BecomingStudioSection
import com.selfcarehero.nativeapp.ui.screens.FieldbookWorkspaceOverlay
import com.selfcarehero.nativeapp.ui.screens.GrowthScreen
import com.selfcarehero.nativeapp.ui.screens.LifeAtlasContent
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
class ComposeHubsAndFormsRobolectricTest {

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
        AsyncTestAwait.awaitCondition(description = "ViewModel finishes Room hydration") {
            !vm.isStateLoading.value && vm.appState.value.nodes.isNotEmpty()
        }
    }

    @Test
    fun lifeAtlasContentSwitchesSurfacesSearchesAndTriggersCreateCallback() {
        val state = CairnTestFixtures.freshState()
        val summary = LifeAtlasEngine.buildSummary(state, CairnTestFixtures.FIXED_TODAY)
        val catalogMatches = LifeAtlasEngine.searchCatalog("", null, state.lifeAtlasItems.orEmpty())
        var activeSurface by mutableStateOf("ledger")
        var selectedRealm by mutableStateOf<LifeRealm?>(null)
        var selectedView by mutableStateOf(LifeAtlasViewFilter.ALL)
        var searchQuery by mutableStateOf("")
        var openCreateClicks = 0

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    LifeAtlasContent(
                        summary = summary,
                        catalogMatches = catalogMatches,
                        activeSurface = activeSurface,
                        selectedRealm = selectedRealm,
                        selectedView = selectedView,
                        searchQuery = searchQuery,
                        lowEnergyOnly = false,
                        onSurfaceChange = { activeSurface = it },
                        onSelectRealm = { selectedRealm = it },
                        onSelectView = { selectedView = it },
                        onSearchQueryChange = { searchQuery = it },
                        onOpenCreate = { openCreateClicks++ },
                        onOpenWorkspace = {},
                        onQuickLog = {},
                        onInstallBlueprint = {},
                        onInstallStarterPack = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Life Atlas").assertIsDisplayed()
        composeTestRule.onNodeWithText("Catalog (${summary.totalCatalogBlueprints}+)").performClick()
        composeTestRule.waitForIdle()
        assertEquals("catalog", activeSurface)

        composeTestRule.onNodeWithText("Search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Search across 1,000+ trackers, notes, tags or realms")
            .performTextInput("protein")
        composeTestRule.waitForIdle()
        assertEquals("protein", searchQuery)

        composeTestRule.onNodeWithText("Track").performClick()
        assertEquals(1, openCreateClicks)
    }

    @Test
    fun becomingStudioTogglesPromptsAndSwitchesSubTabs() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)

        composeTestRule.setContent {
            val appState by vm.appState.collectAsState()
            SelfCareHeroNativeTheme(isDarkMode = true) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    BecomingStudioSection(
                        appState = appState,
                        viewModel = vm,
                        onNavigate = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Becoming Studio").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pause All Prompts").performClick()
        AsyncTestAwait.awaitCondition(description = "Becoming prompts paused") {
            vm.appState.value.becomingPreferences?.allPromptsPaused == true
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText("All Prompts Paused (Resume)").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("All Prompts Paused (Resume)").performScrollTo().assertIsDisplayed()

        val lazyContainers = composeTestRule.onAllNodes(hasScrollToNodeAction())
        val lazyCount = runCatching { lazyContainers.fetchSemanticsNodes().size }.getOrDefault(0)
        for (idx in 0 until lazyCount) {
            runCatching { lazyContainers[idx].performScrollToNode(hasText("Sources")) }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Sources").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText("Evidence & scope transparency").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Evidence & scope transparency").performScrollTo().assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Neuroplasticity", substring = true).onFirst().performScrollTo().assertIsDisplayed()
    }

    @Test
    fun fieldbookOverlayInitializesFiltersAndOpensStarterGuide() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                FieldbookWorkspaceOverlay(
                    viewModel = vm,
                    onNavigate = {}
                )
            }
        }

        AsyncTestAwait.awaitCondition(description = "Fieldbook starter guides initialized") {
            vm.appState.value.fieldbookGuides.orEmpty().isNotEmpty()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Fieldbook").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Fieldbook layout and display options").assertIsDisplayed()

        val firstGuideTitle = vm.appState.value.fieldbookGuides.orEmpty().first().title
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasText(firstGuideTitle, substring = true))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(firstGuideTitle, substring = true).performClick()
        AsyncTestAwait.awaitCondition(description = "Fieldbook guide opens") {
            vm.activeFieldbookGuideId.value != null
        }
        assertTrue(vm.activeFieldbookGuideId.value != null)
    }

    @Test
    fun growthLibrarySwitchesToCoursesFilterWithoutCrash() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)
        vm.selectGrowthHub(GrowthHub.LIBRARY)

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                GrowthScreen(viewModel = vm)
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasText("Search courses, lessons, books, or videos"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Courses").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Search courses, lessons, books, or videos").assertIsDisplayed()
    }
}
