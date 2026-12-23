import type {
  AppState,
  CuratedLibraryState,
  CuratedResourceKind,
  CuratedResourceRecord,
  ResearchClaim,
  ResearchEvidenceStrength,
  ResearchPack,
  ResearchPackReference,
  ResearchSourceRole,
  ResourceProvenanceKind,
} from '../types';
import {
  createDefaultCuratedLibraryState,
  createStableResourceId,
  findDuplicateCandidates,
  normalizeArxivId,
  normalizeCanonicalUrl,
  normalizeDoi,
  normalizeIsbn,
  normalizeResourceKind,
  projectExistingLibraryResources,
  type DuplicateCandidateMatch,
} from './curatedResourceEngine';
import { inspectPdfBytes, type PdfExtractionStatus } from './curatedPdfInspector';
import { applyAutoClassificationOnImport, type ClassificationStateInput } from './curatedResourceClassifier';

export type ImportSourceFormat =
  | 'single_url'
  | 'multi_url'
  | 'markdown_pack'
  | 'json_pack'
  | 'csv'
  | 'bibtex'
  | 'file_pdf'
  | 'file_text';

export type DuplicateResolutionAction = 'add_new' | 'skip_duplicate' | 'merge_into_existing';

export interface StagedImportResource {
  tempId: string;
  include: boolean;
  valid: boolean;
  error: string | null;
  kind: CuratedResourceKind;
  title: string;
  author: string | null;
  publisher: string | null;
  publishedDate: string | null;
  description: string | null;
  sourceUrl: string | null;
  canonicalUrl: string | null;
  rawInputUrl?: string | null;
  doi: string | null;
  isbn: string | null;
  arxivId: string | null;
  tags: string[];
  userNotes: string;
  provenance: ResourceProvenanceKind;
  attachmentRef?: string | null;
  extractionStatus?: PdfExtractionStatus | 'text_file' | 'url_metadata' | 'local_only';
  extractionNote?: string | null;
  duplicateMatch: DuplicateCandidateMatch | null;
  duplicateAction: DuplicateResolutionAction;
  localCitationRefId?: string | null;
  sourceRole?: ResearchSourceRole;
  needsCitationReview?: boolean;
}

export interface StagedResearchPackDraft {
  title: string;
  researchQuestion: string;
  scope: string;
  intendedOutcome: string;
  date: string;
  claims: ResearchClaim[];
  sourceFacts: string;
  interpretation: string;
  openQuestions: string[];
  tags: string[];
  hasUnresolvedCitations: boolean;
}

export interface ImportStagePreview {
  format: ImportSourceFormat;
  items: StagedImportResource[];
  packDraft: StagedResearchPackDraft | null;
  errors: string[];
  warnings: string[];
  hasAnyValid: boolean;
}

export interface CommitImportOptions {
  targetPackMode: 'resources_only' | 'new_pack' | 'existing_pack';
  existingPackId?: string | null;
  newPackTitle?: string;
  newPackQuestion?: string;
  newPackScope?: string;
  newPackOutcome?: string;
  nowMs?: number;
}

export interface CommitImportResult {
  nextLibrary: CuratedLibraryState;
  addedCount: number;
  mergedCount: number;
  skippedCount: number;
  failedCount: number;
  committedPackId: string | null;
  errors: string[];
}

export const MAX_TEXT_IMPORT_BYTES = 2 * 1024 * 1024; // 2 MB text/json/csv/bib/md safety cap
const MAX_FETCH_HTML_BYTES = 256 * 1024;

/**
 * Checks whether a hostname/IP is local, loopback, RFC1918 private, link-local, or internal.
 * Used both before network metadata lookup and to give explicit SSRF protection feedback.
 */
export function checkSsrfSafeHttpUrl(rawUrl: string): { ok: true; canonicalUrl: string } | { ok: false; reason: string } {
  const canonical = normalizeCanonicalUrl(rawUrl);
  if (!canonical) {
    return { ok: false, reason: 'URL must use http:// or https:// without credentials, whitespace, or control characters.' };
  }
  let host: string;
  try {
    host = new URL(canonical).hostname.toLowerCase().replace(/^\[|\]$/g, '');
  } catch {
    return { ok: false, reason: 'Malformed URL host.' };
  }

  if (
    host === 'localhost' ||
    host.endsWith('.localhost') ||
    host.endsWith('.local') ||
    host.endsWith('.internal') ||
    host.endsWith('.arpa')
  ) {
    return { ok: false, reason: `Blocked local or internal host "${host}" for SSRF protection.` };
  }

  if (host === '::1' || host === '::' || host.startsWith('fe80:') || host.startsWith('fc') || host.startsWith('fd')) {
    return { ok: false, reason: `Blocked loopback or private IPv6 host "${host}" for SSRF protection.` };
  }

  const ipv4 = host.match(/^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$/);
  if (ipv4) {
    const octets = ipv4.slice(1).map((n) => Number(n));
    if (octets.some((o) => o < 0 || o > 255)) {
      return { ok: false, reason: 'Invalid IPv4 address.' };
    }
    const [a, b] = octets;
    const isPrivate =
      a === 0 ||
      a === 10 ||
      a === 127 ||
      (a === 169 && b === 254) ||
      (a === 172 && b >= 16 && b <= 31) ||
      (a === 192 && b === 168) ||
      (a === 100 && b >= 64 && b <= 127);
    if (isPrivate) {
      return { ok: false, reason: `Blocked private, loopback, or link-local IP "${host}" for SSRF protection.` };
    }
  }

  return { ok: true, canonicalUrl: canonical };
}

function buildUnifiedCatalog(
  state: Pick<AppState, 'bookResources' | 'videoResources' | 'clxLibrary' | 'explorationItems' | 'curatedLibrary'>
): CuratedResourceRecord[] {
  return projectExistingLibraryResources(state);
}

function inferKindFromUrl(url: string | null): CuratedResourceKind {
  if (!url) return 'web_article';
  const lower = url.toLowerCase();
  if (lower.includes('arxiv.org/') || lower.includes('doi.org/') || lower.includes('pubmed.ncbi')) return 'academic_paper';
  if (lower.endsWith('.pdf')) return 'pdf';
  if (lower.includes('youtube.com/') || lower.includes('youtu.be/') || lower.includes('vimeo.com/')) return 'video';
  if (lower.includes('docs.') || lower.includes('/docs/') || lower.includes('developer.')) return 'official_docs';
  if (lower.includes('github.com/')) return 'tool';
  return 'web_article';
}

function attachDuplicateStatus(
  draft: Omit<StagedImportResource, 'duplicateMatch' | 'duplicateAction'>,
  catalog: readonly CuratedResourceRecord[]
): StagedImportResource {
  if (!draft.valid) {
    return { ...draft, include: false, duplicateMatch: null, duplicateAction: 'skip_duplicate' };
  }
  const probe: Pick<CuratedResourceRecord, 'id' | 'title' | 'author' | 'canonicalUrl' | 'sourceUrl' | 'identifiers'> = {
    id: draft.tempId,
    title: draft.title,
    author: draft.author,
    canonicalUrl: draft.canonicalUrl,
    sourceUrl: draft.sourceUrl,
    identifiers: { doi: draft.doi, isbn: draft.isbn, arxivId: draft.arxivId },
  };
  const matches = findDuplicateCandidates(probe, catalog);
  const firstMatch = matches[0] ?? null;
  return {
    ...draft,
    duplicateMatch: firstMatch,
    duplicateAction: firstMatch ? 'skip_duplicate' : 'add_new',
  };
}

