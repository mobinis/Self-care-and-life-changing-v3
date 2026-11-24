# Session 2026-11-18 05:40 hardening-part1-and-step2-1
Tool/account tag: ai-studio (recovered log from workspace state before quota/compaction)
Chunk: Hardening Part 1 & Part 2 Steps 2.1–2.2  Last commit: (AI Studio mode — pending user sync to main)
## Done
- Reconstructed from existing workspace files after session transition:
- Created `docs/HARDENING.md` scoreboard tracking Playbook Parts 1–7, Android 16 (API 36) & Android 17 behavior notes, user `applicationId` prompt, external release keystore guide, and Android Developer Verification guide (Step 1.1).
- Updated `native/app/build.gradle.kts` & `native/gradle/libs.versions.toml` to `compileSdk = 36`, `targetSdk = 36`, `versionCode = 3`, `versionName = "3.0.0"`, `RELEASE_KEYSTORE_PATH` external release signing config, Room schema export (`room.schemaLocation`), `work-runtime-ktx` (`2.10.0`), `room-testing` (`2.6.1`), and `kotlinx-coroutines-test` (`1.9.0`).
- Updated `native/app/src/main/AndroidManifest.xml` with `android:enableOnBackInvokedCallback="true"`, `allowBackup="false"`, and foregroundServiceType `"mediaPlayback"`.
- Completed Step 2.1 routing code & unit tests: `AlarmScheduleGateway.kt` (`AlarmRoutingPolicy`, `AlarmInstanceRouter`, `AndroidAlarmScheduleGateway`), `NudgeAlarmWorker.kt`, `NativeAlarmScheduler.kt`, plus routing + leap-day/month-end/DST overlap unit tests in `AdaptiveReminderAndAlarmMathTest.kt`.
- Started Step 2.2 schema & state machine scaffolding: added `AlarmInstanceStateMachine.kt`, `AlarmInstanceEntity` in `data/Entities.kt`, `AppDatabase.kt` v3 + `MIGRATION_2_3`, and `SanctuaryDao.kt` `alarm_instances` queries (not yet wired into scheduler/receiver/service or unit-tested).
## Tested
- Unit tests: reported `45/45` at Step 1.4 in `docs/HARDENING.md`; Step 2.1 routing tests were written and queued for Gradle when the prior session ended (`(running Gradle now)` in `docs/HARDENING.md`).
- On a real phone: **no**
## Not done / next steps (in order)
1. Reinstall JDK 17 + Android SDK 35 & 36, run baseline `./gradlew testDebugUnitTest assembleDebug`, and reconcile `docs/HARDENING.md`.
2. Finish wiring Step 2.2 (`alarm_instances` state transitions in `NativeAlarmScheduler`, `AlarmReceiver`, `AlarmRingingService`, `HardAlarmActivity`) + unit/migration tests.
3. Continue Playbook Part 2 (Steps 2.3–2.9), then Parts 3–7.
## Broken or risky
- Step 2.2 `AlarmInstanceEntity` / `MIGRATION_2_3` exists in `data/` and `domain/`, while `schemas/.../3.json` is not yet generated and scheduler/receiver callers are not yet wired.
## Decisions made
- Kept `com.aistudio.selfcarehero.kzpvqw.native` pending user confirmation of permanent `applicationId` (Step 1.2).
- Chose Playbook recommended Option A across Steps 1.1, 1.3, 1.4, 2.1, and 2.2 (`setAlarmClock` for hard alarms, `setExactAndAllowWhileIdle` for normal reminders, WorkManager `NudgeAlarmWorker` for nudges, Room `alarm_instances` table).
## Questions for the user
- Confirm preferred permanent `applicationId` (e.g., `com.selfcarehero.app`) before final release signing.
## APK (if any)
- None uploaded (`No APK until I say`).
