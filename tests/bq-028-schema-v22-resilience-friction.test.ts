import { describe, it, beforeEach, afterEach } from 'node:test';
import assert from 'node:assert/strict';
import { SeedData } from '../src/data/seedData';
import { storagePersistence, STORAGE_VERSION, migrateState } from '../src/services/storagePersistence';
import type { AppState, TimeBlockTask, FrictionLog } from '../src/types';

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

describe('Chunk 1: Schema v22, Unified Time Block Storage & Resilience System', () => {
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

  it('STORAGE_VERSION constant is bumped to 22 or higher', () => {
    assert.ok(STORAGE_VERSION >= 22);
  });

  it('SeedData.createInitialState() initializes Schema v22 fields', () => {
    const state: AppState = SeedData.createInitialState();
    assert.ok(state.v >= 22);
    assert.ok(Array.isArray(state.timeBlocks), 'timeBlocks must be an array');
    assert.ok(Array.isArray(state.frictionLogs), 'frictionLogs must be an array');
    assert.equal(state.mvdModeEnabled, false, 'mvdModeEnabled defaults to false');
    assert.ok(Array.isArray(state.mvdEssentialTaskIds), 'mvdEssentialTaskIds is an array');
    assert.ok(state.mvdEssentialTaskIds.length > 0, 'has default essential task ids');
  });

  it('migrateToV22 upgrades legacy v21 state and creates pre-v22 backup snapshot', () => {
    const v21State = SeedData.createInitialState() as any;
    v21State.v = 21;
    delete v21State.timeBlocks;
    delete v21State.frictionLogs;
    delete v21State.mvdModeEnabled;
    delete v21State.mvdEssentialTaskIds;

    // Simulate legacy time block in localStorage
    const legacyBlocks = [
      {
        id: 'legacy_tb_1',
        title: 'Morning Deep Focus',
        category: 'deep-work',
        scheduledTime: '09:00',
        plannedEndTime: '10:30',
        estimatedDurationMinutes: 90,
        actualDurationMinutes: 85,
        date: '2026-11-10',
        completed: true,
        inTimeline: true,
        notes: 'Completed without distractions',
        hardAlarmEnabled: true
      }
    ];

    mockStorage.setItem('sch_timeblocking_v1', JSON.stringify(legacyBlocks));

    const migrated = storagePersistence.migrateToV22(v21State);

    // Verify version bump
    assert.equal(migrated.v, 22);

    // Verify timeBlocks migrated
    assert.ok(Array.isArray(migrated.timeBlocks));
    assert.equal(migrated.timeBlocks.length, 1);
    assert.equal(migrated.timeBlocks[0].id, 'legacy_tb_1');
    assert.equal(migrated.timeBlocks[0].title, 'Morning Deep Focus');
    assert.equal(migrated.timeBlocks[0].hardAlarmEnabled, true);

    // Verify pre-migration backup created in localStorage
    const backupRaw = mockStorage.getItem('bloomquest_pre_v22_migration_backup');
    assert.ok(backupRaw, 'Backup snapshot must be created');
    const backup = JSON.parse(backupRaw!);
    assert.equal(backup.version, 21);

    // Verify old key was cleaned up
    assert.equal(mockStorage.getItem('sch_timeblocking_v1'), null);

    // Verify resilience fields initialized
    assert.ok(Array.isArray(migrated.frictionLogs));
    assert.equal(migrated.mvdModeEnabled, false);
    assert.ok(Array.isArray(migrated.mvdEssentialTaskIds));
  });

  it('migrateToV22 handles legacy object format { tasks: [...] }', () => {
    const v21State = SeedData.createInitialState() as any;
    v21State.v = 21;

    const legacyObj = {
      tasks: [
        {
          id: 'tb_from_obj_1',
          title: 'Evening Reflection & Mobility',
          category: 'recovery',
          scheduledTime: '21:00',
          plannedEndTime: '21:30',
          estimatedDurationMinutes: 30,
          date: '2026-11-10'
        }
      ]
    };

    mockStorage.setItem('sch_timeblocking_v1', JSON.stringify(legacyObj));

    const migrated = storagePersistence.migrateToV22(v21State);
    assert.equal(migrated.v, 22);
    const found = migrated.timeBlocks.find(b => b.id === 'tb_from_obj_1');
    assert.ok(found, 'Block from object format must be migrated');
    assert.equal(found?.title, 'Evening Reflection & Mobility');
  });

  it('migrateState standalone function works seamlessly', async () => {
    const rawState = SeedData.createInitialState() as any;
    rawState.v = 20;

    const migrated = await migrateState(rawState);
    assert.ok(migrated.v >= 22);
    assert.ok(Array.isArray(migrated.timeBlocks));
    assert.ok(Array.isArray(migrated.frictionLogs));
  });
});
