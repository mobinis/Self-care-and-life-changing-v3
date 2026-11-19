package com.selfcarehero.nativeapp.importexport

import android.content.Context
import android.net.Uri
import com.selfcarehero.nativeapp.data.AndroidKeystoreJournalCipher
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.JournalTextCipher
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import kotlinx.serialization.encodeToString
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

class BackupSafManager(
    private val context: Context,
    private val atRestCipher: JournalTextCipher = AndroidKeystoreJournalCipher.default()
) {

    fun readUtf8FromUri(uri: Uri, maxBytes: Int = EncryptedBackupCodec.MAX_BACKUP_BYTES): Result<String> {
        return readBytesFromUri(uri, maxBytes = maxBytes).map { bytes ->
            String(bytes, StandardCharsets.UTF_8)
        }
    }

    fun readBytesFromUri(uri: Uri, maxBytes: Int = EncryptedBackupCodec.MAX_BACKUP_BYTES): Result<ByteArray> {
        return try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(IllegalStateException("Could not open selected document."))
            val out = ByteArrayOutputStream()
            stream.use { input ->
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        return Result.failure(
                            IllegalArgumentException("Backup file exceeds maximum safe limit (${maxBytes / (1024 * 1024)} MiB).")
                        )
                    }
                    out.write(buf, 0, read)
                }
            }
            Result.success(out.toByteArray())
        } catch (err: Exception) {
            Result.failure(err)
        }
    }

    fun writeUtf8ToUri(uri: Uri, content: String): Result<Int> {
        return try {
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: return Result.failure(IllegalStateException("Could not create output document."))
            val bytesCount = content.toByteArray(StandardCharsets.UTF_8).size
            stream.use { output ->
                OutputStreamWriter(output, StandardCharsets.UTF_8).use { writer ->
                    writer.write(content)
                    writer.flush()
                }
            }
            Result.success(bytesCount)
        } catch (err: Exception) {
            Result.failure(err)
        }
    }

    fun writeBytesToUri(uri: Uri, bytes: ByteArray): Result<Int> {
        return try {
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: return Result.failure(IllegalStateException("Could not create output document."))
            stream.use { output ->
                output.write(bytes)
                output.flush()
            }
            Result.success(bytes.size)
        } catch (err: Exception) {
            Result.failure(err)
        }
    }

    private fun restorePointFile(): File {
        val dir = File(context.filesDir, RESTORE_POINTS_DIR).apply { mkdirs() }
        return File(dir, PRE_IMPORT_FILENAME)
    }

    /**
     * Atomically writes an encrypted-at-rest local snapshot before committing any backup import.
     */
    fun savePreImportRestorePoint(rawExportJson: String, nowMs: Long = System.currentTimeMillis()): Result<Long> {
        return try {
            val target = restorePointFile()
            val tmp = File(target.parentFile, "$PRE_IMPORT_FILENAME.tmp")
            val sealed = atRestCipher.encrypt(rawExportJson)
            tmp.writeText(sealed, StandardCharsets.UTF_8)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                target.writeText(sealed, StandardCharsets.UTF_8)
                tmp.delete()
            }
            target.setLastModified(nowMs)
            Result.success(nowMs)
        } catch (err: Exception) {
            Result.failure(err)
        }
    }

    fun readPreImportRestorePoint(): Result<String> {
        return try {
            val target = restorePointFile()
            if (!target.exists()) {
                return Result.failure(IllegalStateException("No pre-import restore point is stored on this device."))
            }
            val stored = target.readText(StandardCharsets.UTF_8)
            Result.success(atRestCipher.decrypt(stored))
        } catch (err: Exception) {
            Result.failure(err)
        }
    }

    fun getPreImportRestorePointTimestamp(): Long? {
        val target = restorePointFile()
        return if (target.exists() && target.length() > 0L) target.lastModified() else null
    }

    fun buildSampleLegacyV23Json(): String {
        val base = SeedDataFactory.createInitialState()
        val extraEvent = EventRecord(
            t = System.currentTimeMillis(),
            d = base.lastVisitDate,
            n = "learn",
            c = 1,
            x = 25
        )
        val extraAlarm = MultiDayAlarm(
            id = "mda_legacy_import_sample",
            label = "Imported Deep Work Check-In",
            times = listOf("09:15", "16:30"),
            perDayTimes = mapOf(0 to listOf("11:00"), 6 to listOf("10:30")),
            intervalDays = 1,
            startDate = base.lastVisitDate,
            enabled = true,
            customMessage = "Imported seamlessly from v23 JS/TS backup",
            category = "focus",
            deliveryMode = "hard",
            snoozeDurationMinutes = 5
        )
        val enriched = base.copy(
            v = 23,
            coins = base.coins + 40,
            ev = base.ev + extraEvent,
            multiDayAlarms = base.multiDayAlarms.orEmpty() + extraAlarm
        )
        val payload = BackupEngine.createExportPayload(enriched, variantId = "hybrid")
        return SanctuaryJson.encodeToString(payload)
    }

    /**
     * Copies a Storage Access Framework (ACTION_OPEN_DOCUMENT) URI (ringtone/audio or 80x80 icon)
     * into private app storage so permissions remain valid across reboots without needing persistent URI grants.
     */
    fun copyUriToAppStorage(
        uri: Uri,
        subdir: String = "imported_media",
        filePrefix: String = "asset"
    ): Result<String> {
        var dest: File? = null
        return try {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val ext = when {
                mime.contains("png") -> "png"
                mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
                mime.contains("webp") -> "webp"
                mime.contains("ogg") -> "ogg"
                mime.contains("wav") -> "wav"
                mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
                mime.contains("mp4") || mime.contains("m4a") -> "m4a"
                else -> "bin"
            }
            val safeSubdir = sanitizeStorageSegment(subdir, fallback = "imported_media")
            val safePrefix = sanitizeStorageSegment(filePrefix, fallback = "asset")
            val dir = File(context.filesDir, safeSubdir).apply { mkdirs() }
            val target = File(dir, "${safePrefix}_${System.currentTimeMillis()}.$ext")
            if (target.canonicalFile.parentFile != dir.canonicalFile) {
                return Result.failure(SecurityException("Resolved destination outside app storage directory."))
            }
            dest = target
            val input = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(IllegalStateException("Could not open selected media file."))
            input.use { src ->
                target.outputStream().use { out ->
                    val buf = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = src.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_MEDIA_COPY_BYTES) {
                            throw IllegalArgumentException("Selected media exceeds 15 MiB limit.")
                        }
                        out.write(buf, 0, read)
                    }
                }
            }
            Result.success(target.absolutePath)
        } catch (err: Exception) {
            runCatching { dest?.delete() }
            Result.failure(err)
        }
    }

    companion object {
        private const val RESTORE_POINTS_DIR = "restore_points"
        private const val PRE_IMPORT_FILENAME = "pre_import_latest.json"
        const val MAX_MEDIA_COPY_BYTES = 15L * 1024L * 1024L

        fun sanitizeStorageSegment(raw: String, fallback: String): String {
            val cleaned = raw
                .replace("..", "")
                .replace(Regex("[^A-Za-z0-9_-]"), "_")
                .trim('_')
            return cleaned.ifBlank { fallback }.take(48)
        }
    }
}
