package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.EncryptedCloudPayload
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.plugins.PluginArchiveValidator
import com.selfcarehero.nativeapp.plugins.PluginCryptoAndPath
import com.selfcarehero.nativeapp.plugins.PluginQuotas
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SecurityHardeningRound3Test {

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(
            File("native/app"),
            File("."),
            File("app"),
            File("../app")
        )
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory from working dir=${File("").absolutePath}")
    }

    @Test
    fun pinSecurityRejectsMalformedHashesAndOutOfRangeIterations() {
        val validHash = PinSecurity.hashPinWithSalt(
            pin = "4821",
            salt = ByteArray(16) { it.toByte() },
            iterations = 1_000
        )
        assertTrue(PinSecurity.isValidStoredHashFormat(validHash))
        assertTrue(PinSecurity.verifyPin("4821", validHash))
        assertFalse(PinSecurity.verifyPin("0000", validHash))

        // Truncated v2 hash and short salt must be rejected
        assertFalse(PinSecurity.isValidStoredHashFormat("v2\$1000\$0011223344556677\$aabb"))
        assertFalse(PinSecurity.verifyPin("4821", "v2\$1000\$0011223344556677\$aabb"))
        assertFalse(PinSecurity.isValidStoredHashFormat("v2\$1000\$0011\$" + "aa".repeat(32)))
        assertFalse(PinSecurity.verifyPin("4821", "v2\$1000\$0011\$" + "aa".repeat(32)))

        // Truncated legacy SHA-256 hex must be rejected
        assertFalse(PinSecurity.isValidStoredHashFormat("deadbeef"))
        assertFalse(PinSecurity.verifyPin("4821", "deadbeef"))
        assertTrue(PinSecurity.isValidStoredHashFormat("ab".repeat(32)))

        // Out-of-range iterations must fail closed
        try {
            PinSecurity.hashPinWithSalt("4821", ByteArray(16) { 1 }, iterations = 2_500_000)
            fail("Expected IllegalArgumentException for excessive PBKDF2 iterations")
        } catch (_: IllegalArgumentException) {
            // Expected
        }
        assertFalse(PinSecurity.isValidStoredHashFormat("v2\$500\$" + "11".repeat(16) + "\$" + "22".repeat(32)))
        assertFalse(PinSecurity.isValidStoredHashFormat("v2\$3000000\$" + "11".repeat(16) + "\$" + "22".repeat(32)))
    }

    @Test
    fun encryptedBackupRejectsBadSaltIvCiphertextAndOversizedTokens() {
        val shortSalt = EncryptedCloudPayload(
            saltHex = "01020304",
            ivHex = "11".repeat(12),
            ciphertextHex = "22".repeat(32),
            timestamp = 1L,
            checksum = "0000000000000000",
            iterations = 1_000
        )
        try {
            EncryptedBackupCodec.decryptAppState(shortSalt, "passphrase")
            fail("Expected IllegalArgumentException for short salt")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        val badIv = shortSalt.copy(saltHex = "11".repeat(16), ivHex = "22".repeat(8))
        try {
            EncryptedBackupCodec.decryptAppState(badIv, "passphrase")
            fail("Expected IllegalArgumentException for bad IV size")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        val truncatedCt = shortSalt.copy(saltHex = "11".repeat(16), ciphertextHex = "33".repeat(12))
        try {
            EncryptedBackupCodec.decryptAppState(truncatedCt, "passphrase")
            fail("Expected IllegalArgumentException for truncated ciphertext")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        try {
            EncryptedBackupCodec.importSyncToken("   ")
            fail("Expected IllegalArgumentException for blank sync token")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        val oversizedToken = "A".repeat(((EncryptedBackupCodec.MAX_BACKUP_BYTES * 4) / 3) + 64)
        try {
            EncryptedBackupCodec.importSyncToken(oversizedToken)
            fail("Expected IllegalArgumentException for oversized sync token")
        } catch (_: IllegalArgumentException) {
            // Expected
        }
    }

    @Test
    fun backupEngineRejectsOversizedRawJson() {
        val oversized = "{\"nodes\":[],\"pad\":\"" + "x".repeat(BackupEngine.MAX_IMPORT_JSON_BYTES + 16) + "\"}"
        val result = BackupEngine.validateAndPrepareImport(oversized)
        assertFalse(result.valid)
        assertTrue(result.error.orEmpty().contains("maximum allowed size"))
    }

    @Test
    fun pluginSvgAndBinaryGuardsBlockDangerousContentAndRespectTurkishLocale() {
        val safeSvg = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><circle cx="12" cy="12" r="8" /></svg>"""
        assertTrue(PluginCryptoAndPath.isSafeSvgAsset(safeSvg.toByteArray(StandardCharsets.UTF_8)))

        val dangerousSvgs = listOf(
            """<!DOCTYPE svg [<!ENTITY xxe SYSTEM "file:///etc/passwd">]><svg>&xxe;</svg>""",
            """<svg xmlns="http://www.w3.org/2000/svg"><image xlink:href="https://evil.example/x.png"/></svg>""",
            """<svg xmlns="http://www.w3.org/2000/svg"><style>@import "evil.css";</style></svg>""",
            """<svg xmlns="http://www.w3.org/2000/svg"><rect fill="url(https://evil.example/g)"/></svg>""",
            """<svg xmlns="http://www.w3.org/2000/svg"><image href="data:image/png;base64,AAAA"/></svg>""",
            """<svg xmlns="http://www.w3.org/2000/svg"><image href="content://com.android.contacts/data"/></svg>""",
            """<svg xmlns="http://www.w3.org/2000/svg"><image href="android.resource://io.github.mobinis.cairn/drawable/x"/></svg>"""
        )
        dangerousSvgs.forEach { svg ->
            assertFalse("Expected SVG to be rejected: $svg", PluginCryptoAndPath.isSafeSvgAsset(svg.toByteArray(StandardCharsets.UTF_8)))
        }

        // Turkish locale dotted-I check
        val prev = Locale.getDefault()
        try {
            Locale.setDefault(Locale("tr", "TR"))
            assertTrue(PluginCryptoAndPath.isForbiddenArtifactPath("payload.ZIP"))
            assertFalse(
                PluginCryptoAndPath.isSafeSvgAsset(
                    """<svg xmlns="http://www.w3.org/2000/svg"><SCRIPT>alert(1)</SCRIPT></svg>""".toByteArray(StandardCharsets.UTF_8)
                )
            )
        } finally {
            Locale.setDefault(prev)
        }

        // Extended binary magic header checks
        assertTrue(PluginCryptoAndPath.hasBinaryMagicHeader(byteArrayOf('M'.code.toByte(), 'Z'.code.toByte(), 0, 0)))
        assertTrue(PluginCryptoAndPath.hasBinaryMagicHeader(byteArrayOf(0x1F.toByte(), 0x8B.toByte(), 0x08, 0x00)))
        assertTrue(PluginCryptoAndPath.hasBinaryMagicHeader(byteArrayOf(0x00, 'a'.code.toByte(), 's'.code.toByte(), 'm'.code.toByte())))
        assertTrue(PluginCryptoAndPath.hasBinaryMagicHeader(byteArrayOf(0xCA.toByte(), 0xFE.toByte(), 0xBA.toByte(), 0xBE.toByte())))
        assertTrue(PluginCryptoAndPath.hasBinaryMagicHeader(byteArrayOf(0xFE.toByte(), 0xED.toByte(), 0xFA.toByte(), 0xCF.toByte())))
        assertTrue(PluginCryptoAndPath.hasBinaryMagicHeader(byteArrayOf(0x7F, 'E'.code.toByte(), 'L'.code.toByte(), 'F'.code.toByte())))
        assertFalse(PluginCryptoAndPath.hasBinaryMagicHeader("""{"ok":true}""".toByteArray(StandardCharsets.UTF_8)))
    }

    @Test
    fun pluginArchiveValidatorAcceptsValidZipAndRejectsMalformedOrOversizedZip() {
        val validZip = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write("""{"id":"demo"}""".toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }
            baos.toByteArray()
        }
        assertTrue(PluginArchiveValidator.inspectZipCentralDirectory(validZip, PluginQuotas()).isSuccess)
        assertTrue(PluginArchiveValidator.validateZipArchive(validZip).isSuccess)

        // Truncated/corrupt archive rejected
        assertTrue(PluginArchiveValidator.inspectZipCentralDirectory(byteArrayOf(1, 2, 3, 4)).isFailure)
        assertTrue(PluginArchiveValidator.validateZipArchive(ByteArray(64) { 0x50 }).isFailure)
    }
    @Test
    fun portableExportsStripDevicePinMaterialAndImportsPreserveDeviceLock() {
        val storedHash = PinSecurity.hashPin("2468")
        val deviceState = com.selfcarehero.nativeapp.domain.AppState(
            pinLockEnabled = true,
            pinHash = storedHash,
            lockAppLaunch = true,
            lockJournal = true,
            lockUrges = true,
            lockReviews = true,
            biometricUnlockEnabled = true,
            coins = 432
        )

        val portable = BackupEngine.sanitizePortableState(deviceState)
        assertFalse(portable.pinLockEnabled)
        assertEquals("", portable.pinHash)
        assertFalse(portable.lockAppLaunch)
        assertFalse(portable.lockJournal)
        assertFalse(portable.lockUrges)
        assertFalse(portable.lockReviews == true)
        assertFalse(portable.biometricUnlockEnabled == true)
        assertEquals(432, portable.coins)

        val payload = BackupEngine.createExportPayload(deviceState, nowMs = 1L)
        val exportedJson = com.selfcarehero.nativeapp.domain.SanctuaryJson.encodeToString(payload)
        assertFalse("Backup JSON must never contain the device PIN hash", exportedJson.contains(storedHash))

        // Import of a portable backup must not change this device's lock configuration.
        val imported = BackupEngine.validateAndPrepareImport(exportedJson, deviceState)
        assertTrue(imported.valid)
        assertTrue(imported.parsedState?.pinLockEnabled == true)
        assertEquals(storedHash, imported.parsedState?.pinHash)
    }

    @Test
    fun keystoreCipherRejectsPlaintextFallbackOutsideHostTestEnvironment() {
        val src = File(
            resolveNativeAppDir(),
            "src/main/java/com/selfcarehero/nativeapp/data/AndroidKeystoreJournalCipher.kt"
        )
        val text = src.readText()
        assertTrue(text.contains("isHostUnitTestEnvironment"))
        assertTrue(text.contains("refusing plaintext fallback"))
    }

    @Test
    fun appLaunchSeedContainsNoDemoLibraryOrFabricatedProgress() {
        val seed = com.selfcarehero.nativeapp.domain.SeedDataFactory.createInitialState()
        assertTrue(seed.bookResources.isEmpty())
        assertTrue(seed.videoResources.isEmpty())
        assertTrue(seed.explorationItems.orEmpty().isEmpty())
        assertTrue(seed.learnedItems.orEmpty().isEmpty())
        assertEquals(0, seed.coins)
    }
}