function fallbackTitleFromUrl(url: string): string {
  try {
    const u = new URL(url);
    const seg = u.pathname.split('/').filter(Boolean).pop();
    if (seg) {
      return decodeURIComponent(seg).replace(/[-_]+/g, ' ').replace(/\.\w{2,5}$/, '').trim() || u.hostname;
    }
    return u.hostname;
  } catch {
    return url;
  }
}

export function stageUrlInput(
  rawUrl: string,
  state: Pick<AppState, 'bookResources' | 'videoResources' | 'clxLibrary' | 'explorationItems' | 'curatedLibrary'>,
  overrides: { title?: string; kind?: CuratedResourceKind; notes?: string; tags?: string[]; provenance?: ResourceProvenanceKind } = {}
): ImportStagePreview {
  const ssrf = checkSsrfSafeHttpUrl(rawUrl);
  const catalog = buildUnifiedCatalog(state);
  if (!ssrf.ok) {
    return {
      format: 'single_url',
      errors: [ssrf.reason],
      warnings: [],
      hasAnyValid: false,
      packDraft: null,
      items: [
        {
          tempId: 'stage_url_invalid_0',
          include: false,
          valid: false,
          error: ssrf.reason,
          kind: overrides.kind ?? 'web_article',
          title: overrides.title?.trim() || rawUrl.trim() || 'Invalid URL',
          author: null,
          publisher: null,
          publishedDate: null,
          description: null,
          sourceUrl: null,
          canonicalUrl: null,
          rawInputUrl: rawUrl,
          doi: null,
          isbn: null,
          arxivId: null,
          tags: overrides.tags ?? [],
          userNotes: overrides.notes ?? '',
          provenance: overrides.provenance ?? 'manual',
          extractionStatus: 'local_only',
          extractionNote: null,
          duplicateMatch: null,
          duplicateAction: 'skip_duplicate',
        },
      ],
    };
  }

  const arxivFromUrl = normalizeArxivId(ssrf.canonicalUrl);
  const doiFromUrl = normalizeDoi(ssrf.canonicalUrl);
  const inferredKind = overrides.kind ?? inferKindFromUrl(ssrf.canonicalUrl);
  const item = attachDuplicateStatus(
    {
      tempId: createStableResourceId('stage', ssrf.canonicalUrl),
      include: true,
      valid: true,
      error: null,
      kind: inferredKind,
      title: overrides.title?.trim() || fallbackTitleFromUrl(ssrf.canonicalUrl),
      author: null,
      publisher: null,
      publishedDate: null,
      description: null,
      sourceUrl: ssrf.canonicalUrl,
      canonicalUrl: ssrf.canonicalUrl,
      rawInputUrl: rawUrl,
      doi: doiFromUrl,
      isbn: null,
      arxivId: arxivFromUrl,
      tags: overrides.tags ?? [],
      userNotes: overrides.notes ?? '',
      provenance: overrides.provenance ?? 'manual',
      extractionStatus: 'local_only',
      extractionNote: 'Saved locally from URL; external metadata not fetched yet.',
    },
    catalog
  );

  return {
    format: 'single_url',
    items: [item],
    packDraft: null,
    errors: [],
    warnings: [],
    hasAnyValid: true,
  };
}

/**
 * Safe opt-in HTML/JSON metadata lookup for Web preview.
 * Bounded timeout + 256 KB max read + SSRF guard; never fabricates metadata if CORS/offline fails.
 */
export async function tryFetchSafeUrlMetadata(
  rawUrl: string
): Promise<{ ok: true; title: string | null; description: string | null; author: string | null; publisher: string | null; publishedDate: string | null; canonicalUrl: string | null } | { ok: false; error: string }> {
  const ssrf = checkSsrfSafeHttpUrl(rawUrl);
  if (!ssrf.ok) return { ok: false, error: ssrf.reason };

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 5000);
  try {
    const resp = await fetch(ssrf.canonicalUrl, {
      method: 'GET',
      signal: controller.signal,
      headers: { Accept: 'text/html,application/xhtml+xml,text/plain,application/json' },
    });
    if (!resp.ok) {
      return { ok: false, error: `Remote server returned HTTP ${resp.status}. Kept local URL and user title.` };
    }
    const ctype = (resp.headers.get('content-type') ?? '').toLowerCase();
    if (
      ctype &&
      !ctype.includes('text/html') &&
      !ctype.includes('application/xhtml+xml') &&
      !ctype.includes('text/plain') &&
      !ctype.includes('application/json')
    ) {
      return { ok: false, error: `Unsupported response content type (${ctype}); skipped body read.` };
    }
    const text = (await resp.text()).slice(0, MAX_FETCH_HTML_BYTES);
    const titleMatch = text.match(/<title[^>]*>([\s\S]{1,400}?)<\/title>/i);
    const meta = (attr: string, name: string): string | null => {
      const m1 = text.match(new RegExp(`<meta[^>]*${attr}=["']${name}["'][^>]*content=["']([^"']{1,600})["']`, 'i'));
      if (m1?.[1]) return m1[1].trim();
      const m2 = text.match(new RegExp(`<meta[^>]*content=["']([^"']{1,600})["'][^>]*${attr}=["']${name}["']`, 'i'));
      return m2?.[1]?.trim() || null;
    };
    const canonicalHref =
      text.match(/<link[^>]*rel=["']canonical["'][^>]*href=["']([^"']{1,1000})["']/i)?.[1]?.trim() ?? null;
    const safeCanonical = canonicalHref ? normalizeCanonicalUrl(canonicalHref) : null;

    return {
      ok: true,
      title: meta('property', 'og:title') ?? titleMatch?.[1]?.replace(/\s+/g, ' ').trim() ?? null,
      description: meta('name', 'description') ?? meta('property', 'og:description'),
      author: meta('name', 'author') ?? meta('name', 'citation_author'),
      publisher: meta('property', 'og:site_name') ?? meta('name', 'citation_publisher'),
      publishedDate: meta('property', 'article:published_time') ?? meta('name', 'citation_publication_date'),
      canonicalUrl: safeCanonical,
    };
  } catch (err) {
    const msg = err instanceof Error && err.name === 'AbortError'
      ? 'Metadata lookup timed out after 5s.'
      : 'Browser CORS or offline network blocked metadata lookup. Kept raw URL and user-supplied title.';
    return { ok: false, error: msg };
  } finally {
    clearTimeout(timer);
  }
}

export function stageMultiUrlLines(
  rawText: string,
  state: Pick<AppState, 'bookResources' | 'videoResources' | 'clxLibrary' | 'explorationItems' | 'curatedLibrary'>,
  provenance: ResourceProvenanceKind = 'manual'
): ImportStagePreview {
  const catalog = buildUnifiedCatalog(state);
  const lines = rawText.split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
  const items: StagedImportResource[] = [];
  const errors: string[] = [];
  const seenUrlsInBatch = new Set<string>();

  lines.forEach((line, idx) => {
    const mdLink = line.match(/^(?:[-*]|\d+\.)?\s*\[([^\]]+)\]\(([^)\s]+)\)(?:\s*[—-]\s*(.+))?$/);
    let candidateTitle = '';
    let candidateUrl = line;
    let candidateNotes = '';
    if (mdLink) {
      candidateTitle = mdLink[1].trim();
      candidateUrl = mdLink[2].trim();
      candidateNotes = mdLink[3]?.trim() ?? '';
    } else {
      const urlMatch = line.match(/(https?:\/\/\S+|(?:javascript|data|file|ftp):\/\/?\S*)/i);
      if (urlMatch) {
        candidateUrl = urlMatch[1].replace(/[),.;]+$/, '');
        candidateTitle = line.replace(urlMatch[1], '').replace(/^[-*\d.)\s—-]+/, '').replace(/[—-\s]+$/, '').trim();
      }
    }

    const ssrf = checkSsrfSafeHttpUrl(candidateUrl);
    if (!ssrf.ok) {
      errors.push(`Line ${idx + 1}: ${ssrf.reason}`);
      items.push({
        tempId: `batch_bad_${idx}`,
        include: false,
        valid: false,
        error: ssrf.reason,
        kind: 'web_article',
        title: candidateTitle || candidateUrl.slice(0, 80),
        author: null,
        publisher: null,
        publishedDate: null,
        description: null,
        sourceUrl: null,
        canonicalUrl: null,
        rawInputUrl: candidateUrl,
        doi: null,
        isbn: null,
        arxivId: null,
        tags: [],
        userNotes: '',
        provenance,
        duplicateMatch: null,
        duplicateAction: 'skip_duplicate',
      });
      return;
    }

    if (seenUrlsInBatch.has(ssrf.canonicalUrl)) {
      return; // in-batch duplicate collapse
    }
    seenUrlsInBatch.add(ssrf.canonicalUrl);

    items.push(
      attachDuplicateStatus(
        {
          tempId: createStableResourceId('batch', `${idx}_${ssrf.canonicalUrl}`),
          include: true,
          valid: true,
          error: null,
          kind: inferKindFromUrl(ssrf.canonicalUrl),
          title: candidateTitle || fallbackTitleFromUrl(ssrf.canonicalUrl),
          author: null,
          publisher: null,
          publishedDate: null,
          description: null,
          sourceUrl: ssrf.canonicalUrl,
          canonicalUrl: ssrf.canonicalUrl,
          rawInputUrl: candidateUrl,
          doi: normalizeDoi(ssrf.canonicalUrl),
          isbn: null,
          arxivId: normalizeArxivId(ssrf.canonicalUrl),
          tags: [],
          userNotes: candidateNotes,
          provenance,
          extractionStatus: 'local_only',
        },
        catalog
      )
    );
  });

  return {
    format: 'multi_url',
    items,
    packDraft: null,
    errors,
    warnings: [],
    hasAnyValid: items.some((i) => i.valid),
  };
}

