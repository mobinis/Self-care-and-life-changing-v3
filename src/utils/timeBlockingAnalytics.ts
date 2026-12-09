import {
  AppState,
  CategoryTag,
  TimeBlockTask,
  TimeBlockingSettings,
  UnplannedTimeLog,
} from '../types';
import {
  calculateEndTime,
  DEFAULT_CATEGORY_REGISTRY,
  formatDateISO,
  getWeekDays,
  isValidHHMM,
  parseDateISO,
  parseTimeMinutes,
  sortTimeBlockTasksChronologically,
} from './timeBlockingEngine';
import { deriveCanonicalBlockState } from './timeBlockLifecycle';
import { DateUtils } from './dateUtils';

const FALLBACK_HEX_BY_CATEGORY: Record<string, string> = {
  'deep-work': '#3D7A5A',
  deep_work: '#3D7A5A',
  admin: '#64748B',
  recovery: '#8B5CF6',
  personal: '#D97706',
  urgent: '#DC2626',
  creative: '#6366F1',
  fitness: '#0D9488',
  social: '#EC4899',
  buffer: '#0284C7',
};

export function resolveCategoryMeta(
  categoryId: string | undefined,
  categories: CategoryTag[]
): { id: string; name: string; icon: string; hexColor: string } {
  const id = categoryId || 'deep-work';
  const found =
    categories.find(c => c.id === id) ||
    DEFAULT_CATEGORY_REGISTRY.find(c => c.id === id);

  return {
    id,
    name: found?.name || id.replace(/[-_]/g, ' '),
    icon: found?.icon || '📌',
    hexColor: found?.hexColor || FALLBACK_HEX_BY_CATEGORY[id] || '#3D7A5A',
  };
}

interface Interval {
  start: number;
  end: number;
}

function mergeIntervals(intervals: Interval[]): Interval[] {
  if (intervals.length === 0) return [];
  const sorted = [...intervals]
    .filter(iv => iv.end > iv.start)
    .sort((a, b) => a.start - b.start);
  if (sorted.length === 0) return [];
  const merged: Interval[] = [{ ...sorted[0] }];
  for (let i = 1; i < sorted.length; i++) {
    const cur = sorted[i];
    const last = merged[merged.length - 1];
    if (cur.start <= last.end) {
      last.end = Math.max(last.end, cur.end);
    } else {
      merged.push({ ...cur });
    }
  }
  return merged;
}

function sumIntervalMinutes(intervals: Interval[]): number {
  return mergeIntervals(intervals).reduce((sum, iv) => sum + (iv.end - iv.start), 0);
}

function resolveBlockInterval(task: TimeBlockTask): Interval {
  const start = parseTimeMinutes(task.scheduledTime || '09:00');
  const dur = Math.max(5, task.actualDurationMinutes || task.estimatedDurationMinutes || 30);
  const end = task.plannedEndTime ? parseTimeMinutes(task.plannedEndTime) : start + dur;
  return { start, end: Math.max(start + 5, end) };
}

export function resolveUnplannedIntervalOrNull(log: UnplannedTimeLog): Interval | null {
  if (log.timePrecision === 'approximate') return null;
  if (!isValidHHMM(log.startTime)) return null;
  const start = parseTimeMinutes(log.startTime.trim());
  const end =
    log.endTime && isValidHHMM(log.endTime) && log.endTime.trim() !== log.startTime.trim()
      ? parseTimeMinutes(log.endTime.trim())
      : start + Math.max(5, log.durationMinutes || 30);
  return { start, end: Math.max(start + 5, end) };
}

export interface CategoryTimeShare {
  categoryId: string;
  name: string;
  icon: string;
  hexColor: string;
  plannedMinutes: number;
  actualMinutes: number;
  unplannedMinutes: number;
  totalTrackedMinutes: number;
  sharePercent: number;
}

export interface BlockVarianceRow {
  id: string;
  title: string;
  categoryName: string;
  categoryColor: string;
  startTime: string;
  endTime: string;
  plannedMinutes: number;
  actualMinutes: number | null;
  varianceMinutes: number;
  status: 'done' | 'partly_done' | 'planned' | 'in_progress' | 'paused' | 'skipped';
  actualNotes?: string;
}

export interface DayTimeSpentOverview {
  dateStr: string;
  plannedMinutes: number;
  completedBlockPlannedMinutes: number;
  completedBlockActualMinutes: number;
  unplannedRawMinutes: number;
  unplannedOverlapMinutes: number;
  unplannedNetMinutes: number;
  totalTrackedMinutes: number;
  wakingWindowMinutes: number;
  remainingOpenMinutes: number;
  varianceMinutes: number;
  completedCount: number;
  totalScheduledCount: number;
  unscheduledCount: number;
  pendingCheckInCount: number;
  categoryBreakdown: CategoryTimeShare[];
  blockRows: BlockVarianceRow[];
}

