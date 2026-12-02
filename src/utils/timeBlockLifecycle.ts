import type { TimeBlockTask } from '../types';
import { DateUtils } from './dateUtils';
import {
  calculateEndTime,
  parseTimeMinutes,
  sortTimeBlockTasksChronologically,
} from './timeBlockingEngine';

export type CanonicalBlockState =
  | 'scheduled'
  | 'active'
  | 'completed'
  | 'skipped'
  | 'missed'
  | 'unscheduled';

export type DayPeriodKey = 'morning' | 'afternoon' | 'evening';

export interface DerivedBlockStateInfo {
  canonicalState: CanonicalBlockState;
  isPaused: boolean;
  isCurrentWindow: boolean;
  isNext: boolean;
  isLate: boolean;
  startMinute: number;
  endMinute: number;
  durationMinutes: number;
  stateLabel: string;
  timeRangeLabel: string;
}

export interface TimelineAgendaEntry {
  block: TimeBlockTask;
  derived: DerivedBlockStateInfo;
  period: DayPeriodKey;
  gapBeforeMinutes: number;
  gapStartTime: string | null;
}

export interface DayPeriodGroup {
  key: DayPeriodKey;
  label: string;
  entries: TimelineAgendaEntry[];
}

export interface HierarchicalDayTimeline {
  selectedDate: string;
  isToday: boolean;
  isPastDay: boolean;
  lowEnergyMode: boolean;
  focalBlock: TimelineAgendaEntry | null;
  upNextAfterFocal: TimelineAgendaEntry | null;
  recoveryBlocks: TimelineAgendaEntry[];
  timelinePeriods: DayPeriodGroup[];
  timelineEntries: TimelineAgendaEntry[];
  unscheduledBlocks: Array<{ block: TimeBlockTask; derived: DerivedBlockStateInfo }>;
  archiveBlocks: Array<{ block: TimeBlockTask; derived: DerivedBlockStateInfo }>;
  counts: {
    scheduled: number;
    active: number;
    completed: number;
    skipped: number;
    missed: number;
    unscheduled: number;
    totalActionable: number;
    remainingPlannedMinutes: number;
  };
}

export function formatMinutesToHHMM(totalMinutes: number): string {
  const clamped = Math.max(0, Math.min(23 * 60 + 59, Math.round(totalMinutes)));
  const h = Math.floor(clamped / 60);
  const m = clamped % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
}

export function getBlockDurationMinutes(task: TimeBlockTask): number {
  return Math.max(5, task.actualDurationMinutes || task.estimatedDurationMinutes || 30);
}

export function getDayPeriodForMinute(startMinute: number): DayPeriodKey {
  if (startMinute < 12 * 60) return 'morning';
  if (startMinute < 17 * 60) return 'afternoon';
  return 'evening';
}

const PERIOD_LABELS: Record<DayPeriodKey, string> = {
  morning: 'Morning',
  afternoon: 'Afternoon',
  evening: 'Evening',
};

/**
 * Pure status derivation distinguishing all 6 canonical block states:
 * scheduled | active | completed | skipped | missed | unscheduled
 * Preserves existing TimeBlockTask schema compatibility (no migration needed).
 */
