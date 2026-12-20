package com.selfcarehero.nativeapp.alarms

import android.content.Context
import android.util.Log
import androidx.core.util.AtomicFile
import com.selfcarehero.nativeapp.domain.AlarmInstanceStateMachine
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encodeToString
import java.io.File

@Serializable
data class DirectBootAlarmSnapshot(
    val version: Int = 1,
    val updatedAtMs: Long = 0L,
    val instances: List<ScheduledAlarmInstance> = emptyList()
)

@Serializable
data class DirectBootEventEntry(
    val timestampMs: Long,
    val alarmId: String,
    val eventType: String,
    val detail: String = ""
)

object DirectBootAlarmCodec {
    const val DEFAULT_MAX_CACHED_ALARMS = 32
    const val DEFAULT_MAX_EVENTS = 40
    const val CATCH_UP_DELAY_MS = 8_000L

    fun buildSnapshot(
        instances: List<ScheduledAlarmInstance>,
        nowMs: Long,
        maxItems: Int = DEFAULT_MAX_CACHED_ALARMS
    ): DirectBootAlarmSnapshot {
        val futureInstances = instances
            .filter {
                it.triggerAtEpochMs >= nowMs - AlarmInstanceStateMachine.DEFAULT_MISSED_GRACE_MS &&
                    it.uniqueKey.isNotBlank()
            }
            .sortedBy { it.triggerAtEpochMs }
            .distinctBy { it.uniqueKey }
            .take(maxItems.coerceAtLeast(1))
            .map { inst ->
                val deAudioUrl = inst.customAudioUrl?.takeIf {
                    it.contains("no_backup", ignoreCase = true) || it.startsWith("de://")
                }
                inst.copy(
                    title = inst.title.take(64).ifBlank { "Scheduled Alarm" },
                    message = if (inst.deliveryMode == "hard" || inst.deliveryMode == "intrusive") {
                        "Scheduled lock-screen alarm"
                    } else {
                        "Scheduled reminder"
                    },
                    customAudioUrl = deAudioUrl
                )
            }
        return DirectBootAlarmSnapshot(
            version = 1,
            updatedAtMs = nowMs,
            instances = futureInstances
        )
    }

    fun encode(snapshot: DirectBootAlarmSnapshot): String {
        return SanctuaryJson.encodeToString(snapshot)
    }

    fun decode(raw: String?): DirectBootAlarmSnapshot {
        if (raw.isNullOrBlank()) return DirectBootAlarmSnapshot()
        return runCatching {
            SanctuaryJson.decodeFromString(DirectBootAlarmSnapshot.serializer(), raw)
        }.getOrDefault(DirectBootAlarmSnapshot())
    }

    fun encodeEvents(events: List<DirectBootEventEntry>): String {
        return SanctuaryJson.encodeToString(ListSerializer(DirectBootEventEntry.serializer()), events)
    }

