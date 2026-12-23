import assert from 'node:assert/strict';
import test from 'node:test';
import { createSeedState } from '../../data/seedState';
import {
  archiveResource,
  createDefaultCuratedLibraryState,
  createStableResourceId,
  findDuplicateCandidates,
  formatCitation,
  isKnownResourceKind,
  mergeResources,
  normalizeArxivId,
  normalizeCanonicalUrl,
  normalizeDoi,
  normalizeIsbn,
  normalizeResourceKind,
  projectExistingLibraryResources,
  restoreDeletedResource,
  sanitizeCuratedLibraryState,
  softDeleteResource,
  undoMerge,
  validateCuratedResource,
  validateResearchPack,
} from '../curatedResourceEngine';
import { sanitizeImportedSnapshot } from '../stateSanitizer';
import type { CuratedResourceRecord, ResearchPack } from '../../types';

function makeResource(overrides: Partial<CuratedResourceRecord> = {}): CuratedResourceRecord {
  return {
    id: overrides.id ?? createStableResourceId('res', overrides.title ?? 'Sample Article'),
    kind: overrides.kind ?? 'web_article',
    title: overrides.title ?? 'Sample Article',
    identifiers: overrides.identifiers ?? {},
    tags: overrides.tags ?? [],
    prerequisites: overrides.prerequisites ?? [],
    linkedEntities: overrides.linkedEntities ?? [],
    userNotes: overrides.userNotes ?? '',
    highlights: overrides.highlights ?? [],
    status: overrides.status ?? 'queued',
    favorite: overrides.favorite ?? false,
    inStudyQueue: overrides.inStudyQueue ?? false,
    archived: overrides.archived ?? false,
    provenance: overrides.provenance ?? 'manual',
    verificationStatus: overrides.verificationStatus ?? 'unverified',
    mergedFromIds: overrides.mergedFromIds ?? [],
    createdAtMs: overrides.createdAtMs ?? 1700000000000,
    updatedAtMs: overrides.updatedAtMs ?? 1700000000000,
    ...overrides,
  };
}

test('normalizeCanonicalUrl normalizes safe http/https URLs and rejects unsafe inputs', () => {
  assert.equal(
    normalizeCanonicalUrl('HTTPS://Example.COM:443/docs/guide/?utm_source=x&b=2&fbclid=abc&a=1#section'),
    'https://example.com/docs/guide?a=1&b=2'
  );
  assert.equal(normalizeCanonicalUrl('http://example.com:80/'), 'http://example.com/');
  assert.equal(normalizeCanonicalUrl('https://example.com/path///'), 'https://example.com/path');
  assert.equal(normalizeCanonicalUrl('javascript:alert(1)'), null);
  assert.equal(normalizeCanonicalUrl('data:text/html,<script>alert(1)</script>'), null);
  assert.equal(normalizeCanonicalUrl('file:///etc/passwd'), null);
  assert.equal(normalizeCanonicalUrl('https://user:pass@example.com/secret'), null);
  assert.equal(normalizeCanonicalUrl('https://example.com/\nfoo'), null);
  assert.equal(normalizeCanonicalUrl('https://example.com/' + 'a'.repeat(2100)), null);
});

test('DOI, ISBN, and arXiv identifier normalizers handle prefixes cleanly', () => {
  assert.equal(normalizeDoi('https://doi.org/10.1038/NATURE12345'), '10.1038/nature12345');
  assert.equal(normalizeDoi('DOI: 10.1145/3292500.3330701'), '10.1145/3292500.3330701');
  assert.equal(normalizeDoi('not-a-doi'), null);

  assert.equal(normalizeIsbn('ISBN-13: 978-0-262-03384-8'), '9780262033848');
  assert.equal(normalizeIsbn('0-306-40615-2'), '0306406152');
  assert.equal(normalizeIsbn('12345'), null);

  assert.equal(normalizeArxivId('https://arxiv.org/pdf/2301.07041v2.pdf'), '2301.07041v2');
  assert.equal(normalizeArxivId('arXiv: 1706.03762'), '1706.03762');
  assert.equal(normalizeArxivId('bad-arxiv'), null);
});

