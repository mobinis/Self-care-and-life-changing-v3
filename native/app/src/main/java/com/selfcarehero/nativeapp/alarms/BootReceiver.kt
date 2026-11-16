package com.selfcarehero.nativeapp.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.os.UserManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Reschedules all enabled alarms and updates notification channels on:
 * - Reboot (BOOT_COMPLETED, QUICKBOOT_POWERON, HTC QUICKBOOT_POWERON)
 * - App update (MY_PACKAGE_REPLACED)
 * - Wall clock / timezone / locale changes (TIME_SET, TIMEZONE_CHANGED, LOCALE_CHANGED)
 * - Exact-alarm permission granted in Settings (SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) {
            return
        }
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
            val wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "SelfCareHero::BootRescheduleWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(20_000L)
            }
            try {
                AlarmChannelManager.ensureChannels(appContext)
                // Credential-encrypted Room storage requires user unlock after reboot.
                if (UserManagerCompat.isUserUnlocked(appContext)) {
                    NativeAlarmScheduler(appContext).scheduleAllFromRoom()
                }
            } finally {
                if (wakeLock.isHeld) {
                    wakeLock.release()
                }
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val ACTION_EXACT_ALARM_STATE_CHANGED =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        private const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
        private const val ACTION_HTC_QUICKBOOT_POWERON = "com.htc.intent.action.QUICKBOOT_POWERON"

        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            ACTION_QUICKBOOT_POWERON,
            ACTION_HTC_QUICKBOOT_POWERON,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            ACTION_EXACT_ALARM_STATE_CHANGED
        )
    }
}
