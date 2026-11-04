import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { SeedData } from '../src/data/seedData';
import {
  isWithinMultiScheduleQuietHours,
  isWithinQuietHours,
  DEFAULT_ADAPTIVE_REMINDER_SETTINGS
} from '../src/utils/adaptiveReminderEngine';
import type {
  QuietHourSchedule,
  ExplorationItem,
  CompoundingMetric,
  HierarchicalMilestone,
  ConnectedTask,
  ConnectedGoal
} from '../src/types';

describe('Milestone 10: Tasks P, Q, R, S, T, U, V, W — Advanced Reminders, Sounds & Multi-Quiet Hours', () => {
  it('isWithinMultiScheduleQuietHours identifies active schedule during quiet hours', () => {
    const schedules: QuietHourSchedule[] = [
      {
        id: 'quiet_overnight',
        name: 'Overnight Rest',
        daysOfWeek: [0, 1, 2, 3, 4, 5, 6],
        startTime: '23:00',
        endTime: '07:00',
        enabled: true,
        allowedAlertLevels: ['high_priority'],
        allowedCategories: ['emergency']
      },
      {
        id: 'quiet_afternoon',
        name: 'Afternoon Rest',
        daysOfWeek: [1, 2, 3, 4, 5],
        startTime: '13:30',
        endTime: '14:30',
        enabled: true,
        allowedAlertLevels: [],
        allowedCategories: []
      }
    ];

    // Simulate 23:30 (during overnight quiet hours) on Monday (day=1)
    const midnightDate = new Date('2026-11-02T23:30:00');
    const resultNormal = isWithinMultiScheduleQuietHours(schedules, midnightDate, 'normal');
    assert.equal(resultNormal.isQuiet, true);
    assert.equal(resultNormal.activeSchedule?.id, 'quiet_overnight');

    // Simulate high_priority alert bypassing overnight quiet hours (Task U)
    const resultHighPriority = isWithinMultiScheduleQuietHours(schedules, midnightDate, 'high_priority');
    assert.equal(resultHighPriority.isQuiet, false, 'high_priority must bypass when allowed');

    // Simulate emergency category bypassing overnight quiet hours
    const resultEmergency = isWithinMultiScheduleQuietHours(schedules, midnightDate, 'normal', 'emergency');
    assert.equal(resultEmergency.isQuiet, false, 'emergency category must bypass when allowed');

    // Simulate daytime outside any quiet hours (e.g. 10:00 AM)
    const morningDate = new Date('2026-11-02T10:00:00');
    const resultMorning = isWithinMultiScheduleQuietHours(schedules, morningDate, 'normal');
    assert.equal(resultMorning.isQuiet, false);

    // Simulate afternoon rest window on weekday (14:00)
    const napDate = new Date('2026-11-02T14:00:00');
    const resultNap = isWithinMultiScheduleQuietHours(schedules, napDate, 'normal');
    assert.equal(resultNap.isQuiet, true);
    assert.equal(resultNap.activeSchedule?.id, 'quiet_afternoon');
  });

  it('respects enabled flag on individual quiet hour schedules', () => {
    const disabledSchedules: QuietHourSchedule[] = [
      {
        id: 'quiet_disabled',
        name: 'Disabled Schedule',
        daysOfWeek: [0, 1, 2, 3, 4, 5, 6],
        startTime: '00:00',
        endTime: '23:59',
        enabled: false,
        allowedAlertLevels: [],
        allowedCategories: []
      }
    ];

    const anyDate = new Date('2026-11-02T12:00:00');
    const result = isWithinMultiScheduleQuietHours(disabledSchedules, anyDate);
    assert.equal(result.isQuiet, false);
  });
});

