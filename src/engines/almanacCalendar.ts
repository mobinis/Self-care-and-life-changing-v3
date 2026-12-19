import {
  addDays,
  buildSkyHorizonBands,
  calculateEndTime,
  computeCircadianFitPct,
  findTimelineGaps,
  formatMinutes,
  getMonthGridDates,
  parseTimeToMinutes,
  todayStr,
} from './scienceAndSky';
import type {
  CircadianConfig,
  TimeBlockEnergy,
  TimeBlockTask,
  TimeBlockingModeId,
  UnplannedTimeLog,
} from '../types';

export type AlmanacTabId = 'today' | 'week' | 'month' | 'inbox' | 'review';

export function normalizeAlmanacTab(raw?: TimeBlockingModeId | AlmanacTabId | string): AlmanacTabId {
  switch (String(raw ?? '').trim().toLowerCase()) {
    case 'today':
    case 'now':
      return 'today';
    case 'week':
    case 'plan':
      return 'week';
    case 'month':
    case 'year':
    case 'calendar':
      return 'month';
    case 'inbox':
    case 'pool':
    case 'backlog':
      return 'inbox';
    case 'review':
    case 'shutdown':
      return 'review';
    default:
      return 'today';
  }
}

export function snapMinutesTo15(rawMinutes: number, minMinutes = 0, maxMinutes = 1425): number {
  const safe = Number.isFinite(rawMinutes) ? rawMinutes : minMinutes;
  const snapped = Math.round(safe / 15) * 15;
  return Math.max(minMinutes, Math.min(maxMinutes, snapped));
}

export function snapDurationTo15(rawDuration: number, minDuration = 15, maxDuration = 240): number {
  const safe = Number.isFinite(rawDuration) ? rawDuration : 30;
  const snapped = Math.round(safe / 15) * 15;
  return Math.max(minDuration, Math.min(maxDuration, snapped));
}

export function detectOverlaps(blocks: TimeBlockTask[], dateStr: string): Set<string> {
  const scheduled = blocks
    .filter((b) => b.date === dateStr && b.inTimeline && b.status !== 'skipped' && b.scheduledTime)
    .map((b) => {
      const start = parseTimeToMinutes(b.scheduledTime);
      const end = start + Math.max(10, Number.isFinite(b.estimatedDurationMinutes) ? b.estimatedDurationMinutes : 30);
      return { id: b.id, start, end };
    })
    .sort((a, b) => a.start - b.start);

  const overlapping = new Set<string>();
  for (let i = 0; i < scheduled.length; i++) {
    for (let j = i + 1; j < scheduled.length; j++) {
      if (scheduled[j].start < scheduled[i].end) {
        overlapping.add(scheduled[i].id);
        overlapping.add(scheduled[j].id);
      } else {
        break;
      }
    }
  }
  return overlapping;
}

export interface DayRhythmMetrics {
  plannedMinutes: number;
  focusedMinutes: number;
  recoveryMinutes: number;
  openMinutes: number;
  capacityMinutes: number;
  completedCount: number;
  totalCount: number;
  skyFitPct: number;
  workloadLevel: 'light' | 'balanced' | 'full' | 'heavy';
}

export function isRecoveryBlock(block: TimeBlockTask): boolean {
  return Boolean(block.isProtectedRecovery || block.category === 'rest');
}

