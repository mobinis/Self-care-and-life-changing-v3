import type { BookResourceItem, VideoResourceItem } from '../types';

export const SEEDED_SAMPLE_BOOK_IDS: ReadonlySet<string> = new Set([
  'book_carnegie',
  'book_boundaries',
  'book_crucial_convos',
  'book_permission_feel',
]);

export const SEEDED_SAMPLE_VIDEO_IDS: ReadonlySet<string> = new Set([
  'vid_breathing',
  'vid_listening',
  'vid_boundaries',
  'vid_conflict',
  'vid_confidence',
  'vid_friends',
  'vid_eq_emotions',
]);

export function isSeededSampleBook(book: Pick<BookResourceItem, 'id'>): boolean {
  return SEEDED_SAMPLE_BOOK_IDS.has(book.id);
}

export function isSeededSampleVideo(
  video: Pick<VideoResourceItem, 'id' | 'isCustom'>
): boolean {
  return !video.isCustom && SEEDED_SAMPLE_VIDEO_IDS.has(video.id);
}

export function removeSeededSampleBooks<T extends Pick<BookResourceItem, 'id'>>(
  books: readonly T[]
): T[] {
  return books.filter((b) => !isSeededSampleBook(b));
}

export function removeSeededSampleVideos<
  T extends Pick<VideoResourceItem, 'id' | 'isCustom'>
>(videos: readonly T[]): T[] {
  return videos.filter((v) => !isSeededSampleVideo(v));
}

/**
 * Exact bounded reading progress percentage (0..100).
 * Falls back to chapter completion percent only if totalPages <= 0.
 */
export function calcReadingPercent(
  pagesRead: number,
  totalPages: number,
  chapters?: ReadonlyArray<{ read: boolean }>
): number {
  if (Number.isFinite(totalPages) && totalPages > 0) {
    if (!Number.isFinite(pagesRead) || pagesRead <= 0) return 0;
    if (pagesRead >= totalPages) return 100;
    return Math.max(0, Math.min(100, Math.round((pagesRead / totalPages) * 100)));
  }
  if (chapters && chapters.length > 0) {
    const readCount = chapters.filter((c) => c.read).length;
    return Math.max(0, Math.min(100, Math.round((readCount / chapters.length) * 100)));
  }
  return 0;
}

export interface UrlValidationResult {
  ok: boolean;
  normalized: string;
  error?: string;
}

/**
 * Validates that a URL uses http: or https: and has a valid hostname.
 * Rejects javascript:, data:, file:, relative paths, or malformed strings.
 */
export function validateHttpUrl(
  rawUrl: string,
  options: { allowEmpty?: boolean } = {}
): UrlValidationResult {
  const trimmed = (rawUrl || '').trim();
  if (!trimmed) {
    if (options.allowEmpty) {
      return { ok: true, normalized: '' };
    }
    return { ok: false, normalized: '', error: 'Please enter a valid web URL starting with https:// or http://.' };
  }

  try {
    const parsed = new URL(trimmed);
    const protocol = parsed.protocol.toLowerCase();
    if (protocol !== 'http:' && protocol !== 'https:') {
      return {
        ok: false,
        normalized: '',
        error: `Unsupported URL scheme "${parsed.protocol}". Only https:// and http:// links are allowed.`,
      };
    }
    if (!parsed.hostname || parsed.hostname.length < 2) {
      return {
        ok: false,
        normalized: '',
        error: 'URL must include a valid website host.',
      };
    }
    return { ok: true, normalized: parsed.toString() };
  } catch {
    return {
      ok: false,
      normalized: '',
      error: 'Invalid URL format. Include https:// (e.g. https://youtube.com/watch?v=...).',
    };
  }
}

export interface CustomBookInput {
  title: string;
  author?: string;
  totalPages: number;
  initialPagesRead?: number;
  externalUrl?: string;
}

export interface ValidationResult {
  ok: boolean;
  errors: string[];
}

