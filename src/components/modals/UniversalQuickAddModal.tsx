import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import {
  X,
  Plus,
  Clock,
  Zap,
  Target,
  Sprout,
  Brain,
  Bell,
  AlertTriangle,
  Settings,
  Gem,
  Shield,
  BookOpen,
  Hammer,
  Dumbbell,
  BatteryLow,
  Lightbulb,
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import {
  createQuickAddTask,
  createQuickAddGoal,
  createQuickAddTimeBlock,
  validateTaskPayload,
  validateGoalPayload,
  validateTimeBlockPayload,
} from '../../utils/quickAddHelpers';
import { CANONICAL_DOMAIN_SEEDS } from '../../services/relationshipEngine';
import type { TaskPillar, TaskPriority, GoalPriority, TimeBlockDesignation } from '../../types/relationships';
import type { CategoryTag } from '../../types';
import { CustomIconField } from '../common/CustomIconField';
import { CustomSoundField } from '../common/CustomSoundField';

const cleanOptionIcon = (icon?: string): string => {
  if (!icon || icon.startsWith('media://')) return '';
  return `${icon} `;
};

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
    awardCoins,
  } = useApp();

  const [activeTab, setActiveTab] = useState<
    'task' | 'timeblock' | 'goal' | 'habit' | 'skill' | 'reminder' | 'wisdom' | 'system'
  >('task');

  // Shared / Task Form State
  const [taskTitle, setTaskTitle] = useState('');
  const [taskDescription] = useState('');
  const [taskPillar, setTaskPillar] = useState<TaskPillar>('build');
  const [taskEnergy, setTaskEnergy] = useState<'high' | 'medium' | 'low' | 'recovery'>('medium');
  const [taskPriority] = useState<TaskPriority>('medium');
  const [taskDuration, setTaskDuration] = useState<number>(30);
  const [taskDate, setTaskDate] = useState<string>('');
  const [taskScheduleBlock, setTaskScheduleBlock] = useState<boolean>(false);
  const [taskStartTime, setTaskStartTime] = useState<string>('09:00');
  const [taskCategory] = useState<string>('deep-work');
  const [taskGoalId, setTaskGoalId] = useState<string>('');
  const [taskDomainId, setTaskDomainId] = useState<string>('');

  // Time Block Form State
  const [blockTitle, setBlockTitle] = useState('');
  const [blockDate, setBlockDate] = useState('');
  const [blockStartTime, setBlockStartTime] = useState('09:00');
  const [blockDuration, setBlockDuration] = useState<number>(45);
  const [blockCategory, setBlockCategory] = useState('deep-work');
  const [blockPriority] = useState<TaskPriority>('medium');
  const [blockDesignation, setBlockDesignation] = useState<TimeBlockDesignation>('flexible');
  const [blockLinkedTask, setBlockLinkedTask] = useState<string>('');

  // Custom Category State for Time Blocks
  const [isCustomCategoryOpen, setIsCustomCategoryOpen] = useState(false);
  const [customCategoryName, setCustomCategoryName] = useState('');
  const [customCategoryIcon, setCustomCategoryIcon] = useState('Tag');
  const [customCategoryColor, setCustomCategoryColor] = useState('var(--ember)');

  const defaultCategoryList: CategoryTag[] = [
    { id: 'deep-work', name: 'Deep Work', icon: '', colorClass: '' },
    { id: 'shallow-work', name: 'Shallow Work', icon: '', colorClass: '' },
    { id: 'health-fitness', name: 'Health & Movement', icon: '', colorClass: '' },
    { id: 'learning-reading', name: 'Learning & Reading', icon: '', colorClass: '' },
    { id: 'mindfulness-recovery', name: 'Mindfulness & Rest', icon: '', colorClass: '' },
    { id: 'admin-planning', name: 'Planning & Admin', icon: '', colorClass: '' },
  ];
  const allTimeBlockCategories: CategoryTag[] = [
    ...defaultCategoryList,
    ...(state.customCategories || []),
  ];

  // Goal Form State
  const [goalTitle, setGoalTitle] = useState('');
  const [goalDescription] = useState('');
  const [goalDomain, setGoalDomain] = useState<string>('fitness_movement');
  const [goalPillar, setGoalPillar] = useState<TaskPillar>('body');
  const [goalPriority] = useState<GoalPriority>('high');
  const [goalTargetDate] = useState('');
  const [milestones, setMilestones] = useState<string[]>(['', '']);

  // Habit Form State
  const [habitName, setHabitName] = useState('');
  const [habitIfThenCue, setHabitIfThenCue] = useState('');
  const [habitPillar, setHabitPillar] = useState<'learn' | 'build' | 'body' | 'mind' | 'care' | 'faith'>('body');
  const [habitEssential, setHabitEssential] = useState<boolean>(true);
  const [habitCustomIcon, setHabitCustomIcon] = useState<string>('');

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
  const [reminderCustomIcon, setReminderCustomIcon] = useState<string>('');
  const [reminderSnooze, setReminderSnooze] = useState<number>(10);

  // Wisdom / Things I Learned Form State
  const [wisdomTitle, setWisdomTitle] = useState('');
  const [wisdomTakeaway, setWisdomTakeaway] = useState('');
  const [wisdomRecallPrompt, setWisdomRecallPrompt] = useState('');
  const [wisdomRecallAnswer, setWisdomRecallAnswer] = useState('');
  const [wisdomPillar, setWisdomPillar] = useState<
    'learn' | 'build' | 'body' | 'mind' | 'care' | 'faith' | 'system'
  >('mind');
  const [wisdomDomain, setWisdomDomain] = useState('Mind & Mental Models');
  const [wisdomEmoji, setWisdomEmoji] = useState('');
  const [wisdomTags, setWisdomTags] = useState('insight, mental-model');

  // Life System Form State
  const [systemName, setSystemName] = useState('');
  const [systemIcon, setSystemIcon] = useState('');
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
      const todayStr = DateUtils.todayStr();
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
      startTime: taskStartTime,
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
      tags: [taskCategory],
    });

    addConnectedTask(task);
    if (timeBlock) {
      addConnectedTimeBlock(timeBlock);
    }

    awardXp(10, 'Created task');
    awardCoins(2);
    soundManager.playChime('success');
    showToast(
      timeBlock
        ? `Scheduled "${task.title}" at ${taskStartTime} (+10 XP)`
        : `Task "${task.title}" added (+10 XP)`
    );
    setIsQuickAddOpen(false);
  };

  // Submit Handler for Time Block
  const handleTimeBlockSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const titleToUse =
      blockTitle.trim() ||
      (blockLinkedTask
        ? (state.connectedTasks || []).find((t) => t.id === blockLinkedTask)?.title ||
          'Scheduled Block'
        : '');

    const validation = validateTimeBlockPayload({
      title: titleToUse,
      date: blockDate,
      startTime: blockStartTime,
      durationMinutes: blockDuration,
    });

    if (!validation.valid) {
      setValidationError(validation.error || 'Invalid time block input');
      soundManager.playChime('click');
      return;
    }

    const selectedCategoryObj = allTimeBlockCategories.find((c) => c.id === blockCategory);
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
      tags: categoryTags,
    });

    addConnectedTimeBlock(block);
    awardXp(10, 'Created time block');
    awardCoins(2);
    soundManager.playChime('success');
    showToast(`Block "${block.title}" scheduled for ${block.startTime} (+10 XP)`);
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
      initialMilestones: milestones.filter((m) => m.trim().length > 0),
    });

    addConnectedGoal(goal);
    awardXp(20, 'Set new goal');
    awardCoins(5);
    soundManager.playChime('success');
    showToast(`Goal "${goal.title}" created (+20 XP, +5 coins)`);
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
      ifThenAnchor: habitIfThenCue.trim() || null,
      isCustom: true,
    });
    setHabitCustomIcon('');
    setHabitIfThenCue('');
    awardXp(10, 'Created habit');
    awardCoins(2);
    soundManager.playChime('success');
    showToast(`Habit "${habitName.trim()}" established (+10 XP)`);
    setIsQuickAddOpen(false);
  };

  // Submit Handler for Skill
  const handleSkillSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!skillName.trim()) {
      setValidationError('Skill name is required.');
      return;
    }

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
      domainId: null,
    });

    awardXp(15, 'Added skill focus');
    awardCoins(3);
    soundManager.playChime('success');
    showToast(`Skill focus "${skillName.trim()}" added to backlog (+15 XP)`);
    setIsQuickAddOpen(false);
  };

  // Submit Handler for Reminder (preserved reminder creation logic & payload)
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
      status: 'pending',
    });
    setReminderCustomAudioUrl(undefined);
    setReminderCustomIcon('');

    awardXp(10, 'Created reminder');
    awardCoins(2);
    soundManager.playChime('success');
    showToast(
      reminderDeliveryMode === 'intrusive'
        ? `Intrusive alarm set for ${reminderTime} (+10 XP)`
        : `Reminder scheduled for ${reminderTime} (+10 XP)`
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
      tags: wisdomTags
        .split(',')
        .map((t) => t.trim())
        .filter(Boolean),
      sourceContext: 'Universal Quick Add',
      isFavorite: false,
    });

    awardXp(15, 'Captured wisdom insight');
    awardCoins(3);
    soundManager.playChime('success');
    showToast('Wisdom insight saved with Active Recall (+15 XP, +3 coins)');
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
    setSystemIcon('');
    setSystemPurpose('');
    setSystemTrigger('');
    setSystemMinTitle('');
    setSystemStdTitle('');
    setSystemRecovery('');
    setSystemPracticeId('');

    showToast(`Life System "${created.name}" created (+30 XP)`);
    setIsQuickAddOpen(false);
  };

  const tabs: Array<{
    id: typeof activeTab;
    label: string;
    Icon: React.ComponentType<{ className?: string }>;
  }> = [
    { id: 'task', label: 'Task', Icon: Zap },
    { id: 'timeblock', label: 'Time Block', Icon: Clock },
    { id: 'system', label: 'Life System', Icon: Settings },
    { id: 'goal', label: 'Goal', Icon: Target },
    { id: 'habit', label: 'Habit Anchor', Icon: Sprout },
    { id: 'skill', label: 'Skill', Icon: Brain },
    { id: 'wisdom', label: 'Wisdom', Icon: Gem },
    { id: 'reminder', label: 'Reminder', Icon: Bell },
  ];

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/75 animate-fade-in"
      role="dialog"
      aria-modal="true"
      aria-labelledby="quickadd-modal-title"
    >
      <div className="relative w-full max-w-xl max-h-[92vh] flex flex-col bg-[var(--surface-raised)] border border-[var(--line)] rounded-2xl overflow-hidden text-[var(--text)]">
        {/* Header */}
        <div className="p-4 sm:p-5 border-b border-[var(--line)] bg-[var(--surface)] flex items-center justify-between shrink-0 gap-3">
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ember-text)] flex items-center justify-center shrink-0">
              <Zap className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <h2
                id="quickadd-modal-title"
                className="text-base font-semibold text-[var(--text)] tracking-tight"
              >
                Universal Quick Add
              </h2>
              <p className="text-xs text-[var(--text-2)]">
                Capture and link tasks, focus blocks, goals, and practices
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={handleClose}
            className="min-h-[44px] min-w-[44px] w-11 h-11 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors shrink-0"
            aria-label="Close Quick Add"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Tab Switcher */}
        <div className="px-4 py-2.5 flex gap-1.5 overflow-x-auto scrollbar-none border-b border-[var(--line)] bg-[var(--surface)] shrink-0">
          {tabs.map((tab) => {
            const Icon = tab.Icon;
            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab(tab.id);
                  setValidationError(null);
                }}
                className={`min-h-[44px] px-3 py-2 rounded-xl text-xs font-medium whitespace-nowrap flex items-center gap-1.5 transition-colors ${
                  activeTab === tab.id
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)]'
                }`}
              >
                <Icon className="w-3.5 h-3.5 shrink-0" />
                <span>{tab.label}</span>
              </button>
            );
          })}
        </div>

        {/* Error Banner */}
        {validationError && (
          <div className="mx-4 mt-3 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--danger)] text-[var(--danger)] text-xs font-medium flex items-center justify-between gap-2">
            <span className="flex items-center gap-2">
              <AlertTriangle className="w-4 h-4 shrink-0" />
              <span>{validationError}</span>
            </span>
            <button
              type="button"
              onClick={() => setValidationError(null)}
              className="min-h-[44px] px-2 text-xs text-[var(--text)] hover:underline"
            >
              Dismiss
            </button>
          </div>
        )}

        {/* Form Body */}
        <div className="p-4 sm:p-5 overflow-y-auto flex-1 flex flex-col gap-4">
          {/* TAB 1: TASK FORM */}
          {activeTab === 'task' && (
            <form onSubmit={handleTaskSubmit} className="flex flex-col gap-4">
              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  Task Title *
                </label>
                <input
                  type="text"
                  required
                  value={taskTitle}
                  onChange={(e) => setTaskTitle(e.target.value)}
                  placeholder="e.g. Write deep research summary on circadian biology"
                  className="min-h-[44px] w-full py-2.5 px-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-[var(--text)] placeholder-[var(--text-3)] focus:border-[var(--line-strong)] outline-none"
                  autoFocus
                />
              </div>

              {/* Pillar & Energy Level */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Pillar
                  </label>
                  <div className="grid grid-cols-3 gap-1 bg-[var(--surface-sunken)] p-1 rounded-xl border border-[var(--line)]">
                    {[
                      { id: 'build', label: 'Build', Icon: Hammer },
                      { id: 'learn', label: 'Learn', Icon: BookOpen },
                      { id: 'body', label: 'Body', Icon: Dumbbell },
                    ].map((p) => {
                      const Icon = p.Icon;
                      return (
                        <button
                          key={p.id}
                          type="button"
                          onClick={() => setTaskPillar(p.id as TaskPillar)}
                          className={`min-h-[44px] px-2 py-1.5 rounded-lg text-xs font-medium flex items-center justify-center gap-1 transition-colors ${
                            taskPillar === p.id
                              ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                              : 'text-[var(--text-2)] hover:text-[var(--text)]'
                          }`}
                        >
                          <Icon className="w-3.5 h-3.5" />
                          <span>{p.label}</span>
                        </button>
                      );
                    })}
                  </div>
                </div>

                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Energy Level
                  </label>
                  <div className="grid grid-cols-4 gap-1 bg-[var(--surface-sunken)] p-1 rounded-xl border border-[var(--line)]">
                    {[
                      { id: 'high', label: 'High' },
                      { id: 'medium', label: 'Med' },
                      { id: 'low', label: 'Low' },
                      { id: 'recovery', label: 'Rest' },
                    ].map((e) => (
                      <button
                        key={e.id}
                        type="button"
                        onClick={() => setTaskEnergy(e.id as 'high' | 'medium' | 'low' | 'recovery')}
                        className={`min-h-[44px] py-1.5 rounded-lg text-xs font-medium transition-colors ${
                          taskEnergy === e.id
                            ? 'bg-[var(--ember)] text-[var(--on-primary)]'
                            : 'text-[var(--text-2)] hover:text-[var(--text)]'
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
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  Estimated Duration
                </label>
                <div className="flex items-center gap-1.5 flex-wrap">
                  {[15, 25, 30, 45, 60, 90, 120].map((mins) => (
                    <button
                      key={mins}
                      type="button"
                      onClick={() => setTaskDuration(mins)}
                      className={`min-h-[44px] px-3 py-1.5 rounded-xl text-xs font-mono font-medium tabular-nums transition-colors ${
                        taskDuration === mins
                          ? 'bg-[var(--primary)] text-[var(--on-primary)] border border-[var(--primary)]'
                          : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)]'
                      }`}
                    >
                      {mins}m
                    </button>
                  ))}
                </div>
              </div>

              {/* Schedule directly into Time Block Option */}
              <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-3">
                <label className="min-h-[44px] flex items-center justify-between cursor-pointer gap-2">
                  <div className="flex items-center gap-2">
                    <Clock className="w-4 h-4 text-[var(--warn)]" />
                    <span className="text-xs font-medium text-[var(--text)]">
                      Schedule Directly as Time Block
                    </span>
                  </div>
                  <input
                    type="checkbox"
                    checked={taskScheduleBlock}
                    onChange={(e) => setTaskScheduleBlock(e.target.checked)}
                    className="w-5 h-5 rounded accent-[var(--primary)] cursor-pointer"
                  />
                </label>

                {taskScheduleBlock && (
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-2 border-t border-[var(--line)]">
                    <div>
                      <label className="text-[11px] font-medium text-[var(--text-2)] uppercase block mb-1">
                        Scheduled Date
                      </label>
                      <input
                        type="date"
                        value={taskDate}
                        onChange={(e) => setTaskDate(e.target.value)}
                        className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] tabular-nums"
                      />
                    </div>
                    <div>
                      <label className="text-[11px] font-medium text-[var(--text-2)] uppercase block mb-1">
                        Start Time
                      </label>
                      <input
                        type="time"
                        value={taskStartTime}
                        onChange={(e) => setTaskStartTime(e.target.value)}
                        className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] tabular-nums"
                      />
                    </div>
                  </div>
                )}
              </div>

              {/* Multi-Target Linking: Goal & Domain */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Link to Goal (Optional)
                  </label>
                  <select
                    value={taskGoalId}
                    onChange={(e) => setTaskGoalId(e.target.value)}
                    className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                  >
                    <option value="">None (Independent Task)</option>
                    {(state.connectedGoals || []).map((g) => (
                      <option key={g.id} value={g.id}>
                        {g.title}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Transformation Domain
                  </label>
                  <select
                    value={taskDomainId}
                    onChange={(e) => setTaskDomainId(e.target.value)}
                    className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                  >
                    <option value="">None (General)</option>
                    {CANONICAL_DOMAIN_SEEDS.map((d) => (
                      <option key={d.key} value={d.key}>
                        {d.name}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <button
                type="submit"
                className="min-h-[44px] w-full py-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-semibold text-sm flex items-center justify-center gap-2 transition-opacity mt-2 tabular-nums"
              >
                <Plus className="w-4 h-4" />
                <span>
                  {taskScheduleBlock ? 'Create Task & Schedule Block (+10 XP)' : 'Create Task (+10 XP)'}
                </span>
              </button>
            </form>
          )}

          {/* TAB 2: TIME BLOCK FORM */}
          {activeTab === 'timeblock' && (
            <form onSubmit={handleTimeBlockSubmit} className="flex flex-col gap-4">
              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  Block Title *
                </label>
                <input
                  type="text"
                  value={blockTitle}
                  onChange={(e) => setBlockTitle(e.target.value)}
                  placeholder="e.g. Deep Work: Algorithm Architecture"
                  className="min-h-[44px] w-full py-2.5 px-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-[var(--text)] placeholder-[var(--text-3)] focus:border-[var(--line-strong)] outline-none"
                  autoFocus
                />
              </div>

              {(state.connectedTasks || []).filter((t) => t.status === 'todo').length > 0 && (
                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Or Schedule an Unscheduled Task
                  </label>
                  <select
                    value={blockLinkedTask}
                    onChange={(e) => {
                      setBlockLinkedTask(e.target.value);
                      const matched = (state.connectedTasks || []).find(
                        (t) => t.id === e.target.value
                      );
                      if (matched) {
                        setBlockTitle(matched.title);
                        setBlockDuration(matched.estimatedDurationMinutes || 30);
                      }
                    }}
                    className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] tabular-nums"
                  >
                    <option value="">Choose from Backlog Task Pool</option>
                    {(state.connectedTasks || [])
                      .filter((t) => t.status === 'todo')
                      .map((t) => (
                        <option key={t.id} value={t.id}>
                          {t.title} ({t.estimatedDurationMinutes}m)
                        </option>
                      ))}
                  </select>
                </div>
              )}

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Date
                  </label>
                  <input
                    type="date"
                    required
                    value={blockDate}
                    onChange={(e) => setBlockDate(e.target.value)}
                    className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] tabular-nums"
                  />
                </div>
                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Start Time
                  </label>
                  <input
                    type="time"
                    required
                    value={blockStartTime}
                    onChange={(e) => setBlockStartTime(e.target.value)}
                    className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] tabular-nums"
                  />
                </div>
                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Duration
                  </label>
                  <select
                    value={blockDuration}
                    onChange={(e) => setBlockDuration(parseInt(e.target.value, 10))}
                    className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] tabular-nums"
                  >
                    {[15, 25, 30, 45, 60, 90, 120, 180].map((m) => (
                      <option key={m} value={m}>
                        {m} minutes
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div className="flex flex-col gap-1">
                  <div className="flex items-center justify-between">
                    <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider">
                      Category Tag
                    </label>
                    <button
                      type="button"
                      onClick={() => setIsCustomCategoryOpen(!isCustomCategoryOpen)}
                      className="min-h-[44px] px-2 text-xs font-medium text-[var(--ember-text)] hover:underline"
                    >
                      {isCustomCategoryOpen ? 'Cancel' : '+ New Tag'}
                    </button>
                  </div>

                  {isCustomCategoryOpen ? (
                    <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line-strong)] flex flex-col gap-2">
                      <span className="text-[11px] font-medium text-[var(--warn)] uppercase tracking-wider">
                        Define Custom Tag
                      </span>
                      <div className="flex gap-2">
                        <input
                          type="text"
                          placeholder="Tag name (e.g. Client X, Research)..."
                          value={customCategoryName}
                          onChange={(e) => setCustomCategoryName(e.target.value)}
                          className="min-h-[44px] flex-1 py-2 px-2.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] outline-none"
                        />
                        <input
                          type="text"
                          value={customCategoryIcon}
                          onChange={(e) => setCustomCategoryIcon(e.target.value)}
                          maxLength={8}
                          aria-label="Custom tag marker"
                          className="min-h-[44px] w-20 py-2 px-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] text-center"
                        />
                      </div>
                      <div className="flex items-center justify-between gap-2 flex-wrap">
                        <div className="flex items-center gap-1.5">
                          <span className="text-[11px] text-[var(--text-2)]">Color:</span>
                          {[
                            'var(--ember)',
                            'var(--cat-body)',
                            'var(--ok)',
                            'var(--cat-mind)',
                            'var(--cat-learn)',
                            'var(--cat-people)',
                            'var(--danger)',
                          ].map(
                            (clr) => (
                              <button
                                key={clr}
                                type="button"
                                onClick={() => setCustomCategoryColor(clr)}
                                aria-label={`Select color ${clr}`}
                                className={`w-6 h-6 rounded-full border ${
                                  customCategoryColor === clr
                                    ? 'border-[var(--text)] ring-2 ring-[var(--text)]'
                                    : 'border-[var(--line)] opacity-75'
                                }`}
                                style={{ backgroundColor: clr }}
                              />
                            )
                          )}
                        </div>
                        <button
                          type="button"
                          onClick={() => {
                            if (!customCategoryName.trim()) return;
                            const newCatId = `custom_${Date.now()}_${Math.random()
                              .toString(36)
                              .slice(2, 6)}`;
                            const newCat = {
                              id: newCatId,
                              name: customCategoryName.trim(),
                              icon: customCategoryIcon,
                              colorClass: 'bg-[var(--surface-sunken)] text-[var(--text)] border-[var(--line)]',
                              hexColor: customCategoryColor,
                              isCustom: true,
                            };
                            setState((prev) => ({
                              ...prev,
                              customCategories: [...(prev.customCategories || []), newCat],
                            }));
                            setBlockCategory(newCatId);
                            setCustomCategoryName('');
                            setIsCustomCategoryOpen(false);
                            soundManager.playChime('success');
                            showToast(`Custom tag "${newCat.name}" created`);
                          }}
                          className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium"
                        >
                          Save Tag
                        </button>
                      </div>
                    </div>
                  ) : (
                    <select
                      value={blockCategory}
                      onChange={(e) => setBlockCategory(e.target.value)}
                      className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-none"
                    >
                      {allTimeBlockCategories.map((c) => (
                        <option key={c.id} value={c.id}>
                          {cleanOptionIcon(c.icon)}
                          {c.name} {c.isCustom ? '(Custom)' : ''}
                        </option>
                      ))}
                    </select>
                  )}
                </div>

                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Block Designation
                  </label>
                  <div className="grid grid-cols-3 gap-1 bg-[var(--surface-sunken)] p-1 rounded-xl border border-[var(--line)]">
                    {[
                      { id: 'flexible', label: 'Flexible' },
                      { id: 'fixed', label: 'Fixed' },
                      { id: 'protected', label: 'Protected' },
                    ].map((d) => (
                      <button
                        key={d.id}
                        type="button"
                        onClick={() => setBlockDesignation(d.id as TimeBlockDesignation)}
                        className={`min-h-[44px] py-1.5 rounded-lg text-xs font-medium flex items-center justify-center gap-1 transition-colors ${
                          blockDesignation === d.id
                            ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                            : 'text-[var(--text-2)] hover:text-[var(--text)]'
                        }`}
                      >
                        {d.id === 'protected' && <Shield className="w-3.5 h-3.5" />}
                        <span>{d.label}</span>
                      </button>
                    ))}
                  </div>
                </div>
              </div>

              <button
                type="submit"
                className="min-h-[44px] w-full py-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-semibold text-sm flex items-center justify-center gap-2 transition-opacity mt-2 tabular-nums"
              >
                <Plus className="w-4 h-4" />
                <span>Schedule Time Block (+10 XP)</span>
              </button>
            </form>
          )}

          {/* TAB 3: GOAL FORM */}
          {activeTab === 'goal' && (
            <form onSubmit={handleGoalSubmit} className="flex flex-col gap-4">
              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  Goal Title *
                </label>
                <input
                  type="text"
                  required
                  value={goalTitle}
                  onChange={(e) => setGoalTitle(e.target.value)}
                  placeholder="e.g. Master 30-Second Freestanding Handstand"
                  className="min-h-[44px] w-full py-2.5 px-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-[var(--text)] placeholder-[var(--text-3)] focus:border-[var(--line-strong)] outline-none"
                  autoFocus
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Transformation Domain
                  </label>
                  <select
                    value={goalDomain}
                    onChange={(e) => setGoalDomain(e.target.value)}
                    className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                  >
                    {CANONICAL_DOMAIN_SEEDS.map((d) => (
                      <option key={d.key} value={d.key}>
                        {d.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Pillar
                  </label>
                  <select
                    value={goalPillar}
                    onChange={(e) => setGoalPillar(e.target.value as TaskPillar)}
                    className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                  >
                    <option value="body">Body & Physical</option>
                    <option value="build">Build & Craft</option>
                    <option value="learn">Learn & Mind</option>
                  </select>
                </div>
              </div>

              <div>
                <div className="flex items-center justify-between mb-1.5">
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider">
                    Milestones (Step-by-Step)
                  </label>
                  <button
                    type="button"
                    onClick={() => setMilestones([...milestones, ''])}
                    className="min-h-[44px] px-2 text-xs font-medium text-[var(--ember-text)] hover:underline flex items-center gap-1"
                  >
                    <Plus className="w-3.5 h-3.5" />
                    <span>Add Milestone</span>
                  </button>
                </div>

                <div className="flex flex-col gap-2">
                  {milestones.map((m, idx) => (
                    <div key={idx} className="flex items-center gap-2">
                      <span className="w-6 h-6 rounded-full bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-medium flex items-center justify-center text-[var(--text-2)] shrink-0 tabular-nums">
                        {idx + 1}
                      </span>
                      <input
                        type="text"
                        value={m}
                        onChange={(e) => {
                          const updated = [...milestones];
                          updated[idx] = e.target.value;
                          setMilestones(updated);
                        }}
                        placeholder={`Milestone #${idx + 1} (e.g. 60-second chest-to-wall hold)`}
                        className="min-h-[44px] flex-1 py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-3)]"
                      />
                      {milestones.length > 1 && (
                        <button
                          type="button"
                          onClick={() => setMilestones(milestones.filter((_, i) => i !== idx))}
                          aria-label={`Remove milestone ${idx + 1}`}
                          className="min-h-[44px] min-w-[44px] w-11 h-11 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--danger)] flex items-center justify-center shrink-0"
                        >
                          <X className="w-4 h-4" />
                        </button>
                      )}
                    </div>
                  ))}
                </div>
              </div>

              <button
                type="submit"
                className="min-h-[44px] w-full py-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-semibold text-sm flex items-center justify-center gap-2 transition-opacity mt-2 tabular-nums"
              >
                <Target className="w-4 h-4" />
                <span>Establish Goal (+20 XP, +5 coins)</span>
              </button>
            </form>
          )}

          {/* TAB 4: HABIT ANCHOR FORM */}
          {activeTab === 'habit' && (
            <form onSubmit={handleHabitSubmit} className="flex flex-col gap-4">
              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  Habit Name *
                </label>
                <input
                  type="text"
                  required
                  value={habitName}
                  onChange={(e) => setHabitName(e.target.value)}
                  placeholder="e.g. 10-Minute Somatic Box Breathing Wave"
                  className="min-h-[44px] w-full py-2.5 px-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-[var(--text)] placeholder-[var(--text-3)] focus:border-[var(--line-strong)] outline-none"
                  autoFocus
                />
              </div>

              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  If-Then Cue Anchor (Gollwitzer 2006 · Optional)
                </label>
                <input
                  type="text"
                  value={habitIfThenCue}
                  onChange={(e) => setHabitIfThenCue(e.target.value)}
                  placeholder="e.g. After morning coffee at desk..."
                  className="min-h-[44px] w-full py-2.5 px-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-3)] focus:border-[var(--line-strong)] outline-none"
                />
              </div>

              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  Pillar
                </label>
                <div className="grid grid-cols-3 gap-2">
                  {[
                    { id: 'body', label: 'Body' },
                    { id: 'mind', label: 'Mind' },
                    { id: 'build', label: 'Build' },
                    { id: 'learn', label: 'Learn' },
                    { id: 'care', label: 'Care' },
                    { id: 'faith', label: 'Faith' },
                  ].map((p) => (
                    <button
                      key={p.id}
                      type="button"
                      onClick={() =>
                        setHabitPillar(p.id as 'learn' | 'build' | 'body' | 'mind' | 'care' | 'faith')
                      }
                      className={`min-h-[44px] py-2 rounded-xl text-xs font-medium transition-colors ${
                        habitPillar === p.id
                          ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                          : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)]'
                      }`}
                    >
                      {p.label}
                    </button>
                  ))}
                </div>
              </div>

              <label className="min-h-[44px] p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between gap-2 cursor-pointer">
                <div>
                  <div className="text-xs font-medium text-[var(--text)] flex items-center gap-1.5">
                    <BatteryLow className="w-4 h-4 text-[var(--warn)]" />
                    <span>Keep in Low-Energy Mode</span>
                  </div>
                  <div className="text-[11px] text-[var(--text-2)]">
                    Non-negotiable keystone that survives fatigue days
                  </div>
                </div>
                <input
                  type="checkbox"
                  checked={habitEssential}
                  onChange={(e) => setHabitEssential(e.target.checked)}
                  className="w-5 h-5 rounded accent-[var(--primary)] cursor-pointer shrink-0"
                />
              </label>

              <CustomIconField
                value={habitCustomIcon}
                defaultIcon="✨"
                label="Habit Icon"
                onChange={(icon) => setHabitCustomIcon(icon)}
              />

              <button
                type="submit"
                className="min-h-[44px] w-full py-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-semibold text-sm flex items-center justify-center gap-2 transition-opacity mt-2 tabular-nums"
              >
                <Sprout className="w-4 h-4" />
                <span>Anchor Habit (+10 XP)</span>
              </button>
            </form>
          )}

          {/* TAB 5: SKILL FOCUS */}
          {activeTab === 'skill' && (
            <form onSubmit={handleSkillSubmit} className="flex flex-col gap-4">
              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  Skill Focus Name *
                </label>
                <input
                  type="text"
                  required
                  value={skillName}
                  onChange={(e) => setSkillName(e.target.value)}
                  placeholder="e.g. Polyvagal Autonomic Regulation"
                  className="min-h-[44px] w-full py-2.5 px-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-[var(--text)] placeholder-[var(--text-3)] focus:border-[var(--line-strong)] outline-none"
                  autoFocus
                />
              </div>

              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  Category Pillar
                </label>
                <div className="grid grid-cols-3 gap-2">
                  {[
                    { id: 'learn', label: 'Learn' },
                    { id: 'build', label: 'Build' },
                    { id: 'body', label: 'Body' },
                  ].map((p) => (
                    <button
                      key={p.id}
                      type="button"
                      onClick={() => setSkillPillar(p.id as 'learn' | 'build' | 'body')}
                      className={`min-h-[44px] py-2 rounded-xl text-xs font-medium transition-colors ${
                        skillPillar === p.id
                          ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                          : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)]'
                      }`}
                    >
                      {p.label}
                    </button>
                  ))}
                </div>
              </div>

              <button
                type="submit"
                className="min-h-[44px] w-full py-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-semibold text-sm flex items-center justify-center gap-2 transition-opacity mt-2 tabular-nums"
              >
                <Brain className="w-4 h-4" />
                <span>Add Skill Focus (+15 XP)</span>
              </button>
            </form>
          )}

          {/* TAB 6: REMINDER FORM (NORMAL VS INTRUSIVE - payload logic preserved) */}
          {activeTab === 'reminder' && (
            <form onSubmit={handleReminderSubmit} className="flex flex-col gap-4">
              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  Reminder Title *
                </label>
                <input
                  type="text"
                  required
                  value={reminderTitle}
                  onChange={(e) => setReminderTitle(e.target.value)}
                  placeholder="e.g. Evening Wind Down, Critical Client Sync"
                  className="min-h-[44px] w-full py-2.5 px-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-[var(--text)] placeholder-[var(--text-3)] focus:border-[var(--line-strong)] outline-none"
                  autoFocus
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Date
                  </label>
                  <input
                    type="date"
                    required
                    value={reminderDate}
                    onChange={(e) => setReminderDate(e.target.value)}
                    className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] tabular-nums"
                  />
                </div>
                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Alert Time
                  </label>
                  <input
                    type="time"
                    required
                    value={reminderTime}
                    onChange={(e) => setReminderTime(e.target.value)}
                    className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] tabular-nums"
                  />
                </div>
              </div>

              {/* PER-REMINDER DELIVERY MODE: Normal vs Intrusive */}
              <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider">
                    How should this reminder alert you?
                  </span>
                  <span className="text-[10px] font-mono text-[var(--warn)] font-medium">
                    PER-REMINDER CHOICE
                  </span>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                  <button
                    type="button"
                    aria-pressed={reminderDeliveryMode === 'normal'}
                    onClick={() => {
                      setReminderDeliveryMode('normal');
                      soundManager.playChime('click');
                    }}
                    className={`min-h-[44px] p-3 rounded-xl border text-left transition-colors ${
                      reminderDeliveryMode === 'normal'
                        ? 'bg-[var(--surface)] border-[var(--ok)]'
                        : 'bg-[var(--surface)] border-[var(--line)] hover:border-[var(--line-strong)]'
                    }`}
                  >
                    <div className="flex items-center gap-2 mb-1">
                      <Bell className="w-4 h-4 text-[var(--ok)]" />
                      <span className="text-xs font-semibold text-[var(--text)]">Normal Mode</span>
                      {reminderDeliveryMode === 'normal' && (
                        <span className="ml-auto text-[10px] bg-[var(--primary)] text-[var(--on-primary)] px-1.5 py-0.5 rounded-md font-medium">
                          Active
                        </span>
                      )}
                    </div>
                    <p className="text-[11px] text-[var(--text-2)] leading-snug">
                      Standard status banner and gentle notification chime.
                    </p>
                  </button>

                  <button
                    type="button"
                    aria-pressed={reminderDeliveryMode === 'intrusive'}
                    onClick={() => {
                      setReminderDeliveryMode('intrusive');
                      soundManager.playChime('urgent');
                    }}
                    className={`min-h-[44px] p-3 rounded-xl border text-left transition-colors ${
                      reminderDeliveryMode === 'intrusive'
                        ? 'bg-[var(--surface)] border-[var(--danger)]'
                        : 'bg-[var(--surface)] border-[var(--line)] hover:border-[var(--line-strong)]'
                    }`}
                  >
                    <div className="flex items-center gap-2 mb-1">
                      <AlertTriangle className="w-4 h-4 text-[var(--danger)]" />
                      <span className="text-xs font-semibold text-[var(--danger)]">
                        Intrusive Alarm
                      </span>
                      {reminderDeliveryMode === 'intrusive' && (
                        <span className="ml-auto text-[10px] bg-[var(--danger)] text-[var(--on-danger)] px-1.5 py-0.5 rounded-md font-medium">
                          Active
                        </span>
                      )}
                    </div>
                    <p className="text-[11px] text-[var(--text-2)] leading-snug">
                      Full-screen takeover alarm that persists until snoozed or dismissed.
                    </p>
                  </button>
                </div>
              </div>

              <CustomIconField
                value={reminderCustomIcon}
                defaultIcon="🔔"
                label="Reminder Icon"
                onChange={(icon) => setReminderCustomIcon(icon)}
              />

              <CustomSoundField
                soundPreset={reminderSound}
                customAudioUrl={reminderCustomAudioUrl}
                defaultPreset="tibetan_bell"
                label="Alarm Sound"
                onChange={(next) => {
                  setReminderSound(next.soundPreset);
                  setReminderCustomAudioUrl(next.customAudioUrl);
                }}
              />

              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  Snooze Duration
                </label>
                <select
                  value={reminderSnooze}
                  onChange={(e) => setReminderSnooze(parseInt(e.target.value, 10))}
                  className="min-h-[44px] w-full py-2.5 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] tabular-nums"
                >
                  <option value="5">5 minutes</option>
                  <option value="10">10 minutes</option>
                  <option value="15">15 minutes</option>
                  <option value="30">30 minutes</option>
                </select>
              </div>

              <button
                type="submit"
                className={`min-h-[44px] w-full py-3 rounded-xl font-semibold text-sm flex items-center justify-center gap-2 transition-opacity mt-2 tabular-nums ${
                  reminderDeliveryMode === 'intrusive'
                    ? 'bg-[var(--danger)] text-[var(--on-danger)] hover:opacity-90'
                    : 'bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90'
                }`}
              >
                <Bell className="w-4 h-4" />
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
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  Concept / Insight Title *
                </label>
                <div className="flex gap-2">
                  <input
                    type="text"
                    value={wisdomEmoji}
                    onChange={(e) => setWisdomEmoji(e.target.value)}
                    maxLength={2}
                    placeholder="Tag"
                    className="min-h-[44px] w-14 text-center p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-[var(--text)]"
                    aria-label="Entity icon"
                    title="Entity icon"
                  />
                  <input
                    type="text"
                    required
                    value={wisdomTitle}
                    onChange={(e) => setWisdomTitle(e.target.value)}
                    placeholder="e.g. Parkinson's Law, Progressive Overload..."
                    className="min-h-[44px] flex-1 p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-3)] focus:outline-none focus:border-[var(--line-strong)]"
                  />
                </div>
              </div>

              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  Key Takeaway / Core Principle *
                </label>
                <textarea
                  required
                  rows={2}
                  value={wisdomTakeaway}
                  onChange={(e) => setWisdomTakeaway(e.target.value)}
                  placeholder="The synthesis of what you learned and why it matters..."
                  className="w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-3)] focus:outline-none focus:border-[var(--line-strong)]"
                />
              </div>

              <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5">
                <div className="text-xs font-medium text-[var(--ok)] flex items-center gap-1.5">
                  <Brain className="w-4 h-4" />
                  <span>Spaced Active Recall Card (SM-2)</span>
                </div>

                <div>
                  <label className="text-[11px] font-mono uppercase text-[var(--text-2)] block mb-1">
                    Question / Flashcard Prompt (optional)
                  </label>
                  <input
                    type="text"
                    value={wisdomRecallPrompt}
                    onChange={(e) => setWisdomRecallPrompt(e.target.value)}
                    placeholder="Leave blank to use title as flashcard question"
                    className="min-h-[44px] w-full p-2.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                  />
                </div>

                <div>
                  <label className="text-[11px] font-mono uppercase text-[var(--text-2)] block mb-1">
                    Answer / Back of Card (optional)
                  </label>
                  <input
                    type="text"
                    value={wisdomRecallAnswer}
                    onChange={(e) => setWisdomRecallAnswer(e.target.value)}
                    placeholder="Leave blank to use takeaway as flashcard answer"
                    className="min-h-[44px] w-full p-2.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Life Pillar
                  </label>
                  <select
                    value={wisdomPillar}
                    onChange={(e) =>
                      setWisdomPillar(
                        e.target.value as 'learn' | 'build' | 'body' | 'mind' | 'care' | 'faith' | 'system'
                      )
                    }
                    className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                  >
                    <option value="learn">Learn (Craft & Skill)</option>
                    <option value="build">Build (Work & Career)</option>
                    <option value="body">Body (Health & Fitness)</option>
                    <option value="mind">Mind (Psychology & Clarity)</option>
                    <option value="care">Care (Relationships)</option>
                    <option value="faith">Faith (Purpose & Spirit)</option>
                  </select>
                </div>

                <div>
                  <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                    Sub-Domain
                  </label>
                  <input
                    type="text"
                    value={wisdomDomain}
                    onChange={(e) => setWisdomDomain(e.target.value)}
                    placeholder="e.g. Cognitive Biases, Physiology..."
                    className="min-h-[44px] w-full py-2 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                  />
                </div>
              </div>

              <div>
                <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5">
                  Tags (comma separated)
                </label>
                <input
                  type="text"
                  value={wisdomTags}
                  onChange={(e) => setWisdomTags(e.target.value)}
                  placeholder="e.g. productivity, focus, habit"
                  className="min-h-[44px] w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                />
              </div>

              <button
                type="submit"
                className="min-h-[44px] w-full py-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-semibold text-sm flex items-center justify-center gap-2 transition-opacity mt-2 tabular-nums"
              >
                <Lightbulb className="w-4 h-4" />
                <span>Capture Learned Insight (+15 XP)</span>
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
                  className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5"
                >
                  System Name *
                </label>
                <input
                  id="quickadd-system-name"
                  type="text"
                  value={systemName}
                  onChange={(e) => setSystemName(e.target.value)}
                  placeholder="e.g. Evening Reading & Calm"
                  className="min-h-[44px] w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                  autoFocus
                />
              </div>

              <div>
                <label
                  htmlFor="quickadd-system-purpose"
                  className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5"
                >
                  Purpose / Why It Matters
                </label>
                <input
                  id="quickadd-system-purpose"
                  type="text"
                  value={systemPurpose}
                  onChange={(e) => setSystemPurpose(e.target.value)}
                  placeholder="e.g. Wind down mentally without screens"
                  className="min-h-[44px] w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                />
              </div>

              <div>
                <label
                  htmlFor="quickadd-system-trigger"
                  className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1"
                >
                  Anchor Cue / Trigger
                </label>
                <p className="text-[11px] text-[var(--text-2)] mb-1.5">
                  After [existing cue], I will do [action] in [place/context].
                </p>
                <input
                  id="quickadd-system-trigger"
                  type="text"
                  value={systemTrigger}
                  onChange={(e) => setSystemTrigger(e.target.value)}
                  placeholder="e.g. After making herbal tea, I will sit in the reading chair"
                  className="min-h-[44px] w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label
                    htmlFor="quickadd-system-min"
                    className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5"
                  >
                    Minimum Action (Hard Days) *
                  </label>
                  <input
                    id="quickadd-system-min"
                    type="text"
                    value={systemMinTitle}
                    onChange={(e) => setSystemMinTitle(e.target.value)}
                    placeholder="e.g. Read 1 paragraph"
                    className="min-h-[44px] w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                  />
                </div>

                <div>
                  <label
                    htmlFor="quickadd-system-std"
                    className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5"
                  >
                    Standard Action *
                  </label>
                  <input
                    id="quickadd-system-std"
                    type="text"
                    value={systemStdTitle}
                    onChange={(e) => setSystemStdTitle(e.target.value)}
                    placeholder="e.g. Read 10 pages"
                    className="min-h-[44px] w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                  />
                </div>
              </div>

              <div>
                <label
                  htmlFor="quickadd-system-recovery"
                  className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5"
                >
                  Recovery Plan (If Cue Missed)
                </label>
                <input
                  id="quickadd-system-recovery"
                  type="text"
                  value={systemRecovery}
                  onChange={(e) => setSystemRecovery(e.target.value)}
                  placeholder="e.g. Keep a pocket note and read 1 line before sleep"
                  className="min-h-[44px] w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                />
              </div>

              <div>
                <label
                  htmlFor="quickadd-system-practice"
                  className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-1.5"
                >
                  Link Existing Practice (Optional)
                </label>
                <select
                  id="quickadd-system-practice"
                  value={systemPracticeId}
                  onChange={(e) => setSystemPracticeId(e.target.value)}
                  className="min-h-[44px] w-full py-2.5 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                >
                  <option value="">No linked practice yet</option>
                  {(state.nodes || [])
                    .filter((n) => n.p !== '0' && !n.isArchived)
                    .map((node) => (
                      <option key={node.id} value={node.id}>
                        {cleanOptionIcon(node.e)}
                        {node.n}
                      </option>
                    ))}
                </select>
              </div>

              <button
                type="submit"
                className="min-h-[44px] w-full py-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-semibold text-sm flex items-center justify-center gap-2 transition-opacity mt-2 tabular-nums"
              >
                <Settings className="w-4 h-4" />
                <span>Create Life System (+30 XP)</span>
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
};
