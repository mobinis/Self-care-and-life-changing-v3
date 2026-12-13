import type { AppState, JournalEntry } from '../types';
import { computeDeterministicChecksum } from './backupRestore';
import { FRANKLIN_VIRTUES } from './virtueEngine';

export interface JournalStorageLike {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem?(key: string): void;
}

export const JOURNAL_HUB_STORAGE_KEY = 'cairn_journal_hub_v1';
export const JOURNAL_HUB_SCHEMA_VERSION = 1;
export const JOURNAL_MAX_BODY_LENGTH = 50_000;
export const JOURNAL_MAX_TITLE_LENGTH = 160;

export type JournalEntryType =
  | 'freewrite'
  | 'daily_checkin'
  | 'study_note'
  | 'cbt_reframe'
  | 'defusion'
  | 'review';

export type JournalLinkTargetType =
  | 'goal'
  | 'roadmap'
  | 'timeblock'
  | 'book'
  | 'video'
  | 'checkin'
  | 'domain'
  | 'virtue'
  | 'exploration'
  | 'lesson';

export interface JournalEntityLink {
  targetType: JournalLinkTargetType;
  targetId: string;
  labelSnapshot: string;
}

export interface ResolvedJournalLink extends JournalEntityLink {
  exists: boolean;
  resolvedTitle: string;
}

export interface JournalEntryMetadata {
  entryId: string;
  title: string;
  entryType: JournalEntryType;
  createdAtUtc: string;
  updatedAtUtc: string;
  archivedAtUtc: string | null;
  deletedAtUtc: string | null;
  links: JournalEntityLink[];
  rewriteOriginalBody?: string | null;
  rewriteProviderLabel?: string | null;
}

export interface JournalDraftState {
  draftId: string;
  editingEntryId: string | null;
  title: string;
  body: string;
  mood: number;
  tagsRaw: string;
  entryType: JournalEntryType;
  links: JournalEntityLink[];
  updatedAtUtc: string;
}

export interface JournalHubStorePayload {
  schemaVersion: number;
  metadataById: Record<string, JournalEntryMetadata>;
  draft: JournalDraftState | null;
}

export interface HydratedJournalEntry {
  id: string;
  dateStr: string;
  title: string;
  body: string;
  mood: number;
  tags: string[];
  entryType: JournalEntryType;
  createdAtUtc: string;
  updatedAtUtc: string;
  archivedAtUtc: string | null;
  deletedAtUtc: string | null;
  links: JournalEntityLink[];
  timeBlockingSessionDate?: string;
  rewriteOriginalBody?: string | null;
  rewriteProviderLabel?: string | null;
}

export type JournalFilterView = 'recent' | 'calendar' | 'linked' | 'archived' | 'trash';

export interface JournalFilterOptions {
  query: string;
  view: JournalFilterView;
  dateStr: string;
  tag: string;
  entryType: 'all' | JournalEntryType;
  mood: 'all' | number;
  targetType: 'all' | JournalLinkTargetType;
}

export interface JournalValidationResult {
  valid: boolean;
  error?: string;
  normalizedTitle: string;
  normalizedBody: string;
  normalizedTags: string[];
  normalizedMood: number;
}

export interface JournalDraftSaveResult {
  ok: boolean;
  status: 'saved' | 'error';
  draft: JournalDraftState | null;
  error?: string;
}

export interface JournalBackupEnvelope {
  schemaVersion: number;
  exportedAtUtc: string;
  checksum: string;
  entries: JournalEntry[];
  metadataById: Record<string, JournalEntryMetadata>;
}

export interface JournalPrivacyHomeSummary {
  todayCount: number;
  totalActiveCount: number;
}

function getStorage(override?: JournalStorageLike): JournalStorageLike | null {
  if (override) return override;
  if (typeof window !== 'undefined' && window.localStorage) {
    return window.localStorage;
  }
  return null;
}

export function createDefaultJournalFilters(): JournalFilterOptions {
  return {
    query: '',
    view: 'recent',
    dateStr: '',
    tag: '',
    entryType: 'all',
    mood: 'all',
    targetType: 'all',
  };
}

export function hasActiveJournalFilters(filters: JournalFilterOptions): boolean {
  return Boolean(
    filters.query.trim() ||
      filters.dateStr.trim() ||
      filters.tag.trim() ||
      filters.entryType !== 'all' ||
      filters.mood !== 'all' ||
      filters.targetType !== 'all' ||
      filters.view !== 'recent'
  );
}

