import test from 'node:test';
import assert from 'node:assert/strict';
import { detectTimeBlockOverlaps, calculateGroupedBlockProgress } from '../src/utils/timeBlockingEngine';
import { getAppStateInventory, validateBackupPayload, verifyOfflineAndPrivacySafeguards } from '../src/utils/backupRestore';
import { ConnectedTimeBlock, ConnectedTask, AppState } from '../src/types';

test('Milestone 13 - detectTimeBlockOverlaps identifies overlapping time intervals', () => {
  const blocks: ConnectedTimeBlock[] = [
    {
      id: 'tb_1',
      title: 'Deep Work Block A',
      date: '2026-11-04',
      startTime: '09:00',
      endTime: '11:00',
      allocatedTaskIds: ['task_1']
    },
    {
      id: 'tb_2',
      title: 'Colliding Meeting',
      date: '2026-11-04',
      startTime: '10:30',
      endTime: '11:30',
      allocatedTaskIds: ['task_2']
    },
    {
      id: 'tb_3',
      title: 'Disjoint Afternoon Block',
      date: '2026-11-04',
      startTime: '14:00',
      endTime: '16:00',
      allocatedTaskIds: []
    }
  ];

  const overlaps = detectTimeBlockOverlaps(blocks);
  assert.strictEqual(overlaps.length, 1, 'Should find exactly one collision pair');
  assert.strictEqual(overlaps[0].blockA.id, 'tb_1');
  assert.strictEqual(overlaps[0].blockB.id, 'tb_2');
  assert.strictEqual(overlaps[0].date, '2026-11-04');
});

test('Milestone 13 - detectTimeBlockOverlaps ignores non-overlapping blocks across different dates', () => {
  const blocks: ConnectedTimeBlock[] = [
    {
      id: 'tb_1',
      title: 'Morning Block Day 1',
      date: '2026-11-04',
      startTime: '09:00',
      endTime: '11:00'
    },
    {
      id: 'tb_2',
      title: 'Morning Block Day 2',
      date: '2026-11-05',
      startTime: '09:00',
      endTime: '11:00'
    }
  ];

  const overlaps = detectTimeBlockOverlaps(blocks);
  assert.strictEqual(overlaps.length, 0, 'Different dates must not collide');
});

test('Milestone 13 - calculateGroupedBlockProgress computes aggregate completion ratio', () => {
  const mockTasks: ConnectedTask[] = [
    {
      id: 't_1',
      title: 'Refactor Core Engine',
      completed: true,
      priority: 'high',
      energyLevel: 'deep_focus',
      pillar: 'mind',
      skillIds: [],
      subtasks: [],
      tags: [],
      createdAt: 1000,
      updatedAt: 1000
    },
    {
      id: 't_2',
      title: 'Write Unit Tests',
      completed: false,
      priority: 'high',
      energyLevel: 'deep_focus',
      pillar: 'mind',
      skillIds: [],
      subtasks: [],
      tags: [],
      createdAt: 1000,
      updatedAt: 1000
    },
    {
      id: 't_3',
      title: 'Document API Endpoints',
      completed: true,
      priority: 'medium',
      energyLevel: 'low',
      pillar: 'craft',
      skillIds: [],
      subtasks: [],
      tags: [],
      createdAt: 1000,
      updatedAt: 1000
    }
  ];

  const blockWithTwoTasks: ConnectedTimeBlock = {
    id: 'tb_multi',
    title: 'Focus Sprint',
    date: '2026-11-04',
    startTime: '09:00',
    endTime: '11:00',
    allocatedTaskIds: ['t_1', 't_2']
  };

  const progress = calculateGroupedBlockProgress(blockWithTwoTasks, mockTasks);
  assert.strictEqual(progress.totalTasks, 2);
  assert.strictEqual(progress.completedTasks, 1);
  assert.strictEqual(progress.percentComplete, 50);

  const blockAllDone: ConnectedTimeBlock = {
    id: 'tb_done',
    title: 'Wrap Up',
    date: '2026-11-04',
    startTime: '16:00',
    endTime: '17:00',
    allocatedTaskIds: ['t_1', 't_3']
  };

  const progressDone = calculateGroupedBlockProgress(blockAllDone, mockTasks);
  assert.strictEqual(progressDone.percentComplete, 100);

  const emptyBlock: ConnectedTimeBlock = {
    id: 'tb_empty',
    title: 'Free Buffer',
    date: '2026-11-04',
    startTime: '12:00',
    endTime: '13:00'
  };

  const progressEmpty = calculateGroupedBlockProgress(emptyBlock, mockTasks);
  assert.strictEqual(progressEmpty.totalTasks, 0);
  assert.strictEqual(progressEmpty.percentComplete, 0);
});

