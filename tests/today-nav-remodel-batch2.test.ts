import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import {
  resolveScreenMeta,
  resolveBottomNavGroup,
  pushNavHistory,
  resolveBackTab,
  getBackButtonLabel,
  buildTodayCommandCenterModel,
} from '../src/utils/todayNavigation';
import { completeOrReopenTimeBlock } from '../src/utils/timeBlockLifecycle';
import { SeedData } from '../src/data/seedData';
import type { AppState, TimeBlockTask } from '../src/types';
import type { NavigationTab } from '../src/context/AppContext';

const ROOT = path.resolve(import.meta.dirname, '..');
const readSrc = (rel: string) => fs.readFileSync(path.join(ROOT, rel), 'utf8');

function makeBlock(overrides: Partial<TimeBlockTask> & { id: string; title: string }): TimeBlockTask {
  return {
    category: 'deep-work',
    estimatedDurationMinutes: 30,
    date: '2026-12-01',
    completed: false,
    completedAt: null,
    inTimeline: true,
    ...overrides,
  };
}

describe('Batch 2: Navigation Resolution & History Stack (src/utils/todayNavigation.ts)', () => {
  it('1. resolveScreenMeta assigns distinct truthful titles to every specialist sub-screen', () => {
    const expectations: Array<[NavigationTab, string]> = [
      ['today', 'Cairn'],
      ['timeblocking', 'Time Blocking'],
      ['growth', 'Life Systems'],
      ['systems', 'Life Systems'],
      ['mindmap', 'Mind Map'],
      ['things_learned', 'Things I Learned'],
      ['skills', 'Domains & Skills'],
      ['learn', 'Feynman Recall'],
      ['books', 'Library · Books'],
      ['videos', 'Library · Videos'],
      ['studio', 'Transformation Studio'],
      ['body', 'Calisthenics & Body'],
      ['workout', 'Workout Hub'],
      ['insights', 'Insights'],
      ['stats', 'Progression & Stats'],
      ['reflect', 'Reflect & Journal'],
      ['journal', 'Daily Journal'],
      ['urge', 'Urge Surfing'],
      ['settings', 'Settings'],
    ];

    for (const [tab, expectedTitle] of expectations) {
      const meta = resolveScreenMeta(tab);
      assert.equal(meta.title, expectedTitle, `Expected title for ${tab} to be "${expectedTitle}"`);
      assert.ok(meta.subtitle.length > 0, `Expected non-empty subtitle for ${tab}`);
    }
  });

  it('2. resolveBottomNavGroup highlights the true parent tab and returns null on settings', () => {
    assert.equal(resolveBottomNavGroup('today'), 'today');
    assert.equal(resolveBottomNavGroup('timeblocking'), 'timeblocking');
    assert.equal(resolveBottomNavGroup('growth'), 'growth');
    assert.equal(resolveBottomNavGroup('systems'), 'growth');
    assert.equal(resolveBottomNavGroup('learn'), 'growth');
    assert.equal(resolveBottomNavGroup('mindmap'), 'growth');
    assert.equal(resolveBottomNavGroup('body'), 'growth');
    assert.equal(resolveBottomNavGroup('books'), 'growth');
    assert.equal(resolveBottomNavGroup('insights'), 'insights');
    assert.equal(resolveBottomNavGroup('reflect'), 'insights');
    assert.equal(resolveBottomNavGroup('urge'), 'insights');
    assert.equal(resolveBottomNavGroup('stats'), 'insights');
    assert.equal(resolveBottomNavGroup('settings'), null, 'Settings must not falsely highlight Home tab');
  });

  it('3. pushNavHistory & resolveBackTab trace multi-step navigation and safe fallback destinations', () => {
    let history: NavigationTab[] = [];
    history = pushNavHistory(history, 'today', 'insights');
    history = pushNavHistory(history, 'insights', 'urge');
    assert.deepEqual(history, ['today', 'insights']);

    // Deduplicate identical current transitions
    const duped = pushNavHistory(history, 'urge', 'urge');
    assert.deepEqual(duped, ['today', 'insights']);

    // Popping back from urge returns to insights, then today
    const step1 = resolveBackTab(history, 'urge');
    assert.equal(step1.targetTab, 'insights');
    assert.deepEqual(step1.nextHistory, ['today']);
    assert.equal(getBackButtonLabel(step1.targetTab), 'Back to Insights');

    const step2 = resolveBackTab(step1.nextHistory, 'insights');
    assert.equal(step2.targetTab, 'today');
    assert.deepEqual(step2.nextHistory, []);
    assert.equal(getBackButtonLabel(step2.targetTab), 'Back to Home');

    // Empty history uses semantic parent fallback instead of flattening everything to Home
    const emptyWorkoutBack = resolveBackTab([], 'workout');
    assert.equal(emptyWorkoutBack.targetTab, 'body');

    const emptyUrgeBack = resolveBackTab([], 'urge');
    assert.equal(emptyUrgeBack.targetTab, 'reflect');

    // Explicit jump back to today resets history
    assert.deepEqual(pushNavHistory(['insights'], 'reflect', 'today'), []);
  });
});