/**
 * Formats a UTC ISO timestamp as YYYY-MM-DD in the target IANA timezone (or device local timezone).
 */
export function toLocalDateKey(utcIso: string, timeZone?: string): string {
  const parsed = new Date(utcIso);
  if (Number.isNaN(parsed.getTime())) {
    return new Date().toISOString().slice(0, 10);
  }
  try {
    const formatter = new Intl.DateTimeFormat('en-CA', {
      timeZone: timeZone || Intl.DateTimeFormat().resolvedOptions().timeZone,
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
    });
    const parts = formatter.formatToParts(parsed);
    const y = parts.find(p => p.type === 'year')?.value;
    const m = parts.find(p => p.type === 'month')?.value;
    const d = parts.find(p => p.type === 'day')?.value;
    if (y && m && d) return `${y}-${m}-${d}`;
  } catch {
    // Fallback if invalid timezone string supplied
  }
  const yr = parsed.getFullYear();
  const mo = String(parsed.getMonth() + 1).padStart(2, '0');
  const dy = String(parsed.getDate()).padStart(2, '0');
  return `${yr}-${mo}-${dy}`;
}

export function formatJournalTimestampLocal(utcIso: string, timeZone?: string): string {
  const parsed = new Date(utcIso);
  if (Number.isNaN(parsed.getTime())) return utcIso;
  try {
    return new Intl.DateTimeFormat('en-US', {
      timeZone: timeZone || Intl.DateTimeFormat().resolvedOptions().timeZone,
      month: 'short',
      day: 'numeric',
      year: 'numeric',
      hour: 'numeric',
      minute: '2-digit',
    }).format(parsed);
  } catch {
    return parsed.toISOString().slice(0, 16).replace('T', ' ');
  }
}

