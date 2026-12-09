import type { CategoryTag, TimeBlockTask, TimeBlockingSettings } from '../types';
import { DateUtils } from './dateUtils';
import {
  calculateEndTime,
  isValidHHMM,
  parseTimeMinutes,
  sortTimeBlockTasksChronologically,
} from './timeBlockingEngine';
export { formatEnergyCheckInLabel } from './timeBlockingAnalytics';

export type CanonicalBlockState =
  | 'scheduled'
  | 'active'
  | 'completed'
  | 'skipped'
  | 'missed'
  | 'unscheduled';

export type DayPeriodKey = 'morning' | 'afternoon' | 'evening';

export type BlockDisplayStateKey =
  | 'planned'
  | 'ready'
  | 'active'
  | 'paused'
  | 'completed'
  | 'partial'
  | 'missed'
  | 'interrupted'
  | 'recovered'
  | 'cancelled'
  | 'flexible'
  | 'retired';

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
  displayStateKey: BlockDisplayStateKey;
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

export interface BlockConflictReport {
  hasOverlap: boolean;
  hasBufferCollision: boolean;
  directConflicts: TimeBlockTask[];
  bufferConflicts: TimeBlockTask[];
  explanation: string;
}

export interface DialArcSlice {
  blockId: string;
  title: string;
  startMinuteInDay: number;
  endMinuteInDay: number;
  startAngleDeg: number;
  sweepAngleDeg: number;
  displayStateKey: BlockDisplayStateKey;
  stateLabel: string;
  timeRangeLabel: string;
  isFlexible: boolean;
  isMidnightContinuation: boolean;
  isProtectedRecovery: boolean;
  categoryColorHex: string | null;
  accessibleDescription: string;
}

export interface WaveDialDayProjection {
  selectedDate: string;
  timeline: HierarchicalDayTimeline;
  dialSlices: DialArcSlice[];
  currentMinuteInDay: number;
  activeCountdownLabel: string | null;
}

export function formatMinutesToHHMM(totalMinutes: number): string {
  const clamped = Math.max(0, Math.min(23 * 60 + 59, Math.round(totalMinutes)));
  const h = Math.floor(clamped / 60);
  const m = clamped % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
}

export function getBlockDurationMinutes(task: TimeBlockTask): number {
  const isDone =
    Boolean(task.completed) ||
    task.status === 'done' ||
    task.outcome === 'completed' ||
    task.outcome === 'overran';
  const raw = isDone && task.actualDurationMinutes > 0
    ? task.actualDurationMinutes
    : task.estimatedDurationMinutes > 0
      ? task.estimatedDurationMinutes
      : task.actualDurationMinutes > 0
        ? task.actualDurationMinutes
        : 30;
  return Math.max(5, raw);
}

export function getDayPeriodForMinute(startMinute: number): DayPeriodKey {
  const norm = ((startMinute % 1440) + 1440) % 1440;
  if (norm < 12 * 60) return 'morning';
  if (norm < 17 * 60) return 'afternoon';
  return 'evening';
}

const PERIOD_LABELS: Record<DayPeriodKey, string> = {
  morning: 'Morning',
  afternoon: 'Afternoon',
  evening: 'Evening',
};

export function resolveChapterLabel(
  key: DayPeriodKey,
  settings?: TimeBlockingSettings | null
): string {
  const custom = settings?.chapterLabels?.[key];
  return custom && custom.trim() ? custom.trim() : PERIOD_LABELS[key];
}

export function resolveEffectiveBlockTitle(task: TimeBlockTask): string {
  if (task.activeScopeVariant === 'minimum' && task.minimumTitle?.trim()) {
    return task.minimumTitle.trim();
  }
  if (task.activeScopeVariant === 'stretch' && task.stretchTitle?.trim()) {
    return task.stretchTitle.trim();
  }
  return task.standardTitle?.trim() || task.title;
}

export function resolveEffectiveBlockDuration(task: TimeBlockTask): number {
  let variantDur: number | undefined;
  if (task.activeScopeVariant === 'minimum') variantDur = task.minimumDurationMinutes;
  else if (task.activeScopeVariant === 'stretch') variantDur = task.stretchDurationMinutes;
  else variantDur = task.standardDurationMinutes;
  return typeof variantDur === 'number' && variantDur > 0
    ? variantDur
    : getBlockDurationMinutes(task);
}

export function resolveBufferMeaning(task: TimeBlockTask): 'protected' | 'flexible' | 'optional' {
  if (task.bufferMeaning === 'protected' || task.isProtectedRecovery || task.category === 'recovery') {
    return 'protected';
  }
  if (task.bufferMeaning === 'flexible' || task.isFlexible) {
    return 'flexible';
  }
  return 'optional';
}

export function formatBufferMeaningLabel(task: TimeBlockTask): string {
  const m = resolveBufferMeaning(task);
  if (m === 'protected') return 'Protected buffer';
  if (m === 'flexible') return 'Flexible buffer';
  return 'Optional buffer';
}

export function sanitizeCorruptBlockOrNull(task: TimeBlockTask | null | undefined): TimeBlockTask | null {
  if (!task || !task.id || !task.id.trim()) return null;
  const safeTitle = task.title?.trim() || 'Untitled Block';
  const safeDur = Math.max(5, Math.min(480, Math.round(task.estimatedDurationMinutes || 30)));
  const safeStart = isValidHHMM(task.scheduledTime) ? task.scheduledTime.trim() : '';
  const safeEnd = isValidHHMM(task.plannedEndTime)
    ? task.plannedEndTime!.trim()
    : safeStart && task.inTimeline && !task.isFlexible
      ? calculateEndTime(safeStart, safeDur)
      : undefined;
  const safeWinStart = isValidHHMM(task.windowStart) ? task.windowStart!.trim() : undefined;
  const safeWinEnd = isValidHHMM(task.windowEnd) ? task.windowEnd!.trim() : undefined;
  const validTimeline = Boolean(task.inTimeline && (safeStart || (task.isFlexible && safeWinStart)));
  return {
    ...task,
    title: safeTitle,
    estimatedDurationMinutes: safeDur,
    scheduledTime: validTimeline && !task.isFlexible ? safeStart : '',
    plannedEndTime: validTimeline && !task.isFlexible ? safeEnd : undefined,
    windowStart: safeWinStart,
    windowEnd: safeWinEnd,
    inTimeline: validTimeline,
  };
}

