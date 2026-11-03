import test from 'node:test';
import assert from 'node:assert/strict';
import {
  connectedTimeBlockToTimeBlockTask,
  timeBlockTaskToConnectedTimeBlock,
  connectedTaskToTimeBlockTask,
  timeBlockTaskToConnectedTask,
  calculateGoalProgress,
  createProgressEvent
} from '../src/services/relationshipEngine';
import {
  syncTimeBlockingFromAppState,
  syncTimeBlockingToAppState,
  loadTimeBlockingState
} from '../src/utils/timeBlockingEngine';
import { SeedData } from '../src/data/seedData';
import type {
  ConnectedTask,
  ConnectedGoal,
  ConnectedTimeBlock,
  TimeBlockTask,
  AppState
} from '../src/types';

test('BQ-007: ConnectedTask to TimeBlockTask conversion', () => {
  const task: ConnectedTask = {
    id: 'task_test_1',
    title: 'Write high-performance database migration',
    description: 'Ensure backward compatibility with zero data loss',
    pillar: 'build',
    priority: 'high',
    status: 'todo',
    checklist: [],
    estimatedDurationMinutes: 45,
    actualDurationMinutes: 45,
    scheduledDate: '2026-11-03',
    timeBlockId: null,
    tags: ['deep-work'],
    notes: 'Focus on index optimization',
    isBacklog: true,
    createdAt: Date.now(),
    updatedAt: Date.now(),
    completedAt: null
  };

  const tb = connectedTaskToTimeBlockTask(task);
  assert.equal(tb.id, 'task_test_1');
  assert.equal(tb.title, 'Write high-performance database migration');
  assert.equal(tb.estimatedDurationMinutes, 45);
  assert.equal(tb.completed, false);
  assert.equal(tb.inTimeline, false); // Backlog task is not in timeline

  // Scheduled task with linked timeblock
  const block: ConnectedTimeBlock = {
    id: 'block_test_1',
    date: '2026-11-03',
    startTime: '10:00',
    endTime: '10:45',
    estimatedDurationMinutes: 45,
    actualDurationMinutes: 45,
    linkedEntityType: 'task',
    linkedEntityId: task.id,
    title: task.title,
    category: 'deep-work',
    tags: ['deep-work'],
    priority: 'high',
    designation: 'fixed',
    outcome: 'scheduled',
    checklist: [],
    notes: '',
    createdAt: Date.now(),
    updatedAt: Date.now()
  };

  const scheduledTb = connectedTaskToTimeBlockTask(task, block);
  assert.equal(scheduledTb.inTimeline, true);
  assert.equal(scheduledTb.scheduledTime, '10:00');
  assert.equal(scheduledTb.completed, false);
});

test('BQ-007: TimeBlockTask to ConnectedTask conversion', () => {
  const legacyTb: TimeBlockTask = {
    id: 'legacy_tb_42',
    title: 'Aerobic Mobility Routine',
    category: 'fitness',
    estimatedDurationMinutes: 30,
    actualDurationMinutes: 30,
    scheduledTime: '07:30',
    date: '2026-11-03',
    completed: true,
    completedAt: '2026-11-03T08:00:00Z',
    inTimeline: true,
    notes: 'Focus on thoracic mobility'
  };

  const connectedTask = timeBlockTaskToConnectedTask(legacyTb);
  assert.equal(connectedTask.id, 'legacy_tb_42');
  assert.equal(connectedTask.title, 'Aerobic Mobility Routine');
  assert.equal(connectedTask.pillar, 'body'); // Category 'fitness' maps to 'body'
  assert.equal(connectedTask.domainId, 'domain_fitness_movement');
  assert.equal(connectedTask.status, 'done');
  assert.equal(connectedTask.isBacklog, false);
  assert.equal(connectedTask.timeBlockId, 'legacy_tb_42');
  assert.ok(connectedTask.completedAt !== null);
});

test('BQ-007: syncTimeBlockingFromAppState consolidates scheduled blocks and backlog tasks', () => {
  const baseState: AppState = SeedData.createInitialState();

  const task1: ConnectedTask = {
    id: 'task_pool_1',
    title: 'Read research paper on sleep architecture',
    pillar: 'learn',
    priority: 'medium',
    status: 'todo',
    checklist: [],
    estimatedDurationMinutes: 30,
    scheduledDate: '2026-11-03',
    timeBlockId: null,
    tags: ['reading'],
    isBacklog: true,
    createdAt: Date.now(),
    updatedAt: Date.now()
  };

  const block1: ConnectedTimeBlock = {
    id: 'block_time_1',
    date: '2026-11-03',
    startTime: '14:00',
    endTime: '15:00',
    estimatedDurationMinutes: 60,
    linkedEntityType: 'standalone',
    linkedEntityId: null,
    title: 'Core Architecture Review',
    category: 'deep-work',
    tags: ['architecture'],
    priority: 'critical',
    designation: 'fixed',
    outcome: 'scheduled',
    checklist: [],
    createdAt: Date.now(),
    updatedAt: Date.now()
  };

  baseState.connectedTasks = [task1];
  baseState.connectedTimeBlocks = [block1];

  const tbState = syncTimeBlockingFromAppState(baseState);
  assert.equal(tbState.tasks.length, 2);

  const foundBlock = tbState.tasks.find(t => t.id === 'block_time_1');
  assert.ok(foundBlock);
  assert.equal(foundBlock?.inTimeline, true);
  assert.equal(foundBlock?.scheduledTime, '14:00');

  const foundPoolTask = tbState.tasks.find(t => t.id === 'task_pool_1');
  assert.ok(foundPoolTask);
  assert.equal(foundPoolTask?.inTimeline, false);
});