/**
 * Pure computation of Planned vs Actual vs Overlap-Safe Unplanned time and Category breakdown for a single day.
 * Guarantees overlapping unplanned logs never double-count total hours spent.
 */
export function computeDayTimeSpentOverview(
  tasks: TimeBlockTask[],
  unplannedLogs: UnplannedTimeLog[],
  categories: CategoryTag[],
  dateStr: string,
  settings: Partial<TimeBlockingSettings> = {},
  nowMinutes?: number
): DayTimeSpentOverview {
  const startHour = Math.max(0, Math.min(23, settings.startHour ?? 6));
  const endHour = Math.max(startHour + 1, Math.min(24, settings.endHour ?? 23));
  const windowStartMin = startHour * 60;
  const windowEndMin = (endHour + 1) * 60;
  const wakingWindowMinutes = Math.max(60, windowEndMin - windowStartMin);

  const dayTasks = sortTimeBlockTasksChronologically(
    (tasks || []).filter(t => t.date === dateStr)
  );
  const scheduled = dayTasks.filter(t => t.inTimeline);
  const unscheduled = dayTasks.filter(t => !t.inTimeline);
  const dayUnplanned = (unplannedLogs || []).filter(u => u.date === dateStr);

  let plannedMinutes = 0;
  let completedBlockPlannedMinutes = 0;
  let completedBlockActualMinutes = 0;
  let completedCount = 0;
  let pendingCheckInCount = 0;

  const todayStr = DateUtils.todayStr();
  const effectiveNow =
    typeof nowMinutes === 'number'
      ? nowMinutes
      : (() => {
          const d = new Date();
          return d.getHours() * 60 + d.getMinutes();
        })();

  const completedIntervals: Interval[] = [];
  const allOccupiedInWindowIntervals: Interval[] = [];

  const categoryTotals = new Map<
    string,
    { plannedMinutes: number; actualMinutes: number; unplannedMinutes: number }
  >();

  const ensureCat = (catId: string) => {
    const existing = categoryTotals.get(catId);
    if (existing) return existing;
    const fresh = { plannedMinutes: 0, actualMinutes: 0, unplannedMinutes: 0 };
    categoryTotals.set(catId, fresh);
    return fresh;
  };

  const blockRows: BlockVarianceRow[] = [];

  for (const t of scheduled) {
    const planned = Math.max(5, t.estimatedDurationMinutes || 30);
    const hasActualOutcome =
      Boolean(t.completed) ||
      t.outcome === 'completed' ||
      t.outcome === 'partly_done' ||
      t.outcome === 'overran' ||
      t.status === 'done';

    const actual = hasActualOutcome
      ? Math.max(1, t.actualDurationMinutes ?? planned)
      : null;

    plannedMinutes += planned;
    const catId = t.actualCategory || t.category || 'deep-work';
    ensureCat(t.category || 'deep-work').plannedMinutes += planned;

    const iv = resolveBlockInterval(t);
    const clampedStart = Math.max(windowStartMin, Math.min(windowEndMin, iv.start));
    const clampedEnd = Math.max(windowStartMin, Math.min(windowEndMin, iv.end));
    if (clampedEnd > clampedStart && t.status !== 'skipped' && t.outcome !== 'skipped') {
      allOccupiedInWindowIntervals.push({ start: clampedStart, end: clampedEnd });
    }

    if (hasActualOutcome && actual !== null) {
      completedCount++;
      completedBlockPlannedMinutes += planned;
      completedBlockActualMinutes += actual;
      ensureCat(catId).actualMinutes += actual;
      completedIntervals.push({ start: iv.start, end: Math.max(iv.start + 5, iv.start + actual) });
    } else if (t.checkInStatus !== 'completed') {
      const endM = t.plannedEndTime ? parseTimeMinutes(t.plannedEndTime) : iv.start + planned;
      if ((dateStr === todayStr && effectiveNow >= endM) || dateStr < todayStr) {
        pendingCheckInCount++;
      }
    }

    let rowStatus: BlockVarianceRow['status'] = 'planned';
    if (t.completed || t.outcome === 'completed' || t.status === 'done') {
      rowStatus = 'done';
    } else if (t.outcome === 'partly_done') {
      rowStatus = 'partly_done';
    } else if (t.status === 'paused' || t.outcome === 'blocked') {
      rowStatus = 'paused';
    } else if (t.status === 'skipped' || t.outcome === 'skipped') {
      rowStatus = 'skipped';
    } else if (t.status === 'inProgress') {
      rowStatus = 'in_progress';
    }

    const catMeta = resolveCategoryMeta(catId, categories);
    blockRows.push({
      id: t.id,
      title: t.actualActivity?.trim() ? `${t.actualActivity} (was: ${t.title})` : t.title,
      categoryName: catMeta.name,
      categoryColor: catMeta.hexColor,
      startTime: t.scheduledTime || '09:00',
      endTime: t.plannedEndTime || calculateEndTime(t.scheduledTime || '09:00', planned),
      plannedMinutes: planned,
      actualMinutes: actual,
      varianceMinutes: actual !== null ? actual - planned : 0,
      status: rowStatus,
      actualNotes: t.actualNotes || t.notes,
    });
  }

  // Unplanned logs overlap handling: subtract overlap with already counted completed blocks so totalTracked never double counts
  const mergedCompleted = mergeIntervals(completedIntervals);
  let unplannedRawMinutes = 0;
  let unplannedOverlapMinutes = 0;

  for (const log of dayUnplanned) {
    const iv = resolveUnplannedIntervalOrNull(log);
    const rawDur = iv
      ? Math.max(Math.max(5, log.durationMinutes || 0), iv.end - iv.start)
      : Math.max(5, log.durationMinutes || 30);
    unplannedRawMinutes += rawDur;

    let overlap = 0;
    if (iv) {
      for (const cIv of mergedCompleted) {
        const maxS = Math.max(iv.start, cIv.start);
        const minE = Math.min(iv.end, cIv.end);
        if (minE > maxS) overlap += minE - maxS;
      }
    }
    const clampedOverlap = Math.min(rawDur, overlap);
    unplannedOverlapMinutes += clampedOverlap;

    const netLogMins = Math.max(0, rawDur - clampedOverlap);
    ensureCat(log.category || 'personal').unplannedMinutes += netLogMins;

    if (iv) {
      const clampedStart = Math.max(windowStartMin, Math.min(windowEndMin, iv.start));
      const clampedEnd = Math.max(windowStartMin, Math.min(windowEndMin, iv.end));
      if (clampedEnd > clampedStart) {
        allOccupiedInWindowIntervals.push({ start: clampedStart, end: clampedEnd });
      }
    }
  }

  const unplannedNetMinutes = Math.max(0, unplannedRawMinutes - unplannedOverlapMinutes);
  const totalTrackedMinutes = completedBlockActualMinutes + unplannedNetMinutes;
  const occupiedMinutes = sumIntervalMinutes(allOccupiedInWindowIntervals);
  const remainingOpenMinutes = Math.max(0, wakingWindowMinutes - occupiedMinutes);
  const varianceMinutes = completedBlockActualMinutes - completedBlockPlannedMinutes;

  const totalCategoryTracked = Math.max(1, totalTrackedMinutes);
  const categoryBreakdown: CategoryTimeShare[] = Array.from(categoryTotals.entries())
    .map(([catId, vals]) => {
      const meta = resolveCategoryMeta(catId, categories);
      const tracked = vals.actualMinutes + vals.unplannedMinutes;
      return {
        categoryId: meta.id,
        name: meta.name,
        icon: meta.icon,
        hexColor: meta.hexColor,
        plannedMinutes: vals.plannedMinutes,
        actualMinutes: vals.actualMinutes,
        unplannedMinutes: vals.unplannedMinutes,
        totalTrackedMinutes: tracked,
        sharePercent: totalTrackedMinutes > 0 ? Math.round((tracked / totalCategoryTracked) * 100) : 0,
      };
    })
    .filter(c => c.totalTrackedMinutes > 0 || c.plannedMinutes > 0)
    .sort((a, b) => b.totalTrackedMinutes - a.totalTrackedMinutes || b.plannedMinutes - a.plannedMinutes);

  return {
    dateStr,
    plannedMinutes,
    completedBlockPlannedMinutes,
    completedBlockActualMinutes,
    unplannedRawMinutes,
    unplannedOverlapMinutes,
    unplannedNetMinutes,
    totalTrackedMinutes,
    wakingWindowMinutes,
    remainingOpenMinutes,
    varianceMinutes,
    completedCount,
    totalScheduledCount: scheduled.length,
    unscheduledCount: unscheduled.length,
    pendingCheckInCount,
    categoryBreakdown,
    blockRows,
  };
}

