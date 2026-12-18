import type { EventRecord, HabitStackLink, NodeItem } from '../types';

export type MindMapViewMode = 'canvas' | 'radial' | 'outline';

export interface MindMapValidation {
  valid: boolean;
  error?: string;
}

export interface MindMapTreeBranch {
  node: NodeItem;
  depth: number;
  descendantCount: number;
  directChildCount: number;
  isMatched: boolean;
  children: MindMapTreeBranch[];
}

export interface MindMapLayoutPoint {
  id: string;
  label: string;
  emoji: string;
  kind: 'center' | 'pillar' | 'skill';
  pillarId: string;
  x: number;
  y: number;
  width: number;
  height: number;
  depth: number;
  side: -1 | 0 | 1;
  colorHex: string;
  parentId?: string;
  nodeItem?: NodeItem;
  childCount: number;
  hiddenDescendantCount: number;
  isCollapsed: boolean;
  isMatched: boolean;
  isDimmed: boolean;
  isOnSelectedPath: boolean;
}

export interface MindMapEdge {
  id: string;
  fromId: string;
  toId: string;
  fromX: number;
  fromY: number;
  toX: number;
  toY: number;
  kind: 'hierarchy' | 'relationship';
  label: string;
  pillarId: string;
  isHighlighted: boolean;
  isDimmed: boolean;
}

export interface MindMapLayoutResult {
  nodes: MindMapLayoutPoint[];
  edges: MindMapEdge[];
  totalVisibleNodes: number;
  isClippedForSafety: boolean;
}

export interface MindMapViewportTransform {
  zoom: number;
  panX: number;
  panY: number;
}

export interface MindMapNodeRelationship {
  link: HabitStackLink;
  sourceNode?: NodeItem;
  targetNode?: NodeItem;
  direction: 'outgoing' | 'incoming';
  relationLabel: string;
}

export const MAX_TITLE_LENGTH = 80;
export const MAX_CANVAS_NODES = 160;
export const CENTER_CARD_W = 140;
export const CENTER_CARD_H = 58;
export const PILLAR_CARD_W = 192;
export const PILLAR_CARD_H = 68;
export const CHILD_CARD_W = 176;
export const CHILD_CARD_H = 64;
export const HORIZONTAL_LEVEL_GAP = 48;
export const VERTICAL_SIBLING_GAP = 16;
export const TOPDOWN_COL_GAP = 18;
export const TOPDOWN_ROW_GAP = 58;

export const DEFAULT_RELATION_LABELS = [
  'Supports',
  'Prerequisite for',
  'Reinforces',
  'Stacks into',
  'Balances',
] as const;

export const DEFAULT_ROOT_COLORS = [
  '#3D7A5A',
  '#4E6E8E',
  '#B86A36',
  '#6E5A8A',
  '#A65252',
  '#7B7870',
] as const;

export const PILLAR_COLOR_MAP: Record<string, string> = {
  body: '#3D7A5A',
  work: '#B86A36',
  build: '#B86A36',
  learn: '#6E5A8A',
  mind: '#4E6E8E',
  rest: '#7B7870',
  faith: '#7B7870',
  care: '#A65252',
};

export function isArchivedNode(node: NodeItem): boolean {
  return Boolean(node.isArchived ?? node.archived);
}

export function resolvePillarColorHex(pillarId: string, customHex?: string): string {
  if (customHex && customHex.trim().startsWith('#')) return customHex.trim();
  return PILLAR_COLOR_MAP[pillarId] ?? '#3D7A5A';
}

export function validateNodeTitle(title: string): MindMapValidation {
  const clean = title.trim();
  if (!clean) return { valid: false, error: 'Enter a concept title.' };
  if (clean.length > MAX_TITLE_LENGTH) {
    return { valid: false, error: `Title must be ${MAX_TITLE_LENGTH} characters or less.` };
  }
  return { valid: true };
}

function sortChildren(items: NodeItem[]): NodeItem[] {
  return [...items].sort((a, b) => {
    const oa = a.order ?? Number.MAX_SAFE_INTEGER;
    const ob = b.order ?? Number.MAX_SAFE_INTEGER;
    if (oa !== ob) return oa - ob;
    return a.n.localeCompare(b.n);
  });
}

export function collectDescendantIds(
  nodes: NodeItem[],
  rootId: string,
  includeArchived = true
): Set<string> {
  const scoped = includeArchived ? nodes : nodes.filter((n) => !isArchivedNode(n));
  const byParent = new Map<string, NodeItem[]>();
  for (const n of scoped) {
    const arr = byParent.get(n.p) ?? [];
    arr.push(n);
    byParent.set(n.p, arr);
  }
  const visited = new Set<string>();
  const queue: string[] = (byParent.get(rootId) ?? []).map((n) => n.id);
  while (queue.length > 0) {
    const cur = queue.shift()!;
    if (cur === rootId || visited.has(cur)) continue;
    visited.add(cur);
    for (const child of byParent.get(cur) ?? []) {
      if (child.id !== rootId && !visited.has(child.id)) queue.push(child.id);
    }
  }
  return visited;
}

