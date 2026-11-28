import React, { useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import { Compass, AlertTriangle, BookOpen, Wrench, Dumbbell, Brain, ArrowRight, CheckCircle2 } from 'lucide-react';
import { computePillarBalanceReport } from '../../utils/pillarBalanceEngine';
import { soundManager } from '../../utils/soundHaptics';

export const PillarBalanceRadarChart: React.FC = () => {
  const { state, setActiveTab } = useApp();

  const report = useMemo(() => computePillarBalanceReport(state), [
    state.ev,
    state.jr,
    state.timeBlocks,
    state.workoutSessions,
    state.recallAttempts,
    state.nodes,
    (state as any).tasks,
    (state as any).workoutLogs,
    (state as any).sleepLogs,
    (state as any).moodLogs,
    (state as any).feynmanAttempts,
  ]);

  const byKey = useMemo(() => {
    const map = new Map(report.axes.map(a => [a.key, a]));
    return {
      learn: map.get('learn')!,
      build: map.get('build')!,
      body: map.get('body')!,
      mind: map.get('mind')!,
    };
  }, [report]);

  // Center coordinate: (160, 125), radius: 66 — leaves clear room for side/top/bottom labels
  const cx = 160;
  const cy = 125;
  const r = 66;

  // Vertex points:
  const pLearn = { x: cx, y: cy - (r * byKey.learn.score) / 100 };
  const pBuild = { x: cx + (r * byKey.build.score) / 100, y: cy };
  const pBody = { x: cx, y: cy + (r * byKey.body.score) / 100 };
  const pMind = { x: cx - (r * byKey.mind.score) / 100, y: cy };

  const polygonPoints = `${pLearn.x},${pLearn.y} ${pBuild.x},${pBuild.y} ${pBody.x},${pBody.y} ${pMind.x},${pMind.y}`;

  return (
    <div className="p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-4">
      {/* Header */}
      <div className="flex items-center justify-between gap-2 pb-3 border-b border-[var(--line)] flex-wrap">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="w-10 h-10 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] flex items-center justify-center border border-[var(--ember)]/25 shrink-0">
            <Compass className="w-5 h-5" />
          </div>
          <div className="min-w-0">
            <h3 className="text-sm font-semibold text-[var(--text)] flex items-center gap-2 flex-wrap">
              <span>Pillar Balance Radar</span>
              <span className="text-[10px] px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--text-2)] font-semibold border border-[var(--line)] uppercase tracking-wider whitespace-nowrap tabular-nums">
                7d Equilibrium: {report.equilibriumIndex}%
              </span>
            </h3>
            <p className="text-[11px] text-[var(--text-2)]">
              Rolling 7-day behavioral evidence across Learn, Build, Body, and Mind (zero synthetic floor)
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
              LEARN ({byKey.learn.score}%)
            </text>
            <text x={cx + r + 14} y={cy + 4} textAnchor="start" fontSize="10.5" fontWeight="700" fill="var(--text)">
              BUILD ({byKey.build.score}%)
            </text>
            <text x={cx} y="232" textAnchor="middle" fontSize="10.5" fontWeight="700" fill="var(--text)">
              BODY ({byKey.body.score}%)
            </text>
            <text x={cx - r - 14} y={cy + 4} textAnchor="end" fontSize="10.5" fontWeight="700" fill="var(--text)">
              MIND ({byKey.mind.score}%)
            </text>
          </svg>
        </div>

        {/* Breakdown Metric Chips */}
        <div className="flex flex-col gap-2 w-full sm:w-56">
          {[
            { axis: byKey.learn, colorClass: 'text-[var(--cat-learn)]', Icon: BookOpen },
            { axis: byKey.build, colorClass: 'text-[var(--cat-work)]', Icon: Wrench },
            { axis: byKey.body, colorClass: 'text-[var(--cat-body)]', Icon: Dumbbell },
            { axis: byKey.mind, colorClass: 'text-[var(--cat-mind)]', Icon: Brain },
          ].map(({ axis, colorClass, Icon }) => (
            <div
              key={axis.key}
              className="flex flex-col gap-0.5 p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)]"
            >
              <div className="flex items-center justify-between gap-2">
                <span className={`text-xs font-semibold flex items-center gap-1.5 ${colorClass}`}>
                  <Icon className="w-3.5 h-3.5" /> {axis.subject}
                </span>
                <span className="text-xs font-bold font-mono tabular-nums text-[var(--text)]">
                  {axis.score}%
                </span>
              </div>
              <span className="text-[10px] text-[var(--text-2)] tabular-nums truncate">
                {axis.breakdownLabel}
              </span>
            </div>
          ))}
        </div>
      </div>

      {/* Rebalance Recommendation Card (Self-Determination Theory Equilibrium) */}
      <div className="p-3.5 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/30 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="flex items-start gap-2.5 min-w-0">
          {report.equilibriumIndex >= 80 && report.hasAnyEvidence ? (
            <CheckCircle2 className="w-4 h-4 text-[var(--ok)] shrink-0 mt-0.5" />
          ) : (
            <AlertTriangle className="w-4 h-4 text-[var(--ember-text)] shrink-0 mt-0.5" />
          )}
          <div className="min-w-0">
            <div className="text-xs font-semibold text-[var(--text)] flex items-center gap-1.5 flex-wrap">
              <span>SDT Pillar Guidance:</span>
              {report.weakestAxis && (
                <span className="text-[var(--ember-text)] font-bold">
                  {report.weakestAxis.subject} ({report.weakestAxis.score}%)
                </span>
              )}
            </div>
            <p className="text-[11px] text-[var(--text-2)] mt-0.5 leading-relaxed">
              {report.rebalanceRecommendation}
            </p>
          </div>
        </div>

        {report.weakestAxis && (
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab(report.weakestAxis!.targetTab);
            }}
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center justify-center gap-1.5 shrink-0 transition-opacity"
          >
            <span>{report.weakestAxis.actionLabel}</span>
            <ArrowRight className="w-3.5 h-3.5" />
          </button>
        )}
      </div>
    </div>
  );
};
export default PillarBalanceRadarChart;

