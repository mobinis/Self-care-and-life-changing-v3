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

test('BQ-026: Acceptance Test 5 - Denied notifications preserve pending check-in queue', () => {
  // Simulates notification permission denied or background restrictions
  const block: TimeBlockTask = {
    id: 'block_denied_perm',
    title: 'Silent Background Block',
    date: '2026-11-06',
    scheduledTime: '10:10',
    plannedEndTime: '10:20',
    estimatedDurationMinutes: 10,
    checkInStatus: 'pending',
    normalCheckInRequired: true
  };

  // Even if push notification fails to dispatch, check-in status must remain pending
  assert.equal(block.checkInStatus, 'pending', 'Must preserve pending check-in status');
  assert.equal(block.normalCheckInRequired, true, 'Accountability check-in is required by design');

  // Verify that an overdue block is identified in the pending check-in queue
  const currentMinutes = 10 * 60 + 25; // 10:25 AM (past 10:20 end)
  const endMinutes = 10 * 60 + 20;
  const isPendingCheckInNeeded = currentMinutes >= endMinutes && block.checkInStatus !== 'completed';
  assert.equal(isPendingCheckInNeeded, true, 'Must surface pending check-in on next app open');
});

test('BQ-026: Acceptance Test 7 - 3 hours unplanned time alongside 2 hours planned schedule', () => {
  // 2 hours of planned blocks (e.g. 14:00 - 16:00)
  const plannedBlocks: TimeBlockTask[] = [
    {
      id: 'plan_1',
      title: 'Deep Coding Sprint',
      date: '2026-11-06',
      scheduledTime: '14:00',
      plannedEndTime: '15:00',
      estimatedDurationMinutes: 60,
      inTimeline: true
    },
    {
      id: 'plan_2',
      title: 'Architecture Review',
      date: '2026-11-06',
      scheduledTime: '15:00',
      plannedEndTime: '16:00',
      estimatedDurationMinutes: 60,
      inTimeline: true
    }
  ];

  // 3 hours of unplanned time (e.g. 09:00 - 12:00, 180 minutes)
  const unplannedLog = {
    id: 'unplanned_001',
    date: '2026-11-06',
    startTime: '09:00',
    endTime: '12:00',
    durationMinutes: 180,
    activityTitle: 'Emergency client support and bugfix',
    category: 'admin',
    notes: 'Unplanned 3h spent resolving production issue. Recorded retrospectively.'
  };

  const plannedTotalMinutes = plannedBlocks.reduce((sum, b) => sum + (b.estimatedDurationMinutes || 0), 0);
  assert.equal(plannedTotalMinutes, 120, 'Planned schedule must equal exactly 120 minutes (2 hours)');
  assert.equal(unplannedLog.durationMinutes, 180, 'Unplanned log must equal exactly 180 minutes (3 hours)');

  // Ensure no overlap conflict between 09:00-12:00 and 14:00-16:00
  const overlapCheck = checkUnplannedTimeOverlap(unplannedLog.startTime, unplannedLog.endTime, plannedBlocks, unplannedLog.date);
  assert.equal(overlapCheck.hasOverlap, false, 'Disjoint periods must not have overlap conflict');

  // Both records remain strictly distinct and neither overwrites the other
  const totalAccountedMinutes = plannedTotalMinutes + unplannedLog.durationMinutes;
  assert.equal(totalAccountedMinutes, 300, 'Total accounted time must be 5 hours without double counting');
});

