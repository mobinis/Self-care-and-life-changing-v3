import React, { useState } from 'react';
import {
  Calculator,
  Check,
  Flag,
  Globe,
  LineChart,
  ShieldAlert,
  Sparkles,
} from 'lucide-react';
import {
  MONEY_BIAS_CHECKLIST,
  MONEY_NON_ADVISORY_NOTICE,
  SUPPORTED_CURRENCIES,
} from '../../engines/moneyCurriculumData';
import {
  computeEmergencyFundTargetMinor,
  computeForecast,
  computeUnitEconomics,
  formatMinor,
  parseToMinorUnits,
  sanitizeMoneyPillarState,
} from '../../engines/moneyPillarEngine';
import { useAppStore } from '../../store/AppStore';
import type { MoneyMilestone } from '../../types';

export const MoneyPlanAndToolsSection: React.FC = () => {
  const {
    state,
    saveMoneySelfAssessment,
    toggleMoneyBiasCheck,
    updateMoneyUnitEconomicsInputs,
    updateMoneyForecastInputs,
    addMoneyMilestone,
    toggleMoneyMilestoneAchieved,
    saveMoneyFxRate,
  } = useAppStore();

  const mp = sanitizeMoneyPillarState(state.moneyPillar);
  const sa = mp.selfAssessment;

  const [essBurnDraft, setEssBurnDraft] = useState(
    sa.monthlyEssentialExpenseMinor > 0
      ? String(Math.round(sa.monthlyEssentialExpenseMinor / 100))
      : ''
  );
  const [mindsetDraft, setMindsetDraft] = useState(sa.moneyMindsetNote);

  // Unit economics drafts
  const [uePrice, setUePrice] = useState('');
  const [ueVarCost, setUeVarCost] = useState('');
  const [ueFixed, setUeFixed] = useState('');
  const [ueMktg, setUeMktg] = useState('');
  const [ueCust, setUeCust] = useState(String(mp.unitEconomicsInputs.newCustomersPerMonth));
  const [ueLife, setUeLife] = useState(String(mp.unitEconomicsInputs.avgCustomerLifespanMonths));

  // Forecast drafts
  const [fcStart, setFcStart] = useState('');
  const [fcIncome, setFcIncome] = useState('');
  const [fcExpense, setFcExpense] = useState('');

  // Milestone form
  const [msTitle, setMsTitle] = useState('');
  const [msCat, setMsCat] = useState<MoneyMilestone['category']>('resilience');
  const [msAmount, setMsAmount] = useState('');
  const [msLinkRoadmap, setMsLinkRoadmap] = useState(true);

  // FX rate form
  const [fxFrom, setFxFrom] = useState('USD');
  const [fxTo, setFxTo] = useState(mp.primaryCurrencyCode);
  const [fxRate, setFxRate] = useState('');

  const ueResult = computeUnitEconomics(mp.unitEconomicsInputs);
  const forecastRows = computeForecast(mp.forecastInputs);
  const emergencyTargetMinor = computeEmergencyFundTargetMinor(sa);

  return (
    <div className="space-y-4">
      <div className="rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3.5 py-2.5 text-xs text-[var(--text-2)]">
        <strong className="text-[var(--text)]">Educational Disclaimer:</strong>{' '}
        {MONEY_NON_ADVISORY_NOTICE}
      </div>

      {/* Self-Assessment & Resilience Baseline */}
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Sparkles className="h-4 w-4 text-[var(--ember-text)]" />
            <h2 className="font-display text-base font-semibold text-[var(--text)]">
              Financial Self-Awareness & Resilience Baseline
            </h2>
          </div>
          <span className="font-mono-num text-xs font-semibold text-[var(--ember-text)]">
            Target Reserve: {formatMinor(emergencyTargetMinor, sa.currencyCode, mp.privacyMasked, true)}
          </span>
        </div>

        <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-4">
          {(
            [
              { key: 'awarenessLevel', label: 'Cash Awareness' },
              { key: 'budgetingConfidence', label: 'Budget Discipline' },
              { key: 'earningClarity', label: 'Earning Clarity' },
              { key: 'riskAwareness', label: 'Risk Awareness' },
            ] as const
          ).map((dim) => (
            <div key={dim.key} className="cairn-sunken flex items-center justify-between gap-2 p-2.5 text-xs">
              <span className="font-medium text-[var(--text)]">{dim.label}</span>
              <div className="flex gap-1">
                {[1, 2, 3, 4, 5].map((n) => (
                  <button
                    key={n}
                    type="button"
                    onClick={() => saveMoneySelfAssessment({ [dim.key]: n })}
                    className={`h-6 w-6 rounded font-mono-num text-[11px] font-semibold ${
                      sa[dim.key] === n
                        ? 'bg-[var(--ember)] text-[var(--on-ember)]'
                        : 'bg-[var(--surface)] text-[var(--text-2)]'
                    }`}
                  >
                    {n}
                  </button>
                ))}
              </div>
            </div>
          ))}
        </div>

        <div className="grid grid-cols-1 gap-2 sm:grid-cols-4">
          <div>
            <label htmlFor="sa-ess-burn" className="mb-1 block text-[11px] text-[var(--text-2)]">
              Essential Monthly Burn ({sa.currencyCode})
            </label>
            <input
              id="sa-ess-burn"
              type="text"
              inputMode="decimal"
              value={essBurnDraft}
              onChange={(e) => setEssBurnDraft(e.target.value)}
              placeholder="e.g. 25000"
              className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1.5 font-mono-num text-xs text-[var(--text)]"
            />
          </div>
          <div>
            <label htmlFor="sa-runway-mo" className="mb-1 block text-[11px] text-[var(--text-2)]">
              Target Runway (Months)
            </label>
            <input
              id="sa-runway-mo"
              type="number"
              min={1}
              max={36}
              value={sa.emergencyRunwayTargetMonths}
              onChange={(e) =>
                saveMoneySelfAssessment({
                  emergencyRunwayTargetMonths: Math.max(1, Math.min(36, Number(e.target.value) || 6)),
                })
              }
              className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1.5 font-mono-num text-xs text-[var(--text)]"
            />
          </div>
          <div>
            <label htmlFor="sa-savings-pct" className="mb-1 block text-[11px] text-[var(--text-2)]">
              Target Savings Rate (%)
            </label>
            <input
              id="sa-savings-pct"
              type="number"
              min={0}
              max={90}
              value={sa.targetSavingsRatePercent}
              onChange={(e) =>
                saveMoneySelfAssessment({
                  targetSavingsRatePercent: Math.max(0, Math.min(90, Number(e.target.value) || 0)),
                })
              }
              className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1.5 font-mono-num text-xs text-[var(--text)]"
            />
          </div>
          <div className="flex items-end">
            <button
              type="button"
              onClick={() => {
                const essMinor = parseToMinorUnits(essBurnDraft || '0', sa.currencyCode) ?? 0;
                saveMoneySelfAssessment({
                  monthlyEssentialExpenseMinor: Math.max(0, essMinor),
                  moneyMindsetNote: mindsetDraft,
                });
              }}
              className="min-h-[34px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
            >
              Save Baseline
            </button>
          </div>
        </div>
        <input
          type="text"
          aria-label="Personal money boundary or mindset rule"
          value={mindsetDraft}
          onChange={(e) => setMindsetDraft(e.target.value)}
          placeholder="Personal money boundary (e.g., never risk emergency cash on untested offers)..."
          className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
        />
      </section>

      {/* Unit Economics Calculator + 12-Month Forecast */}
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        <section className="cairn-card space-y-3">
          <div className="flex items-center gap-2">
            <Calculator className="h-4 w-4 text-[var(--ember-text)]" />
            <h3 className="font-display text-sm font-semibold text-[var(--text)]">
              Unit Economics & Margin Calculator
            </h3>
          </div>
          <div className="grid grid-cols-2 gap-2 text-xs">
            <input
              type="text"
              inputMode="decimal"
              aria-label="Offer price"
              value={uePrice}
              onChange={(e) => setUePrice(e.target.value)}
              placeholder={`Price (${mp.unitEconomicsInputs.currencyCode})`}
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num"
            />
            <input
              type="text"
              inputMode="decimal"
              aria-label="Direct variable cost"
              value={ueVarCost}
              onChange={(e) => setUeVarCost(e.target.value)}
              placeholder="Direct cost / unit"
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num"
            />
            <input
              type="text"
              inputMode="decimal"
              aria-label="Monthly fixed cost"
              value={ueFixed}
              onChange={(e) => setUeFixed(e.target.value)}
              placeholder="Monthly fixed tools"
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num"
            />
            <input
              type="text"
              inputMode="decimal"
              aria-label="Monthly marketing spend"
              value={ueMktg}
              onChange={(e) => setUeMktg(e.target.value)}
              placeholder="Monthly marketing"
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num"
            />
            <input
              type="number"
              min={0}
              aria-label="New customers per month"
              value={ueCust}
              onChange={(e) => setUeCust(e.target.value)}
              placeholder="New customers/mo"
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num"
            />
            <input
              type="number"
              min={1}
              aria-label="Avg customer lifespan months"
              value={ueLife}
              onChange={(e) => setUeLife(e.target.value)}
              placeholder="Lifespan (months)"
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num"
            />
          </div>
          <button
            type="button"
            onClick={() => {
              const curr = mp.unitEconomicsInputs.currencyCode;
              updateMoneyUnitEconomicsInputs({
                priceMinor: parseToMinorUnits(uePrice || '0', curr) ?? mp.unitEconomicsInputs.priceMinor,
                variableCostMinor: parseToMinorUnits(ueVarCost || '0', curr) ?? mp.unitEconomicsInputs.variableCostMinor,
                monthlyFixedCostMinor: parseToMinorUnits(ueFixed || '0', curr) ?? mp.unitEconomicsInputs.monthlyFixedCostMinor,
                monthlyMarketingSpendMinor: parseToMinorUnits(ueMktg || '0', curr) ?? mp.unitEconomicsInputs.monthlyMarketingSpendMinor,
                newCustomersPerMonth: Math.max(0, Number(ueCust) || 0),
                avgCustomerLifespanMonths: Math.max(1, Number(ueLife) || 1),
              });
            }}
            className="min-h-[34px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
          >
            Calculate Unit Economics
          </button>
          <div className="cairn-sunken grid grid-cols-2 gap-2 p-2.5 text-xs">
            <div>
              <span className="text-[var(--text-2)]">Contribution / unit:</span>{' '}
              <strong className="font-mono-num text-[var(--text)]">
                {formatMinor(ueResult.contributionMarginMinor, mp.unitEconomicsInputs.currencyCode, mp.privacyMasked, true)}
              </strong>
            </div>
            <div>
              <span className="text-[var(--text-2)]">Break-even units:</span>{' '}
              <strong className="font-mono-num text-[var(--text)]">
                {ueResult.breakEvenUnits !== null ? ueResult.breakEvenUnits.toFixed(1) : 'N/A'}
              </strong>
            </div>
            <div>
              <span className="text-[var(--text-2)]">CAC:</span>{' '}
              <strong className="font-mono-num text-[var(--text)]">
                {ueResult.cacMinor !== null
                  ? formatMinor(ueResult.cacMinor, mp.unitEconomicsInputs.currencyCode, mp.privacyMasked, true)
                  : 'N/A'}
              </strong>
            </div>
            <div>
              <span className="text-[var(--text-2)]">LTV : CAC:</span>{' '}
              <strong className="font-mono-num text-[var(--text)]">
                {ueResult.ltvToCacRatio !== null ? `${ueResult.ltvToCacRatio.toFixed(1)}x` : 'N/A'}
              </strong>
            </div>
          </div>
          <p className="text-[11px] text-[var(--text-2)]">{ueResult.note}</p>
        </section>

        {/* 12-Month Scenario Forecaster */}
        <section className="cairn-card space-y-3">
          <div className="flex items-center gap-2">
            <LineChart className="h-4 w-4 text-[var(--ember-text)]" />
            <h3 className="font-display text-sm font-semibold text-[var(--text)]">
              12-Month Cash Scenario Forecaster
            </h3>
          </div>
          <div className="grid grid-cols-3 gap-2 text-xs">
            <input
              type="text"
              inputMode="decimal"
              aria-label="Starting cash"
              value={fcStart}
              onChange={(e) => setFcStart(e.target.value)}
              placeholder="Start cash"
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num"
            />
            <input
              type="text"
              inputMode="decimal"
              aria-label="Expected monthly income"
              value={fcIncome}
              onChange={(e) => setFcIncome(e.target.value)}
              placeholder="Monthly income"
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num"
            />
            <input
              type="text"
              inputMode="decimal"
              aria-label="Expected monthly expense"
              value={fcExpense}
              onChange={(e) => setFcExpense(e.target.value)}
              placeholder="Monthly spend"
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num"
            />
          </div>
          <button
            type="button"
            onClick={() => {
              const curr = mp.forecastInputs.currencyCode;
              updateMoneyForecastInputs({
                startingCashMinor: parseToMinorUnits(fcStart || '0', curr) ?? mp.forecastInputs.startingCashMinor,
                monthlyIncomeMinor: parseToMinorUnits(fcIncome || '0', curr) ?? mp.forecastInputs.monthlyIncomeMinor,
                monthlyExpenseMinor: parseToMinorUnits(fcExpense || '0', curr) ?? mp.forecastInputs.monthlyExpenseMinor,
              });
            }}
            className="min-h-[34px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
          >
            Update Forecast
          </button>
          <div className="space-y-1">
            {[3, 6, 12]
              .map((idx) => forecastRows.find((r) => r.monthIndex === idx))
              .filter((r): r is NonNullable<typeof r> => Boolean(r))
              .map((row) => (
                <div key={row.monthIndex} className="cairn-sunken flex flex-wrap items-center justify-between gap-2 px-3 py-1.5 font-mono-num text-[11px]">
                  <span className="font-semibold text-[var(--text)]">M{row.monthIndex}</span>
                  <span className="text-[var(--warn)]">
                    Cons: {formatMinor(row.conservativeCashMinor, mp.forecastInputs.currencyCode, mp.privacyMasked)}
                  </span>
                  <span className="text-[var(--text)]">
                    Base: {formatMinor(row.baseCashMinor, mp.forecastInputs.currencyCode, mp.privacyMasked)}
                  </span>
                  <span className="text-[var(--ok)]">
                    Stretch: {formatMinor(row.stretchCashMinor, mp.forecastInputs.currencyCode, mp.privacyMasked)}
                  </span>
                </div>
              ))}
          </div>
        </section>
      </div>

      {/* Milestones & FX Reference Rates */}
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        <section className="cairn-card space-y-3">
          <div className="flex items-center gap-2">
            <Flag className="h-4 w-4 text-[var(--ember-text)]" />
            <h3 className="font-display text-sm font-semibold text-[var(--text)]">
              Financial & Venture Milestones
            </h3>
          </div>
          <div className="grid grid-cols-1 gap-1.5 sm:grid-cols-3">
            <input
              type="text"
              aria-label="Milestone title"
              value={msTitle}
              onChange={(e) => setMsTitle(e.target.value)}
              placeholder="e.g. 3-month emergency buffer..."
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
            />
            <select
              aria-label="Milestone category"
              value={msCat}
              onChange={(e) => setMsCat(e.target.value as MoneyMilestone['category'])}
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs text-[var(--text)]"
            >
              <option value="resilience">Resilience</option>
              <option value="income">First Income</option>
              <option value="venture">Venture</option>
              <option value="wealth">Wealth Education</option>
              <option value="learning">Learning</option>
            </select>
            <input
              type="text"
              inputMode="decimal"
              aria-label="Target amount"
              value={msAmount}
              onChange={(e) => setMsAmount(e.target.value)}
              placeholder="Target amount (optional)"
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num text-xs text-[var(--text)]"
            />
          </div>
          <div className="flex flex-wrap items-center justify-between gap-2">
            <label className="flex items-center gap-1.5 text-xs text-[var(--text-2)]">
              <input
                type="checkbox"
                checked={msLinkRoadmap}
                onChange={(e) => setMsLinkRoadmap(e.target.checked)}
              />
              Also add to Growth Roadmap goals
            </label>
            <button
              type="button"
              onClick={() => {
                if (!msTitle.trim()) return;
                const minor = msAmount.trim()
                  ? parseToMinorUnits(msAmount, mp.primaryCurrencyCode)
                  : null;
                addMoneyMilestone({
                  title: msTitle,
                  category: msCat,
                  targetAmountMinor: minor,
                  currencyCode: mp.primaryCurrencyCode,
                  targetDateStr: new Date().toISOString().slice(0, 10),
                  linkToRoadmap: msLinkRoadmap,
                });
                setMsTitle('');
                setMsAmount('');
              }}
              className="min-h-[34px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
            >
              Add Milestone
            </button>
          </div>
          <div className="space-y-1.5">
            {mp.milestones.map((m) => (
              <div key={m.id} className="cairn-sunken flex items-center justify-between gap-2 p-2 text-xs">
                <div className="min-w-0">
                  <p className="truncate font-semibold text-[var(--text)]">{m.title}</p>
                  <p className="text-[11px] text-[var(--text-2)]">
                    {m.category}
                    {m.targetAmountMinor !== null
                      ? ` · ${formatMinor(m.targetAmountMinor, m.currencyCode, mp.privacyMasked, true)}`
                      : ''}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => toggleMoneyMilestoneAchieved(m.id)}
                  className={`inline-flex items-center gap-1 rounded-[var(--radius-small)] px-2.5 py-1 text-[11px] font-semibold ${
                    m.achieved
                      ? 'bg-[var(--ok-soft)] text-[var(--ok)]'
                      : 'border border-[var(--line)] bg-[var(--surface)] text-[var(--text)]'
                  }`}
                >
                  <Check className="h-3 w-3" /> {m.achieved ? 'Achieved' : 'Mark Done'}
                </button>
              </div>
            ))}
          </div>
        </section>

        {/* Dated Opt-In FX Reference Rates */}
        <section className="cairn-card space-y-3">
          <div className="flex items-center gap-2">
            <Globe className="h-4 w-4 text-[var(--ember-text)]" />
            <h3 className="font-display text-sm font-semibold text-[var(--text)]">
              Dated FX Reference Rates (Display Estimates Only)
            </h3>
          </div>
          <p className="text-xs text-[var(--text-2)]">
            Native ledger balances always stay strictly separated by currency. Add optional manual FX rates for consolidated read-only Overview estimates.
          </p>
          <div className="flex flex-wrap gap-1.5">
            <select
              aria-label="From currency"
              value={fxFrom}
              onChange={(e) => setFxFrom(e.target.value)}
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs"
            >
              {SUPPORTED_CURRENCIES.map((c) => (
                <option key={c.code} value={c.code}>
                  {c.code}
                </option>
              ))}
            </select>
            <span className="self-center text-xs text-[var(--text-2)]">→</span>
            <select
              aria-label="To currency"
              value={fxTo}
              onChange={(e) => setFxTo(e.target.value)}
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs"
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
              aria-label="FX rate"
              value={fxRate}
              onChange={(e) => setFxRate(e.target.value)}
              placeholder="Rate (e.g. 120)"
              className="min-w-0 flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num text-xs"
            />
            <button
              type="button"
              onClick={() => {
                const r = Number(fxRate);
                if (!Number.isFinite(r) || r <= 0) return;
                saveMoneyFxRate({
                  fromCurrency: fxFrom,
                  toCurrency: fxTo,
                  rate: r,
                  asOfDate: new Date().toISOString().slice(0, 10),
                });
                setFxRate('');
              }}
              className="rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
            >
              Save Rate
            </button>
          </div>
          {mp.optInFxRates.map((r) => (
            <div key={r.id} className="cairn-sunken flex justify-between px-3 py-1.5 font-mono-num text-xs">
              <span>
                1 {r.fromCurrency} = {r.rate} {r.toCurrency}
              </span>
              <span className="text-[var(--text-2)]">as of {r.asOfDate}</span>
            </div>
          ))}
        </section>
      </div>

      {/* 10 Behavioural Bias Pre-Mortem Checklist */}
      <section className="cairn-card space-y-3">
        <div className="flex items-center gap-2">
          <ShieldAlert className="h-4 w-4 text-[var(--ember-text)]" />
          <h3 className="font-display text-sm font-semibold text-[var(--text)]">
            Behavioural Bias & Financial Decision Pre-Mortem (10 Checks)
          </h3>
        </div>
        <div className="grid grid-cols-1 gap-2 md:grid-cols-2">
          {MONEY_BIAS_CHECKLIST.map((b) => {
            const checked = sa.checkedBiases.includes(b.id);
            return (
              <button
                key={b.id}
                type="button"
                onClick={() => toggleMoneyBiasCheck(b.id)}
                className={`cairn-sunken flex items-start gap-2.5 p-3 text-left text-xs transition-colors ${
                  checked ? 'border-[var(--ember)] bg-[var(--ember-soft)]/50' : ''
                }`}
              >
                <span
                  className={`mt-0.5 flex h-4 w-4 shrink-0 items-center justify-center rounded border ${
                    checked
                      ? 'border-[var(--ember)] bg-[var(--ember)] text-[var(--on-ember)]'
                      : 'border-[var(--line-strong)] bg-[var(--surface)]'
                  }`}
                >
                  {checked && <Check className="h-3 w-3" />}
                </span>
                <div className="min-w-0 space-y-0.5">
                  <p className="font-semibold text-[var(--text)]">{b.label}</p>
                  <p className="text-[11px] text-[var(--text-2)]">Watch for: {b.warningSign}</p>
                  <p className="text-[11px] text-[var(--ember-text)]">Ask: {b.counterQuestion}</p>
                </div>
              </button>
            );
          })}
        </div>
      </section>
    </div>
  );
};
