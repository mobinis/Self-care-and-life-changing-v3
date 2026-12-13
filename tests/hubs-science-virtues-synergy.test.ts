import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { resolveEntityVectorIconName } from '../src/utils/entityIconResolver';
import {
  FRANKLIN_VIRTUES,
  buildFranklinWeeklyMatrix,
  getWeeklyFocusVirtue,
  saveVirtueReflectionInRecords,
  toggleVirtueInRecords,
} from '../src/utils/virtueEngine';
import {
  computeCompoundingAnalytics,
  computeExplorationScience,
  computeGrowthEcosystemSynergy,
  computeLibraryScience,
  computeMemoryRetentionScience,
  computeTransformationScience,
} from '../src/utils/growthScienceEngine';
import {
  buildAllGrowthJournalLinkCandidates,
  resolveJournalLinks,
} from '../src/utils/journalHubEngine';
import { createDefaultLearnedItem } from '../src/utils/spacedRepetitionEngine';
import type {
  AppState,
  BookResourceItem,
  CompoundingMetric,
  ExplorationItem,
  TransformationDomain,
  VideoResourceItem,
} from '../src/types';

test('Franklin Virtues engine exposes 13 distinct virtues with science & Golden Mean metadata', () => {
  assert.equal(FRANKLIN_VIRTUES.length, 13);
  const seenKeys = new Set(FRANKLIN_VIRTUES.map(v => v.key));
  assert.equal(seenKeys.size, 13);
  for (const v of FRANKLIN_VIRTUES) {
    assert.ok(v.iconKey.length > 0, `iconKey required for ${v.key}`);
    assert.ok(v.goldenMean.includes('↔'), `Golden Mean balance expected for ${v.key}`);
    assert.ok(v.psychologicalMechanism.length > 20);
    assert.ok(v.implementationCue.startsWith('If '));
  }
});

test('Franklin 13-week cyclical focus rotates weekly across all 13 virtues', () => {
  const focusKeys = new Set<string>();
  for (let w = 0; w < 13; w++) {
    const focus = getWeeklyFocusVirtue('2026-01-01', w);
    assert.equal(focus.cycleWeek, w + 1);
    focusKeys.add(focus.virtue.key);
  }
  assert.equal(focusKeys.size, 13);
});

test('Franklin weekly matrix & pure reducers track upheld days, slips, reflection, and growth edge', () => {
  const today = '2026-12-12';
  let records = toggleVirtueInRecords([], today, 'temperance', 1000).nextRecords;
  records = toggleVirtueInRecords(records, '2026-12-11', 'temperance', 1001).nextRecords;
  records = toggleVirtueInRecords(records, today, 'order', 1002).nextRecords;
  records = saveVirtueReflectionInRecords(records, today, 'Paused before dinner and kept study desk tidy.', 1003);

  const matrix = buildFranklinWeeklyMatrix(records, today);
  assert.equal(matrix.weekDates.length, 7);
  assert.equal(matrix.weekDates[6], today);
  assert.equal(matrix.totalMarks, 3);
  assert.equal(matrix.possibleMarks, 91);
  assert.equal(matrix.strongestVirtueKey, 'temperance');
  const tempRow = matrix.rows.find(r => r.virtue.key === 'temperance');
  assert.equal(tempRow?.daysUpheld, 2);
  assert.equal(tempRow?.slips, 5);
  assert.equal(records.find(r => r.date === today)?.eveningReflection, 'Paused before dinner and kept study desk tidy.');
});

test('Compounding analytics computes Lally automaticity, Clear 1% gain, velocity, ETA, and sparkline', () => {
  const metric: CompoundingMetric = {
    id: 'cmp_1',
    goalId: 'Deep Writing Practice',
    unit: 'pages',
    baselineValue: 0,
    targetValue: 100,
    currentValue: 28,
    cumulativeHistory: [
      { date: '2026-12-06', delta: 4, value: 4 },
      { date: '2026-12-08', delta: 6, value: 10 },
      { date: '2026-12-10', delta: 8, value: 18 },
      { date: '2026-12-12', delta: 10, value: 28 },
    ],
  };

  const analytics = computeCompoundingAnalytics(metric, '2026-12-12');
  assert.equal(analytics.progressPct, 28);
  assert.equal(analytics.activeDaysLogged, 4);
  assert.ok(analytics.lallyAutomaticityPct > 10 && analytics.lallyAutomaticityPct < 30);
  assert.equal(analytics.clear1PctMultiplier30d, 1.35);
  assert.equal(analytics.clear1PctMultiplier365d, 37.78);
  assert.equal(analytics.velocity7dPerDay, 4);
  assert.equal(analytics.estimatedDaysToTarget, 18); // (100 - 28) / 4
  assert.equal(analytics.sparklinePoints.length, 4);
  assert.equal(analytics.sparklinePoints[3].normalizedY, 1);
});