export function collectAncestorIds(nodes: NodeItem[], targetId: string): Set<string> {
  const byId = new Map(nodes.map((n) => [n.id, n]));
  const ancestors = new Set<string>();
  let cur = byId.get(targetId);
  let guard = 0;
  while (cur && cur.p !== '0' && guard < 120) {
    if (ancestors.has(cur.p)) break;
    ancestors.add(cur.p);
    cur = byId.get(cur.p);
    guard++;
  }
  return ancestors;
}

export function resolveRootPillarId(nodes: NodeItem[], nodeId: string): string {
  const byId = new Map(nodes.map((n) => [n.id, n]));
  let cur = byId.get(nodeId);
  if (!cur) return 'body';
  const visited = new Set<string>([cur.id]);
  let guard = 0;
  while (cur.p !== '0' && guard < 120) {
    const parent = byId.get(cur.p);
    if (!parent || visited.has(parent.id)) break;
    visited.add(parent.id);
    cur = parent;
    guard++;
  }
  return cur.id || 'body';
}

export function buildParentBreadcrumb(nodes: NodeItem[], nodeId: string): string {
  const byId = new Map(nodes.map((n) => [n.id, n]));
  const parts: string[] = [];
  let cur = byId.get(nodeId);
  const seen = new Set<string>();
  let guard = 0;
  while (cur && cur.p !== '0' && guard < 20) {
    const parent = byId.get(cur.p);
    if (!parent || seen.has(parent.id)) break;
    seen.add(parent.id);
    parts.push(parent.n);
    cur = parent;
    guard++;
  }
  return parts.length === 0 ? 'Root Pillar' : parts.reverse().join(' › ');
}

export function findMatchingNodeIds(
  nodes: NodeItem[],
  query: string,
  includeArchived = false
): Set<string> {
  const q = query.trim().toLowerCase();
  if (!q) return new Set();
  const out = new Set<string>();
  for (const n of nodes) {
    if (!includeArchived && isArchivedNode(n)) continue;
    if (
      n.n.toLowerCase().includes(q) ||
      n.note?.toLowerCase().includes(q) ||
      n.whyLearn?.toLowerCase().includes(q) ||
      n.ifThenAnchor?.toLowerCase().includes(q) ||
      n.anchorCue?.toLowerCase().includes(q) ||
      n.nature.toLowerCase().includes(q)
    ) {
      out.add(n.id);
    }
  }
  return out;
}

export function createRootPillar(
  nodes: NodeItem[],
  title: string,
  emoji = '🌿',
  colorHex?: string,
  nowMs = Date.now()
): { nodes: NodeItem[]; created: NodeItem | null; validation: MindMapValidation } {
  const validation = validateNodeTitle(title);
  if (!validation.valid) return { nodes, created: null, validation };
  const activeRoots = nodes.filter((n) => n.p === '0' && !isArchivedNode(n));
  const maxOrder = activeRoots.reduce((acc, n) => Math.max(acc, n.order ?? 0), 0);
  const cleanTitle = title.trim();
  const created: NodeItem = {
    id: `pillar_${nowMs}_${Math.floor(Math.random() * 1000)}`,
    p: '0',
    e: emoji.trim().slice(0, 4) || '🌿',
    n: cleanTitle,
    g: 1,
    nature: 'pillar',
    importance: 'high',
    color: colorHex?.trim() || DEFAULT_ROOT_COLORS[activeRoots.length % DEFAULT_ROOT_COLORS.length],
    isArchived: false,
    archived: false,
    order: maxOrder + 1,
    masteryLevel: 4,
  };
  return { nodes: [...nodes, created], created, validation };
}

