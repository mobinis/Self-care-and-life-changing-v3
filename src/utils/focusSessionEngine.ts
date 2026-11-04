export type FocusSessionPreset = 'pomodoro' | 'deep_sprint' | 'ultradian' | 'custom';
export type FocusSessionOutcome = 'completed' | 'partly_done' | 'interrupted';
export type FocusSessionStatus = 'idle' | 'running' | 'paused' | 'ended';

export interface FocusChecklistItem {
  id: string;
  text: string;
  completed: boolean;
}

export interface FocusSessionState {
  title: string;
  category: string;
  targetMinutes: number;
  remainingSeconds: number;
  status: FocusSessionStatus;
  checklist: FocusChecklistItem[];
  notes: string;
  linkedBlockId?: string | null;
  startedAt?: number | null;
  endedAt?: number | null;
  outcome?: FocusSessionOutcome | null;
}

export const FOCUS_PRESET_CONFIGS: Record<
  FocusSessionPreset,
  { label: string; minutes: number; icon: string; description: string }
> = {
  pomodoro: {
    label: 'Pomodoro',
    minutes: 25,
    icon: '🍅',
    description: 'High-intensity 25m sprint for rapid execution and task clearing.'
  },
  deep_sprint: {
    label: 'Deep Sprint',
    minutes: 45,
    icon: '⚡',
    description: 'Deep cognitive immersion for complex programming, writing, or analysis.'
  },
  ultradian: {
    label: 'Ultradian Flow',
    minutes: 90,
    icon: '🌊',
    description: 'Full 90m biological ultradian rhythm for peak creative flow.'
  },
  custom: {
    label: 'Custom Block',
    minutes: 30,
    icon: '⏱️',
    description: 'Custom duration matched directly to your scheduled block.'
  }
};

/**
 * Calculates XP and coins earned based on duration and session outcome.
 */
export function calculateFocusRewards(
  durationMinutes: number,
  outcome: FocusSessionOutcome
): { xp: number; coins: number } {
  const baseMinutes = Math.max(5, durationMinutes);

  if (outcome === 'completed') {
    // 1 XP per 2 minutes + 15 completion bonus
    const xp = Math.min(60, Math.round(baseMinutes * 0.5) + 15);
    const coins = Math.min(10, Math.max(3, Math.round(baseMinutes / 15)));
    return { xp, coins };
  }

  if (outcome === 'partly_done') {
    const xp = Math.max(5, Math.round(baseMinutes * 0.3));
    const coins = Math.max(1, Math.round(baseMinutes / 30));
    return { xp, coins };
  }

  // Interrupted
  return { xp: 5, coins: 0 };
}

export interface PlannedVsActualComparison {
  plannedDurationMinutes: number;
  actualDurationMinutes: number;
  differenceMinutes: number; // actual - planned (e.g. 45 - 60 = -15)
  differenceLabel: string;   // e.g. "15m under planned duration"
  outcome: string;
  notes: string;
}

/**
 * Computes strictly separated planned vs actual execution statistics.
 * Conforms to mandatory BloomQuest specification:
 * Difference = actualDuration - plannedDuration.
 * Missing actual data is NEVER treated as zero.
 * Early finish does NOT rewrite planned time or invent explanations.
 */
export function computePlannedVsActualComparison(
  plannedDurationMinutes: number,
  actualDurationMinutes: number,
  outcome: string = 'completed',
  userNotes?: string | null
): PlannedVsActualComparison {
  const diff = actualDurationMinutes - plannedDurationMinutes;
  let diffLabel = 'On schedule';
  if (diff < 0) {
    diffLabel = `${Math.abs(diff)}m under planned duration`;
  } else if (diff > 0) {
    diffLabel = `${diff}m over planned duration`;
  }

  return {
    plannedDurationMinutes,
    actualDurationMinutes,
    differenceMinutes: diff,
    differenceLabel: diffLabel,
    outcome: outcome || 'completed',
    notes: userNotes && userNotes.trim().length > 0 ? userNotes.trim() : 'None'
  };
}

/**
 * Evaluates default focus outcome suggestion based on session completion.
 * Note: Per core design specification, outcome is a user-confirmed fact;
 * shorter duration alone does NOT downgrade a finished task to partly_done.
 */
export function evaluateFocusOutcome(
  elapsedSeconds: number,
  targetSeconds: number,
  isExplicitlyFinished: boolean = false
): FocusSessionOutcome {
  if (targetSeconds <= 0 || isExplicitlyFinished) return 'completed';
  const ratio = elapsedSeconds / targetSeconds;

  if (ratio >= 0.9) return 'completed';
  if (ratio >= 0.3) return 'partly_done';
  return 'interrupted';
}

/**
 * Formats seconds into MM:SS display string.
 */
export function formatTimeRemaining(seconds: number): string {
  const safeSeconds = Math.max(0, Math.floor(seconds));
  const mins = Math.floor(safeSeconds / 60);
  const secs = safeSeconds % 60;
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

/**
 * Initializes a new FocusSessionState object.
 */
export function createInitialFocusSession(
  title: string = 'Deep Focus Sprint',
  durationMinutes: number = 25,
  options: {
    category?: string;
    linkedBlockId?: string | null;
    initialChecklist?: string[];
  } = {}
): FocusSessionState {
  const { category = 'deep-work', linkedBlockId = null, initialChecklist = [] } = options;

  return {
    title,
    category,
    targetMinutes: durationMinutes,
    remainingSeconds: durationMinutes * 60,
    status: 'idle',
    checklist: initialChecklist.map((text, idx) => ({
      id: `item_${Date.now()}_${idx}`,
      text,
      completed: false
    })),
    notes: '',
    linkedBlockId,
    startedAt: null,
    endedAt: null,
    outcome: null
  };
}
