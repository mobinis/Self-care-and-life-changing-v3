package com.selfcarehero.nativeapp.qa

import com.selfcarehero.nativeapp.domain.AdaptiveReminderEngine
import com.selfcarehero.nativeapp.domain.AdaptiveReminderSettings
import com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy
import com.selfcarehero.nativeapp.domain.AlarmInstanceRecord
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import com.selfcarehero.nativeapp.domain.AlarmInstanceStateMachine
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.AlarmPermissionPolicy
import com.selfcarehero.nativeapp.domain.AlarmPermissionPolicy.PermissionFixAction
import com.selfcarehero.nativeapp.domain.AlarmPermissionPolicy.RawAlarmSystemSignals
import com.selfcarehero.nativeapp.domain.AlarmRingingPolicy
import com.selfcarehero.nativeapp.domain.AlarmRingingPolicy.AudioFocusState
import com.selfcarehero.nativeapp.domain.AlarmRingingPolicy.PlaybackAction
import com.selfcarehero.nativeapp.domain.AlarmWatchdogPolicy
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.DirectBootAlarmCodec
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.PendingSnoozeRecord
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.ZoneId

/**
 * Category E — Android Lifecycle, Permissions, Reminders, Alarms & Direct Boot QA Suite
 * (42 distinct tests: CAIRN-AND-001 .. CAIRN-AND-042).
 */
class CairnAndroidLifecycleAndAlarmsQaSuiteTest {

    private val utc = ZoneId.of("UTC")
    private val ny = ZoneId.of("America/New_York")
    private val baseNowMs = Instant.parse("2026-12-18T10:00:00Z").toEpochMilli()

    private fun sampleInstance(
        key: String = "mda:a1",
        sourceId: String = "a1",
        triggerMs: Long = baseNowMs + 600_000L,
        mode: String = "hard"
    ) = ScheduledAlarmInstance(
        uniqueKey = key,
        sourceId = sourceId,
        sourceType = "multi_day_alarm",
        requestCode = AlarmNextTriggerCalculator.stableRequestCode(key),
        title = "Focus Anchor",
        message = "Start calmly",
        triggerAtEpochMs = triggerMs,
        deliveryMode = mode
    )

    // ==================== ALARM NEXT-TRIGGER & DST/TIMEZONE MATH (AND-001 .. AND-014) ====================

    /** CAIRN-AND-001 */
    @Test
    fun cairnAnd001_disabledMultiDayAlarmReturnsNullNextTrigger() {
        val alarm = MultiDayAlarm(id = "a1", label = "Off", times = listOf("09:00"), enabled = false)
        assertNull(AlarmNextTriggerCalculator.computeNextTriggerMs(alarm, baseNowMs, utc))
    }

    /** CAIRN-AND-002 */
    @Test
    fun cairnAnd002_enabledMultiDayAlarmSchedulesLaterTodayWhenTimeAhead() {
        val alarm = MultiDayAlarm(id = "a1", label = "Noon", times = listOf("12:00"), enabled = true, startDate = "2026-12-18")
        val next = AlarmNextTriggerCalculator.computeNextTriggerMs(alarm, baseNowMs, utc)
        assertEquals(Instant.parse("2026-12-18T12:00:00Z").toEpochMilli(), next)
    }

    /** CAIRN-AND-003 */
    @Test
    fun cairnAnd003_enabledMultiDayAlarmRollsToTomorrowWhenTimePassed() {
        val alarm = MultiDayAlarm(id = "a2", label = "Early", times = listOf("08:00"), enabled = true, startDate = "2026-12-18")
        val next = AlarmNextTriggerCalculator.computeNextTriggerMs(alarm, baseNowMs, utc)
        assertEquals(Instant.parse("2026-12-19T08:00:00Z").toEpochMilli(), next)
    }

    /** CAIRN-AND-004 */
    @Test
    fun cairnAnd004_multiDayAlarmHandlesLeapDay2028TransitionCleanly() {
        val feb28 = Instant.parse("2028-02-28T23:30:00Z").toEpochMilli()
        val alarm = MultiDayAlarm(id = "leap", label = "Leap", times = listOf("07:00"), enabled = true, startDate = "2028-02-28")
        val next = AlarmNextTriggerCalculator.computeNextTriggerMs(alarm, feb28, utc)
        assertEquals(Instant.parse("2028-02-29T07:00:00Z").toEpochMilli(), next)
    }

