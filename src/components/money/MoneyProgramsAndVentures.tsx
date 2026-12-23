import React, { useState } from 'react';
import {
  AlertTriangle,
  Briefcase,
  CalendarClock,
  Check,
  CheckCircle2,
  ClipboardList,
  Film,
  FolderKanban,
  Plus,
  Trash2,
  Users,
} from 'lucide-react';
import {
  MONEY_MODEL_METADATA,
  MONEY_PROGRAMMES,
  SUPPORTED_CURRENCIES,
} from '../../engines/moneyCurriculumData';
import {
  MONEY_VALIDATION_STAGE_META,
  computeActiveWeeklyVentureHours,
  evaluateOpportunityValidation,
  formatMinor,
  parseToMinorUnits,
  sanitizeMoneyPillarState,
  scoreOpportunity,
  ventureCountsTowardWip,
} from '../../engines/moneyPillarEngine';
import { MoneyOpportunityValidationPanel } from './MoneyOpportunityValidationPanel';
import { useAppStore } from '../../store/AppStore';
import type {
  MoneyContentStage,
  MoneyDeliveryStatus,
  MoneyLeadStage,
  MoneyVentureModelKind,
  MoneyVentureStatus,
} from '../../types';

export const MoneyProgramsSection: React.FC = () => {
  const {
    state,
    selectMoneyProgramme,
    toggleMoneyProgrammeMilestone,
    saveMoneyProgrammeRetro,
    scheduleMoneyFocusBlock,
    createMoneyVenture,
  } = useAppStore();
  const mp = sanitizeMoneyPillarState(state.moneyPillar);

  const activeProg =
    MONEY_PROGRAMMES.find((p) => p.id === mp.activePathwayId) ?? MONEY_PROGRAMMES[0];
  const progState = mp.programmeProgress[activeProg.id];
  const completedIds = progState?.completedMilestoneIds ?? [];

  const [noteDrafts, setNoteDrafts] = useState<Record<string, string>>({});
  const [retroClients, setRetroClients] = useState(
    String(progState?.retroClientsWon ?? 0)
  );
  const [retroRev, setRetroRev] = useState('');
  const [retroCurr, setRetroCurr] = useState(mp.primaryCurrencyCode);
  const [retroLessons, setRetroLessons] = useState(progState?.retroLessonsLearned ?? '');
  const [retroDecision, setRetroDecision] = useState(progState?.retroNextDecision ?? '');

  return (
    <div className="space-y-4">
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div>
            <h2 className="font-display text-base font-semibold text-[var(--text)]">
              Practical Execution Programmes
            </h2>
            <p className="text-xs text-[var(--text-2)]">
              Actionable step-by-step pathways from initial proof-of-work to real validation — configurable and never forced.
            </p>
          </div>
          <span className="font-mono-num rounded-[var(--radius-small)] bg-[var(--ember-soft)] px-2.5 py-1 text-xs font-semibold text-[var(--ember-text)]">
            {completedIds.length}/{activeProg.milestones.length} done
          </span>
        </div>

        <div className="flex flex-wrap gap-1.5">
          {MONEY_PROGRAMMES.map((prg) => {
            const active = prg.id === activeProg.id;
            const done = mp.programmeProgress[prg.id]?.completedMilestoneIds.length ?? 0;
            return (
              <button
                key={prg.id}
                type="button"
                onClick={() => selectMoneyProgramme(prg.id)}
                className={`min-h-[36px] rounded-[var(--radius-ctrl)] border px-3 py-1.5 text-left text-xs font-medium ${
                  active
                    ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                }`}
              >
                {prg.title}{' '}
                <span className="font-mono-num opacity-80">
                  ({done}/{prg.milestones.length})
                </span>
              </button>
            );
          })}
        </div>

        <div className="cairn-sunken space-y-2 p-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <p className="text-sm font-semibold text-[var(--text)]">
                {activeProg.title} · {activeProg.durationLabel}
              </p>
              <p className="text-xs text-[var(--text-2)]">{activeProg.summary}</p>
            </div>
            <button
              type="button"
              onClick={() =>
                createMoneyVenture({
                  name: activeProg.title.replace(/\s*\(.*?\)/g, ''),
                  modelKind: activeProg.recommendedModels[0] ?? 'freelancing_services',
                  currencyCode: mp.primaryCurrencyCode,
                  problemStatement: activeProg.summary,
                })
              }
              className="inline-flex min-h-[34px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
            >
              <Plus className="h-3.5 w-3.5" /> Create Venture from Path
            </button>
          </div>
          <p className="text-[11px] text-[var(--text-2)]">{activeProg.honestOutcomeNote}</p>
        </div>
      </section>

      <div className="space-y-2.5">
        {activeProg.milestones.map((ms) => {
          const done = completedIds.includes(ms.id);
          const existingNote = progState?.milestoneNotes[ms.id] ?? '';
          const draft = noteDrafts[ms.id] ?? existingNote;
          return (
            <div key={ms.id} className="cairn-card space-y-2.5">
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div className="min-w-0 space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-mono-num rounded-[var(--radius-small)] bg-[var(--surface-sunken)] px-2 py-0.5 text-[11px] font-semibold text-[var(--ember-text)]">
                      {ms.code} · {ms.windowLabel}
                    </span>
                    <h3 className="text-sm font-semibold text-[var(--text)]">{ms.title}</h3>
                  </div>
                  <p className="text-xs text-[var(--text-2)]">{ms.objective}</p>
                  <p className="text-[11px] text-[var(--text)]">
                    <strong>Verifiable deliverable:</strong> {ms.verifiableDeliverable}
                  </p>
                </div>
                <div className="flex flex-wrap gap-1.5">
                  <button
                    type="button"
                    onClick={() =>
                      scheduleMoneyFocusBlock(
                        `${ms.code}: ${ms.title}`,
                        ms.suggestedMinutes,
                        ms.id
                      )
                    }
                    className="inline-flex min-h-[34px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs font-medium text-[var(--text)]"
                  >
                    <CalendarClock className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                    Schedule {ms.suggestedMinutes}m
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      toggleMoneyProgrammeMilestone(activeProg.id, ms.id, draft)
                    }
                    className={`inline-flex min-h-[34px] items-center gap-1 rounded-[var(--radius-ctrl)] px-3 text-xs font-semibold ${
                      done
                        ? 'bg-[var(--ok-soft)] text-[var(--ok)]'
                        : 'bg-[var(--ember)] text-[var(--on-ember)]'
                    }`}
                  >
                    <Check className="h-3.5 w-3.5" />
                    {done ? 'Done ✓' : 'Mark Done'}
                  </button>
                </div>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <input
                  type="text"
                  aria-label={`Evidence note for ${ms.code}`}
                  value={draft}
                  onChange={(e) =>
                    setNoteDrafts((prev) => ({ ...prev, [ms.id]: e.target.value }))
                  }
                  placeholder="Optional evidence link / reflection note..."
                  className="min-w-0 flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
                />
              </div>
            </div>
          );
        })}
      </div>

      <section className="cairn-card space-y-3">
        <div className="flex items-center justify-between">
          <div>
            <h3 className="font-display text-sm font-semibold text-[var(--text)]">
              Honest End-of-Path Retrospective
            </h3>
            <p className="text-xs text-[var(--text-2)]">
              Supports 0-client / 0-revenue outcomes transparently so you choose continue, pivot, or stop cleanly.
            </p>
          </div>
          {progState?.retroCompleted && (
            <span className="inline-flex items-center gap-1 rounded-[var(--radius-small)] bg-[var(--ok-soft)] px-2.5 py-1 text-xs font-semibold text-[var(--ok)]">
              <CheckCircle2 className="h-3.5 w-3.5" /> Saved
            </span>
          )}
        </div>
        <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
          <div>
            <label htmlFor="retro-clients" className="mb-1 block text-[11px] text-[var(--text-2)]">
              Clients / Customers Won
            </label>
            <input
              id="retro-clients"
              type="number"
              min={0}
              value={retroClients}
              onChange={(e) => setRetroClients(e.target.value)}
              className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1.5 font-mono-num text-xs text-[var(--text)]"
            />
          </div>
          <div>
            <label htmlFor="retro-revenue" className="mb-1 block text-[11px] text-[var(--text-2)]">
              Realized Revenue
            </label>
            <input
              id="retro-revenue"
              type="text"
              inputMode="decimal"
              value={retroRev}
              onChange={(e) => setRetroRev(e.target.value)}
              placeholder="e.g. 15000"
              className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1.5 font-mono-num text-xs text-[var(--text)]"
            />
          </div>
          <div>
            <label htmlFor="retro-currency" className="mb-1 block text-[11px] text-[var(--text-2)]">
              Currency
            </label>
            <select
              id="retro-currency"
              value={retroCurr}
              onChange={(e) => setRetroCurr(e.target.value)}
              className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1.5 text-xs text-[var(--text)]"
            >
              {SUPPORTED_CURRENCIES.map((c) => (
                <option key={c.code} value={c.code}>
                  {c.code} ({c.symbol})
                </option>
              ))}
            </select>
          </div>
        </div>
        <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
          <textarea
            rows={2}
            aria-label="What actually worked or failed"
            value={retroLessons}
            onChange={(e) => setRetroLessons(e.target.value)}
            placeholder="What evidence did you observe? What worked or broke?"
            className="rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1.5 text-xs text-[var(--text)]"
          />
          <textarea
            rows={2}
            aria-label="Next honest decision"
            value={retroDecision}
            onChange={(e) => setRetroDecision(e.target.value)}
            placeholder="Next decision: double down, narrow niche, pivot offer, or pause..."
            className="rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1.5 text-xs text-[var(--text)]"
          />
        </div>
        <button
          type="button"
          onClick={() => {
            const minor = parseToMinorUnits(retroRev || '0', retroCurr) ?? 0;
            saveMoneyProgrammeRetro({
              programmeId: activeProg.id,
              clientsWon: Number(retroClients) || 0,
              revenueMinor: Math.max(0, minor),
              currencyCode: retroCurr,
              lessonsLearned: retroLessons,
              nextDecision: retroDecision,
            });
          }}
          className="min-h-[36px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-xs font-semibold text-[var(--on-ember)]"
        >
          Save Programme Retrospective
        </button>
      </section>
    </div>
  );
};

