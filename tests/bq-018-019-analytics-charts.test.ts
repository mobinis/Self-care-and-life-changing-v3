import test from 'node:test';
import assert from 'node:assert/strict';
import {
  computePlannedVsActualExecution,
  computeCategoryAllocation,
  computeEnergyAllocation,
  computeHabitMoodTrendSeries,
  computeComparativeMetrics,
  computeRadialGaugeMetrics,
  computeMultiAxisPillarRadar,
  computeMultivariateCorrelations
} from '../src/utils/analytics';
import {
  ConnectedTimeBlock,
  ConnectedTask,
  AppState
} from '../src/types';
import { SeedData } from '../src/data/seedData.js';
import { DateUtils } from '../src/utils/dateUtils.js';

test('BQ-018 & BQ-019: computePlannedVsActualExecution aggregates planned vs actual focus correctly', () => {
  const day0 = DateUtils.todayStr();
  const day1 = DateUtils.daysAgoStr(1);
  const sampleBlocks: ConnectedTimeBlock[] = [
    {
      id: 'tb_1',
      title: 'Deep Coding',
      date: day0,
      startTime: '09:00',
      endTime: '10:30',
      durationMinutes: 90,
      actualDurationMinutes: 80,
      category: 'deep-work',
      energyLevel: 'high',
      isCompleted: true,
      subtasks: [],
      createdAt: `${day0}T09:00:00Z`,
      updatedAt: `${day0}T10:30:00Z`
    },
    {
      id: 'tb_2',
      title: 'Fitness Session',
      date: day0,
      startTime: '11:00',
      endTime: '11:45',
      durationMinutes: 45,
      actualDurationMinutes: 45,
      category: 'fitness',
      energyLevel: 'medium',
      isCompleted: true,
      subtasks: [],
      createdAt: `${day0}T11:00:00Z`,
      updatedAt: `${day0}T11:45:00Z`
    },
    {
      id: 'tb_3',
      title: 'Reading',
      date: day1,
      startTime: '14:00',
      endTime: '14:30',
      durationMinutes: 30,
      actualDurationMinutes: 30,
      category: 'learning',
      energyLevel: 'low',
      isCompleted: false, // Incomplete! Actual should not count toward completed actual minutes
      subtasks: [],
      createdAt: `${day1}T14:00:00Z`,
      updatedAt: `${day1}T14:30:00Z`
    }
  ];

  const analysis = computePlannedVsActualExecution(sampleBlocks, 7);

  assert.equal(analysis.dailySeries.length, 7, 'Should generate series for exactly 7 days');
  assert.equal(analysis.totalPlannedMinutes, 165, 'Total planned minutes must sum 90 + 45 + 30 = 165');
  assert.equal(analysis.totalActualMinutes, 125, 'Total actual minutes completed must sum 80 + 45 = 125');
  assert.equal(analysis.completionRatePercent, 76, 'Completion rate must be Math.round(125 / 165 * 100) = 76%');

  // Verify daily series items
  const day0Point = analysis.dailySeries.find(d => d.date === day0);
  assert.ok(day0Point, 'Day 0 point must exist in daily series');
  assert.equal(day0Point.plannedMinutes, 135, 'Day 0 planned minutes must be 90 + 45 = 135');
  assert.equal(day0Point.actualMinutes, 125, 'Day 0 actual minutes must be 80 + 45 = 125');
  assert.equal(day0Point.efficiencyRatio, 93, 'Day 0 efficiency ratio must be Math.round(125/135*100) = 93%');
});

test('BQ-018 & BQ-019: computeCategoryAllocation properly categorizes time blocks and normalizes percentages', () => {
  const blocks: ConnectedTimeBlock[] = [
    {
      id: 'b1',
      title: 'Code review',
      date: new Date().toISOString().slice(0, 10),
      startTime: '09:00',
      endTime: '10:00',
      durationMinutes: 60,
      category: 'deep-work',
      energyLevel: 'high',
      isCompleted: true,
      subtasks: [],
      createdAt: '2026-11-04T09:00:00Z',
      updatedAt: '2026-11-04T10:00:00Z'
    },
    {
      id: 'b2',
      title: 'Strength workout',
      date: new Date().toISOString().slice(0, 10),
      startTime: '10:00',
      endTime: '10:30',
      durationMinutes: 30,
      category: 'fitness',
      energyLevel: 'high',
      isCompleted: true,
      subtasks: [],
      createdAt: '2026-11-04T10:00:00Z',
      updatedAt: '2026-11-04T10:30:00Z'
    },
    {
      id: 'b3',
      title: 'Mindful meditation',
      date: new Date().toISOString().slice(0, 10),
      startTime: '10:30',
      endTime: '10:40',
      durationMinutes: 10,
      category: 'mindfulness',
      energyLevel: 'recovery',
      isCompleted: true,
      subtasks: [],
      createdAt: '2026-11-04T10:30:00Z',
      updatedAt: '2026-11-04T10:40:00Z'
    }
  ];

  const slices = computeCategoryAllocation(blocks, 7);

  assert.ok(slices.length >= 3, 'Must return at least active slices');
  const deepWork = slices.find(s => s.category === 'deep-work');
  assert.ok(deepWork, 'Deep work slice must exist');
  assert.equal(deepWork.minutes, 60);
  assert.equal(deepWork.percentage, 60, '60 out of 100 minutes is 60%');

  const fitness = slices.find(s => s.category === 'fitness');
  assert.ok(fitness, 'Fitness slice must exist');
  assert.equal(fitness.minutes, 30);
  assert.equal(fitness.percentage, 30, '30 out of 100 minutes is 30%');

  const mindfulness = slices.find(s => s.category === 'mindfulness');
  assert.ok(mindfulness, 'Mindfulness slice must exist');
  assert.equal(mindfulness.minutes, 10);
  assert.equal(mindfulness.percentage, 10, '10 out of 100 minutes is 10%');

  const totalPercentage = slices.reduce((acc, s) => acc + s.percentage, 0);
  assert.equal(totalPercentage, 100, 'Percentages across active slices must sum to 100%');
});

