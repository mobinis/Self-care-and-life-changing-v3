import assert from 'node:assert/strict';
import test from 'node:test';
import { createSeedState } from '../../data/seedState';
import {
  loadPersistedSnapshotWithGuard,
  parseSafeNumberInput,
  readGuardedLocalStorageJson,
  sanitizeImportedSnapshot,
  stripDangerousKeys,
} from '../stateSanitizer';

test('stripDangerousKeys neutralizes prototype pollution keys recursively', () => {
  const malicious = JSON.parse(
    '{"safe":"ok","__proto__":{"polluted":true},"nested":{"constructor":{"prototype":{"admin":true}},"value":42}}'
  );
  const cleaned = stripDangerousKeys(malicious) as Record<string, unknown>;

  assert.equal((cleaned as Record<string, unknown>).safe, 'ok');
  assert.equal(({} as Record<string, unknown>).polluted, undefined);
  assert.equal(({} as Record<string, unknown>).admin, undefined);
  assert.equal(Object.prototype.hasOwnProperty.call(cleaned, '__proto__'), false);
  const nested = cleaned.nested as Record<string, unknown>;
  assert.equal(nested.value, 42);
  assert.equal(Object.prototype.hasOwnProperty.call(nested, 'constructor'), false);
});

test('sanitizeImportedSnapshot rejects non-object, empty, or malformed payloads', () => {
  const seed = createSeedState();

  const emptyRes = sanitizeImportedSnapshot('   ', seed);
  assert.equal(emptyRes.ok, false);

  const arrayRes = sanitizeImportedSnapshot('[1,2,3]', seed);
  assert.equal(arrayRes.ok, false);

  const missingNodesRes = sanitizeImportedSnapshot('{"coins":999}', seed);
  assert.equal(missingNodesRes.ok, false);
});

test('sanitizeImportedSnapshot enforces strict schema validation on untrusted JSON', () => {
  const seed = createSeedState();
  const crafted = JSON.stringify({
    nodes: seed.nodes,
    ev: 'corrupted-not-an-array',
    coins: -999,
    dailyXpSoftCap: 999999,
    themePersonalization: {
      presetId: 'malicious_preset',
      density: 'huge',
      isDarkMode: 'yes',
    },
    __proto__: { evil: true },
  });

  const res = sanitizeImportedSnapshot(crafted, seed);
  assert.equal(res.ok, true);
  if (!res.ok) return;

  assert.equal(Array.isArray(res.state.ev), true);
  assert.equal(res.state.ev.length, seed.ev.length);
  assert.equal(res.state.coins, 0);
  assert.equal(res.state.dailyXpSoftCap, 600);
  assert.equal(res.state.themePersonalization.presetId, seed.themePersonalization.presetId);
  assert.equal(res.state.themePersonalization.density, seed.themePersonalization.density);
  assert.equal(({} as Record<string, unknown>).evil, undefined);
});

test('parseSafeNumberInput guards empty, NaN, Infinity, and bounds safely', () => {
  assert.equal(parseSafeNumberInput('', 10, 5, 100), 10);
  assert.equal(parseSafeNumberInput('not-a-number', 15, 1, 50), 15);
  assert.equal(parseSafeNumberInput(Number.NaN, 20, 5, 100), 20);
  assert.equal(parseSafeNumberInput(2, 10, 5, 100), 5);
  assert.equal(parseSafeNumberInput(999, 10, 5, 100), 100);
  assert.equal(parseSafeNumberInput('42', 10, 5, 100), 42);
});

test('loadPersistedSnapshotWithGuard preserves corrupt payloads instead of silently returning seed', () => {
  const seed = createSeedState();

  const empty = loadPersistedSnapshotWithGuard(null, null, seed);
  assert.equal(empty.corruptedRawToPreserve, null);
  assert.equal(empty.warning, null);

  const corruptPrimary = '{broken-user-workspace';
  const corruptRes = loadPersistedSnapshotWithGuard(corruptPrimary, null, seed);
  assert.equal(corruptRes.corruptedRawToPreserve, corruptPrimary);
  assert.equal(typeof corruptRes.warning, 'string');
  assert.equal(corruptRes.warning!.includes('preserved'), true);

  const validLegacy = JSON.stringify({ ...seed, coins: 777 });
  const legacyRes = loadPersistedSnapshotWithGuard(null, validLegacy, seed);
  assert.equal(legacyRes.corruptedRawToPreserve, null);
  assert.equal(legacyRes.warning, null);
  assert.equal(legacyRes.state.coins, 777);
});

