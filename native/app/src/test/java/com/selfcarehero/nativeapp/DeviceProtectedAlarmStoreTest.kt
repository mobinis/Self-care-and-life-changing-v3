package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.alarms.DeviceProtectedAlarmStore
import com.selfcarehero.nativeapp.alarms.DirectBootAlarmCodec
import com.selfcarehero.nativeapp.alarms.DirectBootLoadResult
import com.selfcarehero.nativeapp.domain.AlarmInstanceStateMachine
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class DeviceProtectedAlarmStoreTest {

    private fun sampleInstance(id: String, triggerAtMs: Long, mode: String = "hard") = ScheduledAlarmInstance(
        uniqueKey = "mda:$id:0",
        sourceId = id,
        sourceType = "multi_day_alarm",
        requestCode = id.hashCode(),
        title = "Alarm $id",
        message = "Wake up",
        triggerAtEpochMs = triggerAtMs,
        deliveryMode = mode,
        snoozeDurationMinutes = 5,
        category = "routine",
        soundPreset = "chime",
        customAudioUrl = null,
        vibrationPattern = "continuous"
    )

    @Test
    fun fileStoreRoundTripFiltersPastAndCapsSortedUpcomingInstances() {
        val tempDir = Files.createTempDirectory("direct_boot_store_test").toFile()
        try {
            val file = tempDir.resolve("direct_boot_alarm_snapshot.json")
            val store = DeviceProtectedAlarmStore(file, warnLogger = {})
            val nowMs = 1_700_000_000_000L

            val past = sampleInstance("past", nowMs - AlarmInstanceStateMachine.DEFAULT_MISSED_GRACE_MS - 1L)
            val second = sampleInstance("second", nowMs + 90_000L)
            val first = sampleInstance("first", nowMs + 30_000L)
            val dupFirst = sampleInstance("first", nowMs + 30_000L)

            val saved = store.savePlan(listOf(second, past, first, dupFirst), nowMs = nowMs)
            assertEquals(2, saved.instances.size)
            assertEquals("first", saved.instances[0].sourceId)
            assertEquals("second", saved.instances[1].sourceId)

            val upcomingAfterBootBeforeUnlock = store.loadUpcoming(nowMs + 10_000L)
            assertEquals(2, upcomingAfterBootBeforeUnlock.size)
            assertEquals("mda:first:0", upcomingAfterBootBeforeUnlock[0].uniqueKey)

            // Upsert snoozed alarm and verify removal cleans snapshot cleanly
            val snooze = sampleInstance("snooze_item", nowMs + 300_000L).copy(uniqueKey = "snooze:first")
            store.upsertSingleInstance(snooze, nowMs)
            assertEquals(3, store.loadSnapshot().instances.size)

            store.removeByKey("snooze:first", nowMs)
            assertEquals(2, store.loadSnapshot().instances.size)

            val privateInst = sampleInstance("privacy", nowMs + 120_000L).copy(
                message = "PRIVATE_JOURNAL_NOTE_DO_NOT_LEAK",
                customAudioUrl = "/data/user/0/private/ringtone.mp3"
            )
            val savedPrivacy = store.savePlan(listOf(privateInst), nowMs = nowMs)
            val snap = savedPrivacy.instances.single()
            assertTrue(!snap.message.contains("PRIVATE_JOURNAL_NOTE_DO_NOT_LEAK"))
            assertEquals(null, snap.customAudioUrl)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun corruptJsonDegradesGracefullyWithoutThrowing() {
        val tempDir = Files.createTempDirectory("direct_boot_corrupt_test").toFile()
        try {
            val rawCorruptJson = "{not-valid-json"
            val file = tempDir.resolve("corrupt.json")
            file.writeText(rawCorruptJson)
            val warnings = mutableListOf<String>()
            val store = DeviceProtectedAlarmStore(
                storeFile = file,
                warnLogger = { warnings.add(it) }
            )
            val result = store.loadSnapshotResult()
            assertTrue("Expected typed Corrupt result", result is DirectBootLoadResult.Corrupt)
            val quarantined = (result as DirectBootLoadResult.Corrupt).quarantinedFile
            assertNotNull("Expected corrupt primary bytes to be quarantined", quarantined)
            assertEquals(rawCorruptJson, quarantined!!.readText())
            assertEquals("Corrupt primary file must remain intact", rawCorruptJson, file.readText())
            assertTrue("Expected warning log on corruption/quarantine", warnings.isNotEmpty())
            assertTrue(DirectBootAlarmCodec.decodeResult("") is DirectBootLoadResult.Corrupt)
            assertTrue(DirectBootAlarmCodec.decodeResult(null) is DirectBootLoadResult.Missing)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun nearPastBootAlarmSchedulesSafeCatchUpAndPreUnlockEventsDrainOnce() {
        val tempDir = Files.createTempDirectory("direct_boot_catchup_test").toFile()
        try {
            val file = tempDir.resolve("direct_boot_alarm_snapshot.json")
            val eventsFile = tempDir.resolve("direct_boot_alarm_events.json")
            val store = DeviceProtectedAlarmStore(file, eventsFile)
            val armedAt = 1_700_000_000_000L
            val targetAt = armedAt + 180_000L
            val rebootCheckAt = targetAt + 45_000L // booted 45s after planned trigger

            val probe = sampleInstance("__selftest_reboot_3m", targetAt)
                .copy(uniqueKey = "__selftest_reboot_3m", sourceId = "__selftest_reboot_3m")
            store.upsertSingleInstance(probe, armedAt)

            val upcoming = store.loadUpcoming(rebootCheckAt)
            assertEquals(1, upcoming.size)
            assertEquals(rebootCheckAt + DirectBootAlarmCodec.CATCH_UP_DELAY_MS, upcoming.single().triggerAtEpochMs)

            store.appendEvent("boot_receiver", "rescheduled", "trigger=LOCKED_BOOT_COMPLETED;directBoot=1", rebootCheckAt)
            store.appendEvent("__selftest_reboot_3m", "fired", "mode=hard;preUnlock=true", rebootCheckAt + 8_000L)

            val drained = store.drainEvents()
            assertEquals(2, drained.size)
            assertEquals("boot_receiver", drained[0].alarmId)
            assertEquals("__selftest_reboot_3m", drained[1].alarmId)
            assertTrue(store.drainEvents().isEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
