export interface StorageLike {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem?(key: string): void;
}

export interface VideoProgressRecord {
  videoId: string;
  watchedSeconds: number;
  totalSeconds: number;
  progressPercent: number;
  completed: boolean;
  completedAt: string | null;
  lastUpdatedAt: string;
}

export type VideoAvailabilityKind = 'ready' | 'offline' | 'error' | 'external_only';

export interface VideoAvailabilityStatus {
  status: VideoAvailabilityKind;
  title: string;
  message: string;
}

export const VIDEO_PROGRESS_STORAGE_KEY = 'cairn_video_progress_v1';

function getBrowserStorage(override?: StorageLike): StorageLike | null {
  if (override) return override;
  if (typeof window !== 'undefined' && window.localStorage) {
    return window.localStorage;
  }
  return null;
}

/**
 * Converts labels like "18 min", "1h 20m", "1 hr", "04:30", or "90s" into seconds.
 * Returns 0 if no positive duration can be parsed.
 */
export function parseDurationLabelToSeconds(durationLabel: string): number {
  const raw = (durationLabel || '').trim().toLowerCase();
  if (!raw) return 0;

  // MM:SS or HH:MM:SS
  const colonMatch = raw.match(/^(?:(\d+):)?(\d{1,3}):(\d{2})$/);
  if (colonMatch) {
    const hours = Number(colonMatch[1] || 0);
    const mins = Number(colonMatch[2] || 0);
    const secs = Number(colonMatch[3] || 0);
    if (Number.isFinite(hours) && Number.isFinite(mins) && Number.isFinite(secs)) {
      return Math.max(0, hours * 3600 + mins * 60 + secs);
    }
  }

  let total = 0;
  let matched = false;
  const hrMatch = raw.match(/(\d+(?:\.\d+)?)\s*(?:h|hr|hrs|hour|hours)\b/);
  if (hrMatch) {
    total += Math.round(Number(hrMatch[1]) * 3600);
    matched = true;
  }
  const minMatch = raw.match(/(\d+(?:\.\d+)?)\s*(?:m|min|mins|minute|minutes)\b/);
  if (minMatch) {
    total += Math.round(Number(minMatch[1]) * 60);
    matched = true;
  }
  const secMatch = raw.match(/(\d+(?:\.\d+)?)\s*(?:s|sec|secs|second|seconds)\b/);
  if (secMatch) {
    total += Math.round(Number(secMatch[1]));
    matched = true;
  }

  if (matched) return Math.max(0, total);

  // Bare number -> assume minutes
  const numOnly = Number(raw);
  if (Number.isFinite(numOnly) && numOnly > 0) {
    return Math.round(numOnly * 60);
  }
  return 0;
}

/**
 * Calculates honest progress percentage from real stored progress.
 * Returns 100 when explicitly completed, 0 when duration is unknown and not completed,
 * otherwise clamped 0..100 based on watchedSeconds / totalSeconds.
 */
export function computeVideoProgressPercent(
  watchedSeconds: number,
  totalSeconds: number,
  completed: boolean
): number {
  if (completed) return 100;
  if (!Number.isFinite(watchedSeconds) || watchedSeconds <= 0) return 0;
  if (!Number.isFinite(totalSeconds) || totalSeconds <= 0) return 0;
  const ratio = Math.round((watchedSeconds / totalSeconds) * 100);
  return Math.max(0, Math.min(100, ratio));
}

export function loadAllVideoProgress(
  storageOverride?: StorageLike
): Record<string, VideoProgressRecord> {
  const storage = getBrowserStorage(storageOverride);
  if (!storage) return {};
  try {
    const raw = storage.getItem(VIDEO_PROGRESS_STORAGE_KEY);
    if (!raw) return {};
    const parsed = JSON.parse(raw);
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return {};
    const safe: Record<string, VideoProgressRecord> = {};
    for (const [id, entry] of Object.entries(parsed)) {
      if (!entry || typeof entry !== 'object') continue;
      const e = entry as Partial<VideoProgressRecord>;
      const watchedSeconds =
        typeof e.watchedSeconds === 'number' && Number.isFinite(e.watchedSeconds) && e.watchedSeconds >= 0
          ? Math.floor(e.watchedSeconds)
          : 0;
      const totalSeconds =
        typeof e.totalSeconds === 'number' && Number.isFinite(e.totalSeconds) && e.totalSeconds >= 0
          ? Math.floor(e.totalSeconds)
          : 0;
      const completed = Boolean(e.completed);
      safe[id] = {
        videoId: id,
        watchedSeconds,
        totalSeconds,
        progressPercent: computeVideoProgressPercent(watchedSeconds, totalSeconds, completed),
        completed,
        completedAt: typeof e.completedAt === 'string' ? e.completedAt : null,
        lastUpdatedAt: typeof e.lastUpdatedAt === 'string' ? e.lastUpdatedAt : new Date(0).toISOString(),
      };
    }
    return safe;
  } catch {
    return {};
  }
}

export function loadVideoProgress(
  videoId: string,
  storageOverride?: StorageLike
): VideoProgressRecord | null {
  const all = loadAllVideoProgress(storageOverride);
  return all[videoId] || null;
}

