package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AlarmHealthInputs
import com.selfcarehero.nativeapp.domain.AlarmPermissionEvaluator
import com.selfcarehero.nativeapp.domain.AlarmPermissionFixAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmPermissionEvaluatorTest {

    private fun healthyInputs(sdkInt: Int = 36) = AlarmHealthInputs(
        sdkInt = sdkInt,
        notificationsRuntimeGranted = true,
        systemNotificationsEnabled = true,
        hardChannelUsable = true,
        normalChannelUsable = true,
        hardChannelBypassDnd = true,
        exactAlarmGranted = true,
        fullScreenIntentGranted = true,
        ignoringBatteryOptimizations = true,
        backgroundRestricted = false,
        powerSaveModeActive = false,
        dndActive = false,
        alarmVolumeLevel = 5,
        alarmVolumeMax = 7
    )

    @Test
    fun healthyAndroid16DevicePassesAllEightChecks() {
        val result = AlarmPermissionEvaluator.evaluate(healthyInputs(sdkInt = 36))
        assertEquals(8, result.totalChecksCount)
        assertEquals(8, result.passedChecksCount)
        assertTrue(result.allCriticalReady)
        assertTrue(result.preflightWarnings.isEmpty())
    }

    @Test
    fun android8IgnoresApi33To34RuntimeChecks() {
        val api26 = healthyInputs(sdkInt = 26).copy(
            notificationsRuntimeGranted = false,
            exactAlarmGranted = false,
            fullScreenIntentGranted = false
        )
        val result = AlarmPermissionEvaluator.evaluate(api26)
        assertTrue(result.allCriticalReady)
        assertEquals(8, result.passedChecksCount)
    }

    @Test
    fun flagsExactAlarmFullScreenNotifAndZeroVolumeWithExpectedFixActions() {
        val broken = healthyInputs(sdkInt = 35).copy(
            notificationsRuntimeGranted = false,
            hardChannelUsable = false,
            exactAlarmGranted = false,
            fullScreenIntentGranted = false,
            dndActive = true,
            hardChannelBypassDnd = false,
            alarmVolumeLevel = 0
        )
        val result = AlarmPermissionEvaluator.evaluate(broken)
        assertFalse(result.allCriticalReady)
        assertEquals(4, result.preflightWarnings.size)

        val byId = result.items.associateBy { it.id }
        assertEquals(AlarmPermissionFixAction.REQUEST_POST_NOTIFICATIONS, byId["post_notifications"]?.fixAction)
        assertEquals(AlarmPermissionFixAction.OPEN_HARD_CHANNEL_SETTINGS, byId["notification_channels"]?.fixAction)
        assertEquals(AlarmPermissionFixAction.OPEN_EXACT_ALARM_SETTINGS, byId["exact_alarms"]?.fixAction)
        assertEquals(AlarmPermissionFixAction.OPEN_FULL_SCREEN_INTENT_SETTINGS, byId["full_screen_intent"]?.fixAction)
        assertEquals(AlarmPermissionFixAction.OPEN_SOUND_SETTINGS, byId["alarm_volume"]?.fixAction)
    }

    @Test
    fun normalChannelFailureRoutesToNormalChannelSettingsWhenHardChannelIsOk() {
        val inputs = healthyInputs(sdkInt = 34).copy(normalChannelUsable = false)
        val result = AlarmPermissionEvaluator.evaluate(inputs)
        val channelRow = result.items.first { it.id == "notification_channels" }
        assertFalse(channelRow.isHealthy)
        assertEquals(AlarmPermissionFixAction.OPEN_NORMAL_CHANNEL_SETTINGS, channelRow.fixAction)
        // Hard alarms still remain critical-ready when only normal reminder channel is lowered
        assertTrue(result.allCriticalReady)
    }
}
