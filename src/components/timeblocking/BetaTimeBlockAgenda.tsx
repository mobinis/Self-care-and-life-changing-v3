import React, { useState, useMemo, useEffect } from 'react';
import type { TimeBlockTask, CategoryTag, TimeBlockingSettings } from '../../types';
import { useApp } from '../../context/AppContext';
import {
  Clock,
  Plus,
  Check,
  RotateCcw,
  Play,
  Pause,
  ChevronLeft,
  ChevronRight,
  ChevronDown,
  ChevronUp,
  Calendar,
  X,
  Edit3,
  Trash2,
  ArrowRight,
  Coffee,
  Bell,
  SkipForward,
  Inbox,
  BatteryLow,
  Timer,
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import {
  buildTimeBlockAgendaViewModel,
  applyMissedBlockDecision,
  type MissedBlockDecision,
  type BetaBlockStatus,
} from '../../utils/betaViewModels';
import { calculateEndTime } from '../../utils/timeBlockingEngine';
import { computeCircadianWindows, evaluateCircadianStatus } from '../../utils/circadianSleep';
import { computeSnapshot } from '../../utils/timeBlockTimerEngine';
import {
  buildHierarchicalDayTimeline,
  createTimeBlockTask,
  startTimeBlock,
  pauseTimeBlock,
  resumeTimeBlock,
  completeOrReopenTimeBlock,
  skipTimeBlock,
  rescheduleTimeBlock,
  createRecoveryAdaptationBlock,
  pauseOrRetirePlanBlock,
  formatBufferMeaningLabel,
  resolveEffectiveBlockDuration,
  resolveEffectiveBlockTitle,
  type CanonicalBlockState,
  type RescheduleTarget,
} from '../../utils/timeBlockLifecycle';
import { TimeBlockEditSheet } from './TimeBlockEditSheet';

interface BetaTimeBlockAgendaProps {
  selectedDate: string;
  onDateChange: (date: string) => void;
  tasks: TimeBlockTask[];
  categories: CategoryTag[];
  settings?: TimeBlockingSettings;
  onUpdateTasks: (updatedTasks: TimeBlockTask[]) => void;
  onOpenFocusSession?: (task: TimeBlockTask) => void;
  onOpenCheckIn?: (task: TimeBlockTask) => void;
  onOpenTimelineView?: () => void;
  onOpenPastLogForBlock?: (block: TimeBlockTask) => void;
  lowEnergyMode?: boolean;
  onToggleLowEnergy?: () => void;
}

const QUICK_DURATIONS = [15, 25, 45];

export const BetaTimeBlockAgenda: React.FC<BetaTimeBlockAgendaProps> = ({
  selectedDate,
  onDateChange,
  tasks,
  categories,
  settings,
  onUpdateTasks,
  onOpenFocusSession,
  onOpenPastLogForBlock,
  lowEnergyMode: lowEnergyProp,
  onToggleLowEnergy,
}) => {
  const {
    state: appState,
    mvdModeEnabled,
    toggleLowEnergy,
    showToast,
    awardXp,
    awardCoins,
    activeTimeBlockTimer,
    startPersistedTimer,
    pausePersistedTimer,
    resumePersistedTimer,
    finishPersistedTimer,
    dismissTimerRecoveredNotice,
  } = useApp();

  const isLowEnergy =
    typeof lowEnergyProp === 'boolean'
      ? lowEnergyProp
      : Boolean(mvdModeEnabled || appState.lowEnergyMode);

  const handleToggleLowEnergyMode = () => {
    soundManager.playChime('click');
    if (onToggleLowEnergy) {
      onToggleLowEnergy();
    } else {
      toggleLowEnergy();
    }
    showToast(
      isLowEnergy
        ? 'Standard day view restored'
        : 'Low-energy mode active — showing only essential blocks'
    );
  };

  // Live minute tracker for accurate Now / Up Next / Missed state transitions
  const [nowMinutes, setNowMinutes] = useState<number>(() => {
    const d = new Date();
    return d.getHours() * 60 + d.getMinutes();
  });

  useEffect(() => {
    const id = setInterval(() => {
      const d = new Date();
      setNowMinutes(d.getHours() * 60 + d.getMinutes());
    }, 30000);
    return () => clearInterval(id);
  }, []);

  // Minimal-friction inline quick-add state
  const [quickTitle, setQuickTitle] = useState('');
  const [quickDuration, setQuickDuration] = useState<number>(25);
  const [quickPlacement, setQuickPlacement] = useState<'next_free' | 'now' | 'unscheduled'>('next_free');

  // Unified Bottom-Sheet Create / Edit modal state
  const [isSheetOpen, setIsSheetOpen] = useState(false);
  const [editingBlock, setEditingBlock] = useState<TimeBlockTask | null>(null);
  const [sheetPresetStartTime, setSheetPresetStartTime] = useState('09:00');
  const [sheetPresetDuration, setSheetPresetDuration] = useState(25);
  const [sheetPresetUnscheduled, setSheetPresetUnscheduled] = useState(false);

  // Disclosure & Undo states
  const [showAllRecovery, setShowAllRecovery] = useState(false);
  const [showLowEnergyExtras, setShowLowEnergyExtras] = useState(false);
  const [showArchiveSection, setShowArchiveSection] = useState(false);
  const [lastDeletedBlock, setLastDeletedBlock] = useState<TimeBlockTask | null>(null);

  const todayStr = DateUtils.todayStr();
  const isToday = selectedDate === todayStr;

  // Keep existing view model selector synced with live tasks prop for metadata lookups
  const agendaVm = useMemo(() => {
    return buildTimeBlockAgendaViewModel(
      { ...appState, timeBlocks: tasks },
      selectedDate,
      nowMinutes
    );
  }, [appState, tasks, selectedDate, nowMinutes]);

  const linkedMetaById = useMemo(() => {
    const map = new Map<string, { linkedLabel?: string; linkedReminderLabel?: string }>();
    for (const item of agendaVm.items) {
      map.set(item.block.id, {
        linkedLabel: item.linkedLabel,
        linkedReminderLabel: item.linkedReminderLabel,
      });
    }
    return map;
  }, [agendaVm.items]);

  // 1-second live tick when persisted timer is active
  const [timerNowMs, setTimerNowMs] = useState<number>(() => Date.now());
  useEffect(() => {
    if (!activeTimeBlockTimer) return;
    setTimerNowMs(Date.now());
    const id = setInterval(() => {
      setTimerNowMs(Date.now());
    }, 1000);
    return () => clearInterval(id);
  }, [activeTimeBlockTimer]);

  const activeTimerSnapshot = useMemo(
    () => (activeTimeBlockTimer ? computeSnapshot(activeTimeBlockTimer, timerNowMs) : null),
    [activeTimeBlockTimer, timerNowMs]
  );

  // Hierarchical 6-state day timeline model
  const dayModel = useMemo(() => {
    return buildHierarchicalDayTimeline(tasks, {
      selectedDate,
      todayStr,
      nowMinutes,
      lowEnergyMode: isLowEnergy,
      settings: settings || appState.userSettings?.timeBlockingSettings,
    });
  }, [tasks, selectedDate, todayStr, nowMinutes, isLowEnergy, settings, appState.userSettings?.timeBlockingSettings]);

  const circadianBanner = useMemo(() => {
    if (!isToday || isLowEnergy) return null;
    const bed = appState.circadianConfig?.bedTimeStr || '23:00';
    const wake = appState.circadianConfig?.wakeTimeStr || '07:00';
    const status = evaluateCircadianStatus(DateUtils.nowTimeStr(), bed, wake);
    const windows = computeCircadianWindows(bed, wake);
    return { status, windows };
  }, [isToday, isLowEnergy, appState.circadianConfig]);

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

  const dateHeading = useMemo(() => {
    try {
      const parts = selectedDate.split('-');
      if (parts.length === 3) {
        const d = new Date(parseInt(parts[0], 10), parseInt(parts[1], 10) - 1, parseInt(parts[2], 10));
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

  // Day navigation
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

  // Lifecycle action handlers
  const handleToggleComplete = (block: TimeBlockTask) => {
    soundManager.playChime('success');
    const { tasks: nextTasks, becameCompleted } = completeOrReopenTimeBlock(tasks, block.id);
    onUpdateTasks(nextTasks);
    if (becameCompleted) {
      awardXp(15, `Completed time block: ${block.title}`);
      awardCoins(2);
      showToast(`Completed "${block.title}" (+15 XP)`);
    } else {
      showToast(`Reopened "${block.title}"`);
    }
  };

  const handleStartBlock = (block: TimeBlockTask, openFocus = false) => {
    soundManager.playChime('click');
    const updated = startTimeBlock(tasks, block.id, {
      nowTimeStr: DateUtils.nowTimeStr(),
      todayStr,
    });
    onUpdateTasks(updated);
    const updatedTarget = updated.find(t => t.id === block.id) || block;
    if (openFocus && onOpenFocusSession) {
      onOpenFocusSession(updatedTarget);
    } else {
      showToast(`Active: "${block.title}"`);
    }
  };

  const handlePauseBlock = (block: TimeBlockTask) => {
    soundManager.playChime('click');
    const updated = pauseTimeBlock(tasks, block.id, 'Paused calmly');
    onUpdateTasks(updated);
    showToast(`Paused "${block.title}"`);
  };

  const handleResumeBlock = (block: TimeBlockTask) => {
    soundManager.playChime('click');
    const updated = resumeTimeBlock(tasks, block.id, {
      nowTimeStr: DateUtils.nowTimeStr(),
      todayStr,
    });
    onUpdateTasks(updated);
    showToast(`Resumed "${block.title}"`);
  };

  const handleSkipBlock = (block: TimeBlockTask) => {
    soundManager.playChime('click');
    const updated = skipTimeBlock(tasks, block.id);
    onUpdateTasks(updated);
    showToast(`Skipped "${block.title}" (history preserved)`);
  };

  const handleReschedule = (block: TimeBlockTask, target: RescheduleTarget) => {
    soundManager.playChime('click');
    const updated = rescheduleTimeBlock(tasks, block.id, {
      ...target,
      ...(target.mode === 'next_free' ? { nowMinutes, todayStr } : {}),
    });
    onUpdateTasks(updated);
    const nextItem = updated.find(t => t.id === block.id);
    if (target.mode === 'unscheduled') {
      showToast(`Moved "${block.title}" to Unscheduled Pool`);
    } else if (target.mode === 'tomorrow') {
      showToast(`Moved "${block.title}" to tomorrow`);
    } else if (target.mode === 'recover_15m') {
      showToast(`Recovery started for "${block.title}" (15m)`);
    } else {
      showToast(
        `Scheduled "${block.title}" at ${nextItem?.scheduledTime || 'next slot'}`
      );
    }
  };

  const handleMissedDecision = (blockId: string, decision: MissedBlockDecision) => {
    soundManager.playChime('click');
    const updated = applyMissedBlockDecision(tasks, blockId, decision, {
      todayStr,
      tomorrowStr: DateUtils.addDays(todayStr, 1),
      newStartTime: decision === 'recover' ? DateUtils.nowTimeStr() : undefined,
    });
    onUpdateTasks(updated);

    const labels: Record<MissedBlockDecision, string> = {
      later: 'Rescheduled for later today',
      tomorrow: 'Moved to tomorrow morning',
      recover: 'Switched to 15-minute recovery step',
      skip: 'Skipped for today (history preserved)',
      pause: 'Paused calmly without penalty',
    };
    showToast(labels[decision]);
  };

  const handleMinimumStepRecovery = (block: TimeBlockTask) => {
    soundManager.playChime('click');
    const { tasks: nextTasks, adapted } = createRecoveryAdaptationBlock(tasks, block.id, {
      useMinimumVariant: true,
      nowTimeStr: DateUtils.nowTimeStr(),
      todayStr,
    });
    onUpdateTasks(nextTasks);
    if (adapted) {
      if (!activeTimeBlockTimer) {
        startPersistedTimer({
          blockId: adapted.id,
          title: adapted.title,
          category: adapted.category,
          targetMinutes: adapted.estimatedDurationMinutes,
          variant: 'minimum',
        });
      }
      showToast(`Started smaller ${adapted.estimatedDurationMinutes}m recovery step`);
    }
  };

  const handleSwitchVariant = (
    block: TimeBlockTask,
    variant: 'minimum' | 'standard' | 'stretch'
  ) => {
    soundManager.playChime('click');
    const updated = tasks.map(t => {
      if (t.id !== block.id) return t;
      const candidate = { ...t, activeScopeVariant: variant };
      const nextDur = resolveEffectiveBlockDuration(candidate);
      return {
        ...candidate,
        estimatedDurationMinutes: nextDur,
        actualDurationMinutes: nextDur,
        plannedEndTime:
          candidate.inTimeline && !candidate.isFlexible && candidate.scheduledTime
            ? calculateEndTime(candidate.scheduledTime, nextDur)
            : candidate.plannedEndTime,
        updatedAt: new Date().toISOString(),
      };
    });
    onUpdateTasks(updated);
    showToast(`Switched "${block.title}" to ${variant} scope`);
  };

  const handleRetireBlock = (block: TimeBlockTask, action: 'pause' | 'retire') => {
    soundManager.playChime('click');
    const updated = pauseOrRetirePlanBlock(tasks, block.id, action);
    onUpdateTasks(updated);
    showToast(
      action === 'retire'
        ? `Retired "${block.title}" calmly without failure`
        : `Paused "${block.title}" in plan pool`
    );
  };

  // Minimal-friction 1-row quick create
  const handleQuickCreateSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!quickTitle.trim()) return;
    soundManager.playChime('success');

    const { tasks: nextTasks, created } = createTimeBlockTask(tasks, {
      title: quickTitle.trim(),
      date: selectedDate,
      durationMinutes: quickDuration,
      placement: quickPlacement,
      nowMinutes,
      todayStr,
    });
    onUpdateTasks(nextTasks);
    awardXp(5, 'Created time block');
    setQuickTitle('');

    if (!created.inTimeline) {
      showToast(`Added "${created.title}" to Unscheduled Pool`);
    } else if (quickPlacement === 'now') {
      showToast(`Started "${created.title}" now (${created.estimatedDurationMinutes}m)`);
    } else {
      showToast(`Scheduled "${created.title}" at ${created.scheduledTime} (${created.estimatedDurationMinutes}m)`);
    }
  };

  // Modal helpers
  const openCreateSheet = (presetStartTime?: string, presetDuration = 25, unscheduled = false) => {
    soundManager.playChime('click');
    setEditingBlock(null);
    if (presetStartTime) {
      setSheetPresetStartTime(presetStartTime);
    } else {
      const now = new Date();
      const h = String(now.getHours()).padStart(2, '0');
      const m = now.getMinutes() >= 30 ? '30' : '00';
      setSheetPresetStartTime(`${h}:${m}`);
    }
    setSheetPresetDuration(presetDuration);
    setSheetPresetUnscheduled(unscheduled);
    setIsSheetOpen(true);
  };

  const openEditSheet = (block: TimeBlockTask) => {
    soundManager.playChime('click');
    setEditingBlock(block);
    setIsSheetOpen(true);
  };

  const handleSaveSheet = (payload: {
    title: string;
    date: string;
    scheduledTime: string;
    inTimeline: boolean;
    durationMinutes: number;
    category: string;
    energy: 'low' | 'medium' | 'high';
    notes: string;
    linkedSystemId: string;
    linkedEntityId: string;
    linkedReminderId: string;
    isFlexible?: boolean;
    windowStart?: string;
    windowEnd?: string;
    bufferMinutes?: number;
    bufferMeaning?: 'protected' | 'flexible' | 'optional';
    isProtectedRecovery?: boolean;
    minimumTitle?: string;
    minimumDurationMinutes?: number;
    standardTitle?: string;
    standardDurationMinutes?: number;
    stretchTitle?: string;
    stretchDurationMinutes?: number;
    activeScopeVariant?: 'minimum' | 'standard' | 'stretch';
  }) => {
    soundManager.playChime('success');
    const nowIso = new Date().toISOString();
    const isFixedTimeline = payload.inTimeline && !payload.isFlexible;
    const endTime = isFixedTimeline
      ? calculateEndTime(payload.scheduledTime || '09:00', payload.durationMinutes)
      : undefined;

    if (editingBlock) {
      const updated = tasks.map(t => {
        if (t.id !== editingBlock.id) return t;
        return {
          ...t,
          title: payload.title,
          date: payload.date,
          inTimeline: payload.inTimeline,
          scheduledTime: isFixedTimeline ? payload.scheduledTime : '',
          plannedEndTime: endTime,
          isFlexible: Boolean(payload.inTimeline && payload.isFlexible),
          windowStart: payload.inTimeline && payload.isFlexible ? payload.windowStart : undefined,
          windowEnd: payload.inTimeline && payload.isFlexible ? payload.windowEnd : undefined,
          bufferMinutes: payload.bufferMinutes && payload.bufferMinutes > 0 ? payload.bufferMinutes : undefined,
          bufferMeaning: payload.bufferMinutes && payload.bufferMinutes > 0 ? payload.bufferMeaning : undefined,
          isProtectedRecovery: payload.isProtectedRecovery,
          minimumTitle: payload.minimumTitle,
          minimumDurationMinutes: payload.minimumDurationMinutes,
          standardTitle: payload.standardTitle,
          standardDurationMinutes: payload.standardDurationMinutes,
          stretchTitle: payload.stretchTitle,
          stretchDurationMinutes: payload.stretchDurationMinutes,
          activeScopeVariant: payload.activeScopeVariant,
          category: payload.category,
          energy: payload.energy,
          estimatedDurationMinutes: payload.durationMinutes,
          actualDurationMinutes: payload.durationMinutes,
          notes: payload.notes.trim() || undefined,
          linkedSystemId: payload.linkedSystemId || undefined,
          linkedEntityId:
            !payload.linkedSystemId && payload.linkedEntityId ? payload.linkedEntityId : undefined,
          linkedReminderId: payload.linkedReminderId || undefined,
          updatedAt: nowIso,
        };
      });
      onUpdateTasks(updated);
      showToast(
        payload.inTimeline
          ? payload.isFlexible
            ? `Updated flexible window "${payload.title}" (${payload.windowStart}–${payload.windowEnd})`
            : `Updated "${payload.title}" (${payload.scheduledTime}, ${payload.durationMinutes}m)`
          : `Updated "${payload.title}" (Unscheduled)`
      );
    } else {
      const newBlock: TimeBlockTask = {
        id: `tb_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`,
        title: payload.title,
        date: payload.date,
        scheduledTime: isFixedTimeline ? payload.scheduledTime : '',
        plannedEndTime: endTime,
        inTimeline: payload.inTimeline,
        isFlexible: Boolean(payload.inTimeline && payload.isFlexible),
        windowStart: payload.inTimeline && payload.isFlexible ? payload.windowStart : undefined,
        windowEnd: payload.inTimeline && payload.isFlexible ? payload.windowEnd : undefined,
        bufferMinutes: payload.bufferMinutes && payload.bufferMinutes > 0 ? payload.bufferMinutes : undefined,
        bufferMeaning: payload.bufferMinutes && payload.bufferMinutes > 0 ? payload.bufferMeaning : undefined,
        isProtectedRecovery: payload.isProtectedRecovery,
        minimumTitle: payload.minimumTitle,
        minimumDurationMinutes: payload.minimumDurationMinutes,
        standardTitle: payload.standardTitle,
        standardDurationMinutes: payload.standardDurationMinutes,
        stretchTitle: payload.stretchTitle,
        stretchDurationMinutes: payload.stretchDurationMinutes,
        activeScopeVariant: payload.activeScopeVariant,
        category: payload.category,
        energy: payload.energy,
        estimatedDurationMinutes: payload.durationMinutes,
        actualDurationMinutes: payload.durationMinutes,
        status: 'planned' as BetaBlockStatus,
        completed: false,
        completedAt: null,
        notes: payload.notes.trim() || undefined,
        linkedSystemId: payload.linkedSystemId || undefined,
        linkedEntityId:
          !payload.linkedSystemId && payload.linkedEntityId ? payload.linkedEntityId : undefined,
        linkedReminderId: payload.linkedReminderId || undefined,
        createdAt: nowIso,
        updatedAt: nowIso,
      };
      onUpdateTasks([...tasks, newBlock]);
      awardXp(5, 'Created time block');
      showToast(
        payload.inTimeline
          ? payload.isFlexible
            ? `Added flexible block "${payload.title}"`
            : `Scheduled "${payload.title}" at ${payload.scheduledTime} (${payload.durationMinutes}m)`
          : `Added "${payload.title}" to Unscheduled Pool`
      );
    }

    setEditingBlock(null);
    setIsSheetOpen(false);
  };

  const handleDeleteBlock = (blockId: string) => {
    soundManager.playChime('click');
    const deleted = tasks.find(t => t.id === blockId) || null;
    onUpdateTasks(tasks.filter(t => t.id !== blockId));
    if (deleted) {
      setLastDeletedBlock(deleted);
    }
    setEditingBlock(null);
    setIsSheetOpen(false);
    showToast('Block removed — tap Undo if needed');
  };

  const handleUndoDelete = () => {
    if (!lastDeletedBlock) return;
    soundManager.playChime('success');
    if (!tasks.some(t => t.id === lastDeletedBlock.id)) {
      onUpdateTasks([...tasks, lastDeletedBlock]);
    }
    showToast(`Restored "${lastDeletedBlock.title}"`);
    setLastDeletedBlock(null);
  };

  const handleSheetLifecycleAction = (
    block: TimeBlockTask,
    action: 'start' | 'pause' | 'resume' | 'complete' | 'skip' | 'delete'
  ) => {
    if (action === 'delete') {
      handleDeleteBlock(block.id);
      return;
    }
    if (action === 'start') {
      handleStartBlock(block, false);
    } else if (action === 'pause') {
      handlePauseBlock(block);
    } else if (action === 'resume') {
      handleResumeBlock(block);
    } else if (action === 'complete') {
      handleToggleComplete(block);
    } else if (action === 'skip') {
      handleSkipBlock(block);
    }
    setEditingBlock(null);
    setIsSheetOpen(false);
  };

  // Helper for semantic Ink & Ember state badge styling (text + icon + surface, never hue-only)
  const renderStateBadge = (state: CanonicalBlockState, isPaused: boolean, isNext: boolean) => {
    if (state === 'active') {
      return (
        <span className="px-2 py-0.5 rounded-lg text-[11px] font-semibold bg-[var(--ember)] text-[var(--on-ember)] shrink-0">
          Active
        </span>
      );
    }
    if (state === 'missed') {
      return (
        <span className="px-2 py-0.5 rounded-lg text-[11px] font-medium bg-[var(--ember-soft)] text-[var(--warn)] border border-[var(--warn)]/35 shrink-0">
          {isPaused ? 'Missed · Paused' : 'Missed'}
        </span>
      );
    }
    if (state === 'completed') {
      return (
        <span className="px-2 py-0.5 rounded-lg text-[11px] font-medium bg-[var(--surface)] text-[var(--ok)] border border-[var(--ok)]/35 shrink-0">
          Completed
        </span>
      );
    }
    if (state === 'skipped') {
      return (
        <span className="px-2 py-0.5 rounded-lg text-[11px] font-medium bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)] shrink-0">
          Skipped
        </span>
      );
    }
    if (state === 'unscheduled') {
      return (
        <span className="px-2 py-0.5 rounded-lg text-[11px] font-medium bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)] shrink-0">
          {isPaused ? 'Unscheduled · Paused' : 'Unscheduled'}
        </span>
      );
    }
    return (
      <span className="px-2 py-0.5 rounded-lg text-[11px] font-medium bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)] shrink-0">
        {isPaused ? 'Scheduled · Paused' : isNext ? 'Up Next' : 'Scheduled'}
      </span>
    );
  };

  const editingDerived = editingBlock
    ? dayModel.timelineEntries.find(e => e.block.id === editingBlock.id)?.derived ||
      dayModel.unscheduledBlocks.find(u => u.block.id === editingBlock.id)?.derived ||
      dayModel.archiveBlocks.find(a => a.block.id === editingBlock.id)?.derived
    : undefined;

  const showFullTimeline = !isLowEnergy || showLowEnergyExtras;

  return (
    <div className="flex flex-col gap-4 w-full pb-12">
      {/* 1. CONSOLIDATED DAY HEADER & MODE CONTROLS */}
      <div className="flex flex-col gap-3 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          {/* Date Stepper + Stats */}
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
              <span className="text-base sm:text-lg font-semibold text-[var(--text)] tracking-tight">
                {isToday ? `${dateHeading} · Today` : dateHeading}
              </span>
              <div className="text-xs text-[var(--text-2)] flex items-center gap-1.5 flex-wrap tabular-nums">
                <span>{dayModel.counts.completed} done</span>
                <span aria-hidden="true">·</span>
                <span>{dayModel.counts.totalActionable} remaining</span>
                <span aria-hidden="true">·</span>
                <span>{dayModel.counts.remainingPlannedMinutes}m planned</span>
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
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] transition-colors"
              >
                Today
              </button>
            )}
          </div>

          {/* Right Controls: Low-Energy Toggle + Detailed Add CTA */}
          <div className="flex items-center gap-2 shrink-0 flex-wrap">
            <button
              type="button"
              onClick={handleToggleLowEnergyMode}
              aria-pressed={isLowEnergy}
              aria-label={isLowEnergy ? 'Turn off low-energy mode' : 'Turn on low-energy mode'}
              className={`min-h-[44px] px-3 py-2 rounded-lg border text-xs font-medium flex items-center gap-1.5 transition-colors whitespace-nowrap ${
                isLowEnergy
                  ? 'bg-[var(--ember-soft)] border-[var(--warn)]/50 text-[var(--warn)] font-semibold'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <BatteryLow className="w-4 h-4 shrink-0" />
              <span>{isLowEnergy ? 'Low-Energy: On' : 'Low-Energy'}</span>
            </button>

            <button
              type="button"
              onClick={() => openCreateSheet()}
              aria-label="Add detailed time block"
              className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 text-xs font-semibold flex items-center gap-1.5 transition-opacity whitespace-nowrap"
            >
              <Plus className="w-4 h-4 stroke-[2.5]" />
              <span>Add Block</span>
            </button>
          </div>
        </div>

        {/* 7-Day Scroller (hidden when Low-Energy collapses extra choices) */}
        {!isLowEnergy && (
          <div
            className="grid grid-cols-7 gap-1 pt-1"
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
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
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
        )}

        {/* Quiet Chronobiology Line */}
        {circadianBanner && (
          <div className="pt-2 border-t border-[var(--line)] flex items-center justify-between gap-2 flex-wrap text-xs text-[var(--text-2)]">
            <span className="font-medium text-[var(--ember-text)]">
              {circadianBanner.status.zoneTitle}
            </span>
            <span className="font-mono tabular-nums text-[11px]">
              Peak {circadianBanner.windows.peakCognitiveStart}–{circadianBanner.windows.peakCognitiveEnd} · Wind-down {circadianBanner.windows.windDownStartTime}
            </span>
          </div>
        )}
      </div>

      {/* Calm Low-Energy Mode Summary Banner */}
      {isLowEnergy && (
        <div className="px-4 py-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex items-center justify-between gap-3 flex-wrap">
          <div className="min-w-0">
            <p className="text-xs font-semibold text-[var(--text)]">
              Low-Energy Mode · Fewer visible choices
            </p>
            <p className="text-xs text-[var(--text-2)] mt-0.5">
              Showing only what matters next and gentle recovery steps.
            </p>
          </div>
          <button
            type="button"
            onClick={() => setShowLowEnergyExtras(prev => !prev)}
            className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] whitespace-nowrap"
          >
            {showLowEnergyExtras ? 'Hide full list' : 'Show rest of day'}
          </button>
        </div>
      )}

      {/* Persisted Work / Rest Focus Timer Banner */}
      {activeTimeBlockTimer && activeTimerSnapshot && (
        <section
          aria-label="Active focus timer"
          className="p-4 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/50 flex flex-col gap-2.5"
        >
          {activeTimeBlockTimer.recoveredFromRestart && (
            <div className="flex items-center justify-between gap-2 pb-2 border-b border-[var(--ember)]/30 text-xs">
              <span className="font-medium text-[var(--text)]">
                Timer recovered cleanly across reload.
              </span>
              <button
                type="button"
                onClick={dismissTimerRecoveredNotice}
                className="min-h-[44px] px-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-semibold text-[var(--text)]"
              >
                Dismiss
              </button>
            </div>
          )}

          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2.5">
            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-2 text-xs text-[var(--ember-text)] font-semibold">
                <Timer className="w-4 h-4 shrink-0" />
                <span>{activeTimerSnapshot.phaseLabel}</span>
                <span aria-hidden="true">·</span>
                <span className="font-mono tabular-nums text-[var(--text)]">
                  {activeTimerSnapshot.formattedRemaining}
                </span>
              </div>
              <p className="text-sm font-semibold text-[var(--text)] truncate mt-0.5">
                {activeTimeBlockTimer.title}
              </p>
              <p className="text-[11px] text-[var(--text-2)] font-mono tabular-nums">
                Work {activeTimerSnapshot.formattedWork} · Rest {activeTimerSnapshot.formattedRest} · Paused{' '}
                {activeTimerSnapshot.formattedPaused}
              </p>
            </div>

            <div className="flex items-center gap-1.5 flex-wrap shrink-0">
              {activeTimeBlockTimer.phase === 'paused' ? (
                <button
                  type="button"
                  onClick={resumePersistedTimer}
                  className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold whitespace-nowrap"
                >
                  Resume
                </button>
              ) : (
                <button
                  type="button"
                  onClick={pausePersistedTimer}
                  className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-semibold text-[var(--text)] whitespace-nowrap"
                >
                  Pause
                </button>
              )}

              {onOpenFocusSession && (
                <button
                  type="button"
                  onClick={() => {
                    const linked =
                      (activeTimeBlockTimer.linkedBlockId &&
                        tasks.find(t => t.id === activeTimeBlockTimer.linkedBlockId)) ||
                      tasks[0];
                    if (linked) onOpenFocusSession(linked);
                  }}
                  className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--ember)] text-[var(--on-ember)] text-xs font-semibold whitespace-nowrap"
                >
                  Open Timer
                </button>
              )}

              <button
                type="button"
                onClick={() => finishPersistedTimer('completed')}
                className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--ok)]/40 text-xs font-semibold text-[var(--ok)] whitespace-nowrap"
              >
                Finish
              </button>
            </div>
          </div>
        </section>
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

      {/* 2. FOCAL ANCHOR: Happening Now / Up Next */}
      {dayModel.focalBlock && (
        <section
          aria-label="Current or next block"
          className={`p-4 sm:p-5 rounded-xl border transition-colors ${
            dayModel.focalBlock.derived.canonicalState === 'active'
              ? 'bg-[var(--ember-soft)] border-[var(--ember)]/50'
              : 'bg-[var(--surface)] border-[var(--line)]'
          }`}
        >
          {(() => {
            const focal = dayModel.focalBlock!;
            const isFocalActive = focal.derived.canonicalState === 'active';
            const isFocalPaused = focal.derived.isPaused;
            const meta = linkedMetaById.get(focal.block.id);

            return (
              <div className="flex flex-col gap-3">
                <div className="flex items-center justify-between gap-2 flex-wrap">
                  <div className="flex items-center gap-2">
                    {renderStateBadge(
                      focal.derived.canonicalState,
                      isFocalPaused,
                      focal.derived.isNext
                    )}
                    <span className="text-xs font-medium text-[var(--text-2)]">
                      {isFocalActive
                        ? 'Active Session Focus · Happening Now'
                        : isFocalPaused
                        ? 'Now-first Practice Rail · Paused'
                        : 'Now-first Practice Rail · Up Next'}
                    </span>
                  </div>

                  <span className="text-xs font-mono tabular-nums font-semibold text-[var(--ember-text)]">
                    {focal.derived.timeRangeLabel} · {focal.derived.durationMinutes}m
                  </span>
                </div>

                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div className="min-w-0 flex-1">
                    <h3 className="text-base sm:text-lg font-semibold tracking-tight leading-snug">
                      <button
                        type="button"
                        onClick={() => openEditSheet(focal.block)}
                        className="text-left group min-h-[44px] flex items-center text-[var(--text)] hover:text-[var(--ember-text)] transition-colors"
                      >
                        {focal.block.title}
                      </button>
                    </h3>

                    <div className="flex items-center gap-2 mt-0.5 flex-wrap text-xs text-[var(--text-2)]">
                      {focal.block.category && (
                        <span className="capitalize">{focal.block.category.replace('-', ' ')}</span>
                      )}
                      {meta?.linkedLabel && (
                        <>
                          <span aria-hidden="true">·</span>
                          <span className="text-[var(--text)] font-medium">{meta.linkedLabel}</span>
                        </>
                      )}
                      {meta?.linkedReminderLabel && (
                        <>
                          <span aria-hidden="true">·</span>
                          <span className="inline-flex items-center gap-1 text-[var(--ember-text)]">
                            <Bell className="w-3 h-3" />
                            <span>{meta.linkedReminderLabel}</span>
                          </span>
                        </>
                      )}
                    </div>
                  </div>

                  {/* Direct Focal Controls */}
                  <div className="flex items-center gap-1.5 sm:gap-2 shrink-0 flex-wrap">
                    <button
                      type="button"
                      onClick={() => handleToggleComplete(focal.block)}
                      aria-label={`Finish "${focal.block.title}"`}
                      className="min-h-[44px] px-2.5 sm:px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--ok)] text-xs font-medium text-[var(--text)] hover:text-[var(--ok)] flex items-center gap-1.5 transition-colors"
                    >
                      <Check className="w-4 h-4" />
                      <span>Finish</span>
                    </button>

                    {isFocalPaused ? (
                      <button
                        type="button"
                        onClick={() => handleResumeBlock(focal.block)}
                        className="min-h-[44px] px-3.5 sm:px-4 py-2 rounded-lg bg-[var(--ember)] text-[var(--on-ember)] hover:opacity-90 font-semibold text-xs flex items-center gap-1.5 transition-opacity"
                      >
                        <Play className="w-4 h-4 fill-current" />
                        <span>Resume</span>
                      </button>
                    ) : isFocalActive ? (
                      <>
                        <button
                          type="button"
                          onClick={() => handlePauseBlock(focal.block)}
                          className="min-h-[44px] px-2.5 sm:px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] flex items-center gap-1.5 transition-colors"
                        >
                          <Pause className="w-4 h-4" />
                          <span>Pause</span>
                        </button>
                        {onOpenFocusSession && (
                          <button
                            type="button"
                            onClick={() => onOpenFocusSession(focal.block)}
                            className="min-h-[44px] px-3.5 sm:px-4 py-2 rounded-lg bg-[var(--ember)] text-[var(--on-ember)] hover:opacity-90 font-semibold text-xs flex items-center gap-1.5 transition-opacity"
                          >
                            <Clock className="w-4 h-4" />
                            <span>Timer</span>
                          </button>
                        )}
                      </>
                    ) : (
                      <button
                        type="button"
                        onClick={() => handleStartBlock(focal.block, false)}
                        className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-semibold text-xs flex items-center gap-1.5 transition-opacity"
                      >
                        <Play className="w-4 h-4 fill-current" />
                        <span>Start</span>
                      </button>
                    )}

                    <button
                      type="button"
                      onClick={() => openEditSheet(focal.block)}
                      aria-label={`Edit focal block "${focal.block.title}"`}
                      className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                    >
                      <Edit3 className="w-4 h-4" />
                    </button>
                  </div>
                </div>

                {dayModel.upNextAfterFocal && (
                  <div className="pt-2 border-t border-[var(--line)] flex items-center justify-between gap-2 text-xs text-[var(--text-2)]">
                    <span className="truncate">
                      After this: <strong className="font-medium text-[var(--text)]">{dayModel.upNextAfterFocal.block.title}</strong>
                    </span>
                    <span className="font-mono tabular-nums shrink-0">
                      {dayModel.upNextAfterFocal.block.scheduledTime}
                    </span>
                  </div>
                )}
              </div>
            );
          })()}
        </section>
      )}

      {/* 3. MINIMAL-FRICTION QUICK ADD BAR */}
      <form
        onSubmit={handleQuickCreateSubmit}
        className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-2.5"
      >
        <div className="flex items-center gap-2">
          <input
            type="text"
            value={quickTitle}
            onChange={e => setQuickTitle(e.target.value)}
            aria-label="Quick add time block title"
            placeholder="Quick add a block..."
            className="flex-1 min-w-0 min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-[var(--text)] placeholder-[var(--text-2)] focus:outline-hidden focus:border-[var(--ember)]"
          />
          <button
            type="submit"
            disabled={!quickTitle.trim()}
            className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] disabled:opacity-45 text-xs font-semibold flex items-center gap-1.5 shrink-0 whitespace-nowrap"
          >
            <Plus className="w-4 h-4" />
            <span>Quick Add</span>
          </button>
        </div>

        <div className="flex items-center justify-between gap-2 flex-wrap">
          {/* Duration Presets */}
          <div className="flex items-center gap-1" role="group" aria-label="Quick duration">
            {QUICK_DURATIONS.map(mins => (
              <button
                key={mins}
                type="button"
                onClick={() => setQuickDuration(mins)}
                aria-pressed={quickDuration === mins}
                className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium font-mono tabular-nums border transition-colors ${
                  quickDuration === mins
                    ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                {mins}m
              </button>
            ))}
          </div>

          {/* Placement Choice */}
          <div className="flex items-center gap-1" role="group" aria-label="Quick placement">
            {(
              [
                { id: 'next_free', label: 'Next gap' },
                { id: 'now', label: 'Now' },
                { id: 'unscheduled', label: 'Unscheduled' },
              ] as const
            ).map(opt => (
              <button
                key={opt.id}
                type="button"
                onClick={() => setQuickPlacement(opt.id)}
                aria-pressed={quickPlacement === opt.id}
                className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium border transition-colors whitespace-nowrap ${
                  quickPlacement === opt.id
                    ? 'bg-[var(--ember-soft)] border-[var(--ember)]/40 text-[var(--ember-text)] font-semibold'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                {opt.label}
              </button>
            ))}
          </div>
        </div>
      </form>

      {/* 4. RECOVERY SHELF (Non-Punitive Missed / Paused Blocks) */}
      {dayModel.recoveryBlocks.length > 0 && (
        <section
          aria-label="Needs recovery"
          className="p-4 rounded-xl bg-[var(--ember-soft)] border border-[var(--warn)]/40 flex flex-col gap-3"
        >
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <span className="text-xs font-semibold text-[var(--warn)] tabular-nums">
              Needs recovery ({dayModel.recoveryBlocks.length})
            </span>
            <span className="text-xs text-[var(--text-2)]">
              Adjust one block calmly without shifting your whole day
            </span>
          </div>

          <div className="flex flex-col gap-2">
            {(showAllRecovery
              ? dayModel.recoveryBlocks
              : dayModel.recoveryBlocks.slice(0, isLowEnergy ? 2 : 4)
            ).map(item => (
              <div
                key={item.block.id}
                className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col sm:flex-row sm:items-center justify-between gap-2.5"
              >
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-2 flex-wrap">
                    {renderStateBadge(
                      item.derived.canonicalState,
                      item.derived.isPaused,
                      false
                    )}
                    <button
                      type="button"
                      onClick={() => openEditSheet(item.block)}
                      className="text-sm font-semibold text-[var(--text)] hover:text-[var(--ember-text)] text-left truncate"
                    >
                      {item.block.title}
                    </button>
                  </div>
                  <div className="text-xs text-[var(--text-2)] font-mono tabular-nums mt-0.5">
                    {item.derived.timeRangeLabel} · {item.derived.durationMinutes}m
                  </div>
                </div>

                <div className="flex items-center gap-1.5 flex-wrap shrink-0">
                  {item.derived.isPaused ? (
                    <button
                      type="button"
                      onClick={() => handleResumeBlock(item.block)}
                      className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
                    >
                      Resume
                    </button>
                  ) : (
                    <button
                      type="button"
                      onClick={() => handleMissedDecision(item.block.id, 'recover')}
                      className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold whitespace-nowrap"
                    >
                      Recover 15m
                    </button>
                  )}

                  <button
                    type="button"
                    onClick={() => handleMinimumStepRecovery(item.block)}
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--ember)]/40 text-xs font-semibold text-[var(--ember-text)] whitespace-nowrap"
                  >
                    Minimum step
                  </button>

                  <button
                    type="button"
                    onClick={() =>
                      handleReschedule(item.block, { mode: 'next_free', dateStr: selectedDate })
                    }
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] whitespace-nowrap"
                  >
                    Move slot
                  </button>

                  {!isLowEnergy && (
                    <button
                      type="button"
                      onClick={() => handleMissedDecision(item.block.id, 'tomorrow')}
                      className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] whitespace-nowrap"
                    >
                      Tomorrow
                    </button>
                  )}

                  <button
                    type="button"
                    onClick={() => handleSkipBlock(item.block)}
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] whitespace-nowrap"
                  >
                    Let go
                  </button>

                  {!isLowEnergy && (
                    <button
                      type="button"
                      onClick={() => handleRetireBlock(item.block, 'retire')}
                      className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] whitespace-nowrap"
                    >
                      Retire
                    </button>
                  )}

                  {onOpenPastLogForBlock && (
                    <button
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        onOpenPastLogForBlock(item.block);
                      }}
                      className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] whitespace-nowrap"
                    >
                      Log actual
                    </button>
                  )}
                </div>
              </div>
            ))}

            {dayModel.recoveryBlocks.length > (isLowEnergy ? 2 : 4) && (
              <button
                type="button"
                onClick={() => setShowAllRecovery(prev => !prev)}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--warn)]/40 text-xs font-semibold text-[var(--warn)] self-start"
              >
                {showAllRecovery
                  ? 'Show fewer recovery blocks'
                  : `Show all ${dayModel.recoveryBlocks.length} recovery blocks`}
              </button>
            )}
          </div>
        </section>
      )}

      {/* 5. HIERARCHICAL CHRONOLOGICAL TIMELINE (Morning / Afternoon / Evening) */}
      {showFullTimeline && (
        <section aria-label="Day timeline" className="flex flex-col gap-3">
          <div className="flex items-center justify-between px-1">
            <h2 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
              Timeline
            </h2>
            <span className="text-xs text-[var(--text-2)] tabular-nums">
              {dayModel.timelineEntries.length} active or scheduled
            </span>
          </div>

          {dayModel.timelineEntries.length === 0 ? (
            <div className="p-6 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-center flex flex-col items-center gap-2.5">
              <div className="w-11 h-11 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--ember-text)]">
                <Clock className="w-5 h-5" />
              </div>
              <div>
                <h4 className="text-sm font-semibold text-[var(--text)]">
                  No blocks scheduled for {dateHeading}
                </h4>
                <p className="text-xs text-[var(--text-2)] max-w-sm mt-0.5">
                  Use Quick Add above or pick a time with Add Block.
                </p>
              </div>
              <button
                type="button"
                onClick={() => openCreateSheet()}
                className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5 mt-1"
              >
                <Plus className="w-4 h-4" />
                <span>Add first block</span>
              </button>
            </div>
          ) : (
            <div className="flex flex-col gap-4">
              {dayModel.timelinePeriods.map(group => (
                <div key={group.key} className="flex flex-col gap-2">
                  <div className="flex items-center justify-between px-1">
                    <span className="text-xs font-semibold text-[var(--text-2)]">
                      {group.label}
                    </span>
                    <span className="text-[11px] text-[var(--text-2)] tabular-nums">
                      {group.entries.length} block{group.entries.length === 1 ? '' : 's'}
                    </span>
                  </div>

                  {group.entries.map(item => {
                    const isActive = item.derived.canonicalState === 'active';
                    const isPaused = item.derived.isPaused;
                    const isMissed = item.derived.canonicalState === 'missed';
                    const meta = linkedMetaById.get(item.block.id);

                    return (
                      <React.Fragment key={item.block.id}>
                        {/* Open Buffer Gap */}
                        {item.gapBeforeMinutes >= 15 && item.gapStartTime && !isLowEnergy && (
                          <div className="flex items-center justify-between px-3 py-1.5 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] text-xs text-[var(--text-2)]">
                            <div className="flex items-center gap-2 min-w-0">
                              <Coffee className="w-3.5 h-3.5 text-[var(--ok)] shrink-0" />
                              <span className="truncate tabular-nums">
                                {item.gapBeforeMinutes}m open · {item.gapStartTime} – {item.block.scheduledTime}
                              </span>
                            </div>
                            <button
                              type="button"
                              onClick={() =>
                                openCreateSheet(
                                  item.gapStartTime || '12:00',
                                  Math.min(45, item.gapBeforeMinutes)
                                )
                              }
                              className="min-h-[44px] px-2.5 text-xs font-semibold text-[var(--ember-text)] hover:underline flex items-center gap-1 shrink-0"
                            >
                              <Plus className="w-3.5 h-3.5" />
                              <span>Fill gap</span>
                            </button>
                          </div>
                        )}

                        {/* Scheduled / Active / Missed Row */}
                        <div
                          className={`p-3.5 rounded-xl border transition-colors flex flex-col sm:flex-row sm:items-center justify-between gap-2.5 ${
                            isActive
                              ? 'bg-[var(--surface)] border-[var(--ember)]'
                              : isMissed || isPaused
                              ? 'bg-[var(--surface-sunken)] border-[var(--warn)]/40'
                              : 'bg-[var(--surface)] border-[var(--line)] hover:border-[var(--line-strong)]'
                          }`}
                        >
                          <div className="flex items-center gap-3 min-w-0 flex-1">
                            <button
                              type="button"
                              onClick={() => handleToggleComplete(item.block)}
                              aria-label={`Mark "${item.block.title}" completed`}
                              className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-transparent hover:border-[var(--ok)] hover:text-[var(--ok)] flex items-center justify-center shrink-0 transition-colors"
                            >
                              <Check className="w-4 h-4 stroke-[2.5]" />
                            </button>

                            <div className="min-w-0 flex-1">
                              <div className="flex items-center gap-2 flex-wrap">
                                <span className="text-xs font-mono tabular-nums font-semibold text-[var(--ember-text)] shrink-0">
                                  {item.block.isFlexible
                                    ? item.derived.timeRangeLabel
                                    : item.block.scheduledTime}
                                </span>

                                <button
                                  type="button"
                                  onClick={() => openEditSheet(item.block)}
                                  className="text-sm font-semibold text-[var(--text)] hover:text-[var(--ember-text)] text-left truncate"
                                >
                                  {resolveEffectiveBlockTitle(item.block)}
                                </button>

                                {renderStateBadge(
                                  item.derived.canonicalState,
                                  isPaused,
                                  item.derived.isNext
                                )}
                              </div>

                              <div className="flex items-center gap-2 mt-0.5 text-xs text-[var(--text-2)] flex-wrap tabular-nums">
                                <span>{item.derived.durationMinutes}m</span>
                                {(item.block.bufferMinutes || 0) > 0 && (
                                  <>
                                    <span aria-hidden="true">·</span>
                                    <span>
                                      {item.block.bufferMinutes}m · {formatBufferMeaningLabel(item.block)}
                                    </span>
                                  </>
                                )}
                                {item.block.category && (
                                  <>
                                    <span aria-hidden="true">·</span>
                                    <span className="capitalize">{item.block.category.replace('-', ' ')}</span>
                                  </>
                                )}
                                {meta?.linkedLabel && (
                                  <>
                                    <span aria-hidden="true">·</span>
                                    <span className="text-[var(--text)] font-medium truncate max-w-[160px]">
                                      {meta.linkedLabel}
                                    </span>
                                  </>
                                )}
                                {meta?.linkedReminderLabel && (
                                  <>
                                    <span aria-hidden="true">·</span>
                                    <span className="text-[var(--ember-text)] inline-flex items-center gap-0.5">
                                      <Bell className="w-3 h-3" />
                                      <span>Cue</span>
                                    </span>
                                  </>
                                )}
                              </div>

                              {(item.block.minimumTitle ||
                                item.block.minimumDurationMinutes ||
                                item.block.stretchTitle ||
                                item.block.stretchDurationMinutes) && (
                                <div className="flex items-center gap-1 mt-1.5 flex-wrap">
                                  {(['minimum', 'standard', 'stretch'] as const).map(v => {
                                    const activeV = (item.block.activeScopeVariant || 'standard') === v;
                                    return (
                                      <button
                                        key={v}
                                        type="button"
                                        onClick={() => handleSwitchVariant(item.block, v)}
                                        className={`min-h-[36px] px-2 py-0.5 rounded-lg text-[11px] font-medium capitalize border ${
                                          activeV
                                            ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--ember-text)] font-semibold'
                                            : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)]'
                                        }`}
                                      >
                                        {v}
                                      </button>
                                    );
                                  })}
                                </div>
                              )}
                            </div>
                          </div>

                          {/* Row Actions */}
                          <div className="flex items-center gap-1 shrink-0 self-end sm:self-center">
                            {isPaused ? (
                              <button
                                type="button"
                                onClick={() => handleResumeBlock(item.block)}
                                aria-label={`Resume ${item.block.title}`}
                                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--ember)] text-[var(--on-ember)] text-xs font-semibold flex items-center gap-1"
                              >
                                <Play className="w-3.5 h-3.5 fill-current" />
                                <span>Resume</span>
                              </button>
                            ) : isActive ? (
                              <button
                                type="button"
                                onClick={() => handlePauseBlock(item.block)}
                                aria-label={`Pause ${item.block.title}`}
                                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] flex items-center gap-1"
                              >
                                <Pause className="w-3.5 h-3.5" />
                                <span>Pause</span>
                              </button>
                            ) : (
                              <button
                                type="button"
                                onClick={() => handleStartBlock(item.block, false)}
                                aria-label={`Start ${item.block.title}`}
                                className="min-h-[44px] min-w-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--ember-text)] flex items-center justify-center transition-colors"
                                title="Start block"
                              >
                                <Play className="w-4 h-4" />
                              </button>
                            )}

                            {!isLowEnergy && (
                              <button
                                type="button"
                                onClick={() => handleSkipBlock(item.block)}
                                aria-label={`Skip ${item.block.title}`}
                                className="min-h-[44px] min-w-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors"
                                title="Skip block"
                              >
                                <SkipForward className="w-4 h-4" />
                              </button>
                            )}

                            <button
                              type="button"
                              onClick={() => openEditSheet(item.block)}
                              aria-label={`Edit block ${item.block.title}`}
                              className="min-h-[44px] min-w-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors"
                              title="Edit or reschedule"
                            >
                              <Edit3 className="w-4 h-4" />
                            </button>

                            {!isLowEnergy && (
                              <button
                                type="button"
                                onClick={() => handleDeleteBlock(item.block.id)}
                                aria-label={`Delete block ${item.block.title}`}
                                className="min-h-[44px] min-w-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--danger)] flex items-center justify-center transition-colors"
                                title="Delete block"
                              >
                                <Trash2 className="w-4 h-4" />
                              </button>
                            )}
                          </div>
                        </div>
                      </React.Fragment>
                    );
                  })}
                </div>
              ))}
            </div>
          )}
        </section>
      )}

      {/* 6. UNSCHEDULED POOL SECTION */}
      {showFullTimeline && dayModel.unscheduledBlocks.length > 0 && (
        <section aria-label="Unscheduled blocks" className="flex flex-col gap-2">
          <div className="flex items-center justify-between px-1">
            <div className="flex items-center gap-1.5">
              <Inbox className="w-4 h-4 text-[var(--text-2)]" />
              <h2 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
                Unscheduled Pool
              </h2>
            </div>
            <span className="text-xs text-[var(--text-2)] tabular-nums">
              {dayModel.unscheduledBlocks.length} unscheduled
            </span>
          </div>

          <div className="flex flex-col gap-2">
            {dayModel.unscheduledBlocks.map(item => (
              <div
                key={item.block.id}
                className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col sm:flex-row sm:items-center justify-between gap-2.5"
              >
                <div className="flex items-center gap-3 min-w-0 flex-1">
                  <button
                    type="button"
                    onClick={() => handleToggleComplete(item.block)}
                    aria-label={`Complete unscheduled block "${item.block.title}"`}
                    className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-transparent hover:border-[var(--ok)] hover:text-[var(--ok)] flex items-center justify-center shrink-0"
                  >
                    <Check className="w-4 h-4 stroke-[2.5]" />
                  </button>

                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-2 flex-wrap">
                      <button
                        type="button"
                        onClick={() => openEditSheet(item.block)}
                        className="text-sm font-semibold text-[var(--text)] hover:text-[var(--ember-text)] text-left truncate"
                      >
                        {item.block.title}
                      </button>
                      {renderStateBadge('unscheduled', item.derived.isPaused, false)}
                    </div>
                    <div className="text-xs text-[var(--text-2)] tabular-nums mt-0.5">
                      {item.derived.durationMinutes}m · Flexible slot
                    </div>
                  </div>
                </div>

                <div className="flex items-center gap-1.5 shrink-0 self-end sm:self-center">
                  <button
                    type="button"
                    onClick={() =>
                      handleReschedule(item.block, { mode: 'next_free', dateStr: selectedDate })
                    }
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--ember)] text-xs font-semibold text-[var(--ember-text)] flex items-center gap-1 whitespace-nowrap"
                  >
                    <Calendar className="w-3.5 h-3.5" />
                    <span>Schedule gap</span>
                  </button>

                  <button
                    type="button"
                    onClick={() => openEditSheet(item.block)}
                    aria-label={`Edit unscheduled block ${item.block.title}`}
                    className="min-h-[44px] min-w-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                  >
                    <Edit3 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        </section>
      )}

      {/* 7. COMPLETED & SKIPPED ARCHIVE (Collapsible) */}
      {dayModel.archiveBlocks.length > 0 && (
        <section aria-label="Completed and skipped blocks" className="flex flex-col gap-2">
          <button
            type="button"
            onClick={() => setShowArchiveSection(prev => !prev)}
            aria-expanded={showArchiveSection}
            className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex items-center justify-between gap-2 text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
          >
            <span className="tabular-nums">
              Completed &amp; Skipped ({dayModel.counts.completed} completed · {dayModel.counts.skipped} skipped)
            </span>
            {showArchiveSection ? (
              <ChevronUp className="w-4 h-4" />
            ) : (
              <ChevronDown className="w-4 h-4" />
            )}
          </button>

          {showArchiveSection && (
            <div className="flex flex-col gap-2">
              {dayModel.archiveBlocks.map(item => {
                const isSkipped = item.derived.canonicalState === 'skipped';
                return (
                  <div
                    key={item.block.id}
                    className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between gap-3"
                  >
                    <div className="flex items-center gap-3 min-w-0 flex-1">
                      <button
                        type="button"
                        onClick={() => handleToggleComplete(item.block)}
                        aria-label={`Reopen ${item.block.title}`}
                        className={`min-w-[44px] min-h-[44px] w-11 h-11 rounded-lg border flex items-center justify-center shrink-0 ${
                          isSkipped
                            ? 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)]'
                            : 'bg-[var(--ok)] border-[var(--ok)] text-[var(--on-ok)]'
                        }`}
                      >
                        {isSkipped ? (
                          <SkipForward className="w-4 h-4" />
                        ) : (
                          <Check className="w-4 h-4 stroke-[2.5]" />
                        )}
                      </button>

                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2 flex-wrap">
                          {item.block.scheduledTime && (
                            <span className="text-xs font-mono tabular-nums text-[var(--text-2)]">
                              {item.block.scheduledTime}
                            </span>
                          )}
                          <span
                            className={`text-sm font-medium truncate ${
                              isSkipped
                                ? 'text-[var(--text-2)]'
                                : 'line-through text-[var(--text-2)]'
                            }`}
                          >
                            {item.block.title}
                          </span>
                          {renderStateBadge(item.derived.canonicalState, false, false)}
                        </div>
                        <div className="text-xs text-[var(--text-2)] tabular-nums mt-0.5">
                          {item.derived.durationMinutes}m
                        </div>
                      </div>
                    </div>

                    <button
                      type="button"
                      onClick={() =>
                        handleReschedule(item.block, {
                          mode: item.block.scheduledTime ? 'time' : 'unscheduled',
                          startTime: item.block.scheduledTime || '09:00',
                        })
                      }
                      className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] shrink-0"
                    >
                      Restore
                    </button>
                  </div>
                );
              })}
            </div>
          )}
        </section>
      )}

      {/* 8. UNIFIED CREATE / EDIT / LIFECYCLE SHEET */}
      <div className={isSheetOpen ? 'items-end sm:items-center' : 'hidden'}>
        <TimeBlockEditSheet
          isOpen={isSheetOpen}
          editingBlock={editingBlock}
          canonicalState={editingDerived?.canonicalState}
          isPaused={editingDerived?.isPaused}
          selectedDate={selectedDate}
          presetStartTime={sheetPresetStartTime}
          presetDuration={sheetPresetDuration}
          presetUnscheduled={sheetPresetUnscheduled}
          categories={categories}
          activeSystems={activeSystems}
          practiceOptions={practiceOptions}
          readOnlyReminderOptions={readOnlyReminderOptions}
          allTasks={tasks}
          onClose={() => {
            setEditingBlock(null);
            setIsSheetOpen(false);
          }}
          onSave={handleSaveSheet}
          onLifecycleAction={handleSheetLifecycleAction}
          onQuickReschedule={(blk, target) => {
            handleReschedule(blk, target);
            setEditingBlock(null);
            setIsSheetOpen(false);
          }}
        />
      </div>
    </div>
  );
};
