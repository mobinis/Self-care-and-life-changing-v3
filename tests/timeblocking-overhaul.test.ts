import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import {
  computeDayTimeSpentOverview,
  buildDayAllocationSegments,
  computeWeeklyTimeOverview,
  collectCrossAppBlockIdeas,
  formatMinutesReadable,
  evaluateCognitiveLoad,
  resolveUnplannedIntervalOrNull,
  computeReviewInsightsSummary
} from '../src/utils/timeBlockingAnalytics';
import {
  DEFAULT_CATEGORY_REGISTRY,
  syncTimeBlockingFromAppState,
  syncTimeBlockingToAppState,
  formatPastTimeWindowLabel,
  normalizePastTimeLogs,
  validatePastTimeLogDraft,
  upsertPastTimeLog,
  resolvePastTimeLinkStatus
} from '../src/utils/timeBlockingEngine';
import {
  buildWaveAndDialProjection,
  detectBlockDraftConflicts,
  resizeTimeBlock,
  splitTimeBlock,
  duplicateTimeBlock,
  combineAdjacentBlocks,
  copyDayPlan,
  createRecoveryAdaptationBlock,
  pauseOrRetirePlanBlock,
  formatEnergyCheckInLabel,
} from '../src/utils/timeBlockLifecycle';
import {
  startTimerSession,
  pauseTimerSession,
  resumeTimerSession,
  startRestPhase,
  resumeWorkFromRest,
  extendWorkSession,
  switchToSmallerVersion,
  logTimerInterruption,
  recoverTimerSessionAfterRestart,
  computeTimerSnapshot,
  finalizeTimerSession,
} from '../src/utils/focusSessionEngine';
import { SeedData } from '../src/data/seedData';
import { storagePersistence, STORAGE_VERSION } from '../src/services/storagePersistence';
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

  it('7. Slice 2 Past-Time Logging supports approximate vs exact, immutable planned link, edit history, orphan status, and v25 migration', () => {
    const plannedBlock: TimeBlockTask = {
      id: 'tb_planned_slice2',
      title: 'Deep Design Block',
      category: 'deep-work',
      estimatedDurationMinutes: 60,
      actualDurationMinutes: 60,
      scheduledTime: '09:00',
      plannedEndTime: '10:00',
      date: dateStr,
      inTimeline: true,
      notes: 'Leave untouched'
    };
    const snapshotBefore = JSON.stringify(plannedBlock);

    const draft = {
      date: dateStr,
      title: 'Client triage & architecture sketch',
      category: 'admin',
      timePrecision: 'approximate' as const,
      startTime: '',
      endTime: '',
      timePeriod: 'morning' as const,
      durationMinutes: 45,
      origin: 'planned' as const,
      linkedBlockId: plannedBlock.id,
      whatWasDone: 'Finished sketch and triage',
      outcome: 'partly_done' as const,
      partialCompletionPercent: 60,
      interrupted: true,
      frictionTags: ['urgent_request'],
      frictionReason: 'Urgent Slack ping',
      nextAdjustment: 'Enable DND during morning focus'
    };

    assert.equal(validatePastTimeLogDraft(draft), null);

    const { logs: afterCreate, saved: created } = upsertPastTimeLog(
      [],
      draft,
      [plannedBlock],
      dateStr,
      '2026-11-23T11:30:00Z',
      1763897400000
    );

    assert.equal(created.startTime, '');
    assert.equal(created.endTime, '');
    assert.equal(created.timePrecision, 'approximate');
    assert.equal(created.timePeriod, 'morning');
    assert.equal(formatPastTimeWindowLabel(created), '~Morning (~45m)');
    assert.equal(created.partialCompletionPercent, 60);
    assert.equal(JSON.stringify(plannedBlock), snapshotBefore);

    assert.equal(resolveUnplannedIntervalOrNull(created), null, 'Approximate log must not fabricate 09:00/12:00 interval');

    const overview = computeDayTimeSpentOverview(
      [plannedBlock],
      afterCreate,
      DEFAULT_CATEGORY_REGISTRY,
      dateStr,
      { startHour: 6, endHour: 22, slotInterval: 60 }
    );
    assert.equal(overview.unplannedRawMinutes, 45);
    assert.equal(overview.unplannedNetMinutes, 45);
    assert.equal(overview.totalTrackedMinutes, 45);

    const segments = buildDayAllocationSegments(
      [plannedBlock],
      afterCreate,
      DEFAULT_CATEGORY_REGISTRY,
      dateStr,
      6,
      22
    );
    assert.equal(segments.some(s => s.kind === 'unplanned'), false);

    const { logs: afterEdit, saved: updated } = upsertPastTimeLog(
      afterCreate,
      {
        ...draft,
        existingLogId: created.id,
        durationMinutes: 50,
        outcome: 'completed'
      },
      [plannedBlock],
      dateStr,
      '2026-11-23T12:15:00Z',
      1763900100000
    );
    assert.equal(afterEdit.length, 1);
    assert.equal(updated.createdAt, '2026-11-23T11:30:00Z');
    assert.equal(updated.updatedAt, '2026-11-23T12:15:00Z');
    assert.equal(updated.editHistory?.length, 1);

    const liveLink = resolvePastTimeLinkStatus(updated, [plannedBlock]);
    assert.equal(liveLink.isOrphaned, false);
    const orphanLink = resolvePastTimeLinkStatus(updated, []);
    assert.equal(orphanLink.isOrphaned, true);
    assert.equal(orphanLink.displayLabel, 'Original item removed');

    // Schema v25 idempotent migration & normalization
    const legacy = {
      ...SeedData.createInitialState(),
      v: 24,
      unplannedTimeLogs: [
        {
          id: 'leg_1',
          date: dateStr,
          startTime: '',
          endTime: '',
          durationMinutes: -10,
          title: 'Walk',
          category: 'health',
          createdAt: '2026-11-23T10:00:00Z'
        }
      ]
    };
    const once = storagePersistence.ensureCompleteSchema(legacy);
    const twice = storagePersistence.ensureCompleteSchema(once);
    assert.equal(STORAGE_VERSION, 25);
    assert.equal(once.v, 25);
    assert.deepEqual(once.unplannedTimeLogs, twice.unplannedTimeLogs);
    assert.equal(once.unplannedTimeLogs?.[0].timePrecision, 'approximate');
    assert.equal(once.unplannedTimeLogs?.[0].durationMinutes, 30);
    assert.equal(normalizePastTimeLogs([], dateStr).length, 0);
  });

  it('8. buildWaveAndDialProjection groups chapters, splits midnight-crossing slices, and computes active countdown', () => {
    const prevDate = '2026-11-22';
    const tasks: TimeBlockTask[] = [
      {
        id: 'tb_midnight_prev',
        title: 'Late Release Monitor',
        category: 'deep-work',
        estimatedDurationMinutes: 120,
        actualDurationMinutes: 120,
        scheduledTime: '23:00',
        plannedEndTime: '01:00',
        date: prevDate,
        inTimeline: true,
        status: 'planned',
      },
      {
        id: 'tb_active_now',
        title: 'Morning Writing Sprint',
        category: 'deep-work',
        estimatedDurationMinutes: 60,
        actualDurationMinutes: 60,
        scheduledTime: '09:00',
        plannedEndTime: '10:00',
        date: dateStr,
        inTimeline: true,
        status: 'inProgress',
        bufferMinutes: 10,
      },
      {
        id: 'tb_flex_afternoon',
        title: 'Flexible Reading Window',
        category: 'learning',
        estimatedDurationMinutes: 45,
        actualDurationMinutes: 45,
        scheduledTime: '',
        windowStart: '14:00',
        windowEnd: '17:00',
        date: dateStr,
        inTimeline: true,
        isFlexible: true,
        status: 'planned',
      },
    ];

    const proj = buildWaveAndDialProjection(tasks, {
      selectedDate: dateStr,
      todayStr: dateStr,
      nowMinutes: 9 * 60 + 20, // 09:20 -> 40m left of 60m active
    });

    assert.equal(proj.timeline.timelinePeriods.length, 2); // morning + afternoon
    assert.equal(proj.timeline.timelinePeriods[0].key, 'morning');
    assert.equal(proj.timeline.timelinePeriods[1].key, 'afternoon');
    assert.equal(proj.activeCountdownLabel, '40m left of 60m');

    const contSlice = proj.dialSlices.find(s => s.isMidnightContinuation && s.blockId === 'tb_midnight_prev');
    assert.ok(contSlice, 'Previous day 23:00-01:00 block must spill 00:00-01:00 slice into selected date');
    assert.equal(contSlice.startMinuteInDay, 0);
    assert.equal(contSlice.endMinuteInDay, 60);

    const flexSlice = proj.dialSlices.find(s => s.blockId === 'tb_flex_afternoon');
    assert.ok(flexSlice);
    assert.equal(flexSlice.isFlexible, true);
  });

  it('9. detectBlockDraftConflicts detects direct overlap and transition buffer collisions cleanly', () => {
    const existing: TimeBlockTask[] = [
      {
        id: 'tb_focus',
        title: 'Core Architecture',
        category: 'deep-work',
        estimatedDurationMinutes: 60,
        actualDurationMinutes: 60,
        scheduledTime: '09:00',
        plannedEndTime: '10:00',
        bufferMinutes: 15, // buffer protects 10:00..10:15
        date: dateStr,
        inTimeline: true,
      },
    ];

    const directHit = detectBlockDraftConflicts(existing, dateStr, '09:30', 45, 0);
    assert.equal(directHit.hasOverlap, true);
    assert.equal(directHit.directConflicts.length, 1);
    assert.ok(directHit.explanation.includes('Overlaps Core Architecture'));

    const bufferHit = detectBlockDraftConflicts(existing, dateStr, '10:05', 30, 0);
    assert.equal(bufferHit.hasOverlap, false);
    assert.equal(bufferHit.hasBufferCollision, true);
    assert.equal(bufferHit.bufferConflicts.length, 1);
    assert.ok(bufferHit.explanation.includes('Touches transition buffer'));

    const clearSlot = detectBlockDraftConflicts(existing, dateStr, '10:20', 30, 5);
    assert.equal(clearSlot.hasOverlap, false);
    assert.equal(clearSlot.hasBufferCollision, false);
  });

  it('10. Lifecycle mutations handle resize, split, duplicate, combine, copyDayPlan, recovery, pause, and retire', () => {
    const base: TimeBlockTask[] = [
      {
        id: 'tb_a',
        title: 'Design Spec',
        category: 'deep-work',
        estimatedDurationMinutes: 60,
        actualDurationMinutes: 60,
        scheduledTime: '09:00',
        plannedEndTime: '10:00',
        date: dateStr,
        inTimeline: true,
        status: 'planned',
        minimumTitle: 'Outline 3 headings',
        minimumDurationMinutes: 15,
      },
    ];

    const resized = resizeTimeBlock(base, 'tb_a', 90);
    assert.equal(resized[0].estimatedDurationMinutes, 90);
    assert.equal(resized[0].plannedEndTime, '10:30');

    const splitList = splitTimeBlock(resized, 'tb_a', 1700000000000);
    assert.equal(splitList.length, 2);
    assert.equal(splitList[0].title, 'Design Spec (Part 1)');
    assert.equal(splitList[0].estimatedDurationMinutes, 45);
    assert.equal(splitList[0].plannedEndTime, '09:45');
    assert.equal(splitList[1].title, 'Design Spec (Part 2)');
    assert.equal(splitList[1].scheduledTime, '09:45');
    assert.equal(splitList[1].estimatedDurationMinutes, 45);

    const combined = combineAdjacentBlocks(splitList, splitList[0].id, splitList[1].id);
    assert.equal(combined.length, 1);
    assert.equal(combined[0].estimatedDurationMinutes, 90);

    const withDup = duplicateTimeBlock(combined, 'tb_a', '2026-11-24', 1700000000100);
    assert.equal(withDup.length, 2);
    assert.equal(withDup.filter(t => t.date === '2026-11-24').length, 1);

    const copied = copyDayPlan(combined, dateStr, '2026-11-25', true, 1700000000200);
    assert.equal(copied.copiedCount, 1);
    assert.equal(copied.tasks.filter(t => t.date === '2026-11-25').length, 1);

    const rec = createRecoveryAdaptationBlock(base, 'tb_a', {
      useMinimumVariant: true,
      nowTimeStr: '11:00',
      todayStr: dateStr,
      nowMs: 1700000000300,
    });
    assert.ok(rec.adapted);
    assert.equal(rec.adapted.title, 'Outline 3 headings');
    assert.equal(rec.adapted.estimatedDurationMinutes, 15);
    assert.equal(rec.adapted.outcome, 'recovered');
    assert.equal(rec.tasks.find(t => t.id === 'tb_a')?.outcome, 'replaced');

    const paused = pauseOrRetirePlanBlock(base, 'tb_a', 'pause', 'Low energy today');
    assert.equal(paused[0].status, 'paused');
    assert.equal(paused[0].inTimeline, false);

    const retired = pauseOrRetirePlanBlock(paused, 'tb_a', 'retire', 'No longer needed', '2026-11-23T18:00:00Z');
    assert.equal(retired[0].status, 'retired');
    assert.equal(retired[0].retiredAt, '2026-11-23T18:00:00Z');
  });

  it('11. Persisted epoch timer excludes paused seconds from work, tracks rest/interruptions, and recovers across restart', () => {
    const t0 = 1_700_000_000_000;
    let session = startTimerSession({
      linkedBlockId: 'tb_1',
      title: 'Deep Focus',
      targetWorkMinutes: 30,
      shortRestMinutes: 5,
      nowEpochMs: t0,
    });

    // Work 10m (600s)
    session = pauseTimerSession(session, t0 + 600_000);
    assert.equal(session.phase, 'paused');
    assert.equal(session.accumulatedWorkSeconds, 600);

    // Pause 5m (300s) -> must NOT count toward workSeconds
    session = resumeTimerSession(session, t0 + 900_000);
    assert.equal(session.phase, 'work');
    assert.equal(session.accumulatedPausedSeconds, 300);

    // Rest 3m (180s) after another 2m (120s) work
    session = startRestPhase(session, 'short_rest', 5, t0 + 1_020_000);
    assert.equal(session.accumulatedWorkSeconds, 720);
    assert.equal(session.phase, 'short_rest');

    session = resumeWorkFromRest(session, t0 + 1_200_000);
    assert.equal(session.accumulatedRestSeconds, 180);
    assert.equal(session.phase, 'work');

    // Extend +5m, log 1 interruption (pauses), resume, switch to 15m smaller version, simulate restart recovery
    session = extendWorkSession(session, 5, t0 + 1_200_000);
    assert.equal(session.extensionMinutesTotal, 5);
    session = logTimerInterruption(session, 'Doorbell', true, t0 + 1_260_000); // +60s work -> 780s total
    assert.equal(session.interruptionsCount, 1);
    assert.equal(session.phase, 'paused');

    // Simulated restart 120s later while paused
    const recovered = recoverTimerSessionAfterRestart(session, t0 + 1_380_000);
    assert.ok(recovered);
    assert.equal(recovered.recoveredFromRestart, true);
    const snap = computeTimerSnapshot(recovered, t0 + 1_380_000);
    assert.equal(snap.workSeconds, 780);
    assert.equal(snap.pausedSeconds, 420); // 300 + 120 paused
    assert.equal(snap.restSeconds, 180);

    const smaller = switchToSmallerVersion(recovered, 15, 'Core 15m Win', t0 + 1_380_000);
    assert.equal(smaller.activeVariant, 'minimum');
    assert.equal(smaller.targetWorkSeconds, 15 * 60);

    const finalized = finalizeTimerSession(smaller, {
      outcomeOverride: 'completed',
      nowEpochMs: t0 + 1_500_000, // +120s more work -> 900s = 15m
    });
    assert.equal(finalized.actualWorkMinutes, 15);
    assert.equal(finalized.workSeconds, 900);
    assert.equal(finalized.pausedSeconds, 420);
    assert.equal(finalized.restSeconds, 180);
    assert.equal(finalized.interruptionsCount, 1);
    assert.equal(finalized.outcome, 'completed');
  });

  it('12. computeReviewInsightsSummary aggregates state counts, friction patterns, adjustments, and energy before/after pairs', () => {
    const blocks: TimeBlockTask[] = [
      {
        id: 'tb_done',
        title: 'Write Spec',
        category: 'deep-work',
        estimatedDurationMinutes: 45,
        scheduledTime: '09:00',
        date: dateStr,
        inTimeline: true,
        completed: true,
        status: 'done',
        outcome: 'completed',
      },
      {
        id: 'tb_rec',
        title: 'Write Spec (Minimum step)',
        category: 'deep-work',
        estimatedDurationMinutes: 15,
        scheduledTime: '11:00',
        date: dateStr,
        inTimeline: true,
        completed: true,
        status: 'done',
        outcome: 'recovered',
        origin: 'recovery',
        adaptedFromBlockId: 'tb_orig',
      },
    ];

    const pastLogs: UnplannedTimeLog[] = [
      {
        id: 'log_1',
        date: dateStr,
        startTime: '13:00',
        endTime: '13:30',
        timePrecision: 'exact',
        durationMinutes: 30,
        title: 'Unexpected deploy check',
        category: 'admin',
        outcome: 'partly_done',
        interrupted: true,
        frictionTags: ['urgent_request', 'context_switch'],
        nextAdjustment: 'Batch deploy checks at 16:00',
        energyBefore: 'steady',
        energyAfter: 'low',
        createdAt: '2026-11-23T13:35:00Z',
      },
      {
        id: 'log_2',
        date: dateStr,
        startTime: '',
        endTime: '',
        timePrecision: 'approximate',
        timePeriod: 'evening',
        durationMinutes: 25,
        title: 'Wind-down reading',
        category: 'learning',
        outcome: 'completed',
        frictionTags: ['context_switch'],
        energyBefore: 'low',
        energyAfter: 'steady',
        createdAt: '2026-11-23T21:00:00Z',
      },
    ];

    const summary = computeReviewInsightsSummary(blocks, pastLogs, dateStr, dateStr, 15 * 60);
    assert.equal(summary.exactLogsCount, 1);
    assert.equal(summary.approximateLogsCount, 1);
    assert.equal(summary.stateCounts.completed, 2); // 1 block + 1 log
    assert.equal(summary.stateCounts.recovered, 1);
    assert.equal(summary.stateCounts.partial, 1);
    assert.equal(summary.stateCounts.interrupted, 1);
    assert.equal(summary.frictionPatterns[0].tag, 'context_switch');
    assert.equal(summary.frictionPatterns[0].count, 2);
    assert.equal(summary.recoveryDecisions.length, 1);
    assert.deepEqual(summary.nextAdjustments, ['Batch deploy checks at 16:00']);
    assert.equal(summary.energyPairs.length, 2);
    assert.equal(summary.energyPairs[0].before, 'Steady');
    assert.equal(summary.energyPairs[0].after, 'Low');
    assert.equal(formatEnergyCheckInLabel('prefer_not_to_say'), 'Prefer not to say');
  });
});


