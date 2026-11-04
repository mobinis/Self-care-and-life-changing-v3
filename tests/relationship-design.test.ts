import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import {
  CANONICAL_DOMAIN_SEEDS,
  createInitialTransformationDomains,
  detachTaskFromGoal,
  detachGoalFromDomain,
  calculateGoalProgress,
  createProgressEvent,
  timeBlockTaskToConnectedTimeBlock,
  connectedTimeBlockToTimeBlockTask,
} from '../src/services/relationshipEngine';
import type {
  ConnectedGoal,
  ConnectedTask,
  TransformationDomainKey,
} from '../src/types/relationships';
import type { TimeBlockTask, AppState } from '../src/types';
import { SeedData } from '../src/data/seedData';

describe('Relationship Design: 14 Canonical Transformation Domains', () => {
  it('CANONICAL_DOMAIN_SEEDS contains exactly 14 unique domains', () => {
    assert.equal(CANONICAL_DOMAIN_SEEDS.length, 14);
    const keys = new Set(CANONICAL_DOMAIN_SEEDS.map((s) => s.key));
    assert.equal(keys.size, 14);
  });

  it('createInitialTransformationDomains instantiates complete domain objects', () => {
    const domains = createInitialTransformationDomains();
    assert.equal(domains.length, 14);

    for (const domain of domains) {
      assert.ok(domain.id.startsWith('domain_'));
      assert.ok(domain.name.length > 0);
      assert.ok(domain.icon.length > 0);
      assert.ok(domain.vision.length > 0);
      assert.ok(domain.desiredOutcome.length > 0);
      assert.ok(domain.whyItMatters.length > 0);
      assert.equal(domain.baseline.status, 'not_measured');
      assert.equal(domain.isArchived, false);
      assert.equal(domain.isActive, true);
      assert.ok(Array.isArray(domain.goalIds));
      assert.ok(Array.isArray(domain.habitIds));
      assert.ok(Array.isArray(domain.taskIds));
    }
  });

  it('verifies all 14 canonical keys match the specification', () => {
    const expectedKeys: TransformationDomainKey[] = [
      'appearance_grooming',
      'fitness_movement',
      'posture_body_language',
      'nutrition_hydration',
      'sleep_recovery',
      'communication',
      'social_confidence',
      'emotional_wellbeing',
      'knowledge_learning',
      'career_earning',
      'financial_capability',
      'lifestyle_environment',
      'digital_presence',
      'values_life_direction',
    ];

    const actualKeys = createInitialTransformationDomains().map((d) => d.key);
    assert.deepEqual(actualKeys.sort(), expectedKeys.sort());
  });
});

describe('Relationship Design: Entity Linkage & Detachment', () => {
  it('detachTaskFromGoal safely nullifies goalId without losing task properties', () => {
    const task: ConnectedTask = {
      id: 'task_001',
      title: 'Practice 20 scapular pull-ups',
      description: '3 sets of 8 reps with 2s hold',
      goalId: 'goal_calisthenics_v1',
      skillId: 'node_pullups',
      domainId: 'domain_fitness_movement',
      pillar: 'body',
      priority: 'high',
      status: 'todo',
      checklist: [
        { id: 'c1', text: 'Scapular shrugs warmup', completed: true },
        { id: 'c2', text: 'Working sets', completed: false },
      ],
      estimatedDurationMinutes: 25,
      isBacklog: false,
      tags: ['pull', 'mobility'],
      createdAt: 1000,
      updatedAt: 1000,
    };

    const detached = detachTaskFromGoal(task);
    assert.equal(detached.goalId, null);
    assert.equal(detached.id, 'task_001');
    assert.equal(detached.checklist.length, 2);
    assert.equal(detached.checklist[0].completed, true);
    assert.ok(detached.updatedAt >= 1000);
    assert.equal(detached.isBacklog, true); // timeBlockId is null, so it becomes backlog
  });

  it('detachGoalFromDomain nullifies domainId while preserving sub-goals and milestones', () => {
    const goal: ConnectedGoal = {
      id: 'goal_001',
      domainId: 'domain_sleep_recovery',
      title: 'Maintain 22:30 Wind-Down Routine',
      description: 'Consistent sleep window for 30 consecutive days',
      priority: 'critical',
      status: 'active',
      skillIds: ['node_sleep'],
      taskIds: ['task_blue_light_glasses'],
      habitIds: ['habit_reading_in_bed'],
      milestones: [
        { id: 'm1', title: '7-day streak', isCompleted: true },
        { id: 'm2', title: '14-day streak', isCompleted: false },
      ],
      progressPercent: 50,
      tags: ['circadian', 'recovery'],
      createdAt: 2000,
      updatedAt: 2000,
    };

    const detached = detachGoalFromDomain(goal);
    assert.equal(detached.domainId, null);
    assert.equal(detached.id, 'goal_001');
    assert.equal(detached.milestones.length, 2);
    assert.ok(detached.updatedAt >= 2000);
  });
});

