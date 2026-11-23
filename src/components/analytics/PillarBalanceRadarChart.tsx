import React, { useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import { Compass, AlertTriangle, BookOpen, Wrench, Dumbbell, Brain } from 'lucide-react';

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

  // Center coordinate: (160, 125), radius: 66 — leaves clear room for side/top/bottom labels
  const cx = 160;
  const cy = 125;
  const r = 66;

  // Vertex points:
  const pLearn = { x: cx, y: cy - (r * pillarScores.learn) / 100 };
  const pBuild = { x: cx + (r * pillarScores.build) / 100, y: cy };
  const pBody = { x: cx, y: cy + (r * pillarScores.body) / 100 };
  const pMind = { x: cx - (r * pillarScores.mind) / 100, y: cy };

  const polygonPoints = `${pLearn.x},${pLearn.y} ${pBuild.x},${pBuild.y} ${pBody.x},${pBody.y} ${pMind.x},${pMind.y}`;

  // Analyze lowest pillar for blind-spot recommendation
  const lowestPillar = useMemo(() => {
    const list = [
      { name: 'Learn', score: pillarScores.learn, tip: 'Schedule a 20-minute Feynman active recall or reading session.' },
      { name: 'Build', score: pillarScores.build, tip: 'Block out an uninterrupted 45-minute Deep Work sprint.' },
      { name: 'Body', score: pillarScores.body, tip: 'Log today’s Push/Pull calisthenics routine to stimulate strength adaptation.' },
      { name: 'Mind', score: pillarScores.mind, tip: 'Complete evening Franklin virtue review and paced breathing.' }
    ];
    return list.sort((a, b) => a.score - b.score)[0];
  }, [pillarScores]);

  return (
    <div className="p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-4">
      {/* Header */}
      <div className="flex items-center justify-between pb-3 border-b border-[var(--line)]">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="w-10 h-10 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] flex items-center justify-center border border-[var(--ember)]/25 shrink-0">
            <Compass className="w-5 h-5" />
          </div>
          <div className="min-w-0">
            <h3 className="text-sm font-semibold text-[var(--text)] flex items-center gap-2 flex-wrap">
              <span>Pillar Balance Radar</span>
              <span className="text-[10px] px-2 py-0.5 rounded-full bg-[var(--surface-sunken)] text-[var(--text-2)] font-semibold border border-[var(--line)] uppercase tracking-wider whitespace-nowrap">
                Spider Graph
              </span>
            </h3>
            <p className="text-[11px] text-[var(--text-2)]">
              Live 4-pillar energy distribution across Learn, Build, Body, and Mind
            </p>
          </div>
        </div>
      </div>

      {/* Spider / Radar SVG Canvas */}
      <div className="flex flex-col sm:flex-row items-center justify-around gap-4 p-3 sm:p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
        <div className="relative w-full max-w-[300px] aspect-[320/250] flex items-center justify-center">
          <svg viewBox="0 0 320 250" className="w-full h-full select-none">
            {/* Concentric Guideline Polygons (100%, 75%, 50%, 25%) */}
            <polygon points={`${cx},${cy - r} ${cx + r},${cy} ${cx},${cy + r} ${cx - r},${cy}`} fill="none" stroke="var(--line-strong)" strokeWidth="1.2" />
            <polygon points={`${cx},${cy - r * 0.75} ${cx + r * 0.75},${cy} ${cx},${cy + r * 0.75} ${cx - r * 0.75},${cy}`} fill="none" stroke="var(--line)" strokeWidth="1" strokeDasharray="2,2" />
            <polygon points={`${cx},${cy - r * 0.5} ${cx + r * 0.5},${cy} ${cx},${cy + r * 0.5} ${cx - r * 0.5},${cy}`} fill="none" stroke="var(--line)" strokeWidth="1" strokeDasharray="2,2" />
            <polygon points={`${cx},${cy - r * 0.25} ${cx + r * 0.25},${cy} ${cx},${cy + r * 0.25} ${cx - r * 0.25},${cy}`} fill="none" stroke="var(--line)" strokeWidth="0.8" />

            {/* Crosshair Axes */}
            <line x1={cx} y1={cy - r - 8} x2={cx} y2={cy + r + 8} stroke="var(--line)" strokeWidth="1.2" strokeDasharray="3,3" />
            <line x1={cx - r - 8} y1={cy} x2={cx + r + 8} y2={cy} stroke="var(--line)" strokeWidth="1.2" strokeDasharray="3,3" />

            {/* Current Balance Shape */}
            <polygon
              points={polygonPoints}
              fill="var(--ember-soft)"
              fillOpacity="0.65"
              stroke="var(--ember)"
              strokeWidth="2.5"
              className="transition-all duration-500 ease-out"
            />

            {/* Vertex Nodes */}
            <circle cx={pLearn.x} cy={pLearn.y} r="5" fill="var(--cat-learn)" stroke="var(--surface)" strokeWidth="1.5" />
            <circle cx={pBuild.x} cy={pBuild.y} r="5" fill="var(--cat-work)" stroke="var(--surface)" strokeWidth="1.5" />
            <circle cx={pBody.x} cy={pBody.y} r="5" fill="var(--cat-body)" stroke="var(--surface)" strokeWidth="1.5" />
            <circle cx={pMind.x} cy={pMind.y} r="5" fill="var(--cat-mind)" stroke="var(--surface)" strokeWidth="1.5" />

            {/* Axis Category Labels placed clearly outside outer diamond */}
            <text x={cx} y="24" textAnchor="middle" fontSize="10.5" fontWeight="700" fill="var(--text)">
              LEARN ({pillarScores.learn}%)
            </text>
            <text x={cx + r + 14} y={cy + 4} textAnchor="start" fontSize="10.5" fontWeight="700" fill="var(--text)">
              BUILD ({pillarScores.build}%)
            </text>
            <text x={cx} y="232" textAnchor="middle" fontSize="10.5" fontWeight="700" fill="var(--text)">
              BODY ({pillarScores.body}%)
            </text>
            <text x={cx - r - 14} y={cy + 4} textAnchor="end" fontSize="10.5" fontWeight="700" fill="var(--text)">
              MIND ({pillarScores.mind}%)
            </text>
          </svg>
        </div>

        {/* Breakdown Metric Chips */}
        <div className="flex flex-col gap-2 w-full sm:w-48">
          <div className="flex items-center justify-between p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
            <span className="text-xs font-semibold text-[var(--cat-learn)] flex items-center gap-1.5">
              <BookOpen className="w-3.5 h-3.5" /> Learn
            </span>
            <span className="text-xs font-bold font-mono tabular-nums text-[var(--text)]">{pillarScores.learn}%</span>
          </div>

          <div className="flex items-center justify-between p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
            <span className="text-xs font-semibold text-[var(--cat-work)] flex items-center gap-1.5">
              <Wrench className="w-3.5 h-3.5" /> Build
            </span>
            <span className="text-xs font-bold font-mono tabular-nums text-[var(--text)]">{pillarScores.build}%</span>
          </div>

          <div className="flex items-center justify-between p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
            <span className="text-xs font-semibold text-[var(--cat-body)] flex items-center gap-1.5">
              <Dumbbell className="w-3.5 h-3.5" /> Body
            </span>
            <span className="text-xs font-bold font-mono tabular-nums text-[var(--text)]">{pillarScores.body}%</span>
          </div>

          <div className="flex items-center justify-between p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
            <span className="text-xs font-semibold text-[var(--cat-mind)] flex items-center gap-1.5">
              <Brain className="w-3.5 h-3.5" /> Mind
            </span>
            <span className="text-xs font-bold font-mono tabular-nums text-[var(--text)]">{pillarScores.mind}%</span>
          </div>
        </div>
      </div>

      {/* Blind Spot Recommendation Card */}
      <div className="p-3.5 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/30 flex items-start gap-2.5">
        <AlertTriangle className="w-4 h-4 text-[var(--ember-text)] flex-shrink-0 mt-0.5" />
        <div>
          <div className="text-xs font-semibold text-[var(--text)] flex items-center gap-1 flex-wrap">
            <span>Identified Blind Spot:</span>
            <span className="text-[var(--ember-text)] font-bold">{lowestPillar.name} Pillar</span>
          </div>
          <p className="text-[11px] text-[var(--text-2)] mt-0.5">
            {lowestPillar.tip}
          </p>
        </div>
      </div>
    </div>
  );
};
export default PillarBalanceRadarChart;

