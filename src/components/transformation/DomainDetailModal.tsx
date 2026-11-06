import React, { useState, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import {
  TransformationDomain,
  BaselineStatus,
  ConnectedGoal,
  ConnectedTask
} from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import {
  X,
  Target,
  Sparkles,
  Calendar,
  Clock,
  Compass,
  CheckCircle2,
  ChevronRight,
  Plus,
  Flame,
  Info,
  Edit3,
  BookOpen,
  Activity,
  Layers,
  Link,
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
    awardCoins,
    showToast
  } = useApp();

  const [activeTab, setActiveTab] = useState<'overview' | 'protocols' | 'habits' | 'baseline' | 'goals' | 'schedule'>('overview');

  // Form states for editable fields
  const [vision, setVision] = useState(domain.vision);
  const [desiredOutcome, setDesiredOutcome] = useState(domain.desiredOutcome);
  const [whyItMatters, setWhyItMatters] = useState(domain.whyItMatters);
  const [notes, setNotes] = useState(domain.notes || '');

  // Baseline states
  const [baselineStatus, setBaselineStatus] = useState<BaselineStatus>(domain.baseline.status);
  const [metricLabel, setMetricLabel] = useState(domain.baseline.metricLabel || '');
  const [currentValue, setCurrentValue] = useState(domain.baseline.currentValue?.toString() || '');
  const [targetValue, setTargetValue] = useState(domain.baseline.targetValue?.toString() || '');
  const [qualitativeNotes, setQualitativeNotes] = useState(domain.baseline.qualitativeNotes || '');

  // 1-Tap Scheduling Action form (BQ-017)
  const todayStr = new Date().toISOString().split('T')[0];
  const [actionTitle, setActionTitle] = useState('');
  const [actionDuration, setActionDuration] = useState<number>(30);
  const [actionDate, setActionDate] = useState<string>(todayStr);
  const [actionTime, setActionTime] = useState<string>('10:00');

  // Quick goal creation
  const [newGoalTitle, setNewGoalTitle] = useState('');
  const [isAddingGoal, setIsAddingGoal] = useState(false);
  const [milestoneInputs, setMilestoneInputs] = useState<Record<string, string>>({});

  // Dynamic Vitality & Presets
  const vitality = useMemo(() => {
    return calculateDomainVitality(domain, state, todayStr);
  }, [domain, state, todayStr]);

  const presets = useMemo(() => {
    return getDomainPresets(domain.key);
  }, [domain.key]);

  // All active habits from habit sanctuary
  const activeHabits = useMemo(() => {
    return state.nodes.filter(n => n.p !== '0' && !n.isArchived);
  }, [state.nodes]);

  // Linked Goals & Tasks from shared state
  const linkedGoals = (state.connectedGoals || []).filter(
    g => g.domainId === domain.id || domain.goalIds?.includes(g.id)
  );

  const linkedTasks = (state.connectedTasks || []).filter(
    t => t.domainId === domain.id || domain.taskIds?.includes(t.id)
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
      notes,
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
        lastAssessedDate: todayStr,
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
        { id: `m_${Date.now()}_2`, title: 'Consolidated routine consistency', isCompleted: false },
      ],
      tags: [domain.key],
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
          showToast(`Milestone completed (+10 XP)`);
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
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/80 backdrop-blur-md animate-fade-in">
      <div className="relative w-full max-w-xl max-h-[90vh] flex flex-col rounded-3xl bg-[#18201B]/95 border border-[#384A41] shadow-2xl text-[#F4F7F4] overflow-hidden light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]">
        {/* Header Bar */}
        <div className="p-4 sm:p-5 border-b border-[#384A41]/60 flex items-center justify-between gap-3 bg-gradient-to-r from-[#242D29]/60 to-[#1B211E]/80 light:from-[#F0F8F3] light:to-white">
          <div className="flex items-center gap-3 min-w-0">
            <span className="text-3xl p-2 rounded-2xl bg-[#25322B] border border-[#3D7D62]/40 shadow-xs shrink-0 light:bg-[#EFECE6] light:border-[#E5E3DA]">
              {domain.icon}
            </span>
            <div className="min-w-0">
              <div className="flex items-center gap-2">
                <span className="text-[10px] font-bold uppercase tracking-wider text-[#06B6D4] px-2 py-0.5 rounded-full bg-[#06B6D4]/10 border border-[#06B6D4]/20">
                  {categoryLabel}
                </span>
                <span className="text-[10px] text-[#859A90] font-mono">
                  {vitality.momentumLabel} • {vitality.score}% Vitality
                </span>
              </div>
              <h2 className="text-base sm:text-lg font-black break-words tracking-tight text-[#F4F7F4] light:text-[#1C221E] mt-0.5 leading-snug">
                {domain.name}
              </h2>
            </div>
          </div>
          <button
            onClick={() => {
              soundManager.playChime('click');
              onClose();
            }}
            className="w-9 h-9 rounded-2xl bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-white flex items-center justify-center transition-all hover:scale-105 active:scale-95 shrink-0 light:bg-[#F7F6F2] light:border-[#E5E3DA]"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Navigation Tabs */}
        <div className="grid grid-cols-6 gap-1 p-1 mx-3 mt-2.5 rounded-2xl bg-[#121614] border border-[#384A41]/40 text-xs font-bold light:bg-[#F2F1EC] light:border-[#E5E3DA]">
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('overview');
            }}
            className={`py-2 px-1 rounded-xl transition-all ${
              activeTab === 'overview'
                ? 'bg-[#3D7D62] text-white shadow-xs'
                : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
            }`}
          >
            Vision
          </button>
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('protocols');
            }}
            className={`py-2 px-1 rounded-xl transition-all ${
              activeTab === 'protocols'
                ? 'bg-[#3D7D62] text-white shadow-xs'
                : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
            }`}
          >
            Protocols
          </button>
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('habits');
            }}
            className={`py-2 px-1 rounded-xl transition-all ${
              activeTab === 'habits'
                ? 'bg-[#3D7D62] text-white shadow-xs'
                : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
            }`}
          >
            Habits ({(domain.habitIds || []).length})
          </button>
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('baseline');
            }}
            className={`py-2 px-1 rounded-xl transition-all ${
              activeTab === 'baseline'
                ? 'bg-[#3D7D62] text-white shadow-xs'
                : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
            }`}
          >
            Baseline
          </button>
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('goals');
            }}
            className={`py-2 px-1 rounded-xl transition-all ${
              activeTab === 'goals'
                ? 'bg-[#3D7D62] text-white shadow-xs'
                : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
            }`}
          >
            Goals ({linkedGoals.length})
          </button>
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('schedule');
            }}
            className={`py-2 px-1 rounded-xl transition-all ${
              activeTab === 'schedule'
                ? 'bg-[#3D7D62] text-white shadow-xs'
                : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
            }`}
          >
            Schedule
          </button>
        </div>

        {/* Scrollable Content Body */}
        <div className="p-4 overflow-y-auto space-y-4 flex-1">
          {/* TAB 1: OVERVIEW & VISION */}
          {activeTab === 'overview' && (
            <div className="space-y-4">
              {/* Dynamic Vitality Bar */}
              <div className="p-3.5 rounded-2xl bg-gradient-to-r from-[#202C25] to-[#16201B] border border-[#3D7D62]/40 flex items-center justify-between gap-3 light:from-[#F0F8F3] light:to-white light:border-[#B7D8C5]">
                <div className="flex items-center gap-3">
                  <div className="w-10 h-10 rounded-xl bg-[#2A5643]/40 border border-[#3D7D62] flex items-center justify-center font-mono font-bold text-sm text-[#34D399]">
                    {vitality.score}%
                  </div>
                  <div>
                    <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
                      <span>Vitality: {vitality.momentumLabel}</span>
                    </div>
                    <div className="text-[10px] text-[#859A90] light:text-[#5C655E]">
                      {vitality.completedBlocksCount} blocks completed • {vitality.linkedHabitsCount} habits connected
                    </div>
                  </div>
                </div>

                <button
                  onClick={() => setActiveTab('protocols')}
                  className="py-1.5 px-3 rounded-xl bg-[#3D7D62] text-white text-xs font-bold hover:bg-[#2D6A4F] transition-all shadow-sm shrink-0"
                >
                  View Protocols
                </button>
              </div>

              <div className="p-3.5 rounded-2xl bg-[#1B2420] border border-[#384A41]/70 light:bg-[#F9F8F5] light:border-[#E5E3DA]">
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider block mb-1">
                  Personal Vision
                </label>
                <textarea
                  value={vision}
                  onChange={e => setVision(e.target.value)}
                  rows={2}
                  className="w-full p-2.5 rounded-xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden leading-relaxed resize-none light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                  placeholder="Describe your long-term desired standard..."
                />
              </div>

              <div className="p-3.5 rounded-2xl bg-[#1B2420] border border-[#384A41]/70 light:bg-[#F9F8F5] light:border-[#E5E3DA]">
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider block mb-1">
                  Desired Outcome
                </label>
                <textarea
                  value={desiredOutcome}
                  onChange={e => setDesiredOutcome(e.target.value)}
                  rows={2}
                  className="w-full p-2.5 rounded-xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden leading-relaxed resize-none light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                  placeholder="What tangible changes will you see and feel?"
                />
              </div>

              <div className="p-3.5 rounded-2xl bg-[#1B2420] border border-[#384A41]/70 light:bg-[#F9F8F5] light:border-[#E5E3DA]">
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider block mb-1">
                  Why It Matters
                </label>
                <textarea
                  value={whyItMatters}
                  onChange={e => setWhyItMatters(e.target.value)}
                  rows={2}
                  className="w-full p-2.5 rounded-xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden leading-relaxed resize-none light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                  placeholder="Connect this area to your self-respect and life direction..."
                />
              </div>

              <button
                onClick={handleSaveOverview}
                className="w-full py-2.5 rounded-xl bg-[#3D7D62] text-white text-xs font-bold hover:bg-[#2D6A4F] transition-all shadow-md active:scale-98 flex items-center justify-center gap-1.5"
              >
                <CheckCircle2 className="w-3.5 h-3.5" />
                <span>Save Vision & Outcomes</span>
              </button>
            </div>
          )}

          {/* TAB 2: CURATED PROTOCOLS & PRESETS */}
          {activeTab === 'protocols' && (
            <div className="space-y-3">
              <div className="p-3 rounded-2xl bg-[#202C25] border border-[#3D7D62]/40 text-xs text-[#859A90] light:bg-[#F0F8F3] light:border-[#B7D8C5] light:text-[#5C655E]">
                <p>
                  Curated evidence-grounded protocols for <strong className="text-white light:text-[#1C221E]">{domain.name}</strong>. Schedule any action directly into your Day/Week timeline with 1 click.
                </p>
              </div>

              <div className="grid grid-cols-1 gap-2.5">
                {presets.map(p => (
                  <div
                    key={p.id}
                    className="p-3.5 rounded-2xl bg-[#1B2420] border border-[#384A41] flex flex-col gap-2 hover:border-[#3D7D62] transition-all light:bg-white light:border-[#E5E3DA]"
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <h4 className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E]">
                          {p.title}
                        </h4>
                        <p className="text-[11px] text-[#859A90] light:text-[#5C655E] mt-0.5 leading-relaxed">
                          {p.description}
                        </p>
                      </div>
                      <span className="text-[10px] font-mono px-2 py-0.5 rounded-md bg-[#242D29] text-[#E5A93C] font-bold shrink-0">
                        {p.durationMinutes}m
                      </span>
                    </div>

                    <div className="flex items-center justify-between pt-1 border-t border-[#384A41]/40">
                      <div className="flex items-center gap-1.5 flex-wrap">
                        {p.tags.map(t => (
                          <span key={t} className="text-[9px] text-[#859A90] font-mono">
                            #{t}
                          </span>
                        ))}
                      </div>

                      <div className="flex items-center gap-1.5">
                        <button
                          onClick={() => handleSchedulePreset(p, 15)}
                          className="py-1 px-2 rounded-lg bg-[#242D29] border border-[#384A41] text-[#E5A93C] text-[10px] font-bold hover:text-white"
                          title="Schedule 15m Quick Version"
                        >
                          15m
                        </button>
                        <button
                          onClick={() => handleSchedulePreset(p, p.durationMinutes)}
                          className="py-1 px-2.5 rounded-lg bg-[#3D7D62] text-white text-[10px] font-bold hover:bg-[#2D6A4F] flex items-center gap-1 shadow-sm"
                        >
                          <Plus className="w-3 h-3" />
                          <span>Schedule {p.durationMinutes}m</span>
                        </button>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* TAB 3: INTERACTIVE HABIT & SKILL LINKER */}
          {activeTab === 'habits' && (
            <div className="space-y-3">
              <div className="p-3 rounded-2xl bg-[#202C25] border border-[#3D7D62]/40 text-xs text-[#859A90] light:bg-[#F0F8F3] light:border-[#B7D8C5] light:text-[#5C655E]">
                <p>
                  Connect habits from your Habit Sanctuary directly to <strong className="text-white light:text-[#1C221E]">{domain.name}</strong>. Completing linked habits powers this domain's Vitality Score automatically.
                </p>
              </div>

              {activeHabits.length === 0 ? (
                <div className="p-6 text-center text-xs text-[#859A90]">
                  No habits in sanctuary yet. Create a habit in the Habits screen to link it here!
                </div>
              ) : (
                <div className="grid grid-cols-1 gap-2">
                  {activeHabits.map(h => {
                    const isLinked = (domain.habitIds || []).includes(h.id);
                    return (
                      <div
                        key={h.id}
                        onClick={() => handleToggleHabitLink(h.id)}
                        className={`p-3 rounded-2xl border cursor-pointer transition-all flex items-center justify-between gap-3 ${
                          isLinked
                            ? 'bg-[#202C25] border-[#3D7D62] text-white light:bg-[#EBF5EE] light:border-[#3D7D62]'
                            : 'bg-[#1B2420] border-[#384A41]/70 text-[#859A90] hover:border-[#3D7D62]/50 light:bg-white light:border-[#E5E3DA]'
                        }`}
                      >
                        <div className="flex items-center gap-2.5 min-w-0">
                          <span className="text-xl p-1 rounded-xl bg-[#242D29] light:bg-[#EFECE6] shrink-0">
                            {h.e || '✨'}
                          </span>
                          <div className="min-w-0 flex-1">
                            <h4 className="text-xs font-bold break-words leading-tight text-[#F4F7F4] light:text-[#1C221E]">
                              {h.n}
                            </h4>
                            <p className="text-[10px] text-[#859A90] break-words leading-tight">
                              {h.ifThenAnchor || 'Habit Anchor'}
                            </p>
                          </div>
                        </div>

                        <div className={`w-6 h-6 rounded-xl flex items-center justify-center transition-all ${
                          isLinked ? 'bg-[#3D7D62] text-white' : 'bg-[#242D29] border border-[#384A41] text-transparent'
                        }`}>
                          <Check className="w-3.5 h-3.5 stroke-[3]" />
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          )}

          {/* TAB 4: VOLUNTARY BASELINE ASSESSMENT */}
          {activeTab === 'baseline' && (
            <div className="space-y-4">
              <div className="p-3 rounded-2xl bg-[#1B2420] border border-[#384A41]/70 space-y-2 light:bg-[#F9F8F5] light:border-[#E5E3DA]">
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider block">
                  Voluntary Baseline Status
                </label>
                <div className="grid grid-cols-3 gap-2">
                  {(['not_measured', 'measured', 'prefer_not_to_say'] as BaselineStatus[]).map(st => (
                    <button
                      key={st}
                      type="button"
                      onClick={() => setBaselineStatus(st)}
                      className={`py-2 px-2 rounded-xl text-xs font-bold border transition-all ${
                        baselineStatus === st
                          ? 'bg-[#3D7D62] border-[#3D7D62] text-white shadow-xs'
                          : 'bg-[#121614] border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] light:bg-white light:border-[#E5E3DA]'
                      }`}
                    >
                      {st === 'not_measured' && 'Unmeasured'}
                      {st === 'measured' && 'Measured'}
                      {st === 'prefer_not_to_say' && 'Private'}
                    </button>
                  ))}
                </div>
                <p className="text-[10px] text-[#859A90] light:text-[#5C655E]">
                  Non-punitive baseline tracking. Your privacy is paramount.
                </p>
              </div>

              {baselineStatus === 'measured' && (
                <div className="p-3.5 rounded-2xl bg-[#1B2420] border border-[#384A41]/70 space-y-3 light:bg-[#F9F8F5] light:border-[#E5E3DA]">
                  <div>
                    <label className="text-[10px] font-bold text-[#859A90] uppercase block mb-1">
                      Measurement Metric
                    </label>
                    <input
                      type="text"
                      value={metricLabel}
                      onChange={e => setMetricLabel(e.target.value)}
                      placeholder="e.g. Daily Water (L), Pushup Reps, Deep Work Hours"
                      className="w-full py-2 px-3 rounded-xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                    />
                  </div>

                  <div className="grid grid-cols-2 gap-2">
                    <div>
                      <label className="text-[10px] font-bold text-[#859A90] uppercase block mb-1">
                        Current Baseline
                      </label>
                      <input
                        type="text"
                        value={currentValue}
                        onChange={e => setCurrentValue(e.target.value)}
                        placeholder="e.g. 1.5L / day"
                        className="w-full py-2 px-3 rounded-xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                      />
                    </div>
                    <div>
                      <label className="text-[10px] font-bold text-[#859A90] uppercase block mb-1">
                        Target Standard
                      </label>
                      <input
                        type="text"
                        value={targetValue}
                        onChange={e => setTargetValue(e.target.value)}
                        placeholder="e.g. 3.0L / day"
                        className="w-full py-2 px-3 rounded-xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                      />
                    </div>
                  </div>

                  <div>
                    <label className="text-[10px] font-bold text-[#859A90] uppercase block mb-1">
                      Qualitative Observations & History
                    </label>
                    <textarea
                      value={qualitativeNotes}
                      onChange={e => setQualitativeNotes(e.target.value)}
                      rows={2}
                      placeholder="How do you physically or emotionally feel regarding this domain?"
                      className="w-full p-2.5 rounded-xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden resize-none light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                    />
                  </div>
                </div>
              )}

              <button
                onClick={handleSaveBaseline}
                className="w-full py-2.5 rounded-xl bg-[#3D7D62] text-white text-xs font-bold hover:bg-[#2D6A4F] transition-all shadow-md active:scale-98 flex items-center justify-center gap-1.5"
              >
                <CheckCircle2 className="w-3.5 h-3.5" />
                <span>Save Baseline Assessment</span>
              </button>
            </div>
          )}

          {/* TAB 5: LINKED GOALS & PROJECTS */}
          {activeTab === 'goals' && (
            <div className="space-y-4">
              <div className="flex items-center justify-between">
                <span className="text-xs font-bold text-[#859A90]">
                  Target Goals ({linkedGoals.length})
                </span>
                <button
                  onClick={() => setIsAddingGoal(!isAddingGoal)}
                  className="py-1 px-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-[10px] font-bold text-[#E5A93C] hover:text-white flex items-center gap-1"
                >
                  <Plus className="w-3 h-3" />
                  <span>Add Goal</span>
                </button>
              </div>

              {isAddingGoal && (
                <form onSubmit={handleCreateGoal} className="p-3 rounded-2xl bg-[#1B2420] border border-[#3D7D62]/50 space-y-2">
                  <input
                    type="text"
                    value={newGoalTitle}
                    onChange={e => setNewGoalTitle(e.target.value)}
                    placeholder={`Goal title for ${domain.name}...`}
                    className="w-full py-2 px-3 rounded-xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                    required
                  />
                  <div className="flex justify-end gap-2">
                    <button
                      type="button"
                      onClick={() => setIsAddingGoal(false)}
                      className="py-1 px-3 text-xs text-[#859A90]"
                    >
                      Cancel
                    </button>
                    <button
                      type="submit"
                      className="py-1 px-3 rounded-xl bg-[#3D7D62] text-white text-xs font-bold hover:bg-[#2D6A4F]"
                    >
                      Create
                    </button>
                  </div>
                </form>
              )}

              {linkedGoals.length === 0 ? (
                <div className="p-6 text-center text-xs text-[#859A90]">
                  No goals linked to this domain yet. Add a target goal above to track milestones!
                </div>
              ) : (
                <div className="space-y-2">
                  {linkedGoals.map(g => (
                    <div
                      key={g.id}
                      className="p-3.5 rounded-2xl bg-[#1B2420] border border-[#384A41] space-y-2.5 light:bg-white light:border-[#E5E3DA]"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <div className="min-w-0 flex-1">
                          <h4 className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E] break-words leading-tight">
                            {g.title}
                          </h4>
                          {g.description && (
                            <p className="text-[10px] text-[#859A90] break-words leading-snug mt-0.5">
                              {g.description}
                            </p>
                          )}
                        </div>
                        <div className="flex items-center gap-2 shrink-0">
                          <button
                            onClick={() => {
                              scheduleDomainAction(
                                domain.id,
                                `🎯 Focus: ${g.title}`,
                                45,
                                todayStr,
                                '10:00'
                              );
                              soundManager.playChime('success');
                              showToast(`Scheduled focus block for "${g.title}"`);
                            }}
                            className="py-1 px-2 rounded-xl bg-[#242D29] border border-[#384A41] text-[10px] font-bold text-[#E5A93C] hover:text-white transition-all flex items-center gap-1"
                            title="Schedule Focus Block for Goal"
                          >
                            <Clock className="w-3 h-3" />
                            <span>Schedule</span>
                          </button>
                          <span className="text-[11px] font-mono font-bold text-[#34D399]">
                            {g.progressPercent}%
                          </span>
                        </div>
                      </div>

                      {/* Progress Bar */}
                      <div className="w-full h-1.5 rounded-full bg-[#121614] overflow-hidden">
                        <div
                          className="h-full bg-gradient-to-r from-[#3D7D62] to-[#34D399] transition-all"
                          style={{ width: `${g.progressPercent}%` }}
                        />
                      </div>

                      {/* Milestones list with interactive checkboxes */}
                      {g.milestones && g.milestones.length > 0 && (
                        <div className="space-y-1 pt-1 border-t border-[#384A41]/40">
                          {g.milestones.map(m => (
                            <button
                              key={m.id}
                              type="button"
                              onClick={() => handleToggleMilestone(g, m.id)}
                              className={`w-full py-1.5 px-2.5 rounded-xl border flex items-center justify-between text-left transition-all ${
                                m.isCompleted
                                  ? 'bg-[#2A5643]/30 border-[#3D7D62]/50 text-[#A3E635]'
                                  : 'bg-[#121614]/60 border-[#384A41]/40 text-[#B2C4BC] hover:border-[#3D7D62]'
                              }`}
                            >
                              <div className="flex items-center gap-2 min-w-0">
                                <div
                                  className={`w-4 h-4 rounded-md border flex items-center justify-center shrink-0 ${
                                    m.isCompleted
                                      ? 'bg-[#3D7D62] border-[#3D7D62] text-white'
                                      : 'border-[#384A41]'
                                  }`}
                                >
                                  {m.isCompleted && <Check className="w-3 h-3 stroke-[3]" />}
                                </div>
                                <span className={`text-[11px] truncate ${m.isCompleted ? 'line-through opacity-75' : ''}`}>
                                  {m.title}
                                </span>
                              </div>
                              {m.isCompleted && (
                                <span className="text-[9px] font-mono text-[#34D399] shrink-0">Done</span>
                              )}
                            </button>
                          ))}
                        </div>
                      )}

                      {/* Add new milestone inline */}
                      <div className="flex items-center gap-1.5 pt-1">
                        <input
                          type="text"
                          value={milestoneInputs[g.id] || ''}
                          onChange={e => setMilestoneInputs(prev => ({ ...prev, [g.id]: e.target.value }))}
                          onKeyDown={e => {
                            if (e.key === 'Enter') {
                              e.preventDefault();
                              handleAddMilestoneToGoal(g.id);
                            }
                          }}
                          placeholder="Add milestone step..."
                          className="flex-1 py-1 px-2.5 rounded-xl bg-[#121614] border border-[#384A41]/70 text-[11px] text-[#F4F7F4] placeholder-[#859A90]/60 outline-hidden focus:border-[#3D7D62]"
                        />
                        <button
                          type="button"
                          onClick={() => handleAddMilestoneToGoal(g.id)}
                          className="py-1 px-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-[10px] font-bold text-[#34D399] hover:bg-[#2A5643] transition-all flex items-center gap-1 shrink-0"
                        >
                          <Plus className="w-3 h-3" />
                          <span>Add</span>
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}

          {/* TAB 6: CUSTOM 1-TAP TIME BLOCKING SCHEDULER */}
          {activeTab === 'schedule' && (
            <div className="space-y-4">
              <div className="p-3 rounded-2xl bg-[#E5A93C]/10 border border-[#E5A93C]/20 flex items-start gap-2.5 text-xs text-[#FDE68A]">
                <Calendar className="w-4 h-4 shrink-0 mt-0.5 text-[#E5A93C]" />
                <p className="text-[11px] leading-relaxed">
                  <strong className="text-white">Custom Time-Blocking: </strong>
                  Inject practical transformation steps directly into your Day/Week schedule.
                </p>
              </div>

              <form
                onSubmit={handleScheduleAction}
                className="p-4 rounded-2xl bg-[#1B2420] border border-[#384A41] space-y-3 light:bg-[#F9F8F5] light:border-[#E5E3DA]"
              >
                <div>
                  <label className="text-[10px] font-bold text-[#859A90] uppercase block mb-1">
                    Action / Practice Title
                  </label>
                  <input
                    type="text"
                    value={actionTitle}
                    onChange={e => setActionTitle(e.target.value)}
                    placeholder={`e.g. 20m ${domain.name} Routine...`}
                    className="w-full py-2 px-3 rounded-xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                    required
                  />
                </div>

                <div className="grid grid-cols-2 gap-2">
                  <div>
                    <label className="text-[10px] font-bold text-[#859A90] uppercase block mb-1">
                      Target Date
                    </label>
                    <input
                      type="date"
                      value={actionDate}
                      onChange={e => setActionDate(e.target.value)}
                      className="w-full py-2 px-3 rounded-xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                    />
                  </div>
                  <div>
                    <label className="text-[10px] font-bold text-[#859A90] uppercase block mb-1">
                      Start Time
                    </label>
                    <input
                      type="time"
                      value={actionTime}
                      onChange={e => setActionTime(e.target.value)}
                      className="w-full py-2 px-3 rounded-xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                    />
                  </div>
                </div>

                <div>
                  <label className="text-[10px] font-bold text-[#859A90] uppercase block mb-1.5">
                    Duration: {actionDuration} minutes
                  </label>
                  <div className="grid grid-cols-4 gap-2">
                    {[15, 30, 45, 60].map(mins => (
                      <button
                        key={mins}
                        type="button"
                        onClick={() => setActionDuration(mins)}
                        className={`py-1.5 rounded-xl text-xs font-bold border transition-all ${
                          actionDuration === mins
                            ? 'bg-[#3D7D62] border-[#3D7D62] text-white shadow-xs'
                            : 'bg-[#121614] border-[#384A41] text-[#859A90] hover:text-white'
                        }`}
                      >
                        {mins}m
                      </button>
                    ))}
                  </div>
                </div>

                <button
                  type="submit"
                  className="w-full py-2.5 rounded-xl bg-[#3D7D62] text-white text-xs font-bold hover:bg-[#2D6A4F] transition-all shadow-md active:scale-98 flex items-center justify-center gap-1.5 mt-2"
                >
                  <Calendar className="w-3.5 h-3.5" />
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