export function addChildNode(
  nodes: NodeItem[],
  params: {
    parentId: string;
    title: string;
    emoji?: string;
    nature?: NodeItem['nature'];
    importance?: NodeItem['importance'];
    routineTime?: NodeItem['routineTime'];
    whyLearn?: string;
    note?: string;
    ifThenAnchor?: string;
    masteryLevel?: number;
    nowMs?: number;
  }
): { nodes: NodeItem[]; created: NodeItem | null; validation: MindMapValidation } {
  const validation = validateNodeTitle(params.title);
  if (!validation.valid) return { nodes, created: null, validation };
  const parentExists =
    params.parentId === '0' || nodes.some((n) => n.id === params.parentId && !isArchivedNode(n));
  if (!parentExists) {
    return { nodes, created: null, validation: { valid: false, error: 'Parent node not found.' } };
  }
  const siblings = nodes.filter((n) => n.p === params.parentId && !isArchivedNode(n));
  const maxOrder = siblings.reduce((acc, n) => Math.max(acc, n.order ?? 0), 0);
  const nowMs = params.nowMs ?? Date.now();
  const mastery = Math.max(0, Math.min(10, params.masteryLevel ?? 3));
  const created: NodeItem = {
    id: `node_${nowMs}_${Math.floor(Math.random() * 1000)}`,
    p: params.parentId,
    e: params.emoji?.trim().slice(0, 4) || '🌱',
    n: params.title.trim(),
    g: 1,
    nature: params.nature ?? 'skill',
    importance: params.importance ?? 'medium',
    routineTime: params.routineTime ?? 'anytime',
    whyLearn: params.whyLearn?.trim() || undefined,
    note: params.note?.trim() || undefined,
    ifThenAnchor: params.ifThenAnchor?.trim() || undefined,
    anchorCue: params.ifThenAnchor?.trim() || undefined,
    masteryLevel: mastery,
    masteryStage: mastery >= 8 ? 'adept' : mastery >= 4 ? 'practitioner' : 'novice',
    isArchived: false,
    archived: false,
    order: maxOrder + 1,
  };
  return { nodes: [...nodes, created], created, validation };
}

export function canMoveNodeToParent(
  nodes: NodeItem[],
  nodeId: string,
  newParentId: string
): MindMapValidation {
  const target = nodes.find((n) => n.id === nodeId);
  if (!target) return { valid: false, error: 'Node not found.' };
  if (nodeId === newParentId) return { valid: false, error: 'Cannot move a node inside itself.' };
  if (target.p === newParentId) return { valid: false, error: 'Node is already inside that parent.' };
  if (newParentId !== '0') {
    const dest = nodes.find((n) => n.id === newParentId && !isArchivedNode(n));
    if (!dest) return { valid: false, error: 'Destination parent does not exist.' };
    const descendants = collectDescendantIds(nodes, nodeId, true);
    if (descendants.has(dest.id)) {
      return { valid: false, error: 'Cannot move a branch inside its own descendant.' };
    }
  }
  return { valid: true };
}

export function moveNodeToParent(
  nodes: NodeItem[],
  nodeId: string,
  newParentId: string
): { nodes: NodeItem[]; validation: MindMapValidation } {
  const validation = canMoveNodeToParent(nodes, nodeId, newParentId);
  if (!validation.valid) return { nodes, validation };
  const targetSiblings = nodes.filter((n) => n.p === newParentId && !isArchivedNode(n));
  const nextOrder = targetSiblings.reduce((acc, n) => Math.max(acc, n.order ?? 0), 0) + 1;
  return {
    nodes: nodes.map((n) => (n.id === nodeId ? { ...n, p: newParentId, order: nextOrder } : n)),
    validation,
  };
}

export function reorderSibling(nodes: NodeItem[], nodeId: string, direction: 'up' | 'down'): NodeItem[] {
  const target = nodes.find((n) => n.id === nodeId && !isArchivedNode(n));
  if (!target) return nodes;
  const siblings = sortChildren(nodes.filter((n) => n.p === target.p && !isArchivedNode(n)));
  const idx = siblings.findIndex((s) => s.id === nodeId);
  const swapIdx = direction === 'up' ? idx - 1 : idx + 1;
  if (idx === -1 || swapIdx < 0 || swapIdx >= siblings.length) return nodes;
  const mutable = [...siblings];
  const [moved] = mutable.splice(idx, 1);
  mutable.splice(swapIdx, 0, moved);
  const orderMap = new Map(mutable.map((s, i) => [s.id, i + 1]));
  return nodes.map((n) => {
    const nextOrder = orderMap.get(n.id);
    return nextOrder !== undefined ? { ...n, order: nextOrder } : n;
  });
}

export function archiveNodeSubtree(
  nodes: NodeItem[],
  targetId: string,
  archived = true
): { nodes: NodeItem[]; changedCount: number } {
  if (!nodes.some((n) => n.id === targetId)) return { nodes, changedCount: 0 };
  const affected = collectDescendantIds(nodes, targetId, true);
  affected.add(targetId);
  let changedCount = 0;
  const nextNodes = nodes.map((n) => {
    if (affected.has(n.id) && isArchivedNode(n) !== archived) {
      changedCount++;
      return { ...n, isArchived: archived, archived };
    }
    return n;
  });
  return { nodes: nextNodes, changedCount };
}

export function deleteNodeSubtree(
  nodes: NodeItem[],
  links: HabitStackLink[],
  targetId: string
): { nodes: NodeItem[]; habitStacks: HabitStackLink[]; deletedCount: number } {
  if (!nodes.some((n) => n.id === targetId)) {
    return { nodes, habitStacks: links, deletedCount: 0 };
  }
  const toDelete = collectDescendantIds(nodes, targetId, true);
  toDelete.add(targetId);
  return {
    nodes: nodes.filter((n) => !toDelete.has(n.id)),
    habitStacks: links.filter(
      (l) => !toDelete.has(l.triggerHabitId ?? '') && !toDelete.has(l.followUpHabitId ?? '')
    ),
    deletedCount: toDelete.size,
  };
}

