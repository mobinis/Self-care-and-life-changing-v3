# Cairn Testing & QA Overhaul Sign-Off Checklist

Strict verification status policy: items marked **DONE AND VERIFIED** were executed directly in the workspace after final edits and passed. Items requiring JDK 17, Android SDK 36, or an Android emulator/device are marked **IMPLEMENTED BUT NOT VERIFIED (BLOCKED)** with their exact environment blocker.

---

## 1. Overhaul Task & Verification Matrix

| Task ID | Description | Files Changed / Added | Tests Affected | Work Completed | Commands Executed | Actual Results | Status & Remaining Blockers |
|---|---|---|---|---|---|---|---|
| **QA-01** | Repository-wide test & QA audit | `docs/quality/TEST_INVENTORY.md` | All `951` JVM + `45` TS + `5` `androidTest` cases | Audited every test directory, helper, in-app self-test engine, CI workflow, and reporting script | Python `@Test` discovery + TS test enumeration | `85` Kotlin test files (`951` `@Test` incl. `425` catalogue tests), `4` `testutil` helpers, `2` `androidTest` files (`5` `@Test`), `10` TS test files (`45` tests) | **DONE AND VERIFIED** |
| **QA-02** | Repair flaky / weak / brittle existing tests | `PluginHostRobolectricTest.kt`, `CairnUiNavigationAndA11yQaSuiteTest.kt`, `CairnSecurityPrivacyAndBackupQaSuiteTest.kt`, `Phase3TimeBlockingTest.kt`, `Phase4TasksAndGoalsTest.kt`, `Phase6ReflectTest.kt` | `4` Robolectric plugin tests + `106` QA/Phase behavioral checks | Replaced `Thread.sleep` with `AsyncTestAwait`, replaced weak/syntax-coupled assertions with behavior checks | `check_kotlin_syntax.py`, `check_static_quality.py` | Static syntax & no-sleep policy **PASSED**; JVM Robolectric execution blocked by missing JDK/SDK | **IMPLEMENTED BUT NOT VERIFIED** (Blocker: container has no JDK 17 / Android SDK 36) |
| **QA-03** | Shared deterministic test infrastructure & JaCoCo coverage | `testutil/{MainDispatcherRule,AsyncTestAwait,LocalLoopbackHttpServer,CairnTestFixtures}.kt`, `native/gradle/libs.versions.toml`, `native/app/build.gradle.kts` | Cross-cutting (`951` unit + `5` `androidTest`) | Added coroutine dispatcher rule, async await helper, `127.0.0.1` HTTP server, Room DB reset fix (`selfcare_hero_sanctuary.db`), Compose/WorkManager test deps, JaCoCo report task | `check_kotlin_syntax.py`, `check_static_quality.py` | Static checks **PASSED**; Gradle sync/coverage task blocked locally | **IMPLEMENTED BUT NOT VERIFIED** (Blocker: no JDK 17 / Gradle runtime in container) |
| **QA-04** | Expand ViewModel, Room, Time-Blocking, Growth Lab, WorkManager, Compose & Loopback HTTP security suites | `SanctuaryViewModelCoreAndPersistenceTest.kt`, `TimeBlockingEdgeCasesAndSyncTest.kt`, `GrowthLabAll14HubsAndLearningTest.kt`, `WorkManagerAndAlarmLifecycleRobolectricTest.kt`, `ComposeScreensAndAccessibilityRobolectricTest.kt`, `AiTransportHttpAndSecurityTest.kt` | `+28` new `@Test` methods across 6 files (total `951` JVM `@Test`) | Implemented real ViewModel+Room restart durability, DST/midnight/quick-placement time-blocking, all 14 Growth Lab hubs, WorkManager workers, Compose UI/a11y rules, and loopback HTTP transport security tests | `check_kotlin_syntax.py`, `check_static_quality.py`, `/tmp` report reconciliation smoke test | `0` syntax errors, `0` static violations, `951/951` discovered `@Test` reconciled in script smoke test; Gradle compilation/execution blocked locally | **IMPLEMENTED BUT NOT VERIFIED** (Blocker: no JDK 17 / Android SDK 36 in container) |
| **QA-05** | Expand TypeScript engine test suites | `src/engines/__tests__/commandPaletteEngine.test.ts`, `src/engines/__tests__/scienceAndSky.test.ts` | `+6` TS tests (total `45` TS tests across 10 files) | Added deterministic tests for command palette scoring/filtering and circadian/science engine math | `npm run lint`, `npm test` (3x), `npm run build` | `npm test`: **45/45 passed, 0 failed, 0 skipped** (3 consecutive runs); `tsc --noEmit` exit `0`; `vite build` exit `0` | **DONE AND VERIFIED** |
| **QA-06** | Add Android on-device instrumentation tests | `native/app/src/androidTest/java/com/selfcarehero/nativeapp/{AndroidKeystoreAndRoomInstrumentationTest,CairnPinAndHomeInstrumentationTest}.kt` | `5` instrumented `@Test` methods | Created Keystore hardware cipher test, Room v2->v5 migration test, notification channel test, and dark-mode Compose UI/a11y checks | `check_kotlin_syntax.py`, `check_static_quality.py` | Static checks **PASSED**; on-device execution not possible without emulator/device | **IMPLEMENTED BUT NOT VERIFIED (BLOCKED)** (Blocker: no Android emulator / `adb` / JDK 17 / SDK 36) |
| **QA-07** | Upgrade static gate, QA report reconciliation (`schema_version=2`) & CI workflows | `native/scripts/check_static_quality.py`, `native/scripts/generate_qa_report.py`, `.github/workflows/repo-checks.yml`, `.github/workflows/native.yml` | Full repository & CI pipeline (`--min-tests 950`) | Created token-aware static gate, upgraded QA reporter with JaCoCo + strict `@Test` source discovery reconciliation, wired nightly schedule & PR/push gates, and ordered `android_lint` + `cairn_qa_verify` independently before APK packaging | `check_static_quality.py`, `check_kotlin_syntax.py`, `verify_agent_skills.py`, `/tmp` positive/negative `generate_qa_report.py` smoke test | Static checks `0` violations, agent skills check **PASS**, positive `/tmp` reconciliation **PASS**, negative missing/skipped tests **FAIL non-zero** as designed | **STATIC CHECKS PASSED; CI WORKFLOW PENDING RUNNER** (Blocker: container cannot execute GitHub Actions / Gradle) |
| **QA-08** | Repository QA overhaul documentation | `docs/quality/TEST_INVENTORY.md`, `docs/quality/TEST_OVERHAUL_CHANGELOG.md`, `docs/quality/TESTING_OVERHAUL_CHECKLIST.md` | Documentation only | Documented complete inventory, changelog, commit `f47b5b3` recovery fixes, and remaining blockers | Manual cross-check against repo counts & command outputs | Exact counts (`951` JVM, `45` TS, `5` `androidTest`) match file discovery | **UPDATED AND CONSISTENT WITH SOURCE** |
| **QA-09** | Commit `f47b5b3` test compilation recovery (Phases A1–A5) | `GrowthLabAll14HubsAndLearningTest.kt`, `SanctuaryViewModelCoreAndPersistenceTest.kt`, `CairnUiNavigationAndA11yQaSuiteTest.kt`, `testutil/LocalLoopbackHttpServer.kt`, `androidTest/CairnPinAndHomeInstrumentationTest.kt` | `14` directly touched `@Test` methods + `LocalLoopbackHttpServer` consumers (`AiTransportHttpAndSecurityTest.kt`) | Resolved all reported stale APIs, constructor args, `com.sun.net.httpserver.*` dependency, and `androidTest` Compose `remember { mutableStateOf("") }` state bug | Preliminary Python syntax, static-quality, and cross-reference checks | Preliminary checks found 0 remaining syntax/banned-import errors across 89 test + 2 `androidTest` files | **IMPLEMENTED BUT NOT COMPILED/EXECUTED LOCALLY** (Blocker: container has no JDK 17 / Android SDK 36 — run GitHub Actions CI next) |

---

## 2. Repeatable Verification Commands (For Local JDK/SDK Workstation or GitHub Actions)

### Immediately Runnable in Web/Python Environment (Already Verified)
```bash
npm run lint
npm test
npm run build
python3 native/scripts/check_kotlin_syntax.py native/app/src
python3 native/scripts/check_static_quality.py
python3 .github/scripts/verify_agent_skills.py
```

### Required on Workstation with JDK 17 + Android SDK 36 (Blocked in Container)
```bash
cd native && ./gradlew :app:testDebugUnitTest :app:jacocoTestDebugUnitTestReport --no-daemon
cd native && ./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon
cd native && ./gradlew :app:cairnQaReport --no-daemon
cd native && ./gradlew :app:assembleDebug --no-daemon
```

### Required on Connected Android Device / Emulator (API 26–36)
```bash
cd native && ./gradlew :app:connectedDebugAndroidTest --no-daemon
```
