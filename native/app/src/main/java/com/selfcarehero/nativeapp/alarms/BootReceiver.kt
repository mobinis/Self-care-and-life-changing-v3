package com.selfcarehero.nativeapp.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import androidx.core.os.UserManagerCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Reschedules all enabled alarms and updates notification channels on:
 * - Direct Boot before first unlock (LOCKED_BOOT_COMPLETED -> DeviceProtectedAlarmStore)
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
        val appContext = context.applicationContext ?: context
        val actionShort = action.substringAfterLast('.')
        try {
            bootScope.launch {
                runWithWakeLockAndFinish(
                    appContext = appContext,
                    pendingResult = pendingResult,
                    wakeLockTag = "SelfCareHero::BootRescheduleWakeLock",
                    acquireTimeoutMs = 10_000L
                ) {
                    withTimeoutOrNull(8_500L) {
                    bootMutex.withLock {
                        runCatching {
                            AlarmChannelManager.recreateDeletedChannelsIfNeeded(appContext)
                            AlarmChannelManager.ensureChannels(appContext)
                        }
                        val scheduler = NativeAlarmScheduler(appContext)
                        if (UserManagerCompat.isUserUnlocked(appContext)) {
                            try {
                                scheduler.flushDirectBootEventsToRoom()
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (e: Exception) {
                                Log.w(TAG, "Failed to flush Direct Boot events to Room: ${e::class.java.simpleName}")
                                runCatching {
                                    scheduler.recordEventSync(
                                        alarmId = "boot_receiver",
                                        eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_ERROR,
                                        detail = "flush_direct_boot_failed=${e::class.java.simpleName}"
                                    )
                                }
                            }
                            val roomCount = withTimeoutOrNull(7_000L) {
                                try {
                                    scheduler.scheduleAllFromRoom()
                                } catch (ce: CancellationException) {
                                    throw ce
                                } catch (err: Exception) {
                                    Log.w(TAG, "Room alarm reschedule failed on boot (${err::class.java.simpleName}); using Direct Boot fallback")
                                    null
                                }
                            }
                            if (roomCount != null) {
                                runCatching {
                                    scheduler.recordEventSync(
                                        alarmId = "boot_receiver",
                                        eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_RESCHEDULED,
                                        detail = "trigger=$actionShort;room=$roomCount"
                                    )
                                }
                            } else {
                                // Fallback if Room cold-start stalled or threw during boot
                                val directBootCount = runCatching {
                                    scheduler.scheduleFromDeviceProtectedStore()
                                }.getOrDefault(0)
                                runCatching {
                                    scheduler.recordEventSync(
                                        alarmId = "boot_receiver",
                                        eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_RESCHEDULED,
                                        detail = "trigger=$actionShort;fallbackDirectBoot=$directBootCount"
                                    )
                                }
                            }
                            runCatching { AlarmWatchdogWorker.ensureScheduled(appContext) }
                        } else {
                            // Direct Boot window before first unlock: CE storage is locked
                            val directBootCount = runCatching {
                                scheduler.scheduleFromDeviceProtectedStore()
                            }.getOrDefault(0)
                            runCatching {
                                scheduler.recordEventSync(
                                    alarmId = "boot_receiver",
                                    eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_RESCHEDULED,
                                    detail = "trigger=$actionShort;directBoot=$directBootCount"
                                )
                            }
                        }
                    }
                }
                }
            }
        } catch (_: Throwable) {
            runCatching { pendingResult?.finish() }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
        private val bootScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val bootMutex = Mutex()
        private const val ACTION_EXACT_ALARM_STATE_CHANGED =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        private const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
        private const val ACTION_HTC_QUICKBOOT_POWERON = "com.htc.intent.action.QUICKBOOT_POWERON"

        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_BOOT_COMPLETED,
            ACTION_QUICKBOOT_POWERON,
            ACTION_HTC_QUICKBOOT_POWERON,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            ACTION_EXACT_ALARM_STATE_CHANGED
        )

        internal suspend fun runWithWakeLockAndFinish(
            appContext: Context,
            pendingResult: PendingResult?,
            wakeLockTag: String,
            acquireTimeoutMs: Long,
            powerManagerProvider: (Context) -> PowerManager? = { ctx ->
                ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager
            },
            block: suspend () -> Unit
        ) = runWithWakeLockAndFinish(
            appContext = appContext,
            onFinish = { pendingResult?.finish() },
            wakeLockTag = wakeLockTag,
            acquireTimeoutMs = acquireTimeoutMs,
            powerManagerProvider = powerManagerProvider,
            block = block
        )

        internal suspend fun runWithWakeLockAndFinish(
            appContext: Context,
            onFinish: () -> Unit,
            wakeLockTag: String,
            acquireTimeoutMs: Long,
            powerManagerProvider: (Context) -> PowerManager? = { ctx ->
                ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager
            },
            block: suspend () -> Unit
        ) {
            val wakeLock = runCatching {
                powerManagerProvider(appContext)?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, wakeLockTag)
            }.getOrNull()
            val finished = AtomicBoolean(false)
            var wakeLockAcquired = false
            try {
                if (wakeLock != null) {
                    wakeLockAcquired = runCatching {
                        wakeLock.setReferenceCounted(false)
                        wakeLock.acquire(acquireTimeoutMs)
                        true
                    }.getOrDefault(false)
                }
                block()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w(TAG, "Unexpected boot broadcast error: ${e::class.java.simpleName}")
                runCatching {
                    DeviceProtectedAlarmStore(appContext).appendEvent(
                        alarmId = "boot_receiver",
                        eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_ERROR,
                        detail = "boot_broadcast_error=${e::class.java.simpleName}"
                    )
                }
            } finally {
                if (wakeLock != null && wakeLockAcquired) {
                    runCatching {
                        if (wakeLock.isHeld) {
                            wakeLock.release()
                        }
                    }
                }
                if (finished.compareAndSet(false, true)) {
                    runCatching { onFinish() }
                }
            }
        }
    }
}