test('Milestone 14 - getAppStateInventory tracks Schema v21 explorations and compounding metrics', () => {
  const mockState: Partial<AppState> = {
    v: 21,
    nodes: [],
    connectedTasks: [],
    connectedGoals: [],
    connectedTimeBlocks: [],
    workoutSessions: [],
    readingSessions: [],
    jr: [],
    weeklyReviews: [],
    explorations: [
      {
        id: 'exp_1',
        title: 'Learn Rust Async Architecture',
        description: 'Explore Tokio runtimes',
        type: 'project',
        tagIds: [],
        motivation: 'High throughput network services',
        notes: '',
        researchQuestions: [],
        savedResources: [],
        priority: 'high',
        status: 'researching',
        createdTaskIds: [],
        subtasks: [],
        createdAt: Date.now(),
        updatedAt: Date.now()
      }
    ],
    compoundingMetrics: [
      {
        id: 'comp_1',
        goalId: 'goal_1',
        unit: 'calisthenics reps',
        baselineValue: 20,
        targetValue: 100,
        currentValue: 45,
        cumulativeHistory: []
      }
    ],
    coins: 450,
    ev: [{ x: 500 }]
  };

  const inv = getAppStateInventory(mockState as AppState);
  assert.strictEqual(inv.explorationsCount, 1);
  assert.strictEqual(inv.compoundingCount, 1);
  assert.strictEqual(inv.coins, 450);
  assert.strictEqual(inv.xp, 500);
});

test('Milestone 14 - validateBackupPayload computes inventoryDiff with explorations and compounding', () => {
  const curState: Partial<AppState> = {
    v: 21,
    nodes: [],
    explorations: [],
    compoundingMetrics: []
  };

  const incomingPayload = JSON.stringify({
    v: 21,
    nodes: [],
    explorations: [
      { id: 'exp_incoming_1', title: 'Japanese Study', type: 'idea', priority: 'medium', status: 'idea', researchQuestions: [], savedResources: [], createdTaskIds: [], subtasks: [], createdAt: 1, updatedAt: 1 }
    ],
    compoundingMetrics: [
      { id: 'comp_1', goalId: 'g1', unit: 'pages', baselineValue: 0, targetValue: 5000, currentValue: 1200, cumulativeHistory: [] },
      { id: 'comp_2', goalId: 'g2', unit: 'EUR', baselineValue: 1000, targetValue: 50000, currentValue: 15000, cumulativeHistory: [] }
    ]
  });

  const res = validateBackupPayload(incomingPayload, curState as AppState);
  assert.strictEqual(res.valid, true);
  assert.ok(res.inventoryDiff);
  assert.strictEqual(res.inventoryDiff.explorations.current, 0);
  assert.strictEqual(res.inventoryDiff.explorations.incoming, 1);
  assert.strictEqual(res.inventoryDiff.compounding.current, 0);
  assert.strictEqual(res.inventoryDiff.compounding.incoming, 2);
});

test('Milestone 14 - verifyOfflineAndPrivacySafeguards guarantees 0 cloud transmissions and local privacy', () => {
  const mockState: Partial<AppState> = {
    nodes: [],
    connectedTasks: [],
    connectedGoals: [],
    connectedTimeBlocks: [],
    explorations: [{ id: 'e1' } as any],
    compoundingMetrics: [{ id: 'c1' } as any],
    pinLockEnabled: true,
    pinHash: 'e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855'
  };

  const audit = verifyOfflineAndPrivacySafeguards(mockState as AppState);
  assert.strictEqual(audit.isOfflineSafe, true);
  assert.strictEqual(audit.networkTransmissionBytes, 0);
  assert.strictEqual(audit.cloudDependenciesActive, 0);
  assert.strictEqual(audit.pinSecurityConfigured, true);
  assert.strictEqual(audit.totalRecordsCount, 2);
});
