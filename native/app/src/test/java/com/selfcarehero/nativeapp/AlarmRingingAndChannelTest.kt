package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AlarmFocusAction
import com.selfcarehero.nativeapp.domain.AlarmRingingPolicy
import com.selfcarehero.nativeapp.domain.ChannelHealthDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmRingingAndChannelTest {

    @Test
    fun audioFocusHandlesPhoneCallsDuckingAndGain() {
        assertEquals(
            AlarmFocusAction.PAUSE_FOR_CALL_OR_LOSS,
            AlarmRingingPolicy.resolveAudioFocusChange(AlarmRingingPolicy.FOCUS_LOSS_TRANSIENT)
        )
        assertEquals(
            AlarmFocusAction.PAUSE_FOR_CALL_OR_LOSS,
            AlarmRingingPolicy.resolveAudioFocusChange(AlarmRingingPolicy.FOCUS_LOSS)
        )
        assertEquals(
            AlarmFocusAction.DUCK_VOLUME,
            AlarmRingingPolicy.resolveAudioFocusChange(AlarmRingingPolicy.FOCUS_LOSS_TRANSIENT_CAN_DUCK)
        )
        assertEquals(
            AlarmFocusAction.RESUME_VOLUME,
            AlarmRingingPolicy.resolveAudioFocusChange(AlarmRingingPolicy.FOCUS_GAIN)
        )
        assertEquals(
            AlarmFocusAction.IGNORE,
            AlarmRingingPolicy.resolveAudioFocusChange(0)
        )
    }

    @Test
    fun volumeRampAndDuckMultiplierRespectBounds() {
        assertEquals(0.15f, AlarmRingingPolicy.computeEffectiveVolume(0.0f, isDucked = false), 0.001f)
        assertEquals(1.0f, AlarmRingingPolicy.computeEffectiveVolume(1.5f, isDucked = false), 0.001f)
        assertEquals(0.20f, AlarmRingingPolicy.computeEffectiveVolume(1.0f, isDucked = true), 0.001f)
        assertEquals(0.05f, AlarmRingingPolicy.computeEffectiveVolume(0.15f, isDucked = true), 0.001f)
    }

    @Test
    fun ringTimeoutTriggersAtTenMinutes() {
        val start = 1_800_000_000_000L
        assertEquals(10 * 60_000L, AlarmRingingPolicy.DEFAULT_RING_TIMEOUT_MS)
        assertFalse(AlarmRingingPolicy.hasTimedOut(start, start + 9 * 60_000L + 59_999L))
        assertTrue(AlarmRingingPolicy.hasTimedOut(start, start + 10 * 60_000L))
    }

    @Test
    fun notificationChannelHealthDetectsMissingAndDemotedChannels() {
        assertEquals(
            ChannelHealthDecision.NEEDS_RECREATE,
            AlarmRingingPolicy.evaluateChannelHealth(channelExists = false, importance = 0)
        )
        assertEquals(
            ChannelHealthDecision.BLOCKED_OR_DEMOTED,
            AlarmRingingPolicy.evaluateChannelHealth(channelExists = true, importance = 0)
        )
        assertEquals(
            ChannelHealthDecision.BLOCKED_OR_DEMOTED,
            AlarmRingingPolicy.evaluateChannelHealth(channelExists = true, importance = 2)
        )
        assertEquals(
            ChannelHealthDecision.USABLE,
            AlarmRingingPolicy.evaluateChannelHealth(channelExists = true, importance = AlarmRingingPolicy.IMPORTANCE_HIGH)
        )
    }
}
