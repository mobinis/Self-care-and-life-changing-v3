package com.selfcarehero.nativeapp.alarms

import android.content.Context
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.io.File

@Serializable
data class DirectBootAlarmSnapshot(
    val version: Int = 1,
    val updatedAtMs: Long = 0L,
    val instances: List<ScheduledAlarmInstance> = emptyList()
)

object DirectBootAlarmCodec {
    const val DEFAULT_MAX_CACHED_ALARMS = 32

    fun buildSnapshot(
        instances: List<ScheduledAlarmInstance>,
        nowMs: Long,
        maxItems: Int = DEFAULT_MAX_CACHED_ALARMS
    ): DirectBootAlarmSnapshot {
        val futureInstances = instances
            .filter { it.triggerAtEpochMs >= nowMs - 60_000L }
            .sortedBy { it.triggerAtEpochMs }
            .distinctBy { it.uniqueKey }
            .take(maxItems.coerceAtLeast(1))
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

    fun upcomingForReschedule(
        snapshot: DirectBootAlarmSnapshot,
        nowMs: Long
    ): List<ScheduledAlarmInstance> {
        return snapshot.instances
            .filter { it.triggerAtEpochMs >= nowMs - 15_000L }
            .sortedBy { it.triggerAtEpochMs }
    }
}

/**
 * Device-protected storage copy of the next scheduled alarms so LOCKED_BOOT_COMPLETED can
 * restore alarms on Android after reboot before the user first unlocks the screen.
 */
class DeviceProtectedAlarmStore(
    private val storeFile: File
) {
    constructor(context: Context) : this(resolveDeviceProtectedFile(context))

    @Synchronized
    fun savePlan(
        instances: List<ScheduledAlarmInstance>,
        nowMs: Long = System.currentTimeMillis(),
        maxItems: Int = DirectBootAlarmCodec.DEFAULT_MAX_CACHED_ALARMS
    ): DirectBootAlarmSnapshot {
        val snapshot = DirectBootAlarmCodec.buildSnapshot(instances, nowMs, maxItems)
        writeSnapshotAtomic(snapshot)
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

    private fun writeSnapshotAtomic(snapshot: DirectBootAlarmSnapshot) {
        runCatching {
            storeFile.parentFile?.mkdirs()
            val encoded = DirectBootAlarmCodec.encode(snapshot)
            val tmpFile = File(storeFile.parentFile, "${storeFile.name}.tmp")
            tmpFile.writeText(encoded)
            if (!tmpFile.renameTo(storeFile)) {
                storeFile.writeText(encoded)
                tmpFile.delete()
            }
        }
    }

    companion object {
        const val STORE_FILENAME = "direct_boot_alarm_snapshot.json"

        fun resolveDeviceProtectedFile(context: Context): File {
            val deviceContext = context.createDeviceProtectedStorageContext()
            return File(deviceContext.noBackupFilesDir, STORE_FILENAME)
        }
    }
}
