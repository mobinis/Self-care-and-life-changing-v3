import React, { useEffect, useMemo, useState } from 'react';
import {
  Brain,
  Check,
  ChevronDown,
  ChevronUp,
  Clock,
  Edit2,
  Eye,
  Filter,
  Plus,
  RotateCcw,
  Shield,
  Shuffle,
  Sparkles,
  Volume2,
  X,
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import type { FeynmanReviewChoice, LearnItem } from '../../types';
import { DateUtils } from '../../utils/dateUtils';
import { soundManager } from '../../utils/soundHaptics';
import { EntityIcon } from '../common/EntityIcon';
import {
  applyLearnStackTopicEdit,
  buildFeynmanPromptText,
  buildFeynmanTopicDeck,
  buildMasteredLearnedItemUpdates,
  buildQuickCaptureLearnedPayload,
  computeMetacognitiveCalibration,
  computeSimpleNextReviewDate,
  evaluateFeynmanAttempt,
  filterFeynmanDeck,
  getFeynmanPromptMode,
  getLowEnergyRecallDeck,
  getRecallNextActionGuidance,
  getRecallStatusCounts,
  interleaveTopicDeck,
  MORE_FEYNMAN_MODES,
  RECALL_CAPTURE_CATEGORIES,
  RECALL_FILTER_CATEGORIES,
  RECALL_STATUS_META,
  RECOMMENDED_FEYNMAN_MODES,
  selectRecentRecallAttempts,
  SIMPLE_REVIEW_OPTIONS,
  validateQuickCaptureInput,
  type FeynmanDeckTopic,
  type FeynmanPromptModeId,
  type RecallCaptureCategoryId,
  type RecallCategoryFilter,
  type RecallStatusFilter,
  type RecallTopicStatus,
} from '../../utils/feynmanEngine';

interface BetaFeynmanLoopProps {
  selectedTopicId?: string | null;
  onTopicChange?: (topicId: string) => void;
  onScheduleTopic?: (topic: FeynmanDeckTopic) => void;
  editRequestTopicId?: string | null;
  onEditRequestHandled?: () => void;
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

const LEARN_STACK_CATEGORIES: Array<{ id: LearnItem['category']; label: string }> = [
  { id: 'bias', label: 'Cognitive Bias' },
  { id: 'communication', label: 'Communication' },
  { id: 'selfhelp', label: 'Habits & Stoicism' },
  { id: 'islamic', label: 'Spiritual Peace' },
  { id: 'affirmation', label: 'Affirmations' },
  { id: 'custom', label: 'Custom Concept' },
];

const STATUS_BADGE_STYLES: Record<RecallTopicStatus, string> = {
  newly_captured: 'bg-[var(--surface)] text-[var(--text)] border-[var(--line-strong)]',
  needs_review: 'bg-[var(--ember-soft)] text-[var(--ember-text)] border-[var(--ember)]/40',
  due: 'bg-[var(--ember-soft)] text-[var(--ember-text)] border-[var(--ember)]/30',
  learning: 'bg-[var(--surface)] text-[var(--text-2)] border-[var(--line)]',
  recalled: 'bg-[var(--surface)] text-[var(--ok)] border-[var(--ok)]/35',
  completed: 'bg-[var(--surface)] text-[var(--ok)] border-[var(--ok)]/50',
};

const STATUS_FILTER_ORDER: Array<{ id: RecallStatusFilter; label: string }> = [
  { id: 'all', label: 'All' },
  { id: 'due', label: 'Due' },
  { id: 'newly_captured', label: 'New' },
  { id: 'needs_review', label: 'Needs review' },
  { id: 'learning', label: 'Learning' },
  { id: 'recalled', label: 'Recalled' },
  { id: 'completed', label: 'Mastered' },
];

function inferCaptureCategoryId(topic: FeynmanDeckTopic): RecallCaptureCategoryId {
  if (topic.sourceType === 'book' || topic.sourceType === 'article') return 'reading';
  if (topic.sourceType === 'video') return 'video';
  if (topic.categoryKey === 'bias') return 'bias';
  if (topic.categoryKey === 'communication') return 'communication';
  if (topic.categoryKey === 'selfhelp') return 'selfhelp';
  return 'concept';
}

export const BetaFeynmanLoop: React.FC<BetaFeynmanLoopProps> = ({
  selectedTopicId,
  onTopicChange,
  onScheduleTopic,
  editRequestTopicId,
  onEditRequestHandled,
}) => {
  const {
    state,
    setState,
    addLearnedItem,
    updateLearnedItem,
    recordRecallAttempt,
    mvdModeEnabled,
    toggleMvdMode,
    setActiveTab,
    showToast,
  } = useApp();
  const today = DateUtils.todayStr();
  const isHydrating = !state || !Array.isArray(state.nodes);
  const isLowEnergy = Boolean(mvdModeEnabled || state?.lowEnergyMode);

  const [retryNonce, setRetryNonce] = useState(0);
  const [useInterleavedDeck, setUseInterleavedDeck] = useState<boolean>(true);
  const [statusFilter, setStatusFilter] = useState<RecallStatusFilter>('all');
  const [categoryFilter, setCategoryFilter] = useState<RecallCategoryFilter>('all');
  const [showCategoryBar, setShowCategoryBar] = useState(false);

  const deckResult = useMemo(() => {
    try {
      if (isHydrating) return { deck: [] as FeynmanDeckTopic[], error: null as string | null };
      const rawDeck = buildFeynmanTopicDeck(
        {
          learnedItems: state.learnedItems || [],
          learnStack: state.learnStack || [],
          recallAttempts: state.recallAttempts || [],
        },
        today
      );
      const ordered = useInterleavedDeck ? interleaveTopicDeck(rawDeck) : rawDeck;
      return { deck: ordered, error: null as string | null };
    } catch (err) {
      return {
        deck: [] as FeynmanDeckTopic[],
        error: err instanceof Error ? err.message : 'Unable to build your recall deck from local state.',
      };
    }
  }, [isHydrating, state?.learnedItems, state?.learnStack, state?.recallAttempts, today, useInterleavedDeck, retryNonce]);

  const fullDeck = deckResult.deck;

  const statusCounts = useMemo(() => getRecallStatusCounts(fullDeck), [fullDeck]);

  const filteredDeck = useMemo(() => {
    const matching = filterFeynmanDeck(fullDeck, {
      statusFilter,
      categoryFilter,
    });
    if (isLowEnergy && statusFilter === 'all' && categoryFilter === 'all') {
      return getLowEnergyRecallDeck(matching, 3);
    }
    return matching;
  }, [fullDeck, statusFilter, categoryFilter, isLowEnergy]);

  const calibration = useMemo(
    () => computeMetacognitiveCalibration(state?.recallAttempts, 12),
    [state?.recallAttempts]
  );

  const dueOrNeedsReviewCount = statusCounts.due + statusCounts.needs_review;

  const [internalTopicId, setInternalTopicId] = useState<string | null>(null);
  const [showAllTopics, setShowAllTopics] = useState(false);

  // Quick Capture state (persists directly into canonical learnedItems)
  const [isQuickCaptureOpen, setIsQuickCaptureOpen] = useState(false);
  const [captureTitle, setCaptureTitle] = useState('');
  const [captureCategoryId, setCaptureCategoryId] = useState<RecallCaptureCategoryId>('concept');
  const [captureReference, setCaptureReference] = useState('');
  const [capturePrompt, setCapturePrompt] = useState('');
  const [showCaptureExtras, setShowCaptureExtras] = useState(false);
  const [captureError, setCaptureError] = useState<string | null>(null);

  // In-place Edit Sheet state (works for both learnedItems & learnStack without route jumps)
  const [editingTopic, setEditingTopic] = useState<FeynmanDeckTopic | null>(null);
  const [editTitle, setEditTitle] = useState('');
  const [editCaptureCatId, setEditCaptureCatId] = useState<RecallCaptureCategoryId>('concept');
  const [editLearnStackCat, setEditLearnStackCat] = useState<LearnItem['category']>('custom');
  const [editReference, setEditReference] = useState('');
  const [editPromptOrWhy, setEditPromptOrWhy] = useState('');
  const [editError, setEditError] = useState<string | null>(null);

  // Prompt mode & retrieval state
  const [modeId, setModeId] = useState<FeynmanPromptModeId>('explain_simply');
  const [showMoreModes, setShowMoreModes] = useState(false);
  const [loopStep, setLoopStep] = useState<'retrieve' | 'feedback'>('retrieve');
  const [answerModality, setAnswerModality] = useState<'text' | 'voice'>('text');
  const [isListening, setIsListening] = useState(false);
  const [speechError, setSpeechError] = useState<string | null>(null);
  const [draftAnswer, setDraftAnswer] = useState('');
  const [confidence, setConfidence] = useState<1 | 2 | 3 | 4 | 5 | undefined>(3);
  const [missingPieceNote, setMissingPieceNote] = useState('');
  const [difficulty, setDifficulty] = useState<'easy' | 'okay' | 'hard' | undefined>(undefined);
  const [reviewChoice, setReviewChoice] = useState<FeynmanReviewChoice>('few_days');
  const [justSavedLabel, setJustSavedLabel] = useState<string | null>(null);
  const [showPriorExplanation, setShowPriorExplanation] = useState(false);
  const [showRecentHistory, setShowRecentHistory] = useState(true);

  const hasSpeechRecognition =
    typeof window !== 'undefined' &&
    Boolean((window as any).SpeechRecognition || (window as any).webkitSpeechRecognition);

  const activeTopic: FeynmanDeckTopic | null = useMemo(() => {
    const targetId = selectedTopicId ?? internalTopicId;
    if (targetId) {
      const hitInFiltered = filteredDeck.find(t => t.id === targetId);
      if (hitInFiltered) return hitInFiltered;
      const hitInFull = fullDeck.find(t => t.id === targetId);
      if (hitInFull && statusFilter === 'all' && categoryFilter === 'all') return hitInFull;
    }
    return filteredDeck[0] || null;
  }, [filteredDeck, fullDeck, internalTopicId, selectedTopicId, statusFilter, categoryFilter]);

  const openEditorForTopic = (topic: FeynmanDeckTopic) => {
    soundManager.playChime('click');
    setEditingTopic(topic);
    setEditTitle(topic.title);
    setEditError(null);
    if (topic.source === 'learnedItems') {
      const raw = (state.learnedItems || []).find(i => i.id === topic.id);
      setEditCaptureCatId(inferCaptureCategoryId(topic));
      setEditReference(raw?.recallAnswer || raw?.keyTakeaway || raw?.takeaway || topic.referenceAnswer || '');
      setEditPromptOrWhy(raw?.recallPrompt || topic.customPrompt || '');
    } else if (topic.source === 'learnStack') {
      const raw = (state.learnStack || []).find(i => i.id === topic.id);
      setEditLearnStackCat(raw?.category || 'custom');
      setEditReference(raw?.summary || topic.referenceAnswer || '');
      setEditPromptOrWhy(raw?.whyNote || topic.practicalNote || '');
    }
  };

  useEffect(() => {
    if (!editRequestTopicId) return;
    const hit = fullDeck.find(t => t.id === editRequestTopicId);
    if (hit) {
      openEditorForTopic(hit);
    }
    onEditRequestHandled?.();
  }, [editRequestTopicId, fullDeck, onEditRequestHandled]);

  const activeMode = getFeynmanPromptMode(modeId);
  const promptText = activeTopic
    ? buildFeynmanPromptText(modeId, activeTopic.title)
    : 'Capture or pick any topic to explain in your own words.';

  const nextAction = useMemo(
    () => (activeTopic ? getRecallNextActionGuidance(activeTopic, today) : null),
    [activeTopic, today]
  );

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
    () => selectRecentRecallAttempts(state?.recallAttempts, isLowEnergy ? 3 : 5),
    [state?.recallAttempts, isLowEnergy]
  );

  const topicTitleMap = useMemo(() => {
    const map = new Map<string, string>();
    for (const item of fullDeck) map.set(item.id, item.title);
    return map;
  }, [fullDeck]);

  const resetAttemptDraft = () => {
    setLoopStep('retrieve');
    setDraftAnswer('');
    setConfidence(3);
    setMissingPieceNote('');
    setDifficulty(undefined);
    setReviewChoice('few_days');
    setShowPriorExplanation(false);
    setSpeechError(null);
  };

  const handleSelectTopic = (topic: FeynmanDeckTopic) => {
    soundManager.playChime('click');
    setInternalTopicId(topic.id);
    onTopicChange?.(topic.id);
    setJustSavedLabel(null);
    resetAttemptDraft();
  };

  const handleQuickCaptureSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const validation = validateQuickCaptureInput({
      title: captureTitle,
      referenceAnswer: captureReference,
      promptQuestion: capturePrompt,
    });
    if (!validation.valid) {
      setCaptureError(validation.error);
      return;
    }

    const payload = buildQuickCaptureLearnedPayload(
      {
        title: captureTitle,
        categoryId: captureCategoryId,
        referenceAnswer: captureReference,
        promptQuestion: capturePrompt,
      },
      today
    );

    addLearnedItem(payload);
    soundManager.playChime('success');
    setStatusFilter('all');
    setCategoryFilter('all');
    setInternalTopicId(payload.id);
    onTopicChange?.(payload.id);
    setCaptureTitle('');
    setCaptureReference('');
    setCapturePrompt('');
    setCaptureError(null);
    setShowCaptureExtras(false);
    setIsQuickCaptureOpen(false);
    setJustSavedLabel(`Captured "${payload.title}" · Ready for first explanation`);
    resetAttemptDraft();
  };

  const handleSaveTopicEdit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!editingTopic) return;
    const validation = validateQuickCaptureInput({ title: editTitle });
    if (!validation.valid) {
      setEditError(validation.error);
      return;
    }

    const cleanTitle = editTitle.trim();
    const cleanRef = editReference.trim();
    const cleanExtra = editPromptOrWhy.trim();

    if (editingTopic.source === 'learnedItems') {
      const cat =
        RECALL_CAPTURE_CATEGORIES.find(c => c.id === editCaptureCatId) || RECALL_CAPTURE_CATEGORIES[0];
      updateLearnedItem(editingTopic.id, {
        title: cleanTitle,
        pillarId: cat.pillarId,
        category: cat.category,
        domain: cat.category,
        sourceType: cat.sourceType,
        emoji: cat.emoji,
        takeaway: cleanRef,
        keyTakeaway: cleanRef || undefined,
        recallAnswer: cleanRef,
        recallPrompt: cleanExtra,
      });
    } else if (editingTopic.source === 'learnStack') {
      setState(prev => ({
        ...prev,
        learnStack: applyLearnStackTopicEdit(prev.learnStack || [], editingTopic.id, {
          title: cleanTitle,
          category: editLearnStackCat,
          summary: cleanRef,
          whyNote: cleanExtra,
        }),
      }));
      soundManager.playChime('click');
      showToast('Mental model updated');
    }

    setJustSavedLabel(`Updated "${cleanTitle}" without leaving Recall`);
    setEditingTopic(null);
    setEditError(null);
  };

  const handleMarkMastered = () => {
    if (!activeTopic) return;
    if (activeTopic.source === 'learnedItems') {
      const raw = (state.learnedItems || []).find(i => i.id === activeTopic.id);
      updateLearnedItem(
        activeTopic.id,
        buildMasteredLearnedItemUpdates(today, raw?.repetitions || 0)
      );
    } else if (activeTopic.source === 'learnStack') {
      const longDate = DateUtils.addDays(today, 60);
      setState(prev => ({
        ...prev,
        learnStack: (prev.learnStack || []).map(item =>
          item.id === activeTopic.id
            ? {
                ...item,
                masteryRating: 3,
                teachBackCount: Math.max(item.teachBackCount || 0, 2),
                lastTeachBackDate: today,
                nextReviewDue: longDate,
              }
            : item
        ),
      }));
      soundManager.playChime('success');
    }

    setJustSavedLabel(`Marked "${activeTopic.title}" as Mastered`);
    const nextCandidate =
      fullDeck.find(
        t => t.id !== activeTopic.id && (t.status === 'needs_review' || t.status === 'due' || t.status === 'newly_captured')
      ) ||
      fullDeck.find(t => t.id !== activeTopic.id) ||
      null;
    if (nextCandidate) {
      setInternalTopicId(nextCandidate.id);
      onTopicChange?.(nextCandidate.id);
    }
    resetAttemptDraft();
  };

  const handleSpeakPrompt = () => {
    if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
      try {
        window.speechSynthesis.cancel();
        const utterance = new SpeechSynthesisUtterance(promptText);
        utterance.rate = 0.95;
        window.speechSynthesis.speak(utterance);
      } catch {
        setSpeechError('Text-to-speech is unavailable in this browser.');
      }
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
      fullDeck.find(
        t => t.id !== activeTopic.id && (t.status === 'needs_review' || t.status === 'due' || t.status === 'newly_captured')
      ) ||
      fullDeck.find(t => t.id !== activeTopic.id) ||
      null;

    if (nextCandidate) {
      setInternalTopicId(nextCandidate.id);
      onTopicChange?.(nextCandidate.id);
    }
    resetAttemptDraft();
  };

  const handleJumpToNextUrgent = () => {
    const urgent = fullDeck.find(
      t =>
        t.id !== activeTopic?.id &&
        (t.status === 'needs_review' || t.status === 'due' || t.status === 'newly_captured')
    );
    if (urgent) {
      if (statusFilter !== 'all' && urgent.status !== statusFilter) {
        setStatusFilter('all');
      }
      handleSelectTopic(urgent);
    }
  };

  if (isHydrating) {
    return (
      <section
        aria-label="Loading recall deck"
        className="rounded-xl bg-[var(--surface)] border border-[var(--line)] p-5 flex flex-col gap-2"
      >
        <div className="text-sm font-semibold text-[var(--text)]">Loading recall deck...</div>
        <p className="text-xs text-[var(--text-2)]">
          Restoring your saved concepts, teach-back notes, and review intervals from offline storage.
        </p>
      </section>
    );
  }

  if (deckResult.error) {
    return (
      <section
        role="alert"
        aria-label="Recall deck recovery"
        className="rounded-xl bg-[var(--surface)] border border-[var(--warn)]/50 p-5 flex flex-col gap-3"
      >
        <div>
          <h2 className="text-base font-semibold text-[var(--text)]">
            Could not open your Feynman Recall deck
          </h2>
          <p className="text-xs text-[var(--text-2)] mt-1">{deckResult.error}</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => setRetryNonce(n => n + 1)}
            className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
          >
            Retry Deck Load
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('settings')}
            className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
          >
            Open Backups &amp; Settings
          </button>
        </div>
      </section>
    );
  }

  const visibleDeckTopics = showAllTopics ? filteredDeck : filteredDeck.slice(0, 6);
  const activeStatus: RecallTopicStatus =
    activeTopic?.status || (activeTopic?.isDue ? 'due' : 'recalled');
  const activeStatusMeta = RECALL_STATUS_META[activeStatus];

  return (
    <section
      aria-label="Feynman Recall guided loop"
      className="flex flex-col gap-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] p-4 sm:p-5"
    >
      {/* Header & Quick Capture CTA */}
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
                {dueOrNeedsReviewCount} due today
              </span>
            </div>
            <p className="text-xs text-[var(--text-2)] mt-0.5">
              Explain in plain words before checking notes, then pick your next review day.
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setIsQuickCaptureOpen(prev => !prev);
            setCaptureError(null);
          }}
          aria-expanded={isQuickCaptureOpen}
          className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5 transition-opacity hover:opacity-90 shrink-0"
        >
          {isQuickCaptureOpen ? (
            <X className="w-4 h-4 stroke-[1.75]" />
          ) : (
            <Plus className="w-4 h-4 stroke-[1.75]" />
          )}
          <span>{isQuickCaptureOpen ? 'Close capture' : 'Quick capture'}</span>
        </button>
      </div>

      {/* Low-Energy Mode Compatibility Notice */}
      {isLowEnergy && (
        <div
          role="status"
          className="px-3.5 py-2.5 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/35 flex items-center justify-between gap-2.5 flex-wrap"
        >
          <div className="flex items-center gap-2 min-w-0 flex-1">
            <Shield className="w-4 h-4 text-[var(--ember-text)] stroke-[1.75] shrink-0" />
            <div className="text-xs text-[var(--ember-text)] min-w-0">
              <span className="font-semibold">Low-Energy Mode:</span>{' '}
              <span>Showing essential due topics only. Keep answers brief — 1–2 plain sentences is enough.</span>
            </div>
          </div>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              toggleMvdMode();
            }}
            className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--ember)] text-[var(--on-ember)] text-xs font-semibold shrink-0"
          >
            Exit Low-Energy
          </button>
        </div>
      )}

      {/* Save Confirmation Banner */}
      {justSavedLabel && (
        <div
          role="status"
          className="px-3.5 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--ok)]/40 text-xs font-medium text-[var(--ok)] flex items-center justify-between gap-2"
        >
          <span className="flex items-center gap-2 min-w-0">
            <Check className="w-4 h-4 stroke-[1.75] shrink-0" />
            <span className="truncate">{justSavedLabel}</span>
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

      {/* Quick Capture Composer (Persists to state.learnedItems) */}
      {isQuickCaptureOpen && (
        <form
          onSubmit={handleQuickCaptureSubmit}
          aria-label="Quick capture recall item"
          className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line-strong)] flex flex-col gap-3"
        >
          <div className="flex items-center justify-between gap-2">
            <div>
              <h3 className="text-xs font-semibold text-[var(--text)]">
                Quick Capture — Save to Recall Deck
              </h3>
              <p className="text-[11px] text-[var(--text-2)]">
                Saved offline to your Wisdom &amp; Recall deck with zero required extras.
              </p>
            </div>
          </div>

          {captureError && (
            <div
              role="alert"
              className="px-3 py-2 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/40 text-xs text-[var(--ember-text)] font-medium"
            >
              {captureError}
            </div>
          )}

          <div className="flex flex-col gap-1">
            <label
              htmlFor="feynman-capture-title"
              className="text-[11px] font-semibold text-[var(--text-2)]"
            >
              Concept or idea *
            </label>
            <input
              id="feynman-capture-title"
              type="text"
              value={captureTitle}
              onChange={e => {
                setCaptureTitle(e.target.value);
                if (captureError) setCaptureError(null);
              }}
              placeholder="e.g. Implementation Intentions, Compounding Buffers"
              className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-sm text-[var(--text)] focus:outline-none focus:border-[var(--primary)]"
            />
          </div>

          <div className="flex flex-col gap-1.5">
            <span className="text-[11px] font-semibold text-[var(--text-2)]">
              Category / Item type
            </span>
            <div className="flex flex-wrap gap-1.5" role="group" aria-label="Capture item type">
              {RECALL_CAPTURE_CATEGORIES.map(cat => {
                const selected = captureCategoryId === cat.id;
                return (
                  <button
                    key={cat.id}
                    type="button"
                    aria-pressed={selected}
                    onClick={() => setCaptureCategoryId(cat.id)}
                    className={`min-h-[44px] px-3 py-1.5 rounded-xl text-xs font-medium border transition-colors flex items-center gap-1.5 ${
                      selected
                        ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                        : 'bg-[var(--surface)] text-[var(--text-2)] border-[var(--line)] hover:text-[var(--text)]'
                    }`}
                  >
                    <EntityIcon icon={cat.emoji} sizeClass="w-3.5 h-3.5" textClass="text-xs leading-none" />
                    <span>{cat.label}</span>
                  </button>
                );
              })}
            </div>
          </div>

          <button
            type="button"
            onClick={() => setShowCaptureExtras(prev => !prev)}
            aria-expanded={showCaptureExtras}
            className="min-h-[44px] px-3 py-1.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-between"
          >
            <span>Add optional reference note or custom question</span>
            {showCaptureExtras ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
          </button>

          {showCaptureExtras && (
            <div className="flex flex-col gap-2.5">
              <div className="flex flex-col gap-1">
                <label
                  htmlFor="feynman-capture-prompt"
                  className="text-[11px] font-semibold text-[var(--text-2)]"
                >
                  Optional recall prompt
                </label>
                <input
                  id="feynman-capture-prompt"
                  type="text"
                  value={capturePrompt}
                  onChange={e => setCapturePrompt(e.target.value)}
                  placeholder="e.g. When does an If-Then anchor work best?"
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--primary)]"
                />
              </div>
              <div className="flex flex-col gap-1">
                <label
                  htmlFor="feynman-capture-reference"
                  className="text-[11px] font-semibold text-[var(--text-2)]"
                >
                  Optional reference explanation (shown only after retrieval)
                </label>
                <textarea
                  id="feynman-capture-reference"
                  value={captureReference}
                  onChange={e => setCaptureReference(e.target.value)}
                  rows={2}
                  placeholder="Leave blank if you want to test yourself first and fill this in later..."
                  className="w-full p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--primary)] resize-y"
                />
              </div>
            </div>
          )}

          <div className="flex items-center justify-end gap-2">
            <button
              type="button"
              onClick={() => {
                setIsQuickCaptureOpen(false);
                setCaptureError(null);
              }}
              className="min-h-[44px] px-3.5 py-2 rounded-xl text-xs font-medium text-[var(--text-2)]"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold transition-opacity hover:opacity-90"
            >
              Save &amp; Recall
            </button>
          </div>
        </form>
      )}

      {/* Calibration check (hidden by default in low-energy mode unless expanded) */}
      {!isLowEnergy && calibration.sampleSize >= 3 && (
        <div
          className={`px-3.5 py-2.5 rounded-xl border text-xs flex items-start gap-2 ${
            calibration.status === 'watch_illusion_of_knowing'
              ? 'bg-[var(--ember-soft)] border-[var(--ember)]/30 text-[var(--ember-text)]'
              : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)]'
          }`}
        >
          <Brain className="w-4 h-4 stroke-[1.75] shrink-0 mt-0.5" />
          <div className="min-w-0 flex-1">
            <span className="font-semibold text-[var(--text)]">Calibration check (Dunlosky et al., 2013): </span>
            <span>{calibration.guidance}</span>
          </div>
        </div>
      )}

      {/* Lifecycle Status Filters + Category Filter Toggle */}
      {fullDeck.length > 0 && (
        <div className="flex flex-col gap-2">
          <div
            className="flex items-center gap-1.5 overflow-x-auto pb-1 scrollbar-none"
            role="group"
            aria-label="Filter recall topics by lifecycle status"
          >
            {STATUS_FILTER_ORDER.map(tab => {
              const count = statusCounts[tab.id];
              const selected = statusFilter === tab.id;
              return (
                <button
                  key={tab.id}
                  type="button"
                  aria-pressed={selected}
                  onClick={() => {
                    soundManager.playChime('click');
                    setStatusFilter(tab.id);
                  }}
                  className={`min-h-[44px] px-3 py-1.5 rounded-xl text-xs font-medium whitespace-nowrap border transition-colors flex items-center gap-1.5 shrink-0 ${
                    selected
                      ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                      : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)] hover:text-[var(--text)]'
                  }`}
                >
                  <span>{tab.label}</span>
                  <span className="font-mono tabular-nums text-[11px] opacity-85">
                    ({count})
                  </span>
                </button>
              );
            })}
          </div>

          {/* Deck Controls & Optional Category Filter */}
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <span className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-2)] tabular-nums">
              Deck Queue ({filteredDeck.length}
              {isLowEnergy && statusFilter === 'all' && categoryFilter === 'all' ? ' priority' : ''})
            </span>
            <div className="flex items-center gap-1.5 flex-wrap">
              <button
                type="button"
                aria-expanded={showCategoryBar}
                onClick={() => setShowCategoryBar(prev => !prev)}
                className={`min-h-[44px] px-2.5 py-1.5 rounded-lg border text-[11px] font-medium flex items-center gap-1.5 ${
                  categoryFilter !== 'all' || showCategoryBar
                    ? 'bg-[var(--surface-sunken)] border-[var(--line-strong)] text-[var(--text)]'
                    : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)]'
                }`}
              >
                <Filter className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>
                  {categoryFilter === 'all'
                    ? 'Types'
                    : RECALL_FILTER_CATEGORIES.find(c => c.id === categoryFilter)?.label}
                </span>
              </button>

              {!isLowEnergy && filteredDeck.length > 2 && (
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
                  title="Interleave topics across categories (Rohrer & Taylor, 2007)"
                >
                  <Shuffle className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                  <span>{useInterleavedDeck ? 'Interleaved' : 'Grouped'}</span>
                </button>
              )}

              {filteredDeck.length > 6 && (
                <button
                  type="button"
                  onClick={() => setShowAllTopics(prev => !prev)}
                  className="text-xs font-medium text-[var(--ember-text)] hover:underline min-h-[44px] px-2 flex items-center"
                >
                  {showAllTopics ? 'Show fewer' : `Show all (${filteredDeck.length})`}
                </button>
              )}
            </div>
          </div>

          {showCategoryBar && (
            <div
              className="flex items-center gap-1.5 overflow-x-auto pb-1 scrollbar-none"
              role="group"
              aria-label="Filter by category or item type"
            >
              {RECALL_FILTER_CATEGORIES.map(cat => {
                const selected = categoryFilter === cat.id;
                return (
                  <button
                    key={cat.id}
                    type="button"
                    aria-pressed={selected}
                    onClick={() => setCategoryFilter(cat.id)}
                    className={`min-h-[44px] px-3 py-1.5 rounded-xl text-xs font-medium whitespace-nowrap border transition-colors shrink-0 ${
                      selected
                        ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                        : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)] hover:text-[var(--text)]'
                    }`}
                  >
                    {cat.label}
                  </button>
                );
              })}
            </div>
          )}

          {filteredDeck.length > 0 && (
            <div className={showAllTopics ? 'flex flex-wrap gap-1.5' : 'flex items-center gap-1.5 overflow-x-auto pb-1 scrollbar-none'}>
              {visibleDeckTopics.map(topic => {
                const isSelected = activeTopic?.id === topic.id;
                const tStatus = topic.status || (topic.isDue ? 'due' : 'recalled');
                const shortBadge = RECALL_STATUS_META[tStatus].shortLabel;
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
                    <span className="truncate max-w-[165px] sm:max-w-[210px]">{topic.title}</span>
                    <span
                      className={`text-[10px] px-1.5 py-0.5 rounded-lg font-mono font-semibold shrink-0 ${
                        isSelected
                          ? 'bg-[var(--on-primary)]/20 text-[var(--on-primary)]'
                          : tStatus === 'needs_review' || tStatus === 'due'
                          ? 'bg-[var(--ember-soft)] text-[var(--ember-text)]'
                          : 'bg-[var(--surface)] text-[var(--text-2)]'
                      }`}
                    >
                      {shortBadge}
                    </span>
                  </button>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* Main Guided Recall Card OR Empty States */}
      {fullDeck.length === 0 ? (
        <div className="p-6 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] text-center flex flex-col items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center text-[var(--ember-text)]">
            <Brain className="w-5 h-5 stroke-[1.75]" />
          </div>
          <div className="text-sm font-semibold text-[var(--text)]">
            No topics in your recall deck yet
          </div>
          <p className="text-xs text-[var(--text-2)] max-w-sm">
            Capture one concept in plain words to begin practicing offline retrieval.
          </p>
          <button
            type="button"
            onClick={() => setIsQuickCaptureOpen(true)}
            className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
          >
            Capture First Topic
          </button>
        </div>
      ) : !activeTopic ? (
        <div className="p-5 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] text-center flex flex-col items-center gap-3">
          <div className="text-sm font-semibold text-[var(--text)]">
            No topics match this filter
          </div>
          <p className="text-xs text-[var(--text-2)] max-w-sm">
            {statusFilter !== 'all'
              ? `No topics are currently in "${RECALL_STATUS_META[statusFilter].label}".`
              : 'No topics match the selected category filter.'}
          </p>
          <div className="flex flex-wrap items-center justify-center gap-2">
            <button
              type="button"
              onClick={() => {
                setStatusFilter('all');
                setCategoryFilter('all');
              }}
              className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
            >
              Show All Topics ({fullDeck.length})
            </button>
            <button
              type="button"
              onClick={() => setIsQuickCaptureOpen(true)}
              className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
            >
              Quick Capture
            </button>
          </div>
        </div>
      ) : (
        <div className="p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-3.5">
          {/* Active Topic Header + Status + In-Place Edit & Schedule */}
          <div className="flex flex-col sm:flex-row sm:items-start sm:justify-between gap-2.5 pb-2.5 border-b border-[var(--line)]">
            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-1.5 flex-wrap text-[11px] font-mono tabular-nums text-[var(--text-2)]">
                <span
                  className={`px-2 py-0.5 rounded-lg border font-semibold ${STATUS_BADGE_STYLES[activeStatus]}`}
                >
                  {activeStatusMeta.label}
                </span>
                <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
                  <EntityIcon icon={activeTopic.emoji} sizeClass="w-3.5 h-3.5 rounded object-cover" textClass="text-xs leading-none" />
                  <span>{activeTopic.categoryLabel || activeTopic.category}</span>
                  {activeTopic.sourceTypeLabel && (
                    <span className="opacity-75">· {activeTopic.sourceTypeLabel}</span>
                  )}
                </span>
                {activeTopic.attemptCount > 0 && (
                  <span>{activeTopic.attemptCount} logged</span>
                )}
              </div>
              <h3 className="text-base font-semibold text-[var(--text)] mt-1.5 break-words">
                {activeTopic.title}
              </h3>
            </div>

            <div className="flex items-center gap-1.5 shrink-0 flex-wrap">
              <button
                type="button"
                onClick={() => openEditorForTopic(activeTopic)}
                aria-label={`Edit ${activeTopic.title}`}
                className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5"
              >
                <Edit2 className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Edit</span>
              </button>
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

          {speechError && (
            <div role="status" className="text-xs text-[var(--ember-text)]">
              {speechError}
            </div>
          )}

          {/* Clear Next Action & Review Status Callout */}
          {nextAction && (
            <div className="px-3 py-2.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-wrap items-center justify-between gap-2">
              <div className="min-w-0 flex-1">
                <div className="text-[11px] font-mono tabular-nums text-[var(--text-2)]">
                  {nextAction.reviewStatusLabel}
                </div>
                <div className="text-xs font-semibold text-[var(--text)] mt-0.5">
                  Next action: {nextAction.actionLabel}
                </div>
              </div>
              {!nextAction.isUrgent && dueOrNeedsReviewCount > 0 && (
                <button
                  type="button"
                  onClick={handleJumpToNextUrgent}
                  className="min-h-[44px] px-3 py-1.5 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/30 text-xs font-semibold text-[var(--ember-text)] shrink-0"
                >
                  Next due topic
                </button>
              )}
            </div>
          )}

          {/* Inline Edit Topic Form (Zero Navigation Confusion) */}
          {editingTopic && editingTopic.id === activeTopic.id && (
            <form
              onSubmit={handleSaveTopicEdit}
              aria-label="Edit active recall topic"
              className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line-strong)] flex flex-col gap-3"
            >
              <div className="flex items-center justify-between gap-2">
                <span className="text-xs font-semibold text-[var(--text)]">
                  Edit Topic In Place
                </span>
                <button
                  type="button"
                  onClick={() => {
                    setEditingTopic(null);
                    setEditError(null);
                  }}
                  aria-label="Close topic editor"
                  className="min-w-[44px] min-h-[44px] rounded-lg flex items-center justify-center text-[var(--text-2)]"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              {editError && (
                <div
                  role="alert"
                  className="px-3 py-2 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/40 text-xs text-[var(--ember-text)]"
                >
                  {editError}
                </div>
              )}

              <div className="flex flex-col gap-1">
                <label
                  htmlFor="feynman-edit-title"
                  className="text-[11px] font-semibold text-[var(--text-2)]"
                >
                  Title *
                </label>
                <input
                  id="feynman-edit-title"
                  type="text"
                  value={editTitle}
                  onChange={e => {
                    setEditTitle(e.target.value);
                    if (editError) setEditError(null);
                  }}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-[var(--text)] focus:outline-none focus:border-[var(--primary)]"
                />
              </div>

              {editingTopic.source === 'learnedItems' ? (
                <div className="flex flex-col gap-1.5">
                  <span className="text-[11px] font-semibold text-[var(--text-2)]">
                    Category / Item type
                  </span>
                  <div className="flex flex-wrap gap-1.5">
                    {RECALL_CAPTURE_CATEGORIES.map(cat => (
                      <button
                        key={cat.id}
                        type="button"
                        aria-pressed={editCaptureCatId === cat.id}
                        onClick={() => setEditCaptureCatId(cat.id)}
                        className={`min-h-[44px] px-2.5 py-1.5 rounded-xl text-xs font-medium border ${
                          editCaptureCatId === cat.id
                            ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                            : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]'
                        }`}
                      >
                        {cat.label}
                      </button>
                    ))}
                  </div>
                </div>
              ) : (
                <div className="flex flex-col gap-1.5">
                  <label
                    htmlFor="feynman-edit-ls-cat"
                    className="text-[11px] font-semibold text-[var(--text-2)]"
                  >
                    Mental model category
                  </label>
                  <select
                    id="feynman-edit-ls-cat"
                    value={editLearnStackCat}
                    onChange={e => setEditLearnStackCat(e.target.value as LearnItem['category'])}
                    className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--primary)]"
                  >
                    {LEARN_STACK_CATEGORIES.map(c => (
                      <option key={c.id} value={c.id}>
                        {c.label}
                      </option>
                    ))}
                  </select>
                </div>
              )}

              <div className="flex flex-col gap-1">
                <label
                  htmlFor="feynman-edit-extra"
                  className="text-[11px] font-semibold text-[var(--text-2)]"
                >
                  {editingTopic.source === 'learnedItems'
                    ? 'Recall prompt question (optional)'
                    : 'Practical application note (optional)'}
                </label>
                <input
                  id="feynman-edit-extra"
                  type="text"
                  value={editPromptOrWhy}
                  onChange={e => setEditPromptOrWhy(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--primary)]"
                />
              </div>

              <div className="flex flex-col gap-1">
                <label
                  htmlFor="feynman-edit-ref"
                  className="text-[11px] font-semibold text-[var(--text-2)]"
                >
                  Reference explanation / takeaway
                </label>
                <textarea
                  id="feynman-edit-ref"
                  value={editReference}
                  onChange={e => setEditReference(e.target.value)}
                  rows={3}
                  className="w-full p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--primary)] resize-y"
                />
              </div>

              <div className="flex items-center justify-end gap-2">
                <button
                  type="button"
                  onClick={() => {
                    setEditingTopic(null);
                    setEditError(null);
                  }}
                  className="min-h-[44px] px-3.5 py-2 rounded-xl text-xs font-medium text-[var(--text-2)]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
                >
                  Save Changes
                </button>
              </div>
            </form>
          )}

          {/* Prompt Mode Selector: Explain Simply + Teach-Back + Recommended */}
          <div className="flex flex-col gap-2">
            <div className="flex items-center justify-between gap-2">
              <span className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
                Recall Style
              </span>
              {!isLowEnergy && (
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
              )}
            </div>

            <div className="flex flex-wrap gap-1.5" role="group" aria-label="Recommended prompt modes">
              {/* Surface Teach-back directly alongside Explain simply so both core flows are 1-tap */}
              {[
                getFeynmanPromptMode('explain_simply'),
                getFeynmanPromptMode('teach_back'),
                ...RECOMMENDED_FEYNMAN_MODES.filter(m => m.id !== 'explain_simply'),
              ].map(mode => {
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

            {!isLowEnergy && showMoreModes && (
              <div
                className="flex flex-wrap gap-1.5 pt-2 border-t border-[var(--line)]"
                role="group"
                aria-label="Additional prompt modes"
              >
                {MORE_FEYNMAN_MODES.filter(m => m.id !== 'teach_back').map(mode => {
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
                Saved prompt context: &ldquo;{activeTopic.customPrompt}&rdquo;
              </p>
            )}
          </div>

          {/* STEP 1: EXPLAIN IN OWN WORDS + CONFIDENCE BEFORE REVEAL */}
          {loopStep === 'retrieve' && (
            <div className="flex flex-col gap-3.5">
              {/* Retrieval Input Modality Selector */}
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div
                  className="inline-flex rounded-xl bg-[var(--surface)] border border-[var(--line)] p-0.5 gap-1"
                  role="group"
                  aria-label="Answer input mode"
                >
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
                      setSpeechError(null);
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
                        rec.onerror = () => {
                          setIsListening(false);
                          setSpeechError('Voice dictation unavailable offline or permission denied; you can type or mark spoken aloud.');
                        };
                        rec.onend = () => setIsListening(false);
                        rec.start();
                      } catch {
                        setIsListening(false);
                        setSpeechError('Voice dictation failed to start; you can type your note instead.');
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
                    ? 'Explain aloud in plain words (~30s) & optionally jot key phrases'
                    : modeId === 'teach_back'
                    ? 'Teach it back from memory in your own words (no peeking at notes)'
                    : 'Explain in your own words (~30 seconds, 1–3 clear sentences)'}
                </label>
                <textarea
                  id="feynman-short-answer"
                  value={draftAnswer}
                  onChange={e => setDraftAnswer(e.target.value)}
                  rows={3}
                  placeholder={
                    answerModality === 'voice'
                      ? 'Optional: jot any phrase or gap from what you explained aloud...'
                      : 'Write how you would explain this simply to a friend without looking at notes...'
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
                    ? 'Ready to compare with your reference or self-reflect.'
                    : 'Drawing a blank is fine — reveal to refresh, then try one line.'}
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

          {/* STEP 2 & 3: HONEST REFERENCE / REFLECTION + TEACH-BACK REVISION + SPACED REVIEW */}
          {loopStep === 'feedback' && feedback && (
            <div className="flex flex-col gap-3.5">
              {/* Your Retrieval Snapshot */}
              <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-1">
                <div className="flex items-center justify-between gap-2 text-[11px] text-[var(--text-2)]">
                  <span className="font-semibold uppercase tracking-wider">Your Explanation</span>
                  <span className="font-mono tabular-nums font-medium">
                    Confidence: {confidence ? `${confidence}/5` : 'Not rated'}
                  </span>
                </div>
                <p className="text-xs text-[var(--text)] leading-relaxed whitespace-pre-wrap">
                  {draftAnswer.trim() ||
                    (answerModality === 'voice'
                      ? '(Explained aloud — review your clarity against the note below.)'
                      : '(No written draft — review the note below and jot one takeaway.)')}
                </p>
              </div>

              {/* Saved Reference OR Explicitly Labeled Reflection Prompt */}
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
                    No saved reference explanation exists yet. Tap Edit above if you want to save one after this round, or check whether your explanation states what it is and when it applies.
                  </p>
                )}
                {activeTopic.practicalNote && (
                  <p className="text-[11px] text-[var(--text-2)] pt-1 border-t border-[var(--line)]">
                    Practical note: {activeTopic.practicalNote}
                  </p>
                )}
              </div>

              {/* Prior Teach-Back / Explanation Comparison (revealed only post-retrieval) */}
              {activeTopic.existingExplanation && (
                <div className="rounded-xl bg-[var(--surface)] border border-[var(--line)] p-3 flex flex-col gap-1.5">
                  <button
                    type="button"
                    aria-expanded={showPriorExplanation}
                    onClick={() => setShowPriorExplanation(prev => !prev)}
                    className="min-h-[44px] flex items-center justify-between text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
                  >
                    <span>Compare with your previous teach-back</span>
                    {showPriorExplanation ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
                  </button>
                  {showPriorExplanation && (
                    <p className="text-xs text-[var(--text)] leading-relaxed whitespace-pre-wrap pt-1 border-t border-[var(--line)]">
                      {activeTopic.existingExplanation}
                    </p>
                  )}
                </div>
              )}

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

              {/* Missing Piece / Teach-Back Refinement */}
              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor="feynman-missing-piece"
                  className="text-xs font-semibold text-[var(--text)]"
                >
                  Spot the gap or refine your teach-back (optional)
                </label>
                <textarea
                  id="feynman-missing-piece"
                  value={missingPieceNote}
                  onChange={e => setMissingPieceNote(e.target.value)}
                  rows={2}
                  placeholder="Write the missing condition or simpler analogy you want to remember next time..."
                  className="w-full p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-3)] focus:outline-none focus:border-[var(--primary)] resize-y"
                />
              </div>

              {/* Retrieval Effort Check */}
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="text-xs font-medium text-[var(--text-2)]">
                  How did recall feel?
                </span>
                <div className="flex items-center gap-1.5" role="group" aria-label="Retrieval difficulty">
                  {DIFFICULTY_LEVELS.map(d => {
                    const selected = difficulty === d.value;
                    return (
                      <button
                        key={d.value}
                        type="button"
                        onClick={() => {
                          const nextDiff = selected ? undefined : d.value;
                          setDifficulty(nextDiff);
                          if (nextDiff === 'hard') setReviewChoice('soon');
                          else if (nextDiff === 'easy' && reviewChoice === 'soon') setReviewChoice('next_week');
                        }}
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
                <div className="flex items-center gap-1.5 flex-wrap">
                  <button
                    type="button"
                    onClick={() => setLoopStep('retrieve')}
                    className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1.5"
                  >
                    <RotateCcw className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Edit draft</span>
                  </button>
                  {activeStatus !== 'completed' && (
                    <button
                      type="button"
                      onClick={handleMarkMastered}
                      className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--ok)] hover:border-[var(--ok)]/50 flex items-center gap-1.5"
                    >
                      <Sparkles className="w-3.5 h-3.5 stroke-[1.75]" />
                      <span>Mark Mastered</span>
                    </button>
                  )}
                </div>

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

      {/* Recent Recall Log */}
      {recentAttempts.length > 0 && (
        <div className="pt-2 border-t border-[var(--line)] flex flex-col gap-2">
          <button
            type="button"
            aria-expanded={showRecentHistory}
            onClick={() => setShowRecentHistory(prev => !prev)}
            className="min-h-[44px] flex items-center justify-between text-left"
          >
            <span className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
              Recent Recall Sessions ({recentAttempts.length})
            </span>
            {showRecentHistory ? (
              <ChevronUp className="w-4 h-4 text-[var(--text-2)]" />
            ) : (
              <ChevronDown className="w-4 h-4 text-[var(--text-2)]" />
            )}
          </button>

          {showRecentHistory && (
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
                        {att.difficulty && (
                          <>
                            <span>·</span>
                            <span className="capitalize">{att.difficulty}</span>
                          </>
                        )}
                        {att.missingPieceNote && (
                          <>
                            <span>·</span>
                            <span className="truncate max-w-[200px]">Gap: {att.missingPieceNote}</span>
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
          )}
        </div>
      )}

      {/* Modest Learning-Science Design Note */}
      <p className="text-[11px] text-[var(--text-2)] pt-1 border-t border-[var(--line)] leading-relaxed">
        Offline self-explanation and spaced review prompts informed by retrieval-practice and metacognitive calibration research (Dunlosky et al., 2013; Rohrer &amp; Taylor, 2007). Soft-archiving without mastery is deferred to keep existing saved schemas intact.
      </p>
    </section>
  );
};
