package com.selfcarehero.nativeapp.qa

import com.selfcarehero.nativeapp.data.AndroidKeystoreJournalCipher
import com.selfcarehero.nativeapp.domain.AesGcmJournalEnvelope
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.DirectAiTransportClient
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.MediaValidationPolicy
import com.selfcarehero.nativeapp.domain.MediaValidationResult
import com.selfcarehero.nativeapp.domain.PinAttemptLimiter
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.domain.SafeExternalLinkPolicy
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.TimeBlockingAlmanacEngine
import com.selfcarehero.nativeapp.domain.harness.McpErrorCodes
import com.selfcarehero.nativeapp.domain.harness.McpProtocolKernel
import com.selfcarehero.nativeapp.domain.harness.UniversalToolCallParser
import com.selfcarehero.nativeapp.importexport.BackupSafManager
import com.selfcarehero.nativeapp.plugins.PluginCryptoAndPath
import com.selfcarehero.nativeapp.plugins.PluginTextSanitizer
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.Base64

/**
 * Category F — Security, Privacy, Encryption, Backup & Offline-First QA Suite
 * (32 distinct tests: CAIRN-SEC-001 .. CAIRN-SEC-032).
 */
class CairnSecurityPrivacyAndBackupQaSuiteTest {

    private val fixedClock = Clock.fixed(Instant.parse("2026-12-18T12:00:00Z"), ZoneId.of("UTC"))
    private val nowMs = 1_797_595_200_000L

    private fun mainSrcRoot(): File =
        if (File("src/main/java/com/selfcarehero/nativeapp").exists()) File("src/main/java/com/selfcarehero/nativeapp")
        else File("native/app/src/main/java/com/selfcarehero/nativeapp")

    // ==================== PIN AUTH & RATE LIMITING (SEC-001 .. SEC-008) ====================

    /** CAIRN-SEC-001 */
    @Test
    fun cairnSec001_pinHashUsesPbkdf2V2FormatWithUniqueRandomSalts() {
        val h1 = PinSecurity.hashPinWithSalt("1234", ByteArray(16) { it.toByte() }, iterations = 10_000)
        val h2 = PinSecurity.hashPinWithSalt("1234", ByteArray(16) { (it + 1).toByte() }, iterations = 10_000)
        assertTrue(h1.startsWith("v2\$"))
        assertNotEquals(h1, h2)
        assertTrue(PinSecurity.verifyPin("1234", h1))
        assertFalse(PinSecurity.verifyPin("4321", h1))
    }

    /** CAIRN-SEC-002 */
    @Test
    fun cairnSec002_pinVerifyRejectsBlankAndMalformedStoredHashes() {
        assertFalse(PinSecurity.verifyPin("1234", ""))
        assertFalse(PinSecurity.verifyPin("1234", "v2\$not_an_int\$aa\$bb"))
        assertFalse(PinSecurity.isValidStoredHashFormat("v2\$50\$0011223344556677\$00"))
    }

    /** CAIRN-SEC-003 */
    @Test
    fun cairnSec003_pinLimiterAllowsFourFreeAttemptsThenLocksExponentially() {
        var st = PinLockoutState()
        for (i in 1..4) {
            st = PinAttemptLimiter.recordFailure(st, nowMs)
            assertFalse("Attempt $i should not lock yet", PinAttemptLimiter.isLockedOut(st, nowMs))
        }
        st = PinAttemptLimiter.recordFailure(st, nowMs) // 5th -> 30s
        assertTrue(PinAttemptLimiter.isLockedOut(st, nowMs))
        assertEquals(30, PinAttemptLimiter.remainingCooldownSeconds(st, nowMs))
        st = PinAttemptLimiter.recordFailure(st, nowMs) // 6th -> 60s
        assertEquals(60, PinAttemptLimiter.remainingCooldownSeconds(st, nowMs))
    }

    /** CAIRN-SEC-004 */
    @Test
    fun cairnSec004_pinLimiterCapsLockoutAgainstClockRollbackDoS() {
        val farFutureLock = PinLockoutState(failedAttempts = 8, lockedUntilEpochMs = nowMs + 86_400_000L * 365)
        assertEquals(PinAttemptLimiter.MAX_LOCKOUT_MS, PinAttemptLimiter.remainingCooldownMs(farFutureLock, nowMs))
    }