test('Transformation, Exploration, Things I Learned, and Library science metrics stay consistent', () => {
  const domains: TransformationDomain[] = [
    {
      id: 'dom_health',
      key: 'health',
      name: 'Physical Vitality',
      icon: '',
      color: '',
      accentHex: '',
      vision: 'Energized body',
      desiredOutcome: '3 workouts/week',
      whyItMatters: 'Metabolic longevity',
      baseline: { status: 'measured', qualitativeNotes: 'Ready' },
      goalIds: ['g1'],
      habitIds: [],
      skillIds: [],
      taskIds: [],
      tags: [],
      createdAt: 1,
      updatedAt: 1,
    },
    {
      id: 'dom_rel',
      key: 'relationships',
      name: 'Relationships',
      icon: '',
      color: '',
      accentHex: '',
      vision: 'Deep care',
      desiredOutcome: 'Weekly outreach',
      whyItMatters: 'Belonging',
      baseline: { status: 'not_measured' },
      goalIds: [],
      habitIds: [],
      skillIds: [],
      tags: [],
      createdAt: 1,
      updatedAt: 1,
    },
  ];
  const trScience = computeTransformationScience(domains, [], [
    {
      id: 'g1',
      title: 'Mobility',
      description: '',
      priority: 'high',
      status: 'active',
      skillIds: [],
      taskIds: [],
      habitIds: [],
      milestones: [],
      progressPercent: 40,
      tags: [],
      createdAt: 1,
      updatedAt: 1,
    },
  ]);
  assert.equal(trScience.measuredDomains, 1);
  assert.equal(trScience.stageOfChange, 'Preparation');
  assert.equal(trScience.sdtNeeds.autonomyVitalityPct, 100);
  assert.equal(trScience.sdtNeeds.relatednessPct, 0);

  const explorations: ExplorationItem[] = [
    {
      id: 'exp_1',
      title: 'Learn Breathwork Science',
      description: 'CO2 tolerance & vagal tone',
      type: 'idea',
      tagIds: [],
      motivation: 'Calm',
      notes: '',
      researchQuestions: [
        { id: 'q1', question: 'What is BOLT score?', answer: 'Exhale hold time', resolved: true },
        { id: 'q2', question: 'Optimal cadence?', resolved: false },
      ],
      savedResources: [],
      priority: 'medium',
      status: 'researching',
      createdTaskIds: [],
      subtasks: [],
      createdAt: 1,
      updatedAt: 1,
    },
    {
      id: 'exp_2',
      title: 'Walk 5K',
      description: '',
      type: 'challenge',
      tagIds: [],
      motivation: 'Endurance',
      notes: '',
      researchQuestions: [],
      savedResources: [],
      priority: 'high',
      status: 'converted_to_goal',
      createdTaskIds: [],
      subtasks: [],
      createdAt: 1,
      updatedAt: 1,
    },
  ];
  const expScience = computeExplorationScience(explorations);
  assert.equal(expScience.ambidexterityLabel, 'Balanced Ambidexterity');
  assert.equal(expScience.curiosityClosurePct, 50);

  const learned = [
    createDefaultLearnedItem({
      id: 'l1',
      title: 'Spacing Effect',
      takeaway: 'Retrieval strengthens synaptic consolidation.',
      repetitions: 3,
      intervalDays: 14,
      easeFactor: 2.6,
      masteryLevel: 'retained',
      nextReviewDate: '2026-12-20',
    }),
    createDefaultLearnedItem({
      id: 'l2',
      title: 'Stoic Dichotomy',
      takeaway: 'Separate intention from external events.',
      repetitions: 0,
      intervalDays: 1,
      easeFactor: 2.5,
      masteryLevel: 'seedling',
      nextReviewDate: '2026-12-10',
    }),
  ];
  const mem = computeMemoryRetentionScience(learned, '2026-12-12');
  assert.equal(mem.dueNowCount, 1);
  assert.equal(mem.retainedCount, 1);
  assert.equal(mem.earlyCount, 1);
  assert.ok(mem.retentionIndexPct > 30 && mem.retentionIndexPct < 95);

  const lib = computeLibraryScience(
    [{ id: 'b1', title: 'Atomic Habits', author: 'Clear', totalPages: 300, pagesRead: 150, status: 'reading' } as BookResourceItem],
    [{ id: 'v1', title: 'Huberman Focus', category: 'Focus', durationLabel: '20m', url: 'https://example.com', addedAt: 1 } as VideoResourceItem],
    [{ id: 'r1', bookTitle: 'Atomic Habits', startPage: 120, endPage: 150, durationMinutes: 35, date: '2026-12-12' }],
    new Set(['v1'])
  );
  assert.equal(lib.dualCodingActive, true);
  assert.equal(lib.avgBookCompletionPct, 50);
  assert.equal(lib.totalReadingMinutes, 35);

  const synergy = computeGrowthEcosystemSynergy({
    todayStr: '2026-12-12',
    virtueRecords: [{ date: '2026-12-12', virtues: { temperance: true, order: true }, timestamp: 1 }],
    journalCountToday: 1,
    learnedItems: learned,
    compoundingMetrics: [],
    explorationItems: explorations,
    transformationCycles: [],
  });
  assert.equal(synergy.virtuesUpheldToday, 2);
  assert.ok(synergy.synergyScorePct >= 25);
});

