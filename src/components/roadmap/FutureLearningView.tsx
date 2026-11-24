import React, { useState, useRef, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import { RoadmapGoal, RoadmapStep, RoadmapTag, RoadmapGoalPriority, RoadmapGoalStatus } from '../../types';
import {
  Plus,
  Search,
  Calendar,
  List,
  CheckCircle2,
  Clock,
  Tag as TagIcon,
  ChevronDown,
  ChevronRight,
  Edit2,
  Trash2,
  X,
  Sparkles,
  Target,
  Compass
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { createSchedulePrefillFromRoadmapStep } from '../../utils/recordInterconnectionHelpers';

export const FutureLearningView: React.FC = () => {
  const {
    state,
    addRoadmapGoal,
    updateRoadmapGoal,
    deleteRoadmapGoal,
    addRoadmapStep,
    updateRoadmapStep,
    deleteRoadmapStep,
    toggleRoadmapStepComplete,
    addRoadmapTag,
    deleteRoadmapTag,
    awardXp,
    showToast,
    openQuickAdd,
    addConnectedTask
  } = useApp();

  const [viewMode, setViewMode] = useState<'list' | 'calendar'>('list');
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedTagFilter, setSelectedTagFilter] = useState<string>('all');
  const [selectedStatusFilter, setSelectedStatusFilter] = useState<string>('all');

  // Expanded goals & step branch state
  const [expandedGoalIds, setExpandedGoalIds] = useState<Set<string>>(new Set(state.roadmapGoals.map(g => g.id)));
  const [expandedStepIds, setExpandedStepIds] = useState<Set<string>>(new Set(state.roadmapSteps.map(s => s.id)));

  // Automatically keep all goals expanded by default
  useEffect(() => {
    if (state.roadmapGoals.length > 0 && expandedGoalIds.size === 0) {
      setExpandedGoalIds(new Set(state.roadmapGoals.map(g => g.id)));
    }
  }, [state.roadmapGoals]);

  // Modals
  const [isGoalModalOpen, setIsGoalModalOpen] = useState(false);
  const [editingGoal, setEditingGoal] = useState<RoadmapGoal | null>(null);

  const [isStepModalOpen, setIsStepModalOpen] = useState(false);
  const [editingStep, setEditingStep] = useState<RoadmapStep | null>(null);
  const [stepModalGoalId, setStepModalGoalId] = useState<string>('');
  const [stepModalParentId, setStepModalParentId] = useState<string | null>(null);

  const [isTagManagerOpen, setIsTagManagerOpen] = useState(false);
  const [newTagName, setNewTagName] = useState('');
  const [newTagColor, setNewTagColor] = useState('#3D7A5A');

  // Inline 2-step delete confirmations (never window.confirm)
  const [confirmDeleteGoalId, setConfirmDeleteGoalId] = useState<string | null>(null);
  const [confirmDeleteStepId, setConfirmDeleteStepId] = useState<string | null>(null);
  const [confirmDeleteTagId, setConfirmDeleteTagId] = useState<string | null>(null);

  // Notes editor modal
  const [notesModalItem, setNotesModalItem] = useState<{ type: 'goal' | 'step'; item: RoadmapGoal | RoadmapStep } | null>(null);
  const [notesDraft, setNotesDraft] = useState('');
  const notesTextareaRef = useRef<HTMLTextAreaElement>(null);

  // Toggle goal expansion
  const toggleGoalExpand = (goalId: string) => {
    soundManager.playChime('click');
    setExpandedGoalIds(prev => {
      const next = new Set(prev);
      if (next.has(goalId)) next.delete(goalId);
      else next.add(goalId);
      return next;
    });
  };

  const toggleStepExpand = (stepId: string) => {
    soundManager.playChime('click');
    setExpandedStepIds(prev => {
      const next = new Set(prev);
      if (next.has(stepId)) next.delete(stepId);
      else next.add(stepId);
      return next;
    });
  };

  // Insert timestamp into notes at cursor
  const handleInsertTimestamp = () => {
    soundManager.playChime('click');
    const now = new Date();
    const timestampStr = `[${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(
      now.getDate()
    ).padStart(2, '0')} ${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}] `;

    const textarea = notesTextareaRef.current;
    if (!textarea) {
      setNotesDraft(prev => prev + '\n' + timestampStr);
      return;
    }

    const start = textarea.selectionStart;
    const end = textarea.selectionEnd;
    const nextText = notesDraft.substring(0, start) + timestampStr + notesDraft.substring(end);
    setNotesDraft(nextText);

    setTimeout(() => {
      textarea.focus();
      textarea.setSelectionRange(start + timestampStr.length, start + timestampStr.length);
    }, 0);
  };

  const handleSaveNotes = () => {
    if (!notesModalItem) return;
    soundManager.playChime('click');
    if (notesModalItem.type === 'goal') {
      updateRoadmapGoal(notesModalItem.item.id, { notes: notesDraft });
    } else {
      updateRoadmapStep(notesModalItem.item.id, { notes: notesDraft });
    }
    setNotesModalItem(null);
  };

  // Helper: compute goal progress
  const getGoalStats = (goalId: string) => {
    const steps = state.roadmapSteps.filter(s => s.goalId === goalId && !s.isArchived);
    if (steps.length === 0) return { total: 0, completed: 0, percent: 0 };
    const completed = steps.filter(s => s.isCompleted).length;
    return {
      total: steps.length,
      completed,
      percent: Math.round((completed / steps.length) * 100)
    };
  };

  // Filtering
  const filteredGoals = state.roadmapGoals.filter(goal => {
    if (searchQuery) {
      const q = searchQuery.toLowerCase();
      const matchTitle = goal.title.toLowerCase().includes(q);
      const matchDesc = (goal.description || '').toLowerCase().includes(q);
      const matchSteps = state.roadmapSteps.some(s => s.goalId === goal.id && s.title.toLowerCase().includes(q));
      if (!matchTitle && !matchDesc && !matchSteps) return false;
    }
    if (selectedTagFilter !== 'all') {
      if (!goal.tagIds.includes(selectedTagFilter)) return false;
    }
    if (selectedStatusFilter !== 'all') {
      if (goal.status !== selectedStatusFilter) return false;
    }
    return true;
  });

  return (
    <div className="flex flex-col gap-4">
      {/* Header Bar & Actions */}
      <div className="flex flex-wrap items-center justify-between gap-3 p-4 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)]">
        <div>
          <div className="flex items-center gap-2">
            <Compass className="w-5 h-5 text-[var(--accent)] shrink-0" />
            <h2 className="text-lg font-semibold text-[var(--text-primary)] tracking-tight">
              Personal Learning Roadmap
            </h2>
          </div>
          <p className="text-xs text-[var(--text-muted)] mt-0.5">
            Prerequisite milestones, structured study trajectories, and progress compounding
          </p>
        </div>

        <div className="flex items-center gap-2 flex-wrap">
          {/* View Switcher: List vs Calendar */}
          <div className="flex items-center rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] p-0.5">
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setViewMode('list');
              }}
              aria-pressed={viewMode === 'list'}
              className={`py-1.5 px-3 rounded-lg text-xs font-semibold transition-colors flex items-center gap-1.5 min-h-[44px] ${
                viewMode === 'list'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              <List className="w-3.5 h-3.5" />
              <span>Milestones</span>
            </button>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setViewMode('calendar');
              }}
              aria-pressed={viewMode === 'calendar'}
              className={`py-1.5 px-3 rounded-lg text-xs font-semibold transition-colors flex items-center gap-1.5 min-h-[44px] ${
                viewMode === 'calendar'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              <Calendar className="w-3.5 h-3.5" />
              <span>Timeline</span>
            </button>
          </div>

          {/* Manage Tags Button */}
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setIsTagManagerOpen(true);
            }}
            className="py-2 px-3 rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] text-xs font-semibold flex items-center gap-1.5 min-h-[44px] transition-colors"
          >
            <TagIcon className="w-3.5 h-3.5 text-[var(--accent-amber)]" />
            <span>Tags</span>
          </button>

          {/* Add Goal Button */}
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setEditingGoal(null);
              setIsGoalModalOpen(true);
            }}
            className="py-2 px-4 rounded-xl bg-[var(--primary)] hover:opacity-95 text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5 transition-opacity min-h-[44px]"
          >
            <Plus className="w-4 h-4 stroke-[2.5]" />
            <span>New Goal</span>
          </button>
        </div>
      </div>

      {/* Filter and Search Bar */}
      <div className="flex flex-col sm:flex-row gap-2">
        <div className="relative flex-1">
          <Search className="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2 text-[var(--text-muted)]" />
          <input
            type="text"
            value={searchQuery}
            onChange={e => setSearchQuery(e.target.value)}
            placeholder="Search learning goals, topics, prerequisites..."
            aria-label="Search learning goals"
            className="w-full pl-9 pr-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder-[var(--text-muted)] focus:border-[var(--accent-amber)] focus:outline-none min-h-[44px] transition-colors"
          />
        </div>

        <div className="flex gap-2">
          {/* Status Filter */}
          <select
            value={selectedStatusFilter}
            onChange={e => setSelectedStatusFilter(e.target.value)}
            aria-label="Filter by status"
            className="py-2 px-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)] focus:outline-none min-h-[44px]"
          >
            <option value="all">All Statuses</option>
            <option value="planned">Planned</option>
            <option value="in_progress">In Progress</option>
            <option value="completed">Completed</option>
            <option value="paused">Paused</option>
          </select>

          {/* Tag Filter */}
          <select
            value={selectedTagFilter}
            onChange={e => setSelectedTagFilter(e.target.value)}
            aria-label="Filter by tag"
            className="py-2 px-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)] focus:outline-none min-h-[44px]"
          >
            <option value="all">All Tags</option>
            {state.roadmapTags.map(tag => (
              <option key={tag.id} value={tag.id}>
                {tag.name}
              </option>
            ))}
          </select>
        </div>
      </div>

      {/* Empty State */}
      {filteredGoals.length === 0 && (
        <div className="p-8 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-center">
          <div className="w-12 h-12 rounded-2xl bg-[var(--surface-sunken)] text-[var(--accent-sage)] flex items-center justify-center mx-auto mb-3">
            <Sparkles className="w-6 h-6" />
          </div>
          <h3 className="text-sm font-semibold text-[var(--text-primary)]">No Learning Goals Found</h3>
          <p className="text-xs text-[var(--text-muted)] mt-1 mb-4 max-w-sm mx-auto">
            Design your future skills trajectory with nested prerequisite steps, study schedules, and notes.
          </p>
          <button
            type="button"
            onClick={() => {
              setEditingGoal(null);
              setIsGoalModalOpen(true);
            }}
            className="py-2.5 px-4 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold transition-opacity inline-flex items-center gap-1.5 min-h-[44px]"
          >
            <Plus className="w-4 h-4 stroke-[2.5]" />
            <span>Add Learning Goal</span>
          </button>
        </div>
      )}

      {/* CALENDAR / TIMELINE VIEW */}
      {viewMode === 'calendar' && filteredGoals.length > 0 && (
        <div className="p-4 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)]">
          <div className="flex items-center justify-between mb-4">
            <h3 className="text-xs font-semibold text-[var(--text-primary)] uppercase tracking-wider flex items-center gap-2">
              <Calendar className="w-4 h-4 text-[var(--accent-amber)]" /> Scheduled Milestones & Dates
            </h3>
            <span className="text-[11px] text-[var(--text-muted)] font-mono">Tap any step to inspect</span>
          </div>

          <div className="flex flex-col gap-3">
            {filteredGoals.map(goal => {
              const goalSteps = state.roadmapSteps.filter(s => s.goalId === goal.id && s.plannedDate);
              return (
                <div key={goal.id} className="p-4 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
                  <div className="flex items-center justify-between mb-2 flex-wrap gap-2">
                    <span className="text-sm font-semibold text-[var(--text-primary)]">{goal.title}</span>
                    <span className="text-[10px] px-2.5 py-0.5 rounded-full bg-[var(--surface-card)] text-[var(--accent-amber)] font-mono font-semibold border border-[var(--border-subtle)] tabular-nums">
                      Target: {goal.targetCompletionDate || 'Flexible'}
                    </span>
                  </div>

                  {goalSteps.length > 0 ? (
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 mt-2">
                      {goalSteps.map(step => (
                        <button
                          key={step.id}
                          type="button"
                          onClick={() => {
                            setNotesModalItem({ type: 'step', item: step });
                            setNotesDraft(step.notes || '');
                          }}
                          className="w-full text-left flex items-center justify-between p-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] transition-colors min-h-[44px]"
                        >
                          <div className="flex items-center gap-2 min-w-0">
                            <span className={`w-2.5 h-2.5 rounded-full shrink-0 ${step.isCompleted ? 'bg-[var(--accent-sage)]' : 'bg-[var(--accent-amber)]'}`} />
                            <span className="text-xs font-semibold text-[var(--text-primary)] truncate">{step.title}</span>
                          </div>
                          <span className="text-[10px] font-mono text-[var(--text-muted)] shrink-0 ml-2 tabular-nums">{step.plannedDate}</span>
                        </button>
                      ))}
                    </div>
                  ) : (
                    <p className="text-[11px] text-[var(--text-muted)] italic">No steps with specific calendar dates yet.</p>
                  )}
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* LIST VIEW: Reference Screen #3 (Active Goal + Vertical Prerequisite Timeline) */}
      {viewMode === 'list' && (
        <div className="flex flex-col gap-4">
          {filteredGoals.map(goal => {
            const stats = getGoalStats(goal.id);
            const isExpanded = expandedGoalIds.has(goal.id);

            // Top-level steps for this goal
            const topSteps = state.roadmapSteps
              .filter(s => s.goalId === goal.id && !s.parentId && !s.isArchived)
              .sort((a, b) => a.order - b.order);

            return (
              <div
                key={goal.id}
                className="rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] overflow-hidden"
              >
                {/* Main Goal Hero Card Header */}
                <div className="p-4 sm:p-5 border-b border-[var(--border-subtle)] bg-[var(--surface-card)] flex flex-col gap-2.5">
                  {/* Top Row: Expander, Title & Status Badges */}
                  <div className="flex items-start gap-2.5">
                    <button
                      type="button"
                      onClick={() => toggleGoalExpand(goal.id)}
                      className="min-w-[44px] min-h-[44px] rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center shrink-0"
                      aria-label={isExpanded ? 'Collapse goal' : 'Expand goal'}
                    >
                      {isExpanded ? <ChevronDown className="w-4 h-4" /> : <ChevronRight className="w-4 h-4" />}
                    </button>

                    <div className="flex-1 min-w-0">
                      <div className="flex flex-wrap items-center gap-2 mb-1">
                        <h3 className="text-base font-semibold text-[var(--text-primary)] tracking-tight leading-snug break-words">
                          {goal.title}
                        </h3>

                        {/* Status Tag */}
                        <span
                          className={`text-[10px] px-2.5 py-0.5 rounded-full font-semibold uppercase tracking-wider ${
                            goal.status === 'completed'
                              ? 'bg-[var(--surface-sunken)] text-[var(--ok)] border border-[var(--ok)]/30'
                              : goal.status === 'in_progress'
                              ? 'bg-[var(--surface-sunken)] text-[var(--accent)] border border-[var(--accent)]/30'
                              : 'bg-[var(--surface-card-warm)] text-[var(--text-muted)] border border-[var(--border-subtle)]'
                          }`}
                        >
                          {goal.status.replace('_', ' ')}
                        </span>

                        {/* Priority Tag */}
                        <span
                          className={`text-[10px] px-2 py-0.5 rounded-full font-semibold uppercase ${
                            goal.priority === 'urgent'
                              ? 'bg-[var(--danger)]/10 text-[var(--danger)] border border-[var(--danger)]/30'
                              : goal.priority === 'high'
                              ? 'bg-[var(--warn)]/10 text-[var(--warn)] border border-[var(--warn)]/30'
                              : 'bg-[var(--surface-card-warm)] text-[var(--text-muted)] border border-[var(--border-subtle)]'
                          }`}
                        >
                          {goal.priority}
                        </span>
                      </div>

                      {goal.description && (
                        <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
                          {goal.description}
                        </p>
                      )}
                    </div>
                  </div>

                  {/* Dates & Timeline Targets */}
                  <div className="flex flex-wrap items-center gap-3 text-xs text-[var(--text-secondary)] pt-1 tabular-nums">
                    {goal.plannedStartDate && (
                      <span className="flex items-center gap-1 font-mono">
                        <Calendar className="w-3.5 h-3.5 text-[var(--accent-sage)]" />
                        <span>Start: {goal.plannedStartDate}</span>
                      </span>
                    )}
                    {goal.targetCompletionDate && (
                      <span className="flex items-center gap-1 font-mono font-semibold text-[var(--accent-amber)]">
                        <Target className="w-3.5 h-3.5 shrink-0" />
                        <span>Target: {goal.targetCompletionDate}</span>
                      </span>
                    )}
                    {goal.sessionTime && (
                      <span className="flex items-center gap-1 font-mono text-[var(--text-muted)]">
                        <Clock className="w-3.5 h-3.5" />
                        <span>{goal.sessionTime} ({goal.estimatedDurationMinutes || 45}m)</span>
                      </span>
                    )}
                  </div>

                  {/* Tag Pills & Goal Quick Actions Toolbar */}
                  <div className="flex items-center justify-between gap-2 pt-1.5 flex-wrap">
                    {/* Tag Pills */}
                    <div className="flex flex-wrap gap-1.5">
                      {goal.tagIds.map(tid => {
                        const tag = state.roadmapTags.find(t => t.id === tid);
                        if (!tag) return null;
                        return (
                          <span
                            key={tag.id}
                            className="text-[10px] px-2 py-0.5 rounded-md font-semibold text-white flex items-center gap-1"
                            style={{ backgroundColor: tag.color }}
                          >
                            #{tag.name}
                          </span>
                        );
                      })}
                    </div>

                    {/* Goal Quick Action cluster */}
                    <div className="flex items-center gap-1.5 shrink-0 ml-auto flex-wrap">
                      <button
                        type="button"
                        onClick={() => {
                          soundManager.playChime('click');
                          openQuickAdd('timeblock', {
                            title: goal.title,
                            duration: goal.estimatedDurationMinutes || 45,
                            date: goal.plannedStartDate || undefined,
                            startTime: goal.sessionTime || undefined
                          });
                        }}
                        title="Schedule Focus Block for this Goal"
                        className="min-h-[44px] py-1 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--accent-amber)] hover:border-[var(--accent-amber)] text-xs font-semibold flex items-center gap-1.5 transition-colors"
                      >
                        <Calendar className="w-3.5 h-3.5" />
                        <span>Schedule</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => {
                          setNotesModalItem({ type: 'goal', item: goal });
                          setNotesDraft(goal.notes || '');
                        }}
                        title="View / Edit Notes with Timestamp"
                        className="min-h-[44px] py-1 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] text-xs font-semibold flex items-center gap-1.5 transition-colors"
                      >
                        <Clock className="w-3.5 h-3.5" />
                        <span>Notes</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => {
                          setEditingGoal(goal);
                          setIsGoalModalOpen(true);
                        }}
                        className="min-w-[44px] min-h-[44px] rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center transition-colors"
                        aria-label="Edit Goal"
                      >
                        <Edit2 className="w-4 h-4" />
                      </button>

                      {confirmDeleteGoalId === goal.id ? (
                        <div className="flex items-center gap-1">
                          <button
                            type="button"
                            onClick={() => {
                              deleteRoadmapGoal(goal.id);
                              setConfirmDeleteGoalId(null);
                            }}
                            className="min-h-[44px] px-3 rounded-xl bg-[var(--danger)] text-white text-xs font-semibold"
                          >
                            Confirm
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteGoalId(null)}
                            className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-secondary)]"
                          >
                            Cancel
                          </button>
                        </div>
                      ) : (
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteGoalId(goal.id)}
                          className="min-w-[44px] min-h-[44px] rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--danger)] flex items-center justify-center transition-colors"
                          aria-label={`Delete Goal ${goal.title}`}
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      )}
                    </div>
                  </div>

                  {/* Flat Ink & Ember Progress Bar */}
                  <div className="mt-4 pt-3 border-t border-[var(--border-subtle)]/70">
                    <div className="flex items-center justify-between text-xs mb-1.5 font-semibold">
                      <span className="text-[var(--text-secondary)]">Prerequisites Progress:</span>
                      <span className="text-[var(--accent-amber)] font-mono font-semibold tabular-nums">
                        {stats.completed}/{stats.total} steps ({stats.percent}%)
                      </span>
                    </div>
                    <div className="w-full h-2 rounded-full bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] overflow-hidden">
                      <div
                        className="h-full bg-[var(--accent)] rounded-full transition-all duration-300"
                        style={{ width: `${stats.percent}%` }}
                      />
                    </div>
                  </div>
                </div>

                {/* Prerequisite Milestones Tree with Vertical Timeline Connecting Line */}
                {isExpanded && (
                  <div className="p-5 bg-[var(--surface-card-warm)]">
                    <div className="flex items-center justify-between mb-4">
                      <div className="flex items-center gap-2">
                        <span className="w-2 h-2 rounded-full bg-[var(--accent-amber)]" />
                        <h4 className="text-xs font-semibold text-[var(--text-primary)] uppercase tracking-wider">
                          Prerequisite Milestones (Step by Step)
                        </h4>
                      </div>
                      <button
                        type="button"
                        onClick={() => {
                          setStepModalGoalId(goal.id);
                          setStepModalParentId(null);
                          setEditingStep(null);
                          setIsStepModalOpen(true);
                        }}
                        className="min-h-[44px] py-1.5 px-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] text-xs font-semibold text-[var(--text-primary)] flex items-center gap-1.5 transition-colors"
                      >
                        <Plus className="w-3.5 h-3.5 text-[var(--accent-amber)]" />
                        <span>Add Prerequisite</span>
                      </button>
                    </div>

                    {topSteps.length === 0 ? (
                      <p className="text-xs text-[var(--text-muted)] italic py-3 text-center">
                        No prerequisite milestones added yet. Click &quot;Add Prerequisite&quot; to build this learning roadmap!
                      </p>
                    ) : (
                      <div className="relative pl-6 flex flex-col gap-4">
                        {/* Continuous Vertical Timeline Line */}
                        <div className="absolute left-[15px] top-4 bottom-6 w-0.5 bg-[var(--border-subtle)] pointer-events-none" />

                        {topSteps.map((step, stepIdx) => {
                          const subSteps = state.roadmapSteps
                            .filter(s => s.parentId === step.id && !s.isArchived)
                            .sort((a, b) => a.order - b.order);
                          const isStepBranchOpen = expandedStepIds.has(step.id);
                          const isCurrentActive = !step.isCompleted && (stepIdx === 0 || topSteps[stepIdx - 1]?.isCompleted);

                          return (
                            <div key={step.id} className="relative flex flex-col gap-2">
                              {/* Timeline Node Badge on the vertical line */}
                              <div
                                className={`absolute -left-[23px] top-4 w-6 h-6 rounded-full flex items-center justify-center text-xs font-semibold z-10 tabular-nums ${
                                  step.isCompleted
                                    ? 'bg-[var(--ok)] text-white'
                                    : isCurrentActive
                                    ? 'bg-[var(--accent)] text-[var(--on-primary)] ring-2 ring-[var(--accent)]/40'
                                    : 'bg-[var(--surface-card)] border-2 border-[var(--border-subtle)] text-[var(--text-muted)]'
                                }`}
                              >
                                {step.isCompleted ? '✓' : stepIdx + 1}
                              </div>

                              {/* Milestone Card */}
                              <div
                                className={`p-3 sm:p-3.5 rounded-2xl border flex flex-col gap-2 ${
                                  step.isCompleted
                                    ? 'bg-[var(--surface-card)] border-[var(--ok)]/40'
                                    : isCurrentActive
                                    ? 'bg-[var(--surface-card)] border-[var(--accent)]/50'
                                    : 'bg-[var(--surface-card)] border-[var(--border-subtle)]'
                                }`}
                              >
                                {/* Top Row: Checkmark, Title, and Expander */}
                                <div className="flex items-start gap-2.5">
                                  <button
                                    type="button"
                                    onClick={() => toggleRoadmapStepComplete(step.id)}
                                    className={`min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center shrink-0 transition-colors ${
                                      step.isCompleted
                                        ? 'bg-[var(--ok)] text-white'
                                        : 'bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)]'
                                    }`}
                                    aria-label={step.isCompleted ? 'Mark incomplete' : 'Mark completed'}
                                  >
                                    <CheckCircle2
                                      className={`w-4 h-4 ${step.isCompleted ? 'text-white' : 'text-[var(--text-muted)]'}`}
                                    />
                                  </button>

                                  <div className="flex-1 min-w-0">
                                    <div
                                      className={`text-sm font-bold tracking-tight leading-snug break-words ${
                                        step.isCompleted
                                          ? 'line-through text-[var(--text-muted)]'
                                          : 'text-[var(--text-primary)]'
                                      }`}
                                    >
                                      {step.title}
                                    </div>

                                    {step.description && (
                                      <p className="text-xs text-[var(--text-muted)] leading-relaxed mt-0.5">
                                        {step.description}
                                      </p>
                                    )}
                                  </div>

                                  {/* Sub-branch expander if has children */}
                                  {subSteps.length > 0 && (
                                    <button
                                      type="button"
                                      onClick={() => toggleStepExpand(step.id)}
                                      aria-label={isStepBranchOpen ? 'Collapse sub-items' : 'Expand sub-items'}
                                      className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center shrink-0"
                                      title={isStepBranchOpen ? 'Collapse sub-items' : 'Expand sub-items'}
                                    >
                                      {isStepBranchOpen ? (
                                        <ChevronDown className="w-4 h-4" />
                                      ) : (
                                        <ChevronRight className="w-4 h-4" />
                                      )}
                                    </button>
                                  )}
                                </div>

                                {/* Bottom Row: Status Tag, Date & Action Toolbar */}
                                <div className="flex items-center justify-between gap-2 pt-1.5 border-t border-[var(--border-subtle)]/60 flex-wrap">
                                  <div className="flex items-center gap-1.5 flex-wrap">
                                    <span
                                      className={`text-[10px] px-2 py-0.5 rounded-full font-semibold uppercase tracking-wider ${
                                        step.isCompleted
                                          ? 'bg-[var(--surface-sunken)] text-[var(--ok)] border border-[var(--ok)]/30'
                                          : isCurrentActive
                                          ? 'bg-[var(--surface-sunken)] text-[var(--accent)] border border-[var(--accent)]/30'
                                          : 'bg-[var(--surface-card-warm)] text-[var(--text-muted)] border border-[var(--border-subtle)]'
                                      }`}
                                    >
                                      {step.isCompleted ? 'Completed' : isCurrentActive ? 'In Progress' : 'Upcoming'}
                                    </span>

                                    {step.plannedDate && (
                                      <span className="text-[10px] font-mono font-semibold text-[var(--text-secondary)] tabular-nums">
                                        {step.plannedDate}
                                      </span>
                                    )}
                                  </div>

                                  {/* Right Controls */}
                                  <div className="flex items-center gap-1 shrink-0 ml-auto flex-wrap">
                                    <button
                                      type="button"
                                      onClick={() => {
                                        soundManager.playChime('success');
                                        addConnectedTask({
                                          title: step.title,
                                          pillar: 'learn',
                                          priority: 'medium',
                                          status: 'todo',
                                          isBacklog: !step.plannedDate,
                                          scheduledDate: step.plannedDate || null,
                                          estimatedDurationMinutes: step.durationMinutes || 45,
                                          tags: ['#roadmap_step'],
                                          checklist: []
                                        });
                                        showToast(`Added "${step.title}" to Daily Agenda`);
                                      }}
                                      className="min-h-[44px] py-1 px-2.5 rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--accent-sage)] text-xs font-semibold border border-[var(--border-subtle)] flex items-center gap-1 transition-colors"
                                      title="Convert to actionable task on Today's agenda"
                                    >
                                      <Target className="w-3.5 h-3.5 text-[var(--accent-sage)]" />
                                      <span className="hidden sm:inline">Agenda</span>
                                    </button>

                                    <button
                                      type="button"
                                      onClick={() => {
                                        soundManager.playChime('click');
                                        const prefill = createSchedulePrefillFromRoadmapStep(step, goal);
                                        openQuickAdd('timeblock', {
                                          title: prefill.title,
                                          duration: prefill.duration,
                                          date: prefill.date,
                                          startTime: prefill.startTime
                                        });
                                      }}
                                      className="min-h-[44px] py-1 px-2.5 rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--accent-amber)] text-xs font-semibold border border-[var(--border-subtle)] flex items-center gap-1 transition-colors"
                                      title="Schedule Focus Block for step"
                                    >
                                      <Calendar className="w-3.5 h-3.5 text-[var(--accent-amber)]" />
                                      <span className="hidden sm:inline">Block</span>
                                    </button>

                                    <button
                                      type="button"
                                      onClick={() => {
                                        setNotesModalItem({ type: 'step', item: step });
                                        setNotesDraft(step.notes || '');
                                      }}
                                      className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center"
                                      title="Notes & Timestamps"
                                      aria-label={`Notes for ${step.title}`}
                                    >
                                      <Clock className="w-4 h-4" />
                                    </button>

                                    <button
                                      type="button"
                                      onClick={() => {
                                        setStepModalGoalId(goal.id);
                                        setStepModalParentId(step.id);
                                        setEditingStep(null);
                                        setIsStepModalOpen(true);
                                      }}
                                      className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-muted)] hover:text-[var(--accent-amber)] flex items-center justify-center"
                                      title="Add nested sub-item"
                                      aria-label={`Add sub-item under ${step.title}`}
                                    >
                                      <Plus className="w-4 h-4" />
                                    </button>

                                    {confirmDeleteStepId === step.id ? (
                                      <div className="flex items-center gap-1">
                                        <button
                                          type="button"
                                          onClick={() => {
                                            deleteRoadmapStep(step.id);
                                            setConfirmDeleteStepId(null);
                                          }}
                                          className="min-h-[44px] px-2.5 rounded-xl bg-[var(--danger)] text-white text-xs font-semibold"
                                        >
                                          Confirm
                                        </button>
                                        <button
                                          type="button"
                                          onClick={() => setConfirmDeleteStepId(null)}
                                          className="min-h-[44px] px-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-secondary)]"
                                        >
                                          Cancel
                                        </button>
                                      </div>
                                    ) : (
                                      <button
                                        type="button"
                                        onClick={() => setConfirmDeleteStepId(step.id)}
                                        className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-muted)] hover:text-[var(--danger)] flex items-center justify-center"
                                        title="Delete prerequisite"
                                        aria-label={`Delete prerequisite ${step.title}`}
                                      >
                                        <Trash2 className="w-4 h-4" />
                                      </button>
                                    )}
                                  </div>
                                </div>
                              </div>

                              {/* Nested Sub-Steps (Indented with sub-connectors) */}
                              {isStepBranchOpen && subSteps.length > 0 && (
                                <div className="pl-5 flex flex-col gap-2 border-l border-dashed border-[var(--border-subtle)] ml-3 my-1">
                                  {subSteps.map(sub => (
                                    <div
                                      key={sub.id}
                                      className="flex items-center justify-between p-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] gap-2"
                                    >
                                      <div className="flex items-center gap-2 min-w-0 flex-1">
                                        <button
                                          type="button"
                                          onClick={() => toggleRoadmapStepComplete(sub.id)}
                                          aria-label={sub.isCompleted ? `Mark ${sub.title} incomplete` : `Mark ${sub.title} completed`}
                                          className={`min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center shrink-0 ${
                                            sub.isCompleted
                                              ? 'bg-[var(--ok)] text-white'
                                              : 'bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]'
                                          }`}
                                        >
                                          <CheckCircle2 className={`w-4 h-4 ${sub.isCompleted ? 'text-white' : 'opacity-0'}`} />
                                        </button>
                                        <span
                                          className={`text-xs font-medium truncate ${
                                            sub.isCompleted
                                              ? 'line-through text-[var(--text-muted)]'
                                              : 'text-[var(--text-primary)]'
                                          }`}
                                        >
                                          {sub.title}
                                        </span>
                                      </div>

                                      <div className="flex items-center gap-1 shrink-0">
                                        <button
                                          type="button"
                                          onClick={() => {
                                            setNotesModalItem({ type: 'step', item: sub });
                                            setNotesDraft(sub.notes || '');
                                          }}
                                          aria-label={`Notes for ${sub.title}`}
                                          className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center"
                                        >
                                          <Clock className="w-3.5 h-3.5" />
                                        </button>
                                        <button
                                          type="button"
                                          onClick={() => deleteRoadmapStep(sub.id)}
                                          aria-label={`Delete ${sub.title}`}
                                          className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-muted)] hover:text-[var(--danger)] flex items-center justify-center"
                                        >
                                          <Trash2 className="w-3.5 h-3.5" />
                                        </button>
                                      </div>
                                    </div>
                                  ))}
                                </div>
                              )}
                            </div>
                          );
                        })}
                      </div>
                    )}
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}

      {/* MODAL: NOTES & TIMESTAMP LOG */}
      {notesModalItem && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[var(--modal-backdrop)]" role="dialog" aria-modal="true" aria-label="Roadmap item notes">
          <div className="w-full max-w-lg rounded-2xl bg-[var(--surface-raised)] border border-[var(--border-subtle)] p-5 flex flex-col gap-3">
            <div className="flex items-center justify-between pb-3 border-b border-[var(--border-subtle)]">
              <div>
                <span className="text-[10px] font-mono uppercase text-[var(--accent-amber)] font-semibold">
                  {notesModalItem.type === 'goal' ? 'Learning Goal Notes' : 'Prerequisite Step Notes'}
                </span>
                <h3 className="text-sm font-semibold text-[var(--text-primary)] truncate max-w-xs sm:max-w-md">
                  {notesModalItem.item.title}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setNotesModalItem(null)}
                aria-label="Close notes"
                className="min-w-[44px] min-h-[44px] rounded-full bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {/* Timestamp insertion bar */}
            <div className="flex items-center justify-between gap-2 p-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
              <span className="text-xs text-[var(--text-secondary)]">
                Insert timestamp at cursor:
              </span>
              <button
                type="button"
                onClick={handleInsertTimestamp}
                className="min-h-[44px] py-1 px-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1"
              >
                <Clock className="w-3.5 h-3.5" />
                <span>+ Timestamp</span>
              </button>
            </div>

            <textarea
              ref={notesTextareaRef}
              value={notesDraft}
              onChange={e => setNotesDraft(e.target.value)}
              rows={8}
              placeholder="Record study takeaways, key insights, links, and dated progress notes..."
              className="w-full p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] font-mono focus:border-[var(--accent-amber)] focus:outline-none"
            />

            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setNotesModalItem(null)}
                className="min-h-[44px] py-2 px-4 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-secondary)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleSaveNotes}
                className="min-h-[44px] py-2 px-5 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold"
              >
                Save Notes
              </button>
            </div>
          </div>
        </div>
      )}

      {/* MODAL: TAG MANAGER */}
      {isTagManagerOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[var(--modal-backdrop)]" role="dialog" aria-modal="true" aria-label="Manage custom tags">
          <div className="w-full max-w-md rounded-2xl bg-[var(--surface-raised)] border border-[var(--border-subtle)] p-5 flex flex-col gap-3">
            <div className="flex items-center justify-between pb-2 border-b border-[var(--border-subtle)]">
              <h3 className="text-sm font-semibold text-[var(--text-primary)] flex items-center gap-1.5">
                <TagIcon className="w-4 h-4 text-[var(--accent-amber)]" /> Manage Custom Tags
              </h3>
              <button
                type="button"
                onClick={() => setIsTagManagerOpen(false)}
                aria-label="Close tag manager"
                className="min-w-[44px] min-h-[44px] rounded-full bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {/* Create Tag */}
            <div className="flex items-center gap-2">
              <input
                type="text"
                value={newTagName}
                onChange={e => setNewTagName(e.target.value)}
                placeholder="New tag label (e.g. Design, Math)..."
                aria-label="New tag label"
                className="flex-1 min-h-[44px] py-1.5 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none focus:border-[var(--accent-amber)]"
              />
              <input
                type="color"
                value={newTagColor}
                onChange={e => setNewTagColor(e.target.value)}
                aria-label="Tag color"
                className="w-11 h-11 rounded-xl bg-transparent border-0 cursor-pointer"
              />
              <button
                type="button"
                onClick={() => {
                  if (newTagName.trim()) {
                    addRoadmapTag(newTagName.trim(), newTagColor);
                    setNewTagName('');
                  }
                }}
                className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90"
              >
                Add
              </button>
            </div>

            {/* Existing tags list */}
            <div className="flex flex-col gap-1.5 max-h-60 overflow-y-auto mt-2">
              {state.roadmapTags.map(tag => (
                <div
                  key={tag.id}
                  className="flex items-center justify-between p-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] gap-2"
                >
                  <div className="flex items-center gap-2 min-w-0">
                    <span className="w-3.5 h-3.5 rounded-full shrink-0" style={{ backgroundColor: tag.color }} />
                    <span className="text-xs font-semibold text-[var(--text-primary)] truncate">{tag.name}</span>
                  </div>
                  {confirmDeleteTagId === tag.id ? (
                    <div className="flex items-center gap-1 shrink-0">
                      <button
                        type="button"
                        onClick={() => {
                          deleteRoadmapTag(tag.id);
                          setConfirmDeleteTagId(null);
                        }}
                        className="min-h-[44px] px-2.5 rounded-xl bg-[var(--danger)] text-white text-xs font-semibold"
                      >
                        Confirm
                      </button>
                      <button
                        type="button"
                        onClick={() => setConfirmDeleteTagId(null)}
                        className="min-h-[44px] px-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-secondary)]"
                      >
                        Cancel
                      </button>
                    </div>
                  ) : (
                    <button
                      type="button"
                      onClick={() => setConfirmDeleteTagId(tag.id)}
                      aria-label={`Delete tag ${tag.name}`}
                      className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-muted)] hover:text-[var(--danger)] flex items-center justify-center"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  )}
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* MODAL: GOAL EDITOR */}
      {isGoalModalOpen && (
        <GoalEditorModal
          goal={editingGoal}
          onClose={() => setIsGoalModalOpen(false)}
          onSave={goalData => {
            if (editingGoal) {
              updateRoadmapGoal(editingGoal.id, goalData);
            } else {
              addRoadmapGoal(goalData);
            }
            setIsGoalModalOpen(false);
          }}
          tags={state.roadmapTags}
        />
      )}

      {/* MODAL: STEP EDITOR */}
      {isStepModalOpen && (
        <StepEditorModal
          step={editingStep}
          goalId={stepModalGoalId}
          parentId={stepModalParentId}
          onClose={() => setIsStepModalOpen(false)}
          onSave={stepData => {
            if (editingStep) {
              updateRoadmapStep(editingStep.id, stepData);
            } else {
              addRoadmapStep(stepData);
            }
            setIsStepModalOpen(false);
          }}
          tags={state.roadmapTags}
        />
      )}
    </div>
  );
};

// Sub-component: Goal Editor Modal
const GoalEditorModal: React.FC<{
  goal: RoadmapGoal | null;
  onClose: () => void;
  onSave: (data: Omit<RoadmapGoal, 'id' | 'createdAt' | 'updatedAt'>) => void;
  tags: RoadmapTag[];
}> = ({ goal, onClose, onSave, tags }) => {
  const [title, setTitle] = useState(goal?.title || '');
  const [description, setDescription] = useState(goal?.description || '');
  const [plannedStartDate, setPlannedStartDate] = useState(goal?.plannedStartDate || '');
  const [targetCompletionDate, setTargetCompletionDate] = useState(goal?.targetCompletionDate || '');
  const [sessionTime, setSessionTime] = useState(goal?.sessionTime || '');
  const [duration, setDuration] = useState(goal?.estimatedDurationMinutes || 45);
  const [priority, setPriority] = useState<RoadmapGoalPriority>(goal?.priority || 'medium');
  const [status, setStatus] = useState<RoadmapGoalStatus>(goal?.status || 'planned');
  const [selectedTagIds, setSelectedTagIds] = useState<string[]>(goal?.tagIds || []);
  const [notes, setNotes] = useState(goal?.notes || '');

  const toggleTag = (id: string) => {
    setSelectedTagIds(prev => (prev.includes(id) ? prev.filter(t => t !== id) : [...prev, id]));
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    onSave({
      title: title.trim(),
      description: description.trim(),
      plannedStartDate: plannedStartDate || null,
      targetCompletionDate: targetCompletionDate || null,
      sessionTime: sessionTime || null,
      estimatedDurationMinutes: Number(duration) || 45,
      priority,
      status,
      tagIds: selectedTagIds,
      notes,
    });
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[var(--modal-backdrop)]" role="dialog" aria-modal="true" aria-label={goal ? 'Edit Learning Goal' : 'New Learning Goal'}>
      <form
        onSubmit={handleSubmit}
        className="w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-2xl bg-[var(--surface-raised)] border border-[var(--border-subtle)] p-5 flex flex-col gap-3"
      >
        <div className="flex items-center justify-between pb-2 border-b border-[var(--border-subtle)]">
          <h3 className="text-sm font-semibold text-[var(--text-primary)]">
            {goal ? 'Edit Learning Goal' : 'New Learning Goal'}
          </h3>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close goal editor"
            className="min-w-[44px] min-h-[44px] rounded-full bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div>
          <label className="text-xs font-bold text-[var(--text-secondary)] mb-1 block">Title *</label>
          <input
            type="text"
            required
            value={title}
            onChange={e => setTitle(e.target.value)}
            placeholder="e.g. Machine Learning Foundations"
            className="w-full p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none focus:border-[var(--accent-amber)]"
          />
        </div>

        <div>
          <label className="text-xs font-bold text-[var(--text-secondary)] mb-1 block">Description</label>
          <textarea
            value={description}
            onChange={e => setDescription(e.target.value)}
            rows={2}
            placeholder="High-level learning vision, key motives, and milestones..."
            className="w-full p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none focus:border-[var(--accent-amber)]"
          />
        </div>

        {/* Scheduling Row */}
        <div className="grid grid-cols-2 gap-2">
          <div>
            <label className="text-xs font-bold text-[var(--text-secondary)] mb-1 block">Start Date</label>
            <input
              type="date"
              value={plannedStartDate}
              onChange={e => setPlannedStartDate(e.target.value)}
              className="w-full p-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)]"
            />
          </div>
          <div>
            <label className="text-xs font-bold text-[var(--text-secondary)] mb-1 block">Target Date</label>
            <input
              type="date"
              value={targetCompletionDate}
              onChange={e => setTargetCompletionDate(e.target.value)}
              className="w-full p-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)]"
            />
          </div>
        </div>

        {/* Time and Duration */}
        <div className="grid grid-cols-2 gap-2">
          <div>
            <label className="text-xs font-bold text-[var(--text-secondary)] mb-1 block">Session Time (HH:MM)</label>
            <input
              type="time"
              value={sessionTime}
              onChange={e => setSessionTime(e.target.value)}
              className="w-full p-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)]"
            />
          </div>
          <div>
            <label className="text-xs font-bold text-[var(--text-secondary)] mb-1 block">Est. Duration (mins)</label>
            <input
              type="number"
              min={15}
              max={300}
              step={15}
              value={duration}
              onChange={e => setDuration(Number(e.target.value))}
              className="w-full p-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)]"
            />
          </div>
        </div>

        {/* Priority & Status */}
        <div className="grid grid-cols-2 gap-2">
          <div>
            <label className="text-xs font-bold text-[var(--text-secondary)] mb-1 block">Priority</label>
            <select
              value={priority}
              onChange={e => setPriority(e.target.value as RoadmapGoalPriority)}
              className="w-full p-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)]"
            >
              <option value="low">Low</option>
              <option value="medium">Medium</option>
              <option value="high">High</option>
              <option value="urgent">Urgent</option>
            </select>
          </div>
          <div>
            <label className="text-xs font-bold text-[var(--text-secondary)] mb-1 block">Status</label>
            <select
              value={status}
              onChange={e => setStatus(e.target.value as RoadmapGoalStatus)}
              className="w-full p-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)]"
            >
              <option value="planned">Planned</option>
              <option value="in_progress">In Progress</option>
              <option value="paused">Paused</option>
              <option value="completed">Completed</option>
              <option value="archived">Archived</option>
            </select>
          </div>
        </div>

        {/* Tags */}
        {tags.length > 0 && (
          <div>
            <label className="text-xs font-bold text-[var(--text-secondary)] mb-1 block">Tags</label>
            <div className="flex flex-wrap gap-1.5">
              {tags.map(t => {
                const isSelected = selectedTagIds.includes(t.id);
                return (
                  <button
                    key={t.id}
                    type="button"
                    onClick={() => toggleTag(t.id)}
                    className={`min-h-[44px] text-[11px] px-3 py-1 rounded-lg font-semibold border transition-colors ${
                      isSelected
                        ? 'text-white'
                        : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-secondary)]'
                    }`}
                    style={isSelected ? { backgroundColor: t.color, borderColor: t.color } : {}}
                  >
                    #{t.name}
                  </button>
                );
              })}
            </div>
          </div>
        )}

        {/* Notes */}
        <div>
          <label className="text-xs font-bold text-[var(--text-secondary)] mb-1 block">Initial Notes</label>
          <textarea
            value={notes}
            onChange={e => setNotes(e.target.value)}
            rows={2}
            placeholder="Key syllabus, textbooks, prerequisite resources..."
            className="w-full p-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] font-mono"
          />
        </div>

        <div className="flex justify-end gap-2 pt-3 border-t border-[var(--border-subtle)]">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] py-2 px-4 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-secondary)]"
          >
            Cancel
          </button>
          <button
            type="submit"
            className="min-h-[44px] py-2 px-5 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold"
          >
            {goal ? 'Update Goal' : 'Create Goal'}
          </button>
        </div>
      </form>
    </div>
  );
};

