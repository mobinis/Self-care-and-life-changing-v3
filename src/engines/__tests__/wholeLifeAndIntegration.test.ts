/// <reference types="node" />
import assert from 'node:assert/strict';
import test from 'node:test';
import { LIFE_SKILL_PLAYBOOKS } from '../../data/lifeSkillsPlaybook';
import { createSeedState } from '../../data/seedState';
import { WHOLE_LIFE_DOMAINS } from '../wholeLifeCatalog';
import {
  computeWholeLifeDomainReadiness,
  computeWholeLifePortfolioSummary,
  createInitialWholeLifeProgressState,
  evaluateWholeLifeExercise,
  incrementWholeLifePracticalAction,
  sanitizeWholeLifeProgressState,
  toggleWholeLifeLessonCompletion,
  validateWholeLifeCatalogIntegrity,
} from '../wholeLifeEngine';
import { createDefaultMoneyPillarState } from '../moneyPillarEngine';
import { sanitizeImportedSnapshot } from '../stateSanitizer';
import { searchCommandItems } from '../commandPaletteEngine';
import {
  buildRoundTripBrief,
  executeReadOnlyMcpTool,
  runOfflineSquad,
} from '../agentHarnessEngine';

test('wholeLifeCatalog passes integrity validation across all 16 domains', () => {
  const errors = validateWholeLifeCatalogIntegrity();
  assert.deepEqual(errors, []);
  assert.equal(WHOLE_LIFE_DOMAINS.length, 16);
  const totalLessons = WHOLE_LIFE_DOMAINS.reduce((sum, d) => sum + d.lessons.length, 0);
  const totalCompetencies = WHOLE_LIFE_DOMAINS.reduce((sum, d) => sum + d.competencies.length, 0);
  assert.equal(totalLessons, 32);
  assert.ok(totalCompetencies >= 32);
  for (const dom of WHOLE_LIFE_DOMAINS) {
    assert.ok(dom.nonClinicalBoundaryNote.trim().length > 10);
    assert.ok(dom.lessons.every((l) => l.keyPrinciples.length >= 2));
  }
});

test('wholeLifeEngine toggles lessons, evaluates checks, increments micro-reps, and updates readiness', () => {
  const seed = createSeedState();
  const baseProgress = createInitialWholeLifeProgressState(1000);
  const domain = WHOLE_LIFE_DOMAINS[0];

  const afterLesson = toggleWholeLifeLessonCompletion(baseProgress, domain.lessons[0].id, 2000);
  assert.equal(afterLesson.completedLessonIds.includes(domain.lessons[0].id), true);

  const toggledBack = toggleWholeLifeLessonCompletion(afterLesson, domain.lessons[0].id, 2100);
  assert.equal(toggledBack.completedLessonIds.includes(domain.lessons[0].id), false);

  const wrongChoice = (domain.exercise.correctIndex + 1) % domain.exercise.options.length;
  const wrongRes = evaluateWholeLifeExercise(afterLesson, domain.id, wrongChoice, 3000);
  assert.equal(wrongRes.isCorrect, false);
  assert.equal(wrongRes.nextProgress.completedExerciseIds.includes(domain.exercise.id), false);

  const rightRes = evaluateWholeLifeExercise(afterLesson, domain.id, domain.exercise.correctIndex, 3500);
  assert.equal(rightRes.isCorrect, true);
  assert.equal(rightRes.nextProgress.completedExerciseIds.includes(domain.exercise.id), true);

  const day1Ms = Date.parse('2026-12-10T10:00:00.000Z');
  const afterAction = incrementWholeLifePracticalAction(rightRes.nextProgress, domain.id, day1Ms);
  assert.equal(afterAction.practicalActionCounts[domain.id], 1);
  assert.equal(afterAction.practicalActionLogs?.length, 1);

  const baseReadiness = computeWholeLifeDomainReadiness(seed, domain);
  const boostedReadiness = computeWholeLifeDomainReadiness(
    { ...seed, wholeLifeProgress: afterAction },
    domain,
    day1Ms
  );
  assert.ok(boostedReadiness.evidenceIndexPct > baseReadiness.evidenceIndexPct);
  assert.equal(boostedReadiness.exercisePts, 25);
  assert.equal(boostedReadiness.evidenceBacked, true);
  assert.equal(boostedReadiness.assessmentState, 'evidence_backed');

  const portfolio = computeWholeLifePortfolioSummary({ ...seed, wholeLifeProgress: afterAction }, day1Ms);
  assert.equal(portfolio.domains.length, 16);
  assert.equal(portfolio.totalLessonsCount, 32);
  assert.equal(portfolio.completedLessonsCount, 1);
  assert.equal(portfolio.masteredExercisesCount, 1);
  assert.equal(portfolio.evidenceBackedDomainsCount, 1);
  assert.ok(portfolio.strongestDomain);
  assert.ok(portfolio.bottleneckDomain);
});

