import React, { useState, useMemo, useRef, useEffect, useCallback } from 'react';
import { useApp } from '../../context/AppContext';
import { NodeItem } from '../../types';
import {
  ZoomIn,
  ZoomOut,
  RotateCcw,
  Sparkles,
  Clock,
  Heart,
  Plus,
  Sliders,
  X,
  Edit3,
  Check,
  ChevronRight,
  ChevronDown,
  Maximize2,
  Minimize2,
  Anchor,
  Layers,
  Compass,
  Zap,
  ListTree,
  Search,
  Undo2,
  Redo2,
  ArrowUp,
  ArrowDown,
  Trash2,
  Crosshair,
  Focus,
  Link2,
  FileText,
  ScanSearch,
  AlertTriangle
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import {
  buildMindMapTree,
  MindMapTreeNode,
  createRootPillarNode,
  addChildMindMapNode,
  renameMindMapNode,
  updateMindMapNodeFields,
  deleteNodeSubtree,
  reorderSiblingNode,
  countNodeDescendants,
  resolveMindMapLinkedEntity,
  computeMindMapLayout,
  computeFitToViewTransform,
  computeCenterOnNodeTransform,
} from '../../utils/betaViewModels';
import { EntityIcon } from '../common/EntityIcon';
import { CustomMediaPicker } from '../common/CustomMediaPicker';
import {
  VirtualizedOrbitalCanvas,
  FlatMindMapNode,
  FlatConnection
} from './VirtualizedOrbitalCanvas';

const ROOT_COLORS = ['#3D7D62', '#3B82F6', '#E5A93C', '#8B5CF6', '#14B8A6', '#D95D39'];

export const GlobalMindMapTree: React.FC<{
  onOpenAddSkill?: (parentId: string) => void;
}> = ({ onOpenAddSkill }) => {
  const { state, setState, setActiveTab, showToast, toggleHabit } = useApp();
  const todayStr = DateUtils.todayStr();
  const reducedMotion = Boolean(state.themePersonalization?.reducedMotion);

  // Outline is default per Beta Redesign spec (§6.1)
  const [viewMode, setViewMode] = useState<'outline' | 'canvas' | 'radial' | 'tree'>('outline');
  const [outlineSearchQuery, setOutlineSearchQuery] = useState('');
  const [collapsedNodeIds, setCollapsedNodeIds] = useState<Set<string>>(
    () => new Set(state.nodes.filter(n => n.collapsed).map(n => n.id))
  );
  const [selectedPillarFilter, setSelectedPillarFilter] = useState<string>('all');
  const [focusedBranchId, setFocusedBranchId] = useState<string | null>(null);
  const [selectedNodeId, setSelectedNodeId] = useState<string | null>(null);

  // Structural Undo / Redo Stacks (Phase 3 §6.3)
  const [undoStack, setUndoStack] = useState<NodeItem[][]>([]);
  const [redoStack, setRedoStack] = useState<NodeItem[][]>([]);

  // Inline Create Root state
  const [isCreatingRoot, setIsCreatingRoot] = useState(false);
  const [newRootName, setNewRootName] = useState('');
  const [newRootEmoji, setNewRootEmoji] = useState('🌿');
  const [newRootColor, setNewRootColor] = useState('#3D7D62');

  // Inline Add Child & Inline Rename & Safe Delete confirmation state
  const [addingChildParentId, setAddingChildParentId] = useState<string | null>(null);
  const [newChildName, setNewChildName] = useState('');
  const [newChildEmoji, setNewChildEmoji] = useState('🌱');
  const [newChildNature, setNewChildNature] = useState<NodeItem['nature']>('skill');

  const [renamingNodeId, setRenamingNodeId] = useState<string | null>(null);
  const [renameDraft, setRenameDraft] = useState('');
  const [confirmDeleteNodeId, setConfirmDeleteNodeId] = useState<string | null>(null);

  // Viewport Pan / Zoom / Fullscreen
  const [zoomLevel, setZoomLevel] = useState<number>(1);
  const [panOffset, setPanOffset] = useState<{ x: number; y: number }>({ x: 0, y: 0 });
  const [isDragging, setIsDragging] = useState<boolean>(false);
  const [isFullscreen, setIsFullscreen] = useState<boolean>(false);

  // High-performance RAF drag references
  const isDraggingRef = useRef<boolean>(false);
  const dragStartRef = useRef<{ x: number; y: number }>({ x: 0, y: 0 });
  const panOffsetRef = useRef<{ x: number; y: number }>({ x: 0, y: 0 });
  const rafIdRef = useRef<number | null>(null);
  const transformGroupRef = useRef<SVGGElement>(null);
  const svgContainerRef = useRef<HTMLDivElement>(null);

  // Node Details / Metadata & Entity Link Drawer
  const [isDetailsModalOpen, setIsDetailsModalOpen] = useState(false);
  const [editingNode, setEditingNode] = useState<NodeItem | null>(null);
  const [detailsName, setDetailsName] = useState('');
  const [whyLearnText, setWhyLearnText] = useState('');
  const [lifeBenefitsText, setLifeBenefitsText] = useState('');
  const [noteText, setNoteText] = useState('');
  const [deadlineText, setDeadlineText] = useState('');
  const [customEmoji, setCustomEmoji] = useState('🌱');
  const [sliderLevel, setSliderLevel] = useState<number>(5);
  const [anchorTriggerText, setAnchorTriggerText] = useState('');
  const [linkedEntityType, setLinkedEntityType] = useState<'' | NonNullable<NodeItem['linkedEntityType']>>('');
  const [linkedEntityId, setLinkedEntityId] = useState<string>('');

  const applyStructuralChange = useCallback(
    (nextNodes: NodeItem[], toastMsg?: string) => {
      setUndoStack(prev => [...prev.slice(-24), state.nodes]);
      setRedoStack([]);
      setState(prev => ({
        ...prev,
        nodes: nextNodes,
      }));
      if (toastMsg) showToast(toastMsg);
    },
    [setState, showToast, state.nodes]
  );

  const handleUndo = useCallback(() => {
    if (undoStack.length === 0) return;
    const previous = undoStack[undoStack.length - 1];
    setUndoStack(prev => prev.slice(0, -1));
    setRedoStack(prev => [...prev.slice(-24), state.nodes]);
    setState(prev => ({ ...prev, nodes: previous }));
    soundManager.playChime('click');
    showToast('Undid last mind map change');
  }, [setState, showToast, state.nodes, undoStack]);

  const handleRedo = useCallback(() => {
    if (redoStack.length === 0) return;
    const next = redoStack[redoStack.length - 1];
    setRedoStack(prev => prev.slice(0, -1));
    setUndoStack(prev => [...prev.slice(-24), state.nodes]);
    setState(prev => ({ ...prev, nodes: next }));
    soundManager.playChime('click');
    showToast('Redid mind map change');
  }, [redoStack, setState, showToast, state.nodes]);

  // Keyboard shortcuts for Undo/Redo (Ctrl/Cmd+Z, Ctrl/Cmd+Shift+Z)
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      const tag = document.activeElement?.tagName?.toLowerCase();
      if (tag === 'input' || tag === 'textarea' || tag === 'select') return;
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'z') {
        e.preventDefault();
        if (e.shiftKey) handleRedo();
        else handleUndo();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [handleUndo, handleRedo]);

  const rootPillars = useMemo(() => {
    return state.nodes
      .filter(n => n.p === '0' && !n.isArchived)
      .sort((a, b) => {
        if (a.id === 'unassigned') return 1;
        if (b.id === 'unassigned') return -1;
        const diff = (a.order ?? 0) - (b.order ?? 0);
        return diff !== 0 ? diff : a.n.localeCompare(b.n);
      });
  }, [state.nodes]);

  const focusedBranchNode = useMemo(() => {
    if (!focusedBranchId) return null;
    return state.nodes.find(n => n.id === focusedBranchId && !n.isArchived) || null;
  }, [focusedBranchId, state.nodes]);

  const calculateDaysRemaining = (deadlineStr?: string) => {
    if (!deadlineStr) return null;
    const deadline = new Date(deadlineStr).getTime();
    const now = new Date().setHours(0, 0, 0, 0);
    return Math.ceil((deadline - now) / (1000 * 60 * 60 * 24));
  };

  // Structural actions
  const handleCreateRoot = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newRootName.trim()) return;
    const { nodes: nextNodes, created } = createRootPillarNode(state.nodes, {
      name: newRootName,
      emoji: newRootEmoji,
      color: newRootColor,
    });
    applyStructuralChange(nextNodes, `Created root pillar "${created.n}"`);
    soundManager.playChime('success');
    setNewRootName('');
    setNewRootEmoji('🌿');
    setIsCreatingRoot(false);
    setSelectedNodeId(created.id);
  };

  const handleSaveInlineChild = (parentId: string) => {
    if (!newChildName.trim()) return;
    const { nodes: nextNodes, created } = addChildMindMapNode(state.nodes, parentId, {
      name: newChildName,
      emoji: newChildEmoji,
      nature: newChildNature,
    });
    applyStructuralChange(nextNodes, `Added "${created.n}"`);
    soundManager.playChime('success');
    setCollapsedNodeIds(prev => {
      const next = new Set(prev);
      next.delete(parentId);
      return next;
    });
    setAddingChildParentId(null);
    setNewChildName('');
    setSelectedNodeId(created.id);
  };

  const handleSaveRename = (nodeId: string) => {
    if (!renameDraft.trim()) {
      setRenamingNodeId(null);
      return;
    }
    const nextNodes = renameMindMapNode(state.nodes, nodeId, renameDraft);
    applyStructuralChange(nextNodes, 'Renamed node');
    soundManager.playChime('click');
    setRenamingNodeId(null);
  };

  const handleReorderSibling = (nodeId: string, direction: 'up' | 'down') => {
    const nextNodes = reorderSiblingNode(state.nodes, nodeId, direction);
    if (nextNodes !== state.nodes) {
      applyStructuralChange(nextNodes);
      soundManager.playChime('click');
    }
  };

  const handleConfirmDeleteSubtree = (nodeId: string) => {
    const target = state.nodes.find(n => n.id === nodeId);
    const { nextNodes, deletedIds, deletedCount } = deleteNodeSubtree(state.nodes, nodeId);
    if (deletedCount === 0) return;

    applyStructuralChange(
      nextNodes,
      `Removed "${target?.n || 'node'}"${deletedCount > 1 ? ` and ${deletedCount - 1} nested node(s)` : ''}`
    );
    const deletedSet = new Set(deletedIds);
    if (selectedNodeId && deletedSet.has(selectedNodeId)) setSelectedNodeId(null);
    if (focusedBranchId && deletedSet.has(focusedBranchId)) setFocusedBranchId(null);
    setConfirmDeleteNodeId(null);
    soundManager.playChime('click');
  };

  const handleSliderChange = (nodeId: string, newLevel: number) => {
    const nextNodes = updateMindMapNodeFields(state.nodes, nodeId, {
      masteryLevel: Math.max(0, Math.min(10, newLevel)),
    });
    setState(prev => ({ ...prev, nodes: nextNodes }));
    soundManager.playChime('click');
  };

  const handleOpenDetailsModal = (node: NodeItem) => {
    setEditingNode(node);
    setDetailsName(node.n || '');
    setWhyLearnText(node.whyLearn || '');
    setLifeBenefitsText(node.lifeBenefits || '');
    setNoteText(node.note || '');
    setDeadlineText(node.targetDeadline || '');
    setCustomEmoji(node.e || '🌱');
    setSliderLevel(node.masteryLevel ?? 5);
    setAnchorTriggerText(node.ifThenAnchor || '');
    setLinkedEntityType(node.linkedEntityType || '');
    setLinkedEntityId(node.linkedEntityId || '');
    setIsDetailsModalOpen(true);
  };

  const handleSaveDetails = () => {
    if (!editingNode) return;
    const nextNodes = updateMindMapNodeFields(state.nodes, editingNode.id, {
      n: detailsName.trim() || editingNode.n,
      e: customEmoji || '🌱',
      note: noteText.trim() || undefined,
      whyLearn: whyLearnText.trim() || undefined,
      lifeBenefits: lifeBenefitsText.trim() || undefined,
      targetDeadline: deadlineText.trim() || undefined,
      masteryLevel: sliderLevel,
      ifThenAnchor: anchorTriggerText.trim() || null,
      linkedEntityType: linkedEntityType || undefined,
      linkedEntityId: linkedEntityType && linkedEntityId ? linkedEntityId : undefined,
    });
    applyStructuralChange(nextNodes, `Updated "${detailsName.trim() || editingNode.n}"`);
    soundManager.playChime('success');
    setIsDetailsModalOpen(false);
  };

  const handleNavigateLinkedEntity = (type: NonNullable<NodeItem['linkedEntityType']>) => {
    soundManager.playChime('click');
    if (type === 'system') setActiveTab('systems');
    else if (type === 'recall') setActiveTab('learn');
    else if (type === 'practice' || type === 'goal') setActiveTab('skills');
  };

  // Sync panOffsetRef
  useEffect(() => {
    panOffsetRef.current = panOffset;
  }, [panOffset]);

  // Cleanup RAF on unmount
  useEffect(() => {
    return () => {
      if (rafIdRef.current !== null) {
        cancelAnimationFrame(rafIdRef.current);
      }
    };
  }, []);

  // SVG Pan interaction handlers
  const handlePointerDown = (e: React.PointerEvent<SVGSVGElement>) => {
    if ((e.target as HTMLElement).closest('.interactive-node')) return;
    try {
      (e.currentTarget as Element).setPointerCapture?.(e.pointerId);
    } catch {
      // fallback
    }
    isDraggingRef.current = true;
    dragStartRef.current = { x: e.clientX - panOffsetRef.current.x, y: e.clientY - panOffsetRef.current.y };
    setIsDragging(true);
  };

  const handlePointerMove = (e: React.PointerEvent<SVGSVGElement>) => {
    if (!isDraggingRef.current) return;
    const nextX = e.clientX - dragStartRef.current.x;
    const nextY = e.clientY - dragStartRef.current.y;
    panOffsetRef.current = { x: nextX, y: nextY };

    if (rafIdRef.current === null) {
      rafIdRef.current = requestAnimationFrame(() => {
        if (transformGroupRef.current) {
          transformGroupRef.current.setAttribute(
            'transform',
            `translate(${panOffsetRef.current.x}, ${panOffsetRef.current.y}) scale(${zoomLevel})`
          );
        }
        rafIdRef.current = null;
      });
    }
  };

  const handlePointerUp = (e: React.PointerEvent<SVGSVGElement>) => {
    if (!isDraggingRef.current) return;
    try {
      (e.currentTarget as Element).releasePointerCapture?.(e.pointerId);
    } catch {
      // fallback
    }
    isDraggingRef.current = false;
    setIsDragging(false);
    if (rafIdRef.current !== null) {
      cancelAnimationFrame(rafIdRef.current);
      rafIdRef.current = null;
    }
    setPanOffset({ ...panOffsetRef.current });
  };

  // Multi-level radial/tree auto-layout (Phase 3)
  const radialLayout = useMemo(() => {
    return computeMindMapLayout(state.nodes, {
      rootPillarId: selectedPillarFilter,
      focusedBranchId,
      searchQuery: outlineSearchQuery,
    });
  }, [state.nodes, selectedPillarFilter, focusedBranchId, outlineSearchQuery]);

  const selectedNode = useMemo(() => {
    if (!selectedNodeId) return null;
    return state.nodes.find(n => n.id === selectedNodeId && !n.isArchived) || null;
  }, [selectedNodeId, state.nodes]);

  const selectedNodeDaysRemaining = useMemo(() => {
    if (!selectedNode?.targetDeadline) return null;
    return calculateDaysRemaining(selectedNode.targetDeadline);
  }, [selectedNode]);

  // Zoom / Fit / Center helpers
  const handleZoom = (delta: number) => {
    setZoomLevel(prev => Math.max(0.4, Math.min(2.2, Number((prev + delta).toFixed(2)))));
    soundManager.playChime('click');
  };

  const handleResetView = () => {
    setZoomLevel(1);
    setPanOffset({ x: 0, y: 0 });
    soundManager.playChime('click');
  };

  const handleFitToView = () => {
    const vw = svgContainerRef.current?.clientWidth || 960;
    const vh = svgContainerRef.current?.clientHeight || 480;
    const fit = computeFitToViewTransform(radialLayout.nodes, vw, vh, 90);
    setZoomLevel(fit.zoomLevel);
    setPanOffset(fit.panOffset);
    soundManager.playChime('click');
  };

  const latestRadialNodesRef = useRef(radialLayout.nodes);
  latestRadialNodesRef.current = radialLayout.nodes;

  // Keep canvas/radial framed whenever switching into visual mode or focusing a branch
  useEffect(() => {
    if (viewMode !== 'canvas' && viewMode !== 'radial') return;
    const raf = requestAnimationFrame(() => {
      const vw = svgContainerRef.current?.clientWidth || 960;
      const vh = svgContainerRef.current?.clientHeight || 480;
      const fit = computeFitToViewTransform(latestRadialNodesRef.current, vw, vh, 90);
      setZoomLevel(fit.zoomLevel);
      setPanOffset(fit.panOffset);
    });
    return () => cancelAnimationFrame(raf);
  }, [viewMode, focusedBranchId, selectedPillarFilter]);

  const handleCenterOnSelection = () => {
    if (!selectedNodeId) return;
    const hit = radialLayout.nodes.find(n => n.id === selectedNodeId);
    if (!hit) return;
    const next = computeCenterOnNodeTransform(hit, zoomLevel, 0.9);
    setZoomLevel(next.zoomLevel);
    setPanOffset(next.panOffset);
    soundManager.playChime('click');
  };

  const handleMapKeyDown = (e: React.KeyboardEvent<HTMLDivElement>) => {
    const panStep = 40;
    if (e.key === 'ArrowLeft') {
      e.preventDefault();
      setPanOffset(p => ({ ...p, x: p.x + panStep }));
    } else if (e.key === 'ArrowRight') {
      e.preventDefault();
      setPanOffset(p => ({ ...p, x: p.x - panStep }));
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      setPanOffset(p => ({ ...p, y: p.y + panStep }));
    } else if (e.key === 'ArrowDown') {
      e.preventDefault();
      setPanOffset(p => ({ ...p, y: p.y - panStep }));
    } else if (e.key === '+' || e.key === '=') {
      e.preventDefault();
      handleZoom(0.15);
    } else if (e.key === '-' || e.key === '_') {
      e.preventDefault();
      handleZoom(-0.15);
    } else if (e.key === '0') {
      e.preventDefault();
      handleResetView();
    }
  };

  // Flat structures for Canvas mode (O(1) coordinate & ID map lookups)
  const { flatNodes, flatConnections } = useMemo<{
    flatNodes: FlatMindMapNode[];
    flatConnections: FlatConnection[];
  }>(() => {
    const coordIndexMap = new Map<string, number>();
    radialLayout.nodes.forEach((n, idx) => {
      coordIndexMap.set(`${n.x},${n.y}`, idx);
    });

    const outNodes: FlatMindMapNode[] = radialLayout.nodes.map((node, index) => {
      const parentIndex = node.parentPos
        ? coordIndexMap.get(`${node.parentPos.x},${node.parentPos.y}`) ?? -1
        : -1;
      return {
        index,
        id: node.id,
        name: node.name,
        emoji: node.emoji,
        type: node.type,
        pillarId: node.pillarId,
        x: node.x,
        y: node.y,
        radius: node.radius,
        color: node.color,
        glowColor: node.glowColor,
        level: node.level,
        parentIndex,
        data: node.data,
      };
    });

    const outConns: FlatConnection[] = radialLayout.connections.map(c => ({
      id: c.id,
      fromIndex: coordIndexMap.get(`${c.from.x},${c.from.y}`) ?? 0,
      toIndex: coordIndexMap.get(`${c.to.x},${c.to.y}`) ?? 0,
      color: c.color,
    }));

    return { flatNodes: outNodes, flatConnections: outConns };
  }, [radialLayout]);

  // Available linkable entities for Details Drawer
  const linkableOptions = useMemo(() => {
    if (linkedEntityType === 'system') {
      return (state.systems || []).map(s => ({ id: s.id, label: `${s.icon || '⚙️'} ${s.name}` }));
    }
    if (linkedEntityType === 'practice') {
      return state.nodes
        .filter(n => n.p !== '0' && !n.isArchived && n.id !== editingNode?.id)
        .map(n => ({ id: n.id, label: `${n.e} ${n.n}` }));
    }
    if (linkedEntityType === 'recall') {
      const fromLearned = (state.learnedItems || []).map(i => ({ id: i.id, label: `💎 ${i.title}` }));
      const fromStack = (state.learnStack || []).map(i => ({ id: i.id, label: `📖 ${i.title}` }));
      return [...fromLearned, ...fromStack];
    }
    if (linkedEntityType === 'goal') {
      const conn = (state.connectedGoals || []).map(g => ({ id: g.id, label: `🎯 ${g.title}` }));
      const road = (state.roadmapGoals || []).map(g => ({ id: g.id, label: `🧭 ${g.title}` }));
      return [...conn, ...road];
    }
    return [];
  }, [linkedEntityType, state.systems, state.nodes, state.learnedItems, state.learnStack, state.connectedGoals, state.roadmapGoals, editingNode?.id]);

  // Build outline tree (optionally anchored to focusedBranchNode if Focus Mode active)
  const treeRoots = useMemo(() => {
    const allRoots = buildMindMapTree(state.nodes, {
      searchQuery: outlineSearchQuery,
      rootPillarId: focusedBranchNode ? 'all' : selectedPillarFilter,
    });
    if (!focusedBranchNode) return allRoots;

    const findSubtree = (branches: MindMapTreeNode[]): MindMapTreeNode | null => {
      for (const b of branches) {
        if (b.node.id === focusedBranchNode.id) return b;
        const found = findSubtree(b.children);
        if (found) return found;
      }
      return null;
    };
    const hit = findSubtree(allRoots);
    if (!hit) return allRoots;
    // Normalize depths under focused branch for clean indentation
    const reindexDepth = (branch: MindMapTreeNode, d: number): MindMapTreeNode => ({
      ...branch,
      depth: d,
      children: branch.children.map(c => reindexDepth(c, d + 1)),
    });
    return [reindexDepth(hit, 0)];
  }, [state.nodes, outlineSearchQuery, selectedPillarFilter, focusedBranchNode]);

  return (
    <div
      className={`flex flex-col gap-3 transition-all ${
        isFullscreen
          ? 'fixed inset-0 z-50 bg-[var(--bg-canvas)] p-3 sm:p-4 overflow-y-auto h-screen w-screen'
          : 'relative w-full'
      }`}
    >
      {/* 1. Header Toolbar */}
      <div className="flex flex-col gap-3 p-3.5 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2.5">
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-10 h-10 rounded-2xl bg-[var(--accent-sage-light)] border border-[var(--accent-sage)]/30 text-[var(--accent-sage)] flex items-center justify-center text-xl shrink-0">
              🌿
            </div>
            <div className="min-w-0">
              <h3 className="text-sm sm:text-base font-black text-[var(--text-primary)] truncate">
                Life Mind Map
              </h3>
              <p className="text-[11px] text-[var(--text-muted)] truncate">
                Outline-first hierarchy with linked Systems, Practices, and Visual Map views
              </p>
            </div>
          </div>

          {/* Structural History + Root Creation */}
          <div className="flex items-center gap-1.5 flex-wrap">
            <button
              type="button"
              onClick={() => {
                setIsCreatingRoot(prev => !prev);
                soundManager.playChime('click');
              }}
              className="min-h-[44px] px-3 rounded-xl bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white text-xs font-bold flex items-center gap-1.5 shadow-xs hover:opacity-95 transition-all"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>Create root</span>
            </button>

            <button
              type="button"
              onClick={handleUndo}
              disabled={undoStack.length === 0}
              aria-label="Undo mind map change"
              className="min-h-[44px] min-w-[44px] px-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] disabled:opacity-40 flex items-center justify-center gap-1"
            >
              <Undo2 className="w-3.5 h-3.5" />
              <span className="hidden sm:inline">Undo</span>
            </button>

            <button
              type="button"
              onClick={handleRedo}
              disabled={redoStack.length === 0}
              aria-label="Redo mind map change"
              className="min-h-[44px] min-w-[44px] px-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] disabled:opacity-40 flex items-center justify-center gap-1"
            >
              <Redo2 className="w-3.5 h-3.5" />
              <span className="hidden sm:inline">Redo</span>
            </button>
          </div>
        </div>

        {/* Layout Mode Switcher & Map Viewport Controls */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pt-2 border-t border-[var(--border-subtle)]">
          <div className="grid grid-cols-2 sm:flex sm:flex-wrap items-center p-1 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] gap-1">
            <button
              type="button"
              onClick={() => {
                setViewMode('outline');
                soundManager.playChime('click');
              }}
              aria-pressed={viewMode === 'outline'}
              className={`py-2 px-3 min-h-[44px] rounded-xl text-xs font-bold flex items-center justify-center gap-1.5 transition-all ${
                viewMode === 'outline'
                  ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white shadow-xs'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              <ListTree className="w-3.5 h-3.5" />
              <span>Outline</span>
            </button>

            <button
              type="button"
              onClick={() => {
                setViewMode('canvas');
                soundManager.playChime('click');
              }}
              aria-pressed={viewMode === 'canvas'}
              className={`py-2 px-3 min-h-[44px] rounded-xl text-xs font-bold flex items-center justify-center gap-1.5 transition-all ${
                viewMode === 'canvas'
                  ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white shadow-xs'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              <Zap className="w-3.5 h-3.5" />
              <span>Map Canvas</span>
            </button>

            <button
              type="button"
              onClick={() => {
                setViewMode('radial');
                soundManager.playChime('click');
              }}
              aria-pressed={viewMode === 'radial'}
              className={`py-2 px-3 min-h-[44px] rounded-xl text-xs font-bold flex items-center justify-center gap-1.5 transition-all ${
                viewMode === 'radial'
                  ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white shadow-xs'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              <Compass className="w-3.5 h-3.5" />
              <span>Radial Orbit</span>
            </button>

            <button
              type="button"
              onClick={() => {
                setViewMode('tree');
                soundManager.playChime('click');
              }}
              aria-pressed={viewMode === 'tree'}
              className={`py-2 px-3 min-h-[44px] rounded-xl text-xs font-bold flex items-center justify-center gap-1.5 transition-all ${
                viewMode === 'tree'
                  ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white shadow-xs'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              <Layers className="w-3.5 h-3.5" />
              <span>Pillar Cards</span>
            </button>
          </div>

          {/* Map Viewport Zoom & Fit Controls */}
          {(viewMode === 'canvas' || viewMode === 'radial') && (
            <div className="flex flex-wrap items-center gap-1 p-1 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
              <button
                type="button"
                onClick={() => handleZoom(-0.15)}
                aria-label="Zoom out"
                className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center"
              >
                <ZoomOut className="w-4 h-4" />
              </button>
              <span className="text-[11px] font-mono font-bold text-[var(--text-primary)] px-1">
                {Math.round(zoomLevel * 100)}%
              </span>
              <button
                type="button"
                onClick={() => handleZoom(0.15)}
                aria-label="Zoom in"
                className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center"
              >
                <ZoomIn className="w-4 h-4" />
              </button>
              <button
                type="button"
                onClick={handleFitToView}
                className="min-h-[44px] px-3 rounded-xl text-[11px] font-bold text-[var(--text-primary)] hover:bg-[var(--surface-card)] flex items-center gap-1"
              >
                <ScanSearch className="w-3.5 h-3.5" />
                <span>Fit to view</span>
              </button>
              {selectedNodeId && (
                <button
                  type="button"
                  onClick={handleCenterOnSelection}
                  className="min-h-[44px] px-3 rounded-xl text-[11px] font-bold text-[var(--accent-amber)] hover:bg-[var(--surface-card)] flex items-center gap-1"
                >
                  <Crosshair className="w-3.5 h-3.5" />
                  <span>Center</span>
                </button>
              )}
              <button
                type="button"
                onClick={handleResetView}
                aria-label="Reset map view"
                className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center"
              >
                <RotateCcw className="w-3.5 h-3.5" />
              </button>
              <button
                type="button"
                onClick={() => setIsFullscreen(f => !f)}
                aria-label={isFullscreen ? 'Exit fullscreen' : 'Enter fullscreen'}
                className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center"
              >
                {isFullscreen ? <Minimize2 className="w-4 h-4" /> : <Maximize2 className="w-4 h-4" />}
              </button>
            </div>
          )}
        </div>

        {/* Inline Create Root Form */}
        {isCreatingRoot && (
          <form
            onSubmit={handleCreateRoot}
            className="p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--accent-sage)]/40 flex flex-col gap-2.5"
          >
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-black text-[var(--text-primary)]">
                New Root Pillar / Map
              </span>
              <button
                type="button"
                onClick={() => setIsCreatingRoot(false)}
                className="text-xs font-bold text-[var(--text-muted)] hover:text-[var(--text-primary)]"
              >
                Cancel
              </button>
            </div>
            <div className="flex flex-col sm:flex-row gap-2">
              <input
                type="text"
                value={newRootEmoji}
                onChange={e => setNewRootEmoji(e.target.value)}
                aria-label="Root pillar icon"
                className="w-14 min-h-[44px] text-center rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-base"
                maxLength={4}
              />
              <input
                type="text"
                required
                value={newRootName}
                onChange={e => setNewRootName(e.target.value)}
                placeholder="e.g. Deep Craft, Creative Writing, Family Care..."
                aria-label="Root pillar name"
                className="flex-1 min-h-[44px] px-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs sm:text-sm text-[var(--text-primary)] focus:outline-none focus:border-[var(--accent-sage)]"
              />
              <div className="flex items-center gap-0.5 flex-wrap">
                {ROOT_COLORS.map(hex => (
                  <button
                    key={hex}
                    type="button"
                    onClick={() => setNewRootColor(hex)}
                    aria-label={`Select color ${hex}`}
                    className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl"
                  >
                    <span
                      className={`w-6 h-6 rounded-full border-2 transition-transform ${
                        newRootColor === hex ? 'border-[var(--text-primary)] scale-110' : 'border-transparent'
                      }`}
                      style={{ backgroundColor: hex }}
                    />
                  </button>
                ))}
              </div>
              <button
                type="submit"
                className="min-h-[44px] px-4 rounded-xl bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white text-xs font-bold shrink-0"
              >
                Save root
              </button>
            </div>
          </form>
        )}
      </div>

      {/* Focused Branch Banner */}
      {focusedBranchNode && (
        <div className="px-3.5 py-2.5 rounded-2xl bg-[var(--accent-sage-light)] border border-[var(--accent-sage)]/40 flex items-center justify-between gap-2 flex-wrap">
          <div className="flex items-center gap-2 min-w-0">
            <Focus className="w-4 h-4 text-[var(--accent-sage)] shrink-0" />
            <span className="text-xs font-bold text-[var(--text-primary)] truncate">
              Focused branch: {focusedBranchNode.n}
            </span>
          </div>
          <button
            type="button"
            onClick={() => {
              setFocusedBranchId(null);
              soundManager.playChime('click');
            }}
            className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] hover:border-[var(--accent-sage)]"
          >
            Exit focus
          </button>
        </div>
      )}

      {/* 2. Global Pillar Filter Bar */}
      <div className="flex items-center gap-1.5 p-1 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] overflow-x-auto scrollbar-none">
        <button
          type="button"
          onClick={() => {
            setSelectedPillarFilter('all');
            setFocusedBranchId(null);
            soundManager.playChime('click');
          }}
          className={`py-1.5 px-3 min-h-[44px] rounded-xl text-xs font-bold shrink-0 transition-all ${
            selectedPillarFilter === 'all' && !focusedBranchId
              ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          🌿 All Pillars
        </button>
        {rootPillars.map(p => (
          <button
            key={p.id}
            type="button"
            onClick={() => {
              setSelectedPillarFilter(p.id);
              setFocusedBranchId(null);
              soundManager.playChime('click');
            }}
            className={`py-1.5 px-3 min-h-[44px] rounded-xl text-xs font-bold shrink-0 flex items-center gap-1.5 transition-all ${
              selectedPillarFilter === p.id && !focusedBranchId
                ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white shadow-xs'
                : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
            }`}
          >
            <EntityIcon icon={p.e} sizeClass="w-4 h-4" textClass="text-sm" />
            <span>{p.n}</span>
          </button>
        ))}
      </div>

      {/* 3. Main Visualizer: OUTLINE FIRST OR CANVAS OR RADIAL OR CARDS */}
      {viewMode === 'outline' && (() => {
        const toggleCollapse = (id: string) => {
          setCollapsedNodeIds(prev => {
            const next = new Set(prev);
            if (next.has(id)) next.delete(id);
            else next.add(id);
            return next;
          });
        };

        const renderTreeBranch = (
          branch: MindMapTreeNode,
          siblingIndex: number,
          siblingTotal: number
        ): React.ReactNode => {
          const { node, depth, descendantCount, isMatched, children } = branch;
          const isCollapsed = collapsedNodeIds.has(node.id) && !outlineSearchQuery.trim();
          const hasKids = children.length > 0;
          const isRoot = node.p === '0';
          const isDoneToday = state.ev.some(e => e.n === node.id && e.d === todayStr);
          const linkedEntity = resolveMindMapLinkedEntity(node, state);
          const isRenaming = renamingNodeId === node.id;
          const isAddingChild = addingChildParentId === node.id;
          const isConfirmingDelete = confirmDeleteNodeId === node.id;
          const totalDescendants = countNodeDescendants(state.nodes, node.id);

          return (
            <div
              key={node.id}
              className={
                depth === 0
                  ? 'rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] p-2.5 sm:p-3 shadow-xs'
                  : 'mt-1.5'
              }
            >
              <div
                className={`flex flex-col gap-2 rounded-xl px-2 py-2 transition-colors ${
                  isMatched
                    ? 'bg-amber-500/15 border border-amber-500/40'
                    : depth === 0
                    ? 'bg-[var(--surface-card-warm)]'
                    : 'hover:bg-[var(--surface-card-warm)] border border-transparent'
                }`}
                style={{ marginLeft: depth === 0 ? 0 : `${Math.min(depth, 3) * 6}px` }}
              >
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                  {/* Left: Collapse + Check + Icon + Title/Rename */}
                  <div className="flex items-start sm:items-center gap-2 min-w-0 flex-1">
                    {hasKids ? (
                      <button
                        type="button"
                        onClick={() => toggleCollapse(node.id)}
                        aria-label={isCollapsed ? `Expand ${node.n}` : `Collapse ${node.n}`}
                        aria-expanded={!isCollapsed}
                        className="min-w-[44px] min-h-[44px] rounded-lg flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--text-primary)] hover:bg-[var(--surface-card)] shrink-0"
                      >
                        {isCollapsed ? <ChevronRight className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
                      </button>
                    ) : (
                      <span className="w-11 h-11 flex items-center justify-center text-[var(--text-muted)] text-xs shrink-0">•</span>
                    )}

                    {!isRoot && (
                      <button
                        type="button"
                        onClick={() => {
                          soundManager.playChime('success');
                          toggleHabit(node.id);
                        }}
                        aria-label={isDoneToday ? `Unmark ${node.n} for today` : `Mark ${node.n} done today`}
                        className={`min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center border shrink-0 transition-all ${
                          isDoneToday
                            ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] border-[var(--accent-sage)] text-white'
                            : 'bg-[var(--surface-card)] border-[var(--border-subtle)] text-transparent hover:border-[var(--accent-sage)]'
                        }`}
                      >
                        <Check className="w-4 h-4 stroke-[3]" />
                      </button>
                    )}

                    <span className="shrink-0 mt-1 sm:mt-0">
                      <EntityIcon icon={node.e} sizeClass="w-6 h-6" textClass="text-base" />
                    </span>

                    <div className="min-w-0 flex-1">
                      {isRenaming ? (
                        <div className="flex items-center gap-1.5 flex-wrap">
                          <input
                            type="text"
                            autoFocus
                            value={renameDraft}
                            onChange={e => setRenameDraft(e.target.value)}
                            onKeyDown={e => {
                              if (e.key === 'Enter') {
                                e.preventDefault();
                                handleSaveRename(node.id);
                              } else if (e.key === 'Escape') {
                                setRenamingNodeId(null);
                              }
                            }}
                            aria-label={`Rename ${node.n}`}
                            className="flex-1 min-w-[140px] min-h-[44px] px-2.5 py-1 rounded-lg bg-[var(--surface-card)] border border-[var(--accent-sage)] text-xs font-bold text-[var(--text-primary)] focus:outline-none"
                          />
                          <button
                            type="button"
                            onClick={() => handleSaveRename(node.id)}
                            className="min-h-[44px] px-3 rounded-lg bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white text-xs font-bold"
                          >
                            Save
                          </button>
                          <button
                            type="button"
                            onClick={() => setRenamingNodeId(null)}
                            className="min-h-[44px] px-3 rounded-lg bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-muted)]"
                          >
                            Cancel
                          </button>
                        </div>
                      ) : (
                        <>
                          <div className={`text-xs sm:text-sm font-bold break-words ${isDoneToday ? 'line-through text-[var(--text-muted)]' : 'text-[var(--text-primary)]'}`}>
                            {node.n}
                          </div>
                          <div className="flex items-center gap-2 text-[10px] text-[var(--text-muted)] flex-wrap mt-0.5">
                            {(isRoot || descendantCount > 0) && (
                              <span>{descendantCount} child{descendantCount === 1 ? '' : 'ren'}</span>
                            )}
                            {node.note && (
                              <span className="truncate max-w-[220px]">Note: {node.note}</span>
                            )}
                            {node.whyLearn && (
                              <span className="truncate max-w-[220px]">Why: {node.whyLearn}</span>
                            )}
                            {node.ifThenAnchor && (
                              <span className="truncate max-w-[220px]">⚓ {node.ifThenAnchor}</span>
                            )}
                            {linkedEntity && (
                              <button
                                type="button"
                                onClick={() => linkedEntity.found && handleNavigateLinkedEntity(linkedEntity.type)}
                                className={`inline-flex items-center gap-1 px-1.5 py-0.5 rounded-md border font-bold ${
                                  linkedEntity.found
                                    ? 'bg-[var(--accent-sage-light)] border-[var(--accent-sage)]/30 text-[var(--accent-sage)] hover:underline'
                                    : 'bg-amber-500/10 border-amber-500/30 text-amber-600 dark:text-amber-300'
                                }`}
                              >
                                <Link2 className="w-2.5 h-2.5" />
                                <span>{linkedEntity.typeLabel}: {linkedEntity.title}</span>
                              </button>
                            )}
                          </div>
                        </>
                      )}
                    </div>
                  </div>

                  {/* Right: Concrete Node Actions */}
                  {!isRenaming && (
                    <div className="flex items-center gap-1.5 flex-wrap shrink-0 pt-0.5 sm:pt-0">
                      <button
                        type="button"
                        onClick={() => handleReorderSibling(node.id, 'up')}
                        disabled={siblingIndex === 0}
                        aria-label={`Move ${node.n} up`}
                        title="Move up"
                        className="min-w-[44px] min-h-[44px] rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] disabled:opacity-30 flex items-center justify-center"
                      >
                        <ArrowUp className="w-3.5 h-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => handleReorderSibling(node.id, 'down')}
                        disabled={siblingIndex >= siblingTotal - 1}
                        aria-label={`Move ${node.n} down`}
                        title="Move down"
                        className="min-w-[44px] min-h-[44px] rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] disabled:opacity-30 flex items-center justify-center"
                      >
                        <ArrowDown className="w-3.5 h-3.5" />
                      </button>

                      <button
                        type="button"
                        onClick={() => {
                          setAddingChildParentId(prev => (prev === node.id ? null : node.id));
                          setNewChildName('');
                          setNewChildEmoji('🌱');
                          soundManager.playChime('click');
                        }}
                        aria-label={`Add child under ${node.n}`}
                        className="min-h-[44px] px-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-xs font-bold text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center gap-1"
                      >
                        <Plus className="w-3.5 h-3.5" />
                        <span>Child</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => {
                          setRenamingNodeId(node.id);
                          setRenameDraft(node.n);
                          soundManager.playChime('click');
                        }}
                        aria-label={`Rename ${node.n}`}
                        className="min-h-[44px] px-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] text-xs font-bold text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
                      >
                        Rename
                      </button>

                      <button
                        type="button"
                        onClick={() => {
                          setFocusedBranchId(prev => (prev === node.id ? null : node.id));
                          setSelectedNodeId(node.id);
                          soundManager.playChime('click');
                        }}
                        aria-label={focusedBranchId === node.id ? `Exit focus on ${node.n}` : `Focus branch ${node.n}`}
                        title="Focus branch"
                        className={`min-w-[44px] min-h-[44px] px-2.5 rounded-xl border text-xs font-bold flex items-center justify-center gap-1 ${
                          focusedBranchId === node.id
                            ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] border-[var(--accent-sage)] text-white'
                            : 'bg-[var(--surface-card)] border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                        }`}
                      >
                        <Focus className="w-3.5 h-3.5" />
                        <span className="hidden md:inline">Focus</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => handleOpenDetailsModal(node)}
                        aria-label={`Edit details for ${node.n}`}
                        className="min-w-[44px] min-h-[44px] px-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] text-xs font-bold text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center gap-1"
                      >
                        <Edit3 className="w-3.5 h-3.5" />
                        <span className="hidden sm:inline">Details</span>
                      </button>

                      {!node.lock && (
                        <button
                          type="button"
                          onClick={() => {
                            setConfirmDeleteNodeId(prev => (prev === node.id ? null : node.id));
                            soundManager.playChime('click');
                          }}
                          aria-label={`Delete ${node.n}`}
                          className="min-w-[44px] min-h-[44px] rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-rose-500/60 text-[var(--text-muted)] hover:text-rose-500 flex items-center justify-center"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      )}
                    </div>
                  )}
                </div>

                {/* Inline Add Child Form directly under parent `node.id` */}
                {isAddingChild && (
                  <div className="ml-6 sm:ml-9 p-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--accent-sage)]/40 flex flex-col gap-2">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-[11px] font-bold text-[var(--text-primary)]">
                        Add child under "{node.n}"
                      </span>
                      {onOpenAddSkill && (
                        <button
                          type="button"
                          onClick={() => {
                            setAddingChildParentId(null);
                            onOpenAddSkill(node.id);
                          }}
                          className="min-h-[44px] px-2 text-[11px] font-bold text-[var(--accent-amber)] hover:underline flex items-center"
                        >
                          Open full editor
                        </button>
                      )}
                    </div>
                    <div className="flex flex-col sm:flex-row gap-2">
                      <input
                        type="text"
                        value={newChildEmoji}
                        onChange={e => setNewChildEmoji(e.target.value)}
                        aria-label="Child icon"
                        className="w-12 min-h-[44px] text-center rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-sm"
                        maxLength={4}
                      />
                      <input
                        type="text"
                        autoFocus
                        value={newChildName}
                        onChange={e => setNewChildName(e.target.value)}
                        onKeyDown={e => {
                          if (e.key === 'Enter') {
                            e.preventDefault();
                            handleSaveInlineChild(node.id);
                          } else if (e.key === 'Escape') {
                            setAddingChildParentId(null);
                          }
                        }}
                        placeholder="Child practice, step, or concept..."
                        aria-label={`Child name under ${node.n}`}
                        className="flex-1 min-h-[44px] px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none focus:border-[var(--accent-sage)]"
                      />
                      <select
                        value={newChildNature}
                        onChange={e => setNewChildNature(e.target.value as NodeItem['nature'])}
                        aria-label="Child type"
                        className="min-h-[44px] px-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)]"
                      >
                        <option value="skill">Skill</option>
                        <option value="technique">Technique</option>
                        <option value="concept">Concept</option>
                        <option value="habit">Habit</option>
                        <option value="course">Course</option>
                      </select>
                      <div className="flex items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => handleSaveInlineChild(node.id)}
                          className="min-h-[44px] px-3 rounded-xl bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white text-xs font-bold"
                        >
                          Add
                        </button>
                        <button
                          type="button"
                          onClick={() => setAddingChildParentId(null)}
                          className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-muted)]"
                        >
                          Cancel
                        </button>
                      </div>
                    </div>
                  </div>
                )}

                {/* Safe Subtree Delete Warning */}
                {isConfirmingDelete && (
                  <div className="ml-6 sm:ml-9 p-2.5 rounded-xl bg-rose-500/10 border border-rose-500/40 flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                    <div className="flex items-start gap-2 text-xs text-[var(--text-primary)]">
                      <AlertTriangle className="w-4 h-4 text-rose-500 shrink-0 mt-0.5" />
                      <span>
                        Delete <strong>"{node.n}"</strong>
                        {totalDescendants > 0
                          ? ` and ${totalDescendants} nested child node${totalDescendants === 1 ? '' : 's'}?`
                          : '?'}{' '}
                        Existing completion history stays intact.
                      </span>
                    </div>
                    <div className="flex items-center gap-1.5 shrink-0">
                      <button
                        type="button"
                        onClick={() => handleConfirmDeleteSubtree(node.id)}
                        className="min-h-[44px] px-3 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-xs font-bold"
                      >
                        Confirm delete
                      </button>
                      <button
                        type="button"
                        onClick={() => setConfirmDeleteNodeId(null)}
                        className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)]"
                      >
                        Cancel
                      </button>
                    </div>
                  </div>
                )}
              </div>

              {!isCollapsed && children.length > 0 && (
                <div className="mt-1 space-y-1 border-l border-[var(--border-subtle)]/70 ml-1.5 sm:ml-4 pl-1.5 sm:pl-2">
                  {children.map((child, cIdx) => renderTreeBranch(child, cIdx, children.length))}
                </div>
              )}
            </div>
          );
        };

        return (
          <div className="flex flex-col gap-3">
            {/* Search & Expand/Collapse controls */}
            <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-2">
              <div className="relative flex-1">
                <Search className="w-4 h-4 text-[var(--text-muted)] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  type="search"
                  value={outlineSearchQuery}
                  onChange={e => setOutlineSearchQuery(e.target.value)}
                  placeholder="Search pillars, practices, notes, or reasons..."
                  aria-label="Search life map outline"
                  className="w-full min-h-[44px] pl-9 pr-3 py-2 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs sm:text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:border-[var(--accent-sage)]"
                />
              </div>
              <div className="flex items-center gap-1.5 shrink-0">
                <button
                  type="button"
                  onClick={() => setCollapsedNodeIds(new Set())}
                  className="min-h-[44px] px-3 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
                >
                  Expand all
                </button>
                <button
                  type="button"
                  onClick={() => setCollapsedNodeIds(new Set(treeRoots.map(r => r.node.id)))}
                  className="min-h-[44px] px-3 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
                >
                  Collapse all
                </button>
              </div>
            </div>

            {treeRoots.length === 0 ? (
              <div className="p-6 rounded-2xl bg-[var(--surface-card)] border border-dashed border-[var(--border-subtle)] text-center text-xs text-[var(--text-muted)] flex flex-col items-center gap-2">
                <span>
                  {outlineSearchQuery.trim()
                    ? `No nodes match "${outlineSearchQuery}".`
                    : 'No mind map pillars yet. Create your first root to get started.'}
                </span>
                {outlineSearchQuery.trim() && (
                  <button
                    type="button"
                    onClick={() => setOutlineSearchQuery('')}
                    className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)]"
                  >
                    Clear search
                  </button>
                )}
              </div>
            ) : (
              <div className="flex flex-col gap-3">
                {treeRoots.map((rootBranch, rIdx) => renderTreeBranch(rootBranch, rIdx, treeRoots.length))}
              </div>
            )}
          </div>
        );
      })()}

      {viewMode === 'canvas' && (
        <div
          ref={svgContainerRef}
          tabIndex={0}
          onKeyDown={handleMapKeyDown}
          aria-label="Interactive Life Mind Map Canvas — use arrow keys to pan, plus or minus to zoom, 0 to reset"
          className="relative focus:outline-none focus:ring-2 focus:ring-[var(--accent-sage)] rounded-3xl"
        >
          <VirtualizedOrbitalCanvas
            nodes={flatNodes}
            connections={flatConnections}
            zoomLevel={zoomLevel}
            onZoomChange={setZoomLevel}
            panOffset={panOffset}
            onPanChange={setPanOffset}
            selectedNodeId={selectedNodeId}
            onSelectNode={node => {
              setSelectedNodeId(node.id);
              soundManager.playChime('click');
            }}
            onOpenMetadata={nodeItem => {
              setSelectedNodeId(nodeItem.id);
            }}
            isFullscreen={isFullscreen}
            reducedMotion={reducedMotion}
          />
          <div className="mt-1.5 text-[11px] text-[var(--text-muted)] px-1">
            Tip: Drag or use Arrow keys to pan · +/- to zoom · 0 to reset
          </div>
          {selectedNode && (
            <div className="mt-2 p-3.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex flex-col sm:flex-row sm:items-center justify-between gap-2.5 shadow-sm">
              <div className="flex items-center gap-2.5 min-w-0">
                <EntityIcon icon={selectedNode.e} sizeClass="w-8 h-8" textClass="text-xl" />
                <div className="min-w-0">
                  <div className="text-xs sm:text-sm font-black text-[var(--text-primary)] truncate">
                    {selectedNode.n}
                  </div>
                  <div className="text-[11px] text-[var(--text-muted)] truncate">
                    {selectedNode.note || selectedNode.whyLearn || `${selectedNode.nature} · Mastery ${selectedNode.masteryLevel ?? 5}/10`}
                  </div>
                </div>
              </div>
              <div className="flex items-center gap-1.5 flex-wrap shrink-0">
                <button
                  type="button"
                  onClick={handleCenterOnSelection}
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] flex items-center gap-1"
                >
                  <Crosshair className="w-3.5 h-3.5" />
                  <span>Center</span>
                </button>
                <button
                  type="button"
                  onClick={() => setFocusedBranchId(prev => (prev === selectedNode.id ? null : selectedNode.id))}
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] flex items-center gap-1"
                >
                  <Focus className="w-3.5 h-3.5" />
                  <span>{focusedBranchId === selectedNode.id ? 'Exit focus' : 'Focus branch'}</span>
                </button>
                <button
                  type="button"
                  onClick={() => handleOpenDetailsModal(selectedNode)}
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white text-xs font-bold flex items-center gap-1"
                >
                  <Edit3 className="w-3.5 h-3.5" />
                  <span>Edit details</span>
                </button>
              </div>
            </div>
          )}
        </div>
      )}

      {viewMode === 'radial' && (
        <div
          ref={svgContainerRef}
          tabIndex={0}
          onKeyDown={handleMapKeyDown}
          aria-label="Radial Mind Map — use arrow keys to pan, plus or minus to zoom, 0 to reset"
          className="relative w-full rounded-3xl bg-[var(--surface-sunken)] border border-[var(--line)] overflow-hidden select-none touch-none shadow-sm flex items-center justify-center min-h-[380px] focus:outline-none focus:ring-2 focus:ring-[var(--accent)]"
        >
          {/* Radial Legend */}
          <div className="hidden sm:flex absolute top-4 left-4 z-10 flex-col gap-1 pointer-events-none bg-[var(--surface-raised)] p-3 rounded-2xl border border-[var(--line)] shadow-sm">
            <span className="text-[10px] font-black text-[var(--text-muted)] uppercase tracking-wider">
              Radial Mind Map ({radialLayout.nodes.length} nodes)
            </span>
            <span className="text-[10px] text-[var(--text-dim)]">
              Drag or Arrow keys to pan · +/- to zoom · Select node
            </span>
          </div>

          <svg
            viewBox="-550 -550 1100 1100"
            aria-label="Radial Mind Map"
            className="w-full h-full cursor-grab active:cursor-grabbing"
            style={{ width: '100%', height: isFullscreen ? 'calc(100vh - 140px)' : 'clamp(380px, 52vh, 520px)' }}
            onPointerDown={handlePointerDown}
            onPointerMove={handlePointerMove}
            onPointerUp={handlePointerUp}
          >
            <defs>
              <radialGradient id="centerCoreGrad" cx="50%" cy="50%" r="50%">
                <stop offset="0%" stopColor="#4A6B53" stopOpacity="1" />
                <stop offset="70%" stopColor="#36503E" stopOpacity="0.9" />
                <stop offset="100%" stopColor="#1E2E23" stopOpacity="0.8" />
              </radialGradient>
            </defs>

            <g
              ref={transformGroupRef}
              transform={`translate(${panOffset.x}, ${panOffset.y}) scale(${zoomLevel})`}
            >
              <circle cx={0} cy={0} r={175} fill="none" stroke="var(--line-strong)" strokeWidth={1.5} strokeDasharray="4 4" opacity={0.3} />
              <circle cx={0} cy={0} r={280} fill="none" stroke="var(--line-strong)" strokeWidth={1} strokeDasharray="5 5" opacity={0.22} />
              <circle cx={0} cy={0} r={370} fill="none" stroke="var(--accent)" strokeWidth={1} strokeDasharray="6 6" opacity={0.22} />

              {radialLayout.connections.map(conn => {
                const isHighlighted =
                  selectedNodeId === null ||
                  conn.id.includes(selectedNodeId) ||
                  (selectedNode?.p && conn.id.includes(selectedNode.p));
                const midX = (conn.from.x + conn.to.x) / 2;
                const midY = (conn.from.y + conn.to.y) / 2;
                const curveFactor = 0.14;
                const cpX = midX - (conn.to.y - conn.from.y) * curveFactor;
                const cpY = midY + (conn.to.x - conn.from.x) * curveFactor;
                const pathData = `M ${conn.from.x} ${conn.from.y} Q ${cpX} ${cpY} ${conn.to.x} ${conn.to.y}`;

                return (
                  <path
                    key={conn.id}
                    d={pathData}
                    fill="none"
                    stroke={conn.color}
                    strokeWidth={isHighlighted ? 2.5 : 1}
                    opacity={isHighlighted ? 0.85 : 0.25}
                  />
                );
              })}

              {radialLayout.nodes.map(node => {
                const isSelected = selectedNodeId === node.id;
                const isCenter = node.type === 'center';
                const isPillar = node.type === 'pillar';
                const hasDeadline = node.data?.targetDeadline;
                const daysLeft = hasDeadline ? calculateDaysRemaining(node.data?.targetDeadline) : null;
                const isUrgent = daysLeft !== null && daysLeft <= 7;

                return (
                  <g
                    key={node.id}
                    transform={`translate(${node.x}, ${node.y})`}
                    className="interactive-node cursor-pointer"
                    onClick={e => {
                      e.stopPropagation();
                      soundManager.playChime('click');
                      if (node.data) setSelectedNodeId(node.id);
                    }}
                  >
                    <circle
                      r={node.radius + (isSelected ? 8 : 4)}
                      fill={node.glowColor}
                      opacity={isSelected ? 0.9 : isUrgent ? 0.55 : 0.35}
                    />
                    <circle
                      r={node.radius}
                      fill={isCenter ? 'url(#centerCoreGrad)' : state.isDarkMode ? '#1B2420' : '#FFFFFF'}
                      stroke={isSelected ? '#FFFFFF' : node.color}
                      strokeWidth={isSelected ? 3.5 : isPillar ? 2.5 : 2}
                    />
                    <text
                      textAnchor="middle"
                      dy={isCenter ? 9 : 7}
                      fontSize={isCenter ? 24 : isPillar ? 19 : 14}
                      className="select-none pointer-events-none"
                    >
                      {node.emoji}
                    </text>

                    <g transform={`translate(0, ${node.radius + 14})`}>
                      <rect
                        x={-Math.min(75, Math.max(30, node.name.length * 3.6 + 8))}
                        y={-8}
                        width={Math.min(150, Math.max(60, node.name.length * 7.2 + 16))}
                        height={16}
                        rx={8}
                        fill={state.isDarkMode ? 'rgba(22, 26, 24, 0.9)' : 'rgba(255, 255, 255, 0.96)'}
                        stroke={isSelected ? node.color : state.isDarkMode ? 'rgba(255, 255, 255, 0.14)' : 'rgba(0, 0, 0, 0.1)'}
                        strokeWidth={isSelected ? 1.5 : 1}
                      />
                      <text
                        textAnchor="middle"
                        dy={3.5}
                        fontSize={isCenter ? 12 : isPillar ? 11 : 9.5}
                        fontWeight={isPillar || isCenter ? 900 : 700}
                        fill={state.isDarkMode ? '#F1F5F9' : '#0F172A'}
                        className="select-none pointer-events-none"
                      >
                        {node.name.length > 20 ? `${node.name.slice(0, 19)}…` : node.name}
                      </text>
                    </g>
                  </g>
                );
              })}
            </g>
          </svg>

          {/* Interactive Selected Node Inspector Card */}
          {selectedNode && (
            <div className="absolute bottom-3 left-3 right-3 sm:left-auto sm:right-4 sm:w-96 z-20 p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-2xl flex flex-col gap-3">
              <div className="flex items-center justify-between pb-2 border-b border-[var(--border-subtle)]">
                <div className="flex items-center gap-2.5 min-w-0">
                  <EntityIcon icon={selectedNode.e} sizeClass="w-8 h-8" textClass="text-2xl" />
                  <div className="min-w-0">
                    <h4 className="text-xs font-black text-[var(--text-primary)] truncate">{selectedNode.n}</h4>
                    <span className="text-[10px] text-[var(--text-muted)] uppercase font-bold tracking-wider">
                      {selectedNode.nature} · {selectedNode.importance}
                    </span>
                  </div>
                </div>

                <button
                  type="button"
                  onClick={() => setSelectedNodeId(null)}
                  aria-label="Close inspector"
                  className="min-w-[44px] min-h-[44px] rounded-full bg-[var(--surface-card-warm)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center shrink-0"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              {selectedNodeDaysRemaining !== null && (
                <div className="flex items-center justify-between p-2 rounded-xl border border-amber-500/40 bg-amber-500/10 text-[11px] font-bold text-[var(--text-primary)]">
                  <span>Deadline: {selectedNode.targetDeadline}</span>
                  <span className="font-mono">
                    {selectedNodeDaysRemaining < 0 ? 'Overdue' : `${selectedNodeDaysRemaining}d left`}
                  </span>
                </div>
              )}

              <div className="flex flex-col gap-1.5 p-2.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
                <div className="flex items-center justify-between text-xs font-bold">
                  <span className="text-[var(--text-muted)] flex items-center gap-1">
                    <Sliders className="w-3.5 h-3.5 text-[var(--accent-amber)]" />
                    <span>Mastery Level</span>
                  </span>
                  <span className="font-mono text-[var(--accent-amber)]">
                    {selectedNode.masteryLevel ?? 5} / 10
                  </span>
                </div>
                <input
                  type="range"
                  min={0}
                  max={10}
                  step={1}
                  aria-label={`Mastery level for ${selectedNode.n}`}
                  value={selectedNode.masteryLevel ?? 5}
                  onChange={e => handleSliderChange(selectedNode.id, parseInt(e.target.value, 10))}
                  className="w-full h-2 rounded-lg accent-[var(--accent)] cursor-pointer"
                />
              </div>

              <div className="flex items-center justify-between gap-2 pt-1 border-t border-[var(--border-subtle)] flex-wrap">
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={handleCenterOnSelection}
                    className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] flex items-center gap-1"
                  >
                    <Crosshair className="w-3.5 h-3.5" />
                    <span>Center</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => setFocusedBranchId(prev => (prev === selectedNode.id ? null : selectedNode.id))}
                    className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] flex items-center gap-1"
                  >
                    <Focus className="w-3.5 h-3.5" />
                    <span>{focusedBranchId === selectedNode.id ? 'Unfocus' : 'Focus'}</span>
                  </button>
                </div>
                <button
                  type="button"
                  onClick={() => handleOpenDetailsModal(selectedNode)}
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white text-xs font-bold flex items-center gap-1.5"
                >
                  <Edit3 className="w-3.5 h-3.5" />
                  <span>Edit details</span>
                </button>
              </div>
            </div>
          )}
        </div>
      )}

      {viewMode === 'tree' && (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {rootPillars
            .filter(p => selectedPillarFilter === 'all' || selectedPillarFilter === p.id)
            .map(pillar => {
              const childSkills = state.nodes.filter(n => n.p === pillar.id && !n.isArchived);
              const accent = pillar.color || '#3D7D62';

              return (
                <div
                  key={pillar.id}
                  className="flex flex-col gap-3 p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs"
                >
                  <div className="flex items-center justify-between pb-2 border-b border-[var(--border-subtle)]">
                    <div className="flex items-center gap-2 min-w-0">
                      <EntityIcon icon={pillar.e} sizeClass="w-7 h-7" textClass="text-2xl" />
                      <div className="min-w-0">
                        <h4 className="text-xs font-black uppercase tracking-wider truncate" style={{ color: accent }}>
                          {pillar.n}
                        </h4>
                        <span className="text-[10px] text-[var(--text-muted)]">
                          {childSkills.length} direct nodes
                        </span>
                      </div>
                    </div>

                    <button
                      type="button"
                      onClick={() => {
                        setViewMode('outline');
                        setAddingChildParentId(pillar.id);
                      }}
                      aria-label={`Add node under ${pillar.n}`}
                      className="min-w-[44px] min-h-[44px] rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex items-center justify-center text-[var(--text-primary)]"
                    >
                      <Plus className="w-4 h-4" />
                    </button>
                  </div>

                  {childSkills.length === 0 ? (
                    <div className="p-4 rounded-2xl border border-dashed border-[var(--border-subtle)] text-center text-xs text-[var(--text-muted)]">
                      No child nodes yet.
                    </div>
                  ) : (
                    <div className="space-y-2.5">
                      {childSkills.map(skill => {
                        const currentLevel = skill.masteryLevel ?? 5;
                        const nestedCount = countNodeDescendants(state.nodes, skill.id);
                        return (
                          <div
                            key={skill.id}
                            className="p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-2"
                          >
                            <div className="flex items-center justify-between gap-2">
                              <div className="flex items-center gap-2 min-w-0">
                                <EntityIcon icon={skill.e} sizeClass="w-6 h-6" textClass="text-lg" />
                                <div className="min-w-0">
                                  <div className="text-xs font-bold text-[var(--text-primary)] truncate">
                                    {skill.n}
                                  </div>
                                  <span className="text-[10px] text-[var(--text-muted)]">
                                    {skill.nature}
                                    {nestedCount > 0 ? ` · ${nestedCount} nested` : ''}
                                  </span>
                                </div>
                              </div>
                              <button
                                type="button"
                                onClick={() => handleOpenDetailsModal(skill)}
                                className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[11px] font-bold text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center gap-1"
                              >
                                <Edit3 className="w-3 h-3" />
                                <span>Details</span>
                              </button>
                            </div>

                            <div className="flex items-center justify-between text-[10px] text-[var(--text-muted)]">
                              <span>Mastery</span>
                              <span className="font-mono font-bold text-[var(--accent-amber)]">
                                {currentLevel} / 10
                              </span>
                            </div>
                            <input
                              type="range"
                              min="0"
                              max="10"
                              step="1"
                              aria-label={`Mastery for ${skill.n}`}
                              value={currentLevel}
                              onChange={e => handleSliderChange(skill.id, parseInt(e.target.value, 10))}
                              className="w-full h-1.5 rounded-lg cursor-pointer accent-[var(--accent)]"
                            />
                          </div>
                        );
                      })}
                    </div>
                  )}
                </div>
              );
            })}
        </div>
      )}

      {/* 4. Node Details, Notes, Custom Icon & Linked Entity Drawer */}
      {isDetailsModalOpen && editingNode && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/75 backdrop-blur-xs"
          role="dialog"
          aria-modal="true"
          aria-label={`Edit details for ${editingNode.n}`}
        >
          <div className="w-full max-w-lg rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] p-5 shadow-2xl flex flex-col gap-4 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between pb-3 border-b border-[var(--border-subtle)]">
              <div className="flex items-center gap-2.5 min-w-0">
                <EntityIcon icon={customEmoji} sizeClass="w-8 h-8" textClass="text-2xl" />
                <div className="min-w-0">
                  <h4 className="text-sm font-black text-[var(--text-primary)] truncate">
                    {detailsName || editingNode.n}
                  </h4>
                  <span className="text-[10px] text-[var(--text-muted)] uppercase tracking-wider font-bold">
                    Node details, notes & entity link
                  </span>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setIsDetailsModalOpen(false)}
                aria-label="Close node details"
                className="min-w-[44px] min-h-[44px] rounded-full bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center shrink-0"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="space-y-3.5">
              {/* Node Name */}
              <div>
                <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase tracking-wider">
                  Node title
                </label>
                <input
                  type="text"
                  value={detailsName}
                  onChange={e => setDetailsName(e.target.value)}
                  className="w-full mt-1 min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs sm:text-sm font-bold text-[var(--text-primary)] focus:border-[var(--accent-sage)] outline-none"
                />
              </div>

              {/* Icon & CustomMediaPicker */}
              <div>
                <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase tracking-wider block mb-1.5">
                  Node icon
                </label>
                <CustomMediaPicker
                  showIconPicker={true}
                  showAudioPicker={false}
                  defaultIcon="🌱"
                  currentIconUrl={customEmoji}
                  onSelectIcon={url => setCustomEmoji(url)}
                />
              </div>

              {/* Notes */}
              <div>
                <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase tracking-wider flex items-center gap-1.5">
                  <FileText className="w-3.5 h-3.5 text-[var(--accent-sage)]" />
                  <span>Notes & concrete cues</span>
                </label>
                <textarea
                  value={noteText}
                  onChange={e => setNoteText(e.target.value)}
                  rows={2}
                  placeholder="Key reminders, setup notes, or next small steps..."
                  className="w-full mt-1 p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--accent-sage)] outline-none resize-none"
                />
              </div>

              {/* Link to existing Life System / Practice / Recall / Goal */}
              <div className="p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-2">
                <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase tracking-wider flex items-center gap-1.5">
                  <Link2 className="w-3.5 h-3.5 text-[var(--accent-amber)]" />
                  <span>Link to existing record (read-only reference)</span>
                </label>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  <select
                    value={linkedEntityType}
                    onChange={e => {
                      const nextType = e.target.value as '' | NonNullable<NodeItem['linkedEntityType']>;
                      setLinkedEntityType(nextType);
                      setLinkedEntityId('');
                    }}
                    aria-label="Linked record type"
                    className="min-h-[40px] px-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)]"
                  >
                    <option value="">No linked record</option>
                    <option value="system">Life System</option>
                    <option value="practice">Practice / Habit</option>
                    <option value="recall">Feynman Recall Topic</option>
                    <option value="goal">Goal</option>
                  </select>

                  {linkedEntityType && (
                    <select
                      value={linkedEntityId}
                      onChange={e => setLinkedEntityId(e.target.value)}
                      aria-label="Linked record item"
                      className="min-h-[40px] px-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)]"
                    >
                      <option value="">Select {linkedEntityType}...</option>
                      {linkableOptions.map(opt => (
                        <option key={opt.id} value={opt.id}>
                          {opt.label}
                        </option>
                      ))}
                    </select>
                  )}
                </div>
              </div>

              {/* Mastery Slider */}
              <div>
                <div className="flex items-center justify-between text-[11px] font-bold text-[var(--text-muted)] uppercase tracking-wider">
                  <span>Mastery Level</span>
                  <span className="font-mono text-[var(--accent-amber)] text-xs">Level {sliderLevel} / 10</span>
                </div>
                <input
                  type="range"
                  min="0"
                  max="10"
                  value={sliderLevel}
                  onChange={e => setSliderLevel(parseInt(e.target.value, 10))}
                  className="w-full h-2 mt-1 bg-[var(--surface-sunken)] rounded-lg cursor-pointer accent-[var(--accent)]"
                />
              </div>

              {/* Anchor & Deadline */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                <div>
                  <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase tracking-wider flex items-center gap-1">
                    <Anchor className="w-3 h-3 text-[var(--accent-amber)]" />
                    <span>Trigger / Anchor</span>
                  </label>
                  <input
                    type="text"
                    value={anchorTriggerText}
                    onChange={e => setAnchorTriggerText(e.target.value)}
                    placeholder="After [cue], I will..."
                    className="w-full mt-1 min-h-[40px] px-3 py-1.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--accent-sage)] outline-none"
                  />
                </div>
                <div>
                  <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase tracking-wider flex items-center gap-1">
                    <Clock className="w-3 h-3 text-rose-400" />
                    <span>Target Date</span>
                  </label>
                  <input
                    type="date"
                    value={deadlineText}
                    onChange={e => setDeadlineText(e.target.value)}
                    className="w-full mt-1 min-h-[40px] px-3 py-1.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--accent-sage)] outline-none"
                  />
                </div>
              </div>

              {/* Why Learn */}
              <div>
                <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase tracking-wider flex items-center gap-1.5">
                  <Heart className="w-3.5 h-3.5 text-[var(--accent-sage)]" />
                  <span>Purpose / Why this matters</span>
                </label>
                <textarea
                  value={whyLearnText}
                  onChange={e => setWhyLearnText(e.target.value)}
                  rows={2}
                  placeholder="Why this branch matters in daily life..."
                  className="w-full mt-1 p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--accent-sage)] outline-none resize-none"
                />
              </div>

              {/* Life Benefits */}
              <div>
                <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase tracking-wider flex items-center gap-1.5">
                  <Sparkles className="w-3.5 h-3.5 text-[var(--accent-amber)]" />
                  <span>Expected outcome</span>
                </label>
                <textarea
                  value={lifeBenefitsText}
                  onChange={e => setLifeBenefitsText(e.target.value)}
                  rows={2}
                  placeholder="Concrete difference this makes..."
                  className="w-full mt-1 p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--accent-sage)] outline-none resize-none"
                />
              </div>
            </div>

            <div className="flex items-center justify-end gap-2 pt-3 border-t border-[var(--border-subtle)]">
              <button
                type="button"
                onClick={() => setIsDetailsModalOpen(false)}
                className="min-h-[44px] px-4 py-2 rounded-xl text-xs font-bold text-[var(--text-muted)] hover:bg-[var(--surface-card-warm)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleSaveDetails}
                className="min-h-[44px] px-5 py-2.5 rounded-xl bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white text-xs font-black shadow-md flex items-center gap-1.5"
              >
                <Check className="w-4 h-4" />
                <span>Save details</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