describe('Relationship Design: Goal Progress Calculation', () => {
  it('calculates weighted progress across milestones and child tasks', () => {
    const goal: ConnectedGoal = {
      id: 'goal_exam',
      title: 'Pass Advanced Certification',
      description: 'Study 5 modules and complete final exam',
      priority: 'high',
      status: 'in_progress',
      skillIds: [],
      taskIds: ['t1', 't2'],
      habitIds: [],
      milestones: [
        { id: 'm1', title: 'Module 1-3 complete', isCompleted: true },
        { id: 'm2', title: 'Practice exam passed', isCompleted: false },
      ],
      progressPercent: 0,
      tags: [],
      createdAt: Date.now(),
      updatedAt: Date.now(),
    };

    const tasks: ConnectedTask[] = [
      {
        id: 't1',
        title: 'Complete syllabus review',
        pillar: 'learn',
        priority: 'high',
        status: 'done',
        checklist: [],
        estimatedDurationMinutes: 60,
        tags: [],
        isBacklog: false,
        createdAt: Date.now(),
        updatedAt: Date.now(),
      },
      {
        id: 't2',
        title: 'Review flashcard deck',
        pillar: 'learn',
        priority: 'medium',
        status: 'todo',
        checklist: [],
        estimatedDurationMinutes: 30,
        tags: [],
        isBacklog: false,
        createdAt: Date.now(),
        updatedAt: Date.now(),
      },
    ];

    // Total units = 2 milestones + 2 tasks = 4 units.
    // Completed = 1 milestone + 1 task = 2 units (50%).
    const progress = calculateGoalProgress(goal, tasks);
    assert.equal(progress, 50);
  });

  it('returns 100 when all items are complete', () => {
    const goal: ConnectedGoal = {
      id: 'goal_empty',
      title: 'Simple Goal',
      description: '',
      priority: 'low',
      status: 'completed',
      skillIds: [],
      taskIds: [],
      habitIds: [],
      milestones: [{ id: 'm1', title: 'Done', isCompleted: true }],
      progressPercent: 100,
      tags: [],
      createdAt: Date.now(),
      updatedAt: Date.now(),
    };

    assert.equal(calculateGoalProgress(goal, []), 100);
  });
});

describe('Relationship Design: Progress Event Generation', () => {
  it('generates an idempotent progress event with correct metadata', () => {
    const event = createProgressEvent({
      sourceEntityType: 'task',
      sourceEntityId: 'task_deep_work_01',
      pillar: 'build',
      xpEarned: 35,
      coinsEarned: 10,
      dateStr: '2026-11-03',
      metadata: { sessionDuration: 45 },
    });

    assert.ok(event.id.startsWith('pe_'));
    assert.equal(event.date, '2026-11-03');
    assert.equal(event.sourceEntityType, 'task');
    assert.equal(event.sourceEntityId, 'task_deep_work_01');
    assert.equal(event.pillar, 'build');
    assert.equal(event.xpEarned, 35);
    assert.equal(event.coinsEarned, 10);
    assert.equal(event.metadata?.sessionDuration, 45);
  });
});

describe('Relationship Design: Legacy & Connected Time Block Adapters', () => {
  it('timeBlockTaskToConnectedTimeBlock converts legacy model and calculates end time', () => {
    const legacyTask: TimeBlockTask = {
      id: 'tbt_123',
      title: 'Deep Architecture Sprint',
      category: 'deep-work',
      estimatedDurationMinutes: 90,
      actualDurationMinutes: 90,
      scheduledTime: '10:00',
      date: '2026-11-03',
      completed: true,
      completedAt: '2026-11-03T11:30:00Z',
      inTimeline: true,
      notes: 'Focused architectural specification',
      isBuffer: false,
    };

    const connected = timeBlockTaskToConnectedTimeBlock(legacyTask);
    assert.equal(connected.id, 'tbt_123');
    assert.equal(connected.title, 'Deep Architecture Sprint');
    assert.equal(connected.startTime, '10:00');
    assert.equal(connected.endTime, '11:30'); // 10:00 + 90m = 11:30
    assert.equal(connected.outcome, 'completed');
    assert.equal(connected.designation, 'fixed');
  });

  it('connectedTimeBlockToTimeBlockTask round-trips correctly', () => {
    const connected = timeBlockTaskToConnectedTimeBlock({
      id: 'tbt_456',
      title: 'Buffer Break & Somatic Walk',
      category: 'recovery',
      estimatedDurationMinutes: 15,
      actualDurationMinutes: 15,
      scheduledTime: '14:30',
      date: '2026-11-03',
      completed: false,
      completedAt: null,
      inTimeline: true,
      notes: 'Box breathing outside',
      isBuffer: true,
    });

    const roundTrip = connectedTimeBlockToTimeBlockTask(connected);
    assert.equal(roundTrip.id, 'tbt_456');
    assert.equal(roundTrip.title, 'Buffer Break & Somatic Walk');
    assert.equal(roundTrip.scheduledTime, '14:30');
    assert.equal(roundTrip.completed, false);
    assert.equal(roundTrip.isBuffer, true);
  });
});

describe('Relationship Design: Backward-Compatible AppState Extension', () => {
  it('SeedData.createInitialState initializes valid schema v20 with connected domains', () => {
    const state: AppState = SeedData.createInitialState();
    assert.ok(state.v >= 20, `State schema is ${state.v}`);
    assert.ok(state.nodes.length > 0);
    // Connected domains are pre-seeded in v20
    assert.ok(Array.isArray(state.connectedDomains));
    assert.equal(state.connectedDomains.length, 14);
  });
});
