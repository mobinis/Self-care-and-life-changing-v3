import {
  ConnectedTask,
  ConnectedGoal,
  ConnectedTimeBlock,
  TaskPillar,
  TaskPriority,
  GoalPriority,
  TransformationDomainKey,
  LinkedEntityType,
  TimeBlockDesignation
} from '../types/relationships';
import { calculateEndTime } from './timeBlockingEngine';
import { DateUtils } from './dateUtils';

export interface QuickAddTaskParams {
  title: string;
  description?: string;
  pillar?: TaskPillar;
  priority?: TaskPriority;
  energyLevel?: 'high' | 'medium' | 'low' | 'recovery';
  estimatedDurationMinutes?: number;
  scheduledDate?: string | null; // YYYY-MM-DD
  goalId?: string | null;
  domainId?: string | null;
  skillId?: string | null;
  tags?: string[];
  notes?: string;
  isBacklog?: boolean;
  scheduleTimeBlock?: boolean;
  startTime?: string; // HH:MM e.g. "10:00"
}

export interface QuickAddGoalParams {
  title: string;
  description?: string;
  domainId?: string | null;
  pillar?: TaskPillar;
  priority?: GoalPriority;
  targetDate?: string | null;
  initialMilestones?: string[];
  tags?: string[];
  notes?: string;
}

export interface QuickAddTimeBlockParams {
  title: string;
  date: string; // YYYY-MM-DD
  startTime: string; // HH:MM
  durationMinutes: number;
  category?: string;
  priority?: TaskPriority;
  designation?: TimeBlockDesignation;
  linkedEntityType?: LinkedEntityType;
  linkedEntityId?: string | null;
  tags?: string[];
  notes?: string;
}

export interface QuickAddHabitParams {
  name: string;
  pillarId: string;
  notes?: string;
  essentialInLowEnergy?: boolean;
  targetPerDay?: number;
}

export function validateTaskPayload(params: Partial<QuickAddTaskParams>): { valid: boolean; error?: string } {
  if (!params.title || !params.title.trim()) {
    return { valid: false, error: 'Task title is required.' };
  }
  if (params.estimatedDurationMinutes !== undefined && params.estimatedDurationMinutes < 5) {
    return { valid: false, error: 'Estimated duration must be at least 5 minutes.' };
  }
  if (params.scheduleTimeBlock && !params.startTime) {
    return { valid: false, error: 'Start time is required when scheduling directly as a time block.' };
  }
  return { valid: true };
}

export function validateGoalPayload(params: Partial<QuickAddGoalParams>): { valid: boolean; error?: string } {
  if (!params.title || !params.title.trim()) {
    return { valid: false, error: 'Goal title is required.' };
  }
  return { valid: true };
}

export function validateTimeBlockPayload(params: Partial<QuickAddTimeBlockParams>): { valid: boolean; error?: string } {
  if (!params.title || !params.title.trim()) {
    return { valid: false, error: 'Time block title is required.' };
  }
  if (!params.date) {
    return { valid: false, error: 'Date is required for time block.' };
  }
  if (!params.startTime || !/^\d{1,2}:\d{2}$/.test(params.startTime)) {
    return { valid: false, error: 'Valid start time (HH:MM) is required.' };
  }
  if (!params.durationMinutes || params.durationMinutes < 5) {
    return { valid: false, error: 'Duration must be at least 5 minutes.' };
  }
  return { valid: true };
}

export function createQuickAddTask(params: QuickAddTaskParams): {
  task: ConnectedTask;
  timeBlock?: ConnectedTimeBlock;
} {
  const now = Date.now();
  const taskId = `task_${now}_${Math.random().toString(36).substring(2, 7)}`;
  const duration = params.estimatedDurationMinutes || 30;
  const date = params.scheduledDate || DateUtils.todayStr();

  let blockId: string | null = null;
  let timeBlock: ConnectedTimeBlock | undefined;

  if (params.scheduleTimeBlock && params.startTime) {
    blockId = `block_${now}_${Math.random().toString(36).substring(2, 7)}`;
    const endTime = calculateEndTime(params.startTime, duration);
    timeBlock = {
      id: blockId,
      date,
      startTime: params.startTime,
      endTime,
      estimatedDurationMinutes: duration,
      actualDurationMinutes: duration,
      linkedEntityType: 'task',
      linkedEntityId: taskId,
      title: params.title.trim(),
      category: params.tags?.[0] || 'deep-work',
      tags: params.tags || ['task'],
      priority: params.priority || 'medium',
      designation: 'flexible',
      outcome: 'scheduled',
      checklist: [],
      notes: params.notes,
      createdAt: now,
      updatedAt: now
    };
  }

  const task: ConnectedTask = {
    id: taskId,
    title: params.title.trim(),
    description: params.description?.trim(),
    goalId: params.goalId || null,
    skillId: params.skillId || null,
    domainId: params.domainId || null,
    pillar: params.pillar || 'build',
    priority: params.priority || 'medium',
    status: 'todo',
    checklist: [],
    estimatedDurationMinutes: duration,
    actualDurationMinutes: duration,
    scheduledDate: date,
    timeBlockId: blockId,
    tags: [
      ...(params.tags || []),
      ...(params.energyLevel ? [`energy:${params.energyLevel}`] : [])
    ],
    notes: params.notes?.trim(),
    isBacklog: params.isBacklog !== undefined ? params.isBacklog : !params.scheduleTimeBlock,
    createdAt: now,
    updatedAt: now,
    completedAt: null
  };

  return { task, timeBlock };
}

export function createQuickAddGoal(params: QuickAddGoalParams): ConnectedGoal {
  const now = Date.now();
  const goalId = `goal_${now}_${Math.random().toString(36).substring(2, 7)}`;

  const milestones = (params.initialMilestones || [])
    .filter(m => m.trim().length > 0)
    .map((m, idx) => ({
      id: `ms_${goalId}_${idx + 1}`,
      title: m.trim(),
      isCompleted: false,
      completedAt: null
    }));

  return {
    id: goalId,
    domainId: params.domainId || null,
    title: params.title.trim(),
    description: params.description?.trim() || '',
    priority: params.priority || 'medium',
    status: 'active',
    skillIds: [],
    taskIds: [],
    habitIds: [],
    milestones,
    targetDate: params.targetDate || null,
    completedAt: null,
    progressPercent: 0,
    tags: params.tags || [],
    notes: params.notes?.trim(),
    createdAt: now,
    updatedAt: now
  };
}

export function createQuickAddTimeBlock(params: QuickAddTimeBlockParams): ConnectedTimeBlock {
  const now = Date.now();
  const blockId = `block_${now}_${Math.random().toString(36).substring(2, 7)}`;
  const endTime = calculateEndTime(params.startTime, params.durationMinutes);

  return {
    id: blockId,
    date: params.date,
    startTime: params.startTime,
    endTime,
    estimatedDurationMinutes: params.durationMinutes,
    actualDurationMinutes: params.durationMinutes,
    linkedEntityType: params.linkedEntityType || 'standalone',
    linkedEntityId: params.linkedEntityId || null,
    title: params.title.trim(),
    category: params.category || 'deep-work',
    tags: params.tags || [],
    priority: params.priority || 'medium',
    designation: params.designation || 'flexible',
    outcome: 'scheduled',
    checklist: [],
    notes: params.notes?.trim(),
    createdAt: now,
    updatedAt: now
  };
}
