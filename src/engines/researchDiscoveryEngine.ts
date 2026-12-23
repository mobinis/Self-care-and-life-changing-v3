import type {
  CuratedLibraryState,
  CuratedResourceKind,
  CuratedResourceRecord,
  ResearchClaimStatus,
  ResearchPack,
  ResearchSourceRole,
  ResourceEntityLink,
  ResourceStudyStatus,
  ResourceVerificationStatus,
} from '../types';
import {
  createDefaultCuratedLibraryState,
  normalizeCanonicalUrl,
  normalizeResourceKind,
} from './curatedResourceEngine';
import { WHOLE_LIFE_DOMAINS } from './wholeLifeCatalog';

export type ResearchDiscoveryTab =
  | 'continue'
  | 'recent'
  | 'packs'
  | 'topics'
  | 'saved_for_later'
  | 'review_queue';

export type ResearchContextualActionId =
  | 'continue_learning'
  | 'review_classification'
  | 'open_resource'
  | 'open_pack'
  | 'add_to_collection';

export interface ResearchDiscoveryFilters {
  query: string;
  kind?: string | null;
  domainId?: string | null;
  packId?: string | null;
  status?: ResourceStudyStatus | null;
  sourceRole?: ResearchSourceRole | null;
  onlyBrokenLinks?: boolean;
}

export interface ResourceIntegritySummary {
  hasSourceText: boolean;
  hasUserNotes: boolean;
  hasGeneratedSummary: boolean;
  hasInferredSuggestion: boolean;
  isBrokenLink: boolean;
  missingMetadata: string[];
  memberPackIds: string[];
  publishedDate: string | null;
  accessedDate: string | null;
}

export interface PackAuditSummary {
  totalClaims: number;
  supportedCount: number;
  uncertainCount: number;
  contradictoryCount: number;
  unsupportedClaimsCount: number;
  openQuestionsCount: number;
  brokenSourceCount: number;
  missingMetadataRefCount: number;
  hasGeneratedSynthesis: boolean;
  sourceRoles: ResearchSourceRole[];
}

export interface TopicDomainGroup {
  domainId: string;
  label: string;
  resourceIds: string[];
}

export interface ResourceMetadataPatch {
  title?: string;
  author?: string | null;
  publisher?: string | null;
  publishedDate?: string | null;
  accessedDate?: string | null;
  description?: string | null;
  sourceUrl?: string | null;
  kind?: CuratedResourceKind;
  status?: ResourceStudyStatus;
  progressPercent?: number | null;
  inStudyQueue?: boolean;
  favorite?: boolean;
  tags?: string[];
  userNotes?: string;
  verificationStatus?: ResourceVerificationStatus;
}

export function createEmptyResearchFilters(query: string = ''): ResearchDiscoveryFilters {
  return {
    query,
    kind: null,
    domainId: null,
    packId: null,
    status: null,
    sourceRole: null,
    onlyBrokenLinks: false,
  };
}

export function countActiveResearchFilters(filters: ResearchDiscoveryFilters): number {
  let count = 0;
  if (filters.kind) count++;
  if (filters.domainId) count++;
  if (filters.packId) count++;
  if (filters.status) count++;
  if (filters.sourceRole) count++;
  if (filters.onlyBrokenLinks) count++;
  return count;
}

export function getResourceDomainLabel(domainId: string | null | undefined): string | null {
  if (!domainId) return null;
  return WHOLE_LIFE_DOMAINS.find((d) => d.id === domainId)?.shortTitle ?? domainId.replace(/^wl_/, '').replace(/_/g, ' ');
}

export function buildResourceIntegritySummary(
  record: CuratedResourceRecord,
  packs: ResearchPack[]
): ResourceIntegritySummary {
  const missingMetadata: string[] = [];
  if (!record.author?.trim()) missingMetadata.push('author');
  if (!record.publisher?.trim()) missingMetadata.push('publisher');
  if (!record.publishedDate?.trim()) missingMetadata.push('publication date');
  if (!record.canonicalUrl && !record.sourceUrl && !record.extraMetadata?.attachmentRef) {
    missingMetadata.push('source URL/file');
  }

  const memberPackIds = packs
    .filter((p) => !p.archived && p.references.some((ref) => ref.resourceId === record.id))
    .map((p) => p.id);

  return {
    hasSourceText: Boolean(record.description?.trim() || record.extraMetadata?.extractedText?.trim()),
    hasUserNotes: record.userNotes.trim().length > 0 || record.highlights.length > 0,
    hasGeneratedSummary: Boolean(record.generatedSummary?.isGenerated && record.generatedSummary.text.trim()),
    hasInferredSuggestion: Boolean(
      record.classification &&
        (record.classification.status === 'auto_applied' || record.classification.status === 'needs_review')
    ),
    isBrokenLink: record.verificationStatus === 'broken_link',
    missingMetadata,
    memberPackIds,
    publishedDate: record.publishedDate?.trim() || null,
    accessedDate: record.accessedDate?.trim() || null,
  };
}