test('normalizeResourceKind preserves unknown custom types verbatim', () => {
  assert.equal(normalizeResourceKind('Official Docs'), 'official_docs');
  assert.equal(normalizeResourceKind('interactive-simulation'), 'interactive_simulation');
  assert.equal(isKnownResourceKind('official_docs'), true);
  assert.equal(isKnownResourceKind('interactive_simulation'), false);
  assert.equal(normalizeResourceKind(''), 'web_article');
});

test('formatCitation omits missing metadata instead of fabricating placeholders', () => {
  const minimal = makeResource({ id: 'min_1', title: 'Offline First Design' });
  assert.equal(formatCitation(minimal, 'plain'), 'Offline First Design');
  assert.equal(formatCitation(minimal, 'apa_like'), 'Offline First Design.');
  assert.equal(formatCitation(minimal, 'bibtex'), '@misc{offline,\n  title = {Offline First Design}\n}');

  const full = makeResource({
    id: 'full_1',
    title: 'Attention Is All You Need',
    author: 'Vaswani et al.',
    publishedDate: '2017-06-12',
    publisher: 'NeurIPS',
    identifiers: { doi: '10.48550/arXiv.1706.03762' },
    canonicalUrl: 'https://arxiv.org/abs/1706.03762',
  });
  assert.match(formatCitation(full, 'plain'), /Vaswani et al\. — \(2017-06-12\) — Attention Is All You Need — NeurIPS — DOI: 10\.48550\/arxiv\.1706\.03762/);
  assert.match(formatCitation(full, 'apa_like'), /https:\/\/doi\.org\/10\.48550\/arxiv\.1706\.03762/);
  assert.match(formatCitation(full, 'bibtex'), /year = \{2017\}/);
});

test('findDuplicateCandidates matches DOI, ISBN, arXiv, URL, and title+author while skipping archived', () => {
  const existing = [
    makeResource({ id: 'a', title: 'Paper A', identifiers: { doi: '10.1000/xyz' } }),
    makeResource({ id: 'b', title: 'Book B', identifiers: { isbn: '9780262033848' } }),
    makeResource({ id: 'c', title: 'Preprint C', identifiers: { arxivId: '2301.07041' } }),
    makeResource({ id: 'd', title: 'Docs D', canonicalUrl: 'https://example.com/docs?ref=1' }),
    makeResource({ id: 'e', title: 'Deep Work Principles', author: 'Cal Newport' }),
    makeResource({ id: 'f', title: 'Archived Match', identifiers: { doi: '10.9999/arch' }, archived: true }),
  ];

  assert.equal(
    findDuplicateCandidates(makeResource({ id: 'n1', identifiers: { doi: 'https://doi.org/10.1000/XYZ' } }), existing)[0]?.reason,
    'doi'
  );
  assert.equal(
    findDuplicateCandidates(makeResource({ id: 'n2', identifiers: { isbn: '978-0-262-03384-8' } }), existing)[0]?.reason,
    'isbn'
  );
  assert.equal(
    findDuplicateCandidates(makeResource({ id: 'n3', identifiers: { arxivId: 'arXiv:2301.07041' } }), existing)[0]?.reason,
    'arxiv'
  );
  assert.equal(
    findDuplicateCandidates(makeResource({ id: 'n4', sourceUrl: 'https://example.com/docs/?ref=1&utm_medium=email' }), existing)[0]?.reason,
    'canonical_url'
  );
  assert.equal(
    findDuplicateCandidates(makeResource({ id: 'n5', title: 'deep work principles!', author: 'cal newport' }), existing)[0]?.reason,
    'title_author'
  );
  assert.equal(
    findDuplicateCandidates(makeResource({ id: 'n6', identifiers: { doi: '10.9999/arch' } }), existing).length,
    0
  );
});

