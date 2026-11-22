import type { AppState } from './index';

export type SystemLevel = 'minimum' | 'standard' | 'stretch';
export type SystemStatus = 'active' | 'paused' | 'archived';
export type SystemPriority = 'essential' | 'high' | 'normal' | 'low';
export type SystemActionKind = 'check' | 'count' | 'duration' | 'step' | 'existing_practice';
export type SystemPauseReason = 'illness' | 'emergency' | 'travel' | 'rest' | 'custom';
export type SystemConditionMode =
  | 'normal'
  | 'low_energy'
  | 'bad_mood'
  | 'time_pressure'
  | 'travel'
  | 'interruption'
  | 'emergency'
  | 'illness';

export interface SystemActionLevel {
  level: SystemLevel;
  title: string;
  description: string;
  kind: SystemActionKind;
  targetValue?: number;
  unit?: string;
  linkedPracticeIds?: string[];
}

export interface LifeSystem {
  id: string;
  name: string;
  icon: string;
  purpose: string;
  whyItMatters?: string;
  domainId?: string | null;
  pillarId?: string | null;
  practiceIds: string[];
  linkedGoalIds: string[];
  linkedTargetIds: string[];
  linkedRoutineIds: string[];
  linkedReminderIds: string[];
  linkedTimeBlockIds: string[];
  minimum: SystemActionLevel;
  standard: SystemActionLevel;
  stretch?: SystemActionLevel;
  trigger?: string;
  preferredTime?: 'morning' | 'afternoon' | 'evening' | 'anytime';
  activeWeekdays?: number[];
  recoveryAction?: string;
  recoveryWindowMinutes?: number;
  lowEnergyPlan?: string;
  badMoodPlan?: string;
  timePressurePlan?: string;
  travelFallback?: string;
  interruptionPlan?: string;
  emergencyPlan?: string;
  illnessOrPainPause?: string;
  pausedReason?: SystemPauseReason;
  pausedNote?: string;
  weeklyReviewPrompt?: string;
  reviewCadence: 'weekly' | 'monthly';
  lastReviewedAt?: number;
  nextReviewDate?: string;
  priority: SystemPriority;
  status: SystemStatus;
  isVisibleToday: boolean;
  createdAt: number;
  updatedAt: number;
}

export function normalizeLifeSystem(input: Partial<LifeSystem>): LifeSystem {
  const now = Date.now();
  return {
    id: input.id || `system_${now}`,
    name: input.name?.trim() || 'Untitled system',
    icon: input.icon || '⚙️',
    purpose: input.purpose || '',
    whyItMatters: input.whyItMatters,
    domainId: input.domainId ?? null,
    pillarId: input.pillarId ?? null,
    practiceIds: Array.isArray(input.practiceIds) ? [...input.practiceIds] : [],
    linkedGoalIds: Array.isArray(input.linkedGoalIds) ? [...input.linkedGoalIds] : [],
    linkedTargetIds: Array.isArray(input.linkedTargetIds) ? [...input.linkedTargetIds] : [],
    linkedRoutineIds: Array.isArray(input.linkedRoutineIds) ? [...input.linkedRoutineIds] : [],
    linkedReminderIds: Array.isArray(input.linkedReminderIds) ? [...input.linkedReminderIds] : [],
    linkedTimeBlockIds: Array.isArray(input.linkedTimeBlockIds) ? [...input.linkedTimeBlockIds] : [],
    minimum: input.minimum || {
      level: 'minimum',
      title: 'Smallest useful action',
      description: '',
      kind: 'check',
    },
    standard: input.standard || {
      level: 'standard',
      title: 'Normal practice',
      description: '',
      kind: 'check',
    },
    stretch: input.stretch,
    trigger: input.trigger,
    preferredTime: input.preferredTime || 'anytime',
    activeWeekdays: input.activeWeekdays,
    recoveryAction: input.recoveryAction,
    recoveryWindowMinutes: input.recoveryWindowMinutes,
    lowEnergyPlan: input.lowEnergyPlan,
    badMoodPlan: input.badMoodPlan,
    timePressurePlan: input.timePressurePlan,
    travelFallback: input.travelFallback,
    interruptionPlan: input.interruptionPlan,
    emergencyPlan: input.emergencyPlan,
    illnessOrPainPause: input.illnessOrPainPause,
    pausedReason: input.pausedReason,
    pausedNote: input.pausedNote,
    weeklyReviewPrompt: input.weeklyReviewPrompt,
    reviewCadence: input.reviewCadence || 'weekly',
    lastReviewedAt: input.lastReviewedAt,
    nextReviewDate: input.nextReviewDate,
    priority: input.priority || 'normal',
    status: input.status || 'active',
    isVisibleToday: input.isVisibleToday ?? true,
    createdAt: input.createdAt || now,
    updatedAt: input.updatedAt || now,
  };
}

export function normalizeSystemsState(state: AppState): AppState {
  return {
    ...state,
    systems: Array.isArray(state.systems)
      ? state.systems.map(normalizeLifeSystem)
      : [],
  };
}
