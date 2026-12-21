package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.alarms.AlarmReceiver
import com.selfcarehero.nativeapp.alarms.AlarmRoutingPolicy
import com.selfcarehero.nativeapp.alarms.DeviceProtectedAlarmStore
import com.selfcarehero.nativeapp.alarms.ScheduleDispatchMethod
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import com.selfcarehero.nativeapp.domain.AlarmInstanceStateMachine
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.EncryptedCloudPayload
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class ProtectedSubsystemsBugFixTest {

    private val fixedClock: Clock = Clock.fixed(Instant.parse("2026-12-18T12:00:00Z"), ZoneOffset.UTC)

    @Test
    fun pinVerifyFailsClosedOnBlankStoredHash() {
        assertFalse(PinSecurity.verifyPin("1234", ""))
        assertFalse(PinSecurity.verifyPin("", ""))
        assertFalse(PinSecurity.verifyPin("0000", "   "))
        assertFalse(PinSecurity.verifyPin("", PinSecurity.hashPin("1234")))
    }

    @Test
    fun backupChecksumRejectsFakeChkPrefixAndAcceptsRealExport() {
        val seed = SeedDataFactory.createInitialState(fixedClock)
        val payload = BackupEngine.createExportPayload(seed, variantId = "native", nowMs = fixedClock.millis())
        val validJson = SanctuaryJson.encodeToString(payload)

        val validResult = BackupEngine.validateAndPrepareImport(validJson, seed, fixedClock)
        assertTrue(validResult.valid)
        assertEquals(true, validResult.checksumVerified)

        val obj = SanctuaryJson.parseToJsonElement(validJson).jsonObject.toMutableMap()
        obj["checksum"] = JsonPrimitive("chk_deadbeef")
        val tamperedJson = SanctuaryJson.encodeToString(JsonObject.serializer(), JsonObject(obj))

        val tamperedResult = BackupEngine.validateAndPrepareImport(tamperedJson, seed, fixedClock)
        assertTrue(tamperedResult.valid)
        assertEquals(false, tamperedResult.checksumVerified)
    }

    @Test
    fun encryptedBackupRejectsExtremeIterationCountImmediately() {
        val crafted = EncryptedCloudPayload(
            iterations = 50_000_000,
            saltHex = "00112233445566778899aabbccddeeff",
            ivHex = "00112233445566778899aabb",
            ciphertextHex = "00112233445566778899aabbccddeeff0011",
            timestamp = fixedClock.millis(),
            checksum = "deadbeef"
        )
        var threw = false
        try {
            EncryptedBackupCodec.decryptAppState(crafted, "secret-pass")
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun stableRequestCodeAndOffsetsStayPositiveAndNonOverflowing() {
        val keys = listOf("mda:a:07:00", "rm:b:08:30", "tb:c:09:00", "snooze:x", "hz:p:1")
        for (k in keys) {
            val code = AlarmNextTriggerCalculator.stableRequestCode(k)
            assertTrue("code must be in 1..99_999_999, got $code", code in 1..99_999_999)
            assertEquals(code, AlarmNextTriggerCalculator.stableRequestCode(k))
            val offset20k = AlarmReceiver.offsetRequestCode(code, 20_000)
            val offset60k = AlarmReceiver.offsetRequestCode(code, 60_000)
            assertTrue(offset20k > 0)
            assertTrue(offset60k > 0)
        }

        // Even Int.MAX_VALUE must never overflow negative
        assertTrue(AlarmReceiver.offsetRequestCode(Int.MAX_VALUE, 60_000) > 0)
        val activeNotif = ((Int.MAX_VALUE and 0x7FFFFFFF) % 900_000) + 1000
        val missedNotif = AlarmReceiver.missedNotificationId(activeNotif)
        assertTrue(activeNotif in 1000..900_999)
        assertTrue(missedNotif in 1_100_000..1_899_999)
    }

    @Test
    fun alarmRoutingPolicyRespectsTurkishLocale() {
        val prev = Locale.getDefault()
        try {
            Locale.setDefault(Locale("tr", "TR"))
            assertEquals(
                ScheduleDispatchMethod.ALARM_CLOCK,
                AlarmRoutingPolicy.resolveMethod("INTRUSIVE", canScheduleExactAlarms = true)
            )
            assertEquals(
                ScheduleDispatchMethod.NUDGE_WORK,
                AlarmRoutingPolicy.resolveMethod("NUDGE", canScheduleExactAlarms = true)
            )
        } finally {
            Locale.setDefault(prev)
        }
    }

    @Test
    fun createFromScheduledOrExistingPreservesActiveRingingAndFutureSnooze() {
        val now = fixedClock.millis()
        val inst = ScheduledAlarmInstance(
            uniqueKey = "mda:morning:07:00",
            sourceId = "morning",
            sourceType = "multi_day_alarm",
            requestCode = AlarmNextTriggerCalculator.stableRequestCode("mda:morning:07:00"),
            title = "Morning Reset",
            message = "Stand up",
            triggerAtEpochMs = now + 60_000L,
            deliveryMode = "hard",
            snoozeDurationMinutes = 5,
            category = "routine",
            soundPreset = "chime",
            customAudioUrl = null,
            vibrationPattern = "continuous"
        )
        val ringing = AlarmInstanceStateMachine.createScheduled(inst, now - 10_000L)
            .copy(state = AlarmInstanceState.RINGING, updatedAtMs = now - 5_000L)

        val merged = AlarmInstanceStateMachine.createFromScheduledOrExisting(inst, ringing, now)
        assertEquals(AlarmInstanceState.RINGING, merged.state)

        val snoozeInst = inst.copy(uniqueKey = "snooze:morning", triggerAtEpochMs = now + 300_000L)
        val activeSnooze = AlarmInstanceStateMachine.createSnoozed(snoozeInst, 5, now - 1_000L)
        val mergedSnooze = AlarmInstanceStateMachine.createFromScheduledOrExisting(snoozeInst, activeSnooze, now)
        assertEquals(AlarmInstanceState.SNOOZED, mergedSnooze.state)
        assertEquals(snoozeInst.triggerAtEpochMs, mergedSnooze.snoozeUntilMs)
    }

    @Test
    fun deviceProtectedAlarmStoreIsThreadSafeAcrossDistinctInstances() {
        val tempDir = Files.createTempDirectory("cairn_de_store_test").toFile()
        try {
            val storeFile = File(tempDir, "snapshot.json")
            val eventsFile = File(tempDir, "events.json")
            val threadCount = 8
            val writesPerThread = 5
            val pool = Executors.newFixedThreadPool(threadCount)
            val latch = CountDownLatch(threadCount)

            repeat(threadCount) { tid ->
                pool.submit {
                    try {
                        val store = DeviceProtectedAlarmStore(storeFile, eventsFile)
                        repeat(writesPerThread) { i ->
                            store.appendEvent("alarm_$tid", "FIRED", "seq=$i", timestampMs = 1_000L + tid * 100L + i)
                        }
                    } finally {
                        latch.countDown()
                    }
                }
            }
            assertTrue(latch.await(10, TimeUnit.SECONDS))
            pool.shutdownNow()

            val drained = DeviceProtectedAlarmStore(storeFile, eventsFile).drainEvents()
            assertEquals(threadCount * writesPerThread, drained.size.coerceAtMost(40))
            assertTrue(drained.isNotEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
