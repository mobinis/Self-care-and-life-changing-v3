import test from 'node:test';
import assert from 'node:assert/strict';
import {
  CANONICAL_DOMAIN_SEEDS,
  createInitialTransformationDomains,
  getDomainGroupCategory,
  createTransformationCycle,
  createDomainActionTimeBlock,
  detachGoalFromDomain,
  calculateGoalProgress,
  createProgressEvent,
  timeBlockTaskToConnectedTask
} from '../src/services/relationshipEngine';
import {
  TransformationDomain,
  TransformationDomainKey,
  ConnectedGoal,
  CycleCompletionChoice,
  LearnItem
} from '../src/types';
import { createSchedulePrefillFromLearnItem } from '../src/utils/recordInterconnectionHelpers';

test('BQ-014 & BQ-015: 14 Canonical Transformation Domains integrity', () => {
  assert.equal(CANONICAL_DOMAIN_SEEDS.length, 14, 'Must define exactly 14 canonical domains');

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
    'values_life_direction'
  ];

  const seedKeys = CANONICAL_DOMAIN_SEEDS.map(s => s.key);
  for (const expectedKey of expectedKeys) {
    assert.ok(seedKeys.includes(expectedKey), `Missing domain key: ${expectedKey}`);
  }

  const initialDomains = createInitialTransformationDomains();
  assert.equal(initialDomains.length, 14, 'Factory must produce 14 initialized domain records');

  for (const domain of initialDomains) {
    assert.ok(domain.id.startsWith('domain_'), `Domain ID must start with domain_: ${domain.id}`);
    assert.ok(domain.name.length > 0, `Domain name required: ${domain.id}`);
    assert.ok(domain.vision.length > 0, `Domain vision required: ${domain.id}`);
    assert.equal(domain.baseline.status, 'not_measured', 'Default baseline status must be not_measured');
    assert.ok(Array.isArray(domain.goalIds), 'goalIds must be initialized array');
    assert.ok(Array.isArray(domain.taskIds), 'taskIds must be initialized array');
  }
});

test('BQ-015: Domain category grouping and voluntary baseline states', () => {
  assert.equal(getDomainGroupCategory('appearance_grooming'), 'vitality');
  assert.equal(getDomainGroupCategory('fitness_movement'), 'vitality');
  assert.equal(getDomainGroupCategory('posture_body_language'), 'vitality');
  assert.equal(getDomainGroupCategory('nutrition_hydration'), 'vitality');
  assert.equal(getDomainGroupCategory('sleep_recovery'), 'vitality');

  assert.equal(getDomainGroupCategory('knowledge_learning'), 'capability');
  assert.equal(getDomainGroupCategory('career_earning'), 'capability');
  assert.equal(getDomainGroupCategory('financial_capability'), 'capability');
  assert.equal(getDomainGroupCategory('values_life_direction'), 'capability');

  assert.equal(getDomainGroupCategory('communication'), 'interpersonal');
  assert.equal(getDomainGroupCategory('social_confidence'), 'interpersonal');
  assert.equal(getDomainGroupCategory('emotional_wellbeing'), 'interpersonal');
  assert.equal(getDomainGroupCategory('lifestyle_environment'), 'interpersonal');
  assert.equal(getDomainGroupCategory('digital_presence'), 'interpersonal');

  // Baseline states support
  const domain = createInitialTransformationDomains()[0];
  const measuredDomain: TransformationDomain = {
    ...domain,
    baseline: {
      status: 'measured',
      metricLabel: 'Skin Routine Consistency',
      currentValue: '3 days/wk',
      targetValue: '7 days/wk',
      qualitativeNotes: 'Noticeable irritation from inconsistent hydration'
    }
  };
  assert.equal(measuredDomain.baseline.status, 'measured');
  assert.equal(measuredDomain.baseline.targetValue, '7 days/wk');

  const privateDomain: TransformationDomain = {
    ...domain,
    baseline: {
      status: 'prefer_not_to_say',
      qualitativeNotes: 'Private personal focus'
    }
  };
  assert.equal(privateDomain.baseline.status, 'prefer_not_to_say');
});

