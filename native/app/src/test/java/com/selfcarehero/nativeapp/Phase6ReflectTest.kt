package com.selfcarehero.nativeapp

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Phase6ReflectTest {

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
    fun reflectScreenUsesEditorialSearchAndDividerWhilePreservingPrivacyContracts() {
        val reflect = readMainSource("ui/screens/ReflectScreen.kt")

        listOf(
            "CairnSearchField(",
            "Search reflections, tags, or links",
            "CairnEditorialDivider()",
            "appState.pinLockEnabled",
            "appState.lockReviews == true",
            "JournalFolder.entries"
        ).forEach { token ->
            assertTrue("ReflectScreen missing $token", reflect.contains(token))
        }
        assertFalse("ReflectScreen must not keep HorizontalDivider", reflect.contains("HorizontalDivider"))
    }

    @Test
    fun insightsAndWellbeingScreensEliminateSectionKickersAndUseEditorialPrimitives() {
        val insights = readMainSource("ui/screens/InsightsScreen.kt")
        val wellbeing = readMainSource("ui/screens/ElevatedWellbeingAndImpactHubs.kt")

        assertTrue(insights.contains("CairnEditorialDivider()"))
        assertTrue(insights.contains("Pillar equilibrium spectrum"))
        assertTrue(insights.contains("Select practice"))
        assertFalse("InsightsScreen must not keep HorizontalDivider", insights.contains("HorizontalDivider"))

        assertTrue(wellbeing.contains("CairnProgressTrack("))
        assertTrue(wellbeing.contains("CairnEditorialDivider()"))
        assertTrue(wellbeing.contains("Recent impact ledger"))
        assertFalse("ElevatedWellbeingAndImpactHubs must not keep LinearProgressIndicator", wellbeing.contains("LinearProgressIndicator"))
        assertFalse("ElevatedWellbeingAndImpactHubs must not keep HorizontalDivider", wellbeing.contains("HorizontalDivider"))

        val rawColorRegex = Regex("""\bColor\.(White|Black)\b|Color\(0x""")
        listOf(
            "ui/screens/ReflectScreen.kt",
            "ui/screens/InsightsScreen.kt",
            "ui/screens/ElevatedWellbeingAndImpactHubs.kt"
        ).forEach { rel ->
            val content = readMainSource(rel)
            assertFalse("$rel must not use CairnSectionKicker", content.contains("CairnSectionKicker"))
            assertFalse("$rel must not contain !!", content.contains("!!"))
            assertFalse("$rel must not contain raw colors", rawColorRegex.containsMatchIn(content))
            assertFalse("$rel must not contain FontWeight.Black", content.contains("FontWeight.Black"))
        }
    }
}
