import test from 'node:test';
import assert from 'node:assert/strict';
import {
  parseDurationLabelToMinutes,
  createSchedulePrefillFromSkill,
  createSchedulePrefillFromBook,
  createSchedulePrefillFromVideo,
  createSchedulePrefillFromRoadmapStep,
  createSchedulePrefillFromStudyTopic,
  injectPrefilledBlockIntoState
} from '../src/utils/recordInterconnectionHelpers';
import {
  NodeItem,
  BookResourceItem,
  VideoResourceItem,
  RoadmapStep,
  RoadmapGoal,
  StudyTopic,
  AppState
} from '../src/types';

test('BQ-012: parseDurationLabelToMinutes handles varying duration string formats', () => {
  assert.equal(parseDurationLabelToMinutes('45m'), 45);
  assert.equal(parseDurationLabelToMinutes('1h 15m'), 75);
  assert.equal(parseDurationLabelToMinutes('2 hours'), 120);
  assert.equal(parseDurationLabelToMinutes('30 min'), 30);
  assert.equal(parseDurationLabelToMinutes('25'), 25);
  assert.equal(parseDurationLabelToMinutes('', 35), 35);
  assert.equal(parseDurationLabelToMinutes(undefined, 40), 40);
});

test('BQ-012: createSchedulePrefillFromSkill maps skill/habit parameters appropriately', () => {
  const skillNode: NodeItem = {
    id: 'skill_test_1',
    n: 'Deep TypeScript Architecture',
    p: 'wisdom',
    e: '💻',
    k: 'count',
    g: 10,
    nature: 'skill',
    importance: 'critical',
    note: 'Build scalable modules'
  };

  const prefillSkill = createSchedulePrefillFromSkill(skillNode, '2026-11-04', '10:00');
  assert.equal(prefillSkill.sourceType, 'skill');
  assert.equal(prefillSkill.title, '⚡ Skill: Deep TypeScript Architecture');
  assert.equal(prefillSkill.duration, 45); // critical importance -> 45m
  assert.equal(prefillSkill.category, 'deep-work');
  assert.equal(prefillSkill.date, '2026-11-04');
  assert.equal(prefillSkill.startTime, '10:00');
  assert.equal(prefillSkill.linkedSkillId, 'skill_test_1');

  const habitNode: NodeItem = {
    id: 'habit_test_2',
    n: 'Morning Hydration',
    p: 'vitality',
    e: '💧',
    k: 'check',
    g: 1,
    nature: 'habit',
    importance: 'low',
    ifThenAnchor: 'After waking up'
  };

  const prefillHabit = createSchedulePrefillFromSkill(habitNode);
  assert.equal(prefillHabit.sourceType, 'habit');
  assert.equal(prefillHabit.title, '🌿 Habit: Morning Hydration');
  assert.equal(prefillHabit.duration, 15); // low importance -> 15m
  assert.equal(prefillHabit.category, 'fitness'); // vitality pillar -> fitness
  assert.match(prefillHabit.notes, /After waking up/);
});

test('BQ-012: createSchedulePrefillFromBook and Video formats titles and metadata', () => {
  const book: BookResourceItem = {
    id: 'book_atomic',
    title: 'Atomic Habits',
    author: 'James Clear',
    color: '#87A96B',
    chapters: []
  };

  const bookPrefill = createSchedulePrefillFromBook(book, 'The 1% Rule');
  assert.equal(bookPrefill.sourceType, 'book');
  assert.equal(bookPrefill.title, '📖 Read: Atomic Habits — The 1% Rule');
  assert.equal(bookPrefill.category, 'learning');
  assert.equal(bookPrefill.duration, 30);
  assert.match(bookPrefill.notes, /James Clear/);

  const video: VideoResourceItem = {
    id: 'vid_sleep',
    title: 'Master Your Sleep Protocol',
    url: 'https://youtube.com/watch?v=123',
    category: 'vitality',
    durationLabel: '1h 10m',
    description: 'Dr. Huberman on circadian rhythms',
    thumbnailEmoji: '🌙',
    tags: ['sleep', 'neuroscience'],
    isFavorite: true,
    instructor: 'Dr. Andrew Huberman'
  };

  const videoPrefill = createSchedulePrefillFromVideo(video);
  assert.equal(videoPrefill.sourceType, 'video');
  assert.equal(videoPrefill.title, '🎥 Masterclass: Master Your Sleep Protocol');
  assert.equal(videoPrefill.duration, 70); // 1h 10m -> 70m
  assert.match(videoPrefill.notes, /Dr. Andrew Huberman/);
});

