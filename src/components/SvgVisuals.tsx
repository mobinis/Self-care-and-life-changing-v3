import React, { useEffect, useState } from 'react';
import { addDays, parseTimeToMinutes, todayStr } from '../engines/scienceAndSky';
import type {
  CircadianPhaseId,
  CompoundingMetric,
  EventRecord,
  NodeItem,
  SkyHorizonBand,
  TimeBlockTask,
  TransformationDomain,
} from '../types';

export function bandCssColor(id: CircadianPhaseId): string {
  switch (id) {
    case 'dawn_wake':
      return 'var(--sky-dawn)';
    case 'cortisol_peak':
      return 'var(--sky-peak)';
    case 'flow_band':
      return 'var(--sky-flow)';
    case 'thermal_dip':
      return 'var(--sky-dip)';
    case 'caffeine_cutoff':
      return 'var(--sky-dusk)';
    case 'melatonin_gate':
    case 'sleep_rest':
      return 'var(--sky-night)';
  }
}

export const SolarDialSvg: React.FC<{
  bands: SkyHorizonBand[];
  blocks: TimeBlockTask[];
  nowMinutes: number;
  selectedBlockId?: string | null;
  onSelectBlock?: (block: TimeBlockTask) => void;
}> = ({ bands, blocks, nowMinutes, selectedBlockId, onSelectBlock }) => {
  const size = 280;
  const cx = size / 2;
  const cy = size / 2;
  const outerR = 114;
  const innerR = 76;

  const minToRad = (min: number) => ((min / 1440) * Math.PI * 2) - Math.PI / 2;

  const arcPath = (startMin: number, endMin: number, r: number) => {
    const a1 = minToRad(startMin);
    const a2 = minToRad(Math.max(startMin + 12, endMin));
    const x1 = cx + Math.cos(a1) * r;
    const y1 = cy + Math.sin(a1) * r;
    const x2 = cx + Math.cos(a2) * r;
    const y2 = cy + Math.sin(a2) * r;
    const largeArc = a2 - a1 > Math.PI ? 1 : 0;
    return `M ${x1.toFixed(1)} ${y1.toFixed(1)} A ${r} ${r} 0 ${largeArc} 1 ${x2.toFixed(1)} ${y2.toFixed(1)}`;
  };

  const nowAngle = minToRad(nowMinutes);
  const handX = cx + Math.cos(nowAngle) * (outerR + 6);
  const handY = cy + Math.sin(nowAngle) * (outerR + 6);

  const scheduled = blocks.filter((b) => b.inTimeline && b.status !== 'skipped' && b.scheduledTime);
  const selected = scheduled.find((b) => b.id === selectedBlockId) ?? scheduled[0];

  return (
    <div className="flex flex-col items-center gap-3">
      <svg viewBox={`0 0 ${size} ${size}`} className="h-64 w-64 select-none overflow-visible">
        {/* Background 24h dial track */}
        <circle cx={cx} cy={cy} r={outerR} fill="none" stroke="var(--line)" strokeWidth="18" />
        <circle cx={cx} cy={cy} r={innerR} fill="none" stroke="var(--line)" strokeWidth="1" strokeDasharray="3 3" />

        {/* Circadian sky arcs */}
        {bands.map((band) => (
          <path
            key={band.id}
            d={arcPath(band.startMinute, band.endMinute, outerR)}
            fill="none"
            stroke={bandCssColor(band.id)}
            strokeWidth="16"
            strokeLinecap="butt"
          />
        ))}

        {/* Hour ticks */}
        {[0, 360, 720, 1080].map((m) => {
          const a = minToRad(m);
          const lx = cx + Math.cos(a) * (outerR + 18);
          const ly = cy + Math.sin(a) * (outerR + 18);
          const label = m === 0 ? '00h' : m === 360 ? '06h' : m === 720 ? '12h' : '18h';
          return (
            <text
              key={m}
              x={lx}
              y={ly}
              textAnchor="middle"
              dominantBaseline="middle"
              fill="var(--text-3)"
              fontSize="10"
              className="font-mono-num"
            >
              {label}
            </text>
          );
        })}

        {/* Scheduled blocks as clickable inner orbital arcs */}
        {scheduled.map((blk) => {
          const s = parseTimeToMinutes(blk.scheduledTime);
          const e = s + Math.max(20, blk.estimatedDurationMinutes);
          const isSel = selected?.id === blk.id;
          const color = blk.completed
            ? 'var(--ok)'
            : blk.status === 'inProgress' || isSel
            ? 'var(--ember)'
            : 'var(--primary)';
          return (
            <path
              key={blk.id}
              d={arcPath(s, e, (outerR + innerR) / 2 - 3)}
              fill="none"
              stroke={color}
              strokeWidth={isSel ? 13 : 10}
              strokeLinecap="round"
              className="cursor-pointer transition-all hover:opacity-85"
              onClick={() => onSelectBlock?.(blk)}
            >
              <title>{`${blk.scheduledTime} · ${blk.title} (${blk.estimatedDurationMinutes}m)`}</title>
            </path>
          );
        })}

        {/* Live current clock needle */}
        <line
          x1={cx}
          y1={cy}
          x2={handX}
          y2={handY}
          stroke="var(--ember)"
          strokeWidth="2"
          strokeLinecap="round"
        />
        <circle cx={cx} cy={cy} r="5" fill="var(--ember)" />

        {/* Center Dial Label */}
        <text
          x={cx}
          y={cy - 18}
          textAnchor="middle"
          fill="var(--text-3)"
          fontSize="9"
          fontWeight="600"
        >
          24H SKY DIAL
        </text>
        <text
          x={cx}
          y={cy + 24}
          textAnchor="middle"
          fill="var(--text)"
          fontSize="12"
          fontWeight="700"
          className="font-mono-num"
        >
          {scheduled.length} blocks
        </text>
      </svg>

      {selected && (
        <div className="cairn-sunken flex w-full items-center justify-between gap-2 px-3 py-2 text-xs">
          <div className="min-w-0">
            <p className="truncate font-semibold text-[var(--text)]">{selected.title}</p>
            <p className="font-mono-num text-[11px] text-[var(--text-2)]">
              {selected.scheduledTime} · {selected.estimatedDurationMinutes}m · {selected.energy} focus
            </p>
          </div>
          <span className="shrink-0 rounded-md border border-[var(--line)] bg-[var(--surface)] px-2 py-0.5 font-mono-num text-[10px] font-semibold text-[var(--ember-text)]">
            {selected.completed ? 'Done' : selected.status}
          </span>
        </div>
      )}
    </div>
  );
};

