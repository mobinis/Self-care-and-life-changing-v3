import { describe, it, beforeEach, afterEach } from 'node:test';
import assert from 'node:assert/strict';
import { storagePersistence, STORAGE_VERSION } from '../src/services/storagePersistence';
import { SeedData } from '../src/data/seedData';
import { normalizeLifeSystem, normalizeSystemsState } from '../src/types/systems';
import type { AppState, LifeSystem } from '../src/types';

// Mock localStorage for node environment
class MockLocalStorage {
  private store: Record<string, string> = {};

  getItem(key: string): string | null {
    return this.store[key] ?? null;
  }

  setItem(key: string, value: string): void {
    this.store[key] = String(value);
  }

  removeItem(key: string): void {
    delete this.store[key];
  }

  clear(): void {
    this.store = {};
  }
}

describe('Life Systems Compatibility & Safe Normalization (Phase 1)', () => {
  let originalWindow: typeof globalThis.window;
  let mockStorage: MockLocalStorage;

  beforeEach(() => {
    mockStorage = new MockLocalStorage();
    originalWindow = (globalThis as any).window;
    (globalThis as any).window = {
      localStorage: mockStorage,
    };
    (globalThis as any).localStorage = mockStorage;
  });

  afterEach(() => {
    (globalThis as any).window = originalWindow;
    delete (globalThis as any).localStorage;
  });

  it('loads a legacy state without systems and safely initializes systems array', () => {
    const legacy = SeedData.createInitialState() as any;
    delete legacy.systems;
    assert.equal(legacy.systems, undefined);

    const migrated = storagePersistence.ensureCompleteSchema(legacy);
    assert.ok(Array.isArray(migrated.systems), 'systems should be an array');
    assert.equal(migrated.systems.length, 0, 'systems array should be empty by default');
  });

  it('preserves existing custom systems through repeated schema normalization (idempotent)', () => {
    const state = SeedData.createInitialState() as any;
    const testSystem: LifeSystem = {
      id: 'sys_movement',
      name: 'Daily Movement',
      icon: '💪',
      purpose: 'Build a healthy and strong body',
      whyItMatters: 'Energy and longevity',
      domainId: 'domain_body',
      pillarId: 'body',
      practiceIds: ['body_walk', 'body_stretch'],
      linkedGoalIds: ['goal_fitness'],
      linkedTargetIds: [],
      linkedRoutineIds: ['routine_morning'],
      linkedReminderIds: ['rm_evening'],
      linkedTimeBlockIds: [],
      minimum: {
        level: 'minimum',
        title: '2-minute stretch',
        description: 'Two minutes of gentle movement on bedroom rug',
        kind: 'check',
        linkedPracticeIds: ['body_stretch'],
      },
      standard: {
        level: 'standard',
        title: '15-minute bodyweight routine',
        description: 'Pushups, squats, and planks',
        kind: 'check',
        linkedPracticeIds: ['body_walk'],
      },
      stretch: {
        level: 'stretch',
        title: '30-minute workout',
        description: 'Full workout session',
        kind: 'check',
      },
      trigger: 'After evening prayer',
      preferredTime: 'evening',
      activeWeekdays: [1, 2, 3, 4, 5],
      recoveryAction: 'Do the 2-minute stretch before bed',
      recoveryWindowMinutes: 60,
      reviewCadence: 'weekly',
      priority: 'high',
      status: 'active',
      isVisibleToday: true,
      createdAt: 1700000000000,
      updatedAt: 1700000000000,
    };

    state.systems = [testSystem];

    // First normalization pass
    const pass1 = storagePersistence.ensureCompleteSchema(state);
    assert.equal(pass1.systems.length, 1);
    assert.equal(pass1.systems[0].id, 'sys_movement');
    assert.equal(pass1.systems[0].name, 'Daily Movement');
    assert.equal(pass1.systems[0].minimum.title, '2-minute stretch');

    // Second normalization pass (idempotency check)
    const pass2 = storagePersistence.ensureCompleteSchema(pass1);
    assert.equal(pass2.systems.length, 1);
    assert.equal(pass2.systems[0].id, 'sys_movement');
    assert.equal(pass2.systems[0].name, 'Daily Movement');
    assert.equal(pass2.systems[0].minimum.title, '2-minute stretch');
    assert.deepEqual(pass2.systems[0].activeWeekdays, [1, 2, 3, 4, 5]);
  });

  it('normalizes partial system definitions with safe non-destructive defaults', () => {
    const rawPartial = {
      name: 'Mindful Reading',
      purpose: 'Read deeply without digital distraction',
    };

    const normalized = normalizeLifeSystem(rawPartial);
    assert.ok(normalized.id.startsWith('system_'), 'generates id if absent');
    assert.equal(normalized.name, 'Mindful Reading');
    assert.equal(normalized.purpose, 'Read deeply without digital distraction');
    assert.equal(normalized.status, 'active');
    assert.equal(normalized.priority, 'normal');
    assert.equal(normalized.isVisibleToday, true);
    assert.ok(Array.isArray(normalized.practiceIds));
    assert.ok(Array.isArray(normalized.linkedGoalIds));
    assert.ok(normalized.minimum, 'minimum level should exist');
    assert.ok(normalized.standard, 'standard level should exist');
  });

  it('includes systems in exportBackup and restores them cleanly in importBackup', async () => {
    const state = SeedData.createInitialState() as any;
    state.systems = [
      normalizeLifeSystem({
        id: 'sys_writing',
        name: 'Daily Reflection Writing',
        purpose: 'Clear mental clutter',
      }),
    ];

    const backupJson = storagePersistence.exportBackup('selfcare_hero', state);
    assert.ok(backupJson.includes('Daily Reflection Writing'), 'backup JSON should include system');

    const parsed = JSON.parse(backupJson);
    assert.equal(parsed.state.systems[0].id, 'sys_writing');
    assert.equal(parsed.state.systems[0].name, 'Daily Reflection Writing');

    // Test importBackup restores and validates systems cleanly
    const restored = await storagePersistence.importBackup('selfcare_hero', backupJson);
    assert.ok(Array.isArray(restored.systems));
    assert.equal(restored.systems.length, 1);
    assert.equal(restored.systems[0].name, 'Daily Reflection Writing');
  });

  it('preserves existing canonical event history (state.ev) untouched', () => {
    const state = SeedData.createInitialState() as any;
    state.ev = [
      { t: 1700000001000, d: '2026-11-22', n: 'habit_walk', c: 1, x: 15 },
      { t: 1700000002000, d: '2026-11-22', n: 'habit_read', c: 1, x: 20 },
    ];
    state.systems = [
      normalizeLifeSystem({ id: 'sys_1', name: 'Movement', practiceIds: ['habit_walk'] }),
    ];

    const normalizedState = normalizeSystemsState(state);
    assert.equal(normalizedState.ev.length, 2, 'state.ev length must be untouched');
    assert.equal(normalizedState.ev[0].n, 'habit_walk');
    assert.equal(normalizedState.ev[1].n, 'habit_read');
    assert.equal((normalizedState as any).systemEvents, undefined, 'no duplicate systemEvents array should exist');
  });

  it('normalizes and preserves all real-life contingency, pause metadata, and media:// icon fields across schema pass & backup', async () => {
    const state = SeedData.createInitialState() as any;
    const richSystem = normalizeLifeSystem({
      id: 'sys_media_contingency',
      name: 'Deep Reading Habit',
      icon: 'media://img_custom_book_123',
      purpose: 'Protect quiet reading daily',
      lowEnergyPlan: 'Read 1 paragraph lying down',
      badMoodPlan: '1-minute calm quote, no logging pressure',
      timePressurePlan: 'Read 1 page while waiting',
      travelFallback: 'Read ebook note offline on phone',
      interruptionPlan: 'Pick up at the bookmark after dinner',
      emergencyPlan: 'Pause immediately when family needs attention',
      illnessOrPainPause: 'Rest eyes and pause without penalty',
      pausedReason: 'illness',
      pausedNote: 'Recovering from flu this week',
      weeklyReviewPrompt: 'Was evening cue early enough?',
      status: 'paused',
      linkedGoalIds: ['g1'],
      linkedTargetIds: ['t1'],
      linkedRoutineIds: ['routine_morning'],
      linkedReminderIds: ['r_daily_learn'],
      linkedTimeBlockIds: ['tb1'],
    });

    state.systems = [richSystem];

    const migrated1 = storagePersistence.ensureCompleteSchema(state);
    const migrated2 = storagePersistence.ensureCompleteSchema(migrated1);
    assert.equal(migrated2.systems[0].icon, 'media://img_custom_book_123');
    assert.equal(migrated2.systems[0].lowEnergyPlan, 'Read 1 paragraph lying down');
    assert.equal(migrated2.systems[0].badMoodPlan, '1-minute calm quote, no logging pressure');
    assert.equal(migrated2.systems[0].timePressurePlan, 'Read 1 page while waiting');
    assert.equal(migrated2.systems[0].travelFallback, 'Read ebook note offline on phone');
    assert.equal(migrated2.systems[0].interruptionPlan, 'Pick up at the bookmark after dinner');
    assert.equal(migrated2.systems[0].emergencyPlan, 'Pause immediately when family needs attention');
    assert.equal(migrated2.systems[0].illnessOrPainPause, 'Rest eyes and pause without penalty');
    assert.equal(migrated2.systems[0].pausedReason, 'illness');
    assert.equal(migrated2.systems[0].pausedNote, 'Recovering from flu this week');
    assert.equal(migrated2.systems[0].weeklyReviewPrompt, 'Was evening cue early enough?');

    const backupJson = storagePersistence.exportBackup('selfcare_hero', migrated2);
    const restored = await storagePersistence.importBackup('selfcare_hero', backupJson);
    assert.equal(restored.systems?.[0].icon, 'media://img_custom_book_123');
    assert.equal(restored.systems?.[0].pausedReason, 'illness');
    assert.deepEqual(restored.systems?.[0].linkedReminderIds, ['r_daily_learn']);
  });

  it('retains media:// references while Layer 2 strips oversized inline base64 payloads', async () => {
    const state = SeedData.createInitialState() as any;
    const hugeBase64 = 'data:image/png;base64,' + 'A'.repeat(3_600_000);
    state.systems = [
      normalizeLifeSystem({
        id: 'sys_media_ref',
        name: 'Mobility',
        icon: 'media://img_small_ref',
      }),
    ];
    state.nodes = [
      ...(state.nodes || []),
      {
        id: 'custom_bloated_node',
        n: 'Bloated',
        p: 'body',
        e: hugeBase64,
        k: 'check',
        g: 1,
      },
    ];

    await storagePersistence.saveToLayer2('selfcare_hero', state);
    const layer2Raw = mockStorage.getItem('selfcare_hero_selfcare_hero_hardware_state');
    assert.ok(layer2Raw, 'Layer 2 mirror should be saved');
    assert.ok(!layer2Raw.includes('A'.repeat(10000)), 'Oversized base64 string must be stripped in Layer 2');
    const parsedLayer2 = JSON.parse(layer2Raw);
    assert.equal(parsedLayer2.data.systems[0].icon, 'media://img_small_ref', 'Lightweight media:// ref must survive Layer 2 mirroring');
  });
});

