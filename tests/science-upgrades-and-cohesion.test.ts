import test from 'node:test';
import assert from 'node:assert/strict';
import { createInitialState } from '../src/data/seedData';
import { computePillarBalanceReport } from '../src/utils/pillarBalanceEngine';
import {
  computeHabitAutomaticity,
  formatImplementationIntention
} from '../src/utils/habitAutomaticity';
import {
  AFFECT_LABELS,
  analyzeJournalThoughtPatterns,
  appendAffectLabelPrefix
} from '../src/utils/cbtReframeEngine';
import { getRestorativeBreakRecommendation } from '../src/utils/focusSessionEngine';

test('Pillar Balance Engine enforces zero baseline with zero synthetic inflation', () => {
  const emptyState = {
    ...createInitialState(),
    ev: [],
    j: [],
    tasks: [],
    timeBlocks: [],
    workoutLogs: [],
    sleepLogs: [],
    moodLogs: [],
    feynmanAttempts: []
  };

  const report = computePillarBalanceReport(emptyState, '2026-11-26');
  assert.equal(report.hasAnyEvidence, false);
  assert.equal(report.overallAverage, 0);
  assert.equal(report.equilibriumIndex, 0);
  for (const axis of report.axes) {
    assert.equal(axis.score, 0, `${axis.subject} must be strictly 0 with zero evidence`);
    assert.equal(axis.evidenceCount, 0);
  }
});

test('Pillar Balance Engine scores logged activity proportionally & identifies weakest domain', () => {
  const state = createInitialState();
  state.ev = [];
  state.j = [{ id: 'j1', t: 'Reflected cleanly', d: '2026-11-26', tg: 'Mind', xp: 10 }];
  state.workoutLogs = [
    {
      id: 'w1',
      date: '2026-11-26',
      exerciseId: 'pushups',
      exerciseName: 'Pushups',
      sets: 3,
      reps: 12
    }
  ];
  state.feynmanAttempts = [
    {
      id: 'f1',
      topicId: 't1',
      promptType: 'teach_10yo',
      userAttemptText: 'Active recall tests memory directly.',
      attemptedAt: '2026-11-26',
      confidence: 4
    }
  ];
  state.timeBlocks = [];
  state.tasks = [];

  const report = computePillarBalanceReport(state, '2026-11-26');
  assert.equal(report.hasAnyEvidence, true);
  const learn = report.axes.find(a => a.key === 'learn')!;
  const build = report.axes.find(a => a.key === 'build')!;
  const body = report.axes.find(a => a.key === 'body')!;
  const mind = report.axes.find(a => a.key === 'mind')!;

  assert.ok(learn.score > 0);
  assert.equal(build.score, 0, 'Untouched Build pillar must remain 0');
  assert.ok(body.score > 0);
  assert.ok(mind.score > 0);
  assert.equal(report.weakestAxis?.key, 'build');

  // Partial coverage (2 of 4 pillars active: Body & Mind) must weight down equilibriumIndex
  const twoPillarOnly = {
    ...state,
    feynmanAttempts: [],
    timeBlocks: [],
    tasks: [],
  };
  const partialReport = computePillarBalanceReport(twoPillarOnly, '2026-11-26');
  assert.ok(
    partialReport.equilibriumIndex <= 45,
    `Expected coverage-weighted equilibriumIndex <= 45 when 2 pillars are at 0%, got ${partialReport.equilibriumIndex}`
  );

  // Balanced 4 active pillars must achieve >= 80% equilibrium
  const balancedState = {
    ...state,
    tasks: [
      { id: 't1', title: 'Ship milestone', completed: true, completedAt: '2026-11-26', category: 'build' }
    ]
  };
  const balancedReport = computePillarBalanceReport(balancedState, '2026-11-26');
  assert.ok(
    balancedReport.equilibriumIndex >= 80,
    `Expected >= 80% equilibrium when all 4 pillars have balanced logs, got ${balancedReport.equilibriumIndex}`
  );
});

test('Lally (2010) 66-day automaticity tracks exponential saturation and 1-miss resilience', () => {
  const events = [
    { id: '1', n: 'h_water', d: '2026-11-24', c: 1 },
    { id: '2', n: 'h_water', d: '2026-11-26', c: 1 }
  ];
  // 1-day gap on 2026-11-25, evaluated on 2026-11-25 before today's log or evaluated on 2026-11-26
  const onGapDay = computeHabitAutomaticity(
    [{ id: '1', n: 'h_water', d: '2026-11-24', c: 1 }],
    'h_water',
    '2026-11-26'
  );
  assert.equal(onGapDay.singleMissResilient, true);
  assert.match(onGapDay.scienceNote, /Missing 1 day does not reset/i);

  // Build 66 consecutive days
  const full66 = Array.from({ length: 66 }, (_, i) => {
    const dt = new Date(Date.UTC(2026, 10, 26) - i * 86400000);
    return {
      id: `e_${i}`,
      n: 'h_water',
      d: dt.toISOString().slice(0, 10),
      c: 1
    };
  });
  const asymptotic = computeHabitAutomaticity(full66, 'h_water', '2026-11-26');
  assert.equal(asymptotic.activeDays66, 66);
  assert.equal(asymptotic.phase, 'Asymptotic (66d+)');
  assert.ok(asymptotic.automaticityPct >= 95);
  assert.equal(onGapDay.automaticityPct < asymptotic.automaticityPct, true);
  assert.equal(events.length, 2);
});

test('Gollwitzer (2006) implementation intention formats clean If-Then anchors', () => {
  const formatted = formatImplementationIntention('after morning coffee', 'walk for 10 minutes', 'Kitchen');
  assert.equal(formatted, 'If after morning coffee (Kitchen) -> Then walk for 10 minutes');
});

test('CBT & Affect Labeling engine classifies all 8 distortion families locally and inserts affect tags', () => {
  const sample =
    'Today is a total failure and worst case disaster. It always happens to me. I should have been perfect. Everyone thinks I am behind, I only notice what went wrong, I feel like a failure, and it is all my fault.';
  const matches = analyzeJournalThoughtPatterns(sample);
  assert.equal(matches.length, 8, `Expected all 8 CBT distortion patterns, got ${matches.map(m => m.id).join(', ')}`);

  const tagged = appendAffectLabelPrefix('Working through backlog', AFFECT_LABELS[0]);
  assert.equal(tagged, 'Affect label: Overwhelmed — Working through backlog');
  const replaced = appendAffectLabelPrefix(tagged, AFFECT_LABELS[6]);
  assert.equal(replaced, 'Affect label: Steady — Working through backlog');
});

test('Ultradian & Vigilance Restorative Break recommendations scale by sprint length', () => {
  assert.equal(getRestorativeBreakRecommendation(25).breakMinutes, 5);
  assert.equal(getRestorativeBreakRecommendation(55).breakMinutes, 15);
  assert.equal(getRestorativeBreakRecommendation(95).breakMinutes, 20);
  assert.equal(getRestorativeBreakRecommendation(95).urgency, 'essential');
});
