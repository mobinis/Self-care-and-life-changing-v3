package com.selfcarehero.nativeapp

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WholeAppPolishContractTest {

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(
            File("native/app"),
            File("."),
            File("app"),
            File("../app")
        )
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory from working dir=${File("").absolutePath}")
    }

    private fun readSource(relativePath: String): String {
        val file = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/$relativePath")
        assertTrue("Expected source file to exist: $relativePath", file.exists())
        return file.readText()
    }

    @Test
    fun noRawHardcodedWhiteBlackHexOrBlackWeightOutsideTheme() {
        val ktRoot = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp")
        val offending = mutableListOf<String>()

        ktRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filterNot { it.relativeTo(ktRoot).invariantSeparatorsPath.startsWith("ui/theme/") }
            .forEach { file ->
                val rel = file.relativeTo(ktRoot).invariantSeparatorsPath
                val text = file.readText()
                if (text.contains("Color.White")) offending += "$rel:Color.White"
                if (text.contains("Color.Black")) offending += "$rel:Color.Black"
                if (text.contains("Color(0x")) offending += "$rel:Color(0x"
                if (text.contains("FontWeight.Black")) offending += "$rel:FontWeight.Black"
            }

        assertTrue("Hardcoded raw colors or FontWeight.Black found outside ui/theme/: $offending", offending.isEmpty())
    }

    @Test
    fun shellAndPrimaryScreensExposeHeadingSemanticsTabRolesTouchTargetsAndImePadding() {
        val appShell = readSource("ui/components/AppShellChrome.kt")
        assertTrue(appShell.contains("LiveRegionMode.Polite"))
        assertTrue(appShell.contains("heading()"))
        assertTrue(appShell.contains("Role.Tab"))
        assertTrue(appShell.contains("48.dp"))

        val mainActivity = readSource("MainActivity.kt")
        assertTrue(mainActivity.contains(".imePadding()"))
        assertTrue(mainActivity.contains(".heightIn(min = 48.dp)"))

        val screensWithTabs = listOf(
            "ui/screens/InsightsScreen.kt",
            "ui/screens/GrowthScreen.kt",
            "ui/screens/GrowthHubBodyAndMindMap.kt",
            "ui/screens/ReflectScreen.kt",
            "ui/screens/RemindersScreen.kt"
        )
        screensWithTabs.forEach { rel ->
            val src = readSource(rel)
            if (rel == "ui/screens/GrowthHubBodyAndMindMap.kt") {
                assertTrue("$rel must use the shared accessible tab strip", src.contains("CairnDomainTabStrip("))
                val sharedTabStrip = readSource("ui/components/CairnDesignKit.kt")
                assertTrue(sharedTabStrip.contains("role = Role.Tab"))
                assertTrue(sharedTabStrip.contains("heightIn(min = 48.dp)"))
            } else {
                assertTrue("$rel must expose Role.Tab semantics", src.contains("Role.Tab"))
                assertTrue("$rel must enforce 48.dp touch targets", src.contains("48.dp"))
            }
        }

        val growth = readSource("ui/screens/GrowthScreen.kt")
        assertTrue(growth.contains("heading()"))
        assertTrue(growth.contains(".imePadding()"))
        assertTrue(growth.contains("FeynmanRecallHubSection("))
        assertTrue(growth.contains("LifeSystemsHubSection("))
        assertTrue(growth.contains("MindMapStudioSection("))
    }

    @Test
    fun darkModeContrastAndReducedMotionContractsAreRespected() {
        val timeBlocking = readSource("ui/screens/TimeBlockingScreen.kt")
        assertTrue(timeBlocking.contains("LocalSanctuaryStyle.current"))
        assertTrue(timeBlocking.contains("style.onEmber"))
        assertTrue(timeBlocking.contains("48.dp"))
        val themeTokens = readSource("ui/theme/ThemePresets.kt")
        assertTrue("Primary foregrounds must be selected using luminance", themeTokens.contains("luminance()"))

        val bodyStudio = readSource("ui/screens/GrowthHubBodyAndMindMap.kt")
        assertTrue(bodyStudio.contains("InkEmberDarkWarn"))

        val globalModals = readSource("ui/components/GlobalModals.kt")
        assertTrue(globalModals.contains("LocalSanctuaryStyle.current"))
        assertTrue(globalModals.contains("reducedMotion"))
        assertTrue(globalModals.contains("snap()"))
        assertTrue(globalModals.contains("LiveRegionMode.Polite"))
        assertTrue(globalModals.contains(".imePadding()"))
    }

    @Test
    fun dialogFormsUseImePaddingScrollAndInlineValidation() {
        val growth = readSource("ui/screens/GrowthScreen.kt")
        assertTrue(growth.contains("isError = nameError != null"))
        assertTrue(growth.contains("isError = titleError != null"))
        assertTrue(growth.contains("No books in your library yet"))

        val bodyStudio = readSource("ui/screens/GrowthHubBodyAndMindMap.kt")
        assertTrue(bodyStudio.contains("isError = nameError != null"))
        assertTrue(bodyStudio.contains("isError = formError != null"))
        assertTrue(bodyStudio.contains(".imePadding()"))

        val urge = readSource("ui/screens/UrgeSurfingScreen.kt")
        assertTrue(urge.contains("rememberSaveable"))
        assertTrue(urge.contains("isError = nameError != null"))
        assertTrue(urge.contains(".imePadding()"))

        val reminders = readSource("ui/screens/RemindersScreen.kt")
        assertTrue(reminders.contains("isError = nameError != null"))
        assertTrue(reminders.contains("isError = titleError != null"))
        assertTrue(reminders.contains(".imePadding()"))

        val todayModals = readSource("ui/screens/TodayModals.kt")
        assertTrue(todayModals.contains("isError = nameError != null"))
        assertTrue(todayModals.contains("isError = titleError != null"))
        assertTrue(todayModals.contains(".imePadding()"))
    }

    @Test
    fun customCanvasChartsReusePathAndExposeTalkBackDescriptions() {
        val insights = readSource("ui/screens/InsightsScreen.kt")
        assertTrue(insights.contains("remember { Path() }"))
        assertTrue(insights.contains("contentDescription ="))
        assertTrue(insights.contains("Open Time Blocking"))

        val urge = readSource("ui/screens/UrgeSurfingScreen.kt")
        assertTrue(urge.contains("remember { Path() }"))
        assertTrue(urge.contains("contentDescription ="))

        val growth = readSource("ui/screens/GrowthScreen.kt")
        assertTrue(growth.contains("remember(m.id) { Path() }"))
        assertTrue(growth.contains("compounding curve"))

        val mindMap = readSource("ui/screens/MindMapSection.kt")
        assertTrue(mindMap.contains("remember {") && mindMap.contains("Paint()"))
        assertTrue(mindMap.contains("contentDescription"))
    }

    @Test
    fun area3InsightsAndSettingsPreviewContractsArePresent() {
        val insights = readSource("ui/screens/InsightsScreen.kt")
        assertTrue(insights.contains("dashPathEffect"))
        assertTrue(insights.contains("70% benchmark"))
        assertTrue(insights.contains("Max: \$maxLabel"))
        assertTrue(insights.contains("Unified14WeekHeatmapCard"))

        val settings = readSource("ui/screens/SettingsScreen.kt")
        assertTrue(settings.contains("Role.Checkbox"))
        assertTrue(settings.contains("countPlaceholderItems"))
        assertTrue(settings.contains("Open Life Systems Guide"))
        assertTrue(settings.contains("UX-01 ExactAlarm"))
        assertTrue(settings.contains("UX-02 Schema"))
        assertTrue(settings.contains("100% On-Device"))

        val panels = readSource("ui/components/ThemeAndSafeguardsPanels.kt")
        assertTrue(panels.contains("countPlaceholderItems"))
    }
}
