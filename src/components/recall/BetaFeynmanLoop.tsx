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
  Shuffle,
  Volume2,
  X,
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import type { FeynmanReviewChoice } from '../../types';
import { DateUtils } from '../../utils/dateUtils';
import { soundManager } from '../../utils/soundHaptics';
import { EntityIcon } from '../common/EntityIcon';
import {
  buildCustomFeynmanTopic,
  buildFeynmanPromptText,
  buildFeynmanTopicDeck,
  computeMetacognitiveCalibration,
  computeSimpleNextReviewDate,
  evaluateFeynmanAttempt,
  getFeynmanPromptMode,
  interleaveTopicDeck,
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

  const [useInterleavedDeck, setUseInterleavedDeck] = useState<boolean>(true);

  const rawDeck = useMemo(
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

  const deck = useMemo(
    () => (useInterleavedDeck ? interleaveTopicDeck(rawDeck) : rawDeck),
    [rawDeck, useInterleavedDeck]
  );

  const calibration = useMemo(
    () => computeMetacognitiveCalibration(state.recallAttempts, 12),
    [state.recallAttempts]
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
      className="flex flex-col gap-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] p-4 sm:p-5"
    >
      {/* Header & Deck Entry */}
      <div className="flex flex-wrap items-center justify-between gap-2 pb-3 border-b border-[var(--line)]">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] text-[var(--ember-text)] border border-[var(--line)] flex items-center justify-center shrink-0">
            <Brain className="w-5 h-5 stroke-[1.75]" />
          </div>
          <div className="min-w-0">
            <div className="flex items-center gap-2 flex-wrap">
              <h2 className="text-base font-semibold text-[var(--text)] tracking-tight">
                Feynman Recall
              </h2>
              <span className="text-[11px] font-mono tabular-nums font-medium px-2 py-0.5 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] border border-[var(--ember)]/25">
                {dueCount} due today
              </span>
            </div>
            <p className="text-xs text-[var(--text-2)] mt-0.5">
              One short prompt, confidence before reveal, honest comparison, spaced review.
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setIsQuickTopicOpen(prev => !prev);
          }}
          className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5 transition-colors"
        >
          {isQuickTopicOpen ? <X className="w-4 h-4 stroke-[1.75]" /> : <Plus className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />}
          <span>{isQuickTopicOpen ? 'Close' : 'Quick topic'}</span>
        </button>
      </div>

      {/* Dunlosky (2013) Metacognitive Calibration Guidance */}
      {calibration.sampleSize >= 3 && (
        <div
          className={`px-3.5 py-2.5 rounded-xl border text-xs flex items-start gap-2 ${
            calibration.status === 'watch_illusion_of_knowing'
              ? 'bg-[var(--ember-soft)] border-[var(--ember)]/30 text-[var(--ember-text)]'
              : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)]'
          }`}
        >
          <Brain className="w-4 h-4 stroke-[1.75] shrink-0 mt-0.5" />
          <div className="min-w-0 flex-1">
            <span className="font-semibold text-[var(--text)]">Calibration check: </span>
            <span>{calibration.guidance}</span>
          </div>
        </div>
      )}

      {/* Save Confirmation Banner */}
      {justSavedLabel && (
        <div
          role="status"
          className="px-3.5 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--ok)]/40 text-xs font-medium text-[var(--ok)] flex items-center justify-between gap-2"
        >
          <span className="flex items-center gap-2">
            <Check className="w-4 h-4 stroke-[1.75] shrink-0" />
            <span>{justSavedLabel}</span>
          </span>
          <button
            type="button"
            onClick={() => setJustSavedLabel(null)}
            aria-label="Dismiss save notice"
            className="min-w-[44px] min-h-[44px] p-2 rounded-lg hover:bg-[var(--surface)] flex items-center justify-center shrink-0"
          >
            <X className="w-4 h-4 stroke-[1.75]" />
          </button>
        </div>
      )}

      {/* Optional Quick Topic Composer */}
      {isQuickTopicOpen && (
        <form
          onSubmit={handleCreateQuickTopic}
          className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5"
        >
          <div className="text-xs font-semibold text-[var(--text)]">
            Practice any concept right now
          </div>
          <input
            type="text"
            value={quickTitle}
            onChange={e => setQuickTitle(e.target.value)}
            placeholder="Topic title (e.g. Implementation Intentions)"
            aria-label="Quick topic title"
            className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-sm text-[var(--text)] focus:outline-none focus:border-[var(--primary)]"
          />
          <textarea
            value={quickReference}
            onChange={e => setQuickReference(e.target.value)}
            rows={2}
            placeholder="Optional reference summary to compare against after your attempt (leave blank for reflection)"
            aria-label="Optional reference answer"
            className="w-full p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--primary)] resize-y"
          />
          <div className="flex items-center justify-end gap-2">
            <button
              type="button"
              onClick={() => setIsQuickTopicOpen(false)}
              className="min-h-[44px] px-3 py-2 rounded-xl text-xs font-medium text-[var(--text-2)]"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={!quickTitle.trim()}
              className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold disabled:opacity-40 transition-opacity"
            >
              Start Recall
            </button>
          </div>
        </form>
      )}

      {/* 1-Tap Prompt Deck Queue */}
      {deck.length > 0 && (
        <div className="flex flex-col gap-2">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <span className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-2)] tabular-nums">
              Topic Deck ({deck.length})
            </span>
            <div className="flex items-center gap-1.5">
              {deck.length > 2 && (
                <button
                  type="button"
                  aria-pressed={useInterleavedDeck}
                  onClick={() => {
                    soundManager.playChime('click');
                    setUseInterleavedDeck(prev => !prev);
                  }}
                  className={`min-h-[44px] px-2.5 py-1.5 rounded-lg border text-[11px] font-medium flex items-center gap-1.5 transition-colors ${
                    useInterleavedDeck
                      ? 'bg-[var(--surface-sunken)] border-[var(--line-strong)] text-[var(--text)]'
                      : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)]'
                  }`}
                  title="Interleave topics across categories (Rohrer & Taylor 2007)"
                >
                  <Shuffle className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                  <span>{useInterleavedDeck ? 'Interleaved' : 'Grouped'}</span>
                </button>
              )}
              {deck.length > 6 && (
                <button
                  type="button"
                  onClick={() => setShowAllTopics(prev => !prev)}
                  className="text-xs font-medium text-[var(--ember-text)] hover:underline min-h-[44px] px-2 flex items-center"
                >
                  {showAllTopics ? 'Show fewer' : `Show all (${deck.length})`}
                </button>
              )}
            </div>
          </div>
          <div className={showAllTopics ? 'flex flex-wrap gap-1.5' : 'flex items-center gap-1.5 overflow-x-auto pb-1 scrollbar-none'}>
            {visibleDeckTopics.map(topic => {
              const isSelected = activeTopic?.id === topic.id;
              return (
                <button
                  key={`${topic.source}_${topic.id}`}
                  type="button"
                  onClick={() => handleSelectTopic(topic)}
                  aria-pressed={isSelected}
                  className={`min-h-[44px] px-3 py-2 rounded-xl text-xs font-medium flex items-center gap-1.5 border transition-colors text-left shrink-0 sm:max-w-full ${
                    isSelected
                      ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                      : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                  }`}
                >
                  <EntityIcon icon={topic.emoji} sizeClass="w-4 h-4 rounded object-cover" textClass="text-xs leading-none" />
                  <span className="truncate max-w-[190px] sm:max-w-[220px]">{topic.title}</span>
                  {topic.isDue && (
                    <span
                      className={`text-[10px] px-1.5 py-0.5 rounded-lg font-mono font-semibold shrink-0 ${
                        isSelected
                          ? 'bg-[var(--on-primary)]/20 text-[var(--on-primary)]'
                          : 'bg-[var(--ember-soft)] text-[var(--ember-text)]'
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
        <div className="p-6 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] text-center flex flex-col items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center text-[var(--ember-text)]">
            <Brain className="w-5 h-5 stroke-[1.75]" />
          </div>
          <div className="text-sm font-semibold text-[var(--text)]">
            No topics in your recall deck yet
          </div>
          <p className="text-xs text-[var(--text-2)] max-w-sm">
            Start with one quick concept or capture a lesson in Things I Learned to begin retrieval practice.
          </p>
          <button
            type="button"
            onClick={() => setIsQuickTopicOpen(true)}
            className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
          >
            Enter Quick Topic
          </button>
        </div>
      ) : (
        <div className="p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-4">
          {/* Active Topic Context + Schedule Link */}
          <div className="flex flex-col sm:flex-row sm:items-start sm:justify-between gap-2.5 pb-2.5 border-b border-[var(--line)]">
            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-1.5 flex-wrap text-[11px] font-mono tabular-nums text-[var(--text-2)]">
                <EntityIcon icon={activeTopic.emoji} sizeClass="w-3.5 h-3.5 rounded object-cover" textClass="text-xs leading-none" />
                <span className="uppercase font-semibold">{activeTopic.category}</span>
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
              <h3 className="text-base font-semibold text-[var(--text)] mt-1 break-words">
                {activeTopic.title}
              </h3>
            </div>

            <div className="flex items-center gap-1.5 shrink-0">
              <button
                type="button"
                onClick={handleSpeakPrompt}
                aria-label="Read prompt aloud"
                title="Read prompt aloud"
                className="min-w-[44px] min-h-[44px] p-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
              >
                <Volume2 className="w-4 h-4 stroke-[1.75]" />
              </button>
              {onScheduleTopic && activeTopic.source !== 'custom' && (
                <button
                  type="button"
                  onClick={() => onScheduleTopic(activeTopic)}
                  aria-label={`Schedule time block for ${activeTopic.title}`}
                  className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--ember-text)] flex items-center gap-1.5"
                >
                  <Clock className="w-4 h-4 stroke-[1.75]" />
                  <span>Schedule</span>
                </button>
              )}
            </div>
          </div>

          {/* Prompt Mode Selector: 6 Recommended + 12 behind More modes */}
          <div className="flex flex-col gap-2">
            <div className="flex items-center justify-between gap-2">
              <span className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
                Prompt Mode
              </span>
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setShowMoreModes(prev => !prev);
                }}
                aria-expanded={showMoreModes}
                className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1"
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
                    className={`min-h-[44px] px-3 py-2 rounded-xl text-xs font-medium border transition-colors ${
                      selected
                        ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                        : 'bg-[var(--surface)] text-[var(--text-2)] border-[var(--line)] hover:text-[var(--text)]'
                    }`}
                  >
                    {mode.shortLabel}
                  </button>
                );
              })}
            </div>

            {showMoreModes && (
              <div
                className="flex flex-wrap gap-1.5 pt-2 border-t border-[var(--line)]"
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
                      className={`min-h-[44px] px-3 py-2 rounded-xl text-xs font-medium border transition-colors ${
                        selected
                          ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                          : 'bg-[var(--surface)] text-[var(--text-2)] border-[var(--line)] hover:text-[var(--text)]'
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
          <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-1.5">
            <div className="text-[11px] font-semibold uppercase tracking-wider text-[var(--ember-text)]">
              {activeMode.label}
            </div>
            <p className="text-sm font-semibold text-[var(--text)] leading-snug">
              {promptText}
            </p>
            <p className="text-xs text-[var(--text-2)]">
              {activeMode.hint}
            </p>
            {activeTopic.customPrompt && (
              <p className="text-xs text-[var(--text-2)] pt-1 border-t border-[var(--line)]">
                Saved prompt context: "{activeTopic.customPrompt}"
              </p>
            )}
          </div>

          {/* STEP 1: RETRIEVE + CONFIDENCE BEFORE REVEAL */}
          {loopStep === 'retrieve' && (
            <div className="flex flex-col gap-3.5">
              {/* Retrieval Input Modality Selector */}
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="inline-flex rounded-xl bg-[var(--surface)] border border-[var(--line)] p-0.5 gap-1" role="group" aria-label="Answer input mode">
                  <button
                    type="button"
                    aria-pressed={answerModality === 'text'}
                    onClick={() => {
                      soundManager.playChime('click');
                      setAnswerModality('text');
                    }}
                    className={`min-h-[44px] px-3 rounded-lg text-xs font-medium transition-colors ${
                      answerModality === 'text'
                        ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                        : 'text-[var(--text-2)] hover:text-[var(--text)]'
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
                    className={`min-h-[44px] px-3 rounded-lg text-xs font-medium transition-colors ${
                      answerModality === 'voice'
                        ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                        : 'text-[var(--text-2)] hover:text-[var(--text)]'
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
                    className="min-h-[44px] px-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--ember-text)] hover:border-[var(--line-strong)] disabled:opacity-50"
                  >
                    {isListening ? 'Listening...' : 'Dictate note'}
                  </button>
                )}
              </div>

              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor="feynman-short-answer"
                  className="text-xs font-semibold text-[var(--text)]"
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
                  className="w-full p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-sm text-[var(--text)] placeholder:text-[var(--text-3)] focus:outline-none focus:border-[var(--primary)] resize-y leading-relaxed"
                />
              </div>

              {/* Separate Confidence Rating BEFORE reveal */}
              <div className="flex flex-col gap-2">
                <div className="flex items-center justify-between flex-wrap gap-1">
                  <span className="text-xs font-semibold text-[var(--text)]">
                    Confidence before reveal (1–5)
                  </span>
                  <span className="text-[11px] text-[var(--text-2)]">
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
                        className={`min-h-[44px] px-1.5 py-2 rounded-xl border text-center flex flex-col items-center justify-center gap-0.5 transition-colors ${
                          selected
                            ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                            : 'bg-[var(--surface)] text-[var(--text-2)] border-[var(--line)] hover:border-[var(--line-strong)]'
                        }`}
                      >
                        <span className="text-xs font-semibold tabular-nums leading-none">{lvl.value}</span>
                        <span className="text-[10px] font-medium leading-tight truncate max-w-full">
                          {lvl.label}
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                <span className="text-[11px] text-[var(--text-2)]">
                  {draftAnswer.trim()
                    ? 'Ready to compare with reference or reflect.'
                    : 'Drawing a blank is fine — reveal to check and try one sentence.'}
                </span>
                <button
                  type="button"
                  onClick={handleRevealFeedback}
                  className="min-h-[44px] px-4 py-2.5 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold flex items-center gap-2 transition-opacity"
                >
                  <Eye className="w-4 h-4 stroke-[1.75]" />
                  <span>{draftAnswer.trim() ? 'Reveal & Check' : 'Skip & Reveal'}</span>
                </button>
              </div>
            </div>
          )}

          {/* STEP 2 & 3: HONEST REFERENCE / REFLECTION + MISSING PIECE + SIMPLE SPACED REVIEW */}
          {loopStep === 'feedback' && feedback && (
            <div className="flex flex-col gap-3.5">
              {/* Your Draft Snapshot */}
              <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-1">
                <div className="flex items-center justify-between gap-2 text-[11px] text-[var(--text-2)]">
                  <span className="font-semibold uppercase tracking-wider">Your Retrieval</span>
                  <span className="font-mono tabular-nums font-medium">
                    Confidence: {confidence ? `${confidence}/5` : 'Not rated'}
                  </span>
                </div>
                <p className="text-xs text-[var(--text)] leading-relaxed whitespace-pre-wrap">
                  {draftAnswer.trim() || '(No draft written — checking reflection / reference directly.)'}
                </p>
              </div>

              {/* Saved Reference OR Explicitly Labelled Reflection Prompt */}
              <div
                className={`p-3.5 rounded-xl border flex flex-col gap-1.5 ${
                  feedback.hasReference
                    ? 'bg-[var(--surface)] border-[var(--ok)]/40'
                    : 'bg-[var(--surface)] border-[var(--line)]'
                }`}
              >
                <div className="text-[11px] font-semibold uppercase tracking-wider text-[var(--ok)]">
                  {feedback.referenceBanner}
                </div>
                {feedback.referenceText ? (
                  <p className="text-xs sm:text-sm text-[var(--text)] leading-relaxed whitespace-pre-wrap">
                    {feedback.referenceText}
                  </p>
                ) : (
                  <p className="text-xs text-[var(--text-2)] leading-relaxed">
                    No saved reference explanation exists for this topic yet. Compare your answer against how clearly it explains what this is, why it matters, or one concrete situation where it applies.
                  </p>
                )}
                {activeTopic.practicalNote && (
                  <p className="text-[11px] text-[var(--text-2)] pt-1 border-t border-[var(--line)]">
                    Practical note: {activeTopic.practicalNote}
                  </p>
                )}
              </div>

              {/* Specific Next Move + Optional Confidence Check */}
              <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-1.5">
                <div className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
                  Next useful move
                </div>
                <p className="text-xs text-[var(--text)] leading-relaxed">
                  {feedback.specificMove}
                </p>
                {feedback.confidenceNotice && (
                  <p className="text-xs text-[var(--ember-text)] font-medium leading-relaxed">
                    {feedback.confidenceNotice}
                  </p>
                )}
              </div>

              {/* Missing Piece / Revise Explanation */}
              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor="feynman-missing-piece"
                  className="text-xs font-semibold text-[var(--text)]"
                >
                  Missing piece or revised explanation (optional)
                </label>
                <textarea
                  id="feynman-missing-piece"
                  value={missingPieceNote}
                  onChange={e => setMissingPieceNote(e.target.value)}
                  rows={2}
                  placeholder="Jot one gap you spotted or rewrite the crisp rule..."
                  className="w-full p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-3)] focus:outline-none focus:border-[var(--primary)] resize-y"
                />
              </div>

              {/* Optional Retrieval Effort Check (non-shaming) */}
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="text-xs font-medium text-[var(--text-2)]">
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
                        className={`min-h-[44px] px-3 py-1.5 rounded-xl text-xs font-medium border transition-colors ${
                          selected
                            ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                            : 'bg-[var(--surface)] text-[var(--text-2)] border-[var(--line)]'
                        }`}
                      >
                        {d.label}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Simple Spaced Review Choices */}
              <div className="flex flex-col gap-2 pt-2 border-t border-[var(--line)]">
                <div className="flex items-center justify-between flex-wrap gap-1">
                  <span className="text-xs font-semibold text-[var(--text)]">
                    Next spaced review
                  </span>
                  <span className="text-[11px] font-mono tabular-nums text-[var(--text-2)]">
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
                        className={`min-h-[44px] px-2.5 py-2 rounded-xl border text-left flex flex-col justify-center transition-colors ${
                          selected
                            ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                            : 'bg-[var(--surface)] text-[var(--text)] border-[var(--line)] hover:border-[var(--line-strong)]'
                        }`}
                      >
                        <span className="text-xs font-semibold leading-tight">{opt.label}</span>
                        <span
                          className={`text-[10px] leading-tight mt-0.5 ${
                            selected ? 'opacity-80' : 'text-[var(--text-2)]'
                          }`}
                        >
                          {opt.sublabel}
                        </span>
                      </button>
                    );
                  })}
                </div>
                <p className="text-[11px] text-[var(--text-2)]">
                  Updates your topic review date only — never creates or alters alarms.
                </p>
              </div>

              {/* Action Buttons */}
              <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => setLoopStep('retrieve')}
                  className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1.5"
                >
                  <RotateCcw className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Edit draft</span>
                </button>

                <button
                  type="button"
                  onClick={handleSaveAndAdvance}
                  className="min-h-[44px] px-4 py-2.5 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5 transition-opacity"
                >
                  <Check className="w-4 h-4 stroke-[1.75]" />
                  <span>Save &amp; Next Topic</span>
                </button>
              </div>
            </div>
          )}
        </div>
      )}

      {/* Recent Recall Log (Honest History, No Shame Scores) */}
      {recentAttempts.length > 0 && (
        <div className="pt-2 border-t border-[var(--line)] flex flex-col gap-2">
          <span className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
            Recent Recall Sessions ({recentAttempts.length})
          </span>
          <div className="flex flex-col gap-1.5">
            {recentAttempts.map(att => {
              const mode = getFeynmanPromptMode(att.promptType as FeynmanPromptModeId);
              const title = topicTitleMap.get(att.topicId) || att.topicId;
              return (
                <div
                  key={att.id}
                  className="px-3 py-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-wrap items-center justify-between gap-2 text-xs"
                >
                  <div className="min-w-0 flex-1">
                    <div className="font-semibold text-[var(--text)] truncate">
                      {title}
                    </div>
                    <div className="text-[11px] text-[var(--text-2)] flex flex-wrap items-center gap-1.5">
                      <span>{mode.shortLabel}</span>
                      {typeof att.confidence === 'number' && (
                        <>
                          <span>·</span>
                          <span className="tabular-nums">Confidence {att.confidence}/5</span>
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
                    <span className="text-[11px] font-mono tabular-nums text-[var(--ok)] shrink-0">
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
