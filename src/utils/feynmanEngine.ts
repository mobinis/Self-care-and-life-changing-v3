import type { AppState, FeynmanReviewChoice, LearnedItem, LearnItem, RecallAttempt } from '../types';
import { DateUtils } from './dateUtils';
import { isLearnedItemDue } from './spacedRepetitionEngine';

export type FeynmanPromptModeId =
  | 'definition'
  | 'explain_simply'
  | 'why'
  | 'how'
  | 'example'
  | 'non_example'
  | 'compare'
  | 'cause_effect'
  | 'misconception'
  | 'apply'
  | 'predict_change'
  | 'correct_error'
  | 'evidence'
  | 'teach_back'
  | 'one_minute'
  | 'free_recall'
  | 'short_answer'
  | 'transfer';

export interface FeynmanPromptMode {
  id: FeynmanPromptModeId;
  label: string;
  shortLabel: string;
  isRecommended: boolean;
  promptTemplate: (topic: string) => string;
  hint: string;
}

export const FEYNMAN_PROMPT_MODES: FeynmanPromptMode[] = [
  // Recommended 6 shown initially
  {
    id: 'definition',
    label: 'Definition: What is it?',
    shortLabel: 'Definition',
    isRecommended: true,
    promptTemplate: topic => `In 1–2 plain sentences, what is "${topic}"?`,
    hint: 'Name the core idea first without textbook jargon.',
  },
  {
    id: 'explain_simply',
    label: 'Explain simply',
    shortLabel: 'Explain simply',
    isRecommended: true,
    promptTemplate: topic => `Explain "${topic}" so a curious 12-year-old could grasp it in ~30 seconds.`,
    hint: 'Replace technical terms with everyday language or an analogy.',
  },
  {
    id: 'why',
    label: 'Why does it matter or work?',
    shortLabel: 'Why',
    isRecommended: true,
    promptTemplate: topic => `Why does "${topic}" matter, or why does this principle hold true?`,
    hint: 'Focus on purpose or underlying principle, not just surface facts.',
  },
  {
    id: 'how',
    label: 'How does it work?',
    shortLabel: 'How',
    isRecommended: true,
    promptTemplate: topic => `Walk through the mechanism: how does "${topic}" actually work step by step?`,
    hint: 'Trace step A -> step B -> outcome.',
  },
  {
    id: 'example',
    label: 'Give an example',
    shortLabel: 'Example',
    isRecommended: true,
    promptTemplate: topic => `Give one concrete real-world example of "${topic}" in action.`,
    hint: 'Specifics expose whether an idea is clear or vague.',
  },
  {
    id: 'non_example',
    label: 'Give a non-example',
    shortLabel: 'Non-example',
    isRecommended: true,
    promptTemplate: topic => `What looks similar to "${topic}" on the surface, but is actually NOT it?`,
    hint: 'Defining boundaries sharpens retention.',
  },
  // Full set behind "More modes"
  {
    id: 'compare',
    label: 'Compare with a related concept',
    shortLabel: 'Compare',
    isRecommended: false,
    promptTemplate: topic => `How does "${topic}" differ from the closest related concept you know?`,
    hint: 'State both one similarity and the decisive distinction.',
  },
  {
    id: 'cause_effect',
    label: 'Explain cause and effect',
    shortLabel: 'Cause & effect',
    isRecommended: false,
    promptTemplate: topic => `What triggers "${topic}", and what downstream effect follows?`,
    hint: 'Keep cause before result.',
  },
  {
    id: 'misconception',
    label: 'Identify a misconception',
    shortLabel: 'Misconception',
    isRecommended: false,
    promptTemplate: topic => `What is the most common mistake or misconception people have about "${topic}"?`,
    hint: 'Contrast the mistaken assumption with what actually happens.',
  },
  {
    id: 'apply',
    label: 'Apply to a new situation',
    shortLabel: 'Apply',
    isRecommended: false,
    promptTemplate: topic => `How would you apply "${topic}" to solve a problem today?`,
    hint: 'Name the situation and the exact decision it changes.',
  },
  {
    id: 'predict_change',
    label: 'Predict what changes when a condition changes',
    shortLabel: 'Predict change',
    isRecommended: false,
    promptTemplate: topic => `For "${topic}", what happens if the key condition doubles or disappears?`,
    hint: 'Test edge cases to check mechanism understanding.',
  },
  {
    id: 'correct_error',
    label: 'Correct an incorrect explanation',
    shortLabel: 'Correct error',
    isRecommended: false,
    promptTemplate: topic => `Spot and fix a flawed explanation of "${topic}": "It works automatically regardless of context."`,
    hint: 'Point out what fails and state the missing condition.',
  },
  {
    id: 'evidence',
    label: 'State the evidence or reason',
    shortLabel: 'Evidence',
    isRecommended: false,
    promptTemplate: topic => `What observation, logic, or evidence supports "${topic}"?`,
    hint: 'Separate belief from supporting reason.',
  },
  {
    id: 'teach_back',
    label: 'Teach it back without notes',
    shortLabel: 'Teach-back',
    isRecommended: false,
    promptTemplate: topic => `Close any notes and teach "${topic}" from memory in 3–4 short lines.`,
    hint: 'Notice where your wording hesitates—that is the gap.',
  },
  {
    id: 'one_minute',
    label: 'One-minute recall',
    shortLabel: '1-min recall',
    isRecommended: false,
    promptTemplate: topic => `In 60 seconds, jot the key points you remember about "${topic}".`,
    hint: 'Speed retrieval without editing yourself first.',
  },
  {
    id: 'free_recall',
    label: 'Free recall',
    shortLabel: 'Free recall',
    isRecommended: false,
    promptTemplate: topic => `Write or outline everything you recall about "${topic}" without cues.`,
    hint: 'Then compare with your saved reference.',
  },
  {
    id: 'short_answer',
    label: 'Short-answer question',
    shortLabel: 'Short answer',
    isRecommended: false,
    promptTemplate: topic => `What single condition must hold for "${topic}" to work effectively?`,
    hint: 'One crisp sentence is enough.',
  },
  {
    id: 'transfer',
    label: 'Transfer question',
    shortLabel: 'Transfer',
    isRecommended: false,
    promptTemplate: topic => `Where else outside its original context does "${topic}" show up?`,
    hint: 'Bridge to another domain or habit.',
  },
];

