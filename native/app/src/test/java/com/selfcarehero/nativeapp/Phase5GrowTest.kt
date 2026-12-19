package com.selfcarehero.nativeapp

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Phase5GrowTest {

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
    fun mindMapDefaultsToOutlineAndPreservesSpatialViews() {
        val mm = readMainSource("ui/screens/MindMapSection.kt")

        assertTrue(
            "MindMapStudioSection must default viewModeId to OUTLINE",
            mm.contains("var viewModeId by rememberSaveable { mutableStateOf(MindMapViewMode.OUTLINE.id) }")
        )
        assertTrue(
            "MindMapStudioSection must skip spatial layout while Outline mode is active",
            mm.contains("val needSpatialLayout = (isMapSurfaceActive && viewMode != MindMapViewMode.OUTLINE) || showNodePickerDialog")
        )
        assertTrue("MindMapStudioSection must use CairnSearchField", mm.contains("CairnSearchField("))
        assertTrue("Outline mode must remain present", mm.contains("""MindMapViewMode.OUTLINE to "Outline""""))
        assertTrue("Hierarchy mode must remain preserved", mm.contains("""MindMapViewMode.RADIAL to "Hierarchy""""))
        assertTrue("Constellation canvas mode must remain preserved", mm.contains("""MindMapViewMode.CANVAS to "Constellation""""))
    }

    @Test
    fun allFourteenGrowthHubsRemainIntact() {
        val vm = readMainSource("ui/SanctuaryViewModel.kt")
        val growth = readMainSource("ui/screens/GrowthScreen.kt")

        listOf(
            "GrowthHub.DOMAINS",
            "GrowthHub.SYSTEMS",
            "GrowthHub.THINGS_LEARNED",
            "GrowthHub.ROADMAP",
            "GrowthHub.MINDMAP",
            "GrowthHub.BODY",
            "GrowthHub.STUDIO",
            "GrowthHub.LAB",
            "GrowthHub.RECALL",
            "GrowthHub.LIBRARY",
            "GrowthHub.EXPLORATION",
            "GrowthHub.COMPOUNDING",
            "GrowthHub.VIRTUES",
            "GrowthHub.LIFE_ATLAS"
        ).forEach { hub ->
            assertTrue("GrowthScreen missing hub wiring: $hub", growth.contains(hub))
        }
        assertTrue("SanctuaryViewModel must keep GrowthHub enum", vm.contains("enum class GrowthHub"))
    }

    @Test
    fun phase5GrowFilesEliminateAllSectionKickersAndStayClean() {
        val rawColorRegex = Regex("""\bColor\.(White|Black)\b|Color\(0x""")
        listOf(
            "ui/screens/GrowthScreen.kt",
            "ui/screens/MindMapSection.kt",
            "ui/screens/LifeSystemsSection.kt",
            "ui/screens/FeynmanRecallSection.kt",
            "ui/screens/ProgressionLabOverhaul.kt",
            "ui/screens/GrowthHubBodyAndMindMap.kt",
            "ui/screens/BecomingStudioSection.kt",
            "ui/screens/LifeAtlasWorkspaceModals.kt"
        ).forEach { rel ->
            val content = readMainSource(rel)
            assertFalse("$rel must not use CairnSectionKicker", content.contains("CairnSectionKicker"))
            assertFalse("$rel must not contain !!", content.contains("!!"))
            assertFalse("$rel must not contain raw colors", rawColorRegex.containsMatchIn(content))
            assertFalse("$rel must not contain FontWeight.Black", content.contains("FontWeight.Black"))
        }
    }
}
