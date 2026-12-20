package com.selfcarehero.nativeapp.qa

import com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.CircadianSleepEngine
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.LibraryResourceEngine
import com.selfcarehero.nativeapp.domain.LifeAtlasEngine
import com.selfcarehero.nativeapp.domain.LifeToolkitEngine
import com.selfcarehero.nativeapp.domain.ManualAiHandoffEngine
import com.selfcarehero.nativeapp.domain.MediaValidationPolicy
import com.selfcarehero.nativeapp.domain.MediaValidationResult
import com.selfcarehero.nativeapp.domain.RelationshipEngine
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.SkillMasteryLedgerEngine
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.UnifiedAgendaAndHorizonEngine
import com.selfcarehero.nativeapp.domain.harness.HarnessCliCommandParser
import com.selfcarehero.nativeapp.domain.harness.McpProtocolKernel
import com.selfcarehero.nativeapp.domain.harness.OpenRouterOAuthHelper
import com.selfcarehero.nativeapp.domain.harness.ProviderModelCatalog
import com.selfcarehero.nativeapp.domain.harness.UniversalToolCallParser
import com.selfcarehero.nativeapp.plugins.PluginAppearanceAndMediaEngine
import com.selfcarehero.nativeapp.plugins.PluginRecordItem
import com.selfcarehero.nativeapp.plugins.PluginTextSanitizer
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Runtime
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Aggressive whole-app fuzz, adversarial, boundary, scale, and concurrency test suite.
 * Uses a deterministic seed so every discovered crash or invariant failure is reproducible.
 * Intentionally targets ALL Cairn feature domains (not just alarms).
 */
class CairnAggressiveWholeAppFuzzAndStressTest {

    private val hostileStrings: List<String> = listOf(
        "",
        " ",
        "\n\r\t",
        "\u0000\u0007\u001B\u007F",
        "null",
        "undefined",
        "NaN",
        "Infinity",
        "-Infinity",
        "0",
        "-1",
        "2147483647",
        "-2147483648",
        "99999999999999999999",
        "2026-02-29",
        "2026-13-45",
        "9999-99-99",
        "0000-00-00",
        "24:00",
        "25:99",
        "-05:00",
        "12:60",
        "../../etc/passwd",
        "..\\..\\windows\\system32\\cmd.exe",
        "<script>alert(1)</script>",
        "javascript:alert(1)",
        "file:///etc/passwd",
        "data:text/html;base64,PHNjcmlwdD4=",
        """{"__proto__":{"polluted":true}}""",
        """{"constructor":{"prototype":{"admin":true}}}""",
        "=cmd|'/C calc'!A0",
        "+SUM(1+1)",
        "@SUM(1+1)",
        "-1+1",
        "' OR 1=1 --",
        "مرحبا بالعالم \u202Ereversed\u202C",
        "🧘‍♀️🔥🎯💪🌱🧠⏱️✨".repeat(20),
        "A".repeat(12_000),
        "{".repeat(120) + "}".repeat(120),
        "[".repeat(80) + "1," + "]".repeat(80),
        "\"unterminated string",
        "{\"jsonrpc\":\"2.0\",\"method\":\"tools/call\",\"params\":null}",
        "sk-ant-api03-fakeSyntheticSecretKeyValue999999",
        "AIzaSyFakeSyntheticGeminiKey12345678901234567890"
    )

    private fun randomFuzzStrings(seed: Long, count: Int, maxLen: Int = 96): List<String> {
        val rng = Random(seed)
        val alphabet = "abcXYZ0123456789:-/\\.\"'{}[]()<>?=+@#$%^&*! \t\n\u0000\u202E🔥🎯"
        return List(count) {
            val len = rng.nextInt(maxLen + 1)
            buildString(len) {
                repeat(len) { append(alphabet[rng.nextInt(alphabet.length)]) }
            }
        }
    }

