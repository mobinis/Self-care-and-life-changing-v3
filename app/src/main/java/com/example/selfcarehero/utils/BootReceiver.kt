package com.example.selfcarehero.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.selfcarehero.data.SelfCareRepository

/**
 * Dedicated exported receiver listening ONLY to system boot and package replacement events.
 * Reconciles and reschedules both Room alerts and WebView-synced reminders.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            try {
                val appContext = context.applicationContext
                val repository = SelfCareRepository(appContext)
                val alerts = repository.state.value.rm
                ReminderScheduler.scheduleAllReminders(appContext, alerts)
                ReminderScheduler.rescheduleAllWebReminders(appContext)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
