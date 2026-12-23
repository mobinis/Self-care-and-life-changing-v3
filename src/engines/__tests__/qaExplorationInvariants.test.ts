import assert from 'node:assert/strict';
import test from 'node:test';
import {
  checkWebAppStateInvariants,
  createSeededRng,
  GRADLE_MATRIX_INFO,
  isDestructiveActionAllowed,
  REQUIRED_VIEWPORT_PROFILES,
} from '../qaExplorationInvariants.ts';
import type { AppState } from '../../types.ts';

function minimalState(overrides: Partial<AppState> = {}): AppState {
  return {
    v: 23,
    profileName: 'QA User',
    coreStatement: '',
    sprintTitle: '',
    coins: 25,
    restDayShields: 1,
    dailyXpSoftCap: 100,
    dailyXpHardCap: 200,
    lowEnergyMode: false,
    mvdModeEnabled: false,
    pinLockEnabled: false,
    circadianConfig: {
      enabled: true,
      wakeTimeStr: '07:00',
      bedTimeStr: '23:00',
      caffeineCutoffHoursBeforeSleep: 8,
      screenCurfewHoursBeforeSleep: 1,
    },
    themePersonalization: {
      presetId: 'ink_ember_default',
      density: 'comfortable',
      isDarkMode: false,
    },
    nodes: [{ id: 'n_1', title: 'QA_FX_Habit', cat: 'mind', x: 0, y: 0, xp: 10, done: false } as unknown as AppState['nodes'][number]],
    ev: [],
    habitStacks: [],
    timeBlocks: [
      {
        id: 'tb_1',
        title: 'QA_FX_Block',
        category: 'deep-work',
        estimatedDurationMinutes: 45,
        actualDurationMinutes: 0,
        scheduledTime: '09:00',
        plannedEndTime: '09:45',
        date: '2026-12-23',
        completed: false,
        status: 'planned',
        inTimeline: true,
        energy: 'steady',
        scopeVariant: 'standard',
        checklist: [],
      },
    ],
    activeTimer: null,
    unplannedTimeLogs: [],
    futureHorizonPlans: [],
    connectedDomains: [],
    transformationCycles: [],
    compoundingMetrics: [],
    explorationItems: [],
    measurableTargets: [],
    roadmapGoals: [],
    bookResources: [],
    videoResources: [],
    calisthenicsExercises: [],
    workoutTemplates: [],
    workoutSessions: [],
    screenTimeSessions: [],
    relationshipContacts: [],
    goodDeeds: [],
    learnedItems: [],
    feynmanAttempts: [],
    systems: [],
    virtueRecords: [],
    jr: [],
    urges: [],
    antiGoals: [],
    reminders: [],
    quietHours: {
      enabled: false,
      startTime: '22:00',
      endTime: '07:00',
      channels: {
        routines: false,
        targets: false,
        relationships: false,
        screenCurfew: false,
        caffeineCutoff: false,
        learning: false,
      },
    },
    plugins: [],
    rewardCatalog: [],
    rewardHistory: [],
    weeklyQuests: [],
    habitContracts: [],
    xpLimiterLedger: {},
    ecosystemFeed: [],
    morningRoutine: { id: 'mr_1', name: 'Morning', steps: [] },
    dayNotes: {},
    ...overrides,
  };
}

test('seeded PRNG produces deterministic replayable sequences', () => {
  const r1 = createSeededRng(20261223);
  const r2 = createSeededRng(20261223);
  const seq1 = Array.from({ length: 10 }, () => r1());
  const seq2 = Array.from({ length: 10 }, () => r2());
  assert.deepEqual(seq1, seq2);
});

test('destructive action safety guard allows only QA_FX_ owned fixtures', () => {
  assert.equal(isDestructiveActionAllowed('Delete', 'Real User Note'), false);
  assert.equal(isDestructiveActionAllowed('Factory Reset', 'App'), false);
  assert.equal(isDestructiveActionAllowed('Remove item', 'QA_FX_Sample'), true);
  assert.equal(isDestructiveActionAllowed('Delete', 'Other', true), true);
  assert.equal(isDestructiveActionAllowed('Expand', 'Real User Note'), true);
});

test('matrix profiles match real Gradle config and required viewports', () => {
  assert.equal(GRADLE_MATRIX_INFO.minSdk, 26);
  assert.equal(GRADLE_MATRIX_INFO.targetSdk, 36);
  assert.ok(GRADLE_MATRIX_INFO.ciApiLevels.includes(26));
  const widths = REQUIRED_VIEWPORT_PROFILES.map((p) => p.widthDp);
  assert.ok(widths.includes(360) && widths.includes(390) && widths.includes(412) && widths.includes(840));
});

test('clean state passes invariants and corrupted state flags every defect class', () => {
  assert.deepEqual(checkWebAppStateInvariants(minimalState()), []);

  const bad = minimalState({
    coins: -10,
    dailyXpSoftCap: 250,
    dailyXpHardCap: 100,
    timeBlocks: [
      {
        ...minimalState().timeBlocks[0],
        id: 'dup',
        estimatedDurationMinutes: 0,
        actualDurationMinutes: -3,
        scheduledTime: '11:00',
        plannedEndTime: '11:00',
      },
      {
        ...minimalState().timeBlocks[0],
        id: 'dup',
        scheduledTime: '99:99',
      },
    ],
    curatedLibrary: {
      version: 1,
      resources: [
        { id: 'r1', kind: 'article', title: 'One', tags: [], sourceUrls: [], notes: '', highlights: [], archived: false, createdAt: '', updatedAt: '' } as unknown as NonNullable<AppState['curatedLibrary']>['resources'][number],
        { id: 'r1', kind: 'article', title: 'Dup', tags: [], sourceUrls: [], notes: '', highlights: [], archived: false, createdAt: '', updatedAt: '' } as unknown as NonNullable<AppState['curatedLibrary']>['resources'][number],
      ],
      researchPacks: [
        {
          id: 'p1',
          title: 'Pack',
          summary: '',
          status: 'active',
          tags: [],
          references: [{ resourceId: 'missing_r', role: 'primary' }],
          claims: [],
          openQuestions: [],
          createdAt: '',
          updatedAt: '',
        } as unknown as NonNullable<AppState['curatedLibrary']>['researchPacks'][number],
      ],
      mergeHistory: [],
      deletedArchive: [],
    },
  });

  const codes = new Set(checkWebAppStateInvariants(bad).map((v) => v.code));
  assert.ok(codes.has('duplicate_id'));
  assert.ok(codes.has('invalid_duration'));
  assert.ok(codes.has('invalid_actual_duration'));
  assert.ok(codes.has('invalid_time_format'));
  assert.ok(codes.has('zero_length_time_range'));
  assert.ok(codes.has('dangling_resource_ref'));
  assert.ok(codes.has('negative_coins'));
  assert.ok(codes.has('inverted_xp_caps'));
});
