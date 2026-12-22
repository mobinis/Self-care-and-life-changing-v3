package com.selfcarehero.nativeapp.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.content.ContextCompat
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class VoiceCaptureAvailability(val statusCode: String) {
    READY("ready"),
    PERMISSION_DENIED("permission_denied"),
    MANIFEST_GATED("manifest_gated"),
    DEVICE_UNAVAILABLE("unavailable")
}

data class VoiceCaptureStatusSnapshot(
    val availability: VoiceCaptureAvailability,
    val statusCode: String,
    val headline: String,
    val detail: String
)

enum class TtsPlaybackAvailability {
    INITIALIZING,
    READY,
    UNAVAILABLE
}

object VoiceCaptureCapabilityInspector {
    private const val TAG = "EnglishVoiceCap"

    @Suppress("DEPRECATION")
    fun inspect(context: Context): VoiceCaptureStatusSnapshot {
        val pm = context.packageManager
        val hasMicHardware = runCatching {
            pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
        }.onFailure { err ->
            Log.w(TAG, "Mic feature check failed: ${err::class.java.simpleName}")
        }.getOrDefault(false)

        if (!hasMicHardware) {
            return VoiceCaptureStatusSnapshot(
                availability = VoiceCaptureAvailability.DEVICE_UNAVAILABLE,
                statusCode = VoiceCaptureAvailability.DEVICE_UNAVAILABLE.statusCode,
                headline = "Microphone hardware unavailable",
                detail = "Use the Speaking Timer, Model Audio playback, Self-Check Rubric, and Written Response Structure Check offline. Cairn does not grade pronunciation from text."
            )
        }

        val declaredInManifest = runCatching {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                )
            } else {
                pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            }
            pkgInfo.requestedPermissions?.contains(Manifest.permission.RECORD_AUDIO) == true
        }.onFailure { err ->
            Log.w(TAG, "Manifest permission lookup failed: ${err::class.java.simpleName}")
        }.getOrDefault(false)

        if (!declaredInManifest) {
            return VoiceCaptureStatusSnapshot(
                availability = VoiceCaptureAvailability.MANIFEST_GATED,
                statusCode = VoiceCaptureAvailability.MANIFEST_GATED.statusCode,
                headline = "Voice recording disabled by privacy manifest gate",
                detail = "Microphone permission is intentionally omitted in this build. Practice aloud with Model Audio, Countdown Pacing, Self-Check Rubrics, and Written Structure Checks (text only — never fake pronunciation scoring)."
            )
        }

        val granted = runCatching {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        }.onFailure { err ->
            Log.w(TAG, "Permission status check failed: ${err::class.java.simpleName}")
        }.getOrDefault(false)

        return if (granted) {
            VoiceCaptureStatusSnapshot(
                availability = VoiceCaptureAvailability.READY,
                statusCode = VoiceCaptureAvailability.READY.statusCode,
                headline = "Microphone permission active",
                detail = "Speak aloud with the studio timer. Audio stays strictly local — written structure checks evaluate phrasing, not acoustic pronunciation."
            )
        } else {
            VoiceCaptureStatusSnapshot(
                availability = VoiceCaptureAvailability.PERMISSION_DENIED,
                statusCode = VoiceCaptureAvailability.PERMISSION_DENIED.statusCode,
                headline = "Microphone permission not granted",
                detail = "Cairn never requires mic access. Continue smoothly with Timed Aloud Drills, TTS Model Audio, and Written Structure Feedback."
            )
        }
    }
}

class EnglishTtsController(context: Context) {
    private val appContext = context.applicationContext
    private val isShutdown = AtomicBoolean(false)
    @Volatile
    private var tts: TextToSpeech? = null