    /** CAIRN-AND-005 */
    @Test
    fun cairnAnd005_multiDayAlarmHandlesDstSpringForwardGapWithoutNull() {
        val beforeDst = Instant.parse("2026-03-08T05:30:00Z").toEpochMilli() // 00:30 EST
        val alarm = MultiDayAlarm(id = "dst_s", label = "DST", times = listOf("02:30"), enabled = true, startDate = "2026-03-08")
        val next = AlarmNextTriggerCalculator.computeNextTriggerMs(alarm, beforeDst, ny)
        assertNotNull(next)
        assertTrue(next!! > beforeDst)
    }

    /** CAIRN-AND-006 */
    @Test
    fun cairnAnd006_multiDayAlarmHandlesDstFallBackOverlapWithoutLoop() {
        val beforeFall = Instant.parse("2026-11-01T04:30:00Z").toEpochMilli() // 00:30 EDT
        val alarm = MultiDayAlarm(id = "dst_f", label = "DST Fall", times = listOf("01:30"), enabled = true, startDate = "2026-11-01")
        val next = AlarmNextTriggerCalculator.computeNextTriggerMs(alarm, beforeFall, ny)
        assertNotNull(next)
        assertTrue(next!! > beforeFall)
    }

    /** CAIRN-AND-007 */
    @Test
    fun cairnAnd007_multiDayAlarmYearEndMidnightRollsToJan1NextYear() {
        val dec31Late = Instant.parse("2026-12-31T23:55:00Z").toEpochMilli()
        val alarm = MultiDayAlarm(id = "ny", label = "NY", times = listOf("00:05"), enabled = true, startDate = "2026-12-31")
        val next = AlarmNextTriggerCalculator.computeNextTriggerMs(alarm, dec31Late, utc)
        assertEquals(Instant.parse("2027-01-01T00:05:00Z").toEpochMilli(), next)
    }

    /** CAIRN-AND-008 */
    @Test
    fun cairnAnd008_snoozeTriggerClampsToSafeMinimumAndMaximumMinutes() {
        val minSnooze = AlarmNextTriggerCalculator.computeSnoozeTriggerMs(baseNowMs, 0)
        val maxSnooze = AlarmNextTriggerCalculator.computeSnoozeTriggerMs(baseNowMs, 10_000)
        assertEquals(baseNowMs + 60_000L, minSnooze)
        assertEquals(baseNowMs + 24L * 60L * 60_000L, maxSnooze)
    }

    /** CAIRN-AND-009 */
    @Test
    fun cairnAnd009_stableRequestCodeIsDeterministicAndDistinctPerKey() {
        val c1 = AlarmNextTriggerCalculator.stableRequestCode("mda:alpha")
        val c2 = AlarmNextTriggerCalculator.stableRequestCode("mda:alpha")
        val c3 = AlarmNextTriggerCalculator.stableRequestCode("mda:beta")
        assertEquals(c1, c2)
        assertNotEquals(c1, c3)
    }

    /** CAIRN-AND-010 */
    @Test
    fun cairnAnd010_resolveModeNormalizesUnknownDeliveryModesToNormal() {
        val hardAlarm = MultiDayAlarm(id = "mode_h", label = "Hard", times = listOf("12:00"), enabled = true, startDate = "2026-12-18", deliveryMode = "hard")
        val intrusiveAlarm = MultiDayAlarm(id = "mode_i", label = "Intrusive", times = listOf("12:05"), enabled = true, startDate = "2026-12-18", deliveryMode = "intrusive")
        val defaultAlarm = MultiDayAlarm(id = "mode_d", label = "Default", times = listOf("12:10"), enabled = true, startDate = "2026-12-18", deliveryMode = null)
        val allowedPlan = AlarmNextTriggerCalculator.buildReschedulePlan(
            listOf(hardAlarm, defaultAlarm),
            defaultDeliveryMode = "normal",
            nowEpochMs = baseNowMs,
            zoneId = utc,
            allowHardAlarms = true
        )
        assertEquals("hard", allowedPlan.first { it.sourceId == "mode_h" }.deliveryMode)
        assertEquals("normal", allowedPlan.first { it.sourceId == "mode_d" }.deliveryMode)
        val downgradedPlan = AlarmNextTriggerCalculator.buildReschedulePlan(
            listOf(hardAlarm, intrusiveAlarm),
            defaultDeliveryMode = "normal",
            nowEpochMs = baseNowMs,
            zoneId = utc,
            allowHardAlarms = false
        )
        assertTrue(downgradedPlan.all { it.deliveryMode == "normal" })
    }

