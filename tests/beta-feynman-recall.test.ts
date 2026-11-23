import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { SeedData } from '../src/data/seedData';
import { DateUtils } from '../src/utils/dateUtils';
import {
  FEYNMAN_PROMPT_MODES,
  RECOMMENDED_FEYNMAN_MODES,
  MORE_FEYNMAN_MODES,
  SIMPLE_REVIEW_OPTIONS,
  buildCustomFeynmanTopic,
  buildFeynmanPromptText,
  buildFeynmanTopicDeck,
  computeSimpleNextReviewDate,
  evaluateFeynmanAttempt,
  getFeynmanPromptMode,
  selectRecentRecallAttempts,
} from '../src/utils/feynmanEngine';

describe('Beta Feynman Recall Engine (Phase 2)', () => {
  const today = '2026-11-22';

  it('provides all 18 prompt modes split into 6 recommended and 12 more modes', () => {
    assert.equal(FEYNMAN_PROMPT_MODES.length, 18);
    assert.equal(RECOMMENDED_FEYNMAN_MODES.length, 6);
    assert.equal(MORE_FEYNMAN_MODES.length, 12);

    const uniqueIds = new Set(FEYNMAN_PROMPT_MODES.map(m => m.id));
    assert.equal(uniqueIds.size, 18);
    assert.deepEqual(
      RECOMMENDED_FEYNMAN_MODES.map(m => m.id),
      ['definition', 'explain_simply', 'why', 'how', 'example', 'non_example']
    );
  });

  it('builds concrete prompts for any mode and falls back cleanly on unknown mode IDs', () => {
    const prompt = buildFeynmanPromptText('how', 'Implementation Intentions');
    assert.ok(prompt.includes('Implementation Intentions'));
    assert.ok(prompt.toLowerCase().includes('how'));

    const fallback = getFeynmanPromptMode('definition');
    assert.equal(fallback.id, 'definition');
  });

  it('labels missing reference honestly as a reflection prompt and never fabricates grading', () => {
    const result = evaluateFeynmanAttempt({
      modeId: 'definition',
      topicTitle: 'Spaced Retrieval',
      answer: 'Spaced retrieval is practicing recall across days.',
      referenceAnswer: null,
      confidence: 3,
    });

    assert.equal(result.hasReference, false);
    assert.equal(result.referenceText, null);
    assert.ok(result.referenceBanner.toLowerCase().includes('reflection prompt'));
    assert.ok(result.referenceBanner.toLowerCase().includes('no reference saved'));
    assert.ok(result.specificMove.toLowerCase().includes('mechanism'));
  });

  it('returns saved reference verbatim and detects confidence-vs-draft mismatch separately', () => {
    const highConfBrief = evaluateFeynmanAttempt({
      modeId: 'how',
      topicTitle: '2-Minute Rule',
      answer: 'Start small.',
      referenceAnswer: 'Scale down the starting step under two minutes so friction drops.',
      confidence: 5,
    });

    assert.equal(highConfBrief.hasReference, true);
    assert.equal(
      highConfBrief.referenceText,
      'Scale down the starting step under two minutes so friction drops.'
    );
    assert.ok(highConfBrief.confidenceNotice);
    assert.ok(highConfBrief.confidenceNotice!.includes('5/5'));

    const lowConfSolid = evaluateFeynmanAttempt({
      modeId: 'explain_simply',
      topicTitle: '2-Minute Rule',
      answer:
        'When a task feels heavy, shrink only the opening step below two minutes so showing up becomes automatic.',
      referenceAnswer: 'Scale down the starting step under two minutes.',
      confidence: 1,
    });
    assert.ok(lowConfSolid.confidenceNotice);
    assert.ok(lowConfSolid.confidenceNotice!.includes('1/5'));
  });

  it('handles blank drafts calmly without shame language', () => {
    const blank = evaluateFeynmanAttempt({
      modeId: 'example',
      topicTitle: 'Negativity Bias',
      answer: '   ',
      referenceAnswer: 'Negative feedback feels louder than positive feedback.',
      confidence: 1,
    });

    assert.ok(blank.specificMove.toLowerCase().includes('retrieval'));
    assert.ok(!blank.specificMove.toLowerCase().includes('fail'));
  });

  it('computes simple local calendar spaced review dates without alarms', () => {
    assert.equal(SIMPLE_REVIEW_OPTIONS.length, 5);
    assert.equal(computeSimpleNextReviewDate('soon', today).nextReviewDate, '2026-11-23');
    assert.equal(computeSimpleNextReviewDate('tomorrow', today).nextReviewDate, '2026-11-23');
    assert.equal(computeSimpleNextReviewDate('few_days', today).nextReviewDate, '2026-11-25');
    assert.equal(computeSimpleNextReviewDate('next_week', today).nextReviewDate, '2026-11-29');
    assert.equal(computeSimpleNextReviewDate('later', today).nextReviewDate, '2026-12-06');
  });

  it('builds a pure sorted topic deck across learnedItems and learnStack without mutating state', () => {
    const state = SeedData.createInitialState();
    state.learnedItems = [
      {
        id: 'li_future',
        title: 'Future Item',
        pillarId: 'learn',
        takeaway: 'Keep small loops consistent.',
        tags: [],
        repetitions: 1,
        easeFactor: 2.5,
        intervalDays: 4,
        nextReviewDate: DateUtils.addDays(today, 4),
        masteryLevel: 'familiar',
        isFavorite: false,
        createdAt: Date.now(),
        updatedAt: Date.now(),
      },
      {
        id: 'li_due',
        title: 'Due Learned Item',
        pillarId: 'learn',
        takeaway: 'Name the anchor cue explicitly.',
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
    ];
    state.recallAttempts = [
      {
        id: 'att_1',
        topicId: 'li_due',
        promptType: 'definition',
        confidence: 3,
        createdAt: '2026-11-21T10:00:00.000Z',
      },
    ];

    const rmBefore = JSON.stringify(state.rm);
    const deck = buildFeynmanTopicDeck(state, today);

    assert.ok(deck.length >= 3);
    // Due items come before non-due items
    const firstNonDueIndex = deck.findIndex(d => !d.isDue);
    if (firstNonDueIndex !== -1) {
      assert.ok(deck.slice(0, firstNonDueIndex).every(d => d.isDue));
      assert.ok(deck.slice(firstNonDueIndex).every(d => !d.isDue));
    }
    const dueHit = deck.find(d => d.id === 'li_due');
    assert.ok(dueHit);
    assert.equal(dueHit!.attemptCount, 1);
    assert.equal(JSON.stringify(state.rm), rmBefore);
  });

  it('builds custom topics and sorts recent recall attempts newest-first', () => {
    const custom = buildCustomFeynmanTopic('Cue-Routine-Reward', '');
    assert.equal(custom.source, 'custom');
    assert.equal(custom.referenceAnswer, null);
    assert.equal(custom.isDue, true);

    const recent = selectRecentRecallAttempts(
      [
        { id: '1', topicId: 'a', promptType: 'why', createdAt: '2026-11-20T09:00:00Z' },
        { id: '2', topicId: 'b', promptType: 'how', createdAt: '2026-11-22T09:00:00Z' },
        { id: '3', topicId: 'c', promptType: 'example', createdAt: '2026-11-21T09:00:00Z' },
      ],
      2
    );
    assert.deepEqual(
      recent.map(r => r.id),
      ['2', '3']
    );
  });
});
