import React, { useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import { Compass, Sparkles, TrendingUp, AlertTriangle } from 'lucide-react';

export const PillarBalanceRadarChart: React.FC = () => {
  const { state } = useApp();

  // Compute live scores (0 to 100) across 4 pillars: Learn, Build, Body, Mind
  const pillarScores = useMemo(() => {
    const oneWeekAgo = Date.now() - 7 * 24 * 60 * 60 * 1000;

    // 1. Learn Score: Reading sessions + learnStack + recall reviews
    const recentReading = (state.readingSessions || []).filter(r => r.timestamp >= oneWeekAgo).length;
    const learnItems = (state.learnStack || []).length;
    const learnScore = Math.min(100, Math.max(30, (recentReading * 15) + (learnItems * 8)));

    // 2. Build Score: Roadmap goals + time blocks scheduled
    const completedRoadmap = (state.roadmapSteps || []).filter(s => s.isCompleted).length;
    const buildScore = Math.min(100, Math.max(25, 40 + (completedRoadmap * 10)));

    // 3. Body Score: Calisthenics sessions + workout volume
    const recentWorkouts = (state.workoutSessions || []).filter(w => w.timestamp >= oneWeekAgo);
    let totalSets = 0;
    recentWorkouts.forEach(w => {
      (w.exercises || []).forEach(e => {
        totalSets += (e.sets || []).filter(s => s.isCompleted).length;
      });
    });
    const bodyScore = Math.min(100, Math.max(20, (recentWorkouts.length * 20) + (totalSets * 4)));

    // 4. Mind Score: Journal entries + urges surfed + virtues checked
    const recentJournals = (state.jr || []).length;
    const recentUrges = (state.urges || []).length;
    const recentVirtues = (state.virtueRecords || []).length;
    const mindScore = Math.min(100, Math.max(35, (recentJournals * 12) + (recentUrges * 15) + (recentVirtues * 10)));

    return {
      learn: learnScore,
      build: buildScore,
      body: bodyScore,
      mind: mindScore
    };
  }, [state.readingSessions, state.learnStack, state.roadmapSteps, state.workoutSessions, state.jr, state.urges, state.virtueRecords]);

  // Center coordinate: (120, 120), radius: 80
  const cx = 120;
  const cy = 120;
  const r = 80;

  // Vertex points:
  // Top: Learn (0 deg / -90 deg from horizontal) -> (cx, cy - r * (learn/100))
  // Right: Build (90 deg) -> (cx + r * (build/100), cy)
  // Bottom: Body (180 deg) -> (cx, cy + r * (body/100))
  // Left: Mind (270 deg) -> (cx - r * (mind/100), cy)
  const pLearn = { x: cx, y: cy - (r * pillarScores.learn) / 100 };
  const pBuild = { x: cx + (r * pillarScores.build) / 100, y: cy };
  const pBody = { x: cx, y: cy + (r * pillarScores.body) / 100 };
  const pMind = { x: cx - (r * pillarScores.mind) / 100, y: cy };

  const polygonPoints = `${pLearn.x},${pLearn.y} ${pBuild.x},${pBuild.y} ${pBody.x},${pBody.y} ${pMind.x},${pMind.y}`;

  // Analyze lowest pillar for blind-spot recommendation
  const lowestPillar = useMemo(() => {
    const list = [
      { name: 'Learn', score: pillarScores.learn, tip: 'Schedule a 20-minute Feynman active recall or reading session.' },
      { name: 'Build', score: pillarScores.build, tip: 'Block out an uninterrupted 45-minute Deep Work architecture sprint.' },
      { name: 'Body', score: pillarScores.body, tip: 'Log today’s Push/Pull calisthenics routine to stimulate muscle strain.' },
      { name: 'Mind', score: pillarScores.mind, tip: 'Complete evening Franklin virtue review and somatic breathing.' }
    ];
    return list.sort((a, b) => a.score - b.score)[0];
  }, [pillarScores]);

  return (
    <div className="p-4 sm:p-5 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] flex flex-col gap-4">
      {/* Header */}
      <div className="flex items-center justify-between pb-3 border-b border-[var(--border-subtle)]">
        <div className="flex items-center gap-2.5">
          <div className="w-10 h-10 rounded-2xl bg-[var(--accent-amber-light)] text-[var(--accent-amber)] flex items-center justify-center font-bold text-lg border border-[var(--accent-amber)]/25 shadow-xs">
            🕸️
          </div>
          <div>
            <h3 className="text-sm font-black text-[var(--text-primary)] flex items-center gap-2">
              <span>Pillar Balance Radar Chart</span>
              <span className="text-[10px] px-2 py-0.5 rounded-full bg-[var(--accent-sage-light)] text-[var(--accent-sage)] font-bold border border-[var(--accent-sage)]/30 uppercase tracking-wider">
                Spider Graph
              </span>
            </h3>
            <p className="text-[11px] text-[var(--text-muted)]">
              Live 4-pillar energy distribution across Learn, Build, Body, and Mind
            </p>
          </div>
        </div>
      </div>

      {/* Spider / Radar SVG Canvas */}
      <div className="flex flex-col sm:flex-row items-center justify-around gap-4 p-4 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
        <div className="relative w-64 h-64 flex items-center justify-center">
          <svg viewBox="0 0 240 240" className="w-full h-full select-none drop-shadow-xs">
            {/* Concentric Guideline Polygons (100%, 75%, 50%, 25%) */}
            <polygon points={`${cx},${cy - r} ${cx + r},${cy} ${cx},${cy + r} ${cx - r},${cy}`} fill="none" stroke="currentColor" strokeWidth="1.2" className="text-[var(--border-subtle)]" />
            <polygon points={`${cx},${cy - r * 0.75} ${cx + r * 0.75},${cy} ${cx},${cy + r * 0.75} ${cx - r * 0.75},${cy}`} fill="none" stroke="currentColor" strokeWidth="1" strokeDasharray="2,2" className="text-[var(--border-subtle)]" />
            <polygon points={`${cx},${cy - r * 0.5} ${cx + r * 0.5},${cy} ${cx},${cy + r * 0.5} ${cx - r * 0.5},${cy}`} fill="none" stroke="currentColor" strokeWidth="1" strokeDasharray="2,2" className="text-[var(--border-subtle)]" />
            <polygon points={`${cx},${cy - r * 0.25} ${cx + r * 0.25},${cy} ${cx},${cy + r * 0.25} ${cx - r * 0.25},${cy}`} fill="none" stroke="currentColor" strokeWidth="0.8" className="text-[var(--border-subtle)]" />

            {/* Crosshair Axes */}
            <line x1={cx} y1={cy - r - 10} x2={cx} y2={cy + r + 10} stroke="currentColor" strokeWidth="1.2" strokeDasharray="3,3" className="text-[var(--border-subtle)]" />
            <line x1={cx - r - 10} y1={cy} x2={cx + r + 10} y2={cy} stroke="currentColor" strokeWidth="1.2" strokeDasharray="3,3" className="text-[var(--border-subtle)]" />

            {/* Current Balance Shape */}
            <polygon
              points={polygonPoints}
              fill="var(--accent-sage-light)"
              stroke="var(--accent-sage)"
              strokeWidth="2.5"
              className="transition-all duration-500 ease-out opacity-85"
            />

            {/* Vertex Nodes */}
            <circle cx={pLearn.x} cy={pLearn.y} r="5" fill="#3B82F6" stroke="#FFFFFF" strokeWidth="1.5" />
            <circle cx={pBuild.x} cy={pBuild.y} r="5" fill="#E5A93C" stroke="#FFFFFF" strokeWidth="1.5" />
            <circle cx={pBody.x} cy={pBody.y} r="5" fill="#06B6D4" stroke="#FFFFFF" strokeWidth="1.5" />
            <circle cx={pMind.x} cy={pMind.y} r="5" fill="#8B5CF6" stroke="#FFFFFF" strokeWidth="1.5" />

            {/* Axis Category Labels */}
            <text x={cx} y="18" textAnchor="middle" fontSize="10" fontWeight="800" fill="var(--text-primary)">
              🧠 LEARN ({pillarScores.learn}%)
            </text>
            <text x="228" y={cy + 3} textAnchor="end" fontSize="10" fontWeight="800" fill="var(--text-primary)">
              🛠️ BUILD ({pillarScores.build}%)
            </text>
            <text x={cx} y="234" textAnchor="middle" fontSize="10" fontWeight="800" fill="var(--text-primary)">
              💪 BODY ({pillarScores.body}%)
            </text>
            <text x="12" y={cy + 3} textAnchor="start" fontSize="10" fontWeight="800" fill="var(--text-primary)">
              🧘 MIND ({pillarScores.mind}%)
            </text>
          </svg>
        </div>

        {/* Breakdown Metric Chips */}
        <div className="flex flex-col gap-2 w-full sm:w-48">
          <div className="flex items-center justify-between p-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-2xs">
            <span className="text-xs font-bold text-[#3B82F6] flex items-center gap-1.5">
              <span>🧠</span> Learn
            </span>
            <span className="text-xs font-black font-mono text-[var(--text-primary)]">{pillarScores.learn}%</span>
          </div>

          <div className="flex items-center justify-between p-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-2xs">
            <span className="text-xs font-bold text-[var(--accent-amber)] flex items-center gap-1.5">
              <span>🛠️</span> Build
            </span>
            <span className="text-xs font-black font-mono text-[var(--text-primary)]">{pillarScores.build}%</span>
          </div>

          <div className="flex items-center justify-between p-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-2xs">
            <span className="text-xs font-bold text-[#06B6D4] flex items-center gap-1.5">
              <span>💪</span> Body
            </span>
            <span className="text-xs font-black font-mono text-[var(--text-primary)]">{pillarScores.body}%</span>
          </div>

          <div className="flex items-center justify-between p-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-2xs">
            <span className="text-xs font-bold text-[#8B5CF6] flex items-center gap-1.5">
              <span>🧘</span> Mind
            </span>
            <span className="text-xs font-black font-mono text-[var(--text-primary)]">{pillarScores.mind}%</span>
          </div>
        </div>
      </div>

      {/* Blind Spot Recommendation Card */}
      <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--accent-amber)]/30 flex items-start gap-2.5 shadow-2xs">
        <AlertTriangle className="w-4 h-4 text-[var(--accent-amber)] flex-shrink-0 mt-0.5" />
        <div>
          <div className="text-xs font-bold text-[var(--text-primary)] flex items-center gap-1">
            <span>Identified Blind Spot:</span>
            <span className="text-[var(--accent-amber)] font-black">{lowestPillar.name} Pillar</span>
          </div>
          <p className="text-[11px] text-[var(--text-muted)] mt-0.5">
            {lowestPillar.tip}
          </p>
        </div>
      </div>
    </div>
  );
};
export default PillarBalanceRadarChart;