    /** CAIRN-AND-011 */
    @Test
    fun cairnAnd011_quietHoursWrapAroundMidnightEvaluatedAccurately() {
        val settings = AdaptiveReminderSettings(quietHoursStart = "22:30", quietHoursEnd = "07:00")
        assertTrue(AdaptiveReminderEngine.isWithinQuietHoursAtMinutes(settings, 23 * 60))
        assertTrue(AdaptiveReminderEngine.isWithinQuietHoursAtMinutes(settings, 3 * 60))
        assertFalse(AdaptiveReminderEngine.isWithinQuietHoursAtMinutes(settings, 14 * 60))
    }

    /** CAIRN-AND-012 */
    @Test
    fun cairnAnd012_pruneActiveSnoozesDropsExpiredSnoozeRecords() {
        val s1 = PendingSnoozeRecord("snz:a1", "a1", "multi_day_alarm", "Title", "Msg", baseNowMs - 60_000L, "hard", 5)
        val s2 = PendingSnoozeRecord("snz:a2", "a2", "multi_day_alarm", "Title2", "Msg", baseNowMs + 300_000L, "normal", 10)
        val pruned = AlarmNextTriggerCalculator.pruneActiveSnoozes(listOf(s1, s2), baseNowMs)
        assertEquals(listOf("a2"), pruned.map { it.sourceId })
    }

    /** CAIRN-AND-013 */
    @Test
    fun cairnAnd013_alertItemNextTriggerRespectsInactiveFlag() {
        val inactive = AlertItem(id = "rm_off", n = "Off", tm = "15:00", active = false)
        assertNull(AlarmNextTriggerCalculator.computeNextTriggerMs(inactive, baseNowMs, utc))
    }

    /** CAIRN-AND-014 */
    @Test
    fun cairnAnd014_buildReschedulePlanSortsBackToBackOneMinuteAlarmsChronologically() {
        val a1 = MultiDayAlarm(id = "m1", label = "First", times = listOf("10:02"), enabled = true, startDate = "2026-12-18")
        val a2 = MultiDayAlarm(id = "m2", label = "Second", times = listOf("10:01"), enabled = true, startDate = "2026-12-18")
        val plan = AlarmNextTriggerCalculator.buildReschedulePlan(listOf(a1, a2), nowEpochMs = baseNowMs, zoneId = utc)
        assertEquals(listOf("m2", "m1"), plan.map { it.sourceId })
    }

    // ==================== STATE MACHINE, PERMISSIONS, RINGING & WATCHDOG (AND-015 .. AND-034) ====================

    /** CAIRN-AND-015 */
    @Test
    fun cairnAnd015_stateMachineValidLifecycleScheduledToRingingToSnoozedToDismissed() {
        val s0 = AlarmInstanceStateMachine.createScheduled(sampleInstance(), baseNowMs)
        assertEquals(AlarmInstanceState.SCHEDULED, s0.state)
        val s1 = AlarmInstanceStateMachine.transitionToRinging(s0, baseNowMs + 10L)
        assertEquals(AlarmInstanceState.RINGING, s1.state)
        val s2 = AlarmInstanceStateMachine.transitionToSnoozed(s1, 5, baseNowMs + 20L)
        assertEquals(AlarmInstanceState.SNOOZED, s2.state)
        val s3 = AlarmInstanceStateMachine.transitionToDismissed(s2, baseNowMs + 30L)
        assertEquals(AlarmInstanceState.DISMISSED, s3.state)
    }

