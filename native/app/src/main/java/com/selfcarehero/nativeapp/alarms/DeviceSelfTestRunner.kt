package com.selfcarehero.nativeapp.alarms

import android.Manifest
import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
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
import android.content.pm.ApplicationInfo
import android.content.pm.ServiceInfo
import androidx.core.util.AtomicFile
import com.selfcarehero.nativeapp.data.AndroidKeystoreJournalCipher
import com.selfcarehero.nativeapp.data.AlarmEventEntity
import com.selfcarehero.nativeapp.data.AlarmInstanceEntity
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.data.toDomainRecord
import com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy
import com.selfcarehero.nativeapp.domain.AlarmInstanceRecord
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import com.selfcarehero.nativeapp.domain.AlarmInstanceStateMachine
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.AlarmPermissionPolicy
import com.selfcarehero.nativeapp.domain.AlarmPresetWavSynthesizer
import com.selfcarehero.nativeapp.domain.AlarmWatchdogPolicy
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.BuiltInSoundPreset
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FeatureCoverageResult
import com.selfcarehero.nativeapp.domain.FeatureTestRegistryEngine
import com.selfcarehero.nativeapp.domain.MediaValidationPolicy
import com.selfcarehero.nativeapp.domain.MediaValidationResult
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.NativeBuildIdentity
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import com.selfcarehero.nativeapp.domain.SelfTestAutoResult
import com.selfcarehero.nativeapp.domain.SelfTestDeviceInfoSnapshot
import com.selfcarehero.nativeapp.domain.SelfTestEngine
import com.selfcarehero.nativeapp.domain.SelfTestFixAction
import com.selfcarehero.nativeapp.domain.SelfTestInspectorSnapshot
import com.selfcarehero.nativeapp.domain.SelfTestStatus
import com.selfcarehero.nativeapp.importexport.BackupSafManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.encodeToString
import java.io.File
import java.time.ZoneOffset
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class DeviceSelfTestRunner(
    context: Context,
    private val customRepository: SanctuaryRepository? = null
) {
    private val appContext = context.applicationContext
    private val repository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        customRepository ?: SanctuaryRepository(appContext)
    }
    private val scheduler by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        NativeAlarmScheduler(appContext)
    }
    private val directBootStore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DeviceProtectedAlarmStore(appContext)
    }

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

        record { withContext(Dispatchers.IO) { checkAppAndDeviceInfo() } }
        record { withContext(Dispatchers.IO) { checkRoomDatabase() } }
        record { withContext(Dispatchers.IO) { checkDataStore() } }
        record {
            withContext(Dispatchers.Default) {
                val now = System.currentTimeMillis()
                val backupRes = SelfTestEngine.runEncryptedBackupMemoryTest(now)
                val (ksOk, ksDetail) = AndroidKeystoreJournalCipher.default().verifyRoundTripWithTamperCheck()
                if (backupRes.status == SelfTestStatus.PASS && ksOk) {
                    backupRes.copy(reason = "${backupRes.reason} Keystore: $ksDetail.")
                } else if (backupRes.status == SelfTestStatus.PASS) {
                    backupRes.copy(
                        status = SelfTestStatus.NEEDS_ATTENTION,
                        reason = "${backupRes.reason} Keystore check: $ksDetail."
                    )
                } else {
                    backupRes.copy(reason = "${backupRes.reason} Keystore: $ksDetail.")
                }
            }
        }
        record {
            withContext(Dispatchers.Default) {
                SelfTestEngine.runPinRoundTripTest(System.currentTimeMillis())
            }
        }
        record {
            withContext(Dispatchers.Default) {
                SelfTestEngine.runAlarmMathCasesOnDevice(System.currentTimeMillis())
            }
        }
        record { withContext(Dispatchers.IO) { checkRealScheduling1Hour() } }
        record { withContext(Dispatchers.IO) { checkPermissionsAndSettings() } }
        record { withContext(Dispatchers.IO) { checkWatchdogWork() } }
        record { withContext(Dispatchers.IO) { checkReceiversAndDirectBoot() } }
        record { withContext(Dispatchers.IO) { checkDefaultAlarmSound() } }
        record { withContext(Dispatchers.IO) { checkEventLogWritable() } }
        record { withContext(Dispatchers.IO) { checkStorageAndFileProbe() } }

        return results
    }

    suspend fun runAllDeepAlarmTests(
        onProgress: ((completedCount: Int, latestResult: SelfTestAutoResult) -> Unit)? = null
    ): List<SelfTestAutoResult> {
        val results = mutableListOf<SelfTestAutoResult>()
        suspend fun record(
            id: String,
            number: Int,
            title: String,
            block: suspend () -> SelfTestAutoResult
        ) {
            val res = try {
                withTimeout(10_000L) {
                    withContext(Dispatchers.IO) { block() }
                }
            } catch (t: Throwable) {
                SelfTestAutoResult(
                    id = id,
                    number = number,
                    title = title,
                    status = SelfTestStatus.FAIL,
                    reason = "Exception/timeout: ${t.message ?: t::class.java.simpleName}",
                    checkedAtMs = System.currentTimeMillis()
                )
            }
            results.add(res)
            onProgress?.invoke(results.size, res)
        }

        // AD1: 1h AlarmClock schedule & cancel
        record(SelfTestEngine.CHECK_AD01, 1, "AD1: Real 1h AlarmClock schedule & cancel") {
            val base = checkRealScheduling1Hour()
            base.copy(id = SelfTestEngine.CHECK_AD01, number = 1, title = "AD1: Real 1h AlarmClock schedule & cancel")
        }
        // AD2: Room alarm_instances state machine transitions & invalid rejection
        record(SelfTestEngine.CHECK_AD02, 2, "AD2: Room alarm_instances state machine & invalid guard") {
            runAd02InstanceStateMachineProbe()
        }
        // AD3: Device-protected store round trip & corrupt JSON recovery
        record(SelfTestEngine.CHECK_AD03, 3, "AD3: Device-protected store round trip & corrupt JSON recovery") {
            runAd03DirectBootStoreProbe()
        }
        // AD4: PackageManager receivers (9 actions), FGS type, exported=false & directBootAware
        record(SelfTestEngine.CHECK_AD04, 4, "AD4: PackageManager receivers (9 actions), FGS & Direct Boot") {
            val base = checkReceiversAndDirectBoot()
            base.copy(id = SelfTestEngine.CHECK_AD04, number = 4, title = "AD4: PackageManager receivers (9 actions), FGS & Direct Boot")
        }
        // AD5: Boot simulation with fixed clock
        record(SelfTestEngine.CHECK_AD05, 5, "AD5: Boot reschedule simulation with fixed clock") {
            runAd05BootSimulation()
        }
        // AD6: Watchdog repair of missing AlarmManager trigger
        record(SelfTestEngine.CHECK_AD06, 6, "AD6: Watchdog repair of missing AlarmManager trigger") {
            runAd06WatchdogRepairProbe()
        }
        // AD7: Extended time math
        record(SelfTestEngine.CHECK_AD07, 7, "AD7: Extended time math (DST, TZ, leap, month-end, interval, per-day)") {
            SelfTestEngine.runExtendedAlarmMathCasesOnDevice(System.currentTimeMillis())
        }
        // AD8: Missed detection & single tagged notification
        record(SelfTestEngine.CHECK_AD08, 8, "AD8: Missed-alarm overdue detection & single tagged notice") {
            runAd08MissedDetectionProbe()
        }
        // AD9: Notification channels health & recreate
        record(SelfTestEngine.CHECK_AD09, 9, "AD9: Notification channels importance, sound & test channel recreate") {
            runAd09ChannelHealthProbe()
        }
        // AD10: Live Permission Policy & values
        record(SelfTestEngine.CHECK_AD10, 10, "AD10: Live permission policy & values snapshot") {
            val base = checkPermissionsAndSettings()
            val report = scheduler.getAlarmHealthReport()
            val liveValues = "exact=${report.permissions.exactAlarmGranted}, notif=${report.permissions.notificationsGranted}/${report.notificationsEnabledInSystem}, fsi=${report.permissions.fullScreenIntentGranted}, battExempt=${report.permissions.ignoringBatteryOptimizations}, dnd=${report.dndActive}, vol=${report.alarmVolumeLevel}/${report.alarmVolumeMax}"
            base.copy(
                id = SelfTestEngine.CHECK_AD10,
                number = 10,
                title = "AD10: Live permission policy & values snapshot",
                reason = "${base.reason} [$liveValues]"
            )
        }
        // AD11: Audio focus, USAGE_ALARM stream, volume > 0 & BT/wired route check
        record(SelfTestEngine.CHECK_AD11, 11, "AD11: Audio focus, USAGE_ALARM stream, volume > 0 & BT/wired check") {
            runAd11AudioFocusAndRouteProbe()
        }
        // AD12: Vibrator hardware & pattern support
        record(SelfTestEngine.CHECK_AD12, 12, "AD12: Vibrator hardware & waveform pattern check") {
            runAd12VibratorCapabilityProbe()
        }
        // AD13: FSI + KeyguardManager state
        record(SelfTestEngine.CHECK_AD13, 13, "AD13: Full-screen intent permission & KeyguardManager state") {
            runAd13FsiAndKeyguardProbe()
        }
        // AD14: Silent foreground service test
        record(SelfTestEngine.CHECK_AD14, 14, "AD14: Silent foreground service test (mediaPlayback, 1s)") {
            runAd14SilentFgsProbe()
        }
        // AD15: WakeLock acquire & release in finally
        record(SelfTestEngine.CHECK_AD15, 15, "AD15: PARTIAL_WAKE_LOCK timed acquire & clean release") {
            runAd15WakeLockProbe()
        }
        // AD16: Snooze persistence survives repository reopen
        record(SelfTestEngine.CHECK_AD16, 16, "AD16: Snooze persistence survives repository re-open") {
            runAd16SnoozePersistenceProbe()
        }
        // AD17: Same-minute collision
        record(SelfTestEngine.CHECK_AD17, 17, "AD17: Same-minute alarm collision deterministic priority") {
            val (ok, msg) = probeSameMinuteCollision()
            SelfTestAutoResult(
                id = SelfTestEngine.CHECK_AD17,
                number = 17,
                title = "AD17: Same-minute alarm collision deterministic priority",
                status = if (ok) SelfTestStatus.PASS else SelfTestStatus.FAIL,
                reason = msg,
                checkedAtMs = System.currentTimeMillis()
            )
        }
        // AD18: Event log & retention cap
        record(SelfTestEngine.CHECK_AD18, 18, "AD18: Alarm event log writes & 2000-row retention cap") {
            runAd18EventLogAndRetentionProbe()
        }
        // AD19: Battery optimization, standby bucket & Doze
        record(SelfTestEngine.CHECK_AD19, 19, "AD19: Battery optimization, standby bucket & Doze state") {
            runAd19BatteryStandbyDozeProbe()
        }
        // AD20: Post-restore reschedule routine
        record(SelfTestEngine.CHECK_AD20, 20, "AD20: Post-restore reschedule routine rebuilds empty schedule") {
            runAd20RestoreSimulationProbe()
        }

        return results
    }

    suspend fun runFeatureRegistryChecks(): List<FeatureCoverageResult> = withContext(Dispatchers.IO) {
        val testDbName = "__selftest_features_ns.db"
        val testDb = AppDatabase.openTestNamespace(appContext, testDbName)
        val isolatedRepo = SanctuaryRepository(appContext, customDb = testDb)
        val nowMs = System.currentTimeMillis()
        try {
            withTimeout(20_000L) {
                FeatureTestRegistryEngine.executeAllFeatureChecks(
                    nowMs = nowMs,
                    cryptoIterations = 10_000,
                    roundTripHook = { sampleState ->
                        isolatedRepo.persistFullState(sampleState, nowMs = nowMs)
                        val repoState = isolatedRepo.getCurrentAppStateSync()
                        val exportedJson = SanctuaryJson.encodeToString(
                            BackupEngine.createExportPayload(repoState, nowMs = nowMs)
                        )
                        val validated = BackupEngine.validateAndPrepareImport(exportedJson)
                        require(validated.valid && validated.parsedState != null) {
                            "Backup validation failed in repo hook: ${validated.error}"
                        }
                        validated.parsedState
                    }
                )
            }
        } finally {
            deleteTestDatabaseCleanly(testDb, testDbName)
        }
    }

    private fun deleteTestDatabaseCleanly(testDb: AppDatabase, dbName: String) {
        runCatching { testDb.openHelper.close() }
        runCatching { testDb.close() }
        if (!dbName.startsWith("__selftest_") || dbName == "selfcare_hero_sanctuary.db") {
            return
        }
        runCatching { appContext.deleteDatabase(dbName) }
        runCatching {
            val dbFile = appContext.getDatabasePath(dbName)
            File("${dbFile.absolutePath}-wal").delete()
            File("${dbFile.absolutePath}-shm").delete()
        }
    }

    private suspend fun runAd02InstanceStateMachineProbe(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val key = "__selftest_ad2_sm"
        val testDbName = "__selftest_ad2_sm.db"
        val testDb = AppDatabase.openTestNamespace(appContext, testDbName)
        var lifecycleOk = false
        var missedOk = false
        var invalidRejected = false
        var errMsg: String? = null
        try {
            val dao = testDb.sanctuaryDao()
            val inst = ScheduledAlarmInstance(
                uniqueKey = key,
                sourceId = key,
                sourceType = "test",
                requestCode = 991_002,
                title = "AD2 State Probe",
                message = "Probe",
                triggerAtEpochMs = now + 60_000L,
                deliveryMode = "hard"
            )
            val s0 = AlarmInstanceStateMachine.createScheduled(inst, now)
            val s1 = AlarmInstanceStateMachine.transitionToRinging(s0, now + 10L)
            val s2 = AlarmInstanceStateMachine.transitionToSnoozed(s1, 5, now + 20L)
            val s3 = AlarmInstanceStateMachine.transitionToRinging(s2, now + 30L)
            val s4 = AlarmInstanceStateMachine.transitionToDismissed(s3, now + 40L)

            val ent = AlarmInstanceEntity(
                instanceId = s4.instanceId,
                sourceId = s4.sourceId,
                uniqueKey = s4.uniqueKey,
                sourceType = s4.sourceType,
                title = s4.title,
                message = s4.message,
                state = s4.state.name,
                deliveryMode = s4.deliveryMode,
                plannedTriggerMs = s4.plannedTriggerMs,
                snoozeUntilMs = s4.snoozeUntilMs,
                snoozeMinutes = s4.snoozeMinutes,
                soundPreset = s4.soundPreset,
                customAudioUrl = s4.customAudioUrl,
                vibrationPattern = s4.vibrationPattern,
                createdAtMs = s4.createdAtMs,
                updatedAtMs = s4.updatedAtMs
            )
            dao.upsertAlarmInstance(ent)
            val loaded = dao.getAlarmInstanceByKeySync(key)
            lifecycleOk = s0.state == AlarmInstanceState.SCHEDULED &&
                s1.state == AlarmInstanceState.RINGING &&
                s2.state == AlarmInstanceState.SNOOZED &&
                s3.state == AlarmInstanceState.RINGING &&
                loaded?.state == AlarmInstanceState.DISMISSED.name

            val missed = AlarmInstanceStateMachine.transitionToMissed(s1, now + 50L)
            missedOk = missed.state == AlarmInstanceState.MISSED
            invalidRejected = !AlarmInstanceStateMachine.isValidTransition(AlarmInstanceState.DISMISSED, AlarmInstanceState.MISSED) &&
                !AlarmInstanceStateMachine.isValidTransition(AlarmInstanceState.DISMISSED, AlarmInstanceState.SNOOZED)
        } catch (t: Throwable) {
            errMsg = t.message ?: t::class.java.simpleName
        } finally {
            deleteTestDatabaseCleanly(testDb, testDbName)
        }
        val ok = errMsg == null && lifecycleOk && missedOk && invalidRejected
        return SelfTestAutoResult(
            id = SelfTestEngine.CHECK_AD02,
            number = 2,
            title = "AD2: Room alarm_instances state machine & invalid guard",
            status = if (ok) SelfTestStatus.PASS else SelfTestStatus.FAIL,
            reason = errMsg ?: if (ok) {
                "Verified SCHEDULED->RINGING->SNOOZED->RINGING->DISMISSED, RINGING->MISSED & invalid guards in isolated Room DB."
            } else {
                "State check failed (lifecycle=$lifecycleOk, missed=$missedOk, invalidRej=$invalidRejected)."
            },
            checkedAtMs = now
        )
    }

    private fun runAd03DirectBootStoreProbe(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val deDir = appContext.createDeviceProtectedStorageContext().noBackupFilesDir
        val storeFile = File(deDir, "__selftest_ad3_store.json")
        val eventsFile = File(deDir, "__selftest_ad3_events.json")
        return try {
            val probeStore = DeviceProtectedAlarmStore(storeFile, eventsFile)
            val inst = ScheduledAlarmInstance(
                uniqueKey = "__selftest_ad3",
                sourceId = "__selftest_ad3",
                sourceType = "test",
                requestCode = 991_003,
                title = "AD3 Store",
                message = "Probe",
                triggerAtEpochMs = now + 300_000L,
                deliveryMode = "hard"
            )
            val overdueCatchup = inst.copy(
                uniqueKey = "__selftest_ad3_overdue",
                sourceId = "__selftest_ad3_overdue",
                triggerAtEpochMs = now - 5 * 60_000L
            )
            probeStore.savePlan(listOf(inst, overdueCatchup), now)
            val loaded = probeStore.loadSnapshot()
            val roundTripOk = loaded.instances.any { it.uniqueKey == "__selftest_ad3" && it.triggerAtEpochMs == inst.triggerAtEpochMs } &&
                loaded.instances.any { it.uniqueKey == "__selftest_ad3_overdue" }

            // Verify non-destructive event peek & selective clear
            probeStore.appendEvent("ev_probe", AlarmEventDiagnosticPolicy.EVENT_RESCHEDULED, "d1", now)
            val peeked = probeStore.peekEvents()
            probeStore.appendEvent("ev_probe_2", AlarmEventDiagnosticPolicy.EVENT_FIRED, "d2", now + 1L)
            probeStore.clearEventsMatching(peeked)
            val remaining = probeStore.peekEvents()
            val queueOk = peeked.size == 1 && remaining.size == 1 && remaining.first().alarmId == "ev_probe_2"

            storeFile.writeText("{corrupt_json_not_valid!!!")
            val corruptResult = probeStore.loadSnapshotResult()
            val corruptHandled = corruptResult is DirectBootLoadResult.Corrupt ||
                (corruptResult is DirectBootLoadResult.Loaded && corruptResult.recoveredFromBackup)

            val ok = roundTripOk && queueOk && corruptHandled
            SelfTestAutoResult(
                id = SelfTestEngine.CHECK_AD03,
                number = 3,
                title = "AD3: Device-protected store round trip & corrupt JSON recovery",
                status = if (ok) SelfTestStatus.PASS else SelfTestStatus.FAIL,
                reason = if (ok) {
                    "Real DE noBackupFilesDir AtomicFile round-trip, 15m missed-grace retention, event peek/clear & corrupt-JSON fallback verified."
                } else {
                    "Failed (roundTrip=$roundTripOk, queueOk=$queueOk, corruptHandled=$corruptHandled)."
                },
                checkedAtMs = now
            )
        } finally {
            runCatching { storeFile.delete() }
            runCatching { File(deDir, "${storeFile.name}.bak").delete() }
            runCatching { eventsFile.delete() }
            runCatching { File(deDir, "${eventsFile.name}.bak").delete() }
        }
    }

    private fun runAd05BootSimulation(): SelfTestAutoResult {
        val fixedNow = 1_763_550_000_000L // fixed UTC timestamp for deterministic simulation
        val alarm = MultiDayAlarm(
            id = "__selftest_ad5",
            label = "Boot Sim Alarm",
            times = listOf("09:00", "21:00"),
            intervalDays = 1,
            startDate = DateTimeUtils.formatEpochToLocalDate(fixedNow, ZoneOffset.UTC),
            enabled = true,
            deliveryMode = "hard"
        )
        val alert = AlertItem(
            id = "__selftest_ad5_rm",
            n = "Boot Sim Alert",
            tm = "18:00",
            active = true,
            deliveryMode = "normal"
        )
        val plan = AlarmNextTriggerCalculator.buildReschedulePlan(
            multiDayAlarms = listOf(alarm),
            alerts = listOf(alert),
            nowEpochMs = fixedNow,
            zoneId = ZoneOffset.UTC
        )
        val snapshot = DirectBootAlarmCodec.buildSnapshot(plan, fixedNow)
        val bootRescheduled = DirectBootAlarmCodec.upcomingForReschedule(snapshot, fixedNow + 1_000L)
        val ok = plan.size == 2 &&
            bootRescheduled.any { it.sourceId == "__selftest_ad5" } &&
            bootRescheduled.any { it.sourceId == "__selftest_ad5_rm" } &&
            bootRescheduled.all { it.triggerAtEpochMs > fixedNow }
        return SelfTestAutoResult(
            id = SelfTestEngine.CHECK_AD05,
            number = 5,
            title = "AD5: Boot reschedule simulation with fixed clock",
            status = if (ok) SelfTestStatus.PASS else SelfTestStatus.FAIL,
            reason = if (ok) {
                "Fixed-clock boot simulation rescheduled ${bootRescheduled.size}/2 enabled alarms with future triggers."
            } else {
                "Boot simulation mismatch (plan=${plan.size}, rescheduled=${bootRescheduled.size})."
            },
            checkedAtMs = System.currentTimeMillis()
        )
    }

    private suspend fun runAd06WatchdogRepairProbe(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val key = "__selftest_ad6_watchdog"
        val triggerAt = now + 3_600_000L
        var errorMsg: String? = null
        var cancelledInOs = false
        var watchdogCaughtGap = false
        var repairedInOs = false
        try {
            val inst = scheduler.scheduleSelfTestAlarm(
                uniqueKey = key,
                title = "AD6 Watchdog Probe",
                message = "Temporary probe for watchdog repair.",
                triggerAtEpochMs = triggerAt,
                hardMode = true,
                persistToRoomAndDirectBoot = true
            )
            // Cancel ONLY the AlarmManager PendingIntent to simulate OS drop
            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val reqCode = AlarmNextTriggerCalculator.stableRequestCode(key)
            val pi = PendingIntent.getBroadcast(
                appContext,
                reqCode,
                Intent(appContext, AlarmReceiver::class.java).apply { action = AlarmReceiver.ACTION_TRIGGER_ALARM },
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
            cancelledInOs = !scheduler.hasTriggerPendingIntent(key)

            // Real watchdog evaluation using persisted Room record and Cairn-owned next AlarmClock
            val realRecord = repository.dao.getAlarmInstanceByKeySync(key)?.toDomainRecord()
            val ownedClockMs = scheduler.ownedNextAlarmClockTriggerMs()
            val decision = AlarmWatchdogPolicy.evaluateWatchdog(
                persistedRecords = listOfNotNull(realRecord),
                expectedPlan = listOf(inst),
                nextSystemAlarmClockMs = ownedClockMs,
                nowMs = now
            )
            watchdogCaughtGap = realRecord != null &&
                (decision.needsReschedule && decision.missingPlanKeys.contains(key) ||
                    (ownedClockMs == null && decision.needsReschedule))

            // Repair via real scheduler & log
            repairedInOs = scheduler.scheduleInstance(inst) && scheduler.hasTriggerPendingIntent(key)
            if (repairedInOs) {
                repository.recordAlarmEvent(
                    alarmId = key,
                    eventType = AlarmEventDiagnosticPolicy.EVENT_RESCHEDULED,
                    detail = "ad6_watchdog_repair=true",
                    timestampMs = System.currentTimeMillis()
                )
            }
        } catch (t: Throwable) {
            errorMsg = t.message ?: t::class.java.simpleName
        } finally {
            runCatching { scheduler.cancelSelfTestAlarm(key) }
            runCatching { repository.dao.deleteAlarmEventsByAlarmId(key) }
        }
        val ok = errorMsg == null && cancelledInOs && watchdogCaughtGap && repairedInOs
        return SelfTestAutoResult(
            id = SelfTestEngine.CHECK_AD06,
            number = 6,
            title = "AD6: Watchdog repair of missing AlarmManager trigger",
            status = if (ok) SelfTestStatus.PASS else SelfTestStatus.FAIL,
            reason = errorMsg ?: if (ok) {
                "Simulated OS alarm drop -> Watchdog detected gap -> scheduler restored PendingIntent -> logged & cleaned up."
            } else {
                "Watchdog repair mismatch (osCancelled=$cancelledInOs, caughtGap=$watchdogCaughtGap, repaired=$repairedInOs)."
            },
            checkedAtMs = now
        )
    }

    private suspend fun runAd08MissedDetectionProbe(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val key = "__selftest_ad8_due"
        val testDbName = "__selftest_ad8_missed.db"
        val testDb = AppDatabase.openTestNamespace(appContext, testDbName)
        var detected = false
        var notifBuilt = false
        val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        var errMsg: String? = null
        try {
            val dao = testDb.sanctuaryDao()
            val overdueEntity = AlarmInstanceEntity(
                instanceId = key,
                sourceId = key,
                uniqueKey = key,
                sourceType = "test",
                title = "AD8 Missed Probe",
                message = "Overdue instance test",
                state = AlarmInstanceState.SCHEDULED.name,
                deliveryMode = "hard",
                plannedTriggerMs = now - 10 * 60_000L,
                snoozeUntilMs = null,
                snoozeMinutes = 5,
                soundPreset = "chime",
                customAudioUrl = null,
                vibrationPattern = "pulse",
                createdAtMs = now - 20 * 60_000L,
                updatedAtMs = now - 20 * 60_000L
            )
            dao.upsertAlarmInstance(overdueEntity)
            val record = dao.getAlarmInstanceByKeySync(key)?.toDomainRecord()
            if (record != null) {
                val decision = AlarmWatchdogPolicy.evaluateWatchdog(
                    persistedRecords = listOf(record),
                    expectedPlan = emptyList(),
                    nextSystemAlarmClockMs = null,
                    nowMs = now
                )
                detected = decision.overdueMissedRecords.any { it.uniqueKey == key }
                val missedRec = AlarmInstanceStateMachine.transitionToMissed(record, now)
                dao.upsertAlarmInstance(
                    overdueEntity.copy(state = missedRec.state.name, updatedAtMs = now)
                )
                AlarmChannelManager.ensureChannels(appContext)
                val notif = NotificationCompat.Builder(appContext, AlarmChannelManager.CHANNEL_MISSED_ALARMS)
                    .setSmallIcon(R.drawable.ic_stat_cairn)
                    .setContentTitle("Cairn · Missed: AD8 Probe")
                    .setContentText("Tagged overdue probe.")
                    .setAutoCancel(true)
                    .build()
                notifBuilt = notif.channelId == AlarmChannelManager.CHANNEL_MISSED_ALARMS
            }
        } catch (t: Throwable) {
            errMsg = t.message ?: t::class.java.simpleName
        } finally {
            deleteTestDatabaseCleanly(testDb, testDbName)
        }
        val status = when {
            errMsg != null || !detected || !notifBuilt -> SelfTestStatus.FAIL
            !canPost -> SelfTestStatus.NEEDS_ATTENTION
            else -> SelfTestStatus.PASS
        }
        return SelfTestAutoResult(
            id = SelfTestEngine.CHECK_AD08,
            number = 8,
            title = "AD8: Missed-alarm overdue detection & single tagged notice",
            status = status,
            reason = errMsg ?: when (status) {
                SelfTestStatus.PASS -> "Isolated DB overdue instance -> MISSED transition & missed-channel notification verified (zero prod rows touched)."
                SelfTestStatus.NEEDS_ATTENTION -> "Missed detection works, but POST_NOTIFICATIONS is denied so missed alerts cannot be shown."
                else -> "Failed (detected=$detected, notifBuilt=$notifBuilt, canPost=$canPost)."
            },
            checkedAtMs = now,
            fixActionName = if (!canPost) SelfTestFixAction.REQUEST_NOTIFICATION_PERMISSION.name else null,
            fixLabel = if (!canPost) "Allow Notifications" else null
        )
    }

    private fun runAd09ChannelHealthProbe(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        AlarmChannelManager.recreateDeletedChannelsIfNeeded(appContext)
        AlarmChannelManager.ensureChannels(appContext)
        val hardOk = AlarmChannelManager.isChannelUsable(appContext, AlarmChannelManager.CHANNEL_HARD_ALARMS)
        val normOk = AlarmChannelManager.isChannelUsable(appContext, AlarmChannelManager.CHANNEL_NORMAL_REMINDERS)
        val missedOk = AlarmChannelManager.isChannelUsable(appContext, AlarmChannelManager.CHANNEL_MISSED_ALARMS)

        var testChannelRecreateOk = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val probeChId = "__selftest_ch_probe"
            try {
                nm.createNotificationChannel(
                    NotificationChannel(probeChId, "Self-Test Channel Probe", NotificationManager.IMPORTANCE_HIGH)
                )
                val created = nm.getNotificationChannel(probeChId) != null
                nm.deleteNotificationChannel(probeChId)
                val deleted = nm.getNotificationChannel(probeChId) == null
                nm.createNotificationChannel(
                    NotificationChannel(probeChId, "Self-Test Channel Probe", NotificationManager.IMPORTANCE_HIGH)
                )
                val recreated = nm.getNotificationChannel(probeChId)?.importance == NotificationManager.IMPORTANCE_HIGH
                testChannelRecreateOk = created && deleted && recreated
            } finally {
                runCatching { nm.deleteNotificationChannel(probeChId) }
            }
        }
        val allOk = hardOk && normOk && missedOk && testChannelRecreateOk
        return SelfTestAutoResult(
            id = SelfTestEngine.CHECK_AD09,
            number = 9,
            title = "AD9: Notification channels importance, sound & test channel recreate",
            status = if (allOk) SelfTestStatus.PASS else SelfTestStatus.FAIL,
            reason = "hard=$hardOk, normal=$normOk, missed=$missedOk, testChannelRecreate=$testChannelRecreateOk.",
            checkedAtMs = now,
            fixActionName = if (!hardOk) SelfTestFixAction.OPEN_HARD_CHANNEL_SETTINGS.name else if (!normOk) SelfTestFixAction.OPEN_NORMAL_CHANNEL_SETTINGS.name else null,
            fixLabel = if (!hardOk || !normOk) "Fix Channel" else null
        )
    }

    private fun runAd11AudioFocusAndRouteProbe(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val am = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val vol = am.getStreamVolume(AudioManager.STREAM_ALARM)
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)

        val externalDevices = runCatching {
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).filter { dev ->
                dev.type in setOf(
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                    AudioDeviceInfo.TYPE_BLE_HEADSET,
                    AudioDeviceInfo.TYPE_BLE_SPEAKER,
                    AudioDeviceInfo.TYPE_WIRED_HEADSET,
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                    AudioDeviceInfo.TYPE_USB_HEADSET
                )
            }.map { it.productName?.toString().orEmpty().ifBlank { "audio_ext_${it.type}" } }.distinct()
        }.getOrDefault(emptyList())

        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        var focusGranted = false
        var focusReq: AudioFocusRequest? = null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusReq = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(alarmAttrs)
                    .build()
                focusGranted = am.requestAudioFocus(focusReq) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                focusGranted = am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_ALARM,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        } finally {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusReq != null) {
                    am.abandonAudioFocusRequest(focusReq)
                } else {
                    @Suppress("DEPRECATION")
                    am.abandonAudioFocus(null)
                }
            }
        }

        val soundCheck = checkDefaultAlarmSound()
        val (presetsOk, presetsMsg) = probeSoundPresetAndMissingFallback()
        val routeNote = if (externalDevices.isNotEmpty()) {
            " WARNING: external route active (${externalDevices.joinToString(", ")})."
        } else {
            " Speaker route clear."
        }

        val status = when {
            soundCheck.status == SelfTestStatus.FAIL || !presetsOk || !focusGranted -> SelfTestStatus.FAIL
            vol <= 0 || externalDevices.isNotEmpty() || soundCheck.status != SelfTestStatus.PASS -> SelfTestStatus.NEEDS_ATTENTION
            else -> SelfTestStatus.PASS
        }
        return SelfTestAutoResult(
            id = SelfTestEngine.CHECK_AD11,
            number = 11,
            title = "AD11: Audio focus, USAGE_ALARM stream, volume > 0 & BT/wired check",
            status = status,
            reason = "focus=$focusGranted, vol=$vol/$maxVol, sound=${soundCheck.status}, presets=$presetsOk ($presetsMsg).$routeNote",
            checkedAtMs = now,
            fixActionName = if (vol <= 0) SelfTestFixAction.OPEN_SOUND_SETTINGS.name else null,
            fixLabel = if (vol <= 0) "Raise Alarm Volume" else null
        )
    }

    private fun runAd12VibratorCapabilityProbe(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        return try {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val hasVib = vib.hasVibrator()
            val effect = VibrationEffect.createWaveform(longArrayOf(0L, 250L, 120L, 250L), -1)
            val ampControl = vib.hasAmplitudeControl()
            SelfTestAutoResult(
                id = SelfTestEngine.CHECK_AD12,
                number = 12,
                title = "AD12: Vibrator hardware & waveform pattern check",
                status = if (hasVib) SelfTestStatus.PASS else SelfTestStatus.NEEDS_ATTENTION,
                reason = if (hasVib) {
                    "Vibrator present (amplitudeControl=$ampControl, waveform timings=[0,250,120,250] valid, ${effect != null})."
                } else {
                    "Device reports hasVibrator()=false; vibration alerts unavailable on this hardware."
                },
                checkedAtMs = now
            )
        } catch (t: Throwable) {
            SelfTestAutoResult(
                id = SelfTestEngine.CHECK_AD12,
                number = 12,
                title = "AD12: Vibrator hardware & waveform pattern check",
                status = SelfTestStatus.FAIL,
                reason = "Vibrator check error: ${t.message ?: t::class.java.simpleName}",
                checkedAtMs = now
            )
        }
    }

    private fun runAd13FsiAndKeyguardProbe(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val km = appContext.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val fsiAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            nm.canUseFullScreenIntent()
        } else {
            true
        }
        val keyguardLocked = km.isKeyguardLocked
        val keyguardSecure = km.isKeyguardSecure
        val deviceLocked = km.isDeviceLocked
        return SelfTestAutoResult(
            id = SelfTestEngine.CHECK_AD13,
            number = 13,
            title = "AD13: Full-screen intent permission & KeyguardManager state",
            status = if (fsiAllowed) SelfTestStatus.PASS else SelfTestStatus.NEEDS_ATTENTION,
            reason = "canUseFullScreenIntent=$fsiAllowed | keyguardLocked=$keyguardLocked, keyguardSecure=$keyguardSecure, deviceLocked=$deviceLocked.",
            checkedAtMs = now,
            fixActionName = if (!fsiAllowed) SelfTestFixAction.OPEN_FULL_SCREEN_INTENT_SETTINGS.name else null,
            fixLabel = if (!fsiAllowed) "Allow Full-Screen" else null
        )
    }

    private suspend fun runAd14SilentFgsProbe(): SelfTestAutoResult {
        if (AlarmRingingService.isRinging) {
            return SelfTestAutoResult(
                id = SelfTestEngine.CHECK_AD14,
                number = 14,
                title = "AD14: Silent foreground service test (mediaPlayback, 1s)",
                status = SelfTestStatus.NEEDS_ATTENTION,
                reason = "Skipped cleanly because a real alarm is currently ringing (live alarm protected).",
                checkedAtMs = System.currentTimeMillis()
            )
        }
        val startMs = System.currentTimeMillis()
        return try {
            val intent = AlarmRingingService.buildSilentSelfTestIntent(appContext)
            ContextCompat.startForegroundService(appContext, intent)
            val confirmed = withTimeoutOrNull(3_000L) {
                while (AlarmRingingService.lastSilentSelfTestSucceededAtMs < startMs &&
                    AlarmRingingService.lastSilentSelfTestSkippedBecauseRingingAtMs < startMs
                ) {
                    delay(50L)
                }
                AlarmRingingService.lastSilentSelfTestSucceededAtMs >= startMs
            } == true
            val skipped = AlarmRingingService.lastSilentSelfTestSkippedBecauseRingingAtMs >= startMs
            SelfTestAutoResult(
                id = SelfTestEngine.CHECK_AD14,
                number = 14,
                title = "AD14: Silent foreground service test (mediaPlayback, 1s)",
                status = when {
                    confirmed -> SelfTestStatus.PASS
                    skipped -> SelfTestStatus.NEEDS_ATTENTION
                    else -> SelfTestStatus.FAIL
                },
                reason = when {
                    confirmed -> "Foreground-verified: AlarmRingingService started cleanly with mediaPlayback type and auto-stopped. Test GD3/GD6 for background OS limits."
                    skipped -> "Skipped because an alarm started ringing during the probe."
                    else -> "Silent FGS start did not report completion within 3s."
                },
                checkedAtMs = System.currentTimeMillis()
            )
        } catch (t: Throwable) {
            SelfTestAutoResult(
                id = SelfTestEngine.CHECK_AD14,
                number = 14,
                title = "AD14: Silent foreground service test (mediaPlayback, 1s)",
                status = SelfTestStatus.FAIL,
                reason = "Foreground service start failed: ${t::class.java.simpleName}: ${t.message}",
                checkedAtMs = System.currentTimeMillis()
            )
        }
    }

    private fun runAd15WakeLockProbe(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SelfCareHero::AD15SelfTestWakeLock").apply {
            setReferenceCounted(false)
        }
        var heldAfterAcquire = false
        var errMsg: String? = null
        try {
            wl.acquire(3_000L)
            heldAfterAcquire = wl.isHeld
        } catch (t: Throwable) {
            errMsg = t.message ?: t::class.java.simpleName
        } finally {
            runCatching {
                if (wl.isHeld) wl.release()
            }
        }
        val releasedAfterFinally = !wl.isHeld
        val ok = errMsg == null && heldAfterAcquire && releasedAfterFinally
        return SelfTestAutoResult(
            id = SelfTestEngine.CHECK_AD15,
            number = 15,
            title = "AD15: PARTIAL_WAKE_LOCK timed acquire & clean release",
            status = if (ok) SelfTestStatus.PASS else SelfTestStatus.FAIL,
            reason = errMsg ?: if (ok) {
                "PARTIAL_WAKE_LOCK acquired (held=$heldAfterAcquire) with 3000ms timeout & released in finally (heldAfter=${!releasedAfterFinally})."
            } else {
                "WakeLock failure (heldAfterAcquire=$heldAfterAcquire, released=$releasedAfterFinally)."
            },
            checkedAtMs = now
        )
    }

    private suspend fun runAd16SnoozePersistenceProbe(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val sourceId = "__selftest_ad16_snooze"
        val snoozeKey = "snooze:$sourceId"
        var errMsg: String? = null
        var hasPi = false
        var prefSurvived = false
        var roomSurvived = false
        var deSurvived = false
        try {
            scheduler.scheduleSnoozeSync(
                sourceId = sourceId,
                sourceType = "test",
                title = "AD16 Snooze Probe",
                message = "Probe",
                deliveryMode = "hard",
                snoozeMinutes = 5
            )
            val freshRepo = SanctuaryRepository(appContext)
            val freshScheduler = NativeAlarmScheduler(appContext)
            roomSurvived = freshRepo.dao.getAlarmInstanceByKeySync(snoozeKey)?.state == AlarmInstanceState.SNOOZED.name
            prefSurvived = freshScheduler.getPendingSnoozes(now).any { it.sourceId == sourceId }
            deSurvived = when (val snapRes = directBootStore.loadSnapshotResult()) {
                is DirectBootLoadResult.Loaded -> snapRes.value.instances.any { it.uniqueKey == snoozeKey }
                DirectBootLoadResult.Missing -> false
                is DirectBootLoadResult.Corrupt -> {
                    errMsg = "Direct Boot snapshot corrupt: ${snapRes.reason}"
                    false
                }
                is DirectBootLoadResult.Unreadable -> {
                    errMsg = "Direct Boot snapshot unreadable: ${snapRes.reason}"
                    false
                }
            }
            hasPi = freshScheduler.hasTriggerPendingIntent(snoozeKey)
        } catch (t: Throwable) {
            errMsg = t.message ?: t::class.java.simpleName
        } finally {
            runCatching { scheduler.clearPendingSnooze(sourceId) }
            runCatching { repository.dao.deleteAlarmInstanceById(snoozeKey) }
            runCatching { repository.dao.deleteAlarmEventsByAlarmId(snoozeKey) }
        }
        val ok = errMsg == null && roomSurvived && prefSurvived && deSurvived && hasPi
        return SelfTestAutoResult(
            id = SelfTestEngine.CHECK_AD16,
            number = 16,
            title = "AD16: Snooze persistence survives repository re-open",
            status = if (ok) SelfTestStatus.PASS else SelfTestStatus.FAIL,
            reason = errMsg ?: if (ok) {
                "Synchronous snooze write confirmed across fresh Room, SharedPreferences, Direct Boot DE store & active PendingIntent."
            } else {
                "Snooze survival mismatch (room=$roomSurvived, pref=$prefSurvived, de=$deSurvived, pi=$hasPi)."
            },
            checkedAtMs = now
        )
    }

    private suspend fun runAd18EventLogAndRetentionProbe(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val writable = checkEventLogWritable()
        val testDbName = "__selftest_ad18_ret.db"
        val testDb = AppDatabase.openTestNamespace(appContext, testDbName)
        var retentionOk = false
        var errMsg: String? = null
        try {
            val dao = testDb.sanctuaryDao()
            repeat(8) { idx ->
                dao.recordAlarmEventAndPrune(
                    AlarmEventEntity(
                        timestampMs = now + idx,
                        alarmId = "__selftest_ad18_$idx",
                        eventType = AlarmEventDiagnosticPolicy.EVENT_SCHEDULED,
                        detail = "ret=$idx"
                    ),
                    maxRows = 5
                )
            }
            retentionOk = dao.getAlarmEventsCountSync() == 5
        } catch (t: Throwable) {
            errMsg = t.message ?: t::class.java.simpleName
        } finally {
            deleteTestDatabaseCleanly(testDb, testDbName)
        }
        val ok = errMsg == null && writable.status == SelfTestStatus.PASS && retentionOk
        return SelfTestAutoResult(
            id = SelfTestEngine.CHECK_AD18,
            number = 18,
            title = "AD18: Alarm event log writes & 2000-row retention cap",
            status = if (ok) SelfTestStatus.PASS else SelfTestStatus.FAIL,
            reason = errMsg ?: "${writable.reason} Isolated retention pruning (8->5) ok=$retentionOk (prod cap=${AlarmEventDiagnosticPolicy.MAX_EVENT_ROWS}).",
            checkedAtMs = now
        )
    }

    private fun runAd19BatteryStandbyDozeProbe(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryExempt = pm.isIgnoringBatteryOptimizations(appContext.packageName)
        val dozeMode = pm.isDeviceIdleMode
        val powerSave = pm.isPowerSaveMode
        val standbyBucket = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                (appContext.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager)?.appStandbyBucket
            }.getOrNull()
        } else null
        val oemGuide = AlarmPermissionPolicy.resolveOemBatteryGuide(Build.MANUFACTURER.orEmpty(), Build.BRAND.orEmpty())
        val bucketRestricted = standbyBucket != null && standbyBucket >= UsageStatsManager.STANDBY_BUCKET_RARE
        val status = if (batteryExempt && !bucketRestricted) SelfTestStatus.PASS else SelfTestStatus.NEEDS_ATTENTION
        val oemHint = if (oemGuide.hasAggressiveKiller) " ${oemGuide.vendorName}: ${oemGuide.summary}" else ""
        return SelfTestAutoResult(
            id = SelfTestEngine.CHECK_AD19,
            number = 19,
            title = "AD19: Battery optimization, standby bucket & Doze state",
            status = status,
            reason = "ignoringBatteryOpt=$batteryExempt, standbyBucket=${standbyBucket ?: "n/a"}, dozeIdle=$dozeMode, powerSave=$powerSave.$oemHint",
            checkedAtMs = now,
            fixActionName = if (!batteryExempt) SelfTestFixAction.OPEN_BATTERY_OPTIMIZATION_SETTINGS.name else null,
            fixLabel = if (!batteryExempt) "Exempt Battery Opt" else null
        )
    }

    private suspend fun runAd20RestoreSimulationProbe(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val dbName = "__selftest_ad20_restore.db"
        val storeFile = File(appContext.cacheDir, "__selftest_ad20_store.json")
        val eventsFile = File(appContext.cacheDir, "__selftest_ad20_events.json")
        val testDb = AppDatabase.openTestNamespace(appContext, dbName)
        return try {
            val isoRepo = SanctuaryRepository(appContext, customDb = testDb)
            val isoStore = DeviceProtectedAlarmStore(storeFile, eventsFile)
            val today = DateTimeUtils.todayStr()
            val sampleState = AppState(
                multiDayAlarms = listOf(
                    MultiDayAlarm(
                        id = "__selftest_ad20_mda",
                        label = "Restored Morning Alarm",
                        times = listOf("08:30"),
                        startDate = today,
                        enabled = true,
                        deliveryMode = "hard"
                    )
                )
            )
            isoRepo.persistFullState(sampleState, importSource = "ad20_sim", nowMs = now)
            // Simulate cleared DirectBoot snapshot after restore
            isoStore.savePlan(emptyList(), now)
            val clearedCount = isoStore.loadSnapshot().instances.size

            // Re-run restore reschedule plan builder
            val reloaded = isoRepo.getCurrentAppStateSync()
            val rebuiltPlan = AlarmNextTriggerCalculator.buildReschedulePlan(
                multiDayAlarms = reloaded.multiDayAlarms.orEmpty(),
                alerts = reloaded.rm,
                timeBlocks = reloaded.timeBlocks.orEmpty(),
                horizonPlans = reloaded.futureHorizonPlans.orEmpty(),
                nowEpochMs = now
            )
            isoStore.savePlan(rebuiltPlan, now)
            val restoredCount = isoStore.loadSnapshot().instances.size
            val ok = clearedCount == 0 && restoredCount == 1
            SelfTestAutoResult(
                id = SelfTestEngine.CHECK_AD20,
                number = 20,
                title = "AD20: Post-restore reschedule routine rebuilds empty schedule",
                status = if (ok) SelfTestStatus.PASS else SelfTestStatus.FAIL,
                reason = if (ok) {
                    "Isolated restore simulation cleared Direct Boot store (0) then rebuilt 1 active alarm from restored Room state."
                } else {
                    "Restore sim mismatch (cleared=$clearedCount, restored=$restoredCount)."
                },
                checkedAtMs = now
            )
        } catch (t: Throwable) {
            SelfTestAutoResult(
                id = SelfTestEngine.CHECK_AD20,
                number = 20,
                title = "AD20: Post-restore reschedule routine rebuilds empty schedule",
                status = SelfTestStatus.FAIL,
                reason = "AD20 error: ${t.message ?: t::class.java.simpleName}",
                checkedAtMs = now
            )
        } finally {
            deleteTestDatabaseCleanly(testDb, dbName)
            runCatching { storeFile.delete() }
            runCatching { eventsFile.delete() }
        }
    }

    private fun checkAppAndDeviceInfo(): SelfTestAutoResult {
        return SelfTestEngine.evaluateAppDeviceInfo(
            info = captureDeviceInfo(),
            nowMs = System.currentTimeMillis()
        )
    }

    internal suspend fun checkRoomDatabase(): SelfTestAutoResult {
        val now = System.currentTimeMillis()
        val probeId = "__selftest_probe_row__"
        val testDbName = "__selftest_a2_room.db"
        var writeOk = false
        var readMatched = false
        var deleteCleaned = false
        var errMsg: String? = null
        var schemaVersion = 0
        val testDb = AppDatabase.openTestNamespace(appContext, testDbName)
        try {
            val readableProd = repository.db.openHelper.readableDatabase
            schemaVersion = readableProd.version
            val integrityOk = readableProd.query("PRAGMA quick_check").use { cursor ->
                cursor.moveToFirst() && cursor.getString(0).equals("ok", ignoreCase = true)
            }
            if (!integrityOk) {
                errMsg = "Production DB quick_check reported an integrity warning."
            }
            val dao = testDb.sanctuaryDao()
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
            dao.upsertAlarmInstance(entity)
            writeOk = true
            val loaded = dao.getAlarmInstanceByKeySync(probeId)
            readMatched = loaded != null && loaded.instanceId == probeId && loaded.plannedTriggerMs == now + 3_600_000L
            dao.deleteAlarmInstanceById(probeId)
            deleteCleaned = dao.getAlarmInstanceByKeySync(probeId) == null
        } catch (err: Throwable) {
            errMsg = err.message ?: err::class.java.simpleName
        } finally {
            deleteTestDatabaseCleanly(testDb, testDbName)
        }
        val driftReport = runCatching { inspectVaultDualTruthDrift() }.getOrNull()
        return SelfTestEngine.evaluateDatabaseProbe(
            schemaVersion = schemaVersion,
            writeOk = writeOk,
            readMatched = readMatched,
            deleteCleaned = deleteCleaned,
            errorMessage = errMsg,
            nowMs = now,
            vaultDriftStatusName = driftReport?.status?.name,
            vaultDriftSummary = driftReport?.toSafeSummaryLine()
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
        var quotaHealthy = true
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
            // Verify ownership so another clock app's alarm never masks Cairn's AlarmClock result
            nextClockMs = scheduler.ownedNextAlarmClockTriggerMs()
            roomPresent = repository.dao.getAlarmInstanceByKeySync(probeKey) != null
            directBootPresent = when (val snapRes = directBootStore.loadSnapshotResult()) {
                is DirectBootLoadResult.Loaded -> snapRes.value.instances.any { it.uniqueKey == probeKey }
                DirectBootLoadResult.Missing -> false
                is DirectBootLoadResult.Corrupt -> {
                    errorMsg = "Direct Boot snapshot corrupt: ${snapRes.reason}"
                    false
                }
                is DirectBootLoadResult.Unreadable -> {
                    errorMsg = "Direct Boot snapshot unreadable: ${snapRes.reason}"
                    false
                }
            }
            quotaHealthy = scheduler.getAlarmHealthReport().scheduledCount <= NativeAlarmScheduler.MAX_ACTIVE_OS_ALARMS + 10
        } catch (err: Throwable) {
            errorMsg = err.message ?: err::class.java.simpleName
        } finally {
            runCatching {
                scheduler.cancelSelfTestAlarm(probeKey)
                val piGone = !scheduler.hasTriggerPendingIntent(probeKey)
                val roomGone = repository.dao.getAlarmInstanceByKeySync(probeKey) == null
                val dbGone = when (val snapRes = directBootStore.loadSnapshotResult()) {
                    is DirectBootLoadResult.Loaded -> snapRes.value.instances.none { it.uniqueKey == probeKey }
                    DirectBootLoadResult.Missing -> true
                    is DirectBootLoadResult.Corrupt,
                    is DirectBootLoadResult.Unreadable -> false
                }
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
            nowMs = now,
            osQuotaHealthy = quotaHealthy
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

            fun isReceiverInfo(cls: Class<*>) = run {
                val cn = ComponentName(pkg, cls.name)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getReceiverInfo(cn, PackageManager.ComponentInfoFlags.of(flags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getReceiverInfo(cn, flags)
                }
            }

            fun getServiceCompInfo(cls: Class<*>) = run {
                val cn = ComponentName(pkg, cls.name)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getServiceInfo(cn, PackageManager.ComponentInfoFlags.of(flags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getServiceInfo(cn, flags)
                }
            }

            fun getActivityCompInfo(cls: Class<*>) = run {
                val cn = ComponentName(pkg, cls.name)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getActivityInfo(cn, PackageManager.ComponentInfoFlags.of(flags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getActivityInfo(cn, flags)
                }
            }

            val bootInfo = isReceiverInfo(BootReceiver::class.java)
            val alarmInfo = isReceiverInfo(AlarmReceiver::class.java)
            val serviceInfo = getServiceCompInfo(AlarmRingingService::class.java)
            val hardActInfo = getActivityCompInfo(HardAlarmActivity::class.java)

            val hasMediaPlaybackFgs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                (serviceInfo.foregroundServiceType and ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) != 0
            } else {
                true
            }
            val internalNotExported = !alarmInfo.exported && !serviceInfo.exported && !hardActInfo.exported

            val signals = SelfTestEngine.ReceiverManifestSignals(
                hasBootCompleted = hasBootReceiverForAction(Intent.ACTION_BOOT_COMPLETED),
                hasLockedBootCompleted = hasBootReceiverForAction(Intent.ACTION_LOCKED_BOOT_COMPLETED),
                hasQuickbootPowerOn = hasBootReceiverForAction("android.intent.action.QUICKBOOT_POWERON"),
                hasHtcQuickbootPowerOn = hasBootReceiverForAction("com.htc.intent.action.QUICKBOOT_POWERON"),
                hasTimeSet = hasBootReceiverForAction(Intent.ACTION_TIME_CHANGED),
                hasTimezoneChanged = hasBootReceiverForAction(Intent.ACTION_TIMEZONE_CHANGED),
                hasLocaleChanged = hasBootReceiverForAction(Intent.ACTION_LOCALE_CHANGED),
                hasPackageReplaced = hasBootReceiverForAction(Intent.ACTION_MY_PACKAGE_REPLACED),
                hasExactAlarmStateChanged = hasBootReceiverForAction("android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"),
                bootReceiverDirectBootAware = bootInfo.enabled && bootInfo.directBootAware,
                alarmReceiverDirectBootAware = alarmInfo.enabled && alarmInfo.directBootAware,
                ringingServiceDirectBootAware = serviceInfo.enabled && serviceInfo.directBootAware,
                hardActivityDirectBootAware = hardActInfo.enabled && hardActInfo.directBootAware,
                internalComponentsNotExported = internalNotExported,
                ringingServiceMediaPlaybackFgs = hasMediaPlaybackFgs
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
        val allowBackupDisabled = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) == 0
        try {
            freeBytes = appContext.filesDir.usableSpace
            val payload = ByteArray(1024) { idx -> ((idx * 31 + 7) and 0xFF).toByte() }
            val atomicFile = AtomicFile(probeFile)
            val fos = atomicFile.startWrite()
            try {
                fos.write(payload)
                fos.flush()
                atomicFile.finishWrite(fos)
            } catch (e: Exception) {
                runCatching { atomicFile.failWrite(fos) }
                throw e
            }
            val readBack = atomicFile.readFully()
            roundTripOk = payload.contentEquals(readBack)
        } catch (err: Throwable) {
            errMsg = err.message ?: err::class.java.simpleName
        } finally {
            runCatching { File(appContext.filesDir, "${probeFile.name}.bak").delete() }
            cleaned = if (probeFile.exists()) probeFile.delete() else true
        }
        val base = SelfTestEngine.evaluateStorageAndFileProbe(
            freeBytes = freeBytes,
            fileRoundTripOk = roundTripOk,
            cleanedUp = cleaned,
            errorMessage = errMsg,
            nowMs = now
        )
        return if (!allowBackupDisabled) {
            base.copy(
                status = SelfTestStatus.FAIL,
                reason = "${base.reason} WARNING: allowBackup flag is enabled."
            )
        } else {
            base.copy(reason = "${base.reason} AtomicFile + allowBackup=false verified.")
        }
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

    fun postSelfTestReminderNotificationWithActions(): Pair<Boolean, String> {
        AlarmChannelManager.recreateDeletedChannelsIfNeeded(appContext)
        AlarmChannelManager.ensureChannels(appContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false to "POST_NOTIFICATIONS denied — grant Notifications first."
        }
        val notifId = 991_019
        val sourceId = "__selftest_gd19_notif"
        val reqBase = 991_019
        val openPi = PendingIntent.getActivity(
            appContext,
            reqBase,
            Intent(appContext, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, "settings")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        fun actionBroadcast(actionName: String, offset: Int): PendingIntent = PendingIntent.getBroadcast(
            appContext,
            reqBase + offset,
            Intent(appContext, AlarmReceiver::class.java).apply {
                action = actionName
                putExtra(AlarmReceiver.EXTRA_UNIQUE_KEY, sourceId)
                putExtra(AlarmReceiver.EXTRA_SOURCE_ID, sourceId)
                putExtra(AlarmReceiver.EXTRA_SOURCE_TYPE, "test")
                putExtra(AlarmReceiver.EXTRA_TITLE, "Self-Test Reminder")
                putExtra(AlarmReceiver.EXTRA_MESSAGE, "Test Complete / Snooze actions")
                putExtra(AlarmReceiver.EXTRA_DELIVERY_MODE, "normal")
                putExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, 5)
                putExtra(AlarmReceiver.EXTRA_REQUEST_CODE, reqBase)
                putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, notifId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(appContext, AlarmChannelManager.CHANNEL_NORMAL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_cairn)
            .setContentTitle("Cairn · GD19 Reminder")
            .setContentText("Tap Complete or Snooze 5m to verify notification actions.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .addAction(0, "Complete (+20 XP)", actionBroadcast(AlarmReceiver.ACTION_MARK_DONE, 100))
            .addAction(0, "Snooze 5m", actionBroadcast(AlarmReceiver.ACTION_SNOOZE, 200))
            .build()
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return runCatching {
            nm.notify(notifId, notif)
            true to "Reminder notification with Complete & Snooze actions posted."
        }.getOrElse { err ->
            false to "Notification notify failed: ${err.message ?: err::class.java.simpleName}"
        }
    }

    suspend fun inspectLiveScheduleState(): SelfTestInspectorSnapshot = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val nextClockMs = scheduler.ownedNextAlarmClockTriggerMs()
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

        val vaultDriftSummary = runCatching {
            inspectVaultDualTruthDrift().toSafeSummaryLine()
        }.getOrElse { err ->
            "status=DIAGNOSTIC_ERROR error=${err::class.java.simpleName}"
        }

        SelfTestInspectorSnapshot(
            capturedAtMs = nowMs,
            nextSystemAlarmClockMs = nextClockMs,
            watchdogStates = watchdogStates,
            activeRoomInstances = activeInstances,
            directBootInstanceCount = directBootKeys.size,
            directBootKeys = directBootKeys,
            pendingSnoozeCount = pendingSnoozeCount,
            recentDriftSummary = SelfTestEngine.summarizeRecentTriggerDrift(recentEvents),
            vaultDriftSummary = vaultDriftSummary
        )
    }

    suspend fun inspectVaultDualTruthDrift(): com.selfcarehero.nativeapp.data.VaultDriftReport =
        withContext(Dispatchers.IO) {
            repository.inspectVaultDriftReadOnly()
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