let relIdSeq = 0;

export function createMindMapRelationship(
  nodes: NodeItem[],
  links: HabitStackLink[],
  sourceId: string,
  targetId: string,
  relationLabel = 'Supports'
): { habitStacks: HabitStackLink[]; validation: MindMapValidation } {
  if (!sourceId || !targetId) {
    return { habitStacks: links, validation: { valid: false, error: 'Choose two concepts to connect.' } };
  }
  if (sourceId === targetId) {
    return { habitStacks: links, validation: { valid: false, error: 'Cannot link a concept to itself.' } };
  }
  const src = nodes.find((n) => n.id === sourceId && !isArchivedNode(n));
  const dst = nodes.find((n) => n.id === targetId && !isArchivedNode(n));
  if (!src || !dst) {
    return { habitStacks: links, validation: { valid: false, error: 'Both concepts must be active.' } };
  }
  if (links.some((l) => l.triggerHabitId === sourceId && l.followUpHabitId === targetId)) {
    return { habitStacks: links, validation: { valid: false, error: 'Cross-link already exists.' } };
  }
  const label = relationLabel.trim().slice(0, 40) || 'Supports';
  const now = Date.now();
  const nextLink: HabitStackLink = {
    id: `mm_rel_${now}_${++relIdSeq}`,
    anchorLabel: src.n,
    newBehavior: `${label}: ${dst.n}`,
    createdAt: now,
    triggerHabitId: sourceId,
    followUpHabitId: targetId,
    promptMessage: label,
    momentumBonusXp: 10,
  };
  return { habitStacks: [...links, nextLink], validation: { valid: true } };
}

export function getRelationshipsForNode(
  nodeId: string,
  nodes: NodeItem[],
  links: HabitStackLink[],
  includeArchived = false
): MindMapNodeRelationship[] {
  const byId = new Map(nodes.map((n) => [n.id, n]));
  const out: MindMapNodeRelationship[] = [];
  for (const link of links) {
    if (!link.triggerHabitId || !link.followUpHabitId) continue;
    const src = byId.get(link.triggerHabitId);
    const dst = byId.get(link.followUpHabitId);
    if (!src || !dst) continue;
    if (!includeArchived && (isArchivedNode(src) || isArchivedNode(dst))) continue;
    const relationLabel = (link.promptMessage ?? 'Supports').trim() || 'Supports';
    if (link.triggerHabitId === nodeId) {
      out.push({ link, sourceNode: src, targetNode: dst, direction: 'outgoing', relationLabel });
    } else if (link.followUpHabitId === nodeId) {
      out.push({ link, sourceNode: src, targetNode: dst, direction: 'incoming', relationLabel });
    }
  }
  return out;
}

export function buildOutlineTree(
  nodes: NodeItem[],
  opts: {
    searchQuery?: string;
    rootPillarId?: string;
    focusedBranchId?: string | null;
    includeArchived?: boolean;
  } = {}
): MindMapTreeBranch[] {
  const includeArchived = opts.includeArchived ?? false;
  const scoped = includeArchived ? nodes : nodes.filter((n) => !isArchivedNode(n));
  const query = (opts.searchQuery ?? '').trim().toLowerCase();
  const matchedIds = query ? findMatchingNodeIds(scoped, query, true) : new Set<string>();
  const visibleBranchIds = new Set<string>();
  matchedIds.forEach((id) => {
    visibleBranchIds.add(id);
    collectAncestorIds(scoped, id).forEach((aid) => visibleBranchIds.add(aid));
  });

  const byParent = new Map<string, NodeItem[]>();
  for (const n of scoped) {
    const arr = byParent.get(n.p) ?? [];
    arr.push(n);
    byParent.set(n.p, arr);
  }
  for (const [k, list] of byParent.entries()) {
    byParent.set(k, sortChildren(list));
  }

  const buildBranch = (node: NodeItem, depth: number, visited: Set<string>): MindMapTreeBranch => {
    const nextVisited = new Set(visited);
    nextVisited.add(node.id);
    const rawChildren = (byParent.get(node.id) ?? []).filter((c) => !nextVisited.has(c.id));
    const filteredChildren = query
      ? rawChildren.filter((c) => visibleBranchIds.has(c.id) || matchedIds.has(node.id))
      : rawChildren;
    const children = filteredChildren.map((c) => buildBranch(c, depth + 1, nextVisited));
    const descendantCount = children.reduce((acc, c) => acc + 1 + c.descendantCount, 0);
    return {
      node,
      depth,
      descendantCount,
      directChildCount: rawChildren.length,
      isMatched: matchedIds.has(node.id),
      children,
    };
  };

  if (opts.focusedBranchId) {
    const focused = scoped.find((n) => n.id === opts.focusedBranchId);
    if (focused) return [buildBranch(focused, 0, new Set())];
  }

  let roots = byParent.get('0') ?? [];
  if (opts.rootPillarId && opts.rootPillarId !== 'all') {
    roots = roots.filter((r) => r.id === opts.rootPillarId);
  }
  if (query) {
    roots = roots.filter((r) => visibleBranchIds.has(r.id) || matchedIds.has(r.id));
  }
  return roots.map((r) => buildBranch(r, 0, new Set()));
}

