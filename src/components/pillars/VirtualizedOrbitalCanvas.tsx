import React, { useRef, useEffect, useCallback } from 'react';
import { NodeItem } from '../../types';

export interface FlatMindMapNode {
  index: number;
  id: string;
  name: string;
  emoji: string;
  type: 'center' | 'pillar' | 'skill';
  pillarId: string;
  x: number;
  y: number;
  radius: number;
  color: string;
  glowColor: string;
  level: number;
  parentIndex: number;
  data?: NodeItem;
}

export interface FlatConnection {
  id: string;
  fromIndex: number;
  toIndex: number;
  color: string;
}

interface VirtualizedOrbitalCanvasProps {
  nodes: FlatMindMapNode[];
  connections: FlatConnection[];
  zoomLevel: number;
  onZoomChange: (z: number) => void;
  panOffset: { x: number; y: number };
  onPanChange: (p: { x: number; y: number }) => void;
  selectedNodeId: string | null;
  onSelectNode: (node: FlatMindMapNode) => void;
  onOpenMetadata: (nodeItem: NodeItem) => void;
  isFullscreen?: boolean;
  reducedMotion?: boolean;
}

export const VirtualizedOrbitalCanvas: React.FC<VirtualizedOrbitalCanvasProps> = ({
  nodes,
  connections,
  zoomLevel,
  onZoomChange,
  panOffset,
  onPanChange,
  selectedNodeId,
  onSelectNode,
  onOpenMetadata,
  isFullscreen = false,
  reducedMotion = false
}) => {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const containerRef = useRef<HTMLDivElement | null>(null);

  // Drag and Interaction Refs
  const isDraggingRef = useRef(false);
  const dragStartRef = useRef({ x: 0, y: 0 });
  const panRef = useRef(panOffset);
  const zoomRef = useRef(zoomLevel);
  const nodesRef = useRef(nodes);
  const connectionsRef = useRef(connections);
  const selectedNodeIdRef = useRef(selectedNodeId);

  // DOM ref for visible count telemetry without triggering React re-renders inside renderCanvas
  const renderedCountRef = useRef<HTMLSpanElement | null>(null);

  // RAF Throttling for 60 FPS mobile drag & pan
  const rafMoveRef = useRef<number | null>(null);
  const pendingPanRef = useRef<{ x: number; y: number } | null>(null);

  // Pinch-to-zoom tracking for mobile
  const activePointersRef = useRef<Map<number, { x: number; y: number }>>(new Map());
  const initialPinchDistRef = useRef<number | null>(null);
  const initialZoomOnPinchRef = useRef<number>(zoomLevel);

  panRef.current = panOffset;
  zoomRef.current = zoomLevel;
  nodesRef.current = nodes;
  connectionsRef.current = connections;
  selectedNodeIdRef.current = selectedNodeId;

  // Render Loop
  const renderCanvas = useCallback(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d', { alpha: false });
    if (!ctx) return;

    const width = canvas.width;
    const height = canvas.height;
    const zoom = zoomRef.current;
    const pan = panRef.current;
    const dpr = window.devicePixelRatio || 1;

    // Resolve Ink & Ember CSS tokens dynamically so canvas adapts cleanly to Light/Dark & themes
    const rootStyle = getComputedStyle(document.documentElement);
    const readTok = (name: string, fallback: string) => rootStyle.getPropertyValue(name).trim() || fallback;
    const bgCanvas = readTok('--surface-sunken', 'rgb(17, 17, 17)');
    const surfaceColor = readTok('--surface', 'rgb(22, 22, 22)');
    const emberColor = readTok('--ember', 'rgb(228, 87, 46)');
    const emberText = readTok('--ember-text', 'rgb(255, 148, 104)');
    const textColor = readTok('--text', 'rgb(241, 240, 236)');
    const text2Color = readTok('--text-2', 'rgb(154, 152, 147)');
    const catBodyColor = readTok('--cat-body', 'rgb(61, 122, 90)');

    // Clear background with Ink & Ember sunken surface
    ctx.fillStyle = bgCanvas;
    ctx.fillRect(0, 0, width, height);

    ctx.save();
    // Center origin + pan + zoom
    ctx.translate(width / 2 + pan.x * dpr, height / 2 + pan.y * dpr);
    ctx.scale(zoom * dpr, zoom * dpr);

    // Compute Virtualized Viewport Culling Bounds in World Space
    const halfWorldW = width / (2 * zoom * dpr);
    const halfWorldH = height / (2 * zoom * dpr);
    const minX = -pan.x - halfWorldW - 100;
    const maxX = -pan.x + halfWorldW + 100;
    const minY = -pan.y - halfWorldH - 100;
    const maxY = -pan.y + halfWorldH + 100;

    // 1. Draw Concentric Mastery Orbit Rings (Cached & virtualized)
    const orbitRings = [
      { r: 175, stroke: 'rgba(61, 122, 90, 0.25)', label: 'Pillars Orbit' },
      { r: 275, stroke: 'rgba(78, 110, 142, 0.22)', label: 'Inner Mastery Ring (Novice)' },
      { r: 360, stroke: 'rgba(228, 87, 46, 0.20)', label: 'Outer Mastery Ring (Adept)' }
    ];

    orbitRings.forEach(ring => {
      // Check if ring intersects visible box
      if (ring.r >= Math.min(Math.abs(minX), Math.abs(maxX)) - ring.r) {
        ctx.beginPath();
        ctx.arc(0, 0, ring.r, 0, Math.PI * 2);
        ctx.strokeStyle = ring.stroke;
        ctx.setLineDash([4, 6]);
        ctx.lineWidth = 1.2;
        ctx.stroke();
        ctx.setLineDash([]);
      }
    });

    // 2. Draw Connections (skip if both ends outside viewport)
    const currentNodes = nodesRef.current;
    connectionsRef.current.forEach(conn => {
      const fromNode = currentNodes[conn.fromIndex];
      const toNode = currentNodes[conn.toIndex];
      if (!fromNode || !toNode) return;

      const fromVisible =
        fromNode.x >= minX && fromNode.x <= maxX && fromNode.y >= minY && fromNode.y <= maxY;
      const toVisible =
        toNode.x >= minX && toNode.x <= maxX && toNode.y >= minY && toNode.y <= maxY;

      if (!fromVisible && !toVisible) return; // Viewport Culling!

      ctx.beginPath();
      ctx.moveTo(fromNode.x, fromNode.y);
      ctx.lineTo(toNode.x, toNode.y);
      ctx.strokeStyle = conn.color || 'rgba(61, 122, 90, 0.4)';
      ctx.lineWidth = 1.8;
      ctx.stroke();
    });

    // 3. Draw Nodes (Strict Viewport Culling)
    let rendered = 0;
    const currentSelectedId = selectedNodeIdRef.current;

    currentNodes.forEach(node => {
      // Viewport culling test
      if (
        node.x + node.radius < minX ||
        node.x - node.radius > maxX ||
        node.y + node.radius < minY ||
        node.y - node.radius > maxY
      ) {
        return; // Culled out!
      }

      rendered++;
      const isSelected = currentSelectedId === node.id;

      // Crisp selection ring (flat figure-ground, no neon blur)
      if (isSelected) {
        ctx.beginPath();
        ctx.arc(node.x, node.y, node.radius + 5, 0, Math.PI * 2);
        ctx.strokeStyle = emberColor;
        ctx.lineWidth = 2.5;
        ctx.stroke();
      }

      // Outer Node Circle Fill
      ctx.beginPath();
      ctx.arc(node.x, node.y, node.radius, 0, Math.PI * 2);
      ctx.fillStyle = node.color || catBodyColor;
      ctx.fill();

      // Inner Core Fill
      ctx.beginPath();
      ctx.arc(node.x, node.y, node.radius - 2.5, 0, Math.PI * 2);
      ctx.fillStyle = node.type === 'center' ? emberColor : surfaceColor;
      ctx.fill();

      // Emoji/glyph in Center
      ctx.font = `${Math.round(node.radius * 0.9)}px sans-serif`;
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText(node.emoji || '◎', node.x, node.y);

      // Label below node
      const fontSize = Math.max(9, Math.min(12, Math.round(11 / Math.sqrt(zoom))));
      ctx.font = `600 ${fontSize}px system-ui, sans-serif`;
      ctx.textAlign = 'center';
      ctx.textBaseline = 'top';

      // Text background pill for contrast
      const labelText = node.name.length > 16 ? node.name.slice(0, 14) + '…' : node.name;
      const textMetrics = ctx.measureText(labelText);
      const textWidth = textMetrics.width;
      const textHeight = fontSize + 4;
      const textY = node.y + node.radius + 4;

      ctx.fillStyle = surfaceColor;
      ctx.beginPath();
      ctx.roundRect(
        node.x - textWidth / 2 - 4,
        textY,
        textWidth + 8,
        textHeight,
        4
      );
      ctx.fill();

      // Label text
      ctx.fillStyle = isSelected ? emberText : textColor;
      ctx.fillText(labelText, node.x, textY + 2);

      // Mastery Level for skills
      if (node.type === 'skill' && node.level !== undefined) {
        ctx.font = '500 8px monospace';
        ctx.fillStyle = text2Color;
        ctx.fillText(`Lv.${node.level}/10`, node.x, textY + textHeight + 2);
      }
    });

    ctx.restore();
    if (renderedCountRef.current) {
      renderedCountRef.current.textContent = String(rendered);
    }
  }, []);

  // Sync canvas size to container
  useEffect(() => {
    const canvas = canvasRef.current;
    const container = containerRef.current;
    if (!canvas || !container) return;

    const updateSize = () => {
      const rect = container.getBoundingClientRect();
      const dpr = window.devicePixelRatio || 1;
      canvas.width = rect.width * dpr;
      canvas.height = rect.height * dpr;
      canvas.style.width = `${rect.width}px`;
      canvas.style.height = `${rect.height}px`;
      renderCanvas();
    };

    updateSize();
    const observer = new ResizeObserver(updateSize);
    observer.observe(container);
    return () => observer.disconnect();
  }, [renderCanvas]);

  // Re-render when props change
  useEffect(() => {
    renderCanvas();
  }, [nodes, connections, zoomLevel, panOffset, selectedNodeId, renderCanvas]);

  // Clean up any pending RAF on unmount
  useEffect(() => {
    return () => {
      if (rafMoveRef.current !== null) {
        cancelAnimationFrame(rafMoveRef.current);
      }
    };
  }, []);

  // Pointer Interaction Handlers
  const handlePointerDown = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const canvas = canvasRef.current;
    if (!canvas) return;

    try {
      canvas.setPointerCapture(e.pointerId);
    } catch {
      // Fallback
    }

    activePointersRef.current.set(e.pointerId, { x: e.clientX, y: e.clientY });

    // Handle Multi-touch Pinch
    if (activePointersRef.current.size === 2) {
      const pts = Array.from(activePointersRef.current.values());
      initialPinchDistRef.current = Math.hypot(pts[0].x - pts[1].x, pts[0].y - pts[1].y);
      initialZoomOnPinchRef.current = zoomRef.current;
      return;
    }

    const rect = canvas.getBoundingClientRect();
    const dpr = window.devicePixelRatio || 1;
    const zoom = zoomRef.current;
    const pan = panRef.current;

    // Convert click client coordinates to world coordinates
    const worldX = (e.clientX - rect.left - rect.width / 2) / zoom - pan.x;
    const worldY = (e.clientY - rect.top - rect.height / 2) / zoom - pan.y;

    // Hit-test nodes (reverse order: top-most first)
    const currentNodes = nodesRef.current;
    let hitNode: FlatMindMapNode | null = null;
    for (let i = currentNodes.length - 1; i >= 0; i--) {
      const node = currentNodes[i];
      const dist = Math.hypot(worldX - node.x, worldY - node.y);
      if (dist <= node.radius + 8) {
        hitNode = node;
        break;
      }
    }

    if (hitNode) {
      onSelectNode(hitNode);
      if (hitNode.data) {
        onOpenMetadata(hitNode.data);
      }
      return;
    }

    // Otherwise initiate pan drag
    isDraggingRef.current = true;
    dragStartRef.current = {
      x: e.clientX - pan.x * zoom,
      y: e.clientY - pan.y * zoom
    };
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLCanvasElement>) => {
    activePointersRef.current.set(e.pointerId, { x: e.clientX, y: e.clientY });

    // Pinch Zoom Handling
    if (activePointersRef.current.size === 2 && initialPinchDistRef.current) {
      const pts = Array.from(activePointersRef.current.values());
      const currentDist = Math.hypot(pts[0].x - pts[1].x, pts[0].y - pts[1].y);
      const ratio = currentDist / initialPinchDistRef.current;
      const nextZoom = Math.min(2.5, Math.max(0.35, initialZoomOnPinchRef.current * ratio));
      onZoomChange(nextZoom);
      return;
    }

    if (!isDraggingRef.current) return;

    const zoom = zoomRef.current;
    const nextPanX = (e.clientX - dragStartRef.current.x) / zoom;
    const nextPanY = (e.clientY - dragStartRef.current.y) / zoom;
    pendingPanRef.current = { x: nextPanX, y: nextPanY };

    if (rafMoveRef.current === null) {
      rafMoveRef.current = requestAnimationFrame(() => {
        if (pendingPanRef.current) {
          onPanChange(pendingPanRef.current);
        }
        rafMoveRef.current = null;
      });
    }
  };

  const handlePointerUp = (e: React.PointerEvent<HTMLCanvasElement>) => {
    activePointersRef.current.delete(e.pointerId);
    if (activePointersRef.current.size < 2) {
      initialPinchDistRef.current = null;
    }

    if (isDraggingRef.current) {
      isDraggingRef.current = false;
      if (rafMoveRef.current !== null) {
        cancelAnimationFrame(rafMoveRef.current);
        rafMoveRef.current = null;
      }
      if (pendingPanRef.current) {
        onPanChange(pendingPanRef.current);
        pendingPanRef.current = null;
      }
    }

    const canvas = canvasRef.current;
    if (canvas) {
      try {
        canvas.releasePointerCapture(e.pointerId);
      } catch {
        // Fallback
      }
    }
  };

  // Wheel zoom
  const handleWheel = (e: React.WheelEvent<HTMLCanvasElement>) => {
    e.preventDefault();
    const delta = e.deltaY > 0 ? -0.1 : 0.1;
    const nextZoom = Math.min(2.5, Math.max(0.35, zoomRef.current + delta));
    onZoomChange(nextZoom);
  };

  return (
    <div
      ref={containerRef}
      className="relative w-full rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)] overflow-hidden select-none touch-none flex items-center justify-center"
      style={{ height: isFullscreen ? 'calc(100vh - 120px)' : 'clamp(380px, 52vh, 520px)' }}
    >
      {/* 60 FPS Virtualized Status Overlay */}
      <div className="absolute top-3 left-3 z-10 flex flex-col gap-0.5 pointer-events-none bg-[var(--surface-raised)] px-2.5 py-2 rounded-xl border border-[var(--line)] text-[10px] text-[var(--text-2)] font-mono tabular-nums">
        <div className="flex items-center gap-1.5 font-medium text-[var(--text)]">
          <span className="w-2 h-2 rounded-full bg-[var(--ember)]" />
          <span>Visual Map ({nodes.length} nodes)</span>
        </div>
        <div className="flex items-center gap-2 text-[10px] text-[var(--text-3)]">
          <span>Visible: <span ref={renderedCountRef}>0</span> / {nodes.length}</span>
        </div>
      </div>

      <canvas
        ref={canvasRef}
        data-testid="mindmap-canvas"
        aria-label="Interactive Mind Map Canvas"
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerUp}
        onPointerCancel={handlePointerUp}
        onWheel={handleWheel}
        className="w-full h-full cursor-grab active:cursor-grabbing touch-none"
      />
    </div>
  );
};
