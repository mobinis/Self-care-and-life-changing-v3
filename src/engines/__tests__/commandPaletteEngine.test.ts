/// <reference types="node" />
import assert from 'node:assert/strict';
import test from 'node:test';
import { LIFE_SKILL_PLAYBOOKS } from '../../data/lifeSkillsPlaybook';
import { searchCommandItems, STATIC_COMMAND_ITEMS, type CommandSearchInput } from '../commandPaletteEngine';

function buildFixtureInput(overrides: Partial<CommandSearchInput> = {}): CommandSearchInput {
  return {
    query: '',
    habits: [
      { id: 'h1', n: 'Morning Sunlight', anchorCue: 'After tea' },
      { id: 'h2', n: 'Deep Reading', anchorCue: '20:30 desk lamp' },
    ],
    timeBlocks: [
      { id: 'tb1', title: 'Architecture Deep Dive', date: '2026-12-18', scheduledTime: '09:00', completed: false },
      { id: 'tb2', title: 'Weekly Review Wrap-Up', date: '2026-12-18', scheduledTime: '17:00', completed: true },
    ],
    systems: [
      { id: 'sys1', name: 'Quiet Shutdown Protocol', anchorCue: 'Desk clear + log tomorrow step' },
    ],
    learnedItems: [
      { id: 'lr1', title: 'Spaced Retrieval Curve', takeaway: 'Active recall doubles 7-day retention' },
    ],
    books: [
      { id: 'bk1', title: 'Make It Stick', author: 'Peter C. Brown' },
    ],
    journals: [
      { id: 'jr1', t: 'Active calm focus entry on writing flow', d: '2026-12-18', folder: 'active' },
      { id: 'jr2', t: 'Archived secret draft should stay hidden', d: '2026-12-17', folder: 'archived' },
    ],
    playbooks: LIFE_SKILL_PLAYBOOKS,
    ...overrides,
  };
}

test('searchCommandItems returns curated default set when query is empty or whitespace', () => {
  const res = searchCommandItems(buildFixtureInput({ query: '   ' }));
  assert.ok(res.length > 10);
  assert.ok(res.some((i) => i.group === 'Actions'));
  assert.ok(res.some((i) => i.group === 'Playbook'));
  assert.ok(res.some((i) => i.group === 'Navigate'));
  assert.equal(res.some((i) => i.group === 'Your Life'), false);
});

test('searchCommandItems ranks exact and prefix title matches ahead of subtitle or keyword matches', () => {
  const exactRes = searchCommandItems(buildFixtureInput({ query: 'Time Block — Day Canvas' }));
  assert.equal(exactRes[0]?.id, 'nav-tb-today');

  const prefixRes = searchCommandItems(buildFixtureInput({ query: 'Franklin Virtues' }));
  assert.equal(prefixRes[0]?.id, 'hub-virtues');

  const aiKeyword = searchCommandItems(buildFixtureInput({ query: 'openrouter oauth' }));
  assert.ok(aiKeyword.some((i) => i.id === 'nav-ai-hub'));
});

test('searchCommandItems finds all dynamic user entities and excludes non-active journal folders', () => {
  const habitRes = searchCommandItems(buildFixtureInput({ query: 'Morning Sunlight' }));
  assert.equal(habitRes[0]?.id, 'hab-h1');

  const blockRes = searchCommandItems(buildFixtureInput({ query: 'Architecture Deep Dive' }));
  assert.equal(blockRes[0]?.id, 'blk-tb1');
  assert.equal(blockRes[0]?.action.kind, 'route');

  const completedBlockRes = searchCommandItems(buildFixtureInput({ query: 'Weekly Review Wrap-Up' }));
  assert.ok(completedBlockRes[0]?.subtitle.includes('Completed block'));

  const systemRes = searchCommandItems(buildFixtureInput({ query: 'Quiet Shutdown Protocol' }));
  assert.equal(systemRes[0]?.id, 'sys-sys1');

  const recallRes = searchCommandItems(buildFixtureInput({ query: 'Spaced Retrieval Curve' }));
  assert.equal(recallRes[0]?.id, 'lrn-lr1');

  const bookRes = searchCommandItems(buildFixtureInput({ query: 'Make It Stick' }));
  assert.equal(bookRes[0]?.id, 'bk-bk1');

  const activeJournalRes = searchCommandItems(buildFixtureInput({ query: 'writing flow' }));
  assert.equal(activeJournalRes[0]?.id, 'jr-jr1');

  const archivedJournalRes = searchCommandItems(buildFixtureInput({ query: 'Archived secret draft' }));
  assert.equal(archivedJournalRes.length, 0);
});

test('searchCommandItems enforces limit parameter and supports multi-token AND filtering', () => {
  const multiToken = searchCommandItems(buildFixtureInput({ query: 'backup offline' }));
  assert.ok(multiToken.some((i) => i.id === 'act-backup'));

  const noMatch = searchCommandItems(buildFixtureInput({ query: 'backup nonexistenttokenxyz' }));
  assert.equal(noMatch.length, 0);

  const limited = searchCommandItems(buildFixtureInput({ query: 'a' }), 5);
  assert.ok(limited.length <= 5);
  assert.ok(STATIC_COMMAND_ITEMS.length >= 20);
});