export type DayAllocationSegmentKind = 'done' | 'planned' | 'unplanned' | 'paused_skipped' | 'open';

export interface DayAllocationSegment {
  id: string;
  kind: DayAllocationSegmentKind;
  startMinute: number;
  endMinute: number;
  durationMinutes: number;
  widthPct: number;
  label: string;
  detailText: string;
  colorHex: string;
}

/**
 * Splits a waking day window (startHour..endHour) into contiguous 100%-width segments
 * so users visually understand where every hour went across Done, Planned, Unplanned, Paused, and Open time.
 */
export function buildDayAllocationSegments(
  tasks: TimeBlockTask[],
  unplannedLogs: UnplannedTimeLog[],
  categories: CategoryTag[],
  dateStr: string,
  startHour: number = 6,
  endHour: number = 23
): DayAllocationSegment[] {
  const winStart = Math.max(0, Math.min(23, startHour)) * 60;
  const winEnd = Math.max(winStart + 60, (Math.min(24, endHour) + 1) * 60);
  const totalSpan = winEnd - winStart;

  type Span = {
    id: string;
    kind: DayAllocationSegmentKind;
    start: number;
    end: number;
    label: string;
    colorHex: string;
    priority: number;
  };

  const spans: Span[] = [];

  for (const t of tasks || []) {
    if (t.date !== dateStr || !t.inTimeline) continue;
    const start = Math.max(winStart, parseTimeMinutes(t.scheduledTime || '09:00'));
    const dur = Math.max(5, t.actualDurationMinutes || t.estimatedDurationMinutes || 30);
    const end = Math.min(winEnd, start + dur);
    if (end <= start) continue;

    const isDone = Boolean(t.completed) || t.status === 'done' || t.outcome === 'completed' || t.outcome === 'partly_done';
    const isPausedOrSkipped = t.status === 'paused' || t.status === 'skipped' || t.outcome === 'skipped' || t.outcome === 'blocked';
    const meta = resolveCategoryMeta(t.actualCategory || t.category, categories);

    spans.push({
      id: t.id,
      kind: isDone ? 'done' : isPausedOrSkipped ? 'paused_skipped' : 'planned',
      start,
      end,
      label: t.title,
      colorHex: isDone ? meta.hexColor : isPausedOrSkipped ? '#94A3B8' : '#D97706',
      priority: isDone ? 3 : 2,
    });
  }

  for (const u of unplannedLogs || []) {
    if (u.date !== dateStr) continue;
    const iv = resolveUnplannedIntervalOrNull(u);
    if (!iv) continue;
    const start = Math.max(winStart, iv.start);
    const end = Math.min(winEnd, iv.end);
    if (end <= start) continue;
    const meta = resolveCategoryMeta(u.category, categories);

    spans.push({
      id: u.id,
      kind: 'unplanned',
      start,
      end,
      label: `${u.title} (Unplanned)`,
      colorHex: meta.hexColor || '#8B5CF6',
      priority: 1,
    });
  }

  // Sweep-line partition across all boundary points so segments never overlap
  const points = new Set<number>([winStart, winEnd]);
  for (const s of spans) {
    points.add(s.start);
    points.add(s.end);
  }
  const sortedPts = Array.from(points).sort((a, b) => a - b);

  const fmtTime = (m: number) =>
    `${String(Math.floor(m / 60) % 24).padStart(2, '0')}:${String(m % 60).padStart(2, '0')}`;

  const rawSegments: DayAllocationSegment[] = [];
  for (let i = 0; i < sortedPts.length - 1; i++) {
    const a = sortedPts[i];
    const b = sortedPts[i + 1];
    if (b <= a) continue;
    const covering = spans
      .filter(s => s.start <= a && s.end >= b)
      .sort((x, y) => y.priority - x.priority);

    const active = covering[0];
    const dur = b - a;
    const widthPct = Number(((dur / totalSpan) * 100).toFixed(2));

    if (!active) {
      rawSegments.push({
        id: `open_${a}_${b}`,
        kind: 'open',
        startMinute: a,
        endMinute: b,
        durationMinutes: dur,
        widthPct,
        label: 'Open time',
        detailText: `${fmtTime(a)}–${fmtTime(b)} (${dur}m open)`,
        colorHex: 'transparent',
      });
    } else {
      rawSegments.push({
        id: `${active.id}_${a}`,
        kind: active.kind,
        startMinute: a,
        endMinute: b,
        durationMinutes: dur,
        widthPct,
        label: active.label,
        detailText: `${fmtTime(a)}–${fmtTime(b)} · ${active.label} (${dur}m)`,
        colorHex: active.colorHex,
      });
    }
  }

  return rawSegments;
}

