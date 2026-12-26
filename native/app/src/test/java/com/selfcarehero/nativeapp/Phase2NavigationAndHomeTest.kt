package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.BottomNavGroupId
import com.selfcarehero.nativeapp.domain.NavDestinationRecord
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Phase2NavigationAndHomeTest {

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(File("native/app"), File("."), File("app"), File("../app"))
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory")
    }

    private fun readMainSource(rel: String): String {
        val file = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/$rel")
        assertTrue("Missing source file: $rel", file.exists())
        return file.readText()
    }

    @Test
    fun bottomBarUsesFivePrimaryEnvironmentsAndPreservesRouteMapping() {
        val chrome = readMainSource("ui/components/AppShellChrome.kt")

        assertTrue(chrome.contains("""label = "Today""""))
        assertTrue(chrome.contains("""label = "Plan""""))
        assertTrue(chrome.contains("""label = "Learn""""))
        assertTrue(chrome.contains("""label = "Vault""""))
        assertTrue(chrome.contains("""label = "You""""))
        assertTrue(chrome.contains("""contentDescription = "Quick Add""""))
        assertTrue(chrome.contains("CairnEditorialDivider()"))
        assertFalse(chrome.contains("""label = "Time Block""""))
        assertFalse(chrome.contains("""label = "Systems""""))

        assertEquals(BottomNavGroupId.TODAY, TodayNavigationEngine.resolveBottomNavGroup("today"))
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveBottomNavGroup("plan"))
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveBottomNavGroup("timeblocking"))
        assertEquals(BottomNavGroupId.PLAN, TodayNavigationEngine.resolveBottomNavGroup("timeblock"))
        assertEquals(BottomNavGroupId.LEARN, TodayNavigationEngine.resolveBottomNavGroup("learn"))
        assertEquals(BottomNavGroupId.VAULT, TodayNavigationEngine.resolveBottomNavGroup("vault"))
        assertEquals(BottomNavGroupId.YOU, TodayNavigationEngine.resolveBottomNavGroup("reflect"))
        assertEquals(BottomNavGroupId.YOU, TodayNavigationEngine.resolveBottomNavGroup("you"))
        assertEquals(BottomNavGroupId.YOU, TodayNavigationEngine.resolveBottomNavGroup("insights"))
        assertEquals(BottomNavGroupId.TODAY, TodayNavigationEngine.resolveBottomNavGroup("urge"))
        assertNull(TodayNavigationEngine.resolveBottomNavGroup("settings"))
        assertNull(TodayNavigationEngine.resolveBottomNavGroup("reminders"))
    }

    @Test
    fun quickAddCoversAllNineContextualTypesUsingExistingViewModelStore() {
        val modals = readMainSource("ui/components/GlobalModals.kt")
        val vm = readMainSource("ui/SanctuaryViewModel.kt")

        listOf(
            """"task" to "Task"""",
            """"timeblock" to "Time Block"""",
            """"goal" to "Goal"""",
            """"habit" to "Habit"""",
            """"skill" to "Skill"""",
            """"learning" to "Learning"""",
            """"journal" to "Journal"""",
            """"experience" to "Experience"""",
            """"reminder" to "Reminder""""
        ).forEach { entry ->
            assertTrue("UniversalQuickAddDialog missing $entry", modals.contains(entry))
        }

        listOf(
            """"learning" ->""",
            """"journal" ->""",
            """"experience" ->""",
            """"reminder" ->""",
            "rescheduleAlarms = kind == \"timeblock\" || kind == \"reminder\""
        ).forEach { branch ->
            assertTrue("submitQuickAdd missing $branch", vm.contains(branch))
        }

        assertFalse("GlobalModals must not use CairnSectionKicker", modals.contains("CairnSectionKicker"))
    }

    @Test
    fun todayScreenUsesPhase1EditorialPrimitivesAndPreservesContracts() {
        val today = readMainSource("ui/screens/TodayScreen.kt")
        val todayModals = readMainSource("ui/screens/TodayModals.kt")
        val designKit = readMainSource("ui/components/CairnDesignKit.kt")

        listOf(
            "CairnEditorialDivider()",
            "CairnTimelineBlockSurface(",
            "CairnStatusDot(",
            "CairnProgressTrack(",
            "CairnListRow(",
            "CairnEmptyState(",
            "viewModel.setBreathPacerOpen(true)",
            "BoundFederatedPluginSearchSection("
        ).forEach { token ->
            assertTrue("TodayScreen missing $token", today.contains(token))
        }

        assertFalse("TodayScreen must not render BreathPacerDialog inline", today.contains("BreathPacerDialog("))
        assertFalse("TodayScreen must not use raw Canvas", today.contains("Canvas("))
        assertFalse("TodayScreen must not use CairnSectionKicker", today.contains("CairnSectionKicker"))
        assertFalse("TodayModals must not use CairnSectionKicker", todayModals.contains("CairnSectionKicker"))
        assertFalse("TodayScreen must not contain raw colors", Regex("""\bColor\.(White|Black)\b|Color\(0x""").containsMatchIn(today))
        assertFalse("TodayScreen must not contain FontWeight.Black", today.contains("FontWeight.Black"))

        assertTrue(
            "CairnTimelineBlockSurface accent rail must stretch full block height",
            designKit.contains("IntrinsicSize.Min") && designKit.contains("fillMaxHeight()")
        )
    }

    @Test
    fun allFifteenRoutesAndAppShortcutsRemainIntact() {
        val vm = readMainSource("ui/SanctuaryViewModel.kt")
        val appDir = resolveNativeAppDir()
        val shortcuts = File(appDir, "src/main/res/xml/shortcuts.xml").readText()
        val manifest = File(appDir, "src/main/AndroidManifest.xml").readText()

        listOf(
            "TODAY(", "PLAN(", "TIME_BLOCK(", "LEARN(", "VAULT(", "YOU(",
            "GROWTH(", "INSIGHTS(", "REFLECT(", "URGE(", "REMINDERS(", "SETTINGS(",
            "PLUGINS(", "PLUGIN_DETAIL(", "PLUGIN_EDITOR("
        ).forEach { route ->
            assertTrue("SanctuaryRoute missing $route", vm.contains(route))
        }
        assertFalse("Obsolete AI_HUB route must remain removed", vm.contains("AI_HUB("))
        assertTrue("shortcuts.xml must preserve 4 shortcuts", Regex("<shortcut\\s").findAll(shortcuts).count() == 4)
        assertTrue(
            "AndroidManifest must preserve cairn://auth/callback deep link",
            manifest.contains("""android:scheme="cairn"""") &&
                manifest.contains("""android:host="auth"""") &&
                manifest.contains("""android:pathPrefix="/callback"""")
        )
    }

    @Test
    fun vaultIsCanonicalRootDestinationRenderedByVaultHubWithoutLearnAlias() {
        val normalized = TodayNavigationEngine.normalizeDestination("vault")
        assertEquals("vault", normalized.routeId)
        assertNull(normalized.growthHubId)

        val meta = TodayNavigationEngine.resolveRouteMeta("vault")
        assertEquals("Vault", meta.title)
        assertEquals("Inbox, notes, resources & playbooks", meta.subtitle)
        assertEquals(BottomNavGroupId.VAULT, meta.navGroup)
        assertEquals(NavDestinationRecord("today"), meta.fallbackBack)
        assertEquals(BottomNavGroupId.VAULT, TodayNavigationEngine.resolveBottomNavGroup("vault"))

        val back = TodayNavigationEngine.resolveBackDestination(emptyList(), normalized)
        assertFalse(back.shouldExitApp)
        assertEquals(NavDestinationRecord("today"), back.target)
        assertEquals("Back to Home", TodayNavigationEngine.getBackButtonLabel(back.target))

        val main = readMainSource("MainActivity.kt")
        assertTrue("MainActivity must register Vault route", main.contains("composable(SanctuaryRoute.VAULT.route)"))
        assertTrue("MainActivity must render VaultHubScreen for Vault route", main.contains("VaultHubScreen("))
    }

    @Test
    fun homeTabsAndAgendaActionsAndMidnightRefreshAreWired() {
        val today = readMainSource("ui/screens/TodayScreen.kt")
        val timeBlock = readMainSource("ui/screens/TimeBlockingScreen.kt")

        // D-10: All 4 tabs exist and are explicitly rendered with saved active tab state
        listOf("NOW", "AGENDA", "PULSE", "HUBS").forEach { tab ->
            assertTrue("TodayHomeTab missing $tab", today.contains(tab))
            assertTrue(
                "TodayScreen missing rendering branch for TodayHomeTab.$tab",
                today.contains("activeHomeTab == TodayHomeTab.$tab")
            )
        }
        listOf("\"Now\"", "\"Agenda\"", "\"Pulse\"", "\"Hubs\"").forEach { label ->
            assertTrue("TodayScreen segment bar missing $label", today.contains(label))
        }
        assertTrue(today.contains("rememberSaveable { mutableStateOf(TodayHomeTab.NOW.name) }"))

        // D-10: Agenda actions, quick add, and empty states remain intact
        listOf(
            "viewModel.startTimeBlock(",
            "viewModel.pauseTimeBlock(",
            "viewModel.resumeTimeBlock(",
            "viewModel.toggleCompleteTimeBlock(",
            "viewModel.rescheduleTimeBlock(",
            "viewModel.openFocusSession(",
            "showQuickAddModal = true",
            "An open day"
        ).forEach { token ->
            assertTrue("TodayScreen Agenda missing $token", today.contains(token))
        }

        // Midnight rollover refresh inside 30s tickers
        assertTrue("TodayScreen must refresh today across midnight", today.contains("val freshToday = DateTimeUtils.todayStr()"))
        assertTrue("TimeBlockingScreen must refresh today across midnight", timeBlock.contains("val freshToday = DateTimeUtils.todayStr()"))
    }

    @Test
    fun reflectAndInsightsResolveToDistinctBottomGroupsAndPluginDeepLinksSanitizeSafely() {
        val chrome = readMainSource("ui/components/AppShellChrome.kt")
        val learnTabBlock = chrome.substringAfter("""label = "Learn"""")
            .substringBefore("modifier = Modifier.weight(1f)")
        assertTrue("Learn bottom tab must navigate to SanctuaryRoute.LEARN", learnTabBlock.contains("onSelectRoute(SanctuaryRoute.LEARN)"))
        val youTabBlock = chrome.substringAfter("""label = "You"""")
            .substringBefore("modifier = Modifier.weight(1f)")
        assertTrue("You bottom tab must navigate to SanctuaryRoute.YOU", youTabBlock.contains("onSelectRoute(SanctuaryRoute.YOU)"))
        assertTrue("Insights must remain reachable from More menu", chrome.contains("""title = "Insights & Analytics"""") && chrome.contains("onOpenInsights()"))

        val mainActivity = readMainSource("MainActivity.kt")
        assertTrue("MainActivity must wire onOpenInsights to SanctuaryRoute.INSIGHTS", mainActivity.contains("onOpenInsights = { navigateTo(SanctuaryRoute.INSIGHTS) }"))
        assertTrue("MainActivity must defer plugin:// consumption until initial hydration finishes", mainActivity.contains("if (isStateLoading) return@LaunchedEffect"))

        assertEquals("today", CairnDeepLinkSanitizer.sanitizeNavExtra("today"))
        assertEquals("plugins", CairnDeepLinkSanitizer.sanitizeNavExtra("plugins"))
        assertEquals("plugin://study_hub", CairnDeepLinkSanitizer.sanitizeNavExtra("plugin://study_hub"))
        assertEquals("plugin://my.study-workspace/home", CairnDeepLinkSanitizer.sanitizeNavExtra("plugin://my.study-workspace/home"))

        assertNull(CairnDeepLinkSanitizer.sanitizeNavExtra(null))
        assertNull(CairnDeepLinkSanitizer.sanitizeNavExtra(""))
        assertNull(CairnDeepLinkSanitizer.sanitizeNavExtra("plugin://"))
        assertNull(CairnDeepLinkSanitizer.sanitizeNavExtra("plugin://../etc"))
        assertNull(CairnDeepLinkSanitizer.sanitizeNavExtra("plugin://study_hub/a/b"))
        assertNull(CairnDeepLinkSanitizer.sanitizeNavExtra("plugin://study_hub?evil=1"))
        assertNull(CairnDeepLinkSanitizer.sanitizeNavExtra("plugin://study_hub#frag"))
        assertNull(CairnDeepLinkSanitizer.sanitizeNavExtra("plugin://study\nhub"))
        assertNull(CairnDeepLinkSanitizer.sanitizeNavExtra("javascript:alert(1)"))
        assertNull(CairnDeepLinkSanitizer.sanitizeNavExtra("plugin://" + "a".repeat(130)))
    }

    @Test
    fun mainActivityGatesNavigationOnNavGraphReadinessAndDisambiguatesQuickAdd() {
        val mainActivity = readMainSource("MainActivity.kt")
        val today = readMainSource("ui/screens/TodayScreen.kt")
        val chrome = readMainSource("ui/components/AppShellChrome.kt")

        assertTrue(
            "MainActivity must track NavHost readiness before handling navigation effects",
            mainActivity.contains("val isNavGraphReady = backStackEntry != null")
        )
        assertTrue(
            "MainActivity must read live navController.currentDestination when deciding whether to navigate",
            mainActivity.contains("navController.currentDestination != null") &&
                mainActivity.contains("val liveRouteStr = navController.currentDestination?.route")
        )
        assertTrue(
            "MainActivity must pop back cleanly to SanctuaryRoute.TODAY on process-death relaunch",
            mainActivity.contains("navController.popBackStack(SanctuaryRoute.TODAY.route, inclusive = false)")
        )
        assertTrue(
            "TodayScreen inline quick-add button must use a distinct contentDescription",
            today.contains("""contentDescription = "Quick Add Item"""")
        )
        assertFalse(
            "TodayScreen inline button must not collide with the bottom-bar Speed Dial FAB description",
            today.contains("""contentDescription = "Quick Add"""")
        )
        assertTrue(
            "AppShellChrome bottom-bar Speed Dial FAB must retain contentDescription = Quick Add",
            chrome.contains("""contentDescription = "Quick Add"""")
        )
    }
}