function parseCsvRows(rawCsv: string): string[][] {
  const rows: string[][] = [];
  let row: string[] = [];
  let cell = '';
  let inQuotes = false;
  for (let i = 0; i < rawCsv.length; i++) {
    const ch = rawCsv[i];
    if (inQuotes) {
      if (ch === '"' && rawCsv[i + 1] === '"') {
        cell += '"';
        i++;
      } else if (ch === '"') {
        inQuotes = false;
      } else {
        cell += ch;
      }
    } else if (ch === '"') {
      inQuotes = true;
    } else if (ch === ',') {
      row.push(cell.trim());
      cell = '';
    } else if (ch === '\n' || ch === '\r') {
      if (ch === '\r' && rawCsv[i + 1] === '\n') i++;
      row.push(cell.trim());
      if (row.some((c) => c.length > 0)) rows.push(row);
      row = [];
      cell = '';
    } else {
      cell += ch;
    }
  }
  row.push(cell.trim());
  if (row.some((c) => c.length > 0)) rows.push(row);
  return rows;
}

export function stageCsvImport(
  rawCsv: string,
  state: Pick<AppState, 'bookResources' | 'videoResources' | 'clxLibrary' | 'explorationItems' | 'curatedLibrary'>
): ImportStagePreview {
  if (rawCsv.length > MAX_TEXT_IMPORT_BYTES) {
    return {
      format: 'csv',
      items: [],
      packDraft: null,
      errors: ['CSV exceeds the 2 MB import safety limit.'],
      warnings: [],
      hasAnyValid: false,
    };
  }
  const rows = parseCsvRows(rawCsv);
  if (rows.length < 2) {
    return {
      format: 'csv',
      items: [],
      packDraft: null,
      errors: ['CSV must contain a header row and at least one data row.'],
      warnings: [],
      hasAnyValid: false,
    };
  }
  const headers = rows[0].map((h) => h.toLowerCase().replace(/[^a-z0-9_]/g, ''));
  const col = (r: string[], ...names: string[]): string => {
    for (const name of names) {
      const idx = headers.indexOf(name);
      if (idx >= 0 && r[idx]) return r[idx].trim();
    }
    return '';
  };

  const catalog = buildUnifiedCatalog(state);
  const items: StagedImportResource[] = [];
  const errors: string[] = [];

  for (let i = 1; i < rows.length; i++) {
    const r = rows[i];
    const title = col(r, 'title', 'name');
    const urlRaw = col(r, 'url', 'link', 'sourceurl');
    const kind = normalizeResourceKind(col(r, 'kind', 'type') || null);
    const author = col(r, 'author', 'creator') || null;
    const publisher = col(r, 'publisher', 'site') || null;
    const publishedDate = col(r, 'publisheddate', 'date', 'year') || null;
    const doi = normalizeDoi(col(r, 'doi'));
    const isbn = normalizeIsbn(col(r, 'isbn'));
    const arxivId = normalizeArxivId(col(r, 'arxivid', 'arxiv'));
    const tags = col(r, 'tags').split(/[;|]/).map((t) => t.trim()).filter(Boolean);
    const userNotes = col(r, 'notes', 'usernotes', 'summary');

    let safeUrl: string | null = null;
    let rowErr: string | null = null;
    if (urlRaw) {
      const ssrf = checkSsrfSafeHttpUrl(urlRaw);
      if (!ssrf.ok) rowErr = `Row ${i + 1}: ${ssrf.reason}`;
      else safeUrl = ssrf.canonicalUrl;
    }
    if (!title && !safeUrl) {
      rowErr = `Row ${i + 1}: Missing both title and valid URL.`;
    }
    if (rowErr) {
      errors.push(rowErr);
      items.push({
        tempId: `csv_bad_${i}`,
        include: false,
        valid: false,
        error: rowErr,
        kind,
        title: title || urlRaw || `Row ${i + 1}`,
        author,
        publisher,
        publishedDate,
        description: null,
        sourceUrl: null,
        canonicalUrl: null,
        doi,
        isbn,
        arxivId,
        tags,
        userNotes,
        provenance: 'file_import',
        duplicateMatch: null,
        duplicateAction: 'skip_duplicate',
      });
      continue;
    }

    items.push(
      attachDuplicateStatus(
        {
          tempId: createStableResourceId('csv', `${i}_${safeUrl ?? title}`),
          include: true,
          valid: true,
          error: null,
          kind,
          title: title || fallbackTitleFromUrl(safeUrl!),
          author,
          publisher,
          publishedDate,
          description: null,
          sourceUrl: safeUrl,
          canonicalUrl: safeUrl,
          doi,
          isbn,
          arxivId,
          tags,
          userNotes,
          provenance: 'file_import',
          extractionStatus: 'local_only',
        },
        catalog
      )
    );
  }

  return {
    format: 'csv',
    items,
    packDraft: null,
    errors,
    warnings: [],
    hasAnyValid: items.some((x) => x.valid),
  };
}