export interface WeekDayBarSummary {
  dateStr: string;
  weekdayLabel: string;
  dayNum: number;
  isToday: boolean;
  plannedMinutes: number;
  completedActualMinutes: number;
  unplannedNetMinutes: number;
  totalTrackedMinutes: number;
  completedCount: number;
  totalScheduledCount: number;
}

export interface WeeklyTimeOverview {
  days: WeekDayBarSummary[];
  totalPlannedMinutes: number;
  totalCompletedActualMinutes: number;
  totalUnplannedNetMinutes: number;
  totalTrackedMinutes: number;
  maxDayMinutes: number;
  categoryTotals: CategoryTimeShare[];
  heatmapDays: Array<{
    dateStr: string;
    dayNum: number;
    isToday: boolean;
    totalTrackedMinutes: number;
    intensity: 0 | 1 | 2 | 3 | 4;
  }>;
}

export function computeWeeklyTimeOverview(
  tasks: TimeBlockTask[],
  unplannedLogs: UnplannedTimeLog[],
  categories: CategoryTag[],
  anchorDateStr: string,
  settings: Partial<TimeBlockingSettings> = {}
): WeeklyTimeOverview {
  const todayStr = DateUtils.todayStr();
  const anchorDate = parseDateISO(anchorDateStr);
  const weekDates = getWeekDays(anchorDate);

  const catTotals = new Map<
    string,
    { plannedMinutes: number; actualMinutes: number; unplannedMinutes: number }
  >();

  let totalPlannedMinutes = 0;
  let totalCompletedActualMinutes = 0;
  let totalUnplannedNetMinutes = 0;
  let maxDayMinutes = 60;

  const days: WeekDayBarSummary[] = weekDates.map(d => {
    const dateStr = formatDateISO(d);
    const dayOverview = computeDayTimeSpentOverview(tasks, unplannedLogs, categories, dateStr, settings);

    totalPlannedMinutes += dayOverview.plannedMinutes;
    totalCompletedActualMinutes += dayOverview.completedBlockActualMinutes;
    totalUnplannedNetMinutes += dayOverview.unplannedNetMinutes;

    const peakCandidate = Math.max(dayOverview.plannedMinutes, dayOverview.totalTrackedMinutes);
    if (peakCandidate > maxDayMinutes) maxDayMinutes = peakCandidate;

    for (const c of dayOverview.categoryBreakdown) {
      const cur = catTotals.get(c.categoryId) || {
        plannedMinutes: 0,
        actualMinutes: 0,
        unplannedMinutes: 0,
      };
      cur.plannedMinutes += c.plannedMinutes;
      cur.actualMinutes += c.actualMinutes;
      cur.unplannedMinutes += c.unplannedMinutes;
      catTotals.set(c.categoryId, cur);
    }

    return {
      dateStr,
      weekdayLabel: d.toLocaleDateString('en-US', { weekday: 'short' }),
      dayNum: d.getDate(),
      isToday: dateStr === todayStr,
      plannedMinutes: dayOverview.plannedMinutes,
      completedActualMinutes: dayOverview.completedBlockActualMinutes,
      unplannedNetMinutes: dayOverview.unplannedNetMinutes,
      totalTrackedMinutes: dayOverview.totalTrackedMinutes,
      completedCount: dayOverview.completedCount,
      totalScheduledCount: dayOverview.totalScheduledCount,
    };
  });

  const totalTrackedMinutes = totalCompletedActualMinutes + totalUnplannedNetMinutes;
  const denom = Math.max(1, totalTrackedMinutes);

  const categoryTotals: CategoryTimeShare[] = Array.from(catTotals.entries())
    .map(([catId, vals]) => {
      const meta = resolveCategoryMeta(catId, categories);
      const tracked = vals.actualMinutes + vals.unplannedMinutes;
      return {
        categoryId: meta.id,
        name: meta.name,
        icon: meta.icon,
        hexColor: meta.hexColor,
        plannedMinutes: vals.plannedMinutes,
        actualMinutes: vals.actualMinutes,
        unplannedMinutes: vals.unplannedMinutes,
        totalTrackedMinutes: tracked,
        sharePercent: totalTrackedMinutes > 0 ? Math.round((tracked / denom) * 100) : 0,
      };
    })
    .filter(c => c.totalTrackedMinutes > 0 || c.plannedMinutes > 0)
    .sort((a, b) => b.totalTrackedMinutes - a.totalTrackedMinutes || b.plannedMinutes - a.plannedMinutes);

  // Build 28-day heatmap ending on the Sunday of anchor's week
  const weekEnd = weekDates[weekDates.length - 1];
  const weekEndStr = formatDateISO(weekEnd);
  const heatmapDays: WeeklyTimeOverview['heatmapDays'] = [];
  for (let offset = -27; offset <= 0; offset++) {
    const dateStr = DateUtils.addDays(weekEndStr, offset);
    const dObj = parseDateISO(dateStr);
    const dayOverview = computeDayTimeSpentOverview(tasks, unplannedLogs, categories, dateStr, settings);
    const tracked = dayOverview.totalTrackedMinutes;
    let intensity: 0 | 1 | 2 | 3 | 4 = 0;
    if (tracked >= 300) intensity = 4;
    else if (tracked >= 180) intensity = 3;
    else if (tracked >= 60) intensity = 2;
    else if (tracked > 0) intensity = 1;

    heatmapDays.push({
      dateStr,
      dayNum: dObj.getDate(),
      isToday: dateStr === todayStr,
      totalTrackedMinutes: tracked,
      intensity,
    });
  }

  return {
    days,
    totalPlannedMinutes,
    totalCompletedActualMinutes,
    totalUnplannedNetMinutes,
    totalTrackedMinutes,
    maxDayMinutes,
    categoryTotals,
    heatmapDays,
  };
}

