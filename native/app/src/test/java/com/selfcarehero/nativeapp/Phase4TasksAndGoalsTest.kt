package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.SeedDataFactory
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Phase4TasksAndGoalsTest {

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
    fun inboxTasksUseSearchFilterEmptyStateAndEditorialBlocks() {
        val views = readMainSource("ui/screens/TimeBlockingAlmanacViews.kt")

        listOf(
            "Task capture",
            "Search tasks, notes, or tags",
            "CairnSearchField(",
            "Inbox is clear",
            "No matching tasks"
        ).forEach { token ->
            assertTrue("AlmanacInboxTabContent missing $token", views.contains(token))
        }
        assertTrue(
            "AlmanacInboxTabContent must preserve category filtering state",
            Regex("""inboxCategoryFilter\s+by\s+rememberSaveable""").containsMatchIn(views)
        )
        assertTrue(views.contains("linkedEntityType") && views.contains("linkedEntityId") && views.contains("task.notes"))

        val initial = SeedDataFactory.createInitialState()
        assertTrue(initial.timeBlocks.orEmpty().isNotEmpty() || initial.roadmapGoals.isNotEmpty())
    }

    @Test
    fun roadmapGoalsUseEditorialPrimitivesAndRemoveAllSectionKickers() {
        val roadmap = readMainSource("ui/screens/RoadmapHubOverhaul.kt")

        listOf(
            "CairnSearchField(",
            "CairnEmptyState(",
            "CairnStatusDot(",
            "CairnEditorialDivider()",
            "CairnProgressTrack(",
            "Prerequisite milestones",
            "Priority & status",
            "Topic tags",
            "Link to skill node"
        ).forEach { token ->
            assertTrue("RoadmapHubOverhaul missing $token", roadmap.contains(token))
        }

        assertFalse("RoadmapHubOverhaul must not use CairnSectionKicker", roadmap.contains("CairnSectionKicker"))
        assertFalse("RoadmapHubOverhaul must not use LinearProgressIndicator", roadmap.contains("LinearProgressIndicator"))
        assertFalse("RoadmapHubOverhaul must not contain !!", roadmap.contains("!!"))
        assertFalse(
            "RoadmapHubOverhaul must not contain raw colors",
            Regex("""\bColor\.(White|Black)\b|Color\(0x""").containsMatchIn(roadmap)
        )
        assertFalse("RoadmapHubOverhaul must not contain FontWeight.Black", roadmap.contains("FontWeight.Black"))
    }

    @Test
    fun thingsIWantToDoStaysIndependentWithSearchFilterAndEditorialPrimitives() {
        val growth = readMainSource("ui/screens/GrowthScreen.kt")
        val start = growth.indexOf("private fun ExplorationsHubSection(")
        assertTrue("Missing ExplorationsHubSection in GrowthScreen.kt", start >= 0)
        val end = growth.indexOf("fun ", start + 40).takeIf { it > start } ?: growth.length
        val section = growth.substring(start, end)

        listOf(
            "Things I Want To Do",
            "Independent wishlist of places, experiences, ideas, and side projects.",
            "CairnSearchField(",
            "CairnEmptyState(",
            "CairnStatusDot(",
            "CairnEditorialDivider()",
            "Research questions (",
            "Subtasks (",
            "Saved resources (",
            "To Roadmap",
            "Launch 7d Pilot"
        ).forEach { token ->
            assertTrue("ExplorationsHubSection missing $token", section.contains(token))
        }

        assertFalse("ExplorationsHubSection must not use CairnSectionKicker", section.contains("CairnSectionKicker"))
        assertFalse("ExplorationsHubSection must not use HorizontalDivider", section.contains("HorizontalDivider"))
    }
}

