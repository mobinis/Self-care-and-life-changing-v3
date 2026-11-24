import type { WorkoutSessionRecord } from '../types';
import { formatLocalDateStr } from './horizonPlanningEngine';

export type MajorMuscleGroup = 'chest' | 'back' | 'shoulders' | 'arms' | 'core' | 'legs';

export type WeeklyStimulusZone = 'untrained' | 'maintenance_1_3' | 'building_4_9' | 'optimal_10_20' | 'high_20_plus';

export interface MuscleGroupVolumeSummary {
  group: MajorMuscleGroup;
  label: string;
  weeklySets: number;
  stimulusZone: WeeklyStimulusZone;
  zoneLabel: string;
}

export interface WeeklyMuscleBalanceReport {
  groups: MuscleGroupVolumeSummary[];
  activeStrengthDays: number;
  meetsWhoStrengthGuideline: boolean;
  pushSets: number;
  pullSets: number;
  pushPullRatio: number | null;
  pushPullGuidance: string;
  whoSummary: string;
}

/**
 * Pure 7-day calisthenics & resistance balance evaluator grounded in:
 * - WHO (2020) muscle-strengthening guidelines (>= 2 days/week across major muscle groups)
 * - Schoenfeld et al. (2017) weekly set volume-hypertrophy dose-response (10-20 sets/wk optimal, 4-9 building)
 * - Structural Push:Pull balance ratio to attenuate anterior shoulder dominance
 */
export function evaluateWeeklyMuscleBalance(
  sessions: WorkoutSessionRecord[] | undefined,
  nowMs: number = Date.now()
): WeeklyMuscleBalanceReport {
  const cutoffMs = nowMs - 7 * 24 * 60 * 60 * 1000;
  const recent = (sessions || []).filter(s => (s.timestamp || 0) >= cutoffMs && (s.timestamp || 0) <= nowMs + 86400000);

  const activeDates = new Set<string>();
  const rawCounts: Record<MajorMuscleGroup, number> = {
    chest: 0,
    back: 0,
    shoulders: 0,
    arms: 0,
    core: 0,
    legs: 0,
  };

  let pushSets = 0;
  let pullSets = 0;

  for (const session of recent) {
    let sessionHadCompletedSet = false;
    for (const exLog of session.exercises || []) {
      const completedSets = (exLog.sets || []).filter(s => s.isCompleted).length;
      if (completedSets === 0) continue;
      sessionHadCompletedSet = true;

      const name = (exLog.exerciseName || '').toLowerCase();
      const pattern = exLog.pattern;

      if (pattern === 'push' || name.includes('push') || name.includes('dip') || name.includes('press') || name.includes('chest')) {
        pushSets += completedSets;
        rawCounts.chest += completedSets;
        rawCounts.shoulders += Math.ceil(completedSets * 0.7);
        rawCounts.arms += Math.ceil(completedSets * 0.8);
      } else if (pattern === 'pull' || name.includes('pull') || name.includes('chin') || name.includes('row')) {
        pullSets += completedSets;
        rawCounts.back += completedSets;
        rawCounts.arms += Math.ceil(completedSets * 0.7);
      } else if (pattern === 'legs' || name.includes('squat') || name.includes('lunge') || name.includes('jump')) {
        rawCounts.legs += completedSets;
      } else if (pattern === 'core' || name.includes('plank') || name.includes('hollow') || name.includes('crunch') || name.includes('leg raise')) {
        rawCounts.core += completedSets;
      } else {
        rawCounts.core += Math.ceil(completedSets * 0.5);
      }
    }
    if (sessionHadCompletedSet) {
      const dStr = session.date || formatLocalDateStr(new Date(session.timestamp || nowMs));
      activeDates.add(dStr);
    }
  }

  const classifyZone = (sets: number): { zone: WeeklyStimulusZone; label: string } => {
    if (sets === 0) return { zone: 'untrained', label: 'Fresh (0 sets)' };
    if (sets <= 3) return { zone: 'maintenance_1_3', label: 'Light / Maintenance (1–3)' };
    if (sets <= 9) return { zone: 'building_4_9', label: 'Building (4–9)' };
    if (sets <= 20) return { zone: 'optimal_10_20', label: 'Target Zone (10–20)' };
    return { zone: 'high_20_plus', label: 'High Volume (20+)' };
  };

  const groupLabels: Record<MajorMuscleGroup, string> = {
    chest: 'Chest',
    back: 'Back',
    shoulders: 'Shoulders',
    arms: 'Arms',
    core: 'Core',
    legs: 'Legs',
  };

  const groups: MuscleGroupVolumeSummary[] = (Object.keys(rawCounts) as MajorMuscleGroup[]).map(group => {
    const sets = rawCounts[group];
    const z = classifyZone(sets);
    return {
      group,
      label: groupLabels[group],
      weeklySets: sets,
      stimulusZone: z.zone,
      zoneLabel: z.label,
    };
  });

  const activeStrengthDays = activeDates.size;
  const meetsWhoStrengthGuideline = activeStrengthDays >= 2;

  let pushPullRatio: number | null = null;
  let pushPullGuidance = 'Log push and pull sets to track structural shoulder balance.';
  if (pushSets > 0 && pullSets > 0) {
    pushPullRatio = Number((pushSets / pullSets).toFixed(2));
    if (pushPullRatio > 1.5) {
      pushPullGuidance = `Push-heavy week (${pushSets}:${pullSets}). Add rows or pull-ups to balance scapular posture.`;
    } else if (pushPullRatio < 0.65) {
      pushPullGuidance = `Pull-heavy week (${pushSets}:${pullSets}). Add pressing movements for balanced upper-body load.`;
    } else {
      pushPullGuidance = `Balanced Push:Pull ratio (${pushSets}:${pullSets}) supporting joint stability.`;
    }
  } else if (pushSets > 0 && pullSets === 0) {
    pushPullGuidance = `${pushSets} push sets logged with 0 pull sets this week — pair with rows or scapular pulls.`;
  } else if (pullSets > 0 && pushSets === 0) {
    pushPullGuidance = `${pullSets} pull sets logged with 0 push sets this week — pair with push-ups or dips when ready.`;
  }

  const coveredGroups = groups.filter(g => g.weeklySets > 0).length;
  const whoSummary = meetsWhoStrengthGuideline
    ? `WHO 2+ strength days met (${activeStrengthDays}d · ${coveredGroups}/6 groups stimulated).`
    : `${activeStrengthDays}/2 weekly strength days logged (${coveredGroups}/6 muscle groups).`;

  return {
    groups,
    activeStrengthDays,
    meetsWhoStrengthGuideline,
    pushSets,
    pullSets,
    pushPullRatio,
    pushPullGuidance,
    whoSummary,
  };
}

