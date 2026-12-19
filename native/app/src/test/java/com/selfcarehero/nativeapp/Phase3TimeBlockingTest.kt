package com.selfcarehero.nativeapp

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Phase3TimeBlockingTest {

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
    fun timelineIsDefaultPrimaryViewAndPreserves24hGrid() {
        val views = readMainSource("ui/screens/TimeBlockingAlmanacViews.kt")

        assertTrue(
            "AlmanacTodayTabContent must default viewMode to timeline",
            views.contains("""var viewMode by rememberSaveable { mutableStateOf("timeline") }""")
        )
        assertTrue("Day timeline heading must be present", views.contains(""""Day timeline""""))
        assertTrue("Timeline toggle label must be present", views.contains(""""timeline" to "Timeline""""))
        assertTrue("24h Grid toggle label must be preserved", views.contains(""""cozy" to "24h Grid""""))
        assertTrue("Square24HourDayGrid must be preserved as secondary view", views.contains("Square24HourDayGrid("))
        assertTrue(
            "Overlapping layout calculation must be gated to cozy 24h grid mode",
            views.contains("""if (viewMode == "cozy") TimeBlockingAlmanacEngine.layoutOverlappingBlocks(""")
        )
    }

    @Test
    fun timelineUsesEditorialPrimitivesAndShowsPlannedActualSeriesAlarmNotes() {
        val views = readMainSource("ui/screens/TimeBlockingAlmanacViews.kt")

        listOf(
            "CairnEditorialDivider()",
            "CairnEmptyState(",
            "CairnTimelineBlockSurface(",
            "CairnStatusDot(",
            "Planned \${blk.estimatedDurationMinutes}m · Actual \${blk.actualDurationMinutes}m",
            "blk.hardAlarmEnabled == true",
            "blk.linkedEntityType == \"journal\"",
            "blk.parentRangeId != null || blk.orderInSeries != null",
            "Part \${blk.orderInSeries ?: 1}/\${blk.seriesTotalBlocks ?: \"?\"}",
            "onOpenCheckIn: ((TimeBlockTask) -> Unit)? = null",
            "Edit check-in",
            "Check in"
        ).forEach { token ->
            assertTrue("TimeBlockingAlmanacViews missing $token", views.contains(token))
        }
        assertFalse("HorizontalDivider should be replaced with CairnEditorialDivider", views.contains("HorizontalDivider"))
    }

    @Test
    fun timeBlockingScreenGatesProjectionsToActiveTabAndSurfacesWorkflows() {
        val screen = readMainSource("ui/screens/TimeBlockingScreen.kt")

        // Dead/eager computations removed
        listOf(
            "waveDialProjection",
            "selectedCanvas",
            "cognitiveLoad",
            "crossAppIdeas",
            "connectedDayBlocks",
            "CircadianSleepEngine"
        ).forEach { dead ->
            assertFalse("TimeBlockingScreen must not keep dead eager computation/import: $dead", screen.contains(dead))
        }

        // Active-view-only projection gating
        assertTrue(screen.contains("if (activeTab == AlmanacTab.TODAY || activeTab == AlmanacTab.REVIEW)"))
        assertTrue(screen.contains("if (activeTab == AlmanacTab.TODAY)"))
        assertTrue(screen.contains("if (activeTab != AlmanacTab.TODAY) return@remember null"))
        assertTrue(screen.contains("if (activeTab == AlmanacTab.REVIEW)"))

        // Essential workflows surfaced on Today
        listOf(
            "pending_check_ins_strip",
            "Check-ins ready",
            "onOpenCheckIn = { checkInTarget = it }",
            "today_quick_planning_tools",
            "showSplitDialog = true",
            "showPastTimeDialog = true",
            "showShutdownDialog = true"
        ).forEach { workflow ->
            assertTrue("TimeBlockingScreen missing $workflow", screen.contains(workflow))
        }
    }

    @Test
    fun square24hGridHasZeroNonNullAssertionsAndPhase3FilesStayClean() {
        val grid = readMainSource("ui/components/Square24HourDayGrid.kt")
        val screen = readMainSource("ui/screens/TimeBlockingScreen.kt")
        val views = readMainSource("ui/screens/TimeBlockingAlmanacViews.kt")

        assertFalse("Square24HourDayGrid must contain zero !! assertions", grid.contains("!!"))
        assertFalse("TimeBlockingScreen must contain zero !! assertions", screen.contains("!!"))
        assertFalse("TimeBlockingAlmanacViews must contain zero !! assertions", views.contains("!!"))

        val rawColorRegex = Regex("""\bColor\.(White|Black)\b|Color\(0x""")
        listOf(
            "Square24HourDayGrid.kt" to grid,
            "TimeBlockingScreen.kt" to screen,
            "TimeBlockingAlmanacViews.kt" to views
        ).forEach { (name, content) ->
            assertFalse("$name must not contain raw colors", rawColorRegex.containsMatchIn(content))
            assertFalse("$name must not contain FontWeight.Black", content.contains("FontWeight.Black"))
            assertFalse("$name must not contain CairnSectionKicker", content.contains("CairnSectionKicker"))
        }
    }
}
