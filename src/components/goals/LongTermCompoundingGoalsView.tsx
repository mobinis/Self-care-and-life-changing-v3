import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { ConnectedGoal, CompoundingMetric, HierarchicalMilestone } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import {
  TrendingUp,
  Target,
  Plus,
  CheckCircle2,
  Circle,
  Calendar,
  Sparkles,
  Layers,
  ChevronRight,
  ChevronDown,
  Edit2,
  Trash2,
  Clock,
  DollarSign,
  Activity,
  Award,
  Zap,
  ArrowRight
} from 'lucide-react';

export const LongTermCompoundingGoalsView: React.FC = () => {
  const {
    state,
    setState,
    awardXp,
    awardCoins,
    showToast,
    addConnectedGoal,
    updateConnectedGoal,
    deleteConnectedGoal,
    addConnectedTask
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
  const [newMilestoneDate, setNewMilestoneDate] = useState(new Date().toISOString().split('T')[0]);

  // Log Compounding Metric Progress
  const handleLogProgress = (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeMetricForLog) return;
    const delta = parseFloat(deltaInput) || 0;
    if (delta <= 0) return;

    const today = new Date().toISOString().split('T')[0];
    const newCurrent = activeMetricForLog.currentValue + delta;

    setState(prev => {
      const updatedMetrics = (prev.compoundingMetrics || []).map(m => {
        if (m.id === activeMetricForLog.id) {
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
    awardXp(Math.round(delta * 2), `Compounded progress in ${activeMetricForLog.unit}`);
    awardCoins(1);
    showToast(`📈 Added +${delta} ${activeMetricForLog.unit} to compounding trajectory!`);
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
    <div className="flex flex-col gap-6 text-[var(--text)]">
      {/* Header Banner */}
      <div className="p-5 rounded-3xl bg-[var(--surface-raised)] border border-[var(--line)] shadow-xs flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-center gap-3.5">
          <div className="w-12 h-12 rounded-2xl bg-[var(--surface-sunken)] text-[var(--accent)] border border-[var(--line)] flex items-center justify-center text-2xl shadow-xs">
            📈
          </div>
          <div>
            <h2 className="text-lg font-black text-[var(--text)] tracking-tight">
              Long-Term Compounding & Goal Architecture
            </h2>
            <p className="text-xs text-[var(--text-muted)] mt-0.5">
              Deconstruct multi-year lifetime aspirations through 6 resolution levels with compounding progress curves.
            </p>
          </div>
        </div>

        {/* Goal Selector Dropdown */}
        {goals.length > 0 && (
          <div className="flex items-center gap-2">
            <span className="text-xs text-[var(--text-muted)] font-bold">Goal:</span>
            <select
              value={selectedGoal?.id || ''}
              onChange={e => setSelectedGoalId(e.target.value)}
              className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-bold text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
            >
              {goals.map(g => (
                <option key={g.id} value={g.id}>
                  {g.title}
                </option>
              ))}
            </select>
          </div>
        )}
      </div>

      {/* Navigation Sub-Tabs */}
      <div className="flex items-center gap-2 p-1 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)] w-fit">
        <button
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('compounding');
          }}
          className={`min-h-[44px] px-4 py-2 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all ${
            activeTab === 'compounding'
              ? 'bg-[var(--accent)] text-[var(--text-inverse)] shadow-xs'
              : 'text-[var(--text-muted)] hover:text-[var(--text)]'
          }`}
        >
          <TrendingUp className="w-3.5 h-3.5" />
          <span>Compounding Metrics ({goalMetrics.length})</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('hierarchy');
          }}
          className={`min-h-[44px] px-4 py-2 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all ${
            activeTab === 'hierarchy'
              ? 'bg-[var(--accent)] text-[var(--text-inverse)] shadow-xs'
              : 'text-[var(--text-muted)] hover:text-[var(--text)]'
          }`}
        >
          <Layers className="w-3.5 h-3.5" />
          <span>6-Level Decomposition ({goalMilestones.length})</span>
        </button>
      </div>

      {/* TAB 1: COMPOUNDING METRICS */}
      {activeTab === 'compounding' && (
        <div className="flex flex-col gap-4">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-sm font-black text-[var(--text)]">
                Cumulative Compounding Engine
              </h3>
              <p className="text-xs text-[var(--text-muted)]">
                Track lifetime compounding hours, financial volume, reps, or distance towards: {selectedGoal?.title}
              </p>
            </div>
            <button
              onClick={() => setIsNewMetricOpen(true)}
              className="min-h-[44px] px-3.5 py-1.5 rounded-xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--text-inverse)] text-xs font-bold flex items-center gap-1.5 shadow-xs transition-all"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>Add Metric</span>
            </button>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {goalMetrics.length === 0 ? (
              <div className="col-span-full p-8 rounded-3xl bg-[var(--surface-raised)] border border-[var(--line)] text-center flex flex-col items-center gap-2">
                <span className="text-3xl">📊</span>
                <p className="text-xs font-bold text-[var(--text)]">No compounding metrics defined for this goal yet</p>
                <p className="text-[11px] text-[var(--text-muted)]">
                  Set a quantifiable target like 10,000 hours of coding, $50,000 savings, or 5,000 pushups.
                </p>
                <button
                  onClick={() => setIsNewMetricOpen(true)}
                  className="mt-2 min-h-[44px] px-4 py-1.5 rounded-xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--text-inverse)] text-xs font-bold shadow-xs"
                >
                  Create Metric
                </button>
              </div>
            ) : (
              goalMetrics.map(metric => {
                const range = Math.max(1, metric.targetValue - metric.baselineValue);
                const currentRel = Math.max(0, metric.currentValue - metric.baselineValue);
                const pct = Math.min(100, Math.round((currentRel / range) * 100));

                return (
                  <div
                    key={metric.id}
                    className="p-5 rounded-3xl bg-[var(--surface-raised)] border border-[var(--line)] shadow-xs flex flex-col justify-between gap-4"
                  >
                    <div>
                      <div className="flex items-center justify-between">
                        <span className="text-xs font-black uppercase text-[var(--accent)] tracking-wider">
                          Cumulative {metric.unit.toUpperCase()}
                        </span>
                        <span className="text-sm font-mono tabular-nums font-black text-[var(--warn)]">
                          {pct}%
                        </span>
                      </div>

                      <div className="flex items-baseline gap-2 mt-2">
                        <span className="text-2xl font-mono tabular-nums font-black text-[var(--text)]">
                          {metric.currentValue.toLocaleString()}
                        </span>
                        <span className="text-xs font-mono tabular-nums text-[var(--text-muted)]">
                          / {metric.targetValue.toLocaleString()} {metric.unit}
                        </span>
                      </div>

                      {/* Progress Track (flat surface, zero gradient) */}
                      <div className="w-full h-3 rounded-full bg-[var(--surface-sunken)] border border-[var(--line)] overflow-hidden mt-3 p-0.5">
                        <div
                          className="h-full rounded-full bg-[var(--accent)] transition-all duration-500"
                          style={{ width: `${pct}%` }}
                        />
                      </div>

                      {/* Baseline vs Target */}
                      <div className="flex items-center justify-between text-[10px] text-[var(--text-muted)] font-mono tabular-nums mt-1">
                        <span>Baseline: {metric.baselineValue}</span>
                        <span>Target: {metric.targetValue}</span>
                      </div>
                    </div>

                    {/* Action Bar */}
                    <div className="pt-3 border-t border-[var(--line)] flex items-center justify-between">
                      <span className="text-[10px] text-[var(--text-muted)] font-mono tabular-nums">
                        {(metric.cumulativeHistory || []).length} progress logs recorded
                      </span>

                      <button
                        onClick={() => {
                          setActiveMetricForLog(metric);
                          setIsLogMetricOpen(true);
                        }}
                        className="min-h-[44px] px-3.5 py-1.5 rounded-xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--text-inverse)] font-bold text-xs flex items-center gap-1 active:scale-95 transition-all shadow-xs"
                      >
                        <Plus className="w-3.5 h-3.5 stroke-[3]" />
                        <span>Log Progress</span>
                      </button>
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
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-sm font-black text-[var(--text)]">
                6-Level Goal Deconstruction Pipeline
              </h3>
              <p className="text-xs text-[var(--text-muted)]">
                Lifetime Goal ➔ Milestone ➔ Phase ➔ Month ➔ Week ➔ Executable Daily Task
              </p>
            </div>
            <button
              onClick={() => setIsNewMilestoneOpen(true)}
              className="min-h-[44px] px-3.5 py-1.5 rounded-xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--text-inverse)] text-xs font-bold flex items-center gap-1 shadow-xs transition-all"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>Add Milestone</span>
            </button>
          </div>

          <div className="flex flex-col gap-2">
            {goalMilestones.length === 0 ? (
              <div className="p-8 rounded-3xl bg-[var(--surface-raised)] border border-[var(--line)] text-center flex flex-col items-center gap-2">
                <span className="text-3xl">🎯</span>
                <p className="text-xs font-bold text-[var(--text)]">No milestones decomposed yet</p>
                <p className="text-[11px] text-[var(--text-muted)]">
                  Break this goal into quarterly phases and actionable weekly milestones.
                </p>
              </div>
            ) : (
              goalMilestones.map((milestone, idx) => (
                <div
                  key={milestone.id}
                  className="p-3.5 rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] flex items-center justify-between gap-3 hover:border-[var(--accent)] transition-all"
                >
                  <div className="flex items-center gap-3">
                    <button
                      onClick={() => toggleMilestone(milestone.id)}
                      aria-label={milestone.completed ? `Unmark ${milestone.title}` : `Complete ${milestone.title}`}
                      className="min-h-[44px] min-w-[44px] flex items-center justify-center text-lg hover:scale-105 transition-transform"
                    >
                      {milestone.completed ? (
                        <CheckCircle2 className="w-5 h-5 text-[var(--accent)]" />
                      ) : (
                        <Circle className="w-5 h-5 text-[var(--text-muted)]" />
                      )}
                    </button>
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="text-[10px] font-mono tabular-nums font-bold px-1.5 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--accent)] border border-[var(--line)]">
                          Level {idx + 1}
                        </span>
                        <h4 className={`text-xs font-bold ${milestone.completed ? 'line-through text-[var(--text-muted)]' : 'text-[var(--text)]'}`}>
                          {milestone.title}
                        </h4>
                      </div>
                      <span className="text-[10px] font-mono tabular-nums text-[var(--text-muted)]">
                        Target Date: {milestone.targetDate}
                      </span>
                    </div>
                  </div>

                  <button
                    onClick={() => handleGenerateTaskFromMilestone(milestone)}
                    className="min-h-[44px] px-3 py-1 rounded-xl bg-[var(--surface-sunken)] text-[var(--text)] border border-[var(--line)] hover:border-[var(--accent)] text-[11px] font-bold flex items-center gap-1 active:scale-95 transition-all"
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
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 animate-fade-in">
          <div className="w-full max-w-sm rounded-3xl bg-[var(--surface-raised)] border border-[var(--line)] shadow-2xl p-5 flex flex-col gap-4 text-[var(--text)]">
            <div>
              <h3 className="text-sm font-black text-[var(--text)]">
                Log Compounding Progress
              </h3>
              <p className="text-xs text-[var(--text-muted)]">
                Accumulate delta towards target in {activeMetricForLog.unit}
              </p>
            </div>

            <form onSubmit={handleLogProgress} className="flex flex-col gap-3 text-xs">
              <div>
                <label className="block text-[11px] font-bold text-[var(--text-muted)] mb-1">
                  Delta Added (+ {activeMetricForLog.unit})
                </label>
                <input
                  type="number"
                  step="any"
                  required
                  placeholder="e.g. 5"
                  value={deltaInput}
                  onChange={e => setDeltaInput(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] text-base font-mono tabular-nums font-bold focus:outline-none focus:border-[var(--accent)]"
                />
              </div>

              <div>
                <label className="block text-[11px] font-bold text-[var(--text-muted)] mb-1">
                  Session Notes (Optional)
                </label>
                <input
                  type="text"
                  placeholder="What was completed in this increment?"
                  value={logNotes}
                  onChange={e => setLogNotes(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
                />
              </div>

              <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
                <button
                  type="button"
                  onClick={() => setIsLogMetricOpen(false)}
                  className="min-h-[44px] px-3.5 py-1.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-bold text-[var(--text-muted)] hover:text-[var(--text)]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] px-4 py-1.5 rounded-xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--text-inverse)] font-bold text-xs shadow-xs"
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
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 animate-fade-in">
          <div className="w-full max-w-sm rounded-3xl bg-[var(--surface-raised)] border border-[var(--line)] shadow-2xl p-5 flex flex-col gap-4 text-[var(--text)]">
            <div>
              <h3 className="text-sm font-black text-[var(--text)]">
                New Compounding Metric
              </h3>
              <p className="text-xs text-[var(--text-muted)]">
                Measurable unit of accumulation for this goal
              </p>
            </div>

            <form onSubmit={handleAddMetric} className="flex flex-col gap-3 text-xs">
              <div>
                <label className="block text-[11px] font-bold text-[var(--text-muted)] mb-1">Unit of Measurement</label>
                <input
                  type="text"
                  required
                  placeholder="hours, pages, usd, km, reps"
                  value={newMetricUnit}
                  onChange={e => setNewMetricUnit(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
                />
              </div>

              <div className="grid grid-cols-2 gap-2">
                <div>
                  <label className="block text-[11px] font-bold text-[var(--text-muted)] mb-1">Baseline Value</label>
                  <input
                    type="number"
                    value={newMetricBaseline}
                    onChange={e => setNewMetricBaseline(e.target.value)}
                    className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] font-mono tabular-nums focus:outline-none focus:border-[var(--accent)]"
                  />
                </div>
                <div>
                  <label className="block text-[11px] font-bold text-[var(--text-muted)] mb-1">Target Value</label>
                  <input
                    type="number"
                    value={newMetricTarget}
                    onChange={e => setNewMetricTarget(e.target.value)}
                    className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] font-mono tabular-nums focus:outline-none focus:border-[var(--accent)]"
                  />
                </div>
              </div>

              <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
                <button
                  type="button"
                  onClick={() => setIsNewMetricOpen(false)}
                  className="min-h-[44px] px-3.5 py-1.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-bold text-[var(--text-muted)] hover:text-[var(--text)]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] px-4 py-1.5 rounded-xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--text-inverse)] font-bold text-xs shadow-xs"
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
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 animate-fade-in">
          <div className="w-full max-w-sm rounded-3xl bg-[var(--surface-raised)] border border-[var(--line)] shadow-2xl p-5 flex flex-col gap-4 text-[var(--text)]">
            <div>
              <h3 className="text-sm font-black text-[var(--text)]">
                Add Hierarchical Milestone
              </h3>
              <p className="text-xs text-[var(--text-muted)]">
                Decompose target into next sequential stepping stone
              </p>
            </div>

            <form onSubmit={handleAddMilestone} className="flex flex-col gap-3 text-xs">
              <div>
                <label className="block text-[11px] font-bold text-[var(--text-muted)] mb-1">Milestone Title</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Complete Phase 1 Foundations"
                  value={newMilestoneTitle}
                  onChange={e => setNewMilestoneTitle(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
                />
              </div>

              <div>
                <label className="block text-[11px] font-bold text-[var(--text-muted)] mb-1">Target Date</label>
                <input
                  type="date"
                  value={newMilestoneDate}
                  onChange={e => setNewMilestoneDate(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] font-mono tabular-nums focus:outline-none focus:border-[var(--accent)]"
                />
              </div>

              <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
                <button
                  type="button"
                  onClick={() => setIsNewMilestoneOpen(false)}
                  className="min-h-[44px] px-3.5 py-1.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-bold text-[var(--text-muted)] hover:text-[var(--text)]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] px-4 py-1.5 rounded-xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--text-inverse)] font-bold text-xs shadow-xs"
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