export function deriveCanonicalBlockState(
  task: TimeBlockTask,
  options: {
    todayStr?: string;
    selectedDate?: string;
    nowMinutes?: number;
  } = {}
): DerivedBlockStateInfo {
  const todayStr = options.todayStr || DateUtils.todayStr();
  const blockDate = task.date || options.selectedDate || todayStr;
  const isToday = blockDate === todayStr;
  const isPastDay = blockDate < todayStr;
  const effectiveNowMinutes =
    typeof options.nowMinutes === 'number'
      ? options.nowMinutes
      : (() => {
          const d = new Date();
          return d.getHours() * 60 + d.getMinutes();
        })();

  const durationMinutes = getBlockDurationMinutes(task);
  const hasScheduleSlot = Boolean(task.inTimeline && task.scheduledTime && task.scheduledTime.trim() !== '');
  const startMinute = hasScheduleSlot ? parseTimeMinutes(task.scheduledTime) : 0;
  const rawEndMinute =
    hasScheduleSlot && task.plannedEndTime
      ? parseTimeMinutes(task.plannedEndTime)
      : startMinute + durationMinutes;
  const endMinute = hasScheduleSlot ? Math.max(startMinute + 5, rawEndMinute) : 0;
  const endTimeLabel = hasScheduleSlot
    ? task.plannedEndTime || calculateEndTime(task.scheduledTime, durationMinutes)
    : '';
  const timeRangeLabel = hasScheduleSlot ? `${task.scheduledTime} – ${endTimeLabel}` : 'Unscheduled';

  const isDone = Boolean(task.completed) || task.status === 'done' || task.outcome === 'completed';
  const isSkipped = !isDone && (task.status === 'skipped' || task.outcome === 'skipped');
  const isPaused = !isDone && !isSkipped && (task.status === 'paused' || task.outcome === 'interrupted' || task.outcome === 'blocked');

  if (isDone) {
    return {
      canonicalState: 'completed',
      isPaused: false,
      isCurrentWindow: false,
      isNext: false,
      isLate: false,
      startMinute,
      endMinute,
      durationMinutes,
      stateLabel: 'Completed',
      timeRangeLabel,
    };
  }

  if (isSkipped) {
    return {
      canonicalState: 'skipped',
      isPaused: false,
      isCurrentWindow: false,
      isNext: false,
      isLate: false,
      startMinute,
      endMinute,
      durationMinutes,
      stateLabel: 'Skipped',
      timeRangeLabel,
    };
  }

  if (!hasScheduleSlot) {
    return {
      canonicalState: 'unscheduled',
      isPaused,
      isCurrentWindow: false,
      isNext: false,
      isLate: false,
      startMinute: 0,
      endMinute: 0,
      durationMinutes,
      stateLabel: isPaused ? 'Unscheduled · Paused' : 'Unscheduled',
      timeRangeLabel: 'No time set',
    };
  }

  const isInTimeWindow =
    isToday && effectiveNowMinutes >= startMinute && effectiveNowMinutes < endMinute;
  const isExplicitlyActive = task.status === 'inProgress' && !isPaused;
  const isPastScheduledEnd = (isToday && effectiveNowMinutes >= endMinute) || isPastDay;

  if (isExplicitlyActive || (isInTimeWindow && !isPaused)) {
    return {
      canonicalState: 'active',
      isPaused: false,
      isCurrentWindow: isInTimeWindow,
      isNext: false,
      isLate: false,
      startMinute,
      endMinute,
      durationMinutes,
      stateLabel: isExplicitlyActive && !isInTimeWindow ? 'Active · Timer running' : 'Active',
      timeRangeLabel,
    };
  }

  if (isPastScheduledEnd) {
    return {
      canonicalState: 'missed',
      isPaused,
      isCurrentWindow: false,
      isNext: false,
      isLate: true,
      startMinute,
      endMinute,
      durationMinutes,
      stateLabel: isPaused ? 'Missed · Paused' : 'Missed',
      timeRangeLabel,
    };
  }

  return {
    canonicalState: 'scheduled',
    isPaused,
    isCurrentWindow: false,
    isNext: false,
    isLate: false,
    startMinute,
    endMinute,
    durationMinutes,
    stateLabel: isPaused ? 'Scheduled · Paused' : 'Scheduled',
    timeRangeLabel,
  };
}

/**
 * Finds the next open chronological gap on `selectedDate` for a block of `durationMinutes`.
 * Respects current time when scheduling for today so suggestions never fall in the past.
 */
