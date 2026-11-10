import { test, describe } from 'node:test';
import assert from 'node:assert/strict';
import {
  scheduleHardAlarm,
  cancelHardAlarm,
  isNativeAlarmAvailable,
  checkAlarmPermissions,
  openAlarmSettings,
  computeAlarmTriggerTime,
  NativeAlarmBridge
} from '../src/services/NativeAlarmBridge';

describe('Chunk 3: NativeAlarmBridge & Exact Alarm Scheduling', () => {
  test('NativeAlarmBridge plugin and exports are properly defined', () => {
    assert.ok(NativeAlarmBridge, 'NativeAlarmBridge plugin must be registered');
    assert.equal(typeof scheduleHardAlarm, 'function');
    assert.equal(typeof cancelHardAlarm, 'function');
    assert.equal(typeof isNativeAlarmAvailable, 'function');
    assert.equal(typeof checkAlarmPermissions, 'function');
    assert.equal(typeof openAlarmSettings, 'function');
    assert.equal(typeof computeAlarmTriggerTime, 'function');
  });

  test('isNativeAlarmAvailable reports false in web environment without errors', async () => {
    const available = await isNativeAlarmAvailable();
    assert.equal(available, false, 'Should safely return false in Node / web preview environment');
  });

  test('checkAlarmPermissions returns structured status', async () => {
    const status = await checkAlarmPermissions();
    assert.ok(status !== null && typeof status === 'object');
    assert.equal(status.isNative, false);
    assert.equal(typeof status.canScheduleExactAlarms, 'boolean');
  });

  test('computeAlarmTriggerTime accurately resolves timestamps', () => {
    const dateStr = '2026-11-15';
    const timeStr = '14:30';
    const computed = computeAlarmTriggerTime(timeStr, dateStr);
    const dateObj = new Date(computed);

    assert.equal(dateObj.getFullYear(), 2026);
    assert.equal(dateObj.getMonth(), 10); // Nov is 10
    assert.equal(dateObj.getDate(), 15);
    assert.equal(dateObj.getHours(), 14);
    assert.equal(dateObj.getMinutes(), 30);
  });

  test('computeAlarmTriggerTime rolls past times to tomorrow if no date is given', () => {
    // Current time minus 1 hour
    const now = new Date();
    const pastHour = (now.getHours() + 23) % 24;
    const timeStr = `${String(pastHour).padStart(2, '0')}:00`;

    const computed = computeAlarmTriggerTime(timeStr);
    assert.ok(computed > Date.now(), 'Trigger time without date must be in future');
  });

  test('scheduleHardAlarm rejects empty parameters safely', async () => {
    const missingBlock = await scheduleHardAlarm('', Date.now() + 60000, 'Test');
    assert.equal(missingBlock, false);

    const missingTime = await scheduleHardAlarm('block_1', 0, 'Test');
    assert.equal(missingTime, false);
  });

  test('scheduleHardAlarm and cancelHardAlarm execute cleanly in fallback mode', async () => {
    const futureTime = Date.now() + 1000 * 60 * 30; // 30 minutes from now
    const scheduled = await scheduleHardAlarm('timeblock_xyz_123', futureTime, 'Deep Work Focus');
    assert.equal(scheduled, true);

    const cancelled = await cancelHardAlarm('timeblock_xyz_123');
    assert.equal(cancelled, true);

    const cancelEmpty = await cancelHardAlarm('');
    assert.equal(cancelEmpty, false);
  });

  test('openAlarmSettings completes without throwing in fallback environment', async () => {
    const result = await openAlarmSettings();
    assert.equal(typeof result, 'boolean');
  });
});
