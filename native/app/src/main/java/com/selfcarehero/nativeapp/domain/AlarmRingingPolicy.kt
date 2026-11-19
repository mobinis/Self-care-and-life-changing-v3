package com.selfcarehero.nativeapp.domain

/**
 * Pure JVM-testable ringing lifecycle, timeout, audio focus, and channel health rules
 * referenced by AlarmRingingService, AlarmKlaxonPlayer, and AlarmChannelManager.
 */
object AlarmRingingPolicy {
    const val MAX_RING_DURATION_MS: Long = 10 * 60_000L
    const val DEFAULT_CRESCENDO_MS: Long = 8_000L
    const val DEFAULT_SNOOZE_MINUTES: Int = 10

    // Standard Android AudioManager constants mirrored so unit tests do not depend on android.media
    const val FOCUS_GAIN = 1
    const val FOCUS_LOSS = -1
    const val FOCUS_LOSS_TRANSIENT = -2
    const val FOCUS_LOSS_TRANSIENT_CAN_DUCK = -3

    enum class PlaybackAction {
        NONE,
        PAUSE_FOR_CALL_OR_FOCUS,
        DUCK_VOLUME,
        RESUME_FULL_PLAYBACK,
        STOP_PLAYBACK
    }

    data class AudioFocusState(
        val isRinging: Boolean,
        val userSilenced: Boolean,
        val pausedByTransientFocus: Boolean = false,
        val duckedByFocus: Boolean = false
    )

    fun onAudioFocusChange(
        state: AudioFocusState,
        focusChange: Int
    ): Pair<AudioFocusState, PlaybackAction> {
        if (!state.isRinging) {
            return state.copy(pausedByTransientFocus = false, duckedByFocus = false) to PlaybackAction.NONE
        }
        return when (focusChange) {
            FOCUS_LOSS_TRANSIENT -> {
                if (state.userSilenced) {
                    state to PlaybackAction.NONE
                } else {
                    state.copy(
                        pausedByTransientFocus = true,
                        duckedByFocus = false
                    ) to PlaybackAction.PAUSE_FOR_CALL_OR_FOCUS
                }
            }
            FOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                if (state.userSilenced || state.pausedByTransientFocus) {
                    state to PlaybackAction.NONE
                } else {
                    state.copy(duckedByFocus = true) to PlaybackAction.DUCK_VOLUME
                }
            }
            FOCUS_LOSS -> {
                state.copy(
                    pausedByTransientFocus = false,
                    duckedByFocus = false
                ) to PlaybackAction.STOP_PLAYBACK
            }
            FOCUS_GAIN -> {
                val shouldResume = !state.userSilenced && (state.pausedByTransientFocus || state.duckedByFocus)
                state.copy(
                    pausedByTransientFocus = false,
                    duckedByFocus = false
                ) to if (shouldResume) PlaybackAction.RESUME_FULL_PLAYBACK else PlaybackAction.NONE
            }
            else -> state to PlaybackAction.NONE
        }
    }

    fun isRingTimeoutReached(
        ringStartedAtMs: Long,
        nowMs: Long,
        maxRingDurationMs: Long = MAX_RING_DURATION_MS
    ): Boolean {
        if (ringStartedAtMs <= 0L || maxRingDurationMs <= 0L) return false
        return (nowMs - ringStartedAtMs) >= maxRingDurationMs
    }

    fun crescendoGain(
        elapsedMs: Long,
        crescendoDurationMs: Long = DEFAULT_CRESCENDO_MS,
        minGain: Float = 0.15f
    ): Float {
        if (crescendoDurationMs <= 0L) return 1.0f
        val raw = elapsedMs.coerceAtLeast(0L).toFloat() / crescendoDurationMs.toFloat()
        return raw.coerceIn(minGain, 1.0f)
    }

    /**
     * Evaluates whether a notification channel exists and meets minimum importance.
     * Note: Android users can delete or mute a channel; missing (`null`) channels are NOT usable.
     */
    fun isChannelImportanceUsable(
        channelExists: Boolean,
        importance: Int,
        requiredMinImportance: Int
    ): Boolean {
        if (!channelExists) return false
        return importance >= requiredMinImportance
    }
}
