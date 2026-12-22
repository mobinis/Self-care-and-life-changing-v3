import assert from 'node:assert/strict';
import test from 'node:test';
import { createSeedState } from '../../data/seedState';
import {
  MONEY_BUSINESS_MODEL_PLAYBOOKS,
  MONEY_LESSONS,
  MONEY_PROGRAMMES,
  MONEY_TRACKS,
} from '../moneyCurriculumData';
import {
  attemptSetVentureStatus,
  buildMoneyOverviewSummary,
  computeAccountBalanceMinor,
  computeActiveWeeklyVentureHours,
  computeActualSavingsRatePercent,
  computeBudgetStatuses,
  computeEmergencyFundTargetMinor,
  computeForecast,
  computeLedgerSummariesByCurrency,
  computeRunwayMonths,
  computeUnitEconomics,
  convertDisplayOnlyWithUserRate,
  convertWonLeadToDelivery,
  createDefaultMoneyPillarState,
  createLinkedMoneyRoadmapGoal,
  deleteDeliveryPreservingLedger,
  deleteVenturePreservingLedger,
  evaluateMoneyExercise,
  formatMinor,
  logCommitmentAsTransaction,
  logDeliveryFeeToLedger,
  parseToMinorUnits,
  sanitizeMoneyPillarState,
  saveMoneyConceptToRecall,
  saveProgrammeRetro,
  scheduleMoneyTimeBlockInAppState,
  scoreOpportunity,
  toggleProgrammeMilestone,
} from '../moneyPillarEngine';
import { sanitizeImportedSnapshot } from '../stateSanitizer';

test('curriculum covers 7 tracks, 21 lessons, 10 playbooks, and configurable editing path', () => {
  assert.equal(MONEY_TRACKS.length, 7);
  assert.equal(MONEY_LESSONS.length, 21);
  assert.equal(MONEY_BUSINESS_MODEL_PLAYBOOKS.length, 10);
  const editingProg = MONEY_PROGRAMMES.find((p) => p.id === 'prog_editing_90d');
  assert.ok(editingProg);
  assert.equal(editingProg.isConfigurableStartingPath, true);
  assert.equal(editingProg.milestones.length, 9); // M0 - M8
  assert.equal(MONEY_PROGRAMMES.length, 4);
});

test('integer minor units prevent floating point drift across currencies including JPY 0 decimals', () => {
  assert.equal(parseToMinorUnits('1234.56', 'BDT'), 123456);
  assert.equal(parseToMinorUnits('-50.5', 'USD'), -5050);
  assert.equal(parseToMinorUnits('1500', 'JPY'), 1500);
  assert.equal(parseToMinorUnits('not-a-number', 'USD'), null);

  assert.equal(formatMinor(123456, 'BDT', false, true), '৳1,234.56 BDT');
  assert.equal(formatMinor(123456, 'USD', true, true), '$••• USD');
  assert.equal(formatMinor(1500, 'JPY', false, false), '¥1,500');
});

