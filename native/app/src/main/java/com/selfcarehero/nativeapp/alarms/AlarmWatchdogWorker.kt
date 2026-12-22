package com.selfcarehero.nativeapp.alarms

import android.content.Context
import androidx.core.os.UserManagerCompat
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

/**
 * 15-minute periodic belt-and-suspenders watchdog that reconciles AlarmManager.nextAlarmClock,
 * Room alarm_instances, and missed alarms.
 *
 * OS Limitation: If the user explicitly taps "Force stop" in Android App Info, the OS halts all
 * alarms and WorkManager jobs until the user manually reopens the app.
 */
class AlarmWatchdogWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (!UserManagerCompat.isUserUnlocked(applicationContext)) {
            return Result.success()
        }
        return runCatching {
            AlarmChannelManager.recreateDeletedChannelsIfNeeded(applicationContext)
            NativeAlarmScheduler(applicationContext).runWatchdogReconciliation(source = "workmanager_15m")
            Result.success()
        }.getOrElse { error ->
            if (error is CancellationException) throw error
            if (error is IllegalStateException &&
                error.message?.contains("Unable to unlock local encrypted vault", ignoreCase = true) == true
            ) {
                runCatching {
                    NativeAlarmScheduler(applicationContext).scheduleFromDeviceProtectedStore()
                }
                Result.failure()
            } else if (runAttemptCount >= MAX_RETRY_ATTEMPTS) {
                runCatching {
                    DeviceProtectedAlarmStore(applicationContext).appendEvent(
                        alarmId = "watchdog_15m",
                        eventType = AlarmEventDiagnosticPolicy.EVENT_ERROR,
                        detail = "watchdog_retry_exhausted=${error::class.java.simpleName}"
                    )
                }
                Result.failure()
            } else {
                Result.retry()
            }
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "selfcare_alarm_watchdog_15m"
        const val MAX_RETRY_ATTEMPTS = 5

        fun ensureScheduled(context: Context) {
            if (!UserManagerCompat.isUserUnlocked(context)) return
            val request = PeriodicWorkRequestBuilder<AlarmWatchdogWorker>(15, TimeUnit.MINUTES)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
            runCatching {
                WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}
