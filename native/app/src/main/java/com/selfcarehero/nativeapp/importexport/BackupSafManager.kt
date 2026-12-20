package com.selfcarehero.nativeapp.importexport

import android.content.Context
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.util.AtomicFile
import com.selfcarehero.nativeapp.data.AndroidKeystoreJournalCipher
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.JournalTextCipher
import com.selfcarehero.nativeapp.domain.MediaValidationPolicy
import com.selfcarehero.nativeapp.domain.MediaValidationResult
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import kotlinx.serialization.encodeToString
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

data class PreservedRawVaultReceipt(
    val fileName: String,
    val filePath: String,
    val schemaVersion: Int,
    val vaultUpdatedAtMs: Long,
    val preservedAtMs: Long,
    val byteCount: Int,
    val sha256Hex: String
)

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
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            if (scheme != "content" && scheme != "android.resource") {
                return Result.failure(SecurityException("Unsupported document URI scheme."))
            }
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

    private fun writeBytesAtomically(target: File, bytes: ByteArray) {
        val dir = target.parentFile ?: throw IllegalStateException("Missing parent directory.")
        if (dir.exists() && !dir.isDirectory) {
            throw IllegalStateException("Parent path is not a directory.")
        }
        if (!dir.exists() && !dir.mkdirs()) {
            throw IllegalStateException("Could not create parent directory.")
        }
        val atomicFile = AtomicFile(target)
        var out: FileOutputStream? = null
        var committed = false
        try {
            out = atomicFile.startWrite()
            out.write(bytes)
            out.flush()
            atomicFile.finishWrite(out)
            committed = true
        } catch (err: Exception) {
            if (out != null && !committed) {
                runCatching { atomicFile.failWrite(out) }
            }
            throw err
        }
    }

    /**
     * Atomically writes an encrypted-at-rest local snapshot before committing any backup import.
     * Encrypts and round-trip verifies in memory first, writes and verifies a separate temporary
     * candidate file via AtomicFile, and only then commits the verified bytes to the target
     * through AtomicFile's backup-and-commit mechanism (no unsafe rename fallback or post-commit
     * verification failure that could misreport state after replacement).
     */
    fun savePreImportRestorePoint(rawExportJson: String, nowMs: Long = System.currentTimeMillis()): Result<Long> =
        savePreImportRestorePointInternal(
            rawExportJson = rawExportJson,
            nowMs = nowMs,
            targetCommit = ::writeBytesAtomically
        )

    internal fun savePreImportRestorePointInternal(
        rawExportJson: String,
        nowMs: Long = System.currentTimeMillis(),
        targetCommit: (target: File, bytes: ByteArray) -> Unit = ::writeBytesAtomically
    ): Result<Long> {
        if (rawExportJson.isBlank()) {
            return Result.failure(IllegalArgumentException("Pre-import snapshot payload is empty."))
        }
        var candidate: File? = null
        return try {
            val dir = File(context.filesDir, RESTORE_POINTS_DIR)
            if (dir.exists() && !dir.isDirectory) {
                return Result.failure(IllegalStateException("Restore points path is not a directory."))
            }
            if (!dir.exists() && !dir.mkdirs()) {
                return Result.failure(IllegalStateException("Could not create restore points directory."))
            }
            val target = File(dir, PRE_IMPORT_FILENAME)
            if (target.canonicalFile.parentFile != dir.canonicalFile) {
                return Result.failure(SecurityException("Resolved restore point path outside restore points directory."))
            }

            // Step 1: Encrypt and verify round-trip in memory before touching disk.
            val sealed = atRestCipher.encrypt(rawExportJson)
            if (sealed.isEmpty()) {
                return Result.failure(IllegalStateException("Encrypted pre-import snapshot is empty."))
            }
            val inMemoryCheck = atRestCipher.decrypt(sealed)
            if (inMemoryCheck != rawExportJson) {
                return Result.failure(IllegalStateException("Pre-import restore point in-memory round-trip verification failed."))
            }
            val sealedBytes = sealed.toByteArray(StandardCharsets.UTF_8)

            // Step 2: Write and verify a separate temporary candidate file via AtomicFile.
            val shortId = UUID.randomUUID().toString().replace("-", "").take(10)
            val tempFile = File(dir, "$CANDIDATE_PREFIX${nowMs}_${shortId}.tmp")
            if (tempFile.canonicalFile.parentFile != dir.canonicalFile) {
                return Result.failure(SecurityException("Resolved candidate path outside restore points directory."))
            }
            candidate = tempFile
            writeBytesAtomically(tempFile, sealedBytes)
            val candidateBytes = AtomicFile(tempFile).readFully()
            if (candidateBytes.isEmpty() || !candidateBytes.contentEquals(sealedBytes)) {
                return Result.failure(IllegalStateException("Pre-import restore point candidate byte verification failed."))
            }
            val candidateDecrypted = atRestCipher.decrypt(String(candidateBytes, StandardCharsets.UTF_8))
            if (candidateDecrypted != rawExportJson) {
                return Result.failure(IllegalStateException("Pre-import restore point candidate decrypt verification failed."))
            }

            // Step 3: Commit verified candidate bytes through the target's AtomicFile backup-and-commit
            // mechanism. Do not fall back to unverified direct overwrites or delete-then-rename.
            targetCommit(target, candidateBytes)
            // Best-effort timestamp update only; never fail after AtomicFile commit already succeeded.
            runCatching { target.setLastModified(nowMs) }
            Result.success(nowMs)
        } catch (err: Exception) {
            Result.failure(err)
        } finally {
            candidate?.let { temp ->
                if (
                    temp.exists() ||
                    File(temp.parentFile, "${temp.name}.new").exists() ||
                    File(temp.parentFile, "${temp.name}.bak").exists()
                ) {
                    runCatching { AtomicFile(temp).delete() }
                }
            }
        }
    }

    /**
     * Independently preserves the exact raw vault payload (without decrypting or re-encrypting it)
     * in a unique app-private file before an unreadable vault may be replaced.
     * Fails closed unless atomic write, file readability, byte-for-byte read-back, and SHA-256 all match.
     */
    fun preserveRawUnreadableVault(
        rawVaultPayload: String,
        schemaVersion: Int,
        vaultUpdatedAtMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Result<PreservedRawVaultReceipt> {
        if (rawVaultPayload.isEmpty()) {
            return Result.failure(IllegalArgumentException("Original vault payload is empty."))
        }
        var target: File? = null
        return try {
            val dir = File(context.filesDir, RESTORE_POINTS_DIR)
            if (dir.exists() && !dir.isDirectory) {
                return Result.failure(IllegalStateException("Restore points path is not a directory."))
            }
            if (!dir.exists() && !dir.mkdirs()) {
                return Result.failure(IllegalStateException("Could not create restore points directory."))
            }
            val shortId = UUID.randomUUID().toString().replace("-", "").take(10)
            val fileName = "${RAW_VAULT_PREFIX}${nowMs}_${shortId}.bin"
            val candidate = File(dir, fileName)
            if (candidate.canonicalFile.parentFile != dir.canonicalFile) {
                return Result.failure(SecurityException("Resolved preservation path outside restore points directory."))
            }
            target = candidate
            val rawBytes = rawVaultPayload.toByteArray(StandardCharsets.UTF_8)
            val expectedSha = sha256Hex(rawBytes)
            writeBytesAtomically(candidate, rawBytes)
            if (!candidate.exists() || !candidate.isFile || !candidate.canRead()) {
                return Result.failure(IllegalStateException("Preserved raw vault file is missing or unreadable."))
            }
            val readBack = AtomicFile(candidate).readFully()
            if (readBack.isEmpty() || !readBack.contentEquals(rawBytes) || sha256Hex(readBack) != expectedSha) {
                runCatching { AtomicFile(candidate).delete() }
                return Result.failure(IllegalStateException("Preserved raw vault verification mismatch."))
            }
            runCatching { candidate.setLastModified(nowMs) }
            Result.success(
                PreservedRawVaultReceipt(
                    fileName = fileName,
                    filePath = candidate.absolutePath,
                    schemaVersion = schemaVersion,
                    vaultUpdatedAtMs = vaultUpdatedAtMs,
                    preservedAtMs = nowMs,
                    byteCount = rawBytes.size,
                    sha256Hex = expectedSha
                )
            )
        } catch (err: Exception) {
            target?.let { runCatching { AtomicFile(it).delete() } }
            Result.failure(err)
        }
    }

    fun readPreservedRawVault(receipt: PreservedRawVaultReceipt): Result<String> {
        return try {
            val dir = File(context.filesDir, RESTORE_POINTS_DIR)
            val target = File(dir, receipt.fileName)
            if (!target.exists() || !target.isFile || !target.canRead()) {
                return Result.failure(IllegalStateException("Preserved raw vault file is not available."))
            }
            if (target.canonicalFile.parentFile != dir.canonicalFile) {
                return Result.failure(SecurityException("Preserved raw vault path escaped restore points directory."))
            }
            val bytes = AtomicFile(target).readFully()
            if (bytes.size != receipt.byteCount || sha256Hex(bytes) != receipt.sha256Hex) {
                return Result.failure(IllegalStateException("Preserved raw vault checksum mismatch."))
            }
            Result.success(String(bytes, StandardCharsets.UTF_8))
        } catch (err: Exception) {
            Result.failure(err)
        }
    }

    fun listPreservedRawVaults(): List<File> {
        val dir = File(context.filesDir, RESTORE_POINTS_DIR)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles { file ->
            file.isFile && file.name.startsWith(RAW_VAULT_PREFIX) && file.name.endsWith(".bin")
        }?.sortedByDescending { it.lastModified() }.orEmpty()
    }

    fun readPreImportRestorePoint(): Result<String> {
        return try {
            val target = restorePointFile()
            val atomicFile = AtomicFile(target)
            if (!target.exists() && !File(target.parentFile, "${target.name}.bak").exists()) {
                return Result.failure(IllegalStateException("No pre-import restore point is stored on this device."))
            }
            val stored = String(atomicFile.readFully(), StandardCharsets.UTF_8)
            Result.success(atRestCipher.decrypt(stored))
        } catch (err: Exception) {
            Result.failure(err)
        }
    }

    fun clearPreImportRestorePoint(): Boolean {
        val target = restorePointFile()
        val bakDeleted = File(target.parentFile, "${target.name}.bak").let { !it.exists() || it.delete() }
        val mainDeleted = !target.exists() || target.delete()
        return mainDeleted && bakDeleted
    }

    fun getPreImportRestorePointTimestamp(): Long? {
        val target = restorePointFile()
        if (target.exists() && target.isFile && target.length() > 0L) {
            return target.lastModified()
        }
        val backup = File(target.parentFile, "${target.name}.bak")
        return if (backup.exists() && backup.isFile && backup.length() > 0L) {
            backup.lastModified()
        } else {
            null
        }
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
     * Validates and copies a Storage Access Framework (ACTION_OPEN_DOCUMENT) URI into app storage.
     * - Ringtone audio is validated via MIME allowlist, size limit, and MediaMetadataRetriever/MediaPlayer
     *   decode check, and written to Device-Protected Storage (`noBackupFilesDir/ringtones`) so Direct Boot
     *   alarms can play custom ringtones before first unlock.
     * - Custom icons are validated via MIME allowlist, 5 MiB limit, and BitmapFactory bounds check (16..4096px).
     */
    fun copyUriToAppStorage(
        uri: Uri,
        subdir: String = "imported_media",
        filePrefix: String = "asset"
    ): Result<String> {
        val safeSubdir = sanitizeStorageSegment(subdir, fallback = "imported_media")
        return when (safeSubdir) {
            "ringtones" -> validateAndCopyCustomAudio(uri, filePrefix = filePrefix)
            "icons" -> validateAndCopyCustomIcon(uri, filePrefix = filePrefix)
            else -> validateAndCopyCustomIcon(uri, filePrefix = filePrefix)
        }
    }

    fun validateAndCopyCustomAudio(
        uri: Uri,
        filePrefix: String = "alarm"
    ): Result<String> {
        var tmpFile: File? = null
        return try {
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            if (scheme != "content" && scheme != "android.resource") {
                return Result.failure(SecurityException("Unsupported audio URI scheme."))
            }
            val (displayName, reportedSize) = queryUriMetadata(uri)
            val mime = context.contentResolver.getType(uri)
            val descriptorCheck = MediaValidationPolicy.validateAudioDescriptor(
                mimeType = mime,
                displayName = displayName,
                sizeBytes = if (reportedSize > 0L) reportedSize else 1L
            )
            val ext = when (descriptorCheck) {
                is MediaValidationResult.Valid -> descriptorCheck.resolvedExtension
                is MediaValidationResult.Invalid -> return Result.failure(IllegalArgumentException(descriptorCheck.reason))
            }

            val input = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(IllegalStateException("Could not open selected audio file."))

            val baseDir = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                context.createDeviceProtectedStorageContext().noBackupFilesDir
            } else {
                context.noBackupFilesDir
            }
            val dir = File(baseDir, "ringtones").apply { mkdirs() }
            val safePrefix = sanitizeStorageSegment(filePrefix, fallback = "alarm")
            val stamp = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
            val finalFile = File(dir, "${safePrefix}_$stamp.$ext")
            val candidateTmp = File(dir, ".tmp_${safePrefix}_$stamp.$ext")
            if (finalFile.canonicalFile.parentFile != dir.canonicalFile) {
                return Result.failure(SecurityException("Resolved destination outside app storage directory."))
            }
            tmpFile = candidateTmp
            // Stream directly to disk with byte-cap so large audio files never OOM low-RAM devices
            val copiedBytes = copyStreamToFileCapped(input, candidateTmp, MediaValidationPolicy.MAX_AUDIO_BYTES)
                .getOrElse {
                    runCatching { candidateTmp.delete() }
                    return Result.failure(it)
                }
            if (copiedBytes <= 0L) {
                runCatching { candidateTmp.delete() }
                return Result.failure(IllegalArgumentException("Selected audio file is empty."))
            }

            val durationMs = extractAudioDurationMs(candidateTmp)
            val playbackOk = verifyAudioPlaybackCompatible(candidateTmp)
            if (!playbackOk) {
                val err = MediaValidationPolicy.validateAudioDurationMs(durationMs)
                    ?: "Selected audio file is unsupported or unreadable on this device."
                candidateTmp.delete()
                return Result.failure(IllegalArgumentException(err))
            }
            if (durationMs != null) {
                val durationErr = MediaValidationPolicy.validateAudioDurationMs(durationMs)
                if (durationErr != null) {
                    candidateTmp.delete()
                    return Result.failure(IllegalArgumentException(durationErr))
                }
            }

            if (!candidateTmp.renameTo(finalFile)) {
                candidateTmp.copyTo(finalFile, overwrite = true)
                candidateTmp.delete()
            }
            Result.success(finalFile.absolutePath)
        } catch (err: Exception) {
            runCatching { tmpFile?.delete() }
            Result.failure(err)
        }
    }

    fun validateAndCopyCustomIcon(
        uri: Uri,
        filePrefix: String = "avatar"
    ): Result<String> {
        return try {
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            if (scheme != "content" && scheme != "android.resource") {
                return Result.failure(SecurityException("Unsupported image URI scheme."))
            }
            val (displayName, reportedSize) = queryUriMetadata(uri)
            val mime = context.contentResolver.getType(uri)
            val input = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(IllegalStateException("Could not open selected image file."))

            val rawBytes = readStreamCapped(input, MediaValidationPolicy.MAX_ICON_BYTES)
                .getOrElse { return Result.failure(it) }
            val effectiveSize = if (reportedSize > 0L) minOf(reportedSize, rawBytes.size.toLong()) else rawBytes.size.toLong()
            val descriptorResult = MediaValidationPolicy.validateIconDescriptor(
                mimeType = mime,
                displayName = displayName,
                sizeBytes = effectiveSize
            )
            val ext = when (descriptorResult) {
                is MediaValidationResult.Valid -> descriptorResult.resolvedExtension
                is MediaValidationResult.Invalid -> return Result.failure(IllegalArgumentException(descriptorResult.reason))
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val dimensionError = MediaValidationPolicy.validateIconDimensions(bounds.outWidth, bounds.outHeight)
            if (dimensionError != null) {
                return Result.failure(IllegalArgumentException(dimensionError))
            }

            val dir = File(context.filesDir, "icons").apply { mkdirs() }
            val safePrefix = sanitizeStorageSegment(filePrefix, fallback = "avatar")
            val stamp = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
            val finalFile = File(dir, "${safePrefix}_$stamp.$ext")
            if (finalFile.canonicalFile.parentFile != dir.canonicalFile) {
                return Result.failure(SecurityException("Resolved destination outside app storage directory."))
            }
            writeBytesAtomically(finalFile, rawBytes)
            Result.success(finalFile.absolutePath)
        } catch (oom: OutOfMemoryError) {
            Result.failure(IllegalStateException("Selected image is too large to decode on this device."))
        } catch (err: Exception) {
            Result.failure(err)
        }
    }

    private fun copyStreamToFileCapped(input: java.io.InputStream, dest: File, maxBytes: Long): Result<Long> {
        return try {
            var total = 0L
            input.use { src ->
                FileOutputStream(dest).use { out ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val read = src.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > maxBytes) {
                            return Result.failure(
                                IllegalArgumentException("Selected file exceeds ${maxBytes / (1024 * 1024)} MiB limit.")
                            )
                        }
                        out.write(buf, 0, read)
                    }
                    out.flush()
                    runCatching { out.fd.sync() }
                }
            }
            Result.success(total)
        } catch (err: Exception) {
            Result.failure(err)
        }
    }

    private fun readStreamCapped(input: java.io.InputStream, maxBytes: Long): Result<ByteArray> {
        return try {
            val out = ByteArrayOutputStream()
            input.use { src ->
                val buf = ByteArray(8192)
                var total = 0L
                while (true) {
                    val read = src.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        return Result.failure(
                            IllegalArgumentException("Selected file exceeds ${maxBytes / (1024 * 1024)} MiB limit.")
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

    private fun queryUriMetadata(uri: Uri): Pair<String?, Long> {
        var name: String? = uri.lastPathSegment
        var size = -1L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }

    private fun extractAudioDurationMs(file: File): Long? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun verifyAudioPlaybackCompatible(file: File): Boolean {
        var player: MediaPlayer? = null
        return try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(file.absolutePath)
                prepare()
            }
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { player?.release() }
        }
    }

    companion object {
        private const val RESTORE_POINTS_DIR = "restore_points"
        private const val PRE_IMPORT_FILENAME = "pre_import_latest.json"
        private const val CANDIDATE_PREFIX = ".pre_import_candidate_"
        private const val RAW_VAULT_PREFIX = "raw_vault_preserved_"
        const val MAX_MEDIA_COPY_BYTES = MediaValidationPolicy.MAX_AUDIO_BYTES

        private fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            val sb = StringBuilder(digest.size * 2)
            for (b in digest) {
                sb.append(String.format(Locale.ROOT, "%02x", b))
            }
            return sb.toString()
        }

        fun isMediaFileReadable(path: String?): Boolean {
            if (path.isNullOrBlank()) return false
            val f = File(path.trim())
            return f.exists() && f.isFile && f.canRead() && f.length() > 0L
        }

        fun sanitizeStorageSegment(raw: String, fallback: String): String {
            val cleaned = raw
                .replace("..", "")
                .replace(Regex("[^A-Za-z0-9_-]"), "_")
                .trim('_')
            return cleaned.ifBlank { fallback }.take(48)
        }
    }
}
