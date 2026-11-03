import React, { useState, useEffect, useMemo, useRef } from 'react';
import {
  TimeBlockTask,
  CategoryTag,
  DayShutdownReport,
  TimeBlockingState,
  TimeBlockingSettings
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
  syncTimeBlockingFromAppState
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
  Zap
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import {
  findTimelineGaps,
  findNextFreeSlot,
  getEnergyBadge
} from '../../utils/dayTimelineHelpers';

type MainViewTab = 'hourly' | 'calendar' | 'heatmap' | 'categories';
type CalendarSubView = 'day' | '3day' | 'week' | 'month' | 'schedule';

export const TimeBlockingView: React.FC = () => {
  const {
    state: appState,
    setState: setAppState,
    awardXp,
    awardCoins,
    showToast,
    openQuickAdd
  } = useApp();

  const [state, setState] = useState<TimeBlockingState>(() => loadTimeBlockingState(appState));
  const [selectedDate, setSelectedDate] = useState<string>(getTodayStr());
  const [activeTab, setActiveTab] = useState<MainViewTab>('hourly');
  const [calendarSubView, setCalendarSubView] = useState<CalendarSubView>('week');
  const [isTaskDrawerOpen, setIsTaskDrawerOpen] = useState<boolean>(true);
  const [isScheduleSettingsOpen, setIsScheduleSettingsOpen] = useState<boolean>(false);
  const [isTagModalOpen, setIsTagModalOpen] = useState<boolean>(false);
  const [isShutdownModalOpen, setIsShutdownModalOpen] = useState<boolean>(false);
  const [isNewTaskModalOpen, setIsNewTaskModalOpen] = useState<boolean>(false);
  const [isEditCustomTimeOpen, setIsEditCustomTimeOpen] = useState<boolean>(false);

  // Task being edited in the custom time modal
  const [editingTask, setEditingTask] = useState<TimeBlockTask | null>(null);
  const [editTaskTitle, setEditTaskTitle] = useState('');
  const [editTaskStartTime, setEditTaskStartTime] = useState('09:00');
  const [editTaskDuration, setEditTaskDuration] = useState<number>(30);
  const [editTaskCategory, setEditTaskCategory] = useState('deep-work');

  // New task form state
  const [newTaskTitle, setNewTaskTitle] = useState('');
  const [newTaskCategory, setNewTaskCategory] = useState('deep-work');
  const [newTaskDuration, setNewTaskDuration] = useState<number>(30);
  const [newTaskSlot, setNewTaskSlot] = useState<string>('09:00');
  const [newTaskDate, setNewTaskDate] = useState<string>(selectedDate);
  const [draggedTaskId, setDraggedTaskId] = useState<string | null>(null);

  // New custom category form
  const [newCatName, setNewCatName] = useState('');
  const [newCatIcon, setNewCatIcon] = useState('✨');
  const [newCatColor, setNewCatColor] = useState('#87A96B');

  // Assign slot modal for mobile
  const [assigningTask, setAssigningTask] = useState<TimeBlockTask | null>(null);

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

  // Auto-save on state change to both legacy localStorage and AppContext state
  useEffect(() => {
    saveTimeBlockingState(state);
    setAppState(prev => syncTimeBlockingToAppState(state.tasks, prev));
  }, [state, setAppState]);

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

  // Tasks for current selected date
  const selectedDateTasks = useMemo(() => {
    return state.tasks.filter(t => t.date === selectedDate);
  }, [state.tasks, selectedDate]);

  // Tasks scheduled on timeline
  const timelineTasks = useMemo(() => {
    return selectedDateTasks.filter(t => t.inTimeline);
  }, [selectedDateTasks]);

  // Unscheduled tasks for task pool
  const poolTasks = useMemo(() => {
    return selectedDateTasks.filter(t => !t.inTimeline);
  }, [selectedDateTasks]);

  // Group timeline tasks by scheduled hourly slot
  const tasksBySlot = useMemo(() => {
    const map: Record<string, TimeBlockTask[]> = {};
    dynamicHourlySlots.forEach(slot => {
      map[slot] = [];
    });
    timelineTasks.forEach(task => {
      // Find matching slot or closest hour slot
      const taskHour = (task.scheduledTime || '09:00').split(':')[0] + ':00';
      const exactSlot = task.scheduledTime || '09:00';
      const targetSlot = map[exactSlot] ? exactSlot : map[taskHour] ? taskHour : dynamicHourlySlots[0];
      if (!map[targetSlot]) {
        map[targetSlot] = [];
      }
      map[targetSlot].push(task);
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

  // Helper: Get tasks for a specific date
  const getTasksForDate = (dateStr: string) => {
    return state.tasks.filter(t => t.date === dateStr && t.inTimeline);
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
          actualDurationMinutes: nextMins,
          estimatedDurationMinutes: nextMins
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
          actualDurationMinutes: exactMinutes,
          estimatedDurationMinutes: exactMinutes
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
    setIsEditCustomTimeOpen(true);
  };

  // Save custom time edits
  const handleSaveCustomTime = (e: React.FormEvent) => {
    e.preventDefault();
    if (!editingTask) return;
    soundManager.playChime('success');

    setState(prev => ({
      ...prev,
      tasks: prev.tasks.map(t => {
        if (t.id !== editingTask.id) return t;
        return {
          ...t,
          title: editTaskTitle.trim() || t.title,
          scheduledTime: editTaskStartTime,
          estimatedDurationMinutes: editTaskDuration,
          actualDurationMinutes: editTaskDuration,
          category: editTaskCategory,
          inTimeline: true
        };
      })
    }));

    setIsEditCustomTimeOpen(false);
    setEditingTask(null);
  };

  // Create new task
  const handleCreateTask = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newTaskTitle.trim()) return;
    soundManager.playChime('success');

    const newTask: TimeBlockTask = {
      id: `task_${Date.now()}`,
      title: newTaskTitle.trim(),
      category: newTaskCategory,
      estimatedDurationMinutes: newTaskDuration,
      actualDurationMinutes: newTaskDuration,
      scheduledTime: newTaskSlot,
      date: newTaskDate,
      completed: false,
      inTimeline: Boolean(newTaskSlot)
    };

    setState(prev => ({
      ...prev,
      tasks: [newTask, ...prev.tasks]
    }));

    setNewTaskTitle('');
    setIsNewTaskModalOpen(false);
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

  return (
    <div className="flex flex-col gap-4 w-full">
      {/* 1. Engine Top Header: Title, Date Stepper, View Switcher & Settings */}
      <div className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-lg light:bg-white light:border-[#E5E3DA] flex flex-col gap-3">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-2xl bg-[#2A5643] border border-[#3D7D62] text-white flex items-center justify-center text-lg shrink-0">
              ⏱️
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-base font-black text-[#F4F7F4] light:text-[#1C221E] tracking-tight">
                  Hourly Time Blocking & Visual Engine
                </h2>
                <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#2A5643] text-[#E8F3ED] font-bold">
                  Customizable Blocks
                </span>
              </div>
              <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
                Custom start/end times • Visual duration block fill • 100% Offline
              </p>
            </div>
          </div>

          {/* Date Stepper Controls */}
          <div className="flex items-center gap-1.5 self-start sm:self-auto bg-[#242D29] p-1 rounded-2xl border border-[#384A41] light:bg-[#F7F6F2] light:border-[#E5E3DA]">
            <button
              onClick={handleJumpToday}
              className="px-2.5 py-1 rounded-xl text-xs font-bold text-[#859A90] hover:text-white transition-colors"
            >
              Today
            </button>

            <button
              onClick={() => handleNavigateDate('prev')}
              className="p-1.5 rounded-xl hover:bg-[#384A41] text-[#859A90] hover:text-white transition-all active:scale-90"
              aria-label="Previous day"
            >
              <ChevronLeft className="w-4 h-4" />
            </button>

            <div className="flex items-center gap-1.5 px-2 text-xs font-mono font-bold text-[#F4F7F4] light:text-[#1C221E]">
              <CalendarIcon className="w-3.5 h-3.5 text-[#E5A93C]" />
              <span>{isToday ? 'Today' : selectedDate}</span>
            </div>

            <button
              onClick={() => handleNavigateDate('next')}
              className="p-1.5 rounded-xl hover:bg-[#384A41] text-[#859A90] hover:text-white transition-all active:scale-90"
              aria-label="Next day"
            >
              <ChevronRight className="w-4 h-4" />
            </button>
          </div>
        </div>

        {/* View Mode Switcher & Schedule Customizer */}
        <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-[#384A41]/40 light:border-[#E5E3DA]">
          <div className="flex items-center gap-1 bg-[#242D29] p-1 rounded-2xl border border-[#384A41] light:bg-[#F7F6F2] light:border-[#E5E3DA]">
            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('hourly');
              }}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all ${
                activeTab === 'hourly'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              📋 Hourly Blocks
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('calendar');
              }}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all ${
                activeTab === 'calendar'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              📅 Calendar Views
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('heatmap');
              }}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all ${
                activeTab === 'heatmap'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              📊 Heatmap
            </button>
          </div>

          <div className="flex items-center gap-1.5">
            {/* Customize Hours Button */}
            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsScheduleSettingsOpen(prev => !prev);
              }}
              className="px-2.5 py-1.5 rounded-xl bg-[#242D29] hover:bg-[#384A41] border border-[#384A41] text-[11px] font-bold text-[#859A90] hover:text-white flex items-center gap-1.5 transition-all light:bg-[#F7F6F2] light:border-[#E5E3DA]"
              title="Customize Active Hours Range"
            >
              <Settings className="w-3.5 h-3.5 text-[#E5A93C]" />
              <span>Customize Hours</span>
            </button>

            {/* Daily Shutdown Button */}
            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsShutdownModalOpen(true);
              }}
              className="px-2.5 py-1.5 rounded-xl bg-[#242D29] hover:bg-[#384A41] border border-[#384A41] text-[11px] font-bold text-[#E5A93C] flex items-center gap-1.5 transition-all light:bg-[#F7F6F2] light:border-[#E5E3DA]"
            >
              <Moon className="w-3.5 h-3.5" />
              <span>Shutdown</span>
            </button>

            {/* Add Task Button */}
            <button
              onClick={() => {
                soundManager.playChime('click');
                setNewTaskSlot('09:00');
                setNewTaskDate(selectedDate);
                setIsNewTaskModalOpen(true);
              }}
              className="px-3.5 py-1.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-xs font-black text-white flex items-center gap-1.5 shadow-md active:scale-95 transition-all"
            >
              <Plus className="w-3.5 h-3.5 stroke-[3]" />
              <span>Add Block</span>
            </button>
          </div>
        </div>

        {/* Customizable Active Hours Settings Bar (Collapsible) */}
        {isScheduleSettingsOpen && (
          <div className="p-3.5 rounded-2xl bg-[#242D29] border border-[#384A41] flex flex-wrap items-center justify-between gap-3 text-xs light:bg-[#F7F6F2] animate-slide-down">
            <div className="flex items-center gap-2">
              <span className="font-bold text-[#E5A93C]">Timeline Range:</span>
              <span className="text-[#859A90]">Start:</span>
              <select
                value={currentSettings.startHour}
                onChange={e =>
                  handleSaveScheduleSettings(
                    parseInt(e.target.value, 10),
                    currentSettings.endHour,
                    currentSettings.slotInterval
                  )
                }
                className="py-1 px-2 rounded-lg bg-[#1B211E] border border-[#384A41] text-xs text-white"
              >
                {[4, 5, 6, 7, 8, 9].map(h => (
                  <option key={h} value={h}>
                    {h}:00 AM
                  </option>
                ))}
              </select>

              <span className="text-[#859A90]">End:</span>
              <select
                value={currentSettings.endHour}
                onChange={e =>
                  handleSaveScheduleSettings(
                    currentSettings.startHour,
                    parseInt(e.target.value, 10),
                    currentSettings.slotInterval
                  )
                }
                className="py-1 px-2 rounded-lg bg-[#1B211E] border border-[#384A41] text-xs text-white"
              >
                {[20, 21, 22, 23].map(h => (
                  <option key={h} value={h}>
                    {h % 12 === 0 ? 12 : h % 12}:00 PM
                  </option>
                ))}
              </select>
            </div>

            <div className="flex items-center gap-2">
              <span className="text-[#859A90]">Slot Interval:</span>
              <div className="flex items-center bg-[#1B211E] p-0.5 rounded-lg border border-[#384A41]">
                <button
                  onClick={() =>
                    handleSaveScheduleSettings(
                      currentSettings.startHour,
                      currentSettings.endHour,
                      60
                    )
                  }
                  className={`px-2 py-0.5 rounded text-[11px] font-bold ${
                    currentSettings.slotInterval === 60 ? 'bg-[#3D7D62] text-white' : 'text-[#859A90]'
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
                  className={`px-2 py-0.5 rounded text-[11px] font-bold ${
                    currentSettings.slotInterval === 30 ? 'bg-[#3D7D62] text-white' : 'text-[#859A90]'
                  }`}
                >
                  30 min
                </button>
              </div>
            </div>
          </div>
        )}

        {/* 4-KPI Metric Strip */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 pt-2 border-t border-[#384A41]/40 light:border-[#E5E3DA]">
          <div className="p-2.5 rounded-2xl bg-[#242D29] border border-[#384A41]/60 light:bg-[#F7F6F2] light:border-[#E5E3DA]">
            <span className="text-[10px] text-[#859A90] light:text-[#5C655E] uppercase font-bold tracking-wider">
              Focus Score
            </span>
            <div className="text-base font-black font-mono text-[#E5A93C] mt-0.5">
              {metrics.focusScore}%
            </div>
            <div className="text-[10px] text-[#859A90]">Daily alignment</div>
          </div>

          <div className="p-2.5 rounded-2xl bg-[#242D29] border border-[#384A41]/60 light:bg-[#F7F6F2] light:border-[#E5E3DA]">
            <span className="text-[10px] text-[#859A90] light:text-[#5C655E] uppercase font-bold tracking-wider">
              Completed Hours
            </span>
            <div className="text-base font-black font-mono text-[#3D7D62] mt-0.5">
              {metrics.completedHours}h
            </div>
            <div className="text-[10px] text-[#859A90]">Of {metrics.estimatedHours}h scheduled</div>
          </div>

          <div className="p-2.5 rounded-2xl bg-[#242D29] border border-[#384A41]/60 light:bg-[#F7F6F2] light:border-[#E5E3DA]">
            <span className="text-[10px] text-[#859A90] light:text-[#5C655E] uppercase font-bold tracking-wider">
              Tasks Done
            </span>
            <div className="text-base font-black font-mono text-[#F4F7F4] light:text-[#1C221E] mt-0.5">
              {metrics.completedTasks}/{metrics.totalTasks}
            </div>
            <div className="text-[10px] text-[#859A90]">{metrics.unscheduledTasks} in pool</div>
          </div>

          <div className="p-2.5 rounded-2xl bg-[#242D29] border border-[#384A41]/60 light:bg-[#F7F6F2] light:border-[#E5E3DA] flex flex-col justify-between">
            <span className="text-[10px] text-[#859A90] light:text-[#5C655E] uppercase font-bold tracking-wider">
              Auto-Buffer (B1)
            </span>
            <div className="flex items-center justify-between mt-1">
              <span className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">
                {state.autoBufferEnabled ? '🛡️ Enabled' : 'Off'}
              </span>
              <button
                onClick={() =>
                  setState(prev => ({ ...prev, autoBufferEnabled: !prev.autoBufferEnabled }))
                }
                className={`w-8 h-4.5 rounded-full p-0.5 transition-colors ${
                  state.autoBufferEnabled ? 'bg-[#3D7D62]' : 'bg-[#384A41]'
                }`}
              >
                <div
                  className={`w-3.5 h-3.5 rounded-full bg-white transition-transform ${
                    state.autoBufferEnabled ? 'translate-x-3.5' : 'translate-x-0'
                  }`}
                />
              </button>
            </div>
          </div>
        </div>
      </div>

      {/* 2. TAB 1: THE PREVIOUS STYLE OF HOURLY TIME BLOCKING + CUSTOMIZABLE VISUAL BLOCKS */}
      {activeTab === 'hourly' && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
          {/* Left Column (2 Cols): Hourly Rows with Visual Block Spans */}
          <div className="lg:col-span-2 flex flex-col gap-2.5">
            <div className="flex items-center justify-between px-1">
              <div className="flex items-center gap-2">
                <span className="text-xs font-bold text-[#859A90] light:text-[#5C655E] uppercase tracking-wider">
                  Hourly Schedule ({timelineTasks.length} Scheduled)
                </span>
                <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#2A5643] text-[#E8F3ED] font-bold">
                  Visual Duration Bars
                </span>
              </div>

              <button
                onClick={() => setIsTaskDrawerOpen(prev => !prev)}
                className="lg:hidden text-[11px] font-bold text-[#3D7D62] flex items-center gap-1"
              >
                <Layers className="w-3.5 h-3.5" />
                <span>{isTaskDrawerOpen ? 'Hide Task Pool' : `Show Task Pool (${poolTasks.length})`}</span>
              </button>
            </div>

            {/* The Hourly Rows */}
            <div className="flex flex-col gap-2">
              {dynamicHourlySlots.map(slot => {
                const tasksInSlot = tasksBySlot[slot] || [];
                const isCurrent = isToday && currentSlotStr === slot;
                const nowMinutesInSlot = currentMinutes % 60;

                return (
                  <div
                    key={slot}
                    onDragOver={handleDragOver}
                    onDrop={e => handleDropOnSlot(e, slot, selectedDate)}
                    className={`p-3 rounded-2xl border transition-all ${
                      isCurrent
                        ? 'bg-[#2A5643]/20 border-[#3D7D62] ring-1 ring-[#3D7D62]/40 light:bg-[#E8F3ED]/40'
                        : tasksInSlot.length > 0
                        ? 'bg-[#1B211E] border-[#384A41] light:bg-white light:border-[#E5E3DA]'
                        : 'bg-[#1B211E]/50 border-[#384A41]/40 hover:border-[#384A41] light:bg-[#F7F6F2]/50 light:border-[#E5E3DA]/60'
                    }`}
                  >
                    {/* Slot Header */}
                    <div className="flex items-center justify-between mb-2">
                      <div className="flex items-center gap-2">
                        <span className="text-xs font-mono font-black text-[#F4F7F4] light:text-[#1C221E]">
                          {formatTimeSlotLabel(slot)}
                        </span>
                        {isCurrent && (
                          <span className="text-[9px] px-1.5 py-0.2 rounded-md bg-[#3D7D62] text-white font-black uppercase tracking-wider animate-pulse flex items-center gap-1">
                            <span className="w-1.5 h-1.5 rounded-full bg-white" />
                            <span>Active Slot</span>
                          </span>
                        )}
                      </div>

                      <div className="flex items-center gap-1.5">
                        <span className="text-[10px] text-[#859A90] light:text-[#5C655E]">
                          {tasksInSlot.length} task{tasksInSlot.length === 1 ? '' : 's'}
                        </span>
                        <button
                          onClick={() => {
                            soundManager.playChime('click');
                            setNewTaskSlot(slot);
                            setNewTaskDate(selectedDate);
                            setIsNewTaskModalOpen(true);
                          }}
                          className="w-7 h-7 rounded-lg bg-[#242D29] hover:bg-[#384A41] text-[#859A90] hover:text-white flex items-center justify-center transition-all light:bg-[#F7F6F2] light:border-[#E5E3DA]"
                          title="Add task in this slot"
                        >
                          <Plus className="w-3.5 h-3.5" />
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

                          return (
                            <div
                              key={task.id}
                              draggable
                              onDragStart={e => handleDragStart(e, task.id)}
                              className={`p-3 rounded-xl border flex flex-col gap-2 transition-all cursor-grab active:cursor-grabbing ${
                                task.completed
                                  ? 'bg-[#242D29]/50 border-[#3D7D62]/40 opacity-75 light:bg-[#E8F3ED]/30'
                                  : 'bg-[#242D29] border-[#384A41] hover:border-[#3D7D62] light:bg-[#F7F6F2] light:border-[#E5E3DA]'
                              }`}
                            >
                              {/* Top Row: Complete Checkbox, Tag, Title, Actions */}
                              <div className="flex items-center justify-between gap-2">
                                <div className="flex items-center gap-2.5 min-w-0 flex-1">
                                  <button
                                    onClick={() => handleToggleTaskCompletion(task)}
                                    className={`w-7 h-7 rounded-lg shrink-0 flex items-center justify-center transition-all active:scale-90 ${
                                      task.completed
                                        ? 'bg-[#3D7D62] text-white shadow-xs'
                                        : 'bg-[#1B211E] border border-[#384A41] text-transparent hover:border-[#3D7D62] light:bg-white light:border-[#E5E3DA]'
                                    }`}
                                    aria-label={task.completed ? 'Mark incomplete' : 'Mark complete'}
                                  >
                                    <Check className={`w-4 h-4 stroke-[3] ${task.completed ? 'text-white' : 'opacity-0'}`} />
                                  </button>

                                  <div className="min-w-0 flex-1">
                                    <div className="flex items-center gap-1.5 flex-wrap">
                                      <span
                                        className={`text-[9px] px-1.5 py-0.5 rounded-md border font-bold flex items-center gap-1 ${tag.colorClass}`}
                                      >
                                        <span>{tag.icon}</span>
                                        <span>{tag.name}</span>
                                      </span>

                                      <span className="text-[10px] font-mono font-bold text-[#E5A93C]">
                                        {startTime} → {endTime} ({duration}m)
                                      </span>
                                    </div>

                                    <div
                                      className={`text-xs font-bold mt-1 truncate ${
                                        task.completed
                                          ? 'line-through text-[#859A90] light:text-[#5C655E]'
                                          : 'text-[#F4F7F4] light:text-[#1C221E]'
                                      }`}
                                    >
                                      {task.title}
                                    </div>
                                  </div>
                                </div>

                                {/* Right Quick Action Controls */}
                                <div className="flex items-center gap-1 shrink-0">
                                  <button
                                    onClick={() => handleAdjustDuration(task.id, -15)}
                                    className="px-2 py-1 rounded-md bg-[#1B211E] hover:bg-[#384A41] text-[10px] font-mono text-[#859A90] hover:text-white transition-all light:bg-white light:border-[#E5E3DA]"
                                    title="Decrease duration by 15m"
                                  >
                                    -15m
                                  </button>
                                  <button
                                    onClick={() => handleAdjustDuration(task.id, 15)}
                                    className="px-2 py-1 rounded-md bg-[#1B211E] hover:bg-[#384A41] text-[10px] font-mono text-[#859A90] hover:text-white transition-all light:bg-white light:border-[#E5E3DA]"
                                    title="Increase duration by 15m"
                                  >
                                    +15m
                                  </button>

                                  <button
                                    onClick={() => openEditCustomTimeModal(task)}
                                    className="p-1.5 rounded-md bg-[#1B211E] hover:bg-[#384A41] text-[#E5A93C] hover:text-white transition-all light:bg-white light:border-[#E5E3DA]"
                                    title="Customize Exact Time & Duration"
                                  >
                                    <Edit3 className="w-3.5 h-3.5" />
                                  </button>

                                  <button
                                    onClick={() => handleSendToPool(task.id)}
                                    className="p-1.5 rounded-md bg-[#1B211E] hover:bg-[#384A41] text-[#859A90] hover:text-white transition-all light:bg-white light:border-[#E5E3DA]"
                                    title="Move back to Unscheduled Task Pool"
                                  >
                                    <RotateCcw className="w-3.5 h-3.5" />
                                  </button>

                                  <button
                                    onClick={() => handleDeleteTask(task.id)}
                                    className="p-1.5 rounded-md bg-[#1B211E] hover:bg-red-950/60 text-[#859A90] hover:text-red-400 transition-all light:bg-white light:border-[#E5E3DA]"
                                    title="Delete task"
                                  >
                                    <Trash2 className="w-3.5 h-3.5" />
                                  </button>
                                </div>
                              </div>

                              {/* === ACTUAL VISUAL TIME-BLOCK BAR === */}
                              <div className="pt-2 border-t border-[#384A41]/40 flex flex-col gap-1.5">
                                <div className="flex items-center justify-between text-[10px] font-mono">
                                  <div className="flex items-center gap-1.5">
                                    <span className="text-[#859A90]">Visual Block:</span>
                                    <span className="text-[#F4F7F4] font-bold">
                                      {duration} mins ({Math.round((duration / 60) * 100)}% of slot)
                                    </span>
                                  </div>
                                  {isCurrent && (
                                    <span className="text-red-400 font-bold animate-pulse flex items-center gap-1">
                                      <span className="w-1.5 h-1.5 rounded-full bg-red-400" />
                                      <span>{nowMinutesInSlot}m elapsed</span>
                                    </span>
                                  )}
                                </div>

                                {/* Proportional Timeline Track (with 15m, 30m, 45m guides) */}
                                <div className="relative w-full h-3.5 rounded-lg bg-[#1B211E] border border-[#384A41] overflow-hidden flex items-center">
                                  {/* Grid markers */}
                                  <div className="absolute inset-0 flex justify-between pointer-events-none px-1">
                                    <span className="w-px h-full bg-[#384A41]/50" style={{ left: '25%' }} />
                                    <span className="w-px h-full bg-[#384A41]/50" style={{ left: '50%' }} />
                                    <span className="w-px h-full bg-[#384A41]/50" style={{ left: '75%' }} />
                                  </div>

                                  {/* The Visual Block Colored Fill */}
                                  <div
                                    className={`h-full rounded-md transition-all duration-300 flex items-center justify-end pr-1 text-[9px] font-mono font-bold ${
                                      task.completed
                                        ? 'bg-[#3D7D62] text-white shadow-xs'
                                        : tag.colorClass.includes('emerald')
                                        ? 'bg-emerald-500/30 text-emerald-300 border-r-2 border-emerald-400'
                                        : tag.colorClass.includes('purple')
                                        ? 'bg-purple-500/30 text-purple-300 border-r-2 border-purple-400'
                                        : tag.colorClass.includes('amber')
                                        ? 'bg-amber-500/30 text-amber-300 border-r-2 border-amber-400'
                                        : tag.colorClass.includes('rose')
                                        ? 'bg-rose-500/30 text-rose-300 border-r-2 border-rose-400'
                                        : tag.colorClass.includes('indigo')
                                        ? 'bg-indigo-500/30 text-indigo-300 border-r-2 border-indigo-400'
                                        : tag.colorClass.includes('teal')
                                        ? 'bg-teal-500/30 text-teal-300 border-r-2 border-teal-400'
                                        : tag.colorClass.includes('pink')
                                        ? 'bg-pink-500/30 text-pink-300 border-r-2 border-pink-400'
                                        : 'bg-sky-500/30 text-sky-300 border-r-2 border-sky-400'
                                    }`}
                                    style={{ width: `${Math.min(100, Math.max(12, (duration / 60) * 100))}%` }}
                                  >
                                    <span className="opacity-90">{duration}m</span>
                                  </div>

                                  {/* Live Now indicator marker */}
                                  {isCurrent && (
                                    <div
                                      className="absolute top-0 bottom-0 w-1.5 bg-red-500 rounded-full shadow-sm animate-pulse z-10"
                                      style={{ left: `${Math.min(99, Math.max(1, (nowMinutesInSlot / 60) * 100))}%` }}
                                    />
                                  )}
                                </div>

                                {/* Preset Duration Chips for 1-Tap Adjustment */}
                                <div className="flex items-center justify-between text-[10px]">
                                  <div className="flex items-center gap-1 text-[#859A90]">
                                    <span>Stretch:</span>
                                    {[15, 30, 45, 60, 90].map(mins => (
                                      <button
                                        key={mins}
                                        onClick={() => handleSetDuration(task.id, mins)}
                                        className={`px-1.5 py-0.5 rounded font-mono transition-colors ${
                                          duration === mins
                                            ? 'bg-[#3D7D62] text-white font-bold'
                                            : 'bg-[#1B211E] hover:bg-[#384A41] text-[#859A90] hover:text-white'
                                        }`}
                                      >
                                        {mins}m
                                      </button>
                                    ))}
                                  </div>

                                  <button
                                    onClick={() => openEditCustomTimeModal(task)}
                                    className="text-[#E5A93C] hover:underline font-bold"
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
                      <div className="py-2.5 px-3 rounded-xl border border-dashed border-[#384A41]/40 text-center text-[11px] text-[#859A90]/60 light:text-[#5C655E]/60 flex items-center justify-center gap-2">
                        <span>Drag or drop task here to block {formatTimeSlotLabel(slot)}</span>
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          </div>

          {/* Right Column (1 Col): Unscheduled Task Pool / Brain Dump Drawer */}
          <div
            className={`flex flex-col gap-2.5 ${isTaskDrawerOpen ? 'block' : 'hidden lg:block'}`}
            onDragOver={handleDragOver}
            onDrop={handleDropOnPool}
          >
            <div className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-md light:bg-white light:border-[#E5E3DA] sticky top-4">
              <div className="flex items-center justify-between mb-3">
                <div className="flex items-center gap-2">
                  <span className="text-lg">📥</span>
                  <div>
                    <h3 className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E] uppercase tracking-wider">
                      Task Pool / Brain Dump
                    </h3>
                    <p className="text-[10px] text-[#859A90] light:text-[#5C655E]">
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
                  className="p-1.5 rounded-xl bg-[#242D29] hover:bg-[#384A41] text-[#E5A93C] transition-all light:bg-[#F7F6F2]"
                  title="Add brain dump task"
                >
                  <Plus className="w-4 h-4" />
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
                  className="flex-1 py-1.5 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#859A90] focus:border-[#3D7D62] outline-none light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                />
                <button
                  type="submit"
                  className="px-2.5 py-1.5 rounded-xl bg-[#3D7D62] text-white text-xs font-bold hover:bg-[#2D6A4F] transition-all shrink-0"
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
                        className={`p-2.5 rounded-2xl border transition-all cursor-grab active:cursor-grabbing ${
                          task.completed
                            ? 'bg-[#242D29]/40 border-[#3D7D62]/40 opacity-75 light:bg-[#E8F3ED]/30'
                            : 'bg-[#242D29] border-[#384A41] hover:border-[#3D7D62] light:bg-[#F7F6F2] light:border-[#E5E3DA]'
                        }`}
                      >
                        <div className="flex items-start justify-between gap-2">
                          <div className="flex items-start gap-2 min-w-0 flex-1">
                            <button
                              onClick={() => handleToggleTaskCompletion(task)}
                              className={`w-6 h-6 rounded-lg mt-0.5 shrink-0 flex items-center justify-center transition-all ${
                                task.completed
                                  ? 'bg-[#3D7D62] text-white'
                                  : 'bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA]'
                              }`}
                              title="Complete task (auto-logs to active slot)"
                            >
                              <Check className={`w-3.5 h-3.5 stroke-[3] ${task.completed ? 'text-white' : 'opacity-0'}`} />
                            </button>

                            <div className="min-w-0 flex-1">
                              <span
                                className={`text-[9px] px-1.5 py-0.2 rounded border font-bold inline-flex items-center gap-1 ${tag.colorClass}`}
                              >
                                <span>{tag.icon}</span>
                                <span>{tag.name}</span>
                              </span>
                              <div
                                className={`text-xs font-bold mt-1 break-words ${
                                  task.completed ? 'line-through text-[#859A90]' : 'text-[#F4F7F4] light:text-[#1C221E]'
                                }`}
                              >
                                {task.title}
                              </div>
                              <span className="text-[10px] text-[#859A90] font-mono">
                                ~{task.estimatedDurationMinutes}m
                              </span>
                            </div>
                          </div>

                          <button
                            onClick={() => handleDeleteTask(task.id)}
                            className="p-1 rounded-md text-[#859A90] hover:text-red-400 transition-all shrink-0"
                            title="Delete"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        </div>

                        {/* Mobile Tap-To-Assign Slot Selector */}
                        <div className="mt-2 pt-2 border-t border-[#384A41]/40 flex items-center justify-between">
                          <span className="text-[10px] text-[#859A90]">Schedule at:</span>
                          <button
                            onClick={() => {
                              soundManager.playChime('click');
                              setAssigningTask(task);
                            }}
                            className="px-2 py-0.5 rounded-lg bg-[#3D7D62]/20 hover:bg-[#3D7D62]/30 text-[#3D7D62] text-[10px] font-bold flex items-center gap-1"
                          >
                            <span>Pick Slot</span>
                            <ArrowRight className="w-3 h-3" />
                          </button>
                        </div>
                      </div>
                    );
                  })
                ) : (
                  <div className="py-8 text-center text-xs text-[#859A90]">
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

          {/* Week / 3-Day Multi-Column Grid */}
          {(calendarSubView === 'day' || calendarSubView === '3day' || calendarSubView === 'week') && (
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

              {/* Simple cards per day */}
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
                            <div className="font-semibold truncate">{t.title}</div>
                          </div>
                        );
                      })}
                    </div>
                  );
                })}
              </div>
            </div>
          )}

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

      {/* MODAL 2: Add New Task Form Modal */}
      {isNewTaskModalOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-xs flex items-center justify-center p-4">
          <form
            onSubmit={handleCreateTask}
            className="w-full max-w-sm rounded-3xl bg-[#1B211E] border border-[#384A41] p-5 text-[#F4F7F4] shadow-2xl animate-scale-up light:bg-white light:border-[#E5E3DA] light:text-[#1C221E] flex flex-col gap-3"
          >
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-black">
                {newTaskSlot ? `Schedule Block for ${formatTimeSlotLabel(newTaskSlot)}` : 'Add to Task Pool'}
              </h3>
              <button
                type="button"
                onClick={() => setIsNewTaskModalOpen(false)}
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
                value={newTaskTitle}
                onChange={e => setNewTaskTitle(e.target.value)}
                placeholder="What needs to get done?"
                className="w-full mt-1 py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none focus:border-[#3D7D62] light:bg-[#F7F6F2] light:text-[#1C221E]"
              />
            </div>

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="text-[11px] font-bold text-[#859A90]">Category</label>
                <select
                  value={newTaskCategory}
                  onChange={e => setNewTaskCategory(e.target.value)}
                  className="w-full mt-1 py-2 px-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none light:bg-[#F7F6F2] light:text-[#1C221E]"
                >
                  {state.categories.map(c => (
                    <option key={c.id} value={c.id}>
                      {c.icon} {c.name}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="text-[11px] font-bold text-[#859A90]">Duration</label>
                <select
                  value={newTaskDuration}
                  onChange={e => setNewTaskDuration(parseInt(e.target.value, 10))}
                  className="w-full mt-1 py-2 px-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none light:bg-[#F7F6F2] light:text-[#1C221E]"
                >
                  <option value={15}>15 mins</option>
                  <option value={30}>30 mins</option>
                  <option value={45}>45 mins</option>
                  <option value={60}>60 mins (1h)</option>
                  <option value={90}>90 mins</option>
                  <option value={120}>120 mins (2h)</option>
                </select>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="text-[11px] font-bold text-[#859A90]">Date</label>
                <input
                  type="date"
                  value={newTaskDate}
                  onChange={e => setNewTaskDate(e.target.value)}
                  className="w-full mt-1 py-1.5 px-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none light:bg-[#F7F6F2] light:text-[#1C221E]"
                />
              </div>

              <div>
                <label className="text-[11px] font-bold text-[#859A90]">Time Slot</label>
                <select
                  value={newTaskSlot}
                  onChange={e => setNewTaskSlot(e.target.value)}
                  className="w-full mt-1 py-2 px-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none light:bg-[#F7F6F2] light:text-[#1C221E]"
                >
                  <option value="">Unscheduled Pool</option>
                  {dynamicHourlySlots.map(slot => (
                    <option key={slot} value={slot}>
                      {formatTimeSlotLabel(slot)}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div className="flex items-center justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setIsNewTaskModalOpen(false)}
                className="px-3 py-1.5 rounded-xl bg-[#242D29] text-xs text-[#859A90]"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="px-4 py-1.5 rounded-xl bg-[#3D7D62] text-xs font-bold text-white hover:bg-[#2D6A4F]"
              >
                Add Block
              </button>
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
            <p className="text-xs font-bold text-[#E5A93C] mb-3 truncate">{assigningTask.title}</p>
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
    </div>
  );
};
