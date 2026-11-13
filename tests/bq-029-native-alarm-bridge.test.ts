import { test, describe } from 'node:test';
import assert from 'node:assert/strict';
import {
  nativeReminderBridge,
  validateNativeReminderPayload,
  normalizeDeliveryMode,
  NativeReminderPayload
} from '../src/services/nativeReminderBridge';
import {
  parseLocalDateTime,
  formatLocalDateStr,
  calculateAdvanceReminderTimestamp,
  createDefaultAdvanceOffsets
} from '../src/utils/horizonPlanningEngine';

describe('Native Reminder Bridge & Local Date Scheduling', () => {
  test('nativeReminderBridge exports and validation helpers are defined', () => {
    assert.ok(nativeReminderBridge, 'nativeReminderBridge must be exported');
    assert.equal(typeof nativeReminderBridge.isNative, 'function');
    assert.equal(typeof nativeReminderBridge.scheduleReminder, 'function');
    assert.equal(typeof nativeReminderBridge.cancelReminder, 'function');
    assert.equal(typeof nativeReminderBridge.getPermissions, 'function');
    assert.equal(typeof nativeReminderBridge.openAppAlarmSettings, 'function');
    assert.equal(typeof validateNativeReminderPayload, 'function');
    assert.equal(typeof normalizeDeliveryMode, 'function');
  });

  test('isNative reports false in Node / web preview environment', () => {
    assert.equal(nativeReminderBridge.isNative(), false);
  });

  test('getPermissions returns structured fallback status in web environment', async () => {
    const status = await nativeReminderBridge.getPermissions();
    assert.ok(status !== null && typeof status === 'object');
    assert.equal(status.isNative, false);
    assert.equal(typeof status.exactAlarmAllowed, 'boolean');
    assert.equal(typeof status.notificationsAllowed, 'boolean');
  });

  test('parseLocalDateTime resolves local date and time without UTC shift', () => {
    const dt = parseLocalDateTime('2026-11-15', '14:30');
    assert.equal(dt.getFullYear(), 2026);
    assert.equal(dt.getMonth(), 10);
    assert.equal(dt.getDate(), 15);
    assert.equal(dt.getHours(), 14);
    assert.equal(dt.getMinutes(), 30);
    assert.equal(formatLocalDateStr(dt), '2026-11-15');
  });

  test('calculateAdvanceReminderTimestamp preserves month-end dates and offsets cleanly', () => {
    const baseEpoch = parseLocalDateTime('2026-03-31', '09:00').getTime();
    const oneMonthBefore = new Date(calculateAdvanceReminderTimestamp(baseEpoch, 1, 'months'));
    assert.equal(oneMonthBefore.getFullYear(), 2026);
    assert.equal(oneMonthBefore.getMonth(), 1); // February
    assert.equal(oneMonthBefore.getDate(), 28);

    const offsets = createDefaultAdvanceOffsets();
    assert.ok(offsets.length >= 2);
  });

  test('validateNativeReminderPayload rejects invalid payloads and preserves customSoundUri', () => {
    assert.equal(validateNativeReminderPayload({} as NativeReminderPayload), null);
    assert.equal(validateNativeReminderPayload({ id: 'x', title: 'Test', triggerAtEpochMs: 0 }), null);

    const valid = validateNativeReminderPayload({
      id: 'alarm_1',
      title: 'Deep Work Focus',
      date: '2026-12-01',
      time: '09:00',
      triggerAtEpochMs: parseLocalDateTime('2026-12-01', '09:00').getTime(),
      deliveryMode: 'hard',
      customSoundUri: 'media://aud_sample_1'
    });
    assert.ok(valid);
    assert.equal(valid.deliveryMode, 'hard');
    assert.equal(valid.customSoundUri, 'media://aud_sample_1');
  });

  test('scheduleReminder and cancelReminder execute cleanly in web fallback', async () => {
    const futureTime = Date.now() + 30 * 60 * 1000;
    const scheduled = await nativeReminderBridge.scheduleReminder({
      id: 'timeblock_xyz_123',
      title: 'Deep Work Focus',
      triggerAtEpochMs: futureTime,
      deliveryMode: 'hard'
    });
    assert.equal(scheduled, true);

    const cancelled = await nativeReminderBridge.cancelReminder('timeblock_xyz_123');
    assert.equal(cancelled, true);

    const cancelEmpty = await nativeReminderBridge.cancelReminder('');
    assert.equal(cancelEmpty, false);
  });

  test('openAppAlarmSettings returns boolean without throwing in fallback environment', async () => {
    const result = await nativeReminderBridge.openAppAlarmSettings();
    assert.equal(result, false);
  });
});
