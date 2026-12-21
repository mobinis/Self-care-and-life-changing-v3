package com.selfcarehero.nativeapp.domain

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure JVM-testable sound preset definitions, offline 16-bit PCM WAV synthesis,
 * and strict pre-save media validation rules for custom alarm sounds and icons.
 */
enum class BuiltInSoundPreset(
    val key: String,
    val label: String
) {
    SYSTEM_DEFAULT("system", "System Default"),
    CHIME("chime", "Soft Chime"),
    ZEN_BELL("zen_bell", "Zen Bell"),
    GENTLE_HARP("gentle_harp", "Gentle Harp"),
    CRYSTAL_CHIME("crystal_chime", "Crystal Chime"),
    DIGITAL_PULSE("digital_pulse", "Digital Pulse"),
    URGENT_BELL("urgent_bell", "Urgent Bell");

    companion object {
        fun fromKey(raw: String?): BuiltInSoundPreset {
            val clean = raw?.trim()?.lowercase().orEmpty()
            return when (clean) {
                "", "chime", "soft_chime" -> CHIME
                "default", "system", "system_default" -> SYSTEM_DEFAULT
                "zen_bell", "zen", "bell" -> ZEN_BELL
                "gentle_harp", "harp" -> GENTLE_HARP
                "crystal_chime", "crystal" -> CRYSTAL_CHIME
                "digital_pulse", "digital", "pulse" -> DIGITAL_PULSE
                "urgent_bell", "urgent" -> URGENT_BELL
                else -> CHIME
            }
        }
    }
}

object AlarmPresetWavSynthesizer {
    const val SAMPLE_RATE = 22_050

    fun synthesizeWav(preset: BuiltInSoundPreset): ByteArray {
        val durationSec = when (preset) {
            BuiltInSoundPreset.ZEN_BELL -> 2.4
            BuiltInSoundPreset.GENTLE_HARP -> 2.2
            BuiltInSoundPreset.CRYSTAL_CHIME -> 2.0
            BuiltInSoundPreset.DIGITAL_PULSE -> 1.4
            BuiltInSoundPreset.URGENT_BELL -> 1.6
            BuiltInSoundPreset.CHIME, BuiltInSoundPreset.SYSTEM_DEFAULT -> 2.0
        }
        val numSamples = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(numSamples)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val v = when (preset) {
                BuiltInSoundPreset.ZEN_BELL -> {
                    val env = exp(-t * 2.1) * smoothAttack(t, 0.015)
                    val fundamental = sin(2.0 * PI * 432.0 * t)
                    val overtone1 = 0.45 * sin(2.0 * PI * 864.0 * t) * exp(-t * 3.0)
                    val overtone2 = 0.20 * sin(2.0 * PI * 1296.0 * t) * exp(-t * 4.2)
                    (fundamental + overtone1 + overtone2) * env * 0.72
                }
                BuiltInSoundPreset.GENTLE_HARP -> {
                    val notes = doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1174.66)
                    val stepSec = 0.34
                    var mix = 0.0
                    for (idx in notes.indices) {
                        val dt = t - idx * stepSec
                        if (dt >= 0.0) {
                            val env = exp(-dt * 4.2) * smoothAttack(dt, 0.008)
                            mix += (sin(2.0 * PI * notes[idx] * dt) + 0.3 * sin(4.0 * PI * notes[idx] * dt)) * env
                        }
                    }
                    mix * 0.48
                }
                BuiltInSoundPreset.CRYSTAL_CHIME -> {
                    val beat1 = noteBurst(t, 0.0, 880.0, 4.5) + 0.4 * noteBurst(t, 0.0, 1318.5, 5.2)
                    val beat2 = noteBurst(t, 0.65, 1046.5, 4.2) + 0.4 * noteBurst(t, 0.65, 1567.98, 5.0)
                    (beat1 + beat2) * 0.65
                }
                BuiltInSoundPreset.DIGITAL_PULSE -> {
                    val phase = t % 0.7
                    val gate = when {
                        phase in 0.0..0.14 -> smoothPulseGate(phase, 0.14)
                        phase in 0.20..0.34 -> smoothPulseGate(phase - 0.20, 0.14)
                        else -> 0.0
                    }
                    val tone = 0.75 * sin(2.0 * PI * 1046.5 * t) + 0.25 * sin(2.0 * PI * 2093.0 * t)
                    tone * gate * 0.80
                }
                BuiltInSoundPreset.URGENT_BELL -> {
                    val phase = t % 0.8
                    val gate = if (phase < 0.52) smoothPulseGate(phase, 0.52) else 0.0
                    val ringMod = 0.6 + 0.4 * sin(2.0 * PI * 18.0 * t)
                    val carrier = 0.65 * sin(2.0 * PI * 783.99 * t) + 0.35 * sin(2.0 * PI * 1046.5 * t)
                    carrier * ringMod * gate * 0.82
                }
                BuiltInSoundPreset.CHIME, BuiltInSoundPreset.SYSTEM_DEFAULT -> {
                    val n1 = noteBurst(t, 0.0, 587.33, 3.2)
                    val n2 = noteBurst(t, 0.45, 880.0, 2.8)
                    (n1 + 0.85 * n2) * 0.68
                }
            }
            val clamped = v.coerceIn(-0.98, 0.98)
            samples[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }

