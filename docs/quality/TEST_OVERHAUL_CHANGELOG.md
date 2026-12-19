# Cairn Testing & QA Overhaul Changelog

Summary of every repair, architectural upgrade, newly added test suite, and CI/static gate introduced during the repository-wide QA overhaul.

---

## 1. Repaired & Upgraded Existing Tests

- **Eliminated non-deterministic waits (`PluginHostRobolectricTest.kt`):**
  - Replaced raw `Thread.sleep(...)` waits with bounded polling (`AsyncTestAwait.awaitCondition(...)`) backed by `MainDispatcherRule`, eliminating coroutine/Robolectric timing races.
- **Replaced fragile source-inspection / weak assertions (`CairnUiNavigationAndA11yQaSuiteTest.kt`, `CairnSecurityPrivacyAndBackupQaSuiteTest.kt`, `Phase3TimeBlockingTest.kt`, `Phase4TasksAndGoalsTest.kt`, `Phase6ReflectTest.kt`):**
  - Replaced brittle variable-name/regex checks and weak `assertTrue(result.isNotBlank())` checks with behavioral assertions testing rendered component contracts, boundary inputs, error/rejection states, and real data invariants.
- **Fixed Robolectric storage reset (`testutil/CairnTestFixtures.kt`):**
  - Added explicit deletion of `selfcare_hero_sanctuary.db` (`AppDatabase.DB_NAME` + `-wal` / `-shm`) in `resetRobolectricAppStorage` so fresh-VM persistence tests verify genuine Room disk durability without leaking state into sibling Robolectric tests.

---

## 2. Shared Test Infrastructure & Gradle Coverage Tooling

- **Created `native/app/src/test/java/com/selfcarehero/nativeapp/testutil/`:**
  - `MainDispatcherRule.kt` — deterministic coroutine `Dispatchers.Main` rule.
  - `AsyncTestAwait.kt` — non-blocking polling condition helper.
  - `LocalLoopbackHttpServer.kt` — embedded `127.0.0.1` HTTP test server for offline REST/OAuth/AI-harness testing.
  - `CairnTestFixtures.kt` — clean Robolectric app state reset & test data fixtures.
- **Updated `native/gradle/libs.versions.toml` & `native/app/build.gradle.kts`:**
  - Added version-aligned `androidx-work-testing`, `androidx-ui-test-junit4`, and `androidx-ui-test-manifest` dependencies across `testImplementation` and `androidTestImplementation`.
  - Configured JaCoCo (`jacocoTestDebugUnitTestReport`) outputting XML + HTML line/branch/instruction coverage reports.
  - Upgraded Gradle `:app:cairnQaReport` task to enforce `--min-tests 950`, `--jacoco-xml`, `--test-src-dir app/src/test/java`, and `--android-test-dir app/src/androidTest/java`.

---

## 3. Expanded Automated Test Coverage