export const RECOMMENDED_FEYNMAN_MODES = FEYNMAN_PROMPT_MODES.filter(m => m.isRecommended);
export const MORE_FEYNMAN_MODES = FEYNMAN_PROMPT_MODES.filter(m => !m.isRecommended);

export function getFeynmanPromptMode(modeId: FeynmanPromptModeId): FeynmanPromptMode {
  return FEYNMAN_PROMPT_MODES.find(m => m.id === modeId) || FEYNMAN_PROMPT_MODES[0];
}

export function buildFeynmanPromptText(modeId: FeynmanPromptModeId, topicTitle: string): string {
  const mode = getFeynmanPromptMode(modeId);
  return mode.promptTemplate(topicTitle || 'this topic');
}

export interface FeynmanFeedbackResult {
  hasReference: boolean;
  referenceBanner: string;
  referenceText: string | null;
  specificMove: string;
  confidenceNotice: string | null;
}

/**
 * Generates honest, specific structural feedback without fake percentages or authoritative AI claims.
 * When no trusted reference answer is saved, labels output clearly as a reflection prompt.
 */
export function evaluateFeynmanAttempt(input: {
  modeId: FeynmanPromptModeId;
  topicTitle: string;
  answer: string;
  referenceAnswer?: string | null;
  confidence?: 1 | 2 | 3 | 4 | 5;
}): FeynmanFeedbackResult {
  const cleanAnswer = (input.answer || '').trim();
  const cleanRef = (input.referenceAnswer || '').trim();
  const hasReference = cleanRef.length > 0;

  const lower = cleanAnswer.toLowerCase();
  const hasCausal = /\b(because|since|causes|leads to|results in|so that|therefore|when)\b/.test(lower);
  const hasExampleCue = /\b(for example|e\.g\.|like when|such as|instance)\b/.test(lower);
  const hasContrast = /\b(unlike|not |instead of|whereas|rather than|but )\b/.test(lower);
  const wordCount = cleanAnswer ? cleanAnswer.split(/\s+/).length : 0;

  let specificMove = '';
  if (wordCount === 0) {
    specificMove = 'Even two rough words before revealing helps retrieval. Try jotting a quick phrase next round.';
  } else if (input.modeId === 'definition' && !hasCausal) {
    specificMove = 'You gave a definition; consider adding how it works (mechanism) or why it matters.';
  } else if (input.modeId === 'example' && !hasContrast) {
    specificMove = 'Your example gives concrete context; adding a quick non-example clarifies the boundary.';
  } else if (input.modeId === 'non_example' && !hasContrast) {
    specificMove = 'State clearly how your non-example differs from the target concept (X vs Y).';
  } else if ((input.modeId === 'how' || input.modeId === 'cause_effect') && !hasCausal) {
    specificMove = 'Explain the cause or trigger before the result to test the chain step by step.';
  } else if (input.modeId === 'explain_simply' && wordCount < 6) {
    specificMove = 'Try expanding your simple explanation with one concrete everyday example.';
  } else if (!hasExampleCue && wordCount < 18) {
    specificMove = 'Good concise start—adding one specific example or boundary condition locks it in.';
  } else {
    specificMove = hasReference
      ? 'Compare your explanation line-by-line with the saved reference and note any missing condition.'
      : 'Check which step still felt fuzzy when wording it aloud, and jot that gap below.';
  }

  let confidenceNotice: string | null = null;
  if (typeof input.confidence === 'number') {
    if (input.confidence >= 4 && wordCount < 8) {
      confidenceNotice = `Confidence was ${input.confidence}/5, while your written answer is very brief — double-check if a central condition was skipped.`;
    } else if (input.confidence <= 2 && wordCount >= 10) {
      confidenceNotice = `Confidence was ${input.confidence}/5, yet you retrieved a solid draft. Notice what you already knew without hints.`;
    }
  }

  return {
    hasReference,
    referenceBanner: hasReference
      ? 'Saved reference explanation (compare with your own words)'
      : 'Reflection prompt (no reference saved) — self-check what felt unclear or incomplete',
    referenceText: hasReference ? cleanRef : null,
    specificMove,
    confidenceNotice,
  };
}

export interface SimpleReviewScheduleResult {
  choice: FeynmanReviewChoice;
  label: string;
  intervalDays: number;
  nextReviewDate: string;
}

export const SIMPLE_REVIEW_OPTIONS: Array<{
  choice: FeynmanReviewChoice;
  label: string;
  intervalDays: number;
  sublabel: string;
}> = [
  { choice: 'soon', label: 'Soon', intervalDays: 1, sublabel: '1 day (still fuzzy)' },
  { choice: 'tomorrow', label: 'Tomorrow', intervalDays: 1, sublabel: 'Next local day' },
  { choice: 'few_days', label: 'In a few days', intervalDays: 3, sublabel: '~3 days' },
  { choice: 'next_week', label: 'Next week', intervalDays: 7, sublabel: '7 days' },
  { choice: 'later', label: 'Later', intervalDays: 14, sublabel: '14+ days' },
];

