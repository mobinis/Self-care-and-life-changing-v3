import { test, describe } from 'node:test';
import assert from 'node:assert/strict';
import { DateUtils } from '../src/utils/dateUtils.js';
import {
  calculateSM2,
  isLearnedItemDue,
  getDueLearnedItems,
  createDefaultLearnedItem,
  getMasteryMetadata
} from '../src/utils/spacedRepetitionEngine.js';
import { SeedData, STORAGE_VERSION } from '../src/data/seedData.js';
import { migrateToV23 } from '../src/services/storagePersistence.js';
import type { LearnedItem, AppState } from '../src/types/index.js';

describe('BQ-032: Things I Learned & Spaced Repetition Engine (SM-2)', () => {
  test('calculateSM2: initial recall with grade 5 sets repetitions=1, interval=1', () => {
    const result = calculateSM2({
      grade: 5,
      repetitions: 0,
      easeFactor: 2.5,
      intervalDays: 1
    }, '2026-11-12');

    assert.equal(result.repetitions, 1);
    assert.equal(result.intervalDays, 1);
    assert.equal(result.easeFactor, 2.6); // 2.5 + (0.1 - 0)
    assert.equal(result.nextReviewDate, '2026-11-13');
    assert.equal(result.masteryLevel, 'familiar');
  });

  test('calculateSM2: second recall with grade 4 expands interval to 6 days', () => {
    const result = calculateSM2({
      grade: 4,
      repetitions: 1,
      easeFactor: 2.6,
      intervalDays: 1
    }, '2026-11-12');

    assert.equal(result.repetitions, 2);
    assert.equal(result.intervalDays, 6);
    assert.equal(result.easeFactor, 2.6); // 2.6 + (0.1 - 1 * (0.08 + 0.02)) = 2.6
    assert.equal(result.nextReviewDate, '2026-11-18');
    assert.equal(result.masteryLevel, 'retained');
  });

  test('calculateSM2: third successful recall multiplies previous interval by easeFactor', () => {
    const result = calculateSM2({
      grade: 5,
      repetitions: 2,
      easeFactor: 2.6,
      intervalDays: 6
    }, '2026-11-12');

    assert.equal(result.repetitions, 3);
    // 6 * 2.7 = 16.2 -> rounded to 16
    assert.equal(result.intervalDays, 16);
    assert.equal(result.easeFactor, 2.7);
    assert.equal(result.nextReviewDate, '2026-11-28');
    assert.equal(result.masteryLevel, 'retained');
  });

  test('calculateSM2: failed recall (grade < 3) resets repetitions to 0 and interval to 1', () => {
    const result = calculateSM2({
      grade: 1,
      repetitions: 5,
      easeFactor: 2.5,
      intervalDays: 30
    }, '2026-11-12');

    assert.equal(result.repetitions, 0);
    assert.equal(result.intervalDays, 1);
    assert.equal(result.nextReviewDate, '2026-11-13');
    assert.equal(result.masteryLevel, 'seedling');
  });

  test('calculateSM2: easeFactor never drops below 1.3 threshold', () => {
    let ef = 1.4;
    for (let i = 0; i < 5; i++) {
      const res = calculateSM2({
        grade: 0,
        repetitions: 0,
        easeFactor: ef,
        intervalDays: 1
      });
      ef = res.easeFactor;
    }
    assert.equal(ef, 1.3);
  });

  test('calculateSM2: high repetitions transition mastery to mastered', () => {
    const result = calculateSM2({
      grade: 5,
      repetitions: 5,
      easeFactor: 2.6,
      intervalDays: 45
    }, '2026-11-12');

    assert.equal(result.repetitions, 6);
    assert.equal(result.masteryLevel, 'mastered');
  });

  test('isLearnedItemDue and getDueLearnedItems accurately filter due items', () => {
    const today = '2026-11-12';
    const items: LearnedItem[] = [
      {
        ...createDefaultLearnedItem({
          title: 'Due Yesterday',
          keyTakeaway: 'Sample takeaway',
          recallPrompt: 'Q1',
          recallAnswer: 'A1',
          pillarId: 'mind',
          domain: 'Cognition',
          emoji: '🧠'
        }),
        nextReviewDate: '2026-11-11'
      },
      {
        ...createDefaultLearnedItem({
          title: 'Due Today',
          keyTakeaway: 'Sample takeaway 2',
          recallPrompt: 'Q2',
          recallAnswer: 'A2',
          pillarId: 'learn',
          domain: 'Skills',
          emoji: '⚡'
        }),
        nextReviewDate: '2026-11-12'
      },
      {
        ...createDefaultLearnedItem({
          title: 'Due Next Week',
          keyTakeaway: 'Sample takeaway 3',
          recallPrompt: 'Q3',
          recallAnswer: 'A3',
          pillarId: 'body',
          domain: 'Fitness',
          emoji: '💪'
        }),
        nextReviewDate: '2026-11-19'
      }
    ];

    assert.equal(isLearnedItemDue(items[0], today), true);
    assert.equal(isLearnedItemDue(items[1], today), true);
    assert.equal(isLearnedItemDue(items[2], today), false);

    const dueList = getDueLearnedItems(items, today);
    assert.equal(dueList.length, 2);
    assert.equal(dueList[0].title, 'Due Yesterday');
    assert.equal(dueList[1].title, 'Due Today');
  });

  test('getMasteryMetadata returns color and label for each level', () => {
    const seedling = getMasteryMetadata('seedling');
    assert.equal(seedling.label, 'New');
    assert.equal(seedling.color, 'var(--text-2)');
    assert.equal(seedling.icon, '');

    const mastered = getMasteryMetadata('mastered');
    assert.equal(mastered.label, 'Durable');
    assert.equal(mastered.color, 'var(--ok)');
    assert.equal(mastered.icon, '');
  });
});

describe('BQ-032: Schema v23 & Storage Migration', () => {
  test('SeedData contains STORAGE_VERSION 23 and initial learned items', () => {
    assert.equal(STORAGE_VERSION, 23);
    const initialItems = SeedData.getInitialLearnedItems();
    assert.ok(Array.isArray(initialItems));
    assert.ok(initialItems.length >= 4);

    const initialState = SeedData.createInitialState();
    assert.equal(initialState.v, 23);
    assert.ok(Array.isArray(initialState.learnedItems));
    assert.ok(initialState.learnedItems.length >= 4);
  });

  test('migrateToV23 populates learnedItems when upgrading from legacy state', () => {
    const legacyState = {
      v: 22,
      learnedItems: undefined
    } as unknown as AppState;

    const migrated = migrateToV23(legacyState);
    assert.equal(migrated.v, 23);
    assert.ok(Array.isArray(migrated.learnedItems));
    assert.ok(migrated.learnedItems.length >= 4);
    assert.equal(migrated.learnedItems[0].title, 'The 2-Minute Habit Rule');
  });

  test('migrateToV23 preserves existing learnedItems if already present', () => {
    const existingItem = createDefaultLearnedItem({
      title: 'Custom User Insight',
      keyTakeaway: 'Do not overwrite user data',
      recallPrompt: 'What should be preserved?',
      recallAnswer: 'User data',
      pillarId: 'faith',
      domain: 'Philosophy',
      emoji: '📜'
    });

    const stateWithCustom = {
      v: 22,
      learnedItems: [existingItem]
    } as unknown as AppState;

    const migrated = migrateToV23(stateWithCustom);
    assert.equal(migrated.v, 23);
    assert.equal(migrated.learnedItems.length, 1);
    assert.equal(migrated.learnedItems[0].title, 'Custom User Insight');
  });
});
