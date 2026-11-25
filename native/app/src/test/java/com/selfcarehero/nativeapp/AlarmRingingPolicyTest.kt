package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AlarmRingingPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmRingingPolicyTest {

    @Test
    fun tenMinuteRingTimeoutTriggersOnlyAfterFullDuration() {
        val start = 1_700_000_000_000L
        assertFalse(
            AlarmRingingPolicy.isRingTimeoutReached(
                ringStartedAtMs = start,
                nowMs = start + 9 * 60_000L + 59_999L
            )
        )
        assertTrue(
            AlarmRingingPolicy.isRingTimeoutReached(
                ringStartedAtMs = start,
                nowMs = start + 10 * 60_000L
            )
        )
    }

    @Test
    fun transientAudioFocusLossPausesDuringPhoneCallAndResumesWhenCallEnds() {
        val ringing = AlarmRingingPolicy.AudioFocusState(isRinging = true, userSilenced = false)

        val (afterCallStarts, pauseAction) = AlarmRingingPolicy.onAudioFocusChange(
            ringing,
            AlarmRingingPolicy.FOCUS_LOSS_TRANSIENT
        )
        assertEquals(AlarmRingingPolicy.PlaybackAction.PAUSE_FOR_CALL_OR_FOCUS, pauseAction)
        assertTrue(afterCallStarts.pausedByTransientFocus)

        val (afterCallEnds, resumeAction) = AlarmRingingPolicy.onAudioFocusChange(
            afterCallStarts,
            AlarmRingingPolicy.FOCUS_GAIN
        )
        assertEquals(AlarmRingingPolicy.PlaybackAction.RESUME_FULL_PLAYBACK, resumeAction)
        assertFalse(afterCallEnds.pausedByTransientFocus)
    }

    @Test
    fun userSilencedAlarmDoesNotUnmuteOnFocusGain() {
        val silenced = AlarmRingingPolicy.AudioFocusState(
            isRinging = true,
            userSilenced = true,
            pausedByTransientFocus = false
        )
        val (afterTransient, actionPause) = AlarmRingingPolicy.onAudioFocusChange(
            silenced,
            AlarmRingingPolicy.FOCUS_LOSS_TRANSIENT
        )
        assertEquals(AlarmRingingPolicy.PlaybackAction.NONE, actionPause)

        val (_, actionGain) = AlarmRingingPolicy.onAudioFocusChange(
            afterTransient,
            AlarmRingingPolicy.FOCUS_GAIN
        )
        assertEquals(AlarmRingingPolicy.PlaybackAction.NONE, actionGain)
    }

    @Test
    fun duckingAndPermanentFocusLossAndChannelUsabilityBehaveStrictly() {
        val ringing = AlarmRingingPolicy.AudioFocusState(isRinging = true, userSilenced = false)
        val (ducked, duckAction) = AlarmRingingPolicy.onAudioFocusChange(
            ringing,
            AlarmRingingPolicy.FOCUS_LOSS_TRANSIENT_CAN_DUCK
        )
        assertEquals(AlarmRingingPolicy.PlaybackAction.DUCK_VOLUME, duckAction)
        assertTrue(ducked.duckedByFocus)

        val (_, stopAction) = AlarmRingingPolicy.onAudioFocusChange(
            ducked,
            AlarmRingingPolicy.FOCUS_LOSS
        )
        assertEquals(AlarmRingingPolicy.PlaybackAction.STOP_PLAYBACK, stopAction)

        val (_, ignoreAction) = AlarmRingingPolicy.onAudioFocusChange(ringing, 0)
        assertEquals(AlarmRingingPolicy.PlaybackAction.NONE, ignoreAction)

        assertEquals(0.15f, AlarmRingingPolicy.crescendoGain(-500L), 0.001f)
        assertEquals(0.15f, AlarmRingingPolicy.crescendoGain(0L), 0.001f)
        assertEquals(0.5f, AlarmRingingPolicy.crescendoGain(4_000L, 8_000L), 0.001f)
        assertEquals(1.0f, AlarmRingingPolicy.crescendoGain(12_000L, 8_000L), 0.001f)

        // Deleted (missing) or low-importance channels must fail usability
        assertFalse(AlarmRingingPolicy.isChannelImportanceUsable(channelExists = false, importance = 4, requiredMinImportance = 4))
        assertFalse(AlarmRingingPolicy.isChannelImportanceUsable(channelExists = true, importance = 2, requiredMinImportance = 4))
        assertTrue(AlarmRingingPolicy.isChannelImportanceUsable(channelExists = true, importance = 4, requiredMinImportance = 4))
    }
}
