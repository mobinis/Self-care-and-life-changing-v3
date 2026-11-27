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
  calculateAdvanceReminderTimestamp,
  createDefaultAdvanceOffsets
} from '../../src/utils/horizonPlanningEngine';
import { downloadOrCacheAiModel } from '../../src/utils/copilotEngine';

const ROOT = path.resolve(import.meta.dirname, '../..');
const readText = (rel: string) => fs.readFileSync(path.join(ROOT, rel), 'utf8');

describe('EXPENSIVE DEVICE REALITY AUDIT — Claims vs Actual Implementation', () => {
  describe('1. Native Android Bridge & Manifest Wiring (:app)', () => {
    test('MainActivity.kt registers BloomQuestNative or BloomQuestWebMessage bridge for WebView', () => {
      const mainActivity = readText('app/src/main/java/com/example/selfcarehero/MainActivity.kt');
      const hasJsInterface = /addJavascriptInterface\s*\(/.test(mainActivity) && /BloomQuestNative/.test(mainActivity);
      const hasWebMessage = /addWebMessageListener\s*\(/.test(mainActivity) && /BloomQuestWebMessage/.test(mainActivity);
      assert.ok(
        hasJsInterface || hasWebMessage,
        'DEVICE FAILURE: MainActivity.kt mounts a bare WebView with ZERO @JavascriptInterface (BloomQuestNative) and ZERO addWebMessageListener (BloomQuestWebMessage). nativeReminderBridge.isNative() is ALWAYS false inside the APK.'
      );
    });

    test('MainActivity.kt enforces shouldOverrideUrlLoading origin isolation and forwards open_alert_id', () => {
      const mainActivity = readText('app/src/main/java/com/example/selfcarehero/MainActivity.kt');
      assert.ok(/shouldOverrideUrlLoading/.test(mainActivity), 'DEVICE/SECURITY FAILURE: Missing shouldOverrideUrlLoading external URL restriction in MainActivity.kt');
      assert.ok(/open_alert_id/.test(mainActivity), 'DEVICE FAILURE: Missing open_alert_id notification/alarm tap forwarding in MainActivity.kt');
    });

    test('AndroidManifest.xml declares HardAlarmActivity, BootReceiver, USE_FULL_SCREEN_INTENT, backup rules, and non-exported ReminderReceiver', () => {
      const manifest = readText('app/src/main/AndroidManifest.xml');
      assert.ok(/android\.permission\.USE_FULL_SCREEN_INTENT/.test(manifest), 'DEVICE FAILURE: Missing USE_FULL_SCREEN_INTENT permission in AndroidManifest.xml');
      assert.ok(/HardAlarmActivity/.test(manifest), 'DEVICE CRASH: HardAlarmActivity is NOT registered in AndroidManifest.xml -> ActivityNotFoundException on device');
      assert.ok(/BootReceiver/.test(manifest), 'DEVICE FAILURE: BootReceiver.kt exists on disk but is NOT registered in AndroidManifest.xml (alarms lost after reboot)');
      assert.ok(/dataExtractionRules/.test(manifest), 'FALSE LEDGER CLAIM BQ-V5-005: Manifest does not reference data_extraction_rules.xml');
      assert.ok(
        !/<receiver[^>]*ReminderReceiver[^>]*android:exported="true"/s.test(manifest),
        'SECURITY FAILURE: ReminderReceiver is still android:exported="true" allowing external broadcast spoofing'
      );
    });

    test('ReminderScheduler.kt implements CHANNEL_HARD_ALARM, setFullScreenIntent, and launches HardAlarmActivity', () => {
      const scheduler = readText('app/src/main/java/com/example/selfcarehero/utils/ReminderScheduler.kt');
      assert.ok(/CHANNEL_HARD_ALARM/.test(scheduler), 'FALSE LEDGER CLAIM BQ-V5-001: ReminderScheduler.kt has no CHANNEL_HARD_ALARM');
      assert.ok(/setFullScreenIntent/.test(scheduler), 'FALSE LEDGER CLAIM BQ-V5-001: ReminderScheduler.kt never calls setFullScreenIntent()');
      assert.ok(/HardAlarmActivity/.test(scheduler), 'FALSE LEDGER CLAIM BQ-V5-001: ReminderScheduler.kt never launches HardAlarmActivity');
    });

    test('HardAlarmActivity.kt supports data:audio Base64 URIs / preset mapping AND friction logging UI', () => {
      const activity = readText('app/src/main/java/com/example/selfcarehero/ui/HardAlarmActivity.kt');
      const handlesDataUri = /data:audio/.test(activity) || /Base64/.test(activity);
      assert.ok(handlesDataUri, 'DEVICE FAILURE: HardAlarmActivity passes raw data:audio/... or preset string to MediaPlayer.setDataSource(ctx, Uri), throwing IOException on device');
      const hasFriction = /friction/i.test(activity) || /Low Energy/i.test(activity);
      assert.ok(hasFriction, 'DEVICE FAILURE: HardAlarmActivity has zero friction-logging UI when snoozing on Android lockscreen');
    });

    test('app/build.gradle.kts version bumped per ledger BQ-V5-008', () => {
      const gradle = readText('app/build.gradle.kts');
      assert.ok(/versionCode\s*=\s*2/.test(gradle), 'FALSE LEDGER CLAIM BQ-V5-008: app/build.gradle.kts still has versionCode = 1, versionName = "1.6"');
    });
  });

  describe('2. Conflicting Bridges, Broken Claims & Fake UI Controls', () => {
    test('AdaptiveReminderCenterModal and SettingsScreen do not rely on dead Capacitor AlarmScheduler plugin', () => {
      const modal = readText('src/components/reminders/AdaptiveReminderCenterModal.tsx');
      const settings = readText('src/screens/SettingsScreen.tsx');
      const usesDeadPlugin = /NativeAlarmBridge/.test(modal) || /NativeAlarmBridge/.test(settings);
      assert.equal(
        usesDeadPlugin,
        false,
        'CONFLICT: AdaptiveReminderCenterModal & SettingsScreen call Capacitor registerPlugin("AlarmScheduler") which does not exist in :app MainActivity.kt (openAlarmSettings silently returns false)'
      );
    });

    test('MultiDayAlarmManager actually exposes Normal vs Hard Alarm mode & Permissions Cockpit (per ledger BQ-V5-004)', () => {
      const mda = readText('src/components/reminders/MultiDayAlarmManager.tsx');
      assert.ok(/deliveryMode|Hard Alarm/.test(mda), 'FALSE LEDGER CLAIM BQ-V5-004: MultiDayAlarmManager.tsx has no Normal vs Hard Alarm toggle');
      assert.ok(/nativeReminderBridge|exactAlarmAllowed/.test(mda), 'FALSE LEDGER CLAIM BQ-V5-004: MultiDayAlarmManager.tsx has no Android AlarmManager Diagnostic Cockpit');
    });

    test('Android asset bundle (app/src/main/assets/web) is synced with current features and free of zip bloat', () => {
      const webAssetsDir = path.join(ROOT, 'app/src/main/assets/web');
      const hasZipBloat = fs.existsSync(path.join(webAssetsDir, 'bloomquest-release.zip')) || fs.existsSync(path.join(webAssetsDir, 'downloads'));
      assert.equal(hasZipBloat, false, 'BLOAT: app/src/main/assets/web contains ~16MB of stale ZIP archives/downloads that bloat every APK build');
    });

    test('ApkExportModal and HeaderBar query /api/apk-status cleanly with zero dead 404 APK links', async () => {
      const modal = readText('src/components/modals/ApkExportModal.tsx');
      const header = readText('src/components/HeaderBar.tsx');
      assert.ok(
        !/Ready to Install[\s\S]*\/downloads\/BloomQuest-v2\.5\.0\.apk/.test(modal),
        'FAKE UI: ApkExportModal hardcodes "Ready to Install" link to missing /downloads/BloomQuest-v2.5.0.apk'
      );
      assert.ok(
        !/\/downloads\/BloomQuest-v2\.5\.0\.apk/.test(header),
        'FAKE UI: HeaderBar hardcodes dead /downloads/BloomQuest-v2.5.0.apk link'
      );
      assert.ok(/\/api\/apk-status/.test(modal), 'ApkExportModal must fetch live /api/apk-status');

      const statusRes = await fetch('http://localhost:3000/api/apk-status');
      assert.equal(statusRes.status, 200, `GET /api/apk-status returned HTTP ${statusRes.status}`);
      const statusJson = await statusRes.json() as {
        apkAvailable: boolean;
        apkDownloadUrl: string;
        zipAvailable: boolean;
        zipDownloadUrl?: string;
      };
      assert.equal(typeof statusJson.apkAvailable, 'boolean');
      assert.equal(typeof statusJson.zipAvailable, 'boolean');
      if (statusJson.apkAvailable) {
        const apkRes = await fetch(`http://localhost:3000${statusJson.apkDownloadUrl}`);
        assert.equal(apkRes.status, 200);
      }
      if (statusJson.zipAvailable && statusJson.zipDownloadUrl) {
        const zipRes = await fetch(`http://localhost:3000${statusJson.zipDownloadUrl}`, { method: 'HEAD' });
        assert.equal(zipRes.status, 200);
      }
    });

    test('On-device AI model downloader actually downloads real weights rather than fake setInterval', async () => {
      const copilotSrc = readText('src/utils/copilotEngine.ts');
      const isFakeTimer = /function downloadOrCacheAiModel[\s\S]*?setInterval\([\s\S]*?Math\.random\(\)/.test(copilotSrc);
      assert.equal(isFakeTimer, false, 'FAKE FEATURE: downloadOrCacheAiModel() is a fake Math.random() timer pretending to download Gemma 2 / Llama 3.2 weights');
    });
  });

  describe('3. Future Horizon Planning, Media Picker, Friction & Glass Cards', () => {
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
      assert.equal(
        validated.customSoundUri,
        payload.customSoundUri,
        'BUG: validateNativeReminderPayload() silently drops customSoundUri!'
      );
    });

    test('AppContext addFutureHorizonPlan passes exact triggerAtEpochMs & date (not stripped time-only) and uses calendar month math', () => {
      const appCtx = readText('src/context/AppContext.tsx');
      const horizonBlockMatch = appCtx.match(/const addFutureHorizonPlan = useCallback\([\s\S]*?\}, \[showToast\]\);/);
      assert.ok(horizonBlockMatch, 'addFutureHorizonPlan block not found');
      const block = horizonBlockMatch[0];
      assert.ok(/triggerAtEpochMs/.test(block), 'CRITICAL BUG: addFutureHorizonPlan strips target date and never passes triggerAtEpochMs or date to nativeReminderBridge.scheduleReminder()!');
      assert.ok(!/offsetValue \* 30 \* 86400000/.test(block), 'DATE MATH BUG: addFutureHorizonPlan approximates 1 month as 30 days instead of using calendar month math');
    });

    test('calculateAdvanceReminderTimestamp handles month-end dates without rolling forward (e.g. Mar 31 - 1 month != Mar 3)', () => {
      const mar31 = new Date(2026, 2, 31, 9, 0, 0, 0).getTime(); // March 31, 2026
      const oneMonthBefore = new Date(calculateAdvanceReminderTimestamp(mar31, 1, 'months'));
      assert.equal(
        oneMonthBefore.getMonth(),
        1,
        `MONTH ROLLOVER BUG: Mar 31 minus 1 month yielded month=${oneMonthBefore.getMonth()} (${oneMonthBefore.toDateString()}) instead of February (month=1)!`
      );
    });

    test('AdaptiveReminderCenterModal custom date parsing avoids UTC midnight date-shift bug', () => {
      const modal = readText('src/components/reminders/AdaptiveReminderCenterModal.tsx');
      assert.ok(
        !/const targetDate = new Date\(customDate\);\s*targetDate\.setHours/.test(modal),
        'TIMEZONE BUG: new Date("YYYY-MM-DD") parses as UTC midnight, shifting date back 1 day in Americas timezones before setHours()'
      );
    });

    test('FutureHorizonPlans have a UI list/management view and runtime popup evaluator in AppContext', () => {
      const todaySrc = readText('src/screens/TodayScreen.tsx');
      const appCtx = readText('src/context/AppContext.tsx');
      const hasPlanList = /futureHorizonPlans\.map/.test(todaySrc) || /futureHorizonPlans\.map/.test(readText('src/components/reminders/AdaptiveReminderCenterModal.tsx'));
      assert.ok(hasPlanList, 'MISSING UI: Users can create FutureHorizonPlans but there is NO list view anywhere to inspect, toggle, edit, or delete them');
      const checkLoop = appCtx.slice(appCtx.indexOf('const checkAlarmsAndReminders'), appCtx.indexOf('const intervalId = setInterval(checkAlarmsAndReminders'));
      assert.ok(/futureHorizonPlans/.test(checkLoop), 'MISSING RUNTIME ENGINE: checkAlarmsAndReminders polling loop never evaluates futureHorizonPlans for popups!');
    });

    test('CustomMediaPicker is integrated across habits/pillars/skills/alarms (not just FutureHorizonPlanningModal) and soundManager plays Data URI audio', () => {
      const editChecklist = readText('src/components/habits/EditDailyChecklistModal.tsx');
      const skillEditor = readText('src/components/pillars/SkillEditorModal.tsx');
      const pillarEditor = readText('src/components/pillars/PillarEditorModal.tsx');
      const soundHaptics = readText('src/utils/soundHaptics.ts');
      const highPriorityModal = readText('src/components/reminders/HighPriorityAlarmModal.tsx');

      assert.ok(/CustomMediaPicker|customIconUrl/.test(editChecklist), 'MISSING INTEGRATION: EditDailyChecklistModal has no CustomMediaPicker / custom logo support');
      assert.ok(/CustomMediaPicker|customIconUrl/.test(skillEditor), 'MISSING INTEGRATION: SkillEditorModal has no CustomMediaPicker / custom logo support');
      assert.ok(/CustomMediaPicker|customIconUrl/.test(pillarEditor), 'MISSING INTEGRATION: PillarEditorModal has no CustomMediaPicker / custom logo support');
      assert.ok(/data:audio|HTMLAudioElement|new Audio/.test(soundHaptics), 'MISSING AUDIO PLAYBACK: soundManager cannot play uploaded data:audio/* device ringtones');
      assert.ok(/customAudioUrl|customSoundUri|soundPreset/.test(highPriorityModal), 'HighPriorityAlarmModal ignores uploaded device audio and only plays generic synth alarm');
    });

    test('StoragePersistence avoids replicating multi-MB AppState 4x into 5MB-capped localStorage', () => {
      const storage = readText('src/services/storagePersistence.ts');
      const saveLayer2Block = storage.slice(
        storage.indexOf('async saveToLayer2('),
        storage.indexOf('persistState(')
      );
      const setItemMatches = saveLayer2Block.match(/window\.localStorage\.setItem\(/g) || [];
      assert.ok(
        setItemMatches.length <= 1,
        `QUOTA CRASH RISK: storagePersistence.saveToLayer2 writes full AppState ${setItemMatches.length} times per save into 5MB localStorage — a single 1.5MB audio Data URI blows past quota and silently fails!`
      );
    });

    test('HighPriorityAlarmModal requires inline friction selection before quick snooze or dismissal', () => {
      const modal = readText('src/components/reminders/HighPriorityAlarmModal.tsx');
      const quickSnoozeBypass = /onClick=\{\(\)\s*=>\s*handleSnooze\(5\)\}/.test(modal);
      assert.equal(quickSnoozeBypass, false, 'UX BUG: Quick Snooze buttons bypass inline friction reason selection');
    });

    test('Glass cards across screens use .glass-card or Tailwind scale-up classes + touch-safe media query', () => {
      const todaySrc = readText('src/screens/TodayScreen.tsx');
      const growthSrc = readText('src/screens/GrowthScreen.tsx');
      const css = readText('src/index.css');
      assert.ok(/glass-card|hover:scale-/.test(todaySrc), 'VISUAL CLAIM GAP: TodayScreen has 0 .glass-card classes');
      assert.ok(/glass-card|hover:scale-/.test(growthSrc), 'VISUAL CLAIM GAP: GrowthScreen has 0 .glass-card classes');
      assert.ok(/@media\s*\(hover:\s*hover\)/.test(css), 'MOBILE UX BUG: .glass-card:hover lacks @media (hover: hover) guard causing sticky hover scale on mobile touch');
    });

    test('ReminderScheduler.kt caches data:audio to internal filesDir (preventing Binder TransactionTooLargeException) and honors intervalDays/targetDateStr', () => {
      const scheduler = readText('app/src/main/java/com/example/selfcarehero/utils/ReminderScheduler.kt');
      assert.ok(/cacheCustomAudioUri/.test(scheduler), 'DEVICE CRASH RISK: Missing cacheCustomAudioUri() to prevent >1MB data:audio Binder TransactionTooLargeException');
      assert.ok(/custom_sounds/.test(scheduler), 'Missing custom_sounds internal file cache directory in ReminderScheduler.kt');
      assert.ok(/intervalDays\s*>\s*1/.test(scheduler) && /targetDateStr/.test(scheduler), 'ALARM BUG: ReminderScheduler computeNextTriggerTime ignores intervalDays and targetDateStr');
    });

    test('Friction pattern analysis is surfaced in VisualAnalyticsView and newest-first ordering in SettingsScreen', () => {
      const analyticsView = readText('src/components/analytics/VisualAnalyticsView.tsx');
      const settings = readText('src/screens/SettingsScreen.tsx');
      assert.ok(/analyzeFrictionPatterns/.test(analyticsView), 'VisualAnalyticsView missing analyzeFrictionPatterns card');
      assert.ok(/frictionLogs\.slice\(0,\s*5\)/.test(settings), 'SettingsScreen shows oldest friction logs instead of newest slice(0, 5)');
    });

    test('package_deliverables.py packages real :app Gradle project without deleted android/ or fake APK generation', () => {
      const pkgScript = readText('scripts/package_deliverables.py');
      assert.ok(!/os\.path\.join\(base_dir,\s*["']android["']\)/.test(pkgScript), 'package_deliverables.py references deleted android/ folder');
      assert.ok(!/def generate_dex_bytes/.test(pkgScript), 'package_deliverables.py still synthesizes fake classes.dex APK');
      assert.ok(/build\.gradle\.kts/.test(pkgScript), 'package_deliverables.py must package real :app Gradle project');
    });
  });
});