test('BQ-018 & BQ-019: computeEnergyAllocation calculates distribution across high/medium/low/recovery', () => {
  const tasks: ConnectedTask[] = [
    {
      id: 't1',
      title: 'High energy task',
      description: '',
      domainId: 'domain_fitness_movement',
      category: 'fitness',
      energyLevel: 'high',
      status: 'completed',
      estimatedDurationMinutes: 60,
      actualDurationMinutes: 60,
      subtasks: [],
      dependencies: [],
      priority: 'high',
      dueDate: '2026-11-04',
      createdAt: '2026-11-04T00:00:00Z',
      updatedAt: '2026-11-04T00:00:00Z'
    },
    {
      id: 't2',
      title: 'Recovery task',
      description: '',
      domainId: 'domain_sleep_recovery',
      category: 'recovery',
      energyLevel: 'recovery',
      status: 'completed',
      estimatedDurationMinutes: 20,
      actualDurationMinutes: 20,
      subtasks: [],
      dependencies: [],
      priority: 'low',
      dueDate: '2026-11-04',
      createdAt: '2026-11-04T00:00:00Z',
      updatedAt: '2026-11-04T00:00:00Z'
    }
  ];

  const breakdown = computeEnergyAllocation(tasks, []);

  const totalMinutes = breakdown.reduce((acc, b) => acc + b.totalMinutes, 0);
  assert.equal(totalMinutes, 80, 'Total minutes must be 60 + 20 = 80');
  const highTier = breakdown.find(t => t.tier === 'high');
  const recoveryTier = breakdown.find(t => t.tier === 'recovery');

  assert.ok(highTier, 'High tier must exist');
  assert.equal(highTier.count, 1);
  assert.equal(highTier.totalMinutes, 60);
  assert.equal(highTier.percentage, 50, '1 out of 2 tasks is 50%');

  assert.ok(recoveryTier, 'Recovery tier must exist');
  assert.equal(recoveryTier.count, 1);
  assert.equal(recoveryTier.totalMinutes, 20);
  assert.equal(recoveryTier.percentage, 50, '1 out of 2 tasks is 50%');
});

test('BQ-018 & BQ-019: computeHabitMoodTrendSeries properly links habit checks to mood journals', () => {
  const day0 = DateUtils.todayStr();
  const day1 = DateUtils.daysAgoStr(1);
  const state: AppState = {
    ...SeedData.createInitialState(),
    ev: [
      { id: 'ev1', hid: 'h1', d: day0, v: 1 },
      { id: 'ev2', hid: 'h2', d: day0, v: 1 },
      { id: 'ev3', hid: 'h3', d: day0, v: 1 },
      { id: 'ev4', hid: 'h1', d: day1, v: 1 }
    ],
    jr: [
      { id: 'j1', d: day0, m: 4, t: 'Great productive day' },
      { id: 'j2', d: day1, m: 2, t: 'Felt tired' }
    ]
  };

  const trendSeries = computeHabitMoodTrendSeries(state, 7);

  assert.equal(trendSeries.length, 7, 'Must generate 7 trend points for 7-day query');

  const day0Point = trendSeries.find(p => p.date === day0);
  assert.ok(day0Point, 'Day 0 point must exist');
  assert.equal(day0Point.habitsCompleted, 3, 'Day 0 has 3 completed habit check-ins');
  assert.equal(day0Point.moodRating, 4, 'Day 0 journal mood was 4');

  const day1Point = trendSeries.find(p => p.date === day1);
  assert.ok(day1Point, 'Day 1 point must exist');
  assert.equal(day1Point.habitsCompleted, 1, 'Day 1 has 1 completed habit check-in');
  assert.equal(day1Point.moodRating, 2, 'Day 1 journal mood was 2');
});

