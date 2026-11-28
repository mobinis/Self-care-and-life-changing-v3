import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { SeedData } from '../src/data/seedData';
import { storagePersistence, STORAGE_VERSION } from '../src/services/storagePersistence';
import type { AppState } from '../src/types';

describe('Milestone 9: Task A — Shared Data Architecture & Schema v21+ Migration', () => {
  it('STORAGE_VERSION constant is at least 21', () => {
    assert.ok(STORAGE_VERSION >= 21, `STORAGE_VERSION is ${STORAGE_VERSION}`);
  });

  it('SeedData.createInitialState() initializes complete Schema v21+ entity graph', () => {
    const state: AppState = SeedData.createInitialState();
    assert.equal(state.v, STORAGE_VERSION);

    // 1. Quiet Hour Schedules
    assert.ok(Array.isArray(state.quietHourSchedules), 'quietHourSchedules is array');
    assert.ok(state.quietHourSchedules.length >= 2, 'has default quiet hour schedules');
    const overnight = state.quietHourSchedules.find(q => q.id === 'quiet_overnight');
    assert.ok(overnight, 'overnight quiet schedule exists');
    assert.equal(overnight.startTime, '23:00');
    assert.equal(overnight.endTime, '07:00');
    assert.ok(overnight.allowedAlertLevels.includes('high_priority'));

    // 2. Exploration Items ("Things I Want To Do")
    assert.ok(Array.isArray(state.explorationItems), 'explorationItems is array');
    assert.ok(state.explorationItems.length >= 1, 'has seed exploration item');
    const pct = state.explorationItems[0];
    assert.ok(pct.title.includes('Pacific Crest Trail'));
    assert.ok(pct.researchQuestions.length >= 2);
    assert.ok(pct.subtasks.length >= 2);

    // 3. Theme Personalization Settings (Consolidated to 3 Ink & Ember Presets)
    assert.ok(state.themePersonalization, 'themePersonalization exists');
    assert.equal(state.themePersonalization.activePreset, 'ink_ember_default');
    assert.equal(state.themePersonalization.layoutDensity, 'comfortable');
    assert.equal(state.themePersonalization.accentColor, '#E4572E');
    assert.ok(
      ['wide', 'phone'].includes(state.themePersonalization.desktopLayoutMode || ''),
      'desktopLayoutMode is valid option'
    );

    // 4. Workout Preparation Timer Config
    assert.ok(state.workoutTimerConfig, 'workoutTimerConfig exists');
    assert.equal(state.workoutTimerConfig.preparationSeconds, 15);
    assert.equal(state.workoutTimerConfig.workSeconds, 45);
    assert.equal(state.workoutTimerConfig.restSeconds, 60);

    // 5. Compounding Metrics & Hierarchical Milestones
    assert.ok(Array.isArray(state.compoundingMetrics), 'compoundingMetrics is array');
    assert.ok(Array.isArray(state.hierarchicalMilestones), 'hierarchicalMilestones is array');
  });

  it('migrateToV21 upgrades a legacy v20 state seamlessly with zero data loss', () => {
    const v20State = SeedData.createInitialState() as any;
    v20State.v = 20;
    delete v20State.quietHourSchedules;
    delete v20State.advancedReminders;
    delete v20State.explorationItems;
    delete v20State.themePersonalization;
    delete v20State.workoutTimerConfig;
    delete v20State.compoundingMetrics;
    delete v20State.hierarchicalMilestones;

    // Simulate existing user habit and journal data
    v20State.nodes.push({ id: 'user_habit_1', p: 'body', e: '💧', n: 'Drink 2L Water', k: 'counter', g: 8, nature: 'habit', importance: 'high' });
    v20State.jr.push({ id: 'user_jr_1', d: '2026-11-04', c: 'Great session', m: 4, t: Date.now() });

    const migrated = storagePersistence.migrateToV21(v20State);

    // Assert version is bumped to 21
    assert.equal(migrated.v, 21);

    // Assert existing user data is preserved intact
    const customHabit = migrated.nodes.find(n => n.id === 'user_habit_1');
    assert.ok(customHabit, 'Existing user habit must be preserved');
    const customJournal = migrated.jr.find(j => j.id === 'user_jr_1');
    assert.ok(customJournal, 'Existing user journal entry must be preserved');

    // Assert v21 collections were provisioned
    assert.ok(Array.isArray(migrated.quietHourSchedules));
    assert.ok(migrated.quietHourSchedules.length >= 2);
    assert.ok(Array.isArray(migrated.explorationItems));
    assert.ok(migrated.themePersonalization);
    assert.ok(migrated.workoutTimerConfig);
  });

  it('ensureCompleteSchema upgrades through v20, v21 and current version', () => {
    const barebonesState: any = {
      v: 19,
      nodes: [{ id: 'core', p: '0', e: '🌟', n: 'Core', k: 'check', g: 1, nature: 'skill', importance: 'high' }],
      ev: [],
      jr: []
    };

    const completed = storagePersistence.ensureCompleteSchema(barebonesState);

    assert.equal(completed.v, STORAGE_VERSION);
    assert.ok(Array.isArray(completed.connectedDomains));
    assert.equal(completed.connectedDomains.length, 14);
    assert.ok(Array.isArray(completed.quietHourSchedules));
    assert.ok(completed.themePersonalization);
  });
});

