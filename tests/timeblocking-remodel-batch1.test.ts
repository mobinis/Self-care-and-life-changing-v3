import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import type { TimeBlockTask } from '../src/types';
import {
  deriveCanonicalBlockState,
  buildHierarchicalDayTimeline,
  findNextFreeTimeSlot,
  createTimeBlockTask,
  startTimeBlock,
  pauseTimeBlock,
  resumeTimeBlock,
  completeOrReopenTimeBlock,
  skipTimeBlock,
  rescheduleTimeBlock,
} from '../src/utils/timeBlockLifecycle';
import { syncTimeBlockingToAppState } from '../src/utils/timeBlockingEngine';
import { SeedData } from '../src/data/seedData';
import { storagePersistence } from '../src/services/storagePersistence';

const TODAY = '2026-12-01';
const NOW_MIN = 10 * 60 + 15; // 10:15 AM

const makeTask = (overrides: Partial<TimeBlockTask> = {}): TimeBlockTask => ({
  id: 'tb_base',
  title: 'Base Block',
  category: 'deep-work',
  estimatedDurationMinutes: 30,
  actualDurationMinutes: 30,
  scheduledTime: '11:00',
  plannedEndTime: '11:30',
  date: TODAY,
  completed: false,
  completedAt: null,
  inTimeline: true,
  ...overrides,
});

test('1. deriveCanonicalBlockState distinguishes all 6 states clearly', () => {
  const scheduled = deriveCanonicalBlockState(
    makeTask({ id: 's1', scheduledTime: '14:00', plannedEndTime: '14:45' }),
    { todayStr: TODAY, selectedDate: TODAY, nowMinutes: NOW_MIN }
  );
  assert.equal(scheduled.canonicalState, 'scheduled');
  assert.equal(scheduled.stateLabel, 'Scheduled');

  const activeByWindow = deriveCanonicalBlockState(
    makeTask({ id: 'a1', scheduledTime: '10:00', plannedEndTime: '10:30' }),
    { todayStr: TODAY, selectedDate: TODAY, nowMinutes: NOW_MIN }
  );
  assert.equal(activeByWindow.canonicalState, 'active');

  const activeByManualStart = deriveCanonicalBlockState(
    makeTask({ id: 'a2', scheduledTime: '16:00', plannedEndTime: '16:30', status: 'inProgress' }),
    { todayStr: TODAY, selectedDate: TODAY, nowMinutes: NOW_MIN }
  );
  assert.equal(activeByManualStart.canonicalState, 'active');

  const completed = deriveCanonicalBlockState(
    makeTask({ id: 'c1', completed: true, status: 'done', outcome: 'completed' }),
    { todayStr: TODAY, selectedDate: TODAY, nowMinutes: NOW_MIN }
  );
  assert.equal(completed.canonicalState, 'completed');

  const skipped = deriveCanonicalBlockState(
    makeTask({ id: 'sk1', status: 'skipped', outcome: 'skipped' }),
    { todayStr: TODAY, selectedDate: TODAY, nowMinutes: NOW_MIN }
  );
  assert.equal(skipped.canonicalState, 'skipped');

  const missed = deriveCanonicalBlockState(
    makeTask({ id: 'm1', scheduledTime: '08:00', plannedEndTime: '08:45' }),
    { todayStr: TODAY, selectedDate: TODAY, nowMinutes: NOW_MIN }
  );
  assert.equal(missed.canonicalState, 'missed');

  const unscheduled = deriveCanonicalBlockState(
    makeTask({ id: 'u1', inTimeline: false, scheduledTime: '' }),
    { todayStr: TODAY, selectedDate: TODAY, nowMinutes: NOW_MIN }
  );
  assert.equal(unscheduled.canonicalState, 'unscheduled');
});

test('2. buildHierarchicalDayTimeline groups Morning/Afternoon/Evening, finds focal & next, recovery, unscheduled, and archive', () => {
  const tasks: TimeBlockTask[] = [
    makeTask({ id: 'done1', title: 'Morning Hydration', scheduledTime: '07:00', plannedEndTime: '07:15', completed: true, status: 'done' }),
    makeTask({ id: 'miss1', title: 'Missed Reading', scheduledTime: '08:30', plannedEndTime: '09:00' }),
    makeTask({ id: 'act1', title: 'Deep Feature Sprint', scheduledTime: '10:00', plannedEndTime: '10:45', status: 'inProgress' }),
    makeTask({ id: 'next1', title: 'Lunch Walk', scheduledTime: '12:30', plannedEndTime: '13:00' }),
    makeTask({ id: 'eve1', title: 'Evening Shutdown', scheduledTime: '19:00', plannedEndTime: '19:20' }),
    makeTask({ id: 'skip1', title: 'Skipped Call', scheduledTime: '15:00', plannedEndTime: '15:30', status: 'skipped', outcome: 'skipped' }),
    makeTask({ id: 'pool1', title: 'Organize Notes', inTimeline: false, scheduledTime: '' }),
  ];

  const model = buildHierarchicalDayTimeline(tasks, {
    selectedDate: TODAY,
    todayStr: TODAY,
    nowMinutes: NOW_MIN,
    lowEnergyMode: false,
  });

  assert.equal(model.focalBlock?.block.id, 'act1');
  assert.equal(model.upNextAfterFocal?.block.id, 'next1');
  assert.deepEqual(
    model.recoveryBlocks.map(r => r.block.id),
    ['miss1']
  );
  assert.deepEqual(
    model.timelinePeriods.map(p => p.key),
    ['morning', 'afternoon', 'evening']
  );
  assert.deepEqual(
    model.unscheduledBlocks.map(u => u.block.id),
    ['pool1']
  );
  assert.deepEqual(
    model.archiveBlocks.map(a => a.block.id).sort(),
    ['done1', 'skip1']
  );
  assert.equal(model.counts.completed, 1);
  assert.equal(model.counts.skipped, 1);
  assert.equal(model.counts.missed, 1);
  assert.equal(model.counts.active, 1);
  assert.equal(model.counts.scheduled, 2);
  assert.equal(model.counts.unscheduled, 1);
});

