import type { AppState, EventRecord, NodeItem, FrictionLogEntry, FrictionReason } from '../types';
import type {
  LifeSystem,
  SystemLevel,
  SystemStatus,
  SystemActionLevel,
} from '../types/systems';
import { DateUtils } from './dateUtils';

export type SystemComputedStatus =
  | 'not_started'
  | 'minimum_kept_alive'
  | 'standard_completed'
  | 'stretch_available'
  | 'recovery_available'
  | 'needs_adjustment'
  | 'paused';

export interface SystemStatusSummary {
  systemId: string;
  status: SystemComputedStatus;
  selectedLevel: SystemLevel;
  completedPracticeCount: number;
  linkedPracticeCount: number;
  completionPercent: number;
  activeDaysThisWeek: number;
  frictionCount: number;
  missingPracticeIds: string[];
}

export type SystemAdjustment =
  | 'lower_minimum'
  | 'change_trigger'
  | 'move_time'
  | 'clarify_steps'
  | 'enable_recovery'
  | 'pause_temporarily'
  | 'no_change';

/**
 * Returns total completion count/events for a practice on a specific local date.
 * If event has positive `c`, sums `c`; if `c` is missing or 0 but event exists, treats as 1.
 */
export function getEventValueForPractice(
  events: EventRecord[],
  practiceId: string,
  dateStr: string
): number {
  if (!events || !practiceId || !dateStr) return 0;
  return events
    .filter(e => e.n === practiceId && e.d === dateStr)
    .reduce((sum, e) => {
      const val = typeof e.c === 'number' && e.c > 0 ? e.c : 1;
      return sum + val;
    }, 0);
}

/**
 * Evaluates whether an action level is satisfied on a target date.
 * Rule: satisfied when at least one linked practice assigned to that level
 * (or system practiceIds fallback) has an event meeting targetValue (default 1).
 */
export function isActionCompleted(
  events: EventRecord[],
  action: SystemActionLevel | undefined,
  fallbackPracticeIds: string[],
  dateStr: string
): boolean {
  if (!action) return false;
  const candidateIds =
    action.linkedPracticeIds && action.linkedPracticeIds.length > 0
      ? action.linkedPracticeIds
      : fallbackPracticeIds;

  if (!candidateIds || candidateIds.length === 0) return false;

  const target = action.targetValue && action.targetValue > 0 ? action.targetValue : 1;
  return candidateIds.some(id => getEventValueForPractice(events, id, dateStr) >= target);
}

/**
 * Computes the number of days this week where at least one practice linked to the system
 * had a positive completion event.
 */
export function computeActiveDaysThisWeek(
  events: EventRecord[],
  practiceIds: string[],
  targetDateStr: string
): number {
  if (!practiceIds || practiceIds.length === 0 || !events || events.length === 0) return 0;

  const mondayStr = DateUtils.currentWeekMondayStr();
  // Monday through target date (or up to Sunday)
  const sundayStr = DateUtils.addDays(mondayStr, 6);
  const weekDates = DateUtils.getDatesBetween(mondayStr, sundayStr);

  const practiceSet = new Set(practiceIds);
  const activeDates = new Set<string>();

  for (const e of events) {
    if (practiceSet.has(e.n) && weekDates.includes(e.d) && (e.c === undefined || e.c > 0)) {
      activeDates.add(e.d);
    }
  }

  return activeDates.size;
}

/**
 * Counts friction log occurrences associated with this system or its linked practices
 * over the last 14 days.
 */
export function countSystemFriction(
  frictionLogs: FrictionLogEntry[] | undefined,
  system: LifeSystem,
  targetDateStr: string
): number {
  if (!frictionLogs || frictionLogs.length === 0) return 0;

  const allPracticeIds = new Set([
    ...system.practiceIds,
    ...(system.minimum.linkedPracticeIds || []),
    ...(system.standard.linkedPracticeIds || []),
    ...(system.stretch?.linkedPracticeIds || []),
  ]);

  const windowStart = DateUtils.daysAgoStr(14);

  return frictionLogs.filter(log => {
    const isLinked = allPracticeIds.has(log.taskId) || log.taskId === system.id;
    if (!isLinked) return false;

    // Check time window if scheduled or timestamp is present
    if (log.scheduledTime) {
      return log.scheduledTime >= windowStart;
    }
    const logDate = new Date(log.timestamp).toISOString().split('T')[0];
    return logDate >= windowStart;
  }).length;
}

/**
 * Extracts all friction reasons logged for this system or its linked practices.
 */