test('wholeLifeEngine: empty domain & missing baseline never substitute 5.0 or inflate evidence', () => {
  const seed = createSeedState();
  const domain = WHOLE_LIFE_DOMAINS[0];
  const emptyState = {
    ...seed,
    connectedDomains: [],
    roadmapGoals: [],
    timeBlocks: [],
    wholeLifeProgress: undefined,
  };
  const portfolio = computeWholeLifePortfolioSummary(emptyState);
  assert.equal(portfolio.avgEvidenceIndexPct, 0);
  assert.equal(portfolio.assessedDomainsCount, 0);
  assert.equal(portfolio.evidenceBackedDomainsCount, 0);
  assert.equal(portfolio.strongestDomain, null);

  const missingBaseline = {
    ...emptyState,
    connectedDomains: seed.connectedDomains.map((d) => ({
      ...d,
      baseline: { ...d.baseline, status: 'not_measured' as const, currentScore: 5, targetScore: 8 },
    })),
  };
  const res = computeWholeLifeDomainReadiness(missingBaseline, domain);
  assert.equal(res.baselineScoreAvg, null);
  assert.equal(res.targetScoreAvg, null);
  assert.equal(res.baselineStatus, 'not_assessed');
  assert.equal(res.assessmentState, 'not_assessed');
  assert.equal(res.evidenceIndexPct, 0);
  assert.equal(res.evidenceBacked, false);
  assert.match(res.selfReportedSummary, /Not assessed/i);
});

test('wholeLifeEngine: self-reported baseline only yields Self-assessed state and 0% Evidence Index', () => {
  const seed = createSeedState();
  const domain = WHOLE_LIFE_DOMAINS[0];
  const selfOnlyState = {
    ...seed,
    connectedDomains: seed.connectedDomains.map((d) =>
      d.key === 'fitness_movement'
        ? {
            ...d,
            baseline: {
              ...d.baseline,
              status: 'measured' as const,
              currentScore: 9,
              targetScore: 10,
              lastAssessedDate: '2026-12-18',
              assessmentCount: 1,
            },
          }
        : { ...d, baseline: { ...d.baseline, status: 'not_measured' as const } }
    ),
    roadmapGoals: [],
    timeBlocks: [],
    wholeLifeProgress: undefined,
  };
  const res = computeWholeLifeDomainReadiness(selfOnlyState, domain);
  assert.equal(res.baselineScoreAvg, 9);
  assert.equal(res.targetScoreAvg, 10);
  assert.equal(res.baselineStatus, 'self_assessed');
  assert.equal(res.assessmentState, 'self_assessed');
  assert.equal(res.evidenceIndexPct, 0);
  assert.equal(res.evidenceBacked, false);
  assert.match(res.selfReportedSummary, /excluded from Evidence Index/i);
});

