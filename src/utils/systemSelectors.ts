import type { AppState, EventRecord, NodeItem, FrictionLogEntry, FrictionReason } from '../types';
import type {
  LifeSystem,
  SystemLevel,
  SystemStatus,
  SystemActionLevel,
  SystemConditionMode,
  SystemPauseReason,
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
  pausedReason?: SystemPauseReason;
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
 * Formats a local Date instance as YYYY-MM-DD without UTC slicing.
 */
export function formatLocalDate(d: Date): string {
  const year = d.getFullYear();
  const month = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

/**
 * Returns the local Monday YYYY-MM-DD for a given YYYY-MM-DD target date.
 */
export function getWeekMondayForDate(targetDateStr: string): string {
  try {
    const parts = targetDateStr.split('-').map(Number);
    if (parts.length === 3 && !parts.some(Number.isNaN)) {
      const d = new Date(parts[0], parts[1] - 1, parts[2]);
      const day = d.getDay(); // 0 is Sunday, 1 is Monday
      const diff = (day === 0 ? -6 : 1) - day;
      d.setDate(d.getDate() + diff);
      return formatLocalDate(d);
    }
  } catch {
    // fallback
  }
  return DateUtils.currentWeekMondayStr();
}

/**
 * Computes the number of days this week where at least one practice linked to the system
 * had a positive completion event.
 */
export function computeActiveDaysThisWeek(
  events: EventRecord[],
  practiceIds: string[],
  targetDateStr: string = DateUtils.todayStr()
): number {
  if (!practiceIds || practiceIds.length === 0 || !events || events.length === 0) return 0;

  const mondayStr = getWeekMondayForDate(targetDateStr);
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
 * over the last 14 days ending at targetDateStr.
 */
export function countSystemFriction(
  frictionLogs: FrictionLogEntry[] | undefined,
  system: LifeSystem,
  targetDateStr: string = DateUtils.todayStr()
): number {
  if (!frictionLogs || frictionLogs.length === 0) return 0;

  const allPracticeIds = new Set([
    ...system.practiceIds,
    ...(system.minimum.linkedPracticeIds || []),
    ...(system.standard.linkedPracticeIds || []),
    ...(system.stretch?.linkedPracticeIds || []),
  ]);

  const windowStart = DateUtils.addDays(targetDateStr, -14);

  return frictionLogs.filter(log => {
    const isLinked = allPracticeIds.has(log.taskId) || log.taskId === system.id;
    if (!isLinked) return false;

    const logDate = formatLocalDate(new Date(log.timestamp));
    return logDate >= windowStart && logDate <= targetDateStr;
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
    pausedReason: system.status === 'paused' ? system.pausedReason : undefined,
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

export interface SystemReviewItem {
  system: LifeSystem;
  summary: SystemStatusSummary;
  suggestedAdjustment: SystemAdjustment;
  adjustmentNote: string;
}

export interface WeeklySystemsOverview {
  totalActiveSystems: number;
  pausedSystemsCount: number;
  systemsWithMomentumThisWeek: number;
  averageActiveDaysThisWeek: number;
  items: SystemReviewItem[];
  systemsNeedingAdjustment: SystemReviewItem[];
}

/**
 * Pure aggregator for weekly system review in Reflect and Insights.
 */
export function computeWeeklySystemsOverview(
  systems: LifeSystem[],
  state: AppState,
  targetDateStr: string = DateUtils.todayStr()
): WeeklySystemsOverview {
  const activeSystems = systems.filter(s => s.status === 'active');
  const pausedSystemsCount = systems.filter(s => s.status === 'paused').length;
  const summaries = computeAllSystemSummaries(activeSystems, state, targetDateStr);

  const items: SystemReviewItem[] = activeSystems.map(system => {
    const summary = summaries.get(system.id) || computeSystemStatusSummary(system, state, targetDateStr);
    const reasons = getSystemFrictionReasons(state.frictionLogs, system);
    const suggestedAdjustment = suggestSystemAdjustment(summary, reasons);
    return {
      system,
      summary,
      suggestedAdjustment,
      adjustmentNote: getAdjustmentExplanation(suggestedAdjustment),
    };
  });

  const systemsNeedingAdjustment = items.filter(
    item =>
      item.summary.status === 'needs_adjustment' ||
      (item.suggestedAdjustment !== 'no_change' && item.summary.frictionCount > 0)
  );

  const systemsWithMomentumThisWeek = items.filter(
    item => item.summary.activeDaysThisWeek > 0
  ).length;

  const totalActiveDays = items.reduce((sum, item) => sum + item.summary.activeDaysThisWeek, 0);
  const averageActiveDaysThisWeek =
    activeSystems.length > 0 ? Math.round((totalActiveDays / activeSystems.length) * 10) / 10 : 0;

  return {
    totalActiveSystems: activeSystems.length,
    pausedSystemsCount,
    systemsWithMomentumThisWeek,
    averageActiveDaysThisWeek,
    items,
    systemsNeedingAdjustment,
  };
}

export interface ConditionActionPlan {
  condition: SystemConditionMode;
  label: string;
  title: string;
  guidance: string;
  level: SystemLevel;
  recommendPause: boolean;
  suggestedPauseReason?: SystemPauseReason;
}

/**
 * Pure selector returning the safest concrete next action or pause guidance
 * for a given real-life condition without altering any reminder or schedule.
 */
export function selectActionForCondition(
  system: LifeSystem,
  condition: SystemConditionMode
): ConditionActionPlan {
  switch (condition) {
    case 'low_energy':
      return {
        condition,
        label: 'Low Energy Plan',
        title: system.lowEnergyPlan?.trim() || system.minimum.title,
        guidance:
          system.lowEnergyPlan?.trim()
            ? 'Low-energy fallback keeps your system alive without demanding normal capacity.'
            : `Use your minimum (${system.minimum.title}) to protect your energy.`,
        level: 'minimum',
        recommendPause: false,
      };
    case 'bad_mood':
      return {
        condition,
        label: 'Bad Mood / Low Bandwidth',
        title: system.badMoodPlan?.trim() || system.minimum.title,
        guidance:
          system.badMoodPlan?.trim() ||
          'Pick a low-cognitive-load version with zero guilt, or pause for rest if needed.',
        level: 'minimum',
        recommendPause: false,
      };
    case 'time_pressure':
      return {
        condition,
        label: 'Time-Pressure Version',
        title: system.timePressurePlan?.trim() || system.minimum.title,
        guidance:
          system.timePressurePlan?.trim() ||
          'Use a 60-second single-step version or shift to recovery later without touching reminders.',
        level: 'minimum',
        recommendPause: false,
      };
    case 'travel':
      return {
        condition,
        label: 'Travel / Context Change',
        title: system.travelFallback?.trim() || system.minimum.title,
        guidance:
          system.travelFallback?.trim() ||
          'Use a portable fallback that preserves purpose without needing home gear or schedule.',
        level: 'minimum',
        recommendPause: false,
      };
    case 'interruption':
      return {
        condition,
        label: 'After Interruption',
        title: system.interruptionPlan?.trim() || system.recoveryAction?.trim() || system.minimum.title,
        guidance:
          system.interruptionPlan?.trim() ||
          'Resume gently with the smallest useful action. No catch-up punishment required.',
        level: 'minimum',
        recommendPause: false,
      };
    case 'emergency':
      return {
        condition,
        label: 'Emergency Priority',
        title: system.emergencyPlan?.trim() || 'Pause safely — urgent real-world needs come first.',
        guidance:
          'Safety and urgent priorities outrank app tracking. Pausing keeps your system intact without guilt.',
        level: 'minimum',
        recommendPause: true,
        suggestedPauseReason: 'emergency',
      };
    case 'illness':
      return {
        condition,
        label: 'Illness or Pain Care',
        title: system.illnessOrPainPause?.trim() || 'Rest and recover — pause this system safely.',
        guidance:
          'Rest is care, not failure. Pause without penalty or choose only a gentle, non-strenuous option.',
        level: 'minimum',
        recommendPause: true,
        suggestedPauseReason: 'illness',
      };
    case 'normal':
    default:
      return {
        condition: 'normal',
        label: 'Normal Path',
        title: system.minimum.title,
        guidance: system.minimum.description || system.standard.title,
        level: 'minimum',
        recommendPause: false,
      };
  }
}

export function formatPauseReasonLabel(reason?: SystemPauseReason): string {
  switch (reason) {
    case 'illness':
      return 'Paused · Illness / Pain';
    case 'emergency':
      return 'Paused · Emergency';
    case 'travel':
      return 'Paused · Travel';
    case 'rest':
      return 'Paused · Rest';
    case 'custom':
      return 'Paused · Recovery';
    default:
      return 'Paused';
  }
}

/**
 * Selects today's active priority system, or falls back to a Today-visible paused system
 * (e.g. paused due to illness or emergency) so the Today screen can reflect recovery/pause status calmly.
 */
export function selectTodaysSystemWithPausedFallback(
  systems: LifeSystem[],
  summaries: Map<string, SystemStatusSummary>,
  targetDateStr: string = DateUtils.todayStr()
): LifeSystem | null {
  const activeMatch = selectTodaysSystem(systems, summaries, targetDateStr);
  if (activeMatch) return activeMatch;

  const pausedVisible = systems
    .filter(s => s.status === 'paused' && s.isVisibleToday)
    .sort((a, b) => b.updatedAt - a.updatedAt);

  return pausedVisible[0] || null;
}

export interface LinkedReminderReference {
  id: string;
  title: string;
  timeLabel: string;
  source: 'alert' | 'advanced' | 'multiday';
}

export interface LinkedEntitiesResolution {
  goals: Array<{ id: string; title: string }>;
  targets: Array<{ id: string; title: string; unit: string }>;
  routines: Array<{ id: string; name: string; targetTime: string }>;
  reminders: LinkedReminderReference[];
  timeBlocks: Array<{ id: string; title: string; timeLabel: string }>;
  missingIds: string[];
}

/**
 * Pure read-only resolver for linked goals, targets, routines, reminders, and time blocks.
 * Never mutates AppState or alarm schedules; tolerates deleted/missing IDs safely.
 */
export function resolveLinkedEntitiesSummary(
  system: LifeSystem,
  state: AppState
): LinkedEntitiesResolution {
  const missingIds: string[] = [];

  const goals: Array<{ id: string; title: string }> = [];
  const goalPool = [
    ...(state.connectedGoals || []).map(g => ({ id: g.id, title: g.title })),
    ...(state.roadmapGoals || []).map(g => ({ id: g.id, title: g.title })),
  ];
  for (const gid of system.linkedGoalIds || []) {
    const found = goalPool.find(g => g.id === gid);
    if (found) goals.push(found);
    else missingIds.push(gid);
  }

  const targets: Array<{ id: string; title: string; unit: string }> = [];
  for (const tid of system.linkedTargetIds || []) {
    const found = (state.measurableTargets || []).find(t => t.id === tid);
    if (found) targets.push({ id: found.id, title: found.title, unit: found.unit });
    else missingIds.push(tid);
  }

  const routines: Array<{ id: string; name: string; targetTime: string }> = [];
  for (const rid of system.linkedRoutineIds || []) {
    const found = (state.routines || []).find(r => r.id === rid);
    if (found) routines.push({ id: found.id, name: found.name, targetTime: found.targetTime });
    else missingIds.push(rid);
  }

  const reminders: LinkedReminderReference[] = [];
  for (const remId of system.linkedReminderIds || []) {
    const alertHit = (state.rm || []).find(a => a.id === remId);
    if (alertHit) {
      reminders.push({
        id: alertHit.id,
        title: alertHit.n,
        timeLabel: alertHit.tm || (alertHit.times?.[0] ?? ''),
        source: 'alert',
      });
      continue;
    }
    const advHit = (state.advancedReminders || []).find(r => r.id === remId);
    if (advHit) {
      const d = new Date(advHit.scheduledTime);
      const timeLabel = `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
      reminders.push({
        id: advHit.id,
        title: advHit.title,
        timeLabel,
        source: 'advanced',
      });
      continue;
    }
    const multiHit = (state.multiDayAlarms || []).find(m => m.id === remId);
    if (multiHit) {
      reminders.push({
        id: multiHit.id,
        title: multiHit.label,
        timeLabel: multiHit.times?.[0] || '',
        source: 'multiday',
      });
      continue;
    }
    missingIds.push(remId);
  }

  const timeBlocks: Array<{ id: string; title: string; timeLabel: string }> = [];
  const blockPool = [
    ...(state.timeBlocks || []).map(tb => ({
      id: tb.id,
      title: tb.title,
      timeLabel: tb.scheduledTime || tb.date || '',
    })),
    ...(state.connectedTimeBlocks || []).map(cb => ({
      id: cb.id,
      title: cb.title,
      timeLabel: cb.startTime || cb.date || '',
    })),
  ];
  for (const bid of system.linkedTimeBlockIds || []) {
    const found = blockPool.find(b => b.id === bid);
    if (found) timeBlocks.push(found);
    else missingIds.push(bid);
  }

  return {
    goals,
    targets,
    routines,
    reminders,
    timeBlocks,
    missingIds,
  };
}

export function getWeeklySystemReflectionQuestions(): string[] {
  return [
    'What worked smoothly this week?',
    'What created friction or hesitation?',
    'Which condition (energy, mood, time, environment) made action hardest?',
    'Was your minimum action genuinely small enough for a hard day?',
    'Was your anchor trigger real and reliably noticed?',
    'What single small adjustment would make next week easier?',
    'What counts as enough during a hard week?',
  ];
}