export function computeDayRhythm(
  blocks: TimeBlockTask[],
  dateStr: string,
  config: CircadianConfig
): DayRhythmMetrics {
  const bands = buildSkyHorizonBands(config);
  const horizonStart = bands[0]?.startMinute ?? 390;
  const horizonEnd = bands[bands.length - 1]?.endMinute ?? 1350;
  const capacityMinutes = Math.max(120, horizonEnd - horizonStart);

  const dayScheduled = blocks.filter((b) => b.date === dateStr && b.inTimeline && b.status !== 'skipped');
  const plannedMinutes = dayScheduled.reduce(
    (sum, b) => sum + Math.max(0, Number.isFinite(b.estimatedDurationMinutes) ? b.estimatedDurationMinutes : 0),
    0
  );
  const completed = dayScheduled.filter((b) => b.completed);
  const focusedMinutes = completed.reduce(
    (sum, b) =>
      sum + Math.max(0, Number.isFinite(b.actualDurationMinutes) && b.actualDurationMinutes > 0 ? b.actualDurationMinutes : b.estimatedDurationMinutes),
    0
  );
  const recoveryMinutes = dayScheduled
    .filter((b) => isRecoveryBlock(b))
    .reduce((sum, b) => sum + Math.max(0, b.estimatedDurationMinutes), 0);

  const openMinutes = Math.max(0, capacityMinutes - plannedMinutes);
  const loadRatio = plannedMinutes / Math.max(240, capacityMinutes * 0.65);
  const workloadLevel: DayRhythmMetrics['workloadLevel'] =
    plannedMinutes === 0 ? 'light' : loadRatio > 1.05 ? 'heavy' : loadRatio > 0.78 ? 'full' : loadRatio > 0.35 ? 'balanced' : 'light';

  return {
    plannedMinutes,
    focusedMinutes,
    recoveryMinutes,
    openMinutes,
    capacityMinutes,
    completedCount: completed.length,
    totalCount: dayScheduled.length,
    skyFitPct: computeCircadianFitPct(dayScheduled, config),
    workloadLevel,
  };
}

export interface CategoryBreakdownItem {
  category: string;
  plannedMinutes: number;
  focusedMinutes: number;
  sharePct: number;
  blockCount: number;
}

export function computeCategoryBreakdown(blocks: TimeBlockTask[], dateStr: string): CategoryBreakdownItem[] {
  const scheduled = blocks.filter((b) => b.date === dateStr && b.inTimeline && b.status !== 'skipped');
  const map = new Map<string, { planned: number; focused: number; count: number }>();
  let totalPlanned = 0;

  for (const b of scheduled) {
    const key = b.category || 'systems';
    const curr = map.get(key) ?? { planned: 0, focused: 0, count: 0 };
    const est = Math.max(0, b.estimatedDurationMinutes || 0);
    const done = b.completed ? Math.max(0, b.actualDurationMinutes || est) : 0;
    curr.planned += est;
    curr.focused += done;
    curr.count += 1;
    totalPlanned += est;
    map.set(key, curr);
  }

  return Array.from(map.entries())
    .map(([category, v]) => ({
      category,
      plannedMinutes: v.planned,
      focusedMinutes: v.focused,
      sharePct: totalPlanned > 0 ? Math.round((v.planned / totalPlanned) * 100) : 0,
      blockCount: v.count,
    }))
    .sort((a, b) => b.plannedMinutes - a.plannedMinutes);
}

export function heatLevelForMinutes(focusedMinutes: number, hasRestProtection: boolean): 0 | 1 | 2 | 3 | 4 {
  if (focusedMinutes >= 180) return 4;
  if (focusedMinutes >= 105) return 3;
  if (focusedMinutes >= 45) return 2;
  if (focusedMinutes > 0 || hasRestProtection) return 1;
  return 0;
}

export interface MonthCalendarCell {
  date: string;
  dayNumber: number;
  inMonth: boolean;
  isToday: boolean;
  blockCount: number;
  completedCount: number;
  plannedMinutes: number;
  focusedMinutes: number;
  hasRestProtection: boolean;
  heatLevel: 0 | 1 | 2 | 3 | 4;
  previewBlocks: TimeBlockTask[];
}

