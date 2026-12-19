import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildCopyDayBlocks,
  buildMonthCalendarMatrix,
  buildYearHeatmap,
  canonicalCategoryKey,
  categoryMeta,
  computeCategoryBreakdown,
  computeDayRhythm,
  dayChapterForMinute,
  detectOverlaps,
  formatHoursMins,
  layoutOverlappingBlocks,
  normalizeAlmanacTab,
  snapDurationTo15,
  snapMinutesTo15,
  suggestBestGapForTask,
} from '../almanacCalendar';
import { addDays } from '../scienceAndSky';
import type { CircadianConfig, TimeBlockTask } from '../../types';

const CONFIG: CircadianConfig = {
  enabled: true,
  wakeTimeStr: '07:00',
  bedTimeStr: '23:00',
  caffeineCutoffHoursBeforeSleep: 10,
  screenCurfewHoursBeforeSleep: 2,
};

function makeBlock(partial: Partial<TimeBlockTask> & { id: string; title: string }): TimeBlockTask {
  return {
    category: 'deep-work',
    estimatedDurationMinutes: partial.estimatedDurationMinutes ?? 60,
    actualDurationMinutes: partial.actualDurationMinutes ?? partial.estimatedDurationMinutes ?? 60,
    scheduledTime: '09:00',
    date: '2026-12-18',
    completed: false,
    status: 'planned',
    inTimeline: true,
    energy: 'deep',
    scopeVariant: 'standard',
    checklist: [],
    updatedAt: 1,
    ...partial,
  };
}

test('normalizeAlmanacTab maps legacy modes cleanly into the 5-tab model', () => {
  assert.equal(normalizeAlmanacTab('now'), 'today');
  assert.equal(normalizeAlmanacTab('plan'), 'week');
  assert.equal(normalizeAlmanacTab('month'), 'month');
  assert.equal(normalizeAlmanacTab('inbox'), 'inbox');
  assert.equal(normalizeAlmanacTab('review'), 'review');
  assert.equal(normalizeAlmanacTab('unknown'), 'today');
});

test('snapMinutesTo15 and snapDurationTo15 guard NaN and clamp cleanly', () => {
  assert.equal(snapMinutesTo15(547), 540);
  assert.equal(snapMinutesTo15(553), 555);
  assert.equal(snapMinutesTo15(Number.NaN, 360, 1200), 360);
  assert.equal(snapMinutesTo15(2000, 0, 1425), 1425);
  assert.equal(snapDurationTo15(22), 15);
  assert.equal(snapDurationTo15(38), 45);
  assert.equal(snapDurationTo15(5, 15, 240), 15);
});

test('detectOverlaps flags intersecting blocks and ignores skipped or inbox items', () => {
  const blocks: TimeBlockTask[] = [
    makeBlock({ id: 'a', title: 'Write', scheduledTime: '09:00', estimatedDurationMinutes: 60 }),
    makeBlock({ id: 'b', title: 'Design', scheduledTime: '09:30', estimatedDurationMinutes: 45 }),
    makeBlock({ id: 'c', title: 'Walk', scheduledTime: '11:00', estimatedDurationMinutes: 30 }),
    makeBlock({ id: 'd', title: 'Skipped', scheduledTime: '09:15', estimatedDurationMinutes: 30, status: 'skipped' }),
    makeBlock({ id: 'e', title: 'Inbox', scheduledTime: '09:15', estimatedDurationMinutes: 30, inTimeline: false }),
  ];
  const overlaps = detectOverlaps(blocks, '2026-12-18');
  assert.equal(overlaps.has('a'), true);
  assert.equal(overlaps.has('b'), true);
  assert.equal(overlaps.has('c'), false);
  assert.equal(overlaps.has('d'), false);
  assert.equal(overlaps.has('e'), false);
});

test('computeDayRhythm and computeCategoryBreakdown compute honest planned vs focused rollups', () => {
  const blocks: TimeBlockTask[] = [
    makeBlock({ id: 'a', title: 'Deep Code', category: 'deep-work', scheduledTime: '09:00', estimatedDurationMinutes: 90, actualDurationMinutes: 85, completed: true }),
    makeBlock({ id: 'b', title: 'Read', category: 'learning', scheduledTime: '11:00', estimatedDurationMinutes: 45, completed: false }),
    makeBlock({ id: 'c', title: 'Rest Walk', category: 'rest', isProtectedRecovery: true, scheduledTime: '14:00', estimatedDurationMinutes: 30, completed: true }),
  ];
  const rhythm = computeDayRhythm(blocks, '2026-12-18', CONFIG);
  assert.equal(rhythm.plannedMinutes, 165);
  assert.equal(rhythm.focusedMinutes, 115);
  assert.equal(rhythm.recoveryMinutes, 30);
  assert.equal(rhythm.completedCount, 2);
  assert.equal(rhythm.totalCount, 3);
  assert.equal(rhythm.openMinutes > 0, true);

  const cats = computeCategoryBreakdown(blocks, '2026-12-18');
  assert.equal(cats[0].category, 'deep-work');
  assert.equal(cats[0].focusedMinutes, 85);
  assert.equal(formatHoursMins(115), '1h 55m');
});

