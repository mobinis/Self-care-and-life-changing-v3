import React, { useState, useMemo } from 'react';
import {
  TimeBlockTask,
  CategoryTag,
} from '../../types';
import { useApp } from '../../context/AppContext';
import {
  Clock,
  Plus,
  Check,
  RotateCcw,
  AlertTriangle,
  Play,
  Pause,
  ChevronLeft,
  ChevronRight,
  Sparkles,
  Calendar,
  Layers,
  X,
  Edit3,
  Trash2,
  ArrowRight,
  Coffee,
  CheckCircle2,
  HelpCircle,
  CornerDownRight
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import {
  buildTimeBlockAgendaViewModel,
  applyMissedBlockDecision,
  TimeBlockViewModel,
  AgendaBufferSlot,
  MissedBlockDecision,
  BetaBlockStatus,
} from '../../utils/betaViewModels';
import { calculateEndTime, parseTimeMinutes } from '../../utils/timeBlockingEngine';

interface BetaTimeBlockAgendaProps {
  selectedDate: string;
  onDateChange: (date: string) => void;
  tasks: TimeBlockTask[];
  categories: CategoryTag[];
  onUpdateTasks: (updatedTasks: TimeBlockTask[]) => void;
  onOpenFocusSession?: (task: TimeBlockTask) => void;
  onOpenCheckIn?: (task: TimeBlockTask) => void;
  onOpenTimelineView?: () => void;
}

const DURATION_PRESETS = [5, 15, 25, 45, 60];

export const BetaTimeBlockAgenda: React.FC<BetaTimeBlockAgendaProps> = ({
  selectedDate,
  onDateChange,
  tasks,
  categories,
  onUpdateTasks,
  onOpenFocusSession,
  onOpenCheckIn,
  onOpenTimelineView,
}) => {
  const { state: appState, showToast, awardXp, awardCoins } = useApp();

  // Local state for Quick Add / Edit Block Modal
  const [isAddModalOpen, setIsAddModalOpen] = useState(false);
  const [newTitle, setNewTitle] = useState('');
  const [newStartTime, setNewStartTime] = useState('09:00');
  const [newDuration, setNewDuration] = useState(25);
  const [isCustomDuration, setIsCustomDuration] = useState(false);
  const [newCategory, setNewCategory] = useState<string>('deep-work');
  const [newEnergy, setNewEnergy] = useState<'low' | 'medium' | 'high'>('medium');
  const [newNotes, setNewNotes] = useState('');
  const [newLinkedSystemId, setNewLinkedSystemId] = useState<string>('');
  const [newLinkedEntityId, setNewLinkedEntityId] = useState<string>('');
  const [newLinkedReminderId, setNewLinkedReminderId] = useState<string>('');
  const [showAdvancedFields, setShowAdvancedFields] = useState(false);

  // Active missed-plan decision surface & expansion
  const [activeDecisionBlockId, setActiveDecisionBlockId] = useState<string | null>(null);
  const [showAllLateBlocks, setShowAllLateBlocks] = useState(false);

  // Block editing & undo delete state
  const [editingBlock, setEditingBlock] = useState<TimeBlockTask | null>(null);
  const [lastDeletedBlock, setLastDeletedBlock] = useState<TimeBlockTask | null>(null);

  const todayStr = DateUtils.todayStr();
  const isToday = selectedDate === todayStr;

  // Build pure chronological agenda view model from AppState
  const agendaVm = useMemo(() => {
    return buildTimeBlockAgendaViewModel(appState, selectedDate);
  }, [appState, selectedDate, tasks]);

  // 7-day phone day strip centered around selectedDate (-2 .. +4 days)
  const dayStripDates = useMemo(() => {
    const offsets = [-2, -1, 0, 1, 2, 3, 4];
    return offsets.map(offset => {
      const dateStr = DateUtils.addDays(selectedDate, offset);
      const parts = dateStr.split('-').map(n => parseInt(n, 10));
      const d = parts.length === 3 ? new Date(parts[0], parts[1] - 1, parts[2]) : new Date();
      return {
        dateStr,
        weekdayShort: d.toLocaleDateString('en-US', { weekday: 'short' }).slice(0, 1),
        dayNum: d.getDate(),
        isToday: dateStr === todayStr,
        isSelected: dateStr === selectedDate,
      };
    });
  }, [selectedDate, todayStr]);

  // Read-only reminder choices for optional block reference
  const readOnlyReminderOptions = useMemo(() => {
    const opts: Array<{ id: string; label: string }> = [];
    for (const r of appState.rm || []) {
      opts.push({ id: r.id, label: `${r.n}${r.tm ? ` (${r.tm})` : ''}` });
    }
    for (const r of appState.advancedReminders || []) {
      const d = new Date(r.scheduledTime);
      const hhmm = `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
      opts.push({ id: r.id, label: `${r.title} (${hhmm})` });
    }
    for (const m of appState.multiDayAlarms || []) {
      opts.push({ id: m.id, label: `${m.label}${m.times?.[0] ? ` (${m.times[0]})` : ''}` });
    }
    return opts;
  }, [appState.rm, appState.advancedReminders, appState.multiDayAlarms]);

  const activeSystems = useMemo(
    () => (appState.systems || []).filter(s => s.status !== 'archived'),
    [appState.systems]
  );

  const practiceOptions = useMemo(
    () => (appState.nodes || []).filter(n => n.p !== '0' && !n.isArchived).slice(0, 40),
    [appState.nodes]
  );

  // Navigate calendar days
  const handlePrevDay = () => {
    soundManager.playChime('click');
    onDateChange(DateUtils.addDays(selectedDate, -1));
  };

  const handleNextDay = () => {
    soundManager.playChime('click');
    onDateChange(DateUtils.addDays(selectedDate, 1));
  };

  const handleGoToday = () => {
    soundManager.playChime('click');
    onDateChange(todayStr);
  };

  // 1-Tap Toggle Complete
  const handleToggleComplete = (block: TimeBlockTask) => {
    soundManager.playChime('success');
    const isNowDone = !block.completed;
    const nowIso = new Date().toISOString();

    const updated = tasks.map(t => {
      if (t.id === block.id) {
        return {
          ...t,
          completed: isNowDone,
          status: isNowDone ? ('done' as BetaBlockStatus) : ('planned' as BetaBlockStatus),
          outcome: isNowDone ? ('completed' as const) : undefined,
          completedAt: isNowDone ? nowIso : undefined,
          updatedAt: nowIso,
        };
      }
      return t;
    });

    onUpdateTasks(updated);
    if (isNowDone) {
      awardXp(15, `Completed time block: ${block.title}`);
      awardCoins(2);
      showToast(`✓ Completed: "${block.title}" (+15 XP)`);
    } else {
      showToast(`Reopened: "${block.title}"`);
    }
  };

  // Start / Continue Block
  const handleStartOrContinue = (block: TimeBlockTask) => {
    soundManager.playChime('click');
    const nowIso = new Date().toISOString();
    const updated = tasks.map(t => {
      if (t.id === block.id) {
        return {
          ...t,
          status: 'inProgress' as const,
          outcome: undefined,
          actualStartTime: t.actualStartTime || `${String(new Date().getHours()).padStart(2, '0')}:${String(new Date().getMinutes()).padStart(2, '0')}`,
          updatedAt: nowIso,
        };
      }
      return t;
    });
    onUpdateTasks(updated);

    if (onOpenFocusSession) {
      onOpenFocusSession(block);
    } else {
      showToast(`▶ Started: "${block.title}"`);
    }
  };

  // Apply Missed Block Decision (non-cascading, preserves history)
  const handleMissedDecision = (blockId: string, decision: MissedBlockDecision) => {
    soundManager.playChime('click');
    const updated = applyMissedBlockDecision(tasks, blockId, decision, {
      todayStr,
      tomorrowStr: DateUtils.addDays(todayStr, 1),
    });
    onUpdateTasks(updated);
    setActiveDecisionBlockId(null);

    const labels: Record<MissedBlockDecision, string> = {
      later: 'Rescheduled for later today',
      tomorrow: 'Moved to tomorrow morning',
      recover: 'Switched to 15-minute recovery version',
      skip: 'Skipped for today (history preserved)',
      pause: 'Paused calmly without penalty',
    };
    showToast(`✓ ${labels[decision]}`);
  };

  const openCreateModal = (presetStartTime?: string, presetDuration = 25) => {
    setEditingBlock(null);
    setNewTitle('');
    if (presetStartTime) {
      setNewStartTime(presetStartTime);
    } else {
      const now = new Date();
      const h = String(now.getHours()).padStart(2, '0');
      const m = now.getMinutes() >= 30 ? '30' : '00';
      setNewStartTime(`${h}:${m}`);
    }
    setNewDuration(presetDuration);
    setIsCustomDuration(!DURATION_PRESETS.includes(presetDuration));
    setNewCategory('deep-work');
    setNewEnergy('medium');
    setNewNotes('');
    setNewLinkedSystemId('');
    setNewLinkedEntityId('');
    setNewLinkedReminderId('');
    setShowAdvancedFields(false);
    setIsAddModalOpen(true);
  };

  const openEditModal = (block: TimeBlockTask) => {
    soundManager.playChime('click');
    const dur = Math.max(5, block.actualDurationMinutes || block.estimatedDurationMinutes || 25);
    setEditingBlock(block);
    setNewTitle(block.title);
    setNewStartTime(block.scheduledTime || '09:00');
    setNewDuration(dur);
    setIsCustomDuration(!DURATION_PRESETS.includes(dur));
    setNewCategory(block.category || 'deep-work');
    setNewEnergy((block.energy as 'low' | 'medium' | 'high') || 'medium');
    setNewNotes(block.notes || '');
    setNewLinkedSystemId(block.linkedSystemId || '');
    setNewLinkedEntityId(block.linkedEntityId || '');
    setNewLinkedReminderId(block.linkedReminderId || '');
    setShowAdvancedFields(
      Boolean(
        block.notes ||
          block.linkedSystemId ||
          block.linkedEntityId ||
          block.linkedReminderId ||
          (block.energy && block.energy !== 'medium')
      )
    );
    setIsAddModalOpen(true);
  };

  // Quick Add or Edit Block submission
  const handleCreateOrSaveBlock = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newTitle.trim()) return;

    soundManager.playChime('success');
    const nowIso = new Date().toISOString();
    const duration = Math.max(5, newDuration);
    const endTime = calculateEndTime(newStartTime, duration);

    if (editingBlock) {
      const updated = tasks.map(t => {
        if (t.id !== editingBlock.id) return t;
        return {
          ...t,
          title: newTitle.trim(),
          scheduledTime: newStartTime,
          plannedEndTime: endTime,
          category: newCategory,
          energy: newEnergy,
          estimatedDurationMinutes: duration,
          actualDurationMinutes: duration,
          notes: newNotes.trim() || undefined,
          linkedSystemId: newLinkedSystemId || undefined,
          linkedEntityId: !newLinkedSystemId && newLinkedEntityId ? newLinkedEntityId : undefined,
          linkedReminderId: newLinkedReminderId || undefined,
          updatedAt: nowIso,
        };
      });
      onUpdateTasks(updated);
      showToast(`✓ Updated: "${newTitle.trim()}" (${newStartTime}, ${duration}m)`);
    } else {
      const newBlock: TimeBlockTask = {
        id: `tb_${Date.now()}_${Math.random().toString(36).substring(2, 7)}`,
        title: newTitle.trim(),
        date: selectedDate,
        scheduledTime: newStartTime,
        plannedEndTime: endTime,
        inTimeline: true,
        category: newCategory,
        energy: newEnergy,
        estimatedDurationMinutes: duration,
        actualDurationMinutes: duration,
        status: 'planned',
        completed: false,
        notes: newNotes.trim() || undefined,
        linkedSystemId: newLinkedSystemId || undefined,
        linkedEntityId: !newLinkedSystemId && newLinkedEntityId ? newLinkedEntityId : undefined,
        linkedReminderId: newLinkedReminderId || undefined,
        createdAt: nowIso,
        updatedAt: nowIso,
      };

      onUpdateTasks([...tasks, newBlock]);
      awardXp(5, 'Created scheduled time block');
      showToast(`✓ Scheduled: "${newTitle.trim()}" at ${newStartTime} (${duration}m)`);
    }

    setEditingBlock(null);
    setNewTitle('');
    setNewNotes('');
    setNewLinkedSystemId('');
    setNewLinkedEntityId('');
    setNewLinkedReminderId('');
    setShowAdvancedFields(false);
    setIsAddModalOpen(false);
  };

  // Delete Block with Undo support
  const handleDeleteBlock = (blockId: string) => {
    soundManager.playChime('click');
    const deleted = tasks.find(t => t.id === blockId) || null;
    const updated = tasks.filter(t => t.id !== blockId);
    onUpdateTasks(updated);
    if (deleted) {
      setLastDeletedBlock(deleted);
    }
    showToast('Block removed — tap Undo if needed');
  };

  const handleUndoDelete = () => {
    if (!lastDeletedBlock) return;
    soundManager.playChime('success');
    const exists = tasks.some(t => t.id === lastDeletedBlock.id);
    if (!exists) {
      onUpdateTasks([...tasks, lastDeletedBlock]);
    }
    showToast(`✓ Restored: "${lastDeletedBlock.title}"`);
    setLastDeletedBlock(null);
  };

  // Format header date title
  const dateHeading = useMemo(() => {
    try {
      const parts = selectedDate.split('-');
      if (parts.length === 3) {
        const d = new Date(parseInt(parts[0]), parseInt(parts[1]) - 1, parseInt(parts[2]));
        return d.toLocaleDateString(undefined, {
          weekday: 'short',
          month: 'short',
          day: 'numeric',
        });
      }
    } catch {
      // fallback
    }
    return selectedDate;
  }, [selectedDate]);

  return (
    <div className="flex flex-col gap-4 w-full max-w-3xl mx-auto pb-12 animate-fade-in">
      {/* 1. Header Bar: Date Navigation & Quick Actions */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs">
        {/* Date Selector */}
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={handlePrevDay}
            aria-label="Previous day"
            className="w-11 h-11 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-primary)] hover:border-[var(--accent-amber)] flex items-center justify-center transition-all active:scale-95"
          >
            <ChevronLeft className="w-5 h-5" />
          </button>

          <div className="flex flex-col px-1">
            <div className="flex items-center gap-2">
              <span className="text-base sm:text-lg font-black text-[var(--text-primary)] tracking-tight">
                {dateHeading}
              </span>
              {isToday && (
                <span className="px-2 py-0.5 rounded-full text-[10px] font-black uppercase tracking-wider bg-[var(--accent-amber)]/15 text-[var(--accent-amber)] border border-[var(--accent-amber)]/30">
                  Today
                </span>
              )}
            </div>
            <div className="text-xs text-[var(--text-muted)] flex items-center gap-2 font-medium">
              <span>{agendaVm.completedCount} of {agendaVm.totalCount} completed</span>
              <span>•</span>
              <span>{agendaVm.plannedMinutes} min planned</span>
            </div>
          </div>

          <button
            type="button"
            onClick={handleNextDay}
            aria-label="Next day"
            className="w-11 h-11 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-primary)] hover:border-[var(--accent-amber)] flex items-center justify-center transition-all active:scale-95"
          >
            <ChevronRight className="w-5 h-5" />
          </button>

          {!isToday && (
            <button
              type="button"
              onClick={handleGoToday}
              className="min-h-[44px] px-3 py-1.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-muted)] hover:text-[var(--text-primary)] transition-all ml-1"
            >
              Today
            </button>
          )}
        </div>

        {/* Action Buttons: Add Block & Switch to Timeline */}
        <div className="flex items-center gap-2 shrink-0">
          {onOpenTimelineView && (
            <button
              type="button"
              onClick={onOpenTimelineView}
              className="min-h-[44px] px-3.5 py-2 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center gap-1.5 active:scale-95 transition-all"
              title="Open visual 24h timeline grid"
            >
              <Calendar className="w-4 h-4 text-[var(--accent-amber)]" />
              <span>Timeline view</span>
            </button>
          )}

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              openCreateModal();
            }}
            aria-label="Add time block"
            className="min-h-[44px] px-4 py-2 rounded-2xl bg-[var(--accent-amber)] hover:bg-[var(--accent-amber-hover)] text-white text-xs font-black flex items-center gap-1.5 shadow-md shadow-amber-500/20 active:scale-95 transition-all"
          >
            <Plus className="w-4 h-4 stroke-[3]" />
            <span>Add Block</span>
          </button>
        </div>
      </div>

      {/* 1B. Phone 7-Day Horizontal Scroller */}
      <div
        className="grid grid-cols-7 gap-1 px-1"
        role="group"
        aria-label="Choose day"
      >
        {dayStripDates.map(day => (
          <button
            key={day.dateStr}
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              onDateChange(day.dateStr);
            }}
            aria-pressed={day.isSelected}
            aria-label={`${day.dateStr}${day.isToday ? ' (Today)' : ''}`}
            className={`min-h-[48px] py-1.5 rounded-2xl border flex flex-col items-center justify-center gap-0.5 transition-all active:scale-95 ${
              day.isSelected
                ? 'bg-[var(--accent-amber)] border-[var(--accent-amber)] text-white shadow-xs'
                : day.isToday
                ? 'bg-[var(--accent-amber-light)] border-[var(--accent-amber)]/40 text-[var(--accent-amber)]'
                : 'bg-[var(--surface-card)] border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
            }`}
          >
            <span className="text-[10px] font-bold uppercase opacity-80 leading-none">
              {day.weekdayShort}
            </span>
            <span className="text-xs font-black tabular-nums leading-none mt-0.5">
              {day.dayNum}
            </span>
          </button>
        ))}
      </div>

      {/* Undo Delete Banner */}
      {lastDeletedBlock && (
        <div
          role="status"
          className="px-4 py-2.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--accent-amber)]/50 flex items-center justify-between gap-2 animate-fade-in"
        >
          <span className="text-xs font-semibold text-[var(--text-primary)] truncate">
            Removed "{lastDeletedBlock.title}"
          </span>
          <div className="flex items-center gap-1.5 shrink-0">
            <button
              type="button"
              onClick={handleUndoDelete}
              className="min-h-[44px] px-3 py-1.5 rounded-xl bg-[var(--accent-amber)] text-white text-xs font-black flex items-center gap-1 active:scale-95"
            >
              <RotateCcw className="w-3.5 h-3.5" />
              <span>Undo</span>
            </button>
            <button
              type="button"
              onClick={() => setLastDeletedBlock(null)}
              aria-label="Dismiss undo notice"
              className="min-w-[44px] min-h-[44px] rounded-xl bg-[var(--surface-card-warm)] text-[var(--text-muted)] flex items-center justify-center"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>
      )}

      {/* 2. HERO CARD: Current or Next Actionable Block */}
      {agendaVm.currentOrNext && (
        <div
          className={`p-4 sm:p-5 rounded-3xl border transition-all ${
            agendaVm.currentOrNext.isCurrent
              ? 'bg-gradient-to-br from-amber-500/15 to-emerald-500/10 border-[var(--accent-amber)]/60 shadow-md ring-1 ring-[var(--accent-amber)]/30'
              : 'bg-[var(--surface-card)] border-[var(--border-subtle)] shadow-xs'
          }`}
        >
          <div className="flex items-center justify-between gap-2 mb-2 flex-wrap">
            <span
              className={`px-2.5 py-0.5 rounded-full text-[10px] font-black uppercase tracking-wider flex items-center gap-1.5 ${
                agendaVm.currentOrNext.isCurrent
                  ? 'bg-[var(--accent-amber)] text-white'
                  : 'bg-[var(--surface-card-warm)] text-[var(--text-muted)] border border-[var(--border-subtle)]'
              }`}
            >
              <Clock className="w-3 h-3" />
              <span>{agendaVm.currentOrNext.isCurrent ? 'Happening Now' : 'Up Next'}</span>
            </span>

            <span className="text-xs font-mono font-bold text-[var(--accent-amber)]">
              {agendaVm.currentOrNext.block.scheduledTime} – {agendaVm.currentOrNext.block.plannedEndTime || calculateEndTime(agendaVm.currentOrNext.block.scheduledTime || '09:00', agendaVm.currentOrNext.durationMinutes)}
              <span className="text-[var(--text-muted)] ml-1 font-sans">({agendaVm.currentOrNext.durationMinutes} min)</span>
            </span>
          </div>

          <div className="flex items-start justify-between gap-3">
            <div className="min-w-0 flex-1">
              <h3 className="text-base sm:text-lg font-black text-[var(--text-primary)] tracking-tight leading-snug">
                {agendaVm.currentOrNext.block.title}
              </h3>

              {/* Linked Label (System / Practice / Reminder) */}
              <div className="flex items-center gap-2 mt-1 flex-wrap text-xs text-[var(--text-muted)]">
                {agendaVm.currentOrNext.linkedLabel && (
                  <span className="px-2 py-0.5 rounded-md bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[11px] font-semibold text-[var(--text-secondary)]">
                    {agendaVm.currentOrNext.linkedLabel}
                  </span>
                )}
                {agendaVm.currentOrNext.linkedReminderLabel && (
                  <span className="px-2 py-0.5 rounded-md bg-rose-500/10 border border-rose-500/30 text-[11px] font-semibold text-rose-500 dark:text-rose-400">
                    🔔 {agendaVm.currentOrNext.linkedReminderLabel}
                  </span>
                )}
                {agendaVm.currentOrNext.block.category && (
                  <span className="capitalize">{agendaVm.currentOrNext.block.category}</span>
                )}
              </div>
            </div>

            {/* Primary Action Button */}
            <div className="flex items-center gap-2 shrink-0">
              {agendaVm.currentOrNext.status !== 'done' && (
                <button
                  type="button"
                  onClick={() => handleToggleComplete(agendaVm.currentOrNext!.block)}
                  aria-label={`Mark "${agendaVm.currentOrNext.block.title}" done`}
                  className="w-11 h-11 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-[var(--text-muted)] hover:text-[var(--accent-sage)] flex items-center justify-center active:scale-95 transition-all"
                  title="Mark done"
                >
                  <Check className="w-5 h-5 stroke-[2.5]" />
                </button>
              )}

              <button
                type="button"
                onClick={() => {
                  if (agendaVm.currentOrNext!.status === 'done') {
                    handleToggleComplete(agendaVm.currentOrNext!.block);
                  } else {
                    handleStartOrContinue(agendaVm.currentOrNext!.block);
                  }
                }}
                className={`min-h-[44px] px-4 py-2.5 rounded-2xl font-black text-xs uppercase tracking-wider flex items-center gap-1.5 shadow-md active:scale-95 transition-all ${
                  agendaVm.currentOrNext.isCurrent
                    ? 'bg-[var(--accent-amber)] hover:bg-[var(--accent-amber-hover)] text-white shadow-amber-500/30'
                    : 'bg-[var(--accent-sage)] hover:bg-[var(--accent-sage)]/90 text-white shadow-emerald-500/20'
                }`}
              >
                {agendaVm.currentOrNext.isCurrent ? <Play className="w-4 h-4 fill-current" /> : <ArrowRight className="w-4 h-4 stroke-[2.5]" />}
                <span>
                  {agendaVm.currentOrNext.primaryAction === 'continue'
                    ? 'Continue'
                    : agendaVm.currentOrNext.primaryAction === 'start'
                    ? 'Start now'
                    : agendaVm.currentOrNext.primaryAction === 'recover'
                    ? 'Recover'
                    : 'Review'}
                </span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* 3. LATE / MISSED BLOCK DECISION NOTICE (Compassionate & Non-Cascading) */}
      {agendaVm.lateBlocks.length > 0 && (
        <div className="p-4 rounded-3xl bg-amber-500/10 border border-amber-500/30 flex flex-col gap-3">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <div className="flex items-center gap-2">
              <AlertTriangle className="w-4 h-4 text-amber-500 shrink-0" />
              <span className="text-xs font-black uppercase tracking-wider text-amber-600 dark:text-amber-300">
                Recovery option available ({agendaVm.lateBlocks.length} block{agendaVm.lateBlocks.length > 1 ? 's' : ''})
              </span>
            </div>
            <span className="text-[11px] text-[var(--text-muted)]">
              No pressure — adjust calmly without cascading your schedule
            </span>
          </div>

          <div className="flex flex-col gap-2">
            {(showAllLateBlocks ? agendaVm.lateBlocks : agendaVm.lateBlocks.slice(0, 2)).map(lateItem => {
              const isOpen = activeDecisionBlockId === lateItem.block.id;
              return (
                <div
                  key={lateItem.block.id}
                  className="p-3 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex flex-col gap-2"
                >
                  <div className="flex items-center justify-between gap-2">
                    <div className="min-w-0">
                      <span className="text-xs font-bold text-[var(--text-primary)] block truncate">
                        {lateItem.block.title}
                      </span>
                      <span className="text-[11px] text-[var(--text-muted)] font-mono">
                        Scheduled {lateItem.block.scheduledTime} ({lateItem.durationMinutes}m)
                      </span>
                    </div>

                    <button
                      type="button"
                      onClick={() => setActiveDecisionBlockId(isOpen ? null : lateItem.block.id)}
                      className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] hover:border-[var(--accent-amber)] transition-all shrink-0"
                    >
                      {isOpen ? 'Close' : 'Choose option'}
                    </button>
                  </div>

                  {/* Decision Surface */}
                  {isOpen && (
                    <div className="grid grid-cols-2 sm:grid-cols-5 gap-1.5 pt-2 border-t border-[var(--border-subtle)]">
                      <button
                        type="button"
                        onClick={() => handleMissedDecision(lateItem.block.id, 'later')}
                        className="min-h-[44px] p-2 rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[11px] font-bold text-[var(--text-primary)] flex flex-col items-center justify-center text-center transition-all"
                      >
                        <Clock className="w-3.5 h-3.5 text-amber-500 mb-0.5" />
                        <span>Later today</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => handleMissedDecision(lateItem.block.id, 'tomorrow')}
                        className="min-h-[44px] p-2 rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[11px] font-bold text-[var(--text-primary)] flex flex-col items-center justify-center text-center transition-all"
                      >
                        <Calendar className="w-3.5 h-3.5 text-blue-500 mb-0.5" />
                        <span>Tomorrow</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => handleMissedDecision(lateItem.block.id, 'recover')}
                        className="min-h-[44px] p-2 rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[11px] font-bold text-[var(--text-primary)] flex flex-col items-center justify-center text-center transition-all"
                      >
                        <RotateCcw className="w-3.5 h-3.5 text-emerald-500 mb-0.5" />
                        <span>15m Recovery</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => handleMissedDecision(lateItem.block.id, 'skip')}
                        className="min-h-[44px] p-2 rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[11px] font-bold text-[var(--text-muted)] flex flex-col items-center justify-center text-center transition-all"
                      >
                        <X className="w-3.5 h-3.5 text-zinc-400 mb-0.5" />
                        <span>Skip block</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => handleMissedDecision(lateItem.block.id, 'pause')}
                        className="min-h-[44px] p-2 rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[11px] font-bold text-rose-500 dark:text-rose-400 flex flex-col items-center justify-center text-center transition-all"
                      >
                        <Pause className="w-3.5 h-3.5 text-rose-500 mb-0.5" />
                        <span>Pause/Rest</span>
                      </button>
                    </div>
                  )}
                </div>
              );
            })}
            {agendaVm.lateBlocks.length > 2 && (
              <button
                type="button"
                onClick={() => setShowAllLateBlocks(prev => !prev)}
                className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-amber-500/30 text-xs font-bold text-amber-600 dark:text-amber-300 self-start"
              >
                {showAllLateBlocks
                  ? 'Show fewer recovery blocks'
                  : `Show all ${agendaVm.lateBlocks.length} recovery blocks`}
              </button>
            )}
          </div>
        </div>
      )}

      {/* 4. CHRONOLOGICAL TODAY AGENDA LIST WITH OPEN BUFFERS */}
      <div className="flex flex-col gap-2.5">
        <div className="flex items-center justify-between px-2">
          <span className="text-xs font-black uppercase tracking-wider text-[var(--text-muted)]">
            Chronological Agenda
          </span>
          <span className="text-[11px] text-[var(--text-muted)]">
            {agendaVm.items.length} block{agendaVm.items.length === 1 ? '' : 's'} scheduled
          </span>
        </div>

        {agendaVm.items.length === 0 ? (
          <div className="p-8 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-center flex flex-col items-center justify-center gap-3">
            <div className="w-12 h-12 rounded-2xl bg-[var(--surface-card-warm)] flex items-center justify-center text-xl text-[var(--accent-amber)]">
              ⏱️
            </div>
            <div>
              <h4 className="text-sm font-black text-[var(--text-primary)]">No blocks scheduled for {dateHeading}</h4>
              <p className="text-xs text-[var(--text-muted)] max-w-sm mt-0.5">
                Add 1 or 2 high-priority blocks to build momentum without overfilling your day.
              </p>
            </div>
            <button
              type="button"
              onClick={() => openCreateModal()}
              className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--accent-amber)] text-white text-xs font-bold flex items-center gap-1.5 shadow-sm active:scale-95 transition-all mt-1"
            >
              <Plus className="w-4 h-4 stroke-[3]" />
              <span>Add first block</span>
            </button>
          </div>
        ) : (
          <div className="flex flex-col gap-2">
            {agendaVm.items.map((item, idx) => {
              const isDone = item.status === 'done';
              const isInProgress = item.status === 'inProgress' || item.isCurrent;
              const isPaused = item.status === 'paused';
              const isSkipped = item.status === 'skipped';

              // Check if there is an open buffer right before this item
              const prevItem = idx > 0 ? agendaVm.items[idx - 1] : null;
              const hasBufferBefore = prevItem && item.startMinute - prevItem.endMinute >= 15;
              const bufferMinutes = prevItem ? item.startMinute - prevItem.endMinute : 0;

              return (
                <React.Fragment key={item.block.id}>
                  {/* Open Buffer Slot (Free / Breathing Space) */}
                  {hasBufferBefore && (
                    <div className="flex items-center justify-between px-3 py-2 rounded-2xl bg-[var(--surface-card-warm)]/60 border border-dashed border-[var(--border-subtle)] text-[11px] text-[var(--text-muted)]">
                      <div className="flex items-center gap-2 min-w-0">
                        <Coffee className="w-3.5 h-3.5 text-emerald-600 dark:text-emerald-400 shrink-0" />
                        <span className="font-medium truncate">
                          {bufferMinutes} min open buffer ({prevItem.block.plannedEndTime || '–'} – {item.block.scheduledTime})
                        </span>
                      </div>
                      <button
                        type="button"
                        onClick={() => {
                          soundManager.playChime('click');
                          openCreateModal(prevItem.block.plannedEndTime || '12:00', Math.min(25, bufferMinutes));
                        }}
                        className="min-h-[44px] px-2 text-xs font-bold text-[var(--accent-amber)] hover:underline flex items-center gap-0.5 shrink-0"
                      >
                        <Plus className="w-3.5 h-3.5" />
                        <span>Add in buffer</span>
                      </button>
                    </div>
                  )}

                  {/* Block Row */}
                  <div
                    className={`p-3.5 rounded-2xl border transition-all flex items-center justify-between gap-3 ${
                      isDone
                        ? 'bg-[var(--surface-card-warm)]/40 border-[var(--border-subtle)] opacity-75'
                        : isInProgress
                        ? 'bg-[var(--surface-card)] border-[var(--accent-amber)] shadow-xs ring-1 ring-[var(--accent-amber)]/20'
                        : isPaused
                        ? 'bg-rose-500/5 border-rose-500/30'
                        : 'bg-[var(--surface-card)] border-[var(--border-subtle)] hover:border-[var(--accent-amber)]/40'
                    }`}
                  >
                    {/* Time Badge + Checkbox + Title */}
                    <div className="flex items-center gap-3 min-w-0 flex-1">
                      {/* Checkbox (>=44px phone tap target) */}
                      <button
                        type="button"
                        onClick={() => handleToggleComplete(item.block)}
                        aria-label={`Toggle completion for ${item.block.title}`}
                        className={`min-w-[44px] min-h-[44px] w-11 h-11 rounded-xl border flex items-center justify-center shrink-0 transition-all active:scale-90 ${
                          isDone
                            ? 'bg-[var(--accent-sage)] border-[var(--accent-sage)] text-white'
                            : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-transparent hover:border-[var(--accent-sage)]'
                        }`}
                      >
                        <Check className="w-4 h-4 stroke-[3]" />
                      </button>

                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2 flex-wrap">
                          <span
                            className={`text-xs font-mono font-bold shrink-0 ${
                              isDone ? 'text-[var(--text-muted)]' : 'text-[var(--accent-amber)]'
                            }`}
                          >
                            {item.block.scheduledTime}
                          </span>

                          <span
                            className={`text-xs font-bold truncate leading-tight ${
                              isDone ? 'line-through text-[var(--text-muted)]' : 'text-[var(--text-primary)]'
                            }`}
                          >
                            {item.block.title}
                          </span>

                          {/* Status Badge */}
                          {isInProgress && (
                            <span className="px-1.5 py-0.2 rounded text-[9px] font-black uppercase bg-[var(--accent-amber)] text-white">
                              Active
                            </span>
                          )}
                          {isPaused && (
                            <span className="px-1.5 py-0.2 rounded text-[9px] font-bold bg-rose-500/20 text-rose-500">
                              Paused
                            </span>
                          )}
                          {isSkipped && (
                            <span className="px-1.5 py-0.2 rounded text-[9px] font-bold bg-zinc-500/20 text-zinc-400">
                              Skipped
                            </span>
                          )}
                        </div>

                        {/* Metadata row: Duration + Linked entities */}
                        <div className="flex items-center gap-2 mt-0.5 text-[10px] text-[var(--text-muted)] flex-wrap">
                          <span>{item.durationMinutes} min</span>
                          {item.linkedLabel && (
                            <>
                              <span>•</span>
                              <span className="text-[var(--text-secondary)] font-medium truncate max-w-[150px]">
                                {item.linkedLabel}
                              </span>
                            </>
                          )}
                          {item.linkedReminderLabel && (
                            <>
                              <span>•</span>
                              <span className="text-rose-500 font-medium">🔔 Alert</span>
                            </>
                          )}
                        </div>
                      </div>
                    </div>

                    {/* Actions: Start, Edit, Delete */}
                    <div className="flex items-center gap-1 shrink-0">
                      {!isDone && (
                        <button
                          type="button"
                          onClick={() => handleStartOrContinue(item.block)}
                          aria-label={`Start focus for ${item.block.title}`}
                          className="min-h-[44px] min-w-[44px] rounded-xl text-[var(--text-muted)] hover:text-[var(--accent-amber)] flex items-center justify-center transition-all"
                          title="Start focus"
                        >
                          <Play className="w-4 h-4" />
                        </button>
                      )}

                      <button
                        type="button"
                        onClick={() => openEditModal(item.block)}
                        aria-label={`Edit block ${item.block.title}`}
                        className="min-h-[44px] min-w-[44px] rounded-xl text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center transition-all"
                        title="Edit block"
                      >
                        <Edit3 className="w-4 h-4" />
                      </button>

                      <button
                        type="button"
                        onClick={() => handleDeleteBlock(item.block.id)}
                        aria-label={`Delete block ${item.block.title}`}
                        className="min-h-[44px] min-w-[44px] rounded-xl text-[var(--text-muted)] hover:text-rose-500 flex items-center justify-center transition-all"
                        title="Delete block"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                </React.Fragment>
              );
            })}
          </div>
        )}
      </div>

      {/* 5. ADD / EDIT BLOCK MODAL (Bottom sheet on phones, centered dialog on desktop) */}
      {isAddModalOpen && (
        <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-0 sm:p-4 bg-black/70 backdrop-blur-xs animate-fade-in">
          <div className="relative w-full max-w-md bg-[var(--surface-card)] border border-[var(--border-subtle)] rounded-t-3xl sm:rounded-3xl p-5 shadow-2xl flex flex-col gap-4 max-h-[90vh] overflow-y-auto animate-scale-up">
            <div className="w-10 h-1 bg-[var(--border-subtle)] rounded-full mx-auto sm:hidden shrink-0" />
            <div className="flex items-center justify-between pb-2 border-b border-[var(--border-subtle)]">
              <div className="flex items-center gap-2">
                <span className="text-lg">⏱️</span>
                <div>
                  <h3 className="text-sm font-black text-[var(--text-primary)]">
                    {editingBlock ? 'Edit Time Block' : 'Schedule Time Block'}
                  </h3>
                  <p className="text-[11px] text-[var(--text-muted)]">Set title, start time &amp; duration</p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => {
                  setEditingBlock(null);
                  setIsAddModalOpen(false);
                }}
                aria-label="Close dialog"
                className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-full bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--text-primary)]"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleCreateOrSaveBlock} className="flex flex-col gap-3.5">
              {/* Field 1: Title */}
              <div>
                <label className="text-xs font-bold text-[var(--text-secondary)] block mb-1">
                  Block Title *
                </label>
                <input
                  type="text"
                  required
                  autoFocus
                  value={newTitle}
                  onChange={e => setNewTitle(e.target.value)}
                  placeholder="e.g. Deep work on core feature, Read chapter 4"
                  className="w-full min-h-[44px] px-3 py-2.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-sm sm:text-xs text-[var(--text-primary)] focus:outline-hidden focus:border-[var(--accent-amber)]"
                />
              </div>

              {/* Field 2: Start Time */}
              <div className="grid grid-cols-2 gap-2">
                <div>
                  <label className="text-xs font-bold text-[var(--text-secondary)] block mb-1">
                    Start Time
                  </label>
                  <input
                    type="time"
                    value={newStartTime}
                    onChange={e => setNewStartTime(e.target.value)}
                    className="w-full min-h-[44px] px-3 py-2.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-sm sm:text-xs text-[var(--text-primary)] font-mono"
                  />
                </div>

                <div>
                  <label className="text-xs font-bold text-[var(--text-secondary)] block mb-1">
                    Calculated End
                  </label>
                  <div className="min-h-[44px] flex items-center px-3 py-2.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-mono text-[var(--text-muted)]">
                    {calculateEndTime(newStartTime, newDuration)}
                  </div>
                </div>
              </div>

              {/* Field 3: Duration Presets */}
              <div>
                <label className="text-xs font-bold text-[var(--text-secondary)] block mb-1.5">
                  Duration (Minutes)
                </label>
                <div className="grid grid-cols-3 sm:grid-cols-6 gap-1.5">
                  {DURATION_PRESETS.map(mins => (
                    <button
                      key={mins}
                      type="button"
                      onClick={() => {
                        setNewDuration(mins);
                        setIsCustomDuration(false);
                      }}
                      className={`min-h-[44px] px-2 py-1.5 rounded-xl text-xs font-bold font-mono transition-all flex items-center justify-center ${
                        newDuration === mins && !isCustomDuration
                          ? 'bg-[var(--accent-amber)] text-white shadow-xs'
                          : 'bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                      }`}
                    >
                      {mins}m
                    </button>
                  ))}
                  <button
                    type="button"
                    onClick={() => setIsCustomDuration(true)}
                    className={`min-h-[44px] px-2 py-1.5 rounded-xl text-xs font-bold transition-all flex items-center justify-center ${
                      isCustomDuration
                        ? 'bg-[var(--accent-amber)] text-white shadow-xs'
                        : 'bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-secondary)]'
                    }`}
                  >
                    Custom
                  </button>
                </div>

                {isCustomDuration && (
                  <input
                    type="number"
                    min="5"
                    max="480"
                    step="5"
                    value={newDuration}
                    onChange={e => setNewDuration(parseInt(e.target.value) || 25)}
                    className="w-full min-h-[44px] mt-2 px-3 py-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] font-mono"
                    placeholder="Duration in minutes"
                  />
                )}
              </div>

              {/* Optional Links & Advanced Fields Toggle */}
              <div>
                <button
                  type="button"
                  onClick={() => setShowAdvancedFields(prev => !prev)}
                  className="min-h-[44px] text-xs text-[var(--accent-amber)] hover:underline font-bold flex items-center gap-1"
                >
                  <span>{showAdvancedFields ? 'Hide extra fields' : '+ Link system, cue, energy & notes'}</span>
                </button>

                {showAdvancedFields && (
                  <div className="flex flex-col gap-3 mt-1 p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
                    <div>
                      <label className="text-[11px] font-bold text-[var(--text-muted)] block mb-1">
                        Energy Level
                      </label>
                      <div className="grid grid-cols-3 gap-1.5">
                        {(['low', 'medium', 'high'] as const).map(lvl => (
                          <button
                            key={lvl}
                            type="button"
                            onClick={() => setNewEnergy(lvl)}
                            className={`min-h-[44px] py-2 rounded-xl text-xs font-bold capitalize transition-all ${
                              newEnergy === lvl
                                ? 'bg-[var(--accent-amber)] text-white'
                                : 'bg-[var(--surface-card)] text-[var(--text-secondary)] border border-[var(--border-subtle)]'
                            }`}
                          >
                            {lvl}
                          </button>
                        ))}
                      </div>
                    </div>

                    {activeSystems.length > 0 && (
                      <div>
                        <label
                          htmlFor="tb-link-system"
                          className="text-[11px] font-bold text-[var(--text-muted)] block mb-1"
                        >
                          Link Life System (optional)
                        </label>
                        <select
                          id="tb-link-system"
                          value={newLinkedSystemId}
                          onChange={e => setNewLinkedSystemId(e.target.value)}
                          className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)]"
                        >
                          <option value="">None</option>
                          {activeSystems.map(sys => (
                            <option key={sys.id} value={sys.id}>
                              {sys.name}
                            </option>
                          ))}
                        </select>
                      </div>
                    )}

                    {!newLinkedSystemId && practiceOptions.length > 0 && (
                      <div>
                        <label
                          htmlFor="tb-link-practice"
                          className="text-[11px] font-bold text-[var(--text-muted)] block mb-1"
                        >
                          Link Practice (optional)
                        </label>
                        <select
                          id="tb-link-practice"
                          value={newLinkedEntityId}
                          onChange={e => setNewLinkedEntityId(e.target.value)}
                          className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)]"
                        >
                          <option value="">None</option>
                          {practiceOptions.map(node => (
                            <option key={node.id} value={node.id}>
                              {node.n}
                            </option>
                          ))}
                        </select>
                      </div>
                    )}

                    {readOnlyReminderOptions.length > 0 && (
                      <div>
                        <label
                          htmlFor="tb-link-reminder"
                          className="text-[11px] font-bold text-[var(--text-muted)] block mb-1"
                        >
                          Reference Existing Cue (read-only)
                        </label>
                        <select
                          id="tb-link-reminder"
                          value={newLinkedReminderId}
                          onChange={e => setNewLinkedReminderId(e.target.value)}
                          className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)]"
                        >
                          <option value="">None</option>
                          {readOnlyReminderOptions.map(rem => (
                            <option key={rem.id} value={rem.id}>
                              {rem.label}
                            </option>
                          ))}
                        </select>
                      </div>
                    )}

                    <div>
                      <label className="text-[11px] font-bold text-[var(--text-muted)] block mb-1">
                        Notes / Context
                      </label>
                      <input
                        type="text"
                        value={newNotes}
                        onChange={e => setNewNotes(e.target.value)}
                        placeholder="Context or prep needed"
                        className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)]"
                      />
                    </div>
                  </div>
                )}
              </div>

              {/* Form Actions */}
              <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--border-subtle)]">
                <button
                  type="button"
                  onClick={() => {
                    setEditingBlock(null);
                    setIsAddModalOpen(false);
                  }}
                  className="min-h-[44px] px-4 py-2 rounded-xl text-xs font-bold text-[var(--text-muted)] hover:text-[var(--text-primary)]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] px-5 py-2 rounded-xl bg-[var(--accent-amber)] hover:bg-[var(--accent-amber-hover)] text-white text-xs font-black shadow-md active:scale-95 transition-all"
                >
                  {editingBlock ? 'Update Block' : 'Save Block'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
