import { LearnedItem } from '../types';
import { DateUtils } from './dateUtils';

export interface SM2ReviewInput {
  grade: number; // 0..5
  repetitions: number;
  easeFactor: number;
  intervalDays: number;
}

export interface SM2ReviewOutput {
  repetitions: number;
  easeFactor: number;
  intervalDays: number;
  nextReviewDate: string; // YYYY-MM-DD
  masteryLevel: 'seedling' | 'familiar' | 'retained' | 'deep' | 'mastered';
}

/**
 * Pure SM-2 Spaced Repetition calculation
 * Grade scale:
 * 5: Perfect recall, no hesitation
 * 4: Correct response after brief hesitation
 * 3: Correct response recalled with serious difficulty
 * 2: Incorrect response, but correct answer seemed easy to recall
 * 1: Incorrect response, remembered the concept upon seeing answer
 * 0: Complete blackout
 */
export function calculateSM2(input: SM2ReviewInput, fromDateStr?: string): SM2ReviewOutput {
  const { grade, repetitions, easeFactor, intervalDays } = input;
  const baseDate = fromDateStr || DateUtils.todayStr();

  let nextRepetitions = repetitions;
  let nextInterval = intervalDays;

  // 1. Calculate new Ease Factor (EF' = EF + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)))
  const q = Math.max(0, Math.min(5, Math.round(grade)));
  let newEase = easeFactor + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02));
  if (newEase < 1.3) {
    newEase = 1.3;
  }
  newEase = Math.round(newEase * 100) / 100;

  // 2. Calculate interval & repetition count
  if (q >= 3) {
    if (nextRepetitions === 0) {
      nextInterval = 1;
    } else if (nextRepetitions === 1) {
      nextInterval = 6;
    } else {
      nextInterval = Math.round(intervalDays * newEase);
    }
    nextRepetitions += 1;
  } else {
    nextRepetitions = 0;
    nextInterval = 1;
  }

  // Ensure minimum interval is at least 1 day
  if (nextInterval < 1) nextInterval = 1;

  // 3. Compute target review date
  const nextDate = DateUtils.addDays(baseDate, nextInterval);

  // 4. Derive qualitative mastery level
  let masteryLevel: 'seedling' | 'familiar' | 'retained' | 'deep' | 'mastered' = 'seedling';
  if (nextRepetitions >= 6 || nextInterval >= 60) {
    masteryLevel = 'mastered';
  } else if (nextRepetitions >= 4 || nextInterval >= 21) {
    masteryLevel = 'deep';
  } else if (nextRepetitions >= 2 || nextInterval >= 6) {
    masteryLevel = 'retained';
  } else if (nextRepetitions === 1) {
    masteryLevel = 'familiar';
  } else {
    masteryLevel = 'seedling';
  }

  return {
    repetitions: nextRepetitions,
    easeFactor: newEase,
    intervalDays: nextInterval,
    nextReviewDate: nextDate,
    masteryLevel
  };
}

/**
 * Check if a learned item is currently due for review
 */
export function isLearnedItemDue(item: LearnedItem, todayStr?: string): boolean {
  const currentDay = todayStr || DateUtils.todayStr();
  if (!item.nextReviewDate) return true;
  return item.nextReviewDate <= currentDay;
}

/**
 * Filter items that require review today
 */
export function getDueLearnedItems(items: LearnedItem[] = [], todayStr?: string): LearnedItem[] {
  const currentDay = todayStr || DateUtils.todayStr();
  return items.filter(item => isLearnedItemDue(item, currentDay));
}

/**
 * Human-readable mastery level display metadata
 */
export function getMasteryMetadata(level: LearnedItem['masteryLevel']) {
  switch (level) {
    case 'mastered':
      return {
        label: 'Mastered',
        description: 'Deeply crystallized & instinctual',
        badgeBg: 'bg-emerald-500/15',
        badgeText: 'text-emerald-700 dark:text-emerald-300',
        badgeBorder: 'border-emerald-500/30',
        color: '#10B981',
        icon: '💎'
      };
    case 'deep':
      return {
        label: 'Deeply Learned',
        description: 'Strong retention across long intervals',
        badgeBg: 'bg-blue-500/15',
        badgeText: 'text-blue-700 dark:text-blue-300',
        badgeBorder: 'border-blue-500/30',
        color: '#3B82F6',
        icon: '🧠'
      };
    case 'retained':
      return {
        label: 'Retained',
        description: 'Solid recall with growing spacing',
        badgeBg: 'bg-amber-500/15',
        badgeText: 'text-amber-700 dark:text-amber-300',
        badgeBorder: 'border-amber-500/30',
        color: '#F59E0B',
        icon: '🌱'
      };
    case 'familiar':
      return {
        label: 'Familiar',
        description: 'Initial review passed',
        badgeBg: 'bg-orange-500/15',
        badgeText: 'text-orange-700 dark:text-orange-300',
        badgeBorder: 'border-orange-500/30',
        color: '#EA580C',
        icon: '🌿'
      };
    case 'seedling':
    default:
      return {
        label: 'Seedling',
        description: 'Newly captured or needing review reinforcement',
        badgeBg: 'bg-zinc-500/15',
        badgeText: 'text-zinc-700 dark:text-zinc-300',
        badgeBorder: 'border-zinc-500/30',
        color: '#71717A',
        icon: '🌱'
      };
  }
}

/**
 * Creates a default, well-formed LearnedItem
 */
export function createDefaultLearnedItem(params: Partial<LearnedItem>): LearnedItem {
  const now = DateUtils.todayStr();
  return {
    id: params.id || `learn_${Date.now()}_${Math.random().toString(36).substring(2, 7)}`,
    title: params.title || 'Untitled Insight',
    pillarId: params.pillarId || 'learn',
    category: params.category || 'General',
    takeaway: params.takeaway || '',
    sourceTitle: params.sourceTitle || '',
    sourceType: params.sourceType || 'experience',
    tags: params.tags || [],
    recallPrompt: params.recallPrompt || '',
    recallAnswer: params.recallAnswer || '',
    repetitions: 0,
    easeFactor: 2.5,
    intervalDays: 1,
    nextReviewDate: params.nextReviewDate || now,
    masteryLevel: 'seedling',
    isFavorite: false,
    createdAt: Date.now(),
    updatedAt: Date.now(),
    ...params
  };
}
