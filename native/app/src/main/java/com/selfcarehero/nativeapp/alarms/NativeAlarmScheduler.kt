package com.selfcarehero.nativeapp.alarms

import android.Manifest
import android.app.ActivityManager
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.os.UserManagerCompat
import com.selfcarehero.nativeapp.R
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.data.toDomainRecord
import com.selfcarehero.nativeapp.data.toEntity
import com.selfcarehero.nativeapp.domain.AdaptiveReminderEngine
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import com.selfcarehero.nativeapp.domain.AlarmInstanceStateMachine
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.AlarmPermissionPolicy
import com.selfcarehero.nativeapp.domain.AlarmWatchdogPolicy
import kotlin.coroutines.cancellation.CancellationException
import com.selfcarehero.nativeapp.domain.PendingSnoozeRecord
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encodeToString

data class AlarmPermissionSnapshot(
    val notificationsGranted: Boolean,
    val exactAlarmGranted: Boolean,
    val fullScreenIntentGranted: Boolean,
    val ignoringBatteryOptimizations: Boolean
) {
    val allCoreGranted: Boolean
        get() = notificationsGranted && exactAlarmGranted && fullScreenIntentGranted
}

data class AlarmHealthReport(
    val permissions: AlarmPermissionSnapshot,
    val notificationsEnabledInSystem: Boolean,
    val hardChannelUsable: Boolean,
    val normalChannelUsable: Boolean,
    val hardChannelBypassDnd: Boolean,
    val backgroundRestricted: Boolean,
    val powerSaveModeActive: Boolean,
    val dndActive: Boolean,
    val alarmVolumeLevel: Int,
    val alarmVolumeMax: Int,
    val scheduledCount: Int,
    val nextAlarmAtMs: Long?,
    val nextAlarmTitle: String?,
    val lastRescheduledAtMs: Long,
    val lastFiredAtMs: Long,
    val lastFiredTitle: String?,
    val lastScheduleMode: String,
    val evaluatedHealth: AlarmPermissionPolicy.EvaluatedPermissionHealth? = null,
    val lastResultSummary: String = "No alarm events recorded yet",
    val unusedAppHibernationExempt: Boolean = true,
    val nextAlarmOwnedByCairn: Boolean = false
) {
    val isAlarmVolumeZero: Boolean get() = alarmVolumeLevel <= 0
    val batteryHealthy: Boolean get() = permissions.ignoringBatteryOptimizations && !backgroundRestricted

    val passedChecksCount: Int
        get() = evaluatedHealth?.passedChecksCount ?: listOf(
            permissions.notificationsGranted && notificationsEnabledInSystem,
            hardChannelUsable && normalChannelUsable,
            permissions.exactAlarmGranted,
            permissions.fullScreenIntentGranted,
            batteryHealthy,
            !isAlarmVolumeZero,
            !dndActive || hardChannelBypassDnd,
            !powerSaveModeActive || permissions.ignoringBatteryOptimizations
        ).count { it }

    val totalChecksCount: Int get() = evaluatedHealth?.totalChecksCount ?: 8

    val allCriticalReady: Boolean
        get() = evaluatedHealth?.allCriticalReady ?: (
            permissions.notificationsGranted &&
                notificationsEnabledInSystem &&
                hardChannelUsable &&
                permissions.exactAlarmGranted &&
                permissions.fullScreenIntentGranted &&
                !isAlarmVolumeZero
            )
}

