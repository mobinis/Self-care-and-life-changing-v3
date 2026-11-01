import React, { useState, useEffect, useMemo, useRef } from 'react';
import {
  TimeBlockTask,
  CategoryTag,
  DayShutdownReport,
  TimeBlockingState
} from '../../types';
import {
  loadTimeBlockingState,
  saveTimeBlockingState,
  exportTimeBlockingJson,
  importTimeBlockingJson,
  TIMELINE_HOURLY_SLOTS,
  getTodayStr,
  getTomorrowStr,
  getCurrentTimeSlot,
  formatTimeSlotLabel,
  calculateEndTime,
  computeDailyTimeMetrics,
  sendCheckpointNotification,
  DEFAULT_CATEGORY_REGISTRY
} from '../../utils/timeBlockingEngine';
import {
  Calendar,
  Clock,
  Plus,
  Check,
  Trash2,
  MoveRight,
  Flame,
  Download,
  Upload,
  Bell,
  Sparkles,
  ChevronLeft,
  ChevronRight,
  Moon,
  Tag,
  ArrowRight,
  RotateCcw,
  Sliders,
  Shield,
  Layers,
  CheckCircle2,
  CalendarCheck
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';

export const TimeBlockingView: React.FC = () => {
  const [state, setState] = useState<TimeBlockingState>(loadTimeBlockingState);
  const [selectedDate, setSelectedDate] = useState<string>(getTodayStr());
  const [isTaskDrawerOpen, setIsTaskDrawerOpen] = useState<boolean>(true);
  const [isTagModalOpen, setIsTagModalOpen] = useState<boolean>(false);
  const [isShutdownModalOpen, setIsShutdownModalOpen] = useState<boolean>(false);
  const [isNewTaskModalOpen, setIsNewTaskModalOpen] = useState<boolean>(false);
  const [activeTab, setActiveTab] = useState<'timeline' | 'heatmap' | 'categories'>('timeline');

  // New task form state
  const [newTaskTitle, setNewTaskTitle] = useState('');
  const [newTaskCategory, setNewTaskCategory] = useState('deep-work');
  const [newTaskDuration, setNewTaskDuration] = useState<number>(30);
  const [newTaskSlot, setNewTaskSlot] = useState<string>(''); // empty means task pool
  const [draggedTaskId, setDraggedTaskId] = useState<string | null>(null);

  // New custom category form
  const [newCatName, setNewCatName] = useState('');
  const [newCatIcon, setNewCatIcon] = useState('✨');
  const [newCatColor, setNewCatColor] = useState('#87A96B');

  // Active slot for mobile tap-to-assign modal
  const [assigningTask, setAssigningTask] = useState<TimeBlockTask | null>(null);

  // Ref for file import
  const fileInputRef = useRef<HTMLInputElement>(null);

  // Auto-save on state change
  useEffect(() => {
    saveTimeBlockingState(state);
  }, [state]);

  const categoriesMap = useMemo(() => {
    const map = new Map<string, CategoryTag>();
    state.categories.forEach(c => map.set(c.id, c));
    return map;
  }, [state.categories]);

  // Filter tasks for the selected date
  const selectedDateTasks = useMemo(() => {
    return state.tasks.filter(t => t.date === selectedDate);
  }, [state.tasks, selectedDate]);

  // Tasks scheduled on timeline
  const timelineTasks = useMemo(() => {
    return selectedDateTasks.filter(t => t.inTimeline);
  }, [selectedDateTasks]);

  // Unscheduled task pool (Brain Dump)
  const poolTasks = useMemo(() => {
    return selectedDateTasks.filter(t => !t.inTimeline);
  }, [selectedDateTasks]);

  // Group timeline tasks by scheduledTime slot
  const tasksBySlot = useMemo(() => {
    const map: Record<string, TimeBlockTask[]> = {};
    TIMELINE_HOURLY_SLOTS.forEach(slot => {
      map[slot] = [];
    });
    timelineTasks.forEach(task => {
      const slot = task.scheduledTime || '09:00';
      if (!map[slot]) {
        map[slot] = [];
      }
      map[slot].push(task);
    });
    return map;
  }, [timelineTasks]);

  // Metrics for current selected date
  const metrics = useMemo(() => {
    return computeDailyTimeMetrics(state.tasks, selectedDate);
  }, [state.tasks, selectedDate]);

  // 1. Two-Way Sync & Auto-Registration on Completion
  const handleToggleTaskCompletion = (task: TimeBlockTask) => {
    soundManager.playChime(task.completed ? 'click' : 'success');
    const willBeCompleted = !task.completed;
    const nowIso = new Date().toISOString();

    setState(prev => {
      const updatedTasks = prev.tasks.map(t => {
        if (t.id !== task.id) return t;

        // If completing an unscheduled task from Task Pool, auto-register onto active timeline slot!
        if (willBeCompleted && !t.inTimeline) {
          const currentSlot = getCurrentTimeSlot();
          return {
            ...t,
            completed: true,
            completedAt: nowIso,
            inTimeline: true,
            scheduledTime: currentSlot
          };
        }

        return {
          ...t,
          completed: willBeCompleted,
          completedAt: willBeCompleted ? nowIso : null
        };
      });

      // B1: Automatic Buffer Zone after intensive deep-work block completion
      if (
        willBeCompleted &&
        prev.autoBufferEnabled &&
        task.category === 'deep-work' &&
        task.estimatedDurationMinutes >= 45 &&
        !task.isBuffer
      ) {
        const nextSlotHour = parseInt(task.scheduledTime.split(':')[0] || '10', 10) + 1;
        const bufferSlot = `${String(Math.min(23, nextSlotHour)).padStart(2, '0')}:00`;
        const bufferId = `buffer_${Date.now()}`;
        const hasBufferAlready = updatedTasks.some(
          t => t.date === selectedDate && t.scheduledTime === bufferSlot && t.isBuffer
        );

        if (!hasBufferAlready) {
          updatedTasks.push({
            id: bufferId,
            title: '🛡️ Active Recovery Buffer (Mindful Walk / Breath)',
            category: 'buffer',
            estimatedDurationMinutes: 15,
            actualDurationMinutes: 15,
            scheduledTime: bufferSlot,
            date: selectedDate,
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
  };

  // 2. Dynamic Time & Duration Adjustments (+15m / -15m)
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

  // 3. Move Task to a specific timeline slot
  const handleMoveTaskToSlot = (taskId: string, slot: string) => {
    soundManager.playChime('click');
    setState(prev => ({
      ...prev,
      tasks: prev.tasks.map(t => {
        if (t.id !== taskId) return t;
        return {
          ...t,
          scheduledTime: slot,
          inTimeline: true
        };
      })
    }));
    setAssigningTask(null);
  };

  // 4. Move Task back to Unscheduled Task Pool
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

  // 5. Delete Task
  const handleDeleteTask = (taskId: string) => {
    soundManager.playChime('click');
    setState(prev => ({
      ...prev,
      tasks: prev.tasks.filter(t => t.id !== taskId)
    }));
  };

  // 6. Add Task Handler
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
      date: selectedDate,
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

  // 7. Add Custom Category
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

  // 8. Roll Over Unfinished Tasks to Tomorrow (Daily Shutdown)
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
          scheduledTime: '', // Place into tomorrow's Task Pool ready to schedule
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
      `Focus Score: ${metrics.focusScore}% • ${rolledCount} task(s) seamlessly rolled over to tomorrow.`
    );
  };

  // 9. Drag and Drop handlers (HTML5 desktop support)
  const handleDragStart = (e: React.DragEvent, taskId: string) => {
    e.dataTransfer.setData('text/plain', taskId);
    setDraggedTaskId(taskId);
  };

  const handleDragOver = (e: React.DragEvent) => {
    e.preventDefault();
  };

  const handleDropOnSlot = (e: React.DragEvent, slot: string) => {
    e.preventDefault();
    const taskId = e.dataTransfer.getData('text/plain') || draggedTaskId;
    if (taskId) {
      handleMoveTaskToSlot(taskId, slot);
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

  // 10. JSON Export & Import
  const handleExportJson = () => {
    const json = exportTimeBlockingJson(state);
    const blob = new Blob([json], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `bloomquest-timeblocking-${selectedDate}.json`;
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
        alert('Failed to parse JSON backup file. Please check file formatting.');
      }
    };
    reader.readAsText(file);
  };

  // Helper to get category badge style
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

  return (
    <div className="flex flex-col gap-4 w-full">
      {/* Top Engine Control Strip */}
      <div className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-md light:bg-white light:border-[#E5E3DA]">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="w-10 h-10 rounded-2xl bg-[#2A5643] border border-[#3D7D62] text-white flex items-center justify-center text-lg shrink-0">
              ⏱️
            </div>
            <div>
              <h2 className="text-base font-black text-[#F4F7F4] light:text-[#1C221E] tracking-tight">
                Energy-Aware Time Blocking
              </h2>
              <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
                Two-way synced task engine • 6:00 AM – 11:00 PM
              </p>
            </div>
          </div>

          {/* Date Selector Navigation */}
          <div className="flex items-center gap-1.5 self-start sm:self-auto bg-[#242D29] p-1 rounded-2xl border border-[#384A41] light:bg-[#F7F6F2] light:border-[#E5E3DA]">
            <button
              onClick={() => {
                soundManager.playChime('click');
                const prev = new Date(selectedDate);
                prev.setDate(prev.getDate() - 1);
                setSelectedDate(prev.toISOString().split('T')[0]);
              }}
              className="p-1.5 rounded-xl hover:bg-[#384A41] text-[#859A90] hover:text-white transition-all active:scale-95"
              aria-label="Previous day"
            >
              <ChevronLeft className="w-4 h-4" />
            </button>

            <div className="flex items-center gap-1.5 px-2 text-xs font-mono font-bold text-[#F4F7F4] light:text-[#1C221E]">
              <Calendar className="w-3.5 h-3.5 text-[#E5A93C]" />
              <span>{selectedDate === getTodayStr() ? 'Today' : selectedDate}</span>
            </div>

            <button
              onClick={() => {
                soundManager.playChime('click');
                const next = new Date(selectedDate);
                next.setDate(next.getDate() + 1);
                setSelectedDate(next.toISOString().split('T')[0]);
              }}
              className="p-1.5 rounded-xl hover:bg-[#384A41] text-[#859A90] hover:text-white transition-all active:scale-95"
              aria-label="Next day"
            >
              <ChevronRight className="w-4 h-4" />
            </button>
          </div>
        </div>

        {/* View Switcher & Action Buttons */}
        <div className="flex flex-wrap items-center justify-between gap-2 mt-3 pt-3 border-t border-[#384A41]/50 light:border-[#E5E3DA]">
          <div className="flex items-center gap-1 bg-[#242D29] p-1 rounded-2xl border border-[#384A41] light:bg-[#F7F6F2] light:border-[#E5E3DA]">
            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('timeline');
              }}
              className={`px-3 py-1 rounded-xl text-xs font-bold transition-all ${
                activeTab === 'timeline'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              Timeline Grid
            </button>
            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('heatmap');
              }}
              className={`px-3 py-1 rounded-xl text-xs font-bold transition-all ${
                activeTab === 'heatmap'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              Activity Heatmap
            </button>
            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('categories');
              }}
              className={`px-3 py-1 rounded-xl text-xs font-bold transition-all ${
                activeTab === 'categories'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
              }`}
            >
              Tags ({state.categories.length})
            </button>
          </div>

          <div className="flex items-center gap-1.5">
            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsShutdownModalOpen(true);
              }}
              className="px-2.5 py-1.5 rounded-xl bg-[#242D29] hover:bg-[#384A41] border border-[#384A41] text-[11px] font-bold text-[#F4F7F4] flex items-center gap-1.5 transition-all light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
            >
              <Moon className="w-3.5 h-3.5 text-[#E5A93C]" />
              <span>Daily Shutdown</span>
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setNewTaskSlot('');
                setIsNewTaskModalOpen(true);
              }}
              className="px-3 py-1.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-[11px] font-bold flex items-center gap-1.5 shadow-sm transition-all active:scale-95"
            >
              <Plus className="w-3.5 h-3.5 stroke-[3]" />
              <span>Add Task</span>
            </button>
          </div>
        </div>

        {/* 4-KPI Metric Strip */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 mt-3 pt-3 border-t border-[#384A41]/50 light:border-[#E5E3DA]">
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
            <div className="text-[10px] text-[#859A90]">{metrics.unscheduledTasks} unscheduled</div>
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
                className={`w-9 h-5 rounded-full p-0.5 transition-colors ${
                  state.autoBufferEnabled ? 'bg-[#3D7D62]' : 'bg-[#384A41]'
                }`}
              >
                <div
                  className={`w-4 h-4 rounded-full bg-white transition-transform ${
                    state.autoBufferEnabled ? 'translate-x-4' : 'translate-x-0'
                  }`}
                />
              </button>
            </div>
          </div>
        </div>
      </div>

      {/* Main View Display */}
      {activeTab === 'timeline' && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
          {/* Left Column (2 Cols): Hourly Timeline Grid 6:00 AM - 11:00 PM */}
          <div className="lg:col-span-2 flex flex-col gap-2.5">
            <div className="flex items-center justify-between px-1">
              <div className="flex items-center gap-2">
                <span className="text-xs font-bold text-[#859A90] light:text-[#5C655E] uppercase tracking-wider">
                  Hourly Schedule ({timelineTasks.length} Scheduled)
                </span>
                <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#2A5643] text-[#E8F3ED] font-bold">
                  Tap or Drag to assign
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

            {/* Hourly Grid Rows */}
            <div className="flex flex-col gap-2">
              {TIMELINE_HOURLY_SLOTS.map(slot => {
                const tasksInSlot = tasksBySlot[slot] || [];
                const isCurrent = getCurrentTimeSlot() === slot && selectedDate === getTodayStr();

                return (
                  <div
                    key={slot}
                    onDragOver={handleDragOver}
                    onDrop={e => handleDropOnSlot(e, slot)}
                    className={`p-3 rounded-2xl border transition-all ${
                      isCurrent
                        ? 'bg-[#2A5643]/20 border-[#3D7D62] ring-1 ring-[#3D7D62]/40 light:bg-[#E8F3ED]/40'
                        : tasksInSlot.length > 0
                        ? 'bg-[#1B211E] border-[#384A41] light:bg-white light:border-[#E5E3DA]'
                        : 'bg-[#1B211E]/50 border-[#384A41]/40 hover:border-[#384A41] light:bg-[#F7F6F2]/50 light:border-[#E5E3DA]/60'
                    }`}
                  >
                    <div className="flex items-center justify-between mb-2">
                      <div className="flex items-center gap-2">
                        <span className="text-xs font-mono font-black text-[#F4F7F4] light:text-[#1C221E]">
                          {formatTimeSlotLabel(slot)}
                        </span>
                        {isCurrent && (
                          <span className="text-[9px] px-1.5 py-0.2 rounded-md bg-[#3D7D62] text-white font-black uppercase tracking-wider animate-pulse">
                            Active Slot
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
                            setIsNewTaskModalOpen(true);
                          }}
                          className="w-7 h-7 rounded-lg bg-[#242D29] hover:bg-[#384A41] text-[#859A90] hover:text-white flex items-center justify-center transition-all light:bg-[#F7F6F2] light:border-[#E5E3DA]"
                          title="Add task in this slot"
                        >
                          <Plus className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    </div>

                    {/* Stacked Sub-Tasks in this Hour */}
                    {tasksInSlot.length > 0 ? (
                      <div className="flex flex-col gap-2">
                        {tasksInSlot.map(task => {
                          const tag = getCategoryTag(task.category);
                          const duration = task.actualDurationMinutes || task.estimatedDurationMinutes || 30;
                          const endTime = calculateEndTime(task.scheduledTime, duration);

                          return (
                            <div
                              key={task.id}
                              draggable
                              onDragStart={e => handleDragStart(e, task.id)}
                              className={`p-2.5 rounded-xl border flex flex-col sm:flex-row sm:items-center justify-between gap-2.5 transition-all cursor-grab active:cursor-grabbing ${
                                task.completed
                                  ? 'bg-[#242D29]/50 border-[#3D7D62]/40 opacity-75 light:bg-[#E8F3ED]/30'
                                  : 'bg-[#242D29] border-[#384A41] hover:border-[#3D7D62] light:bg-[#F7F6F2] light:border-[#E5E3DA]'
                              }`}
                            >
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
                                      className={`text-[10px] px-2 py-0.5 rounded-md border font-bold flex items-center gap-1 ${tag.colorClass}`}
                                    >
                                      <span>{tag.icon}</span>
                                      <span>{tag.name}</span>
                                    </span>

                                    <span className="text-[10px] font-mono text-[#859A90] light:text-[#5C655E]">
                                      {task.scheduledTime} → {endTime} ({duration}m)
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

                              {/* Duration Adjuster & Slot Shifter Controls */}
                              <div className="flex items-center justify-end gap-1 shrink-0 pt-1 sm:pt-0 border-t sm:border-t-0 border-[#384A41]/40">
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
                          );
                        })}
                      </div>
                    ) : (
                      <div className="py-2 px-3 rounded-xl border border-dashed border-[#384A41]/40 text-center text-[11px] text-[#859A90]/60 light:text-[#5C655E]/60">
                        Drag or tap task here to schedule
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
            <div className="p-3.5 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-md light:bg-white light:border-[#E5E3DA] sticky top-4">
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

      {/* Activity Heatmap View */}
      {activeTab === 'heatmap' && (
        <div className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-md light:bg-white light:border-[#E5E3DA] flex flex-col gap-4">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E]">
                Visual Focus & Intensity Heatmap
              </h3>
              <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
                Past 28 days time-blocking consistency and deep-work velocity
              </p>
            </div>

            <div className="flex items-center gap-2">
              <span className="text-[10px] text-[#859A90]">Low</span>
              <div className="flex gap-1">
                <span className="w-3 h-3 rounded-xs bg-[#242D29] border border-[#384A41]" />
                <span className="w-3 h-3 rounded-xs bg-[#2A5643]" />
                <span className="w-3 h-3 rounded-xs bg-[#3D7D62]" />
                <span className="w-3 h-3 rounded-xs bg-[#E5A93C]" />
              </div>
              <span className="text-[10px] text-[#859A90]">High</span>
            </div>
          </div>

          {/* 28-Day Grid Matrix */}
          <div className="grid grid-cols-7 gap-2 pt-2">
            {['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'].map(day => (
              <div key={day} className="text-center text-[10px] font-bold text-[#859A90]">
                {day}
              </div>
            ))}

            {Array.from({ length: 28 }).map((_, idx) => {
              const d = new Date();
              d.setDate(d.getDate() - (27 - idx));
              const dateStr = d.toISOString().split('T')[0];
              const dayMetrics = computeDailyTimeMetrics(state.tasks, dateStr);

              let cellBg = 'bg-[#242D29] border-[#384A41]';
              if (dayMetrics.completedHours >= 4) {
                cellBg = 'bg-[#E5A93C] border-[#E5A93C] text-[#121413]';
              } else if (dayMetrics.completedHours >= 2) {
                cellBg = 'bg-[#3D7D62] border-[#3D7D62] text-white';
              } else if (dayMetrics.completedHours > 0) {
                cellBg = 'bg-[#2A5643] border-[#3D7D62] text-white';
              }

              return (
                <button
                  key={dateStr}
                  onClick={() => {
                    soundManager.playChime('click');
                    setSelectedDate(dateStr);
                    setActiveTab('timeline');
                  }}
                  className={`p-2 rounded-xl border flex flex-col items-center justify-center min-h-[58px] transition-all hover:scale-105 ${cellBg}`}
                >
                  <span className="text-[10px] font-mono font-bold opacity-80">
                    {d.getDate()}
                  </span>
                  <span className="text-xs font-mono font-black mt-0.5">
                    {dayMetrics.completedHours}h
                  </span>
                </button>
              );
            })}
          </div>

          {/* Category Distribution Breakdown */}
          <div className="mt-4 pt-4 border-t border-[#384A41]/50 light:border-[#E5E3DA]">
            <h4 className="text-xs font-bold text-[#859A90] uppercase tracking-wider mb-2">
              Category Distribution for {selectedDate}
            </h4>
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
              {Object.entries(metrics.categoryHours).map(([catId, mins]) => {
                const tag = getCategoryTag(catId);
                const hrs = (mins / 60).toFixed(1);
                return (
                  <div
                    key={catId}
                    className="p-2.5 rounded-2xl bg-[#242D29] border border-[#384A41] flex items-center justify-between"
                  >
                    <div className="flex items-center gap-1.5 min-w-0">
                      <span>{tag.icon}</span>
                      <span className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E] truncate">
                        {tag.name}
                      </span>
                    </div>
                    <span className="text-xs font-mono font-bold text-[#E5A93C]">{hrs}h</span>
                  </div>
                );
              })}
            </div>
          </div>
        </div>
      )}

      {/* Tags & Categories Management View */}
      {activeTab === 'categories' && (
        <div className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-md light:bg-white light:border-[#E5E3DA] flex flex-col gap-4">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E]">
                Category & Tag Registry (A3)
              </h3>
              <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
                Color-coded categories with dynamic custom tag creator
              </p>
            </div>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsTagModalOpen(true);
              }}
              className="px-3 py-1.5 rounded-xl bg-[#3D7D62] text-white text-xs font-bold flex items-center gap-1.5 hover:bg-[#2D6A4F] transition-all"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>New Category</span>
            </button>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
            {state.categories.map(cat => (
              <div
                key={cat.id}
                className={`p-3 rounded-2xl border flex items-center justify-between ${cat.colorClass}`}
              >
                <div className="flex items-center gap-2 min-w-0">
                  <span className="text-xl">{cat.icon}</span>
                  <div>
                    <div className="text-xs font-bold truncate">{cat.name}</div>
                    <div className="text-[10px] opacity-75 font-mono">
                      {cat.isCustom ? 'Custom Tag' : 'Default Preset'}
                    </div>
                  </div>
                </div>

                {cat.isCustom && (
                  <button
                    onClick={() => {
                      soundManager.playChime('click');
                      setState(prev => ({
                        ...prev,
                        categories: prev.categories.filter(c => c.id !== cat.id)
                      }));
                    }}
                    className="p-1 rounded-lg hover:bg-red-500/20 text-red-400 transition-all"
                    title="Delete custom category"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      {/* JSON Backup & Web Notification Status Footer Strip */}
      <div className="p-3 rounded-2xl bg-[#1B211E] border border-[#384A41] flex flex-wrap items-center justify-between gap-2.5 text-xs light:bg-white light:border-[#E5E3DA]">
        <div className="flex items-center gap-2">
          <button
            onClick={async () => {
              const ok = await sendCheckpointNotification(
                'Test Checkpoint Alert',
                'Web Notification API verified and working offline!'
              );
              soundManager.playChime('reminder');
            }}
            className="px-2.5 py-1 rounded-xl bg-[#242D29] hover:bg-[#384A41] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] flex items-center gap-1.5 transition-all light:bg-[#F7F6F2] light:border-[#E5E3DA]"
          >
            <Bell className="w-3.5 h-3.5 text-[#E5A93C]" />
            <span>Test Alert (B4)</span>
          </button>

          <span className="text-[11px] text-[#859A90]">100% Offline localStorage sync</span>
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
            <span>Import JSON</span>
          </button>
          <button
            onClick={handleExportJson}
            className="px-2.5 py-1 rounded-xl bg-[#3D7D62] text-white font-bold flex items-center gap-1.5 hover:bg-[#2D6A4F] transition-all"
          >
            <Download className="w-3.5 h-3.5" />
            <span>Export JSON</span>
          </button>
        </div>
      </div>

      {/* Modal 1: Tap to Assign Slot Modal (Mobile-Friendly) */}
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
              {TIMELINE_HOURLY_SLOTS.map(slot => (
                <button
                  key={slot}
                  onClick={() => handleMoveTaskToSlot(assigningTask.id, slot)}
                  className="py-2 px-1 rounded-xl bg-[#242D29] hover:bg-[#3D7D62] hover:text-white border border-[#384A41] text-xs font-mono font-bold transition-all active:scale-95 light:bg-[#F7F6F2]"
                >
                  {formatTimeSlotLabel(slot)}
                </button>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* Modal 2: Create Custom Category */}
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
                placeholder="e.g. Deep Study / Language"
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

      {/* Modal 3: Daily Shutdown Workflow Modal (C2) */}
      {isShutdownModalOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="w-full max-w-md rounded-3xl bg-[#1B211E] border border-[#384A41] p-5 text-[#F4F7F4] shadow-2xl animate-scale-up light:bg-white light:border-[#E5E3DA] light:text-[#1C221E] flex flex-col gap-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <span className="text-2xl">🌙</span>
                <div>
                  <h3 className="text-base font-black">Daily Shutdown & Transition</h3>
                  <p className="text-[11px] text-[#859A90]">Close today cleanly without lingering guilt</p>
                </div>
              </div>
              <button
                onClick={() => setIsShutdownModalOpen(false)}
                className="text-xs text-[#859A90] hover:text-white"
              >
                ✕
              </button>
            </div>

            {/* Scorecard */}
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

            {/* Rollover notice */}
            <div className="p-3 rounded-2xl bg-[#2A5643]/20 border border-[#3D7D62]/40 text-xs text-[#E8F3ED] flex items-center gap-2.5">
              <span className="text-lg">🔁</span>
              <div>
                <div className="font-bold">Guilt-Free Task Rollover</div>
                <div className="text-[11px] text-[#859A90]">
                  Unfinished tasks will roll over into tomorrow's Task Pool ready for fresh scheduling.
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

      {/* Modal 4: Add New Task Form Modal */}
      {isNewTaskModalOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-xs flex items-center justify-center p-4">
          <form
            onSubmit={handleCreateTask}
            className="w-full max-w-sm rounded-3xl bg-[#1B211E] border border-[#384A41] p-4 text-[#F4F7F4] shadow-2xl animate-scale-up light:bg-white light:border-[#E5E3DA] light:text-[#1C221E] flex flex-col gap-3"
          >
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-black">
                {newTaskSlot ? `Schedule Task for ${formatTimeSlotLabel(newTaskSlot)}` : 'Add to Task Pool'}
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

            <div>
              <label className="text-[11px] font-bold text-[#859A90]">Category</label>
              <select
                value={newTaskCategory}
                onChange={e => setNewTaskCategory(e.target.value)}
                className="w-full mt-1 py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none focus:border-[#3D7D62] light:bg-[#F7F6F2] light:text-[#1C221E]"
              >
                {state.categories.map(c => (
                  <option key={c.id} value={c.id}>
                    {c.icon} {c.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="text-[11px] font-bold text-[#859A90]">Duration</label>
                <select
                  value={newTaskDuration}
                  onChange={e => setNewTaskDuration(parseInt(e.target.value, 10))}
                  className="w-full mt-1 py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none light:bg-[#F7F6F2] light:text-[#1C221E]"
                >
                  <option value={15}>15 mins</option>
                  <option value={30}>30 mins</option>
                  <option value={45}>45 mins</option>
                  <option value={60}>60 mins (1 hr)</option>
                  <option value={90}>90 mins</option>
                  <option value={120}>120 mins (2 hrs)</option>
                </select>
              </div>

              <div>
                <label className="text-[11px] font-bold text-[#859A90]">Time Slot</label>
                <select
                  value={newTaskSlot}
                  onChange={e => setNewTaskSlot(e.target.value)}
                  className="w-full mt-1 py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-none light:bg-[#F7F6F2] light:text-[#1C221E]"
                >
                  <option value="">Unscheduled Pool</option>
                  {TIMELINE_HOURLY_SLOTS.map(slot => (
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
                Add Task
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