export function findNextFreeTimeSlot(
  tasks: TimeBlockTask[],
  selectedDate: string,
  durationMinutes: number,
  options: {
    todayStr?: string;
    nowMinutes?: number;
    startHour?: number;
    endHour?: number;
    excludeBlockId?: string;
  } = {}
): { startTime: string; endTime: string; startMinute: number } | null {
  const duration = Math.max(5, durationMinutes);
  const todayStr = options.todayStr || DateUtils.todayStr();
  const startHour = options.startHour ?? 6;
  const endHour = options.endHour ?? 23;
  const dayStartMin = startHour * 60;
  const dayEndMin = Math.min(24 * 60, (endHour + 1) * 60);

  let earliestMin = dayStartMin;
  if (selectedDate === todayStr) {
    const rawNow =
      typeof options.nowMinutes === 'number'
        ? options.nowMinutes
        : (() => {
            const d = new Date();
            return d.getHours() * 60 + d.getMinutes();
          })();
    // Round up cleanly to nearest 5 minutes
    const roundedNow = Math.ceil(rawNow / 5) * 5;
    earliestMin = Math.max(dayStartMin, roundedNow);
  }

  const occupied = sortTimeBlockTasksChronologically(
    tasks.filter(
      t =>
        t.id !== options.excludeBlockId &&
        t.date === selectedDate &&
        t.inTimeline &&
        Boolean(t.scheduledTime) &&
        t.status !== 'skipped' &&
        t.outcome !== 'skipped'
    )
  ).map(t => {
    const s = parseTimeMinutes(t.scheduledTime);
    const e = t.plannedEndTime ? parseTimeMinutes(t.plannedEndTime) : s + getBlockDurationMinutes(t);
    return { start: s, end: Math.max(s + 5, e) };
  });

  let cursor = earliestMin;
  for (const interval of occupied) {
    if (interval.end <= cursor) continue;
    if (interval.start - cursor >= duration) {
      const startTime = formatMinutesToHHMM(cursor);
      return {
        startTime,
        endTime: calculateEndTime(startTime, duration),
        startMinute: cursor,
      };
    }
    cursor = Math.max(cursor, interval.end);
  }

  if (dayEndMin - cursor >= duration) {
    const startTime = formatMinutesToHHMM(cursor);
    return {
      startTime,
      endTime: calculateEndTime(startTime, duration),
      startMinute: cursor,
    };
  }

  return null;
}

/**
 * Pure hierarchical selector for a day's Time Blocking workspace.
 * Groups blocks cleanly into Focal (Now/Next), Needs Recovery, Chronological Periods
 * (Morning/Afternoon/Evening), Unscheduled Pool, and Completed & Skipped Archive.
 */