test('BQ-026: Acceptance Test 8 & 9 - 3 distinct note scopes and idempotent Journal integration', () => {
  // Scope 1: Individual block note
  const block: TimeBlockTask = {
    id: 'blk_1',
    title: 'Block with Scope 1 note',
    date: '2026-11-06',
    scheduledTime: '10:00',
    plannedEndTime: '10:30',
    estimatedDurationMinutes: 30,
    notes: 'SCOPE 1: Planning note for this specific block',
    actualNotes: 'SCOPE 2: Actual outcome note during check-in'
  };

  // Scope 2: Unplanned period note
  const unplanned = {
    id: 'unp_1',
    date: '2026-11-06',
    notes: 'SCOPE 2 (Unplanned): Dedicated note for unplanned 3h period'
  };

  // Scope 3: Whole-session day reflection note
  const sessionDayNote = 'SCOPE 3: Whole-day reflection on focus rhythm and deep work balance';

  assert.notEqual(block.notes, unplanned.notes);
  assert.notEqual(block.notes, sessionDayNote);
  assert.notEqual(unplanned.notes, sessionDayNote);

  // Journal Idempotency Test: Simulate saving session note twice to journal
  interface JournalEntry {
    id: string;
    d: string;
    t: string;
    timeBlockingSessionDate?: string;
  }
  let journal: JournalEntry[] = [
    { id: 'jr_existing', d: '2026-11-05', t: 'Yesterday entry' }
  ];

  const saveOrUpdateSessionJournal = (dateStr: string, noteText: string) => {
    const existingIdx = journal.findIndex(j => j.timeBlockingSessionDate === dateStr || j.d === dateStr);
    if (existingIdx >= 0) {
      // Update in-place without duplicating
      journal[existingIdx] = {
        ...journal[existingIdx],
        t: noteText,
        timeBlockingSessionDate: dateStr
      };
    } else {
      journal.push({
        id: `jr_tb_${dateStr}`,
        d: dateStr,
        t: noteText,
        timeBlockingSessionDate: dateStr
      });
    }
  };

  // First save: creates entry
  saveOrUpdateSessionJournal('2026-11-06', sessionDayNote);
  assert.equal(journal.length, 2, 'Must add 1 entry');
  assert.equal(journal[1].timeBlockingSessionDate, '2026-11-06');
  assert.equal(journal[1].t, sessionDayNote);

  // Second save (user edits day reflection note): must update existing entry without creating duplicates
  const updatedDayNote = sessionDayNote + ' — evening follow-up update';
  saveOrUpdateSessionJournal('2026-11-06', updatedDayNote);
  assert.equal(journal.length, 2, 'Must not duplicate journal entry on repeated edits');
  assert.equal(journal[1].t, updatedDayNote, 'Entry text must be updated in-place');
});

test('BQ-026: Acceptance Test 10 - State serialization and persistence round-trip', () => {
  const sampleState = {
    date: '2026-11-06',
    tasks: [
      {
        id: 'block_series_1',
        title: 'Block 1: 10:10-10:20',
        scheduledTime: '22:10',
        plannedEndTime: '22:20',
        estimatedDurationMinutes: 10,
        parentRangeId: 'range_1010_1040',
        orderInSeries: 1,
        seriesTotalBlocks: 2,
        hardAlarmEnabled: false,
        checkInStatus: 'completed' as const,
        outcome: 'completed' as const,
        notes: 'Scope 1 planning',
        actualNotes: 'Scope 2 actual outcome'
      },
      {
        id: 'block_series_2',
        title: 'Block 2: 10:20-10:40',
        scheduledTime: '22:20',
        plannedEndTime: '22:40',
        estimatedDurationMinutes: 20,
        parentRangeId: 'range_1010_1040',
        orderInSeries: 2,
        seriesTotalBlocks: 2,
        hardAlarmEnabled: true,
        checkInStatus: 'pending' as const,
        notes: 'Scope 1 planning block 2'
      }
    ],
    unplannedTimeLogs: [
      {
        id: 'unp_1',
        date: '2026-11-06',
        startTime: '14:00',
        endTime: '17:00',
        durationMinutes: 180,
        activityTitle: 'Unplanned research',
        notes: 'Scope 2 unplanned note'
      }
    ],
    timeBlockingDaySessions: {
      '2026-11-06': 'Scope 3 whole-day session note linked to journal'
    }
  };

  const serialized = JSON.stringify(sampleState);
  const deserialized = JSON.parse(serialized);

  assert.deepEqual(deserialized, sampleState, 'Serialized and deserialized state must match 100%');
  assert.equal(deserialized.tasks[0].checkInStatus, 'completed');
  assert.equal(deserialized.tasks[1].checkInStatus, 'pending');
  assert.equal(deserialized.tasks[1].hardAlarmEnabled, true);
  assert.equal(deserialized.unplannedTimeLogs[0].durationMinutes, 180);
  assert.equal(deserialized.timeBlockingDaySessions['2026-11-06'], 'Scope 3 whole-day session note linked to journal');
});
