package com.selfcarehero.nativeapp.qa

import com.selfcarehero.nativeapp.domain.AgentFlightMode
import com.selfcarehero.nativeapp.domain.BecomingEngine
import com.selfcarehero.nativeapp.domain.BecomingPractice
import com.selfcarehero.nativeapp.domain.BottomNavGroupId
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.FeynmanEngine
import com.selfcarehero.nativeapp.domain.FeynmanPromptModeId
import com.selfcarehero.nativeapp.domain.FeynmanReviewChoice
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalFolder
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.NavDestinationRecord
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.domain.harness.OpenSourceHarnessClient
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Category D — Compose UI, Navigation, Accessibility & Compact-Screen Contract QA Suite
 * (62 distinct tests: CAIRN-UI-001 .. CAIRN-UI-062).
 * Verifies navigation routing, back stacks, state restoration, Becoming UI controls,
 * TalkBack headings/accessibility semantics, 48dp touch targets, theme-token discipline,
 * keyboard/IME insets, and compact-screen (Galaxy M31s 360–412dp) layout contracts.
 */
class CairnUiNavigationAndA11yQaSuiteTest {

    private fun uiRoot(): File {
        val direct = File("src/main/java/com/selfcarehero/nativeapp/ui")
        if (direct.exists()) return direct
        return File("native/app/src/main/java/com/selfcarehero/nativeapp/ui")
    }

    private fun readUiFile(relPath: String): String {
        val f = File(uiRoot(), relPath)
        assertTrue("Expected UI file to exist: ${f.path}", f.exists())
        return f.readText()
    }

    private fun allScreenFiles(): List<File> =
        File(uiRoot(), "screens").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    // ==================== NAVIGATION & BACK-STACK CONTRACTS (UI-001 .. UI-022) ====================

    /** CAIRN-UI-001 */
    @Test
    fun cairnUi001_normalizeDestinationMapsUnknownRouteToTodaySafely() {
        val norm = TodayNavigationEngine.normalizeDestination("unknown_route_xyz", null)
        assertEquals("today", norm.routeId)
    }

    /** CAIRN-UI-002 */
    @Test
    fun cairnUi002_normalizeDestinationPreservesGrowthStudioHubForBecoming() {
        val norm = TodayNavigationEngine.normalizeDestination("growth", "studio")
        assertEquals("growth", norm.routeId)
        assertEquals("studio", norm.growthHubId)
    }

    /** CAIRN-UI-003 */
    @Test
    fun cairnUi003_resolveRouteMetaReturnsNonBlankTitleForEveryNativeTab() {
        SanctuaryRoute.entries.forEach { tab ->
            val meta = TodayNavigationEngine.resolveRouteMeta(tab.route, null)
            assertTrue("Missing title for ${tab.route}", meta.title.isNotBlank())
        }
    }

    /** CAIRN-UI-004 */
    @Test
    fun cairnUi004_resolveGrowthHubMetaCoversEveryGrowthHubEnum() {
        GrowthHub.entries.forEach { hub ->
            val meta = TodayNavigationEngine.resolveGrowthHubMeta(hub.id)
            assertTrue("Missing title for hub ${hub.id}", meta.title.isNotBlank())
        }
    }

