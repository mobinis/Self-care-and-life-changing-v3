import React, { useState, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import {
  TransformationDomain,
  BaselineStatus,
  ConnectedGoal
} from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import {
  X,
  Target,
  Calendar,
  Clock,
  CheckCircle2,
  Plus,
  Check
} from 'lucide-react';
import {
  getDomainGroupCategory,
  getDomainPresets,
  calculateDomainVitality,
  DomainActionPreset
} from '../../services/relationshipEngine';

interface DomainDetailModalProps {
  domain: TransformationDomain;
  isOpen: boolean;
  onClose: () => void;
}

export const DomainDetailModal: React.FC<DomainDetailModalProps> = ({
  domain,
  isOpen,
  onClose
}) => {
  const {
    state,
    updateTransformationDomain,
    scheduleDomainAction,
    linkHabitToTransformationDomain,
    unlinkHabitFromTransformationDomain,
    addConnectedGoal,
    updateConnectedGoal,
    awardXp,
    showToast
  } = useApp();

  const [activeTab, setActiveTab] = useState<
    'overview' | 'protocols' | 'habits' | 'baseline' | 'goals' | 'schedule'
  >('overview');

  const [vision, setVision] = useState(domain.vision);
  const [desiredOutcome, setDesiredOutcome] = useState(domain.desiredOutcome);
  const [whyItMatters, setWhyItMatters] = useState(domain.whyItMatters);
  const [notes] = useState(domain.notes || '');

  const [baselineStatus, setBaselineStatus] = useState<BaselineStatus>(domain.baseline.status);
  const [metricLabel, setMetricLabel] = useState(domain.baseline.metricLabel || '');
  const [currentValue, setCurrentValue] = useState(domain.baseline.currentValue?.toString() || '');
  const [targetValue, setTargetValue] = useState(domain.baseline.targetValue?.toString() || '');
  const [qualitativeNotes, setQualitativeNotes] = useState(domain.baseline.qualitativeNotes || '');

  const todayStr = DateUtils.todayStr();
  const [actionTitle, setActionTitle] = useState('');
  const [actionDuration, setActionDuration] = useState<number>(30);
  const [actionDate, setActionDate] = useState<string>(todayStr);
  const [actionTime, setActionTime] = useState<string>('10:00');

  const [newGoalTitle, setNewGoalTitle] = useState('');
  const [isAddingGoal, setIsAddingGoal] = useState(false);
  const [milestoneInputs, setMilestoneInputs] = useState<Record<string, string>>({});

  const vitality = useMemo(() => {
    return calculateDomainVitality(domain, state, todayStr);
  }, [domain, state, todayStr]);

  const presets = useMemo(() => {
    return getDomainPresets(domain.key);
  }, [domain.key]);

  const activeHabits = useMemo(() => {
    return state.nodes.filter(n => n.p !== '0' && !n.isArchived);
  }, [state.nodes]);

  const linkedGoals = (state.connectedGoals || []).filter(
    g => g.domainId === domain.id || domain.goalIds?.includes(g.id)
  );

  if (!isOpen) return null;

  const category = getDomainGroupCategory(domain.key);
  const categoryLabel =
    category === 'vitality'
      ? 'Physical & Vitality'
      : category === 'capability'
      ? 'Mind & Capability'
      : 'Social & Environment';

  const handleSaveOverview = () => {
    updateTransformationDomain(domain.id, {
      vision,
      desiredOutcome,
      whyItMatters,
      notes
    });
    soundManager.playChime('success');
    showToast('Domain vision & notes saved');
  };

  const handleSaveBaseline = () => {
    updateTransformationDomain(domain.id, {
      baseline: {
        status: baselineStatus,
        metricLabel: metricLabel.trim() || undefined,
        currentValue: currentValue.trim() || undefined,
        targetValue: targetValue.trim() || undefined,
        qualitativeNotes: qualitativeNotes.trim() || undefined,
        lastAssessedDate: todayStr
      }
    });
    soundManager.playChime('success');
    showToast('Baseline assessment updated');
  };

  const handleScheduleAction = (e: React.FormEvent) => {
    e.preventDefault();
    if (!actionTitle.trim()) return;

    scheduleDomainAction(
      domain.id,
      actionTitle.trim(),
      actionDuration,
      actionDate,
      actionTime
    );

    setActionTitle('');
    soundManager.playChime('success');
    showToast(`Scheduled "${actionTitle.trim()}" in Time Blocking`);
  };

  const handleSchedulePreset = (preset: DomainActionPreset, duration: number = preset.durationMinutes) => {
    scheduleDomainAction(
      domain.id,
      preset.title,
      duration,
      todayStr,
      preset.defaultStartTime || '11:00'
    );
    soundManager.playChime('success');
    showToast(`Scheduled "${preset.title}" (${duration}m) in Time Blocking`);
  };

  const handleToggleHabitLink = (habitId: string) => {
    const isCurrentlyLinked = (domain.habitIds || []).includes(habitId);
    if (isCurrentlyLinked) {
      unlinkHabitFromTransformationDomain(domain.id, habitId);
    } else {
      linkHabitToTransformationDomain(domain.id, habitId);
    }
  };

  const handleCreateGoal = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newGoalTitle.trim()) return;

    const createdGoal = addConnectedGoal({
      title: newGoalTitle.trim(),
      description: `Target goal in ${domain.name}`,
      domainId: domain.id,
      priority: 'high',
      status: 'active',
      skillIds: [],
      taskIds: [],
      habitIds: [],
      milestones: [
        { id: `m_${Date.now()}_1`, title: 'Initial milestone practice', isCompleted: false },
        { id: `m_${Date.now()}_2`, title: 'Consolidated routine consistency', isCompleted: false }
      ],
      tags: [domain.key]
    });

    updateTransformationDomain(domain.id, {
      goalIds: [...(domain.goalIds || []), createdGoal.id]
    });

    setNewGoalTitle('');
    setIsAddingGoal(false);
    soundManager.playChime('success');
    showToast(`Created Goal for ${domain.name}`);
  };

  const handleToggleMilestone = (goal: ConnectedGoal, milestoneId: string) => {
    const updatedMilestones = (goal.milestones || []).map(m => {
      if (m.id === milestoneId) {
        const nextState = !m.isCompleted;
        if (nextState) {
          awardXp(10, 'Goal milestone completed');
          soundManager.playChime('levelUp');
          showToast('Milestone completed (+10 XP)');
        } else {
          soundManager.playChime('click');
        }
        return { ...m, isCompleted: nextState, completedAt: nextState ? Date.now() : undefined };
      }
      return m;
    });

    updateConnectedGoal(goal.id, { milestones: updatedMilestones });
  };

  const handleAddMilestoneToGoal = (goalId: string) => {
    const title = (milestoneInputs[goalId] || '').trim();
    if (!title) return;

    const goal = linkedGoals.find(g => g.id === goalId);
    if (!goal) return;

    const newMilestone = {
      id: `m_${Date.now()}_${Math.random().toString(36).substring(2, 6)}`,
      title,
      isCompleted: false
    };

    updateConnectedGoal(goalId, {
      milestones: [...(goal.milestones || []), newMilestone]
    });

    setMilestoneInputs(prev => ({ ...prev, [goalId]: '' }));
    soundManager.playChime('click');
    showToast('Milestone added');
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="domain-detail-title"
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/80"
    >
      <div className="relative w-full max-w-xl max-h-[90vh] flex flex-col rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-[var(--text-primary)] overflow-hidden">
        {/* Header Bar */}
        <div className="p-4 sm:p-5 border-b border-[var(--border-subtle)] flex items-center justify-between gap-3 bg-[var(--bg-raised)]">
          <div className="flex items-center gap-3 min-w-0">
            <span className="text-3xl p-2 rounded-2xl bg-[var(--bg-surface)] border border-[var(--primary)] shrink-0">
              {domain.icon}
            </span>
            <div className="min-w-0">
              <div className="flex items-center gap-2 flex-wrap">
                <span className="text-[10px] font-semibold uppercase tracking-wider text-[var(--info)] px-2 py-0.5 rounded-full bg-[var(--bg-surface)] border border-[var(--info)]">
                  {categoryLabel}
                </span>
                <span className="text-[11px] text-[var(--text-muted)] font-mono tabular-nums">
                  {vitality.momentumLabel} • {vitality.score}% Vitality
                </span>
              </div>
              <h2
                id="domain-detail-title"
                className="text-base sm:text-lg font-semibold break-words tracking-tight text-[var(--text-primary)] mt-0.5 leading-snug"
              >
                {domain.name}
              </h2>
            </div>
          </div>
          <button
            type="button"
            aria-label="Close modal"
            onClick={() => {
              soundManager.playChime('click');
              onClose();
            }}
            className="min-w-[44px] min-h-[44px] rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center transition-colors shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Navigation Tabs */}
        <div className="grid grid-cols-3 sm:grid-cols-6 gap-1 p-1.5 mx-3 mt-2.5 rounded-2xl bg-[var(--bg-canvas)] border border-[var(--border-subtle)] text-xs font-semibold">
          {(
            [
              { id: 'overview', label: 'Vision' },
              { id: 'protocols', label: 'Protocols' },
              { id: 'habits', label: `Habits (${(domain.habitIds || []).length})` },
              { id: 'baseline', label: 'Baseline' },
              { id: 'goals', label: `Goals (${linkedGoals.length})` },
              { id: 'schedule', label: 'Schedule' }
            ] as const
          ).map(tab => (
            <button
              key={tab.id}
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab(tab.id);
              }}
              className={`min-h-[44px] px-2 rounded-xl transition-colors tabular-nums truncate ${
                activeTab === tab.id
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        {/* Scrollable Content Body */}
        <div className="p-4 overflow-y-auto space-y-4 flex-1">
          {/* TAB 1: OVERVIEW & VISION */}
          {activeTab === 'overview' && (
            <div className="space-y-4">
              <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--primary)] flex items-center justify-between gap-3 flex-wrap">
                <div className="flex items-center gap-3">
                  <div className="w-10 h-10 rounded-xl bg-[var(--bg-surface)] border border-[var(--primary)] flex items-center justify-center font-mono tabular-nums font-semibold text-sm text-[var(--good)] shrink-0">
                    {vitality.score}%
                  </div>
                  <div>
                    <div className="text-xs font-semibold text-[var(--text-primary)]">
                      Vitality: {vitality.momentumLabel}
                    </div>
                    <div className="text-[11px] text-[var(--text-muted)] tabular-nums">
                      {vitality.completedBlocksCount} blocks completed • {vitality.linkedHabitsCount} habits linked
                    </div>
                  </div>
                </div>

                <button
                  type="button"
                  onClick={() => setActiveTab('protocols')}
                  className="min-h-[44px] px-3.5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity shrink-0"
                >
                  View Protocols
                </button>
              </div>

              <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)]">
                <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider block mb-1.5">
                  Personal Vision
                </label>
                <textarea
                  value={vision}
                  onChange={e => setVision(e.target.value)}
                  rows={2}
                  className="w-full p-2.5 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden leading-relaxed resize-none"
                  placeholder="Describe your long-term desired standard..."
                />
              </div>

              <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)]">
                <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider block mb-1.5">
                  Desired Outcome
                </label>
                <textarea
                  value={desiredOutcome}
                  onChange={e => setDesiredOutcome(e.target.value)}
                  rows={2}
                  className="w-full p-2.5 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden leading-relaxed resize-none"
                  placeholder="What tangible changes will you see and feel?"
                />
              </div>

              <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)]">
                <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider block mb-1.5">
                  Why It Matters
                </label>
                <textarea
                  value={whyItMatters}
                  onChange={e => setWhyItMatters(e.target.value)}
                  rows={2}
                  className="w-full p-2.5 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden leading-relaxed resize-none"
                  placeholder="Connect this area to your priorities and direction..."
                />
              </div>

              <button
                type="button"
                onClick={handleSaveOverview}
                className="w-full min-h-[44px] rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity flex items-center justify-center gap-1.5"
              >
                <CheckCircle2 className="w-4 h-4" />
                <span>Save Vision &amp; Outcomes</span>
              </button>
            </div>
          )}

          {/* TAB 2: PROTOCOLS & PRESETS */}
          {activeTab === 'protocols' && (
            <div className="space-y-3">
              <div className="p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--primary)] text-xs text-[var(--text-muted)]">
                <p>
                  Evidence-grounded protocols for <strong className="text-[var(--text-primary)]">{domain.name}</strong>. Schedule any action directly into your timeline.
                </p>
              </div>

              <div className="grid grid-cols-1 gap-2.5">
                {presets.map(p => (
                  <div
                    key={p.id}
                    className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex flex-col gap-2 hover:border-[var(--primary)] transition-colors"
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <h4 className="text-xs font-semibold text-[var(--text-primary)]">
                          {p.title}
                        </h4>
                        <p className="text-[11px] text-[var(--text-muted)] mt-0.5 leading-relaxed">
                          {p.description}
                        </p>
                      </div>
                      <span className="text-[11px] font-mono tabular-nums px-2 py-0.5 rounded-md bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-[var(--warn)] font-semibold shrink-0">
                        {p.durationMinutes}m
                      </span>
                    </div>

                    <div className="flex items-center justify-between pt-2 border-t border-[var(--border-subtle)] flex-wrap gap-2">
                      <div className="flex items-center gap-1.5 flex-wrap">
                        {p.tags.map(t => (
                          <span key={t} className="text-[10px] text-[var(--text-muted)] font-mono">
                            #{t}
                          </span>
                        ))}
                      </div>

                      <div className="flex items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => handleSchedulePreset(p, 15)}
                          className="min-h-[44px] px-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-[var(--warn)] text-xs font-semibold hover:border-[var(--warn)] tabular-nums"
                          title="Schedule 15m Quick Version"
                        >
                          15m
                        </button>
                        <button
                          type="button"
                          onClick={() => handleSchedulePreset(p, p.durationMinutes)}
                          className="min-h-[44px] px-3.5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center gap-1.5 tabular-nums"
                        >
                          <Plus className="w-3.5 h-3.5" />
                          <span>Schedule {p.durationMinutes}m</span>
                        </button>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* TAB 3: HABIT LINKER */}
          {activeTab === 'habits' && (
            <div className="space-y-3">
              <div className="p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--primary)] text-xs text-[var(--text-muted)]">
                <p>
                  Link existing habits to <strong className="text-[var(--text-primary)]">{domain.name}</strong>. Linked completions update this domain&apos;s activity summary automatically.
                </p>
              </div>

              {activeHabits.length === 0 ? (
                <div className="p-6 text-center text-xs text-[var(--text-muted)]">
                  No active habits yet. Create a practice first to link it here.
                </div>
              ) : (
                <div className="grid grid-cols-1 gap-2">
                  {activeHabits.map(h => {
                    const isLinked = (domain.habitIds || []).includes(h.id);
                    return (
                      <button
                        type="button"
                        key={h.id}
                        aria-pressed={isLinked}
                        onClick={() => handleToggleHabitLink(h.id)}
                        className={`w-full min-h-[44px] p-3 rounded-2xl border text-left transition-colors flex items-center justify-between gap-3 ${
                          isLinked
                            ? 'bg-[var(--bg-raised)] border-[var(--primary)] text-[var(--text-primary)]'
                            : 'bg-[var(--bg-surface)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:border-[var(--primary)]'
                        }`}
                      >
                        <div className="flex items-center gap-2.5 min-w-0">
                          <span className="text-xl p-1.5 rounded-xl bg-[var(--bg-canvas)] border border-[var(--border-subtle)] shrink-0">
                            {h.e || '✨'}
                          </span>
                          <div className="min-w-0 flex-1">
                            <div className="text-xs font-semibold break-words leading-tight text-[var(--text-primary)]">
                              {h.n}
                            </div>
                            <div className="text-[11px] text-[var(--text-muted)] break-words leading-tight mt-0.5">
                              {h.ifThenAnchor || 'Practice cue'}
                            </div>
                          </div>
                        </div>

                        <div
                          className={`w-6 h-6 rounded-lg flex items-center justify-center shrink-0 border transition-colors ${
                            isLinked
                              ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                              : 'bg-[var(--bg-canvas)] border-[var(--border-subtle)] text-transparent'
                          }`}
                        >
                          <Check className="w-3.5 h-3.5" />
                        </div>
                      </button>
                    );
                  })}
                </div>
              )}
            </div>
          )}

          {/* TAB 4: VOLUNTARY BASELINE ASSESSMENT */}
          {activeTab === 'baseline' && (
            <div className="space-y-4">
              <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] space-y-2">
                <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase tracking-wider block">
                  Voluntary Baseline Status
                </label>
                <div className="grid grid-cols-3 gap-2">
                  {(['not_measured', 'measured', 'prefer_not_to_say'] as BaselineStatus[]).map(st => (
                    <button
                      key={st}
                      type="button"
                      onClick={() => setBaselineStatus(st)}
                      className={`min-h-[44px] px-2 rounded-xl text-xs font-semibold border transition-colors ${
                        baselineStatus === st
                          ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                          : 'bg-[var(--bg-surface)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                      }`}
                    >
                      {st === 'not_measured' && 'Unmeasured'}
                      {st === 'measured' && 'Measured'}
                      {st === 'prefer_not_to_say' && 'Private'}
                    </button>
                  ))}
                </div>
                <p className="text-[11px] text-[var(--text-muted)]">
                  Non-judgmental baseline tracking. All entries stay locally on your device.
                </p>
              </div>

              {baselineStatus === 'measured' && (
                <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] space-y-3">
                  <div>
                    <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase block mb-1">
                      Measurement Metric
                    </label>
                    <input
                      type="text"
                      value={metricLabel}
                      onChange={e => setMetricLabel(e.target.value)}
                      placeholder="e.g. Daily Water (L), Pushup Reps, Deep Work Hours"
                      className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden"
                    />
                  </div>

                  <div className="grid grid-cols-2 gap-2">
                    <div>
                      <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase block mb-1">
                        Current Baseline
                      </label>
                      <input
                        type="text"
                        value={currentValue}
                        onChange={e => setCurrentValue(e.target.value)}
                        placeholder="e.g. 1.5L / day"
                        className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden"
                      />
                    </div>
                    <div>
                      <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase block mb-1">
                        Target Standard
                      </label>
                      <input
                        type="text"
                        value={targetValue}
                        onChange={e => setTargetValue(e.target.value)}
                        placeholder="e.g. 3.0L / day"
                        className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden"
                      />
                    </div>
                  </div>

                  <div>
                    <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase block mb-1">
                      Observations &amp; Context
                    </label>
                    <textarea
                      value={qualitativeNotes}
                      onChange={e => setQualitativeNotes(e.target.value)}
                      rows={2}
                      placeholder="Notes about your current baseline and constraints..."
                      className="w-full p-2.5 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden resize-none"
                    />
                  </div>
                </div>
              )}

              <button
                type="button"
                onClick={handleSaveBaseline}
                className="w-full min-h-[44px] rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity flex items-center justify-center gap-1.5"
              >
                <CheckCircle2 className="w-4 h-4" />
                <span>Save Baseline Assessment</span>
              </button>
            </div>
          )}

          {/* TAB 5: LINKED GOALS */}
          {activeTab === 'goals' && (
            <div className="space-y-4">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold text-[var(--text-muted)] tabular-nums">
                  Target Goals ({linkedGoals.length})
                </span>
                <button
                  type="button"
                  onClick={() => setIsAddingGoal(!isAddingGoal)}
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--warn)] hover:border-[var(--warn)] flex items-center gap-1.5"
                >
                  <Plus className="w-3.5 h-3.5" />
                  <span>Add Goal</span>
                </button>
              </div>

              {isAddingGoal && (
                <form
                  onSubmit={handleCreateGoal}
                  className="p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--primary)] space-y-2"
                >
                  <input
                    type="text"
                    value={newGoalTitle}
                    onChange={e => setNewGoalTitle(e.target.value)}
                    placeholder={`Goal title for ${domain.name}...`}
                    className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden"
                    required
                  />
                  <div className="flex justify-end gap-2">
                    <button
                      type="button"
                      onClick={() => setIsAddingGoal(false)}
                      className="min-h-[44px] px-3 text-xs font-semibold text-[var(--text-muted)]"
                    >
                      Cancel
                    </button>
                    <button
                      type="submit"
                      className="min-h-[44px] px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
                    >
                      Create
                    </button>
                  </div>
                </form>
              )}

              {linkedGoals.length === 0 ? (
                <div className="p-6 text-center text-xs text-[var(--text-muted)]">
                  No goals linked to this domain yet. Add a goal above to track milestones.
                </div>
              ) : (
                <div className="space-y-2">
                  {linkedGoals.map(g => (
                    <div
                      key={g.id}
                      className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] space-y-2.5"
                    >
                      <div className="flex items-center justify-between gap-2 flex-wrap">
                        <div className="min-w-0 flex-1">
                          <h4 className="text-xs font-semibold text-[var(--text-primary)] break-words leading-tight">
                            {g.title}
                          </h4>
                          {g.description && (
                            <p className="text-[11px] text-[var(--text-muted)] break-words leading-snug mt-0.5">
                              {g.description}
                            </p>
                          )}
                        </div>
                        <div className="flex items-center gap-2 shrink-0">
                          <button
                            type="button"
                            onClick={() => {
                              scheduleDomainAction(
                                domain.id,
                                `Focus: ${g.title}`,
                                45,
                                todayStr,
                                '10:00'
                              );
                              soundManager.playChime('success');
                              showToast(`Scheduled focus block for "${g.title}"`);
                            }}
                            className="min-h-[44px] px-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--warn)] hover:border-[var(--warn)] transition-colors flex items-center gap-1.5"
                          >
                            <Clock className="w-3.5 h-3.5" />
                            <span>Schedule</span>
                          </button>
                          <span className="text-xs font-mono tabular-nums font-semibold text-[var(--good)]">
                            {g.progressPercent}%
                          </span>
                        </div>
                      </div>

                      <div className="w-full h-1.5 rounded-full bg-[var(--bg-canvas)] overflow-hidden">
                        <div
                          className="h-full bg-[var(--primary)] transition-all"
                          style={{ width: `${g.progressPercent}%` }}
                        />
                      </div>

                      {g.milestones && g.milestones.length > 0 && (
                        <div className="space-y-1.5 pt-1 border-t border-[var(--border-subtle)]">
                          {g.milestones.map(m => (
                            <button
                              key={m.id}
                              type="button"
                              onClick={() => handleToggleMilestone(g, m.id)}
                              className={`w-full min-h-[44px] px-3 rounded-xl border flex items-center justify-between text-left transition-colors ${
                                m.isCompleted
                                  ? 'bg-[var(--bg-surface)] border-[var(--primary)] text-[var(--good)]'
                                  : 'bg-[var(--bg-canvas)] border-[var(--border-subtle)] text-[var(--text-secondary)] hover:border-[var(--primary)]'
                              }`}
                            >
                              <div className="flex items-center gap-2 min-w-0">
                                <div
                                  className={`w-4 h-4 rounded-md border flex items-center justify-center shrink-0 ${
                                    m.isCompleted
                                      ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                                      : 'border-[var(--border-subtle)]'
                                  }`}
                                >
                                  {m.isCompleted && <Check className="w-3 h-3" />}
                                </div>
                                <span className={`text-xs truncate ${m.isCompleted ? 'line-through opacity-75' : ''}`}>
                                  {m.title}
                                </span>
                              </div>
                              {m.isCompleted && (
                                <span className="text-[10px] font-mono text-[var(--good)] shrink-0">Done</span>
                              )}
                            </button>
                          ))}
                        </div>
                      )}

                      <div className="flex items-center gap-1.5 pt-1">
                        <input
                          type="text"
                          value={milestoneInputs[g.id] || ''}
                          onChange={e =>
                            setMilestoneInputs(prev => ({ ...prev, [g.id]: e.target.value }))
                          }
                          onKeyDown={e => {
                            if (e.key === 'Enter') {
                              e.preventDefault();
                              handleAddMilestoneToGoal(g.id);
                            }
                          }}
                          placeholder="Add milestone step..."
                          className="flex-1 min-h-[44px] px-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] outline-hidden focus:border-[var(--primary)]"
                        />
                        <button
                          type="button"
                          onClick={() => handleAddMilestoneToGoal(g.id)}
                          className="min-h-[44px] px-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--good)] hover:border-[var(--primary)] transition-colors flex items-center gap-1 shrink-0"
                        >
                          <Plus className="w-3.5 h-3.5" />
                          <span>Add</span>
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}

          {/* TAB 6: TIME BLOCKING SCHEDULER */}
          {activeTab === 'schedule' && (
            <div className="space-y-4">
              <div className="p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--warn)] flex items-start gap-2.5 text-xs text-[var(--text-secondary)]">
                <Calendar className="w-4 h-4 shrink-0 mt-0.5 text-[var(--warn)]" />
                <p className="text-[11px] leading-relaxed">
                  <strong className="text-[var(--text-primary)]">Time Blocking: </strong>
                  Schedule practical actions directly into your Day/Week timeline.
                </p>
              </div>

              <form
                onSubmit={handleScheduleAction}
                className="p-4 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] space-y-3"
              >
                <div>
                  <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase block mb-1">
                    Action / Practice Title
                  </label>
                  <input
                    type="text"
                    value={actionTitle}
                    onChange={e => setActionTitle(e.target.value)}
                    placeholder={`e.g. 20m ${domain.name} Routine...`}
                    className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden"
                    required
                  />
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  <div>
                    <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase block mb-1">
                      Target Date
                    </label>
                    <input
                      type="date"
                      value={actionDate}
                      onChange={e => setActionDate(e.target.value)}
                      className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden"
                    />
                  </div>
                  <div>
                    <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase block mb-1">
                      Start Time
                    </label>
                    <input
                      type="time"
                      value={actionTime}
                      onChange={e => setActionTime(e.target.value)}
                      className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:border-[var(--primary)] outline-hidden"
                    />
                  </div>
                </div>

                <div>
                  <label className="text-[11px] font-semibold text-[var(--text-muted)] uppercase block mb-1.5 tabular-nums">
                    Duration: {actionDuration} minutes
                  </label>
                  <div className="grid grid-cols-4 gap-2">
                    {[15, 30, 45, 60].map(mins => (
                      <button
                        key={mins}
                        type="button"
                        onClick={() => setActionDuration(mins)}
                        className={`min-h-[44px] rounded-xl text-xs font-semibold tabular-nums border transition-colors ${
                          actionDuration === mins
                            ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                            : 'bg-[var(--bg-surface)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                        }`}
                      >
                        {mins}m
                      </button>
                    ))}
                  </div>
                </div>

                <button
                  type="submit"
                  className="w-full min-h-[44px] rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity flex items-center justify-center gap-1.5 mt-2"
                >
                  <Calendar className="w-4 h-4" />
                  <span>Schedule in Time Blocks</span>
                </button>
              </form>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