    /** CAIRN-SEC-005 */
    @Test
    fun cairnSec005_pinLimiterResetsCompletelyOnSuccess() {
        val cleared = PinAttemptLimiter.recordSuccess()
        assertEquals(0, cleared.failedAttempts)
        assertEquals(0L, cleared.lockedUntilEpochMs)
    }

    /** CAIRN-SEC-006 */
    @Test
    fun cairnSec006_pinSecurityEnforcesMinimumSaltAndIterationBounds() {
        assertTrue(runCatching { PinSecurity.hashPinWithSalt("1234", ByteArray(4), 10_000) }.isFailure)
        assertTrue(runCatching { PinSecurity.hashPinWithSalt("1234", ByteArray(16), 10) }.isFailure)
    }

    /** CAIRN-SEC-007 */
    @Test
    fun cairnSec007_aesGcmJournalEnvelopePrefixContractPreserved() {
        assertEquals("enc_v1:", AesGcmJournalEnvelope.PREFIX_V1)
    }

    /** CAIRN-SEC-008 */
    @Test
    fun cairnSec008_keystoreCipherFailsClosedWhenAndroidKeyStoreProviderPresent() {
        val cipherFile = File(mainSrcRoot(), "data/AndroidKeystoreJournalCipher.kt")
        val text = cipherFile.readText()
        assertTrue(text.contains("throw SecurityException("))
        assertTrue(text.contains("KeyPermanentlyInvalidatedException"))

        val cipher = AndroidKeystoreJournalCipher()
        assertTrue(runCatching { cipher.decrypt("enc_v1:!!!not-base64!!!") }.isFailure)
        val truncatedB64 = Base64.getEncoder().encodeToString(ByteArray(8) { 7 })
        assertTrue(runCatching { cipher.decrypt("enc_v1:$truncatedB64") }.isFailure)
    }

    // ==================== ENCRYPTED BACKUP & ARCHIVE SECURITY (SEC-009 .. SEC-016) ====================

    /** CAIRN-SEC-009 */
    @Test
    fun cairnSec009_encryptedBackupArchiveRoundTripSucceedsWithCorrectPassphrase() {
        val state = SeedDataFactory.createInitialState(fixedClock).copy(coins = 314)
        val bytes = EncryptedBackupCodec.encryptBackupArchive(state, "StrongPass#2026!", iterations = 10_000, nowMs = nowMs)
        val res = EncryptedBackupCodec.decryptBackupArchive(bytes, "StrongPass#2026!")
        assertTrue(res.valid)
        assertEquals(314, res.parsedState?.coins)
    }

    /** CAIRN-SEC-010 */
    @Test
    fun cairnSec010_encryptedBackupArchiveRejectsWrongPassphrase() {
        val state = SeedDataFactory.createInitialState(fixedClock)
        val bytes = EncryptedBackupCodec.encryptBackupArchive(state, "RightPass!99", iterations = 10_000, nowMs = nowMs)
        val res = EncryptedBackupCodec.decryptBackupArchive(bytes, "WrongPass!99")
        assertFalse(res.valid)
    }