export function normalizeJournalSearchText(input: string): string {
  return (input || '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .normalize('NFKC')
    .toLowerCase()
    .replace(/[\u2018\u2019\u201C\u201D.,!?;:()\[\]{}'"\\/]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

export function normalizeJournalTags(rawOrList: string | string[]): string[] {
  const parts = Array.isArray(rawOrList) ? rawOrList : rawOrList.split(',');
  const seen = new Set<string>();
  const result: string[] = [];
  for (const part of parts) {
    const trimmed = part.trim().normalize('NFKC');
    if (!trimmed) continue;
    const tag = trimmed.startsWith('#') ? trimmed : `#${trimmed}`;
    const lower = tag.toLowerCase();
    if (!seen.has(lower)) {
      seen.add(lower);
      result.push(tag);
    }
  }
  return result;
}

export function validateJournalEntryInput(input: {
  title?: string;
  body: string;
  mood: number;
  tags: string | string[];
}): JournalValidationResult {
  const normalizedBody = (input.body || '').normalize('NFKC').trim();
  const normalizedTitle = (input.title || '').normalize('NFKC').trim();
  const normalizedMood = Number.isFinite(input.mood)
    ? Math.max(0, Math.min(4, Math.round(input.mood)))
    : 3;
  const normalizedTags = normalizeJournalTags(input.tags);

  if (!normalizedBody) {
    return {
      valid: false,
      error: 'Please write something in your reflection before saving.',
      normalizedTitle,
      normalizedBody,
      normalizedTags,
      normalizedMood,
    };
  }

  if (normalizedBody.length > JOURNAL_MAX_BODY_LENGTH) {
    return {
      valid: false,
      error: `Reflection is too long (${normalizedBody.length.toLocaleString()} / ${JOURNAL_MAX_BODY_LENGTH.toLocaleString()} characters).`,
      normalizedTitle,
      normalizedBody,
      normalizedTags,
      normalizedMood,
    };
  }

  if (normalizedTitle.length > JOURNAL_MAX_TITLE_LENGTH) {
    return {
      valid: false,
      error: `Title must be ${JOURNAL_MAX_TITLE_LENGTH} characters or fewer.`,
      normalizedTitle,
      normalizedBody,
      normalizedTags,
      normalizedMood,
    };
  }

  return {
    valid: true,
    normalizedTitle,
    normalizedBody,
    normalizedTags,
    normalizedMood,
  };
}

function emptyStorePayload(): JournalHubStorePayload {
  return {
    schemaVersion: JOURNAL_HUB_SCHEMA_VERSION,
    metadataById: {},
    draft: null,
  };
}

function sanitizeLinks(raw: unknown): JournalEntityLink[] {
  if (!Array.isArray(raw)) return [];
  const allowed: Set<JournalLinkTargetType> = new Set([
    'goal',
    'roadmap',
    'timeblock',
    'book',
    'video',
    'checkin',
    'domain',
    'virtue',
    'exploration',
    'lesson',
  ]);
  const out: JournalEntityLink[] = [];
  const seen = new Set<string>();
  for (const item of raw) {
    if (!item || typeof item !== 'object') continue;
    const obj = item as Partial<JournalEntityLink>;
    if (!obj.targetType || !allowed.has(obj.targetType) || typeof obj.targetId !== 'string' || !obj.targetId.trim()) {
      continue;
    }
    const key = `${obj.targetType}:${obj.targetId}`;
    if (seen.has(key)) continue;
    seen.add(key);
    out.push({
      targetType: obj.targetType,
      targetId: obj.targetId.trim(),
      labelSnapshot: typeof obj.labelSnapshot === 'string' && obj.labelSnapshot.trim()
        ? obj.labelSnapshot.trim()
        : obj.targetId.trim(),
    });
  }
  return out;
}

function sanitizeMetadataRecord(entryId: string, raw: unknown): JournalEntryMetadata | null {
  if (!raw || typeof raw !== 'object') return null;
  const r = raw as Partial<JournalEntryMetadata>;
  const validTypes: Set<JournalEntryType> = new Set([
    'freewrite',
    'daily_checkin',
    'study_note',
    'cbt_reframe',
    'defusion',
    'review',
  ]);
  return {
    entryId,
    title: typeof r.title === 'string' ? r.title.slice(0, JOURNAL_MAX_TITLE_LENGTH) : '',
    entryType: r.entryType && validTypes.has(r.entryType) ? r.entryType : 'freewrite',
    createdAtUtc:
      typeof r.createdAtUtc === 'string' && !Number.isNaN(Date.parse(r.createdAtUtc))
        ? r.createdAtUtc
        : new Date().toISOString(),
    updatedAtUtc:
      typeof r.updatedAtUtc === 'string' && !Number.isNaN(Date.parse(r.updatedAtUtc))
        ? r.updatedAtUtc
        : new Date().toISOString(),
    archivedAtUtc:
      typeof r.archivedAtUtc === 'string' && !Number.isNaN(Date.parse(r.archivedAtUtc))
        ? r.archivedAtUtc
        : null,
    deletedAtUtc:
      typeof r.deletedAtUtc === 'string' && !Number.isNaN(Date.parse(r.deletedAtUtc))
        ? r.deletedAtUtc
        : null,
    links: sanitizeLinks(r.links),
    rewriteOriginalBody: typeof r.rewriteOriginalBody === 'string' ? r.rewriteOriginalBody : null,
    rewriteProviderLabel: typeof r.rewriteProviderLabel === 'string' ? r.rewriteProviderLabel : null,
  };
}

export function loadJournalHubStore(storageOverride?: JournalStorageLike): JournalHubStorePayload {
  const storage = getStorage(storageOverride);
  if (!storage) return emptyStorePayload();
  try {
    const raw = storage.getItem(JOURNAL_HUB_STORAGE_KEY);
    if (!raw) return emptyStorePayload();
    const parsed = JSON.parse(raw);
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      return emptyStorePayload();
    }
    const metadataById: Record<string, JournalEntryMetadata> = {};
    if (parsed.metadataById && typeof parsed.metadataById === 'object' && !Array.isArray(parsed.metadataById)) {
      for (const [entryId, metaRaw] of Object.entries(parsed.metadataById)) {
        const clean = sanitizeMetadataRecord(entryId, metaRaw);
        if (clean) metadataById[entryId] = clean;
      }
    }
    let draft: JournalDraftState | null = null;
    if (parsed.draft && typeof parsed.draft === 'object') {
      const d = parsed.draft as Partial<JournalDraftState>;
      const body = typeof d.body === 'string' ? d.body : '';
      const title = typeof d.title === 'string' ? d.title : '';
      const links = sanitizeLinks(d.links);
      if (body.trim() || title.trim() || links.length > 0) {
        draft = {
          draftId: typeof d.draftId === 'string' && d.draftId ? d.draftId : 'draft_active',
          editingEntryId: typeof d.editingEntryId === 'string' ? d.editingEntryId : null,
          title,
          body,
          mood: typeof d.mood === 'number' && Number.isFinite(d.mood) ? Math.max(0, Math.min(4, Math.round(d.mood))) : 3,
          tagsRaw: typeof d.tagsRaw === 'string' ? d.tagsRaw : '#focus, #peace',
          entryType: d.entryType || 'freewrite',
          links,
          updatedAtUtc:
            typeof d.updatedAtUtc === 'string' && !Number.isNaN(Date.parse(d.updatedAtUtc))
              ? d.updatedAtUtc
              : new Date().toISOString(),
        };
      }
    }
    return {
      schemaVersion: JOURNAL_HUB_SCHEMA_VERSION,
      metadataById,
      draft,
    };
  } catch {
    return emptyStorePayload();
  }
}

function writeJournalHubStore(
  payload: JournalHubStorePayload,
  storageOverride?: JournalStorageLike
): { ok: boolean; error?: string } {
  const storage = getStorage(storageOverride);
  if (!storage) return { ok: false, error: 'Local storage unavailable.' };
  try {
    storage.setItem(JOURNAL_HUB_STORAGE_KEY, JSON.stringify(payload));
    return { ok: true };
  } catch (err: unknown) {
    return {
      ok: false,
      error: err instanceof Error ? err.message : 'Unable to save locally (storage limit reached).',
    };
  }
}

export function saveJournalDraft(
  draftInput: Omit<JournalDraftState, 'draftId' | 'updatedAtUtc'> & { draftId?: string },
  storageOverride?: JournalStorageLike,
  nowIso: string = new Date().toISOString()
): JournalDraftSaveResult {
  const store = loadJournalHubStore(storageOverride);
  const hasContent = Boolean(
    draftInput.body.trim() || draftInput.title.trim() || draftInput.links.length > 0
  );
  if (!hasContent) {
    const nextStore: JournalHubStorePayload = { ...store, draft: null };
    const written = writeJournalHubStore(nextStore, storageOverride);
    return {
      ok: written.ok,
      status: written.ok ? 'saved' : 'error',
      draft: null,
      error: written.error,
    };
  }

  const nextDraft: JournalDraftState = {
    draftId: draftInput.draftId || 'draft_active',
    editingEntryId: draftInput.editingEntryId || null,
    title: draftInput.title.slice(0, JOURNAL_MAX_TITLE_LENGTH),
    body: draftInput.body.slice(0, JOURNAL_MAX_BODY_LENGTH),
    mood: Math.max(0, Math.min(4, Math.round(draftInput.mood))),
    tagsRaw: draftInput.tagsRaw,
    entryType: draftInput.entryType || 'freewrite',
    links: sanitizeLinks(draftInput.links),
    updatedAtUtc: nowIso,
  };

  const written = writeJournalHubStore({ ...store, draft: nextDraft }, storageOverride);
  return {
    ok: written.ok,
    status: written.ok ? 'saved' : 'error',
    draft: written.ok ? nextDraft : store.draft,
    error: written.error,
  };
}

export function loadJournalDraft(storageOverride?: JournalStorageLike): JournalDraftState | null {
  return loadJournalHubStore(storageOverride).draft;
}

export function clearJournalDraft(storageOverride?: JournalStorageLike): boolean {
  const store = loadJournalHubStore(storageOverride);
  return writeJournalHubStore({ ...store, draft: null }, storageOverride).ok;
}

export function clearAllJournalHubStore(storageOverride?: JournalStorageLike): void {
  const storage = getStorage(storageOverride);
  if (!storage) return;
  try {
    if (storage.removeItem) {
      storage.removeItem(JOURNAL_HUB_STORAGE_KEY);
    } else {
      storage.setItem(JOURNAL_HUB_STORAGE_KEY, JSON.stringify(emptyStorePayload()));
    }
  } catch {
    // ignore cleanup failure
  }
}

export function upsertJournalEntryMetadata(
  entryId: string,
  patch: {
    title?: string;
    entryType?: JournalEntryType;
    links?: JournalEntityLink[];
    archivedAtUtc?: string | null;
    deletedAtUtc?: string | null;
    createdAtUtc?: string;
    rewriteOriginalBody?: string | null;
    rewriteProviderLabel?: string | null;
  },
  storageOverride?: JournalStorageLike,
  nowIso: string = new Date().toISOString()
): JournalHubStorePayload {
  const store = loadJournalHubStore(storageOverride);
  const existing = store.metadataById[entryId];
  const nextMeta: JournalEntryMetadata = {
    entryId,
    title: patch.title !== undefined ? patch.title.trim().slice(0, JOURNAL_MAX_TITLE_LENGTH) : existing?.title ?? '',
    entryType: patch.entryType !== undefined ? patch.entryType : existing?.entryType ?? 'freewrite',
    createdAtUtc: patch.createdAtUtc ?? existing?.createdAtUtc ?? nowIso,
    updatedAtUtc: nowIso,
    archivedAtUtc: patch.archivedAtUtc !== undefined ? patch.archivedAtUtc : existing?.archivedAtUtc ?? null,
    deletedAtUtc: patch.deletedAtUtc !== undefined ? patch.deletedAtUtc : existing?.deletedAtUtc ?? null,
    links: patch.links !== undefined ? sanitizeLinks(patch.links) : existing?.links ?? [],
    rewriteOriginalBody:
      patch.rewriteOriginalBody !== undefined
        ? patch.rewriteOriginalBody
        : existing?.rewriteOriginalBody ?? null,
    rewriteProviderLabel:
      patch.rewriteProviderLabel !== undefined
        ? patch.rewriteProviderLabel
        : existing?.rewriteProviderLabel ?? null,
  };
  const nextStore: JournalHubStorePayload = {
    ...store,
    metadataById: {
      ...store.metadataById,
      [entryId]: nextMeta,
    },
  };
  writeJournalHubStore(nextStore, storageOverride);
  return nextStore;
}

export function archiveJournalEntryMeta(
  entryId: string,
  archived: boolean,
  storageOverride?: JournalStorageLike,
  nowIso: string = new Date().toISOString()
): JournalHubStorePayload {
  return upsertJournalEntryMetadata(
    entryId,
    {
      archivedAtUtc: archived ? nowIso : null,
      deletedAtUtc: archived ? null : undefined,
    },
    storageOverride,
    nowIso
  );
}

export function softDeleteJournalEntryMeta(
  entryId: string,
  storageOverride?: JournalStorageLike,
  nowIso: string = new Date().toISOString()
): JournalHubStorePayload {
  return upsertJournalEntryMetadata(
    entryId,
    { deletedAtUtc: nowIso },
    storageOverride,
    nowIso
  );
}

export function restoreJournalEntryMeta(
  entryId: string,
  storageOverride?: JournalStorageLike,
  nowIso: string = new Date().toISOString()
): JournalHubStorePayload {
  return upsertJournalEntryMetadata(
    entryId,
    { deletedAtUtc: null, archivedAtUtc: null },
    storageOverride,
    nowIso
  );
}

export function purgeJournalEntryMeta(
  entryId: string,
  storageOverride?: JournalStorageLike
): JournalHubStorePayload {
  const store = loadJournalHubStore(storageOverride);
  const nextMeta = { ...store.metadataById };
  delete nextMeta[entryId];
  const nextStore: JournalHubStorePayload = {
    ...store,
    metadataById: nextMeta,
  };
  writeJournalHubStore(nextStore, storageOverride);
  return nextStore;
}

function inferEntryCreatedAtUtc(entry: JournalEntry): string {
  const idMatch = entry.id.match(/^jr_(\d{10,15})$/);
  if (idMatch) {
    const ms = Number(idMatch[1]);
    if (Number.isFinite(ms) && ms > 946684800000) {
      return new Date(ms).toISOString();
    }
  }
  if (/^\d{4}-\d{2}-\d{2}$/.test(entry.d)) {
    return `${entry.d}T12:00:00.000Z`;
  }
  return new Date(0).toISOString();
}

function inferDefaultEntryType(entry: JournalEntry): JournalEntryType {
  if (entry.g.includes('#mood_checkin')) return 'daily_checkin';
  if (entry.g.includes('#defusion')) return 'defusion';
  if (entry.g.includes('#study_note')) return 'study_note';
  if (entry.g.includes('#review')) return 'review';
  return 'freewrite';
}

export function buildHydratedJournalEntries(
  jr: JournalEntry[],
  store: JournalHubStorePayload
): HydratedJournalEntry[] {
  const list = (jr || []).map((entry, idx) => {
    const meta = store.metadataById[entry.id];
    const fallbackUtc = inferEntryCreatedAtUtc(entry);
    const links = [...(meta?.links || [])];
    if (entry.timeBlockingSessionDate && !links.some(l => l.targetType === 'timeblock' && l.targetId === entry.timeBlockingSessionDate)) {
      links.push({
        targetType: 'timeblock',
        targetId: entry.timeBlockingSessionDate,
        labelSnapshot: `Time Blocking (${entry.timeBlockingSessionDate})`,
      });
    }

    return {
      id: entry.id,
      dateStr: entry.d,
      title: meta?.title || '',
      body: entry.t || '',
      mood: typeof entry.m === 'number' ? entry.m : 3,
      tags: Array.isArray(entry.g) ? entry.g : [],
      entryType: meta?.entryType || inferDefaultEntryType(entry),
      createdAtUtc: meta?.createdAtUtc || fallbackUtc,
      updatedAtUtc: meta?.updatedAtUtc || fallbackUtc,
      archivedAtUtc: meta?.archivedAtUtc ?? null,
      deletedAtUtc: meta?.deletedAtUtc ?? null,
      links,
      timeBlockingSessionDate: entry.timeBlockingSessionDate,
      rewriteOriginalBody: meta?.rewriteOriginalBody ?? null,
      rewriteProviderLabel: meta?.rewriteProviderLabel ?? null,
      _idx: idx,
    };
  });

  // Sort newest-first reliably by dateStr desc then createdAtUtc desc then original order
  list.sort((a, b) => {
    const dCmp = b.dateStr.localeCompare(a.dateStr);
    if (dCmp !== 0) return dCmp;
    const tCmp = b.createdAtUtc.localeCompare(a.createdAtUtc);
    if (tCmp !== 0) return tCmp;
    return a._idx - b._idx;
  });

  return list.map(({ _idx: _, ...rest }) => rest);
}

export function filterJournalEntries(
  entries: HydratedJournalEntry[],
  filters: JournalFilterOptions
): HydratedJournalEntry[] {
  const normQuery = normalizeJournalSearchText(filters.query);
  const normTag = filters.tag.trim().toLowerCase();

  return entries.filter(entry => {
    if (filters.view === 'trash') {
      if (!entry.deletedAtUtc) return false;
    } else if (filters.view === 'archived') {
      if (entry.deletedAtUtc || !entry.archivedAtUtc) return false;
    } else {
      if (entry.deletedAtUtc || entry.archivedAtUtc) return false;
      if (filters.view === 'linked' && entry.links.length === 0) return false;
    }

    if (filters.dateStr && entry.dateStr !== filters.dateStr) return false;
    if (filters.entryType !== 'all' && entry.entryType !== filters.entryType) return false;
    if (filters.mood !== 'all' && entry.mood !== filters.mood) return false;
    if (filters.targetType !== 'all' && !entry.links.some(l => l.targetType === filters.targetType)) {
      return false;
    }
    if (normTag && !entry.tags.some(t => t.toLowerCase() === normTag || t.toLowerCase().includes(normTag))) {
      return false;
    }

    if (normQuery) {
      const haystack = normalizeJournalSearchText(
        [
          entry.title,
          entry.body,
          entry.dateStr,
          entry.tags.join(' '),
          entry.links.map(l => l.labelSnapshot).join(' '),
        ].join(' ')
      );
      const tokens = normQuery.split(/\s+/).filter(Boolean);
      if (!tokens.every(token => haystack.includes(token))) return false;
    }

    return true;
  });
}

export function buildJournalLinkCandidates(state: Partial<AppState>): JournalEntityLink[] {
  const items: JournalEntityLink[] = [];

  for (const goal of state.connectedGoals || []) {
    items.push({ targetType: 'goal', targetId: goal.id, labelSnapshot: goal.title });
  }
  for (const rGoal of state.roadmapGoals || []) {
    items.push({ targetType: 'roadmap', targetId: rGoal.id, labelSnapshot: rGoal.title });
  }
  for (const block of state.connectedTimeBlocks || []) {
    items.push({
      targetType: 'timeblock',
      targetId: block.id,
      labelSnapshot: `${block.title} (${block.date} ${block.startTime})`,
    });
  }
  for (const tb of state.timeBlocks || []) {
    items.push({
      targetType: 'timeblock',
      targetId: tb.id,
      labelSnapshot: `${tb.title}${tb.date ? ` (${tb.date})` : ''}`,
    });
  }
  for (const book of state.bookResources || []) {
    items.push({ targetType: 'book', targetId: book.id, labelSnapshot: book.title });
  }
  for (const video of state.videoResources || []) {
    items.push({ targetType: 'video', targetId: video.id, labelSnapshot: video.title });
  }
  for (const dom of state.connectedDomains || []) {
    items.push({ targetType: 'domain', targetId: dom.id, labelSnapshot: dom.name });
  }
  for (const exp of state.explorationItems || []) {
    items.push({ targetType: 'exploration', targetId: exp.id, labelSnapshot: exp.title });
  }
  for (const lesson of state.learnedItems || []) {
    items.push({ targetType: 'lesson', targetId: lesson.id, labelSnapshot: lesson.title });
  }
  if (Array.isArray(state.virtueRecords)) {
    for (const virtue of FRANKLIN_VIRTUES) {
      items.push({ targetType: 'virtue', targetId: virtue.key, labelSnapshot: virtue.name });
    }
  }

  return items;
}

export function buildAllGrowthJournalLinkCandidates(state: Partial<AppState>): JournalEntityLink[] {
  const base = buildJournalLinkCandidates(state);
  if (Array.isArray(state.virtueRecords)) return base;
  return [
    ...base,
    ...FRANKLIN_VIRTUES.map(v => ({
      targetType: 'virtue' as const,
      targetId: v.key,
      labelSnapshot: v.name,
    })),
  ];
}

export function resolveJournalLinks(
  links: JournalEntityLink[],
  state: Partial<AppState>
): ResolvedJournalLink[] {
  return links.map(link => {
    switch (link.targetType) {
      case 'goal': {
        const g = (state.connectedGoals || []).find(item => item.id === link.targetId);
        return {
          ...link,
          exists: Boolean(g),
          resolvedTitle: g ? g.title : `${link.labelSnapshot} (Linked item removed)`,
        };
      }
      case 'roadmap': {
        const rg = (state.roadmapGoals || []).find(item => item.id === link.targetId);
        const rs = (state.roadmapSteps || []).find(item => item.id === link.targetId);
        const found = rg || rs;
        return {
          ...link,
          exists: Boolean(found),
          resolvedTitle: found ? found.title : `${link.labelSnapshot} (Linked item removed)`,
        };
      }
      case 'timeblock': {
        const cb = (state.connectedTimeBlocks || []).find(item => item.id === link.targetId);
        const tb = (state.timeBlocks || []).find(item => item.id === link.targetId);
        const dateSessionExists =
          /^\d{4}-\d{2}-\d{2}$/.test(link.targetId) &&
          ((state.connectedTimeBlocks || []).some(b => b.date === link.targetId) ||
            (state.timeBlocks || []).some(b => b.date === link.targetId));
        const foundTitle = cb?.title || tb?.title;
        return {
          ...link,
          exists: Boolean(foundTitle || dateSessionExists),
          resolvedTitle: foundTitle || (dateSessionExists ? link.labelSnapshot : `${link.labelSnapshot} (Linked item removed)`),
        };
      }
      case 'book': {
        const b = (state.bookResources || []).find(item => item.id === link.targetId);
        return {
          ...link,
          exists: Boolean(b),
          resolvedTitle: b ? b.title : `${link.labelSnapshot} (Linked item removed)`,
        };
      }
      case 'video': {
        const v = (state.videoResources || []).find(item => item.id === link.targetId);
        return {
          ...link,
          exists: Boolean(v),
          resolvedTitle: v ? v.title : `${link.labelSnapshot} (Linked item removed)`,
        };
      }
      case 'domain': {
        const d = (state.connectedDomains || []).find(item => item.id === link.targetId);
        return {
          ...link,
          exists: Boolean(d),
          resolvedTitle: d ? d.name : `${link.labelSnapshot} (Linked item removed)`,
        };
      }
      case 'exploration': {
        const e = (state.explorationItems || []).find(item => item.id === link.targetId);
        return {
          ...link,
          exists: Boolean(e),
          resolvedTitle: e ? e.title : `${link.labelSnapshot} (Linked item removed)`,
        };
      }
      case 'lesson': {
        const l = (state.learnedItems || []).find(item => item.id === link.targetId);
        return {
          ...link,
          exists: Boolean(l),
          resolvedTitle: l ? l.title : `${link.labelSnapshot} (Linked item removed)`,
        };
      }
      case 'virtue': {
        const fv = FRANKLIN_VIRTUES.find(item => item.key === link.targetId);
        return {
          ...link,
          exists: Boolean(fv),
          resolvedTitle: fv ? fv.name : `${link.labelSnapshot} (Linked item removed)`,
        };
      }
      case 'checkin':
        return {
          ...link,
          exists: true,
          resolvedTitle: link.labelSnapshot,
        };
    }
  });
}

/**
 * Privacy Boundary Guarantee: Returns ONLY structured integer counts for Home / Insights.
 * Never includes private titles, entry text, tags, or mood prose.
 */
export function createPrivacyRedactedHomeSummary(
  entries: HydratedJournalEntry[],
  todayStr: string
): JournalPrivacyHomeSummary {
  const active = entries.filter(e => !e.deletedAtUtc && !e.archivedAtUtc);
  return {
    todayCount: active.filter(e => e.dateStr === todayStr).length,
    totalActiveCount: active.length,
  };
}

export function exportJournalHubSnapshot(
  entries: JournalEntry[],
  storageOverride?: JournalStorageLike,
  nowIso: string = new Date().toISOString()
): JournalBackupEnvelope {
  const store = loadJournalHubStore(storageOverride);
  const bodyPayload = JSON.stringify({
    schemaVersion: JOURNAL_HUB_SCHEMA_VERSION,
    entries,
    metadataById: store.metadataById,
  });
  return {
    schemaVersion: JOURNAL_HUB_SCHEMA_VERSION,
    exportedAtUtc: nowIso,
    checksum: computeDeterministicChecksum(bodyPayload),
    entries,
    metadataById: store.metadataById,
  };
}

export function validateAndImportJournalHubSnapshot(
  rawJson: string,
  storageOverride?: JournalStorageLike
): {
  valid: boolean;
  error?: string;
  entries?: JournalEntry[];
  metadataCount?: number;
} {
  if (!rawJson || !rawJson.trim()) {
    return { valid: false, error: 'Journal backup payload is empty.' };
  }
  let parsed: unknown;
  try {
    parsed = JSON.parse(rawJson);
  } catch {
    return { valid: false, error: 'Malformed JSON in journal backup file.' };
  }
  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
    return { valid: false, error: 'Backup root must be a JSON object.' };
  }

  const obj = parsed as Partial<JournalBackupEnvelope>;
  if (obj.schemaVersion !== JOURNAL_HUB_SCHEMA_VERSION) {
    return {
      valid: false,
      error: `Unsupported journal backup schema version: ${String(obj.schemaVersion)}.`,
    };
  }
  if (!Array.isArray(obj.entries)) {
    return { valid: false, error: 'Journal backup is missing a valid entries list.' };
  }
  if (!obj.metadataById || typeof obj.metadataById !== 'object' || Array.isArray(obj.metadataById)) {
    return { valid: false, error: 'Journal backup metadata dictionary is missing or invalid.' };
  }

  const normalizedEntries: JournalEntry[] = [];
  for (const item of obj.entries) {
    if (!item || typeof item !== 'object') {
      return { valid: false, error: 'Invalid entry record inside journal backup.' };
    }
    const e = item as Partial<JournalEntry>;
    if (typeof e.id !== 'string' || !e.id.trim() || typeof e.d !== 'string' || typeof e.t !== 'string') {
      return { valid: false, error: 'Corrupt journal entry missing required id, date, or text.' };
    }
    normalizedEntries.push({
      id: e.id,
      d: e.d,
      m: typeof e.m === 'number' && Number.isFinite(e.m) ? Math.max(0, Math.min(4, e.m)) : 3,
      t: e.t,
      g: Array.isArray(e.g) ? e.g.filter((tag): tag is string => typeof tag === 'string') : [],
      timeBlockingSessionDate:
        typeof e.timeBlockingSessionDate === 'string' ? e.timeBlockingSessionDate : undefined,
    });
  }

  if (typeof obj.checksum === 'string' && obj.checksum.startsWith('chk_')) {
    const recomputed = computeDeterministicChecksum(
      JSON.stringify({
        schemaVersion: obj.schemaVersion,
        entries: obj.entries,
        metadataById: obj.metadataById,
      })
    );
    if (recomputed !== obj.checksum) {
      return { valid: false, error: 'Journal backup checksum mismatch — file was modified or corrupted.' };
    }
  }

  const nextMeta: Record<string, JournalEntryMetadata> = {};
  for (const [id, rawMeta] of Object.entries(obj.metadataById)) {
    const clean = sanitizeMetadataRecord(id, rawMeta);
    if (clean) nextMeta[id] = clean;
  }

  const currentStore = loadJournalHubStore(storageOverride);
  writeJournalHubStore(
    {
      schemaVersion: JOURNAL_HUB_SCHEMA_VERSION,
      metadataById: nextMeta,
      draft: currentStore.draft,
    },
    storageOverride
  );

  return {
    valid: true,
    entries: normalizedEntries,
    metadataCount: Object.keys(nextMeta).length,
  };
}