export function computeSimpleNextReviewDate(
  choice: FeynmanReviewChoice,
  fromDateStr: string = DateUtils.todayStr()
): SimpleReviewScheduleResult {
  const opt = SIMPLE_REVIEW_OPTIONS.find(o => o.choice === choice) || SIMPLE_REVIEW_OPTIONS[1];
  return {
    choice: opt.choice,
    label: opt.label,
    intervalDays: opt.intervalDays,
    nextReviewDate: DateUtils.addDays(fromDateStr, opt.intervalDays),
  };
}

export type RecallTopicStatus =
  | 'newly_captured'
  | 'needs_review'
  | 'due'
  | 'learning'
  | 'recalled'
  | 'completed';

export type RecallStatusFilter = 'all' | RecallTopicStatus;

export interface RecallStatusMeta {
  status: RecallTopicStatus;
  label: string;
  shortLabel: string;
  hint: string;
}

export const RECALL_STATUS_META: Record<RecallTopicStatus, RecallStatusMeta> = {
  newly_captured: {
    status: 'newly_captured',
    label: 'Newly captured',
    shortLabel: 'New',
    hint: 'Captured and ready for your first plain-words explanation.',
  },
  needs_review: {
    status: 'needs_review',
    label: 'Needs review',
    shortLabel: 'Needs review',
    hint: 'Flagged as fuzzy, difficult, or overdue — do a brief fresh recall.',
  },
  due: {
    status: 'due',
    label: 'Due for recall',
    shortLabel: 'Due',
    hint: 'Scheduled for recall today based on your last spacing choice.',
  },
  learning: {
    status: 'learning',
    label: 'Learning',
    shortLabel: 'Learning',
    hint: 'Early practice underway; next check comes up shortly.',
  },
  recalled: {
    status: 'recalled',
    label: 'Recalled successfully',
    shortLabel: 'Recalled',
    hint: 'Explained cleanly with a wider spacing interval ahead.',
  },
  completed: {
    status: 'completed',
    label: 'Mastered / Completed',
    shortLabel: 'Mastered',
    hint: 'Sustained across multiple intervals; soft-archiving without mastery is deferred.',
  },
};

export type RecallCaptureCategoryId =
  | 'concept'
  | 'bias'
  | 'communication'
  | 'selfhelp'
  | 'reading'
  | 'video';

export interface RecallCaptureCategoryOption {
  id: RecallCaptureCategoryId;
  label: string;
  pillarId: string;
  category: string;
  sourceType: NonNullable<LearnedItem['sourceType']>;
  emoji: string;
}

export const RECALL_CAPTURE_CATEGORIES: RecallCaptureCategoryOption[] = [
  {
    id: 'concept',
    label: 'Concept / Idea',
    pillarId: 'learn',
    category: 'Concept',
    sourceType: 'experience',
    emoji: '💡',
  },
  {
    id: 'bias',
    label: 'Cognitive Bias',
    pillarId: 'mind',
    category: 'Cognitive Bias',
    sourceType: 'other',
    emoji: '🧭',
  },
  {
    id: 'communication',
    label: 'Communication',
    pillarId: 'faith',
    category: 'Communication',
    sourceType: 'experience',
    emoji: '🗣️',
  },
  {
    id: 'selfhelp',
    label: 'Habits & Craft',
    pillarId: 'build',
    category: 'Habits & Craft',
    sourceType: 'experience',
    emoji: '⚙️',
  },
  {
    id: 'reading',
    label: 'Book / Article',
    pillarId: 'learn',
    category: 'Reading Note',
    sourceType: 'book',
    emoji: '📖',
  },
  {
    id: 'video',
    label: 'Video / Talk',
    pillarId: 'learn',
    category: 'Video Note',
    sourceType: 'video',
    emoji: '🎬',
  },
];

export type RecallCategoryFilter =
  | 'all'
  | 'concept'
  | 'bias'
  | 'communication'
  | 'selfhelp'
  | 'reading'
  | 'other';

export const RECALL_FILTER_CATEGORIES: Array<{ id: RecallCategoryFilter; label: string }> = [
  { id: 'all', label: 'All types' },
  { id: 'concept', label: 'Concepts' },
  { id: 'bias', label: 'Biases' },
  { id: 'communication', label: 'Communication' },
  { id: 'selfhelp', label: 'Habits & Craft' },
  { id: 'reading', label: 'Books & Videos' },
  { id: 'other', label: 'Other' },
];

export interface FeynmanDeckTopic {
  id: string;
  title: string;
  source: 'learnedItems' | 'learnStack' | 'custom';
  category: string;
  emoji: string;
  referenceAnswer: string | null;
  practicalNote?: string;
  customPrompt?: string;
  existingExplanation?: string | null;
  nextReviewDate: string | null;
  isDue: boolean;
  attemptCount: number;
  lastAttemptAt?: string;
  // Optional Batch 3 lifecycle & presentation metadata (non-persisted derived fields)
  status?: RecallTopicStatus;
  statusReason?: string;
  categoryKey?: RecallCategoryFilter;
  categoryLabel?: string;
  sourceType?: LearnedItem['sourceType'];
  sourceTypeLabel?: string;
  pillarId?: string;
  lastDifficulty?: 'easy' | 'okay' | 'hard';
  lastReviewChoice?: FeynmanReviewChoice;
  masteryLabel?: string;
  repetitions?: number;
}