export function validateCustomBookInput(input: CustomBookInput): ValidationResult {
  const errors: string[] = [];
  const title = (input.title || '').trim();
  if (!title) {
    errors.push('Book title cannot be empty.');
  }

  if (!Number.isFinite(input.totalPages) || !Number.isInteger(input.totalPages) || input.totalPages <= 0) {
    errors.push('Total pages must be a whole number of at least 1.');
  }

  const initialPages = input.initialPagesRead ?? 0;
  if (!Number.isFinite(initialPages) || !Number.isInteger(initialPages) || initialPages < 0) {
    errors.push('Starting pages read must be 0 or a positive whole number.');
  } else if (
    Number.isFinite(input.totalPages) &&
    input.totalPages > 0 &&
    initialPages > input.totalPages
  ) {
    errors.push(`Starting pages (${initialPages}) cannot exceed total pages (${input.totalPages}).`);
  }

  if (input.externalUrl && input.externalUrl.trim().length > 0) {
    const urlRes = validateHttpUrl(input.externalUrl, { allowEmpty: true });
    if (!urlRes.ok && urlRes.error) {
      errors.push(urlRes.error);
    }
  }

  return { ok: errors.length === 0, errors };
}

export interface ReadingSessionInput {
  startPage: number;
  endPage: number;
  totalPages?: number;
  durationMinutes: number;
  customTitle?: string;
  isCustomBook?: boolean;
}

export function validateReadingSessionInput(input: ReadingSessionInput): ValidationResult {
  const errors: string[] = [];

  if (input.isCustomBook && !(input.customTitle || '').trim()) {
    errors.push('Please enter a title for your custom book or article.');
  }

  if (!Number.isFinite(input.startPage) || input.startPage < 0) {
    errors.push('Start page cannot be negative.');
  }
  if (!Number.isFinite(input.endPage) || input.endPage < 0) {
    errors.push('End page cannot be negative.');
  }
  if (
    Number.isFinite(input.startPage) &&
    Number.isFinite(input.endPage) &&
    input.endPage < input.startPage
  ) {
    errors.push('End page cannot be less than start page.');
  }
  if (
    typeof input.totalPages === 'number' &&
    Number.isFinite(input.totalPages) &&
    input.totalPages > 0 &&
    Number.isFinite(input.endPage) &&
    input.endPage > input.totalPages
  ) {
    errors.push(
      `End page (${input.endPage}) cannot exceed total book pages (${input.totalPages}).`
    );
  }
  if (!Number.isFinite(input.durationMinutes) || input.durationMinutes < 0) {
    errors.push('Reading duration cannot be negative.');
  }

  const pagesRead = Math.max(0, (input.endPage || 0) - (input.startPage || 0));
  if (pagesRead <= 0 && (input.durationMinutes || 0) <= 0) {
    errors.push('Log at least 1 page read or 1 minute of reading time.');
  }

  return { ok: errors.length === 0, errors };
}

export interface MasterclassInput {
  title: string;
  url: string;
}

export function validateMasterclassInput(input: MasterclassInput): ValidationResult {
  const errors: string[] = [];
  if (!(input.title || '').trim()) {
    errors.push('Lecture title cannot be empty.');
  }
  const urlCheck = validateHttpUrl(input.url, { allowEmpty: false });
  if (!urlCheck.ok && urlCheck.error) {
    errors.push(urlCheck.error);
  }
  return { ok: errors.length === 0, errors };
}

export interface SubmissionGuard {
  tryAcquire: (nowMs?: number) => boolean;
  release: () => void;
}

/**
 * Prevents accidental duplicate submissions on rapid double-clicks / taps.
 */
export function createSubmissionGuard(cooldownMs: number = 800): SubmissionGuard {
  let locked = false;
  let lastAcquiredAt = -Infinity;

  return {
    tryAcquire(nowMs: number = Date.now()): boolean {
      if (locked && nowMs - lastAcquiredAt < cooldownMs) {
        return false;
      }
      locked = true;
      lastAcquiredAt = nowMs;
      return true;
    },
    release(): void {
      locked = false;
    },
  };
}
