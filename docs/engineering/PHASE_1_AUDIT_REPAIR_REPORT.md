# Phase 1 Audit Repair Report — Cairn / BloomQuest

- **Repository:** `https://github.com/mobinis/Self-care-and-life-changing-v3`
- **Android Identity:** `io.github.mobinis.cairn` (`versionCode = 37`, `versionName = 3.6.0`, Room schema `v5`)
- **Base `main` HEAD:** `3f1864c5804fdc47bbdbf1b68da7441f26ab5b88` (verified unchanged)
- **Repair Branch:** `fix/full-repo-bug-elimination` (local only — push blocked by missing GitHub credentials)
- **APK Built:** **No** (not built or published)

## Summary of Fixes

| ID | Severity | Status | Summary |
|---|---|---|---|
| **B-005** | P0 CI Blocker | Fixed in source (Gradle blocked) | Replaced removed `XpAndStreakEngine.applyHabitCheck(...)` with `toggleHabit(...)` + `computeProgression(...)` in `AuditRootFixRegressionTest.kt`. |
| **B-001** | P1 High | Fixed in source (Gradle blocked) | Added `DirectBootPersistenceException`, `trySavePlan`/`tryUpsertSingleInstance`/`tryRemoveByKey`/`tryAppendEvent`, and `atomicWriteOverride` in `DeviceProtectedAlarmStore.kt`; updated `NativeAlarmScheduler.kt` callers to log failures without aborting OS scheduling. |
| **B-002** | P1 High | Fixed in source (Gradle blocked) | Added `DirectBootLoadResult` (`Missing`, `Loaded(recoveredFromBackup)`, `Corrupt`, `Unreadable`) and `domain/DirectBootAlarmCodec.DecodeResult`; added bounded `.bak` recovery (`readFileBoundedOrNull`), non-destructive `.corrupt` quarantine, and refusal to overwrite corrupt/unreadable snapshots. Updated `DeviceSelfTestRunner` (`AD03`), `DirectBootAlarmStoreTest`, `CAIRN-AND-032`, and QA catalogue. |
| **B-003** | P1 High | Fixed in source (Gradle blocked) | Extracted `BootReceiver.runWithWakeLockAndFinish` with immutable `wakeLock`, `wakeLockAcquired` guard, injectable `powerManagerProvider`, testable `onFinish` overload, and outer `try/catch` around `launch`; reused in `AlarmReceiver.kt`. |
| **B-004** | P2 Medium | Fixed in source (Gradle blocked) | Added `VaultLoadState` (`Loading`, `Missing`, `Ready`, `LockedOrCorrupt`) and `vaultLoadStateFlow` on `SanctuaryRepository` and `vaultLoadState` on `SanctuaryViewModel`, preserving `appStateFlow`. |
| **B-006** | P2 Medium | Fixed in source (Gradle blocked) | Unified Direct Boot event journal reads/writes through `loadWithRecovery` with bounded backup recovery, quarantine, and non-destructive guards in `tryAppendEvent`, `clearEventsMatching`, and `drainEvents`. |
| **B-007** | P1 Security | Fixed & verified (commit `d2fc979`) | Agent harness redirect validation hardening. |
| **B-008** | P2 Security | Fixed & verified (commit `d2fc979`) | Agent harness special-use hostname/IP classification hardening. |
| **B-009** | P2 Security | Fixed & verified (commit `d2fc979`) | OAuth callback duplicate `state`/`code` rejection (verified via unit tests + Playwright PKCE check in prior pass). |
| **TB-001** | P2 Medium | Fixed in source (Gradle blocked) | Fixed lexicographical sort on `scheduledTime` in `TimeBlockingAlmanacEngine.buildMonthCalendarMatrix` line 352 to sort by `DateTimeUtils.parseTimeMinutes(it.scheduledTime)`. |
| **AL-001** | P3 Low | Documented (deferred) | Modular `offsetRequestCode(base, 10_000)` in `AlarmScheduleGateway.kt:109` can theoretically collide when base request codes differ by `10_000`. Deferred to avoid alarm identity churn without Android runtime verification. |

## Follow-Up Findings (F-001 .. F-003)

