import test from 'node:test';
import assert from 'node:assert/strict';
import { aggregateReviewPeriodData, computeRollingStreakRecap } from '../src/utils/reviewEngine';
import { calculateSM2, getMasteryMetadata } from '../src/utils/spacedRepetitionEngine';
import {
  interleaveTopicDeck,
  computeMetacognitiveCalibration,
  type FeynmanDeckTopic,
} from '../src/utils/feynmanEngine';
import {
  evaluateWeeklyMuscleBalance,
  getRpeAutoregulationGuidance,
} from '../src/utils/workoutScience';
import { buildWoopImplementationIntention, formatLocalDateStr } from '../src/utils/horizonPlanningEngine';
import { SeedData } from '../src/data/seedData';
import type { RecallAttempt, WorkoutSessionRecord } from '../src/types';

test('reviewEngine uses canonical local date e.d for habits near midnight without UTC drift', () => {
  const base = SeedData.createInitialState();
  const lateNightTs = new Date(2026, 10, 5, 23, 55, 0).getTime(); // Nov 5 23:55 local
  const localStr = formatLocalDateStr(new Date(lateNightTs));
  assert.equal(localStr, '2026-11-05');

  const summary = aggregateReviewPeriodData(
    {
      ...base,
      ev: [
        { t: lateNightTs, d: localStr, n: base.nodes[0]?.id || 'n1', c: 1, x: 10 },
      ],
    },
    'weekly',
    '2026-10-30',
    '2026-11-05'
  );
  assert.ok(summary.habitConsistencyPercent > 0);

  const recap = computeRollingStreakRecap(base, 7);
  assert.equal(recap.days.length, 7);
});

test('spacedRepetitionEngine applies FSRS soft-lapse retention for grade 2 on established items', () => {
  const softLapse = calculateSM2(
    { grade: 2, repetitions: 4, easeFactor: 2.5, intervalDays: 20 },
    '2026-11-10'
  );
  assert.equal(softLapse.repetitions, 1);
  assert.equal(softLapse.intervalDays, 5); // 25% of 20
  assert.equal(softLapse.masteryLevel, 'familiar');

  const meta = getMasteryMetadata('retained');
  assert.equal(meta.label, 'Retained');
  assert.equal(meta.icon, '');
});

test('feynmanEngine interleaveTopicDeck mixes categories inside due and upcoming buckets', () => {
  const makeTopic = (id: string, category: string, isDue: boolean): FeynmanDeckTopic => ({
    id,
    title: id,
    source: 'learnedItems',
    category,
    emoji: '',
    referenceAnswer: 'ref',
    nextReviewDate: isDue ? '2026-11-10' : '2026-11-20',
    isDue,
    attemptCount: 0,
  });

  const ordered = interleaveTopicDeck([
    makeTopic('a1', 'mind', true),
    makeTopic('a2', 'mind', true),
    makeTopic('b1', 'body', true),
    makeTopic('c1', 'learn', false),
  ]);

  assert.equal(ordered.length, 4);
  assert.equal(ordered[0].id, 'a1');
  assert.equal(ordered[1].id, 'b1');
  assert.equal(ordered[2].id, 'a2');
  assert.equal(ordered[3].id, 'c1');
});

test('feynmanEngine computeMetacognitiveCalibration detects illusion of knowing and under-confidence', () => {
  const makeAtt = (id: string, confidence: 1 | 2 | 3 | 4 | 5, difficulty: 'easy' | 'okay' | 'hard'): RecallAttempt => ({
    id,
    topicId: 't1',
    promptType: 'explain_simply',
    confidence,
    difficulty,
    createdAt: `2026-11-10T10:0${id}:00Z`,
  });

  const insufficient = computeMetacognitiveCalibration([makeAtt('1', 4, 'hard')]);
  assert.equal(insufficient.status, 'insufficient_data');

  const illusion = computeMetacognitiveCalibration([
    makeAtt('1', 5, 'hard'),
    makeAtt('2', 4, 'hard'),
    makeAtt('3', 3, 'okay'),
  ]);
  assert.equal(illusion.status, 'watch_illusion_of_knowing');
  assert.equal(illusion.overconfidentCount, 2);

  const under = computeMetacognitiveCalibration([
    makeAtt('1', 1, 'easy'),
    makeAtt('2', 2, 'easy'),
    makeAtt('3', 3, 'okay'),
  ]);
  assert.equal(under.status, 'underestimating_recall');
});

test('workoutScience evaluates WHO 2+ days, Schoenfeld weekly set zones, Push:Pull balance, and RIR RPE', () => {
  const now = Date.now();
  const sessions: WorkoutSessionRecord[] = [
    {
      id: 'w1',
      date: formatLocalDateStr(new Date(now - 86400000)),
      timestamp: now - 86400000,
      routineName: 'Push Day',
      durationMinutes: 30,
      totalVolumeReps: 60,
      totalVolumeKg: 0,
      exercises: [
        {
          exerciseId: 'ex1',
          exerciseName: 'Push-ups',
          pattern: 'push',
          icon: '',
          sets: Array.from({ length: 5 }, (_, i) => ({
            setNumber: i + 1,
            reps: 12,
            weightKg: 0,
            isCompleted: true,
          })),
        },
      ],
      xpEarned: 30,
      coinsEarned: 5,
    },
    {
      id: 'w2',
      date: formatLocalDateStr(new Date(now)),
      timestamp: now,
      routineName: 'Pull Day',
      durationMinutes: 25,
      totalVolumeReps: 40,
      totalVolumeKg: 0,
      exercises: [
        {
          exerciseId: 'ex2',
          exerciseName: 'Pull-ups',
          pattern: 'pull',
          icon: '',
          sets: Array.from({ length: 4 }, (_, i) => ({
            setNumber: i + 1,
            reps: 10,
            weightKg: 0,
            isCompleted: true,
          })),
        },
      ],
      xpEarned: 30,
      coinsEarned: 5,
    },
  ];

  const report = evaluateWeeklyMuscleBalance(sessions, now);
  assert.equal(report.activeStrengthDays, 2);
  assert.equal(report.meetsWhoStrengthGuideline, true);
  assert.equal(report.pushSets, 5);
  assert.equal(report.pullSets, 4);
  assert.equal(report.pushPullRatio, 1.25);

  const rpe = getRpeAutoregulationGuidance(8);
  assert.equal(rpe.intensityZone, 'productive_rir');
  assert.ok(rpe.rirLabel.includes('2 reps in reserve'));
});

test('horizonPlanningEngine builds optional WOOP implementation intention without requiring fields', () => {
  const empty = buildWoopImplementationIntention({});
  assert.equal(empty.isComplete, false);
  assert.equal(empty.ifThenStatement, null);

  const partial = buildWoopImplementationIntention({
    woopObstacle: 'Flight delay drains my evening energy',
    woopPlan: 'Do a 5-minute mobility reset in the hotel room',
  });
  assert.equal(partial.isComplete, false);
  assert.equal(
    partial.ifThenStatement,
    'If "Flight delay drains my evening energy", then I will "Do a 5-minute mobility reset in the hotel room".'
  );
});
