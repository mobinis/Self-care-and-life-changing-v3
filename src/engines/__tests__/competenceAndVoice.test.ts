import test from 'node:test';
import assert from 'node:assert/strict';
import { createSeedState } from '../../data/seedState';
import {
  classifyCompetenceStage,
  computeCompetenceSummary,
  computeGuiltFreeWeeklyRhythm,
} from '../competenceRhythmEngine';
import {
  analyzeVoiceTranscript,
  computeVoiceRubricAverage,
  formatSecondsClock,
} from '../voicePracticeEngine';
import {
  buildAuthoredClxPackageJson,
  validateClxPackageJson,
} from '../clxLearningEngine';

test('G3 classifyCompetenceStage advances honestly through all 7 stages', () => {
  assert.equal(classifyCompetenceStage({ lessonsDone: 0, totalLessons: 2, exercisePassed: false, actionsLogged: 0 }), 'EXPOSED');
  assert.equal(classifyCompetenceStage({ lessonsDone: 0, totalLessons: 2, exercisePassed: false, actionsLogged: 1 }), 'RECOGNIZES');
  assert.equal(classifyCompetenceStage({ lessonsDone: 1, totalLessons: 2, exercisePassed: false, actionsLogged: 0 }), 'EXPLAINS');
  assert.equal(classifyCompetenceStage({ lessonsDone: 0, totalLessons: 2, exercisePassed: true, actionsLogged: 0 }), 'PRACTICED');
  assert.equal(classifyCompetenceStage({ lessonsDone: 1, totalLessons: 2, exercisePassed: true, actionsLogged: 1 }), 'APPLIED');
  assert.equal(classifyCompetenceStage({ lessonsDone: 2, totalLessons: 2, exercisePassed: true, actionsLogged: 3 }), 'CONSISTENT');
  assert.equal(classifyCompetenceStage({ lessonsDone: 2, totalLessons: 2, exercisePassed: true, actionsLogged: 5 }), 'TEACHABLE');
});

test('G3 computeGuiltFreeWeeklyRhythm frames zero activity neutrally without shame', () => {
  const state = createSeedState();
  state.ev = [];
  state.jr = [];
  state.timeBlocks = [];
  const res = computeGuiltFreeWeeklyRhythm(state, '2026-12-22');
  assert.equal(res.activeDaysCount, 0);
  assert.equal(res.restDaysCount, 7);
  assert.equal(res.rhythmLabel, 'Rest & Recovery Week');
  assert.doesNotMatch(res.guiltFreeMessage.toLowerCase(), /fail|miss|lazy|bad|broken/);
});

test('G3 computeCompetenceSummary tracks all 16 whole-life domains plus Money Pillar', () => {
  const state = createSeedState();
  const summary = computeCompetenceSummary(state);
  assert.ok(summary.items.length >= 17);
  const totalCounted = Object.values(summary.countsByStage).reduce((a, b) => a + b, 0);
  assert.equal(totalCounted, summary.items.length);
});

test('G8 analyzeVoiceTranscript computes words, WPM, pace label, and filler counts', () => {
  const sample = 'Um I basically want to explain this clearly like you know um with steady pacing';
  const metrics = analyzeVoiceTranscript(sample, 10);
  assert.equal(metrics.wordCount, 15);
  assert.equal(metrics.estimatedWpm, 90);
  assert.equal(metrics.paceLabel, 'Calm & Slow');
  assert.equal(metrics.fillerCounts.um, 2);
  assert.equal(metrics.fillerCounts.basically, 1);
  assert.equal(metrics.fillerCounts.like, 1);
  assert.equal(metrics.fillerCounts['you know'], 1);
  assert.equal(metrics.fillerTotal, 5);
  assert.equal(formatSecondsClock(125), '02:05');
  assert.equal(computeVoiceRubricAverage({ clarity: 4, pace: 3, conciseness: 3, calmTone: 2 }), 3);
});

test('TD-07 buildAuthoredClxPackageJson produces a valid .clx package round-trip', () => {
  const json = buildAuthoredClxPackageJson({
    title: 'Calm Negotiation Basics',
    subtitle: 'Anchor around shared interests.',
    domainTag: 'communication',
    offlineCapabilities: 'FULL_OFFLINE',
    unitTitle: 'Separate People from Problems',
    unitSummary: 'Pause and ask one open clarifying question before proposing numbers.',
    takeaway: 'Slow silence creates space for honest constraints.',
    exercisePrompt: 'When a client pushes back on price, what is the calmest first move?',
    optionA: 'Drop the fee immediately by 30%.',
    optionB: 'Ask which scope outcome matters most within their budget.',
    optionC: 'End the conversation abruptly.',
    correctIndex: 1,
    explanation: 'Understanding scope protects both relationship and margin.',
  });
  const parsed = validateClxPackageJson(json);
  assert.equal(parsed.ok, true);
  if (parsed.ok) {
    assert.equal(parsed.pkg.manifest.packageId, 'clx.custom.calm.negotiation.basics');
    assert.equal(parsed.pkg.modules[0].units[0].exercise.correctIndex, 1);
  }
});