test('JournalHub resolves virtue, domain, exploration, and lesson links cleanly', () => {
  const mockState = {
    connectedDomains: [{ id: 'dom_1', name: 'Deep Focus' }],
    explorationItems: [{ id: 'exp_1', title: 'Cold Plunge Protocol' }],
    learnedItems: [{ id: 'lrn_1', title: 'Implementation Intentions' }],
    connectedGoals: [],
    roadmapGoals: [],
    roadmapSteps: [],
    connectedTimeBlocks: [],
    timeBlocks: [],
    bookResources: [],
    videoResources: [],
  } as unknown as AppState;

  const fullCandidates = buildAllGrowthJournalLinkCandidates(mockState);
  assert.ok(fullCandidates.some(c => c.targetType === 'virtue' && c.targetId === 'temperance'));
  assert.ok(fullCandidates.some(c => c.targetType === 'domain' && c.targetId === 'dom_1'));
  assert.ok(fullCandidates.some(c => c.targetType === 'exploration' && c.targetId === 'exp_1'));
  assert.ok(fullCandidates.some(c => c.targetType === 'lesson' && c.targetId === 'lrn_1'));

  const resolved = resolveJournalLinks(
    [
      { targetType: 'virtue', targetId: 'tranquility', labelSnapshot: 'Tranquility' },
      { targetType: 'domain', targetId: 'dom_1', labelSnapshot: 'Old Domain' },
      { targetType: 'exploration', targetId: 'exp_missing', labelSnapshot: 'Deleted Idea' },
    ],
    mockState
  );
  assert.equal(resolved[0].exists, true);
  assert.equal(resolved[0].resolvedTitle, 'Tranquility');
  assert.equal(resolved[1].resolvedTitle, 'Deep Focus');
  assert.equal(resolved[2].exists, false);
});

test('EntityIcon resolves legacy emojis to Lucide vector icons while preserving custom image URLs', () => {
  assert.equal(resolveEntityVectorIconName('✨'), 'sparkles');
  assert.equal(resolveEntityVectorIconName('💪'), 'dumbbell');
  assert.equal(resolveEntityVectorIconName('🏃'), 'footprints');
  assert.equal(resolveEntityVectorIconName('📖'), 'book_open');
  assert.equal(resolveEntityVectorIconName('🧠'), 'brain');
  assert.equal(resolveEntityVectorIconName('⚖️'), 'scale');
  assert.equal(resolveEntityVectorIconName('🛡️'), 'shield');
  assert.equal(resolveEntityVectorIconName('https://example.com/cover.png'), null);
  assert.equal(resolveEntityVectorIconName('media://asset_123'), null);
  assert.equal(resolveEntityVectorIconName('data:image/png;base64,AAA'), null);
});

test('Native SeedDataFactory and Compose UI maintain 1:1 seed resource & vector icon parity', () => {
  const root = path.resolve(import.meta.dirname, '..');
  const seedEngine = fs.readFileSync(
    path.join(root, 'native/app/src/main/java/com/selfcarehero/nativeapp/domain/PinSecurityAndBackupEngine.kt'),
    'utf8'
  );
  const nativeGrowth = fs.readFileSync(
    path.join(root, 'native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/GrowthScreen.kt'),
    'utf8'
  );
  const cairnIcons = fs.readFileSync(
    path.join(root, 'native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/CairnIcons.kt'),
    'utf8'
  );

  for (const id of ['book_carnegie', 'book_boundaries', 'book_crucial_convos', 'book_permission_feel', 'vid_breathing', 'vid_eq_emotions', 'expl_1']) {
    assert.ok(seedEngine.includes(id), `Native SeedDataFactory missing seed ID ${id}`);
  }
  assert.ok(cairnIcons.includes('fun forEmojiOrKey'), 'CairnIcons.kt must provide forEmojiOrKey vector resolver');
  assert.ok(nativeGrowth.includes('CairnIcons.forEmojiOrKey'), 'Native GrowthScreen.kt must render vector icons via CairnIcons.forEmojiOrKey');
  assert.equal(/\$\{domain\.icon\}|\$\{book\.coverEmoji\}|\$\{t\.icon\}/.test(nativeGrowth), false, 'Native GrowthScreen.kt must not interpolate raw emoji strings into card titles');
});

