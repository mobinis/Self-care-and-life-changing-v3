import React, { useMemo, useState } from 'react';
import {
  ArrowRight,
  Check,
  Edit3,
  Eye,
  EyeOff,
  Landmark,
  Layers,
  Plus,
  Rocket,
  ShieldCheck,
  Trash2,
} from 'lucide-react';
import {
  MoneyLearnSection,
  MoneyModelsSection,
} from '../components/money/MoneyLearnAndModels';
import { MoneyPlanAndToolsSection } from '../components/money/MoneyPlanAndTools';
import {
  MoneyProgramsSection,
  MoneyVenturesSection,
} from '../components/money/MoneyProgramsAndVentures';
import {
  MONEY_LEDGER_SUBSECTIONS,
  MONEY_PRIMARY_SECTIONS,
  getMoneySecondaryHeaderLabel,
  getMoneySecondaryTabs,
  resolveMoneyPrimarySection,
  type MoneyLedgerSubsectionId,
} from '../components/money/moneyNavigation';
import {
  MONEY_NON_ADVISORY_NOTICE,
  SUPPORTED_CURRENCIES,
} from '../engines/moneyCurriculumData';
import {
  buildMoneyOverviewSummary,
  computeAccountBalanceMinor,
  computeBudgetStatuses,
  computeLedgerSummariesByCurrency,
  convertDisplayOnlyWithUserRate,
  formatMinor,
  parseToMinorUnits,
  sanitizeMoneyPillarState,
} from '../engines/moneyPillarEngine';
import { useAppStore } from '../store/AppStore';
import type {
  MoneyAccountKind,
  MoneyFinanceScope,
  MoneyTransaction,
  MoneyTxDirection,
  MoneyTxStatus,
} from '../types';

function formatMinorForInput(amountMinor: number, currencyCode: string): string {
  const spec = SUPPORTED_CURRENCIES.find((c) => c.code === currencyCode);
  const decimals = spec?.minorDigits ?? 2;
  if (decimals === 0) return String(Math.round(amountMinor));
  return (amountMinor / 10 ** decimals).toFixed(decimals);
}