export function stageBibtexImport(
  rawBib: string,
  state: Pick<AppState, 'bookResources' | 'videoResources' | 'clxLibrary' | 'explorationItems' | 'curatedLibrary'>
): ImportStagePreview {
  if (rawBib.length > MAX_TEXT_IMPORT_BYTES) {
    return {
      format: 'bibtex',
      items: [],
      packDraft: null,
      errors: ['BibTeX input exceeds the 2 MB import safety limit.'],
      warnings: [],
      hasAnyValid: false,
    };
  }
  const catalog = buildUnifiedCatalog(state);
  const items: StagedImportResource[] = [];
  const errors: string[] = [];
  const entryRegex = /@([a-zA-Z]+)\s*\{\s*([^,\s]+)\s*,([\s\S]*?)\n\s*\}/g;
  let match: RegExpExecArray | null;
  let idx = 0;

  while ((match = entryRegex.exec(rawBib)) !== null) {
    idx++;
    const bibType = match[1].toLowerCase();
    const citeKey = match[2].trim();
    const body = match[3];
    const readField = (field: string): string | null => {
      const m = body.match(new RegExp(`\\b${field}\\s*=\\s*(?:\\{([\\s\\S]*?)\\}|"([^"]*)")`, 'i'));
      return (m?.[1] ?? m?.[2])?.replace(/\s+/g, ' ').trim() || null;
    };

    const title = readField('title');
    const urlRaw = readField('url');
    const doi = normalizeDoi(readField('doi'));
    const isbn = normalizeIsbn(readField('isbn'));
    const arxivId = normalizeArxivId(readField('eprint') ?? urlRaw);
    let safeUrl: string | null = null;
    let err: string | null = null;
    if (urlRaw) {
      const ssrf = checkSsrfSafeHttpUrl(urlRaw);
      if (!ssrf.ok) err = `@${bibType}{${citeKey}}: ${ssrf.reason}`;
      else safeUrl = ssrf.canonicalUrl;
    }
    if (!title) err = `@${bibType}{${citeKey}}: Missing required BibTeX title.`;

    if (err) {
      errors.push(err);
      items.push({
        tempId: `bib_bad_${idx}`,
        include: false,
        valid: false,
        error: err,
        kind: 'academic_paper',
        title: citeKey,
        author: readField('author'),
        publisher: readField('publisher') ?? readField('journal'),
        publishedDate: readField('year'),
        description: null,
        sourceUrl: null,
        canonicalUrl: null,
        doi,
        isbn,
        arxivId,
        tags: [],
        userNotes: '',
        provenance: 'file_import',
        duplicateMatch: null,
        duplicateAction: 'skip_duplicate',
      });
      continue;
    }

    const kind: CuratedResourceKind =
      bibType === 'book' ? 'book' : bibType === 'techreport' ? 'report' : 'academic_paper';
    items.push(
      attachDuplicateStatus(
        {
          tempId: createStableResourceId('bib', `${citeKey}_${title}`),
          include: true,
          valid: true,
          error: null,
          kind,
          title: title!,
          author: readField('author'),
          publisher: readField('publisher') ?? readField('journal') ?? readField('booktitle'),
          publishedDate: readField('year'),
          description: readField('abstract'),
          sourceUrl: safeUrl,
          canonicalUrl: safeUrl,
          doi,
          isbn,
          arxivId,
          tags: [],
          userNotes: '',
          provenance: 'file_import',
          extractionStatus: 'local_only',
          localCitationRefId: citeKey,
        },
        catalog
      )
    );
  }

  if (idx === 0) {
    errors.push('No valid BibTeX entries (@article, @book, @misc, etc.) were detected.');
  }

  return {
    format: 'bibtex',
    items,
    packDraft: null,
    errors,
    warnings: [],
    hasAnyValid: items.some((i) => i.valid),
  };
}

/**
 * Documented cairn_research_pack_v1 JSON schema parser.
 * Accepts: { schema: "cairn_research_pack_v1", title, researchQuestion, references: [...], claims: [...], synthesis }
 * OR { resources: [...] } OR an array of resources.
 */
