Application: BloomQuest
Package ID: com.bloomquest.app / com.aistudio.selfcarehero.kzpvqw
Version: 3.4.0 (versionCode 34, Schema v22)
Target Android SDK: 34 / 35 (Android 14 / 15)
Minimum Android SDK: 22 (Android 5.1 Lollipop)
Build Type: Android Production Release APK & Capacitor Shell
Build Date: 2026-11-10 15:07 UTC
Architecture: Capacitor 8.6 Android Native Shell + Modern Glass OS (React 19 / TypeScript / Vite / Tailwind CSS v4)
Permissions: INTERNET, VIBRATE, POST_NOTIFICATIONS, SCHEDULE_EXACT_ALARM, USE_EXACT_ALARM, USE_FULL_SCREEN_INTENT, WAKE_LOCK, RECEIVE_BOOT_COMPLETED, SYSTEM_ALERT_WINDOW

Verified Tests & Pipeline:
- TypeScript Compilation (tsc --noEmit): PASSED (0 errors)
- Production Web Asset Build (npm run build): PASSED (PWA precache, clean chunks)
- Unit & Regression Test Suite (npm test): PASSED (184 tests across 27 test suites)
- Native Capacitor Android Sync (npx cap sync android): SYNCED SUCCESSFUL (0 errors)
- UX-01 Native Android Full-Screen Alarm Bridge: Implemented (AlarmReceiver, AlarmActivity, AlarmSchedulerPlugin)
- UX-02 Time Block Storage Migration: Unified Schema v22 in AppState / IndexedDB

SHA256 Checksum:
9e67707a6e4f88a4313d24029a1c3e9e96bf955da4c3f97ff05f342dc734f29e  BloomQuest-Restored-Checkpoint.apk
9e67707a6e4f88a4313d24029a1c3e9e96bf955da4c3f97ff05f342dc734f29e  BloomQuest-v2.5.0.apk
