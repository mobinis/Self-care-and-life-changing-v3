# Cairn / BloomQuest — Full Repository Audit & Repair Report

- **Repository:** `https://github.com/mobinis/Self-care-and-life-changing-v3`
- **Android Identity:** `io.github.mobinis.cairn` (`versionCode = 37`, `versionName = 3.6.0`, Room schema `v5`, `androidx.core:core-ktx:1.15.0`)
- **Base `main` HEAD:** `a865138e8f5b94f41d1e85731039ffdfb06ad021` (fetched fresh; CI #115 run `50606560428`: 995 passed / 5 failed / 0 errors / 0 skipped out of 1,000)
- **Active Repair Branch:** `fix/cairn-full-audit-v3` (local only; prior branch `fix/full-repo-bug-elimination` preserved at `3fae74f`)
- **Push Status:** **Blocked externally** (no `GH_TOKEN`, `GITHUB_TOKEN`, or `gh` CLI credentials)
- **APK Built:** **No**

## 1. Root-Cause Fixes for All 5 CI #115 Failures

| CI Failure | Related ID | Root Cause | Minimal Safe Fix |
|---|---|---|---|
| **F-001** (`DeviceProtectedAlarmStoreTest.corruptJsonDegradesGracefullyWithoutThrowing`) | B-013 | Plain JUnit test hit `android.util.Log.w(...)` in `quarantineCorruptFile()` and retained an obsolete empty-on-corruption assertion. | Injected optional `warnLogger` into `DeviceProtectedAlarmStore` (defaults to `Log.w`). Updated test to assert typed `DirectBootLoadResult.Corrupt`, exact raw bytes in both `file` and `quarantinedFile`, emitted warnings, and `DecodeResult` `Missing` vs `Corrupt`. |
| **F-002** (`OpenSourceHarnessAndOAuthTest:318`) | B-012 | Source-contract test expected legacy `loadEncryptedCompanionStore` while `SanctuaryViewModelAgentHarness.kt:604` upgraded to `loadEncryptedCompanionStoreChecked`. | Updated assertion to `loadEncryptedCompanionStoreChecked` and asserted `DecryptFailed` blocks overwrite via `companionStoreDecryptBlockedKeys.add(...)`. Added Robolectric behavioral test in `Phase2AuditRegressionTest.kt`. |
| **F-003** (`Phase1AuditRegressionTest.b002...:134`) | B-014 | **Proven AndroidX `core:1.15.0` bug:** `AtomicFile.openRead()` deletes `target` (destroying corrupt primary evidence!) and renames legacy `.bak` → `target` whenever `.bak` exists, causing `recoveredFromBackup = false` and letting a stale `.bak` overwrite a valid primary. | Updated `loadWithRecovery()` to read `target` directly via `readFileBoundedOrNull()` **before** any `AtomicFile.openRead()`, quarantine corrupt primary bytes non-destructively, then explicitly recover `.bak` with `DirectBootRecoverySource.BACKUP_FILE`. Kept `AtomicFile(storeFile)` in `writeAtomic()`. |
| **F-004** (`Phase1AuditRegressionTest.b006...:169`) | B-014 | Same `AtomicFile.openRead()` legacy `.bak` swap through the event journal path. | Fixed by the same shared `loadWithRecovery()` direct-read fix; added `loadEventsOrThrow()` and `AtomicFile` permutation tests. |
| **F-005** (`WholeAppOverhaulAndRoutingTest:107`) | B-012 | Source-contract test expected legacy `loadEncryptedCompanionStore(` in `SanctuaryViewModel.kt`, while all 5 call sites (and extracted harness) use `loadEncryptedCompanionStoreChecked(`. | Updated ownership assertion to check `loadEncryptedCompanionStoreChecked(` in both `SanctuaryViewModel.kt` and `SanctuaryViewModelAgentHarness.kt`; kept save/delete checks intact. |

## 2. Additional Bugs Found & Repaired in This Pass

- **N-001 (P1, B-003):** `BootReceiver.runWithWakeLockAndFinish` caught `Exception`, swallowing coroutine `CancellationException`, and lacked an at-most-once guard for `onFinish`/`PendingResult.finish()`. Added explicit `catch (ce: CancellationException) { throw ce }` and `AtomicBoolean` single-finish guard.
- **N-002 (P1, B-001/B-002/B-006/B-011):** `NativeAlarmScheduler` still called `peekEvents()` in `flushDirectBootEventsToRoom()`, `loadUpcoming()` in `scheduleFromDeviceProtectedStore()`, and swallowed `removeByKey()` exceptions in `removeFromDirectBootStore()` and `cancelSelfTestAlarm()`. Migrated to typed `loadEventsResult()` / `loadSnapshotResult()` and `tryRemoveByKey()` with `Log.w` diagnostics; added `loadSnapshotOrThrow()` and `loadEventsOrThrow()` on `DeviceProtectedAlarmStore`; updated `AlarmAndProtectedHardeningTest.kt:343`.
- **N-003 (P1, B-004/B-015):** `SanctuaryViewModel.updateStateLocked()` now fails closed immediately with a user-facing toast when `vaultLoadState.value is VaultLoadState.LockedOrCorrupt` before running transform callbacks (backing up `SanctuaryRepository.ensureInitialized()`).
- **B-010 (P2):** Reconciled stale `871` test count in `docs/quality/CAIRN_QA_TEST_CATALOGUE.md` to exact scope-labelled counts: base `a865138e` = **1,000** unit tests / 93 files + **5** instrumentation tests / 2 files; post-Phase-2 = **1,006** unit tests / 94 files + **5** instrumentation tests / 2 files (**425** QA catalogue IDs).

## 3. Historical & Security Revalidation Summary

- **B-005:** Verified absent at `a865138e` (CI #115 executed 1,000 discovered unit tests).
- **B-007:** Verified all 4 native HTTP client classes (`CloudAiHubEngine`, `DirectAiTransportClient`, `OpenRouterOAuthHelper`, `OpenSourceHarnessClient`) set `instanceFollowRedirects = false` with explicit timeouts, and web `AiHubView.tsx` sets `redirect: 'error'`, `credentials: 'omit'`, `referrerPolicy: 'no-referrer'`.
- **B-008:** Confirmed `src/engines/__tests__/agentHarnessEngine.test.ts` tests 40+ adversarial IPv4/IPv6/trailing-dot/NAT64/zone-ID/localhost-subdomain/metadata/single-label SSRF vectors (52/52 JS/TS tests passed).
- **B-009:** Confirmed `parseOAuthCallbackCode()` rejects control chars, >2048 chars, duplicate `code`/`state` via `getAll()`, uses `constantTimeEqual`, and enforces single-use replay/expiry checks.
- **TB-001:** Confirmed present on `a865138e` (`TimeBlockingAlmanacEngine.kt:352`).
- **AL-001:** Deferred P3 theoretical modular `offsetRequestCode(base, 10_000)` collision.
- **B-016 (External Blocker):** 5 Android instrumentation tests across 2 files require a device/emulator (`adb`/SDK unavailable in container).
- **B-017 (External Blocker):** 63 Android Lint warnings from CI #115 require downloading `lint-results-debug.xml` (auth-gated HTTP 401/403) or running `:app:lintDebug` in JDK 17 / Android SDK 36.

## 4. Test Execution Matrix

### Passed (Executed Locally)
- `python3 .github/scripts/verify_agent_skills.py` — exit `0` (16 skill files, 4 license files, 3 workflow docs)
- `python3 native/scripts/check_kotlin_syntax.py native/app/src` — exit `0` (0 traps across 276 Kotlin files)
- `python3 native/scripts/check_static_quality.py` — exit `0` (0 violations: 180 main, 94 unit test, 2 androidTest)
- `npm run lint` — exit `0`
- `npx --yes tsx --test src/engines/__tests__/*.test.ts src/utils/__tests__/*.test.ts` — exit `0` (`52/52` passed)
- `npm run build` — exit `0` (`vite build` succeeded in `1.11s`)
- Source-contract assertions & zero `.readBytes(` check in `native/app/src/main/java/` — all passed

### Failed / Skipped
- None among locally executable checks.

### Not Executed / Blocked
- `./gradlew :app:testDebugUnitTest :app:jacocoTestDebugUnitTestReport --no-daemon` — blocked (no JDK 17 / Android SDK)
- `./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon` — blocked (no JDK 17 / Android SDK)
- 5 Android instrumentation tests (`src/androidTest/java`) — blocked (no `adb` / device / emulator)
- APK assembly — **not executed** (prohibited without explicit request + no JDK/SDK)
- Remote push / PR — blocked (no GitHub credentials)

## 5. Exact Next Commands (JDK 17 / Android SDK 36 Environment)

```bash
cd native
./gradlew :app:testDebugUnitTest --tests "com.selfcarehero.nativeapp.DeviceProtectedAlarmStoreTest" --no-daemon
./gradlew :app:testDebugUnitTest --tests "com.selfcarehero.nativeapp.OpenSourceHarnessAndOAuthTest" --no-daemon
./gradlew :app:testDebugUnitTest --tests "com.selfcarehero.nativeapp.WholeAppOverhaulAndRoutingTest" --no-daemon
./gradlew :app:testDebugUnitTest --tests "com.selfcarehero.nativeapp.Phase1AuditRegressionTest" --no-daemon
./gradlew :app:testDebugUnitTest --tests "com.selfcarehero.nativeapp.Phase2AuditRegressionTest" --no-daemon
./gradlew :app:testDebugUnitTest :app:jacocoTestDebugUnitTestReport --no-daemon
./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon
```