describe('Milestone 9: Task X, Y, Z & B — Ink & Ember Design Tokens, Style Presets & Universal Tags', () => {
  it('STYLE_PRESETS provides all 3 consolidated Light+Dark Ink & Ember visual styles', async () => {
    const { STYLE_PRESETS, DENSITY_SETTINGS } = await import('../src/styles/designTokens');

    assert.equal(Object.keys(STYLE_PRESETS).length, 3);
    assert.ok(STYLE_PRESETS.ink_ember_default, 'ink_ember_default preset exists');
    assert.ok(STYLE_PRESETS.editorial_paper, 'editorial_paper preset exists');
    assert.ok(STYLE_PRESETS.compact_grid, 'compact_grid preset exists');

    assert.ok(DENSITY_SETTINGS.spacious, 'spacious density exists');
    assert.ok(DENSITY_SETTINGS.comfortable, 'comfortable density exists');
    assert.ok(DENSITY_SETTINGS.compact, 'compact density exists');
  });

  it('resolveScreenStyle applies global settings, screen overrides, and migrates legacy preset IDs', async () => {
    const { resolveScreenStyle } = await import('../src/styles/designTokens');

    const settings = {
      preset: 'modern_glass' as const,
      density: 'comfortable' as const,
      customAccentColor: null,
      soundTunePreference: 'calm_bell',
      enableHaptics: true,
      enablePersistentAlarmOverlay: true,
      screenOverrides: {
        workout: {
          preset: 'compact_productivity' as const,
          density: 'compact' as const,
        }
      }
    };

    // Legacy 'modern_glass' migrates seamlessly to 'ink_ember_default'
    const todayResolved = resolveScreenStyle('today', settings);
    assert.equal(todayResolved.preset.id, 'ink_ember_default');
    assert.equal(todayResolved.density.id, 'comfortable');

    // Legacy 'compact_productivity' override migrates seamlessly to 'compact_grid'
    const workoutResolved = resolveScreenStyle('workout', settings);
    assert.equal(workoutResolved.preset.id, 'compact_grid');
    assert.equal(workoutResolved.density.id, 'compact');
  });

  it('Shared tags can be added, queried, and categorized across modules', () => {
    const state = SeedData.createInitialState();
    assert.ok(Array.isArray(state.sharedTags));
    assert.ok(state.sharedTags.length >= 4);

    const fitnessTag = state.sharedTags.find(t => t.category === 'fitness');
    assert.ok(fitnessTag, 'Fitness tag category exists');
    assert.ok(fitnessTag.color, 'Tag has color');
  });
});
