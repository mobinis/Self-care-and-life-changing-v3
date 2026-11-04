import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import {
  computeTaskPlannedVsActual,
  calculateEndTime,
  TimeBlockTask
} from '../src/utils/timeBlockingEngine';
import {
  computePlannedVsActualComparison,
  evaluateFocusOutcome
} from '../src/utils/focusSessionEngine';

describe('Time Blocking: Planned vs. Actual Core Architecture', () => {
  it('strictly validates the mandatory reference example: Learn programming', () => {
    // Reference Planned Activity:
    // Activity: Learn programming
    // Planned start: 09:00
    // Planned end: 10:00
    // Planned duration: 60 minutes
    // Actual execution:
    // Outcome: Completed
    // Actual duration: 45 minutes
    // Notes: None

    const task: TimeBlockTask = {
      id: 'tb_test_learn_prog',
      title: 'Learn programming',
      category: 'deep-work',
      estimatedDurationMinutes: 60,
      actualDurationMinutes: 45,
      scheduledTime: '09:00',
      plannedEndTime: '10:00',
      actualStartTime: '09:00',
      actualEndTime: '09:45',
      date: '2026-11-04',
      completed: true,
      completedAt: '2026-11-04T09:45:00Z',
      inTimeline: true,
      outcome: 'completed',
      notes: '',
      actualNotes: ''
    };

    const comparison = computeTaskPlannedVsActual(task);

    // 1. Planned duration must be 60 minutes
    assert.equal(comparison.plannedDurationMinutes, 60, 'Planned duration must remain 60 minutes');

    // 2. Actual duration must be 45 minutes
    assert.equal(comparison.actualDurationMinutes, 45, 'Actual duration must be 45 minutes');

    // 3. Difference (actual - planned) must be -15 minutes
    assert.equal(comparison.differenceMinutes, -15, 'Difference must be -15 minutes');
    assert.equal(comparison.differenceLabel, '15m under planned duration');

    // 4. Outcome must be Completed
    assert.equal(comparison.outcome, 'completed', 'Outcome must remain Completed');

    // 5. Notes must be 'None' when empty
    assert.equal(comparison.notes, 'None', 'Notes must display None when no explanation provided');

    // 6. Planned start and end times must remain 09:00 - 10:00 (NOT changed to 09:45)
    assert.equal(comparison.plannedStartTime, '09:00');
    assert.equal(comparison.plannedEndTime, '10:00', 'Planned end time must remain 10:00');
    assert.notEqual(comparison.plannedEndTime, '09:45', 'Planned end time must NOT be rewritten to 09:45');
  });

  it('verifies computePlannedVsActualComparison with user-provided notes and positive difference', () => {
    const comp = computePlannedVsActualComparison(30, 40, 'completed', 'Encountered edge case bug');
    assert.equal(comp.plannedDurationMinutes, 30);
    assert.equal(comp.actualDurationMinutes, 40);
    assert.equal(comp.differenceMinutes, 10);
    assert.equal(comp.differenceLabel, '10m over planned duration');
    assert.equal(comp.outcome, 'completed');
    assert.equal(comp.notes, 'Encountered edge case bug');
  });

  it('verifies shorter duration does not downgrade explicitly finished session', () => {
    // 45 minutes elapsed of a 60 minute session (ratio = 0.75)
    // When explicitly finished, outcome must be 'completed', NOT 'partly_done'
    const outcome = evaluateFocusOutcome(45 * 60, 60 * 60, true);
    assert.equal(outcome, 'completed');
  });

  it('verifies calculateEndTime produces correct rolling 24h clock string', () => {
    assert.equal(calculateEndTime('09:00', 60), '10:00');
    assert.equal(calculateEndTime('09:00', 45), '09:45');
    assert.equal(calculateEndTime('23:30', 45), '00:15');
  });
});
