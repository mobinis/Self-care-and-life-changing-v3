import React, { useEffect, useState } from 'react';
import {
  BookOpen,
  Brain,
  Briefcase,
  CheckCircle2,
  Compass,
  ShieldAlert,
  TrendingUp,
} from 'lucide-react';
import {
  COMPETENCY_STAGE_LABELS,
  MONEY_BUSINESS_MODEL_PLAYBOOKS,
  MONEY_COMPETENCIES,
  MONEY_LESSONS,
  MONEY_MODEL_METADATA,
  MONEY_TRACKS,
} from '../../engines/moneyCurriculumData';
import { sanitizeMoneyPillarState } from '../../engines/moneyPillarEngine';
import { useAppStore } from '../../store/AppStore';

export const MoneyLearnSection: React.FC = () => {
  const {
    state,
    selectMoneyTrackAndLesson,
    submitMoneyExercise,
    saveMoneyLessonToRecall,
  } = useAppStore();
  const mp = sanitizeMoneyPillarState(state.moneyPillar);

  const selectedTrack =
    MONEY_TRACKS.find((t) => t.id === mp.selectedTrackId) ?? MONEY_TRACKS[0];
  const trackLessons = MONEY_LESSONS.filter((l) => l.trackId === selectedTrack.id);
  const selectedLesson =
    trackLessons.find((l) => l.id === mp.selectedLessonId) ??
    trackLessons[0] ??
    MONEY_LESSONS[0];

  const [selectedOption, setSelectedOption] = useState<number | null>(null);
  const [numericDraft, setNumericDraft] = useState('');
  const [reflectionDraft, setReflectionDraft] = useState('');
  const [feedback, setFeedback] = useState<{ passed: boolean; text: string } | null>(null);

  useEffect(() => {
    setSelectedOption(null);
    setNumericDraft('');
    setReflectionDraft('');
    const latest = mp.exerciseAttempts.find((a) => a.lessonId === selectedLesson.id);
    if (latest) {
      setFeedback({ passed: latest.passed, text: latest.feedback });
    } else {
      setFeedback(null);
    }
  }, [selectedLesson.id]); // eslint-disable-line react-hooks/exhaustive-deps

  const completedCount = Object.values(mp.lessonProgress).filter((p) => p.exercisePassed).length;
  const lessonProg = mp.lessonProgress[selectedLesson.id];
  const isInRecall = state.learnedItems.some(
    (it) =>
      it.title.toLowerCase() === selectedLesson.title.toLowerCase() &&
      it.category === 'Money & Business'
  );

  return (
    <div className="space-y-4">
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="font-display text-base font-semibold text-[var(--text)]">
              7-Track Financial & Venture Curriculum
            </h2>
            <p className="text-xs text-[var(--text-2)]">
              {completedCount}/{MONEY_LESSONS.length} lessons verified with applied exercises
            </p>
          </div>
          <span className="rounded-[var(--radius-small)] bg-[var(--ember-soft)] px-2.5 py-1 font-mono-num text-xs font-semibold text-[var(--ember-text)]">
            Track {selectedTrack.order}/7
          </span>
        </div>

        <div className="flex flex-wrap gap-1.5" role="tablist" aria-label="Curriculum tracks">
          {MONEY_TRACKS.map((trk) => {
            const active = trk.id === selectedTrack.id;
            const trkLessons = MONEY_LESSONS.filter((l) => l.trackId === trk.id);
            const trkDone = trkLessons.filter((l) => mp.lessonProgress[l.id]?.exercisePassed).length;
            return (
              <button
                key={trk.id}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => {
                  const first = MONEY_LESSONS.find((l) => l.trackId === trk.id);
                  selectMoneyTrackAndLesson(trk.id, first?.id);
                }}
                className={`min-h-[36px] rounded-[var(--radius-ctrl)] border px-3 py-1.5 text-left text-xs font-medium transition-colors ${
                  active
                    ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                {trk.order}. {trk.title}{' '}
                <span className="font-mono-num opacity-80">
                  ({trkDone}/{trkLessons.length})
                </span>
              </button>
            );
          })}
        </div>

        <div className="cairn-sunken p-3 text-xs text-[var(--text-2)]">
          <p className="font-semibold text-[var(--text)]">{selectedTrack.title}</p>
          <p className="mt-0.5">{selectedTrack.subtitle}</p>
        </div>

        <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
          {trackLessons.map((lesson) => {
            const active = lesson.id === selectedLesson.id;
            const passed = Boolean(mp.lessonProgress[lesson.id]?.exercisePassed);
            return (
              <button
                key={lesson.id}
                type="button"
                onClick={() => selectMoneyTrackAndLesson(selectedTrack.id, lesson.id)}
                className={`flex min-h-[54px] items-start justify-between gap-2 rounded-[var(--radius-ctrl)] border p-2.5 text-left text-xs transition-colors ${
                  active
                    ? 'border-[var(--ember)] bg-[var(--surface-raised)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] hover:border-[var(--line-strong)]'
                }`}
              >
                <div className="min-w-0">
                  <p className="truncate font-semibold text-[var(--text)]">
                    L{lesson.order}: {lesson.title}
                  </p>
                  <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                    {lesson.estimatedMinutes} min
                  </p>
                </div>
                {passed && (
                  <CheckCircle2
                    className="h-4 w-4 shrink-0 text-[var(--ok)]"
                    aria-label="Exercise passed"
                  />
                )}
              </button>
            );
          })}
        </div>
      </section>

      <section className="cairn-card space-y-3.5">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div className="min-w-0 space-y-1">
            <div className="flex flex-wrap items-center gap-2">
              <BookOpen className="h-4 w-4 text-[var(--ember-text)]" />
              <h3 className="font-display text-base font-semibold text-[var(--text)]">
                {selectedLesson.title}
              </h3>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              Competency:{' '}
              {MONEY_COMPETENCIES.find((c) => c.id === selectedLesson.competencyId)?.title ??
                selectedLesson.competencyId}{' '}
              {lessonProg?.exercisePassed ? '· Passed' : ''}
            </p>
          </div>
          <button
            type="button"
            onClick={() => saveMoneyLessonToRecall(selectedLesson.id)}
            disabled={isInRecall}
            className={`inline-flex min-h-[36px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border px-3 text-xs font-semibold ${
              isInRecall
                ? 'border-[var(--ok)] bg-[var(--ok-soft)] text-[var(--ok)]'
                : 'border-[var(--line-strong)] bg-[var(--surface-sunken)] text-[var(--text)] hover:border-[var(--ember)]'
            }`}
          >
            <Brain className="h-3.5 w-3.5" />
            {isInRecall ? 'Saved in Active Recall' : 'Save to Active Recall'}
          </button>
        </div>

        <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
          <div className="cairn-sunken space-y-1.5 p-3">
            <p className="text-[11px] font-bold uppercase tracking-wider text-[var(--text-2)]">
              Core Concept
            </p>
            <p className="text-xs leading-relaxed text-[var(--text)]">
              {selectedLesson.coreConcept}
            </p>
          </div>
          <div className="cairn-sunken space-y-1.5 p-3">
            <p className="text-[11px] font-bold uppercase tracking-wider text-[var(--ember-text)]">
              Practical Action Today
            </p>
            <p className="text-xs leading-relaxed text-[var(--text)]">
              {selectedLesson.practicalAction}
            </p>
          </div>
        </div>

        <div className="rounded-[var(--radius-small)] border border-[var(--warn)]/40 bg-[var(--warn-soft)] px-3 py-2 text-xs text-[var(--text)]">
          <span className="font-semibold">Honest caveat:</span> {selectedLesson.honestCaveat}
        </div>

        <div className="space-y-3 border-t border-[var(--line)] pt-3">
          <p className="text-xs font-semibold text-[var(--text)]">
            Applied Exercise · {selectedLesson.exercise.prompt}
          </p>

          {(selectedLesson.exercise.kind === 'multiple_choice' ||
            selectedLesson.exercise.kind === 'decision_check') && (
            <div className="space-y-2">
              {selectedLesson.exercise.options.map((opt, idx) => {
                const chosen = selectedOption === idx;
                return (
                  <button
                    key={opt}
                    type="button"
                    onClick={() => setSelectedOption(idx)}
                    className={`flex w-full items-start gap-2 rounded-[var(--radius-ctrl)] border px-3 py-2 text-left text-xs transition-colors ${
                      chosen
                        ? 'border-[var(--ember)] bg-[var(--ember-soft)] font-semibold text-[var(--text)]'
                        : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                    }`}
                  >
                    <span className="font-mono-num shrink-0 font-semibold">{idx + 1}.</span>
                    <span>{opt}</span>
                  </button>
                );
              })}
            </div>
          )}

          {selectedLesson.exercise.kind === 'unit_economics_calc' && (
            <div className="space-y-1.5">
              <label
                htmlFor="money-ex-numeric"
                className="block text-xs text-[var(--text-2)]"
              >
                Enter numeric answer ({selectedLesson.exercise.rubricHint})
              </label>
              <input
                id="money-ex-numeric"
                type="text"
                inputMode="decimal"
                value={numericDraft}
                onChange={(e) => setNumericDraft(e.target.value)}
                placeholder="e.g. 2.5 or 600"
                className="w-full max-w-xs rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 py-2 font-mono-num text-sm text-[var(--text)]"
              />
            </div>
          )}

          {selectedLesson.exercise.kind === 'reflection' && (
            <div className="space-y-1.5">
              <label
                htmlFor="money-ex-reflection"
                className="block text-xs text-[var(--text-2)]"
              >
                {selectedLesson.exercise.rubricHint}
              </label>
              <textarea
                id="money-ex-reflection"
                rows={3}
                value={reflectionDraft}
                onChange={(e) => setReflectionDraft(e.target.value)}
                placeholder="Write a specific rule or real example (at least 20 characters)..."
                className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 py-2 text-xs text-[var(--text)]"
              />
            </div>
          )}

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => {
                const res = submitMoneyExercise(selectedLesson.id, {
                  selectedOptionIndex: selectedOption,
                  numericRaw: numericDraft,
                  reflectionText: reflectionDraft,
                });
                if (res) {
                  setFeedback({
                    passed: res.attempt.passed,
                    text: res.attempt.feedback,
                  });
                }
              }}
              className="min-h-[38px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-xs font-semibold text-[var(--on-ember)]"
            >
              Check Answer
            </button>
          </div>

          {feedback && (
            <div
              role="status"
              className={`rounded-[var(--radius-small)] border px-3 py-2 text-xs ${
                feedback.passed
                  ? 'border-[var(--ok)] bg-[var(--ok-soft)] text-[var(--ok)]'
                  : 'border-[var(--warn)] bg-[var(--warn-soft)] text-[var(--text)]'
              }`}
            >
              {feedback.text}
            </div>
          )}
        </div>
      </section>

      <section className="cairn-card space-y-3">
        <div>
          <h3 className="font-display text-sm font-semibold text-[var(--text)]">
            12-Competency Mastery Matrix
          </h3>
          <p className="text-xs text-[var(--text-2)]">
            Progress advances from Unstarted (0) to Retained (6) via exercises, SM-2 recall, and real retro evidence.
          </p>
        </div>
        <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-3">
          {MONEY_COMPETENCIES.map((cmp) => {
            const stage = mp.competencyStages[cmp.id] ?? 0;
            const stageLabel = COMPETENCY_STAGE_LABELS[stage] ?? 'Unstarted';
            const pct = Math.min(100, Math.round((stage / 6) * 100));
            return (
              <div key={cmp.id} className="cairn-sunken space-y-1.5 p-3">
                <div className="flex items-center justify-between gap-2">
                  <span className="truncate text-xs font-semibold text-[var(--text)]">
                    {cmp.title}
                  </span>
                  <span className="font-mono-num shrink-0 text-[11px] font-semibold text-[var(--ember-text)]">
                    {stage}/6 · {stageLabel}
                  </span>
                </div>
                <p className="text-[11px] text-[var(--text-2)]">{cmp.outcomeSummary}</p>
                <div className="h-1.5 overflow-hidden rounded-full bg-[var(--line)]">
                  <div
                    className="h-full rounded-full bg-[var(--ember)]"
                    style={{ width: `${pct}%` }}
                  />
                </div>
              </div>
            );
          })}
        </div>
      </section>
    </div>
  );
};

const MODEL_CATEGORIES = [
  'All',
  'Career',
  'Services',
  'Agencies',
  'Products',
  'Distribution',
  'Commerce',
] as const;

export const MoneyModelsSection: React.FC = () => {
  const {
    state,
    createMoneyVenture,
    selectMoneyTab,
    selectMoneyTrackAndLesson,
    selectMoneyProgramme,
  } = useAppStore();
  const mp = sanitizeMoneyPillarState(state.moneyPillar);
  const [catFilter, setCatFilter] = useState<(typeof MODEL_CATEGORIES)[number]>('All');

  const filteredPlaybooks = MONEY_BUSINESS_MODEL_PLAYBOOKS.filter((pb) => {
    if (catFilter === 'All') return true;
    return MONEY_MODEL_METADATA[pb.kind]?.group === catFilter;
  });

  return (
    <div className="space-y-4">
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="font-display text-base font-semibold text-[var(--text)]">
              10 Career & Venture Business Model Playbooks
            </h2>
            <p className="text-xs text-[var(--text-2)]">
              Compare skill prerequisites, validation sequence, unit economics, and honest failure modes before committing.
            </p>
          </div>
          <Compass className="h-5 w-5 text-[var(--ember-text)]" />
        </div>

        <div className="flex flex-wrap gap-1.5">
          {MODEL_CATEGORIES.map((cat) => {
            const active = catFilter === cat;
            return (
              <button
                key={cat}
                type="button"
                onClick={() => setCatFilter(cat)}
                className={`min-h-[34px] rounded-[var(--radius-ctrl)] border px-3 text-xs font-medium ${
                  active
                    ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                }`}
              >
                {cat}
              </button>
            );
          })}
        </div>
      </section>

      <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
        {filteredPlaybooks.map((pb) => {
          const groupLabel = MONEY_MODEL_METADATA[pb.kind]?.group ?? 'Venture';
          return (
            <article key={pb.kind} className="cairn-card flex flex-col justify-between space-y-3">
              <div className="space-y-2.5">
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <span className="inline-block rounded-[var(--radius-small)] bg-[var(--surface-sunken)] px-2 py-0.5 text-[10px] font-bold uppercase tracking-wider text-[var(--text-2)]">
                      {groupLabel}
                    </span>
                    <h3 className="mt-1 font-display text-sm font-semibold text-[var(--text)]">
                      {pb.title}
                    </h3>
                    <p className="text-xs text-[var(--text-2)]">{pb.tagline}</p>
                  </div>
                  <Briefcase className="h-4 w-4 shrink-0 text-[var(--ember-text)]" />
                </div>

                <div className="grid grid-cols-2 gap-2 text-[11px]">
                  <div className="cairn-sunken p-2">
                    <span className="text-[var(--text-2)]">Capital:</span>{' '}
                    <span className="font-semibold text-[var(--text)]">{pb.capitalProfile}</span>
                  </div>
                  <div className="cairn-sunken p-2">
                    <span className="text-[var(--text-2)]">First Signal:</span>{' '}
                    <span className="font-semibold text-[var(--text)]">{pb.timeToFirstSignal}</span>
                  </div>
                </div>

                <div className="space-y-1 text-xs">
                  <p className="font-semibold text-[var(--text)]">Prerequisites:</p>
                  <p className="text-[var(--text-2)]">{pb.prerequisites.join(' · ')}</p>
                </div>

                <div className="space-y-1 text-xs">
                  <p className="font-semibold text-[var(--text)]">Validation Sequence:</p>
                  <ol className="list-decimal space-y-0.5 pl-4 text-[var(--text-2)]">
                    {pb.validationSteps.map((st) => (
                      <li key={st}>{st}</li>
                    ))}
                  </ol>
                </div>

                <div className="space-y-1 text-xs">
                  <p className="font-semibold text-[var(--text)]">Unit Economics Focus:</p>
                  <p className="text-[var(--text-2)]">{pb.unitEconomicsFocus.join(' · ')}</p>
                </div>

                <div className="flex items-start gap-1.5 rounded-[var(--radius-small)] bg-[var(--danger-soft)] px-2.5 py-2 text-[11px] text-[var(--danger)]">
                  <ShieldAlert className="mt-0.5 h-3.5 w-3.5 shrink-0" />
                  <span>
                    <strong className="font-semibold">Risks:</strong> {pb.commonRisks.join(' · ')}
                  </span>
                </div>

                <p className="text-[11px] text-[var(--text-2)]">
                  <strong className="text-[var(--text)]">Honest reality:</strong> {pb.honestCaveat}
                </p>
              </div>

              <button
                type="button"
                onClick={() =>
                  createMoneyVenture({
                    name: pb.title,
                    modelKind: pb.kind,
                    currencyCode: mp.primaryCurrencyCode,
                    problemStatement: pb.validationSteps[0] ?? pb.tagline,
                  })
                }
                className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 text-xs font-semibold text-[var(--on-primary)]"
              >
                Start Evaluating as Venture
              </button>
            </article>
          );
        })}
      </div>

      {/* Dedicated Investing Education & Long-Term Wealth card */}
      <section className="cairn-card space-y-3 border-[var(--ember)]/40">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div className="space-y-1">
            <div className="flex items-center gap-2">
              <TrendingUp className="h-4 w-4 text-[var(--ember-text)]" />
              <h3 className="font-display text-base font-semibold text-[var(--text)]">
                Investing Education & Long-Term Wealth Foundation
              </h3>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              Educational module only: build emergency reserves first, eliminate high-interest debt, study asset classes, diversification, fees, horizon, and downside tolerance before allocating capital. No stock picks or guaranteed yields.
            </p>
          </div>
        </div>
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => {
              selectMoneyTrackAndLesson('trk_investing', 'ml_inv_01');
              selectMoneyTab('learn');
            }}
            className="min-h-[36px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3.5 text-xs font-semibold text-[var(--on-ember)]"
          >
            Open Track 7: Investing Literacy
          </button>
          <button
            type="button"
            onClick={() => {
              selectMoneyProgramme('prog_wealth_literacy_45d');
              selectMoneyTab('programs');
            }}
            className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3.5 text-xs font-semibold text-[var(--text)]"
          >
            Open 45-Day Wealth Foundations Path
          </button>
        </div>
      </section>
    </div>
  );
};
