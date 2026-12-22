import type {
  AppState,
  LearnedItem,
  MoneyAccount,
  MoneyBudgetCap,
  MoneyClientDelivery,
  MoneyCurrencySpec,
  MoneyExerciseAttempt,
  MoneyFinanceScope,
  MoneyForecastInputs,
  MoneyFxReferenceRate,
  MoneyOpportunityScorecard,
  MoneyPillarState,
  MoneyProgrammeProgress,
  MoneySelfAssessment,
  MoneyTabId,
  MoneyTransaction,
  MoneyTxStatus,
  MoneyUnitEconomicsInputs,
  MoneyVenture,
  MoneyVentureStatus,
  RoadmapGoal,
  TimeBlockTask,
} from '../types';
import {
  MONEY_LESSONS,
  MONEY_PROGRAMMES,
  MONEY_TRACKS,
  SUPPORTED_CURRENCIES,
} from './moneyCurriculumData';
import { stripDangerousKeys } from './stateSanitizer';

export const VALID_MONEY_TABS = new Set<MoneyTabId>([
  'overview',
  'ledger',
  'learn',
  'models',
  'programs',
  'ventures',
  'tools',
]);

const MAX_SAFE_MINOR = 9_000_000_000_000_000;

function clampSafeInt(n: number, min = -MAX_SAFE_MINOR, max = MAX_SAFE_MINOR): number {
  if (!Number.isFinite(n)) return 0;
  const rounded = Math.trunc(n);
  return Math.max(min, Math.min(max, rounded));
}

function safeAdd(a: number, b: number): number {
  return clampSafeInt(clampSafeInt(a) + clampSafeInt(b));
}

function safeMul(a: number, b: number): number {
  const ca = clampSafeInt(a);
  const cb = clampSafeInt(b);
  if (ca === 0 || cb === 0) return 0;
  return clampSafeInt(ca * cb);
}

function addDaysIso(dateStr: string, days: number): string {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dateStr.trim());
  const base = m
    ? new Date(Date.UTC(Number(m[1]), Number(m[2]) - 1, Number(m[3])))
    : new Date();
  base.setUTCDate(base.getUTCDate() + Math.trunc(days));
  return base.toISOString().slice(0, 10);
}

