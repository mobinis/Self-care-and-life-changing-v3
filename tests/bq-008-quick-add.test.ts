import test from 'node:test';
import assert from 'node:assert/strict';
import {
  validateTaskPayload,
  validateGoalPayload,
  validateTimeBlockPayload,
  createQuickAddTask,
  createQuickAddGoal,
  createQuickAddTimeBlock
} from '../src/utils/quickAddHelpers';

test('BQ-008: validateTaskPayload enforces title and duration constraints', () => {
  assert.equal(validateTaskPayload({ title: '' }).valid, false);
  assert.equal(validateTaskPayload({ title: '   ' }).valid, false);
  assert.equal(validateTaskPayload({ title: 'Read book', estimatedDurationMinutes: 2 }).valid, false);
  assert.equal(validateTaskPayload({ title: 'Read book', scheduleTimeBlock: true, startTime: '' }).valid, false);
  assert.equal(validateTaskPayload({ title: 'Valid task', estimatedDurationMinutes: 25 }).valid, true);
});

test('BQ-008: validateGoalPayload validates non-empty title', () => {
  assert.equal(validateGoalPayload({ title: '' }).valid, false);
  assert.equal(validateGoalPayload({ title: 'Achieve Handstand Mastery' }).valid, true);
});

test('BQ-008: validateTimeBlockPayload validates date, start time format, and duration', () => {
  assert.equal(validateTimeBlockPayload({ title: '' }).valid, false);
  assert.equal(validateTimeBlockPayload({ title: 'Deep Work', date: '' }).valid, false);
  assert.equal(validateTimeBlockPayload({ title: 'Deep Work', date: '2026-11-03', startTime: 'invalid' }).valid, false);
  assert.equal(validateTimeBlockPayload({ title: 'Deep Work', date: '2026-11-03', startTime: '09:00', durationMinutes: 2 }).valid, false);
  assert.equal(validateTimeBlockPayload({ title: 'Deep Work', date: '2026-11-03', startTime: '09:00', durationMinutes: 45 }).valid, true);
});

test('BQ-008: createQuickAddTask generates task with linked time block when scheduleTimeBlock is enabled', () => {
  const result = createQuickAddTask({
    title: 'Review Somatic Research Papers',
    description: 'Literature review on autonomic nervous system',
    pillar: 'learn',
    priority: 'high',
    energyLevel: 'medium',
    estimatedDurationMinutes: 45,
    scheduledDate: '2026-11-03',
    scheduleTimeBlock: true,
    startTime: '10:00',
    goalId: 'goal_study_101',
    domainId: 'knowledge_learning'
  });

  assert.ok(result.task);
  assert.ok(result.timeBlock);
  assert.equal(result.task.title, 'Review Somatic Research Papers');
  assert.equal(result.task.goalId, 'goal_study_101');
  assert.equal(result.task.domainId, 'knowledge_learning');
  assert.equal(result.task.pillar, 'learn');
  assert.equal(result.task.isBacklog, false);
  assert.equal(result.task.timeBlockId, result.timeBlock.id);

  // Timeblock checks
  assert.equal(result.timeBlock.title, 'Review Somatic Research Papers');
  assert.equal(result.timeBlock.startTime, '10:00');
  assert.equal(result.timeBlock.endTime, '10:45');
  assert.equal(result.timeBlock.linkedEntityType, 'task');
  assert.equal(result.timeBlock.linkedEntityId, result.task.id);
  assert.equal(result.timeBlock.outcome, 'scheduled');
});

test('BQ-008: createQuickAddTask creates backlog task when scheduleTimeBlock is false', () => {
  const result = createQuickAddTask({
    title: 'Unscheduled Brain Dump Item',
    pillar: 'build',
    isBacklog: true
  });

  assert.ok(result.task);
  assert.equal(result.timeBlock, undefined);
  assert.equal(result.task.isBacklog, true);
  assert.equal(result.task.timeBlockId, null);
});

test('BQ-008: createQuickAddGoal constructs goal with initial milestones and 0% progress', () => {
  const goal = createQuickAddGoal({
    title: 'Run 10km under 50 minutes',
    description: 'Aerobic threshold progression',
    domainId: 'fitness_movement',
    priority: 'high',
    initialMilestones: ['Complete 5km base test', 'Run 8km interval session', 'Official 10km run']
  });

  assert.equal(goal.title, 'Run 10km under 50 minutes');
  assert.equal(goal.domainId, 'fitness_movement');
  assert.equal(goal.milestones.length, 3);
  assert.equal(goal.milestones[0].title, 'Complete 5km base test');
  assert.equal(goal.milestones[0].isCompleted, false);
  assert.equal(goal.progressPercent, 0);
  assert.equal(goal.status, 'active');
});

test('BQ-008: createQuickAddTimeBlock calculates end time and links entity', () => {
  const block = createQuickAddTimeBlock({
    title: 'Deep Focused Coding',
    date: '2026-11-03',
    startTime: '14:30',
    durationMinutes: 90,
    category: 'deep-work',
    linkedEntityType: 'task',
    linkedEntityId: 'task_abc_123'
  });

  assert.equal(block.startTime, '14:30');
  assert.equal(block.endTime, '16:00');
  assert.equal(block.estimatedDurationMinutes, 90);
  assert.equal(block.linkedEntityType, 'task');
  assert.equal(block.linkedEntityId, 'task_abc_123');
  assert.equal(block.outcome, 'scheduled');
});
