package com.selfcarehero.nativeapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Phase8IntegrationAndPolishTest {

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(File("native/app"), File("."), File("app"), File("../app"))
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory")
    }

    private fun mainRoot(): File =
        File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp")

    private fun readMainSource(rel: String): String {
        val file = File(mainRoot(), rel)
        assertTrue("Missing source file: $rel", file.exists())
        return file.readText()
    }

    private fun stripSingleLineComments(text: String): String =
        text.lineSequence()
            .filterNot {
                val t = it.trim()
                t.startsWith("//") || t.startsWith("*") || t.startsWith("/*")
            }
            .joinToString("\n") { it.substringBefore("//") }

    @Test
    fun uiLayerHasZeroRawColorsAndZeroBlackFontWeightOutsideTheme() {
        val uiDir = File(mainRoot(), "ui")
        val rawColorRegex = Regex("""\bColor\.(White|Black)\b|\bColor\(0x""")
        val rawColorViolations = mutableListOf<String>()
        val fwBlackViolations = mutableListOf<String>()

        uiDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val rel = file.relativeTo(mainRoot()).path.replace('\\', '/')
                if (rel.startsWith("ui/theme/")) return@forEach
                val code = stripSingleLineComments(file.readText())
                if (rawColorRegex.containsMatchIn(code)) rawColorViolations += rel
                if (code.contains("FontWeight.Black")) fwBlackViolations += rel
            }

        assertTrue("Raw colors outside ui/theme/: $rawColorViolations", rawColorViolations.isEmpty())
        assertTrue("FontWeight.Black outside ui/theme/: $fwBlackViolations", fwBlackViolations.isEmpty())
    }

    @Test
    fun phase8TouchTargetsMeet48dpMinimumInAuditedFiles() {
        val skillViews = readMainSource("ui/screens/SkillWorkspaceAndLedgerViews.kt")
        assertFalse(skillViews.contains(".heightIn(min = 36.dp)"))
        assertFalse(skillViews.contains(".heightIn(min = 38.dp)"))
        assertFalse(skillViews.contains(".heightIn(min = 40.dp)"))

        val horizon = readMainSource("ui/screens/TimeBlockingUnifiedAndHorizon.kt")
        assertFalse(horizon.contains(".size(44.dp)"))
        assertFalse(horizon.contains(".heightIn(min = 36.dp)"))
        assertFalse(horizon.contains(".heightIn(min = 38.dp)"))
        assertFalse(horizon.contains(".heightIn(min = 40.dp)"))

        val aiGateway = readMainSource("ui/screens/studio/AiGatewaySection.kt")
        assertTrue(aiGateway.contains(".heightIn(min = 48.dp)"))

        val cozy = readMainSource("ui/components/SanctuaryCozyWidgets.kt")
        assertFalse(cozy.contains(".heightIn(min = 36.dp)"))
    }

    @Test
    fun reducedMotionGuardsOnlyInfiniteAnimationSite() {
        val hits = mainRoot().walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter {
                val code = stripSingleLineComments(it.readText())
                code.contains("rememberInfiniteTransition(")
            }
            .map { it.relativeTo(mainRoot()).path.replace('\\', '/') }
            .toList()

        assertEquals(listOf("ui/components/SanctuaryDepthWidgets.kt"), hits)
        val depthWidgets = readMainSource("ui/components/SanctuaryDepthWidgets.kt")
        assertTrue(depthWidgets.contains("reducedMotion"))
    }

    @Test
    fun phase8CoreRoutesHubsAndProtectedArtifactsRemainIntact() {
        val vm = readMainSource("ui/SanctuaryViewModel.kt")
        val routeBlock = Regex("""enum class SanctuaryRoute\b.*?\{(.*?)\n\}""", RegexOption.DOT_MATCHES_ALL)
            .find(vm)?.groupValues?.get(1).orEmpty()
        val hubBlock = Regex("""enum class GrowthHub\b.*?\{(.*?)\n\}""", RegexOption.DOT_MATCHES_ALL)
            .find(vm)?.groupValues?.get(1).orEmpty()

        val routeCount = Regex("""^\s*[A-Z_]+\("[^"]+"""", RegexOption.MULTILINE).findAll(routeBlock).count()
        val hubCount = Regex("""^\s*[A-Z_]+\("[^"]+"""", RegexOption.MULTILINE).findAll(hubBlock).count()
        assertEquals(15, routeCount)
        assertEquals(14, hubCount)

        val appDir = resolveNativeAppDir()
        val manifest = File(appDir, "src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("""android:scheme="cairn""""))
        assertTrue(manifest.contains("""android:host="auth""""))
        assertTrue(manifest.contains("""android:pathPrefix="/callback""""))
        assertTrue(manifest.contains("""android:allowBackup="false""""))
        assertTrue(manifest.contains("""android:usesCleartextTraffic="false""""))

        val shortcuts = File(appDir, "src/main/res/xml/shortcuts.xml").readText()
        assertEquals(4, Regex("""<shortcut\b""").findAll(shortcuts).count())

        val schemaV5 = File(appDir, "schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json").readText()
        assertTrue(schemaV5.contains(""""version": 5"""))
    }
}