export function buildPackAuditSummary(
  pack: ResearchPack,
  resourcesById: ReadonlyMap<string, CuratedResourceRecord>
): PackAuditSummary {
  let supportedCount = 0;
  let uncertainCount = 0;
  let contradictoryCount = 0;
  let unsupportedClaimsCount = 0;

  for (const claim of pack.claims) {
    if (claim.status === 'supported') supportedCount++;
    if (claim.status === 'uncertain' || claim.status === 'open_question') uncertainCount++;
    if (claim.status === 'contradictory') contradictoryCount++;
    if (claim.referenceIds.length === 0) unsupportedClaimsCount++;
  }

  let brokenSourceCount = 0;
  let missingMetadataRefCount = 0;
  const roleSet = new Set<ResearchSourceRole>();
  for (const ref of pack.references) {
    roleSet.add(ref.role);
    const linked = resourcesById.get(ref.resourceId);
    if (linked?.verificationStatus === 'broken_link') brokenSourceCount++;
    const hasAuthor = Boolean(linked?.author?.trim() || ref.author?.trim());
    const hasDate = Boolean(linked?.publishedDate?.trim() || ref.publishedDate?.trim());
    if (!hasAuthor || !hasDate) missingMetadataRefCount++;
  }

  return {
    totalClaims: pack.claims.length,
    supportedCount,
    uncertainCount,
    contradictoryCount,
    unsupportedClaimsCount,
    openQuestionsCount: pack.synthesis.openQuestions.length,
    brokenSourceCount,
    missingMetadataRefCount,
    hasGeneratedSynthesis: pack.synthesis.isGenerated === true,
    sourceRoles: Array.from(roleSet),
  };
}

export function getResourceContextualActions(record: CuratedResourceRecord): Array<{
  id: ResearchContextualActionId;
  label: string;
}> {
  const actions: Array<{ id: ResearchContextualActionId; label: string }> = [];
  if (record.classification?.status === 'needs_review') {
    actions.push({ id: 'review_classification', label: 'Review classification' });
  }
  if (record.status === 'reading' || (record.progressPercent ?? 0) > 0) {
    actions.push({ id: 'continue_learning', label: 'Continue learning' });
  } else {
    actions.push({ id: 'open_resource', label: 'Open resource' });
  }
  actions.push({ id: 'add_to_collection', label: 'Add to pack' });
  return actions;
}

