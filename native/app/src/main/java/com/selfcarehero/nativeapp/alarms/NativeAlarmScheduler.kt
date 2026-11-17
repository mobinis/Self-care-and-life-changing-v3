package com.selfcarehero.nativeapp.alarms

import android.Manifest
import android.app.ActivityManager
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.selfcarehero.nativeapp.MainActivity
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.AdaptiveReminderEngine
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.PendingSnoozeRecord
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encodeToString

data class AlarmPermissionSnapshot(
    val notificationsGranted: Boolean,
    val exactAlarmGranted: Boolean,
    val fullScreenIntentGranted: Boolean,
    val ignoringBatteryOptimizations: Boolean
) {
    val allCoreGranted: Boolean
        get() = notificationsGranted && exactAlarmGranted && fullScreenIntentGranted
}

data class AlarmHealthReport(
    val permissions: AlarmPermissionSnapshot,
    val notificationsEnabledInSystem: Boolean,
    val hardChannelUsable: Boolean,
    val normalChannelUsable: Boolean,
    val hardChannelBypassDnd: Boolean,
    val backgroundRestricted: Boolean,
    val powerSaveModeActive: Boolean,
    val dndActive: Boolean,
    val alarmVolumeLevel: Int,
    val alarmVolumeMax: Int,
    val scheduledCount: Int,
    val nextAlarmAtMs: Long?,
    val nextAlarmTitle: String?,
    val lastRescheduledAtMs: Long,
    val lastFiredAtMs: Long,
    val lastFiredTitle: String?,
    val lastScheduleMode: String
) {
    val isAlarmVolumeZero: Boolean get() = alarmVolumeLevel <= 0
    val batteryHealthy: Boolean get() = permissions.ignoringBatteryOptimizations && !backgroundRestricted

    val passedChecksCount: Int
        get() = listOf(
            permissions.notificationsGranted && notificationsEnabledInSystem,
            hardChannelUsable && normalChannelUsable,
            permissions.exactAlarmGranted,
            permissions.fullScreenIntentGranted,
            batteryHealthy,
            !isAlarmVolumeZero,
            !dndActive || hardChannelBypassDnd,
            !powerSaveModeActive || permissions.ignoringBatteryOptimizations
        ).count { it }

    val totalChecksCount: Int get() = 8

    val allCriticalReady: Boolean
        get() = permissions.notificationsGranted &&
            notificationsEnabledInSystem &&
            hardChannelUsable &&
            permissions.exactAlarmGranted &&
            permissions.fullScreenIntentGranted &&
            !isAlarmVolumeZero
}

class NativeAlarmScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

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

    fun getAlarmHealthReport(): AlarmHealthReport {
        AlarmChannelManager.ensureChannels(appContext)
        val snap = getPermissionSnapshot()
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val am = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        val actMgr = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

        val systemNotifEnabled = NotificationManagerCompat.from(appContext).areNotificationsEnabled()
        val hardChannelOk = AlarmChannelManager.isChannelUsable(appContext, AlarmChannelManager.CHANNEL_HARD_ALARMS)
        val normalChannelOk = AlarmChannelManager.isChannelUsable(appContext, AlarmChannelManager.CHANNEL_NORMAL_REMINDERS)
        val bypassDnd = AlarmChannelManager.canChannelBypassDnd(appContext, AlarmChannelManager.CHANNEL_HARD_ALARMS)
        val bgRestricted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            actMgr.isBackgroundRestricted
        } else false
        val dndActive = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL

        val alarmVol = am.getStreamVolume(AudioManager.STREAM_ALARM)
        val alarmMax = am.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
        val nextClock = alarmManager.nextAlarmClock

        return AlarmHealthReport(
            permissions = snap,
            notificationsEnabledInSystem = systemNotifEnabled,
            hardChannelUsable = hardChannelOk,
            normalChannelUsable = normalChannelOk,
            hardChannelBypassDnd = bypassDnd,
            backgroundRestricted = bgRestricted,
            powerSaveModeActive = pm.isPowerSaveMode,
            dndActive = dndActive,
            alarmVolumeLevel = alarmVol,
            alarmVolumeMax = alarmMax,
            scheduledCount = prefs.getStringSet(KEY_SCHEDULED_KEYS, emptySet())?.size ?: 0,
            nextAlarmAtMs = nextClock?.triggerTime,
            nextAlarmTitle = prefs.getString(KEY_NEXT_ALARM_TITLE, null),
            lastRescheduledAtMs = prefs.getLong(KEY_LAST_RESCHEDULED_AT, 0L),
            lastFiredAtMs = prefs.getLong(KEY_LAST_FIRED_AT, 0L),
            lastFiredTitle = prefs.getString(KEY_LAST_FIRED_TITLE, null),
            lastScheduleMode = prefs.getString(KEY_LAST_SCHEDULE_MODE, "pending") ?: "pending"
        )
    }

    fun recordAlarmFired(title: String, mode: String, firedAtMs: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putLong(KEY_LAST_FIRED_AT, firedAtMs)
            .putString(KEY_LAST_FIRED_TITLE, "$title ($mode)")
            .apply()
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

    fun buildChannelSettingsIntent(channelId: String = AlarmChannelManager.CHANNEL_HARD_ALARMS): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName)
                putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            buildNotificationSettingsIntent()
        }
    }

    fun buildBatteryOptimizationSettingsIntent(): Intent {
        return Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildSoundSettingsIntent(): Intent {
        return Intent(Settings.ACTION_SOUND_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildPowerSaverSettingsIntent(): Intent {
        return Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildAppDetailsSettingsIntent(): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${appContext.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    suspend fun scheduleAllFromRoom(minLeadMs: Long = 0L): Int {
        AlarmChannelManager.ensureChannels(appContext)
        val repo = SanctuaryRepository(appContext)
        val state = repo.ensureInitialized()
        val settings = repo.settingsStore.getSnapshot()
        val adaptive = state.adaptiveReminderSettings ?: AdaptiveReminderEngine.DEFAULT_SETTINGS
        val nowMs = System.currentTimeMillis()
        val allowHard = adaptive.allowHardAlarms ?: true

        val basePlan = AlarmNextTriggerCalculator.buildReschedulePlan(
            multiDayAlarms = state.multiDayAlarms.orEmpty(),
            alerts = state.rm,
            timeBlocks = state.timeBlocks.orEmpty(),
            horizonPlans = state.futureHorizonPlans.orEmpty(),
            defaultDeliveryMode = adaptive.defaultDeliveryMode ?: settings.defaultDeliveryMode,
            nowEpochMs = nowMs,
            minLeadMs = minLeadMs,
            allowHardAlarms = allowHard
        )

        val activeSnoozes = getPendingSnoozes(nowMs)
        savePendingSnoozes(activeSnoozes)
        val snoozeInstances = activeSnoozes.map {
            AlarmNextTriggerCalculator.toScheduledInstance(it, allowHardAlarms = allowHard)
        }
        val plan = (basePlan + snoozeInstances).sortedBy { it.triggerAtEpochMs }

        // Cancel stale/removed alarms that are no longer in the active reschedule plan
        val newKeys = plan.map { it.uniqueKey }.toSet()
        val prevKeys = prefs.getStringSet(KEY_SCHEDULED_KEYS, emptySet()).orEmpty()
        (prevKeys - newKeys).forEach { staleKey ->
            cancelAlarm(staleKey)
        }

        var scheduledCount = 0
        plan.forEach { instance ->
            if (scheduleInstance(instance)) {
                scheduledCount++
            }
        }

        val earliest = plan.minByOrNull { it.triggerAtEpochMs }
        prefs.edit()
            .putStringSet(KEY_SCHEDULED_KEYS, newKeys)
            .putLong(KEY_LAST_RESCHEDULED_AT, System.currentTimeMillis())
            .putString(KEY_NEXT_ALARM_TITLE, earliest?.title)
            .apply()

        return scheduledCount
    }

    fun scheduleInstance(instance: ScheduledAlarmInstance): Boolean {
        AlarmChannelManager.ensureChannels(appContext)
        val triggerIntent = Intent(appContext, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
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
            val modeLabel: String
            if (isHard && canExact) {
                val showIntent = PendingIntent.getActivity(
                    appContext,
                    instance.requestCode + 10_000,
                    Intent(appContext, MainActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                        )
                        putExtra(MainActivity.EXTRA_OPEN_ROUTE, "reminders")
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val info = AlarmManager.AlarmClockInfo(instance.triggerAtEpochMs, showIntent)
                alarmManager.setAlarmClock(info, pendingIntent)
                modeLabel = "setAlarmClock"
            } else if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    instance.triggerAtEpochMs,
                    pendingIntent
                )
                modeLabel = "setExactAndAllowWhileIdle"
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    instance.triggerAtEpochMs,
                    pendingIntent
                )
                modeLabel = "inexactFallback"
            }
            prefs.edit().putString(KEY_LAST_SCHEDULE_MODE, modeLabel).apply()
            true
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                instance.triggerAtEpochMs,
                pendingIntent
            )
            prefs.edit().putString(KEY_LAST_SCHEDULE_MODE, "inexactFallback").apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun scheduleQuickTestAlarm(delaySeconds: Int = 10, hardMode: Boolean): ScheduledAlarmInstance {
        val now = System.currentTimeMillis()
        val safeDelay = delaySeconds.coerceIn(3, 120)
        val triggerMs = now + safeDelay * 1000L
        val mode = if (hardMode) "hard" else "normal"
        val key = "test:${mode}:$now"
        val instance = ScheduledAlarmInstance(
            uniqueKey = key,
            sourceId = if (hardMode) "test_hard_alarm" else "test_normal_reminder",
            sourceType = "test",
            requestCode = AlarmNextTriggerCalculator.stableRequestCode(key),
            title = if (hardMode) "10s Hard Alarm Health Test" else "10s Normal Reminder Test",
            message = if (hardMode) {
                "Foreground Service + Lockscreen wake verified. Complete or log friction to silence."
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
        snoozeMinutes: Int,
        soundPreset: String = "chime",
        customAudioUrl: String? = null,
        vibrationPattern: String? = null
    ): ScheduledAlarmInstance {
        val now = System.currentTimeMillis()
        val clampedMins = snoozeMinutes.coerceAtLeast(1)
        val triggerMs = AlarmNextTriggerCalculator.computeSnoozeTriggerMs(now, clampedMins)
        val key = "snooze:$sourceId"
        val cleanTitle = title.replace(Regex(" \\(Snoozed \\d+m\\)$"), "")
        val resolvedVib = vibrationPattern
            ?: if (deliveryMode == "hard" || deliveryMode == "intrusive") "continuous" else "pulse"

        val record = PendingSnoozeRecord(
            uniqueKey = key,
            sourceId = sourceId,
            sourceType = sourceType,
            title = "$cleanTitle (Snoozed ${clampedMins}m)",
            message = message,
            triggerAtEpochMs = triggerMs,
            deliveryMode = deliveryMode,
            snoozeDurationMinutes = clampedMins,
            soundPreset = soundPreset,
            customAudioUrl = customAudioUrl,
            vibrationPattern = resolvedVib
        )
        val updatedList = AlarmNextTriggerCalculator.pruneActiveSnoozes(
            getPendingSnoozes(now).filterNot { it.sourceId == sourceId } + record,
            nowEpochMs = now
        )
        savePendingSnoozes(updatedList)

        val currentKeys = prefs.getStringSet(KEY_SCHEDULED_KEYS, emptySet()).orEmpty() + key
        prefs.edit().putStringSet(KEY_SCHEDULED_KEYS, currentKeys).apply()

        val instance = AlarmNextTriggerCalculator.toScheduledInstance(record)
        scheduleInstance(instance)
        return instance
    }

    fun getPendingSnoozes(nowEpochMs: Long = System.currentTimeMillis()): List<PendingSnoozeRecord> {
        val raw = prefs.getString(KEY_PENDING_SNOOZES, null) ?: return emptyList()
        val decoded = runCatching {
            SanctuaryJson.decodeFromString(ListSerializer(PendingSnoozeRecord.serializer()), raw)
        }.getOrDefault(emptyList())
        return AlarmNextTriggerCalculator.pruneActiveSnoozes(decoded, nowEpochMs)
    }

    private fun savePendingSnoozes(records: List<PendingSnoozeRecord>) {
        if (records.isEmpty()) {
            prefs.edit().remove(KEY_PENDING_SNOOZES).apply()
        } else {
            val encoded = runCatching { SanctuaryJson.encodeToString(records) }.getOrNull()
            if (encoded != null) {
                prefs.edit().putString(KEY_PENDING_SNOOZES, encoded).apply()
            }
        }
    }

    fun clearPendingSnooze(sourceId: String) {
        if (sourceId.isBlank()) return
        val key = "snooze:$sourceId"
        cancelAlarm(key)
        val remaining = getPendingSnoozes().filterNot { it.sourceId == sourceId || it.uniqueKey == key }
        savePendingSnoozes(remaining)
        val currentKeys = prefs.getStringSet(KEY_SCHEDULED_KEYS, emptySet()).orEmpty() - key
        prefs.edit().putStringSet(KEY_SCHEDULED_KEYS, currentKeys).apply()
    }

    fun clearAllPendingSnoozes() {
        val current = getPendingSnoozes()
        current.forEach { cancelAlarm(it.uniqueKey) }
        val snoozeKeys = current.map { it.uniqueKey }.toSet()
        savePendingSnoozes(emptyList())
        val currentKeys = prefs.getStringSet(KEY_SCHEDULED_KEYS, emptySet()).orEmpty() - snoozeKeys
        prefs.edit().putStringSet(KEY_SCHEDULED_KEYS, currentKeys).apply()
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

    companion object {
        private const val PREFS_NAME = "selfcare_alarm_reliability_prefs"
        private const val KEY_SCHEDULED_KEYS = "scheduled_keys"
        private const val KEY_LAST_RESCHEDULED_AT = "last_rescheduled_at"
        private const val KEY_LAST_FIRED_AT = "last_fired_at"
        private const val KEY_LAST_FIRED_TITLE = "last_fired_title"
        private const val KEY_LAST_SCHEDULE_MODE = "last_schedule_mode"
        private const val KEY_NEXT_ALARM_TITLE = "next_alarm_title"
        private const val KEY_PENDING_SNOOZES = "pending_snoozes_json"
    }
}
