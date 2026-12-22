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

  const afterAction = incrementWholeLifePracticalAction(rightRes.nextProgress, domain.id, 4000);
  assert.equal(afterAction.practicalActionCounts[domain.id], 1);

  const baseReadiness = computeWholeLifeDomainReadiness(seed, domain);
  const boostedReadiness = computeWholeLifeDomainReadiness(
    { ...seed, wholeLifeProgress: afterAction },
    domain
  );
  assert.ok(boostedReadiness.readinessPct > baseReadiness.readinessPct);

  const portfolio = computeWholeLifePortfolioSummary({ ...seed, wholeLifeProgress: afterAction });
  assert.equal(portfolio.domains.length, 16);
  assert.equal(portfolio.totalLessonsCount, 32);
  assert.equal(portfolio.completedLessonsCount, 1);
  assert.equal(portfolio.masteredExercisesCount, 1);
  assert.ok(portfolio.strongestDomain);
  assert.ok(portfolio.bottleneckDomain);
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
