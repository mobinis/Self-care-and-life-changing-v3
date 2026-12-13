import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { ConnectedGoal, CompoundingMetric, HierarchicalMilestone } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import {
  TrendingUp,
  Target,
  Plus,
  CheckCircle2,
  Circle,
  Layers,
  BarChart3,
  ArrowRight,
  PenLine
} from 'lucide-react';
import { computeCompoundingAnalytics } from '../../utils/growthScienceEngine';

export const LongTermCompoundingGoalsView: React.FC = () => {
  const {
    state,
    setState,
    awardXp,
    awardCoins,
    showToast,
    addConnectedTask,
    openJournalWithLink
  } = useApp();

  const goals = state.connectedGoals || [];
  const metrics = state.compoundingMetrics || [];
  const milestones = state.hierarchicalMilestones || [];

  const [activeTab, setActiveTab] = useState<'compounding' | 'hierarchy'>('compounding');
  const [selectedGoalId, setSelectedGoalId] = useState<string>(goals[0]?.id || '');
  const [isLogMetricOpen, setIsLogMetricOpen] = useState(false);
  const [activeMetricForLog, setActiveMetricForLog] = useState<CompoundingMetric | null>(null);
  const [deltaInput, setDeltaInput] = useState<string>('');
  const [logNotes, setLogNotes] = useState<string>('');

  // New Compounding Metric State
  const [isNewMetricOpen, setIsNewMetricOpen] = useState(false);
  const [newMetricUnit, setNewMetricUnit] = useState('hours');
  const [newMetricBaseline, setNewMetricBaseline] = useState('0');
  const [newMetricTarget, setNewMetricTarget] = useState('1000');

  // New Milestone State
  const [isNewMilestoneOpen, setIsNewMilestoneOpen] = useState(false);
  const [newMilestoneTitle, setNewMilestoneTitle] = useState('');
  const [newMilestoneDate, setNewMilestoneDate] = useState(DateUtils.todayStr());

  // Log Compounding Metric Progress (supports form or quick +1/+5 buttons)
  const applyMetricDelta = (metric: CompoundingMetric, delta: number) => {
    if (delta <= 0) return;
    const today = DateUtils.todayStr();
    const newCurrent = metric.currentValue + delta;

    setState(prev => {
      const updatedMetrics = (prev.compoundingMetrics || []).map(m => {
        if (m.id === metric.id) {
          return {
            ...m,
            currentValue: newCurrent,
            cumulativeHistory: [
              ...(m.cumulativeHistory || []),
              { date: today, delta, value: newCurrent }
            ]
          };
        }
        return m;
      });
      return { ...prev, compoundingMetrics: updatedMetrics };
    });

    soundManager.playChime('success');
    awardXp(Math.max(5, Math.round(delta * 2)), `Compounded progress in ${metric.unit}`);
    awardCoins(1);
    showToast(`Added +${delta} ${metric.unit} to compounding trajectory`);
  };

  const handleLogProgress = (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeMetricForLog) return;
    const delta = parseFloat(deltaInput) || 0;
    if (delta <= 0) return;
    applyMetricDelta(activeMetricForLog, delta);
    setIsLogMetricOpen(false);
    setDeltaInput('');
    setLogNotes('');
  };

  // Add Compounding Metric
  const handleAddMetric = (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedGoalId) return;

    const newMetric: CompoundingMetric = {
      id: 'metric_' + Date.now(),
      goalId: selectedGoalId,
      unit: newMetricUnit.trim().toLowerCase(),
      baselineValue: parseFloat(newMetricBaseline) || 0,
      targetValue: parseFloat(newMetricTarget) || 100,
      currentValue: parseFloat(newMetricBaseline) || 0,
      cumulativeHistory: []
    };

    setState(prev => ({
      ...prev,
      compoundingMetrics: [...(prev.compoundingMetrics || []), newMetric]
    }));

    soundManager.playChime('click');
    showToast(`Created compounding metric (${newMetric.unit})`);
    setIsNewMetricOpen(false);
  };

  // Add Hierarchical Milestone
  const handleAddMilestone = (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedGoalId || !newMilestoneTitle.trim()) return;

    const newMilestone: HierarchicalMilestone = {
      id: 'hm_' + Date.now(),
      goalId: selectedGoalId,
      title: newMilestoneTitle.trim(),
      targetDate: newMilestoneDate,
      completed: false,
      childTaskIds: [],
      order: milestones.filter(m => m.goalId === selectedGoalId).length + 1
    };

    setState(prev => ({
      ...prev,
      hierarchicalMilestones: [...(prev.hierarchicalMilestones || []), newMilestone]
    }));

    soundManager.playChime('click');
    showToast(`Added milestone: "${newMilestone.title}"`);
    setIsNewMilestoneOpen(false);
    setNewMilestoneTitle('');
  };

  // Toggle Milestone Complete
  const toggleMilestone = (milestoneId: string) => {
    soundManager.playChime('click');
    setState(prev => {
      const updated = (prev.hierarchicalMilestones || []).map(m => {
        if (m.id === milestoneId) {
          const next = !m.completed;
          if (next) awardXp(30, `Completed milestone: ${m.title}`);
          return { ...m, completed: next };
        }
        return m;
      });
      return { ...prev, hierarchicalMilestones: updated };
    });
  };

  // Convert milestone into a scheduled task
  const handleGenerateTaskFromMilestone = (milestone: HierarchicalMilestone) => {
    addConnectedTask({
      title: milestone.title,
      goalId: milestone.goalId,
      pillar: 'learn',
      priority: 'high',
      status: 'todo',
      isBacklog: false,
      scheduledDate: milestone.targetDate,
      estimatedDurationMinutes: 60,
      tags: ['#milestone_execution'],
      checklist: []
    });
    soundManager.playChime('success');
    showToast(`Generated actionable task for "${milestone.title}"`);
  };

  const selectedGoal = goals.find(g => g.id === selectedGoalId) || goals[0];
  const goalMetrics = metrics.filter(m => m.goalId === selectedGoal?.id);
  const goalMilestones = milestones.filter(m => m.goalId === selectedGoal?.id);

  return (
    <div className="flex flex-col gap-5 text-[var(--text)]">
      {/* Header Banner */}
      <div className="p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-xl bg-[var(--surface-sunken)] text-[var(--text)] border border-[var(--line)] flex items-center justify-center shrink-0">
            <TrendingUp className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-lg font-medium text-[var(--text)] tracking-tight">
              Long-Term Compounding &amp; Goal Architecture
            </h2>
            <p className="text-xs text-[var(--text-2)] mt-0.5">
              Deconstruct multi-year aspirations through sequential milestones and cumulative logs.
            </p>
          </div>
        </div>

        {/* Goal Selector & Journal Synergy */}
        {goals.length > 0 && (
          <div className="flex items-center gap-2 flex-wrap">
            <span className="text-xs text-[var(--text-2)] font-medium">Goal:</span>
            <select
              aria-label="Select goal for compounding metrics"
              value={selectedGoalId || goals[0]?.id || ''}
              onChange={e => setSelectedGoalId(e.target.value)}
              className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
            >
              {goals.map(g => (
                <option key={g.id} value={g.id}>
                  {g.title}
                </option>
              ))}
            </select>
            <button
              type="button"
              onClick={() => {
                const target = goals.find(g => g.id === selectedGoalId) || goals[0];
                if (!target) return;
                openJournalWithLink(
                  { targetType: 'goal', targetId: target.id, labelSnapshot: target.title },
                  'review'
                );
              }}
              className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--ember-text)] flex items-center gap-1.5"
            >
              <PenLine className="w-3.5 h-3.5" />
              <span>Reflect Goal</span>
            </button>
          </div>
        )}
      </div>

      {/* Clear 1% & Lally 66-Day Science Reference Strip */}
      <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-xs text-[var(--text-2)] tabular-nums">
        <span>
          <strong className="text-[var(--text)]">Clear 1% Marginal Gains:</strong> (1.01)³⁰ = <strong className="text-[var(--ember-text)]">1.35x</strong>/mo · (1.01)³⁶⁵ = <strong className="text-[var(--ok)]">37.78x</strong>/yr
        </span>
        <span>Lally (2010): median habit automaticity asymptotes around day 66</span>
      </div>

      {/* Navigation Sub-Tabs */}
      <div className="flex items-center gap-1.5 p-1 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] w-fit flex-wrap">
        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('compounding');
          }}
          aria-pressed={activeTab === 'compounding'}
          className={`min-h-[44px] px-4 py-2 rounded-lg text-xs font-medium flex items-center gap-1.5 tabular-nums transition-colors ${
            activeTab === 'compounding'
              ? 'bg-[var(--primary)] text-[var(--on-primary)]'
              : 'text-[var(--text-2)] hover:text-[var(--text)]'
          }`}
        >
          <TrendingUp className="w-3.5 h-3.5" />
          <span>Compounding Metrics ({goalMetrics.length})</span>
        </button>

        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('hierarchy');
          }}
          aria-pressed={activeTab === 'hierarchy'}
          className={`min-h-[44px] px-4 py-2 rounded-lg text-xs font-medium flex items-center gap-1.5 tabular-nums transition-colors ${
            activeTab === 'hierarchy'
              ? 'bg-[var(--primary)] text-[var(--on-primary)]'
              : 'text-[var(--text-2)] hover:text-[var(--text)]'
          }`}
        >
          <Layers className="w-3.5 h-3.5" />
          <span>6-Level Decomposition ({goalMilestones.length})</span>
        </button>
      </div>

      {/* TAB 1: COMPOUNDING METRICS */}
      {activeTab === 'compounding' && (
        <div className="flex flex-col gap-4">
          <div className="flex items-center justify-between gap-3 flex-wrap">
            <div>
              <h3 className="text-sm font-medium text-[var(--text)]">
                Cumulative Compounding Log
              </h3>
              <p className="text-xs text-[var(--text-2)]">
                Track cumulative hours, volume, reps, or distance towards: {selectedGoal?.title || 'selected goal'}
              </p>
            </div>
            <button
              type="button"
              onClick={() => setIsNewMetricOpen(true)}
              className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-medium flex items-center gap-1.5"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>Add Metric</span>
            </button>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {goalMetrics.length === 0 ? (
              <div className="col-span-full p-8 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-center flex flex-col items-center gap-2">
                <BarChart3 className="w-7 h-7 text-[var(--text-2)]" />
                <p className="text-xs font-medium text-[var(--text)]">No compounding metrics defined for this goal yet</p>
                <p className="text-xs text-[var(--text-2)]">
                  Set a quantifiable target like hours of practice, pages read, or repetitions.
                </p>
                <button
                  type="button"
                  onClick={() => setIsNewMetricOpen(true)}
                  className="mt-2 min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-medium"
                >
                  Create Metric
                </button>
              </div>
            ) : (
              goalMetrics.map(metric => {
                const range = Math.max(1, metric.targetValue - metric.baselineValue);
                const currentRel = Math.max(0, metric.currentValue - metric.baselineValue);
                const ratio = Math.min(100, Math.round((currentRel / range) * 100));
                const analytics = computeCompoundingAnalytics(metric, DateUtils.todayStr());
                const pts = analytics.sparklinePoints;
                const polyPoints = pts
                  .map((p, i) => {
                    const x = pts.length <= 1 ? 100 : (i / (pts.length - 1)) * 100;
                    const y = 32 - p.normalizedY * 26;
                    return `${x.toFixed(1)},${y.toFixed(1)}`;
                  })
                  .join(' ');

                return (
                  <div
                    key={metric.id}
                    className="p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col justify-between gap-4"
                  >
                    <div>
                      <div className="flex items-center justify-between">
                        <span className="text-xs font-medium uppercase text-[var(--text-2)] tracking-wider">
                          Cumulative {metric.unit}
                        </span>
                        <span className="text-xs font-mono tabular-nums font-medium text-[var(--ember-text)]">
                          {ratio}%
                        </span>
                      </div>

                      <div className="flex items-baseline gap-2 mt-2">
                        <span className="text-2xl font-mono tabular-nums font-medium text-[var(--text)]">
                          {metric.currentValue.toLocaleString()}
                        </span>
                        <span className="text-xs font-mono tabular-nums text-[var(--text-2)]">
                          / {metric.targetValue.toLocaleString()} {metric.unit}
                        </span>
                      </div>

                      {/* Progress Track */}
                      <div className="w-full h-2.5 rounded-full bg-[var(--surface-sunken)] border border-[var(--line)] overflow-hidden mt-3 p-0.5">
                        <div
                          className="h-full rounded-full bg-[var(--ok)] transition-all duration-300"
                          style={{ width: `${ratio}%` }}
                        />
                      </div>

                      {/* Baseline vs Target & Science Metrics */}
                      <div className="flex items-center justify-between text-xs text-[var(--text-2)] font-mono tabular-nums mt-1.5">
                        <span>Baseline: {metric.baselineValue}</span>
                        <span>Target: {metric.targetValue}</span>
                      </div>

                      {/* Inline SVG Trajectory Sparkline + Lally Automaticity */}
                      <div className="mt-3 p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-1.5">
                        <div className="flex items-center justify-between text-[11px] font-mono tabular-nums text-[var(--text-2)]">
                          <span>Lally 66d: <strong className="text-[var(--text)]">{analytics.lallyAutomaticityPct}%</strong> ({analytics.lallyStageLabel})</span>
                          <span>7d pace: <strong className="text-[var(--ember-text)]">{analytics.velocity7dPerDay}/d</strong></span>
                        </div>
                        <svg viewBox="0 0 100 36" className="w-full h-9 overflow-visible" aria-hidden="true">
                          <polyline
                            fill="none"
                            stroke="var(--ember)"
                            strokeWidth="2"
                            strokeLinecap="round"
                            strokeLinejoin="round"
                            points={polyPoints}
                          />
                        </svg>
                        <div className="flex items-center justify-between text-[11px] font-mono tabular-nums text-[var(--text-2)]">
                          <span>+30d proj: {analytics.projected30dValue} {metric.unit}</span>
                          <span>
                            {analytics.estimatedDaysToTarget === null
                              ? 'Log daily to project ETA'
                              : analytics.estimatedDaysToTarget === 0
                                ? 'Target reached'
                                : `ETA ~${analytics.estimatedDaysToTarget}d`}
                          </span>
                        </div>
                      </div>
                    </div>

                    {/* Action Bar */}
                    <div className="pt-3 border-t border-[var(--line)] flex items-center justify-between gap-2 flex-wrap">
                      <span className="text-xs text-[var(--text-2)] font-mono tabular-nums">
                        {(metric.cumulativeHistory || []).length} logs · {analytics.activeDaysLogged} active days
                      </span>

                      <div className="flex items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => applyMetricDelta(metric, 1)}
                          className="min-h-[44px] px-2.5 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] font-mono text-xs font-medium text-[var(--text)] tabular-nums"
                        >
                          +1
                        </button>
                        <button
                          type="button"
                          onClick={() => applyMetricDelta(metric, 5)}
                          className="min-h-[44px] px-2.5 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] font-mono text-xs font-medium text-[var(--text)] tabular-nums"
                        >
                          +5
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setActiveMetricForLog(metric);
                            setIsLogMetricOpen(true);
                          }}
                          className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] font-medium text-xs flex items-center gap-1"
                        >
                          <Plus className="w-3.5 h-3.5" />
                          <span>Log</span>
                        </button>
                      </div>
                    </div>
                  </div>
                );
              })
            )}
          </div>
        </div>
      )}

      {/* TAB 2: 6-LEVEL HIERARCHICAL DECOMPOSITION */}
      {activeTab === 'hierarchy' && (
        <div className="flex flex-col gap-4">
          <div className="flex items-center justify-between gap-3 flex-wrap">
            <div>
              <h3 className="text-sm font-medium text-[var(--text)]">
                6-Level Goal Deconstruction Pipeline
              </h3>
              <p className="text-xs text-[var(--text-2)]">
                Lifetime Goal → Milestone → Phase → Month → Week → Executable Daily Task
              </p>
            </div>
            <button
              type="button"
              onClick={() => setIsNewMilestoneOpen(true)}
              className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-medium flex items-center gap-1"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>Add Milestone</span>
            </button>
          </div>

          <div className="flex flex-col gap-2">
            {goalMilestones.length === 0 ? (
              <div className="p-8 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-center flex flex-col items-center gap-2">
                <Target className="w-7 h-7 text-[var(--text-2)]" />
                <p className="text-xs font-medium text-[var(--text)]">No milestones decomposed yet</p>
                <p className="text-xs text-[var(--text-2)]">
                  Break this goal into phases and actionable weekly milestones.
                </p>
              </div>
            ) : (
              goalMilestones.map((milestone, idx) => (
                <div
                  key={milestone.id}
                  className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex items-center justify-between gap-3 hover:border-[var(--line-strong)] transition-colors"
                >
                  <div className="flex items-center gap-3">
                    <button
                      type="button"
                      onClick={() => toggleMilestone(milestone.id)}
                      aria-label={milestone.completed ? `Unmark ${milestone.title}` : `Complete ${milestone.title}`}
                      className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl hover:bg-[var(--surface-sunken)]"
                    >
                      {milestone.completed ? (
                        <CheckCircle2 className="w-5 h-5 text-[var(--ok)]" />
                      ) : (
                        <Circle className="w-5 h-5 text-[var(--text-2)]" />
                      )}
                    </button>
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="text-xs font-mono tabular-nums font-medium text-[var(--ember-text)]">
                          Level {idx + 1} ·
                        </span>
                        <h4 className={`text-xs font-medium ${milestone.completed ? 'line-through text-[var(--text-2)]' : 'text-[var(--text)]'}`}>
                          {milestone.title}
                        </h4>
                      </div>
                      <span className="text-xs font-mono tabular-nums text-[var(--text-2)]">
                        Target Date: {milestone.targetDate}
                      </span>
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={() => handleGenerateTaskFromMilestone(milestone)}
                    className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] text-[var(--text)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium flex items-center gap-1"
                    title="Generate actionable task on today's agenda"
                  >
                    <span>Schedule Task</span>
                    <ArrowRight className="w-3 h-3" />
                  </button>
                </div>
              ))
            )}
          </div>
        </div>
      )}

      {/* Log Progress Modal */}
      {isLogMetricOpen && activeMetricForLog && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[var(--modal-backdrop)]">
          <div className="w-full max-w-sm rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 flex flex-col gap-4 text-[var(--text)]">
            <div>
              <h3 className="text-sm font-medium text-[var(--text)]">
                Log Compounding Progress
              </h3>
              <p className="text-xs text-[var(--text-2)]">
                Accumulate delta towards target in {activeMetricForLog.unit}
              </p>
            </div>

            <form onSubmit={handleLogProgress} className="flex flex-col gap-3 text-xs">
              <div>
                <label className="block text-xs font-medium text-[var(--text-2)] mb-1">
                  Delta Added (+ {activeMetricForLog.unit})
                </label>
                <input
                  type="number"
                  step="any"
                  required
                  placeholder="e.g. 5"
                  value={deltaInput}
                  onChange={e => setDeltaInput(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] text-base font-mono tabular-nums font-medium focus:outline-none focus:border-[var(--line-strong)]"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-[var(--text-2)] mb-1">
                  Session Notes (Optional)
                </label>
                <input
                  type="text"
                  placeholder="What was completed in this increment?"
                  value={logNotes}
                  onChange={e => setLogNotes(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                />
              </div>

              <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
                <button
                  type="button"
                  onClick={() => setIsLogMetricOpen(false)}
                  className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] font-medium text-xs"
                >
                  Confirm Log
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* New Compounding Metric Modal */}
      {isNewMetricOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[var(--modal-backdrop)]">
          <div className="w-full max-w-sm rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 flex flex-col gap-4 text-[var(--text)]">
            <div>
              <h3 className="text-sm font-medium text-[var(--text)]">
                New Compounding Metric
              </h3>
              <p className="text-xs text-[var(--text-2)]">
                Measurable unit of accumulation for this goal
              </p>
            </div>

            <form onSubmit={handleAddMetric} className="flex flex-col gap-3 text-xs">
              <div>
                <label className="block text-xs font-medium text-[var(--text-2)] mb-1">Unit of Measurement</label>
                <input
                  type="text"
                  required
                  placeholder="hours, pages, usd, km, reps"
                  value={newMetricUnit}
                  onChange={e => setNewMetricUnit(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                />
              </div>

              <div className="grid grid-cols-2 gap-2">
                <div>
                  <label className="block text-xs font-medium text-[var(--text-2)] mb-1">Baseline Value</label>
                  <input
                    type="number"
                    value={newMetricBaseline}
                    onChange={e => setNewMetricBaseline(e.target.value)}
                    className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] font-mono tabular-nums focus:outline-none focus:border-[var(--line-strong)]"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-[var(--text-2)] mb-1">Target Value</label>
                  <input
                    type="number"
                    value={newMetricTarget}
                    onChange={e => setNewMetricTarget(e.target.value)}
                    className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] font-mono tabular-nums focus:outline-none focus:border-[var(--line-strong)]"
                  />
                </div>
              </div>

              <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
                <button
                  type="button"
                  onClick={() => setIsNewMetricOpen(false)}
                  className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] font-medium text-xs"
                >
                  Create Metric
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* New Milestone Modal */}
      {isNewMilestoneOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[var(--modal-backdrop)]">
          <div className="w-full max-w-sm rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 flex flex-col gap-4 text-[var(--text)]">
            <div>
              <h3 className="text-sm font-medium text-[var(--text)]">
                Add Hierarchical Milestone
              </h3>
              <p className="text-xs text-[var(--text-2)]">
                Decompose target into next sequential stepping stone
              </p>
            </div>

            <form onSubmit={handleAddMilestone} className="flex flex-col gap-3 text-xs">
              <div>
                <label className="block text-xs font-medium text-[var(--text-2)] mb-1">Milestone Title</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Complete Phase 1 Foundations"
                  value={newMilestoneTitle}
                  onChange={e => setNewMilestoneTitle(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-[var(--text-2)] mb-1">Target Date</label>
                <input
                  type="date"
                  value={newMilestoneDate}
                  onChange={e => setNewMilestoneDate(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] font-mono tabular-nums focus:outline-none focus:border-[var(--line-strong)]"
                />
              </div>

              <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
                <button
                  type="button"
                  onClick={() => setIsNewMilestoneOpen(false)}
                  className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] font-medium text-xs"
                >
                  Add Milestone
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