export interface PullableBlockIdea {
  id: string;
  source: 'journal' | 'book' | 'video' | 'goal';
  sourceLabel: string;
  title: string;
  suggestedCategory: string;
  suggestedMinutes: number;
  alreadyOnDay: boolean;
}

/**
 * Collects actionable ideas from Journals, Books, Videos, and Goals so they can be pulled into Today's Later Tray or scheduled cleanly.
 */
export function collectCrossAppBlockIdeas(
  appState: AppState,
  existingTasks: TimeBlockTask[],
  selectedDate: string
): PullableBlockIdea[] {
  const ideas: PullableBlockIdea[] = [];
  const existingTitlesLower = new Set(
    (existingTasks || [])
      .filter(t => t.date === selectedDate)
      .map(t => t.title.trim().toLowerCase())
  );

  for (const j of (appState.jr || []).slice(0, 6)) {
    const raw = (j.t || '').trim();
    if (!raw) continue;
    const title = `Reflect: ${raw.slice(0, 42)}`;
    ideas.push({
      id: `idea_jr_${j.id}`,
      source: 'journal',
      sourceLabel: 'Journal',
      title,
      suggestedCategory: 'recovery',
      suggestedMinutes: 15,
      alreadyOnDay: existingTitlesLower.has(title.toLowerCase()),
    });
  }

  for (const b of (appState.bookResources || []).slice(0, 6)) {
    if (!b.title) continue;
    const title = `Read: ${b.title}`;
    ideas.push({
      id: `idea_book_${b.id}`,
      source: 'book',
      sourceLabel: 'Book',
      title,
      suggestedCategory: 'deep-work',
      suggestedMinutes: 30,
      alreadyOnDay: existingTitlesLower.has(title.toLowerCase()),
    });
  }

  for (const v of (appState.videoResources || []).slice(0, 6)) {
    if (!v.title) continue;
    const title = `Watch: ${v.title}`;
    ideas.push({
      id: `idea_vid_${v.id}`,
      source: 'video',
      sourceLabel: 'Video',
      title,
      suggestedCategory: 'creative',
      suggestedMinutes: 25,
      alreadyOnDay: existingTitlesLower.has(title.toLowerCase()),
    });
  }

  for (const g of (appState.roadmapGoals || []).filter(g => g.status !== 'completed' && g.status !== 'archived').slice(0, 6)) {
    const title = `Goal step: ${g.title}`;
    ideas.push({
      id: `idea_goal_${g.id}`,
      source: 'goal',
      sourceLabel: 'Roadmap Goal',
      title,
      suggestedCategory: 'deep-work',
      suggestedMinutes: Math.max(15, g.estimatedDurationMinutes || 45),
      alreadyOnDay: existingTitlesLower.has(title.toLowerCase()),
    });
  }

  return ideas;
}