export function buildMonthCalendarMatrix(
  blocks: TimeBlockTask[],
  anchorIso: string,
  today = todayStr(),
  unplannedLogs: UnplannedTimeLog[] = []
): MonthCalendarCell[] {
  const byDate = new Map<string, TimeBlockTask[]>();
  for (const b of blocks) {
    if (!b.inTimeline || b.status === 'skipped') continue;
    const arr = byDate.get(b.date) ?? [];
    arr.push(b);
    byDate.set(b.date, arr);
  }

  const unplannedByDate = new Map<string, UnplannedTimeLog[]>();
  for (const log of unplannedLogs) {
    const arr = unplannedByDate.get(log.date) ?? [];
    arr.push(log);
    unplannedByDate.set(log.date, arr);
  }

  return getMonthGridDates(anchorIso).map(({ date, inMonth }) => {
    const list = (byDate.get(date) ?? []).sort((a, b) => a.scheduledTime.localeCompare(b.scheduledTime));
    const logs = unplannedByDate.get(date) ?? [];
    const completed = list.filter((b) => b.completed);
    const plannedMinutes = list.reduce((s, b) => s + Math.max(0, b.estimatedDurationMinutes || 0), 0);
    const logFocused = logs
      .filter((l) => l.outcome === 'productive')
      .reduce((s, l) => s + Math.max(0, l.durationMinutes || 0), 0);
    const focusedMinutes =
      completed.reduce((s, b) => s + Math.max(0, b.actualDurationMinutes || b.estimatedDurationMinutes || 0), 0) +
      logFocused;
    const hasRestProtection =
      list.some((b) => isRecoveryBlock(b) && (b.completed || date <= today)) ||
      logs.some((l) => l.outcome === 'recovery');

    return {
      date,
      dayNumber: Number(date.slice(8, 10)),
      inMonth,
      isToday: date === today,
      blockCount: list.length,
      completedCount: completed.length,
      plannedMinutes,
      focusedMinutes,
      hasRestProtection,
      heatLevel: heatLevelForMinutes(focusedMinutes, hasRestProtection),
      previewBlocks: list.slice(0, 3),
    };
  });
}

export interface HeatmapDay {
  date: string;
  focusedMinutes: number;
  plannedMinutes: number;
  completedCount: number;
  hasRestProtection: boolean;
  isToday: boolean;
  isFuture: boolean;
  heatLevel: 0 | 1 | 2 | 3 | 4;
  dayOfWeek: number; // 0=Mon..6=Sun
}

export interface YearHeatmapSummary {
  weeks: HeatmapDay[][];
  monthLabels: Array<{ weekIndex: number; label: string }>;
  totalFocusedMinutes: number;
  activeDays: number;
  protectedRestDays: number;
  currentContinuityStreak: number;
  bestContinuityStreak: number;
}

const MONTH_SHORT = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

export function buildYearHeatmap(
  blocks: TimeBlockTask[],
  today = todayStr(),
  unplannedLogs: UnplannedTimeLog[] = []
): YearHeatmapSummary {
  const byDateFocused = new Map<string, number>();
  const byDatePlanned = new Map<string, number>();
  const byDateCompleted = new Map<string, number>();
  const restDaysSet = new Set<string>();

  for (const b of blocks) {
    if (!b.inTimeline || b.status === 'skipped') continue;
    const est = Math.max(0, b.estimatedDurationMinutes || 0);
    byDatePlanned.set(b.date, (byDatePlanned.get(b.date) ?? 0) + est);
    if (b.completed) {
      const doneMins = Math.max(0, b.actualDurationMinutes || est);
      byDateFocused.set(b.date, (byDateFocused.get(b.date) ?? 0) + doneMins);
      byDateCompleted.set(b.date, (byDateCompleted.get(b.date) ?? 0) + 1);
      if (isRecoveryBlock(b)) restDaysSet.add(b.date);
    } else if (isRecoveryBlock(b) && b.date <= today) {
      restDaysSet.add(b.date);
    }
  }

  for (const log of unplannedLogs) {
    const mins = Math.max(0, log.durationMinutes || 0);
    if (log.outcome === 'productive') {
      byDateFocused.set(log.date, (byDateFocused.get(log.date) ?? 0) + mins);
    } else if (log.outcome === 'recovery') {
      restDaysSet.add(log.date);
    }
  }

  // Build 52 full Mon-Sun weeks ending on the Sunday of today's week
  const [ty, tm, td] = today.split('-').map(Number);
  const todayDt = new Date(ty, tm - 1, td);
  const todayDow = (todayDt.getDay() + 6) % 7; // Mon=0..Sun=6
  const endSunday = addDays(today, 6 - todayDow);
  const startMonday = addDays(endSunday, -363); // 52 * 7 - 1 = 363

  const weeks: HeatmapDay[][] = [];
  const monthLabels: Array<{ weekIndex: number; label: string }> = [];
  let prevMonth = -1;
  let totalFocusedMinutes = 0;
  let activeDays = 0;
  let protectedRestDays = 0;

  let currentRun = 0;
  let bestContinuityStreak = 0;
  let streakAtToday = 0;
  const activeDatesList: Array<{ date: string; counts: boolean }> = [];

  for (let w = 0; w < 52; w++) {
    const week: HeatmapDay[] = [];
    for (let d = 0; d < 7; d++) {
      const date = addDays(startMonday, w * 7 + d);
      const mIdx = Number(date.slice(5, 7)) - 1;
      if (d === 0 && mIdx !== prevMonth) {
        monthLabels.push({ weekIndex: w, label: MONTH_SHORT[mIdx] ?? '' });
        prevMonth = mIdx;
      }
      const focusedMinutes = byDateFocused.get(date) ?? 0;
      const plannedMinutes = byDatePlanned.get(date) ?? 0;
      const completedCount = byDateCompleted.get(date) ?? 0;
      const hasRestProtection = restDaysSet.has(date);
      const isFuture = date > today;
      const counts = !isFuture && (focusedMinutes > 0 || hasRestProtection);

      if (!isFuture) {
        totalFocusedMinutes += focusedMinutes;
        if (focusedMinutes > 0) activeDays += 1;
        else if (hasRestProtection) protectedRestDays += 1;
        activeDatesList.push({ date, counts });
      }

      if (counts) {
        currentRun += 1;
        if (currentRun > bestContinuityStreak) bestContinuityStreak = currentRun;
      } else if (!isFuture) {
        currentRun = 0;
      }

      week.push({
        date,
        focusedMinutes,
        plannedMinutes,
        completedCount,
        hasRestProtection,
        isToday: date === today,
        isFuture,
        heatLevel: isFuture ? 0 : heatLevelForMinutes(focusedMinutes, hasRestProtection),
        dayOfWeek: d,
      });
    }
    weeks.push(week);
  }

  // No-guilt continuity streak walks backward from today (allows today still in progress)
  for (let i = activeDatesList.length - 1; i >= 0; i--) {
    const item = activeDatesList[i];
    if (item.counts) {
      streakAtToday += 1;
    } else if (i === activeDatesList.length - 1) {
      // Today hasn't finished yet — don't break yesterday's live streak!
      continue;
    } else {
      break;
    }
  }

  return {
    weeks,
    monthLabels,
    totalFocusedMinutes,
    activeDays,
    protectedRestDays,
    currentContinuityStreak: streakAtToday,
    bestContinuityStreak,
  };
}

