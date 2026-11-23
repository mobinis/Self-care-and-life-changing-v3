import React, { useMemo, useState } from 'react';
import {
  Brain,
  Check,
  ChevronDown,
  ChevronUp,
  Clock,
  Eye,
  Plus,
  RotateCcw,
  Volume2,
  X,
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import type { FeynmanReviewChoice } from '../../types';
import { DateUtils } from '../../utils/dateUtils';
import { soundManager } from '../../utils/soundHaptics';
import {
  buildCustomFeynmanTopic,
  buildFeynmanPromptText,
  buildFeynmanTopicDeck,
  computeSimpleNextReviewDate,
  evaluateFeynmanAttempt,
  getFeynmanPromptMode,
  MORE_FEYNMAN_MODES,
  RECOMMENDED_FEYNMAN_MODES,
  selectRecentRecallAttempts,
  SIMPLE_REVIEW_OPTIONS,
  type FeynmanDeckTopic,
  type FeynmanPromptModeId,
} from '../../utils/feynmanEngine';

interface BetaFeynmanLoopProps {
  selectedTopicId?: string | null;
  onTopicChange?: (topicId: string) => void;
  onScheduleTopic?: (topic: FeynmanDeckTopic) => void;
}

const CONFIDENCE_LEVELS: Array<{ value: 1 | 2 | 3 | 4 | 5; label: string }> = [
  { value: 1, label: 'Guessing' },
  { value: 2, label: 'Unsure' },
  { value: 3, label: 'Moderate' },
  { value: 4, label: 'Fairly sure' },
  { value: 5, label: 'Very sure' },
];

const DIFFICULTY_LEVELS: Array<{ value: 'easy' | 'okay' | 'hard'; label: string }> = [
  { value: 'easy', label: 'Easy' },
  { value: 'okay', label: 'Okay' },
  { value: 'hard', label: 'Hard' },
];

export const BetaFeynmanLoop: React.FC<BetaFeynmanLoopProps> = ({
  selectedTopicId,
  onTopicChange,
  onScheduleTopic,
}) => {
  const { state, recordRecallAttempt } = useApp();
  const today = DateUtils.todayStr();

  const deck = useMemo(
    () =>
      buildFeynmanTopicDeck(
        {
          learnedItems: state.learnedItems,
          learnStack: state.learnStack,
          recallAttempts: state.recallAttempts,
        },
        today
      ),
    [state.learnedItems, state.learnStack, state.recallAttempts, today]
  );

  const dueCount = useMemo(() => deck.filter(item => item.isDue).length, [deck]);

  const [internalTopicId, setInternalTopicId] = useState<string | null>(null);
  const [customTopic, setCustomTopic] = useState<FeynmanDeckTopic | null>(null);
  const [isQuickTopicOpen, setIsQuickTopicOpen] = useState(false);
  const [quickTitle, setQuickTitle] = useState('');
  const [quickReference, setQuickReference] = useState('');
  const [showAllTopics, setShowAllTopics] = useState(false);

  // Prompt mode & retrieval state
  const [modeId, setModeId] = useState<FeynmanPromptModeId>('explain_simply');
  const [showMoreModes, setShowMoreModes] = useState(false);
  const [loopStep, setLoopStep] = useState<'retrieve' | 'feedback'>('retrieve');
  const [answerModality, setAnswerModality] = useState<'text' | 'voice'>('text');
  const [isListening, setIsListening] = useState(false);
  const [draftAnswer, setDraftAnswer] = useState('');
  const [confidence, setConfidence] = useState<1 | 2 | 3 | 4 | 5 | undefined>(3);
  const [missingPieceNote, setMissingPieceNote] = useState('');
  const [difficulty, setDifficulty] = useState<'easy' | 'okay' | 'hard' | undefined>(undefined);
  const [reviewChoice, setReviewChoice] = useState<FeynmanReviewChoice>('few_days');
  const [justSavedLabel, setJustSavedLabel] = useState<string | null>(null);

  const hasSpeechRecognition =
    typeof window !== 'undefined' &&
    Boolean((window as any).SpeechRecognition || (window as any).webkitSpeechRecognition);

  const activeTopic: FeynmanDeckTopic | null = useMemo(() => {
    if (customTopic && (selectedTopicId === customTopic.id || internalTopicId === customTopic.id || deck.length === 0)) {
      return customTopic;
    }
    const targetId = selectedTopicId ?? internalTopicId;
    if (targetId) {
      const hit = deck.find(t => t.id === targetId);
      if (hit) return hit;
    }
    return deck[0] || customTopic || null;
  }, [customTopic, deck, internalTopicId, selectedTopicId]);

  const activeMode = getFeynmanPromptMode(modeId);
  const promptText = activeTopic
    ? buildFeynmanPromptText(modeId, activeTopic.title)
    : 'Pick or enter any concept to explain in plain words.';

  const feedback = useMemo(() => {
    if (!activeTopic || loopStep !== 'feedback') return null;
    return evaluateFeynmanAttempt({
      modeId,
      topicTitle: activeTopic.title,
      answer: draftAnswer,
      referenceAnswer: activeTopic.referenceAnswer,
      confidence,
    });
  }, [activeTopic, confidence, draftAnswer, loopStep, modeId]);

  const scheduledReviewPreview = useMemo(
    () => computeSimpleNextReviewDate(reviewChoice, today),
    [reviewChoice, today]
  );

  const recentAttempts = useMemo(
    () => selectRecentRecallAttempts(state.recallAttempts, 5),
    [state.recallAttempts]
  );

  const topicTitleMap = useMemo(() => {
    const map = new Map<string, string>();
    for (const item of deck) map.set(item.id, item.title);
    if (customTopic) map.set(customTopic.id, customTopic.title);
    return map;
  }, [deck, customTopic]);

  const resetAttemptDraft = () => {
    setLoopStep('retrieve');
    setDraftAnswer('');
    setConfidence(3);
    setMissingPieceNote('');
    setDifficulty(undefined);
    setReviewChoice('few_days');
  };

  const handleSelectTopic = (topic: FeynmanDeckTopic) => {
    soundManager.playChime('click');
    if (topic.source !== 'custom') {
      setCustomTopic(null);
    }
    setInternalTopicId(topic.id);
    onTopicChange?.(topic.id);
    setJustSavedLabel(null);
    resetAttemptDraft();
  };

  const handleCreateQuickTopic = (e: React.FormEvent) => {
    e.preventDefault();
    if (!quickTitle.trim()) return;
    const created = buildCustomFeynmanTopic(quickTitle, quickReference);
    soundManager.playChime('click');
    setCustomTopic(created);
    setInternalTopicId(created.id);
    onTopicChange?.(created.id);
    setQuickTitle('');
    setQuickReference('');
    setIsQuickTopicOpen(false);
    setJustSavedLabel(null);
    resetAttemptDraft();
  };

  const handleSpeakPrompt = () => {
    if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
      window.speechSynthesis.cancel();
      const utterance = new SpeechSynthesisUtterance(promptText);
      utterance.rate = 0.95;
      window.speechSynthesis.speak(utterance);
    }
  };

  const handleRevealFeedback = () => {
    soundManager.playChime('click');
    setJustSavedLabel(null);
    setLoopStep('feedback');
  };

  const handleSaveAndAdvance = () => {
    if (!activeTopic) return;
    const schedule = computeSimpleNextReviewDate(reviewChoice, today);
    const evaluated = evaluateFeynmanAttempt({
      modeId,
      topicTitle: activeTopic.title,
      answer: draftAnswer,
      referenceAnswer: activeTopic.referenceAnswer,
      confidence,
    });

    recordRecallAttempt({
      topicId: activeTopic.id,
      promptType: modeId,
      promptText,
      answer:
        draftAnswer.trim() ||
        (answerModality === 'voice' ? '(Explained aloud)' : undefined),
      modality: answerModality,
      confidence,
      difficulty,
      feedbackViewed: true,
      feedbackSummary: evaluated.specificMove,
      missingPieceNote: missingPieceNote.trim() || undefined,
      frictionNote: missingPieceNote.trim() || undefined,
      nextReviewChoice: schedule.choice,
      nextReviewAt: schedule.nextReviewDate,
      sourceType: activeTopic.source === 'custom' ? undefined : activeTopic.source,
      intervalDays: schedule.intervalDays,
    });

    const savedTitle = activeTopic.title;
    setJustSavedLabel(`Saved "${savedTitle}" · Next review ${schedule.nextReviewDate}`);

    // Advance to next due item if one remains
    const nextCandidate =
      deck.find(t => t.id !== activeTopic.id && t.isDue) ||
      deck.find(t => t.id !== activeTopic.id) ||
      null;

    if (nextCandidate && activeTopic.source !== 'custom') {
      setInternalTopicId(nextCandidate.id);
      onTopicChange?.(nextCandidate.id);
    } else if (activeTopic.source === 'custom') {
      setCustomTopic(null);
      if (deck[0]) {
        setInternalTopicId(deck[0].id);
        onTopicChange?.(deck[0].id);
      }
    }
    resetAttemptDraft();
  };

  const visibleDeckTopics = showAllTopics ? deck : deck.slice(0, 6);

  return (
    <section
      aria-label="Feynman Recall guided loop"
      className="flex flex-col gap-3 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] p-4 sm:p-5 shadow-[var(--shadow-card)]"
    >
      {/* Header & Deck Entry */}
      <div className="flex flex-wrap items-center justify-between gap-2 pb-3 border-b border-[var(--border-subtle)]">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="w-10 h-10 rounded-2xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] border border-[var(--accent-sage)]/30 flex items-center justify-center shrink-0">
            <Brain className="w-5 h-5" />
          </div>
          <div className="min-w-0">
            <div className="flex items-center gap-2 flex-wrap">
              <h2 className="text-base font-black text-[var(--text-primary)] tracking-tight">
                Feynman Recall
              </h2>
              <span className="text-[11px] font-mono font-bold px-2 py-0.5 rounded-full bg-[var(--accent-amber-light)] text-[var(--accent-amber)] border border-[var(--accent-amber)]/25">
                {dueCount} due today
              </span>
            </div>
            <p className="text-xs text-[var(--text-muted)] mt-0.5">
              One short prompt, confidence before reveal, honest comparison, simple spaced review.
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setIsQuickTopicOpen(prev => !prev);
          }}
          className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-xs font-bold text-[var(--text-primary)] flex items-center gap-1.5 transition-all"
        >
          {isQuickTopicOpen ? <X className="w-4 h-4" /> : <Plus className="w-4 h-4 text-[var(--accent-sage)]" />}
          <span>{isQuickTopicOpen ? 'Close' : 'Quick topic'}</span>
        </button>
      </div>

      {/* Save Confirmation Banner */}
      {justSavedLabel && (
        <div
          role="status"
          className="px-3.5 py-2.5 rounded-2xl bg-[var(--accent-sage-light)] border border-[var(--accent-sage)]/35 text-xs font-bold text-[var(--accent-sage)] flex items-center justify-between gap-2"
        >
          <span className="flex items-center gap-2">
            <Check className="w-4 h-4 shrink-0" />
            <span>{justSavedLabel}</span>
          </span>
          <button
            type="button"
            onClick={() => setJustSavedLabel(null)}
            aria-label="Dismiss save notice"
            className="min-w-[44px] min-h-[44px] p-2 rounded-lg hover:bg-[var(--surface-card)] flex items-center justify-center shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* Optional Quick Topic Composer */}
      {isQuickTopicOpen && (
        <form
          onSubmit={handleCreateQuickTopic}
          className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-2.5"
        >
          <div className="text-xs font-bold text-[var(--text-primary)]">
            Practice any concept right now
          </div>
          <input
            type="text"
            value={quickTitle}
            onChange={e => setQuickTitle(e.target.value)}
            placeholder="Topic title (e.g. Implementation Intentions)"
            aria-label="Quick topic title"
            className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-sm text-[var(--text-primary)] focus:outline-none focus:border-[var(--accent-sage)]"
          />
          <textarea
            value={quickReference}
            onChange={e => setQuickReference(e.target.value)}
            rows={2}
            placeholder="Optional reference summary to compare against after your attempt (leave blank for pure reflection)"
            aria-label="Optional reference answer"
            className="w-full p-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none focus:border-[var(--accent-sage)] resize-y"
          />
          <div className="flex items-center justify-end gap-2">
            <button
              type="button"
              onClick={() => setIsQuickTopicOpen(false)}
              className="min-h-[44px] px-3 py-2 rounded-xl text-xs font-bold text-[var(--text-muted)]"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={!quickTitle.trim()}
              className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--accent-sage)] text-white text-xs font-bold disabled:opacity-40 transition-all"
            >
              Start Recall
            </button>
          </div>
        </form>
      )}

      {/* 1-Tap Prompt Deck Queue */}
      {deck.length > 0 && (
        <div className="flex flex-col gap-2">
          <div className="flex items-center justify-between gap-2">
            <span className="text-[11px] font-bold uppercase tracking-wider text-[var(--text-muted)]">
              Topic Deck ({deck.length})
            </span>
            {deck.length > 6 && (
              <button
                type="button"
                onClick={() => setShowAllTopics(prev => !prev)}
                className="text-xs font-bold text-[var(--accent-sage)] hover:underline min-h-[44px] px-2 flex items-center"
              >
                {showAllTopics ? 'Show fewer' : `Show all (${deck.length})`}
              </button>
            )}
          </div>
          <div className="flex sm:flex-wrap gap-1.5 overflow-x-auto pb-1 sm:pb-0">
            {visibleDeckTopics.map(topic => {
              const isSelected = activeTopic?.id === topic.id;
              return (
                <button
                  key={`${topic.source}_${topic.id}`}
                  type="button"
                  onClick={() => handleSelectTopic(topic)}
                  aria-pressed={isSelected}
                  className={`min-h-[44px] px-3 py-2 rounded-xl text-xs font-bold flex items-center gap-1.5 border transition-all text-left shrink-0 sm:max-w-full ${
                    isSelected
                      ? 'bg-[var(--accent-sage)] text-white border-[var(--accent-sage)] dark:bg-[#2D6A4F] dark:border-[#3D7D62] dark:text-white shadow-xs'
                      : 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)] border-[var(--border-subtle)] hover:text-[var(--text-primary)] hover:border-[var(--accent-sage)]/50'
                  }`}
                >
                  <span aria-hidden="true" className="shrink-0">{topic.emoji}</span>
                  <span className="truncate max-w-[190px] sm:max-w-[220px]">{topic.title}</span>
                  {topic.isDue && (
                    <span
                      className={`text-[10px] px-1.5 py-0.5 rounded-md font-mono font-bold shrink-0 ${
                        isSelected
                          ? 'bg-white/20 text-white'
                          : 'bg-[var(--accent-amber-light)] text-[var(--accent-amber)]'
                      }`}
                    >
                      Due
                    </span>
                  )}
                </button>
              );
            })}
          </div>
        </div>
      )}

      {/* Main Guided Recall Card */}
      {!activeTopic ? (
        <div className="p-6 rounded-2xl bg-[var(--surface-card-warm)] border border-dashed border-[var(--border-subtle)] text-center flex flex-col items-center gap-3">
          <span className="text-3xl" aria-hidden="true">🌱</span>
          <div className="text-sm font-black text-[var(--text-primary)]">
            No topics in your recall deck yet
          </div>
          <p className="text-xs text-[var(--text-muted)] max-w-sm">
            Start with one quick concept or capture a lesson in Things I Learned to begin short retrieval practice.
          </p>
          <button
            type="button"
            onClick={() => setIsQuickTopicOpen(true)}
            className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--accent-sage)] text-white text-xs font-bold"
          >
            Enter Quick Topic
          </button>
        </div>
      ) : (
        <div className="p-4 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-4">
          {/* Active Topic Context + Schedule Link */}
          <div className="flex flex-col sm:flex-row sm:items-start sm:justify-between gap-2.5 pb-2.5 border-b border-[var(--border-subtle)]">
            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-1.5 flex-wrap text-[11px] font-mono text-[var(--text-muted)]">
                <span>{activeTopic.emoji}</span>
                <span className="uppercase font-bold">{activeTopic.category}</span>
                <span>·</span>
                <span>
                  {activeTopic.isDue
                    ? 'Due today'
                    : activeTopic.nextReviewDate
                    ? `Next review ${activeTopic.nextReviewDate}`
                    : 'Ready anytime'}
                </span>
                {activeTopic.attemptCount > 0 && (
                  <>
                    <span>·</span>
                    <span>{activeTopic.attemptCount} logged</span>
                  </>
                )}
              </div>
              <h3 className="text-base font-black text-[var(--text-primary)] mt-1 break-words">
                {activeTopic.title}
              </h3>
            </div>

            <div className="flex items-center gap-1.5 shrink-0">
              <button
                type="button"
                onClick={handleSpeakPrompt}
                aria-label="Read prompt aloud"
                title="Read prompt aloud"
                className="min-w-[44px] min-h-[44px] p-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center"
              >
                <Volume2 className="w-4 h-4" />
              </button>
              {onScheduleTopic && activeTopic.source !== 'custom' && (
                <button
                  type="button"
                  onClick={() => onScheduleTopic(activeTopic)}
                  aria-label={`Schedule time block for ${activeTopic.title}`}
                  className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] text-xs font-bold text-[var(--accent-amber)] flex items-center gap-1.5"
                >
                  <Clock className="w-4 h-4" />
                  <span>Schedule</span>
                </button>
              )}
            </div>
          </div>

          {/* Prompt Mode Selector: 6 Recommended + 12 behind More modes */}
          <div className="flex flex-col gap-2">
            <div className="flex items-center justify-between gap-2">
              <span className="text-[11px] font-bold uppercase tracking-wider text-[var(--text-muted)]">
                Prompt Mode
              </span>
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setShowMoreModes(prev => !prev);
                }}
                aria-expanded={showMoreModes}
                className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center gap-1"
              >
                <span>{showMoreModes ? 'Fewer modes' : `More modes (${MORE_FEYNMAN_MODES.length})`}</span>
                {showMoreModes ? <ChevronUp className="w-3.5 h-3.5" /> : <ChevronDown className="w-3.5 h-3.5" />}
              </button>
            </div>

            <div className="flex flex-wrap gap-1.5" role="group" aria-label="Recommended prompt modes">
              {RECOMMENDED_FEYNMAN_MODES.map(mode => {
                const selected = modeId === mode.id;
                return (
                  <button
                    key={mode.id}
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setModeId(mode.id);
                    }}
                    aria-pressed={selected}
                    className={`min-h-[44px] px-3 py-2 rounded-xl text-xs font-bold border transition-all ${
                      selected
                        ? 'bg-[var(--accent-sage)] text-white border-[var(--accent-sage)] dark:bg-[#2D6A4F] dark:border-[#3D7D62] dark:text-white shadow-xs'
                        : 'bg-[var(--surface-card)] text-[var(--text-secondary)] border-[var(--border-subtle)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    {mode.shortLabel}
                  </button>
                );
              })}
            </div>

            {showMoreModes && (
              <div
                className="flex flex-wrap gap-1.5 pt-2 border-t border-[var(--border-subtle)]/70"
                role="group"
                aria-label="Additional prompt modes"
              >
                {MORE_FEYNMAN_MODES.map(mode => {
                  const selected = modeId === mode.id;
                  return (
                    <button
                      key={mode.id}
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        setModeId(mode.id);
                      }}
                      aria-pressed={selected}
                      className={`min-h-[44px] px-3 py-2 rounded-xl text-xs font-bold border transition-all ${
                        selected
                          ? 'bg-[var(--accent-sage)] text-white border-[var(--accent-sage)] dark:bg-[#2D6A4F] dark:border-[#3D7D62] dark:text-white shadow-xs'
                          : 'bg-[var(--surface-card)] text-[var(--text-secondary)] border-[var(--border-subtle)] hover:text-[var(--text-primary)]'
                      }`}
                    >
                      {mode.shortLabel}
                    </button>
                  );
                })}
              </div>
            )}
          </div>

          {/* Prompt Question Display */}
          <div className="p-3.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex flex-col gap-1.5">
            <div className="text-[11px] font-bold uppercase tracking-wider text-[var(--accent-amber)]">
              {activeMode.label}
            </div>
            <p className="text-sm font-bold text-[var(--text-primary)] leading-snug">
              {promptText}
            </p>
            <p className="text-xs text-[var(--text-muted)]">
              {activeMode.hint}
            </p>
            {activeTopic.customPrompt && (
              <p className="text-xs text-[var(--text-secondary)] pt-1 border-t border-[var(--border-subtle)]/60">
                Saved prompt context: "{activeTopic.customPrompt}"
              </p>
            )}
          </div>

          {/* STEP 1: RETRIEVE + CONFIDENCE BEFORE REVEAL */}
          {loopStep === 'retrieve' && (
            <div className="flex flex-col gap-3.5">
              {/* Retrieval Input Modality Selector (Text Note vs Spoken Aloud) */}
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="inline-flex rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] p-0.5 gap-1" role="group" aria-label="Answer input mode">
                  <button
                    type="button"
                    aria-pressed={answerModality === 'text'}
                    onClick={() => {
                      soundManager.playChime('click');
                      setAnswerModality('text');
                    }}
                    className={`min-h-[44px] px-3 rounded-lg text-xs font-bold transition-all ${
                      answerModality === 'text'
                        ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white shadow-xs'
                        : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    Write brief note
                  </button>
                  <button
                    type="button"
                    aria-pressed={answerModality === 'voice'}
                    onClick={() => {
                      soundManager.playChime('click');
                      setAnswerModality('voice');
                    }}
                    className={`min-h-[44px] px-3 rounded-lg text-xs font-bold transition-all ${
                      answerModality === 'voice'
                        ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white shadow-xs'
                        : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    Spoke aloud
                  </button>
                </div>

                {answerModality === 'voice' && hasSpeechRecognition && (
                  <button
                    type="button"
                    disabled={isListening}
                    onClick={() => {
                      const SpeechRec = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
                      if (!SpeechRec) return;
                      try {
                        const rec = new SpeechRec();
                        rec.lang = 'en-US';
                        rec.interimResults = false;
                        rec.maxAlternatives = 1;
                        setIsListening(true);
                        rec.onresult = (event: any) => {
                          const transcript = event?.results?.[0]?.[0]?.transcript;
                          if (transcript) {
                            setDraftAnswer(prev => (prev ? `${prev.trim()} ${transcript}` : transcript));
                          }
                        };
                        rec.onerror = () => setIsListening(false);
                        rec.onend = () => setIsListening(false);
                        rec.start();
                      } catch {
                        setIsListening(false);
                      }
                    }}
                    className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--accent-sage)] hover:border-[var(--accent-sage)] disabled:opacity-50"
                  >
                    {isListening ? 'Listening...' : 'Dictate note'}
                  </button>
                )}
              </div>

              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor="feynman-short-answer"
                  className="text-xs font-bold text-[var(--text-primary)]"
                >
                  {answerModality === 'voice'
                    ? 'Explain aloud for ~30 seconds (optional short summary below)'
                    : 'Short retrieval draft (~30 seconds, no essay needed)'}
                </label>
                <textarea
                  id="feynman-short-answer"
                  value={draftAnswer}
                  onChange={e => setDraftAnswer(e.target.value)}
                  rows={3}
                  placeholder={
                    answerModality === 'voice'
                      ? 'Optional: jot any key phrase from what you just explained aloud...'
                      : 'Write 1–3 plain sentences from memory before checking the reference...'
                  }
                  className="w-full p-3 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:border-[var(--accent-sage)] resize-y leading-relaxed"
                />
              </div>

              {/* Separate Confidence Rating BEFORE reveal */}
              <div className="flex flex-col gap-2">
                <div className="flex items-center justify-between flex-wrap gap-1">
                  <span className="text-xs font-bold text-[var(--text-primary)]">
                    Confidence before reveal (1–5)
                  </span>
                  <span className="text-[11px] text-[var(--text-muted)]">
                    Tracked separately from correctness
                  </span>
                </div>
                <div
                  className="grid grid-cols-5 gap-1.5"
                  role="group"
                  aria-label="Confidence rating before reveal"
                >
                  {CONFIDENCE_LEVELS.map(lvl => {
                    const selected = confidence === lvl.value;
                    return (
                      <button
                        key={lvl.value}
                        type="button"
                        onClick={() => {
                          soundManager.playChime('click');
                          setConfidence(lvl.value);
                        }}
                        aria-pressed={selected}
                        className={`min-h-[44px] px-1.5 py-2 rounded-xl border text-center flex flex-col items-center justify-center gap-0.5 transition-all ${
                          selected
                            ? 'bg-[var(--accent-amber)] text-white border-[var(--accent-amber)] shadow-xs'
                            : 'bg-[var(--surface-card)] text-[var(--text-secondary)] border-[var(--border-subtle)] hover:border-[var(--accent-amber)]/50'
                        }`}
                      >
                        <span className="text-xs font-black leading-none">{lvl.value}</span>
                        <span className="text-[10px] font-semibold leading-tight truncate max-w-full">
                          {lvl.label}
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                <span className="text-[11px] text-[var(--text-muted)]">
                  {draftAnswer.trim()
                    ? 'Ready to compare with reference or reflect.'
                    : 'Drawing a blank is fine — reveal to check and try one sentence.'}
                </span>
                <button
                  type="button"
                  onClick={handleRevealFeedback}
                  className="min-h-[44px] px-4 py-2.5 rounded-xl bg-[var(--accent-sage)] dark:bg-[#2D6A4F] hover:opacity-95 text-white text-xs font-black flex items-center gap-2 shadow-xs transition-all"
                >
                  <Eye className="w-4 h-4" />
                  <span>{draftAnswer.trim() ? 'Reveal & Check' : 'Skip & Reveal'}</span>
                </button>
              </div>
            </div>
          )}

          {/* STEP 2 & 3: HONEST REFERENCE / REFLECTION + MISSING PIECE + SIMPLE SPACED REVIEW */}
          {loopStep === 'feedback' && feedback && (
            <div className="flex flex-col gap-3.5">
              {/* Your Draft Snapshot */}
              <div className="p-3 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex flex-col gap-1">
                <div className="flex items-center justify-between gap-2 text-[11px] text-[var(--text-muted)]">
                  <span className="font-bold uppercase tracking-wider">Your Retrieval</span>
                  <span className="font-mono font-bold">
                    Confidence: {confidence ? `${confidence}/5` : 'Not rated'}
                  </span>
                </div>
                <p className="text-xs text-[var(--text-primary)] leading-relaxed whitespace-pre-wrap">
                  {draftAnswer.trim() || '(No draft written — checking reflection / reference directly.)'}
                </p>
              </div>

              {/* Saved Reference OR Explicitly Labelled Reflection Prompt */}
              <div
                className={`p-3.5 rounded-2xl border flex flex-col gap-1.5 ${
                  feedback.hasReference
                    ? 'bg-[var(--accent-sage-light)]/50 border-[var(--accent-sage)]/40'
                    : 'bg-[var(--surface-card)] border-[var(--border-subtle)]'
                }`}
              >
                <div className="text-[11px] font-bold uppercase tracking-wider text-[var(--accent-sage)]">
                  {feedback.referenceBanner}
                </div>
                {feedback.referenceText ? (
                  <p className="text-xs sm:text-sm text-[var(--text-primary)] leading-relaxed whitespace-pre-wrap">
                    {feedback.referenceText}
                  </p>
                ) : (
                  <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
                    No saved reference explanation exists for this topic yet. Compare your answer against how clearly it explains what this is, why it matters, or one concrete situation where it applies.
                  </p>
                )}
                {activeTopic.practicalNote && (
                  <p className="text-[11px] text-[var(--text-muted)] pt-1 border-t border-[var(--border-subtle)]/60">
                    Practical note: {activeTopic.practicalNote}
                  </p>
                )}
              </div>

              {/* Specific Next Move + Optional Confidence Check */}
              <div className="p-3 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex flex-col gap-1.5">
                <div className="text-[11px] font-bold uppercase tracking-wider text-[var(--text-muted)]">
                  Next useful move
                </div>
                <p className="text-xs text-[var(--text-primary)] leading-relaxed">
                  {feedback.specificMove}
                </p>
                {feedback.confidenceNotice && (
                  <p className="text-xs text-[var(--accent-amber)] font-medium leading-relaxed">
                    {feedback.confidenceNotice}
                  </p>
                )}
              </div>

              {/* Missing Piece / Revise Explanation */}
              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor="feynman-missing-piece"
                  className="text-xs font-bold text-[var(--text-primary)]"
                >
                  Missing piece or revised explanation (optional)
                </label>
                <textarea
                  id="feynman-missing-piece"
                  value={missingPieceNote}
                  onChange={e => setMissingPieceNote(e.target.value)}
                  rows={2}
                  placeholder="Jot one gap you spotted or rewrite the crisp rule..."
                  className="w-full p-3 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:border-[var(--accent-sage)] resize-y"
                />
              </div>

              {/* Optional Retrieval Effort Check (non-shaming) */}
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="text-xs font-bold text-[var(--text-muted)]">
                  How did retrieval feel? (optional)
                </span>
                <div className="flex items-center gap-1.5" role="group" aria-label="Retrieval difficulty">
                  {DIFFICULTY_LEVELS.map(d => {
                    const selected = difficulty === d.value;
                    return (
                      <button
                        key={d.value}
                        type="button"
                        onClick={() => setDifficulty(selected ? undefined : d.value)}
                        aria-pressed={selected}
                        className={`min-h-[44px] px-3 py-1.5 rounded-xl text-xs font-bold border transition-all ${
                          selected
                            ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white border-[var(--accent-sage)] dark:border-[#3D7D62]'
                            : 'bg-[var(--surface-card)] text-[var(--text-secondary)] border-[var(--border-subtle)]'
                        }`}
                      >
                        {d.label}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Simple Spaced Review Choices */}
              <div className="flex flex-col gap-2 pt-2 border-t border-[var(--border-subtle)]">
                <div className="flex items-center justify-between flex-wrap gap-1">
                  <span className="text-xs font-bold text-[var(--text-primary)]">
                    Next spaced review
                  </span>
                  <span className="text-[11px] font-mono text-[var(--text-muted)]">
                    Target date: {scheduledReviewPreview.nextReviewDate}
                  </span>
                </div>

                <div
                  className="grid grid-cols-2 sm:grid-cols-5 gap-1.5"
                  role="group"
                  aria-label="Choose next review timing"
                >
                  {SIMPLE_REVIEW_OPTIONS.map(opt => {
                    const selected = reviewChoice === opt.choice;
                    return (
                      <button
                        key={opt.choice}
                        type="button"
                        onClick={() => {
                          soundManager.playChime('click');
                          setReviewChoice(opt.choice);
                        }}
                        aria-pressed={selected}
                        className={`min-h-[44px] px-2.5 py-2 rounded-xl border text-left flex flex-col justify-center transition-all ${
                          selected
                            ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white border-[var(--accent-sage)] dark:border-[#3D7D62] shadow-xs'
                            : 'bg-[var(--surface-card)] text-[var(--text-primary)] border-[var(--border-subtle)] hover:border-[var(--accent-sage)]/50'
                        }`}
                      >
                        <span className="text-xs font-bold leading-tight">{opt.label}</span>
                        <span
                          className={`text-[10px] leading-tight mt-0.5 ${
                            selected ? 'text-white/85' : 'text-[var(--text-muted)]'
                          }`}
                        >
                          {opt.sublabel}
                        </span>
                      </button>
                    );
                  })}
                </div>
                <p className="text-[11px] text-[var(--text-muted)]">
                  Updates your topic review date only — never creates or alters alarms.
                </p>
              </div>

              {/* Action Buttons */}
              <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => setLoopStep('retrieve')}
                  className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center gap-1.5"
                >
                  <RotateCcw className="w-3.5 h-3.5" />
                  <span>Edit draft</span>
                </button>

                <button
                  type="button"
                  onClick={handleSaveAndAdvance}
                  className="min-h-[44px] px-4 py-2.5 rounded-xl bg-[var(--accent-sage)] dark:bg-[#2D6A4F] hover:opacity-95 text-white text-xs font-black flex items-center gap-1.5 shadow-xs transition-all"
                >
                  <Check className="w-4 h-4" />
                  <span>Save &amp; Next Topic</span>
                </button>
              </div>
            </div>
          )}
        </div>
      )}

      {/* Recent Recall Log (Honest History, No Shame Scores) */}
      {recentAttempts.length > 0 && (
        <div className="pt-2 border-t border-[var(--border-subtle)] flex flex-col gap-2">
          <span className="text-[11px] font-bold uppercase tracking-wider text-[var(--text-muted)]">
            Recent Recall Sessions ({recentAttempts.length})
          </span>
          <div className="flex flex-col gap-1.5">
            {recentAttempts.map(att => {
              const mode = getFeynmanPromptMode(att.promptType as FeynmanPromptModeId);
              const title = topicTitleMap.get(att.topicId) || att.topicId;
              return (
                <div
                  key={att.id}
                  className="px-3 py-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-wrap items-center justify-between gap-2 text-xs"
                >
                  <div className="min-w-0 flex-1">
                    <div className="font-bold text-[var(--text-primary)] truncate">
                      {title}
                    </div>
                    <div className="text-[11px] text-[var(--text-muted)] flex flex-wrap items-center gap-1.5">
                      <span>{mode.shortLabel}</span>
                      {typeof att.confidence === 'number' && (
                        <>
                          <span>·</span>
                          <span>Confidence {att.confidence}/5</span>
                        </>
                      )}
                      {att.missingPieceNote && (
                        <>
                          <span>·</span>
                          <span className="truncate max-w-[220px]">Note: {att.missingPieceNote}</span>
                        </>
                      )}
                    </div>
                  </div>
                  {att.nextReviewAt && (
                    <span className="text-[11px] font-mono text-[var(--accent-sage)] shrink-0">
                      Next {att.nextReviewAt}
                    </span>
                  )}
                </div>
              );
            })}
          </div>
        </div>
      )}
    </section>
  );
};
