package com.selfcarehero.nativeapp.alarms

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build

object AlarmChannelManager {
    const val CHANNEL_NORMAL_REMINDERS = "selfcare_normal_reminders_v1"
    // Silent/vibration-light visual notification channel for Hard Alarms: AlarmRingingService plays
    // the custom/default USAGE_ALARM audio & looping vibration so Notification sound never clashes
    // or stops early if the user has channel sound quirks.
    const val CHANNEL_HARD_ALARMS = "selfcare_hard_alarms_v2"
    const val CHANNEL_MISSED_ALARMS = "selfcare_missed_alarms_v1"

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
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val hardChannel = NotificationChannel(
            CHANNEL_HARD_ALARMS,
            "Hard Lock-Screen Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen alarms managed by AlarmRingingService. Keep enabled at High importance."
            // AlarmRingingService owns looping USAGE_ALARM ringtone & vibration; channel sound is null
            // so the OS doesn't double-play a short ding alongside AlarmKlaxonPlayer.
            setSound(null, null)
            enableVibration(false)
            setBypassDnd(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val missedChannel = NotificationChannel(
            CHANNEL_MISSED_ALARMS,
            "Missed Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Shown when a hard alarm timed out after ringing unattended."
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            setSound(
                alarmUri,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannel(normalChannel)
        manager.createNotificationChannel(hardChannel)
        manager.createNotificationChannel(missedChannel)
    }

    fun isChannelUsable(context: Context, channelId: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ch = manager.getNotificationChannel(channelId) ?: return false
        return ch.importance >= NotificationManager.IMPORTANCE_HIGH
    }

    fun canChannelBypassDnd(context: Context, channelId: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ch = manager.getNotificationChannel(channelId) ?: return false
        return ch.canBypassDnd()
    }

    fun recreateDeletedChannelsIfNeeded(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val missing = listOf(
            CHANNEL_NORMAL_REMINDERS,
            CHANNEL_HARD_ALARMS,
            CHANNEL_MISSED_ALARMS
        ).any { manager.getNotificationChannel(it) == null }
        if (missing) {
            ensureChannels(context)
        }
        return missing
    }
}
