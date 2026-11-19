# Session 2026-11-18 23:59 hardening-part1-and-step2-1 (reconstructed from workspace files)
Tool/account tag: ai-studio (reconstructed by next session from 2026-11-18 workspace state)
Chunk: 4 (Hardening Part 1 & Part 2.1–2.2)  Last commit: (AI Studio mode — synced by user to main)
## Done
- **Part 1 (`compileSdk = 36`, `targetSdk = 36`, signing & verification guide):**
  - Updated `native/app/build.gradle.kts` to `compileSdk = 36`, `targetSdk = 36`, `versionCode = 3`, `versionName = "3.0.0"`, and external PKCS12 release signing config (`RELEASE_KEYSTORE_PATH` / `RELEASE_STORE_FILE`).
  - Updated `native/gradle.properties` (`android.suppressUnsupportedCompileSdk=35,36`) and `native/app/src/main/AndroidManifest.xml` (`android:enableOnBackInvokedCallback="true"`).
  - Created `docs/HARDENING.md` with Parts 1–7 scoreboard, Android 16/17 behavior notes, permanent `applicationId` prompt, keystore generation guide, and Android Developer Verification guide (Limited Distribution Console vs Advanced Flow). Updated `docs/ARCHITECTURE.md` to reflect SDK 36.
- **Step 2.1 (`AlarmScheduleGateway` & `NudgeAlarmWorker`):**
  - Added `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmScheduleGateway.kt` (`ScheduleDispatchMethod`, `AlarmRoutingPolicy`, `AlarmInstanceRouter`, `AndroidAlarmScheduleGateway`) and `NudgeAlarmWorker.kt` (`work-runtime-ktx` 2.10.0 in `libs.versions.toml`).
  - Wired `NativeAlarmScheduler.kt` to dispatch via `AlarmInstanceRouter`.
  - Added `alarmInstanceRouterDispatchesEachDeliveryModeToExpectedGatewayMethod` and `nextTriggerCalculatorHandlesLeapDayMonthEndAndDstFallBackOverlap` in `AdaptiveReminderAndAlarmMathTest.kt`.
- **Step 2.2 (partial, written, not yet wired/tested):**
  - Added `AlarmInstanceEntity` in `data/Entities.kt`, bumped `AppDatabase` to `version = 3` with `MIGRATION_2_3`, added `alarm_instances` DAO methods in `SanctuaryDao.kt`, and added `domain/AlarmInstanceStateMachine.kt` (`SCHEDULED -> RINGING -> SNOOZED -> DISMISSED | MISSED`).
## Tested
- Unit tests / build for Step 2.1 + partial Step 2.2: ended mid-session (`docs/HARDENING.md` noted `"running Gradle now"`; `native/app/schemas/.../3.json` not yet generated). Verified in next session.
- On a real phone: **no**.
## Not done / next steps (in order)
1. Reinstall JDK 17 + Android SDK 35 & 36, run `./native/gradlew -p native testDebugUnitTest assembleDebug`, and confirm real Step 2.1 + partial Step 2.2 build/test state.
2. Complete Step 2.2: wire `AlarmInstanceEntity` & `AlarmInstanceStateMachine` into `NativeAlarmScheduler`, `AlarmReceiver`, `AlarmRingingService`, `HardAlarmActivity`, and `BootReceiver`, add state-machine & migration tests, and verify Room `3.json` schema export.
3. Continue Playbook Part 2 steps 2.3 through 2.9 in order, then Parts 3–7.
## Broken or risky
- Step 2.2 `alarm_instances` Room table and state machine existed on disk without runtime wiring or unit tests when session ended.
- `applicationId` remains `com.aistudio.selfcarehero.kzpvqw.native` pending user confirmation.
## Decisions made
- Targeted Android 16 (API 36) with `minSdk = 26` and external PKCS12 release keystore hooks.
- Routed alarms via `AlarmRoutingPolicy`: `setAlarmClock` (hard), `setExactAndAllowWhileIdle` (normal), `WorkManager` `NudgeAlarmWorker` (nudge), `setAndAllowWhileIdle` (inexact fallback).
## Questions for the user
- Confirm permanent `applicationId` (e.g., `com.selfcarehero.app`), create external release keystore, and register app ID + SHA-256 in Android Developer Console (Limited Distribution) if required in your region.
## APK (if any)
- None uploaded (`No APK until I say`).