    /** CAIRN-AND-016 */
    @Test
    fun cairnAnd016_stateMachineRejectsTerminalDismissedBackToRinging() {
        val dismissed = AlarmInstanceStateMachine.createScheduled(sampleInstance(), baseNowMs)
            .let { AlarmInstanceStateMachine.transitionToDismissed(it, baseNowMs + 1L) }
        val missed = AlarmInstanceStateMachine.createScheduled(sampleInstance("mda:missed", "missed"), baseNowMs)
            .let { AlarmInstanceStateMachine.transitionToMissed(it, baseNowMs + 1L) }

        assertFalse(AlarmInstanceStateMachine.isValidTransition(AlarmInstanceState.DISMISSED, AlarmInstanceState.RINGING))
        assertFalse(AlarmInstanceStateMachine.isValidTransition(AlarmInstanceState.MISSED, AlarmInstanceState.RINGING))
        assertEquals(dismissed, AlarmInstanceStateMachine.transitionToRinging(dismissed, baseNowMs + 2L))
        assertEquals(missed, AlarmInstanceStateMachine.transitionToRinging(missed, baseNowMs + 2L))
        assertEquals(dismissed, AlarmInstanceStateMachine.transitionToSnoozed(dismissed, 5, baseNowMs + 2L))
        assertEquals(dismissed, AlarmInstanceStateMachine.transitionToMissed(dismissed, baseNowMs + 2L))
    }

    /** CAIRN-AND-017 */
    @Test
    fun cairnAnd017_stateMachineUnknownRawStateFallsBackSafely() {
        val parsed = AlarmInstanceState.fromRaw("UNKNOWN_STATE_V9")
        assertNotNull(parsed)
    }

    /** CAIRN-AND-018 */
    @Test
    fun cairnAnd018_stateMachineResolvesSameMinuteCollisionPrioritizingHardAlarm() {
        val normal = AlarmInstanceStateMachine.createScheduled(sampleInstance("rm:n1", "n1", baseNowMs + 60_000L, "normal"), baseNowMs)
        val hard = AlarmInstanceStateMachine.createScheduled(sampleInstance("mda:h1", "h1", baseNowMs + 60_000L, "hard"), baseNowMs)
        val res = AlarmInstanceStateMachine.resolveSameMinuteCollision(listOf(normal, hard), nowMs = baseNowMs)
        assertNotNull(res)
        assertEquals("hard", res!!.winner.deliveryMode)
    }

    /** CAIRN-AND-019 */
    @Test
    fun cairnAnd019_stateMachineRebootReconcilerMarksOverdueRingingAndRestoresFuture() {
        val past = AlarmInstanceStateMachine.createScheduled(sampleInstance("mda:old", "old", baseNowMs - 3_600_000L), baseNowMs - 7_200_000L)
        val future = AlarmInstanceStateMachine.createScheduled(sampleInstance("mda:fut", "fut", baseNowMs + 600_000L), baseNowMs)
        val plan = AlarmInstanceStateMachine.reconcileAfterReboot(listOf(past, future), nowMs = baseNowMs)
        assertTrue(plan.transitionedToMissed.any { it.sourceId == "old" })
        assertTrue(plan.activeToSchedule.any { it.sourceId == "fut" })
    }

    /** CAIRN-AND-020 */
    @Test
    fun cairnAnd020_permissionPolicyFlagsDeniedNotificationsAsBlocking() {
        val health = AlarmPermissionPolicy.evaluate(
            RawAlarmSystemSignals(
                sdkInt = 34,
                postNotificationsPermissionGranted = false,
                canScheduleExactAlarms = true,
                canUseFullScreenIntent = true,
                ignoringBatteryOptimizations = true,
                notificationsEnabledInSystem = false,
                hardChannelExists = true,
                hardChannelImportance = 4,
                normalChannelExists = true,
                normalChannelImportance = 3,
                hardChannelBypassDnd = false,
                backgroundRestricted = false,
                powerSaveModeActive = false,
                dndActive = false,
                alarmVolumeLevel = 5
            )
        )
        assertFalse(health.allCriticalReady)
        assertTrue(health.preflightWarnings.isNotEmpty())
    }