    @Test
    fun dateTimeAndCircadianEnginesSurviveHostileAndRandomFuzz() {
        val corpus = hostileStrings + randomFuzzStrings(101L, 250)
        val today = "2026-12-20"
        corpus.forEach { raw ->
            DateTimeUtils.addDays(raw, 5)
            DateTimeUtils.addDays(raw, -500)
            DateTimeUtils.daysBetween(raw, today)
            DateTimeUtils.daysBetween(today, raw)
            DateTimeUtils.parseDateISO(raw)
            DateTimeUtils.parseTimeMinutes(raw)
            DateTimeUtils.calculateEndTime(raw, -120)
            DateTimeUtils.calculateEndTime(raw, 0)
            DateTimeUtils.calculateEndTime(raw, 2880)
            DateTimeUtils.parseLocalDateTimeEpoch(raw, raw)
            CircadianSleepEngine.parseTimeToMinutes(raw)
            UnifiedAgendaAndHorizonEngine.formatFriendlyDate(raw)
            SkillMasteryLedgerEngine.daysBetweenSafe(raw, today)
            LibraryResourceEngine.parseDurationLabelToSeconds(raw)
            RelationshipEngine.parseDurationLabelToMinutes(raw)
            LifeAtlasEngine.parseDateSafe(raw)
        }
    }

    @Test
    fun timeBlockLifecycleHandlesExtremeDurationsCrossDatesAndMassiveScale() {
        val extremeTasks = listOf(
            TimeBlockTask(id = "", title = "", date = "invalid", scheduledTime = "99:99", estimatedDurationMinutes = -50),
            TimeBlockTask(id = "a", title = "A", date = "2026-12-20", scheduledTime = "00:00", estimatedDurationMinutes = 0),
            TimeBlockTask(id = "b", title = "B", date = "2026-12-20", scheduledTime = "23:45", estimatedDurationMinutes = Int.MAX_VALUE / 2),
            TimeBlockTask(id = "c", title = "C", date = "2026-12-21", scheduledTime = "00:15", estimatedDurationMinutes = 45),
            TimeBlockTask(id = "d", title = "D".repeat(500), date = "2026-12-20", scheduledTime = "08:00", estimatedDurationMinutes = 120)
        )
        extremeTasks.forEach { t ->
            TimeBlockLifecycleEngine.sanitizeCorruptBlockOrNull(t)
        }
        // Cross-date combine must never merge blocks from different days
        val crossCombined = TimeBlockLifecycleEngine.combineAdjacentBlocks(extremeTasks, "b", "c")
        assertEquals(extremeTasks.size, crossCombined.size)
        // Same-ID combine must be a no-op
        val selfCombined = TimeBlockLifecycleEngine.combineAdjacentBlocks(extremeTasks, "a", "a")
        assertEquals(extremeTasks.size, selfCombined.size)
        // Missing-ID combine must be a no-op
        val missingCombined = TimeBlockLifecycleEngine.combineAdjacentBlocks(extremeTasks, "nope", "a")
        assertEquals(extremeTasks.size, missingCombined.size)
        // Same-day combine clamps extreme duration safely
        val sameDay = TimeBlockLifecycleEngine.combineAdjacentBlocks(extremeTasks, "a", "b")
        assertEquals(extremeTasks.size - 1, sameDay.size)
        val merged = sameDay.first { it.id == "a" }
        assertTrue(merged.estimatedDurationMinutes in 5..480)

        // Massive 500-block day inventory & sanitize pass
        val hugeDay = (0 until 500).map { i ->
            val hour = i % 24
            val min = (i * 5) % 60
            TimeBlockTask(
                id = "stress_$i",
                title = "Block #$i",
                date = "2026-12-20",
                scheduledTime = "%02d:%02d".format(hour, min),
                estimatedDurationMinutes = 15 + (i % 90)
            )
        }
        assertEquals(500, hugeDay.mapNotNull { TimeBlockLifecycleEngine.sanitizeCorruptBlockOrNull(it) }.size)
    }