### Kotlin JVM / Robolectric (`+28` `@Test` methods across 6 new suites)
1. **`SanctuaryViewModelCoreAndPersistenceTest.kt` (4 tests):** Startup/SavedStateHandle initialization, QuickAdd + Habit restart persistence across distinct Room-backed `SanctuaryViewModel` instances, PBKDF2 PIN hashing + progressive rate-limiting lockout + factory reset, corrupt backup rejection & encrypted sync token roundtrip.
2. **`TimeBlockingEdgeCasesAndSyncTest.kt` (5 tests):** Non-UTC/DST boundaries and month-end day clamping, midnight-crossing interval unwrap and unplanned overlap detection, all 4 `QuickPlacement` strategies, consecutive series recalculation & timeline chronological ordering, `computePlannedVsElapsed` + `validatePastTimeLogDraft`/`normalizePastTimeLog`.
3. **`GrowthLabAll14HubsAndLearningTest.kt` (6 tests):** Full coverage across all 14 `GrowthHub.entries`, `GrowthScienceEngine` + SM-2 spaced repetition, `FeynmanEngine`, `CourseAndLearningProgressionEngine`, `VirtueEngine` 13 virtues, `MindMapEngine` cycle guard, `BecomingEngine`, `CompoundingMetric` zero-target safety, `LifeAtlasEngine`, `XpAndStreakEngine` rest-day protection, and `RelationshipEngine`.
4. **`WorkManagerAndAlarmLifecycleRobolectricTest.kt` (5 tests):** `AlarmChannelManager` recreation of deleted notification channels, `AlarmWatchdogWorker` via `TestListenableWorkerBuilder`, `NudgeAlarmWorker` broadcast intent verification, `BootReceiver` spoofed/timezone intent defense, and `DeviceProtectedAlarmStore` atomic upsert/remove/catch-up window.
5. **`ComposeScreensAndAccessibilityRobolectricTest.kt` (4 tests):** Compose UI + semantics tree verification (`createComposeRule()`) for `PinLockGateScreen` invalid PIN error + unlock + lockout disable state + `"Go Back"`, `CairnEmptyState` heading semantics & CTA, and `CairnSearchField` query entry & clear button.
6. **`AiTransportHttpAndSecurityTest.kt` (4 tests):** Local loopback HTTP verification of Gemini retry on HTTP 429/503, pre-cancel short-circuit, HTTP 302 redirect rejection (`SecurityException`), >2 MiB body cap, case-insensitive `x-goog-api-key` + API-key redaction on HTTP 400 error body, `OpenSourceHarnessClient` Basic Auth health probe, `OpenRouterOAuthHelper` PKCE/callback/token exchange, and `EncryptedBackupCodec` tampered archive rejection.

### TypeScript Engine Suites (`+6` `test()` cases, verified passing locally)
1. **`src/engines/__tests__/commandPaletteEngine.test.ts` (4 tests):** Command scoring, prefix boosts, category filter chips, empty-query prioritization.
2. **`src/engines/__tests__/scienceAndSky.test.ts` (2 tests):** Circadian solar window phase calculation and science-backed protocol lookup boundaries.

### Android Instrumentation (`+5` `@Test` methods across 2 new suites)
1. **`native/app/src/androidTest/java/com/selfcarehero/nativeapp/AndroidKeystoreAndRoomInstrumentationTest.kt` (3 tests):** Real Android Keystore cipher hardware encrypt/decrypt/tamper rejection, Room v2->v5 migration validation (`MigrationTestHelper`), notification channel DND bypass verification.
2. **`native/app/src/androidTest/java/com/selfcarehero/nativeapp/CairnPinAndHomeInstrumentationTest.kt` (2 tests):** Real-device Compose rendering and accessibility actions for PIN gate, empty states, and dark-mode search controls.

---

## 4. Static Quality Gate, QA Reporter & CI Hardening

- **`native/scripts/check_static_quality.py` (New):** Token-aware scanner (strips comments and string literals before regex checks) prohibiting `@Ignore`/`@Disabled`, empty `@Test` functions, raw `Thread.sleep` outside `testutil/`, raw Compose `Color(0x...)` / `Color.White` / `Color.Black` / `FontWeight.Black` outside `ui/theme/`, and `WebView` / `GlobalScope` / `allowMainThreadQueries` / hardcoded key prefixes in production code.
- **`native/scripts/generate_qa_report.py` (Schema v2 Upgrade):** Added JaCoCo package coverage breakdown (`--jacoco-xml`), strict Kotlin `@Test` source-discovery reconciliation (`--test-src-dir`, supporting backticked method names), `androidTest` inventory (`--android-test-dir`), `--ts-summary-json`, Git provenance metadata, and fail-closed exit if *any* discovered or catalogued test did not execute or was skipped.
- **`.github/workflows/repo-checks.yml`:** Preserved `verify-agent-skills` job name required by branch protection rules; added `verify-static-and-ts` running Node 20 `npm run lint`, `npm test`, `npm run build`, `check_kotlin_syntax.py`, and `check_static_quality.py` on every push/PR.
- **`.github/workflows/native.yml`:** Added nightly `schedule` (`0 3 * * *`), expanded trigger paths to cover `docs/quality/cairn_qa_test_catalogue.json` and `.github/**`, integrated `check_static_quality.py`, `:app:jacocoTestDebugUnitTestReport`, `--min-tests 950` + JaCoCo/source reconciliation flags, and unconditional QA/Coverage/Lint artifact upload when tests run; preserved `skip_tests` gate and `upload_to_gofile: default false`.

