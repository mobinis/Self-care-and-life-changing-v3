import assert from 'node:assert/strict';
import test from 'node:test';
import type { CuratedLibraryState, CuratedResourceRecord } from '../../types';
import { searchCommandItems } from '../commandPaletteEngine';
import {
  acceptClassificationSuggestion,
  applyAutoClassificationOnImport,
  buildMinimalClassificationPayload,
  CANONICAL_WL_DOMAIN_IDS,
  classifyCuratedResource,
  confirmUserClassification,
  HIGH_CONFIDENCE_THRESHOLD,
  markSourceAvailability,
  parseAndValidateAiClassificationResponse,
  reclassifyPendingResources,
  rejectClassificationSuggestion,
  unlinkEntityFromResource,
} from '../curatedResourceClassifier';
import {
  createDefaultCuratedLibraryState,
  findDuplicateCandidates,
  sanitizeCuratedLibraryState,
} from '../curatedResourceEngine';
import { commitStagedImport, stageUrlInput } from '../curatedResourceImportEngine';

function makeResource(overrides: Partial<CuratedResourceRecord> = {}): CuratedResourceRecord {
  return {
    id: overrides.id ?? 'res_test_1',
    kind: overrides.kind ?? 'web_article',
    title: overrides.title ?? 'Untitled Note',
    subtitle: overrides.subtitle ?? null,
    description: overrides.description ?? null,
    canonicalUrl: overrides.canonicalUrl ?? null,
    sourceUrl: overrides.sourceUrl ?? null,
    author: overrides.author ?? null,
    publisher: overrides.publisher ?? null,
    publishedDate: overrides.publishedDate ?? null,
    identifiers: overrides.identifiers ?? {},
    tags: overrides.tags ?? [],
    domainId: overrides.domainId ?? null,
    difficulty: overrides.difficulty ?? null,
    intendedAudience: overrides.intendedAudience ?? null,
    prerequisites: overrides.prerequisites ?? [],
    linkedEntities: overrides.linkedEntities ?? [],
    userNotes: overrides.userNotes ?? '',
    highlights: overrides.highlights ?? [],
    status: overrides.status ?? 'queued',
    favorite: overrides.favorite ?? false,
    inStudyQueue: overrides.inStudyQueue ?? true,
    archived: overrides.archived ?? false,
    provenance: overrides.provenance ?? 'manual',
    verificationStatus: overrides.verificationStatus ?? 'unverified',
    mergedFromIds: overrides.mergedFromIds ?? [],
    createdAtMs: overrides.createdAtMs ?? 1700000000000,
    updatedAtMs: overrides.updatedAtMs ?? 1700000000000,
    ...overrides,
  };
}

test('high-confidence resource auto-applies only reversible domain, tags, and link edges', () => {
  const rec = makeResource({
    id: 'res_sleep_1',
    title: 'Circadian Rhythm and Deep Sleep Recovery Guide',
    description: 'Evidence-based insomnia, melatonin timing, and wake time anchors for beginners.',
    canonicalUrl: 'https://example.org/sleep/circadian-recovery.pdf',
    tags: ['sleep', 'circadian'],
  });
  const updated = applyAutoClassificationOnImport(rec, null, [], 1700000100000);
  assert.ok(updated.classification);
  assert.equal(updated.classification.status, 'auto_applied');
  assert.ok(updated.classification.confidence >= HIGH_CONFIDENCE_THRESHOLD);
  assert.equal(updated.domainId, 'wl_sleep_recovery');
  assert.equal(updated.difficulty, 'foundations');
  assert.equal(updated.intendedAudience, 'for beginners');
  assert.ok(updated.linkedEntities.some((l) => l.type === 'domain' && l.id === 'wl_sleep_recovery'));
  assert.ok(updated.tags.includes('sleep'));
});

test('medium-confidence resource enters review queue without forcing domainId', () => {
  const rec = makeResource({
    id: 'res_med_1',
    title: 'Practical Sleep Overview',
    description: 'A short note on daily recovery.',
    tags: ['wellness'],
  });
  const cls = classifyCuratedResource(rec, null, [], 1700000100000);
  assert.equal(cls.confidenceTier, 'medium');
  assert.equal(cls.status, 'needs_review');
  const updated = applyAutoClassificationOnImport(rec, null, [], 1700000100000);
  assert.equal(updated.domainId, null);
  assert.equal(updated.linkedEntities.length, 0);
});