export function formatMinutesReadable(totalMinutes: number): string {
  const mins = Math.max(0, Math.round(totalMinutes));
  if (mins < 60) return `${mins}m`;
  const h = Math.floor(mins / 60);
  const rem = mins % 60;
  return rem === 0 ? `${h}h` : `${h}h ${rem}m`;
}

export interface CognitiveLoadEvaluation {
  totalDeepWorkMinutes: number;
  deliberatePracticeLimitMinutes: number; // 270 mins = 4.5h (Anders Ericsson ceiling)
  exceedsDeliberatePracticeLimit: boolean;
  longContinuousBlocks: Array<{ id: string; title: string; durationMinutes: number }>;
  bufferRatio: number; // slack minutes / total waking day minutes
  hasAdequateBuffer: boolean; // bufferRatio >= 0.20
  scienceNote: string;
}

/**
 * Evaluates cognitive load, deliberate practice limits, and ultradian rhythm alignment.
 * Grounded in:
 * 1. Anders Ericsson's Deliberate Practice: Peak intense cognitive work tops out at ~4 to 4.5 hours daily.
 * 2. Nathaniel Kleitman's BRAC: 90-minute ultradian focus attention cycles before fatigue onset.
 * 3. Schedule Slack Theory: Preserving >= 20% buffer prevents catastrophic cascade on unexpected friction.
 */
