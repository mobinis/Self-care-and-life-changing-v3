import type { AppState, FeynmanReviewChoice, RecallAttempt } from '../types';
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
}

/**
 * Pure deterministic builder uniting canonical learnedItems and learnStack into a single Feynman recall deck.
 * Due items appear first; never mutates AppState or touches reminders/alarms.
 */
export function buildFeynmanTopicDeck(
  state: Pick<AppState, 'learnedItems' | 'learnStack' | 'recallAttempts'>,
  localDateStr: string = DateUtils.todayStr()
): FeynmanDeckTopic[] {
  const attempts = state.recallAttempts || [];
  const attemptMeta = new Map<string, { count: number; lastAt?: string }>();

  for (const att of attempts) {
    const prev = attemptMeta.get(att.topicId);
    if (!prev) {
      attemptMeta.set(att.topicId, { count: 1, lastAt: att.createdAt });
    } else {
      prev.count += 1;
      if (att.createdAt > (prev.lastAt || '')) {
        prev.lastAt = att.createdAt;
      }
    }
  }

  const topics: FeynmanDeckTopic[] = [];

  for (const item of state.learnedItems || []) {
    const meta = attemptMeta.get(item.id);
    const reference = (item.recallAnswer || item.keyTakeaway || item.takeaway || '').trim();
    topics.push({
      id: item.id,
      title: item.title,
      source: 'learnedItems',
      category: item.domain || item.category || item.pillarId || 'Wisdom',
      emoji: item.emoji || '💎',
      referenceAnswer: reference.length > 0 ? reference : null,
      practicalNote: item.sourceTitle ? `Source: ${item.sourceTitle}` : undefined,
      customPrompt: item.recallPrompt?.trim() || undefined,
      existingExplanation: null,
      nextReviewDate: item.nextReviewDate || null,
      isDue: isLearnedItemDue(item, localDateStr),
      attemptCount: meta?.count || 0,
      lastAttemptAt: meta?.lastAt,
    });
  }

  for (const item of state.learnStack || []) {
    const meta = attemptMeta.get(item.id);
    const reference = (item.summary || '').trim();
    const isDue = !item.nextReviewDue || item.nextReviewDue <= localDateStr;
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
      attemptCount: meta?.count || 0,
      lastAttemptAt: meta?.lastAt,
    });
  }

  return topics.sort((a, b) => {
    if (a.isDue !== b.isDue) return a.isDue ? -1 : 1;
    if (a.attemptCount === 0 && b.attemptCount > 0) return -1;
    if (b.attemptCount === 0 && a.attemptCount > 0) return 1;
    return 0;
  });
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
