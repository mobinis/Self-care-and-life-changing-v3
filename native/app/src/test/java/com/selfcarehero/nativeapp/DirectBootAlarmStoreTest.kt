package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.DirectBootAlarmCodec
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectBootAlarmStoreTest {

    @Test
    fun serializeDeserializeCapsPrunesAndDropsPersonalMessages() {
        val now = 1_700_000_000_000L
        val secretNote = "PRIVATE_JOURNAL_NOTE_DO_NOT_LEAK"
        val instances = (1..30).map { idx ->
            val offsetMs = if (idx == 1) -5_000L else idx * 60_000L // idx=1 is already expired
            ScheduledAlarmInstance(
                uniqueKey = "mda:alarm_$idx",
                sourceId = "alarm_$idx",
                sourceType = "multi_day_alarm",
                requestCode = idx,
                title = "Routine #$idx",
                message = secretNote,
                triggerAtEpochMs = now + offsetMs,
                deliveryMode = if (idx % 2 == 0) "hard" else "normal",
                snoozeDurationMinutes = 5,
                category = "routine",
                soundPreset = "chime",
                customAudioUrl = "/data/user/0/private/ringtone.mp3",
                vibrationPattern = "continuous"
            )
        }

        val raw = DirectBootAlarmCodec.serialize(instances, nowMs = now)
        assertFalse(raw.contains(secretNote))
        assertFalse(raw.contains("alarm_1\""))

        val snapshots = DirectBootAlarmCodec.deserializeSnapshots(raw, nowMs = now)
        assertEquals(DirectBootAlarmCodec.MAX_STORED_ITEMS, snapshots.size)
        assertTrue(snapshots.zipWithNext().all { (a, b) -> a.triggerAtEpochMs <= b.triggerAtEpochMs })

        // Restoring into ScheduledAlarmInstance strips CE ringtone paths cleanly
        val restored = DirectBootAlarmCodec.toScheduledInstances(raw, nowMs = now)
        assertEquals(DirectBootAlarmCodec.MAX_STORED_ITEMS, restored.size)
        restored.forEach {
            assertNull(it.customAudioUrl)
            assertFalse(it.message.contains(secretNote))
        }

        // Passing malformed JSON reports explicit corruption instead of masquerading as empty state
        val corrupt = DirectBootAlarmCodec.deserializeSnapshotsResult("{not-valid-json", nowMs = now)
        assertTrue(corrupt is DirectBootAlarmCodec.DecodeResult.Corrupt)
    }
}
