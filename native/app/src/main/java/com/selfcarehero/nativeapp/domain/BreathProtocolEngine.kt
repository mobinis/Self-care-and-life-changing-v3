package com.selfcarehero.nativeapp.domain

enum class BreathTechniqueId(val id: String) {
    SIGH("sigh"),
    RESONANCE("resonance"),
    BOX("box"),
    FOUR_SEVEN_EIGHT("478");

    companion object {
        fun fromId(raw: String?): BreathTechniqueId {
            return entries.firstOrNull { it.id == raw } ?: SIGH
        }
    }
}

enum class BreathPhase(val label: String) {
    INHALE("Inhale"),
    TOP_UP_INHALE("Top-up Inhale"),
    HOLD("Hold"),
    EXHALE("Exhale"),
    PAUSE("Pause")
}

data class BreathStep(
    val phase: BreathPhase,
    val seconds: Int
)

data class BreathProtocol(
    val id: BreathTechniqueId,
    val shortLabel: String,
    val label: String,
    val timingLabel: String,
    val citation: String,
    val summary: String,
    val steps: List<BreathStep>
)

data class BreathStepState(
    val stepIndex: Int,
    val phase: BreathPhase,
    val secondsRemaining: Int,
    val cyclesCompleted: Int
)

data class BreathTickResult(
    val nextState: BreathStepState,
    val phaseChanged: Boolean,
    val cycleCompleted: Boolean
)

object BreathProtocolEngine {

    val BREATH_PROTOCOLS: Map<BreathTechniqueId, BreathProtocol> = linkedMapOf(
        BreathTechniqueId.SIGH to BreathProtocol(
            id = BreathTechniqueId.SIGH,
            shortLabel = "Cyclic Sigh",
            label = "Cyclic Sighing (2-1-6)",
            timingLabel = "Inhale 2s • Top-up 1s • Long Exhale 6s",
            citation = "Balban et al., Cell Reports Medicine (2023)",
            summary = "Double nasal inhale reinflates collapsed alveoli; extended exhale triggers vagal heart-rate slowing.",
            steps = listOf(
                BreathStep(BreathPhase.INHALE, 2),
                BreathStep(BreathPhase.TOP_UP_INHALE, 1),
                BreathStep(BreathPhase.EXHALE, 6),
                BreathStep(BreathPhase.PAUSE, 1)
            )
        ),
        BreathTechniqueId.RESONANCE to BreathProtocol(
            id = BreathTechniqueId.RESONANCE,
            shortLabel = "Resonance (5-5)",
            label = "Coherent Resonance (5-5)",
            timingLabel = "Inhale 5s • Exhale 5s",
            citation = "Jerath et al. (2006) • HRV Resonance",
            summary = "Steady ~6 breaths/min rhythm synchronizes respiratory sinus arrhythmia and blood-pressure baroreflex.",
            steps = listOf(
                BreathStep(BreathPhase.INHALE, 5),
                BreathStep(BreathPhase.EXHALE, 5)
            )
        ),
        BreathTechniqueId.BOX to BreathProtocol(
            id = BreathTechniqueId.BOX,
            shortLabel = "Box (4-4-4-4)",
            label = "Box Breathing (4-4-4-4)",
            timingLabel = "Inhale 4s • Hold 4s • Exhale 4s • Pause 4s",
            citation = "Paced attentional stabilization",
            summary = "Equal 4-second phases stabilize CO2 tolerance and attentional focus under cognitive pressure.",
            steps = listOf(
                BreathStep(BreathPhase.INHALE, 4),
                BreathStep(BreathPhase.HOLD, 4),
                BreathStep(BreathPhase.EXHALE, 4),
                BreathStep(BreathPhase.PAUSE, 4)
            )
        ),
        BreathTechniqueId.FOUR_SEVEN_EIGHT to BreathProtocol(
            id = BreathTechniqueId.FOUR_SEVEN_EIGHT,
            shortLabel = "Rest (4-7-8)",
            label = "Extended Exhale (4-7-8)",
            timingLabel = "Inhale 4s • Hold 7s • Exhale 8s",
            citation = "Parasympathetic down-regulation cadence",
            summary = "Long exhalation ratio supports evening wind-down and pre-sleep autonomic settling.",
            steps = listOf(
                BreathStep(BreathPhase.INHALE, 4),
                BreathStep(BreathPhase.HOLD, 7),
                BreathStep(BreathPhase.EXHALE, 8)
            )
        )
    )

    fun getBreathProtocol(id: BreathTechniqueId): BreathProtocol {
        return BREATH_PROTOCOLS[id] ?: BREATH_PROTOCOLS.getValue(BreathTechniqueId.SIGH)
    }

    fun createInitialBreathState(id: BreathTechniqueId): BreathStepState {
        val protocol = getBreathProtocol(id)
        val first = protocol.steps.firstOrNull() ?: BreathStep(BreathPhase.INHALE, 4)
        return BreathStepState(
            stepIndex = 0,
            phase = first.phase,
            secondsRemaining = first.seconds,
            cyclesCompleted = 0
        )
    }

    fun tickBreathState(state: BreathStepState, id: BreathTechniqueId): BreathTickResult {
        if (state.secondsRemaining > 1) {
            return BreathTickResult(
                nextState = state.copy(secondsRemaining = state.secondsRemaining - 1),
                phaseChanged = false,
                cycleCompleted = false
            )
        }
        val protocol = getBreathProtocol(id)
        val nextIndexRaw = state.stepIndex + 1
        val wrapped = nextIndexRaw >= protocol.steps.size
        val nextIndex = if (wrapped) 0 else nextIndexRaw
        val nextStep = protocol.steps[nextIndex]
        return BreathTickResult(
            nextState = BreathStepState(
                stepIndex = nextIndex,
                phase = nextStep.phase,
                secondsRemaining = nextStep.seconds,
                cyclesCompleted = if (wrapped) state.cyclesCompleted + 1 else state.cyclesCompleted
            ),
            phaseChanged = true,
            cycleCompleted = wrapped
        )
    }
}

object BreathSessionEngine {
    const val BREATH_EVENT_ID: String = "breath_pacer"
    const val DEFAULT_BREATH_XP: Int = 10

    fun recordCompletedCycle(
        state: AppState,
        xpReward: Int = DEFAULT_BREATH_XP,
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr()
    ): AppState {
        val safeXp = xpReward.coerceIn(1, 50)
        val record = EventRecord(
            t = nowMs,
            d = todayStr,
            n = BREATH_EVENT_ID,
            c = 1,
            x = safeXp
        )
        return state.copy(ev = state.ev + record)
    }
}