export function filterCuratedResources(
  resources: CuratedResourceRecord[],
  packs: ResearchPack[],
  filters: ResearchDiscoveryFilters,
  options: { includeArchived?: boolean; includePrivateNotes?: boolean } = {}
): CuratedResourceRecord[] {
  const q = filters.query.trim().toLowerCase();
  const activePacksById = new Map(packs.filter((p) => !p.archived).map((p) => [p.id, p]));

  return resources.filter((r) => {
    if (!options.includeArchived && r.archived) return false;
    if (filters.kind && r.kind !== filters.kind) return false;
    if (filters.domainId) {
      const hasEdge = r.linkedEntities.some((l) => l.type === 'domain' && l.id === filters.domainId);
      if (r.domainId !== filters.domainId && !hasEdge) return false;
    }
    if (filters.status && r.status !== filters.status) return false;
    if (filters.onlyBrokenLinks && r.verificationStatus !== 'broken_link') return false;

    if (filters.packId) {
      const targetPack = activePacksById.get(filters.packId);
      if (!targetPack || !targetPack.references.some((ref) => ref.resourceId === r.id)) {
        return false;
      }
    }

    if (filters.sourceRole) {
      const hasRoleInAnyPack = packs.some(
        (p) =>
          !p.archived &&
          p.references.some((ref) => ref.resourceId === r.id && ref.role === filters.sourceRole)
      );
      if (!hasRoleInAnyPack) return false;
    }

    if (!q) return true;
    const domainLabel = getResourceDomainLabel(r.domainId) ?? '';
    const linkText = r.linkedEntities.map((l) => `${l.type} ${l.label ?? l.id}`).join(' ');
    const packText = packs
      .filter((p) => !p.archived && p.references.some((ref) => ref.resourceId === r.id))
      .map((p) => `${p.title} ${p.claims.map((c) => c.statement).join(' ')}`)
      .join(' ');
    const haystackParts = [
      r.title,
      r.subtitle ?? '',
      r.author ?? '',
      r.publisher ?? '',
      r.canonicalUrl ?? '',
      r.sourceUrl ?? '',
      r.description ?? '',
      r.kind.replace(/_/g, ' '),
      domainLabel,
      r.domainId ?? '',
      r.tags.join(' '),
      linkText,
      packText,
    ];
    // Strict privacy boundary: never scan private userNotes in Learn summaries unless explicitly permitted (e.g., Vault).
    if (options.includePrivateNotes) {
      haystackParts.push(r.userNotes);
      haystackParts.push(r.highlights.map((h) => h.text).join(' '));
    }
    return haystackParts.join(' ').toLowerCase().includes(q);
  });
}

export function filterResearchPacks(
  packs: ResearchPack[],
  filters: ResearchDiscoveryFilters,
  resourcesById: ReadonlyMap<string, CuratedResourceRecord>
): ResearchPack[] {
  const q = filters.query.trim().toLowerCase();
  return packs.filter((pack) => {
    if (pack.archived) return false;
    if (filters.packId && pack.id !== filters.packId) return false;
    if (filters.sourceRole && !pack.references.some((ref) => ref.role === filters.sourceRole)) {
      return false;
    }
    if (filters.domainId) {
      const hasDomainResource = pack.references.some((ref) => {
        const res = resourcesById.get(ref.resourceId);
        return (
          res &&
          (res.domainId === filters.domainId ||
            res.linkedEntities.some((l) => l.type === 'domain' && l.id === filters.domainId))
        );
      });
      if (!hasDomainResource) return false;
    }
    if (filters.onlyBrokenLinks) {
      const hasBroken = pack.references.some(
        (ref) => resourcesById.get(ref.resourceId)?.verificationStatus === 'broken_link'
      );
      if (!hasBroken) return false;
    }
    if (!q) return true;
    const refTitles = pack.references
      .map((ref) => {
        const res = resourcesById.get(ref.resourceId);
        return `${res?.title ?? ''} ${ref.citationText ?? ''} ${ref.author ?? ''}`;
      })
      .join(' ');
    return [
      pack.title,
      pack.researchQuestion,
      pack.scope,
      pack.intendedOutcome,
      pack.tags.join(' '),
      pack.claims.map((c) => c.statement).join(' '),
      pack.synthesis.openQuestions.join(' '),
      refTitles,
    ]
      .join(' ')
      .toLowerCase()
      .includes(q);
  });
}

export function getResourcesForTab(
  resources: CuratedResourceRecord[],
  tab: ResearchDiscoveryTab
): CuratedResourceRecord[] {
  const active = resources.filter((r) => !r.archived);
  switch (tab) {
    case 'continue':
      return [...active]
        .filter((r) => r.status === 'reading' || ((r.progressPercent ?? 0) > 0 && (r.progressPercent ?? 0) < 100))
        .sort((a, b) => b.updatedAtMs - a.updatedAtMs);
    case 'recent':
      return [...active].sort((a, b) => b.createdAtMs - a.createdAtMs || b.updatedAtMs - a.updatedAtMs);
    case 'saved_for_later':
      return [...active]
        .filter((r) => r.inStudyQueue || r.favorite || r.status === 'queued')
        .sort((a, b) => Number(b.favorite) - Number(a.favorite) || b.updatedAtMs - a.updatedAtMs);
    case 'review_queue':
      return [...active]
        .filter((r) => r.classification?.status === 'needs_review')
        .sort((a, b) => (b.classification?.confidence ?? 0) - (a.classification?.confidence ?? 0));
    case 'topics':
    case 'packs':
      return [...active].sort((a, b) => b.updatedAtMs - a.updatedAtMs);
  }
}

