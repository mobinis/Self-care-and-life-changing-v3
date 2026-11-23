import React, { useMemo, useState } from 'react';
import { useApp } from '../../context/AppContext';
import type { FeynmanReviewChoice } from '../../types';
import {
  FEYNMAN_PROMPT_MODES,
  RECOMMENDED_FEYNMAN_MODES,
  MORE_FEYNMAN_MODES,
  buildFeynmanPromptText,
  evaluateFeynmanAttempt,
  computeSimpleNextReviewDate,
  SIMPLE_REVIEW_OPTIONS,
  type FeynmanPromptModeId,
} from '../../utils/feynmanEngine';
import { DateUtils } from '../../utils/dateUtils';
import { BookOpen, ChevronDown, ChevronUp, CheckCircle2, RotateCcw, Sparkles, Clock } from 'lucide-react';

export interface FeynmanTopicOption {
  id: string;
  title: string;
  sourceType: 'learnStack' | 'learnedItems' | 'custom';
  referenceAnswer?: string;
  dueDate?: string | null;
  category?: string;
}

interface FeynmanGuidedLoopProps {
  initialTopicId?: string | null;
}

export const FeynmanGuidedLoop: React.FC<FeynmanGuidedLoopProps> = ({ initialTopicId }) => {
  const { state, recordRecallAttempt } = useApp();
  const today = DateUtils.todayStr();

  const topics = useMemo<FeynmanTopicOption[]>(() => {
    const fromLearned = (state.learnedItems || []).map(item => ({
      id: item.id,
      title: item.title,
      sourceType: 'learnedItems' as const,
      referenceAnswer: item.recallAnswer || item.keyTakeaway || item.takeaway,
      dueDate: item.nextReviewDate,
      category: item.domain || item.category || 'Wisdom',
    }));
    const fromStack = (state.learnStack || []).map(item => ({
      id: item.id,
      title: item.title,
      sourceType: 'learnStack' as const,
      referenceAnswer: item.summary,
      dueDate: item.nextReviewDue,
      category: item.category,
    }));

    const combined = [...fromLearned, ...fromStack];
    // Due items first
    return combined.sort((a, b) => {
      const aDue = !a.dueDate || a.dueDate <= today ? 0 : 1;
      const bDue = !b.dueDate || b.dueDate <= today ? 0 : 1;
      if (aDue !== bDue) return aDue - bDue;
      return a.title.localeCompare(b.title);
    });
  }, [state.learnedItems, state.learnStack, today]);

  const [selectedTopicId, setSelectedTopicId] = useState<string>(() => {
    if (initialTopicId) return initialTopicId;
    return topics[0]?.id || 'custom_topic';
  });
  const [customTopicTitle, setCustomTopicTitle] = useState('');
  const [modeId, setModeId] = useState<FeynmanPromptModeId>('explain_simply');
  const [showMoreModes, setShowMoreModes] = useState(false);

  // Guided loop state
  const [answer, setAnswer] = useState('');
  const [confidence, setConfidence] = useState<1 | 2 | 3 | 4 | 5 | undefined>(undefined);
  const [isRevealed, setIsRevealed] = useState(false);
  const [missingPieceNote, setMissingPieceNote] = useState('');
  const [selectedReviewChoice, setSelectedReviewChoice] = useState<FeynmanReviewChoice>('few_days');
  const [lastSavedNotice, setLastSavedNotice] = useState<string | null>(null);

  const selectedTopic = useMemo<FeynmanTopicOption>(() => {
    const found = topics.find(t => t.id === selectedTopicId);
    if (found) return found;
    return {
      id: 'custom_topic',
      title: customTopicTitle.trim() || 'Free topic',
      sourceType: 'custom',
      referenceAnswer: undefined,
      dueDate: null,
    };
  }, [topics, selectedTopicId, customTopicTitle]);

  const activePromptText = useMemo(
    () => buildFeynmanPromptText(modeId, selectedTopic.title),
    [modeId, selectedTopic.title]
  );

  const activeModeMeta = useMemo(
    () => FEYNMAN_PROMPT_MODES.find(m => m.id === modeId) || FEYNMAN_PROMPT_MODES[0],
    [modeId]
  );

  const feedback = useMemo(() => {
    if (!isRevealed) return null;
    return evaluateFeynmanAttempt({
      modeId,
      topicTitle: selectedTopic.title,
      answer,
      referenceAnswer: selectedTopic.referenceAnswer,
      confidence,
    });
  }, [isRevealed, modeId, selectedTopic, answer, confidence]);

  const resetAttemptDraft = () => {
    setAnswer('');
    setConfidence(undefined);
    setIsRevealed(false);
    setMissingPieceNote('');
  };

  const handleSaveSession = () => {
    const sched = computeSimpleNextReviewDate(selectedReviewChoice, today);
    const evaluated = evaluateFeynmanAttempt({
      modeId,
      topicTitle: selectedTopic.title,
      answer,
      referenceAnswer: selectedTopic.referenceAnswer,
      confidence,
    });

    recordRecallAttempt({
      topicId: selectedTopic.id,
      promptType: modeId,
      promptText: activePromptText,
      answer: answer.trim(),
      modality: 'text',
      confidence,
      feedbackViewed: isRevealed,
      feedbackSummary: evaluated.specificMove,
      missingPieceNote: missingPieceNote.trim() || undefined,
      nextReviewChoice: sched.choice,
      nextReviewAt: sched.nextReviewDate,
      sourceType: selectedTopic.sourceType === 'custom' ? undefined : selectedTopic.sourceType,
      intervalDays: sched.intervalDays,
    });

    setLastSavedNotice(`Saved "${selectedTopic.title}" (${activeModeMeta.shortLabel}) · Next review: ${sched.label} (${sched.nextReviewDate})`);
    resetAttemptDraft();

    // Advance smoothly to next due topic if available
    const currentIndex = topics.findIndex(t => t.id === selectedTopic.id);
    if (currentIndex >= 0 && topics.length > 1) {
      const next = topics[(currentIndex + 1) % topics.length];
      setSelectedTopicId(next.id);
    }
  };

  const recentAttempts = (state.recallAttempts || []).slice(0, 4);

  return (
    <section
      aria-label="Feynman guided recall loop"
      className="rounded-3xl border border-[var(--border-subtle)] bg-[var(--surface-card)] p-4 sm:p-5 flex flex-col gap-4 shadow-xs"
    >
      <div className="flex items-start justify-between gap-3 flex-wrap">
        <div>
          <div className="text-xs font-bold uppercase tracking-wider text-[var(--accent-sage)] flex items-center gap-1.5">
            <BookOpen className="w-3.5 h-3.5" />
            <span>Guided Feynman Recall</span>
          </div>
          <h2 className="text-base sm:text-lg font-black text-[var(--text-primary)] mt-0.5">
            Retrieve briefly, check gaps, choose when to revisit
          </h2>
          <p className="text-xs text-[var(--text-muted)] mt-0.5">
            Confidence and correctness are separate — no long essays or false percentages.
          </p>
        </div>
      </div>

      {lastSavedNotice && (
        <div
          role="status"
          className="p-3 rounded-2xl bg-emerald-500/10 border border-emerald-500/30 text-xs font-bold text-emerald-700 dark:text-emerald-300 flex items-center gap-2"
        >
          <CheckCircle2 className="w-4 h-4 shrink-0" />
          <span>{lastSavedNotice}</span>
        </div>
      )}

      {/* 1. Topic Selector */}
      <div className="flex flex-col gap-2">
        <label htmlFor="feynman-topic-select" className="text-xs font-bold text-[var(--text-secondary)]">
          Topic ({topics.filter(t => !t.dueDate || t.dueDate <= today).length} due)
        </label>
        <div className="flex flex-col sm:flex-row gap-2">
          <select
            id="feynman-topic-select"
            value={selectedTopicId}
            onChange={e => {
              setSelectedTopicId(e.target.value);
              resetAttemptDraft();
              setLastSavedNotice(null);
            }}
            className="min-h-[44px] flex-1 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs sm:text-sm font-bold text-[var(--text-primary)]"
          >
            {topics.map(t => {
              const due = !t.dueDate || t.dueDate <= today;
              return (
                <option key={t.id} value={t.id}>
                  {due ? '[Due] ' : ''}
                  {t.title}
                </option>
              );
            })}
            <option value="custom_topic">+ Custom quick topic (reflection)</option>
          </select>

          {selectedTopicId === 'custom_topic' && (
            <input
              type="text"
              value={customTopicTitle}
              onChange={e => setCustomTopicTitle(e.target.value)}
              placeholder="Enter any topic or idea..."
              aria-label="Custom topic title"
              className="min-h-[44px] flex-1 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-sm text-[var(--text-primary)]"
            />
          )}
        </div>
      </div>

      {/* 2. Prompt Modes (Recommended 6 first + More modes) */}
      <div className="flex flex-col gap-2">
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <span className="text-xs font-bold text-[var(--text-secondary)]">Prompt mode</span>
          <button
            type="button"
            onClick={() => setShowMoreModes(prev => !prev)}
            className="min-h-[44px] px-2.5 rounded-xl text-xs font-bold text-[var(--accent-sage)] flex items-center gap-1 hover:underline"
            aria-expanded={showMoreModes}
          >
            {showMoreModes ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
            <span>{showMoreModes ? 'Fewer modes' : `More modes (${MORE_FEYNMAN_MODES.length})`}</span>
          </button>
        </div>

        <div className="flex flex-wrap gap-1.5" role="group" aria-label="Recommended prompt modes">
          {RECOMMENDED_FEYNMAN_MODES.map(mode => (
            <button
              key={mode.id}
              type="button"
              onClick={() => {
                setModeId(mode.id);
                setIsRevealed(false);
              }}
              aria-pressed={modeId === mode.id}
              className={`min-h-[44px] px-3 rounded-xl text-xs font-bold border transition-colors ${
                modeId === mode.id
                  ? 'bg-[var(--accent-sage)] border-[var(--accent-sage)] text-white'
                  : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              {mode.shortLabel}
            </button>
          ))}
        </div>

        {showMoreModes && (
          <div className="flex flex-wrap gap-1.5 pt-2 border-t border-[var(--border-subtle)]" role="group" aria-label="Additional prompt modes">
            {MORE_FEYNMAN_MODES.map(mode => (
              <button
                key={mode.id}
                type="button"
                onClick={() => {
                  setModeId(mode.id);
                  setIsRevealed(false);
                }}
                aria-pressed={modeId === mode.id}
                className={`min-h-[44px] px-3 rounded-xl text-xs font-bold border transition-colors ${
                  modeId === mode.id
                    ? 'bg-[var(--accent-sage)] border-[var(--accent-sage)] text-white'
                    : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                }`}
              >
                {mode.shortLabel}
              </button>
            ))}
          </div>
        )}
      </div>

      {/* 3. Prompt Card & Short Retrieval Input */}
      <div className="p-3.5 sm:p-4 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-3">
        <div>
          <div className="text-[11px] font-bold uppercase tracking-wider text-[var(--accent-amber)]">
            {activeModeMeta.label}
          </div>
          <p className="text-sm sm:text-base font-bold text-[var(--text-primary)] mt-1">
            {activePromptText}
          </p>
          <p className="text-xs text-[var(--text-muted)] mt-0.5">{activeModeMeta.hint}</p>
        </div>

        <div className="flex flex-col gap-1">
          <label htmlFor="feynman-answer-input" className="text-xs font-bold text-[var(--text-secondary)]">
            Short answer (2–4 rough lines or keywords is plenty)
          </label>
          <textarea
            id="feynman-answer-input"
            rows={3}
            value={answer}
            onChange={e => setAnswer(e.target.value)}
            placeholder="Write what you remember from scratch before looking..."
            className="w-full p-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-sm text-[var(--text-primary)] focus:outline-none focus:border-[var(--accent-sage)]"
          />
        </div>

        {/* 4. Separate Confidence Rating (NOT mastery) */}
        <div className="flex flex-col gap-1.5">
          <span className="text-xs font-bold text-[var(--text-secondary)]">
            How sure do you feel about this answer? (Confidence 1–5, separate from accuracy)
          </span>
          <div className="flex items-center gap-1.5 flex-wrap" role="group" aria-label="Confidence rating 1 to 5">
            {([1, 2, 3, 4, 5] as const).map(level => (
              <button
                key={level}
                type="button"
                onClick={() => setConfidence(level)}
                aria-pressed={confidence === level}
                className={`min-h-[44px] min-w-[44px] px-3 rounded-xl text-xs font-bold border transition-colors ${
                  confidence === level
                    ? 'bg-[var(--accent-amber)] border-[var(--accent-amber)] text-white'
                    : 'bg-[var(--surface-card)] border-[var(--border-subtle)] text-[var(--text-secondary)]'
                }`}
              >
                {level}
              </button>
            ))}
          </div>
        </div>

        {!isRevealed ? (
          <div className="flex items-center justify-end gap-2 pt-1">
            <button
              type="button"
              onClick={() => setIsRevealed(true)}
              className="min-h-[44px] px-4 rounded-xl bg-[var(--accent-sage)] text-white text-xs font-bold flex items-center gap-1.5"
            >
              <Sparkles className="w-4 h-4" />
              <span>{selectedTopic.referenceAnswer ? 'Reveal reference & check' : 'Reflect & check gaps'}</span>
            </button>
          </div>
        ) : (
          feedback && (
            <div className="mt-1 pt-3 border-t border-[var(--border-subtle)] flex flex-col gap-3">
              {/* Reference OR Clearly Labeled Reflection Prompt */}
              <div className="p-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex flex-col gap-1.5">
                <div className="text-[11px] font-bold uppercase tracking-wider text-[var(--accent-sage)]">
                  {feedback.referenceBanner}
                </div>
                {feedback.referenceText ? (
                  <p className="text-xs sm:text-sm text-[var(--text-primary)] leading-relaxed">
                    {feedback.referenceText}
                  </p>
                ) : (
                  <p className="text-xs text-[var(--text-muted)]">
                    Ask yourself: Could I name what causes this, give a concrete example, and name one non-example?
                  </p>
                )}
              </div>

              {/* Honest Next-Move Feedback */}
              <div className="p-3 rounded-xl bg-amber-500/10 border border-amber-500/25 flex flex-col gap-1">
                <div className="text-xs font-bold text-[var(--text-primary)]">
                  Next useful move: {feedback.specificMove}
                </div>
                {feedback.confidenceNotice && (
                  <div className="text-xs text-[var(--text-secondary)]">
                    {feedback.confidenceNotice}
                  </div>
                )}
              </div>

              {/* 5. Missing Piece / Revise */}
              <div className="flex flex-col gap-1">
                <label htmlFor="feynman-missing-piece" className="text-xs font-bold text-[var(--text-secondary)]">
                  Missing piece or one-line revision (optional)
                </label>
                <input
                  id="feynman-missing-piece"
                  type="text"
                  value={missingPieceNote}
                  onChange={e => setMissingPieceNote(e.target.value)}
                  placeholder="Note what was missing or tighten your phrasing..."
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs sm:text-sm text-[var(--text-primary)]"
                />
              </div>

              {/* 6. Simple Adjustable Spaced Review */}
              <div className="flex flex-col gap-1.5">
                <span className="text-xs font-bold text-[var(--text-secondary)] flex items-center gap-1.5">
                  <Clock className="w-3.5 h-3.5 text-[var(--accent-sage)]" />
                  <span>When should this come back for review? (No alarms created)</span>
                </span>
                <div className="flex flex-wrap gap-1.5" role="group" aria-label="Next review interval">
                  {SIMPLE_REVIEW_OPTIONS.map(opt => (
                    <button
                      key={opt.choice}
                      type="button"
                      onClick={() => setSelectedReviewChoice(opt.choice)}
                      aria-pressed={selectedReviewChoice === opt.choice}
                      className={`min-h-[44px] px-3 py-1.5 rounded-xl text-xs font-bold border transition-colors ${
                        selectedReviewChoice === opt.choice
                          ? 'bg-[var(--accent-sage)] border-[var(--accent-sage)] text-white'
                          : 'bg-[var(--surface-card)] border-[var(--border-subtle)] text-[var(--text-secondary)]'
                      }`}
                    >
                      {opt.label}
                    </button>
                  ))}
                </div>
              </div>

              <div className="flex items-center justify-between gap-2 flex-wrap pt-1">
                <button
                  type="button"
                  onClick={resetAttemptDraft}
                  className="min-h-[44px] px-3 rounded-xl border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-muted)] flex items-center gap-1"
                >
                  <RotateCcw className="w-3.5 h-3.5" />
                  <span>Try again</span>
                </button>
                <button
                  type="button"
                  onClick={handleSaveSession}
                  className="min-h-[44px] px-4 rounded-xl bg-[var(--accent-sage)] text-white text-xs font-bold"
                >
                  Save recall attempt
                </button>
              </div>
            </div>
          )
        )}
      </div>

      {/* Recent Attempts Summary */}
      {recentAttempts.length > 0 && (
        <div className="pt-2 border-t border-[var(--border-subtle)] flex flex-col gap-2">
          <div className="text-xs font-bold uppercase tracking-wider text-[var(--text-muted)]">
            Recent recall sessions
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
            {recentAttempts.map(att => {
              const topicName = topics.find(t => t.id === att.topicId)?.title || att.topicId;
              return (
                <div
                  key={att.id}
                  className="p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs flex flex-col gap-0.5"
                >
                  <div className="font-bold text-[var(--text-primary)] truncate">{topicName}</div>
                  <div className="text-[var(--text-muted)]">
                    Mode: {att.promptType.replace('_', ' ')}
                    {att.confidence ? ` · Confidence ${att.confidence}/5` : ''}
                    {att.nextReviewAt ? ` · Revisit ${att.nextReviewAt}` : ''}
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}
    </section>
  );
};
