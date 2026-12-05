import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import type { ActiveTimeBlockTimerSession, TimeBlockTask, UnplannedTimeLog } from '../src/types';
import {
  startSession,
  pauseSession,
  resumeSession,
  startRestPhase,
  resumeWorkFromRest,
  extendWorkSession,
  switchToSmallerVersion,
  logInterruption,
  recoverSessionAfterRestart,
  computeSnapshot,
  finalizeSession,
} from '../src/utils/timeBlockTimerEngine';
import {
  deriveCanonicalBlockState,
  buildHierarchicalDayTimeline,
  buildWaveAndDialProjection,
  detectBlockDraftConflicts,
  resizeTimeBlock,
  combineAdjacentBlocks,
  duplicateTimeBlock,
  copyDayPlan,
  createRecoveryAdaptationBlock,
  pauseOrRetirePlanBlock,
  sanitizeCorruptBlockOrNull,
  formatBufferMeaningLabel,
  resolveBufferMeaning,
  resolveEffectiveBlockDuration,
  resolveEffectiveBlockTitle,
} from '../src/utils/timeBlockLifecycle';
import {
  computeReviewInsightsSummary,
  formatEnergyCheckInLabel,
} from '../src/utils/timeBlockingAnalytics';
import { isValidHHMM, validatePastTimeLogDraft } from '../src/utils/timeBlockingEngine';

interface ContractFixture {
  schemaVersion: number;
  storageVersion: number;
  todayStr: string;
  nowMinutes: number;
  nowEpochMs: number;
  states: {
    empty: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    current: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    next: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    later: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    buffer_protected: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    buffer_flexible: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    buffer_optional: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    flexible_window: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    conflict: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    timer_active: { session: ActiveTimeBlockTimerSession };
    timer_paused: { session: ActiveTimeBlockTimerSession };
    timer_rest: { session: ActiveTimeBlockTimerSession };
    timer_finished: { session: ActiveTimeBlockTimerSession };
    partial: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    interrupted: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    recovered: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    missed: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    past_exact: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    past_approximate: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    malformed: { tasks: TimeBlockTask[]; pastLogs: UnplannedTimeLog[] };
    offline_validation: {
      invalidBlockDrafts: Array<Record<string, unknown>>;
      invalidPastLogDrafts: Array<Record<string, unknown>>;
    };
  };
}

const ROOT = path.resolve(import.meta.dirname, '..');
const fixture: ContractFixture = JSON.parse(
  fs.readFileSync(path.join(ROOT, 'tests/fixtures/timeblocking-contract-v25.json'), 'utf8')
);

