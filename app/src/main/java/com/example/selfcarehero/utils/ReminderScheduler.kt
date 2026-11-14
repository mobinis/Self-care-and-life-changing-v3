package com.example.selfcarehero.utils

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.selfcarehero.MainActivity
import com.example.selfcarehero.model.AlertItem
import com.example.selfcarehero.ui.HardAlarmActivity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object ReminderScheduler {
    const val CHANNEL_HABITS = "channel_habits"
    const val CHANNEL_MEDS = "channel_meds"
    const val CHANNEL_PRAYER = "channel_prayer"
    const val CHANNEL_HARD_ALARM = "channel_hard_alarm"

    const val ACTION_TRIGGER_ALERT = "com.example.selfcarehero.ACTION_TRIGGER_ALERT"
    const val ACTION_MARK_DONE = "com.example.selfcarehero.ACTION_MARK_DONE"
    const val ACTION_SNOOZE = "com.example.selfcarehero.ACTION_SNOOZE"

    const val EXTRA_ALERT_ID = "extra_alert_id"
    const val EXTRA_ALERT_NAME = "extra_alert_name"
    const val EXTRA_ALERT_TYPE = "extra_alert_type"
    const val EXTRA_PILLS_COUNT = "extra_pills_count"
    const val EXTRA_PILLS_LOW_THRESHOLD = "extra_pills_low_threshold"
    const val EXTRA_LINKED_SKILL_ID = "extra_linked_skill_id"
    const val EXTRA_LINKED_SKILL_NAME = "extra_linked_skill_name"
    const val EXTRA_TIME_SLOT = "extra_time_slot"
    const val EXTRA_DELIVERY_MODE = "extra_delivery_mode"
    const val EXTRA_CUSTOM_SOUND_URI = "extra_custom_sound_uri"

    private const val PREFS_REMINDERS = "bloomquest_native_reminders"
    private const val KEY_WEB_REMINDERS = "web_reminders_json"
    private const val PREFS_PENDING_ACTIONS = "bloomquest_pending_actions"
    private const val KEY_PENDING_ACTIONS = "actions_json"

    fun setupNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val habitsChannel = NotificationChannel(
                CHANNEL_HABITS,
                "Habit & Routine Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily notifications for self-care, focus routines, and habit check-ins"
                enableVibration(true)
            }

            val medsChannel = NotificationChannel(
                CHANNEL_MEDS,
                "Medication & Health Critical Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Timely medication reminders and low pill supply notifications"
                enableVibration(true)
            }

            val prayerChannel = NotificationChannel(
                CHANNEL_PRAYER,
                "Prayer & Reflection Times",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Timely alerts for spiritual pauses and reflections"
            }

            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val hardAlarmChannel = NotificationChannel(
                CHANNEL_HARD_ALARM,
                "High-Priority Hard Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Full-screen lockscreen takeover alarms requiring explicit completion or friction-logged snooze"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 800)
                setSound(
                    alarmUri,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setBypassDnd(true)
            }

            notificationManager.createNotificationChannels(
                listOf(habitsChannel, medsChannel, prayerChannel, hardAlarmChannel)
            )
        }
    }

    fun scheduleAllReminders(context: Context, alerts: List<AlertItem>) {
        setupNotificationChannels(context)
        alerts.forEach { alert ->
            if (alert.active) {
                scheduleAlert(context, alert)
            } else {
                cancelAlert(context, alert.id)
            }
        }
    }

    /**
     * Schedules Room AlertItem alarms for all effective times and configured repeating days.
     */
    fun scheduleAlert(context: Context, alert: AlertItem) {
        val effectiveTimes = alert.allEffectiveTimes()
        if (effectiveTimes.isEmpty()) return

        effectiveTimes.forEachIndexed { index, timeStr ->
            val parts = timeStr.split(":")
            if (parts.size != 2) return@forEachIndexed
            val hour = parts[0].toIntOrNull() ?: return@forEachIndexed
            val minute = parts[1].toIntOrNull() ?: return@forEachIndexed

            val nextTriggerTime = computeNextTriggerTime(hour, minute, alert.days)
                ?: return@forEachIndexed

            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_TRIGGER_ALERT
                putExtra(EXTRA_ALERT_ID, alert.id)
                putExtra(EXTRA_ALERT_NAME, alert.n)
                putExtra(EXTRA_ALERT_TYPE, alert.type)
                putExtra(EXTRA_PILLS_COUNT, alert.pillsCount ?: -1)
                putExtra(EXTRA_PILLS_LOW_THRESHOLD, alert.pillsLowThreshold ?: -1)
                putExtra(EXTRA_LINKED_SKILL_ID, alert.skillId)
                putExtra(EXTRA_LINKED_SKILL_NAME, alert.skillName)
                putExtra(EXTRA_TIME_SLOT, timeStr)
                putExtra(EXTRA_DELIVERY_MODE, "normal")
            }

            schedulePendingBroadcast(
                context = context,
                requestCode = getRequestCode(alert.id, index),
                triggerAtMillis = nextTriggerTime,
                intent = intent
            )
        }
    }

    /**
     * Schedules a WebView reminder JSON object and persists it for boot resilience.
     */
    fun scheduleWebReminder(context: Context, rem: JSONObject): Boolean {
        setupNotificationChannels(context)
        val id = rem.optString("id", "").trim()
        if (id.isBlank()) return false

        val normalizedRem = normalizeCustomSoundInReminder(context, rem)
        saveWebReminderRecord(context, normalizedRem)

        if (!normalizedRem.optBoolean("enabled", true)) {
            cancelAlert(context, id)
            return true
        }

        return scheduleWebReminderInternal(context, normalizedRem)
    }

    private fun scheduleWebReminderInternal(context: Context, rem: JSONObject): Boolean {
        val id = rem.optString("id", "").trim()
        val title = rem.optString("title", rem.optString("name", "BloomQuest Reminder")).ifBlank { "BloomQuest Reminder" }
        val deliveryMode = if (rem.optString("deliveryMode", "normal") in listOf("hard", "intrusive")) "hard" else "normal"
        val customSoundUri = cacheCustomAudioUri(context, rem.optString("customSoundUri", "").ifBlank { null })
        val reminderType = rem.optString("type", "custom")

        // 1. Check explicit one-shot epoch ms first (Horizon advance alerts, TimeBlocks, one-shot AdvancedReminders)
        val explicitEpoch = rem.optLong("triggerAtEpochMs", 0L)
        if (explicitEpoch > System.currentTimeMillis() - 2_000L) {
            val safeTrigger = maxOf(explicitEpoch, System.currentTimeMillis() + 500L)
            val timeSlot = rem.optString("time", "")
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_TRIGGER_ALERT
                putExtra(EXTRA_ALERT_ID, id)
                putExtra(EXTRA_ALERT_NAME, title)
                putExtra(EXTRA_ALERT_TYPE, reminderType)
                putExtra(EXTRA_DELIVERY_MODE, deliveryMode)
                putExtra(EXTRA_TIME_SLOT, timeSlot)
                if (customSoundUri != null) {
                    putExtra(EXTRA_CUSTOM_SOUND_URI, customSoundUri)
                }
            }
            schedulePendingBroadcast(
                context = context,
                requestCode = getRequestCode(id, 0),
                triggerAtMillis = safeTrigger,
                intent = intent
            )
            return true
        }

        // 2. Recurring / dated timeSlots (MultiDayAlarms, target date & intervalDays aware)
        val daysArr = rem.optJSONArray("days")
        val allowedDays = mutableListOf<Int>()
        if (daysArr != null) {
            for (i in 0 until daysArr.length()) {
                val d = daysArr.optInt(i, -1)
                if (d in 0..6) allowedDays.add(d)
            }
        }
        val targetDateStr = rem.optString("date", "").ifBlank { null }
        val startDateStr = rem.optString("startDate", "").ifBlank { null }
        val intervalDays = rem.optInt("intervalDays", 1).coerceIn(1, 365)

        val timeSlots = mutableListOf<String>()
        val slotsArr = rem.optJSONArray("timeSlots")
        if (slotsArr != null) {
            for (i in 0 until slotsArr.length()) {
                val s = slotsArr.optString(i, "")
                if (s.contains(":")) timeSlots.add(s)
            }
        }
        val singleTime = rem.optString("time", "")
        if (timeSlots.isEmpty() && singleTime.contains(":")) {
            timeSlots.add(singleTime)
        }
        if (timeSlots.isEmpty()) return false

        var scheduledAny = false
        timeSlots.take(10).forEachIndexed { index, timeStr ->
            val parts = timeStr.split(":")
            if (parts.size != 2) return@forEachIndexed
            val hour = parts[0].toIntOrNull() ?: return@forEachIndexed
            val minute = parts[1].toIntOrNull() ?: return@forEachIndexed
            val nextTriggerTime = computeNextTriggerTime(
                hour = hour,
                minute = minute,
                allowedDays = allowedDays,
                targetDateStr = targetDateStr,
                startDateStr = startDateStr,
                intervalDays = intervalDays
            ) ?: return@forEachIndexed

            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_TRIGGER_ALERT
                putExtra(EXTRA_ALERT_ID, id)
                putExtra(EXTRA_ALERT_NAME, title)
                putExtra(EXTRA_ALERT_TYPE, reminderType)
                putExtra(EXTRA_DELIVERY_MODE, deliveryMode)
                putExtra(EXTRA_TIME_SLOT, timeStr)
                if (customSoundUri != null) {
                    putExtra(EXTRA_CUSTOM_SOUND_URI, customSoundUri)
                }
            }

            schedulePendingBroadcast(
                context = context,
                requestCode = getRequestCode(id, index),
                triggerAtMillis = nextTriggerTime,
                intent = intent
            )
            scheduledAny = true
        }
        return scheduledAny
    }

    fun syncWebReminders(context: Context, reminders: JSONArray?) {
        setupNotificationChannels(context)
        val prevList = loadWebReminderList(context)
        val newIds = hashSetOf<String>()

        if (reminders != null) {
            for (i in 0 until reminders.length()) {
                val item = reminders.optJSONObject(i) ?: continue
                val id = item.optString("id", "").trim()
                if (id.isNotBlank()) newIds.add(id)
            }
        }

        // Cancel alarms for any previously web-scheduled reminders that were deleted
        for (i in 0 until prevList.length()) {
            val prev = prevList.optJSONObject(i) ?: continue
            val prevId = prev.optString("id", "")
            if (prevId.isNotBlank() && !newIds.contains(prevId)) {
                cancelAlert(context, prevId)
            }
        }

        val cleanArray = JSONArray()
        if (reminders != null) {
            for (i in 0 until reminders.length()) {
                val item = reminders.optJSONObject(i) ?: continue
                val id = item.optString("id", "").trim()
                if (id.isBlank()) continue
                val normalized = normalizeCustomSoundInReminder(context, item)
                cleanArray.put(normalized)
                if (normalized.optBoolean("enabled", true)) {
                    scheduleWebReminderInternal(context, normalized)
                } else {
                    cancelAlert(context, id)
                }
            }
        }

        context.getSharedPreferences(PREFS_REMINDERS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_WEB_REMINDERS, cleanArray.toString())
            .apply()
    }

    fun removeWebReminder(context: Context, id: String) {
        val current = loadWebReminderList(context)
        val next = JSONArray()
        for (i in 0 until current.length()) {
            val item = current.optJSONObject(i) ?: continue
            if (item.optString("id", "") != id) {
                next.put(item)
            }
        }
        context.getSharedPreferences(PREFS_REMINDERS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_WEB_REMINDERS, next.toString())
            .apply()
    }

    fun rescheduleAllWebReminders(context: Context) {
        setupNotificationChannels(context)
        val list = loadWebReminderList(context)
        for (i in 0 until list.length()) {
            val item = list.optJSONObject(i) ?: continue
            if (item.optBoolean("enabled", true)) {
                scheduleWebReminderInternal(context, item)
            }
        }
    }

    fun rescheduleRecurringWebReminderIfActive(context: Context, id: String) {
        val list = loadWebReminderList(context)
        for (i in 0 until list.length()) {
            val item = list.optJSONObject(i) ?: continue
            if (item.optString("id", "") == id && item.optBoolean("enabled", true)) {
                val explicitEpoch = item.optLong("triggerAtEpochMs", 0L)
                val targetDate = item.optString("date", "").trim()
                if (explicitEpoch <= 0L && targetDate.isEmpty()) {
                    scheduleWebReminderInternal(context, item)
                }
                break
            }
        }
    }

    private fun saveWebReminderRecord(context: Context, rem: JSONObject) {
        val id = rem.optString("id", "")
        val current = loadWebReminderList(context)
        val next = JSONArray()
        var replaced = false
        for (i in 0 until current.length()) {
            val item = current.optJSONObject(i) ?: continue
            if (item.optString("id", "") == id) {
                next.put(rem)
                replaced = true
            } else {
                next.put(item)
            }
        }
        if (!replaced) {
            next.put(rem)
        }
        context.getSharedPreferences(PREFS_REMINDERS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_WEB_REMINDERS, next.toString())
            .apply()
    }

    private fun loadWebReminderList(context: Context): JSONArray {
        val raw = context.getSharedPreferences(PREFS_REMINDERS, Context.MODE_PRIVATE)
            .getString(KEY_WEB_REMINDERS, "[]") ?: "[]"
        return try {
            JSONArray(raw)
        } catch (_: Exception) {
            JSONArray()
        }
    }

    fun testReminder(context: Context, deliveryMode: String, title: String) {
        setupNotificationChannels(context)
        val triggerTime = System.currentTimeMillis() + 2000L
        val testId = "test_alarm_${System.currentTimeMillis()}"
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALERT
            putExtra(EXTRA_ALERT_ID, testId)
            putExtra(EXTRA_ALERT_NAME, title)
            putExtra(EXTRA_ALERT_TYPE, "test")
            putExtra(EXTRA_DELIVERY_MODE, deliveryMode)
        }
        schedulePendingBroadcast(
            context = context,
            requestCode = getRequestCode(testId, 0),
            triggerAtMillis = triggerTime,
            intent = intent
        )
    }

    private fun schedulePendingBroadcast(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        intent: Intent
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        try {
            if (canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else if (canExact) {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    /**
     * Computes the next epoch millisecond honoring optional exact targetDate, startDate + intervalDays, and allowedDays.
     * Days in `allowedDays` are 0=Sunday, 1=Monday, ..., 6=Saturday.
     */
    fun computeNextTriggerTime(
        hour: Int,
        minute: Int,
        allowedDays: List<Int>,
        targetDateStr: String? = null,
        startDateStr: String? = null,
        intervalDays: Int = 1
    ): Long? {
        val now = System.currentTimeMillis()
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

        // Exact one-shot target date override if supplied without interval recurrence
        if (!targetDateStr.isNullOrBlank()) {
            try {
                val parsed = df.parse(targetDateStr)
                if (parsed != null) {
                    val cal = Calendar.getInstance().apply {
                        time = parsed
                        set(Calendar.HOUR_OF_DAY, hour)
                        set(Calendar.MINUTE, minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    return if (cal.timeInMillis > now) cal.timeInMillis else null
                }
            } catch (_: Exception) {}
        }

        // Interval-day recurrence (every N days anchored to startDate)
        if (intervalDays > 1) {
            val anchorCal = Calendar.getInstance().apply {
                if (!startDateStr.isNullOrBlank()) {
                    try {
                        df.parse(startDateStr)?.let { time = it }
                    } catch (_: Exception) {}
                }
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val candidate = anchorCal.clone() as Calendar
            candidate.set(Calendar.HOUR_OF_DAY, hour)
            candidate.set(Calendar.MINUTE, minute)
            while (candidate.timeInMillis <= now) {
                candidate.add(Calendar.DAY_OF_YEAR, intervalDays)
            }
            return candidate.timeInMillis
        }

        val daysSet = if (allowedDays.isEmpty()) (0..6).toSet() else allowedDays.toSet()
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (calendar.timeInMillis <= now) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        for (i in 0 until 7) {
            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1
            if (daysSet.contains(dayOfWeek)) {
                return calendar.timeInMillis
            }
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        return calendar.timeInMillis
    }

    /**
     * Decodes Base64 data:audio URIs ONCE to internal app filesDir so PendingIntent extras stay <1KB (avoids TransactionTooLargeException).
     */
    fun cacheCustomAudioUri(context: Context, customSoundUri: String?): String? {
        if (customSoundUri.isNullOrBlank()) return null
        if (!customSoundUri.startsWith("data:audio")) return customSoundUri

        val commaIdx = customSoundUri.indexOf(',')
        if (commaIdx <= 0) return null
        return try {
            val header = customSoundUri.substring(0, commaIdx)
            val base64Data = customSoundUri.substring(commaIdx + 1)
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(customSoundUri.toByteArray(Charsets.UTF_8))
                .take(12)
                .joinToString("") { "%02x".format(it) }
            val ext = when {
                header.contains("wav") -> "wav"
                header.contains("ogg") -> "ogg"
                header.contains("m4a") || header.contains("mp4") -> "m4a"
                else -> "mp3"
            }
            val dir = File(context.filesDir, "custom_sounds").apply { mkdirs() }
            val outFile = File(dir, "tone_$digest.$ext")
            if (!outFile.exists() || outFile.length() == 0L) {
                val bytes = android.util.Base64.decode(base64Data, android.util.Base64.DEFAULT)
                outFile.writeBytes(bytes)
            }
            "file://${outFile.absolutePath}"
        } catch (_: Exception) {
            null
        }
    }

    private fun normalizeCustomSoundInReminder(context: Context, rem: JSONObject): JSONObject {
        val copy = JSONObject(rem.toString())
        val rawSound = copy.optString("customSoundUri", "").ifBlank { null }
        if (rawSound != null && rawSound.startsWith("data:audio")) {
            val cachedFileUri = cacheCustomAudioUri(context, rawSound)
            if (cachedFileUri != null) {
                copy.put("customSoundUri", cachedFileUri)
            } else {
                copy.remove("customSoundUri")
            }
        }
        return copy
    }

    fun snoozeAlert(
        context: Context,
        alertId: String,
        alertName: String,
        alertType: String,
        pillsCount: Int = -1,
        pillsLowThreshold: Int = -1,
        linkedSkillId: String? = null,
        linkedSkillName: String? = null,
        snoozeMinutes: Int = 10,
        deliveryMode: String = "normal",
        customSoundUri: String? = null
    ) {
        val safeSoundUri = cacheCustomAudioUri(context, customSoundUri)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALERT
            putExtra(EXTRA_ALERT_ID, alertId)
            putExtra(EXTRA_ALERT_NAME, alertName)
            putExtra(EXTRA_ALERT_TYPE, alertType)
            putExtra(EXTRA_PILLS_COUNT, pillsCount)
            putExtra(EXTRA_PILLS_LOW_THRESHOLD, pillsLowThreshold)
            putExtra(EXTRA_LINKED_SKILL_ID, linkedSkillId)
            putExtra(EXTRA_LINKED_SKILL_NAME, linkedSkillName)
            putExtra(EXTRA_DELIVERY_MODE, deliveryMode)
            if (!safeSoundUri.isNullOrBlank()) {
                putExtra(EXTRA_CUSTOM_SOUND_URI, safeSoundUri)
            }
        }

        val triggerTime = System.currentTimeMillis() + (snoozeMinutes * 60 * 1000L)
        schedulePendingBroadcast(
            context = context,
            requestCode = (alertId + "_snooze").hashCode(),
            triggerAtMillis = triggerTime,
            intent = intent
        )
    }

    fun cancelAlert(context: Context, alertId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Cancel multi-time slots (0..9)
        for (i in 0..9) {
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_TRIGGER_ALERT
            }
            val requestCode = getRequestCode(alertId, i)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }

        // Cancel pending snooze slot
        val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALERT
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            (alertId + "_snooze").hashCode(),
            snoozeIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (snoozePendingIntent != null) {
            alarmManager.cancel(snoozePendingIntent)
            snoozePendingIntent.cancel()
        }

        // Dismiss any active notification for this alert
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(alertId.hashCode())
    }

    fun showHardAlarmNotification(
        context: Context,
        alertId: String,
        alertName: String,
        alertType: String,
        timeSlot: String = "",
        customSoundUri: String? = null
    ) {
        setupNotificationChannels(context)

        val fullScreenIntent = Intent(context, HardAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ALERT_ID, alertId)
            putExtra(EXTRA_ALERT_NAME, alertName)
            putExtra(EXTRA_ALERT_TYPE, alertType)
            putExtra(EXTRA_TIME_SLOT, timeSlot)
            if (!customSoundUri.isNullOrBlank()) {
                putExtra(EXTRA_CUSTOM_SOUND_URI, customSoundUri)
            }
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            (alertId + "_hard").hashCode(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_HARD_ALARM)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("🚨 Hard Alarm: $alertName")
            .setContentText("High-priority sanctuary commitment requires active response.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(alertId.hashCode(), builder.build())
    }

    fun showNotification(
        context: Context,
        alertId: String,
        alertName: String,
        alertType: String,
        pillsCount: Int,
        pillsLowThreshold: Int,
        linkedSkillId: String? = null,
        linkedSkillName: String? = null
    ) {
        setupNotificationChannels(context)

        val channelId = when (alertType) {
            "medicine" -> CHANNEL_MEDS
            "prayer" -> CHANNEL_PRAYER
            else -> CHANNEL_HABITS
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_alert_id", alertId)
            putExtra("open_alert_action", "open")
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context,
            alertId.hashCode(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_MARK_DONE
            putExtra(EXTRA_ALERT_ID, alertId)
            putExtra(EXTRA_ALERT_NAME, alertName)
            putExtra(EXTRA_ALERT_TYPE, alertType)
            putExtra(EXTRA_PILLS_COUNT, pillsCount)
            putExtra(EXTRA_LINKED_SKILL_ID, linkedSkillId)
            putExtra(EXTRA_LINKED_SKILL_NAME, linkedSkillName)
        }
        val donePendingIntent = PendingIntent.getBroadcast(
            context,
            (alertId + "_done").hashCode(),
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_ALERT_ID, alertId)
            putExtra(EXTRA_ALERT_NAME, alertName)
            putExtra(EXTRA_ALERT_TYPE, alertType)
            putExtra(EXTRA_PILLS_COUNT, pillsCount)
            putExtra(EXTRA_PILLS_LOW_THRESHOLD, pillsLowThreshold)
            putExtra(EXTRA_LINKED_SKILL_ID, linkedSkillId)
            putExtra(EXTRA_LINKED_SKILL_NAME, linkedSkillName)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            (alertId + "_snooze").hashCode(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isLowPill = alertType == "medicine" && pillsCount in 0..pillsLowThreshold
        val skillSuffix = if (!linkedSkillName.isNullOrBlank()) " • 🔗 Linked: $linkedSkillName (+XP)" else ""
        val contentBody = when {
            isLowPill -> "⚠️ Low supply: Only $pillsCount pills remaining! Time for $alertName."
            alertType == "medicine" && pillsCount > 0 -> "Time to take $alertName ($pillsCount pills remaining)."
            alertType == "prayer" -> "Time for reflection and spiritual pause ($alertName)."
            else -> "Hero reminder: Time for $alertName!$skillSuffix"
        }

        val actionTitle = if (!linkedSkillName.isNullOrBlank()) "✓ Complete & Log" else "✓ Mark Done"

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(if (isLowPill) "⚠️ Refill Alert: $alertName" else alertName)
            .setContentText(contentBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(tapPendingIntent)
            .setAutoCancel(true)
            .addAction(android.R.drawable.checkbox_on_background, actionTitle, donePendingIntent)
            .addAction(android.R.drawable.ic_popup_sync, "⏰ Snooze 10m", snoozePendingIntent)

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(alertId.hashCode(), builder.build())
    }

    fun recordPendingAction(
        context: Context,
        action: String,
        alertId: String,
        snoozeMinutes: Int? = null,
        frictionReason: String? = null
    ) {
        val prefs = context.getSharedPreferences(PREFS_PENDING_ACTIONS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PENDING_ACTIONS, "[]") ?: "[]"
        val arr = try {
            JSONArray(raw)
        } catch (_: Exception) {
            JSONArray()
        }
        val obj = JSONObject().apply {
            put("action", action)
            put("alertId", alertId)
            put("timestamp", System.currentTimeMillis())
            if (snoozeMinutes != null) put("snoozeMinutes", snoozeMinutes)
            if (!frictionReason.isNullOrBlank()) put("frictionReason", frictionReason)
        }
        arr.put(obj)
        prefs.edit().putString(KEY_PENDING_ACTIONS, arr.toString()).apply()
    }

    fun consumePendingActionsJson(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_PENDING_ACTIONS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PENDING_ACTIONS, "[]") ?: "[]"
        prefs.edit().remove(KEY_PENDING_ACTIONS).apply()
        val actionsArr = try {
            JSONArray(raw)
        } catch (_: Exception) {
            JSONArray()
        }
        return JSONObject().put("actions", actionsArr).toString()
    }

    private fun getRequestCode(alertId: String, slotIndex: Int): Int {
        return (alertId.hashCode() * 31 + slotIndex) and 0x7FFFFFFF
    }
}
