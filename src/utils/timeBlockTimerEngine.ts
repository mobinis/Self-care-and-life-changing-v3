import type { ActiveTimeBlockTimerSession } from '../types';

export interface TimerSessionSnapshot {
  phase: ActiveTimeBlockTimerSession['phase'];
  phaseLabel: string;
  workSeconds: number;
  pausedSeconds: number;
  restSeconds: number;
  totalElapsedSeconds: number;
  phaseElapsedSeconds: number;
  phaseTargetSeconds: number;
  remainingSeconds: number;
  isOvertime: boolean;
  overtimeSeconds: number;
  formattedRemaining: string;
  formattedWork: string;
  formattedPaused: string;
  formattedRest: string;
  formattedTotal: string;
}

export interface TimerFinalizedSummary {
  linkedBlockId: string | null;
  title: string;
  actualWorkMinutes: number;
  plannedWorkMinutes: number;
  workSeconds: number;
  pausedSeconds: number;
  restSeconds: number;
  totalElapsedSeconds: number;
  extensionMinutesTotal: number;
  interruptionsCount: number;
  activeVariant: 'minimum' | 'standard' | 'stretch';
  outcome: 'completed' | 'partly_done' | 'interrupted' | 'overran' | 'cancelled';
  notes: string | null;
}

const VALID_VARIANTS = new Set(['minimum', 'standard', 'stretch']);
const VALID_ACTIVE_PHASES = new Set(['work', 'short_rest', 'long_rest', 'custom_rest']);
const VALID_REST_KINDS = new Set(['short_rest', 'long_rest', 'custom_rest']);
const VALID_FINAL_OUTCOMES = new Set(['completed', 'partly_done', 'interrupted', 'overran', 'cancelled']);

function clampInt(val: number, minVal: number, maxVal: number): number {
  if (!Number.isFinite(val)) return minVal;
  return Math.max(minVal, Math.min(maxVal, Math.round(val)));
}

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

