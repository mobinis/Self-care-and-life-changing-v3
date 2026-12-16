import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Archive,
  ArrowDown,
  ArrowUp,
  BookOpen,
  CalendarClock,
  ChevronDown,
  ChevronRight,
  Compass,
  Focus,
  GitBranch,
  Link2,
  Maximize2,
  Network,
  Plus,
  RotateCcw,
  Search,
  Sparkles,
  Target,
  Trash2,
  TrendingUp,
  X,
  ZoomIn,
  ZoomOut,
} from 'lucide-react';
import {
  DEFAULT_RELATION_LABELS,
  DEFAULT_ROOT_COLORS,
  buildOutlineTree,
  computeConstellationLayout,
  computeFitToView,
  computeMindMapStats,
  getRelationshipsForNode,
  isArchivedNode,
  type MindMapLayoutPoint,
  type MindMapTreeBranch,
  type MindMapViewMode,
} from '../engines/mindMapEngine';
import { todayStr } from '../engines/scienceAndSky';
import { useAppStore } from '../store/AppStore';
import type { GrowthHubId, NodeItem } from '../types';
import { useDialogEscape } from './useDialogA11y';

export const MindMapWorkspace: React.FC<{
  onJumpToSkyCalendar: () => void;
  onNavigateHub?: (hub: GrowthHubId) => void;
}> = ({ onJumpToSkyCalendar, onNavigateHub }) => {
  const {
    state,
    mindMapUndoCount,
    logHabit,
    createMindMapRootPillar,
    addMindMapChildNode,
    updateMindMapNodeDetails,
    moveMindMapNode,
    reorderMindMapSibling,
    createMindMapRelationship,
    removeMindMapRelationship,
    archiveMindMapSubtree,
    deleteMindMapSubtree,
    undoLastMindMapChange,
    promoteNodeToHabit,
    createTimeBlock,
    addLearnedItem,
    addCompoundingMetric,
    showToast,
  } = useAppStore();

  const today = todayStr();
  const [viewMode, setViewMode] = useState<MindMapViewMode>('canvas');
  const [rootFilter, setRootFilter] = useState<string>('all');
  const [focusedBranchId, setFocusedBranchId] = useState<string | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [includeArchived, setIncludeArchived] = useState(false);
  const [selectedNodeId, setSelectedNodeId] = useState<string>('h_deep');
  const [collapsedIds, setCollapsedIds] = useState<Set<string>>(() => new Set());
  const [zoom, setZoom] = useState(0.5);
  const [pan, setPan] = useState({ x: 0, y: 14 });
  const canvasSurfaceRef = useRef<HTMLDivElement | null>(null);
  const dragRef = useRef<{ active: boolean; x: number; y: number; panX: number; panY: number }>({
    active: false,
    x: 0,
    y: 0,
    panX: 0,
    panY: 0,
  });

  // Modals / Inline Sheets
  const [creatingRoot, setCreatingRoot] = useState(false);
  const [rootTitle, setRootTitle] = useState('');
  const [rootEmoji, setRootEmoji] = useState('🌱');
  const [rootColor, setRootColor] = useState<string>(DEFAULT_ROOT_COLORS[0]);
  const [rootWhy, setRootWhy] = useState('');

  const [addingChildToId, setAddingChildToId] = useState<string | null>(null);
  const [childTitle, setChildTitle] = useState('');
  const [childNature, setChildNature] = useState<NodeItem['nature']>('skill');
  const [childEmoji, setChildEmoji] = useState('✨');
  const [childAnchor, setChildAnchor] = useState('');

  const [linkingFromId, setLinkingFromId] = useState<string | null>(null);
  const [linkTargetId, setLinkTargetId] = useState('');
  const [linkLabel, setLinkLabel] = useState<string>(DEFAULT_RELATION_LABELS[0]);

  useDialogEscape(creatingRoot || Boolean(addingChildToId) || Boolean(linkingFromId), () => {
    setCreatingRoot(false);
    setAddingChildToId(null);
    setLinkingFromId(null);
  });

  const activeRoots = useMemo(
    () => state.nodes.filter((n) => n.p === '0' && (includeArchived || !isArchivedNode(n))),
    [state.nodes, includeArchived]
  );

  const stats = useMemo(
    () => computeMindMapStats(state.nodes, state.habitStacks, state.ev, today),
    [state.nodes, state.habitStacks, state.ev, today]
  );

  const layout = useMemo(
    () =>
      computeConstellationLayout(state.nodes, state.habitStacks, {
        viewMode,
        rootPillarId: rootFilter,
        focusedBranchId,
        searchQuery,
        selectedNodeId,
        collapsedBranchIds: collapsedIds,
        includeArchived,
      }),
    [
      state.nodes,
      state.habitStacks,
      viewMode,
      rootFilter,
      focusedBranchId,
      searchQuery,
      selectedNodeId,
      collapsedIds,
      includeArchived,
    ]
  );

  const outlineBranches = useMemo(
    () =>
      buildOutlineTree(state.nodes, {
        searchQuery,
        rootPillarId: rootFilter,
        focusedBranchId,
        includeArchived,
      }),
    [state.nodes, searchQuery, rootFilter, focusedBranchId, includeArchived]
  );

  const selectedNode = useMemo(
    () => state.nodes.find((n) => n.id === selectedNodeId) ?? activeRoots[0] ?? state.nodes[0],
    [state.nodes, selectedNodeId, activeRoots]
  );

  const selectedRelationships = useMemo(
    () =>
      selectedNode
        ? getRelationshipsForNode(selectedNode.id, state.nodes, state.habitStacks, includeArchived)
        : [],
    [selectedNode, state.nodes, state.habitStacks, includeArchived]
  );

  const doneTodaySet = useMemo(
    () => new Set(state.ev.filter((e) => e.d === today && e.c > 0).map((e) => e.n)),
    [state.ev, today]
  );

  const toggleCollapse = (nodeId: string) => {
    setCollapsedIds((prev) => {
      const next = new Set(prev);
      if (next.has(nodeId)) next.delete(nodeId);
      else next.add(nodeId);
      return next;
    });
  };

  const handleFitToView = () => {
    const el = canvasSurfaceRef.current;
    const width = el?.clientWidth || 760;
    const height = Math.max(360, (el?.clientHeight || 500) - 48);
    const fit = computeFitToView(layout.nodes, width, height, 36);
    setZoom(fit.zoom);
    setPan({ x: fit.panX, y: fit.panY + 18 });
  };

  useEffect(() => {
    if (viewMode === 'outline') return;
    const frame = requestAnimationFrame(() => {
      const el = canvasSurfaceRef.current;
      const width = el?.clientWidth || 760;
      const height = Math.max(360, (el?.clientHeight || 500) - 48);
      const fit = computeFitToView(layout.nodes, width, height, 36);
      setZoom(fit.zoom);
      setPan({ x: fit.panX, y: fit.panY + 18 });
    });
    return () => cancelAnimationFrame(frame);
  }, [viewMode, rootFilter, focusedBranchId]);

  const focusedNode = focusedBranchId ? state.nodes.find((n) => n.id === focusedBranchId) : undefined;

  const activeOtherNodes = useMemo(
    () => state.nodes.filter((n) => !isArchivedNode(n) && n.id !== selectedNode?.id),
    [state.nodes, selectedNode?.id]
  );

  const renderEdgePath = (edge: (typeof layout.edges)[number]) => {
    if (edge.kind === 'relationship') {
      const dx = edge.toX - edge.fromX;
      const dy = edge.toY - edge.fromY;
      const arcLift = Math.min(115, Math.max(48, Math.hypot(dx, dy) * 0.25));
      const cx1 = edge.fromX + dx * 0.25;
      const cy1 = Math.min(edge.fromY, edge.toY) - arcLift;
      const cx2 = edge.fromX + dx * 0.75;
      const cy2 = Math.min(edge.fromY, edge.toY) - arcLift;
      return `M ${edge.fromX} ${edge.fromY} C ${cx1} ${cy1}, ${cx2} ${cy2}, ${edge.toX} ${edge.toY}`;
    }

    if (viewMode === 'radial') {
      const midY = (edge.fromY + edge.toY) / 2;
      return `M ${edge.fromX} ${edge.fromY} C ${edge.fromX} ${midY}, ${edge.toX} ${midY}, ${edge.toX} ${edge.toY}`;
    }

    const midX = (edge.fromX + edge.toX) / 2;
    return `M ${edge.fromX} ${edge.fromY} C ${midX} ${edge.fromY}, ${midX} ${edge.toY}, ${edge.toX} ${edge.toY}`;
  };

  const submitNewRoot = () => {
    const res = createMindMapRootPillar(rootTitle, rootEmoji, rootColor, rootWhy);
    if (!res.ok) {
      showToast(res.error ?? 'Could not add pillar');
      return;
    }
    setRootTitle('');
    setRootWhy('');
    setCreatingRoot(false);
  };

  const submitNewChild = () => {
    if (!addingChildToId) return;
    const res = addMindMapChildNode(addingChildToId, childTitle, childNature, childEmoji, {
      ifThenAnchor: childAnchor,
    });
    if (!res.ok) {
      showToast(res.error ?? 'Could not add concept');
      return;
    }
    setChildTitle('');
    setChildAnchor('');
    setAddingChildToId(null);
  };

  const submitRelationship = () => {
    if (!linkingFromId || !linkTargetId) return;
    const res = createMindMapRelationship(linkingFromId, linkTargetId, linkLabel);
    if (!res.ok) {
      showToast(res.error ?? 'Could not connect concepts');
      return;
    }
    setLinkingFromId(null);
    setLinkTargetId('');
  };

  const renderOutlineBranch = (branch: MindMapTreeBranch): React.ReactNode => {
    const n = branch.node;
    const isSel = selectedNode?.id === n.id;
    const isDone = doneTodaySet.has(n.id);
    const isCollapsed = collapsedIds.has(n.id);
    return (
      <div key={n.id} className="space-y-1">
        <div
          className={`flex items-center justify-between gap-2 rounded-[var(--radius-ctrl)] border px-3 py-2 text-xs transition-colors ${
            isSel
              ? 'border-[var(--ember)] bg-[var(--ember-soft)]'
              : 'border-[var(--line)] bg-[var(--surface-sunken)] hover:border-[var(--line-strong)]'
          }`}
          style={{ marginLeft: `${Math.min(branch.depth, 4) * 18}px` }}
        >
          <div className="flex min-w-0 flex-1 items-center gap-2">
            {branch.children.length > 0 ? (
              <button
                type="button"
                onClick={() => toggleCollapse(n.id)}
                aria-label={isCollapsed ? `Expand ${n.n}` : `Collapse ${n.n}`}
                className="flex h-6 w-6 shrink-0 items-center justify-center rounded border border-[var(--line)] bg-[var(--surface)] text-[var(--text-2)]"
              >
                {isCollapsed ? <ChevronRight className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
              </button>
            ) : (
              <span className="inline-block h-1.5 w-6 shrink-0" />
            )}

            <button
              type="button"
              onClick={() => setSelectedNodeId(n.id)}
              className="flex min-w-0 flex-1 items-center gap-2 text-left"
            >
              <span className="text-sm">{n.e}</span>
              <div className="min-w-0">
                <p className="truncate font-semibold text-[var(--text)]">
                  {n.n}
                  {isArchivedNode(n) ? ' (Archived)' : ''}
                </p>
                <p className="truncate text-[11px] text-[var(--text-2)]">
                  {n.nature} · {n.masteryStage ?? 'novice'}
                  {n.ifThenAnchor ? ` · ${n.ifThenAnchor}` : ''}
                </p>
              </div>
            </button>
          </div>

          <div className="flex shrink-0 items-center gap-1.5">
            {isDone && <span className="text-[11px] font-semibold text-[var(--ok)]">Logged today</span>}
            {branch.directChildCount > 0 && (
              <span className="font-mono-num text-[11px] text-[var(--text-3)]">
                {branch.directChildCount} sub
              </span>
            )}
            <button
              type="button"
              onClick={() => {
                setSelectedNodeId(n.id);
                setAddingChildToId(n.id);
              }}
              aria-label={`Add child under ${n.n}`}
              className="flex h-7 w-7 items-center justify-center rounded border border-[var(--line)] bg-[var(--surface)] text-[var(--text-2)] hover:text-[var(--ember-text)]"
            >
              <Plus className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>

        {!isCollapsed && branch.children.map((child) => renderOutlineBranch(child))}
      </div>
    );
  };

  return (
    <div className="space-y-3" data-testid="mindmap-workspace">
      {/* Studio Header & Controls */}
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="font-display text-base font-semibold text-[var(--text)]">
              Concept Architecture Studio
            </h3>
            <p className="font-mono-num text-xs text-[var(--text-2)]">
              {stats.rootCount} pillars · {stats.activeNodeCount} nodes · {stats.relationshipCount} cross-links ·{' '}
              {stats.doneTodayCount} active today
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-1.5">
            {mindMapUndoCount > 0 && (
              <button
                type="button"
                onClick={undoLastMindMapChange}
                className="flex min-h-[36px] items-center gap-1.5 whitespace-nowrap rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 text-xs font-semibold text-[var(--text)]"
              >
                <RotateCcw className="h-3.5 w-3.5" />
                Undo ({mindMapUndoCount})
              </button>
            )}
            <button
              type="button"
              onClick={() => setCreatingRoot(true)}
              className="flex min-h-[36px] items-center gap-1.5 whitespace-nowrap rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
            >
              <Plus className="h-3.5 w-3.5" />
              New Pillar
            </button>
          </div>
        </div>

        {/* View Mode + Search + Archive toggle */}
        <div className="flex flex-col gap-2 md:flex-row md:items-center md:justify-between">
          <div className="grid grid-cols-3 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1 md:w-auto">
            {(
              [
                { id: 'canvas', label: 'Constellation', icon: Compass },
                { id: 'radial', label: 'Hierarchy', icon: Network },
                { id: 'outline', label: 'Outline', icon: GitBranch },
              ] as const
            ).map((m) => {
              const Icon = m.icon;
              return (
                <button
                  key={m.id}
                  type="button"
                  onClick={() => setViewMode(m.id)}
                  className={`flex min-h-[36px] items-center justify-center gap-1.5 whitespace-nowrap rounded-[calc(var(--radius-ctrl)-3px)] px-3 text-xs font-semibold ${
                    viewMode === m.id
                      ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                      : 'text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  <Icon className="h-3.5 w-3.5" />
                  {m.label}
                </button>
              );
            })}
          </div>

          <div className="flex flex-1 items-center gap-2 md:max-w-md">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute left-2.5 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-[var(--text-3)]" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Filter nodes, anchors, notes..."
                aria-label="Search mind map"
                className="min-h-[36px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] pl-8 pr-7 text-xs text-[var(--text)]"
              />
              {searchQuery && (
                <button
                  type="button"
                  onClick={() => setSearchQuery('')}
                  aria-label="Clear search"
                  className="absolute right-2 top-1/2 -translate-y-1/2 text-[var(--text-3)]"
                >
                  <X className="h-3.5 w-3.5" />
                </button>
              )}
            </div>
            <button
              type="button"
              onClick={() => setIncludeArchived((v) => !v)}
              className={`min-h-[36px] whitespace-nowrap rounded-[var(--radius-ctrl)] border px-2.5 text-xs font-semibold ${
                includeArchived
                  ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                  : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
              }`}
            >
              Archived ({stats.archivedCount})
            </button>
          </div>
        </div>

        {/* Pillar Filter Strip & Focused Breadcrumb */}
        <div className="flex flex-wrap items-center gap-1.5">
          <button
            type="button"
            onClick={() => {
              setRootFilter('all');
              setFocusedBranchId(null);
            }}
            className={`min-h-[32px] whitespace-nowrap rounded-[var(--radius-ctrl)] border px-2.5 text-xs font-semibold ${
              rootFilter === 'all' && !focusedBranchId
                ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
            }`}
          >
            All Pillars
          </button>
          {activeRoots.map((root) => (
            <button
              key={root.id}
              type="button"
              onClick={() => {
                setRootFilter(root.id);
                setFocusedBranchId(null);
                setSelectedNodeId(root.id);
              }}
              className={`min-h-[32px] whitespace-nowrap rounded-[var(--radius-ctrl)] border px-2.5 text-xs font-semibold ${
                rootFilter === root.id && !focusedBranchId
                  ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                  : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
              }`}
            >
              {root.e} {root.n}
            </button>
          ))}
          {focusedNode && (
            <button
              type="button"
              onClick={() => setFocusedBranchId(null)}
              className="ml-auto flex min-h-[32px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--ember)] bg-[var(--ember-soft)] px-2.5 text-xs font-semibold text-[var(--ember-text)]"
            >
              <Focus className="h-3.5 w-3.5" />
              Focused: {focusedNode.n} · Exit
            </button>
          )}
        </div>
      </section>

      {/* Main Split Workspace: Canvas/Outline + Docked Inspector */}
      <div className="grid grid-cols-1 gap-3 lg:grid-cols-[minmax(0,1fr)_340px]">
        {/* Left: Spatial Canvas OR Outline */}
        <section className="cairn-card relative flex min-h-[460px] flex-col overflow-hidden !p-0">
          {viewMode === 'outline' ? (
            <div className="max-h-[540px] space-y-2 overflow-y-auto p-3.5">
              {outlineBranches.length === 0 ? (
                <div className="py-12 text-center text-xs text-[var(--text-2)]">
                  No concepts match this filter.
                </div>
              ) : (
                outlineBranches.map((br) => renderOutlineBranch(br))
              )}
            </div>
          ) : (
            <div className="relative flex-1 bg-[var(--surface-sunken)]" style={{ minHeight: '480px' }}>
              {/* Subtle Canvas HUD Controls */}
              <div className="pointer-events-none absolute left-3 right-3 top-3 z-20 flex items-center justify-between gap-2">
                <span className="pointer-events-auto rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)]/95 px-2.5 py-1 font-mono-num text-[11px] text-[var(--text-2)]">
                  {viewMode === 'canvas' ? 'Balanced Split-Spine' : 'Top-Down Hierarchy'} ·{' '}
                  {layout.totalVisibleNodes} visible
                  {layout.isClippedForSafety ? ' (safety cap)' : ''}
                </span>
                <div className="pointer-events-auto flex items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)]/95 p-1">
                  <button
                    type="button"
                    onClick={() => setZoom((z) => Math.max(0.4, Math.round((z - 0.12) * 100) / 100))}
                    aria-label="Zoom out"
                    className="flex h-8 w-8 items-center justify-center rounded text-[var(--text-2)] hover:bg-[var(--surface-sunken)]"
                  >
                    <ZoomOut className="h-3.5 w-3.5" />
                  </button>
                  <span className="min-w-[42px] text-center font-mono-num text-[11px] font-semibold text-[var(--text)]">
                    {Math.round(zoom * 100)}%
                  </span>
                  <button
                    type="button"
                    onClick={() => setZoom((z) => Math.min(1.6, Math.round((z + 0.12) * 100) / 100))}
                    aria-label="Zoom in"
                    className="flex h-8 w-8 items-center justify-center rounded text-[var(--text-2)] hover:bg-[var(--surface-sunken)]"
                  >
                    <ZoomIn className="h-3.5 w-3.5" />
                  </button>
                  <button
                    type="button"
                    onClick={handleFitToView}
                    aria-label="Fit mind map to view"
                    className="flex h-8 items-center gap-1 rounded px-2 text-[11px] font-semibold text-[var(--ember-text)] hover:bg-[var(--surface-sunken)]"
                  >
                    <Maximize2 className="h-3 w-3" /> Fit
                  </button>
                </div>
              </div>

              {/* Pan + Wheel Surface */}
              <div
                ref={canvasSurfaceRef}
                data-testid="mindmap-canvas-surface"
                className="relative h-[480px] w-full cursor-grab overflow-hidden active:cursor-grabbing lg:h-[540px]"
                onWheel={(e) => {
                  e.preventDefault();
                  const delta = e.deltaY < 0 ? 0.08 : -0.08;
                  setZoom((z) => Math.max(0.35, Math.min(1.6, Math.round((z + delta) * 100) / 100)));
                }}
                onPointerDown={(e) => {
                  if ((e.target as HTMLElement).closest('button')) return;
                  dragRef.current = {
                    active: true,
                    x: e.clientX,
                    y: e.clientY,
                    panX: pan.x,
                    panY: pan.y,
                  };
                }}
                onPointerMove={(e) => {
                  if (!dragRef.current.active) return;
                  setPan({
                    x: dragRef.current.panX + (e.clientX - dragRef.current.x),
                    y: dragRef.current.panY + (e.clientY - dragRef.current.y),
                  });
                }}
                onPointerUp={() => {
                  dragRef.current.active = false;
                }}
                onPointerLeave={() => {
                  dragRef.current.active = false;
                }}
              >
                {/* Transformed Origin Container Centered in Canvas */}
                <div
                  className="absolute left-1/2 top-1/2 origin-center"
                  style={{
                    transform: `translate(${pan.x}px, ${pan.y}px) scale(${zoom})`,
                  }}
                >
                  {/* Structural Bezier Splines & Cross-Links */}
                  <svg
                    width={3200}
                    height={2200}
                    viewBox="-1600 -1100 3200 2200"
                    className="pointer-events-none absolute -left-[1600px] -top-[1100px] overflow-visible"
                  >
                    {layout.edges.map((edge) => {
                      const d = renderEdgePath(edge);
                      const isRel = edge.kind === 'relationship';
                      const strokeColor = edge.isHighlighted
                        ? 'var(--ember)'
                        : isRel
                        ? 'var(--ember-text)'
                        : 'var(--line-strong)';
                      const midX = (edge.fromX + edge.toX) / 2;
                      const midY = isRel
                        ? Math.min(edge.fromY, edge.toY) -
                          Math.min(115, Math.max(48, Math.hypot(edge.toX - edge.fromX, edge.toY - edge.fromY) * 0.25)) *
                            0.72
                        : (edge.fromY + edge.toY) / 2;

                      return (
                        <g key={edge.id} opacity={edge.isDimmed ? 0.2 : edge.isHighlighted ? 1 : 0.78}>
                          <path
                            d={d}
                            fill="none"
                            stroke={strokeColor}
                            strokeWidth={edge.isHighlighted ? 2.5 : isRel ? 1.8 : 1.7}
                            strokeDasharray={isRel ? '5 4' : undefined}
                            strokeLinecap="round"
                          />
                          {isRel && edge.label && (
                            <g transform={`translate(${midX}, ${midY})`}>
                              <rect
                                x={-44}
                                y={-10}
                                width={88}
                                height={20}
                                rx={6}
                                fill="var(--surface)"
                                stroke="var(--ember)"
                                strokeWidth={1}
                              />
                              <text
                                textAnchor="middle"
                                dominantBaseline="middle"
                                fontSize="9.5"
                                fontWeight="600"
                                fill="var(--ember-text)"
                              >
                                {edge.label.slice(0, 14)}
                              </text>
                            </g>
                          )}
                        </g>
                      );
                    })}
                  </svg>

                  {/* Node Cards Positioned Over Splines */}
                  {layout.nodes.map((pt: MindMapLayoutPoint) => {
                    const isCenter = pt.kind === 'center';
                    const isSel = !isCenter && selectedNode?.id === pt.id;
                    const doneToday = !isCenter && doneTodaySet.has(pt.id);
                    const node = pt.nodeItem;
                    const masteryPct = node
                      ? node.masteryStage === 'adept'
                        ? 95
                        : node.masteryStage === 'practitioner'
                        ? 65
                        : node.masteryStage === 'novice'
                        ? 28
                        : Math.max(15, Math.min(95, (node.masteryLevel ?? 1) * 18))
                      : 0;

                    return (
                      <div
                        key={pt.id}
                        style={{
                          width: `${pt.width}px`,
                          height: `${pt.height}px`,
                          left: `${pt.x - pt.width / 2}px`,
                          top: `${pt.y - pt.height / 2}px`,
                          opacity: pt.isDimmed ? 0.28 : 1,
                        }}
                        className="absolute"
                      >
                        <button
                          type="button"
                          onClick={() => {
                            if (isCenter) {
                              setRootFilter('all');
                              setFocusedBranchId(null);
                              return;
                            }
                            setSelectedNodeId(pt.id);
                          }}
                          onDoubleClick={() => {
                            if (!isCenter && pt.childCount > 0) toggleCollapse(pt.id);
                          }}
                          className={`group relative flex h-full w-full flex-col justify-between rounded-[12px] border px-3 py-2 text-left transition-all ${
                            isCenter
                              ? 'items-center justify-center border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)] text-center'
                              : isSel
                              ? 'border-[var(--ember)] bg-[var(--surface)] shadow-md ring-2 ring-[var(--ember)]/20'
                              : pt.isMatched
                              ? 'border-[var(--ember)] bg-[var(--ember-soft)]'
                              : 'border-[var(--line-strong)] bg-[var(--surface)] hover:border-[var(--ember)]'
                          }`}
                        >
                          {isCenter ? (
                            <div>
                              <p className="font-display text-sm font-bold">{pt.emoji} {pt.label}</p>
                              <p className="text-[10px] opacity-80">{pt.childCount} active pillars</p>
                            </div>
                          ) : (
                            <>
                              <div className="flex items-start justify-between gap-1.5">
                                <div className="flex min-w-0 items-center gap-1.5">
                                  <span
                                    className="flex h-6 w-6 shrink-0 items-center justify-center rounded-md text-xs"
                                    style={{ backgroundColor: `${pt.colorHex}20`, color: pt.colorHex }}
                                  >
                                    {pt.emoji}
                                  </span>
                                  <span className="line-clamp-2 text-xs font-semibold leading-tight text-[var(--text)]">
                                    {pt.label}
                                  </span>
                                </div>
                                {doneToday && (
                                  <span className="shrink-0 font-mono-num text-[10px] font-bold text-[var(--ok)]">
                                    ✓
                                  </span>
                                )}
                              </div>

                              <div className="space-y-1">
                                <div className="flex items-center justify-between text-[10px] text-[var(--text-3)]">
                                  <span className="capitalize">
                                    {node?.nature ?? pt.kind}
                                    {node?.masteryStage ? ` · ${node.masteryStage}` : ''}
                                  </span>
                                  {pt.childCount > 0 && (
                                    <span className="font-mono-num font-semibold text-[var(--text-2)]">
                                      {pt.isCollapsed ? `+${pt.hiddenDescendantCount}` : `${pt.childCount}`}
                                    </span>
                                  )}
                                </div>
                                <div className="h-1 w-full overflow-hidden rounded-full bg-[var(--surface-sunken)]">
                                  <div
                                    className="h-full rounded-full transition-all"
                                    style={{ width: `${masteryPct}%`, backgroundColor: pt.colorHex }}
                                  />
                                </div>
                              </div>
                            </>
                          )}
                        </button>

                        {/* Branch Collapse / Quick-Add Floating Node Handle */}
                        {!isCenter && pt.childCount > 0 && (
                          <button
                            type="button"
                            onClick={(e) => {
                              e.stopPropagation();
                              toggleCollapse(pt.id);
                            }}
                            aria-label={pt.isCollapsed ? `Expand branch ${pt.label}` : `Collapse branch ${pt.label}`}
                            className="absolute -right-2.5 top-1/2 flex h-5 min-w-[20px] -translate-y-1/2 items-center justify-center rounded-full border border-[var(--line-strong)] bg-[var(--surface)] px-1 font-mono-num text-[10px] font-bold text-[var(--text-2)] shadow-sm hover:border-[var(--ember)] hover:text-[var(--ember-text)]"
                          >
                            {pt.isCollapsed ? `+${pt.hiddenDescendantCount}` : '−'}
                          </button>
                        )}
                      </div>
                    );
                  })}
                </div>
              </div>
            </div>
          )}
        </section>

        {/* Right: Docked Node Inspector & Ecosystem Promotion */}
        <aside className="cairn-card flex flex-col gap-3">
          {selectedNode ? (
            <>
              <div className="flex items-start justify-between gap-2 border-b border-[var(--line)] pb-2.5">
                <div className="min-w-0">
                  <p className="text-[11px] font-semibold uppercase tracking-wide text-[var(--ember-text)]">
                    {selectedNode.nature} · {selectedNode.masteryStage ?? 'novice'}
                    {isArchivedNode(selectedNode) ? ' · archived' : ''}
                  </p>
                  <h4 className="font-display truncate text-base font-bold text-[var(--text)]">
                    {selectedNode.e} {selectedNode.n}
                  </h4>
                </div>
                <button
                  type="button"
                  onClick={() =>
                    setFocusedBranchId(focusedBranchId === selectedNode.id ? null : selectedNode.id)
                  }
                  aria-label="Focus subtree"
                  className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-[var(--radius-ctrl)] border ${
                    focusedBranchId === selectedNode.id
                      ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                      : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                  }`}
                >
                  <Focus className="h-3.5 w-3.5" />
                </button>
              </div>

              {/* 1-Tap Practice & Life Ecosystem Promotions */}
              <div className="space-y-1.5">
                <p className="text-[11px] font-semibold text-[var(--text-2)]">Ecosystem Actions</p>
                <div className="grid grid-cols-2 gap-1.5">
                  <button
                    type="button"
                    onClick={() => logHabit(selectedNode.id)}
                    className="flex min-h-[36px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-2 text-xs font-semibold text-[var(--on-primary)]"
                  >
                    <Sparkles className="h-3.5 w-3.5" />
                    Log +15 XP
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      createTimeBlock({
                        title: `Practice: ${selectedNode.n}`,
                        date: today,
                        durationMinutes: 30,
                        category: selectedNode.p === 'body' ? 'health' : 'learning',
                        energy: 'steady',
                        inTimeline: true,
                        linkedEntityType: 'node',
                        linkedEntityId: selectedNode.id,
                      });
                      onJumpToSkyCalendar();
                    }}
                    className="flex min-h-[36px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2 text-xs font-semibold"
                  >
                    <CalendarClock className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                    Schedule
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      addLearnedItem(
                        selectedNode.n,
                        selectedNode.whyLearn || selectedNode.ifThenAnchor || `Core model for ${selectedNode.n}`,
                        `Explain how "${selectedNode.n}" works in practice`,
                        selectedNode.whyLearn || `Practiced under cue: ${selectedNode.ifThenAnchor || 'daily check-in'}`,
                        selectedNode.p === '0' ? selectedNode.id : selectedNode.p
                      );
                      onNavigateHub?.('recall');
                    }}
                    className="flex min-h-[36px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs font-semibold"
                  >
                    <BookOpen className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                    To Recall
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      addCompoundingMetric(selectedNode.n, 'sessions', 30, selectedNode.id);
                      onNavigateHub?.('compounding');
                    }}
                    className="flex min-h-[36px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs font-semibold"
                  >
                    <TrendingUp className="h-3.5 w-3.5 text-[var(--ember-text)]" />
                    Compound
                  </button>
                </div>
                {selectedNode.nature === 'skill' && (
                  <button
                    type="button"
                    onClick={() => promoteNodeToHabit(selectedNode.id)}
                    className="flex min-h-[36px] w-full items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                  >
                    <Target className="h-3.5 w-3.5" />
                    Promote to Daily Practice
                  </button>
                )}
              </div>

              {/* Editable Concept Metadata */}
              <div className="space-y-2 border-t border-[var(--line)] pt-2.5 text-xs">
                <label className="block space-y-1">
                  <span className="text-[11px] font-semibold text-[var(--text-2)]">Title</span>
                  <input
                    type="text"
                    value={selectedNode.n}
                    onChange={(e) => updateMindMapNodeDetails(selectedNode.id, { n: e.target.value })}
                    className="min-h-[34px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                  />
                </label>

                <div className="grid grid-cols-2 gap-2">
                  <label className="space-y-1">
                    <span className="text-[11px] font-semibold text-[var(--text-2)]">Nature</span>
                    <select
                      value={selectedNode.nature}
                      onChange={(e) =>
                        updateMindMapNodeDetails(selectedNode.id, {
                          nature: e.target.value as NodeItem['nature'],
                        })
                      }
                      className="min-h-[34px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
                    >
                      <option value="pillar">Pillar</option>
                      <option value="habit">Habit</option>
                      <option value="skill">Skill</option>
                      <option value="technique">Technique</option>
                      <option value="concept">Concept</option>
                      <option value="course">Course</option>
                    </select>
                  </label>
                  <label className="space-y-1">
                    <span className="text-[11px] font-semibold text-[var(--text-2)]">Stage</span>
                    <select
                      value={selectedNode.masteryStage ?? 'novice'}
                      onChange={(e) =>
                        updateMindMapNodeDetails(selectedNode.id, {
                          masteryStage: e.target.value as NodeItem['masteryStage'],
                        })
                      }
                      className="min-h-[34px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
                    >
                      <option value="novice">Novice</option>
                      <option value="practitioner">Practitioner</option>
                      <option value="adept">Adept</option>
                    </select>
                  </label>
                </div>

                <label className="block space-y-1">
                  <span className="text-[11px] font-semibold text-[var(--text-2)]">If-Then Execution Cue</span>
                  <input
                    type="text"
                    value={selectedNode.ifThenAnchor ?? ''}
                    onChange={(e) => updateMindMapNodeDetails(selectedNode.id, { ifThenAnchor: e.target.value })}
                    placeholder="After I..., I will..."
                    className="min-h-[34px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                  />
                </label>

                <label className="block space-y-1">
                  <span className="text-[11px] font-semibold text-[var(--text-2)]">Why & Transfer Value</span>
                  <textarea
                    rows={2}
                    value={selectedNode.whyLearn ?? ''}
                    onChange={(e) => updateMindMapNodeDetails(selectedNode.id, { whyLearn: e.target.value })}
                    placeholder="Why this concept matters..."
                    className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2 text-xs"
                  />
                </label>
              </div>

              {/* Integrative Cross-Links Manager */}
              <div className="space-y-2 border-t border-[var(--line)] pt-2.5">
                <div className="flex items-center justify-between">
                  <span className="text-[11px] font-semibold text-[var(--text-2)]">
                    Cross-Links ({selectedRelationships.length})
                  </span>
                  <button
                    type="button"
                    onClick={() => {
                      setLinkingFromId(selectedNode.id);
                      setLinkTargetId(activeOtherNodes[0]?.id ?? '');
                    }}
                    className="flex items-center gap-1 text-[11px] font-semibold text-[var(--ember-text)]"
                  >
                    <Link2 className="h-3 w-3" /> + Connect
                  </button>
                </div>
                {selectedRelationships.length === 0 ? (
                  <p className="text-[11px] text-[var(--text-3)]">
                    Connect related habits or skills across pillars.
                  </p>
                ) : (
                  <div className="space-y-1">
                    {selectedRelationships.map((rel) => {
                      const peer = rel.direction === 'outgoing' ? rel.targetNode : rel.sourceNode;
                      return (
                        <div
                          key={rel.link.id}
                          className="cairn-sunken flex items-center justify-between gap-2 px-2.5 py-1.5 text-[11px]"
                        >
                          <button
                            type="button"
                            onClick={() => peer && setSelectedNodeId(peer.id)}
                            className="min-w-0 flex-1 truncate text-left"
                          >
                            <span className="font-semibold text-[var(--ember-text)]">{rel.relationLabel}</span>{' '}
                            {rel.direction === 'outgoing' ? '→' : '←'}{' '}
                            <span className="text-[var(--text)]">{peer?.e} {peer?.n}</span>
                          </button>
                          <button
                            type="button"
                            onClick={() => removeMindMapRelationship(rel.link.id)}
                            aria-label={`Remove link ${rel.relationLabel}`}
                            className="text-[var(--text-3)] hover:text-[var(--danger)]"
                          >
                            <X className="h-3 w-3" />
                          </button>
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>

              {/* Hierarchy & Structure Controls */}
              <div className="space-y-2 border-t border-[var(--line)] pt-2.5">
                <div className="grid grid-cols-2 gap-1.5">
                  <button
                    type="button"
                    onClick={() => setAddingChildToId(selectedNode.id)}
                    className="flex min-h-[34px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-xs font-semibold"
                  >
                    <Plus className="h-3.5 w-3.5" /> Add Child
                  </button>
                  <div className="grid grid-cols-2 gap-1">
                    <button
                      type="button"
                      onClick={() => reorderMindMapSibling(selectedNode.id, 'up')}
                      aria-label="Move node earlier"
                      className="flex min-h-[34px] items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]"
                    >
                      <ArrowUp className="h-3.5 w-3.5" />
                    </button>
                    <button
                      type="button"
                      onClick={() => reorderMindMapSibling(selectedNode.id, 'down')}
                      aria-label="Move node later"
                      className="flex min-h-[34px] items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]"
                    >
                      <ArrowDown className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </div>

                {selectedNode.p !== '0' && (
                  <label className="block space-y-1 text-xs">
                    <span className="text-[11px] font-semibold text-[var(--text-2)]">Parent Branch</span>
                    <select
                      value={selectedNode.p}
                      onChange={(e) => {
                        const res = moveMindMapNode(selectedNode.id, e.target.value);
                        if (!res.ok) showToast(res.error ?? 'Could not move node');
                      }}
                      className="min-h-[34px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
                    >
                      {activeOtherNodes.map((n) => (
                        <option key={n.id} value={n.id}>
                          {n.e} {n.n}
                        </option>
                      ))}
                    </select>
                  </label>
                )}

                <div className="grid grid-cols-2 gap-1.5">
                  <button
                    type="button"
                    onClick={() => archiveMindMapSubtree(selectedNode.id, !isArchivedNode(selectedNode))}
                    className="flex min-h-[34px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-xs font-semibold text-[var(--text-2)]"
                  >
                    <Archive className="h-3.5 w-3.5" />
                    {isArchivedNode(selectedNode) ? 'Restore' : 'Archive'}
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      deleteMindMapSubtree(selectedNode.id);
                      if (activeRoots[0] && activeRoots[0].id !== selectedNode.id) {
                        setSelectedNodeId(activeRoots[0].id);
                      }
                    }}
                    className="flex min-h-[34px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--danger)]/40 bg-[var(--danger-soft)] text-xs font-semibold text-[var(--danger)]"
                  >
                    <Trash2 className="h-3.5 w-3.5" /> Delete
                  </button>
                </div>
              </div>
            </>
          ) : (
            <p className="text-xs text-[var(--text-2)]">Select any node to inspect or link.</p>
          )}
        </aside>
      </div>

      {/* Modal: Create Root Pillar */}
      {creatingRoot && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="New Root Pillar"
          onClick={(e) => {
            if (e.target === e.currentTarget) setCreatingRoot(false);
          }}
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4"
        >
          <div className="cairn-card w-full max-w-[400px] space-y-3 bg-[var(--surface-raised)]">
            <div className="flex items-center justify-between">
              <h4 className="font-display text-base font-bold">New Root Pillar</h4>
              <button
                type="button"
                onClick={() => setCreatingRoot(false)}
                aria-label="Close new pillar dialog"
                className="flex h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)]"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="grid grid-cols-4 gap-2">
              <input
                type="text"
                value={rootEmoji}
                onChange={(e) => setRootEmoji(e.target.value)}
                aria-label="Pillar icon"
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-center text-sm"
              />
              <input
                type="text"
                value={rootTitle}
                onChange={(e) => setRootTitle(e.target.value)}
                placeholder="Pillar title..."
                className="col-span-3 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs"
              />
            </div>
            <div className="flex items-center gap-2">
              {DEFAULT_ROOT_COLORS.map((hex) => (
                <button
                  key={hex}
                  type="button"
                  onClick={() => setRootColor(hex)}
                  aria-label={`Select color ${hex}`}
                  className={`h-7 w-7 rounded-full border-2 ${
                    rootColor === hex ? 'border-[var(--text)] scale-110' : 'border-transparent'
                  }`}
                  style={{ backgroundColor: hex }}
                />
              ))}
            </div>
            <input
              type="text"
              value={rootWhy}
              onChange={(e) => setRootWhy(e.target.value)}
              placeholder="Core purpose..."
              className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs"
            />
            <button
              type="button"
              onClick={submitNewRoot}
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
            >
              Create Pillar
            </button>
          </div>
        </div>
      )}

      {/* Modal: Add Child Concept */}
      {addingChildToId && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Add Child Node"
          onClick={(e) => {
            if (e.target === e.currentTarget) setAddingChildToId(null);
          }}
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4"
        >
          <div className="cairn-card w-full max-w-[400px] space-y-3 bg-[var(--surface-raised)]">
            <div className="flex items-center justify-between">
              <h4 className="font-display text-base font-bold">Add Child Node</h4>
              <button
                type="button"
                onClick={() => setAddingChildToId(null)}
                aria-label="Close add child dialog"
                className="flex h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)]"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="grid grid-cols-4 gap-2">
              <input
                type="text"
                value={childEmoji}
                onChange={(e) => setChildEmoji(e.target.value)}
                aria-label="Node icon"
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-center text-sm"
              />
              <input
                type="text"
                value={childTitle}
                onChange={(e) => setChildTitle(e.target.value)}
                placeholder="Concept or habit name..."
                className="col-span-3 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs"
              />
            </div>
            <select
              value={childNature}
              onChange={(e) => setChildNature(e.target.value as NodeItem['nature'])}
              className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            >
              <option value="skill">Skill</option>
              <option value="habit">Daily Practice</option>
              <option value="technique">Technique</option>
              <option value="concept">Concept</option>
              <option value="course">Course</option>
            </select>
            <input
              type="text"
              value={childAnchor}
              onChange={(e) => setChildAnchor(e.target.value)}
              placeholder="Optional If-Then anchor cue..."
              className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs"
            />
            <button
              type="button"
              onClick={submitNewChild}
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
            >
              Add to Map
            </button>
          </div>
        </div>
      )}

      {/* Modal: Create Novak Cross-Link */}
      {linkingFromId && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Connect Cross-Link"
          onClick={(e) => {
            if (e.target === e.currentTarget) setLinkingFromId(null);
          }}
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4"
        >
          <div className="cairn-card w-full max-w-[400px] space-y-3 bg-[var(--surface-raised)]">
            <div className="flex items-center justify-between">
              <h4 className="font-display text-base font-bold">Connect Cross-Link</h4>
              <button
                type="button"
                onClick={() => setLinkingFromId(null)}
                aria-label="Close cross-link dialog"
                className="flex h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)]"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            <label className="block space-y-1 text-xs">
              <span className="font-semibold text-[var(--text-2)]">Relationship Phrase</span>
              <select
                value={linkLabel}
                onChange={(e) => setLinkLabel(e.target.value)}
                className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              >
                {DEFAULT_RELATION_LABELS.map((lbl) => (
                  <option key={lbl} value={lbl}>
                    {lbl}
                  </option>
                ))}
              </select>
            </label>
            <label className="block space-y-1 text-xs">
              <span className="font-semibold text-[var(--text-2)]">Target Concept</span>
              <select
                value={linkTargetId}
                onChange={(e) => setLinkTargetId(e.target.value)}
                className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              >
                {activeOtherNodes.map((n) => (
                  <option key={n.id} value={n.id}>
                    {n.e} {n.n}
                  </option>
                ))}
              </select>
            </label>
            <button
              type="button"
              onClick={submitRelationship}
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
            >
              Create Link
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