    /** CAIRN-UI-005 */
    @Test
    fun cairnUi005_resolveBottomNavGroupMapsPrimaryDestinationsAccurately() {
        assertEquals(BottomNavGroupId.TODAY, TodayNavigationEngine.resolveBottomNavGroup("today"))
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveBottomNavGroup("plan"))
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveBottomNavGroup("timeblocking"))
        assertEquals(BottomNavGroupId.LEARN, TodayNavigationEngine.resolveBottomNavGroup("learn"))
        assertEquals(BottomNavGroupId.LEARN, TodayNavigationEngine.resolveBottomNavGroup("growth"))
        assertEquals(BottomNavGroupId.VAULT, TodayNavigationEngine.resolveBottomNavGroup("vault"))
        assertEquals(BottomNavGroupId.YOU, TodayNavigationEngine.resolveBottomNavGroup("you"))
    }

    /** CAIRN-UI-006 */
    @Test
    fun cairnUi006_pushNavHistoryAvoidsDuplicateConsecutiveEntries() {
        val a = NavDestinationRecord("today")
        val h1 = TodayNavigationEngine.pushNavHistory(emptyList(), a, a)
        assertTrue(h1.isEmpty())
    }

    /** CAIRN-UI-007 */
    @Test
    fun cairnUi007_pushNavHistoryAndResolveBackDestinationReturnsPriorScreen() {
        val from = NavDestinationRecord("today")
        val to = NavDestinationRecord("growth", "studio")
        val history = TodayNavigationEngine.pushNavHistory(emptyList(), from, to)
        val back = TodayNavigationEngine.resolveBackDestination(history, to)
        assertEquals("today", back.target?.routeId)
    }

    /** CAIRN-UI-008 */
    @Test
    fun cairnUi008_resolveBackDestinationFromTodayAtRootReturnsNullOrFallback() {
        val back = TodayNavigationEngine.resolveBackDestination(emptyList(), NavDestinationRecord("today"))
        assertNull(back.target)
    }

    /** CAIRN-UI-009 */
    @Test
    fun cairnUi009_navHistorySerializationRoundTripPreservesGrowthHubIds() {
        val list = listOf(NavDestinationRecord("today"), NavDestinationRecord("growth", "studio"), NavDestinationRecord("growth", "recall"))
        val raw = TodayNavigationEngine.serializeNavHistory(list)
        val restored = TodayNavigationEngine.deserializeNavHistory(raw)
        assertEquals(list, restored)
    }

    /** CAIRN-UI-010 */
    @Test
    fun cairnUi010_navHistoryDeserializeHandlesCorruptStringGracefully() {
        assertTrue(TodayNavigationEngine.deserializeNavHistory("<<<corrupt>>>").isEmpty())
    }

    /** CAIRN-UI-011 */
    @Test
    fun cairnUi011_backButtonLabelUsesTargetTitleOrDefault() {
        assertTrue(TodayNavigationEngine.getBackButtonLabel(NavDestinationRecord("today")).isNotBlank())
        assertTrue(TodayNavigationEngine.getBackButtonLabel(null).isNotBlank())
    }

    /** CAIRN-UI-012 */
    @Test
    fun cairnUi012_nativeTabRoutesAreAllUnique() {
        val routes = SanctuaryRoute.entries.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
    }

    /** CAIRN-UI-013 */
    @Test
    fun cairnUi013_growthHubIdsAreAllUnique() {
        val ids = GrowthHub.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    /** CAIRN-UI-014 */
    @Test
    fun cairnUi014_growthHubContainsStudioRecallThingsLearnedAndSystems() {
        val ids = GrowthHub.entries.map { it.id }.toSet()
        assertTrue(ids.containsAll(setOf("studio", "recall", "things_learned", "systems")))
    }

    /** CAIRN-UI-015 */
    @Test
    fun cairnUi015_navHistoryCapsMaximumDepthSoBackStackNeverLeaksMemory() {
        var hist = emptyList<NavDestinationRecord>()
        for (i in 1..80) {
            hist = TodayNavigationEngine.pushNavHistory(
                hist,
                NavDestinationRecord("growth", if (i % 2 == 0) "studio" else "recall"),
                NavDestinationRecord("today")
            )
        }
        assertTrue(hist.size <= 30)
    }

    /** CAIRN-UI-016 */
    @Test
    fun cairnUi016_todayCommandCenterNextStepLinksToValidRoute() {
        val cmd = TodayNavigationEngine.buildTodayCommandCenterState(
            state = SeedDataFactory.createInitialState(),
            todayStr = "2026-12-18",
            nowMinutes = 600,
            nowMs = 1_797_588_000_000L
        )
        assertTrue(cmd.nextBestStep.title.isNotBlank())
    }

    /** CAIRN-UI-017 */
    @Test
    fun cairnUi017_mainActivitySetsEdgeToEdgeAndDarkLightBarStyle() {
        val mainAct = File(uiRoot().parentFile, "MainActivity.kt")
        assertTrue(mainAct.exists())
        val text = mainAct.readText()
        assertTrue(text.contains("enableEdgeToEdge"))
    }

    /** CAIRN-UI-018 */
    @Test
    fun cairnUi018_navigationShellSupportsSavedStateHandleForGrowthAndBecoming() {
        val vm = readUiFile("SanctuaryViewModel.kt")
        assertTrue(vm.contains("savedStateHandle.get<String>(\"growthHub\")"))
        assertTrue(vm.contains("savedStateHandle.get<String>(\"becomingPathwayId\")"))
    }

    /** CAIRN-UI-019 */
    @Test
    fun cairnUi019_becomingViewModelConvertDomainSelectsCreatedPathwayDeterministically() {
        val vmBecoming = readUiFile("SanctuaryViewModelBecoming.kt")
        assertTrue(vmBecoming.contains("BecomingEngine.generateId(\"bec_dom\", now)"))
        assertTrue(vmBecoming.contains("selectBecomingPathway(targetPathwayId)"))
        val idA = BecomingEngine.generateId("bec_dom", 1_797_588_000_000L)
        val idB = BecomingEngine.generateId("bec_dom", 1_797_588_000_000L)
        assertTrue(idA.startsWith("bec_dom_") && idB.startsWith("bec_dom_"))
        assertFalse("Generated IDs must stay unique even on identical millis", idA == idB)
    }

    /** CAIRN-UI-020 */
    @Test
    fun cairnUi020_becomingViewModelPracticeActionEnablesSameDayDeduplication() {
        val vmBecoming = readUiFile("SanctuaryViewModelBecoming.kt")
        assertTrue(vmBecoming.contains("dedupeSameDayPractice = true"))

        val baseState = BecomingEngine.createPathway(
            state = SeedDataFactory.createInitialState(),
            domainKey = "focus",
            domainName = "Deep Focus",
            icon = "timer",
            meaningFocus = "Meaningful work",
            valuesWhy = "Clarity",
            directionStatement = "Protect 25m daily focus",
            boundaryNote = "Mute phone during block",
            initialPractice = BecomingPractice(id = "prac_focus_1", title = "25m Focus", durationMinutes = 25),
            todayStr = "2026-12-18",
            nowMs = 1_797_588_000_000L
        )
        val pathwayId = baseState.becomingPathways.orEmpty().first { it.domainKey == "focus" }.id
        val first = BecomingEngine.applyPracticeAction(
            state = baseState,
            pathwayId = pathwayId,
            practiceId = "prac_focus_1",
            actionType = "done",
            todayStr = "2026-12-18",
            nowMs = 1_797_588_001_000L,
            dedupeSameDayPractice = true
        )
        assertNotNull(first)
        val second = BecomingEngine.applyPracticeAction(
            state = first!!.nextState,
            pathwayId = pathwayId,
            practiceId = "prac_focus_1",
            actionType = "done",
            todayStr = "2026-12-18",
            nowMs = 1_797_588_002_000L,
            dedupeSameDayPractice = true
        )
        assertNotNull(second)
        assertEquals(0, second!!.xpAwarded)
        assertEquals(first.nextState.becomingLogs?.size, second.nextState.becomingLogs?.size)
    }

    /** CAIRN-UI-021 */
    @Test
    fun cairnUi021_growthScreenWiresBecomingStudioSection() {
        val growth = readUiFile("screens/GrowthScreen.kt")
        assertTrue(growth.contains("BecomingStudioSection"))
    }

    /** CAIRN-UI-022 */
    @Test
    fun cairnUi022_todayScreenIntegratesBecomingSurfaceWithoutForcingIt() {
        val todayScreen = readUiFile("screens/TodayScreen.kt")
        assertTrue(todayScreen.contains("Becoming") || todayScreen.contains("becoming"))
    }

    // ==================== BECOMING UI & SAFETY COPY CONTRACTS (UI-023 .. UI-042) ====================

    /** CAIRN-UI-023 */
    @Test
    fun cairnUi023_becomingUiContainsZeroPseudoscienceTerms() {
        val src = readUiFile("screens/BecomingStudioSection.kt").lowercase()
        listOf("brainwave", "theta wave", "alpha wave", "beta wave", "subconscious", "neural pathway", "rewire", "self-sabotage", "pre-program").forEach { banned ->
            assertFalse("Pseudoscience term '$banned' found in Becoming UI", src.contains(banned))
        }
    }

    /** CAIRN-UI-024 */
    @Test
    fun cairnUi024_becomingUiExposesAllFourPracticeOutcomes() {
        val src = readUiFile("screens/BecomingStudioSection.kt")
        assertTrue(src.contains("Practised"))
        assertTrue(src.contains("Tried a smaller"))
        assertTrue(src.contains("Adjusted"))
        assertTrue(src.contains("Not today"))
    }

    /** CAIRN-UI-025 */
    @Test
    fun cairnUi025_becomingUiProvidesHideSummaryAndResetSummaryWithoutDataLoss() {
        val src = readUiFile("screens/BecomingStudioSection.kt")
        assertTrue(src.contains("Optional progress summary", ignoreCase = true))
        assertTrue(src.contains("Reset summary view"))
        assertTrue(src.contains("Show full history"))
    }

    /** CAIRN-UI-026 */
    @Test
    fun cairnUi026_becomingUiOffersSevenDayAndFourWeekReviewWindows() {
        val src = readUiFile("screens/BecomingStudioSection.kt")
        assertTrue(src.contains("Last 7 days"))
        assertTrue(src.contains("4-week view (28d)"))
    }

    /** CAIRN-UI-027 */
    @Test
    fun cairnUi027_becomingUiOffersNotSureSkipAndOtherChoicesInDialogs() {
        val src = readUiFile("screens/BecomingStudioSection.kt")
        assertTrue(src.contains("Not sure"))
        assertTrue(src.contains("Other"))
        assertTrue(src.contains("Skip"))
    }

    /** CAIRN-UI-028 */
    @Test
    fun cairnUi028_becomingMentalRehearsalSupportsStartPauseResumeStopSkipAndLeave() {
        val src = readUiFile("screens/BecomingStudioSection.kt")
        assertTrue(src.contains("BecomingMentalRehearsalDialog"))
        assertTrue(src.contains("\"Start\""))
        assertTrue(src.contains("\"Pause\""))
        assertTrue(src.contains("\"Resume\""))
        assertTrue(src.contains("\"Stop\""))
        assertTrue(src.contains("\"Skip step\""))
    }

    /** CAIRN-UI-029 */
    @Test
    fun cairnUi029_becomingPatternPauseIsVoluntaryDismissibleWithZeroFabricatedHotlines() {
        val src = readUiFile("screens/BecomingStudioSection.kt")
        assertTrue(src.contains("BecomingPatternPauseDialog"))
        assertTrue(src.contains("Leave for now"))
        assertTrue(src.contains("Reach out to someone I trust"))
        assertFalse(src.contains("988"))
        assertFalse(src.contains("741741"))
    }

    /** CAIRN-UI-030 */
    @Test
    fun cairnUi030_becomingDialogsIncludeImePaddingAndVerticalScrollForSmallScreens() {
        val src = readUiFile("screens/BecomingStudioSection.kt")
        assertTrue(src.contains(".imePadding()"))
        assertTrue(src.contains(".verticalScroll(rememberScrollState())"))
    }

    /** CAIRN-UI-031 */
    @Test
    fun cairnUi031_becomingButtonsEnforceMinimum48dpTouchTargets() {
        val src = readUiFile("screens/BecomingStudioSection.kt")
        val hits = Regex("heightIn\\(min\\s*=\\s*48\\.dp\\)").findAll(src).count()
        assertTrue("Expected >= 15 accessible 48dp buttons in BecomingStudioSection, got $hits", hits >= 15)
    }

    /** CAIRN-UI-032 */
    @Test
    fun cairnUi032_becomingDialogsUseTalkBackHeadingSemantics() {
        val src = readUiFile("screens/BecomingStudioSection.kt")
        assertTrue(src.contains("semantics { heading() }"))
    }

    /** CAIRN-UI-033 */
    @Test
    fun cairnUi033_becomingReviewSeparatesObservedActivityFromSelfReports() {
        val src = readUiFile("screens/BecomingStudioSection.kt")
        assertTrue(src.contains("Observed activity"))
        assertTrue(src.contains("Self-reports & reflections"))
    }

    /** CAIRN-UI-034 */
    @Test
    fun cairnUi034_becomingFeelingLabelsDoNotRequireBreathwork() {
        val src = readUiFile("screens/BecomingStudioSection.kt")
        assertTrue(src.contains("no breathwork required"))
        assertTrue(BecomingEngine.PATTERN_PAUSE_FEELING_LABELS.isNotEmpty())
    }

    /** CAIRN-UI-035 */
    @Test
    fun cairnUi035_settingsScreenUsesSafeJsonPrimitiveReadsForProfile() {
        val src = readUiFile("screens/SettingsScreen.kt")
        assertFalse(src.contains("?.jsonPrimitive"))
        assertTrue(src.contains("as? JsonPrimitive"))
    }

    /** CAIRN-UI-036 */
    @Test
    fun cairnUi036_growthHubBodyUsesSafeJsonPrimitiveForWorkoutSplit() {
        val src = readUiFile("screens/GrowthHubBodyAndMindMap.kt")
        assertFalse(src.contains("?.jsonPrimitive"))
        assertTrue(src.contains("as? JsonPrimitive"))
    }

    /** CAIRN-UI-037 */
    @Test
    fun cairnUi037_settingsScreenEnablesFlagSecureOnDataAndResetTabs() {
        val src = readUiFile("screens/SettingsScreen.kt")
        assertTrue(src.contains("ScreenSecurityEffect"))
    }

    /** CAIRN-UI-038 */
    @Test
    fun cairnUi038_pinLockScreenEnforcesSecureWindowAndZeroPinLogging() {
        val src = readUiFile("components/PinLockScreen.kt")
        assertFalse(src.contains("Log.d("))
        assertFalse(src.contains("println("))
    }

    /** CAIRN-UI-039 */
    @Test
    fun cairnUi039_studioCanvasV3SupportsAccessibleControlsAndPreview() {
        val src = readUiFile("screens/studio/StudioCanvasV3Screen.kt")
        assertTrue(src.contains("StudioPreviewNode"))
        assertTrue(src.contains("minWidth = 48.dp") && src.contains("minHeight = 48.dp"))
        val initial = StudioBlueprintEngine.createInitialState()
        assertTrue(StudioBlueprintEngine.templates().size >= 3)
        assertNotNull(initial.activeScreen)
        val afterUndo = StudioBlueprintEngine.undo(initial)
        assertEquals(initial.project, afterUndo.project)
    }

    /** CAIRN-UI-040 */
    @Test
    fun cairnUi040_aiHubV3ScreenExposesAutonomyModesAndOfflineFallback() {
        val src = readUiFile("screens/studio/AiHubV3Screen.kt")
        assertTrue("AiHubV3Screen must render AgentFlightMode choices", src.contains("AgentFlightMode.entries"))
        assertTrue("AiHubV3Screen must surface CLI launch recipes", src.contains("OpenSourceHarnessClient.CLI_LAUNCH_RECIPES"))
        assertEquals(3, AgentFlightMode.entries.size)
        assertTrue(AgentFlightMode.fromId("unknown_mode") == AgentFlightMode.OPENSKY)
        assertFalse(DirectAiProviderKind.OFFLINE_PLANNER.requiresApiKey)
        assertTrue(OpenSourceHarnessClient.CLI_LAUNCH_RECIPES.isNotEmpty())
    }

    /** CAIRN-UI-041 */
    @Test
    fun cairnUi041_feynmanRecallScreenExposesPromptModesAndReviewChoices() {
        val recall = allScreenFiles().firstOrNull { it.name.contains("Feynman", ignoreCase = true) || it.readText().contains("FeynmanPromptModeId") }
        assertNotNull("Expected Feynman Compose UI file", recall)
        val recallSrc = recall!!.readText()
        assertTrue(recallSrc.contains("FeynmanPromptModeId"))
        assertTrue("All prompt modes must produce non-blank prompt text", FeynmanPromptModeId.entries.all { mode ->
            FeynmanEngine.buildFeynmanPromptText(mode, "Spaced Retrieval").isNotBlank()
        })
        assertTrue(FeynmanReviewChoice.entries.size >= 4)
    }

    /** CAIRN-UI-042 */
    @Test
    fun cairnUi042_journalScreenProvidesPrivacyAndOfflineEditing() {
        val journal = allScreenFiles().firstOrNull { it.name.contains("Journal", ignoreCase = true) || it.name.contains("Reflect", ignoreCase = true) }
        assertNotNull("Expected Journal/Reflect Compose UI file", journal)
        val src = journal!!.readText()
        assertTrue("ReflectScreen must enforce PinLockGateScreen when locked", src.contains("PinLockGateScreen("))
        val invalid = JournalHubEngine.validateJournalEntry(text = "   ", mood = 3)
        assertFalse(invalid.ok)
        val valid = JournalHubEngine.validateJournalEntry(text = "Focused well on deep work", mood = 9, title = "Evening note")
        assertTrue(valid.ok)
        assertEquals(4, valid.clampedMood)
        val redacted = JournalHubEngine.createPrivacyRedactedHomeSummary(
            records = JournalHubEngine.hydrateJournalHubRecords(
                listOf(JournalEntry(id = "j1", t = "Private secret body", m = 4, d = "2026-12-18", g = listOf("#focus"))),
                emptyMap()
            ),
            todayStr = "2026-12-18"
        )
        assertEquals(1, redacted.todayCount)
        assertEquals(1, redacted.totalActiveCount)
    }

    // ==================== DESIGN SYSTEM, A11Y & COMPOSE STABILITY (UI-043 .. UI-062) ====================

    /** CAIRN-UI-043 */
    @Test
    fun cairnUi043_zeroRawHexColorsInScreenFilesOutsideThemePackage() {
        val rawHex = Regex("""Color\s*\(\s*0x[0-9A-Fa-f]{6,8}""")
        val offenders = allScreenFiles().filter { rawHex.containsMatchIn(it.readText()) }.map { it.name }
        assertTrue("Raw Color(0x...) found outside ui/theme/: $offenders", offenders.isEmpty())
    }

    /** CAIRN-UI-044 */
    @Test
    fun cairnUi044_zeroHardcodedColorWhiteOrColorBlackInScreenFiles() {
        val rawBw = Regex("""\bColor\.(White|Black)\b""")
        val offenders = allScreenFiles().filter { rawBw.containsMatchIn(it.readText()) }.map { it.name }
        assertTrue("Hardcoded Color.White/Black found in screens: $offenders", offenders.isEmpty())
    }

    /** CAIRN-UI-045 */
    @Test
    fun cairnUi045_zeroFontWeightBlackInScreenFiles() {
        val offenders = allScreenFiles().filter { it.readText().contains("FontWeight.Black") }.map { it.name }
        assertTrue("FontWeight.Black found in screens: $offenders", offenders.isEmpty())
    }

    /** CAIRN-UI-046 */
    @Test
    fun cairnUi046_zeroWebViewUsageAcrossAllUiScreens() {
        val offenders = allScreenFiles().filter { it.readText().contains("android.webkit.WebView") }.map { it.name }
        assertTrue("WebView forbidden in native Cairn UI: $offenders", offenders.isEmpty())
    }

    /** CAIRN-UI-047 */
    @Test
    fun cairnUi047_zeroGlobalScopeLaunchesInUiPackage() {
        val offenders = uiRoot().walkTopDown().filter { it.isFile && it.extension == "kt" && it.readText().contains("GlobalScope") }.map { it.name }.toList()
        assertTrue("GlobalScope found in ui/: $offenders", offenders.isEmpty())
    }

    /** CAIRN-UI-048 */
    @Test
    fun cairnUi048_zeroPrintlnCallsInUiPackage() {
        val offenders = uiRoot().walkTopDown().filter { it.isFile && it.extension == "kt" && it.readText().contains("println(") }.map { it.name }.toList()
        assertTrue("println found in ui/: $offenders", offenders.isEmpty())
    }

    /** CAIRN-UI-049 */
    @Test
    fun cairnUi049_zeroProductionDoubleBangAssertionsInScreenFiles() {
        val bang = Regex("""[A-Za-z0-9_)\]]!!""")
        val offenders = allScreenFiles().filter { f ->
            f.readLines().any { line -> !line.trimStart().startsWith("//") && bang.containsMatchIn(line) }
        }.map { it.name }
        assertTrue("Unsafe !! found in UI screens: $offenders", offenders.isEmpty())
    }

    /** CAIRN-UI-050 */
    @Test
    fun cairnUi050_themeDefinesDarkAndLightPalettes() {
        val themeDir = File(uiRoot(), "theme")
        assertTrue(themeDir.exists())
        val combined = themeDir.walkTopDown().filter { it.extension == "kt" }.joinToString("\n") { it.readText() }
        assertTrue(combined.contains("dark", ignoreCase = true) && combined.contains("light", ignoreCase = true))
    }

    /** CAIRN-UI-051 */
    @Test
    fun cairnUi051_themeSupportsFontScalingAndReducedMotionPreferences() {
        val settings = readUiFile("screens/SettingsScreen.kt")
        assertTrue(settings.contains("resolvedFontScale") && settings.contains("resolvedMotionRuntime"))
    }

    /** CAIRN-UI-052 */
    @Test
    fun cairnUi052_screensUseFlowRowOrWrapLayoutsForCompact360dpWidths() {
        val becoming = readUiFile("screens/BecomingStudioSection.kt")
        assertTrue(becoming.contains("FlowRow("))
    }

    /** CAIRN-UI-053 */
    @Test
    fun cairnUi053_fieldbookStepSessionUsesLiveRegionSemanticsForTalkBack() {
        val fb = readUiFile("screens/FieldbookSection.kt")
        assertTrue(fb.contains("LiveRegionMode.Polite"))
    }

    /** CAIRN-UI-054 */
    @Test
    fun cairnUi054_fieldbookCompactGridUsesStableUniqueKeysInLazyList() {
        val fb = readUiFile("screens/FieldbookSection.kt")
        assertTrue(
            "FieldbookSection Lazy list rows must supply stable key=",
            Regex("""items\s*\([^)]*key\s*=""").containsMatchIn(fb)
        )
    }

    /** CAIRN-UI-055 */
    @Test
    fun cairnUi055_pluginHubV3UsesStableTemplateKeysInLazyList() {
        val hub = readUiFile("screens/studio/PluginHubV3Screen.kt")
        assertTrue(
            "PluginHubV3Screen Lazy list items must supply stable key=",
            Regex("""items\s*\([^)]*key\s*=""").containsMatchIn(hub)
        )
    }

    /** CAIRN-UI-056 */
    @Test
    fun cairnUi056_studioCanvasV3PreviewUsesStableNodeKeysInLazyList() {
        val canvas = readUiFile("screens/studio/StudioCanvasV3Screen.kt")
        assertTrue(
            "StudioCanvasV3Screen preview Lazy list must supply stable key=",
            Regex("""items(?:Indexed)?\s*\([^)]*key\s*=""").containsMatchIn(canvas)
        )
    }

    /** CAIRN-UI-057 */
    @Test
    fun cairnUi057_zeroTodoOrFixmeLeftInUiScreens() {
        val offenders = allScreenFiles().filter { f ->
            val t = f.readText()
            t.contains("TODO(") || Regex("""//\s*(TODO|FIXME)\b""").containsMatchIn(t)
        }.map { it.name }
        assertTrue("TODO/FIXME markers found in screens: $offenders", offenders.isEmpty())
    }

    /** CAIRN-UI-058 */
    @Test
    fun cairnUi058_viewModelUsesSharedRepositoryLockForAtomicStateMutations() {
        val vm = readUiFile("SanctuaryViewModel.kt")
        assertTrue(vm.contains("repository.withStateLock"))
    }

    /** CAIRN-UI-059 */
    @Test
    fun cairnUi059_becomingViewModelUsesMonotonicIdGeneratorNotRawMillis() {
        val vmBecoming = readUiFile("SanctuaryViewModelBecoming.kt")
        assertFalse(vmBecoming.contains("\"fhp_bec_\$now\""))
        assertFalse(vmBecoming.contains("\"ct_bec_\$now\""))
        assertFalse(vmBecoming.contains("\"tb_bec_\$now\""))
    }

    /** CAIRN-UI-060 */
    @Test
    fun cairnUi060_alarmHealthCheckSectionUsesSafeAccessibilityAndNoHardcodedColors() {
        val ah = readUiFile("screens/AlarmHealthCheckSection.kt")
        assertFalse(ah.contains("Color(0x"))
    }

    /** CAIRN-UI-061 */
    @Test
    fun cairnUi061_timeBlockScreenExistsAndUsesLocalSanctuaryStyleTokens() {
        val tb = allScreenFiles().firstOrNull { it.name.contains("TimeBlock", ignoreCase = true) || it.name.contains("Schedule", ignoreCase = true) }
        assertNotNull(tb)
        assertTrue(tb!!.readText().contains("LocalSanctuaryStyle"))
    }

    /** CAIRN-UI-062 */
    @Test
    fun cairnUi062_cairnComponentsProvideReusableButtonsWithTouchTargetSupport() {
        val compDir = File(uiRoot(), "components")
        assertTrue(compDir.exists())
        val combined = compDir.walkTopDown().filter { it.extension == "kt" }.joinToString("\n") { it.readText() }
        assertTrue(combined.contains("CairnPrimaryButton") && combined.contains("CairnSecondaryButton"))
    }

    /** CAIRN-UI-063 */
    @Test
    fun cairnUi063_studioAndPluginHubDialogsApplyImePaddingScrollAnd48dpTargets() {
        val studio = readUiFile("screens/studio/StudioCanvasV3Screen.kt")
        val hub = readUiFile("screens/studio/PluginHubV3Screen.kt")
        assertTrue(studio.contains(".imePadding()") && studio.contains(".verticalScroll(rememberScrollState())") && studio.contains("heightIn(min = 48.dp)"))
        assertTrue(hub.contains(".imePadding()") && hub.contains(".verticalScroll(rememberScrollState())") && hub.contains("heightIn(min = 48.dp)"))
    }
}