test('validation rejects malformed resources and broken research-pack claim links', () => {
  const badRes = validateCuratedResource({
    title: '  ',
    sourceUrl: 'javascript:void(0)',
    progressPercent: 150,
    durationSeconds: -10,
    pageCount: 0,
    generatedSummary: {
      text: 'Summary',
      isGenerated: false as unknown as true,
      modelOrOrigin: 'test',
      sourceReferenceIds: [],
      createdAtMs: 0,
    },
  });
  assert.equal(badRes.ok, false);
  assert.ok(badRes.errors.length >= 5);

  const badPack: ResearchPack = {
    id: 'pack_1',
    title: '',
    researchQuestion: '',
    scope: '',
    intendedOutcome: '',
    date: '2026-12-23',
    references: [{ id: 'ref_1', resourceId: '', role: 'primary', url: 'ftp://bad.host', evidenceNotes: '', userAnnotation: '' }],
    claims: [{ id: 'clm_1', statement: 'Claim', referenceIds: ['missing_ref'], evidenceStrength: 'preliminary', status: 'uncertain', isGenerated: true }],
    synthesis: { sourceFacts: '', interpretation: '', openQuestions: [], citationIds: [], isGenerated: false },
    tags: [],
    archived: false,
    createdAtMs: 0,
    updatedAtMs: 0,
  };
  const packResult = validateResearchPack(badPack);
  assert.equal(packResult.ok, false);
  assert.ok(packResult.errors.some((e) => e.includes('missing_ref')));
});

test('mergeResources is lossless and undoMerge restores both original records', () => {
  const r1 = makeResource({
    id: 'r1',
    title: 'Primary Study',
    userNotes: 'Primary note',
    tags: ['sleep'],
    highlights: [{ id: 'h1', text: 'Key finding', createdAtMs: 1 }],
    linkedEntities: [{ type: 'domain', id: 'dom_health' }],
    progressPercent: 40,
  });
  const r2 = makeResource({
    id: 'r2',
    title: 'Duplicate Study',
    author: 'Dr. Ada',
    userNotes: 'Secondary note',
    tags: ['sleep', 'recovery'],
    highlights: [
      { id: 'h2', text: 'key finding', createdAtMs: 2 },
      { id: 'h3', text: 'Second finding', createdAtMs: 3 },
    ],
    linkedEntities: [{ type: 'goal', id: 'goal_1' }],
    identifiers: { doi: '10.1000/study' },
    progressPercent: 75,
    favorite: true,
  });
  const state = {
    ...createDefaultCuratedLibraryState(),
    resources: [r1, r2],
    researchPacks: [
      {
        id: 'pack_1',
        title: 'Sleep Pack',
        researchQuestion: 'How does sleep affect recall?',
        scope: 'Adult studies',
        intendedOutcome: 'Protocol',
        date: '2026-12-23',
        references: [{ id: 'ref_s', resourceId: 'r2', role: 'primary' as const, evidenceNotes: '', userAnnotation: '' }],
        claims: [],
        synthesis: { sourceFacts: '', interpretation: '', openQuestions: [], citationIds: [], isGenerated: false },
        tags: [],
        archived: false,
        createdAtMs: 1,
        updatedAtMs: 1,
      },
    ],
  };

  const mergedOutcome = mergeResources(state, 'r1', 'r2', 5000);
  assert.ok(mergedOutcome);
  assert.equal(mergedOutcome.state.resources.length, 1);
  const merged = mergedOutcome.state.resources[0];
  assert.equal(merged.author, 'Dr. Ada');
  assert.equal(merged.identifiers.doi, '10.1000/study');
  assert.equal(merged.favorite, true);
  assert.equal(merged.progressPercent, 75);
  assert.deepEqual(merged.tags, ['sleep', 'recovery']);
  assert.equal(merged.highlights.length, 2);
  assert.equal(merged.linkedEntities.length, 2);
  assert.deepEqual(merged.mergedFromIds, ['r2']);
  assert.match(merged.userNotes, /Primary note/);
  assert.match(merged.userNotes, /Secondary note/);
  assert.equal(mergedOutcome.state.researchPacks[0].references[0].resourceId, 'r1');

  const undone = undoMerge(mergedOutcome.state, mergedOutcome.mergeRecord.mergeId);
  assert.equal(undone.resources.length, 2);
  assert.equal(undone.mergeHistory.length, 0);
  assert.ok(undone.resources.some((r) => r.id === 'r1' && r.author === undefined));
  assert.ok(undone.resources.some((r) => r.id === 'r2' && r.author === 'Dr. Ada'));
});