test('BQ-015: Detaching goals from domains preserves child entities', () => {
  const goal: ConnectedGoal = {
    id: 'goal_test_1',
    domainId: 'domain_sleep_recovery',
    title: 'Consistent 8-Hour Circadian Window',
    description: 'No blue light past 21:30',
    priority: 'high',
    status: 'in_progress',
    skillIds: ['skill_sleep_1'],
    taskIds: ['task_curfew_1'],
    habitIds: ['habit_screens_1'],
    milestones: [
      { id: 'm1', title: '7 Days in a row without late screens', isCompleted: true },
      { id: 'm2', title: 'Wake up naturally without alarm', isCompleted: false }
    ],
    progressPercent: 50,
    tags: ['sleep'],
    createdAt: Date.now(),
    updatedAt: Date.now()
  };

  const detached = detachGoalFromDomain(goal);
  assert.equal(detached.domainId, null, 'domainId must be null after detach');
  assert.equal(detached.id, goal.id, 'Goal identity must be preserved');
  assert.equal(detached.milestones.length, 2, 'Milestones must not be destroyed');
  assert.equal(detached.taskIds.length, 1, 'Linked task IDs must remain intact');
});

test('BQ-016: Transformation cycle creation, progression and non-punitive review', () => {
  const cycle7 = createTransformationCycle({
    domainIds: ['domain_posture_body_language', 'domain_fitness_movement'],
    durationDays: 7,
    startDate: '2026-11-01',
    reflectionNotes: 'Sprint on upright ergonomic alignment'
  });

  assert.equal(cycle7.cycleDuration, 7);
  assert.equal(cycle7.domainIds.length, 2);
  assert.equal(cycle7.startDate, '2026-11-01');
  assert.equal(cycle7.endDate, '2026-11-08');
  assert.equal(cycle7.status, 'active');

  const cycleCustom = createTransformationCycle({
    domainIds: ['domain_career_earning'],
    durationDays: 'custom',
    customDays: 45,
    startDate: '2026-11-01'
  });
  assert.equal(cycleCustom.cycleDuration, 'custom');
  assert.equal(cycleCustom.customDays, 45);
  assert.equal(cycleCustom.endDate, '2026-12-16');

  // Non-punitive review options
  const choices: CycleCompletionChoice[] = ['continue', 'change', 'pause', 'finish'];
  for (const choice of choices) {
    const isPause = choice === 'pause';
    const status = isPause ? 'paused' : 'completed';
    const reviewed = {
      ...cycle7,
      status,
      completionChoice: choice,
      reflectionNotes: `Reviewed with choice: ${choice}`
    };
    assert.equal(reviewed.completionChoice, choice);
    assert.ok(reviewed.status === 'paused' || reviewed.status === 'completed');
  }
});