export function normalizeRecallCategoryInfo(
  rawCategory?: string,
  sourceType?: LearnedItem['sourceType'],
  source?: FeynmanDeckTopic['source']
): { categoryKey: RecallCategoryFilter; categoryLabel: string; sourceTypeLabel: string } {
  const lower = (rawCategory || '').toLowerCase().trim();
  const sourceTypeLabel =
    source === 'learnStack'
      ? 'Mental model'
      : sourceType === 'book'
      ? 'Book note'
      : sourceType === 'video'
      ? 'Video note'
      : sourceType === 'article'
      ? 'Article note'
      : sourceType === 'experience'
      ? 'Experience'
      : source === 'custom'
      ? 'Quick topic'
      : 'Note';

  if (lower === 'bias' || lower.includes('bias')) {
    return { categoryKey: 'bias', categoryLabel: 'Cognitive Bias', sourceTypeLabel };
  }
  if (lower === 'communication' || lower.includes('communicat')) {
    return { categoryKey: 'communication', categoryLabel: 'Communication', sourceTypeLabel };
  }
  if (lower === 'selfhelp' || lower.includes('habit') || lower.includes('stoic') || lower.includes('craft')) {
    return { categoryKey: 'selfhelp', categoryLabel: 'Habits & Craft', sourceTypeLabel };
  }
  if (sourceType === 'book' || sourceType === 'video' || sourceType === 'article' || lower.includes('reading') || lower.includes('video')) {
    return { categoryKey: 'reading', categoryLabel: rawCategory?.trim() || 'Reading / Media', sourceTypeLabel };
  }
  if (lower === 'islamic' || lower === 'affirmation') {
    return {
      categoryKey: 'other',
      categoryLabel: lower === 'islamic' ? 'Spiritual Peace' : 'Affirmations',
      sourceTypeLabel,
    };
  }
  if (!lower || lower === 'general' || lower === 'concept' || lower === 'wisdom' || lower === 'quick_topic' || lower === 'custom') {
    return {
      categoryKey: 'concept',
      categoryLabel: rawCategory && lower !== 'general' && lower !== 'quick_topic' ? rawCategory : 'Concept',
      sourceTypeLabel,
    };
  }
  return { categoryKey: 'other', categoryLabel: rawCategory!.trim(), sourceTypeLabel };
}

export function classifyRecallTopicStatus(input: {
  source: 'learnedItems' | 'learnStack' | 'custom';
  isDue: boolean;
  nextReviewDate: string | null;
  localDateStr: string;
  attemptCount: number;
  lastAttempt?: RecallAttempt;
  learnedItem?: Pick<LearnedItem, 'repetitions' | 'intervalDays' | 'masteryLevel' | 'lastReviewedAt' | 'lastReviewedDate' | 'reviewCount'>;
  learnItem?: Pick<LearnItem, 'teachBackCount' | 'reviewCount' | 'lastReviewed' | 'lastTeachBackDate' | 'masteryRating'>;
}): { status: RecallTopicStatus; reason: string } {
  const {
    source,
    isDue,
    nextReviewDate,
    localDateStr,
    attemptCount,
    lastAttempt,
    learnedItem,
    learnItem,
  } = input;

  const hasPriorPractice =
    attemptCount > 0 ||
    (source === 'learnedItems' &&
      Boolean(
        learnedItem &&
          ((learnedItem.repetitions || 0) > 0 ||
            (learnedItem.reviewCount || 0) > 0 ||
            learnedItem.lastReviewedAt ||
            learnedItem.lastReviewedDate)
      )) ||
    (source === 'learnStack' &&
      Boolean(
        learnItem &&
          ((learnItem.teachBackCount || 0) > 0 ||
            (learnItem.reviewCount || 0) > 0 ||
            learnItem.lastReviewed ||
            learnItem.lastTeachBackDate)
      ));

  if (!hasPriorPractice) {
    return {
      status: 'newly_captured',
      reason: 'Captured recently — no recall explanation logged yet.',
    };
  }

  const isCompletedMastered =
    !isDue &&
    ((source === 'learnedItems' &&
      Boolean(
        learnedItem &&
          (learnedItem.masteryLevel === 'mastered' ||
            (learnedItem.repetitions || 0) >= 6 ||
            (learnedItem.intervalDays || 0) >= 60)
      )) ||
      (source === 'learnStack' &&
        Boolean(learnItem && learnItem.masteryRating === 3 && (learnItem.teachBackCount || 0) >= 2)));

  if (isCompletedMastered) {
    return {
      status: 'completed',
      reason: nextReviewDate
        ? `Mastered across intervals (next check ${nextReviewDate}).`
        : 'Marked as mastered.',
    };
  }

  const flaggedFuzzy =
    lastAttempt?.difficulty === 'hard' ||
    lastAttempt?.nextReviewChoice === 'soon' ||
    (source === 'learnStack' && learnItem?.masteryRating === 1);

  const isOverdue = Boolean(isDue && nextReviewDate && nextReviewDate < localDateStr);

  if (flaggedFuzzy || isOverdue) {
    return {
      status: 'needs_review',
      reason: isOverdue
        ? `Overdue since ${nextReviewDate} — refresh in plain words.`
        : 'Flagged as fuzzy or difficult on last recall.',
    };
  }

  if (isDue) {
    return {
      status: 'due',
      reason: nextReviewDate
        ? `Due for recall (${nextReviewDate}).`
        : 'Ready for recall today.',
    };
  }

  const hasWiderIntervalOrStrongPass =
    (source === 'learnedItems' &&
      Boolean(
        learnedItem &&
          ((learnedItem.intervalDays || 0) >= 3 ||
            (learnedItem.repetitions || 0) >= 2 ||
            learnedItem.masteryLevel === 'retained' ||
            learnedItem.masteryLevel === 'deep')
      )) ||
    (source === 'learnStack' && Boolean(learnItem && (learnItem.masteryRating || 0) >= 2)) ||
    lastAttempt?.difficulty === 'easy' ||
    lastAttempt?.nextReviewChoice === 'few_days' ||
    lastAttempt?.nextReviewChoice === 'next_week' ||
    lastAttempt?.nextReviewChoice === 'later';

  if (hasWiderIntervalOrStrongPass) {
    return {
      status: 'recalled',
      reason: nextReviewDate
        ? `Recalled clearly · next check ${nextReviewDate}.`
        : 'Recalled cleanly.',
    };
  }

  return {
    status: 'learning',
    reason: nextReviewDate
      ? `In early practice · next check ${nextReviewDate}.`
      : 'In early practice.',
  };
}