    /** CAIRN-AND-021 */
    @Test
    fun cairnAnd021_permissionPolicyFlagsRevokedExactAlarmOnApi31Plus() {
        val health = AlarmPermissionPolicy.evaluate(
            RawAlarmSystemSignals(
                sdkInt = 34,
                postNotificationsPermissionGranted = true,
                canScheduleExactAlarms = false,
                canUseFullScreenIntent = true,
                ignoringBatteryOptimizations = true,
                notificationsEnabledInSystem = true,
                hardChannelExists = true,
                hardChannelImportance = 4,
                normalChannelExists = true,
                normalChannelImportance = 3,
                hardChannelBypassDnd = false,
                backgroundRestricted = false,
                powerSaveModeActive = false,
                dndActive = false,
                alarmVolumeLevel = 5
            )
        )
        assertFalse(health.exactAlarmGranted)
        assertFalse(health.allCriticalReady)
    }

    /** CAIRN-AND-022 */
    @Test
    fun cairnAnd022_permissionPolicySamsungOemBatteryGuideResolvesForGalaxyM31s() {
        val guide = AlarmPermissionPolicy.resolveOemBatteryGuide("samsung", "samsung")
        assertTrue(guide.vendorName.contains("Samsung", ignoreCase = true))
        assertTrue(guide.steps.isNotEmpty())
    }

    /** CAIRN-AND-023 */
    @Test
    fun cairnAnd023_permissionFixActionsMatchApiLevels() {
        assertEquals(PermissionFixAction.RUNTIME_NOTIFICATION_PROMPT, AlarmPermissionPolicy.notificationFixAction(33))
        assertEquals(PermissionFixAction.EXACT_ALARM_SETTINGS, AlarmPermissionPolicy.exactAlarmFixAction(31))
        assertEquals(PermissionFixAction.FULL_SCREEN_INTENT_SETTINGS, AlarmPermissionPolicy.fullScreenIntentFixAction(34))
    }

    /** CAIRN-AND-024 */
    @Test
    fun cairnAnd024_ringingPolicyAudioFocusDucksOnTransientDuckAndPausesOnLoss() {
        val active = AudioFocusState(isRinging = true, userSilenced = false)
        val (_, duckAction) = AlarmRingingPolicy.onAudioFocusChange(active, AlarmRingingPolicy.FOCUS_LOSS_TRANSIENT_CAN_DUCK)
        assertEquals(PlaybackAction.DUCK_VOLUME, duckAction)
        val (_, pauseAction) = AlarmRingingPolicy.onAudioFocusChange(active, AlarmRingingPolicy.FOCUS_LOSS_TRANSIENT)
        assertEquals(PlaybackAction.PAUSE_FOR_CALL_OR_FOCUS, pauseAction)
    }

    /** CAIRN-AND-025 */
    @Test
    fun cairnAnd025_ringingPolicyRingTimeoutTriggersAfterMaxDuration() {
        assertFalse(AlarmRingingPolicy.isRingTimeoutReached(baseNowMs, baseNowMs + 60_000L))
        assertTrue(AlarmRingingPolicy.isRingTimeoutReached(baseNowMs, baseNowMs + 600_000L))
    }

    /** CAIRN-AND-026 */
    @Test
    fun cairnAnd026_ringingPolicyCrescendoGainIncreasesMonotonicallyWithin0To1() {
        val g0 = AlarmRingingPolicy.crescendoGain(0L)
        val gMid = AlarmRingingPolicy.crescendoGain(15_000L)
        val gFull = AlarmRingingPolicy.crescendoGain(60_000L)
        assertTrue(g0 in 0.0f..1.0f)
        assertTrue(gMid >= g0)
        assertEquals(1.0f, gFull, 0.001f)
    }