class NativeAlarmScheduler(
    context: Context,
    private val scheduleGateway: AlarmScheduleGateway = AndroidAlarmScheduleGateway(context.applicationContext)
) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val router = AlarmInstanceRouter(scheduleGateway)
    private val directBootStore = DeviceProtectedAlarmStore(appContext)
    private val devicePrefs: SharedPreferences by lazy {
        appContext.createDeviceProtectedStorageContext()
            .getSharedPreferences(DEVICE_PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun cePrefsOrNull(): SharedPreferences? {
        if (!UserManagerCompat.isUserUnlocked(appContext)) return null
        return runCatching {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }.getOrNull()
    }

    fun getPermissionSnapshot(): AlarmPermissionSnapshot {
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val exactGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        val fsiGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.canUseFullScreenIntent()
        } else {
            true
        }

        val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryExempt = pm.isIgnoringBatteryOptimizations(appContext.packageName)

        return AlarmPermissionSnapshot(
            notificationsGranted = notifGranted,
            exactAlarmGranted = exactGranted,
            fullScreenIntentGranted = fsiGranted,
            ignoringBatteryOptimizations = batteryExempt
        )
    }

    fun getAlarmHealthReport(): AlarmHealthReport {
        AlarmChannelManager.recreateDeletedChannelsIfNeeded(appContext)
        AlarmChannelManager.ensureChannels(appContext)
        val snap = getPermissionSnapshot()
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val am = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        val actMgr = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

        val systemNotifEnabled = NotificationManagerCompat.from(appContext).areNotificationsEnabled()
        val hardChannel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.getNotificationChannel(AlarmChannelManager.CHANNEL_HARD_ALARMS)
        } else null
        val normalChannel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.getNotificationChannel(AlarmChannelManager.CHANNEL_NORMAL_REMINDERS)
        } else null

        val hardChannelUsable = AlarmChannelManager.isChannelUsable(appContext, AlarmChannelManager.CHANNEL_HARD_ALARMS)
        val normalChannelUsable = AlarmChannelManager.isChannelUsable(appContext, AlarmChannelManager.CHANNEL_NORMAL_REMINDERS)
        val bypassDnd = AlarmChannelManager.canChannelBypassDnd(appContext, AlarmChannelManager.CHANNEL_HARD_ALARMS)
        val bgRestricted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            actMgr.isBackgroundRestricted
        } else false
        val dndActive = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        val alarmVol = am.getStreamVolume(AudioManager.STREAM_ALARM)
        val alarmMax = am.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
        val powerSaveActive = pm.isPowerSaveMode
        val hibernationExempt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { appContext.packageManager.isAutoRevokeWhitelisted }.getOrDefault(true)
        } else {
            true
        }

        val evaluated = AlarmPermissionPolicy.evaluate(
            AlarmPermissionPolicy.RawAlarmSystemSignals(
                sdkInt = Build.VERSION.SDK_INT,
                postNotificationsPermissionGranted = snap.notificationsGranted,
                canScheduleExactAlarms = snap.exactAlarmGranted,
                canUseFullScreenIntent = snap.fullScreenIntentGranted,
                ignoringBatteryOptimizations = snap.ignoringBatteryOptimizations,
                notificationsEnabledInSystem = systemNotifEnabled,
                hardChannelExists = hardChannel != null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O,
                hardChannelImportance = hardChannel?.importance ?: AlarmPermissionPolicy.IMPORTANCE_HIGH,
                normalChannelExists = normalChannel != null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O,
                normalChannelImportance = normalChannel?.importance ?: AlarmPermissionPolicy.IMPORTANCE_HIGH,
                hardChannelBypassDnd = bypassDnd,
                backgroundRestricted = bgRestricted,
                powerSaveModeActive = powerSaveActive,
                dndActive = dndActive,
                alarmVolumeLevel = alarmVol,
                unusedAppHibernationExempt = hibernationExempt
            )
        )

        val nextClock = runCatching { alarmManager.nextAlarmClock }.getOrNull()
        val ownedByCairn = isCairnAlarmClock(nextClock)

        val p = cePrefsOrNull() ?: devicePrefs
        return AlarmHealthReport(
            permissions = snap,
            notificationsEnabledInSystem = systemNotifEnabled,
            hardChannelUsable = hardChannelUsable,
            normalChannelUsable = normalChannelUsable,
            hardChannelBypassDnd = bypassDnd,
            backgroundRestricted = bgRestricted,
            powerSaveModeActive = powerSaveActive,
            dndActive = dndActive,
            alarmVolumeLevel = alarmVol,
            alarmVolumeMax = alarmMax,
            scheduledCount = p.getStringSet(KEY_SCHEDULED_KEYS, emptySet())?.size ?: 0,
            nextAlarmAtMs = nextClock?.triggerTime?.takeIf { ownedByCairn },
            nextAlarmTitle = p.getString(KEY_NEXT_ALARM_TITLE, null),
            lastRescheduledAtMs = p.getLong(KEY_LAST_RESCHEDULED_AT, 0L),
            lastFiredAtMs = p.getLong(KEY_LAST_FIRED_AT, 0L),
            lastFiredTitle = p.getString(KEY_LAST_FIRED_TITLE, null),
            lastScheduleMode = p.getString(KEY_LAST_SCHEDULE_MODE, "pending") ?: "pending",
            evaluatedHealth = evaluated,
            lastResultSummary = p.getString(KEY_LAST_EVENT_SUMMARY, "No alarm events recorded yet")
                ?: "No alarm events recorded yet",
            unusedAppHibernationExempt = hibernationExempt,
            nextAlarmOwnedByCairn = ownedByCairn
        )
    }

    fun isCairnAlarmClock(info: AlarmManager.AlarmClockInfo?): Boolean {
        if (info == null) return false
        val creator = runCatching { info.showIntent?.creatorPackage }.getOrNull()
        return creator == appContext.packageName
    }

    fun ownedNextAlarmClockTriggerMs(): Long? {
        val info = runCatching { alarmManager.nextAlarmClock }.getOrNull()
        return info?.triggerTime?.takeIf { isCairnAlarmClock(info) }
    }

    private fun persistPrefs(
        prefs: android.content.SharedPreferences,
        mutate: android.content.SharedPreferences.Editor.() -> Unit
    ) {
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            schedulerScope.launch {
                runCatching { prefs.edit().apply(mutate).commit() }
            }
        } else {
            runCatching { prefs.edit().apply(mutate).commit() }
        }
    }

    fun recordAlarmFired(title: String, mode: String, firedAtMs: Long = System.currentTimeMillis()) {
        val summary = "fired ($mode) at ${java.time.Instant.ofEpochMilli(firedAtMs)}"
        val target = cePrefsOrNull() ?: devicePrefs
        persistPrefs(target) {
            putLong(KEY_LAST_FIRED_AT, firedAtMs)
            putString(KEY_LAST_FIRED_TITLE, "$title ($mode)")
            putString(KEY_LAST_EVENT_SUMMARY, summary)
        }
    }

    fun recordEventAsync(
        alarmId: String,
        eventType: String,
        detail: String = "",
        timestampMs: Long = System.currentTimeMillis()
    ) {
        val normType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.normalizeEventType(eventType)
        val safeId = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.sanitizeAlarmId(alarmId)
        val safeDetail = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.sanitizeTechnicalDetail(detail)
        val summary = "$normType [$safeId]" + if (safeDetail.isNotBlank()) " ($safeDetail)" else ""
        val p = cePrefsOrNull()
        if (p == null) {
            persistPrefs(devicePrefs) { putString(KEY_LAST_EVENT_SUMMARY, summary) }
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                schedulerScope.launch { directBootStore.appendEvent(safeId, normType, safeDetail, timestampMs) }
            } else {
                directBootStore.appendEvent(safeId, normType, safeDetail, timestampMs)
            }
            return
        }
        persistPrefs(p) { putString(KEY_LAST_EVENT_SUMMARY, summary) }
        schedulerScope.launch {
            runCatching {
                SanctuaryRepository(appContext).recordAlarmEvent(
                    alarmId = safeId,
                    eventType = normType,
                    detail = safeDetail,
                    timestampMs = timestampMs
                )
            }
        }
    }

    suspend fun recordEventSync(
        alarmId: String,
        eventType: String,
        detail: String = "",
        timestampMs: Long = System.currentTimeMillis()
    ) {
        val normType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.normalizeEventType(eventType)
        val safeId = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.sanitizeAlarmId(alarmId)
        val safeDetail = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.sanitizeTechnicalDetail(detail)
        val summary = "$normType [$safeId]" + if (safeDetail.isNotBlank()) " ($safeDetail)" else ""
        val p = cePrefsOrNull()
        if (p == null) {
            devicePrefs.edit().putString(KEY_LAST_EVENT_SUMMARY, summary).commit()
            directBootStore.appendEvent(safeId, normType, safeDetail, timestampMs)
            return
        }
        p.edit().putString(KEY_LAST_EVENT_SUMMARY, summary).commit()
        runCatching {
            SanctuaryRepository(appContext).recordAlarmEvent(
                alarmId = safeId,
                eventType = normType,
                detail = safeDetail,
                timestampMs = timestampMs
            )
        }.onFailure { if (it is CancellationException) throw it }
    }

    suspend fun flushDirectBootEventsToRoom(): Int {
        if (!UserManagerCompat.isUserUnlocked(appContext)) return 0
        val buffered = when (val loaded = directBootStore.loadEventsResult()) {
            is DirectBootLoadResult.Loaded -> loaded.value
            DirectBootLoadResult.Missing -> return 0
            is DirectBootLoadResult.Corrupt -> {
                android.util.Log.w(
                    "NativeAlarmScheduler",
                    "Direct Boot event journal corrupt (${loaded.reason}); evidence preserved without clearing."
                )
                return 0
            }
            is DirectBootLoadResult.Unreadable -> {
                android.util.Log.w(
                    "NativeAlarmScheduler",
                    "Direct Boot event journal unreadable (${loaded.reason}); skipping flush."
                )
                return 0
            }
        }
        if (buffered.isEmpty()) return 0
        val flushed = mutableListOf<DirectBootEventEntry>()
        runCatching {
            val repo = SanctuaryRepository(appContext)
            buffered.forEach { entry ->
                repo.recordAlarmEvent(
                    alarmId = entry.alarmId,
                    eventType = entry.eventType,
                    detail = entry.detail,
                    timestampMs = entry.timestampMs
                )
                flushed.add(entry)
            }
        }.onFailure { if (it is CancellationException) throw it }
        if (flushed.isNotEmpty()) {
            directBootStore.clearEventsMatching(flushed)
        }
        return flushed.size
    }

    fun removeFromDirectBootStore(uniqueKey: String) {
        if (uniqueKey.isBlank()) return
        directBootStore.tryRemoveByKey(uniqueKey).onFailure { err ->
            android.util.Log.w("NativeAlarmScheduler", "Direct Boot remove failed for $uniqueKey: ${err.message}")
        }
    }

    fun buildDiagnosticReportText(
        report: AlarmHealthReport,
        events: List<com.selfcarehero.nativeapp.data.AlarmEventEntity>
    ): String {
        val rows = events.map {
            com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.DiagnosticEventRow(
                timestampMs = it.timestampMs,
                alarmId = it.alarmId,
                eventType = it.eventType,
                detail = it.detail
            )
        }
        val pkgVersion = runCatching {
            val info = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
            "${info.versionName ?: "unknown"}"
        }.getOrDefault("unknown")
        val summary = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.HealthSummarySnapshot(
            sdkInt = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER ?: "unknown",
            model = Build.MODEL ?: "unknown",
            appVersion = pkgVersion,
            notificationsGranted = report.permissions.notificationsGranted,
            notificationsEnabledInSystem = report.notificationsEnabledInSystem,
            exactAlarmGranted = report.permissions.exactAlarmGranted,
            fullScreenIntentGranted = report.permissions.fullScreenIntentGranted,
            batteryExempt = report.permissions.ignoringBatteryOptimizations,
            backgroundRestricted = report.backgroundRestricted,
            powerSaveActive = report.powerSaveModeActive,
            dndActive = report.dndActive,
            hardChannelUsable = report.hardChannelUsable,
            hardChannelBypassDnd = report.hardChannelBypassDnd,
            normalChannelUsable = report.normalChannelUsable,
            alarmVolume = report.alarmVolumeLevel,
            alarmVolumeMax = report.alarmVolumeMax,
            scheduledCount = report.scheduledCount,
            nextAlarmAtMs = report.nextAlarmAtMs,
            lastScheduleMode = report.lastScheduleMode,
            lastFiredAtMs = report.lastFiredAtMs,
            lastResultSummary = report.lastResultSummary
        )
        return com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.formatDiagnosticClipboardReport(summary, rows)
    }

    fun buildExactAlarmSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${appContext.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            buildAppDetailsSettingsIntent()
        }
    }

    fun buildFullScreenIntentSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = Uri.parse("package:${appContext.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            buildNotificationSettingsIntent()
        }
    }

    fun buildNotificationSettingsIntent(): Intent {
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildChannelSettingsIntent(channelId: String = AlarmChannelManager.CHANNEL_HARD_ALARMS): Intent {
        return Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName)
            putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildBatteryOptimizationSettingsIntent(): Intent {
        return Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildSoundSettingsIntent(): Intent {
        return Intent(Settings.ACTION_SOUND_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildPowerSaverSettingsIntent(): Intent {
        return Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildAppDetailsSettingsIntent(): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${appContext.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Direct Boot reschedule path before first unlock when credential-encrypted Room DB is locked.
     */
    fun scheduleFromDeviceProtectedStore(nowMs: Long = System.currentTimeMillis()): Int {
        AlarmChannelManager.ensureChannels(appContext)
        val snapshot = when (val loaded = directBootStore.loadSnapshotResult()) {
            is DirectBootLoadResult.Loaded -> loaded.value
            DirectBootLoadResult.Missing -> return 0
            is DirectBootLoadResult.Corrupt -> {
                android.util.Log.w(
                    "NativeAlarmScheduler",
                    "Direct Boot snapshot corrupt (${loaded.reason}); evidence preserved."
                )
                return 0
            }
            is DirectBootLoadResult.Unreadable -> {
                android.util.Log.w(
                    "NativeAlarmScheduler",
                    "Direct Boot snapshot unreadable (${loaded.reason})."
                )
                return 0
            }
        }
        val upcoming = DirectBootAlarmCodec.upcomingForReschedule(snapshot, nowMs)
        var count = 0
        upcoming.forEach { instance ->
            if (scheduleInstance(instance)) {
                count++
            }
        }
        return count
    }

    suspend fun scheduleAllFromRoom(
        minLeadMs: Long = 0L,
        excludeLiveKeys: Set<String> = emptySet(),
        excludeFiredKeys: Set<String> = emptySet()
    ): Int = scheduleMutex.withLock {
        scheduleAllFromRoomLocked(
            minLeadMs = minLeadMs,
            excludeLiveKeys = excludeLiveKeys,
            excludeFiredKeys = excludeFiredKeys
        )
    }

    private suspend fun scheduleAllFromRoomLocked(
        minLeadMs: Long = 0L,
        excludeLiveKeys: Set<String> = emptySet(),
        excludeFiredKeys: Set<String> = emptySet()
    ): Int {
        if (!UserManagerCompat.isUserUnlocked(appContext)) {
            return scheduleFromDeviceProtectedStore()
        }
        flushDirectBootEventsToRoom()
        AlarmChannelManager.recreateDeletedChannelsIfNeeded(appContext)
        AlarmChannelManager.ensureChannels(appContext)
        val repo = SanctuaryRepository(appContext)
        val state = repo.ensureInitialized()
        val settings = repo.settingsStore.getSnapshot()
        val adaptive = state.adaptiveReminderSettings ?: AdaptiveReminderEngine.DEFAULT_SETTINGS
        val nowMs = System.currentTimeMillis()
        val allowHard = adaptive.allowHardAlarms ?: true

        // 1. Reconcile any persisted Room instances across reboot/crash/interrupted ringing
        val persistedRecords = repo.dao.getAlarmInstancesSync().map { it.toDomainRecord() }
        val persistedByKey = persistedRecords.associateBy { it.uniqueKey }
        val liveKeys = excludeLiveKeys + setOfNotNull(AlarmRingingService.activeUniqueKey)
        val recoveryPlan = AlarmInstanceStateMachine.reconcileAfterReboot(
            persisted = persistedRecords,
            nowMs = nowMs,
            excludeLiveRingingKeys = liveKeys,
            catchUpLeadMs = DirectBootAlarmCodec.CATCH_UP_DELAY_MS
        )
        if (recoveryPlan.transitionedToMissed.isNotEmpty()) {
            repo.dao.upsertAlarmInstances(recoveryPlan.transitionedToMissed.map { it.toEntity() })
            recoveryPlan.transitionedToMissed
                .filter { it.sourceType != "test" }
                .forEach { missed ->
                    postMissedAlarmNotification(missed.uniqueKey, missed.title, missed.message)
                }
        }

        // 2. Build upcoming occurrence plan + merged active snoozes (Room + SharedPreferences)
        val basePlan = AlarmNextTriggerCalculator.buildReschedulePlan(
            multiDayAlarms = state.multiDayAlarms.orEmpty(),
            alerts = state.rm,
            timeBlocks = state.timeBlocks.orEmpty(),
            horizonPlans = state.futureHorizonPlans.orEmpty(),
            defaultDeliveryMode = adaptive.defaultDeliveryMode ?: settings.defaultDeliveryMode,
            nowEpochMs = nowMs,
            minLeadMs = minLeadMs,
            allowHardAlarms = allowHard,
            advancedReminders = state.advancedReminders.orEmpty()
        ).filterNot { it.uniqueKey in excludeFiredKeys }

        val activeSnoozes = AlarmInstanceStateMachine.mergeActiveSnoozes(
            roomRecords = recoveryPlan.activeToSchedule,
            prefSnoozes = getPendingSnoozes(nowMs),
            nowMs = nowMs
        ).filterNot { it.uniqueKey in excludeFiredKeys }
        savePendingSnoozes(activeSnoozes)
        val snoozeInstances = activeSnoozes.map {
            AlarmNextTriggerCalculator.toScheduledInstance(it, allowHardAlarms = allowHard)
        }

        val catchUpInstances = recoveryPlan.activeToSchedule
            .filter {
                it.state == AlarmInstanceState.SCHEDULED &&
                    it.uniqueKey !in excludeFiredKeys &&
                    (it.sourceType != "test" || it.uniqueKey == "__selftest_reboot_3m")
            }
            .map { AlarmInstanceStateMachine.toScheduledAlarmInstance(it, allowHardAlarms = allowHard) }
            .filter { catchUp -> basePlan.none { it.uniqueKey == catchUp.uniqueKey } }

        val fullPlan = (basePlan + snoozeInstances + catchUpInstances)
            .distinctBy { it.uniqueKey }
            .sortedBy { it.triggerAtEpochMs }

        // Keep OS AlarmManager registrations well under Android's 500 concurrent alarm limit per UID.
        // Snoozes & hard alarms get priority when trimming; remaining alarms stay in Room for rolling refill.
        val osPlan = if (fullPlan.size > MAX_ACTIVE_OS_ALARMS) {
            fullPlan.sortedWith(
                compareBy<ScheduledAlarmInstance>(
                    { it.triggerAtEpochMs },
                    { if (it.uniqueKey.startsWith("snooze:")) 0 else 1 },
                    { if (it.deliveryMode == "hard" || it.deliveryMode == "intrusive") 0 else 1 }
                )
            ).take(MAX_ACTIVE_OS_ALARMS)
        } else {
            fullPlan
        }

        // 3. Persist updated SCHEDULED/SNOOZED instances in Room
        val updatedEntities = fullPlan.map { inst ->
            val existing = persistedByKey[inst.uniqueKey]
            val rec = if (inst.uniqueKey.startsWith("snooze:")) {
                val base = existing ?: AlarmInstanceStateMachine.createScheduled(inst, nowMs)
                base.copy(
                    state = AlarmInstanceState.SNOOZED,
                    plannedTriggerMs = inst.triggerAtEpochMs,
                    snoozeUntilMs = inst.triggerAtEpochMs,
                    snoozeMinutes = inst.snoozeDurationMinutes,
                    updatedAtMs = nowMs
                )
            } else {
                AlarmInstanceStateMachine.createFromScheduledOrExisting(inst, existing, nowMs)
            }
            rec.toEntity()
        }
        if (updatedEntities.isNotEmpty()) {
            repo.dao.upsertAlarmInstances(updatedEntities)
        }
        repo.dao.pruneOldAlarmInstances(nowMs - SEVEN_DAYS_MS)

        // 4. Cancel stale/removed alarms that are no longer in the active OS plan (checking both prefs and Room)
        val osKeys = osPlan.map { it.uniqueKey }.toSet()
        val fullPlanKeys = fullPlan.map { it.uniqueKey }.toSet()
        val cePrefs = cePrefsOrNull()
        val prevKeys = cePrefs?.getStringSet(KEY_SCHEDULED_KEYS, emptySet()).orEmpty()
        val persistedActiveKeys = persistedRecords
            .filter { it.state == AlarmInstanceState.SCHEDULED || it.state == AlarmInstanceState.SNOOZED }
            .map { it.uniqueKey }
            .toSet()
        ((prevKeys + persistedActiveKeys) - osKeys).forEach { staleKey ->
            val existing = persistedByKey[staleKey]
            val keepLive = staleKey in liveKeys ||
                staleKey in excludeFiredKeys ||
                staleKey in fullPlanKeys ||
                (existing != null &&
                    existing.state == AlarmInstanceState.RINGING &&
                    (nowMs - existing.updatedAtMs) in 0L until AlarmInstanceStateMachine.DEFAULT_MISSED_GRACE_MS) ||
                (existing != null &&
                    existing.state == AlarmInstanceState.SNOOZED &&
                    (existing.snoozeUntilMs ?: 0L) > nowMs)
            if (!keepLive) {
                cancelAlarm(staleKey)
                repo.dao.updateAlarmInstanceStateByKey(
                    uniqueKey = staleKey,
                    state = AlarmInstanceState.DISMISSED.name,
                    snoozeUntilMs = null,
                    updatedAtMs = nowMs
                )
            }
        }

        // 5. Schedule each capped OS instance & update Direct Boot device-protected snapshot
        var scheduledCount = 0
        osPlan.forEach { instance ->
            if (scheduleInstance(instance)) {
                scheduledCount++
            }
        }
        directBootStore.trySavePlan(osPlan, nowMs).onFailure { err ->
            android.util.Log.w("NativeAlarmScheduler", "Direct Boot snapshot save failed: ${err.message}")
        }

        val earliest = osPlan.minByOrNull { it.triggerAtEpochMs }
        val rescheduledAt = System.currentTimeMillis()
        cePrefs?.edit()
            ?.putStringSet(KEY_SCHEDULED_KEYS, osKeys)
            ?.putLong(KEY_LAST_RESCHEDULED_AT, rescheduledAt)
            ?.putString(KEY_NEXT_ALARM_TITLE, earliest?.title)
            ?.putBoolean(KEY_ALLOW_HARD_ALARMS, allowHard)
            ?.commit()
        devicePrefs.edit()
            .putLong(KEY_LAST_RESCHEDULED_AT, rescheduledAt)
            .putBoolean(KEY_ALLOW_HARD_ALARMS, allowHard)
            .commit()

        val overflowSuffix = if (fullPlan.size > osPlan.size) ";deferred=${fullPlan.size - osPlan.size}" else ""
        recordEventSync(
            alarmId = "scheduler",
            eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_RESCHEDULED,
            detail = "scheduled=$scheduledCount;planned=${fullPlan.size}$overflowSuffix"
        )

        return scheduledCount
    }

    suspend fun runWatchdogReconciliation(source: String = "manual"): AlarmWatchdogPolicy.WatchdogDecision = scheduleMutex.withLock {
        AlarmChannelManager.recreateDeletedChannelsIfNeeded(appContext)
        AlarmChannelManager.ensureChannels(appContext)
        val repo = SanctuaryRepository(appContext)
        val state = repo.ensureInitialized()
        val settings = repo.settingsStore.getSnapshot()
        val adaptive = state.adaptiveReminderSettings ?: AdaptiveReminderEngine.DEFAULT_SETTINGS
        val nowMs = System.currentTimeMillis()
        val allowHard = adaptive.allowHardAlarms ?: true

        val persistedRecords = repo.dao.getAlarmInstancesSync().map { it.toDomainRecord() }
        val basePlan = AlarmNextTriggerCalculator.buildReschedulePlan(
            multiDayAlarms = state.multiDayAlarms.orEmpty(),
            alerts = state.rm,
            timeBlocks = state.timeBlocks.orEmpty(),
            horizonPlans = state.futureHorizonPlans.orEmpty(),
            defaultDeliveryMode = adaptive.defaultDeliveryMode ?: settings.defaultDeliveryMode,
            nowEpochMs = nowMs,
            allowHardAlarms = allowHard,
            advancedReminders = state.advancedReminders.orEmpty()
        )
        val snoozeInstances = AlarmInstanceStateMachine.mergeActiveSnoozes(
            roomRecords = persistedRecords,
            prefSnoozes = getPendingSnoozes(nowMs),
            nowMs = nowMs
        ).map { AlarmNextTriggerCalculator.toScheduledInstance(it, allowHardAlarms = allowHard) }
        val rebootProbeInstance = persistedRecords
            .firstOrNull {
                it.uniqueKey == "__selftest_reboot_3m" &&
                    it.state == AlarmInstanceState.SCHEDULED &&
                    it.plannedTriggerMs > nowMs
            }
            ?.let { AlarmInstanceStateMachine.toScheduledAlarmInstance(it, allowHardAlarms = allowHard) }
        val expectedPlan = (basePlan + snoozeInstances + listOfNotNull(rebootProbeInstance))
            .distinctBy { it.uniqueKey }

        val ownedNextClockMs = ownedNextAlarmClockTriggerMs()
        val decision = AlarmWatchdogPolicy.evaluateWatchdog(
            persistedRecords = persistedRecords,
            expectedPlan = expectedPlan,
            nextSystemAlarmClockMs = ownedNextClockMs,
            nowMs = nowMs
        )

        val staleOrOverdue = (decision.overdueMissedRecords + decision.staleRingingRecords)
            .distinctBy { it.uniqueKey }
        if (staleOrOverdue.isNotEmpty()) {
            val missedUpdates = staleOrOverdue.map {
                AlarmInstanceStateMachine.transitionToMissed(it, nowMs).toEntity()
            }
            repo.dao.upsertAlarmInstances(missedUpdates)
            staleOrOverdue
                .filter { it.sourceType != "test" }
                .forEach { missed ->
                    postMissedAlarmNotification(
                        uniqueKey = missed.uniqueKey,
                        title = missed.title,
                        detailText = "${missed.message} (missed during $source)"
                    )
                    recordEventSync(
                        alarmId = missed.uniqueKey,
                        eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_MISSED,
                        detail = "watchdog_source=$source",
                        timestampMs = nowMs
                    )
                }
        }

        if (decision.needsReschedule) {
            recordEventSync(
                alarmId = "watchdog",
                eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_RESCHEDULED,
                detail = "source=$source;reason=${decision.reason}",
                timestampMs = nowMs
            )
            scheduleAllFromRoomLocked()
        }

        cePrefsOrNull()?.let { prefs ->
            persistPrefs(prefs) {
                putLong(KEY_LAST_WATCHDOG_AT, nowMs)
                putString(KEY_LAST_WATCHDOG_SOURCE, source)
            }
        }

        decision
    }

    suspend fun markInstanceDismissedSync(
        uniqueKey: String?,
        sourceId: String,
        onlyUniqueKey: Boolean = false
    ) {
        if (!UserManagerCompat.isUserUnlocked(appContext)) return
        val nowMs = System.currentTimeMillis()
        runCatching {
            val repo = SanctuaryRepository(appContext)
            val dao = repo.dao
            if (!uniqueKey.isNullOrBlank()) {
                dao.updateAlarmInstanceStateByKey(
                    uniqueKey = uniqueKey,
                    state = AlarmInstanceState.DISMISSED.name,
                    snoozeUntilMs = null,
                    updatedAtMs = nowMs
                )
            }
            if (!onlyUniqueKey && sourceId.isNotBlank()) {
                dao.updateActiveInstanceStateForSource(
                    sourceId = sourceId,
                    state = AlarmInstanceState.DISMISSED.name,
                    snoozeUntilMs = null,
                    updatedAtMs = nowMs
                )
            }
            repo.recordAlarmEvent(
                alarmId = uniqueKey?.takeIf { it.isNotBlank() } ?: sourceId,
                eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_DISMISSED,
                detail = "source=$sourceId",
                timestampMs = nowMs
            )
        }
    }

    fun markInstanceDismissed(
        uniqueKey: String?,
        sourceId: String,
        onlyUniqueKey: Boolean = false
    ) {
        if (!UserManagerCompat.isUserUnlocked(appContext)) return
        schedulerScope.launch {
            markInstanceDismissedSync(uniqueKey = uniqueKey, sourceId = sourceId, onlyUniqueKey = onlyUniqueKey)
        }
    }

    private fun postMissedAlarmNotification(uniqueKey: String, title: String, detailText: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openPi = PendingIntent.getActivity(
            appContext,
            AlarmNextTriggerCalculator.stableRequestCode("missed_open:$uniqueKey"),
            Intent(appContext, com.selfcarehero.nativeapp.MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(com.selfcarehero.nativeapp.MainActivity.EXTRA_OPEN_ROUTE, "reminders")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notifId = AlarmReceiver.missedNotificationId(
            AlarmNextTriggerCalculator.stableRequestCode("missed:$uniqueKey")
        )
        val fallbackText = detailText.ifBlank { "Missed: $title. Pick it up whenever you are ready." }
        val notif = NotificationCompat.Builder(appContext, AlarmChannelManager.CHANNEL_MISSED_ALARMS)
            .setSmallIcon(R.drawable.ic_stat_cairn)
            .setContentTitle("Cairn · Missed: $title")
            .setContentText(fallbackText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fallbackText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()
        runCatching { nm.notify(notifId, notif) }
    }

    fun scheduleInstance(instance: ScheduledAlarmInstance): Boolean {
        AlarmChannelManager.ensureChannels(appContext)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        return try {
            val dispatched = router.schedule(instance, canScheduleExactAlarms = canExact)
            persistPrefs(cePrefsOrNull() ?: devicePrefs) {
                putString(KEY_LAST_SCHEDULE_MODE, dispatched.modeLabel)
            }
            recordEventAsync(
                alarmId = instance.uniqueKey,
                eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_SCHEDULED,
                detail = "mode=${instance.deliveryMode};method=${dispatched.modeLabel};leadSec=${((instance.triggerAtEpochMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)}"
            )
            true
        } catch (err: Exception) {
            recordEventAsync(
                alarmId = instance.uniqueKey,
                eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_ERROR,
                detail = "schedule_failed:${err::class.java.simpleName}"
            )
            false
        }
    }

    fun scheduleQuickTestAlarm(delaySeconds: Int = 10, hardMode: Boolean): ScheduledAlarmInstance {
        val now = System.currentTimeMillis()
        val safeDelay = delaySeconds.coerceIn(3, 120)
        val triggerMs = now + safeDelay * 1000L
        val mode = if (hardMode) "hard" else "normal"
        val key = "test:${mode}:$now"
        val instance = ScheduledAlarmInstance(
            uniqueKey = key,
            sourceId = if (hardMode) "test_hard_alarm" else "test_normal_reminder",
            sourceType = "test",
            requestCode = AlarmNextTriggerCalculator.stableRequestCode(key),
            title = if (hardMode) "10s Hard Alarm Health Test" else "10s Normal Reminder Test",
            message = if (hardMode) {
                "Foreground Service + Lockscreen wake verified. Complete or log friction to silence."
            } else {
                "Exact notification fired on schedule via AlarmManager."
            },
            triggerAtEpochMs = triggerMs,
            deliveryMode = mode,
            snoozeDurationMinutes = 5,
            category = "routine",
            soundPreset = "chime",
            customAudioUrl = null,
            vibrationPattern = if (hardMode) "continuous" else "pulse"
        )
        scheduleInstance(instance)
        return instance
    }

    suspend fun scheduleSelfTestAlarm(
        uniqueKey: String,
        title: String,
        message: String,
        triggerAtEpochMs: Long,
        hardMode: Boolean,
        ringTimeoutMs: Long? = null,
        persistToRoomAndDirectBoot: Boolean = false
    ): ScheduledAlarmInstance {
        val now = System.currentTimeMillis()
        val mode = if (hardMode) "hard" else "normal"
        val reqCode = AlarmNextTriggerCalculator.stableRequestCode(uniqueKey)
        val instance = ScheduledAlarmInstance(
            uniqueKey = uniqueKey,
            sourceId = uniqueKey,
            sourceType = "test",
            requestCode = reqCode,
            title = title,
            message = message,
            triggerAtEpochMs = triggerAtEpochMs,
            deliveryMode = mode,
            snoozeDurationMinutes = 5,
            category = "routine",
            soundPreset = "chime",
            customAudioUrl = null,
            vibrationPattern = if (hardMode) "continuous" else "pulse",
            ringTimeoutMs = ringTimeoutMs
        )
        if (persistToRoomAndDirectBoot && UserManagerCompat.isUserUnlocked(appContext)) {
            val repo = SanctuaryRepository(appContext)
            val rec = AlarmInstanceStateMachine.createScheduled(instance, now)
            repo.dao.upsertAlarmInstance(rec.toEntity())
            directBootStore.tryUpsertSingleInstance(instance, now).onFailure { err ->
                android.util.Log.w("NativeAlarmScheduler", "Direct Boot self-test upsert failed: ${err.message}")
            }
            val cePrefs = cePrefsOrNull()
            if (cePrefs != null) {
                val keys = cePrefs.getStringSet(KEY_SCHEDULED_KEYS, emptySet()).orEmpty() + uniqueKey
                cePrefs.edit().putStringSet(KEY_SCHEDULED_KEYS, keys).commit()
            }
            recordEventSync(
                alarmId = uniqueKey,
                eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_SCHEDULED,
                detail = "mode=$mode;rebootProbe=armed;leadSec=${((triggerAtEpochMs - now) / 1000L).coerceAtLeast(0L)}",
                timestampMs = now
            )
        }
        scheduleInstance(instance)
        return instance
    }

    suspend fun cancelSelfTestAlarm(uniqueKey: String) {
        cancelAlarm(uniqueKey)
        directBootStore.tryRemoveByKey(uniqueKey).onFailure { err ->
            android.util.Log.w("NativeAlarmScheduler", "Direct Boot self-test remove failed: ${err.message}")
        }
        cePrefsOrNull()?.let { cePrefs ->
            val keys = cePrefs.getStringSet(KEY_SCHEDULED_KEYS, emptySet()).orEmpty() - uniqueKey
            cePrefs.edit().putStringSet(KEY_SCHEDULED_KEYS, keys).commit()
        }
        if (UserManagerCompat.isUserUnlocked(appContext)) {
            runCatching {
                SanctuaryRepository(appContext).dao.deleteAlarmInstanceById(uniqueKey)
            }
        }
    }

    fun hasTriggerPendingIntent(uniqueKey: String): Boolean {
        val reqCode = AlarmNextTriggerCalculator.stableRequestCode(uniqueKey)
        val intent = Intent(appContext, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
        }
        return PendingIntent.getBroadcast(
            appContext,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) != null
    }

    suspend fun scheduleSnoozeSync(
        sourceId: String,
        sourceType: String,
        title: String,
        message: String,
        deliveryMode: String,
        snoozeMinutes: Int,
        soundPreset: String = "chime",
        customAudioUrl: String? = null,
        vibrationPattern: String? = null
    ): ScheduledAlarmInstance {
        val now = System.currentTimeMillis()
        val (instance, clampedMins) = armSnoozeLocally(
            now = now,
            sourceId = sourceId,
            sourceType = sourceType,
            title = title,
            message = message,
            deliveryMode = deliveryMode,
            snoozeMinutes = snoozeMinutes,
            soundPreset = soundPreset,
            customAudioUrl = customAudioUrl,
            vibrationPattern = vibrationPattern
        )
        if (UserManagerCompat.isUserUnlocked(appContext)) {
            val baseRec = AlarmInstanceStateMachine.createScheduled(instance, now)
            val snoozedRec = AlarmInstanceStateMachine.transitionToSnoozed(baseRec, clampedMins, now)
                .copy(snoozeUntilMs = instance.triggerAtEpochMs, plannedTriggerMs = instance.triggerAtEpochMs)
            runCatching {
                val repo = SanctuaryRepository(appContext)
                repo.dao.upsertAlarmInstance(snoozedRec.toEntity())
                repo.recordAlarmEvent(
                    alarmId = instance.uniqueKey,
                    eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_SNOOZED,
                    detail = "minutes=$clampedMins;mode=$deliveryMode",
                    timestampMs = now
                )
            }
        }
        return instance
    }

    fun scheduleSnooze(
        sourceId: String,
        sourceType: String,
        title: String,
        message: String,
        deliveryMode: String,
        snoozeMinutes: Int,
        soundPreset: String = "chime",
        customAudioUrl: String? = null,
        vibrationPattern: String? = null
    ): ScheduledAlarmInstance {
        val now = System.currentTimeMillis()
        val (instance, clampedMins) = armSnoozeLocally(
            now = now,
            sourceId = sourceId,
            sourceType = sourceType,
            title = title,
            message = message,
            deliveryMode = deliveryMode,
            snoozeMinutes = snoozeMinutes,
            soundPreset = soundPreset,
            customAudioUrl = customAudioUrl,
            vibrationPattern = vibrationPattern
        )
        if (UserManagerCompat.isUserUnlocked(appContext)) {
            val baseRec = AlarmInstanceStateMachine.createScheduled(instance, now)
            val snoozedRec = AlarmInstanceStateMachine.transitionToSnoozed(baseRec, clampedMins, now)
                .copy(snoozeUntilMs = instance.triggerAtEpochMs, plannedTriggerMs = instance.triggerAtEpochMs)
            schedulerScope.launch {
                runCatching {
                    val repo = SanctuaryRepository(appContext)
                    repo.dao.upsertAlarmInstance(snoozedRec.toEntity())
                    repo.recordAlarmEvent(
                        alarmId = instance.uniqueKey,
                        eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_SNOOZED,
                        detail = "minutes=$clampedMins;mode=$deliveryMode",
                        timestampMs = now
                    )
                }
            }
        }
        return instance
    }

    private fun armSnoozeLocally(
        now: Long,
        sourceId: String,
        sourceType: String,
        title: String,
        message: String,
        deliveryMode: String,
        snoozeMinutes: Int,
        soundPreset: String,
        customAudioUrl: String?,
        vibrationPattern: String?
    ): Pair<ScheduledAlarmInstance, Int> {
        val clampedMins = snoozeMinutes.coerceIn(1, 180)
        val triggerMs = AlarmNextTriggerCalculator.computeSnoozeTriggerMs(now, clampedMins)
        val key = "snooze:$sourceId"
        val cleanTitle = title.replace(Regex(" \\(Snoozed \\d+m\\)$"), "")
        val resolvedVib = vibrationPattern
            ?: if (deliveryMode == "hard" || deliveryMode == "intrusive") "continuous" else "pulse"

        val record = PendingSnoozeRecord(
            uniqueKey = key,
            sourceId = sourceId,
            sourceType = sourceType,
            title = "$cleanTitle (Snoozed ${clampedMins}m)",
            message = message,
            triggerAtEpochMs = triggerMs,
            deliveryMode = deliveryMode,
            snoozeDurationMinutes = clampedMins,
            soundPreset = soundPreset,
            customAudioUrl = customAudioUrl,
            vibrationPattern = resolvedVib
        )
        val updatedList = AlarmNextTriggerCalculator.pruneActiveSnoozes(
            getPendingSnoozes(now).filterNot { it.sourceId == sourceId } + record,
            nowEpochMs = now
        )
        savePendingSnoozes(updatedList)

        val cePrefs = cePrefsOrNull()
        val currentKeys = cePrefs?.getStringSet(KEY_SCHEDULED_KEYS, emptySet()).orEmpty() + key
        if (cePrefs != null) {
            persistPrefs(cePrefs) { putStringSet(KEY_SCHEDULED_KEYS, currentKeys) }
        }

        val allowHard = (cePrefs ?: devicePrefs).getBoolean(KEY_ALLOW_HARD_ALARMS, true)
        val instance = AlarmNextTriggerCalculator.toScheduledInstance(record, allowHardAlarms = allowHard)
        scheduleInstance(instance)
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            schedulerScope.launch {
                directBootStore.tryUpsertSingleInstance(instance, now).onFailure { err ->
                    android.util.Log.w("NativeAlarmScheduler", "Direct Boot snooze upsert failed: ${err.message}")
                }
            }
        } else {
            directBootStore.tryUpsertSingleInstance(instance, now).onFailure { err ->
                android.util.Log.w("NativeAlarmScheduler", "Direct Boot snooze upsert failed: ${err.message}")
            }
        }
        return instance to clampedMins
    }

    fun getPendingSnoozes(nowEpochMs: Long = System.currentTimeMillis()): List<PendingSnoozeRecord> {
        val cePrefs = cePrefsOrNull() ?: return emptyList()
        val raw = cePrefs.getString(KEY_PENDING_SNOOZES, null) ?: return emptyList()
        val decoded = runCatching {
            SanctuaryJson.decodeFromString(ListSerializer(PendingSnoozeRecord.serializer()), raw)
        }.getOrDefault(emptyList())
        return AlarmNextTriggerCalculator.pruneActiveSnoozes(decoded, nowEpochMs)
    }

    private fun savePendingSnoozes(records: List<PendingSnoozeRecord>) {
        val cePrefs = cePrefsOrNull() ?: return
        if (records.isEmpty()) {
            persistPrefs(cePrefs) { remove(KEY_PENDING_SNOOZES) }
        } else {
            val encoded = runCatching { SanctuaryJson.encodeToString(records) }.getOrNull()
            if (encoded != null) {
                persistPrefs(cePrefs) { putString(KEY_PENDING_SNOOZES, encoded) }
            }
        }
    }

    fun clearPendingSnooze(sourceId: String) {
        if (sourceId.isBlank()) return
        val key = "snooze:$sourceId"
        cancelAlarm(key)
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            schedulerScope.launch {
                directBootStore.tryRemoveByKey(key).onFailure { err ->
                    android.util.Log.w("NativeAlarmScheduler", "Direct Boot snooze remove failed: ${err.message}")
                }
            }
        } else {
            directBootStore.tryRemoveByKey(key).onFailure { err ->
                android.util.Log.w("NativeAlarmScheduler", "Direct Boot snooze remove failed: ${err.message}")
            }
        }
        // Only dismiss the snooze occurrence itself so future scheduled or active occurrences survive
        markInstanceDismissed(uniqueKey = key, sourceId = sourceId, onlyUniqueKey = true)
        val cePrefs = cePrefsOrNull() ?: return
        val remaining = getPendingSnoozes().filterNot { it.sourceId == sourceId || it.uniqueKey == key }
        savePendingSnoozes(remaining)
        val currentKeys = cePrefs.getStringSet(KEY_SCHEDULED_KEYS, emptySet()).orEmpty() - key
        persistPrefs(cePrefs) { putStringSet(KEY_SCHEDULED_KEYS, currentKeys) }
    }

    fun clearAllPendingSnoozes() {
        val current = getPendingSnoozes()
        val isMain = android.os.Looper.myLooper() == android.os.Looper.getMainLooper()
        current.forEach {
            cancelAlarm(it.uniqueKey)
            if (isMain) {
                schedulerScope.launch {
                    directBootStore.tryRemoveByKey(it.uniqueKey).onFailure { err ->
                        android.util.Log.w("NativeAlarmScheduler", "Direct Boot snooze clear failed: ${err.message}")
                    }
                }
            } else {
                directBootStore.tryRemoveByKey(it.uniqueKey).onFailure { err ->
                    android.util.Log.w("NativeAlarmScheduler", "Direct Boot snooze clear failed: ${err.message}")
                }
            }
            markInstanceDismissed(uniqueKey = it.uniqueKey, sourceId = it.sourceId, onlyUniqueKey = true)
        }
        val cePrefs = cePrefsOrNull() ?: return
        val snoozeKeys = current.map { it.uniqueKey }.toSet()
        savePendingSnoozes(emptyList())
        val currentKeys = cePrefs.getStringSet(KEY_SCHEDULED_KEYS, emptySet()).orEmpty() - snoozeKeys
        persistPrefs(cePrefs) { putStringSet(KEY_SCHEDULED_KEYS, currentKeys) }
    }

    fun cancelAlarm(uniqueKey: String) {
        router.cancel(uniqueKey)
    }

    companion object {
        const val MAX_ACTIVE_OS_ALARMS = 180
        private val schedulerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val scheduleMutex = Mutex()
        private const val PREFS_NAME = "selfcare_alarm_reliability_prefs"
        private const val DEVICE_PREFS_NAME = "selfcare_direct_boot_prefs"
        private const val KEY_SCHEDULED_KEYS = "scheduled_keys"
        private const val KEY_LAST_RESCHEDULED_AT = "last_rescheduled_at"
        private const val KEY_LAST_FIRED_AT = "last_fired_at"
        private const val KEY_LAST_FIRED_TITLE = "last_fired_title"
        private const val KEY_LAST_SCHEDULE_MODE = "last_schedule_mode"
        private const val KEY_NEXT_ALARM_TITLE = "next_alarm_title"
        private const val KEY_PENDING_SNOOZES = "pending_snoozes_json"
        private const val KEY_LAST_WATCHDOG_AT = "last_watchdog_at"
        private const val KEY_LAST_WATCHDOG_SOURCE = "last_watchdog_source"
        private const val KEY_LAST_EVENT_SUMMARY = "last_event_summary"
        private const val KEY_ALLOW_HARD_ALARMS = "allow_hard_alarms"
        private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L
    }
}
