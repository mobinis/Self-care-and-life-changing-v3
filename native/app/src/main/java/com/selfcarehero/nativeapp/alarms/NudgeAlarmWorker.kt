package com.selfcarehero.nativeapp.alarms

import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class NudgeAlarmWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val d = inputData
        val sourceId = d.getString(AlarmReceiver.EXTRA_SOURCE_ID) ?: return Result.success()
        val intent = Intent(applicationContext, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(AlarmReceiver.EXTRA_UNIQUE_KEY, d.getString(AlarmReceiver.EXTRA_UNIQUE_KEY) ?: "nudge:$sourceId")
            putExtra(AlarmReceiver.EXTRA_SOURCE_ID, sourceId)
            putExtra(AlarmReceiver.EXTRA_SOURCE_TYPE, d.getString(AlarmReceiver.EXTRA_SOURCE_TYPE) ?: "alert_item")
            putExtra(AlarmReceiver.EXTRA_TITLE, d.getString(AlarmReceiver.EXTRA_TITLE) ?: "Gentle Self-Care Nudge")
            putExtra(AlarmReceiver.EXTRA_MESSAGE, d.getString(AlarmReceiver.EXTRA_MESSAGE) ?: "Take a gentle check-in moment.")
            putExtra(AlarmReceiver.EXTRA_DELIVERY_MODE, d.getString(AlarmReceiver.EXTRA_DELIVERY_MODE) ?: "nudge")
            putExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, d.getInt(AlarmReceiver.EXTRA_SNOOZE_MINUTES, 10))
            putExtra(AlarmReceiver.EXTRA_CATEGORY, d.getString(AlarmReceiver.EXTRA_CATEGORY) ?: "routine")
            putExtra(AlarmReceiver.EXTRA_SOUND_PRESET, d.getString(AlarmReceiver.EXTRA_SOUND_PRESET) ?: "chime")
            putExtra(AlarmReceiver.EXTRA_CUSTOM_AUDIO_URL, d.getString(AlarmReceiver.EXTRA_CUSTOM_AUDIO_URL))
            putExtra(AlarmReceiver.EXTRA_VIBRATION_PATTERN, d.getString(AlarmReceiver.EXTRA_VIBRATION_PATTERN) ?: "subtle")
            putExtra(AlarmReceiver.EXTRA_REQUEST_CODE, d.getInt(AlarmReceiver.EXTRA_REQUEST_CODE, sourceId.hashCode() and 0x7FFFFFFF))
            val plannedMs = d.getLong(AlarmReceiver.EXTRA_PLANNED_TRIGGER_MS, 0L)
            if (plannedMs > 0L) {
                putExtra(AlarmReceiver.EXTRA_PLANNED_TRIGGER_MS, plannedMs)
            }
        }
        applicationContext.sendBroadcast(intent)
        return Result.success()
    }
}