export const MoneyView: React.FC = () => {
  const {
    state,
    selectMoneyTab,
    toggleMoneyPrivacyMask,
    setMoneyPrimaryCurrency,
    addMoneyAccount,
    archiveMoneyAccount,
    addMoneyTransaction,
    updateMoneyTransaction,
    updateMoneyTransactionStatus,
    deleteMoneyTransaction,
    addMoneyCommitment,
    logMoneyCommitmentNow,
    deactivateMoneyCommitment,
    addMoneyBudgetCap,
    deleteMoneyBudgetCap,
  } = useAppStore();

  const mp = sanitizeMoneyPillarState(state.moneyPillar);
  const todayIso = new Date().toISOString().slice(0, 10);
  const monthPrefix = todayIso.slice(0, 7);

  const primarySection = resolveMoneyPrimarySection(mp.activeTab);
  const secondaryTabs = getMoneySecondaryTabs(primarySection);
  const secondaryHeaderLabel = getMoneySecondaryHeaderLabel(primarySection);

  const overview = useMemo(
    () => buildMoneyOverviewSummary(state, todayIso),
    [state, todayIso]
  );

  // Ledger navigation & scope filter state
  const [ledgerSub, setLedgerSub] = useState<MoneyLedgerSubsectionId>('transactions');
  const [ledgerScope, setLedgerScope] = useState<'all' | MoneyFinanceScope>('all');

  // Account form state (explicit scope & currency)
  const [acctName, setAcctName] = useState('');
  const [acctScope, setAcctScope] = useState<MoneyFinanceScope>('personal');
  const [acctKind, setAcctKind] = useState<MoneyAccountKind>('bank');
  const [acctCurrency, setAcctCurrency] = useState(mp.primaryCurrencyCode);
  const [acctOpenBal, setAcctOpenBal] = useState('0');
  const [acctError, setAcctError] = useState<string | null>(null);
  const [acctFeedback, setAcctFeedback] = useState<string | null>(null);

  // Transaction form state (supports Add & Edit with explicit scope & currency)
  const [editingTxId, setEditingTxId] = useState<string | null>(null);
  const [editingTxDate, setEditingTxDate] = useState<string>(todayIso);
  const [txScope, setTxScope] = useState<MoneyFinanceScope>('personal');
  const [txDirection, setTxDirection] = useState<MoneyTxDirection>('expense');
  const [txStatus, setTxStatus] = useState<MoneyTxStatus>('paid');
  const [txAmount, setTxAmount] = useState('');
  const [txCurrency, setTxCurrency] = useState(mp.primaryCurrencyCode);
  const [txCategory, setTxCategory] = useState('Living');
  const [txAccountId, setTxAccountId] = useState<string>('');
  const [txToAccountId, setTxToAccountId] = useState<string>('');
  const [txNote, setTxNote] = useState('');
  const [txEssential, setTxEssential] = useState(true);
  const [txError, setTxError] = useState<string | null>(null);
  const [txFeedback, setTxFeedback] = useState<string | null>(null);

  // Commitment form state (explicit scope & currency)
  const [cmTitle, setCmTitle] = useState('');
  const [cmScope, setCmScope] = useState<MoneyFinanceScope>('personal');
  const [cmDirection, setCmDirection] = useState<MoneyTxDirection>('expense');
  const [cmCurrency, setCmCurrency] = useState(mp.primaryCurrencyCode);
  const [cmAmount, setCmAmount] = useState('');
  const [cmCadence, setCmCadence] = useState('30');
  const [cmCategory, setCmCategory] = useState('Bills');
  const [cmError, setCmError] = useState<string | null>(null);
  const [cmFeedback, setCmFeedback] = useState<string | null>(null);

  // Budget cap form state (explicit scope & currency)
  const [capScope, setCapScope] = useState<MoneyFinanceScope>('personal');
  const [capCurrency, setCapCurrency] = useState(mp.primaryCurrencyCode);
  const [capCategory, setCapCategory] = useState('');
  const [capAmount, setCapAmount] = useState('');
  const [capError, setCapError] = useState<string | null>(null);
  const [capFeedback, setCapFeedback] = useState<string | null>(null);

  const resetTxForm = () => {
    setEditingTxId(null);
    setEditingTxDate(todayIso);
    setTxAmount('');
    setTxNote('');
    setTxAccountId('');
    setTxToAccountId('');
    setTxError(null);
  };

  const startEditTx = (tx: MoneyTransaction) => {
    setEditingTxId(tx.id);
    setEditingTxDate(tx.dateStr);
    setTxScope(tx.scope);
    setTxDirection(tx.direction);
    setTxStatus(tx.status);
    setTxCurrency(tx.currencyCode);
    setTxAmount(formatMinorForInput(tx.amountMinor, tx.currencyCode));
    setTxCategory(tx.category);
    setTxAccountId(tx.accountId ?? '');
    setTxToAccountId(tx.toAccountId ?? '');
    setTxNote(tx.note);
    setTxEssential(Boolean(tx.isEssential));
    setTxError(null);
    setTxFeedback(null);
    setLedgerSub('transactions');
  };

  const scopedSummaries = useMemo(
    () =>
      computeLedgerSummariesByCurrency(
        mp,
        ledgerScope === 'all' ? null : ledgerScope,
        monthPrefix
      ),
    [mp, ledgerScope, monthPrefix]
  );

  const personalSummaries = useMemo(
    () => computeLedgerSummariesByCurrency(mp, 'personal', monthPrefix),
    [mp, monthPrefix]
  );
  const businessSummaries = useMemo(
    () => computeLedgerSummariesByCurrency(mp, 'business', monthPrefix),
    [mp, monthPrefix]
  );

  const budgetRows = useMemo(
    () => computeBudgetStatuses(mp, monthPrefix),
    [mp, monthPrefix]
  );

  const activeAccounts = mp.accounts.filter((a) => !a.archived);
  const selectedSourceAccount = activeAccounts.find((a) => a.id === txAccountId) ?? null;
  const accountCurrencyMismatch =
    selectedSourceAccount !== null && selectedSourceAccount.currencyCode !== txCurrency;
  const accountScopeMismatch =
    selectedSourceAccount !== null && selectedSourceAccount.scope !== txScope;

  const visibleTxs = mp.transactions.filter(
    (tx) => ledgerScope === 'all' || tx.scope === ledgerScope
  );
  const activeCommitmentsCount = mp.commitments.filter((c) => c.active).length;

  const primarySummary =
    overview.currencySummaries.find((s) => s.currencyCode === overview.primaryCurrency) ??
    overview.currencySummaries[0] ??
    null;

  const dueCommitments = mp.commitments.filter(
    (c) => c.active && (!c.nextDueDateStr || c.nextDueDateStr <= todayIso)
  );

  const needsDestinationAccount =
    txDirection === 'transfer' ||
    txDirection === 'owner_draw' ||
    txDirection === 'owner_contribution';

  return (
    <div className="min-w-0 space-y-4">
      {/* Pillar Header & Responsive Navigation */}
      <section className="cairn-card min-w-0 space-y-3">
        <div className="flex flex-col gap-2.5 sm:flex-row sm:items-start sm:justify-between">
          <div className="min-w-0 space-y-0.5">
            <div className="flex items-center gap-2">
              <Landmark className="h-5 w-5 shrink-0 text-[var(--ember-text)]" />
              <h1 className="font-display text-base font-semibold text-[var(--text)] sm:text-lg">
                Money & Venture Pillar
              </h1>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              {mp.primaryCurrencyCode} · Personal, Business & Learning
            </p>
          </div>
          <div className="flex shrink-0 items-center gap-2">
            <label htmlFor="money-primary-curr" className="sr-only">
              Primary currency
            </label>
            <select
              id="money-primary-curr"
              value={mp.primaryCurrencyCode}
              onChange={(e) => setMoneyPrimaryCurrency(e.target.value)}
              className="min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs font-semibold text-[var(--text)]"
            >
              {SUPPORTED_CURRENCIES.map((c) => (
                <option key={c.code} value={c.code}>
                  {c.code} ({c.symbol})
                </option>
              ))}
            </select>
            <button
              type="button"
              onClick={toggleMoneyPrivacyMask}
              aria-label={mp.privacyMasked ? 'Unmask financial numbers' : 'Mask financial numbers'}
              className={`inline-flex min-h-[40px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border px-2.5 text-xs font-semibold ${
                mp.privacyMasked
                  ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                  : 'border-[var(--line-strong)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
              }`}
            >
              {mp.privacyMasked ? <Eye className="h-3.5 w-3.5" /> : <EyeOff className="h-3.5 w-3.5" />}
              <span>{mp.privacyMasked ? 'Show' : 'Mask'}</span>
            </button>
          </div>
        </div>

        {/* 4 Primary Destinations: deliberate 2x2 grid on narrow phones, 4-column bar on >= 640px */}
        <nav
          className="grid grid-cols-2 gap-1.5 border-t border-[var(--line)] pt-3 sm:grid-cols-4"
          role="tablist"
          aria-label="Money workspace primary sections"
        >
          {MONEY_PRIMARY_SECTIONS.map((sec) => {
            const active = primarySection === sec.id;
            return (
              <button
                key={sec.id}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => selectMoneyTab(sec.defaultTab)}
                className={`relative flex min-h-[44px] min-w-0 flex-col items-center justify-center rounded-[var(--radius-ctrl)] border px-2 py-2 text-center text-xs font-semibold transition-colors ${
                  active
                    ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                <span className="truncate">{sec.label}</span>
                {active && (
                  <span
                    aria-hidden="true"
                    className="mt-1 h-0.5 w-8 rounded-full bg-[var(--ember)]"
                  />
                )}
              </button>
            );
          })}
        </nav>

        {/* Explicit Labeled Secondary Sub-Navigation (never swipe-only or cramped) */}
        {primarySection === 'ledger' && (
          <div className="space-y-1.5 border-t border-[var(--line)] pt-2.5">
            <p className="text-[11px] font-medium text-[var(--text-2)]">
              {secondaryHeaderLabel}
            </p>
            <div
              className="flex flex-wrap gap-1.5"
              role="tablist"
              aria-label="Ledger subsections"
            >
              {MONEY_LEDGER_SUBSECTIONS.map((sub) => {
                const active = ledgerSub === sub.id;
                const count =
                  sub.id === 'transactions'
                    ? mp.transactions.length
                    : sub.id === 'accounts'
                      ? activeAccounts.length
                      : sub.id === 'budgets'
                        ? mp.budgetCaps.length
                        : activeCommitmentsCount;
                return (
                  <button
                    key={sub.id}
                    type="button"
                    role="tab"
                    aria-selected={active}
                    onClick={() => setLedgerSub(sub.id)}
                    className={`min-h-[38px] rounded-[var(--radius-ctrl)] border px-2.5 py-1.5 text-xs font-semibold transition-colors ${
                      active
                        ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                        : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                    }`}
                  >
                    {sub.label} ({count})
                  </button>
                );
              })}
            </div>
          </div>
        )}

        {secondaryTabs.length > 0 && (
          <div className="space-y-1.5 border-t border-[var(--line)] pt-2.5">
            <p className="text-[11px] font-medium text-[var(--text-2)]">
              {secondaryHeaderLabel}
            </p>
            <div
              className="flex flex-wrap gap-1.5"
              role="tablist"
              aria-label={`${primarySection} subsections`}
            >
              {secondaryTabs.map((tab) => {
                const active = mp.activeTab === tab.id;
                return (
                  <button
                    key={tab.id}
                    type="button"
                    role="tab"
                    aria-selected={active}
                    onClick={() => selectMoneyTab(tab.id)}
                    className={`min-h-[38px] rounded-[var(--radius-ctrl)] border px-3 py-1.5 text-xs font-semibold transition-colors ${
                      active
                        ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                        : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                    }`}
                  >
                    {tab.label}
                  </button>
                );
              })}
            </div>
          </div>
        )}
      </section>

      {/* ==================== PRIMARY 1: OVERVIEW ==================== */}
      {mp.activeTab === 'overview' && (
        <div className="space-y-4">
          {/* 1. Personal vs Business Separation */}
          <section className="cairn-card space-y-2.5 border-[var(--ember)]/30">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <Layers className="h-4 w-4 shrink-0 text-[var(--ember-text)]" />
                <h2 className="font-display text-sm font-semibold text-[var(--text)]">
                  Personal vs Business ({mp.primaryCurrencyCode})
                </h2>
              </div>
              <span className="rounded-[var(--radius-small)] bg-[var(--surface-sunken)] px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
                Isolated
              </span>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              Personal runway and savings strictly exclude Business cash. Owner draws and deposits are tracked separately from income and expenses.
            </p>
            {(() => {
              const p =
                personalSummaries.find((s) => s.currencyCode === mp.primaryCurrencyCode) ?? null;
              const b =
                businessSummaries.find((s) => s.currencyCode === mp.primaryCurrencyCode) ?? null;
              return (
                <div className="grid grid-cols-1 gap-2 min-[360px]:grid-cols-2">
                  <div className="cairn-sunken min-w-0 space-y-0.5 p-3">
                    <p className="text-[11px] font-semibold text-[var(--text-2)]">Personal</p>
                    <p className="truncate font-mono-num text-base font-semibold text-[var(--text)]">
                      {formatMinor(
                        overview.personalPrimaryCashMinor,
                        mp.primaryCurrencyCode,
                        mp.privacyMasked,
                        true
                      )}
                    </p>
                    <p className="text-[11px] text-[var(--text)]">
                      Net:{' '}
                      {p
                        ? formatMinor(p.realizedNetProfitMinor, p.currencyCode, mp.privacyMasked)
                        : formatMinor(0, mp.primaryCurrencyCode, mp.privacyMasked)}
                    </p>
                    <p className="text-[10px] text-[var(--text-2)]">Settled cash excl. business</p>
                  </div>
                  <div className="cairn-sunken min-w-0 space-y-0.5 p-3">
                    <p className="text-[11px] font-semibold text-[var(--text-2)]">Business</p>
                    <p className="truncate font-mono-num text-base font-semibold text-[var(--text)]">
                      {formatMinor(
                        overview.businessPrimaryCashMinor,
                        mp.primaryCurrencyCode,
                        mp.privacyMasked,
                        true
                      )}
                    </p>
                    <p className="text-[11px] text-[var(--text)]">
                      Profit:{' '}
                      {b
                        ? formatMinor(b.realizedNetProfitMinor, b.currencyCode, mp.privacyMasked)
                        : formatMinor(0, mp.primaryCurrencyCode, mp.privacyMasked)}
                    </p>
                    <p className="text-[10px] text-[var(--text-2)]">
                      Owner draws:{' '}
                      {b
                        ? formatMinor(b.ownerDrawMinor, b.currencyCode, mp.privacyMasked)
                        : formatMinor(0, mp.primaryCurrencyCode, mp.privacyMasked)}
                    </p>
                  </div>
                </div>
              );
            })()}
          </section>

          {/* 2. Currency-Separated Cash & Net Summaries */}
          <div
            className={`grid grid-cols-1 gap-3 ${
              overview.currencySummaries.length > 1 ? 'md:grid-cols-2' : ''
            }`}
          >
            {overview.currencySummaries.map((sum) => {
              const converted =
                sum.currencyCode !== mp.primaryCurrencyCode
                  ? convertDisplayOnlyWithUserRate(
                      sum.liquidCashMinor,
                      sum.currencyCode,
                      mp.primaryCurrencyCode,
                      mp.optInFxRates
                    )
                  : null;
              return (
                <section key={sum.currencyCode} className="cairn-card min-w-0 space-y-2.5">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="font-mono-num text-xs font-bold uppercase tracking-wider text-[var(--ember-text)]">
                      {sum.currencyCode} Native Ledger ({monthPrefix})
                    </span>
                    <span className="text-[11px] text-[var(--text-2)]">Never blended</span>
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    <div className="cairn-sunken min-w-0 p-2.5">
                      <p className="text-[11px] text-[var(--text-2)]">Liquid Cash</p>
                      <p className="truncate font-mono-num text-sm font-semibold text-[var(--text)] sm:text-base">
                        {formatMinor(sum.liquidCashMinor, sum.currencyCode, mp.privacyMasked, true)}
                      </p>
                    </div>
                    <div className="cairn-sunken min-w-0 p-2.5">
                      <p className="text-[11px] text-[var(--text-2)]">Net Worth</p>
                      <p className="truncate font-mono-num text-sm font-semibold text-[var(--text)] sm:text-base">
                        {formatMinor(sum.netWorthMinor, sum.currencyCode, mp.privacyMasked, true)}
                      </p>
                    </div>
                    <div className="cairn-sunken min-w-0 p-2.5">
                      <p className="text-[11px] text-[var(--text-2)]">Received Income</p>
                      <p className="truncate font-mono-num text-sm font-semibold text-[var(--ok)]">
                        {formatMinor(sum.receivedIncomeMinor, sum.currencyCode, mp.privacyMasked)}
                      </p>
                      {sum.expectedIncomeMinor > 0 && (
                        <p className="font-mono-num text-[10px] text-[var(--text-2)]">
                          Expected: {formatMinor(sum.expectedIncomeMinor, sum.currencyCode, mp.privacyMasked)}
                        </p>
                      )}
                    </div>
                    <div className="cairn-sunken min-w-0 p-2.5">
                      <p className="text-[11px] text-[var(--text-2)]">Paid Expenses</p>
                      <p className="truncate font-mono-num text-sm font-semibold text-[var(--danger)]">
                        {formatMinor(sum.paidExpenseMinor, sum.currencyCode, mp.privacyMasked)}
                      </p>
                      {sum.committedExpenseMinor > 0 && (
                        <p className="font-mono-num text-[10px] text-[var(--text-2)]">
                          Committed: {formatMinor(sum.committedExpenseMinor, sum.currencyCode, mp.privacyMasked)}
                        </p>
                      )}
                    </div>
                  </div>
                  {converted && (
                    <p className="text-[11px] text-[var(--text-2)]">
                      Display estimate ({converted.rate.asOfDate} user FX):{' '}
                      <strong className="font-mono-num text-[var(--text)]">
                        {formatMinor(
                          converted.convertedMinor,
                          mp.primaryCurrencyCode,
                          mp.privacyMasked,
                          true
                        )}
                      </strong>
                    </p>
                  )}
                </section>
              );
            })}
          </div>

          {/* 3. Personal Financial Health Measures */}
          <section className="cairn-card space-y-2.5">
            <div className="flex items-center gap-2">
              <ShieldCheck className="h-4 w-4 shrink-0 text-[var(--ember-text)]" />
              <h2 className="font-display text-sm font-semibold text-[var(--text)]">
                Personal Financial Health
              </h2>
            </div>
            <div className="grid grid-cols-1 gap-2 min-[380px]:grid-cols-2">
              <div className="cairn-sunken space-y-1 p-3 text-xs">
                <p className="text-[11px] text-[var(--text-2)]">Emergency Runway</p>
                <p className="font-mono-num text-base font-semibold text-[var(--text)]">
                  {overview.runwayMonthsEstimate !== null
                    ? `${overview.runwayMonthsEstimate.toFixed(1)} mo`
                    : 'Insufficient data'}
                </p>
                <p className="text-[11px] text-[var(--text-2)]">
                  {overview.runwayMonthsEstimate !== null
                    ? `Personal cash ÷ essential monthly burn · Target ${mp.selfAssessment.emergencyRunwayTargetMonths} mo (${formatMinor(overview.emergencyFundTargetMinor, mp.selfAssessment.currencyCode, mp.privacyMasked)})`
                    : 'Set essential monthly expenses in Learn & Tools → Plan & Tools.'}
                </p>
              </div>
              <div className="cairn-sunken space-y-1 p-3 text-xs">
                <p className="text-[11px] text-[var(--text-2)]">Personal Savings Rate</p>
                <p className="font-mono-num text-base font-semibold text-[var(--text)]">
                  {overview.actualSavingsRatePercent !== null
                    ? `${overview.actualSavingsRatePercent.toFixed(0)}%`
                    : 'Insufficient data'}
                </p>
                <p className="text-[11px] text-[var(--text-2)]">
                  {overview.actualSavingsRatePercent !== null
                    ? `Personal net ÷ settled personal income · Target ${mp.selfAssessment.targetSavingsRatePercent}%`
                    : 'Log settled Personal income in Ledger to calculate.'}
                </p>
              </div>
            </div>
          </section>

          {/* 4. Due Commitments */}
          {dueCommitments.length > 0 && (
            <section className="cairn-card space-y-2 border-[var(--warn)]/40">
              <h2 className="font-display text-sm font-semibold text-[var(--text)]">
                Due Commitments ({dueCommitments.length})
              </h2>
              <div className="space-y-1.5">
                {dueCommitments.map((c) => (
                  <div
                    key={c.id}
                    className="cairn-sunken flex flex-wrap items-center justify-between gap-2 p-2.5 text-xs"
                  >
                    <div className="min-w-0">
                      <p className="font-semibold text-[var(--text)]">
                        {c.title} · <span className="capitalize">{c.scope}</span>
                      </p>
                      <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                        {formatMinor(c.amountMinor, c.currencyCode, mp.privacyMasked, true)} · due{' '}
                        {c.nextDueDateStr || todayIso}
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => logMoneyCommitmentNow(c.id)}
                      className="min-h-[36px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 py-1.5 text-xs font-semibold text-[var(--on-ember)]"
                    >
                      Log {c.direction === 'income' ? 'Received' : 'Paid'}
                    </button>
                  </div>
                ))}
              </div>
            </section>
          )}

          {/* 5. Next Useful Action */}
          <section className="cairn-card flex flex-wrap items-center justify-between gap-3">
            <div className="min-w-0 flex-1 space-y-0.5">
              <p className="text-[11px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
                Next Useful Step
              </p>
              <p className="text-sm font-medium text-[var(--text)]">
                {overview.nextSuggestedAction}
              </p>
            </div>
            <button
              type="button"
              onClick={() => {
                if (mp.accounts.length === 0 || overview.dueCommitmentsCount > 0) {
                  setLedgerSub(mp.accounts.length === 0 ? 'accounts' : 'commitments');
                  selectMoneyTab('ledger');
                } else if (mp.selfAssessment.monthlyEssentialExpenseMinor <= 0) {
                  selectMoneyTab('tools');
                } else if (overview.lessonsCompletedCount === 0) {
                  selectMoneyTab('learn');
                } else if (mp.ventures.length === 0) {
                  selectMoneyTab('models');
                } else {
                  selectMoneyTab('programs');
                }
              }}
              className="inline-flex min-h-[40px] shrink-0 items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3.5 text-xs font-semibold text-[var(--on-ember)]"
            >
              Take Step <ArrowRight className="h-3.5 w-3.5" />
            </button>
          </section>

          {/* 6. Compact Workspace Shortcuts (no duplicate numbers) */}
          <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-4">
            <button
              type="button"
              onClick={() => selectMoneyTab('learn')}
              className="cairn-card cairn-card-interactive min-w-0 text-left"
            >
              <p className="text-[11px] text-[var(--text-2)]">Lessons</p>
              <p className="font-mono-num mt-1 text-base font-semibold text-[var(--text)]">
                {overview.lessonsCompletedCount}/{overview.totalLessonsCount}
              </p>
              <p className="truncate text-[10px] text-[var(--ember-text)]">7 tracks →</p>
            </button>
            <button
              type="button"
              onClick={() => selectMoneyTab('programs')}
              className="cairn-card cairn-card-interactive min-w-0 text-left"
            >
              <p className="text-[11px] text-[var(--text-2)]">Programme</p>
              <p className="font-mono-num mt-1 text-base font-semibold text-[var(--text)]">
                {overview.activeProgrammeDone}/{overview.activeProgrammeTotal}
              </p>
              <p className="truncate text-[10px] text-[var(--ember-text)]">
                {overview.activeProgrammeTitle} →
              </p>
            </button>
            <button
              type="button"
              onClick={() => selectMoneyTab('ventures')}
              className="cairn-card cairn-card-interactive min-w-0 text-left"
            >
              <p className="text-[11px] text-[var(--text-2)]">Ventures</p>
              <p className="font-mono-num mt-1 text-base font-semibold text-[var(--text)]">
                {overview.activeVenturesCount}/{overview.maxActiveVentures} WIP
              </p>
              <p className="truncate text-[10px] text-[var(--ember-text)]">
                {overview.openLeadsCount} leads →
              </p>
            </button>
            <button
              type="button"
              onClick={() => selectMoneyTab('tools')}
              className="cairn-card cairn-card-interactive min-w-0 text-left"
            >
              <p className="text-[11px] text-[var(--text-2)]">Plan & Tools</p>
              <p className="font-mono-num mt-1 text-base font-semibold text-[var(--text)]">
                {mp.milestones.length} Goals
              </p>
              <p className="truncate text-[10px] text-[var(--ember-text)]">Calculators →</p>
            </button>
          </div>

          {primarySummary && primarySummary.liquidCashMinor < 0 && (
            <p className="text-xs text-[var(--danger)]">
              Liquid cash balance in {primarySummary.currencyCode} is negative — check overdrafts or unlogged opening balances in Ledger.
            </p>
          )}

          <p className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 py-2 text-[11px] text-[var(--text-2)]">
            {MONEY_NON_ADVISORY_NOTICE}
          </p>
        </div>
      )}

      {/* ==================== PRIMARY 2: LEDGER ==================== */}
      {mp.activeTab === 'ledger' && (
        <div className="space-y-4">
          {ledgerSub === 'transactions' && (
            <>
              {/* Scope Filter + Summary */}
              <section className="cairn-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h2 className="font-display text-sm font-semibold text-[var(--text)]">
                      Transactions & Cash Flow
                    </h2>
                    <p className="text-xs text-[var(--text-2)]">
                      Settled cash stays isolated from Expected/Committed, and Personal from Business.
                    </p>
                  </div>
                  <div className="flex flex-wrap gap-1.5" role="group" aria-label="Filter transactions by scope">
                    {(['all', 'personal', 'business'] as const).map((sc) => (
                      <button
                        key={sc}
                        type="button"
                        aria-pressed={ledgerScope === sc}
                        onClick={() => setLedgerScope(sc)}
                        className={`min-h-[36px] rounded-[var(--radius-ctrl)] border px-3 text-xs font-semibold capitalize ${
                          ledgerScope === sc
                            ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                            : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                        }`}
                      >
                        {sc}
                      </button>
                    ))}
                  </div>
                </div>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                  {scopedSummaries.map((s) => (
                    <div
                      key={s.currencyCode}
                      className="cairn-sunken flex flex-wrap justify-between gap-1.5 p-2.5 text-xs"
                    >
                      <span className="font-mono-num font-bold text-[var(--text)]">
                        {s.currencyCode} Cash:{' '}
                        {formatMinor(s.liquidCashMinor, s.currencyCode, mp.privacyMasked)}
                      </span>
                      <span className="font-mono-num text-[var(--text-2)]">
                        In {formatMinor(s.receivedIncomeMinor, s.currencyCode, mp.privacyMasked)} · Out{' '}
                        {formatMinor(s.paidExpenseMinor, s.currencyCode, mp.privacyMasked)}
                      </span>
                    </div>
                  ))}
                </div>
              </section>

              {/* Add / Edit Transaction Form */}
              <section
                className={`cairn-card space-y-3 ${
                  editingTxId ? 'border-[var(--ember)]' : ''
                }`}
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <h3 className="font-display text-sm font-semibold text-[var(--text)]">
                    {editingTxId ? 'Edit Transaction' : 'Record Transaction'}
                  </h3>
                  {editingTxId && (
                    <button
                      type="button"
                      onClick={resetTxForm}
                      className="min-h-[34px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] px-2.5 text-xs font-medium text-[var(--text-2)]"
                    >
                      Cancel Edit
                    </button>
                  )}
                </div>

                <div className="grid grid-cols-1 gap-2.5 min-[400px]:grid-cols-2 lg:grid-cols-3">
                  <div>
                    <label htmlFor="tx-scope" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                      Scope (explicit)
                    </label>
                    <select
                      id="tx-scope"
                      value={txScope}
                      onChange={(e) => setTxScope(e.target.value as MoneyFinanceScope)}
                      className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                    >
                      <option value="personal">Personal</option>
                      <option value="business">Business</option>
                    </select>
                  </div>
                  <div>
                    <label htmlFor="tx-direction" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                      Type
                    </label>
                    <select
                      id="tx-direction"
                      value={txDirection}
                      onChange={(e) => {
                        const dir = e.target.value as MoneyTxDirection;
                        setTxDirection(dir);
                        if (!editingTxId) {
                          setTxStatus(dir === 'income' ? 'received' : 'paid');
                        }
                      }}
                      className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                    >
                      <option value="expense">Expense</option>
                      <option value="income">Income</option>
                      <option value="transfer">Transfer</option>
                      <option value="owner_draw">Owner Draw</option>
                      <option value="owner_contribution">Owner Deposit</option>
                    </select>
                  </div>
                  <div>
                    <label htmlFor="tx-status" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                      Status
                    </label>
                    <select
                      id="tx-status"
                      value={txStatus}
                      onChange={(e) => setTxStatus(e.target.value as MoneyTxStatus)}
                      className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                    >
                      <option value="paid">Paid</option>
                      <option value="received">Received</option>
                      <option value="expected">Expected</option>
                      <option value="invoiced">Invoiced</option>
                      <option value="committed">Committed</option>
                      <option value="recurring_due">Recurring Due</option>
                      <option value="cancelled">Cancelled</option>
                    </select>
                  </div>
                  <div>
                    <label htmlFor="tx-currency" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                      Currency
                    </label>
                    <select
                      id="tx-currency"
                      value={txCurrency}
                      onChange={(e) => {
                        setTxCurrency(e.target.value);
                        setTxError(null);
                      }}
                      className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs text-[var(--text)]"
                    >
                      {SUPPORTED_CURRENCIES.map((c) => (
                        <option key={c.code} value={c.code}>
                          {c.code} ({c.symbol})
                        </option>
                      ))}
                    </select>
                  </div>
                  <div>
                    <label htmlFor="tx-amount" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                      Amount ({txCurrency})
                    </label>
                    <input
                      id="tx-amount"
                      type="text"
                      inputMode="decimal"
                      value={txAmount}
                      onChange={(e) => {
                        setTxAmount(e.target.value);
                        setTxError(null);
                      }}
                      placeholder="e.g. 1200"
                      className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs text-[var(--text)]"
                    />
                  </div>
                  <div>
                    <label htmlFor="tx-category" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                      Category
                    </label>
                    <input
                      id="tx-category"
                      type="text"
                      value={txCategory}
                      onChange={(e) => setTxCategory(e.target.value)}
                      placeholder="e.g. Living, Client Fee"
                      className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                    />
                  </div>
                  <div>
                    <label htmlFor="tx-account" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                      Source Account
                    </label>
                    <select
                      id="tx-account"
                      value={txAccountId}
                      onChange={(e) => setTxAccountId(e.target.value)}
                      className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                    >
                      <option value="">None (unassigned)</option>
                      {activeAccounts.map((a) => (
                        <option key={a.id} value={a.id}>
                          {a.name} · {a.scope} ({a.currencyCode})
                        </option>
                      ))}
                    </select>
                  </div>
                  {needsDestinationAccount && (
                    <div>
                      <label htmlFor="tx-to-account" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                        Destination Account
                      </label>
                      <select
                        id="tx-to-account"
                        value={txToAccountId}
                        onChange={(e) => setTxToAccountId(e.target.value)}
                        className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                      >
                        <option value="">None (optional)</option>
                        {activeAccounts.map((a) => (
                          <option key={a.id} value={a.id}>
                            {a.name} · {a.scope} ({a.currencyCode})
                          </option>
                        ))}
                      </select>
                    </div>
                  )}
                  <div className={needsDestinationAccount ? '' : 'min-[400px]:col-span-2 lg:col-span-2'}>
                    <label htmlFor="tx-note" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                      Note / Counterparty (optional)
                    </label>
                    <input
                      id="tx-note"
                      type="text"
                      value={txNote}
                      onChange={(e) => setTxNote(e.target.value)}
                      placeholder="Who or what was this for?"
                      className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                    />
                  </div>
                </div>

                {(accountCurrencyMismatch || accountScopeMismatch) && (
                  <div
                    role="alert"
                    className="rounded-[var(--radius-small)] border border-[var(--warn)]/50 bg-[var(--warn-soft)] px-3 py-2 text-xs text-[var(--text)]"
                  >
                    {accountCurrencyMismatch && (
                      <p>
                        Account currency ({selectedSourceAccount?.currencyCode}) differs from entry currency ({txCurrency}).
                      </p>
                    )}
                    {accountScopeMismatch && (
                      <p>
                        Account scope ({selectedSourceAccount?.scope}) differs from entry scope ({txScope}). Verify before saving.
                      </p>
                    )}
                  </div>
                )}

                {txError && (
                  <div
                    role="alert"
                    className="rounded-[var(--radius-small)] border border-[var(--danger)]/50 bg-[var(--danger-soft)] px-3 py-2 text-xs text-[var(--danger)]"
                  >
                    {txError}
                  </div>
                )}

                {txFeedback && (
                  <div
                    role="status"
                    className="rounded-[var(--radius-small)] border border-[var(--ok)]/50 bg-[var(--ok-soft)] px-3 py-2 text-xs text-[var(--ok)]"
                  >
                    {txFeedback}
                  </div>
                )}

                <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                  <label className="flex min-h-[36px] items-center gap-2 text-xs text-[var(--text-2)]">
                    <input
                      type="checkbox"
                      checked={txEssential}
                      onChange={(e) => setTxEssential(e.target.checked)}
                    />
                    Essential expense
                  </label>
                  <div className="flex flex-wrap items-center gap-2">
                    {(editingTxId || txAmount || txNote) && (
                      <button
                        type="button"
                        onClick={() => {
                          resetTxForm();
                          setTxFeedback(null);
                        }}
                        className="min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3.5 text-xs font-semibold text-[var(--text-2)]"
                      >
                        Cancel
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => {
                        const minor = parseToMinorUnits(txAmount, txCurrency);
                        if (minor === null || minor <= 0) {
                          setTxError(
                            `Enter a valid positive amount in ${txCurrency} (for example: 1200 or 45.50). Your input was kept.`
                          );
                          setTxFeedback(null);
                          return;
                        }
                        if (editingTxId) {
                          updateMoneyTransaction(editingTxId, {
                            dateStr: editingTxDate,
                            scope: txScope,
                            direction: txDirection,
                            status: txStatus,
                            amountMinor: minor,
                            currencyCode: txCurrency,
                            category: txCategory || 'General',
                            accountId: txAccountId || null,
                            toAccountId: needsDestinationAccount ? txToAccountId || null : null,
                            note: txNote,
                            isEssential: txEssential,
                          });
                          setTxFeedback(
                            `Updated ${txScope} ${txDirection.replace('_', ' ')} (${formatMinor(minor, txCurrency, mp.privacyMasked, true)}).`
                          );
                        } else {
                          addMoneyTransaction({
                            dateStr: todayIso,
                            scope: txScope,
                            direction: txDirection,
                            status: txStatus,
                            amountMinor: minor,
                            currencyCode: txCurrency,
                            category: txCategory || 'General',
                            accountId: txAccountId || null,
                            toAccountId: needsDestinationAccount ? txToAccountId || null : null,
                            note: txNote,
                            isEssential: txEssential,
                          });
                          setTxFeedback(
                            `Saved ${txScope} ${txDirection.replace('_', ' ')} (${formatMinor(minor, txCurrency, mp.privacyMasked, true)}).`
                          );
                        }
                        resetTxForm();
                      }}
                      className="min-h-[40px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-xs font-semibold text-[var(--on-ember)]"
                    >
                      {editingTxId ? 'Save Changes' : 'Save Entry'}
                    </button>
                  </div>
                </div>
              </section>

              {/* Transaction History */}
              <section className="cairn-card space-y-2.5">
                <h3 className="font-display text-sm font-semibold text-[var(--text)]">
                  History ({visibleTxs.length})
                </h3>
                {visibleTxs.length === 0 ? (
                  <p className="text-xs text-[var(--text-2)]">
                    No transactions in this scope yet. Record your first entry above.
                  </p>
                ) : (
                  <div className="space-y-2">
                    {visibleTxs.slice(0, 40).map((tx) => (
                      <div key={tx.id} className="cairn-sunken space-y-2 px-3 py-2.5 text-xs">
                        <div className="flex flex-wrap items-start justify-between gap-2">
                          <div className="min-w-0 flex-1">
                            <p className="truncate font-semibold text-[var(--text)]">
                              {tx.category} ·{' '}
                              <span className="capitalize">{tx.direction.replace('_', ' ')}</span>
                            </p>
                            <p className="text-[11px] text-[var(--text-2)]">
                              {tx.dateStr} · <span className="capitalize">{tx.scope}</span>
                              {tx.note ? ` · ${tx.note}` : ''}
                            </p>
                          </div>
                          <span className="shrink-0 font-mono-num font-semibold text-[var(--text)]">
                            {formatMinor(tx.amountMinor, tx.currencyCode, mp.privacyMasked, true)}
                          </span>
                        </div>
                        <div className="flex flex-wrap items-center gap-1.5">
                          <select
                            aria-label={`Status for ${tx.category}`}
                            value={tx.status}
                            onChange={(e) =>
                              updateMoneyTransactionStatus(tx.id, e.target.value as MoneyTxStatus)
                            }
                            className="min-h-[34px] rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2 text-[11px] text-[var(--text)]"
                          >
                            <option value="paid">paid</option>
                            <option value="received">received</option>
                            <option value="expected">expected</option>
                            <option value="invoiced">invoiced</option>
                            <option value="committed">committed</option>
                            <option value="recurring_due">recurring due</option>
                            <option value="cancelled">cancelled</option>
                          </select>
                          <button
                            type="button"
                            onClick={() => startEditTx(tx)}
                            className="inline-flex min-h-[34px] items-center gap-1 rounded-[var(--radius-small)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-[11px] font-medium text-[var(--text)]"
                          >
                            <Edit3 className="h-3 w-3" /> Edit
                          </button>
                          <button
                            type="button"
                            onClick={() => {
                              if (editingTxId === tx.id) resetTxForm();
                              deleteMoneyTransaction(tx.id);
                            }}
                            aria-label="Remove transaction"
                            className="min-h-[34px] rounded-[var(--radius-small)] bg-[var(--danger-soft)] px-2.5 text-[11px] font-medium text-[var(--danger)]"
                          >
                            Remove
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </section>
            </>
          )}

          {ledgerSub === 'accounts' && (
            <section className="cairn-card space-y-3">
              <div>
                <h2 className="font-display text-sm font-semibold text-[var(--text)]">
                  Accounts & Wallets ({activeAccounts.length} active)
                </h2>
                <p className="text-xs text-[var(--text-2)]">
                  Keep Personal and Business accounts strictly separated with their native currency.
                </p>
              </div>
              <div className="grid grid-cols-1 gap-2.5 min-[400px]:grid-cols-2 lg:grid-cols-3">
                <div className="min-[400px]:col-span-2 lg:col-span-1">
                  <label htmlFor="acct-name" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Account Name
                  </label>
                  <input
                    id="acct-name"
                    type="text"
                    value={acctName}
                    onChange={(e) => {
                      setAcctName(e.target.value);
                      setAcctError(null);
                    }}
                    placeholder="e.g. Checking, bKash, Cash"
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                  />
                </div>
                <div>
                  <label htmlFor="acct-scope" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Scope (explicit)
                  </label>
                  <select
                    id="acct-scope"
                    value={acctScope}
                    onChange={(e) => setAcctScope(e.target.value as MoneyFinanceScope)}
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                  >
                    <option value="personal">Personal</option>
                    <option value="business">Business</option>
                  </select>
                </div>
                <div>
                  <label htmlFor="acct-kind" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Account Type
                  </label>
                  <select
                    id="acct-kind"
                    value={acctKind}
                    onChange={(e) => setAcctKind(e.target.value as MoneyAccountKind)}
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                  >
                    <option value="bank">Bank</option>
                    <option value="mobile_wallet">Mobile Wallet</option>
                    <option value="cash">Cash</option>
                    <option value="card">Card</option>
                    <option value="asset">Asset</option>
                    <option value="liability">Liability</option>
                  </select>
                </div>
                <div>
                  <label htmlFor="acct-currency" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Currency
                  </label>
                  <select
                    id="acct-currency"
                    value={acctCurrency}
                    onChange={(e) => setAcctCurrency(e.target.value)}
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs text-[var(--text)]"
                  >
                    {SUPPORTED_CURRENCIES.map((c) => (
                      <option key={c.code} value={c.code}>
                        {c.code} ({c.symbol})
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label htmlFor="acct-opening" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Opening Balance ({acctCurrency})
                  </label>
                  <input
                    id="acct-opening"
                    type="text"
                    inputMode="decimal"
                    value={acctOpenBal}
                    onChange={(e) => {
                      setAcctOpenBal(e.target.value);
                      setAcctError(null);
                    }}
                    placeholder="0"
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs text-[var(--text)]"
                  />
                </div>
              </div>

              {acctError && (
                <div role="alert" className="rounded-[var(--radius-small)] border border-[var(--danger)]/50 bg-[var(--danger-soft)] px-3 py-2 text-xs text-[var(--danger)]">
                  {acctError}
                </div>
              )}
              {acctFeedback && (
                <div role="status" className="rounded-[var(--radius-small)] border border-[var(--ok)]/50 bg-[var(--ok-soft)] px-3 py-2 text-xs text-[var(--ok)]">
                  {acctFeedback}
                </div>
              )}

              <button
                type="button"
                aria-label="Add Account"
                onClick={() => {
                  if (!acctName.trim()) {
                    setAcctError('Enter an account name (for example: Checking, Cash Wallet, bKash).');
                    setAcctFeedback(null);
                    return;
                  }
                  const minor = parseToMinorUnits(acctOpenBal.trim() || '0', acctCurrency);
                  if (minor === null) {
                    setAcctError('Enter a valid numeric opening balance (use 0 if starting empty).');
                    setAcctFeedback(null);
                    return;
                  }
                  addMoneyAccount({
                    name: acctName,
                    scope: acctScope,
                    kind: acctKind,
                    currencyCode: acctCurrency,
                    openingBalanceMinor: minor,
                  });
                  setAcctFeedback(`Added ${acctScope} account "${acctName.trim()}" (${acctCurrency}).`);
                  setAcctName('');
                  setAcctOpenBal('0');
                  setAcctError(null);
                }}
                className="inline-flex min-h-[40px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-xs font-semibold text-[var(--on-ember)]"
              >
                <Plus className="h-3.5 w-3.5" /> Add Account
              </button>

              {mp.accounts.length === 0 ? (
                <p className="text-xs text-[var(--text-2)]">No accounts added yet.</p>
              ) : (
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-3">
                  {mp.accounts.map((a) => {
                    const bal = computeAccountBalanceMinor(a, mp.transactions);
                    return (
                      <div
                        key={a.id}
                        className={`cairn-sunken space-y-2 p-3 text-xs ${
                          a.archived ? 'opacity-60' : ''
                        }`}
                      >
                        <div className="flex items-start justify-between gap-2">
                          <div className="min-w-0">
                            <p className="truncate font-semibold text-[var(--text)]">{a.name}</p>
                            <p className="text-[11px] capitalize text-[var(--text-2)]">
                              {a.scope} · {a.kind.replace('_', ' ')}
                            </p>
                          </div>
                          <span className="shrink-0 font-mono-num font-semibold text-[var(--text)]">
                            {formatMinor(bal, a.currencyCode, mp.privacyMasked, true)}
                          </span>
                        </div>
                        <button
                          type="button"
                          onClick={() => archiveMoneyAccount(a.id)}
                          className="min-h-[32px] rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px] text-[var(--text-2)]"
                        >
                          {a.archived ? 'Restore' : 'Archive'}
                        </button>
                      </div>
                    );
                  })}
                </div>
              )}
            </section>
          )}

          {ledgerSub === 'budgets' && (
            <section className="cairn-card space-y-3">
              <div>
                <h2 className="font-display text-sm font-semibold text-[var(--text)]">
                  Monthly Budget Caps ({monthPrefix})
                </h2>
                <p className="text-xs text-[var(--text-2)]">
                  Explicit scope and currency — budget caps only measure matching settled expenses.
                </p>
              </div>
              <div className="grid grid-cols-1 gap-2.5 min-[400px]:grid-cols-2">
                <div>
                  <label htmlFor="cap-scope" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Scope (explicit)
                  </label>
                  <select
                    id="cap-scope"
                    value={capScope}
                    onChange={(e) => setCapScope(e.target.value as MoneyFinanceScope)}
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                  >
                    <option value="personal">Personal</option>
                    <option value="business">Business</option>
                  </select>
                </div>
                <div>
                  <label htmlFor="cap-currency" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Currency
                  </label>
                  <select
                    id="cap-currency"
                    value={capCurrency}
                    onChange={(e) => setCapCurrency(e.target.value)}
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs text-[var(--text)]"
                  >
                    {SUPPORTED_CURRENCIES.map((c) => (
                      <option key={c.code} value={c.code}>
                        {c.code} ({c.symbol})
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label htmlFor="cap-category" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Category
                  </label>
                  <input
                    id="cap-category"
                    type="text"
                    value={capCategory}
                    onChange={(e) => {
                      setCapCategory(e.target.value);
                      setCapError(null);
                    }}
                    placeholder="e.g. Dining, Software"
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                  />
                </div>
                <div>
                  <label htmlFor="cap-amount" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Monthly Cap ({capCurrency})
                  </label>
                  <input
                    id="cap-amount"
                    type="text"
                    inputMode="decimal"
                    value={capAmount}
                    onChange={(e) => {
                      setCapAmount(e.target.value);
                      setCapError(null);
                    }}
                    placeholder="e.g. 5000"
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs text-[var(--text)]"
                  />
                </div>
              </div>

              {capError && (
                <div role="alert" className="rounded-[var(--radius-small)] border border-[var(--danger)]/50 bg-[var(--danger-soft)] px-3 py-2 text-xs text-[var(--danger)]">
                  {capError}
                </div>
              )}
              {capFeedback && (
                <div role="status" className="rounded-[var(--radius-small)] border border-[var(--ok)]/50 bg-[var(--ok-soft)] px-3 py-2 text-xs text-[var(--ok)]">
                  {capFeedback}
                </div>
              )}

              <button
                type="button"
                onClick={() => {
                  if (!capCategory.trim()) {
                    setCapError('Enter a category name for this monthly budget cap.');
                    setCapFeedback(null);
                    return;
                  }
                  const minor = parseToMinorUnits(capAmount, capCurrency);
                  if (minor === null || minor <= 0) {
                    setCapError(`Enter a valid positive monthly cap amount in ${capCurrency}.`);
                    setCapFeedback(null);
                    return;
                  }
                  addMoneyBudgetCap({
                    scope: capScope,
                    category: capCategory,
                    currencyCode: capCurrency,
                    monthlyCapMinor: minor,
                  });
                  setCapFeedback(
                    `Saved ${capScope} budget cap for "${capCategory.trim()}" (${formatMinor(minor, capCurrency, mp.privacyMasked, true)}).`
                  );
                  setCapCategory('');
                  setCapAmount('');
                  setCapError(null);
                }}
                className="min-h-[40px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-xs font-semibold text-[var(--on-ember)]"
              >
                Save Budget Cap
              </button>

              {budgetRows.length === 0 ? (
                <p className="text-xs text-[var(--text-2)]">No monthly budget caps configured yet.</p>
              ) : (
                budgetRows.map((row) => (
                  <div key={row.cap.id} className="cairn-sunken space-y-1.5 p-3 text-xs">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="font-semibold text-[var(--text)]">
                        {row.cap.category} · <span className="capitalize">{row.cap.scope}</span>
                      </span>
                      <div className="flex items-center gap-2">
                        <span
                          className={`font-mono-num text-[11px] font-semibold ${
                            row.overBudget ? 'text-[var(--danger)]' : 'text-[var(--text-2)]'
                          }`}
                        >
                          {formatMinor(row.actualSpentMinor, row.cap.currencyCode, mp.privacyMasked)} /{' '}
                          {formatMinor(row.cap.monthlyCapMinor, row.cap.currencyCode, mp.privacyMasked, true)}
                        </span>
                        <button
                          type="button"
                          onClick={() => deleteMoneyBudgetCap(row.cap.id)}
                          aria-label={`Remove ${row.cap.category} budget cap`}
                          className="p-1 text-[var(--danger)]"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    </div>
                    <div className="h-1.5 overflow-hidden rounded-full bg-[var(--line)]">
                      <div
                        className="h-full rounded-full"
                        style={{
                          width: `${Math.min(100, Math.round(row.ratio * 100))}%`,
                          backgroundColor: row.overBudget ? 'var(--danger)' : 'var(--ember)',
                        }}
                      />
                    </div>
                  </div>
                ))
              )}
            </section>
          )}

          {ledgerSub === 'commitments' && (
            <section className="cairn-card space-y-3">
              <div>
                <h2 className="font-display text-sm font-semibold text-[var(--text)]">
                  Recurring Commitments & Retainers
                </h2>
                <p className="text-xs text-[var(--text-2)]">
                  Due items never auto-deduct cash; review and log them explicitly when settled.
                </p>
              </div>
              <div className="grid grid-cols-1 gap-2.5 min-[400px]:grid-cols-2">
                <div className="min-[400px]:col-span-2">
                  <label htmlFor="cm-title" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Title
                  </label>
                  <input
                    id="cm-title"
                    type="text"
                    value={cmTitle}
                    onChange={(e) => {
                      setCmTitle(e.target.value);
                      setCmError(null);
                    }}
                    placeholder="e.g. Apartment Rent, Hosting Retainer"
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                  />
                </div>
                <div>
                  <label htmlFor="cm-scope" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Scope (explicit)
                  </label>
                  <select
                    id="cm-scope"
                    value={cmScope}
                    onChange={(e) => setCmScope(e.target.value as MoneyFinanceScope)}
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                  >
                    <option value="personal">Personal</option>
                    <option value="business">Business</option>
                  </select>
                </div>
                <div>
                  <label htmlFor="cm-direction" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Direction
                  </label>
                  <select
                    id="cm-direction"
                    value={cmDirection}
                    onChange={(e) => setCmDirection(e.target.value as MoneyTxDirection)}
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                  >
                    <option value="expense">Bill / Expense</option>
                    <option value="income">Expected Income</option>
                  </select>
                </div>
                <div>
                  <label htmlFor="cm-currency" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Currency
                  </label>
                  <select
                    id="cm-currency"
                    value={cmCurrency}
                    onChange={(e) => setCmCurrency(e.target.value)}
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs text-[var(--text)]"
                  >
                    {SUPPORTED_CURRENCIES.map((c) => (
                      <option key={c.code} value={c.code}>
                        {c.code} ({c.symbol})
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label htmlFor="cm-amount" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Amount ({cmCurrency})
                  </label>
                  <input
                    id="cm-amount"
                    type="text"
                    inputMode="decimal"
                    value={cmAmount}
                    onChange={(e) => {
                      setCmAmount(e.target.value);
                      setCmError(null);
                    }}
                    placeholder="e.g. 15000"
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs text-[var(--text)]"
                  />
                </div>
                <div>
                  <label htmlFor="cm-cadence" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Repeat Every (Days)
                  </label>
                  <input
                    id="cm-cadence"
                    type="number"
                    min={1}
                    max={365}
                    value={cmCadence}
                    onChange={(e) => {
                      setCmCadence(e.target.value);
                      setCmError(null);
                    }}
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs text-[var(--text)]"
                  />
                </div>
                <div>
                  <label htmlFor="cm-category" className="mb-1 block text-[11px] font-medium text-[var(--text-2)]">
                    Category
                  </label>
                  <input
                    id="cm-category"
                    type="text"
                    value={cmCategory}
                    onChange={(e) => setCmCategory(e.target.value)}
                    placeholder="Bills"
                    className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs text-[var(--text)]"
                  />
                </div>
              </div>

              {cmError && (
                <div role="alert" className="rounded-[var(--radius-small)] border border-[var(--danger)]/50 bg-[var(--danger-soft)] px-3 py-2 text-xs text-[var(--danger)]">
                  {cmError}
                </div>
              )}
              {cmFeedback && (
                <div role="status" className="rounded-[var(--radius-small)] border border-[var(--ok)]/50 bg-[var(--ok-soft)] px-3 py-2 text-xs text-[var(--ok)]">
                  {cmFeedback}
                </div>
              )}

              <button
                type="button"
                aria-label="Add Commitment"
                onClick={() => {
                  if (!cmTitle.trim()) {
                    setCmError('Enter a title for this recurring commitment.');
                    setCmFeedback(null);
                    return;
                  }
                  const minor = parseToMinorUnits(cmAmount, cmCurrency);
                  if (minor === null || minor <= 0) {
                    setCmError(`Enter a valid positive amount in ${cmCurrency}.`);
                    setCmFeedback(null);
                    return;
                  }
                  const days = Number(cmCadence);
                  if (!Number.isInteger(days) || days < 1 || days > 365) {
                    setCmError('Enter a repeat interval between 1 and 365 days.');
                    setCmFeedback(null);
                    return;
                  }
                  addMoneyCommitment({
                    title: cmTitle,
                    scope: cmScope,
                    direction: cmDirection,
                    amountMinor: minor,
                    currencyCode: cmCurrency,
                    cadenceDays: days,
                    nextDueDateStr: todayIso,
                    category: cmCategory || 'Bills',
                    isEssential: true,
                  });
                  setCmFeedback(
                    `Added ${cmScope} commitment "${cmTitle.trim()}" (${formatMinor(minor, cmCurrency, mp.privacyMasked, true)} every ${days}d).`
                  );
                  setCmTitle('');
                  setCmAmount('');
                  setCmError(null);
                }}
                className="min-h-[40px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-xs font-semibold text-[var(--on-ember)]"
              >
                Add Recurring Commitment
              </button>

              {mp.commitments.length === 0 ? (
                <p className="text-xs text-[var(--text-2)]">No recurring commitments tracked yet.</p>
              ) : (
                mp.commitments.map((c) => (
                  <div key={c.id} className="cairn-sunken space-y-2 p-3 text-xs">
                    <div>
                      <p className="font-semibold text-[var(--text)]">
                        {c.title} · <span className="capitalize">{c.scope}</span>{' '}
                        {!c.active ? '(Paused)' : ''}
                      </p>
                      <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                        {formatMinor(c.amountMinor, c.currencyCode, mp.privacyMasked, true)} · every{' '}
                        {c.cadenceDays}d · due {c.nextDueDateStr}
                      </p>
                    </div>
                    <div className="flex flex-wrap gap-1.5">
                      {c.active && (
                        <button
                          type="button"
                          onClick={() => logMoneyCommitmentNow(c.id)}
                          className="inline-flex min-h-[34px] items-center gap-1 rounded-[var(--radius-small)] bg-[var(--ok-soft)] px-2.5 text-[11px] font-semibold text-[var(--ok)]"
                        >
                          <Check className="h-3 w-3" /> Log Due
                        </button>
                      )}
                      <button
                        type="button"
                        onClick={() => deactivateMoneyCommitment(c.id)}
                        className="min-h-[34px] rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2.5 text-[11px] text-[var(--text-2)]"
                      >
                        {c.active ? 'Pause' : 'Resume'}
                      </button>
                    </div>
                  </div>
                ))
              )}
            </section>
          )}
        </div>
      )}

      {/* ==================== PRIMARY 3: VENTURES & MODELS ==================== */}
      {mp.activeTab === 'ventures' && <MoneyVenturesSection />}
      {mp.activeTab === 'models' && <MoneyModelsSection />}

      {/* ==================== PRIMARY 4: LEARN & TOOLS ==================== */}
      {mp.activeTab === 'learn' && <MoneyLearnSection />}
      {mp.activeTab === 'programs' && <MoneyProgramsSection />}
      {mp.activeTab === 'tools' && <MoneyPlanAndToolsSection />}
    </div>
  );
};

export const MoneyHeaderChip: React.FC<{ onClick: () => void }> = ({ onClick }) => (
  <button
    type="button"
    onClick={onClick}
    className="inline-flex items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1 text-xs font-medium text-[var(--ember-text)]"
  >
    <Rocket className="h-3.5 w-3.5" /> Money Pillar
  </button>
);
