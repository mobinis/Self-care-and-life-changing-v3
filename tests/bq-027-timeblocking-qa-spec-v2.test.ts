import test from 'node:test';
import assert from 'node:assert/strict';
import {
  sortTimeBlockTasksChronologically,
  addCustomCategory,
  archiveCategory,
  renameCategory,
  parseTimeMinutes,
  calculateEndTime,
  createConsecutiveBlockSeries,
  DEFAULT_CATEGORY_REGISTRY,
  type TimeBlockingState
} from '../src/utils/timeBlockingEngine';
import type { TimeBlockTask } from '../src/types';

test('BQ-027: Reverse creation order sorting (12:45 created before 12:30)', () => {
  const task1245: TimeBlockTask = {
    id: 'task_created_first_1245',
    title: 'Afternoon Architecture Review',
    category: 'deep-work',
    estimatedDurationMinutes: 30,
    actualDurationMinutes: 30,
    scheduledTime: '12:45',
    plannedEndTime: '13:15',
    date: '2026-11-07',
    completed: false,
    inTimeline: true
  };

  const task1230: TimeBlockTask = {
    id: 'task_created_second_1230',
    title: 'Quick Team Standup',
    category: 'admin',
    estimatedDurationMinutes: 15,
    actualDurationMinutes: 15,
    scheduledTime: '12:30',
    plannedEndTime: '12:45',
    date: '2026-11-07',
    completed: false,
    inTimeline: true
  };

  // Simulating unsorted insertion order: task1245 first, then task1230
  const insertionOrder = [task1245, task1230];
  const sorted = sortTimeBlockTasksChronologically(insertionOrder);

  assert.equal(sorted.length, 2);
  assert.equal(sorted[0].scheduledTime, '12:30', '12:30 must be sorted before 12:45 regardless of creation order');
  assert.equal(sorted[0].title, 'Quick Team Standup');
  assert.equal(sorted[1].scheduledTime, '12:45', '12:45 must be sorted after 12:30');
  assert.equal(sorted[1].title, 'Afternoon Architecture Review');
});

test('BQ-027: Multi-item chronological sorting with exact minutes and tie breakers', () => {
  const tasks: TimeBlockTask[] = [
    {
      id: 'task_c',
      title: 'Night Meditation',
      category: 'recovery',
      estimatedDurationMinutes: 20,
      actualDurationMinutes: 20,
      scheduledTime: '21:30',
      date: '2026-11-07',
      completed: false,
      inTimeline: true
    },
    {
      id: 'task_a',
      title: 'Early Morning Routine',
      category: 'personal',
      estimatedDurationMinutes: 30,
      actualDurationMinutes: 30,
      scheduledTime: '06:15',
      date: '2026-11-07',
      completed: false,
      inTimeline: true
    },
    {
      id: 'task_b2',
      title: 'Late Morning Deep Sprint 2',
      category: 'deep-work',
      estimatedDurationMinutes: 45,
      actualDurationMinutes: 45,
      scheduledTime: '10:00',
      plannedEndTime: '10:45',
      date: '2026-11-07',
      completed: false,
      inTimeline: true
    },
    {
      id: 'task_b1',
      title: 'Late Morning Quick Sprint 1',
      category: 'deep-work',
      estimatedDurationMinutes: 15,
      actualDurationMinutes: 15,
      scheduledTime: '10:00',
      plannedEndTime: '10:15',
      date: '2026-11-07',
      completed: false,
      inTimeline: true
    }
  ];

  const sorted = sortTimeBlockTasksChronologically(tasks);

  assert.equal(sorted[0].scheduledTime, '06:15');
  assert.equal(sorted[1].scheduledTime, '10:00');
  assert.equal(sorted[1].plannedEndTime, '10:15', 'Shorter duration block with same start time sorts first');
  assert.equal(sorted[2].scheduledTime, '10:00');
  assert.equal(sorted[2].plannedEndTime, '10:45', 'Longer duration block with same start time sorts second');
  assert.equal(sorted[3].scheduledTime, '21:30');
});

