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
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy
import com.selfcarehero.nativeapp.domain.AlarmPresetWavSynthesizer
import com.selfcarehero.nativeapp.domain.AlarmRingingPolicy
import com.selfcarehero.nativeapp.domain.BuiltInSoundPreset
import java.io.File
import java.util.Locale
import kotlin.math.min

/**
 * Background-thread alarm sound & vibration controller adapted from AOSP DeskClock
 * (`AsyncRingtonePlayer.kt` and `AlarmKlaxon.kt`, Apache 2.0 License).
 * Runs MediaPlayer + AudioFocus + Vibration on a dedicated HandlerThread to prevent UI ANRs.
 */
object AlarmKlaxonPlayer {
    private const val TAG = "AlarmKlaxonPlayer"
    private const val MSG_START = 1
    private const val MSG_STOP = 2
    private const val MSG_RAMP_VOLUME = 3
    private const val MSG_PAUSE_FOR_FOCUS = 4
    private const val MSG_DUCK_FOR_FOCUS = 5
    private const val MSG_RESUME_FROM_FOCUS = 6
    private const val MSG_PREVIEW = 7
    private const val MSG_STOP_PREVIEW = 8
    private const val VOLUME_STEP_INTERVAL_MS = 100L
    private const val DEFAULT_CRESCENDO_MS = AlarmRingingPolicy.DEFAULT_CRESCENDO_MS

    private val lock = Any()
    private val wavLock = Any()
    private var handler: Handler? = null
    private var mediaPlayer: MediaPlayer? = null
    private var previewPlayer: MediaPlayer? = null
    private var toneGenerator: ToneGenerator? = null
    private var vibrator: Vibrator? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var startElapsedRealtimeMs: Long = 0L
    private var crescendoDurationMs: Long = DEFAULT_CRESCENDO_MS
    private var currentConfig: PlayConfig? = null
    private var focusState = AlarmRingingPolicy.AudioFocusState(isRinging = false, userSilenced = false)

    @Volatile
    var isPlaying: Boolean = false
        private set

    @Volatile
    var isPreviewing: Boolean = false
        private set

    private data class PlayConfig(
        val soundPreset: String,
        val customAudioUrl: String?,
        val vibrationKey: String,
        val crescendoMs: Long
    )

    private data class PreviewConfig(
        val soundPreset: String,
        val customAudioUrl: String?,
        val durationMs: Long
    )

    fun start(
        context: Context,
        customAudioUrl: String?,
        vibrationKey: String,
        crescendoMs: Long = DEFAULT_CRESCENDO_MS,
        soundPreset: String = "chime"
    ) {
        val appContext = context.applicationContext
        val cfg = PlayConfig(soundPreset, customAudioUrl, vibrationKey, crescendoMs)
        synchronized(lock) {
            currentConfig = cfg
            focusState = AlarmRingingPolicy.AudioFocusState(isRinging = true, userSilenced = false)
            val h = getOrCreateHandler(appContext)
            h.removeMessages(MSG_PREVIEW)
            h.removeMessages(MSG_STOP_PREVIEW)
            h.removeMessages(MSG_START)
            h.removeMessages(MSG_RAMP_VOLUME)
            h.sendMessage(h.obtainMessage(MSG_START, cfg))
        }
    }

    fun preview(
        context: Context,
        soundPreset: String,
        customAudioUrl: String?,
        durationMs: Long = 4_500L
    ) {
        val appContext = context.applicationContext
        val cfg = PreviewConfig(soundPreset, customAudioUrl, durationMs.coerceIn(1_500L, 10_000L))
        synchronized(lock) {
            if (isPlaying) return
            val h = getOrCreateHandler(appContext)
            h.removeMessages(MSG_PREVIEW)
            h.removeMessages(MSG_STOP_PREVIEW)
            h.sendMessage(h.obtainMessage(MSG_PREVIEW, cfg))
        }
    }