    @Test
    fun aiProviderModelCatalogStaysStrictlyIsolatedUnderCrossProviderMatrix() {
        val openRouterIds = OpenRouterOAuthHelper.OPENROUTER_RECOMMENDED_MODELS.map { it.first.lowercase() }.toSet()
        val presetUrls = OpenRouterOAuthHelper.BYOK_PRESETS.map { it.baseUrl } + listOf(
            "", "   ", "https://api.openai.com", "https://custom.example.com/v1", "not-a-url", "http://10.0.2.2:11434"
        )
        val adversarialModels = hostileStrings + openRouterIds + listOf(
            "gemini-4-hydrogen", "gpt-4o-mini", "claude-3-7-sonnet-latest", "qwen3:8b", "opencode-default", "llama-3.3-70b-versatile"
        )
        DirectAiProviderKind.entries.forEach { kind ->
            presetUrls.forEach { url ->
                val list = ProviderModelCatalog.modelsFor(kind, url)
                assertTrue("Empty model list for ${kind.id} / $url", list.isNotEmpty())
                if (kind != DirectAiProviderKind.OPENROUTER) {
                    assertTrue(
                        "OpenRouter model leaked into ${kind.id} / $url: ${list.map { it.id }}",
                        list.none { it.id.lowercase() in openRouterIds || it.id.endsWith(":free", ignoreCase = true) }
                    )
                }
                adversarialModels.forEach { rawModel ->
                    val sanitized = ProviderModelCatalog.sanitizeModelForProvider(rawModel, kind, url)
                    assertTrue("Sanitized model must never be blank for ${kind.id}", sanitized.isNotBlank())
                    if (kind != DirectAiProviderKind.OPENROUTER) {
                        assertFalse(
                            "OpenRouter-only model escaped sanitization for ${kind.id}: $sanitized",
                            ProviderModelCatalog.isKnownOpenRouterOnlyModel(sanitized)
                        )
                    }
                }
            }
        }
    }

