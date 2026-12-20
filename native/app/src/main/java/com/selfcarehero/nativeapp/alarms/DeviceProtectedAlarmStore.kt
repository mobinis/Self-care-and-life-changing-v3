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
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException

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

sealed class DirectBootLoadResult<out T> {
    data object Missing : DirectBootLoadResult<Nothing>()
    data class Loaded<T>(
        val value: T,
        val recoveredFromBackup: Boolean = false
    ) : DirectBootLoadResult<T>()
    data class Corrupt(
        val reason: String,
        val quarantinedFile: File? = null
    ) : DirectBootLoadResult<Nothing>()
    data class Unreadable(val reason: String) : DirectBootLoadResult<Nothing>()
}

class DirectBootPersistenceException(
    message: String,
    cause: Throwable? = null
) : IOException(message, cause)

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
        return when (val result = decodeResult(raw)) {
            is DirectBootLoadResult.Loaded -> result.value
            else -> DirectBootAlarmSnapshot()
        }
    }

    fun decodeResult(raw: String?): DirectBootLoadResult<DirectBootAlarmSnapshot> {
        if (raw == null) return DirectBootLoadResult.Missing
        if (raw.isBlank()) return DirectBootLoadResult.Corrupt("Empty Direct Boot alarm snapshot payload.")
        return try {
            DirectBootLoadResult.Loaded(
                SanctuaryJson.decodeFromString(DirectBootAlarmSnapshot.serializer(), raw)
            )
        } catch (err: Exception) {
            DirectBootLoadResult.Corrupt("Malformed Direct Boot alarm snapshot JSON (${err.javaClass.simpleName}).")
        }
    }

    fun encodeEvents(events: List<DirectBootEventEntry>): String {
        return SanctuaryJson.encodeToString(ListSerializer(DirectBootEventEntry.serializer()), events)
    }

    fun decodeEvents(raw: String?): List<DirectBootEventEntry> {
        return when (val result = decodeEventsResult(raw)) {
            is DirectBootLoadResult.Loaded -> result.value
            else -> emptyList()
        }
    }

    fun decodeEventsResult(raw: String?): DirectBootLoadResult<List<DirectBootEventEntry>> {
        if (raw == null) return DirectBootLoadResult.Missing
        if (raw.isBlank()) return DirectBootLoadResult.Corrupt("Empty Direct Boot event journal payload.")
        return try {
            DirectBootLoadResult.Loaded(
                SanctuaryJson.decodeFromString(ListSerializer(DirectBootEventEntry.serializer()), raw)
            )
        } catch (err: Exception) {
            DirectBootLoadResult.Corrupt("Malformed Direct Boot event journal JSON (${err.javaClass.simpleName}).")
        }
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
 *
 * Guarantees:
 * - Failed AtomicFile writes are never reported as successful and leave the previous valid snapshot intact.
 * - Missing files are distinguished from Corrupt, oversized, and Unreadable files.
 * - Corrupt primary files attempt AtomicFile (.bak) backup recovery before declaring corruption.
 * - Unrecoverable corrupt bytes are quarantined without logging secrets or full user content.
 * - Corrupt or unreadable files are never silently overwritten with empty collections.
 */
class DeviceProtectedAlarmStore(
    private val storeFile: File,
    private val eventsFile: File = File(storeFile.parentFile ?: File("."), EVENTS_FILENAME),
    private val atomicWriteOverride: ((File, ByteArray) -> Boolean)? = null
) {
    constructor(context: Context) : this(
        storeFile = resolveDeviceProtectedFile(context),
        eventsFile = resolveDeviceProtectedEventsFile(context)
    )

    fun savePlan(
        instances: List<ScheduledAlarmInstance>,
        nowMs: Long = System.currentTimeMillis(),
        maxItems: Int = DirectBootAlarmCodec.DEFAULT_MAX_CACHED_ALARMS
    ): DirectBootAlarmSnapshot = trySavePlan(instances, nowMs, maxItems).getOrThrow()

    fun trySavePlan(
        instances: List<ScheduledAlarmInstance>,
        nowMs: Long = System.currentTimeMillis(),
        maxItems: Int = DirectBootAlarmCodec.DEFAULT_MAX_CACHED_ALARMS
    ): Result<DirectBootAlarmSnapshot> = synchronized(fileLock) {
        val snapshot = DirectBootAlarmCodec.buildSnapshot(instances, nowMs, maxItems)
        val encoded = DirectBootAlarmCodec.encode(snapshot)
        if (!writeAtomic(storeFile, encoded)) {
            return Result.failure(
                DirectBootPersistenceException("Failed to persist Direct Boot alarm snapshot to ${storeFile.name}.")
            )
        }
        Result.success(snapshot)
    }

    fun upsertSingleInstance(
        instance: ScheduledAlarmInstance,
        nowMs: Long = System.currentTimeMillis()
    ): DirectBootAlarmSnapshot = tryUpsertSingleInstance(instance, nowMs).getOrThrow()

    fun tryUpsertSingleInstance(
        instance: ScheduledAlarmInstance,
        nowMs: Long = System.currentTimeMillis()
    ): Result<DirectBootAlarmSnapshot> = synchronized(fileLock) {
        val existing = when (val loaded = loadSnapshotResultLocked()) {
            is DirectBootLoadResult.Missing -> emptyList()
            is DirectBootLoadResult.Loaded -> loaded.value.instances
            is DirectBootLoadResult.Corrupt -> {
                return Result.failure(
                    DirectBootPersistenceException(
                        "Cannot upsert into corrupt Direct Boot snapshot (${loaded.reason}); evidence preserved."
                    )
                )
            }
            is DirectBootLoadResult.Unreadable -> {
                return Result.failure(
                    DirectBootPersistenceException(
                        "Cannot upsert into unreadable Direct Boot snapshot (${loaded.reason})."
                    )
                )
            }
        }
        val current = existing.filterNot { it.uniqueKey == instance.uniqueKey }
        val snapshot = DirectBootAlarmCodec.buildSnapshot(
            current + instance,
            nowMs,
            DirectBootAlarmCodec.DEFAULT_MAX_CACHED_ALARMS
        )
        if (!writeAtomic(storeFile, DirectBootAlarmCodec.encode(snapshot))) {
            return Result.failure(
                DirectBootPersistenceException("Failed to persist Direct Boot alarm upsert to ${storeFile.name}.")
            )
        }
        Result.success(snapshot)
    }

    fun removeByKey(
        uniqueKey: String,
        nowMs: Long = System.currentTimeMillis()
    ): DirectBootAlarmSnapshot = tryRemoveByKey(uniqueKey, nowMs).getOrThrow()

    fun tryRemoveByKey(
        uniqueKey: String,
        nowMs: Long = System.currentTimeMillis()
    ): Result<DirectBootAlarmSnapshot> = synchronized(fileLock) {
        val existing = when (val loaded = loadSnapshotResultLocked()) {
            is DirectBootLoadResult.Missing -> emptyList()
            is DirectBootLoadResult.Loaded -> loaded.value.instances
            is DirectBootLoadResult.Corrupt -> {
                return Result.failure(
                    DirectBootPersistenceException(
                        "Cannot remove from corrupt Direct Boot snapshot (${loaded.reason}); evidence preserved."
                    )
                )
            }
            is DirectBootLoadResult.Unreadable -> {
                return Result.failure(
                    DirectBootPersistenceException(
                        "Cannot remove from unreadable Direct Boot snapshot (${loaded.reason})."
                    )
                )
            }
        }
        val current = existing.filterNot { it.uniqueKey == uniqueKey }
        val snapshot = DirectBootAlarmCodec.buildSnapshot(
            current,
            nowMs,
            DirectBootAlarmCodec.DEFAULT_MAX_CACHED_ALARMS
        )
        if (!writeAtomic(storeFile, DirectBootAlarmCodec.encode(snapshot))) {
            return Result.failure(
                DirectBootPersistenceException("Failed to persist Direct Boot alarm removal to ${storeFile.name}.")
            )
        }
        Result.success(snapshot)
    }

    fun loadSnapshot(): DirectBootAlarmSnapshot = synchronized(fileLock) {
        when (val result = loadSnapshotResultLocked()) {
            is DirectBootLoadResult.Loaded -> result.value
            else -> DirectBootAlarmSnapshot()
        }
    }

    fun loadSnapshotResult(): DirectBootLoadResult<DirectBootAlarmSnapshot> = synchronized(fileLock) {
        loadSnapshotResultLocked()
    }

    private fun loadSnapshotResultLocked(): DirectBootLoadResult<DirectBootAlarmSnapshot> {
        // Primary AtomicFile lookup handles missing primary -> .bak transparently.
        return loadWithRecovery(
            target = storeFile,
            atomicFile = AtomicFile(storeFile),
            label = "snapshot",
            decoder = DirectBootAlarmCodec::decodeResult
        )
    }

    fun loadUpcoming(nowMs: Long = System.currentTimeMillis()): List<ScheduledAlarmInstance> = synchronized(fileLock) {
        DirectBootAlarmCodec.upcomingForReschedule(loadSnapshot(), nowMs)
    }

    fun appendEvent(
        alarmId: String,
        eventType: String,
        detail: String = "",
        timestampMs: Long = System.currentTimeMillis()
    ): Boolean = tryAppendEvent(alarmId, eventType, detail, timestampMs).isSuccess

    fun tryAppendEvent(
        alarmId: String,
        eventType: String,
        detail: String = "",
        timestampMs: Long = System.currentTimeMillis()
    ): Result<Unit> = synchronized(fileLock) {
        val current = when (val loaded = loadEventsResultLocked()) {
            is DirectBootLoadResult.Missing -> emptyList()
            is DirectBootLoadResult.Loaded -> loaded.value
            is DirectBootLoadResult.Corrupt -> {
                return Result.failure(
                    DirectBootPersistenceException(
                        "Cannot append to corrupt Direct Boot event journal (${loaded.reason}); evidence preserved."
                    )
                )
            }
            is DirectBootLoadResult.Unreadable -> {
                return Result.failure(
                    DirectBootPersistenceException(
                        "Cannot append to unreadable Direct Boot event journal (${loaded.reason})."
                    )
                )
            }
        }
        val updated = (current + DirectBootEventEntry(timestampMs, alarmId, eventType, detail))
            .takeLast(DirectBootAlarmCodec.DEFAULT_MAX_EVENTS)
        if (!writeAtomic(eventsFile, DirectBootAlarmCodec.encodeEvents(updated))) {
            return Result.failure(
                DirectBootPersistenceException("Failed to persist Direct Boot event journal to ${eventsFile.name}.")
            )
        }
        Result.success(Unit)
    }

    fun peekEvents(): List<DirectBootEventEntry> = synchronized(fileLock) {
        when (val result = loadEventsResultLocked()) {
            is DirectBootLoadResult.Loaded -> result.value
            else -> emptyList()
        }
    }

    fun loadEventsResult(): DirectBootLoadResult<List<DirectBootEventEntry>> = synchronized(fileLock) {
        loadEventsResultLocked()
    }

    /**
     * Removes only events that have already been durably flushed to Room (exact entry matches),
     * preserving any newer events appended concurrently while flushing.
     */
    fun clearEventsMatching(flushed: List<DirectBootEventEntry>): Unit = synchronized(fileLock) {
        if (flushed.isEmpty()) return
        val current = when (val loaded = loadEventsResultLocked()) {
            is DirectBootLoadResult.Loaded -> loaded.value
            // Do not delete corrupt/unreadable evidence or missing files.
            else -> return
        }
        if (current.isEmpty()) return
        val remaining = current.toMutableList()
        for (entry in flushed) {
            remaining.remove(entry)
        }
        if (remaining.isEmpty()) {
            runCatching { eventsFile.delete() }
            runCatching { backupFileFor(eventsFile).delete() }
        } else {
            if (!writeAtomic(eventsFile, DirectBootAlarmCodec.encodeEvents(remaining))) {
                Log.w("DeviceProtectedStore", "Could not rewrite remaining events after Room flush")
            }
        }
    }

    fun drainEvents(): List<DirectBootEventEntry> = synchronized(fileLock) {
        val loaded = loadEventsResultLocked()
        if (loaded !is DirectBootLoadResult.Loaded) {
            return emptyList()
        }
        val events = loaded.value
        if (events.isNotEmpty()) {
            runCatching { eventsFile.delete() }
            runCatching { backupFileFor(eventsFile).delete() }
        }
        events
    }

    private fun loadEventsResultLocked(): DirectBootLoadResult<List<DirectBootEventEntry>> {
        return loadWithRecovery(
            target = eventsFile,
            atomicFile = AtomicFile(eventsFile),
            label = "events",
            decoder = DirectBootAlarmCodec::decodeEventsResult
        )
    }

    private fun <T> loadWithRecovery(
        target: File,
        atomicFile: AtomicFile,
        label: String,
        decoder: (String?) -> DirectBootLoadResult<T>
    ): DirectBootLoadResult<T> {
        val backup = backupFileFor(target)
        val hasPrimary = target.exists()
        val hasBackup = backup.exists()
        if (!hasPrimary && !hasBackup) {
            return DirectBootLoadResult.Missing
        }

        val primaryBytes = if (hasPrimary) {
            try {
                if (target.length() > MAX_DE_FILE_BYTES) {
                    val quarantined = quarantineCorruptFile(target, label)
                    return tryRecoverBackup(
                        backup = backup,
                        label = label,
                        decoder = decoder,
                        fallbackReason = "Direct Boot $label file exceeded size limit (${MAX_DE_FILE_BYTES} bytes).",
                        quarantinedFile = quarantined
                    )
                }
                atomicFile.readFully()
            } catch (err: Exception) {
                return tryRecoverBackup(
                    backup = backup,
                    label = label,
                    decoder = decoder,
                    fallbackReason = "Failed to read Direct Boot $label file (${err.javaClass.simpleName}).",
                    quarantinedFile = null,
                    asUnreadableIfNoBackup = true
                )
            }
        } else {
            // Primary missing while .bak exists -> attempt AtomicFile backup recovery.
            return tryRecoverBackup(
                backup = backup,
                label = label,
                decoder = decoder,
                fallbackReason = "Primary Direct Boot $label missing and backup could not be recovered.",
                quarantinedFile = null
            )
        }

        if (primaryBytes.size > MAX_DE_FILE_BYTES) {
            val quarantined = quarantineCorruptFile(target, label)
            return tryRecoverBackup(
                backup = backup,
                label = label,
                decoder = decoder,
                fallbackReason = "Direct Boot $label payload exceeded size limit.",
                quarantinedFile = quarantined
            )
        }

        return when (val decoded = decoder(primaryBytes.toString(Charsets.UTF_8))) {
            is DirectBootLoadResult.Loaded -> decoded
            is DirectBootLoadResult.Corrupt -> {
                val quarantined = quarantineCorruptFile(target, label)
                Log.w("DeviceProtectedStore", "Corrupt Direct Boot $label detected: ${decoded.reason}")
                tryRecoverBackup(
                    backup = backup,
                    label = label,
                    decoder = decoder,
                    fallbackReason = decoded.reason,
                    quarantinedFile = quarantined
                )
            }
            is DirectBootLoadResult.Missing -> DirectBootLoadResult.Missing
            is DirectBootLoadResult.Unreadable -> decoded
        }
    }

    private fun <T> tryRecoverBackup(
        backup: File,
        label: String,
        decoder: (String?) -> DirectBootLoadResult<T>,
        fallbackReason: String,
        quarantinedFile: File?,
        asUnreadableIfNoBackup: Boolean = false
    ): DirectBootLoadResult<T> {
        if (backup.exists()) {
            try {
                val backupBytes = readFileBoundedOrNull(backup, MAX_DE_FILE_BYTES.toInt())
                if (backupBytes != null) {
                    val decodedBackup = decoder(backupBytes.toString(Charsets.UTF_8))
                    if (decodedBackup is DirectBootLoadResult.Loaded) {
                        Log.w("DeviceProtectedStore", "Recovered Direct Boot $label from AtomicFile backup.")
                        return DirectBootLoadResult.Loaded(decodedBackup.value, recoveredFromBackup = true)
                    }
                }
            } catch (err: Exception) {
                Log.w("DeviceProtectedStore", "Backup read failed for $label: ${err.javaClass.simpleName}")
            }
        }
        return if (asUnreadableIfNoBackup) {
            DirectBootLoadResult.Unreadable(fallbackReason)
        } else {
            DirectBootLoadResult.Corrupt(fallbackReason, quarantinedFile = quarantinedFile)
        }
    }

    private fun quarantineCorruptFile(target: File, label: String): File? {
        return try {
            if (!target.exists() || target.length() > MAX_QUARANTINE_COPY_BYTES) return null
            val parent = target.parentFile ?: return null
            val quarantined = File(parent, "${target.name}.corrupt")
            if (!quarantined.exists()) {
                target.copyTo(quarantined, overwrite = false)
            }
            Log.w("DeviceProtectedStore", "Quarantined corrupt Direct Boot $label bytes to ${quarantined.name}")
            quarantined
        } catch (err: Exception) {
            Log.w("DeviceProtectedStore", "Could not quarantine corrupt $label: ${err.javaClass.simpleName}")
            null
        }
    }

    private fun readFileBoundedOrNull(file: File, maxBytes: Int): ByteArray? {
        if (!file.exists() || !file.isFile || maxBytes < 0) return null
        if (file.length() > maxBytes.toLong()) return null
        FileInputStream(file).use { input ->
            val out = ByteArrayOutputStream(minOf(maxBytes, 8_192))
            val buffer = ByteArray(8_192)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                if (total > maxBytes) return null
                out.write(buffer, 0, read)
            }
            return out.toByteArray()
        }
    }

    private fun backupFileFor(target: File): File =
        File(target.parentFile ?: File("."), "${target.name}.bak")

    private fun writeAtomic(target: File, encoded: String): Boolean {
        val bytes = encoded.toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_DE_FILE_BYTES) {
            Log.w("DeviceProtectedStore", "Refusing oversized write (${bytes.size} bytes) for ${target.name}")
            return false
        }
        val override = atomicWriteOverride
        if (override != null) {
            return try {
                override(target, bytes)
            } catch (e: Exception) {
                Log.w("DeviceProtectedStore", "Injected write failed for ${target.name}: ${e.javaClass.simpleName}")
                false
            }
        }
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
        private const val MAX_QUARANTINE_COPY_BYTES = 2 * 1024 * 1024L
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