    fun decodeEvents(raw: String?): List<DirectBootEventEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            SanctuaryJson.decodeFromString(ListSerializer(DirectBootEventEntry.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    fun upcomingForReschedule(
        snapshot: DirectBootAlarmSnapshot,
        nowMs: Long,
        missedGraceMs: Long = AlarmInstanceStateMachine.DEFAULT_MISSED_GRACE_MS,
        catchUpDelayMs: Long = CATCH_UP_DELAY_MS
    ): List<ScheduledAlarmInstance> {
        return snapshot.instances
            .filter { it.triggerAtEpochMs >= nowMs - missedGraceMs }
            .map { inst ->
                if (inst.triggerAtEpochMs <= nowMs + 2_000L) {
                    inst.copy(triggerAtEpochMs = nowMs + catchUpDelayMs)
                } else {
                    inst
                }
            }
            .sortedBy { it.triggerAtEpochMs }
    }
}

/**
 * Device-protected storage copy of the next scheduled alarms AND pre-unlock alarm/boot logs
 * so LOCKED_BOOT_COMPLETED can restore alarms and record events before the user first unlocks.
 */
class DeviceProtectedAlarmStore(
    private val storeFile: File,
    private val eventsFile: File = File(storeFile.parentFile ?: File("."), EVENTS_FILENAME)
) {
    constructor(context: Context) : this(
        storeFile = resolveDeviceProtectedFile(context),
        eventsFile = resolveDeviceProtectedEventsFile(context)
    )

    fun savePlan(
        instances: List<ScheduledAlarmInstance>,
        nowMs: Long = System.currentTimeMillis(),
        maxItems: Int = DirectBootAlarmCodec.DEFAULT_MAX_CACHED_ALARMS
    ): DirectBootAlarmSnapshot = synchronized(fileLock) {
        val snapshot = DirectBootAlarmCodec.buildSnapshot(instances, nowMs, maxItems)
        writeAtomic(storeFile, DirectBootAlarmCodec.encode(snapshot))
        snapshot
    }

    fun upsertSingleInstance(
        instance: ScheduledAlarmInstance,
        nowMs: Long = System.currentTimeMillis()
    ): DirectBootAlarmSnapshot = synchronized(fileLock) {
        val current = loadSnapshotLocked().instances.filterNot { it.uniqueKey == instance.uniqueKey }
        val snapshot = DirectBootAlarmCodec.buildSnapshot(current + instance, nowMs, DirectBootAlarmCodec.DEFAULT_MAX_CACHED_ALARMS)
        writeAtomic(storeFile, DirectBootAlarmCodec.encode(snapshot))
        snapshot
    }

    fun removeByKey(
        uniqueKey: String,
        nowMs: Long = System.currentTimeMillis()
    ): DirectBootAlarmSnapshot = synchronized(fileLock) {
        val current = loadSnapshotLocked().instances.filterNot { it.uniqueKey == uniqueKey }
        val snapshot = DirectBootAlarmCodec.buildSnapshot(current, nowMs, DirectBootAlarmCodec.DEFAULT_MAX_CACHED_ALARMS)
        writeAtomic(storeFile, DirectBootAlarmCodec.encode(snapshot))
        snapshot
    }

    fun loadSnapshot(): DirectBootAlarmSnapshot = synchronized(fileLock) {
        loadSnapshotLocked()
    }

    private fun loadSnapshotLocked(): DirectBootAlarmSnapshot {
        val atomicFile = AtomicFile(storeFile)
        val raw = runCatching {
            val bytes = atomicFile.readFully()
            if (bytes.size > MAX_DE_FILE_BYTES) return DirectBootAlarmSnapshot()
            bytes.toString(Charsets.UTF_8)
        }.getOrNull()
        return DirectBootAlarmCodec.decode(raw)
    }

    fun loadUpcoming(nowMs: Long = System.currentTimeMillis()): List<ScheduledAlarmInstance> = synchronized(fileLock) {
        DirectBootAlarmCodec.upcomingForReschedule(loadSnapshotLocked(), nowMs)
    }

    fun appendEvent(
        alarmId: String,
        eventType: String,
        detail: String = "",
        timestampMs: Long = System.currentTimeMillis()
    ) = synchronized(fileLock) {
        val current = loadEventsLocked()
        val updated = (current + DirectBootEventEntry(timestampMs, alarmId, eventType, detail))
            .takeLast(DirectBootAlarmCodec.DEFAULT_MAX_EVENTS)
        writeAtomic(eventsFile, DirectBootAlarmCodec.encodeEvents(updated))
    }

    fun peekEvents(): List<DirectBootEventEntry> = synchronized(fileLock) {
        loadEventsLocked()
    }

    /**
     * Removes only events that have already been durably flushed to Room (up to maxTimestampMs /
     * exact entry matches), preserving any newer events appended concurrently while flushing.
     */
    fun clearEventsMatching(flushed: List<DirectBootEventEntry>): Unit = synchronized(fileLock) {
        if (flushed.isEmpty()) return
        val current = loadEventsLocked()
        if (current.isEmpty()) return
        val remaining = current.toMutableList()
        for (entry in flushed) {
            remaining.remove(entry)
        }
        if (remaining.isEmpty()) {
            runCatching { eventsFile.delete() }
            runCatching { File(eventsFile.parentFile, "${eventsFile.name}.bak").delete() }
        } else {
            writeAtomic(eventsFile, DirectBootAlarmCodec.encodeEvents(remaining))
        }
    }

    fun drainEvents(): List<DirectBootEventEntry> = synchronized(fileLock) {
        val events = loadEventsLocked()
        if (events.isNotEmpty()) {
            runCatching { eventsFile.delete() }
            runCatching { File(eventsFile.parentFile, "${eventsFile.name}.bak").delete() }
        }
        events
    }

    private fun loadEventsLocked(): List<DirectBootEventEntry> {
        val atomicFile = AtomicFile(eventsFile)
        val raw = runCatching {
            val bytes = atomicFile.readFully()
            if (bytes.size > MAX_DE_FILE_BYTES) return emptyList()
            bytes.toString(Charsets.UTF_8)
        }.getOrNull()
        return DirectBootAlarmCodec.decodeEvents(raw)
    }

    private fun writeAtomic(target: File, encoded: String): Boolean {
        val parent = target.parentFile ?: File(".")
        if (!parent.exists() && !parent.mkdirs() && !parent.isDirectory) {
            Log.w("DeviceProtectedStore", "Could not create directory for ${target.name}")
            return false
        }
        val atomicFile = AtomicFile(target)
        var fos: java.io.FileOutputStream? = null
        var committed = false
        return try {
            fos = atomicFile.startWrite()
            val bytes = encoded.toByteArray(Charsets.UTF_8)
            fos.write(bytes)
            fos.flush()
            atomicFile.finishWrite(fos)
            committed = true
            true
        } catch (e: Exception) {
            if (!committed && fos != null) {
                runCatching { atomicFile.failWrite(fos) }
            }
            Log.w("DeviceProtectedStore", "Atomic write failed for ${target.name}: ${e.javaClass.simpleName}")
            false
        }
    }

    companion object {
        const val STORE_FILENAME = "direct_boot_alarm_snapshot.json"
        const val EVENTS_FILENAME = "direct_boot_alarm_events.json"
        const val MAX_DE_FILE_BYTES = 512_000L
        private val fileLock = Any()

        fun resolveDeviceProtectedFile(context: Context): File {
            val deviceContext = context.createDeviceProtectedStorageContext()
            return File(deviceContext.noBackupFilesDir, STORE_FILENAME)
        }

        fun resolveDeviceProtectedEventsFile(context: Context): File {
            val deviceContext = context.createDeviceProtectedStorageContext()
            return File(deviceContext.noBackupFilesDir, EVENTS_FILENAME)
        }
    }
}