test('wholeLifeEngine: uncompleted, hollow, planned, skipped, cancelled & paused goals/blocks give 0% commitment', () => {
  const seed = createSeedState();
  const domain = WHOLE_LIFE_DOMAINS[0];
  const baseEmpty = {
    ...seed,
    connectedDomains: seed.connectedDomains.map((d) => ({
      ...d,
      baseline: { ...d.baseline, status: 'not_measured' as const },
      linkedBlockIds: [],
    })),
    wholeLifeProgress: undefined,
  };

  const withPlanningOnly = {
    ...baseEmpty,
    roadmapGoals: [
      {
        id: 'rg_open',
        title: 'Run 5k',
        domainId: 'domain_fitness_movement',
        horizon: '30d' as const,
        why: 'Stamina',
        status: 'active' as const,
        milestones: [],
      },
      {
        id: 'rg_hollow',
        title: 'Hollow Completed Goal',
        domainId: domain.id,
        horizon: '30d' as const,
        why: 'Test',
        status: 'completed' as const,
        milestones: [{ id: 'm1', title: 'Step 1', done: false }],
      },
    ],
    timeBlocks: [
      {
        ...seed.timeBlocks[0],
        id: 'tb_plan',
        title: 'Planned run',
        date: '2026-12-18',
        completed: false,
        status: 'planned' as const,
        linkedEntityType: 'domain' as const,
        linkedEntityId: 'domain_fitness_movement',
      },
      {
        ...seed.timeBlocks[0],
        id: 'tb_skip',
        title: 'Skipped run',
        date: '2026-12-18',
        completed: true,
        status: 'skipped' as const,
        linkedEntityType: 'domain' as const,
        linkedEntityId: 'domain_fitness_movement',
      },
      {
        ...seed.timeBlocks[0],
        id: 'tb_cancel',
        title: 'Cancelled run',
        date: '2026-12-18',
        completed: true,
        status: 'cancelled' as typeof seed.timeBlocks[number]['status'],
        linkedEntityType: 'domain' as const,
        linkedEntityId: 'domain_fitness_movement',
      },
      {
        ...seed.timeBlocks[0],
        id: 'tb_pause',
        title: 'Paused run',
        date: '2026-12-18',
        completed: true,
        status: 'paused' as const,
        linkedEntityType: 'domain' as const,
        linkedEntityId: 'domain_fitness_movement',
      },
    ],
  };

  const res = computeWholeLifeDomainReadiness(withPlanningOnly, domain);
  assert.equal(res.completedGoalsCount, 0);
  assert.equal(res.plannedGoalsCount, 2);
  assert.equal(res.completedBlocksCount, 0);
  assert.equal(res.plannedBlocksCount, 2);
  assert.equal(res.skippedBlocksCount, 1);
  assert.equal(res.cancelledBlocksCount, 1);
  assert.equal(res.commitmentPts, 0);
  assert.equal(res.evidenceIndexPct, 0);
});

test('wholeLifeEngine: completed blocks & goals raise Evidence Index without multi-relationship double counting', () => {
  const seed = createSeedState();
  const domain = WHOLE_LIFE_DOMAINS[0];
  const state = {
    ...seed,
    connectedDomains: seed.connectedDomains.map((d) =>
      d.key === 'fitness_movement'
        ? { ...d, baseline: { ...d.baseline, status: 'not_measured' as const }, linkedBlockIds: ['tb_done'] }
        : { ...d, baseline: { ...d.baseline, status: 'not_measured' as const }, linkedBlockIds: [] }
    ),
    roadmapGoals: [
      {
        id: 'rg_done',
        title: '8 weeks Zone 2',
        domainId: 'domain_fitness_movement',
        horizon: '90d' as const,
        why: 'Endurance',
        status: 'completed' as const,
        milestones: [{ id: 'm1', title: 'Complete', done: true }],
      },
    ],
    timeBlocks: [
      {
        ...seed.timeBlocks[0],
        id: 'tb_done',
        title: 'Morning Zone 2',
        date: '2026-12-18',
        completed: true,
        status: 'completed' as const,
        linkedEntityType: 'domain' as const,
        linkedEntityId: 'domain_fitness_movement',
      },
    ],
    wholeLifeProgress: undefined,
  };

  const res = computeWholeLifeDomainReadiness(state, domain);
  assert.equal(res.completedBlocksCount, 1);
  assert.equal(res.completedGoalsCount, 1);
  assert.equal(res.commitmentPts, 25);
  assert.equal(res.evidenceIndexPct, 25);
});