test('BQ-018 & BQ-019: computeComparativeMetrics calculates normalized 7d vs 30d variance deltas', () => {
  const state: AppState = {
    ...SeedData.createInitialState(),
    connectedTimeBlocks: [
      // 7-day block: 120 mins
      {
        id: 'tb_recent',
        title: 'Deep Focus',
        date: new Date().toISOString().slice(0, 10),
        startTime: '09:00',
        endTime: '11:00',
        durationMinutes: 120,
        actualDurationMinutes: 120,
        category: 'deep-work',
        energyLevel: 'high',
        isCompleted: true,
        subtasks: [],
        createdAt: '2026-11-04T09:00:00Z',
        updatedAt: '2026-11-04T11:00:00Z'
      }
    ]
  };

  const comp = computeComparativeMetrics(state);

  assert.ok(comp.period7d, '7d period summary must exist');
  assert.ok(comp.period30d, '30d period summary must exist');
  assert.ok(comp.deltas, 'Deltas object must exist');
  assert.equal(comp.period7d.focusMinutes, 120, '7d focus minutes should be 120');
  assert.equal(comp.period30d.focusMinutes, 120, '30d focus minutes should be 120');
});

test('Part 1 Enhancement: computeRadialGaugeMetrics calculates focus targets, habit cadence and deep work ratio', () => {
  const state = SeedData.createInitialState();
  const metrics = computeRadialGaugeMetrics(state, '7d');

  assert.ok(typeof metrics.focusGoalPercent === 'number', 'Focus goal percent must be a number');
  assert.ok(typeof metrics.habitConsistencyPercent === 'number', 'Habit consistency percent must be a number');
  assert.ok(typeof metrics.deepWorkPercent === 'number', 'Deep work percent must be a number');
  assert.ok(typeof metrics.energyBalancePercent === 'number', 'Energy balance percent must be a number');
  assert.ok(metrics.focusGoalPercent >= 0 && metrics.focusGoalPercent <= 100, 'Focus goal percent clamped 0-100');
  assert.equal(metrics.energyBalancePercent, 0, 'Initial state with zero energy-logged blocks must report 0% energy balance');
});

test('Part 1 Enhancement: computeMultiAxisPillarRadar generates 5-axis equilibrium dimensions and symmetry score', () => {
  const state = SeedData.createInitialState();
  const radar = computeMultiAxisPillarRadar(state, '30d');

  assert.equal(radar.dimensions.length, 5, 'Must calculate all 5 pillars: Learn, Build, Body, Mind, Care');
  assert.ok(radar.dominantAxis, 'Must identify dominant axis');
  assert.ok(radar.overallSymmetryScore >= 0 && radar.overallSymmetryScore <= 100, 'Symmetry score must be between 0 and 100');

  const keys = radar.dimensions.map(d => d.key);
  assert.deepEqual(keys, ['learn', 'build', 'body', 'mind', 'care'], 'Dimension keys must match 5 life pillars');
});

test('Zero-floor discipline: empty state reports Unstarted, 0% Symmetry, 0% Energy Balance, and 0 on unstarted axes', () => {
  const emptyState: AppState = {
    ...SeedData.createInitialState(),
    ev: [],
    jr: [],
    urges: [],
    goodDeeds: [],
    impactDeeds: [],
    virtueRecords: [],
    workoutSessions: [],
    readingSessions: [],
    connectedTasks: [],
    connectedTimeBlocks: [],
    habits: [],
    ch: {}
  };

  const gauges = computeRadialGaugeMetrics(emptyState, '7d');
  assert.equal(gauges.energyBalancePercent, 0, 'Empty state energy balance must be 0');
  assert.equal(gauges.focusGoalPercent, 0, 'Empty state focus goal must be 0');
  assert.equal(gauges.habitConsistencyPercent, 0, 'Empty state habit consistency must be 0');
  assert.equal(gauges.deepWorkPercent, 0, 'Empty state deep work must be 0');

  const radar = computeMultiAxisPillarRadar(emptyState, '30d');
  assert.equal(radar.dominantAxis, 'Unstarted', 'Empty state dominant axis must report Unstarted');
  assert.equal(radar.overallSymmetryScore, 0, 'Empty state symmetry score must be 0');
  assert.ok(radar.dimensions.every(d => d.score === 0), 'Empty state dimensions must have 0 score without 15% synthetic floor');
});

test('Part 1 Enhancement: computeMultivariateCorrelations extracts habits, curfew, and focus relationships with mood', () => {
  const state = SeedData.createInitialState();
  const correlations = computeMultivariateCorrelations(state, '30d');

  assert.ok(Array.isArray(correlations), 'Correlations must be an array');
  // If correlations exist, test shape
  correlations.forEach(c => {
    assert.ok(c.key, 'Correlation key must be present');
    assert.ok(c.factorName, 'Factor name must be present');
    assert.ok(typeof c.deltaPercent === 'number', 'Delta percent must be a number');
    assert.ok(['high', 'moderate', 'emerging'].includes(c.confidence), 'Confidence must be high, moderate, or emerging');
    assert.ok(c.insightProse.length > 5, 'Insight prose must be non-empty');
  });
});