/**
 * Pure status derivation distinguishing all canonical block states + displayStateKey.
 * Handles malformed HH:mm safely, flexible windows, midnight-crossing spans, pause/retire/recovery.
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
  const hasExactSlot = Boolean(task.inTimeline && !task.isFlexible && isValidHHMM(task.scheduledTime));
  const hasFlexWindow = Boolean(task.isFlexible && isValidHHMM(task.windowStart));
  const hasMalformedSlot = Boolean(
    task.inTimeline && !task.isFlexible && task.scheduledTime && task.scheduledTime.trim() !== '' && !isValidHHMM(task.scheduledTime)
  );
  const effectiveTimeStr = hasExactSlot
    ? task.scheduledTime.trim()
    : hasFlexWindow
      ? task.windowStart!.trim()
      : '';
  const hasTimelinePlacement = hasExactSlot || (Boolean(task.inTimeline) && hasFlexWindow);

  const startMinute = hasTimelinePlacement ? parseTimeMinutes(effectiveTimeStr) : 0;
  const parsedEndRaw = hasExactSlot && isValidHHMM(task.plannedEndTime)
    ? parseTimeMinutes(task.plannedEndTime!.trim())
    : hasFlexWindow && isValidHHMM(task.windowEnd)
      ? parseTimeMinutes(task.windowEnd!.trim())
      : hasTimelinePlacement
        ? startMinute + durationMinutes
        : 0;
  const endMinute = hasTimelinePlacement
    ? parsedEndRaw <= startMinute && (hasExactSlot || Boolean(task.windowEnd && task.windowEnd.trim()))
      ? parsedEndRaw + 1440
      : Math.max(startMinute + 5, parsedEndRaw)
    : 0;

  const endTimeLabel = hasFlexWindow
    ? isValidHHMM(task.windowEnd)
      ? task.windowEnd!.trim()
      : calculateEndTime(effectiveTimeStr, durationMinutes)
    : hasExactSlot
      ? isValidHHMM(task.plannedEndTime)
        ? task.plannedEndTime!.trim()
        : calculateEndTime(effectiveTimeStr, durationMinutes)
      : '';

  const timeRangeLabel = hasFlexWindow
    ? `Flexible ${effectiveTimeStr}–${endTimeLabel} (${durationMinutes}m)`
    : hasExactSlot
      ? `${effectiveTimeStr} - ${endTimeLabel}`
      : hasMalformedSlot
        ? `Invalid slot (${task.scheduledTime.trim().slice(0, 12)})`
        : 'Unscheduled';

  const isRetired = Boolean(task.retiredAt && task.retiredAt.trim()) || task.status === 'retired';
  const isCancelled =
    !isRetired &&
    (task.status === 'cancelled' || (task.outcome as string) === 'cancelled' || task.outcome === 'abandoned');
  const isPartial =
    !isRetired &&
    !isCancelled &&
    !task.completed &&
    task.outcome === 'partly_done' &&
    task.status !== 'inProgress';
  const isDone =
    !isRetired &&
    !isCancelled &&
    (Boolean(task.completed) ||
      task.status === 'done' ||
      task.outcome === 'completed' ||
      task.outcome === 'overran');
  const isSkipped = !isDone && !isRetired && !isCancelled && (task.status === 'skipped' || task.outcome === 'skipped');
  const isInterrupted =
    !isDone && !isSkipped && !isRetired && !isCancelled && task.outcome === 'interrupted' && task.status !== 'paused';
  const isPaused =
    !isDone &&
    !isSkipped &&
    !isRetired &&
    !isCancelled &&
    (task.status === 'paused' || task.outcome === 'interrupted' || task.outcome === 'blocked');
  const isRecovered =
    Boolean(task.adaptedFromBlockId && task.adaptedFromBlockId.trim()) ||
    task.outcome === 'recovered' ||
    task.origin === 'recovery';

  if (isDone) {
    const label = isRecovered
      ? 'Recovered · Completed'
      : task.outcome === 'overran'
        ? 'Completed (Overran)'
        : 'Completed';
    return {
      canonicalState: 'completed',
      isPaused: false,
      isCurrentWindow: false,
      isNext: false,
      isLate: false,
      startMinute,
      endMinute,
      durationMinutes,
      stateLabel: label,
      timeRangeLabel,
      displayStateKey: isRecovered ? 'recovered' : 'completed',
    };
  }

  if (isPartial) {
    return {
      canonicalState: 'completed',
      isPaused: false,
      isCurrentWindow: false,
      isNext: false,
      isLate: false,
      startMinute,
      endMinute,
      durationMinutes,
      stateLabel: 'Partial',
      timeRangeLabel,
      displayStateKey: 'partial',
    };
  }

  if (isRetired) {
    return {
      canonicalState: 'skipped',
      isPaused: false,
      isCurrentWindow: false,
      isNext: false,
      isLate: false,
      startMinute,
      endMinute,
      durationMinutes,
      stateLabel: 'Retired',
      timeRangeLabel,
      displayStateKey: 'retired',
    };
  }

  if (isCancelled || isSkipped) {
    return {
      canonicalState: 'skipped',
      isPaused: false,
      isCurrentWindow: false,
      isNext: false,
      isLate: false,
      startMinute,
      endMinute,
      durationMinutes,
      stateLabel: isCancelled ? 'Cancelled' : 'Skipped',
      timeRangeLabel,
      displayStateKey: 'cancelled',
    };
  }

  if (!hasTimelinePlacement) {
    return {
      canonicalState: 'unscheduled',
      isPaused,
      isCurrentWindow: false,
      isNext: false,
      isLate: false,
      startMinute: 0,
      endMinute: 0,
      durationMinutes,
      stateLabel: isPaused ? 'Paused · Flexible' : hasFlexWindow ? 'Flexible window' : 'Unscheduled',
      timeRangeLabel: hasFlexWindow ? timeRangeLabel : hasMalformedSlot ? timeRangeLabel : 'No time set',
      displayStateKey: isPaused ? 'paused' : 'flexible',
    };
  }

  const isInTimeWindow =
    !hasFlexWindow &&
    isToday &&
    effectiveNowMinutes >= startMinute &&
    effectiveNowMinutes < endMinute;
  const isExplicitlyActive = task.status === 'inProgress' && !isPaused;
  const isPastScheduledEnd = (isToday && effectiveNowMinutes >= endMinute) || isPastDay;

  if (isExplicitlyActive || (isInTimeWindow && !isPaused)) {
    const activeLabel =
      isRecovered && isExplicitlyActive
        ? 'Active · Recovery'
        : isExplicitlyActive && !isInTimeWindow
          ? 'Active · Timer running'
          : 'Active';
    return {
      canonicalState: 'active',
      isPaused: false,
      isCurrentWindow: isInTimeWindow,
      isNext: false,
      isLate: false,
      startMinute,
      endMinute,
      durationMinutes,
      stateLabel: activeLabel,
      timeRangeLabel,
      displayStateKey: 'active',
    };
  }

  if (isPastScheduledEnd && !hasFlexWindow) {
    return {
      canonicalState: 'missed',
      isPaused,
      isCurrentWindow: false,
      isNext: false,
      isLate: true,
      startMinute,
      endMinute,
      durationMinutes,
      stateLabel: isInterrupted ? 'Interrupted' : isPaused ? 'Missed · Paused' : 'Missed',
      timeRangeLabel,
      displayStateKey: isInterrupted ? 'interrupted' : isPaused ? 'paused' : 'missed',
    };
  }

  const isReadyNow =
    isToday && !hasFlexWindow && !isPaused && startMinute - effectiveNowMinutes >= 0 && startMinute - effectiveNowMinutes <= 15;
  return {
    canonicalState: 'scheduled',
    isPaused,
    isCurrentWindow: false,
    isNext: false,
    isLate: false,
    startMinute,
    endMinute,
    durationMinutes,
    stateLabel: isInterrupted
      ? 'Interrupted'
      : isPaused
        ? 'Paused'
        : hasFlexWindow
          ? 'Flexible window'
          : isRecovered
            ? 'Recovered'
            : isReadyNow
              ? 'Ready'
              : 'Planned',
    timeRangeLabel,
    displayStateKey: isInterrupted
      ? 'interrupted'
      : isPaused
        ? 'paused'
        : hasFlexWindow
          ? 'flexible'
          : isRecovered
            ? 'recovered'
            : isReadyNow
              ? 'ready'
              : 'planned',
  };
}

/**
 * Finds the next open chronological gap on `selectedDate` for a block of `durationMinutes`.
 * Accounts for previous-day midnight spillovers and trailing buffers; returns null if full.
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
    const roundedNow = Math.ceil(rawNow / 5) * 5;
    earliestMin = Math.max(dayStartMin, roundedNow);
  }

  const prevDate = DateUtils.addDays(selectedDate, -1);
  const isBlocking = (t: TimeBlockTask) =>
    t.id !== options.excludeBlockId &&
    t.inTimeline &&
    !t.isFlexible &&
    isValidHHMM(t.scheduledTime) &&
    t.status !== 'skipped' &&
    t.status !== 'cancelled' &&
    t.status !== 'retired' &&
    t.outcome !== 'skipped';

  const dayIntervals = tasks
    .filter(t => t.date === selectedDate && isBlocking(t))
    .map(t => {
      const s = parseTimeMinutes(t.scheduledTime.trim());
      const rawEnd = isValidHHMM(t.plannedEndTime)
        ? (() => {
            const parsed = parseTimeMinutes(t.plannedEndTime!.trim());
            return parsed <= s ? parsed + 1440 : parsed;
          })()
        : s + getBlockDurationMinutes(t);
      const bufferedEnd = Math.max(s + 5, rawEnd) + Math.max(0, t.bufferMinutes || 0);
      return { start: s, end: Math.min(1440, bufferedEnd) };
    });

  const prevSpills = tasks
    .filter(t => t.date === prevDate && isBlocking(t))
    .map(t => {
      const s = parseTimeMinutes(t.scheduledTime.trim());
      const rawEnd = isValidHHMM(t.plannedEndTime)
        ? (() => {
            const parsed = parseTimeMinutes(t.plannedEndTime!.trim());
            return parsed <= s ? parsed + 1440 : parsed;
          })()
        : s + getBlockDurationMinutes(t);
      const bufferedEnd = Math.max(s + 5, rawEnd) + Math.max(0, t.bufferMinutes || 0);
      return bufferedEnd > 1440 ? { start: 0, end: bufferedEnd - 1440 } : null;
    })
    .filter((x): x is { start: number; end: number } => x !== null);

  const occupied = [...dayIntervals, ...prevSpills].sort((a, b) => a.start - b.start);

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

export function buildHierarchicalDayTimeline(
  tasks: TimeBlockTask[],
  options: {
    selectedDate?: string;
    todayStr?: string;
    nowMinutes?: number;
    lowEnergyMode?: boolean;
    settings?: TimeBlockingSettings | null;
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
  const scheduledRaw = dayTasks
    .filter(
      t =>
        (t.inTimeline && !t.isFlexible && isValidHHMM(t.scheduledTime)) ||
        (t.inTimeline && Boolean(t.isFlexible) && isValidHHMM(t.windowStart))
    )
    .sort((a, b) => {
      const kA = a.isFlexible && isValidHHMM(a.windowStart) ? a.windowStart! : a.scheduledTime;
      const kB = b.isFlexible && isValidHHMM(b.windowStart) ? b.windowStart! : b.scheduledTime;
      return parseTimeMinutes(kA) - parseTimeMinutes(kB);
    });
  const scheduledIds = new Set(scheduledRaw.map(t => t.id));
  const unscheduledRaw = dayTasks.filter(t => !scheduledIds.has(t.id));

  const scheduledWithDerived = scheduledRaw.map(block => ({
    block,
    derived: deriveCanonicalBlockState(block, {
      todayStr,
      selectedDate,
      nowMinutes: effectiveNowMinutes,
    }),
  }));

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

  if (!markedNext) {
    const firstScheduled = scheduledWithDerived.find(i => i.derived.canonicalState === 'scheduled');
    if (firstScheduled) {
      firstScheduled.derived.isNext = true;
      firstScheduled.derived.stateLabel = firstScheduled.derived.isPaused
        ? 'Up Next · Paused'
        : 'Up Next';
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
    e =>
      e.derived.canonicalState === 'missed' ||
      (e.derived.canonicalState === 'scheduled' && e.derived.isPaused)
  );

  const periodOrder: DayPeriodKey[] = ['morning', 'afternoon', 'evening'];
  const timelinePeriods: DayPeriodGroup[] = periodOrder
    .map(key => ({
      key,
      label: resolveChapterLabel(key, options.settings),
      entries: timelineEntries.filter(e => e.period === key),
    }))
    .filter(g => g.entries.length > 0);

  const unscheduledBlocks: Array<{ block: TimeBlockTask; derived: DerivedBlockStateInfo }> = [];
  const archiveBlocks: Array<{ block: TimeBlockTask; derived: DerivedBlockStateInfo }> = [];

  for (const item of scheduledWithDerived) {
    if (item.derived.canonicalState === 'completed' || item.derived.canonicalState === 'skipped') {
      archiveBlocks.push(item);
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
  nowMs?: number;
}

export function createTimeBlockTask(
  existingTasks: TimeBlockTask[],
  input: QuickCreateBlockInput
): { tasks: TimeBlockTask[]; created: TimeBlockTask } {
  const title = input.title.trim() || 'Untitled Block';
  const duration = Math.max(5, Math.round(input.durationMinutes || 25));
  const nowMs = input.nowMs ?? Date.now();
  const nowIso = new Date(nowMs).toISOString();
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

  const existingIds = new Set(existingTasks.map(t => t.id));
  let suffix = existingTasks.length + 1;
  let uniqueId = `tb_${nowMs}_${suffix}`;
  while (existingIds.has(uniqueId)) {
    suffix++;
    uniqueId = `tb_${nowMs}_${suffix}`;
  }

  const created: TimeBlockTask = {
    id: uniqueId,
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
      plannedEndTime: hasSlot
        ? t.plannedEndTime || calculateEndTime(startTime, duration)
        : calculateEndTime(startTime, duration),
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
    const currentlyDone =
      Boolean(t.completed) || t.status === 'done' || t.outcome === 'completed' || t.outcome === 'overran';
    becameCompleted = !currentlyDone;
    if (becameCompleted) {
      return {
        ...t,
        completed: true,
        completedAt: nowIso,
        status: 'done' as const,
        outcome: 'completed' as const,
        checkInStatus: 'resolved' as const,
        checkInCompletedAt: nowIso,
        updatedAt: nowIso,
      };
    }
    return {
      ...t,
      completed: false,
      completedAt: null,
      status: 'planned' as const,
      outcome: 'not_started' as const,
      checkInStatus: undefined,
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
      checkInStatus: 'resolved',
      contextReason: reason,
      updatedAt: nowIso,
    };
  });
}

export type RescheduleTarget =
  | { mode: 'time'; dateStr?: string; startTime: string; durationMinutes?: number }
  | { mode: 'next_free'; dateStr: string; nowMinutes?: number; todayStr?: string; startHour?: number; endHour?: number }
  | { mode: 'offset_minutes'; offsetMinutes: number; todayStr?: string }
  | { mode: 'tomorrow'; startTime?: string; todayStr?: string }
  | { mode: 'unscheduled' }
  | { mode: 'recover_15m'; startTime?: string; todayStr?: string };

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
      startHour: target.startHour,
      endHour: target.endHour,
      excludeBlockId: blockId,
    });
    return sortTimeBlockTasksChronologically(
      tasks.map(t =>
        t.id !== blockId
          ? t
          : slot
            ? {
                ...t,
                date: target.dateStr,
                inTimeline: true,
                scheduledTime: slot.startTime,
                plannedEndTime: slot.endTime,
                completed: false,
                completedAt: null,
                status: 'planned',
                outcome: 'rescheduled',
                contextReason: 'Scheduled into open slot',
                updatedAt: nowIso,
              }
            : {
                ...t,
                date: target.dateStr,
                inTimeline: false,
                scheduledTime: '',
                plannedEndTime: undefined,
                completed: false,
                completedAt: null,
                status: 'planned',
                outcome: 'rescheduled',
                contextReason: 'Day full — moved to flexible pool',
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

export function detectBlockDraftConflicts(
  tasks: TimeBlockTask[],
  candidateDate: string,
  candidateStartTime: string,
  candidateDurationMinutes: number,
  candidateBufferMinutes: number = 0,
  excludeBlockId?: string
): BlockConflictReport {
  if (!isValidHHMM(candidateStartTime) || candidateDurationMinutes <= 0) {
    return {
      hasOverlap: false,
      hasBufferCollision: false,
      directConflicts: [],
      bufferConflicts: [],
      explanation: '',
    };
  }
  const candStart = parseTimeMinutes(candidateStartTime.trim());
  const candEnd = candStart + Math.max(5, candidateDurationMinutes);
  const candBufferedEnd = candEnd + Math.max(0, candidateBufferMinutes);

  const directConflicts: TimeBlockTask[] = [];
  const bufferConflicts: TimeBlockTask[] = [];
  const prevDate = DateUtils.addDays(candidateDate, -1);

  for (const other of tasks) {
    if (other.id === excludeBlockId) continue;
    if (!other.inTimeline || other.isFlexible) continue;
    if (other.status === 'skipped' || other.status === 'cancelled' || other.status === 'retired') {
      continue;
    }
    if (!isValidHHMM(other.scheduledTime)) continue;

    const otherStartRaw = parseTimeMinutes(other.scheduledTime.trim());
    const otherDur = getBlockDurationMinutes(other);
    const otherEndRaw = isValidHHMM(other.plannedEndTime)
      ? (() => {
          const parsed = parseTimeMinutes(other.plannedEndTime!.trim());
          return parsed <= otherStartRaw ? parsed + 1440 : parsed;
        })()
      : otherStartRaw + otherDur;
    const otherBufferedEnd = otherEndRaw + Math.max(0, other.bufferMinutes || 0);

    const intervalOnTarget: [number, number] | null =
      other.date === candidateDate
        ? [otherStartRaw, otherEndRaw]
        : other.date === prevDate && otherEndRaw > 1440
          ? [0, otherEndRaw - 1440]
          : null;

    const bufferedIntervalOnTarget: [number, number] | null =
      other.date === candidateDate
        ? [otherStartRaw, otherBufferedEnd]
        : other.date === prevDate && otherBufferedEnd > 1440
          ? [0, otherBufferedEnd - 1440]
          : null;

    if (intervalOnTarget && candStart < intervalOnTarget[1] && candEnd > intervalOnTarget[0]) {
      directConflicts.push(other);
      continue;
    }
    if (
      bufferedIntervalOnTarget &&
      candStart < bufferedIntervalOnTarget[1] &&
      candBufferedEnd > bufferedIntervalOnTarget[0]
    ) {
      bufferConflicts.push(other);
    }
  }

  const parts: string[] = [];
  if (directConflicts.length > 0) {
    parts.push(
      `Overlaps ${directConflicts.map(it => `${it.title} (${it.scheduledTime})`).join(', ')}`
    );
  }
  if (bufferConflicts.length > 0) {
    parts.push(
      `Touches transition buffer near ${bufferConflicts
        .map(it => `${it.title} (${it.scheduledTime})`)
        .join(', ')}`
    );
  }
  return {
    hasOverlap: directConflicts.length > 0,
    hasBufferCollision: bufferConflicts.length > 0,
    directConflicts,
    bufferConflicts,
    explanation: parts.join(' · '),
  };
}

export interface WaveDialProjectionOptions {
  selectedDate?: string;
  todayStr?: string;
  nowMinutes?: number;
  lowEnergyMode?: boolean;
  settings?: TimeBlockingSettings | null;
  categoryMap?: Record<string, CategoryTag>;
}

export function buildWaveAndDialProjection(
  tasks: TimeBlockTask[],
  selectedDate: string,
  options?: WaveDialProjectionOptions
): WaveDialDayProjection;
export function buildWaveAndDialProjection(
  tasks: TimeBlockTask[],
  options: WaveDialProjectionOptions & { selectedDate: string }
): WaveDialDayProjection;
export function buildWaveAndDialProjection(
  tasks: TimeBlockTask[],
  selectedDateOrOptions: string | (WaveDialProjectionOptions & { selectedDate: string }),
  maybeOptions: WaveDialProjectionOptions = {}
): WaveDialDayProjection {
  const selectedDate =
    typeof selectedDateOrOptions === 'string'
      ? selectedDateOrOptions
      : selectedDateOrOptions.selectedDate;
  const options =
    typeof selectedDateOrOptions === 'string' ? maybeOptions : selectedDateOrOptions;
  const todayStr = options.todayStr || DateUtils.todayStr();
  const nowMinutes =
    typeof options.nowMinutes === 'number'
      ? options.nowMinutes
      : (() => {
          const d = new Date();
          return d.getHours() * 60 + d.getMinutes();
        })();
  const timeline = buildHierarchicalDayTimeline(tasks, {
    selectedDate,
    todayStr,
    nowMinutes,
    lowEnergyMode: options.lowEnergyMode,
    settings: options.settings,
  });

  const dialSlices: DialArcSlice[] = [];

  const addSlicesForEntry = (
    block: TimeBlockTask,
    derived: DerivedBlockStateInfo,
    startMinInDay: number,
    endMinUnwrapped: number,
    isCont: boolean
  ) => {
    const safeStart = Math.max(0, Math.min(1439, startMinInDay));
    const safeEnd = Math.max(safeStart + 5, Math.min(2880, endMinUnwrapped));
    const colorHex =
      (block.color && block.color.trim()) ||
      options.categoryMap?.[block.category]?.hexColor ||
      null;
    const flex = Boolean(block.isFlexible);
    const isProtectedRecovery = Boolean(block.isProtectedRecovery) || block.category === 'recovery';

    if (safeEnd <= 1440) {
      const dur = Math.max(5, safeEnd - safeStart);
      dialSlices.push({
        blockId: block.id,
        title: block.title,
        startMinuteInDay: safeStart,
        endMinuteInDay: safeEnd,
        startAngleDeg: -90 + (safeStart / 1440) * 360,
        sweepAngleDeg: Math.max(4, (dur / 1440) * 360),
        displayStateKey: derived.displayStateKey,
        stateLabel: derived.stateLabel,
        timeRangeLabel: derived.timeRangeLabel,
        isFlexible: flex,
        isMidnightContinuation: isCont,
        isProtectedRecovery,
        categoryColorHex: colorHex,
        accessibleDescription: `${block.title}, ${derived.stateLabel}, ${derived.timeRangeLabel}, ${derived.durationMinutes} minutes`,
      });
    } else {
      const firstDur = Math.max(5, 1440 - safeStart);
      dialSlices.push({
        blockId: block.id,
        title: block.title,
        startMinuteInDay: safeStart,
        endMinuteInDay: 1440,
        startAngleDeg: -90 + (safeStart / 1440) * 360,
        sweepAngleDeg: Math.max(4, (firstDur / 1440) * 360),
        displayStateKey: derived.displayStateKey,
        stateLabel: derived.stateLabel,
        timeRangeLabel: derived.timeRangeLabel,
        isFlexible: flex,
        isMidnightContinuation: false,
        isProtectedRecovery,
        categoryColorHex: colorHex,
        accessibleDescription: `${block.title} (part 1 through midnight), ${derived.timeRangeLabel}`,
      });
      const overflowEnd = Math.max(5, Math.min(1435, safeEnd - 1440));
      dialSlices.push({
        blockId: block.id,
        title: `${block.title} (after midnight)`,
        startMinuteInDay: 0,
        endMinuteInDay: overflowEnd,
        startAngleDeg: -90,
        sweepAngleDeg: Math.max(4, (overflowEnd / 1440) * 360),
        displayStateKey: derived.displayStateKey,
        stateLabel: derived.stateLabel,
        timeRangeLabel: derived.timeRangeLabel,
        isFlexible: flex,
        isMidnightContinuation: true,
        isProtectedRecovery,
        categoryColorHex: colorHex,
        accessibleDescription: `${block.title} (continuation past midnight), ${derived.timeRangeLabel}`,
      });
    }
  };

  for (const entry of timeline.timelineEntries) {
    addSlicesForEntry(
      entry.block,
      entry.derived,
      entry.derived.startMinute,
      entry.derived.endMinute,
      false
    );
  }

  const prevDate = DateUtils.addDays(selectedDate, -1);
  for (const prevBlock of tasks) {
    if (
      prevBlock.date === prevDate &&
      prevBlock.inTimeline &&
      !prevBlock.isFlexible &&
      prevBlock.status !== 'skipped' &&
      prevBlock.status !== 'cancelled' &&
      prevBlock.status !== 'retired' &&
      isValidHHMM(prevBlock.scheduledTime)
    ) {
      const derivedPrev = deriveCanonicalBlockState(prevBlock, {
        todayStr,
        selectedDate: prevDate,
        nowMinutes,
      });
      if (derivedPrev.endMinute > 1440) {
        const overflowEnd = Math.max(5, Math.min(1435, derivedPrev.endMinute - 1440));
        addSlicesForEntry(prevBlock, derivedPrev, 0, overflowEnd, true);
      }
    }
  }

  let activeCountdownLabel: string | null = null;
  if (timeline.focalBlock) {
    const focal = timeline.focalBlock;
    if (focal.derived.canonicalState === 'active') {
      const elapsed =
        selectedDate === todayStr && nowMinutes >= focal.derived.startMinute
          ? Math.min(focal.derived.durationMinutes, nowMinutes - focal.derived.startMinute)
          : 0;
      const remaining = Math.max(0, focal.derived.durationMinutes - elapsed);
      activeCountdownLabel = `${remaining}m left of ${focal.derived.durationMinutes}m`;
    } else {
      activeCountdownLabel = `${focal.derived.timeRangeLabel} · ${focal.derived.durationMinutes}m`;
    }
  }

  return {
    selectedDate,
    timeline,
    dialSlices,
    currentMinuteInDay: Math.max(0, Math.min(1439, nowMinutes)),
    activeCountdownLabel,
  };
}

export function resizeTimeBlock(
  tasks: TimeBlockTask[],
  blockId: string,
  newDurationMinutes: number
): TimeBlockTask[] {
  const safeDur = Math.max(5, Math.min(480, Math.round(newDurationMinutes)));
  const nowIso = new Date().toISOString();
  return tasks.map(t => {
    if (t.id !== blockId) return t;
    const hasSlot = Boolean(t.inTimeline && !t.isFlexible && isValidHHMM(t.scheduledTime));
    const nextEnd = hasSlot ? calculateEndTime(t.scheduledTime, safeDur) : t.plannedEndTime;
    return {
      ...t,
      estimatedDurationMinutes: safeDur,
      actualDurationMinutes: safeDur,
      plannedEndTime: nextEnd,
      updatedAt: nowIso,
    };
  });
}

export function combineAdjacentBlocks(
  tasks: TimeBlockTask[],
  firstBlockId: string,
  secondBlockId: string
): TimeBlockTask[] {
  const first = tasks.find(t => t.id === firstBlockId);
  const second = tasks.find(t => t.id === secondBlockId);
  if (!first || !second || first.id === second.id) return tasks;

  const ordered = [first, second].sort(
    (a, b) =>
      parseTimeMinutes(a.scheduledTime || '23:59') - parseTimeMinutes(b.scheduledTime || '23:59')
  );
  const lead = ordered[0];
  const tail = ordered[1];
  const combinedDuration = Math.max(
    5,
    Math.min(480, getBlockDurationMinutes(lead) + getBlockDurationMinutes(tail))
  );
  const combinedTitle =
    lead.title.toLowerCase() === tail.title.toLowerCase()
      ? lead.title
      : `${lead.title} + ${tail.title}`;
  const combinedNotes = [lead.notes?.trim(), tail.notes?.trim()].filter(Boolean).join(' | ') || undefined;
  const combinedEnd =
    lead.inTimeline && isValidHHMM(lead.scheduledTime)
      ? calculateEndTime(lead.scheduledTime, combinedDuration)
      : lead.plannedEndTime;

  const merged: TimeBlockTask = {
    ...lead,
    title: combinedTitle,
    estimatedDurationMinutes: combinedDuration,
    actualDurationMinutes: combinedDuration,
    plannedEndTime: combinedEnd,
    notes: combinedNotes,
    bufferMinutes: tail.bufferMinutes ?? lead.bufferMinutes,
    updatedAt: new Date().toISOString(),
  };

  return tasks.filter(t => t.id !== tail.id).map(t => (t.id === merged.id ? merged : t));
}

export function duplicateTimeBlock(
  tasks: TimeBlockTask[],
  blockId: string,
  targetDate?: string,
  nowMs: number = Date.now()
): TimeBlockTask[] {
  const source = tasks.find(t => t.id === blockId);
  if (!source) return tasks;
  const destDate = targetDate && targetDate.trim() ? targetDate.trim() : source.date;
  const existingIds = new Set(tasks.map(t => t.id));
  let suffix = tasks.length + 1;
  let dupId = `tb_${nowMs}_dup_${suffix}`;
  while (existingIds.has(dupId)) {
    suffix++;
    dupId = `tb_${nowMs}_dup_${suffix}`;
  }
  const dup: TimeBlockTask = {
    ...source,
    id: dupId,
    date: destDate,
    completed: false,
    completedAt: null,
    actualStartTime: undefined,
    actualEndTime: undefined,
    actualDurationMinutes: source.estimatedDurationMinutes,
    status: 'planned',
    outcome: undefined,
    checkInStatus: undefined,
    checkInCompletedAt: undefined,
    retiredAt: undefined,
    adaptedFromBlockId: undefined,
    createdAt: new Date(nowMs).toISOString(),
    updatedAt: new Date(nowMs).toISOString(),
  };
  return sortTimeBlockTasksChronologically([...tasks, dup]);
}

export function splitTimeBlock(
  tasks: TimeBlockTask[],
  blockId: string,
  nowMs: number = Date.now()
): TimeBlockTask[] {
  const source = tasks.find(t => t.id === blockId);
  if (!source) return tasks;
  const totalDur = getBlockDurationMinutes(source);
  if (totalDur < 10) return tasks;

  const rawHalf = Math.floor(totalDur / 2);
  const firstDur = Math.max(5, Math.min(totalDur - 5, Math.floor((rawHalf + 2) / 5) * 5));
  const secondDur = totalDur - firstDur;

  const hasExactSlot = Boolean(source.inTimeline && !source.isFlexible && isValidHHMM(source.scheduledTime));
  const firstEnd = hasExactSlot ? calculateEndTime(source.scheduledTime, firstDur) : source.plannedEndTime;
  const secondStart = hasExactSlot ? firstEnd || '' : source.scheduledTime;
  const secondEnd = hasExactSlot ? calculateEndTime(secondStart, secondDur) : source.plannedEndTime;

  const cleanBaseTitle = source.title.replace(/ \(Part 1\)$/, '').trim();
  const nowIso = new Date(nowMs).toISOString();
  const part1: TimeBlockTask = {
    ...source,
    title: `${cleanBaseTitle} (Part 1)`,
    estimatedDurationMinutes: firstDur,
    actualDurationMinutes: firstDur,
    plannedEndTime: firstEnd,
    bufferMinutes: undefined,
    updatedAt: nowIso,
  };
  const part2: TimeBlockTask = {
    ...source,
    id: `tb_${nowMs}_split_${tasks.length + 1}`,
    title: `${cleanBaseTitle} (Part 2)`,
    estimatedDurationMinutes: secondDur,
    actualDurationMinutes: secondDur,
    scheduledTime: secondStart,
    plannedEndTime: secondEnd,
    completed: false,
    completedAt: null,
    actualStartTime: undefined,
    actualEndTime: undefined,
    status: 'planned',
    outcome: undefined,
    checkInStatus: undefined,
    checkInCompletedAt: undefined,
    hardAlarmEnabled: false,
    createdAt: nowIso,
    updatedAt: nowIso,
  };

  return sortTimeBlockTasksChronologically([
    ...tasks.map(t => (t.id === source.id ? part1 : t)),
    part2,
  ]);
}

export function copyDayPlan(
  tasks: TimeBlockTask[],
  sourceDate: string,
  targetDate: string,
  options?: { includeCompleted?: boolean; nowMs?: number }
): { tasks: TimeBlockTask[]; copiedCount: number };
export function copyDayPlan(
  tasks: TimeBlockTask[],
  sourceDate: string,
  targetDate: string,
  includeCompleted?: boolean,
  nowMs?: number
): { tasks: TimeBlockTask[]; copiedCount: number };
export function copyDayPlan(
  tasks: TimeBlockTask[],
  sourceDate: string,
  targetDate: string,
  includeCompletedOrOptions: boolean | { includeCompleted?: boolean; nowMs?: number } = {},
  nowMsOverride?: number
): { tasks: TimeBlockTask[]; copiedCount: number } {
  const options =
    typeof includeCompletedOrOptions === 'boolean'
      ? { includeCompleted: includeCompletedOrOptions, nowMs: nowMsOverride }
      : includeCompletedOrOptions;
  const includeCompleted = options.includeCompleted ?? true;
  const nowMs = options.nowMs ?? nowMsOverride ?? Date.now();
  if (sourceDate === targetDate) return { tasks, copiedCount: 0 };

  const sourceBlocks = tasks.filter(
    t =>
      t.date === sourceDate &&
      t.status !== 'cancelled' &&
      t.status !== 'retired' &&
      (includeCompleted || !t.completed)
  );
  if (sourceBlocks.length === 0) return { tasks, copiedCount: 0 };

  const existingSignatures = new Set(
    tasks
      .filter(t => t.date === targetDate)
      .map(t => `${t.title.trim().toLowerCase()}|${(t.scheduledTime || '').trim()}`)
  );
  const existingIds = new Set(tasks.map(t => t.id));

  const additions: TimeBlockTask[] = [];
  sourceBlocks.forEach((src, idx) => {
    const sig = `${src.title.trim().toLowerCase()}|${(src.scheduledTime || '').trim()}`;
    if (!existingSignatures.has(sig)) {
      existingSignatures.add(sig);
      let candidateId = `tb_${nowMs}_cp_${idx}`;
      let bump = 1;
      while (existingIds.has(candidateId)) {
        candidateId = `tb_${nowMs}_cp_${idx}_${bump++}`;
      }
      existingIds.add(candidateId);
      additions.push({
        ...src,
        id: candidateId,
        date: targetDate,
        completed: false,
        completedAt: null,
        actualStartTime: undefined,
        actualEndTime: undefined,
        actualDurationMinutes: src.estimatedDurationMinutes,
        status: 'planned',
        outcome: undefined,
        checkInStatus: undefined,
        checkInCompletedAt: undefined,
        retiredAt: undefined,
        adaptedFromBlockId: undefined,
        createdAt: new Date(nowMs).toISOString(),
        updatedAt: new Date(nowMs).toISOString(),
      });
    }
  });

  return {
    tasks: sortTimeBlockTasksChronologically([...tasks, ...additions]),
    copiedCount: additions.length,
  };
}

export function createRecoveryAdaptationBlock(
  tasks: TimeBlockTask[],
  sourceBlockId: string,
  options: {
    useMinimumVariant?: boolean;
    nowTimeStr?: string;
    todayStr?: string;
    nowMs?: number;
  } = {}
): { tasks: TimeBlockTask[]; adapted: TimeBlockTask | null } {
  const source = tasks.find(t => t.id === sourceBlockId);
  if (!source) return { tasks, adapted: null };

  const useMinimumVariant = options.useMinimumVariant ?? true;
  const nowTimeStr = options.nowTimeStr || DateUtils.nowTimeStr();
  const todayStr = options.todayStr || DateUtils.todayStr();
  const nowMs = options.nowMs ?? Date.now();
  const nowIso = new Date(nowMs).toISOString();

  const recoveryMins = useMinimumVariant
    ? source.minimumDurationMinutes && source.minimumDurationMinutes > 0
      ? Math.max(5, Math.min(120, source.minimumDurationMinutes))
      : Math.min(15, getBlockDurationMinutes(source))
    : getBlockDurationMinutes(source);

  const recoveryTitle = useMinimumVariant
    ? source.minimumTitle?.trim() || `${source.title} (Minimum step)`
    : `${source.title} (Recovery)`;

  const endTime = calculateEndTime(nowTimeStr, recoveryMins);
  const adapted: TimeBlockTask = {
    id: `tb_${nowMs}_rec`,
    title: recoveryTitle,
    category: source.category,
    estimatedDurationMinutes: recoveryMins,
    actualDurationMinutes: recoveryMins,
    scheduledTime: nowTimeStr,
    plannedEndTime: endTime,
    actualStartTime: nowTimeStr,
    date: todayStr,
    completed: false,
    completedAt: null,
    inTimeline: true,
    notes: source.notes,
    status: 'inProgress',
    outcome: 'recovered',
    origin: 'recovery',
    activeScopeVariant: useMinimumVariant ? 'minimum' : source.activeScopeVariant || 'standard',
    adaptedFromBlockId: source.id,
    linkedSystemId: source.linkedSystemId,
    reminderEnabled: false,
    hardAlarmEnabled: false,
    createdAt: nowIso,
    updatedAt: nowIso,
  };

  const preservedTasks = tasks.map(t =>
    t.id === source.id
      ? {
          ...t,
          outcome: 'replaced' as const,
          contextReason: `Adapted into recovery block '${recoveryTitle}'`,
          checkInStatus: 'resolved' as const,
          updatedAt: nowIso,
        }
      : t
  );

  return {
    tasks: sortTimeBlockTasksChronologically([...preservedTasks, adapted]),
    adapted,
  };
}

export function pauseOrRetirePlanBlock(
  tasks: TimeBlockTask[],
  blockId: string,
  action: 'pause' | 'retire',
  reason?: string,
  nowIso: string = new Date().toISOString()
): TimeBlockTask[] {
  const cleanReason = reason?.trim() || undefined;
  return tasks.map(t => {
    if (t.id !== blockId) return t;
    if (action === 'retire') {
      return {
        ...t,
        inTimeline: false,
        scheduledTime: '',
        plannedEndTime: undefined,
        completed: false,
        completedAt: null,
        status: 'retired',
        outcome: 'skipped',
        retiredAt: nowIso,
        pausedReason: cleanReason || 'Plan retired intentionally',
        contextReason: cleanReason || 'Retired cleanly without failure',
        checkInStatus: 'resolved',
        updatedAt: nowIso,
      };
    }
    return {
      ...t,
      inTimeline: false,
      scheduledTime: '',
      plannedEndTime: undefined,
      completed: false,
      status: 'paused',
      pausedReason: cleanReason || 'Plan paused intentionally',
      contextReason: cleanReason || 'Paused in plan pool',
      updatedAt: nowIso,
    };
  });
}