describe('Batch 2: Unified Today Command Center View Model', () => {
  const todayStr = '2026-12-01';

  function baseStateWithBlocks(blocks: TimeBlockTask[]): AppState {
    const state = SeedData.createInitialState();
    state.timeBlocks = blocks;
    state.connectedTimeBlocks = [];
    return state;
  }

  it('4. Separates happening now, next, planned, and completed blocks and transitions cleanly on completion', () => {
    const state = baseStateWithBlocks([
      makeBlock({
        id: 'tb_done',
        title: 'Morning planning',
        scheduledTime: '08:00',
        plannedEndTime: '08:20',
        estimatedDurationMinutes: 20,
        completed: true,
        completedAt: Date.now() - 3600_000,
        status: 'completed',
      }),
      makeBlock({
        id: 'tb_1',
        title: 'Write architecture spec',
        scheduledTime: '09:00',
        plannedEndTime: '10:00',
        estimatedDurationMinutes: 60,
        status: 'in-progress',
      }),
      makeBlock({
        id: 'tb_2',
        title: 'Code review & tests',
        scheduledTime: '10:30',
        plannedEndTime: '11:15',
        estimatedDurationMinutes: 45,
      }),
      makeBlock({
        id: 'tb_3',
        title: 'Evening wind-down',
        scheduledTime: '20:00',
        plannedEndTime: '20:30',
        estimatedDurationMinutes: 30,
      }),
    ]);

    const activeModel = buildTodayCommandCenterModel(state, { todayStr, nowMinutes: 560 });
    assert.equal(activeModel.scheduleStatus, 'active');
    assert.equal(activeModel.nowBlock?.block.id, 'tb_1');
    assert.equal(activeModel.nextBlock?.block.id, 'tb_2');
    assert.deepEqual(
      activeModel.plannedBlocks.map(p => p.block.id),
      ['tb_3']
    );
    assert.deepEqual(
      activeModel.completedBlocks.map(c => c.block.id),
      ['tb_done']
    );
    assert.equal(activeModel.quickStats.openBlocks, 3);
    assert.equal(activeModel.quickStats.completedBlocks, 1);

    // Completing tb_1 via canonical Batch 1 action promotes tb_2 to Next cleanly
    const completed1 = completeOrReopenTimeBlock(state.timeBlocks || [], 'tb_1', {
      completedAtMs: Date.now(),
    });
    state.timeBlocks = completed1.tasks;

    const afterFirstDone = buildTodayCommandCenterModel(state, { todayStr, nowMinutes: 560 });
    assert.equal(afterFirstDone.scheduleStatus, 'upcoming');
    assert.equal(afterFirstDone.nowBlock, null);
    assert.equal(afterFirstDone.nextBlock?.block.id, 'tb_2');
    assert.deepEqual(
      afterFirstDone.plannedBlocks.map(p => p.block.id),
      ['tb_3']
    );
    assert.equal(afterFirstDone.completedBlocksCount, 2);

    // Completing remaining open blocks transitions Today cleanly to all_done
    state.timeBlocks = completeOrReopenTimeBlock(state.timeBlocks, 'tb_2', { completedAtMs: Date.now() }).tasks;
    state.timeBlocks = completeOrReopenTimeBlock(state.timeBlocks, 'tb_3', { completedAtMs: Date.now() }).tasks;

    const doneModel = buildTodayCommandCenterModel(state, { todayStr, nowMinutes: 560 });
    assert.equal(doneModel.scheduleStatus, 'all_done');
    assert.equal(doneModel.primaryBlock, null);
    assert.equal(doneModel.nowBlock, null);
    assert.equal(doneModel.nextBlock, null);
    assert.equal(doneModel.plannedBlocks.length, 0);
    assert.equal(doneModel.completedBlocksCount, 4);
    assert.equal(doneModel.quickStats.openBlocks, 0);
  });

  it('5. Distinguishes upcoming, recovery_only, unscheduled_only, empty, and low-energy schedule states', () => {
    // Upcoming
    const upcomingModel = buildTodayCommandCenterModel(
      baseStateWithBlocks([
        makeBlock({
          id: 'tb_up',
          title: 'Afternoon walk',
          scheduledTime: '15:00',
          plannedEndTime: '15:30',
          estimatedDurationMinutes: 30,
        }),
      ]),
      { todayStr, nowMinutes: 600 }
    );
    assert.equal(upcomingModel.scheduleStatus, 'upcoming');
    assert.equal(upcomingModel.primaryBlock?.block.id, 'tb_up');
    assert.equal(upcomingModel.nextBlock?.block.id, 'tb_up');
    assert.equal(upcomingModel.nowBlock, null);

    // Missed / Recovery only (nowMinutes past plannedEndTime)
    const recoveryModel = buildTodayCommandCenterModel(
      baseStateWithBlocks([
        makeBlock({
          id: 'tb_missed',
          title: 'Morning stretch',
          scheduledTime: '07:00',
          plannedEndTime: '07:20',
          estimatedDurationMinutes: 20,
        }),
      ]),
      { todayStr, nowMinutes: 600 }
    );
    assert.equal(recoveryModel.scheduleStatus, 'recovery_only');
    assert.equal(recoveryModel.primaryBlock?.block.id, 'tb_missed');
    assert.equal(recoveryModel.recoveryBlocks.length, 1);

    // Unscheduled backlog only
    const unscheduledModel = buildTodayCommandCenterModel(
      baseStateWithBlocks([
        makeBlock({
          id: 'tb_backlog',
          title: 'Inbox zero pass',
          scheduledTime: undefined,
          plannedEndTime: undefined,
          inTimeline: false,
        }),
      ]),
      { todayStr, nowMinutes: 600 }
    );
    assert.equal(unscheduledModel.scheduleStatus, 'unscheduled_only');
    assert.equal(unscheduledModel.unscheduledBlocks.length, 1);

    // Empty + Low Energy flag
    const lowEnergyEmptyState = baseStateWithBlocks([]);
    lowEnergyEmptyState.lowEnergyMode = true;
    const emptyModel = buildTodayCommandCenterModel(lowEnergyEmptyState, {
      todayStr,
      nowMinutes: 600,
    });
    assert.equal(emptyModel.scheduleStatus, 'empty');
    assert.equal(emptyModel.lowEnergyMode, true);
    assert.equal(emptyModel.primaryBlock, null);
  });
});

