package com.selfcarehero.nativeapp.alarms

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.selfcarehero.nativeapp.MainActivity
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance

data class AlarmPermissionSnapshot(
    val notificationsGranted: Boolean,
    val exactAlarmGranted: Boolean,
    val fullScreenIntentGranted: Boolean,
    val ignoringBatteryOptimizations: Boolean
) {
    val allCoreGranted: Boolean
        get() = notificationsGranted && exactAlarmGranted && fullScreenIntentGranted
}

class NativeAlarmScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun getPermissionSnapshot(): AlarmPermissionSnapshot {
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val exactGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        val fsiGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.canUseFullScreenIntent()
        } else {
            true
        }

        val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryExempt = pm.isIgnoringBatteryOptimizations(appContext.packageName)

        return AlarmPermissionSnapshot(
            notificationsGranted = notifGranted,
            exactAlarmGranted = exactGranted,
            fullScreenIntentGranted = fsiGranted,
            ignoringBatteryOptimizations = batteryExempt
        )
    }

    fun buildExactAlarmSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${appContext.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            buildAppDetailsSettingsIntent()
        }
    }

    fun buildFullScreenIntentSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = Uri.parse("package:${appContext.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            buildNotificationSettingsIntent()
        }
    }

    fun buildNotificationSettingsIntent(): Intent {
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildBatteryOptimizationSettingsIntent(): Intent {
        return Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun buildAppDetailsSettingsIntent(): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${appContext.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    suspend fun scheduleAllFromRoom(): Int {
        AlarmChannelManager.ensureChannels(appContext)
        val repo = SanctuaryRepository(appContext)
        val state = repo.ensureInitialized()
        val settings = repo.settingsStore.getSnapshot()

        val plan = AlarmNextTriggerCalculator.buildReschedulePlan(
            multiDayAlarms = state.multiDayAlarms.orEmpty(),
            alerts = state.rm,
            timeBlocks = state.timeBlocks.orEmpty(),
            horizonPlans = state.futureHorizonPlans.orEmpty(),
            defaultDeliveryMode = settings.defaultDeliveryMode,
            nowEpochMs = System.currentTimeMillis()
        )

        var scheduledCount = 0
        plan.forEach { instance ->
            if (scheduleInstance(instance)) {
                scheduledCount++
            }
        }
        return scheduledCount
    }

    fun scheduleInstance(instance: ScheduledAlarmInstance): Boolean {
        AlarmChannelManager.ensureChannels(appContext)
        val triggerIntent = Intent(appContext, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(AlarmReceiver.EXTRA_UNIQUE_KEY, instance.uniqueKey)
            putExtra(AlarmReceiver.EXTRA_SOURCE_ID, instance.sourceId)
            putExtra(AlarmReceiver.EXTRA_SOURCE_TYPE, instance.sourceType)
            putExtra(AlarmReceiver.EXTRA_TITLE, instance.title)
            putExtra(AlarmReceiver.EXTRA_MESSAGE, instance.message)
            putExtra(AlarmReceiver.EXTRA_DELIVERY_MODE, instance.deliveryMode)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, instance.snoozeDurationMinutes)
            putExtra(AlarmReceiver.EXTRA_CATEGORY, instance.category)
            putExtra(AlarmReceiver.EXTRA_SOUND_PRESET, instance.soundPreset)
            putExtra(AlarmReceiver.EXTRA_CUSTOM_AUDIO_URL, instance.customAudioUrl)
            putExtra(AlarmReceiver.EXTRA_VIBRATION_PATTERN, instance.vibrationPattern)
            putExtra(AlarmReceiver.EXTRA_REQUEST_CODE, instance.requestCode)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            instance.requestCode,
            triggerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isHard = instance.deliveryMode == "hard" || instance.deliveryMode == "intrusive"
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        return try {
            if (isHard && canExact) {
                val showIntent = PendingIntent.getActivity(
                    appContext,
                    instance.requestCode + 10_000,
                    Intent(appContext, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val info = AlarmManager.AlarmClockInfo(instance.triggerAtEpochMs, showIntent)
                alarmManager.setAlarmClock(info, pendingIntent)
            } else if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    instance.triggerAtEpochMs,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    instance.triggerAtEpochMs,
                    pendingIntent
                )
            }
            true
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                instance.triggerAtEpochMs,
                pendingIntent
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun scheduleQuickTestAlarm(delaySeconds: Int = 5, hardMode: Boolean): ScheduledAlarmInstance {
        val now = System.currentTimeMillis()
        val triggerMs = now + delaySeconds * 1000L
        val mode = if (hardMode) "hard" else "normal"
        val key = "test:${mode}:$now"
        val instance = ScheduledAlarmInstance(
            uniqueKey = key,
            sourceId = if (hardMode) "test_hard_alarm" else "test_normal_reminder",
            sourceType = "test",
            requestCode = AlarmNextTriggerCalculator.stableRequestCode(key),
            title = if (hardMode) "Hard Lockscreen Alarm Test" else "Normal Exact Reminder Test",
            message = if (hardMode) {
                "Lock screen bypass active — complete or log friction reason to silence."
            } else {
                "Exact notification fired on schedule via AlarmManager."
            },
            triggerAtEpochMs = triggerMs,
            deliveryMode = mode,
            snoozeDurationMinutes = 5,
            category = "routine",
            soundPreset = "chime",
            customAudioUrl = null,
            vibrationPattern = if (hardMode) "continuous" else "pulse"
        )
        scheduleInstance(instance)
        return instance
    }

    fun scheduleSnooze(
        sourceId: String,
        sourceType: String,
        title: String,
        message: String,
        deliveryMode: String,
        snoozeMinutes: Int
    ): ScheduledAlarmInstance {
        val triggerMs = System.currentTimeMillis() + snoozeMinutes.coerceAtLeast(1) * 60_000L
        val key = "snooze:$sourceId"
        val instance = ScheduledAlarmInstance(
            uniqueKey = key,
            sourceId = sourceId,
            sourceType = sourceType,
            requestCode = AlarmNextTriggerCalculator.stableRequestCode(key),
            title = "$title (Snoozed ${snoozeMinutes}m)",
            message = message,
            triggerAtEpochMs = triggerMs,
            deliveryMode = deliveryMode,
            snoozeDurationMinutes = snoozeMinutes,
            category = "snoozed",
            soundPreset = "chime",
            customAudioUrl = null,
            vibrationPattern = if (deliveryMode == "hard" || deliveryMode == "intrusive") "continuous" else "pulse"
        )
        scheduleInstance(instance)
        return instance
    }

    fun cancelAlarm(uniqueKey: String) {
        val reqCode = AlarmNextTriggerCalculator.stableRequestCode(uniqueKey)
        val intent = Intent(appContext, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            appContext,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }
}