export interface RpeAutoregulationGuidance {
  rpe: number;
  rirLabel: string;
  intensityZone: 'warmup' | 'productive_rir' | 'heavy_near_failure' | 'max_effort';
  guidance: string;
}

/**
 * RIR-based RPE Autoregulation translation (Helms et al., 2016; Zourdos et al., 2016).
 */
export function getRpeAutoregulationGuidance(rpe: number): RpeAutoregulationGuidance {
  const clamped = Math.max(5, Math.min(10, Number.isFinite(rpe) ? rpe : 7));
  if (clamped < 6) {
    return {
      rpe: clamped,
      rirLabel: '4+ reps in reserve',
      intensityZone: 'warmup',
      guidance: 'Technical practice & blood-flow zone — low systemic fatigue.',
    };
  }
  if (clamped <= 8.5) {
    const rir = Math.max(1.5, Number((10 - clamped).toFixed(1)));
    return {
      rpe: clamped,
      rirLabel: `${rir} reps in reserve`,
      intensityZone: 'productive_rir',
      guidance: 'Optimal hypertrophy/strength zone (1.5–4 RIR): high stimulus with recoverable fatigue.',
    };
  }
  if (clamped < 10) {
    const rir = Number((10 - clamped).toFixed(1));
    return {
      rpe: clamped,
      rirLabel: `${rir} rep in reserve`,
      intensityZone: 'heavy_near_failure',
      guidance: 'High neural demand — prioritize full 2–3 min rest and clean form.',
    };
  }
  return {
    rpe: 10,
    rirLabel: '0 reps in reserve (Limit)',
    intensityZone: 'max_effort',
    guidance: 'Max effort limit — reserve for testing or final set to manage recovery.',
  };
}