export function buildHierarchicalDayTimeline(
  tasks: TimeBlockTask[],
  options: {
    selectedDate?: string;
    todayStr?: string;
    nowMinutes?: number;
    lowEnergyMode?: boolean;
  } = {}
): HierarchicalDayTimeline {
  const todayStr = options.todayStr || DateUtils.todayStr();
  const selectedDate = options.selectedDate || todayStr;
  const isToday = selectedDate === todayStr;
  const isPastDay = selectedDate < todayStr;
  const lowEnergyMode = Boolean(options.lowEnergyMode);
  const effectiveNowMinutes =
    typeof options.nowMinutes === 'number'
      ? options.nowMinutes
      : (() => {
          const d = new Date();
          return d.getHours() * 60 + d.getMinutes();
        })();

  const dayTasks = tasks.filter(t => (t.date || selectedDate) === selectedDate);
  const scheduledRaw = sortTimeBlockTasksChronologically(
    dayTasks.filter(t => t.inTimeline && Boolean(t.scheduledTime && t.scheduledTime.trim()))
  );
  const unscheduledRaw = dayTasks.filter(
    t => !t.inTimeline || !t.scheduledTime || t.scheduledTime.trim() === ''
  );

  // Derive states for scheduled timeline items
  const scheduledWithDerived = scheduledRaw.map(block => ({
    block,
    derived: deriveCanonicalBlockState(block, {
      todayStr,
      selectedDate,
      nowMinutes: effectiveNowMinutes,
    }),
  }));

  // Mark the first upcoming non-paused scheduled item as isNext
  let markedNext = false;
  for (const item of scheduledWithDerived) {
    if (
      item.derived.canonicalState === 'scheduled' &&
      !item.derived.isPaused &&
      !markedNext &&
      (!isToday || item.derived.startMinute >= effectiveNowMinutes)
    ) {
      item.derived.isNext = true;
      item.derived.stateLabel = 'Up Next';
      markedNext = true;
    }
  }

  // Fallback next if paused scheduled exists
  if (!markedNext) {
    const firstScheduled = scheduledWithDerived.find(i => i.derived.canonicalState === 'scheduled');
    if (firstScheduled) {
      firstScheduled.derived.isNext = true;
      firstScheduled.derived.stateLabel = firstScheduled.derived.isPaused ? 'Up Next · Paused' : 'Up Next';
    }
  }

  const timelineEntries: TimelineAgendaEntry[] = [];
  const activeOrUpcomingEntries = scheduledWithDerived.filter(
    i =>
      i.derived.canonicalState === 'active' ||
      i.derived.canonicalState === 'scheduled' ||
      i.derived.canonicalState === 'missed'
  );

  for (let idx = 0; idx < activeOrUpcomingEntries.length; idx++) {
    const cur = activeOrUpcomingEntries[idx];
    const prev = idx > 0 ? activeOrUpcomingEntries[idx - 1] : null;
    const gapBefore = prev ? cur.derived.startMinute - prev.derived.endMinute : 0;
    timelineEntries.push({
      block: cur.block,
      derived: cur.derived,
      period: getDayPeriodForMinute(cur.derived.startMinute),
      gapBeforeMinutes: gapBefore >= 15 ? gapBefore : 0,
      gapStartTime: gapBefore >= 15 && prev ? formatMinutesToHHMM(prev.derived.endMinute) : null,
    });
  }

  // Focal block priority: Active -> Up Next (upcoming scheduled) -> Paused scheduled -> First missed
  const focalBlock =
    timelineEntries.find(e => e.derived.canonicalState === 'active') ||
    timelineEntries.find(e => e.derived.isNext) ||
    timelineEntries.find(e => e.derived.canonicalState === 'scheduled') ||
    null;

  const upNextAfterFocal = focalBlock
    ? timelineEntries.find(
        e =>
          e.block.id !== focalBlock.block.id &&
          e.derived.canonicalState === 'scheduled' &&
          e.derived.startMinute >= focalBlock.derived.startMinute
      ) || null
    : null;

  const recoveryBlocks = timelineEntries.filter(
    e => e.derived.canonicalState === 'missed' || (e.derived.canonicalState === 'scheduled' && e.derived.isPaused)
  );

  const periodOrder: DayPeriodKey[] = ['morning', 'afternoon', 'evening'];
  const timelinePeriods: DayPeriodGroup[] = periodOrder
    .map(key => ({
      key,
      label: PERIOD_LABELS[key],
      entries: timelineEntries.filter(e => e.period === key),
    }))
    .filter(g => g.entries.length > 0);

  // Unscheduled + Archive buckets
  const unscheduledBlocks: Array<{ block: TimeBlockTask; derived: DerivedBlockStateInfo }> = [];
  const archiveBlocks: Array<{ block: TimeBlockTask; derived: DerivedBlockStateInfo }> = [];

  for (const block of scheduledWithDerived) {
    if (block.derived.canonicalState === 'completed' || block.derived.canonicalState === 'skipped') {
      archiveBlocks.push(block);
    }
  }

  for (const block of unscheduledRaw) {
    const derived = deriveCanonicalBlockState(block, {
      todayStr,
      selectedDate,
      nowMinutes: effectiveNowMinutes,
    });
    if (derived.canonicalState === 'completed' || derived.canonicalState === 'skipped') {
      archiveBlocks.push({ block, derived });
    } else {
      unscheduledBlocks.push({ block, derived });
    }
  }

  const allDerived = [
    ...scheduledWithDerived.map(s => s.derived),
    ...unscheduledBlocks.map(u => u.derived),
    ...archiveBlocks.filter(a => !a.block.inTimeline).map(a => a.derived),
  ];

  const counts = {
    scheduled: allDerived.filter(d => d.canonicalState === 'scheduled').length,
    active: allDerived.filter(d => d.canonicalState === 'active').length,
    completed: allDerived.filter(d => d.canonicalState === 'completed').length,
    skipped: allDerived.filter(d => d.canonicalState === 'skipped').length,
    missed: allDerived.filter(d => d.canonicalState === 'missed').length,
    unscheduled: unscheduledBlocks.length,
    totalActionable:
      allDerived.filter(
        d =>
          d.canonicalState === 'scheduled' ||
          d.canonicalState === 'active' ||
          d.canonicalState === 'missed'
      ).length + unscheduledBlocks.length,
    remainingPlannedMinutes: timelineEntries.reduce((sum, e) => sum + e.derived.durationMinutes, 0),
  };

  return {
    selectedDate,
    isToday,
    isPastDay,
    lowEnergyMode,
    focalBlock,
    upNextAfterFocal,
    recoveryBlocks,
    timelinePeriods,
    timelineEntries,
    unscheduledBlocks,
    archiveBlocks,
    counts,
  };
}

