import test from 'node:test';
import assert from 'node:assert/strict';
import {
  archiveJournalEntryMeta,
  buildHydratedJournalEntries,
  buildJournalLinkCandidates,
  clearJournalDraft,
  createDefaultJournalFilters,
  createPrivacyRedactedHomeSummary,
  exportJournalHubSnapshot,
  filterJournalEntries,
  hasActiveJournalFilters,
  loadJournalDraft,
  loadJournalHubStore,
  purgeJournalEntryMeta,
  resolveJournalLinks,
  restoreJournalEntryMeta,
  saveJournalDraft,
  softDeleteJournalEntryMeta,
  toLocalDateKey,
  upsertJournalEntryMetadata,
  validateAndImportJournalHubSnapshot,
  validateJournalEntryInput,
  type JournalStorageLike,
} from '../src/utils/journalHubEngine';
import type { AppState, JournalEntry } from '../src/types';

class MemoryStorage implements JournalStorageLike {
  private map = new Map<string, string>();
  public throwOnSet = false;
  getItem(key: string): string | null {
    return this.map.has(key) ? this.map.get(key)! : null;
  }
  setItem(key: string, value: string): void {
    if (this.throwOnSet) throw new Error('QuotaExceededError');
    this.map.set(key, value);
  }
  removeItem(key: string): void {
    this.map.delete(key);
  }
}

test('Journal validation rejects empty/whitespace and enforces length & Unicode safety', () => {
  const emptyRes = validateJournalEntryInput({
    title: 'Hello',
    body: '   \n\t  ',
    mood: 3,
    tags: '#focus',
  });
  assert.equal(emptyRes.valid, false);
  assert.match(emptyRes.error || '', /Please write something/i);

  const uniRes = validateJournalEntryInput({
    title: 'Café 🌱 Check-in',
    body: 'Quiet win today — stayed patient.',
    mood: 99,
    tags: 'Focus, #focus, 🌱calm',
  });
  assert.equal(uniRes.valid, true);
  assert.equal(uniRes.normalizedMood, 4);
  assert.deepEqual(uniRes.normalizedTags, ['#Focus', '#🌱calm']);

  const hugeRes = validateJournalEntryInput({
    body: 'a'.repeat(50_005),
    mood: 2,
    tags: '',
  });
  assert.equal(hugeRes.valid, false);
  assert.match(hugeRes.error || '', /too long/i);
});

test('Draft autosave persists, recovers cleanly, clears, and surfaces save errors', () => {
  const storage = new MemoryStorage();
  const saved = saveJournalDraft(
    {
      editingEntryId: null,
      title: 'Midnight draft',
      body: 'Need to pace work tomorrow',
      mood: 2,
      tagsRaw: '#sleep, #work',
      entryType: 'freewrite',
      links: [{ targetType: 'goal', targetId: 'g1', labelSnapshot: 'Run 5K' }],
    },
    storage,
    '2026-12-12T08:00:00.000Z'
  );
  assert.equal(saved.ok, true);
  assert.equal(saved.status, 'saved');

  const recovered = loadJournalDraft(storage);
  assert.ok(recovered);
  assert.equal(recovered.title, 'Midnight draft');
  assert.equal(recovered.links[0]?.targetId, 'g1');

  storage.throwOnSet = true;
  const failed = saveJournalDraft(
    {
      editingEntryId: null,
      title: 'Should fail',
      body: 'Quota full simulation',
      mood: 3,
      tagsRaw: '#test',
      entryType: 'freewrite',
      links: [],
    },
    storage
  );
  assert.equal(failed.ok, false);
  assert.equal(failed.status, 'error');

  storage.throwOnSet = false;
  assert.equal(clearJournalDraft(storage), true);
  assert.equal(loadJournalDraft(storage), null);
});

test('UTC timestamps convert accurately across timezones without off-by-one day shift', () => {
  // 2026-03-08 06:30 UTC is 2026-03-07 22:30 in America/Los_Angeles (pre-DST) and 2026-03-08 12:00 in Asia/Kolkata
  const utc = '2026-03-08T06:30:00.000Z';
  assert.equal(toLocalDateKey(utc, 'America/Los_Angeles'), '2026-03-07');
  assert.equal(toLocalDateKey(utc, 'Asia/Kolkata'), '2026-03-08');
});