test('wholeLifeEngine: distinct-day actions, burst/same-day deduplication, stale decay & reassessed states', () => {
  const seed = createSeedState();
  const domain = WHOLE_LIFE_DOMAINS[0];
  const empty = {
    ...seed,
    connectedDomains: [],
    roadmapGoals: [],
    timeBlocks: [],
  };

  const d1 = Date.parse('2026-12-10T08:00:00.000Z');
  const d2 = Date.parse('2026-12-14T08:00:00.000Z');
  const d3 = Date.parse('2026-12-18T08:00:00.000Z');
  let distinctProg = createInitialWholeLifeProgressState(d1);
  distinctProg = incrementWholeLifePracticalAction(distinctProg, domain.id, d1);
  distinctProg = incrementWholeLifePracticalAction(distinctProg, domain.id, d2);
  distinctProg = incrementWholeLifePracticalAction(distinctProg, domain.id, d3);

  const distinctRes = computeWholeLifeDomainReadiness(
    { ...empty, wholeLifeProgress: distinctProg },
    domain,
    Date.parse('2026-12-20T00:00:00.000Z')
  );
  assert.equal(distinctRes.actionsLogged, 3);
  assert.equal(distinctRes.creditedActionDays, 3);
  assert.equal(distinctRes.duplicateActionsFiltered, 0);
  assert.equal(distinctRes.actionPts, 25);
  assert.match(distinctRes.evidenceRecencyLabel, /^Recent/);

  // 6 taps on same day -> identical to 1 tap
  let spamProg = incrementWholeLifePracticalAction(createInitialWholeLifeProgressState(d3), domain.id, d3);
  const singleRes = computeWholeLifeDomainReadiness({ ...empty, wholeLifeProgress: spamProg }, domain, d3);
  for (let i = 1; i <= 4; i++) {
    spamProg = incrementWholeLifePracticalAction(spamProg, domain.id, d3 + i * 30_000);
  }
  spamProg = incrementWholeLifePracticalAction(spamProg, domain.id, d3 + 4 * 3_600_000);
  const spamRes = computeWholeLifeDomainReadiness({ ...empty, wholeLifeProgress: spamProg }, domain, d3 + 5 * 3_600_000);
  assert.equal(spamRes.actionsLogged, 6);
  assert.equal(spamRes.creditedActionDays, 1);
  assert.equal(spamRes.duplicateActionsFiltered, 5);
  assert.equal(spamRes.actionPts, singleRes.actionPts);
  assert.equal(spamRes.actionPts, 8);

  // Stale actions > 45d ago decay by 0.75x when no completed blocks/goals exist
  const o1 = Date.parse('2026-10-01T08:00:00.000Z');
  const o2 = Date.parse('2026-10-02T08:00:00.000Z');
  const o3 = Date.parse('2026-10-03T08:00:00.000Z');
  let staleProg = createInitialWholeLifeProgressState(o1);
  staleProg = incrementWholeLifePracticalAction(staleProg, domain.id, o1);
  staleProg = incrementWholeLifePracticalAction(staleProg, domain.id, o2);
  staleProg = incrementWholeLifePracticalAction(staleProg, domain.id, o3);
  const staleRes = computeWholeLifeDomainReadiness(
    { ...empty, wholeLifeProgress: staleProg },
    domain,
    Date.parse('2026-12-20T00:00:00.000Z')
  );
  assert.match(staleRes.evidenceRecencyLabel, /^Stale/);
  assert.equal(staleRes.actionPts, 19);

  // Reassessed state detection
  const reassessedRes = computeWholeLifeDomainReadiness(
    {
      ...empty,
      connectedDomains: seed.connectedDomains
        .filter((d) => d.key === 'fitness_movement')
        .map((d) => ({
          ...d,
          baseline: {
            ...d.baseline,
            status: 'measured' as const,
            currentScore: 8,
            targetScore: 9,
            lastAssessedDate: '2026-12-19',
            assessmentCount: 2,
            previousScore: 5,
            previousAssessedDate: '2026-11-15',
          },
        })),
      wholeLifeProgress: staleProg,
    },
    domain,
    Date.parse('2026-12-20T00:00:00.000Z')
  );
  assert.equal(reassessedRes.baselineStatus, 'reassessed');
  assert.equal(reassessedRes.assessmentState, 'reassessed');

  // Legacy untimestamped practicalActionCounts capped at 0.5 day unit
  const legacyRes = computeWholeLifeDomainReadiness(
    {
      ...empty,
      wholeLifeProgress: {
        ...createInitialWholeLifeProgressState(0),
        practicalActionCounts: { [domain.id]: 25 },
      },
    },
    domain
  );
  assert.equal(legacyRes.creditedActionDays, 0);
  assert.equal(legacyRes.actionPts, 4);
  assert.match(legacyRes.evidenceQualityLabel, /un-timestamped/i);
});