test('multi-currency non-blending, personal vs business isolation, settled vs expected, owner draws, cash vs net worth', () => {
  const base = createDefaultMoneyPillarState();
  const state = {
    ...base,
    accounts: [
      {
        id: 'acct_bdt',
        name: 'Bank BDT',
        scope: 'personal' as const,
        kind: 'bank' as const,
        currencyCode: 'BDT',
        openingBalanceMinor: 100_000,
        notes: '',
        archived: false,
        createdAtMs: 1,
        updatedAtMs: 1,
      },
      {
        id: 'acct_usd',
        name: 'Studio USD',
        scope: 'business' as const,
        kind: 'bank' as const,
        currencyCode: 'USD',
        openingBalanceMinor: 50_000,
        notes: '',
        archived: false,
        createdAtMs: 1,
        updatedAtMs: 1,
      },
      {
        id: 'acct_card',
        name: 'Personal Card',
        scope: 'personal' as const,
        kind: 'card' as const,
        currencyCode: 'BDT',
        openingBalanceMinor: -25_000,
        notes: '',
        archived: false,
        createdAtMs: 1,
        updatedAtMs: 1,
      },
    ],
    transactions: [
      {
        id: 'tx1',
        dateStr: '2026-12-10',
        scope: 'business' as const,
        direction: 'income' as const,
        status: 'received' as const,
        amountMinor: 20_000,
        currencyCode: 'USD',
        category: 'Retainer',
        accountId: 'acct_usd',
        toAccountId: null,
        ventureId: 'v1',
        deliveryId: null,
        counterparty: 'Acme',
        note: '',
        isEssential: false,
        createdAtMs: 1,
        updatedAtMs: 1,
      },
      {
        id: 'tx2',
        dateStr: '2026-12-12',
        scope: 'business' as const,
        direction: 'income' as const,
        status: 'invoiced' as const, // unpaid expected income must NOT inflate realized cash
        amountMinor: 40_000,
        currencyCode: 'USD',
        category: 'Milestone',
        accountId: 'acct_usd',
        toAccountId: null,
        ventureId: 'v1',
        deliveryId: null,
        counterparty: 'Beta',
        note: '',
        isEssential: false,
        createdAtMs: 1,
        updatedAtMs: 1,
      },
      {
        id: 'tx3',
        dateStr: '2026-12-13',
        scope: 'business' as const,
        direction: 'owner_draw' as const,
        status: 'paid' as const,
        amountMinor: 10_000,
        currencyCode: 'USD',
        category: 'Owner Draw',
        accountId: 'acct_usd',
        toAccountId: null,
        ventureId: 'v1',
        deliveryId: null,
        counterparty: 'Owner',
        note: '',
        isEssential: false,
        createdAtMs: 1,
        updatedAtMs: 1,
      },
      {
        id: 'tx4',
        dateStr: '2026-12-14',
        scope: 'personal' as const,
        direction: 'expense' as const,
        status: 'paid' as const,
        amountMinor: 30_000,
        currencyCode: 'BDT',
        category: 'Rent',
        accountId: 'acct_bdt',
        toAccountId: null,
        ventureId: null,
        deliveryId: null,
        counterparty: '',
        note: '',
        isEssential: true,
        createdAtMs: 1,
        updatedAtMs: 1,
      },
    ],
    budgetCaps: [
      {
        id: 'cap1',
        scope: 'personal' as const,
        category: 'Rent',
        currencyCode: 'BDT',
        monthlyCapMinor: 25_000,
        note: '',
      },
    ],
    optInFxRates: [
      {
        id: 'fx1',
        fromCurrency: 'USD',
        toCurrency: 'BDT',
        rate: 120,
        asOfDate: '2026-12-15',
        note: '',
      },
    ],
  };

  assert.equal(computeAccountBalanceMinor(state.accounts[0], state.transactions), 70_000);
  // Opening $500 + $200 received - $100 owner draw = $600 ($400 invoiced NOT added)
  assert.equal(computeAccountBalanceMinor(state.accounts[1], state.transactions), 60_000);

  const bizSummaries = computeLedgerSummariesByCurrency(state, 'business', '2026-12');
  const usdBiz = bizSummaries.find((s) => s.currencyCode === 'USD')!;
  assert.equal(usdBiz.receivedIncomeMinor, 20_000);
  assert.equal(usdBiz.expectedIncomeMinor, 40_000);
  assert.equal(usdBiz.ownerDrawMinor, 10_000);
  // Owner draw is excluded from operating profit!
  assert.equal(usdBiz.realizedNetProfitMinor, 20_000);
  assert.equal(usdBiz.liquidCashMinor, 60_000);

  const personalSummaries = computeLedgerSummariesByCurrency(state, 'personal', '2026-12');
  const bdtPersonal = personalSummaries.find((s) => s.currencyCode === 'BDT')!;
  // Liquid cash ignores card liability (70,000), while net worth subtracts 25,000 liability -> 45,000
  assert.equal(bdtPersonal.liquidCashMinor, 70_000);
  assert.equal(bdtPersonal.liabilitiesTotalMinor, 25_000);
  assert.equal(bdtPersonal.netWorthMinor, 45_000);

  const budgets = computeBudgetStatuses(state, '2026-12');
  assert.equal(budgets[0].overBudget, true);
  assert.equal(budgets[0].remainingMinor, -5_000);

  const conv = convertDisplayOnlyWithUserRate(60_000, 'USD', 'BDT', state.optInFxRates);
  assert.ok(conv);
  assert.equal(conv.convertedMinor, 7_200_000);
});