export function startSession(params: {
  linkedBlockId?: string | null;
  title?: string;
  category?: string;
  targetWorkMinutes?: number;
  shortRestMinutes?: number;
  variant?: string;
  nowEpochMs?: number;
} = {}): ActiveTimeBlockTimerSession {
  const nowEpochMs = params.nowEpochMs ?? Date.now();
  const safeWorkMin = clampInt(params.targetWorkMinutes ?? 25, 1, 240);
  const safeRestMin = clampInt(params.shortRestMinutes ?? 5, 1, 60);
  const rawVariant = (params.variant || 'standard').trim().toLowerCase();
  const cleanVariant = (VALID_VARIANTS.has(rawVariant) ? rawVariant : 'standard') as
    | 'minimum'
    | 'standard'
    | 'stretch';

  return {
    sessionId: `tbt_${nowEpochMs}`,
    linkedBlockId: params.linkedBlockId && params.linkedBlockId.trim() ? params.linkedBlockId : null,
    title: params.title?.trim() || 'Deep Focus Sprint',
    category: params.category?.trim() || 'deep-work',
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

function phaseDeltaSeconds(
  session: ActiveTimeBlockTimerSession,
  nowEpochMs: number,
  monotonicElapsedDeltaSeconds?: number | null
): number {
  if (session.phase === 'ended') return 0;
  if (typeof monotonicElapsedDeltaSeconds === 'number' && Number.isFinite(monotonicElapsedDeltaSeconds)) {
    return clampInt(monotonicElapsedDeltaSeconds, 0, 12 * 3600);
  }
  if (!session.phaseStartedAtEpochMs || session.phaseStartedAtEpochMs <= 0) return 0;
  return clampInt(Math.floor((nowEpochMs - session.phaseStartedAtEpochMs) / 1000), 0, 12 * 3600);
}

export function commitActivePhaseDelta(
  session: ActiveTimeBlockTimerSession,
  nowEpochMs: number,
  monotonicElapsedDeltaSeconds?: number | null
): ActiveTimeBlockTimerSession {
  const delta = phaseDeltaSeconds(session, nowEpochMs, monotonicElapsedDeltaSeconds);
  switch (session.phase) {
    case 'work':
      return {
        ...session,
        accumulatedWorkSeconds: session.accumulatedWorkSeconds + delta,
        phaseStartedAtEpochMs: nowEpochMs,
      };
    case 'paused':
      return {
        ...session,
        accumulatedPausedSeconds: session.accumulatedPausedSeconds + delta,
        phaseStartedAtEpochMs: nowEpochMs,
      };
    case 'short_rest':
    case 'long_rest':
    case 'custom_rest':
      return {
        ...session,
        accumulatedRestSeconds: session.accumulatedRestSeconds + delta,
        phaseStartedAtEpochMs: nowEpochMs,
      };
    default:
      return {
        ...session,
        phaseStartedAtEpochMs: nowEpochMs,
      };
  }
}

export function pauseSession(
  session: ActiveTimeBlockTimerSession,
  nowEpochMs: number = Date.now(),
  monotonicElapsedDeltaSeconds?: number | null
): ActiveTimeBlockTimerSession {
  if (session.phase === 'paused' || session.phase === 'ended') return session;
  const committed = commitActivePhaseDelta(session, nowEpochMs, monotonicElapsedDeltaSeconds);
  const prePausePhase = (
    VALID_ACTIVE_PHASES.has(session.phase) ? session.phase : 'work'
  ) as ActiveTimeBlockTimerSession['prePausePhase'];
  return {
    ...committed,
    prePausePhase,
    phase: 'paused',
    phaseStartedAtEpochMs: nowEpochMs,
  };
}

export function resumeSession(
  session: ActiveTimeBlockTimerSession,
  nowEpochMs: number = Date.now(),
  monotonicElapsedDeltaSeconds?: number | null
): ActiveTimeBlockTimerSession {
  if (session.phase !== 'paused') return session;
  const committed = commitActivePhaseDelta(session, nowEpochMs, monotonicElapsedDeltaSeconds);
  const nextPhase = (
    VALID_ACTIVE_PHASES.has(session.prePausePhase) ? session.prePausePhase : 'work'
  ) as ActiveTimeBlockTimerSession['phase'];
  return {
    ...committed,
    phase: nextPhase,
    phaseStartedAtEpochMs: nowEpochMs,
  };
}

export function startRestPhase(
  session: ActiveTimeBlockTimerSession,
  restKind: string = 'short_rest',
  restMinutes: number = 5,
  nowEpochMs: number = Date.now(),
  monotonicElapsedDeltaSeconds?: number | null
): ActiveTimeBlockTimerSession {
  if (session.phase === 'ended') return session;
  const committed = commitActivePhaseDelta(session, nowEpochMs, monotonicElapsedDeltaSeconds);
  const normKind = restKind.trim().toLowerCase();
  const resolvedKind = (
    VALID_REST_KINDS.has(normKind) ? normKind : 'short_rest'
  ) as ActiveTimeBlockTimerSession['prePausePhase'];
  const defaultMins = resolvedKind === 'long_rest' ? 15 : resolvedKind === 'short_rest' ? 5 : restMinutes;
  const safeRestMins = clampInt(restMinutes > 0 ? restMinutes : defaultMins, 1, 90);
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
  nowEpochMs: number = Date.now(),
  monotonicElapsedDeltaSeconds?: number | null
): ActiveTimeBlockTimerSession {
  if (session.phase === 'ended') return session;
  const committed = commitActivePhaseDelta(session, nowEpochMs, monotonicElapsedDeltaSeconds);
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
  nowEpochMs: number = Date.now(),
  monotonicElapsedDeltaSeconds?: number | null
): ActiveTimeBlockTimerSession {
  if (session.phase === 'ended') return session;
  const safeExtra = clampInt(extraMinutes, 1, 120);
  const committed = commitActivePhaseDelta(session, nowEpochMs, monotonicElapsedDeltaSeconds);
  const resumed: ActiveTimeBlockTimerSession =
    committed.phase === 'paused'
      ? { ...committed, phase: 'work', prePausePhase: 'work' }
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
  nowEpochMs: number = Date.now(),
  monotonicElapsedDeltaSeconds?: number | null
): ActiveTimeBlockTimerSession {
  if (session.phase === 'ended') return session;
  const committed = commitActivePhaseDelta(session, nowEpochMs, monotonicElapsedDeltaSeconds);
  const maxWorkMins = Math.max(5, Math.floor(session.targetWorkSeconds / 60));
  const safeMin = clampInt(smallerMinutes, 5, maxWorkMins);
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

export function logInterruption(
  session: ActiveTimeBlockTimerSession,
  reason: string,
  pauseTimer: boolean = true,
  nowEpochMs: number = Date.now(),
  monotonicElapsedDeltaSeconds?: number | null
): ActiveTimeBlockTimerSession {
  if (session.phase === 'ended') return session;
  const cleanReason = reason.trim() || 'External interruption';
  const base = pauseTimer
    ? pauseSession(session, nowEpochMs, monotonicElapsedDeltaSeconds)
    : commitActivePhaseDelta(session, nowEpochMs, monotonicElapsedDeltaSeconds);
  return {
    ...base,
    interruptionsCount: base.interruptionsCount + 1,
    interruptionLog: [...(base.interruptionLog || []), cleanReason].slice(-15),
  };
}

export function recoverSessionAfterRestart(
  session: ActiveTimeBlockTimerSession | null | undefined,
  nowEpochMs: number = Date.now()
): ActiveTimeBlockTimerSession | null {
  if (!session || session.phase === 'ended') return null;
  const safeAnchor =
    session.phaseStartedAtEpochMs > nowEpochMs
      ? { ...session, phaseStartedAtEpochMs: nowEpochMs }
      : session;
  const committed = commitActivePhaseDelta(safeAnchor, nowEpochMs);
  return {
    ...committed,
    recoveredFromRestart: true,
  };
}

export function computeSnapshot(
  session: ActiveTimeBlockTimerSession,
  nowEpochMs: number = Date.now(),
  monotonicElapsedDeltaSeconds?: number | null
): TimerSessionSnapshot {
  const delta = phaseDeltaSeconds(session, nowEpochMs, monotonicElapsedDeltaSeconds);
  const workSecs = session.accumulatedWorkSeconds + (session.phase === 'work' ? delta : 0);
  const pausedSecs = session.accumulatedPausedSeconds + (session.phase === 'paused' ? delta : 0);
  const restSecs =
    session.accumulatedRestSeconds + (VALID_REST_KINDS.has(session.phase) ? delta : 0);
  const totalSecs = workSecs + pausedSecs + restSecs;

  const isRestPhase = VALID_REST_KINDS.has(session.phase);
  const activeElapsedForPhase = isRestPhase ? restSecs : workSecs;
  const targetForPhase = isRestPhase
    ? Math.max(60, session.targetRestSeconds)
    : Math.max(60, session.targetWorkSeconds);
  const rawRemaining = targetForPhase - activeElapsedForPhase;
  const isOvertime = rawRemaining < 0 && session.phase !== 'paused' && session.phase !== 'ended';
  const overtimeSecs = Math.max(0, -rawRemaining);
  const remainingSecs = Math.max(0, rawRemaining);

  let phaseLabel = 'Completed';
  if (session.phase === 'work') {
    phaseLabel = isOvertime ? 'Work · Overtime' : 'Active Work';
  } else if (session.phase === 'short_rest') {
    phaseLabel = 'Short Rest';
  } else if (session.phase === 'long_rest') {
    phaseLabel = 'Long Rest';
  } else if (session.phase === 'custom_rest') {
    phaseLabel = 'Custom Rest';
  } else if (session.phase === 'paused') {
    phaseLabel = 'Paused (not counted as work)';
  }

  const formattedRemaining = isOvertime
    ? `+${formatDurationSeconds(overtimeSecs)}`
    : formatDurationSeconds(remainingSecs);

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

export function finalizeSession(
  session: ActiveTimeBlockTimerSession,
  outcomeOverride?: string | null,
  notesOverride?: string | null,
  nowEpochMs: number = Date.now(),
  monotonicElapsedDeltaSeconds?: number | null
): TimerFinalizedSummary {
  const snap = computeSnapshot(session, nowEpochMs, monotonicElapsedDeltaSeconds);
  const plannedMins = Math.max(1, Math.floor(session.targetWorkSeconds / 60));
  const actualWorkMins =
    snap.workSeconds <= 0 ? 0 : Math.max(1, Math.floor((snap.workSeconds + 30) / 60));
  const cleanOverride = outcomeOverride?.trim().toLowerCase();
  let resolvedOutcome: TimerFinalizedSummary['outcome'];
  if (cleanOverride && VALID_FINAL_OUTCOMES.has(cleanOverride)) {
    resolvedOutcome = cleanOverride as TimerFinalizedSummary['outcome'];
  } else if (session.extensionMinutesTotal > 0 || snap.workSeconds > session.targetWorkSeconds + 60) {
    resolvedOutcome = 'overran';
  } else if (actualWorkMins < plannedMins) {
    resolvedOutcome = 'partly_done';
  } else {
    resolvedOutcome = 'completed';
  }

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
    notes: notesOverride?.trim() || session.notes || null,
  };
}