export function stageJsonResearchPack(
  rawJson: string,
  state: Pick<AppState, 'bookResources' | 'videoResources' | 'clxLibrary' | 'explorationItems' | 'curatedLibrary'>
): ImportStagePreview {
  if (rawJson.length > MAX_TEXT_IMPORT_BYTES) {
    return {
      format: 'json_pack',
      items: [],
      packDraft: null,
      errors: ['JSON payload exceeds the 2 MB import safety limit.'],
      warnings: [],
      hasAnyValid: false,
    };
  }
  let parsed: unknown;
  try {
    parsed = JSON.parse(rawJson);
  } catch (err) {
    return {
      format: 'json_pack',
      items: [],
      packDraft: null,
      errors: [`Invalid JSON syntax: ${err instanceof Error ? err.message : 'parse error'}`],
      warnings: [],
      hasAnyValid: false,
    };
  }

  const catalog = buildUnifiedCatalog(state);
  const items: StagedImportResource[] = [];
  const errors: string[] = [];
  const warnings: string[] = [];

  const rootObj =
    !Array.isArray(parsed) && typeof parsed === 'object' && parsed !== null
      ? (parsed as Record<string, unknown>)
      : null;
  const packObj =
    rootObj && typeof rootObj.pack === 'object' && rootObj.pack !== null && !Array.isArray(rootObj.pack)
      ? (rootObj.pack as Record<string, unknown>)
      : rootObj;

  const rawList: unknown[] = Array.isArray(parsed)
    ? parsed
    : packObj
      ? Array.isArray(packObj.references)
        ? (packObj.references as unknown[])
        : Array.isArray(packObj.resources)
          ? (packObj.resources as unknown[])
          : []
      : [];

  if (rawList.length === 0) {
    return {
      format: 'json_pack',
      items: [],
      packDraft: null,
      errors: ['JSON payload contained no references or resources array.'],
      warnings: [],
      hasAnyValid: false,
    };
  }

  const refKeyToTempId = new Map<string, string>();
  rawList.forEach((raw, idx) => {
    if (typeof raw !== 'object' || raw === null) {
      errors.push(`Item ${idx + 1}: Not an object.`);
      return;
    }
    const obj = raw as Record<string, unknown>;
    const rawUrl = typeof obj.url === 'string' ? obj.url : typeof obj.sourceUrl === 'string' ? obj.sourceUrl : null;
    const rawTitle = typeof obj.title === 'string' ? obj.title.trim() : '';
    let safeUrl: string | null = null;
    let err: string | null = null;
    if (rawUrl && rawUrl.trim()) {
      const ssrf = checkSsrfSafeHttpUrl(rawUrl);
      if (!ssrf.ok) err = `Reference ${idx + 1}: ${ssrf.reason}`;
      else safeUrl = ssrf.canonicalUrl;
    }
    if (!rawTitle && !safeUrl) {
      err = `Reference ${idx + 1}: Missing both title and valid URL.`;
    }

    const tempId = createStableResourceId('jsonref', `${idx}_${safeUrl ?? rawTitle}`);
    if (typeof obj.id === 'string' && obj.id.trim()) {
      refKeyToTempId.set(obj.id.trim(), tempId);
    }

    if (err) {
      errors.push(err);
      items.push({
        tempId,
        include: false,
        valid: false,
        error: err,
        kind: normalizeResourceKind(typeof obj.kind === 'string' ? obj.kind : typeof obj.sourceType === 'string' ? obj.sourceType : null),
        title: rawTitle || rawUrl || `Reference ${idx + 1}`,
        author: null,
        publisher: null,
        publishedDate: null,
        description: null,
        sourceUrl: null,
        canonicalUrl: null,
        doi: null,
        isbn: null,
        arxivId: null,
        tags: [],
        userNotes: '',
        provenance: 'deep_research_pack',
        duplicateMatch: null,
        duplicateAction: 'skip_duplicate',
      });
      return;
    }

    const roleRaw = typeof obj.role === 'string' ? obj.role : 'secondary';
    const role: ResearchSourceRole =
      roleRaw === 'primary' || roleRaw === 'review' || roleRaw === 'opinion' || roleRaw === 'documentation' || roleRaw === 'data'
        ? roleRaw
        : 'secondary';

    items.push(
      attachDuplicateStatus(
        {
          tempId,
          include: true,
          valid: true,
          error: null,
          kind: normalizeResourceKind(typeof obj.kind === 'string' ? obj.kind : typeof obj.sourceType === 'string' ? obj.sourceType : null),
          title: rawTitle || fallbackTitleFromUrl(safeUrl!),
          author: typeof obj.author === 'string' ? obj.author.trim() || null : null,
          publisher: typeof obj.publisher === 'string' ? obj.publisher.trim() || null : null,
          publishedDate: typeof obj.publishedDate === 'string' ? obj.publishedDate.trim() || null : null,
          description: typeof obj.description === 'string' ? obj.description.trim() || null : null,
          sourceUrl: safeUrl,
          canonicalUrl: safeUrl,
          doi: normalizeDoi(typeof obj.doi === 'string' ? obj.doi : null),
          isbn: normalizeIsbn(typeof obj.isbn === 'string' ? obj.isbn : null),
          arxivId: normalizeArxivId(typeof obj.arxivId === 'string' ? obj.arxivId : null),
          tags: Array.isArray(obj.tags) ? obj.tags.filter((t): t is string => typeof t === 'string') : [],
          userNotes: typeof obj.userNotes === 'string' ? obj.userNotes : typeof obj.evidenceNotes === 'string' ? obj.evidenceNotes : '',
          provenance: 'deep_research_pack',
          extractionStatus: 'local_only',
          localCitationRefId: typeof obj.id === 'string' ? obj.id.trim() : `ref_${idx + 1}`,
          sourceRole: role,
        },
        catalog
      )
    );
  });

  let packDraft: StagedResearchPackDraft | null = null;
  if (packObj) {
    const doc = packObj;
    if (typeof doc.title === 'string' && doc.title.trim()) {
      const claims: ResearchClaim[] = [];
      let hasUnresolved = false;
      if (Array.isArray(doc.claims)) {
        doc.claims.forEach((c, idx) => {
          if (typeof c !== 'object' || c === null) return;
          const co = c as Record<string, unknown>;
          const statement = typeof co.statement === 'string' ? co.statement.trim() : '';
          if (!statement) return;
          const rawRefIds = Array.isArray(co.referenceIds) ? co.referenceIds.filter((x): x is string => typeof x === 'string') : [];
          const resolvedRefIds = rawRefIds.map((rid) => refKeyToTempId.get(rid)).filter((x): x is string => Boolean(x));
          const missing = rawRefIds.length > resolvedRefIds.length;
          if (missing) hasUnresolved = true;
          const evRaw = typeof co.evidenceStrength === 'string' ? co.evidenceStrength : 'unknown';
          const ev: ResearchEvidenceStrength =
            evRaw === 'preliminary' || evRaw === 'moderate' || evRaw === 'strong' || evRaw === 'conflicting' ? evRaw : 'unknown';
          claims.push({
            id: `claim_${idx + 1}`,
            statement,
            referenceIds: resolvedRefIds,
            evidenceStrength: ev,
            confidenceNote: missing ? 'Unresolved source citation flagged for manual review.' : (typeof co.confidenceNote === 'string' ? co.confidenceNote : null),
            status: missing ? 'uncertain' : (co.status === 'supported' || co.status === 'contradictory' || co.status === 'open_question' ? co.status : 'uncertain'),
            isGenerated: co.isGenerated === true,
          });
        });
      }
      if (hasUnresolved) {
        warnings.push('Some claim citations could not be matched to valid imported references and were flagged for review.');
      }
      const syn = (typeof doc.synthesis === 'object' && doc.synthesis !== null ? doc.synthesis : {}) as Record<string, unknown>;
      packDraft = {
        title: doc.title.trim(),
        researchQuestion: typeof doc.researchQuestion === 'string' ? doc.researchQuestion.trim() : doc.title.trim(),
        scope: typeof doc.scope === 'string' ? doc.scope.trim() : '',
        intendedOutcome: typeof doc.intendedOutcome === 'string' ? doc.intendedOutcome.trim() : '',
        date: typeof doc.date === 'string' && doc.date.trim() ? doc.date.trim() : new Date().toISOString().slice(0, 10),
        claims,
        sourceFacts: typeof syn.sourceFacts === 'string' ? syn.sourceFacts : '',
        interpretation: typeof syn.interpretation === 'string' ? syn.interpretation : '',
        openQuestions: Array.isArray(syn.openQuestions) ? syn.openQuestions.filter((q): q is string => typeof q === 'string') : [],
        tags: Array.isArray(doc.tags) ? doc.tags.filter((t): t is string => typeof t === 'string') : [],
        hasUnresolvedCitations: hasUnresolved,
      };
    }
  }

  return {
    format: 'json_pack',
    items,
    packDraft,
    errors,
    warnings,
    hasAnyValid: items.some((i) => i.valid),
  };
}

/**
 * Parses curated deep-research Markdown (with source lists, inline [1] or [Title](url) links,
 * claim lines, and research question/scope metadata) into a staged ResearchPack + resources.
 */