test('3. Minimal-friction quick create places blocks in next_free gap, now, or unscheduled without overlapping', () => {
  const existing: TimeBlockTask[] = [
    makeTask({ id: 'b1', scheduledTime: '10:15', plannedEndTime: '11:00' }),
  ];

  const freeSlot = findNextFreeTimeSlot(existing, TODAY, 25, {
    todayStr: TODAY,
    nowMinutes: NOW_MIN,
  });
  assert.equal(freeSlot?.startTime, '11:00');
  assert.equal(freeSlot?.endTime, '11:25');

  const resFree = createTimeBlockTask(existing, {
    title: 'Draft Outline',
    date: TODAY,
    durationMinutes: 25,
    placement: 'next_free',
    nowMinutes: NOW_MIN,
    todayStr: TODAY,
  });
  assert.equal(resFree.created.scheduledTime, '11:00');
  assert.equal(resFree.created.inTimeline, true);

  const resNow = createTimeBlockTask(resFree.tasks, {
    title: 'Urgent Check',
    date: TODAY,
    durationMinutes: 15,
    placement: 'now',
    nowMinutes: NOW_MIN,
    todayStr: TODAY,
  });
  assert.equal(resNow.created.status, 'inProgress');
  assert.equal(resNow.created.scheduledTime, '10:15');

  const resPool = createTimeBlockTask(resNow.tasks, {
    title: 'Someday Cleanup',
    date: TODAY,
    durationMinutes: 30,
    placement: 'unscheduled',
  });
  assert.equal(resPool.created.inTimeline, false);
  assert.equal(resPool.created.scheduledTime, '');
});

test('4. Full lifecycle: start -> pause -> resume -> complete -> reopen -> skip -> non-cascading reschedule', () => {
  const sibling = makeTask({ id: 'sib', title: 'Anchor Meeting', scheduledTime: '14:00', plannedEndTime: '14:30' });
  const target = makeTask({ id: 'tgt', title: 'Write Docs', scheduledTime: '11:00', plannedEndTime: '11:30' });
  let list = [target, sibling];

  list = startTimeBlock(list, 'tgt', { nowTimeStr: '10:20', todayStr: TODAY });
  assert.equal(list.find(t => t.id === 'tgt')?.status, 'inProgress');

  list = pauseTimeBlock(list, 'tgt', 'Stepped away');
  const paused = list.find(t => t.id === 'tgt')!;
  assert.equal(paused.status, 'paused');
  assert.equal(
    deriveCanonicalBlockState(paused, { todayStr: TODAY, selectedDate: TODAY, nowMinutes: NOW_MIN }).isPaused,
    true
  );

  list = resumeTimeBlock(list, 'tgt', { nowTimeStr: '10:35', todayStr: TODAY });
  assert.equal(list.find(t => t.id === 'tgt')?.status, 'inProgress');

  const doneRes = completeOrReopenTimeBlock(list, 'tgt', '2026-12-01T11:00:00Z');
  assert.equal(doneRes.becameCompleted, true);
  assert.equal(doneRes.tasks.find(t => t.id === 'tgt')?.completed, true);

  const reopenRes = completeOrReopenTimeBlock(doneRes.tasks, 'tgt');
  assert.equal(reopenRes.becameCompleted, false);
  assert.equal(reopenRes.tasks.find(t => t.id === 'tgt')?.completed, false);

  list = skipTimeBlock(reopenRes.tasks, 'tgt');
  assert.equal(list.find(t => t.id === 'tgt')?.status, 'skipped');

  // Reschedule +30m and tomorrow without moving sibling
  list = rescheduleTimeBlock(list, 'tgt', { mode: 'offset_minutes', offsetMinutes: 30, todayStr: TODAY });
  assert.equal(list.find(t => t.id === 'tgt')?.scheduledTime, '11:30');
  assert.equal(list.find(t => t.id === 'sib')?.scheduledTime, '14:00');

  list = rescheduleTimeBlock(list, 'tgt', { mode: 'tomorrow', todayStr: TODAY });
  assert.equal(list.find(t => t.id === 'tgt')?.date, '2026-12-02');
  assert.equal(list.find(t => t.id === 'sib')?.date, TODAY);
  assert.equal(list.find(t => t.id === 'sib')?.scheduledTime, '14:00');

  // Recover missed block to 15m step
  list = rescheduleTimeBlock(list, 'tgt', { mode: 'recover_15m', startTime: '11:45', todayStr: TODAY });
  const recovered = list.find(t => t.id === 'tgt')!;
  assert.equal(recovered.estimatedDurationMinutes, 15);
  assert.equal(recovered.status, 'inProgress');
});