    private val _availability = MutableStateFlow(TtsPlaybackAvailability.INITIALIZING)
    val availability: StateFlow<TtsPlaybackAvailability> = _availability.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        runCatching {
            val engine = TextToSpeech(appContext) { status ->
                if (isShutdown.get()) {
                    // Late init callback after shutdown: release immediately and never flip availability to READY.
                    runCatching {
                        tts?.stop()
                        tts?.shutdown()
                    }.onFailure { err ->
                        Log.w(TAG, "Late TTS cleanup failed: ${err::class.java.simpleName}")
                    }
                    tts = null
                    _availability.value = TtsPlaybackAvailability.UNAVAILABLE
                    _isSpeaking.value = false
                    return@TextToSpeech
                }
                val activeEngine = tts
                if (status == TextToSpeech.SUCCESS && activeEngine != null) {
                    val localeResult = runCatching {
                        activeEngine.setLanguage(Locale.US)
                    }.onFailure { err ->
                        Log.w(TAG, "TTS locale setup failed: ${err::class.java.simpleName}")
                    }.getOrDefault(TextToSpeech.LANG_MISSING_DATA)

                    if (isShutdown.get()) {
                        runCatching {
                            activeEngine.stop()
                            activeEngine.shutdown()
                        }.onFailure { err ->
                            Log.w(TAG, "Post-locale TTS cleanup failed: ${err::class.java.simpleName}")
                        }
                        tts = null
                        _availability.value = TtsPlaybackAvailability.UNAVAILABLE
                        _isSpeaking.value = false
                        return@TextToSpeech
                    }

                    if (localeResult == TextToSpeech.LANG_MISSING_DATA ||
                        localeResult == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        _availability.value = TtsPlaybackAvailability.UNAVAILABLE
                    } else {
                        activeEngine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                if (!isShutdown.get()) _isSpeaking.value = true
                            }

                            override fun onDone(utteranceId: String?) {
                                _isSpeaking.value = false
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                _isSpeaking.value = false
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                _isSpeaking.value = false
                            }
                        })
                        if (!isShutdown.get()) {
                            _availability.value = TtsPlaybackAvailability.READY
                        }
                    }
                } else {
                    _availability.value = TtsPlaybackAvailability.UNAVAILABLE
                }
            }
            if (isShutdown.get()) {
                runCatching {
                    engine.stop()
                    engine.shutdown()
                }.onFailure { err ->
                    Log.w(TAG, "Immediate post-create TTS cleanup failed: ${err::class.java.simpleName}")
                }
                tts = null
                _availability.value = TtsPlaybackAvailability.UNAVAILABLE
            } else {
                tts = engine
            }
        }.onFailure { err ->
            Log.w(TAG, "TTS init failed gracefully: ${err::class.java.simpleName}")
            _availability.value = TtsPlaybackAvailability.UNAVAILABLE
        }
    }

    fun speak(text: String, rate: Float = 1.0f): Boolean {
        if (isShutdown.get()) return false
        val clean = text.trim()
        val engine = tts
        if (clean.isBlank() || engine == null || _availability.value != TtsPlaybackAvailability.READY) {
            return false
        }
        return runCatching {
            engine.setSpeechRate(rate.coerceIn(0.7f, 1.3f))
            val result = engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "cairn_eng_utterance")
            val ok = result == TextToSpeech.SUCCESS
            if (ok && !isShutdown.get()) _isSpeaking.value = true
            ok
        }.onFailure { err ->
            Log.w(TAG, "TTS speak failed: ${err::class.java.simpleName}")
            _isSpeaking.value = false
        }.getOrDefault(false)
    }

    fun stop() {
        runCatching {
            tts?.stop()
        }.onFailure { err ->
            Log.w(TAG, "TTS stop failed: ${err::class.java.simpleName}")
        }
        _isSpeaking.value = false
    }

    fun shutdown() {
        if (!isShutdown.compareAndSet(false, true)) return
        val engine = tts
        tts = null
        runCatching {
            engine?.stop()
            engine?.shutdown()
        }.onFailure { err ->
            Log.w(TAG, "TTS shutdown failed: ${err::class.java.simpleName}")
        }
        _availability.value = TtsPlaybackAvailability.UNAVAILABLE
        _isSpeaking.value = false
    }

    companion object {
        private const val TAG = "EnglishTtsCtrl"
    }
}
