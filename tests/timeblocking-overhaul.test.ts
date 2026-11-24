import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import {
  computeDayTimeSpentOverview,
  buildDayAllocationSegments,
  computeWeeklyTimeOverview,
  collectCrossAppBlockIdeas,
  formatMinutesReadable,
  evaluateCognitiveLoad
} from '../src/utils/timeBlockingAnalytics';
import {
  DEFAULT_CATEGORY_REGISTRY,
  syncTimeBlockingFromAppState,
  syncTimeBlockingToAppState
} from '../src/utils/timeBlockingEngine';
import { SeedData } from '../src/data/seedData';
import type { TimeBlockTask, UnplannedTimeLog } from '../src/types';

describe('Time Blocking Overhaul: Analytics, Overlap Math & Settings Persistence', () => {
  const dateStr = '2026-11-23';

  it('1. computeDayTimeSpentOverview tracks planned vs actual separately and subtracts unplanned overlap', () => {
    const tasks: TimeBlockTask[] = [
      {
        id: 'tb_1',
        title: 'Write core engine',
        category: 'deep-work',
        estimatedDurationMinutes: 60,
        actualDurationMinutes: 45,
        scheduledTime: '09:00',
        plannedEndTime: '10:00',
        date: dateStr,
        completed: true,
        inTimeline: true,
        outcome: 'completed'
      },
      {
        id: 'tb_2',
        title: 'Inbox triage',
        category: 'admin',
        estimatedDurationMinutes: 30,
        actualDurationMinutes: 30,
        scheduledTime: '11:00',
        plannedEndTime: '11:30',
        date: dateStr,
        completed: false,
        inTimeline: true
      }
    ];

    // Unplanned log 09:30 - 11:00 (90m raw), overlaps completed block 09:00-09:45 by 15m -> 75m net unplanned
    const unplanned: UnplannedTimeLog[] = [
      {
        id: 'unp_1',
        date: dateStr,
        startTime: '09:30',
        endTime: '11:00',
        durationMinutes: 90,
        title: 'Unexpected family support call',
        category: 'social',
        createdAt: '2026-11-23T11:05:00Z'
      }
    ];

    const overview = computeDayTimeSpentOverview(
      tasks,
      unplanned,
      DEFAULT_CATEGORY_REGISTRY,
      dateStr,
      { startHour: 6, endHour: 23, slotInterval: 60 },
      720
    );

    assert.equal(overview.plannedMinutes, 90);
    assert.equal(overview.completedBlockPlannedMinutes, 60);
    assert.equal(overview.completedBlockActualMinutes, 45);
    assert.equal(overview.varianceMinutes, -15);
    assert.equal(overview.unplannedRawMinutes, 90);
    assert.equal(overview.unplannedOverlapMinutes, 15);
    assert.equal(overview.unplannedNetMinutes, 75);
    assert.equal(overview.totalTrackedMinutes, 120);
    assert.equal(overview.categoryBreakdown.length, 3);
    const trackedCategories = overview.categoryBreakdown.filter(c => c.totalTrackedMinutes > 0);
    assert.equal(trackedCategories.length, 2);
    assert.equal(trackedCategories[0].categoryId, 'social');
    assert.equal(trackedCategories[0].totalTrackedMinutes, 75);
    assert.equal(trackedCategories[1].categoryId, 'deep-work');
    assert.equal(trackedCategories[1].totalTrackedMinutes, 45);
  });

  it('2. buildDayAllocationSegments partitions waking hours cleanly without overlaps', () => {
    const tasks: TimeBlockTask[] = [
      {
        id: 'tb_done',
        title: 'Morning Walk',
        category: 'fitness',
        estimatedDurationMinutes: 30,
        actualDurationMinutes: 30,
        scheduledTime: '07:00',
        date: dateStr,
        completed: true,
        inTimeline: true
      },
      {
        id: 'tb_plan',
        title: 'Afternoon Focus',
        category: 'deep-work',
        estimatedDurationMinutes: 60,
        actualDurationMinutes: 60,
        scheduledTime: '14:00',
        date: dateStr,
        completed: false,
        inTimeline: true
      }
    ];

    const segments = buildDayAllocationSegments(tasks, [], DEFAULT_CATEGORY_REGISTRY, dateStr, 6, 23);
    const totalMinutes = segments.reduce((sum, s) => sum + s.durationMinutes, 0);
    const totalPct = segments.reduce((sum, s) => sum + s.widthPct, 0);

    assert.equal(totalMinutes, 18 * 60, 'Segments must cover exact 06:00-24:00 window (1080m)');
    assert.ok(Math.abs(totalPct - 100) < 0.25, `Percentage sum should be ~100%, got ${totalPct}`);
    assert.equal(segments.some(s => s.kind === 'done' && s.label === 'Morning Walk'), true);
    assert.equal(segments.some(s => s.kind === 'planned' && s.label === 'Afternoon Focus'), true);
    assert.equal(segments.some(s => s.kind === 'open'), true);
  });

  it('3. computeWeeklyTimeOverview returns 7 days, weekly totals, and 28 heatmap cells', () => {
    const tasks: TimeBlockTask[] = [
      {
        id: 'tb_w1',
        title: 'Study Session',
        category: 'deep-work',
        estimatedDurationMinutes: 90,
        actualDurationMinutes: 120,
        scheduledTime: '10:00',
        date: dateStr,
        completed: true,
        inTimeline: true
      }
    ];

    const week = computeWeeklyTimeOverview(tasks, [], DEFAULT_CATEGORY_REGISTRY, dateStr);
    assert.equal(week.days.length, 7);
    assert.equal(week.heatmapDays.length, 28);
    assert.equal(week.totalCompletedActualMinutes, 120);
    assert.equal(week.totalTrackedMinutes, 120);

    const activeCell = week.heatmapDays.find(d => d.dateStr === dateStr);
    assert.ok(activeCell);
    assert.equal(activeCell.totalTrackedMinutes, 120);
    assert.equal(activeCell.intensity, 2);
  });

  it('4. collectCrossAppBlockIdeas surfaces Journal, Books, Videos, and active Roadmap Goals and detects duplicates', () => {
    const appState = SeedData.createInitialState();
    appState.jr = [{ id: 'j_1', d: dateStr, m: 4, t: 'Clarify focus bottlenecks', g: [] }];
    appState.bookResources = [{ id: 'b_1', title: 'Make It Stick', author: 'Brown', status: 'reading', totalPages: 300, currentPage: 40, tags: [] } as any];
    appState.videoResources = [{ id: 'v_1', title: 'Attention Architecture', url: 'https://example.com', durationMinutes: 20, status: 'queued' } as any];
    appState.roadmapGoals = [
      { id: 'g_active', title: 'Launch Alpha', status: 'in_progress', estimatedDurationMinutes: 45 } as any,
      { id: 'g_done', title: 'Old Completed Goal', status: 'completed' } as any
    ];

    const existingOnDay: TimeBlockTask[] = [
      {
        id: 'existing_book',
        title: 'Read: Make It Stick',
        category: 'deep-work',
        estimatedDurationMinutes: 30,
        actualDurationMinutes: 30,
        scheduledTime: '20:00',
        date: dateStr,
        completed: false,
        inTimeline: true
      }
    ];

    const ideas = collectCrossAppBlockIdeas(appState, existingOnDay, dateStr);
    assert.equal(ideas.some(i => i.source === 'journal'), true);
    assert.equal(ideas.some(i => i.source === 'video'), true);
    assert.equal(ideas.some(i => i.source === 'goal' && i.title.includes('Launch Alpha')), true);
    assert.equal(ideas.some(i => i.title.includes('Old Completed Goal')), false);

    const bookIdea = ideas.find(i => i.source === 'book');
    assert.ok(bookIdea);
    assert.equal(bookIdea.alreadyOnDay, true);
  });

  it('5. trackingPreference and schedule settings persist through syncTimeBlockingToAppState / FromAppState', () => {
    const baseState = SeedData.createInitialState();
    const tbState = syncTimeBlockingFromAppState(baseState);

    const updatedTbState = {
      ...tbState,
      settings: {
        startHour: 7,
        endHour: 22,
        slotInterval: 30 as const,
        trackingPreference: 'timer' as const
      }
    };

    const nextAppState = syncTimeBlockingToAppState(updatedTbState, baseState);
    assert.equal(nextAppState.userSettings?.timeBlockingSettings?.trackingPreference, 'timer');
    assert.equal(nextAppState.userSettings?.timeBlockingSettings?.startHour, 7);
    assert.equal(nextAppState.userSettings?.timeBlockingSettings?.slotInterval, 30);

    const reloaded = syncTimeBlockingFromAppState(nextAppState);
    assert.equal(reloaded.settings?.trackingPreference, 'timer');
    assert.equal(reloaded.settings?.startHour, 7);
    assert.equal(reloaded.settings?.endHour, 22);
    assert.equal(reloaded.settings?.slotInterval, 30);
    assert.equal(formatMinutesReadable(135), '2h 15m');
  });

  it('6. evaluateCognitiveLoad detects 90m+ ultradian blocks, 4.5h deliberate practice ceiling, and buffer ratio', () => {
    const tasks: TimeBlockTask[] = [
      {
        id: 'tb_marathon',
        title: 'Deep Architecture Writing',
        category: 'deep-work',
        estimatedDurationMinutes: 120, // 2 hours continuous > 90m
        scheduledTime: '09:00',
        date: dateStr,
        inTimeline: true,
      },
      {
        id: 'tb_deep_2',
        title: 'Complex Refactoring',
        category: 'deep-work',
        estimatedDurationMinutes: 180, // 3 hours (total deep work = 300m > 270m)
        scheduledTime: '13:00',
        date: dateStr,
        inTimeline: true,
      },
    ];

    const result = evaluateCognitiveLoad(tasks, 960);
    assert.equal(result.totalDeepWorkMinutes, 300);
    assert.equal(result.exceedsDeliberatePracticeLimit, true, '300m deep work should exceed 270m (4.5h) deliberate practice ceiling');
    assert.equal(result.longContinuousBlocks.length, 2, 'both blocks exceed 90m ultradian limit');
    assert.equal(result.longContinuousBlocks[0].title, 'Deep Architecture Writing');
    assert.ok(result.scienceNote.includes('Anders Ericsson'), 'science note should cite deliberate practice capacity limit');
  });
});

