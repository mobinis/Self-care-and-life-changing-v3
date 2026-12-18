import React, { useMemo, useState } from 'react';
import { BookOpen, Brain, Check, Eye, Plus, Sparkles } from 'lucide-react';
import {
  FEYNMAN_PROMPT_MODES,
  evaluateFeynmanCalibration,
} from '../engines/feynmanAndSm2Engine';
import { todayStr } from '../engines/scienceAndSky';
import { useAppStore } from '../store/AppStore';
import type { FeynmanAttempt } from '../types';

export const FeynmanStudio: React.FC = () => {
  const { state, recordFeynmanAttempt, addLearnedItem } = useAppStore();
  const today = todayStr();

  const dueTopics = useMemo(
    () => state.learnedItems.filter((l) => l.nextReviewDate <= today),
    [state.learnedItems, today]
  );

  const [selectedTopicId, setSelectedTopicId] = useState(
    () => dueTopics[0]?.id ?? state.learnedItems[0]?.id ?? ''
  );
  const [selectedModeId, setSelectedModeId] = useState(FEYNMAN_PROMPT_MODES[0].id);
  const [showAllModes, setShowAllModes] = useState(false);
  const [confidence, setConfidence] = useState(3);
  const [explanationText, setExplanationText] = useState('');
  const [step, setStep] = useState<'write' | 'compare' | 'saved'>('write');
  const [difficulty, setDifficulty] = useState<FeynmanAttempt['difficulty']>('good');
  const [missingPieceNote, setMissingPieceNote] = useState('');
  const [creatingTopic, setCreatingTopic] = useState(false);
  const [newTitle, setNewTitle] = useState('');
  const [newPrompt, setNewPrompt] = useState('');
  const [newAnswer, setNewAnswer] = useState('');

  const activeTopic =
    state.learnedItems.find((l) => l.id === selectedTopicId) ?? state.learnedItems[0];
  const activeMode =
    FEYNMAN_PROMPT_MODES.find((m) => m.id === selectedModeId) ?? FEYNMAN_PROMPT_MODES[0];

  const displayedModes = showAllModes
    ? FEYNMAN_PROMPT_MODES
    : FEYNMAN_PROMPT_MODES.filter((m) => m.isRecommended);

  const liveCalibration = useMemo(
    () => evaluateFeynmanCalibration(confidence, difficulty, explanationText),
    [confidence, difficulty, explanationText]
  );

  const handleSaveAttempt = () => {
    if (!activeTopic || !explanationText.trim()) return;
    recordFeynmanAttempt({
      topicId: activeTopic.id,
      modeId: activeMode.id,
      explanationText: explanationText.trim(),
      confidence1to5: confidence,
      difficulty,
      missingPieceNote: missingPieceNote.trim(),
    });
    setStep('saved');
  };

  const resetForNext = () => {
    setExplanationText('');
    setMissingPieceNote('');
    setStep('write');
    setConfidence(3);
  };

  return (
    <div className="space-y-3" data-testid="feynman-studio">
      {/* Studio Overview Bar */}
      <section className="cairn-card flex flex-wrap items-center justify-between gap-2">
        <div>
          <h3 className="font-display text-base font-semibold text-[var(--text)]">
            Feynman Active Recall Studio
          </h3>
          <p className="font-mono-num text-xs text-[var(--text-2)]">
            {dueTopics.length} due now · {state.learnedItems.length} concepts · {state.feynmanAttempts.length} logged teach-backs
          </p>
        </div>
        <button
          type="button"
          onClick={() => setCreatingTopic((c) => !c)}
          className="flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold"
        >
          <Plus className="h-3.5 w-3.5" />
          {creatingTopic ? 'Cancel' : 'New Concept'}
        </button>
      </section>

      {creatingTopic && (
        <section className="cairn-card space-y-2">
          <h4 className="text-xs font-semibold text-[var(--text)]">Add Concept to Recall Studio</h4>
          <input
            type="text"
            value={newTitle}
            onChange={(e) => setNewTitle(e.target.value)}
            placeholder="Concept name..."
            className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
          />
          <input
            type="text"
            value={newPrompt}
            onChange={(e) => setNewPrompt(e.target.value)}
            placeholder="Retrieval prompt..."
            className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
          />
          <textarea
            rows={2}
            value={newAnswer}
            onChange={(e) => setNewAnswer(e.target.value)}
            placeholder="Concise reference summary..."
            className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 text-xs"
          />
          <button
            type="button"
            onClick={() => {
              if (!newTitle.trim()) return;
              addLearnedItem(newTitle, newAnswer, newPrompt, newAnswer, 'learn');
              setNewTitle('');
              setNewPrompt('');
              setNewAnswer('');
              setCreatingTopic(false);
            }}
            className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
          >
            Save Concept
          </button>
        </section>
      )}

      {activeTopic && (
        <div className="grid grid-cols-1 gap-3 lg:grid-cols-[minmax(0,1fr)_320px]">
          {/* Primary Teach-Back Stage */}
          <section className="cairn-card space-y-3">
            {/* Topic Picker */}
            <div className="flex flex-wrap items-center justify-between gap-2">
              <select
                value={activeTopic.id}
                onChange={(e) => {
                  setSelectedTopicId(e.target.value);
                  resetForNext();
                }}
                aria-label="Select recall concept"
                className="min-h-[38px] max-w-full flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs font-semibold"
              >
                {state.learnedItems.map((item) => (
                  <option key={item.id} value={item.id}>
                    {item.nextReviewDate <= today ? '[Due] ' : ''}
                    {item.title} ({item.intervalDays}d)
                  </option>
                ))}
              </select>
              <span className="font-mono-num text-xs text-[var(--ember-text)]">
                Next: {activeTopic.nextReviewDate <= today ? 'Due Today' : activeTopic.nextReviewDate}
              </span>
            </div>

            {/* 18 Prompt Mode Selector */}
            <div className="space-y-1.5">
              <div className="flex items-center justify-between text-xs">
                <span className="font-semibold text-[var(--text-2)]">Explain Lens (18 Modes)</span>
                <button
                  type="button"
                  onClick={() => setShowAllModes((v) => !v)}
                  className="text-[11px] font-semibold text-[var(--ember-text)]"
                >
                  {showAllModes ? 'Show Recommended (5)' : 'Show All 18 Modes'}
                </button>
              </div>
              <div className="flex flex-wrap gap-1.5">
                {displayedModes.map((mode) => (
                  <button
                    key={mode.id}
                    type="button"
                    onClick={() => setSelectedModeId(mode.id)}
                    className={`min-h-[32px] whitespace-nowrap rounded-[var(--radius-ctrl)] border px-2.5 text-[11px] font-semibold ${
                      selectedModeId === mode.id
                        ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                        : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                    }`}
                  >
                    {mode.shortLabel}
                  </button>
                ))}
              </div>
            </div>

            {/* Active Mode Prompt Box */}
            <div className="cairn-sunken space-y-1 p-3">
              <p className="text-xs font-semibold text-[var(--text)]">
                {activeMode.buildPrompt(activeTopic.title)}
              </p>
              <p className="text-[11px] text-[var(--text-2)]">{activeMode.hint}</p>
            </div>

            {/* Step 1: Pre-Reveal Confidence & Blind Teach-Back */}
            {step === 'write' && (
              <div className="space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 py-2 text-xs">
                  <span className="font-semibold text-[var(--text-2)]">
                    Confidence before peeking (1 = foggy, 5 = crystal)
                  </span>
                  <div className="flex gap-1">
                    {[1, 2, 3, 4, 5].map((c) => (
                      <button
                        key={c}
                        type="button"
                        onClick={() => setConfidence(c)}
                        className={`h-7 w-7 rounded font-mono-num text-xs font-bold ${
                          confidence === c
                            ? 'bg-[var(--ember)] text-[var(--on-ember)]'
                            : 'border border-[var(--line)] bg-[var(--surface)]'
                        }`}
                      >
                        {c}
                      </button>
                    ))}
                  </div>
                </div>

                <textarea
                  rows={5}
                  value={explanationText}
                  onChange={(e) => setExplanationText(e.target.value)}
                  placeholder="Write your plain-English explanation from memory before checking the reference..."
                  className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-3 text-xs leading-relaxed text-[var(--text)]"
                />

                <button
                  type="button"
                  onClick={() => {
                    if (!explanationText.trim()) return;
                    setStep('compare');
                  }}
                  disabled={!explanationText.trim()}
                  className="flex min-h-[42px] w-full items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)] disabled:opacity-50"
                >
                  <Eye className="h-4 w-4" />
                  Compare Against Reference
                </button>
              </div>
            )}

            {/* Step 2: Reference Comparison + Calibration Check */}
            {step === 'compare' && (
              <div className="space-y-3">
                <div className="grid grid-cols-1 gap-2.5 md:grid-cols-2">
                  <div className="cairn-sunken space-y-1 p-3">
                    <p className="text-[11px] font-semibold uppercase text-[var(--text-3)]">
                      Your Recall Attempt
                    </p>
                    <p className="text-xs leading-relaxed text-[var(--text)]">{explanationText}</p>
                  </div>
                  <div className="cairn-sunken space-y-1 p-3">
                    <p className="text-[11px] font-semibold uppercase text-[var(--ember-text)]">
                      Reference Answer
                    </p>
                    <p className="text-xs leading-relaxed text-[var(--text)]">
                      {activeTopic.answer || activeTopic.takeaway}
                    </p>
                  </div>
                </div>

                <div className="space-y-1.5">
                  <p className="text-xs font-semibold text-[var(--text-2)]">
                    How accurate was your recall?
                  </p>
                  <div className="grid grid-cols-4 gap-1.5">
                    {(
                      [
                        { id: 'hard', label: 'Hard (1d)' },
                        { id: 'fuzzy', label: 'Fuzzy (2d)' },
                        { id: 'good', label: 'Good (5d)' },
                        { id: 'easy', label: 'Easy (12d)' },
                      ] as const
                    ).map((d) => (
                      <button
                        key={d.id}
                        type="button"
                        onClick={() => setDifficulty(d.id)}
                        className={`min-h-[36px] rounded-[var(--radius-ctrl)] border text-xs font-semibold ${
                          difficulty === d.id
                            ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                            : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                        }`}
                      >
                        {d.label}
                      </button>
                    ))}
                  </div>
                </div>

                {/* Koriat Calibration Feedback Banner */}
                <div
                  className={`rounded-[var(--radius-ctrl)] border p-3 text-xs ${
                    liveCalibration.miscalibrated
                      ? 'border-[var(--warn)]/45 bg-[var(--warn-soft)]'
                      : 'border-[var(--ok)]/40 bg-[var(--ok-soft)]'
                  }`}
                >
                  <p className="font-semibold text-[var(--text)]">{liveCalibration.label}</p>
                  <p className="mt-0.5 text-[11px] text-[var(--text-2)]">{liveCalibration.guidance}</p>
                </div>

                <input
                  type="text"
                  value={missingPieceNote}
                  onChange={(e) => setMissingPieceNote(e.target.value)}
                  placeholder="What nuance or step was missing? (Saved to memory note)"
                  className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs"
                />

                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => setStep('write')}
                    className="min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] px-4 text-xs font-semibold"
                  >
                    Revise
                  </button>
                  <button
                    type="button"
                    onClick={handleSaveAttempt}
                    className="flex min-h-[40px] flex-1 items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                  >
                    <Check className="h-4 w-4" />
                    Log Retrieval & Schedule (+25 XP)
                  </button>
                </div>
              </div>
            )}

            {/* Step 3: Logged Summary */}
            {step === 'saved' && (
              <div className="cairn-sunken space-y-2 p-4 text-center">
                <Sparkles className="mx-auto h-7 w-7 text-[var(--ember)]" />
                <p className="text-sm font-semibold text-[var(--text)]">{liveCalibration.label}</p>
                <p className="text-xs text-[var(--text-2)]">{liveCalibration.guidance}</p>
                <button
                  type="button"
                  onClick={resetForNext}
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-4 text-xs font-semibold text-[var(--on-primary)]"
                >
                  Practice Another Angle
                </button>
              </div>
            )}
          </section>

          {/* Right Column: Recent Calibration Attempts */}
          <aside className="cairn-card space-y-2.5">
            <div className="flex items-center gap-1.5">
              <Brain className="h-4 w-4 text-[var(--ember-text)]" />
              <h4 className="text-xs font-semibold uppercase tracking-wide text-[var(--text-2)]">
                Recent Attempts
              </h4>
            </div>
            {state.feynmanAttempts.length === 0 ? (
              <p className="text-xs text-[var(--text-2)]">
                Teach-back attempts appear here with confidence calibration checks.
              </p>
            ) : (
              <div className="space-y-2">
                {state.feynmanAttempts.slice(0, 6).map((att) => (
                  <div key={att.id} className="cairn-sunken space-y-1 p-2.5 text-xs">
                    <div className="flex items-center justify-between gap-2">
                      <span className="truncate font-semibold text-[var(--text)]">{att.topicTitle}</span>
                      <span className="font-mono-num text-[10px] uppercase text-[var(--ember-text)]">
                        Conf {att.confidence1to5}/5 · {att.difficulty}
                      </span>
                    </div>
                    <p className="line-clamp-2 text-[11px] text-[var(--text-2)]">{att.explanationText}</p>
                    {att.missingPieceNote && (
                      <p className="text-[11px] text-[var(--warn)]">Gap: {att.missingPieceNote}</p>
                    )}
                  </div>
                ))}
              </div>
            )}
            <div className="border-t border-[var(--line)] pt-2 text-[11px] text-[var(--text-3)]">
              <span className="inline-flex items-center gap-1">
                <BookOpen className="h-3 w-3" /> Spaced intervals follow SM-2 retrieval strength.
              </span>
            </div>
          </aside>
        </div>
      )}
    </div>
  );
};