export interface SmartGapSuggestion {
  blockId: string;
  date: string;
  startTime: string;
  endTime: string;
  bandLabel: string;
  exactEnergyMatch: boolean;
  isTomorrow: boolean;
}

export function suggestBestGapForTask(
  task: TimeBlockTask,
  allBlocks: TimeBlockTask[],
  today: string,
  config: CircadianConfig,
  nowMinutes: number
): SmartGapSuggestion {
  const dur = Math.max(15, task.estimatedDurationMinutes || 30);
  const tomorrow = addDays(today, 1);

  const checkDay = (dateStr: string, minStart: number): SmartGapSuggestion | null => {
    const gaps = findTimelineGaps(allBlocks, dateStr, config, dur).filter((g) => g.endMinute - Math.max(g.startMinute, minStart) >= dur);
    if (gaps.length === 0) return null;
    const exact = gaps.find((g) => g.band.recommendedEnergy === task.energy);
    const chosen = exact ?? gaps[0];
    const startMin = Math.max(chosen.startMinute, minStart);
    const snappedStart = snapMinutesTo15(startMin, chosen.startMinute, Math.max(chosen.startMinute, chosen.endMinute - dur));
    const startStr = formatMinutes(snappedStart);
    return {
      blockId: task.id,
      date: dateStr,
      startTime: startStr,
      endTime: calculateEndTime(startStr, dur),
      bandLabel: chosen.band.shortLabel,
      exactEnergyMatch: Boolean(exact),
      isTomorrow: dateStr === tomorrow,
    };
  };

  const todaySlot = checkDay(today, snapMinutesTo15(nowMinutes, 0, 1410));
  if (todaySlot) return todaySlot;
  const tomorrowSlot = checkDay(tomorrow, 0);
  if (tomorrowSlot) return tomorrowSlot;
  return {
    blockId: task.id,
    date: tomorrow,
    startTime: '09:00',
    endTime: calculateEndTime('09:00', dur),
    bandLabel: 'Peak Focus',
    exactEnergyMatch: false,
    isTomorrow: true,
  };
}