export const MindMapGraphSvg: React.FC<{
  nodes: NodeItem[];
  selectedNodeId: string | null;
  onSelectNode: (id: string) => void;
}> = ({ nodes, selectedNodeId, onSelectNode }) => {
  const pillars = nodes.filter((n) => n.nature === 'pillar' && !n.archived);
  const cx = 180;
  const cy = 150;
  const pillarR = 74;
  const childR = 128;

  const placedPillars = pillars.map((p, idx) => {
    const angle = (Math.PI * 2 * idx) / Math.max(1, pillars.length) - Math.PI / 2;
    return {
      node: p,
      angle,
      x: cx + Math.cos(angle) * pillarR,
      y: cy + Math.sin(angle) * pillarR,
    };
  });

  const childPlacements: Array<{ node: NodeItem; x: number; y: number; px: number; py: number }> = [];
  placedPillars.forEach((pp) => {
    const kids = nodes.filter((n) => n.p === pp.node.id && !n.archived);
    const spread = Math.min(0.65, kids.length * 0.28);
    kids.forEach((kid, kIdx) => {
      const offset = kids.length <= 1 ? 0 : -spread / 2 + (kIdx / (kids.length - 1)) * spread;
      const a = pp.angle + offset;
      childPlacements.push({
        node: kid,
        x: cx + Math.cos(a) * childR,
        y: cy + Math.sin(a) * childR,
        px: pp.x,
        py: pp.y,
      });
    });
  });

  return (
    <svg
      viewBox="0 0 360 300"
      className="h-64 w-full select-none rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]"
      role="img"
      aria-label="Interactive Mind Map graph"
    >
      {/* Links from Center -> Pillars */}
      {placedPillars.map((pp) => (
        <line
          key={`l_root_${pp.node.id}`}
          x1={cx}
          y1={cy}
          x2={pp.x}
          y2={pp.y}
          stroke="var(--line-strong)"
          strokeWidth={1.6}
        />
      ))}

      {/* Links from Pillars -> Children */}
      {childPlacements.map((cp) => (
        <line
          key={`l_${cp.node.id}`}
          x1={cp.px}
          y1={cp.py}
          x2={cp.x}
          y2={cp.y}
          stroke={selectedNodeId === cp.node.id ? 'var(--ember)' : 'var(--line-strong)'}
          strokeWidth={selectedNodeId === cp.node.id ? 2 : 1.2}
          strokeDasharray={cp.node.nature === 'skill' ? '3 2' : undefined}
        />
      ))}

      {/* Center Core Node */}
      <g>
        <circle cx={cx} cy={cy} r={22} fill="var(--primary)" />
        <text x={cx} y={cy + 3} textAnchor="middle" fill="var(--on-primary)" fontSize="10" fontWeight="700">
          Cairn
        </text>
      </g>

      {/* Pillar Nodes */}
      {placedPillars.map((pp) => {
        const active = selectedNodeId === pp.node.id;
        return (
          <g key={pp.node.id} className="cursor-pointer" onClick={() => onSelectNode(pp.node.id)}>
            <circle
              cx={pp.x}
              cy={pp.y}
              r={active ? 19 : 17}
              fill={active ? 'var(--ember-soft)' : 'var(--surface)'}
              stroke={active ? 'var(--ember)' : 'var(--line-strong)'}
              strokeWidth={active ? 2.2 : 1.3}
            />
            <text x={pp.x} y={pp.y + 3} textAnchor="middle" fontSize="12">
              {pp.node.e}
            </text>
            <text
              x={pp.x}
              y={pp.y + 27}
              textAnchor="middle"
              fill={active ? 'var(--ember-text)' : 'var(--text)'}
              fontSize="9"
              fontWeight="600"
            >
              {pp.node.n.split(' ')[0]}
            </text>
          </g>
        );
      })}

      {/* Child Habit & Skill Nodes */}
      {childPlacements.map((cp) => {
        const active = selectedNodeId === cp.node.id;
        return (
          <g key={cp.node.id} className="cursor-pointer" onClick={() => onSelectNode(cp.node.id)}>
            <circle
              cx={cp.x}
              cy={cp.y}
              r={active ? 14 : 11.5}
              fill={active ? 'var(--ember)' : cp.node.nature === 'habit' ? 'var(--surface)' : 'var(--surface-raised)'}
              stroke={active ? 'var(--ember)' : cp.node.nature === 'habit' ? 'var(--ok)' : 'var(--primary)'}
              strokeWidth={active ? 2 : 1.3}
            />
            <text x={cp.x} y={cp.y + 3.5} textAnchor="middle" fontSize="10">
              {cp.node.e}
            </text>
          </g>
        );
      })}
    </svg>
  );
};