export function evaluateCognitiveLoad(
  tasksForDay: TimeBlockTask[],
  wakingDayMinutes: number = 960 // 16h waking day default
): CognitiveLoadEvaluation {
  const deepWorkCategories = new Set(['deep-work', 'deep_work', 'creative', 'fitness']);
  let totalDeepWorkMinutes = 0;
  let totalPlannedMinutes = 0;
  const longContinuousBlocks: Array<{ id: string; title: string; durationMinutes: number }> = [];

  for (const t of tasksForDay) {
    if (t.inTimeline === false) continue;
    const dur = Math.max(0, t.estimatedDurationMinutes || 30);
    totalPlannedMinutes += dur;

    const cat = (t.category || 'deep-work').toLowerCase();
    if (deepWorkCategories.has(cat)) {
      totalDeepWorkMinutes += dur;
    }

    if (dur > 90 && deepWorkCategories.has(cat)) {
      longContinuousBlocks.push({
        id: t.id,
        title: t.title,
        durationMinutes: dur,
      });
    }
  }

  const deliberatePracticeLimitMinutes = 270; // 4.5 hours
  const exceedsDeliberatePracticeLimit = totalDeepWorkMinutes > deliberatePracticeLimitMinutes;

  const slackMinutes = Math.max(0, wakingDayMinutes - totalPlannedMinutes);
  const bufferRatio = wakingDayMinutes > 0 ? Number((slackMinutes / wakingDayMinutes).toFixed(2)) : 0;
  const hasAdequateBuffer = bufferRatio >= 0.20;

  let scienceNote = 'Balanced cognitive load aligned with ultradian rhythms.';
  if (exceedsDeliberatePracticeLimit) {
    scienceNote = 'Deliberate practice research (Anders Ericsson) shows 4-4.5h of deep focus is peak human capacity. Shift remaining hours to admin or recovery.';
  } else if (longContinuousBlocks.length > 0) {
    scienceNote = `Ultradian focus cycles peak at 90 minutes (Kleitman BRAC). Splitting "${longContinuousBlocks[0].title}" with a 15m recovery buffer preserves high vigilance.`;
  } else if (!hasAdequateBuffer) {
    scienceNote = 'Schedule is tightly packed (<20% slack). Preserving 20-25% open buffer prevents cascading friction when unexpected delays occur.';
  }

  return {
    totalDeepWorkMinutes,
    deliberatePracticeLimitMinutes,
    exceedsDeliberatePracticeLimit,
    longContinuousBlocks,
    bufferRatio,
    hasAdequateBuffer,
    scienceNote,
  };
}

export interface EnergyPairEntry {
  title: string;
  before: string;
  after: string;
}

export interface FrictionPatternItem {
  tag: string;
  count: number;
}

export interface ReviewInsightsSummary {
  date: string;
  stateCounts: Record<string, number>;
  exactLogsCount: number;
  approximateLogsCount: number;
  frictionPatterns: FrictionPatternItem[];
  recoveryDecisions: string[];
  nextAdjustments: string[];
  energyPairs: EnergyPairEntry[];
}

export function formatEnergyCheckInLabel(raw?: string | null): string {
  switch ((raw || '').trim().toLowerCase()) {
    case 'low':
      return 'Low';
    case 'steady':
      return 'Steady';
    case 'high':
      return 'High';
    case 'prefer_not_to_say':
      return 'Prefer not to say';
    default:
      return 'Not noted';
  }
}