export function getSystemFrictionReasons(
  frictionLogs: FrictionLogEntry[] | undefined,
  system: LifeSystem
): FrictionReason[] {
  if (!frictionLogs || frictionLogs.length === 0) return [];

  const allPracticeIds = new Set([
    ...system.practiceIds,
    ...(system.minimum.linkedPracticeIds || []),
    ...(system.standard.linkedPracticeIds || []),
    ...(system.stretch?.linkedPracticeIds || []),
  ]);

  return frictionLogs
    .filter(log => allPracticeIds.has(log.taskId) || log.taskId === system.id)
    .map(log => log.reason);
}

/**
 * Checks whether the system is scheduled to run on the given weekday.
 */
export function isSystemActiveOnDate(system: LifeSystem, dateStr: string): boolean {
  if (!system.activeWeekdays || system.activeWeekdays.length === 0) return true;
  try {
    const parts = dateStr.split('-').map(Number);
    const d = new Date(parts[0], parts[1] - 1, parts[2]);
    const weekday = d.getDay(); // 0 = Sunday .. 6 = Saturday
    return system.activeWeekdays.includes(weekday);
  } catch {
    return true;
  }
}

/**
 * Computes a pure status summary for a single LifeSystem.
 * Does NOT mutate state. Deterministic and safe against missing practices/references.
 */
export function computeSystemStatusSummary(
  system: LifeSystem,
  state: AppState,
  targetDateStr: string = DateUtils.todayStr(),
  options: {
    isLowEnergy?: boolean;
    isMvd?: boolean;
    currentTime?: string;
  } = {}
): SystemStatusSummary {
  const events = state.ev || [];
  const nodes = state.nodes || [];
  const frictionLogs = state.frictionLogs || [];

  // Identify all practice IDs referenced across minimum, standard, stretch and root
  const allReferencedPracticeIds = Array.from(
    new Set([
      ...system.practiceIds,
      ...(system.minimum.linkedPracticeIds || []),
      ...(system.standard.linkedPracticeIds || []),
      ...(system.stretch?.linkedPracticeIds || []),
    ])
  );

  // Check for missing practices in state.nodes
  const existingNodeIds = new Set(nodes.map(n => n.id));
  const missingPracticeIds = allReferencedPracticeIds.filter(id => !existingNodeIds.has(id));

  // Determine completed practices today
  const completedPracticesToday = allReferencedPracticeIds.filter(id =>
    getEventValueForPractice(events, id, targetDateStr) > 0
  );

  const activeDaysThisWeek = computeActiveDaysThisWeek(
    events,
    allReferencedPracticeIds,
    targetDateStr
  );
  const frictionCount = countSystemFriction(frictionLogs, system, targetDateStr);

  // Check action completions
  const isMinimumDone = isActionCompleted(
    events,
    system.minimum,
    system.practiceIds,
    targetDateStr
  );
  const isStandardDone = isActionCompleted(
    events,
    system.standard,
    system.practiceIds,
    targetDateStr
  );
  const isStretchDone = system.stretch
    ? isActionCompleted(events, system.stretch, system.practiceIds, targetDateStr)
    : false;

  // Determine selected level based on current progress & context
  let selectedLevel: SystemLevel = 'minimum';
  if (options.isLowEnergy || options.isMvd) {
    selectedLevel = 'minimum';
  } else if (isStandardDone) {
    selectedLevel = system.stretch ? 'stretch' : 'standard';
  } else if (isMinimumDone) {
    selectedLevel = 'standard';
  } else {
    selectedLevel = 'minimum';
  }

  // Determine computed status
  let status: SystemComputedStatus = 'not_started';

  if (system.status === 'paused' || system.status === 'archived') {
    status = 'paused';
  } else if (frictionCount >= 3 && !isStandardDone) {
    status = 'needs_adjustment';
  } else if (isStandardDone) {
    if (system.stretch && !isStretchDone) {
      status = 'stretch_available';
    } else {
      status = 'standard_completed';
    }
  } else if (isMinimumDone) {
    status = 'minimum_kept_alive';
  } else {
    // If not started, check if recovery is appropriate
    // E.g., if recoveryAction is defined and user is in low energy mode or preferred time has elapsed
    const nowTime = options.currentTime || DateUtils.nowTimeStr();
    const isPastPreferredTime =
      (system.preferredTime === 'morning' && nowTime > '12:00') ||
      (system.preferredTime === 'afternoon' && nowTime > '17:00');

    if (system.recoveryAction && (options.isLowEnergy || options.isMvd || isPastPreferredTime)) {
      status = 'recovery_available';
    } else {
      status = 'not_started';
    }
  }

  // Completion percentage
  let completionPercent = 0;
  if (isStandardDone) {
    completionPercent = isStretchDone ? 120 : 100;
  } else if (isMinimumDone) {
    completionPercent = 50;
  }

  return {
    systemId: system.id,
    status,
    selectedLevel,
    completedPracticeCount: completedPracticesToday.length,
    linkedPracticeCount: allReferencedPracticeIds.length,
    completionPercent,
    activeDaysThisWeek,
    frictionCount,
    missingPracticeIds,
  };
}