export const UrgeWaveCanvas: React.FC<{
  secondsLeft: number;
  running: boolean;
}> = ({ secondsLeft, running }) => {
  const [phase, setPhase] = useState(0);

  useEffect(() => {
    const id = setInterval(() => {
      setPhase((p) => p + (running ? 0.16 : 0.06));
    }, 50);
    return () => clearInterval(id);
  }, [running]);

  const progress = (600 - secondsLeft) / 600;
  const amp = 16 * (0.7 + Math.sin(progress * Math.PI) * 0.65);
  const points: string[] = [];
  for (let x = 0; x <= 320; x += 6) {
    const y = 36 + Math.sin(x * 0.032 + phase) * amp * Math.cos(phase * 0.3);
    points.push(`${x === 0 ? 'M' : 'L'} ${x} ${y.toFixed(1)}`);
  }

  return (
    <svg viewBox="0 0 320 72" className="h-20 w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]">
      <path d={points.join(' ')} fill="none" stroke="var(--ember)" strokeWidth="2.8" strokeLinecap="round" />
    </svg>
  );
};

export const LifeWheelRadar: React.FC<{
  domains: TransformationDomain[];
  selectedDomainId?: string;
  onSelectDomain?: (id: string) => void;
}> = ({ domains, selectedDomainId, onSelectDomain }) => {
  if (domains.length === 0) return null;
  const size = 250;
  const cx = size / 2;
  const cy = size / 2;
  const radius = 84;
  const count = domains.length;

  const pointAt = (idx: number, score0to10: number) => {
    const angle = (Math.PI * 2 * idx) / count - Math.PI / 2;
    const r = (Math.max(0, Math.min(10, score0to10)) / 10) * radius;
    return {
      x: cx + Math.cos(angle) * r,
      y: cy + Math.sin(angle) * r,
      lx: cx + Math.cos(angle) * (radius + 21),
      ly: cy + Math.sin(angle) * (radius + 21),
    };
  };

  const currentPoly = domains
    .map((d, i) => {
      const p = pointAt(i, d.baseline.currentScore);
      return `${p.x.toFixed(1)},${p.y.toFixed(1)}`;
    })
    .join(' ');

  const targetPoly = domains
    .map((d, i) => {
      const p = pointAt(i, d.baseline.targetScore);
      return `${p.x.toFixed(1)},${p.y.toFixed(1)}`;
    })
    .join(' ');

  return (
    <svg
      viewBox={`0 0 ${size} ${size}`}
      className="mx-auto h-56 w-full max-w-[260px] select-none overflow-visible"
      role="img"
      aria-label="Life Domains 0 to 10 scorecard wheel"
    >
      {[2, 4, 6, 8, 10].map((ring) => {
        const ringPoly = domains
          .map((_, i) => {
            const p = pointAt(i, ring);
            return `${p.x.toFixed(1)},${p.y.toFixed(1)}`;
          })
          .join(' ');
        return (
          <polygon
            key={ring}
            points={ringPoly}
            fill="none"
            stroke="var(--line)"
            strokeWidth={ring === 10 ? 1.2 : 0.8}
          />
        );
      })}

      {domains.map((d, i) => {
        const outer = pointAt(i, 10);
        return (
          <line
            key={d.id}
            x1={cx}
            y1={cy}
            x2={outer.x}
            y2={outer.y}
            stroke="var(--line)"
            strokeWidth={0.8}
          />
        );
      })}

      <polygon
        points={targetPoly}
        fill="none"
        stroke="var(--text-3)"
        strokeWidth={1.5}
        strokeDasharray="4 3"
      />

      <polygon
        points={currentPoly}
        fill="var(--ember)"
        fillOpacity={0.18}
        stroke="var(--ember)"
        strokeWidth={2}
      />

      {domains.map((d, i) => {
        const cur = pointAt(i, d.baseline.currentScore);
        const isSel = selectedDomainId === d.id;
        return (
          <g
            key={d.id}
            className="cursor-pointer"
            onClick={() => onSelectDomain?.(d.id)}
          >
            <circle
              cx={cur.x}
              cy={cur.y}
              r={isSel ? 5.5 : 4}
              fill={isSel ? 'var(--primary)' : 'var(--ember)'}
              stroke="var(--surface)"
              strokeWidth={1.5}
            />
            <text
              x={cur.lx}
              y={cur.ly}
              textAnchor="middle"
              dominantBaseline="middle"
              fill={isSel ? 'var(--ember-text)' : 'var(--text-2)'}
              fontSize="10"
              fontWeight={isSel ? 700 : 500}
            >
              {d.name.split(' ')[0]}
            </text>
          </g>
        );
      })}
    </svg>
  );
};

