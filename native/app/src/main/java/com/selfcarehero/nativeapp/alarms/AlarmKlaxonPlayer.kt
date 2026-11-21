package com.selfcarehero.nativeapp.alarms

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Message
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.selfcarehero.nativeapp.domain.AlarmRingingPolicy
import java.io.File

/**
 * Background-thread alarm sound & vibration controller adapted from AOSP DeskClock
 * (`AsyncRingtonePlayer.kt` and `AlarmKlaxon.kt`, Apache 2.0 License).
 * Runs MediaPlayer + AudioFocus + Vibration on a dedicated HandlerThread to prevent UI ANRs.
 */
object AlarmKlaxonPlayer {
    private const val MSG_START = 1
    private const val MSG_STOP = 2
    private const val MSG_RAMP_VOLUME = 3
    private const val MSG_PAUSE_FOR_FOCUS = 4
    private const val MSG_DUCK_FOR_FOCUS = 5
    private const val MSG_RESUME_FROM_FOCUS = 6
    private const val VOLUME_STEP_INTERVAL_MS = 100L
    private const val DEFAULT_CRESCENDO_MS = AlarmRingingPolicy.DEFAULT_CRESCENDO_MS

    private val lock = Any()
    private var handler: Handler? = null
    private var mediaPlayer: MediaPlayer? = null
    private var toneGenerator: ToneGenerator? = null
    private var vibrator: Vibrator? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var startTimestampMs: Long = 0L
    private var crescendoDurationMs: Long = DEFAULT_CRESCENDO_MS
    private var currentConfig: PlayConfig? = null
    private var focusState = AlarmRingingPolicy.AudioFocusState(isRinging = false, userSilenced = false)

    @Volatile
    var isPlaying: Boolean = false
        private set

    private data class PlayConfig(
        val customAudioUrl: String?,
        val vibrationKey: String,
        val crescendoMs: Long
    )

    fun start(
        context: Context,
        customAudioUrl: String?,
        vibrationKey: String,
        crescendoMs: Long = DEFAULT_CRESCENDO_MS
    ) {
        val appContext = context.applicationContext
        val cfg = PlayConfig(customAudioUrl, vibrationKey, crescendoMs)
        synchronized(lock) {
            currentConfig = cfg
            focusState = AlarmRingingPolicy.AudioFocusState(isRinging = true, userSilenced = false)
            val h = getOrCreateHandler(appContext)
            h.removeMessages(MSG_START)
            h.removeMessages(MSG_RAMP_VOLUME)
            h.sendMessage(h.obtainMessage(MSG_START, cfg))
        }
    }

    fun setUserSilenced(silenced: Boolean) {
        synchronized(lock) {
            focusState = focusState.copy(userSilenced = silenced)
        }
    }