    fun stopPreview(context: Context) {
        synchronized(lock) {
            val h = handler
            if (h != null) {
                h.removeMessages(MSG_PREVIEW)
                h.removeMessages(MSG_STOP_PREVIEW)
                h.sendEmptyMessage(MSG_STOP_PREVIEW)
            } else {
                stopPreviewOnWorkerThread()
            }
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
            isPlaying = false
            currentConfig = null
            focusState = AlarmRingingPolicy.AudioFocusState(isRinging = false, userSilenced = false)
            val h = handler
            if (h != null) {
                h.removeMessages(MSG_START)
                h.removeMessages(MSG_RAMP_VOLUME)
                h.removeMessages(MSG_PAUSE_FOR_FOCUS)
                h.removeMessages(MSG_DUCK_FOR_FOCUS)
                h.removeMessages(MSG_RESUME_FROM_FOCUS)
                h.removeMessages(MSG_PREVIEW)
                h.removeMessages(MSG_STOP_PREVIEW)
                h.sendEmptyMessage(MSG_STOP)
            } else {
                stopOnWorkerThread(appContext)
            }
        }
    }

    private fun getOrCreateHandler(appContext: Context): Handler {
        handler?.let { return it }
        val thread = HandlerThread("selfcare-alarm-klaxon").apply {
            setUncaughtExceptionHandler { _, _ ->
                synchronized(lock) {
                    handler = null
                    isPlaying = false
                    isPreviewing = false
                }
            }
            start()
        }
        return object : Handler(thread.looper) {
            override fun handleMessage(msg: Message) {
                when (msg.what) {
                    MSG_START -> {
                        stopPreviewOnWorkerThread()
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
                    MSG_DUCK_FOR_FOCUS -> {
                        val currentGain = AlarmRingingPolicy.crescendoGain(
                            elapsedMs = (SystemClock.elapsedRealtime() - startElapsedRealtimeMs).coerceAtLeast(0L),
                            crescendoDurationMs = crescendoDurationMs
                        )
                        val ducked = min(currentGain, 0.25f)
                        runCatching { mediaPlayer?.setVolume(ducked, ducked) }
                    }
                    MSG_RESUME_FROM_FOCUS -> resumeAfterFocusGainOnWorkerThread(appContext)
                    MSG_STOP -> stopOnWorkerThread(appContext)
                    MSG_PREVIEW -> {
                        val cfg = msg.obj as PreviewConfig
                        startPreviewOnWorkerThread(appContext, cfg)
                    }
                    MSG_STOP_PREVIEW -> stopPreviewOnWorkerThread()
                }
            }
        }.also { handler = it }
    }

    private fun isStillActiveConfig(cfg: PlayConfig): Boolean = synchronized(lock) {
        focusState.isRinging && currentConfig === cfg
    }

    private fun startOnWorkerThread(context: Context, cfg: PlayConfig) {
        if (!isStillActiveConfig(cfg)) return
        isPlaying = true
        crescendoDurationMs = cfg.crescendoMs.coerceAtLeast(0L)
        startElapsedRealtimeMs = SystemClock.elapsedRealtime()

        val focusResult = requestAlarmAudioFocus(context)
        if (focusResult == AudioManager.AUDIOFOCUS_REQUEST_DELAYED) {
            synchronized(lock) {
                focusState = focusState.copy(pausedByTransientFocus = true)
            }
            startVibration(context, cfg.vibrationKey)
            return
        }

        val candidateUris = buildCandidateUris(context, cfg.soundPreset, cfg.customAudioUrl, logFallback = true)
        var startedPlayer = false
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        for (uri in candidateUris) {
            if (!isStillActiveConfig(cfg)) return
            if (uri.scheme.equals("content", ignoreCase = true) && !isContentUriReadable(context, uri)) {
                continue
            }
            var candidatePlayer: MediaPlayer? = null
            try {
                candidatePlayer = MediaPlayer().apply {
                    setAudioAttributes(alarmAttrs)
                    setDataSource(context, uri)
                    isLooping = true
                    setOnErrorListener { _, _, _ ->
                        val shouldFallback = synchronized(lock) {
                            isPlaying && !focusState.userSilenced && !focusState.pausedByTransientFocus
                        }
                        if (shouldFallback) {
                            startEmergencyToneFallback(context)
                        }
                        true
                    }
                    prepare()
                    if (!isStillActiveConfig(cfg)) {
                        runCatching { release() }
                        return
                    }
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

        if (!isStillActiveConfig(cfg)) {
            stopPlaybackOnlyOnWorkerThread()
            return
        }

        val silencedNow = synchronized(lock) { focusState.userSilenced || focusState.pausedByTransientFocus }
        if (!startedPlayer) {
            if (!silencedNow) startEmergencyToneFallback(context)
        } else if (crescendoDurationMs > 0L && !silencedNow) {
            handler?.sendEmptyMessageDelayed(MSG_RAMP_VOLUME, VOLUME_STEP_INTERVAL_MS)
        }

        if (!silencedNow) {
            startVibration(context, cfg.vibrationKey)
        }
    }

    private fun isContentUriReadable(context: Context, uri: Uri): Boolean {
        return runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
    }

    private fun startPreviewOnWorkerThread(context: Context, cfg: PreviewConfig) {
        stopPreviewOnWorkerThread()
        val blocked = synchronized(lock) { isPlaying || focusState.isRinging }
        if (blocked) return
        isPreviewing = true
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val uris = buildCandidateUris(context, cfg.soundPreset, cfg.customAudioUrl, logFallback = false)
        var started = false
        for (uri in uris) {
            var candidate: MediaPlayer? = null
            try {
                candidate = MediaPlayer().apply {
                    setAudioAttributes(alarmAttrs)
                    setDataSource(context, uri)
                    isLooping = true
                    prepare()
                    setVolume(0.75f, 0.75f)
                    start()
                }
                previewPlayer = candidate
                started = true
                break
            } catch (_: Exception) {
                runCatching { candidate?.release() }
            }
        }
        if (!started) {
            isPreviewing = false
        } else {
            handler?.sendEmptyMessageDelayed(MSG_STOP_PREVIEW, cfg.durationMs)
        }
    }

    private fun stopPreviewOnWorkerThread() {
        isPreviewing = false
        try {
            previewPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to stop preview player: ${e::class.java.simpleName}")
        } finally {
            previewPlayer = null
        }
    }

    private fun pauseForTransientFocusOnWorkerThread() {
        handler?.removeMessages(MSG_RAMP_VOLUME)
        runCatching { mediaPlayer?.let { if (it.isPlaying) it.pause() } }
        runCatching { toneGenerator?.stopTone() }
        runCatching { vibrator?.cancel() }
    }

    private fun resumeAfterFocusGainOnWorkerThread(context: Context) {
        val cfg = synchronized(lock) { currentConfig } ?: return
        if (!isStillActiveConfig(cfg)) return
        val player = mediaPlayer
        if (player != null) {
            runCatching {
                player.start()
                val gain = AlarmRingingPolicy.crescendoGain(
                    elapsedMs = (SystemClock.elapsedRealtime() - startElapsedRealtimeMs).coerceAtLeast(0L),
                    crescendoDurationMs = crescendoDurationMs
                )
                player.setVolume(gain, gain)
                if (gain < 1.0f) {
                    handler?.sendEmptyMessageDelayed(MSG_RAMP_VOLUME, VOLUME_STEP_INTERVAL_MS)
                }
            }.onFailure {
                runCatching { player.release() }
                if (mediaPlayer === player) mediaPlayer = null
                startEmergencyToneFallback(context)
            }
        } else {
            startOnWorkerThread(context, cfg)
            return
        }
        startVibration(context, cfg.vibrationKey)
    }

    private fun adjustVolumeStep(): Boolean {
        val player = mediaPlayer ?: return false
        val blocked = synchronized(lock) {
            !isPlaying || focusState.pausedByTransientFocus || focusState.duckedByFocus || focusState.userSilenced
        }
        if (blocked) {
            return false
        }
        val gain = AlarmRingingPolicy.crescendoGain(
            elapsedMs = (SystemClock.elapsedRealtime() - startElapsedRealtimeMs).coerceAtLeast(0L),
            crescendoDurationMs = crescendoDurationMs
        )
        runCatching { player.setVolume(gain, gain) }
        return gain < 1.0f
    }

    private fun resolveSafeCustomAudioUri(context: Context, rawUrl: String): Uri? {
        val raw = rawUrl.trim()
        if (raw.isEmpty()) return null
        val allowedRoots = buildList {
            runCatching { context.filesDir.canonicalPath }.getOrNull()?.let { add(it) }
            runCatching { context.noBackupFilesDir.canonicalPath }.getOrNull()?.let { add(it) }
            runCatching { context.cacheDir.canonicalPath }.getOrNull()?.let { add(it) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching { context.createDeviceProtectedStorageContext().noBackupFilesDir.canonicalPath }
                    .getOrNull()
                    ?.let { add(it) }
            }
        }.distinct()

        fun validateLocalFile(path: String): Uri? {
            val file = File(path)
            val canonical = file.canonicalPath
            val insideAppRoot = allowedRoots.any { root ->
                canonical == root || canonical.startsWith(root + File.separator)
            }
            return if (insideAppRoot && file.exists() && file.isFile && file.canRead() && file.length() > 0L) {
                Uri.fromFile(file)
            } else {
                null
            }
        }

        return if (raw.startsWith("/")) {
            validateLocalFile(raw)
        } else {
            val parsed = Uri.parse(raw)
            when (parsed.scheme?.lowercase(Locale.ROOT)) {
                "content", "android.resource" -> parsed
                "file" -> parsed.path?.let { validateLocalFile(it) }
                else -> null
            }
        }
    }

    private fun buildCandidateUris(
        context: Context,
        soundPreset: String,
        customAudioUrl: String?,
        logFallback: Boolean
    ): List<Uri> {
        val list = mutableListOf<Uri>()
        var customFailed = false
        if (!customAudioUrl.isNullOrBlank()) {
            val resolved = runCatching {
                resolveSafeCustomAudioUri(context, customAudioUrl)
            }.getOrNull()
            if (resolved != null) {
                list.add(resolved)
            } else {
                customFailed = true
            }
        }

        if (customFailed && logFallback) {
            runCatching {
                DeviceProtectedAlarmStore(context).appendEvent(
                    alarmId = "klaxon_audio",
                    eventType = AlarmEventDiagnosticPolicy.EVENT_ERROR,
                    detail = "custom_audio_missing_fallback_to_preset"
                )
            }
        }

        val normalizedPreset = BuiltInSoundPreset.fromKey(soundPreset)
        if (normalizedPreset != BuiltInSoundPreset.SYSTEM_DEFAULT) {
            resolveOrCreatePresetWavUri(context, normalizedPreset)?.let { list.add(it) }
        }

        runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) }.getOrNull()?.let { list.add(it) }
        runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE) }.getOrNull()?.let { list.add(it) }
        runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) }.getOrNull()?.let { list.add(it) }
        return list.distinct()
    }

    private fun resolveOrCreatePresetWavUri(context: Context, preset: BuiltInSoundPreset): Uri? {
        return synchronized(wavLock) {
            runCatching {
                val baseDir = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    context.createDeviceProtectedStorageContext().noBackupFilesDir
                } else {
                    context.noBackupFilesDir
                }
                val presetDir = File(baseDir, "preset_sounds").apply { mkdirs() }
                val wavFile = File(presetDir, "${preset.key}_v1.wav")
                if (!wavFile.exists() || wavFile.length() < 44L) {
                    val bytes = AlarmPresetWavSynthesizer.synthesizeWav(preset)
                    val atomicWav = androidx.core.util.AtomicFile(wavFile)
                    var out: java.io.FileOutputStream? = null
                    try {
                        out = atomicWav.startWrite()
                        out.write(bytes)
                        out.flush()
                        runCatching { out.fd.sync() }
                        atomicWav.finishWrite(out)
                        out = null
                    } catch (err: Exception) {
                        out?.let { runCatching { atomicWav.failWrite(it) } }
                        throw err
                    }
                }
                if (wavFile.exists() && wavFile.canRead()) Uri.fromFile(wavFile) else null
            }.getOrNull()
        }
    }

    private fun startEmergencyToneFallback(context: Context? = null) {
        val allowed = synchronized(lock) {
            isPlaying && focusState.isRinging && !focusState.userSilenced && !focusState.pausedByTransientFocus
        }
        if (!allowed) return
        var nextTone: ToneGenerator? = null
        try {
            toneGenerator?.release()
            toneGenerator = null
            nextTone = ToneGenerator(AudioManager.STREAM_ALARM, 90)
            nextTone.startTone(ToneGenerator.TONE_SUP_RINGTONE)
            toneGenerator = nextTone
        } catch (e: Exception) {
            runCatching { nextTone?.release() }
            Log.w(TAG, "Emergency alarm tone fallback failed: ${e::class.java.simpleName}")
            if (context != null) {
                runCatching {
                    DeviceProtectedAlarmStore(context).appendEvent(
                        alarmId = "klaxon_audio",
                        eventType = AlarmEventDiagnosticPolicy.EVENT_ERROR,
                        detail = "emergency_tone_fallback_failed=${e::class.java.simpleName}"
                    )
                }
            }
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
        } catch (e: Exception) {
            Log.w(TAG, "Alarm vibration failed: ${e::class.java.simpleName}")
            runCatching {
                DeviceProtectedAlarmStore(context).appendEvent(
                    alarmId = "klaxon_vibration",
                    eventType = AlarmEventDiagnosticPolicy.EVENT_ERROR,
                    detail = "vibration_failed=${e::class.java.simpleName}"
                )
            }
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

    private fun requestAlarmAudioFocus(context: Context): Int {
        return try {
            val appContext = context.applicationContext
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            // Abandon any prior request so repeated start() calls never leak focus registrations
            audioFocusRequest?.let { prev ->
                runCatching { am.abandonAudioFocusRequest(prev) }
                audioFocusRequest = null
            }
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
            val result = am.requestAudioFocus(req)
            if (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED || result == AudioManager.AUDIOFOCUS_REQUEST_DELAYED) {
                audioFocusRequest = req
            }
            result
        } catch (_: Exception) {
            AudioManager.AUDIOFOCUS_REQUEST_FAILED
        }
    }

    private fun abandonAlarmAudioFocus(context: Context) {
        try {
            val req = audioFocusRequest ?: return
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.abandonAudioFocusRequest(req)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to abandon alarm audio focus: ${e::class.java.simpleName}")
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
        } catch (e: Exception) {
            Log.w(TAG, "Failed to stop mediaPlayer: ${e::class.java.simpleName}")
        } finally {
            mediaPlayer = null
        }
        try {
            toneGenerator?.stopTone()
            toneGenerator?.release()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to stop toneGenerator: ${e::class.java.simpleName}")
        } finally {
            toneGenerator = null
        }
        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to cancel vibrator: ${e::class.java.simpleName}")
        } finally {
            vibrator = null
        }
    }

    private fun stopOnWorkerThread(context: Context) {
        isPlaying = false
        stopPreviewOnWorkerThread()
        stopPlaybackOnlyOnWorkerThread()
        abandonAlarmAudioFocus(context)
    }
}