describe('Batch 2: Shell, ActionSheet, HeaderBar & TodayScreen Real Wiring Invariants', () => {
  it('6. ActionSheet wires onOpenFocusTimer to a Focus Timer card and Footer Backup Hub', () => {
    const src = readSrc('src/components/ActionSheet.tsx');
    assert.ok(src.includes('onOpenFocusTimer()'), 'ActionSheet must invoke onOpenFocusTimer()');
    assert.ok(src.includes('Focus Timer'), 'ActionSheet must expose Focus Timer button');
    assert.ok(src.includes('setIsReminderModalOpen(true)'), 'ActionSheet must wire Reminders & Cues');
  });

  it('7. TodayScreen renders clear Now/Next/Planned/Completed layers, loading/error guards, and canonical lifecycle actions', () => {
    const src = readSrc('src/screens/TodayScreen.tsx');
    assert.ok(src.includes('buildTodayCommandCenterModel'), 'TodayScreen must use buildTodayCommandCenterModel');
    assert.ok(src.includes('completeOrReopenTimeBlock'), 'TodayScreen must use canonical completeOrReopenTimeBlock');
    assert.ok(src.includes('updateTimeBlocks('), 'TodayScreen must persist block updates via updateTimeBlocks');
    assert.ok(src.includes('Happening now'), 'TodayScreen must label Happening now section');
    assert.ok(src.includes('Planned today'), 'TodayScreen must label Planned today section');
    assert.ok(src.includes('Completed today'), 'TodayScreen must expose Completed today summary');
    assert.ok(src.includes('Loading your day...'), 'TodayScreen must guard initial loading state');
    assert.ok(src.includes("Could not load today&apos;s plan"), 'TodayScreen must provide inline error recovery state');
    assert.equal(src.includes('Low Load'), false, 'Calm MVD banner must not include boxed Low Load pill');
  });

  it('8. HeaderBar deduplicates Low-Energy and MVD menu controls into a single unified toggle', () => {
    const headerSrc = readSrc('src/components/HeaderBar.tsx');
    assert.ok(headerSrc.includes('Low-Energy / MVD'), 'HeaderBar should show unified Low-Energy / MVD toggle');
    assert.equal(headerSrc.includes("<div>{state.lowEnergyMode ? 'Disable Low-Energy' : 'Low-Energy Mode'}</div>"), false, 'HeaderBar must not render a duplicate Low-Energy menu item');
    assert.ok(headerSrc.includes('resolveScreenMeta(activeTab)'), 'HeaderBar must resolve exact active screen title');
  });
});
