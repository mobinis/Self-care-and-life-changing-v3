export type BreathTechniqueId = 'sigh' | 'box' | '478' | 'resonance';

export type BreathPhase = 'Inhale' | 'Top-up Inhale' | 'Hold' | 'Exhale' | 'Pause';

export interface BreathProtocol {
  id: BreathTechniqueId;
  shortLabel: string;
  label: string;
  timingLabel: string;
  citation: string;
  summary: string;
  steps: Array<{ phase: BreathPhase; seconds: number }>;
}

export const BREATH_PROTOCOLS: Record<BreathTechniqueId, BreathProtocol> = {
  sigh: {
    id: 'sigh',
    shortLabel: 'Cyclic Sigh',
    label: 'Cyclic Sighing (2-1-6)',
    timingLabel: 'Inhale 2s • Top-up 1s • Long Exhale 6s',
    citation: 'Balban et al., Cell Reports Medicine (2023)',
    summary: 'Double nasal inhale reinflates collapsed alveoli; extended exhale triggers vagal heart-rate slowing.',
    steps: [
      { phase: 'Inhale', seconds: 2 },
      { phase: 'Top-up Inhale', seconds: 1 },
      { phase: 'Exhale', seconds: 6 },
      { phase: 'Pause', seconds: 1 },
    ],
  },
  resonance: {
    id: 'resonance',
    shortLabel: 'Resonance (5-5)',
    label: 'Coherent Resonance (5-5)',
    timingLabel: 'Inhale 5s • Exhale 5s',
    citation: 'Jerath et al. (2006) · HRV Resonance',
    summary: 'Steady ~6 breaths/min rhythm synchronizes respiratory sinus arrhythmia and blood-pressure baroreflex.',
    steps: [
      { phase: 'Inhale', seconds: 5 },
      { phase: 'Exhale', seconds: 5 },
    ],
  },
  box: {
    id: 'box',
    shortLabel: 'Box (4-4-4-4)',
    label: 'Box Breathing (4-4-4-4)',
    timingLabel: 'Inhale 4s • Hold 4s • Exhale 4s • Pause 4s',
    citation: 'Paced attentional stabilization',
    summary: 'Equal 4-second phases stabilize CO₂ tolerance and attentional focus under cognitive pressure.',
    steps: [
      { phase: 'Inhale', seconds: 4 },
      { phase: 'Hold', seconds: 4 },
      { phase: 'Exhale', seconds: 4 },
      { phase: 'Pause', seconds: 4 },
    ],
  },
  '478': {
    id: '478',
    shortLabel: 'Rest (4-7-8)',
    label: 'Extended Exhale (4-7-8)',
    timingLabel: 'Inhale 4s • Hold 7s • Exhale 8s',
    citation: 'Parasympathetic down-regulation cadence',
    summary: 'Long exhalation ratio supports evening wind-down and pre-sleep autonomic settling.',
    steps: [
      { phase: 'Inhale', seconds: 4 },
      { phase: 'Hold', seconds: 7 },
      { phase: 'Exhale', seconds: 8 },
    ],
  },
};

export function getBreathProtocol(id: BreathTechniqueId): BreathProtocol {
  return BREATH_PROTOCOLS[id] ?? BREATH_PROTOCOLS.sigh;
}

export interface BreathStepState {
  stepIndex: number;
  phase: BreathPhase;
  secondsRemaining: number;
  cyclesCompleted: number;
}

export function createInitialBreathState(id: BreathTechniqueId): BreathStepState {
  const protocol = getBreathProtocol(id);
  const first = protocol.steps[0];
  return {
    stepIndex: 0,
    phase: first.phase,
    secondsRemaining: first.seconds,
    cyclesCompleted: 0,
  };
}

export function tickBreathState(
  state: BreathStepState,
  id: BreathTechniqueId
): { nextState: BreathStepState; phaseChanged: boolean; cycleCompleted: boolean } {
  if (state.secondsRemaining > 1) {
    return {
      nextState: {
        ...state,
        secondsRemaining: state.secondsRemaining - 1,
      },
      phaseChanged: false,
      cycleCompleted: false,
    };
  }

  const protocol = getBreathProtocol(id);
  const nextIndexRaw = state.stepIndex + 1;
  const wrapped = nextIndexRaw >= protocol.steps.length;
  const nextIndex = wrapped ? 0 : nextIndexRaw;
  const nextStep = protocol.steps[nextIndex];

  return {
    nextState: {
      stepIndex: nextIndex,
      phase: nextStep.phase,
      secondsRemaining: nextStep.seconds,
      cyclesCompleted: wrapped ? state.cyclesCompleted + 1 : state.cyclesCompleted,
    },
    phaseChanged: true,
    cycleCompleted: wrapped,
  };
}