export function computeTopicGroups(resources: CuratedResourceRecord[]): TopicDomainGroup[] {
  const buckets = new Map<string, string[]>();
  for (const r of resources) {
    if (r.archived) continue;
    const domainIds = new Set<string>();
    if (r.domainId) domainIds.add(r.domainId);
    for (const l of r.linkedEntities) {
      if (l.type === 'domain' && l.id) domainIds.add(l.id);
    }
    if (domainIds.size === 0) domainIds.add('unassigned');
    for (const id of domainIds) {
      const list = buckets.get(id) ?? [];
      list.push(r.id);
      buckets.set(id, list);
    }
  }
  return Array.from(buckets.entries())
    .map(([domainId, resourceIds]) => ({
      domainId,
      label: domainId === 'unassigned' ? 'Unassigned / General' : getResourceDomainLabel(domainId) ?? domainId,
      resourceIds,
    }))
    .sort((a, b) => {
      if (a.domainId === 'unassigned') return 1;
      if (b.domainId === 'unassigned') return -1;
      return b.resourceIds.length - a.resourceIds.length || a.label.localeCompare(b.label);
    });
}

export function updateResourceMetadata(
  library: CuratedLibraryState | null | undefined,
  resourceId: string,
  patch: ResourceMetadataPatch,
  nowMs: number = Date.now()
): CuratedLibraryState {
  const base = library ?? createDefaultCuratedLibraryState();
  return {
    ...base,
    resources: base.resources.map((r) => {
      if (r.id !== resourceId) return r;
      const nextTitle = patch.title !== undefined ? patch.title.trim() || r.title : r.title;
      const safeSourceUrl =
        patch.sourceUrl !== undefined
          ? patch.sourceUrl
            ? normalizeCanonicalUrl(patch.sourceUrl) ?? r.sourceUrl ?? null
            : null
          : r.sourceUrl ?? null;
      const nextCanonicalUrl =
        patch.sourceUrl !== undefined && patch.sourceUrl
          ? normalizeCanonicalUrl(patch.sourceUrl) ?? r.canonicalUrl ?? null
          : r.canonicalUrl ?? null;
      const nextProgress =
        patch.progressPercent !== undefined
          ? patch.progressPercent === null
            ? null
            : Math.max(0, Math.min(100, Math.round(patch.progressPercent)))
          : r.progressPercent ?? null;
      return {
        ...r,
        title: nextTitle.slice(0, 400),
        author: patch.author !== undefined ? (patch.author?.trim() || null) : r.author ?? null,
        publisher: patch.publisher !== undefined ? (patch.publisher?.trim() || null) : r.publisher ?? null,
        publishedDate: patch.publishedDate !== undefined ? (patch.publishedDate?.trim() || null) : r.publishedDate ?? null,
        accessedDate: patch.accessedDate !== undefined ? (patch.accessedDate?.trim() || null) : r.accessedDate ?? null,
        description: patch.description !== undefined ? (patch.description?.trim() || null) : r.description ?? null,
        sourceUrl: safeSourceUrl,
        canonicalUrl: nextCanonicalUrl,
        kind: patch.kind ? normalizeResourceKind(patch.kind) : r.kind,
        status: patch.status ?? r.status,
        progressPercent: nextProgress,
        inStudyQueue: patch.inStudyQueue ?? r.inStudyQueue,
        favorite: patch.favorite ?? r.favorite,
        tags: patch.tags ? Array.from(new Set(patch.tags.map((t) => t.trim()).filter(Boolean))).slice(0, 32) : r.tags,
        userNotes: patch.userNotes !== undefined ? patch.userNotes.slice(0, 20000) : r.userNotes,
        verificationStatus: patch.verificationStatus ?? r.verificationStatus,
        updatedAtMs: nowMs,
      };
    }),
  };
}