const STATUS_PRIORITY: Record<RecallTopicStatus, number> = {
  needs_review: 0,
  due: 1,
  newly_captured: 2,
  learning: 3,
  recalled: 4,
  completed: 5,
};

/**
 * Pure deterministic builder uniting canonical learnedItems and learnStack into a single Feynman recall deck.
 * Prioritizes needs_review -> due -> newly_captured -> upcoming; never mutates AppState or touches reminders/alarms.
 */
export function buildFeynmanTopicDeck(
  state: Pick<AppState, 'learnedItems' | 'learnStack' | 'recallAttempts'>,
  localDateStr: string = DateUtils.todayStr()
): FeynmanDeckTopic[] {
  const attempts = state.recallAttempts || [];
  const attemptMeta = new Map<string, { count: number; lastAt?: string; lastAttempt?: RecallAttempt }>();

  for (const att of attempts) {
    const prev = attemptMeta.get(att.topicId);
    if (!prev) {
      attemptMeta.set(att.topicId, { count: 1, lastAt: att.createdAt, lastAttempt: att });
    } else {
      prev.count += 1;
      if ((att.createdAt || '') >= (prev.lastAt || '')) {
        prev.lastAt = att.createdAt;
        prev.lastAttempt = att;
      }
    }
  }

  const topics: FeynmanDeckTopic[] = [];

  for (const item of state.learnedItems || []) {
    const meta = attemptMeta.get(item.id);
    const reference = (item.recallAnswer || item.keyTakeaway || item.takeaway || '').trim();
    const isDue = isLearnedItemDue(item, localDateStr);
    const attemptCount = meta?.count || 0;
    const { status, reason } = classifyRecallTopicStatus({
      source: 'learnedItems',
      isDue,
      nextReviewDate: item.nextReviewDate || null,
      localDateStr,
      attemptCount,
      lastAttempt: meta?.lastAttempt,
      learnedItem: item,
    });
    const normCat = normalizeRecallCategoryInfo(item.domain || item.category || item.pillarId, item.sourceType, 'learnedItems');

    topics.push({
      id: item.id,
      title: item.title,
      source: 'learnedItems',
      category: item.domain || item.category || item.pillarId || 'Wisdom',
      emoji: item.emoji || '💎',
      referenceAnswer: reference.length > 0 ? reference : null,
      practicalNote: item.sourceTitle ? `Source: ${item.sourceTitle}` : undefined,
      customPrompt: item.recallPrompt?.trim() || undefined,
      existingExplanation: meta?.lastAttempt?.answer || null,
      nextReviewDate: item.nextReviewDate || null,
      isDue,
      attemptCount,
      lastAttemptAt: meta?.lastAt,
      status,
      statusReason: reason,
      categoryKey: normCat.categoryKey,
      categoryLabel: normCat.categoryLabel,
      sourceType: item.sourceType,
      sourceTypeLabel: normCat.sourceTypeLabel,
      pillarId: item.pillarId,
      lastDifficulty: meta?.lastAttempt?.difficulty,
      lastReviewChoice: meta?.lastAttempt?.nextReviewChoice,
      masteryLabel: RECALL_STATUS_META[status].shortLabel,
      repetitions: item.repetitions || 0,
    });
  }

  for (const item of state.learnStack || []) {
    const meta = attemptMeta.get(item.id);
    const reference = (item.summary || '').trim();
    const isDue = !item.nextReviewDue || item.nextReviewDue <= localDateStr;
    const attemptCount = meta?.count || 0;
    const { status, reason } = classifyRecallTopicStatus({
      source: 'learnStack',
      isDue,
      nextReviewDate: item.nextReviewDue || null,
      localDateStr,
      attemptCount,
      lastAttempt: meta?.lastAttempt,
      learnItem: item,
    });
    const normCat = normalizeRecallCategoryInfo(item.category, undefined, 'learnStack');

    topics.push({
      id: item.id,
      title: item.title,
      source: 'learnStack',
      category: item.category || 'concept',
      emoji: '🧠',
      referenceAnswer: reference.length > 0 ? reference : null,
      practicalNote: item.whyNote?.trim() || undefined,
      customPrompt: undefined,
      existingExplanation: item.userExplanation || item.teachBackNote || null,
      nextReviewDate: item.nextReviewDue || null,
      isDue,
      attemptCount,
      lastAttemptAt: meta?.lastAt,
      status,
      statusReason: reason,
      categoryKey: normCat.categoryKey,
      categoryLabel: normCat.categoryLabel,
      sourceTypeLabel: normCat.sourceTypeLabel,
      lastDifficulty: meta?.lastAttempt?.difficulty,
      lastReviewChoice: meta?.lastAttempt?.nextReviewChoice,
      masteryLabel: RECALL_STATUS_META[status].shortLabel,
      repetitions: item.teachBackCount || 0,
    });
  }

  return topics.sort((a, b) => {
    if (a.isDue !== b.isDue) return a.isDue ? -1 : 1;
    const pa = STATUS_PRIORITY[a.status || 'due'];
    const pb = STATUS_PRIORITY[b.status || 'due'];
    if (pa !== pb) return pa - pb;
    if (a.attemptCount === 0 && b.attemptCount > 0) return -1;
    if (b.attemptCount === 0 && a.attemptCount > 0) return 1;
    return 0;
  });
}

