package com.selfcarehero.nativeapp.importexport

import android.content.Context
import android.net.Uri
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.BackupValidationResult
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import kotlinx.serialization.encodeToString
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

class BackupSafManager(private val context: Context) {

    fun readUtf8FromUri(uri: Uri): Result<String> {
        return try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(IllegalStateException("Could not open selected document."))
            val text = stream.use { input ->
                BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).readText()
            }
            Result.success(text)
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
            val dir = java.io.File(context.filesDir, subdir).apply { mkdirs() }
            val dest = java.io.File(dir, "${filePrefix}_${System.currentTimeMillis()}.$ext")
            val input = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(IllegalStateException("Could not open selected media file."))
            input.use { src ->
                dest.outputStream().use { out ->
                    src.copyTo(out)
                }
            }
            Result.success(dest.absolutePath)
        } catch (err: Exception) {
            Result.failure(err)
        }
    }
}
