package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AlarmPermissionPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmPermissionPolicyTest {

    private fun baselineSignals(sdkInt: Int) = AlarmPermissionPolicy.RawAlarmSystemSignals(
        sdkInt = sdkInt,
        postNotificationsPermissionGranted = true,
        canScheduleExactAlarms = true,
        canUseFullScreenIntent = true,
        ignoringBatteryOptimizations = true,
        notificationsEnabledInSystem = true,
        hardChannelExists = true,
        hardChannelImportance = AlarmPermissionPolicy.IMPORTANCE_HIGH,
        normalChannelExists = true,
        normalChannelImportance = AlarmPermissionPolicy.IMPORTANCE_HIGH,
        hardChannelBypassDnd = true,
        backgroundRestricted = false,
        powerSaveModeActive = false,
        dndActive = false,
        alarmVolumeLevel = 5
    )

    @Test
    fun android8To11RequiresNoRuntimeNotificationsOrExactAlarmOrFsiRevocation() {
        val signals = baselineSignals(sdkInt = 29).copy(
            postNotificationsPermissionGranted = false,
            canScheduleExactAlarms = false,
            canUseFullScreenIntent = false
        )
        val evaluated = AlarmPermissionPolicy.evaluate(signals)
        assertTrue(evaluated.notificationsGranted)
        assertFalse(evaluated.shouldPromptRuntimeNotifications)
        assertTrue(evaluated.exactAlarmGranted)
        assertTrue(evaluated.fullScreenIntentGranted)
        assertTrue(evaluated.allCriticalReady)
        assertNull(evaluated.recommendedPrimaryFix)
        assertEquals(8, evaluated.passedChecksCount)
    }

    @Test
    fun android12EnforcesExactAlarmsAndRoutesFixToExactAlarmSettings() {
        val deniedExact = baselineSignals(sdkInt = 31).copy(canScheduleExactAlarms = false)
        val evaluated = AlarmPermissionPolicy.evaluate(deniedExact)
        assertFalse(evaluated.exactAlarmGranted)
        assertFalse(evaluated.allCriticalReady)
        assertEquals(
            AlarmPermissionPolicy.PermissionFixAction.EXACT_ALARM_SETTINGS,
            evaluated.recommendedPrimaryFix
        )
        assertTrue(
            AlarmPermissionPolicy.quickTestWarningMessage(evaluated, 10, hardMode = true)
                .contains("Exact Alarms denied")
        )
    }

    @Test
    fun android13EnforcesRuntimePostNotifications() {
        val deniedNotifs = baselineSignals(sdkInt = 33).copy(postNotificationsPermissionGranted = false)
        val evaluated = AlarmPermissionPolicy.evaluate(deniedNotifs)
        assertFalse(evaluated.notificationsGranted)
        assertTrue(evaluated.shouldPromptRuntimeNotifications)
        assertEquals(
            AlarmPermissionPolicy.PermissionFixAction.RUNTIME_NOTIFICATION_PROMPT,
            evaluated.recommendedPrimaryFix
        )
        assertTrue(evaluated.preflightWarnings.any { it.contains("Notifications disabled") })
    }

    @Test
    fun android14And16EnforceFullScreenIntentChannelVolumeAndDnd() {
        val deniedFsi = baselineSignals(sdkInt = 36).copy(canUseFullScreenIntent = false)
        val evalFsi = AlarmPermissionPolicy.evaluate(deniedFsi)
        assertFalse(evalFsi.fullScreenIntentGranted)
        assertFalse(evalFsi.allCriticalReady)
        assertEquals(
            AlarmPermissionPolicy.PermissionFixAction.FULL_SCREEN_INTENT_SETTINGS,
            evalFsi.recommendedPrimaryFix
        )

        val mutedChannel = baselineSignals(sdkInt = 36).copy(hardChannelExists = false)
        val evalCh = AlarmPermissionPolicy.evaluate(mutedChannel)
        assertFalse(evalCh.hardChannelUsable)
        assertEquals(AlarmPermissionPolicy.PermissionFixAction.CHANNEL_SETTINGS, evalCh.recommendedPrimaryFix)

        val dndBlocked = baselineSignals(sdkInt = 36).copy(dndActive = true, hardChannelBypassDnd = false)
        val evalDnd = AlarmPermissionPolicy.evaluate(dndBlocked)
        assertFalse(evalDnd.dndHealthy)
        assertEquals(AlarmPermissionPolicy.PermissionFixAction.CHANNEL_SETTINGS, evalDnd.recommendedPrimaryFix)
    }

    @Test
    fun batterySaverIsHealthyOnlyWhenBatteryOptimizationIsIgnored() {
        val saverRestricted = baselineSignals(sdkInt = 35).copy(
            powerSaveModeActive = true,
            ignoringBatteryOptimizations = false
        )
        val evalRestricted = AlarmPermissionPolicy.evaluate(saverRestricted)
        assertFalse(evalRestricted.powerSaveHealthy)
        assertFalse(evalRestricted.batteryHealthy)

        val saverExempt = baselineSignals(sdkInt = 35).copy(
            powerSaveModeActive = true,
            ignoringBatteryOptimizations = true
        )
        val evalExempt = AlarmPermissionPolicy.evaluate(saverExempt)
        assertTrue(evalExempt.powerSaveHealthy)
        assertTrue(evalExempt.batteryHealthy)
    }

    @Test
    fun android11AndUpSurfacesUnusedAppHibernationWarningWhilePreserving8CoreChecks() {
        val hibernating = baselineSignals(sdkInt = 30).copy(unusedAppHibernationExempt = false)
        val eval = AlarmPermissionPolicy.evaluate(hibernating)
        assertFalse(eval.unusedAppHibernationExempt)
        assertEquals(8, eval.totalChecksCount)
        assertEquals(8, eval.passedChecksCount)
        assertTrue(eval.preflightWarnings.any { it.contains("Unused-app hibernation") })
        assertEquals(AlarmPermissionPolicy.PermissionFixAction.APP_DETAILS_SETTINGS, eval.recommendedPrimaryFix)

        val preAndroid11 = baselineSignals(sdkInt = 29).copy(unusedAppHibernationExempt = false)
        assertTrue(AlarmPermissionPolicy.evaluate(preAndroid11).unusedAppHibernationExempt)
    }
}
