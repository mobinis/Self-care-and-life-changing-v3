import assert from 'node:assert/strict';
import { describe, it } from 'node:test';
import {
  addOpenQuestionToPack,
  addResourceToPack,
  buildPackAuditSummary,
  buildResourceIntegritySummary,
  computeTopicGroups,
  countActiveResearchFilters,
  createEmptyResearchFilters,
  filterCuratedResources,
  filterResearchPacks,
  getResourceContextualActions,
  getResourcesForTab,
  linkEntityToResource,
  removeResourceFromPack,
  updatePackClaimStatus,
  updateResourceMetadata,
} from '../researchDiscoveryEngine';
import { searchCommandItems } from '../commandPaletteEngine';
import type { CuratedLibraryState, CuratedResourceRecord, ResearchPack } from '../../types';

function makeResource(overrides: Partial<CuratedResourceRecord> = {}): CuratedResourceRecord {
  return {
    id: 'res_1',
    title: 'Deliberate Practice Study',
    kind: 'paper',
    sourceUrl: 'https://example.org/deliberate',
    canonicalUrl: 'https://example.org/deliberate',
    author: 'A. Researcher',
    publisher: 'Journal of Skill',
    publishedDate: '2024-03-10',
    accessedDate: '2026-01-12',
    description: 'Source abstract about feedback loops.',
    domainId: 'wl_learning',
    tags: ['practice', 'feedback'],
    provenance: 'manual',
    verificationStatus: 'unverified',
    status: 'reading',
    progressPercent: 40,
    inStudyQueue: true,
    favorite: false,
    archived: false,
    userNotes: 'SECRET_PRIVATE_REFLECTION_TOKEN',
    highlights: [],
    linkedEntities: [{ type: 'domain', id: 'wl_learning', label: 'Learning' }],
    prerequisites: [],
    mergedFromIds: [],
    identifiers: {},
    extraMetadata: {},
    createdAtMs: 1000,
    updatedAtMs: 2000,
    ...overrides,
  };
}

function makePack(overrides: Partial<ResearchPack> = {}): ResearchPack {
  return {
    id: 'pack_1',
    title: 'Skill Acquisition Evidence',
    researchQuestion: 'When does feedback improve mastery?',
    scope: 'Cognitive skills',
    intendedOutcome: 'Actionable study protocol',
    date: '2026-01-12',
    tags: ['learning'],
    archived: false,
    references: [
      {
        id: 'ref_1',
        resourceId: 'res_1',
        role: 'primary',
        citationText: 'Deliberate Practice Study',
        sourceType: 'paper',
        author: 'A. Researcher',
        publisher: 'Journal of Skill',
        publishedDate: '2024-03-10',
        url: 'https://example.org/deliberate',
        identifier: null,
        evidenceNotes: '',
        userAnnotation: '',
      },
    ],
    claims: [
      {
        id: 'clm_1',
        statement: 'Immediate feedback beats delayed feedback for novices.',
        status: 'supported',
        evidenceStrength: 'moderate',
        referenceIds: ['ref_1'],
        confidenceNote: null,
        isGenerated: false,
      },
      {
        id: 'clm_2',
        statement: 'No effect found in ill-structured domains.',
        status: 'contradictory',
        evidenceStrength: 'conflicting',
        referenceIds: [],
        confidenceNote: 'Needs replication',
        isGenerated: true,
      },
    ],
    synthesis: {
      sourceFacts: 'Summarized source facts.',
      interpretation: 'Apply feedback early.',
      openQuestions: ['Does interval spacing change transfer?'],
      citationIds: ['ref_1'],
      isGenerated: true,
    },
    createdAtMs: 1000,
    updatedAtMs: 2000,
    ...overrides,
  };
}

