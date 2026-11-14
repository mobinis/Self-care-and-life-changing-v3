package com.selfcarehero.nativeapp.alarms

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build

object AlarmChannelManager {
    const val CHANNEL_NORMAL_REMINDERS = "selfcare_normal_reminders_v1"
    const val CHANNEL_HARD_ALARMS = "selfcare_hard_alarms_v1"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val normalChannel = NotificationChannel(
            CHANNEL_NORMAL_REMINDERS,
            "Daily Habit & Horizon Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Exact-time reminders for daily habits, hydration, meds, and upcoming plans."
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 250L, 150L, 250L)
        }

        val alarmSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val hardChannel = NotificationChannel(
            CHANNEL_HARD_ALARMS,
            "Hard Lock-Screen Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen wake-up & deep-work alarms that override lock screen and require friction acknowledgment."
            setSound(alarmSoundUri, alarmAttrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 600L, 300L, 600L, 300L, 600L)
            setBypassDnd(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannel(normalChannel)
        manager.createNotificationChannel(hardChannel)
    }
}