- **F-001 (Time blocking):** Found and fixed **TB-001**; added chronological `previewBlocks` assertion in `Phase1AuditRegressionTest.kt`.
- **F-002 (Alarms):** Confirmed all inspected `PendingIntent` calls use `FLAG_IMMUTABLE` (no `FLAG_MUTABLE` found). Documented **AL-001**.
- **F-003 (DB & Backup):** Confirmed `AppDatabase.kt` uses `version = 5`, `exportSchema = true`, explicit `MIGRATION_1_2`..`MIGRATION_4_5`, and zero `fallbackToDestructiveMigration`. Confirmed `BackupSafManager.kt` uses `AtomicFile`, checksum checks, and capped stream reads.

## Changed Files (Phase 1 Repair Pass)

- `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/DeviceProtectedAlarmStore.kt`
- `native/app/src/main/java/com/selfcarehero/nativeapp/domain/DirectBootAlarmCodec.kt`
- `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/BootReceiver.kt`
- `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmReceiver.kt`
- `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/NativeAlarmScheduler.kt`
- `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/DeviceSelfTestRunner.kt`
- `native/app/src/main/java/com/selfcarehero/nativeapp/data/SanctuaryRepository.kt`
- `native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt`
- `native/app/src/main/java/com/selfcarehero/nativeapp/domain/TimeBlockingAlmanacEngine.kt`
- `native/app/src/test/java/com/selfcarehero/nativeapp/AuditRootFixRegressionTest.kt`
- `native/app/src/test/java/com/selfcarehero/nativeapp/DirectBootAlarmStoreTest.kt`
- `native/app/src/test/java/com/selfcarehero/nativeapp/qa/CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt`
- `native/app/src/test/java/com/selfcarehero/nativeapp/Phase1AuditRegressionTest.kt` (new)
- `docs/quality/CAIRN_QA_TEST_CATALOGUE.md`
- `docs/quality/cairn_qa_test_catalogue.json`
- `docs/engineering/cairn_phase1_audit_updated.json` (new)
- `docs/engineering/PHASE_1_AUDIT_REPAIR_REPORT.md` (new)

## Test Execution Matrix

### Passed (Executed Locally)
- `python3 .github/scripts/verify_agent_skills.py` — exit `0` (16 skill files, 4 license files, 3 workflow docs)
- `python3 native/scripts/check_kotlin_syntax.py native/app/src` — exit `0` (0 syntax/duplicate traps across 275 Kotlin files)
- `python3 native/scripts/check_static_quality.py` — exit `0` (0 violations across 180 main, 93 unit test, 2 androidTest files)
- `npx --yes tsx --test src/engines/__tests__/*.test.ts src/utils/__tests__/*.test.ts` — exit `0` (`52/52` passed)
- Source-contract checks: `AtomicFile(storeFile)` (1), `AtomicFile(` in `BackupSafManager.kt` (8), `peekEvents()` (1), `clearEventsMatching(` (1), `excludeFiredKeys` (1), `wakeLock.release()` (2), `pendingResult.finish()` (2), `SUPPORTED_ACTIONS` (4), `elapsedRealtime()`, zero `.readBytes(` in `native/app/src/main/java/`

### Failed
- None among locally executable checks.

### Skipped
- None.

### Not Executed / Blocked
- Android Gradle unit tests (`:app:testDebugUnitTest`) — **blocked**: no JDK 17 / Gradle / Android SDK in container
- Android Lint (`:app:lintDebug`) — **blocked**: no JDK 17 / Android SDK in container
- APK build (`:app:assembleDebug`) — **not executed** (prohibited by task constraints + no JDK/SDK)
- Device/emulator & Accessibility ATF checks — **blocked**: no `adb` / Android device / emulator
- Remote GitHub push / PR creation / CI artifact download — **blocked**: no `GH_TOKEN`, `GITHUB_TOKEN`, or `gh` CLI credentials

## Commands to Run in a JDK 17 / Android SDK 36 Environment

```bash
cd native
./gradlew :app:testDebugUnitTest --tests "com.selfcarehero.nativeapp.AuditRootFixRegressionTest" --no-daemon
./gradlew :app:testDebugUnitTest --tests "com.selfcarehero.nativeapp.Phase1AuditRegressionTest" --no-daemon
./gradlew :app:testDebugUnitTest --no-daemon
./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon
```