export function buildCopyDayBlocks(
  allBlocks: TimeBlockTask[],
  sourceDate: string,
  targetDate: string,
  nowMs = Date.now()
): TimeBlockTask[] {
  const source = allBlocks
    .filter((b) => b.date === sourceDate && b.inTimeline && b.status !== 'skipped')
    .sort((a, b) => a.scheduledTime.localeCompare(b.scheduledTime));
  return source.map((b, idx) => ({
    ...b,
    id: `tb_copy_${nowMs}_${idx}`,
    date: targetDate,
    completed: false,
    status: 'planned',
    outcome: undefined,
    actualDurationMinutes: b.estimatedDurationMinutes,
    checklist: b.checklist.map((c, ci) => ({ ...c, id: `chk_${nowMs}_${idx}_${ci}`, done: false })),
    updatedAt: nowMs,
  }));
}

export function formatHoursMins(totalMinutes: number): string {
  const safe = Math.max(0, Math.round(Number.isFinite(totalMinutes) ? totalMinutes : 0));
  const h = Math.floor(safe / 60);
  const m = safe % 60;
  if (h === 0) return `${m}m`;
  if (m === 0) return `${h}h`;
  return `${h}h ${m}m`;
}

export function energyDisplayLabel(energy: TimeBlockEnergy): string {
  return energy === 'deep' ? 'Deep' : energy === 'steady' ? 'Steady' : 'Calm';
}

export interface LayoutPositionedBlock {
  block: TimeBlockTask;
  startMin: number;
  endMin: number;
  durationMin: number;
  columnIndex: number;
  totalColumns: number;
  hasOverlap: boolean;
}

/**
 * Pure greedy interval-graph column packer so overlapping time blocks sit cleanly
 * side-by-side in equal-width columns (just like modern cozy calendars) instead of
 * stacking invisibly on top of each other.
 */
export function layoutOverlappingBlocks(
  blocks: TimeBlockTask[],
  dateStr: string
): LayoutPositionedBlock[] {
  const scheduled = blocks
    .filter((b) => b.date === dateStr && b.inTimeline && b.status !== 'skipped' && b.scheduledTime)
    .map((block) => {
      const startMin = parseTimeToMinutes(block.scheduledTime);
      const durationMin = Math.max(15, Number.isFinite(block.estimatedDurationMinutes) ? block.estimatedDurationMinutes : 30);
      return { block, startMin, endMin: startMin + durationMin, durationMin };
    })
    .sort((a, b) => a.startMin - b.startMin || b.durationMin - a.durationMin || a.block.id.localeCompare(b.block.id));

  if (scheduled.length === 0) return [];

  // Partition into connected overlap clusters
  const clusters: Array<typeof scheduled> = [];
  let currentCluster: typeof scheduled = [];
  let clusterEnd = -1;

  for (const item of scheduled) {
    if (currentCluster.length === 0 || item.startMin < clusterEnd) {
      currentCluster.push(item);
      clusterEnd = Math.max(clusterEnd, item.endMin);
    } else {
      clusters.push(currentCluster);
      currentCluster = [item];
      clusterEnd = item.endMin;
    }
  }
  if (currentCluster.length > 0) clusters.push(currentCluster);

  const output: LayoutPositionedBlock[] = [];
  for (const cluster of clusters) {
    const columnEnds: number[] = [];
    const assigned: Array<{ item: (typeof scheduled)[number]; col: number }> = [];
    for (const item of cluster) {
      let col = columnEnds.findIndex((end) => end <= item.startMin);
      if (col === -1) {
        col = columnEnds.length;
        columnEnds.push(item.endMin);
      } else {
        columnEnds[col] = item.endMin;
      }
      assigned.push({ item, col });
    }
    const totalColumns = Math.max(1, columnEnds.length);
    const hasOverlap = totalColumns > 1;
    for (const { item, col } of assigned) {
      output.push({
        block: item.block,
        startMin: item.startMin,
        endMin: item.endMin,
        durationMin: item.durationMin,
        columnIndex: col,
        totalColumns,
        hasOverlap,
      });
    }
  }

  return output;
}

export function dayChapterForMinute(minuteOfDay: number): { id: 'morning' | 'afternoon' | 'evening'; label: string } {
  if (minuteOfDay < 720) return { id: 'morning', label: 'Morning' };
  if (minuteOfDay < 1080) return { id: 'afternoon', label: 'Afternoon' };
  return { id: 'evening', label: 'Evening' };
}