export function addResourceToPack(
  library: CuratedLibraryState | null | undefined,
  packId: string,
  resourceId: string,
  role: ResearchSourceRole = 'secondary',
  nowMs: number = Date.now()
): CuratedLibraryState {
  const base = library ?? createDefaultCuratedLibraryState();
  const resource = base.resources.find((r) => r.id === resourceId);
  if (!resource) return base;
  return {
    ...base,
    researchPacks: base.researchPacks.map((pack) => {
      if (pack.id !== packId) return pack;
      if (pack.references.some((ref) => ref.resourceId === resourceId)) return pack;
      const newRefId = `ref_${packId}_${resourceId}`.slice(0, 128);
      return {
        ...pack,
        references: [
          ...pack.references,
          {
            id: newRefId,
            resourceId: resource.id,
            role,
            citationText: resource.title,
            sourceType: resource.kind,
            author: resource.author ?? null,
            publisher: resource.publisher ?? null,
            publishedDate: resource.publishedDate ?? null,
            url: resource.canonicalUrl ?? resource.sourceUrl ?? null,
            identifier: resource.identifiers.doi ?? resource.identifiers.isbn ?? resource.identifiers.arxivId ?? null,
            evidenceNotes: '',
            userAnnotation: '',
          },
        ],
        updatedAtMs: nowMs,
      };
    }),
  };
}

export function removeResourceFromPack(
  library: CuratedLibraryState | null | undefined,
  packId: string,
  resourceId: string,
  nowMs: number = Date.now()
): CuratedLibraryState {
  const base = library ?? createDefaultCuratedLibraryState();
  return {
    ...base,
    researchPacks: base.researchPacks.map((pack) => {
      if (pack.id !== packId) return pack;
      const removedRefIds = new Set(
        pack.references.filter((ref) => ref.resourceId === resourceId).map((ref) => ref.id)
      );
      if (removedRefIds.size === 0) return pack;
      return {
        ...pack,
        references: pack.references.filter((ref) => ref.resourceId !== resourceId),
        claims: pack.claims.map((claim) => ({
          ...claim,
          referenceIds: claim.referenceIds.filter((rid) => !removedRefIds.has(rid)),
        })),
        updatedAtMs: nowMs,
      };
    }),
  };
}

export function linkEntityToResource(
  library: CuratedLibraryState | null | undefined,
  resourceId: string,
  link: ResourceEntityLink,
  nowMs: number = Date.now()
): CuratedLibraryState {
  const base = library ?? createDefaultCuratedLibraryState();
  if (!link.type.trim() || !link.id.trim()) return base;
  return {
    ...base,
    resources: base.resources.map((r) => {
      if (r.id !== resourceId) return r;
      const exists = r.linkedEntities.some((l) => l.type === link.type && l.id === link.id);
      const nextLinks = exists ? r.linkedEntities : [...r.linkedEntities, link];
      const nextDomainId = link.type === 'domain' && !r.domainId ? link.id : r.domainId ?? null;
      return { ...r, domainId: nextDomainId, linkedEntities: nextLinks, updatedAtMs: nowMs };
    }),
  };
}

export function addOpenQuestionToPack(
  library: CuratedLibraryState | null | undefined,
  packId: string,
  question: string,
  nowMs: number = Date.now()
): CuratedLibraryState {
  const trimmed = question.trim();
  if (!trimmed) return library ?? createDefaultCuratedLibraryState();
  const base = library ?? createDefaultCuratedLibraryState();
  return {
    ...base,
    researchPacks: base.researchPacks.map((pack) => {
      if (pack.id !== packId) return pack;
      if (pack.synthesis.openQuestions.includes(trimmed)) return pack;
      return {
        ...pack,
        synthesis: {
          ...pack.synthesis,
          openQuestions: [...pack.synthesis.openQuestions, trimmed.slice(0, 500)],
        },
        updatedAtMs: nowMs,
      };
    }),
  };
}

export function updatePackClaimStatus(
  library: CuratedLibraryState | null | undefined,
  packId: string,
  claimId: string,
  status: ResearchClaimStatus,
  confidenceNote?: string | null,
  nowMs: number = Date.now()
): CuratedLibraryState {
  const base = library ?? createDefaultCuratedLibraryState();
  return {
    ...base,
    researchPacks: base.researchPacks.map((pack) => {
      if (pack.id !== packId) return pack;
      return {
        ...pack,
        claims: pack.claims.map((claim) =>
          claim.id === claimId
            ? {
                ...claim,
                status,
                ...(confidenceNote !== undefined ? { confidenceNote: confidenceNote?.trim() || null } : {}),
              }
            : claim
        ),
        updatedAtMs: nowMs,
      };
    }),
  };
}