    fun stop(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            currentConfig = null
            focusState = AlarmRingingPolicy.AudioFocusState(isRinging = false, userSilenced = false)
            val h = handler
            if (h != null) {
                h.removeMessages(MSG_START)
                h.removeMessages(MSG_RAMP_VOLUME)
                h.removeMessages(MSG_PAUSE_FOR_FOCUS)
                h.removeMessages(MSG_DUCK_FOR_FOCUS)
                h.removeMessages(MSG_RESUME_FROM_FOCUS)
                h.sendEmptyMessage(MSG_STOP)
            } else {
                stopOnWorkerThread(appContext)
            }
        }
    }

    private fun getOrCreateHandler(appContext: Context): Handler {
        handler?.let { return it }
        val thread = HandlerThread("selfcare-alarm-klaxon").apply { start() }
        return object : Handler(thread.looper) {
            override fun handleMessage(msg: Message) {
                when (msg.what) {
                    MSG_START -> {
                        val cfg = msg.obj as PlayConfig
                        stopPlaybackOnlyOnWorkerThread()
                        startOnWorkerThread(appContext, cfg)
                    }
                    MSG_RAMP_VOLUME -> {
                        if (adjustVolumeStep()) {
                            sendEmptyMessageDelayed(MSG_RAMP_VOLUME, VOLUME_STEP_INTERVAL_MS)
                        }
                    }
                    MSG_PAUSE_FOR_FOCUS -> pauseForTransientFocusOnWorkerThread()
                    MSG_DUCK_FOR_FOCUS -> runCatching { mediaPlayer?.setVolume(0.25f, 0.25f) }
                    MSG_RESUME_FROM_FOCUS -> resumeAfterFocusGainOnWorkerThread(appContext)
                    MSG_STOP -> stopOnWorkerThread(appContext)
                }
            }
        }.also { handler = it }
    }

    private fun startOnWorkerThread(context: Context, cfg: PlayConfig) {
        isPlaying = true
        crescendoDurationMs = cfg.crescendoMs.coerceAtLeast(0L)
        startTimestampMs = System.currentTimeMillis()

        requestAlarmAudioFocus(context)

        val candidateUris = buildCandidateUris(cfg.customAudioUrl)
        var startedPlayer = false
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        for (uri in candidateUris) {
            var candidatePlayer: MediaPlayer? = null
            try {
                candidatePlayer = MediaPlayer().apply {
                    setAudioAttributes(alarmAttrs)
                    setDataSource(context, uri)
                    isLooping = true
                    setOnErrorListener { _, _, _ ->
                        startEmergencyToneFallback()
                        true
                    }
                    prepare()
                    val initialVol = if (crescendoDurationMs > 0L) 0.15f else 1.0f
                    setVolume(initialVol, initialVol)
                    start()
                }
                mediaPlayer = candidatePlayer
                startedPlayer = true
                break
            } catch (_: Exception) {
                runCatching { candidatePlayer?.release() }
            }
        }

        if (!startedPlayer) {
            startEmergencyToneFallback()
        } else if (crescendoDurationMs > 0L) {
            handler?.sendEmptyMessageDelayed(MSG_RAMP_VOLUME, VOLUME_STEP_INTERVAL_MS)
        }

        startVibration(context, cfg.vibrationKey)
    }

    private fun pauseForTransientFocusOnWorkerThread() {
        handler?.removeMessages(MSG_RAMP_VOLUME)
        runCatching { mediaPlayer?.let { if (it.isPlaying) it.pause() } }
        runCatching { toneGenerator?.stopTone() }
        runCatching { vibrator?.cancel() }
    }

    private fun resumeAfterFocusGainOnWorkerThread(context: Context) {
        val cfg = currentConfig ?: return
        val player = mediaPlayer
        if (player != null) {
            runCatching {
                player.start()
                val gain = AlarmRingingPolicy.crescendoGain(
                    elapsedMs = System.currentTimeMillis() - startTimestampMs,
                    crescendoDurationMs = crescendoDurationMs
                )
                player.setVolume(gain, gain)
                if (gain < 1.0f) {
                    handler?.sendEmptyMessageDelayed(MSG_RAMP_VOLUME, VOLUME_STEP_INTERVAL_MS)
                }
            }.onFailure {
                startEmergencyToneFallback()
            }
        } else {
            startEmergencyToneFallback()
        }
        startVibration(context, cfg.vibrationKey)
    }

    private fun adjustVolumeStep(): Boolean {
        val player = mediaPlayer ?: return false
        if (focusState.pausedByTransientFocus || focusState.duckedByFocus || focusState.userSilenced) {
            return false
        }
        val gain = AlarmRingingPolicy.crescendoGain(
            elapsedMs = System.currentTimeMillis() - startTimestampMs,
            crescendoDurationMs = crescendoDurationMs
        )
        runCatching { player.setVolume(gain, gain) }
        return gain < 1.0f
    }

    private fun buildCandidateUris(customAudioUrl: String?): List<Uri> {
        val list = mutableListOf<Uri>()
        if (!customAudioUrl.isNullOrBlank()) {
            runCatching {
                val raw = customAudioUrl.trim()
                if (raw.startsWith("/")) {
                    val file = File(raw)
                    if (file.exists() && file.canRead()) Uri.fromFile(file) else null
                } else {
                    Uri.parse(raw)
                }
            }.getOrNull()?.let { list.add(it) }
        }
        runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) }.getOrNull()?.let { list.add(it) }
        runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE) }.getOrNull()?.let { list.add(it) }
        runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) }.getOrNull()?.let { list.add(it) }
        return list.distinct()
    }

    private fun startEmergencyToneFallback() {
        try {
            toneGenerator?.release()
            toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 90).apply {
                startTone(ToneGenerator.TONE_SUP_RINGTONE)
            }
        } catch (_: Exception) {
        }
    }

    private fun startVibration(context: Context, vibrationKey: String) {
        if (vibrationKey == "none") return
        try {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (!vib.hasVibrator()) return
            vibrator = vib
            val pattern = when (vibrationKey) {
                "subtle" -> longArrayOf(0L, 180L, 600L, 180L, 1200L)
                "pulse" -> longArrayOf(0L, 350L, 250L, 350L, 650L)
                "sos" -> longArrayOf(0L, 150L, 120L, 150L, 120L, 150L, 300L, 420L, 150L, 420L, 150L, 420L, 500L)
                else -> longArrayOf(0L, 500L, 350L, 500L, 350L)
            }
            val effect = VibrationEffect.createWaveform(pattern, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vib.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(
                    effect,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun handleFocusCallback(appContext: Context, focusChange: Int) {
        val action: AlarmRingingPolicy.PlaybackAction
        val h: Handler?
        synchronized(lock) {
            val (nextState, resolvedAction) = AlarmRingingPolicy.onAudioFocusChange(focusState, focusChange)
            focusState = nextState
            action = resolvedAction
            h = handler
        }
        when (action) {
            AlarmRingingPolicy.PlaybackAction.PAUSE_FOR_CALL_OR_FOCUS -> h?.sendEmptyMessage(MSG_PAUSE_FOR_FOCUS)
            AlarmRingingPolicy.PlaybackAction.DUCK_VOLUME -> h?.sendEmptyMessage(MSG_DUCK_FOR_FOCUS)
            AlarmRingingPolicy.PlaybackAction.RESUME_FULL_PLAYBACK -> h?.sendEmptyMessage(MSG_RESUME_FROM_FOCUS)
            AlarmRingingPolicy.PlaybackAction.STOP_PLAYBACK -> stop(appContext)
            AlarmRingingPolicy.PlaybackAction.NONE -> Unit
        }
    }

    private fun requestAlarmAudioFocus(context: Context) {
        try {
            val appContext = context.applicationContext
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener { change ->
                    handleFocusCallback(appContext, change)
                }
                .build()
            audioFocusRequest = req
            am.requestAudioFocus(req)
        } catch (_: Exception) {
        }
    }

    private fun abandonAlarmAudioFocus(context: Context) {
        try {
            val req = audioFocusRequest ?: return
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.abandonAudioFocusRequest(req)
        } catch (_: Exception) {
        } finally {
            audioFocusRequest = null
        }
    }

    private fun stopPlaybackOnlyOnWorkerThread() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
        try {
            toneGenerator?.stopTone()
            toneGenerator?.release()
        } catch (_: Exception) {
        } finally {
            toneGenerator = null
        }
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        } finally {
            vibrator = null
        }
    }

    private fun stopOnWorkerThread(context: Context) {
        isPlaying = false
        stopPlaybackOnlyOnWorkerThread()
        abandonAlarmAudioFocus(context)
    }
}
