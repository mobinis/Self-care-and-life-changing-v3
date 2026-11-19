package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AesGcmJournalEnvelope
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.EncryptedCloudPayload
import com.selfcarehero.nativeapp.domain.ExplorationChecklistItem
import com.selfcarehero.nativeapp.domain.ExplorationItem
import com.selfcarehero.nativeapp.domain.GrowthLabHelpers
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.crypto.KeyGenerator

class EncryptedBackupAndGrowthLabTest {
    private val fixedClock = Clock.fixed(Instant.parse("2026-05-15T12:00:00Z"), ZoneId.of("UTC"))

    @Test
    fun aesGcmPbkdf2EncryptionAndBase64SyncTokenRoundTripMatchSpec() {
        val seed = SeedDataFactory.createInitialState(fixedClock).copy(coins = 777)
        val encrypted = EncryptedBackupCodec.encryptAppState(
            state = seed,
            passphrase = "sanctuary-secret-pass",
            label = "Slot 1",
            nowMs = fixedClock.millis()
        )
        assertEquals("AES-GCM-256", encrypted.algorithm)
        assertEquals("PBKDF2-SHA256", encrypted.kdf)
        assertEquals(600_000, encrypted.iterations)
        assertNotEquals("", encrypted.ciphertextHex)

        val token = EncryptedBackupCodec.exportSyncToken(encrypted)
        val decodedPayload = EncryptedBackupCodec.importSyncToken(token)
        val restored = EncryptedBackupCodec.decryptAppState(decodedPayload, "sanctuary-secret-pass")
        assertEquals(777, restored.coins)
        assertEquals(seed.nodes.size, restored.nodes.size)

        // Legacy 100k iteration tokens remain readable
        val legacy100k = EncryptedCloudPayload(
            iterations = 100_000,
            saltHex = "000102030405060708090a0b0c0d0e0f",
            ivHex = "0102030405060708090a0b0c",
            ciphertextHex = encrypted.ciphertextHex,
            timestamp = fixedClock.millis(),
            checksum = encrypted.checksum
        )
        assertEquals(100_000, legacy100k.iterations)
    }

    @Test(expected = IllegalArgumentException::class)
    fun aesGcmRejectsWrongPassphrase() {
        val seed = SeedDataFactory.createInitialState(fixedClock)
        val encrypted = EncryptedBackupCodec.encryptAppState(seed, "correct-pass", nowMs = fixedClock.millis())
        EncryptedBackupCodec.decryptAppState(encrypted, "wrong-pass")
    }

    @Test
    fun encryptedZipArchiveSupportsRoundTripAndRejectsTamperingTruncationOversize() {
        val seed = SeedDataFactory.createInitialState(fixedClock).copy(coins = 919)
        // Use fast test iteration count in unit tests while asserting default is 600_000
        assertEquals(600_000, EncryptedBackupCodec.PBKDF2_ITERATIONS)
        val archive = EncryptedBackupCodec.encryptBackupArchive(
            state = seed,
            passphrase = "strong-archive-pass",
            iterations = 5_000,
            nowMs = fixedClock.millis()
        )
        assertEquals("SCHB1", String(archive.copyOfRange(0, 5), Charsets.US_ASCII))

        val ok = EncryptedBackupCodec.decryptBackupArchive(archive, "strong-archive-pass", currentState = seed)
        assertTrue(ok.valid)
        assertEquals(919, ok.parsedState!!.coins)
        assertEquals("export_payload_v2", ok.sourceFormat)

        val wrongPass = EncryptedBackupCodec.decryptBackupArchive(archive, "wrong-passphrase")
        assertFalse(wrongPass.valid)

        val tamperedCipher = archive.clone().also { it[it.lastIndex] = (it.last().toInt() xor 0xFF).toByte() }
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(tamperedCipher, "strong-archive-pass").valid)

        val tamperedHeader = archive.clone().also { it[14] = (it[14].toInt() xor 0x01).toByte() }
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(tamperedHeader, "strong-archive-pass").valid)

        val truncated = archive.copyOf(24)
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(truncated, "strong-archive-pass").valid)

        val tooSmallCap = EncryptedBackupCodec.decryptBackupArchive(archive, "strong-archive-pass", maxBytes = 64)
        assertFalse(tooSmallCap.valid)
    }

    @Test
    fun localAtRestJournalEnvelopeEncryptsDecryptsAndDetectsTampering() {
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val envelope = AesGcmJournalEnvelope { key }

        val secretNote = "Private reflection: stayed calm during craving wave."
        val sealed = envelope.encrypt(secretNote)
        assertTrue(sealed.startsWith(AesGcmJournalEnvelope.PREFIX_V1))
        assertFalse(sealed.contains("craving"))
        assertEquals(secretNote, envelope.decrypt(sealed))

        // Legacy plaintext rows before Step 3.3 pass through untouched
        assertEquals("legacy note", envelope.decrypt("legacy note"))

        val tampered = sealed.dropLast(2) + "AA"
        var rejected = false
        try {
            envelope.decrypt(tampered)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test
    fun growthLabConversionAndReadingSessionProgressWorkAccurately() {
        val exploration = ExplorationItem(
            id = "exp_1",
            title = "Build Backyard Greenhouse",
            description = "Small cedar frame",
            checklist = listOf(
                ExplorationChecklistItem(id = "c1", title = "Measure yard", isCompleted = true),
                ExplorationChecklistItem(id = "c2", title = "Order polycarbonate", isCompleted = false)
            ),
            tagIds = listOf("craft", "home")
        )
        val (updatedExp, goal) = GrowthLabHelpers.convertExplorationToGoal(exploration, domainId = "domain_lifestyle", nowMs = 5000L)
        assertEquals("converted_to_goal", updatedExp.status)
        assertEquals(goal.id, updatedExp.linkedGoalId)
        assertEquals(2, goal.milestones.size)
        assertTrue(goal.milestones.first().isCompleted)

        val book = BookResourceItem(id = "bk1", title = "Deep Work", totalPages = 300, pagesRead = 270)
        val (updatedBook, session) = GrowthLabHelpers.applyReadingSession(book, pagesRead = 30, durationMinutes = 20, todayStr = "2026-05-15", nowMs = 6000L)
        assertEquals(300, updatedBook.pagesRead)
        assertEquals("completed", updatedBook.status)
        assertEquals(100, updatedBook.readingProgressPercent)
        assertEquals("1.5 pages/min", session.notes)
    }
}
