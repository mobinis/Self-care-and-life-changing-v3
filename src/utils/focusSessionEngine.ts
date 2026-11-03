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

/**
 * Evaluates outcome based on completion percentage.
 */
export function evaluateFocusOutcome(
  elapsedSeconds: number,
  targetSeconds: number
): FocusSessionOutcome {
  if (targetSeconds <= 0) return 'completed';
  const ratio = elapsedSeconds / targetSeconds;

  if (ratio >= 0.9) return 'completed';
  if (ratio >= 0.4) return 'partly_done';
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