export function stageMarkdownResearchPack(
  rawMarkdown: string,
  state: Pick<AppState, 'bookResources' | 'videoResources' | 'clxLibrary' | 'explorationItems' | 'curatedLibrary'>,
  fallbackTitle = 'Imported Research Pack'
): ImportStagePreview {
  if (rawMarkdown.length > MAX_TEXT_IMPORT_BYTES) {
    return {
      format: 'markdown_pack',
      items: [],
      packDraft: null,
      errors: ['Markdown document exceeds the 2 MB safety limit.'],
      warnings: [],
      hasAnyValid: false,
    };
  }

  const catalog = buildUnifiedCatalog(state);
  const lines = rawMarkdown.split(/\r?\n/);
  let title = fallbackTitle;
  let question = '';
  let scope = '';
  let outcome = '';
  const openQuestions: string[] = [];
  const rawClaims: Array<{ statement: string; citeKeys: string[] }> = [];
  const items: StagedImportResource[] = [];
  const errors: string[] = [];
  const warnings: string[] = [];
  const citeKeyToTempId = new Map<string, string>();
  const urlToTempId = new Map<string, string>();
  const bodyFactsLines: string[] = [];

  const registerSource = (
    citeKey: string | null,
    srcTitle: string,
    rawUrl: string,
    noteText: string,
    lineNo: number
  ) => {
    const ssrf = checkSsrfSafeHttpUrl(rawUrl);
    if (!ssrf.ok) {
      errors.push(`Line ${lineNo}: ${ssrf.reason}`);
      const badId = createStableResourceId('md_bad', `${lineNo}_${rawUrl}`);
      items.push({
        tempId: badId,
        include: false,
        valid: false,
        error: ssrf.reason,
        kind: 'web_article',
        title: srcTitle || rawUrl,
        author: null,
        publisher: null,
        publishedDate: null,
        description: null,
        sourceUrl: null,
        canonicalUrl: null,
        rawInputUrl: rawUrl,
        doi: null,
        isbn: null,
        arxivId: null,
        tags: [],
        userNotes: noteText,
        provenance: 'deep_research_pack',
        duplicateMatch: null,
        duplicateAction: 'skip_duplicate',
        needsCitationReview: true,
      });
      return;
    }

    const existingTemp = urlToTempId.get(ssrf.canonicalUrl);
    if (existingTemp) {
      if (citeKey) citeKeyToTempId.set(citeKey, existingTemp);
      return;
    }

    const tempId = createStableResourceId('mdsrc', `${items.length}_${ssrf.canonicalUrl}`);
    urlToTempId.set(ssrf.canonicalUrl, tempId);
    if (citeKey) citeKeyToTempId.set(citeKey, tempId);

    items.push(
      attachDuplicateStatus(
        {
          tempId,
          include: true,
          valid: true,
          error: null,
          kind: inferKindFromUrl(ssrf.canonicalUrl),
          title: srcTitle.trim() || fallbackTitleFromUrl(ssrf.canonicalUrl),
          author: null,
          publisher: null,
          publishedDate: null,
          description: null,
          sourceUrl: ssrf.canonicalUrl,
          canonicalUrl: ssrf.canonicalUrl,
          rawInputUrl: rawUrl,
          doi: normalizeDoi(ssrf.canonicalUrl),
          isbn: null,
          arxivId: normalizeArxivId(ssrf.canonicalUrl),
          tags: [],
          userNotes: noteText,
          provenance: 'deep_research_pack',
          extractionStatus: 'local_only',
          localCitationRefId: citeKey,
          sourceRole: 'secondary',
        },
        catalog
      )
    );
  };

  let inSection: 'none' | 'question' | 'sources' | 'claims' | 'questions' = 'none';
  lines.forEach((rawLine, i) => {
    const lineNo = i + 1;
    const trimmed = rawLine.trim();
    if (!trimmed) return;

    if (trimmed.startsWith('# ')) {
      inSection = 'none';
      if (title === fallbackTitle) title = trimmed.slice(2).trim() || fallbackTitle;
      return;
    }
    if (/^##+\s*(?:research\s+)?question\b/i.test(trimmed)) {
      inSection = 'question';
      return;
    }
    if (/^##+\s*(sources|references|citations|links)/i.test(trimmed)) {
      inSection = 'sources';
      return;
    }
    if (/^##+\s*(claims|findings|key findings|summary)/i.test(trimmed)) {
      inSection = 'claims';
      return;
    }
    if (/^##+\s*(open questions|gaps|uncertainties)/i.test(trimmed)) {
      inSection = 'questions';
      return;
    }
    if (trimmed.startsWith('##')) {
      inSection = 'none';
    }
    if (/^question\s*:/i.test(trimmed) || /^research question\s*:/i.test(trimmed)) {
      question = trimmed.replace(/^(research\s+)?question\s*:\s*/i, '').trim();
      return;
    }
    if (/^scope\s*:/i.test(trimmed)) {
      scope = trimmed.replace(/^scope\s*:\s*/i, '').trim();
      return;
    }
    if (/^(?:intended\s+)?outcome\s*:/i.test(trimmed)) {
      outcome = trimmed.replace(/^(?:intended\s+)?outcome\s*:\s*/i, '').trim();
      return;
    }

    if (inSection === 'question' && !question && !trimmed.startsWith('#')) {
      question = trimmed.replace(/^[-*]\s*/, '').trim();
      bodyFactsLines.push(trimmed);
      return;
    }

    // Match explicit reference definitions: [1]: https://... "Title" or - [1] [Title](url) or 1. [Title](url)
    const refDef = trimmed.match(/^\[([A-Za-z0-9_-]{1,24})\]:\s*(\S+)(?:\s+["']?(.+?)["']?)?$/);
    if (refDef) {
      registerSource(refDef[1], refDef[3] ?? '', refDef[2], '', lineNo);
      return;
    }

    const numberedSource = trimmed.match(
      /^(?:[-*]|(\d+)\.)?\s*(?:\[([A-Za-z0-9_-]{1,24})\])?\s*\[([^\]]+)\]\(([^)\s]+)\)(?:\s*[—:-]\s*(.+))?$/
    );
    if (numberedSource) {
      const citeKey = numberedSource[2] ?? numberedSource[1] ?? null;
      registerSource(citeKey, numberedSource[3], numberedSource[4], numberedSource[5] ?? '', lineNo);
      if (inSection === 'claims') {
        const inlineId = citeKey ?? urlToTempId.get(normalizeCanonicalUrl(numberedSource[4]) ?? '');
        rawClaims.push({
          statement: trimmed,
          citeKeys: citeKey ? [citeKey] : inlineId ? [inlineId] : [],
        });
      }
      return;
    }

    const bareSourceBullet = trimmed.match(
      /^(?:[-*]|\d+\.)\s*(?:\[([A-Za-z0-9_-]{1,24})\])?\s*(.*?)\s+(https?:\/\/\S+|(?:javascript|data|file|ftp):\/\/?\S*)$/i
    );
    if (bareSourceBullet && (inSection === 'sources' || !trimmed.includes('[['))) {
      registerSource(bareSourceBullet[1] ?? null, bareSourceBullet[2], bareSourceBullet[3], '', lineNo);
      return;
    }

    // Extract any inline markdown links inside narrative lines without discarding claim context
    const inlineLinkRe = /\[([^\]]+)\]\(([^)\s]+)\)/g;
    let inlineMatch: RegExpExecArray | null;
    const inlineResolvedIds: string[] = [];
    while ((inlineMatch = inlineLinkRe.exec(trimmed)) !== null) {
      registerSource(null, inlineMatch[1], inlineMatch[2], '', lineNo);
      const canon = normalizeCanonicalUrl(inlineMatch[2]);
      if (canon && urlToTempId.has(canon)) {
        inlineResolvedIds.push(urlToTempId.get(canon)!);
      }
    }

    if (inSection === 'questions' && /^[-*]/.test(trimmed)) {
      openQuestions.push(trimmed.replace(/^[-*]\s*/, '').trim());
      return;
    }

    if (inSection === 'claims' || /\[[0-9A-Za-z_-]{1,12}\]/.test(trimmed)) {
      const keys: string[] = [...inlineResolvedIds];
      const citeRe = /\[([0-9A-Za-z_-]{1,12})\](?!\()/g;
      let cm: RegExpExecArray | null;
      while ((cm = citeRe.exec(trimmed)) !== null) {
        keys.push(cm[1]);
      }
      const cleanStatement = trimmed.replace(/^[-*]\s*/, '').trim();
      if (cleanStatement) {
        rawClaims.push({ statement: cleanStatement, citeKeys: keys });
      }
    }

    bodyFactsLines.push(trimmed);
  });

  let hasUnresolvedCitations = false;
  const claims: ResearchClaim[] = rawClaims.map((rc, idx) => {
    const resolvedRefIds: string[] = [];
    const unresolved: string[] = [];
    for (const key of rc.citeKeys) {
      const mapped = citeKeyToTempId.get(key) ?? (items.some((it) => it.tempId === key) ? key : undefined);
      if (mapped && !resolvedRefIds.includes(mapped)) resolvedRefIds.push(mapped);
      else if (!mapped) unresolved.push(key);
    }
    if (unresolved.length > 0 || resolvedRefIds.length === 0) {
      hasUnresolvedCitations = true;
    }
    return {
      id: `md_claim_${idx + 1}`,
      statement: rc.statement,
      referenceIds: resolvedRefIds,
      evidenceStrength: resolvedRefIds.length > 0 && unresolved.length === 0 ? 'preliminary' : 'unknown',
      confidenceNote:
        unresolved.length > 0
          ? `Citation key(s) [${unresolved.join(', ')}] could not be resolved automatically; flagged for review.`
          : resolvedRefIds.length === 0
            ? 'No citation link mapped automatically; verify supporting source.'
            : null,
      status: unresolved.length > 0 || resolvedRefIds.length === 0 ? 'uncertain' : 'supported',
      isGenerated: false,
    };
  });

  if (hasUnresolvedCitations) {
    warnings.push('One or more claim citations could not be resolved reliably and were flagged for manual review.');
  }

  return {
    format: 'markdown_pack',
    items,
    packDraft: {
      title,
      researchQuestion: question || title,
      scope,
      intendedOutcome: outcome,
      date: new Date().toISOString().slice(0, 10),
      claims,
      sourceFacts: bodyFactsLines.join('\n').slice(0, 12000),
      interpretation: '',
      openQuestions,
      tags: ['imported-research'],
      hasUnresolvedCitations,
    },
    errors,
    warnings,
    hasAnyValid: items.some((i) => i.valid) || claims.length > 0,
  };
}

