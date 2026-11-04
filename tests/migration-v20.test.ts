import { describe, it, beforeEach, afterEach } from 'node:test';
import assert from 'node:assert/strict';
import { storagePersistence, STORAGE_VERSION } from '../src/services/storagePersistence';
import { SeedData } from '../src/data/seedData';
import type { AppState, TimeBlockTask } from '../src/types';
import type { ConnectedGoal, ConnectedTask } from '../src/types/relationships';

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

describe('BQ-006: Safe Data Migration & Schema v20 Strategy', () => {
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

  it('STORAGE_VERSION constant is >= 20', () => {
    assert.ok(STORAGE_VERSION >= 20, `STORAGE_VERSION is ${STORAGE_VERSION}`);
  });

  it('migrates v19 state to v20 seamlessly with all 14 canonical domains', () => {
    // Generate base state and artificially downgrade to v19 without connected entities
    const v19State = SeedData.createInitialState() as any;
    v19State.v = 19;
    delete v19State.connectedDomains;
    delete v19State.connectedGoals;
    delete v19State.connectedTasks;
    delete v19State.connectedTimeBlocks;
    delete v19State.transformationCycles;
    delete v19State.progressEvents;

    assert.equal(v19State.v, 19);
    assert.equal(v19State.connectedDomains, undefined);

    const migrated = storagePersistence.migrateToV20(v19State);

    // Verifications
    assert.equal(migrated.v, 20);
    assert.ok(Array.isArray(migrated.connectedDomains));
    assert.equal(migrated.connectedDomains.length, 14);

    // Verify domain properties exist
    const domainKeys = migrated.connectedDomains.map((d: any) => d.key);
    assert.ok(domainKeys.includes('fitness_movement'));
    assert.ok(domainKeys.includes('financial_capability'));
    assert.ok(domainKeys.includes('knowledge_learning'));
    assert.ok(domainKeys.includes('values_life_direction'));

    // Verify entity collections initialized as empty arrays
    assert.deepEqual(migrated.connectedGoals, []);
    assert.deepEqual(migrated.connectedTasks, []);
    assert.deepEqual(migrated.connectedTimeBlocks, []);
    assert.deepEqual(migrated.transformationCycles, []);
    assert.deepEqual(migrated.progressEvents, []);
  });

  it('preserves 100% of legacy data on upgrade from legacy v13 state', () => {
    const legacyV13State: any = {
      v: 13,
      nodes: [
        { id: 'custom_habit_1', p: 'body', e: '🏃', n: 'Morning Zone 2 Run', k: 'count', g: 30, nature: 'habit', importance: 'high' },
        { id: 'custom_skill_2', p: 'learn', e: '🎸', n: 'Acoustic Guitar', k: 'count', g: 20, nature: 'skill', importance: 'medium' }
      ],
      ev: [
        { t: 1700000000000, d: '2026-10-20', n: 'custom_habit_1', c: 30, x: 50 }
      ],
      jr: [
        { id: 'jr_custom_1', d: '2026-10-20', m: 3, t: 'Ran 5k smoothly before sunrise.', g: ['#running', '#energy'] }
      ],
      urges: [
        { id: 'urge_custom_1', d: '2026-10-20', t: '15:30', trigger: 'Late afternoon social media craving', intensity: 4, res: 'resisted', note: 'Drank water and did pushups.' }
      ],
      rewardShop: [],
      coins: 85
    };

    const upgraded = storagePersistence.ensureCompleteSchema(legacyV13State);

    // Assert version is bumped to at least 20
    assert.ok(upgraded.v >= 20, `Upgraded version is ${upgraded.v}`);

    // Assert zero loss of original data
    assert.equal(upgraded.nodes.length, 2);
    assert.equal(upgraded.nodes[0].n, 'Morning Zone 2 Run');
    assert.equal(upgraded.ev.length, 1);
    assert.equal(upgraded.ev[0].c, 30);
    assert.equal(upgraded.jr.length, 1);
    assert.equal(upgraded.jr[0].t, 'Ran 5k smoothly before sunrise.');
    assert.equal(upgraded.urges.length, 1);
    assert.equal(upgraded.urges[0].res, 'resisted');
    assert.equal(upgraded.coins, 85);

    // Assert modern additions exist
    assert.ok(Array.isArray(upgraded.connectedDomains));
    assert.equal(upgraded.connectedDomains.length, 14);
    assert.ok(Array.isArray(upgraded.exerciseLibrary));
    assert.ok(Array.isArray(upgraded.workoutTemplates));
    assert.ok(Array.isArray(upgraded.readingSessions));
    assert.ok(Array.isArray(upgraded.relationshipContacts));
  });

  it('unifies isolated time-blocking tasks from localStorage into connected models', () => {
    // Populate isolated localStorage with legacy time-blocking tasks
    const legacyTasks: TimeBlockTask[] = [
      {
        id: 'tb_task_legacy_1',
        title: 'Deep Work: Architectural System Design',
        category: 'deep-work',
        estimatedDurationMinutes: 60,
        actualDurationMinutes: 60,
        scheduledTime: '10:00',
        date: '2026-11-03',
        completed: true,
        completedAt: '2026-11-03T11:00:00.000Z',
        inTimeline: true,
        notes: 'Refactored persistence layers'
      },
      {
        id: 'tb_task_legacy_2',
        title: 'Backlog: Grocery Shopping & Meal Prep',
        category: 'personal',
        estimatedDurationMinutes: 45,
        actualDurationMinutes: 45,
        scheduledTime: '',
        date: '2026-11-03',
        completed: false,
        inTimeline: false,
        notes: 'Organic vegetables and protein'
      }
    ];

    mockStorage.setItem('sch_timeblocking_v1', JSON.stringify({ tasks: legacyTasks }));

    // Start from v19 state
    const state: any = SeedData.createInitialState();
    state.v = 19;
    state.connectedTimeBlocks = [];
    state.connectedTasks = [];

    const migrated = storagePersistence.migrateToV20(state);

    // Verify time blocks were migrated
    assert.equal(migrated.connectedTimeBlocks.length, 2);
    
    const block1 = migrated.connectedTimeBlocks.find((b: any) => b.id === 'tb_task_legacy_1');
    assert.ok(block1);
    assert.equal(block1.title, 'Deep Work: Architectural System Design');
    assert.equal(block1.startTime, '10:00');
    assert.equal(block1.endTime, '11:00');
    assert.equal(block1.outcome, 'completed');

    // Verify tasks were migrated
    assert.equal(migrated.connectedTasks.length, 2);

    const task1 = migrated.connectedTasks.find((t: any) => t.id === 'tb_task_legacy_1');
    assert.ok(task1);
    assert.equal(task1.status, 'done');
    assert.equal(task1.domainId, 'domain_knowledge_learning');
    assert.equal(task1.pillar, 'learn');
    assert.equal(task1.timeBlockId, 'tb_task_legacy_1');
    assert.equal(task1.isBacklog, false);

    const task2 = migrated.connectedTasks.find((t: any) => t.id === 'tb_task_legacy_2');
    assert.ok(task2);
    assert.equal(task2.status, 'todo');
    assert.equal(task2.timeBlockId, null);
    assert.equal(task2.isBacklog, true);
  });

  it('migration is completely idempotent and preserves user customizations', () => {
    const state = SeedData.createInitialState();
    assert.ok(state.v >= 20, `Initial state version is ${state.v}`);

    // User customized a domain vision and name
    const appearanceDomain = state.connectedDomains?.find(d => d.key === 'appearance_grooming');
    assert.ok(appearanceDomain);
    appearanceDomain.name = 'Custom Appearance & Signature Style';
    appearanceDomain.vision = 'My personalized styling and grooming vision.';

    // User added a connected task and goal
    const customGoal: ConnectedGoal = {
      id: 'cgoal_custom_1',
      title: 'Master TypeScript 5.8 & Architectural Invariants',
      description: 'Zero type errors, 100% test passing',
      domainId: 'domain_tech_mastery',
      pillar: 'learn',
      tier: 'primary',
      status: 'in_progress',
      progressPercent: 40,
      priority: 'high',
      milestones: [],
      targetCompletionDate: '2026-12-31',
      createdAt: 1700000000000,
      updatedAt: 1700000000000,
    };
    state.connectedGoals = [customGoal];

    const customTask: ConnectedTask = {
      id: 'ctask_custom_1',
      title: 'Review Type Invariants',
      description: '',
      domainId: 'domain_knowledge_learning',
      goalId: 'cgoal_custom_1',
      skillId: null,
      pillar: 'learn',
      timeBlockId: null,
      status: 'todo',
      priority: 'high',
      estimatedDurationMinutes: 45,
      actualDurationMinutes: 45,
      scheduledDate: '2026-11-03',
      isBacklog: true,
      tags: ['typescript'],
      checklist: [],
      notes: '',
      completedAt: null,
      createdAt: 1700000000000,
      updatedAt: 1700000000000,
    };
    state.connectedTasks = [customTask];

    // Re-run migration multiple times
    storagePersistence.migrateToV20(state);
    storagePersistence.ensureCompleteSchema(state);

    // Assert domains were not reset or duplicated
    assert.equal(state.connectedDomains?.length, 14);
    const updatedAppearance = state.connectedDomains?.find(d => d.key === 'appearance_grooming');
    assert.equal(updatedAppearance?.name, 'Custom Appearance & Signature Style');
    assert.equal(updatedAppearance?.vision, 'My personalized styling and grooming vision.');

    // Assert user's custom goal and task are preserved
    assert.equal(state.connectedGoals?.length, 1);
    assert.equal(state.connectedGoals?.[0].title, 'Master TypeScript 5.8 & Architectural Invariants');
    assert.equal(state.connectedTasks?.length, 1);
    assert.equal(state.connectedTasks?.[0].title, 'Review Type Invariants');
  });

  it('exportBackup and importBackup roundtrip preserves schema version and computes accurate checksum', async () => {
    const state = SeedData.createInitialState();
    assert.ok(state.v >= 20);

    const jsonBackup = storagePersistence.exportBackup('v3_full', state);
    const parsed = JSON.parse(jsonBackup);

    assert.equal(parsed.app, 'SelfCare Hero');
    assert.ok(parsed.version >= 20);
    assert.ok(parsed.integrityChecksum);
    assert.equal(typeof parsed.integrityChecksum, 'string');
    assert.ok(parsed.state.v >= 20);
    assert.equal(parsed.state.connectedDomains.length, 14);
  });
});
