package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.alarms.DeviceProtectedAlarmStore
import com.selfcarehero.nativeapp.alarms.DirectBootAlarmCodec
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import org.junit.Assert.assertEquals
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
            val store = DeviceProtectedAlarmStore(file)
            val nowMs = 1_700_000_000_000L

            val past = sampleInstance("past", nowMs - 120_000L)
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
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun corruptJsonDegradesGracefullyWithoutThrowing() {
        val tempDir = Files.createTempDirectory("direct_boot_corrupt_test").toFile()
        try {
            val file = tempDir.resolve("corrupt.json")
            file.writeText("{not-valid-json")
            val store = DeviceProtectedAlarmStore(file)
            val decoded = store.loadSnapshot()
            assertTrue(decoded.instances.isEmpty())
            assertTrue(DirectBootAlarmCodec.decode("").instances.isEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