export function commitStagedImport(
  currentState: Pick<AppState, 'curatedLibrary'> & Partial<ClassificationStateInput>,
  preview: ImportStagePreview,
  options: CommitImportOptions
): CommitImportResult {
  const nowMs = options.nowMs ?? Date.now();
  const baseLibrary = currentState.curatedLibrary ?? createDefaultCuratedLibraryState();
  let nextResources = [...baseLibrary.resources];
  let nextPacks = [...baseLibrary.researchPacks];

  let addedCount = 0;
  let mergedCount = 0;
  let skippedCount = 0;
  let failedCount = preview.errors.length;
  const errors = [...preview.errors];
  const tempIdToFinalResourceId = new Map<string, string>();
  const refRefs: ResearchPackReference[] = [];

  for (const staged of preview.items) {
    if (!staged.valid) {
      failedCount++;
      continue;
    }
    if (!staged.include) {
      skippedCount++;
      continue;
    }

    if (staged.duplicateMatch && staged.duplicateAction === 'skip_duplicate') {
      tempIdToFinalResourceId.set(staged.tempId, staged.duplicateMatch.existingId);
      skippedCount++;
    } else if (staged.duplicateMatch && staged.duplicateAction === 'merge_into_existing') {
      const existingIdx = nextResources.findIndex((r) => r.id === staged.duplicateMatch!.existingId);
      if (existingIdx >= 0) {
        const prev = nextResources[existingIdx];
        const mergedNotes = [prev.userNotes.trim(), staged.userNotes.trim()].filter(Boolean).join('\n\n---\n\n');
        nextResources[existingIdx] = {
          ...prev,
          author: prev.author ?? staged.author,
          publisher: prev.publisher ?? staged.publisher,
          publishedDate: prev.publishedDate ?? staged.publishedDate,
          description: prev.description ?? staged.description,
          canonicalUrl: prev.canonicalUrl ?? staged.canonicalUrl,
          sourceUrl: prev.sourceUrl ?? staged.sourceUrl,
          identifiers: {
            ...prev.identifiers,
            doi: prev.identifiers.doi ?? staged.doi,
            isbn: prev.identifiers.isbn ?? staged.isbn,
            arxivId: prev.identifiers.arxivId ?? staged.arxivId,
          },
          tags: Array.from(new Set([...prev.tags, ...staged.tags])),
          userNotes: mergedNotes,
          updatedAtMs: nowMs,
        };
        tempIdToFinalResourceId.set(staged.tempId, prev.id);
        mergedCount++;
      } else {
        // Legacy match cannot mutate legacy store -> store canonical enrichment record linked by canonical identity or skip
        tempIdToFinalResourceId.set(staged.tempId, staged.duplicateMatch.existingId);
        skippedCount++;
      }
    } else {
      const newId = createStableResourceId(
        'res',
        staged.canonicalUrl ?? `${staged.title}_${staged.doi ?? staged.isbn ?? nowMs}`
      );
      const uniqueId = nextResources.some((r) => r.id === newId) ? `${newId}_${addedCount + 1}` : newId;
      const newRecord: CuratedResourceRecord = {
        id: uniqueId,
        kind: normalizeResourceKind(staged.kind),
        title: staged.title.trim(),
        description: staged.description,
        canonicalUrl: staged.canonicalUrl,
        sourceUrl: staged.sourceUrl,
        author: staged.author,
        publisher: staged.publisher,
        publishedDate: staged.publishedDate,
        identifiers: {
          doi: staged.doi,
          isbn: staged.isbn,
          arxivId: staged.arxivId,
        },
        tags: staged.tags,
        prerequisites: [],
        linkedEntities: [],
        userNotes: staged.userNotes,
        highlights: [],
        status: 'queued',
        favorite: false,
        inStudyQueue: true,
        archived: false,
        provenance: staged.provenance,
        verificationStatus: staged.extractionStatus === 'url_metadata' ? 'metadata_fetched' : 'unverified',
        mergedFromIds: [],
        extraMetadata: {
          ...(staged.attachmentRef ? { attachmentRef: staged.attachmentRef } : {}),
          ...(staged.extractionStatus ? { extractionStatus: staged.extractionStatus } : {}),
          ...(staged.extractionNote ? { extractionNote: staged.extractionNote } : {}),
        },
        createdAtMs: nowMs,
        updatedAtMs: nowMs,
      };
      const classifiedRecord = applyAutoClassificationOnImport(
        newRecord,
        currentState,
        baseLibrary.classificationCorrections ?? [],
        nowMs
      );
      nextResources.push(classifiedRecord);
      tempIdToFinalResourceId.set(staged.tempId, uniqueId);
      addedCount++;
    }

    const mappedResourceId = tempIdToFinalResourceId.get(staged.tempId);
    if (mappedResourceId) {
      refRefs.push({
        id: staged.tempId,
        resourceId: mappedResourceId,
        role: staged.sourceRole ?? 'secondary',
        sourceType: staged.kind,
        author: staged.author,
        publisher: staged.publisher,
        publishedDate: staged.publishedDate,
        url: staged.canonicalUrl ?? staged.sourceUrl,
        identifier: staged.doi ?? staged.isbn ?? staged.arxivId ?? null,
        evidenceNotes: staged.extractionNote ?? '',
        userAnnotation: staged.userNotes,
      });
    }
  }

  let committedPackId: string | null = null;
  if (options.targetPackMode === 'new_pack' && (refRefs.length > 0 || (preview.packDraft?.claims.length ?? 0) > 0)) {
    const packTitle = options.newPackTitle?.trim() || preview.packDraft?.title || 'Research Pack';
    const packId = createStableResourceId('pack', `${packTitle}_${nowMs}`);
    const claims = (preview.packDraft?.claims ?? []).map((c) => ({
      ...c,
      referenceIds: c.referenceIds.filter((rid) => refRefs.some((r) => r.id === rid)),
    }));
    const newPack: ResearchPack = {
      id: packId,
      title: packTitle,
      researchQuestion: options.newPackQuestion?.trim() || preview.packDraft?.researchQuestion || packTitle,
      scope: options.newPackScope?.trim() || preview.packDraft?.scope || '',
      intendedOutcome: options.newPackOutcome?.trim() || preview.packDraft?.intendedOutcome || '',
      date: preview.packDraft?.date || new Date(nowMs).toISOString().slice(0, 10),
      references: refRefs,
      claims,
      synthesis: {
        sourceFacts: preview.packDraft?.sourceFacts ?? '',
        interpretation: preview.packDraft?.interpretation ?? '',
        openQuestions: preview.packDraft?.openQuestions ?? [],
        citationIds: refRefs.map((r) => r.id),
        isGenerated: false,
      },
      tags: preview.packDraft?.tags ?? [],
      archived: false,
      createdAtMs: nowMs,
      updatedAtMs: nowMs,
    };
    nextPacks.push(newPack);
    committedPackId = packId;
  } else if (options.targetPackMode === 'existing_pack' && options.existingPackId) {
    const existingPackIdx = nextPacks.findIndex((p) => p.id === options.existingPackId);
    if (existingPackIdx >= 0) {
      const prevPack = nextPacks[existingPackIdx];
      const existingResourceIds = new Set(prevPack.references.map((r) => r.resourceId));
      const newRefsOnly = refRefs.filter((r) => !existingResourceIds.has(r.resourceId));
      const extraClaims = (preview.packDraft?.claims ?? []).map((c, idx) => ({
        ...c,
        id: `${c.id}_${nowMs}_${idx}`,
        referenceIds: c.referenceIds.filter((rid) => refRefs.some((r) => r.id === rid)),
      }));
      nextPacks[existingPackIdx] = {
        ...prevPack,
        references: [...prevPack.references, ...newRefsOnly],
        claims: [...prevPack.claims, ...extraClaims],
        updatedAtMs: nowMs,
      };
      committedPackId = prevPack.id;
    }
  }

  return {
    nextLibrary: {
      ...baseLibrary,
      resources: nextResources,
      researchPacks: nextPacks,
    },
    addedCount,
    mergedCount,
    skippedCount,
    failedCount,
    committedPackId,
    errors,
  };
}