export function computeReviewInsightsSummary(
  tasks: TimeBlockTask[],
  pastLogs: UnplannedTimeLog[],
  dateStr: string,
  options?: { todayStr?: string; nowMinutes?: number }
): ReviewInsightsSummary;
export function computeReviewInsightsSummary(
  tasks: TimeBlockTask[],
  pastLogs: UnplannedTimeLog[],
  dateStr: string,
  todayStr?: string,
  nowMinutes?: number
): ReviewInsightsSummary;
export function computeReviewInsightsSummary(
  tasks: TimeBlockTask[],
  pastLogs: UnplannedTimeLog[],
  dateStr: string,
  todayStrOrOptions: string | { todayStr?: string; nowMinutes?: number } = {},
  nowMinutesOverride?: number
): ReviewInsightsSummary {
  const options =
    typeof todayStrOrOptions === 'string'
      ? { todayStr: todayStrOrOptions, nowMinutes: nowMinutesOverride }
      : todayStrOrOptions;
  const todayStr = options.todayStr || DateUtils.todayStr();
  const nowMinutes =
    typeof options.nowMinutes === 'number'
      ? options.nowMinutes
      : typeof nowMinutesOverride === 'number'
        ? nowMinutesOverride
        : (() => {
            const d = new Date();
            return d.getHours() * 60 + d.getMinutes();
          })();

  const dayBlocks = (tasks || []).filter(t => t.date === dateStr);
  const dayLogs = (pastLogs || []).filter(l => l.date === dateStr);

  const counts: Record<string, number> = {
    completed: 0,
    partial: 0,
    missed: 0,
    paused: 0,
    interrupted: 0,
    recovered: 0,
    cancelled: 0,
    flexible: 0,
    retired: 0,
    planned: 0,
  };

  const recoveryDecisions: string[] = [];
  const seenRecovery = new Set<string>();

  for (const block of dayBlocks) {
    const derived = deriveCanonicalBlockState(block, {
      todayStr,
      selectedDate: dateStr,
      nowMinutes,
    });
    const key =
      derived.displayStateKey === 'ready' || derived.displayStateKey === 'active'
        ? 'planned'
        : derived.displayStateKey;
    counts[key] = (counts[key] || 0) + 1;

    let decision: string | null = null;
    if (block.adaptedFromBlockId || block.origin === 'recovery' || block.outcome === 'recovered') {
      decision = `${block.title}: adapted (${block.estimatedDurationMinutes}m)`;
    } else if (block.status === 'retired') {
      decision = `${block.title}: retired intentionally`;
    } else if (block.outcome === 'replaced' && block.contextReason?.trim()) {
      decision = `${block.title}: ${block.contextReason.trim()}`;
    }
    if (decision && !seenRecovery.has(decision)) {
      seenRecovery.add(decision);
      recoveryDecisions.push(decision);
    }
  }

  let exactLogsCount = 0;
  let approximateLogsCount = 0;
  const frictionTally = new Map<string, number>();
  const nextAdjustments: string[] = [];
  const seenAdj = new Set<string>();
  const energyPairs: EnergyPairEntry[] = [];

  for (const log of dayLogs) {
    if (log.timePrecision === 'approximate') approximateLogsCount++;
    else exactLogsCount++;

    const normOutcome = (log.outcome || '').trim().toLowerCase();
    if (normOutcome === 'partial' || normOutcome === 'partly_done') {
      counts.partial = (counts.partial || 0) + 1;
    } else if (normOutcome === 'interrupted') {
      counts.interrupted = (counts.interrupted || 0) + 1;
    } else if (normOutcome === 'completed' || normOutcome === 'overran') {
      counts.completed = (counts.completed || 0) + 1;
    } else if (normOutcome === 'blocked') {
      counts.paused = (counts.paused || 0) + 1;
    } else if (normOutcome === 'replaced') {
      counts.recovered = (counts.recovered || 0) + 1;
    } else if (normOutcome === 'abandoned') {
      counts.cancelled = (counts.cancelled || 0) + 1;
    }

    if (log.interrupted && normOutcome !== 'interrupted') {
      counts.interrupted = (counts.interrupted || 0) + 1;
    }

    for (const rawTag of log.frictionTags || []) {
      const clean = rawTag.trim();
      if (clean) {
        frictionTally.set(clean, (frictionTally.get(clean) || 0) + 1);
      }
    }

    const adj = log.nextAdjustment?.trim();
    if (adj && !seenAdj.has(adj)) {
      seenAdj.add(adj);
      nextAdjustments.push(adj);
    }

    if (log.energyBefore?.trim() || log.energyAfter?.trim()) {
      energyPairs.push({
        title: log.title,
        before: formatEnergyCheckInLabel(log.energyBefore),
        after: formatEnergyCheckInLabel(log.energyAfter),
      });
    }
  }

  const frictionPatterns: FrictionPatternItem[] = Array.from(frictionTally.entries())
    .sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0]))
    .map(([tag, count]) => ({ tag, count }));

  return {
    date: dateStr,
    stateCounts: counts,
    exactLogsCount,
    approximateLogsCount,
    frictionPatterns,
    recoveryDecisions,
    nextAdjustments,
    energyPairs,
  };
}
