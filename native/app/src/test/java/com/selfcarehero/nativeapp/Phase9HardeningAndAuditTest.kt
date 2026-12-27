package com.selfcarehero.nativeapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Phase9HardeningAndAuditTest {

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

    @Test
    fun suspendFunctionsRethrowCancellationException() {
        val featureRegistry = readMainSource("domain/FeatureTestRegistryEngine.kt")
        assertTrue(featureRegistry.contains("catch (ce: CancellationException) {"))
        assertTrue(featureRegistry.contains("throw ce"))
        assertFalse(featureRegistry.contains("catch (t: Throwable)"))

        val watchdog = readMainSource("alarms/AlarmWatchdogWorker.kt")
        assertTrue(watchdog.contains("if (error is CancellationException) throw error"))

        val scheduler = readMainSource("alarms/NativeAlarmScheduler.kt")
        val rethrowCount = Regex("""\.onFailure\s*\{\s*if\s*\(\s*it is CancellationException\s*\)\s*throw it\s*\}""")
            .findAll(scheduler).count()
        assertTrue("Expected at least 2 CancellationException rethrows in NativeAlarmScheduler", rethrowCount >= 2)
    }

    @Test
    fun retryBackoffUsesMonotonicNanoTimeNotWallClock() {
        val client = readMainSource("domain/AiGatewayTransport.kt")
        assertTrue(client.contains("System.nanoTime()"))
        assertTrue(client.contains("instanceFollowRedirects = false"))
        assertTrue(client.contains("MAX_RESPONSE_BYTES"))
        assertFalse(client.contains("Thread." + "sleep("))
    }

    @Test
    fun onlyIndeterminateLinearProgressIndicatorRemainsInUi() {
        val uiDir = File(mainRoot(), "ui")
        val hits = uiDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { file ->
                val rel = file.relativeTo(mainRoot()).path.replace('\\', '/')
                file.readLines().mapIndexedNotNull { idx, line ->
                    val trimmed = line.trim()
                    if (!trimmed.startsWith("//") && trimmed.contains("LinearProgressIndicator(")) {
                        "$rel:${idx + 1}"
                    } else null
                }
            }
            .toList()

        assertEquals(
            "Only SelfTestSection's indeterminate progress bar may use LinearProgressIndicator",
            1,
            hits.size
        )
        assertTrue(hits.single().startsWith("ui/screens/SelfTestSection.kt:"))
    }

    @Test
    fun qaTestFileHasNoUnusedOrBrokenAssistantMessageCalls() {
        val qaFile = File(resolveNativeAppDir(), "src/test/java/com/selfcarehero/nativeapp/qa/CairnWorkflowAndIntegrationQaSuiteTest.kt")
        assertTrue(qaFile.exists())
        val text = qaFile.readText()
        assertTrue(text.contains("out.assistantMessage.text.isNotBlank()"))
        assertFalse(text.contains("out.assistantMessage.isNotBlank()"))
        // LearnedItem is now a used fixture import for the explicit honest-seed QA tests;
        // keep guarding against the previously broken/unused JsonArray import.
        assertTrue(text.contains("import com.selfcarehero.nativeapp.domain.LearnedItem"))
        assertTrue(text.contains("LearnedItem("))
        assertFalse(text.contains("import kotlinx.serialization.json.JsonArray"))
    }
}