test('WIP limit allows broad Evaluating/Validating, blocks excess Active without reason, and preserves ledger on delete', () => {
  const mkVenture = (id: string, status: 'evaluating' | 'validating' | 'active', hrs: number) => ({
    id,
    name: `Venture ${id}`,
    modelKind: 'freelancing_services' as const,
    status,
    currencyCode: 'BDT',
    problemStatement: 'Test',
    targetAudience: '',
    distributionChannel: '',
    weeklyHoursBudget: hrs,
    monthlyBudgetMinor: 0,
    systemsAndSopNote: '',
    delegationNote: '',
    pauseOrOverrideReason: '',
    scorecard: {
      problemClarity: 4,
      demandEvidence: 3,
      skillFit: 4,
      timeFeasibility: 4,
      capitalRiskSafety: 5,
      marginPotential: 4,
      evidenceNote: '',
      biggestRisk: '',
      nextValidationTest: '',
      evaluatedDateStr: '2026-12-01',
    },
    linkedGoalId: null,
    linkedRoadmapGoalId: null,
    linkedSkillId: null,
    createdAtMs: 1,
    updatedAtMs: 1,
  });

  const base = createDefaultMoneyPillarState();
  const state = {
    ...base,
    maxActiveVentures: 2,
    ventures: [
      mkVenture('v1', 'active', 20),
      mkVenture('v2', 'active', 18),
      mkVenture('v3', 'validating', 5),
      mkVenture('v4', 'evaluating', 3),
    ],
    deliveries: [
      {
        id: 'd1',
        ventureId: 'v1',
        clientName: 'Client A',
        projectTitle: 'Edit Sprint',
        status: 'delivered' as const,
        agreedFeeMinor: 50_000,
        currencyCode: 'BDT',
        deadlineDateStr: '2026-12-25',
        deliverablesSummary: '',
        revisionNotes: '',
        leadId: null,
        linkedTimeBlockId: null,
        completedDateStr: '',
        createdAtMs: 1,
        updatedAtMs: 1,
      },
    ],
    transactions: [
      {
        id: 'tx_hist',
        dateStr: '2026-12-10',
        scope: 'business' as const,
        direction: 'income' as const,
        status: 'received' as const,
        amountMinor: 50_000,
        currencyCode: 'BDT',
        category: 'Client Delivery',
        accountId: null,
        toAccountId: null,
        ventureId: 'v1',
        deliveryId: 'd1',
        counterparty: 'Client A',
        note: 'Paid fee',
        isEssential: false,
        createdAtMs: 1,
        updatedAtMs: 1,
      },
    ],
  };

  assert.equal(computeActiveWeeklyVentureHours(state), 38);

  const blocked = attemptSetVentureStatus(state, 'v3', 'active');
  assert.equal(blocked.allowed, false);
  if (!blocked.allowed) {
    assert.equal(blocked.activeCount, 2);
  }

  const overridden = attemptSetVentureStatus(state, 'v3', 'active', 'Short 2-week paid overlap');
  assert.equal(overridden.allowed, true);

  const afterDelDelivery = deleteDeliveryPreservingLedger(state, 'd1');
  assert.equal(afterDelDelivery.deliveries.length, 0);
  assert.equal(afterDelDelivery.transactions.length, 1);
  assert.equal(afterDelDelivery.transactions[0].deliveryId, null);

  const afterDelVenture = deleteVenturePreservingLedger(state, 'v1');
  assert.equal(afterDelVenture.ventures.some((v) => v.id === 'v1'), false);
  assert.equal(afterDelVenture.transactions.length, 1);
  assert.equal(afterDelVenture.transactions[0].ventureId, null);
});

