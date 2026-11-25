package com.selfcarehero.nativeapp.alarms

import android.content.Context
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

    @Synchronized
    fun savePlan(
        instances: List<ScheduledAlarmInstance>,
        nowMs: Long = System.currentTimeMillis(),
        maxItems: Int = DirectBootAlarmCodec.DEFAULT_MAX_CACHED_ALARMS
    ): DirectBootAlarmSnapshot {
        val snapshot = DirectBootAlarmCodec.buildSnapshot(instances, nowMs, maxItems)
        writeAtomic(storeFile, DirectBootAlarmCodec.encode(snapshot))
        return snapshot
    }

    @Synchronized
    fun upsertSingleInstance(
        instance: ScheduledAlarmInstance,
        nowMs: Long = System.currentTimeMillis()
    ): DirectBootAlarmSnapshot {
        val current = loadSnapshot().instances.filterNot { it.uniqueKey == instance.uniqueKey }
        return savePlan(current + instance, nowMs)
    }

    @Synchronized
    fun removeByKey(uniqueKey: String, nowMs: Long = System.currentTimeMillis()): DirectBootAlarmSnapshot {
        val current = loadSnapshot().instances.filterNot { it.uniqueKey == uniqueKey }
        return savePlan(current, nowMs)
    }

    @Synchronized
    fun loadSnapshot(): DirectBootAlarmSnapshot {
        if (!storeFile.exists()) return DirectBootAlarmSnapshot()
        val raw = runCatching { storeFile.readText() }.getOrNull()
        return DirectBootAlarmCodec.decode(raw)
    }

    @Synchronized
    fun loadUpcoming(nowMs: Long = System.currentTimeMillis()): List<ScheduledAlarmInstance> {
        return DirectBootAlarmCodec.upcomingForReschedule(loadSnapshot(), nowMs)
    }

    @Synchronized
    fun appendEvent(
        alarmId: String,
        eventType: String,
        detail: String = "",
        timestampMs: Long = System.currentTimeMillis()
    ) {
        val current = loadEventsLocked()
        val updated = (current + DirectBootEventEntry(timestampMs, alarmId, eventType, detail))
            .takeLast(DirectBootAlarmCodec.DEFAULT_MAX_EVENTS)
        writeAtomic(eventsFile, DirectBootAlarmCodec.encodeEvents(updated))
    }

    @Synchronized
    fun drainEvents(): List<DirectBootEventEntry> {
        val events = loadEventsLocked()
        if (events.isNotEmpty()) {
            runCatching { eventsFile.delete() }
        }
        return events
    }

    private fun loadEventsLocked(): List<DirectBootEventEntry> {
        if (!eventsFile.exists()) return emptyList()
        val raw = runCatching { eventsFile.readText() }.getOrNull()
        return DirectBootAlarmCodec.decodeEvents(raw)
    }

    private fun writeAtomic(target: File, encoded: String) {
        runCatching {
            target.parentFile?.mkdirs()
            val tmpFile = File(target.parentFile, "${target.name}.tmp")
            tmpFile.writeText(encoded)
            if (!tmpFile.renameTo(target)) {
                target.writeText(encoded)
                tmpFile.delete()
            }
        }
    }

    companion object {
        const val STORE_FILENAME = "direct_boot_alarm_snapshot.json"
        const val EVENTS_FILENAME = "direct_boot_alarm_events.json"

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