describe('researchDiscoveryEngine', () => {
  it('enforces privacy boundary for private userNotes by default (Learn vs Vault)', () => {
    const res = makeResource();
    const pack = makePack();

    const learnSearch = filterCuratedResources(
      [res],
      [pack],
      { ...createEmptyResearchFilters('SECRET_PRIVATE_REFLECTION_TOKEN') },
      { includePrivateNotes: false }
    );
    assert.equal(learnSearch.length, 0);

    const vaultSearch = filterCuratedResources(
      [res],
      [pack],
      { ...createEmptyResearchFilters('SECRET_PRIVATE_REFLECTION_TOKEN') },
      { includePrivateNotes: true }
    );
    assert.equal(vaultSearch.length, 1);
  });

  it('filters resources across kind, domain, pack, status, source role, and broken links', () => {
    const r1 = makeResource({ id: 'res_1', kind: 'paper', domainId: 'wl_learning', status: 'reading' });
    const r2 = makeResource({
      id: 'res_2',
      title: 'Sleep Meta-Analysis',
      kind: 'article',
      domainId: 'wl_health',
      status: 'queued',
      verificationStatus: 'broken_link',
      linkedEntities: [{ type: 'domain', id: 'wl_health', label: 'Health' }],
    });
    const pack = makePack();

    assert.equal(countActiveResearchFilters(createEmptyResearchFilters()), 0);
    assert.equal(
      countActiveResearchFilters({
        query: '',
        kind: 'paper',
        domainId: 'wl_learning',
        packId: 'pack_1',
        status: 'reading',
        sourceRole: 'primary',
        onlyBrokenLinks: true,
      }),
      6
    );

    const brokenOnly = filterCuratedResources([r1, r2], [pack], {
      ...createEmptyResearchFilters(),
      onlyBrokenLinks: true,
    });
    assert.deepEqual(brokenOnly.map((r) => r.id), ['res_2']);

    const byRole = filterCuratedResources([r1, r2], [pack], {
      ...createEmptyResearchFilters(),
      sourceRole: 'primary',
    });
    assert.deepEqual(byRole.map((r) => r.id), ['res_1']);

    const byPackClaim = filterCuratedResources([r1, r2], [pack], {
      ...createEmptyResearchFilters('ill-structured'),
    });
    assert.deepEqual(byPackClaim.map((r) => r.id), ['res_1']);
  });

  it('organizes tabs and topic groups without duplicating resource IDs', () => {
    const r1 = makeResource({ id: 'res_1', status: 'reading', progressPercent: 50, createdAtMs: 100 });
    const r2 = makeResource({
      id: 'res_2',
      title: 'Needs Review Link',
      status: 'queued',
      progressPercent: null,
      inStudyQueue: true,
      favorite: true,
      classification: {
        status: 'needs_review',
        confidence: 0.72,
        confidenceTier: 'medium',
        classifierVersion: 'v1',
        origin: 'deterministic',
        rationale: 'Keyword match',
        suggestedDomainIds: ['wl_health'],
        suggestedPdDomainIds: [],
        suggestedMoneyTrackIds: [],
        suggestedTags: [],
        suggestedEntityLinks: [],
        evidence: [],
        evaluatedAtMs: 123,
      },
      createdAtMs: 300,
    });
    assert.deepEqual(getResourcesForTab([r1, r2], 'continue').map((r) => r.id), ['res_1']);
    assert.deepEqual(getResourcesForTab([r1, r2], 'recent').map((r) => r.id), ['res_2', 'res_1']);
    assert.deepEqual(getResourcesForTab([r1, r2], 'saved_for_later').map((r) => r.id), ['res_2', 'res_1']);
    assert.deepEqual(getResourcesForTab([r1, r2], 'review_queue').map((r) => r.id), ['res_2']);

    const groups = computeTopicGroups([r1, r2]);
    assert.equal(groups.length, 1);
    assert.deepEqual(groups[0].resourceIds, ['res_1', 'res_2']);
  });

  it('builds honest integrity and pack audit summaries (no fabricated metadata)', () => {
    const rSparse = makeResource({
      id: 'res_sparse',
      author: null,
      publisher: null,
      publishedDate: null,
      accessedDate: null,
      sourceUrl: null,
      canonicalUrl: null,
      verificationStatus: 'broken_link',
      generatedSummary: {
        text: 'Auto summary',
        modelOrOrigin: 'local',
        isGenerated: true,
        sourceReferenceIds: [],
        createdAtMs: 1,
      },
    });
    const pack = makePack({
      references: [
        {
          id: 'ref_s',
          resourceId: 'res_sparse',
          role: 'review',
          citationText: 'Sparse source',
          sourceType: 'note',
          author: null,
          publisher: null,
          publishedDate: null,
          url: null,
          identifier: null,
          evidenceNotes: '',
          userAnnotation: '',
        },
      ],
    });
    const integrity = buildResourceIntegritySummary(rSparse, [pack]);
    assert.equal(integrity.isBrokenLink, true);
    assert.equal(integrity.hasGeneratedSummary, true);
    assert.equal(integrity.hasUserNotes, true);
    assert.equal(integrity.publishedDate, null);
    assert.equal(integrity.accessedDate, null);
    assert.deepEqual(integrity.missingMetadata, ['author', 'publisher', 'publication date', 'source URL/file']);

    const audit = buildPackAuditSummary(pack, new Map([[rSparse.id, rSparse]]));
    assert.equal(audit.supportedCount, 1);
    assert.equal(audit.contradictoryCount, 1);
    assert.equal(audit.unsupportedClaimsCount, 1);
    assert.equal(audit.brokenSourceCount, 1);
    assert.equal(audit.missingMetadataRefCount, 1);
    assert.equal(audit.hasGeneratedSynthesis, true);

    const packsFiltered = filterResearchPacks(
      [pack],
      { ...createEmptyResearchFilters(), onlyBrokenLinks: true },
      new Map([[rSparse.id, rSparse]])
    );
    assert.equal(packsFiltered.length, 1);
  });

  it('mutates metadata, pack membership, dangling claim refs, links, and open questions immutably', () => {
    const res1 = makeResource({ id: 'res_1' });
    const res2 = makeResource({ id: 'res_2', title: 'Second Source' });
    const pack = makePack();
    const lib: CuratedLibraryState = {
      version: 1,
      resources: [res1, res2],
      researchPacks: [pack],
      mergeHistory: [],
      deletedArchive: [],
    };

    const updatedMeta = updateResourceMetadata(lib, 'res_1', {
      title: 'Updated Title',
      author: '   ',
      status: 'completed',
      progressPercent: 140,
    });
    assert.equal(updatedMeta.resources[0].title, 'Updated Title');
    assert.equal(updatedMeta.resources[0].author, null);
    assert.equal(updatedMeta.resources[0].progressPercent, 100);

    const withRes2 = addResourceToPack(updatedMeta, 'pack_1', 'res_2', 'secondary');
    assert.equal(withRes2.researchPacks[0].references.length, 2);
    // Idempotent second add
    const withRes2Again = addResourceToPack(withRes2, 'pack_1', 'res_2', 'secondary');
    assert.equal(withRes2Again.researchPacks[0].references.length, 2);

    // Removing res_1 cleans dangling referenceIds on claim clm_1
    const afterRemove = removeResourceFromPack(withRes2Again, 'pack_1', 'res_1');
    assert.equal(afterRemove.researchPacks[0].references.length, 1);
    assert.deepEqual(afterRemove.researchPacks[0].claims[0].referenceIds, []);

    const linked = linkEntityToResource(afterRemove, 'res_2', {
      type: 'roadmap_goal',
      id: 'goal_1',
      label: 'Ship Mastery',
    });
    assert.equal(linked.resources[1].linkedEntities.length, 2);

    const withQ = addOpenQuestionToPack(linked, 'pack_1', 'What about novices vs experts?');
    assert.equal(withQ.researchPacks[0].synthesis.openQuestions.length, 2);

    const claimUpdated = updatePackClaimStatus(withQ, 'pack_1', 'clm_2', 'uncertain', 'Pending review');
    assert.equal(claimUpdated.researchPacks[0].claims[1].status, 'uncertain');
    assert.equal(claimUpdated.researchPacks[0].claims[1].confidenceNote, 'Pending review');
  });

  it('returns contextual actions in commandPaletteEngine for resources and packs', () => {
    const res = makeResource({ status: 'reading' });
    const actions = getResourceContextualActions(res);
    assert.equal(actions[0].id, 'continue_learning');

    const results = searchCommandItems({
      query: 'Deliberate',
      resourceFilters: { kind: 'paper', status: 'reading' },
      habits: [],
      timeBlocks: [],
      systems: [],
      learnedItems: [],
      books: [],
      journals: [],
      playbooks: [],
      curatedResources: [
        {
          id: res.id,
          title: res.title,
          kind: res.kind,
          author: res.author,
          status: res.status,
          domainId: res.domainId,
          tags: res.tags,
          sourceRoles: ['primary'],
        },
      ],
      researchPacks: [
        {
          id: 'pack_1',
          title: 'Skill Acquisition Evidence',
          researchQuestion: 'Feedback timing',
          referenceCount: 1,
          sourceRoles: ['primary'],
        },
      ],
    });
    assert.equal(results.length, 1);
    assert.deepEqual(results[0].action, { kind: 'open_resource', resourceId: 'res_1' });
    assert.match(results[0].subtitle, /Continue learning/);
  });
});