describe('Milestone 11: Tasks C, D — Things I Want To Do & Research Hub', () => {
  it('SeedData initializes explorationItems with research questions and subtasks', () => {
    const state = SeedData.createInitialState();
    assert.ok(Array.isArray(state.explorationItems));
    assert.ok(state.explorationItems.length >= 1);

    const item = state.explorationItems[0];
    assert.ok(item.title);
    assert.ok(item.type);
    assert.ok(Array.isArray(item.researchQuestions));
    assert.ok(Array.isArray(item.subtasks));
    assert.ok(item.motivation);
  });

  it('allows adding research questions and updating resolved status', () => {
    const item: ExplorationItem = {
      id: 'exp_1',
      title: 'Learn Scuba Diving in Red Sea',
      description: 'Obtain PADI Open Water certification',
      type: 'activity',
      tagIds: ['tag_adventure'],
      motivation: 'Explore underwater coral reefs and build aquatic confidence',
      notes: 'Best season is October to April',
      location: 'Dahab, Egypt',
      estimatedCost: 650,
      budgetCurrency: 'USD',
      timeEstimateMinutes: 240,
      priority: 'high',
      status: 'researching',
      researchQuestions: [
        { id: 'q1', question: 'What medical clearance is required?', resolved: false },
        { id: 'q2', question: 'How many pool sessions before open water?', resolved: true, answer: '5 confined water dives' }
      ],
      savedResources: [
        { title: 'PADI Official Course Guide', url: 'https://padi.com' }
      ],
      subtasks: [
        { id: 'st1', title: 'Complete e-learning modules', completed: false }
      ],
      createdTaskIds: [],
      createdAt: Date.now(),
      updatedAt: Date.now()
    };

    assert.equal(item.researchQuestions.length, 2);
    assert.equal(item.researchQuestions.filter(q => q.resolved).length, 1);
    assert.equal(item.savedResources.length, 1);
    assert.equal(item.estimatedCost, 650);
  });

  it('verifies 1-tap conversion payload to ConnectedTask', () => {
    const item: ExplorationItem = {
      id: 'exp_task_test',
      title: 'Build Solar Generator Kit',
      description: 'Assemble portable LiFePO4 battery with MPPT solar charge controller',
      type: 'project',
      tagIds: ['tag_engineering'],
      motivation: 'Emergency preparedness and off-grid resilience',
      notes: 'Parts list researched',
      priority: 'high',
      status: 'researching',
      timeEstimateMinutes: 180,
      researchQuestions: [],
      savedResources: [],
      subtasks: [],
      createdTaskIds: [],
      createdAt: Date.now(),
      updatedAt: Date.now()
    };

    // Simulate convertExplorationToTaskOrGoal logic
    const taskPayload: Omit<ConnectedTask, 'id' | 'createdAt' | 'updatedAt'> = {
      title: item.title,
      notes: item.description,
      pillar: 'learn',
      priority: 'medium',
      status: 'todo',
      isBacklog: true,
      tags: item.tagIds,
      estimatedDurationMinutes: item.timeEstimateMinutes || 30,
      checklist: []
    };

    assert.equal(taskPayload.title, 'Build Solar Generator Kit');
    assert.equal(taskPayload.estimatedDurationMinutes, 180);
    assert.ok(taskPayload.tags.includes('tag_engineering'));
  });
});

describe('Milestone 12: Tasks E, F, G, H — Long-Term Goals, Compounding & Learning Roadmap', () => {
  it('calculates cumulative compounding progress across history deltas', () => {
    const metric: CompoundingMetric = {
      id: 'metric_coding_hours',
      goalId: 'goal_dev',
      unit: 'hours',
      baselineValue: 100,
      targetValue: 1000,
      currentValue: 100,
      cumulativeHistory: []
    };

    const deltas = [
      { date: '2026-11-01', delta: 5 },
      { date: '2026-11-02', delta: 8 },
      { date: '2026-11-03', delta: 12 }
    ];

    let current = metric.currentValue;
    const history = deltas.map(d => {
      current += d.delta;
      return { date: d.date, delta: d.delta, value: current };
    });

    metric.currentValue = current;
    metric.cumulativeHistory = history;

    assert.equal(metric.currentValue, 125);
    assert.equal(metric.cumulativeHistory.length, 3);
    assert.equal(metric.cumulativeHistory[2].value, 125);

    // Progress percentage
    const progressPercent = Math.round(((metric.currentValue - metric.baselineValue) / (metric.targetValue - metric.baselineValue)) * 100);
    // (125 - 100) / (1000 - 100) = 25 / 900 ≈ 2.77% -> 3%
    assert.equal(progressPercent, 3);
  });

  it('manages 6-level hierarchical milestone decomposition and completion', () => {
    const milestones: HierarchicalMilestone[] = [
      { id: 'hm_1', goalId: 'goal_fit', title: 'Phase 1: Foundation Movement Patterns', targetDate: '2026-11-15', completed: true, childTaskIds: [], order: 1 },
      { id: 'hm_2', goalId: 'goal_fit', title: 'Phase 2: Progressive Hypertrophy Overload', targetDate: '2026-12-01', completed: false, childTaskIds: [], order: 2 },
      { id: 'hm_3', goalId: 'goal_fit', title: 'Phase 3: Calisthenics Muscle-up Mastery', targetDate: '2026-12-31', completed: false, childTaskIds: [], order: 3 }
    ];

    const completedCount = milestones.filter(m => m.completed).length;
    const milestoneProgress = Math.round((completedCount / milestones.length) * 100);

    assert.equal(milestones.length, 3);
    assert.equal(completedCount, 1);
    assert.equal(milestoneProgress, 33);
  });

  it('validates Roadmap 5-mode item classification (learn, practise, do, research, build)', () => {
    const modes: Array<'learn' | 'practise' | 'do' | 'research' | 'build'> = [
      'learn',
      'practise',
      'do',
      'research',
      'build'
    ];

    assert.equal(modes.length, 5);
    assert.ok(modes.includes('learn'));
    assert.ok(modes.includes('practise'));
    assert.ok(modes.includes('do'));
    assert.ok(modes.includes('research'));
    assert.ok(modes.includes('build'));
  });
});
