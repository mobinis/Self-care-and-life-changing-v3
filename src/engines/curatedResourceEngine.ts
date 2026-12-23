import type {
  AppState,
  ClassificationConfidenceTier,
  ClassificationCorrectionRecord,
  ClassificationEvidence,
  ClassificationStatus,
  CuratedLibraryState,
  CuratedMergeUndoRecord,
  CuratedResourceKind,
  CuratedResourceRecord,
  KnownCuratedResourceKind,
  ResearchClaim,
  ResearchClaimStatus,
  ResearchEvidenceStrength,
  ResearchPack,
  ResearchPackReference,
  ResearchSourceRole,
  ResourceClassificationState,
  ResourceDifficulty,
  ResourceEntityLink,
  ResourceHighlight,
  ResourceIdentifiers,
  ResourceProvenanceKind,
  ResourceStudyStatus,
  ResourceVerificationStatus,
} from '../types';

export const KNOWN_RESOURCE_KINDS: readonly KnownCuratedResourceKind[] = [
  'web_article',
  'official_docs',
  'academic_paper',
  'book',
  'book_chapter',
  'course',
  'tutorial',
  'video',
  'podcast',
  'dataset',
  'tool',
  'report',
  'pdf',
  'ebook',
  'research_note',
  'curated_collection',
] as const;

const KNOWN_KIND_SET = new Set<string>(KNOWN_RESOURCE_KINDS);

const TRACKING_QUERY_PARAMS = new Set([
  'fbclid',
  'gclid',
  'dclid',
  'yclid',
  'msclkid',
  'mc_cid',
  'mc_eid',
  'igshid',
  'ref_src',
  'ref_url',
  'mkt_tok',
]);

const VALID_STATUSES = new Set<ResourceStudyStatus>(['queued', 'reading', 'paused', 'completed', 'archived']);
const VALID_DIFFICULTIES = new Set<ResourceDifficulty>(['foundations', 'intermediate', 'advanced']);
const VALID_PROVENANCES = new Set<ResourceProvenanceKind>([
  'manual',
  'android_share',
  'browser_share',
  'deep_research_pack',
  'file_import',
  'ai_suggestion',
  'legacy_adapter',
]);
const VALID_VERIFICATIONS = new Set<ResourceVerificationStatus>([
  'unverified',
  'verified_by_user',
  'metadata_fetched',
  'broken_link',
]);
const VALID_SOURCE_ROLES = new Set<ResearchSourceRole>([
  'primary',
  'secondary',
  'review',
  'opinion',
  'documentation',
  'data',
]);
const VALID_EVIDENCE_STRENGTHS = new Set<ResearchEvidenceStrength>([
  'unknown',
  'preliminary',
  'moderate',
  'strong',
  'conflicting',
]);
const VALID_CLAIM_STATUSES = new Set<ResearchClaimStatus>([
  'supported',
  'uncertain',
  'contradictory',
  'open_question',
]);

const DANGEROUS_KEYS = new Set(['__proto__', 'constructor', 'prototype']);
const MAX_URL_LENGTH = 2048;
const MAX_RESOURCES = 5000;
const MAX_PACKS = 500;
const MAX_MERGE_HISTORY = 100;
const MAX_DELETED_ARCHIVE = 500;

export function createDefaultCuratedLibraryState(): CuratedLibraryState {
  return {
    version: 1,
    resources: [],
    researchPacks: [],
    mergeHistory: [],
    deletedArchive: [],
  };
}

/**
 * Extensible resource-kind normalizer: trims, lowercases, replaces whitespace/hyphens with `_`,
 * and PRESERVES unknown future types verbatim instead of coercing them to `web_article`.
 */
export function normalizeResourceKind(raw: string | null | undefined): CuratedResourceKind {
  if (!raw || typeof raw !== 'string') return 'web_article';
  const cleaned = raw
    .trim()
    .toLowerCase()
    .replace(/[\s-]+/g, '_')
    .replace(/[^a-z0-9_]/g, '')
    .slice(0, 64);
  return cleaned || 'web_article';
}

export function isKnownResourceKind(kind: string): kind is KnownCuratedResourceKind {
  return KNOWN_KIND_SET.has(kind);
}

/**
 * Strict http/https canonical URL normalizer.
 * - Rejects javascript:, data:, file:, ftp:, embedded credentials, control chars, >2048 chars.
 * - Lowercases scheme & hostname, removes default :80/:443 ports, strips #fragment.
 * - Strips known tracking params (utm_*, fbclid, gclid, etc.) and sorts remaining query keys.
 * - Trims trailing slash on non-root paths.
 */
export function normalizeCanonicalUrl(rawUrl: string | null | undefined): string | null {
  if (!rawUrl || typeof rawUrl !== 'string') return null;
  const trimmed = rawUrl.trim();
  if (!trimmed || trimmed.length > MAX_URL_LENGTH) return null;
  if (/[\u0000-\u001F\u007F]/.test(trimmed)) return null;

  let parsed: URL;
  try {
    parsed = new URL(trimmed);
  } catch {
    return null;
  }

  const scheme = parsed.protocol.toLowerCase();
  if (scheme !== 'https:' && scheme !== 'http:') return null;
  if (parsed.username || parsed.password) return null;
  const host = parsed.hostname.toLowerCase();
  if (host.length < 2 || /\s/.test(host)) return null;

  parsed.protocol = scheme;
  parsed.hostname = host;
  if ((scheme === 'https:' && parsed.port === '443') || (scheme === 'http:' && parsed.port === '80')) {
    parsed.port = '';
  }
  parsed.hash = '';

  const kept: Array<[string, string]> = [];
  parsed.searchParams.forEach((value, key) => {
    const lk = key.toLowerCase();
    if (lk.startsWith('utm_') || TRACKING_QUERY_PARAMS.has(lk)) return;
    kept.push([key, value]);
  });
  kept.sort((a, b) => (a[0] === b[0] ? a[1].localeCompare(b[1]) : a[0].localeCompare(b[0])));
  parsed.search = '';
  for (const [k, v] of kept) {
    parsed.searchParams.append(k, v);
  }

  if (parsed.pathname.length > 1 && parsed.pathname.endsWith('/')) {
    parsed.pathname = parsed.pathname.replace(/\/+$/, '');
  }

  return parsed.toString();
}

