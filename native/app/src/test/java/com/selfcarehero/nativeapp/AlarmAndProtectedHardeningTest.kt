package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.alarms.DirectBootAlarmCodec
import com.selfcarehero.nativeapp.domain.AlarmInstanceStateMachine
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.AlarmPermissionPolicy
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.PinAttemptLimiter
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import com.selfcarehero.nativeapp.domain.SelfTestEngine
import com.selfcarehero.nativeapp.domain.SelfTestStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class AlarmAndProtectedHardeningTest {

    private fun resolveMainFile(relativeFromMain: String): File {
        val candidates = listOf(
            File("src/main/$relativeFromMain"),
            File("app/src/main/$relativeFromMain"),
            File("native/app/src/main/$relativeFromMain")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate src/main/$relativeFromMain from ${File(".").absolutePath}")
    }

    @Test
    fun pinAttemptLimiterProgressionResetAndClockRollbackClamp() {
        val baseMs = 1_700_000_000_000L
        var state = PinLockoutState()

        // First 4 failures are free attempts before lockout kicks in.
        repeat(PinAttemptLimiter.FREE_ATTEMPTS_BEFORE_LOCKOUT) {
            state = PinAttemptLimiter.recordFailure(state, baseMs)
            assertFalse(PinAttemptLimiter.isLockedOut(state, baseMs))
            assertEquals(0L, PinAttemptLimiter.remainingCooldownMs(state, baseMs))
        }

        // 5th failure locks for 30s, 6th for 60s, 7th for 120s, 8th+ capped at MAX_LOCKOUT_MS (300s).
        state = PinAttemptLimiter.recordFailure(state, baseMs)
        assertEquals(30_000L, PinAttemptLimiter.remainingCooldownMs(state, baseMs))
        state = PinAttemptLimiter.recordFailure(state, baseMs)
        assertEquals(60_000L, PinAttemptLimiter.remainingCooldownMs(state, baseMs))
        state = PinAttemptLimiter.recordFailure(state, baseMs)
        assertEquals(120_000L, PinAttemptLimiter.remainingCooldownMs(state, baseMs))
        state = PinAttemptLimiter.recordFailure(state, baseMs)
        assertEquals(PinAttemptLimiter.MAX_LOCKOUT_MS, PinAttemptLimiter.remainingCooldownMs(state, baseMs))

        // Clock rollback (e.g., NTP/manual jump 2 days backwards) must never lock out beyond MAX_LOCKOUT_MS.
        val rolledBackNowMs = baseMs - 2 * 86_400_000L
        val clamped = PinAttemptLimiter.remainingCooldownMs(state, rolledBackNowMs)
        assertEquals(PinAttemptLimiter.MAX_LOCKOUT_MS, clamped)
        assertTrue(PinAttemptLimiter.remainingCooldownSeconds(state, rolledBackNowMs) <= 300)

        // Successful unlock resets attempts and lockout timer.
        val reset = PinAttemptLimiter.recordSuccess()
        assertEquals(0, reset.failedAttempts)
        assertEquals(0L, reset.lockedUntilEpochMs)
        assertFalse(PinAttemptLimiter.isLockedOut(reset, baseMs))
    }

    @Test
    fun directBootSnapshotRetainsRecentOverdueAlarmsAndDropsExpiredOnes() {
        val nowMs = 1_700_000_000_000L
        val tenMinAgoMs = nowMs - 10 * 60_000L
        val sixteenMinAgoMs = nowMs - (AlarmInstanceStateMachine.DEFAULT_MISSED_GRACE_MS + 60_000L)
        val fiveMinAheadMs = nowMs + 5 * 60_000L

        val instances = listOf(
            ScheduledAlarmInstance(
                uniqueKey = "overdue_10m",
                sourceId = "s1",
                sourceType = "multi_day_alarm",
                requestCode = 101,
                title = "Morning Medication",
                message = "Take meds",
                triggerAtEpochMs = tenMinAgoMs,
                deliveryMode = "hard"
            ),
            ScheduledAlarmInstance(
                uniqueKey = "expired_16m",
                sourceId = "s2",
                sourceType = "multi_day_alarm",
                requestCode = 102,
                title = "Too Old",
                message = "Expired",
                triggerAtEpochMs = sixteenMinAgoMs,
                deliveryMode = "normal"
            ),
            ScheduledAlarmInstance(
                uniqueKey = "future_5m",
                sourceId = "s3",
                sourceType = "alert_item",
                requestCode = 103,
                title = "Hydrate",
                message = "Drink water",
                triggerAtEpochMs = fiveMinAheadMs,
                deliveryMode = "normal"
            )
        )

        val snapshot = DirectBootAlarmCodec.buildSnapshot(instances, nowMs)
        val keys = snapshot.instances.map { it.uniqueKey }
        assertTrue("10m overdue alarm must survive reboot grace window", "overdue_10m" in keys)
        assertTrue("Future alarm must be preserved", "future_5m" in keys)
        assertFalse("Alarm past missed grace window must be dropped", "expired_16m" in keys)

        // Ensure sensitive message copy is scrubbed in DE storage snapshot.
        val hardEntry = snapshot.instances.first { it.uniqueKey == "overdue_10m" }
        assertEquals("Scheduled lock-screen alarm", hardEntry.message)
    }

    @Test
    fun oemBatteryGuideResolvesTailoredStepsForMajorVendors() {
        val samsung = AlarmPermissionPolicy.resolveOemBatteryGuide("Samsung", "samsung")
        assertTrue(samsung.hasAggressiveKiller)
        assertTrue(samsung.vendorName.contains("Samsung"))
        assertTrue(samsung.steps.any { it.contains("Never sleeping", ignoreCase = true) })

        val xiaomi = AlarmPermissionPolicy.resolveOemBatteryGuide("Xiaomi", "Redmi")
        assertTrue(xiaomi.hasAggressiveKiller)
        assertTrue(xiaomi.steps.any { it.contains("Autostart", ignoreCase = true) })

        val oneplus = AlarmPermissionPolicy.resolveOemBatteryGuide("OnePlus")
        assertTrue(oneplus.hasAggressiveKiller)
        assertTrue(oneplus.steps.isNotEmpty())

        val huawei = AlarmPermissionPolicy.resolveOemBatteryGuide("Huawei", "HONOR")
        assertTrue(huawei.hasAggressiveKiller)
        assertTrue(huawei.steps.any { it.contains("Manage manually", ignoreCase = true) })

        val vivo = AlarmPermissionPolicy.resolveOemBatteryGuide("vivo", "iQOO")
        assertTrue(vivo.hasAggressiveKiller)
        assertTrue(vivo.steps.isNotEmpty())

        val asus = AlarmPermissionPolicy.resolveOemBatteryGuide("asus")
        assertTrue(asus.hasAggressiveKiller)
        assertTrue(asus.steps.isNotEmpty())

        val motorola = AlarmPermissionPolicy.resolveOemBatteryGuide("motorola")
        assertFalse(motorola.hasAggressiveKiller)
        assertTrue(motorola.steps.isNotEmpty())

        val pixel = AlarmPermissionPolicy.resolveOemBatteryGuide("Google", "google")
        assertFalse(pixel.hasAggressiveKiller)
        assertTrue(pixel.steps.any { it.contains("Force Stop", ignoreCase = true) })

        val generic = AlarmPermissionPolicy.resolveOemBatteryGuide("Fairphone")
        assertTrue(generic.vendorName.contains("Fairphone"))
        assertTrue(generic.steps.isNotEmpty())
    }

    @Test
    fun selfTestEngineContractsAndNewGuardsPass() {
        val nowMs = 1_700_000_000_000L

        val pinResult = SelfTestEngine.runPinRoundTripTest(nowMs)
        assertEquals(pinResult.reason, SelfTestStatus.PASS, pinResult.status)

        val quotaFail = SelfTestEngine.evaluateRealSchedulingResult(
            canScheduleExact = true,
            pendingIntentCreated = true,
            expectedTriggerMs = nowMs + 3_600_000L,
            nextAlarmClockMs = nowMs + 3_600_000L,
            roomCopyPresent = true,
            directBootCopyPresent = true,
            cleanedUp = true,
            errorMessage = null,
            nowMs = nowMs,
            osQuotaHealthy = false
        )
        assertTrue(quotaFail.status != SelfTestStatus.PASS)

        val fullManifest = SelfTestEngine.ReceiverManifestSignals(
            hasBootCompleted = true,
            hasLockedBootCompleted = true,
            hasTimeSet = true,
            hasTimezoneChanged = true,
            hasPackageReplaced = true,
            bootReceiverDirectBootAware = true,
            alarmReceiverDirectBootAware = true,
            ringingServiceDirectBootAware = true,
            hardActivityDirectBootAware = true,
            hasExactAlarmStateChanged = true,
            hasQuickbootPowerOn = true,
            hasHtcQuickbootPowerOn = true,
            hasLocaleChanged = true,
            internalComponentsNotExported = true,
            ringingServiceMediaPlaybackFgs = true
        )
        assertEquals(
            SelfTestStatus.PASS,
            SelfTestEngine.evaluateReceiversAndDirectBoot(fullManifest, null, nowMs).status
        )
        assertEquals(
            SelfTestStatus.FAIL,
            SelfTestEngine.evaluateReceiversAndDirectBoot(
                fullManifest.copy(internalComponentsNotExported = false),
                null,
                nowMs
            ).status
        )
        assertEquals(
            SelfTestStatus.FAIL,
            SelfTestEngine.evaluateReceiversAndDirectBoot(
                fullManifest.copy(ringingServiceMediaPlaybackFgs = false),
                null,
                nowMs
            ).status
        )
        // Quickboot actions are optional OEM compatibility extras, not required for PASS.
        assertEquals(
            SelfTestStatus.PASS,
            SelfTestEngine.evaluateReceiversAndDirectBoot(
                fullManifest.copy(hasQuickbootPowerOn = false),
                null,
                nowMs
            ).status
        )

        val guided = SelfTestEngine.defaultGuidedTests()
        assertEquals(20, guided.size)
        assertEquals(20, guided.map { it.id }.toSet().size)
        assertTrue(guided.all { item -> item.questions.isNotEmpty() && item.questions.all { it.prompt.isNotBlank() } })

        val checklist = SelfTestEngine.defaultPhoneChecklist()
        assertEquals(18, checklist.size)
        assertEquals(18, checklist.map { it.id }.toSet().size)
        assertTrue(checklist.all { it.title.isNotBlank() && it.howTo.isNotBlank() })
    }

    @Test
    fun alarmMathHandlesDstSpringForwardFallBackLeapDayAndBackToBackAlarms() {
        val nyZone = ZoneId.of("America/New_York")

        // Back-to-back alarms 1 minute apart with minLeadMs = 0L must schedule the next minute, not skip it.
        val backToBack = MultiDayAlarm(
            id = "b2b",
            label = "Back to Back",
            times = listOf("08:00", "08:01"),
            intervalDays = 1,
            startDate = "2026-06-15",
            enabled = true
        )
        val atEight = LocalDateTime.of(LocalDate.of(2026, 6, 15), LocalTime.of(8, 0))
            .atZone(nyZone).toInstant().toEpochMilli()
        val nextB2B = AlarmNextTriggerCalculator.computeNextTriggerMs(
            alarm = backToBack,
            nowEpochMs = atEight,
            zoneId = nyZone,
            minLeadMs = 0L
        )
        val expectedEightOne = LocalDateTime.of(LocalDate.of(2026, 6, 15), LocalTime.of(8, 1))
            .atZone(nyZone).toInstant().toEpochMilli()
        assertEquals(expectedEightOne, nextB2B)

        // DST spring-forward gap (2026-03-08 02:30 does not exist in America/New_York).
        val springAlarm = MultiDayAlarm(
            id = "spring",
            label = "Spring Gap",
            times = listOf("02:30"),
            intervalDays = 1,
            startDate = "2026-03-08",
            enabled = true
        )
        val beforeSpring = LocalDateTime.of(LocalDate.of(2026, 3, 8), LocalTime.of(1, 30))
            .atZone(nyZone).toInstant().toEpochMilli()
        val springTrigger = AlarmNextTriggerCalculator.computeNextTriggerMs(
            alarm = springAlarm,
            nowEpochMs = beforeSpring,
            zoneId = nyZone
        )
        assertNotNull(springTrigger)
        assertTrue(springTrigger!! > beforeSpring)

        // DST fall-back overlap (2026-11-01 01:30 occurs twice in America/New_York).
        val fallAlarm = MultiDayAlarm(
            id = "fall",
            label = "Fall Overlap",
            times = listOf("01:30"),
            intervalDays = 1,
            startDate = "2026-11-01",
            enabled = true
        )
        val beforeFall = LocalDateTime.of(LocalDate.of(2026, 11, 1), LocalTime.of(0, 30))
            .atZone(nyZone).toInstant().toEpochMilli()
        val fallTrigger = AlarmNextTriggerCalculator.computeNextTriggerMs(
            alarm = fallAlarm,
            nowEpochMs = beforeFall,
            zoneId = nyZone
        )
        assertNotNull(fallTrigger)
        val fallZdt = Instant.ofEpochMilli(fallTrigger!!).atZone(nyZone)
        assertEquals(LocalDate.of(2026, 11, 1), fallZdt.toLocalDate())
        assertEquals(LocalTime.of(1, 30), fallZdt.toLocalTime())

        // Leap day (2028-02-29).
        val leapAlarm = MultiDayAlarm(
            id = "leap",
            label = "Leap Day",
            times = listOf("09:00"),
            intervalDays = 1,
            startDate = "2028-02-29",
            targetDate = "2028-02-29",
            enabled = true
        )
        val feb28 = LocalDateTime.of(LocalDate.of(2028, 2, 28), LocalTime.of(12, 0))
            .atZone(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val leapTrigger = AlarmNextTriggerCalculator.computeNextTriggerMs(
            alarm = leapAlarm,
            nowEpochMs = feb28,
            zoneId = ZoneId.of("UTC")
        )
        assertNotNull(leapTrigger)
        assertEquals(LocalDate.of(2028, 2, 29), Instant.ofEpochMilli(leapTrigger!!).atZone(ZoneId.of("UTC")).toLocalDate())
    }

    @Test
    fun hardenedAlarmAndStorageSourceContractsHold() {
        val ringingSrc = resolveMainFile("java/com/selfcarehero/nativeapp/alarms/AlarmRingingService.kt").readText()
        val startRingingIdx = ringingSrc.indexOf("private fun startRinging(")
        assertTrue("startRinging method must exist", startRingingIdx >= 0)
        val fgIdx = ringingSrc.indexOf("ServiceCompat.startForeground(", startRingingIdx)
        val wakeIdx = ringingSrc.indexOf("acquireRingingWakeLock(", startRingingIdx)
        val playerIdx = ringingSrc.indexOf("AlarmKlaxonPlayer.start(", startRingingIdx)
        assertTrue("startForeground must be called inside startRinging", fgIdx > startRingingIdx)
        assertTrue("startForeground must run before acquireRingingWakeLock", wakeIdx > fgIdx)
        assertTrue("startForeground must run before AlarmKlaxonPlayer.start", playerIdx > fgIdx)

        val schedulerSrc = resolveMainFile("java/com/selfcarehero/nativeapp/alarms/NativeAlarmScheduler.kt").readText()
        assertTrue(schedulerSrc.contains("MAX_ACTIVE_OS_ALARMS"))
        assertTrue(schedulerSrc.contains("fun isCairnAlarmClock("))
        assertTrue(schedulerSrc.contains("fun ownedNextAlarmClockTriggerMs("))
        assertTrue(schedulerSrc.contains("loadEventsResult()"))
        assertTrue(schedulerSrc.contains("clearEventsMatching("))

        val deStoreSrc = resolveMainFile("java/com/selfcarehero/nativeapp/alarms/DeviceProtectedAlarmStore.kt").readText()
        assertTrue(deStoreSrc.contains("AtomicFile("))
        assertTrue("writeAtomic should use AtomicFile(storeFile) for crash-safe writes", deStoreSrc.contains("AtomicFile(storeFile)"))

        val backupSrc = resolveMainFile("java/com/selfcarehero/nativeapp/importexport/BackupSafManager.kt").readText()
        assertTrue(backupSrc.contains("AtomicFile("))

        val klaxonSrc = resolveMainFile("java/com/selfcarehero/nativeapp/alarms/AlarmKlaxonPlayer.kt").readText()
        assertTrue(klaxonSrc.contains("elapsedRealtime()"))

        val receiverSrc = resolveMainFile("java/com/selfcarehero/nativeapp/alarms/AlarmReceiver.kt").readText()
        assertTrue(receiverSrc.contains("excludeFiredKeys"))

        val dupFile = File("native/app/src/main/java/com/selfcarehero/nativeapp/domain/CopilotRoutingAndBreathEngine.kt")
        val dupFileAlt = File("app/src/main/java/com/selfcarehero/nativeapp/domain/CopilotRoutingAndBreathEngine.kt")
        val dupFileAlt2 = File("src/main/java/com/selfcarehero/nativeapp/domain/CopilotRoutingAndBreathEngine.kt")
        assertFalse("Duplicate CopilotRoutingAndBreathEngine.kt must stay deleted", dupFile.exists() || dupFileAlt.exists() || dupFileAlt2.exists())
    }
}
