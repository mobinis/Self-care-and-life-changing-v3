/// <reference types="node" />
import assert from 'node:assert/strict';
import test from 'node:test';
import { createSeedState } from '../../data/seedState';
import {
  applyHabitLoggedCascade,
  applyTimeBlockCompletedCascade,
  computeMovementReadinessSummary,
  domainsMatch,
  evaluateAndSaveWorkoutSession,
  normalizeDomainKey,
} from '../ecosystemCascadeEngine';

test('domain normalization handles dom_ and domain_ prefixes consistently', () => {
  assert.equal(normalizeDomainKey('dom_focus'), 'focus');
  assert.equal(normalizeDomainKey('domain_focus'), 'focus');
  assert.equal(domainsMatch('dom_health', 'domain_health'), true);
  assert.equal(domainsMatch('dom_health', 'dom_focus'), false);
});

test('habit and timeblock cascades advance compounding, quests, and ripple feed', () => {
  const seed = createSeedState();
  const habit = seed.nodes.find((n) => n.nature === 'habit');
  if (!habit) throw new Error('Expected at least one habit node');

  const startCoins = seed.coins;
  const startFeedLen = seed.ecosystemFeed.length;
  const res = applyHabitLoggedCascade(seed, habit.id, '2026-12-15', 1700000000000);
  assert.ok(res.nextState.coins >= startCoins);
  assert.equal(res.nextState.ecosystemFeed.length, startFeedLen + 1);

  const target = seed.measurableTargets[0];
  if (!target) throw new Error('Expected at least one measurable target');
  const linkedBlock = {
    ...seed.timeBlocks[0],
    id: 'blk_test_cascade',
    title: 'Deep Focus Block',
    category: 'deep-work',
    linkedEntityType: 'target' as const,
    linkedEntityId: target.id,
  };
  const stateWithBlock = {
    ...res.nextState,
    timeBlocks: [...res.nextState.timeBlocks, linkedBlock],
  };
  const blkRes = applyTimeBlockCompletedCascade(stateWithBlock, linkedBlock.id, {
    outcome: 'completed',
    today: '2026-12-15',
    nowMs: 1700000001000,
  });
  const updatedTarget = blkRes.nextState.measurableTargets.find((t) => t.id === target.id);
  assert.ok(updatedTarget && updatedTarget.currentValue === target.currentValue + 1);
  assert.equal(blkRes.nextState.ecosystemFeed.length, startFeedLen + 2);
});

test('workout session completion detects PRs and updates movement readiness', () => {
  const seed = createSeedState();
  const ex = seed.calisthenicsExercises[0];
  assert.ok(ex);

  const workoutRes = evaluateAndSaveWorkoutSession(seed, {
    routineName: 'Upper Body Push/Pull',
    durationMinutes: 25,
    overallRpe: 8,
    today: '2026-12-15',
    nowMs: 1700000002000,
    exercises: [
      {
        exerciseId: ex.id,
        exerciseName: ex.name,
        pattern: ex.pattern,
        sets: [
          { setNumber: 1, reps: 22, weightKg: 0, rpe: 8, isCompleted: true },
          { setNumber: 2, reps: 18, weightKg: 0, rpe: 8, isCompleted: true },
        ],
      },
    ],
  });

  assert.ok(workoutRes.prs.length >= 1);
  assert.equal(workoutRes.nextState.workoutSessions[0].totalVolumeReps, 40);

  const summary = computeMovementReadinessSummary(
    workoutRes.nextState.calisthenicsExercises,
    workoutRes.nextState.workoutSessions,
    '2026-12-15'
  );
  assert.ok(summary.sessionsThisWeek >= 1);
});

test('W-BUG-11: workout completion rejects 0-set or 0-rep submissions without saving or granting XP/coins', () => {
  const seed = createSeedState();
  const ex = seed.calisthenicsExercises[0];
  assert.ok(ex);

  const startCoins = seed.coins;
  const startSessions = seed.workoutSessions.length;
  const startFeed = seed.ecosystemFeed.length;
  const startEv = seed.ev.length;

  const emptyAttempt = evaluateAndSaveWorkoutSession(seed, {
    routineName: 'Empty Push/Pull',
    durationMinutes: 10,
    overallRpe: 6,
    today: '2026-12-20',
    nowMs: 1700000003000,
    exercises: [
      {
        exerciseId: ex.id,
        exerciseName: ex.name,
        pattern: ex.pattern,
        sets: [
          { setNumber: 1, reps: 10, weightKg: 0, isCompleted: false },
          { setNumber: 2, reps: 0, weightKg: 0, isCompleted: true },
        ],
      },
    ],
  });

  assert.equal(emptyAttempt.saved, false);
  assert.equal(emptyAttempt.prs.length, 0);
  assert.equal(emptyAttempt.nextState.coins, startCoins);
  assert.equal(emptyAttempt.nextState.workoutSessions.length, startSessions);
  assert.equal(emptyAttempt.nextState.ecosystemFeed.length, startFeed);
  assert.equal(emptyAttempt.nextState.ev.length, startEv);
});