test('1. Shared contract v25 fixture verifies all 19+ canonical states, buffers, flexible windows, and validation edge cases', () => {
  assert.equal(fixture.schemaVersion, 1);
  assert.equal(fixture.storageVersion, 25);

  const opts = {
    todayStr: fixture.todayStr,
    selectedDate: fixture.todayStr,
    nowMinutes: fixture.nowMinutes,
  };

  // empty
  const emptyTimeline = buildHierarchicalDayTimeline(fixture.states.empty.tasks, opts);
  assert.equal(emptyTimeline.focalBlock, null);
  assert.equal(emptyTimeline.timelineEntries.length, 0);

  // current (plus scope variants)
  const curTask = fixture.states.current.tasks[0];
  const curDerived = deriveCanonicalBlockState(curTask, opts);
  assert.equal(curDerived.canonicalState, 'active');
  assert.equal(curDerived.displayStateKey, 'active');
  assert.equal(resolveEffectiveBlockTitle(curTask), 'Deep Architecture Draft');
  assert.equal(resolveEffectiveBlockDuration(curTask), 60);
  assert.equal(
    resolveEffectiveBlockTitle({ ...curTask, activeScopeVariant: 'minimum' }),
    'Outline 3 bullet points'
  );
  assert.equal(
    resolveEffectiveBlockDuration({ ...curTask, activeScopeVariant: 'stretch' }),
    90
  );

  // next & later
  assert.equal(deriveCanonicalBlockState(fixture.states.next.tasks[0], opts).canonicalState, 'scheduled');
  assert.equal(deriveCanonicalBlockState(fixture.states.later.tasks[0], opts).canonicalState, 'scheduled');

  // buffer semantics: protected vs flexible vs optional
  const bufProt = fixture.states.buffer_protected.tasks[0];
  const bufFlex = fixture.states.buffer_flexible.tasks[0];
  const bufOpt = fixture.states.buffer_optional.tasks[0];
  assert.equal(resolveBufferMeaning(bufProt), 'protected');
  assert.equal(formatBufferMeaningLabel(bufProt), 'Protected buffer');
  assert.equal(resolveBufferMeaning(bufFlex), 'flexible');
  assert.equal(formatBufferMeaningLabel(bufFlex), 'Flexible buffer');
  assert.equal(resolveBufferMeaning(bufOpt), 'optional');
  assert.equal(formatBufferMeaningLabel(bufOpt), 'Optional buffer');

  // flexible window
  const flexTask = fixture.states.flexible_window.tasks[0];
  const flexDerived = deriveCanonicalBlockState(flexTask, opts);
  assert.equal(flexDerived.displayStateKey, 'flexible');
  assert.ok(flexDerived.timeRangeLabel.startsWith('Flexible 12:00–15:00'));

  // conflict state
  const conflictTasks = fixture.states.conflict.tasks;
  const conflictReport = detectBlockDraftConflicts(
    [conflictTasks[0]],
    fixture.todayStr,
    '14:30',
    30,
    0,
    conflictTasks[1].id
  );
  assert.equal(conflictReport.hasOverlap, true);
  assert.equal(conflictReport.directConflicts.length, 1);

  // partial, interrupted, recovered, missed
  assert.equal(deriveCanonicalBlockState(fixture.states.partial.tasks[0], opts).displayStateKey, 'partial');
  assert.equal(deriveCanonicalBlockState(fixture.states.interrupted.tasks[0], opts).displayStateKey, 'paused');
  assert.equal(deriveCanonicalBlockState(fixture.states.recovered.tasks[1], opts).displayStateKey, 'recovered');
  assert.equal(deriveCanonicalBlockState(fixture.states.missed.tasks[0], opts).displayStateKey, 'missed');

  // timer fixture snapshots
  const nowMs = fixture.nowEpochMs;
  const activeSnap = computeSnapshot(fixture.states.timer_active.session, nowMs);
  assert.equal(activeSnap.phase, 'work');
  assert.equal(activeSnap.workSeconds, 600); // 300 accumulated + (1764843300 - 1764843000)

  const pausedSnap = computeSnapshot(fixture.states.timer_paused.session, nowMs);
  assert.equal(pausedSnap.phase, 'paused');
  assert.equal(pausedSnap.workSeconds, 600); // paused delta NOT counted as work
  assert.equal(pausedSnap.pausedSeconds, 240);

  const restSnap = computeSnapshot(fixture.states.timer_rest.session, nowMs);
  assert.equal(restSnap.phase, 'short_rest');
  assert.equal(restSnap.restSeconds, 180);

  const finSummary = finalizeSession(fixture.states.timer_finished.session, null, null, nowMs);
  assert.equal(finSummary.outcome, 'overran');
  assert.equal(finSummary.actualWorkMinutes, 30);

  // malformed slot quarantine & drop null id
  const cleaned1 = sanitizeCorruptBlockOrNull(fixture.states.malformed.tasks[0]);
  assert.ok(cleaned1);
  assert.equal(cleaned1.title, 'Untitled Block');
  assert.equal(cleaned1.estimatedDurationMinutes, 480);
  assert.equal(cleaned1.inTimeline, false);
  assert.equal(cleaned1.scheduledTime, '');
  const cleanedMissingId = sanitizeCorruptBlockOrNull(fixture.states.malformed.tasks[1]);
  assert.equal(cleanedMissingId, null);

  // offline validation checks for invalid block & past log drafts
  for (const badBlock of fixture.states.offline_validation.invalidBlockDrafts) {
    const titleOk = String(badBlock.title ?? '').trim().length > 0;
    const slotOk = !badBlock.inTimeline || isValidHHMM(String(badBlock.scheduledTime ?? ''));
    const durOk = Number(badBlock.durationMinutes ?? 0) >= 5;
    assert.equal(titleOk && slotOk && durOk, false, `Expected invalid block draft: ${JSON.stringify(badBlock)}`);
  }

  for (const badLog of fixture.states.offline_validation.invalidPastLogDrafts) {
    const err = validatePastTimeLogDraft({
      title: String(badLog.title ?? ''),
      category: 'admin',
      date: fixture.todayStr,
      timePrecision: (badLog.timePrecision as 'exact' | 'approximate') || 'approximate',
      startTime: String(badLog.startTime ?? ''),
      endTime: String(badLog.endTime ?? ''),
      timePeriod: 'anytime',
      origin: 'unscheduled',
      outcome: 'completed',
      durationMinutes: Number(badLog.durationMinutes ?? 0),
      partialCompletionPercent:
        typeof badLog.partialCompletionPercent === 'number'
          ? badLog.partialCompletionPercent
          : undefined,
    });
    assert.notEqual(err, null, `Expected invalid past log draft error: ${JSON.stringify(badLog)}`);
  }
});

