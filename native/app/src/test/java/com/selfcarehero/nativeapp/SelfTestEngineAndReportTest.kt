package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy
import com.selfcarehero.nativeapp.domain.ChecklistStatus
import com.selfcarehero.nativeapp.domain.FeatureTestRegistryEngine
import com.selfcarehero.nativeapp.domain.GuidedAnswer
import com.selfcarehero.nativeapp.domain.PersistedSelfTestState
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SelfTestDeviceInfoSnapshot
import com.selfcarehero.nativeapp.domain.SelfTestEngine
import com.selfcarehero.nativeapp.domain.SelfTestFixAction
import com.selfcarehero.nativeapp.domain.SelfTestInspectorSnapshot
import com.selfcarehero.nativeapp.domain.SelfTestStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class SelfTestEngineAndReportTest {

    private val now = 1_763_550_000_000L

    private fun sampleDeviceInfo() = SelfTestDeviceInfoSnapshot(
        versionName = "3.0.0",
        versionCode = 3L,
        androidRelease = "16",
        sdkInt = 36,
        manufacturer = "Google",
        model = "Pixel 9",
        timeZoneId = "UTC",
        localeTag = "en-US",
        buildInfoLine = "Cairn Native · v3.0.0 (3) · 2026-11-25T12:00:00Z · test1234"
    )

    @Test
    fun catalogsContainAllRequiredAutoDeepFeatureTourGuidedAndChecklistCounts() {
        val state = PersistedSelfTestState()
        assertEquals(13, state.autoResults.size)
        assertEquals(20, state.deepAlarmResults.size)
        assertEquals(32, state.featureCoverage.size)
        assertEquals(8, state.screenTourResults.size)
        assertEquals(20, state.guidedTests.size)
        assertEquals(4, state.guidedTests.first { it.id == SelfTestEngine.GUIDED_GD01_SCREEN_ON }.questions.size)
        assertEquals(18, state.checklist.size)

        val summary = SelfTestEngine.computeSummary(state)
        assertEquals(0, summary.passed)
        assertEquals(0, summary.failed)
        assertEquals(111, summary.needMe)
        assertEquals("32 features: 0 covered, 32 NOT COVERED; 0 passed, 0 failed, 111 need me", summary.fullChecklistHeadline)
    }

    @Test
    fun inMemoryCryptoPinAndExtendedAlarmMathSelfTestsPass() {
        val backupRes = SelfTestEngine.runEncryptedBackupMemoryTest(now, iterations = 10_000)
        assertEquals(SelfTestStatus.PASS, backupRes.status)

        val pinRes = SelfTestEngine.runPinRoundTripTest(now)
        assertEquals(SelfTestStatus.PASS, pinRes.status)

        val mathRes = SelfTestEngine.runAlarmMathCasesOnDevice(now)
        assertEquals(SelfTestStatus.PASS, mathRes.status)

        val extendedMathRes = SelfTestEngine.runExtendedAlarmMathCasesOnDevice(now)
        assertEquals(SelfTestStatus.PASS, extendedMathRes.status)
        assertTrue(extendedMathRes.reason.contains("9/9 cases exact"))
    }

    @Test
    fun featureTestRegistryCoversAll32ParityFeaturesAndFlagsUncoveredHonest() = runBlocking {
        val results = FeatureTestRegistryEngine.executeAllFeatureChecks(
            nowMs = now,
            cryptoIterations = 10_000
        )
        assertEquals(32, results.size)
        val summary = FeatureTestRegistryEngine.summarize(results)
        assertEquals(32, summary.totalCount)
        assertEquals(32, summary.coveredCount)
        val failedDetails = results.filter { it.status != SelfTestStatus.PASS }
            .joinToString("; ") { "${it.id}=${it.detail}" }
        assertEquals("Failed features: $failedDetails", 32, summary.passedCount)
        assertEquals(0, summary.failedCount)
        assertTrue("Uncovered features found: ${summary.uncoveredIds}", summary.uncoveredIds.isEmpty())

        // Simulate one feature uncovered -> verify meter and report explicitly flag NOT COVERED
        val simulatedGap = results.mapIndexed { idx, item ->
            if (idx == 5) item.copy(covered = false, status = SelfTestStatus.NOT_RUN, detail = "NOT COVERED") else item
        }
        val gapSummary = FeatureTestRegistryEngine.summarize(simulatedGap)
        assertEquals(31, gapSummary.coveredCount)
        assertEquals(listOf(results[5].id), gapSummary.uncoveredIds)
        val gapReport = SelfTestEngine.formatCopyReport(
            deviceInfo = sampleDeviceInfo(),
            state = PersistedSelfTestState(featureCoverage = simulatedGap),
            events = emptyList(),
            nowMs = now,
            zoneId = ZoneId.of("UTC")
        )
        assertTrue(gapReport.contains("32 features: 31 covered, 1 NOT COVERED"))
        assertTrue(gapReport.contains("${results[5].id} (NOT COVERED)"))
    }

    @Test
    fun legacySelfTestJsonWithoutNewSection2FieldsLoadsCleanlyViaMerge() {
        val legacyJson = """
            {
              "lastAutoRunAtMs": $now,
              "autoResults": [],
              "guidedTests": [],
              "checklist": [
                {"id": "${SelfTestEngine.CHECKLIST_C01_REBOOT_BEFORE_UNLOCK}", "number": 1, "title": "Old", "howTo": "Old", "status": "PASS", "note": "", "updatedAtMs": $now}
              ]
            }
        """.trimIndent()
        val decoded = SanctuaryJson.decodeFromString(PersistedSelfTestState.serializer(), legacyJson)
        val merged = SelfTestEngine.mergeWithCatalog(decoded)
        assertEquals(13, merged.autoResults.size)
        assertEquals(20, merged.deepAlarmResults.size)
        assertEquals(32, merged.featureCoverage.size)
        assertEquals(8, merged.screenTourResults.size)
        assertEquals(20, merged.guidedTests.size)
        assertEquals(18, merged.checklist.size)
        assertEquals(ChecklistStatus.PASS, merged.checklist.first().status)
    }

    @Test
    fun realSchedulingDecisionHandlesPassMaskedErrorAndMissingExact() {
        val pass = SelfTestEngine.evaluateRealSchedulingResult(
            canScheduleExact = true,
            pendingIntentCreated = true,
            expectedTriggerMs = now + 3_600_000L,
            nextAlarmClockMs = now + 3_600_500L,
            roomCopyPresent = true,
            directBootCopyPresent = true,
            cleanedUp = true,
            errorMessage = null,
            nowMs = now
        )
        assertEquals(SelfTestStatus.PASS, pass.status)

        val masked = SelfTestEngine.evaluateRealSchedulingResult(
            canScheduleExact = true,
            pendingIntentCreated = true,
            expectedTriggerMs = now + 3_600_000L,
            nextAlarmClockMs = now + 600_000L,
            roomCopyPresent = true,
            directBootCopyPresent = true,
            cleanedUp = true,
            errorMessage = null,
            nowMs = now
        )
        assertEquals(SelfTestStatus.NEEDS_ATTENTION, masked.status)

        val noExact = SelfTestEngine.evaluateRealSchedulingResult(
            canScheduleExact = false,
            pendingIntentCreated = true,
            expectedTriggerMs = now + 3_600_000L,
            nextAlarmClockMs = null,
            roomCopyPresent = true,
            directBootCopyPresent = true,
            cleanedUp = true,
            errorMessage = null,
            nowMs = now
        )
        assertEquals(SelfTestStatus.NEEDS_ATTENTION, noExact.status)
        assertEquals(SelfTestFixAction.OPEN_EXACT_ALARM_SETTINGS, noExact.fixAction)

        val missingDirectBoot = SelfTestEngine.evaluateRealSchedulingResult(
            canScheduleExact = true,
            pendingIntentCreated = true,
            expectedTriggerMs = now + 3_600_000L,
            nextAlarmClockMs = now + 3_600_000L,
            roomCopyPresent = true,
            directBootCopyPresent = false,
            cleanedUp = true,
            errorMessage = null,
            nowMs = now
        )
        assertEquals(SelfTestStatus.FAIL, missingDirectBoot.status)

        val couldNotRun = SelfTestEngine.evaluateRealSchedulingResult(
            canScheduleExact = false,
            pendingIntentCreated = false,
            expectedTriggerMs = now + 3_600_000L,
            nextAlarmClockMs = null,
            roomCopyPresent = false,
            directBootCopyPresent = false,
            cleanedUp = true,
            errorMessage = "SecurityException",
            nowMs = now
        )
        assertEquals(SelfTestStatus.COULD_NOT_RUN, couldNotRun.status)
    }

    @Test
    fun permissionsAndReceiverEvaluatorsIdentifyExactBlockersAndNeverFakePass() {
        val baseSignals = SelfTestEngine.PermissionAuditSignals(
            sdkInt = 35,
            exactAlarmGranted = true,
            notificationsGranted = true,
            systemNotificationsEnabled = true,
            fullScreenIntentGranted = true,
            hardChannelUsable = true,
            normalChannelUsable = true,
            hardBypassDnd = true,
            ignoringBatteryOptimizations = true,
            backgroundRestricted = false,
            alarmVolumeLevel = 5,
            alarmVolumeMax = 7,
            dndActive = false,
            powerSaveActive = false
        )
        assertEquals(SelfTestStatus.PASS, SelfTestEngine.evaluatePermissionsAndSettings(baseSignals, now).status)

        val noExact = SelfTestEngine.evaluatePermissionsAndSettings(
            baseSignals.copy(exactAlarmGranted = false),
            now
        )
        assertEquals(SelfTestStatus.FAIL, noExact.status)
        assertEquals(SelfTestFixAction.OPEN_EXACT_ALARM_SETTINGS, noExact.fixAction)

        val zeroVol = SelfTestEngine.evaluatePermissionsAndSettings(
            baseSignals.copy(alarmVolumeLevel = 0),
            now
        )
        assertEquals(SelfTestStatus.NEEDS_ATTENTION, zeroVol.status)
        assertEquals(SelfTestFixAction.OPEN_SOUND_SETTINGS, zeroVol.fixAction)

        val fullReceivers = SelfTestEngine.ReceiverManifestSignals(
            hasBootCompleted = true,
            hasLockedBootCompleted = true,
            hasTimeSet = true,
            hasTimezoneChanged = true,
            hasPackageReplaced = true,
            bootReceiverDirectBootAware = true,
            alarmReceiverDirectBootAware = true,
            ringingServiceDirectBootAware = true,
            hardActivityDirectBootAware = true,
            hasExactAlarmStateChanged = true
        )
        assertEquals(SelfTestStatus.PASS, SelfTestEngine.evaluateReceiversAndDirectBoot(fullReceivers, null, now).status)
        assertEquals(
            SelfTestStatus.FAIL,
            SelfTestEngine.evaluateReceiversAndDirectBoot(fullReceivers.copy(hasLockedBootCompleted = false), null, now).status
        )
        assertEquals(
            SelfTestStatus.FAIL,
            SelfTestEngine.evaluateReceiversAndDirectBoot(fullReceivers.copy(hasExactAlarmStateChanged = false), null, now).status
        )
        assertEquals(
            SelfTestStatus.COULD_NOT_RUN,
            SelfTestEngine.evaluateReceiversAndDirectBoot(null, "NameNotFoundException", now).status
        )
    }

    @Test
    fun reboot3MinLogEvaluatorDetectsFiredAndRescheduleEvents() {
        val armedAt = now - 200_000L
        val target = now - 20_000L
        val events = listOf(
            AlarmEventDiagnosticPolicy.DiagnosticEventRow(
                timestampMs = now - 10_000L,
                alarmId = "boot_receiver",
                eventType = AlarmEventDiagnosticPolicy.EVENT_RESCHEDULED,
                detail = "trigger=TIME_SET"
            ),
            AlarmEventDiagnosticPolicy.DiagnosticEventRow(
                timestampMs = now - 90_000L,
                alarmId = "boot_receiver",
                eventType = AlarmEventDiagnosticPolicy.EVENT_RESCHEDULED,
                detail = "trigger=LOCKED_BOOT_COMPLETED;directBoot=1"
            ),
            AlarmEventDiagnosticPolicy.DiagnosticEventRow(
                timestampMs = now - 60_000L,
                alarmId = "boot_receiver",
                eventType = AlarmEventDiagnosticPolicy.EVENT_RESCHEDULED,
                detail = "trigger=BOOT_COMPLETED;directBoot=1"
            ),
            AlarmEventDiagnosticPolicy.DiagnosticEventRow(
                timestampMs = target + 200L,
                alarmId = "__selftest_reboot_3m",
                eventType = AlarmEventDiagnosticPolicy.EVENT_FIRED,
                detail = "mode=hard"
            )
        )
        val result = SelfTestEngine.evaluateReboot3MinLog(armedAt, target, events, now, ZoneId.of("UTC"))
        assertTrue(result.contains("FIRED after reboot"))
        assertTrue(result.contains("LockedBoot=true;Boot=true"))
    }

    @Test
    fun summaryAndCopyReportCapAt100EventsIncludeCrashTailAndExcludePersonalNotes() {
        val autoUpdated = SelfTestEngine.defaultAutoCatalog().mapIndexed { idx, item ->
            when (idx) {
                0, 1, 2 -> item.copy(status = SelfTestStatus.PASS, reason = "ok", checkedAtMs = now)
                3 -> item.copy(status = SelfTestStatus.FAIL, reason = "broken", checkedAtMs = now)
                else -> item.copy(status = SelfTestStatus.COULD_NOT_RUN, reason = "n/a", checkedAtMs = now)
            }
        }
        val guidedUpdated = SelfTestEngine.defaultGuidedTests().map { g ->
            when (g.id) {
                SelfTestEngine.GUIDED_GD01_SCREEN_ON -> g.copy(
                    questions = g.questions.map { it.copy(answer = GuidedAnswer.YES, answeredAtMs = now) }
                )
                SelfTestEngine.GUIDED_GD18_VIBRATION -> g.copy(
                    questions = g.questions.map { it.copy(answer = GuidedAnswer.NO, answeredAtMs = now) }
                )
                else -> g
            }
        }
        val checklistUpdated = SelfTestEngine.defaultPhoneChecklist().mapIndexed { idx, c ->
            when (idx) {
                0 -> c.copy(status = ChecklistStatus.PASS, note = "SECRET_PERSONAL_JOURNAL_TEXT_123", updatedAtMs = now)
                else -> c
            }
        }
        val state = PersistedSelfTestState(
            lastAutoRunAtMs = now,
            autoResults = autoUpdated,
            guidedTests = guidedUpdated,
            checklist = checklistUpdated,
            lastCrashSummary = "Crashed on screen: insights"
        )
        val summary = SelfTestEngine.computeSummary(state)
        assertEquals(5, summary.passed) // 3 auto + 1 guided + 1 checklist
        assertEquals(2, summary.failed) // 1 auto + 1 guided
        assertEquals(104, summary.needMe) // 9 auto + 20 deep + 32 features + 8 tour + 18 guided + 17 checklist
        assertEquals("5 passed, 2 failed, 104 need me", summary.headline)

        val events = (1..135).map { idx ->
            AlarmEventDiagnosticPolicy.DiagnosticEventRow(
                timestampMs = now - idx * 1000L,
                alarmId = "mda_$idx",
                eventType = AlarmEventDiagnosticPolicy.EVENT_SCHEDULED,
                detail = "seq=$idx"
            )
        }
        val report = SelfTestEngine.formatCopyReport(
            deviceInfo = sampleDeviceInfo(),
            state = state,
            events = events,
            nowMs = now,
            zoneId = ZoneId.of("UTC"),
            maxEvents = 100
        )
        assertTrue(report.startsWith(sampleDeviceInfo().resolvedBuildInfoLine()))
        assertTrue(report.contains("5 passed, 2 failed, 104 need me"))
        assertTrue(report.contains("Deep Alarm Tests AD1-AD20 (20)"))
        assertTrue(report.contains("Last 100 Alarm Events"))
        assertTrue(report.contains("Crashed on screen: insights"))
        assertTrue(report.contains("mda_100"))
        assertFalse(report.contains("mda_101"))
        assertFalse(report.contains("SECRET_PERSONAL_JOURNAL_TEXT_123"))
        assertTrue(report.contains("hasNote=true"))
    }

    @Test
    fun driftSummaryMarkdownAndJsonReportsIncludeInspectorAndExcludePii() {
        val checklistUpdated = SelfTestEngine.defaultPhoneChecklist().mapIndexed { idx, item ->
            if (idx == 0) item.copy(status = ChecklistStatus.PASS, note = "PRIVATE_DIARY_SECRET_XYZ", updatedAtMs = now)
            else item
        }
        val state = PersistedSelfTestState(
            lastAutoRunAtMs = now,
            checklist = checklistUpdated
        )
        val inspector = SelfTestInspectorSnapshot(
            capturedAtMs = now,
            nextSystemAlarmClockMs = now + 60_000L,
            watchdogStates = listOf("ENQUEUED"),
            activeRoomInstances = listOf("mda_1 [SCHEDULED / hard] @ ${now + 60_000L}"),
            directBootInstanceCount = 1,
            directBootKeys = listOf("mda_1"),
            pendingSnoozeCount = 0,
            recentDriftSummary = "2 sample(s): latest=42ms, avg=30ms, range=18..42ms"
        )
        val events = listOf(
            AlarmEventDiagnosticPolicy.DiagnosticEventRow(
                timestampMs = now - 5_000L,
                alarmId = "__selftest_matrix_hard_5s",
                eventType = AlarmEventDiagnosticPolicy.EVENT_FIRED,
                detail = "mode=hard;sourceType=test;plannedMs=${now - 5_042L};driftMs=42"
            ),
            AlarmEventDiagnosticPolicy.DiagnosticEventRow(
                timestampMs = now - 20_000L,
                alarmId = "mda_1",
                eventType = AlarmEventDiagnosticPolicy.EVENT_FIRED,
                detail = "mode=hard;sourceType=multi_day_alarm;plannedMs=${now - 20_018L};driftMs=18"
            )
        )

        val driftSummary = SelfTestEngine.summarizeRecentTriggerDrift(events)
        assertTrue(driftSummary.contains("2 sample(s)"))
        assertTrue(driftSummary.contains("latest=42ms"))
        assertTrue(driftSummary.contains("avg=30ms"))

        val md = SelfTestEngine.formatMarkdownReport(
            deviceInfo = sampleDeviceInfo(),
            state = state,
            events = events,
            inspector = inspector,
            nowMs = now,
            zoneId = ZoneId.of("UTC")
        )
        assertTrue(md.contains("# Cairn Native Diagnostics Report"))
        assertTrue(md.contains("Live Schedule Inspector"))
        assertTrue(md.contains("1) Deep Alarm Tests AD1-AD20"))
        assertTrue(md.contains("2) Feature Coverage Table"))
        assertTrue(md.contains("driftMs=42"))
        assertFalse(md.contains("PRIVATE_DIARY_SECRET_XYZ"))

        val json = SelfTestEngine.formatJsonReport(
            deviceInfo = sampleDeviceInfo(),
            state = state,
            events = events,
            inspector = inspector,
            nowMs = now,
            zoneId = ZoneId.of("UTC")
        )
        assertTrue(json.contains("\"zeroPii\": true"))
        assertTrue(json.contains("\"directBootInstanceCount\": 1"))
        assertTrue(json.contains("driftMs=42"))
        assertFalse(json.contains("PRIVATE_DIARY_SECRET_XYZ"))
    }
}