export type AlmanacCategoryKey = 'deep-work' | 'learning' | 'health' | 'systems' | 'relationships' | 'rest';

export function canonicalCategoryKey(categoryId: string): AlmanacCategoryKey {
  switch (String(categoryId || '').trim().toLowerCase()) {
    case 'deep-work':
    case 'work':
    case 'focus':
      return 'deep-work';
    case 'learning':
    case 'learn':
    case 'study':
      return 'learning';
    case 'health':
    case 'body':
    case 'fitness':
      return 'health';
    case 'relationships':
    case 'people':
    case 'care':
      return 'relationships';
    case 'rest':
    case 'recovery':
      return 'rest';
    default:
      return 'systems';
  }
}

export function categoryMeta(categoryId: string): {
  key: AlmanacCategoryKey;
  label: string;
  shortLabel: string;
  colorVar: string;
  softVar: string;
  borderVar: string;
  inkVar: string;
} {
  switch (canonicalCategoryKey(categoryId)) {
    case 'deep-work':
      return {
        key: 'deep-work',
        label: 'Deep Craft',
        shortLabel: 'Craft',
        colorVar: 'var(--cat-work)',
        softVar: 'var(--cat-work-soft)',
        borderVar: 'var(--cat-work-border)',
        inkVar: 'var(--cat-work-ink)',
      };
    case 'learning':
      return {
        key: 'learning',
        label: 'Learning',
        shortLabel: 'Learn',
        colorVar: 'var(--cat-learn)',
        softVar: 'var(--cat-learn-soft)',
        borderVar: 'var(--cat-learn-border)',
        inkVar: 'var(--cat-learn-ink)',
      };
    case 'health':
      return {
        key: 'health',
        label: 'Vitality',
        shortLabel: 'Vitality',
        colorVar: 'var(--cat-body)',
        softVar: 'var(--cat-body-soft)',
        borderVar: 'var(--cat-body-border)',
        inkVar: 'var(--cat-body-ink)',
      };
    case 'relationships':
      return {
        key: 'relationships',
        label: 'Care',
        shortLabel: 'Care',
        colorVar: 'var(--cat-people)',
        softVar: 'var(--cat-people-soft)',
        borderVar: 'var(--cat-people-border)',
        inkVar: 'var(--cat-people-ink)',
      };
    case 'rest':
      return {
        key: 'rest',
        label: 'Rest',
        shortLabel: 'Rest',
        colorVar: 'var(--cat-rest)',
        softVar: 'var(--cat-rest-soft)',
        borderVar: 'var(--cat-rest-border)',
        inkVar: 'var(--cat-rest-ink)',
      };
    case 'systems':
    default:
      return {
        key: 'systems',
        label: 'Systems',
        shortLabel: 'Systems',
        colorVar: 'var(--cat-mind)',
        softVar: 'var(--cat-mind-soft)',
        borderVar: 'var(--cat-mind-border)',
        inkVar: 'var(--cat-mind-ink)',
      };
  }
}

export function formatShortDateHeading(isoDate: string, today = todayStr()): { weekday: string; title: string; relative: string | null } {
  const [y, m, d] = isoDate.split('-').map(Number);
  const dt = new Date(y, (m || 1) - 1, d || 1);
  const weekday = dt.toLocaleDateString('en-US', { weekday: 'long' });
  const title = dt.toLocaleDateString('en-US', { month: 'short', day: 'numeric' });
  const relative =
    isoDate === today
      ? 'Today'
      : isoDate === addDays(today, 1)
      ? 'Tomorrow'
      : isoDate === addDays(today, -1)
      ? 'Yesterday'
      : null;
  return { weekday, title, relative };
}

export function formatMonthYearHeading(isoDate: string): string {
  const [y, m] = isoDate.split('-').map(Number);
  const dt = new Date(y, (m || 1) - 1, 1);
  return dt.toLocaleDateString('en-US', { month: 'long', year: 'numeric' });
}

export function shiftMonth(isoDate: string, deltaMonths: number): string {
  const [y, m] = isoDate.split('-').map(Number);
  const dt = new Date(y, (m || 1) - 1 + deltaMonths, 1);
  return todayStr(dt);
}