/**
 * Computes status summaries for all systems in state.
 */
export function computeAllSystemSummaries(
  systems: LifeSystem[],
  state: AppState,
  targetDateStr: string = DateUtils.todayStr(),
  options: {
    isLowEnergy?: boolean;
    isMvd?: boolean;
    currentTime?: string;
  } = {}
): Map<string, SystemStatusSummary> {
  const map = new Map<string, SystemStatusSummary>();
  for (const system of systems) {
    map.set(system.id, computeSystemStatusSummary(system, state, targetDateStr, options));
  }
  return map;
}

/**
 * Deterministically selects the single most relevant system for the Today screen.
 * 1. Must be active and visible today.
 * 2. Active on current weekday.
 * 3. Priority: essential (0) > high (1) > normal (2) > low (3).
 * 4. Ties broken by higher friction count (needs attention first).
 * 5. Then by earliest created.
 */
export function selectTodaysSystem(
  systems: LifeSystem[],
  summaries: Map<string, SystemStatusSummary>,
  targetDateStr: string = DateUtils.todayStr()
): LifeSystem | null {
  const rank: Record<LifeSystem['priority'], number> = {
    essential: 0,
    high: 1,
    normal: 2,
    low: 3,
  };

  const eligible = systems.filter(
    s => s.status === 'active' && s.isVisibleToday && isSystemActiveOnDate(s, targetDateStr)
  );

  if (eligible.length === 0) {
    // Fall back to any active visible system if weekday filtering yielded empty
    const fallback = systems.filter(s => s.status === 'active' && s.isVisibleToday);
    if (fallback.length === 0) return null;
    return fallback.sort((a, b) => rank[a.priority] - rank[b.priority])[0] || null;
  }

  return eligible.sort((a, b) => {
    const pDiff = rank[a.priority] - rank[b.priority];
    if (pDiff !== 0) return pDiff;

    const frictionA = summaries.get(a.id)?.frictionCount || 0;
    const frictionB = summaries.get(b.id)?.frictionCount || 0;
    if (frictionB !== frictionA) return frictionB - frictionA;

    return a.createdAt - b.createdAt;
  })[0] || null;
}

/**
 * Finds the primary NodeItem practice associated with an action level or system.
 */
export function getEffectivePracticeForAction(
  system: LifeSystem,
  level: SystemLevel,
  nodes: NodeItem[]
): NodeItem | null {
  const action =
    level === 'minimum' ? system.minimum : level === 'stretch' ? system.stretch : system.standard;

  const candidateIds = [
    ...(action?.linkedPracticeIds || []),
    ...system.practiceIds,
  ];

  for (const id of candidateIds) {
    const found = nodes.find(n => n.id === id);
    if (found) return found;
  }
  return null;
}

/**
 * Suggests a practical, non-judgmental adjustment based on friction reasons.
 */
export function suggestSystemAdjustment(
  summary: SystemStatusSummary,
  reasons: FrictionReason[]
): SystemAdjustment {
  if (reasons.includes('unclear_steps')) return 'clarify_steps';
  if (reasons.includes('forgot')) return 'change_trigger';
  if (reasons.includes('low_energy') || reasons.includes('overwhelmed')) return 'lower_minimum';
  if (reasons.includes('need_more_time')) return 'move_time';
  if (summary.frictionCount >= 3) return 'enable_recovery';
  return 'no_change';
}

/**
 * Human-readable non-shaming adjustment recommendation.
 */
export function getAdjustmentExplanation(adjustment: SystemAdjustment): string {
  switch (adjustment) {
    case 'lower_minimum':
      return 'The smallest useful action might be too large on low-energy days. Consider reducing the minimum.';
    case 'change_trigger':
      return 'The current anchor cue may be easy to miss. Try pairing this action with an established routine.';
    case 'move_time':
      return 'Time pressure caused friction. Shifting this action to a quieter part of your day could help.';
    case 'clarify_steps':
      return 'Unclear starting steps create hesitation. Clarify exactly what the first 60 seconds look like.';
    case 'enable_recovery':
      return 'Friction occurred several times recently. Define a quick recovery action for hectic days.';
    case 'pause_temporarily':
      return 'Your attention may be needed elsewhere. Pausing keeps the system intact until you are ready.';
    case 'no_change':
      return 'The system is running steadily. No adjustments needed right now.';
  }
}
