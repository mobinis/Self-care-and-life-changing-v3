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
  Calendar,
  X,
  Edit3,
  Trash2,
  ArrowRight,
  Coffee,
  Bell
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
import { computeCircadianWindows, evaluateCircadianStatus } from '../../utils/circadianSleep';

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

  const circadianBanner = useMemo(() => {
    if (!isToday) return null;
    const bed = appState.circadianConfig?.bedTimeStr || '23:00';
    const wake = appState.circadianConfig?.wakeTimeStr || '07:00';
    const status = evaluateCircadianStatus(DateUtils.nowTimeStr(), bed, wake);
    const windows = computeCircadianWindows(bed, wake);
    return { status, windows };
  }, [isToday, appState.circadianConfig]);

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
      showToast(`Started: "${block.title}"`);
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
    <div className="flex flex-col gap-4 w-full max-w-3xl mx-auto pb-12">
      {/* 1. Header Bar: Date Navigation & Quick Actions */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
        {/* Date Selector */}
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={handlePrevDay}
            aria-label="Previous day"
            className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)] flex items-center justify-center transition-colors"
          >
            <ChevronLeft className="w-5 h-5" />
          </button>

          <div className="flex flex-col px-1">
            <div className="flex items-center gap-2">
              <span className="text-base sm:text-lg font-semibold text-[var(--text)] tracking-tight">
                {dateHeading}
              </span>
              {isToday && (
                <span className="px-2 py-0.5 rounded-full text-[10px] font-semibold uppercase tracking-wider bg-[var(--ember-soft)] text-[var(--ember-text)] border border-[var(--ember)]/30">
                  Today
                </span>
              )}
            </div>
            <div className="text-xs text-[var(--text-2)] flex items-center gap-2 font-medium tabular-nums">
              <span>{agendaVm.completedCount} of {agendaVm.totalCount} completed</span>
              <span>•</span>
              <span>{agendaVm.plannedMinutes} min planned</span>
            </div>
          </div>

          <button
            type="button"
            onClick={handleNextDay}
            aria-label="Next day"
            className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)] flex items-center justify-center transition-colors"
          >
            <ChevronRight className="w-5 h-5" />
          </button>

          {!isToday && (
            <button
              type="button"
              onClick={handleGoToday}
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] transition-colors ml-1"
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
              className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1.5 transition-colors"
              title="Open visual 24h timeline grid"
            >
              <Calendar className="w-4 h-4 text-[var(--ember-text)]" />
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
            className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 text-xs font-semibold flex items-center gap-1.5 transition-opacity"
          >
            <Plus className="w-4 h-4 stroke-[2.5]" />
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
            className={`min-h-[48px] py-1.5 rounded-lg border flex flex-col items-center justify-center gap-0.5 transition-colors ${
              day.isSelected
                ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                : day.isToday
                ? 'bg-[var(--ember-soft)] border-[var(--ember)]/40 text-[var(--ember-text)]'
                : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
            }`}
          >
            <span className="text-[10px] font-semibold uppercase opacity-80 leading-none">
              {day.weekdayShort}
            </span>
            <span className="text-xs font-bold tabular-nums leading-none mt-0.5">
              {day.dayNum}
            </span>
          </button>
        ))}
      </div>

      {/* Compact Chronobiology Timing Strip (Today only) */}
      {circadianBanner && (
        <div className="px-3.5 py-2.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex items-center justify-between gap-2 flex-wrap text-[11px]">
          <div className="flex items-center gap-2 min-w-0">
            <span className="font-semibold text-[var(--ember-text)] shrink-0">
              {circadianBanner.status.zoneTitle}
            </span>
            <span className="text-[var(--text-2)] truncate">
              · Peak {circadianBanner.windows.peakCognitiveStart}–{circadianBanner.windows.peakCognitiveEnd}
            </span>
          </div>
          <span className="font-mono tabular-nums text-[var(--text-2)] shrink-0">
            Dip {circadianBanner.windows.postPrandialDipStart}–{circadianBanner.windows.postPrandialDipEnd} · Wind-down {circadianBanner.windows.windDownStartTime}
          </span>
        </div>
      )}

      {/* Undo Delete Banner */}
      {lastDeletedBlock && (
        <div
          role="status"
          className="px-4 py-2.5 rounded-xl bg-[var(--surface)] border border-[var(--ember)]/50 flex items-center justify-between gap-2"
        >
          <span className="text-xs font-semibold text-[var(--text)] truncate">
            Removed "{lastDeletedBlock.title}"
          </span>
          <div className="flex items-center gap-1.5 shrink-0">
            <button
              type="button"
              onClick={handleUndoDelete}
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1"
            >
              <RotateCcw className="w-3.5 h-3.5" />
              <span>Undo</span>
            </button>
            <button
              type="button"
              onClick={() => setLastDeletedBlock(null)}
              aria-label="Dismiss undo notice"
              className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] text-[var(--text-2)] flex items-center justify-center"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>
      )}

      {/* 2. HERO CARD: Current or Next Actionable Block */}
      {agendaVm.currentOrNext && (
        <div
          className={`p-4 sm:p-5 rounded-xl border transition-colors ${
            agendaVm.currentOrNext.isCurrent
              ? 'bg-[var(--ember-soft)] border-[var(--ember)]/50'
              : 'bg-[var(--surface)] border-[var(--line)]'
          }`}
        >
          <div className="flex items-center justify-between gap-2 mb-2 flex-wrap">
            <span
              className={`px-2.5 py-0.5 rounded-full text-[10px] font-semibold uppercase tracking-wider flex items-center gap-1.5 ${
                agendaVm.currentOrNext.isCurrent
                  ? 'bg-[var(--ember)] text-white'
                  : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)]'
              }`}
            >
              <Clock className="w-3 h-3" />
              <span>{agendaVm.currentOrNext.isCurrent ? 'Happening Now' : 'Up Next'}</span>
            </span>

            <span className="text-xs font-mono tabular-nums font-semibold text-[var(--ember-text)]">
              {agendaVm.currentOrNext.block.scheduledTime} – {agendaVm.currentOrNext.block.plannedEndTime || calculateEndTime(agendaVm.currentOrNext.block.scheduledTime || '09:00', agendaVm.currentOrNext.durationMinutes)}
              <span className="text-[var(--text-2)] ml-1 font-sans">({agendaVm.currentOrNext.durationMinutes} min)</span>
            </span>
          </div>

          <div className="flex items-start justify-between gap-3">
            <div className="min-w-0 flex-1">
              <h3 className="text-base sm:text-lg font-semibold text-[var(--text)] tracking-tight leading-snug">
                {agendaVm.currentOrNext.block.title}
              </h3>

              {/* Linked Label (System / Practice / Reminder) */}
              <div className="flex items-center gap-2 mt-1 flex-wrap text-xs text-[var(--text-2)]">
                {agendaVm.currentOrNext.linkedLabel && (
                  <span className="px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-semibold text-[var(--text)]">
                    {agendaVm.currentOrNext.linkedLabel}
                  </span>
                )}
                {agendaVm.currentOrNext.linkedReminderLabel && (
                  <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] border border-[var(--danger)]/30 text-[11px] font-semibold text-[var(--danger)]">
                    <Bell className="w-3 h-3" />
                    <span>{agendaVm.currentOrNext.linkedReminderLabel}</span>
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
                  className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--ok)] text-[var(--text-2)] hover:text-[var(--ok)] flex items-center justify-center transition-colors"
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
                className={`min-h-[44px] px-4 py-2.5 rounded-lg font-semibold text-xs uppercase tracking-wider flex items-center gap-1.5 transition-opacity hover:opacity-90 ${
                  agendaVm.currentOrNext.isCurrent
                    ? 'bg-[var(--ember)] text-white'
                    : 'bg-[var(--primary)] text-[var(--on-primary)]'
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
        <div className="p-4 rounded-xl bg-[var(--ember-soft)] border border-[var(--warn)]/40 flex flex-col gap-3">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <div className="flex items-center gap-2">
              <AlertTriangle className="w-4 h-4 text-[var(--warn)] shrink-0" />
              <span className="text-xs font-semibold uppercase tracking-wider text-[var(--warn)] tabular-nums">
                Recovery option available ({agendaVm.lateBlocks.length} block{agendaVm.lateBlocks.length > 1 ? 's' : ''})
              </span>
            </div>
            <span className="text-[11px] text-[var(--text-2)]">
              No pressure — adjust calmly without cascading your schedule
            </span>
          </div>

          <div className="flex flex-col gap-2">
            {(showAllLateBlocks ? agendaVm.lateBlocks : agendaVm.lateBlocks.slice(0, 2)).map(lateItem => {
              const isOpen = activeDecisionBlockId === lateItem.block.id;
              return (
                <div
                  key={lateItem.block.id}
                  className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-2"
                >
                  <div className="flex items-center justify-between gap-2">
                    <div className="min-w-0">
                      <span className="text-xs font-semibold text-[var(--text)] block truncate">
                        {lateItem.block.title}
                      </span>
                      <span className="text-[11px] text-[var(--text-2)] font-mono tabular-nums">
                        Scheduled {lateItem.block.scheduledTime} ({lateItem.durationMinutes}m)
                      </span>
                    </div>

                    <button
                      type="button"
                      onClick={() => setActiveDecisionBlockId(isOpen ? null : lateItem.block.id)}
                      className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--text)] hover:border-[var(--line-strong)] transition-colors shrink-0"
                    >
                      {isOpen ? 'Close' : 'Choose option'}
                    </button>
                  </div>

                  {/* Decision Surface */}
                  {isOpen && (
                    <div className="grid grid-cols-2 sm:grid-cols-5 gap-1.5 pt-2 border-t border-[var(--line)]">
                      <button
                        type="button"
                        onClick={() => handleMissedDecision(lateItem.block.id, 'later')}
                        className="min-h-[44px] p-2 rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[11px] font-semibold text-[var(--text)] flex flex-col items-center justify-center text-center transition-colors"
                      >
                        <Clock className="w-3.5 h-3.5 text-[var(--warn)] mb-0.5" />
                        <span>Later today</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => handleMissedDecision(lateItem.block.id, 'tomorrow')}
                        className="min-h-[44px] p-2 rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[11px] font-semibold text-[var(--text)] flex flex-col items-center justify-center text-center transition-colors"
                      >
                        <Calendar className="w-3.5 h-3.5 text-[var(--cat-mind)] mb-0.5" />
                        <span>Tomorrow</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => handleMissedDecision(lateItem.block.id, 'recover')}
                        className="min-h-[44px] p-2 rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[11px] font-semibold text-[var(--text)] flex flex-col items-center justify-center text-center transition-colors"
                      >
                        <RotateCcw className="w-3.5 h-3.5 text-[var(--ok)] mb-0.5" />
                        <span>15m Recovery</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => handleMissedDecision(lateItem.block.id, 'skip')}
                        className="min-h-[44px] p-2 rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[11px] font-semibold text-[var(--text-2)] flex flex-col items-center justify-center text-center transition-colors"
                      >
                        <X className="w-3.5 h-3.5 text-[var(--text-2)] mb-0.5" />
                        <span>Skip block</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => handleMissedDecision(lateItem.block.id, 'pause')}
                        className="min-h-[44px] p-2 rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[11px] font-semibold text-[var(--danger)] flex flex-col items-center justify-center text-center transition-colors"
                      >
                        <Pause className="w-3.5 h-3.5 text-[var(--danger)] mb-0.5" />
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
                className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--warn)]/40 text-xs font-semibold text-[var(--warn)] self-start"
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
          <span className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
            Chronological Agenda
          </span>
          <span className="text-[11px] text-[var(--text-2)] tabular-nums">
            {agendaVm.items.length} block{agendaVm.items.length === 1 ? '' : 's'} scheduled
          </span>
        </div>

        {agendaVm.items.length === 0 ? (
          <div className="p-8 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-center flex flex-col items-center justify-center gap-3">
            <div className="w-12 h-12 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--ember-text)]">
              <Clock className="w-6 h-6" />
            </div>
            <div>
              <h4 className="text-sm font-semibold text-[var(--text)]">No blocks scheduled for {dateHeading}</h4>
              <p className="text-xs text-[var(--text-2)] max-w-sm mt-0.5">
                Add 1 or 2 high-priority blocks to build momentum without overfilling your day.
              </p>
            </div>
            <button
              type="button"
              onClick={() => openCreateModal()}
              className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5 mt-1"
            >
              <Plus className="w-4 h-4 stroke-[2.5]" />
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
                    <div className="flex items-center justify-between px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] text-[11px] text-[var(--text-2)]">
                      <div className="flex items-center gap-2 min-w-0">
                        <Coffee className="w-3.5 h-3.5 text-[var(--ok)] shrink-0" />
                        <span className="font-medium truncate tabular-nums">
                          {bufferMinutes} min open buffer ({prevItem.block.plannedEndTime || '–'} – {item.block.scheduledTime})
                        </span>
                      </div>
                      <button
                        type="button"
                        onClick={() => {
                          soundManager.playChime('click');
                          openCreateModal(prevItem.block.plannedEndTime || '12:00', Math.min(25, bufferMinutes));
                        }}
                        className="min-h-[44px] px-2 text-xs font-semibold text-[var(--ember-text)] hover:underline flex items-center gap-0.5 shrink-0"
                      >
                        <Plus className="w-3.5 h-3.5" />
                        <span>Add in buffer</span>
                      </button>
                    </div>
                  )}

                  {/* Block Row */}
                  <div
                    className={`p-3.5 rounded-xl border transition-colors flex items-center justify-between gap-3 ${
                      isDone
                        ? 'bg-[var(--surface-sunken)] border-[var(--line)] opacity-75'
                        : isInProgress
                        ? 'bg-[var(--surface)] border-[var(--ember)]'
                        : isPaused
                        ? 'bg-[var(--surface-sunken)] border-[var(--danger)]/40'
                        : 'bg-[var(--surface)] border-[var(--line)] hover:border-[var(--line-strong)]'
                    }`}
                  >
                    {/* Time Badge + Checkbox + Title */}
                    <div className="flex items-center gap-3 min-w-0 flex-1">
                      {/* Checkbox (>=44px phone tap target) */}
                      <button
                        type="button"
                        onClick={() => handleToggleComplete(item.block)}
                        aria-label={`Toggle completion for ${item.block.title}`}
                        className={`min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg border flex items-center justify-center shrink-0 transition-colors ${
                          isDone
                            ? 'bg-[var(--ok)] border-[var(--ok)] text-white'
                            : 'bg-[var(--surface-sunken)] border-[var(--line)] text-transparent hover:border-[var(--ok)]'
                        }`}
                      >
                        <Check className="w-4 h-4 stroke-[3]" />
                      </button>

                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2 flex-wrap">
                          <span
                            className={`text-xs font-mono tabular-nums font-bold shrink-0 ${
                              isDone ? 'text-[var(--text-2)]' : 'text-[var(--ember-text)]'
                            }`}
                          >
                            {item.block.scheduledTime}
                          </span>

                          <span
                            className={`text-xs font-semibold truncate leading-tight ${
                              isDone ? 'line-through text-[var(--text-2)]' : 'text-[var(--text)]'
                            }`}
                          >
                            {item.block.title}
                          </span>

                          {/* Status Badge */}
                          {isInProgress && (
                            <span className="px-1.5 py-0.5 rounded text-[9px] font-semibold uppercase bg-[var(--ember)] text-white">
                              Active
                            </span>
                          )}
                          {isPaused && (
                            <span className="px-1.5 py-0.5 rounded text-[9px] font-semibold bg-[var(--surface-sunken)] text-[var(--danger)] border border-[var(--danger)]/30">
                              Paused
                            </span>
                          )}
                          {isSkipped && (
                            <span className="px-1.5 py-0.5 rounded text-[9px] font-semibold bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)]">
                              Skipped
                            </span>
                          )}
                        </div>

                        {/* Metadata row: Duration + Linked entities */}
                        <div className="flex items-center gap-2 mt-0.5 text-[10px] text-[var(--text-2)] flex-wrap tabular-nums">
                          <span>{item.durationMinutes} min</span>
                          {item.linkedLabel && (
                            <>
                              <span>•</span>
                              <span className="text-[var(--text)] font-medium truncate max-w-[150px]">
                                {item.linkedLabel}
                              </span>
                            </>
                          )}
                          {item.linkedReminderLabel && (
                            <>
                              <span>•</span>
                              <span className="text-[var(--danger)] font-medium inline-flex items-center gap-0.5">
                                <Bell className="w-2.5 h-2.5" /> Alert
                              </span>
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
                          className="min-h-[44px] min-w-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--ember-text)] flex items-center justify-center transition-colors"
                          title="Start focus"
                        >
                          <Play className="w-4 h-4" />
                        </button>
                      )}

                      <button
                        type="button"
                        onClick={() => openEditModal(item.block)}
                        aria-label={`Edit block ${item.block.title}`}
                        className="min-h-[44px] min-w-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors"
                        title="Edit block"
                      >
                        <Edit3 className="w-4 h-4" />
                      </button>

                      <button
                        type="button"
                        onClick={() => handleDeleteBlock(item.block.id)}
                        aria-label={`Delete block ${item.block.title}`}
                        className="min-h-[44px] min-w-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--danger)] flex items-center justify-center transition-colors"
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
        <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-0 sm:p-4 bg-black/55">
          <div className="relative w-full max-w-md bg-[var(--surface)] border border-[var(--line-strong)] rounded-t-2xl sm:rounded-xl p-5 flex flex-col gap-4 max-h-[90vh] overflow-y-auto">
            <div className="w-10 h-1 bg-[var(--line-strong)] rounded-full mx-auto sm:hidden shrink-0" />
            <div className="flex items-center justify-between pb-2 border-b border-[var(--line)]">
              <div className="flex items-center gap-2">
                <div className="w-8 h-8 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] flex items-center justify-center">
                  <Clock className="w-4 h-4" />
                </div>
                <div>
                  <h3 className="text-sm font-semibold text-[var(--text)]">
                    {editingBlock ? 'Edit Time Block' : 'Schedule Time Block'}
                  </h3>
                  <p className="text-[11px] text-[var(--text-2)]">Set title, start time &amp; duration</p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => {
                  setEditingBlock(null);
                  setIsAddModalOpen(false);
                }}
                aria-label="Close dialog"
                className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text-2)] hover:text-[var(--text)]"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleCreateOrSaveBlock} className="flex flex-col gap-3.5">
              {/* Field 1: Title */}
              <div>
                <label className="text-xs font-semibold text-[var(--text-2)] block mb-1">
                  Block Title *
                </label>
                <input
                  type="text"
                  required
                  autoFocus
                  value={newTitle}
                  onChange={e => setNewTitle(e.target.value)}
                  placeholder="e.g. Deep work on core feature, Read chapter 4"
                  className="w-full min-h-[44px] px-3 py-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-sm sm:text-xs text-[var(--text)] focus:outline-hidden focus:border-[var(--ember)]"
                />
              </div>

              {/* Field 2: Start Time */}
              <div className="grid grid-cols-2 gap-2">
                <div>
                  <label className="text-xs font-semibold text-[var(--text-2)] block mb-1">
                    Start Time
                  </label>
                  <input
                    type="time"
                    value={newStartTime}
                    onChange={e => setNewStartTime(e.target.value)}
                    className="w-full min-h-[44px] px-3 py-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-sm sm:text-xs text-[var(--text)] font-mono tabular-nums"
                  />
                </div>

                <div>
                  <label className="text-xs font-semibold text-[var(--text-2)] block mb-1">
                    Calculated End
                  </label>
                  <div className="min-h-[44px] flex items-center px-3 py-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono tabular-nums text-[var(--text-2)]">
                    {calculateEndTime(newStartTime, newDuration)}
                  </div>
                </div>
              </div>

              {/* Field 3: Duration Presets */}
              <div>
                <label className="text-xs font-semibold text-[var(--text-2)] block mb-1.5">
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
                      className={`min-h-[44px] px-2 py-1.5 rounded-lg text-xs font-semibold font-mono tabular-nums transition-colors flex items-center justify-center ${
                        newDuration === mins && !isCustomDuration
                          ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                          : 'bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                      }`}
                    >
                      {mins}m
                    </button>
                  ))}
                  <button
                    type="button"
                    onClick={() => setIsCustomDuration(true)}
                    className={`min-h-[44px] px-2 py-1.5 rounded-lg text-xs font-semibold transition-colors flex items-center justify-center ${
                      isCustomDuration
                        ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                        : 'bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)]'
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
                    className="w-full min-h-[44px] mt-2 px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] font-mono tabular-nums"
                    placeholder="Duration in minutes"
                  />
                )}
              </div>

              {/* Optional Links & Advanced Fields Toggle */}
              <div>
                <button
                  type="button"
                  onClick={() => setShowAdvancedFields(prev => !prev)}
                  className="min-h-[44px] text-xs text-[var(--ember-text)] hover:underline font-semibold flex items-center gap-1"
                >
                  <span>{showAdvancedFields ? 'Hide extra fields' : '+ Link system, cue, energy & notes'}</span>
                </button>

                {showAdvancedFields && (
                  <div className="flex flex-col gap-3 mt-1 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
                    <div>
                      <label className="text-[11px] font-semibold text-[var(--text-2)] block mb-1">
                        Energy Level
                      </label>
                      <div className="grid grid-cols-3 gap-1.5">
                        {(['low', 'medium', 'high'] as const).map(lvl => (
                          <button
                            key={lvl}
                            type="button"
                            onClick={() => setNewEnergy(lvl)}
                            className={`min-h-[44px] py-2 rounded-lg text-xs font-semibold capitalize transition-colors ${
                              newEnergy === lvl
                                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                                : 'bg-[var(--surface)] text-[var(--text-2)] border border-[var(--line)]'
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
                          className="text-[11px] font-semibold text-[var(--text-2)] block mb-1"
                        >
                          Link Life System (optional)
                        </label>
                        <select
                          id="tb-link-system"
                          value={newLinkedSystemId}
                          onChange={e => setNewLinkedSystemId(e.target.value)}
                          className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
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
                          className="text-[11px] font-semibold text-[var(--text-2)] block mb-1"
                        >
                          Link Practice (optional)
                        </label>
                        <select
                          id="tb-link-practice"
                          value={newLinkedEntityId}
                          onChange={e => setNewLinkedEntityId(e.target.value)}
                          className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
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
                          className="text-[11px] font-semibold text-[var(--text-2)] block mb-1"
                        >
                          Reference Existing Cue (read-only)
                        </label>
                        <select
                          id="tb-link-reminder"
                          value={newLinkedReminderId}
                          onChange={e => setNewLinkedReminderId(e.target.value)}
                          className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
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
                      <label className="text-[11px] font-semibold text-[var(--text-2)] block mb-1">
                        Notes / Context
                      </label>
                      <input
                        type="text"
                        value={newNotes}
                        onChange={e => setNewNotes(e.target.value)}
                        placeholder="Context or prep needed"
                        className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                      />
                    </div>
                  </div>
                )}
              </div>

              {/* Form Actions */}
              <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
                <button
                  type="button"
                  onClick={() => {
                    setEditingBlock(null);
                    setIsAddModalOpen(false);
                  }}
                  className="min-h-[44px] px-4 py-2 rounded-lg text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] px-5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 text-xs font-semibold transition-opacity"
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
