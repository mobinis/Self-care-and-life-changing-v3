package com.selfcarehero.nativeapp.alarms

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.os.UserManagerCompat
import com.selfcarehero.nativeapp.MainActivity
import com.selfcarehero.nativeapp.R
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        receiverScope.launch {
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
            val wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "SelfCareHero::AlarmReceiverWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(10_000L)
            }
            try {
                withTimeoutOrNull(8_500L) {
                AlarmChannelManager.recreateDeletedChannelsIfNeeded(appContext)
                AlarmChannelManager.ensureChannels(appContext)
                val uniqueKey = intent.getStringExtra(EXTRA_UNIQUE_KEY) ?: ""
                val sourceId = intent.getStringExtra(EXTRA_SOURCE_ID) ?: "alarm"
                val sourceType = intent.getStringExtra(EXTRA_SOURCE_TYPE) ?: "multi_day_alarm"
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Cairn"
                val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Time for your scheduled check-in."
                val deliveryMode = intent.getStringExtra(EXTRA_DELIVERY_MODE) ?: "normal"
                val snoozeMins = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, 10).coerceIn(1, 180)
                val soundPreset = intent.getStringExtra(EXTRA_SOUND_PRESET) ?: "chime"
                val customAudioUrl = intent.getStringExtra(EXTRA_CUSTOM_AUDIO_URL)
                val vibrationPattern = intent.getStringExtra(EXTRA_VIBRATION_PATTERN) ?: "pulse"
                val reqCode = intent.getIntExtra(
                    EXTRA_REQUEST_CODE,
                    ((sourceId.hashCode() and 0x7FFFFFFF) % 99_999_999) + 1
                )
                val notifId = intent.getIntExtra(
                    EXTRA_NOTIFICATION_ID,
                    ((reqCode and 0x7FFFFFFF) % 900_000) + 1000
                )

                val scheduler = NativeAlarmScheduler(appContext)

                when (action) {
                    ACTION_MARK_DONE -> {
                        AlarmRingingService.stopRinging(appContext)
                        scheduler.clearPendingSnooze(sourceId)
                        scheduler.markInstanceDismissedSync(uniqueKey.ifBlank { null }, sourceId)
                        if (UserManagerCompat.isUserUnlocked(appContext)) {
                            runCatching {
                                SanctuaryRepository(appContext).logAlarmActionAndFriction(
                                    taskId = sourceId,
                                    taskTitle = title,
                                    actionTaken = "complete",
                                    reason = "completed_from_notification"
                                )
                            }
                        }
                        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        runCatching { nm.cancel(notifId) }
                    }

                    ACTION_SNOOZE -> {
                        AlarmRingingService.stopRinging(appContext)
                        if (UserManagerCompat.isUserUnlocked(appContext)) {
                            runCatching {
                                SanctuaryRepository(appContext).logAlarmActionAndFriction(
                                    taskId = sourceId,
                                    taskTitle = title,
                                    actionTaken = "snooze",
                                    reason = "notification_quick_snooze",
                                    snoozeMinutes = snoozeMins
                                )
                            }
                        }
                        runCatching {
                            scheduler.scheduleSnoozeSync(
                                sourceId = sourceId,
                                sourceType = sourceType,
                                title = title,
                                message = message,
                                deliveryMode = deliveryMode,
                                snoozeMinutes = snoozeMins,
                                soundPreset = soundPreset,
                                customAudioUrl = customAudioUrl,
                                vibrationPattern = vibrationPattern
                            )
                        }
                        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        runCatching { nm.cancel(notifId) }
                    }

                    ACTION_DISMISS -> {
                        AlarmRingingService.stopRinging(appContext)
                        scheduler.clearPendingSnooze(sourceId)
                        scheduler.markInstanceDismissedSync(uniqueKey.ifBlank { null }, sourceId)
                        if (UserManagerCompat.isUserUnlocked(appContext)) {
                            runCatching {
                                SanctuaryRepository(appContext).logAlarmActionAndFriction(
                                    taskId = sourceId,
                                    taskTitle = title,
                                    actionTaken = "dismiss",
                                    reason = "dismissed_from_notification"
                                )
                            }
                        }
                        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        runCatching { nm.cancel(notifId) }
                    }

                    ACTION_TRIGGER_ALARM -> {
                        val isHard = deliveryMode == "hard" || deliveryMode == "intrusive"
                        val nowMs = System.currentTimeMillis()
                        val plannedMs = intent.getLongExtra(EXTRA_PLANNED_TRIGGER_MS, 0L)
                        val driftSuffix = if (plannedMs > 0L) {
                            ";plannedMs=$plannedMs;driftMs=${nowMs - plannedMs}"
                        } else ""

                        // 1. Dispatch ringing / notification FIRST so cold-start DB/Keystore work never delays or drops an alarm.
                        if (isHard) {
                            val startResult = runCatching {
                                ContextCompat.startForegroundService(
                                    appContext,
                                    AlarmRingingService.buildStartIntent(appContext, intent)
                                )
                            }
                            if (startResult.isFailure) {
                                val errName = startResult.exceptionOrNull()?.javaClass?.simpleName ?: "unknown"
                                runCatching {
                                    scheduler.recordEventSync(
                                        alarmId = uniqueKey.ifBlank { sourceId },
                                        eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_ERROR,
                                        detail = "fgs_start_rejected_fallback_fsi;err=$errName"
                                    )
                                }
                                postHardFallbackNotification(
                                    context = appContext,
                                    notifId = notifId,
                                    uniqueKey = uniqueKey,
                                    sourceId = sourceId,
                                    sourceType = sourceType,
                                    title = title,
                                    message = message,
                                    deliveryMode = deliveryMode,
                                    snoozeMins = snoozeMins,
                                    soundPreset = soundPreset,
                                    customAudioUrl = customAudioUrl,
                                    vibrationPattern = vibrationPattern,
                                    requestCode = reqCode
                                )
                                AlarmKlaxonPlayer.start(
                                    context = appContext,
                                    soundPreset = soundPreset,
                                    customAudioUrl = customAudioUrl,
                                    vibrationKey = vibrationPattern,
                                    crescendoMs = 6_000L
                                )
                            }
                        } else {
                            postNormalNotification(
                                context = appContext,
                                notifId = notifId,
                                uniqueKey = uniqueKey,
                                sourceId = sourceId,
                                sourceType = sourceType,
                                title = title,
                                message = message,
                                deliveryMode = deliveryMode,
                                snoozeMins = snoozeMins,
                                soundPreset = soundPreset,
                                customAudioUrl = customAudioUrl,
                                vibrationPattern = vibrationPattern,
                                requestCode = reqCode
                            )
                        }

                        // 2. Clean up fired snooze/test keys and record diagnostic events safely.
                        if (uniqueKey.startsWith("snooze:")) {
                            runCatching { scheduler.clearPendingSnooze(sourceId) }
                        }
                        if (sourceType == "test" && uniqueKey.isNotBlank()) {
                            runCatching { scheduler.removeFromDirectBootStore(uniqueKey) }
                        }
                        runCatching { scheduler.recordAlarmFired(title = title, mode = deliveryMode, firedAtMs = nowMs) }
                        runCatching {
                            scheduler.recordEventSync(
                                alarmId = uniqueKey.ifBlank { sourceId },
                                eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_FIRED,
                                detail = "mode=$deliveryMode;sourceType=$sourceType$driftSuffix",
                                timestampMs = nowMs
                            )
                        }

                        // 3. Persist audit state and advance recurring schedule without cancelling the live firing key.
                        if (UserManagerCompat.isUserUnlocked(appContext)) {
                            runCatching {
                                val repo = SanctuaryRepository(appContext)
                                val auditId = when (sourceType) {
                                    "multi_day_alarm" -> "mda:$sourceId"
                                    "alert_item" -> "rm:$sourceId"
                                    else -> null
                                }
                                if (auditId != null) {
                                    repo.dao.updateAlarmTriggerAudit(
                                        id = auditId,
                                        firedAt = nowMs,
                                        status = "fired:$deliveryMode",
                                        nextTrigger = null
                                    )
                                }
                                if (uniqueKey.isNotBlank()) {
                                    repo.dao.updateAlarmInstanceStateByKey(
                                        uniqueKey = uniqueKey,
                                        state = if (isHard) AlarmInstanceState.RINGING.name else AlarmInstanceState.DISMISSED.name,
                                        snoozeUntilMs = null,
                                        updatedAtMs = nowMs
                                    )
                                }
                                if (sourceType != "test") {
                                    val liveSet = setOfNotNull(uniqueKey.ifBlank { null }.takeIf { isHard })
                                    val firedSet = setOfNotNull(uniqueKey.ifBlank { null })
                                    // Exclude only the just-fired occurrence so back-to-back alarms 1 minute apart are never skipped
                                    scheduler.scheduleAllFromRoom(
                                        minLeadMs = 0L,
                                        excludeLiveKeys = liveSet,
                                        excludeFiredKeys = firedSet
                                    )
                                }
                            }
                        }
                    }
                }
                } // end withTimeoutOrNull
            } catch (_: Exception) {
                // Swallow unexpected receiver exceptions so WakeLock and PendingResult always finish cleanly
            } finally {
                if (wakeLock.isHeld) {
                    wakeLock.release()
                }
                pendingResult.finish()
            }
        }
    }

    private fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun postHardFallbackNotification(
        context: Context,
        notifId: Int,
        uniqueKey: String,
        sourceId: String,
        sourceType: String,
        title: String,
        message: String,
        deliveryMode: String,
        snoozeMins: Int,
        soundPreset: String,
        customAudioUrl: String?,
        vibrationPattern: String,
        requestCode: Int
    ) {
        if (!canPostNotifications(context)) return

        val activityIntent = Intent(context, HardAlarmActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(EXTRA_UNIQUE_KEY, uniqueKey)
            putExtra(EXTRA_SOURCE_ID, sourceId)
            putExtra(EXTRA_SOURCE_TYPE, sourceType)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
            putExtra(EXTRA_DELIVERY_MODE, deliveryMode)
            putExtra(EXTRA_SNOOZE_MINUTES, snoozeMins)
            putExtra(EXTRA_SOUND_PRESET, soundPreset)
            putExtra(EXTRA_CUSTOM_AUDIO_URL, customAudioUrl)
            putExtra(EXTRA_VIBRATION_PATTERN, vibrationPattern)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
            putExtra(EXTRA_REQUEST_CODE, requestCode)
        }

        val fullScreenPi = PendingIntent.getActivity(
            context,
            offsetRequestCode(requestCode, 20_000),
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val donePi = buildActionPi(context, ACTION_MARK_DONE, offsetRequestCode(requestCode, 40_000), uniqueKey, sourceId, sourceType, title, message, deliveryMode, snoozeMins, soundPreset, customAudioUrl, vibrationPattern, notifId, requestCode)
        val snoozePi = buildActionPi(context, ACTION_SNOOZE, offsetRequestCode(requestCode, 50_000), uniqueKey, sourceId, sourceType, title, message, deliveryMode, snoozeMins, soundPreset, customAudioUrl, vibrationPattern, notifId, requestCode)
        val dismissPi = buildActionPi(context, ACTION_DISMISS, offsetRequestCode(requestCode, 60_000), uniqueKey, sourceId, sourceType, title, message, deliveryMode, snoozeMins, soundPreset, customAudioUrl, vibrationPattern, notifId, requestCode)

        val publicHard = NotificationCompat.Builder(context, AlarmChannelManager.CHANNEL_HARD_ALARMS)
            .setSmallIcon(R.drawable.ic_stat_cairn)
            .setContentTitle("Cairn · Scheduled Alarm")
            .setContentText("Unlock to view alarm details.")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()

        val notification = NotificationCompat.Builder(context, AlarmChannelManager.CHANNEL_HARD_ALARMS)
            .setSmallIcon(R.drawable.ic_stat_cairn)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicHard)
            .setOngoing(true)
            .setAutoCancel(false)
            .setLocalOnly(true)
            .setContentIntent(fullScreenPi)
            .setFullScreenIntent(fullScreenPi, true)
            .addAction(0, "Done (+20 XP)", donePi)
            .addAction(0, "Snooze ${snoozeMins}m", snoozePi)
            .addAction(0, "Dismiss", dismissPi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { nm.notify(notifId, notification) }
    }

    private fun postNormalNotification(
        context: Context,
        notifId: Int,
        uniqueKey: String,
        sourceId: String,
        sourceType: String,
        title: String,
        message: String,
        deliveryMode: String,
        snoozeMins: Int,
        soundPreset: String,
        customAudioUrl: String?,
        vibrationPattern: String,
        requestCode: Int
    ) {
        if (!canPostNotifications(context)) return

        val openAppPi = PendingIntent.getActivity(
            context,
            offsetRequestCode(requestCode, 30_000),
            Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, "reminders")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val donePi = buildActionPi(context, ACTION_MARK_DONE, offsetRequestCode(requestCode, 40_000), uniqueKey, sourceId, sourceType, title, message, deliveryMode, snoozeMins, soundPreset, customAudioUrl, vibrationPattern, notifId, requestCode)
        val snoozePi = buildActionPi(context, ACTION_SNOOZE, offsetRequestCode(requestCode, 50_000), uniqueKey, sourceId, sourceType, title, message, deliveryMode, snoozeMins, soundPreset, customAudioUrl, vibrationPattern, notifId, requestCode)

        val publicReminder = NotificationCompat.Builder(context, AlarmChannelManager.CHANNEL_NORMAL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_cairn)
            .setContentTitle("Cairn · Reminder")
            .setContentText("Unlock to view reminder details.")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()

        val notification = NotificationCompat.Builder(context, AlarmChannelManager.CHANNEL_NORMAL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_cairn)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicReminder)
            .setAutoCancel(true)
            .setContentIntent(openAppPi)
            .addAction(0, "Complete (+20 XP)", donePi)
            .addAction(0, "Snooze ${snoozeMins}m", snoozePi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { nm.notify(notifId, notification) }
    }

    private fun buildActionPi(
        context: Context,
        actionName: String,
        piReqCode: Int,
        uniqueKey: String,
        sourceId: String,
        sourceType: String,
        title: String,
        message: String,
        deliveryMode: String,
        snoozeMins: Int,
        soundPreset: String,
        customAudioUrl: String?,
        vibrationPattern: String,
        notifId: Int,
        requestCode: Int
    ): PendingIntent {
        return PendingIntent.getBroadcast(
            context,
            piReqCode,
            Intent(context, AlarmReceiver::class.java).apply {
                action = actionName
                putExtra(EXTRA_UNIQUE_KEY, uniqueKey)
                putExtra(EXTRA_SOURCE_ID, sourceId)
                putExtra(EXTRA_SOURCE_TYPE, sourceType)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_MESSAGE, message)
                putExtra(EXTRA_DELIVERY_MODE, deliveryMode)
                putExtra(EXTRA_SNOOZE_MINUTES, snoozeMins)
                putExtra(EXTRA_SOUND_PRESET, soundPreset)
                putExtra(EXTRA_CUSTOM_AUDIO_URL, customAudioUrl)
                putExtra(EXTRA_VIBRATION_PATTERN, vibrationPattern)
                putExtra(EXTRA_REQUEST_CODE, requestCode)
                putExtra(EXTRA_NOTIFICATION_ID, notifId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        fun offsetRequestCode(base: Int, offset: Int): Int =
            ((base and 0x7FFFFFFF) % 90_000_000) + (offset and 0x7FFFFFFF) % 90_000_000

        fun missedNotificationId(baseId: Int): Int =
            ((baseId and 0x7FFFFFFF) % 800_000) + 1_100_000

        const val ACTION_TRIGGER_ALARM = "com.selfcarehero.nativeapp.ACTION_TRIGGER_ALARM"
        const val ACTION_MARK_DONE = "com.selfcarehero.nativeapp.ACTION_MARK_DONE"
        const val ACTION_SNOOZE = "com.selfcarehero.nativeapp.ACTION_SNOOZE"
        const val ACTION_DISMISS = "com.selfcarehero.nativeapp.ACTION_DISMISS"

        const val EXTRA_UNIQUE_KEY = "extra_unique_key"
        const val EXTRA_SOURCE_ID = "extra_source_id"
        const val EXTRA_SOURCE_TYPE = "extra_source_type"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_DELIVERY_MODE = "extra_delivery_mode"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
        const val EXTRA_CATEGORY = "extra_category"
        const val EXTRA_SOUND_PRESET = "extra_sound_preset"
        const val EXTRA_CUSTOM_AUDIO_URL = "extra_custom_audio_url"
        const val EXTRA_VIBRATION_PATTERN = "extra_vibration_pattern"
        const val EXTRA_REQUEST_CODE = "extra_request_code"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_RING_TIMEOUT_MS = "extra_ring_timeout_ms"
        const val EXTRA_PLANNED_TRIGGER_MS = "extra_planned_trigger_ms"
        const val EXTRA_PREVIEW_ONLY = "extra_preview_only"

        private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private val SUPPORTED_ACTIONS = setOf(
            ACTION_TRIGGER_ALARM,
            ACTION_MARK_DONE,
            ACTION_SNOOZE,
            ACTION_DISMISS
        )
    }
}