test('readGuardedLocalStorageJson strips dangerous keys and quarantines corrupt payloads', () => {
  const store = new Map<string, string>();
  const mockStorage = {
    getItem: (k: string) => store.get(k) ?? null,
    setItem: (k: string, v: string) => {
      store.set(k, v);
    },
  };

  assert.deepEqual(readGuardedLocalStorageJson('missing', mockStorage), {
    value: null,
    corrupt: false,
    backupKey: null,
  });

  store.set('polluted', '{"ok":1,"__proto__":{"bad":true}}');
  const clean = readGuardedLocalStorageJson('polluted', mockStorage, true, 1000);
  assert.equal(clean.corrupt, false);
  assert.equal((clean.value as Record<string, unknown>).ok, 1);
  assert.equal(({} as Record<string, unknown>).bad, undefined);

  store.set('broken', '{not-json');
  const broken = readGuardedLocalStorageJson('broken', mockStorage, false, 12345);
  assert.equal(broken.corrupt, true);
  assert.equal(broken.value, null);
  assert.equal(broken.backupKey, 'broken_corrupt_backup_12345');
  assert.equal(store.get('broken_corrupt_backup_12345'), '{not-json');

  store.set('arrayNotObj', '[1,2,3]');
  const wrongShape = readGuardedLocalStorageJson('arrayNotObj', mockStorage, true, 67890);
  assert.equal(wrongShape.corrupt, true);
  assert.equal(wrongShape.backupKey, 'arrayNotObj_corrupt_backup_67890');
  assert.equal(store.get('arrayNotObj_corrupt_backup_67890'), '[1,2,3]');
});

test('sanitizeImportedSnapshot normalizes missing nested arrays on legacy records', () => {
  const seed = createSeedState();
  const legacyPayload = JSON.stringify({
    nodes: seed.nodes,
    calisthenicsExercises: [{ id: 'ex_legacy', name: 'Push-up', pattern: 'push', equipment: 'Bodyweight' }],
    workoutTemplates: [{ id: 'tpl_legacy', name: 'Quick Flow', description: 'Legacy', estimatedMinutes: 10 }],
    workoutSessions: [{ id: 'ws_legacy', date: '2026-01-01', timestamp: 1, routineName: 'Old', durationMinutes: 15, totalVolumeReps: 20, totalVolumeKg: 0, overallRpe: 7 }],
    roadmapGoals: [{ id: 'rg_legacy', title: 'Read more', domainId: 'd1', horizon: '30d', why: 'Focus', status: 'active' }],
    bookResources: [{ id: 'bk_legacy', title: 'Book', author: 'Auth', totalPages: 100, currentPage: 10, domainKey: 'learning', status: 'reading', keyTakeaway: '' }],
    explorationItems: [{ id: 'exp_legacy', title: 'Idea', description: '', domainKey: 'learning', status: 'idea', priority: 'low', estimatedMinutes: 15 }],
    transformationCycles: [{ id: 'cyc_legacy', title: 'Cycle', durationDays: 30, startDate: '2026-01-01', endDate: '2026-01-31', status: 'active', weeklyFocusCue: '', createdAt: 1 }],
  });

  const res = sanitizeImportedSnapshot(legacyPayload, seed);
  assert.equal(res.ok, true);
  if (!res.ok) return;

  assert.deepEqual(res.state.calisthenicsExercises[0].formCues, []);
  assert.deepEqual(res.state.workoutTemplates[0].exercises, []);
  assert.deepEqual(res.state.workoutTemplates[0].movementPatterns, []);
  assert.deepEqual(res.state.workoutSessions[0].exercises, []);
  assert.deepEqual(res.state.workoutSessions[0].newPersonalBests, []);
  assert.deepEqual(res.state.roadmapGoals[0].milestones, []);
  assert.deepEqual(res.state.bookResources[0].chapters, []);
  assert.deepEqual(res.state.bookResources[0].quotes, []);
  assert.deepEqual(res.state.explorationItems[0].researchQuestions, []);
  assert.deepEqual(res.state.transformationCycles[0].domainIds, []);
});
