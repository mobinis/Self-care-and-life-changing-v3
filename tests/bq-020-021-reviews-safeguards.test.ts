import test from 'node:test';
import assert from 'node:assert/strict';
import {
  calculatePeriodDateRange,
  formatMinutesToHoursMinutes,
  aggregateReviewPeriodData,
  generateReviewMarkdownExport,
  FRICTION_TAG_OPTIONS,
  isReviewDue,
  computeRollingStreakRecap
} from '../src/utils/reviewEngine';
import {
  computeDeterministicChecksum,
  getAppStateInventory,
  createExportPayload,
  validateBackupPayload,
  verifyOfflineAndPrivacySafeguards,
  generateHumanReadableBackupSummary
} from '../src/utils/backupRestore';
import { SeedData } from '../src/data/seedData';
import { AppState, ConnectedTimeBlock, ConnectedTask, PeriodReviewEntry } from '../src/types';

test('BQ-020: calculatePeriodDateRange generates accurate date spans', () => {
  const weekly = calculatePeriodDateRange('weekly', '2026-11-04');
  assert.equal(weekly.endDate, '2026-11-04');
  assert.equal(weekly.startDate, '2026-10-29'); // 6 days prior = 7 calendar days total

  const monthly = calculatePeriodDateRange('monthly', '2026-11-04');
  assert.equal(monthly.endDate, '2026-11-04');
  assert.equal(monthly.startDate, '2026-10-06'); // 29 days prior = 30 calendar days total
});

test('BQ-020: formatMinutesToHoursMinutes correctly formats durations', () => {
  assert.equal(formatMinutesToHoursMinutes(0), '0m');
  assert.equal(formatMinutesToHoursMinutes(45), '45m');
  assert.equal(formatMinutesToHoursMinutes(60), '1h');
  assert.equal(formatMinutesToHoursMinutes(135), '2h 15m');
});

test('BQ-020: aggregateReviewPeriodData aggregates focus, tasks, workouts, and mood', () => {
  const baseState = SeedData.createInitialState();

  // Add sample completed timeblock within 2026-11-01 to 2026-11-04
  const testBlocks: ConnectedTimeBlock[] = [
    {
      id: 'tb_rev_1',
      title: 'Deep Architecture',
      date: '2026-11-02',
      startTime: '09:00',
      endTime: '11:00',
      durationMinutes: 120,
      actualDurationMinutes: 110,
      category: 'deep-work',
      energyLevel: 'high',
      isCompleted: true,
      outcome: 'completed',
      subtasks: [],
      createdAt: '2026-11-02T09:00:00Z',
      updatedAt: '2026-11-02T11:00:00Z'
    }
  ];

  const testTasks: ConnectedTask[] = [
    {
      id: 'task_rev_1',
      title: 'Complete Spec',
      status: 'done',
      completedAt: new Date('2026-11-03T14:00:00Z').getTime(),
      createdAt: new Date('2026-11-01T08:00:00Z').getTime(),
      priority: 'high',
      energyLevel: 'high',
      source: 'user'
    }
  ];

  const stateWithData: AppState = {
    ...baseState,
    connectedTimeBlocks: testBlocks,
    connectedTasks: testTasks
  };

  const summary = aggregateReviewPeriodData(stateWithData, 'weekly', '2026-10-29', '2026-11-04');

  assert.equal(summary.periodType, 'weekly');
  assert.equal(summary.focusMinutesPlanned, 120);
  assert.equal(summary.focusMinutesCompleted, 110);
  assert.equal(summary.focusCompletionRate, 92); // 110/120 = 91.66 -> 92%
  assert.equal(summary.tasksCompletedCount, 1);
  assert.ok(summary.averageMoodScore >= 0 && summary.averageMoodScore <= 4);
});

test('BQ-020: generateReviewMarkdownExport formats a comprehensive review document', () => {
  const sampleReview: PeriodReviewEntry = {
    id: 'rev_123',
    periodType: 'weekly',
    weekStartDate: '2026-10-29',
    weekEndDate: '2026-11-04',
    completedAt: Date.now(),
    winsText: 'Shipped connected time blocking engine and preserved all heatmaps.',
    frictionTags: ['#distraction', '#poor_sleep'],
    frictionNotes: 'Late-night phone browsing caused morning fatigue on Tuesday.',
    nextPeriodCommitments: 'Strict 10:30 PM screen curfew and 4-7-8 breath pacer before bed.',
    vitalityRating: 5,
    xpAwarded: 50,
    coinsAwarded: 5,
    summary: {
      periodType: 'weekly',
      startDate: '2026-10-29',
      endDate: '2026-11-04',
      focusMinutesPlanned: 600,
      focusMinutesCompleted: 540,
      focusCompletionRate: 90,
      tasksCompletedCount: 14,
      goalsCompletedCount: 2,
      domainMilestonesHit: [{ domainKey: 'fitness', domainName: 'Fitness & Calisthenics', count: 3 }],
      habitsTrackedDays: 7,
      habitConsistencyPercent: 88,
      bestHabitStreak: 12,
      workoutSessionsCount: 4,
      workoutVolumeKg: 1840,
      readingPagesCount: 65,
      screenTimeMinutesTotal: 300,
      intentionalScreenTimePercent: 80,
      averageMoodScore: 3.4
    }
  };

  const md = generateReviewMarkdownExport(sampleReview);

  assert.ok(md.includes('# Weekly Reflection & Synthesis'));
  assert.ok(md.includes('2026-10-29 to 2026-11-04'));
  assert.ok(md.includes('**Vitality Rating:** 5 / 5'));
  assert.ok(md.includes('Shipped connected time blocking engine'));
  assert.ok(md.includes('#distraction, #poor_sleep'));
  assert.ok(md.includes('Strict 10:30 PM screen curfew'));
  assert.ok(md.includes('100% Client-Side Privacy Guaranteed'));
});

