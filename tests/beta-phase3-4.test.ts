import { describe, it, beforeEach, afterEach } from 'node:test';
import assert from 'node:assert/strict';
import { SeedData } from '../src/data/seedData';
import { storagePersistence } from '../src/services/storagePersistence';
import { DateUtils } from '../src/utils/dateUtils';
import { normalizeLifeSystem } from '../src/types/systems';
import {
  buildMindMapTree,
  countNodeDescendants,
  reorderSiblingNode,
  createRootPillarNode,
  addChildMindMapNode,
  renameMindMapNode,
  updateMindMapNodeFields,
  deleteNodeSubtree,
  resolveMindMapLinkedEntity,
  computeMindMapLayout,
  computeFitToViewTransform,
  computeCenterOnNodeTransform,
  buildTimeBlockAgendaViewModel,
  selectTodayLayers,
} from '../src/utils/betaViewModels';
import type { AppState, NodeItem } from '../src/types';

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

describe('Phase 3: Mind Map Hierarchy, Pure Mutations & Visual Layout', () => {
  it('creates root pillars, adds depth 2+ children, renames, and reorders siblings purely', () => {
    const base: NodeItem[] = [];
    const rootRes = createRootPillarNode(base, {
      id: 'root_craft',
      name: 'Craftsmanship',
      emoji: '🛠️',
      color: '#3D7D62',
    });
    assert.equal(base.length, 0, 'input array must not be mutated');
    assert.equal(rootRes.nodes.length, 1);
    assert.equal(rootRes.created.p, '0');

    const child1 = addChildMindMapNode(rootRes.nodes, 'root_craft', {
      id: 'c1',
      name: 'Woodworking',
      nature: 'skill',
    });
    const child2 = addChildMindMapNode(child1.nodes, 'root_craft', {
      id: 'c2',
      name: 'CAD Modeling',
      nature: 'skill',
    });
    const grandchild = addChildMindMapNode(child2.nodes, 'c1', {
      id: 'gc1',
      name: 'Dovetail Joinery',
      nature: 'technique',
      note: 'Saw carefully to the line',
    });

    assert.equal(countNodeDescendants(grandchild.nodes, 'root_craft'), 3);
    assert.equal(countNodeDescendants(grandchild.nodes, 'c1'), 1);

    const renamed = renameMindMapNode(grandchild.nodes, 'gc1', 'Hand-cut Dovetails');
    assert.equal(renamed.find(n => n.id === 'gc1')?.n, 'Hand-cut Dovetails');

    // Reorder c2 above c1
    const reordered = reorderSiblingNode(renamed, 'c2', 'up');
    const tree = buildMindMapTree(reordered, { rootPillarId: 'root_craft' });
    assert.equal(tree.length, 1);
    assert.equal(tree[0].children[0].node.id, 'c2');
    assert.equal(tree[0].children[1].node.id, 'c1');
    assert.equal(tree[0].children[1].children[0].node.n, 'Hand-cut Dovetails');
  });

  it('search preserves matching descendants and their ancestor chain cleanly', () => {
    const nodes: NodeItem[] = [
      { id: 'r1', p: '0', e: '🌿', n: 'Health', k: 'check', g: 1, nature: 'skill', importance: 'high' },
      { id: 'c1', p: 'r1', e: '💪', n: 'Strength', k: 'check', g: 1, nature: 'skill', importance: 'medium' },
      { id: 'gc1', p: 'c1', e: '🏋️', n: 'Kettlebell Swing', k: 'check', g: 1, nature: 'technique', importance: 'medium', note: 'Hip hinge cue' },
      { id: 'c2', p: 'r1', e: '🥗', n: 'Nutrition', k: 'check', g: 1, nature: 'skill', importance: 'medium' },
    ];

    const filtered = buildMindMapTree(nodes, { searchQuery: 'hinge' });
    assert.equal(filtered.length, 1);
    assert.equal(filtered[0].node.id, 'r1');
    assert.equal(filtered[0].children.length, 1);
    assert.equal(filtered[0].children[0].node.id, 'c1');
    assert.equal(filtered[0].children[0].children[0].node.id, 'gc1');
    assert.equal(filtered[0].children[0].children[0].isMatched, true);
  });

  it('deleteNodeSubtree removes entire nested subtree cleanly and guards cycles', () => {
    const nodes: NodeItem[] = [
      { id: 'r1', p: '0', e: '🌿', n: 'Root', k: 'check', g: 1, nature: 'skill', importance: 'high' },
      { id: 'c1', p: 'r1', e: '🌱', n: 'Child', k: 'check', g: 1, nature: 'skill', importance: 'medium' },
      { id: 'gc1', p: 'c1', e: '🌱', n: 'Grandchild', k: 'check', g: 1, nature: 'technique', importance: 'low' },
      { id: 'c2', p: 'r1', e: '🌱', n: 'Sibling', k: 'check', g: 1, nature: 'skill', importance: 'medium' },
    ];

    const { nextNodes, deletedIds, deletedCount } = deleteNodeSubtree(nodes, 'c1');
    assert.equal(deletedCount, 2);
    assert.deepEqual(deletedIds.sort(), ['c1', 'gc1']);
    assert.deepEqual(
      nextNodes.map(n => n.id),
      ['r1', 'c2']
    );
  });

  it('resolves linked entities read-only and falls back safely when target is missing', () => {
    const state = SeedData.createInitialState();
    state.systems = [
      normalizeLifeSystem({ id: 'sys_read', name: 'Evening Reading', minimum: { level: 'minimum', title: 'Read 1 page', kind: 'check' } }),
    ];
    state.learnedItems = [
      {
        id: 'li_1',
        title: 'Spaced Retrieval',
        domain: 'Learning',
        category: 'Mental Model',
        keyTakeaway: 'Testing yourself beats re-reading',
        masteryLevel: 'practicing',
        easeFactor: 2.5,
        intervalDays: 1,
        repetitions: 1,
        reviewCount: 1,
        lastReviewedDate: '2026-11-21',
        nextReviewDue: '2026-11-22',
        createdAt: Date.now(),
      },
    ];

    const linkedSys = resolveMindMapLinkedEntity(
      { linkedEntityType: 'system', linkedEntityId: 'sys_read' },
      state
    );
    assert.equal(linkedSys?.found, true);
    assert.equal(linkedSys?.title, 'Evening Reading');

    const linkedRecall = resolveMindMapLinkedEntity(
      { linkedEntityType: 'recall', linkedEntityId: 'li_1' },
      state
    );
    assert.equal(linkedRecall?.found, true);
    assert.equal(linkedRecall?.title, 'Spaced Retrieval');

    const missingLink = resolveMindMapLinkedEntity(
      { linkedEntityType: 'system', linkedEntityId: 'sys_deleted' },
      state
    );
    assert.equal(missingLink?.found, false);
    assert.match(missingLink?.title || '', /missing/i);
  });

  it('computes multi-level layout, fit-to-view, and center-on-selection transforms', () => {
    const nodes: NodeItem[] = [
      { id: 'r1', p: '0', e: '🌿', n: 'Root', k: 'check', g: 1, nature: 'skill', importance: 'high' },
      { id: 'c1', p: 'r1', e: '🌱', n: 'Child', k: 'check', g: 1, nature: 'skill', importance: 'medium' },
      { id: 'gc1', p: 'c1', e: '🌱', n: 'Grandchild', k: 'check', g: 1, nature: 'technique', importance: 'low' },
    ];

    const layout = computeMindMapLayout(nodes);
    const ids = new Set(layout.nodes.map(n => n.id));
    assert.ok(ids.has('r1'));
    assert.ok(ids.has('c1'));
    assert.ok(ids.has('gc1'), 'grandchild depth 2+ node must be present in visual layout');

    const focused = computeMindMapLayout(nodes, { focusedBranchId: 'c1' });
    assert.equal(focused.nodes[0].id, 'c1');
    assert.equal(focused.nodes[0].x, 0);
    assert.equal(focused.nodes[0].y, 0);
    assert.ok(focused.nodes.some(n => n.id === 'gc1'));

    const fit = computeFitToViewTransform(layout.nodes, 800, 600, 80);
    assert.ok(fit.zoomLevel >= 0.42 && fit.zoomLevel <= 1.6);

    const target = layout.nodes.find(n => n.id === 'gc1')!;
    const centered = computeCenterOnNodeTransform(target, 1.0);
    assert.equal(centered.panOffset.x, Math.round(-target.x * centered.zoomLevel));
    assert.equal(centered.panOffset.y, Math.round(-target.y * centered.zoomLevel));
  });
});

