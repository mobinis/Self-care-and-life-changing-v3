import test from 'node:test';
import assert from 'node:assert/strict';
import {
  getTodayFocusSummary,
  compileDailyAccomplishments,
  handleCrossEntityCompletion
} from '../src/utils/crossScreenSyncEngine';
import { AppState, ConnectedTimeBlock, NodeItem, RoadmapStep, RoadmapGoal, UrgeItem } from '../src/types';

function createMockAppState(): AppState {
  return {
    v: 20,
    nodes: [
      {
        id: 'habit_1',
        n: 'Morning Hydration',
        p: 'vitality',
        e: '💧',
        k: 'check',
        g: 1,
        nature: 'habit',
        importance: 'medium'
      },
      {
        id: 'habit_2',
        n: 'Deep Focus Coding',
        p: 'wisdom',
        e: '💻',
        k: 'check',
        g: 1,
        nature: 'skill',
        importance: 'high'
      }
    ],
    ev: [
      { t: Date.now(), d: '2026-11-03', n: 'habit_1', c: 1, x: 15 }
    ],
    jr: [],
    rm: [],
    st: [],
    urges: [
      {
        id: 'urge_1',
        d: '2026-11-03',
        tm: '15:30',
        trigger: 'Midday Sugar Cravings',
        level: 7,
        want: 'Snack box',
        choice: 'Breathwork and herbal tea',
        note: 'Wave peaked in 4 minutes',
        preIntensity: 8,
        postIntensity: 2,
        somaticSensations: ['chest tension'],
        contextTags: ['stress'],
        outcomeStatus: 'SURFED',
        durationSeconds: 300,
        coinsEarned: 5,
        xpEarned: 20
      }
    ],
    learnStack: [],
    goodDeeds: [],
    rewardShop: [],
    weeklyReviews: [],
    dailyThreeStreak: { cur: 3, best: 7, lastCompletedDate: '2026-11-02' },
    snapshots: [],
    lowEnergyMode: false,
    lowEnergyEssentialIds: [],
    restDayTokens: 3,
    usedRestDays: [],
    lastVisitDate: '2026-11-02',
    comebackBonus: null,
    coins: 50,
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
    roadmapGoals: [
      {
        id: 'goal_app_launch',
        title: 'Ship BloomQuest v20',
        description: 'Complete all milestones',
        priority: 'urgent',
        status: 'in_progress',
        tagIds: [],
        notes: '',
        createdAt: Date.now(),
        updatedAt: Date.now()
      }
    ],
    roadmapSteps: [
      {
        id: 'step_cross_screen',
        goalId: 'goal_app_launch',
        title: 'Implement cross-screen sync engine',
        notes: 'BQ-013 milestone 4',
        isCompleted: true,
        order: 1,
        tagIds: [],
        createdAt: Date.now(),
        updatedAt: Date.now()
      }
    ],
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
    connectedTimeBlocks: [
      {
        id: 'tb_1',
        title: 'Morning Deep Architecture',
        date: '2026-11-03',
        startTime: '09:00',
        endTime: '10:00',
        durationMinutes: 60,
        category: 'deep-work',
        energyLevel: 'high',
        isCompleted: true,
        createdAt: Date.now(),
        updatedAt: Date.now()
      },
      {
        id: 'tb_2',
        title: 'Afternoon Sprint Review',
        date: '2026-11-03',
        startTime: '14:00',
        endTime: '15:00',
        durationMinutes: 60,
        category: 'deep-work',
        energyLevel: 'medium',
        isCompleted: false,
        createdAt: Date.now(),
        updatedAt: Date.now()
      },
      {
        id: 'tb_3',
        title: 'Evening Mobility & Wind Down',
        date: '2026-11-03',
        startTime: '19:00',
        endTime: '19:30',
        durationMinutes: 30,
        category: 'mindfulness',
        energyLevel: 'recovery',
        isCompleted: false,
        createdAt: Date.now(),
        updatedAt: Date.now()
      }
    ],
    progressEvents: []
  };
}

test('BQ-013: getTodayFocusSummary identifies active and next upcoming block accurately', () => {
  const state = createMockAppState();

  // Test at 14:15 (during tb_2)
  const summaryAt1415 = getTodayFocusSummary(state, '2026-11-03', 14 * 60 + 15);
  assert.equal(summaryAt1415.totalBlocks, 3);
  assert.equal(summaryAt1415.completedBlocks, 1);
  assert.equal(summaryAt1415.completionPercent, 33);
  assert.ok(summaryAt1415.activeBlock !== null);
  assert.equal(summaryAt1415.activeBlock?.id, 'tb_2');
  assert.ok(summaryAt1415.nextUpcomingBlock !== null);
  assert.equal(summaryAt1415.nextUpcomingBlock?.id, 'tb_3');

  // Test at 11:00 (between tb_1 and tb_2)
  const summaryAt1100 = getTodayFocusSummary(state, '2026-11-03', 11 * 60);
  assert.equal(summaryAt1100.activeBlock, null);
  assert.equal(summaryAt1100.nextUpcomingBlock?.id, 'tb_2');

  // Test habits calculation
  assert.equal(summaryAt1100.totalHabitsCount, 2);
  assert.equal(summaryAt1100.completedHabitsCount, 1); // habit_1 done in ev
  assert.equal(summaryAt1100.habitsPercent, 50);
});

test('BQ-013: compileDailyAccomplishments formats structured markdown reflection snippet', () => {
  const state = createMockAppState();
  const acc = compileDailyAccomplishments(state, '2026-11-03');

  assert.equal(acc.completedBlocks.length, 1);
  assert.equal(acc.completedBlocks[0].title, 'Morning Deep Architecture');
  assert.equal(acc.completedHabits.length, 1);
  assert.equal(acc.completedHabits[0].title, 'Morning Hydration');
  assert.equal(acc.completedSteps.length, 1);
  assert.equal(acc.completedSteps[0].title, 'Implement cross-screen sync engine');
  assert.equal(acc.surfedUrges.length, 1);
  assert.equal(acc.surfedUrges[0].trigger, 'Midday Sugar Cravings');

  // Verify journal snippet formatting
  assert.match(acc.formattedJournalSnippet, /Daily Accomplishments \(2026-11-03\)/);
  assert.match(acc.formattedJournalSnippet, /Morning Deep Architecture/);
  assert.match(acc.formattedJournalSnippet, /Morning Hydration/);
  assert.match(acc.formattedJournalSnippet, /Implement cross-screen sync engine/);
  assert.match(acc.formattedJournalSnippet, /Midday Sugar Cravings/);
  assert.match(acc.formattedJournalSnippet, /\+15 XP/);
});

test('BQ-013: handleCrossEntityCompletion updates state and emits canonical progress event', () => {
  const state = createMockAppState();
  const res = handleCrossEntityCompletion(state, 'task', 'tb_2', '2026-11-03');

  const updatedTb2 = res.updatedState.connectedTimeBlocks?.find(b => b.id === 'tb_2');
  assert.equal(updatedTb2?.isCompleted, true);
  assert.equal(res.xpEarned, 20);
  assert.equal(res.coinsEarned, 5);
  assert.equal(res.updatedState.coins, 55); // 50 + 5
  assert.equal(res.updatedState.progressEvents?.length, 1);
  assert.equal(res.updatedState.progressEvents?.[0].sourceEntityType, 'task');
});