function writeAllVideoProgress(
  map: Record<string, VideoProgressRecord>,
  storageOverride?: StorageLike
): void {
  const storage = getBrowserStorage(storageOverride);
  if (!storage) return;
  try {
    storage.setItem(VIDEO_PROGRESS_STORAGE_KEY, JSON.stringify(map));
  } catch {
    // Quota or private mode failure must not crash playback UI
  }
}

export function saveVideoProgress(
  videoId: string,
  update: {
    watchedSeconds: number;
    totalSeconds?: number;
    completed?: boolean;
  },
  storageOverride?: StorageLike,
  nowIso: string = new Date().toISOString()
): Record<string, VideoProgressRecord> {
  const all = loadAllVideoProgress(storageOverride);
  const existing = all[videoId];
  const watchedSeconds = Math.max(0, Math.floor(update.watchedSeconds));
  const totalSeconds = Math.max(
    0,
    Math.floor(update.totalSeconds ?? existing?.totalSeconds ?? 0)
  );
  const completed =
    update.completed !== undefined
      ? update.completed
      : Boolean(existing?.completed) || (totalSeconds > 0 && watchedSeconds >= totalSeconds);

  const nextRecord: VideoProgressRecord = {
    videoId,
    watchedSeconds,
    totalSeconds,
    progressPercent: computeVideoProgressPercent(watchedSeconds, totalSeconds, completed),
    completed,
    completedAt: completed ? existing?.completedAt || nowIso : null,
    lastUpdatedAt: nowIso,
  };

  const nextMap = { ...all, [videoId]: nextRecord };
  writeAllVideoProgress(nextMap, storageOverride);
  return nextMap;
}

export function toggleVideoCompleted(
  videoId: string,
  completed: boolean,
  totalSeconds: number = 0,
  storageOverride?: StorageLike,
  nowIso: string = new Date().toISOString()
): Record<string, VideoProgressRecord> {
  const all = loadAllVideoProgress(storageOverride);
  const existing = all[videoId];
  const resolvedTotal = Math.max(0, Math.floor(totalSeconds || existing?.totalSeconds || 0));
  const currentWatched = existing?.watchedSeconds ?? 0;
  // When unmarking completion on a previously 100%-clamped video, preserve real watched seconds (or step to 0 if auto-filled)
  const watchedSeconds = completed
    ? Math.max(currentWatched, resolvedTotal > 0 ? resolvedTotal : currentWatched)
    : resolvedTotal > 0 && currentWatched >= resolvedTotal
      ? Math.max(0, Math.floor(resolvedTotal * 0.5))
      : currentWatched;

  const nextRecord: VideoProgressRecord = {
    videoId,
    watchedSeconds,
    totalSeconds: resolvedTotal,
    progressPercent: computeVideoProgressPercent(watchedSeconds, resolvedTotal, completed),
    completed,
    completedAt: completed ? existing?.completedAt || nowIso : null,
    lastUpdatedAt: nowIso,
  };

  const nextMap = { ...all, [videoId]: nextRecord };
  writeAllVideoProgress(nextMap, storageOverride);
  return nextMap;
}

export function resetVideoProgress(
  videoId: string,
  storageOverride?: StorageLike
): Record<string, VideoProgressRecord> {
  const all = loadAllVideoProgress(storageOverride);
  const nextMap = { ...all };
  delete nextMap[videoId];
  writeAllVideoProgress(nextMap, storageOverride);
  return nextMap;
}

export function clearAllVideoProgress(storageOverride?: StorageLike): void {
  const storage = getBrowserStorage(storageOverride);
  if (!storage) return;
  try {
    if (storage.removeItem) {
      storage.removeItem(VIDEO_PROGRESS_STORAGE_KEY);
    } else {
      storage.setItem(VIDEO_PROGRESS_STORAGE_KEY, '{}');
    }
  } catch {
    // Ignore cleanup errors
  }
}

export function getVideoAvailabilityStatus(params: {
  url: string;
  platform?: string;
  isOnline: boolean;
  hasMediaError: boolean;
}): VideoAvailabilityStatus {
  const url = (params.url || '').trim();
  const isRemote = /^https?:\/\//i.test(url);

  if (params.hasMediaError) {
    return {
      status: 'error',
      title: 'Video stream unavailable or blocked',
      message:
        'This lecture stream failed to load (removed, private, region-restricted, or unsupported format). Your local study timer, timestamp notes, and progress stay active offline.',
    };
  }

  if (isRemote && !params.isOnline) {
    return {
      status: 'offline',
      title: `Offline — ${params.platform || 'External'} stream paused`,
      message:
        'You appear to be offline, so remote video playback is paused. Your study timer, timestamp bookmarks, lecture notes, and saved progress remain available locally.',
    };
  }

  const isIframe =
    /youtube\.com|youtu\.be|vimeo\.com/i.test(url);
  const isHtml5 = /\.(mp4|webm|ogg)($|\?)/i.test(url);

  if (!isIframe && !isHtml5) {
    return {
      status: 'external_only',
      title: `External lecture from ${params.platform || 'web'}`,
      message:
        'This external link opens in a new browser tab when connected. Use the local study timer and notes below to track progress.',
    };
  }

  return {
    status: 'ready',
    title: 'Ready to play',
    message: '',
  };
}