export function getRecallStatusCounts(
  topics: FeynmanDeckTopic[]
): Record<RecallStatusFilter, number> {
  const counts: Record<RecallStatusFilter, number> = {
    all: topics.length,
    newly_captured: 0,
    needs_review: 0,
    due: 0,
    learning: 0,
    recalled: 0,
    completed: 0,
  };

  for (const topic of topics) {
    const status = topic.status || (topic.isDue ? 'due' : 'recalled');
    counts[status] += 1;
  }

  return counts;
}

export function filterFeynmanDeck(
  topics: FeynmanDeckTopic[],
  options: {
    statusFilter?: RecallStatusFilter;
    categoryFilter?: RecallCategoryFilter;
    searchQuery?: string;
  }
): FeynmanDeckTopic[] {
  const statusFilter = options.statusFilter || 'all';
  const categoryFilter = options.categoryFilter || 'all';
  const query = (options.searchQuery || '').trim().toLowerCase();

  return topics.filter(topic => {
    const topicStatus = topic.status || (topic.isDue ? 'due' : 'recalled');
    if (statusFilter !== 'all' && topicStatus !== statusFilter) return false;
    if (categoryFilter !== 'all') {
      const key = topic.categoryKey || normalizeRecallCategoryInfo(topic.category, topic.sourceType, topic.source).categoryKey;
      if (key !== categoryFilter) return false;
    }
    if (query) {
      const hay = `${topic.title} ${topic.categoryLabel || topic.category} ${topic.referenceAnswer || ''}`.toLowerCase();
      if (!hay.includes(query)) return false;
    }
    return true;
  });
}

export function getLowEnergyRecallDeck(
  topics: FeynmanDeckTopic[],
  maxItems: number = 3
): FeynmanDeckTopic[] {
  if (topics.length === 0) return [];
  const urgent = topics.filter(t => {
    const s = t.status || (t.isDue ? 'due' : 'recalled');
    return s === 'needs_review' || s === 'due' || s === 'newly_captured';
  });
  const pool = urgent.length > 0 ? urgent : topics.filter(t => t.status !== 'completed');
  const source = pool.length > 0 ? pool : topics;
  return source.slice(0, Math.max(1, maxItems));
}

export interface RecallNextActionGuidance {
  actionLabel: string;
  reviewStatusLabel: string;
  reason: string;
  isUrgent: boolean;
}

export function getRecallNextActionGuidance(
  topic: FeynmanDeckTopic,
  todayStr: string = DateUtils.todayStr()
): RecallNextActionGuidance {
  const status = topic.status || (topic.isDue ? 'due' : 'recalled');
  switch (status) {
    case 'newly_captured':
      return {
        actionLabel: 'Explain in 2–3 plain sentences from memory',
        reviewStatusLabel: 'Newly captured · Never recalled yet',
        reason: 'Your first teach-back sets the baseline without needing long notes.',
        isUrgent: true,
      };
    case 'needs_review':
      return {
        actionLabel: 'Do a brief fresh recall and spot what felt fuzzy',
        reviewStatusLabel:
          topic.nextReviewDate && topic.nextReviewDate < todayStr
            ? `Needs review · Overdue since ${topic.nextReviewDate}`
            : 'Needs review · Flagged hard / soon',
        reason: 'Short retrieval now strengthens the weak link before widening spacing.',
        isUrgent: true,
      };
    case 'due':
      return {
        actionLabel: 'Teach back in your own words before revealing',
        reviewStatusLabel: topic.nextReviewDate
          ? `Due today (${topic.nextReviewDate})`
          : 'Due for recall',
        reason: 'Rate confidence 1–5 first, then compare against your saved note.',
        isUrgent: true,
      };
    case 'learning':
      return {
        actionLabel: 'Early practice active — jump to a due topic or practice early',
        reviewStatusLabel: topic.nextReviewDate
          ? `Learning · Next check ${topic.nextReviewDate}`
          : 'Learning',
        reason: 'Scheduled shortly to confirm retention.',
        isUrgent: false,
      };
    case 'completed':
      return {
        actionLabel: 'Mastered — keep as reference or refresh anytime',
        reviewStatusLabel: topic.nextReviewDate
          ? `Mastered · Long interval (${topic.nextReviewDate})`
          : 'Mastered',
        reason: 'Held across multiple reviews; revisit only if needed.',
        isUrgent: false,
      };
    case 'recalled':
    default:
      return {
        actionLabel: 'Recalled — move to next due topic or refine with an example',
        reviewStatusLabel: topic.nextReviewDate
          ? `Recalled · Next check ${topic.nextReviewDate}`
          : 'Recalled',
        reason: 'Spacing window is active; no urgent review needed today.',
        isUrgent: false,
      };
  }
}

