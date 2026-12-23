import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Beaker,
  CheckCircle2,
  Edit3,
  ExternalLink,
  Plus,
  ShieldAlert,
  Trash2,
  X,
} from 'lucide-react';
import {
  ALL_MONEY_EVIDENCE_OUTCOMES,
  ALL_MONEY_EVIDENCE_TYPES,
  MONEY_EVIDENCE_OUTCOME_META,
  MONEY_EVIDENCE_STRENGTH_META,
  MONEY_EVIDENCE_TYPE_META,
  MONEY_VALIDATION_STAGE_META,
  evaluateOpportunityValidation,
  formatMinor,
  isSafeHttpUrl,
  validateOpportunityEvidenceRecord,
} from '../../engines/moneyPillarEngine';
import { useAppStore } from '../../store/AppStore';
import type {
  MoneyEvidenceOutcome,
  MoneyEvidenceType,
  MoneyOpportunityEvidence,
  MoneyPillarState,
  MoneyVenture,
} from '../../types';

interface Props {
  venture: MoneyVenture;
  mp: MoneyPillarState;
}

function getLocalTodayIso(): string {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export const MoneyOpportunityValidationPanel: React.FC<Props> = ({ venture, mp }) => {
  const {
    addMoneyOpportunityEvidence,
    updateMoneyOpportunityEvidence,
    deleteMoneyOpportunityEvidence,
  } = useAppStore();

  const today = useMemo(() => getLocalTodayIso(), []);
  const validation = useMemo(
    () =>
      evaluateOpportunityValidation(
        venture,
        mp.opportunityEvidence ?? [],
        mp.transactions,
        mp.leads,
        mp.deliveries,
        today
      ),
    [venture, mp.opportunityEvidence, mp.transactions, mp.leads, mp.deliveries, today]
  );

  const stageMeta = MONEY_VALIDATION_STAGE_META[validation.stage];

  const [formOpen, setFormOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [type, setType] = useState<MoneyEvidenceType>('customer_interview');
  const [observedDateStr, setObservedDateStr] = useState(today);
  const [sourceChannel, setSourceChannel] = useState('');
  const [observationCount, setObservationCount] = useState('1');
  const [outcome, setOutcome] = useState<MoneyEvidenceOutcome>('positive');
  const [note, setNote] = useState('');
  const [supportingLink, setSupportingLink] = useState('');
  const [isExperiment, setIsExperiment] = useState(false);
  const [experimentTitle, setExperimentTitle] = useState('');
  const [experimentCriteria, setExperimentCriteria] = useState('');
  const [formIssues, setFormIssues] = useState<string[]>([]);

  const opportunityEvidenceAll = useMemo(
    () => (mp.opportunityEvidence ?? []).filter((e) => e.opportunityId === venture.id),
    [mp.opportunityEvidence, venture.id]
  );

  const issueMap = useMemo(() => {
    const map = new Map<string, string[]>();
    for (const iss of validation.invalidEvidenceIssues) {
      map.set(iss.evidenceId, iss.reasons);
    }
    return map;
  }, [validation.invalidEvidenceIssues]);

  const resetForm = () => {
    setEditingId(null);
    setType('customer_interview');
    setObservedDateStr(today);
    setSourceChannel('');
    setObservationCount('1');
    setOutcome('positive');
    setNote('');
    setSupportingLink('');
    setIsExperiment(false);
    setExperimentTitle('');
    setExperimentCriteria('');
    setFormIssues([]);
    setFormOpen(false);
  };

  const openEdit = (ev: MoneyOpportunityEvidence) => {
    setEditingId(ev.id);
    setType(ev.type);
    setObservedDateStr(ev.observedDateStr);
    setSourceChannel(ev.sourceChannel);
    setObservationCount(String(ev.observationCount));
    setOutcome(ev.outcome);
    setNote(ev.note);
    setSupportingLink(ev.supportingLink ?? '');
    setIsExperiment(Boolean(ev.isExperiment));
    setExperimentTitle(ev.experimentTitle ?? '');
    setExperimentCriteria(ev.experimentCriteria ?? '');
    setFormIssues(validateOpportunityEvidenceRecord(ev, today));
    setFormOpen(true);
  };

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    const parsedCount = Number.parseInt(observationCount, 10);
    const safeCount = Number.isFinite(parsedCount) ? parsedCount : 0;

    if (editingId) {
      const existing = opportunityEvidenceAll.find((item) => item.id === editingId);
      const updated: MoneyOpportunityEvidence = {
        id: editingId,
        opportunityId: venture.id,
        type,
        observedDateStr: observedDateStr.trim(),
        sourceChannel: sourceChannel.trim(),
        observationCount: safeCount,
        outcome,
        note: note.trim(),
        strength: MONEY_EVIDENCE_TYPE_META[type].strength,
        supportingLink: supportingLink.trim(),
        isExperiment,
        experimentTitle: experimentTitle.trim(),
        experimentCriteria: experimentCriteria.trim(),
        linkedTransactionId: existing?.linkedTransactionId ?? null,
        createdAtMs: existing?.createdAtMs ?? Date.now(),
        updatedAtMs: Date.now(),
      };
      const issues = updateMoneyOpportunityEvidence(updated);
      setFormIssues(issues);
      if (issues.length === 0) resetForm();
    } else {
      const issues = addMoneyOpportunityEvidence({
        opportunityId: venture.id,
        type,
        observedDateStr: observedDateStr.trim(),
        sourceChannel: sourceChannel.trim(),
        observationCount: safeCount,
        outcome,
        note: note.trim(),
        supportingLink: supportingLink.trim(),
        isExperiment,
        experimentTitle: experimentTitle.trim(),
        experimentCriteria: experimentCriteria.trim(),
        linkedTransactionId: null,
      });
      setFormIssues(issues);
      if (issues.length === 0) resetForm();
    }
  };

  const stageColorClass =
    validation.stage === 'operationally_demonstrated'
      ? 'border-[var(--success)]/40 bg-[var(--success-soft)] text-[var(--success)]'
      : validation.stage === 'validated_for_limited_test' || validation.stage === 'testing'
        ? 'border-[var(--ember)]/40 bg-[var(--ember-soft)] text-[var(--ember-text)]'
        : validation.stage === 'evidence_collected'
          ? 'border-[var(--line-strong)] bg-[var(--surface)] text-[var(--text)]'
          : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]';

  return (
    <div className="cairn-sunken space-y-3 p-3" data-testid="opportunity-validation-panel">
      {/* Header: Separation of Self-Rated Attractiveness vs Validation Stage */}
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div className="space-y-0.5">
          <div className="flex flex-wrap items-center gap-2">
            <h4 className="text-xs font-semibold text-[var(--text)]">
              Validation Status & Structured Evidence
            </h4>
            <span
              className={`rounded-[var(--radius-small)] border px-2 py-0.5 text-[11px] font-semibold ${stageColorClass}`}
              data-testid="validation-stage-badge"
            >
              Stage: {stageMeta.label}
            </span>
          </div>
          <p className="text-[11px] text-[var(--text-2)]">{stageMeta.shortSummary}</p>
        </div>

        <button
          type="button"
          onClick={() => {
            if (formOpen) {
              resetForm();
            } else {
              setFormOpen(true);
            }
          }}
          className="inline-flex min-h-[32px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold text-[var(--text)]"
        >
          {formOpen ? <X className="h-3.5 w-3.5" /> : <Plus className="h-3.5 w-3.5" />}
          {formOpen ? 'Close Form' : 'Log Evidence'}
        </button>
      </div>

      {/* Explicit Separation Metrics */}
      <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
        <div className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] p-2">
          <div className="text-[10px] font-semibold uppercase tracking-wide text-[var(--text-3)]">
            Self-Rated Attractiveness
          </div>
          <div className="font-mono-num text-sm font-semibold text-[var(--text)]">
            {validation.selfRatedScore}/100
          </div>
          <div className="text-[11px] text-[var(--text-2)]">{validation.selfRatedBand}</div>
        </div>

        <div className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] p-2">
          <div className="text-[10px] font-semibold uppercase tracking-wide text-[var(--text-3)]">
            Actual Recorded Sales
          </div>
          <div className="font-mono-num text-sm font-semibold text-[var(--text)]">
            {validation.actualRevenueByCurrency.length > 0
              ? validation.actualRevenueByCurrency
                  .map((amt) => formatMinor(amt.amountMinor, amt.currencyCode, mp.privacyMasked))
                  .join(' · ')
              : 'None settled'}
          </div>
          <div className="text-[11px] text-[var(--text-2)]">
            {validation.summary.settledLinkedSalesCount} settled ledger tx(s)
          </div>
        </div>

        <div className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] p-2">
          <div className="text-[10px] font-semibold uppercase tracking-wide text-[var(--text-3)]">
            Hypothetical / Pipeline
          </div>
          <div className="font-mono-num text-sm font-semibold text-[var(--text)]">
            {validation.hypotheticalRevenueByCurrency.length > 0
              ? validation.hypotheticalRevenueByCurrency
                  .map((amt) => formatMinor(amt.amountMinor, amt.currencyCode, mp.privacyMasked))
                  .join(' · ')
              : 'None'}
          </div>
          <div className="text-[11px] text-[var(--text-2)]">
            Expected, invoiced & leads (unverified)
          </div>
        </div>
      </div>

      {/* Legacy Unverified Note Notice */}
      {validation.legacyUnverifiedNote && (
        <div className="flex items-start gap-2 rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] p-2 text-[11px] text-[var(--text-2)]">
          <ShieldAlert className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[var(--text-3)]" />
          <div>
            <span className="font-semibold text-[var(--text)]">
              Historical Unverified Note (does not advance stage):
            </span>{' '}
            {validation.legacyUnverifiedNote}
          </div>
        </div>
      )}

      {/* Invalid Record Alert */}
      {validation.invalidEvidenceIssues.length > 0 && (
        <div
          className="flex items-start gap-2 rounded-[var(--radius-small)] border border-[var(--danger)]/40 bg-[var(--danger-soft)] p-2 text-[11px] text-[var(--danger)]"
          data-testid="invalid-evidence-alert"
        >
          <AlertTriangle className="mt-0.5 h-3.5 w-3.5 shrink-0" />
          <div>
            {validation.invalidEvidenceIssues.length} evidence record(s) have incomplete or invalid
            fields and are excluded from validation stage progression until corrected.
          </div>
        </div>
      )}

      {/* Latest Experiment / Next Action / Missing Evidence */}
      <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
        <div className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] p-2.5 space-y-1">
          <div className="flex items-center gap-1.5 text-[11px] font-semibold text-[var(--text)]">
            <Beaker className="h-3.5 w-3.5 text-[var(--ember-text)]" />
            Latest Observation & Next Action
          </div>
          <p className="text-[11px] text-[var(--text-2)]">
            <span className="font-medium text-[var(--text)]">Latest:</span>{' '}
            {validation.latestOutcomeSummary}
          </p>
          {validation.latestExperiment?.experimentCriteria && (
            <p className="text-[11px] text-[var(--text-2)]">
              <span className="font-medium text-[var(--text)]">Criteria:</span>{' '}
              {validation.latestExperiment.experimentCriteria}
            </p>
          )}
          <p className="text-[11px] text-[var(--ember-text)]">
            <span className="font-semibold">Next step:</span> {validation.nextValidationAction}
          </p>
        </div>

        <div className="rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface)] p-2.5 space-y-1">
          <div className="text-[11px] font-semibold text-[var(--text)]">
            Missing Evidence & Limitations
          </div>
          <ul className="list-disc space-y-0.5 pl-4 text-[11px] text-[var(--text-2)]">
            {validation.missingEvidence.slice(0, 3).map((item) => (
              <li key={item}>{item}</li>
            ))}
          </ul>
          <p className="pt-1 text-[10px] text-[var(--text-3)]">
            {validation.confidenceLimitations[0]}
          </p>
        </div>
      </div>

      {/* Add / Edit Structured Evidence Form */}
      {formOpen && (
        <form
          onSubmit={handleSave}
          className="space-y-2.5 rounded-[var(--radius-small)] border border-[var(--line-strong)] bg-[var(--surface)] p-3"
          data-testid="evidence-form"
        >
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-[var(--text)]">
              {editingId ? 'Edit Evidence Record' : 'Add Structured Evidence'}
            </span>
            <span className="text-[10px] text-[var(--text-3)]">
              Strength derived automatically · No emails, phones, or personal data
            </span>
          </div>

          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-4">
            <label className="space-y-1 text-[11px] text-[var(--text-2)]">
              <span>Evidence Type</span>
              <select
                aria-label="Evidence type"
                value={type}
                onChange={(e) => setType(e.target.value as MoneyEvidenceType)}
                className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs text-[var(--text)]"
              >
                {ALL_MONEY_EVIDENCE_TYPES.map((t) => (
                  <option key={t} value={t}>
                    {MONEY_EVIDENCE_TYPE_META[t].label}
                  </option>
                ))}
              </select>
            </label>

            <label className="space-y-1 text-[11px] text-[var(--text-2)]">
              <span>Date Observed</span>
              <input
                type="date"
                aria-label="Date observed"
                value={observedDateStr}
                onChange={(e) => setObservedDateStr(e.target.value)}
                className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs font-mono-num text-[var(--text)]"
              />
            </label>

            <label className="space-y-1 text-[11px] text-[var(--text-2)]">
              <span>Count</span>
              <input
                type="number"
                aria-label="Observation count"
                value={observationCount}
                onChange={(e) => setObservationCount(e.target.value)}
                min={1}
                className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs font-mono-num text-[var(--text)]"
              />
            </label>

            <label className="space-y-1 text-[11px] text-[var(--text-2)]">
              <span>Outcome</span>
              <select
                aria-label="Evidence outcome"
                value={outcome}
                onChange={(e) => setOutcome(e.target.value as MoneyEvidenceOutcome)}
                className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-xs text-[var(--text)]"
              >
                {ALL_MONEY_EVIDENCE_OUTCOMES.map((o) => (
                  <option key={o} value={o}>
                    {MONEY_EVIDENCE_OUTCOME_META[o].label}
                  </option>
                ))}
              </select>
            </label>
          </div>

          <p className="text-[11px] text-[var(--text-2)]">
            <span className="font-semibold text-[var(--text)]">
              Derived tier: {MONEY_EVIDENCE_STRENGTH_META[MONEY_EVIDENCE_TYPE_META[type].strength].label}
            </span>{' '}
            — {MONEY_EVIDENCE_TYPE_META[type].description}
          </p>

          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
            <input
              type="text"
              aria-label="Source or channel"
              value={sourceChannel}
              onChange={(e) => setSourceChannel(e.target.value)}
              placeholder="Source / channel (e.g., DM outreach, user call, landing page)..."
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
            />
            <input
              type="text"
              aria-label="Supporting link"
              value={supportingLink}
              onChange={(e) => setSupportingLink(e.target.value)}
              placeholder="Optional https:// supporting link..."
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
            />
          </div>

          <textarea
            aria-label="Observation note"
            rows={2}
            value={note}
            onChange={(e) => setNote(e.target.value)}
            placeholder="What concrete behavior, objection, or payment occurred? Avoid third-party emails, phone numbers, or full names."
            className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1.5 text-xs text-[var(--text)]"
          />

          <div className="space-y-2 rounded-[var(--radius-small)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2">
            <label className="flex items-center gap-2 text-xs font-medium text-[var(--text)]">
              <input
                type="checkbox"
                checked={isExperiment}
                onChange={(e) => setIsExperiment(e.target.checked)}
                className="accent-[var(--ember)]"
              />
              This record tracks a real-world experiment
            </label>
            {isExperiment && (
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                <input
                  type="text"
                  aria-label="Experiment title"
                  value={experimentTitle}
                  onChange={(e) => setExperimentTitle(e.target.value)}
                  placeholder="Experiment title (e.g., 7-day sample edit offer)..."
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2.5 py-1.5 text-xs text-[var(--text)]"
                />
                <input
                  type="text"
                  aria-label="Success or stop criteria"
                  value={experimentCriteria}
                  onChange={(e) => setExperimentCriteria(e.target.value)}
                  placeholder="Success / stop criteria (e.g., 2 paid pilots by Friday)..."
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2.5 py-1.5 text-xs text-[var(--text)]"
                />
              </div>
            )}
          </div>

          {formIssues.length > 0 && (
            <div className="rounded-[var(--radius-small)] border border-[var(--danger)]/40 bg-[var(--danger-soft)] p-2 text-[11px] text-[var(--danger)]">
              Saved with validation issues (excluded from stage advancement):
              <ul className="list-disc pl-4">
                {formIssues.map((reason) => (
                  <li key={reason}>{reason}</li>
                ))}
              </ul>
            </div>
          )}

          <div className="flex items-center justify-end gap-2">
            <button
              type="button"
              onClick={resetForm}
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 py-1.5 text-xs font-medium text-[var(--text-2)]"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 py-1.5 text-xs font-semibold text-[var(--on-primary)]"
            >
              {editingId ? 'Save Changes' : 'Save Evidence'}
            </button>
          </div>
        </form>
      )}

      {/* Recorded Evidence List */}
      <div className="space-y-1.5">
        <div className="text-[11px] font-semibold text-[var(--text-2)]">
          Recorded Evidence ({opportunityEvidenceAll.length}) · {validation.summary.validRecords} valid
          {validation.summary.invalidRecords > 0
            ? `, ${validation.summary.invalidRecords} invalid`
            : ''}
        </div>
        {opportunityEvidenceAll.length === 0 ? (
          <p className="rounded-[var(--radius-small)] border border-dashed border-[var(--line)] p-2.5 text-[11px] text-[var(--text-3)]">
            No structured evidence logged yet. Self-rated scores and text notes keep this opportunity
            in Hypothesis until dated customer observations, experiments, or settled sales are
            recorded.
          </p>
        ) : (
          <div className="space-y-1.5">
            {opportunityEvidenceAll.map((ev) => {
              const reasons = issueMap.get(ev.id) ?? [];
              const isInvalid = reasons.length > 0;
              const typeMeta = MONEY_EVIDENCE_TYPE_META[ev.type];
              const strengthMeta = MONEY_EVIDENCE_STRENGTH_META[ev.strength];
              const linkValid = Boolean(ev.supportingLink && isSafeHttpUrl(ev.supportingLink));
              return (
                <div
                  key={ev.id}
                  className={`rounded-[var(--radius-small)] border p-2.5 text-[11px] ${
                    isInvalid
                      ? 'border-[var(--danger)]/40 bg-[var(--danger-soft)]/50'
                      : 'border-[var(--line)] bg-[var(--surface)]'
                  }`}
                >
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div className="space-y-0.5">
                      <div className="flex flex-wrap items-center gap-1.5">
                        {isInvalid ? (
                          <AlertTriangle className="h-3.5 w-3.5 text-[var(--danger)]" />
                        ) : (
                          <CheckCircle2 className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                        )}
                        <span className="font-semibold text-[var(--text)]">{typeMeta.label}</span>
                        <span className="rounded bg-[var(--surface-sunken)] px-1.5 py-0.5 text-[10px] font-medium text-[var(--text-2)]">
                          {strengthMeta.label}
                        </span>
                        <span className="rounded bg-[var(--surface-sunken)] px-1.5 py-0.5 text-[10px] font-medium text-[var(--text-2)]">
                          {MONEY_EVIDENCE_OUTCOME_META[ev.outcome].label}
                        </span>
                        {ev.isExperiment && (
                          <span className="rounded bg-[var(--ember-soft)] px-1.5 py-0.5 text-[10px] font-semibold text-[var(--ember-text)]">
                            Experiment
                          </span>
                        )}
                      </div>
                      <div className="text-[var(--text-2)]">
                        <span className="font-mono-num">{ev.observedDateStr || 'no date'}</span> ·{' '}
                        {ev.sourceChannel || 'no channel'} · count:{' '}
                        <span className="font-mono-num">{ev.observationCount}</span>
                      </div>
                      {ev.experimentTitle && (
                        <div className="text-[var(--text)]">
                          <span className="font-medium">Experiment:</span> {ev.experimentTitle}
                          {ev.experimentCriteria ? ` (Criteria: ${ev.experimentCriteria})` : ''}
                        </div>
                      )}
                      {ev.note && <div className="text-[var(--text-2)]">{ev.note}</div>}
                      {linkValid && (
                        <a
                          href={ev.supportingLink}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="inline-flex items-center gap-1 text-[var(--ember-text)] underline"
                        >
                          Supporting link <ExternalLink className="h-3 w-3" />
                        </a>
                      )}
                      {isInvalid && (
                        <ul className="list-disc pl-4 text-[var(--danger)]">
                          {reasons.map((r) => (
                            <li key={r}>{r}</li>
                          ))}
                        </ul>
                      )}
                    </div>

                    <div className="flex items-center gap-1">
                      <button
                        type="button"
                        aria-label="Edit evidence"
                        onClick={() => openEdit(ev)}
                        className="rounded border border-[var(--line)] bg-[var(--surface-sunken)] p-1 text-[var(--text-2)] hover:text-[var(--text)]"
                      >
                        <Edit3 className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        aria-label="Delete evidence"
                        onClick={() => deleteMoneyOpportunityEvidence(ev.id)}
                        className="rounded border border-[var(--danger)]/30 bg-[var(--danger-soft)] p-1 text-[var(--danger)]"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};
