import React, { useState, useMemo, useRef, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import { NodeItem } from '../../types';
import {
  ZoomIn,
  ZoomOut,
  RotateCcw,
  Sparkles,
  Target,
  Clock,
  Heart,
  Plus,
  Sliders,
  AlertCircle,
  Calendar,
  X,
  Edit3,
  Check,
  ChevronRight,
  Flame,
  Info,
  Maximize2,
  Minimize2,
  Anchor,
  Share2,
  Eye,
  Layers,
  Compass,
  Zap
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import {
  VirtualizedOrbitalCanvas,
  FlatMindMapNode,
  FlatConnection
} from './VirtualizedOrbitalCanvas';

interface RadialNodeLayout {
  id: string;
  name: string;
  emoji: string;
  type: 'center' | 'pillar' | 'skill';
  pillarId: string;
  x: number;
  y: number;
  level: number;
  radius: number;
  angle: number;
  color: string;
  glowColor: string;
  data?: NodeItem;
  parentPos?: { x: number; y: number };
}

export const GlobalMindMapTree: React.FC<{
  onOpenAddSkill?: (pillarId: string) => void;
}> = ({ onOpenAddSkill }) => {
  const { state, setState, showToast } = useApp();

  // View & Transform States
  const [viewMode, setViewMode] = useState<'canvas' | 'radial' | 'tree'>('canvas');
  const [zoomLevel, setZoomLevel] = useState<number>(1);
  const [panOffset, setPanOffset] = useState<{ x: number; y: number }>({ x: 0, y: 0 });
  const [isDragging, setIsDragging] = useState<boolean>(false);
  const [dragStart, setDragStart] = useState<{ x: number; y: number }>({ x: 0, y: 0 });
  const [selectedPillarFilter, setSelectedPillarFilter] = useState<string>('all');
  const [selectedNodeId, setSelectedNodeId] = useState<string | null>(null);
  const [isFullscreen, setIsFullscreen] = useState<boolean>(false);

  // High-performance RAF drag references to eliminate lag & frame drops
  const isDraggingRef = useRef<boolean>(false);
  const dragStartRef = useRef<{ x: number; y: number }>({ x: 0, y: 0 });
  const panOffsetRef = useRef<{ x: number; y: number }>({ x: 0, y: 0 });
  const rafIdRef = useRef<number | null>(null);
  const transformGroupRef = useRef<SVGGElement>(null);

  // Motivation & Metadata Modal Drawer
  const [isMotivationModalOpen, setIsMotivationModalOpen] = useState(false);
  const [editingNode, setEditingNode] = useState<NodeItem | null>(null);
  const [whyLearnText, setWhyLearnText] = useState('');
  const [lifeBenefitsText, setLifeBenefitsText] = useState('');
  const [deadlineText, setDeadlineText] = useState('');
  const [customEmoji, setCustomEmoji] = useState('🌱');
  const [sliderLevel, setSliderLevel] = useState<number>(5);
  const [anchorTriggerText, setAnchorTriggerText] = useState('');

  const svgContainerRef = useRef<HTMLDivElement>(null);

  // Pillars Theme Registry
  const pillarThemeMap: Record<string, { bg: string; border: string; text: string; glow: string; fill: string }> = {
    learn: { bg: '#1E293B', border: '#3B82F6', text: '#60A5FA', glow: 'rgba(59, 130, 246, 0.4)', fill: '#3B82F6' },
    build: { bg: '#292218', border: '#E5A93C', text: '#FBBF24', glow: 'rgba(229, 169, 60, 0.4)', fill: '#E5A93C' },
    body: { bg: '#1A2922', border: '#3D7D62', text: '#34D399', glow: 'rgba(61, 125, 98, 0.4)', fill: '#3D7D62' },
    mind: { bg: '#261F35', border: '#8B5CF6', text: '#A78BFA', glow: 'rgba(139, 92, 246, 0.4)', fill: '#8B5CF6' },
    care: { bg: '#182C29', border: '#14B8A6', text: '#2DD4BF', glow: 'rgba(20, 184, 166, 0.4)', fill: '#14B8A6' },
    faith: { bg: '#2C2518', border: '#F59E0B', text: '#FCD34D', glow: 'rgba(245, 158, 11, 0.4)', fill: '#F59E0B' }
  };

  const rootPillars = useMemo(() => {
    return state.nodes
      .filter(n => n.p === '0' && !n.isArchived)
      .sort((a, b) => {
        if (a.id === 'unassigned') return 1;
        if (b.id === 'unassigned') return -1;
        return (a.order ?? 0) - (b.order ?? 0);
      });
  }, [state.nodes]);

  // Red-Line Deadline calculator
  const calculateDaysRemaining = (deadlineStr?: string) => {
    if (!deadlineStr) return null;
    const deadline = new Date(deadlineStr).getTime();
    const now = new Date().setHours(0, 0, 0, 0);
    return Math.ceil((deadline - now) / (1000 * 60 * 60 * 24));
  };

  // Direct Level Slider Change
  const handleSliderChange = (nodeId: string, newLevel: number) => {
    setState(prev => ({
      ...prev,
      nodes: prev.nodes.map(n =>
        n.id === nodeId ? { ...n, masteryLevel: Math.max(0, Math.min(10, newLevel)) } : n
      )
    }));
    soundManager.playChime('click');
  };

  // Open Drawer for detailed metadata
  const handleOpenMotivationModal = (node: NodeItem) => {
    setEditingNode(node);
    setWhyLearnText(node.whyLearn || '');
    setLifeBenefitsText(node.lifeBenefits || '');
    setDeadlineText(node.targetDeadline || '');
    setCustomEmoji(node.e || '🌱');
    setSliderLevel(node.masteryLevel ?? 5);
    setAnchorTriggerText(node.ifThenAnchor || '');
    setIsMotivationModalOpen(true);
  };

  // Save Motivation & Metadata
  const handleSaveMotivation = () => {
    if (!editingNode) return;
    setState(prev => ({
      ...prev,
      nodes: prev.nodes.map(n =>
        n.id === editingNode.id
          ? {
              ...n,
              whyLearn: whyLearnText.trim() || undefined,
              lifeBenefits: lifeBenefitsText.trim() || undefined,
              targetDeadline: deadlineText.trim() || undefined,
              e: customEmoji,
              masteryLevel: sliderLevel,
              ifThenAnchor: anchorTriggerText.trim() || null
            }
          : n
      )
    }));
    soundManager.playChime('success');
    showToast(`Updated '${editingNode.n}' metadata`);
    setIsMotivationModalOpen(false);
  };

  // Sync panOffsetRef on panOffset change
  useEffect(() => {
    panOffsetRef.current = panOffset;
  }, [panOffset]);

  // High-performance pan interaction handlers with direct transform + RAF throttling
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

  // Calculate Radial Solar Layout
  const radialLayout = useMemo(() => {
    const nodes: RadialNodeLayout[] = [];
    const connections: { from: { x: number; y: number }; to: { x: number; y: number }; color: string; id: string }[] = [];

    // Center Node (Origin: 0, 0)
    const isSinglePillar = selectedPillarFilter !== 'all';
    const focusedPillar = isSinglePillar ? rootPillars.find(p => p.id === selectedPillarFilter) : null;

    if (isSinglePillar && focusedPillar) {
      // SINGLE PILLAR FOCUSED GALAXY: Focused Pillar at center, all child skills orbiting around it in 360°
      const pTheme = pillarThemeMap[focusedPillar.id] || {
        bg: '#1A2922',
        border: '#3D7D62',
        text: '#34D399',
        glow: 'rgba(61, 125, 98, 0.4)',
        fill: '#3D7D62'
      };

      const centerPillarNode: RadialNodeLayout = {
        id: focusedPillar.id,
        name: focusedPillar.n,
        emoji: focusedPillar.e,
        type: 'pillar',
        pillarId: focusedPillar.id,
        x: 0,
        y: 0,
        level: 10,
        radius: 44,
        angle: 0,
        color: pTheme.fill,
        glowColor: pTheme.glow,
        data: focusedPillar
      };
      nodes.push(centerPillarNode);

      const childSkills = state.nodes.filter(n => n.p === focusedPillar.id && !n.isArchived);
      const childCount = childSkills.length;

      if (childCount > 0) {
        const angleStep = (2 * Math.PI) / childCount;
        childSkills.forEach((skill, cIdx) => {
          const sAngle = cIdx * angleStep - Math.PI / 2;
          const mastery = skill.masteryLevel ?? 5;
          // Stagger distance: alternate 220px and 290px so neighboring nodes never overlap
          const dist = 220 + (cIdx % 2) * 60 + (mastery / 10) * 40;
          const sx = Math.cos(sAngle) * dist;
          const sy = Math.sin(sAngle) * dist;

          nodes.push({
            id: skill.id,
            name: skill.n,
            emoji: skill.e,
            type: 'skill',
            pillarId: focusedPillar.id,
            x: sx,
            y: sy,
            level: mastery,
            radius: 28,
            angle: sAngle,
            color: pTheme.fill,
            glowColor: pTheme.glow,
            data: skill,
            parentPos: { x: 0, y: 0 }
          });

          connections.push({
            id: `conn-${focusedPillar.id}-${skill.id}`,
            from: { x: 0, y: 0 },
            to: { x: sx, y: sy },
            color: pTheme.fill
          });
        });
      }
    } else {
      // ALL PILLARS SOLAR SYSTEM: BloomQuest Sun at Center, 6 Pillars at Orbit 1, Staggered Child Skills at Orbit 2 & 3
      const centerNode: RadialNodeLayout = {
        id: 'root-center',
        name: 'BloomQuest',
        emoji: '🪷',
        type: 'center',
        pillarId: 'center',
        x: 0,
        y: 0,
        level: 10,
        radius: 40,
        angle: 0,
        color: '#4A6B53',
        glowColor: 'rgba(74, 107, 83, 0.6)'
      };
      nodes.push(centerNode);

      const activePillarsToRender = rootPillars;
      const pillarCount = activePillarsToRender.length;
      if (pillarCount === 0) return { nodes, connections };

      const pillarRadius = 175; // Distance of pillars from center
      const angleStep = (2 * Math.PI) / pillarCount;

      activePillarsToRender.forEach((pillar, pIdx) => {
        const pAngle = pIdx * angleStep - Math.PI / 2; // Start from top
        const px = Math.cos(pAngle) * pillarRadius;
        const py = Math.sin(pAngle) * pillarRadius;

        const theme = pillarThemeMap[pillar.id] || {
          bg: '#1A2922',
          border: '#3D7D62',
          text: '#34D399',
          glow: 'rgba(61, 125, 98, 0.4)',
          fill: '#3D7D62'
        };

        const pillarLayoutNode: RadialNodeLayout = {
          id: pillar.id,
          name: pillar.n,
          emoji: pillar.e,
          type: 'pillar',
          pillarId: pillar.id,
          x: px,
          y: py,
          level: 5,
          radius: 30,
          angle: pAngle,
          color: theme.fill,
          glowColor: theme.glow,
          data: pillar,
          parentPos: { x: 0, y: 0 }
        };
        nodes.push(pillarLayoutNode);

        // Connection from Center to Pillar
        connections.push({
          id: `conn-center-${pillar.id}`,
          from: { x: 0, y: 0 },
          to: { x: px, y: py },
          color: theme.fill
        });

        // Child Skills radiating outward in pillar's strictly bounded wedge
        const childSkills = state.nodes.filter(n => n.p === pillar.id && !n.isArchived);
        const childCount = childSkills.length;

        if (childCount > 0) {
          // Strictly bound sector to +/- 18 degrees (0.32 rad) so adjacent pillars NEVER collide
          const maxSpread = Math.min(Math.PI * 0.22, (Math.PI * 1.5) / pillarCount);
          const childStep = childCount > 1 ? maxSpread / (childCount - 1) : 0;
          const startChildAngle = pAngle - maxSpread / 2;

          childSkills.forEach((skill, cIdx) => {
            const sAngle = childCount === 1 ? pAngle : startChildAngle + cIdx * childStep;
            const mastery = skill.masteryLevel ?? 5;

            // Staggered Radial Bands: Alternate inner band (270px) and outer band (355px)
            const baseDist = (cIdx % 2 === 0) ? 275 : 360;
            const skillDist = baseDist + (mastery / 10) * 35;
            const sx = Math.cos(sAngle) * skillDist;
            const sy = Math.sin(sAngle) * skillDist;

            const skillLayoutNode: RadialNodeLayout = {
              id: skill.id,
              name: skill.n,
              emoji: skill.e,
              type: 'skill',
              pillarId: pillar.id,
              x: sx,
              y: sy,
              level: mastery,
              radius: 24,
              angle: sAngle,
              color: theme.fill,
              glowColor: theme.glow,
              data: skill,
              parentPos: { x: px, y: py }
            };
            nodes.push(skillLayoutNode);

            // Connection from Pillar to Child Skill
            connections.push({
              id: `conn-${pillar.id}-${skill.id}`,
              from: { x: px, y: py },
              to: { x: sx, y: sy },
              color: theme.fill
            });
          });
        }
      });
    }

    return { nodes, connections };
  }, [rootPillars, state.nodes, selectedPillarFilter]);

  // Selected Node Details
  const selectedNode = useMemo(() => {
    if (!selectedNodeId) return null;
    return state.nodes.find(n => n.id === selectedNodeId) || null;
  }, [selectedNodeId, state.nodes]);

  const selectedNodeDaysRemaining = useMemo(() => {
    if (!selectedNode?.targetDeadline) return null;
    return calculateDaysRemaining(selectedNode.targetDeadline);
  }, [selectedNode]);

  // Zoom controls
  const handleZoom = (delta: number) => {
    setZoomLevel(prev => Math.max(0.4, Math.min(2.2, Number((prev + delta).toFixed(2)))));
    soundManager.playChime('click');
  };

  const handleResetView = () => {
    setZoomLevel(1);
    setPanOffset({ x: 0, y: 0 });
    setSelectedNodeId(null);
    soundManager.playChime('click');
  };

  // Flat indexed structures for lightweight 60 FPS Canvas rendering
  const flatNodes = useMemo<FlatMindMapNode[]>(() => {
    return radialLayout.nodes.map((node, index) => {
      let parentIndex = -1;
      if (node.parentPos) {
        parentIndex = radialLayout.nodes.findIndex(
          p => p.x === node.parentPos?.x && p.y === node.parentPos?.y
        );
      }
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
        data: node.data
      };
    });
  }, [radialLayout.nodes]);

  const flatConnections = useMemo<FlatConnection[]>(() => {
    const nodeIndexMap = new Map<string, number>();
    radialLayout.nodes.forEach((n, idx) => nodeIndexMap.set(n.id, idx));

    return radialLayout.connections.map(c => {
      const fromNode = radialLayout.nodes.find(n => n.x === c.from.x && n.y === c.from.y);
      const toNode = radialLayout.nodes.find(n => n.x === c.to.x && n.y === c.to.y);
      return {
        id: c.id,
        fromIndex: fromNode ? nodeIndexMap.get(fromNode.id) ?? 0 : 0,
        toIndex: toNode ? nodeIndexMap.get(toNode.id) ?? 0 : 0,
        color: c.color
      };
    });
  }, [radialLayout]);

  return (
    <div
      className={`flex flex-col gap-3 transition-all ${
        isFullscreen
          ? 'fixed inset-0 z-50 bg-[#121614] p-4 overflow-hidden h-screen w-screen'
          : 'relative w-full'
      }`}
    >
      {/* 1. Header Toolbar */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 p-3.5 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-xs light:bg-white light:border-[#E5E3DA]">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-2xl bg-[#3D7D62]/20 border border-[#3D7D62]/40 text-[#3D7D62] flex items-center justify-center text-xl font-bold shadow-inner">
            🌌
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E]">
                Global Mind Map & Radial Mastery Hub
              </h3>
              <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#3D7D62]/20 text-[#34D399] font-bold border border-[#3D7D62]/40">
                All Pillars Live
              </span>
            </div>
            <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
              Interactive 60 FPS solar canvas & vector tree with concentric mastery rings and red-line deadlines
            </p>
          </div>
        </div>

        {/* View Controls & Zoom Toolbar */}
        <div className="flex flex-wrap items-center gap-2 w-full sm:w-auto justify-between sm:justify-end">
          {/* Layout Mode Switcher */}
          <div className="flex items-center p-1 rounded-2xl bg-[#242D29] border border-[#384A41]/60 light:bg-[#F7F6F2] light:border-[#E5E3DA]">
            <button
              onClick={() => {
                setViewMode('canvas');
                soundManager.playChime('click');
              }}
              className={`py-1.5 px-3 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all ${
                viewMode === 'canvas'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              <Zap className="w-3.5 h-3.5 text-amber-400" />
              <span>⚡ Canvas (60 FPS)</span>
            </button>
            <button
              onClick={() => {
                setViewMode('radial');
                soundManager.playChime('click');
              }}
              className={`py-1.5 px-3 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all ${
                viewMode === 'radial'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              <Compass className="w-3.5 h-3.5" />
              <span>Radial Orbit</span>
            </button>
            <button
              onClick={() => {
                setViewMode('tree');
                soundManager.playChime('click');
              }}
              className={`py-1.5 px-3 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all ${
                viewMode === 'tree'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              <Layers className="w-3.5 h-3.5" />
              <span>Pillar Cards</span>
            </button>
          </div>

          {/* Zoom Buttons */}
          <div className="flex items-center gap-1 p-1 rounded-2xl bg-[#242D29] border border-[#384A41]/60 light:bg-[#F7F6F2] light:border-[#E5E3DA]">
            <button
              onClick={() => handleZoom(-0.15)}
              className="w-8 h-8 rounded-xl text-[#859A90] hover:text-[#F4F7F4] flex items-center justify-center transition-all"
              title="Zoom Out"
            >
              <ZoomOut className="w-4 h-4" />
            </button>
            <span className="text-[11px] font-mono font-bold text-[#F4F7F4] px-1 light:text-[#1C221E]">
              {Math.round(zoomLevel * 100)}%
            </span>
            <button
              onClick={() => handleZoom(0.15)}
              className="w-8 h-8 rounded-xl text-[#859A90] hover:text-[#F4F7F4] flex items-center justify-center transition-all"
              title="Zoom In"
            >
              <ZoomIn className="w-4 h-4" />
            </button>
            <button
              onClick={handleResetView}
              className="w-8 h-8 rounded-xl text-[#859A90] hover:text-[#F4F7F4] flex items-center justify-center transition-all"
              title="Reset View"
            >
              <RotateCcw className="w-3.5 h-3.5" />
            </button>
            <button
              onClick={() => setIsFullscreen(!isFullscreen)}
              className="w-8 h-8 rounded-xl text-[#859A90] hover:text-[#F4F7F4] flex items-center justify-center transition-all"
              title={isFullscreen ? 'Exit Fullscreen' : 'Fullscreen'}
            >
              {isFullscreen ? <Minimize2 className="w-4 h-4" /> : <Maximize2 className="w-4 h-4" />}
            </button>
          </div>
        </div>
      </div>

      {/* 2. Global Pillar Filter Bar */}
      <div className="flex items-center gap-1.5 p-1 rounded-2xl bg-[#1B211E] border border-[#384A41] overflow-x-auto light:bg-white light:border-[#E5E3DA] scrollbar-none">
        <button
          onClick={() => {
            setSelectedPillarFilter('all');
            soundManager.playChime('click');
          }}
          className={`py-1.5 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
            selectedPillarFilter === 'all'
              ? 'bg-[#3D7D62] text-white shadow-xs'
              : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
          }`}
        >
          🌿 All Pillars Combined
        </button>
        {rootPillars.map(p => (
          <button
            key={p.id}
            onClick={() => {
              setSelectedPillarFilter(p.id);
              soundManager.playChime('click');
            }}
            className={`py-1.5 px-3 rounded-xl text-xs font-bold shrink-0 flex items-center gap-1.5 transition-all ${
              selectedPillarFilter === p.id
                ? 'bg-[#3D7D62] text-white shadow-xs'
                : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
            }`}
          >
            <span>{p.e}</span>
            <span>{p.n}</span>
          </button>
        ))}
      </div>

      {/* 3. Main Visualizer: VIRTUALIZED CANVAS OR SVG OR CARDS */}
      {viewMode === 'canvas' && (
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
          onOpenMetadata={handleOpenMotivationModal}
          isFullscreen={isFullscreen}
        />
      )}

      {viewMode === 'radial' && (
        <div
          ref={svgContainerRef}
          className="relative w-full rounded-3xl bg-[#0D110F] light:bg-[#FAF6EF] border border-[#2B3530] light:border-[#E5E3DA] overflow-hidden select-none touch-none shadow-sm flex items-center justify-center min-h-[580px] sm:min-h-[660px]"
        >
          {/* Radial Canvas Legend & Ring Indicators */}
          <div className="absolute top-4 left-4 z-10 flex flex-col gap-1.5 pointer-events-none bg-[#121614]/80 light:bg-white/90 backdrop-blur-md p-3 rounded-2xl border border-[#384A41]/60 light:border-[#E5E3DA] shadow-sm">
            <span className="text-[10px] font-black text-[#859A90] light:text-[#5C655E] uppercase tracking-wider">
              Concentric Mastery Rings
            </span>
            <div className="flex items-center gap-3 text-[10px] font-semibold">
              <span className="flex items-center gap-1 text-emerald-600 dark:text-slate-400">
                <span className="w-2 h-2 rounded-full border border-dashed border-emerald-500" />
                <span>Novice (0–3)</span>
              </span>
              <span className="flex items-center gap-1 text-cyan-600 dark:text-cyan-400">
                <span className="w-2 h-2 rounded-full border border-dashed border-cyan-500" />
                <span>Practitioner (4–7)</span>
              </span>
              <span className="flex items-center gap-1 text-amber-600 dark:text-amber-400">
                <span className="w-2 h-2 rounded-full border border-dashed border-amber-500" />
                <span>Master (8–10)</span>
              </span>
            </div>
          </div>

          {/* Quick Add Launcher at Top Right */}
          {onOpenAddSkill && (
            <div className="absolute top-4 right-4 z-10 flex items-center gap-2">
              <button
                onClick={() => {
                  soundManager.playChime('click');
                  onOpenAddSkill(selectedPillarFilter !== 'all' ? selectedPillarFilter : 'learn');
                }}
                className="py-2 px-3.5 rounded-2xl bg-[#E5A93C] hover:bg-[#D4982B] text-xs font-black text-[#121413] shadow-lg flex items-center gap-1.5 transition-all"
              >
                <Plus className="w-4 h-4" />
                <span>Add Skill</span>
              </button>
            </div>
          )}

          {/* SVG Canvas with Drag & Zoom */}
          <svg
            viewBox="-550 -550 1100 1100"
            className="w-full h-full cursor-grab active:cursor-grabbing"
            style={{ width: '100%', height: isFullscreen ? 'calc(100vh - 120px)' : '650px' }}
            onPointerDown={handlePointerDown}
            onPointerMove={handlePointerMove}
            onPointerUp={handlePointerUp}
          >
            <defs>
              {/* Radial Center Gradient */}
              <radialGradient id="centerCoreGrad" cx="50%" cy="50%" r="50%">
                <stop offset="0%" stopColor="#4A6B53" stopOpacity="1" />
                <stop offset="70%" stopColor="#36503E" stopOpacity="0.9" />
                <stop offset="100%" stopColor="#1E2E23" stopOpacity="0.8" />
              </radialGradient>
            </defs>

            {/* Transform Group for Pan & Zoom */}
            <g
              ref={transformGroupRef}
              transform={`translate(${panOffset.x}, ${panOffset.y}) scale(${zoomLevel})`}
            >
              {/* Concentric Mastery Orbit Rings */}
              <circle
                cx={0}
                cy={0}
                r={175}
                fill="none"
                stroke="#4A6B53"
                strokeWidth={1.5}
                strokeDasharray="4 4"
                opacity={0.3}
              />
              <circle
                cx={0}
                cy={0}
                r={280}
                fill="none"
                stroke="#06B6D4"
                strokeWidth={1}
                strokeDasharray="5 5"
                opacity={0.25}
              />
              <circle
                cx={0}
                cy={0}
                r={370}
                fill="none"
                stroke="#E5A93C"
                strokeWidth={1}
                strokeDasharray="6 6"
                opacity={0.25}
              />

              {/* Curved Bézier Interconnecting Branches - Optimized without heavy SVG filters */}
              {radialLayout.connections.map(conn => {
                const isHighlighted =
                  selectedNodeId === null ||
                  conn.id.includes(selectedNodeId) ||
                  (selectedNode?.p && conn.id.includes(selectedNode.p));

                // Control points for smooth curved Bézier line radiating outward
                const midX = (conn.from.x + conn.to.x) / 2;
                const midY = (conn.from.y + conn.to.y) / 2;
                const curveFactor = 0.15;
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
                    className="transition-all duration-200"
                  />
                );
              })}

              {/* Nodes Rendering */}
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
                    className="interactive-node cursor-pointer transition-all duration-200"
                    onClick={e => {
                      e.stopPropagation();
                      soundManager.playChime('click');
                      if (node.data) {
                        setSelectedNodeId(node.id);
                      }
                    }}
                  >
                    {/* Node Background Glow */}
                    <circle
                      r={node.radius + (isSelected ? 8 : 4)}
                      fill={node.glowColor}
                      opacity={isSelected ? 0.9 : 0.4}
                      className={isUrgent ? 'animate-pulse' : ''}
                    />

                    {/* Node Main Circle */}
                    <circle
                      r={node.radius}
                      fill={isCenter ? 'url(#centerCoreGrad)' : (state.isDarkMode ? '#1B2420' : '#FFFFFF')}
                      stroke={isSelected ? '#FFFFFF' : node.color}
                      strokeWidth={isSelected ? 3.5 : isPillar ? 2.5 : 2}
                      className="shadow-xl"
                    />

                    {/* Center / Pillar / Skill Content */}
                    <text
                      textAnchor="middle"
                      dy={isCenter ? 9 : 7}
                      fontSize={isCenter ? 24 : isPillar ? 19 : 15}
                      className="select-none pointer-events-none"
                    >
                      {node.emoji}
                    </text>

                    {/* Mastery Level Orbit Ring on Skill Nodes */}
                    {!isCenter && !isPillar && (
                      <circle
                        r={node.radius - 3}
                        fill="none"
                        stroke={node.color}
                        strokeWidth={2}
                        strokeDasharray={`${(node.level / 10) * 140} 150`}
                        strokeLinecap="round"
                        transform="rotate(-90)"
                        opacity={0.8}
                      />
                    )}

                    {/* Node Label with Rounded Glass Pill Background */}
                    <g transform={`translate(0, ${node.radius + 14})`}>
                      <rect
                        x={-Math.min(75, Math.max(30, (node.name.length * 3.6) + 8))}
                        y={-8}
                        width={Math.min(150, Math.max(60, (node.name.length * 7.2) + 16))}
                        height={16}
                        rx={8}
                        fill={state.isDarkMode ? 'rgba(22, 26, 24, 0.88)' : 'rgba(255, 255, 255, 0.94)'}
                        stroke={isSelected ? node.color : (state.isDarkMode ? 'rgba(255, 255, 255, 0.12)' : 'rgba(0, 0, 0, 0.08)')}
                        strokeWidth={isSelected ? 1.5 : 1}
                      />
                      <text
                        textAnchor="middle"
                        dy={3.5}
                        fontSize={isCenter ? 12 : isPillar ? 11 : 9.5}
                        fontWeight={isPillar || isCenter ? 900 : 700}
                        fill={isSelected ? (state.isDarkMode ? '#FFFFFF' : '#0F172A') : (state.isDarkMode ? '#F1F5F9' : '#0F172A')}
                        className="select-none pointer-events-none"
                      >
                        {node.name.length > 20 ? `${node.name.slice(0, 19)}…` : node.name}
                      </text>
                    </g>

                    {/* Level Badge Underneath Skill Nodes */}
                    {!isCenter && !isPillar && (
                      <g transform={`translate(0, ${node.radius + 33})`}>
                        <rect
                          x={-20}
                          y={-6}
                          width={40}
                          height={12}
                          rx={6}
                          fill={state.isDarkMode ? '#141816' : '#FFFFFF'}
                          stroke={node.color}
                          strokeWidth={1}
                        />
                        <text
                          textAnchor="middle"
                          dy={3}
                          fontSize={8}
                          fontFamily="monospace"
                          fontWeight={800}
                          fill={state.isDarkMode ? '#F59E0B' : '#D97706'}
                          className="select-none pointer-events-none"
                        >
                          Lvl {node.level}
                        </text>
                      </g>
                    )}

                    {/* Urgent Red-Line Deadline Warning Dot */}
                    {isUrgent && (
                      <g transform={`translate(${node.radius - 4}, ${-node.radius + 4})`}>
                        <circle r={8} fill="#EF4444" className="animate-ping" opacity={0.6} />
                        <circle r={6} fill="#EF4444" stroke="#FFFFFF" strokeWidth={1.5} />
                        <text
                          textAnchor="middle"
                          dy={3}
                          fontSize={7}
                          fontWeight={900}
                          fill="#FFFFFF"
                          className="select-none pointer-events-none"
                        >
                          !
                        </text>
                      </g>
                    )}
                  </g>
                );
              })}
            </g>
          </svg>

          {/* 4. Interactive Selected Node Floating Inspector Drawer */}
          {selectedNode && (
            <div className="absolute bottom-4 left-4 right-4 sm:left-auto sm:right-4 sm:w-96 z-20 p-4 rounded-3xl bg-[#1B211E]/95 backdrop-blur-xl border border-[#384A41] shadow-2xl flex flex-col gap-3 text-[#F4F7F4] animate-scale-up">
              {/* Card Header */}
              <div className="flex items-center justify-between pb-2 border-b border-[#384A41]/60">
                <div className="flex items-center gap-2.5 min-w-0">
                  <span className="text-2xl shrink-0">{selectedNode.e}</span>
                  <div className="min-w-0">
                    <h4 className="text-xs font-black truncate">{selectedNode.n}</h4>
                    <span className="text-[10px] text-[#859A90] uppercase font-bold tracking-wider">
                      {selectedNode.nature} • {selectedNode.importance}
                    </span>
                  </div>
                </div>

                <button
                  onClick={() => setSelectedNodeId(null)}
                  className="w-7 h-7 rounded-full bg-[#242D29] text-[#859A90] hover:text-[#F4F7F4] flex items-center justify-center shrink-0"
                >
                  <X className="w-3.5 h-3.5" />
                </button>
              </div>

              {/* Red-Line Target Countdown (if present) */}
              {selectedNodeDaysRemaining !== null && (
                <div
                  className={`flex items-center justify-between p-2 rounded-xl border text-[11px] font-bold ${
                    selectedNodeDaysRemaining <= 7
                      ? 'bg-rose-500/15 border-rose-500/40 text-rose-300'
                      : 'bg-amber-500/15 border-amber-500/40 text-amber-300'
                  }`}
                >
                  <div className="flex items-center gap-1.5">
                    <Clock className="w-3.5 h-3.5" />
                    <span>Red-Line Deadline: {selectedNode.targetDeadline}</span>
                  </div>
                  <span className="font-mono">
                    {selectedNodeDaysRemaining < 0
                      ? 'Overdue'
                      : `${selectedNodeDaysRemaining}d remaining`}
                  </span>
                </div>
              )}

              {/* Live 0–10 Mastery Slider */}
              <div className="flex flex-col gap-1.5 p-2.5 rounded-2xl bg-[#242D29] border border-[#384A41]/60">
                <div className="flex items-center justify-between text-xs font-bold">
                  <span className="text-[#859A90] flex items-center gap-1">
                    <Sliders className="w-3.5 h-3.5 text-[#E5A93C]" />
                    <span>Mastery Level</span>
                  </span>
                  <span className="font-mono text-[#E5A93C]">
                    {selectedNode.masteryLevel ?? 5} / 10
                  </span>
                </div>
                <input
                  type="range"
                  min={0}
                  max={10}
                  step={1}
                  value={selectedNode.masteryLevel ?? 5}
                  onChange={e => handleSliderChange(selectedNode.id, parseInt(e.target.value, 10))}
                  className="w-full h-2 rounded-lg bg-[#121614] accent-[#E5A93C] cursor-pointer"
                />
                <div className="flex justify-between text-[9px] text-[#859A90] font-mono">
                  <span>Novice (0)</span>
                  <span>Practitioner (5)</span>
                  <span>Master (10)</span>
                </div>
              </div>

              {/* Motivation Metadata Previews */}
              {selectedNode.whyLearn && (
                <div className="p-2 rounded-xl bg-[#242D29]/70 border border-[#384A41]/50 text-[10px] text-slate-300">
                  <span className="font-bold text-[#34D399] block mb-0.5">Why I Want to Learn This:</span>
                  <p className="italic">"{selectedNode.whyLearn}"</p>
                </div>
              )}

              {selectedNode.lifeBenefits && (
                <div className="p-2 rounded-xl bg-[#242D29]/70 border border-[#384A41]/50 text-[10px] text-slate-300">
                  <span className="font-bold text-[#E5A93C] block mb-0.5">Key Life Benefits:</span>
                  <p className="italic">"{selectedNode.lifeBenefits}"</p>
                </div>
              )}

              {selectedNode.ifThenAnchor && (
                <div className="p-2 rounded-xl bg-[#242D29]/70 border border-[#384A41]/50 text-[10px] text-slate-300 flex items-center gap-1.5">
                  <Anchor className="w-3.5 h-3.5 text-[#E5A93C] shrink-0" />
                  <span>
                    <strong className="text-[#E5A93C]">Anchor:</strong> {selectedNode.ifThenAnchor}
                  </span>
                </div>
              )}

              {/* Quick Action Buttons */}
              <div className="flex items-center justify-end gap-2 pt-1 border-t border-[#384A41]/60">
                <button
                  onClick={() => handleOpenMotivationModal(selectedNode)}
                  className="py-1.5 px-3 rounded-xl bg-[#242D29] hover:bg-[#2F3B35] text-xs font-bold text-[#F4F7F4] flex items-center gap-1.5 transition-all"
                >
                  <Edit3 className="w-3.5 h-3.5 text-[#E5A93C]" />
                  <span>Edit Motivation & Goal</span>
                </button>
              </div>
            </div>
          )}
        </div>
      )}

      {viewMode === 'tree' && (
        /* 5. Alternative View: INTERCONNECTED PILLAR CARDS WITH SLIDERS */
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {rootPillars
            .filter(p => selectedPillarFilter === 'all' || selectedPillarFilter === p.id)
            .map(pillar => {
              const childSkills = state.nodes.filter(n => n.p === pillar.id && !n.isArchived);
              const theme = pillarThemeMap[pillar.id] || {
                bg: '#1A2922',
                border: '#3D7D62',
                text: '#34D399',
                glow: 'rgba(61, 125, 98, 0.3)',
                fill: '#3D7D62'
              };

              return (
                <div
                  key={pillar.id}
                  className="flex flex-col gap-3 p-4 rounded-3xl border transition-all"
                  style={{
                    backgroundColor: state.isDarkMode ? theme.bg : '#FFFFFF',
                    borderColor: state.isDarkMode ? theme.border : `${theme.border}40`,
                    boxShadow: state.isDarkMode ? `0 4px 20px ${theme.glow}` : '0 2px 12px rgba(0, 0, 0, 0.04)'
                  }}
                >
                  {/* Pillar Branch Header */}
                  <div className={`flex items-center justify-between pb-2 border-b ${state.isDarkMode ? 'border-white/10' : 'border-black/5'}`}>
                    <div className="flex items-center gap-2">
                      <span className="text-2xl">{pillar.e}</span>
                      <div>
                        <h4 className="text-xs font-black uppercase tracking-wider" style={{ color: theme.text }}>
                          {pillar.n}
                        </h4>
                        <span className={`text-[10px] ${state.isDarkMode ? 'text-slate-400' : 'text-slate-500'}`}>
                          {childSkills.length} interconnected skills
                        </span>
                      </div>
                    </div>

                    {onOpenAddSkill && (
                      <button
                        onClick={() => onOpenAddSkill(pillar.id)}
                        className={`w-7 h-7 rounded-xl flex items-center justify-center transition-all ${
                          state.isDarkMode
                            ? 'bg-white/10 hover:bg-white/20 text-white'
                            : 'bg-black/5 hover:bg-black/10 text-slate-700'
                        }`}
                        title="Add Skill"
                      >
                        <Plus className="w-3.5 h-3.5" />
                      </button>
                    )}
                  </div>

                  {/* Connected Skills List */}
                  {childSkills.length === 0 ? (
                    <div className={`p-4 rounded-2xl border border-dashed text-center text-xs ${
                      state.isDarkMode ? 'bg-black/20 border-white/10 text-slate-400' : 'bg-black/5 border-black/10 text-slate-500'
                    }`}>
                      No skills attached yet. Tap + to attach first skill.
                    </div>
                  ) : (
                    <div className="space-y-3">
                      {childSkills.map(skill => {
                        const currentLevel = skill.masteryLevel ?? 5;
                        const daysLeft = calculateDaysRemaining(skill.targetDeadline);

                        return (
                          <div
                            key={skill.id}
                            className={`p-3 rounded-2xl border transition-all flex flex-col gap-2 relative overflow-hidden ${
                              state.isDarkMode
                                ? 'bg-black/30 border-white/10 hover:border-white/25'
                                : 'bg-[#FAF9F6] border-[#E5E3DA] hover:border-[#3D7D62]/40 shadow-2xs'
                            }`}
                          >
                            {/* Red-Line Target Deadline Indicator */}
                            {daysLeft !== null && (
                              <div className="flex items-center justify-between pb-1 border-b border-red-500/20">
                                <div className="flex items-center gap-1 text-[10px] font-bold text-rose-500 dark:text-rose-400">
                                  <Clock className="w-3 h-3 text-rose-500" />
                                  <span>Target Deadline:</span>
                                  <span>{skill.targetDeadline}</span>
                                </div>
                                <span
                                  className={`text-[9px] font-mono font-bold px-1.5 py-0.2 rounded-md ${
                                    daysLeft <= 7
                                      ? 'bg-rose-500/30 text-rose-600 dark:text-rose-300 border border-rose-500/40 animate-pulse'
                                      : 'bg-amber-500/20 text-amber-700 dark:text-amber-300'
                                  }`}
                                >
                                  {daysLeft < 0 ? 'Overdue' : `${daysLeft}d remaining`}
                                </span>
                              </div>
                            )}

                            {/* Skill Title & Details */}
                            <div className="flex items-center justify-between">
                              <div className="flex items-center gap-2">
                                <span className="text-xl">{skill.e}</span>
                                <div>
                                  <div className={`text-xs font-bold truncate max-w-[150px] ${
                                    state.isDarkMode ? 'text-white' : 'text-slate-900'
                                  }`}>
                                    {skill.n}
                                  </div>
                                  <span className={`text-[9px] px-1.5 py-0.2 rounded-md uppercase font-bold ${
                                    state.isDarkMode ? 'bg-white/10 text-slate-300' : 'bg-black/5 text-slate-600'
                                  }`}>
                                    {skill.nature} • {skill.importance}
                                  </span>
                                </div>
                              </div>

                              <button
                                onClick={() => handleOpenMotivationModal(skill)}
                                className={`p-1.5 rounded-lg transition-all flex items-center gap-1 text-[10px] font-bold ${
                                  state.isDarkMode
                                    ? 'bg-white/10 hover:bg-white/20 text-slate-300 hover:text-white'
                                    : 'bg-black/5 hover:bg-black/10 text-slate-700'
                                }`}
                                title="Edit Motivation & Goals"
                              >
                                <Edit3 className="w-3 h-3" />
                                <span>Details</span>
                              </button>
                            </div>

                            {/* Interactive Skill Level Slider (0–10) */}
                            <div className={`flex flex-col gap-1 pt-1 border-t ${
                              state.isDarkMode ? 'border-white/10' : 'border-black/5'
                            }`}>
                              <div className="flex items-center justify-between text-[10px]">
                                <span className={`flex items-center gap-1 ${
                                  state.isDarkMode ? 'text-slate-400' : 'text-slate-500'
                                }`}>
                                  <Sliders className="w-3 h-3" />
                                  <span>Mastery Slider:</span>
                                </span>
                                <span className="font-mono font-bold text-amber-600 dark:text-amber-300">
                                  Level {currentLevel} / 10
                                </span>
                              </div>

                              <input
                                type="range"
                                min="0"
                                max="10"
                                step="1"
                                value={currentLevel}
                                onChange={e => handleSliderChange(skill.id, parseInt(e.target.value, 10))}
                                className={`w-full h-1.5 rounded-lg appearance-none cursor-pointer accent-[#E5A93C] ${
                                  state.isDarkMode ? 'bg-black/40' : 'bg-slate-200'
                                }`}
                              />
                            </div>

                            {/* Motivation Highlights (if present) */}
                            {skill.whyLearn && (
                              <div className={`p-2 rounded-xl text-[10px] italic border-l-2 border-[#3D7D62] ${
                                state.isDarkMode ? 'bg-white/5 text-slate-300' : 'bg-black/5 text-slate-600'
                              }`}>
                                "{skill.whyLearn}"
                              </div>
                            )}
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

      {/* 6. Skill Motivation, Target Deadline & Anchor Trigger Modal Drawer */}
      {isMotivationModalOpen && editingNode && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-xs animate-fade-in">
          <div className="w-full max-w-lg rounded-3xl bg-[#1B211E] border border-[#384A41] p-5 shadow-2xl flex flex-col gap-4 light:bg-white light:border-[#E5E3DA] animate-scale-up max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between pb-3 border-b border-[#384A41]/60 light:border-[#E5E3DA]">
              <div className="flex items-center gap-2">
                <span className="text-2xl">{customEmoji}</span>
                <div>
                  <h4 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E]">
                    {editingNode.n}
                  </h4>
                  <span className="text-[10px] text-[#859A90] uppercase tracking-wider font-bold">
                    Motivation Drawer & Target Tracker
                  </span>
                </div>
              </div>
              <button
                onClick={() => setIsMotivationModalOpen(false)}
                className="w-8 h-8 rounded-full bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] flex items-center justify-center"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {/* Form Fields */}
            <div className="space-y-3.5">
              {/* Emoji Selector */}
              <div>
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider">
                  Skill Icon
                </label>
                <div className="flex items-center gap-2 mt-1 flex-wrap">
                  {['🌱', '⚡', '🧠', '💪', '🎯', '🔥', '🧗', '🎨', '🛡️', '📚', '🌊', '🧘'].map(emoji => (
                    <button
                      key={emoji}
                      type="button"
                      onClick={() => setCustomEmoji(emoji)}
                      className={`w-8 h-8 rounded-xl flex items-center justify-center text-lg border transition-all ${
                        customEmoji === emoji
                          ? 'border-[#3D7D62] bg-[#3D7D62]/30 scale-110'
                          : 'border-[#384A41] bg-[#242D29]'
                      }`}
                    >
                      {emoji}
                    </button>
                  ))}
                </div>
              </div>

              {/* Mastery Level Slider */}
              <div>
                <div className="flex items-center justify-between text-[11px] font-bold text-[#859A90] uppercase tracking-wider">
                  <span>Current Mastery Level</span>
                  <span className="font-mono text-[#E5A93C] text-xs">Level {sliderLevel} / 10</span>
                </div>
                <input
                  type="range"
                  min="0"
                  max="10"
                  value={sliderLevel}
                  onChange={e => setSliderLevel(parseInt(e.target.value, 10))}
                  className="w-full h-2 mt-1 bg-[#242D29] rounded-lg appearance-none cursor-pointer accent-[#E5A93C]"
                />
              </div>

              {/* Habit Stacking Anchor Trigger */}
              <div>
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider flex items-center gap-1.5">
                  <Anchor className="w-3.5 h-3.5 text-[#E5A93C]" />
                  <span>Habit Stacking Anchor Trigger</span>
                </label>
                <input
                  type="text"
                  value={anchorTriggerText}
                  onChange={e => setAnchorTriggerText(e.target.value)}
                  placeholder="e.g. After morning coffee, I will..."
                  className="w-full mt-1 px-3 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden light:bg-[#F7F6F2] light:text-[#1C221E]"
                />
              </div>

              {/* Red-Line Target Deadline */}
              <div>
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider flex items-center gap-1.5">
                  <Clock className="w-3.5 h-3.5 text-rose-400" />
                  <span>Target Deadline (Red-Line Countdown)</span>
                </label>
                <input
                  type="date"
                  value={deadlineText}
                  onChange={e => setDeadlineText(e.target.value)}
                  className="w-full mt-1 px-3 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden light:bg-[#F7F6F2] light:text-[#1C221E]"
                />
              </div>

              {/* Why I Want to Learn This */}
              <div>
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider flex items-center gap-1.5">
                  <Heart className="w-3.5 h-3.5 text-[#3D7D62]" />
                  <span>Why I Want to Learn This</span>
                </label>
                <textarea
                  value={whyLearnText}
                  onChange={e => setWhyLearnText(e.target.value)}
                  rows={2}
                  placeholder="The intrinsic emotional reason driving this mastery..."
                  className="w-full mt-1 p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#859A90]/60 focus:border-[#3D7D62] outline-hidden resize-none light:bg-[#F7F6F2] light:text-[#1C221E]"
                />
              </div>

              {/* Key Life Benefits */}
              <div>
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider flex items-center gap-1.5">
                  <Sparkles className="w-3.5 h-3.5 text-[#E5A93C]" />
                  <span>Key Life Benefits & Core Value</span>
                </label>
                <textarea
                  value={lifeBenefitsText}
                  onChange={e => setLifeBenefitsText(e.target.value)}
                  rows={2}
                  placeholder="How this will transform your vitality, career, or character..."
                  className="w-full mt-1 p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#859A90]/60 focus:border-[#3D7D62] outline-hidden resize-none light:bg-[#F7F6F2] light:text-[#1C221E]"
                />
              </div>
            </div>

            {/* Save Buttons */}
            <div className="flex items-center justify-end gap-2 pt-3 border-t border-[#384A41]/60 light:border-[#E5E3DA]">
              <button
                type="button"
                onClick={() => setIsMotivationModalOpen(false)}
                className="px-4 py-2 rounded-xl text-xs font-bold text-[#859A90] hover:bg-[#242D29]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleSaveMotivation}
                className="px-5 py-2.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-black shadow-md flex items-center gap-1.5"
              >
                <Check className="w-4 h-4" />
                <span>Save Metadata</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