export function validateQuickCaptureInput(input: {
  title: string;
  referenceAnswer?: string;
  promptQuestion?: string;
}): { valid: boolean; error: string | null } {
  const cleanTitle = (input.title || '').trim();
  if (!cleanTitle) {
    return { valid: false, error: 'Enter a short concept title to capture.' };
  }
  if (cleanTitle.length > 140) {
    return { valid: false, error: 'Keep the concept title under 140 characters.' };
  }
  return { valid: true, error: null };
}

export function buildQuickCaptureLearnedPayload(
  input: {
    id?: string;
    title: string;
    categoryId: RecallCaptureCategoryId;
    referenceAnswer?: string;
    promptQuestion?: string;
  },
  todayStr: string = DateUtils.todayStr()
): Partial<LearnedItem> & { id: string; title: string; takeaway: string } {
  const cat =
    RECALL_CAPTURE_CATEGORIES.find(c => c.id === input.categoryId) || RECALL_CAPTURE_CATEGORIES[0];
  const cleanTitle = input.title.trim();
  const cleanRef = (input.referenceAnswer || '').trim();
  const cleanPrompt = (input.promptQuestion || '').trim();
  const id = input.id || `learn_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`;

  return {
    id,
    title: cleanTitle,
    pillarId: cat.pillarId,
    category: cat.category,
    domain: cat.category,
    sourceType: cat.sourceType,
    emoji: cat.emoji,
    takeaway: cleanRef,
    keyTakeaway: cleanRef || undefined,
    recallAnswer: cleanRef,
    recallPrompt: cleanPrompt,
    tags: [],
    repetitions: 0,
    easeFactor: 2.5,
    intervalDays: 1,
    nextReviewDate: todayStr,
    masteryLevel: 'seedling',
    isFavorite: false,
  };
}

export function applyLearnStackTopicEdit(
  learnStack: LearnItem[] = [],
  topicId: string,
  updates: {
    title: string;
    category?: LearnItem['category'];
    summary?: string;
    whyNote?: string;
  }
): LearnItem[] {
  const cleanTitle = updates.title.trim();
  return learnStack.map(item => {
    if (item.id !== topicId) return item;
    return {
      ...item,
      title: cleanTitle || item.title,
      category: updates.category ?? item.category,
      summary: updates.summary !== undefined ? updates.summary.trim() : item.summary,
      whyNote: updates.whyNote !== undefined ? updates.whyNote.trim() : item.whyNote,
    };
  });
}

export function buildMasteredLearnedItemUpdates(
  todayStr: string = DateUtils.todayStr(),
  currentRepetitions: number = 0
): Partial<LearnedItem> {
  return {
    masteryLevel: 'mastered',
    repetitions: Math.max(currentRepetitions, 6),
    intervalDays: 60,
    nextReviewDate: DateUtils.addDays(todayStr, 60),
    lastReviewedDate: todayStr,
    lastReviewedAt: Date.now(),
  };
}

export function computeUpdatedLearnStackFromRecall(
  item: LearnItem,
  input: {
    answer?: string;
    missingPieceNote?: string;
    difficulty?: 'easy' | 'okay' | 'hard';
    nextReviewChoice?: FeynmanReviewChoice;
    nextReviewAt?: string;
  },
  todayStr: string = DateUtils.todayStr()
): LearnItem {
  const derivedMastery =
    input.difficulty === 'hard' || input.nextReviewChoice === 'soon'
      ? 1
      : input.difficulty === 'easy' &&
        (input.nextReviewChoice === 'next_week' || input.nextReviewChoice === 'later')
      ? 3
      : input.difficulty === 'easy' || input.difficulty === 'okay'
      ? 2
      : item.masteryRating;

  return {
    ...item,
    userExplanation: input.answer?.trim() ? input.answer.trim() : item.userExplanation,
    teachBackNote: input.missingPieceNote?.trim()
      ? input.missingPieceNote.trim()
      : item.teachBackNote,
    masteryRating: derivedMastery,
    teachBackCount: (item.teachBackCount || 0) + 1,
    lastTeachBackDate: todayStr,
    nextReviewDue: input.nextReviewAt || item.nextReviewDue,
  };
}

export function computeUpdatedLearnedItemFromRecall(
  item: LearnedItem,
  input: {
    difficulty?: 'easy' | 'okay' | 'hard';
    nextReviewChoice?: FeynmanReviewChoice;
    nextReviewAt?: string;
    intervalDays?: number;
  },
  todayStr: string = DateUtils.todayStr()
): LearnedItem {
  const isLapse = input.difficulty === 'hard' || input.nextReviewChoice === 'soon';
  const nextReps = isLapse
    ? Math.max(0, (item.repetitions || 0) - 1)
    : (item.repetitions || 0) + 1;
  const nextInterval = input.intervalDays ?? item.intervalDays ?? 1;

  let nextMastery: LearnedItem['masteryLevel'] = 'seedling';
  if (nextReps >= 6 || nextInterval >= 60) {
    nextMastery = 'mastered';
  } else if (nextReps >= 4 || nextInterval >= 21) {
    nextMastery = 'deep';
  } else if (nextReps >= 2 || nextInterval >= 6) {
    nextMastery = 'retained';
  } else if (nextReps >= 1) {
    nextMastery = 'familiar';
  }

  return {
    ...item,
    nextReviewDate: input.nextReviewAt || item.nextReviewDate,
    intervalDays: nextInterval,
    repetitions: nextReps,
    masteryLevel: nextMastery,
    reviewCount: (item.reviewCount ?? item.repetitions ?? 0) + 1,
    lastReviewedAt: Date.now(),
    lastReviewedDate: todayStr,
    updatedAt: Date.now(),
  };
}