export const CompoundingCurveChart: React.FC<{ metric: CompoundingMetric }> = ({ metric }) => {
  const pts = metric.cumulativeHistory.slice(-14);
  const width = 260;
  const height = 84;
  const pad = 8;
  const maxY = Math.max(metric.targetValue, ...pts.map((p) => p.value), 1);

  const coords =
    pts.length >= 2
      ? pts.map((p, idx) => {
          const x = pad + (idx / (pts.length - 1)) * (width - pad * 2);
          const y = height - pad - (p.value / maxY) * (height - pad * 2);
          return { x, y, val: p.value, date: p.date };
        })
      : pts.length === 1
      ? [
          { x: pad, y: height - pad, val: 0, date: 'Start' },
          {
            x: width - pad,
            y: height - pad - (pts[0].value / maxY) * (height - pad * 2),
            val: pts[0].value,
            date: pts[0].date,
          },
        ]
      : [
          { x: pad, y: height - pad, val: 0, date: 'Start' },
          { x: width - pad, y: height - pad, val: 0, date: 'Today' },
        ];

  const pathD = coords.map((c, i) => `${i === 0 ? 'M' : 'L'} ${c.x.toFixed(1)} ${c.y.toFixed(1)}`).join(' ');
  const areaD = `${pathD} L ${coords[coords.length - 1].x.toFixed(1)} ${height - pad} L ${coords[0].x.toFixed(1)} ${
    height - pad
  } Z`;

  return (
    <svg viewBox={`0 0 ${width} ${height}`} className="h-20 w-full">
      <line
        x1={pad}
        y1={pad}
        x2={width - pad}
        y2={pad}
        stroke="var(--line)"
        strokeDasharray="3 3"
        strokeWidth={1}
      />
      <path d={areaD} fill="var(--ember)" fillOpacity={0.14} />
      <path d={pathD} fill="none" stroke="var(--ember)" strokeWidth={2.2} strokeLinecap="round" />
      {coords.map((c, idx) => (
        <circle key={idx} cx={c.x} cy={c.y} r={2.8} fill="var(--ember)" />
      ))}
    </svg>
  );
};

