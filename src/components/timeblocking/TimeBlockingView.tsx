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
  AdvancedReminder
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
  renameCategory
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
import { BetaTimeBlockAgenda } from './BetaTimeBlockAgenda';

type MainViewTab = 'hourly' | 'calendar' | 'heatmap' | 'categories';
type CalendarSubView = 'day' | '3day' | 'week' | 'month' | 'schedule';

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
    updateTimeBlocks
  } = useApp();

  const [state, setState] = useState<TimeBlockingState>(() => loadTimeBlockingState(appState));
  const [selectedDate, setSelectedDate] = useState<string>(getTodayStr());
  const [activeTab, setActiveTab] = useState<MainViewTab>('hourly');
  const [daySubView, setDaySubView] = useState<'agenda' | 'grid' | 'phone-stream' | 'phone-stack' | 'cards'>('agenda');
  const [calendarSubView, setCalendarSubView] = useState<CalendarSubView>('week');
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

  // Section 1.4: Unplanned Time Log State
  const [isUnplannedModalOpen, setIsUnplannedModalOpen] = useState<boolean>(false);
  const [unplannedStartTime, setUnplannedStartTime] = useState<string>('14:00');
  const [unplannedEndTime, setUnplannedEndTime] = useState<string>('17:00');
  const [unplannedDurationMinutes, setUnplannedDurationMinutes] = useState<number>(180); // 3 hours per master prompt
  const [unplannedTitle, setUnplannedTitle] = useState<string>('Unplanned exploration & reflective break');
  const [unplannedCategory, setUnplannedCategory] = useState<string>('personal');
  const [unplannedNotes, setUnplannedNotes] = useState<string>('Logged retrospectively. Fully accounted without altering planned blocks.');

  // Section 1.5: Whole-Session / Day Reflection Note State connected to Journal
  const [wholeDayNoteInput, setWholeDayNoteInput] = useState<string>('');
  const [isWholeSessionNoteSaved, setIsWholeSessionNoteSaved] = useState<boolean>(false);

  // New custom category form
  const [newCatName, setNewCatName] = useState('');
  const [newCatIcon, setNewCatIcon] = useState('•');
  const [newCatColor, setNewCatColor] = useState('#E4572E');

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
    setFocusTargetTask(task);
    setFocusModalOpen(true);
  };

  const handleFocusComplete = (taskId: string, outcome: FocusSessionOutcome, _notes: string) => {
    if (outcome === 'completed' || outcome === 'partly_done') {
      const t = state.tasks.find(x => x.id === taskId);
      if (t && !t.completed) {
        handleToggleTaskCompletion(t);
      }
    }
    showToast(`Focus session logged: ${outcome === 'completed' ? 'Fully Completed' : outcome}`);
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

  const categoriesMap = useMemo(() => {
    const map = new Map<string, CategoryTag>();
    state.categories.forEach(c => map.set(c.id, c));
    return map;
  }, [state.categories]);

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

  // Google Calendar visible dates for the multi-day view
  const calendarDates = useMemo<Date[]>(() => {
    if (calendarSubView === 'day') return [selectedDateObj];
    if (calendarSubView === '3day') return getThreeDays(selectedDateObj);
    if (calendarSubView === 'week') return getWeekDays(selectedDateObj);
    return [selectedDateObj];
  }, [calendarSubView, selectedDateObj]);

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

  // Section 1.4: Save Unplanned Time Log
  const handleSaveUnplannedTime = (e: React.FormEvent) => {
    e.preventDefault();
    if (!unplannedTitle.trim()) return;
    soundManager.playChime('success');

    const overlap = checkUnplannedTimeOverlap(
      {
        date: selectedDate,
        startTime: unplannedStartTime,
        endTime: unplannedEndTime,
        durationMinutes: unplannedDurationMinutes
      },
      state.tasks
    );

    const newLog: UnplannedTimeLog = {
      id: `unplanned_${Date.now()}`,
      date: selectedDate,
      startTime: unplannedStartTime,
      endTime: unplannedEndTime,
      durationMinutes: unplannedDurationMinutes,
      title: unplannedTitle.trim(),
      category: unplannedCategory,
      notes: unplannedNotes.trim(),
      createdAt: new Date().toISOString(),
      hasConflictWithPlanned: overlap.hasConflict,
      conflictDetails: overlap.conflictMessage
    };

    setState(prev => ({
      ...prev,
      unplannedTimeLogs: [newLog, ...(prev.unplannedTimeLogs || [])]
    }));

    awardXp(15, 'Recorded unplanned time');
    showToast(`Recorded ${(unplannedDurationMinutes / 60).toFixed(1)}h of unplanned time (${unplannedTitle.trim()})`);
    setIsUnplannedModalOpen(false);
  };

  const handleDeleteUnplannedTime = (id: string) => {
    soundManager.playChime('click');
    setState(prev => ({
      ...prev,
      unplannedTimeLogs: (prev.unplannedTimeLogs || []).filter(u => u.id !== id)
    }));
    showToast('Unplanned time record removed');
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

  // Save Schedule Range & Settings
  const handleSaveScheduleSettings = (startH: number, endH: number, interval: 30 | 60) => {
    soundManager.playChime('success');
    setState(prev => ({
      ...prev,
      settings: {
        startHour: startH,
        endHour: endH,
        slotInterval: interval
      }
    }));
    setIsScheduleSettingsOpen(false);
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

  const handleTestAlarm = () => {
    soundManager.playChime('click');
    const dummyReminder: AdvancedReminder = {
      id: `test_alarm_${Date.now()}`,
      linkedEntityId: `test_block_${Date.now()}`,
      title: 'Test Urgent Time Block Alarm',
      scheduledTime: Date.now(),
      alertLevel: 'high_priority',
      deliveryMode: 'intrusive',
      soundPreset: 'digital_siren',
      vibrationPattern: 'sos',
      snoozeCount: 0,
      snoozeDurationMinutes: 5,
      status: 'pending',
      linkedEntityType: 'timeblock'
    };
    triggerAlarmModal(dummyReminder);
    showToast('Triggering loud full-screen takeover alarm.');
  };

  return (
    <div className="flex flex-col gap-4 w-full">
      {/* 1. View Controls & Date Stepper */}
      <div className="p-3 sm:p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        {/* Tier 1: Single-Row Scrollable View Switcher + Compact Sync */}
        <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-2">
          {/* Segmented View Switcher: Horizontal swipe strip on phone, wrapped bar on larger screens */}
          <div className="flex items-center gap-1 overflow-x-auto sm:flex-wrap scrollbar-none bg-[var(--surface-sunken)] p-1 rounded-lg border border-[var(--line)] max-w-full">
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('hourly');
                setDaySubView('agenda');
              }}
              className={`px-3 py-2 min-h-[44px] rounded-md text-xs font-medium transition-colors whitespace-nowrap shrink-0 flex items-center justify-center gap-1.5 ${
                activeTab === 'hourly' && daySubView === 'agenda'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <List className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Agenda</span>
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('hourly');
                setDaySubView('grid');
              }}
              className={`px-3 py-2 min-h-[44px] rounded-md text-xs font-medium transition-colors whitespace-nowrap shrink-0 flex items-center justify-center gap-1.5 ${
                activeTab === 'hourly' && daySubView === 'grid'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <CalendarIcon className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Grid</span>
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('hourly');
                setDaySubView('phone-stream');
              }}
              className={`px-3 py-2 min-h-[44px] rounded-md text-xs font-medium transition-colors whitespace-nowrap shrink-0 flex items-center justify-center gap-1.5 ${
                activeTab === 'hourly' && daySubView === 'phone-stream'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <Smartphone className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Stream</span>
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('hourly');
                setDaySubView('phone-stack');
              }}
              className={`px-3 py-2 min-h-[44px] rounded-md text-xs font-medium transition-colors whitespace-nowrap shrink-0 flex items-center justify-center gap-1.5 ${
                activeTab === 'hourly' && daySubView === 'phone-stack'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <Layers className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Stack</span>
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('hourly');
                setDaySubView('cards');
              }}
              className={`px-3 py-2 min-h-[44px] rounded-md text-xs font-medium transition-colors whitespace-nowrap shrink-0 flex items-center justify-center gap-1.5 ${
                activeTab === 'hourly' && daySubView === 'cards'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <LayoutGrid className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Cards</span>
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('calendar');
                setCalendarSubView('week');
              }}
              className={`px-3 py-2 min-h-[44px] rounded-md text-xs font-medium transition-colors whitespace-nowrap shrink-0 flex items-center justify-center gap-1.5 ${
                activeTab === 'calendar' && calendarSubView === 'week'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <CalendarIcon className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Week</span>
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('heatmap');
              }}
              className={`px-3 py-2 min-h-[44px] rounded-md text-xs font-medium transition-colors whitespace-nowrap shrink-0 flex items-center justify-center gap-1.5 ${
                activeTab === 'heatmap'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <BarChart3 className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Heatmap</span>
            </button>
          </div>

          {/* Action CTAs: Compact Sync Toggle & Add Block */}
          <div className="flex items-center justify-between sm:justify-end gap-2 shrink-0">
            <button
              type="button"
              onClick={() => {
                const nextState = !isSyncWithSystem;
                setIsSyncWithSystem(nextState);
                if (nextState) {
                  handleForceSyncWithSystem();
                } else {
                  soundManager.playChime('click');
                  showToast('Timeline live clock sync paused');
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

            {!(activeTab === 'hourly' && daySubView === 'agenda') && (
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
                className="px-3.5 py-2 min-h-[44px] rounded-lg bg-[var(--ember)] hover:opacity-90 text-xs font-semibold text-white flex items-center gap-1.5 transition-opacity whitespace-nowrap"
              >
                <Plus className="w-4 h-4 stroke-[2]" />
                <span>Add Block</span>
              </button>
            )}
          </div>
        </div>

        {/* Tier 2: Date Stepper, Category Filter & Secondary Tools (shown for timeline/grid/week views; Agenda has its own clean header) */}
        {!(activeTab === 'hourly' && daySubView === 'agenda') && (
          <div className="flex flex-wrap items-center justify-between gap-2.5 pt-2.5 border-t border-[var(--line)]">
            {/* Date Stepper Controls */}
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

            {/* Quick Tools & Category Filter Group */}
            <div className="flex items-center gap-1.5 flex-wrap">
              {/* Category Filter */}
              <select
                value={selectedCategoryFilter}
                onChange={e => setSelectedCategoryFilter(e.target.value)}
                className="min-h-[44px] py-1.5 px-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] outline-none"
              >
                <option value="all">All Categories</option>
                {state.categories.map(c => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>

              {/* Ideas Drawer Button */}
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsIdeasDrawerOpen(!isIdeasDrawerOpen);
                }}
                className={`px-3 py-1.5 min-h-[44px] rounded-lg text-xs font-medium flex items-center gap-1.5 transition-colors border ${
                  isIdeasDrawerOpen
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
                title="Pull ideas and tasks from videos, books, and journals"
              >
                <Lightbulb className="w-3.5 h-3.5 stroke-[1.75]" />
                <span className="hidden sm:inline">Ideas</span>
              </button>

              {/* Split Consecutive Period Button */}
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsConsecutiveSplitOpen(true);
                }}
                className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1.5 transition-colors"
                title="Split consecutive time period into individual blocks"
              >
                <Split className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                <span className="hidden sm:inline">Split</span>
              </button>

              {/* Log Unplanned Time Button */}
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsUnplannedModalOpen(true);
                }}
                className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-xs font-medium text-[var(--ember-text)] hover:text-[var(--text)] flex items-center gap-1.5 transition-colors"
                title="Log unplanned time retrospectively"
              >
                <Zap className="w-3.5 h-3.5 stroke-[1.75]" />
                <span className="hidden sm:inline">Unplanned</span>
              </button>

              {/* Daily Shutdown Button */}
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsShutdownModalOpen(true);
                }}
                title="Daily Shutdown Reflection"
                className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1.5 transition-colors"
              >
                <Moon className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                <span className="hidden sm:inline">Shutdown</span>
              </button>

              {/* Test Alarm Button */}
              <button
                type="button"
                onClick={handleTestAlarm}
                title="Test intrusive alarm"
                aria-label="Test intrusive alarm"
                className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--danger)] border border-[var(--line)] text-[var(--danger)] flex items-center justify-center transition-colors"
              >
                <Bell className="w-4 h-4 stroke-[1.75]" />
              </button>

              {/* Customize Hours / Settings Button */}
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsScheduleSettingsOpen(prev => !prev);
                }}
                className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors"
                title="Configure Schedule Range & Interval"
                aria-label="Schedule settings"
              >
                <Settings className="w-4 h-4 stroke-[1.75]" />
              </button>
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
                    className="min-h-[44px] py-1.5 px-3 rounded-lg bg-[var(--ember)] text-white text-xs font-semibold flex items-center justify-center gap-1 self-end"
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
                    className="min-h-[44px] py-1.5 px-3 rounded-lg bg-[var(--ember)] text-white text-xs font-semibold flex items-center justify-center gap-1 self-end"
                  >
                    <span>+ Block This</span>
                  </button>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* Schedule Range Settings Drawer (Collapsible) */}
        {isScheduleSettingsOpen && (
          <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-wrap items-center justify-between gap-3 text-xs">
            <div className="flex flex-wrap items-center gap-2">
              <span className="font-semibold text-[var(--ember-text)]">Timeline Range:</span>
              <span className="text-[var(--text-2)]">Start:</span>
              <select
                value={currentSettings.startHour}
                onChange={e =>
                  handleSaveScheduleSettings(
                    parseInt(e.target.value, 10),
                    currentSettings.endHour,
                    currentSettings.slotInterval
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
                    currentSettings.slotInterval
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
                      60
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
                      30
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
        )}

        {/* 2. Unified Planned vs Actual Summary Strip with Unplanned Logging (shown for non-agenda timeline views) */}
        {!(activeTab === 'hourly' && daySubView === 'agenda') && (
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

        {/* 3. Mandatory Pending Check-Ins Banner (Per Spec Priority 1: Accountability Queue) */}
        {pendingCheckInTasks.length > 0 && (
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
                className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--ember)] hover:opacity-90 text-white font-semibold text-xs flex items-center gap-1.5 transition-opacity"
              >
                <span>Check In: "{pendingCheckInTasks[0].title.slice(0, 16)}"</span>
                <ArrowRight className="w-3.5 h-3.5 stroke-[1.75]" />
              </button>
            </div>
          </div>
        )}
      </div>

      {/* 2. TAB 1: GOOGLE CALENDAR TIMEBLOCKING GRID OR HOURLY CARDS OR PHONE VIEWS */}
      {activeTab === 'hourly' && daySubView === 'agenda' && (
        <BetaTimeBlockAgenda
          selectedDate={selectedDate}
          onDateChange={setSelectedDate}
          tasks={state.tasks}
          categories={state.categories}
          onUpdateTasks={(updatedTasks: TimeBlockTask[]) => {
            setState(prev => ({
              ...prev,
              tasks: updatedTasks
            }));
          }}
          onOpenFocusSession={handleStartFocus}
        />
      )}

      {activeTab === 'hourly' && daySubView === 'grid' && (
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
          onTestAlarm={handleTestAlarm}
        />
      )}

      {/* PHONE VIEW 1: Phone Stream (Chronological Single-Column Feed optimized for Mobile) */}
      {activeTab === 'hourly' && daySubView === 'phone-stream' && (
        <div className="flex flex-col gap-3 w-full max-w-2xl mx-auto">
          {/* Quick Header Banner */}
          <div className="flex items-center justify-between px-2 py-1 gap-2">
            <div className="flex items-center gap-2">
              <Smartphone className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
              <span className="text-xs font-semibold uppercase tracking-wider text-[var(--text)]">
                Phone Stream Timeline
              </span>
              <span className="text-[11px] px-2 py-0.5 rounded-md bg-[var(--ember-soft)] text-[var(--ember-text)] font-medium tabular-nums">
                {timelineTasks.length} Blocks
              </span>
            </div>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setNewTaskSlot(systemClockTimeStr);
                setNewTaskEndTime(calculateEndTime(systemClockTimeStr, newTaskDuration));
                setNewTaskDate(selectedDate);
                setIsNewTaskModalOpen(true);
              }}
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--ember)] text-white text-xs font-semibold flex items-center gap-1.5 hover:opacity-90 transition-opacity tabular-nums"
            >
              <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Add at {systemClockTimeStr}</span>
            </button>
          </div>

          {timelineTasks.length === 0 ? (
            <div className="p-8 text-center rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col items-center gap-3">
              <div className="w-12 h-12 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text-2)]">
                <Coffee className="w-5 h-5 stroke-[1.75]" />
              </div>
              <div>
                <p className="text-sm font-semibold text-[var(--text)]">No Blocks Scheduled for Today</p>
                <p className="text-xs text-[var(--text-2)] mt-1">Schedule a block or pull items from Ideas.</p>
              </div>
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setNewTaskSlot(systemClockTimeStr);
                  setNewTaskEndTime(calculateEndTime(systemClockTimeStr, 30));
                  setNewTaskDate(selectedDate);
                  setIsNewTaskModalOpen(true);
                }}
                className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90"
              >
                + Schedule First Block
              </button>
            </div>
          ) : (
            <div className="flex flex-col gap-2.5">
              {sortTimeBlockTasksChronologically(timelineTasks).map((task, index) => {
                const tag = getCategoryTag(task.category);
                const duration = task.actualDurationMinutes || task.estimatedDurationMinutes || 30;
                const startTime = task.scheduledTime || '09:00';
                const endTime = task.plannedEndTime || calculateEndTime(startTime, duration);
                const cardStyle = getCategoryCardStyle(task.category);
                const taskStartMins = parseTimeMinutes(startTime);
                const taskEndMins = parseTimeMinutes(endTime);
                const isCurrentLive = isToday && currentMinutes >= taskStartMins && currentMinutes < taskEndMins;
                const isPast = isToday && currentMinutes >= taskEndMins;

                return (
                  <div key={task.id} className="flex flex-col gap-1.5">
                    {/* Live System Clock Now Line before the first upcoming task */}
                    {isToday && isSyncWithSystem && index === 0 && currentMinutes < taskStartMins && (
                      <div className="flex items-center gap-2 px-1 py-1 text-[var(--ember-text)] font-mono tabular-nums text-[10px] font-semibold">
                        <span className="w-2 h-2 rounded-full bg-[var(--ember)]" />
                        <span>NOW ({systemClockTimeStr})</span>
                        <div className="flex-1 h-px bg-[var(--ember)]/40" />
                      </div>
                    )}
                    {isToday && isSyncWithSystem && index > 0 && currentMinutes >= parseTimeMinutes(timelineTasks[index - 1].plannedEndTime || '00:00') && currentMinutes < taskStartMins && (
                      <div className="flex items-center gap-2 px-1 py-1 text-[var(--ember-text)] font-mono tabular-nums text-[10px] font-semibold">
                        <span className="w-2 h-2 rounded-full bg-[var(--ember)]" />
                        <span>NOW ({systemClockTimeStr})</span>
                        <div className="flex-1 h-px bg-[var(--ember)]/40" />
                      </div>
                    )}

                    {/* Stream Card */}
                    <div
                      className={`p-3.5 rounded-xl border transition-colors flex flex-col gap-2.5 ${
                        isCurrentLive
                          ? 'bg-[var(--surface)] border-[var(--ember)]'
                          : task.completed
                          ? 'bg-[var(--surface-sunken)] border-[var(--line)] opacity-75'
                          : `${cardStyle.cardBg} ${cardStyle.borderColor}`
                      }`}
                    >
                      {/* Top Row: Time Badge + Checkbox + Title + Focus CTA */}
                      <div className="flex items-start justify-between gap-3">
                        <div className="flex items-start gap-2.5 min-w-0 flex-1">
                          <button
                            type="button"
                            onClick={() => handleToggleTaskCompletion(task)}
                            className={`min-w-[44px] min-h-[44px] rounded-lg shrink-0 flex items-center justify-center transition-colors border ${
                              task.completed
                                ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                                : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)] text-transparent hover:text-[var(--text-2)]'
                            }`}
                            aria-label={task.completed ? 'Mark incomplete' : 'Mark completed'}
                          >
                            <Check className="w-4 h-4 stroke-[2.25]" />
                          </button>

                          <div className="min-w-0 flex-1">
                            <div className="flex items-center gap-1.5 flex-wrap">
                              <span className="text-[11px] font-mono tabular-nums font-semibold px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ember-text)]">
                                {startTime} - {endTime}
                              </span>
                              <span className="text-[11px] font-mono tabular-nums text-[var(--text-2)]">
                                {duration}m
                              </span>
                              {isCurrentLive && (
                                <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-[var(--ember)] text-white font-semibold">
                                  ACTIVE NOW
                                </span>
                              )}
                              {task.tags && task.tags.length > 0 && task.tags.map(tg => (
                                <span key={tg} className="text-[10px] px-1.5 py-0.5 rounded-md bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] font-medium">
                                  #{tg}
                                </span>
                              ))}
                            </div>

                            <button
                              type="button"
                              onClick={() => openTaskInspector(task)}
                              className={`text-left text-sm font-semibold mt-1 text-[var(--text)] hover:underline line-clamp-2 ${
                                task.completed ? 'line-through text-[var(--text-2)]' : ''
                              }`}
                            >
                              {task.title}
                            </button>
                          </div>
                        </div>

                        {/* Focus Action Button */}
                        <div className="flex items-center gap-1.5 shrink-0">
                          <button
                            type="button"
                            onClick={() => handleStartFocus(task)}
                            title="Start Focus Session"
                            aria-label={`Start focus session for ${task.title}`}
                            className="min-h-[44px] min-w-[44px] rounded-lg bg-[var(--ember)] hover:opacity-90 text-white flex items-center justify-center transition-opacity"
                          >
                            <Play className="w-4 h-4 fill-white stroke-none" />
                          </button>
                          <button
                            type="button"
                            onClick={() => openEditCustomTimeModal(task)}
                            title="Edit block time"
                            aria-label={`Edit time for ${task.title}`}
                            className="min-h-[44px] min-w-[44px] rounded-lg bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)] flex items-center justify-center transition-colors"
                          >
                            <Edit3 className="w-4 h-4 stroke-[1.75]" />
                          </button>
                        </div>
                      </div>

                      {/* Bottom Row: Category Tag Pill + Check-in if needed */}
                      <div className="flex items-center justify-between text-[11px] pt-2 border-t border-[var(--line)]">
                        <span className="flex items-center gap-1.5 text-[var(--text-2)] font-medium">
                          <Tag className="w-3 h-3 stroke-[1.75]" />
                          <span>{tag.name}</span>
                        </span>

                        <div className="flex items-center gap-1.5">
                          {task.checkInStatus === 'completed' && (
                            <span className="text-[11px] text-[var(--ok)] font-medium">
                              Checked in
                            </span>
                          )}
                          {(!task.checkInStatus || task.checkInStatus === 'pending') && isPast && (
                            <button
                              type="button"
                              onClick={() => openBlockCheckInModal(task)}
                              className="min-h-[44px] px-3 py-1 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] font-semibold text-xs border border-[var(--ember)] transition-colors"
                            >
                              Check In
                            </button>
                          )}
                        </div>
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* PHONE VIEW 2: Phone Stack (Day-Parts Sectioned Accordion for Mobile) */}
      {activeTab === 'hourly' && daySubView === 'phone-stack' && (
        <div className="flex flex-col gap-3.5 w-full max-w-2xl mx-auto">
          {/* Day Part Buckets */}
          {[
            { id: 'morning', label: 'Morning', icon: Sunrise, range: '05:00 - 11:59', minH: 5, maxH: 11, defaultSlot: '08:00' },
            { id: 'afternoon', label: 'Afternoon', icon: Sun, range: '12:00 - 16:59', minH: 12, maxH: 16, defaultSlot: '13:00' },
            { id: 'evening', label: 'Evening', icon: Sunset, range: '17:00 - 20:59', minH: 17, maxH: 20, defaultSlot: '18:00' },
            { id: 'night', label: 'Night & Wind Down', icon: Moon, range: '21:00 - 04:59', minH: 21, maxH: 4, defaultSlot: '21:30' }
          ].map(bucket => {
            const BucketIcon = bucket.icon;
            const bucketTasks = sortTimeBlockTasksChronologically(
              timelineTasks.filter(t => {
                const hour = parseInt((t.scheduledTime || '09:00').split(':')[0], 10);
                if (bucket.id === 'night') {
                  return hour >= 21 || hour < 5;
                }
                return hour >= bucket.minH && hour <= bucket.maxH;
              })
            );

            const totalMins = bucketTasks.reduce((acc, t) => acc + (t.actualDurationMinutes || t.estimatedDurationMinutes || 30), 0);
            const totalHours = (totalMins / 60).toFixed(1);

            return (
              <div
                key={bucket.id}
                className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3"
              >
                {/* Bucket Header */}
                <div className="flex items-center justify-between pb-2 border-b border-[var(--line)]">
                  <div className="flex items-center gap-2.5">
                    <BucketIcon className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
                    <div>
                      <h4 className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider flex items-center gap-1.5 flex-wrap">
                        <span>{bucket.label}</span>
                        <span className="text-[11px] font-normal text-[var(--text-2)] font-mono tabular-nums">({bucket.range})</span>
                      </h4>
                      <p className="text-[11px] text-[var(--text-2)] font-mono tabular-nums">
                        {bucketTasks.length} block{bucketTasks.length === 1 ? '' : 's'} • {totalHours}h
                      </p>
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setNewTaskSlot(bucket.defaultSlot);
                      setNewTaskEndTime(calculateEndTime(bucket.defaultSlot, newTaskDuration));
                      setNewTaskDate(selectedDate);
                      setIsNewTaskModalOpen(true);
                    }}
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-[var(--ember-text)] text-xs font-semibold flex items-center gap-1 transition-colors"
                  >
                    <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Add</span>
                  </button>
                </div>

                {/* Bucket Task Items */}
                {bucketTasks.length > 0 ? (
                  <div className="flex flex-col gap-2">
                    {bucketTasks.map(task => {
                      const tag = getCategoryTag(task.category);
                      const duration = task.actualDurationMinutes || task.estimatedDurationMinutes || 30;
                      const startTime = task.scheduledTime || bucket.defaultSlot;
                      const cardStyle = getCategoryCardStyle(task.category);

                      return (
                        <div
                          key={task.id}
                          className={`p-3 rounded-lg border transition-colors flex items-center justify-between gap-2.5 ${
                            task.completed
                              ? 'bg-[var(--surface-sunken)] border-[var(--line)] opacity-75'
                              : `${cardStyle.cardBg} ${cardStyle.borderColor}`
                          }`}
                        >
                          <div className="flex items-center gap-2.5 min-w-0 flex-1">
                            <button
                              type="button"
                              onClick={() => handleToggleTaskCompletion(task)}
                              aria-label={task.completed ? `Mark ${task.title} incomplete` : `Mark ${task.title} complete`}
                              className={`min-w-[44px] min-h-[44px] rounded-lg shrink-0 flex items-center justify-center transition-colors border ${
                                task.completed
                                  ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-transparent'
                              }`}
                            >
                              <Check className="w-4 h-4 stroke-[2.25]" />
                            </button>

                            <div className="min-w-0 flex-1">
                              <div className="flex items-center gap-1.5 flex-wrap">
                                <span className="text-[11px] font-mono tabular-nums font-semibold text-[var(--ember-text)]">
                                  {startTime}
                                </span>
                                <span className="text-[11px] text-[var(--text-2)] font-mono tabular-nums">
                                  ({duration}m)
                                </span>
                                <span className="text-[11px] text-[var(--text-2)]">
                                  {tag.name}
                                </span>
                              </div>
                              <button
                                type="button"
                                onClick={() => openTaskInspector(task)}
                                className={`text-left text-xs font-semibold text-[var(--text)] truncate block w-full hover:underline ${
                                  task.completed ? 'line-through text-[var(--text-2)]' : ''
                                }`}
                              >
                                {task.title}
                              </button>
                            </div>
                          </div>

                          <div className="flex items-center gap-1 shrink-0">
                            <button
                              type="button"
                              onClick={() => handleStartFocus(task)}
                              aria-label={`Start focus for ${task.title}`}
                              className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--ember)] text-white flex items-center justify-center hover:opacity-90 transition-opacity"
                              title="Start Focus"
                            >
                              <Play className="w-3.5 h-3.5 fill-white stroke-none" />
                            </button>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                ) : (
                  <div className="py-3 text-center text-xs text-[var(--text-2)]">
                    No blocks planned in {bucket.label.toLowerCase()}.
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}

      {activeTab === 'hourly' && daySubView === 'cards' && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
          {/* Left Column (2 Cols): Hourly Rows with Visual Block Spans */}
          <div className="lg:col-span-2 flex flex-col gap-2.5">
            <div className="flex items-center justify-between px-1 gap-2">
              <div className="flex items-center gap-2 flex-wrap">
                <span className="text-xs font-semibold text-[var(--text-2)] uppercase tracking-wider tabular-nums">
                  Hourly Schedule ({timelineTasks.length} Scheduled)
                </span>
                <span className="text-[11px] px-2.5 py-0.5 rounded-md bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ok)] font-medium">
                  Visual Duration Bars
                </span>
              </div>

              <button
                type="button"
                onClick={() => setIsTaskDrawerOpen(prev => !prev)}
                className="lg:hidden text-xs font-semibold text-[var(--ok)] flex items-center gap-1.5 min-h-[44px] px-2"
              >
                <Layers className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>{isTaskDrawerOpen ? 'Hide Task Pool' : `Show Task Pool (${poolTasks.length})`}</span>
              </button>
            </div>

            {/* The Hourly Rows */}
            <div className="flex flex-col gap-2.5">
              {dynamicHourlySlots.map(slot => {
                const tasksInSlot = tasksBySlot[slot] || [];
                const isCurrent = isToday && currentSlotStr === slot;
                const nowMinutesInSlot = currentMinutes % 60;

                return (
                  <div
                    key={slot}
                    onDragOver={handleDragOver}
                    onDrop={e => handleDropOnSlot(e, slot, selectedDate)}
                    className={`p-3.5 rounded-xl border transition-colors ${
                      isCurrent
                        ? 'bg-[var(--surface-raised)] border-[var(--ember)]'
                        : tasksInSlot.length > 0
                        ? 'bg-[var(--surface)] border-[var(--line)]'
                        : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                    }`}
                  >
                    {/* Slot Header */}
                    <div className="flex items-center justify-between mb-2.5">
                      <div className="flex items-center gap-2">
                        <span className="text-xs font-mono tabular-nums font-semibold text-[var(--text)]">
                          {formatTimeSlotLabel(slot)}
                        </span>
                        {isCurrent && (
                          <span className="text-[10px] px-2 py-0.5 rounded-md bg-[var(--ember)] text-white font-semibold uppercase tracking-wider flex items-center gap-1">
                            <span className="w-1.5 h-1.5 rounded-full bg-white" />
                            <span>Active Slot</span>
                          </span>
                        )}
                      </div>

                      <div className="flex items-center gap-1.5">
                        <span className="text-[11px] text-[var(--text-2)] font-medium tabular-nums">
                          {tasksInSlot.length} task{tasksInSlot.length === 1 ? '' : 's'}
                        </span>
                        <button
                          type="button"
                          onClick={() => {
                            soundManager.playChime('click');
                            setNewTaskSlot(slot);
                            setNewTaskDate(selectedDate);
                            setIsNewTaskModalOpen(true);
                          }}
                          className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors border border-[var(--line)]"
                          title="Add task in this slot"
                          aria-label={`Add task in slot ${slot}`}
                        >
                          <Plus className="w-4 h-4 stroke-[1.75]" />
                        </button>
                      </div>
                    </div>

                    {/* Stacked Sub-Tasks with ACTUAL VISUAL BLOCK BARS */}
                    {tasksInSlot.length > 0 ? (
                      <div className="flex flex-col gap-2.5">
                        {tasksInSlot.map(task => {
                          const tag = getCategoryTag(task.category);
                          const duration = task.actualDurationMinutes || task.estimatedDurationMinutes || 30;
                          const startTime = task.scheduledTime || slot;
                          const endTime = calculateEndTime(startTime, duration);
                          const cardStyle = getCategoryCardStyle(task.category);

                          return (
                            <div
                              key={task.id}
                              draggable
                              onDragStart={e => handleDragStart(e, task.id)}
                              className={`p-3.5 rounded-xl border flex flex-col gap-2.5 transition-colors cursor-grab active:cursor-grabbing ${
                                task.completed
                                  ? 'bg-[var(--surface-sunken)] border-[var(--line)] opacity-80'
                                  : `${cardStyle.cardBg} ${cardStyle.borderColor}`
                              }`}
                            >
                              {/* Top Row: Complete Checkbox, Tag, Title, Primary Focus CTA */}
                              <div className="flex items-start justify-between gap-2.5">
                                <div className="flex items-start gap-2.5 min-w-0 flex-1">
                                  <button
                                    type="button"
                                    onClick={() => handleToggleTaskCompletion(task)}
                                    className={`min-w-[44px] min-h-[44px] rounded-lg shrink-0 flex items-center justify-center transition-colors border ${
                                      task.completed
                                        ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                                        : 'bg-[var(--surface-sunken)] border-[var(--line)] text-transparent hover:border-[var(--line-strong)]'
                                    }`}
                                    aria-label={task.completed ? 'Mark incomplete' : 'Mark complete'}
                                  >
                                    <Check className={`w-4 h-4 stroke-[2.25] ${task.completed ? 'text-[var(--on-primary)]' : 'opacity-0'}`} />
                                  </button>

                                  <div className="min-w-0 flex-1">
                                    <div className="flex items-center gap-1.5 flex-wrap">
                                      <span
                                        className={`text-[10px] px-2 py-0.5 rounded-md font-medium border flex items-center gap-1 ${cardStyle.tagBg}`}
                                      >
                                        <Tag className="w-3 h-3 stroke-[1.75]" />
                                        <span>{tag.name}</span>
                                      </span>

                                      {task.parentRangeId && task.seriesTotalBlocks && (
                                        <span className="text-[10px] px-1.5 py-0.5 rounded-md font-mono tabular-nums font-medium bg-[var(--ember-soft)] text-[var(--ember-text)] border border-[var(--line)]">
                                          Block {task.orderInSeries || 1}/{task.seriesTotalBlocks}
                                        </span>
                                      )}

                                      <span className="text-[11px] font-mono tabular-nums font-medium text-[var(--text-2)]">
                                        {startTime} – {endTime} ({duration}m)
                                      </span>
                                    </div>

                                    <div
                                      className={`text-sm font-semibold mt-1 tracking-tight leading-snug break-words ${
                                        task.completed
                                          ? 'line-through text-[var(--text-2)]'
                                          : 'text-[var(--text)]'
                                      }`}
                                    >
                                      {task.title}
                                    </div>
                                  </div>
                                </div>

                                {/* Primary Action: Focus Sprint */}
                                <button
                                  type="button"
                                  onClick={() => handleStartFocus(task)}
                                  className="px-3 py-2 rounded-lg bg-[var(--ember-soft)] hover:opacity-90 text-[var(--ember-text)] text-xs font-semibold flex items-center gap-1.5 border border-[var(--ember)] transition-opacity min-h-[44px] shrink-0"
                                  title="Start Focus Sprint"
                                >
                                  <Target className="w-3.5 h-3.5 stroke-[1.75]" />
                                  <span>Focus</span>
                                </button>
                              </div>

                              {/* Secondary Row: Planned vs Actual Badges & Secondary Utilities */}
                              <div className="flex items-center justify-between gap-2 pt-2 border-t border-[var(--line)] flex-wrap">
                                {/* Left: Planned vs Actual Badges & Check-in / Alarm Controls */}
                                <div className="flex items-center gap-1.5 flex-wrap text-[11px]">
                                  {(() => {
                                    const pva = computeTaskPlannedVsActual(task);
                                    const hasActualData = task.completed || pva.actualMinutes > 0 || task.outcome;
                                    if (!hasActualData) {
                                      return (
                                        <span className="text-[11px] text-[var(--text-2)] font-mono tabular-nums">
                                          Planned: {duration}m
                                        </span>
                                      );
                                    }
                                    return (
                                      <>
                                        <span className="px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] font-mono tabular-nums">
                                          Plan: <strong className="text-[var(--text)]">{pva.plannedMinutes}m</strong>
                                        </span>
                                        <span className="px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] font-mono tabular-nums">
                                          Act: <strong className="text-[var(--ok)]">{pva.actualMinutes}m</strong>
                                        </span>
                                        <span className={`px-2 py-0.5 rounded-md font-mono tabular-nums font-medium border border-[var(--line)] bg-[var(--surface-sunken)] ${
                                          pva.differenceMinutes < 0
                                            ? 'text-[var(--ok)]'
                                            : pva.differenceMinutes > 0
                                            ? 'text-[var(--ember-text)]'
                                            : 'text-[var(--text-2)]'
                                        }`}>
                                          {pva.differenceMinutes < 0
                                            ? `−${Math.abs(pva.differenceMinutes)}m`
                                            : pva.differenceMinutes > 0
                                            ? `+${pva.differenceMinutes}m`
                                            : 'exact'}
                                        </span>
                                      </>
                                    );
                                  })()}

                                  {/* Mandatory Check-In Button / Badge */}
                                  <button
                                    type="button"
                                    onClick={(e) => {
                                      e.stopPropagation();
                                      openBlockCheckInModal(task);
                                    }}
                                    className={`min-h-[44px] px-2.5 py-1 rounded-lg text-xs font-medium flex items-center gap-1 border transition-colors ${
                                      task.checkInStatus === 'completed'
                                        ? 'bg-[var(--surface-sunken)] text-[var(--ok)] border-[var(--line)]'
                                        : 'bg-[var(--ember-soft)] text-[var(--ember-text)] border-[var(--ember)]'
                                    }`}
                                    title="Open Accountability Check-In"
                                  >
                                    <span>{task.checkInStatus === 'completed' ? 'Checked In' : 'Check-In'}</span>
                                  </button>

                                  {/* Hard Alarm Toggle Button */}
                                  <button
                                    type="button"
                                    onClick={(e) => {
                                      e.stopPropagation();
                                      handleToggleHardAlarm(task.id);
                                    }}
                                    className={`min-h-[44px] px-2.5 py-1 rounded-lg text-xs font-medium flex items-center gap-1 border transition-colors ${
                                      task.hardAlarmEnabled
                                        ? 'bg-[var(--surface-sunken)] text-[var(--danger)] border-[var(--danger)]'
                                        : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]'
                                    }`}
                                    title={task.hardAlarmEnabled ? 'Hard Alarm Active (Intrusive alert on end)' : 'Soft Chime Active (Select to enable Hard Alarm)'}
                                  >
                                    {task.hardAlarmEnabled ? (
                                      <ShieldAlert className="w-3.5 h-3.5 stroke-[1.75]" />
                                    ) : (
                                      <Bell className="w-3.5 h-3.5 stroke-[1.75]" />
                                    )}
                                    <span>{task.hardAlarmEnabled ? 'Alarm' : 'Chime'}</span>
                                  </button>
                                </div>

                                {/* Right: Utility actions (Compare, Edit time, Pool, Trash) */}
                                <div className="flex items-center gap-1 shrink-0 ml-auto">
                                  <button
                                    type="button"
                                    onClick={() => openTaskInspector(task)}
                                    className="rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)] transition-colors min-w-[44px] min-h-[44px] flex items-center justify-center"
                                    title="Compare Planned vs Actual"
                                    aria-label="Compare Planned vs Actual"
                                  >
                                    <SlidersHorizontal className="w-3.5 h-3.5 stroke-[1.75]" />
                                  </button>

                                  <button
                                    type="button"
                                    onClick={() => openEditCustomTimeModal(task)}
                                    className="rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-[var(--ember-text)] border border-[var(--line)] transition-colors min-w-[44px] min-h-[44px] flex items-center justify-center"
                                    title="Customize Exact Time & Duration"
                                    aria-label="Customize time"
                                  >
                                    <Edit3 className="w-3.5 h-3.5 stroke-[1.75]" />
                                  </button>

                                  <button
                                    type="button"
                                    onClick={() => handleSendToPool(task.id)}
                                    className="rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)] transition-colors min-w-[44px] min-h-[44px] flex items-center justify-center"
                                    title="Move back to Unscheduled Task Pool"
                                    aria-label="Send to pool"
                                  >
                                    <RotateCcw className="w-3.5 h-3.5 stroke-[1.75]" />
                                  </button>

                                  <button
                                    type="button"
                                    onClick={() => handleDeleteTask(task.id)}
                                    className="rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--danger)] text-[var(--text-2)] hover:text-[var(--danger)] border border-[var(--line)] transition-colors min-w-[44px] min-h-[44px] flex items-center justify-center"
                                    title="Delete task"
                                    aria-label="Delete task"
                                  >
                                    <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                                  </button>
                                </div>
                              </div>

                              {/* === ACTUAL VISUAL TIME-BLOCK BAR === */}
                              <div className="pt-2 border-t border-[var(--line)] flex flex-col gap-2">
                                <div className="flex items-center justify-between text-[11px] font-mono tabular-nums">
                                  <div className="flex items-center gap-1.5">
                                    <span className="text-[var(--text-2)]">Visual Block:</span>
                                    <span className="text-[var(--text)] font-semibold">
                                      {duration}m ({Math.round((duration / 60) * 100)}% of slot)
                                    </span>
                                  </div>
                                  {isCurrent && (
                                    <span className="text-[var(--ember-text)] font-semibold flex items-center gap-1">
                                      <span className="w-1.5 h-1.5 rounded-full bg-[var(--ember)]" />
                                      <span>{nowMinutesInSlot}m elapsed</span>
                                    </span>
                                  )}
                                </div>

                                {/* Proportional Timeline Track (with 15m, 30m, 45m guides) */}
                                <div className="relative w-full h-3 rounded-md bg-[var(--surface-sunken)] border border-[var(--line)] overflow-hidden flex items-center">
                                  {/* Grid markers */}
                                  <div className="absolute inset-0 flex justify-between pointer-events-none px-1">
                                    <span className="w-px h-full bg-[var(--line)]" style={{ left: '25%' }} />
                                    <span className="w-px h-full bg-[var(--line)]" style={{ left: '50%' }} />
                                    <span className="w-px h-full bg-[var(--line)]" style={{ left: '75%' }} />
                                  </div>

                                  {/* Colored block fill */}
                                  <div
                                    className={`h-full rounded-sm transition-all duration-300 ${
                                      task.completed ? 'bg-[var(--ok)]' : 'bg-[var(--ember)]'
                                    }`}
                                    style={{
                                      width: `${Math.min(100, Math.max(10, (duration / 60) * 100))}%`
                                    }}
                                  />

                                  {/* Live current minute cursor indicator if this is active slot */}
                                  {isCurrent && (
                                    <div
                                      className="absolute top-0 bottom-0 w-1.5 bg-[var(--primary)] rounded-full z-10"
                                      style={{ left: `${Math.min(99, Math.max(1, (nowMinutesInSlot / 60) * 100))}%` }}
                                    />
                                  )}
                                </div>

                                {/* Preset Duration Chips for 1-Tap Adjustment */}
                                <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                                  <div className="flex items-center gap-1 text-[var(--text-2)] flex-wrap">
                                    <span className="text-[11px] mr-1">Duration:</span>
                                    {[15, 30, 45, 60, 90].map(mins => (
                                      <button
                                        key={mins}
                                        type="button"
                                        onClick={() => handleSetDuration(task.id, mins)}
                                        className={`min-h-[44px] px-2.5 py-1 rounded-md font-mono tabular-nums text-xs transition-colors border ${
                                          duration === mins
                                            ? 'bg-[var(--ember)] border-[var(--ember)] text-white font-semibold'
                                            : 'bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-[var(--text-2)] border-[var(--line)]'
                                        }`}
                                      >
                                        {mins}m
                                      </button>
                                    ))}
                                  </div>

                                  <button
                                    type="button"
                                    onClick={() => openEditCustomTimeModal(task)}
                                    className="text-[var(--ember-text)] hover:underline font-semibold min-h-[44px] px-2 flex items-center gap-1 text-xs"
                                  >
                                    <span>Custom Time</span>
                                    <Edit3 className="w-3.5 h-3.5 stroke-[1.75]" />
                                  </button>
                                </div>
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    ) : (
                      <button
                        type="button"
                        onClick={() => {
                          soundManager.playChime('click');
                          setNewTaskSlot(slot);
                          setNewTaskDate(selectedDate);
                          setIsNewTaskModalOpen(true);
                        }}
                        className="w-full min-h-[44px] py-3 px-3 rounded-lg border border-dashed border-[var(--line)] hover:border-[var(--ember)] hover:bg-[var(--surface)] text-center text-xs text-[var(--text-2)] hover:text-[var(--ember-text)] flex items-center justify-center gap-1.5 transition-colors cursor-pointer"
                      >
                        <Plus className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                        <span>Schedule block at {formatTimeSlotLabel(slot)}</span>
                      </button>
                    )}
                  </div>
                );
              })}
            </div>

            {/* === 4. UNPLANNED TIME LOGS CARD (Per Spec Priority 1: Retrospective Logging & Separate Notes) === */}
            <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2.5">
                  <Zap className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)] shrink-0" />
                  <div>
                    <h3 className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider">
                      Unplanned Time Logs
                    </h3>
                    <p className="text-[11px] text-[var(--text-2)]">
                      Track spontaneous activities beside planned schedule without double-counting
                    </p>
                  </div>
                </div>

                <button
                  type="button"
                  onClick={() => setIsUnplannedModalOpen(true)}
                  className="px-3 py-1.5 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] hover:opacity-90 text-xs font-semibold flex items-center gap-1 border border-[var(--ember)] min-h-[44px] transition-opacity shrink-0"
                >
                  <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Log Unplanned</span>
                </button>
              </div>

              {currentDayUnplannedLogs.length === 0 ? (
                <div className="py-4 text-center border border-dashed border-[var(--line)] rounded-lg bg-[var(--surface-sunken)]">
                  <p className="text-xs text-[var(--text-2)] font-medium">
                    No unplanned time logged today.
                  </p>
                </div>
              ) : (
                <div className="flex flex-col gap-2">
                  {currentDayUnplannedLogs.map(log => (
                    <div
                      key={log.id}
                      className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-1.5"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <div className="flex items-center gap-1.5 flex-wrap">
                          <span className="px-2 py-0.5 rounded-md text-[10px] font-medium bg-[var(--surface)] text-[var(--text-2)] border border-[var(--line)]">
                            {log.category.toUpperCase()}
                          </span>
                          <span className="text-xs font-semibold text-[var(--text)]">
                            {log.title}
                          </span>
                          <span className="text-[11px] font-mono tabular-nums font-medium text-[var(--text-2)]">
                            {log.startTime} – {log.endTime} ({log.durationMinutes}m)
                          </span>
                        </div>

                        <button
                          type="button"
                          onClick={() => handleDeleteUnplannedTime(log.id)}
                          aria-label="Delete unplanned log"
                          className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--danger)] flex items-center justify-center transition-colors"
                          title="Delete unplanned log"
                        >
                          <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                        </button>
                      </div>

                      {log.hasConflictWithPlanned && (
                        <div className="text-[11px] px-2.5 py-1.5 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] border border-[var(--ember)] flex items-center gap-1.5">
                          <AlertTriangle className="w-3.5 h-3.5 stroke-[1.75] shrink-0" />
                          <span>Overlaps with scheduled plan: {log.conflictDetails || 'Active block detected'}</span>
                        </div>
                      )}

                      {log.notes && (
                        <p className="text-[11px] text-[var(--text-2)] bg-[var(--surface)] p-2 rounded-lg border border-[var(--line)]">
                          "{log.notes}"
                        </p>
                      )}
                    </div>
                  ))}
                </div>
              )}
            </div>

            {/* === 5. WHOLE-DAY / SESSION REFLECTION NOTE CARD (Per Spec Priority 1: 3-Scope Notes & Journal Sync) === */}
            <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2.5">
                  <BookOpen className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)] shrink-0" />
                  <div>
                    <h3 className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider">
                      Daily Time Blocking Reflection
                    </h3>
                    <p className="text-[11px] text-[var(--text-2)]">
                      Scope 3: Whole-day synthesis synced idempotently to your Journal
                    </p>
                  </div>
                </div>

                {isWholeSessionNoteSaved && (
                  <span className="text-[11px] px-2.5 py-0.5 rounded-md bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ok)] font-medium">
                    Synced to Journal
                  </span>
                )}
              </div>

              <textarea
                value={wholeDayNoteInput}
                onChange={e => {
                  setWholeDayNoteInput(e.target.value);
                  setIsWholeSessionNoteSaved(false);
                }}
                placeholder="Synthesize today's time allocation, focus discipline, interruptions, and energy levels for your Journal..."
                rows={3}
                className="w-full p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none focus:border-[var(--primary)] leading-relaxed resize-y"
              />

              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="text-[11px] text-[var(--text-2)]">
                  3 Note Scopes: Plan Specs → Execution Audit → Day Reflection
                </div>

                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => setGlobalActiveTab('reflect')}
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] transition-colors flex items-center gap-1.5"
                  >
                    <span>Open in Journal</span>
                    <ExternalLink className="w-3.5 h-3.5 stroke-[1.75]" />
                  </button>

                  <button
                    type="button"
                    onClick={handleSaveWholeDaySessionNote}
                    className="min-h-[44px] px-4 py-1.5 rounded-lg bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] font-semibold text-xs transition-opacity flex items-center gap-1.5"
                  >
                    <CheckCircle2 className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Save Reflection & Sync</span>
                  </button>
                </div>
              </div>
            </div>
          </div>

          {/* Right Column (1 Col): Unscheduled Task Pool / Brain Dump Drawer */}
          <div
            className={`flex flex-col gap-2.5 ${isTaskDrawerOpen ? 'block' : 'hidden lg:block'}`}
            onDragOver={handleDragOver}
            onDrop={handleDropOnPool}
          >
            <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] sticky top-4">
              <div className="flex items-center justify-between mb-3">
                <div className="flex items-center gap-2.5">
                  <Inbox className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
                  <div>
                    <h3 className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider">
                      Task Pool / Brain Dump
                    </h3>
                    <p className="text-[11px] text-[var(--text-2)] tabular-nums">
                      {poolTasks.length} unscheduled tasks
                    </p>
                  </div>
                </div>

                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setNewTaskSlot('');
                    setNewTaskDate(selectedDate);
                    setIsNewTaskModalOpen(true);
                  }}
                  className="rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-[var(--ember-text)] border border-[var(--line)] transition-colors min-w-[44px] min-h-[44px] flex items-center justify-center"
                  title="Add brain dump task"
                  aria-label="Add brain dump task"
                >
                  <Plus className="w-4 h-4 stroke-[1.75]" />
                </button>
              </div>

              {/* Quick Input Bar */}
              <form
                onSubmit={e => {
                  e.preventDefault();
                  if (!newTaskTitle.trim()) return;
                  const newTask: TimeBlockTask = {
                    id: `task_${Date.now()}`,
                    title: newTaskTitle.trim(),
                    category: newTaskCategory,
                    estimatedDurationMinutes: newTaskDuration,
                    actualDurationMinutes: newTaskDuration,
                    scheduledTime: '',
                    date: selectedDate,
                    completed: false,
                    inTimeline: false
                  };
                  setState(prev => ({ ...prev, tasks: [newTask, ...prev.tasks] }));
                  setNewTaskTitle('');
                  soundManager.playChime('success');
                }}
                className="flex items-center gap-2 mb-3"
              >
                <input
                  type="text"
                  value={newTaskTitle}
                  onChange={e => setNewTaskTitle(e.target.value)}
                  placeholder="Drop a quick task..."
                  className="flex-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] outline-none min-h-[44px]"
                />
                <button
                  type="submit"
                  className="px-3.5 py-2 min-h-[44px] rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity shrink-0"
                >
                  Add
                </button>
              </form>

              {/* Pool Task List */}
              <div className="flex flex-col gap-2 max-h-[580px] overflow-y-auto pr-1">
                {poolTasks.length > 0 ? (
                  poolTasks.map(task => {
                    const tag = getCategoryTag(task.category);

                    return (
                      <div
                        key={task.id}
                        draggable
                        onDragStart={e => handleDragStart(e, task.id)}
                        className={`p-3 rounded-lg border transition-colors cursor-grab active:cursor-grabbing ${
                          task.completed
                            ? 'bg-[var(--surface-raised)] border-[var(--line)] opacity-75'
                            : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                        }`}
                      >
                        <div className="flex items-start justify-between gap-2">
                          <div className="flex items-start gap-2.5 min-w-0 flex-1">
                            <button
                              type="button"
                              onClick={() => handleToggleTaskCompletion(task)}
                              className={`min-w-[44px] min-h-[44px] rounded-lg shrink-0 flex items-center justify-center transition-colors border ${
                                task.completed
                                  ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                                  : 'bg-[var(--surface)] border-[var(--line)]'
                              }`}
                              title="Complete task (auto-logs to active slot)"
                              aria-label="Complete task"
                            >
                              <Check className={`w-4 h-4 stroke-[2.25] ${task.completed ? 'text-[var(--on-primary)]' : 'opacity-0'}`} />
                            </button>

                            <div className="min-w-0 flex-1">
                              <span
                                className={`text-[10px] px-1.5 py-0.5 rounded-md border font-medium inline-flex items-center gap-1 ${tag.colorClass}`}
                              >
                                <Tag className="w-3 h-3 stroke-[1.75]" />
                                <span>{tag.name}</span>
                              </span>
                              <div
                                className={`text-xs font-semibold mt-1 break-words ${
                                  task.completed ? 'line-through text-[var(--text-2)]' : 'text-[var(--text)]'
                                }`}
                              >
                                {task.title}
                              </div>
                              <span className="text-[11px] text-[var(--text-2)] font-mono tabular-nums">
                                ~{task.estimatedDurationMinutes}m
                              </span>
                            </div>
                          </div>

                          <button
                            type="button"
                            onClick={() => handleDeleteTask(task.id)}
                            className="rounded-lg text-[var(--text-2)] hover:text-[var(--danger)] transition-colors shrink-0 min-w-[44px] min-h-[44px] flex items-center justify-center"
                            title="Delete"
                            aria-label="Delete task"
                          >
                            <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                          </button>
                        </div>

                        {/* Mobile Tap-To-Assign Slot Selector */}
                        <div className="mt-2 pt-2 border-t border-[var(--line)] flex items-center justify-between">
                          <span className="text-[11px] text-[var(--text-2)]">Schedule at:</span>
                          <button
                            type="button"
                            onClick={() => {
                              soundManager.playChime('click');
                              setAssigningTask(task);
                            }}
                            className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--surface)] hover:border-[var(--line-strong)] text-[var(--ok)] text-xs font-semibold flex items-center gap-1 border border-[var(--line)]"
                          >
                            <span>Pick Slot</span>
                            <ArrowRight className="w-3 h-3 stroke-[1.75]" />
                          </button>
                        </div>
                      </div>
                    );
                  })
                ) : (
                  <div className="py-8 text-center text-xs text-[var(--text-2)]">
                    Task Pool empty.
                  </div>
                )}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* 3. TAB 2: MULTI-DAY CALENDAR VIEWS (Day, 3-Day, Week, Month, Schedule) */}
      {activeTab === 'calendar' && (
        <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-4">
          {/* Sub-view switcher */}
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h3 className="text-sm font-semibold text-[var(--text)]">
              Multi-Day Calendar Overview
            </h3>

            <div className="flex flex-wrap items-center bg-[var(--surface-sunken)] p-1 rounded-xl border border-[var(--line)] text-xs font-semibold gap-1">
              {(['day', '3day', 'week', 'month', 'schedule'] as CalendarSubView[]).map(v => (
                <button
                  key={v}
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setCalendarSubView(v);
                  }}
                  className={`px-3 py-1.5 min-h-[44px] rounded-lg capitalize transition-colors ${
                    calendarSubView === v
                      ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                      : 'text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  {v === '3day' ? '3 Days' : v}
                </button>
              ))}
            </div>
          </div>

          {/* Dedicated Day Timeline View with Gap Detection & Energy Badges */}
          {calendarSubView === 'day' && (() => {
            const dayTasksSorted = state.tasks
              .filter(t => t.date === selectedDate && t.scheduledTime && t.inTimeline)
              .sort((a, b) => parseTimeMinutes(a.scheduledTime) - parseTimeMinutes(b.scheduledTime));

            const startH = state.settings?.startHour ?? 6;
            const endH = state.settings?.endHour ?? 23;
            const dayBlocks = dayTasksSorted.map(t => timeBlockTaskToConnectedTimeBlock(t));
            const dayGaps = findTimelineGaps(dayBlocks, startH, endH);

            type TimelineItem =
              | { kind: 'block'; task: TimeBlockTask; startMins: number; endMins: number; duration: number }
              | { kind: 'gap'; gap: TimelineGap; startMins: number; endMins: number; duration: number };

            const items: TimelineItem[] = [
              ...dayTasksSorted.map(t => {
                const dur = t.actualDurationMinutes || t.estimatedDurationMinutes || 30;
                const sMins = parseTimeMinutes(t.scheduledTime);
                return {
                  kind: 'block' as const,
                  task: t,
                  startMins: sMins,
                  endMins: sMins + dur,
                  duration: dur
                };
              }),
              ...dayGaps.map(g => {
                const sMins = parseTimeMinutes(g.startTime);
                return {
                  kind: 'gap' as const,
                  gap: g,
                  startMins: sMins,
                  endMins: sMins + g.durationMinutes,
                  duration: g.durationMinutes
                };
              })
            ].sort((a, b) => a.startMins - b.startMins);

            return (
              <div className="flex flex-col gap-4">
                {/* Day Overview Banner */}
                <div className="flex flex-wrap items-center justify-between gap-2 p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
                  <div className="flex items-center gap-2.5">
                    <div className="w-9 h-9 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] border border-[var(--ember)]/30 flex items-center justify-center shrink-0">
                      <CalendarIcon className="w-4 h-4 stroke-[1.75]" />
                    </div>
                    <div>
                      <h4 className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider tabular-nums">
                        Continuous Day Timeline — {isToday ? 'Today' : selectedDate}
                      </h4>
                      <p className="text-[11px] text-[var(--text-2)] tabular-nums">
                        {dayTasksSorted.length} scheduled blocks • {dayGaps.length} detected gaps ({dayGaps.reduce((acc, g) => acc + g.durationMinutes, 0)}m free)
                      </p>
                    </div>
                  </div>

                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        const nextSlot = findNextFreeSlot(dayBlocks, 30, startH, endH);
                        openQuickAdd('timeblock', {
                          date: selectedDate,
                          startTime: nextSlot?.startTime || '09:00',
                          duration: 30
                        });
                      }}
                      className="px-3.5 py-2 min-h-[44px] rounded-lg bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5 transition-opacity"
                    >
                      <Plus className="w-4 h-4 stroke-[1.75]" />
                      <span>Add Block</span>
                    </button>
                  </div>
                </div>

                {/* Day Timeline Container */}
                <div className="flex flex-col gap-2.5">
                  {items.length === 0 ? (
                    <div className="py-12 text-center flex flex-col items-center justify-center gap-3 p-6 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)]">
                      <Coffee className="w-7 h-7 text-[var(--text-2)] stroke-[1.75]" />
                      <p className="text-xs text-[var(--text-2)]">No scheduled blocks for this day.</p>
                      <button
                        type="button"
                        onClick={() => openQuickAdd('timeblock', { date: selectedDate, startTime: '09:00' })}
                        className="px-4 py-2 min-h-[44px] rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity"
                      >
                        Create Your First Block
                      </button>
                    </div>
                  ) : (
                    items.map(item => {
                      if (item.kind === 'gap') {
                        const gap = item.gap;
                        const isRest = gap.gapType === 'rest_gap';

                        return (
                          <div
                            key={`gap_${gap.startTime}_${gap.endTime}`}
                            className={`p-3 rounded-xl border transition-colors flex flex-wrap items-center justify-between gap-3 ${
                              isRest
                                ? 'bg-[var(--surface-raised)] border-[var(--ok)]/30 text-[var(--ok)]'
                                : 'bg-[var(--surface-sunken)] border-dashed border-[var(--line)] text-[var(--text-2)] hover:border-[var(--line-strong)]'
                            }`}
                          >
                            <div className="flex items-center gap-2.5 min-w-0">
                              <span className="shrink-0 text-[var(--text-2)]">
                                {isRest ? <Coffee className="w-4 h-4 stroke-[1.75]" /> : <Hourglass className="w-4 h-4 stroke-[1.75]" />}
                              </span>
                              <div className="min-w-0">
                                <div className="text-xs font-semibold flex flex-wrap items-center gap-2">
                                  <span className="font-mono text-[11px] text-[var(--text)] tabular-nums">
                                    {gap.startTime} – {gap.endTime}
                                  </span>
                                  <span className="text-[10px] px-1.5 py-0.5 rounded-md font-semibold uppercase tracking-wider bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] tabular-nums">
                                    {gap.durationMinutes}m {isRest ? 'Rest Gap' : 'Focus Window'}
                                  </span>
                                </div>
                                <p className="text-[11px] text-[var(--text-2)] truncate mt-0.5">
                                  {isRest
                                    ? 'Good window for hydration, a brief walk, or breathing.'
                                    : 'Unscheduled window available for focused work.'}
                                </p>
                              </div>
                            </div>

                            <button
                              type="button"
                              onClick={() => {
                                soundManager.playChime('click');
                                openQuickAdd('timeblock', {
                                  date: selectedDate,
                                  startTime: gap.startTime,
                                  duration: Math.min(gap.durationMinutes, 60)
                                });
                              }}
                              className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--surface)] hover:border-[var(--line-strong)] border border-[var(--line)] text-xs font-semibold text-[var(--ember-text)] flex items-center gap-1 shrink-0 transition-colors"
                              title="Fill this gap with a scheduled block"
                            >
                              <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
                              <span>Fill Slot</span>
                            </button>
                          </div>
                        );
                      }

                      // Scheduled Block
                      const task = item.task;
                      const tag = getCategoryTag(task.category);
                      const energyBadge = getEnergyBadge(task.isBuffer ? ['energy:recovery'] : [], task.category);
                      const endTime = calculateEndTime(task.scheduledTime, item.duration);

                      return (
                        <div
                          key={task.id}
                          className={`p-3.5 rounded-xl border transition-colors flex flex-col gap-2.5 ${
                            task.completed
                              ? 'bg-[var(--surface-raised)] border-[var(--line)] opacity-75'
                              : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                          }`}
                        >
                          <div className="flex flex-wrap items-start justify-between gap-3">
                            {/* Checkbox & Details */}
                            <div className="flex items-start gap-2.5 min-w-0 flex-1">
                              <button
                                type="button"
                                onClick={() => handleToggleTaskCompletion(task)}
                                className={`min-w-[44px] min-h-[44px] rounded-lg shrink-0 flex items-center justify-center transition-colors border ${
                                  task.completed
                                    ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                                    : 'bg-[var(--surface)] border-[var(--line)] hover:border-[var(--line-strong)]'
                                }`}
                                title="Toggle completion"
                                aria-label={`Toggle completion for ${task.title}`}
                              >
                                <Check className={`w-4 h-4 stroke-[2.25] ${task.completed ? 'text-[var(--on-primary)]' : 'opacity-0'}`} />
                              </button>

                              <div className="min-w-0 flex-1">
                                <div className="flex items-center gap-1.5 flex-wrap mb-1">
                                  {/* Time Span */}
                                  <span className="font-mono text-xs font-semibold text-[var(--text)] bg-[var(--surface)] px-2 py-0.5 rounded-md border border-[var(--line)] tabular-nums">
                                    {task.scheduledTime} – {endTime}
                                  </span>

                                  {/* Energy Badge */}
                                  <span className={`text-[10px] px-2 py-0.5 rounded-md border font-semibold flex items-center gap-1 ${energyBadge.bgClass} ${energyBadge.colorClass} ${energyBadge.borderClass}`}>
                                    <span>{energyBadge.label}</span>
                                  </span>

                                  {/* Category Tag */}
                                  <span className={`text-[10px] px-2 py-0.5 rounded-md border font-semibold inline-flex items-center gap-1 ${tag.colorClass}`}>
                                    <Tag className="w-3 h-3 stroke-[1.75]" />
                                    <span>{tag.name}</span>
                                  </span>
                                </div>

                                <h4 className={`text-sm font-semibold break-words ${task.completed ? 'line-through text-[var(--text-2)]' : 'text-[var(--text)]'}`}>
                                  {task.title}
                                </h4>

                                {task.notes && (
                                  <p className="text-xs text-[var(--text-2)] mt-1 line-clamp-2 italic">
                                    "{task.notes}"
                                  </p>
                                )}
                              </div>
                            </div>

                            {/* Duration Adjustments & Quick Actions */}
                            <div className="flex flex-wrap items-center gap-1.5 shrink-0">
                              <button
                                type="button"
                                onClick={() => handleAdjustDuration(task.id, -15)}
                                className="px-2.5 py-1.5 min-h-[44px] rounded-lg bg-[var(--surface)] hover:border-[var(--line-strong)] text-[var(--text-2)] hover:text-[var(--text)] text-xs font-mono font-semibold transition-colors border border-[var(--line)] tabular-nums"
                                title="Shorten by 15 mins"
                              >
                                -15m
                              </button>
                              <span className="text-xs font-mono font-semibold text-[var(--text)] px-1 tabular-nums">
                                {item.duration}m
                              </span>
                              <button
                                type="button"
                                onClick={() => handleAdjustDuration(task.id, 15)}
                                className="px-2.5 py-1.5 min-h-[44px] rounded-lg bg-[var(--surface)] hover:border-[var(--line-strong)] text-[var(--text-2)] hover:text-[var(--text)] text-xs font-mono font-semibold transition-colors border border-[var(--line)] tabular-nums"
                                title="Extend by 15 mins"
                              >
                                +15m
                              </button>

                              <button
                                type="button"
                                onClick={() => handleStartFocus(task)}
                                className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--ember-soft)] hover:border-[var(--ember)] text-[var(--ember-text)] text-xs font-semibold flex items-center gap-1 border border-[var(--ember)]/30 transition-colors"
                                title="Launch Focus Sprint"
                              >
                                <Target className="w-3.5 h-3.5 stroke-[1.75]" />
                                <span>Focus</span>
                              </button>

                              <button
                                type="button"
                                onClick={() => openEditCustomTimeModal(task)}
                                className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] hover:border-[var(--line-strong)] text-[var(--ember-text)] transition-colors border border-[var(--line)] flex items-center justify-center"
                                title="Edit exact time & notes"
                                aria-label="Edit block time and notes"
                              >
                                <Edit3 className="w-3.5 h-3.5 stroke-[1.75]" />
                              </button>

                              <button
                                type="button"
                                onClick={() => handleSendToPool(task.id)}
                                className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] hover:border-[var(--line-strong)] text-[var(--text-2)] hover:text-[var(--text)] transition-colors border border-[var(--line)] flex items-center justify-center"
                                title="Move to backlog pool"
                                aria-label="Move to backlog pool"
                              >
                                <RotateCcw className="w-3.5 h-3.5 stroke-[1.75]" />
                              </button>

                              <button
                                type="button"
                                onClick={() => handleDeleteTask(task.id)}
                                className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] hover:border-[var(--danger)] text-[var(--text-2)] hover:text-[var(--danger)] transition-colors border border-[var(--line)] flex items-center justify-center"
                                title="Delete task"
                                aria-label="Delete task"
                              >
                                <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                              </button>
                            </div>
                          </div>
                        </div>
                      );
                    })
                  )}
                </div>

                {/* Backlog Drawer for 1-Tap Auto-Fit */}
                {poolTasks.length > 0 && (
                  <div className="p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] mt-2">
                    <div className="flex flex-wrap items-center justify-between gap-2 mb-2.5">
                      <div className="flex items-center gap-2">
                        <Inbox className="w-4 h-4 text-[var(--ember-text)] stroke-[1.75]" />
                        <h4 className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider tabular-nums">
                          Backlog Task Pool ({poolTasks.length} Unscheduled)
                        </h4>
                      </div>
                      <span className="text-[11px] text-[var(--text-2)]">1-Tap Auto-Fit into free timeline gaps</span>
                    </div>

                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                      {poolTasks.slice(0, 6).map(task => {
                        const tag = getCategoryTag(task.category);
                        return (
                          <div
                            key={task.id}
                            className="p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex items-center justify-between gap-2"
                          >
                            <div className="min-w-0 flex-1">
                              <span className={`text-[10px] px-1.5 py-0.5 rounded font-semibold ${tag.colorClass}`}>
                                {tag.name}
                              </span>
                              <div className="text-xs font-semibold text-[var(--text)] break-words leading-tight mt-0.5">
                                {task.title}
                              </div>
                              <span className="text-[11px] text-[var(--text-2)] font-mono tabular-nums">
                                ~{task.estimatedDurationMinutes}m
                              </span>
                            </div>

                            <button
                              type="button"
                              onClick={() => handleAutoFitTask(task)}
                              className="px-3 py-1.5 min-h-[44px] rounded-lg bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold shrink-0 flex items-center gap-1 transition-opacity"
                              title="Auto-place in earliest free gap"
                            >
                              <Zap className="w-3.5 h-3.5 stroke-[1.75]" />
                              <span>Auto-Fit</span>
                            </button>
                          </div>
                        );
                      })}
                    </div>
                  </div>
                )}
              </div>
            );
          })()}

          {/* Week View with Workload Distribution Banner */}
          {calendarSubView === 'week' && (() => {
            const workload = computeWeekWorkload(state.tasks, calendarDates);

            return (
              <div className="flex flex-col gap-3">
                {/* Weekly Workload Distribution Banner */}
                <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <h4 className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider flex flex-wrap items-center gap-2">
                        <BarChart3 className="w-4 h-4 text-[var(--ember-text)] stroke-[1.75]" />
                        <span>Weekly Workload Distribution</span>
                        {workload.overloadedDayCount > 0 && (
                          <span className="text-[10px] px-2 py-0.5 rounded-md bg-[var(--ember-soft)] text-[var(--warn)] border border-[var(--warn)]/40 font-semibold inline-flex items-center gap-1 tabular-nums">
                            <AlertTriangle className="w-3 h-3 stroke-[1.75]" />
                            <span>{workload.overloadedDayCount} Overloaded Day(s) (&gt;6h)</span>
                          </span>
                        )}
                      </h4>
                      <p className="text-[11px] text-[var(--text-2)] mt-0.5 tabular-nums">
                        {workload.totalWeekHours}h scheduled • {workload.completedWeekHours}h completed
                        {workload.busiestDay && ` • Peak: ${workload.busiestDay}`}
                      </p>
                    </div>

                    <div className="text-right tabular-nums">
                      <span className="text-sm font-mono font-semibold text-[var(--ok)]">
                        {workload.totalWeekHours > 0
                          ? Math.round((workload.completedWeekHours / workload.totalWeekHours) * 100)
                          : 0}
                        %
                      </span>
                      <span className="text-[10px] text-[var(--text-2)] block">Completed</span>
                    </div>
                  </div>

                  {/* 7-Day Mini-Distribution Bar */}
                  <div className="grid grid-cols-7 gap-1.5 pt-1">
                    {workload.days.map(d => {
                      const isSel = d.date === selectedDate;
                      return (
                        <button
                          key={d.date}
                          type="button"
                          onClick={() => setSelectedDate(d.date)}
                          className={`p-1.5 min-h-[44px] rounded-lg border text-center transition-colors ${
                            isSel
                              ? 'bg-[var(--surface-raised)] border-[var(--primary)]'
                              : d.isOverloaded
                              ? 'bg-[var(--ember-soft)] border-[var(--warn)]/40 text-[var(--warn)]'
                              : 'bg-[var(--surface)] border-[var(--line)] hover:border-[var(--line-strong)]'
                          }`}
                        >
                          <div className="text-[9px] font-semibold text-[var(--text-2)] uppercase">{d.dayName}</div>
                          <div className="text-xs font-mono font-semibold text-[var(--text)] mt-0.5 tabular-nums">
                            {d.totalHours}h
                          </div>
                          <div className="w-full bg-[var(--surface-sunken)] h-1 rounded-full mt-1 overflow-hidden">
                            <div
                              className="bg-[var(--primary)] h-full"
                              style={{
                                width: `${d.totalHours > 0 ? Math.min(100, (d.completedHours / d.totalHours) * 100) : 0}%`
                              }}
                            />
                          </div>
                        </button>
                      );
                    })}
                  </div>
                </div>

                {/* 7-Column Day Cards */}
                <div className="overflow-x-auto">
                  <div className="grid border-b border-[var(--line)] pb-2 mb-2 gap-1" style={{ gridTemplateColumns: `repeat(${calendarDates.length}, minmax(140px, 1fr))` }}>
                    {calendarDates.map(d => {
                      const { dayName, dayNum, isToday: isDToday } = formatDayHeader(d);
                      const dIso = formatDateISO(d);
                      return (
                        <button
                          key={dIso}
                          type="button"
                          onClick={() => setSelectedDate(dIso)}
                          className={`text-center py-1.5 min-h-[44px] rounded-lg transition-colors border ${
                            dIso === selectedDate ? 'bg-[var(--surface-raised)] border-[var(--primary)]' : 'border-transparent hover:bg-[var(--surface-sunken)]'
                          }`}
                        >
                          <div className="text-[10px] font-semibold uppercase text-[var(--text-2)]">{dayName}</div>
                          <div className={`w-7 h-7 mx-auto mt-0.5 rounded-full flex items-center justify-center text-xs font-mono font-semibold tabular-nums ${isDToday ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text)]'}`}>
                            {dayNum}
                          </div>
                        </button>
                      );
                    })}
                  </div>

                  <div className="grid gap-2" style={{ gridTemplateColumns: `repeat(${calendarDates.length}, minmax(140px, 1fr))` }}>
                    {calendarDates.map(d => {
                      const dIso = formatDateISO(d);
                      const dayTasks = getTasksForDate(dIso);

                      return (
                        <div key={dIso} className="p-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] min-h-[300px] flex flex-col gap-2">
                          <div className="flex items-center justify-between text-[11px] font-semibold text-[var(--text-2)] tabular-nums">
                            <span>{dayTasks.length} blocks</span>
                            <button
                              type="button"
                              onClick={() => {
                                setNewTaskSlot('09:00');
                                setNewTaskDate(dIso);
                                setIsNewTaskModalOpen(true);
                              }}
                              className="min-h-[44px] px-2 text-[var(--ember-text)] hover:underline font-semibold"
                            >
                              + Add
                            </button>
                          </div>

                          {dayTasks.map(t => {
                            const tag = getCategoryTag(t.category);
                            return (
                              <div
                                key={t.id}
                                className={`p-2 rounded-lg border flex flex-col gap-1 text-xs ${
                                  t.completed ? 'opacity-60 line-through' : ''
                                } ${tag.colorClass}`}
                              >
                                <div className="font-semibold flex items-center justify-between tabular-nums">
                                  <span className="font-mono text-[10px]">{t.scheduledTime}</span>
                                  <span>{t.actualDurationMinutes || 30}m</span>
                                </div>
                                <div className="font-semibold break-words leading-tight">{t.title}</div>
                              </div>
                            );
                          })}
                        </div>
                      );
                    })}
                  </div>
                </div>
              </div>
            );
          })()}

          {/* 3-Day Multi-Column Grid */}
          {calendarSubView === '3day' && (
            <div className="overflow-x-auto">
              <div className="grid border-b border-[var(--line)] pb-2 mb-2 gap-1" style={{ gridTemplateColumns: `repeat(${calendarDates.length}, minmax(140px, 1fr))` }}>
                {calendarDates.map(d => {
                  const { dayName, dayNum, isToday: isDToday } = formatDayHeader(d);
                  const dIso = formatDateISO(d);
                  return (
                    <button
                      key={dIso}
                      type="button"
                      onClick={() => setSelectedDate(dIso)}
                      className={`text-center py-1.5 min-h-[44px] rounded-lg transition-colors border ${
                        dIso === selectedDate ? 'bg-[var(--surface-raised)] border-[var(--primary)]' : 'border-transparent hover:bg-[var(--surface-sunken)]'
                      }`}
                    >
                      <div className="text-[10px] font-semibold uppercase text-[var(--text-2)]">{dayName}</div>
                      <div className={`w-7 h-7 mx-auto mt-0.5 rounded-full flex items-center justify-center text-xs font-mono font-semibold tabular-nums ${isDToday ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text)]'}`}>
                        {dayNum}
                      </div>
                    </button>
                  );
                })}
              </div>

              <div className="grid gap-2" style={{ gridTemplateColumns: `repeat(${calendarDates.length}, minmax(140px, 1fr))` }}>
                {calendarDates.map(d => {
                  const dIso = formatDateISO(d);
                  const dayTasks = getTasksForDate(dIso);

                  return (
                    <div key={dIso} className="p-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] min-h-[300px] flex flex-col gap-2">
                      <div className="flex items-center justify-between text-[11px] font-semibold text-[var(--text-2)] tabular-nums">
                        <span>{dayTasks.length} blocks</span>
                        <button
                          type="button"
                          onClick={() => {
                            setNewTaskSlot('09:00');
                            setNewTaskDate(dIso);
                            setIsNewTaskModalOpen(true);
                          }}
                          className="min-h-[44px] px-2 text-[var(--ember-text)] hover:underline font-semibold"
                        >
                          + Add
                        </button>
                      </div>

                      {dayTasks.map(t => {
                        const tag = getCategoryTag(t.category);
                        return (
                          <div
                            key={t.id}
                            className={`p-2 rounded-lg border flex flex-col gap-1 text-xs ${
                              t.completed ? 'opacity-60 line-through' : ''
                            } ${tag.colorClass}`}
                          >
                            <div className="font-semibold flex items-center justify-between tabular-nums">
                              <span className="font-mono text-[10px]">{t.scheduledTime}</span>
                              <span>{t.actualDurationMinutes || 30}m</span>
                            </div>
                            <div className="font-semibold break-words leading-tight">{t.title}</div>
                          </div>
                        );
                      })}
                    </div>
                  );
                })}
              </div>
            </div>
          )}

          {/* Chronological Agenda List View */}
          {calendarSubView === 'schedule' && (() => {
            const agendaItems = filterAgendaItems(state.tasks, {
              query: agendaSearchQuery,
              filter: agendaStatusFilter
            });

            // Group by Date
            const groupedByDate: Record<string, TimeBlockTask[]> = {};
            for (const task of agendaItems) {
              if (!groupedByDate[task.date]) {
                groupedByDate[task.date] = [];
              }
              groupedByDate[task.date].push(task);
            }

            const dates = Object.keys(groupedByDate).sort();

            return (
              <div className="flex flex-col gap-3">
                {/* Search and Filter Controls */}
                <div className="flex flex-wrap items-center justify-between gap-2 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
                  <input
                    type="text"
                    value={agendaSearchQuery}
                    onChange={e => setAgendaSearchQuery(e.target.value)}
                    placeholder="Search agenda items..."
                    className="py-2 px-3 min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] outline-none min-w-[180px] flex-1"
                  />

                  <div className="flex items-center gap-1 bg-[var(--surface)] p-1 rounded-lg border border-[var(--line)]">
                    {(['all', 'pending', 'completed'] as const).map(f => (
                      <button
                        key={f}
                        type="button"
                        onClick={() => {
                          soundManager.playChime('click');
                          setAgendaStatusFilter(f);
                        }}
                        className={`px-3 py-1.5 min-h-[44px] rounded-md text-xs font-semibold capitalize transition-colors ${
                          agendaStatusFilter === f
                            ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                            : 'text-[var(--text-2)] hover:text-[var(--text)]'
                        }`}
                      >
                        {f}
                      </button>
                    ))}
                  </div>
                </div>

                {/* Agenda Items Grouped by Date */}
                {dates.length === 0 ? (
                  <div className="py-12 text-center text-xs text-[var(--text-2)] bg-[var(--surface-sunken)] rounded-xl border border-dashed border-[var(--line)] p-6">
                    No agenda blocks matching your filter.
                  </div>
                ) : (
                  dates.map(dateKey => {
                    const tasksForDay = groupedByDate[dateKey];
                    const isDayToday = dateKey === getTodayStr();

                    return (
                      <div key={dateKey} className="flex flex-col gap-2">
                        <div className="flex items-center justify-between px-1 pt-2">
                          <span className="text-xs font-mono font-semibold text-[var(--ember-text)] flex items-center gap-1.5 tabular-nums">
                            <CalendarIcon className="w-3.5 h-3.5 stroke-[1.75]" />
                            <span>{isDayToday ? 'Today' : dateKey}</span>
                          </span>
                          <span className="text-[11px] text-[var(--text-2)] tabular-nums">
                            {tasksForDay.length} blocks
                          </span>
                        </div>

                        {tasksForDay.map(task => {
                          const tag = getCategoryTag(task.category);
                          const energyBadge = getEnergyBadge(task.isBuffer ? ['energy:recovery'] : [], task.category);
                          const dur = task.actualDurationMinutes || task.estimatedDurationMinutes || 30;
                          const endTime = calculateEndTime(task.scheduledTime, dur);

                          return (
                            <div
                              key={task.id}
                              className={`p-3 rounded-xl border transition-colors flex flex-wrap items-center justify-between gap-3 ${
                                task.completed
                                  ? 'bg-[var(--surface-raised)] border-[var(--line)] opacity-75'
                                  : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                              }`}
                            >
                              <div className="flex items-center gap-2.5 min-w-0 flex-1">
                                <button
                                  type="button"
                                  onClick={() => handleToggleTaskCompletion(task)}
                                  className={`min-w-[44px] min-h-[44px] rounded-lg shrink-0 flex items-center justify-center transition-colors border ${
                                    task.completed
                                      ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                                      : 'bg-[var(--surface)] border-[var(--line)]'
                                  }`}
                                  aria-label={`Toggle completion for ${task.title}`}
                                >
                                  <Check className={`w-4 h-4 stroke-[2.25] ${task.completed ? 'text-[var(--on-primary)]' : 'opacity-0'}`} />
                                </button>

                                <div className="min-w-0 flex-1">
                                  <div className="flex items-center gap-1.5 flex-wrap">
                                    <span className="font-mono text-[11px] font-semibold text-[var(--text)] tabular-nums">
                                      {task.scheduledTime} – {endTime}
                                    </span>
                                    <span className={`text-[10px] px-1.5 py-0.5 rounded border font-semibold ${energyBadge.bgClass} ${energyBadge.colorClass} ${energyBadge.borderClass}`}>
                                      {energyBadge.label}
                                    </span>
                                    <span className={`text-[10px] px-1.5 py-0.5 rounded border font-semibold ${tag.colorClass}`}>
                                      {tag.name}
                                    </span>
                                  </div>
                                  <div className={`text-xs font-semibold break-words leading-tight mt-0.5 ${task.completed ? 'line-through text-[var(--text-2)]' : 'text-[var(--text)]'}`}>
                                    {task.title}
                                  </div>
                                </div>
                              </div>

                              <div className="flex items-center gap-1.5 shrink-0">
                                <button
                                  type="button"
                                  onClick={() => handleStartFocus(task)}
                                  className="px-2.5 py-1.5 min-h-[44px] rounded-lg bg-[var(--ember-soft)] hover:border-[var(--ember)] text-[var(--ember-text)] text-xs font-semibold flex items-center gap-1 border border-[var(--ember)]/30 transition-colors"
                                  title="Launch Focus Sprint"
                                >
                                  <Target className="w-3.5 h-3.5 stroke-[1.75]" />
                                  <span className="hidden sm:inline">Focus</span>
                                </button>
                                <button
                                  type="button"
                                  onClick={() => openEditCustomTimeModal(task)}
                                  className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--ember-text)] flex items-center justify-center transition-colors"
                                  title="Edit"
                                  aria-label="Edit block"
                                >
                                  <Edit3 className="w-3.5 h-3.5 stroke-[1.75]" />
                                </button>
                                <button
                                  type="button"
                                  onClick={() => handleDeleteTask(task.id)}
                                  className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--danger)] flex items-center justify-center transition-colors"
                                  title="Delete"
                                  aria-label="Delete block"
                                >
                                  <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                                </button>
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    );
                  })
                )}
              </div>
            );
          })()}

          {/* Month Grid */}
          {calendarSubView === 'month' && (
            <div className="grid grid-cols-7 gap-1.5">
              {getMonthGridDays(selectedDateObj.getFullYear(), selectedDateObj.getMonth()).map((d, i) => {
                const dIso = formatDateISO(d);
                const dayTasks = getTasksForDate(dIso);
                const isSelected = dIso === selectedDate;
                return (
                  <button
                    key={i}
                    type="button"
                    onClick={() => {
                      setSelectedDate(dIso);
                      setActiveTab('hourly');
                    }}
                    className={`min-h-[80px] p-1.5 rounded-lg border flex flex-col items-stretch text-left gap-1 transition-colors ${
                      isSelected ? 'bg-[var(--surface-raised)] border-[var(--primary)]' : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                    }`}
                  >
                    <span className="text-[10px] font-mono font-semibold text-[var(--text-2)] tabular-nums">{d.getDate()}</span>
                    {dayTasks.slice(0, 2).map(t => (
                      <span key={t.id} className="text-[9px] px-1 py-0.5 rounded truncate bg-[var(--surface)] text-[var(--text)] border border-[var(--line)]">
                        {t.title}
                      </span>
                    ))}
                    {dayTasks.length > 2 && (
                      <span className="text-[9px] text-[var(--ember-text)] tabular-nums">+{dayTasks.length - 2} more</span>
                    )}
                  </button>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* 4. TAB 3: VISUAL HEATMAP & CONSISTENCY */}
      {activeTab === 'heatmap' && (
        <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h3 className="text-sm font-semibold text-[var(--text)]">
              28-Day Focus Consistency Heatmap
            </h3>
            <div className="flex items-center gap-1.5 text-[11px] text-[var(--text-2)]">
              <span>Low</span>
              <span className="w-3 h-3 rounded-sm bg-[var(--surface-sunken)] border border-[var(--line)]" />
              <span className="w-3 h-3 rounded-sm bg-[var(--surface-raised)] border border-[var(--line-strong)]" />
              <span className="w-3 h-3 rounded-sm bg-[var(--primary)]" />
              <span className="w-3 h-3 rounded-sm bg-[var(--ember)]" />
              <span>High</span>
            </div>
          </div>

          <div className="grid grid-cols-7 gap-2">
            {['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'].map(day => (
              <div key={day} className="text-center text-[10px] font-semibold text-[var(--text-2)]">
                {day}
              </div>
            ))}

            {Array.from({ length: 28 }).map((_, idx) => {
              const d = new Date();
              d.setDate(d.getDate() - (27 - idx));
              const dIso = formatDateISO(d);
              const m = computeDailyTimeMetrics(state.tasks, dIso);

              let bg = 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text)]';
              if (m.completedHours >= 4) bg = 'bg-[var(--ember)] border-[var(--ember)] text-white';
              else if (m.completedHours >= 2) bg = 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]';
              else if (m.completedHours > 0) bg = 'bg-[var(--surface-raised)] border-[var(--line-strong)] text-[var(--text)]';

              return (
                <button
                  key={dIso}
                  type="button"
                  onClick={() => {
                    setSelectedDate(dIso);
                    setActiveTab('hourly');
                  }}
                  className={`p-2 rounded-lg border flex flex-col items-center justify-center min-h-[58px] transition-colors hover:border-[var(--line-strong)] ${bg}`}
                >
                  <span className="text-[10px] font-mono opacity-80 tabular-nums">{d.getDate()}</span>
                  <span className="text-xs font-mono font-semibold mt-0.5 tabular-nums">{m.completedHours}h</span>
                </button>
              );
            })}
          </div>
        </div>
      )}

      {/* 5. Utility Footbar: JSON Backup, Test Alert & Tag Manager */}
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
                    className="py-1.5 px-3 min-h-[44px] rounded-lg bg-[var(--ember)] text-white text-xs font-semibold self-end"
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
                          <span className="w-6 h-6 rounded-md bg-[var(--ember)] text-white text-xs font-semibold flex items-center justify-center tabular-nums">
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
                                  ? 'bg-[var(--ember)] text-white font-semibold'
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
                className="px-5 py-2 min-h-[44px] rounded-lg bg-[var(--ember)] hover:opacity-90 text-white font-semibold text-xs transition-opacity flex items-center gap-1.5 tabular-nums"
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
                      className="py-1.5 px-3 min-h-[44px] rounded-lg bg-[var(--ember)] text-white text-xs font-semibold self-end"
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

      {/* === MODAL 3: LOG UNPLANNED TIME (Per Spec Priority 1) === */}
      {isUnplannedModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60">
          <div className="w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-xl bg-[var(--surface)] border border-[var(--line)] p-5 flex flex-col gap-4">
            <div className="flex items-start justify-between">
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] flex items-center justify-center shrink-0">
                  <Zap className="w-4 h-4 stroke-[1.75]" />
                </div>
                <div>
                  <h3 className="text-sm font-semibold text-[var(--text)]">
                    Log Unplanned Time
                  </h3>
                  <p className="text-[11px] text-[var(--text-2)]">
                    Retrospectively track unplanned activities side-by-side with your planned day
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setIsUnplannedModalOpen(false)}
                className="min-w-[44px] min-h-[44px] rounded-lg hover:bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                aria-label="Close unplanned time modal"
              >
                <X className="w-5 h-5 stroke-[1.75]" />
              </button>
            </div>

            {/* Title & Category */}
            <div className="flex flex-col gap-2.5">
              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                  Activity Title:
                </label>
                <input
                  type="text"
                  value={unplannedTitle}
                  onChange={e => setUnplannedTitle(e.target.value)}
                  placeholder="e.g. Unscheduled client emergency call"
                  className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                />
              </div>

              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                  Category:
                </label>
                <select
                  value={unplannedCategory}
                  onChange={e => setUnplannedCategory(e.target.value)}
                  className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none min-h-[44px]"
                >
                  {state.categories.map(c => (
                    <option key={c.id} value={c.id}>
                      {c.name}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            {/* Start and End Times */}
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                  Start Time:
                </label>
                <input
                  type="time"
                  value={unplannedStartTime}
                  onChange={e => setUnplannedStartTime(e.target.value)}
                  className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] font-mono font-semibold text-xs text-[var(--text)] outline-none min-h-[44px]"
                />
              </div>

              <div>
                <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                  End Time:
                </label>
                <input
                  type="time"
                  value={unplannedEndTime}
                  onChange={e => setUnplannedEndTime(e.target.value)}
                  className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] font-mono font-semibold text-xs text-[var(--text)] outline-none min-h-[44px]"
                />
              </div>
            </div>

            {/* Overlap Detection Warning Box (Per Spec Priority 1) */}
            {(() => {
              const conflict = checkUnplannedTimeOverlap(
                unplannedStartTime,
                unplannedEndTime,
                timelineTasks
              );
              if (conflict.hasOverlap) {
                return (
                  <div className="p-3 rounded-xl bg-[var(--ember-soft)] border border-[var(--warn)]/30 text-[11px] text-[var(--warn)] flex items-start gap-2">
                    <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5 stroke-[1.75]" />
                    <div>
                      <span className="font-semibold">Schedule Overlap Detected:</span>
                      <p className="mt-0.5">{conflict.conflictDetails}</p>
                      <p className="text-[10px] text-[var(--text-2)] mt-1">
                        Logged side-by-side without double-counting planned hours.
                      </p>
                    </div>
                  </div>
                );
              }
              return (
                <div className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--ok)]/30 text-[11px] text-[var(--ok)] flex items-center gap-1.5">
                  <Check className="w-3.5 h-3.5 stroke-[2] shrink-0" />
                  <span>No conflict with existing planned schedule blocks.</span>
                </div>
              );
            })()}

            {/* Unplanned Notes */}
            <div>
              <label className="text-[11px] font-semibold text-[var(--text-2)] block">
                Unplanned Time Notes & Context:
              </label>
              <textarea
                value={unplannedNotes}
                onChange={e => setUnplannedNotes(e.target.value)}
                placeholder="What prompted this unplanned work? How should this be budgeted in the future?"
                rows={2}
                className="w-full mt-1 py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none focus:border-[var(--primary)]"
              />
            </div>

            {/* Actions */}
            <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
              <button
                type="button"
                onClick={() => setIsUnplannedModalOpen(false)}
                className="px-3.5 py-2 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-xs font-semibold text-[var(--text-2)] border border-[var(--line)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleSaveUnplannedTime}
                className="px-4 py-2 min-h-[44px] rounded-lg bg-[var(--ember)] hover:opacity-90 text-xs font-semibold text-white flex items-center gap-1.5 transition-opacity"
              >
                <CheckCircle2 className="w-4 h-4 stroke-[1.75]" />
                <span>Save Unplanned Time Log</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
