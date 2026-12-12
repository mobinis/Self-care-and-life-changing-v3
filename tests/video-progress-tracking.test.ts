import test from 'node:test';
import assert from 'node:assert/strict';
import {
  clearAllVideoProgress,
  computeVideoProgressPercent,
  getVideoAvailabilityStatus,
  loadAllVideoProgress,
  loadVideoProgress,
  parseDurationLabelToSeconds,
  resetVideoProgress,
  saveVideoProgress,
  toggleVideoCompleted,
  VIDEO_PROGRESS_STORAGE_KEY,
  type StorageLike,
} from '../src/utils/videoProgressStore';

function createMemoryStorage(initial: Record<string, string> = {}): StorageLike {
  const map = new Map<string, string>(Object.entries(initial));
  return {
    getItem: (k) => (map.has(k) ? map.get(k)! : null),
    setItem: (k, v) => {
      map.set(k, v);
    },
    removeItem: (k) => {
      map.delete(k);
    },
  };
}

test('BUG-001: parseDurationLabelToSeconds handles minute, hour, mm:ss, and invalid labels', () => {
  assert.equal(parseDurationLabelToSeconds('18 min'), 1080);
  assert.equal(parseDurationLabelToSeconds('1h 20m'), 4800);
  assert.equal(parseDurationLabelToSeconds('04:30'), 270);
  assert.equal(parseDurationLabelToSeconds('3 min'), 180);
  assert.equal(parseDurationLabelToSeconds(''), 0);
  assert.equal(parseDurationLabelToSeconds('unknown'), 0);
});

test('BUG-001: saveVideoProgress persists and resumes per-video watchedSeconds without sharing across videos', () => {
  const storage = createMemoryStorage();

  saveVideoProgress('vid_alpha', { watchedSeconds: 90, totalSeconds: 180 }, storage, '2026-12-11T10:00:00Z');
  saveVideoProgress('vid_beta', { watchedSeconds: 30, totalSeconds: 300 }, storage, '2026-12-11T10:01:00Z');

  // Re-load from fresh storage snapshot to simulate app/page restart
  const alpha = loadVideoProgress('vid_alpha', storage);
  const beta = loadVideoProgress('vid_beta', storage);

  assert.ok(alpha);
  assert.equal(alpha.watchedSeconds, 90);
  assert.equal(alpha.progressPercent, 50);
  assert.equal(alpha.completed, false);

  assert.ok(beta);
  assert.equal(beta.watchedSeconds, 30);
  assert.equal(beta.progressPercent, 10);
  assert.equal(beta.completed, false);
});

test('BUG-001: explicit Mark Complete, Unmark Complete, and Reset Progress behave accurately', () => {
  const storage = createMemoryStorage();

  saveVideoProgress('vid_1', { watchedSeconds: 45, totalSeconds: 180 }, storage);
  toggleVideoCompleted('vid_1', true, 180, storage);
  let rec = loadVideoProgress('vid_1', storage);
  assert.ok(rec);
  assert.equal(rec.completed, true);
  assert.equal(rec.progressPercent, 100);
  assert.ok(rec.completedAt);

  // Unmark complete if marked accidentally
  toggleVideoCompleted('vid_1', false, 180, storage);
  rec = loadVideoProgress('vid_1', storage);
  assert.ok(rec);
  assert.equal(rec.completed, false);
  assert.ok(rec.progressPercent < 100);
  assert.equal(rec.completedAt, null);

  // Reset removes only vid_1 progress
  saveVideoProgress('vid_2', { watchedSeconds: 60, totalSeconds: 120 }, storage);
  resetVideoProgress('vid_1', storage);
  assert.equal(loadVideoProgress('vid_1', storage), null);
  assert.equal(loadVideoProgress('vid_2', storage)?.progressPercent, 50);

  clearAllVideoProgress(storage);
  assert.deepEqual(loadAllVideoProgress(storage), {});
});

test('BUG-001: computeVideoProgressPercent avoids misleading placeholders and handles corrupt storage', () => {
  assert.equal(computeVideoProgressPercent(0, 0, false), 0);
  assert.equal(computeVideoProgressPercent(60, 0, false), 0);
  assert.equal(computeVideoProgressPercent(0, 0, true), 100);
  assert.equal(computeVideoProgressPercent(250, 100, false), 100);

  const corruptStorage = createMemoryStorage({
    [VIDEO_PROGRESS_STORAGE_KEY]: '{not valid json',
  });
  assert.deepEqual(loadAllVideoProgress(corruptStorage), {});
});

test('BUG-001: offline, removed/broken embed, and external links produce honest availability fallback messages', () => {
  const offlineYt = getVideoAvailabilityStatus({
    url: 'https://www.youtube.com/watch?v=dQw4w9WgXcQ',
    platform: 'YouTube',
    isOnline: false,
    hasMediaError: false,
  });
  assert.equal(offlineYt.status, 'offline');
  assert.match(offlineYt.message, /offline/i);

  const brokenStream = getVideoAvailabilityStatus({
    url: 'https://example.com/missing.mp4',
    platform: 'Direct Video',
    isOnline: true,
    hasMediaError: true,
  });
  assert.equal(brokenStream.status, 'error');
  assert.match(brokenStream.message, /failed to load|unavailable/i);

  const readyStream = getVideoAvailabilityStatus({
    url: 'https://www.youtube.com/watch?v=dQw4w9WgXcQ',
    platform: 'YouTube',
    isOnline: true,
    hasMediaError: false,
  });
  assert.equal(readyStream.status, 'ready');
});
