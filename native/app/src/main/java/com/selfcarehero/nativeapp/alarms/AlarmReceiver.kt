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
import com.selfcarehero.nativeapp.MainActivity
import com.selfcarehero.nativeapp.R
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val action = intent.action ?: ACTION_TRIGGER_ALARM

        CoroutineScope(Dispatchers.IO).launch {
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
            val wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "SelfCareHero::AlarmReceiverWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(12_000L)
            }
            try {
                AlarmChannelManager.ensureChannels(appContext)
                val sourceId = intent.getStringExtra(EXTRA_SOURCE_ID) ?: "alarm"
                val sourceType = intent.getStringExtra(EXTRA_SOURCE_TYPE) ?: "multi_day_alarm"
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Self-Care Reminder"
                val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Time for your scheduled check-in."
                val deliveryMode = intent.getStringExtra(EXTRA_DELIVERY_MODE) ?: "normal"
                val snoozeMins = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, 10)
                val soundPreset = intent.getStringExtra(EXTRA_SOUND_PRESET) ?: "chime"
                val customAudioUrl = intent.getStringExtra(EXTRA_CUSTOM_AUDIO_URL)
                val vibrationPattern = intent.getStringExtra(EXTRA_VIBRATION_PATTERN) ?: "pulse"
                val reqCode = intent.getIntExtra(EXTRA_REQUEST_CODE, sourceId.hashCode() and 0x7FFFFFFF)
                val notifId = (reqCode % 900_000) + 1000

                val repo = SanctuaryRepository(appContext)
                val scheduler = NativeAlarmScheduler(appContext)

                when (action) {
                    ACTION_MARK_DONE -> {
                        repo.logAlarmActionAndFriction(
                            taskId = sourceId,
                            taskTitle = title,
                            actionTaken = "complete",
                            reason = "completed_from_notification"
                        )
                        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        nm.cancel(notifId)
                    }

                    ACTION_SNOOZE -> {
                        repo.logAlarmActionAndFriction(
                            taskId = sourceId,
                            taskTitle = title,
                            actionTaken = "snooze",
                            reason = "notification_quick_snooze",
                            snoozeMinutes = snoozeMins
                        )
                        scheduler.scheduleSnooze(
                            sourceId = sourceId,
                            sourceType = sourceType,
                            title = title,
                            message = message,
                            deliveryMode = deliveryMode,
                            snoozeMinutes = snoozeMins
                        )
                        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        nm.cancel(notifId)
                    }

                    ACTION_TRIGGER_ALARM -> {
                        val isHard = deliveryMode == "hard" || deliveryMode == "intrusive"
                        repo.dao.updateAlarmTriggerAudit(
                            id = if (sourceType == "multi_day_alarm") "mda:$sourceId" else if (sourceType == "alert_item") "rm:$sourceId" else sourceId,
                            firedAt = System.currentTimeMillis(),
                            status = "fired:$deliveryMode",
                            nextTrigger = null
                        )

                        if (sourceType != "test") {
                            scheduler.scheduleAllFromRoom()
                        }

                        if (isHard) {
                            postHardAlarmNotification(
                                context = appContext,
                                notifId = notifId,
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
                        } else {
                            postNormalNotification(
                                context = appContext,
                                notifId = notifId,
                                sourceId = sourceId,
                                sourceType = sourceType,
                                title = title,
                                message = message,
                                deliveryMode = deliveryMode,
                                snoozeMins = snoozeMins,
                                requestCode = reqCode
                            )
                        }
                    }
                }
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

    private fun postHardAlarmNotification(
        context: Context,
        notifId: Int,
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
        val fullScreenIntent = Intent(context, HardAlarmActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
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
        }

        val fullScreenPi = PendingIntent.getActivity(
            context,
            requestCode + 20_000,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!canPostNotifications(context)) {
            context.startActivity(fullScreenIntent)
            return
        }

        val notification = NotificationCompat.Builder(context, AlarmChannelManager.CHANNEL_HARD_ALARMS)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("🔔 $title")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPi, true)
            .setContentIntent(fullScreenPi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notifId, notification)

        // If Full-Screen Intent is allowed & device unlocked/interactive, also launch activity directly
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val canFsi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            nm.canUseFullScreenIntent()
        } else true
        if (canFsi && pm.isInteractive) {
            try {
                context.startActivity(fullScreenIntent)
            } catch (_: Exception) {
                // Full-screen notification remains active as safe fallback
            }
        }
    }

    private fun postNormalNotification(
        context: Context,
        notifId: Int,
        sourceId: String,
        sourceType: String,
        title: String,
        message: String,
        deliveryMode: String,
        snoozeMins: Int,
        requestCode: Int
    ) {
        if (!canPostNotifications(context)) return

        val openAppPi = PendingIntent.getActivity(
            context,
            requestCode + 30_000,
            Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val donePi = PendingIntent.getBroadcast(
            context,
            requestCode + 40_000,
            Intent(context, AlarmReceiver::class.java).apply {
                action = ACTION_MARK_DONE
                putExtra(EXTRA_SOURCE_ID, sourceId)
                putExtra(EXTRA_SOURCE_TYPE, sourceType)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_REQUEST_CODE, requestCode)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozePi = PendingIntent.getBroadcast(
            context,
            requestCode + 50_000,
            Intent(context, AlarmReceiver::class.java).apply {
                action = ACTION_SNOOZE
                putExtra(EXTRA_SOURCE_ID, sourceId)
                putExtra(EXTRA_SOURCE_TYPE, sourceType)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_MESSAGE, message)
                putExtra(EXTRA_DELIVERY_MODE, deliveryMode)
                putExtra(EXTRA_SNOOZE_MINUTES, snoozeMins)
                putExtra(EXTRA_REQUEST_CODE, requestCode)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, AlarmChannelManager.CHANNEL_NORMAL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openAppPi)
            .addAction(0, "Complete (+20 XP)", donePi)
            .addAction(0, "Snooze ${snoozeMins}m", snoozePi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notifId, notification)
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.selfcarehero.nativeapp.ACTION_TRIGGER_ALARM"
        const val ACTION_MARK_DONE = "com.selfcarehero.nativeapp.ACTION_MARK_DONE"
        const val ACTION_SNOOZE = "com.selfcarehero.nativeapp.ACTION_SNOOZE"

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
    }
}