test('archiveResource, softDeleteResource, and restoreDeletedResource are reversible', () => {
  const initial = {
    ...createDefaultCuratedLibraryState(),
    resources: [makeResource({ id: 'res_1', title: 'To Manage', status: 'reading' })],
  };
  const archived = archiveResource(initial, 'res_1', true, 100);
  assert.equal(archived.resources[0].archived, true);
  assert.equal(archived.resources[0].status, 'archived');

  const deleted = softDeleteResource(archived, 'res_1', 200);
  assert.equal(deleted.resources.length, 0);
  assert.equal(deleted.deletedArchive.length, 1);

  const restored = restoreDeletedResource(deleted, 'res_1', 300);
  assert.equal(restored.resources.length, 1);
  assert.equal(restored.deletedArchive.length, 0);
  assert.equal(restored.resources[0].archived, false);
});

test('projectExistingLibraryResources projects existing seed stores read-only without duplicating', () => {
  const seed = createSeedState();
  const booksBefore = seed.bookResources.length;
  const videosBefore = seed.videoResources.length;
  const expsBefore = seed.explorationItems.length;
  const projected = projectExistingLibraryResources(seed);

  assert.equal(projected.filter((r) => r.legacyRef?.store === 'book').length, booksBefore);
  assert.equal(projected.filter((r) => r.legacyRef?.store === 'video').length, videosBefore);
  assert.equal(projected.filter((r) => r.legacyRef?.store === 'exploration').length, expsBefore);
  assert.equal(seed.bookResources.length, booksBefore);
  assert.equal(seed.videoResources.length, videosBefore);
  assert.equal(seed.explorationItems.length, expsBefore);
  assert.ok(projected.every((r) => r.provenance === 'legacy_adapter'));
});

test('sanitizeCuratedLibraryState strips dangerous keys, preserves unknown kinds, and enforces backup parity', () => {
  const dirty = JSON.parse(JSON.stringify({
    version: 1,
    resources: [
      {
        id: 'ok_1',
        kind: 'Field Monograph',
        title: 'Custom Kind Item',
        sourceUrl: 'javascript:alert(1)',
        canonicalUrl: 'https://example.org/mono/?utm_source=feed',
        progressPercent: 250,
        generatedSummary: { text: 'Not tagged', isGenerated: false, modelOrOrigin: 'x' },
        extraMetadata: { edition: '2nd', __proto__: { hacked: true } },
      },
      { id: '', title: 'Missing ID dropped' },
    ],
    researchPacks: [],
    mergeHistory: [],
    deletedArchive: [],
  }));
  const cleaned = sanitizeCuratedLibraryState(dirty);
  assert.equal(cleaned.resources.length, 1);
  assert.equal(cleaned.resources[0].kind, 'field_monograph');
  assert.equal(cleaned.resources[0].sourceUrl, null);
  assert.equal(cleaned.resources[0].canonicalUrl, 'https://example.org/mono');
  assert.equal(cleaned.resources[0].progressPercent, 100);
  assert.equal(cleaned.resources[0].generatedSummary, null);
  assert.equal(cleaned.resources[0].extraMetadata?.edition, '2nd');
  assert.equal(({} as Record<string, unknown>).hacked, undefined);

  // Legacy snapshot without curatedLibrary must remain undefined (no eager migration)
  const seed = createSeedState();
  delete (seed as Partial<typeof seed>).curatedLibrary;
  const legacySnap = sanitizeImportedSnapshot(JSON.stringify(seed), seed);
  assert.equal(legacySnap.ok, true);
  if (legacySnap.ok) {
    assert.equal(legacySnap.state.curatedLibrary, undefined);
  }

  // Snapshot containing curatedLibrary round-trips cleanly
  const withCurated = { ...seed, curatedLibrary: cleaned };
  const roundTrip = sanitizeImportedSnapshot(JSON.stringify(withCurated), seed);
  assert.equal(roundTrip.ok, true);
  if (roundTrip.ok) {
    assert.equal(roundTrip.state.curatedLibrary?.resources[0].kind, 'field_monograph');
  }
});
