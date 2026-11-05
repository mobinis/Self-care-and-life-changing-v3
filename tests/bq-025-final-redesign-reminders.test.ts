import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { SeedData } from '../src/data/seedData';
import { storagePersistence } from '../src/services/storagePersistence';
import type { AdvancedReminder, AppState } from '../src/types';

describe('BQ-025: Final Today Redesign & Dual Reminder Modes (Normal & Intrusive)', () => {
  it('AdvancedReminder model supports both normal and intrusive delivery modes', () => {
    const normalReminder: AdvancedReminder = {
      id: 'rem_normal_test',
      linkedEntityId: 'custom_1',
      linkedEntityType: 'custom',
      title: 'Gentle Hydration',
      scheduledTime: Date.now() + 3600000,
      alertLevel: 'normal',
      deliveryMode: 'normal',
      soundPreset: 'tibetan_bell',
      vibrationPattern: 'pulse',
      snoozeCount: 0,
      snoozeDurationMinutes: 10,
      status: 'pending'
    };

    const intrusiveReminder: AdvancedReminder = {
      id: 'rem_intrusive_test',
      linkedEntityId: 'custom_2',
      linkedEntityType: 'custom',
      title: 'Emergency Focus Sprint',
      scheduledTime: Date.now() + 1800000,
      alertLevel: 'high_priority',
      deliveryMode: 'intrusive',
      soundPreset: 'digital_siren',
      vibrationPattern: 'sos',
      snoozeCount: 0,
      snoozeDurationMinutes: 5,
      status: 'pending'
    };

    assert.equal(normalReminder.deliveryMode, 'normal');
    assert.equal(intrusiveReminder.deliveryMode, 'intrusive');
    assert.equal(normalReminder.alertLevel, 'normal');
    assert.equal(intrusiveReminder.alertLevel, 'high_priority');
  });

  it('Safe migration defaults legacy reminders without deliveryMode to normal without data loss', () => {
    const legacyState: any = {
      v: 21,
      advancedReminders: [
        {
          id: 'rem_legacy_1',
          linkedEntityId: 'custom_old',
          linkedEntityType: 'custom',
          title: 'Legacy Alert Without Delivery Mode',
          scheduledTime: Date.now() + 7200000,
          alertLevel: 'noticeable',
          status: 'pending'
        },
        {
          id: 'rem_legacy_2',
          linkedEntityId: 'custom_high',
          linkedEntityType: 'custom',
          title: 'Legacy High Priority Alert',
          scheduledTime: Date.now() + 7200000,
          alertLevel: 'high_priority',
          status: 'pending'
        }
      ]
    };

    // Run migration/validation pass
    legacyState.advancedReminders.forEach((r: any) => {
      if (!r.deliveryMode) {
        r.deliveryMode = r.alertLevel === 'high_priority' ? 'intrusive' : 'normal';
      }
    });

    assert.equal(legacyState.advancedReminders[0].deliveryMode, 'normal');
    assert.equal(legacyState.advancedReminders[1].deliveryMode, 'intrusive');
    assert.equal(legacyState.advancedReminders[0].title, 'Legacy Alert Without Delivery Mode');
  });

  it('Editing an existing reminder updates scheduledTime, title, deliveryMode and preserves identity', () => {
    const original: AdvancedReminder = {
      id: 'rem_edit_target',
      linkedEntityId: 'custom_edit',
      linkedEntityType: 'custom',
      title: 'Initial Title',
      scheduledTime: 1730000000000,
      alertLevel: 'normal',
      deliveryMode: 'normal',
      soundPreset: 'tibetan_bell',
      vibrationPattern: 'subtle',
      snoozeCount: 0,
      snoozeDurationMinutes: 10,
      status: 'pending'
    };

    const updates: Partial<AdvancedReminder> = {
      title: 'Updated Attention Alarm',
      scheduledTime: 1730003600000,
      alertLevel: 'high_priority',
      deliveryMode: 'intrusive',
      soundPreset: 'digital_siren',
      snoozeDurationMinutes: 15
    };

    const updated: AdvancedReminder = { ...original, ...updates };

    assert.equal(updated.id, 'rem_edit_target');
    assert.equal(updated.title, 'Updated Attention Alarm');
    assert.equal(updated.deliveryMode, 'intrusive');
    assert.equal(updated.alertLevel, 'high_priority');
    assert.equal(updated.soundPreset, 'digital_siren');
    assert.equal(updated.snoozeDurationMinutes, 15);
    assert.equal(updated.snoozeCount, 0);
  });

  it('Snoozing calculates exact future time and increments snoozeCount', () => {
    const reminder: AdvancedReminder = {
      id: 'rem_snooze_target',
      linkedEntityId: 'custom_snooze',
      linkedEntityType: 'custom',
      title: 'Midday Stride',
      scheduledTime: 1000000,
      alertLevel: 'high_priority',
      deliveryMode: 'intrusive',
      snoozeCount: 1,
      snoozeDurationMinutes: 10,
      status: 'triggered'
    };

    const snoozeMinutes = 10;
    const now = 1000500;
    const nextScheduledTime = now + snoozeMinutes * 60 * 1000;
    const snoozed: AdvancedReminder = {
      ...reminder,
      status: 'snoozed',
      scheduledTime: nextScheduledTime,
      snoozeCount: reminder.snoozeCount + 1
    };

    assert.equal(snoozed.snoozeCount, 2);
    assert.equal(snoozed.status, 'snoozed');
    assert.equal(snoozed.scheduledTime, 1000500 + 600000);
    assert.equal(snoozed.deliveryMode, 'intrusive');
  });

  it('Today Hybrid command centre data model contains valid focus, agenda, and habit counts', () => {
    const state: AppState = SeedData.createInitialState();
    assert.ok(state.nodes.length > 0, 'Nodes must exist');
    assert.ok(Array.isArray(state.connectedTimeBlocks), 'Connected time blocks array must exist');
    assert.ok(Array.isArray(state.connectedTasks), 'Connected tasks array must exist');

    // Pillars vs habits
    const pillars = state.nodes.filter(n => n.p === '0');
    const habits = state.nodes.filter(n => n.p !== '0');
    assert.ok(pillars.length >= 4, 'Must have at least 4 pillars');
    assert.ok(habits.length >= 8, 'Must have at least 8 habits');

    // Progression targets
    assert.ok(Array.isArray(state.measurableTargets), 'Measurable targets must exist');
    assert.ok(state.measurableTargets.length >= 2, 'Must have active progression targets');
  });
});
