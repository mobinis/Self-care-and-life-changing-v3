import assert from 'node:assert/strict';
import test from 'node:test';
import {
  MONEY_LEARN_SECONDARY_TABS,
  MONEY_LEDGER_SUBSECTIONS,
  MONEY_PRIMARY_SECTIONS,
  MONEY_VENTURES_SECONDARY_TABS,
  getMoneyPrimarySectionForTabRestore,
  getMoneySecondaryHeaderLabel,
  getMoneySecondaryTabs,
  normalizeMoneyActiveTab,
  resolveMoneyPrimarySection,
} from '../../components/money/moneyNavigation';
import {
  buildMoneyOverviewSummary,
  computeLedgerSummariesByCurrency,
  createDefaultMoneyPillarState,
  evaluateOpportunityValidation,
  formatMinor,
  sanitizeMoneyPillarState,
} from '../moneyPillarEngine';
import { createSeedState } from '../../data/seedState';

test('Money navigation defines 4 clear primary destinations with distinct roles', () => {
  assert.deepEqual(
    MONEY_PRIMARY_SECTIONS.map((s) => s.id),
    ['overview', 'ledger', 'ventures', 'learn']
  );
  assert.deepEqual(
    MONEY_PRIMARY_SECTIONS.map((s) => s.label),
    ['Overview', 'Ledger', 'Ventures', 'Learn & Tools']
  );
  assert.equal(new Set(MONEY_PRIMARY_SECTIONS.map((s) => s.id)).size, 4);
});

test('Secondary navigation keeps Ventures vs Models, Lessons vs Programmes vs Tools, and Ledger subsections distinct', () => {
  assert.deepEqual(
    MONEY_VENTURES_SECONDARY_TABS.map((t) => t.id),
    ['ventures', 'models']
  );
  assert.deepEqual(
    MONEY_LEARN_SECONDARY_TABS.map((t) => t.id),
    ['learn', 'programs', 'tools']
  );
  assert.deepEqual(
    MONEY_LEDGER_SUBSECTIONS.map((s) => s.id),
    ['transactions', 'accounts', 'budgets', 'commitments']
  );
  assert.equal(getMoneySecondaryTabs('overview').length, 0);
  assert.equal(getMoneySecondaryTabs('ledger').length, 0);
  assert.equal(getMoneySecondaryTabs('ventures').length, 2);
  assert.equal(getMoneySecondaryTabs('learn').length, 3);
  assert.equal(
    getMoneySecondaryHeaderLabel('learn'),
    'Education & Planning (separate from ledger)'
  );
});

test('Navigation state restores every persisted activeTab and falls back safely', () => {
  const cases: Array<[string | undefined, string, string]> = [
    ['overview', 'overview', 'overview'],
    ['ledger', 'ledger', 'ledger'],
    ['ventures', 'ventures', 'ventures'],
    ['models', 'models', 'ventures'],
    ['learn', 'learn', 'learn'],
    ['programs', 'programs', 'learn'],
    ['tools', 'tools', 'learn'],
    ['unknown_tab', 'overview', 'overview'],
    [undefined, 'overview', 'overview'],
  ];

  for (const [input, expectedTab, expectedSection] of cases) {
    assert.equal(normalizeMoneyActiveTab(input), expectedTab);
    assert.equal(resolveMoneyPrimarySection(input), expectedSection);
    assert.deepEqual(getMoneyPrimarySectionForTabRestore(input), {
      activeTab: expectedTab,
      primarySection: expectedSection,
    });
  }
});