        return encodePcm16MonoWav(samples, SAMPLE_RATE)
    }

    private fun smoothAttack(t: Double, attackSec: Double): Double {
        if (t <= 0.0) return 0.0
        return if (t >= attackSec) 1.0 else t / attackSec
    }

    private fun smoothPulseGate(dt: Double, widthSec: Double): Double {
        val edge = 0.012
        return when {
            dt < 0.0 || dt > widthSec -> 0.0
            dt < edge -> dt / edge
            dt > widthSec - edge -> (widthSec - dt) / edge
            else -> 1.0
        }
    }

    private fun noteBurst(t: Double, startSec: Double, freqHz: Double, decay: Double): Double {
        val dt = t - startSec
        if (dt < 0.0) return 0.0
        return sin(2.0 * PI * freqHz * dt) * exp(-dt * decay) * smoothAttack(dt, 0.01)
    }

    fun encodePcm16MonoWav(samples: ShortArray, sampleRate: Int): ByteArray {
        val dataBytes = samples.size * 2
        val totalSize = 44 + dataBytes
        val out = ByteArray(totalSize)

        fun writeAscii(offset: Int, text: String) {
            for (idx in text.indices) {
                out[offset + idx] = text[idx].code.toByte()
            }
        }

        fun writeIntLe(offset: Int, value: Int) {
            out[offset] = (value and 0xFF).toByte()
            out[offset + 1] = ((value ushr 8) and 0xFF).toByte()
            out[offset + 2] = ((value ushr 16) and 0xFF).toByte()
            out[offset + 3] = ((value ushr 24) and 0xFF).toByte()
        }

        fun writeShortLe(offset: Int, value: Int) {
            out[offset] = (value and 0xFF).toByte()
            out[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        }

        val byteRate = sampleRate * 2
        writeAscii(0, "RIFF")
        writeIntLe(4, 36 + dataBytes)
        writeAscii(8, "WAVE")
        writeAscii(12, "fmt ")
        writeIntLe(16, 16) // PCM chunk size
        writeShortLe(20, 1) // PCM format
        writeShortLe(22, 1) // Mono
        writeIntLe(24, sampleRate)
        writeIntLe(28, byteRate)
        writeShortLe(32, 2) // Block align
        writeShortLe(34, 16) // Bits per sample
        writeAscii(36, "data")
        writeIntLe(40, dataBytes)

        var pos = 44
        for (s in samples) {
            val v = s.toInt()
            out[pos++] = (v and 0xFF).toByte()
            out[pos++] = ((v ushr 8) and 0xFF).toByte()
        }
        return out
    }
}

sealed interface MediaValidationResult {
    data class Valid(val resolvedExtension: String) : MediaValidationResult
    data class Invalid(val reason: String) : MediaValidationResult
}

object MediaValidationPolicy {
    const val MAX_AUDIO_BYTES = 15L * 1024L * 1024L
    const val MAX_AUDIO_DURATION_MS = 10L * 60L * 1000L
    const val MAX_ICON_BYTES = 5L * 1024L * 1024L
    const val MIN_ICON_DIMENSION_PX = 16
    const val MAX_ICON_DIMENSION_PX = 4096