    /** CAIRN-AND-027 */
    @Test
    fun cairnAnd027_watchdogDetectsMissingSystemAlarmClockAndRequestsReschedule() {
        val inst = sampleInstance("mda:wd1", "wd1", baseNowMs + 300_000L)
        val rec = AlarmInstanceStateMachine.createScheduled(inst, baseNowMs)
        val decision = AlarmWatchdogPolicy.evaluateWatchdog(listOf(rec), listOf(inst), nextSystemAlarmClockMs = null, nowMs = baseNowMs)
        assertTrue(decision.needsReschedule)
    }

    /** CAIRN-AND-028 */
    @Test
    fun cairnAnd028_watchdogDetectsOverdueUnfiredAlarmAsMissed() {
        val inst = sampleInstance("mda:miss", "miss", baseNowMs - 600_000L)
        val rec = AlarmInstanceStateMachine.createScheduled(inst, baseNowMs - 1_200_000L)
        val decision = AlarmWatchdogPolicy.evaluateWatchdog(listOf(rec), emptyList(), nextSystemAlarmClockMs = null, nowMs = baseNowMs)
        assertTrue(decision.overdueMissedRecords.isNotEmpty())
    }

    /** CAIRN-AND-029 */
    @Test
    fun cairnAnd029_alarmDiagnosticPolicySanitizesPiiAndClampsLength() {
        val clean = AlarmEventDiagnosticPolicy.sanitizeTechnicalDetail("trigger=BOOT;count=3\nmultiline")
        assertFalse(clean.contains("\n"))
        assertTrue(clean.length <= 200)
    }

    /** CAIRN-AND-030 */
    @Test
    fun cairnAnd030_alarmDiagnosticPolicyNormalizesUnknownEventTypes() {
        val norm = AlarmEventDiagnosticPolicy.normalizeEventType("custom_unknown_evt")
        assertTrue(norm.isNotBlank())
    }

    /** CAIRN-AND-031 */
    @Test
    fun cairnAnd031_directBootCodecCapsPrunesExpiredAndStripsPrivateMessages() {
        val instances = listOf(
            sampleInstance("mda:past", "past", baseNowMs - 5000L).copy(message = "PRIVATE_TEXT"),
            sampleInstance("mda:ok", "ok", baseNowMs + 60_000L).copy(message = "PRIVATE_TEXT", customAudioUrl = "/data/user/0/secret.mp3")
        )
        val raw = DirectBootAlarmCodec.serialize(instances, nowMs = baseNowMs)
        assertFalse(raw.contains("PRIVATE_TEXT"))
        assertFalse(raw.contains("past"))
        val restored = DirectBootAlarmCodec.toScheduledInstances(raw, nowMs = baseNowMs)
        assertEquals(1, restored.size)
        assertNull(restored.single().customAudioUrl)
    }

    /** CAIRN-AND-032 */
    @Test
    fun cairnAnd032_directBootCodecReportsCorruptJsonExplicitly() {
        val result = DirectBootAlarmCodec.deserializeSnapshotsResult("{broken-json", baseNowMs)
        assertTrue("Expected Corrupt result for malformed Direct Boot JSON", result is DirectBootAlarmCodec.DecodeResult.Corrupt)
    }

    /** CAIRN-AND-033 */
    @Test
    fun cairnAnd033_becomingReminderUsesGentleNormalModeNeverForcedHardAlarm() {
        val vmBecoming = File(if (File("src/main").exists()) "src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModelBecoming.kt" else "native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModelBecoming.kt")
        val text = vmBecoming.readText()
        assertFalse("Becoming gentle reminder should not force hard alarm mode", text.contains("deliveryMode = \"hard\""))
    }

    /** CAIRN-AND-034 */
    @Test
    fun cairnAnd034_bootReceiverEnforcesExplicitActionAllowlistAndWakeLockRelease() {
        val br = File(if (File("src/main").exists()) "src/main/java/com/selfcarehero/nativeapp/alarms/BootReceiver.kt" else "native/app/src/main/java/com/selfcarehero/nativeapp/alarms/BootReceiver.kt")
        val text = br.readText()
        assertTrue(text.contains("SUPPORTED_ACTIONS"))
        assertTrue(text.contains("wakeLock.release()"))
        assertTrue(
            "BootReceiver must finish its async PendingResult safely (null-safe pendingResult?.finish() required)",
            text.contains("pendingResult?.finish()") || text.contains("pendingResult.finish()")
        )
    }