    @Test
    fun ssrfAndOAuthCallbackDefensesRejectHostileBypassVectors() {
        val blockedUrls = listOf(
            "", "   ", "file:///etc/passwd", "javascript:alert(1)", "ftp://example.com",
            "http://remote.example.com/v1", "http://169.254.169.254/latest/meta-data",
            "https://10.0.0.1/api", "https://192.168.1.1/api", "https://172.16.0.1/api",
            "https://100.64.0.1/api", "https://192.0.2.1/api", "https://198.51.100.1/api",
            "https://203.0.113.1/api", "https://0.0.0.0/api", "https://[::1]/api",
            "https://[::ffff:127.0.0.1]/api", "https://[::ffff:169.254.169.254]/api",
            "https://[fc00::1]/api", "https://[fe80::1%25eth0]/api", "https://[64:ff9b::7f00:1]/api",
            "https://[2001:db8::1]/api", "https://0x7f000001/api", "https://0177.0.0.1/api",
            "https://api.openai.com./v1", "https://metadata.google.internal/computeMetadata/v1/",
            "https://api.openai.com.local/v1", "https://foo.home.arpa/v1", "https://user:pass@api.openai.com/v1"
        )
        blockedUrls.forEach { url ->
            assertFalse("SSRF guard must block: $url", CloudAiHubEngine.isSafeServerBaseUrl(url))
        }
        assertTrue(CloudAiHubEngine.isSafeServerBaseUrl("https://api.openai.com"))
        assertTrue(CloudAiHubEngine.isSafeServerBaseUrl("https://openrouter.ai/api"))
        assertTrue(CloudAiHubEngine.isSafeServerBaseUrl("http://127.0.0.1:4096"))
        assertTrue(CloudAiHubEngine.isSafeServerBaseUrl("http://10.0.2.2:11434"))

        val rejectedCallbacks = listOf(
            null, "", "https://evil.example/callback?code=abcdefgh1234",
            "cairn://evil/callback?code=abcdefgh1234", "cairn://auth/wrong?code=abcdefgh1234",
            "cairn://user@auth/callback?code=abcdefgh1234", "cairn://auth:443/callback?code=abcdefgh1234",
            "cairn://auth/callback?code=abc", "cairn://auth/callback?code=ok_123456&code=ok_654321",
            "cairn://auth/callback?%63ode=abcdefgh1234", "cairn://auth/callback?CODE=abcdefgh1234",
            "cairn://auth/callback?code=abcdefgh1234\nX-Inject: 1",
            "cairn://auth/callback?code=" + "a".repeat(2500),
            "cairn://auth/callback?code=ok_123456&state=a&state=b"
        )
        rejectedCallbacks.forEach { uri ->
            assertNull("OAuth parser must reject: $uri", OpenRouterOAuthHelper.parseCallbackCode(uri))
        }
        assertEquals("valid_code_12345", OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=valid_code_12345"))
    }

    @Test
    fun mcpParserHandoffAndCliParsersSurviveHostileAndMalformedPayloads() {
        val state = SeedDataFactory.createInitialState()
        val corpus = hostileStrings + randomFuzzStrings(202L, 180)
        corpus.forEach { raw ->
            UniversalToolCallParser.parse(raw)
            McpProtocolKernel.dispatchJsonRpc(rawJson = raw, state = state, allowWrite = false)
            ManualAiHandoffEngine.parseAndValidateAiReply(rawReply = raw, state = state)
            HarnessCliCommandParser.parse(raw)
        }
        // Deep JSON nesting bomb must be rejected gracefully without StackOverflowError
        val deepJson = "{\"a\":".repeat(250) + "1" + "}".repeat(250)
        val deepRes = UniversalToolCallParser.parse(deepJson)
        assertNotNull(deepRes)
        McpProtocolKernel.dispatchJsonRpc(rawJson = deepJson, state = state, allowWrite = false)
    }

    @Test
    fun backupAndEncryptedArchiveSurviveCorruptionTamperingAndLargeState() {
        val corpus = hostileStrings + listOf("{", "{\"v\":999}", "{\"coins\":-500}", "{\"v\":25,\"nodes\":\"oops\"}")
        corpus.forEach { raw ->
            val res = BackupEngine.validateAndPrepareImport(raw)
            assertFalse("Hostile backup payload must be rejected: ${raw.take(40)}", res.valid)
        }

        // Large synthetic dataset spanning multiple collections
        val largeState = SeedDataFactory.createInitialState().copy(
            coins = 9_999,
            jr = (0 until 120).map { i ->
                JournalEntry(id = "j_$i", d = "2026-12-20", m = (i % 5) + 1, t = "Entry #$i — calm reflection 🌱", g = listOf("qa"))
            },
            timeBlocks = (0 until 250).map { i ->
                TimeBlockTask(
                    id = "tb_$i",
                    title = "Stress Block $i",
                    date = "2026-12-${"%02d".format((i % 28) + 1)}",
                    scheduledTime = "%02d:%02d".format(i % 24, (i * 15) % 60),
                    estimatedDurationMinutes = 30
                )
            }
        )
        val encoded = SanctuaryJson.encodeToString(largeState)
        val validated = BackupEngine.validateAndPrepareImport(encoded)
        assertTrue(validated.error ?: "Expected large valid backup to pass", validated.valid)
        assertEquals(120, validated.parsedState?.jr?.size)
        assertEquals(250, validated.parsedState?.timeBlocks?.size)
        assertTrue(BackupEngine.getAppStateInventory(largeState).estimatedSizeBytes > 10_000L)

        // Encrypted archive round-trip + truncation + systematic bit-flip fuzz
        val pass = "aggressive-qa-pass-2026"
        val archive = EncryptedBackupCodec.encryptBackupArchive(largeState, pass, iterations = 1_000)
        val ok = EncryptedBackupCodec.decryptBackupArchive(archive, pass)
        assertTrue(ok.error ?: "Expected encrypted archive round-trip", ok.valid)
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(archive, "wrong").valid)
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(ByteArray(0), pass).valid)
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(archive.copyOf(maxOf(1, archive.size / 2)), pass).valid)
        val rng = Random(303L)
        repeat(15) {
            val flipped = archive.copyOf()
            val pos = rng.nextInt(flipped.size)
            flipped[pos] = (flipped[pos].toInt() xor 0x5A).toByte()
            assertFalse("Bit-flip at byte $pos must fail integrity check", EncryptedBackupCodec.decryptBackupArchive(flipped, pass).valid)
        }
    }

    @Test
    fun pluginBlueprintDeepLinksCsvInjectionAndMediaValidationSurviveFuzz() {
        val corpus = hostileStrings + randomFuzzStrings(404L, 160)
        corpus.forEach { raw ->
            StudioBlueprintEngine.parseBlueprintJson(raw)
            PluginWorkspaceV2Runtime.parseDeepLink(raw)
            PluginAppearanceAndMediaEngine.parseHexRgb(raw)
            val cleaned = PluginTextSanitizer.sanitizeUserText(raw)
            assertFalse("Control characters must be stripped", cleaned.any { it.code in 0..8 || it.code == 0x7F })
            LifeAtlasEngine.sanitizeTitle(raw)
            LifeAtlasEngine.sanitizeNote(raw)
            LifeAtlasEngine.sanitizeUnit(raw)
            LifeAtlasEngine.sanitizeTags(listOf(raw, "", "  tag  "))
            LifeToolkitEngine.parseBrainDumpLines(raw)
            AlarmEventDiagnosticPolicy.sanitizeAlarmId(raw)
            AlarmEventDiagnosticPolicy.sanitizeTechnicalDetail(raw)
        }

        // CSV formula injection defense
        val hostileRecords = listOf(
            PluginRecordItem(
                id = "=1+1",
                pluginId = "qa",
                summary = "=cmd|'/C calc'!A0",
                createdAt = "2026-12-20T00:00:00Z",
                updatedAt = "2026-12-20T00:00:00Z",
                idempotencyKey = "k1"
            )
        )
        val csv = PluginTextSanitizer.sanitizeForExportCsv(hostileRecords)
        assertFalse("Raw unescaped formula must not start a CSV cell", csv.contains(",=cmd"))

        // Icon picker validation matrix
        val badDescriptors = listOf(
            Triple("image/png", "empty.png", 0L),
            Triple("image/png", "negative.png", -10L),
            Triple("image/png", "huge.png", MediaValidationPolicy.MAX_ICON_BYTES + 1L),
            Triple("image/png", "overflow.png", Long.MAX_VALUE),
            Triple("image/svg+xml", "xss.svg", 500L),
            Triple("image/gif", "anim.gif", 500L),
            Triple("application/x-sh", "shell.sh", 500L),
            Triple("text/html", "index.html", 500L),
            Triple("application/octet-stream", "double.php.exe", 500L)
        )
        badDescriptors.forEach { (mime, name, bytes) ->
            assertTrue(
                "Expected invalid icon descriptor for $mime/$name/$bytes",
                MediaValidationPolicy.validateIconDescriptor(mime, name, bytes) is MediaValidationResult.Invalid
            )
        }
        listOf(0 to 0, -10 to 100, 15 to 15, 4097 to 128, 128 to 4097, Int.MAX_VALUE to 1).forEach { (w, h) ->
            assertNotNull("Expected invalid icon dimensions ${w}x${h}", MediaValidationPolicy.validateIconDimensions(w, h))
        }
        listOf(16 to 16, 256 to 256, 4096 to 4096).forEach { (w, h) ->
            assertNull("Expected valid icon dimensions ${w}x${h}", MediaValidationPolicy.validateIconDimensions(w, h))
        }
    }

    @Test
    fun concurrentMultiThreadedStressAcrossStatelessEnginesThrowsZeroErrors() {
        val pool = Executors.newFixedThreadPool(8)
        try {
            val tasks = (0 until 8).map { threadIdx ->
                Callable {
                    val rng = Random(900L + threadIdx)
                    repeat(250) { i ->
                        val sample = hostileStrings[(i + rng.nextInt(hostileStrings.size)) % hostileStrings.size]
                        val kind = DirectAiProviderKind.entries[i % DirectAiProviderKind.entries.size]
                        val cleanModel = ProviderModelCatalog.sanitizeModelForProvider(sample, kind)
                        assertTrue(cleanModel.isNotBlank())
                        CloudAiHubEngine.isSafeServerBaseUrl(sample)
                        OpenRouterOAuthHelper.parseCallbackCode(sample)
                        UniversalToolCallParser.parse(sample)
                        DateTimeUtils.parseTimeMinutes(sample)
                        MediaValidationPolicy.validateIconDimensions(i % 5000, (i * 3) % 5000)
                        LifeAtlasEngine.sanitizeTitle(sample)
                    }
                    true
                }
            }
            val futures = tasks.map { pool.submit(it) }
            futures.forEach { assertTrue(it.get(30, TimeUnit.SECONDS)) }
        } finally {
            pool.shutdownNow()
        }
    }
}
