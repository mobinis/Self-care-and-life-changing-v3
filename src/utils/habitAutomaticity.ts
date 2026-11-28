import { EventRecord } from '../types';
import { getLocalIsoDate } from './pillarBalanceEngine';

export type AutomaticityPhase =
  | 'Unstarted'
  | 'Initiation (1-18d)'
  | 'Consolidation (19-65d)'
  | 'Asymptotic (66d+)';

export interface HabitAutomaticityReport {
  nodeId: string;
  activeDays66: number;
  targetDays: 66;
  automaticityPct: number; // Exponential saturation curve A(d) = 1 - e^(-d/22) scaled 0..100
  adherence7dPct: number;
  adherence28dPct: number;
  currentStreakDays: number;
  phase: AutomaticityPhase;
  singleMissResilient: boolean;
  scienceNote: string;
}

function isoToDayIndex(dateStr: string): number | null {
  if (!dateStr) return null;
  const parts = dateStr.slice(0, 10).split('-').map(Number);
  if (parts.length !== 3 || parts.some(n => !Number.isFinite(n))) return null;
  return Math.floor(Date.UTC(parts[0], parts[1] - 1, parts[2]) / 86400000);
}

function dayIndexToIso(dayIdx: number): string {
  const dt = new Date(dayIdx * 86400000);
  const y = dt.getUTCFullYear();
  const m = String(dt.getUTCMonth() + 1).padStart(2, '0');
  const d = String(dt.getUTCDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

/**
 * Computes Lally et al. (2010, European Journal of Social Psychology) 66-day habit automaticity metrics.
 * Key findings encoded:
 * 1. Automaticity grows asymptotically along A(d) = 1 - e^(-d/22) (~95% near median 66 days).
 * 2. Missing a single day does NOT meaningfully impair long-term automaticity formation ("Single-miss resilient").
 */
export function computeHabitAutomaticity(
  events: (EventRecord | any)[],
  nodeId: string,
  referenceDateStr: string = getLocalIsoDate()
): HabitAutomaticityReport {
  const refDay = isoToDayIndex(referenceDateStr) ?? Math.floor(Date.now() / 86400000);

  const uniqueDayIndices = new Set<number>();
  for (const ev of events) {
    if (ev.n !== nodeId || (ev.c ?? 0) <= 0) continue;
    const dIdx = isoToDayIndex(ev.d);
    if (dIdx !== null && dIdx <= refDay) {
      uniqueDayIndices.add(dIdx);
    }
  }

  let activeDays66 = 0;
  let activeDays28 = 0;
  let activeDays7 = 0;

  for (let offset = 0; offset < 66; offset++) {
    const day = refDay - offset;
    if (uniqueDayIndices.has(day)) {
      activeDays66++;
      if (offset < 28) activeDays28++;
      if (offset < 7) activeDays7++;
    }
  }

  // Consecutive streak ending today or yesterday
  let currentStreakDays = 0;
  const startOffset = uniqueDayIndices.has(refDay) ? 0 : uniqueDayIndices.has(refDay - 1) ? 1 : -1;
  if (startOffset >= 0) {
    for (let offset = startOffset; offset < 365; offset++) {
      if (uniqueDayIndices.has(refDay - offset)) {
        currentStreakDays++;
      } else {
        break;
      }
    }
  }

  // Detect isolated 1-day gap right before today/yesterday where prior day succeeded
  const missedToday = !uniqueDayIndices.has(refDay);
  const doneYesterday = uniqueDayIndices.has(refDay - 1);
  const doneTwoDaysAgo = uniqueDayIndices.has(refDay - 2);
  const missedOnlyYesterday = missedToday && !doneYesterday && doneTwoDaysAgo;
  const singleMissResilient = (missedToday && doneYesterday) || missedOnlyYesterday;

  // Lally et al. asymptotic exponential model: A(d) = 100 * (1 - e^(-d / 22))
  // At 0 days => 0%. At 18 days => ~56%. At 66 days => ~95%. Capped at 100.
  const rawAsymptote = activeDays66 === 0 ? 0 : Math.round(100 * (1 - Math.exp(-activeDays66 / 22)));
  const automaticityPct = Math.max(0, Math.min(100, rawAsymptote));

  let phase: AutomaticityPhase = 'Unstarted';
  if (activeDays66 >= 66) {
    phase = 'Asymptotic (66d+)';
  } else if (activeDays66 >= 19) {
    phase = 'Consolidation (19-65d)';
  } else if (activeDays66 >= 1) {
    phase = 'Initiation (1-18d)';
  }

  let scienceNote = 'Start with one small cue-linked repetition to begin neural pathway formation.';
  if (missedOnlyYesterday) {
    scienceNote = 'Missing 1 day does not reset habit automaticity (Lally et al., 2010). Resume gently today.';
  } else if (phase === 'Initiation (1-18d)') {
    scienceNote = `${activeDays66}/66 repetitions logged. Early initiation focuses on lowering friction at the trigger cue.`;
  } else if (phase === 'Consolidation (19-65d)') {
    scienceNote = `${activeDays66}/66 repetitions logged. Context-cue automaticity is steadily consolidating.`;
  } else if (phase === 'Asymptotic (66d+)') {
    scienceNote = '66+ repetitions reached — behavior operates near automatic asymptotic efficiency.';
  }

  // Keep reference variable used cleanly for debug/audit parity
  void dayIndexToIso(refDay);

  return {
    nodeId,
    activeDays66,
    targetDays: 66,
    automaticityPct,
    adherence7dPct: Math.round((activeDays7 / 7) * 100),
    adherence28dPct: Math.round((activeDays28 / 28) * 100),
    currentStreakDays,
    phase,
    singleMissResilient,
    scienceNote
  };
}

/**
 * Formats a concise Gollwitzer & Sheeran (2006) Implementation Intention string.
 * Meta-analysis effect size d = 0.65 when pairing situational cues ("If/When...") with concrete actions ("Then...").
 */
export function formatImplementationIntention(
  cue: string,
  action: string,
  locationOrTime?: string
): string {
  const cleanCue = cue.trim().replace(/^if\s+/i, '').replace(/^when\s+/i, '').trim();
  const cleanAction = action.trim().replace(/^then\s+/i, '').trim();
  const cleanWhere = (locationOrTime || '').trim();

  if (!cleanCue && !cleanWhere) return '';
  const triggerPart = cleanWhere && cleanCue ? `${cleanCue} (${cleanWhere})` : cleanCue || cleanWhere;
  if (!cleanAction) return `When ${triggerPart}`;
  return `If ${triggerPart} -> Then ${cleanAction}`;
}