test('low-confidence ambiguous resource stays unclassified with null difficulty/audience', () => {
  const rec = makeResource({
    id: 'res_low_1',
    title: 'Miscellaneous Friday Links',
    description: 'Random observations collected this week.',
  });
  const updated = applyAutoClassificationOnImport(rec, null, [], 1700000100000);
  assert.ok(updated.classification);
  assert.equal(updated.classification.status, 'unclassified');
  assert.equal(updated.classification.confidenceTier, 'low');
  assert.equal(updated.domainId, null);
  assert.equal(updated.difficulty, null);
  assert.equal(updated.intendedAudience, null);
});

test('multi-domain resource links one canonical ID to multiple domains and money tracks', () => {
  const rec = makeResource({
    id: 'res_multi_1',
    title: 'Building an AI SaaS Startup: Pricing, Unit Economics, and LLM Engineering',
    description: 'Combining Python LLM APIs with SaaS pricing, CAC, LTV, and revenue strategy.',
    tags: ['ai', 'saas', 'pricing'],
  });
  const updated = applyAutoClassificationOnImport(rec, null, [], 1700000100000);
  assert.ok(updated.classification);
  assert.ok(updated.classification.suggestedDomainIds.includes('wl_digital_ai'));
  assert.ok(updated.classification.suggestedDomainIds.includes('wl_money_ventures'));
  assert.ok(updated.classification.suggestedMoneyTrackIds.includes('trk_business'));
  assert.ok(updated.linkedEntities.some((l) => l.type === 'money_track' && l.id === 'trk_business'));
  assert.ok(updated.linkedEntities.some((l) => l.type === 'domain' && l.id === 'wl_digital_ai'));
  assert.equal(updated.id, 'res_multi_1');
});

test('conservative user-entity matching links to matching roadmap goal without creating copies', () => {
  const rec = makeResource({
    id: 'res_goal_link',
    title: 'Zone 2 Aerobic Base Running Plan',
    description: 'Progressive strength and running capacity notes.',
  });
  const updated = applyAutoClassificationOnImport(
    rec,
    {
      roadmapGoals: [
        {
          id: 'goal_aerobic',
          title: 'Build Zone 2 Aerobic Base',
          domainId: 'wl_physical_vitality',
          horizon: '90d',
          why: 'Sustain daily energy',
          status: 'active',
          milestones: [],
        },
      ],
    },
    [],
    1700000100000
  );
  assert.ok(
    updated.linkedEntities.some((l) => l.type === 'roadmap_goal' && l.id === 'goal_aerobic') ||
      updated.classification?.suggestedEntityLinks.some((l) => l.id === 'goal_aerobic')
  );
});

test('findDuplicateCandidates never merges on matching title alone without matching author', () => {
  const existing = [
    makeResource({
      id: 'res_a',
      title: 'Deep Work Strategies',
      author: 'Author Alpha',
    }),
  ];
  const candidateNoAuthor = makeResource({
    id: 'res_b',
    title: 'Deep Work Strategies',
    author: null,
  });
  const candidateDiffAuthor = makeResource({
    id: 'res_c',
    title: 'Deep Work Strategies',
    author: 'Author Beta',
  });
  const candidateSameAuthor = makeResource({
    id: 'res_d',
    title: 'Deep Work Strategies',
    author: 'Author Alpha',
  });
  assert.equal(findDuplicateCandidates(candidateNoAuthor, existing).length, 0);
  assert.equal(findDuplicateCandidates(candidateDiffAuthor, existing).length, 0);
  assert.equal(findDuplicateCandidates(candidateSameAuthor, existing).length, 1);
  assert.equal(findDuplicateCandidates(candidateSameAuthor, existing)[0].reason, 'title_author');
});

