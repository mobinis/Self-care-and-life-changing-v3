import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import {
  X,
  Plus,
  Check,
  Calendar,
  Clock,
  Sparkles,
  Zap,
  Target,
  Sprout,
  Brain,
  Layers,
  ArrowRight,
  Bell,
  AlertOctagon,
  Volume2
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import {
  createQuickAddTask,
  createQuickAddGoal,
  createQuickAddTimeBlock,
  validateTaskPayload,
  validateGoalPayload,
  validateTimeBlockPayload
} from '../../utils/quickAddHelpers';
import { CANONICAL_DOMAIN_SEEDS } from '../../services/relationshipEngine';
import type { TaskPillar, TaskPriority, GoalPriority, TimeBlockDesignation } from '../../types/relationships';
import type { CategoryTag } from '../../types';
import { CustomIconField } from '../common/CustomIconField';
import { CustomSoundField } from '../common/CustomSoundField';

export const UniversalQuickAddModal: React.FC = () => {
  const {
    state,
    setState,
    isQuickAddOpen,
    setIsQuickAddOpen,
    quickAddInitialTab,
    quickAddPrefill,
    addConnectedTask,
    addConnectedGoal,
    addConnectedTimeBlock,
    addSkillNode,
    addAdvancedReminder,
    addLearnedItem,
    addLifeSystem,
    showToast,
    awardXp,
    awardCoins
  } = useApp();

  const [activeTab, setActiveTab] = useState<'task' | 'timeblock' | 'goal' | 'habit' | 'skill' | 'reminder' | 'wisdom' | 'system'>('task');

  // Shared / Task Form State
  const [taskTitle, setTaskTitle] = useState('');
  const [taskDescription, setTaskDescription] = useState('');
  const [taskPillar, setTaskPillar] = useState<TaskPillar>('build');
  const [taskEnergy, setTaskEnergy] = useState<'high' | 'medium' | 'low' | 'recovery'>('medium');
  const [taskPriority, setTaskPriority] = useState<TaskPriority>('medium');
  const [taskDuration, setTaskDuration] = useState<number>(30);
  const [taskDate, setTaskDate] = useState<string>('');
  const [taskScheduleBlock, setTaskScheduleBlock] = useState<boolean>(false);
  const [taskStartTime, setTaskStartTime] = useState<string>('09:00');
  const [taskCategory, setTaskCategory] = useState<string>('deep-work');
  const [taskGoalId, setTaskGoalId] = useState<string>('');
  const [taskDomainId, setTaskDomainId] = useState<string>('');

  // Time Block Form State
  const [blockTitle, setBlockTitle] = useState('');
  const [blockDate, setBlockDate] = useState('');
  const [blockStartTime, setBlockStartTime] = useState('09:00');
  const [blockDuration, setBlockDuration] = useState<number>(45);
  const [blockCategory, setBlockCategory] = useState('deep-work');
  const [blockPriority, setBlockPriority] = useState<TaskPriority>('medium');
  const [blockDesignation, setBlockDesignation] = useState<TimeBlockDesignation>('flexible');
  const [blockLinkedTask, setBlockLinkedTask] = useState<string>('');

  // Custom Category State for Time Blocks
  const [isCustomCategoryOpen, setIsCustomCategoryOpen] = useState(false);
  const [customCategoryName, setCustomCategoryName] = useState('');
  const [customCategoryIcon, setCustomCategoryIcon] = useState('🏷️');
  const [customCategoryColor, setCustomCategoryColor] = useState('#D9822B');

  const defaultCategoryList: CategoryTag[] = [
    { id: 'deep-work', name: 'Deep Work', icon: '⚡', colorClass: 'bg-emerald-500/20 text-emerald-400 border-emerald-500/30' },
    { id: 'shallow-work', name: 'Shallow Work', icon: '📋', colorClass: 'bg-slate-500/20 text-slate-400 border-slate-500/30' },
    { id: 'health-fitness', name: 'Health & Movement', icon: '🏋️', colorClass: 'bg-amber-500/20 text-amber-400 border-amber-500/30' },
    { id: 'learning-reading', name: 'Learning & Reading', icon: '📘', colorClass: 'bg-blue-500/20 text-blue-400 border-blue-500/30' },
    { id: 'mindfulness-recovery', name: 'Mindfulness & Rest', icon: '🌿', colorClass: 'bg-teal-500/20 text-teal-400 border-teal-500/30' },
    { id: 'admin-planning', name: 'Planning & Admin', icon: '📅', colorClass: 'bg-purple-500/20 text-purple-400 border-purple-500/30' },
  ];
  const allTimeBlockCategories: CategoryTag[] = [
    ...defaultCategoryList,
    ...(state.customCategories || [])
  ];

  // Goal Form State
  const [goalTitle, setGoalTitle] = useState('');
  const [goalDescription, setGoalDescription] = useState('');
  const [goalDomain, setGoalDomain] = useState<string>('fitness_movement');
  const [goalPillar, setGoalPillar] = useState<TaskPillar>('body');
  const [goalPriority, setGoalPriority] = useState<GoalPriority>('high');
  const [goalTargetDate, setGoalTargetDate] = useState('');
  const [milestones, setMilestones] = useState<string[]>(['', '']);

  // Habit Form State
  const [habitName, setHabitName] = useState('');
  const [habitPillar, setHabitPillar] = useState<'learn' | 'build' | 'body' | 'mind' | 'care' | 'faith'>('body');
  const [habitNotes, setHabitNotes] = useState('');
  const [habitEssential, setHabitEssential] = useState<boolean>(true);
  const [habitCustomIcon, setHabitCustomIcon] = useState<string>('✨');

  // Skill Form State
  const [skillName, setSkillName] = useState('');
  const [skillPillar, setSkillPillar] = useState<'learn' | 'build' | 'body'>('learn');

  // Reminder Form State
  const [reminderTitle, setReminderTitle] = useState('');
  const [reminderDate, setReminderDate] = useState('');
  const [reminderTime, setReminderTime] = useState('12:00');
  const [reminderDeliveryMode, setReminderDeliveryMode] = useState<'normal' | 'intrusive'>('normal');
  const [reminderSound, setReminderSound] = useState('tibetan_bell');
  const [reminderCustomAudioUrl, setReminderCustomAudioUrl] = useState<string | undefined>(undefined);
  const [reminderCustomIcon, setReminderCustomIcon] = useState<string>('🔔');
  const [reminderSnooze, setReminderSnooze] = useState<number>(10);

  // Wisdom / Things I Learned Form State
  const [wisdomTitle, setWisdomTitle] = useState('');
  const [wisdomTakeaway, setWisdomTakeaway] = useState('');
  const [wisdomRecallPrompt, setWisdomRecallPrompt] = useState('');
  const [wisdomRecallAnswer, setWisdomRecallAnswer] = useState('');
  const [wisdomPillar, setWisdomPillar] = useState<'learn' | 'build' | 'body' | 'mind' | 'care' | 'faith' | 'system'>('mind');
  const [wisdomDomain, setWisdomDomain] = useState('Mind & Mental Models');
  const [wisdomEmoji, setWisdomEmoji] = useState('💡');
  const [wisdomTags, setWisdomTags] = useState('insight, mental-model');

  // Life System Form State
  const [systemName, setSystemName] = useState('');
  const [systemIcon, setSystemIcon] = useState('⚙️');
  const [systemPurpose, setSystemPurpose] = useState('');
  const [systemTrigger, setSystemTrigger] = useState('');
  const [systemMinTitle, setSystemMinTitle] = useState('');
  const [systemStdTitle, setSystemStdTitle] = useState('');
  const [systemRecovery, setSystemRecovery] = useState('');
  const [systemPracticeId, setSystemPracticeId] = useState('');

  // Error state
  const [validationError, setValidationError] = useState<string | null>(null);

  // Synchronize initial tab and prefill on open
  useEffect(() => {
    if (isQuickAddOpen) {
      setActiveTab(quickAddInitialTab || 'task');
      const todayStr = new Date().toISOString().split('T')[0];
      const initialDate = quickAddPrefill.date || todayStr;
      const initialTime = quickAddPrefill.startTime || '09:00';
      const initialDuration = quickAddPrefill.duration || 30;

      setTaskDate(initialDate);
      setTaskStartTime(initialTime);
      setTaskDuration(initialDuration);
      if (quickAddPrefill.title) setTaskTitle(quickAddPrefill.title);
      if (quickAddPrefill.startTime) setTaskScheduleBlock(true);

      setBlockDate(initialDate);
      setBlockStartTime(initialTime);
      setBlockDuration(initialDuration);
      if (quickAddPrefill.title) setBlockTitle(quickAddPrefill.title);

      setReminderDate(initialDate);
      if (quickAddPrefill.startTime) setReminderTime(quickAddPrefill.startTime);
      if (quickAddPrefill.title) setReminderTitle(quickAddPrefill.title);
      if (quickAddPrefill.title) setSystemName(quickAddPrefill.title);

      setValidationError(null);
    }
  }, [isQuickAddOpen, quickAddInitialTab, quickAddPrefill]);

  if (!isQuickAddOpen) return null;

  const handleClose = () => {
    soundManager.playChime('click');
    setIsQuickAddOpen(false);
  };

  // Submit Handler for Task
  const handleTaskSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const validation = validateTaskPayload({
      title: taskTitle,
      estimatedDurationMinutes: taskDuration,
      scheduleTimeBlock: taskScheduleBlock,
      startTime: taskStartTime
    });

    if (!validation.valid) {
      setValidationError(validation.error || 'Invalid task input');
      soundManager.playChime('click');
      return;
    }

    const { task, timeBlock } = createQuickAddTask({
      title: taskTitle,
      description: taskDescription,
      pillar: taskPillar,
      priority: taskPriority,
      energyLevel: taskEnergy,
      estimatedDurationMinutes: taskDuration,
      scheduledDate: taskDate,
      scheduleTimeBlock: taskScheduleBlock,
      startTime: taskStartTime,
      goalId: taskGoalId || null,
      domainId: taskDomainId || null,
      tags: [taskCategory]
    });

    addConnectedTask(task);
    if (timeBlock) {
      addConnectedTimeBlock(timeBlock);
    }

    awardXp(10, 'Created task');
    awardCoins(2);
    soundManager.playChime('success');
    showToast(timeBlock ? `⚡ Scheduled "${task.title}" at ${taskStartTime} (+10 XP)!` : `Task "${task.title}" added (+10 XP)!`);
    setIsQuickAddOpen(false);
  };

  // Submit Handler for Time Block
  const handleTimeBlockSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const titleToUse = blockTitle.trim() || (blockLinkedTask ? ((state.connectedTasks || []).find(t => t.id === blockLinkedTask)?.title || 'Scheduled Block') : '');

    const validation = validateTimeBlockPayload({
      title: titleToUse,
      date: blockDate,
      startTime: blockStartTime,
      durationMinutes: blockDuration
    });

    if (!validation.valid) {
      setValidationError(validation.error || 'Invalid time block input');
      soundManager.playChime('click');
      return;
    }

    const selectedCategoryObj = allTimeBlockCategories.find(c => c.id === blockCategory);
    const categoryTags = [blockCategory];
    if (selectedCategoryObj && selectedCategoryObj.name && !categoryTags.includes(selectedCategoryObj.name)) {
      categoryTags.push(selectedCategoryObj.name);
    }

    const block = createQuickAddTimeBlock({
      title: titleToUse,
      date: blockDate,
      startTime: blockStartTime,
      durationMinutes: blockDuration,
      category: blockCategory,
      priority: blockPriority,
      designation: blockDesignation,
      linkedEntityType: blockLinkedTask ? 'task' : 'standalone',
      linkedEntityId: blockLinkedTask || null,
      tags: categoryTags
    });

    addConnectedTimeBlock(block);
    awardXp(10, 'Created time block');
    awardCoins(2);
    soundManager.playChime('success');
    showToast(`⏱️ Block "${block.title}" scheduled for ${block.startTime} (+10 XP)!`);
    setIsQuickAddOpen(false);
  };

  // Submit Handler for Goal
  const handleGoalSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const validation = validateGoalPayload({ title: goalTitle });
    if (!validation.valid) {
      setValidationError(validation.error || 'Invalid goal input');
      soundManager.playChime('click');
      return;
    }

    const goal = createQuickAddGoal({
      title: goalTitle,
      description: goalDescription,
      domainId: goalDomain,
      pillar: goalPillar,
      priority: goalPriority,
      targetDate: goalTargetDate || null,
      initialMilestones: milestones.filter(m => m.trim().length > 0)
    });

    addConnectedGoal(goal);
    awardXp(20, 'Set new goal');
    awardCoins(5);
    soundManager.playChime('success');
    showToast(`🎯 Goal "${goal.title}" created (+20 XP, +5 coins)!`);
    setIsQuickAddOpen(false);
  };

  // Submit Handler for Habit
  const handleHabitSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!habitName.trim()) {
      setValidationError('Habit name is required.');
      return;
    }

    addSkillNode({
      n: habitName.trim(),
      p: habitPillar,
      e: habitCustomIcon || '✨',
      k: 'check',
      g: 1,
      nature: 'skill',
      importance: habitEssential ? 'high' : 'medium',
      isCustom: true
    });
    setHabitCustomIcon('✨');
    awardXp(10, 'Created habit');
    awardCoins(2);
    soundManager.playChime('success');
    showToast(`🌱 Habit "${habitName.trim()}" established (+10 XP)!`);
    setIsQuickAddOpen(false);
  };

  // Submit Handler for Skill
  const handleSkillSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!skillName.trim()) {
      setValidationError('Skill name is required.');
      return;
    }

    // Add skill node to radial tree
    addConnectedTask({
      title: `Skill Practice: ${skillName.trim()}`,
      pillar: skillPillar,
      priority: 'medium',
      status: 'todo',
      checklist: [],
      estimatedDurationMinutes: 30,
      tags: ['skill', skillPillar],
      isBacklog: true,
      timeBlockId: null,
      goalId: null,
      skillId: null,
      domainId: null
    });

    awardXp(15, 'Added skill focus');
    awardCoins(3);
    soundManager.playChime('success');
    showToast(`🧠 Skill focus "${skillName.trim()}" added to backlog (+15 XP)!`);
    setIsQuickAddOpen(false);
  };

  // Submit Handler for Reminder
  const handleReminderSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!reminderTitle.trim()) {
      setValidationError('Reminder title is required.');
      return;
    }

    const [hours, minutes] = reminderTime.split(':').map(Number);
    const scheduledDate = reminderDate ? new Date(reminderDate) : new Date();
    scheduledDate.setHours(isNaN(hours) ? 12 : hours, isNaN(minutes) ? 0 : minutes, 0, 0);

    addAdvancedReminder({
      linkedEntityId: 'quick-add-' + Date.now(),
      linkedEntityType: 'custom',
      title: reminderTitle.trim(),
      scheduledTime: scheduledDate.getTime(),
      alertLevel: reminderDeliveryMode === 'intrusive' ? 'high_priority' : 'normal',
      deliveryMode: reminderDeliveryMode,
      soundPreset: reminderSound,
      customAudioUrl: reminderCustomAudioUrl,
      customAudioKey: reminderCustomAudioUrl,
      customIcon: reminderCustomIcon && reminderCustomIcon !== '🔔' ? reminderCustomIcon : null,
      vibrationPattern: reminderDeliveryMode === 'intrusive' ? 'sos' : 'subtle',
      snoozeDurationMinutes: reminderSnooze,
      status: 'pending'
    });
    setReminderCustomAudioUrl(undefined);
    setReminderCustomIcon('🔔');

    awardXp(10, 'Created reminder');
    awardCoins(2);
    soundManager.playChime('success');
    showToast(
      reminderDeliveryMode === 'intrusive'
        ? `🚨 Intrusive alarm set for ${reminderTime} (+10 XP)!`
        : `🔔 Reminder scheduled for ${reminderTime} (+10 XP)!`
    );
    setIsQuickAddOpen(false);
  };

  const handleWisdomSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!wisdomTitle.trim() || !wisdomTakeaway.trim()) {
      setValidationError('Title and Key Takeaway are required for Wisdom entries.');
      return;
    }

    addLearnedItem({
      title: wisdomTitle.trim(),
      takeaway: wisdomTakeaway.trim(),
      keyTakeaway: wisdomTakeaway.trim(),
      recallPrompt: wisdomRecallPrompt.trim() || wisdomTitle.trim(),
      recallAnswer: wisdomRecallAnswer.trim() || wisdomTakeaway.trim(),
      pillarId: wisdomPillar,
      category: wisdomDomain.trim() || 'General Wisdom',
      domain: wisdomDomain.trim() || 'General Wisdom',
      emoji: wisdomEmoji || '💡',
      tags: wisdomTags.split(',').map(t => t.trim()).filter(Boolean),
      sourceContext: 'Universal Quick Add',
      isFavorite: false
    });

    awardXp(15, 'Captured wisdom insight');
    awardCoins(3);
    soundManager.playChime('success');
    showToast('💎 Wisdom captured with Active Recall (+15 XP, +3 🪙)!');
    setIsQuickAddOpen(false);
  };

  // Submit Handler for Life System
  const handleSystemSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!systemName.trim() || !systemMinTitle.trim() || !systemStdTitle.trim()) {
      setValidationError('System name, minimum action, and standard action are required.');
      soundManager.playChime('click');
      return;
    }

    const practiceIds = systemPracticeId ? [systemPracticeId] : [];
    const created = addLifeSystem({
      name: systemName.trim(),
      icon: systemIcon || '⚙️',
      purpose: systemPurpose.trim() || `Support consistent action for ${systemName.trim()}`,
      domainId: null,
      pillarId: null,
      practiceIds,
      linkedGoalIds: [],
      linkedTargetIds: [],
      linkedRoutineIds: [],
      linkedReminderIds: [],
      linkedTimeBlockIds: [],
      minimum: {
        level: 'minimum',
        title: systemMinTitle.trim(),
        description: '',
        kind: 'check',
        linkedPracticeIds: practiceIds,
      },
      standard: {
        level: 'standard',
        title: systemStdTitle.trim(),
        description: '',
        kind: 'check',
        linkedPracticeIds: practiceIds,
      },
      trigger: systemTrigger.trim() || undefined,
      recoveryAction: systemRecovery.trim() || undefined,
      preferredTime: 'anytime',
      reviewCadence: 'weekly',
      priority: 'normal',
      status: 'active',
      isVisibleToday: true,
    });

    setSystemName('');
    setSystemIcon('⚙️');
    setSystemPurpose('');
    setSystemTrigger('');
    setSystemMinTitle('');
    setSystemStdTitle('');
    setSystemRecovery('');
    setSystemPracticeId('');

    showToast(`⚙️ Life System "${created.name}" created (+30 XP)!`);
    setIsQuickAddOpen(false);
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm animate-fade-in">
      <div className="relative w-full max-w-xl max-h-[92vh] flex flex-col bg-[#1B211E] border border-[#384A41] rounded-3xl shadow-2xl overflow-hidden light:bg-white light:border-[#E5E3DA] animate-scale-up">
        
        {/* Header */}
        <div className="p-4 sm:p-5 border-b border-[#384A41]/60 flex items-center justify-between shrink-0 light:border-[#E5E3DA]">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-2xl bg-gradient-to-br from-[#E5A93C] to-[#3D7D62] text-white flex items-center justify-center text-lg font-bold shadow-md">
              ⚡
            </div>
            <div>
              <h2 className="text-base font-black text-[#F4F7F4] light:text-[#1C221E] tracking-tight">
                Universal Quick Add
              </h2>
              <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
                Capture and link tasks, focus blocks, goals & habits
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={handleClose}
            className="min-h-[44px] min-w-[44px] w-11 h-11 rounded-full bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-white flex items-center justify-center transition-all light:bg-[#F7F6F2] light:border-[#E5E3DA]"
            aria-label="Close Quick Add"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Tab Switcher */}
        <div className="px-4 pt-3 flex gap-1.5 overflow-x-auto pb-1 scrollbar-none border-b border-[#384A41]/40 shrink-0 light:border-[#E5E3DA]">
          {[
            { id: 'task', label: 'Task', icon: '⚡' },
            { id: 'timeblock', label: 'Time Block', icon: '⏱️' },
            { id: 'system', label: 'Life System', icon: '⚙️' },
            { id: 'goal', label: 'Goal', icon: '🎯' },
            { id: 'habit', label: 'Habit Anchor', icon: '🌱' },
            { id: 'skill', label: 'Skill', icon: '🧠' },
            { id: 'wisdom', label: 'Wisdom', icon: '💎' },
            { id: 'reminder', label: 'Reminder', icon: '🔔' }
          ].map(tab => (
            <button
              key={tab.id}
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab(tab.id as any);
                setValidationError(null);
              }}
              className={`min-h-[44px] px-3 py-2 rounded-xl text-xs font-bold whitespace-nowrap flex items-center gap-1.5 transition-all ${
                activeTab === tab.id
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'bg-[#242D29] text-[#859A90] hover:text-[#F4F7F4] light:bg-[#F7F6F2] light:text-[#5C655E]'
              }`}
            >
              <span>{tab.icon}</span>
              <span>{tab.label}</span>
            </button>
          ))}
        </div>

        {/* Error Banner */}
        {validationError && (
          <div className="mx-4 mt-3 p-2.5 rounded-xl bg-red-950/60 border border-red-500/40 text-red-200 text-xs font-medium flex items-center justify-between">
            <span>⚠️ {validationError}</span>
            <button onClick={() => setValidationError(null)} className="text-red-400 hover:text-white text-xs ml-2">
              Dismiss
            </button>
          </div>
        )}

        {/* Form Body (Scrollable) */}
        <div className="p-4 sm:p-5 overflow-y-auto flex-1 flex flex-col gap-4">
          
          {/* TAB 1: TASK FORM */}
          {activeTab === 'task' && (
            <form onSubmit={handleTaskSubmit} className="flex flex-col gap-4">
              <div>
                <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                  Task Title *
                </label>
                <input
                  type="text"
                  required
                  value={taskTitle}
                  onChange={e => setTaskTitle(e.target.value)}
                  placeholder="e.g. Write deep research summary on circadian biology"
                  className="w-full py-2.5 px-3.5 rounded-2xl bg-[#242D29] border border-[#384A41] text-sm text-[#F4F7F4] placeholder-[#859A90]/60 focus:border-[#3D7D62] outline-none light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                  autoFocus
                />
              </div>

              {/* Pillar & Energy Level */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Pillar
                  </label>
                  <div className="grid grid-cols-3 gap-1.5 bg-[#242D29] p-1 rounded-2xl border border-[#384A41] light:bg-[#F7F6F2]">
                    {[
                      { id: 'build', label: 'Build 🔨' },
                      { id: 'learn', label: 'Learn 📘' },
                      { id: 'body', label: 'Body 🏋️' }
                    ].map(p => (
                      <button
                        key={p.id}
                        type="button"
                        onClick={() => setTaskPillar(p.id as TaskPillar)}
                        className={`py-1.5 rounded-xl text-xs font-bold transition-all ${
                          taskPillar === p.id ? 'bg-[#3D7D62] text-white shadow-xs' : 'text-[#859A90] hover:text-white'
                        }`}
                      >
                        {p.label}
                      </button>
                    ))}
                  </div>
                </div>

                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Energy Level
                  </label>
                  <div className="grid grid-cols-4 gap-1 bg-[#242D29] p-1 rounded-2xl border border-[#384A41] light:bg-[#F7F6F2]">
                    {[
                      { id: 'high', label: '⚡ High' },
                      { id: 'medium', label: '🎯 Med' },
                      { id: 'low', label: '☕ Low' },
                      { id: 'recovery', label: '🌿 Rest' }
                    ].map(e => (
                      <button
                        key={e.id}
                        type="button"
                        onClick={() => setTaskEnergy(e.id as any)}
                        className={`py-1.5 rounded-xl text-[11px] font-bold transition-all ${
                          taskEnergy === e.id ? 'bg-[#E5A93C] text-[#121413] shadow-xs' : 'text-[#859A90] hover:text-white'
                        }`}
                      >
                        {e.label}
                      </button>
                    ))}
                  </div>
                </div>
              </div>

              {/* Estimated Duration Chips */}
              <div>
                <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                  Estimated Duration
                </label>
                <div className="flex items-center gap-1.5 flex-wrap">
                  {[15, 25, 30, 45, 60, 90, 120].map(mins => (
                    <button
                      key={mins}
                      type="button"
                      onClick={() => setTaskDuration(mins)}
                      className={`px-3 py-1.5 rounded-xl text-xs font-mono font-bold transition-all ${
                        taskDuration === mins
                          ? 'bg-[#3D7D62] text-white ring-1 ring-[#3D7D62]'
                          : 'bg-[#242D29] text-[#859A90] hover:text-white border border-[#384A41] light:bg-[#F7F6F2]'
                      }`}
                    >
                      {mins}m
                    </button>
                  ))}
                </div>
              </div>

              {/* Schedule directly into Time Block Option */}
              <div className="p-3.5 rounded-2xl bg-[#242D29] border border-[#384A41] flex flex-col gap-3 light:bg-[#F7F6F2]">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2">
                    <Clock className="w-4 h-4 text-[#E5A93C]" />
                    <span className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">
                      Schedule Directly as Time Block
                    </span>
                  </div>
                  <input
                    type="checkbox"
                    checked={taskScheduleBlock}
                    onChange={e => setTaskScheduleBlock(e.target.checked)}
                    className="w-4 h-4 rounded accent-[#3D7D62] cursor-pointer"
                  />
                </div>

                {taskScheduleBlock && (
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-2 border-t border-[#384A41]/60">
                    <div>
                      <label className="text-[10px] font-bold text-[#859A90] uppercase block mb-1">
                        Scheduled Date
                      </label>
                      <input
                        type="date"
                        value={taskDate}
                        onChange={e => setTaskDate(e.target.value)}
                        className="w-full py-1.5 px-3 rounded-xl bg-[#1B211E] border border-[#384A41] text-xs text-white"
                      />
                    </div>
                    <div>
                      <label className="text-[10px] font-bold text-[#859A90] uppercase block mb-1">
                        Start Time
                      </label>
                      <input
                        type="time"
                        value={taskStartTime}
                        onChange={e => setTaskStartTime(e.target.value)}
                        className="w-full py-1.5 px-3 rounded-xl bg-[#1B211E] border border-[#384A41] text-xs text-white"
                      />
                    </div>
                  </div>
                )}
              </div>

              {/* Multi-Target Linking: Goal & Domain */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Link to Goal (Optional)
                  </label>
                  <select
                    value={taskGoalId}
                    onChange={e => setTaskGoalId(e.target.value)}
                    className="w-full py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                  >
                    <option value="">None (Independent Task)</option>
                    {(state.connectedGoals || []).map(g => (
                      <option key={g.id} value={g.id}>
                        🎯 {g.title}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Transformation Domain
                  </label>
                  <select
                    value={taskDomainId}
                    onChange={e => setTaskDomainId(e.target.value)}
                    className="w-full py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                  >
                    <option value="">None (General)</option>
                    {CANONICAL_DOMAIN_SEEDS.map(d => (
                      <option key={d.key} value={d.key}>
                        {d.icon} {d.name}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <button
                type="submit"
                className="w-full py-3 rounded-2xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white font-black text-sm flex items-center justify-center gap-2 shadow-lg active:scale-98 transition-all mt-2"
              >
                <Plus className="w-4 h-4 stroke-[3]" />
                <span>{taskScheduleBlock ? 'Create Task & Schedule Block (+10 XP)' : 'Create Task (+10 XP)'}</span>
              </button>
            </form>
          )}

          {/* TAB 2: TIME BLOCK FORM */}
          {activeTab === 'timeblock' && (
            <form onSubmit={handleTimeBlockSubmit} className="flex flex-col gap-4">
              <div>
                <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                  Block Title *
                </label>
                <input
                  type="text"
                  value={blockTitle}
                  onChange={e => setBlockTitle(e.target.value)}
                  placeholder="e.g. Deep Work: Algorithm Architecture"
                  className="w-full py-2.5 px-3.5 rounded-2xl bg-[#242D29] border border-[#384A41] text-sm text-[#F4F7F4] placeholder-[#859A90]/60 focus:border-[#3D7D62] outline-none light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                  autoFocus
                />
              </div>

              {/* Unscheduled task linking */}
              {(state.connectedTasks || []).filter(t => t.status === 'todo').length > 0 && (
                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Or Schedule an Unscheduled Task
                  </label>
                  <select
                    value={blockLinkedTask}
                    onChange={e => {
                      setBlockLinkedTask(e.target.value);
                      const matched = (state.connectedTasks || []).find(t => t.id === e.target.value);
                      if (matched) {
                        setBlockTitle(matched.title);
                        setBlockDuration(matched.estimatedDurationMinutes || 30);
                      }
                    }}
                    className="w-full py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2] light:text-[#1C221E]"
                  >
                    <option value="">-- Choose from Backlog Task Pool --</option>
                    {(state.connectedTasks || [])
                      .filter(t => t.status === 'todo')
                      .map(t => (
                        <option key={t.id} value={t.id}>
                          ⚡ {t.title} ({t.estimatedDurationMinutes}m)
                        </option>
                      ))}
                  </select>
                </div>
              )}

              {/* Date, Start Time & Duration */}
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Date
                  </label>
                  <input
                    type="date"
                    required
                    value={blockDate}
                    onChange={e => setBlockDate(e.target.value)}
                    className="w-full py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2]"
                  />
                </div>
                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Start Time
                  </label>
                  <input
                    type="time"
                    required
                    value={blockStartTime}
                    onChange={e => setBlockStartTime(e.target.value)}
                    className="w-full py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2]"
                  />
                </div>
                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Duration
                  </label>
                  <select
                    value={blockDuration}
                    onChange={e => setBlockDuration(parseInt(e.target.value, 10))}
                    className="w-full py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2]"
                  >
                    {[15, 25, 30, 45, 60, 90, 120, 180].map(m => (
                      <option key={m} value={m}>
                        {m} minutes
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              {/* Category & Designation */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div className="flex flex-col gap-1">
                  <div className="flex items-center justify-between">
                    <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider">
                      Category Tag
                    </label>
                    <button
                      type="button"
                      onClick={() => setIsCustomCategoryOpen(!isCustomCategoryOpen)}
                      className="text-[10px] font-bold text-[#E5A93C] hover:underline flex items-center gap-1"
                    >
                      {isCustomCategoryOpen ? 'Cancel' : '+ New Tag'}
                    </button>
                  </div>

                  {isCustomCategoryOpen ? (
                    <div className="p-3 rounded-2xl bg-[#1B211E] border border-[#E5A93C]/40 flex flex-col gap-2 light:bg-[#FAF6EF]">
                      <span className="text-[10px] font-bold text-[#E5A93C] uppercase tracking-wider">
                        Define Custom Tag
                      </span>
                      <div className="flex gap-2">
                        <input
                          type="text"
                          placeholder="Tag name (e.g. Client X, Research)..."
                          value={customCategoryName}
                          onChange={e => setCustomCategoryName(e.target.value)}
                          className="flex-1 py-1.5 px-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-white light:bg-white light:text-black outline-none"
                        />
                        <select
                          value={customCategoryIcon}
                          onChange={e => setCustomCategoryIcon(e.target.value)}
                          className="py-1 px-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-white light:bg-white light:text-black"
                        >
                          {['🏷️', '🎯', '🚀', '📚', '💡', '🧘', '🎨', '💼', '⚡', '🌿', '🔬', '🔥', '🏆', '🛠️'].map(ic => (
                            <option key={ic} value={ic}>{ic}</option>
                          ))}
                        </select>
                      </div>
                      <div className="flex items-center justify-between gap-2">
                        <div className="flex items-center gap-1.5">
                          <span className="text-[10px] text-[#859A90]">Color:</span>
                          {['#D9822B', '#4A6B53', '#10B981', '#3B82F6', '#8B5CF6', '#EC4899', '#EF4444'].map(clr => (
                            <button
                              key={clr}
                              type="button"
                              onClick={() => setCustomCategoryColor(clr)}
                              className={`w-4 h-4 rounded-full transition-transform ${customCategoryColor === clr ? 'scale-125 ring-2 ring-white' : 'opacity-70'}`}
                              style={{ backgroundColor: clr }}
                            />
                          ))}
                        </div>
                        <button
                          type="button"
                          onClick={() => {
                            if (!customCategoryName.trim()) return;
                            const newCatId = `custom_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`;
                            const newCat = {
                              id: newCatId,
                              name: customCategoryName.trim(),
                              icon: customCategoryIcon,
                              colorClass: 'bg-amber-500/20 text-amber-400 border-amber-500/30',
                              hexColor: customCategoryColor,
                              isCustom: true
                            };
                            setState(prev => ({
                              ...prev,
                              customCategories: [...(prev.customCategories || []), newCat]
                            }));
                            setBlockCategory(newCatId);
                            setCustomCategoryName('');
                            setIsCustomCategoryOpen(false);
                            soundManager.playChime('success');
                            showToast(`🏷️ Custom tag "${newCat.name}" created!`);
                          }}
                          className="py-1 px-2.5 rounded-lg bg-[#E5A93C] text-black text-xs font-bold active:scale-95 transition-all"
                        >
                          Save Tag
                        </button>
                      </div>
                    </div>
                  ) : (
                    <select
                      value={blockCategory}
                      onChange={e => setBlockCategory(e.target.value)}
                      className="w-full py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2] outline-none"
                    >
                      {allTimeBlockCategories.map(c => (
                        <option key={c.id} value={c.id}>
                          {c.icon} {c.name} {c.isCustom ? '★ (Custom)' : ''}
                        </option>
                      ))}
                    </select>
                  )}
                </div>

                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Block Designation
                  </label>
                  <div className="grid grid-cols-3 gap-1 bg-[#242D29] p-1 rounded-xl border border-[#384A41] light:bg-[#F7F6F2]">
                    {[
                      { id: 'flexible', label: 'Flexible' },
                      { id: 'fixed', label: 'Fixed' },
                      { id: 'protected', label: '🛡️ Shield' }
                    ].map(d => (
                      <button
                        key={d.id}
                        type="button"
                        onClick={() => setBlockDesignation(d.id as TimeBlockDesignation)}
                        className={`py-1 rounded-lg text-[11px] font-bold transition-all ${
                          blockDesignation === d.id ? 'bg-[#3D7D62] text-white' : 'text-[#859A90]'
                        }`}
                      >
                        {d.label}
                      </button>
                    ))}
                  </div>
                </div>
              </div>

              <button
                type="submit"
                className="w-full py-3 rounded-2xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white font-black text-sm flex items-center justify-center gap-2 shadow-lg active:scale-98 transition-all mt-2"
              >
                <Plus className="w-4 h-4 stroke-[3]" />
                <span>Schedule Time Block (+10 XP)</span>
              </button>
            </form>
          )}

          {/* TAB 3: GOAL FORM */}
          {activeTab === 'goal' && (
            <form onSubmit={handleGoalSubmit} className="flex flex-col gap-4">
              <div>
                <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                  Goal Title *
                </label>
                <input
                  type="text"
                  required
                  value={goalTitle}
                  onChange={e => setGoalTitle(e.target.value)}
                  placeholder="e.g. Master 30-Second Freestanding Handstand"
                  className="w-full py-2.5 px-3.5 rounded-2xl bg-[#242D29] border border-[#384A41] text-sm text-[#F4F7F4] placeholder-[#859A90]/60 focus:border-[#3D7D62] outline-none light:bg-[#F7F6F2]"
                  autoFocus
                />
              </div>

              {/* Transformation Domain & Pillar */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Transformation Domain
                  </label>
                  <select
                    value={goalDomain}
                    onChange={e => setGoalDomain(e.target.value)}
                    className="w-full py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2]"
                  >
                    {CANONICAL_DOMAIN_SEEDS.map(d => (
                      <option key={d.key} value={d.key}>
                        {d.icon} {d.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Pillar
                  </label>
                  <select
                    value={goalPillar}
                    onChange={e => setGoalPillar(e.target.value as TaskPillar)}
                    className="w-full py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2]"
                  >
                    <option value="body">🏋️ Body & Physical</option>
                    <option value="build">🔨 Build & Craft</option>
                    <option value="learn">📘 Learn & Mind</option>
                  </select>
                </div>
              </div>

              {/* Initial Milestones */}
              <div>
                <div className="flex items-center justify-between mb-1.5">
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider">
                    Milestones (Step-by-Step)
                  </label>
                  <button
                    type="button"
                    onClick={() => setMilestones([...milestones, ''])}
                    className="text-[11px] font-bold text-[#E5A93C] hover:underline flex items-center gap-1"
                  >
                    <Plus className="w-3 h-3" />
                    <span>Add Milestone</span>
                  </button>
                </div>

                <div className="flex flex-col gap-2">
                  {milestones.map((m, idx) => (
                    <div key={idx} className="flex items-center gap-2">
                      <span className="w-5 h-5 rounded-full bg-[#242D29] text-[10px] font-bold flex items-center justify-center text-[#859A90] shrink-0">
                        {idx + 1}
                      </span>
                      <input
                        type="text"
                        value={m}
                        onChange={e => {
                          const updated = [...milestones];
                          updated[idx] = e.target.value;
                          setMilestones(updated);
                        }}
                        placeholder={`Milestone #${idx + 1} (e.g. 60-second chest-to-wall hold)`}
                        className="flex-1 py-1.5 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#859A90]/60 light:bg-[#F7F6F2]"
                      />
                      {milestones.length > 1 && (
                        <button
                          type="button"
                          onClick={() => setMilestones(milestones.filter((_, i) => i !== idx))}
                          aria-label={`Remove milestone ${idx + 1}`}
                          className="min-h-[44px] min-w-[44px] w-11 h-11 rounded-lg text-[#859A90] hover:text-red-400 flex items-center justify-center"
                        >
                          <X className="w-3.5 h-3.5" />
                        </button>
                      )}
                    </div>
                  ))}
                </div>
              </div>

              <button
                type="submit"
                className="w-full py-3 rounded-2xl bg-[#E5A93C] hover:bg-[#D97706] text-[#121413] font-black text-sm flex items-center justify-center gap-2 shadow-lg active:scale-98 transition-all mt-2"
              >
                <Target className="w-4 h-4 stroke-[2.5]" />
                <span>Establish Goal (+20 XP, +5 coins)</span>
              </button>
            </form>
          )}

          {/* TAB 4: HABIT ANCHOR FORM */}
          {activeTab === 'habit' && (
            <form onSubmit={handleHabitSubmit} className="flex flex-col gap-4">
              <div>
                <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                  Habit Name *
                </label>
                <input
                  type="text"
                  required
                  value={habitName}
                  onChange={e => setHabitName(e.target.value)}
                  placeholder="e.g. 10-Minute Somatic Box Breathing Wave"
                  className="w-full py-2.5 px-3.5 rounded-2xl bg-[#242D29] border border-[#384A41] text-sm text-[#F4F7F4] placeholder-[#859A90]/60 focus:border-[#3D7D62] outline-none light:bg-[#F7F6F2]"
                  autoFocus
                />
              </div>

              {/* Pillar Selector */}
              <div>
                <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                  Pillar
                </label>
                <div className="grid grid-cols-3 gap-2">
                  {[
                    { id: 'body', label: '🏋️ Body' },
                    { id: 'mind', label: '🧘 Mind' },
                    { id: 'build', label: '🔨 Build' },
                    { id: 'learn', label: '📘 Learn' },
                    { id: 'care', label: '🤝 Care' },
                    { id: 'faith', label: '✨ Faith' }
                  ].map(p => (
                    <button
                      key={p.id}
                      type="button"
                      onClick={() => setHabitPillar(p.id as any)}
                      className={`py-2 rounded-xl text-xs font-bold transition-all ${
                        habitPillar === p.id
                          ? 'bg-[#3D7D62] text-white shadow-xs'
                          : 'bg-[#242D29] text-[#859A90] hover:text-white border border-[#384A41] light:bg-[#F7F6F2]'
                      }`}
                    >
                      {p.label}
                    </button>
                  ))}
                </div>
              </div>

              {/* Essential in Low Energy Mode */}
              <div className="p-3 rounded-2xl bg-[#242D29] border border-[#384A41] flex items-center justify-between light:bg-[#F7F6F2]">
                <div>
                  <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">
                    Keep in Low-Energy Mode
                  </div>
                  <div className="text-[11px] text-[#859A90]">
                    Non-negotiable keystone that survives fatigue days
                  </div>
                </div>
                <input
                  type="checkbox"
                  checked={habitEssential}
                  onChange={e => setHabitEssential(e.target.checked)}
                  className="w-4 h-4 rounded accent-[#3D7D62] cursor-pointer"
                />
              </div>

              <CustomIconField
                value={habitCustomIcon}
                defaultIcon="✨"
                label="Habit Icon"
                onChange={icon => setHabitCustomIcon(icon)}
              />

              <button
                type="submit"
                className="w-full py-3 rounded-2xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white font-black text-sm flex items-center justify-center gap-2 shadow-lg active:scale-98 transition-all mt-2"
              >
                <Sprout className="w-4 h-4 stroke-[2.5]" />
                <span>Anchor Habit (+10 XP)</span>
              </button>
            </form>
          )}

          {/* TAB 5: SKILL FOCUS */}
          {activeTab === 'skill' && (
            <form onSubmit={handleSkillSubmit} className="flex flex-col gap-4">
              <div>
                <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                  Skill Focus Name *
                </label>
                <input
                  type="text"
                  required
                  value={skillName}
                  onChange={e => setSkillName(e.target.value)}
                  placeholder="e.g. Polyvagal Autonomic Regulation"
                  className="w-full py-2.5 px-3.5 rounded-2xl bg-[#242D29] border border-[#384A41] text-sm text-[#F4F7F4] placeholder-[#859A90]/60 focus:border-[#3D7D62] outline-none light:bg-[#F7F6F2]"
                  autoFocus
                />
              </div>

              <div>
                <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                  Category Pillar
                </label>
                <div className="grid grid-cols-3 gap-2">
                  {[
                    { id: 'learn', label: '📘 Learn' },
                    { id: 'build', label: '🔨 Build' },
                    { id: 'body', label: '🏋️ Body' }
                  ].map(p => (
                    <button
                      key={p.id}
                      type="button"
                      onClick={() => setSkillPillar(p.id as any)}
                      className={`py-2 rounded-xl text-xs font-bold transition-all ${
                        skillPillar === p.id
                          ? 'bg-[#3D7D62] text-white shadow-xs'
                          : 'bg-[#242D29] text-[#859A90] hover:text-white border border-[#384A41] light:bg-[#F7F6F2]'
                      }`}
                    >
                      {p.label}
                    </button>
                  ))}
                </div>
              </div>

              <button
                type="submit"
                className="w-full py-3 rounded-2xl bg-[#8B5CF6] hover:bg-[#7C3AED] text-white font-black text-sm flex items-center justify-center gap-2 shadow-lg active:scale-98 transition-all mt-2"
              >
                <Brain className="w-4 h-4 stroke-[2.5]" />
                <span>Add Skill Focus (+15 XP)</span>
              </button>
            </form>
          )}

          {/* TAB 6: REMINDER FORM (NORMAL VS INTRUSIVE) */}
          {activeTab === 'reminder' && (
            <form onSubmit={handleReminderSubmit} className="flex flex-col gap-4">
              <div>
                <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                  Reminder Title *
                </label>
                <input
                  type="text"
                  required
                  value={reminderTitle}
                  onChange={e => setReminderTitle(e.target.value)}
                  placeholder="e.g. Evening Wind Down & Magnesium, Critical Client Sync"
                  className="w-full py-2.5 px-3.5 rounded-2xl bg-[#242D29] border border-[#384A41] text-sm text-[#F4F7F4] placeholder-[#859A90]/60 focus:border-[#3D7D62] outline-none light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                  autoFocus
                />
              </div>

              {/* Date & Time */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Date
                  </label>
                  <input
                    type="date"
                    required
                    value={reminderDate}
                    onChange={e => setReminderDate(e.target.value)}
                    className="w-full py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                  />
                </div>
                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Alert Time
                  </label>
                  <input
                    type="time"
                    required
                    value={reminderTime}
                    onChange={e => setReminderTime(e.target.value)}
                    className="w-full py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                  />
                </div>
              </div>

              {/* PER-REMINDER DELIVERY MODE: Normal vs Intrusive */}
              <div className="p-3.5 rounded-2xl bg-[#242D29]/90 border border-[#384A41] flex flex-col gap-2.5 light:bg-[#F7F6F2] light:border-[#E5E3DA]">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E] uppercase tracking-wider">
                    How should this reminder alert you?
                  </span>
                  <span className="text-[10px] font-mono text-[#E5A93C] font-bold">
                    PER-REMINDER CHOICE
                  </span>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                  {/* Normal Mode */}
                  <button
                    type="button"
                    aria-pressed={reminderDeliveryMode === 'normal'}
                    onClick={() => {
                      setReminderDeliveryMode('normal');
                      soundManager.playChime('click');
                    }}
                    className={`min-h-[44px] p-3 rounded-xl border text-left transition-all ${
                      reminderDeliveryMode === 'normal'
                        ? 'bg-[#3D7D62]/20 border-[#3D7D62] shadow-sm'
                        : 'bg-[#1B211E] border-[#384A41] hover:border-[#859A90] light:bg-white light:border-[#E5E3DA]'
                    }`}
                  >
                    <div className="flex items-center gap-2 mb-1">
                      <span className="text-base">🔔</span>
                      <span className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">
                        Normal Mode
                      </span>
                      {reminderDeliveryMode === 'normal' && (
                        <span className="ml-auto text-[10px] bg-[#3D7D62] text-white px-1.5 py-0.5 rounded-md font-bold">
                          Active
                        </span>
                      )}
                    </div>
                    <p className="text-[11px] text-[#859A90] leading-snug light:text-[#5C655E]">
                      Standard status banner & gentle notification chime. Never blocks ongoing workflow.
                    </p>
                  </button>

                  {/* Intrusive Mode */}
                  <button
                    type="button"
                    aria-pressed={reminderDeliveryMode === 'intrusive'}
                    onClick={() => {
                      setReminderDeliveryMode('intrusive');
                      soundManager.playChime('urgent');
                    }}
                    className={`min-h-[44px] p-3 rounded-xl border text-left transition-all ${
                      reminderDeliveryMode === 'intrusive'
                        ? 'bg-red-950/40 border-red-500 shadow-sm'
                        : 'bg-[#1B211E] border-[#384A41] hover:border-[#859A90] light:bg-white light:border-[#E5E3DA]'
                    }`}
                  >
                    <div className="flex items-center gap-2 mb-1">
                      <span className="text-base">🚨</span>
                      <span className="text-xs font-bold text-red-300 light:text-red-700">
                        Intrusive Alarm
                      </span>
                      {reminderDeliveryMode === 'intrusive' && (
                        <span className="ml-auto text-[10px] bg-red-600 text-white px-1.5 py-0.5 rounded-md font-bold">
                          Active
                        </span>
                      )}
                    </div>
                    <p className="text-[11px] text-[#859A90] leading-snug light:text-[#5C655E]">
                      Full-screen takeover alarm that persists until snoozed or dismissed. Unmissable.
                    </p>
                  </button>
                </div>
              </div>

              {/* Sound, Icon & Snooze Config */}
              <CustomIconField
                value={reminderCustomIcon}
                defaultIcon="🔔"
                label="Reminder Icon"
                onChange={icon => setReminderCustomIcon(icon)}
              />

              <CustomSoundField
                soundPreset={reminderSound}
                customAudioUrl={reminderCustomAudioUrl}
                defaultPreset="tibetan_bell"
                label="Alarm Sound"
                onChange={next => {
                  setReminderSound(next.soundPreset);
                  setReminderCustomAudioUrl(next.customAudioUrl);
                }}
              />

              <div>
                <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                  Snooze Duration
                </label>
                <select
                  value={reminderSnooze}
                  onChange={e => setReminderSnooze(parseInt(e.target.value, 10))}
                  className="w-full py-2.5 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <option value="5">5 minutes</option>
                  <option value="10">10 minutes</option>
                  <option value="15">15 minutes</option>
                  <option value="30">30 minutes</option>
                </select>
              </div>

              <button
                type="submit"
                className={`w-full py-3 rounded-2xl font-black text-sm flex items-center justify-center gap-2 shadow-lg active:scale-98 transition-all mt-2 text-white ${
                  reminderDeliveryMode === 'intrusive'
                    ? 'bg-red-600 hover:bg-red-700'
                    : 'bg-[#3D7D62] hover:bg-[#2D6A4F]'
                }`}
              >
                <Bell className="w-4 h-4 stroke-[2.5]" />
                <span>
                  {reminderDeliveryMode === 'intrusive'
                    ? 'Set Intrusive Alarm (+10 XP)'
                    : 'Set Normal Reminder (+10 XP)'}
                </span>
              </button>
            </form>
          )}

          {/* TAB 7: WISDOM / THINGS I LEARNED FORM */}
          {activeTab === 'wisdom' && (
            <form onSubmit={handleWisdomSubmit} className="flex flex-col gap-4">
              <div>
                <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                  Concept / Insight Title *
                </label>
                <div className="flex gap-2">
                  <input
                    type="text"
                    value={wisdomEmoji}
                    onChange={e => setWisdomEmoji(e.target.value)}
                    maxLength={2}
                    className="w-12 text-center p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-base light:bg-[#F7F6F2] light:border-[#E5E3DA]"
                    title="Emoji icon"
                  />
                  <input
                    type="text"
                    required
                    value={wisdomTitle}
                    onChange={e => setWisdomTitle(e.target.value)}
                    placeholder="e.g. Parkinson's Law, Progressive Overload..."
                    className="flex-1 p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#5C655E] focus:outline-none focus:border-[#3D7D62] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                  />
                </div>
              </div>

              <div>
                <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                  Key Takeaway / Core Principle *
                </label>
                <textarea
                  required
                  rows={2}
                  value={wisdomTakeaway}
                  onChange={e => setWisdomTakeaway(e.target.value)}
                  placeholder="The timeless synthesis of what you learned and why it matters..."
                  className="w-full p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#5C655E] focus:outline-none focus:border-[#3D7D62] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                />
              </div>

              <div className="p-3 rounded-2xl bg-[#242D29]/60 border border-[#384A41]/60 flex flex-col gap-2.5 light:bg-[#F7F6F2]">
                <div className="text-[11px] font-bold text-[#3D7D62] dark:text-emerald-400 flex items-center gap-1.5">
                  <Brain className="w-3.5 h-3.5" />
                  <span>Spaced Active Recall Card (SM-2)</span>
                </div>

                <div>
                  <label className="text-[10px] font-mono uppercase text-[#859A90] block mb-1">
                    Question / Flashcard Prompt (optional)
                  </label>
                  <input
                    type="text"
                    value={wisdomRecallPrompt}
                    onChange={e => setWisdomRecallPrompt(e.target.value)}
                    placeholder="Leave blank to use title as flashcard question"
                    className="w-full p-2 rounded-lg bg-[#1B211E] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                  />
                </div>

                <div>
                  <label className="text-[10px] font-mono uppercase text-[#859A90] block mb-1">
                    Answer / Back of Card (optional)
                  </label>
                  <input
                    type="text"
                    value={wisdomRecallAnswer}
                    onChange={e => setWisdomRecallAnswer(e.target.value)}
                    placeholder="Leave blank to use takeaway as flashcard answer"
                    className="w-full p-2 rounded-lg bg-[#1B211E] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Life Pillar
                  </label>
                  <select
                    value={wisdomPillar}
                    onChange={e => setWisdomPillar(e.target.value as any)}
                    className="w-full py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                  >
                    <option value="learn">🧠 Learn (Craft & Skill)</option>
                    <option value="build">⚡ Build (Work & Career)</option>
                    <option value="body">💪 Body (Health & Fitness)</option>
                    <option value="mind">🧘 Mind (Psychology & Clarity)</option>
                    <option value="care">❤️ Care (Relationships)</option>
                    <option value="faith">✨ Faith (Purpose & Spirit)</option>
                  </select>
                </div>

                <div>
                  <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                    Sub-Domain
                  </label>
                  <input
                    type="text"
                    value={wisdomDomain}
                    onChange={e => setWisdomDomain(e.target.value)}
                    placeholder="e.g. Cognitive Biases, Physiology..."
                    className="w-full py-2 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                  />
                </div>
              </div>

              <div>
                <label className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5">
                  Tags (comma separated)
                </label>
                <input
                  type="text"
                  value={wisdomTags}
                  onChange={e => setWisdomTags(e.target.value)}
                  placeholder="e.g. productivity, focus, habit"
                  className="w-full p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                />
              </div>

              <button
                type="submit"
                className="w-full py-3 rounded-2xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white font-black text-sm flex items-center justify-center gap-2 shadow-lg active:scale-98 transition-all mt-2"
              >
                <span>💎 Capture Learned Insight (+15 XP)</span>
              </button>
            </form>
          )}

          {/* TAB 8: LIFE SYSTEM FORM */}
          {activeTab === 'system' && (
            <form onSubmit={handleSystemSubmit} className="flex flex-col gap-4">
              <CustomIconField
                value={systemIcon}
                defaultIcon="⚙️"
                label="System Icon"
                onChange={setSystemIcon}
              />

              <div>
                <label
                  htmlFor="quickadd-system-name"
                  className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5"
                >
                  System Name *
                </label>
                <input
                  id="quickadd-system-name"
                  type="text"
                  value={systemName}
                  onChange={e => setSystemName(e.target.value)}
                  placeholder="e.g. Evening Reading & Calm"
                  className="w-full p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-sm text-[#F4F7F4] focus:outline-hidden focus:border-[#E5A93C] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                  autoFocus
                />
              </div>

              <div>
                <label
                  htmlFor="quickadd-system-purpose"
                  className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5"
                >
                  Purpose / Why It Matters
                </label>
                <input
                  id="quickadd-system-purpose"
                  type="text"
                  value={systemPurpose}
                  onChange={e => setSystemPurpose(e.target.value)}
                  placeholder="e.g. Wind down mentally without screens"
                  className="w-full p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] focus:outline-hidden focus:border-[#E5A93C] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                />
              </div>

              <div>
                <label
                  htmlFor="quickadd-system-trigger"
                  className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1"
                >
                  Anchor Cue / Trigger
                </label>
                <p className="text-[11px] text-[#859A90] mb-1.5">
                  After [existing cue], I will do [action] in [place/context].
                </p>
                <input
                  id="quickadd-system-trigger"
                  type="text"
                  value={systemTrigger}
                  onChange={e => setSystemTrigger(e.target.value)}
                  placeholder="e.g. After making herbal tea, I will sit in the reading chair"
                  className="w-full p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] focus:outline-hidden focus:border-[#E5A93C] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label
                    htmlFor="quickadd-system-min"
                    className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5"
                  >
                    Minimum Action (Hard Days) *
                  </label>
                  <input
                    id="quickadd-system-min"
                    type="text"
                    value={systemMinTitle}
                    onChange={e => setSystemMinTitle(e.target.value)}
                    placeholder="e.g. Read 1 paragraph"
                    className="w-full p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] focus:outline-hidden focus:border-[#E5A93C] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                  />
                </div>

                <div>
                  <label
                    htmlFor="quickadd-system-std"
                    className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5"
                  >
                    Standard Action *
                  </label>
                  <input
                    id="quickadd-system-std"
                    type="text"
                    value={systemStdTitle}
                    onChange={e => setSystemStdTitle(e.target.value)}
                    placeholder="e.g. Read 10 pages"
                    className="w-full p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] focus:outline-hidden focus:border-[#E5A93C] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                  />
                </div>
              </div>

              <div>
                <label
                  htmlFor="quickadd-system-recovery"
                  className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5"
                >
                  Recovery Plan (If Cue Missed)
                </label>
                <input
                  id="quickadd-system-recovery"
                  type="text"
                  value={systemRecovery}
                  onChange={e => setSystemRecovery(e.target.value)}
                  placeholder="e.g. Keep a pocket note and read 1 line before sleep"
                  className="w-full p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] focus:outline-hidden focus:border-[#E5A93C] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                />
              </div>

              <div>
                <label
                  htmlFor="quickadd-system-practice"
                  className="text-xs font-bold text-[#859A90] uppercase tracking-wider block mb-1.5"
                >
                  Link Existing Practice (Optional)
                </label>
                <select
                  id="quickadd-system-practice"
                  value={systemPracticeId}
                  onChange={e => setSystemPracticeId(e.target.value)}
                  className="w-full py-2.5 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <option value="">No linked practice yet</option>
                  {(state.nodes || [])
                    .filter(n => n.p !== '0' && !n.isArchived)
                    .map(node => (
                      <option key={node.id} value={node.id}>
                        {node.e} {node.n}
                      </option>
                    ))}
                </select>
              </div>

              <button
                type="submit"
                className="w-full min-h-[44px] py-3 rounded-2xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white font-black text-sm flex items-center justify-center gap-2 shadow-lg active:scale-98 transition-all mt-2"
              >
                <span>⚙️ Create Life System (+30 XP)</span>
              </button>
            </form>
          )}

        </div>
      </div>
    </div>
  );
};
