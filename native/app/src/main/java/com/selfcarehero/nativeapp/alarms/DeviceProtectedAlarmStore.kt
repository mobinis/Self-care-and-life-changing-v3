package com.selfcarehero.nativeapp.alarms

import android.content.Context
import com.selfcarehero.nativeapp.domain.AlarmInstanceStateMachine
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encodeToString
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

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
            .filter { it.triggerAtEpochMs >= nowMs - 60_000L && it.uniqueKey.isNotBlank() }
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
        if (!storeFile.exists() || storeFile.length() > MAX_DE_FILE_BYTES) return DirectBootAlarmSnapshot()
        val raw = runCatching { storeFile.readText() }.getOrNull()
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

    fun drainEvents(): List<DirectBootEventEntry> = synchronized(fileLock) {
        val events = loadEventsLocked()
        if (events.isNotEmpty()) {
            runCatching { eventsFile.delete() }
        }
        events
    }

    private fun loadEventsLocked(): List<DirectBootEventEntry> {
        if (!eventsFile.exists() || eventsFile.length() > MAX_DE_FILE_BYTES) return emptyList()
        val raw = runCatching { eventsFile.readText() }.getOrNull()
        return DirectBootAlarmCodec.decodeEvents(raw)
    }

    private fun writeAtomic(target: File, encoded: String) {
        val parent = target.parentFile ?: File(".")
        val tmpFile = File(parent, "${target.name}.${UUID.randomUUID()}.tmp")
        try {
            parent.mkdirs()
            val bytes = encoded.toByteArray(Charsets.UTF_8)
            FileOutputStream(tmpFile).use { fos ->
                fos.write(bytes)
                fos.flush()
                fos.fd.sync()
            }
            if (!tmpFile.renameTo(target)) {
                // On filesystems where renameTo cannot overwrite an existing file, replace cleanly after removing target
                if (target.exists()) {
                    target.delete()
                }
                if (!tmpFile.renameTo(target)) {
                    throw java.io.IOException("Atomic rename failed for ${target.name}")
                }
            }
        } catch (_: Exception) {
            runCatching { tmpFile.delete() }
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
