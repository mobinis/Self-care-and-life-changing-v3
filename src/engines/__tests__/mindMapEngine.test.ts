/// <reference types="node" />
import assert from 'node:assert/strict';
import test from 'node:test';
import { createSeedState } from '../../data/seedState';
import {
  addChildNode,
  archiveNodeSubtree,
  buildOutlineTree,
  computeConstellationLayout,
  computeFitToView,
  computeMindMapStats,
  createMindMapRelationship,
  createRootPillar,
  deleteNodeSubtree,
  getRelationshipsForNode,
  moveNodeToParent,
  reorderSibling,
  validateNodeTitle,
} from '../mindMapEngine';

function assertNoOverlappingNodes(
  points: ReturnType<typeof computeConstellationLayout>['nodes']
) {
  for (let i = 0; i < points.length; i++) {
    for (let j = i + 1; j < points.length; j++) {
      const a = points[i];
      const b = points[j];
      const dx = Math.abs(a.x - b.x);
      const dy = Math.abs(a.y - b.y);
      const minW = (a.width + b.width) / 2;
      const minH = (a.height + b.height) / 2;
      const overlaps = dx < minW - 0.5 && dy < minH - 0.5;
      assert.equal(
        overlaps,
        false,
        `Nodes overlap: "${a.label}" (${a.x},${a.y} ${a.width}x${a.height}) vs "${b.label}" (${b.x},${b.y} ${b.width}x${b.height})`
      );
    }
  }
}

test('validateNodeTitle rejects blank and overly long titles', () => {
  assert.equal(validateNodeTitle('   ').valid, false);
  assert.equal(validateNodeTitle('x'.repeat(81)).valid, false);
  assert.equal(validateNodeTitle('Zone 2 Aerobic Base').valid, true);
});

test('Constellation and Hierarchy layouts are strictly collision-free even on dense trees', () => {
  const seed = createSeedState();
  let nodes = [...seed.nodes];
  for (let i = 0; i < 18; i++) {
    const parentId = i % 3 === 0 ? 'work' : i % 3 === 1 ? 'learn' : 'body';
    const res = addChildNode(nodes, {
      parentId,
      title: `Concept Node ${i + 1}`,
      nature: i % 2 === 0 ? 'skill' : 'habit',
      nowMs: 1700000000000 + i,
    });
    assert.equal(res.validation.valid, true);
    nodes = res.nodes;
  }

  const constellation = computeConstellationLayout(nodes, seed.habitStacks, {
    viewMode: 'canvas',
  });
  assert.ok(constellation.nodes.length >= 20);
  assertNoOverlappingNodes(constellation.nodes);

  const hierarchy = computeConstellationLayout(nodes, seed.habitStacks, {
    viewMode: 'radial',
  });
  assert.ok(hierarchy.nodes.length >= 20);
  assertNoOverlappingNodes(hierarchy.nodes);

  const fit = computeFitToView(constellation.nodes, 900, 500);
  assert.ok(fit.zoom >= 0.42 && fit.zoom <= 1.4);
});

test('moveNodeToParent prevents moving node into itself or its descendants', () => {
  const seed = createSeedState();
  const rootRes = createRootPillar(seed.nodes, 'Craft Pillar', '🛠️');
  const rootNode = rootRes.created;
  if (!rootNode) throw new Error('Expected rootNode');
  const c1 = addChildNode(rootRes.nodes, { parentId: rootNode.id, title: 'Branch A', nowMs: 100 });
  const c1Node = c1.created;
  if (!c1Node) throw new Error('Expected c1Node');
  const c2 = addChildNode(c1.nodes, { parentId: c1Node.id, title: 'Leaf B', nowMs: 101 });
  const c2Node = c2.created;
  if (!c2Node) throw new Error('Expected c2Node');

  const cycleAttempt = moveNodeToParent(c2.nodes, c1Node.id, c2Node.id);
  assert.equal(cycleAttempt.validation.valid, false);

  const selfAttempt = moveNodeToParent(c2.nodes, c1Node.id, c1Node.id);
  assert.equal(selfAttempt.validation.valid, false);

  const validMove = moveNodeToParent(c2.nodes, c2Node.id, rootNode.id);
  assert.equal(validMove.validation.valid, true);
});

test('reorderSibling, archiveNodeSubtree, cross-links, and deleteNodeSubtree keep graph consistent', () => {
  const seed = createSeedState();
  const reordered = reorderSibling(seed.nodes, 'h_deep', 'down');
  assert.ok(reordered.length === seed.nodes.length);

  const activeSkills = seed.nodes.filter((n) => n.p !== '0');
  assert.ok(activeSkills.length >= 2);
  const relRes = createMindMapRelationship(
    seed.nodes,
    [],
    activeSkills[0].id,
    activeSkills[1].id,
    'Prerequisite for'
  );
  assert.equal(relRes.validation.valid, true);
  assert.equal(getRelationshipsForNode(activeSkills[0].id, seed.nodes, relRes.habitStacks).length, 1);

  const dupRes = createMindMapRelationship(
    seed.nodes,
    relRes.habitStacks,
    activeSkills[0].id,
    activeSkills[1].id,
    'Supports'
  );
  assert.equal(dupRes.validation.valid, false);

  const archived = archiveNodeSubtree(seed.nodes, activeSkills[0].id, true);
  assert.ok(archived.changedCount >= 1);

  const deleted = deleteNodeSubtree(seed.nodes, relRes.habitStacks, activeSkills[0].id);
  assert.ok(deleted.deletedCount >= 1);
  assert.equal(deleted.habitStacks.length, 0);

  const outline = buildOutlineTree(seed.nodes, { searchQuery: 'Deep' });
  assert.ok(outline.length >= 1);

  const stats = computeMindMapStats(seed.nodes, relRes.habitStacks, seed.ev, '2026-12-15');
  assert.ok(stats.activeNodeCount > 0 && stats.rootCount >= 1);
});
