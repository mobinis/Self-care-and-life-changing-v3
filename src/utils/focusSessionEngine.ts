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

export interface RestorativeBreakRecommendation {
  breakMinutes: number;
  urgency: 'light' | 'moderate' | 'essential';
  title: string;
  guidance: string;
  citation: string;
}

/**
 * Recommends an ultradian/vigilance restorative break proportional to focused session minutes.
 * Grounded in Kleitman (1963) Basic Rest-Activity Cycle (~90m peak / 20m recovery)
 * and Ariga & Lleras (2011) brief mental resets restoring sustained attention.
 */
export function getRestorativeBreakRecommendation(
  minutesCompleted: number
): RestorativeBreakRecommendation {
  const mins = Math.max(0, Math.round(minutesCompleted));
  if (mins >= 90) {
    return {
      breakMinutes: 20,
      urgency: 'essential',
      title: '20m Non-Screen Ultradian Recovery',
      guidance:
        'You exceeded a 90m ultradian crest. Step away from screens, hydrate, and walk or rest your eyes before the next cognitive sprint.',
      citation: 'Kleitman (1963) Basic Rest-Activity Cycle'
    };
  }
  if (mins >= 50) {
    return {
      breakMinutes: 15,
      urgency: 'moderate',
      title: '15m Physical & Visual Reset',
      guidance:
        'Stand up, look 20+ feet away to relax ocular accommodation, and stretch shoulders for 10–15 minutes.',
      citation: 'Ariga & Lleras (2011) Vigilance Decrement Reset'
    };
  }
  if (mins >= 20) {
    return {
      breakMinutes: 5,
      urgency: 'light',
      title: '5m Micro-Break & Posture Check',
      guidance:
        'Take two physiological sighs, roll your neck gently, and sip water before starting the next block.',
      citation: 'Ariga & Lleras (2011) Brief Task-Switch Reset'
    };
  }
  return {
    breakMinutes: 2,
    urgency: 'light',
    title: '2m Breath Reset',
    guidance: 'Brief exhale-emphasized breathing clears residual task-switching friction.',
    citation: 'Balban et al. (2023) Physiological Sigh'
  };
}

// === PERSISTED EPOCH WORK/REST TIMER ENGINE (1:1 Parity with Native FocusSessionEngine.kt) ===

import type {
  ActiveTimeBlockTimerSession,
  TimerFinalizedSummary,
  TimerPhase,
  TimerSessionSnapshot,
} from '../types';

