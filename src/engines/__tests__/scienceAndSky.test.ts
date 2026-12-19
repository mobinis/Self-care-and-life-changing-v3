/// <reference types="node" />
import assert from 'node:assert/strict';
import test from 'node:test';
import {
  applySm2Review,
  autoSlotBestWindow,
  buildSkyHorizonBands,
  computeCircadianFitPct,
  computeCompoundingAnalytics,
  computeExplorationAmbidexterity,
  computeProgression,
  computeTransformationPortfolioInsight,
  computeTransformationScience,
  findTimelineGaps,
  resolveCurrentSkyPhase,
  resolveDurationForScope,
} from '../scienceAndSky';
import type {
  CircadianConfig,
  CompoundingMetric,
  ExplorationItem,
  LearnedItem,
  TimeBlockTask,
  TransformationDomain,
} from '../../types';

const DEFAULT_CIRCADIAN: CircadianConfig = {
  enabled: true,
  wakeTimeStr: '07:00',
  bedTimeStr: '23:00',
  caffeineCutoffHoursBeforeSleep: 10,
  screenCurfewHoursBeforeSleep: 2,
};

function makeDomain(
  id: string,
  key: string,
  category: TransformationDomain['category'],
  currentScore: number,
  targetScore: number,
  measured = true
): TransformationDomain {
  return {
    id,
    key,
    name: key,
    icon: 'compass',
    accentHex: '#3D7A5A',
    category,
    vision: '',
    desiredOutcome: '',
    whyItMatters: '',
    baseline: {
      status: measured ? 'measured' : 'not_measured',
      currentScore,
      targetScore,
      ifThenCue: '',
      woopObstacle: '',
      qualitativeNotes: '',
      lastAssessedDate: '2026-12-18',
    },
    linkedHabitIds: [],
    linkedTargetIds: [],
    linkedBlockIds: [],
    updatedAt: 1,
  };
}

test('sky circadian bands, timeline gap finder, auto-slotting, and fit score behave deterministically', () => {
  const bands = buildSkyHorizonBands(DEFAULT_CIRCADIAN);
  assert.equal(bands.length, 6);
  assert.equal(resolveCurrentSkyPhase(8 * 60, DEFAULT_CIRCADIAN).phase, 'cortisol_peak');
  assert.equal(resolveCurrentSkyPhase(2 * 60, DEFAULT_CIRCADIAN).phase, 'sleep_rest');

  const blocks: TimeBlockTask[] = [
    {
      id: 'b1',
      title: 'Deep Design',
      category: 'focus',
      estimatedDurationMinutes: 90,
      actualDurationMinutes: 0,
      scheduledTime: '08:00',
      date: '2026-12-18',
      completed: false,
      inTimeline: true,
      energy: 'deep',
      status: 'planned',
      scopeVariant: 'standard',
      checklist: [],
    },
    {
      id: 'b2',
      title: 'Misaligned Deep at Night',
      category: 'focus',
      estimatedDurationMinutes: 60,
      actualDurationMinutes: 0,
      scheduledTime: '22:00',
      date: '2026-12-18',
      completed: false,
      inTimeline: true,
      energy: 'deep',
      status: 'planned',
      scopeVariant: 'standard',
      checklist: [],
    },
  ];

  const gaps = findTimelineGaps(blocks, '2026-12-18', DEFAULT_CIRCADIAN, 30);
  assert.ok(gaps.length >= 2);
  assert.ok(gaps.every((g) => g.durationMinutes >= 30));

  const slottedDeep = autoSlotBestWindow(blocks, '2026-12-18', 45, 'deep', DEFAULT_CIRCADIAN);
  assert.equal(slottedDeep.exactEnergyMatch, true);

  const fitAll = computeCircadianFitPct(blocks, DEFAULT_CIRCADIAN);
  assert.ok(fitAll > 40 && fitAll < 95);
  assert.equal(computeCircadianFitPct([], DEFAULT_CIRCADIAN), 100);

  assert.equal(resolveDurationForScope(blocks[0], 'minimum'), 45);
  assert.equal(resolveDurationForScope(blocks[0], 'standard'), 90);
  assert.equal(resolveDurationForScope(blocks[0], 'stretch'), 126);
});

