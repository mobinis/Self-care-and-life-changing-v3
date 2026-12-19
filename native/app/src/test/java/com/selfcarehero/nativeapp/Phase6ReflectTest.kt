package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalFilterQuery
import com.selfcarehero.nativeapp.domain.JournalFolder
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.JournalHubMetadata
import org.junit.Assert.assertEquals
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

        val entries = listOf(
            JournalEntry(id = "e_active_linked", t = "Café reflection", m = 4, d = "2026-12-18", g = listOf("#focus")),
            JournalEntry(id = "e_archived", t = "Old reflection", m = 2, d = "2026-12-10", g = listOf("#past"))
        )
        val meta = mapOf(
            "e_active_linked" to JournalHubMetadata(
                entryId = "e_active_linked",
                title = "Deep Focus Cafe",
                links = listOf(JournalEntityLink("goal", "g1", "Deep Goal"))
            ),
            "e_archived" to JournalHubMetadata(entryId = "e_archived", archived = true)
        )
        val hydrated = JournalHubEngine.hydrateJournalHubRecords(entries, meta)
        val diacriticSearch = JournalHubEngine.filterJournalRecords(
            hydrated,
            JournalFilterQuery(query = "cafe", folder = JournalFolder.LINKED)
        )
        assertEquals(1, diacriticSearch.size)
        assertEquals("e_active_linked", diacriticSearch.first().entry.id)

        val archived = JournalHubEngine.filterJournalRecords(
            hydrated,
            JournalFilterQuery(folder = JournalFolder.ARCHIVED)
        )
        assertEquals(1, archived.size)
        assertEquals("e_archived", archived.first().entry.id)

        val redacted = JournalHubEngine.createPrivacyRedactedHomeSummary(hydrated, todayStr = "2026-12-18")
        assertEquals(1, redacted.todayCount)
        assertEquals(1, redacted.totalActiveCount)
        assertEquals(1, redacted.linkedCount)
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