test('user rejection persists correction history and suppresses rejected domain on reclassify/import', () => {
  const rec = makeResource({
    id: 'res_corr_1',
    title: 'Sleep Circadian Recovery Deep Sleep Protocol',
    canonicalUrl: 'https://example.org/sleep-protocol',
    tags: ['sleep', 'circadian'],
  });
  const autoApplied = applyAutoClassificationOnImport(rec, null, [], 1000);
  assert.equal(autoApplied.domainId, 'wl_sleep_recovery');

  const lib0: CuratedLibraryState = {
    ...createDefaultCuratedLibraryState(),
    resources: [autoApplied],
  };
  const afterReject = rejectClassificationSuggestion(lib0, 'res_corr_1', ['wl_sleep_recovery'], 2000);
  assert.equal(afterReject.resources[0].classification?.status, 'rejected');
  assert.equal(afterReject.resources[0].domainId, null);
  assert.ok((afterReject.classificationCorrections?.length ?? 0) === 1);

  // Re-running classifier with saved corrections must suppress wl_sleep_recovery.
  const freshCls = classifyCuratedResource(
    rec,
    null,
    afterReject.classificationCorrections ?? [],
    3000
  );
  assert.equal(freshCls.suggestedDomainIds.includes('wl_sleep_recovery'), false);

  // reclassifyPendingResources must NOT overwrite the rejected resource.
  const afterReclassify = reclassifyPendingResources(afterReject, null, 4000);
  assert.equal(afterReclassify.resources[0].classification?.status, 'rejected');
  assert.equal(afterReclassify.resources[0].domainId, null);
});

test('confirmed resources are protected from reclassifyPendingResources overwrite', () => {
  const rec = makeResource({
    id: 'res_conf_1',
    title: 'Budget Cashflow Guide',
    canonicalUrl: 'https://example.org/cashflow',
  });
  const lib0: CuratedLibraryState = {
    ...createDefaultCuratedLibraryState(),
    resources: [rec],
  };
  const confirmed = confirmUserClassification(lib0, 'res_conf_1', ['wl_values_purpose'], 'report', ['custom'], 2000);
  assert.equal(confirmed.resources[0].domainId, 'wl_values_purpose');
  assert.equal(confirmed.resources[0].classification?.status, 'confirmed');

  const afterReclassify = reclassifyPendingResources(confirmed, null, 3000);
  assert.equal(afterReclassify.resources[0].domainId, 'wl_values_purpose');
  assert.equal(afterReclassify.resources[0].classification?.status, 'confirmed');
  assert.equal(afterReclassify.resources[0].kind, 'report');
});

test('acceptClassificationSuggestion confirms pending item and saves correction record', () => {
  const rec = makeResource({
    id: 'res_acc_1',
    title: 'Practical Sleep Overview',
    tags: ['sleep'],
  });
  const staged = applyAutoClassificationOnImport(rec, null, [], 1000);
  const lib0: CuratedLibraryState = {
    ...createDefaultCuratedLibraryState(),
    resources: [staged],
  };
  const accepted = acceptClassificationSuggestion(lib0, 'res_acc_1', 2000);
  assert.equal(accepted.resources[0].classification?.status, 'confirmed');
  assert.equal(accepted.resources[0].domainId, 'wl_sleep_recovery');
  assert.equal(accepted.classificationCorrections?.length, 1);
});

test('buildMinimalClassificationPayload redacts private userNotes and highlights by default', () => {
  const rec = makeResource({
    title: 'Therapy Notes Reference',
    userNotes: 'PRIVATE JOURNAL CONTENT DO NOT SHARE',
    highlights: [{ id: 'h1', text: 'PRIVATE HIGHLIGHT', createdAtMs: 100 }],
  });
  const minimal = buildMinimalClassificationPayload(rec);
  assert.equal(minimal.userNotes, undefined);
  assert.equal(minimal.highlights, undefined);

  const optedIn = buildMinimalClassificationPayload(rec, true);
  assert.equal(optedIn.userNotes, 'PRIVATE JOURNAL CONTENT DO NOT SHARE');
  assert.deepEqual(optedIn.highlights, ['PRIVATE HIGHLIGHT']);
});

test('AI classification validator rejects malformed JSON and hallucinated IDs, falling back deterministically', () => {
  const fallback = classifyCuratedResource(
    makeResource({ title: 'Python LLM Engineering Guide', tags: ['ai', 'python'] }),
    null,
    [],
    1000
  );
  assert.equal(parseAndValidateAiClassificationResponse('{bad json', 'gemini', fallback, 2000), fallback);
  assert.equal(
    parseAndValidateAiClassificationResponse(
      JSON.stringify({ suggestedDomainIds: ['wl_fake_hallucinated'], confidence: 0.99 }),
      'gemini',
      fallback,
      2000
    ),
    fallback
  );
  const valid = parseAndValidateAiClassificationResponse(
    JSON.stringify({
      suggestedDomainIds: ['wl_digital_ai', 'wl_invalid_should_drop'],
      confidence: 1.5,
      rationale: 'Clear Python/LLM content.',
    }),
    'gemini',
    fallback,
    2000
  );
  assert.equal(valid.origin, 'ai:gemini');
  assert.deepEqual(valid.suggestedDomainIds, ['wl_digital_ai']);
  assert.equal(valid.confidence, 1);
  assert.ok(valid.suggestedDomainIds.every((id) => CANONICAL_WL_DOMAIN_IDS.has(id)));
});