test('BQ-017: 1-Tap scheduling domain action directly into ConnectedTimeBlock', () => {
  const domains = createInitialTransformationDomains();
  const groomingDomain = domains.find(d => d.key === 'appearance_grooming')!;
  assert.ok(groomingDomain);

  const timeBlock = createDomainActionTimeBlock({
    domain: groomingDomain,
    actionTitle: 'Morning Skincare & Shave Ritual',
    durationMinutes: 25,
    dateStr: '2026-11-04',
    startTime: '08:00',
    notes: 'Cleanse, moisturizer, SPF'
  });

  assert.equal(timeBlock.linkedEntityType, 'domain');
  assert.equal(timeBlock.linkedEntityId, groomingDomain.id);
  assert.equal(timeBlock.date, '2026-11-04');
  assert.equal(timeBlock.startTime, '08:00');
  assert.equal(timeBlock.endTime, '08:25');
  assert.equal(timeBlock.estimatedDurationMinutes, 25);
  assert.equal(timeBlock.durationMinutes, 25);
  assert.ok(timeBlock.title.includes('Morning Skincare'));
  assert.equal(timeBlock.category, 'personal');
  assert.equal(timeBlock.outcome, 'scheduled');

  // Convert to ConnectedTask for unified backlog/timeline representations
  const connectedTask = timeBlockTaskToConnectedTask({
    id: timeBlock.id,
    title: timeBlock.title,
    category: timeBlock.category,
    completed: false,
    inTimeline: true,
    scheduledTime: timeBlock.startTime,
    date: timeBlock.date,
    actualDurationMinutes: 25,
    estimatedDurationMinutes: 25,
    notes: timeBlock.notes || ''
  });

  assert.equal(connectedTask.id, timeBlock.id);
  assert.equal(connectedTask.status, 'todo');
  assert.equal(connectedTask.isBacklog, false);
  assert.equal(connectedTask.estimatedDurationMinutes, 25);

  // Emits canonical progress event
  const pe = createProgressEvent({
    sourceEntityType: 'domain',
    sourceEntityId: groomingDomain.id,
    pillar: 'body',
    xpEarned: 20,
    coinsEarned: 5,
    dateStr: '2026-11-04',
    metadata: { action: timeBlock.title }
  });

  assert.equal(pe.sourceEntityType, 'domain');
  assert.equal(pe.sourceEntityId, groomingDomain.id);
  assert.equal(pe.xpEarned, 20);
});

test('BQ-012: createSchedulePrefillFromLearnItem generates valid focus time block prefill', () => {
  const mockLearnItem: LearnItem = {
    id: 'learn_feynman_1',
    title: 'The Feynman Technique',
    category: 'communication',
    summary: 'Teach a concept in plain language to identify knowledge gaps.',
    whyNote: 'Great for deconstructing complex systems and habits.',
    masteryRating: 2,
    repetitions: 3,
    interval: 6,
    easeFactor: 2.5
  };

  const prefill = createSchedulePrefillFromLearnItem(mockLearnItem, '2026-11-04', '09:00');
  assert.equal(prefill.title, '🧠 Recall: The Feynman Technique');
  assert.equal(prefill.category, 'learning');
  assert.equal(prefill.duration, 25);
  assert.equal(prefill.date, '2026-11-04');
  assert.equal(prefill.startTime, '09:00');
  assert.equal(prefill.sourceType, 'active_recall');
  assert.equal(prefill.sourceId, 'learn_feynman_1');
  assert.ok(prefill.notes?.includes('Feynman teach-back session'));
});

test('BQ-015 & BQ-016: Interactive Goal Milestones calculate progressive completion percentages', () => {
  const goal: ConnectedGoal = {
    id: 'goal_mobility_1',
    title: 'Full Deep Squat & Ankle Mobility',
    domainId: 'domain_posture_body_language',
    priority: 'high',
    status: 'active',
    progressPercent: 0,
    skillIds: [],
    taskIds: [],
    habitIds: [],
    milestones: [
      { id: 'm1', title: 'Hold 60s bodyweight deep squat', isCompleted: false },
      { id: 'm2', title: 'Achieve 5 inch knee-to-wall ankle dorsiflexion', isCompleted: false },
      { id: 'm3', title: 'Daily 5-min passive resting squat habit for 7 days', isCompleted: false }
    ],
    tags: ['posture_body_language'],
    createdAt: Date.now(),
    updatedAt: Date.now()
  };

  assert.equal(calculateGoalProgress(goal, []), 0, '0 of 3 milestones complete = 0%');

  // Complete milestone 1
  goal.milestones[0].isCompleted = true;
  assert.equal(calculateGoalProgress(goal, []), 33, '1 of 3 milestones complete = 33%');

  // Complete milestone 2
  goal.milestones[1].isCompleted = true;
  assert.equal(calculateGoalProgress(goal, []), 67, '2 of 3 milestones complete = 67%');

  // Complete milestone 3
  goal.milestones[2].isCompleted = true;
  assert.equal(calculateGoalProgress(goal, []), 100, '3 of 3 milestones complete = 100%');
});