export async function stagePdfFileImport(
  bytes: Uint8Array,
  fileName: string,
  state: Pick<AppState, 'bookResources' | 'videoResources' | 'clxLibrary' | 'explorationItems' | 'curatedLibrary'>,
  provenance: ResourceProvenanceKind = 'file_import'
): Promise<ImportStagePreview> {
  const inspected = await inspectPdfBytes(bytes, fileName);
  const catalog = buildUnifiedCatalog(state);
  const baseTitle = fileName.replace(/\.pdf$/i, '').replace(/[_-]+/g, ' ').trim() || 'PDF Document';

  if (!inspected.ok) {
    return {
      format: 'file_pdf',
      items: [
        {
          tempId: createStableResourceId('pdf_bad', fileName),
          include: false,
          valid: false,
          error: inspected.extractionNote,
          kind: 'pdf',
          title: baseTitle,
          author: inspected.author,
          publisher: null,
          publishedDate: inspected.publishedDate,
          description: inspected.subject,
          sourceUrl: null,
          canonicalUrl: null,
          doi: null,
          isbn: null,
          arxivId: null,
          tags: ['pdf'],
          userNotes: '',
          provenance,
          attachmentRef: inspected.fileName,
          extractionStatus: inspected.extractionStatus,
          extractionNote: inspected.extractionNote,
          duplicateMatch: null,
          duplicateAction: 'skip_duplicate',
        },
      ],
      packDraft: null,
      errors: [inspected.extractionNote],
      warnings: [],
      hasAnyValid: false,
    };
  }

  const item = attachDuplicateStatus(
    {
      tempId: createStableResourceId('pdf', `${inspected.fileName}_${inspected.byteLength}`),
      include: true,
      valid: true,
      error: null,
      kind: 'pdf',
      title: inspected.title || baseTitle,
      author: inspected.author,
      publisher: null,
      publishedDate: inspected.publishedDate,
      description: inspected.subject,
      sourceUrl: null,
      canonicalUrl: null,
      doi: null,
      isbn: null,
      arxivId: null,
      tags: ['pdf'],
      userNotes: inspected.extractedText.slice(0, 8000),
      provenance,
      attachmentRef: inspected.fileName,
      extractionStatus: inspected.extractionStatus,
      extractionNote: inspected.extractionNote,
    },
    catalog
  );

  const warnings =
    inspected.extractionStatus === 'full_text'
      ? []
      : [inspected.extractionNote];

  return {
    format: 'file_pdf',
    items: [item],
    packDraft: null,
    errors: [],
    warnings,
    hasAnyValid: true,
  };
}

export function stageTextFileImport(
  rawText: string,
  fileName: string,
  state: Pick<AppState, 'bookResources' | 'videoResources' | 'clxLibrary' | 'explorationItems' | 'curatedLibrary'>,
  provenance: ResourceProvenanceKind = 'file_import'
): ImportStagePreview {
  if (rawText.length > MAX_TEXT_IMPORT_BYTES) {
    return {
      format: 'file_text',
      items: [],
      packDraft: null,
      errors: [`File "${fileName}" exceeds the 2 MB text import safety cap.`],
      warnings: [],
      hasAnyValid: false,
    };
  }
  const lower = fileName.toLowerCase();
  if (lower.endsWith('.json')) return stageJsonResearchPack(rawText, state);
  if (lower.endsWith('.csv')) return stageCsvImport(rawText, state);
  if (lower.endsWith('.bib')) return stageBibtexImport(rawText, state);
  if (lower.endsWith('.md') || lower.endsWith('.markdown')) {
    const mdPreview = stageMarkdownResearchPack(
      rawText,
      state,
      fileName.replace(/\.(md|markdown)$/i, '').replace(/[_-]+/g, ' ').trim() || 'Markdown Research'
    );
    if (mdPreview.hasAnyValid) return mdPreview;
  }

  const trimmed = rawText.trim();
  if (!trimmed) {
    return {
      format: 'file_text',
      items: [],
      packDraft: null,
      errors: [`File "${fileName}" is empty.`],
      warnings: [],
      hasAnyValid: false,
    };
  }

  const catalog = buildUnifiedCatalog(state);
  const title = fileName.replace(/\.(txt|md|markdown)$/i, '').replace(/[_-]+/g, ' ').trim() || 'Text Note';
  const item = attachDuplicateStatus(
    {
      tempId: createStableResourceId('txt', `${fileName}_${trimmed.slice(0, 48)}`),
      include: true,
      valid: true,
      error: null,
      kind: 'research_note',
      title,
      author: null,
      publisher: null,
      publishedDate: null,
      description: `Imported local file (${fileName})`,
      sourceUrl: null,
      canonicalUrl: null,
      doi: null,
      isbn: null,
      arxivId: null,
      tags: ['file-import'],
      userNotes: trimmed.slice(0, 12000),
      provenance,
      attachmentRef: fileName,
      extractionStatus: 'text_file',
      extractionNote: `Imported local text from ${fileName} (${trimmed.length} chars).`,
    },
    catalog
  );

  return {
    format: 'file_text',
    items: [item],
    packDraft: null,
    errors: [],
    warnings: [],
    hasAnyValid: true,
  };
}