test('Personal/Business isolation, multi-currency non-blending, privacy mask, and evidence integrity hold', () => {
  const base = createSeedState();
  const mp = createDefaultMoneyPillarState();
  const nextMp = sanitizeMoneyPillarState({
    ...mp,
    primaryCurrencyCode: 'BDT',
    privacyMasked: true,
    activeTab: 'models',
    accounts: [
      {
        id: 'a_pers',
        name: 'Personal Bank',
        scope: 'personal',
        kind: 'bank',
        currencyCode: 'BDT',
        openingBalanceMinor: 500_000,
        notes: '',
        archived: false,
        createdAtMs: 1,
        updatedAtMs: 1,
      },
      {
        id: 'a_biz',
        name: 'Business USD',
        scope: 'business',
        kind: 'bank',
        currencyCode: 'USD',
        openingBalanceMinor: 200_000,
        notes: '',
        archived: false,
        createdAtMs: 1,
        updatedAtMs: 1,
      },
      {
        id: 'a_biz_bdt',
        name: 'Business BDT',
        scope: 'business',
        kind: 'bank',
        currencyCode: 'BDT',
        openingBalanceMinor: 900_000,
        notes: '',
        archived: false,
        createdAtMs: 1,
        updatedAtMs: 1,
      },
    ],
    transactions: [
      {
        id: 't_p',
        dateStr: '2026-12-10',
        scope: 'personal',
        direction: 'income',
        status: 'received',
        amountMinor: 100_000,
        currencyCode: 'BDT',
        category: 'Salary',
        accountId: 'a_pers',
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
    selfAssessment: {
      ...mp.selfAssessment,
      currencyCode: 'BDT',
      monthlyEssentialExpenseMinor: 100_000,
    },
    ventures: [
      {
        id: 'v_1',
        name: 'Editing Service',
        modelKind: 'freelancing_services',
        status: 'evaluating',
        currencyCode: 'USD',
        problemStatement: 'Creators need reliable short-form cuts',
        targetAudience: 'Founders',
        distributionChannel: 'DM',
        weeklyHoursBudget: 5,
        monthlyBudgetMinor: 0,
        pauseOrOverrideReason: '',
        linkedGoalId: null,
        linkedRoadmapGoalId: null,
        linkedSkillId: null,
        systemsAndSopNote: '',
        delegationNote: '',
        scorecard: {
          problemClarity: 5,
          demandEvidence: 5,
          skillFit: 5,
          timeFeasibility: 5,
          capitalRiskSafety: 5,
          marginPotential: 5,
          evidenceNote: 'Looks great to me',
          biggestRisk: '',
          nextValidationTest: '',
          evaluatedDateStr: '2026-12-10',
        },
        createdAtMs: 1,
        updatedAtMs: 1,
      },
    ],
  });

  // Navigation persisted accurately
  assert.equal(nextMp.activeTab, 'models');
  assert.equal(resolveMoneyPrimarySection(nextMp.activeTab), 'ventures');

  // Privacy mask hides numeric values
  assert.equal(formatMinor(500_000, 'BDT', true, true), '৳••• BDT');
  assert.equal(formatMinor(200_000, 'USD', true, true), '$••• USD');

  // Personal runway strictly excludes business BDT cash (600,000 / 100,000 = 6.0 mo, NOT 15.0 mo)
  const overview = buildMoneyOverviewSummary({ ...base, moneyPillar: nextMp }, '2026-12-22');
  assert.equal(overview.personalPrimaryCashMinor, 600_000);
  assert.equal(overview.businessPrimaryCashMinor, 900_000);
  assert.equal(overview.runwayMonthsEstimate, 6);

  // Currencies stay strictly unblended
  const bdtSums = computeLedgerSummariesByCurrency(nextMp, 'business', '2026-12');
  assert.equal(bdtSums.find((s) => s.currencyCode === 'BDT')?.liquidCashMinor, 900_000);
  assert.equal(bdtSums.find((s) => s.currencyCode === 'USD')?.liquidCashMinor, 200_000);

  // High self-rated score + legacy note + problem statement stays at hypothesis (never observed demand)
  const validation = evaluateOpportunityValidation(
    nextMp.ventures[0],
    nextMp.opportunityEvidence ?? [],
    nextMp.transactions,
    nextMp.leads,
    nextMp.deliveries,
    '2026-12-22'
  );
  assert.equal(validation.selfRatedScore, 100);
  assert.equal(validation.stage, 'hypothesis');
});