test('2. TimeBlockTimerEngine handles work/pause/rest separation, monotonic clock, restart recovery, and ended guards', () => {
  const t0 = 1_764_840_000_000;
  let session = startSession({
    linkedBlockId: 'blk_1',
    title: 'System Refactor',
    category: 'deep-work',
    targetWorkMinutes: 25,
    shortRestMinutes: 5,
    nowEpochMs: t0,
  });

  // 10m of work via monotonic delta
  session = pauseSession(session, t0 + 600_000, 600);
  assert.equal(session.phase, 'paused');
  assert.equal(session.accumulatedWorkSeconds, 600);

  // 3m paused must not increment workSeconds
  const pausedSnap = computeSnapshot(session, t0 + 780_000, 180);
  assert.equal(pausedSnap.workSeconds, 600);
  assert.equal(pausedSnap.pausedSeconds, 180);

  session = resumeSession(session, t0 + 780_000, 180);
  assert.equal(session.phase, 'work');
  assert.equal(session.accumulatedPausedSeconds, 180);

  // Short rest & return to work
  session = startRestPhase(session, 'short_rest', 5, t0 + 1_080_000, 300);
  assert.equal(session.phase, 'short_rest');
  assert.equal(session.accumulatedWorkSeconds, 900);

  session = resumeWorkFromRest(session, t0 + 1_380_000, 300);
  assert.equal(session.phase, 'work');
  assert.equal(session.accumulatedRestSeconds, 300);

  // Extend & switch to smaller step
  session = extendWorkSession(session, 10, t0 + 1_380_000, 0);
  assert.equal(session.extensionMinutesTotal, 10);
  assert.equal(session.targetWorkSeconds, 35 * 60);

  session = logInterruption(session, 'Slack ping', true, t0 + 1_500_000, 120);
  assert.equal(session.interruptionsCount, 1);
  assert.equal(session.phase, 'paused');
  assert.deepEqual(session.interruptionLog, ['Slack ping']);

  session = switchToSmallerVersion(session, 15, 'Outline only', t0 + 1_560_000, 60);
  assert.equal(session.activeVariant, 'minimum');
  assert.equal(session.title, 'Outline only');
  assert.equal(session.targetWorkSeconds, 15 * 60);

  // Restart recovery clamps backward wall clock skew without throwing or negative deltas
  const futureAnchorSession: ActiveTimeBlockTimerSession = {
    ...session,
    phaseStartedAtEpochMs: t0 + 9_000_000,
  };
  const recovered = recoverSessionAfterRestart(futureAnchorSession, t0 + 2_000_000);
  assert.ok(recovered);
  assert.equal(recovered.recoveredFromRestart, true);
  assert.equal(recovered.accumulatedWorkSeconds, session.accumulatedWorkSeconds);

  // Ended sessions return null on recovery and remain unchanged on mutations
  const endedSession: ActiveTimeBlockTimerSession = { ...session, phase: 'ended' };
  assert.equal(recoverSessionAfterRestart(endedSession, t0 + 2_000_000), null);
  assert.equal(pauseSession(endedSession, t0 + 2_000_000).phase, 'ended');
  assert.equal(startRestPhase(endedSession, 'short_rest', 5, t0 + 2_000_000).phase, 'ended');
  assert.equal(extendWorkSession(endedSession, 5, t0 + 2_000_000).extensionMinutesTotal, session.extensionMinutesTotal);
});

