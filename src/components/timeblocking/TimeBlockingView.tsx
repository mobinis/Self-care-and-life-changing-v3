import React, { useState, useEffect, useMemo, useRef } from 'react';
import {
  TimeBlockTask,
  CategoryTag,
  DayShutdownReport,
  TimeBlockingState,
  TimeBlockingSettings,
  TimeBlockExecutionOutcome,
  UnplannedTimeLog,
  TimeBlockingDaySession,
  AdvancedReminder,
  PastTimePrecision,
  PastTimePeriod,
  PastTimeOrigin,
  PastTimeOutcome,
  EnergyCheckInLevel
} from '../../types';
import {
  loadTimeBlockingState,
  saveTimeBlockingState,
  exportTimeBlockingJson,
  importTimeBlockingJson,
  generateCustomSlots,
  getTodayStr,
  getTomorrowStr,
  getCurrentTimeSlot,
  formatTimeSlotLabel,
  calculateEndTime,
  computeDailyTimeMetrics,
  sendCheckpointNotification,
  formatDateISO,
  parseDateISO,
  getWeekDays,
  getThreeDays,
  getMonthGridDays,
  formatMonthTitle,
  formatDayHeader,
  parseTimeMinutes,
  DEFAULT_CATEGORY_REGISTRY,
  syncTimeBlockingToAppState,
  syncTimeBlockingFromAppState,
  computeTaskPlannedVsActual,
  createConsecutiveBlockSeries,
  recalculateConsecutiveBlockSeries,
  checkUnplannedTimeOverlap,
  type ConsecutiveBlockSegmentInput,
  sortTimeBlockTasksChronologically,
  addCustomCategory,
  archiveCategory,
  renameCategory,
  DEFAULT_PAST_TIME_FRICTION_TAGS,
  formatPastTimePeriodLabel,
  isValidHHMM,
  normalizePastTimeLog,
  validatePastTimeLogDraft,
  upsertPastTimeLog,
  resolvePastTimeLinkStatus,
  type PastTimeLogDraft
} from '../../utils/timeBlockingEngine';
import { useApp } from '../../context/AppContext';
import {
  Calendar as CalendarIcon,
  Clock,
  Plus,
  Check,
  Trash2,
  Download,
  Upload,
  Bell,
  ChevronLeft,
  ChevronRight,
  Moon,
  RotateCcw,
  Layers,
  CheckCircle2,
  SlidersHorizontal,
  X,
  Settings,
  ArrowRight,
  Edit3,
  Coffee,
  Zap,
  Split,
  AlertTriangle,
  ExternalLink,
  ShieldAlert,
  Play,
  List,
  Smartphone,
  LayoutGrid,
  BarChart3,
  Lightbulb,
  Tag,
  Target,
  Shield,
  BookOpen,
  Repeat,
  Inbox,
  Sunrise,
  Sun,
  Sunset,
  Ban,
  FastForward,
  Hourglass,
  ArrowLeftRight,
  Trophy
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import {
  findTimelineGaps,
  adjustBlockDuration,
  findNextFreeSlot,
  getEnergyBadge,
  type TimelineGap
} from '../../utils/dayTimelineHelpers';
import { timeBlockTaskToConnectedTimeBlock } from '../../services/relationshipEngine';
import {
  computeWeekWorkload,
  filterAgendaItems,
  filterBacklogPool
} from '../../utils/weekAgendaHelpers';
import { FocusSessionModal } from './FocusSessionModal';
import { type FocusSessionOutcome } from '../../utils/focusSessionEngine';
import { GoogleCalendarTimeGrid } from './GoogleCalendarTimeGrid';
import { getReliableCurrentMinutes } from '../../utils/networkTime';
import { TimeReviewPanel, TimeWeekPanel } from './TimeBlockingReviewAndWeek';
import { BetaTimeBlockAgenda } from './BetaTimeBlockAgenda';
import {
  EnergyWaveHorizonTimeline,
  RadialDialFocusArcSection,
  WaveDialCanvasSwitcher,
  type PlanCanvasMode
} from './TimeBlockingWaveAndDial';
import { TimeBlockEditSheet } from './TimeBlockEditSheet';
import {
  buildWaveAndDialProjection,
  combineAdjacentBlocks,
  completeOrReopenTimeBlock,
  copyDayPlan,
  createRecoveryAdaptationBlock,
  duplicateTimeBlock,
  pauseOrRetirePlanBlock,
  pauseTimeBlock,
  rescheduleTimeBlock,
  resizeTimeBlock,
  resumeTimeBlock,
  startTimeBlock
} from '../../utils/timeBlockLifecycle';
import { DateUtils } from '../../utils/dateUtils';
import { IsolatedPluginSlotSection } from '../plugins/IsolatedPluginSlotSection';

type MainViewTab = 'now' | 'plan' | 'review';
type ReviewScopeTab = 'day' | 'week';

export const TimeBlockingView: React.FC = () => {
  const {
    state: appState,
    setState: setAppState,
    awardXp,
    awardCoins,
    showToast,
    openQuickAdd,
    saveJournalEntry,
    setActiveTab: setGlobalActiveTab,
    triggerAlarmModal,
    updateTimeBlocks,
    mvdModeEnabled,
    toggleLowEnergy,
    activeTimeBlockTimer,
    startPersistedTimer,
    pausePersistedTimer,
    resumePersistedTimer
  } = useApp();

  const isLowEnergy = Boolean(mvdModeEnabled || appState.lowEnergyMode);
  const [state, setState] = useState<TimeBlockingState>(() => loadTimeBlockingState(appState));
  const [selectedDate, setSelectedDate] = useState<string>(getTodayStr());
  const [activeTab, setActiveTab] = useState<MainViewTab>('now');
  const [reviewScope, setReviewScope] = useState<ReviewScopeTab>('day');
  const [isToolsDrawerOpen, setIsToolsDrawerOpen] = useState<boolean>(false);
  const [isTaskDrawerOpen, setIsTaskDrawerOpen] = useState<boolean>(true);
  const [isScheduleSettingsOpen, setIsScheduleSettingsOpen] = useState<boolean>(false);
  const [isTagModalOpen, setIsTagModalOpen] = useState<boolean>(false);
  const [isShutdownModalOpen, setIsShutdownModalOpen] = useState<boolean>(false);
  const [isNewTaskModalOpen, setIsNewTaskModalOpen] = useState<boolean>(false);
  const [isEditCustomTimeOpen, setIsEditCustomTimeOpen] = useState<boolean>(false);

  // System Clock Live Sync & View Customization
  const [isSyncWithSystem, setIsSyncWithSystem] = useState<boolean>(true);
  const [systemClockMinutes, setSystemClockMinutes] = useState<number>(() => {
    const d = new Date();
    return d.getHours() * 60 + d.getMinutes();
  });
  const [systemClockTimeStr, setSystemClockTimeStr] = useState<string>(() => {
    const d = new Date();
    return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
  });
  const [isIdeasDrawerOpen, setIsIdeasDrawerOpen] = useState<boolean>(false);
  const [selectedCategoryFilter, setSelectedCategoryFilter] = useState<string>('all');

  // Live System Clock update
  useEffect(() => {
    const tick = () => {
      const d = new Date();
      setSystemClockMinutes(d.getHours() * 60 + d.getMinutes());
      setSystemClockTimeStr(`${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`);
    };
    const timer = setInterval(tick, 10000);
    return () => clearInterval(timer);
  }, []);

  // Synchronize custom categories from global appState
  useEffect(() => {
    if (Array.isArray(appState.customCategories) && appState.customCategories.length > 0) {
      setState(prev => {
        const catMap = new Map(prev.categories.map(c => [c.id, c]));
        let changed = false;
        appState.customCategories!.forEach(c => {
          if (!catMap.has(c.id)) {
            catMap.set(c.id, c);
            changed = true;
          }
        });
        if (!changed) return prev;
        return {
          ...prev,
          categories: Array.from(catMap.values())
        };
      });
    }
  }, [appState.customCategories]);

  // Force system clock sync & re-sort timeline tasks chronologically
  const handleForceSyncWithSystem = () => {
    const d = new Date();
    const nowMinutes = d.getHours() * 60 + d.getMinutes();
    const timeStr = `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
    setSystemClockMinutes(nowMinutes);
    setSystemClockTimeStr(timeStr);
    setCurrentMinutes(nowMinutes);

    setState(prev => ({
      ...prev,
      tasks: sortTimeBlockTasksChronologically(prev.tasks)
    }));
    soundManager.playChime('success');
    showToast(`Timeline synced to system clock (${timeStr}) — strictly chronological`);
  };

  // Task being edited in the custom time modal
  const [editingTask, setEditingTask] = useState<TimeBlockTask | null>(null);
  const [editTaskTitle, setEditTaskTitle] = useState('');
  const [editTaskStartTime, setEditTaskStartTime] = useState('09:00');
  const [editTaskDuration, setEditTaskDuration] = useState<number>(30);
  const [editTaskCategory, setEditTaskCategory] = useState('deep-work');
  const [editTaskHardAlarm, setEditTaskHardAlarm] = useState<boolean>(false);

  // New task form state
  const [newTaskTitle, setNewTaskTitle] = useState('');
  const [newTaskCategory, setNewTaskCategory] = useState('deep-work');
  const [newTaskDuration, setNewTaskDuration] = useState<number>(30);
  const [newTaskSlot, setNewTaskSlot] = useState<string>('09:00');
  const [newTaskEndTime, setNewTaskEndTime] = useState<string>('09:30');
  const [newTaskIsPool, setNewTaskIsPool] = useState<boolean>(false);
  const [newTaskReminderEnabled, setNewTaskReminderEnabled] = useState<boolean>(true);
  const [newTaskDate, setNewTaskDate] = useState<string>(selectedDate);
  const [newTaskHardAlarm, setNewTaskHardAlarm] = useState<boolean>(false);
  const [draggedTaskId, setDraggedTaskId] = useState<string | null>(null);

  // Inline custom category creation state for Add Modal
  const [isAddingCategoryInline, setIsAddingCategoryInline] = useState(false);
  const [inlineCategoryName, setInlineCategoryName] = useState('');
  const [inlineCategoryIcon, setInlineCategoryIcon] = useState('•');

  // Section 1.1: Multi-Block Consecutive Split Modal State
  const [isConsecutiveSplitOpen, setIsConsecutiveSplitOpen] = useState<boolean>(false);
  const [splitRangeStartTime, setSplitRangeStartTime] = useState<string>('22:10'); // Default 10:10 PM per master prompt
  const [splitSegments, setSplitSegments] = useState<ConsecutiveBlockSegmentInput[]>([
    { title: 'Block 1: Focused Deep Sprint', durationMinutes: 10, category: 'deep-work', hardAlarmEnabled: false },
    { title: 'Block 2: Synthesis & Creative Review', durationMinutes: 20, category: 'creative', hardAlarmEnabled: false }
  ]);

  // Section 1.2 & 1.3: Mandatory End-of-Block Check-in & Optional Hard Alarm State
  const [checkInModalTask, setCheckInModalTask] = useState<TimeBlockTask | null>(null);
  const [checkInOutcome, setCheckInOutcome] = useState<TimeBlockExecutionOutcome>('completed');
  const [checkInActualActivity, setCheckInActualActivity] = useState<string>('');
  const [checkInActualCategory, setCheckInActualCategory] = useState<string>('deep-work');
  const [checkInActualMinutes, setCheckInActualMinutes] = useState<number>(30);
  const [checkInNotes, setCheckInNotes] = useState<string>('');
  const [checkInContextReason, setCheckInContextReason] = useState<string>('');

  // Inline custom category creation state for Check-in Modal
  const [isCheckInAddingCategory, setIsCheckInAddingCategory] = useState(false);
  const [checkInNewCatName, setCheckInNewCatName] = useState('');
  const [checkInNewCatIcon, setCheckInNewCatIcon] = useState('•');

  // Section 1.4: Past-Time / Unplanned Time Log State (Slice 2 Create + Edit)
  const [isUnplannedModalOpen, setIsUnplannedModalOpen] = useState<boolean>(false);
  const [editingPastLogId, setEditingPastLogId] = useState<string | null>(null);
  const [unplannedPrecision, setUnplannedPrecision] = useState<PastTimePrecision>('approximate');
  const [unplannedPeriod, setUnplannedPeriod] = useState<PastTimePeriod>('anytime');
  const [unplannedStartTime, setUnplannedStartTime] = useState<string>('');
  const [unplannedEndTime, setUnplannedEndTime] = useState<string>('');
  const [unplannedDurationMinutes, setUnplannedDurationMinutes] = useState<number>(30);
  const [unplannedTitle, setUnplannedTitle] = useState<string>('');
  const [unplannedCategory, setUnplannedCategory] = useState<string>('admin');
  const [unplannedOrigin, setUnplannedOrigin] = useState<PastTimeOrigin>('unscheduled');
  const [unplannedLinkedBlockId, setUnplannedLinkedBlockId] = useState<string>('');
  const [unplannedLinkedTaskId, setUnplannedLinkedTaskId] = useState<string>('');
  const [unplannedWhatWasDone, setUnplannedWhatWasDone] = useState<string>('');
  const [unplannedOutcome, setUnplannedOutcome] = useState<PastTimeOutcome>('completed');
  const [unplannedPartialPercent, setUnplannedPartialPercent] = useState<string>('');
  const [unplannedInterrupted, setUnplannedInterrupted] = useState<boolean>(false);
  const [unplannedFrictionTags, setUnplannedFrictionTags] = useState<string[]>([]);
  const [unplannedFrictionReason, setUnplannedFrictionReason] = useState<string>('');
  const [unplannedNextAdjustment, setUnplannedNextAdjustment] = useState<string>('');
  const [unplannedEnergyBefore, setUnplannedEnergyBefore] = useState<EnergyCheckInLevel | ''>('');
  const [unplannedEnergyAfter, setUnplannedEnergyAfter] = useState<EnergyCheckInLevel | ''>('');
  const [unplannedNotes, setUnplannedNotes] = useState<string>('');
  const [unplannedValidationError, setUnplannedValidationError] = useState<string | null>(null);
  const lastPastSubmitRef = useRef<{ key: string; at: number } | null>(null);

  // Unified Plan Edit Sheet state for Wave / Dial
  const [isPlanEditSheetOpen, setIsPlanEditSheetOpen] = useState(false);
  const [planSheetBlock, setPlanSheetBlock] = useState<TimeBlockTask | null>(null);
  const [planSheetPresetStart, setPlanSheetPresetStart] = useState('09:00');
  const [planSheetPresetDuration, setPlanSheetPresetDuration] = useState(25);

  // Section 1.5: Whole-Session / Day Reflection Note State connected to Journal
  const [wholeDayNoteInput, setWholeDayNoteInput] = useState<string>('');
  const [isWholeSessionNoteSaved, setIsWholeSessionNoteSaved] = useState<boolean>(false);

  // New custom category form
  const [newCatName, setNewCatName] = useState('');
  const [newCatIcon, setNewCatIcon] = useState('•');
  const [newCatColor, setNewCatColor] = useState('var(--ember)');

  // Assign slot modal for mobile
  const [assigningTask, setAssigningTask] = useState<TimeBlockTask | null>(null);

  // BQ-010: Agenda and Backlog filtering state
  const [agendaSearchQuery, setAgendaSearchQuery] = useState('');
  const [agendaStatusFilter, setAgendaStatusFilter] = useState<'all' | 'pending' | 'completed'>('all');
  const [backlogCategoryFilter, setBacklogCategoryFilter] = useState<string>('all');

  // BQ-011: Interactive Focus Session Sprint Modal State
  const [focusModalOpen, setFocusModalOpen] = useState(false);
  const [focusTargetTask, setFocusTargetTask] = useState<TimeBlockTask | null>(null);

  const handleStartFocus = (task: TimeBlockTask) => {
    soundManager.playChime('click');
    if (!activeTimeBlockTimer) {
      startPersistedTimer({
        blockId: task.id,
        title: task.title,
        category: task.category,
        targetMinutes: task.actualDurationMinutes || task.estimatedDurationMinutes || 25,
        variant: task.activeScopeVariant || 'standard'
      });
    }
    setFocusTargetTask(task);
    setFocusModalOpen(true);
  };

  const handleFocusComplete = (
    _taskId: string,
    _outcome: FocusSessionOutcome,
    _notes: string,
    _elapsedMinutes?: number
  ) => {
    setFocusModalOpen(false);
    setFocusTargetTask(null);
  };

  // BQ-024: Planned vs Actual Task Inspector Modal State
  const [inspectingTask, setInspectingTask] = useState<TimeBlockTask | null>(null);
  const [inspectActualDuration, setInspectActualDuration] = useState<number>(30);
  const [inspectOutcome, setInspectOutcome] = useState<TimeBlockExecutionOutcome>('completed');
  const [inspectNotes, setInspectNotes] = useState<string>('');
  const [inspectReplacedBy, setInspectReplacedBy] = useState<string>('');
  const [inspectBlockedBy, setInspectBlockedBy] = useState<string>('');

  const openTaskInspector = (task: TimeBlockTask) => {
    soundManager.playChime('click');
    setInspectingTask(task);
    setInspectActualDuration(task.actualDurationMinutes ?? task.estimatedDurationMinutes ?? 30);
    setInspectOutcome(task.outcome || (task.completed ? 'completed' : 'not_started'));
    setInspectNotes(task.actualNotes || task.notes || '');
    setInspectReplacedBy(task.replacedByActivity || '');
    setInspectBlockedBy(task.blockedBy || '');
  };

  const handleSaveInspectorOutcome = () => {
    if (!inspectingTask) return;
    soundManager.playChime('success');
    setState(prev => ({
      ...prev,
      tasks: prev.tasks.map(t => {
        if (t.id === inspectingTask.id) {
          const isDone = inspectOutcome === 'completed' || inspectOutcome === 'partly_done';
          return {
            ...t,
            actualDurationMinutes: inspectActualDuration,
            outcome: inspectOutcome,
            actualNotes: inspectNotes,
            replacedByActivity: inspectOutcome === 'replaced' ? inspectReplacedBy : undefined,
            blockedBy: inspectOutcome === 'blocked' ? inspectBlockedBy : undefined,
            completed: isDone,
            completedAt: isDone ? (t.completedAt || new Date().toISOString()) : null
          };
        }
        return t;
      })
    }));
    showToast(`Execution record saved for "${inspectingTask.title}"`);
    setInspectingTask(null);
  };

  // Settings for customizable time range
  const currentSettings: TimeBlockingSettings = useMemo(() => {
    return state.settings || { startHour: 6, endHour: 23, slotInterval: 60 };
  }, [state.settings]);

  // Current minute tracker for real-time live elapsed visual block
  const [currentMinutes, setCurrentMinutes] = useState<number>(() => {
    const now = new Date();
    return now.getHours() * 60 + now.getMinutes();
  });

  const fileInputRef = useRef<HTMLInputElement>(null);

  // Update current time indicator every minute
  useEffect(() => {
    const timer = setInterval(() => {
      const now = new Date();
      setCurrentMinutes(now.getHours() * 60 + now.getMinutes());
    }, 60000);
    return () => clearInterval(timer);
  }, []);

  // Auto-save on state change to AppContext state (UX-02 Schema v22 unified storage)
  useEffect(() => {
    updateTimeBlocks(state.tasks);
    setAppState(prev => syncTimeBlockingToAppState(state, prev));
    try {
      if (typeof window !== 'undefined' && window.localStorage) {
        window.localStorage.removeItem('sch_timeblocking_v1');
      }
    } catch {
      // safe fallback in test environments
    }
  }, [state, setAppState, updateTimeBlocks]);

  // Reconcile external task updates triggered by AppContext persisted timer transitions
  const timerSyncSignature = activeTimeBlockTimer
    ? `${activeTimeBlockTimer.sessionId}|${activeTimeBlockTimer.phase}|${activeTimeBlockTimer.activeVariant}|${activeTimeBlockTimer.targetWorkSeconds}`
    : 'none';
  const prevTimerSyncSigRef = useRef(timerSyncSignature);
  useEffect(() => {
    if (prevTimerSyncSigRef.current === timerSyncSignature) return;
    prevTimerSyncSigRef.current = timerSyncSignature;
    const external = syncTimeBlockingFromAppState(appState);
    setState(prev => ({
      ...prev,
      tasks: external.tasks
    }));
  }, [timerSyncSignature, appState]);

  const categoriesMap = useMemo(() => {
    const map = new Map<string, CategoryTag>();
    state.categories.forEach(c => map.set(c.id, c));
    return map;
  }, [state.categories]);

  const planCanvasMode: PlanCanvasMode = currentSettings.preferredCanvasMode || 'wave';

  const waveProjection = useMemo(() => {
    const catRecord: Record<string, CategoryTag> = {};
    state.categories.forEach(c => {
      catRecord[c.id] = c;
    });
    return buildWaveAndDialProjection(state.tasks, selectedDate, {
      todayStr: getTodayStr(),
      nowMinutes: systemClockMinutes,
      lowEnergyMode: isLowEnergy,
      settings: currentSettings,
      categoryMap: catRecord
    });
  }, [state.tasks, state.categories, selectedDate, systemClockMinutes, isLowEnergy, currentSettings]);

  const futureHorizonDates = useMemo(() => {
    const todayStr = getTodayStr();
    return [0, 1, 2, 3].map(offset => {
      const dateStr = DateUtils.addDays(todayStr, offset);
      const label =
        offset === 0
          ? 'Today'
          : offset === 1
          ? 'Tomorrow'
          : parseDateISO(dateStr).toLocaleDateString(undefined, { weekday: 'short', day: 'numeric' });
      return { dateStr, label, offset };
    });
  }, [selectedDate]);

  const selectedDateObj = useMemo(() => parseDateISO(selectedDate), [selectedDate]);

  // Generated customizable hourly slots (e.g. 6:00 to 23:00, or customized start/end hour)
  const dynamicHourlySlots = useMemo(() => {
    return generateCustomSlots(
      currentSettings.startHour,
      currentSettings.endHour,
      currentSettings.slotInterval
    );
  }, [currentSettings]);

  // Tasks for current selected date - ALWAYS canonically sorted by start time
  const selectedDateTasks = useMemo(() => {
    let raw = state.tasks.filter(t => t.date === selectedDate);
    if (selectedCategoryFilter !== 'all') {
      raw = raw.filter(t => t.category === selectedCategoryFilter || t.tags?.includes(selectedCategoryFilter));
    }
    // Strict chronological sort by start timestamp
    return sortTimeBlockTasksChronologically(raw);
  }, [state.tasks, selectedDate, selectedCategoryFilter, isSyncWithSystem, currentMinutes]);

  // Tasks scheduled on timeline - strictly preserves chronological order
  const timelineTasks = useMemo(() => {
    return sortTimeBlockTasksChronologically(selectedDateTasks.filter(t => t.inTimeline));
  }, [selectedDateTasks]);

  // Section 1.2: Mandatory Pending End-of-Block Check-Ins (retained across restarts)
  const pendingCheckInTasks = useMemo(() => {
    const isToday = selectedDate === getTodayStr();
    return timelineTasks.filter(t => {
      if (t.checkInStatus === 'completed') return false;
      const startM = parseTimeMinutes(t.scheduledTime || '09:00');
      const dur = t.estimatedDurationMinutes || 30;
      const endM = t.plannedEndTime ? parseTimeMinutes(t.plannedEndTime) : startM + dur;
      if (isToday) {
        return currentMinutes >= endM;
      }
      return selectedDate < getTodayStr();
    });
  }, [timelineTasks, selectedDate, currentMinutes]);

  // Section 1.4: Unplanned Time Logs for selected date
  const selectedDateUnplannedLogs = useMemo(() => {
    return (state.unplannedTimeLogs || []).filter(u => u.date === selectedDate);
  }, [state.unplannedTimeLogs, selectedDate]);

  const currentDayUnplannedLogs = selectedDateUnplannedLogs;

  const totalUnplannedMinutes = useMemo(() => {
    return selectedDateUnplannedLogs.reduce((acc, u) => acc + (u.durationMinutes || 0), 0);
  }, [selectedDateUnplannedLogs]);

  const totalUnplannedHours = (totalUnplannedMinutes / 60).toFixed(1);

  // Section 1.5: Whole-Session / Day Reflection Note sync with Journal
  useEffect(() => {
    const existingDaySession = state.daySessions?.[selectedDate]?.wholeSessionNote;
    const existingJournalEntry = appState.jr.find(
      j => j.timeBlockingSessionDate === selectedDate || j.d === selectedDate
    );
    setWholeDayNoteInput(existingDaySession || existingJournalEntry?.t || '');
    setIsWholeSessionNoteSaved(false);
  }, [selectedDate, state.daySessions, appState.jr]);

  // Unscheduled tasks for task pool
  const poolTasks = useMemo(() => {
    return selectedDateTasks.filter(t => !t.inTimeline);
  }, [selectedDateTasks]);

  // Group timeline tasks by scheduled hourly slot with chronological ordering in each slot
  const tasksBySlot = useMemo(() => {
    const map: Record<string, TimeBlockTask[]> = {};
    dynamicHourlySlots.forEach(slot => {
      map[slot] = [];
    });
    timelineTasks.forEach(task => {
      // Find matching hour slot with strict 2-digit zero-padding (e.g. '09:00', '12:00')
      const rawHour = parseInt((task.scheduledTime || '09:00').split(':')[0], 10);
      const paddedHour = `${String(rawHour).padStart(2, '0')}:00`;
      const targetSlot = map[paddedHour] !== undefined ? paddedHour : dynamicHourlySlots[0];
      if (!map[targetSlot]) {
        map[targetSlot] = [];
      }
      map[targetSlot].push(task);
    });

    // Sort every slot's tasks strictly chronologically by start minute
    Object.keys(map).forEach(slotKey => {
      map[slotKey] = sortTimeBlockTasksChronologically(map[slotKey]);
    });

    return map;
  }, [timelineTasks, dynamicHourlySlots]);

  // Daily Metrics
  const metrics = useMemo(() => {
    return computeDailyTimeMetrics(state.tasks, selectedDate);
  }, [state.tasks, selectedDate]);

  // BQ-009: Compute unscheduled time gaps for Day Timeline
  const dayGaps = useMemo(() => {
    return findTimelineGaps(
      (appState.connectedTimeBlocks || []).filter(b => b.date === selectedDate),
      currentSettings.startHour,
      currentSettings.endHour
    );
  }, [appState.connectedTimeBlocks, selectedDate, currentSettings]);

  // Helper: Get tasks for a specific date - ALWAYS strictly chronologically sorted by minute
  const getTasksForDate = (dateStr: string) => {
    return sortTimeBlockTasksChronologically(
      state.tasks.filter(t => t.date === dateStr && t.inTimeline)
    );
  };



  // Navigation handlers
  const handleJumpToday = () => {
    soundManager.playChime('click');
    setSelectedDate(getTodayStr());
  };

  const handleNavigateDate = (direction: 'prev' | 'next') => {
    soundManager.playChime('click');
    const d = new Date(selectedDateObj);
    const step = direction === 'next' ? 1 : -1;
    d.setDate(d.getDate() + step);
    setSelectedDate(formatDateISO(d));
  };

  // Task Completion & Two-Way Auto-Registration
  const handleToggleTaskCompletion = (task: TimeBlockTask) => {
    soundManager.playChime(task.completed ? 'click' : 'success');
    const willBeCompleted = !task.completed;
    const nowIso = new Date().toISOString();

    setState(prev => {
      const updatedTasks = prev.tasks.map(t => {
        if (t.id !== task.id) return t;

        // Auto-Registration: If completing an unscheduled task from Task Pool, place into active timeline slot
        if (willBeCompleted && !t.inTimeline) {
          const currentSlot = getCurrentTimeSlot();
          return {
            ...t,
            completed: true,
            completedAt: nowIso,
            inTimeline: true,
            scheduledTime: currentSlot,
            date: selectedDate
          };
        }

        return {
          ...t,
          completed: willBeCompleted,
          completedAt: willBeCompleted ? nowIso : null
        };
      });

      // B1: Automatic Buffer Zone
      if (
        willBeCompleted &&
        prev.autoBufferEnabled &&
        task.category === 'deep-work' &&
        task.estimatedDurationMinutes >= 45 &&
        !task.isBuffer
      ) {
        const nextSlotHour = parseInt((task.scheduledTime || '10:00').split(':')[0], 10) + 1;
        const bufferSlot = `${String(Math.min(23, nextSlotHour)).padStart(2, '0')}:00`;
        const hasBufferAlready = updatedTasks.some(
          t => t.date === task.date && t.scheduledTime === bufferSlot && t.isBuffer
        );

        if (!hasBufferAlready) {
          updatedTasks.push({
            id: `buffer_${Date.now()}`,
            title: 'Active Recovery Buffer (Hydrate & Somatic Breath)',
            category: 'buffer',
            estimatedDurationMinutes: 15,
            actualDurationMinutes: 15,
            scheduledTime: bufferSlot,
            date: task.date,
            completed: false,
            inTimeline: true,
            isBuffer: true
          });
          sendCheckpointNotification(
            'Buffer Zone Inserted',
            'Take 15 minutes of Active Recovery before your next push.'
          );
        }
      }

      return { ...prev, tasks: updatedTasks };
    });

    if (willBeCompleted) {
      awardXp(15, `Completed time block: ${task.title}`);
      awardCoins(5);
      showToast(`Completed "${task.title}" (+15 XP, +5 coins)`);
    } else {
      showToast(`Reopened "${task.title}"`);
    }
  };

  // Duration adjustments
  const handleAdjustDuration = (taskId: string, deltaMinutes: number) => {
    soundManager.playChime('click');
    setState(prev => ({
      ...prev,
      tasks: prev.tasks.map(t => {
        if (t.id !== taskId) return t;
        const currentMins = t.actualDurationMinutes || t.estimatedDurationMinutes || 30;
        const nextMins = Math.max(15, Math.min(240, currentMins + deltaMinutes));
        return {
          ...t,
          actualDurationMinutes: nextMins
        };
      })
    }));
  };

  const handleSetDuration = (taskId: string, exactMinutes: number) => {
    soundManager.playChime('click');
    setState(prev => ({
      ...prev,
      tasks: prev.tasks.map(t => {
        if (t.id !== taskId) return t;
        return {
          ...t,
          actualDurationMinutes: exactMinutes
        };
      })
    }));
  };

  // Move task to slot & date
  const handleMoveTaskToSlot = (taskId: string, slot: string, targetDate?: string) => {
    soundManager.playChime('click');
    setState(prev => ({
      ...prev,
      tasks: prev.tasks.map(t => {
        if (t.id !== taskId) return t;
        return {
          ...t,
          scheduledTime: slot,
          date: targetDate || t.date || selectedDate,
          inTimeline: true
        };
      })
    }));
    setAssigningTask(null);
  };

  // Send back to unscheduled pool
  const handleSendToPool = (taskId: string) => {
    soundManager.playChime('click');
    setState(prev => ({
      ...prev,
      tasks: prev.tasks.map(t => {
        if (t.id !== taskId) return t;
        return {
          ...t,
          scheduledTime: '',
          inTimeline: false
        };
      })
    }));
  };

  // Delete task
  const handleDeleteTask = (taskId: string) => {
    soundManager.playChime('click');
    setState(prev => ({
      ...prev,
      tasks: prev.tasks.filter(t => t.id !== taskId)
    }));
    setAppState(prev => ({
      ...prev,
      connectedTimeBlocks: (prev.connectedTimeBlocks || []).filter(b => b.id !== taskId),
      connectedTasks: (prev.connectedTasks || []).filter(t => t.id !== taskId)
    }));
    showToast('Task removed from schedule and pool');
  };

  // Open custom time editor modal
  const openEditCustomTimeModal = (task: TimeBlockTask) => {
    soundManager.playChime('click');
    setEditingTask(task);
    setEditTaskTitle(task.title);
    setEditTaskStartTime(task.scheduledTime || '09:00');
    setEditTaskDuration(task.actualDurationMinutes || task.estimatedDurationMinutes || 30);
    setEditTaskCategory(task.category);
    setEditTaskHardAlarm(Boolean(task.hardAlarmEnabled));
    setIsEditCustomTimeOpen(true);
  };

  // Save custom time edits
  const handleSaveCustomTime = (e: React.FormEvent) => {
    e.preventDefault();
    if (!editingTask) return;
    soundManager.playChime('success');

    const plannedEnd = calculateEndTime(editTaskStartTime, editTaskDuration);

    setState(prev => {
      let updatedTasks = prev.tasks.map(t => {
        if (t.id !== editingTask.id) return t;
        return {
          ...t,
          title: editTaskTitle.trim() || t.title,
          scheduledTime: editTaskStartTime,
          plannedEndTime: plannedEnd,
          estimatedDurationMinutes: editTaskDuration,
          actualDurationMinutes: editTaskDuration,
          category: editTaskCategory,
          hardAlarmEnabled: editTaskHardAlarm,
          inTimeline: true
        };
      });

      // If this block belongs to a consecutive range, recalculate subsequent blocks
      if (editingTask.parentRangeId) {
        const series = updatedTasks.filter(t => t.parentRangeId === editingTask.parentRangeId);
        const recalced = recalculateConsecutiveBlockSeries(series);
        const recalcedMap = new Map(recalced.map(r => [r.id, r]));
        updatedTasks = updatedTasks.map(t => recalcedMap.get(t.id) || t);
      }

      return {
        ...prev,
        tasks: updatedTasks
      };
    });

    setIsEditCustomTimeOpen(false);
    setEditingTask(null);
  };

  // Helper: create custom category inline from Add Task modal
  const handleCreateCategoryInline = () => {
    if (!inlineCategoryName.trim()) return;
    const { state: updatedState, category: newCat } = addCustomCategory(state, {
      name: inlineCategoryName.trim(),
      icon: inlineCategoryIcon || '•'
    });
    setState(updatedState);
    setNewTaskCategory(newCat.id);
    setInlineCategoryName('');
    setIsAddingCategoryInline(false);
    soundManager.playChime('success');
    showToast(`Created category "${newCat.name}"`);
  };

  // Helper: create custom category inline from Check-in modal
  const handleCheckInCreateCategoryInline = () => {
    if (!checkInNewCatName.trim()) return;
    const { state: updatedState, category: newCat } = addCustomCategory(state, {
      name: checkInNewCatName.trim(),
      icon: checkInNewCatIcon || '•'
    });
    setState(updatedState);
    setCheckInActualCategory(newCat.id);
    setCheckInNewCatName('');
    setIsCheckInAddingCategory(false);
    soundManager.playChime('success');
    showToast(`Created category "${newCat.name}"`);
  };

  // Create new task with exact minute preservation & canonical chronological ordering
  const handleCreateTask = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newTaskTitle.trim()) return;
    soundManager.playChime('success');

    const isScheduled = !newTaskIsPool && Boolean(newTaskSlot);
    const plannedEnd = isScheduled
      ? (newTaskEndTime || calculateEndTime(newTaskSlot, newTaskDuration))
      : undefined;

    const newTask: TimeBlockTask = {
      id: `task_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
      title: newTaskTitle.trim(),
      category: newTaskCategory,
      estimatedDurationMinutes: newTaskDuration,
      actualDurationMinutes: newTaskDuration,
      scheduledTime: isScheduled ? newTaskSlot : '',
      plannedEndTime: plannedEnd,
      date: newTaskDate,
      completed: false,
      inTimeline: isScheduled,
      reminderEnabled: newTaskReminderEnabled,
      normalCheckInRequired: true,
      hardAlarmEnabled: newTaskHardAlarm,
      checkInStatus: 'pending'
    };

    setState(prev => {
      const nextTasks = sortTimeBlockTasksChronologically([newTask, ...prev.tasks]);
      const nextState: TimeBlockingState = {
        ...prev,
        tasks: nextTasks
      };
      saveTimeBlockingState(nextState);
      return nextState;
    });

    setNewTaskTitle('');
    setNewTaskHardAlarm(false);
    setIsNewTaskModalOpen(false);
    showToast(`Created block "${newTask.title}" (${newTaskSlot || 'Unscheduled'})`);
  };

  // Section 1.1: Save Consecutive Block Range
  const handleSaveConsecutiveSeries = (e: React.FormEvent) => {
    e.preventDefault();
    if (splitSegments.length === 0) return;
    soundManager.playChime('success');

    const parentRangeId = `range_${Date.now()}`;
    const newBlocks = createConsecutiveBlockSeries(
      parentRangeId,
      splitRangeStartTime,
      selectedDate,
      splitSegments
    );

    setState(prev => {
      const nextTasks = sortTimeBlockTasksChronologically([...newBlocks, ...prev.tasks]);
      const nextState: TimeBlockingState = {
        ...prev,
        tasks: nextTasks
      };
      saveTimeBlockingState(nextState);
      return nextState;
    });

    const totalMins = splitSegments.reduce((acc, s) => acc + s.durationMinutes, 0);
    const endT = calculateEndTime(splitRangeStartTime, totalMins);
    awardXp(25, 'Created consecutive block schedule');
    showToast(`Created ${newBlocks.length} consecutive blocks (${splitRangeStartTime} – ${endT}, ${totalMins}m total)`);
    setIsConsecutiveSplitOpen(false);
  };

  // Section 1.2: Open Check-In Modal for specific block
  const openBlockCheckInModal = (task: TimeBlockTask) => {
    soundManager.playChime('click');
    setCheckInModalTask(task);
    setCheckInOutcome(task.outcome || (task.completed ? 'completed' : 'not_started'));
    setCheckInActualActivity(task.actualActivity || task.title);
    setCheckInActualCategory(task.actualCategory || task.category);
    setCheckInActualMinutes(task.actualDurationMinutes || task.estimatedDurationMinutes || 30);
    setCheckInNotes(task.actualNotes || task.notes || '');
    setCheckInContextReason(task.contextReason || '');
    setIsCheckInAddingCategory(false);
  };

  // Section 1.2: Save Block Check-In (Strict separation of Planned vs Actual)
  const handleSaveBlockCheckIn = () => {
    if (!checkInModalTask) return;
    soundManager.playChime('success');

    const isDone = checkInOutcome === 'completed' || checkInOutcome === 'partly_done';
    const actualEnd = calculateEndTime(checkInModalTask.scheduledTime || '09:00', checkInActualMinutes);

    setState(prev => {
      const updatedTasks = prev.tasks.map(t => {
        if (t.id === checkInModalTask.id) {
          return {
            ...t,
            completed: isDone,
            completedAt: isDone ? (t.completedAt || new Date().toISOString()) : null,
            outcome: checkInOutcome,
            actualActivity: checkInActualActivity.trim() || t.title,
            actualCategory: checkInActualCategory || t.category,
            actualDurationMinutes: checkInActualMinutes,
            actualStartTime: t.actualStartTime || t.scheduledTime,
            actualEndTime: actualEnd,
            actualNotes: checkInNotes.trim(),
            contextReason: checkInContextReason.trim(),
            checkInStatus: 'completed' as const,
            checkInCompletedAt: new Date().toISOString()
          };
        }
        return t;
      });

      const nextState: TimeBlockingState = {
        ...prev,
        tasks: updatedTasks
      };
      saveTimeBlockingState(nextState);
      return nextState;
    });

    awardXp(20, 'End-of-block accountability check-in recorded');
    awardCoins(2);
    showToast(`Check-in recorded for "${checkInModalTask.title}" (+20 XP, +2 coins)`);
    setCheckInModalTask(null);
  };

  // Section 1.3: Toggle Hard Alarm on Block
  const handleToggleHardAlarm = (taskOrId: TimeBlockTask | string) => {
    soundManager.playChime('click');
    const taskId = typeof taskOrId === 'string' ? taskOrId : taskOrId.id;
    const task = state.tasks.find(t => t.id === taskId);
    if (!task) return;
    const nextVal = !task.hardAlarmEnabled;
    setState(prev => ({
      ...prev,
      tasks: prev.tasks.map(t => t.id === taskId ? { ...t, hardAlarmEnabled: nextVal } : t)
    }));
    showToast(nextVal ? `Hard Alarm active for "${task.title}"` : `Chime only for "${task.title}"`);
  };

  const openCreatePastTimeModal = (prelinkedBlock?: TimeBlockTask) => {
    setEditingPastLogId(null);
    setUnplannedValidationError(null);
    if (prelinkedBlock) {
      setUnplannedTitle(prelinkedBlock.title);
      setUnplannedCategory(prelinkedBlock.category || 'admin');
      setUnplannedPrecision('approximate');
      setUnplannedPeriod('anytime');
      setUnplannedStartTime(isValidHHMM(prelinkedBlock.scheduledTime) ? prelinkedBlock.scheduledTime : '');
      setUnplannedEndTime(
        prelinkedBlock.plannedEndTime && isValidHHMM(prelinkedBlock.plannedEndTime)
          ? prelinkedBlock.plannedEndTime
          : ''
      );
      setUnplannedDurationMinutes(Math.min(1440, Math.max(5, prelinkedBlock.estimatedDurationMinutes || 30)));
      setUnplannedOrigin('planned');
      setUnplannedLinkedBlockId(prelinkedBlock.id);
      setUnplannedLinkedTaskId('');
    } else {
      setUnplannedTitle('');
      setUnplannedCategory('admin');
      setUnplannedPrecision('approximate');
      setUnplannedPeriod('anytime');
      setUnplannedStartTime('');
      setUnplannedEndTime('');
      setUnplannedDurationMinutes(30);
      setUnplannedOrigin('unscheduled');
      setUnplannedLinkedBlockId('');
      setUnplannedLinkedTaskId('');
    }
    setUnplannedWhatWasDone('');
    setUnplannedOutcome('completed');
    setUnplannedPartialPercent('');
    setUnplannedInterrupted(false);
    setUnplannedFrictionTags([]);
    setUnplannedFrictionReason('');
    setUnplannedNextAdjustment('');
    setUnplannedEnergyBefore('');
    setUnplannedEnergyAfter('');
    setUnplannedNotes('');
    setIsUnplannedModalOpen(true);
  };

  const openEditPastTimeModal = (rawLog: UnplannedTimeLog) => {
    const log = normalizePastTimeLog(rawLog, selectedDate);
    setEditingPastLogId(log.id);
    setUnplannedValidationError(null);
    setUnplannedTitle(log.title);
    setUnplannedCategory(log.category || 'admin');
    setUnplannedPrecision(log.timePrecision || 'approximate');
    setUnplannedPeriod(log.timePeriod || 'anytime');
    setUnplannedStartTime(isValidHHMM(log.startTime) ? log.startTime : '');
    setUnplannedEndTime(isValidHHMM(log.endTime) ? log.endTime : '');
    setUnplannedDurationMinutes(Math.min(1440, Math.max(5, log.durationMinutes || 30)));
    setUnplannedOrigin(log.origin || 'unscheduled');
    setUnplannedLinkedBlockId(log.linkedBlockId || '');
    setUnplannedLinkedTaskId(log.linkedTaskId || '');
    setUnplannedWhatWasDone(log.whatWasDone || '');
    setUnplannedOutcome(log.outcome || 'completed');
    setUnplannedPartialPercent(
      log.partialCompletionPercent !== undefined ? String(log.partialCompletionPercent) : ''
    );
    setUnplannedInterrupted(Boolean(log.interrupted));
    setUnplannedFrictionTags(log.frictionTags || []);
    setUnplannedFrictionReason(log.frictionReason || '');
    setUnplannedNextAdjustment(log.nextAdjustment || '');
    setUnplannedEnergyBefore(log.energyBefore || '');
    setUnplannedEnergyAfter(log.energyAfter || '');
    setUnplannedNotes(log.notes || '');
    setIsUnplannedModalOpen(true);
  };

  // Section 1.4: Save Past-Time / Unplanned Time Log (non-destructive, Slice 2)
  const handleSaveUnplannedTime = (e?: React.FormEvent) => {
    if (e && typeof e.preventDefault === 'function') e.preventDefault();
    const partialNum =
      unplannedPartialPercent.trim().length > 0 ? Number(unplannedPartialPercent.trim()) : undefined;

    const draft: PastTimeLogDraft = {
      existingLogId: editingPastLogId || undefined,
      date: selectedDate,
      title: unplannedTitle,
      category: unplannedCategory,
      timePrecision: unplannedPrecision,
      startTime: unplannedPrecision === 'exact' ? unplannedStartTime : '',
      endTime: unplannedPrecision === 'exact' ? unplannedEndTime : '',
      timePeriod: unplannedPrecision === 'approximate' ? unplannedPeriod : 'anytime',
      durationMinutes: unplannedDurationMinutes,
      origin: unplannedOrigin,
      linkedBlockId: unplannedOrigin === 'planned' ? unplannedLinkedBlockId || undefined : undefined,
      linkedTaskId: unplannedOrigin === 'existing_task' ? unplannedLinkedTaskId || undefined : undefined,
      whatWasDone: unplannedWhatWasDone.trim() || undefined,
      outcome: unplannedOutcome,
      partialCompletionPercent:
        (unplannedOutcome === 'partly_done' || unplannedOutcome === 'interrupted') &&
        partialNum !== undefined &&
        !Number.isNaN(partialNum)
          ? partialNum
          : undefined,
      interrupted: unplannedInterrupted,
      frictionTags: unplannedFrictionTags,
      frictionReason: unplannedFrictionReason.trim() || undefined,
      nextAdjustment: unplannedNextAdjustment.trim() || undefined,
      energyBefore: unplannedEnergyBefore || undefined,
      energyAfter: unplannedEnergyAfter || undefined,
      notes: unplannedNotes.trim() || undefined
    };

    const err = validatePastTimeLogDraft(draft);
    if (err) {
      setUnplannedValidationError(err);
      return;
    }

    const nowMs = Date.now();
    const submitKey = [
      draft.existingLogId || 'new',
      draft.date,
      draft.title.trim().toLowerCase(),
      draft.timePrecision,
      draft.startTime.trim(),
      draft.endTime.trim(),
      String(draft.durationMinutes),
      draft.origin,
      draft.linkedBlockId || '',
      draft.linkedTaskId || '',
      draft.outcome
    ].join('|');

    if (
      !draft.existingLogId &&
      lastPastSubmitRef.current &&
      lastPastSubmitRef.current.key === submitKey &&
      nowMs - lastPastSubmitRef.current.at < 900
    ) {
      return;
    }
    lastPastSubmitRef.current = { key: submitKey, at: nowMs };

    soundManager.playChime('success');
    const nowIso = new Date(nowMs).toISOString();

    setState(prev => {
      const { logs } = upsertPastTimeLog(
        prev.unplannedTimeLogs || [],
        draft,
        prev.tasks,
        getTodayStr(),
        nowIso,
        nowMs
      );
      return {
        ...prev,
        unplannedTimeLogs: logs
      };
    });

    if (!editingPastLogId) {
      awardXp(15, 'Recorded past time log');
    }
    showToast(
      editingPastLogId
        ? `Updated past time log (${unplannedTitle.trim()})`
        : `Recorded ${unplannedDurationMinutes}m of past time (${unplannedTitle.trim()})`
    );
    setUnplannedValidationError(null);
    setEditingPastLogId(null);
    setIsUnplannedModalOpen(false);
  };

  const handleDeleteUnplannedTime = (id: string) => {
    soundManager.playChime('click');
    setState(prev => ({
      ...prev,
      unplannedTimeLogs: (prev.unplannedTimeLogs || []).filter(u => u.id !== id)
    }));
    showToast('Past time record removed');
  };

  // Section 1.5: Save Whole-Session / Day Reflection Note connected to Journal
  const handleSaveWholeDaySessionNote = () => {
    if (!wholeDayNoteInput.trim()) return;
    soundManager.playChime('success');

    const updatedDaySessions = {
      ...(state.daySessions || {}),
      [selectedDate]: {
        date: selectedDate,
        wholeSessionNote: wholeDayNoteInput.trim(),
        updatedAt: new Date().toISOString()
      }
    };

    setState(prev => ({
      ...prev,
      daySessions: updatedDaySessions
    }));

    saveJournalEntry(
      wholeDayNoteInput.trim(),
      3, // Good mood
      ['time-blocking', 'daily-reflection'],
      { date: selectedDate, timeBlockingSessionDate: selectedDate }
    );

    setIsWholeSessionNoteSaved(true);
    showToast(`Whole-session note saved & synced to Journal for ${selectedDate} (+20 XP, +2 coins)`);
  };

  const handleSaveWholeSessionNote = handleSaveWholeDaySessionNote;

  // Save Schedule Range & Extended Settings (always preserve existing settings keys)
  const handleSaveScheduleSettings = (
    startH: number,
    endH: number,
    interval: 30 | 60,
    closeDrawer = true
  ) => {
    soundManager.playChime('success');
    setState(prev => ({
      ...prev,
      settings: {
        ...prev.settings,
        startHour: startH,
        endHour: endH,
        slotInterval: interval
      }
    }));
    if (closeDrawer) setIsScheduleSettingsOpen(false);
  };

  const handlePatchSettings = (patch: Partial<TimeBlockingSettings>) => {
    setState(prev => ({
      ...prev,
      settings: {
        ...(prev.settings || { startHour: 6, endHour: 23, slotInterval: 60 }),
        ...patch
      }
    }));
  };

  const handleCopyDayPlanToNext = () => {
    const targetDate = getTomorrowStr(selectedDate);
    soundManager.playChime('success');
    const result = copyDayPlan(state.tasks, selectedDate, targetDate, { includeCompleted: false });
    if (result.copiedCount === 0) {
      showToast(`Nothing new to copy from ${selectedDate} to ${targetDate}`);
      return;
    }
    setState(prev => ({ ...prev, tasks: result.tasks }));
    showToast(`Copied ${result.copiedCount} block(s) to ${targetDate}`);
  };

  const handleSavePlanSheet = (payload: {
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

    if (planSheetBlock) {
      setState(prev => ({
        ...prev,
        tasks: prev.tasks.map(t =>
          t.id === planSheetBlock.id
            ? {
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
                linkedEntityId: !payload.linkedSystemId && payload.linkedEntityId ? payload.linkedEntityId : undefined,
                linkedReminderId: payload.linkedReminderId || undefined,
                updatedAt: nowIso
              }
            : t
        )
      }));
      showToast(`Updated "${payload.title}"`);
    } else {
      const created: TimeBlockTask = {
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
        status: 'planned',
        completed: false,
        completedAt: null,
        notes: payload.notes.trim() || undefined,
        linkedSystemId: payload.linkedSystemId || undefined,
        linkedEntityId: !payload.linkedSystemId && payload.linkedEntityId ? payload.linkedEntityId : undefined,
        linkedReminderId: payload.linkedReminderId || undefined,
        createdAt: nowIso,
        updatedAt: nowIso
      };
      setState(prev => ({ ...prev, tasks: sortTimeBlockTasksChronologically([...prev.tasks, created]) }));
      awardXp(5, 'Created time block');
      showToast(`Created "${payload.title}"`);
    }
    setPlanSheetBlock(null);
    setIsPlanEditSheetOpen(false);
  };

  // Create custom category
  const handleCreateCategory = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newCatName.trim()) return;
    soundManager.playChime('success');

    const catId = `custom_${Date.now()}`;
    const newCat: CategoryTag = {
      id: catId,
      name: newCatName.trim(),
      colorClass: 'bg-[var(--surface-sunken)] text-[var(--ok)] border-[var(--line)]',
      icon: newCatIcon || '•',
      isCustom: true,
      hexColor: newCatColor
    };

    setState(prev => ({
      ...prev,
      categories: [...prev.categories, newCat]
    }));

    setNewCatName('');
    setIsTagModalOpen(false);
  };

  // Daily Shutdown & Rollover
  const handleCompleteShutdown = (notes: string) => {
    soundManager.playChime('success');
    const tomorrow = getTomorrowStr(selectedDate);
    let rolledCount = 0;

    const updatedTasks = state.tasks.map(t => {
      if (t.date === selectedDate && t.inTimeline && !t.completed) {
        rolledCount++;
        return {
          ...t,
          date: tomorrow,
          scheduledTime: '',
          inTimeline: false
        };
      }
      return t;
    });

    const report: DayShutdownReport = {
      date: selectedDate,
      completedHours: metrics.completedHours,
      estimatedHours: metrics.estimatedHours,
      focusScore: metrics.focusScore,
      completedTaskCount: metrics.completedTasks,
      totalTaskCount: metrics.totalTasks,
      rolledOverCount: rolledCount,
      notes,
      completedAt: new Date().toISOString()
    };

    setState(prev => ({
      ...prev,
      tasks: updatedTasks,
      shutdownReports: [report, ...prev.shutdownReports.filter(r => r.date !== selectedDate)]
    }));

    setIsShutdownModalOpen(false);
    sendCheckpointNotification(
      'Daily Shutdown Complete',
      `Focus Score: ${metrics.focusScore}% • ${rolledCount} task(s) rolled over to tomorrow.`
    );
  };

  // Drag and drop handlers
  const handleDragStart = (e: React.DragEvent, taskId: string) => {
    e.dataTransfer.setData('text/plain', taskId);
    setDraggedTaskId(taskId);
  };

  const handleDragOver = (e: React.DragEvent) => {
    e.preventDefault();
  };

  const handleDropOnSlot = (e: React.DragEvent, slot: string, targetDate: string) => {
    e.preventDefault();
    const taskId = e.dataTransfer.getData('text/plain') || draggedTaskId;
    if (taskId) {
      handleMoveTaskToSlot(taskId, slot, targetDate);
    }
    setDraggedTaskId(null);
  };

  const handleDropOnPool = (e: React.DragEvent) => {
    e.preventDefault();
    const taskId = e.dataTransfer.getData('text/plain') || draggedTaskId;
    if (taskId) {
      handleSendToPool(taskId);
    }
    setDraggedTaskId(null);
  };

  const handleAutoFitTask = (task: TimeBlockTask) => {
    const startH = state.settings?.startHour ?? 6;
    const endH = state.settings?.endHour ?? 23;
    const currentBlocks = state.tasks
      .filter(t => t.date === selectedDate && t.scheduledTime && t.inTimeline)
      .map(t => timeBlockTaskToConnectedTimeBlock(t));
    const slot = findNextFreeSlot(currentBlocks, task.estimatedDurationMinutes || 30, startH, endH);
    if (slot) {
      handleMoveTaskToSlot(task.id, slot.startTime, selectedDate);
      soundManager.playChime('success');
      showToast(`Auto-fitted "${task.title}" at ${slot.startTime}`);
    } else {
      soundManager.playChime('click');
      showToast('No free gap large enough on this day.');
    }
  };

  // JSON Export & Import
  const handleExportJson = () => {
    const json = exportTimeBlockingJson(state);
    const blob = new Blob([json], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `timeblocking-schedule-${selectedDate}.json`;
    a.click();
    URL.revokeObjectURL(url);
    soundManager.playChime('success');
  };

  const handleImportJsonFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = ev => {
      try {
        const content = ev.target?.result as string;
        const imported = importTimeBlockingJson(content);
        setState(imported);
        soundManager.playChime('success');
      } catch {
        showToast('Invalid JSON file format.');
      }
    };
    reader.readAsText(file);
  };

  const getCategoryTag = (catId: string) => {
    return (
      categoriesMap.get(catId) || {
        id: catId,
        name: catId,
        colorClass: 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]',
        icon: '•'
      }
    );
  };

  // Calculate current minute position in slot (0..59)
  const isToday = selectedDate === getTodayStr();
  const currentSlotStr = getCurrentTimeSlot();

  // Formatted date string for clean header display
  const formattedDateTitle = useMemo(() => {
    try {
      const parts = selectedDate.split('-');
      if (parts.length === 3) {
        const d = new Date(parseInt(parts[0], 10), parseInt(parts[1], 10) - 1, parseInt(parts[2], 10));
        return d.toLocaleDateString(undefined, { weekday: 'short', month: 'short', day: 'numeric' });
      }
      return selectedDate;
    } catch {
      return selectedDate;
    }
  }, [selectedDate]);

  // Semantic Ink & Ember category styling
  const getCategoryCardStyle = (categoryId: string) => {
    switch (categoryId) {
      case 'deep-work':
      case 'goals':
      case 'urgent':
        return {
          cardBg: 'bg-[var(--surface)]',
          borderColor: 'border-[var(--line)]',
          accentText: 'text-[var(--ember-text)]',
          tagBg: 'bg-[var(--ember-soft)] text-[var(--ember-text)] border-[var(--line)]',
          borderLeft: ''
        };
      case 'recovery':
      case 'fitness':
      case 'buffer':
        return {
          cardBg: 'bg-[var(--surface)]',
          borderColor: 'border-[var(--line)]',
          accentText: 'text-[var(--ok)]',
          tagBg: 'bg-[var(--surface-sunken)] text-[var(--ok)] border-[var(--line)]',
          borderLeft: ''
        };
      case 'personal':
      case 'routine':
      case 'wellness':
        return {
          cardBg: 'bg-[var(--surface)]',
          borderColor: 'border-[var(--line)]',
          accentText: 'text-[var(--warn)]',
          tagBg: 'bg-[var(--surface-sunken)] text-[var(--warn)] border-[var(--line)]',
          borderLeft: ''
        };
      case 'creative':
      case 'social':
        return {
          cardBg: 'bg-[var(--surface)]',
          borderColor: 'border-[var(--line)]',
          accentText: 'text-[var(--ember-text)]',
          tagBg: 'bg-[var(--surface-sunken)] text-[var(--ember-text)] border-[var(--line)]',
          borderLeft: ''
        };
      default:
        return {
          cardBg: 'bg-[var(--surface)]',
          borderColor: 'border-[var(--line)]',
          accentText: 'text-[var(--text)]',
          tagBg: 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]',
          borderLeft: ''
        };
    }
  };



  return (
    <div className="flex flex-col gap-4 w-full">
      {/* 1. View Controls & Date Stepper */}
      <div className="p-3 sm:p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        {/* Tier 1: Single-Row Scrollable View Switcher + Compact Tools/Sync */}
        <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-2">
          {/* Segmented View Switcher */}
          <div
            role="tablist"
            aria-label="Time blocking views"
            className="flex items-center gap-1 overflow-x-auto sm:flex-wrap scrollbar-none bg-[var(--surface-sunken)] p-1 rounded-lg border border-[var(--line)] max-w-full"
          >
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'now'}
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('now');
              }}
              className={`px-3 py-2 min-h-[44px] rounded-md text-xs font-medium transition-colors whitespace-nowrap shrink-0 flex items-center justify-center gap-1.5 ${
                activeTab === 'now'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <List className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Now</span>
            </button>

            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'plan'}
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('plan');
              }}
              className={`px-3 py-2 min-h-[44px] rounded-md text-xs font-medium transition-colors whitespace-nowrap shrink-0 flex items-center justify-center gap-1.5 ${
                activeTab === 'plan'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <CalendarIcon className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Plan</span>
            </button>

            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'review'}
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('review');
              }}
              className={`px-3 py-2 min-h-[44px] rounded-md text-xs font-medium transition-colors whitespace-nowrap shrink-0 flex items-center justify-center gap-1.5 ${
                activeTab === 'review'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <BarChart3 className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Review</span>
            </button>
          </div>

          {/* Action CTAs: Log past time + Tools Disclosure on Now tab; Sync + Add Block on Plan */}
          <div className="flex items-center justify-end gap-2 shrink-0">
            {activeTab === 'now' && (
              <>
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    openCreatePastTimeModal();
                  }}
                  className="px-3 py-2 min-h-[44px] rounded-lg text-xs font-medium flex items-center gap-1.5 transition-colors border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text)] hover:border-[var(--line-strong)] whitespace-nowrap"
                >
                  <Clock className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Log past time</span>
                </button>

                {!isLowEnergy && (
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setIsToolsDrawerOpen(prev => !prev);
                    }}
                    aria-expanded={isToolsDrawerOpen}
                    className={`px-3 py-2 min-h-[44px] rounded-lg text-xs font-medium flex items-center gap-1.5 transition-colors border whitespace-nowrap ${
                      isToolsDrawerOpen
                        ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                        : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                    }`}
                  >
                    <SlidersHorizontal className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Tools</span>
                  </button>
                )}
              </>
            )}

            {activeTab === 'plan' && (
              <>
                <button
                  type="button"
                  onClick={() => {
                    const nextState = !isSyncWithSystem;
                    setIsSyncWithSystem(nextState);
                    if (nextState) {
                      handleForceSyncWithSystem();
                    } else {
                      soundManager.playChime('click');
                      showToast('Plan live clock sync paused');
                    }
                  }}
                  className={`px-3 py-2 min-h-[44px] rounded-lg text-xs font-medium flex items-center gap-1.5 transition-colors border whitespace-nowrap tabular-nums ${
                    isSyncWithSystem
                      ? 'bg-[var(--surface-sunken)] border-[var(--ok)] text-[var(--ok)] font-semibold'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                  title="Force timeline refresh and sort chronologically based on live system clock"
                >
                  <span className={`w-2 h-2 rounded-full ${isSyncWithSystem ? 'bg-[var(--ok)]' : 'bg-[var(--text-2)]'}`} />
                  <span>Sync {isSyncWithSystem ? `(${systemClockTimeStr})` : 'Off'}</span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    const nowMins = getReliableCurrentMinutes();
                    const startH = Math.floor(nowMins / 60);
                    const startM = Math.floor((nowMins % 60) / 5) * 5;
                    const timeStr = `${String(startH).padStart(2, '0')}:${String(startM).padStart(2, '0')}`;
                    setNewTaskSlot(timeStr);
                    setNewTaskEndTime(calculateEndTime(timeStr, newTaskDuration));
                    setNewTaskDate(selectedDate);
                    setIsNewTaskModalOpen(true);
                  }}
                  className="px-3.5 py-2 min-h-[44px] rounded-lg bg-[var(--ember)] hover:opacity-90 text-xs font-semibold text-[var(--on-ember)] flex items-center gap-1.5 transition-opacity whitespace-nowrap"
                >
                  <Plus className="w-4 h-4 stroke-[2]" />
                  <span>Add Block</span>
                </button>
              </>
            )}
          </div>
        </div>

        {/* Hybrid Mode Subtitle */}
        <p className="text-[11px] text-[var(--text-2)] px-1">
          {activeTab === 'now'
            ? 'Now-first Practice Rail · One focal action at a time'
            : activeTab === 'plan'
            ? 'Flexible Day Rail · Shape today without pressure'
            : 'Honest Review Ledger · Planned vs. what actually happened'}
        </p>

        {/* Tier 2: Date Stepper (Plan only), Category Filter & Secondary Tools (shown in Plan or when Tools expanded in Now) */}
        {(activeTab === 'plan' || (activeTab === 'now' && isToolsDrawerOpen && !isLowEnergy)) && (
          <div className="flex flex-wrap items-center justify-between gap-2.5 pt-2.5 border-t border-[var(--line)]">
            {/* Date Stepper Controls (Plan mode) */}
            {activeTab === 'plan' && (
              <div className="flex items-center gap-1 bg-[var(--surface-sunken)] p-1 rounded-lg border border-[var(--line)] shrink-0">
                <button
                  type="button"
                  onClick={() => handleNavigateDate('prev')}
                  className="min-w-[44px] min-h-[44px] rounded-md hover:bg-[var(--surface)] text-[var(--text-2)] hover:text-[var(--text)] transition-colors flex items-center justify-center"
                  aria-label="Previous day"
                >
                  <ChevronLeft className="w-4 h-4 stroke-[1.75]" />
                </button>

                <div className="flex items-center gap-1.5 px-2 text-xs font-mono tabular-nums font-semibold text-[var(--text)]">
                  <CalendarIcon className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                  <span>{isToday ? `Today, ${formattedDateTitle}` : formattedDateTitle}</span>
                </div>

                <button
                  type="button"
                  onClick={() => handleNavigateDate('next')}
                  className="min-w-[44px] min-h-[44px] rounded-md hover:bg-[var(--surface)] text-[var(--text-2)] hover:text-[var(--text)] transition-colors flex items-center justify-center"
                  aria-label="Next day"
                >
                  <ChevronRight className="w-4 h-4 stroke-[1.75]" />
                </button>

                {!isToday && (
                  <button
                    type="button"
                    onClick={handleJumpToday}
                    className="px-3 min-h-[44px] rounded-md text-xs font-semibold text-[var(--ember-text)] hover:bg-[var(--surface)] transition-colors ml-0.5"
                  >
                    Today
                  </button>
                )}
              </div>
            )}

            {/* Quick Tools & Category Filter Group */}
            <div className="flex flex-col sm:flex-row sm:items-center gap-2 w-full lg:w-auto">
              <div className="flex items-center justify-between gap-2 w-full sm:w-auto">
                {/* Category Filter */}
                <select
                  value={selectedCategoryFilter}
                  onChange={e => setSelectedCategoryFilter(e.target.value)}
                  aria-label="Filter blocks by category"
                  className="flex-1 sm:flex-none min-h-[44px] py-1.5 px-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] outline-none"
                >
                  <option value="all">All Categories</option>
                  {state.categories.map(c => (
                    <option key={c.id} value={c.id}>
                      {c.name}
                    </option>
                  ))}
                </select>

                {/* Customize Hours / Settings Button */}
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setIsScheduleSettingsOpen(prev => !prev);
                  }}
                  className="min-w-[44px] min-h-[44px] px-3 rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center gap-1.5 transition-colors shrink-0 sm:order-last"
                  title="Configure Schedule Range & Interval"
                  aria-label="Schedule settings"
                >
                  <Settings className="w-4 h-4 stroke-[1.75]" />
                  <span className="sm:hidden">Hours</span>
                </button>
              </div>

              <div className="flex flex-wrap items-center gap-1.5 w-full sm:w-auto">
                {/* Ideas Drawer Button */}
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setIsIdeasDrawerOpen(!isIdeasDrawerOpen);
                  }}
                  aria-label="Pull Ideas into Time Blocks"
                  className={`px-3 py-1.5 min-h-[44px] rounded-lg text-xs font-medium flex items-center gap-1.5 transition-colors border whitespace-nowrap shrink-0 ${
                    isIdeasDrawerOpen
                      ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                  title="Pull ideas and tasks from videos, books, and journals"
                >
                  <Lightbulb className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Ideas</span>
                </button>

                {/* Split Consecutive Period Button */}
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setIsConsecutiveSplitOpen(true);
                  }}
                  aria-label="Split consecutive block"
                  className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0"
                  title="Split consecutive time period into individual blocks"
                >
                  <Split className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                  <span>Split</span>
                </button>

                {/* Log Unplanned Time Button */}
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    openCreatePastTimeModal();
                  }}
                  aria-label="Log unplanned time"
                  className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-xs font-medium text-[var(--ember-text)] hover:text-[var(--text)] flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0"
                  title="Log unplanned time retrospectively"
                >
                  <Zap className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Unplanned</span>
                </button>

                {/* Daily Shutdown Button */}
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setIsShutdownModalOpen(true);
                  }}
                  aria-label="Daily Shutdown Reflection"
                  title="Daily Shutdown Reflection"
                  className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0"
                >
                  <Moon className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                  <span>Shutdown</span>
                </button>
              </div>
            </div>
          </div>
        )}

        {/* Ideas & Notes Ingestion Drawer (Pulling from Video Notes, Journal, Books, Roadmap) */}
        {isIdeasDrawerOpen && (
          <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5">
            <div className="flex items-center justify-between pb-2 border-b border-[var(--line)]">
              <div className="flex items-center gap-2 flex-wrap">
                <Lightbulb className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
                <span className="text-xs font-semibold text-[var(--text)]">
                  Ingest Ideas & Notes into Time Blocks
                </span>
                <span className="text-[11px] text-[var(--text-2)]">
                  (Journal • Videos • Books • Roadmap)
                </span>
              </div>
              <button
                type="button"
                onClick={() => setIsIdeasDrawerOpen(false)}
                aria-label="Close ideas drawer"
                className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
              >
                <X className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-2.5 max-h-56 overflow-y-auto pr-1">
              {/* Journal Reflections */}
              {(appState.jr || []).slice(0, 4).map(j => (
                <div key={j.id} className="p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex flex-col justify-between gap-2">
                  <div>
                    <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--ok)] border border-[var(--line)] font-medium">
                      Journal
                    </span>
                    <p className="text-xs font-semibold text-[var(--text)] mt-1.5 line-clamp-2">
                      {j.t || 'Reflection note'}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setNewTaskTitle(`Journal: ${j.t.slice(0, 30)}`);
                      setNewTaskCategory('mindfulness-recovery');
                      setNewTaskSlot(systemClockTimeStr);
                      setNewTaskDuration(30);
                      setNewTaskEndTime(calculateEndTime(systemClockTimeStr, 30));
                      setIsNewTaskModalOpen(true);
                      setIsIdeasDrawerOpen(false);
                    }}
                    className="min-h-[44px] py-1.5 px-3 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center justify-center gap-1 self-end"
                  >
                    <span>+ Block This</span>
                  </button>
                </div>
              ))}

              {/* Video Lessons / Masterclasses */}
              {(appState.videoResources || []).slice(0, 3).map(v => (
                <div key={v.id} className="p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex flex-col justify-between gap-2">
                  <div>
                    <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)] font-medium">
                      Video Masterclass
                    </span>
                    <p className="text-xs font-semibold text-[var(--text)] mt-1.5 line-clamp-2">
                      {v.title}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setNewTaskTitle(`Watch: ${v.title}`);
                      setNewTaskCategory('learning-reading');
                      setNewTaskSlot(systemClockTimeStr);
                      setNewTaskDuration(45);
                      setNewTaskEndTime(calculateEndTime(systemClockTimeStr, 45));
                      setIsNewTaskModalOpen(true);
                      setIsIdeasDrawerOpen(false);
                    }}
                    className="min-h-[44px] py-1.5 px-3 rounded-lg bg-[var(--ember)] text-[var(--on-ember)] text-xs font-semibold flex items-center justify-center gap-1 self-end"
                  >
                    <span>+ Block This</span>
                  </button>
                </div>
              ))}

              {/* Book Reading Notes */}
              {(appState.bookResources || []).slice(0, 3).map(b => (
                <div key={b.id} className="p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex flex-col justify-between gap-2">
                  <div>
                    <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)] font-medium">
                      Book Study
                    </span>
                    <p className="text-xs font-semibold text-[var(--text)] mt-1.5 line-clamp-2">
                      {b.title} by {b.author}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setNewTaskTitle(`Read: ${b.title}`);
                      setNewTaskCategory('learning-reading');
                      setNewTaskSlot(systemClockTimeStr);
                      setNewTaskDuration(30);
                      setNewTaskEndTime(calculateEndTime(systemClockTimeStr, 30));
                      setIsNewTaskModalOpen(true);
                      setIsIdeasDrawerOpen(false);
                    }}
                    className="min-h-[44px] py-1.5 px-3 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center justify-center gap-1 self-end"
                  >
                    <span>+ Block This</span>
                  </button>
                </div>
              ))}

              {/* Roadmap Milestones */}
              {(appState.roadmapSteps || []).slice(0, 3).map(s => (
                <div key={s.id} className="p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex flex-col justify-between gap-2">
                  <div>
                    <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--ember-text)] border border-[var(--line)] font-medium">
                      Roadmap Milestone
                    </span>
                    <p className="text-xs font-semibold text-[var(--text)] mt-1.5 line-clamp-2">
                      {s.title}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setNewTaskTitle(`Roadmap: ${s.title}`);
                      setNewTaskCategory('deep-work');
                      setNewTaskSlot(systemClockTimeStr);
                      setNewTaskDuration(60);
                      setNewTaskEndTime(calculateEndTime(systemClockTimeStr, 60));
                      setIsNewTaskModalOpen(true);
                      setIsIdeasDrawerOpen(false);
                    }}
                    className="min-h-[44px] py-1.5 px-3 rounded-lg bg-[var(--ember)] text-[var(--on-ember)] text-xs font-semibold flex items-center justify-center gap-1 self-end"
                  >
                    <span>+ Block This</span>
                  </button>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* Schedule Range & Wave/Timer Customization Drawer */}
        {isScheduleSettingsOpen && (
          <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-3 text-xs">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div className="flex flex-wrap items-center gap-2">
                <span className="font-semibold text-[var(--ember-text)]">Timeline Range:</span>
                <span className="text-[var(--text-2)]">Start:</span>
                <select
                  value={currentSettings.startHour}
                  onChange={e =>
                    handleSaveScheduleSettings(
                      parseInt(e.target.value, 10),
                      currentSettings.endHour,
                      currentSettings.slotInterval,
                      false
                    )
                  }
                  className="min-h-[44px] py-1.5 px-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] font-medium tabular-nums"
                >
                  {[4, 5, 6, 7, 8, 9].map(h => (
                    <option key={h} value={h}>
                      {h}:00 AM
                    </option>
                  ))}
                </select>

                <span className="text-[var(--text-2)]">End:</span>
                <select
                  value={currentSettings.endHour}
                  onChange={e =>
                    handleSaveScheduleSettings(
                      currentSettings.startHour,
                      parseInt(e.target.value, 10),
                      currentSettings.slotInterval,
                      false
                    )
                  }
                  className="min-h-[44px] py-1.5 px-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] font-medium tabular-nums"
                >
                  {[20, 21, 22, 23].map(h => (
                    <option key={h} value={h}>
                      {h % 12 === 0 ? 12 : h % 12}:00 PM
                    </option>
                  ))}
                </select>
              </div>

              <div className="flex items-center gap-2">
                <span className="text-[var(--text-2)]">Slot Interval:</span>
                <div className="flex items-center bg-[var(--surface)] p-1 rounded-lg border border-[var(--line)] gap-1">
                  <button
                    type="button"
                    onClick={() =>
                      handleSaveScheduleSettings(
                        currentSettings.startHour,
                        currentSettings.endHour,
                        60,
                        false
                      )
                    }
                    className={`min-h-[44px] px-3 py-1.5 rounded-md text-xs font-medium tabular-nums ${
                      currentSettings.slotInterval === 60
                        ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                        : 'text-[var(--text-2)] hover:text-[var(--text)]'
                    }`}
                  >
                    60 min
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      handleSaveScheduleSettings(
                        currentSettings.startHour,
                        currentSettings.endHour,
                        30,
                        false
                      )
                    }
                    className={`min-h-[44px] px-3 py-1.5 rounded-md text-xs font-medium tabular-nums ${
                      currentSettings.slotInterval === 30
                        ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                        : 'text-[var(--text-2)] hover:text-[var(--text)]'
                    }`}
                  >
                    30 min
                  </button>
                </div>
              </div>
            </div>

            {/* Chapter Labels, Rest Durations & Ambient Contrast */}
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-2 pt-2 border-t border-[var(--line)]">
              {(['morning', 'afternoon', 'evening'] as const).map(key => {
                const defaultLbl =
                  key === 'morning' ? 'Morning' : key === 'afternoon' ? 'Afternoon' : 'Evening';
                return (
                  <div key={key}>
                    <label className="text-[11px] font-medium text-[var(--text-2)] capitalize block mb-1">
                      {key} chapter label
                    </label>
                    <input
                      type="text"
                      value={currentSettings.chapterLabels?.[key] ?? ''}
                      onChange={e =>
                        handlePatchSettings({
                          chapterLabels: {
                            ...(currentSettings.chapterLabels || {}),
                            [key]: e.target.value
                          }
                        })
                      }
                      placeholder={defaultLbl}
                      className="w-full min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                    />
                  </div>
                );
              })}
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
              <div className="flex items-center gap-2 flex-wrap">
                <label className="text-[11px] font-medium text-[var(--text-2)]">Short rest (m):</label>
                <input
                  type="number"
                  min={1}
                  max={60}
                  value={currentSettings.shortRestMinutes ?? 5}
                  onChange={e =>
                    handlePatchSettings({ shortRestMinutes: Math.max(1, Number(e.target.value) || 5) })
                  }
                  className="w-16 min-h-[44px] px-2 py-1 rounded-lg bg-[var(--surface)] border border-[var(--line)] font-mono text-xs text-[var(--text)] tabular-nums"
                />
                <label className="text-[11px] font-medium text-[var(--text-2)] ml-1">Long rest (m):</label>
                <input
                  type="number"
                  min={5}
                  max={90}
                  value={currentSettings.longRestMinutes ?? 15}
                  onChange={e =>
                    handlePatchSettings({ longRestMinutes: Math.max(5, Number(e.target.value) || 15) })
                  }
                  className="w-16 min-h-[44px] px-2 py-1 rounded-lg bg-[var(--surface)] border border-[var(--line)] font-mono text-xs text-[var(--text)] tabular-nums"
                />
              </div>

              <label className="min-h-[44px] flex items-center gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={currentSettings.ambientGradientEnabled ?? true}
                  onChange={e => handlePatchSettings({ ambientGradientEnabled: e.target.checked })}
                  className="w-4 h-4 accent-[var(--ember)]"
                />
                <span className="text-xs font-medium text-[var(--text)]">Ambient chapter tint</span>
              </label>
            </div>
          </div>
        )}

        {/* 2. Unified Planned vs Actual Summary Strip with Unplanned Logging (shown on Plan view) */}
        {activeTab === 'plan' && (
        <div className="p-3 sm:p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-wrap items-center justify-between gap-3">
          {/* Left: Planned vs Actual Metric Lockup */}
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--ok)] flex items-center justify-center shrink-0">
              <Clock className="w-4 h-4 stroke-[1.75]" />
            </div>
            <div>
              <div className="text-xs font-mono tabular-nums font-medium text-[var(--text)] flex items-center gap-2 flex-wrap">
                <span>Planned: <strong className="text-[var(--ember-text)] font-semibold">{metrics.estimatedHours}h</strong></span>
                <span>•</span>
                <span>Actual: <strong className="text-[var(--ok)] font-semibold">{metrics.completedHours}h</strong></span>
                {totalUnplannedMinutes > 0 && (
                  <>
                    <span>•</span>
                    <span className="text-[var(--text-2)]">
                      Unplanned: <strong className="text-[var(--text)]">{totalUnplannedHours}h</strong> ({totalUnplannedMinutes}m)
                    </span>
                  </>
                )}
              </div>
              <p className="text-[11px] text-[var(--text-2)] tabular-nums mt-0.5">
                {metrics.completedTasks} of {metrics.totalTasks} blocks completed ({metrics.unscheduledTasks} in backlog pool)
                {currentDayUnplannedLogs.length > 0 && ` • ${currentDayUnplannedLogs.length} unplanned logs recorded`}
              </p>
            </div>
          </div>

          {/* Right: Focus Alignment & Auto-Buffer Pill */}
          <div className="flex items-center gap-2">
            <div className="min-h-[44px] flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium">
              <span className="text-[var(--text-2)] text-[11px]">Focus:</span>
              <span className="text-[var(--ember-text)] font-mono tabular-nums font-semibold">{metrics.focusScore}%</span>
            </div>

            <button
              type="button"
              onClick={() =>
                setState(prev => ({ ...prev, autoBufferEnabled: !prev.autoBufferEnabled }))
              }
              title="Toggle Auto-Buffer 15-minute transition guards"
              className={`min-h-[44px] flex items-center gap-1.5 px-3 py-1.5 rounded-lg border text-xs font-medium transition-colors ${
                state.autoBufferEnabled
                  ? 'bg-[var(--surface)] border-[var(--ok)] text-[var(--ok)] font-semibold'
                  : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)]'
              }`}
            >
              <Shield className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Buffer</span>
              <span className="font-mono text-[10px] uppercase">{state.autoBufferEnabled ? 'On' : 'Off'}</span>
            </button>
          </div>
        </div>
        )}

        {/* 3. Mandatory Pending Check-Ins Banner (shown on Plan and Review; Now handles recovery inline) */}
        {activeTab !== 'now' && pendingCheckInTasks.length > 0 && (
          <div className="p-3.5 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)] flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="flex items-start gap-2.5">
              <Bell className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)] shrink-0 mt-0.5" />
              <div>
                <h4 className="text-xs font-semibold text-[var(--ember-text)] uppercase tracking-wider tabular-nums">
                  Check-In Needed ({pendingCheckInTasks.length} Block{pendingCheckInTasks.length > 1 ? 's' : ''})
                </h4>
                <p className="text-[11px] text-[var(--text-2)] mt-0.5">
                  {pendingCheckInTasks.length === 1
                    ? `"${pendingCheckInTasks[0].title}" ended at ${pendingCheckInTasks[0].plannedEndTime || 'scheduled time'}. Log your outcome to complete your daily record.`
                    : `${pendingCheckInTasks.length} blocks have concluded without an accountability log. Record outcomes now.`}
                </p>
              </div>
            </div>
            <div className="flex items-center gap-2 self-end sm:self-auto shrink-0">
              <button
                type="button"
                onClick={() => openBlockCheckInModal(pendingCheckInTasks[0])}
                className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--ember)] hover:opacity-90 text-[var(--on-ember)] font-semibold text-xs flex items-center gap-1.5 transition-opacity"
              >
                <span>Check In: "{pendingCheckInTasks[0].title.slice(0, 16)}"</span>
                <ArrowRight className="w-3.5 h-3.5 stroke-[1.75]" />
              </button>
            </div>
          </div>
        )}
      </div>

      {/* 2. TAB 1: NOW — Single focal action, calm recovery, and next-in-day */}
      {activeTab === 'now' && (
        <BetaTimeBlockAgenda
          selectedDate={selectedDate}
          onDateChange={setSelectedDate}
          tasks={state.tasks}
          categories={state.categories}
          settings={currentSettings}
          onUpdateTasks={(updatedTasks: TimeBlockTask[]) => {
            setState(prev => ({
              ...prev,
              tasks: updatedTasks
            }));
          }}
          onOpenFocusSession={handleStartFocus}
          onOpenTimelineView={() => setActiveTab('plan')}
          onOpenPastLogForBlock={block => openCreatePastTimeModal(block)}
          lowEnergyMode={isLowEnergy}
          onToggleLowEnergy={toggleLowEnergy}
        />
      )}

      {/* 3. TAB 2: PLAN — Future Horizon + Wave Horizon (Default) + Radial Dial + Grid (Secondary) */}
      {activeTab === 'plan' && (
        <div className="flex flex-col gap-3">
          {/* Future Horizon Strip + Copy Day + Canvas Switcher */}
          <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-2.5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-1.5 flex-wrap" role="group" aria-label="Future horizon">
                {futureHorizonDates.map(item => (
                  <button
                    key={item.dateStr}
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setSelectedDate(item.dateStr);
                    }}
                    aria-pressed={selectedDate === item.dateStr}
                    className={`min-h-[44px] px-3 py-1.5 rounded-lg border text-xs font-medium whitespace-nowrap ${
                      selectedDate === item.dateStr
                        ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                        : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                    }`}
                  >
                    {item.label}
                  </button>
                ))}
              </div>

              <button
                type="button"
                onClick={handleCopyDayPlanToNext}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--ember)] text-xs font-semibold text-[var(--ember-text)] whitespace-nowrap"
              >
                Copy Day → Next
              </button>
            </div>

            <WaveDialCanvasSwitcher
              mode={planCanvasMode}
              onChangeMode={mode => {
                soundManager.playChime('click');
                handlePatchSettings({ preferredCanvasMode: mode });
              }}
            />
          </div>

          {planCanvasMode === 'wave' ? (
            <EnergyWaveHorizonTimeline
              projection={waveProjection}
              categories={state.categories}
              activeTimer={activeTimeBlockTimer}
              ambientGradientEnabled={currentSettings.ambientGradientEnabled ?? true}
              onStartTimer={task => {
                startPersistedTimer({
                  blockId: task.id,
                  title: task.title,
                  category: task.category,
                  targetMinutes: task.actualDurationMinutes || task.estimatedDurationMinutes || 25,
                  variant: task.activeScopeVariant || 'standard'
                });
                setFocusTargetTask(task);
                setFocusModalOpen(true);
              }}
              onPauseBlock={blockId => {
                if (activeTimeBlockTimer?.linkedBlockId === blockId) {
                  pausePersistedTimer();
                } else {
                  setState(prev => ({ ...prev, tasks: pauseTimeBlock(prev.tasks, blockId) }));
                }
              }}
              onResumeBlock={blockId => {
                if (activeTimeBlockTimer?.linkedBlockId === blockId) {
                  resumePersistedTimer();
                } else {
                  setState(prev => ({
                    ...prev,
                    tasks: resumeTimeBlock(prev.tasks, blockId, {
                      nowTimeStr: DateUtils.nowTimeStr(),
                      todayStr: getTodayStr()
                    })
                  }));
                }
              }}
              onToggleComplete={task => {
                const { tasks: nextTasks, becameCompleted } = completeOrReopenTimeBlock(state.tasks, task.id);
                setState(prev => ({ ...prev, tasks: nextTasks }));
                if (becameCompleted) {
                  awardXp(15, `Completed time block: ${task.title}`);
                  showToast(`Completed "${task.title}"`);
                }
              }}
              onEditBlock={task => {
                setPlanSheetBlock(task);
                setPlanSheetPresetStart(task.scheduledTime || '09:00');
                setPlanSheetPresetDuration(task.estimatedDurationMinutes || 25);
                setIsPlanEditSheetOpen(true);
              }}
              onResizeDelta={(task, delta) => {
                const cur = task.actualDurationMinutes || task.estimatedDurationMinutes || 25;
                setState(prev => ({
                  ...prev,
                  tasks: resizeTimeBlock(prev.tasks, task.id, cur + delta)
                }));
              }}
              onDuplicateBlock={task => {
                setState(prev => ({
                  ...prev,
                  tasks: duplicateTimeBlock(prev.tasks, task.id)
                }));
                showToast(`Duplicated "${task.title}"`);
              }}
              onCombineNext={(first, second) => {
                setState(prev => ({
                  ...prev,
                  tasks: combineAdjacentBlocks(prev.tasks, first.id, second.id)
                }));
                showToast(`Combined "${first.title}" & "${second.title}"`);
              }}
              onSwitchScopeVariant={(task, variant) => {
                setState(prev => ({
                  ...prev,
                  tasks: prev.tasks.map(t => (t.id === task.id ? { ...t, activeScopeVariant: variant } : t))
                }));
                showToast(`Switched scope to ${variant}`);
              }}
              onRetireOrPause={(task, action) => {
                setState(prev => ({
                  ...prev,
                  tasks: pauseOrRetirePlanBlock(prev.tasks, task.id, action)
                }));
                showToast(action === 'retire' ? `Retired "${task.title}"` : `Paused "${task.title}"`);
              }}
              onCreateRecoveryStep={task => {
                const res = createRecoveryAdaptationBlock(state.tasks, task.id, {
                  useMinimumVariant: true,
                  nowTimeStr: DateUtils.nowTimeStr(),
                  todayStr: getTodayStr()
                });
                setState(prev => ({ ...prev, tasks: res.tasks }));
                if (res.adapted) {
                  if (!activeTimeBlockTimer) {
                    startPersistedTimer({
                      blockId: res.adapted.id,
                      title: res.adapted.title,
                      category: res.adapted.category,
                      targetMinutes: res.adapted.estimatedDurationMinutes,
                      variant: 'minimum'
                    });
                  }
                  showToast(`Adapted into ${res.adapted.estimatedDurationMinutes}m recovery step`);
                }
              }}
              onQuickAddAtTime={(timeStr, dur = 25) => {
                setPlanSheetBlock(null);
                setPlanSheetPresetStart(timeStr);
                setPlanSheetPresetDuration(dur);
                setIsPlanEditSheetOpen(true);
              }}
              onScheduleFlexibleBlock={task => {
                setState(prev => ({
                  ...prev,
                  tasks: rescheduleTimeBlock(prev.tasks, task.id, {
                    mode: 'next_free',
                    dateStr: selectedDate,
                    nowMinutes: systemClockMinutes,
                    todayStr: getTodayStr()
                  })
                }));
                showToast(`Placed flexible block "${task.title}" into next free slot`);
              }}
              onOpenTimerModal={() => setFocusModalOpen(true)}
            />
          ) : planCanvasMode === 'dial' ? (
            <RadialDialFocusArcSection
              projection={waveProjection}
              tasks={state.tasks}
              activeTimer={activeTimeBlockTimer}
              onSelectBlock={task => {
                setPlanSheetBlock(task);
                setPlanSheetPresetStart(task.scheduledTime || '09:00');
                setPlanSheetPresetDuration(task.estimatedDurationMinutes || 25);
                setIsPlanEditSheetOpen(true);
              }}
              onStartTimer={task => {
                startPersistedTimer({
                  blockId: task.id,
                  title: task.title,
                  category: task.category,
                  targetMinutes: task.actualDurationMinutes || task.estimatedDurationMinutes || 25,
                  variant: task.activeScopeVariant || 'standard'
                });
                setFocusTargetTask(task);
                setFocusModalOpen(true);
              }}
              onOpenTimerModal={() => setFocusModalOpen(true)}
            />
          ) : (
            <GoogleCalendarTimeGrid
              tasks={sortTimeBlockTasksChronologically(state.tasks)}
              selectedDate={selectedDate}
              isToday={isToday}
              startHour={currentSettings.startHour}
              endHour={currentSettings.endHour}
              pixelsPerHour={68}
              categories={state.categories}
              onSelectTask={task => openTaskInspector(task)}
              onQuickCreateAtTime={timeStr => {
                soundManager.playChime('click');
                setNewTaskSlot(timeStr);
                setNewTaskEndTime(calculateEndTime(timeStr, newTaskDuration));
                setNewTaskDate(selectedDate);
                setIsNewTaskModalOpen(true);
              }}
              onOpenFocusSession={task => handleStartFocus(task)}
              onCheckIn={task => openBlockCheckInModal(task)}
            />
          )}
        </div>
      )}

      {/* 4. TAB 3: REVIEW — Day Summary + Week & 28-Day Patterns */}
      {activeTab === 'review' && (
        <div className="flex flex-col gap-3">
          <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-wrap items-center justify-between gap-2">
            <div
              role="tablist"
              aria-label="Review scope"
              className="flex items-center gap-1 bg-[var(--surface-sunken)] p-1 rounded-lg border border-[var(--line)]"
            >
              <button
                type="button"
                role="tab"
                aria-selected={reviewScope === 'day'}
                onClick={() => {
                  soundManager.playChime('click');
                  setReviewScope('day');
                }}
                className={`px-3 py-2 min-h-[44px] rounded-md text-xs font-medium transition-colors whitespace-nowrap ${
                  reviewScope === 'day'
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                    : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                Day Summary
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={reviewScope === 'week'}
                onClick={() => {
                  soundManager.playChime('click');
                  setReviewScope('week');
                }}
                className={`px-3 py-2 min-h-[44px] rounded-md text-xs font-medium transition-colors whitespace-nowrap ${
                  reviewScope === 'week'
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                    : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                Week & 28-Day Patterns
              </button>
            </div>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                openCreatePastTimeModal();
              }}
              className="px-3 py-2 min-h-[44px] rounded-lg border border-[var(--line)] bg-[var(--surface-sunken)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] flex items-center gap-1.5 transition-colors whitespace-nowrap"
            >
              <Clock className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Log past time</span>
            </button>
          </div>

          {reviewScope === 'day' ? (
            <TimeReviewPanel
              selectedDate={selectedDate}
              tasks={state.tasks}
              unplannedLogs={state.unplannedTimeLogs || []}
              connectedTasks={appState.connectedTasks || []}
              nodes={appState.nodes || []}
              categories={state.categories}
              settings={currentSettings}
              wholeDayNote={wholeDayNoteInput}
              isWholeDayNoteSaved={isWholeSessionNoteSaved}
              shutdownReport={state.shutdownReports?.find(r => r.date === selectedDate)}
              onChangeWholeDayNote={setWholeDayNoteInput}
              onSaveWholeDayNote={handleSaveWholeSessionNote}
              onOpenCheckIn={task => openBlockCheckInModal(task)}
              onOpenUnplannedModal={() => openCreatePastTimeModal()}
              onEditUnplannedLog={log => openEditPastTimeModal(log)}
              onDeleteUnplannedLog={handleDeleteUnplannedTime}
              onUpdateSettings={next => setState(prev => ({ ...prev, settings: next }))}
              onAddCategory={cat => {
                if (!cat.name.trim()) return;
                const { state: updatedState } = addCustomCategory(state, {
                  name: cat.name.trim(),
                  icon: cat.icon || '•',
                  hexColor: cat.hexColor
                });
                setState(updatedState);
                showToast(`Added category "${cat.name.trim()}"`);
              }}
              onRenameCategory={(catId, name) => {
                const updated = renameCategory(state, catId, name);
                setState(updated);
              }}
              onToggleArchiveCategory={(catId, archived) => {
                const updated = archiveCategory(state, catId, archived);
                setState(updated);
              }}
              onOpenShutdownModal={() => setIsShutdownModalOpen(true)}
            />
          ) : (
            <TimeWeekPanel
              selectedDate={selectedDate}
              tasks={state.tasks}
              unplannedLogs={state.unplannedTimeLogs || []}
              categories={state.categories}
              settings={currentSettings}
              onSelectDateAndSwitchToToday={dateStr => {
                setSelectedDate(dateStr);
                setActiveTab('now');
              }}
              onShiftWeek={delta => {
                const d = parseDateISO(selectedDate);
                d.setDate(d.getDate() + delta);
                setSelectedDate(formatDateISO(d));
              }}
            />
          )}
        </div>
      )}

      {/* Phase 6 Tier-3 Error-Isolated Time-Block Companion Slot */}
      <IsolatedPluginSlotSection slotId="time_block.companion" compact={true} />

      {/* 5. Utility Footbar: JSON Backup, Test Alert & Tag Manager (collapsed behind Tools on Now tab) */}
      {(activeTab !== 'now' || (isToolsDrawerOpen && !isLowEnergy)) && (
      <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-wrap items-center justify-between gap-2.5 text-xs">
        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setIsTagModalOpen(true);
            }}
            className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1.5 transition-colors font-medium"
          >
            <Tag className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Custom Categories</span>
          </button>

          <button
            type="button"
            onClick={async () => {
              await sendCheckpointNotification(
                'Checkpoint Alert',
                'Visual time block checkpoint alert verified.'
              );
              soundManager.playChime('reminder');
            }}
            className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1.5 transition-colors font-medium"
          >
            <Bell className="w-3.5 h-3.5 text-[var(--ember-text)] stroke-[1.75]" />
            <span>Test Alert</span>
          </button>
        </div>

        <div className="flex items-center gap-2">
          <input
            type="file"
            ref={fileInputRef}
            onChange={handleImportJsonFile}
            accept=".json"
            className="hidden"
          />
          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1.5 transition-colors font-medium"
          >
            <Upload className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Import</span>
          </button>
          <button
            type="button"
            onClick={handleExportJson}
            className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--primary)] text-[var(--on-primary)] font-semibold flex items-center gap-1.5 hover:opacity-90 transition-opacity"
          >
            <Download className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Export</span>
          </button>
        </div>
      </div>
      )}

      {/* MODAL 1: Custom Time & Duration Editor Modal */}
      {isEditCustomTimeOpen && editingTask && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <form
            onSubmit={handleSaveCustomTime}
            className="w-full max-w-sm rounded-xl bg-[var(--surface)] border border-[var(--line)] p-5 text-[var(--text)] flex flex-col gap-3"
          >
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-semibold">Customize Time Block</h3>
              <button
                type="button"
                onClick={() => setIsEditCustomTimeOpen(false)}
                className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                aria-label="Close customize time modal"
              >
                <X className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>

            <div>
              <label className="text-[11px] font-semibold text-[var(--text-2)]">Task Title</label>
              <input
                type="text"
                required
                value={editTaskTitle}
                onChange={e => setEditTaskTitle(e.target.value)}
                className="w-full mt-1 py-2 px-3 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none focus:border-[var(--primary)]"
              />
            </div>

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)]">Start Time (Exact)</label>
                <input
                  type="time"
                  required
                  value={editTaskStartTime}
                  onChange={e => setEditTaskStartTime(e.target.value)}
                  className="w-full mt-1 py-2 px-2.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none focus:border-[var(--primary)]"
                />
              </div>

              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)]">Duration (Mins)</label>
                <input
                  type="number"
                  min="15"
                  max="300"
                  step="5"
                  required
                  value={editTaskDuration}
                  onChange={e => setEditTaskDuration(parseInt(e.target.value, 10) || 30)}
                  className="w-full mt-1 py-2 px-2.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none tabular-nums focus:border-[var(--primary)]"
                />
              </div>
            </div>

            {/* Calculated Visual Span Preview */}
            <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono flex items-center justify-between text-[var(--ember-text)] tabular-nums">
              <span>Span Preview:</span>
              <span>
                {editTaskStartTime} → {calculateEndTime(editTaskStartTime, editTaskDuration)} ({editTaskDuration}m)
              </span>
            </div>

            <div>
              <label className="text-[11px] font-semibold text-[var(--text-2)]">Category</label>
              <select
                value={editTaskCategory}
                onChange={e => setEditTaskCategory(e.target.value)}
                className="w-full mt-1 py-2 px-2.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none focus:border-[var(--primary)]"
              >
                {state.categories.map(c => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="flex items-center justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setIsEditCustomTimeOpen(false)}
                className="px-3.5 py-2 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text-2)] hover:text-[var(--text)] font-medium"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="px-4 py-2 min-h-[44px] rounded-lg bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)] hover:opacity-90"
              >
                Save Custom Time
              </button>
            </div>
          </form>
        </div>
      )}

      {/* MODAL 2: Add New Task Form Modal (Exact Minute Precision & Custom Categories) */}
      {isNewTaskModalOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <form
            onSubmit={handleCreateTask}
            className="w-full max-w-md max-h-[90vh] overflow-y-auto rounded-xl bg-[var(--surface)] border border-[var(--line)] p-5 text-[var(--text)] flex flex-col gap-3.5"
          >
            <div className="flex items-center justify-between pb-2 border-b border-[var(--line)]">
              <div className="flex items-center gap-2">
                <Clock className="w-4 h-4 text-[var(--ember-text)] stroke-[1.75]" />
                <h3 className="text-sm font-semibold tabular-nums">
                  {newTaskIsPool ? 'Add to Unscheduled Task Pool' : `Schedule Block (${newTaskSlot || '09:00'})`}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setIsNewTaskModalOpen(false)}
                className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                aria-label="Close schedule block modal"
              >
                <X className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>

            <div>
              <label className="text-[11px] font-semibold text-[var(--text-2)]">Block Title</label>
              <input
                type="text"
                required
                value={newTaskTitle}
                onChange={e => setNewTaskTitle(e.target.value)}
                placeholder="What needs to get done?"
                className="w-full mt-1 py-2 px-3 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none focus:border-[var(--primary)]"
              />
            </div>

            {/* Category with Inline "+ New Category" Creation */}
            <div className="flex flex-col gap-1.5">
              <div className="flex items-center justify-between">
                <label className="text-[11px] font-semibold text-[var(--text-2)]">Category</label>
                <button
                  type="button"
                  onClick={() => setIsAddingCategoryInline(!isAddingCategoryInline)}
                  className="text-xs font-semibold text-[var(--ember-text)] hover:underline min-h-[44px] px-2"
                >
                  {isAddingCategoryInline ? '− Cancel' : '+ New Category'}
                </button>
              </div>

              {isAddingCategoryInline ? (
                <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--ember)]/40 flex flex-col gap-2">
                  <span className="text-[10px] font-semibold text-[var(--ember-text)] uppercase tracking-wider">
                    Create Custom Category
                  </span>
                  <div className="flex gap-2">
                    <input
                      type="text"
                      placeholder="Category name..."
                      value={inlineCategoryName}
                      onChange={e => setInlineCategoryName(e.target.value)}
                      className="flex-1 py-1.5 px-2.5 min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] outline-none"
                    />
                    <select
                      value={inlineCategoryIcon}
                      onChange={e => setInlineCategoryIcon(e.target.value)}
                      className="py-1.5 px-2 min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                      aria-label="Category symbol"
                    >
                      {['•', '#', '+', '*', '>', '◆', '○', '□'].map(ic => (
                        <option key={ic} value={ic}>{ic}</option>
                      ))}
                    </select>
                  </div>
                  <button
                    type="button"
                    onClick={handleCreateCategoryInline}
                    className="py-1.5 px-3 min-h-[44px] rounded-lg bg-[var(--ember)] text-[var(--on-ember)] text-xs font-semibold self-end"
                  >
                    Save & Select
                  </button>
                </div>
              ) : (
                <select
                  value={newTaskCategory}
                  onChange={e => setNewTaskCategory(e.target.value)}
                  className="w-full py-2 px-2.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none"
                >
                  {state.categories.map(c => (
                    <option key={c.id} value={c.id}>
                      {c.name} {c.isCustom ? '(Custom)' : ''}
                    </option>
                  ))}
                </select>
              )}
            </div>

            {/* Schedule Type Toggle */}
            <div className="flex items-center gap-2 p-2.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
              <input
                type="checkbox"
                id="poolCheckbox"
                checked={newTaskIsPool}
                onChange={e => setNewTaskIsPool(e.target.checked)}
                className="w-4 h-4 rounded accent-[var(--primary)]"
              />
              <label htmlFor="poolCheckbox" className="text-xs text-[var(--text-2)] cursor-pointer">
                Place in unscheduled task pool (no fixed time)
              </label>
            </div>

            {!newTaskIsPool && (
              <div className="flex flex-col gap-3 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
                {/* Intuitive Start Time Input with Quick Preset Chips */}
                <div>
                  <div className="flex flex-wrap items-center justify-between gap-1 mb-1">
                    <label className="text-[11px] font-semibold text-[var(--text-2)] flex items-center gap-1">
                      <Clock className="w-3.5 h-3.5 stroke-[1.75]" />
                      <span>Start Time</span>
                      <span className="text-[10px] font-normal text-[var(--ember-text)]">(Quick 1-Tap)</span>
                    </label>
                    <button
                      type="button"
                      onClick={() => {
                        const nowMins = getReliableCurrentMinutes();
                        const h = Math.floor(nowMins / 60);
                        const m = Math.floor((nowMins % 60) / 5) * 5;
                        const nowStr = `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
                        setNewTaskSlot(nowStr);
                        setNewTaskEndTime(calculateEndTime(nowStr, newTaskDuration));
                      }}
                      className="text-xs font-semibold px-2.5 py-1 min-h-[44px] rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] border border-[var(--ember)]/30 flex items-center gap-1 transition-colors tabular-nums"
                    >
                      <Zap className="w-3 h-3 stroke-[1.75]" />
                      <span>Set to Now ({systemClockTimeStr})</span>
                    </button>
                  </div>

                  <div className="flex items-center gap-2">
                    <input
                      type="time"
                      value={newTaskSlot}
                      onChange={e => {
                        const newStart = e.target.value;
                        setNewTaskSlot(newStart);
                        setNewTaskEndTime(calculateEndTime(newStart, newTaskDuration));
                      }}
                      className="w-36 py-2 px-3 min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-mono font-semibold text-[var(--text)] outline-none focus:border-[var(--primary)]"
                    />

                    {/* Calculated Span Pill */}
                    <div className="flex-1 py-2 px-2.5 min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[11px] font-mono text-[var(--text-2)] flex items-center justify-between tabular-nums">
                      <span>Until:</span>
                      <strong className="text-[var(--ember-text)]">{newTaskEndTime || calculateEndTime(newTaskSlot, newTaskDuration)}</strong>
                      <span className="text-[10px] text-[var(--text-2)]">({newTaskDuration}m)</span>
                    </div>
                  </div>

                  {/* Quick Time Preset Buttons */}
                  <div className="flex items-center gap-1 mt-2 overflow-x-auto pb-0.5">
                    {['08:00', '09:00', '10:00', '11:00', '12:00', '14:00', '16:00', '18:00', '20:00'].map(slotTime => (
                      <button
                        key={slotTime}
                        type="button"
                        onClick={() => {
                          setNewTaskSlot(slotTime);
                          setNewTaskEndTime(calculateEndTime(slotTime, newTaskDuration));
                        }}
                        className={`px-2.5 py-1.5 min-h-[44px] rounded-lg text-[11px] font-mono whitespace-nowrap transition-colors tabular-nums ${
                          newTaskSlot === slotTime
                            ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                            : 'bg-[var(--surface)] text-[var(--text-2)] border border-[var(--line)] hover:text-[var(--text)]'
                        }`}
                      >
                        {slotTime}
                      </button>
                    ))}
                  </div>
                </div>

                {/* Duration Presets */}
                <div>
                  <div className="flex items-center justify-between mb-1">
                    <label className="text-[11px] font-semibold text-[var(--text-2)]">Duration Presets</label>
                    <span className="text-xs font-mono font-semibold text-[var(--ember-text)] tabular-nums">{newTaskDuration} mins</span>
                  </div>
                  <div className="grid grid-cols-4 sm:grid-cols-7 gap-1">
                    {[
                      { m: 15, label: '15m' },
                      { m: 25, label: '25m' },
                      { m: 30, label: '30m' },
                      { m: 45, label: '45m' },
                      { m: 60, label: '1h' },
                      { m: 90, label: '1.5h' },
                      { m: 120, label: '2h' }
                    ].map(({ m, label }) => (
                      <button
                        key={m}
                        type="button"
                        onClick={() => {
                          setNewTaskDuration(m);
                          setNewTaskEndTime(calculateEndTime(newTaskSlot, m));
                        }}
                        className={`py-1.5 px-1 min-h-[44px] rounded-lg text-[11px] font-mono font-semibold text-center transition-colors tabular-nums ${
                          newTaskDuration === m
                            ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                            : 'bg-[var(--surface)] text-[var(--text-2)] border border-[var(--line)] hover:text-[var(--text)]'
                        }`}
                      >
                        {label}
                      </button>
                    ))}
                  </div>
                </div>
              </div>
            )}

            <div>
              <label className="text-[11px] font-semibold text-[var(--text-2)]">Date</label>
              <input
                type="date"
                value={newTaskDate}
                onChange={e => setNewTaskDate(e.target.value)}
                className="w-full mt-1 py-2 px-2.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none"
              />
            </div>

            {/* Notification Reminders & Hard Alarm Toggles */}
            <div className="flex flex-col gap-2 pt-1 border-t border-[var(--line)]">
              <label className="flex items-center gap-2 cursor-pointer min-h-[44px]">
                <input
                  type="checkbox"
                  checked={newTaskReminderEnabled}
                  onChange={e => setNewTaskReminderEnabled(e.target.checked)}
                  className="w-4 h-4 rounded accent-[var(--primary)]"
                />
                <span className="text-xs text-[var(--text)] flex items-center gap-1.5">
                  <Bell className="w-3.5 h-3.5 text-[var(--ember-text)] stroke-[1.75]" />
                  <span>Notification Reminder (Default Enabled)</span>
                </span>
              </label>

              <label className="flex items-center gap-2 cursor-pointer min-h-[44px]">
                <input
                  type="checkbox"
                  checked={newTaskHardAlarm}
                  onChange={e => setNewTaskHardAlarm(e.target.checked)}
                  className="w-4 h-4 rounded accent-[var(--danger)]"
                />
                <span className="text-xs text-[var(--text)] flex items-center gap-1.5">
                  <ShieldAlert className="w-3.5 h-3.5 text-[var(--danger)] stroke-[1.75]" />
                  <span>Hard Alarm</span>
                  <span className="text-[11px] text-[var(--text-2)]">(Intrusive takeover mode)</span>
                </span>
              </label>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-[var(--line)]">
              <button
                type="button"
                onClick={() => {
                  setIsNewTaskModalOpen(false);
                  setIsConsecutiveSplitOpen(true);
                }}
                className="text-xs text-[var(--ember-text)] hover:underline min-h-[44px] px-1 font-medium"
              >
                Split Consecutive Series
              </button>

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => setIsNewTaskModalOpen(false)}
                  className="px-3.5 py-2 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text-2)] hover:text-[var(--text)] font-medium"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 min-h-[44px] rounded-lg bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)] hover:opacity-90"
                >
                  Create Block
                </button>
              </div>
            </div>
          </form>
        </div>
      )}

      {/* MODAL 3: Tap-to-Assign Slot Modal (Mobile) */}
      {assigningTask && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <div className="w-full max-w-sm rounded-xl bg-[var(--surface)] border border-[var(--line)] p-4 text-[var(--text)]">
            <div className="flex items-center justify-between mb-3">
              <h3 className="text-sm font-semibold">Schedule Task</h3>
              <button
                type="button"
                onClick={() => setAssigningTask(null)}
                className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                aria-label="Close schedule task modal"
              >
                <X className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>
            <p className="text-xs font-semibold text-[var(--ember-text)] mb-3 break-words leading-tight">{assigningTask.title}</p>
            <div className="grid grid-cols-3 gap-2 max-h-60 overflow-y-auto pr-1">
              {dynamicHourlySlots.map(slot => (
                <button
                  key={slot}
                  type="button"
                  onClick={() => handleMoveTaskToSlot(assigningTask.id, slot, selectedDate)}
                  className="py-2 px-1 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:bg-[var(--primary)] hover:text-[var(--on-primary)] border border-[var(--line)] text-xs font-mono font-semibold transition-colors tabular-nums"
                >
                  {formatTimeSlotLabel(slot)}
                </button>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* MODAL 4: Daily Shutdown Workflow */}
      {isShutdownModalOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <div className="w-full max-w-md rounded-xl bg-[var(--surface)] border border-[var(--line)] p-5 text-[var(--text)] flex flex-col gap-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] flex items-center justify-center">
                  <Moon className="w-4 h-4 stroke-[1.75]" />
                </div>
                <div>
                  <h3 className="text-base font-semibold">Daily Shutdown</h3>
                  <p className="text-[11px] text-[var(--text-2)]">Close out the day and roll over unfinished tasks</p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setIsShutdownModalOpen(false)}
                className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                aria-label="Close daily shutdown modal"
              >
                <X className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>

            <div className="grid grid-cols-3 gap-2 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-center">
              <div>
                <span className="text-[10px] text-[var(--text-2)] uppercase font-semibold">Completion</span>
                <div className="text-xl font-mono font-semibold text-[var(--ember-text)] tabular-nums">
                  {metrics.focusScore}%
                </div>
              </div>
              <div>
                <span className="text-[10px] text-[var(--text-2)] uppercase font-semibold">Completed</span>
                <div className="text-xl font-mono font-semibold text-[var(--ok)] tabular-nums">
                  {metrics.completedHours}h
                </div>
              </div>
              <div>
                <span className="text-[10px] text-[var(--text-2)] uppercase font-semibold">Scheduled</span>
                <div className="text-xl font-mono font-semibold text-[var(--text)] tabular-nums">
                  {metrics.estimatedHours}h
                </div>
              </div>
            </div>

            <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] flex items-center gap-2.5">
              <Repeat className="w-4 h-4 text-[var(--ok)] shrink-0 stroke-[1.75]" />
              <div>
                <div className="font-semibold">Carry-Over Rollover</div>
                <div className="text-[11px] text-[var(--text-2)]">
                  Unfinished tasks roll over to tomorrow's Task Pool for rescheduling.
                </div>
              </div>
            </div>

            <div className="flex items-center justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setIsShutdownModalOpen(false)}
                className="px-3.5 py-2 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => handleCompleteShutdown('Daily shutdown completed on time')}
                className="px-4 py-2 min-h-[44px] rounded-lg bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)] hover:opacity-90 flex items-center gap-1.5"
              >
                <CheckCircle2 className="w-4 h-4 stroke-[1.75]" />
                <span>Complete Daily Shutdown</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* MODAL 5: Custom Category Creator */}
      {isTagModalOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <form
            onSubmit={handleCreateCategory}
            className="w-full max-w-sm rounded-xl bg-[var(--surface)] border border-[var(--line)] p-4 text-[var(--text)] flex flex-col gap-3"
          >
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-semibold">Create Custom Category</h3>
              <button
                type="button"
                onClick={() => setIsTagModalOpen(false)}
                className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                aria-label="Close custom category modal"
              >
                <X className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>

            <div>
              <label className="text-[11px] font-semibold text-[var(--text-2)]">Category Name</label>
              <input
                type="text"
                required
                value={newCatName}
                onChange={e => setNewCatName(e.target.value)}
                placeholder="e.g. Deep Reading / Coding"
                className="w-full mt-1 py-2 px-3 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none focus:border-[var(--primary)]"
              />
            </div>

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)]">Symbol Marker</label>
                <input
                  type="text"
                  value={newCatIcon}
                  onChange={e => setNewCatIcon(e.target.value)}
                  className="w-full mt-1 py-2 px-3 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-center text-sm text-[var(--text)] outline-none"
                />
              </div>

              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)]">Color Accent</label>
                <input
                  type="color"
                  value={newCatColor}
                  onChange={e => setNewCatColor(e.target.value)}
                  className="w-full mt-1 min-h-[44px] rounded-lg bg-transparent cursor-pointer"
                />
              </div>
            </div>

            <div className="flex items-center justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setIsTagModalOpen(false)}
                className="px-3.5 py-2 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text-2)] font-medium"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="px-4 py-2 min-h-[44px] rounded-lg bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)] hover:opacity-90"
              >
                Save Category
              </button>
            </div>
          </form>
        </div>
      )}

      {/* MODAL: Planned vs Actual Execution Inspector (BQ-024) */}
      {inspectingTask && (
        <div className="fixed inset-0 z-50 bg-black/60 flex items-center justify-center p-4">
          <div className="w-full max-w-lg rounded-xl bg-[var(--surface)] border border-[var(--line)] p-5 pb-6 text-[var(--text)] flex flex-col gap-4 max-h-[85vh] overflow-y-auto">
            <div className="flex items-center justify-between pb-2.5 border-b border-[var(--line)]">
              <div className="flex items-center gap-2.5">
                <Clock className="w-4 h-4 text-[var(--ember-text)] stroke-[1.75] shrink-0" />
                <div>
                  <h3 className="text-sm font-semibold uppercase tracking-wider text-[var(--text)]">
                    Execution Inspector • Planned vs Actual
                  </h3>
                  <p className="text-[11px] text-[var(--text-2)] truncate max-w-xs">
                    {inspectingTask.title}
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setInspectingTask(null)}
                className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors border border-[var(--line)]"
                aria-label="Close inspector"
              >
                <X className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>

            {/* Immutability Guarantee Callout */}
            <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs flex items-start gap-2.5">
              <Shield className="w-4 h-4 text-[var(--ok)] shrink-0 mt-0.5 stroke-[1.75]" />
              <div>
                <div className="font-semibold text-[var(--ok)]">Planned Schedule Invariance Guarantee</div>
                <div className="text-[11px] text-[var(--text-2)] mt-0.5 tabular-nums">
                  Planned schedule is preserved immutably at <span className="font-mono text-[var(--text)] font-semibold">{inspectingTask.scheduledTime || '09:00'}–{inspectingTask.plannedEndTime || calculateEndTime(inspectingTask.scheduledTime || '09:00', inspectingTask.estimatedDurationMinutes || 60)}</span>. Actual execution ({inspectActualDuration}m) is recorded separately and never rewrites your planned timeline.
                </div>
              </div>
            </div>

            {/* Side-by-Side Comparison Grid */}
            <div className="grid grid-cols-2 gap-3">
              {/* Planned Box */}
              <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2">
                <div className="text-[10px] uppercase font-semibold tracking-wider text-[var(--text-2)]">
                  Planned Schedule
                </div>
                <div>
                  <div className="text-xs text-[var(--text-2)]">Time Window:</div>
                  <div className="text-sm font-mono font-semibold text-[var(--text)] tabular-nums">
                    {inspectingTask.scheduledTime || '09:00'} → {inspectingTask.plannedEndTime || calculateEndTime(inspectingTask.scheduledTime || '09:00', inspectingTask.estimatedDurationMinutes || 60)}
                  </div>
                </div>
                <div>
                  <div className="text-xs text-[var(--text-2)]">Planned Duration:</div>
                  <div className="text-lg font-mono font-semibold text-[var(--ember-text)] tabular-nums">
                    {inspectingTask.estimatedDurationMinutes || 60}m
                  </div>
                </div>
                <div className="text-[10px] text-[var(--text-2)] tabular-nums">
                  Target Slot: {inspectingTask.date}
                </div>
              </div>

              {/* Actual Box */}
              <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2">
                <div className="text-[10px] uppercase font-semibold tracking-wider text-[var(--ok)]">
                  Actual Execution
                </div>
                <div>
                  <div className="text-xs text-[var(--text-2)]">Actual Time:</div>
                  <div className="text-sm font-mono font-semibold text-[var(--text)] tabular-nums">
                    {inspectingTask.actualStartTime || inspectingTask.scheduledTime || '09:00'} → {inspectingTask.actualEndTime || calculateEndTime(inspectingTask.actualStartTime || inspectingTask.scheduledTime || '09:00', inspectActualDuration)}
                  </div>
                </div>
                <div>
                  <div className="text-xs text-[var(--text-2)]">Actual Duration:</div>
                  <div className="text-lg font-mono font-semibold text-[var(--ok)] tabular-nums">
                    {inspectActualDuration}m
                  </div>
                </div>
                <div className="text-[10px] font-semibold tabular-nums">
                  Variance: <span className={inspectActualDuration - (inspectingTask.estimatedDurationMinutes || 60) < 0 ? 'text-[var(--ok)]' : inspectActualDuration - (inspectingTask.estimatedDurationMinutes || 60) > 0 ? 'text-[var(--ember-text)]' : 'text-[var(--primary)]'}>
                    {inspectActualDuration - (inspectingTask.estimatedDurationMinutes || 60) < 0
                      ? `−${Math.abs(inspectActualDuration - (inspectingTask.estimatedDurationMinutes || 60))}m (under plan)`
                      : inspectActualDuration - (inspectingTask.estimatedDurationMinutes || 60) > 0
                      ? `+${inspectActualDuration - (inspectingTask.estimatedDurationMinutes || 60)}m (over plan)`
                      : 'Exact match (0m)'}
                  </span>
                </div>
              </div>
            </div>

            {/* Adjust Actual Duration Control */}
            <div>
              <label className="text-[11px] font-semibold text-[var(--text-2)] flex items-center justify-between">
                <span>Adjust Actual Duration:</span>
                <span className="font-mono text-[var(--text)] font-semibold tabular-nums">{inspectActualDuration} minutes</span>
              </label>
              <div className="flex items-center gap-1.5 mt-1.5 flex-wrap">
                {[15, 25, 30, 45, 60, 90, 120].map(mins => (
                  <button
                    key={mins}
                    type="button"
                    onClick={() => setInspectActualDuration(mins)}
                    className={`px-3 py-1.5 min-h-[44px] rounded-lg text-xs font-mono font-semibold transition-colors tabular-nums ${
                      inspectActualDuration === mins
                        ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                        : 'bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-[var(--text-2)] border border-[var(--line)]'
                    }`}
                  >
                    {mins}m
                  </button>
                ))}
              </div>
            </div>

            {/* 7 Outcomes Selector */}
            <div>
              <label className="text-[11px] font-semibold text-[var(--text-2)] mb-1.5 block">
                Execution Outcome (7 Distinct States):
              </label>
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-1.5">
                {[
                  { id: 'completed', label: 'Completed', Icon: Trophy, color: 'border-[var(--ok)]/40 text-[var(--ok)]' },
                  { id: 'overran', label: 'Overran', Icon: Clock, color: 'border-[var(--ember)]/40 text-[var(--ember-text)]' },
                  { id: 'partly_done', label: 'Partly Done', Icon: Hourglass, color: 'border-[var(--warn)]/40 text-[var(--warn)]' },
                  { id: 'replaced', label: 'Replaced', Icon: ArrowLeftRight, color: 'border-[var(--line-strong)] text-[var(--text)]' },
                  { id: 'blocked', label: 'Blocked', Icon: Ban, color: 'border-[var(--danger)]/40 text-[var(--danger)]' },
                  { id: 'postponed', label: 'Postponed', Icon: FastForward, color: 'border-[var(--line-strong)] text-[var(--text-2)]' },
                  { id: 'abandoned', label: 'Abandoned', Icon: X, color: 'border-[var(--line)] text-[var(--text-2)]' }
                ].map(opt => {
                  const Icon = opt.Icon;
                  return (
                    <button
                      key={opt.id}
                      type="button"
                      onClick={() => setInspectOutcome(opt.id as TimeBlockExecutionOutcome)}
                      className={`p-2.5 rounded-lg border text-xs font-semibold flex items-center gap-1.5 transition-colors text-left min-h-[44px] ${
                        inspectOutcome === opt.id
                          ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                          : `bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] ${opt.color}`
                      }`}
                    >
                      <Icon className="w-3.5 h-3.5 stroke-[1.75] shrink-0" />
                      <span className="truncate">{opt.label}</span>
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Conditional input if replaced */}
            {inspectOutcome === 'replaced' && (
              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)]">Replaced By (What was done instead?):</label>
                <input
                  type="text"
                  value={inspectReplacedBy}
                  onChange={e => setInspectReplacedBy(e.target.value)}
                  placeholder="e.g. Urgent client bug fix"
                  className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                />
              </div>
            )}

            {/* Conditional input if blocked */}
            {inspectOutcome === 'blocked' && (
              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)]">Blocked By (Cause of blockage):</label>
                <input
                  type="text"
                  value={inspectBlockedBy}
                  onChange={e => setInspectBlockedBy(e.target.value)}
                  placeholder="e.g. Waiting on API credentials"
                  className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                />
              </div>
            )}

            {/* Execution Notes */}
            <div>
              <label className="text-[11px] font-semibold text-[var(--text-2)]">
                Execution Notes & Observations:
              </label>
              <textarea
                value={inspectNotes}
                onChange={e => setInspectNotes(e.target.value)}
                placeholder="Add factual context, obstacles, or insights about how this block went..."
                rows={2}
                className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none focus:border-[var(--primary)]"
              />
            </div>

            {/* Modal Actions */}
            <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
              <button
                type="button"
                onClick={() => setInspectingTask(null)}
                className="px-3.5 py-2 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-xs font-semibold text-[var(--text-2)] border border-[var(--line)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleSaveInspectorOutcome}
                className="px-4 py-2 min-h-[44px] rounded-lg bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)] hover:opacity-90 flex items-center gap-1.5 transition-opacity"
              >
                <CheckCircle2 className="w-4 h-4 stroke-[1.75]" />
                <span>Save Execution Record</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* BQ-011: Interactive Focus Session Sprint Modal */}
      <FocusSessionModal
        isOpen={focusModalOpen}
        onClose={() => {
          setFocusModalOpen(false);
          setFocusTargetTask(null);
        }}
        initialTask={focusTargetTask}
        onSessionComplete={handleFocusComplete}
      />

      {/* Plan Unified Block Editor Sheet (Wave & Dial) */}
      <TimeBlockEditSheet
        isOpen={isPlanEditSheetOpen}
        editingBlock={planSheetBlock}
        selectedDate={selectedDate}
        presetStartTime={planSheetPresetStart}
        presetDuration={planSheetPresetDuration}
        categories={state.categories}
        activeSystems={(appState.systems || []).filter(s => s.status !== 'archived')}
        practiceOptions={(appState.nodes || []).filter(n => n.p !== '0' && !n.isArchived).slice(0, 40)}
        readOnlyReminderOptions={(appState.rm || []).map(r => ({ id: r.id, label: r.n }))}
        allTasks={state.tasks}
        onClose={() => {
          setPlanSheetBlock(null);
          setIsPlanEditSheetOpen(false);
        }}
        onSave={handleSavePlanSheet}
        onQuickReschedule={(blk, target) => {
          setState(prev => ({
            ...prev,
            tasks: rescheduleTimeBlock(prev.tasks, blk.id, {
              ...target,
              ...(target.mode === 'next_free'
                ? { nowMinutes: systemClockMinutes, todayStr: getTodayStr() }
                : {})
            })
          }));
          setPlanSheetBlock(null);
          setIsPlanEditSheetOpen(false);
        }}
      />

      {/* === MODAL 1: CONSECUTIVE BLOCK SPLITTER (Per Spec Priority 1) === */}
      {isConsecutiveSplitOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60">
          <div className="w-full max-w-xl max-h-[90vh] overflow-y-auto rounded-xl bg-[var(--surface)] border border-[var(--line)] p-5 flex flex-col gap-4">
            <div className="flex items-start justify-between">
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] flex items-center justify-center shrink-0">
                  <Split className="w-4 h-4 stroke-[1.75]" />
                </div>
                <div>
                  <h3 className="text-sm font-semibold text-[var(--text)]">
                    Split Consecutive Time Blocks
                  </h3>
                  <p className="text-[11px] text-[var(--text-2)]">
                    Divide a period into independently tracked blocks with consecutive recalculation
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setIsConsecutiveSplitOpen(false)}
                className="min-w-[44px] min-h-[44px] rounded-lg hover:bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                aria-label="Close consecutive block splitter"
              >
                <X className="w-5 h-5 stroke-[1.75]" />
              </button>
            </div>

            {/* Range Start Time */}
            <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col sm:flex-row sm:items-center justify-between gap-2.5">
              <div>
                <label className="text-xs font-semibold text-[var(--text)] block">
                  Series Start Time:
                </label>
                <p className="text-[11px] text-[var(--text-2)]">
                  Subsequent blocks will automatically start when the prior block ends
                </p>
              </div>
              <input
                type="time"
                value={splitRangeStartTime}
                onChange={e => setSplitRangeStartTime(e.target.value)}
                className="py-2 px-3 rounded-lg bg-[var(--surface)] border border-[var(--line)] font-mono font-semibold text-xs text-[var(--text)] min-h-[44px] outline-none"
              />
            </div>

            {/* Consecutive Segments List */}
            <div className="flex flex-col gap-2.5">
              <div className="flex items-center justify-between px-1">
                <span className="text-xs font-semibold text-[var(--text-2)] uppercase tracking-wider tabular-nums">
                  Consecutive Segments ({splitSegments.length})
                </span>
                <button
                  type="button"
                  onClick={() => {
                    const newOrder = splitSegments.length + 1;
                    setSplitSegments(prev => [
                      ...prev,
                      {
                        title: `Block ${newOrder}`,
                        durationMinutes: 15,
                        category: 'deep-work',
                        hardAlarmEnabled: false
                      }
                    ]);
                  }}
                  className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] hover:opacity-90 font-semibold text-xs flex items-center gap-1 border border-[var(--ember)]/30"
                >
                  <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Add Segment</span>
                </button>
              </div>

              {(() => {
                let currentCursor = splitRangeStartTime;
                return splitSegments.map((segment, idx) => {
                  const segStart = currentCursor;
                  const segEnd = calculateEndTime(segStart, segment.durationMinutes);
                  currentCursor = segEnd;

                  return (
                    <div
                      key={idx}
                      className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <div className="flex items-center gap-2">
                          <span className="w-6 h-6 rounded-md bg-[var(--ember)] text-[var(--on-ember)] text-xs font-semibold flex items-center justify-center tabular-nums">
                            {idx + 1}
                          </span>
                          <span className="text-xs font-mono font-semibold text-[var(--text)] tabular-nums">
                            {segStart} – {segEnd} ({segment.durationMinutes}m)
                          </span>
                        </div>

                        {splitSegments.length > 1 && (
                          <button
                            type="button"
                            onClick={() => {
                              setSplitSegments(prev => prev.filter((_, i) => i !== idx));
                            }}
                            className="min-w-[44px] min-h-[44px] rounded-lg hover:bg-[var(--surface)] text-[var(--text-2)] hover:text-[var(--danger)] flex items-center justify-center"
                            title="Remove this segment"
                            aria-label={`Remove segment ${idx + 1}`}
                          >
                            <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                          </button>
                        )}
                      </div>

                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                        <input
                          type="text"
                          value={segment.title}
                          onChange={e => {
                            const val = e.target.value;
                            setSplitSegments(prev =>
                              prev.map((s, i) => (i === idx ? { ...s, title: val } : s))
                            );
                          }}
                          placeholder={`Segment ${idx + 1} Title`}
                          className="py-2 px-3 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                        />

                        <select
                          value={segment.category}
                          onChange={e => {
                            const cat = e.target.value;
                            setSplitSegments(prev =>
                              prev.map((s, i) => (i === idx ? { ...s, category: cat } : s))
                            );
                          }}
                          className="py-2 px-3 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                        >
                          {state.categories.map(c => (
                            <option key={c.id} value={c.id}>
                              {c.name}
                            </option>
                          ))}
                        </select>
                      </div>

                      {/* Duration and Hard Alarm row */}
                      <div className="flex flex-wrap items-center justify-between gap-2 pt-1 border-t border-[var(--line)]">
                        <div className="flex items-center gap-1 flex-wrap">
                          <span className="text-[11px] text-[var(--text-2)]">Duration:</span>
                          {[10, 15, 20, 25, 30, 45, 60].map(mins => (
                            <button
                              key={mins}
                              type="button"
                              onClick={() => {
                                setSplitSegments(prev =>
                                  prev.map((s, i) =>
                                    i === idx ? { ...s, durationMinutes: mins } : s
                                  )
                                );
                              }}
                              className={`px-2.5 py-1 min-h-[44px] rounded-md text-[11px] font-mono transition-colors tabular-nums ${
                                segment.durationMinutes === mins
                                  ? 'bg-[var(--ember)] text-[var(--on-ember)] font-semibold'
                                  : 'bg-[var(--surface)] text-[var(--text-2)] border border-[var(--line)]'
                              }`}
                            >
                              {mins}m
                            </button>
                          ))}
                        </div>

                        <label className="flex items-center gap-1.5 cursor-pointer text-[11px] font-semibold text-[var(--text-2)] select-none min-h-[44px]">
                          <input
                            type="checkbox"
                            checked={segment.hardAlarmEnabled}
                            onChange={e => {
                              const checked = e.target.checked;
                              setSplitSegments(prev =>
                                prev.map((s, i) =>
                                  i === idx ? { ...s, hardAlarmEnabled: checked } : s
                                )
                              );
                            }}
                            className="w-4 h-4 rounded border-[var(--line)] accent-[var(--danger)]"
                          />
                          <ShieldAlert className="w-3.5 h-3.5 text-[var(--danger)] stroke-[1.75]" />
                          <span>Hard Alarm</span>
                        </label>
                      </div>
                    </div>
                  );
                });
              })()}
            </div>

            {/* Total Series Span Preview */}
            {(() => {
              const totalMins = splitSegments.reduce((acc, s) => acc + s.durationMinutes, 0);
              const finalEnd = calculateEndTime(splitRangeStartTime, totalMins);
              return (
                <div className="p-3 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/30 flex items-center justify-between text-xs tabular-nums">
                  <span className="font-semibold text-[var(--ember-text)]">
                    Series Total: {splitSegments.length} blocks • {totalMins} mins
                  </span>
                  <span className="font-mono font-semibold text-[var(--text)]">
                    {splitRangeStartTime} → {finalEnd}
                  </span>
                </div>
              );
            })()}

            {/* Actions */}
            <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
              <button
                type="button"
                onClick={() => setIsConsecutiveSplitOpen(false)}
                className="px-4 py-2 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-xs font-semibold text-[var(--text-2)] border border-[var(--line)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleSaveConsecutiveSeries}
                className="px-5 py-2 min-h-[44px] rounded-lg bg-[var(--ember)] hover:opacity-90 text-[var(--on-ember)] font-semibold text-xs transition-opacity flex items-center gap-1.5 tabular-nums"
              >
                <CheckCircle2 className="w-4 h-4 stroke-[1.75]" />
                <span>Create {splitSegments.length} Consecutive Blocks</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* === MODAL 2: MANDATORY END-OF-BLOCK CHECK-IN (Per Spec Priority 1) === */}
      {checkInModalTask && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60">
          <div className="w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-xl bg-[var(--surface)] border border-[var(--line)] p-5 flex flex-col gap-4">
            <div className="flex items-start justify-between">
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] flex items-center justify-center shrink-0">
                  <Bell className="w-4 h-4 stroke-[1.75]" />
                </div>
                <div>
                  <h3 className="text-sm font-semibold text-[var(--text)]">
                    End-of-Block Check-In
                  </h3>
                  <p className="text-[11px] text-[var(--text-2)]">
                    Accountability log for scheduled block
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setCheckInModalTask(null)}
                className="min-w-[44px] min-h-[44px] rounded-lg hover:bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                aria-label="Close check-in modal"
              >
                <X className="w-5 h-5 stroke-[1.75]" />
              </button>
            </div>

            {/* === SECTION 1: WHAT I PLANNED (Read-Only) === */}
            <div className="p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2">
              <div className="flex items-center justify-between">
                <span className="text-[10px] font-semibold uppercase tracking-wider text-[var(--text-2)] flex items-center gap-1">
                  <List className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>What I Planned</span>
                </span>
                {(() => {
                  const plannedTag = getCategoryTag(checkInModalTask.category);
                  return (
                    <span className="text-[10px] font-semibold px-2 py-0.5 rounded-md bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)]">
                      {plannedTag?.name}
                    </span>
                  );
                })()}
              </div>

              <span className="text-sm font-semibold text-[var(--text)]">
                {checkInModalTask.title}
              </span>

              <div className="flex flex-wrap items-center gap-2 text-[11px] font-mono text-[var(--text-2)] pt-1 border-t border-[var(--line)] tabular-nums">
                <span className="font-semibold text-[var(--text)]">
                  {checkInModalTask.scheduledTime || 'Unscheduled'} – {checkInModalTask.plannedEndTime || calculateEndTime(checkInModalTask.scheduledTime, checkInModalTask.estimatedDurationMinutes)}
                </span>
                <span>•</span>
                <span>Planned: {checkInModalTask.estimatedDurationMinutes}m</span>
                {checkInModalTask.orderInSeries && (
                  <>
                    <span>•</span>
                    <span className="text-[var(--ember-text)] font-semibold">
                      Block {checkInModalTask.orderInSeries} of {checkInModalTask.seriesTotalBlocks}
                    </span>
                  </>
                )}
              </div>

              {checkInModalTask.notes && (
                <div className="text-[11px] text-[var(--text-2)] italic pt-1">
                  "{checkInModalTask.notes}"
                </div>
              )}
            </div>

            {/* === SECTION 2: WHAT I ACTUALLY DID (Editable) === */}
            <div className="flex flex-col gap-3.5">
              <div className="flex items-center justify-between">
                <span className="text-[11px] font-semibold uppercase tracking-wider text-[var(--ok)] flex items-center gap-1">
                  <Edit3 className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>What I Actually Did</span>
                </span>
              </div>

              {/* Fast 1-Tap "Same as planned" button */}
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setCheckInActualActivity(checkInModalTask.title);
                  setCheckInActualCategory(checkInModalTask.category);
                  setCheckInActualMinutes(checkInModalTask.estimatedDurationMinutes);
                  setCheckInOutcome('completed');
                  showToast('Prefilled: Same as planned');
                }}
                className="w-full py-2.5 px-3 min-h-[44px] rounded-xl bg-[var(--surface-sunken)] text-[var(--ok)] hover:bg-[var(--primary)] hover:text-[var(--on-primary)] border border-[var(--ok)]/30 text-xs font-semibold flex items-center justify-center gap-2 transition-colors"
              >
                <Zap className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Same as planned (1-tap complete)</span>
              </button>

              {/* 7 Outcomes */}
              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)] mb-1.5 block">
                  Execution Outcome:
                </label>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-1.5">
                  {[
                    { id: 'completed', label: 'Completed', Icon: Trophy },
                    { id: 'overran', label: 'Overran', Icon: Clock },
                    { id: 'partly_done', label: 'Partly Done', Icon: Hourglass },
                    { id: 'replaced', label: 'Replaced', Icon: ArrowLeftRight },
                    { id: 'blocked', label: 'Blocked', Icon: Ban },
                    { id: 'postponed', label: 'Postponed', Icon: FastForward },
                    { id: 'abandoned', label: 'Abandoned', Icon: X }
                  ].map(opt => {
                    const Icon = opt.Icon;
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        onClick={() => setCheckInOutcome(opt.id as TimeBlockExecutionOutcome)}
                        className={`p-2 rounded-lg border text-xs font-semibold flex items-center gap-1.5 transition-colors text-left min-h-[44px] ${
                          checkInOutcome === opt.id
                            ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                            : 'bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-[var(--text-2)] border-[var(--line)]'
                        }`}
                      >
                        <Icon className="w-3.5 h-3.5 stroke-[1.75] shrink-0" />
                        <span className="truncate">{opt.label}</span>
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Actual Activity Title */}
              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                  Actual Activity:
                </label>
                <input
                  type="text"
                  value={checkInActualActivity}
                  onChange={e => setCheckInActualActivity(e.target.value)}
                  placeholder="e.g. Worked through core authentication bug"
                  className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px] focus:border-[var(--primary)]"
                />
              </div>

              {/* Actual Category with Inline Custom Category Creator */}
              <div className="flex flex-col gap-1.5">
                <div className="flex items-center justify-between">
                  <label className="text-[11px] font-semibold text-[var(--text-2)]">Actual Category</label>
                  <button
                    type="button"
                    onClick={() => setIsCheckInAddingCategory(!isCheckInAddingCategory)}
                    className="text-xs font-semibold text-[var(--ember-text)] hover:underline min-h-[44px] px-2"
                  >
                    {isCheckInAddingCategory ? '− Cancel' : '+ New Category'}
                  </button>
                </div>

                {isCheckInAddingCategory ? (
                  <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--ember)]/40 flex flex-col gap-2">
                    <span className="text-[10px] font-semibold text-[var(--ember-text)] uppercase tracking-wider">
                      Add New Category Tag
                    </span>
                    <div className="flex gap-2">
                      <input
                        type="text"
                        placeholder="Category name..."
                        value={checkInNewCatName}
                        onChange={e => setCheckInNewCatName(e.target.value)}
                        className="flex-1 py-1.5 px-2.5 min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] outline-none"
                      />
                      <select
                        value={checkInNewCatIcon}
                        onChange={e => setCheckInNewCatIcon(e.target.value)}
                        className="py-1.5 px-2 min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                        aria-label="Category symbol"
                      >
                        {['•', '#', '+', '*', '>', '◆', '○', '□'].map(ic => (
                          <option key={ic} value={ic}>{ic}</option>
                        ))}
                      </select>
                    </div>
                    <button
                      type="button"
                      onClick={handleCheckInCreateCategoryInline}
                      className="py-1.5 px-3 min-h-[44px] rounded-lg bg-[var(--ember)] text-[var(--on-ember)] text-xs font-semibold self-end"
                    >
                      Save & Apply
                    </button>
                  </div>
                ) : (
                  <select
                    value={checkInActualCategory}
                    onChange={e => setCheckInActualCategory(e.target.value)}
                    className="w-full py-2 px-2.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none"
                  >
                    {state.categories.map(c => (
                      <option key={c.id} value={c.id}>
                        {c.name} {c.isCustom ? '(Custom)' : ''}
                      </option>
                    ))}
                  </select>
                )}
              </div>

              {/* Actual Duration & Variance Display */}
              <div>
                <div className="flex flex-wrap items-center justify-between gap-2 mb-1.5">
                  <label className="text-[11px] font-semibold text-[var(--text-2)]">
                    Actual Time Spent:
                  </label>
                  {(() => {
                    const diff = checkInActualMinutes - checkInModalTask.estimatedDurationMinutes;
                    return (
                      <div className="flex items-center gap-1.5 text-xs font-mono font-semibold tabular-nums">
                        <span className="text-[var(--text)]">{checkInActualMinutes} mins</span>
                        <span className={`px-2 py-0.5 rounded-md text-[10px] border ${
                          diff === 0
                            ? 'bg-[var(--surface-sunken)] border-[var(--ok)]/30 text-[var(--ok)]'
                            : diff > 0
                            ? 'bg-[var(--ember-soft)] border-[var(--ember)]/30 text-[var(--ember-text)]'
                            : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)]'
                        }`}>
                          Planned: {checkInModalTask.estimatedDurationMinutes}m ({diff >= 0 ? `+${diff}` : `${diff}`}m)
                        </span>
                      </div>
                    );
                  })()}
                </div>

                <div className="flex items-center gap-1.5 flex-wrap">
                  <button
                    type="button"
                    onClick={() => setCheckInActualMinutes(Math.max(5, checkInActualMinutes - 5))}
                    className="px-2.5 py-1.5 min-h-[44px] rounded-lg text-xs font-mono font-semibold bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)] hover:text-[var(--text)] tabular-nums"
                  >
                    −5m
                  </button>
                  <button
                    type="button"
                    onClick={() => setCheckInActualMinutes(checkInActualMinutes + 5)}
                    className="px-2.5 py-1.5 min-h-[44px] rounded-lg text-xs font-mono font-semibold bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)] hover:text-[var(--text)] tabular-nums"
                  >
                    +5m
                  </button>
                  {[5, 10, 15, 20, 25, 30, 45, 60, 90, 120].map(m => (
                    <button
                      key={m}
                      type="button"
                      onClick={() => setCheckInActualMinutes(m)}
                      className={`px-2.5 py-1.5 min-h-[44px] rounded-lg text-xs font-mono font-semibold transition-colors tabular-nums ${
                        checkInActualMinutes === m
                          ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                          : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)]'
                      }`}
                    >
                      {m}m
                    </button>
                  ))}
                </div>
              </div>

              {/* Obstacle / Context Reason if not cleanly completed */}
              {checkInOutcome !== 'completed' && (
                <div>
                  <label className="text-[11px] font-semibold text-[var(--ember-text)] block">
                    Obstacle / Context Reason:
                  </label>
                  <input
                    type="text"
                    value={checkInContextReason}
                    onChange={e => setCheckInContextReason(e.target.value)}
                    placeholder="e.g. Interrupted by urgent phone call, low focus"
                    className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--ember)]/30 text-xs text-[var(--text)] outline-none min-h-[44px]"
                  />
                </div>
              )}

              {/* Scope 2 Actual Notes */}
              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                  Actual Execution Notes (Scope 2: Independent from planned notes):
                </label>
                <textarea
                  value={checkInNotes}
                  onChange={e => setCheckInNotes(e.target.value)}
                  placeholder="Observations, lessons, or thoughts strictly regarding this specific block's execution..."
                  rows={2}
                  className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none focus:border-[var(--primary)]"
                />
              </div>
            </div>

            {/* Actions */}
            <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
              <button
                type="button"
                onClick={() => setCheckInModalTask(null)}
                className="px-3.5 py-2 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-xs font-semibold text-[var(--text-2)] border border-[var(--line)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleSaveBlockCheckIn}
                className="px-4 py-2 min-h-[44px] rounded-lg bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)] hover:opacity-90 flex items-center gap-1.5 transition-opacity"
              >
                <CheckCircle2 className="w-4 h-4 stroke-[1.75]" />
                <span>Save Accountability Check-In</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* === MODAL 3: PAST-TIME LOGGING CREATE / EDIT (Slice 2) === */}
      {isUnplannedModalOpen && (() => {
        const editingLog = editingPastLogId
          ? (state.unplannedTimeLogs || []).find(l => l.id === editingPastLogId)
          : undefined;
        const sameDayPlanned = sortTimeBlockTasksChronologically(
          state.tasks.filter(t => t.date === selectedDate && t.inTimeline)
        );
        const existingTaskOptions = [
          ...state.tasks.filter(t => !t.inTimeline).slice(0, 10).map(t => ({
            id: t.id,
            label: `Unscheduled block: ${t.title}`,
            cat: t.category
          })),
          ...(appState.connectedTasks || []).filter(t => t.status !== 'done').slice(0, 10).map(t => ({
            id: t.id,
            label: `Task: ${t.title}`,
            cat: 'deep-work'
          })),
          ...(appState.nodes || []).filter(n => !n.isArchived && n.n).slice(0, 8).map(n => ({
            id: n.id,
            label: `Practice: ${n.n}`,
            cat: 'health'
          }))
        ];
        const linkCheck = resolvePastTimeLinkStatus(
          {
            id: editingLog?.id || 'draft',
            date: selectedDate,
            startTime: '',
            endTime: '',
            durationMinutes: unplannedDurationMinutes,
            title: unplannedTitle,
            category: unplannedCategory,
            createdAt: editingLog?.createdAt || '',
            origin: unplannedOrigin,
            linkedBlockId: unplannedOrigin === 'planned' ? unplannedLinkedBlockId || undefined : undefined,
            linkedTaskId: unplannedOrigin === 'existing_task' ? unplannedLinkedTaskId || undefined : undefined
          },
          state.tasks,
          appState.connectedTasks || [],
          appState.nodes || []
        );

        const conflict =
          unplannedPrecision === 'exact' && isValidHHMM(unplannedStartTime)
            ? checkUnplannedTimeOverlap(
                {
                  date: selectedDate,
                  startTime: unplannedStartTime.trim(),
                  endTime: unplannedEndTime.trim(),
                  durationMinutes: unplannedDurationMinutes
                },
                state.tasks
              )
            : { hasOverlap: false, hasConflict: false, conflictDetails: '' };

        return (
          <div
            className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-0 sm:p-4 bg-black/60"
            role="dialog"
            aria-modal="true"
            aria-label={editingPastLogId ? 'Edit Past Time Log' : 'Log Past Time'}
          >
            <div className="w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-t-2xl sm:rounded-xl bg-[var(--surface)] border border-[var(--line)] p-5 flex flex-col gap-3.5">
              <div className="flex items-start justify-between gap-2">
                <div className="flex items-center gap-2.5">
                  <div className="w-9 h-9 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] flex items-center justify-center shrink-0">
                    <Clock className="w-4 h-4 stroke-[1.75]" />
                  </div>
                  <div>
                    <h3 className="text-sm font-semibold text-[var(--text)]">
                      {editingPastLogId ? 'Edit Past Time Log' : 'Log Past Time'}
                    </h3>
                    <p className="text-[11px] text-[var(--text-2)]">
                      Record what actually happened on {selectedDate} without changing planned blocks
                    </p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => {
                    setIsUnplannedModalOpen(false);
                    setEditingPastLogId(null);
                    setUnplannedValidationError(null);
                  }}
                  className="min-w-[44px] min-h-[44px] rounded-lg hover:bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                  aria-label="Close past time modal"
                >
                  <X className="w-5 h-5 stroke-[1.75]" />
                </button>
              </div>

              {/* Title */}
              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                  What happened? *
                </label>
                <input
                  type="text"
                  value={unplannedTitle}
                  onChange={e => {
                    setUnplannedTitle(e.target.value);
                    setUnplannedValidationError(null);
                  }}
                  placeholder="e.g. Client call, deep reading, recovery walk"
                  className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                />
              </div>

              {/* Time Precision */}
              <div className="flex flex-col gap-1.5">
                <span className="text-[11px] font-semibold text-[var(--text-2)]">
                  Time precision
                </span>
                <div className="grid grid-cols-2 gap-2">
                  {(
                    [
                      { id: 'approximate', label: 'Approximate window' },
                      { id: 'exact', label: 'Exact times' }
                    ] as const
                  ).map(opt => (
                    <button
                      key={opt.id}
                      type="button"
                      onClick={() => {
                        setUnplannedPrecision(opt.id);
                        setUnplannedValidationError(null);
                        if (opt.id === 'exact' && !unplannedStartTime) {
                          setUnplannedStartTime('14:00');
                          setUnplannedEndTime(calculateEndTime('14:00', unplannedDurationMinutes || 30));
                        }
                      }}
                      aria-pressed={unplannedPrecision === opt.id}
                      className={`min-h-[44px] px-3 py-1.5 rounded-lg border text-xs font-medium transition-colors ${
                        unplannedPrecision === opt.id
                          ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                          : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                      }`}
                    >
                      {opt.label}
                    </button>
                  ))}
                </div>

                {unplannedPrecision === 'approximate' ? (
                  <div className="flex flex-col gap-1.5 pt-1">
                    <div className="flex flex-wrap gap-1.5">
                      {(['morning', 'afternoon', 'evening', 'night', 'anytime'] as const).map(p => (
                        <button
                          key={p}
                          type="button"
                          onClick={() => setUnplannedPeriod(p)}
                          aria-pressed={unplannedPeriod === p}
                          className={`min-h-[44px] px-3 py-1.5 rounded-lg border text-xs font-medium transition-colors ${
                            unplannedPeriod === p
                              ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--ember-text)] font-semibold'
                              : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)]'
                          }`}
                        >
                          {formatPastTimePeriodLabel(p)}
                        </button>
                      ))}
                    </div>
                    <p className="text-[11px] text-[var(--text-2)]">
                      Counts toward daily totals without fabricating clock timestamps on your 24h bar.
                    </p>
                  </div>
                ) : (
                  <div className="flex flex-col gap-2 pt-1">
                    <div className="grid grid-cols-2 gap-3">
                      <div>
                        <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                          Start (HH:mm)
                        </label>
                        <input
                          type="time"
                          value={unplannedStartTime}
                          onChange={e => {
                            const nextStart = e.target.value;
                            setUnplannedStartTime(nextStart);
                            setUnplannedValidationError(null);
                            if (isValidHHMM(nextStart) && isValidHHMM(unplannedEndTime)) {
                              const diff = parseTimeMinutes(unplannedEndTime) - parseTimeMinutes(nextStart);
                              if (diff >= 5) setUnplannedDurationMinutes(Math.min(1440, diff));
                            }
                          }}
                          className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] font-mono font-semibold text-xs text-[var(--text)] outline-none min-h-[44px] tabular-nums"
                        />
                      </div>
                      <div>
                        <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                          End (HH:mm)
                        </label>
                        <input
                          type="time"
                          value={unplannedEndTime}
                          onChange={e => {
                            const nextEnd = e.target.value;
                            setUnplannedEndTime(nextEnd);
                            setUnplannedValidationError(null);
                            if (isValidHHMM(unplannedStartTime) && isValidHHMM(nextEnd)) {
                              const diff = parseTimeMinutes(nextEnd) - parseTimeMinutes(unplannedStartTime);
                              if (diff >= 5) setUnplannedDurationMinutes(Math.min(1440, diff));
                            }
                          }}
                          className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] font-mono font-semibold text-xs text-[var(--text)] outline-none min-h-[44px] tabular-nums"
                        />
                      </div>
                    </div>

                    {conflict.hasOverlap && (
                      <div className="p-2.5 rounded-lg bg-[var(--ember-soft)] border border-[var(--warn)]/40 text-[11px] text-[var(--warn)] flex items-start gap-2">
                        <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5 stroke-[1.75]" />
                        <span>{conflict.conflictDetails}</span>
                      </div>
                    )}
                  </div>
                )}
              </div>

              {/* Duration */}
              <div className="flex flex-col gap-1.5">
                <label className="text-[11px] font-semibold text-[var(--text-2)]">
                  Duration spent (minutes: 5–1440)
                </label>
                <div className="flex flex-wrap items-center gap-1.5">
                  {[15, 30, 45, 60, 90].map(preset => (
                    <button
                      key={preset}
                      type="button"
                      onClick={() => {
                        setUnplannedDurationMinutes(preset);
                        setUnplannedValidationError(null);
                        if (unplannedPrecision === 'exact' && isValidHHMM(unplannedStartTime)) {
                          setUnplannedEndTime(calculateEndTime(unplannedStartTime, preset));
                        }
                      }}
                      aria-pressed={unplannedDurationMinutes === preset}
                      className={`min-h-[44px] px-3 py-1.5 rounded-lg border text-xs font-mono tabular-nums ${
                        unplannedDurationMinutes === preset
                          ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                          : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)]'
                      }`}
                    >
                      {preset}m
                    </button>
                  ))}
                  <input
                    type="number"
                    min={5}
                    max={1440}
                    value={unplannedDurationMinutes || ''}
                    onChange={e => {
                      setUnplannedDurationMinutes(Number(e.target.value) || 0);
                      setUnplannedValidationError(null);
                    }}
                    className="w-24 py-2 px-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] font-mono text-xs text-[var(--text)] outline-none min-h-[44px] tabular-nums"
                  />
                </div>
              </div>

              {/* Origin & Non-Destructive Linkage */}
              <div className="flex flex-col gap-1.5">
                <span className="text-[11px] font-semibold text-[var(--text-2)]">
                  Origin (non-destructive)
                </span>
                <div className="grid grid-cols-3 gap-1.5">
                  {(
                    [
                      { id: 'unscheduled', label: 'Unscheduled' },
                      { id: 'planned', label: 'Planned block' },
                      { id: 'existing_task', label: 'Existing task' }
                    ] as const
                  ).map(opt => (
                    <button
                      key={opt.id}
                      type="button"
                      onClick={() => {
                        setUnplannedOrigin(opt.id);
                        if (opt.id !== 'planned') setUnplannedLinkedBlockId('');
                        if (opt.id !== 'existing_task') setUnplannedLinkedTaskId('');
                      }}
                      aria-pressed={unplannedOrigin === opt.id}
                      className={`min-h-[44px] px-2.5 py-1.5 rounded-lg border text-xs font-medium ${
                        unplannedOrigin === opt.id
                          ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--ember-text)] font-semibold'
                          : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)]'
                      }`}
                    >
                      {opt.label}
                    </button>
                  ))}
                </div>

                {unplannedOrigin === 'planned' && (
                  <div className="flex flex-col gap-1">
                    <select
                      value={unplannedLinkedBlockId}
                      onChange={e => {
                        const id = e.target.value;
                        setUnplannedLinkedBlockId(id);
                        const match = sameDayPlanned.find(b => b.id === id);
                        if (match && !unplannedTitle.trim()) setUnplannedTitle(match.title);
                        if (match && unplannedCategory === 'admin') setUnplannedCategory(match.category);
                      }}
                      className="w-full py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                    >
                      <option value="">Select planned block on {selectedDate} (optional)</option>
                      {sameDayPlanned.map(b => (
                        <option key={b.id} value={b.id}>
                          {b.scheduledTime} · {b.title}
                        </option>
                      ))}
                    </select>
                    <p className="text-[10px] text-[var(--text-2)]">
                      Links for honest review only — original planned block timing stays untouched.
                    </p>
                  </div>
                )}

                {unplannedOrigin === 'existing_task' && (
                  <select
                    value={unplannedLinkedTaskId}
                    onChange={e => {
                      const id = e.target.value;
                      setUnplannedLinkedTaskId(id);
                      const opt = existingTaskOptions.find(o => o.id === id);
                      if (opt && !unplannedTitle.trim()) {
                        setUnplannedTitle(opt.label.split(': ').slice(1).join(': '));
                      }
                    }}
                    className="w-full py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                  >
                    <option value="">Select backlog task or practice (optional)</option>
                    {existingTaskOptions.map(o => (
                      <option key={o.id} value={o.id}>
                        {o.label}
                      </option>
                    ))}
                  </select>
                )}

                {linkCheck.isOrphaned && (
                  <div className="p-2.5 rounded-lg bg-[var(--ember-soft)] border border-[var(--warn)]/40 text-[11px] text-[var(--warn)]">
                    Original item removed — past log history preserved.
                  </div>
                )}
              </div>

              {/* Outcome & Completion % */}
              <div className="flex flex-col gap-1.5">
                <span className="text-[11px] font-semibold text-[var(--text-2)]">Outcome</span>
                <div className="flex flex-wrap gap-1.5">
                  {(
                    [
                      ['completed', 'Completed'],
                      ['partly_done', 'Partly done'],
                      ['interrupted', 'Interrupted'],
                      ['overran', 'Overran'],
                      ['blocked', 'Blocked'],
                      ['replaced', 'Replaced'],
                      ['abandoned', 'Abandoned']
                    ] as const
                  ).map(([id, label]) => (
                    <button
                      key={id}
                      type="button"
                      onClick={() => {
                        setUnplannedOutcome(id);
                        if (id === 'interrupted') setUnplannedInterrupted(true);
                      }}
                      aria-pressed={unplannedOutcome === id}
                      className={`min-h-[44px] px-3 py-1.5 rounded-lg border text-xs font-medium ${
                        unplannedOutcome === id
                          ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                          : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)]'
                      }`}
                    >
                      {label}
                    </button>
                  ))}
                </div>

                {(unplannedOutcome === 'partly_done' || unplannedOutcome === 'interrupted') && (
                  <div className="flex items-center gap-1.5 pt-1 flex-wrap">
                    <span className="text-[11px] text-[var(--text-2)]">Completion:</span>
                    {['25', '50', '75'].map(pct => (
                      <button
                        key={pct}
                        type="button"
                        onClick={() => setUnplannedPartialPercent(pct)}
                        aria-pressed={unplannedPartialPercent === pct}
                        className={`min-h-[44px] px-3 py-1.5 rounded-lg border text-xs font-mono tabular-nums ${
                          unplannedPartialPercent === pct
                            ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--ember-text)] font-semibold'
                            : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)]'
                        }`}
                      >
                        {pct}%
                      </button>
                    ))}
                    <input
                      type="number"
                      min={0}
                      max={100}
                      value={unplannedPartialPercent}
                      onChange={e => setUnplannedPartialPercent(e.target.value)}
                      placeholder="0–100%"
                      className="w-20 py-2 px-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] font-mono text-xs text-[var(--text)] outline-none min-h-[44px] tabular-nums"
                    />
                  </div>
                )}
              </div>

              {/* Execution Details & Friction */}
              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                  What was actually done (optional)
                </label>
                <input
                  type="text"
                  value={unplannedWhatWasDone}
                  onChange={e => setUnplannedWhatWasDone(e.target.value)}
                  placeholder="Concrete progress or outcome achieved"
                  className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                />
              </div>

              <label className="min-h-[44px] flex items-center justify-between gap-2 px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] cursor-pointer">
                <span className="text-xs font-medium text-[var(--text)]">Interrupted or derailed?</span>
                <input
                  type="checkbox"
                  checked={unplannedInterrupted}
                  onChange={e => setUnplannedInterrupted(e.target.checked)}
                  className="w-4 h-4 accent-[var(--primary)]"
                />
              </label>

              <div className="flex flex-col gap-1.5">
                <span className="text-[11px] font-semibold text-[var(--text-2)]">
                  Friction tags (optional)
                </span>
                <div className="flex flex-wrap gap-1.5">
                  {DEFAULT_PAST_TIME_FRICTION_TAGS.map(tag => {
                    const active = unplannedFrictionTags.includes(tag.id);
                    return (
                      <button
                        key={tag.id}
                        type="button"
                        onClick={() =>
                          setUnplannedFrictionTags(prev =>
                            active ? prev.filter(id => id !== tag.id) : [...prev, tag.id]
                          )
                        }
                        aria-pressed={active}
                        className={`min-h-[44px] px-3 py-1.5 rounded-lg border text-xs font-medium ${
                          active
                            ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--ember-text)] font-semibold'
                            : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)]'
                        }`}
                      >
                        {tag.label}
                      </button>
                    );
                  })}
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                <div>
                  <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                    What got in the way? (optional)
                  </label>
                  <input
                    type="text"
                    value={unplannedFrictionReason}
                    onChange={e => setUnplannedFrictionReason(e.target.value)}
                    placeholder="Root cause or blocker"
                    className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                  />
                </div>
                <div>
                  <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                    Next adjustment (optional)
                  </label>
                  <input
                    type="text"
                    value={unplannedNextAdjustment}
                    onChange={e => setUnplannedNextAdjustment(e.target.value)}
                    placeholder="Calm adjustment for next time"
                    className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                <div>
                  <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                    Category
                  </label>
                  <select
                    value={unplannedCategory}
                    onChange={e => setUnplannedCategory(e.target.value)}
                    className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                  >
                    {state.categories
                      .filter(c => !c.isArchived)
                      .map(c => (
                        <option key={c.id} value={c.id}>
                          {c.name}
                        </option>
                      ))}
                  </select>
                </div>
                <div>
                  <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                    Notes (optional)
                  </label>
                  <input
                    type="text"
                    value={unplannedNotes}
                    onChange={e => setUnplannedNotes(e.target.value)}
                    placeholder="Additional context"
                    className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                  />
                </div>
              </div>

              {/* Optional Energy Check-In (Before / After) */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                <div>
                  <label
                    htmlFor="past-energy-before"
                    className="text-[11px] font-semibold text-[var(--text-2)] block"
                  >
                    Energy before (optional)
                  </label>
                  <select
                    id="past-energy-before"
                    value={unplannedEnergyBefore}
                    onChange={e => setUnplannedEnergyBefore(e.target.value as EnergyCheckInLevel | '')}
                    className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                  >
                    <option value="">Not noted</option>
                    <option value="low">Low</option>
                    <option value="steady">Steady</option>
                    <option value="high">High</option>
                    <option value="prefer_not_to_say">Prefer not to say</option>
                  </select>
                </div>
                <div>
                  <label
                    htmlFor="past-energy-after"
                    className="text-[11px] font-semibold text-[var(--text-2)] block"
                  >
                    Energy after (optional)
                  </label>
                  <select
                    id="past-energy-after"
                    value={unplannedEnergyAfter}
                    onChange={e => setUnplannedEnergyAfter(e.target.value as EnergyCheckInLevel | '')}
                    className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                  >
                    <option value="">Not noted</option>
                    <option value="low">Low</option>
                    <option value="steady">Steady</option>
                    <option value="high">High</option>
                    <option value="prefer_not_to_say">Prefer not to say</option>
                  </select>
                </div>
              </div>

              {editingLog?.editHistory && editingLog.editHistory.length > 0 && (
                <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-1">
                  <span className="text-[11px] font-semibold text-[var(--text)]">
                    Edit history ({editingLog.editHistory.length})
                  </span>
                  {editingLog.editHistory
                    .slice(-4)
                    .reverse()
                    .map((entry, idx) => (
                      <p key={idx} className="text-[10px] text-[var(--text-2)] tabular-nums">
                        {entry.editedAt.slice(0, 16).replace('T', ' ')} · {entry.summary}
                      </p>
                    ))}
                </div>
              )}

              {unplannedValidationError && (
                <div className="p-2.5 rounded-lg bg-[var(--ember-soft)] border border-[var(--danger)]/40 text-xs text-[var(--danger)] font-medium">
                  {unplannedValidationError}
                </div>
              )}

              <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
                <button
                  type="button"
                  onClick={() => {
                    setIsUnplannedModalOpen(false);
                    setEditingPastLogId(null);
                    setUnplannedValidationError(null);
                  }}
                  className="px-3.5 py-2 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-xs font-semibold text-[var(--text-2)] border border-[var(--line)]"
                >
                  Cancel
                </button>
                <button
                  type="button"
                  onClick={() => handleSaveUnplannedTime()}
                  className="px-4 py-2 min-h-[44px] rounded-lg bg-[var(--ember)] hover:opacity-90 text-xs font-semibold text-[var(--on-ember)] flex items-center gap-1.5 transition-opacity"
                >
                  <CheckCircle2 className="w-4 h-4 stroke-[1.75]" />
                  <span>{editingPastLogId ? 'Update Past Time Log' : 'Save Past Time Log'}</span>
                </button>
              </div>
            </div>
          </div>
        );
      })()}
    </div>
  );
};
