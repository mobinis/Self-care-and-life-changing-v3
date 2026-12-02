import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { SeedData } from '../src/data/seedData';
import { DateUtils } from '../src/utils/dateUtils';
import {
  RECALL_CAPTURE_CATEGORIES,
  RECALL_FILTER_CATEGORIES,
  RECALL_STATUS_META,
  applyLearnStackTopicEdit,
  buildFeynmanTopicDeck,
  buildMasteredLearnedItemUpdates,
  buildQuickCaptureLearnedPayload,
  classifyRecallTopicStatus,
  computeUpdatedLearnedItemFromRecall,
  computeUpdatedLearnStackFromRecall,
  filterFeynmanDeck,
  getLowEnergyRecallDeck,
  getRecallNextActionGuidance,
  getRecallStatusCounts,
  normalizeRecallCategoryInfo,
  suggestNextRecallStartTime,
  validateQuickCaptureInput,
} from '../src/utils/feynmanEngine';
import type { LearnedItem, LearnItem, RecallAttempt } from '../src/types';

const readText = (relPath: string) => fs.readFileSync(path.resolve(relPath), 'utf8');

describe('Batch 3 — Feynman Recall Lifecycle, Capture, Edit & Low-Energy Engine', () => {
  const today = '2026-12-01';

  it('distinguishes all 6 lifecycle statuses cleanly across learnedItems and learnStack', () => {
    const baseState = SeedData.createInitialState();

    const liNew: LearnedItem = {
      id: 'li_new',
      title: 'Fresh Concept',
      pillarId: 'learn',
      category: 'Concept',
      takeaway: 'Plain takeaway',
      sourceType: 'experience',
      tags: [],
      repetitions: 0,
      easeFactor: 2.5,
      intervalDays: 1,
      nextReviewDate: today,
      masteryLevel: 'seedling',
      isFavorite: false,
      createdAt: Date.now(),
      updatedAt: Date.now(),
    };

    const liNeedsReview: LearnedItem = {
      ...liNew,
      id: 'li_needs_review',
      title: 'Fuzzy Concept',
      repetitions: 1,
      reviewCount: 1,
      lastReviewedDate: '2026-11-30',
      nextReviewDate: '2026-11-29',
    };

    const liDue: LearnedItem = {
      ...liNew,
      id: 'li_due',
      title: 'Scheduled Due Today',
      repetitions: 1,
      reviewCount: 1,
      lastReviewedDate: '2026-11-28',
      nextReviewDate: today,
    };

    const liLearning: LearnedItem = {
      ...liNew,
      id: 'li_learning',
      title: 'Early Learning Rep',
      repetitions: 1,
      reviewCount: 1,
      intervalDays: 1,
      lastReviewedDate: today,
      nextReviewDate: DateUtils.addDays(today, 1),
      masteryLevel: 'familiar',
    };

    const liRecalled: LearnedItem = {
      ...liNew,
      id: 'li_recalled',
      title: 'Solidly Recalled',
      repetitions: 3,
      reviewCount: 3,
      intervalDays: 7,
      lastReviewedDate: today,
      nextReviewDate: DateUtils.addDays(today, 7),
      masteryLevel: 'retained',
    };

    const liMastered: LearnedItem = {
      ...liNew,
      id: 'li_mastered',
      title: 'Durable Mastered Item',
      repetitions: 6,
      reviewCount: 6,
      intervalDays: 60,
      lastReviewedDate: today,
      nextReviewDate: DateUtils.addDays(today, 60),
      masteryLevel: 'mastered',
    };

    const lsNeedsReview: LearnItem = {
      id: 'ls_hard',
      title: 'Hard Mental Model',
      category: 'bias',
      summary: 'Wait before reacting.',
      whyNote: 'Calm focus.',
      learnedDate: '2026-11-25',
      teachBackCount: 1,
      masteryRating: 1,
      nextReviewDue: DateUtils.addDays(today, 1),
    };

    const lsMastered: LearnItem = {
      id: 'ls_done',
      title: 'Mastered Model',
      category: 'communication',
      summary: 'Active listening.',
      whyNote: 'Better clarity.',
      learnedDate: '2026-11-01',
      teachBackCount: 3,
      masteryRating: 3,
      nextReviewDue: DateUtils.addDays(today, 14),
    };

    const attempts: RecallAttempt[] = [
      {
        id: 'att_learn',
        topicId: 'li_learning',
        promptType: 'explain_simply',
        difficulty: 'okay',
        nextReviewChoice: 'tomorrow',
        createdAt: '2026-12-01T08:00:00Z',
      },
      {
        id: 'att_rec',
        topicId: 'li_recalled',
        promptType: 'teach_back',
        difficulty: 'easy',
        nextReviewChoice: 'next_week',
        createdAt: '2026-12-01T09:00:00Z',
      },
    ];

    const deck = buildFeynmanTopicDeck(
      {
        learnedItems: [liMastered, liRecalled, liLearning, liDue, liNeedsReview, liNew],
        learnStack: [lsNeedsReview, lsMastered],
        recallAttempts: attempts,
      },
      today
    );

    const byId = new Map(deck.map(t => [t.id, t]));
    assert.equal(byId.get('li_new')?.status, 'newly_captured');
    assert.equal(byId.get('li_needs_review')?.status, 'needs_review');
    assert.equal(byId.get('li_due')?.status, 'due');
    assert.equal(byId.get('li_learning')?.status, 'learning');
    assert.equal(byId.get('li_recalled')?.status, 'recalled');
    assert.equal(byId.get('li_mastered')?.status, 'completed');
    assert.equal(byId.get('ls_hard')?.status, 'needs_review');
    assert.equal(byId.get('ls_done')?.status, 'completed');

    const counts = getRecallStatusCounts(deck);
    assert.equal(counts.all, 8);
    assert.equal(counts.newly_captured, 1);
    assert.equal(counts.needs_review, 2);
    assert.equal(counts.due, 1);
    assert.equal(counts.learning, 1);
    assert.equal(counts.recalled, 1);
    assert.equal(counts.completed, 2);

    // Ensure statuses are distinct and metadata labels exist for every lifecycle stage
    assert.equal(Object.keys(RECALL_STATUS_META).length, 6);
    // Needs review & due should sort ahead of mastered items
    const nrIndex = deck.findIndex(t => t.id === 'li_needs_review');
    const doneIndex = deck.findIndex(t => t.id === 'li_mastered');
    assert.ok(nrIndex < doneIndex);
    assert.ok(baseState.ev.length >= 0);
  });

  it('validates and builds quick capture payloads using canonical LearnedItem categories/sourceTypes', () => {
    const emptyCheck = validateQuickCaptureInput({ title: '   ' });
    assert.equal(emptyCheck.valid, false);
    assert.ok(emptyCheck.error);

    const tooLongCheck = validateQuickCaptureInput({ title: 'x'.repeat(145) });
    assert.equal(tooLongCheck.valid, false);

    assert.equal(RECALL_CAPTURE_CATEGORIES.length, 6);
    assert.equal(RECALL_FILTER_CATEGORIES.length, 7);

    const payload = buildQuickCaptureLearnedPayload(
      {
        id: 'learn_quick_1',
        title: 'Chesterton Fence',
        categoryId: 'bias',
        referenceAnswer: 'Understand why a rule exists before removing it.',
        promptQuestion: 'Why check the original purpose first?',
      },
      today
    );

    assert.equal(payload.id, 'learn_quick_1');
    assert.equal(payload.pillarId, 'mind');
    assert.equal(payload.category, 'Cognitive Bias');
    assert.equal(payload.sourceType, 'other');
    assert.equal(payload.nextReviewDate, today);

    const deck = buildFeynmanTopicDeck(
      {
        learnedItems: [
          {
            ...payload,
            tags: [],
            repetitions: 0,
            easeFactor: 2.5,
            intervalDays: 1,
            nextReviewDate: today,
            masteryLevel: 'seedling',
            isFavorite: false,
            createdAt: Date.now(),
            updatedAt: Date.now(),
          },
        ],
        learnStack: [],
        recallAttempts: [],
      },
      today
    );

    assert.equal(deck.length, 1);
    assert.equal(deck[0].status, 'newly_captured');
    assert.equal(deck[0].categoryKey, 'bias');
    assert.equal(deck[0].customPrompt, 'Why check the original purpose first?');
  });

  it('transitions status accurately after recall attempts, inline edits, and Mark Mastered', () => {
    const freshItem: LearnedItem = {
      id: 'li_1',
      title: 'Spacing Effect',
      pillarId: 'learn',
      category: 'Concept',
      takeaway: 'Distributing retrieval beats cramming.',
      sourceType: 'book',
      tags: [],
      repetitions: 0,
      easeFactor: 2.5,
      intervalDays: 1,
      nextReviewDate: today,
      masteryLevel: 'seedling',
      isFavorite: false,
      createdAt: 1000,
      updatedAt: 1000,
    };

    // 1) Initial 1-day tomorrow review -> Learning
    const tomorrow = DateUtils.addDays(today, 1);
    const afterDay1 = computeUpdatedLearnedItemFromRecall(
      freshItem,
      { difficulty: 'okay', nextReviewChoice: 'tomorrow', nextReviewAt: tomorrow, intervalDays: 1 },
      today
    );
    assert.equal(afterDay1.repetitions, 1);
    assert.equal(afterDay1.masteryLevel, 'familiar');
    const st1 = classifyRecallTopicStatus({
      source: 'learnedItems',
      isDue: false,
      nextReviewDate: tomorrow,
      localDateStr: today,
      attemptCount: 1,
      lastAttempt: { id: 'a1', topicId: 'li_1', promptType: 'explain_simply', difficulty: 'okay', nextReviewChoice: 'tomorrow', createdAt: '2026-12-01T10:00:00Z' },
      learnedItem: afterDay1,
    });
    assert.equal(st1.status, 'learning');

    // 2) Next check recalled cleanly with 7-day interval -> Recalled
    const nextWeek = DateUtils.addDays(today, 7);
    const afterWeek = computeUpdatedLearnedItemFromRecall(
      afterDay1,
      { difficulty: 'easy', nextReviewChoice: 'next_week', nextReviewAt: nextWeek, intervalDays: 7 },
      today
    );
    assert.equal(afterWeek.repetitions, 2);
    assert.equal(afterWeek.masteryLevel, 'retained');
    const st2 = classifyRecallTopicStatus({
      source: 'learnedItems',
      isDue: false,
      nextReviewDate: nextWeek,
      localDateStr: today,
      attemptCount: 2,
      lastAttempt: { id: 'a2', topicId: 'li_1', promptType: 'teach_back', difficulty: 'easy', nextReviewChoice: 'next_week', createdAt: '2026-12-02T10:00:00Z' },
      learnedItem: afterWeek,
    });
    assert.equal(st2.status, 'recalled');

    // 3) Hard difficulty or soon choice -> Needs review
    const afterHard = computeUpdatedLearnedItemFromRecall(
      afterWeek,
      { difficulty: 'hard', nextReviewChoice: 'soon', nextReviewAt: tomorrow, intervalDays: 1 },
      today
    );
    assert.equal(afterHard.repetitions, 1);
    const stHard = classifyRecallTopicStatus({
      source: 'learnedItems',
      isDue: false,
      nextReviewDate: tomorrow,
      localDateStr: today,
      attemptCount: 3,
      lastAttempt: { id: 'a3', topicId: 'li_1', promptType: 'explain_simply', difficulty: 'hard', nextReviewChoice: 'soon', createdAt: '2026-12-09T10:00:00Z' },
      learnedItem: afterHard,
    });
    assert.equal(stHard.status, 'needs_review');

    // 4) Mark Mastered helper sets durable mastery fields cleanly
    const masteredUpdates = buildMasteredLearnedItemUpdates(today, afterWeek.repetitions);
    assert.equal(masteredUpdates.masteryLevel, 'mastered');
    assert.equal(masteredUpdates.intervalDays, 60);
    assert.equal(masteredUpdates.repetitions, 6);

    // 5) LearnStack inline edit & teach-back recall update without mutating input array
    const stack: LearnItem[] = [
      {
        id: 'ls_1',
        title: 'Original Model',
        category: 'bias',
        summary: 'Old summary',
        whyNote: 'Old why',
        learnedDate: today,
      },
    ];
    const edited = applyLearnStackTopicEdit(stack, 'ls_1', {
      title: 'Updated Model',
      category: 'communication',
      summary: 'Sharper explanation',
      whyNote: 'Use during conflict',
    });
    assert.equal(stack[0].title, 'Original Model');
    assert.equal(edited[0].title, 'Updated Model');
    assert.equal(edited[0].category, 'communication');
    assert.equal(edited[0].summary, 'Sharper explanation');

    const recalledLs = computeUpdatedLearnStackFromRecall(
      edited[0],
      {
        answer: 'Pause and paraphrase first.',
        missingPieceNote: 'Remember tone matters.',
        difficulty: 'okay',
        nextReviewChoice: 'few_days',
        nextReviewAt: DateUtils.addDays(today, 3),
      },
      today
    );
    assert.equal(recalledLs.userExplanation, 'Pause and paraphrase first.');
    assert.equal(recalledLs.teachBackNote, 'Remember tone matters.');
    assert.equal(recalledLs.masteryRating, 2);
    assert.equal(recalledLs.teachBackCount, 1);
  });

  it('filters by status/category/search, prioritizes low-energy mode, and gives clear next actions', () => {
    const catBook = normalizeRecallCategoryInfo('Reading Note', 'book', 'learnedItems');
    assert.equal(catBook.categoryKey, 'reading');
    assert.equal(catBook.sourceTypeLabel, 'Book note');

    const topics = [
      {
        id: 't1',
        title: 'Negativity Bias',
        source: 'learnStack' as const,
        category: 'bias',
        categoryKey: 'bias' as const,
        categoryLabel: 'Cognitive Bias',
        emoji: '🧠',
        referenceAnswer: 'Bad events weigh heavier.',
        nextReviewDate: today,
        isDue: true,
        attemptCount: 1,
        status: 'needs_review' as const,
      },
      {
        id: 't2',
        title: 'Deep Work Blocks',
        source: 'learnedItems' as const,
        category: 'Reading Note',
        categoryKey: 'reading' as const,
        categoryLabel: 'Reading Note',
        emoji: '📖',
        referenceAnswer: 'Protect unbroken 90m.',
        nextReviewDate: DateUtils.addDays(today, 14),
        isDue: false,
        attemptCount: 6,
        status: 'completed' as const,
      },
      {
        id: 't3',
        title: 'Steelmanning',
        source: 'learnStack' as const,
        category: 'communication',
        categoryKey: 'communication' as const,
        categoryLabel: 'Communication',
        emoji: '🗣️',
        referenceAnswer: 'State the strongest version.',
        nextReviewDate: null,
        isDue: true,
        attemptCount: 0,
        status: 'newly_captured' as const,
      },
      {
        id: 't4',
        title: 'Box Breathing',
        source: 'learnedItems' as const,
        category: 'Habits & Craft',
        categoryKey: 'selfhelp' as const,
        categoryLabel: 'Habits & Craft',
        emoji: '⚙️',
        referenceAnswer: '4-4-4-4 pace.',
        nextReviewDate: today,
        isDue: true,
        attemptCount: 2,
        status: 'due' as const,
      },
    ];

    const biasOnly = filterFeynmanDeck(topics, { categoryFilter: 'bias' });
    assert.deepEqual(biasOnly.map(t => t.id), ['t1']);

    const newOnly = filterFeynmanDeck(topics, { statusFilter: 'newly_captured' });
    assert.deepEqual(newOnly.map(t => t.id), ['t3']);

    const lowEnergy = getLowEnergyRecallDeck(topics, 2);
    assert.equal(lowEnergy.length, 2);
    assert.ok(lowEnergy.every(t => t.status !== 'completed'));

    const guidanceNew = getRecallNextActionGuidance(topics[2], today);
    assert.equal(guidanceNew.isUrgent, true);
    assert.ok(guidanceNew.actionLabel.toLowerCase().includes('explain'));

    const guidanceDone = getRecallNextActionGuidance(topics[1], today);
    assert.equal(guidanceDone.isUrgent, false);
    assert.ok(guidanceDone.reviewStatusLabel.includes('Mastered'));

    const suggested = suggestNextRecallStartTime(new Date(2026, 11, 1, 14, 7, 0));
    assert.equal(suggested, '14:15');
  });

  it('enforces Ink & Ember flat UI rules, accessibility, and zero hardcoded 18:00 in Recall files', () => {
    const feynmanSrc = readText('src/components/recall/BetaFeynmanLoop.tsx');
    const learnSrc = readText('src/screens/LearnScreen.tsx');

    for (const [name, src] of [
      ['BetaFeynmanLoop.tsx', feynmanSrc],
      ['LearnScreen.tsx', learnSrc],
    ] as const) {
      assert.equal(/bg-gradient-/.test(src), false, `${name} must not contain gradients`);
      assert.equal(/backdrop-blur/.test(src), false, `${name} must not contain backdrop-blur`);
      assert.equal(/animate-(pulse|bounce|ping)/.test(src), false, `${name} must not contain pulse/bounce/ping`);
      assert.equal(/\bfont-black\b/.test(src), false, `${name} must not contain font-black`);
      assert.equal(/\bshadow-/.test(src), false, `${name} must not contain shadow-*`);
      assert.equal(/\b(window\.)?(alert|confirm)\s*\(/.test(src), false, `${name} must not use alert/confirm`);
      assert.ok(/min-h-\[44px\]/.test(src), `${name} must enforce >=44px touch targets`);
    }

    assert.equal(learnSrc.includes("startTime: '18:00'"), false, 'LearnScreen must not hardcode 18:00');
    assert.ok(feynmanSrc.includes('mvdModeEnabled'), 'BetaFeynmanLoop must support Low-Energy / MVD mode');
    assert.ok(feynmanSrc.includes('isHydrating'), 'BetaFeynmanLoop must guard loading/hydration state');
    assert.ok(feynmanSrc.includes('handleSaveTopicEdit'), 'BetaFeynmanLoop must support in-place topic editing');
    assert.ok(feynmanSrc.includes('addLearnedItem'), 'BetaFeynmanLoop quick capture must persist into state.learnedItems');
  });
});