test('workflow conversions, unit economics, forecast, scorecard, exercises & programme retro behave deterministically', () => {
  const base = {
    ...createDefaultMoneyPillarState(),
    commitments: [
      {
        id: 'cm1',
        title: 'Home Internet',
        scope: 'personal' as const,
        direction: 'expense' as const,
        amountMinor: 120_000,
        currencyCode: 'BDT',
        cadenceDays: 30,
        nextDueDateStr: '2026-12-01',
        category: 'Bills',
        isEssential: true,
        active: true,
        ventureId: null,
        note: '',
        createdAtMs: 1,
      },
    ],
    leads: [
      {
        id: 'ld1',
        ventureId: 'v1',
        name: 'Creator Studio',
        channel: 'LinkedIn',
        stage: 'proposal_sent' as const,
        offerId: null,
        estimatedValueMinor: 250_000,
        currencyCode: 'BDT',
        nextFollowUpDateStr: '2026-12-20',
        lastContactDateStr: '2026-12-10',
        note: '',
        linkedContactId: null,
        createdAtMs: 1,
        updatedAtMs: 1,
      },
    ],
  };

  const afterCommit = logCommitmentAsTransaction(base, 'cm1', null, '2026-12-15', 1000);
  assert.equal(afterCommit.transactions.length, 1);
  assert.equal(afterCommit.commitments[0].nextDueDateStr, '2027-01-14');

  const leadConv = convertWonLeadToDelivery(afterCommit, 'ld1', null, '2026-12-15', 2000);
  assert.ok(leadConv.delivery);
  assert.equal(leadConv.updatedState.leads[0].stage, 'won');

  const billed = logDeliveryFeeToLedger(
    leadConv.updatedState,
    leadConv.delivery.id,
    'received',
    null,
    '2026-12-16',
    3000
  );
  assert.equal(billed.transaction?.amountMinor, 250_000);

  const ue = computeUnitEconomics({
    currencyCode: 'USD',
    priceMinor: 10_000,
    variableCostMinor: 2_000,
    monthlyFixedCostMinor: 16_000,
    monthlyMarketingSpendMinor: 8_000,
    newCustomersPerMonth: 4,
    avgCustomerLifespanMonths: 6,
  });
  assert.equal(ue.contributionMarginMinor, 8_000);
  assert.equal(ue.breakEvenUnits, 3);
  assert.equal(ue.cacMinor, 2_000);
  assert.equal(ue.ltvToCacRatio, 24);

  const fc = computeForecast({
    currencyCode: 'USD',
    startingCashMinor: 100_000,
    monthlyIncomeMinor: 50_000,
    monthlyExpenseMinor: 30_000,
    conservativeIncomeFactor: 0.6, // 30k - 30k = 0 net
    stretchIncomeFactor: 1.4, // 70k - 30k = +40k net
    horizonMonths: 6,
  });
  assert.equal(fc.length, 6);
  assert.equal(fc[5].conservativeCashMinor, 100_000);
  assert.equal(fc[5].baseCashMinor, 220_000);
  assert.equal(fc[5].stretchCashMinor, 340_000);

  const opp = scoreOpportunity({
    problemClarity: 5,
    demandEvidence: 2,
    skillFit: 5,
    timeFeasibility: 5,
    capitalRiskSafety: 5,
    marginPotential: 5,
    evidenceNote: '',
    biggestRisk: '',
    nextValidationTest: '',
    evaluatedDateStr: '',
  });
  // Unproven demand overrides high weighted score
  assert.equal(opp.tierLabel, 'Unvalidated');

  const exWrong = evaluateMoneyExercise(base, 'ml_awareness_01', { selectedOptionIndex: 0 }, '2026-12-15', 3999);
  assert.ok(exWrong);
  assert.equal(exWrong.attempt.passed, false);

  const exRes = evaluateMoneyExercise(base, 'ml_awareness_01', { selectedOptionIndex: 1 }, '2026-12-15', 4000);
  assert.ok(exRes);
  assert.equal(exRes.attempt.passed, true);
  assert.equal(exRes.competencyAdvanced, true);

  const msState = toggleProgrammeMilestone(exRes.updatedState, 'prog_editing_90d', 'm0', 'Logged 12h/wk limit', '2026-12-15', 5000);
  assert.equal(msState.programmeProgress.prog_editing_90d.completedMilestoneIds.includes('m0'), true);

  const retroState = saveProgrammeRetro(msState, 'prog_editing_90d', 0, 0, 'BDT', 'Need stronger hooks in outreach', 'Refine 3 samples before pitching again');
  assert.equal(retroState.programmeProgress.prog_editing_90d.retroClientsWon, 0);
  assert.equal(retroState.competencyStages.cmp_distribution_habits, 5);
});