export function normalizeDoi(raw: string | null | undefined): string | null {
  if (!raw || typeof raw !== 'string') return null;
  const cleaned = raw
    .trim()
    .replace(/^https?:\/\/(dx\.)?doi\.org\//i, '')
    .replace(/^doi:\s*/i, '')
    .trim()
    .toLowerCase();
  return /^10\.\d{4,9}\/\S+$/.test(cleaned) ? cleaned : null;
}

export function normalizeIsbn(raw: string | null | undefined): string | null {
  if (!raw || typeof raw !== 'string') return null;
  const cleaned = raw.trim().replace(/^isbn(?:[-\s]?(?:10|13))?[:\s-]*/i, '').replace(/[\s-]+/g, '').toUpperCase();
  return /^(\d{9}[\dX]|\d{13})$/.test(cleaned) ? cleaned : null;
}

export function normalizeArxivId(raw: string | null | undefined): string | null {
  if (!raw || typeof raw !== 'string') return null;
  const cleaned = raw
    .trim()
    .replace(/^https?:\/\/arxiv\.org\/(abs|pdf)\//i, '')
    .replace(/^arxiv:\s*/i, '')
    .replace(/\.pdf$/i, '')
    .trim()
    .toLowerCase();
  return /^(\d{4}\.\d{4,5}(v\d+)?|[a-z-]+(\.[a-z-]+)?\/\d{7}(v\d+)?)$/.test(cleaned) ? cleaned : null;
}

export function normalizeStableTitleKey(title: string | null | undefined): string {
  if (!title || typeof title !== 'string') return '';
  return title
    .toLowerCase()
    .replace(/[^a-z0-9\s]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

export function createStableResourceId(seedPrefix: string, seedValue: string): string {
  const cleanPrefix = seedPrefix.replace(/[^a-z0-9_]/gi, '').toLowerCase() || 'res';
  const input = seedValue.trim() || `${Date.now()}`;
  // Deterministic FNV-1a 32-bit hash for reproducible, collision-resistant local IDs
  let hash = 0x811c9dc5;
  for (let i = 0; i < input.length; i++) {
    hash ^= input.charCodeAt(i);
    hash = Math.imul(hash, 0x01000193);
  }
  const hex = (hash >>> 0).toString(16).padStart(8, '0');
  const slug = normalizeStableTitleKey(input).replace(/\s+/g, '_').slice(0, 24) || 'item';
  return `${cleanPrefix}_${slug}_${hex}`;
}

export interface DuplicateCandidateMatch {
  existingId: string;
  reason: 'doi' | 'isbn' | 'arxiv' | 'canonical_url' | 'title_author';
  confidence: 'exact' | 'high';
}

export function findDuplicateCandidates(
  candidate: Pick<CuratedResourceRecord, 'id' | 'title' | 'author' | 'canonicalUrl' | 'sourceUrl' | 'identifiers'>,
  existing: readonly CuratedResourceRecord[]
): DuplicateCandidateMatch[] {
  const matches: DuplicateCandidateMatch[] = [];
  const candDoi = normalizeDoi(candidate.identifiers?.doi);
  const candIsbn = normalizeIsbn(candidate.identifiers?.isbn);
  const candArxiv = normalizeArxivId(candidate.identifiers?.arxivId);
  const candUrl = normalizeCanonicalUrl(candidate.canonicalUrl ?? candidate.sourceUrl);
  const candTitle = normalizeStableTitleKey(candidate.title);
  const candAuthor = normalizeStableTitleKey(candidate.author);

  for (const item of existing) {
    if (item.id === candidate.id || item.archived) continue;
    const itemDoi = normalizeDoi(item.identifiers?.doi);
    if (candDoi && itemDoi && candDoi === itemDoi) {
      matches.push({ existingId: item.id, reason: 'doi', confidence: 'exact' });
      continue;
    }
    const itemIsbn = normalizeIsbn(item.identifiers?.isbn);
    if (candIsbn && itemIsbn && candIsbn === itemIsbn) {
      matches.push({ existingId: item.id, reason: 'isbn', confidence: 'exact' });
      continue;
    }
    const itemArxiv = normalizeArxivId(item.identifiers?.arxivId);
    if (candArxiv && itemArxiv && candArxiv === itemArxiv) {
      matches.push({ existingId: item.id, reason: 'arxiv', confidence: 'exact' });
      continue;
    }
    const itemUrl = normalizeCanonicalUrl(item.canonicalUrl ?? item.sourceUrl);
    if (candUrl && itemUrl && candUrl === itemUrl) {
      matches.push({ existingId: item.id, reason: 'canonical_url', confidence: 'exact' });
      continue;
    }
    const itemTitle = normalizeStableTitleKey(item.title);
    const itemAuthor = normalizeStableTitleKey(item.author);
    if (candTitle.length >= 6 && candAuthor.length >= 3 && candTitle === itemTitle && candAuthor === itemAuthor) {
      matches.push({ existingId: item.id, reason: 'title_author', confidence: 'high' });
    }
  }
  return matches;
}

export interface ValidationOutcome {
  ok: boolean;
  errors: string[];
}

export function validateCuratedResource(record: Partial<CuratedResourceRecord>): ValidationOutcome {
  const errors: string[] = [];
  if (!record.title || !record.title.trim()) {
    errors.push('Resource title is required.');
  }
  if (record.sourceUrl && record.sourceUrl.trim() && !normalizeCanonicalUrl(record.sourceUrl)) {
    errors.push('Source URL must be a valid http:// or https:// URL without credentials or control characters.');
  }
  if (record.canonicalUrl && record.canonicalUrl.trim() && !normalizeCanonicalUrl(record.canonicalUrl)) {
    errors.push('Canonical URL must be a valid http:// or https:// URL.');
  }
  if (record.thumbnailUrl && record.thumbnailUrl.trim() && !normalizeCanonicalUrl(record.thumbnailUrl)) {
    errors.push('Thumbnail URL must be a valid http:// or https:// URL.');
  }
  if (record.progressPercent !== null && record.progressPercent !== undefined) {
    if (!Number.isFinite(record.progressPercent) || record.progressPercent < 0 || record.progressPercent > 100) {
      errors.push('Progress percentage must be between 0 and 100.');
    }
  }
  if (record.durationSeconds !== null && record.durationSeconds !== undefined) {
    if (!Number.isFinite(record.durationSeconds) || record.durationSeconds < 0) {
      errors.push('Duration cannot be negative.');
    }
  }
  if (record.pageCount !== null && record.pageCount !== undefined) {
    if (!Number.isFinite(record.pageCount) || record.pageCount < 1) {
      errors.push('Page count must be at least 1.');
    }
  }
  if (record.generatedSummary && !record.generatedSummary.isGenerated) {
    errors.push('Generated summaries must explicitly set isGenerated=true.');
  }
  return { ok: errors.length === 0, errors };
}

export function validateResearchPack(pack: Partial<ResearchPack>): ValidationOutcome {
  const errors: string[] = [];
  if (!pack.title || !pack.title.trim()) {
    errors.push('Research pack title is required.');
  }
  if (!pack.researchQuestion || !pack.researchQuestion.trim()) {
    errors.push('Research question or subject is required.');
  }
  const refIds = new Set((pack.references ?? []).map((r) => r.id));
  for (const ref of pack.references ?? []) {
    if (!ref.resourceId || !ref.resourceId.trim()) {
      errors.push(`Reference ${ref.id} must link to a stable resourceId.`);
    }
    if (ref.url && ref.url.trim() && !normalizeCanonicalUrl(ref.url)) {
      errors.push(`Reference ${ref.id} has an invalid or unsafe URL.`);
    }
  }
  for (const claim of pack.claims ?? []) {
    if (!claim.statement || !claim.statement.trim()) {
      errors.push(`Claim ${claim.id} statement cannot be empty.`);
    }
    for (const rid of claim.referenceIds ?? []) {
      if (!refIds.has(rid)) {
        errors.push(`Claim ${claim.id} references unknown reference ID "${rid}".`);
      }
    }
  }
  return { ok: errors.length === 0, errors };
}

/**
 * Formats citations honestly: omits unknown author/date/publisher/URL instead of fabricating placeholders.
 */
export function formatCitation(
  record: Pick<CuratedResourceRecord, 'id' | 'title' | 'author' | 'publisher' | 'publishedDate' | 'canonicalUrl' | 'sourceUrl' | 'identifiers'>,
  style: 'plain' | 'apa_like' | 'bibtex' = 'plain'
): string {
  const title = record.title.trim();
  const author = record.author?.trim() || null;
  const date = record.publishedDate?.trim() || null;
  const publisher = record.publisher?.trim() || null;
  const url = normalizeCanonicalUrl(record.canonicalUrl ?? record.sourceUrl);
  const doi = normalizeDoi(record.identifiers?.doi);

  if (style === 'bibtex') {
    const keyBase = `${(author ?? title).split(/\s+/)[0] ?? 'ref'}${(date ?? '').slice(0, 4)}`
      .toLowerCase()
      .replace(/[^a-z0-9]/g, '') || record.id.replace(/[^a-z0-9]/g, '');
    const fields: string[] = [`  title = {${title}}`];
    if (author) fields.push(`  author = {${author}}`);
    if (date && /^\d{4}/.test(date)) fields.push(`  year = {${date.slice(0, 4)}}`);
    if (publisher) fields.push(`  publisher = {${publisher}}`);
    if (doi) fields.push(`  doi = {${doi}}`);
    if (url) fields.push(`  url = {${url}}`);
    return `@misc{${keyBase},\n${fields.join(',\n')}\n}`;
  }

  if (style === 'apa_like') {
    const parts: string[] = [];
    if (author) parts.push(`${author}.`);
    if (date) parts.push(`(${date}).`);
    parts.push(`${title}.`);
    if (publisher) parts.push(`${publisher}.`);
    if (doi) parts.push(`https://doi.org/${doi}`);
    else if (url) parts.push(url);
    return parts.join(' ');
  }

  const parts: string[] = [];
  if (author) parts.push(author);
  if (date) parts.push(`(${date})`);
  parts.push(title);
  if (publisher) parts.push(publisher);
  if (doi) parts.push(`DOI: ${doi}`);
  else if (url) parts.push(url);
  return parts.join(' — ');
}

function dedupeStrings(items: readonly string[]): string[] {
  const seen = new Set<string>();
  const out: string[] = [];
  for (const raw of items) {
    const trimmed = raw.trim();
    const key = trimmed.toLowerCase();
    if (!trimmed || seen.has(key)) continue;
    seen.add(key);
    out.push(trimmed);
  }
  return out;
}

export function mergeResources(
  state: CuratedLibraryState,
  primaryId: string,
  secondaryId: string,
  nowMs: number = Date.now()
): { state: CuratedLibraryState; mergeRecord: CuratedMergeUndoRecord } | null {
  if (primaryId === secondaryId) return null;
  const primary = state.resources.find((r) => r.id === primaryId);
  const secondary = state.resources.find((r) => r.id === secondaryId);
  if (!primary || !secondary) return null;

  const mergeId = createStableResourceId('merge', `${primaryId}_${secondaryId}_${nowMs}`);
  const mergedNotes = [primary.userNotes.trim(), secondary.userNotes.trim()].filter(Boolean).join('\n\n---\n\n');
  const seenLinks = new Set(primary.linkedEntities.map((l) => `${l.type}:${l.id}`));
  const mergedLinks: ResourceEntityLink[] = [
    ...primary.linkedEntities,
    ...secondary.linkedEntities.filter((l) => {
      const k = `${l.type}:${l.id}`;
      if (seenLinks.has(k)) return false;
      seenLinks.add(k);
      return true;
    }),
  ];
  const seenHighlights = new Set(primary.highlights.map((h) => h.text.trim().toLowerCase()));
  const mergedHighlights: ResourceHighlight[] = [
    ...primary.highlights,
    ...secondary.highlights.filter((h) => {
      const k = h.text.trim().toLowerCase();
      if (seenHighlights.has(k)) return false;
      seenHighlights.add(k);
      return true;
    }),
  ];

  const merged: CuratedResourceRecord = {
    ...primary,
    subtitle: primary.subtitle ?? secondary.subtitle ?? null,
    description: primary.description ?? secondary.description ?? null,
    canonicalUrl: primary.canonicalUrl ?? secondary.canonicalUrl ?? null,
    sourceUrl: primary.sourceUrl ?? secondary.sourceUrl ?? null,
    author: primary.author ?? secondary.author ?? null,
    publisher: primary.publisher ?? secondary.publisher ?? null,
    publishedDate: primary.publishedDate ?? secondary.publishedDate ?? null,
    accessedDate: primary.accessedDate ?? secondary.accessedDate ?? null,
    language: primary.language ?? secondary.language ?? null,
    durationSeconds: primary.durationSeconds ?? secondary.durationSeconds ?? null,
    pageCount: primary.pageCount ?? secondary.pageCount ?? null,
    format: primary.format ?? secondary.format ?? null,
    sourceIdentity: primary.sourceIdentity ?? secondary.sourceIdentity ?? null,
    thumbnailUrl: primary.thumbnailUrl ?? secondary.thumbnailUrl ?? null,
    identifiers: {
      doi: primary.identifiers.doi ?? secondary.identifiers.doi ?? null,
      isbn: primary.identifiers.isbn ?? secondary.identifiers.isbn ?? null,
      arxivId: primary.identifiers.arxivId ?? secondary.identifiers.arxivId ?? null,
      pmid: primary.identifiers.pmid ?? secondary.identifiers.pmid ?? null,
      other: { ...(secondary.identifiers.other ?? {}), ...(primary.identifiers.other ?? {}) },
    },
    tags: dedupeStrings([...primary.tags, ...secondary.tags]),
    prerequisites: dedupeStrings([...primary.prerequisites, ...secondary.prerequisites]),
    linkedEntities: mergedLinks,
    userNotes: mergedNotes,
    highlights: mergedHighlights,
    favorite: primary.favorite || secondary.favorite,
    inStudyQueue: primary.inStudyQueue || secondary.inStudyQueue,
    progressPercent: Math.max(primary.progressPercent ?? 0, secondary.progressPercent ?? 0) || primary.progressPercent || secondary.progressPercent || null,
    mergedFromIds: dedupeStrings([...primary.mergedFromIds, secondary.id, ...secondary.mergedFromIds]),
    extraMetadata: { ...(secondary.extraMetadata ?? {}), ...(primary.extraMetadata ?? {}) },
    updatedAtMs: nowMs,
  };

  const mergeRecord: CuratedMergeUndoRecord = {
    mergeId,
    primaryId,
    secondaryId,
    primaryBefore: structuredClone(primary),
    secondaryBefore: structuredClone(secondary),
    mergedAtMs: nowMs,
  };

  const updatedPacks = state.researchPacks.map((pack) => ({
    ...pack,
    references: pack.references.map((ref) =>
      ref.resourceId === secondaryId ? { ...ref, resourceId: primaryId } : ref
    ),
  }));

  return {
    mergeRecord,
    state: {
      ...state,
      resources: state.resources.filter((r) => r.id !== secondaryId).map((r) => (r.id === primaryId ? merged : r)),
      researchPacks: updatedPacks,
      mergeHistory: [...state.mergeHistory, mergeRecord].slice(-MAX_MERGE_HISTORY),
    },
  };
}

export function undoMerge(state: CuratedLibraryState, mergeId: string): CuratedLibraryState {
  const entry = state.mergeHistory.find((m) => m.mergeId === mergeId);
  if (!entry) return state;

  const withoutPrimary = state.resources.filter((r) => r.id !== entry.primaryId && r.id !== entry.secondaryId);
  const restored = [...withoutPrimary, structuredClone(entry.primaryBefore), structuredClone(entry.secondaryBefore)];

  return {
    ...state,
    resources: restored,
    mergeHistory: state.mergeHistory.filter((m) => m.mergeId !== mergeId),
  };
}

export function archiveResource(
  state: CuratedLibraryState,
  id: string,
  archived: boolean,
  nowMs: number = Date.now()
): CuratedLibraryState {
  return {
    ...state,
    resources: state.resources.map((r) =>
      r.id === id ? { ...r, archived, status: archived ? 'archived' : r.status === 'archived' ? 'queued' : r.status, updatedAtMs: nowMs } : r
    ),
  };
}

export function softDeleteResource(
  state: CuratedLibraryState,
  id: string,
  nowMs: number = Date.now()
): CuratedLibraryState {
  const target = state.resources.find((r) => r.id === id);
  if (!target) return state;
  return {
    ...state,
    resources: state.resources.filter((r) => r.id !== id),
    deletedArchive: [{ ...target, archived: true, updatedAtMs: nowMs }, ...state.deletedArchive].slice(0, MAX_DELETED_ARCHIVE),
  };
}

export function restoreDeletedResource(
  state: CuratedLibraryState,
  id: string,
  nowMs: number = Date.now()
): CuratedLibraryState {
  const target = state.deletedArchive.find((r) => r.id === id);
  if (!target) return state;
  const alreadyPresent = state.resources.some((r) => r.id === id);
  return {
    ...state,
    deletedArchive: state.deletedArchive.filter((r) => r.id !== id),
    resources: alreadyPresent
      ? state.resources
      : [...state.resources, { ...target, archived: false, updatedAtMs: nowMs }],
  };
}

/**
 * Zero-duplication read-only adapter projecting existing Web AppState records
 * (bookResources, videoResources, .clx packages, explorationItems) into canonical
 * CuratedResourceRecord shape. Unknown metadata remains null. Does NOT mutate or duplicate legacy records.
 */
export function projectExistingLibraryResources(
  state: Pick<AppState, 'bookResources' | 'videoResources' | 'clxLibrary' | 'explorationItems' | 'curatedLibrary'>
): CuratedResourceRecord[] {
  const projected: CuratedResourceRecord[] = [];

  for (const book of state.bookResources ?? []) {
    projected.push({
      id: `book:${book.id}`,
      kind: 'book',
      title: book.title,
      author: book.author?.trim() || null,
      description: book.keyTakeaway?.trim() || null,
      canonicalUrl: null,
      sourceUrl: null,
      pageCount: book.totalPages > 0 ? book.totalPages : null,
      identifiers: {},
      tags: book.domainKey ? [book.domainKey] : [],
      domainId: book.domainKey || null,
      prerequisites: [],
      linkedEntities: [],
      userNotes: book.userNotes ?? '',
      highlights: (book.quotes ?? [])
        .filter((q) => typeof q === 'string' && q.trim().length > 0)
        .map((q, idx) => ({
          id: `book:${book.id}:quote:${idx}`,
          text: q.trim(),
          locator: null,
          createdAtMs: 0,
        })),
      status: book.status === 'finished' ? 'completed' : book.status === 'reading' ? 'reading' : 'queued',
      progressPercent: book.totalPages > 0 ? Math.min(100, Math.round((book.currentPage / book.totalPages) * 100)) : null,
      favorite: book.favorite === true,
      inStudyQueue: book.status === 'reading' || book.status === 'queued',
      archived: false,
      provenance: 'legacy_adapter',
      verificationStatus: 'unverified',
      mergedFromIds: [],
      legacyRef: { store: 'book', sourceId: book.id },
      createdAtMs: 0,
      updatedAtMs: 0,
    });
  }

  for (const video of state.videoResources ?? []) {
    const progressPercent =
      video.completed
        ? 100
        : video.durationSeconds > 0
          ? Math.min(100, Math.round((video.watchedSeconds / video.durationSeconds) * 100))
          : null;
    projected.push({
      id: `video:${video.id}`,
      kind: 'video',
      title: video.title,
      author: video.instructor?.trim() || null,
      publisher: video.platform?.trim() || null,
      durationSeconds: video.durationSeconds > 0 ? video.durationSeconds : null,
      sourceIdentity: video.platform?.trim() || null,
      canonicalUrl: null,
      sourceUrl: null,
      identifiers: {},
      tags: video.domainKey ? [video.domainKey] : [],
      domainId: video.domainKey || null,
      prerequisites: [],
      linkedEntities: [],
      userNotes: video.userNotes ?? '',
      highlights: [],
      status: video.completed ? 'completed' : video.watchedSeconds > 0 ? 'reading' : 'queued',
      progressPercent,
      favorite: video.favorite === true,
      inStudyQueue: !video.completed && video.watchedSeconds > 0,
      archived: false,
      provenance: 'legacy_adapter',
      verificationStatus: 'unverified',
      mergedFromIds: [],
      legacyRef: { store: 'video', sourceId: video.id },
      createdAtMs: 0,
      updatedAtMs: 0,
    });
  }

  for (const pkg of Object.values(state.clxLibrary?.packages ?? {})) {
    const manifest = pkg.manifest;
    const progress = state.clxLibrary?.progressByPackage?.[manifest.packageId];
    const totalUnits = pkg.modules.reduce((acc, mod) => acc + (mod.units?.length ?? 0), 0);
    const doneUnits = progress?.completedUnitIds?.length ?? 0;
    const normalizedDiff = manifest.difficultyRange?.toLowerCase() ?? '';
    const difficulty: ResourceDifficulty | null =
      normalizedDiff === 'foundations' || normalizedDiff === 'intermediate' || normalizedDiff === 'advanced'
        ? normalizedDiff
        : null;
    projected.push({
      id: `clx:${manifest.packageId}`,
      kind: 'course',
      title: manifest.title,
      subtitle: manifest.subtitle?.trim() || null,
      description: manifest.subtitle?.trim() || null,
      publisher: manifest.attribution?.trim() || null,
      format: 'clx',
      identifiers: {},
      tags: manifest.domainTags ? [...manifest.domainTags] : [],
      domainId: manifest.domainTags?.[0] ?? null,
      difficulty,
      prerequisites: manifest.prerequisites ? [...manifest.prerequisites] : [],
      linkedEntities: [],
      userNotes: '',
      highlights: [],
      status: totalUnits > 0 && doneUnits >= totalUnits ? 'completed' : doneUnits > 0 ? 'reading' : 'queued',
      progressPercent: totalUnits > 0 ? Math.min(100, Math.round((doneUnits / totalUnits) * 100)) : null,
      favorite: false,
      inStudyQueue: doneUnits > 0 && doneUnits < totalUnits,
      archived: false,
      provenance: 'legacy_adapter',
      verificationStatus: 'verified_by_user',
      mergedFromIds: [],
      legacyRef: { store: 'clx', sourceId: manifest.packageId },
      createdAtMs: 0,
      updatedAtMs: 0,
    });
  }

  for (const exp of state.explorationItems ?? []) {
    projected.push({
      id: `exploration:${exp.id}`,
      kind: 'research_note',
      title: exp.title,
      description: exp.description?.trim() || null,
      durationSeconds: exp.estimatedMinutes > 0 ? exp.estimatedMinutes * 60 : null,
      identifiers: {},
      tags: exp.domainKey ? [exp.domainKey] : [],
      domainId: exp.domainKey || null,
      prerequisites: [],
      linkedEntities: exp.linkedGoalId
        ? [{ type: 'goal', id: exp.linkedGoalId }]
        : [],
      userNotes: '',
      highlights: [],
      status:
        exp.status === 'archived'
          ? 'archived'
          : exp.status === 'committed'
            ? 'completed'
            : exp.status === 'researching' || exp.status === 'testing'
              ? 'reading'
              : 'queued',
      progressPercent: null,
      favorite: false,
      inStudyQueue: exp.status === 'researching' || exp.status === 'testing',
      archived: exp.status === 'archived',
      provenance: 'legacy_adapter',
      verificationStatus: 'unverified',
      mergedFromIds: [],
      legacyRef: { store: 'exploration', sourceId: exp.id },
      createdAtMs: 0,
      updatedAtMs: 0,
    });
  }

  for (const custom of state.curatedLibrary?.resources ?? []) {
    projected.push(custom);
  }

  return projected;
}

function isPlainObject(v: unknown): v is Record<string, unknown> {
  return typeof v === 'object' && v !== null && !Array.isArray(v);
}

function optStr(v: unknown, maxLen = 2000): string | null {
  if (typeof v !== 'string') return null;
  const t = v.trim();
  return t ? t.slice(0, maxLen) : null;
}

function optSafeUrl(v: unknown): string | null {
  if (typeof v !== 'string') return null;
  return normalizeCanonicalUrl(v);
}

function sanitizeStringMap(raw: unknown, maxEntries = 32): Record<string, string> | undefined {
  if (!isPlainObject(raw)) return undefined;
  const out: Record<string, string> = {};
  let count = 0;
  for (const [k, v] of Object.entries(raw)) {
    if (DANGEROUS_KEYS.has(k) || count >= maxEntries) continue;
    if (typeof v === 'string') {
      out[k.slice(0, 64)] = v.slice(0, 500);
      count++;
    }
  }
  return Object.keys(out).length > 0 ? out : undefined;
}

function sanitizeStringArray(raw: unknown, maxItems = 64, maxLen = 200): string[] {
  if (!Array.isArray(raw)) return [];
  return raw
    .filter((item): item is string => typeof item === 'string' && item.trim().length > 0)
    .slice(0, maxItems)
    .map((item) => item.trim().slice(0, maxLen));
}

function sanitizeIdentifiers(raw: unknown): ResourceIdentifiers {
  if (!isPlainObject(raw)) return {};
  return {
    doi: normalizeDoi(typeof raw.doi === 'string' ? raw.doi : null),
    isbn: normalizeIsbn(typeof raw.isbn === 'string' ? raw.isbn : null),
    arxivId: normalizeArxivId(typeof raw.arxivId === 'string' ? raw.arxivId : null),
    pmid: optStr(raw.pmid, 64),
    ...(isPlainObject(raw.other) ? { other: sanitizeStringMap(raw.other, 16) } : {}),
  };
}

function sanitizeResourceRecord(raw: unknown): CuratedResourceRecord | null {
  if (!isPlainObject(raw)) return null;
  const id = optStr(raw.id, 128);
  const title = optStr(raw.title, 400);
  if (!id || !title) return null;

  const status = VALID_STATUSES.has(raw.status as ResourceStudyStatus)
    ? (raw.status as ResourceStudyStatus)
    : 'queued';
  const difficulty = VALID_DIFFICULTIES.has(raw.difficulty as ResourceDifficulty)
    ? (raw.difficulty as ResourceDifficulty)
    : null;
  const provenance = VALID_PROVENANCES.has(raw.provenance as ResourceProvenanceKind)
    ? (raw.provenance as ResourceProvenanceKind)
    : 'manual';
  const verificationStatus = VALID_VERIFICATIONS.has(raw.verificationStatus as ResourceVerificationStatus)
    ? (raw.verificationStatus as ResourceVerificationStatus)
    : 'unverified';

  const sourceUrl = optSafeUrl(raw.sourceUrl);
  const canonicalUrl = optSafeUrl(raw.canonicalUrl) ?? sourceUrl;
  const progressRaw = typeof raw.progressPercent === 'number' && Number.isFinite(raw.progressPercent)
    ? Math.max(0, Math.min(100, Math.round(raw.progressPercent)))
    : null;
  const durationRaw = typeof raw.durationSeconds === 'number' && Number.isFinite(raw.durationSeconds) && raw.durationSeconds >= 0
    ? Math.round(raw.durationSeconds)
    : null;
  const pageCountRaw = typeof raw.pageCount === 'number' && Number.isFinite(raw.pageCount) && raw.pageCount >= 1
    ? Math.round(raw.pageCount)
    : null;

  const highlights: ResourceHighlight[] = Array.isArray(raw.highlights)
    ? raw.highlights
        .filter((h): h is Record<string, unknown> => isPlainObject(h) && typeof h.id === 'string' && typeof h.text === 'string' && h.text.trim().length > 0)
        .slice(0, 200)
        .map((h) => ({
          id: String(h.id).slice(0, 128),
          text: String(h.text).slice(0, 2000),
          locator: optStr(h.locator, 120),
          createdAtMs: typeof h.createdAtMs === 'number' && Number.isFinite(h.createdAtMs) ? h.createdAtMs : 0,
        }))
    : [];

  const linkedEntities: ResourceEntityLink[] = Array.isArray(raw.linkedEntities)
    ? raw.linkedEntities
        .filter((l): l is Record<string, unknown> => isPlainObject(l) && typeof l.type === 'string' && typeof l.id === 'string')
        .slice(0, 64)
        .map((l) => ({
          type: String(l.type).slice(0, 64),
          id: String(l.id).slice(0, 128),
          ...(optStr(l.label, 120) ? { label: optStr(l.label, 120)! } : {}),
        }))
    : [];

  const genRaw = isPlainObject(raw.generatedSummary) ? raw.generatedSummary : null;
  const generatedSummary =
    genRaw && genRaw.isGenerated === true && typeof genRaw.text === 'string' && genRaw.text.trim()
      ? {
          text: genRaw.text.trim().slice(0, 8000),
          isGenerated: true as const,
          modelOrOrigin: optStr(genRaw.modelOrOrigin, 120) ?? 'unknown',
          sourceReferenceIds: sanitizeStringArray(genRaw.sourceReferenceIds, 64, 128),
          createdAtMs: typeof genRaw.createdAtMs === 'number' && Number.isFinite(genRaw.createdAtMs) ? genRaw.createdAtMs : 0,
        }
      : null;

  const extraMetadata = sanitizeStringMap(raw.extraMetadata, 32);

  return {
    id,
    kind: normalizeResourceKind(typeof raw.kind === 'string' ? raw.kind : null),
    title,
    subtitle: optStr(raw.subtitle, 400),
    description: optStr(raw.description, 4000),
    canonicalUrl,
    sourceUrl,
    author: optStr(raw.author, 300),
    publisher: optStr(raw.publisher, 300),
    publishedDate: optStr(raw.publishedDate, 64),
    accessedDate: optStr(raw.accessedDate, 64),
    language: optStr(raw.language, 32),
    durationSeconds: durationRaw,
    pageCount: pageCountRaw,
    format: optStr(raw.format, 64),
    sourceIdentity: optStr(raw.sourceIdentity, 120),
    thumbnailUrl: optSafeUrl(raw.thumbnailUrl),
    identifiers: sanitizeIdentifiers(raw.identifiers),
    tags: sanitizeStringArray(raw.tags, 32, 64),
    domainId: optStr(raw.domainId, 64),
    skillId: optStr(raw.skillId, 64),
    difficulty,
    intendedAudience: optStr(raw.intendedAudience, 300),
    prerequisites: sanitizeStringArray(raw.prerequisites, 20, 200),
    linkedEntities,
    userNotes: typeof raw.userNotes === 'string' ? raw.userNotes.slice(0, 20000) : '',
    highlights,
    status,
    progressPercent: progressRaw,
    favorite: raw.favorite === true,
    inStudyQueue: raw.inStudyQueue === true,
    archived: raw.archived === true,
    provenance,
    verificationStatus,
    mergedFromIds: sanitizeStringArray(raw.mergedFromIds, 64, 128),
    duplicateOfId: optStr(raw.duplicateOfId, 128),
    generatedSummary,
    citation: isPlainObject(raw.citation)
      ? {
          formatted: optStr(raw.citation.formatted, 1000),
          bibtexKey: optStr(raw.citation.bibtexKey, 120),
          attributionNote: optStr(raw.citation.attributionNote, 500),
        }
      : null,
    legacyRef:
      isPlainObject(raw.legacyRef) &&
      typeof raw.legacyRef.store === 'string' &&
      ['book', 'video', 'course', 'clx', 'exploration', 'saved_link'].includes(raw.legacyRef.store) &&
      typeof raw.legacyRef.sourceId === 'string'
        ? {
            store: raw.legacyRef.store as NonNullable<CuratedResourceRecord['legacyRef']>['store'],
            sourceId: raw.legacyRef.sourceId.slice(0, 128),
          }
        : null,
    ...(sanitizeClassification(raw.classification) ? { classification: sanitizeClassification(raw.classification) } : {}),
    ...(extraMetadata ? { extraMetadata } : {}),
    createdAtMs: typeof raw.createdAtMs === 'number' && Number.isFinite(raw.createdAtMs) ? raw.createdAtMs : 0,
    updatedAtMs: typeof raw.updatedAtMs === 'number' && Number.isFinite(raw.updatedAtMs) ? raw.updatedAtMs : 0,
  };
}

const VALID_CLASSIFICATION_STATUSES = new Set<ClassificationStatus>([
  'unclassified',
  'auto_applied',
  'needs_review',
  'confirmed',
  'rejected',
]);

const VALID_CONFIDENCE_TIERS = new Set<ClassificationConfidenceTier>(['high', 'medium', 'low']);
const MAX_CLASSIFICATION_CORRECTIONS = 500;

function sanitizeClassification(raw: unknown): ResourceClassificationState | null {
  if (!isPlainObject(raw)) return null;
  const confRaw = typeof raw.confidence === 'number' && Number.isFinite(raw.confidence) ? raw.confidence : 0;
  const confidence = Math.max(0, Math.min(1, confRaw));
  const status: ClassificationStatus = VALID_CLASSIFICATION_STATUSES.has(raw.status as ClassificationStatus)
    ? (raw.status as ClassificationStatus)
    : 'unclassified';
  const confidenceTier: ClassificationConfidenceTier = VALID_CONFIDENCE_TIERS.has(
    raw.confidenceTier as ClassificationConfidenceTier
  )
    ? (raw.confidenceTier as ClassificationConfidenceTier)
    : confidence >= 0.78
      ? 'high'
      : confidence >= 0.45
        ? 'medium'
        : 'low';
  const evidence: ClassificationEvidence[] = Array.isArray(raw.evidence)
    ? raw.evidence
        .filter((e): e is Record<string, unknown> => isPlainObject(e) && typeof e.field === 'string' && typeof e.target === 'string')
        .slice(0, 40)
        .map((e) => ({
          field: String(e.field).trim().slice(0, 48),
          signal: typeof e.signal === 'string' ? e.signal.trim().slice(0, 120) : '',
          target: String(e.target).trim().slice(0, 120),
          weight:
            typeof e.weight === 'number' && Number.isFinite(e.weight)
              ? Math.max(-1, Math.min(2, e.weight))
              : 0,
          reason: typeof e.reason === 'string' ? e.reason.trim().slice(0, 240) : '',
        }))
    : [];
  const suggestedEntityLinks: ResourceEntityLink[] = Array.isArray(raw.suggestedEntityLinks)
    ? raw.suggestedEntityLinks
        .filter((l): l is Record<string, unknown> => isPlainObject(l) && typeof l.type === 'string' && typeof l.id === 'string')
        .slice(0, 32)
        .map((l) => ({
          type: String(l.type).trim().slice(0, 64),
          id: String(l.id).trim().slice(0, 128),
          ...(optStr(l.label, 120) ? { label: optStr(l.label, 120)! } : {}),
        }))
    : [];
  const suggestedDifficulty = VALID_DIFFICULTIES.has(raw.suggestedDifficulty as ResourceDifficulty)
    ? (raw.suggestedDifficulty as ResourceDifficulty)
    : null;
  return {
    status,
    classifierVersion: optStr(raw.classifierVersion, 40) ?? 'det_v1',
    origin: optStr(raw.origin, 80) ?? 'deterministic',
    suggestedKind: typeof raw.suggestedKind === 'string' ? normalizeResourceKind(raw.suggestedKind) : null,
    suggestedDomainIds: sanitizeStringArray(raw.suggestedDomainIds, 16, 64),
    suggestedPdDomainIds: sanitizeStringArray(raw.suggestedPdDomainIds, 12, 64),
    suggestedMoneyTrackIds: sanitizeStringArray(raw.suggestedMoneyTrackIds, 12, 64),
    suggestedDifficulty,
    suggestedAudience: optStr(raw.suggestedAudience, 160),
    suggestedTags: sanitizeStringArray(raw.suggestedTags, 24, 64),
    suggestedEntityLinks,
    confidence,
    confidenceTier,
    evidence,
    rationale: typeof raw.rationale === 'string' ? raw.rationale.trim().slice(0, 600) : '',
    evaluatedAtMs: typeof raw.evaluatedAtMs === 'number' && Number.isFinite(raw.evaluatedAtMs) && raw.evaluatedAtMs >= 0 ? raw.evaluatedAtMs : 0,
  };
}

function sanitizeCorrectionRecord(raw: unknown): ClassificationCorrectionRecord | null {
  if (!isPlainObject(raw)) return null;
  const resourceId = optStr(raw.resourceId, 128);
  const canonicalKey = optStr(raw.canonicalKey, 512);
  if (!resourceId || !canonicalKey) return null;
  return {
    resourceId,
    canonicalKey,
    hostKey: optStr(raw.hostKey, 180),
    acceptedDomainIds: sanitizeStringArray(raw.acceptedDomainIds, 16, 64),
    rejectedDomainIds: sanitizeStringArray(raw.rejectedDomainIds, 16, 64),
    confirmedKind: typeof raw.confirmedKind === 'string' ? normalizeResourceKind(raw.confirmedKind) : null,
    userTags: sanitizeStringArray(raw.userTags, 32, 64),
    correctedAtMs: typeof raw.correctedAtMs === 'number' && Number.isFinite(raw.correctedAtMs) && raw.correctedAtMs >= 0 ? raw.correctedAtMs : 0,
  };
}

function sanitizeResearchPack(raw: unknown): ResearchPack | null {
  if (!isPlainObject(raw)) return null;
  const id = optStr(raw.id, 128);
  const title = optStr(raw.title, 300);
  if (!id || !title) return null;

  const references: ResearchPackReference[] = Array.isArray(raw.references)
    ? raw.references
        .filter((r): r is Record<string, unknown> => isPlainObject(r) && typeof r.id === 'string' && typeof r.resourceId === 'string')
        .slice(0, 200)
        .map((r) => ({
          id: String(r.id).slice(0, 128),
          resourceId: String(r.resourceId).slice(0, 128),
          role: VALID_SOURCE_ROLES.has(r.role as ResearchSourceRole) ? (r.role as ResearchSourceRole) : 'secondary',
          citationText: optStr(r.citationText, 1000),
          sourceType: typeof r.sourceType === 'string' ? normalizeResourceKind(r.sourceType) : null,
          author: optStr(r.author, 300),
          publisher: optStr(r.publisher, 300),
          publishedDate: optStr(r.publishedDate, 64),
          url: optSafeUrl(r.url),
          identifier: optStr(r.identifier, 128),
          evidenceNotes: typeof r.evidenceNotes === 'string' ? r.evidenceNotes.slice(0, 4000) : '',
          userAnnotation: typeof r.userAnnotation === 'string' ? r.userAnnotation.slice(0, 4000) : '',
        }))
    : [];

  const claims: ResearchClaim[] = Array.isArray(raw.claims)
    ? raw.claims
        .filter((c): c is Record<string, unknown> => isPlainObject(c) && typeof c.id === 'string' && typeof c.statement === 'string')
        .slice(0, 300)
        .map((c) => ({
          id: String(c.id).slice(0, 128),
          statement: String(c.statement).slice(0, 2000),
          referenceIds: sanitizeStringArray(c.referenceIds, 50, 128),
          evidenceStrength: VALID_EVIDENCE_STRENGTHS.has(c.evidenceStrength as ResearchEvidenceStrength)
            ? (c.evidenceStrength as ResearchEvidenceStrength)
            : 'unknown',
          confidenceNote: optStr(c.confidenceNote, 500),
          status: VALID_CLAIM_STATUSES.has(c.status as ResearchClaimStatus)
            ? (c.status as ResearchClaimStatus)
            : 'uncertain',
          isGenerated: c.isGenerated === true,
        }))
    : [];

  const syn = isPlainObject(raw.synthesis) ? raw.synthesis : {};

  return {
    id,
    title,
    researchQuestion: typeof raw.researchQuestion === 'string' ? raw.researchQuestion.slice(0, 1000) : '',
    scope: typeof raw.scope === 'string' ? raw.scope.slice(0, 1000) : '',
    intendedOutcome: typeof raw.intendedOutcome === 'string' ? raw.intendedOutcome.slice(0, 1000) : '',
    date: typeof raw.date === 'string' ? raw.date.slice(0, 32) : '',
    references,
    claims,
    synthesis: {
      sourceFacts: typeof syn.sourceFacts === 'string' ? syn.sourceFacts.slice(0, 12000) : '',
      interpretation: typeof syn.interpretation === 'string' ? syn.interpretation.slice(0, 12000) : '',
      openQuestions: sanitizeStringArray(syn.openQuestions, 50, 500),
      citationIds: sanitizeStringArray(syn.citationIds, 200, 128),
      isGenerated: syn.isGenerated === true,
      generatedOrigin: optStr(syn.generatedOrigin, 120),
    },
    tags: sanitizeStringArray(raw.tags, 32, 64),
    archived: raw.archived === true,
    createdAtMs: typeof raw.createdAtMs === 'number' && Number.isFinite(raw.createdAtMs) ? raw.createdAtMs : 0,
    updatedAtMs: typeof raw.updatedAtMs === 'number' && Number.isFinite(raw.updatedAtMs) ? raw.updatedAtMs : 0,
  };
}

export function sanitizeCuratedLibraryState(raw: unknown): CuratedLibraryState {
  if (!isPlainObject(raw)) return createDefaultCuratedLibraryState();
  const resources = Array.isArray(raw.resources)
    ? raw.resources.map(sanitizeResourceRecord).filter((r): r is CuratedResourceRecord => r !== null).slice(0, MAX_RESOURCES)
    : [];
  const researchPacks = Array.isArray(raw.researchPacks)
    ? raw.researchPacks.map(sanitizeResearchPack).filter((p): p is ResearchPack => p !== null).slice(0, MAX_PACKS)
    : [];
  const deletedArchive = Array.isArray(raw.deletedArchive)
    ? raw.deletedArchive.map(sanitizeResourceRecord).filter((r): r is CuratedResourceRecord => r !== null).slice(0, MAX_DELETED_ARCHIVE)
    : [];
  const mergeHistory: CuratedMergeUndoRecord[] = Array.isArray(raw.mergeHistory)
    ? raw.mergeHistory
        .map((m) => {
          if (!isPlainObject(m)) return null;
          const mergeId = optStr(m.mergeId, 128);
          const primaryId = optStr(m.primaryId, 128);
          const secondaryId = optStr(m.secondaryId, 128);
          const primaryBefore = sanitizeResourceRecord(m.primaryBefore);
          const secondaryBefore = sanitizeResourceRecord(m.secondaryBefore);
          if (!mergeId || !primaryId || !secondaryId || !primaryBefore || !secondaryBefore) return null;
          return {
            mergeId,
            primaryId,
            secondaryId,
            primaryBefore,
            secondaryBefore,
            mergedAtMs: typeof m.mergedAtMs === 'number' && Number.isFinite(m.mergedAtMs) ? m.mergedAtMs : 0,
          };
        })
        .filter((m): m is CuratedMergeUndoRecord => m !== null)
        .slice(-MAX_MERGE_HISTORY)
    : [];

  const classificationCorrections: ClassificationCorrectionRecord[] = Array.isArray(raw.classificationCorrections)
    ? raw.classificationCorrections
        .map(sanitizeCorrectionRecord)
        .filter((c): c is ClassificationCorrectionRecord => c !== null)
        .slice(-MAX_CLASSIFICATION_CORRECTIONS)
    : [];

  return {
    version: 1,
    resources,
    researchPacks,
    mergeHistory,
    deletedArchive,
    ...(classificationCorrections.length > 0 ? { classificationCorrections } : {}),
  };
}