test('BQ-007: syncTimeBlockingToAppState writes unified blocks and tasks to AppState', () => {
  const baseState: AppState = SeedData.createInitialState();
  baseState.connectedTasks = [];
  baseState.connectedTimeBlocks = [];

  const tasksToSync: TimeBlockTask[] = [
    {
      id: 'task_synced_1',
      title: 'Sprint Retrospective',
      category: 'admin',
      estimatedDurationMinutes: 45,
      actualDurationMinutes: 45,
      scheduledTime: '16:00',
      date: '2026-11-03',
      completed: true,
      inTimeline: true
    },
    {
      id: 'task_synced_2',
      title: 'Unscheduled Brain Dump Note',
      category: 'creative',
      estimatedDurationMinutes: 20,
      scheduledTime: '',
      date: '2026-11-03',
      completed: false,
      inTimeline: false
    }
  ];

  const updatedAppState = syncTimeBlockingToAppState(tasksToSync, baseState);
  
  // Timeline item must be in connectedTimeBlocks
  assert.equal(updatedAppState.connectedTimeBlocks?.length, 1);
  assert.equal(updatedAppState.connectedTimeBlocks?.[0].id, 'task_synced_1');
  assert.equal(updatedAppState.connectedTimeBlocks?.[0].outcome, 'completed');

  // Both items must be represented in connectedTasks
  assert.equal(updatedAppState.connectedTasks?.length, 2);
  const scheduledTask = updatedAppState.connectedTasks?.find(t => t.id === 'task_synced_1');
  const backlogTask = updatedAppState.connectedTasks?.find(t => t.id === 'task_synced_2');

  assert.ok(scheduledTask);
  assert.equal(scheduledTask?.status, 'done');
  assert.equal(scheduledTask?.isBacklog, false);

  assert.ok(backlogTask);
  assert.equal(backlogTask?.status, 'todo');
  assert.equal(backlogTask?.isBacklog, true);
});

test('BQ-007: Goal milestone completion and progress recalculation', () => {
  const goal: ConnectedGoal = {
    id: 'goal_calisthenics_front_lever',
    title: 'Master Front Lever Hold',
    description: 'Build scapular depression and core anti-extension power',
    priority: 'high',
    status: 'in_progress',
    skillIds: ['skill_calisthenics'],
    taskIds: ['task_adv_tuck', 'task_straddle'],
    habitIds: [],
    milestones: [
      { id: 'm1', title: '15s Advanced Tuck Lever', isCompleted: true },
      { id: 'm2', title: '10s Straddle Lever', isCompleted: false },
      { id: 'm3', title: '5s Full Front Lever', isCompleted: false }
    ],
    progressPercent: 0,
    tags: ['calisthenics', 'strength'],
    createdAt: Date.now(),
    updatedAt: Date.now()
  };

  const tasks: ConnectedTask[] = [
    {
      id: 'task_adv_tuck',
      title: 'Weighted tuck holds 5x15s',
      pillar: 'body',
      priority: 'high',
      status: 'done',
      checklist: [],
      estimatedDurationMinutes: 20,
      tags: [],
      isBacklog: false,
      createdAt: Date.now(),
      updatedAt: Date.now()
    },
    {
      id: 'task_straddle',
      title: 'Straddle eccentrics 4x3 reps',
      pillar: 'body',
      priority: 'medium',
      status: 'todo',
      checklist: [],
      estimatedDurationMinutes: 20,
      tags: [],
      isBacklog: false,
      createdAt: Date.now(),
      updatedAt: Date.now()
    }
  ];

  // Total units: 3 milestones + 2 tasks = 5 units.
  // Completed units: 1 milestone (m1) + 1 task (task_adv_tuck) = 2 units.
  // Expected progress: 2 / 5 = 40%
  const progress = calculateGoalProgress(goal, tasks);
  assert.equal(progress, 40);

  // Complete second milestone: 2 milestones + 1 task = 3 / 5 = 60%
  goal.milestones[1].isCompleted = true;
  const progress2 = calculateGoalProgress(goal, tasks);
  assert.equal(progress2, 60);
});

test('BQ-007: Progress event generation preserves metadata and calculates XP', () => {
  const pe = createProgressEvent({
    sourceEntityType: 'task',
    sourceEntityId: 'task_100',
    pillar: 'build',
    xpEarned: 15,
    coinsEarned: 5,
    dateStr: '2026-11-03',
    metadata: { title: 'Implement BQ-007 Task Architecture' }
  });

  assert.ok(pe.id.startsWith('pe_'));
  assert.equal(pe.sourceEntityType, 'task');
  assert.equal(pe.sourceEntityId, 'task_100');
  assert.equal(pe.pillar, 'build');
  assert.equal(pe.xpEarned, 15);
  assert.equal(pe.coinsEarned, 5);
  assert.equal(pe.date, '2026-11-03');
  assert.equal(pe.metadata?.title, 'Implement BQ-007 Task Architecture');
});
