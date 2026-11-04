import { test, describe } from 'node:test';
import assert from 'node:assert/strict';
import { DateUtils } from '../src/utils/dateUtils.js';
import { SM2Algorithm } from '../src/utils/sm2Algorithm.js';
import {
  generateCustomSlots,
  calculateEndTime,
  formatTimeSlotLabel,
  createInitialSeedState,
  DEFAULT_CATEGORY_REGISTRY
} from '../src/utils/timeBlockingEngine.js';
import { computeAnalytics } from '../src/utils/analytics.js';
import { SeedData } from '../src/data/seedData.js';
import {
  generateAdaptiveReminders,
  isWithinQuietHours,
  DEFAULT_ADAPTIVE_REMINDER_SETTINGS
} from '../src/utils/adaptiveReminderEngine.js';

describe('Regression Baseline: DateUtils', () => {
  test('todayStr returns YYYY-MM-DD pattern', () => {
    const today = DateUtils.todayStr();
    assert.match(today, /^\d{4}-\d{2}-\d{2}$/);
  });

  test('daysAgoStr calculates correct offset', () => {
    const today = DateUtils.todayStr();
    const zeroDaysAgo = DateUtils.daysAgoStr(0);
    assert.equal(zeroDaysAgo, today);

    const sevenDaysAgo = DateUtils.daysAgoStr(7);
    assert.equal(DateUtils.daysBetween(sevenDaysAgo, today), 7);
  });

  test('daysFromNowStr calculates correct offset', () => {
    const today = DateUtils.todayStr();
    const threeDaysFromNow = DateUtils.daysFromNowStr(3);
    assert.equal(DateUtils.daysBetween(today, threeDaysFromNow), 3);
  });

  test('daysBetween handles dates and calculates correct diff', () => {
    assert.equal(DateUtils.daysBetween('2026-11-01', '2026-11-08'), 7);
    assert.equal(DateUtils.daysBetween('2026-11-08', '2026-11-01'), -7);
    assert.ok(Number.isNaN(DateUtils.daysBetween('invalid', 'dates')));
  });
});

describe('Regression Baseline: SM2 Algorithm (Spaced Repetition)', () => {
  test('initial grade 5 recall sets repetitions=1, interval=1, and computes ease factor', () => {
    const result = SM2Algorithm.calculate({}, 5);
    assert.equal(result.repetitions, 1);
    assert.equal(result.intervalDays, 1);
    assert.ok(result.easeFactor >= 2.5);
    assert.match(result.nextReviewDate, /^\d{4}-\d{2}-\d{2}$/);
  });

  test('second successful recall (repetitions=1) expands interval to 6 days', () => {
    const prev = { repetitions: 1, intervalDays: 1, easeFactor: 2.5 };
    const result = SM2Algorithm.calculate(prev, 4);
    assert.equal(result.repetitions, 2);
    assert.equal(result.intervalDays, 6);
  });

  test('third successful recall applies easeFactor multiplication', () => {
    const prev = { repetitions: 2, intervalDays: 6, easeFactor: 2.5 };
    const result = SM2Algorithm.calculate(prev, 4);
    assert.equal(result.repetitions, 3);
    assert.equal(result.intervalDays, Math.round(6 * result.easeFactor));
  });

  test('failed recall (grade < 3) resets repetitions to 0 and interval to 1', () => {
    const prev = { repetitions: 5, intervalDays: 30, easeFactor: 2.6 };
    const result = SM2Algorithm.calculate(prev, 1);
    assert.equal(result.repetitions, 0);
    assert.equal(result.intervalDays, 1);
  });

  test('ease factor never drops below minimum threshold of 1.3', () => {
    let state = { repetitions: 1, intervalDays: 1, easeFactor: 1.35 };
    for (let i = 0; i < 5; i++) {
      state = SM2Algorithm.calculate(state, 0);
    }
    assert.ok(state.easeFactor >= 1.3, `Ease factor ${state.easeFactor} was below 1.3`);
  });
});

describe('Regression Baseline: Time Blocking Engine', () => {
  test('generateCustomSlots generates accurate hourly range', () => {
    const slots = generateCustomSlots(6, 10, 60);
    assert.deepEqual(slots, ['06:00', '07:00', '08:00', '09:00', '10:00']);
  });

  test('generateCustomSlots generates 30-minute intervals', () => {
    const slots = generateCustomSlots(8, 9, 30);
    assert.deepEqual(slots, ['08:00', '08:30', '09:00', '09:30']);
  });

  test('formatTimeSlotLabel accurately labels 12h AM/PM strings', () => {
    assert.equal(formatTimeSlotLabel('06:00'), '6:00 AM');
    assert.equal(formatTimeSlotLabel('12:00'), '12:00 PM');
    assert.equal(formatTimeSlotLabel('18:30'), '6:30 PM');
    assert.equal(formatTimeSlotLabel('00:00'), '12:00 AM');
  });

  test('calculateEndTime calculates correct duration roll', () => {
    assert.equal(calculateEndTime('09:00', 45), '09:45');
    assert.equal(calculateEndTime('09:30', 60), '10:30');
    assert.equal(calculateEndTime('23:30', 45), '00:15');
  });

  test('createInitialSeedState yields valid initial configuration', () => {
    const seed = createInitialSeedState();
    assert.ok(Array.isArray(seed.tasks));
    assert.ok(Array.isArray(seed.categories));
    assert.equal(seed.autoBufferEnabled, true);
    assert.equal(seed.checkpointAlertsEnabled, true);
    assert.ok(seed.categories.length >= DEFAULT_CATEGORY_REGISTRY.length);
  });
});