test('wholeLifeEngine: canonical parity fixture produces identical results to Native engine', () => {
  const seed = createSeedState();
  const domain = WHOLE_LIFE_DOMAINS[0];
  const d1 = Date.parse('2026-12-15T10:00:00.000Z');
  const d2 = Date.parse('2026-12-18T10:00:00.000Z');
  const refNow = Date.parse('2026-12-20T00:00:00.000Z');

  let prog = createInitialWholeLifeProgressState(d1);
  prog = toggleWholeLifeLessonCompletion(prog, domain.lessons[0].id, d1);
  prog = evaluateWholeLifeExercise(prog, domain.id, domain.exercise.correctIndex, d1).nextProgress;
  prog = incrementWholeLifePracticalAction(prog, domain.id, d1);
  prog = incrementWholeLifePracticalAction(prog, domain.id, d2);
  prog = incrementWholeLifePracticalAction(prog, domain.id, d2 + 120_000);

  const parityState = {
    ...seed,
    connectedDomains: seed.connectedDomains
      .filter((d) => d.key === 'fitness_movement')
      .map((d) => ({
        ...d,
        linkedBlockIds: [],
        baseline: {
          ...d.baseline,
          status: 'measured' as const,
          currentScore: 7,
          targetScore: 9,
          lastAssessedDate: '2026-12-18',
          assessmentCount: 1,
        },
      })),
    roadmapGoals: [
      {
        id: 'rg_open',
        title: 'Run half marathon',
        domainId: 'domain_fitness_movement',
        horizon: '90d' as const,
        why: 'Stamina',
        status: 'active' as const,
        milestones: [],
      },
    ],
    timeBlocks: [
      {
        ...seed.timeBlocks[0],
        id: 'tb_done',
        title: 'Run',
        date: '2026-12-18',
        completed: true,
        status: 'completed' as const,
        linkedEntityType: 'domain' as const,
        linkedEntityId: 'domain_fitness_movement',
      },
      {
        ...seed.timeBlocks[0],
        id: 'tb_plan',
        title: 'Plan',
        date: '2026-12-21',
        completed: false,
        status: 'planned' as const,
        linkedEntityType: 'domain' as const,
        linkedEntityId: 'domain_fitness_movement',
      },
      {
        ...seed.timeBlocks[0],
        id: 'tb_skip',
        title: 'Skip',
        date: '2026-12-16',
        completed: true,
        status: 'skipped' as const,
        linkedEntityType: 'domain' as const,
        linkedEntityId: 'domain_fitness_movement',
      },
      {
        ...seed.timeBlocks[0],
        id: 'tb_cancel',
        title: 'Cancel',
        date: '2026-12-17',
        completed: true,
        status: 'cancelled' as typeof seed.timeBlocks[number]['status'],
        linkedEntityType: 'domain' as const,
        linkedEntityId: 'domain_fitness_movement',
      },
    ],
    wholeLifeProgress: prog,
  };

  const r = computeWholeLifeDomainReadiness(parityState, domain, refNow);
  assert.equal(r.baselineScoreAvg, 7);
  assert.equal(r.assessmentState, 'evidence_backed');
  assert.equal(r.knowledgePts, 13);
  assert.equal(r.exercisePts, 25);
  assert.equal(r.actionPts, 17);
  assert.equal(r.commitmentPts, 13);
  assert.equal(r.evidenceIndexPct, 68);
  assert.equal(r.creditedActionDays, 2);
  assert.equal(r.duplicateActionsFiltered, 1);
  assert.equal(r.completedBlocksCount, 1);
  assert.equal(r.plannedBlocksCount, 1);
  assert.equal(r.skippedBlocksCount, 1);
  assert.equal(r.cancelledBlocksCount, 1);
  assert.equal(r.plannedGoalsCount, 1);
  assert.equal(r.completedGoalsCount, 0);
});

test('sanitizeWholeLifeProgressState strips prototype keys, unknown ids, and out-of-range counts', () => {
  const crafted = JSON.parse(
    '{"activeDomainId":"not_a_real_domain","completedLessonIds":["wl_l_01a","wl_l_01a","evil_lesson"],"completedExerciseIds":["wl_e_01","fake_ex"],"practicalActionCounts":{"__proto__":77,"wl_physical_vitality":99999,"wl_sleep_recovery":-5,"evil_dom":12},"updatedAtMs":-25}'
  );
  const clean = sanitizeWholeLifeProgressState(crafted);
  assert.equal(clean.activeDomainId, WHOLE_LIFE_DOMAINS[0].id);
  assert.deepEqual(clean.completedLessonIds, ['wl_l_01a']);
  assert.deepEqual(clean.completedExerciseIds, ['wl_e_01']);
  assert.equal(clean.practicalActionCounts.wl_physical_vitality, 1000);
  assert.equal(clean.practicalActionCounts.wl_sleep_recovery, 0);
  assert.equal(clean.practicalActionCounts.evil_dom, undefined);
  assert.equal(Object.prototype.hasOwnProperty.call(clean.practicalActionCounts, '__proto__'), false);
  assert.equal(clean.updatedAtMs, 0);

  // Legacy snapshots without wholeLifeProgress preserve undefined cleanly
  const seed = createSeedState();
  const legacyJson = JSON.stringify({ nodes: seed.nodes, ev: seed.ev, coins: 10 });
  const legacyRes = sanitizeImportedSnapshot(legacyJson, seed);
  assert.equal(legacyRes.ok, true);
  if (legacyRes.ok) {
    assert.equal(legacyRes.state.wholeLifeProgress, undefined);
  }
});