test('3. Wave & Dial projection, conflict/buffer detection, midnight wrap, and Day Copy parity', () => {
  const today = '2026-12-04';
  const yesterday = '2026-12-03';
  const tomorrow = '2026-12-05';

  const tasks: TimeBlockTask[] = [
    {
      id: 'prev_midnight',
      title: 'Late Release',
      category: 'deep-work',
      estimatedDurationMinutes: 120,
      actualDurationMinutes: 120,
      scheduledTime: '23:00',
      plannedEndTime: '01:00',
      bufferMinutes: 15,
      date: yesterday,
      completed: false,
      completedAt: null,
      inTimeline: true,
      status: 'planned',
    },
    {
      id: 'today_wrap',
      title: 'Night Watch',
      category: 'admin',
      estimatedDurationMinutes: 90,
      actualDurationMinutes: 90,
      scheduledTime: '23:15',
      plannedEndTime: '00:45',
      date: today,
      completed: false,
      completedAt: null,
      inTimeline: true,
      status: 'planned',
    },
    {
      id: 'today_morning',
      title: 'Deep Focus',
      category: 'deep-work',
      estimatedDurationMinutes: 60,
      actualDurationMinutes: 60,
      scheduledTime: '09:00',
      plannedEndTime: '10:00',
      bufferMinutes: 15,
      date: today,
      completed: false,
      completedAt: null,
      inTimeline: true,
      status: 'planned',
    },
    {
      id: 'today_flex',
      title: 'Inbox Sweep',
      category: 'admin',
      estimatedDurationMinutes: 25,
      actualDurationMinutes: 25,
      scheduledTime: '',
      windowStart: '12:00',
      windowEnd: '15:00',
      isFlexible: true,
      date: today,
      completed: false,
      completedAt: null,
      inTimeline: true,
      status: 'planned',
    },
  ];

  // Buffer collision with morning 09:00–10:00 (+15m buffer -> 10:15)
  const bufCol = detectBlockDraftConflicts(tasks, today, '10:05', 25, 0);
  assert.equal(bufCol.hasOverlap, false);
  assert.equal(bufCol.hasBufferCollision, true);

  // Spillover conflict from yesterday's 23:00–01:00 (+15m buffer -> 01:15)
  const spillCol = detectBlockDraftConflicts(tasks, today, '00:30', 30, 0);
  assert.equal(spillCol.hasOverlap, true);

  // Wave & Dial projection with custom chapter labels
  const projection = buildWaveAndDialProjection(tasks, today, {
    todayStr: today,
    nowMinutes: 550,
    settings: {
      startHour: 6,
      endHour: 23,
      defaultBlockMinutes: 30,
      snapIntervalMinutes: 15,
      timeFormat: '24h',
      showQuarterLines: true,
      chapterLabels: {
        morning: 'Dawn Sprint',
        afternoon: 'Midday Flow',
        evening: 'Evening Wind-down',
      },
    },
  });

  assert.deepEqual(
    projection.timeline.timelinePeriods.map(p => p.label),
    ['Dawn Sprint', 'Midday Flow', 'Evening Wind-down']
  );
  // Dial slices should contain today_wrap split across midnight PLUS yesterday's midnight continuation
  const continuations = projection.dialSlices.filter(s => s.isMidnightContinuation);
  assert.equal(continuations.length, 2);
  assert.ok(projection.dialSlices.some(s => s.isFlexible));

  // Resize, combine, duplicate, copyDayPlan, recovery adaptation, pause/retire
  const resized = resizeTimeBlock(tasks, 'today_morning', 90);
  assert.equal(resized.find(t => t.id === 'today_morning')?.plannedEndTime, '10:30');

  const duped = duplicateTimeBlock(resized, 'today_morning', tomorrow, 1_764_850_000_000);
  assert.equal(duped.filter(t => t.date === tomorrow).length, 1);

  const combined = combineAdjacentBlocks(tasks, 'today_morning', 'today_flex');
  assert.equal(combined.length, tasks.length - 1);
  assert.equal(combined.find(t => t.id === 'today_morning')?.estimatedDurationMinutes, 85);

  const copied = copyDayPlan(tasks, today, tomorrow, { nowMs: 1_764_850_100_000 });
  assert.equal(copied.copiedCount, 3);
  const copiedAgain = copyDayPlan(copied.tasks, today, tomorrow, { nowMs: 1_764_850_200_000 });
  assert.equal(copiedAgain.copiedCount, 0);

  const rec = createRecoveryAdaptationBlock(tasks, 'today_morning', {
    useMinimumVariant: true,
    nowTimeStr: '10:30',
    todayStr: today,
    nowMs: 1_764_850_300_000,
  });
  assert.ok(rec.adapted);
  assert.equal(rec.adapted.adaptedFromBlockId, 'today_morning');
  assert.equal(rec.adapted.activeScopeVariant, 'minimum');
  assert.equal(rec.tasks.find(t => t.id === 'today_morning')?.outcome, 'replaced');

  const retired = pauseOrRetirePlanBlock(rec.tasks, 'today_flex', 'retire', 'Handled asynchronously');
  const retiredItem = retired.find(t => t.id === 'today_flex');
  assert.equal(retiredItem?.status, 'retired');
  assert.ok(retiredItem?.retiredAt);
});

