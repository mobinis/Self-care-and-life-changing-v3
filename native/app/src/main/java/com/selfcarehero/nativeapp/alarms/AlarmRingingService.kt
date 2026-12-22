package com.selfcarehero.nativeapp.alarms

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.os.UserManagerCompat
import com.selfcarehero.nativeapp.MainActivity
import com.selfcarehero.nativeapp.R
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import com.selfcarehero.nativeapp.domain.AlarmRingingPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Foreground Service owning active alarm ringing lifecycle (audio, vibration, WakeLock, and FSI
 * notification) adapted from AOSP DeskClock (`AlarmService.kt` + `AlarmNotifications.kt`, Apache 2.0).
 * Ensures alarms still ring reliably on Android 12-16 even when screen is locked, unlocked, or
 * background activity launches are restricted.
 */
class AlarmRingingService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null
    private val autoSilenceHandler = Handler(Looper.getMainLooper())
    private var autoSilenceRunnable: Runnable? = null
    private var silentProbeStopRunnable: Runnable? = null
    private var currentNotifId: Int = DEFAULT_RINGING_NOTIF_ID
    private var currentUniqueKey: String = ""
    private var currentTitle: String = "Cairn"
    private var currentMessage: String = "Tap to complete or log friction reason."
    private var currentSourceId: String = ""
    private var currentCustomAudioUrl: String? = null
    private var currentSoundPreset: String = "chime"
    private var currentVibrationPattern: String = "continuous"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_RINGING
        when (action) {
            ACTION_START_RINGING -> startRinging(intent)
            ACTION_SILENCE_ONLY -> {
                AlarmKlaxonPlayer.setUserSilenced(true)
                AlarmKlaxonPlayer.stop(applicationContext)
                isSilenced = true
            }
            ACTION_RESUME_RINGING -> {
                if (isRinging) {
                    isSilenced = false
                    AlarmKlaxonPlayer.setUserSilenced(false)
                    AlarmKlaxonPlayer.start(
                        context = applicationContext,
                        soundPreset = currentSoundPreset,
                        customAudioUrl = currentCustomAudioUrl,
                        vibrationKey = currentVibrationPattern,
                        crescendoMs = AlarmRingingPolicy.DEFAULT_CRESCENDO_MS
                    )
                }
            }
            ACTION_STOP_RINGING -> stopRingingAndSelf()
        }
        return START_NOT_STICKY
    }

    private fun startRinging(intent: Intent?) {
        runCatching {
            AlarmChannelManager.recreateDeletedChannelsIfNeeded(applicationContext)
            AlarmChannelManager.ensureChannels(applicationContext)
        }

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else 0

        if (intent?.getBooleanExtra(EXTRA_SILENT_SELFTEST, false) == true) {
            if (isRinging) {
                lastSilentSelfTestSkippedBecauseRingingAtMs = System.currentTimeMillis()
                return
            }
            val silentNotifId = 79_999
            val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            val openPi = PendingIntent.getActivity(
                applicationContext,
                silentNotifId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val silentNotification = NotificationCompat.Builder(applicationContext, AlarmChannelManager.CHANNEL_HARD_ALARMS)
                .setSmallIcon(R.drawable.ic_stat_cairn)
                .setContentTitle("Cairn · AD14 Silent Service Probe")
                .setContentText("Verifying Android foreground service & mediaPlayback type...")
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setSilent(true)
                .setOngoing(true)
                .setContentIntent(openPi)
                .build()
            ServiceCompat.startForeground(this, silentNotifId, silentNotification, fgsType)
            lastSilentSelfTestSucceededAtMs = System.currentTimeMillis()
            silentProbeStopRunnable?.let { autoSilenceHandler.removeCallbacks(it) }
            val probeStop = Runnable {
                if (!isRinging) {
                    runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
                    stopSelf()
                }
            }
            silentProbeStopRunnable = probeStop
            autoSilenceHandler.postDelayed(probeStop, 1_000L)
            return
        }

        val sourceId = intent?.getStringExtra(AlarmReceiver.EXTRA_SOURCE_ID) ?: "hard_alarm"
        val uniqueKey = intent?.getStringExtra(AlarmReceiver.EXTRA_UNIQUE_KEY) ?: "active:$sourceId"
        val sourceType = intent?.getStringExtra(AlarmReceiver.EXTRA_SOURCE_TYPE) ?: "multi_day_alarm"
        val title = intent?.getStringExtra(AlarmReceiver.EXTRA_TITLE) ?: "Cairn"
        val message = intent?.getStringExtra(AlarmReceiver.EXTRA_MESSAGE)
            ?: "Full-Screen Intent alarm active. Complete or log friction to dismiss."
        val deliveryMode = intent?.getStringExtra(AlarmReceiver.EXTRA_DELIVERY_MODE) ?: "hard"
        val snoozeMins = (intent?.getIntExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, 5) ?: 5).coerceIn(1, 180)
        val soundPreset = intent?.getStringExtra(AlarmReceiver.EXTRA_SOUND_PRESET) ?: "chime"
        val customAudioUrl = intent?.getStringExtra(AlarmReceiver.EXTRA_CUSTOM_AUDIO_URL)
        val vibrationPattern = intent?.getStringExtra(AlarmReceiver.EXTRA_VIBRATION_PATTERN) ?: "continuous"
        val reqCode = intent?.getIntExtra(AlarmReceiver.EXTRA_REQUEST_CODE, 7001) ?: 7001
        val providedNotifId = intent?.getIntExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, -1) ?: -1
        val notifId = if (providedNotifId > 0) {
            providedNotifId
        } else {
            (((reqCode and 0x7FFFFFFF) % 900_000) + 1000).coerceAtLeast(1000)
        }
        val requestedTimeoutMs = if (sourceType == "test") {
            intent?.getLongExtra(AlarmReceiver.EXTRA_RING_TIMEOUT_MS, 0L)
                ?.takeIf { it > 0L }
                ?.coerceIn(5_000L, MAX_RING_DURATION_MS)
                ?: MAX_RING_DURATION_MS
        } else {
            MAX_RING_DURATION_MS
        }

        val wasRinging = isRinging
        val previousNotifId = currentNotifId
        val previousUniqueKey = currentUniqueKey
        val previousTitle = currentTitle
        val previousMessage = currentMessage

        silentProbeStopRunnable?.let {
            autoSilenceHandler.removeCallbacks(it)
            silentProbeStopRunnable = null
        }

        currentNotifId = notifId
        currentUniqueKey = uniqueKey
        currentTitle = title
        currentMessage = message
        currentSourceId = sourceId
        currentSoundPreset = soundPreset
        currentCustomAudioUrl = customAudioUrl
        currentVibrationPattern = vibrationPattern
        activeNotifId = notifId
        activeSourceId = sourceId
        activeUniqueKey = uniqueKey
        isRinging = true
        isSilenced = false

        val activityIntent = Intent(applicationContext, HardAlarmActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION
            )
            putExtra(AlarmReceiver.EXTRA_UNIQUE_KEY, uniqueKey)
            putExtra(AlarmReceiver.EXTRA_SOURCE_ID, sourceId)
            putExtra(AlarmReceiver.EXTRA_SOURCE_TYPE, sourceType)
            putExtra(AlarmReceiver.EXTRA_TITLE, title)
            putExtra(AlarmReceiver.EXTRA_MESSAGE, message)
            putExtra(AlarmReceiver.EXTRA_DELIVERY_MODE, deliveryMode)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, snoozeMins)
            putExtra(AlarmReceiver.EXTRA_SOUND_PRESET, soundPreset)
            putExtra(AlarmReceiver.EXTRA_CUSTOM_AUDIO_URL, customAudioUrl)
            putExtra(AlarmReceiver.EXTRA_VIBRATION_PATTERN, vibrationPattern)
            putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, notifId)
            putExtra(AlarmReceiver.EXTRA_REQUEST_CODE, reqCode)
        }

        val fullScreenPi = PendingIntent.getActivity(
            applicationContext,
            AlarmReceiver.offsetRequestCode(reqCode, 20_000),
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val donePi = PendingIntent.getBroadcast(
            applicationContext,
            AlarmReceiver.offsetRequestCode(reqCode, 40_000),
            Intent(applicationContext, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_MARK_DONE
                putExtra(AlarmReceiver.EXTRA_UNIQUE_KEY, uniqueKey)
                putExtra(AlarmReceiver.EXTRA_SOURCE_ID, sourceId)
                putExtra(AlarmReceiver.EXTRA_SOURCE_TYPE, sourceType)
                putExtra(AlarmReceiver.EXTRA_TITLE, title)
                putExtra(AlarmReceiver.EXTRA_MESSAGE, message)
                putExtra(AlarmReceiver.EXTRA_DELIVERY_MODE, deliveryMode)
                putExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, snoozeMins)
                putExtra(AlarmReceiver.EXTRA_SOUND_PRESET, soundPreset)
                putExtra(AlarmReceiver.EXTRA_CUSTOM_AUDIO_URL, customAudioUrl)
                putExtra(AlarmReceiver.EXTRA_VIBRATION_PATTERN, vibrationPattern)
                putExtra(AlarmReceiver.EXTRA_REQUEST_CODE, reqCode)
                putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, notifId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozePi = PendingIntent.getBroadcast(
            applicationContext,
            AlarmReceiver.offsetRequestCode(reqCode, 50_000),
            Intent(applicationContext, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_SNOOZE
                putExtra(AlarmReceiver.EXTRA_UNIQUE_KEY, uniqueKey)
                putExtra(AlarmReceiver.EXTRA_SOURCE_ID, sourceId)
                putExtra(AlarmReceiver.EXTRA_SOURCE_TYPE, sourceType)
                putExtra(AlarmReceiver.EXTRA_TITLE, title)
                putExtra(AlarmReceiver.EXTRA_MESSAGE, message)
                putExtra(AlarmReceiver.EXTRA_DELIVERY_MODE, deliveryMode)
                putExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, snoozeMins)
                putExtra(AlarmReceiver.EXTRA_SOUND_PRESET, soundPreset)
                putExtra(AlarmReceiver.EXTRA_CUSTOM_AUDIO_URL, customAudioUrl)
                putExtra(AlarmReceiver.EXTRA_VIBRATION_PATTERN, vibrationPattern)
                putExtra(AlarmReceiver.EXTRA_REQUEST_CODE, reqCode)
                putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, notifId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissPi = PendingIntent.getBroadcast(
            applicationContext,
            AlarmReceiver.offsetRequestCode(reqCode, 60_000),
            Intent(applicationContext, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_DISMISS
                putExtra(AlarmReceiver.EXTRA_UNIQUE_KEY, uniqueKey)
                putExtra(AlarmReceiver.EXTRA_SOURCE_ID, sourceId)
                putExtra(AlarmReceiver.EXTRA_SOURCE_TYPE, sourceType)
                putExtra(AlarmReceiver.EXTRA_TITLE, title)
                putExtra(AlarmReceiver.EXTRA_MESSAGE, message)
                putExtra(AlarmReceiver.EXTRA_DELIVERY_MODE, deliveryMode)
                putExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, snoozeMins)
                putExtra(AlarmReceiver.EXTRA_SOUND_PRESET, soundPreset)
                putExtra(AlarmReceiver.EXTRA_CUSTOM_AUDIO_URL, customAudioUrl)
                putExtra(AlarmReceiver.EXTRA_VIBRATION_PATTERN, vibrationPattern)
                putExtra(AlarmReceiver.EXTRA_REQUEST_CODE, reqCode)
                putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, notifId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val publicRinging = NotificationCompat.Builder(applicationContext, AlarmChannelManager.CHANNEL_HARD_ALARMS)
            .setSmallIcon(R.drawable.ic_stat_cairn)
            .setContentTitle("Cairn · Scheduled Alarm")
            .setContentText("Unlock to view alarm details.")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()

        val notification = NotificationCompat.Builder(applicationContext, AlarmChannelManager.CHANNEL_HARD_ALARMS)
            .setSmallIcon(R.drawable.ic_stat_cairn)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicRinging)
            .setOngoing(true)
            .setAutoCancel(false)
            .setLocalOnly(true)
            .setContentIntent(fullScreenPi)
            .setFullScreenIntent(fullScreenPi, true)
            .addAction(0, "Done (+20 XP)", donePi)
            .addAction(0, "Snooze ${snoozeMins}m", snoozePi)
            .addAction(0, "Dismiss", dismissPi)
            .build()

        // Promote to foreground FIRST so Android never throws ForegroundServiceDidNotStartInTimeException
        // due to WakeLock acquisition or Room/Keystore cold-start latency.
        ServiceCompat.startForeground(this, notifId, notification, fgsType)

        acquireRingingWakeLock(requestedTimeoutMs)

        if (wasRinging && previousNotifId != notifId) {
            postMissedAlarmNotification(
                missedNotifId = AlarmReceiver.missedNotificationId(previousNotifId),
                title = previousTitle,
                detailText = "$previousMessage (superseded by $title)"
            )
            persistStateTransitionIfUnlocked(
                uniqueKey = previousUniqueKey,
                state = AlarmInstanceState.MISSED,
                eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_MISSED,
                eventDetail = "superseded_by_concurrent_alarm"
            )
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            runCatching { nm.cancel(previousNotifId) }
        }

        persistStateTransitionIfUnlocked(
            uniqueKey = uniqueKey,
            state = AlarmInstanceState.RINGING,
            eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_RINGING_STARTED,
            eventDetail = "mode=$deliveryMode;notifId=$notifId"
        )

        AlarmKlaxonPlayer.start(
            context = applicationContext,
            soundPreset = soundPreset,
            customAudioUrl = customAudioUrl,
            vibrationKey = vibrationPattern,
            crescendoMs = AlarmRingingPolicy.DEFAULT_CRESCENDO_MS
        )

        scheduleAutoSilenceTimeout(ringKey = uniqueKey, timeoutMs = requestedTimeoutMs)

        // Best-effort direct open when interactive & allowed; FSI notification guarantees lockscreen wake
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val canFsi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            nm.canUseFullScreenIntent()
        } else true
        if (canFsi && pm.isInteractive) {
            runCatching { startActivity(activityIntent) }
        }
    }

    private fun scheduleAutoSilenceTimeout(ringKey: String, timeoutMs: Long = MAX_RING_DURATION_MS) {
        autoSilenceRunnable?.let { autoSilenceHandler.removeCallbacks(it) }
        val timeoutRunnable = Runnable {
            if (isRinging && currentUniqueKey == ringKey) {
                val secs = (timeoutMs / 1000L).coerceAtLeast(1L)
                val label = if (timeoutMs < 60_000L) "${secs}s" else "${timeoutMs / 60_000L}m"
                persistStateTransitionIfUnlocked(
                    uniqueKey = currentUniqueKey,
                    state = AlarmInstanceState.MISSED,
                    eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_MISSED,
                    eventDetail = "auto_silence_timeout_$label"
                )
                postMissedAlarmNotification(
                    missedNotifId = AlarmReceiver.missedNotificationId(currentNotifId),
                    title = currentTitle,
                    detailText = "$currentMessage (silenced after $label)"
                )
                stopRingingAndSelf()
            }
        }
        autoSilenceRunnable = timeoutRunnable
        autoSilenceHandler.postDelayed(timeoutRunnable, timeoutMs)
    }

    private fun persistStateTransitionIfUnlocked(
        uniqueKey: String,
        state: AlarmInstanceState,
        eventType: String? = null,
        eventDetail: String = ""
    ) {
        if (uniqueKey.isBlank()) return
        val nowMs = System.currentTimeMillis()
        if (!UserManagerCompat.isUserUnlocked(applicationContext)) {
            if (!eventType.isNullOrBlank()) {
                runCatching {
                    val normType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.normalizeEventType(eventType)
                    val safeId = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.sanitizeAlarmId(uniqueKey)
                    val safeDetail = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.sanitizeTechnicalDetail(eventDetail)
                    DeviceProtectedAlarmStore(applicationContext).appendEvent(safeId, normType, safeDetail, nowMs)
                }
            }
            return
        }
        serviceScope.launch {
            runCatching {
                val repo = SanctuaryRepository(applicationContext)
                repo.dao.updateAlarmInstanceStateByKey(
                    uniqueKey = uniqueKey,
                    state = state.name,
                    snoozeUntilMs = null,
                    updatedAtMs = nowMs
                )
                if (!eventType.isNullOrBlank()) {
                    repo.recordAlarmEvent(
                        alarmId = uniqueKey,
                        eventType = eventType,
                        detail = eventDetail,
                        timestampMs = nowMs
                    )
                }
            }
        }
    }

    private fun postMissedAlarmNotification(missedNotifId: Int, title: String, detailText: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openPi = PendingIntent.getActivity(
            applicationContext,
            missedNotifId,
            Intent(applicationContext, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, "reminders")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val bodyText = detailText.ifBlank { "Missed: $title. Pick it up whenever you are ready." }
        val publicMissed = NotificationCompat.Builder(applicationContext, AlarmChannelManager.CHANNEL_MISSED_ALARMS)
            .setSmallIcon(R.drawable.ic_stat_cairn)
            .setContentTitle("Cairn · Missed Alarm")
            .setContentText("Unlock to view missed alarm details.")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()

        val missedNotif = NotificationCompat.Builder(applicationContext, AlarmChannelManager.CHANNEL_MISSED_ALARMS)
            .setSmallIcon(R.drawable.ic_stat_cairn)
            .setContentTitle("Cairn · Missed: $title")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicMissed)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()
        runCatching { nm.notify(missedNotifId, missedNotif) }
    }

    private fun acquireRingingWakeLock(timeoutMs: Long = MAX_RING_DURATION_MS) {
        val safeTimeoutMs = timeoutMs.coerceIn(5_000L, MAX_RING_DURATION_MS + 30_000L)
        releaseRingingWakeLock()
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "SelfCareHero::AlarmRingingWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(safeTimeoutMs)
            }
        }.onFailure { error ->
            Log.w(TAG, "Failed to acquire ringing WakeLock: ${error::class.java.simpleName}")
            runCatching {
                DeviceProtectedAlarmStore(applicationContext).appendEvent(
                    alarmId = "ringing_service",
                    eventType = AlarmEventDiagnosticPolicy.EVENT_ERROR,
                    detail = "wakelock_acquire_failed=${error::class.java.simpleName}"
                )
            }
        }
    }

    private fun releaseRingingWakeLock() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to release ringing WakeLock: ${e::class.java.simpleName}")
            runCatching {
                DeviceProtectedAlarmStore(applicationContext).appendEvent(
                    alarmId = "ringing_service",
                    eventType = AlarmEventDiagnosticPolicy.EVENT_ERROR,
                    detail = "wakelock_release_failed=${e::class.java.simpleName}"
                )
            }
        } finally {
            wakeLock = null
        }
    }

    private fun stopRingingAndSelf() {
        autoSilenceRunnable?.let { autoSilenceHandler.removeCallbacks(it) }
        autoSilenceRunnable = null
        silentProbeStopRunnable?.let { autoSilenceHandler.removeCallbacks(it) }
        silentProbeStopRunnable = null
        AlarmKlaxonPlayer.stop(applicationContext)
        isRinging = false
        isSilenced = false
        activeSourceId = null
        activeUniqueKey = null
        val notifToCancel = currentNotifId
        activeNotifId = -1

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { nm.cancel(notifToCancel) }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)

        sendBroadcast(
            Intent(ACTION_ALARM_RINGING_STOPPED).apply {
                setPackage(packageName)
                putExtra(AlarmReceiver.EXTRA_SOURCE_ID, currentSourceId)
            }
        )

        releaseRingingWakeLock()
        stopSelf()
    }

    override fun onDestroy() {
        autoSilenceRunnable?.let { autoSilenceHandler.removeCallbacks(it) }
        autoSilenceRunnable = null
        silentProbeStopRunnable?.let { autoSilenceHandler.removeCallbacks(it) }
        silentProbeStopRunnable = null
        AlarmKlaxonPlayer.stop(applicationContext)
        isRinging = false
        isSilenced = false
        activeSourceId = null
        activeUniqueKey = null
        activeNotifId = -1
        releaseRingingWakeLock()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AlarmRingingService"
        const val ACTION_START_RINGING = "com.selfcarehero.nativeapp.ACTION_START_RINGING"
        const val ACTION_SILENCE_ONLY = "com.selfcarehero.nativeapp.ACTION_SILENCE_ONLY"
        const val ACTION_RESUME_RINGING = "com.selfcarehero.nativeapp.ACTION_RESUME_RINGING"
        const val ACTION_STOP_RINGING = "com.selfcarehero.nativeapp.ACTION_STOP_RINGING"
        const val ACTION_ALARM_RINGING_STOPPED = "com.selfcarehero.nativeapp.ACTION_ALARM_RINGING_STOPPED"
        const val EXTRA_SILENT_SELFTEST = "com.selfcarehero.nativeapp.EXTRA_SILENT_SELFTEST"

        private const val DEFAULT_RINGING_NOTIF_ID = 7001
        private const val MAX_RING_DURATION_MS = AlarmRingingPolicy.MAX_RING_DURATION_MS

        private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        @Volatile
        var isRinging: Boolean = false
            private set

        @Volatile
        var isSilenced: Boolean = false
            private set

        @Volatile
        var activeNotifId: Int = -1
            private set

        @Volatile
        var activeSourceId: String? = null
            private set

        @Volatile
        var activeUniqueKey: String? = null
            private set

        @Volatile
        var lastSilentSelfTestSucceededAtMs: Long = 0L
            private set

        @Volatile
        var lastSilentSelfTestSkippedBecauseRingingAtMs: Long = 0L
            private set

        fun buildStartIntent(context: Context, sourceIntent: Intent): Intent {
            return Intent(context, AlarmRingingService::class.java).apply {
                action = ACTION_START_RINGING
                putExtra(AlarmReceiver.EXTRA_UNIQUE_KEY, sourceIntent.getStringExtra(AlarmReceiver.EXTRA_UNIQUE_KEY))
                putExtra(AlarmReceiver.EXTRA_SOURCE_ID, sourceIntent.getStringExtra(AlarmReceiver.EXTRA_SOURCE_ID))
                putExtra(AlarmReceiver.EXTRA_SOURCE_TYPE, sourceIntent.getStringExtra(AlarmReceiver.EXTRA_SOURCE_TYPE))
                putExtra(AlarmReceiver.EXTRA_TITLE, sourceIntent.getStringExtra(AlarmReceiver.EXTRA_TITLE))
                putExtra(AlarmReceiver.EXTRA_MESSAGE, sourceIntent.getStringExtra(AlarmReceiver.EXTRA_MESSAGE))
                putExtra(AlarmReceiver.EXTRA_DELIVERY_MODE, sourceIntent.getStringExtra(AlarmReceiver.EXTRA_DELIVERY_MODE))
                putExtra(
                    AlarmReceiver.EXTRA_SNOOZE_MINUTES,
                    sourceIntent.getIntExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, 5).coerceIn(1, 180)
                )
                putExtra(AlarmReceiver.EXTRA_SOUND_PRESET, sourceIntent.getStringExtra(AlarmReceiver.EXTRA_SOUND_PRESET))
                putExtra(AlarmReceiver.EXTRA_CUSTOM_AUDIO_URL, sourceIntent.getStringExtra(AlarmReceiver.EXTRA_CUSTOM_AUDIO_URL))
                putExtra(AlarmReceiver.EXTRA_VIBRATION_PATTERN, sourceIntent.getStringExtra(AlarmReceiver.EXTRA_VIBRATION_PATTERN))
                if (sourceIntent.hasExtra(AlarmReceiver.EXTRA_REQUEST_CODE)) {
                    putExtra(AlarmReceiver.EXTRA_REQUEST_CODE, sourceIntent.getIntExtra(AlarmReceiver.EXTRA_REQUEST_CODE, 7001))
                }
                if (sourceIntent.hasExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID)) {
                    putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, sourceIntent.getIntExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, DEFAULT_RINGING_NOTIF_ID))
                }
                if (sourceIntent.hasExtra(AlarmReceiver.EXTRA_RING_TIMEOUT_MS)) {
                    putExtra(AlarmReceiver.EXTRA_RING_TIMEOUT_MS, sourceIntent.getLongExtra(AlarmReceiver.EXTRA_RING_TIMEOUT_MS, 0L))
                }
                if (sourceIntent.hasExtra(AlarmReceiver.EXTRA_PREVIEW_ONLY)) {
                    putExtra(AlarmReceiver.EXTRA_PREVIEW_ONLY, sourceIntent.getBooleanExtra(AlarmReceiver.EXTRA_PREVIEW_ONLY, false))
                }
            }
        }

        fun buildSilentSelfTestIntent(context: Context): Intent {
            return Intent(context, AlarmRingingService::class.java).apply {
                action = ACTION_START_RINGING
                putExtra(EXTRA_SILENT_SELFTEST, true)
            }
        }

        fun silenceOnly(context: Context) {
            if (!isRinging) return
            runCatching {
                context.startService(
                    Intent(context, AlarmRingingService::class.java).apply { action = ACTION_SILENCE_ONLY }
                )
            }
        }

        fun resumeRinging(context: Context) {
            if (!isRinging) return
            runCatching {
                context.startService(
                    Intent(context, AlarmRingingService::class.java).apply { action = ACTION_RESUME_RINGING }
                )
            }
        }

        fun stopRinging(context: Context) {
            val appCtx = context.applicationContext
            AlarmKlaxonPlayer.stop(appCtx)
            val fallbackNotifId = activeNotifId
            val dispatched = if (isRinging) {
                runCatching {
                    appCtx.startService(
                        Intent(appCtx, AlarmRingingService::class.java).apply { action = ACTION_STOP_RINGING }
                    )
                }.isSuccess
            } else {
                false
            }
            if (!dispatched) {
                if (fallbackNotifId > 0) {
                    runCatching {
                        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        nm.cancel(fallbackNotifId)
                    }
                }
                isRinging = false
                isSilenced = false
                activeNotifId = -1
                activeSourceId = null
                activeUniqueKey = null
            }
        }
    }
}