test('buildMonthCalendarMatrix produces 42 cells with intensity and rest-day protection', () => {
  const blocks: TimeBlockTask[] = [
    makeBlock({ id: 'a', title: 'Focus', date: '2026-12-18', estimatedDurationMinutes: 120, actualDurationMinutes: 120, completed: true }),
    makeBlock({ id: 'b', title: 'Recovery', date: '2026-12-17', category: 'rest', isProtectedRecovery: true, estimatedDurationMinutes: 30, completed: true }),
  ];
  const matrix = buildMonthCalendarMatrix(blocks, '2026-12-18', '2026-12-18');
  assert.equal(matrix.length, 42);
  const todayCell = matrix.find((c) => c.date === '2026-12-18');
  assert.ok(todayCell);
  assert.equal(todayCell.isToday, true);
  assert.equal(todayCell.heatLevel, 3);
  const restCell = matrix.find((c) => c.date === '2026-12-17');
  assert.ok(restCell);
  assert.equal(restCell.hasRestProtection, true);
  assert.equal(restCell.heatLevel, 1);
});

test('buildYearHeatmap honors protected rest days in no-guilt continuity streaks', () => {
  const today = '2026-12-18';
  const y1 = addDays(today, -1);
  const y2 = addDays(today, -2);
  const y3 = addDays(today, -3);
  const blocks: TimeBlockTask[] = [
    makeBlock({ id: '1', title: 'Day -3', date: y3, estimatedDurationMinutes: 60, actualDurationMinutes: 60, completed: true }),
    makeBlock({ id: '2', title: 'Protected Rest', date: y2, category: 'rest', isProtectedRecovery: true, estimatedDurationMinutes: 20, completed: true }),
    makeBlock({ id: '3', title: 'Day -1', date: y1, estimatedDurationMinutes: 90, actualDurationMinutes: 90, completed: true }),
  ];
  const heatmap = buildYearHeatmap(blocks, today);
  assert.equal(heatmap.weeks.length, 52);
  assert.equal(heatmap.activeDays, 3);
  // Today not completed yet -> yesterday's 3-day continuity streak stays intact!
  assert.equal(heatmap.currentContinuityStreak, 3);
  assert.equal(heatmap.bestContinuityStreak, 3);
});

test('suggestBestGapForTask picks an energy-matched open slot and copy-day clones cleanly', () => {
  const blocks: TimeBlockTask[] = [
    makeBlock({ id: 'busy', title: 'Morning Sync', date: '2026-12-18', scheduledTime: '08:00', estimatedDurationMinutes: 60 }),
  ];
  const inboxTask = makeBlock({
    id: 'inbox1',
    title: 'Deep Research',
    inTimeline: false,
    energy: 'deep',
    estimatedDurationMinutes: 45,
  });
  const suggestion = suggestBestGapForTask(inboxTask, blocks, '2026-12-18', CONFIG, 540);
  assert.equal(suggestion.date, '2026-12-18');
  assert.equal(suggestion.startTime, '09:00');
  assert.equal(suggestion.exactEnergyMatch, true);

  const copied = buildCopyDayBlocks(
    [makeBlock({ id: 'orig', title: 'Template', date: '2026-12-18', completed: true, status: 'completed' })],
    '2026-12-18',
    '2026-12-19',
    999
  );
  assert.equal(copied.length, 1);
  assert.equal(copied[0].date, '2026-12-19');
  assert.equal(copied[0].completed, false);
  assert.equal(copied[0].status, 'planned');
  assert.notEqual(copied[0].id, 'orig');
});

test('layoutOverlappingBlocks packs overlapping blocks side-by-side and separates clusters', () => {
  const blocks: TimeBlockTask[] = [
    makeBlock({ id: 'a', title: 'Write', scheduledTime: '09:00', estimatedDurationMinutes: 90 }),
    makeBlock({ id: 'b', title: 'Sync', scheduledTime: '09:30', estimatedDurationMinutes: 45 }),
    makeBlock({ id: 'c', title: 'Review', scheduledTime: '10:15', estimatedDurationMinutes: 30 }),
    makeBlock({ id: 'd', title: 'Walk', scheduledTime: '12:00', estimatedDurationMinutes: 45 }),
    makeBlock({ id: 'e', title: 'Skipped', scheduledTime: '09:15', estimatedDurationMinutes: 30, status: 'skipped' }),
  ];
  const laid = layoutOverlappingBlocks(blocks, '2026-12-18');
  assert.equal(laid.length, 4);
  const byId = new Map(laid.map((l) => [l.block.id, l]));
  // Cluster 1: a (09:00-10:30), b (09:30-10:15), c (10:15-10:45) -> max 2 columns reused cleanly!
  assert.equal(byId.get('a')?.columnIndex, 0);
  assert.equal(byId.get('a')?.totalColumns, 2);
  assert.equal(byId.get('a')?.hasOverlap, true);
  assert.equal(byId.get('b')?.columnIndex, 1);
  assert.equal(byId.get('c')?.columnIndex, 1);
  assert.equal(byId.get('c')?.totalColumns, 2);
  // Cluster 2: d (12:00-12:45) stands solo at full width
  assert.equal(byId.get('d')?.columnIndex, 0);
  assert.equal(byId.get('d')?.totalColumns, 1);
  assert.equal(byId.get('d')?.hasOverlap, false);
});

test('dayChapterForMinute and canonicalCategoryKey return cozy studio buckets', () => {
  assert.equal(dayChapterForMinute(480).id, 'morning');
  assert.equal(dayChapterForMinute(720).id, 'afternoon');
  assert.equal(dayChapterForMinute(1140).id, 'evening');
  assert.equal(canonicalCategoryKey('work'), 'deep-work');
  assert.equal(canonicalCategoryKey('body'), 'health');
  assert.equal(canonicalCategoryKey('study'), 'learning');
  assert.equal(canonicalCategoryKey('people'), 'relationships');
  assert.equal(canonicalCategoryKey('recovery'), 'rest');
  assert.equal(categoryMeta('deep-work').softVar, 'var(--cat-work-soft)');
});

