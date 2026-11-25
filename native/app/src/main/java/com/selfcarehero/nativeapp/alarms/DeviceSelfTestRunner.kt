package com.selfcarehero.nativeapp.alarms

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.pm.PackageInfoCompat
import androidx.work.WorkManager
import com.selfcarehero.nativeapp.BuildConfig
import com.selfcarehero.nativeapp.MainActivity
import com.selfcarehero.nativeapp.R
import com.selfcarehero.nativeapp.data.AlarmInstanceEntity
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy
import com.selfcarehero.nativeapp.domain.AlarmInstanceRecord
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import com.selfcarehero.nativeapp.domain.AlarmInstanceStateMachine
import com.selfcarehero.nativeapp.domain.AlarmPresetWavSynthesizer
import com.selfcarehero.nativeapp.domain.BuiltInSoundPreset
import com.selfcarehero.nativeapp.domain.MediaValidationPolicy
import com.selfcarehero.nativeapp.domain.MediaValidationResult
import com.selfcarehero.nativeapp.domain.NativeBuildIdentity
import com.selfcarehero.nativeapp.domain.SelfTestAutoResult
import com.selfcarehero.nativeapp.domain.SelfTestDeviceInfoSnapshot
import com.selfcarehero.nativeapp.domain.SelfTestEngine
import com.selfcarehero.nativeapp.domain.SelfTestInspectorSnapshot
import com.selfcarehero.nativeapp.importexport.BackupSafManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class DeviceSelfTestRunner(
    context: Context
) {
    private val appContext = context.applicationContext
    private val repository = SanctuaryRepository(appContext)
    private val scheduler = NativeAlarmScheduler(appContext)
    private val directBootStore = DeviceProtectedAlarmStore(appContext)

    fun captureDeviceInfo(): SelfTestDeviceInfoSnapshot {
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.packageManager.getPackageInfo(
                    appContext.packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                appContext.packageManager.getPackageInfo(appContext.packageName, 0)
            }
        }.getOrNull()

        val resolvedVerName = pkgInfo?.versionName ?: BuildConfig.VERSION_NAME
        val resolvedVerCode = pkgInfo?.let { PackageInfoCompat.getLongVersionCode(it) } ?: BuildConfig.VERSION_CODE.toLong()
        val buildLine = NativeBuildIdentity.formatBuildInfoLine(
            appName = BuildConfig.APP_DISPLAY_NAME,
            buildKind = BuildConfig.BUILD_TYPE_LABEL,
            versionName = resolvedVerName,
            versionCode = resolvedVerCode,
            buildTimeUtc = BuildConfig.BUILD_TIME_UTC,
            sourceHash = BuildConfig.SOURCE_HASH
        )

        return SelfTestDeviceInfoSnapshot(
            versionName = resolvedVerName,
            versionCode = resolvedVerCode,
            androidRelease = Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT.toString(),
            sdkInt = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER ?: "unknown",
            model = Build.MODEL ?: "unknown",
            timeZoneId = TimeZone.getDefault().id ?: "unknown",
            localeTag = Locale.getDefault().toLanguageTag(),
            buildInfoLine = buildLine
        )
    }

    suspend fun runAllAutomaticChecks(
        onProgress: ((completedCount: Int, latestResult: SelfTestAutoResult) -> Unit)? = null
    ): List<SelfTestAutoResult> {
        val results = mutableListOf<SelfTestAutoResult>()
        suspend fun record(block: suspend () -> SelfTestAutoResult) {
            val res = block()
            results.add(res)
            onProgress?.invoke(results.size, res)
        }

        // 1. App & device info
        record { withContext(Dispatchers.IO) { checkAppAndDeviceInfo() } }
        // 2. Room Database
        record { withContext(Dispatchers.IO) { checkRoomDatabase() } }
        // 3. DataStore
        record { withContext(Dispatchers.IO) { checkDataStore() } }
        // 4. Encrypted backup round trip in memory
        record {
            withContext(Dispatchers.Default) {
                SelfTestEngine.runEncryptedBackupMemoryTest(System.currentTimeMillis())
            }
        }
        // 5. PIN hash & verify round trip (synthetic PIN only)
        record {
            withContext(Dispatchers.Default) {
                SelfTestEngine.runPinRoundTripTest(System.currentTimeMillis())
            }
        }
        // 6. Alarm time math on device
        record {
            withContext(Dispatchers.Default) {
                SelfTestEngine.runAlarmMathCasesOnDevice(System.currentTimeMillis())
            }
        }
        // 7. Real scheduling (+1h through real scheduler, Room & DirectBoot check, cancel in finally)
        record { withContext(Dispatchers.IO) { checkRealScheduling1Hour() } }
        // 8. Permissions & OS settings
        record { withContext(Dispatchers.IO) { checkPermissionsAndSettings() } }
        // 9. Watchdog WorkManager job
        record { withContext(Dispatchers.IO) { checkWatchdogWork() } }
        // 10. Receivers & Direct Boot flags
        record { withContext(Dispatchers.IO) { checkReceiversAndDirectBoot() } }
        // 11. Default alarm sound resolves & prepares
        record { withContext(Dispatchers.IO) { checkDefaultAlarmSound() } }
        // 12. Alarm event log writable
        record { withContext(Dispatchers.IO) { checkEventLogWritable() } }
        // 13. Free storage & file write probe
        record { withContext(Dispatchers.IO) { checkStorageAndFileProbe() } }

        return results
    }

    private fun checkAppAndDeviceInfo(): SelfTestAutoResult {
        return SelfTestEngine.evaluateAppDeviceInfo(
            info = captureDeviceInfo(),
            nowMs = System.currentTimeMillis()
        )
    }

    private suspend fun checkRoomDatabase(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val probeId = "__selftest_probe_row__"
        var writeOk = false
        var readMatched = false
        var deleteCleaned = false
        var errMsg: String? = null
        val schemaVersion = repository.db.openHelper.readableDatabase.version
        try {
            val entity = AlarmInstanceEntity(
                instanceId = probeId,
                sourceId = probeId,
                uniqueKey = probeId,
                sourceType = "test",
                title = "SelfTest DB Probe",
                message = "Temporary tagged probe row",
                state = AlarmInstanceState.DISMISSED.name,
                deliveryMode = "normal",
                plannedTriggerMs = now + 3_600_000L,
                snoozeUntilMs = null,
                snoozeMinutes = 5,
                soundPreset = "chime",
                customAudioUrl = null,
                vibrationPattern = "pulse",
                createdAtMs = now,
                updatedAtMs = now
            )
            repository.dao.upsertAlarmInstance(entity)
            writeOk = true
            val loaded = repository.dao.getAlarmInstanceByKeySync(probeId)
            readMatched = loaded != null && loaded.instanceId == probeId && loaded.plannedTriggerMs == now + 3_600_000L
        } catch (err: Throwable) {
            errMsg = err.message ?: err::class.java.simpleName
        } finally {
            runCatching {
                repository.dao.deleteAlarmInstanceById(probeId)
                deleteCleaned = repository.dao.getAlarmInstanceByKeySync(probeId) == null
            }.onFailure { cleanErr ->
                if (errMsg == null) errMsg = "cleanup_failed:${cleanErr.message}"
            }
        }
        return SelfTestEngine.evaluateDatabaseProbe(
            schemaVersion = schemaVersion,
            writeOk = writeOk,
            readMatched = readMatched,
            deleteCleaned = deleteCleaned,
            errorMessage = errMsg,
            nowMs = now
        )
    }

    private suspend fun checkDataStore(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        return try {
            val (matched, cleaned) = repository.settingsStore.probeWriteReadDelete("selftest_$now")
            SelfTestEngine.evaluateDataStoreProbe(
                writeReadMatched = matched,
                cleanedUp = cleaned,
                errorMessage = null,
                nowMs = now
            )
        } catch (err: Throwable) {
            SelfTestEngine.evaluateDataStoreProbe(
                writeReadMatched = false,
                cleanedUp = false,
                errorMessage = err.message ?: err::class.java.simpleName,
                nowMs = now
            )
        }
    }

    private suspend fun checkRealScheduling1Hour(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val probeKey = "__selftest_sched_1h"
        val triggerAt = now + 3_600_000L
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        var piCreated = false
        var nextClockMs: Long? = null
        var roomPresent = false
        var directBootPresent = false
        var cleanedUp = false
        var errorMsg: String? = null

        try {
            scheduler.scheduleSelfTestAlarm(
                uniqueKey = probeKey,
                title = "Self-Test 1h Schedule Probe",
                message = "Temporary 1-hour verification alarm (auto-cancelled immediately).",
                triggerAtEpochMs = triggerAt,
                hardMode = true,
                persistToRoomAndDirectBoot = true
            )
            piCreated = scheduler.hasTriggerPendingIntent(probeKey)
            nextClockMs = alarmManager.nextAlarmClock?.triggerTime
            roomPresent = repository.dao.getAlarmInstanceByKeySync(probeKey) != null
            directBootPresent = directBootStore.loadSnapshot().instances.any { it.uniqueKey == probeKey }
        } catch (err: Throwable) {
            errorMsg = err.message ?: err::class.java.simpleName
        } finally {
            runCatching {
                scheduler.cancelSelfTestAlarm(probeKey)
                val piGone = !scheduler.hasTriggerPendingIntent(probeKey)
                val roomGone = repository.dao.getAlarmInstanceByKeySync(probeKey) == null
                val dbGone = directBootStore.loadSnapshot().instances.none { it.uniqueKey == probeKey }
                cleanedUp = piGone && roomGone && dbGone
            }
        }

        return SelfTestEngine.evaluateRealSchedulingResult(
            canScheduleExact = canExact,
            pendingIntentCreated = piCreated,
            expectedTriggerMs = triggerAt,
            nextAlarmClockMs = nextClockMs,
            roomCopyPresent = roomPresent,
            directBootCopyPresent = directBootPresent,
            cleanedUp = cleanedUp,
            errorMessage = errorMsg,
            nowMs = now
        )
    }

    private fun checkPermissionsAndSettings(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val report = scheduler.getAlarmHealthReport()
        val signals = SelfTestEngine.PermissionAuditSignals(
            sdkInt = Build.VERSION.SDK_INT,
            exactAlarmGranted = report.permissions.exactAlarmGranted,
            notificationsGranted = report.permissions.notificationsGranted,
            systemNotificationsEnabled = report.notificationsEnabledInSystem,
            fullScreenIntentGranted = report.permissions.fullScreenIntentGranted,
            hardChannelUsable = report.hardChannelUsable,
            normalChannelUsable = report.normalChannelUsable,
            hardBypassDnd = report.hardChannelBypassDnd,
            ignoringBatteryOptimizations = report.permissions.ignoringBatteryOptimizations,
            backgroundRestricted = report.backgroundRestricted,
            alarmVolumeLevel = report.alarmVolumeLevel,
            alarmVolumeMax = report.alarmVolumeMax,
            dndActive = report.dndActive,
            powerSaveActive = report.powerSaveModeActive
        )
        return SelfTestEngine.evaluatePermissionsAndSettings(signals, now)
    }

    private fun checkWatchdogWork(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        return try {
            val infos = WorkManager.getInstance(appContext)
                .getWorkInfosForUniqueWork(AlarmWatchdogWorker.UNIQUE_WORK_NAME)
                .get(4, TimeUnit.SECONDS)
            SelfTestEngine.evaluateWatchdogWorkInfo(
                enqueuedStates = infos.map { it.state.name },
                errorMessage = null,
                nowMs = now
            )
        } catch (err: Throwable) {
            SelfTestEngine.evaluateWatchdogWorkInfo(
                enqueuedStates = emptyList(),
                errorMessage = err.message ?: err::class.java.simpleName,
                nowMs = now
            )
        }
    }

    private fun checkReceiversAndDirectBoot(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        return try {
            val pm = appContext.packageManager
            val flags = PackageManager.MATCH_DIRECT_BOOT_AWARE or
                PackageManager.MATCH_DIRECT_BOOT_UNAWARE or
                PackageManager.MATCH_DISABLED_COMPONENTS
            val pkg = appContext.packageName
            val bootClass = BootReceiver::class.java.name

            fun hasBootReceiverForAction(action: String): Boolean {
                val queryIntent = Intent(action).setPackage(pkg)
                val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryBroadcastReceivers(queryIntent, PackageManager.ResolveInfoFlags.of(flags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryBroadcastReceivers(queryIntent, flags)
                }
                return resolved.any { it.activityInfo?.name == bootClass && it.activityInfo?.enabled == true }
            }

            fun isDirectBootAwareReceiver(cls: Class<*>): Boolean {
                val cn = ComponentName(pkg, cls.name)
                val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getReceiverInfo(cn, PackageManager.ComponentInfoFlags.of(flags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getReceiverInfo(cn, flags)
                }
                return info.enabled && info.directBootAware
            }

            fun isDirectBootAwareService(cls: Class<*>): Boolean {
                val cn = ComponentName(pkg, cls.name)
                val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getServiceInfo(cn, PackageManager.ComponentInfoFlags.of(flags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getServiceInfo(cn, flags)
                }
                return info.enabled && info.directBootAware
            }

            fun isDirectBootAwareActivity(cls: Class<*>): Boolean {
                val cn = ComponentName(pkg, cls.name)
                val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getActivityInfo(cn, PackageManager.ComponentInfoFlags.of(flags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getActivityInfo(cn, flags)
                }
                return info.enabled && info.directBootAware
            }

            val signals = SelfTestEngine.ReceiverManifestSignals(
                hasBootCompleted = hasBootReceiverForAction(Intent.ACTION_BOOT_COMPLETED),
                hasLockedBootCompleted = hasBootReceiverForAction(Intent.ACTION_LOCKED_BOOT_COMPLETED),
                hasTimeSet = hasBootReceiverForAction(Intent.ACTION_TIME_CHANGED),
                hasTimezoneChanged = hasBootReceiverForAction(Intent.ACTION_TIMEZONE_CHANGED),
                hasPackageReplaced = hasBootReceiverForAction(Intent.ACTION_MY_PACKAGE_REPLACED),
                bootReceiverDirectBootAware = isDirectBootAwareReceiver(BootReceiver::class.java),
                alarmReceiverDirectBootAware = isDirectBootAwareReceiver(AlarmReceiver::class.java),
                ringingServiceDirectBootAware = isDirectBootAwareService(AlarmRingingService::class.java),
                hardActivityDirectBootAware = isDirectBootAwareActivity(HardAlarmActivity::class.java)
            )
            SelfTestEngine.evaluateReceiversAndDirectBoot(signals, null, now)
        } catch (err: Throwable) {
            SelfTestEngine.evaluateReceiversAndDirectBoot(null, err.message ?: err::class.java.simpleName, now)
        }
    }

    private fun checkDefaultAlarmSound(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        if (uri == null) {
            return SelfTestEngine.evaluateDefaultAlarmSound(
                resolvedUriString = null,
                mediaPlayerPrepared = false,
                durationMs = 0,
                errorMessage = "No default alarm URI",
                nowMs = now
            )
        }
        var player: MediaPlayer? = null
        var prepared = false
        var duration = 0
        var errMsg: String? = null
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(appContext, uri)
                prepare()
                duration = runCatching { this.duration }.getOrDefault(0)
            }
            prepared = true
        } catch (err: Throwable) {
            errMsg = err.message ?: err::class.java.simpleName
        } finally {
            runCatching { player?.release() }
        }
        return SelfTestEngine.evaluateDefaultAlarmSound(
            resolvedUriString = uri.toString(),
            mediaPlayerPrepared = prepared,
            durationMs = duration,
            errorMessage = errMsg,
            nowMs = now
        )
    }

    private suspend fun checkEventLogWritable(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val probeAlarmId = "__selftest_log_probe"
        var rwOk = false
        var cleanedUp = false
        var totalRows = 0
        var errMsg: String? = null
        try {
            repository.recordAlarmEvent(
                alarmId = probeAlarmId,
                eventType = AlarmEventDiagnosticPolicy.EVENT_SCHEDULED,
                detail = "selftest_probe",
                timestampMs = now
            )
            val rows = repository.dao.getLatestAlarmEventsSync(limit = 30)
            rwOk = rows.any { it.alarmId == probeAlarmId && it.timestampMs == now }
        } catch (err: Throwable) {
            errMsg = err.message ?: err::class.java.simpleName
        } finally {
            runCatching {
                repository.dao.deleteAlarmEventsByAlarmId(probeAlarmId)
                cleanedUp = repository.dao.getLatestAlarmEventsSync(limit = 30).none { it.alarmId == probeAlarmId }
                totalRows = repository.dao.getAlarmEventsCountSync()
            }.onFailure { cErr ->
                if (errMsg == null) errMsg = cErr.message
            }
        }
        return SelfTestEngine.evaluateAlarmEventLogProbe(
            writeAndReadOk = rwOk,
            totalRowsAfterCleanup = totalRows,
            cleanedUp = cleanedUp,
            errorMessage = errMsg,
            nowMs = now
        )
    }

    private fun checkStorageAndFileProbe(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val probeFile = File(appContext.filesDir, "__selftest_io_probe.tmp")
        var freeBytes: Long? = null
        var roundTripOk = false
        var cleaned = false
        var errMsg: String? = null
        try {
            freeBytes = appContext.filesDir.usableSpace
            val payload = ByteArray(1024) { idx -> ((idx * 31 + 7) and 0xFF).toByte() }
            probeFile.writeBytes(payload)
            val readBack = probeFile.readBytes()
            roundTripOk = payload.contentEquals(readBack)
        } catch (err: Throwable) {
            errMsg = err.message ?: err::class.java.simpleName
        } finally {
            cleaned = if (probeFile.exists()) probeFile.delete() else true
        }
        return SelfTestEngine.evaluateStorageAndFileProbe(
            freeBytes = freeBytes,
            fileRoundTripOk = roundTripOk,
            cleanedUp = cleaned,
            errorMessage = errMsg,
            nowMs = now
        )
    }

    fun playSelfTestVibration(): Pair<Boolean, String> {
        return try {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (!vib.hasVibrator()) {
                false to "No vibrator hardware reported by Android on this device."
            } else {
                val timings = longArrayOf(0L, 400L, 180L, 400L, 180L, 600L)
                val effect = VibrationEffect.createWaveform(timings, -1)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_ALARM)
                        .build()
                    vib.vibrate(effect, attrs)
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(
                        effect,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
                true to "2-second alarm vibration pulse triggered."
            }
        } catch (err: Throwable) {
            false to "Vibration error: ${err.message ?: err::class.java.simpleName}"
        }
    }

    fun postSelfTestReminderNotification(): Pair<Boolean, String> {
        AlarmChannelManager.recreateDeletedChannelsIfNeeded(appContext)
        AlarmChannelManager.ensureChannels(appContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false to "POST_NOTIFICATIONS denied — grant Notifications first."
        }
        val openPi = PendingIntent.getActivity(
            appContext,
            991_005,
            Intent(appContext, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, "settings")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(appContext, AlarmChannelManager.CHANNEL_NORMAL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_sanctuary)
            .setContentTitle("Self-Test Reminder Notification")
            .setContentText("Reminder notification channel works cleanly.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return runCatching {
            nm.notify(991_005, notif)
            true to "Reminder notification posted on Normal Reminders channel."
        }.getOrElse { err ->
            false to "Notification notify failed: ${err.message ?: err::class.java.simpleName}"
        }
    }

    suspend fun inspectLiveScheduleState(): SelfTestInspectorSnapshot = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nextClockMs = runCatching { alarmManager.nextAlarmClock?.triggerTime }.getOrNull()
        val watchdogStates = runCatching {
            WorkManager.getInstance(appContext)
                .getWorkInfosForUniqueWork(AlarmWatchdogWorker.UNIQUE_WORK_NAME)
                .get(3, TimeUnit.SECONDS)
                .map { it.state.name }
        }.getOrElse { listOf("ERR:${it::class.java.simpleName}") }

        val activeInstances = runCatching {
            repository.dao.getActiveAlarmInstancesSync().map { row ->
                val safeKey = AlarmEventDiagnosticPolicy.sanitizeAlarmId(row.uniqueKey)
                val targetMs = row.snoozeUntilMs ?: row.plannedTriggerMs
                "$safeKey [${row.state} / ${row.deliveryMode}] @ $targetMs"
            }
        }.getOrDefault(emptyList())

        val directBootSnap = runCatching { directBootStore.loadSnapshot() }.getOrNull()
        val directBootKeys = directBootSnap?.instances?.map {
            AlarmEventDiagnosticPolicy.sanitizeAlarmId(it.uniqueKey)
        }.orEmpty()
        val pendingSnoozeCount = runCatching { scheduler.getPendingSnoozes(nowMs).size }.getOrDefault(0)
        val recentEvents = runCatching {
            repository.dao.getLatestAlarmEventsSync(limit = 100).map {
                AlarmEventDiagnosticPolicy.DiagnosticEventRow(it.timestampMs, it.alarmId, it.eventType, it.detail)
            }
        }.getOrDefault(emptyList())

        SelfTestInspectorSnapshot(
            capturedAtMs = nowMs,
            nextSystemAlarmClockMs = nextClockMs,
            watchdogStates = watchdogStates,
            activeRoomInstances = activeInstances,
            directBootInstanceCount = directBootKeys.size,
            directBootKeys = directBootKeys,
            pendingSnoozeCount = pendingSnoozeCount,
            recentDriftSummary = SelfTestEngine.summarizeRecentTriggerDrift(recentEvents)
        )
    }

    fun probeSoundPresetAndMissingFallback(): Pair<Boolean, String> {
        return try {
            val testedPresets = BuiltInSoundPreset.entries.filter { it != BuiltInSoundPreset.SYSTEM_DEFAULT }
            var wavOkCount = 0
            testedPresets.forEach { preset ->
                val wavBytes = AlarmPresetWavSynthesizer.synthesizeWav(preset)
                val tmp = File(appContext.cacheDir, "__selftest_preset_${preset.key}.wav")
                try {
                    tmp.writeBytes(wavBytes)
                    val mp = MediaPlayer()
                    try {
                        mp.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        mp.setDataSource(tmp.absolutePath)
                        mp.prepare()
                        if (mp.duration > 0) wavOkCount++
                    } finally {
                        runCatching { mp.release() }
                    }
                } finally {
                    runCatching { tmp.delete() }
                }
            }

            val missingReadable = BackupSafManager.isMediaFileReadable("/nonexistent/__selftest_missing_audio.mp3")
            val invalidMime = MediaValidationPolicy.validateAudioDescriptor("text/plain", "corrupt.txt", 128L)
            val fallbackGuarded = !missingReadable && invalidMime is MediaValidationResult.Invalid

            val ok = wavOkCount == testedPresets.size && fallbackGuarded
            val summary = if (ok) {
                "PASS: $wavOkCount/${testedPresets.size} WAV presets prepared on USAGE_ALARM; missing file & invalid MIME cleanly rejected."
            } else {
                "FAIL: presetsPrepared=$wavOkCount/${testedPresets.size}, fallbackGuarded=$fallbackGuarded."
            }
            ok to summary
        } catch (err: Throwable) {
            false to "Sound & fallback probe failed: ${err.message ?: err::class.java.simpleName}"
        }
    }

    fun probeSameMinuteCollision(): Pair<Boolean, String> {
        return try {
            val nowMs = System.currentTimeMillis()
            val candidateA = AlarmInstanceRecord(
                instanceId = "__selftest_coll_normal",
                sourceId = "__selftest_coll_normal",
                uniqueKey = "__selftest_coll_normal",
                sourceType = "test",
                title = "Normal Candidate",
                message = "Lower priority",
                state = AlarmInstanceState.SCHEDULED,
                deliveryMode = "normal",
                plannedTriggerMs = nowMs,
                snoozeUntilMs = null,
                snoozeMinutes = 5,
                soundPreset = "chime",
                customAudioUrl = null,
                vibrationPattern = "pulse",
                createdAtMs = nowMs - 2_000L,
                updatedAtMs = nowMs
            )
            val candidateB = candidateA.copy(
                instanceId = "__selftest_coll_hard",
                sourceId = "__selftest_coll_hard",
                uniqueKey = "__selftest_coll_hard",
                title = "Hard Candidate",
                deliveryMode = "hard",
                createdAtMs = nowMs - 1_000L
            )
            val resolution = AlarmInstanceStateMachine.resolveSameMinuteCollision(
                candidates = listOf(candidateA, candidateB),
                activeRinging = emptyList(),
                nowMs = nowMs
            )
            val ok = resolution != null &&
                resolution.winner.uniqueKey == "__selftest_coll_hard" &&
                resolution.winner.state == AlarmInstanceState.RINGING &&
                resolution.superseded.size == 1 &&
                resolution.superseded.first().uniqueKey == "__selftest_coll_normal" &&
                resolution.superseded.first().state == AlarmInstanceState.MISSED
            val msg = if (ok) {
                "PASS: Same-minute collision deterministically picked Hard winner (${resolution?.winner?.uniqueKey}) and marked Normal superseded as MISSED."
            } else {
                "FAIL: Collision resolution mismatch (winner=${resolution?.winner?.uniqueKey}, superseded=${resolution?.superseded?.size})."
            }
            ok to msg
        } catch (err: Throwable) {
            false to "Collision probe error: ${err.message ?: err::class.java.simpleName}"
        }
    }

    fun launchLockscreenVisualPreview(): Pair<Boolean, String> {
        return runCatching {
            val intent = Intent(appContext, HardAlarmActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(AlarmReceiver.EXTRA_UNIQUE_KEY, "__selftest_fsi_preview")
                putExtra(AlarmReceiver.EXTRA_SOURCE_ID, "__selftest_fsi_preview")
                putExtra(AlarmReceiver.EXTRA_SOURCE_TYPE, "test")
                putExtra(AlarmReceiver.EXTRA_TITLE, "Lockscreen Alarm Visual Preview")
                putExtra(AlarmReceiver.EXTRA_MESSAGE, "Verifies full-screen layout, contrast, and friction controls with audio safely muted.")
                putExtra(AlarmReceiver.EXTRA_DELIVERY_MODE, "hard")
                putExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, 5)
                putExtra(AlarmReceiver.EXTRA_PREVIEW_ONLY, true)
            }
            appContext.startActivity(intent)
            true to "Muted lockscreen visual preview launched."
        }.getOrElse { err ->
            false to "Unable to launch preview: ${err.message ?: err::class.java.simpleName}"
        }
    }
}