test('runway, emergency target, savings rate, cross-hub links & sanitizer guard edge cases', () => {
  const sa = {
    ...createDefaultMoneyPillarState().selfAssessment,
    monthlyEssentialExpenseMinor: 25_000,
    emergencyRunwayTargetMonths: 6,
  };
  assert.equal(computeEmergencyFundTargetMinor(sa), 150_000);
  assert.equal(computeRunwayMonths(75_000, 25_000), 3);
  assert.equal(computeRunwayMonths(75_000, 0), null);
  assert.equal(
    computeActualSavingsRatePercent({
      currencyCode: 'BDT',
      scopeFilter: null,
      receivedIncomeMinor: 100_000,
      expectedIncomeMinor: 0,
      paidExpenseMinor: 70_000,
      committedExpenseMinor: 0,
      ownerDrawMinor: 0,
      ownerContributionMinor: 0,
      realizedNetProfitMinor: 30_000,
      liquidCashMinor: 0,
      assetsTotalMinor: 0,
      liabilitiesTotalMinor: 0,
      netWorthMinor: 0,
    }),
    30
  );

  const seed = createSeedState();
  const tbRes = scheduleMoneyTimeBlockInAppState(seed, 'Editing M2 Outreach', 45, 'pm_edit_m2', '2026-12-20');
  assert.equal(tbRes.updatedAppState.timeBlocks[0].linkedEntityType, 'money_pillar');

  const rmRes = createLinkedMoneyRoadmapGoal(tbRes.updatedAppState, 'Save 3mo Runway', 'Resilience');
  assert.equal(rmRes.updatedAppState.roadmapGoals[0].domainId, 'domain_money_resilience');

  const recallRes = saveMoneyConceptToRecall(rmRes.updatedAppState, 'ml_awareness_01', '2026-12-20');
  assert.ok(recallRes.item);
  const overview = buildMoneyOverviewSummary(recallRes.updatedAppState, '2026-12-20');
  assert.equal(overview.totalLessonsCount, 21);

  // Adversarial sanitizer test: prototype pollution + NaN values + legacy snapshot without moneyPillar
  const polluted = JSON.stringify({
    ...seed,
    moneyPillar: {
      __proto__: { polluted: true },
      primaryCurrencyCode: 'invalid_currency',
      maxActiveVentures: 99,
      selfAssessment: { monthlyEssentialExpenseMinor: Number.NaN },
    },
  });
  const snap = sanitizeImportedSnapshot(polluted, seed);
  assert.equal(snap.ok, true);
  if (snap.ok) {
    assert.equal(snap.state.moneyPillar?.primaryCurrencyCode, 'BDT');
    assert.equal(snap.state.moneyPillar?.maxActiveVentures, 5);
    assert.equal(snap.state.moneyPillar?.selfAssessment.monthlyEssentialExpenseMinor, 0);
    assert.equal(({} as Record<string, unknown>).polluted, undefined);
  }

  const legacySnap = sanitizeImportedSnapshot(JSON.stringify({ ...seed, moneyPillar: undefined }), seed);
  assert.equal(legacySnap.ok, true);
  if (legacySnap.ok) {
    assert.equal(legacySnap.state.moneyPillar, undefined);
  }

  assert.ok(sanitizeMoneyPillarState(null).accounts.length === 0);
});