// Sub-component: Step Editor Modal
const StepEditorModal: React.FC<{
  step: RoadmapStep | null;
  goalId: string;
  parentId: string | null;
  onClose: () => void;
  onSave: (data: Omit<RoadmapStep, 'id' | 'createdAt' | 'updatedAt'>) => void;
  tags: RoadmapTag[];
}> = ({ step, goalId, parentId, onClose, onSave, tags }) => {
  const [title, setTitle] = useState(step?.title || '');
  const [description, setDescription] = useState(step?.description || '');
  const [plannedDate, setPlannedDate] = useState(step?.plannedDate || '');
  const [sessionTime, setSessionTime] = useState(step?.sessionTime || '');
  const [duration, setDuration] = useState(step?.durationMinutes || 45);
  const [selectedTagIds, setSelectedTagIds] = useState<string[]>(step?.tagIds || []);
  const [notes, setNotes] = useState(step?.notes || '');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    onSave({
      goalId: step?.goalId || goalId,
      parentId: step?.parentId !== undefined ? step.parentId : parentId,
      title: title.trim(),
      description: description.trim(),
      plannedDate: plannedDate || null,
      sessionTime: sessionTime || null,
      durationMinutes: Number(duration) || 30,
      tagIds: selectedTagIds,
      notes,
      isCompleted: step?.isCompleted || false,
      order: step?.order || 0,
    });
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[var(--modal-backdrop)]" role="dialog" aria-modal="true" aria-label={step ? 'Edit Prerequisite Step' : 'New Prerequisite Step'}>
      <form
        onSubmit={handleSubmit}
        className="w-full max-w-lg rounded-2xl bg-[var(--surface-raised)] border border-[var(--border-subtle)] p-5 flex flex-col gap-3"
      >
        <div className="flex items-center justify-between pb-2 border-b border-[var(--border-subtle)]">
          <h3 className="text-sm font-semibold text-[var(--text-primary)]">
            {step ? 'Edit Prerequisite Step' : parentId ? 'New Nested Sub-Step' : 'New Prerequisite Step'}
          </h3>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close step editor"
            className="min-w-[44px] min-h-[44px] rounded-full bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div>
          <label className="text-xs font-bold text-[var(--text-secondary)] mb-1 block">Step Title *</label>
          <input
            type="text"
            required
            value={title}
            onChange={e => setTitle(e.target.value)}
            placeholder="e.g. Step 1: Linear Algebra & Vector Spaces"
            className="w-full min-h-[44px] p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none focus:border-[var(--accent-amber)]"
          />
        </div>

        <div>
          <label className="text-xs font-bold text-[var(--text-secondary)] mb-1 block">Description</label>
          <textarea
            value={description}
            onChange={e => setDescription(e.target.value)}
            rows={2}
            placeholder="Specific learning outcome or exercise to accomplish..."
            className="w-full p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none focus:border-[var(--accent-amber)]"
          />
        </div>

        <div className="grid grid-cols-2 gap-2">
          <div>
            <label className="text-xs font-bold text-[var(--text-secondary)] mb-1 block">Planned Date</label>
            <input
              type="date"
              value={plannedDate}
              onChange={e => setPlannedDate(e.target.value)}
              className="w-full min-h-[44px] p-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)]"
            />
          </div>
          <div>
            <label className="text-xs font-bold text-[var(--text-secondary)] mb-1 block">Duration (mins)</label>
            <input
              type="number"
              value={duration}
              onChange={e => setDuration(Number(e.target.value))}
              className="w-full min-h-[44px] p-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] tabular-nums"
            />
          </div>
        </div>

        <div className="flex justify-end gap-2 pt-3 border-t border-[var(--border-subtle)]">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] py-2 px-4 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-secondary)]"
          >
            Cancel
          </button>
          <button
            type="submit"
            className="min-h-[44px] py-2 px-5 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold"
          >
            {step ? 'Update Step' : 'Add Step'}
          </button>
        </div>
      </form>
    </div>
  );
};
