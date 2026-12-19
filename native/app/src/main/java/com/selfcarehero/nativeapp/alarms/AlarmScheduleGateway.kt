package com.selfcarehero.nativeapp.alarms

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.selfcarehero.nativeapp.MainActivity
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class ScheduleDispatchMethod(val modeLabel: String) {
    ALARM_CLOCK("setAlarmClock"),
    EXACT_ALLOW_WHILE_IDLE("setExactAndAllowWhileIdle"),
    NUDGE_WORK("workManagerNudge"),
    INEXACT_FALLBACK("inexactFallback")
}

interface AlarmScheduleGateway {
    fun scheduleAlarmClock(instance: ScheduledAlarmInstance)
    fun scheduleExactAllowWhileIdle(instance: ScheduledAlarmInstance)
    fun scheduleNudge(instance: ScheduledAlarmInstance, delayMs: Long)
    fun scheduleInexactFallback(instance: ScheduledAlarmInstance)
    fun cancelScheduled(uniqueKey: String, requestCode: Int)
}

object AlarmRoutingPolicy {
    fun resolveMethod(
        deliveryMode: String,
        canScheduleExactAlarms: Boolean
    ): ScheduleDispatchMethod {
        val normalized = deliveryMode.trim().lowercase(Locale.ROOT)
        return when {
            normalized == "nudge" || normalized == "gentle" ->
                ScheduleDispatchMethod.NUDGE_WORK
            (normalized == "hard" || normalized == "intrusive") && canScheduleExactAlarms ->
                ScheduleDispatchMethod.ALARM_CLOCK
            canScheduleExactAlarms ->
                ScheduleDispatchMethod.EXACT_ALLOW_WHILE_IDLE
            else ->
                ScheduleDispatchMethod.INEXACT_FALLBACK
        }
    }
}

class AlarmInstanceRouter(
    private val gateway: AlarmScheduleGateway,
    private val nowProvider: () -> Long = System::currentTimeMillis
) {
    fun schedule(
        instance: ScheduledAlarmInstance,
        canScheduleExactAlarms: Boolean
    ): ScheduleDispatchMethod {
        val method = AlarmRoutingPolicy.resolveMethod(instance.deliveryMode, canScheduleExactAlarms)
        return when (method) {
            ScheduleDispatchMethod.ALARM_CLOCK -> {
                try {
                    gateway.scheduleAlarmClock(instance)
                    ScheduleDispatchMethod.ALARM_CLOCK
                } catch (_: SecurityException) {
                    gateway.scheduleInexactFallback(instance)
                    ScheduleDispatchMethod.INEXACT_FALLBACK
                }
            }
            ScheduleDispatchMethod.EXACT_ALLOW_WHILE_IDLE -> {
                try {
                    gateway.scheduleExactAllowWhileIdle(instance)
                    ScheduleDispatchMethod.EXACT_ALLOW_WHILE_IDLE
                } catch (_: SecurityException) {
                    gateway.scheduleInexactFallback(instance)
                    ScheduleDispatchMethod.INEXACT_FALLBACK
                }
            }
            ScheduleDispatchMethod.NUDGE_WORK -> {
                val delayMs = (instance.triggerAtEpochMs - nowProvider()).coerceAtLeast(0L)
                gateway.scheduleNudge(instance, delayMs)
                ScheduleDispatchMethod.NUDGE_WORK
            }
            ScheduleDispatchMethod.INEXACT_FALLBACK -> {
                gateway.scheduleInexactFallback(instance)
                ScheduleDispatchMethod.INEXACT_FALLBACK
            }
        }
    }

    fun cancel(uniqueKey: String) {
        gateway.cancelScheduled(
            uniqueKey = uniqueKey,
            requestCode = AlarmNextTriggerCalculator.stableRequestCode(uniqueKey)
        )
    }
}

class AndroidAlarmScheduleGateway(
    context: Context,
    private val alarmManager: AlarmManager =
        context.applicationContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
) : AlarmScheduleGateway {
    private val appContext = context.applicationContext

    override fun scheduleAlarmClock(instance: ScheduledAlarmInstance) {
        val showIntent = PendingIntent.getActivity(
            appContext,
            AlarmReceiver.offsetRequestCode(instance.requestCode, 10_000),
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
        alarmManager.setAlarmClock(info, buildTriggerPendingIntent(instance))
    }

    override fun scheduleExactAllowWhileIdle(instance: ScheduledAlarmInstance) {
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            instance.triggerAtEpochMs,
            buildTriggerPendingIntent(instance)
        )
    }

    override fun scheduleNudge(instance: ScheduledAlarmInstance, delayMs: Long) {
        // Cancel any lingering AlarmManager entry for this key if user switched mode -> nudge
        cancelAlarmManagerOnly(instance.requestCode)
        val input = Data.Builder()
            .putString(AlarmReceiver.EXTRA_UNIQUE_KEY, instance.uniqueKey)
            .putString(AlarmReceiver.EXTRA_SOURCE_ID, instance.sourceId)
            .putString(AlarmReceiver.EXTRA_SOURCE_TYPE, instance.sourceType)
            .putString(AlarmReceiver.EXTRA_TITLE, instance.title)
            .putString(AlarmReceiver.EXTRA_MESSAGE, instance.message)
            .putString(AlarmReceiver.EXTRA_DELIVERY_MODE, instance.deliveryMode)
            .putInt(AlarmReceiver.EXTRA_SNOOZE_MINUTES, instance.snoozeDurationMinutes)
            .putString(AlarmReceiver.EXTRA_CATEGORY, instance.category)
            .putString(AlarmReceiver.EXTRA_SOUND_PRESET, instance.soundPreset)
            .putString(AlarmReceiver.EXTRA_CUSTOM_AUDIO_URL, instance.customAudioUrl)
            .putString(AlarmReceiver.EXTRA_VIBRATION_PATTERN, instance.vibrationPattern)
            .putInt(AlarmReceiver.EXTRA_REQUEST_CODE, instance.requestCode)
            .putLong(AlarmReceiver.EXTRA_PLANNED_TRIGGER_MS, instance.triggerAtEpochMs)
            .build()

        val request = OneTimeWorkRequestBuilder<NudgeAlarmWorker>()
            .setInitialDelay(delayMs.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
            .setInputData(input)
            .build()

        WorkManager.getInstance(appContext).enqueueUniqueWork(
            nudgeWorkName(instance.uniqueKey),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override fun scheduleInexactFallback(instance: ScheduledAlarmInstance) {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            instance.triggerAtEpochMs,
            buildTriggerPendingIntent(instance)
        )
    }

    override fun cancelScheduled(uniqueKey: String, requestCode: Int) {
        cancelAlarmManagerOnly(requestCode)
        runCatching {
            WorkManager.getInstance(appContext).cancelUniqueWork(nudgeWorkName(uniqueKey))
        }
    }

    private fun cancelAlarmManagerOnly(requestCode: Int) {
        val intent = Intent(appContext, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun buildTriggerPendingIntent(instance: ScheduledAlarmInstance): PendingIntent {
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
            putExtra(AlarmReceiver.EXTRA_PLANNED_TRIGGER_MS, instance.triggerAtEpochMs)
            if (instance.ringTimeoutMs != null && instance.ringTimeoutMs > 0L) {
                putExtra(AlarmReceiver.EXTRA_RING_TIMEOUT_MS, instance.ringTimeoutMs)
            }
        }
        return PendingIntent.getBroadcast(
            appContext,
            instance.requestCode,
            triggerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        fun nudgeWorkName(uniqueKey: String): String = "nudge:$uniqueKey"
    }
}