test('Hydration sorts newest-first (no slice(-4) truncation) and search/filters handle punctuation, Unicode, archive & trash', () => {
  const storage = new MemoryStorage();
  const entries: JournalEntry[] = [
    { id: 'jr_1700000001000', d: '2026-12-08', m: 2, t: 'Oldest seed note', g: ['#seed'] },
    { id: 'jr_1700000002000', d: '2026-12-09', m: 3, t: 'Second reflection', g: ['#focus'] },
    { id: 'jr_1700000003000', d: '2026-12-10', m: 4, t: 'Third reflection', g: ['#calm'] },
    { id: 'jr_1700000004000', d: '2026-12-11', m: 1, t: 'Fourth reflection', g: ['#work'] },
    { id: 'jr_1700000005000', d: '2026-12-12', m: 4, t: 'Café breakthrough! 🌱 Stay steady.', g: ['#🌱growth'] },
  ];

  upsertJournalEntryMetadata(
    'jr_1700000005000',
    {
      title: 'Morning Clarity',
      entryType: 'study_note',
      links: [{ targetType: 'book', targetId: 'book_carnegie', labelSnapshot: 'How to Win Friends' }],
      createdAtUtc: '2026-12-12T08:00:00.000Z',
    },
    storage,
    '2026-12-12T08:00:00.000Z'
  );
  archiveJournalEntryMeta('jr_1700000002000', true, storage, '2026-12-12T09:00:00.000Z');
  softDeleteJournalEntryMeta('jr_1700000001000', storage, '2026-12-12T09:05:00.000Z');

  const store = loadJournalHubStore(storage);
  const hydrated = buildHydratedJournalEntries(entries, store);

  assert.equal(hydrated[0].id, 'jr_1700000005000');

  const recent = filterJournalEntries(hydrated, createDefaultJournalFilters());
  assert.equal(recent.length, 3); // 5 total - 1 archived - 1 trashed

  const searchRes = filterJournalEntries(hydrated, {
    ...createDefaultJournalFilters(),
    query: 'café breakthrough 🌱',
  });
  assert.equal(searchRes.length, 1);
  assert.equal(searchRes[0].id, 'jr_1700000005000');
  assert.equal(hasActiveJournalFilters({ ...createDefaultJournalFilters(), query: 'café' }), true);

  const linkedRes = filterJournalEntries(hydrated, {
    ...createDefaultJournalFilters(),
    view: 'linked',
    targetType: 'book',
  });
  assert.equal(linkedRes.length, 1);

  const archivedRes = filterJournalEntries(hydrated, {
    ...createDefaultJournalFilters(),
    view: 'archived',
  });
  assert.equal(archivedRes.length, 1);
  assert.equal(archivedRes[0].id, 'jr_1700000002000');

  const trashRes = filterJournalEntries(hydrated, {
    ...createDefaultJournalFilters(),
    view: 'trash',
  });
  assert.equal(trashRes.length, 1);
  assert.equal(trashRes[0].id, 'jr_1700000001000');

  // Restore trashed item back to active
  restoreJournalEntryMeta('jr_1700000001000', storage);
  const afterRestore = filterJournalEntries(
    buildHydratedJournalEntries(entries, loadJournalHubStore(storage)),
    createDefaultJournalFilters()
  );
  assert.equal(afterRestore.some(e => e.id === 'jr_1700000001000'), true);

  // Purge removes metadata cleanly
  purgeJournalEntryMeta('jr_1700000001000', storage);
  assert.equal(loadJournalHubStore(storage).metadataById['jr_1700000001000'], undefined);
});

test('ID linking resolves deleted orphan targets gracefully and Home summary exposes counts only', () => {
  const mockState = {
    connectedGoals: [{ id: 'goal_1', title: 'Complete 30-day mobility' }],
    roadmapGoals: [],
    roadmapSteps: [],
    connectedTimeBlocks: [],
    timeBlocks: [],
    bookResources: [],
    videoResources: [],
  } as unknown as AppState;

  const candidates = buildJournalLinkCandidates(mockState);
  assert.equal(candidates.length, 1);
  assert.equal(candidates[0].targetType, 'goal');

  const resolved = resolveJournalLinks(
    [
      { targetType: 'goal', targetId: 'goal_1', labelSnapshot: 'Complete 30-day mobility' },
      { targetType: 'book', targetId: 'deleted_book_id', labelSnapshot: 'Deleted Book' },
    ],
    mockState
  );
  assert.equal(resolved[0].exists, true);
  assert.equal(resolved[1].exists, false);
  assert.match(resolved[1].resolvedTitle, /Linked item removed/i);

  const summary = createPrivacyRedactedHomeSummary(
    [
      {
        id: 'jr_1',
        dateStr: '2026-12-12',
        title: 'SECRET PRIVATE TITLE',
        body: 'SECRET PRIVATE PROSE',
        mood: 3,
        tags: ['#secret'],
        entryType: 'freewrite',
        createdAtUtc: '2026-12-12T10:00:00.000Z',
        updatedAtUtc: '2026-12-12T10:00:00.000Z',
        archivedAtUtc: null,
        deletedAtUtc: null,
        links: [],
      },
    ],
    '2026-12-12'
  );
  assert.deepEqual(Object.keys(summary).sort(), ['todayCount', 'totalActiveCount']);
  assert.equal(summary.todayCount, 1);
});

test('Journal backup export/import validates checksum and rejects malformed payloads', () => {
  const storage = new MemoryStorage();
  const entries: JournalEntry[] = [
    { id: 'jr_1', d: '2026-12-12', m: 4, t: 'Backup verify note', g: ['#backup'] },
  ];
  upsertJournalEntryMetadata('jr_1', { title: 'Snapshot Test' }, storage);

  const envelope = exportJournalHubSnapshot(entries, storage, '2026-12-12T10:00:00.000Z');
  const raw = JSON.stringify(envelope);

  const badJson = validateAndImportJournalHubSnapshot('{broken json', storage);
  assert.equal(badJson.valid, false);

  const tampered = JSON.stringify({ ...envelope, entries: [] });
  const tamperedRes = validateAndImportJournalHubSnapshot(tampered, storage);
  assert.equal(tamperedRes.valid, false);
  assert.match(tamperedRes.error || '', /checksum/i);

  const targetStorage = new MemoryStorage();
  const ok = validateAndImportJournalHubSnapshot(raw, targetStorage);
  assert.equal(ok.valid, true);
  assert.equal(ok.entries?.length, 1);
  assert.equal(loadJournalHubStore(targetStorage).metadataById['jr_1']?.title, 'Snapshot Test');
});