function todayIso(): string {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function nextMoneyId(prefix: string, nowMs = Date.now(), nonce = Math.floor(Math.random() * 10000)): string {
  return `${prefix}_${nowMs}_${nonce}`;
}

// ============================================================================
// Currency Formatting & Integer Minor Unit Parsing
// ============================================================================

const CURRENCY_BY_CODE = new Map<string, MoneyCurrencySpec>(
  SUPPORTED_CURRENCIES.map((c) => [c.code, c])
);

export function normalizeCurrencyCode(raw?: string | null): string {
  const cleaned = (raw ?? '').trim().toUpperCase();
  return /^[A-Z]{3}$/.test(cleaned) ? cleaned : 'BDT';
}

export function getCurrencySpec(code?: string | null): MoneyCurrencySpec {
  const norm = normalizeCurrencyCode(code);
  return CURRENCY_BY_CODE.get(norm) ?? { code: norm, symbol: `${norm} `, label: norm, minorDigits: 2 };
}

export function getMinorFactor(code?: string | null): number {
  const digits = Math.max(0, Math.min(4, getCurrencySpec(code).minorDigits));
  return Math.pow(10, digits);
}

export function parseToMinorUnits(raw: string, currencyCode: string): number | null {
  if (typeof raw !== 'string') return null;
  const cleaned = raw
    .trim()
    .replace(/,/g, '')
    .replace(/\s+/g, '')
    .replace(/[৳$€£₹¥]/g, '');
  if (!cleaned) return null;
  const isNeg = cleaned.startsWith('-');
  const unsigned = isNeg || cleaned.startsWith('+') ? cleaned.slice(1) : cleaned;
  if (!unsigned) return null;
  const parts = unsigned.split('.');
  if (parts.length > 2) return null;
  const wholeStr = parts[0] === '' ? '0' : parts[0];
  const fracStr = parts[1] ?? '';
  if (!/^\d+$/.test(wholeStr) || (fracStr !== '' && !/^\d+$/.test(fracStr))) return null;

  const spec = getCurrencySpec(currencyCode);
  const digits = Math.max(0, Math.min(4, spec.minorDigits));
  const factor = getMinorFactor(currencyCode);
  const whole = Number(wholeStr);
  if (!Number.isSafeInteger(whole) || whole > Math.floor(MAX_SAFE_MINOR / factor)) return null;

  const paddedFrac = digits === 0 ? '0' : fracStr.slice(0, digits).padEnd(digits, '0');
  const frac = Number(paddedFrac);
  const magnitude = whole * factor + frac;
  if (!Number.isSafeInteger(magnitude)) return null;
  return isNeg ? -magnitude : magnitude;
}

export function formatMinor(
  amountMinor: number,
  currencyCode: string,
  masked = false,
  showCode = false
): string {
  const spec = getCurrencySpec(currencyCode);
  if (masked) {
    return `${spec.symbol}•••${showCode ? ` ${spec.code}` : ''}`;
  }
  const safe = clampSafeInt(amountMinor);
  const isNeg = safe < 0;
  const absVal = Math.abs(safe);
  const factor = getMinorFactor(spec.code);
  const whole = Math.floor(absVal / factor);
  const frac = absVal % factor;
  const wholeFormatted = whole.toLocaleString('en-US');
  const fracPart =
    spec.minorDigits > 0 && frac !== 0
      ? `.${String(frac).padStart(spec.minorDigits, '0')}`
      : '';
  return `${isNeg ? '-' : ''}${spec.symbol}${wholeFormatted}${fracPart}${showCode ? ` ${spec.code}` : ''}`;
}

export function isTxStatusSettled(status: MoneyTxStatus): boolean {
  return status === 'received' || status === 'paid';
}

export function ventureCountsTowardWip(status: MoneyVentureStatus): boolean {
  return status === 'active';
}

// ============================================================================
// Default & Safe Sanitization (preserves legacy JSON + prevents prototype pollution)
// ============================================================================

export function createDefaultMoneyPillarState(): MoneyPillarState {
  return {
    activeTab: 'overview',
    primaryCurrencyCode: 'BDT',
    maxActiveVentures: 2,
    activePathwayId: '',
    privacyMasked: false,
    accounts: [],
    transactions: [],
    commitments: [],
    budgetCaps: [],
    optInFxRates: [],
    ventures: [],
    offers: [],
    leads: [],
    deliveries: [],
    portfolioItems: [],
    contentItems: [],
    milestones: [],
    selfAssessment: {
      awarenessLevel: 2,
      budgetingConfidence: 2,
      earningClarity: 2,
      riskAwareness: 3,
      emergencyRunwayTargetMonths: 6,
      targetSavingsRatePercent: 20,
      monthlyEssentialExpenseMinor: 0,
      currencyCode: 'BDT',
      moneyMindsetNote: '',
      checkedBiases: [],
      updatedDateStr: '',
    },
    lessonProgress: {},
    exerciseAttempts: [],
    competencyStages: {},
    programmeProgress: {},
    forecastInputs: {
      currencyCode: 'BDT',
      startingCashMinor: 0,
      monthlyIncomeMinor: 0,
      monthlyExpenseMinor: 0,
      conservativeIncomeFactor: 0.75,
      stretchIncomeFactor: 1.25,
      horizonMonths: 12,
    },
    unitEconomicsInputs: {
      currencyCode: 'BDT',
      priceMinor: 0,
      variableCostMinor: 0,
      monthlyFixedCostMinor: 0,
      monthlyMarketingSpendMinor: 0,
      newCustomersPerMonth: 0,
      avgCustomerLifespanMonths: 1,
    },
    selectedTrackId: 'trk_awareness',
    selectedLessonId: 'ml_awareness_01',
    selectedVentureId: null,
    lastUpdatedMs: 0,
  };
}

export function sanitizeMoneyPillarState(raw?: Partial<MoneyPillarState> | null): MoneyPillarState {
  const def = createDefaultMoneyPillarState();
  if (!raw || typeof raw !== 'object') return def;
  const clean = stripDangerousKeys(raw) as Partial<MoneyPillarState>;

  const trackIds = new Set(MONEY_TRACKS.map((t) => t.id));
  const lessonIds = new Set(MONEY_LESSONS.map((l) => l.id));
  const progIds = new Set(MONEY_PROGRAMMES.map((p) => p.id));

  const primaryCurrencyCode = normalizeCurrencyCode(clean.primaryCurrencyCode);
  const activeTab: MoneyTabId = VALID_MONEY_TABS.has(clean.activeTab as MoneyTabId)
    ? (clean.activeTab as MoneyTabId)
    : 'overview';
  const maxActiveVentures = Math.max(1, Math.min(5, Math.round(Number(clean.maxActiveVentures) || 2)));
  const activePathwayId =
    typeof clean.activePathwayId === 'string' && progIds.has(clean.activePathwayId)
      ? clean.activePathwayId
      : '';
  const selectedTrackId =
    typeof clean.selectedTrackId === 'string' && trackIds.has(clean.selectedTrackId)
      ? clean.selectedTrackId
      : 'trk_awareness';
  const firstTrackLesson = MONEY_LESSONS.find((l) => l.trackId === selectedTrackId)?.id ?? 'ml_awareness_01';
  const selectedLessonId =
    typeof clean.selectedLessonId === 'string' && lessonIds.has(clean.selectedLessonId)
      ? clean.selectedLessonId
      : firstTrackLesson;

  const accounts = Array.isArray(clean.accounts)
    ? clean.accounts.filter((a): a is MoneyAccount => !!a && typeof a === 'object' && typeof a.id === 'string').map((a) => ({
        ...a,
        currencyCode: normalizeCurrencyCode(a.currencyCode),
        openingBalanceMinor: clampSafeInt(Number(a.openingBalanceMinor) || 0),
        archived: Boolean(a.archived),
      }))
    : [];

  const transactions = Array.isArray(clean.transactions)
    ? clean.transactions.filter((t): t is MoneyTransaction => !!t && typeof t === 'object' && typeof t.id === 'string').map((t) => ({
        ...t,
        currencyCode: normalizeCurrencyCode(t.currencyCode),
        amountMinor: clampSafeInt(Number(t.amountMinor) || 0, 0, MAX_SAFE_MINOR),
      }))
    : [];

  const ventures = Array.isArray(clean.ventures)
    ? clean.ventures.filter((v): v is MoneyVenture => !!v && typeof v === 'object' && typeof v.id === 'string').map((v) => ({
        ...v,
        currencyCode: normalizeCurrencyCode(v.currencyCode),
        weeklyHoursBudget: Math.max(1, Math.min(80, Math.round(Number(v.weeklyHoursBudget) || 5))),
        monthlyBudgetMinor: clampSafeInt(Number(v.monthlyBudgetMinor) || 0, 0, MAX_SAFE_MINOR),
        scorecard: {
          problemClarity: Math.max(1, Math.min(5, Math.round(Number(v.scorecard?.problemClarity) || 3))),
          demandEvidence: Math.max(1, Math.min(5, Math.round(Number(v.scorecard?.demandEvidence) || 2))),
          skillFit: Math.max(1, Math.min(5, Math.round(Number(v.scorecard?.skillFit) || 3))),
          timeFeasibility: Math.max(1, Math.min(5, Math.round(Number(v.scorecard?.timeFeasibility) || 3))),
          capitalRiskSafety: Math.max(1, Math.min(5, Math.round(Number(v.scorecard?.capitalRiskSafety) || 3))),
          marginPotential: Math.max(1, Math.min(5, Math.round(Number(v.scorecard?.marginPotential) || 3))),
          evidenceNote: typeof v.scorecard?.evidenceNote === 'string' ? v.scorecard.evidenceNote : '',
          biggestRisk: typeof v.scorecard?.biggestRisk === 'string' ? v.scorecard.biggestRisk : '',
          nextValidationTest: typeof v.scorecard?.nextValidationTest === 'string' ? v.scorecard.nextValidationTest : '',
          evaluatedDateStr: typeof v.scorecard?.evaluatedDateStr === 'string' ? v.scorecard.evaluatedDateStr : '',
        },
      }))
    : [];

  const selectedVentureId =
    typeof clean.selectedVentureId === 'string' && ventures.some((v) => v.id === clean.selectedVentureId)
      ? clean.selectedVentureId
      : ventures[0]?.id ?? null;

  const sa = clean.selfAssessment ?? def.selfAssessment;
  const selfAssessment: MoneySelfAssessment = {
    awarenessLevel: Math.max(1, Math.min(5, Math.round(Number(sa.awarenessLevel) || 2))),
    budgetingConfidence: Math.max(1, Math.min(5, Math.round(Number(sa.budgetingConfidence) || 2))),
    earningClarity: Math.max(1, Math.min(5, Math.round(Number(sa.earningClarity) || 2))),
    riskAwareness: Math.max(1, Math.min(5, Math.round(Number(sa.riskAwareness) || 3))),
    emergencyRunwayTargetMonths: Math.max(1, Math.min(36, Math.round(Number(sa.emergencyRunwayTargetMonths) || 6))),
    targetSavingsRatePercent: Math.max(0, Math.min(90, Math.round(Number(sa.targetSavingsRatePercent) || 20))),
    monthlyEssentialExpenseMinor: clampSafeInt(Number(sa.monthlyEssentialExpenseMinor) || 0, 0, MAX_SAFE_MINOR),
    currencyCode: normalizeCurrencyCode(sa.currencyCode),
    moneyMindsetNote: typeof sa.moneyMindsetNote === 'string' ? sa.moneyMindsetNote.slice(0, 600) : '',
    checkedBiases: Array.isArray(sa.checkedBiases) ? sa.checkedBiases.filter((x): x is string => typeof x === 'string') : [],
    updatedDateStr: typeof sa.updatedDateStr === 'string' ? sa.updatedDateStr : '',
  };

  const fc = clean.forecastInputs ?? def.forecastInputs;
  const forecastInputs: MoneyForecastInputs = {
    currencyCode: normalizeCurrencyCode(fc.currencyCode),
    startingCashMinor: clampSafeInt(Number(fc.startingCashMinor) || 0),
    monthlyIncomeMinor: clampSafeInt(Number(fc.monthlyIncomeMinor) || 0, 0, MAX_SAFE_MINOR),
    monthlyExpenseMinor: clampSafeInt(Number(fc.monthlyExpenseMinor) || 0, 0, MAX_SAFE_MINOR),
    conservativeIncomeFactor:
      Number.isFinite(fc.conservativeIncomeFactor) && fc.conservativeIncomeFactor >= 0
        ? Math.min(2, fc.conservativeIncomeFactor)
        : 0.75,
    stretchIncomeFactor:
      Number.isFinite(fc.stretchIncomeFactor) && fc.stretchIncomeFactor >= 0.5
        ? Math.min(3, fc.stretchIncomeFactor)
        : 1.25,
    horizonMonths: Math.max(1, Math.min(36, Math.round(Number(fc.horizonMonths) || 12))),
  };

  const ue = clean.unitEconomicsInputs ?? def.unitEconomicsInputs;
  const unitEconomicsInputs: MoneyUnitEconomicsInputs = {
    currencyCode: normalizeCurrencyCode(ue.currencyCode),
    priceMinor: clampSafeInt(Number(ue.priceMinor) || 0, 0, MAX_SAFE_MINOR),
    variableCostMinor: clampSafeInt(Number(ue.variableCostMinor) || 0, 0, MAX_SAFE_MINOR),
    monthlyFixedCostMinor: clampSafeInt(Number(ue.monthlyFixedCostMinor) || 0, 0, MAX_SAFE_MINOR),
    monthlyMarketingSpendMinor: clampSafeInt(Number(ue.monthlyMarketingSpendMinor) || 0, 0, MAX_SAFE_MINOR),
    newCustomersPerMonth: Math.max(0, clampSafeInt(Number(ue.newCustomersPerMonth) || 0, 0, 1_000_000)),
    avgCustomerLifespanMonths: Math.max(1, clampSafeInt(Number(ue.avgCustomerLifespanMonths) || 1, 1, 1200)),
  };

  return {
    activeTab,
    primaryCurrencyCode,
    maxActiveVentures,
    activePathwayId,
    privacyMasked: Boolean(clean.privacyMasked),
    accounts,
    transactions,
    commitments: Array.isArray(clean.commitments) ? clean.commitments.filter((c) => !!c && typeof c === 'object') : [],
    budgetCaps: Array.isArray(clean.budgetCaps) ? clean.budgetCaps.filter((b) => !!b && typeof b === 'object') : [],
    optInFxRates: Array.isArray(clean.optInFxRates) ? clean.optInFxRates.filter((r) => !!r && typeof r === 'object') : [],
    ventures,
    offers: Array.isArray(clean.offers) ? clean.offers.filter((o) => !!o && typeof o === 'object') : [],
    leads: Array.isArray(clean.leads) ? clean.leads.filter((l) => !!l && typeof l === 'object') : [],
    deliveries: Array.isArray(clean.deliveries) ? clean.deliveries.filter((d) => !!d && typeof d === 'object') : [],
    portfolioItems: Array.isArray(clean.portfolioItems) ? clean.portfolioItems.filter((p) => !!p && typeof p === 'object') : [],
    contentItems: Array.isArray(clean.contentItems) ? clean.contentItems.filter((c) => !!c && typeof c === 'object') : [],
    milestones: Array.isArray(clean.milestones) ? clean.milestones.filter((m) => !!m && typeof m === 'object') : [],
    selfAssessment,
    lessonProgress:
      clean.lessonProgress && typeof clean.lessonProgress === 'object' ? clean.lessonProgress : {},
    exerciseAttempts: Array.isArray(clean.exerciseAttempts)
      ? clean.exerciseAttempts.slice(0, 200)
      : [],
    competencyStages:
      clean.competencyStages && typeof clean.competencyStages === 'object' ? clean.competencyStages : {},
    programmeProgress:
      clean.programmeProgress && typeof clean.programmeProgress === 'object' ? clean.programmeProgress : {},
    forecastInputs,
    unitEconomicsInputs,
    selectedTrackId,
    selectedLessonId,
    selectedVentureId,
    lastUpdatedMs: Number.isFinite(clean.lastUpdatedMs) ? Number(clean.lastUpdatedMs) : 0,
  };
}

// ============================================================================
// Pure Accounting, Ledger & Multi-Currency Separation
// ============================================================================

export interface MoneyCurrencyLedgerSummary {
  currencyCode: string;
  scopeFilter: MoneyFinanceScope | null;
  receivedIncomeMinor: number;
  expectedIncomeMinor: number;
  paidExpenseMinor: number;
  committedExpenseMinor: number;
  ownerDrawMinor: number;
  ownerContributionMinor: number;
  realizedNetProfitMinor: number;
  liquidCashMinor: number;
  assetsTotalMinor: number;
  liabilitiesTotalMinor: number;
  netWorthMinor: number;
}

export interface MoneyBudgetStatusRow {
  cap: MoneyBudgetCap;
  actualSpentMinor: number;
  remainingMinor: number;
  ratio: number;
  overBudget: boolean;
}

export function computeAccountBalanceMinor(
  account: MoneyAccount,
  transactions: MoneyTransaction[]
): number {
  const acctCurr = normalizeCurrencyCode(account.currencyCode);
  let bal = clampSafeInt(account.openingBalanceMinor);
  for (const tx of transactions) {
    if (normalizeCurrencyCode(tx.currencyCode) !== acctCurr) continue;
    if (tx.status === 'cancelled' || !isTxStatusSettled(tx.status)) continue;
    const amt = Math.abs(clampSafeInt(tx.amountMinor));
    if (tx.direction === 'income') {
      if (tx.accountId === account.id) bal = safeAdd(bal, amt);
    } else if (tx.direction === 'expense') {
      if (tx.accountId === account.id) bal = safeAdd(bal, -amt);
    } else if (tx.direction === 'owner_contribution') {
      if (tx.toAccountId === account.id) bal = safeAdd(bal, amt);
      else if (tx.accountId === account.id) bal = safeAdd(bal, -amt);
    } else if (tx.direction === 'owner_draw') {
      if (tx.accountId === account.id) bal = safeAdd(bal, -amt);
      else if (tx.toAccountId === account.id) bal = safeAdd(bal, amt);
    } else if (tx.direction === 'transfer') {
      if (tx.accountId === account.id) bal = safeAdd(bal, -amt);
      if (tx.toAccountId === account.id) bal = safeAdd(bal, amt);
    }
  }
  return bal;
}

export function computeLedgerSummariesByCurrency(
  state: MoneyPillarState,
  scopeFilter: MoneyFinanceScope | null = null,
  monthPrefix: string | null = null
): MoneyCurrencyLedgerSummary[] {
  const currencies = new Set<string>([normalizeCurrencyCode(state.primaryCurrencyCode)]);
  for (const a of state.accounts) {
    if (!a.archived) currencies.add(normalizeCurrencyCode(a.currencyCode));
  }
  for (const tx of state.transactions) {
    currencies.add(normalizeCurrencyCode(tx.currencyCode));
  }

  return Array.from(currencies).map((code) => {
    const acctForCurr = state.accounts.filter(
      (a) =>
        !a.archived &&
        normalizeCurrencyCode(a.currencyCode) === code &&
        (scopeFilter === null || a.scope === scopeFilter)
    );
    let liquidCash = 0;
    let assetsTotal = 0;
    let liabilitiesTotal = 0;

    for (const acct of acctForCurr) {
      const bal = computeAccountBalanceMinor(acct, state.transactions);
      if (acct.kind === 'cash' || acct.kind === 'bank' || acct.kind === 'mobile_wallet') {
        liquidCash = safeAdd(liquidCash, bal);
        assetsTotal = safeAdd(assetsTotal, bal);
      } else if (acct.kind === 'asset') {
        assetsTotal = safeAdd(assetsTotal, bal);
      } else if (acct.kind === 'card' || acct.kind === 'liability') {
        const owed = bal < 0 ? -bal : bal;
        liabilitiesTotal = safeAdd(liabilitiesTotal, owed);
      }
    }

    let receivedIncome = 0;
    let expectedIncome = 0;
    let paidExpense = 0;
    let committedExpense = 0;
    let ownerDraw = 0;
    let ownerContrib = 0;

    for (const tx of state.transactions) {
      if (normalizeCurrencyCode(tx.currencyCode) !== code) continue;
      if (scopeFilter !== null && tx.scope !== scopeFilter) continue;
      if (tx.status === 'cancelled') continue;
      if (monthPrefix && !tx.dateStr.startsWith(monthPrefix)) continue;

      const amt = Math.abs(clampSafeInt(tx.amountMinor));
      if (tx.direction === 'income') {
        if (tx.status === 'received' || tx.status === 'paid') {
          receivedIncome = safeAdd(receivedIncome, amt);
        } else {
          expectedIncome = safeAdd(expectedIncome, amt);
        }
      } else if (tx.direction === 'expense') {
        if (tx.status === 'paid' || tx.status === 'received') {
          paidExpense = safeAdd(paidExpense, amt);
        } else {
          committedExpense = safeAdd(committedExpense, amt);
        }
      } else if (tx.direction === 'owner_draw') {
        if (isTxStatusSettled(tx.status)) ownerDraw = safeAdd(ownerDraw, amt);
      } else if (tx.direction === 'owner_contribution') {
        if (isTxStatusSettled(tx.status)) ownerContrib = safeAdd(ownerContrib, amt);
      }
    }

    return {
      currencyCode: code,
      scopeFilter,
      receivedIncomeMinor: receivedIncome,
      expectedIncomeMinor: expectedIncome,
      paidExpenseMinor: paidExpense,
      committedExpenseMinor: committedExpense,
      ownerDrawMinor: ownerDraw,
      ownerContributionMinor: ownerContrib,
      realizedNetProfitMinor: safeAdd(receivedIncome, -paidExpense),
      liquidCashMinor: liquidCash,
      assetsTotalMinor: assetsTotal,
      liabilitiesTotalMinor: liabilitiesTotal,
      netWorthMinor: safeAdd(assetsTotal, -liabilitiesTotal),
    };
  });
}

export function convertDisplayOnlyWithUserRate(
  amountMinor: number,
  fromCurrency: string,
  toCurrency: string,
  rates: MoneyFxReferenceRate[]
): { convertedMinor: number; rate: MoneyFxReferenceRate } | null {
  const from = normalizeCurrencyCode(fromCurrency);
  const to = normalizeCurrencyCode(toCurrency);
  if (from === to) return null;
  const matching = rates
    .filter(
      (r) =>
        normalizeCurrencyCode(r.fromCurrency) === from &&
        normalizeCurrencyCode(r.toCurrency) === to &&
        Number.isFinite(r.rate) &&
        r.rate > 0
    )
    .sort((a, b) => b.asOfDate.localeCompare(a.asOfDate));
  const match = matching[0];
  if (!match) return null;
  const fromFactor = getMinorFactor(from);
  const toFactor = getMinorFactor(to);
  const convertedMajor = (amountMinor / fromFactor) * match.rate;
  if (!Number.isFinite(convertedMajor)) return null;
  return {
    convertedMinor: clampSafeInt(Math.round(convertedMajor * toFactor)),
    rate: match,
  };
}

export function computeBudgetStatuses(
  state: MoneyPillarState,
  monthPrefix: string
): MoneyBudgetStatusRow[] {
  return state.budgetCaps.map((cap) => {
    const capCurr = normalizeCurrencyCode(cap.currencyCode);
    let spent = 0;
    for (const tx of state.transactions) {
      if (
        tx.status === 'paid' &&
        tx.direction === 'expense' &&
        tx.scope === cap.scope &&
        normalizeCurrencyCode(tx.currencyCode) === capCurr &&
        tx.category.trim().toLowerCase() === cap.category.trim().toLowerCase() &&
        tx.dateStr.startsWith(monthPrefix)
      ) {
        spent = safeAdd(spent, Math.abs(clampSafeInt(tx.amountMinor)));
      }
    }
    const safeCap = Math.max(0, clampSafeInt(cap.monthlyCapMinor));
    const ratio = safeCap > 0 ? Math.max(0, Math.min(1.5, spent / safeCap)) : 0;
    return {
      cap,
      actualSpentMinor: spent,
      remainingMinor: safeAdd(safeCap, -spent),
      ratio,
      overBudget: safeCap > 0 && spent > safeCap,
    };
  });
}

export function computeRunwayMonths(liquidCashMinor: number, essentialMonthlyMinor: number): number | null {
  if (essentialMonthlyMinor <= 0) return null;
  const months = liquidCashMinor / essentialMonthlyMinor;
  return Number.isFinite(months) ? Math.max(0, months) : null;
}

export function computeEmergencyFundTargetMinor(assessment: MoneySelfAssessment): number {
  const ess = Math.max(0, clampSafeInt(assessment.monthlyEssentialExpenseMinor));
  const months = Math.max(1, Math.min(36, Math.round(assessment.emergencyRunwayTargetMonths)));
  return safeMul(ess, months);
}

export function computeActualSavingsRatePercent(summary: MoneyCurrencyLedgerSummary | null | undefined): number | null {
  if (!summary || summary.receivedIncomeMinor <= 0) return null;
  const saved = safeAdd(summary.receivedIncomeMinor, -summary.paidExpenseMinor);
  const pct = (saved / summary.receivedIncomeMinor) * 100;
  return Number.isFinite(pct) ? Math.max(-500, Math.min(100, pct)) : null;
}

export function computeActiveWeeklyVentureHours(state: MoneyPillarState): number {
  return state.ventures
    .filter((v) => ventureCountsTowardWip(v.status))
    .reduce((acc, v) => acc + Math.max(0, Math.min(80, Math.round(v.weeklyHoursBudget))), 0);
}

// ============================================================================
// Commitments, Lead -> Delivery -> Ledger Workflow Conversions
// ============================================================================

export function logCommitmentAsTransaction(
  state: MoneyPillarState,
  commitmentId: string,
  accountId: string | null,
  dateStr: string,
  nowMs = Date.now()
): MoneyPillarState {
  const clean = sanitizeMoneyPillarState(state);
  const cm = clean.commitments.find((c) => c.id === commitmentId);
  if (!cm) return clean;
  const curr = normalizeCurrencyCode(cm.currencyCode);
  const resolvedAcct =
    accountId ??
    clean.accounts.find((a) => !a.archived && a.scope === cm.scope && normalizeCurrencyCode(a.currencyCode) === curr)?.id ??
    clean.accounts.find((a) => !a.archived)?.id ??
    null;

  const tx: MoneyTransaction = {
    id: nextMoneyId('mtx', nowMs),
    dateStr,
    scope: cm.scope,
    direction: cm.direction,
    status: cm.direction === 'income' ? 'received' : 'paid',
    amountMinor: Math.max(0, clampSafeInt(cm.amountMinor)),
    currencyCode: curr,
    category: cm.category.trim() || 'Bills',
    accountId: resolvedAcct,
    toAccountId: null,
    ventureId: cm.ventureId ?? null,
    deliveryId: null,
    counterparty: '',
    note: `Recurring: ${cm.title}`,
    isEssential: cm.isEssential,
    createdAtMs: nowMs,
    updatedAtMs: nowMs,
  };
  const baseDue = cm.nextDueDateStr && cm.nextDueDateStr > dateStr ? cm.nextDueDateStr : dateStr;
  const nextDue = addDaysIso(baseDue, Math.max(1, Math.min(365, cm.cadenceDays || 30)));
  return {
    ...clean,
    transactions: [tx, ...clean.transactions],
    commitments: clean.commitments.map((c) => (c.id === cm.id ? { ...c, nextDueDateStr: nextDue } : c)),
    lastUpdatedMs: nowMs,
  };
}

export function convertWonLeadToDelivery(
  state: MoneyPillarState,
  leadId: string,
  projectTitleOverride: string | null = null,
  dateStr = todayIso(),
  nowMs = Date.now()
): { updatedState: MoneyPillarState; delivery: MoneyClientDelivery | null } {
  const clean = sanitizeMoneyPillarState(state);
  const lead = clean.leads.find((l) => l.id === leadId);
  if (!lead) return { updatedState: clean, delivery: null };
  const delivery: MoneyClientDelivery = {
    id: nextMoneyId('mdel', nowMs),
    ventureId: lead.ventureId,
    clientName: lead.name,
    projectTitle: projectTitleOverride?.trim() || `${lead.name} Pilot Project`,
    status: 'scoped',
    agreedFeeMinor: Math.max(0, clampSafeInt(lead.estimatedValueMinor)),
    currencyCode: normalizeCurrencyCode(lead.currencyCode),
    deadlineDateStr: addDaysIso(dateStr, 14),
    deliverablesSummary: '',
    revisionNotes: '',
    leadId: lead.id,
    linkedTimeBlockId: null,
    completedDateStr: '',
    createdAtMs: nowMs,
    updatedAtMs: nowMs,
  };
  return {
    updatedState: {
      ...clean,
      leads: clean.leads.map((l) =>
        l.id === lead.id ? { ...l, stage: 'won', lastContactDateStr: dateStr, updatedAtMs: nowMs } : l
      ),
      deliveries: [delivery, ...clean.deliveries],
      lastUpdatedMs: nowMs,
    },
    delivery,
  };
}

export function logDeliveryFeeToLedger(
  state: MoneyPillarState,
  deliveryId: string,
  status: MoneyTxStatus = 'received',
  accountId: string | null = null,
  dateStr = todayIso(),
  nowMs = Date.now()
): { updatedState: MoneyPillarState; transaction: MoneyTransaction | null } {
  const clean = sanitizeMoneyPillarState(state);
  const delivery = clean.deliveries.find((d) => d.id === deliveryId);
  if (!delivery || delivery.agreedFeeMinor <= 0) return { updatedState: clean, transaction: null };
  const curr = normalizeCurrencyCode(delivery.currencyCode);
  const resolvedAcct =
    accountId ??
    clean.accounts.find((a) => !a.archived && a.scope === 'business' && normalizeCurrencyCode(a.currencyCode) === curr)?.id ??
    clean.accounts.find((a) => !a.archived && normalizeCurrencyCode(a.currencyCode) === curr)?.id ??
    null;

  const tx: MoneyTransaction = {
    id: nextMoneyId('mtx', nowMs),
    dateStr,
    scope: 'business',
    direction: 'income',
    status,
    amountMinor: Math.max(0, clampSafeInt(delivery.agreedFeeMinor)),
    currencyCode: curr,
    category: 'Client Delivery',
    accountId: resolvedAcct,
    toAccountId: null,
    ventureId: delivery.ventureId,
    deliveryId: delivery.id,
    counterparty: delivery.clientName,
    note: delivery.projectTitle,
    isEssential: false,
    createdAtMs: nowMs,
    updatedAtMs: nowMs,
  };
  return {
    updatedState: {
      ...clean,
      transactions: [tx, ...clean.transactions],
      lastUpdatedMs: nowMs,
    },
    transaction: tx,
  };
}

// ============================================================================
// Unit Economics, Scenario Forecasting & Opportunity Scorecard
// ============================================================================

export interface MoneyUnitEconomicsResult {
  contributionMarginMinor: number;
  grossMarginPercent: number | null;
  breakEvenUnits: number | null;
  cacMinor: number | null;
  ltvMinor: number;
  ltvToCacRatio: number | null;
  monthlyNetMinor: number;
  note: string;
}

export function computeUnitEconomics(inputs: MoneyUnitEconomicsInputs): MoneyUnitEconomicsResult {
  const price = Math.max(0, clampSafeInt(inputs.priceMinor));
  const varCost = Math.max(0, clampSafeInt(inputs.variableCostMinor));
  const fixed = Math.max(0, clampSafeInt(inputs.monthlyFixedCostMinor));
  const marketing = Math.max(0, clampSafeInt(inputs.monthlyMarketingSpendMinor));
  const newCust = Math.max(0, Math.round(inputs.newCustomersPerMonth));
  const lifeMonths = Math.max(1, Math.round(inputs.avgCustomerLifespanMonths));

  const contrib = safeAdd(price, -varCost);
  const grossMarginPercent =
    price > 0 && Number.isFinite((contrib / price) * 100) ? (contrib / price) * 100 : null;
  const totalMonthlyFixed = safeAdd(fixed, marketing);
  const breakEvenUnits =
    contrib > 0 && Number.isFinite(totalMonthlyFixed / contrib) ? totalMonthlyFixed / contrib : null;
  const cacMinor = newCust > 0 ? Math.trunc(marketing / newCust) : null;
  const ltvMinor = contrib !== 0 ? safeMul(contrib, lifeMonths) : 0;
  const ltvToCacRatio =
    cacMinor !== null && cacMinor > 0 && ltvMinor > 0 && Number.isFinite(ltvMinor / cacMinor)
      ? ltvMinor / cacMinor
      : null;
  const monthlyNetMinor = safeAdd(safeMul(contrib, newCust), -totalMonthlyFixed);

  let note = 'Scenario math only — validate real conversion, churn, and hidden fulfillment hours.';
  if (price <= 0) {
    note = 'Enter a positive offer price to compute margin and break-even.';
  } else if (contrib <= 0) {
    note = 'Contribution margin is non-positive: each sale currently loses or breaks even before overhead.';
  } else if (ltvToCacRatio !== null && ltvToCacRatio < 2) {
    note = 'Thin acquisition buffer (LTV:CAC < 2x). Improve retention, pricing, or lower marketing cost.';
  }

  return {
    contributionMarginMinor: contrib,
    grossMarginPercent,
    breakEvenUnits,
    cacMinor,
    ltvMinor,
    ltvToCacRatio,
    monthlyNetMinor,
    note,
  };
}

export interface MoneyForecastMonthRow {
  monthIndex: number;
  conservativeCashMinor: number;
  baseCashMinor: number;
  stretchCashMinor: number;
}

export function computeForecast(inputs: MoneyForecastInputs): MoneyForecastMonthRow[] {
  const months = Math.max(1, Math.min(36, Math.round(inputs.horizonMonths)));
  const cFactor =
    Number.isFinite(inputs.conservativeIncomeFactor)
      ? Math.max(0, Math.min(2, inputs.conservativeIncomeFactor))
      : 0.75;
  const sFactor =
    Number.isFinite(inputs.stretchIncomeFactor)
      ? Math.max(0.5, Math.min(3, inputs.stretchIncomeFactor))
      : 1.25;
  const baseInc = Math.max(0, clampSafeInt(inputs.monthlyIncomeMinor));
  const exp = Math.max(0, clampSafeInt(inputs.monthlyExpenseMinor));
  const consInc = clampSafeInt(Math.round(baseInc * cFactor));
  const strInc = clampSafeInt(Math.round(baseInc * sFactor));

  let cCash = clampSafeInt(inputs.startingCashMinor);
  let bCash = clampSafeInt(inputs.startingCashMinor);
  let sCash = clampSafeInt(inputs.startingCashMinor);
  const rows: MoneyForecastMonthRow[] = [];
  for (let m = 1; m <= months; m++) {
    cCash = safeAdd(cCash, safeAdd(consInc, -exp));
    bCash = safeAdd(bCash, safeAdd(baseInc, -exp));
    sCash = safeAdd(sCash, safeAdd(strInc, -exp));
    rows.push({
      monthIndex: m,
      conservativeCashMinor: cCash,
      baseCashMinor: bCash,
      stretchCashMinor: sCash,
    });
  }
  return rows;
}

export interface MoneyOpportunityScoreResult {
  totalScore: number;
  tierLabel: string;
  recommendation: string;
}

export function scoreOpportunity(card: MoneyOpportunityScorecard): MoneyOpportunityScoreResult {
  const prob = Math.max(1, Math.min(5, Math.round(card.problemClarity)));
  const demand = Math.max(1, Math.min(5, Math.round(card.demandEvidence)));
  const fit = Math.max(1, Math.min(5, Math.round(card.skillFit)));
  const time = Math.max(1, Math.min(5, Math.round(card.timeFeasibility)));
  const riskSafety = Math.max(1, Math.min(5, Math.round(card.capitalRiskSafety)));
  const margin = Math.max(1, Math.min(5, Math.round(card.marginPotential)));
  const weighted = prob * 15 + demand * 25 + fit * 15 + time * 15 + riskSafety * 15 + margin * 15;
  const totalScore = Math.max(0, Math.min(100, Math.round(weighted / 5)));

  const hasObservedEvidence = (card.evidenceNote ?? '').trim().length >= 10;
  if (demand <= 2) {
    return {
      totalScore,
      tierLabel: 'Unvalidated',
      recommendation: 'Gather real buyer evidence before investing heavy time or money.',
    };
  }
  if (!hasObservedEvidence) {
    return {
      totalScore,
      tierLabel: 'Unvalidated / Self-Rated',
      recommendation:
        'Self-rated scores alone do not validate demand. Record concrete observed evidence (interviews, pre-orders, or paid pilots) before committing.',
    };
  }
  if (totalScore >= 78) {
    return {
      totalScore,
      tierLabel: 'Strong Candidate',
      recommendation: 'Run a small time-boxed pilot with clear success/stop criteria.',
    };
  }
  if (totalScore >= 58) {
    return {
      totalScore,
      tierLabel: 'Worth Testing',
      recommendation: 'Keep in Validating with one cheap experiment to de-risk the lowest score.',
    };
  }
  return {
    totalScore,
    tierLabel: 'Hold / Rethink',
    recommendation: 'Park in Evaluating — current fit, risk, or evidence looks too weak.',
  };
}

// ============================================================================
// Portfolio WIP Guardrail & History-Preserving Deletions
// ============================================================================

export type MoneyWipTransitionResult =
  | { allowed: true; updatedState: MoneyPillarState }
  | { allowed: false; activeCount: number; maxAllowed: number; activeVentureNames: string[] };

export function attemptSetVentureStatus(
  state: MoneyPillarState,
  ventureId: string,
  targetStatus: MoneyVentureStatus,
  overrideWipWithReason: string | null = null,
  nowMs = Date.now()
): MoneyWipTransitionResult {
  const clean = sanitizeMoneyPillarState(state);
  const target = clean.ventures.find((v) => v.id === ventureId);
  if (!target) return { allowed: true, updatedState: clean };

  if (ventureCountsTowardWip(targetStatus) && !ventureCountsTowardWip(target.status)) {
    const activeOthers = clean.ventures.filter(
      (v) => v.id !== ventureId && ventureCountsTowardWip(v.status)
    );
    if (activeOthers.length >= clean.maxActiveVentures && (!overrideWipWithReason || !overrideWipWithReason.trim())) {
      return {
        allowed: false,
        activeCount: activeOthers.length,
        maxAllowed: clean.maxActiveVentures,
        activeVentureNames: activeOthers.map((v) => v.name.trim() || 'Unnamed Venture'),
      };
    }
  }

  return {
    allowed: true,
    updatedState: {
      ...clean,
      ventures: clean.ventures.map((v) =>
        v.id === ventureId
          ? {
              ...v,
              status: targetStatus,
              pauseOrOverrideReason:
                overrideWipWithReason?.trim() || v.pauseOrOverrideReason,
              updatedAtMs: nowMs,
            }
          : v
      ),
      lastUpdatedMs: nowMs,
    },
  };
}

export function deleteDeliveryPreservingLedger(
  state: MoneyPillarState,
  deliveryId: string,
  nowMs = Date.now()
): MoneyPillarState {
  const clean = sanitizeMoneyPillarState(state);
  return {
    ...clean,
    deliveries: clean.deliveries.filter((d) => d.id !== deliveryId),
    transactions: clean.transactions.map((tx) =>
      tx.deliveryId === deliveryId ? { ...tx, deliveryId: null, updatedAtMs: nowMs } : tx
    ),
    lastUpdatedMs: nowMs,
  };
}

export function deleteVenturePreservingLedger(
  state: MoneyPillarState,
  ventureId: string,
  nowMs = Date.now()
): MoneyPillarState {
  const clean = sanitizeMoneyPillarState(state);
  const remainingVentures = clean.ventures.filter((v) => v.id !== ventureId);
  return {
    ...clean,
    ventures: remainingVentures,
    offers: clean.offers.filter((o) => o.ventureId !== ventureId),
    leads: clean.leads.filter((l) => l.ventureId !== ventureId),
    deliveries: clean.deliveries.filter((d) => d.ventureId !== ventureId),
    portfolioItems: clean.portfolioItems.map((p) =>
      p.ventureId === ventureId ? { ...p, ventureId: null } : p
    ),
    contentItems: clean.contentItems.map((c) =>
      c.ventureId === ventureId ? { ...c, ventureId: null, updatedAtMs: nowMs } : c
    ),
    milestones: clean.milestones.map((m) =>
      m.ventureId === ventureId ? { ...m, ventureId: null } : m
    ),
    transactions: clean.transactions.map((tx) =>
      tx.ventureId === ventureId ? { ...tx, ventureId: null, updatedAtMs: nowMs } : tx
    ),
    selectedVentureId:
      clean.selectedVentureId === ventureId ? remainingVentures[0]?.id ?? null : clean.selectedVentureId,
    lastUpdatedMs: nowMs,
  };
}

// ============================================================================
// Interactive Exercises, Competency Progression & Execution Programmes
// ============================================================================

export function evaluateMoneyExercise(
  state: MoneyPillarState,
  lessonId: string,
  input: { selectedOptionIndex?: number | null; numericRaw?: string; reflectionText?: string },
  dateStr = todayIso(),
  nowMs = Date.now()
): { updatedState: MoneyPillarState; attempt: MoneyExerciseAttempt; competencyAdvanced: boolean } | null {
  const lesson = MONEY_LESSONS.find((l) => l.id === lessonId);
  if (!lesson) return null;
  const ex = lesson.exercise;
  const clean = sanitizeMoneyPillarState(state);

  let passed = false;
  let feedback = '';

  if (ex.kind === 'multiple_choice' || ex.kind === 'decision_check') {
    passed =
      input.selectedOptionIndex !== undefined &&
      input.selectedOptionIndex !== null &&
      input.selectedOptionIndex === ex.correctOptionIndex;
    feedback = passed
      ? `Solid reasoning. ${ex.explanation}`
      : `Not quite — review the core principle: ${ex.explanation}`;
  } else if (ex.kind === 'unit_economics_calc') {
    const cleanedNum = (input.numericRaw ?? '').trim().replace(/,/g, '').replace(/[৳$€£]/g, '');
    const parsed = cleanedNum === '' ? Number.NaN : Number(cleanedNum);
    const expected = ex.expectedNumericValue ?? 0;
    const tol = ex.numericTolerance ?? 0.05;
    passed = Number.isFinite(parsed) && Math.abs(parsed - expected) <= tol;
    feedback = passed
      ? `Accurate calculation. ${ex.explanation}`
      : `Recheck the math (${ex.rubricHint}). ${ex.explanation}`;
  } else {
    const trimmed = (input.reflectionText ?? '').trim();
    passed = trimmed.length >= 20;
    feedback = passed
      ? `Reflection saved as applied evidence. ${ex.explanation}`
      : 'Write at least 20 characters so the reflection captures a concrete rule or example.';
  }

  const attempt: MoneyExerciseAttempt = {
    id: nextMoneyId('mex', nowMs),
    exerciseId: ex.id,
    lessonId: lesson.id,
    selectedOptionIndex: input.selectedOptionIndex ?? null,
    numericAnswer: (input.numericRaw ?? '').trim(),
    reflectionText: (input.reflectionText ?? '').trim(),
    passed,
    feedback,
    dateStr,
    timestampMs: nowMs,
  };

  const prevProg = clean.lessonProgress[lesson.id] ?? {
    lessonId: lesson.id,
    explored: true,
    exercisePassed: false,
    reflectionSubmitted: false,
    completedDateStr: '',
    lastAttemptMs: 0,
  };
  const nextProg = {
    ...prevProg,
    explored: true,
    exercisePassed: prevProg.exercisePassed || passed,
    reflectionSubmitted: prevProg.reflectionSubmitted || (ex.kind === 'reflection' && passed),
    completedDateStr: passed && !prevProg.completedDateStr ? dateStr : prevProg.completedDateStr,
    lastAttemptMs: nowMs,
  };

  const prevStage = clean.competencyStages[lesson.competencyId] ?? 0;
  const earnedStage = passed
    ? Math.max(prevStage, ex.kind === 'reflection' ? 4 : 3)
    : Math.max(prevStage, 1);

  return {
    updatedState: {
      ...clean,
      lessonProgress: { ...clean.lessonProgress, [lesson.id]: nextProg },
      exerciseAttempts: [attempt, ...clean.exerciseAttempts].slice(0, 200),
      competencyStages: { ...clean.competencyStages, [lesson.competencyId]: earnedStage },
      lastUpdatedMs: nowMs,
    },
    attempt,
    competencyAdvanced: earnedStage > prevStage,
  };
}

export function toggleProgrammeMilestone(
  state: MoneyPillarState,
  programmeId: string,
  milestoneId: string,
  note: string | null = null,
  dateStr = todayIso(),
  nowMs = Date.now()
): MoneyPillarState {
  const clean = sanitizeMoneyPillarState(state);
  const prog = MONEY_PROGRAMMES.find((p) => p.id === programmeId);
  if (!prog || !prog.milestones.some((m) => m.id === milestoneId)) return clean;

  const current: MoneyProgrammeProgress = clean.programmeProgress[programmeId] ?? {
    programmeId,
    startedDateStr: dateStr,
    completedMilestoneIds: [],
    milestoneNotes: {},
    retroCompleted: false,
    retroClientsWon: 0,
    retroRevenueMinor: 0,
    retroCurrencyCode: clean.primaryCurrencyCode,
    retroLessonsLearned: '',
    retroNextDecision: '',
    updatedAtMs: 0,
  };

  const done = current.completedMilestoneIds.includes(milestoneId);
  const completedMilestoneIds = done
    ? current.completedMilestoneIds.filter((id) => id !== milestoneId)
    : [...current.completedMilestoneIds, milestoneId];

  const milestoneNotes =
    note !== null
      ? { ...current.milestoneNotes, [milestoneId]: note.trim() }
      : current.milestoneNotes;

  return {
    ...clean,
    programmeProgress: {
      ...clean.programmeProgress,
      [programmeId]: {
        ...current,
        startedDateStr: current.startedDateStr || dateStr,
        completedMilestoneIds,
        milestoneNotes,
        updatedAtMs: nowMs,
      },
    },
    lastUpdatedMs: nowMs,
  };
}

export function saveProgrammeRetro(
  state: MoneyPillarState,
  programmeId: string,
  clientsWon: number,
  revenueMinor: number,
  currencyCode: string,
  lessonsLearned: string,
  nextDecision: string,
  dateStr = todayIso(),
  nowMs = Date.now()
): MoneyPillarState {
  const clean = sanitizeMoneyPillarState(state);
  const current: MoneyProgrammeProgress = clean.programmeProgress[programmeId] ?? {
    programmeId,
    startedDateStr: dateStr,
    completedMilestoneIds: [],
    milestoneNotes: {},
    retroCompleted: false,
    retroClientsWon: 0,
    retroRevenueMinor: 0,
    retroCurrencyCode: clean.primaryCurrencyCode,
    retroLessonsLearned: '',
    retroNextDecision: '',
    updatedAtMs: 0,
  };
  const nextStages = { ...clean.competencyStages };
  if (programmeId === 'prog_editing_90d') {
    nextStages.cmp_distribution_habits = Math.max(nextStages.cmp_distribution_habits ?? 0, 5);
  }
  return {
    ...clean,
    programmeProgress: {
      ...clean.programmeProgress,
      [programmeId]: {
        ...current,
        retroCompleted: true,
        retroClientsWon: Math.max(0, Math.round(clientsWon)),
        retroRevenueMinor: Math.max(0, clampSafeInt(revenueMinor)),
        retroCurrencyCode: normalizeCurrencyCode(currencyCode),
        retroLessonsLearned: lessonsLearned.trim(),
        retroNextDecision: nextDecision.trim(),
        updatedAtMs: nowMs,
      },
    },
    competencyStages: nextStages,
    lastUpdatedMs: nowMs,
  };
}

// ============================================================================
// Cross-Hub AppState Bridges (TimeBlocks, Roadmap Goals, SM-2 Recall, Integrity)
// ============================================================================

export function scheduleMoneyTimeBlockInAppState(
  appState: AppState,
  title: string,
  durationMinutes: number,
  linkedEntityId: string | undefined,
  dateStr = todayIso(),
  scheduledTime = '10:00',
  nowMs = Date.now()
): { updatedAppState: AppState; block: TimeBlockTask } {
  const safeMins = Math.max(10, Math.min(240, Math.round(durationMinutes)));
  const block: TimeBlockTask = {
    id: nextMoneyId('tb_money', nowMs),
    title: title.trim() || 'Money Pillar Focus',
    category: 'deep-work',
    estimatedDurationMinutes: safeMins,
    actualDurationMinutes: safeMins,
    scheduledTime,
    date: dateStr,
    completed: false,
    status: 'planned',
    inTimeline: true,
    energy: 'deep',
    scopeVariant: 'standard',
    checklist: [],
    linkedEntityType: 'money_pillar',
    linkedEntityId,
    updatedAt: nowMs,
  };
  return {
    updatedAppState: { ...appState, timeBlocks: [block, ...appState.timeBlocks] },
    block,
  };
}

export function createLinkedMoneyRoadmapGoal(
  appState: AppState,
  title: string,
  why: string,
  horizon: RoadmapGoal['horizon'] = '90d',
  nowMs = Date.now()
): { updatedAppState: AppState; goal: RoadmapGoal } {
  const goal: RoadmapGoal = {
    id: nextMoneyId('rg_money', nowMs),
    title: title.trim() || 'Money Milestone',
    domainId: 'domain_money_resilience',
    horizon,
    why: why.trim() || 'Money & Venture Pillar milestone',
    status: 'active',
    milestones: [{ id: nextMoneyId('rm_ms', nowMs, 1), title: 'First measurable step', done: false }],
  };
  return {
    updatedAppState: { ...appState, roadmapGoals: [goal, ...appState.roadmapGoals] },
    goal,
  };
}

export function saveMoneyConceptToRecall(
  appState: AppState,
  lessonId: string,
  dateStr = todayIso(),
  nowMs = Date.now()
): { updatedAppState: AppState; item: LearnedItem | null } {
  const lesson = MONEY_LESSONS.find((l) => l.id === lessonId);
  if (!lesson) return { updatedAppState: appState, item: null };
  const already = appState.learnedItems.some(
    (it) => it.title.toLowerCase() === lesson.title.toLowerCase() && it.category === 'Money & Business'
  );
  if (already) return { updatedAppState: appState, item: null };

  const item: LearnedItem = {
    id: nextMoneyId('li_money', nowMs),
    title: lesson.title,
    takeaway: lesson.coreConcept,
    prompt: lesson.recallPrompt,
    answer: lesson.recallAnswer,
    pillarId: 'learn',
    category: 'Money & Business',
    sourceType: 'concept',
    easeFactor: 2.5,
    intervalDays: 1,
    repetitions: 0,
    nextReviewDate: addDaysIso(dateStr, 1),
  };

  const money = sanitizeMoneyPillarState(appState.moneyPillar);
  const prevStage = money.competencyStages[lesson.competencyId] ?? 0;
  return {
    updatedAppState: {
      ...appState,
      learnedItems: [item, ...appState.learnedItems],
      moneyPillar: {
        ...money,
        competencyStages: {
          ...money.competencyStages,
          [lesson.competencyId]: Math.max(prevStage, 2),
        },
        lastUpdatedMs: nowMs,
      },
    },
    item,
  };
}

export function repairMoneyReferentialIntegrity(appState: AppState): AppState {
  if (!appState.moneyPillar) return appState;
  const raw = sanitizeMoneyPillarState(appState.moneyPillar);
  const goalIds = new Set(appState.roadmapGoals.map((g) => g.id));
  const nodeIds = new Set(appState.nodes.map((n) => n.id));
  const blockIds = new Set(appState.timeBlocks.map((b) => b.id));
  const contactIds = new Set(appState.relationshipContacts.map((c) => c.id));
  const accountIds = new Set(raw.accounts.map((a) => a.id));
  const ventureIds = new Set(raw.ventures.map((v) => v.id));
  const deliveryIds = new Set(raw.deliveries.map((d) => d.id));

  return {
    ...appState,
    moneyPillar: {
      ...raw,
      ventures: raw.ventures.map((v) => ({
        ...v,
        linkedRoadmapGoalId: v.linkedRoadmapGoalId && goalIds.has(v.linkedRoadmapGoalId) ? v.linkedRoadmapGoalId : null,
        linkedSkillId: v.linkedSkillId && nodeIds.has(v.linkedSkillId) ? v.linkedSkillId : null,
      })),
      leads: raw.leads.map((l) => ({
        ...l,
        linkedContactId: l.linkedContactId && contactIds.has(l.linkedContactId) ? l.linkedContactId : null,
      })),
      deliveries: raw.deliveries.map((d) => ({
        ...d,
        linkedTimeBlockId: d.linkedTimeBlockId && blockIds.has(d.linkedTimeBlockId) ? d.linkedTimeBlockId : null,
      })),
      contentItems: raw.contentItems.map((c) => ({
        ...c,
        linkedTimeBlockId: c.linkedTimeBlockId && blockIds.has(c.linkedTimeBlockId) ? c.linkedTimeBlockId : null,
      })),
      milestones: raw.milestones.map((m) => ({
        ...m,
        ventureId: m.ventureId && ventureIds.has(m.ventureId) ? m.ventureId : null,
        linkedRoadmapGoalId: m.linkedRoadmapGoalId && goalIds.has(m.linkedRoadmapGoalId) ? m.linkedRoadmapGoalId : null,
      })),
      // Historical transactions are NEVER dropped; only cleared if pointing to removed account/venture/delivery
      transactions: raw.transactions.map((tx) => ({
        ...tx,
        accountId: tx.accountId && accountIds.has(tx.accountId) ? tx.accountId : null,
        toAccountId: tx.toAccountId && accountIds.has(tx.toAccountId) ? tx.toAccountId : null,
        ventureId: tx.ventureId && ventureIds.has(tx.ventureId) ? tx.ventureId : null,
        deliveryId: tx.deliveryId && deliveryIds.has(tx.deliveryId) ? tx.deliveryId : null,
      })),
    },
  };
}

export interface MoneyPillarOverviewSummary {
  primaryCurrency: string;
  currencySummaries: MoneyCurrencyLedgerSummary[];
  activeVenturesCount: number;
  maxActiveVentures: number;
  activeWeeklyHoursCommitted: number;
  evaluatingOrValidatingCount: number;
  openLeadsCount: number;
  activeDeliveriesCount: number;
  dueCommitmentsCount: number;
  lessonsCompletedCount: number;
  totalLessonsCount: number;
  runwayMonthsEstimate: number | null;
  emergencyFundTargetMinor: number;
  actualSavingsRatePercent: number | null;
  activeProgrammeTitle: string;
  activeProgrammeDone: number;
  activeProgrammeTotal: number;
  nextSuggestedAction: string;
  personalPrimaryCashMinor: number;
  businessPrimaryCashMinor: number;
  businessPrimaryNetMinor: number;
  hasSelectedProgramme: boolean;
}

export function buildMoneyOverviewSummary(
  appState: AppState,
  dateStr = todayIso()
): MoneyPillarOverviewSummary {
  const money = sanitizeMoneyPillarState(appState.moneyPillar);
  const monthPrefix = dateStr.slice(0, 7);
  const summaries = computeLedgerSummariesByCurrency(money, null, monthPrefix);
  const personalSummaries = computeLedgerSummariesByCurrency(money, 'personal', monthPrefix);
  const businessSummaries = computeLedgerSummariesByCurrency(money, 'business', monthPrefix);
  const personalPrimary = personalSummaries.find((s) => s.currencyCode === money.primaryCurrencyCode) ?? null;
  const businessPrimary = businessSummaries.find((s) => s.currencyCode === money.primaryCurrencyCode) ?? null;
  const essBurn = money.selfAssessment.monthlyEssentialExpenseMinor;
  // Personal emergency runway & savings rate MUST strictly exclude Business cash/transactions.
  const runwayMonthsEstimate =
    personalPrimary && essBurn > 0 ? computeRunwayMonths(personalPrimary.liquidCashMinor, essBurn) : null;
  const emergencyFundTargetMinor = computeEmergencyFundTargetMinor(money.selfAssessment);
  const actualSavingsRatePercent = computeActualSavingsRatePercent(personalPrimary);
  const activeProg = money.activePathwayId
    ? (MONEY_PROGRAMMES.find((p) => p.id === money.activePathwayId) ?? null)
    : null;
  const progState = activeProg ? money.programmeProgress[activeProg.id] : undefined;
  const lessonsCompletedCount = Object.values(money.lessonProgress).filter((p) => p.exercisePassed).length;
  const activeVenturesCount = money.ventures.filter((v) => ventureCountsTowardWip(v.status)).length;
  const activeWeeklyHoursCommitted = computeActiveWeeklyVentureHours(money);
  const evaluatingOrValidatingCount = money.ventures.filter(
    (v) => v.status === 'evaluating' || v.status === 'validating'
  ).length;
  const openLeadsCount = money.leads.filter((l) => l.stage !== 'won' && l.stage !== 'lost').length;
  const activeDeliveriesCount = money.deliveries.filter(
    (d) => d.status !== 'completed' && d.status !== 'cancelled'
  ).length;
  const dueCommitmentsCount = money.commitments.filter(
    (c) => c.active && (!c.nextDueDateStr || c.nextDueDateStr <= dateStr)
  ).length;

  let nextSuggestedAction = 'Review actual cash vs budget and log one honest progress step today.';
  if (money.accounts.length === 0) {
    nextSuggestedAction = 'Add your first account in Ledger to establish an honest baseline.';
  } else if (dueCommitmentsCount > 0) {
    nextSuggestedAction = `Review ${dueCommitmentsCount} due recurring commitment(s) in Ledger.`;
  } else if (essBurn <= 0) {
    nextSuggestedAction = 'Set your monthly essential expense baseline in Plan & Tools.';
  } else if (lessonsCompletedCount === 0) {
    nextSuggestedAction = 'Complete Lesson 1 in Learn to unlock competency tracking.';
  } else if (money.ventures.length === 0) {
    nextSuggestedAction = 'Explore Models and evaluate one focused earning pathway.';
  } else if (!activeProg) {
    nextSuggestedAction = 'Choose a learning or earning pathway in Learn & Tools when you are ready.';
  } else if (!progState || progState.completedMilestoneIds.length === 0) {
    nextSuggestedAction = `Check off milestone 1 in ${activeProg.title}.`;
  } else if (openLeadsCount > 0) {
    nextSuggestedAction = `Follow up on your ${openLeadsCount} open lead(s) in Ventures.`;
  }

  return {
    primaryCurrency: money.primaryCurrencyCode,
    currencySummaries: summaries,
    activeVenturesCount,
    maxActiveVentures: money.maxActiveVentures,
    activeWeeklyHoursCommitted,
    evaluatingOrValidatingCount,
    openLeadsCount,
    activeDeliveriesCount,
    dueCommitmentsCount,
    lessonsCompletedCount,
    totalLessonsCount: MONEY_LESSONS.length,
    runwayMonthsEstimate,
    emergencyFundTargetMinor,
    actualSavingsRatePercent,
    activeProgrammeTitle: activeProg?.title ?? 'No pathway selected',
    activeProgrammeDone: progState?.completedMilestoneIds.length ?? 0,
    activeProgrammeTotal: activeProg?.milestones.length ?? 0,
    nextSuggestedAction,
    personalPrimaryCashMinor: personalPrimary?.liquidCashMinor ?? 0,
    businessPrimaryCashMinor: businessPrimary?.liquidCashMinor ?? 0,
    businessPrimaryNetMinor: businessPrimary?.realizedNetProfitMinor ?? 0,
    hasSelectedProgramme: activeProg !== null,
  };
}