export function suggestNextRecallStartTime(nowDate: Date = new Date()): string {
  const totalMinutes = nowDate.getHours() * 60 + nowDate.getMinutes();
  const rounded = Math.ceil((totalMinutes + 5) / 15) * 15;
  const clamped = Math.min(rounded, 22 * 60);
  const hh = String(Math.floor(clamped / 60)).padStart(2, '0');
  const mm = String(clamped % 60).padStart(2, '0');
  return `${hh}:${mm}`;
}

export function buildCustomFeynmanTopic(
  title: string,
  referenceAnswer?: string,
  id?: string
): FeynmanDeckTopic {
  const cleanTitle = title.trim() || 'Untitled topic';
  const cleanRef = (referenceAnswer || '').trim();
  const slug = cleanTitle.toLowerCase().replace(/[^a-z0-9]+/g, '_').replace(/^_|_$/g, '').slice(0, 24) || 'topic';
  return {
    id: id || `custom_${slug}_${Date.now()}`,
    title: cleanTitle,
    source: 'custom',
    category: 'quick_topic',
    emoji: '📝',
    referenceAnswer: cleanRef.length > 0 ? cleanRef : null,
    nextReviewDate: null,
    isDue: true,
    attemptCount: 0,
    status: 'newly_captured',
    categoryKey: 'concept',
    categoryLabel: 'Concept',
    sourceTypeLabel: 'Quick topic',
  };
}

export function selectRecentRecallAttempts(
  attempts: RecallAttempt[] | undefined,
  limit: number = 5
): RecallAttempt[] {
  if (!attempts || attempts.length === 0) return [];
  return [...attempts]
    .sort((a, b) => (b.createdAt || '').localeCompare(a.createdAt || ''))
    .slice(0, limit);
}

/**
 * Interleaves topics across distinct categories within each due/non-due tier
 * (Rohrer & Taylor, 2007; Kornell & Bjork, 2008) to strengthen discrimination and transfer.
 */
export function interleaveTopicDeck(topics: FeynmanDeckTopic[]): FeynmanDeckTopic[] {
  if (topics.length <= 2) return topics;

  const interleaveBucket = (bucket: FeynmanDeckTopic[]): FeynmanDeckTopic[] => {
    if (bucket.length <= 2) return bucket;
    const queues = new Map<string, FeynmanDeckTopic[]>();
    for (const item of bucket) {
      const cat = (item.category || 'general').toLowerCase();
      const list = queues.get(cat) || [];
      list.push(item);
      queues.set(cat, list);
    }
    const orderedKeys = Array.from(queues.keys());
    const result: FeynmanDeckTopic[] = [];
    let added = true;
    while (added) {
      added = false;
      for (const key of orderedKeys) {
        const list = queues.get(key);
        if (list && list.length > 0) {
          result.push(list.shift()!);
          added = true;
        }
      }
    }
    return result;
  };

  const due = topics.filter(t => t.isDue);
  const upcoming = topics.filter(t => !t.isDue);
  return [...interleaveBucket(due), ...interleaveBucket(upcoming)];
}

export interface MetacognitiveCalibrationSummary {
  sampleSize: number;
  overconfidentCount: number;
  underconfidentCount: number;
  calibratedCount: number;
  status: 'insufficient_data' | 'well_calibrated' | 'watch_illusion_of_knowing' | 'underestimating_recall';
  guidance: string;
}

/**
 * Evaluates pre-reveal confidence against post-retrieval difficulty (Dunlosky et al., 2013)
 * to surface Illusion of Knowing or under-confidence without arbitrary numeric grades.
 */
export function computeMetacognitiveCalibration(
  attempts: RecallAttempt[] | undefined,
  windowSize: number = 12
): MetacognitiveCalibrationSummary {
  const recent = selectRecentRecallAttempts(attempts, windowSize).filter(
    a => typeof a.confidence === 'number' && typeof a.difficulty === 'string'
  );

  if (recent.length < 3) {
    return {
      sampleSize: recent.length,
      overconfidentCount: 0,
      underconfidentCount: 0,
      calibratedCount: recent.length,
      status: 'insufficient_data',
      guidance: 'Complete 3+ recall sessions with confidence and effort ratings to spot calibration patterns.',
    };
  }

  let overconfidentCount = 0;
  let underconfidentCount = 0;
  let calibratedCount = 0;

  for (const att of recent) {
    const conf = att.confidence || 3;
    const diff = att.difficulty;
    if (conf >= 4 && diff === 'hard') {
      overconfidentCount++;
    } else if (conf <= 2 && diff === 'easy') {
      underconfidentCount++;
    } else {
      calibratedCount++;
    }
  }

  if (overconfidentCount >= 2 && overconfidentCount >= underconfidentCount) {
    return {
      sampleSize: recent.length,
      overconfidentCount,
      underconfidentCount,
      calibratedCount,
      status: 'watch_illusion_of_knowing',
      guidance: `Confidence felt high (${overconfidentCount}× rated 4–5) on items that felt hard to recall. Write one causal sentence before revealing to test fluency.`,
    };
  }

  if (underconfidentCount >= 2) {
    return {
      sampleSize: recent.length,
      overconfidentCount,
      underconfidentCount,
      calibratedCount,
      status: 'underestimating_recall',
      guidance: `You underestimated recall ${underconfidentCount}× (rated 1–2 confidence yet retrieved easily). Trust longer spacing intervals.`,
    };
  }

  return {
    sampleSize: recent.length,
    overconfidentCount,
    underconfidentCount,
    calibratedCount,
    status: 'well_calibrated',
    guidance: `Metacognitive calibration is steady across ${recent.length} sessions — your confidence matches retrieval effort.`,
  };
}