/**
 * Collision-Free Concept Architecture Layout Engine.
 * Supports:
 * - Balanced Split-Spine Constellation (`canvas`)
 * - Top-Down Hierarchy Tree (`radial`)
 * Zero overlapping cards guaranteed by bottom-up subtree bounding measurement.
 */
export function computeConstellationLayout(
  nodes: NodeItem[],
  habitStacks: HabitStackLink[] = [],
  opts: {
    viewMode?: MindMapViewMode;
    rootPillarId?: string;
    focusedBranchId?: string | null;
    searchQuery?: string;
    selectedNodeId?: string | null;
    collapsedBranchIds?: Set<string>;
    includeArchived?: boolean;
    maxCanvasNodes?: number;
  } = {}
): MindMapLayoutResult {
  const includeArchived = opts.includeArchived ?? false;
  const scoped = includeArchived ? nodes : nodes.filter((n) => !isArchivedNode(n));
  if (scoped.length === 0) {
    return { nodes: [], edges: [], totalVisibleNodes: 0, isClippedForSafety: false };
  }

  const viewMode = opts.viewMode ?? 'canvas';
  const isTopDown = viewMode === 'radial';
  const collapsed = opts.collapsedBranchIds ?? new Set<string>();
  const query = (opts.searchQuery ?? '').trim().toLowerCase();
  const matchedIds = query ? findMatchingNodeIds(scoped, query, true) : new Set<string>();
  const illuminatedIds = new Set<string>();
  matchedIds.forEach((id) => {
    illuminatedIds.add(id);
    collectAncestorIds(scoped, id).forEach((aid) => illuminatedIds.add(aid));
  });

  const selectedPathIds = new Set<string>();
  if (opts.selectedNodeId) {
    selectedPathIds.add(opts.selectedNodeId);
    collectAncestorIds(scoped, opts.selectedNodeId).forEach((aid) => selectedPathIds.add(aid));
  }

  const byId = new Map(scoped.map((n) => [n.id, n]));
  const byParent = new Map<string, NodeItem[]>();
  for (const n of scoped) {
    const list = byParent.get(n.p) ?? [];
    list.push(n);
    byParent.set(n.p, list);
  }
  for (const [k, list] of byParent.entries()) {
    byParent.set(k, sortChildren(list));
  }

  const safeCap = Math.max(12, opts.maxCanvasNodes ?? MAX_CANVAS_NODES);
  const outPoints: MindMapLayoutPoint[] = [];
  const outEdges: MindMapEdge[] = [];
  const visited = new Set<string>();
  let totalVisibleNodes = 0;
  let isClippedForSafety = false;

  const tryAddPoint = (pt: MindMapLayoutPoint): boolean => {
    totalVisibleNodes++;
    if (outPoints.length >= safeCap) {
      isClippedForSafety = true;
      return false;
    }
    outPoints.push(pt);
    return true;
  };

  const visibleChildrenOf = (nodeId: string, seen: Set<string>): NodeItem[] => {
    if (collapsed.has(nodeId)) return [];
    const raw = (byParent.get(nodeId) ?? []).filter((c) => !seen.has(c.id));
    return query ? raw.filter((c) => illuminatedIds.has(c.id) || matchedIds.has(nodeId)) : raw;
  };

  const spanCache = new Map<string, number>();
  const measureSpan = (node: NodeItem, depth: number, seen: Set<string>): number => {
    const cached = spanCache.get(node.id);
    if (cached !== undefined) return cached;
    const nextSeen = new Set(seen);
    nextSeen.add(node.id);
    const isRootCard = node.p === '0' || depth === 0;
    const w = isRootCard ? PILLAR_CARD_W : CHILD_CARD_W;
    const h = isRootCard ? PILLAR_CARD_H : CHILD_CARD_H;
    const kids = visibleChildrenOf(node.id, nextSeen);
    let span: number;
    if (kids.length === 0) {
      span = isTopDown ? w : h;
    } else {
      const gap = isTopDown ? TOPDOWN_COL_GAP : VERTICAL_SIBLING_GAP;
      const kidsSum =
        kids.reduce((sum, c) => sum + measureSpan(c, depth + 1, nextSeen), 0) + gap * (kids.length - 1);
      span = Math.max(isTopDown ? w : h, kidsSum);
    }
    spanCache.set(node.id, span);
    return span;
  };

  const layoutHorizontalSubtree = (
    node: NodeItem,
    centerX: number,
    centerY: number,
    side: -1 | 1,
    depth: number,
    pillarId: string,
    parentPt: MindMapLayoutPoint | null,
    seen: Set<string>
  ) => {
    if (visited.has(node.id)) return;
    visited.add(node.id);
    const nextSeen = new Set(seen);
    nextSeen.add(node.id);
    const isRootCard = node.p === '0' || depth === 0;
    const width = isRootCard ? PILLAR_CARD_W : CHILD_CARD_W;
    const height = isRootCard ? PILLAR_CARD_H : CHILD_CARD_H;
    const directKids = byParent.get(node.id) ?? [];
    const hiddenDescendantCount = collapsed.has(node.id) ? collectDescendantIds(scoped, node.id, true).size : 0;

    const pt: MindMapLayoutPoint = {
      id: node.id,
      label: node.n,
      emoji: node.e,
      kind: isRootCard ? 'pillar' : 'skill',
      pillarId,
      x: centerX,
      y: centerY,
      width,
      height,
      depth,
      side,
      colorHex: resolvePillarColorHex(pillarId, node.color),
      parentId: parentPt?.id,
      nodeItem: node,
      childCount: directKids.length,
      hiddenDescendantCount,
      isCollapsed: collapsed.has(node.id),
      isMatched: matchedIds.has(node.id),
      isDimmed: Boolean(query && !illuminatedIds.has(node.id)),
      isOnSelectedPath: selectedPathIds.has(node.id),
    };
    if (!tryAddPoint(pt)) return;

    if (parentPt) {
      outEdges.push({
        id: `hier_${parentPt.id}_${node.id}`,
        fromId: parentPt.id,
        toId: node.id,
        fromX: parentPt.x + (side * parentPt.width) / 2,
        fromY: parentPt.y,
        toX: centerX - (side * width) / 2,
        toY: centerY,
        kind: 'hierarchy',
        label: '',
        pillarId,
        isHighlighted:
          (selectedPathIds.has(node.id) && selectedPathIds.has(parentPt.id)) || matchedIds.has(node.id),
        isDimmed: Boolean(query && !illuminatedIds.has(node.id)),
      });
    }

    const kids = visibleChildrenOf(node.id, nextSeen);
    if (kids.length === 0) return;

    const totalSpan =
      kids.reduce((sum, c) => sum + measureSpan(c, depth + 1, nextSeen), 0) +
      VERTICAL_SIBLING_GAP * (kids.length - 1);
    let cursorY = centerY - totalSpan / 2;
    for (const child of kids) {
      const childSpan = measureSpan(child, depth + 1, nextSeen);
      const childY = cursorY + childSpan / 2;
      const stepX = width / 2 + HORIZONTAL_LEVEL_GAP + CHILD_CARD_W / 2;
      layoutHorizontalSubtree(
        child,
        centerX + side * stepX,
        childY,
        side,
        depth + 1,
        pillarId,
        pt,
        nextSeen
      );
      cursorY += childSpan + VERTICAL_SIBLING_GAP;
    }
  };

  const layoutTopDownSubtree = (
    node: NodeItem,
    centerX: number,
    centerY: number,
    depth: number,
    pillarId: string,
    parentPt: MindMapLayoutPoint | null,
    seen: Set<string>
  ) => {
    if (visited.has(node.id)) return;
    visited.add(node.id);
    const nextSeen = new Set(seen);
    nextSeen.add(node.id);
    const isRootCard = node.p === '0' || depth === 0;
    const width = isRootCard ? PILLAR_CARD_W : CHILD_CARD_W;
    const height = isRootCard ? PILLAR_CARD_H : CHILD_CARD_H;
    const directKids = byParent.get(node.id) ?? [];
    const hiddenDescendantCount = collapsed.has(node.id) ? collectDescendantIds(scoped, node.id, true).size : 0;

    const pt: MindMapLayoutPoint = {
      id: node.id,
      label: node.n,
      emoji: node.e,
      kind: isRootCard ? 'pillar' : 'skill',
      pillarId,
      x: centerX,
      y: centerY,
      width,
      height,
      depth,
      side: 0,
      colorHex: resolvePillarColorHex(pillarId, node.color),
      parentId: parentPt?.id,
      nodeItem: node,
      childCount: directKids.length,
      hiddenDescendantCount,
      isCollapsed: collapsed.has(node.id),
      isMatched: matchedIds.has(node.id),
      isDimmed: Boolean(query && !illuminatedIds.has(node.id)),
      isOnSelectedPath: selectedPathIds.has(node.id),
    };
    if (!tryAddPoint(pt)) return;

    if (parentPt) {
      outEdges.push({
        id: `hier_${parentPt.id}_${node.id}`,
        fromId: parentPt.id,
        toId: node.id,
        fromX: parentPt.x,
        fromY: parentPt.y + parentPt.height / 2,
        toX: centerX,
        toY: centerY - height / 2,
        kind: 'hierarchy',
        label: '',
        pillarId,
        isHighlighted:
          (selectedPathIds.has(node.id) && selectedPathIds.has(parentPt.id)) || matchedIds.has(node.id),
        isDimmed: Boolean(query && !illuminatedIds.has(node.id)),
      });
    }

    const kids = visibleChildrenOf(node.id, nextSeen);
    if (kids.length === 0) return;

    const totalSpan =
      kids.reduce((sum, c) => sum + measureSpan(c, depth + 1, nextSeen), 0) +
      TOPDOWN_COL_GAP * (kids.length - 1);
    let cursorX = centerX - totalSpan / 2;
    for (const child of kids) {
      const childSpan = measureSpan(child, depth + 1, nextSeen);
      const childX = cursorX + childSpan / 2;
      const childY = centerY + height / 2 + TOPDOWN_ROW_GAP + CHILD_CARD_H / 2;
      layoutTopDownSubtree(child, childX, childY, depth + 1, pillarId, pt, nextSeen);
      cursorX += childSpan + TOPDOWN_COL_GAP;
    }
  };

  const focusedNode = opts.focusedBranchId ? byId.get(opts.focusedBranchId) : undefined;
  if (focusedNode) {
    const pid = resolveRootPillarId(scoped, focusedNode.id);
    if (isTopDown) {
      layoutTopDownSubtree(focusedNode, 0, 0, 0, pid, null, new Set());
    } else {
      layoutHorizontalSubtree(focusedNode, 0, 0, 1, 0, pid, null, new Set());
    }
  } else {
    let roots = byParent.get('0') ?? [];
    if (query) roots = roots.filter((r) => illuminatedIds.has(r.id) || matchedIds.has(r.id));
    const singlePillar =
      opts.rootPillarId && opts.rootPillarId !== 'all'
        ? roots.find((r) => r.id === opts.rootPillarId)
        : undefined;

    if (singlePillar) {
      if (isTopDown) {
        layoutTopDownSubtree(singlePillar, 0, 0, 0, singlePillar.id, null, new Set());
      } else {
        layoutHorizontalSubtree(singlePillar, 0, 0, 1, 0, singlePillar.id, null, new Set());
      }
    } else {
      const centerPt: MindMapLayoutPoint = {
        id: 'cairn_architecture_root',
        label: 'Cairn',
        emoji: '🪨',
        kind: 'center',
        pillarId: 'body',
        x: 0,
        y: 0,
        width: CENTER_CARD_W,
        height: CENTER_CARD_H,
        depth: 0,
        side: 0,
        colorHex: '#e4572e',
        childCount: roots.length,
        hiddenDescendantCount: 0,
        isCollapsed: false,
        isMatched: false,
        isDimmed: false,
        isOnSelectedPath: Boolean(opts.selectedNodeId),
      };
      tryAddPoint(centerPt);

      if (isTopDown) {
        const totalW =
          roots.length === 0
            ? 0
            : roots.reduce((sum, r) => sum + measureSpan(r, 1, new Set()), 0) +
              TOPDOWN_COL_GAP * (roots.length - 1);
        let cursorX = -totalW / 2;
        const rootY = CENTER_CARD_H / 2 + TOPDOWN_ROW_GAP + PILLAR_CARD_H / 2;
        for (const pillar of roots) {
          const span = measureSpan(pillar, 1, new Set());
          layoutTopDownSubtree(pillar, cursorX + span / 2, rootY, 1, pillar.id, centerPt, new Set());
          cursorX += span + TOPDOWN_COL_GAP;
        }
      } else {
        const rightRoots: NodeItem[] = [];
        const leftRoots: NodeItem[] = [];
        let rightLoad = 0;
        let leftLoad = 0;
        for (const pillar of roots) {
          const span = measureSpan(pillar, 1, new Set());
          if (rightLoad <= leftLoad) {
            rightRoots.push(pillar);
            rightLoad += span + VERTICAL_SIBLING_GAP;
          } else {
            leftRoots.push(pillar);
            leftLoad += span + VERTICAL_SIBLING_GAP;
          }
        }

        const rightSpan =
          rightRoots.length === 0
            ? 0
            : rightRoots.reduce((s, r) => s + measureSpan(r, 1, new Set()), 0) +
              VERTICAL_SIBLING_GAP * (rightRoots.length - 1);
        let rY = -rightSpan / 2;
        const rX = CENTER_CARD_W / 2 + HORIZONTAL_LEVEL_GAP + PILLAR_CARD_W / 2;
        for (const pillar of rightRoots) {
          const span = measureSpan(pillar, 1, new Set());
          layoutHorizontalSubtree(pillar, rX, rY + span / 2, 1, 1, pillar.id, centerPt, new Set());
          rY += span + VERTICAL_SIBLING_GAP;
        }

        const leftSpan =
          leftRoots.length === 0
            ? 0
            : leftRoots.reduce((s, r) => s + measureSpan(r, 1, new Set()), 0) +
              VERTICAL_SIBLING_GAP * (leftRoots.length - 1);
        let lY = -leftSpan / 2;
        const lX = -(CENTER_CARD_W / 2 + HORIZONTAL_LEVEL_GAP + PILLAR_CARD_W / 2);
        for (const pillar of leftRoots) {
          const span = measureSpan(pillar, 1, new Set());
          layoutHorizontalSubtree(pillar, lX, lY + span / 2, -1, 1, pillar.id, centerPt, new Set());
          lY += span + VERTICAL_SIBLING_GAP;
        }
      }
    }
  }

  // Novak integrative Cross-Links arched above cards
  const positionedById = new Map(outPoints.map((p) => [p.id, p]));
  for (const link of habitStacks) {
    if (!link.triggerHabitId || !link.followUpHabitId) continue;
    const src = positionedById.get(link.triggerHabitId);
    const dst = positionedById.get(link.followUpHabitId);
    if (!src || !dst) continue;
    const srcSelected =
      Boolean(opts.selectedNodeId) && (src.id === opts.selectedNodeId || dst.id === opts.selectedNodeId);
    outEdges.push({
      id: `rel_${link.triggerHabitId}_${link.followUpHabitId}`,
      fromId: src.id,
      toId: dst.id,
      fromX: src.x,
      fromY: src.y - src.height / 2,
      toX: dst.x,
      toY: dst.y - dst.height / 2,
      kind: 'relationship',
      label: link.promptMessage?.trim() || 'Supports',
      pillarId: src.pillarId,
      isHighlighted: srcSelected,
      isDimmed: Boolean(query && !srcSelected && !illuminatedIds.has(src.id) && !illuminatedIds.has(dst.id)),
    });
  }

  return {
    nodes: outPoints,
    edges: outEdges,
    totalVisibleNodes,
    isClippedForSafety,
  };
}