    /** CAIRN-SEC-011 */
    @Test
    fun cairnSec011_encryptedBackupArchiveRejectsSingleBitCiphertextTampering() {
        val state = SeedDataFactory.createInitialState(fixedClock)
        val bytes = EncryptedBackupCodec.encryptBackupArchive(state, "TamperCheck#1", iterations = 10_000, nowMs = nowMs)
        val tampered = bytes.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0x01).toByte()
        val res = EncryptedBackupCodec.decryptBackupArchive(tampered, "TamperCheck#1")
        assertFalse(res.valid)
    }

    /** CAIRN-SEC-012 */
    @Test
    fun cairnSec012_encryptedBackupArchiveRejectsTruncatedBytes() {
        val res = EncryptedBackupCodec.decryptBackupArchive(ByteArray(12) { 1 }, "Pass#1234")
        assertFalse(res.valid)
    }

    /** CAIRN-SEC-013 */
    @Test
    fun cairnSec013_encryptedBackupArchiveRejectsOversizedPayload() {
        val big = ByteArray(1024)
        val res = EncryptedBackupCodec.decryptBackupArchive(big, "Pass#1234", maxBytes = 128)
        assertFalse(res.valid)
    }

    /** CAIRN-SEC-014 */
    @Test
    fun cairnSec014_encryptedAppStateRoundTripWorksOffline() {
        val st = SeedDataFactory.createInitialState(fixedClock)
        val payload = EncryptedBackupCodec.encryptAppState(st, "OfflineKey#2026", nowMs = nowMs)
        val decoded = EncryptedBackupCodec.decryptAppState(payload, "OfflineKey#2026")
        assertEquals(st.coins, decoded.coins)
    }

    /** CAIRN-SEC-015 */
    @Test
    fun cairnSec015_backupImportEnforcesMaxByteLimitAgainstOom() {
        assertEquals(25 * 1024 * 1024, BackupEngine.MAX_IMPORT_JSON_BYTES)
    }

    /** CAIRN-SEC-016 */
    @Test
    fun cairnSec016_backupSafManagerSanitizesPathTraversalStorageSegments() {
        val safe = BackupSafManager.sanitizeStorageSegment("../../etc/passwd", "fallback")
        assertFalse(safe.contains(".."))
        assertFalse(safe.contains("/"))
    }

    // ==================== URL, PATH TRAVERSAL, MEDIA & NETWORK HARDENING (SEC-017 .. SEC-032) ====================

    /** CAIRN-SEC-017 */
    @Test
    fun cairnSec017_safeExternalLinkPolicyBlocksJavascriptFileAndIntentSchemes() {
        assertNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("javascript:alert(1)"))
        assertNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("file:///etc/passwd"))
        assertNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("intent://evil#Intent;end"))
        assertNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("content://com.selfcarehero.nativeapp/private"))
    }

    /** CAIRN-SEC-018 */
    @Test
    fun cairnSec018_safeExternalLinkPolicyBlocksCredentialedAndBlankUrls() {
        assertNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("https://user:pass@example.com"))
        assertNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("   "))
    }

    /** CAIRN-SEC-019 */
    @Test
    fun cairnSec019_safeExternalLinkPolicyAllowsCleanHttpsUrls() {
        val clean = SafeExternalLinkPolicy.normalizeSafeHttpUrl("https://en.wikipedia.org/wiki/Habit")
        assertEquals("https://en.wikipedia.org/wiki/Habit", clean)
    }

    /** CAIRN-SEC-020 */
    @Test
    fun cairnSec020_pluginPathNormalizerBlocksZipSlipTraversalAndNullBytes() {
        assertNull(PluginCryptoAndPath.normalizeRelativePath("../manifest.json"))
        assertNull(PluginCryptoAndPath.normalizeRelativePath("/etc/passwd"))
        assertNull(PluginCryptoAndPath.normalizeRelativePath("a\\..\\b.json"))
        assertNull(PluginCryptoAndPath.normalizeRelativePath("manifest.json\u0000.png"))
        assertEquals("manifest.json", PluginCryptoAndPath.normalizeRelativePath("manifest.json"))
    }

    /** CAIRN-SEC-021 */
    @Test
    fun cairnSec021_directAiTransportNeverPutsGeminiApiKeyInQueryString() {
        val url = DirectAiTransportClient.buildGeminiUrl("https://generativelanguage.googleapis.com", "gemini-2.5-flash")
        val headers = DirectAiTransportClient.buildGeminiHeaders("AIzaFakeKeyForTestOnly")
        assertFalse(url.contains("key="))
        assertEquals("AIzaFakeKeyForTestOnly", headers["x-goog-api-key"])
    }

    /** CAIRN-SEC-022 */
    @Test
    fun cairnSec022_cloudAiHubRejectsSsrfLoopbackAndMetadataEndpoints() {
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://127.0.0.1/api"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://169.254.169.254/latest/meta-data"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("http://example.com/api"))
    }

    /** CAIRN-SEC-023 */
    @Test
    fun cairnSec023_mediaValidationRejectsExecutableMimeAndOversizedAudio() {
        val badMime = MediaValidationPolicy.validateAudioDescriptor("application/x-sh", "evil.sh", 100L)
        val tooBig = MediaValidationPolicy.validateAudioDescriptor("audio/mpeg", "huge.mp3", MediaValidationPolicy.MAX_AUDIO_BYTES + 1L)
        assertTrue(badMime is MediaValidationResult.Invalid)
        assertTrue(tooBig is MediaValidationResult.Invalid)
    }

    /** CAIRN-SEC-024 */
    @Test
    fun cairnSec024_mediaValidationRejectsOversizedOrZeroDimensionIcons() {
        assertNotNull(MediaValidationPolicy.validateIconDimensions(0, 0))
        assertNotNull(MediaValidationPolicy.validateIconDimensions(8192, 8192))
        assertNull(MediaValidationPolicy.validateIconDimensions(256, 256))
    }

    /** CAIRN-SEC-025 */
    @Test
    fun cairnSec025_zeroDeprecatedWeakCryptoAlgorithmsInMainSource() {
        val weak = Regex("""getInstance\s*\(\s*"(MD5|SHA-1|DES|AES/ECB)""")
        val offenders = mainSrcRoot().walkTopDown().filter { it.isFile && it.extension == "kt" && weak.containsMatchIn(it.readText()) }.map { it.name }.toList()
        assertTrue("Weak crypto found: $offenders", offenders.isEmpty())
    }

    /** CAIRN-SEC-026 */
    @Test
    fun cairnSec026_zeroTlsTrustAllBypassInMainSource() {
        val offenders = mainSrcRoot().walkTopDown().filter { it.isFile && it.extension == "kt" && it.readText().contains("X509TrustManager") }.map { it.name }.toList()
        assertTrue("Custom TrustManager bypass found: $offenders", offenders.isEmpty())
    }

    /** CAIRN-SEC-027 */
    @Test
    fun cairnSec027_zeroDynamicCodeLoadingOrRuntimeExecInMainSource() {
        val forbidden = Regex("""(\b(DexClassLoader|PathClassLoader|ProcessBuilder)\s*\(|Runtime\.getRuntime\(\)\.exec\s*\()""")
        val offenders = mainSrcRoot().walkTopDown().filter { f ->
            f.isFile && f.extension == "kt" && f.readLines().any { l -> !l.trimStart().startsWith("//") && forbidden.containsMatchIn(l) }
        }.map { it.name }.toList()
        assertTrue("Forbidden dynamic execution found: $offenders", offenders.isEmpty())
    }

    /** CAIRN-SEC-028 */
    @Test
    fun cairnSec028_zeroHardcodedSecretsOrApiKeysInMainSource() {
        val secretPat = Regex("""(AIza[0-9A-Za-z_-]{35}|sk-proj-[0-9A-Za-z_-]{20,}|ghp_[0-9A-Za-z]{36})""")
        val offenders = mainSrcRoot().walkTopDown().filter { it.isFile && it.extension == "kt" && secretPat.containsMatchIn(it.readText()) }.map { it.name }.toList()
        assertTrue("Hardcoded secret pattern found: $offenders", offenders.isEmpty())
    }

    /** CAIRN-SEC-029 */
    @Test
    fun cairnSec029_zeroDestructiveRoomCallsOrSqlConcatenationInMainSource() {
        val sqlDanger = Regex("""(fallbackToDestructiveMigration|clearAllTables|DROP\s+TABLE|DROP\s+COLUMN)""")
        val offenders = mainSrcRoot().walkTopDown().filter { f ->
            f.isFile && f.extension == "kt" && f.readLines().any { l -> !l.trimStart().startsWith("//") && !l.trimStart().startsWith("*") && sqlDanger.containsMatchIn(l) }
        }.map { it.name }.toList()
        assertTrue("Destructive Room/SQL pattern found: $offenders", offenders.isEmpty())
    }

    /** CAIRN-SEC-030 */
    @Test
    fun cairnSec030_zeroTelemetryOrAnalyticsSdkDependenciesInGradle() {
        val gradle = if (File("build.gradle.kts").exists()) File("build.gradle.kts") else File("native/app/build.gradle.kts")
        val text = gradle.readText().lowercase()
        assertFalse(text.contains("firebase-analytics"))
        assertFalse(text.contains("crashlytics"))
        assertFalse(text.contains("mixpanel"))
        assertFalse(text.contains("amplitude"))
    }

    /** CAIRN-SEC-031 */
    @Test
    fun cairnSec031_zeroUnboundedReadBytesCallsAcrossMainSource() {
        val offenders = mainSrcRoot().walkTopDown().filter { f ->
            f.isFile && f.extension == "kt" && f.readText().contains(".readBytes()")
        }.map { it.name }.toList()
        assertTrue("Unbounded .readBytes() found: $offenders", offenders.isEmpty())
    }

    /** CAIRN-SEC-032 */
    @Test
    fun cairnSec032_aiMcpKernelBlocksHardAlarmMutations() {
        val lockedArgs = buildJsonObject {
            put("title", "Morning medicine")
            put("deliveryMode", "hard")
            put("hardAlarmEnabled", true)
        }
        assertTrue(McpProtocolKernel.isHardAlarmMutationAttempt("create_gentle_reminder", lockedArgs))
        val rpc = """{"jsonrpc":"2.0","id":77,"method":"tools/call","params":{"name":"create_gentle_reminder","arguments":{"deliveryMode":"wakeup","hardAlarmEnabled":true}}}"""
        val response = McpProtocolKernel.dispatchJsonRpc(
            rawJson = rpc,
            state = SeedDataFactory.createInitialState(fixedClock),
            allowWrite = true
        )
        val errorObj = response["error"]?.jsonObject
        assertNotNull("Hard alarm mutation must return JSON-RPC error", errorObj)
        assertEquals(McpErrorCodes.SAFETY_LOCKED.toString(), errorObj!!["code"]?.jsonPrimitive?.content)
    }

    /** CAIRN-SEC-033 */
    @Test
    fun cairnSec033_customLoopbackHostRejectsUserInfoSpoofing() {
        val spoofed = com.selfcarehero.nativeapp.domain.CustomCloudPlatformSpec(
            id = "spoof",
            label = "Spoof",
            baseUrl = "http://127.0.0.1@evil.example/v1",
            apiKeyEnvVar = "OPENAI_API_KEY",
            defaultModelId = "m1"
        )
        val merged = com.selfcarehero.nativeapp.domain.CloudAiHubEngine.mergeCatalogWithCustomRegistry(
            baseCatalog = com.selfcarehero.nativeapp.domain.CloudAiHubEngine.defaultCatalog(),
            customPlatforms = listOf(spoofed),
            customModels = emptyList()
        )
        val spec = merged.providers.firstOrNull { it.id == "spoof" }
        assertNotNull(spec)
        assertFalse("Userinfo URL must not be treated as local_no_auth", spec!!.authModes.contains("local_no_auth"))
    }

    /** CAIRN-SEC-034 */
    @Test
    fun cairnSec034_pluginFixtureRunnerUsesZeroUnsafeJsonCasts() {
        val file = mainSrcRoot().walkTopDown().firstOrNull { it.name == "PluginLifecycleAndRuntime.kt" }
        assertNotNull(file)
        val src = file!!.readText()
        assertFalse(src.contains(".jsonObject"))
        assertFalse(src.contains(".jsonArray"))
        assertFalse(src.contains(".jsonPrimitive"))
        assertTrue(PluginTextSanitizer.containsUnsafeMarkupOrUri("<script>alert(1)</script>"))
        assertTrue(PluginTextSanitizer.escapeFormulaPrefix("=cmd|' /C calc'!A0").startsWith("'"))
    }

    /** CAIRN-SEC-035 */
    @Test
    fun cairnSec035_almanacViewsGuardAllLocalDateParseCalls() {
        val file = mainSrcRoot().walkTopDown().firstOrNull { it.name == "TimeBlockingAlmanacViews.kt" }
        assertNotNull(file)
        val lines = file!!.readLines()
        val unguarded = lines.mapIndexedNotNull { idx, line ->
            if (line.contains("LocalDate.parse(") && !line.contains("runCatching")) idx + 1 else null
        }
        assertTrue("Unguarded LocalDate.parse lines: $unguarded", unguarded.isEmpty())
        assertTrue(TimeBlockingAlmanacEngine.detectOverlaps(emptyList(), "not-a-date").isEmpty())
        assertEquals(0, TimeBlockingAlmanacEngine.heatLevelForMinutes(0, hasRestProtection = false))
    }

    /** CAIRN-SEC-036 */
    @Test
    fun cairnSec036_universalToolCallParserGuardsSubstringBounds() {
        val tooLong = "x".repeat(UniversalToolCallParser.MAX_INPUT_CHARS + 5)
        assertNotNull(UniversalToolCallParser.parse(tooLong).rejectedReason)

        val nullInjected = "Thought: test\u0000\nAction: inspect_today_overview\nAction Input: {}"
        assertNotNull(UniversalToolCallParser.parse(nullInjected).rejectedReason)

        val deepNest = "{".repeat(McpProtocolKernel.MAX_JSON_NESTING_DEPTH + 10) + "}".repeat(McpProtocolKernel.MAX_JSON_NESTING_DEPTH + 10)
        val deepParsed = UniversalToolCallParser.parse(deepNest)
        assertTrue(deepParsed.toolCalls.isEmpty())

        val edgeReact = UniversalToolCallParser.parse("Action: inspect_today_overview\nAction Input: ")
        assertEquals(1, edgeReact.toolCalls.size)
    }
}
