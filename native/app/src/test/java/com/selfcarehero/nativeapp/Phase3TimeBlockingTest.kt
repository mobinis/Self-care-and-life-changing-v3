package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AlmanacTab
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingAlmanacEngine
import org.junit.Assert.assertEquals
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
            Regex("""var\s+viewMode\s+by\s+rememberSaveable\s*\{\s*mutableStateOf\("timeline"\)""").containsMatchIn(views)
        )
        assertTrue("Day timeline heading must be present", views.contains("Day timeline"))
        assertTrue("Timeline toggle label must be present", views.contains("\"timeline\" to \"Timeline\""))
        assertTrue("24h Grid toggle label must be preserved", views.contains("\"cozy\" to \"24h Grid\""))
        assertTrue("Square24HourDayGrid must be preserved as secondary view", views.contains("Square24HourDayGrid("))
        assertTrue(
            "Overlapping layout calculation must remain wired for cozy 24h grid mode",
            Regex("""viewMode\s*==\s*"cozy".*TimeBlockingAlmanacEngine\.layoutOverlappingBlocks\(""").containsMatchIn(views)
        )

        assertEquals(AlmanacTab.TODAY, TimeBlockingAlmanacEngine.normalizeTab("today"))
        val sampleBlocks = listOf(
            TimeBlockTask(id = "b1", title = "Deep Block", scheduledTime = "09:00", estimatedDurationMinutes = 60, date = "2026-12-18", inTimeline = true, completed = false),
            TimeBlockTask(id = "b2", title = "Overlap Block", scheduledTime = "09:30", estimatedDurationMinutes = 45, date = "2026-12-18", inTimeline = true, completed = false)
        )
        val layout = TimeBlockingAlmanacEngine.layoutOverlappingBlocks(sampleBlocks, "2026-12-18")
        assertEquals(2, layout.size)
        assertTrue(layout.all { it.hasOverlap && it.totalColumns == 2 })
    }

    @Test
    fun timelineUsesEditorialPrimitivesAndShowsPlannedActualSeriesAlarmNotes() {
        val views = readMainSource("ui/screens/TimeBlockingAlmanacViews.kt")

        listOf(
            "CairnEditorialDivider()",
            "CairnEmptyState(",
            "CairnTimelineBlockSurface(",
            "CairnStatusDot(",
            "blk.hardAlarmEnabled == true",
            "blk.linkedEntityType == \"journal\"",
            "onOpenCheckIn",
            "Edit check-in",
            "Check in"
        ).forEach { token ->
            assertTrue("TimeBlockingAlmanacViews missing $token", views.contains(token))
        }
        assertTrue("TimeBlockingAlmanacViews must render planned & actual minutes", views.contains("estimatedDurationMinutes") && views.contains("actualDurationMinutes"))
        assertTrue("TimeBlockingAlmanacViews must render series part numbering", views.contains("orderInSeries") && views.contains("seriesTotalBlocks"))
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
        assertTrue(screen.contains("AlmanacTab.TODAY") && screen.contains("AlmanacTab.REVIEW"))
        assertTrue(screen.contains("activeTab != AlmanacTab.TODAY"))

        // Essential workflows surfaced on Today
        listOf(
            "pending_check_ins_strip",
            "Check-ins ready",
            "onOpenCheckIn",
            "today_quick_planning_tools",
            "showSplitDialog",
            "showPastTimeDialog",
            "showShutdownDialog"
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

