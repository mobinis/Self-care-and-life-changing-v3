package com.example.selfcarehero.utils

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.example.selfcarehero.data.SelfCareRepository
import com.example.selfcarehero.ui.HardAlarmActivity

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val appContext = context.applicationContext
        val repository = SelfCareRepository(appContext)

        when (action) {
            ReminderScheduler.ACTION_TRIGGER_ALERT -> {
                val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
                val wakeLock = powerManager?.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "BloomQuest:AlarmWakeLock"
                )
                try {
                    wakeLock?.acquire(10_000L)
                } catch (_: Exception) {}

                try {
                    val alertId = intent.getStringExtra(ReminderScheduler.EXTRA_ALERT_ID) ?: ""
                    val alertName = intent.getStringExtra(ReminderScheduler.EXTRA_ALERT_NAME) ?: "Reminder"
                    val alertType = intent.getStringExtra(ReminderScheduler.EXTRA_ALERT_TYPE) ?: "custom"
                    val deliveryMode = intent.getStringExtra(ReminderScheduler.EXTRA_DELIVERY_MODE) ?: "normal"
                    val customSoundUri = intent.getStringExtra(ReminderScheduler.EXTRA_CUSTOM_SOUND_URI)
                    val timeSlot = intent.getStringExtra(ReminderScheduler.EXTRA_TIME_SLOT) ?: ""
                    val pillsCount = intent.getIntExtra(ReminderScheduler.EXTRA_PILLS_COUNT, -1)
                    val pillsLowThreshold = intent.getIntExtra(ReminderScheduler.EXTRA_PILLS_LOW_THRESHOLD, -1)
                    val linkedSkillId = intent.getStringExtra(ReminderScheduler.EXTRA_LINKED_SKILL_ID)
                    val linkedSkillName = intent.getStringExtra(ReminderScheduler.EXTRA_LINKED_SKILL_NAME)

                    if (alertId.isNotBlank()) {
                        if (deliveryMode == "hard" || deliveryMode == "intrusive") {
                            ReminderScheduler.showHardAlarmNotification(
                                context = appContext,
                                alertId = alertId,
                                alertName = alertName,
                                alertType = alertType,
                                timeSlot = timeSlot,
                                customSoundUri = customSoundUri
                            )
                            try {
                                val alarmIntent = Intent(appContext, HardAlarmActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                                    putExtra(ReminderScheduler.EXTRA_ALERT_ID, alertId)
                                    putExtra(ReminderScheduler.EXTRA_ALERT_NAME, alertName)
                                    putExtra(ReminderScheduler.EXTRA_ALERT_TYPE, alertType)
                                    putExtra(ReminderScheduler.EXTRA_TIME_SLOT, timeSlot)
                                    if (!customSoundUri.isNullOrBlank()) {
                                        putExtra(ReminderScheduler.EXTRA_CUSTOM_SOUND_URI, customSoundUri)
                                    }
                                }
                                appContext.startActivity(alarmIntent)
                            } catch (_: Exception) {
                                // Full-screen intent notification already posted as system-compliant fallback
                            }
                        } else {
                            ReminderScheduler.showNotification(
                                context = appContext,
                                alertId = alertId,
                                alertName = alertName,
                                alertType = alertType,
                                pillsCount = pillsCount,
                                pillsLowThreshold = pillsLowThreshold,
                                linkedSkillId = linkedSkillId,
                                linkedSkillName = linkedSkillName
                            )
                        }

                        // Reschedule recurring Room alert if present
                        val currentAlert = repository.state.value.rm.firstOrNull { it.id == alertId }
                        if (currentAlert != null && currentAlert.active) {
                            ReminderScheduler.scheduleAlert(appContext, currentAlert)
                        } else {
                            // Also reschedule recurring web-persisted reminder if applicable
                            ReminderScheduler.rescheduleRecurringWebReminderIfActive(appContext, alertId)
                        }
                    }
                } finally {
                    try {
                        if (wakeLock?.isHeld == true) {
                            wakeLock.release()
                        }
                    } catch (_: Exception) {}
                }
            }

            ReminderScheduler.ACTION_MARK_DONE -> {
                val alertId = intent.getStringExtra(ReminderScheduler.EXTRA_ALERT_ID) ?: ""
                if (alertId.isNotBlank()) {
                    val notificationManager =
                        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.cancel(alertId.hashCode())

                    ReminderScheduler.recordPendingAction(
                        context = appContext,
                        action = "complete",
                        alertId = alertId
                    )
                    repository.handleAlertMarkDone(alertId)
                }
            }

            ReminderScheduler.ACTION_SNOOZE -> {
                val alertId = intent.getStringExtra(ReminderScheduler.EXTRA_ALERT_ID) ?: ""
                val alertName = intent.getStringExtra(ReminderScheduler.EXTRA_ALERT_NAME) ?: "Reminder"
                val alertType = intent.getStringExtra(ReminderScheduler.EXTRA_ALERT_TYPE) ?: "custom"
                val deliveryMode = intent.getStringExtra(ReminderScheduler.EXTRA_DELIVERY_MODE) ?: "normal"
                val customSoundUri = intent.getStringExtra(ReminderScheduler.EXTRA_CUSTOM_SOUND_URI)
                val pillsCount = intent.getIntExtra(ReminderScheduler.EXTRA_PILLS_COUNT, -1)
                val pillsLowThreshold = intent.getIntExtra(ReminderScheduler.EXTRA_PILLS_LOW_THRESHOLD, -1)
                val linkedSkillId = intent.getStringExtra(ReminderScheduler.EXTRA_LINKED_SKILL_ID)
                val linkedSkillName = intent.getStringExtra(ReminderScheduler.EXTRA_LINKED_SKILL_NAME)

                if (alertId.isNotBlank()) {
                    val notificationManager =
                        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.cancel(alertId.hashCode())

                    ReminderScheduler.recordPendingAction(
                        context = appContext,
                        action = "snooze",
                        alertId = alertId,
                        snoozeMinutes = 10
                    )

                    ReminderScheduler.snoozeAlert(
                        context = appContext,
                        alertId = alertId,
                        alertName = alertName,
                        alertType = alertType,
                        pillsCount = pillsCount,
                        pillsLowThreshold = pillsLowThreshold,
                        linkedSkillId = linkedSkillId,
                        linkedSkillName = linkedSkillName,
                        snoozeMinutes = 10,
                        deliveryMode = deliveryMode,
                        customSoundUri = customSoundUri
                    )
                }
            }
        }
    }
}