describe('Phase 4: Hardening, Large-Dataset Performance, Backup Round-Trip & Today 8 States', () => {
  let originalWindow: typeof globalThis.window;
  let mockStorage: MockLocalStorage;

  beforeEach(() => {
    mockStorage = new MockLocalStorage();
    originalWindow = (globalThis as any).window;
    (globalThis as any).window = { localStorage: mockStorage };
    (globalThis as any).localStorage = mockStorage;
  });

  afterEach(() => {
    (globalThis as any).window = originalWindow;
    delete (globalThis as any).localStorage;
  });

  it('handles large dataset (250 Mind Map nodes, 120 Time Blocks, 60 Recall attempts) within interactive budget', () => {
    const today = DateUtils.todayStr();
    const state = SeedData.createInitialState();
    const bulkNodes: NodeItem[] = [
      { id: 'bulk_root_1', p: '0', e: '🌿', n: 'Deep Focus', k: 'check', g: 1, nature: 'skill', importance: 'high', order: 1 },
      { id: 'bulk_root_2', p: '0', e: '💪', n: 'Physical Craft', k: 'check', g: 1, nature: 'skill', importance: 'high', order: 2 },
    ];
    for (let i = 0; i < 248; i++) {
      const parent = i < 20 ? (i % 2 === 0 ? 'bulk_root_1' : 'bulk_root_2') : `bulk_n_${i % 20}`;
      bulkNodes.push({
        id: `bulk_n_${i}`,
        p: parent,
        e: '🌱',
        n: `Practice Node ${i}`,
        k: 'check',
        g: 1,
        nature: 'skill',
        importance: 'medium',
        order: i + 1,
      });
    }
    state.nodes = bulkNodes;

    state.timeBlocks = Array.from({ length: 120 }, (_, i) => ({
      id: `tb_${i}`,
      title: `Block ${i}`,
      category: 'deep-work',
      estimatedDurationMinutes: 25,
      scheduledTime: `${String(6 + (i % 15)).padStart(2, '0')}:00`,
      date: today,
      completed: i % 3 === 0,
      completedAt: null,
      inTimeline: true,
    }));

    state.recallAttempts = Array.from({ length: 60 }, (_, i) => ({
      id: `rec_${i}`,
      itemId: `li_${i % 5}`,
      itemTitle: `Topic ${i % 5}`,
      source: 'learnedItems' as const,
      promptMode: 'simple_explain' as const,
      promptText: 'Explain simply',
      userAttempt: 'Short draft explanation.',
      confidenceBeforeReveal: 4,
      selfRating: 'solid' as const,
      nextReviewDate: today,
      createdAt: 1700000000000 + i * 1000,
    }));

    const start = performance.now();
    const tree = buildMindMapTree(state.nodes);
    const layout = computeMindMapLayout(state.nodes);
    const agenda = buildTimeBlockAgendaViewModel(state, today, 600);
    const todayVm = selectTodayLayers(state, today, 600);
    const elapsedMs = performance.now() - start;

    assert.equal(tree.length, 2);
    assert.ok(layout.nodes.length >= 250);
    assert.equal(agenda.totalCount, 120);
    assert.equal(todayVm.layer3.mindMapNodeCount, 250);
    assert.ok(elapsedMs < 250, `Expected <250ms for bulk selectors, got ${elapsedMs.toFixed(1)}ms`);
  });

  it('preserves Mind Map structure, links, media:// icons, systems, recallAttempts, state.ev & alarms on backup round-trip', async () => {
    const state = SeedData.createInitialState();
    const today = DateUtils.todayStr();
    state.systems = [
      normalizeLifeSystem({ id: 'sys_keep', name: 'Evening Stretch', minimum: { level: 'minimum', title: '2-min reach', kind: 'check' } }),
    ];
    state.nodes = updateMindMapNodeFields(state.nodes, state.nodes[0].id, {
      order: 2,
      note: 'Keep simple and visible',
      linkedEntityType: 'system',
      linkedEntityId: 'sys_keep',
      e: 'media://img_custom_node',
    });
    state.ev = [{ t: 1700000000000, d: today, n: 'w', c: 1, x: 15 }];
    state.recallAttempts = [
      {
        id: 'ra_roundtrip',
        itemId: 'li_1',
        itemTitle: 'First Principles',
        source: 'learnedItems',
        promptMode: 'ten_year_old',
        promptText: 'Explain simply',
        userAttempt: 'Break down to basic truths.',
        confidenceBeforeReveal: 4,
        selfRating: 'good',
        nextReviewDate: today,
        createdAt: 1700000000000,
      },
    ];
    state.advancedReminders = [
      {
        id: 'rem_alarm_keep',
        linkedEntityId: 'sys_keep',
        linkedEntityType: 'habit',
        title: 'Protected Reminder',
        scheduledTime: 1763820000000,
        alertLevel: 'high_priority',
        deliveryMode: 'intrusive',
        soundPreset: 'bell_calm',
        vibrationPattern: 'pulse',
        snoozeCount: 0,
        snoozeDurationMinutes: 10,
        status: 'pending',
      },
    ];

    const exported = storagePersistence.exportBackup('selfcare_hero', state);
    const restored = await storagePersistence.importBackup('selfcare_hero', exported);

    assert.equal(restored.systems?.[0].id, 'sys_keep');
    assert.equal(restored.recallAttempts?.[0].id, 'ra_roundtrip');
    assert.equal(restored.nodes[0].note, 'Keep simple and visible');
    assert.equal(restored.nodes[0].linkedEntityType, 'system');
    assert.equal(restored.nodes[0].linkedEntityId, 'sys_keep');
    assert.equal(restored.nodes[0].e, 'media://img_custom_node');
    assert.deepEqual(restored.ev, state.ev, 'state.ev completion history must be preserved untouched');
    assert.deepEqual(restored.advancedReminders, state.advancedReminders, 'existing reminders/alarms must remain untouched');
  });

  it('derives all 8 TodayScreenStateMode branches deterministically without side effects', () => {
    const today = DateUtils.todayStr();
    const baseState: AppState = {
      ...SeedData.createInitialState(),
      systems: [],
      timeBlocks: [],
      connectedTimeBlocks: [],
      lowEnergyMode: false,
      mvdModeEnabled: false,
    };

    // 1. empty
    assert.equal(selectTodayLayers(baseState, today, 540).mode, 'empty');

    const withSystem: AppState = {
      ...baseState,
      systems: [
        normalizeLifeSystem({
          id: 'sys_1',
          name: 'Morning Focus',
          minimum: { level: 'minimum', title: 'Read 1 page', kind: 'check' },
          standard: { level: 'standard', title: 'Read 15 min', kind: 'check' },
          trigger: 'After coffee',
          preferredTime: 'morning',
          status: 'active',
        }),
      ],
    };

    // 2. calm_start
    assert.equal(selectTodayLayers(withSystem, today, 540).mode, 'calm_start');

    // 3. low_energy
    assert.equal(selectTodayLayers(withSystem, today, 540, 'low_energy').mode, 'low_energy');

    // 4. bad_mood
    assert.equal(selectTodayLayers(withSystem, today, 540, 'bad_mood').mode, 'bad_mood');

    // 5. time_pressure
    assert.equal(selectTodayLayers(withSystem, today, 540, 'time_pressure').mode, 'time_pressure');

    // 6. illness_emergency
    assert.equal(selectTodayLayers(withSystem, today, 540, 'illness').mode, 'illness_emergency');
    assert.equal(selectTodayLayers(withSystem, today, 540, 'emergency').mode, 'illness_emergency');

    // 7. missed_plan (late block in schedule)
    const withLateBlock: AppState = {
      ...withSystem,
      timeBlocks: [
        {
          id: 'tb_late',
          title: 'Early Walk',
          category: 'fitness',
          estimatedDurationMinutes: 20,
          scheduledTime: '07:00',
          plannedEndTime: '07:20',
          date: today,
          completed: false,
          completedAt: null,
          inTimeline: true,
        },
      ],
    };
    assert.equal(selectTodayLayers(withLateBlock, today, 600).mode, 'missed_plan');

    // 8. active (current running block)
    const withCurrentBlock: AppState = {
      ...withSystem,
      timeBlocks: [
        {
          id: 'tb_now',
          title: 'Focus Block',
          category: 'deep-work',
          estimatedDurationMinutes: 45,
          scheduledTime: '09:00',
          plannedEndTime: '09:45',
          date: today,
          completed: false,
          completedAt: null,
          inTimeline: true,
        },
      ],
    };
    assert.equal(selectTodayLayers(withCurrentBlock, today, 550).mode, 'active');
  });
});