    private val AUDIO_MIME_TO_EXT = mapOf(
        "audio/mpeg" to "mp3",
        "audio/mp3" to "mp3",
        "audio/mp4" to "m4a",
        "audio/m4a" to "m4a",
        "audio/x-m4a" to "m4a",
        "audio/aac" to "aac",
        "audio/ogg" to "ogg",
        "application/ogg" to "ogg",
        "audio/vorbis" to "ogg",
        "audio/wav" to "wav",
        "audio/x-wav" to "wav",
        "audio/vnd.wave" to "wav",
        "audio/flac" to "flac",
        "audio/x-flac" to "flac"
    )

    private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "ogg", "wav", "flac")

    private val ICON_MIME_TO_EXT = mapOf(
        "image/png" to "png",
        "image/jpeg" to "jpg",
        "image/jpg" to "jpg",
        "image/webp" to "webp"
    )

    private val ICON_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp")

    fun validateAudioDescriptor(
        mimeType: String?,
        displayName: String?,
        sizeBytes: Long
    ): MediaValidationResult {
        if (sizeBytes <= 0L) {
            return MediaValidationResult.Invalid("Audio file is empty or unreadable.")
        }
        if (sizeBytes > MAX_AUDIO_BYTES) {
            return MediaValidationResult.Invalid("Audio file exceeds the 15 MiB limit.")
        }
        val cleanMime = mimeType?.trim()?.lowercase()?.substringBefore(';').orEmpty()
        val extFromMime = AUDIO_MIME_TO_EXT[cleanMime]
        val extFromName = displayName?.substringAfterLast('.', "")?.trim()?.lowercase()
            ?.takeIf { it in AUDIO_EXTENSIONS }
        val resolvedExt = extFromMime ?: extFromName
            ?: return MediaValidationResult.Invalid(
                "Unsupported audio format (${cleanMime.ifBlank { "unknown" }}). Choose MP3, M4A, OGG, WAV, or FLAC."
            )
        return MediaValidationResult.Valid(resolvedExt)
    }

    fun validateAudioDurationMs(durationMs: Long?): String? {
        if (durationMs == null || durationMs <= 0L) {
            return "Audio file could not be decoded or has zero duration."
        }
        if (durationMs > MAX_AUDIO_DURATION_MS) {
            return "Audio duration exceeds the 10-minute alarm sound limit."
        }
        return null
    }

    fun validateIconDescriptor(
        mimeType: String?,
        displayName: String?,
        sizeBytes: Long
    ): MediaValidationResult {
        if (sizeBytes <= 0L) {
            return MediaValidationResult.Invalid("Image file is empty or unreadable.")
        }
        if (sizeBytes > MAX_ICON_BYTES) {
            return MediaValidationResult.Invalid("Image file exceeds the 5 MiB limit.")
        }
        val cleanMime = mimeType?.trim()?.lowercase()?.substringBefore(';').orEmpty()
        val extFromMime = ICON_MIME_TO_EXT[cleanMime]
        val extFromName = displayName?.substringAfterLast('.', "")?.trim()?.lowercase()
            ?.let { if (it == "jpeg") "jpg" else it }
            ?.takeIf { it in ICON_EXTENSIONS }
        val resolvedExt = extFromMime ?: extFromName
            ?: return MediaValidationResult.Invalid(
                "Unsupported image format (${cleanMime.ifBlank { "unknown" }}). Choose PNG, JPG, or WebP."
            )
        return MediaValidationResult.Valid(resolvedExt)
    }

    fun validateIconDimensions(widthPx: Int, heightPx: Int): String? {
        if (widthPx < MIN_ICON_DIMENSION_PX || heightPx < MIN_ICON_DIMENSION_PX) {
            return "Image is corrupt or too small (minimum ${MIN_ICON_DIMENSION_PX}x${MIN_ICON_DIMENSION_PX}px)."
        }
        if (widthPx > MAX_ICON_DIMENSION_PX || heightPx > MAX_ICON_DIMENSION_PX) {
            return "Image dimensions exceed ${MAX_ICON_DIMENSION_PX}px limit."
        }
        return null
    }
}
