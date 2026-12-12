import test from 'node:test';
import assert from 'node:assert/strict';
import {
  calcReadingPercent,
  createSubmissionGuard,
  isSeededSampleBook,
  isSeededSampleVideo,
  removeSeededSampleBooks,
  removeSeededSampleVideos,
  validateCustomBookInput,
  validateHttpUrl,
  validateMasterclassInput,
  validateReadingSessionInput,
} from '../src/utils/libraryResourceEngine';
import {
  computeVideoProgressPercent,
  loadAllVideoProgress,
  parseDurationLabelToSeconds,
  resetVideoProgress,
  saveVideoProgress,
  toggleVideoCompleted,
  type StorageLike,
} from '../src/utils/videoProgressStore';

function createMemoryStorage(): StorageLike {
  const map = new Map<string, string>();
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

test('calcReadingPercent handles 0, 1 page, midpoint rounding, full completion, and clamped overflow', () => {
  assert.equal(calcReadingPercent(0, 280), 0);
  assert.equal(calcReadingPercent(-5, 280), 0);
  assert.equal(calcReadingPercent(1, 200), 1); // 0.5% -> 1%
  assert.equal(calcReadingPercent(140, 280), 50);
  assert.equal(calcReadingPercent(280, 280), 100);
  assert.equal(calcReadingPercent(350, 280), 100);
  assert.equal(calcReadingPercent(10, 0, [{ read: true }, { read: false }]), 50);
});

test('validateCustomBookInput rejects invalid titles, negative/zero totalPages, over-total start page, and unsafe URLs', () => {
  const blank = validateCustomBookInput({ title: '   ', totalPages: 100 });
  assert.equal(blank.ok, false);

  const zeroPages = validateCustomBookInput({ title: 'Atomic Habits', totalPages: 0 });
  assert.equal(zeroPages.ok, false);

  const negPages = validateCustomBookInput({ title: 'Atomic Habits', totalPages: -10 });
  assert.equal(negPages.ok, false);

  const overStart = validateCustomBookInput({
    title: 'Atomic Habits',
    totalPages: 200,
    initialPagesRead: 250,
  });
  assert.equal(overStart.ok, false);

  const badUrl = validateCustomBookInput({
    title: 'Atomic Habits',
    totalPages: 200,
    externalUrl: 'javascript:alert(1)',
  });
  assert.equal(badUrl.ok, false);

  const valid = validateCustomBookInput({
    title: 'Atomic Habits',
    totalPages: 320,
    initialPagesRead: 40,
    externalUrl: 'https://jamesclear.com/atomic-habits',
  });
  assert.equal(valid.ok, true);
  assert.equal(valid.errors.length, 0);
});

test('validateReadingSessionInput enforces endPage <= totalPages, non-negative bounds, and custom titles', () => {
  const exceedsBook = validateReadingSessionInput({
    startPage: 120,
    endPage: 300,
    totalPages: 280,
    durationMinutes: 25,
  });
  assert.equal(exceedsBook.ok, false);
  assert.ok(exceedsBook.errors[0].includes('280'));

  const backwards = validateReadingSessionInput({
    startPage: 50,
    endPage: 40,
    totalPages: 280,
    durationMinutes: 20,
  });
  assert.equal(backwards.ok, false);

  const negativeDuration = validateReadingSessionInput({
    startPage: 10,
    endPage: 20,
    totalPages: 280,
    durationMinutes: -5,
  });
  assert.equal(negativeDuration.ok, false);

  const missingCustomTitle = validateReadingSessionInput({
    startPage: 0,
    endPage: 10,
    durationMinutes: 15,
    isCustomBook: true,
    customTitle: '   ',
  });
  assert.equal(missingCustomTitle.ok, false);

  const valid = validateReadingSessionInput({
    startPage: 120,
    endPage: 145,
    totalPages: 280,
    durationMinutes: 25,
  });
  assert.equal(valid.ok, true);
});

test('validateHttpUrl and validateMasterclassInput allow http/https and block malformed or unsafe protocols', () => {
  assert.equal(validateHttpUrl('javascript:alert(1)').ok, false);
  assert.equal(validateHttpUrl('data:text/html,hi').ok, false);
  assert.equal(validateHttpUrl('not a url').ok, false);
  assert.equal(validateHttpUrl('ftp://example.com/video.mp4').ok, false);
  assert.equal(validateHttpUrl('https://www.youtube.com/watch?v=dQw4w9WgXcQ').ok, true);

  assert.equal(
    validateMasterclassInput({ title: '', url: 'https://vimeo.com/123456' }).ok,
    false
  );
  assert.equal(
    validateMasterclassInput({ title: 'Deep Focus', url: 'javascript:void(0)' }).ok,
    false
  );
  assert.equal(
    validateMasterclassInput({
      title: 'Deep Focus Talk',
      url: 'https://youtu.be/dQw4w9WgXcQ',
    }).ok,
    true
  );
});

test('Sample library cleanup removes seeded sample books/videos while keeping user-added entries', () => {
  const books = [
    { id: 'book_carnegie' },
    { id: 'book_boundaries' },
    { id: 'book_custom_1' },
  ];
  assert.equal(isSeededSampleBook(books[0]), true);
  assert.equal(isSeededSampleBook(books[2]), false);
  assert.deepEqual(removeSeededSampleBooks(books), [{ id: 'book_custom_1' }]);

  const videos = [
    { id: 'vid_breathing', isCustom: false },
    { id: 'vid_custom_99', isCustom: true },
  ];
  assert.equal(isSeededSampleVideo(videos[0]), true);
  assert.equal(isSeededSampleVideo(videos[1]), false);
  assert.deepEqual(removeSeededSampleVideos(videos), [
    { id: 'vid_custom_99', isCustom: true },
  ]);
});

test('Submission guard blocks rapid double-click within cooldown window', () => {
  const guard = createSubmissionGuard(800);
  assert.equal(guard.tryAcquire(1000), true);
  assert.equal(guard.tryAcquire(1200), false);
  assert.equal(guard.tryAcquire(1900), true);
  guard.release();
  assert.equal(guard.tryAcquire(1905), true);
});

test('Video progress tracking persists real progress, completion toggle, reset, and duration parsing', () => {
  const storage = createMemoryStorage();
  assert.equal(parseDurationLabelToSeconds('10 min'), 600);
  assert.equal(parseDurationLabelToSeconds('1h 15m'), 4500);
  assert.equal(computeVideoProgressPercent(300, 600, false), 50);

  saveVideoProgress('vid_breathing', { watchedSeconds: 90, totalSeconds: 180 }, storage);
  const loaded = loadAllVideoProgress(storage);
  assert.equal(loaded['vid_breathing'].progressPercent, 50);
  assert.equal(loaded['vid_breathing'].completed, false);

  toggleVideoCompleted('vid_breathing', true, 180, storage);
  assert.equal(loadAllVideoProgress(storage)['vid_breathing'].progressPercent, 100);
  assert.equal(loadAllVideoProgress(storage)['vid_breathing'].completed, true);

  resetVideoProgress('vid_breathing', storage);
  assert.equal(loadAllVideoProgress(storage)['vid_breathing'], undefined);
});