---

## 5. Commit `f47b5b3` Unit Test Compilation Recovery & CI Ordering Fix

- **Aligned `GrowthLabAll14HubsAndLearningTest.kt` with current production Kotlin declarations:**
  - Replaced removed `CalisthenicsEngine` with `WorkoutScienceEngine` (`evaluateWeeklyMuscleBalance`, `getRpeAutoregulationGuidance`, `WorkoutSessionRecord`, `WorkoutExerciseLog`, `WorkoutSet`).
  - Replaced stale `AppState.domains`, `RewardActionKind.HABIT_TOGGLE`, and `state.xp` with `state.connectedDomains`, `RewardActionKind.HABIT_CHECK`, and `XpAndStreakEngine.computeProgression(ev).totalXp`.
  - Replaced `FeynmanEngine.PROMPT_MODES` with `FeynmanEngine.FEYNMAN_PROMPT_MODES`, and `CourseAndLearningProgressionEngine.toggleCourseLesson` with `CourseAndLearningProgressionEngine.applyCourseLessonToggleCascade`.
  - Replaced legacy `BecomingEngine.applyPracticeAction(store=..., actionTitle=..., dateStr=...)` with `BecomingEngine.createPathway(..., initialPractice = BecomingPractice(..., durationMinutes = 10))` + `BecomingEngine.applyPracticeAction(...)` verifying XP awards and `dedupeSameDayPractice = true`.
  - Replaced removed `state.protectedRestDays` / `XpAndStreakEngine.calculateStreak` with `XpAndStreakEngine.useRestDayToken(...)` and `TimeBlockingAlmanacEngine.buildYearHeatmap(...)` with `TimeBlockTask` + `UnplannedTimeLog` (`outcome = "recovery"`).
- **Fixed `SanctuaryViewModelCoreAndPersistenceTest.kt`:**
  - Replaced stale `domains` and `xp` accesses on `AppState` with `connectedDomains` and `XpAndStreakEngine.computeProgression(state.ev).totalXp`.
- **Fixed `qa/CairnUiNavigationAndA11yQaSuiteTest.kt`:**
  - Corrected `BecomingPractice(..., estimatedMinutes = 25)` to `durationMinutes = 25` and selected the newly prepended pathway via `first { it.domainKey == "focus" }.id`.
- **Replaced `testutil/LocalLoopbackHttpServer.kt`:**
  - Removed desktop-JDK `com.sun.net.httpserver.*` imports unavailable in Android unit-test compilation and implemented a deterministic HTTP/1.1 loopback server on `java.net.ServerSocket(0, 50, 127.0.0.1)` with `Connection: close`, chunked/Content-Length body parsing, case-preserving header capture, and clean shutdown.
- **Fixed Compose state handling in `androidTest/.../CairnPinAndHomeInstrumentationTest.kt`:**
  - Replaced non-reactive `var query = ""` inside `setContent` with `var query by remember { mutableStateOf("") }` + `composeRule.waitForIdle()`.
- **Updated `.github/workflows/native.yml`:**
  - Ensured `android_lint` executes independently (`if: ${{ !cancelled() && inputs.skip_tests != true }}`), moved `cairn_qa_verify` and `Upload Cairn QA, Coverage & Test Reports` BEFORE APK packaging, and gated Debug/Release APK packaging on `unit_tests`, `android_lint`, and `cairn_qa_verify` unless `skip_tests == true`.