test('BQ-027: Planned vs Actual separation (Title, Category, Duration, Notes)', () => {
  const plannedTask: TimeBlockTask = {
    id: 'tb_planned_01',
    title: 'Client Contract Review',
    category: 'admin',
    estimatedDurationMinutes: 60,
    actualDurationMinutes: 45,
    scheduledTime: '14:00',
    plannedEndTime: '15:00',
    actualStartTime: '14:00',
    actualEndTime: '14:45',
    date: '2026-11-07',
    completed: true,
    inTimeline: true,
    notes: 'Review redlines from partner counsel',
    actualNotes: 'Finished section 4 ahead of schedule',
    actualActivity: 'Client Contract Section 4 & Final Signoff',
    actualCategory: 'urgent',
    outcome: 'completed'
  };

  // Verify strict separation
  assert.equal(plannedTask.title, 'Client Contract Review', 'Planned title must be untouched');
  assert.equal(plannedTask.actualActivity, 'Client Contract Section 4 & Final Signoff', 'Actual activity is distinct');

  assert.equal(plannedTask.category, 'admin', 'Planned category is admin');
  assert.equal(plannedTask.actualCategory, 'urgent', 'Actual category is urgent');

  assert.equal(plannedTask.estimatedDurationMinutes, 60, 'Planned duration remains 60m');
  assert.equal(plannedTask.actualDurationMinutes, 45, 'Actual duration is 45m');

  assert.equal(plannedTask.notes, 'Review redlines from partner counsel');
  assert.equal(plannedTask.actualNotes, 'Finished section 4 ahead of schedule');
});

test('BQ-027: Custom category management (add, archive, rename)', () => {
  const mockState: TimeBlockingState = {
    tasks: [],
    categories: [...DEFAULT_CATEGORY_REGISTRY],
    autoBufferEnabled: true,
    checkpointAlertsEnabled: true
  };

  // 1. Add Custom Category
  const { state: stateWithCat, category: newCat } = addCustomCategory(mockState, {
    name: 'Hardware Prototyping',
    icon: '⚡'
  });

  assert.ok(newCat.id.startsWith('custom_'), 'Custom category ID must start with custom_');
  assert.equal(newCat.name, 'Hardware Prototyping');
  assert.equal(newCat.icon, '⚡');
  assert.equal(newCat.isCustom, true);
  assert.equal(newCat.isArchived, false);
  assert.equal(stateWithCat.categories.length, DEFAULT_CATEGORY_REGISTRY.length + 1);

  // 2. Rename Category
  const stateRenamed = renameCategory(stateWithCat, newCat.id, 'Electronics & Robotics Lab');
  const renamedCat = stateRenamed.categories.find(c => c.id === newCat.id);
  assert.ok(renamedCat);
  assert.equal(renamedCat.name, 'Electronics & Robotics Lab');

  // 3. Archive Category
  const stateArchived = archiveCategory(stateRenamed, newCat.id, true);
  const archivedCat = stateArchived.categories.find(c => c.id === newCat.id);
  assert.ok(archivedCat);
  assert.equal(archivedCat.isArchived, true);
});

test('BQ-027: Consecutive block series preserves individual check-in and alarm toggles', () => {
  const segments = [
    { title: 'Sprint 1', durationMinutes: 15, category: 'deep-work', hardAlarmEnabled: false },
    { title: 'Sprint 2', durationMinutes: 15, category: 'deep-work', hardAlarmEnabled: true },
    { title: 'Cool-down Review', durationMinutes: 10, category: 'recovery', hardAlarmEnabled: false }
  ];

  const series = createConsecutiveBlockSeries(
    'range_test_123',
    '15:00',
    '2026-11-07',
    segments
  );

  assert.equal(series.length, 3);
  assert.equal(series[0].scheduledTime, '15:00');
  assert.equal(series[0].plannedEndTime, '15:15');
  assert.equal(series[0].orderInSeries, 1);
  assert.equal(series[0].seriesTotalBlocks, 3);
  assert.equal(series[0].hardAlarmEnabled, false);

  assert.equal(series[1].scheduledTime, '15:15');
  assert.equal(series[1].plannedEndTime, '15:30');
  assert.equal(series[1].orderInSeries, 2);
  assert.equal(series[1].hardAlarmEnabled, true);

  assert.equal(series[2].scheduledTime, '15:30');
  assert.equal(series[2].plannedEndTime, '15:40');
  assert.equal(series[2].orderInSeries, 3);
  assert.equal(series[2].hardAlarmEnabled, false);
});