export interface QuickCreateBlockInput {
  title: string;
  date: string;
  durationMinutes?: number;
  placement: 'next_free' | 'now' | 'specific_time' | 'unscheduled';
  startTime?: string;
  category?: string;
  energy?: 'low' | 'medium' | 'high';
  notes?: string;
  linkedSystemId?: string;
  linkedEntityId?: string;
  linkedReminderId?: string;
  nowMinutes?: number;
  todayStr?: string;
}

export function createTimeBlockTask(
  existingTasks: TimeBlockTask[],
  input: QuickCreateBlockInput
): { tasks: TimeBlockTask[]; created: TimeBlockTask } {
  const title = input.title.trim() || 'Untitled Block';
  const duration = Math.max(5, Math.round(input.durationMinutes || 25));
  const nowIso = new Date().toISOString();
  const todayStr = input.todayStr || DateUtils.todayStr();

  let inTimeline = true;
  let scheduledTime = '';
  let plannedEndTime: string | undefined;
  let status: TimeBlockTask['status'] = 'planned';
  let actualStartTime: string | undefined;

  if (input.placement === 'unscheduled') {
    inTimeline = false;
    scheduledTime = '';
    plannedEndTime = undefined;
  } else if (input.placement === 'now') {
    const nowMin =
      typeof input.nowMinutes === 'number'
        ? input.nowMinutes
        : (() => {
            const d = new Date();
            return d.getHours() * 60 + d.getMinutes();
          })();
    scheduledTime = formatMinutesToHHMM(nowMin);
    plannedEndTime = calculateEndTime(scheduledTime, duration);
    status = 'inProgress';
    actualStartTime = scheduledTime;
  } else if (input.placement === 'next_free') {
    const slot = findNextFreeTimeSlot(existingTasks, input.date, duration, {
      todayStr,
      nowMinutes: input.nowMinutes,
    });
    if (slot) {
      scheduledTime = slot.startTime;
      plannedEndTime = slot.endTime;
    } else {
      inTimeline = false;
      scheduledTime = '';
      plannedEndTime = undefined;
    }
  } else {
    scheduledTime = input.startTime || '09:00';
    plannedEndTime = calculateEndTime(scheduledTime, duration);
  }

  const created: TimeBlockTask = {
    id: `tb_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`,
    title,
    date: input.date,
    scheduledTime,
    plannedEndTime,
    inTimeline,
    category: input.category || 'deep-work',
    energy: input.energy || 'medium',
    estimatedDurationMinutes: duration,
    actualDurationMinutes: duration,
    status,
    actualStartTime,
    completed: false,
    completedAt: null,
    notes: input.notes?.trim() || undefined,
    linkedSystemId: input.linkedSystemId || undefined,
    linkedEntityId: !input.linkedSystemId && input.linkedEntityId ? input.linkedEntityId : undefined,
    linkedReminderId: input.linkedReminderId || undefined,
    createdAt: nowIso,
    updatedAt: nowIso,
  };

  return {
    tasks: sortTimeBlockTasksChronologically([...existingTasks, created]),
    created,
  };
}

export function startTimeBlock(
  tasks: TimeBlockTask[],
  blockId: string,
  options: { nowTimeStr?: string; todayStr?: string } = {}
): TimeBlockTask[] {
  const nowTime = options.nowTimeStr || DateUtils.nowTimeStr();
  const todayStr = options.todayStr || DateUtils.todayStr();
  const nowIso = new Date().toISOString();

  return tasks.map(t => {
    if (t.id !== blockId) return t;
    const duration = getBlockDurationMinutes(t);
    const hasSlot = Boolean(t.inTimeline && t.scheduledTime);
    const startTime = hasSlot ? t.scheduledTime : nowTime;
    return {
      ...t,
      date: t.date || todayStr,
      inTimeline: true,
      scheduledTime: startTime,
      plannedEndTime: hasSlot ? (t.plannedEndTime || calculateEndTime(startTime, duration)) : calculateEndTime(startTime, duration),
      completed: false,
      completedAt: null,
      status: 'inProgress',
      outcome: undefined,
      actualStartTime: t.actualStartTime || nowTime,
      updatedAt: nowIso,
    };
  });
}

