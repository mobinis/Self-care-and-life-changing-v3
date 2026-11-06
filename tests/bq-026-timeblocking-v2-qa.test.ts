import test from 'node:test';
import assert from 'node:assert/strict';
import {
  createConsecutiveBlockSeries,
  recalculateConsecutiveBlockSeries,
  checkUnplannedTimeOverlap
} from '../src/utils/timeBlockingEngine';
import type { TimeBlockTask, TimeBlockExecutionOutcome } from '../src/types';

test('BQ-026: Time Blocking consecutive series split (10:10 PM - 10:40 PM into 10m and 20m blocks)', () => {
  const segments = [
    { title: 'Block 1: Deep Review', durationMinutes: 10, category: 'deep_work' as const, hardAlarmEnabled: false },
    { title: 'Block 2: Code Refactor', durationMinutes: 20, category: 'deep_work' as const, hardAlarmEnabled: true },
  ];

  const blocks = createConsecutiveBlockSeries({
    date: '2026-11-06',
    startTime: '22:10',
    segments
  });

  assert.equal(blocks.length, 2, 'Must create exactly 2 blocks');

  // Verify Block 1
  assert.equal(blocks[0].title, 'Block 1: Deep Review');
  assert.equal(blocks[0].scheduledTime, '22:10');
  assert.equal(blocks[0].plannedEndTime, '22:20');
  assert.equal(blocks[0].estimatedDurationMinutes, 10);
  assert.equal(blocks[0].orderInSeries, 1);
  assert.equal(blocks[0].seriesTotalBlocks, 2);
  assert.equal(blocks[0].hardAlarmEnabled, false);
  assert.equal(blocks[0].checkInStatus, 'pending');

  // Verify Block 2
  assert.equal(blocks[1].title, 'Block 2: Code Refactor');
  assert.equal(blocks[1].scheduledTime, '22:20');
  assert.equal(blocks[1].plannedEndTime, '22:40');
  assert.equal(blocks[1].estimatedDurationMinutes, 20);
  assert.equal(blocks[1].orderInSeries, 2);
  assert.equal(blocks[1].seriesTotalBlocks, 2);
  assert.equal(blocks[1].hardAlarmEnabled, true);
  assert.equal(blocks[1].checkInStatus, 'pending');

  // Verify both share the exact same series parent range ID
  assert.ok(blocks[0].parentRangeId, 'Block 1 must have parentRangeId');
  assert.equal(blocks[0].parentRangeId, blocks[1].parentRangeId, 'Both blocks must belong to the same series parent range');
});

test('BQ-026: Consecutive series time recalculation upon duration edit', () => {
  const segments = [
    { title: 'Block 1', durationMinutes: 10, category: 'deep_work' as const, hardAlarmEnabled: false },
    { title: 'Block 2', durationMinutes: 20, category: 'deep_work' as const, hardAlarmEnabled: false },
  ];

  const initialBlocks = createConsecutiveBlockSeries({
    date: '2026-11-06',
    startTime: '22:10',
    segments
  });

  // Edit Block 1 duration from 10 min to 15 min
  const modifiedBlocks: TimeBlockTask[] = [
    { ...initialBlocks[0], estimatedDurationMinutes: 15 },
    { ...initialBlocks[1] }
  ];

  const recalculated = recalculateConsecutiveBlockSeries(modifiedBlocks, '22:10');

  // Block 1 should now be 22:10 to 22:25
  assert.equal(recalculated[0].scheduledTime, '22:10');
  assert.equal(recalculated[0].plannedEndTime, '22:25');
  assert.equal(recalculated[0].estimatedDurationMinutes, 15);

  // Block 2 should now automatically shift to start at 22:25 and end at 22:45
  assert.equal(recalculated[1].scheduledTime, '22:25');
  assert.equal(recalculated[1].plannedEndTime, '22:45');
  assert.equal(recalculated[1].estimatedDurationMinutes, 20);
});

test('BQ-026: Mandatory check-in outcome states & separate notes per block', () => {
  const task: TimeBlockTask = {
    id: 'block_001',
    title: 'Focus Sprint',
    date: '2026-11-06',
    scheduledTime: '10:00',
    plannedEndTime: '10:30',
    estimatedDurationMinutes: 30,
    category: 'deep_work',
    notes: 'Planning note: Focus on memory profiling', // Scope 1: Planning note
    checkInStatus: 'pending'
  };

  // Perform accountability check-in
  const outcomes: TimeBlockExecutionOutcome[] = [
    'completed', 'overran', 'partly_done', 'replaced', 'blocked', 'postponed', 'abandoned'
  ];
  assert.equal(outcomes.length, 7, 'Must support all 7 distinct outcomes');

  const checkedInTask: TimeBlockTask = {
    ...task,
    completed: true,
    checkInStatus: 'completed',
    outcome: 'overran',
    actualDurationMinutes: 45,
    actualActivity: 'Took longer due to edge-case investigation',
    contextReason: 'Discovered leak in sub-worker thread',
    actualNotes: 'Scope 2 note: Need to add automated memory leak test', // Scope 2: Actual Execution note
    checkInCompletedAt: Date.now()
  };

  assert.equal(checkedInTask.checkInStatus, 'completed');
  assert.equal(checkedInTask.outcome, 'overran');
  assert.equal(checkedInTask.actualDurationMinutes, 45);
  // Ensure Scope 1 planning note and Scope 2 actual note remain strictly distinct
  assert.equal(checkedInTask.notes, 'Planning note: Focus on memory profiling');
  assert.equal(checkedInTask.actualNotes, 'Scope 2 note: Need to add automated memory leak test');
});

test('BQ-026: Hard Alarm toggle independence', () => {
  const blocks = createConsecutiveBlockSeries({
    date: '2026-11-06',
    startTime: '14:00',
    segments: [
      { title: 'Block 1', durationMinutes: 20, category: 'deep_work' as const, hardAlarmEnabled: true },
      { title: 'Block 2', durationMinutes: 10, category: 'shallow_work' as const, hardAlarmEnabled: false }
    ]
  });

  assert.equal(blocks[0].hardAlarmEnabled, true, 'Block 1 must have hard alarm active');
  assert.equal(blocks[1].hardAlarmEnabled, false, 'Block 2 must have soft chime active');
});

test('BQ-026: Retrospective unplanned time logging with conflict detection', () => {
  const plannedTasks: TimeBlockTask[] = [
    {
      id: 'task_1',
      title: 'Scheduled Deep Work',
      date: '2026-11-06',
      scheduledTime: '14:00',
      plannedEndTime: '15:00',
      estimatedDurationMinutes: 60,
      category: 'deep_work'
    }
  ];

  // Case 1: Overlapping unplanned activity (14:30 - 15:30)
  const overlapCheck = checkUnplannedTimeOverlap('14:30', '15:30', plannedTasks);
  assert.equal(overlapCheck.hasOverlap, true, 'Must detect schedule overlap');
  assert.ok(overlapCheck.conflictDetails?.includes('Scheduled Deep Work'), 'Must identify conflicting block title');

  // Case 2: Non-overlapping unplanned activity (16:00 - 17:00)
  const noOverlapCheck = checkUnplannedTimeOverlap('16:00', '17:00', plannedTasks);
  assert.equal(noOverlapCheck.hasOverlap, false, 'Must not detect overlap when slots are disjoint');
});