test('personal runway and savings rate strictly exclude business cash, un-evidenced opportunities stay self-rated, and pathway defaults neutral', () => {
  const fresh = createDefaultMoneyPillarState();
  assert.equal(fresh.activePathwayId, '');
  assert.equal(sanitizeMoneyPillarState(fresh).activePathwayId, '');
  assert.equal(sanitizeMoneyPillarState({ activePathwayId: 'prog_editing_90d' }).activePathwayId, 'prog_editing_90d');

  const selfRated = scoreOpportunity({
    problemClarity: 5,
    demandEvidence: 5,
    skillFit: 5,
    timeFeasibility: 5,
    capitalRiskSafety: 5,
    marginPotential: 5,
    evidenceNote: '',
    biggestRisk: '',
    nextValidationTest: '',
    evaluatedDateStr: '',
  });
  assert.equal(selfRated.tierLabel, 'Unvalidated / Self-Rated');

  const evidenced = scoreOpportunity({
    problemClarity: 4,
    demandEvidence: 5,
    skillFit: 4,
    timeFeasibility: 4,
    capitalRiskSafety: 5,
    marginPotential: 4,
    evidenceNote: '3 paid discovery calls and 2 repeat client orders.',
    biggestRisk: '',
    nextValidationTest: '',
    evaluatedDateStr: '',
  });
  assert.equal(evidenced.tierLabel, 'Strong Candidate');

  const seed = createSeedState();
  const isolatedOverview = buildMoneyOverviewSummary(
    {
      ...seed,
      moneyPillar: {
        ...fresh,
        primaryCurrencyCode: 'BDT',
        selfAssessment: { ...fresh.selfAssessment, monthlyEssentialExpenseMinor: 100_000 },
        accounts: [
          {
            id: 'p_bank',
            name: 'Personal',
            scope: 'personal',
            kind: 'bank',
            currencyCode: 'BDT',
            openingBalanceMinor: 200_000,
            notes: '',
            archived: false,
            createdAtMs: 1,
            updatedAtMs: 1,
          },
          {
            id: 'b_bank',
            name: 'Business',
            scope: 'business',
            kind: 'bank',
            currencyCode: 'BDT',
            openingBalanceMinor: 1_000_000,
            notes: '',
            archived: false,
            createdAtMs: 1,
            updatedAtMs: 1,
          },
        ],
        transactions: [
          {
            id: 'p_inc',
            dateStr: '2026-12-01',
            scope: 'personal',
            direction: 'income',
            status: 'received',
            amountMinor: 100_000,
            currencyCode: 'BDT',
            category: 'Salary',
            accountId: 'p_bank',
            toAccountId: null,
            ventureId: null,
            deliveryId: null,
            counterparty: '',
            note: '',
            isEssential: false,
            createdAtMs: 1,
            updatedAtMs: 1,
          },
          {
            id: 'p_exp',
            dateStr: '2026-12-02',
            scope: 'personal',
            direction: 'expense',
            status: 'paid',
            amountMinor: 80_000,
            currencyCode: 'BDT',
            category: 'Rent',
            accountId: 'p_bank',
            toAccountId: null,
            ventureId: null,
            deliveryId: null,
            counterparty: '',
            note: '',
            isEssential: true,
            createdAtMs: 1,
            updatedAtMs: 1,
          },
          {
            id: 'b_inc',
            dateStr: '2026-12-03',
            scope: 'business',
            direction: 'income',
            status: 'received',
            amountMinor: 900_000,
            currencyCode: 'BDT',
            category: 'Client',
            accountId: 'b_bank',
            toAccountId: null,
            ventureId: null,
            deliveryId: null,
            counterparty: '',
            note: '',
            isEssential: false,
            createdAtMs: 1,
            updatedAtMs: 1,
          },
        ],
      },
    },
    '2026-12-15'
  );

  assert.equal(isolatedOverview.personalPrimaryCashMinor, 220_000);
  assert.equal(isolatedOverview.businessPrimaryCashMinor, 1_900_000);
  assert.ok(Math.abs((isolatedOverview.runwayMonthsEstimate ?? 0) - 2.2) < 0.01);
  assert.ok(Math.abs((isolatedOverview.actualSavingsRatePercent ?? 0) - 20) < 0.01);
  assert.equal(isolatedOverview.hasSelectedProgramme, false);
  assert.equal(isolatedOverview.activeProgrammeTitle, 'No pathway selected');
});