export function pauseTimeBlock(
  tasks: TimeBlockTask[],
  blockId: string,
  reason = 'Paused calmly'
): TimeBlockTask[] {
  const nowIso = new Date().toISOString();
  return tasks.map(t => {
    if (t.id !== blockId) return t;
    return {
      ...t,
      completed: false,
      status: 'paused',
      outcome: 'interrupted',
      contextReason: reason,
      updatedAt: nowIso,
    };
  });
}

export function resumeTimeBlock(
  tasks: TimeBlockTask[],
  blockId: string,
  options: { nowTimeStr?: string; todayStr?: string } = {}
): TimeBlockTask[] {
  const nowTime = options.nowTimeStr || DateUtils.nowTimeStr();
  const todayStr = options.todayStr || DateUtils.todayStr();
  const nowIso = new Date().toISOString();

  return tasks.map(t => {
    if (t.id !== blockId) return t;
    const duration = getBlockDurationMinutes(t);
    const hasSlot = Boolean(t.inTimeline && t.scheduledTime);
    const startTime = hasSlot ? t.scheduledTime : nowTime;
    return {
      ...t,
      date: t.date || todayStr,
      inTimeline: true,
      scheduledTime: startTime,
      plannedEndTime: t.plannedEndTime || calculateEndTime(startTime, duration),
      completed: false,
      completedAt: null,
      status: 'inProgress',
      outcome: undefined,
      actualStartTime: t.actualStartTime || nowTime,
      contextReason: undefined,
      updatedAt: nowIso,
    };
  });
}

export function completeOrReopenTimeBlock(
  tasks: TimeBlockTask[],
  blockId: string,
  nowIso = new Date().toISOString()
): { tasks: TimeBlockTask[]; becameCompleted: boolean } {
  let becameCompleted = false;
  const next = tasks.map(t => {
    if (t.id !== blockId) return t;
    const currentlyDone = Boolean(t.completed) || t.status === 'done' || t.outcome === 'completed';
    becameCompleted = !currentlyDone;
    if (becameCompleted) {
      return {
        ...t,
        completed: true,
        completedAt: nowIso,
        status: 'done' as const,
        outcome: 'completed' as const,
        updatedAt: nowIso,
      };
    }
    return {
      ...t,
      completed: false,
      completedAt: null,
      status: 'planned' as const,
      outcome: 'not_started' as const,
      updatedAt: nowIso,
    };
  });
  return { tasks: next, becameCompleted };
}

export function skipTimeBlock(
  tasks: TimeBlockTask[],
  blockId: string,
  reason = 'Skipped intentionally; history preserved'
): TimeBlockTask[] {
  const nowIso = new Date().toISOString();
  return tasks.map(t => {
    if (t.id !== blockId) return t;
    return {
      ...t,
      completed: false,
      completedAt: null,
      status: 'skipped',
      outcome: 'skipped',
      contextReason: reason,
      updatedAt: nowIso,
    };
  });
}

export type RescheduleTarget =
  | { mode: 'time'; dateStr?: string; startTime: string; durationMinutes?: number }
  | { mode: 'next_free'; dateStr: string; nowMinutes?: number; todayStr?: string }
  | { mode: 'offset_minutes'; offsetMinutes: number; todayStr?: string }
  | { mode: 'tomorrow'; startTime?: string; todayStr?: string }
  | { mode: 'unscheduled' }
  | { mode: 'recover_15m'; startTime?: string; todayStr?: string };

/**
 * Non-cascading single-block reschedule / recovery helper.
 * Never shifts sibling blocks and preserves completion history.
 */