test('4. Review insights summary and energy check-in formatting', () => {
  assert.equal(formatEnergyCheckInLabel('low'), 'Low');
  assert.equal(formatEnergyCheckInLabel('steady'), 'Steady');
  assert.equal(formatEnergyCheckInLabel('high'), 'High');
  assert.equal(formatEnergyCheckInLabel('prefer_not_to_say'), 'Prefer not to say');
  assert.equal(formatEnergyCheckInLabel(undefined), 'Not noted');

  const tasks: TimeBlockTask[] = [
    ...fixture.states.current.tasks,
    ...fixture.states.partial.tasks,
    ...fixture.states.recovered.tasks,
    ...fixture.states.missed.tasks,
  ];
  const pastLogs: UnplannedTimeLog[] = [
    ...fixture.states.past_exact.pastLogs,
    ...fixture.states.past_approximate.pastLogs,
  ];

  const summary = computeReviewInsightsSummary(tasks, pastLogs, fixture.todayStr, {
    todayStr: fixture.todayStr,
    nowMinutes: fixture.nowMinutes,
  });

  assert.equal(summary.exactLogsCount, 1);
  assert.equal(summary.approximateLogsCount, 1);
  assert.equal(summary.energyPairs.length, 2);
  assert.equal(summary.energyPairs[0].before, 'Steady');
  assert.equal(summary.energyPairs[0].after, 'High');
  assert.ok(summary.frictionPatterns.some(f => f.tag === 'urgent_request' && f.count === 1));
  assert.ok(summary.recoveryDecisions.some(d => d.includes('Refactor 1 module only')));
  assert.deepEqual(summary.nextAdjustments, ['Reserve 30m afternoon buffer']);
});

test('5. Time Blocking UI parity components uphold Ink & Ember and mobile target invariants', () => {
  const files = [
    'src/components/timeblocking/TimeBlockingWaveAndDial.tsx',
    'src/components/timeblocking/FocusSessionModal.tsx',
    'src/components/timeblocking/TimeBlockEditSheet.tsx',
    'src/components/timeblocking/BetaTimeBlockAgenda.tsx',
    'src/components/timeblocking/TimeBlockingReviewAndWeek.tsx',
    'src/components/timeblocking/TimeBlockingView.tsx',
  ];

  for (const rel of files) {
    const src = fs.readFileSync(path.join(ROOT, rel), 'utf8');
    assert.equal(/bg-gradient-/.test(src), false, `${rel} must not use bg-gradient-`);
    assert.equal(/backdrop-blur/.test(src), false, `${rel} must not use backdrop-blur`);
    assert.equal(/animate-(pulse|bounce|ping)/.test(src), false, `${rel} must not use animate-pulse/bounce/ping`);
    assert.equal(/\bborder-l-[24]\b/.test(src), false, `${rel} must not use border-l-2/border-l-4`);
    assert.equal(/\bfont-black\b/.test(src), false, `${rel} must not use font-black`);
    assert.ok(/min-h-\[44px\]/.test(src), `${rel} must have >=44px touch targets`);
    assert.ok(src.includes('tabular-nums'), `${rel} must use tabular-nums`);
  }

  const viewSrc = fs.readFileSync(path.join(ROOT, 'src/components/timeblocking/TimeBlockingView.tsx'), 'utf8');
  assert.ok(viewSrc.includes("preferredCanvasMode || 'wave'"), 'Plan tab must default to Wave Horizon');
  assert.ok(viewSrc.includes('Copy Day → Next'), 'Plan tab must include Copy Day -> Next');
});