test('BQ-012: createSchedulePrefillFromRoadmapStep and StudyTopic preserves linkages', () => {
  const goal: RoadmapGoal = {
    id: 'goal_run_5k',
    title: 'Run a 5K under 25 mins',
    description: 'Cardio progression',
    priority: 'high',
    status: 'in_progress',
    tagIds: [],
    notes: 'Goal notes',
    createdAt: Date.now(),
    updatedAt: Date.now(),
    linkedSkillId: 'skill_running'
  };

  const step: RoadmapStep = {
    id: 'step_interval_1',
    goalId: 'goal_run_5k',
    title: 'Interval Sprint 4x400m',
    durationMinutes: 40,
    tagIds: [],
    notes: 'Warmup 5m then sprint',
    isCompleted: false,
    order: 1,
    createdAt: Date.now(),
    updatedAt: Date.now()
  };

  const stepPrefill = createSchedulePrefillFromRoadmapStep(step, goal);
  assert.equal(stepPrefill.sourceType, 'roadmap_step');
  assert.equal(stepPrefill.title, '🎯 Step: Interval Sprint 4x400m [Goal: Run a 5K under 25 mins]');
  assert.equal(stepPrefill.duration, 40);
  assert.equal(stepPrefill.linkedGoalId, 'goal_run_5k');
  assert.equal(stepPrefill.linkedSkillId, 'skill_running');

  const topic: StudyTopic = {
    id: 'topic_anatomy',
    n: 'Anatomy of the Human Core',
    ph: 2,
    s: 3,
    due: Date.now()
  };

  const topicPrefill = createSchedulePrefillFromStudyTopic(topic);
  assert.equal(topicPrefill.sourceType, 'active_recall');
  assert.equal(topicPrefill.title, '🧠 Recall: Anatomy of the Human Core');
  assert.equal(topicPrefill.category, 'learning');
  assert.equal(topicPrefill.duration, 20);
});

test('BQ-012: injectPrefilledBlockIntoState creates ConnectedTimeBlock and records event', () => {
  const mockState: AppState = {
    v: 20,
    nodes: [],
    ev: [],
    jr: [],
    rm: [],
    st: [],
    urges: [],
    learnStack: [],
    goodDeeds: [],
    rewardShop: [],
    weeklyReviews: [],
    dailyThreeStreak: { cur: 0, best: 0, lastCompletedDate: '' },
    snapshots: [],
    lowEnergyMode: false,
    lowEnergyEssentialIds: [],
    restDayTokens: 3,
    usedRestDays: [],
    lastVisitDate: '',
    comebackBonus: null,
    coins: 100,
    routines: [],
    habitStacks: [],
    activeMomentumHabitId: null,
    aiChatHistory: [],
    antiGoals: [],
    activeSprint: null,
    circadianConfig: { wakeTime: '06:30', windDownMinutes: 60, targetSleepTime: '22:30' },
    habitContracts: [],
    penaltyVaultCoins: 0,
    weeklyQuests: [],
    isDarkMode: true,
    videoResources: [],
    bookResources: [],
    pinLockEnabled: false,
    pinHash: '',
    lockJournal: false,
    lockUrges: false,
    lockAppLaunch: false,
    roadmapGoals: [],
    roadmapSteps: [],
    roadmapTags: [],
    measurableTargets: [],
    activityRecords: [],
    sharedTags: [],
    exerciseLibrary: [],
    workoutTemplates: [],
    workoutSessions: [],
    readingSessions: [],
    screenTimeSessions: [],
    screenTimeApps: [],
    impactDeeds: [],
    relationshipContacts: [],
    connectedTimeBlocks: []
  };

  const prefill = {
    title: '⚡ Skill: Deep Focus Programming',
    category: 'deep-work',
    duration: 50,
    date: '2026-11-03',
    startTime: '10:00',
    notes: 'Test execution block',
    sourceType: 'skill' as const,
    sourceId: 'skill_prog_1',
    linkedSkillId: 'skill_prog_1'
  };

  const result = injectPrefilledBlockIntoState(mockState, prefill);
  assert.equal(result.updatedState.connectedTimeBlocks?.length, 1);
  assert.equal(result.createdBlock.title, '⚡ Skill: Deep Focus Programming');
  assert.equal(result.createdBlock.startTime, '10:00');
  assert.equal(result.createdBlock.endTime, '10:50');
  assert.equal(result.createdBlock.linkedSkillId, 'skill_prog_1');
  assert.equal(result.createdTask.actualDurationMinutes, 50);
  assert.ok((result.updatedState.progressEvents || []).length > 0);
});
