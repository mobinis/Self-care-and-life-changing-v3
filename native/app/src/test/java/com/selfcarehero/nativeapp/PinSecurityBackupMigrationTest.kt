package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.PinAttemptLimiter
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.importexport.BackupSafManager
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class PinSecurityBackupMigrationTest {
    private val fixedClock = Clock.fixed(Instant.parse("2026-05-15T12:00:00Z"), ZoneId.of("UTC"))

    @Test
    fun pinSecurityProducesSaltedPbkdf2HashAndVerifiesLegacySha256() {
        val h1 = PinSecurity.hashPin("1234")
        val h2 = PinSecurity.hashPin("1234")
        assertTrue(h1.startsWith("v2\$${PinSecurity.PBKDF2_PIN_ITERATIONS}\$"))
        assertEquals(4, h1.split('$').size)
        assertNotEquals(h1, h2) // Random per-hash salt ensures unique outputs
        assertNotEquals("1234", h1)
        assertFalse(PinSecurity.isLegacyHash(h1))
        assertTrue(PinSecurity.verifyPin("1234", h1))
        assertFalse(PinSecurity.verifyPin("9999", h1))

        // Backward-compatible verification of legacy v1 SHA-256 hashes (auto-upgraded on login)
        val legacyHash = MessageDigest.getInstance("SHA-256")
            .digest(("bloomquest_salt_v1" + "1234").toByteArray(StandardCharsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        assertTrue(PinSecurity.isLegacyHash(legacyHash))
        assertTrue(PinSecurity.verifyPin("1234", legacyHash))
        assertFalse(PinSecurity.verifyPin("0000", legacyHash))
    }

    @Test
    fun pinAttemptLimiterAppliesExponentialCooldownAndResetsOnSuccess() {
        val t0 = 1_700_000_000_000L
        var state = PinLockoutState()

        // First 4 failures do not lock out
        repeat(4) {
            state = PinAttemptLimiter.recordFailure(state, t0)
            assertFalse(PinAttemptLimiter.isLockedOut(state, t0))
        }
        assertEquals(4, state.failedAttempts)

        // 5th -> 30s, 6th -> 60s, 7th -> 120s, 8th+ -> 300s (5m cap)
        state = PinAttemptLimiter.recordFailure(state, t0)
        assertTrue(PinAttemptLimiter.isLockedOut(state, t0))
        assertEquals(30, PinAttemptLimiter.remainingCooldownSeconds(state, t0))

        state = PinAttemptLimiter.recordFailure(state, t0)
        assertEquals(60, PinAttemptLimiter.remainingCooldownSeconds(state, t0))

        state = PinAttemptLimiter.recordFailure(state, t0)
        assertEquals(120, PinAttemptLimiter.remainingCooldownSeconds(state, t0))

        state = PinAttemptLimiter.recordFailure(state, t0)
        assertEquals(300, PinAttemptLimiter.remainingCooldownSeconds(state, t0))

        state = PinAttemptLimiter.recordFailure(state, t0)
        assertEquals(300, PinAttemptLimiter.remainingCooldownSeconds(state, t0))

        state = PinAttemptLimiter.recordFailure(state, t0)
        assertEquals(300, PinAttemptLimiter.remainingCooldownSeconds(state, t0))

        assertFalse(PinAttemptLimiter.isLockedOut(state, t0 + 301_000L))
        val cleared = PinAttemptLimiter.recordSuccess()
        assertEquals(0, cleared.failedAttempts)
        assertEquals(0L, cleared.lockedUntilEpochMs)
    }

    @Test
    fun databaseMigrationsPreserveVersionsThroughRoomV4() {
        assertEquals(1, AppDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, AppDatabase.MIGRATION_1_2.endVersion)
        assertEquals(2, AppDatabase.MIGRATION_2_3.startVersion)
        assertEquals(3, AppDatabase.MIGRATION_2_3.endVersion)
        assertEquals(3, AppDatabase.MIGRATION_3_4.startVersion)
        assertEquals(4, AppDatabase.MIGRATION_3_4.endVersion)
    }

    @Test
    fun deterministicChecksumAndExportPayloadRoundTripAreExact() {
        assertEquals(BackupEngine.computeDeterministicChecksum("hello"), BackupEngine.computeDeterministicChecksum("hello"))
        assertTrue(BackupEngine.computeDeterministicChecksum("hello").startsWith("chk_"))

        val seed = SeedDataFactory.createInitialState(fixedClock)
        val payload = BackupEngine.createExportPayload(seed, variantId = "native", nowMs = fixedClock.millis())
        val rawJson = SanctuaryJson.encodeToString(payload)

        val validation = BackupEngine.validateAndPrepareImport(rawJson, seed, fixedClock)
        assertTrue(validation.valid)
        assertEquals("export_payload_v2", validation.sourceFormat)
        assertEquals(true, validation.checksumVerified)
        assertEquals(seed.nodes.size, validation.parsedState!!.nodes.size)
        assertEquals(seed.connectedDomains!!.size, validation.parsedState!!.connectedDomains!!.size)
    }

    @Test
    fun importValidatesLegacyStorageBackupAndRawStateAndRejectsGarbage() {
        val seed = SeedDataFactory.createInitialState(fixedClock)
        val legacyChecksum = BackupEngine.computeLegacySnapshotChecksum(seed)
        val legacyWrapper = buildJsonObject {
            put("app", "SelfCare Hero")
            put("integrityChecksum", legacyChecksum)
            put("state", SanctuaryJson.encodeToJsonElement(AppState.serializer(), seed))
        }
        val legacyResult = BackupEngine.validateAndPrepareImport(
            legacyWrapper.toString(),
            AppState(v = 24, nodes = emptyList()),
            fixedClock
        )
        assertTrue(legacyResult.valid)
        assertEquals("storage_backup", legacyResult.sourceFormat)
        assertEquals(true, legacyResult.checksumVerified)
        assertTrue(legacyResult.inventoryDiff.any { it.key == "habits" && it.incoming > it.current })

        val rawResult = BackupEngine.validateAndPrepareImport(SanctuaryJson.encodeToString(seed), seed, fixedClock)
        assertTrue(rawResult.valid)
        assertEquals("raw_state", rawResult.sourceFormat)

        val corrupted = BackupEngine.validateAndPrepareImport("{\"not\":\"a backup\"}", seed, fixedClock)
        assertFalse(corrupted.valid)
        assertNotNull(corrupted.error)
    }

    @Test
    fun schemaMigrationV19ToV24PreservesExistingDataWithoutLoss() {
        val oldV19 = AppState(
            v = 19,
            nodes = listOf(NodeItem(id = "custom_h", p = "body", e = "🏃", n = "Run")),
            connectedTasks = listOf(ConnectedTask(id = "ct_old", title = "Legacy Task", isBacklog = true)),
            multiDayAlarms = listOf(MultiDayAlarm(id = "mda_old", label = "Morning", deliveryMode = null)),
            lowEnergyMode = true,
            lowEnergyEssentialIds = listOf("custom_h"),
            coins = 99
        )
        val migrated = BackupEngine.migrateToLatest(oldV19, fixedClock)
        assertEquals(24, migrated.v)
        assertEquals(99, migrated.coins)
        assertEquals(14, migrated.connectedDomains?.size)
        assertTrue(migrated.timeBlocks!!.any { it.id == "ct_old" })
        assertEquals("normal", migrated.multiDayAlarms!!.first().deliveryMode)
        assertEquals(true, migrated.mvdModeEnabled)
        assertTrue(migrated.learnedItems!!.isNotEmpty())
        assertTrue(migrated.quietHourSchedules!!.isNotEmpty())
    }

    @Test
    fun pinSecurityRejectsMalformedHashesAndSafSanitizesPathTraversalSegments() {
        assertFalse(PinSecurity.verifyPin("1234", "v2\$100\$deadbeef\$deadbeef")) // below min iterations
        assertFalse(PinSecurity.verifyPin("1234", "v2\$9999999\$deadbeef\$deadbeef")) // above max iterations
        assertFalse(PinSecurity.verifyPin("1234", "v2\$210000\$not_hex\$abcd"))
        assertFalse(PinSecurity.verifyPin("1234", "v2\$210000\$deadbeef")) // wrong segment count

        assertEquals("icons", BackupSafManager.sanitizeStorageSegment("../../icons", "fallback"))
        assertEquals("fallback", BackupSafManager.sanitizeStorageSegment("../../../..", "fallback"))
        assertEquals("alarm_tone_1", BackupSafManager.sanitizeStorageSegment("alarm/tone:1", "asset"))
    }
}