test('markSourceAvailability and unlinkEntityFromResource preserve the canonical record', () => {
  const rec = applyAutoClassificationOnImport(
    makeResource({
      id: 'res_keep_1',
      title: 'Sleep Circadian Deep Sleep Guide',
      tags: ['sleep', 'circadian'],
    }),
    null,
    [],
    1000
  );
  let lib: CuratedLibraryState = { ...createDefaultCuratedLibraryState(), resources: [rec] };
  lib = markSourceAvailability(lib, 'res_keep_1', 'broken_link', 2000);
  assert.equal(lib.resources.length, 1);
  assert.equal(lib.resources[0].verificationStatus, 'broken_link');

  lib = unlinkEntityFromResource(lib, 'res_keep_1', 'domain', 'wl_sleep_recovery', 3000);
  assert.equal(lib.resources.length, 1);
  assert.equal(lib.resources[0].domainId, null);
  assert.equal(lib.resources[0].linkedEntities.length, 0);
});

test('commitStagedImport classifies imported URLs and sanitizer preserves classification round-trip', () => {
  const preview = stageUrlInput('https://developer.android.com/docs/kotlin-guide', {
    bookResources: [],
    videoResources: [],
    clxLibrary: undefined,
    explorationItems: [],
    curatedLibrary: createDefaultCuratedLibraryState(),
  });
  const committed = commitStagedImport(
    { curatedLibrary: createDefaultCuratedLibraryState() },
    preview,
    { targetPackMode: 'resources_only', nowMs: 5000 }
  );
  assert.equal(committed.addedCount, 1);
  const saved = committed.nextLibrary.resources[0];
  assert.ok(saved.classification);
  assert.equal(saved.classification.suggestedKind, 'official_docs');

  const withCorrection = rejectClassificationSuggestion(committed.nextLibrary, saved.id, ['wl_digital_ai'], 6000);
  const roundTripped = sanitizeCuratedLibraryState(JSON.parse(JSON.stringify(withCorrection)));
  assert.equal(roundTripped.resources[0].classification?.status, 'rejected');
  assert.equal(roundTripped.classificationCorrections?.length, 1);

  // Legacy library snapshot without classification/classificationCorrections loads safely.
  const legacy = sanitizeCuratedLibraryState({
    version: 1,
    resources: [{ id: 'legacy_1', kind: 'book', title: 'Old Saved Book' }],
    researchPacks: [],
    mergeHistory: [],
    deletedArchive: [],
  });
  assert.equal(legacy.resources.length, 1);
  assert.equal(legacy.resources[0].classification, undefined);
});

test('commandPaletteEngine exposes domain, tags, provenance, and broken-link metadata in search', () => {
  const results = searchCommandItems({
    query: 'broken link sleep',
    habits: [],
    timeBlocks: [],
    systems: [],
    learnedItems: [],
    books: [],
    journals: [],
    playbooks: [],
    curatedResources: [
      {
        id: 'res_search_1',
        title: 'Circadian Notes',
        kind: 'academic_paper',
        author: 'Dr. Rivera',
        domainId: 'wl_sleep_recovery',
        tags: ['sleep', 'circadian'],
        provenance: 'file_import',
        verificationStatus: 'broken_link',
        classificationStatus: 'auto_applied',
        linkedLabels: ['Sleep'],
      },
    ],
  });
  assert.ok(results.some((r) => r.id === 'cur-res_search_1'));
  const hit = results.find((r) => r.id === 'cur-res_search_1')!;
  assert.ok(hit.subtitle.includes('broken link'));
  assert.ok(hit.subtitle.includes('file import'));
  assert.ok(hit.subtitle.includes('sleep recovery'));
});
