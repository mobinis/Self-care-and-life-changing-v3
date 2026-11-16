package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.ExplorationChecklistItem
import com.selfcarehero.nativeapp.domain.ExplorationItem
import com.selfcarehero.nativeapp.domain.GrowthLabHelpers
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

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
        assertEquals(100_000, encrypted.iterations)
        assertNotEquals("", encrypted.ciphertextHex)

        val token = EncryptedBackupCodec.exportSyncToken(encrypted)
        val decodedPayload = EncryptedBackupCodec.importSyncToken(token)
        val restored = EncryptedBackupCodec.decryptAppState(decodedPayload, "sanctuary-secret-pass")
        assertEquals(777, restored.coins)
        assertEquals(seed.nodes.size, restored.nodes.size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun aesGcmRejectsWrongPassphrase() {
        val seed = SeedDataFactory.createInitialState(fixedClock)
        val encrypted = EncryptedBackupCodec.encryptAppState(seed, "correct-pass", nowMs = fixedClock.millis())
        EncryptedBackupCodec.decryptAppState(encrypted, "wrong-pass")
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