export function rescheduleTimeBlock(
  tasks: TimeBlockTask[],
  blockId: string,
  target: RescheduleTarget
): TimeBlockTask[] {
  const nowIso = new Date().toISOString();
  const targetBlock = tasks.find(t => t.id === blockId);
  if (!targetBlock) return tasks;

  const duration = getBlockDurationMinutes(targetBlock);

  if (target.mode === 'unscheduled') {
    return tasks.map(t =>
      t.id !== blockId
        ? t
        : {
            ...t,
            inTimeline: false,
            scheduledTime: '',
            plannedEndTime: undefined,
            completed: false,
            completedAt: null,
            status: 'planned',
            outcome: 'rescheduled',
            updatedAt: nowIso,
          }
    );
  }

  if (target.mode === 'next_free') {
    const slot = findNextFreeTimeSlot(tasks, target.dateStr, duration, {
      todayStr: target.todayStr,
      nowMinutes: target.nowMinutes,
      excludeBlockId: blockId,
    });
    const startTime = slot ? slot.startTime : '16:00';
    const endTime = slot ? slot.endTime : calculateEndTime(startTime, duration);
    return sortTimeBlockTasksChronologically(
      tasks.map(t =>
        t.id !== blockId
          ? t
          : {
              ...t,
              date: target.dateStr,
              inTimeline: true,
              scheduledTime: startTime,
              plannedEndTime: endTime,
              completed: false,
              completedAt: null,
              status: 'planned',
              outcome: 'rescheduled',
              contextReason: 'Scheduled into open slot',
              updatedAt: nowIso,
            }
      )
    );
  }

  if (target.mode === 'offset_minutes') {
    const baseMin = targetBlock.scheduledTime ? parseTimeMinutes(targetBlock.scheduledTime) : 9 * 60;
    const nextStartMin = Math.min(23 * 60 + 30, Math.max(0, baseMin + target.offsetMinutes));
    const startTime = formatMinutesToHHMM(nextStartMin);
    const endTime = calculateEndTime(startTime, duration);
    return sortTimeBlockTasksChronologically(
      tasks.map(t =>
        t.id !== blockId
          ? t
          : {
              ...t,
              date: t.date || target.todayStr || DateUtils.todayStr(),
              inTimeline: true,
              scheduledTime: startTime,
              plannedEndTime: endTime,
              completed: false,
              completedAt: null,
              status: 'planned',
              outcome: 'rescheduled',
              updatedAt: nowIso,
            }
      )
    );
  }

  if (target.mode === 'tomorrow') {
    const baseDate = targetBlock.date || target.todayStr || DateUtils.todayStr();
    const tomorrow = DateUtils.addDays(baseDate, 1);
    const startTime = target.startTime || targetBlock.scheduledTime || '09:00';
    const endTime = calculateEndTime(startTime, duration);
    return sortTimeBlockTasksChronologically(
      tasks.map(t =>
        t.id !== blockId
          ? t
          : {
              ...t,
              date: tomorrow,
              inTimeline: true,
              scheduledTime: startTime,
              plannedEndTime: endTime,
              completed: false,
              completedAt: null,
              status: 'planned',
              outcome: 'postponed',
              contextReason: 'Moved to tomorrow',
              updatedAt: nowIso,
            }
      )
    );
  }

  if (target.mode === 'recover_15m') {
    const reducedMinutes = Math.min(15, duration);
    const startTime = target.startTime || targetBlock.scheduledTime || DateUtils.nowTimeStr();
    const endTime = calculateEndTime(startTime, reducedMinutes);
    return sortTimeBlockTasksChronologically(
      tasks.map(t =>
        t.id !== blockId
          ? t
          : {
              ...t,
              date: t.date || target.todayStr || DateUtils.todayStr(),
              inTimeline: true,
              scheduledTime: startTime,
              plannedEndTime: endTime,
              estimatedDurationMinutes: reducedMinutes,
              actualDurationMinutes: reducedMinutes,
              completed: false,
              completedAt: null,
              status: 'inProgress',
              outcome: 'partly_done',
              actualStartTime: startTime,
              contextReason: 'Switched to 15-minute recovery step',
              updatedAt: nowIso,
            }
      )
    );
  }

  // target.mode === 'time'
  const finalDuration = Math.max(5, target.durationMinutes || duration);
  const endTime = calculateEndTime(target.startTime, finalDuration);
  return sortTimeBlockTasksChronologically(
    tasks.map(t =>
      t.id !== blockId
        ? t
        : {
            ...t,
            date: target.dateStr || t.date,
            inTimeline: true,
            scheduledTime: target.startTime,
            plannedEndTime: endTime,
            estimatedDurationMinutes: finalDuration,
            actualDurationMinutes: finalDuration,
            completed: false,
            completedAt: null,
            status: 'planned',
            outcome: 'rescheduled',
            updatedAt: nowIso,
          }
    )
  );
}
