import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import {
  syncTimeBlockingFromAppState,
  syncTimeBlockingToAppState,
  loadTimeBlockingState,
  sortTimeBlockTasksChronologically,
  createConsecutiveBlockSeries,
  calculateEndTime
} from '../src/utils/timeBlockingEngine';
import { SeedData } from '../src/data/seedData';
import type { TimeBlockTask } from '../src/types';

describe('Chunk 5: Unified AppState TimeBlocks Engine', () => {
  it('loadTimeBlockingState directly reads from appState.timeBlocks without relying on localStorage', () => {
    const initialState = SeedData.createInitialState();
    const mockTasks: TimeBlockTask[] = [
      {
        id: 'tb_test_1',
        title: 'Morning Code Sprint',
        category: 'deep-work',
        scheduledTime: '10:00',
        date: '2026-11-10',
        completed: false,
        inTimeline: true,
        estimatedDurationMinutes: 60
      },
      {
        id: 'tb_test_2',
        title: 'System Architecture Review',
        category: 'deep-work',
        scheduledTime: '09:00',
        date: '2026-11-10',
        completed: false,
        inTimeline: true,
        estimatedDurationMinutes: 45
      }
    ];

    const stateWithTimeBlocks = {
      ...initialState,
      timeBlocks: mockTasks
    };

    const loaded = loadTimeBlockingState(stateWithTimeBlocks);
    assert.equal(loaded.tasks.length, 2, 'Should load exactly the tasks from state.timeBlocks');
    assert.equal(loaded.tasks.some(t => t.id === 'tb_test_1'), true);
    assert.equal(loaded.tasks.some(t => t.id === 'tb_test_2'), true);
  });

  it('sortTimeBlockTasksChronologically sorts strictly by start timestamp', () => {
    const unsortedTasks: TimeBlockTask[] = [
      { id: '1', title: 'Late afternoon', scheduledTime: '16:30', inTimeline: true, category: 'deep-work', estimatedDurationMinutes: 30, completed: false },
      { id: '2', title: 'Midday 12:45', scheduledTime: '12:45', inTimeline: true, category: 'deep-work', estimatedDurationMinutes: 30, completed: false },
      { id: '3', title: 'Midday 12:30', scheduledTime: '12:30', inTimeline: true, category: 'deep-work', estimatedDurationMinutes: 30, completed: false },
      { id: '4', title: 'Morning', scheduledTime: '08:15', inTimeline: true, category: 'deep-work', estimatedDurationMinutes: 30, completed: false }
    ];

    const sorted = sortTimeBlockTasksChronologically(unsortedTasks);
    assert.equal(sorted[0].id, '4', '08:15 must be first');
    assert.equal(sorted[1].id, '3', '12:30 must be before 12:45');
    assert.equal(sorted[2].id, '2', '12:45 must be after 12:30');
    assert.equal(sorted[3].id, '1', '16:30 must be last');
  });

  it('syncTimeBlockingToAppState updates timeBlocks, connectedTimeBlocks, and connectedTasks atomically', () => {
    const initialState = SeedData.createInitialState();
    const newTasks: TimeBlockTask[] = [
      {
        id: 'tb_sync_test',
        title: 'Unified Store Task',
        category: 'fitness',
        scheduledTime: '14:00',
        date: '2026-11-10',
        completed: true,
        inTimeline: true,
        estimatedDurationMinutes: 30
      }
    ];

    const updatedAppState = syncTimeBlockingToAppState(newTasks, initialState);
    assert.equal(updatedAppState.timeBlocks?.length, 1);
    assert.equal(updatedAppState.timeBlocks?.[0].title, 'Unified Store Task');
    assert.equal(updatedAppState.connectedTimeBlocks?.some(b => b.id === 'tb_sync_test'), true);
    assert.equal(updatedAppState.connectedTasks?.some(t => t.id === 'tb_sync_test'), true);
  });

  it('createConsecutiveBlockSeries generates chained consecutive blocks strictly ordered', () => {
    const series = createConsecutiveBlockSeries(
      'range_test',
      '12:30',
      '2026-11-10',
      [
        { title: 'Block 1', durationMinutes: 15, category: 'deep-work', hardAlarmEnabled: false },
        { title: 'Block 2', durationMinutes: 30, category: 'creative', hardAlarmEnabled: true }
      ]
    );

    assert.equal(series.length, 2);
    assert.equal(series[0].scheduledTime, '12:30');
    assert.equal(series[0].plannedEndTime, '12:45');
    assert.equal(series[1].scheduledTime, '12:45');
    assert.equal(series[1].plannedEndTime, '13:15');
    assert.equal(series[1].hardAlarmEnabled, true);
  });
});
