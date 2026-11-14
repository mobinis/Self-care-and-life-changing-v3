package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class PinSecurityBackupMigrationTest {
    private val fixedClock = Clock.fixed(Instant.parse("2026-05-15T12:00:00Z"), ZoneId.of("UTC"))

    @Test
    fun pinSecurityProducesSaltedSha256Hash() {
        val h1 = PinSecurity.hashPin("1234")
        val h2 = PinSecurity.hashPin("1234")
        assertEquals(64, h1.length)
        assertEquals(h1, h2)
        assertNotEquals("1234", h1)
        assertTrue(PinSecurity.verifyPin("1234", h1))
        assertFalse(PinSecurity.verifyPin("9999", h1))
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
}