test('progression, compounding analytics, transformation insights, exploration, and SM-2 compute valid boundaries', () => {
  const prog = computeProgression([
    { t: 1, d: '2026-12-18', n: 'h1', c: 1, x: 150 },
    { t: 2, d: '2026-12-18', n: 'h2', c: 1, x: -20 },
  ]);
  assert.equal(prog.totalXp, 150);
  assert.equal(prog.level, 2);
  assert.equal(prog.currentXp, 50);

  const metric: CompoundingMetric = {
    id: 'cm1',
    title: 'Reading Hours',
    unit: 'hrs',
    baselineValue: 0,
    targetValue: 20,
    currentValue: 10,
    autoCreditEnabled: false,
    cumulativeHistory: [
      { date: '2026-12-15', delta: 3, value: 3 },
      { date: '2026-12-18', delta: 7, value: 10 },
    ],
  };
  const analytics = computeCompoundingAnalytics(metric, '2026-12-18');
  assert.equal(analytics.progressPct, 50);
  assert.equal(analytics.uniqueDays, 2);
  assert.ok((analytics.estDays ?? 0) > 0);

  const emptyDomainsInsight = computeTransformationPortfolioInsight([], [], []);
  assert.equal(emptyDomainsInsight.avgCurrentScore, 0);
  assert.equal(emptyDomainsInsight.largestGapPoints, 0);

  const domains = [
    makeDomain('d1', 'sleep', 'vitality', 4, 9, true),
    makeDomain('d2', 'focus', 'competence', 7, 8, true),
    makeDomain('d3', 'friends', 'relatedness', 8, 9, true),
  ];
  const science = computeTransformationScience(domains, [], []);
  assert.equal(science.measuredCount, 3);
  assert.equal(science.stageOfChange, 'Preparation');
  assert.equal(science.combPriority, 'Energy & Vitality');

  const portfolio = computeTransformationPortfolioInsight(domains, [], []);
  assert.equal(portfolio.largestGapDomainKey, 'sleep');
  assert.equal(portfolio.largestGapPoints, 5);

  const expItems: ExplorationItem[] = [
    { id: 'e1', title: 'Idea', description: '', domainKey: 'learn', status: 'idea', priority: 'medium', estimatedMinutes: 30, researchQuestions: [] },
    { id: 'e2', title: 'Test', description: '', domainKey: 'learn', status: 'testing', priority: 'high', estimatedMinutes: 45, researchQuestions: [] },
    { id: 'e3', title: 'Done', description: '', domainKey: 'learn', status: 'committed', priority: 'high', estimatedMinutes: 60, researchQuestions: [] },
  ];
  const ambi = computeExplorationAmbidexterity(expItems);
  assert.equal(ambi.explorePct, 67);
  assert.equal(ambi.label, 'Balanced Ambidexterity');
  assert.equal(computeExplorationAmbidexterity([]).label, 'Blank Slate');

  const baseCard: LearnedItem = {
    id: 'li1',
    title: 'Dual Coding',
    pillarId: 'learn',
    category: 'memory',
    takeaway: 'Pair visuals with words',
    prompt: 'What is dual coding?',
    answer: 'Pairing visual imagery with verbal explanations.',
    repetitions: 0,
    easeFactor: 2.5,
    intervalDays: 1,
    nextReviewDate: '2026-12-18',
  };
  const r1 = applySm2Review(baseCard, 5, '2026-12-18');
  assert.equal(r1.repetitions, 1);
  assert.equal(r1.intervalDays, 1);
  const r2 = applySm2Review(r1, 5, '2026-12-19');
  assert.equal(r2.repetitions, 2);
  assert.equal(r2.intervalDays, 6);
  const rFail = applySm2Review(r2, 1, '2026-12-25');
  assert.equal(rFail.repetitions, 0);
  assert.equal(rFail.intervalDays, 1);
});
