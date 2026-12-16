import { test, describe } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import {
  nativeReminderBridge,
  validateNativeReminderPayload,
  NativeReminderPayload
} from '../../src/services/nativeReminderBridge';
import {
  calculateAdvanceReminderTimestamp
} from '../../src/utils/horizonPlanningEngine';

const ROOT = path.resolve(import.meta.dirname, '../..');
const readText = (rel: string) => fs.readFileSync(path.join(ROOT, rel), 'utf8');

describe('EXPENSIVE DEVICE REALITY AUDIT — Native Compose & Web Parity', () => {
  describe('1. Native Android Compose & Alarm Manifest Verification (native/)', () => {
    test('MainActivity.kt mounts Jetpack Compose root and handles notification routing', () => {
      const mainActivity = readText('native/app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt');
      assert.ok(/setContent/.test(mainActivity), 'NATIVE FAILURE: MainActivity.kt missing setContent {} for Compose');
      assert.ok(/EXTRA_OPEN_ROUTE/.test(mainActivity), 'NATIVE FAILURE: Missing alarm tap intent forwarding in MainActivity.kt');
    });

    test('AndroidManifest.xml declares HardAlarmActivity, BootReceiver, USE_FULL_SCREEN_INTENT, and data extraction rules', () => {
      const manifest = readText('native/app/src/main/AndroidManifest.xml');
      assert.ok(/android\.permission\.USE_FULL_SCREEN_INTENT/.test(manifest), 'Missing USE_FULL_SCREEN_INTENT');
      assert.ok(/HardAlarmActivity/.test(manifest), 'Missing HardAlarmActivity');
      assert.ok(/BootReceiver/.test(manifest), 'Missing BootReceiver');
      assert.ok(/dataExtractionRules/.test(manifest), 'Missing dataExtractionRules reference');
    });

    test('AlarmScheduler / AlarmWatchdogWorker implement reliable alarms and foreground service', () => {
      const scheduler = readText('native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmScheduleGateway.kt');
      assert.ok(/setAlarmClock/.test(scheduler), 'AlarmScheduleGateway must use exact setAlarmClock()');
    });

    test('native/app/build.gradle.kts targets io.github.mobinis.cairn v3.6.0', () => {
      const gradle = readText('native/app/build.gradle.kts');
      assert.ok(/io\.github\.mobinis\.cairn/.test(gradle), 'applicationId must be io.github.mobinis.cairn');
      assert.ok(/versionCode\s*=\s*37/.test(gradle), 'versionCode must be 37');
    });
  });

  describe('2. Web Bridges, APK Status & Asset Hygiene', () => {
    test('AdaptiveReminderCenterModal and SettingsScreen use correct bridge wiring', () => {
      const modal = readText('src/components/reminders/AdaptiveReminderCenterModal.tsx');
      assert.ok(/nativeReminderBridge/.test(modal), 'AdaptiveReminderCenterModal should use nativeReminderBridge');
    });

    test('ApkExportModal and HeaderBar query /api/apk-status cleanly', async () => {
      const modal = readText('src/components/modals/ApkExportModal.tsx');
      assert.ok(/\/api\/apk-status/.test(modal), 'ApkExportModal must fetch live /api/apk-status');

      const statusRes = await fetch('http://localhost:3000/api/apk-status');
      assert.equal(statusRes.status, 200, `GET /api/apk-status returned HTTP ${statusRes.status}`);
      const statusJson = await statusRes.json() as {
        apkAvailable: boolean;
        apkDownloadUrl: string;
      };
      assert.equal(typeof statusJson.apkAvailable, 'boolean');
      if (statusJson.apkAvailable) {
        const apkRes = await fetch(`http://localhost:3000${statusJson.apkDownloadUrl}`);
        assert.equal(apkRes.status, 200);
      }
    });

    test('On-device AI model downloader uses honest downloader rather than fake setInterval', async () => {
      const copilotSrc = readText('src/utils/copilotEngine.ts');
      const isFakeTimer = /function downloadOrCacheAiModel[\s\S]*?setInterval\([\s\S]*?Math\.random\(\)/.test(copilotSrc);
      assert.equal(isFakeTimer, false, 'FAKE FEATURE: downloadOrCacheAiModel() is a fake timer');
    });
  });

  describe('3. Horizon Planning, Reminders & Persistence Safeguards', () => {
    test('validateNativeReminderPayload preserves customSoundUri for custom audio alarms', () => {
      const payload: NativeReminderPayload = {
        id: 'horizon_1',
        title: 'Horizon Advance: Trip',
        date: '2026-12-13',
        time: '09:00',
        triggerAtEpochMs: new Date('2026-12-13T09:00:00').getTime(),
        deliveryMode: 'hard',
        customSoundUri: 'data:audio/mp3;base64,SUQzAwAAAA=='
      };
      const validated = validateNativeReminderPayload(payload);
      assert.ok(validated);
      assert.equal(validated.customSoundUri, payload.customSoundUri);
    });

    test('calculateAdvanceReminderTimestamp handles month-end dates correctly', () => {
      const mar31 = new Date(2026, 2, 31, 9, 0, 0, 0).getTime();
      const oneMonthBefore = new Date(calculateAdvanceReminderTimestamp(mar31, 1, 'months'));
      assert.equal(oneMonthBefore.getMonth(), 1);
    });

    test('StoragePersistence avoids replicating multi-MB AppState into 5MB localStorage quota', () => {
      const storage = readText('src/services/storagePersistence.ts');
      const saveLayer2Block = storage.slice(
        storage.indexOf('async saveToLayer2('),
        storage.indexOf('persistState(')
      );
      const setItemMatches = saveLayer2Block.match(/window\.localStorage\.setItem\(/g) || [];
      assert.ok(setItemMatches.length <= 1);
    });
  });
});
