import React, { useMemo, useState } from 'react';
import {
  ArrowUpRight,
  BookOpen,
  CalendarClock,
  Check,
  CheckCircle2,
  Compass,
  ShieldAlert,
  Sparkles,
} from 'lucide-react';
import { computeWholeLifePortfolioSummary } from '../engines/wholeLifeEngine';
import { todayStr } from '../engines/scienceAndSky';
import { useAppStore } from '../store/AppStore';
import type { GrowthHubId, SanctuaryRouteId, WholeLifePillarGroup } from '../types';

const PILLAR_FILTERS: Array<{ id: 'all' | WholeLifePillarGroup; label: string }> = [
  { id: 'all', label: 'All 16' },
  { id: 'body', label: 'Body & Energy' },
  { id: 'mind', label: 'Mind & People' },
  { id: 'craft', label: 'Craft, Money & AI' },
  { id: 'life', label: 'Systems & Values' },
];

export const WholeLifeDomainsAtlas: React.FC<{
  onChangeHub: (hub: GrowthHubId) => void;
  onJumpToSkyCalendar: () => void;
  onNavigateRoute?: (route: SanctuaryRouteId) => void;
}> = ({ onChangeHub, onJumpToSkyCalendar, onNavigateRoute }) => {
  const {
    state,
    selectWholeLifeDomain,
    toggleWholeLifeLesson,
    submitWholeLifeExercise,
    saveWholeLifeLessonToRecall,
    logWholeLifePracticalAction,
    createTimeBlock,
  } = useAppStore();

  const [pillarFilter, setPillarFilter] = useState<'all' | WholeLifePillarGroup>('all');
  const [quizChoice, setQuizChoice] = useState<number>(0);
  const [quizFeedback, setQuizFeedback] = useState<{
    domainId: string;
    isCorrect: boolean;
    explanation: string;
  } | null>(null);

  const today = todayStr();
  const summary = useMemo(() => computeWholeLifePortfolioSummary(state, Date.now()), [state]);
  const completedLessonSet = useMemo(
    () => new Set(state.wholeLifeProgress?.completedLessonIds ?? []),
    [state.wholeLifeProgress?.completedLessonIds]
  );

  const activeId = state.wholeLifeProgress?.activeDomainId ?? summary.domains[0]?.domain.id;
  const activeReadiness =
    summary.domains.find((d) => d.domain.id === activeId) ?? summary.domains[0];

  const visibleDomains = useMemo(
    () =>
      pillarFilter === 'all'
        ? summary.domains
        : summary.domains.filter((r) => r.domain.pillarGroup === pillarFilter),
    [summary.domains, pillarFilter]
  );

  if (!activeReadiness) return null;
  const dom = activeReadiness.domain;
  const linkedPrimaryScorecardId =
    state.connectedDomains.find((d) => dom.linkedScorecardKeys.includes(d.key))?.id ??
    state.connectedDomains[0]?.id;

  return (
    <div className="space-y-3" data-testid="whole-life-16-atlas">
      {/* Whole-Life Portfolio Evidence Summary */}
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div>
            <p className="text-[11px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
              Whole-Life 16-Domain Architecture
            </p>
            <h3 className="font-display text-base font-semibold text-[var(--text)]">
              Demonstrated Learning, Practical Craft &amp; Completed Outcomes
            </h3>
            <p className="text-[11px] text-[var(--text-2)]">
              Evidence Index reflects completed lessons, checks, distinct-day reps, and finished outcomes. Self-reports and open plans are shown separately.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-1.5">
            <span
              data-testid="wl-avg-evidence-badge"
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1 font-mono-num text-xs font-bold text-[var(--ember-text)]"
            >
              {summary.avgEvidenceIndexPct}% Avg Evidence
            </span>
          </div>
        </div>

        <div className="grid grid-cols-2 gap-2 sm:grid-cols-4 text-xs">
          <div className="cairn-sunken p-2.5">
            <p className="text-[11px] text-[var(--text-2)]">Lessons Completed</p>
            <p className="font-mono-num text-sm font-semibold text-[var(--text)]">
              {summary.completedLessonsCount}/{summary.totalLessonsCount}
            </p>
          </div>
          <div className="cairn-sunken p-2.5">
            <p className="text-[11px] text-[var(--text-2)]">Checks Passed</p>
            <p className="font-mono-num text-sm font-semibold text-[var(--text)]">
              {summary.masteredExercisesCount}/16
            </p>
          </div>
          <div className="cairn-sunken p-2.5">
            <p className="text-[11px] text-[var(--text-2)]">Evidence-Backed</p>
            <p className="font-mono-num text-sm font-semibold text-[var(--ok)]">
              {summary.evidenceBackedDomainsCount}/16 · Assessed {summary.assessedDomainsCount}/16
            </p>
          </div>
          <div className="cairn-sunken p-2.5">
            <p className="text-[11px] text-[var(--text-2)]">Strongest Evidence</p>
            <p className="truncate font-semibold text-[var(--ember-text)]">
              {summary.strongestDomain?.domain.shortTitle ?? 'None yet'}
            </p>
          </div>
        </div>

        {/* Pillar Filter Bar */}
        <div className="flex flex-wrap gap-1.5" role="group" aria-label="Filter Whole-Life domains">
          {PILLAR_FILTERS.map((f) => {
            const active = pillarFilter === f.id;
            return (
              <button
                key={f.id}
                type="button"
                onClick={() => setPillarFilter(f.id)}
                className={`min-h-[34px] rounded-[var(--radius-ctrl)] border px-2.5 text-xs font-semibold transition-colors ${
                  active
                    ? 'border-[var(--ember)] bg-[var(--ember)] text-[var(--on-ember)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                {f.label}
              </button>
            );
          })}
        </div>

        {/* 16-Domain Grid */}
        <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-4">
          {visibleDomains.map((item) => {
            const selected = item.domain.id === dom.id;
            return (
              <button
                key={item.domain.id}
                type="button"
                onClick={() => {
                  selectWholeLifeDomain(item.domain.id);
                  setQuizFeedback(null);
                  setQuizChoice(0);
                }}
                className={`flex flex-col items-start gap-1 rounded-[var(--radius-ctrl)] border p-2.5 text-left transition-colors ${
                  selected
                    ? 'border-[var(--ember)] bg-[var(--ember-soft)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] hover:border-[var(--line-strong)]'
                }`}
              >
                <div className="flex w-full items-center justify-between gap-1 text-[11px]">
                  <span className="font-mono-num font-bold text-[var(--ember-text)]">
                    #{String(item.domain.order).padStart(2, '0')}
                  </span>
                  <span className="font-mono-num text-[var(--text-2)]">
                    {item.evidenceIndexPct}% · {item.completedLessons}/{item.totalLessons}
                  </span>
                </div>
                <p className="text-xs font-semibold text-[var(--text)] leading-snug">
                  {item.domain.shortTitle}
                </p>
                <p className="text-[11px] text-[var(--text-2)] line-clamp-1">
                  {item.baselineScoreAvg !== null
                    ? `Self ${item.baselineScoreAvg}/10`
                    : 'Baseline: Not assessed'}
                  {item.exercisePassed ? ' · Check ✓' : ''}
                </p>
              </button>
            );
          })}
        </div>
      </section>

      {/* Active Whole-Life Domain Deep Workspace */}
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div className="min-w-0 space-y-1">
            <div className="flex flex-wrap items-center gap-2">
              <p className="font-mono-num text-[11px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
                Domain #{String(dom.order).padStart(2, '0')} · {dom.pillarGroup.toUpperCase()}
              </p>
              <span
                data-testid="wl-active-state-badge"
                className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-0.5 font-mono-num text-[10px] font-semibold uppercase tracking-wider text-[var(--text)]"
              >
                {activeReadiness.assessmentStateLabel}
              </span>
              <span
                data-testid="wl-active-evidence-badge"
                className="rounded-[var(--radius-ctrl)] border border-[var(--ember)]/40 bg-[var(--ember-soft)] px-2 py-0.5 font-mono-num text-[10px] font-bold text-[var(--ember-text)]"
              >
                {activeReadiness.evidenceIndexPct}% Evidence
              </span>
            </div>
            <h4 className="font-display text-base font-semibold text-[var(--text)]">
              {dom.title}
            </h4>
            <p className="text-xs text-[var(--text-2)]">{dom.summary}</p>
          </div>
          <div className="flex flex-wrap gap-1.5">
            {dom.linkedRoute && onNavigateRoute && (
              <button
                type="button"
                onClick={() => onNavigateRoute(dom.linkedRoute!)}
                className="inline-flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
              >
                {dom.specialActionLabel ?? 'Open Workspace'} <ArrowUpRight className="h-3.5 w-3.5" />
              </button>
            )}
            <button
              type="button"
              onClick={() => onChangeHub(dom.linkedGrowthHub)}
              className="inline-flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--text)]"
            >
              <Compass className="h-3.5 w-3.5 text-[var(--ember-text)]" /> Open Linked Hub
            </button>
          </div>
        </div>

        {/* Evidence & Baseline Breakdown */}
        <div
          data-testid="wl-evidence-breakdown"
          className="cairn-sunken space-y-1.5 border border-[var(--line-strong)] p-3 text-xs"
        >
          <div className="flex flex-wrap items-center justify-between gap-2">
            <p className="font-mono-num text-[11px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
              Evidence &amp; Baseline Breakdown
            </p>
            <p className="font-mono-num text-[11px] text-[var(--text-2)]">
              {activeReadiness.evidenceQualityLabel} · {activeReadiness.evidenceRecencyLabel}
            </p>
          </div>
          <div className="grid grid-cols-1 gap-1.5 text-[11px] sm:grid-cols-2">
            <p className="text-[var(--text-2)]">
              <strong className="text-[var(--text)]">What contributed:</strong>{' '}
              {activeReadiness.contributedSummary}
            </p>
            <p className="text-[var(--text-2)]">
              <strong className="text-[var(--text)]">Self-reported baseline:</strong>{' '}
              {activeReadiness.selfReportedSummary}
            </p>
            <p className="text-[var(--text-2)]">
              <strong className="text-[var(--text)]">Completed outcomes:</strong>{' '}
              {activeReadiness.completedSummary}
            </p>
            <p className="text-[var(--text-2)]">
              <strong className="text-[var(--text)]">Planning excluded (0% weight):</strong>{' '}
              {activeReadiness.planningExcludedSummary}
            </p>
            <p className="text-[var(--text-2)]">
              <strong className="text-[var(--text)]">Unknown:</strong>{' '}
              {activeReadiness.unknownSummary}
            </p>
            {activeReadiness.missingEvidenceItems.length > 0 && (
              <p className="text-[var(--text-2)]">
                <strong className="text-[var(--text)]">Missing evidence:</strong>{' '}
                {activeReadiness.missingEvidenceItems.join(', ')}
              </p>
            )}
          </div>
          <p className="text-[11px] font-semibold text-[var(--ember-text)]">
            Next useful action: {activeReadiness.nextStepHint}
          </p>
        </div>

        {/* Non-clinical / Educational Guardrail */}
        <div className="flex items-start gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 py-2 text-[11px] text-[var(--text-2)]">
          <ShieldAlert className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[var(--ember-text)]" />
          <span>{dom.nonClinicalBoundaryNote}</span>
        </div>

        {/* Observable Competencies */}
        <div className="space-y-1.5">
          <h5 className="text-[11px] font-bold uppercase tracking-wider text-[var(--text-2)]">
            Observable Competencies
          </h5>
          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
            {dom.competencies.map((comp) => (
              <div key={comp.id} className="cairn-sunken p-2.5 text-xs space-y-0.5">
                <p className="font-semibold text-[var(--text)]">{comp.title}</p>
                <p className="text-[11px] text-[var(--text-2)]">{comp.observableIndicator}</p>
              </div>
            ))}
          </div>
        </div>

        {/* Domain Lessons */}
        <div className="space-y-2">
          <h5 className="text-[11px] font-bold uppercase tracking-wider text-[var(--text-2)]">
            Structured Lessons ({activeReadiness.completedLessons}/{activeReadiness.totalLessons})
          </h5>
          <div className="grid grid-cols-1 gap-2.5 md:grid-cols-2">
            {dom.lessons.map((lesson) => {
              const done = completedLessonSet.has(lesson.id);
              return (
                <article
                  key={lesson.id}
                  className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-3 space-y-2"
                >
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <p className="font-mono-num text-[10px] uppercase tracking-wider text-[var(--ember-text)]">
                        {lesson.durationMinutes} min · {lesson.epistemicTag.replace(/_/g, ' ')}
                      </p>
                      <h6 className="text-xs font-bold text-[var(--text)]">{lesson.title}</h6>
                    </div>
                    {done && (
                      <CheckCircle2
                        className="h-4 w-4 shrink-0 text-[var(--ok)]"
                        aria-label="Lesson completed"
                      />
                    )}
                  </div>
                  <p className="text-xs text-[var(--text-2)]">{lesson.summary}</p>
                  <ul className="list-disc space-y-1 pl-4 text-[11px] text-[var(--text-2)]">
                    {lesson.keyPrinciples.map((kp) => (
                      <li key={kp}>{kp}</li>
                    ))}
                  </ul>
                  <p className="text-[11px] text-[var(--text-3)]">
                    <strong className="text-[var(--text-2)]">Common trap:</strong> {lesson.commonTrap}
                  </p>
                  <div className="flex flex-wrap gap-1.5 pt-1">
                    <button
                      type="button"
                      onClick={() => toggleWholeLifeLesson(lesson.id)}
                      aria-label={`${done ? 'Unmark' : 'Complete'} lesson ${lesson.title}`}
                      className={`inline-flex min-h-[34px] items-center gap-1 rounded-[var(--radius-ctrl)] border px-2.5 text-[11px] font-semibold ${
                        done
                          ? 'border-[var(--ok)]/40 bg-[var(--surface)] text-[var(--ok)]'
                          : 'border-[var(--ember)] bg-[var(--ember)] text-[var(--on-ember)]'
                      }`}
                    >
                      <Check className="h-3 w-3" /> {done ? 'Completed' : 'Mark Done'}
                    </button>
                    <button
                      type="button"
                      onClick={() => saveWholeLifeLessonToRecall(lesson.id)}
                      aria-label={`Save ${lesson.title} to Feynman Recall`}
                      className="inline-flex min-h-[34px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-[11px] font-semibold text-[var(--text)]"
                    >
                      <BookOpen className="h-3 w-3 text-[var(--ember-text)]" /> Save to Recall
                    </button>
                  </div>
                </article>
              );
            })}
          </div>
        </div>

        {/* Interactive Domain Self-Check Exercise */}
        <div className="cairn-sunken space-y-2 p-3">
          <div className="flex items-center justify-between gap-2">
            <h5 className="text-xs font-bold text-[var(--text)]">
              Practical Decision Check {activeReadiness.exercisePassed ? '· Passed ✓' : ''}
            </h5>
          </div>
          <p className="text-xs text-[var(--text-2)]">{dom.exercise.prompt}</p>
          <div className="space-y-1.5">
            {dom.exercise.options.map((opt, idx) => (
              <label
                key={opt}
                className="flex cursor-pointer items-start gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2.5 py-2 text-xs"
              >
                <input
                  type="radio"
                  name={`wl-ex-${dom.id}`}
                  checked={quizChoice === idx}
                  onChange={() => setQuizChoice(idx)}
                  className="mt-0.5 accent-[var(--ember)]"
                />
                <span className="text-[var(--text)]">{opt}</span>
              </label>
            ))}
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => {
                const res = submitWholeLifeExercise(dom.id, quizChoice);
                setQuizFeedback({ domainId: dom.id, ...res });
              }}
              className="min-h-[36px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3.5 text-xs font-semibold text-[var(--on-ember)]"
            >
              Check Answer
            </button>
            <button
              type="button"
              onClick={() => logWholeLifePracticalAction(dom.id)}
              className="inline-flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 text-xs font-semibold text-[var(--text)]"
            >
              <Sparkles className="h-3.5 w-3.5 text-[var(--ember-text)]" /> Log Micro-Rep ({activeReadiness.actionsLogged})
            </button>
            <button
              type="button"
              onClick={() => {
                createTimeBlock({
                  title: `${dom.shortTitle}: ${dom.microChallengeTitle}`,
                  date: today,
                  durationMinutes: dom.defaultBlockMinutes,
                  category: dom.defaultBlockCategory,
                  energy: dom.pillarGroup === 'body' ? 'calm' : 'deep',
                  inTimeline: true,
                  linkedEntityType: dom.id === 'wl_money_ventures' ? 'money_pillar' : 'domain',
                  linkedEntityId:
                    dom.id === 'wl_money_ventures'
                      ? state.moneyPillar?.activePathwayId || undefined
                      : linkedPrimaryScorecardId,
                });
                onJumpToSkyCalendar();
              }}
              className="inline-flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 text-xs font-semibold text-[var(--text)]"
            >
              <CalendarClock className="h-3.5 w-3.5 text-[var(--ember-text)]" /> Schedule {dom.defaultBlockMinutes}m Block
            </button>
          </div>
          {quizFeedback && quizFeedback.domainId === dom.id && (
            <p
              className={`rounded-[var(--radius-ctrl)] border px-2.5 py-2 text-xs ${
                quizFeedback.isCorrect
                  ? 'border-[var(--ok)]/40 bg-[var(--surface)] text-[var(--ok)]'
                  : 'border-[var(--danger)]/40 bg-[var(--surface)] text-[var(--danger)]'
              }`}
            >
              {quizFeedback.isCorrect ? 'Well judged: ' : 'Revisit principle: '}
              {quizFeedback.explanation}
            </p>
          )}
        </div>
      </section>
    </div>
  );
};