test('searchCommandItems surfaces all 16 Whole-Life domains & active venture titles without financial balances', () => {
  const resultsAll16 = searchCommandItems(
    {
      query: 'whole-life domain',
      habits: [],
      timeBlocks: [],
      systems: [],
      learnedItems: [],
      books: [],
      journals: [],
      playbooks: LIFE_SKILL_PLAYBOOKS,
      ventures: [
        { id: 'v_secret', name: 'Micro SaaS Clipper', status: 'validating' },
      ],
    },
    30
  );
  const domainHits = resultsAll16.filter((r) => r.id.startsWith('wl-'));
  assert.equal(domainHits.length, 16);

  const ventureHits = searchCommandItems({
    query: 'Micro SaaS',
    habits: [],
    timeBlocks: [],
    systems: [],
    learnedItems: [],
    books: [],
    journals: [],
    playbooks: LIFE_SKILL_PLAYBOOKS,
    ventures: [{ id: 'v_secret', name: 'Micro SaaS Clipper', status: 'validating' }],
  });
  assert.equal(ventureHits[0]?.id, 'ven-v_secret');
  assert.equal(ventureHits[0]?.action.kind, 'route');
});

test('AI harness context & read tools strictly exclude Money ledger balances, transactions, and journals', () => {
  const seed = createSeedState();
  const mp = createDefaultMoneyPillarState();
  mp.accounts = [
    {
      id: 'acct_secret',
      name: 'VAULT_SECRET_BANK_ACCOUNT',
      scope: 'personal',
      kind: 'bank',
      currencyCode: 'BDT',
      openingBalanceMinor: 987654321,
      notes: 'PRIVATE_ACCOUNT_PIN_HINT',
      archived: false,
      createdAtMs: 1000,
      updatedAtMs: 1000,
    },
  ];
  mp.transactions = [
    {
      id: 'tx_secret',
      dateStr: '2026-12-20',
      scope: 'personal',
      direction: 'expense',
      status: 'paid',
      amountMinor: 7654321,
      currencyCode: 'BDT',
      accountId: 'acct_secret',
      toAccountId: null,
      ventureId: null,
      deliveryId: null,
      counterparty: 'SECRET_LANDLORD',
      category: 'Housing',
      note: 'CONFIDENTIAL_RENT_MEMO',
      isEssential: true,
      createdAtMs: 1000,
      updatedAtMs: 1000,
    },
  ];
  const guardedState = {
    ...seed,
    moneyPillar: mp,
    jr: [
      {
        id: 'jr_secret',
        d: '2026-12-20',
        m: 3,
        type: 'daily_reflection' as const,
        t: 'PRIVATE_JOURNAL_CONFESSION_9911',
        folder: 'active' as const,
        tags: [],
        linkedEntityLabels: [],
        timestamp: 1000,
      },
    ],
  };

  const brief = buildRoundTripBrief(guardedState, 'Plan my study week', 'planner', 'OPENSKY', '2026-12-20');
  const overview = JSON.stringify(executeReadOnlyMcpTool('inspect_today_overview', {}, guardedState, '2026-12-20'));
  const squad = JSON.stringify(
    runOfflineSquad({
      squadId: 'whole_life',
      state: guardedState,
      prompt: 'Plan my focus day',
      flightMode: 'OPENSKY',
      today: '2026-12-20',
      nowMs: 1_750_000_000_000,
    })
  );

  for (const blob of [brief, overview, squad]) {
    assert.equal(blob.includes('VAULT_SECRET_BANK_ACCOUNT'), false);
    assert.equal(blob.includes('987654321'), false);
    assert.equal(blob.includes('CONFIDENTIAL_RENT_MEMO'), false);
    assert.equal(blob.includes('7654321'), false);
    assert.equal(blob.includes('PRIVATE_JOURNAL_CONFESSION_9911'), false);
  }
});