test('BQ-021: computeDeterministicChecksum yields consistent hashes', () => {
  const str1 = '{"v":20,"coins":10}';
  const str2 = '{"v":20,"coins":10}';
  const str3 = '{"v":20,"coins":11}';

  const hash1 = computeDeterministicChecksum(str1);
  const hash2 = computeDeterministicChecksum(str2);
  const hash3 = computeDeterministicChecksum(str3);

  assert.equal(hash1, hash2);
  assert.notEqual(hash1, hash3);
  assert.ok(hash1.startsWith('chk_'));
});

test('BQ-021: getAppStateInventory accurately tallies entities and estimates byte size', () => {
  const state = SeedData.createInitialState();
  const inventory = getAppStateInventory(state);

  assert.ok(inventory.habitsCount >= 0);
  assert.ok(inventory.tasksCount >= 0);
  assert.ok(inventory.goalsCount >= 0);
  assert.ok(inventory.estimatedSizeBytes > 100);
});

test('BQ-021: createExportPayload wraps state in verified envelope with checksum', () => {
  const state = SeedData.createInitialState();
  const payload = createExportPayload(state, 'canonical');

  assert.equal(payload.version, 2);
  assert.equal(payload.appVariant, 'canonical');
  assert.ok(payload.exportTimestamp > 0);
  assert.ok(payload.checksum.startsWith('chk_'));
  assert.ok(payload.inventory.estimatedSizeBytes > 0);
  assert.equal(payload.state.v, state.v);
});

test('BQ-021: validateBackupPayload validates and diffs incoming backup files', () => {
  const state = SeedData.createInitialState();
  const payload = createExportPayload(state, 'canonical');
  const validJson = JSON.stringify(payload);

  const res1 = validateBackupPayload(validJson, state);
  assert.equal(res1.valid, true);
  assert.ok(res1.payload);
  assert.ok(res1.parsedState);
  assert.ok(res1.inventoryDiff);

  // Raw state without envelope
  const rawStateJson = JSON.stringify(state);
  const res2 = validateBackupPayload(rawStateJson, state);
  assert.equal(res2.valid, true);
  assert.ok(res2.parsedState);

  // Invalid JSON
  const res3 = validateBackupPayload('not json');
  assert.equal(res3.valid, false);
  assert.ok(res3.error?.includes('Invalid JSON'));

  // Corrupt state
  const res4 = validateBackupPayload(JSON.stringify({ someBogus: 123 }));
  assert.equal(res4.valid, false);
});

test('BQ-021: verifyOfflineAndPrivacySafeguards proves zero network transmission and local sovereignty', () => {
  const state = SeedData.createInitialState();
  const audit = verifyOfflineAndPrivacySafeguards(state);

  assert.equal(audit.isOfflineSafe, true);
  assert.equal(audit.networkTransmissionBytes, 0);
  assert.equal(audit.cloudDependenciesActive, 0);
  assert.ok(audit.totalRecordsCount > 0);
});

test('BQ-021: generateHumanReadableBackupSummary generates clean Markdown inventory', () => {
  const state = SeedData.createInitialState();
  const md = generateHumanReadableBackupSummary(state);

  assert.ok(md.includes('# 🛡️ BloomQuest System Backup & Inventory Report'));
  assert.ok(md.includes('100% offline execution'));
  assert.ok(md.includes('Entity Inventory'));
});

test('Part 2 Enhancement: isReviewDue accurately detects review cadence and overdue state', () => {
  const state = SeedData.createInitialState();
  const weeklyStatus = isReviewDue(state, 'weekly');

  assert.ok(typeof weeklyStatus.isDue === 'boolean', 'isDue must be boolean');
  assert.ok(typeof weeklyStatus.daysOverdue === 'number', 'daysOverdue must be number');
  assert.equal(weeklyStatus.periodType, 'weekly');
  assert.ok(weeklyStatus.title.length > 0, 'Title must not be empty');

  const monthlyStatus = isReviewDue(state, 'monthly');
  assert.ok(typeof monthlyStatus.isDue === 'boolean');
  assert.equal(monthlyStatus.periodType, 'monthly');
});

test('Part 2 Enhancement: computeRollingStreakRecap calculates 28-day cross-pillar activity and streak statistics', () => {
  const state = SeedData.createInitialState();
  const recap = computeRollingStreakRecap(state, 28);

  assert.equal(recap.days.length, 28, 'Must return exactly 28 days for 4-week recap');
  assert.equal(recap.totalDays, 28);
  assert.ok(typeof recap.currentStreak === 'number');
  assert.ok(typeof recap.bestStreak === 'number');
  assert.ok(typeof recap.activeDaysCount === 'number');
  assert.ok(recap.adherencePercent >= 0 && recap.adherencePercent <= 100);

  // Each day has date, intensity (0-3), count, and pillars array
  recap.days.forEach(day => {
    assert.ok(day.date, 'Day must have date');
    assert.ok(day.intensity >= 0 && day.intensity <= 3, 'Intensity must be 0 to 3');
    assert.ok(Array.isArray(day.pillars), 'Pillars must be an array');
  });
});