const VENTURE_STATUSES: MoneyVentureStatus[] = [
  'evaluating',
  'validating',
  'active',
  'paused',
  'retired',
];

const LEAD_STAGES: MoneyLeadStage[] = [
  'discovered',
  'contacted',
  'replied',
  'call',
  'proposal_sent',
  'won',
  'lost',
  'paused',
];

const DELIVERY_STATUSES: MoneyDeliveryStatus[] = [
  'scoped',
  'in_progress',
  'in_review',
  'revisions',
  'delivered',
  'completed',
];

const CONTENT_STAGES: MoneyContentStage[] = [
  'idea',
  'research',
  'script',
  'record',
  'edit',
  'review',
  'scheduled',
  'published',
  'retro',
];

export const MoneyVenturesSection: React.FC = () => {
  const {
    state,
    setMoneyMaxActiveVentures,
    selectMoneyVenture,
    createMoneyVenture,
    trySetMoneyVentureStatus,
    updateMoneyVentureScorecard,
    updateMoneyVentureOperations,
    deleteMoneyVenturePreservingLedger,
    addMoneyOffer,
    addMoneyLead,
    advanceMoneyLeadStage,
    convertMoneyWonLeadToDelivery,
    addMoneyClientDelivery,
    updateMoneyDeliveryStatus,
    logMoneyDeliveryToLedger,
    deleteMoneyDeliveryPreservingLedger,
    addMoneyPortfolioItem,
    addMoneyContentItem,
    updateMoneyContentStage,
    scheduleMoneyFocusBlock,
  } = useAppStore();

  const mp = sanitizeMoneyPillarState(state.moneyPillar);
  const activeCount = mp.ventures.filter((v) => ventureCountsTowardWip(v.status)).length;
  const activeWeeklyHours = computeActiveWeeklyVentureHours(mp);
  const selectedVenture =
    mp.ventures.find((v) => v.id === mp.selectedVentureId) ?? mp.ventures[0] ?? null;

  // WIP override prompt state
  const [wipModal, setWipModal] = useState<{
    ventureId: string;
    targetStatus: MoneyVentureStatus;
    activeNames: string[];
  } | null>(null);
  const [wipReason, setWipReason] = useState('');

  // Create venture form
  const [newName, setNewName] = useState('');
  const [newModel, setNewModel] = useState<MoneyVentureModelKind>('freelancing_services');
  const [newProblem, setNewProblem] = useState('');
  const [newHours, setNewHours] = useState('8');

  // Operations edit
  const [sopDraft, setSopDraft] = useState('');
  const [delegationDraft, setDelegationDraft] = useState('');
  const [hoursDraft, setHoursDraft] = useState('');

  // Offers form
  const [offerTitle, setOfferTitle] = useState('');
  const [offerTarget, setOfferTarget] = useState('');
  const [offerPrice, setOfferPrice] = useState('');

  // Lead form
  const [leadName, setLeadName] = useState('');
  const [leadChannel, setLeadChannel] = useState('LinkedIn / Direct');
  const [leadValue, setLeadValue] = useState('');

  // Delivery form
  const [delClient, setDelClient] = useState('');
  const [delTitle, setDelTitle] = useState('');
  const [delFee, setDelFee] = useState('');

  // Portfolio form
  const [pfTitle, setPfTitle] = useState('');
  const [pfKind, setPfKind] = useState<'sample' | 'case_study' | 'prototype' | 'template'>('sample');
  const [pfUrl, setPfUrl] = useState('');

  // Content form
  const [cntTitle, setCntTitle] = useState('');
  const [cntPlatform, setCntPlatform] = useState('Reels / Shorts');
  const [cntHook, setCntHook] = useState('');

  const handleStatusChange = (ventureId: string, targetStatus: MoneyVentureStatus) => {
    const res = trySetMoneyVentureStatus(ventureId, targetStatus);
    if (!res.allowed) {
      setWipReason('');
      setWipModal({
        ventureId,
        targetStatus,
        activeNames: res.activeVentureNames,
      });
    }
  };

  return (
    <div className="space-y-4">
      {/* Portfolio WIP & Capacity Guardrail */}
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="font-display text-base font-semibold text-[var(--text)]">
              Venture Portfolio & WIP Guardrails
            </h2>
            <p className="text-xs text-[var(--text-2)]">
              Explore broadly in Evaluating, validate cheaply, and cap simultaneous Active builds so execution stays deep.
            </p>
          </div>
          <div className="flex items-center gap-2">
            <span className="font-mono-num rounded-[var(--radius-small)] bg-[var(--surface-sunken)] px-2.5 py-1 text-xs font-semibold text-[var(--text)]">
              Active {activeCount}/{mp.maxActiveVentures} · {activeWeeklyHours}h/wk
            </span>
            <label htmlFor="wip-cap-select" className="sr-only">
              Max active ventures
            </label>
            <select
              id="wip-cap-select"
              value={mp.maxActiveVentures}
              onChange={(e) => setMoneyMaxActiveVentures(Number(e.target.value))}
              className="rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2 py-1 text-xs text-[var(--text)]"
            >
              {[1, 2, 3, 4, 5].map((n) => (
                <option key={n} value={n}>
                  Cap: {n} Active
                </option>
              ))}
            </select>
          </div>
        </div>

        {activeWeeklyHours > 35 && (
          <div className="flex items-start gap-2 rounded-[var(--radius-small)] border border-[var(--warn)] bg-[var(--warn-soft)] p-2.5 text-xs text-[var(--text)]">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-[var(--warn)]" />
            <span>
              Capacity warning: active ventures reserve <strong>{activeWeeklyHours}h/week</strong>. Trim scope or pause a venture to avoid burnout.
            </span>
          </div>
        )}

        {/* Create New Venture */}
        <div className="cairn-sunken space-y-2 p-3">
          <p className="text-xs font-semibold text-[var(--text)]">Start New Venture Idea (Evaluating)</p>
          <div className="grid grid-cols-1 gap-2 sm:grid-cols-4">
            <input
              type="text"
              aria-label="Venture name"
              value={newName}
              onChange={(e) => setNewName(e.target.value)}
              placeholder="Venture name..."
              className="rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1.5 text-xs text-[var(--text)]"
            />
            <select
              aria-label="Business model"
              value={newModel}
              onChange={(e) => setNewModel(e.target.value as MoneyVentureModelKind)}
              className="rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1.5 text-xs text-[var(--text)]"
            >
              {(Object.keys(MONEY_MODEL_METADATA) as MoneyVentureModelKind[]).map((k) => (
                <option key={k} value={k}>
                  {MONEY_MODEL_METADATA[k].label}
                </option>
              ))}
            </select>
            <input
              type="text"
              aria-label="Core customer problem"
              value={newProblem}
              onChange={(e) => setNewProblem(e.target.value)}
              placeholder="Problem solved..."
              className="rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1.5 text-xs text-[var(--text)]"
            />
            <div className="flex gap-1.5">
              <input
                type="number"
                min={1}
                max={80}
                aria-label="Weekly hours budget"
                value={newHours}
                onChange={(e) => setNewHours(e.target.value)}
                className="w-16 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2 py-1.5 font-mono-num text-xs text-[var(--text)]"
              />
              <button
                type="button"
                onClick={() => {
                  if (!newName.trim()) return;
                  createMoneyVenture({
                    name: newName,
                    modelKind: newModel,
                    currencyCode: mp.primaryCurrencyCode,
                    problemStatement: newProblem,
                    weeklyHoursBudget: Number(newHours) || 6,
                  });
                  setNewName('');
                  setNewProblem('');
                }}
                className="flex-1 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
              >
                Add Idea
              </button>
            </div>
          </div>
        </div>

        {/* Multi-Venture Switcher */}
        {mp.ventures.length > 0 && (
          <div className="flex flex-wrap gap-1.5">
            {mp.ventures.map((v) => {
              const selected = selectedVenture?.id === v.id;
              return (
                <button
                  key={v.id}
                  type="button"
                  onClick={() => {
                    selectMoneyVenture(v.id);
                    setSopDraft(v.systemsAndSopNote);
                    setDelegationDraft(v.delegationNote);
                    setHoursDraft(String(v.weeklyHoursBudget));
                  }}
                  className={`min-h-[34px] rounded-[var(--radius-ctrl)] border px-3 text-xs font-medium ${
                    selected
                      ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                      : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                  }`}
                >
                  {v.name} · <span className="capitalize">{v.status}</span>
                </button>
              );
            })}
          </div>
        )}
      </section>

      {selectedVenture ? (
        <>
          {/* Selected Venture Scorecard + Status + Operations */}
          <section className="cairn-card space-y-3">
            <div className="flex flex-wrap items-start justify-between gap-2">
              <div>
                <div className="flex items-center gap-2">
                  <Briefcase className="h-4 w-4 text-[var(--ember-text)]" />
                  <h3 className="font-display text-base font-semibold text-[var(--text)]">
                    {selectedVenture.name}
                  </h3>
                </div>
                <p className="text-xs text-[var(--text-2)]">
                  {MONEY_MODEL_METADATA[selectedVenture.modelKind]?.label} ·{' '}
                  {selectedVenture.weeklyHoursBudget}h/wk ·{' '}
                  {selectedVenture.problemStatement || 'Define buyer problem below'}
                </p>
              </div>
              <div className="flex flex-wrap items-center gap-1.5">
                {VENTURE_STATUSES.map((st) => (
                  <button
                    key={st}
                    type="button"
                    onClick={() => handleStatusChange(selectedVenture.id, st)}
                    className={`min-h-[32px] rounded-[var(--radius-small)] border px-2.5 text-[11px] font-semibold capitalize ${
                      selectedVenture.status === st
                        ? 'border-[var(--ember)] bg-[var(--ember)] text-[var(--on-ember)]'
                        : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                    }`}
                  >
                    {st}
                  </button>
                ))}
                <button
                  type="button"
                  onClick={() => deleteMoneyVenturePreservingLedger(selectedVenture.id)}
                  aria-label="Delete venture preserving ledger"
                  title="Delete venture (keeps historical transactions)"
                  className="inline-flex min-h-[32px] items-center gap-1 rounded-[var(--radius-small)] border border-[var(--danger)]/40 bg-[var(--danger-soft)] px-2.5 text-[11px] font-semibold text-[var(--danger)]"
                >
                  <Trash2 className="h-3.5 w-3.5" /> Remove
                </button>
              </div>
            </div>

            {(() => {
              const sc = selectedVenture.scorecard;
              const result = scoreOpportunity(sc);
              const nowDt = new Date();
              const todayLocal = `${nowDt.getFullYear()}-${String(nowDt.getMonth() + 1).padStart(2, '0')}-${String(nowDt.getDate()).padStart(2, '0')}`;
              const valSnap = evaluateOpportunityValidation(
                selectedVenture,
                mp.opportunityEvidence ?? [],
                mp.transactions,
                mp.leads,
                mp.deliveries,
                todayLocal
              );
              const factors: Array<{
                key:
                  | 'problemClarity'
                  | 'demandEvidence'
                  | 'skillFit'
                  | 'timeFeasibility'
                  | 'capitalRiskSafety'
                  | 'marginPotential';
                label: string;
              }> = [
                { key: 'problemClarity', label: 'Problem Clarity' },
                { key: 'demandEvidence', label: 'Demand Rating (self)' },
                { key: 'skillFit', label: 'Skill Fit' },
                { key: 'timeFeasibility', label: 'Time Feasibility' },
                { key: 'capitalRiskSafety', label: 'Low Capital Risk' },
                { key: 'marginPotential', label: 'Margin Potential' },
              ];
              return (
                <div className="space-y-3">
                  <div className="cairn-sunken space-y-2.5 p-3">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="text-xs font-semibold text-[var(--text)]">
                        6-Factor Self-Rated Attractiveness Rubric
                      </span>
                      <span className="font-mono-num rounded-[var(--radius-small)] bg-[var(--ember-soft)] px-2.5 py-0.5 text-xs font-semibold text-[var(--ember-text)]">
                        {result.totalScore}/100 self-rated · Stage:{' '}
                        {MONEY_VALIDATION_STAGE_META[valSnap.stage].label}
                      </span>
                    </div>
                    <p className="text-xs text-[var(--text-2)]">{result.recommendation}</p>
                    <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-3">
                      {factors.map((f) => (
                        <div key={f.key} className="flex items-center justify-between gap-2 rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2.5 py-1.5 text-xs">
                          <span className="text-[var(--text)]">{f.label}</span>
                          <div className="flex gap-1">
                            {[1, 2, 3, 4, 5].map((n) => (
                              <button
                                key={n}
                                type="button"
                                onClick={() =>
                                  updateMoneyVentureScorecard(selectedVenture.id, {
                                    [f.key]: n,
                                  })
                                }
                                className={`h-6 w-6 rounded text-[11px] font-mono-num font-semibold ${
                                  sc[f.key] === n
                                    ? 'bg-[var(--ember)] text-[var(--on-ember)]'
                                    : 'bg-[var(--surface-sunken)] text-[var(--text-2)]'
                                }`}
                              >
                                {n}
                              </button>
                            ))}
                          </div>
                        </div>
                      ))}
                    </div>
                    <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                      <input
                        type="text"
                        aria-label="Legacy evidence note (unverified)"
                        value={sc.evidenceNote}
                        onChange={(e) =>
                          updateMoneyVentureScorecard(selectedVenture.id, {
                            evidenceNote: e.target.value,
                          })
                        }
                        placeholder="Legacy note (unverified — does not validate)..."
                        className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2.5 py-1.5 text-xs text-[var(--text)]"
                      />
                      <input
                        type="text"
                        aria-label="Biggest risk"
                        value={sc.biggestRisk}
                        onChange={(e) =>
                          updateMoneyVentureScorecard(selectedVenture.id, {
                            biggestRisk: e.target.value,
                          })
                        }
                        placeholder="Biggest risk or assumption..."
                        className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2.5 py-1.5 text-xs text-[var(--text)]"
                      />
                      <input
                        type="text"
                        aria-label="Next cheap test"
                        value={sc.nextValidationTest}
                        onChange={(e) =>
                          updateMoneyVentureScorecard(selectedVenture.id, {
                            nextValidationTest: e.target.value,
                          })
                        }
                        placeholder="Next 7-day validation test..."
                        className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2.5 py-1.5 text-xs text-[var(--text)]"
                      />
                    </div>
                  </div>
                  <MoneyOpportunityValidationPanel venture={selectedVenture} mp={mp} />
                </div>
              );
            })()}

            {/* Operations, SOP & Delegation */}
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
              <input
                type="text"
                aria-label="SOP and systems checklist"
                value={sopDraft || selectedVenture.systemsAndSopNote}
                onChange={(e) => setSopDraft(e.target.value)}
                placeholder="Repeatable SOP / automation checklist..."
                className="rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1.5 text-xs text-[var(--text)]"
              />
              <input
                type="text"
                aria-label="Delegation or contractor plan"
                value={delegationDraft || selectedVenture.delegationNote}
                onChange={(e) => setDelegationDraft(e.target.value)}
                placeholder="Delegation / outsource boundary..."
                className="rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 py-1.5 text-xs text-[var(--text)]"
              />
              <div className="flex gap-1.5">
                <input
                  type="number"
                  min={1}
                  max={80}
                  aria-label="Venture weekly hours"
                  value={hoursDraft || String(selectedVenture.weeklyHoursBudget)}
                  onChange={(e) => setHoursDraft(e.target.value)}
                  className="w-20 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2 py-1.5 font-mono-num text-xs text-[var(--text)]"
                />
                <button
                  type="button"
                  onClick={() =>
                    updateMoneyVentureOperations(selectedVenture.id, {
                      systemsAndSopNote: sopDraft || selectedVenture.systemsAndSopNote,
                      delegationNote: delegationDraft || selectedVenture.delegationNote,
                      weeklyHoursBudget: Number(hoursDraft) || selectedVenture.weeklyHoursBudget,
                    })
                  }
                  className="flex-1 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
                >
                  Save Ops Plan
                </button>
              </div>
            </div>
          </section>

          {/* Offers + Leads + Deliveries Grid */}
          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            {/* Offers */}
            <section className="cairn-card space-y-3">
              <div className="flex items-center gap-2">
                <ClipboardList className="h-4 w-4 text-[var(--ember-text)]" />
                <h4 className="font-display text-sm font-semibold text-[var(--text)]">
                  Offer Designer
                </h4>
              </div>
              <div className="grid grid-cols-1 gap-1.5 sm:grid-cols-3">
                <input
                  type="text"
                  aria-label="Offer title"
                  value={offerTitle}
                  onChange={(e) => setOfferTitle(e.target.value)}
                  placeholder="Offer package..."
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
                />
                <input
                  type="text"
                  aria-label="Offer target customer"
                  value={offerTarget}
                  onChange={(e) => setOfferTarget(e.target.value)}
                  placeholder="Target buyer..."
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
                />
                <div className="flex gap-1.5">
                  <input
                    type="text"
                    inputMode="decimal"
                    aria-label="Offer price"
                    value={offerPrice}
                    onChange={(e) => setOfferPrice(e.target.value)}
                    placeholder="Price"
                    className="min-w-0 flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num text-xs text-[var(--text)]"
                  />
                  <button
                    type="button"
                    aria-label="Add Offer"
                    onClick={() => {
                      const minor = parseToMinorUnits(offerPrice || '0', selectedVenture.currencyCode) ?? 0;
                      if (!offerTitle.trim()) return;
                      addMoneyOffer({
                        ventureId: selectedVenture.id,
                        title: offerTitle,
                        targetCustomer: offerTarget || 'Creators / SMBs',
                        deliverables: 'Defined scope & revision cap',
                        turnaroundDays: 7,
                        revisionLimit: 2,
                        priceMinor: Math.max(0, minor),
                        currencyCode: selectedVenture.currencyCode,
                        estimatedCostMinor: 0,
                      });
                      setOfferTitle('');
                      setOfferPrice('');
                    }}
                    className="rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
                  >
                    Add
                  </button>
                </div>
              </div>
              <div className="space-y-1.5">
                {mp.offers
                  .filter((o) => o.ventureId === selectedVenture.id)
                  .map((o) => (
                    <div key={o.id} className="cairn-sunken flex items-center justify-between gap-2 p-2.5 text-xs">
                      <div className="min-w-0">
                        <p className="truncate font-semibold text-[var(--text)]">{o.title}</p>
                        <p className="truncate text-[11px] text-[var(--text-2)]">
                          {o.targetCustomer} · {o.turnaroundDays}d turnaround
                        </p>
                      </div>
                      <span className="font-mono-num shrink-0 font-semibold text-[var(--ember-text)]">
                        {formatMinor(o.priceMinor, o.currencyCode, mp.privacyMasked, true)}
                      </span>
                    </div>
                  ))}
              </div>
            </section>

            {/* Leads & Pipeline */}
            <section className="cairn-card space-y-3">
              <div className="flex items-center gap-2">
                <Users className="h-4 w-4 text-[var(--ember-text)]" />
                <h4 className="font-display text-sm font-semibold text-[var(--text)]">
                  Lead & Outreach Pipeline
                </h4>
              </div>
              <div className="grid grid-cols-1 gap-1.5 sm:grid-cols-3">
                <input
                  type="text"
                  aria-label="Lead name"
                  value={leadName}
                  onChange={(e) => setLeadName(e.target.value)}
                  placeholder="Lead / prospect..."
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
                />
                <input
                  type="text"
                  aria-label="Outreach channel"
                  value={leadChannel}
                  onChange={(e) => setLeadChannel(e.target.value)}
                  placeholder="Channel..."
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
                />
                <div className="flex gap-1.5">
                  <input
                    type="text"
                    inputMode="decimal"
                    aria-label="Lead estimated value"
                    value={leadValue}
                    onChange={(e) => setLeadValue(e.target.value)}
                    placeholder="Est. value"
                    className="min-w-0 flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num text-xs text-[var(--text)]"
                  />
                  <button
                    type="button"
                    aria-label="Add Lead"
                    onClick={() => {
                      if (!leadName.trim()) return;
                      const minor = parseToMinorUnits(leadValue || '0', selectedVenture.currencyCode) ?? 0;
                      addMoneyLead({
                        ventureId: selectedVenture.id,
                        name: leadName,
                        channel: leadChannel,
                        estimatedValueMinor: Math.max(0, minor),
                        currencyCode: selectedVenture.currencyCode,
                      });
                      setLeadName('');
                      setLeadValue('');
                    }}
                    className="rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
                  >
                    Add
                  </button>
                </div>
              </div>
              <div className="space-y-1.5">
                {mp.leads
                  .filter((l) => l.ventureId === selectedVenture.id)
                  .map((l) => (
                    <div key={l.id} className="cairn-sunken flex flex-wrap items-center justify-between gap-2 p-2.5 text-xs">
                      <div className="min-w-0">
                        <p className="truncate font-semibold text-[var(--text)]">{l.name}</p>
                        <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                          {l.channel} · {formatMinor(l.estimatedValueMinor, l.currencyCode, mp.privacyMasked, true)}
                        </p>
                      </div>
                      <div className="flex flex-wrap items-center gap-1.5">
                        <select
                          aria-label={`Stage for ${l.name}`}
                          value={l.stage}
                          onChange={(e) =>
                            advanceMoneyLeadStage(l.id, e.target.value as MoneyLeadStage)
                          }
                          className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2 py-1 text-[11px] text-[var(--text)]"
                        >
                          {LEAD_STAGES.map((st) => (
                            <option key={st} value={st}>
                              {st.replace('_', ' ')}
                            </option>
                          ))}
                        </select>
                        <button
                          type="button"
                          onClick={() => convertMoneyWonLeadToDelivery(l.id)}
                          className="rounded-[var(--radius-small)] bg-[var(--ok-soft)] px-2 py-1 text-[11px] font-semibold text-[var(--ok)]"
                        >
                          Won → Delivery
                        </button>
                      </div>
                    </div>
                  ))}
              </div>
            </section>
          </div>

          {/* Client Deliveries */}
          <section className="cairn-card space-y-3">
            <div className="flex items-center gap-2">
              <FolderKanban className="h-4 w-4 text-[var(--ember-text)]" />
              <h4 className="font-display text-sm font-semibold text-[var(--text)]">
                Client & Product Deliveries (Cash Logged Explicitly)
              </h4>
            </div>
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-4">
              <input
                type="text"
                aria-label="Client name"
                value={delClient}
                onChange={(e) => setDelClient(e.target.value)}
                placeholder="Client name..."
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
              />
              <input
                type="text"
                aria-label="Project title"
                value={delTitle}
                onChange={(e) => setDelTitle(e.target.value)}
                placeholder="Project deliverable..."
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
              />
              <input
                type="text"
                inputMode="decimal"
                aria-label="Agreed fee"
                value={delFee}
                onChange={(e) => setDelFee(e.target.value)}
                placeholder="Agreed fee"
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 font-mono-num text-xs text-[var(--text)]"
              />
              <button
                type="button"
                onClick={() => {
                  if (!delClient.trim() || !delTitle.trim()) return;
                  const minor = parseToMinorUnits(delFee || '0', selectedVenture.currencyCode) ?? 0;
                  addMoneyClientDelivery({
                    ventureId: selectedVenture.id,
                    clientName: delClient,
                    projectTitle: delTitle,
                    agreedFeeMinor: Math.max(0, minor),
                    currencyCode: selectedVenture.currencyCode,
                    deadlineDateStr: new Date().toISOString().slice(0, 10),
                  });
                  setDelClient('');
                  setDelTitle('');
                  setDelFee('');
                }}
                className="rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
              >
                Add Delivery
              </button>
            </div>
            <div className="space-y-2">
              {mp.deliveries
                .filter((d) => d.ventureId === selectedVenture.id)
                .map((d) => (
                  <div key={d.id} className="cairn-sunken flex flex-wrap items-center justify-between gap-2 p-2.5 text-xs">
                    <div className="min-w-0">
                      <p className="truncate font-semibold text-[var(--text)]">
                        {d.projectTitle} · {d.clientName}
                      </p>
                      <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                        Fee: {formatMinor(d.agreedFeeMinor, d.currencyCode, mp.privacyMasked, true)} · Status: {d.status.replace('_', ' ')}
                      </p>
                    </div>
                    <div className="flex flex-wrap items-center gap-1.5">
                      <select
                        aria-label={`Status for ${d.projectTitle}`}
                        value={d.status}
                        onChange={(e) =>
                          updateMoneyDeliveryStatus(d.id, e.target.value as MoneyDeliveryStatus)
                        }
                        className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2 py-1 text-[11px] text-[var(--text)]"
                      >
                        {DELIVERY_STATUSES.map((st) => (
                          <option key={st} value={st}>
                            {st.replace('_', ' ')}
                          </option>
                        ))}
                      </select>
                      <button
                        type="button"
                        onClick={() => logMoneyDeliveryToLedger(d.id, 'invoiced')}
                        className="rounded-[var(--radius-small)] border border-[var(--line-strong)] bg-[var(--surface)] px-2 py-1 text-[11px] font-medium text-[var(--text)]"
                      >
                        Log Invoiced
                      </button>
                      <button
                        type="button"
                        onClick={() => logMoneyDeliveryToLedger(d.id, 'received')}
                        className="rounded-[var(--radius-small)] bg-[var(--ok-soft)] px-2 py-1 text-[11px] font-semibold text-[var(--ok)]"
                      >
                        Log Paid
                      </button>
                      <button
                        type="button"
                        onClick={() =>
                          scheduleMoneyFocusBlock(`Deliver: ${d.projectTitle}`, 60, d.id)
                        }
                        className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2 py-1 text-[11px] text-[var(--text)]"
                      >
                        Schedule
                      </button>
                      <button
                        type="button"
                        onClick={() => deleteMoneyDeliveryPreservingLedger(d.id)}
                        className="rounded-[var(--radius-small)] bg-[var(--danger-soft)] px-2 py-1 text-[11px] font-semibold text-[var(--danger)]"
                      >
                        Delete (Keep Ledger)
                      </button>
                    </div>
                  </div>
                ))}
            </div>
          </section>

          {/* Portfolio Proof + Content Pipeline */}
          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            <section className="cairn-card space-y-2.5">
              <h4 className="font-display text-sm font-semibold text-[var(--text)]">
                Portfolio & Proof Assets
              </h4>
              <div className="grid grid-cols-1 gap-1.5 sm:grid-cols-3">
                <input
                  type="text"
                  aria-label="Proof title"
                  value={pfTitle}
                  onChange={(e) => setPfTitle(e.target.value)}
                  placeholder="Sample / case study..."
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
                />
                <select
                  aria-label="Proof kind"
                  value={pfKind}
                  onChange={(e) =>
                    setPfKind(e.target.value as 'sample' | 'case_study' | 'prototype' | 'template')
                  }
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs text-[var(--text)]"
                >
                  <option value="sample">Sample</option>
                  <option value="case_study">Case Study</option>
                  <option value="prototype">Prototype</option>
                  <option value="template">Template</option>
                </select>
                <div className="flex gap-1.5">
                  <input
                    type="text"
                    aria-label="Reference or link"
                    value={pfUrl}
                    onChange={(e) => setPfUrl(e.target.value)}
                    placeholder="Ref / link..."
                    className="min-w-0 flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs text-[var(--text)]"
                  />
                  <button
                    type="button"
                    aria-label="Add Proof Asset"
                    onClick={() => {
                      if (!pfTitle.trim()) return;
                      addMoneyPortfolioItem({
                        ventureId: selectedVenture.id,
                        title: pfTitle,
                        kind: pfKind,
                        formatOrStack: MONEY_MODEL_METADATA[selectedVenture.modelKind]?.label ?? '',
                        urlOrRef: pfUrl,
                      });
                      setPfTitle('');
                      setPfUrl('');
                    }}
                    className="rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
                  >
                    Add
                  </button>
                </div>
              </div>
              {mp.portfolioItems
                .filter((p) => !p.ventureId || p.ventureId === selectedVenture.id)
                .map((p) => (
                  <div key={p.id} className="cairn-sunken flex items-center justify-between gap-2 p-2 text-xs">
                    <span className="truncate font-semibold text-[var(--text)]">{p.title}</span>
                    <span className="text-[11px] uppercase text-[var(--text-2)]">{p.kind}</span>
                  </div>
                ))}
            </section>

            <section className="cairn-card space-y-2.5">
              <div className="flex items-center gap-2">
                <Film className="h-4 w-4 text-[var(--ember-text)]" />
                <h4 className="font-display text-sm font-semibold text-[var(--text)]">
                  Content & Distribution Pipeline
                </h4>
              </div>
              <div className="grid grid-cols-1 gap-1.5 sm:grid-cols-3">
                <input
                  type="text"
                  aria-label="Content title"
                  value={cntTitle}
                  onChange={(e) => setCntTitle(e.target.value)}
                  placeholder="Video / post asset..."
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
                />
                <input
                  type="text"
                  aria-label="Content platform"
                  value={cntPlatform}
                  onChange={(e) => setCntPlatform(e.target.value)}
                  placeholder="Platform..."
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
                />
                <div className="flex gap-1.5">
                  <input
                    type="text"
                    aria-label="Hook or angle"
                    value={cntHook}
                    onChange={(e) => setCntHook(e.target.value)}
                    placeholder="Hook..."
                    className="min-w-0 flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs text-[var(--text)]"
                  />
                  <button
                    type="button"
                    aria-label="Add Content Item"
                    onClick={() => {
                      if (!cntTitle.trim()) return;
                      addMoneyContentItem({
                        ventureId: selectedVenture.id,
                        title: cntTitle,
                        platform: cntPlatform,
                        hookOrAngle: cntHook,
                      });
                      setCntTitle('');
                      setCntHook('');
                    }}
                    className="rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
                  >
                    Add
                  </button>
                </div>
              </div>
              {mp.contentItems
                .filter((c) => !c.ventureId || c.ventureId === selectedVenture.id)
                .map((c) => (
                  <div key={c.id} className="cairn-sunken flex flex-wrap items-center justify-between gap-2 p-2 text-xs">
                    <div className="min-w-0">
                      <p className="truncate font-semibold text-[var(--text)]">{c.title}</p>
                      <p className="truncate text-[11px] text-[var(--text-2)]">
                        {c.platform}{c.hookOrAngle ? ` · ${c.hookOrAngle}` : ''}
                      </p>
                    </div>
                    <div className="flex items-center gap-1.5">
                      <select
                        aria-label={`Stage for ${c.title}`}
                        value={c.stage}
                        onChange={(e) =>
                          updateMoneyContentStage(c.id, e.target.value as MoneyContentStage)
                        }
                        className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2 py-1 text-[11px] text-[var(--text)]"
                      >
                        {CONTENT_STAGES.map((st) => (
                          <option key={st} value={st}>
                            {st}
                          </option>
                        ))}
                      </select>
                      <button
                        type="button"
                        onClick={() => scheduleMoneyFocusBlock(`Create: ${c.title}`, 45, c.id)}
                        className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] px-2 py-1 text-[11px] text-[var(--text)]"
                      >
                        Schedule
                      </button>
                    </div>
                  </div>
                ))}
            </section>
          </div>
        </>
      ) : (
        <section className="cairn-card py-6 text-center text-xs text-[var(--text-2)]">
          No ventures yet. Create one above or start evaluating a model from the Models tab.
        </section>
      )}

      {/* WIP Override Modal */}
      {wipModal && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="wip-dialog-title"
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
        >
          <div className="cairn-card w-full max-w-md space-y-3 bg-[var(--surface-raised)] shadow-xl">
            <h3 id="wip-dialog-title" className="font-display text-base font-semibold text-[var(--text)]">
              WIP Limit Guardrail Reached
            </h3>
            <p className="text-xs text-[var(--text-2)]">
              You already have {wipModal.activeNames.length} active venture(s) ({wipModal.activeNames.join(', ')}) matching your {mp.maxActiveVentures}-venture cap. Spreading focus too thin delays traction.
            </p>
            <input
              type="text"
              aria-label="Override reason"
              value={wipReason}
              onChange={(e) => setWipReason(e.target.value)}
              placeholder="Write a concrete reason if overriding WIP cap..."
              className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 py-2 text-xs text-[var(--text)]"
            />
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setWipModal(null)}
                className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] px-3 text-xs font-medium text-[var(--text)]"
              >
                Keep Focused
              </button>
              <button
                type="button"
                disabled={!wipReason.trim()}
                onClick={() => {
                  trySetMoneyVentureStatus(wipModal.ventureId, wipModal.targetStatus, wipReason);
                  setWipModal(null);
                }}
                className="min-h-[36px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)] disabled:opacity-45"
              >
                Override with Reason
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