describe('Regression Baseline: Analytics Engine', () => {
  test('computeAnalytics executes on seed data without throwing', () => {
    const initialState = SeedData.createInitialState();
    const analytics = computeAnalytics(initialState);
    assert.ok(analytics);
    assert.ok(analytics.pillarBalance);
    assert.ok(typeof analytics.pillarBalance.dominantPillar === 'string');
    assert.ok(typeof analytics.pillarBalance.learnPercent === 'number');
    assert.ok(typeof analytics.pillarBalance.buildPercent === 'number');
    assert.ok(typeof analytics.pillarBalance.bodyPercent === 'number');
    assert.ok(analytics.urgeAnalytics);
  });

  test('pillar percentages sum to 100 or 0 when balanced', () => {
    const initialState = SeedData.createInitialState();
    const sampleState = {
      ...initialState,
      nodes: [
        { id: 'n1', p: 'learn', e: '📚', n: 'Study', k: 'check', g: 1, nature: 'skill', importance: 'high' },
        { id: 'n2', p: 'build', e: '💻', n: 'Code', k: 'check', g: 1, nature: 'skill', importance: 'high' }
      ],
      ev: [
        { t: Date.now(), d: '2026-11-01', n: 'n1', c: 1, x: 20 },
        { t: Date.now(), d: '2026-11-01', n: 'n2', c: 1, x: 20 }
      ],
      jr: [],
      urges: []
    };

    const analytics = computeAnalytics(sampleState as any);
    assert.equal(analytics.pillarBalance.learnPercent, 50);
    assert.equal(analytics.pillarBalance.buildPercent, 50);
    assert.equal(analytics.pillarBalance.bodyPercent, 0);
  });
});

describe('Regression Baseline: Adaptive Reminder Engine', () => {
  test('generateAdaptiveReminders returns reminder items for configured state', () => {
    const initialState = SeedData.createInitialState();
    const reminders = generateAdaptiveReminders(initialState, new Date());
    assert.ok(Array.isArray(reminders));
  });

  test('generateAdaptiveReminders returns empty list when settings.enabled is false', () => {
    const initialState = SeedData.createInitialState();
    const disabledState = {
      ...initialState,
      adaptiveReminderSettings: {
        ...DEFAULT_ADAPTIVE_REMINDER_SETTINGS,
        enabled: false
      }
    };
    const reminders = generateAdaptiveReminders(disabledState, new Date());
    assert.equal(reminders.length, 0);
  });

  test('isWithinQuietHours accurately evaluates daytime vs overnight quiet windows', () => {
    const settings = {
      ...DEFAULT_ADAPTIVE_REMINDER_SETTINGS,
      quietHoursStart: '22:30',
      quietHoursEnd: '07:00'
    };

    // 23:00 (11:00 PM) is inside quiet hours
    const lateNight = new Date(2026, 10, 1, 23, 0, 0);
    assert.equal(isWithinQuietHours(settings, lateNight), true);

    // 04:00 (4:00 AM) is inside quiet hours
    const earlyMorning = new Date(2026, 10, 1, 4, 0, 0);
    assert.equal(isWithinQuietHours(settings, earlyMorning), true);

    // 14:00 (2:00 PM) is outside quiet hours
    const afternoon = new Date(2026, 10, 1, 14, 0, 0);
    assert.equal(isWithinQuietHours(settings, afternoon), false);
  });
});

describe('Regression Baseline: Seed Data Schema & Integrity', () => {
  test('createInitialState contains required schema version >= 20', () => {
    const state = SeedData.createInitialState();
    assert.ok(state.v >= 20, `State schema is ${state.v}`);
  });

  test('createInitialState contains core entity arrays', () => {
    const state = SeedData.createInitialState();
    assert.ok(Array.isArray(state.nodes), 'nodes must be array');
    assert.ok(Array.isArray(state.ev), 'events must be array');
    assert.ok(Array.isArray(state.jr), 'journal entries must be array');
    assert.ok(Array.isArray(state.urges), 'urges must be array');
    assert.ok(Array.isArray(state.learnStack), 'learnStack must be array');
    assert.ok(Array.isArray(state.goodDeeds), 'goodDeeds must be array');
    assert.ok(Array.isArray(state.rewardShop), 'rewardShop must be array');
    assert.ok(Array.isArray(state.routines), 'routines must be array');
    assert.ok(Array.isArray(state.habitStacks), 'habitStacks must be array');
    assert.ok(Array.isArray(state.antiGoals), 'antiGoals must be array');
    assert.ok(Array.isArray(state.weeklyQuests), 'weeklyQuests must be array');
    assert.ok(Array.isArray(state.exerciseLibrary), 'exerciseLibrary must be array');
    assert.ok(Array.isArray(state.workoutTemplates), 'workoutTemplates must be array');
    assert.ok(Array.isArray(state.bookResources), 'bookResources must be array');
    assert.ok(Array.isArray(state.videoResources), 'videoResources must be array');
  });

  test('createInitialState root pillars are present and valid', () => {
    const state = SeedData.createInitialState();
    const rootNodes = state.nodes.filter(n => n.p === '0');
    assert.ok(rootNodes.length >= 4, 'Must have at least 4 root pillars');
    const rootIds = rootNodes.map(n => n.id);
    assert.ok(rootIds.includes('learn'));
    assert.ok(rootIds.includes('build'));
    assert.ok(rootIds.includes('body'));
  });
});
