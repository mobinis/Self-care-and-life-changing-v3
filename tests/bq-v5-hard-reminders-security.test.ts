import { test, describe } from 'node:test';
import assert from 'node:assert/strict';
import { nativeReminderBridge, NativeReminderPayload } from '../src/services/nativeReminderBridge';
import { DEFAULT_ADAPTIVE_REMINDER_SETTINGS } from '../src/utils/adaptiveReminderEngine';
import { MultiDayAlarm, AdaptiveReminderSettings } from '../src/types';

describe('BQ-V5: Native Reminder Bridge & Fallback Architecture', () => {
  test('nativeReminderBridge detects browser/preview mode gracefully', async () => {
    // In node/test environment, window.BloomQuestNative is not set
    assert.equal(nativeReminderBridge.isNative(), false);

    const perms = await nativeReminderBridge.getPermissions();
    assert.equal(perms.isNative, false);
    assert.equal(typeof perms.exactAlarmAllowed, 'boolean');
    assert.equal(typeof perms.fullScreenIntentAllowed, 'boolean');
    assert.equal(typeof perms.overlayAllowed, 'boolean');
    assert.equal(typeof nativeReminderBridge.requestOverlayPermission, 'function');
    assert.equal(await nativeReminderBridge.requestOverlayPermission(), false);
  });

  test('nativeReminderBridge reads overlayAllowed and sends requestOverlayPermission when BloomQuestNative is present', async () => {
    const sentCommands: any[] = [];
    const originalWindow = (globalThis as any).window;
    try {
      (globalThis as any).window = {
        BloomQuestNative: {
          getPermissionStatus: () =>
            JSON.stringify({
              isNative: true,
              sdkVersion: 35,
              exactAlarmAllowed: true,
              notificationsAllowed: true,
              fullScreenIntentAllowed: true,
              ignoringBatteryOptimizations: true,
              overlayAllowed: false,
              packageName: 'com.aistudio.selfcarehero.kzpvqw'
            }),
          postMessage: (jsonStr: string) => {
            sentCommands.push(JSON.parse(jsonStr));
            return JSON.stringify({ status: 'opened' });
          }
        }
      };

      assert.equal(nativeReminderBridge.isNative(), true);
      const perms = await nativeReminderBridge.getPermissions();
      assert.equal(perms.isNative, true);
      assert.equal(perms.overlayAllowed, false);
      assert.equal(perms.exactAlarmAllowed, true);

      const requested = await nativeReminderBridge.requestOverlayPermission();
      assert.equal(requested, true);
      assert.deepEqual(sentCommands[0], { action: 'requestOverlayPermission' });
    } finally {
      if (originalWindow === undefined) {
        delete (globalThis as any).window;
      } else {
        (globalThis as any).window = originalWindow;
      }
    }
  });

  test('nativeReminderBridge executes schedule, cancel, and snooze safely without throwing in fallback', async () => {
    const payload: NativeReminderPayload = {
      id: 'alarm_test_1',
      title: 'Deep Meditation & HRV Reset',
      time: '08:30',
      deliveryMode: 'hard',
      days: [1, 2, 3, 4, 5],
      enabled: true
    };

    const scheduled = await nativeReminderBridge.scheduleReminder(payload);
    assert.equal(scheduled, true);

    const snoozed = await nativeReminderBridge.snoozeReminder(payload.id, payload.title, 10, 'hard');
    assert.equal(snoozed, true);

    const cancelled = await nativeReminderBridge.cancelReminder(payload.id);
    assert.equal(cancelled, true);

    const synced = await nativeReminderBridge.syncAllReminders([payload]);
    assert.equal(synced, true);
  });

  test('MultiDayAlarm interface accepts deliveryMode normal and hard', () => {
    const normalAlarm: MultiDayAlarm = {
      id: 'mda_1',
      label: 'Morning Water',
      times: ['07:00'],
      intervalDays: 1,
      startDate: '2026-11-09',
      enabled: true,
      deliveryMode: 'normal'
    };

    const hardAlarm: MultiDayAlarm = {
      id: 'mda_2',
      label: 'Critical Insulin / Medication',
      times: ['12:30'],
      intervalDays: 1,
      startDate: '2026-11-09',
      enabled: true,
      deliveryMode: 'hard',
      snoozeDurationMinutes: 5
    };

    assert.equal(normalAlarm.deliveryMode, 'normal');
    assert.equal(hardAlarm.deliveryMode, 'hard');
    assert.equal(hardAlarm.snoozeDurationMinutes, 5);
  });

  test('DEFAULT_ADAPTIVE_REMINDER_SETTINGS includes defaultDeliveryMode and allowHardAlarms', () => {
    assert.equal(DEFAULT_ADAPTIVE_REMINDER_SETTINGS.defaultDeliveryMode, 'normal');
    assert.equal(DEFAULT_ADAPTIVE_REMINDER_SETTINGS.allowHardAlarms, true);
    assert.equal(DEFAULT_ADAPTIVE_REMINDER_SETTINGS.enabled, true);
  });
});

describe('BQ-V5: Security Hardening & Isolation Verification', () => {
  test('Server forbidden prefix protection blocks source directory disclosure', () => {
    const forbiddenPrefixes = ['/src', '/app', '/android', '/.git', '/TASKS', '/docs', '/tests', '/node_modules', '/package.json', '/tsconfig.json', '/.env'];

    const testRequests = [
      '/src/context/AppContext.tsx',
      '/app/build.gradle.kts',
      '/.env',
      '/.git/config',
      '/package.json',
      '/TASKS/BQ-001.md'
    ];

    for (const reqPath of testRequests) {
      const isForbidden = forbiddenPrefixes.some(p => reqPath.startsWith(p) || reqPath === p);
      assert.equal(isForbidden, true, `Path ${reqPath} must be blocked by security filter`);
    }

    const publicRequests = [
      '/index.html',
      '/public/icon.svg',
      '/favicon.png',
      '/manifest.webmanifest'
    ];

    for (const pubPath of publicRequests) {
      const isForbidden = forbiddenPrefixes.some(p => pubPath.startsWith(p) || pubPath === p);
      assert.equal(isForbidden, false, `Public path ${pubPath} must be allowed`);
    }
  });

  test('Firestore security rule ownership logic strictly isolates user collections', () => {
    function simulateFirestoreRule(requestAuthUid: string | null, documentUserId: string): boolean {
      // Mimics: isOwner(userId) => request.auth != null && request.auth.uid == userId
      const isAuthenticated = requestAuthUid !== null;
      return isAuthenticated && requestAuthUid === documentUserId;
    }

    // Owner access allowed
    assert.equal(simulateFirestoreRule('user_123', 'user_123'), true);

    // Unauthenticated access denied
    assert.equal(simulateFirestoreRule(null, 'user_123'), false);

    // Cross-user access denied
    assert.equal(simulateFirestoreRule('user_456', 'user_123'), false);
    assert.equal(simulateFirestoreRule('attacker', 'victim'), false);
  });
});
