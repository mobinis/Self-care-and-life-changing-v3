package com.selfcarehero.nativeapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Phase7RemainingModulesTest {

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
    fun openSourceHarnessClientHasNoNonNullAssertions() {
        val client = readMainSource("domain/harness/OpenSourceHarnessClient.kt")
        assertFalse("OpenSourceHarnessClient must not use !!", client.contains("!!"))
        assertTrue(
            "OpenSourceHarnessClient must fall back to IllegalStateException",
            client.contains("""sessionRes.exceptionOrNull() ?: IllegalStateException("OpenCode session creation failed.")""")
        )
    }

    @Test
    fun zeroSectionKickerCallSitesRemainAcrossMainSources() {
        val mainDir = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp")
        val filesWithKicker = mainDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { it.readText().contains("CairnSectionKicker") }
            .map { it.relativeTo(mainDir).path.replace('\\', '/') }
            .toList()

        assertEquals(
            "Only ui/theme/Type.kt may retain the legacy CairnSectionKicker token definition",
            listOf("ui/theme/Type.kt"),
            filesWithKicker
        )
    }

    @Test
    fun phase7ProtectedContractsRemainIntact() {
        val reminders = readMainSource("ui/screens/RemindersScreen.kt")
        assertTrue(reminders.contains("toggleQuickAlertActive("))
        assertTrue(reminders.contains("toggleQuickAlertDeliveryMode("))

        val settings = readMainSource("ui/screens/SettingsScreen.kt")
        assertTrue(settings.contains("resolvedFontScale"))
        assertTrue(settings.contains("resolvedMotionRuntime"))

        val safeguards = readMainSource("ui/components/ThemeAndSafeguardsPanels.kt")
        assertTrue(safeguards.contains("appState.lockReviews ?: false"))
    }
}