export function computeFitToView(
  points: MindMapLayoutPoint[],
  viewportWidth = 880,
  viewportHeight = 480,
  padding = 56
): MindMapViewportTransform {
  if (
    points.length === 0 ||
    !Number.isFinite(viewportWidth) ||
    !Number.isFinite(viewportHeight) ||
    viewportWidth <= 0 ||
    viewportHeight <= 0
  ) {
    return { zoom: 1, panX: 0, panY: 0 };
  }
  let minX = Infinity;
  let maxX = -Infinity;
  let minY = Infinity;
  let maxY = -Infinity;
  let validCount = 0;
  for (const pt of points) {
    if (
      !Number.isFinite(pt.x) ||
      !Number.isFinite(pt.y) ||
      !Number.isFinite(pt.width) ||
      !Number.isFinite(pt.height)
    ) {
      continue;
    }
    validCount++;
    minX = Math.min(minX, pt.x - pt.width / 2);
    maxX = Math.max(maxX, pt.x + pt.width / 2);
    minY = Math.min(minY, pt.y - pt.height / 2);
    maxY = Math.max(maxY, pt.y + pt.height / 2);
  }
  if (validCount === 0) return { zoom: 1, panX: 0, panY: 0 };
  const safePadding = Number.isFinite(padding) ? Math.max(0, padding) : 56;
  const boxW = Math.max(220, maxX - minX + safePadding * 2);
  const boxH = Math.max(180, maxY - minY + safePadding * 2);
  const zoom = Math.round(Math.max(0.42, Math.min(1.4, Math.min(viewportWidth / boxW, viewportHeight / boxH))) * 100) / 100;
  const cx = (minX + maxX) / 2;
  const cy = (minY + maxY) / 2;
  return { zoom, panX: -cx * zoom, panY: -cy * zoom };
}

export function computeMindMapStats(
  nodes: NodeItem[],
  habitStacks: HabitStackLink[],
  events: EventRecord[],
  today: string
) {
  const active = nodes.filter((n) => !isArchivedNode(n));
  const archivedCount = nodes.length - active.length;
  const rootCount = active.filter((n) => n.p === '0').length;
  const doneIds = new Set(events.filter((e) => e.d === today && e.c > 0).map((e) => e.n));
  const activeIds = new Set(active.map((n) => n.id));
  const doneTodayCount = [...doneIds].filter((id) => activeIds.has(id)).length;
  const relationshipCount = habitStacks.filter((s) => s.triggerHabitId && s.followUpHabitId).length;
  return {
    rootCount,
    activeNodeCount: active.length,
    archivedCount,
    relationshipCount,
    doneTodayCount,
  };
}