export function formatDurationSeconds(totalSeconds: number): string {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const hours = Math.floor(safe / 3600);
  const mins = Math.floor((safe % 3600) / 60);
  const secs = safe % 60;
  if (hours > 0) {
    return `${hours}:${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
  }
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

export function startTimerSession(options: {
  linkedBlockId?: string | null;
  title?: string;
  category?: string;
  targetWorkMinutes?: number;
  shortRestMinutes?: number;
  variant?: 'minimum' | 'standard' | 'stretch';
  nowEpochMs?: number;
} = {}): ActiveTimeBlockTimerSession {
  const nowEpochMs = options.nowEpochMs ?? Date.now();
  const safeWorkMin = Math.max(1, Math.min(240, Math.round(options.targetWorkMinutes ?? 25)));
  const safeRestMin = Math.max(1, Math.min(60, Math.round(options.shortRestMinutes ?? 5)));
  const cleanVariant =
    options.variant && ['minimum', 'standard', 'stretch'].includes(options.variant)
      ? options.variant
      : 'standard';

  return {
    sessionId: `tbt_${nowEpochMs}`,
    linkedBlockId: options.linkedBlockId?.trim() || null,
    title: (options.title || '').trim() || 'Deep Focus Sprint',
    category: (options.category || '').trim() || 'deep-work',
    phase: 'work',
    prePausePhase: 'work',
    targetWorkSeconds: safeWorkMin * 60,
    targetRestSeconds: safeRestMin * 60,
    accumulatedWorkSeconds: 0,
    accumulatedPausedSeconds: 0,
    accumulatedRestSeconds: 0,
    phaseStartedAtEpochMs: nowEpochMs,
    startedAtEpochMs: nowEpochMs,
    extensionMinutesTotal: 0,
    interruptionsCount: 0,
    interruptionLog: [],
    activeVariant: cleanVariant,
    notes: null,
    recoveredFromRestart: false,
  };
}

function phaseDeltaSeconds(session: ActiveTimeBlockTimerSession, nowEpochMs: number): number {
  if (session.phase === 'ended' || session.phaseStartedAtEpochMs <= 0) return 0;
  const diff = Math.floor((nowEpochMs - session.phaseStartedAtEpochMs) / 1000);
  return Math.max(0, Math.min(12 * 3600, diff));
}

export function commitActivePhaseDelta(
  session: ActiveTimeBlockTimerSession,
  nowEpochMs: number = Date.now()
): ActiveTimeBlockTimerSession {
  const delta = phaseDeltaSeconds(session, nowEpochMs);
  if (session.phase === 'work') {
    return {
      ...session,
      accumulatedWorkSeconds: session.accumulatedWorkSeconds + delta,
      phaseStartedAtEpochMs: nowEpochMs,
    };
  }
  if (session.phase === 'paused') {
    return {
      ...session,
      accumulatedPausedSeconds: session.accumulatedPausedSeconds + delta,
      phaseStartedAtEpochMs: nowEpochMs,
    };
  }
  if (session.phase === 'short_rest' || session.phase === 'long_rest' || session.phase === 'custom_rest') {
    return {
      ...session,
      accumulatedRestSeconds: session.accumulatedRestSeconds + delta,
      phaseStartedAtEpochMs: nowEpochMs,
    };
  }
  return { ...session, phaseStartedAtEpochMs: nowEpochMs };
}

export function pauseTimerSession(
  session: ActiveTimeBlockTimerSession,
  nowEpochMs: number = Date.now()
): ActiveTimeBlockTimerSession {
  if (session.phase === 'paused' || session.phase === 'ended') return session;
  const committed = commitActivePhaseDelta(session, nowEpochMs);
  return {
    ...committed,
    prePausePhase: session.phase,
    phase: 'paused',
    phaseStartedAtEpochMs: nowEpochMs,
  };
}

export function resumeTimerSession(
  session: ActiveTimeBlockTimerSession,
  nowEpochMs: number = Date.now()
): ActiveTimeBlockTimerSession {
  if (session.phase !== 'paused') return session;
  const committed = commitActivePhaseDelta(session, nowEpochMs);
  const nextPhase: Exclude<TimerPhase, 'paused' | 'ended'> = ['work', 'short_rest', 'long_rest', 'custom_rest'].includes(
    session.prePausePhase
  )
    ? session.prePausePhase
    : 'work';
  return {
    ...committed,
    phase: nextPhase,
    phaseStartedAtEpochMs: nowEpochMs,
  };
}

export function startRestPhase(
  session: ActiveTimeBlockTimerSession,
  restKind: 'short_rest' | 'long_rest' | 'custom_rest' = 'short_rest',
  restMinutes: number = 5,
  nowEpochMs: number = Date.now()
): ActiveTimeBlockTimerSession {
  if (session.phase === 'ended') return session;
  const committed = commitActivePhaseDelta(session, nowEpochMs);
  const resolvedKind = ['short_rest', 'long_rest', 'custom_rest'].includes(restKind) ? restKind : 'short_rest';
  const defaultMins = resolvedKind === 'long_rest' ? 15 : resolvedKind === 'short_rest' ? 5 : restMinutes;
  const safeRestMins = Math.max(1, Math.min(90, Math.round(restMinutes > 0 ? restMinutes : defaultMins)));
  return {
    ...committed,
    phase: resolvedKind,
    prePausePhase: resolvedKind,
    targetRestSeconds: safeRestMins * 60,
    phaseStartedAtEpochMs: nowEpochMs,
  };
}

export function resumeWorkFromRest(
  session: ActiveTimeBlockTimerSession,
  nowEpochMs: number = Date.now()
): ActiveTimeBlockTimerSession {
  if (session.phase === 'ended') return session;
  const committed = commitActivePhaseDelta(session, nowEpochMs);
  return {
    ...committed,
    phase: 'work',
    prePausePhase: 'work',
    phaseStartedAtEpochMs: nowEpochMs,
  };
}

export function extendWorkSession(
  session: ActiveTimeBlockTimerSession,
  extraMinutes: number,
  nowEpochMs: number = Date.now()
): ActiveTimeBlockTimerSession {
  const safeExtra = Math.max(1, Math.min(120, Math.round(extraMinutes)));
  const committed = commitActivePhaseDelta(session, nowEpochMs);
  const resumed =
    committed.phase === 'paused'
      ? { ...committed, phase: 'work' as const, prePausePhase: 'work' as const }
      : committed;
  return {
    ...resumed,
    targetWorkSeconds: resumed.targetWorkSeconds + safeExtra * 60,
    extensionMinutesTotal: resumed.extensionMinutesTotal + safeExtra,
    phaseStartedAtEpochMs: nowEpochMs,
  };
}

export function switchToSmallerVersion(
  session: ActiveTimeBlockTimerSession,
  smallerMinutes: number = 15,
  smallerTitle?: string | null,
  nowEpochMs: number = Date.now()
): ActiveTimeBlockTimerSession {
  const committed = commitActivePhaseDelta(session, nowEpochMs);
  const maxTargetMins = Math.max(5, Math.floor(session.targetWorkSeconds / 60));
  const safeMin = Math.max(5, Math.min(maxTargetMins, Math.round(smallerMinutes)));
  const cleanTitle = smallerTitle?.trim() || committed.title;
  return {
    ...committed,
    title: cleanTitle,
    phase: 'work',
    prePausePhase: 'work',
    activeVariant: 'minimum',
    targetWorkSeconds: safeMin * 60,
    phaseStartedAtEpochMs: nowEpochMs,
  };
}

export function logTimerInterruption(
  session: ActiveTimeBlockTimerSession,
  reason: string,
  pauseTimer: boolean = true,
  nowEpochMs: number = Date.now()
): ActiveTimeBlockTimerSession {
  const cleanReason = reason.trim() || 'External interruption';
  const base = pauseTimer ? pauseTimerSession(session, nowEpochMs) : commitActivePhaseDelta(session, nowEpochMs);
  return {
    ...base,
    interruptionsCount: base.interruptionsCount + 1,
    interruptionLog: [...base.interruptionLog, cleanReason].slice(-15),
  };
}

export function recoverTimerSessionAfterRestart(
  session: ActiveTimeBlockTimerSession | null | undefined,
  nowEpochMs: number = Date.now()
): ActiveTimeBlockTimerSession | null {
  if (!session || session.phase === 'ended') return null;
  const committed = commitActivePhaseDelta(session, nowEpochMs);
  return {
    ...committed,
    recoveredFromRestart: true,
  };
}

export function computeTimerSnapshot(
  session: ActiveTimeBlockTimerSession,
  nowEpochMs: number = Date.now()
): TimerSessionSnapshot {
  const delta = phaseDeltaSeconds(session, nowEpochMs);
  const workSecs = session.accumulatedWorkSeconds + (session.phase === 'work' ? delta : 0);
  const pausedSecs = session.accumulatedPausedSeconds + (session.phase === 'paused' ? delta : 0);
  const isRestPhase =
    session.phase === 'short_rest' || session.phase === 'long_rest' || session.phase === 'custom_rest';
  const restSecs = session.accumulatedRestSeconds + (isRestPhase ? delta : 0);
  const totalSecs = workSecs + pausedSecs + restSecs;

  const activeElapsedForPhase = isRestPhase ? restSecs : workSecs;
  const targetForPhase = isRestPhase
    ? Math.max(60, session.targetRestSeconds)
    : Math.max(60, session.targetWorkSeconds);
  const rawRemaining = targetForPhase - activeElapsedForPhase;
  const isOvertime = rawRemaining < 0 && session.phase !== 'paused' && session.phase !== 'ended';
  const overtimeSecs = Math.max(0, -rawRemaining);
  const remainingSecs = Math.max(0, rawRemaining);

  const phaseLabel =
    session.phase === 'work'
      ? isOvertime
        ? 'Work · Overtime'
        : 'Active Work'
      : session.phase === 'short_rest'
      ? 'Short Rest'
      : session.phase === 'long_rest'
      ? 'Long Rest'
      : session.phase === 'custom_rest'
      ? 'Custom Rest'
      : session.phase === 'paused'
      ? 'Paused (not counted as work)'
      : 'Completed';

  const formattedRemaining = isOvertime ? `+${formatDurationSeconds(overtimeSecs)}` : formatDurationSeconds(remainingSecs);

  return {
    phase: session.phase,
    phaseLabel,
    workSeconds: workSecs,
    pausedSeconds: pausedSecs,
    restSeconds: restSecs,
    totalElapsedSeconds: totalSecs,
    phaseElapsedSeconds: activeElapsedForPhase,
    phaseTargetSeconds: targetForPhase,
    remainingSeconds: remainingSecs,
    isOvertime,
    overtimeSeconds: overtimeSecs,
    formattedRemaining,
    formattedWork: formatDurationSeconds(workSecs),
    formattedPaused: formatDurationSeconds(pausedSecs),
    formattedRest: formatDurationSeconds(restSecs),
    formattedTotal: formatDurationSeconds(totalSecs),
  };
}

export function finalizeTimerSession(
  session: ActiveTimeBlockTimerSession,
  options: {
    outcomeOverride?: 'completed' | 'partly_done' | 'interrupted' | 'overran' | 'cancelled' | null;
    notesOverride?: string | null;
    nowEpochMs?: number;
  } = {}
): TimerFinalizedSummary {
  const nowEpochMs = options.nowEpochMs ?? Date.now();
  const snap = computeTimerSnapshot(session, nowEpochMs);
  const plannedMins = Math.max(1, Math.floor(session.targetWorkSeconds / 60));
  const actualWorkMins = snap.workSeconds <= 0 ? 0 : Math.max(1, Math.floor((snap.workSeconds + 30) / 60));

  const validOutcomes = ['completed', 'partly_done', 'interrupted', 'overran', 'cancelled'] as const;
  const resolvedOutcome =
    options.outcomeOverride && validOutcomes.includes(options.outcomeOverride)
      ? options.outcomeOverride
      : session.extensionMinutesTotal > 0 || snap.workSeconds > session.targetWorkSeconds + 60
      ? 'overran'
      : actualWorkMins < plannedMins
      ? 'partly_done'
      : 'completed';

  return {
    linkedBlockId: session.linkedBlockId ?? null,
    title: session.title,
    actualWorkMinutes: actualWorkMins,
    plannedWorkMinutes: plannedMins,
    workSeconds: snap.workSeconds,
    pausedSeconds: snap.pausedSeconds,
    restSeconds: snap.restSeconds,
    totalElapsedSeconds: snap.totalElapsedSeconds,
    extensionMinutesTotal: session.extensionMinutesTotal,
    interruptionsCount: session.interruptionsCount,
    activeVariant: session.activeVariant,
    outcome: resolvedOutcome,
    notes: options.notesOverride?.trim() || session.notes || null,
  };
}


