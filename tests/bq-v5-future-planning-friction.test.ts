import test from 'node:test';
import assert from 'node:assert/strict';
import {
  calculateAdvanceReminderTimestamp,
  formatOffsetLabel,
  createDefaultAdvanceOffsets
} from '../src/utils/horizonPlanningEngine';
import { analyzeFrictionPatterns } from '../src/utils/analytics';
import { AdvanceOffsetUnit, FrictionReason, FrictionLogEntry } from '../src/types';

test('calculateAdvanceReminderTimestamp computes exact past offset timestamps', () => {
  // Target: 2026-12-15 10:00:00 UTC
  const targetDate = new Date('2026-12-15T10:00:00Z');
  const targetMs = targetDate.getTime();

  // 1 month before
  const oneMonthBefore = calculateAdvanceReminderTimestamp(targetMs, 1, 'months');
  const dMonth = new Date(oneMonthBefore);
  assert.equal(dMonth.getMonth(), targetDate.getMonth() - 1);
  assert.equal(dMonth.getDate(), targetDate.getDate());

  // 1 week before
  const oneWeekBefore = calculateAdvanceReminderTimestamp(targetMs, 1, 'weeks');
  assert.equal(targetMs - oneWeekBefore, 7 * 24 * 60 * 60 * 1000);

  // 3 days before
  const threeDaysBefore = calculateAdvanceReminderTimestamp(targetMs, 3, 'days');
  assert.equal(targetMs - threeDaysBefore, 3 * 24 * 60 * 60 * 1000);

  // 2 hours before
  const twoHoursBefore = calculateAdvanceReminderTimestamp(targetMs, 2, 'hours');
  assert.equal(targetMs - twoHoursBefore, 2 * 60 * 60 * 1000);
});

test('formatOffsetLabel produces readable labels for singular and plural', () => {
  assert.equal(formatOffsetLabel(1, 'months'), '1 month before');
  assert.equal(formatOffsetLabel(2, 'months'), '2 months before');
  assert.equal(formatOffsetLabel(1, 'weeks'), '1 week before');
  assert.equal(formatOffsetLabel(3, 'days'), '3 days before');
  assert.equal(formatOffsetLabel(2, 'hours'), '2 hours before');
});

test('createDefaultAdvanceOffsets creates standard multi-tiered ladder', () => {
  const defaults = createDefaultAdvanceOffsets();
  assert.equal(defaults.length, 5);

  const units = defaults.map(d => d.offsetUnit);
  assert.ok(units.includes('months'));
  assert.ok(units.includes('weeks'));
  assert.ok(units.includes('days'));
  assert.ok(units.includes('hours'));

  const hardAlarms = defaults.filter(d => d.intensity === 'hard');
  assert.ok(hardAlarms.length >= 2, 'Default ladder contains high-urgency alarms for 1d and 2h');
});

test('Friction log entry model enforces structured categories', () => {
  const log: FrictionLogEntry = {
    id: 'fric_123',
    taskId: 'task_abc',
    taskTitle: 'Cook healthy dinner',
    reason: 'low_energy',
    actionTaken: 'snooze',
    snoozeDurationMinutes: 15,
    timestamp: Date.now()
  };

  assert.equal(log.reason, 'low_energy');
  assert.equal(log.actionTaken, 'snooze');
  assert.equal(log.snoozeDurationMinutes, 15);
});

test('analyzeFrictionPatterns ranks dominant blockers, snooze/miss counts, and recommendations', () => {
  const empty = analyzeFrictionPatterns([]);
  assert.equal(empty.totalLogs, 0);
  assert.equal(empty.topReason, null);

  const morningTs = new Date(2026, 10, 13, 9, 30, 0).getTime();
  const sample: FrictionLogEntry[] = [
    { id: '1', taskId: 'a', taskTitle: 'Workout', reason: 'low_energy', actionTaken: 'snooze', snoozeDurationMinutes: 15, timestamp: morningTs },
    { id: '2', taskId: 'b', taskTitle: 'Deep Read', reason: 'low_energy', actionTaken: 'miss', timestamp: morningTs + 60000 },
    { id: '3', taskId: 'c', taskTitle: 'Cook', reason: 'unclear_steps', actionTaken: 'snooze', snoozeDurationMinutes: 5, timestamp: morningTs + 120000 }
  ];

  const stats = analyzeFrictionPatterns(sample);
  assert.equal(stats.totalLogs, 3);
  assert.equal(stats.snoozeCount, 2);
  assert.equal(stats.missCount, 1);
  assert.equal(stats.topReason?.reason, 'low_energy');
  assert.equal(stats.topReason?.percentage, 67);
  assert.equal(stats.peakWindow, 'morning');
  assert.ok(stats.recommendation.toLowerCase().includes('mvd'));
});
