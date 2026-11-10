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
  Sparkles,
  ArrowRight,
  Edit3,
  Coffee,
  Zap,
  Split,
  AlertTriangle,
  FileText,
  ArrowUp,
  ArrowDown,
  ExternalLink,
  ShieldAlert,
  HelpCircle,
  Play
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
import { scheduleHardAlarm, cancelHardAlarm, computeAlarmTriggerTime } from '../../services/NativeAlarmBridge';
import { FrictionLogModal } from '../habits/FrictionLogModal';

type MainViewTab = 'hourly' | 'calendar' | 'heatmap' | 'categories';
type CalendarSubView = 'day' | '3day' | 'week' | 'month' | 'schedule';

export const TimeBlockingView: React.FC = () => {
  const {
    state: appState,
    setState: setAppState,
    updateTimeBlocks,
    awardXp,
    awardCoins,
    showToast,
    openQuickAdd,
    saveJournalEntry,
    setActiveTab: setGlobalActiveTab,
    triggerAlarmModal
  } = useApp();

  const [state, setState] = useState<TimeBlockingState>(() => loadTimeBlockingState(appState));
  const [selectedDate, setSelectedDate] = useState<string>(getTodayStr());
  const [activeTab, setActiveTab] = useState<MainViewTab>('hourly');
  const [daySubView, setDaySubView] = useState<'grid' | 'phone-stream' | 'phone-stack' | 'cards'>('grid');
  const [calendarSubView, setCalendarSubView] = useState<CalendarSubView>('week');
  const [isTaskDrawerOpen, setIsTaskDrawerOpen] = useState<boolean>(true);
  const [isScheduleSettingsOpen, setIsScheduleSettingsOpen] = useState<boolean>(false);
  const [isTagModalOpen, setIsTagModalOpen] = useState<boolean>(false);
  const [isShutdownModalOpen, setIsShutdownModalOpen] = useState<boolean>(false);
  const [isNewTaskModalOpen, setIsNewTaskModalOpen] = useState<boolean>(false);
  const [isEditCustomTimeOpen, setIsEditCustomTimeOpen] = useState<boolean>(false);
  const [isFrictionModalOpen, setIsFrictionModalOpen] = useState<boolean>(false);
  const [frictionTargetTask, setFrictionTargetTask] = useState<TimeBlockTask | null>(null);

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
  const [newTaskCustomColor, setNewTaskCustomColor] = useState<string>('#4A6B53');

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

  // Synchronize timeBlocks from global appState
  useEffect(() => {
    if (Array.isArray(appState.timeBlocks) && appState.timeBlocks.length > 0) {
      setState(prev => {
        // Compare if tasks differ by id/timestamp/updatedAt
        if (prev.tasks.length === appState.timeBlocks!.length &&
            prev.tasks.every((t, i) => t.id === appState.timeBlocks![i].id && t.completed === appState.timeBlocks![i].completed && t.scheduledTime === appState.timeBlocks![i].scheduledTime)) {
          return prev;
        }
        return {
          ...prev,
          tasks: sortTimeBlockTasksChronologically(appState.timeBlocks!)
        };
      });
    }
  }, [appState.timeBlocks]);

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
    showToast(`⏱️ Timeline synced to system clock (${timeStr}) — strictly chronological`);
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
  const [inlineCategoryIcon, setInlineCategoryIcon] = useState('🏷️');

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
  const [checkInNewCatIcon, setCheckInNewCatIcon] = useState('🏷️');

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
  const [newCatIcon, setNewCatIcon] = useState('✨');
  const [newCatColor, setNewCatColor] = useState('#87A96B');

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
    showToast(`Focus session logged: ${outcome === 'completed' ? 'Fully Completed! 🏆' : outcome}`);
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

  // Auto-save on state change to unified timeBlocks and sync to AppContext state
  useEffect(() => {
    updateTimeBlocks(state.tasks);
    setAppState(prev => syncTimeBlockingToAppState(state, prev));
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
            title: '🛡️ Active Recovery Buffer (Hydrate & Somatic Breath)',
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
      showToast(`⏱️ Completed "${task.title}" (+15 XP, +5 coins)!`);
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
    cancelHardAlarm(taskId);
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

    if (editTaskHardAlarm) {
      const triggerTime = computeAlarmTriggerTime(editingTask.date || selectedDate, editTaskStartTime);
      scheduleHardAlarm({
        blockId: editingTask.id,
        triggerTime,
        title: editTaskTitle.trim() || editingTask.title
      });
    } else if (editingTask.hardAlarmEnabled) {
      cancelHardAlarm(editingTask.id);
    }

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
      icon: inlineCategoryIcon || '🏷️'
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
      icon: checkInNewCatIcon || '🏷️'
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
      return nextState;
    });

    if (newTaskHardAlarm && isScheduled && newTaskSlot) {
      const triggerTime = computeAlarmTriggerTime(newTaskDate, newTaskSlot);
      scheduleHardAlarm({
        blockId: newTask.id,
        triggerTime,
        title: newTask.title
      });
    }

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
      return nextState;
    });

    awardXp(20, 'End-of-block accountability check-in recorded');
    awardCoins(2);
    showToast(`Check-in recorded for "${checkInModalTask.title}" (+20 XP, +2 🪙)`);
    setCheckInModalTask(null);
  };

  // Section 1.3: Toggle Hard Alarm on Block
  const handleToggleHardAlarm = async (taskOrId: TimeBlockTask | string) => {
    soundManager.playChime('click');
    const taskId = typeof taskOrId === 'string' ? taskOrId : taskOrId.id;
    const task = state.tasks.find(t => t.id === taskId);
    if (!task) return;
    const nextVal = !task.hardAlarmEnabled;

    if (nextVal) {
      const triggerTime = computeAlarmTriggerTime(task.date || selectedDate, task.scheduledTime || '09:00');
      await scheduleHardAlarm({
        blockId: task.id,
        triggerTime,
        title: task.title
      });
      showToast(`🚨 Hard Alarm scheduled for "${task.title}"`);
    } else {
      await cancelHardAlarm(task.id);
      showToast(`Chime only for "${task.title}"`);
    }

    setState(prev => ({
      ...prev,
      tasks: prev.tasks.map(t => t.id === taskId ? { ...t, hardAlarmEnabled: nextVal } : t)
    }));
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
    showToast(`✨ Whole-session note saved & synced to Journal for ${selectedDate}! (+20 XP, +2 🪙)`);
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
      colorClass: 'bg-emerald-500/10 text-emerald-400 border-emerald-500/20',
      icon: newCatIcon || '🏷️',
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
      'Daily Shutdown Complete 🌙',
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
      showToast(`⚡ Auto-fitted "${task.title}" at ${slot.startTime}!`);
    } else {
      soundManager.playChime('click');
      showToast('⚠️ No free gap large enough on this day.');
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
      } catch (err) {
        alert('Invalid JSON file format.');
      }
    };
    reader.readAsText(file);
  };

  const getCategoryTag = (catId: string) => {
    return (
      categoriesMap.get(catId) || {
        id: catId,
        name: catId,
        colorClass: 'bg-zinc-500/10 text-zinc-400 border-zinc-500/20',
        icon: '🏷️'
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

  // Rich botanical category styling
  const getCategoryCardStyle = (categoryId: string) => {
    switch (categoryId) {
      case 'deep-work':
      case 'goals':
      case 'urgent':
        return {
          cardBg: 'bg-[#FFF7F2] dark:bg-[#2A1E18]/80',
          borderColor: 'border-[#F8D2C2] dark:border-[#5A3626]',
          accentText: 'text-[#C05621] dark:text-[#F6AD55]',
          tagBg: 'bg-[#FEEAE1] text-[#C05621] border-[#F8D2C2]',
          borderLeft: 'border-l-4 border-l-[#C05621]'
        };
      case 'recovery':
      case 'fitness':
      case 'buffer':
        return {
          cardBg: 'bg-[#F4F7F5] dark:bg-[#1A2621]/80',
          borderColor: 'border-[#CCE2D5] dark:border-[#2D4A3C]',
          accentText: 'text-[#2F6A4F] dark:text-[#68D391]',
          tagBg: 'bg-[#E3EFE8] text-[#2F6A4F] border-[#CCE2D5]',
          borderLeft: 'border-l-4 border-l-[#2F6A4F]'
        };
      case 'personal':
      case 'routine':
      case 'wellness':
        return {
          cardBg: 'bg-[#FFF9EE] dark:bg-[#2B2314]/80',
          borderColor: 'border-[#FCE6B7] dark:border-[#5C4A21]',
          accentText: 'text-[#B7791F] dark:text-[#F6E05E]',
          tagBg: 'bg-[#FEF3D6] text-[#B7791F] border-[#FCE6B7]',
          borderLeft: 'border-l-4 border-l-[#B7791F]'
        };
      case 'creative':
      case 'social':
        return {
          cardBg: 'bg-[#FFF3F0] dark:bg-[#2C1C1E]/80',
          borderColor: 'border-[#F9CFC7] dark:border-[#5B3238]',
          accentText: 'text-[#D4503B] dark:text-[#FC8181]',
          tagBg: 'bg-[#FFE5E0] text-[#D4503B] border-[#F9CFC7]',
          borderLeft: 'border-l-4 border-l-[#D4503B]'
        };
      default:
        return {
          cardBg: 'bg-[#F6F5FB] dark:bg-[#211E2E]/80',
          borderColor: 'border-[#DDD8F3] dark:border-[#433B68]',
          accentText: 'text-[#5B50A0] dark:text-[#B794F4]',
          tagBg: 'bg-[#EAE7F9] text-[#5B50A0] border-[#DDD8F3]',
          borderLeft: 'border-l-4 border-l-[#5B50A0]'
        };
    }
  };

  const handleTestAlarm = () => {
    soundManager.playChime('click');
    const dummyReminder: AdvancedReminder = {
      id: `test_alarm_${Date.now()}`,
      linkedEntityId: `test_block_${Date.now()}`,
      title: '🚨 Test Urgent Time Block Alarm',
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
    showToast('Triggering loud full-screen takeover alarm!');
  };

  return (
    <div className="flex flex-col gap-4 w-full">
      {/* 1. View Controls & Date Stepper */}
      <div className="p-3.5 sm:p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] flex flex-col gap-3">
        {/* Tier 1: Main View Tabs & Primary Action CTAs */}
        <div className="flex flex-col md:flex-row items-stretch md:items-center justify-between gap-2.5">
          {/* Segmented View Switcher: Day Grid | Phone Stream | Phone Stack | Cards | Week | Month | Heatmap */}
          <div className="flex items-center gap-1 bg-[var(--surface-card-warm)] p-1 rounded-2xl border border-[var(--border-subtle)] overflow-x-auto scrollbar-none max-w-full">
            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('hourly');
                setDaySubView('grid');
              }}
              className={`px-3 py-1.5 min-h-[36px] rounded-xl text-xs font-bold transition-all whitespace-nowrap flex items-center gap-1.5 ${
                activeTab === 'hourly' && daySubView === 'grid'
                  ? 'bg-[var(--accent-amber)] text-white shadow-xs'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              <span>📅</span>
              <span>Grid</span>
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('hourly');
                setDaySubView('phone-stream');
              }}
              className={`px-3 py-1.5 min-h-[36px] rounded-xl text-xs font-bold transition-all whitespace-nowrap flex items-center gap-1.5 ${
                activeTab === 'hourly' && daySubView === 'phone-stream'
                  ? 'bg-[var(--accent-amber)] text-white shadow-xs'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              <span>📱</span>
              <span>Stream</span>
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('hourly');
                setDaySubView('phone-stack');
              }}
              className={`px-3 py-1.5 min-h-[36px] rounded-xl text-xs font-bold transition-all whitespace-nowrap flex items-center gap-1.5 ${
                activeTab === 'hourly' && daySubView === 'phone-stack'
                  ? 'bg-[var(--accent-amber)] text-white shadow-xs'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              <span>📑</span>
              <span>Stack</span>
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('hourly');
                setDaySubView('cards');
              }}
              className={`px-3 py-1.5 min-h-[36px] rounded-xl text-xs font-bold transition-all whitespace-nowrap flex items-center gap-1.5 ${
                activeTab === 'hourly' && daySubView === 'cards'
                  ? 'bg-[var(--accent-amber)] text-white shadow-xs'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              <span>📋</span>
              <span>Cards</span>
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('calendar');
                setCalendarSubView('week');
              }}
              className={`px-3 py-1.5 min-h-[36px] rounded-xl text-xs font-bold transition-all whitespace-nowrap flex items-center gap-1.5 ${
                activeTab === 'calendar' && calendarSubView === 'week'
                  ? 'bg-[var(--accent-amber)] text-white shadow-xs'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              <span>🗓️</span>
              <span>Week</span>
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('heatmap');
              }}
              className={`px-3 py-1.5 min-h-[36px] rounded-xl text-xs font-bold transition-all whitespace-nowrap flex items-center gap-1.5 ${
                activeTab === 'heatmap'
                  ? 'bg-[var(--accent-amber)] text-white shadow-xs'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              <span>📊</span>
              <span>Heatmap</span>
            </button>
          </div>

          {/* Action CTAs: Sync with System Toggle & Add Block */}
          <div className="flex items-center gap-2 shrink-0 self-end md:self-center">
            {/* Sync with System Toggle */}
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
              className={`px-3 py-1.5 min-h-[36px] rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all border shadow-xs ${
                isSyncWithSystem
                  ? 'bg-emerald-500/15 border-emerald-500/40 text-emerald-700 dark:text-emerald-300'
                  : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)]'
              }`}
              title="Force timeline refresh & sort strictly chronologically based on live system clock"
            >
              <span className={`w-2 h-2 rounded-full ${isSyncWithSystem ? 'bg-emerald-500 animate-pulse' : 'bg-gray-400'}`} />
              <span>Sync {isSyncWithSystem ? `(${systemClockTimeStr})` : 'Off'}</span>
            </button>

            <button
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
              className="px-3.5 py-1.5 min-h-[36px] rounded-xl bg-[var(--accent-amber)] hover:opacity-95 text-xs font-black text-white flex items-center gap-1.5 shadow-xs active:scale-95 transition-all"
            >
              <Plus className="w-4 h-4 stroke-[3]" />
              <span>+ Add Block</span>
            </button>
          </div>
        </div>

        {/* Tier 2: Date Stepper, Category Filter & Secondary Tools (Flexbox with Consistent Spacing) */}
        <div className="flex flex-wrap items-center justify-between gap-2.5 pt-2 border-t border-[var(--border-subtle)]">
          {/* Date Stepper Controls */}
          <div className="flex items-center gap-1.5 bg-[var(--surface-card-warm)] p-1 rounded-2xl border border-[var(--border-subtle)] shrink-0">
            <button
              onClick={() => handleNavigateDate('prev')}
              className="p-1.5 min-w-[32px] min-h-[32px] rounded-xl hover:bg-[var(--surface-card)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] transition-all active:scale-90 flex items-center justify-center"
              aria-label="Previous day"
            >
              <ChevronLeft className="w-4 h-4" />
            </button>

            <div className="flex items-center gap-1.5 px-2 text-xs font-mono font-bold text-[var(--text-primary)]">
              <CalendarIcon className="w-3.5 h-3.5 text-[var(--accent-amber)]" />
              <span>{isToday ? `Today, ${formattedDateTitle}` : formattedDateTitle}</span>
            </div>

            <button
              onClick={() => handleNavigateDate('next')}
              className="p-1.5 min-w-[32px] min-h-[32px] rounded-xl hover:bg-[var(--surface-card)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] transition-all active:scale-90 flex items-center justify-center"
              aria-label="Next day"
            >
              <ChevronRight className="w-4 h-4" />
            </button>

            {!isToday && (
              <button
                onClick={handleJumpToday}
                className="px-2 py-1 min-h-[32px] rounded-xl text-[11px] font-bold text-[var(--accent-amber)] hover:bg-[var(--surface-card)] transition-colors ml-0.5"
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
              className="py-1 px-2.5 min-h-[34px] rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)] outline-none"
            >
              <option value="all">🏷️ All Categories</option>
              {state.categories.map(c => (
                <option key={c.id} value={c.id}>
                  {c.icon} {c.name} {c.isCustom ? '★' : ''}
                </option>
              ))}
            </select>

            {/* Ideas Drawer Button */}
            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsIdeasDrawerOpen(!isIdeasDrawerOpen);
              }}
              className={`px-2.5 py-1.5 min-h-[34px] rounded-xl text-xs font-bold flex items-center gap-1 transition-all border ${
                isIdeasDrawerOpen
                  ? 'bg-[var(--accent-sage)] text-white border-[var(--accent-sage)] shadow-xs'
                  : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
              title="Pull ideas and tasks from videos, books, and journals"
            >
              <span>💡</span>
              <span className="hidden sm:inline">Ideas</span>
            </button>

            {/* Split Consecutive Period Button */}
            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsConsecutiveSplitOpen(true);
              }}
              className="px-2.5 py-1.5 min-h-[34px] rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center gap-1 transition-all"
              title="Split consecutive time period into individual blocks"
            >
              <Split className="w-3.5 h-3.5 text-[var(--accent-amber)]" />
              <span className="hidden sm:inline">Split</span>
            </button>

            {/* Log Unplanned Time Button */}
            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsUnplannedModalOpen(true);
              }}
              className="px-2.5 py-1.5 min-h-[34px] rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--accent-amber)] hover:text-[var(--text-primary)] flex items-center gap-1 transition-all"
              title="Log unplanned time retrospectively"
            >
              <Zap className="w-3.5 h-3.5" />
              <span className="hidden sm:inline">Unplanned</span>
            </button>

            {/* Daily Shutdown Button */}
            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsShutdownModalOpen(true);
              }}
              title="Daily Shutdown Reflection"
              className="px-2.5 py-1.5 min-h-[34px] rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center gap-1 transition-all"
            >
              <Moon className="w-3.5 h-3.5 text-[var(--accent-amber)]" />
              <span className="hidden sm:inline">Shutdown</span>
            </button>

            {/* Test Alarm Button */}
            <button
              onClick={handleTestAlarm}
              title="Test loud intrusive takeover alarm and sirens"
              className="p-2 min-w-[34px] min-h-[34px] rounded-xl bg-rose-500/10 hover:bg-rose-500/20 border border-rose-500/30 text-rose-600 dark:text-rose-400 flex items-center justify-center transition-all"
            >
              <Bell className="w-3.5 h-3.5" />
            </button>

            {/* Customize Hours / Settings Button */}
            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsScheduleSettingsOpen(prev => !prev);
              }}
              className="p-2 min-w-[34px] min-h-[34px] rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center transition-all"
              title="Configure Schedule Range & Interval"
              aria-label="Settings"
            >
              <Settings className="w-3.5 h-3.5 text-[var(--text-muted)]" />
            </button>
          </div>
        </div>

        {/* Ideas & Notes Ingestion Drawer (Pulling from Video Notes, Journal, Books, Roadmap) */}
        {isIdeasDrawerOpen && (
          <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-2.5 animate-slide-down">
            <div className="flex items-center justify-between pb-1.5 border-b border-[var(--border-subtle)]">
              <div className="flex items-center gap-2">
                <span className="text-base">💡</span>
                <span className="text-xs font-black text-[var(--text-primary)]">
                  Ingest Ideas & Notes into Time Blocks
                </span>
                <span className="text-[10px] text-[var(--text-muted)]">
                  (Journal • Videos • Books • Roadmap)
                </span>
              </div>
              <button
                onClick={() => setIsIdeasDrawerOpen(false)}
                className="text-xs text-[var(--text-muted)] hover:text-[var(--text-primary)] p-1"
              >
                ✕
              </button>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-2.5 max-h-56 overflow-y-auto pr-1">
              {/* Journal Reflections */}
              {(appState.jr || []).slice(0, 4).map(j => (
                <div key={j.id} className="p-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex flex-col justify-between gap-1.5 shadow-xs">
                  <div>
                    <span className="text-[9px] px-1.5 py-0.5 rounded bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 font-bold">
                      📓 Journal
                    </span>
                    <p className="text-xs font-bold text-[var(--text-primary)] mt-1 line-clamp-2">
                      {j.t || 'Reflection note'}
                    </p>
                  </div>
                  <button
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
                    className="py-1 px-2 rounded-lg bg-[var(--accent-sage)] text-white text-[10px] font-bold flex items-center justify-center gap-1 active:scale-95 transition-all self-end"
                  >
                    <span>+ Block This</span>
                  </button>
                </div>
              ))}

              {/* Video Lessons / Masterclasses */}
              {(appState.videoResources || []).slice(0, 3).map(v => (
                <div key={v.id} className="p-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex flex-col justify-between gap-1.5 shadow-xs">
                  <div>
                    <span className="text-[9px] px-1.5 py-0.5 rounded bg-blue-500/10 text-blue-600 dark:text-blue-400 font-bold">
                      🎬 Video Masterclass
                    </span>
                    <p className="text-xs font-bold text-[var(--text-primary)] mt-1 line-clamp-2">
                      {v.title}
                    </p>
                  </div>
                  <button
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
                    className="py-1 px-2 rounded-lg bg-[var(--accent-amber)] text-white text-[10px] font-bold flex items-center justify-center gap-1 active:scale-95 transition-all self-end"
                  >
                    <span>+ Block This</span>
                  </button>
                </div>
              ))}

              {/* Book Reading Notes */}
              {(appState.bookResources || []).slice(0, 3).map(b => (
                <div key={b.id} className="p-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex flex-col justify-between gap-1.5 shadow-xs">
                  <div>
                    <span className="text-[9px] px-1.5 py-0.5 rounded bg-purple-500/10 text-purple-600 dark:text-purple-400 font-bold">
                      📚 Book Study
                    </span>
                    <p className="text-xs font-bold text-[var(--text-primary)] mt-1 line-clamp-2">
                      {b.title} by {b.author}
                    </p>
                  </div>
                  <button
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
                    className="py-1 px-2 rounded-lg bg-purple-600 text-white text-[10px] font-bold flex items-center justify-center gap-1 active:scale-95 transition-all self-end"
                  >
                    <span>+ Block This</span>
                  </button>
                </div>
              ))}

              {/* Roadmap Milestones */}
              {(appState.roadmapSteps || []).slice(0, 3).map(s => (
                <div key={s.id} className="p-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex flex-col justify-between gap-1.5 shadow-xs">
                  <div>
                    <span className="text-[9px] px-1.5 py-0.5 rounded bg-amber-500/10 text-amber-600 dark:text-amber-400 font-bold">
                      🗺️ Roadmap Milestone
                    </span>
                    <p className="text-xs font-bold text-[var(--text-primary)] mt-1 line-clamp-2">
                      {s.title}
                    </p>
                  </div>
                  <button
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
                    className="py-1 px-2 rounded-lg bg-[var(--accent-amber)] text-white text-[10px] font-bold flex items-center justify-center gap-1 active:scale-95 transition-all self-end"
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
          <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-wrap items-center justify-between gap-3 text-xs animate-slide-down">
            <div className="flex items-center gap-2">
              <span className="font-bold text-[var(--accent-amber)]">Timeline Range:</span>
              <span className="text-[var(--text-muted)]">Start:</span>
              <select
                value={currentSettings.startHour}
                onChange={e =>
                  handleSaveScheduleSettings(
                    parseInt(e.target.value, 10),
                    currentSettings.endHour,
                    currentSettings.slotInterval
                  )
                }
                className="py-1 px-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] font-bold min-h-[36px]"
              >
                {[4, 5, 6, 7, 8, 9].map(h => (
                  <option key={h} value={h}>
                    {h}:00 AM
                  </option>
                ))}
              </select>

              <span className="text-[var(--text-muted)]">End:</span>
              <select
                value={currentSettings.endHour}
                onChange={e =>
                  handleSaveScheduleSettings(
                    currentSettings.startHour,
                    parseInt(e.target.value, 10),
                    currentSettings.slotInterval
                  )
                }
                className="py-1 px-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] font-bold min-h-[36px]"
              >
                {[20, 21, 22, 23].map(h => (
                  <option key={h} value={h}>
                    {h % 12 === 0 ? 12 : h % 12}:00 PM
                  </option>
                ))}
              </select>
            </div>

            <div className="flex items-center gap-2">
              <span className="text-[var(--text-muted)]">Slot Interval:</span>
              <div className="flex items-center bg-[var(--surface-card)] p-1 rounded-xl border border-[var(--border-subtle)]">
                <button
                  onClick={() =>
                    handleSaveScheduleSettings(
                      currentSettings.startHour,
                      currentSettings.endHour,
                      60
                    )
                  }
                  className={`px-2.5 py-1 rounded-lg text-[11px] font-bold ${
                    currentSettings.slotInterval === 60 ? 'bg-[var(--accent-sage)] text-white' : 'text-[var(--text-muted)]'
                  }`}
                >
                  60 min
                </button>
                <button
                  onClick={() =>
                    handleSaveScheduleSettings(
                      currentSettings.startHour,
                      currentSettings.endHour,
                      30
                    )
                  }
                  className={`px-2.5 py-1 rounded-lg text-[11px] font-bold ${
                    currentSettings.slotInterval === 30 ? 'bg-[var(--accent-sage)] text-white' : 'text-[var(--text-muted)]'
                  }`}
                >
                  30 min
                </button>
              </div>
            </div>
          </div>
        )}

        {/* 2. Unified Planned vs Actual Summary Strip with Unplanned Logging (Per Spec Priority 1) */}
        <div className="p-3 sm:p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-wrap items-center justify-between gap-3">
          {/* Left: Planned vs Actual Metric Lockup */}
          <div className="flex items-center gap-3">
            <div className="w-8 h-8 rounded-xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] flex items-center justify-center shrink-0">
              <Clock className="w-4 h-4" />
            </div>
            <div>
              <div className="text-xs font-mono font-bold text-[var(--text-primary)] flex items-center gap-2 flex-wrap">
                <span>Planned: <strong className="text-[var(--accent-amber)]">{metrics.estimatedHours}h</strong></span>
                <span>•</span>
                <span>Actual: <strong className="text-[var(--accent-sage)]">{metrics.completedHours}h</strong></span>
                {totalUnplannedMinutes > 0 && (
                  <>
                    <span>•</span>
                    <span className="text-purple-600 dark:text-purple-400">
                      Unplanned: <strong>{totalUnplannedHours}h</strong> ({totalUnplannedMinutes}m)
                    </span>
                  </>
                )}
              </div>
              <p className="text-[10px] text-[var(--text-muted)]">
                {metrics.completedTasks} of {metrics.totalTasks} blocks completed ({metrics.unscheduledTasks} in backlog pool)
                {currentDayUnplannedLogs.length > 0 && ` • ${currentDayUnplannedLogs.length} unplanned logs recorded`}
              </p>
            </div>
          </div>

          {/* Right: Focus Alignment & Auto-Buffer Pill */}
          <div className="flex items-center gap-2">
            <div className="flex items-center gap-1.5 px-2.5 py-1 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold">
              <span className="text-[var(--text-muted)] text-[10px]">Focus:</span>
              <span className="text-[var(--accent-amber)] font-mono font-black">{metrics.focusScore}%</span>
            </div>

            <button
              onClick={() =>
                setState(prev => ({ ...prev, autoBufferEnabled: !prev.autoBufferEnabled }))
              }
              title="Toggle Auto-Buffer 15-minute transition guards"
              className={`flex items-center gap-1.5 px-2.5 py-1 rounded-xl border text-[11px] font-bold transition-all ${
                state.autoBufferEnabled
                  ? 'bg-[var(--accent-sage-light)] border-[var(--accent-sage)]/30 text-[var(--accent-sage)]'
                  : 'bg-[var(--surface-card)] border-[var(--border-subtle)] text-[var(--text-muted)]'
              }`}
            >
              <span>🛡️ Buffer</span>
              <span className="font-mono text-[9px] uppercase">{state.autoBufferEnabled ? 'On' : 'Off'}</span>
            </button>
          </div>
        </div>

        {/* 3. Mandatory Pending Check-Ins Banner (Per Spec Priority 1: Accountability Queue) */}
        {pendingCheckInTasks.length > 0 && (
          <div className="p-3.5 rounded-2xl bg-amber-500/10 border-2 border-amber-500/30 flex flex-col sm:flex-row sm:items-center justify-between gap-3 animate-pulse-gentle">
            <div className="flex items-start gap-2.5">
              <span className="text-xl shrink-0 mt-0.5">🔔</span>
              <div>
                <h4 className="text-xs font-black text-amber-700 dark:text-amber-400 uppercase tracking-wider">
                  Mandatory Check-In Needed ({pendingCheckInTasks.length} Block{pendingCheckInTasks.length > 1 ? 's' : ''})
                </h4>
                <p className="text-[11px] text-[var(--text-secondary)]">
                  {pendingCheckInTasks.length === 1
                    ? `"${pendingCheckInTasks[0].title}" ended at ${pendingCheckInTasks[0].plannedEndTime || 'scheduled time'}. Log your outcome to complete your daily record.`
                    : `${pendingCheckInTasks.length} blocks have concluded without an accountability log. Record outcomes now.`}
                </p>
              </div>
            </div>
            <div className="flex items-center gap-2 self-end sm:self-auto shrink-0">
              <button
                onClick={() => openBlockCheckInModal(pendingCheckInTasks[0])}
                className="px-3.5 py-1.5 rounded-xl bg-amber-600 hover:bg-amber-700 text-white font-bold text-xs flex items-center gap-1.5 shadow-sm active:scale-95 transition-all"
              >
                <span>Check In: "{pendingCheckInTasks[0].title.slice(0, 16)}"</span>
                <span>→</span>
              </button>
            </div>
          </div>
        )}
      </div>

      {/* 2. TAB 1: GOOGLE CALENDAR TIMEBLOCKING GRID OR HOURLY CARDS OR PHONE VIEWS */}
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
          <div className="flex items-center justify-between px-2 py-1">
            <div className="flex items-center gap-2">
              <span className="text-sm">📱</span>
              <span className="text-xs font-black uppercase tracking-wider text-[var(--text-primary)]">
                Phone Stream Timeline
              </span>
              <span className="text-[10px] px-2 py-0.5 rounded-full bg-[var(--accent-amber)]/10 text-[var(--accent-amber)] font-bold">
                {timelineTasks.length} Blocks
              </span>
            </div>
            <button
              onClick={() => {
                soundManager.playChime('click');
                setNewTaskSlot(systemClockTimeStr);
                setNewTaskEndTime(calculateEndTime(systemClockTimeStr, newTaskDuration));
                setNewTaskDate(selectedDate);
                setIsNewTaskModalOpen(true);
              }}
              className="px-3 py-1.5 rounded-xl bg-[var(--accent-amber)] text-white text-xs font-bold flex items-center gap-1 active:scale-95 transition-all shadow-xs"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>+ Add at {systemClockTimeStr}</span>
            </button>
          </div>

          {timelineTasks.length === 0 ? (
            <div className="p-8 text-center rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] flex flex-col items-center gap-3">
              <div className="w-12 h-12 rounded-2xl bg-[var(--surface-card-warm)] flex items-center justify-center text-2xl">
                ☕
              </div>
              <div>
                <p className="text-sm font-bold text-[var(--text-primary)]">No Blocks Scheduled for Today</p>
                <p className="text-xs text-[var(--text-muted)] mt-1">Tap below or pull ideas from your notes to build your day.</p>
              </div>
              <button
                onClick={() => {
                  soundManager.playChime('click');
                  setNewTaskSlot(systemClockTimeStr);
                  setNewTaskEndTime(calculateEndTime(systemClockTimeStr, 30));
                  setNewTaskDate(selectedDate);
                  setIsNewTaskModalOpen(true);
                }}
                className="px-4 py-2 rounded-xl bg-[var(--accent-sage)] text-white text-xs font-bold active:scale-95 transition-all"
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
                      <div className="flex items-center gap-2 px-1 py-1 text-rose-500 font-mono text-[10px] font-bold">
                        <span className="w-2 h-2 rounded-full bg-rose-500 animate-ping" />
                        <span>NOW ({systemClockTimeStr})</span>
                        <div className="flex-1 h-px bg-rose-500/30" />
                      </div>
                    )}
                    {isToday && isSyncWithSystem && index > 0 && currentMinutes >= parseTimeMinutes(timelineTasks[index - 1].plannedEndTime || '00:00') && currentMinutes < taskStartMins && (
                      <div className="flex items-center gap-2 px-1 py-1 text-rose-500 font-mono text-[10px] font-bold">
                        <span className="w-2 h-2 rounded-full bg-rose-500 animate-ping" />
                        <span>NOW ({systemClockTimeStr})</span>
                        <div className="flex-1 h-px bg-rose-500/30" />
                      </div>
                    )}

                    {/* Stream Card */}
                    <div
                      className={`p-3.5 rounded-2xl border transition-all flex flex-col gap-2.5 shadow-xs ${
                        isCurrentLive
                          ? 'ring-2 ring-[var(--accent-amber)] bg-[var(--surface-card)] border-[var(--accent-amber)]'
                          : task.completed
                          ? 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] opacity-75'
                          : `${cardStyle.cardBg} ${cardStyle.borderColor} border-l-4 ${cardStyle.borderLeft}`
                      }`}
                    >
                      {/* Top Row: Time Badge + Checkbox + Title + Focus CTA */}
                      <div className="flex items-start justify-between gap-3">
                        <div className="flex items-start gap-2.5 min-w-0 flex-1">
                          <button
                            onClick={() => handleToggleTaskCompletion(task)}
                            className={`w-7 h-7 rounded-xl shrink-0 mt-0.5 flex items-center justify-center transition-all active:scale-90 ${
                              task.completed
                                ? 'bg-[var(--accent-sage)] text-white'
                                : 'border-2 border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-transparent hover:text-[var(--text-muted)]'
                            }`}
                            aria-label={task.completed ? 'Mark incomplete' : 'Mark completed'}
                          >
                            <Check className="w-4 h-4 stroke-[3]" />
                          </button>

                          <div className="min-w-0 flex-1">
                            <div className="flex items-center gap-1.5 flex-wrap">
                              <span className="text-[11px] font-mono font-black px-2 py-0.5 rounded-md bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--accent-amber)]">
                                {startTime} - {endTime}
                              </span>
                              <span className="text-[10px] font-mono text-[var(--text-muted)]">
                                {duration}m
                              </span>
                              {isCurrentLive && (
                                <span className="text-[9px] px-1.5 py-0.5 rounded bg-amber-500 text-white font-black animate-pulse">
                                  ACTIVE NOW
                                </span>
                              )}
                              {task.tags && task.tags.length > 0 && task.tags.map(tg => (
                                <span key={tg} className="text-[9px] px-1.5 py-0.5 rounded bg-purple-500/10 text-purple-600 dark:text-purple-400 font-bold">
                                  #{tg}
                                </span>
                              ))}
                            </div>

                            <p
                              onClick={() => openTaskInspector(task)}
                              className={`text-sm font-bold mt-1 text-[var(--text-primary)] cursor-pointer hover:underline line-clamp-2 ${
                                task.completed ? 'line-through text-[var(--text-muted)]' : ''
                              }`}
                            >
                              {task.title}
                            </p>
                          </div>
                        </div>

                        {/* Focus Action Button */}
                        <div className="flex items-center gap-1 shrink-0">
                          <button
                            onClick={() => handleStartFocus(task)}
                            title="Start Focus Session"
                            className="p-2 min-h-[34px] min-w-[34px] rounded-xl bg-[var(--accent-amber)] hover:opacity-90 text-white flex items-center justify-center shadow-xs active:scale-95 transition-all"
                          >
                            <Play className="w-3.5 h-3.5 fill-white stroke-none" />
                          </button>
                          <button
                            onClick={() => openEditCustomTimeModal(task)}
                            title="Edit block time"
                            className="p-2 min-h-[34px] min-w-[34px] rounded-xl bg-[var(--surface-card-warm)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] border border-[var(--border-subtle)] flex items-center justify-center transition-all"
                          >
                            ✎
                          </button>
                        </div>
                      </div>

                      {/* Bottom Row: Category Tag Pill + Check-in if needed */}
                      <div className="flex items-center justify-between text-[11px] pt-1.5 border-t border-[var(--border-subtle)]/60">
                        <span className="flex items-center gap-1 text-[var(--text-secondary)] font-medium">
                          <span>{tag.icon}</span>
                          <span>{tag.name}</span>
                          {tag.isCustom && <span className="text-amber-500 text-[10px]">★</span>}
                        </span>

                        <div className="flex items-center gap-1.5">
                          {task.checkInStatus === 'completed' && (
                            <span className="text-[10px] text-emerald-600 dark:text-emerald-400 font-bold">
                              ✓ Checked in
                            </span>
                          )}
                          {(!task.checkInStatus || task.checkInStatus === 'pending') && isPast && (
                            <button
                              onClick={() => openBlockCheckInModal(task)}
                              className="px-2 py-0.5 rounded-lg bg-amber-500/10 text-amber-600 dark:text-amber-400 font-bold text-[10px] hover:bg-amber-500/20 transition-all"
                            >
                              Check In 📝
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
            { id: 'morning', label: 'Morning', icon: '🌅', range: '05:00 - 11:59', minH: 5, maxH: 11, defaultSlot: '08:00' },
            { id: 'afternoon', label: 'Afternoon', icon: '☀️', range: '12:00 - 16:59', minH: 12, maxH: 16, defaultSlot: '13:00' },
            { id: 'evening', label: 'Evening', icon: '🌇', range: '17:00 - 20:59', minH: 17, maxH: 20, defaultSlot: '18:00' },
            { id: 'night', label: 'Night & Wind Down', icon: '🌙', range: '21:00 - 04:59', minH: 21, maxH: 4, defaultSlot: '21:30' }
          ].map(bucket => {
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
                className="p-3.5 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs flex flex-col gap-3"
              >
                {/* Bucket Header */}
                <div className="flex items-center justify-between pb-2 border-b border-[var(--border-subtle)]">
                  <div className="flex items-center gap-2">
                    <span className="text-xl">{bucket.icon}</span>
                    <div>
                      <h4 className="text-xs font-black text-[var(--text-primary)] uppercase tracking-wider flex items-center gap-1.5">
                        <span>{bucket.label}</span>
                        <span className="text-[10px] font-normal text-[var(--text-muted)] font-mono">({bucket.range})</span>
                      </h4>
                      <p className="text-[10px] text-[var(--text-secondary)] font-mono">
                        {bucketTasks.length} block{bucketTasks.length === 1 ? '' : 's'} • {totalHours}h
                      </p>
                    </div>
                  </div>

                  <button
                    onClick={() => {
                      soundManager.playChime('click');
                      setNewTaskSlot(bucket.defaultSlot);
                      setNewTaskEndTime(calculateEndTime(bucket.defaultSlot, newTaskDuration));
                      setNewTaskDate(selectedDate);
                      setIsNewTaskModalOpen(true);
                    }}
                    className="px-2.5 py-1 rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] border border-[var(--border-subtle)] text-[var(--accent-amber)] text-xs font-bold flex items-center gap-1 transition-all active:scale-95"
                  >
                    <Plus className="w-3 h-3" />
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
                          className={`p-3 rounded-2xl border transition-all flex items-center justify-between gap-2.5 ${
                            task.completed
                              ? 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] opacity-75'
                              : `${cardStyle.cardBg} ${cardStyle.borderColor} border-l-4 ${cardStyle.borderLeft}`
                          }`}
                        >
                          <div className="flex items-center gap-2.5 min-w-0 flex-1">
                            <button
                              onClick={() => handleToggleTaskCompletion(task)}
                              className={`w-6 h-6 rounded-lg shrink-0 flex items-center justify-center transition-all ${
                                task.completed
                                  ? 'bg-[var(--accent-sage)] text-white'
                                  : 'border border-[var(--border-subtle)] text-transparent'
                              }`}
                            >
                              <Check className="w-3.5 h-3.5 stroke-[3]" />
                            </button>

                            <div className="min-w-0 flex-1">
                              <div className="flex items-center gap-1.5">
                                <span className="text-[10px] font-mono font-black text-[var(--accent-amber)]">
                                  {startTime}
                                </span>
                                <span className="text-[10px] text-[var(--text-muted)] font-mono">
                                  ({duration}m)
                                </span>
                                <span className="text-[10px] text-[var(--text-secondary)]">
                                  {tag.icon} {tag.name}
                                </span>
                              </div>
                              <p
                                onClick={() => openTaskInspector(task)}
                                className={`text-xs font-bold text-[var(--text-primary)] truncate cursor-pointer hover:underline ${
                                  task.completed ? 'line-through text-[var(--text-muted)]' : ''
                                }`}
                              >
                                {task.title}
                              </p>
                            </div>
                          </div>

                          <div className="flex items-center gap-1 shrink-0">
                            <button
                              onClick={() => handleStartFocus(task)}
                              className="p-1.5 rounded-lg bg-[var(--accent-amber)] text-white active:scale-95 transition-all"
                              title="Start Focus"
                            >
                              <Play className="w-3 h-3 fill-white stroke-none" />
                            </button>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                ) : (
                  <div className="py-3 text-center text-[11px] text-[var(--text-muted)] italic">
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
            <div className="flex items-center justify-between px-1">
              <div className="flex items-center gap-2">
                <span className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider">
                  Hourly Schedule ({timelineTasks.length} Scheduled)
                </span>
                <span className="text-[10px] px-2.5 py-0.5 rounded-full bg-[var(--accent-sage-light)] text-[var(--accent-sage)] font-bold">
                  Visual Duration Bars
                </span>
              </div>

              <button
                onClick={() => setIsTaskDrawerOpen(prev => !prev)}
                className="lg:hidden text-[11px] font-bold text-[var(--accent-sage)] flex items-center gap-1 min-h-[36px]"
              >
                <Layers className="w-3.5 h-3.5" />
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
                    className={`p-3.5 rounded-2xl border transition-all ${
                      isCurrent
                        ? 'bg-[var(--accent-sage-light)]/40 border-[var(--accent-sage)] ring-1 ring-[var(--accent-sage)]/30'
                        : tasksInSlot.length > 0
                        ? 'bg-[var(--surface-card)] border-[var(--border-subtle)] shadow-xs'
                        : 'bg-[var(--surface-card-warm)]/70 border-[var(--border-subtle)]/60 hover:border-[var(--accent-sage)]/40'
                    }`}
                  >
                    {/* Slot Header */}
                    <div className="flex items-center justify-between mb-2.5">
                      <div className="flex items-center gap-2">
                        <span className="text-xs font-mono font-black text-[var(--text-primary)]">
                          {formatTimeSlotLabel(slot)}
                        </span>
                        {isCurrent && (
                          <span className="text-[9px] px-2 py-0.5 rounded-md bg-[var(--accent-sage)] text-white font-black uppercase tracking-wider animate-pulse flex items-center gap-1">
                            <span className="w-1.5 h-1.5 rounded-full bg-white" />
                            <span>Active Slot</span>
                          </span>
                        )}
                      </div>

                      <div className="flex items-center gap-1.5">
                        <span className="text-[10px] text-[var(--text-muted)] font-medium">
                          {tasksInSlot.length} task{tasksInSlot.length === 1 ? '' : 's'}
                        </span>
                        <button
                          onClick={() => {
                            soundManager.playChime('click');
                            setNewTaskSlot(slot);
                            setNewTaskDate(selectedDate);
                            setIsNewTaskModalOpen(true);
                          }}
                          className="w-8 h-8 rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center transition-all border border-[var(--border-subtle)]"
                          title="Add task in this slot"
                          aria-label={`Add task in slot ${slot}`}
                        >
                          <Plus className="w-3.5 h-3.5 stroke-[2.5]" />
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
                              className={`p-3.5 rounded-2xl border flex flex-col gap-2.5 transition-all cursor-grab active:cursor-grabbing shadow-xs ${
                                task.completed
                                  ? 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] border-l-4 border-l-[var(--accent-sage)] opacity-80'
                                  : `${cardStyle.cardBg} ${cardStyle.borderColor} ${cardStyle.borderLeft}`
                              }`}
                            >
                              {/* Top Row: Complete Checkbox, Tag, Title, Primary Focus CTA */}
                              <div className="flex items-start justify-between gap-2.5">
                                <div className="flex items-start gap-2.5 min-w-0 flex-1">
                                  <button
                                    onClick={() => handleToggleTaskCompletion(task)}
                                    className={`w-8 h-8 rounded-xl shrink-0 mt-0.5 flex items-center justify-center transition-all active:scale-90 ${
                                      task.completed
                                        ? 'bg-[var(--accent-sage)] text-white shadow-xs'
                                        : 'bg-[var(--surface-card)] border border-[var(--border-subtle)] text-transparent hover:border-[var(--accent-amber)]'
                                    }`}
                                    aria-label={task.completed ? 'Mark incomplete' : 'Mark complete'}
                                  >
                                    <Check className={`w-4 h-4 stroke-[3] ${task.completed ? 'text-white' : 'opacity-0'}`} />
                                  </button>

                                  <div className="min-w-0 flex-1">
                                    <div className="flex items-center gap-1.5 flex-wrap">
                                      <span
                                        className={`text-[9px] px-2 py-0.5 rounded-md font-bold flex items-center gap-1 shadow-2xs ${cardStyle.tagBg}`}
                                      >
                                        <span>{tag.icon}</span>
                                        <span>{tag.name}</span>
                                      </span>

                                      {task.parentRangeId && task.seriesTotalBlocks && (
                                        <span className="text-[9px] px-1.5 py-0.5 rounded font-mono font-bold bg-amber-500/15 text-amber-700 dark:text-amber-300 border border-amber-500/25">
                                          Block {task.orderInSeries || 1}/{task.seriesTotalBlocks}
                                        </span>
                                      )}

                                      <span className="text-[10px] font-mono font-bold text-[var(--text-secondary)]">
                                        {startTime} – {endTime} ({duration}m)
                                      </span>
                                    </div>

                                    <div
                                      className={`text-sm font-bold mt-1 tracking-tight leading-snug break-words ${
                                        task.completed
                                          ? 'line-through text-[var(--text-muted)]'
                                          : 'text-[var(--text-primary)]'
                                      }`}
                                    >
                                      {task.title}
                                    </div>
                                  </div>
                                </div>

                                {/* Primary Action: Focus Sprint */}
                                <button
                                  onClick={() => handleStartFocus(task)}
                                  className="px-3 py-1.5 rounded-xl bg-[var(--accent-amber-light)] hover:opacity-90 text-[var(--accent-amber)] text-xs font-bold flex items-center gap-1.5 border border-[var(--accent-amber)]/25 transition-all min-h-[32px] shadow-2xs active:scale-95 shrink-0"
                                  title="Start Focus Sprint"
                                >
                                  <span>🎯</span>
                                  <span>Focus</span>
                                </button>
                              </div>

                              {/* Secondary Row: Planned vs Actual Badges & Secondary Utilities */}
                              <div className="flex items-center justify-between gap-2 pt-1 border-t border-[var(--border-subtle)]/60 flex-wrap">
                                {/* Left: Planned vs Actual Badges & Check-in / Alarm Controls */}
                                <div className="flex items-center gap-1.5 flex-wrap text-[10px]">
                                  {(() => {
                                    const pva = computeTaskPlannedVsActual(task);
                                    const hasActualData = task.completed || pva.actualMinutes > 0 || task.outcome;
                                    if (!hasActualData) {
                                      return (
                                        <span className="text-[10px] text-[var(--text-muted)] italic font-mono">
                                          Planned: {duration}m
                                        </span>
                                      );
                                    }
                                    return (
                                      <>
                                        <span className="px-1.5 py-0.5 rounded-md bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-muted)] font-mono">
                                          Plan: <strong className="text-[var(--text-primary)]">{pva.plannedMinutes}m</strong>
                                        </span>
                                        <span className="px-1.5 py-0.5 rounded-md bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-muted)] font-mono">
                                          Act: <strong className="text-[var(--accent-sage)]">{pva.actualMinutes}m</strong>
                                        </span>
                                        <span className={`px-1.5 py-0.5 rounded-md font-mono font-bold border ${
                                          pva.differenceMinutes < 0
                                            ? 'bg-[var(--accent-sage-light)] text-[var(--accent-sage)] border-[var(--accent-sage)]/30'
                                            : pva.differenceMinutes > 0
                                            ? 'bg-[var(--accent-amber-light)] text-[var(--accent-amber)] border-[var(--accent-amber)]/30'
                                            : 'bg-[var(--surface-card)] text-[var(--text-secondary)] border-[var(--border-subtle)]'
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
                                    className={`px-2 py-0.5 rounded-lg text-[10px] font-bold flex items-center gap-1 border transition-all ${
                                      task.checkInStatus === 'completed'
                                        ? 'bg-[var(--accent-sage-light)] text-[var(--accent-sage)] border-[var(--accent-sage)]/30'
                                        : 'bg-amber-500/10 hover:bg-amber-500/20 text-amber-700 dark:text-amber-400 border-amber-500/30'
                                    }`}
                                    title="Open Accountability Check-In"
                                  >
                                    <span>{task.checkInStatus === 'completed' ? '✓ Checked In' : '📝 Check-In'}</span>
                                  </button>

                                  {/* Hard Alarm Toggle Button */}
                                  <button
                                    type="button"
                                    onClick={(e) => {
                                      e.stopPropagation();
                                      handleToggleHardAlarm(task.id);
                                    }}
                                    className={`px-1.5 py-0.5 rounded-lg text-[10px] font-bold flex items-center gap-1 border transition-all ${
                                      task.hardAlarmEnabled
                                        ? 'bg-red-500/15 text-red-600 dark:text-red-400 border-red-500/30'
                                        : 'bg-[var(--surface-card)] text-[var(--text-muted)] border-[var(--border-subtle)]'
                                    }`}
                                    title={task.hardAlarmEnabled ? 'Hard Alarm Active (Intrusive alert on end)' : 'Soft Chime Active (Click to enable Hard Alarm)'}
                                  >
                                    <span>{task.hardAlarmEnabled ? '🚨 Alarm' : '🔔 Chime'}</span>
                                  </button>
                                </div>

                                {/* Right: Utility actions (Compare, Edit time, Pool, Trash) */}
                                <div className="flex items-center gap-1 shrink-0 ml-auto">
                                  <button
                                    onClick={() => openTaskInspector(task)}
                                    className="p-1 rounded-lg bg-[var(--surface-card)] hover:bg-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] border border-[var(--border-subtle)] transition-all min-w-[28px] min-h-[28px] flex items-center justify-center"
                                    title="Compare Planned vs Actual"
                                    aria-label="Compare Planned vs Actual"
                                  >
                                    <SlidersHorizontal className="w-3.5 h-3.5" />
                                  </button>

                                  <button
                                    onClick={() => openEditCustomTimeModal(task)}
                                    className="p-1 rounded-lg bg-[var(--surface-card)] hover:bg-[var(--border-subtle)] text-[var(--accent-amber)] border border-[var(--border-subtle)] transition-all min-w-[28px] min-h-[28px] flex items-center justify-center"
                                    title="Customize Exact Time & Duration"
                                    aria-label="Customize time"
                                  >
                                    <Edit3 className="w-3.5 h-3.5" />
                                  </button>

                                  <button
                                    onClick={() => handleSendToPool(task.id)}
                                    className="p-1 rounded-lg bg-[var(--surface-card)] hover:bg-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] border border-[var(--border-subtle)] transition-all min-w-[28px] min-h-[28px] flex items-center justify-center"
                                    title="Move back to Unscheduled Task Pool"
                                    aria-label="Send to pool"
                                  >
                                    <RotateCcw className="w-3.5 h-3.5" />
                                  </button>

                                  <button
                                    onClick={() => handleDeleteTask(task.id)}
                                    className="p-1 rounded-lg bg-[var(--surface-card)] hover:bg-red-50 text-[var(--text-muted)] hover:text-red-500 border border-[var(--border-subtle)] transition-all min-w-[28px] min-h-[28px] flex items-center justify-center"
                                    title="Delete task"
                                    aria-label="Delete task"
                                  >
                                    <Trash2 className="w-3.5 h-3.5" />
                                  </button>
                                </div>
                              </div>

                              {/* === ACTUAL VISUAL TIME-BLOCK BAR === */}
                              <div className="pt-2 border-t border-[var(--border-subtle)] flex flex-col gap-1.5">
                                <div className="flex items-center justify-between text-[10px] font-mono">
                                  <div className="flex items-center gap-1.5">
                                    <span className="text-[var(--text-muted)]">Visual Block:</span>
                                    <span className="text-[var(--text-primary)] font-bold">
                                      {duration}m ({Math.round((duration / 60) * 100)}% of slot)
                                    </span>
                                  </div>
                                  {isCurrent && (
                                    <span className="text-[var(--accent-amber)] font-bold animate-pulse flex items-center gap-1">
                                      <span className="w-1.5 h-1.5 rounded-full bg-[var(--accent-amber)]" />
                                      <span>{nowMinutesInSlot}m elapsed</span>
                                    </span>
                                  )}
                                </div>

                                {/* Proportional Timeline Track (with 15m, 30m, 45m guides) */}
                                <div className="relative w-full h-3 rounded-lg bg-[var(--surface-card)] border border-[var(--border-subtle)] overflow-hidden flex items-center">
                                  {/* Grid markers */}
                                  <div className="absolute inset-0 flex justify-between pointer-events-none px-1">
                                    <span className="w-px h-full bg-[var(--border-subtle)]" style={{ left: '25%' }} />
                                    <span className="w-px h-full bg-[var(--border-subtle)]" style={{ left: '50%' }} />
                                    <span className="w-px h-full bg-[var(--border-subtle)]" style={{ left: '75%' }} />
                                  </div>

                                  {/* Colored block fill */}
                                  <div
                                    className={`h-full rounded-md transition-all duration-300 ${
                                      task.completed ? 'bg-[var(--accent-sage)]' : 'bg-gradient-to-r from-[var(--accent-amber)] to-[var(--accent-coral)]'
                                    }`}
                                    style={{
                                      width: `${Math.min(100, Math.max(10, (duration / 60) * 100))}%`
                                    }}
                                  />

                                  {/* Live current minute cursor indicator if this is active slot */}
                                  {isCurrent && (
                                    <div
                                      className="absolute top-0 bottom-0 w-1.5 bg-[var(--accent-amber)] rounded-full shadow-xs animate-pulse z-10"
                                      style={{ left: `${Math.min(99, Math.max(1, (nowMinutesInSlot / 60) * 100))}%` }}
                                    />
                                  )}
                                </div>

                                {/* Preset Duration Chips for 1-Tap Adjustment */}
                                <div className="flex items-center justify-between text-[10px]">
                                  <div className="flex items-center gap-1 text-[var(--text-muted)] flex-wrap">
                                    <span>Duration:</span>
                                    {[15, 30, 45, 60, 90].map(mins => (
                                      <button
                                        key={mins}
                                        onClick={() => handleSetDuration(task.id, mins)}
                                        className={`px-2 py-0.5 rounded-md font-mono transition-colors min-h-[26px] ${
                                          duration === mins
                                            ? 'bg-[var(--accent-amber)] text-white font-bold'
                                            : 'bg-[var(--surface-card)] hover:bg-[var(--border-subtle)] text-[var(--text-secondary)] border border-[var(--border-subtle)]'
                                        }`}
                                      >
                                        {mins}m
                                      </button>
                                    ))}
                                  </div>

                                  <button
                                    onClick={() => openEditCustomTimeModal(task)}
                                    className="text-[var(--accent-amber)] hover:underline font-bold min-h-[26px] flex items-center"
                                  >
                                    Custom Time ✎
                                  </button>
                                </div>
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    ) : (
                      <button
                        onClick={() => {
                          soundManager.playChime('click');
                          setNewTaskSlot(slot);
                          setNewTaskDate(selectedDate);
                          setIsNewTaskModalOpen(true);
                        }}
                        className="w-full py-3 px-3 rounded-2xl border border-dashed border-[var(--border-subtle)] hover:border-[var(--accent-amber)] hover:bg-[var(--surface-card)] text-center text-xs text-[var(--text-muted)] hover:text-[var(--accent-amber)] flex items-center justify-center gap-1.5 transition-colors cursor-pointer group"
                      >
                        <Plus className="w-3.5 h-3.5 group-hover:scale-110 transition-transform text-[var(--accent-amber)]" />
                        <span>Schedule block at {formatTimeSlotLabel(slot)}</span>
                      </button>
                    )}
                  </div>
                );
              })}
            </div>

            {/* === 4. UNPLANNED TIME LOGS CARD (Per Spec Priority 1: Retrospective Logging & Separate Notes) === */}
            <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs flex flex-col gap-3">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <span className="text-base">⚡</span>
                  <div>
                    <h3 className="text-xs font-black text-[var(--text-primary)] uppercase tracking-wider">
                      Unplanned Time Logs
                    </h3>
                    <p className="text-[10px] text-[var(--text-muted)]">
                      Track spontaneous activities beside planned schedule without double-counting
                    </p>
                  </div>
                </div>

                <button
                  onClick={() => setIsUnplannedModalOpen(true)}
                  className="px-2.5 py-1.5 rounded-xl bg-[var(--accent-amber-light)] text-[var(--accent-amber)] hover:opacity-90 text-xs font-bold flex items-center gap-1 border border-[var(--accent-amber)]/30 min-h-[32px] transition-all"
                >
                  <Plus className="w-3.5 h-3.5" />
                  <span>Log Unplanned</span>
                </button>
              </div>

              {currentDayUnplannedLogs.length === 0 ? (
                <div className="py-4 text-center border border-dashed border-[var(--border-subtle)] rounded-2xl bg-[var(--surface-card-warm)]">
                  <p className="text-xs text-[var(--text-muted)] font-medium">
                    No unplanned time logged today. All activity adhered to planned blocks!
                  </p>
                </div>
              ) : (
                <div className="flex flex-col gap-2">
                  {currentDayUnplannedLogs.map(log => (
                    <div
                      key={log.id}
                      className="p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-1.5"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <div className="flex items-center gap-1.5 flex-wrap">
                          <span className="px-2 py-0.5 rounded-md text-[9px] font-bold bg-purple-500/15 text-purple-700 dark:text-purple-300 border border-purple-500/20">
                            {log.category.toUpperCase()}
                          </span>
                          <span className="text-xs font-bold text-[var(--text-primary)]">
                            {log.title}
                          </span>
                          <span className="text-[10px] font-mono font-bold text-[var(--text-secondary)]">
                            {log.startTime} – {log.endTime} ({log.durationMinutes}m)
                          </span>
                        </div>

                        <button
                          onClick={() => handleDeleteUnplannedTime(log.id)}
                          className="p-1 rounded-lg hover:bg-red-50 text-[var(--text-muted)] hover:text-red-500 transition-colors"
                          title="Delete unplanned log"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      </div>

                      {log.hasConflictWithPlanned && (
                        <div className="text-[10px] px-2 py-1 rounded-lg bg-amber-500/10 text-amber-800 dark:text-amber-300 border border-amber-500/25 flex items-center gap-1">
                          <span>⚠️</span>
                          <span>Overlaps with scheduled plan: {log.conflictDetails || 'Active block detected'}</span>
                        </div>
                      )}

                      {log.notes && (
                        <p className="text-[11px] text-[var(--text-secondary)] italic bg-[var(--surface-card)] p-2 rounded-xl border border-[var(--border-subtle)]">
                          "{log.notes}"
                        </p>
                      )}
                    </div>
                  ))}
                </div>
              )}
            </div>

            {/* === 5. WHOLE-DAY / SESSION REFLECTION NOTE CARD (Per Spec Priority 1: 3-Scope Notes & Journal Sync) === */}
            <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs flex flex-col gap-3">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <span className="text-base">📖</span>
                  <div>
                    <h3 className="text-xs font-black text-[var(--text-primary)] uppercase tracking-wider">
                      Daily Time Blocking Reflection
                    </h3>
                    <p className="text-[10px] text-[var(--text-muted)]">
                      Scope 3: Whole-day synthesis synced idempotently to your Journal
                    </p>
                  </div>
                </div>

                {isWholeSessionNoteSaved && (
                  <span className="text-[10px] px-2 py-0.5 rounded-full bg-[var(--accent-sage-light)] text-[var(--accent-sage)] font-bold animate-fade-in">
                    ✓ Synced to Journal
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
                className="w-full p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-none focus:border-[var(--accent-sage)] leading-relaxed resize-y"
              />

              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="text-[10px] text-[var(--text-muted)]">
                  3 Note Scopes: Plan Specs → Execution Audit → Day Reflection
                </div>

                <div className="flex items-center gap-2">
                  <button
                    onClick={() => setGlobalActiveTab('reflect')}
                    className="px-3 py-1.5 rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-secondary)] transition-all flex items-center gap-1"
                  >
                    <span>Open in Journal</span>
                    <span>↗</span>
                  </button>

                  <button
                    onClick={handleSaveWholeDaySessionNote}
                    className="px-4 py-1.5 rounded-xl bg-[var(--accent-sage)] hover:opacity-90 text-white font-bold text-xs shadow-xs active:scale-95 transition-all flex items-center gap-1"
                  >
                    <CheckCircle2 className="w-3.5 h-3.5" />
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
            <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-sm sticky top-4">
              <div className="flex items-center justify-between mb-3">
                <div className="flex items-center gap-2">
                  <span className="text-lg">📥</span>
                  <div>
                    <h3 className="text-xs font-black text-[var(--text-primary)] uppercase tracking-wider">
                      Task Pool / Brain Dump
                    </h3>
                    <p className="text-[10px] text-[var(--text-muted)]">
                      {poolTasks.length} unscheduled tasks
                    </p>
                  </div>
                </div>

                <button
                  onClick={() => {
                    soundManager.playChime('click');
                    setNewTaskSlot('');
                    setNewTaskDate(selectedDate);
                    setIsNewTaskModalOpen(true);
                  }}
                  className="p-2 rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] text-[var(--accent-amber)] border border-[var(--border-subtle)] transition-all min-w-[36px] min-h-[36px] flex items-center justify-center"
                  title="Add brain dump task"
                  aria-label="Add brain dump task"
                >
                  <Plus className="w-4 h-4 stroke-[2.5]" />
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
                  className="flex-1 py-2 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder-[var(--text-muted)] focus:border-[var(--accent-sage)] outline-none min-h-[38px]"
                />
                <button
                  type="submit"
                  className="px-3 py-2 min-h-[38px] rounded-xl bg-[var(--accent-sage)] text-white text-xs font-bold hover:opacity-90 transition-all shrink-0"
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
                        className={`p-3 rounded-2xl border transition-all cursor-grab active:cursor-grabbing ${
                          task.completed
                            ? 'bg-[var(--accent-sage-light)]/20 border-[var(--accent-sage)]/30 opacity-75'
                            : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] hover:border-[var(--accent-sage)]/40'
                        }`}
                      >
                        <div className="flex items-start justify-between gap-2">
                          <div className="flex items-start gap-2.5 min-w-0 flex-1">
                            <button
                              onClick={() => handleToggleTaskCompletion(task)}
                              className={`w-7 h-7 rounded-lg mt-0.5 shrink-0 flex items-center justify-center transition-all ${
                                task.completed
                                  ? 'bg-[var(--accent-sage)] text-white'
                                  : 'bg-[var(--surface-card)] border border-[var(--border-subtle)]'
                              }`}
                              title="Complete task (auto-logs to active slot)"
                              aria-label="Complete task"
                            >
                              <Check className={`w-3.5 h-3.5 stroke-[3] ${task.completed ? 'text-white' : 'opacity-0'}`} />
                            </button>

                            <div className="min-w-0 flex-1">
                              <span
                                className={`text-[9px] px-1.5 py-0.5 rounded border font-bold inline-flex items-center gap-1 ${tag.colorClass}`}
                              >
                                <span>{tag.icon}</span>
                                <span>{tag.name}</span>
                              </span>
                              <div
                                className={`text-xs font-bold mt-1 break-words ${
                                  task.completed ? 'line-through text-[var(--text-muted)]' : 'text-[var(--text-primary)]'
                                }`}
                              >
                                {task.title}
                              </div>
                              <span className="text-[10px] text-[var(--text-muted)] font-mono">
                                ~{task.estimatedDurationMinutes}m
                              </span>
                            </div>
                          </div>

                          <button
                            onClick={() => handleDeleteTask(task.id)}
                            className="p-1.5 rounded-lg text-[var(--text-muted)] hover:text-red-500 transition-all shrink-0 min-w-[28px] min-h-[28px] flex items-center justify-center"
                            title="Delete"
                            aria-label="Delete task"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        </div>

                        {/* Mobile Tap-To-Assign Slot Selector */}
                        <div className="mt-2 pt-2 border-t border-[var(--border-subtle)] flex items-center justify-between">
                          <span className="text-[10px] text-[var(--text-muted)]">Schedule at:</span>
                          <button
                            onClick={() => {
                              soundManager.playChime('click');
                              setAssigningTask(task);
                            }}
                            className="px-2.5 py-1 min-h-[30px] rounded-lg bg-[var(--accent-sage-light)] hover:opacity-80 text-[var(--accent-sage)] text-[10px] font-bold flex items-center gap-1 border border-[var(--accent-sage)]/30"
                          >
                            <span>Pick Slot</span>
                            <ArrowRight className="w-3 h-3" />
                          </button>
                        </div>
                      </div>
                    );
                  })
                ) : (
                  <div className="py-8 text-center text-xs text-[var(--text-muted)]">
                    Task Pool empty. All clear! ✨
                  </div>
                )}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* 3. TAB 2: MULTI-DAY CALENDAR VIEWS (Day, 3-Day, Week, Month, Schedule) */}
      {activeTab === 'calendar' && (
        <div className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-md light:bg-white light:border-[#E5E3DA] flex flex-col gap-4">
          {/* Sub-view switcher */}
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E]">
              Multi-Day Calendar Overview
            </h3>

            <div className="flex items-center bg-[#242D29] p-0.5 rounded-xl border border-[#384A41] text-xs font-bold light:bg-[#F7F6F2]">
              {(['day', '3day', 'week', 'month', 'schedule'] as CalendarSubView[]).map(v => (
                <button
                  key={v}
                  onClick={() => {
                    soundManager.playChime('click');
                    setCalendarSubView(v);
                  }}
                  className={`px-2.5 py-1 rounded-lg capitalize transition-all ${
                    calendarSubView === v
                      ? 'bg-[#3D7D62] text-white shadow-xs'
                      : 'text-[#859A90] hover:text-[#F4F7F4]'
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
                <div className="flex flex-wrap items-center justify-between gap-2 p-3.5 rounded-2xl bg-[#242D29] border border-[#384A41] light:bg-[#F7F6F2] light:border-[#E5E3DA]">
                  <div className="flex items-center gap-2.5">
                    <div className="w-9 h-9 rounded-xl bg-[#3D7D62]/20 text-[#3D7D62] border border-[#3D7D62]/40 flex items-center justify-center font-bold text-base">
                      🗓️
                    </div>
                    <div>
                      <h4 className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E] uppercase tracking-wider">
                        Continuous Day Timeline — {isToday ? 'Today' : selectedDate}
                      </h4>
                      <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
                        {dayTasksSorted.length} scheduled blocks • {dayGaps.length} detected gaps ({dayGaps.reduce((acc, g) => acc + g.durationMinutes, 0)}m free)
                      </p>
                    </div>
                  </div>

                  <div className="flex items-center gap-2">
                    <button
                      onClick={() => {
                        soundManager.playChime('click');
                        const nextSlot = findNextFreeSlot(dayBlocks, 30, startH, endH);
                        openQuickAdd('timeblock', {
                          date: selectedDate,
                          startTime: nextSlot?.startTime || '09:00',
                          duration: 30
                        });
                      }}
                      className="px-3 py-1.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-bold flex items-center gap-1.5 shadow-sm active:scale-95 transition-all"
                    >
                      <Plus className="w-3.5 h-3.5 stroke-[3]" />
                      <span>+ Block</span>
                    </button>
                  </div>
                </div>

                {/* Day Timeline Container */}
                <div className="flex flex-col gap-2.5">
                  {items.length === 0 ? (
                    <div className="py-12 text-center flex flex-col items-center justify-center gap-3 p-6 rounded-3xl bg-[#242D29]/40 border border-dashed border-[#384A41]">
                      <span className="text-3xl">☕</span>
                      <p className="text-xs text-[#859A90]">No scheduled blocks for this day.</p>
                      <button
                        onClick={() => openQuickAdd('timeblock', { date: selectedDate, startTime: '09:00' })}
                        className="px-4 py-2 rounded-xl bg-[#3D7D62] text-white text-xs font-bold shadow-md hover:bg-[#2D6A4F]"
                      >
                        + Create Your First Block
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
                            className={`p-3 rounded-2xl border transition-all flex items-center justify-between gap-3 ${
                              isRest
                                ? 'bg-teal-950/20 border-teal-800/30 text-teal-300 light:bg-teal-50 light:border-teal-200 light:text-teal-900'
                                : 'bg-[#242D29]/50 border-dashed border-[#384A41] text-[#859A90] hover:border-[#3D7D62] light:bg-[#F7F6F2] light:border-[#D1D5DB]'
                            }`}
                          >
                            <div className="flex items-center gap-2.5 min-w-0">
                              <span className="text-base">{isRest ? '🌿' : '⏳'}</span>
                              <div className="min-w-0">
                                <div className="text-xs font-bold flex items-center gap-2">
                                  <span className="font-mono text-[11px] text-[#F4F7F4] light:text-[#1C221E]">
                                    {gap.startTime} – {gap.endTime}
                                  </span>
                                  <span className="text-[10px] px-1.5 py-0.2 rounded-md font-bold uppercase tracking-wider bg-[#1B211E]/60 text-[#859A90] light:bg-white">
                                    {gap.durationMinutes}m {isRest ? 'Rest Gap' : 'Focus Window'}
                                  </span>
                                </div>
                                <p className="text-[10px] text-[#859A90] truncate mt-0.5">
                                  {isRest
                                    ? 'Perfect for a hydration break, stretch, or breath session.'
                                    : 'Unscheduled window ready for focused execution.'}
                                </p>
                              </div>
                            </div>

                            <button
                              onClick={() => {
                                soundManager.playChime('click');
                                openQuickAdd('timeblock', {
                                  date: selectedDate,
                                  startTime: gap.startTime,
                                  duration: Math.min(gap.durationMinutes, 60)
                                });
                              }}
                              className="px-2.5 py-1 rounded-xl bg-[#242D29] hover:bg-[#384A41] border border-[#384A41] text-xs font-bold text-[#E5A93C] flex items-center gap-1 shrink-0 light:bg-white light:border-[#E5E3DA]"
                              title="Fill this gap with a scheduled block"
                            >
                              <Plus className="w-3 h-3 stroke-[3]" />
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
                          className={`p-3.5 rounded-2xl border transition-all shadow-xs flex flex-col gap-2.5 ${
                            task.completed
                              ? 'bg-[#242D29]/40 border-[#3D7D62]/40 opacity-80 light:bg-[#E8F3ED]/40'
                              : 'bg-[#242D29] border-[#384A41] hover:border-[#3D7D62] light:bg-white light:border-[#E5E3DA]'
                          }`}
                        >
                          <div className="flex items-start justify-between gap-3">
                            {/* Checkbox & Details */}
                            <div className="flex items-start gap-2.5 min-w-0 flex-1">
                              <button
                                onClick={() => handleToggleTaskCompletion(task)}
                                className={`w-6 h-6 rounded-lg mt-0.5 shrink-0 flex items-center justify-center transition-all ${
                                  task.completed
                                    ? 'bg-[#3D7D62] text-white shadow-xs'
                                    : 'bg-[#1B211E] border border-[#384A41] hover:border-[#3D7D62] light:bg-[#F7F6F2] light:border-[#E5E3DA]'
                                }`}
                                title="Toggle completion (+15 XP, +5 coins)"
                              >
                                <Check className={`w-3.5 h-3.5 stroke-[3] ${task.completed ? 'text-white' : 'opacity-0'}`} />
                              </button>

                              <div className="min-w-0 flex-1">
                                <div className="flex items-center gap-1.5 flex-wrap mb-1">
                                  {/* Time Span */}
                                  <span className="font-mono text-xs font-black text-[#F4F7F4] light:text-[#1C221E] bg-[#1B211E] px-2 py-0.5 rounded-lg border border-[#384A41] light:bg-[#F7F6F2] light:border-[#E5E3DA]">
                                    {task.scheduledTime} – {endTime}
                                  </span>

                                  {/* Energy Badge */}
                                  <span className={`text-[10px] px-2 py-0.5 rounded-lg border font-bold flex items-center gap-1 ${energyBadge.bgClass} ${energyBadge.colorClass} ${energyBadge.borderClass}`}>
                                    <span>{energyBadge.icon}</span>
                                    <span>{energyBadge.label}</span>
                                  </span>

                                  {/* Category Tag */}
                                  <span className={`text-[10px] px-2 py-0.5 rounded-lg border font-bold inline-flex items-center gap-1 ${tag.colorClass}`}>
                                    <span>{tag.icon}</span>
                                    <span>{tag.name}</span>
                                  </span>
                                </div>

                                <h4 className={`text-sm font-bold break-words ${task.completed ? 'line-through text-[#859A90]' : 'text-[#F4F7F4] light:text-[#1C221E]'}`}>
                                  {task.title}
                                </h4>

                                {task.notes && (
                                  <p className="text-xs text-[#859A90] mt-1 line-clamp-2 italic">
                                    "{task.notes}"
                                  </p>
                                )}
                              </div>
                            </div>

                            {/* Duration Adjustments & Quick Actions */}
                            <div className="flex items-center gap-1 shrink-0">
                              <button
                                onClick={() => handleAdjustDuration(task.id, -15)}
                                className="px-2 py-1 rounded-lg bg-[#1B211E] hover:bg-[#384A41] text-[#859A90] hover:text-white text-xs font-mono font-bold transition-all border border-[#384A41] light:bg-[#F7F6F2] light:border-[#E5E3DA]"
                                title="Shorten by 15 mins"
                              >
                                -15m
                              </button>
                              <span className="text-xs font-mono font-bold text-[#F4F7F4] light:text-[#1C221E] px-1">
                                {item.duration}m
                              </span>
                              <button
                                onClick={() => handleAdjustDuration(task.id, 15)}
                                className="px-2 py-1 rounded-lg bg-[#1B211E] hover:bg-[#384A41] text-[#859A90] hover:text-white text-xs font-mono font-bold transition-all border border-[#384A41] light:bg-[#F7F6F2] light:border-[#E5E3DA]"
                                title="Extend by 15 mins"
                              >
                                +15m
                              </button>

                              <button
                                onClick={() => handleStartFocus(task)}
                                className="px-2.5 py-1 rounded-lg bg-[#E5A93C]/20 hover:bg-[#E5A93C]/30 text-[#E5A93C] text-xs font-bold flex items-center gap-1 border border-[#E5A93C]/40 transition-all shadow-xs"
                                title="Launch Interactive Focus Sprint"
                              >
                                <span>🎯</span>
                                <span>Focus</span>
                              </button>

                              <button
                                onClick={() => openEditCustomTimeModal(task)}
                                className="p-1.5 rounded-lg bg-[#1B211E] hover:bg-[#384A41] text-[#E5A93C] transition-all border border-[#384A41] light:bg-[#F7F6F2]"
                                title="Edit exact time & notes"
                              >
                                <Edit3 className="w-3.5 h-3.5" />
                              </button>

                              <button
                                onClick={() => handleSendToPool(task.id)}
                                className="p-1.5 rounded-lg bg-[#1B211E] hover:bg-[#384A41] text-[#859A90] hover:text-white transition-all border border-[#384A41] light:bg-[#F7F6F2]"
                                title="Move to backlog pool"
                              >
                                <RotateCcw className="w-3.5 h-3.5" />
                              </button>

                              <button
                                onClick={() => handleDeleteTask(task.id)}
                                className="p-1.5 rounded-lg bg-[#1B211E] hover:bg-red-950/60 text-[#859A90] hover:text-red-400 transition-all border border-[#384A41] light:bg-[#F7F6F2]"
                                title="Delete task"
                              >
                                <Trash2 className="w-3.5 h-3.5" />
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
                  <div className="p-4 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA] mt-2">
                    <div className="flex items-center justify-between mb-2.5">
                      <div className="flex items-center gap-2">
                        <span className="text-base">📥</span>
                        <h4 className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E] uppercase tracking-wider">
                          Backlog Task Pool ({poolTasks.length} Unscheduled)
                        </h4>
                      </div>
                      <span className="text-[10px] text-[#859A90]">1-Tap Auto-Fit into free timeline gaps</span>
                    </div>

                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                      {poolTasks.slice(0, 6).map(task => {
                        const tag = getCategoryTag(task.category);
                        return (
                          <div
                            key={task.id}
                            className="p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] flex items-center justify-between gap-2 light:bg-[#F7F6F2]"
                          >
                            <div className="min-w-0 flex-1">
                              <span className={`text-[9px] px-1.5 py-0.2 rounded font-bold ${tag.colorClass}`}>
                                {tag.name}
                              </span>
                              <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E] break-words leading-tight mt-0.5">
                                {task.title}
                              </div>
                              <span className="text-[10px] text-[#859A90] font-mono">
                                ~{task.estimatedDurationMinutes}m
                              </span>
                            </div>

                            <button
                              onClick={() => handleAutoFitTask(task)}
                              className="px-2.5 py-1 rounded-lg bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-[11px] font-bold shrink-0 flex items-center gap-1 shadow-xs transition-all active:scale-95"
                              title="Auto-place in earliest free gap"
                            >
                              <span>⚡ Auto-Fit</span>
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
                <div className="p-3.5 rounded-2xl bg-[#242D29] border border-[#384A41] flex flex-col gap-2.5 light:bg-[#F7F6F2] light:border-[#E5E3DA]">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <h4 className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E] uppercase tracking-wider flex items-center gap-2">
                        <span>📊 Weekly Workload Distribution</span>
                        {workload.overloadedDayCount > 0 && (
                          <span className="text-[10px] px-2 py-0.2 rounded-md bg-amber-500/20 text-amber-400 border border-amber-500/40 font-bold">
                            ⚠️ {workload.overloadedDayCount} Overloaded Day(s) (&gt;6h)
                          </span>
                        )}
                      </h4>
                      <p className="text-[11px] text-[#859A90] light:text-[#5C655E] mt-0.5">
                        {workload.totalWeekHours}h scheduled • {workload.completedWeekHours}h completed
                        {workload.busiestDay && ` • Peak: ${workload.busiestDay}`}
                      </p>
                    </div>

                    <div className="text-right">
                      <span className="text-sm font-mono font-black text-[#3D7D62]">
                        {workload.totalWeekHours > 0
                          ? Math.round((workload.completedWeekHours / workload.totalWeekHours) * 100)
                          : 0}
                        %
                      </span>
                      <span className="text-[10px] text-[#859A90] block">Completed</span>
                    </div>
                  </div>

                  {/* 7-Day Mini-Distribution Bar */}
                  <div className="grid grid-cols-7 gap-1.5 pt-1">
                    {workload.days.map(d => {
                      const isSel = d.date === selectedDate;
                      return (
                        <button
                          key={d.date}
                          onClick={() => setSelectedDate(d.date)}
                          className={`p-1.5 rounded-xl border text-center transition-all ${
                            isSel
                              ? 'bg-[#2A5643]/40 border-[#3D7D62]'
                              : d.isOverloaded
                              ? 'bg-amber-950/20 border-amber-600/40 text-amber-300'
                              : 'bg-[#1B211E] border-[#384A41]'
                          }`}
                        >
                          <div className="text-[9px] font-bold text-[#859A90] uppercase">{d.dayName}</div>
                          <div className="text-xs font-mono font-bold text-[#F4F7F4] light:text-[#1C221E] mt-0.5">
                            {d.totalHours}h
                          </div>
                          <div className="w-full bg-[#242D29] h-1 rounded-full mt-1 overflow-hidden">
                            <div
                              className="bg-[#3D7D62] h-full"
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
                  <div className="grid border-b border-[#384A41] pb-2 mb-2" style={{ gridTemplateColumns: `repeat(${calendarDates.length}, minmax(140px, 1fr))` }}>
                    {calendarDates.map(d => {
                      const { dayName, dayNum, isToday: isDToday } = formatDayHeader(d);
                      const dIso = formatDateISO(d);
                      return (
                        <div
                          key={dIso}
                          onClick={() => setSelectedDate(dIso)}
                          className={`text-center py-1 cursor-pointer rounded-xl transition-all ${
                            dIso === selectedDate ? 'bg-[#2A5643]/30 border border-[#3D7D62]' : ''
                          }`}
                        >
                          <div className="text-[10px] font-bold uppercase text-[#859A90]">{dayName}</div>
                          <div className={`w-7 h-7 mx-auto mt-0.5 rounded-full flex items-center justify-center text-xs font-mono font-bold ${isDToday ? 'bg-[#3D7D62] text-white' : 'text-white'}`}>
                            {dayNum}
                          </div>
                        </div>
                      );
                    })}
                  </div>

                  <div className="grid gap-2" style={{ gridTemplateColumns: `repeat(${calendarDates.length}, minmax(140px, 1fr))` }}>
                    {calendarDates.map(d => {
                      const dIso = formatDateISO(d);
                      const dayTasks = getTasksForDate(dIso);

                      return (
                        <div key={dIso} className="p-2 rounded-2xl bg-[#242D29] border border-[#384A41] min-h-[300px] flex flex-col gap-2">
                          <div className="flex items-center justify-between text-[11px] font-bold text-[#859A90]">
                            <span>{dayTasks.length} blocks</span>
                            <button
                              onClick={() => {
                                setNewTaskSlot('09:00');
                                setNewTaskDate(dIso);
                                setIsNewTaskModalOpen(true);
                              }}
                              className="text-[#E5A93C] hover:underline"
                            >
                              + Add
                            </button>
                          </div>

                          {dayTasks.map(t => {
                            const tag = getCategoryTag(t.category);
                            return (
                              <div
                                key={t.id}
                                className={`p-2 rounded-xl border flex flex-col gap-1 text-xs ${
                                  t.completed ? 'opacity-60 line-through' : ''
                                } ${tag.colorClass}`}
                              >
                                <div className="font-bold flex items-center justify-between">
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
              <div className="grid border-b border-[#384A41] pb-2 mb-2" style={{ gridTemplateColumns: `repeat(${calendarDates.length}, minmax(140px, 1fr))` }}>
                {calendarDates.map(d => {
                  const { dayName, dayNum, isToday: isDToday } = formatDayHeader(d);
                  const dIso = formatDateISO(d);
                  return (
                    <div
                      key={dIso}
                      onClick={() => setSelectedDate(dIso)}
                      className={`text-center py-1 cursor-pointer rounded-xl transition-all ${
                        dIso === selectedDate ? 'bg-[#2A5643]/30 border border-[#3D7D62]' : ''
                      }`}
                    >
                      <div className="text-[10px] font-bold uppercase text-[#859A90]">{dayName}</div>
                      <div className={`w-7 h-7 mx-auto mt-0.5 rounded-full flex items-center justify-center text-xs font-mono font-bold ${isDToday ? 'bg-[#3D7D62] text-white' : 'text-white'}`}>
                        {dayNum}
                      </div>
                    </div>
                  );
                })}
              </div>

              <div className="grid gap-2" style={{ gridTemplateColumns: `repeat(${calendarDates.length}, minmax(140px, 1fr))` }}>
                {calendarDates.map(d => {
                  const dIso = formatDateISO(d);
                  const dayTasks = getTasksForDate(dIso);

                  return (
                    <div key={dIso} className="p-2 rounded-2xl bg-[#242D29] border border-[#384A41] min-h-[300px] flex flex-col gap-2">
                      <div className="flex items-center justify-between text-[11px] font-bold text-[#859A90]">
                        <span>{dayTasks.length} blocks</span>
                        <button
                          onClick={() => {
                            setNewTaskSlot('09:00');
                            setNewTaskDate(dIso);
                            setIsNewTaskModalOpen(true);
                          }}
                          className="text-[#E5A93C] hover:underline"
                        >
                          + Add
                        </button>
                      </div>

                      {dayTasks.map(t => {
                        const tag = getCategoryTag(t.category);
                        return (
                          <div
                            key={t.id}
                            className={`p-2 rounded-xl border flex flex-col gap-1 text-xs ${
                              t.completed ? 'opacity-60 line-through' : ''
                            } ${tag.colorClass}`}
                          >
                            <div className="font-bold flex items-center justify-between">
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
                <div className="flex flex-wrap items-center justify-between gap-2 p-3 rounded-2xl bg-[#242D29] border border-[#384A41] light:bg-[#F7F6F2] light:border-[#E5E3DA]">
                  <input
                    type="text"
                    value={agendaSearchQuery}
                    onChange={e => setAgendaSearchQuery(e.target.value)}
                    placeholder="Search agenda items..."
                    className="py-1.5 px-3 rounded-xl bg-[#1B211E] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#859A90] focus:border-[#3D7D62] outline-none min-w-[180px] flex-1 light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                  />

                  <div className="flex items-center gap-1 bg-[#1B211E] p-1 rounded-xl border border-[#384A41] light:bg-white light:border-[#E5E3DA]">
                    {(['all', 'pending', 'completed'] as const).map(f => (
                      <button
                        key={f}
                        onClick={() => {
                          soundManager.playChime('click');
                          setAgendaStatusFilter(f);
                        }}
                        className={`px-2.5 py-1 rounded-lg text-xs font-bold capitalize transition-all ${
                          agendaStatusFilter === f
                            ? 'bg-[#3D7D62] text-white shadow-xs'
                            : 'text-[#859A90] hover:text-[#F4F7F4]'
                        }`}
                      >
                        {f}
                      </button>
                    ))}
                  </div>
                </div>

                {/* Agenda Items Grouped by Date */}
                {dates.length === 0 ? (
                  <div className="py-12 text-center text-xs text-[#859A90] bg-[#242D29]/40 rounded-2xl border border-dashed border-[#384A41] p-6">
                    No agenda blocks matching your filter.
                  </div>
                ) : (
                  dates.map(dateKey => {
                    const tasksForDay = groupedByDate[dateKey];
                    const isDayToday = dateKey === getTodayStr();

                    return (
                      <div key={dateKey} className="flex flex-col gap-2">
                        <div className="flex items-center justify-between px-1 pt-2">
                          <span className="text-xs font-mono font-bold text-[#E5A93C] flex items-center gap-1.5">
                            <span>📅</span>
                            <span>{isDayToday ? 'Today' : dateKey}</span>
                          </span>
                          <span className="text-[10px] text-[#859A90]">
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
                              className={`p-3 rounded-2xl border transition-all flex items-center justify-between gap-3 ${
                                task.completed
                                  ? 'bg-[#242D29]/40 border-[#3D7D62]/40 opacity-75'
                                  : 'bg-[#242D29] border-[#384A41] hover:border-[#3D7D62]'
                              }`}
                            >
                              <div className="flex items-center gap-2.5 min-w-0 flex-1">
                                <button
                                  onClick={() => handleToggleTaskCompletion(task)}
                                  className={`w-6 h-6 rounded-lg shrink-0 flex items-center justify-center transition-all ${
                                    task.completed
                                      ? 'bg-[#3D7D62] text-white'
                                      : 'bg-[#1B211E] border border-[#384A41]'
                                  }`}
                                >
                                  <Check className={`w-3.5 h-3.5 stroke-[3] ${task.completed ? 'text-white' : 'opacity-0'}`} />
                                </button>

                                <div className="min-w-0 flex-1">
                                  <div className="flex items-center gap-1.5 flex-wrap">
                                    <span className="font-mono text-[11px] font-bold text-[#F4F7F4] light:text-[#1C221E]">
                                      {task.scheduledTime} – {endTime}
                                    </span>
                                    <span className={`text-[9px] px-1.5 py-0.2 rounded border font-bold ${energyBadge.bgClass} ${energyBadge.colorClass} ${energyBadge.borderClass}`}>
                                      {energyBadge.icon} {energyBadge.label}
                                    </span>
                                    <span className={`text-[9px] px-1.5 py-0.2 rounded border font-bold ${tag.colorClass}`}>
                                      {tag.name}
                                    </span>
                                  </div>
                                  <div className={`text-xs font-bold break-words leading-tight mt-0.5 ${task.completed ? 'line-through text-[#859A90]' : 'text-[#F4F7F4]'}`}>
                                    {task.title}
                                  </div>
                                </div>
                              </div>

                              <div className="flex items-center gap-1 shrink-0">
                                <button
                                  onClick={() => handleStartFocus(task)}
                                  className="px-2 py-1 rounded-lg bg-[#E5A93C]/20 hover:bg-[#E5A93C]/30 text-[#E5A93C] text-[10px] font-bold flex items-center gap-1 border border-[#E5A93C]/40 transition-all"
                                  title="Launch Focus Sprint"
                                >
                                  <span>🎯</span>
                                  <span className="hidden sm:inline">Focus</span>
                                </button>
                                <button
                                  onClick={() => openEditCustomTimeModal(task)}
                                  className="p-1 rounded-md text-[#859A90] hover:text-[#E5A93C]"
                                  title="Edit"
                                >
                                  <Edit3 className="w-3.5 h-3.5" />
                                </button>
                                <button
                                  onClick={() => handleDeleteTask(task.id)}
                                  className="p-1 rounded-md text-[#859A90] hover:text-red-400"
                                  title="Delete"
                                >
                                  <Trash2 className="w-3.5 h-3.5" />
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
                  <div
                    key={i}
                    onClick={() => {
                      setSelectedDate(dIso);
                      setActiveTab('hourly');
                    }}
                    className={`min-h-[80px] p-1.5 rounded-xl border flex flex-col gap-1 cursor-pointer ${
                      isSelected ? 'bg-[#2A5643]/30 border-[#3D7D62]' : 'bg-[#242D29] border-[#384A41]'
                    }`}
                  >
                    <span className="text-[10px] font-mono font-bold text-[#859A90]">{d.getDate()}</span>
                    {dayTasks.slice(0, 2).map(t => (
                      <span key={t.id} className="text-[9px] px-1 py-0.2 rounded truncate bg-[#1B211E] text-white">
                        {t.title}
                      </span>
                    ))}
                    {dayTasks.length > 2 && (
                      <span className="text-[9px] text-[#E5A93C]">+{dayTasks.length - 2} more</span>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* 4. TAB 3: VISUAL HEATMAP & CONSISTENCY */}
      {activeTab === 'heatmap' && (
        <div className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-md light:bg-white light:border-[#E5E3DA] flex flex-col gap-4">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E]">
              28-Day Focus Consistency Heatmap
            </h3>
            <div className="flex items-center gap-1.5 text-[10px] text-[#859A90]">
              <span>Low</span>
              <span className="w-3 h-3 rounded-xs bg-[#242D29] border border-[#384A41]" />
              <span className="w-3 h-3 rounded-xs bg-[#2A5643]" />
              <span className="w-3 h-3 rounded-xs bg-[#3D7D62]" />
              <span className="w-3 h-3 rounded-xs bg-[#E5A93C]" />
              <span>High</span>
            </div>
          </div>

          <div className="grid grid-cols-7 gap-2">
            {['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'].map(day => (
              <div key={day} className="text-center text-[10px] font-bold text-[#859A90]">
                {day}
              </div>
            ))}

            {Array.from({ length: 28 }).map((_, idx) => {
              const d = new Date();
              d.setDate(d.getDate() - (27 - idx));
              const dIso = formatDateISO(d);
              const m = computeDailyTimeMetrics(state.tasks, dIso);

              let bg = 'bg-[#242D29] border-[#384A41]';
              if (m.completedHours >= 4) bg = 'bg-[#E5A93C] border-[#E5A93C] text-[#121413]';
              else if (m.completedHours >= 2) bg = 'bg-[#3D7D62] border-[#3D7D62] text-white';
              else if (m.completedHours > 0) bg = 'bg-[#2A5643] border-[#3D7D62] text-white';

              return (
                <button
                  key={dIso}
                  onClick={() => {
                    setSelectedDate(dIso);
                    setActiveTab('hourly');
                  }}
                  className={`p-2 rounded-xl border flex flex-col items-center justify-center min-h-[58px] transition-all hover:scale-105 ${bg}`}
                >
                  <span className="text-[10px] font-mono opacity-80">{d.getDate()}</span>
                  <span className="text-xs font-mono font-black mt-0.5">{m.completedHours}h</span>
                </button>
              );
            })}
          </div>
        </div>
      )}

      {/* 5. Utility Footbar: JSON Backup, Test Alert & Tag Manager */}
      <div className="p-3 rounded-2xl bg-[#1B211E] border border-[#384A41] flex flex-wrap items-center justify-between gap-2.5 text-xs light:bg-white light:border-[#E5E3DA]">
        <div className="flex items-center gap-2">
          <button
            onClick={() => {
              soundManager.playChime('click');
              setIsTagModalOpen(true);
            }}
            className="px-2.5 py-1 rounded-xl bg-[#242D29] hover:bg-[#384A41] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] flex items-center gap-1.5 transition-all light:bg-[#F7F6F2] light:border-[#E5E3DA]"
          >
            <span>🏷️ Custom Categories</span>
          </button>

          <button
            onClick={async () => {
              await sendCheckpointNotification(
                'Checkpoint Alert',
                'Visual time block checkpoint alert verified.'
              );
              soundManager.playChime('reminder');
            }}
            className="px-2.5 py-1 rounded-xl bg-[#242D29] hover:bg-[#384A41] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] flex items-center gap-1.5 transition-all light:bg-[#F7F6F2] light:border-[#E5E3DA]"
          >
            <Bell className="w-3.5 h-3.5 text-[#E5A93C]" />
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
            onClick={() => fileInputRef.current?.click()}
            className="px-2.5 py-1 rounded-xl bg-[#242D29] hover:bg-[#384A41] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] flex items-center gap-1.5 transition-all light:bg-[#F7F6F2] light:border-[#E5E3DA]"
          >
            <Upload className="w-3.5 h-3.5" />
            <span>Import</span>
          </button>
          <button
            onClick={handleExportJson}
            className="px-2.5 py-1 rounded-xl bg-[#3D7D62] text-white font-bold flex items-center gap-1.5 hover:bg-[#2D6A4F] transition-all"
          >
            <Download className="w-3.5 h-3.5" />
            <span>Export</span>
          </button>
        </div>
      </div>

      {/* MODAL 1: Custom Time & Duration Editor Modal */}
      {isEditCustomTimeOpen && editingTask && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-xs flex items-center justify-center p-4">
          <form
            onSubmit={handleSaveCustomTime}
            className="w-full max-w-sm rounded-3xl bg-[#1B211E] border border-[#384A41] p-5 text-[#F4F7F4] shadow-2xl animate-scale-up light:bg-white light:border-[#E5E3DA] light:text-[#1C221E] flex flex-col gap-3"
          >
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-black">Customize Time Block</h3>
              <button
                type="button"
                onClick={() => setIsEditCustomTimeOpen(false)}
                className="text-xs text-[#859A90] hover:text-white"
              >
                ✕
              </button>
            </div>

            <div>
              <label className="text-[11px] font-bold text-[#859A90]">Task Title</label>
              <input
                type="text"
                required
                value={editTaskTitle}
                onChange={e => setEditTaskTitle(e.target.value)}
                className="w-full mt-1 py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none light:bg-[#F7F6F2] light:text-[#1C221E]"
              />
            </div>

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="text-[11px] font-bold text-[#859A90]">Start Time (Exact)</label>
                <input
                  type="time"
                  required
                  value={editTaskStartTime}
                  onChange={e => setEditTaskStartTime(e.target.value)}
                  className="w-full mt-1 py-1.5 px-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none light:bg-[#F7F6F2] light:text-[#1C221E]"
                />
              </div>

              <div>
                <label className="text-[11px] font-bold text-[#859A90]">Duration (Mins)</label>
                <input
                  type="number"
                  min="15"
                  max="300"
                  step="5"
                  required
                  value={editTaskDuration}
                  onChange={e => setEditTaskDuration(parseInt(e.target.value, 10) || 30)}
                  className="w-full mt-1 py-1.5 px-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none light:bg-[#F7F6F2] light:text-[#1C221E]"
                />
              </div>
            </div>

            {/* Calculated Visual Span Preview */}
            <div className="p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs font-mono flex items-center justify-between text-[#E5A93C]">
              <span>Span Preview:</span>
              <span>
                {editTaskStartTime} → {calculateEndTime(editTaskStartTime, editTaskDuration)} ({editTaskDuration}m)
              </span>
            </div>

            <div>
              <label className="text-[11px] font-bold text-[#859A90]">Category</label>
              <select
                value={editTaskCategory}
                onChange={e => setEditTaskCategory(e.target.value)}
                className="w-full mt-1 py-2 px-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none light:bg-[#F7F6F2] light:text-[#1C221E]"
              >
                {state.categories.map(c => (
                  <option key={c.id} value={c.id}>
                    {c.icon} {c.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="flex items-center justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setIsEditCustomTimeOpen(false)}
                className="px-3 py-1.5 rounded-xl bg-[#242D29] text-xs text-[#859A90]"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="px-4 py-1.5 rounded-xl bg-[#3D7D62] text-xs font-bold text-white hover:bg-[#2D6A4F]"
              >
                Save Custom Time
              </button>
            </div>
          </form>
        </div>
      )}

      {/* MODAL 2: Add New Task Form Modal (Exact Minute Precision & Custom Categories) */}
      {isNewTaskModalOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-xs flex items-center justify-center p-4">
          <form
            onSubmit={handleCreateTask}
            className="w-full max-w-md max-h-[90vh] overflow-y-auto rounded-3xl bg-[#1B211E] border border-[#384A41] p-5 text-[#F4F7F4] shadow-2xl animate-scale-up light:bg-white light:border-[#E5E3DA] light:text-[#1C221E] flex flex-col gap-3.5"
          >
            <div className="flex items-center justify-between pb-2 border-b border-[#384A41]/60 light:border-[#E5E3DA]">
              <div className="flex items-center gap-2">
                <span className="text-base">⏱️</span>
                <h3 className="text-sm font-black">
                  {newTaskIsPool ? 'Add to Unscheduled Task Pool' : `Schedule Block (${newTaskSlot || '09:00'})`}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setIsNewTaskModalOpen(false)}
                className="text-xs text-[#859A90] hover:text-white p-1"
              >
                ✕
              </button>
            </div>

            <div>
              <label className="text-[11px] font-bold text-[#859A90]">Block Title</label>
              <input
                type="text"
                required
                value={newTaskTitle}
                onChange={e => setNewTaskTitle(e.target.value)}
                placeholder="What needs to get done?"
                className="w-full mt-1 py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none focus:border-[#3D7D62] light:bg-[#F7F6F2] light:text-[#1C221E]"
              />
            </div>

            {/* Category with Inline "+ New Category" Creation */}
            <div className="flex flex-col gap-1.5">
              <div className="flex items-center justify-between">
                <label className="text-[11px] font-bold text-[#859A90]">Category</label>
                <button
                  type="button"
                  onClick={() => setIsAddingCategoryInline(!isAddingCategoryInline)}
                  className="text-[10px] font-bold text-[#E5A93C] hover:underline"
                >
                  {isAddingCategoryInline ? '− Cancel' : '+ New Category'}
                </button>
              </div>

              {isAddingCategoryInline ? (
                <div className="p-3 rounded-2xl bg-[#242D29] border border-[#E5A93C]/40 flex flex-col gap-2 light:bg-[#FAF6EF]">
                  <span className="text-[10px] font-bold text-[#E5A93C] uppercase tracking-wider">
                    Create Custom Category
                  </span>
                  <div className="flex gap-2">
                    <input
                      type="text"
                      placeholder="Category name..."
                      value={inlineCategoryName}
                      onChange={e => setInlineCategoryName(e.target.value)}
                      className="flex-1 py-1 px-2.5 rounded-xl bg-[#1B211E] border border-[#384A41] text-xs text-[#F4F7F4] outline-none light:bg-white light:text-[#1C221E]"
                    />
                    <select
                      value={inlineCategoryIcon}
                      onChange={e => setInlineCategoryIcon(e.target.value)}
                      className="py-1 px-2 rounded-xl bg-[#1B211E] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-white light:text-[#1C221E]"
                    >
                      {['🏷️', '🎯', '🚀', '📚', '💡', '🧘', '🎨', '💼', '⚡', '🌿'].map(ic => (
                        <option key={ic} value={ic}>{ic}</option>
                      ))}
                    </select>
                  </div>
                  <button
                    type="button"
                    onClick={handleCreateCategoryInline}
                    className="py-1 px-3 rounded-xl bg-[#E5A93C] text-black text-xs font-bold self-end"
                  >
                    Save & Select
                  </button>
                </div>
              ) : (
                <select
                  value={newTaskCategory}
                  onChange={e => setNewTaskCategory(e.target.value)}
                  className="w-full py-2 px-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none light:bg-[#F7F6F2] light:text-[#1C221E]"
                >
                  {state.categories.map(c => (
                    <option key={c.id} value={c.id}>
                      {c.icon} {c.name} {c.isCustom ? '★' : ''}
                    </option>
                  ))}
                </select>
              )}
            </div>

            {/* Schedule Type Toggle */}
            <div className="flex items-center gap-2 p-2 rounded-xl bg-[#242D29]/60 border border-[#384A41]/40 light:bg-[#F7F6F2]">
              <input
                type="checkbox"
                id="poolCheckbox"
                checked={newTaskIsPool}
                onChange={e => setNewTaskIsPool(e.target.checked)}
                className="w-4 h-4 rounded text-[#3D7D62]"
              />
              <label htmlFor="poolCheckbox" className="text-xs text-[#859A90] cursor-pointer">
                Place in unscheduled task pool (no fixed time)
              </label>
            </div>

            {!newTaskIsPool && (
              <div className="flex flex-col gap-3 p-3 rounded-2xl bg-[#242D29]/40 border border-[#384A41]/60 light:bg-[#F7F6F2]">
                {/* Intuitive Start Time Input with Quick Preset Chips */}
                <div>
                  <div className="flex items-center justify-between mb-1">
                    <label className="text-[11px] font-bold text-[#859A90] flex items-center gap-1">
                      <span>⏰ Start Time</span>
                      <span className="text-[10px] font-normal text-[var(--accent-amber)]">(Quick 1-Tap)</span>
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
                      className="text-[10px] font-bold px-2 py-0.5 rounded-lg bg-[var(--accent-amber)]/15 text-[var(--accent-amber)] hover:bg-[var(--accent-amber)]/25 transition-all"
                    >
                      ⚡ Set to Now ({systemClockTimeStr})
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
                      className="w-36 py-2 px-3 rounded-xl bg-[#1B211E] border border-[#384A41] text-xs font-mono font-bold text-[#F4F7F4] outline-none focus:border-[#3D7D62] light:bg-white light:text-[#1C221E]"
                    />

                    {/* Calculated Span Pill */}
                    <div className="flex-1 py-1.5 px-2.5 rounded-xl bg-[#1B211E] border border-[#384A41] text-[11px] font-mono text-[#859A90] flex items-center justify-between light:bg-white light:text-[#1C221E]">
                      <span>Until:</span>
                      <strong className="text-[var(--accent-amber)]">{newTaskEndTime || calculateEndTime(newTaskSlot, newTaskDuration)}</strong>
                      <span className="text-[10px] text-[#859A90]">({newTaskDuration}m)</span>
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
                        className={`px-2 py-1 rounded-lg text-[10px] font-mono whitespace-nowrap transition-all ${
                          newTaskSlot === slotTime
                            ? 'bg-[#3D7D62] text-white font-bold'
                            : 'bg-[#1B211E] text-[#859A90] border border-[#384A41]/80 hover:text-white light:bg-white light:border-[#E5E3DA]'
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
                    <label className="text-[11px] font-bold text-[#859A90]">Duration Presets</label>
                    <span className="text-xs font-mono font-bold text-[#E5A93C]">{newTaskDuration} mins</span>
                  </div>
                  <div className="grid grid-cols-4 sm:grid-cols-7 gap-1">
                    {[
                      { m: 15, label: '15m' },
                      { m: 25, label: '25m 🍅' },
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
                        className={`py-1 px-1 rounded-lg text-[11px] font-mono font-bold text-center transition-all ${
                          newTaskDuration === m
                            ? 'bg-[#3D7D62] text-white shadow-xs'
                            : 'bg-[#1B211E] text-[#859A90] border border-[#384A41]/80 hover:text-white light:bg-white light:border-[#E5E3DA]'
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
              <label className="text-[11px] font-bold text-[#859A90]">Date</label>
              <input
                type="date"
                value={newTaskDate}
                onChange={e => setNewTaskDate(e.target.value)}
                className="w-full mt-1 py-1.5 px-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none light:bg-[#F7F6F2] light:text-[#1C221E]"
              />
            </div>

            {/* Notification Reminders & Hard Alarm Toggles */}
            <div className="flex flex-col gap-2 pt-1 border-t border-[#384A41]/60 light:border-[#E5E3DA]">
              <label className="flex items-center gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={newTaskReminderEnabled}
                  onChange={e => setNewTaskReminderEnabled(e.target.checked)}
                  className="w-4 h-4 rounded text-[#3D7D62]"
                />
                <span className="text-xs text-[#F4F7F4] light:text-[#1C221E]">
                  🔔 Notification Reminder (Default Enabled)
                </span>
              </label>

              <label className="flex items-center gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={newTaskHardAlarm}
                  onChange={e => setNewTaskHardAlarm(e.target.checked)}
                  className="w-4 h-4 rounded text-rose-500"
                />
                <span className="text-xs text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1">
                  <span>🚨 Hard Alarm</span>
                  <span className="text-[10px] text-[#859A90]">(Intrusive takeover mode)</span>
                </span>
              </label>
            </div>

            <div className="flex items-center justify-between pt-2 border-t border-[#384A41]/60 light:border-[#E5E3DA]">
              <button
                type="button"
                onClick={() => {
                  setIsNewTaskModalOpen(false);
                  setIsConsecutiveSplitOpen(true);
                }}
                className="text-[11px] text-[#E5A93C] hover:underline"
              >
                Split Consecutive Series ↗
              </button>

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => setIsNewTaskModalOpen(false)}
                  className="px-3.5 py-1.5 rounded-xl bg-[#242D29] text-xs text-[#859A90] hover:text-white light:bg-[#F7F6F2]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-1.5 rounded-xl bg-[#3D7D62] text-xs font-bold text-white hover:bg-[#2D6A4F] shadow-sm"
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
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="w-full max-w-sm rounded-3xl bg-[#1B211E] border border-[#384A41] p-4 text-[#F4F7F4] shadow-2xl animate-scale-up light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]">
            <div className="flex items-center justify-between mb-3">
              <h3 className="text-sm font-black">Schedule Task</h3>
              <button
                onClick={() => setAssigningTask(null)}
                className="text-xs text-[#859A90] hover:text-white"
              >
                ✕
              </button>
            </div>
            <p className="text-xs font-bold text-[#E5A93C] mb-3 break-words leading-tight">{assigningTask.title}</p>
            <div className="grid grid-cols-3 gap-2 max-h-60 overflow-y-auto pr-1">
              {dynamicHourlySlots.map(slot => (
                <button
                  key={slot}
                  onClick={() => handleMoveTaskToSlot(assigningTask.id, slot, selectedDate)}
                  className="py-2 px-1 rounded-xl bg-[#242D29] hover:bg-[#3D7D62] hover:text-white border border-[#384A41] text-xs font-mono font-bold transition-all active:scale-95 light:bg-[#F7F6F2]"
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
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="w-full max-w-md rounded-3xl bg-[#1B211E] border border-[#384A41] p-5 text-[#F4F7F4] shadow-2xl animate-scale-up light:bg-white light:border-[#E5E3DA] light:text-[#1C221E] flex flex-col gap-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <span className="text-2xl">🌙</span>
                <div>
                  <h3 className="text-base font-black">Daily Shutdown</h3>
                  <p className="text-[11px] text-[#859A90]">Clean close & guilt-free rollover</p>
                </div>
              </div>
              <button
                onClick={() => setIsShutdownModalOpen(false)}
                className="text-xs text-[#859A90] hover:text-white"
              >
                ✕
              </button>
            </div>

            <div className="grid grid-cols-3 gap-2 p-3 rounded-2xl bg-[#242D29] border border-[#384A41] text-center light:bg-[#F7F6F2]">
              <div>
                <span className="text-[10px] text-[#859A90] uppercase font-bold">Focus Score</span>
                <div className="text-xl font-mono font-black text-[#E5A93C]">
                  {metrics.focusScore}%
                </div>
              </div>
              <div>
                <span className="text-[10px] text-[#859A90] uppercase font-bold">Completed</span>
                <div className="text-xl font-mono font-black text-[#3D7D62]">
                  {metrics.completedHours}h
                </div>
              </div>
              <div>
                <span className="text-[10px] text-[#859A90] uppercase font-bold">Scheduled</span>
                <div className="text-xl font-mono font-black text-[#F4F7F4] light:text-[#1C221E]">
                  {metrics.estimatedHours}h
                </div>
              </div>
            </div>

            <div className="p-3 rounded-2xl bg-[#2A5643]/20 border border-[#3D7D62]/40 text-xs text-[#E8F3ED] flex items-center gap-2.5">
              <span className="text-lg">🔁</span>
              <div>
                <div className="font-bold">Guilt-Free Rollover</div>
                <div className="text-[11px] text-[#859A90]">
                  Unfinished tasks roll over to tomorrow's Task Pool ready for fresh scheduling.
                </div>
              </div>
            </div>

            <div className="flex items-center justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setIsShutdownModalOpen(false)}
                className="px-3 py-2 rounded-xl bg-[#242D29] text-xs font-bold text-[#859A90]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => handleCompleteShutdown('Daily shutdown completed on time')}
                className="px-4 py-2 rounded-xl bg-[#3D7D62] text-xs font-black text-white hover:bg-[#2D6A4F] flex items-center gap-1.5 shadow-md active:scale-95"
              >
                <CheckCircle2 className="w-4 h-4" />
                <span>Complete Daily Shutdown</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* MODAL 5: Custom Category Creator */}
      {isTagModalOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-xs flex items-center justify-center p-4">
          <form
            onSubmit={handleCreateCategory}
            className="w-full max-w-sm rounded-3xl bg-[#1B211E] border border-[#384A41] p-4 text-[#F4F7F4] shadow-2xl animate-scale-up light:bg-white light:border-[#E5E3DA] light:text-[#1C221E] flex flex-col gap-3"
          >
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-black">Create Custom Category</h3>
              <button
                type="button"
                onClick={() => setIsTagModalOpen(false)}
                className="text-xs text-[#859A90] hover:text-white"
              >
                ✕
              </button>
            </div>

            <div>
              <label className="text-[11px] font-bold text-[#859A90]">Category Name</label>
              <input
                type="text"
                required
                value={newCatName}
                onChange={e => setNewCatName(e.target.value)}
                placeholder="e.g. Masterclass / Coding"
                className="w-full mt-1 py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none focus:border-[#3D7D62] light:bg-[#F7F6F2] light:text-[#1C221E]"
              />
            </div>

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="text-[11px] font-bold text-[#859A90]">Emoji Icon</label>
                <input
                  type="text"
                  value={newCatIcon}
                  onChange={e => setNewCatIcon(e.target.value)}
                  className="w-full mt-1 py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-center text-sm text-[#F4F7F4] outline-none light:bg-[#F7F6F2]"
                />
              </div>

              <div>
                <label className="text-[11px] font-bold text-[#859A90]">Color Accent</label>
                <input
                  type="color"
                  value={newCatColor}
                  onChange={e => setNewCatColor(e.target.value)}
                  className="w-full mt-1 h-9 rounded-xl bg-transparent cursor-pointer"
                />
              </div>
            </div>

            <div className="flex items-center justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setIsTagModalOpen(false)}
                className="px-3 py-1.5 rounded-xl bg-[#242D29] text-xs text-[#859A90]"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="px-4 py-1.5 rounded-xl bg-[#3D7D62] text-xs font-bold text-white hover:bg-[#2D6A4F]"
              >
                Save Category
              </button>
            </div>
          </form>
        </div>
      )}

      {/* MODAL: Planned vs Actual Execution Inspector (BQ-024) */}
      {inspectingTask && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="w-full max-w-lg rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] p-5 pb-6 text-[var(--text-primary)] shadow-2xl animate-scale-up flex flex-col gap-4 max-h-[85vh] overflow-y-auto">
            <div className="flex items-center justify-between pb-2.5 border-b border-[var(--border-subtle)]">
              <div className="flex items-center gap-2">
                <span className="text-xl">⏱️</span>
                <div>
                  <h3 className="text-sm font-black uppercase tracking-wider text-[var(--text-primary)]">
                    Execution Inspector • Planned vs Actual
                  </h3>
                  <p className="text-[11px] text-[var(--text-muted)] truncate max-w-xs">
                    {inspectingTask.title}
                  </p>
                </div>
              </div>
              <button
                onClick={() => setInspectingTask(null)}
                className="w-8 h-8 rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] flex items-center justify-center transition-all border border-[var(--border-subtle)]"
                aria-label="Close inspector"
              >
                ✕
              </button>
            </div>

            {/* Immutability Guarantee Callout */}
            <div className="p-3.5 rounded-2xl bg-[var(--accent-sage-light)]/40 border border-[var(--accent-sage)]/30 text-xs flex items-start gap-2.5">
              <span className="text-base shrink-0">🛡️</span>
              <div>
                <div className="font-bold text-[var(--accent-sage)]">Planned Schedule Invariance Guarantee</div>
                <div className="text-[11px] text-[var(--text-secondary)] mt-0.5">
                  Planned schedule is preserved immutably at <span className="font-mono text-[var(--text-primary)] font-bold">{inspectingTask.scheduledTime || '09:00'}–{inspectingTask.plannedEndTime || calculateEndTime(inspectingTask.scheduledTime || '09:00', inspectingTask.estimatedDurationMinutes || 60)}</span>. Actual execution ({inspectActualDuration}m) is recorded separately and never rewrites your planned timeline.
                </div>
              </div>
            </div>

            {/* Side-by-Side Comparison Grid */}
            <div className="grid grid-cols-2 gap-3">
              {/* Planned Box */}
              <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-2">
                <div className="text-[10px] uppercase font-bold tracking-wider text-[var(--text-muted)]">
                  Planned Schedule
                </div>
                <div>
                  <div className="text-xs text-[var(--text-muted)]">Time Window:</div>
                  <div className="text-sm font-mono font-black text-[var(--text-primary)]">
                    {inspectingTask.scheduledTime || '09:00'} → {inspectingTask.plannedEndTime || calculateEndTime(inspectingTask.scheduledTime || '09:00', inspectingTask.estimatedDurationMinutes || 60)}
                  </div>
                </div>
                <div>
                  <div className="text-xs text-[var(--text-muted)]">Planned Duration:</div>
                  <div className="text-lg font-mono font-black text-[var(--accent-amber)]">
                    {inspectingTask.estimatedDurationMinutes || 60}m
                  </div>
                </div>
                <div className="text-[10px] text-[var(--text-muted)]">
                  Target Slot: {inspectingTask.date}
                </div>
              </div>

              {/* Actual Box */}
              <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-2">
                <div className="text-[10px] uppercase font-bold tracking-wider text-[var(--accent-sage)]">
                  Actual Execution
                </div>
                <div>
                  <div className="text-xs text-[var(--text-muted)]">Actual Time:</div>
                  <div className="text-sm font-mono font-black text-[var(--text-primary)]">
                    {inspectingTask.actualStartTime || inspectingTask.scheduledTime || '09:00'} → {inspectingTask.actualEndTime || calculateEndTime(inspectingTask.actualStartTime || inspectingTask.scheduledTime || '09:00', inspectActualDuration)}
                  </div>
                </div>
                <div>
                  <div className="text-xs text-[var(--text-muted)]">Actual Duration:</div>
                  <div className="text-lg font-mono font-black text-[var(--accent-sage)]">
                    {inspectActualDuration}m
                  </div>
                </div>
                <div className="text-[10px] font-bold">
                  Variance: <span className={inspectActualDuration - (inspectingTask.estimatedDurationMinutes || 60) < 0 ? 'text-[var(--accent-sage)]' : inspectActualDuration - (inspectingTask.estimatedDurationMinutes || 60) > 0 ? 'text-[var(--accent-amber)]' : 'text-blue-500'}>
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
              <label className="text-[11px] font-bold text-[var(--text-secondary)] flex items-center justify-between">
                <span>Adjust Actual Duration:</span>
                <span className="font-mono text-[var(--text-primary)] font-bold">{inspectActualDuration} minutes</span>
              </label>
              <div className="flex items-center gap-1.5 mt-1.5 flex-wrap">
                {[15, 25, 30, 45, 60, 90, 120].map(mins => (
                  <button
                    key={mins}
                    type="button"
                    onClick={() => setInspectActualDuration(mins)}
                    className={`px-3 py-1.5 min-h-[32px] rounded-xl text-xs font-mono font-bold transition-all ${
                      inspectActualDuration === mins
                        ? 'bg-[var(--accent-sage)] text-white shadow-xs'
                        : 'bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] text-[var(--text-secondary)] border border-[var(--border-subtle)]'
                    }`}
                  >
                    {mins}m
                  </button>
                ))}
              </div>
            </div>

            {/* 7 Outcomes Selector */}
            <div>
              <label className="text-[11px] font-bold text-[var(--text-secondary)] mb-1.5 block">
                Execution Outcome (7 Distinct States):
              </label>
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-1.5">
                {[
                  { id: 'completed', label: 'Completed', icon: '🏆', color: 'border-[var(--accent-sage)]/40 text-[var(--accent-sage)]' },
                  { id: 'overran', label: 'Overran', icon: '⏱️', color: 'border-[var(--accent-amber)]/40 text-[var(--accent-amber)]' },
                  { id: 'partly_done', label: 'Partly Done', icon: '⏳', color: 'border-yellow-600/40 text-yellow-700' },
                  { id: 'replaced', label: 'Replaced', icon: '🔀', color: 'border-purple-500/40 text-purple-700' },
                  { id: 'blocked', label: 'Blocked', icon: '🛑', color: 'border-red-500/40 text-red-600' },
                  { id: 'postponed', label: 'Postponed', icon: '⏩', color: 'border-sky-500/40 text-sky-700' },
                  { id: 'abandoned', label: 'Abandoned', icon: '❌', color: 'border-stone-500/40 text-stone-600' }
                ].map(opt => (
                  <button
                    key={opt.id}
                    type="button"
                    onClick={() => setInspectOutcome(opt.id as TimeBlockExecutionOutcome)}
                    className={`p-2.5 rounded-xl border text-xs font-bold flex items-center gap-1.5 transition-all text-left min-h-[38px] ${
                      inspectOutcome === opt.id
                        ? 'bg-[var(--accent-sage)] text-white border-[var(--accent-sage)] shadow-xs'
                        : `bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] ${opt.color}`
                    }`}
                  >
                    <span>{opt.icon}</span>
                    <span className="truncate">{opt.label}</span>
                  </button>
                ))}
              </div>
            </div>

            {/* Conditional input if replaced */}
            {inspectOutcome === 'replaced' && (
              <div>
                <label className="text-[11px] font-bold text-[var(--text-secondary)]">Replaced By (What was done instead?):</label>
                <input
                  type="text"
                  value={inspectReplacedBy}
                  onChange={e => setInspectReplacedBy(e.target.value)}
                  placeholder="e.g. Urgent client bug fix"
                  className="w-full mt-1 py-2 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-none min-h-[38px]"
                />
              </div>
            )}

            {/* Conditional input if blocked */}
            {inspectOutcome === 'blocked' && (
              <div>
                <label className="text-[11px] font-bold text-[var(--text-secondary)]">Blocked By (Cause of blockage):</label>
                <input
                  type="text"
                  value={inspectBlockedBy}
                  onChange={e => setInspectBlockedBy(e.target.value)}
                  placeholder="e.g. Waiting on API credentials"
                  className="w-full mt-1 py-2 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-none min-h-[38px]"
                />
              </div>
            )}

            {/* Execution Notes */}
            <div>
              <label className="text-[11px] font-bold text-[var(--text-secondary)]">
                Execution Notes & Observations:
              </label>
              <textarea
                value={inspectNotes}
                onChange={e => setInspectNotes(e.target.value)}
                placeholder="Add factual context, obstacles, or insights about how this block went..."
                rows={2}
                className="w-full mt-1 py-2 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-none focus:border-[var(--accent-sage)]"
              />
            </div>

            {/* Modal Actions */}
            <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--border-subtle)]">
              <button
                type="button"
                onClick={() => setInspectingTask(null)}
                className="px-3.5 py-2 min-h-[38px] rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] text-xs font-bold text-[var(--text-secondary)] border border-[var(--border-subtle)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleSaveInspectorOutcome}
                className="px-4 py-2 min-h-[38px] rounded-xl bg-[var(--accent-sage)] text-xs font-black text-white hover:opacity-90 flex items-center gap-1.5 shadow-xs active:scale-95 transition-all"
              >
                <CheckCircle2 className="w-4 h-4" />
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
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs animate-fade-in">
          <div className="w-full max-w-xl max-h-[90vh] overflow-y-auto rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] p-5 shadow-2xl flex flex-col gap-4">
            <div className="flex items-start justify-between">
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-xl bg-amber-500/15 text-amber-600 dark:text-amber-400 flex items-center justify-center font-bold text-lg">
                  ✂️
                </div>
                <div>
                  <h3 className="text-sm font-black text-[var(--text-primary)]">
                    Split Consecutive Time Blocks
                  </h3>
                  <p className="text-[11px] text-[var(--text-muted)]">
                    Divide a period into independently tracked blocks with consecutive recalculation
                  </p>
                </div>
              </div>
              <button
                onClick={() => setIsConsecutiveSplitOpen(false)}
                className="p-1 rounded-xl hover:bg-[var(--surface-card-warm)] text-[var(--text-muted)] hover:text-[var(--text-primary)]"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {/* Range Start Time */}
            <div className="p-3.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col sm:flex-row sm:items-center justify-between gap-2.5">
              <div>
                <label className="text-xs font-bold text-[var(--text-primary)] block">
                  Series Start Time:
                </label>
                <p className="text-[10px] text-[var(--text-muted)]">
                  Subsequent blocks will automatically start when the prior block ends
                </p>
              </div>
              <input
                type="time"
                value={splitRangeStartTime}
                onChange={e => setSplitRangeStartTime(e.target.value)}
                className="py-1.5 px-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] font-mono font-bold text-xs text-[var(--text-primary)] min-h-[38px] outline-none"
              />
            </div>

            {/* Consecutive Segments List */}
            <div className="flex flex-col gap-2.5">
              <div className="flex items-center justify-between px-1">
                <span className="text-xs font-bold text-[var(--text-secondary)] uppercase tracking-wider">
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
                        category: 'deep_work',
                        hardAlarmEnabled: false
                      }
                    ]);
                  }}
                  className="px-2.5 py-1 rounded-xl bg-[var(--accent-amber-light)] text-[var(--accent-amber)] hover:opacity-90 font-bold text-[11px] flex items-center gap-1 border border-[var(--accent-amber)]/25"
                >
                  <Plus className="w-3.5 h-3.5" />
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
                      className="p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-2.5"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <div className="flex items-center gap-2">
                          <span className="w-6 h-6 rounded-lg bg-[var(--accent-amber)] text-white text-xs font-bold flex items-center justify-center">
                            {idx + 1}
                          </span>
                          <span className="text-xs font-mono font-bold text-[var(--text-primary)]">
                            {segStart} – {segEnd} ({segment.durationMinutes}m)
                          </span>
                        </div>

                        {splitSegments.length > 1 && (
                          <button
                            type="button"
                            onClick={() => {
                              setSplitSegments(prev => prev.filter((_, i) => i !== idx));
                            }}
                            className="p-1 rounded-lg hover:bg-red-50 text-[var(--text-muted)] hover:text-red-500"
                            title="Remove this segment"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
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
                          className="py-1.5 px-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-none min-h-[36px]"
                        />

                        <select
                          value={segment.category}
                          onChange={e => {
                            const cat = e.target.value;
                            setSplitSegments(prev =>
                              prev.map((s, i) => (i === idx ? { ...s, category: cat } : s))
                            );
                          }}
                          className="py-1.5 px-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-none min-h-[36px]"
                        >
                          {state.categories.map(c => (
                            <option key={c.id} value={c.id}>
                              {c.icon} {c.name}
                            </option>
                          ))}
                        </select>
                      </div>

                      {/* Duration and Hard Alarm row */}
                      <div className="flex flex-wrap items-center justify-between gap-2 pt-1 border-t border-[var(--border-subtle)]">
                        <div className="flex items-center gap-1 flex-wrap">
                          <span className="text-[10px] text-[var(--text-muted)]">Duration:</span>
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
                              className={`px-2 py-0.5 rounded-md text-[10px] font-mono transition-all ${
                                segment.durationMinutes === mins
                                  ? 'bg-[var(--accent-amber)] text-white font-bold'
                                  : 'bg-[var(--surface-card)] text-[var(--text-secondary)] border border-[var(--border-subtle)]'
                              }`}
                            >
                              {mins}m
                            </button>
                          ))}
                        </div>

                        <label className="flex items-center gap-1.5 cursor-pointer text-[10px] font-bold text-[var(--text-secondary)] select-none">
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
                            className="rounded border-[var(--border-subtle)] accent-[var(--accent-coral)]"
                          />
                          <span>🚨 Hard Alarm</span>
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
                <div className="p-3 rounded-2xl bg-amber-500/10 border border-amber-500/25 flex items-center justify-between text-xs">
                  <span className="font-bold text-amber-800 dark:text-amber-300">
                    Series Total: {splitSegments.length} blocks • {totalMins} mins
                  </span>
                  <span className="font-mono font-bold text-amber-900 dark:text-amber-200">
                    {splitRangeStartTime} → {finalEnd}
                  </span>
                </div>
              );
            })()}

            {/* Actions */}
            <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--border-subtle)]">
              <button
                type="button"
                onClick={() => setIsConsecutiveSplitOpen(false)}
                className="px-4 py-2 min-h-[38px] rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] text-xs font-bold text-[var(--text-secondary)] border border-[var(--border-subtle)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleSaveConsecutiveSeries}
                className="px-5 py-2 min-h-[38px] rounded-xl bg-[var(--accent-amber)] hover:opacity-95 text-white font-black text-xs shadow-xs active:scale-95 transition-all flex items-center gap-1.5"
              >
                <CheckCircle2 className="w-4 h-4" />
                <span>Create {splitSegments.length} Consecutive Blocks</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* === MODAL 2: MANDATORY END-OF-BLOCK CHECK-IN (Per Spec Priority 1) === */}
      {checkInModalTask && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs animate-fade-in">
          <div className="w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] p-5 shadow-2xl flex flex-col gap-4">
            <div className="flex items-start justify-between">
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] flex items-center justify-center font-bold text-lg">
                  🔔
                </div>
                <div>
                  <h3 className="text-sm font-black text-[var(--text-primary)]">
                    End-of-Block Check-In
                  </h3>
                  <p className="text-[11px] text-[var(--text-muted)]">
                    Mandatory accountability log for scheduled block
                  </p>
                </div>
              </div>
              <button
                onClick={() => setCheckInModalTask(null)}
                className="p-1 rounded-xl hover:bg-[var(--surface-card-warm)] text-[var(--text-muted)] hover:text-[var(--text-primary)]"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {/* === SECTION 1: WHAT I PLANNED (Read-Only) === */}
            <div className="p-4 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-2">
              <div className="flex items-center justify-between">
                <span className="text-[10px] font-black uppercase tracking-wider text-[var(--text-muted)] flex items-center gap-1">
                  <span>📋</span> What I Planned
                </span>
                {(() => {
                  const plannedTag = getCategoryTag(checkInModalTask.category);
                  return (
                    <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-secondary)]">
                      {plannedTag?.icon} {plannedTag?.name}
                    </span>
                  );
                })()}
              </div>

              <span className="text-sm font-black text-[var(--text-primary)]">
                {checkInModalTask.title}
              </span>

              <div className="flex flex-wrap items-center gap-2 text-[11px] font-mono text-[var(--text-secondary)] pt-1 border-t border-[var(--border-subtle)]/60">
                <span className="font-bold text-[var(--text-primary)]">
                  {checkInModalTask.scheduledTime || 'Unscheduled'} – {checkInModalTask.plannedEndTime || calculateEndTime(checkInModalTask.scheduledTime, checkInModalTask.estimatedDurationMinutes)}
                </span>
                <span>•</span>
                <span>Planned: {checkInModalTask.estimatedDurationMinutes}m</span>
                {checkInModalTask.orderInSeries && (
                  <>
                    <span>•</span>
                    <span className="text-amber-600 dark:text-amber-400 font-bold">
                      Block {checkInModalTask.orderInSeries} of {checkInModalTask.seriesTotalBlocks}
                    </span>
                  </>
                )}
              </div>

              {checkInModalTask.notes && (
                <div className="text-[11px] text-[var(--text-muted)] italic pt-1">
                  "{checkInModalTask.notes}"
                </div>
              )}
            </div>

            {/* === SECTION 2: WHAT I ACTUALLY DID (Editable) === */}
            <div className="flex flex-col gap-3.5">
              <div className="flex items-center justify-between">
                <span className="text-[11px] font-black uppercase tracking-wider text-[var(--accent-sage)] flex items-center gap-1">
                  <span>✍️</span> What I Actually Did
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
                className="w-full py-2.5 px-3 rounded-2xl bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 hover:bg-emerald-500 hover:text-white border border-emerald-500/30 text-xs font-black flex items-center justify-center gap-2 transition-all active:scale-[0.98]"
              >
                <span>⚡</span>
                <span>Same as planned (1-tap complete)</span>
              </button>

              {/* 7 Outcomes */}
              <div>
                <label className="text-[11px] font-bold text-[var(--text-secondary)] mb-1.5 block">
                  Execution Outcome:
                </label>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-1.5">
                  {[
                    { id: 'completed', label: 'Completed', icon: '🏆' },
                    { id: 'overran', label: 'Overran', icon: '⏱️' },
                    { id: 'partly_done', label: 'Partly Done', icon: '⏳' },
                    { id: 'replaced', label: 'Replaced', icon: '🔀' },
                    { id: 'blocked', label: 'Blocked', icon: '🛑' },
                    { id: 'postponed', label: 'Postponed', icon: '⏩' },
                    { id: 'abandoned', label: 'Abandoned', icon: '❌' }
                  ].map(opt => (
                    <button
                      key={opt.id}
                      type="button"
                      onClick={() => setCheckInOutcome(opt.id as TimeBlockExecutionOutcome)}
                      className={`p-2 rounded-xl border text-xs font-bold flex items-center gap-1.5 transition-all text-left min-h-[36px] ${
                        checkInOutcome === opt.id
                          ? 'bg-[var(--accent-sage)] text-white border-[var(--accent-sage)] shadow-xs'
                          : 'bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] text-[var(--text-secondary)] border-[var(--border-subtle)]'
                      }`}
                    >
                      <span>{opt.icon}</span>
                      <span className="truncate">{opt.label}</span>
                    </button>
                  ))}
                </div>
              </div>

              {/* Actual Activity Title */}
              <div>
                <label className="text-[11px] font-bold text-[var(--text-secondary)] block">
                  Actual Activity:
                </label>
                <input
                  type="text"
                  value={checkInActualActivity}
                  onChange={e => setCheckInActualActivity(e.target.value)}
                  placeholder="e.g. Worked through core authentication bug"
                  className="w-full mt-1 py-2 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-none min-h-[38px] focus:border-[var(--accent-sage)]"
                />
              </div>

              {/* Actual Category with Inline Custom Category Creator */}
              <div className="flex flex-col gap-1.5">
                <div className="flex items-center justify-between">
                  <label className="text-[11px] font-bold text-[var(--text-secondary)]">Actual Category</label>
                  <button
                    type="button"
                    onClick={() => setIsCheckInAddingCategory(!isCheckInAddingCategory)}
                    className="text-[10px] font-bold text-[#E5A93C] hover:underline"
                  >
                    {isCheckInAddingCategory ? '− Cancel' : '+ New Category'}
                  </button>
                </div>

                {isCheckInAddingCategory ? (
                  <div className="p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[#E5A93C]/40 flex flex-col gap-2">
                    <span className="text-[10px] font-bold text-[#E5A93C] uppercase tracking-wider">
                      Add New Category Tag
                    </span>
                    <div className="flex gap-2">
                      <input
                        type="text"
                        placeholder="Category name..."
                        value={checkInNewCatName}
                        onChange={e => setCheckInNewCatName(e.target.value)}
                        className="flex-1 py-1 px-2.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-none"
                      />
                      <select
                        value={checkInNewCatIcon}
                        onChange={e => setCheckInNewCatIcon(e.target.value)}
                        className="py-1 px-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)]"
                      >
                        {['🏷️', '🎯', '🚀', '📚', '💡', '🧘', '🎨', '💼', '⚡', '🌿'].map(ic => (
                          <option key={ic} value={ic}>{ic}</option>
                        ))}
                      </select>
                    </div>
                    <button
                      type="button"
                      onClick={handleCheckInCreateCategoryInline}
                      className="py-1 px-3 rounded-xl bg-[#E5A93C] text-black text-xs font-bold self-end"
                    >
                      Save & Apply
                    </button>
                  </div>
                ) : (
                  <select
                    value={checkInActualCategory}
                    onChange={e => setCheckInActualCategory(e.target.value)}
                    className="w-full py-2 px-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-none"
                  >
                    {state.categories.map(c => (
                      <option key={c.id} value={c.id}>
                        {c.icon} {c.name} {c.isCustom ? '★' : ''}
                      </option>
                    ))}
                  </select>
                )}
              </div>

              {/* Actual Duration & Variance Display */}
              <div>
                <div className="flex items-center justify-between mb-1.5">
                  <label className="text-[11px] font-bold text-[var(--text-secondary)]">
                    Actual Time Spent:
                  </label>
                  {(() => {
                    const diff = checkInActualMinutes - checkInModalTask.estimatedDurationMinutes;
                    return (
                      <div className="flex items-center gap-1.5 text-xs font-mono font-bold">
                        <span className="text-[var(--text-primary)]">{checkInActualMinutes} mins</span>
                        <span className={`px-2 py-0.5 rounded-md text-[10px] ${
                          diff === 0
                            ? 'bg-emerald-500/15 text-emerald-600 dark:text-emerald-400'
                            : diff > 0
                            ? 'bg-amber-500/15 text-amber-600 dark:text-amber-400'
                            : 'bg-sky-500/15 text-sky-600 dark:text-sky-400'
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
                    className="px-2.5 py-1 rounded-xl text-xs font-mono font-black bg-[var(--surface-card-warm)] text-[var(--text-secondary)] border border-[var(--border-subtle)] hover:text-[var(--text-primary)]"
                  >
                    −5m
                  </button>
                  <button
                    type="button"
                    onClick={() => setCheckInActualMinutes(checkInActualMinutes + 5)}
                    className="px-2.5 py-1 rounded-xl text-xs font-mono font-black bg-[var(--surface-card-warm)] text-[var(--text-secondary)] border border-[var(--border-subtle)] hover:text-[var(--text-primary)]"
                  >
                    +5m
                  </button>
                  {[5, 10, 15, 20, 25, 30, 45, 60, 90, 120].map(m => (
                    <button
                      key={m}
                      type="button"
                      onClick={() => setCheckInActualMinutes(m)}
                      className={`px-2 py-1 rounded-xl text-xs font-mono font-bold transition-all ${
                        checkInActualMinutes === m
                          ? 'bg-[var(--accent-sage)] text-white shadow-xs'
                          : 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)] border border-[var(--border-subtle)]'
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
                  <label className="text-[11px] font-bold text-amber-700 dark:text-amber-400 block">
                    Obstacle / Context Reason:
                  </label>
                  <input
                    type="text"
                    value={checkInContextReason}
                    onChange={e => setCheckInContextReason(e.target.value)}
                    placeholder="e.g. Interrupted by urgent phone call, low focus"
                    className="w-full mt-1 py-2 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-amber-500/30 text-xs text-[var(--text-primary)] outline-none min-h-[38px]"
                  />
                </div>
              )}

              {/* Scope 2 Actual Notes */}
              <div>
                <label className="text-[11px] font-bold text-[var(--text-secondary)] block">
                  Actual Execution Notes (Scope 2: Independent from planned notes):
                </label>
                <textarea
                  value={checkInNotes}
                  onChange={e => setCheckInNotes(e.target.value)}
                  placeholder="Observations, lessons, or thoughts strictly regarding this specific block's execution..."
                  rows={2}
                  className="w-full mt-1 py-2 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-none focus:border-[var(--accent-sage)]"
                />
              </div>
            </div>

            {/* Actions */}
            <div className="flex items-center justify-between gap-2 pt-2 border-t border-[var(--border-subtle)]">
              {checkInOutcome !== 'completed' ? (
                <button
                  type="button"
                  onClick={() => {
                    setFrictionTargetTask(checkInModalTask);
                    setIsFrictionModalOpen(true);
                  }}
                  className="px-3 py-2 min-h-[38px] rounded-xl bg-[var(--accent-coral-light)] text-[var(--accent-coral)] border border-[var(--accent-coral)]/30 text-xs font-bold flex items-center gap-1.5 hover:opacity-90 active:scale-95 transition-all"
                >
                  <span>🪵</span>
                  <span>Log Friction</span>
                </button>
              ) : <div />}

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => setCheckInModalTask(null)}
                  className="px-3.5 py-2 min-h-[38px] rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] text-xs font-bold text-[var(--text-secondary)] border border-[var(--border-subtle)]"
                >
                  Cancel
                </button>
                <button
                  type="button"
                  onClick={handleSaveBlockCheckIn}
                  className="px-4 py-2 min-h-[38px] rounded-xl bg-[var(--accent-sage)] text-xs font-black text-white hover:opacity-90 flex items-center gap-1.5 shadow-xs active:scale-95 transition-all"
                >
                  <CheckCircle2 className="w-4 h-4" />
                  <span>Save Accountability Check-In</span>
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* === MODAL 3: LOG UNPLANNED TIME (Per Spec Priority 1) === */}
      {isUnplannedModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs animate-fade-in">
          <div className="w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] p-5 shadow-2xl flex flex-col gap-4">
            <div className="flex items-start justify-between">
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-xl bg-purple-500/15 text-purple-600 dark:text-purple-400 flex items-center justify-center font-bold text-lg">
                  ⚡
                </div>
                <div>
                  <h3 className="text-sm font-black text-[var(--text-primary)]">
                    Log Unplanned Time
                  </h3>
                  <p className="text-[11px] text-[var(--text-muted)]">
                    Retrospectively track unplanned activities side-by-side with your planned day
                  </p>
                </div>
              </div>
              <button
                onClick={() => setIsUnplannedModalOpen(false)}
                className="p-1 rounded-xl hover:bg-[var(--surface-card-warm)] text-[var(--text-muted)] hover:text-[var(--text-primary)]"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {/* Title & Category */}
            <div className="flex flex-col gap-2.5">
              <div>
                <label className="text-[11px] font-bold text-[var(--text-secondary)] block">
                  Activity Title:
                </label>
                <input
                  type="text"
                  value={unplannedTitle}
                  onChange={e => setUnplannedTitle(e.target.value)}
                  placeholder="e.g. Unscheduled client emergency call"
                  className="w-full mt-1 py-2 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-none min-h-[38px]"
                />
              </div>

              <div>
                <label className="text-[11px] font-bold text-[var(--text-secondary)] block">
                  Category:
                </label>
                <select
                  value={unplannedCategory}
                  onChange={e => setUnplannedCategory(e.target.value)}
                  className="w-full mt-1 py-2 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-none min-h-[38px]"
                >
                  {state.categories.map(c => (
                    <option key={c.id} value={c.id}>
                      {c.icon} {c.name}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            {/* Start and End Times */}
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="text-[11px] font-bold text-[var(--text-secondary)] block">
                  Start Time:
                </label>
                <input
                  type="time"
                  value={unplannedStartTime}
                  onChange={e => setUnplannedStartTime(e.target.value)}
                  className="w-full mt-1 py-1.5 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] font-mono font-bold text-xs text-[var(--text-primary)] outline-none min-h-[38px]"
                />
              </div>

              <div>
                <label className="text-[11px] font-bold text-[var(--text-secondary)] block">
                  End Time:
                </label>
                <input
                  type="time"
                  value={unplannedEndTime}
                  onChange={e => setUnplannedEndTime(e.target.value)}
                  className="w-full mt-1 py-1.5 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] font-mono font-bold text-xs text-[var(--text-primary)] outline-none min-h-[38px]"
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
                  <div className="p-3 rounded-2xl bg-amber-500/10 border border-amber-500/30 text-[11px] text-amber-800 dark:text-amber-300 flex items-start gap-2">
                    <span className="shrink-0 mt-0.5">⚠️</span>
                    <div>
                      <span className="font-bold">Schedule Overlap Detected:</span>
                      <p className="mt-0.5">{conflict.conflictDetails}</p>
                      <p className="text-[10px] text-[var(--text-muted)] mt-1">
                        BloomQuest logs this side-by-side without double-counting your planned hours.
                      </p>
                    </div>
                  </div>
                );
              }
              return (
                <div className="p-2.5 rounded-2xl bg-green-500/10 border border-green-500/25 text-[11px] text-green-700 dark:text-green-400 flex items-center gap-1.5">
                  <span>✓</span>
                  <span>No conflict with existing planned schedule blocks.</span>
                </div>
              );
            })()}

            {/* Unplanned Notes */}
            <div>
              <label className="text-[11px] font-bold text-[var(--text-secondary)] block">
                Unplanned Time Notes & Context:
              </label>
              <textarea
                value={unplannedNotes}
                onChange={e => setUnplannedNotes(e.target.value)}
                placeholder="What prompted this unplanned work? How should this be budgeted in the future?"
                rows={2}
                className="w-full mt-1 py-2 px-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] outline-none focus:border-[var(--accent-sage)]"
              />
            </div>

            {/* Actions */}
            <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--border-subtle)]">
              <button
                type="button"
                onClick={() => setIsUnplannedModalOpen(false)}
                className="px-3.5 py-2 min-h-[38px] rounded-xl bg-[var(--surface-card-warm)] hover:bg-[var(--border-subtle)] text-xs font-bold text-[var(--text-secondary)] border border-[var(--border-subtle)]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleSaveUnplannedTime}
                className="px-4 py-2 min-h-[38px] rounded-xl bg-purple-600 hover:bg-purple-700 text-xs font-black text-white flex items-center gap-1.5 shadow-xs active:scale-95 transition-all"
              >
                <CheckCircle2 className="w-4 h-4" />
                <span>Save Unplanned Time Log</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Mindful Friction Logging Modal */}
      <FrictionLogModal
        isOpen={isFrictionModalOpen}
        onClose={() => {
          setIsFrictionModalOpen(false);
          setFrictionTargetTask(null);
        }}
        taskId={frictionTargetTask?.id}
        timeBlockId={frictionTargetTask?.id}
        initialReason={frictionTargetTask?.outcome === 'blocked' ? 'environment_distraction' : 'other'}
      />
    </div>
  );
};