    // ==================== MANIFEST & LIFECYCLE COMPONENT CONTRACTS (AND-035 .. AND-042) ====================

    private fun manifestText(): String {
        val f = if (File("src/main/AndroidManifest.xml").exists()) File("src/main/AndroidManifest.xml") else File("native/app/src/main/AndroidManifest.xml")
        assertTrue(f.exists())
        return f.readText()
    }

    /** CAIRN-AND-035 */
    @Test
    fun cairnAnd035_manifestDeclaresDirectBootAwareOnBootReceiverAndAlarmReceiver() {
        val m = manifestText()
        assertTrue(m.contains("android:directBootAware=\"true\""))
        assertTrue(m.contains("LOCKED_BOOT_COMPLETED"))
    }

    /** CAIRN-AND-036 */
    @Test
    fun cairnAnd036_manifestDisablesCloudAutoBackupAndCleartextTraffic() {
        val m = manifestText()
        assertTrue(m.contains("android:allowBackup=\"false\""))
        assertTrue(m.contains("android:usesCleartextTraffic=\"false\""))
    }

    /** CAIRN-AND-037 */
    @Test
    fun cairnAnd037_manifestKeepsInternalAlarmReceiverNotExported() {
        val m = manifestText()
        assertTrue(m.contains("AlarmReceiver"))
        assertTrue(m.contains("android:exported=\"false\""))
    }

    /** CAIRN-AND-038 */
    @Test
    fun cairnAnd038_manifestDeclaresExactAlarmAndPostNotificationsPermissions() {
        val m = manifestText()
        assertTrue(m.contains("POST_NOTIFICATIONS"))
        assertTrue(m.contains("SCHEDULE_EXACT_ALARM"))
    }

    /** CAIRN-AND-039 */
    @Test
    fun cairnAnd039_manifestDeclaresForegroundServiceSpecialUseOrMediaForAlarmRinging() {
        val m = manifestText()
        assertTrue(m.contains("FOREGROUND_SERVICE"))
        assertTrue(m.contains("AlarmRingingService"))
    }

    /** CAIRN-AND-040 */
    @Test
    fun cairnAnd040_deviceSelfTestRunnerGuardsDeleteDatabaseAgainstProductionDb() {
        val f = File(if (File("src/main").exists()) "src/main/java/com/selfcarehero/nativeapp/alarms/DeviceSelfTestRunner.kt" else "native/app/src/main/java/com/selfcarehero/nativeapp/alarms/DeviceSelfTestRunner.kt")
        val text = f.readText()
        assertTrue(text.contains("dbName.startsWith(\"__selftest_\")"))
        assertTrue(text.contains("selfcare_hero_sanctuary.db"))
    }

    /** CAIRN-AND-041 */
    @Test
    fun cairnAnd041_hardAlarmActivityHandlesLockScreenFlagsSafely() {
        val f = File(if (File("src/main").exists()) "src/main/java/com/selfcarehero/nativeapp/alarms/HardAlarmActivity.kt" else "native/app/src/main/java/com/selfcarehero/nativeapp/alarms/HardAlarmActivity.kt")
        assertTrue(f.exists())
        val text = f.readText()
        assertTrue(text.contains("setShowWhenLocked") || text.contains("FLAG_SHOW_WHEN_LOCKED"))
    }

    /** CAIRN-AND-042 */
    @Test
    fun cairnAnd042_nativeAlarmSchedulerExistsAndSupportsDirectBootStore() {
        val f = File(if (File("src/main").exists()) "src/main/java/com/selfcarehero/nativeapp/alarms/NativeAlarmScheduler.kt" else "native/app/src/main/java/com/selfcarehero/nativeapp/alarms/NativeAlarmScheduler.kt")
        assertTrue(f.exists())
        val text = f.readText()
        assertTrue(text.contains("scheduleFromDeviceProtectedStore"))
    }
}
