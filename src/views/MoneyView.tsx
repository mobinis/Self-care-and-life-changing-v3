import React, { useMemo, useState } from 'react';
import {
  ArrowRight,
  BookOpen,
  Briefcase,
  Calculator,
  Check,
  Compass,
  Eye,
  EyeOff,
  Landmark,
  Layers,
  ListChecks,
  Plus,
  Rocket,
  ShieldCheck,
  Trash2,
  Wallet,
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
  MoneyTabId,
  MoneyTxDirection,
  MoneyTxStatus,
} from '../types';

const MONEY_TABS: Array<{ id: MoneyTabId; label: string; icon: React.ComponentType<{ className?: string }> }> = [
  { id: 'overview', label: 'Overview', icon: Landmark },
  { id: 'ledger', label: 'Ledger & Cash', icon: Wallet },
  { id: 'learn', label: 'Learn', icon: BookOpen },
  { id: 'models', label: 'Models', icon: Compass },
  { id: 'programs', label: 'Programmes', icon: ListChecks },
  { id: 'ventures', label: 'Ventures', icon: Briefcase },
  { id: 'tools', label: 'Plan & Tools', icon: Calculator },
];

export const MoneyView: React.FC = () => {
  const {
    state,
    selectMoneyTab,
    toggleMoneyPrivacyMask,
    setMoneyPrimaryCurrency,
    addMoneyAccount,
    archiveMoneyAccount,
    addMoneyTransaction,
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

  const overview = useMemo(
    () => buildMoneyOverviewSummary(state, todayIso),
    [state, todayIso]
  );

  // Ledger state
  const [ledgerScope, setLedgerScope] = useState<'all' | MoneyFinanceScope>('all');

  // Account form
  const [acctName, setAcctName] = useState('');
  const [acctScope, setAcctScope] = useState<MoneyFinanceScope>('personal');
  const [acctKind, setAcctKind] = useState<MoneyAccountKind>('bank');
  const [acctCurrency, setAcctCurrency] = useState(mp.primaryCurrencyCode);
  const [acctOpenBal, setAcctOpenBal] = useState('');

  // Transaction form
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

  // Commitment form
  const [cmTitle, setCmTitle] = useState('');
  const [cmScope, setCmScope] = useState<MoneyFinanceScope>('personal');
  const [cmDirection, setCmDirection] = useState<MoneyTxDirection>('expense');
  const [cmAmount, setCmAmount] = useState('');
  const [cmCadence, setCmCadence] = useState('30');
  const [cmCategory, setCmCategory] = useState('Bills');

  // Budget cap form
  const [capScope, setCapScope] = useState<MoneyFinanceScope>('personal');
  const [capCategory, setCapCategory] = useState('');
  const [capAmount, setCapAmount] = useState('');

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
  const visibleTxs = mp.transactions.filter(
    (tx) => ledgerScope === 'all' || tx.scope === ledgerScope
  );

  const primarySummary =
    overview.currencySummaries.find((s) => s.currencyCode === overview.primaryCurrency) ??
    overview.currencySummaries[0] ??
    null;

  return (
    <div className="space-y-4">
      {/* Pillar Header */}
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="min-w-0 space-y-1">
            <div className="flex flex-wrap items-center gap-2">
              <Landmark className="h-5 w-5 text-[var(--ember-text)]" />
              <h1 className="font-display text-lg font-semibold text-[var(--text)]">
                Money, Skills & Venture Pillar
              </h1>
            </div>
            <p className="text-xs text-[var(--text-2)]">{MONEY_NON_ADVISORY_NOTICE}</p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <label htmlFor="money-primary-curr" className="sr-only">
              Primary currency
            </label>
            <select
              id="money-primary-curr"
              value={mp.primaryCurrencyCode}
              onChange={(e) => setMoneyPrimaryCurrency(e.target.value)}
              className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs font-semibold text-[var(--text)]"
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
              className={`inline-flex min-h-[36px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border px-3 text-xs font-semibold ${
                mp.privacyMasked
                  ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                  : 'border-[var(--line-strong)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
              }`}
            >
              {mp.privacyMasked ? <Eye className="h-3.5 w-3.5" /> : <EyeOff className="h-3.5 w-3.5" />}
              {mp.privacyMasked ? 'Unmask' : 'Mask'}
            </button>
          </div>
        </div>

        {/* 7-Tab Sub-Navigation */}
        <div
          className="flex flex-wrap gap-1.5 border-t border-[var(--line)] pt-3"
          role="tablist"
          aria-label="Money Pillar sections"
        >
          {MONEY_TABS.map((t) => {
            const Icon = t.icon;
            const active = mp.activeTab === t.id;
            return (
              <button
                key={t.id}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => selectMoneyTab(t.id)}
                className={`inline-flex min-h-[36px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border px-3 py-1.5 text-xs font-semibold transition-colors ${
                  active
                    ? 'border-[var(--ember)] bg-[var(--ember)] text-[var(--on-ember)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                <Icon className="h-3.5 w-3.5" />
                {t.label}
              </button>
            );
          })}
        </div>
      </section>

      {/* ==================== TAB 1: OVERVIEW ==================== */}
      {mp.activeTab === 'overview' && (
        <div className="space-y-4">
          {/* Next Suggested Action Banner */}
          <section className="cairn-card flex flex-wrap items-center justify-between gap-3 border-[var(--ember)]/40 bg-[var(--ember-soft)]/35">
            <div className="min-w-0 space-y-0.5">
              <p className="text-[11px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
                Next Honest Step
              </p>
              <p className="text-sm font-medium text-[var(--text)]">
                {overview.nextSuggestedAction}
              </p>
            </div>
            <button
              type="button"
              onClick={() => {
                if (mp.accounts.length === 0 || overview.dueCommitmentsCount > 0) {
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
              className="inline-flex min-h-[36px] shrink-0 items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3.5 text-xs font-semibold text-[var(--on-ember)]"
            >
              Take Step <ArrowRight className="h-3.5 w-3.5" />
            </button>
          </section>

          {/* Multi-Currency Cash & Net Worth (Strictly Unblended) */}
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
                <section key={sum.currencyCode} className="cairn-card space-y-2.5">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-mono-num text-xs font-bold uppercase tracking-wider text-[var(--ember-text)]">
                      {sum.currencyCode} Native Ledger ({monthPrefix})
                    </span>
                    <span className="text-[11px] text-[var(--text-2)]">Cash ≠ Net Worth</span>
                  </div>
                  <div
                    className={`grid grid-cols-2 gap-2 ${
                      overview.currencySummaries.length === 1 ? 'sm:grid-cols-4' : ''
                    }`}
                  >
                    <div className="cairn-sunken p-2.5">
                      <p className="text-[11px] text-[var(--text-2)]">Liquid Cash</p>
                      <p className="font-mono-num text-base font-semibold text-[var(--text)]">
                        {formatMinor(sum.liquidCashMinor, sum.currencyCode, mp.privacyMasked, true)}
                      </p>
                    </div>
                    <div className="cairn-sunken p-2.5">
                      <p className="text-[11px] text-[var(--text-2)]">Net Worth</p>
                      <p className="font-mono-num text-base font-semibold text-[var(--text)]">
                        {formatMinor(sum.netWorthMinor, sum.currencyCode, mp.privacyMasked, true)}
                      </p>
                    </div>
                    <div className="cairn-sunken p-2.5">
                      <p className="text-[11px] text-[var(--text-2)]">Received Income</p>
                      <p className="font-mono-num text-sm font-semibold text-[var(--ok)]">
                        {formatMinor(sum.receivedIncomeMinor, sum.currencyCode, mp.privacyMasked)}
                      </p>
                      {sum.expectedIncomeMinor > 0 && (
                        <p className="font-mono-num text-[10px] text-[var(--text-2)]">
                          Expected: {formatMinor(sum.expectedIncomeMinor, sum.currencyCode, mp.privacyMasked)}
                        </p>
                      )}
                    </div>
                    <div className="cairn-sunken p-2.5">
                      <p className="text-[11px] text-[var(--text-2)]">Paid Expenses</p>
                      <p className="font-mono-num text-sm font-semibold text-[var(--danger)]">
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
                      Display estimate ({converted.rate.asOfDate} FX):{' '}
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

          {/* Personal vs Business Profit + Resilience Runway */}
          <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
            <section className="cairn-card space-y-2.5">
              <div className="flex items-center gap-2">
                <ShieldCheck className="h-4 w-4 text-[var(--ember-text)]" />
                <h2 className="font-display text-sm font-semibold text-[var(--text)]">
                  Emergency Runway & Savings Rate
                </h2>
              </div>
              <div className="grid grid-cols-2 gap-2 text-xs">
                <div className="cairn-sunken p-2.5">
                  <p className="text-[11px] text-[var(--text-2)]">Liquid Runway</p>
                  <p className="font-mono-num text-base font-semibold text-[var(--text)]">
                    {overview.runwayMonthsEstimate !== null
                      ? `${overview.runwayMonthsEstimate.toFixed(1)} mo`
                      : 'Set burn in Tools'}
                  </p>
                  <p className="text-[10px] text-[var(--text-2)]">
                    Target: {mp.selfAssessment.emergencyRunwayTargetMonths} mo (
                    {formatMinor(
                      overview.emergencyFundTargetMinor,
                      mp.selfAssessment.currencyCode,
                      mp.privacyMasked
                    )}
                    )
                  </p>
                </div>
                <div className="cairn-sunken p-2.5">
                  <p className="text-[11px] text-[var(--text-2)]">Monthly Savings Rate</p>
                  <p className="font-mono-num text-base font-semibold text-[var(--text)]">
                    {overview.actualSavingsRatePercent !== null
                      ? `${overview.actualSavingsRatePercent.toFixed(0)}%`
                      : 'No income logged'}
                  </p>
                  <p className="text-[10px] text-[var(--text-2)]">
                    Target: {mp.selfAssessment.targetSavingsRatePercent}%
                  </p>
                </div>
              </div>
            </section>

            <section className="cairn-card space-y-2.5">
              <div className="flex items-center gap-2">
                <Layers className="h-4 w-4 text-[var(--ember-text)]" />
                <h2 className="font-display text-sm font-semibold text-[var(--text)]">
                  Personal vs Business Separation ({mp.primaryCurrencyCode})
                </h2>
              </div>
              {(() => {
                const p =
                  personalSummaries.find((s) => s.currencyCode === mp.primaryCurrencyCode) ??
                  personalSummaries[0];
                const b =
                  businessSummaries.find((s) => s.currencyCode === mp.primaryCurrencyCode) ??
                  businessSummaries[0];
                return (
                  <div className="grid grid-cols-2 gap-2 text-xs">
                    <div className="cairn-sunken p-2.5">
                      <p className="text-[11px] text-[var(--text-2)]">Personal Realized Net</p>
                      <p className="font-mono-num text-base font-semibold text-[var(--text)]">
                        {p
                          ? formatMinor(p.realizedNetProfitMinor, p.currencyCode, mp.privacyMasked)
                          : '0'}
                      </p>
                      <p className="text-[10px] text-[var(--text-2)]">Excludes owner draws</p>
                    </div>
                    <div className="cairn-sunken p-2.5">
                      <p className="text-[11px] text-[var(--text-2)]">Business Realized Profit</p>
                      <p className="font-mono-num text-base font-semibold text-[var(--text)]">
                        {b
                          ? formatMinor(b.realizedNetProfitMinor, b.currencyCode, mp.privacyMasked)
                          : '0'}
                      </p>
                      <p className="text-[10px] text-[var(--text-2)]">
                        Owner draws:{' '}
                        {b
                          ? formatMinor(b.ownerDrawMinor, b.currencyCode, mp.privacyMasked)
                          : '0'}
                      </p>
                    </div>
                  </div>
                );
              })()}
            </section>
          </div>

          {/* Due Commitments Quick Action */}
          {overview.dueCommitmentsCount > 0 && (
            <section className="cairn-card space-y-2 border-[var(--warn)]/40">
              <h2 className="font-display text-sm font-semibold text-[var(--text)]">
                Due Commitments ({overview.dueCommitmentsCount})
              </h2>
              <div className="space-y-1.5">
                {mp.commitments
                  .filter((c) => c.active && (!c.nextDueDateStr || c.nextDueDateStr <= todayIso))
                  .map((c) => (
                    <div key={c.id} className="cairn-sunken flex flex-wrap items-center justify-between gap-2 p-2.5 text-xs">
                      <div>
                        <p className="font-semibold text-[var(--text)]">
                          {c.title} · {c.scope}
                        </p>
                        <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                          {formatMinor(c.amountMinor, c.currencyCode, mp.privacyMasked, true)} · due {c.nextDueDateStr}
                        </p>
                      </div>
                      <button
                        type="button"
                        onClick={() => logMoneyCommitmentNow(c.id)}
                        className="rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 py-1.5 text-xs font-semibold text-[var(--on-ember)]"
                      >
                        Log {c.direction === 'income' ? 'Received' : 'Paid'}
                      </button>
                    </div>
                  ))}
              </div>
            </section>
          )}

          {/* Pillar Snapshot Tiles */}
          <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-4">
            <button
              type="button"
              onClick={() => selectMoneyTab('learn')}
              className="cairn-card cairn-card-interactive text-left"
            >
              <p className="text-[11px] text-[var(--text-2)]">Curriculum</p>
              <p className="font-mono-num mt-1 text-base font-semibold text-[var(--text)]">
                {overview.lessonsCompletedCount}/{overview.totalLessonsCount}
              </p>
              <p className="text-[10px] text-[var(--ember-text)]">7 tracks · 12 competencies →</p>
            </button>
            <button
              type="button"
              onClick={() => selectMoneyTab('programs')}
              className="cairn-card cairn-card-interactive text-left"
            >
              <p className="text-[11px] text-[var(--text-2)]">Active Programme</p>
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
              className="cairn-card cairn-card-interactive text-left"
            >
              <p className="text-[11px] text-[var(--text-2)]">Venture Portfolio</p>
              <p className="font-mono-num mt-1 text-base font-semibold text-[var(--text)]">
                {overview.activeVenturesCount}/{overview.maxActiveVentures} Active
              </p>
              <p className="text-[10px] text-[var(--ember-text)]">
                {overview.activeWeeklyHoursCommitted}h/wk · {overview.openLeadsCount} leads →
              </p>
            </button>
            <button
              type="button"
              onClick={() => selectMoneyTab('tools')}
              className="cairn-card cairn-card-interactive text-left"
            >
              <p className="text-[11px] text-[var(--text-2)]">Unit Economics</p>
              <p className="font-mono-num mt-1 text-base font-semibold text-[var(--text)]">
                {mp.milestones.length} Milestones
              </p>
              <p className="text-[10px] text-[var(--ember-text)]">
                Forecast & 10 Bias Audits →
              </p>
            </button>
          </div>

          {primarySummary && primarySummary.liquidCashMinor < 0 && (
            <p className="text-xs text-[var(--danger)]">
              Liquid cash balance in {primarySummary.currencyCode} is negative — check overdrafts or unlogged opening balances in Ledger.
            </p>
          )}
        </div>
      )}

      {/* ==================== TAB 2: LEDGER & CASH ==================== */}
      {mp.activeTab === 'ledger' && (
        <div className="space-y-4">
          {/* Scope Filter + Summary */}
          <section className="cairn-card space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <h2 className="font-display text-base font-semibold text-[var(--text)]">
                  Personal & Business Ledger
                </h2>
                <p className="text-xs text-[var(--text-2)]">
                  Received/Paid settled cash stays strictly separated from Expected/Committed, and Personal is isolated from Business.
                </p>
              </div>
              <div className="flex gap-1.5">
                {(['all', 'personal', 'business'] as const).map((sc) => (
                  <button
                    key={sc}
                    type="button"
                    onClick={() => setLedgerScope(sc)}
                    className={`min-h-[34px] rounded-[var(--radius-ctrl)] border px-3 text-xs font-semibold capitalize ${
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
                <div key={s.currencyCode} className="cairn-sunken flex flex-wrap justify-between gap-2 p-2.5 text-xs">
                  <span className="font-mono-num font-bold text-[var(--text)]">
                    {s.currencyCode} Cash: {formatMinor(s.liquidCashMinor, s.currencyCode, mp.privacyMasked)}
                  </span>
                  <span className="font-mono-num text-[var(--text-2)]">
                    In {formatMinor(s.receivedIncomeMinor, s.currencyCode, mp.privacyMasked)} · Out{' '}
                    {formatMinor(s.paidExpenseMinor, s.currencyCode, mp.privacyMasked)}
                  </span>
                </div>
              ))}
            </div>
          </section>

          {/* Accounts */}
          <section className="cairn-card space-y-3">
            <h3 className="font-display text-sm font-semibold text-[var(--text)]">
              Accounts & Wallets
            </h3>
            <div className="grid grid-cols-1 gap-1.5 sm:grid-cols-5">
              <input
                type="text"
                aria-label="Account name"
                value={acctName}
                onChange={(e) => setAcctName(e.target.value)}
                placeholder="Account name (e.g. bKash, Bank)..."
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
              />
              <select
                aria-label="Account scope"
                value={acctScope}
                onChange={(e) => setAcctScope(e.target.value as MoneyFinanceScope)}
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs"
              >
                <option value="personal">Personal</option>
                <option value="business">Business</option>
              </select>
              <select
                aria-label="Account kind"
                value={acctKind}
                onChange={(e) => setAcctKind(e.target.value as MoneyAccountKind)}
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs"
              >
                <option value="bank">Bank</option>
                <option value="mobile_wallet">Mobile Wallet</option>
                <option value="cash">Cash</option>
                <option value="card">Card</option>
                <option value="asset">Asset</option>
                <option value="liability">Liability</option>
              </select>
              <select
                aria-label="Account currency"
                value={acctCurrency}
                onChange={(e) => setAcctCurrency(e.target.value)}
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 font-mono-num text-xs"
              >
                {SUPPORTED_CURRENCIES.map((c) => (
                  <option key={c.code} value={c.code}>
                    {c.code}
                  </option>
                ))}
              </select>
              <div className="flex gap-1.5">
                <input
                  type="text"
                  inputMode="decimal"
                  aria-label="Opening balance"
                  value={acctOpenBal}
                  onChange={(e) => setAcctOpenBal(e.target.value)}
                  placeholder="Opening bal"
                  className="min-w-0 flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 font-mono-num text-xs"
                />
                <button
                  type="button"
                  aria-label="Add Account"
                  onClick={() => {
                    if (!acctName.trim()) return;
                    const minor = parseToMinorUnits(acctOpenBal || '0', acctCurrency) ?? 0;
                    addMoneyAccount({
                      name: acctName,
                      scope: acctScope,
                      kind: acctKind,
                      currencyCode: acctCurrency,
                      openingBalanceMinor: minor,
                    });
                    setAcctName('');
                    setAcctOpenBal('');
                  }}
                  className="inline-flex items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
                >
                  <Plus className="h-3.5 w-3.5" /> Add
                </button>
              </div>
            </div>

            {mp.accounts.length > 0 && (
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-3">
                {mp.accounts.map((a) => {
                  const bal = computeAccountBalanceMinor(a, mp.transactions);
                  return (
                    <div
                      key={a.id}
                      className={`cairn-sunken flex items-center justify-between gap-2 p-2.5 text-xs ${
                        a.archived ? 'opacity-55' : ''
                      }`}
                    >
                      <div className="min-w-0">
                        <p className="truncate font-semibold text-[var(--text)]">{a.name}</p>
                        <p className="text-[11px] capitalize text-[var(--text-2)]">
                          {a.scope} · {a.kind.replace('_', ' ')}
                        </p>
                      </div>
                      <div className="flex items-center gap-2">
                        <span className="font-mono-num font-semibold text-[var(--text)]">
                          {formatMinor(bal, a.currencyCode, mp.privacyMasked, true)}
                        </span>
                        <button
                          type="button"
                          onClick={() => archiveMoneyAccount(a.id)}
                          className="rounded border border-[var(--line)] px-2 py-0.5 text-[10px] text-[var(--text-2)]"
                        >
                          {a.archived ? 'Restore' : 'Archive'}
                        </button>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </section>

          {/* Add Transaction */}
          <section className="cairn-card space-y-3">
            <h3 className="font-display text-sm font-semibold text-[var(--text)]">
              Record Transaction (Settled or Expected/Committed)
            </h3>
            <div className="grid grid-cols-2 gap-1.5 sm:grid-cols-4 lg:grid-cols-6">
              <select
                aria-label="Transaction scope"
                value={txScope}
                onChange={(e) => setTxScope(e.target.value as MoneyFinanceScope)}
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs"
              >
                <option value="personal">Personal</option>
                <option value="business">Business</option>
              </select>
              <select
                aria-label="Transaction direction"
                value={txDirection}
                onChange={(e) => {
                  const dir = e.target.value as MoneyTxDirection;
                  setTxDirection(dir);
                  setTxStatus(dir === 'income' ? 'received' : 'paid');
                }}
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs"
              >
                <option value="expense">Expense</option>
                <option value="income">Income</option>
                <option value="transfer">Transfer</option>
                <option value="owner_draw">Owner Draw</option>
                <option value="owner_contribution">Owner Deposit</option>
              </select>
              <select
                aria-label="Transaction status"
                value={txStatus}
                onChange={(e) => setTxStatus(e.target.value as MoneyTxStatus)}
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs"
              >
                <option value="paid">Paid</option>
                <option value="received">Received</option>
                <option value="expected">Expected</option>
                <option value="invoiced">Invoiced</option>
                <option value="committed">Committed</option>
                <option value="recurring_due">Recurring Due</option>
              </select>
              <select
                aria-label="Transaction currency"
                value={txCurrency}
                onChange={(e) => setTxCurrency(e.target.value)}
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 font-mono-num text-xs"
              >
                {SUPPORTED_CURRENCIES.map((c) => (
                  <option key={c.code} value={c.code}>
                    {c.code}
                  </option>
                ))}
              </select>
              <input
                type="text"
                inputMode="decimal"
                aria-label="Transaction amount"
                value={txAmount}
                onChange={(e) => setTxAmount(e.target.value)}
                placeholder="Amount"
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num text-xs"
              />
              <input
                type="text"
                aria-label="Transaction category"
                value={txCategory}
                onChange={(e) => setTxCategory(e.target.value)}
                placeholder="Category"
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs"
              />
            </div>

            <div className="grid grid-cols-1 gap-1.5 sm:grid-cols-4">
              <select
                aria-label="Source account"
                value={txAccountId}
                onChange={(e) => setTxAccountId(e.target.value)}
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs"
              >
                <option value="">Source account (optional)</option>
                {activeAccounts.map((a) => (
                  <option key={a.id} value={a.id}>
                    {a.name} ({a.currencyCode})
                  </option>
                ))}
              </select>
              {(txDirection === 'transfer' ||
                txDirection === 'owner_draw' ||
                txDirection === 'owner_contribution') && (
                <select
                  aria-label="Destination account"
                  value={txToAccountId}
                  onChange={(e) => setTxToAccountId(e.target.value)}
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs"
                >
                  <option value="">Destination account (optional)</option>
                  {activeAccounts.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.name} ({a.currencyCode})
                    </option>
                  ))}
                </select>
              )}
              <input
                type="text"
                aria-label="Transaction note"
                value={txNote}
                onChange={(e) => setTxNote(e.target.value)}
                placeholder="Note or counterparty..."
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs"
              />
              <div className="flex items-center justify-between gap-2">
                <label className="flex items-center gap-1.5 text-xs text-[var(--text-2)]">
                  <input
                    type="checkbox"
                    checked={txEssential}
                    onChange={(e) => setTxEssential(e.target.checked)}
                  />
                  Essential
                </label>
                <button
                  type="button"
                  onClick={() => {
                    const minor = parseToMinorUnits(txAmount, txCurrency);
                    if (minor === null || minor <= 0) return;
                    addMoneyTransaction({
                      dateStr: todayIso,
                      scope: txScope,
                      direction: txDirection,
                      status: txStatus,
                      amountMinor: minor,
                      currencyCode: txCurrency,
                      category: txCategory || 'General',
                      accountId: txAccountId || null,
                      toAccountId: txToAccountId || null,
                      note: txNote,
                      isEssential: txEssential,
                    });
                    setTxAmount('');
                    setTxNote('');
                  }}
                  className="min-h-[34px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-xs font-semibold text-[var(--on-ember)]"
                >
                  Record Entry
                </button>
              </div>
            </div>

            {/* Transaction History */}
            <div className="space-y-1.5 border-t border-[var(--line)] pt-2">
              {visibleTxs.length === 0 ? (
                <p className="text-xs text-[var(--text-2)]">No transactions in this scope yet.</p>
              ) : (
                visibleTxs.slice(0, 30).map((tx) => (
                  <div key={tx.id} className="cairn-sunken flex flex-wrap items-center justify-between gap-2 px-3 py-2 text-xs">
                    <div className="min-w-0">
                      <p className="truncate font-semibold text-[var(--text)]">
                        {tx.category} · <span className="capitalize">{tx.direction.replace('_', ' ')}</span>{' '}
                        ({tx.scope})
                      </p>
                      <p className="text-[11px] text-[var(--text-2)]">
                        {tx.dateStr}
                        {tx.note ? ` · ${tx.note}` : ''}
                      </p>
                    </div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-mono-num font-semibold text-[var(--text)]">
                        {formatMinor(tx.amountMinor, tx.currencyCode, mp.privacyMasked, true)}
                      </span>
                      <select
                        aria-label={`Status for ${tx.category}`}
                        value={tx.status}
                        onChange={(e) =>
                          updateMoneyTransactionStatus(tx.id, e.target.value as MoneyTxStatus)
                        }
                        className="rounded border border-[var(--line)] bg-[var(--surface)] px-1.5 py-0.5 text-[11px]"
                      >
                        <option value="paid">paid</option>
                        <option value="received">received</option>
                        <option value="expected">expected</option>
                        <option value="invoiced">invoiced</option>
                        <option value="committed">committed</option>
                        <option value="recurring_due">recurring due</option>
                      </select>
                      <button
                        type="button"
                        onClick={() => deleteMoneyTransaction(tx.id)}
                        aria-label="Remove transaction"
                        className="rounded bg-[var(--danger-soft)] px-2 py-0.5 text-[11px] text-[var(--danger)]"
                      >
                        Remove
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>
          </section>

          {/* Commitments + Budget Caps */}
          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            <section className="cairn-card space-y-2.5">
              <h3 className="font-display text-sm font-semibold text-[var(--text)]">
                Recurring Commitments & Retainers
              </h3>
              <div className="grid grid-cols-2 gap-1.5 sm:grid-cols-5">
                <input
                  type="text"
                  aria-label="Commitment title"
                  value={cmTitle}
                  onChange={(e) => setCmTitle(e.target.value)}
                  placeholder="Title (e.g. Rent)..."
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs"
                />
                <select
                  aria-label="Commitment scope"
                  value={cmScope}
                  onChange={(e) => setCmScope(e.target.value as MoneyFinanceScope)}
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs"
                >
                  <option value="personal">Personal</option>
                  <option value="business">Business</option>
                </select>
                <select
                  aria-label="Commitment direction"
                  value={cmDirection}
                  onChange={(e) => setCmDirection(e.target.value as MoneyTxDirection)}
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs"
                >
                  <option value="expense">Bill</option>
                  <option value="income">Income</option>
                </select>
                <input
                  type="text"
                  inputMode="decimal"
                  aria-label="Commitment amount"
                  value={cmAmount}
                  onChange={(e) => setCmAmount(e.target.value)}
                  placeholder="Amount"
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 font-mono-num text-xs"
                />
                <button
                  type="button"
                  aria-label="Add Commitment"
                  onClick={() => {
                    if (!cmTitle.trim()) return;
                    const minor = parseToMinorUnits(cmAmount || '0', mp.primaryCurrencyCode) ?? 0;
                    addMoneyCommitment({
                      title: cmTitle,
                      scope: cmScope,
                      direction: cmDirection,
                      amountMinor: Math.max(0, minor),
                      currencyCode: mp.primaryCurrencyCode,
                      cadenceDays: Math.max(1, Number(cmCadence) || 30),
                      nextDueDateStr: todayIso,
                      category: cmCategory || 'Bills',
                      isEssential: true,
                    });
                    setCmTitle('');
                    setCmAmount('');
                  }}
                  className="rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-2.5 text-xs font-semibold text-[var(--on-primary)]"
                >
                  Add
                </button>
              </div>
              <div className="flex gap-2 text-[11px] text-[var(--text-2)]">
                <input
                  type="number"
                  min={1}
                  max={365}
                  aria-label="Cadence days"
                  value={cmCadence}
                  onChange={(e) => setCmCadence(e.target.value)}
                  className="w-20 rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1 font-mono-num text-xs"
                />
                <span className="self-center">days cadence</span>
                <input
                  type="text"
                  aria-label="Commitment category"
                  value={cmCategory}
                  onChange={(e) => setCmCategory(e.target.value)}
                  placeholder="Category"
                  className="flex-1 rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1 text-xs"
                />
              </div>
              {mp.commitments.map((c) => (
                <div key={c.id} className="cairn-sunken flex flex-wrap items-center justify-between gap-2 p-2 text-xs">
                  <div>
                    <p className="font-semibold text-[var(--text)]">
                      {c.title} {!c.active ? '(Paused)' : ''}
                    </p>
                    <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                      {formatMinor(c.amountMinor, c.currencyCode, mp.privacyMasked, true)} · every {c.cadenceDays}d · due {c.nextDueDateStr}
                    </p>
                  </div>
                  <div className="flex gap-1.5">
                    {c.active && (
                      <button
                        type="button"
                        onClick={() => logMoneyCommitmentNow(c.id)}
                        className="rounded bg-[var(--ok-soft)] px-2 py-1 text-[11px] font-semibold text-[var(--ok)]"
                      >
                        <Check className="inline h-3 w-3" /> Log Due
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => deactivateMoneyCommitment(c.id)}
                      className="rounded border border-[var(--line)] px-2 py-1 text-[11px] text-[var(--text-2)]"
                    >
                      {c.active ? 'Pause' : 'Resume'}
                    </button>
                  </div>
                </div>
              ))}
            </section>

            <section className="cairn-card space-y-2.5">
              <h3 className="font-display text-sm font-semibold text-[var(--text)]">
                Monthly Budget Caps ({monthPrefix})
              </h3>
              <div className="grid grid-cols-1 gap-1.5 sm:grid-cols-4">
                <select
                  aria-label="Budget cap scope"
                  value={capScope}
                  onChange={(e) => setCapScope(e.target.value as MoneyFinanceScope)}
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs"
                >
                  <option value="personal">Personal</option>
                  <option value="business">Business</option>
                </select>
                <input
                  type="text"
                  aria-label="Budget category"
                  value={capCategory}
                  onChange={(e) => setCapCategory(e.target.value)}
                  placeholder="Category (e.g. Dining)"
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs"
                />
                <input
                  type="text"
                  inputMode="decimal"
                  aria-label="Monthly cap amount"
                  value={capAmount}
                  onChange={(e) => setCapAmount(e.target.value)}
                  placeholder="Monthly cap"
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 font-mono-num text-xs"
                />
                <button
                  type="button"
                  onClick={() => {
                    if (!capCategory.trim()) return;
                    const minor = parseToMinorUnits(capAmount || '0', mp.primaryCurrencyCode) ?? 0;
                    if (minor <= 0) return;
                    addMoneyBudgetCap({
                      scope: capScope,
                      category: capCategory,
                      currencyCode: mp.primaryCurrencyCode,
                      monthlyCapMinor: minor,
                    });
                    setCapCategory('');
                    setCapAmount('');
                  }}
                  className="rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
                >
                  Add Cap
                </button>
              </div>
              {budgetRows.map((row) => (
                <div key={row.cap.id} className="cairn-sunken space-y-1 p-2.5 text-xs">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-semibold text-[var(--text)]">
                      {row.cap.category} ({row.cap.scope})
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
                        className="text-[var(--danger)]"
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
              ))}
            </section>
          </div>
        </div>
      )}

      {mp.activeTab === 'learn' && <MoneyLearnSection />}
      {mp.activeTab === 'models' && <MoneyModelsSection />}
      {mp.activeTab === 'programs' && <MoneyProgramsSection />}
      {mp.activeTab === 'ventures' && <MoneyVenturesSection />}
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