export const ActivityHeatmap14w: React.FC<{ events: EventRecord[] }> = ({ events }) => {
  const today = todayStr();
  const start = addDays(today, -97);
  const byDay = new Map<string, number>();
  for (const e of events) {
    byDay.set(e.d, (byDay.get(e.d) ?? 0) + Math.max(1, e.c));
  }

  const cells: { date: string; count: number }[] = [];
  for (let i = 0; i < 98; i++) {
    const d = addDays(start, i);
    cells.push({ date: d, count: byDay.get(d) ?? 0 });
  }

  const weeks: typeof cells[] = [];
  for (let w = 0; w < 14; w++) {
    weeks.push(cells.slice(w * 7, w * 7 + 7));
  }

  return (
    <div className="space-y-2">
      <div className="grid grid-cols-14 gap-1">
        {weeks.map((week, wIdx) => (
          <div key={wIdx} className="grid grid-rows-7 gap-1">
            {week.map((cell) => {
              const opacity =
                cell.count === 0
                  ? 0
                  : cell.count === 1
                  ? 0.28
                  : cell.count === 2
                  ? 0.55
                  : cell.count === 3
                  ? 0.78
                  : 1;
              return (
                <div
                  key={cell.date}
                  title={`${cell.date}: ${cell.count} logged action${cell.count === 1 ? '' : 's'}`}
                  style={{
                    backgroundColor: cell.count === 0 ? 'var(--surface-sunken)' : 'var(--ember)',
                    opacity: cell.count === 0 ? 1 : opacity,
                  }}
                  className="aspect-square w-full rounded-[2px] border border-[var(--line)]/50"
                />
              );
            })}
          </div>
        ))}
      </div>
      <div className="flex items-center justify-between text-[11px] font-mono-num text-[var(--text-3)]">
        <span>{start}</span>
        <span>14-Week Consistency</span>
        <span>{today}</span>
      </div>
    </div>
  );
};

export const FocusTimerRing: React.FC<{
  remainingSeconds: number;
  plannedMinutes: number;
  phase: 'work' | 'rest' | 'paused';
}> = ({ remainingSeconds, plannedMinutes, phase }) => {
  const totalSecs = Math.max(60, plannedMinutes * 60);
  const progress = Math.max(0, Math.min(1, remainingSeconds / totalSecs));
  const r = 64;
  const circ = 2 * Math.PI * r;
  const offset = circ * (1 - progress);
  const mins = Math.floor(remainingSeconds / 60);
  const secs = remainingSeconds % 60;

  return (
    <div className="relative flex h-40 w-40 items-center justify-center">
      <svg viewBox="0 0 152 152" className="h-40 w-40 -rotate-90">
        <circle cx="76" cy="76" r={r} fill="none" stroke="var(--line)" strokeWidth="8" />
        <circle
          cx="76"
          cy="76"
          r={r}
          fill="none"
          stroke={phase === 'rest' ? 'var(--ok)' : phase === 'paused' ? 'var(--warn)' : 'var(--ember)'}
          strokeWidth="8"
          strokeLinecap="round"
          strokeDasharray={circ}
          strokeDashoffset={offset}
          className="transition-[stroke-dashoffset] duration-500"
        />
      </svg>
      <div className="absolute flex flex-col items-center text-center">
        <span className="font-mono-num text-3xl font-bold tracking-tight text-[var(--text)]">
          {String(mins).padStart(2, '0')}:{String(secs).padStart(2, '0')}
        </span>
        <span className="mt-0.5 text-[10px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
          {phase === 'rest' ? 'Rest & Breath' : phase === 'paused' ? 'Paused' : 'In Focus'}
        </span>
      </div>
    </div>
  );
};
