package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AlarmPresetWavSynthesizer
import com.selfcarehero.nativeapp.domain.BuiltInSoundPreset
import com.selfcarehero.nativeapp.domain.MediaValidationPolicy
import com.selfcarehero.nativeapp.domain.MediaValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MediaAndSoundPolicyTest {

    @Test
    fun soundPresetFromKey_normalizesAliasesAndFallbacks() {
        assertEquals(BuiltInSoundPreset.CHIME, BuiltInSoundPreset.fromKey(null))
        assertEquals(BuiltInSoundPreset.CHIME, BuiltInSoundPreset.fromKey(""))
        assertEquals(BuiltInSoundPreset.CHIME, BuiltInSoundPreset.fromKey("soft_chime"))
        assertEquals(BuiltInSoundPreset.SYSTEM_DEFAULT, BuiltInSoundPreset.fromKey("default"))
        assertEquals(BuiltInSoundPreset.SYSTEM_DEFAULT, BuiltInSoundPreset.fromKey("SYSTEM_DEFAULT"))
        assertEquals(BuiltInSoundPreset.ZEN_BELL, BuiltInSoundPreset.fromKey("zen"))
        assertEquals(BuiltInSoundPreset.GENTLE_HARP, BuiltInSoundPreset.fromKey("harp"))
        assertEquals(BuiltInSoundPreset.CRYSTAL_CHIME, BuiltInSoundPreset.fromKey("crystal_chime"))
        assertEquals(BuiltInSoundPreset.DIGITAL_PULSE, BuiltInSoundPreset.fromKey("pulse"))
        assertEquals(BuiltInSoundPreset.URGENT_BELL, BuiltInSoundPreset.fromKey("urgent"))
        assertEquals(BuiltInSoundPreset.CHIME, BuiltInSoundPreset.fromKey("unrecognized_preset"))
    }

    @Test
    fun synthesizeWav_producesValidPcm16MonoRiffWavForEveryPreset() {
        BuiltInSoundPreset.entries.forEach { preset ->
            val wav = AlarmPresetWavSynthesizer.synthesizeWav(preset)
            assertTrue("WAV too short for $preset", wav.size > 44)

            // Verify RIFF / WAVE / fmt / data headers
            assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
            assertEquals("fmt ", String(wav, 12, 4, Charsets.US_ASCII))
            assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))

            val riffPayloadSize = readIntLe(wav, 4)
            val dataSize = readIntLe(wav, 40)
            assertEquals(36 + dataSize, riffPayloadSize)
            assertEquals(44 + dataSize, wav.size)
            assertEquals(0, dataSize % 2)

            // Verify PCM mono 22050Hz 16-bit
            assertEquals(1, readShortLe(wav, 20))
            assertEquals(1, readShortLe(wav, 22))
            assertEquals(AlarmPresetWavSynthesizer.SAMPLE_RATE, readIntLe(wav, 24))
            assertEquals(AlarmPresetWavSynthesizer.SAMPLE_RATE * 2, readIntLe(wav, 28))
            assertEquals(2, readShortLe(wav, 32))
            assertEquals(16, readShortLe(wav, 34))

            // Verify non-silent audio waveform
            var maxPeak = 0
            for (pos in 44 until wav.size step 2) {
                val sample = ((wav[pos + 1].toInt() shl 8) or (wav[pos].toInt() and 0xFF)).toShort().toInt()
                val mag = abs(sample)
                if (mag > maxPeak) maxPeak = mag
            }
            assertTrue("Expected audible waveform for $preset (peak=$maxPeak)", maxPeak > 1000)
        }
    }

    @Test
    fun validateAudioDescriptor_acceptsSupportedAndRejectsInvalid() {
        val mp3 = MediaValidationPolicy.validateAudioDescriptor("audio/mpeg", "wake.mp3", 128_000L)
        assertTrue(mp3 is MediaValidationResult.Valid)
        assertEquals("mp3", (mp3 as MediaValidationResult.Valid).resolvedExtension)

        val m4a = MediaValidationPolicy.validateAudioDescriptor("audio/x-m4a", "bell.m4a", 512_000L)
        assertEquals(MediaValidationResult.Valid("m4a"), m4a)

        val oggByExt = MediaValidationPolicy.validateAudioDescriptor("application/octet-stream", "chime.OGG", 42_000L)
        assertEquals(MediaValidationResult.Valid("ogg"), oggByExt)

        val empty = MediaValidationPolicy.validateAudioDescriptor("audio/wav", "empty.wav", 0L)
        assertTrue(empty is MediaValidationResult.Invalid)

        val oversized = MediaValidationPolicy.validateAudioDescriptor(
            "audio/mpeg",
            "huge.mp3",
            MediaValidationPolicy.MAX_AUDIO_BYTES + 1L
        )
        assertTrue(oversized is MediaValidationResult.Invalid)

        val executable = MediaValidationPolicy.validateAudioDescriptor("application/x-msdownload", "evil.exe", 4096L)
        assertTrue(executable is MediaValidationResult.Invalid)
    }

    @Test
    fun validateAudioDurationAndIconBounds_enforcesConstraints() {
        assertNull(MediaValidationPolicy.validateAudioDurationMs(1250L))
        assertNull(MediaValidationPolicy.validateAudioDurationMs(MediaValidationPolicy.MAX_AUDIO_DURATION_MS))
        assertNotNull(MediaValidationPolicy.validateAudioDurationMs(MediaValidationPolicy.MAX_AUDIO_DURATION_MS + 1L))
        assertNotNull(MediaValidationPolicy.validateAudioDurationMs(99_999_999L))
        assertNotNull(MediaValidationPolicy.validateAudioDurationMs(0L))
        assertNotNull(MediaValidationPolicy.validateAudioDurationMs(-5L))
        assertNotNull(MediaValidationPolicy.validateAudioDurationMs(null))

        val png = MediaValidationPolicy.validateIconDescriptor("image/png", "icon.png", 64_000L)
        assertEquals(MediaValidationResult.Valid("png"), png)

        val jpg = MediaValidationPolicy.validateIconDescriptor("image/jpeg", "avatar.jpeg", 200_000L)
        assertEquals(MediaValidationResult.Valid("jpg"), jpg)

        val webp = MediaValidationPolicy.validateIconDescriptor("image/webp", "badge.webp", 12_000L)
        assertEquals(MediaValidationResult.Valid("webp"), webp)

        val svgRejected = MediaValidationPolicy.validateIconDescriptor("image/svg+xml", "vector.svg", 1024L)
        assertTrue(svgRejected is MediaValidationResult.Invalid)

        val oversizedIcon = MediaValidationPolicy.validateIconDescriptor(
            "image/png",
            "giant.png",
            MediaValidationPolicy.MAX_ICON_BYTES + 1L
        )
        assertTrue(oversizedIcon is MediaValidationResult.Invalid)

        assertNull(MediaValidationPolicy.validateIconDimensions(128, 128))
        assertNull(MediaValidationPolicy.validateIconDimensions(16, 4096))
        assertNotNull(MediaValidationPolicy.validateIconDimensions(15, 128))
        assertNotNull(MediaValidationPolicy.validateIconDimensions(0, 0))
        assertNotNull(MediaValidationPolicy.validateIconDimensions(5000, 512))
    }

    private fun readIntLe(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }

    private fun readShortLe(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8)
    }
}