test('5. Preserves compatibility with existing AppState sync and checksum-verified backup round-trip without schema migration', async () => {
  const store: Record<string, string> = {};
  const origWin = (globalThis as any).window;
  (globalThis as any).window = {
    localStorage: {
      getItem: (k: string) => store[k] ?? null,
      setItem: (k: string, v: string) => { store[k] = String(v); },
      removeItem: (k: string) => { delete store[k]; },
      clear: () => { for (const k of Object.keys(store)) delete store[k]; },
    },
  };
  (globalThis as any).localStorage = (globalThis as any).window.localStorage;

  try {
    const baseState = SeedData.createInitialState();
    const { tasks } = createTimeBlockTask([], {
      title: 'Portable Block',
      date: TODAY,
      durationMinutes: 25,
      placement: 'specific_time',
      startTime: '11:00',
    });
    const pausedTasks = pauseTimeBlock(tasks, tasks[0].id);
    const synced = syncTimeBlockingToAppState(pausedTasks, baseState);
    assert.equal(synced.v, baseState.v);

    const backupJson = storagePersistence.exportBackup('selfcare_hero', synced);
    const restored = await storagePersistence.importBackup('selfcare_hero', backupJson);
    assert.equal(restored.timeBlocks?.length, 1);
    assert.equal(restored.timeBlocks?.[0].title, 'Portable Block');
    assert.equal(restored.timeBlocks?.[0].status, 'paused');
  } finally {
    (globalThis as any).window = origWin;
    delete (globalThis as any).localStorage;
  }
});

test('6. Remodeled Time Blocking UI modules uphold Ink & Ember and mobile accessibility invariants', () => {
  const root = path.resolve(import.meta.dirname, '..');
  const files = [
    'src/components/timeblocking/BetaTimeBlockAgenda.tsx',
    'src/components/timeblocking/TimeBlockEditSheet.tsx',
    'src/components/timeblocking/TimeBlockingView.tsx',
  ];

  for (const rel of files) {
    const src = fs.readFileSync(path.join(root, rel), 'utf8');
    assert.equal(/bg-gradient-/.test(src), false, `${rel} must not use bg-gradient-`);
    assert.equal(/backdrop-blur/.test(src), false, `${rel} must not use backdrop-blur`);
    assert.equal(/animate-(pulse|bounce|ping)/.test(src), false, `${rel} must not use animate-pulse/bounce/ping`);
    assert.equal(/\bborder-l-[24]\b/.test(src), false, `${rel} must not use thick left border stripes`);
    assert.equal(/\bfont-black\b/.test(src), false, `${rel} must not use font-black`);
    assert.ok(/min-h-\[44px\]/.test(src), `${rel} must enforce >=44px touch targets`);
    assert.ok(src.includes('tabular-nums'), `${rel} must use tabular-nums`);
  }
});

test('7. Time Blocking Slice 1 web preview aligns with native Now / Plan / Review architecture', () => {
  const root = path.resolve(import.meta.dirname, '..');
  const viewSrc = fs.readFileSync(path.join(root, 'src/components/timeblocking/TimeBlockingView.tsx'), 'utf8');
  const agendaSrc = fs.readFileSync(path.join(root, 'src/components/timeblocking/BetaTimeBlockAgenda.tsx'), 'utf8');
  assert.ok(viewSrc.includes("type MainViewTab = 'now' | 'plan' | 'review'"));
  assert.ok(viewSrc.includes('reviewScope'));
  assert.ok(viewSrc.includes('Day Summary'));
  assert.ok(viewSrc.includes('Week & 28-Day Patterns'));
  assert.ok(viewSrc.includes('Log past time'));
  assert.ok(viewSrc.includes('Now-first Practice Rail'));
  assert.ok(viewSrc.includes('Flexible Day Rail'));
  assert.ok(viewSrc.includes('Honest Review Ledger'));
  assert.ok(agendaSrc.includes('Active Session Focus'));
  assert.ok(agendaSrc.includes('Finish'));
  assert.ok(agendaSrc.includes('Recover 15m'));
  assert.ok(agendaSrc.includes('Move slot'));
  assert.ok(agendaSrc.includes('Let go'));
});
