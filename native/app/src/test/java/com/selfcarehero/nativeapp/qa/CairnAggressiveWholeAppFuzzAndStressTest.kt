package com.selfcarehero.nativeapp.qa

import com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.AiGatewayEngine
import com.selfcarehero.nativeapp.domain.SafeJsonSupport
import com.selfcarehero.nativeapp.domain.SensitiveDataSanitizer
import com.selfcarehero.nativeapp.domain.CircadianSleepEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.LibraryResourceEngine
import com.selfcarehero.nativeapp.domain.LifeAtlasEngine
import com.selfcarehero.nativeapp.domain.LifeToolkitEngine
import com.selfcarehero.nativeapp.domain.MediaValidationPolicy
import com.selfcarehero.nativeapp.domain.MediaValidationResult
import com.selfcarehero.nativeapp.domain.RelationshipEngine
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.SkillMasteryLedgerEngine
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.UnifiedAgendaAndHorizonEngine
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
    fun aiGatewayModelAndTaskContractsRejectHostileValues() {
        AiGatewayEngine.PROVIDERS.forEach { provider ->
            assertFalse(provider.defaultModelId.isBlank())
            assertTrue(AiGatewayEngine.validateConfig(AiGatewayEngine.defaultConfig().copy(providerId = provider.id, modelId = provider.defaultModelId, credential = "key")) == null)
        }
        hostileStrings.forEach { raw ->
            if (raw.isNotBlank()) assertFalse(AiGatewayEngine.SAFE_MODEL_ID_REGEX.matches(raw))
        }
        assertTrue(AiGatewayEngine.TASKS.all { it.id.isNotBlank() && it.allowedScopes.none { scope -> scope in AiGatewayEngine.ALWAYS_BLOCKED_SCOPES } })
    }

    @Test
    fun ssrfGatewayDefensesRejectHostileBypassVectorsWithoutOauthCallbacks() {
        val blockedUrls = listOf(
            "", "   ", "file:///etc/passwd", "javascript:alert(1)", "ftp://example.com",
            "http://remote.example.com/v1", "http://169.254.169.254/latest/meta-data",
            "https://10.0.0.1/api", "https://192.168.1.1/api", "https://172.16.0.1/api",
            "https://100.64.0.1/api", "https://192.0.2.1/api", "https://198.51.100.1/api",
            "https://203.0.113.1/api", "https://0.0.0.0/api", "https://[::1]/api",
            "https://[::ffff:127.0.0.1]/api", "https://[fc00::1]/api", "https://[fe80::1%25eth0]/api",
            "https://api.openai.com./v1", "https://metadata.google.internal/computeMetadata/v1/",
            "https://user:pass@api.openai.com/v1"
        )
        blockedUrls.forEach { url -> assertFalse("SSRF guard must block: $url", SensitiveDataSanitizer.isSafeGatewayBaseUrl(url)) }
        assertTrue(SensitiveDataSanitizer.isSafeGatewayBaseUrl("https://api.openai.com"))
        assertTrue(SensitiveDataSanitizer.isSafeGatewayBaseUrl("https://openrouter.ai/api"))
        assertTrue(SensitiveDataSanitizer.isSafeGatewayBaseUrl("http://127.0.0.1:4096"))
        assertTrue(SensitiveDataSanitizer.isSafeGatewayBaseUrl("http://10.0.2.2:11434"))
    }

    @Test
    fun aiGatewayParserAndJsonDepthGuardSurviveHostilePayloads() {
        val corpus = hostileStrings + randomFuzzStrings(202L, 180)
        corpus.forEach { raw ->
            AiGatewayEngine.parseDraftJson("TutorExplanation", raw, listOf("User Input"))
            SafeJsonSupport.exceedsJsonNestingDepth(raw)
        }
        val deepJson = "{\"a\":".repeat(250) + "1" + "}".repeat(250)
        assertTrue(SafeJsonSupport.exceedsJsonNestingDepth(deepJson))
        val malformed = AiGatewayEngine.parseDraftJson("CaptureClassification", deepJson, listOf("User Input"))
        assertTrue(malformed is com.selfcarehero.nativeapp.domain.AiGatewayParseResult.Invalid)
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
                        if (sample.isNotBlank()) assertFalse(AiGatewayEngine.SAFE_MODEL_ID_REGEX.matches(sample))
                        SensitiveDataSanitizer.isSafeGatewayBaseUrl(sample)
                        SafeJsonSupport.exceedsJsonNestingDepth(sample)
                        AiGatewayEngine.parseDraftJson("TutorExplanation", sample, listOf("User Input"))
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
