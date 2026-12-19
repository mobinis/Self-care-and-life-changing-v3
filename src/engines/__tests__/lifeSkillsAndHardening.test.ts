import assert from 'node:assert/strict';
import test from 'node:test';
import {
  DEFAULT_DECISION_DRAFT,
  DEFAULT_MATRIX_ITEMS,
  LIFE_SKILL_PLAYBOOKS,
  PLAYBOOK_CATEGORIES,
  sanitizeDecisionDraft,
  sanitizeMatrixItems,
  sanitizePlaybookChecks,
} from '../../data/lifeSkillsPlaybook.ts';
import { searchCommandItems } from '../commandPaletteEngine.ts';

test('life skills playbook entries have unique IDs, valid categories, and complete recall cards', () => {
  const validCategories = new Set(PLAYBOOK_CATEGORIES.map((c) => c.id));
  const seenIds = new Set<string>();

  assert.ok(LIFE_SKILL_PLAYBOOKS.length >= 12, 'Expected rich real-life skill catalog');

  for (const pb of LIFE_SKILL_PLAYBOOKS) {
    assert.ok(pb.id.startsWith('pb-'), `Unexpected id prefix: ${pb.id}`);
    assert.equal(seenIds.has(pb.id), false, `Duplicate playbook id: ${pb.id}`);
    seenIds.add(pb.id);
    assert.ok(validCategories.has(pb.category), `Invalid category on ${pb.id}`);
    assert.ok(pb.durationMinutes >= 2 && pb.durationMinutes <= 60);
    assert.ok(pb.steps.length >= 2, `Missing steps on ${pb.id}`);
    assert.ok(pb.scripts.length >= 1, `Missing script on ${pb.id}`);
    assert.ok(pb.recallPrompt.trim().length > 5);
    assert.ok(pb.recallAnswer.trim().length > 10);
  }
});

test('sanitizeMatrixItems falls back safely and filters invalid or prototype-pollution entries', () => {
  assert.deepEqual(sanitizeMatrixItems(null), DEFAULT_MATRIX_ITEMS);
  assert.deepEqual(sanitizeMatrixItems('corrupt'), DEFAULT_MATRIX_ITEMS);

  const cleaned = sanitizeMatrixItems([
    { id: '__proto__', text: 'Pollute', quadrant: 'do' },
    { id: 'constructor', text: 'Nope', quadrant: 'do' },
    { id: 'ok-1', text: '  Walk\u0000outside  ', quadrant: 'schedule' },
    { id: 'ok-1', text: 'Duplicate ID should drop', quadrant: 'do' },
    { id: 'bad-q', text: 'Invalid quadrant', quadrant: 'hack' },
    { id: 'empty-text', text: '   ', quadrant: 'batch' },
    { id: 'ok-2', text: 'Clear inbox', quadrant: 'batch' },
  ]);

  assert.deepEqual(cleaned, [
    { id: 'ok-1', text: 'Walkoutside', quadrant: 'schedule' },
    { id: 'ok-2', text: 'Clear inbox', quadrant: 'batch' },
  ]);
});

test('sanitizePlaybookChecks rejects non-boolean values, bad keys, and prototype pollution', () => {
  const input = JSON.parse(
    '{"pb-say-no-warmly:0":true,"pb-say-no-warmly:1":false,"__proto__":true,"bad key with spaces":true,"constructor":true,"pb-sleep:2":"yes"}'
  );
  const result = sanitizePlaybookChecks(input);
  assert.deepEqual(result, { 'pb-say-no-warmly:0': true });
  assert.equal(Object.prototype.hasOwnProperty.call(result, '__proto__'), false);
  assert.equal(Object.prototype.hasOwnProperty.call(result, 'constructor'), false);
});

test('sanitizeDecisionDraft clamps score ranges and restores missing option labels', () => {
  assert.deepEqual(sanitizeDecisionDraft(undefined), DEFAULT_DECISION_DRAFT);
  const clean = sanitizeDecisionDraft({
    decTitle: 'Pick next\u0007focus',
    optA: '   ',
    optB: 'Deep rest',
    scoresA: { energy: 99, growth: -3, values: 4.4, reversible: 'bad' },
    scoresB: { energy: 2, growth: 5 },
  });
  assert.equal(clean.decTitle, 'Pick nextfocus');
  assert.equal(clean.optA, 'Option A');
  assert.equal(clean.optB, 'Deep rest');
  assert.deepEqual(clean.scoresA, { energy: 5, growth: 1, values: 4, reversible: 3 });
  assert.deepEqual(clean.scoresB, { energy: 2, growth: 5, values: 4, reversible: 5 });
});

test('searchCommandItems returns calm defaults on empty query and ranks matching items across hubs', () => {
  const baseInput = {
    habits: [{ id: 'h1', n: 'Morning sunlight walk', anchorCue: 'After coffee' }],
    timeBlocks: [{ id: 'b1', title: 'Write chapter draft', date: '2026-12-18', scheduledTime: '09:00', completed: false }],
    systems: [{ id: 's1', name: 'Evening shutdown loop', anchorCue: 'At 18:00' }],
    learnedItems: [{ id: 'l1', title: 'Affect labeling', takeaway: 'Naming feelings calms alarm' }],
    books: [{ id: 'bk1', title: 'Atomic Habits', author: 'James Clear' }],
    journals: [
      { id: 'j1', t: 'Grateful for a quiet rainy walk', d: '2026-12-18', folder: 'active' },
      { id: 'j2', t: 'Old hidden trash note rainy', d: '2026-12-01', folder: 'trash' },
    ],
    playbooks: LIFE_SKILL_PLAYBOOKS,
  };

  const defaults = searchCommandItems({ ...baseInput, query: '' });
  assert.ok(defaults.length >= 10);
  assert.ok(defaults.some((item) => item.id === 'act-playbook'));

  const boundaryHits = searchCommandItems({ ...baseInput, query: 'decline boundary' });
  assert.ok(boundaryHits.some((item) => item.id === 'pb-pb-say-no-warmly'));

  const journalHits = searchCommandItems({ ...baseInput, query: 'rainy' });
  assert.equal(journalHits.some((item) => item.id === 'jr-j1'), true);
  assert.equal(journalHits.some((item) => item.id === 'jr-j2'), false, 'Trashed notes must not appear in search');

  const bookHits = searchCommandItems({ ...baseInput, query: 'atomic clear' });
  assert.equal(bookHits[0]?.id, 'bk-bk1');
});
