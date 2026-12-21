/// <reference types="node" />
import assert from 'node:assert/strict';
import test from 'node:test';
import {
  buildJournalSubmission,
  countCompletedWorkoutSets,
  normalizeReminderTime,
  splitTimeBlockPure,
} from '../actionValidationEngine';
import type { TimeBlockTask, WorkoutExerciseLog } from '../../types';

function makeBlock(overrides: Partial<TimeBlockTask> = {}): TimeBlockTask {
  return {
    id: 'blk_1',
    title: 'Deep Reading',
    category: 'learning',
    estimatedDurationMinutes: 60,
    actualDurationMinutes: 60,
    scheduledTime: '09:00',
    plannedEndTime: '10:00',
    date: '2026-12-20',
    completed: false,
    status: 'planned',
    inTimeline: true,
    energy: 'deep',
    scopeVariant: 'standard',
    checklist: [],
    ...overrides,
  };
}

test('W-BUG-04: buildJournalSubmission isolates cbt_reframe from leftover Daily Note text', () => {
  const emptyReframeWithDailyDraft = buildJournalSubmission({
    entryType: 'cbt_reframe',
    text: 'Hidden text from daily note tab',
    thoughtAuto: '   ',
    thoughtBalanced: '',
  });
  assert.equal(emptyReframeWithDailyDraft.ok, false);

  const missingBalanced = buildJournalSubmission({
    entryType: 'cbt_reframe',
    text: 'Hidden text from daily note tab',
    thoughtAuto: 'I always miss deadlines',
    thoughtBalanced: '   ',
  });
  assert.equal(missingBalanced.ok, false);

  const missingAuto = buildJournalSubmission({
    entryType: 'cbt_reframe',
    text: 'Hidden text from daily note tab',
    thoughtAuto: '',
    thoughtBalanced: 'I delivered 4 milestones this month.',
  });
  assert.equal(missingAuto.ok, false);

  const validReframe = buildJournalSubmission({
    entryType: 'cbt_reframe',
    text: 'Should be ignored',
    thoughtAuto: ' I am behind ',
    thoughtBalanced: ' One step at a time builds momentum ',
  });
  assert.deepEqual(validReframe, {
    ok: true,
    content: 'Automatic thought: I am behind | Balanced view: One step at a time builds momentum',
  });

  const emptyDaily = buildJournalSubmission({
    entryType: 'daily_reflection',
    text: '   \n\t ',
    thoughtAuto: 'Not used here',
    thoughtBalanced: 'Not used here',
  });
  assert.equal(emptyDaily.ok, false);

  const validDaily = buildJournalSubmission({
    entryType: 'gratitude',
    text: '  Quiet morning walk  ',
    thoughtAuto: '',
    thoughtBalanced: '',
  });
  assert.deepEqual(validDaily, { ok: true, content: 'Quiet morning walk' });
});

test('W-BUG-10: normalizeReminderTime validates strict 24h HH:mm bounds', () => {
  assert.deepEqual(normalizeReminderTime('00:00'), { ok: true, time: '00:00' });
  assert.deepEqual(normalizeReminderTime(' 23:59 '), { ok: true, time: '23:59' });
  assert.equal(normalizeReminderTime('25:00').ok, false);
  assert.equal(normalizeReminderTime('09:75').ok, false);
  assert.equal(normalizeReminderTime('9:00').ok, false);
  assert.equal(normalizeReminderTime('abc').ok, false);
  assert.equal(normalizeReminderTime('').ok, false);
});

test('W-BUG-10: splitTimeBlockPure resets completed state and clamps past-midnight splits', () => {
  const completedLate = makeBlock({
    id: 'blk_late',
    estimatedDurationMinutes: 40,
    actualDurationMinutes: 40,
    scheduledTime: '23:40',
    plannedEndTime: '23:59',
    completed: true,
    status: 'completed',
  });

  const lateSplit = splitTimeBlockPure([completedLate], 'blk_late', 'blk_late_2', 1700000000000);
  assert.equal(lateSplit.changed, true);
  assert.equal(lateSplit.blocks.length, 2);

  const [part1, part2] = lateSplit.blocks;
  assert.equal(part1.completed, false);
  assert.equal(part1.status, 'planned');
  assert.equal(part2.completed, false);
  assert.equal(part2.status, 'planned');
  assert.equal(part1.estimatedDurationMinutes, 20);
  assert.equal(part2.estimatedDurationMinutes, 20);
  // Clamped safely to 23:59 without wrapping past midnight to 00:xx
  assert.equal(part1.plannedEndTime, '23:59');
  assert.equal(part2.scheduledTime, '23:59');
  assert.equal(part2.plannedEndTime, '23:59');

  const shortBlk = makeBlock({ id: 'blk_short', estimatedDurationMinutes: 25 });
  const shortSplit = splitTimeBlockPure([shortBlk], 'blk_short', 'blk_short_2', 1700000000000);
  assert.equal(shortSplit.changed, false);
  assert.equal(shortSplit.blocks.length, 1);

  const normalBlk = makeBlock({ id: 'blk_norm', estimatedDurationMinutes: 55, scheduledTime: '14:00' });
  const normalSplit = splitTimeBlockPure([normalBlk], 'blk_norm', 'blk_norm_2', 1700000000000);
  assert.equal(normalSplit.changed, true);
  assert.equal(normalSplit.blocks[0].estimatedDurationMinutes, 27);
  assert.equal(normalSplit.blocks[0].plannedEndTime, '14:27');
  assert.equal(normalSplit.blocks[1].estimatedDurationMinutes, 28);
  assert.equal(normalSplit.blocks[1].scheduledTime, '14:27');
  assert.equal(normalSplit.blocks[1].plannedEndTime, '14:55');
});

test('W-BUG-11: countCompletedWorkoutSets counts only completed sets with >0 reps', () => {
  const logs: WorkoutExerciseLog[] = [
    {
      exerciseId: 'ex_1',
      exerciseName: 'Push-Ups',
      pattern: 'push',
      sets: [
        { setNumber: 1, reps: 0, weightKg: 0, isCompleted: true },
        { setNumber: 2, reps: 15, weightKg: 0, isCompleted: false },
        { setNumber: 3, reps: 12, weightKg: 0, isCompleted: true },
      ],
    },
  ];
  assert.equal(countCompletedWorkoutSets(logs), 1);
  assert.equal(countCompletedWorkoutSets([]), 0);
});
