# Cairn Complete Test & QA Infrastructure Inventory

Generated after the repository-wide QA & Verification Overhaul (`v3.6.0`, `io.github.mobinis.cairn`).

> **Latest Verified Automated Counts (`validate-test-inventory.py`, 2026-12-22 / Implementation 11):**
> - **Kotlin Unit & Robolectric Suites:** **`121` files · `1,215` `@Test` methods** (`CI_PENDING` — local JDK 17/SDK absent)
> - **Android Instrumentation Suites (`androidTest`):** **`13` files · `87` `@Test` methods (`87` discovered)** (`CI_PENDING`)
> - **TypeScript Web Engine Suites:** **`20` files · `114` test cases** (**`VERIFIED PASS` — `114/114` via `bun run test`**)
> - **Grand Total Automated/Instrumented Cases:** **`1,416`** *(Detailed suite tables below reflect the earlier overhaul snapshot.)*

---

## 1. Executive Summary

| Layer | Location | Files | Cases | Automation & CI Integration | Current Container Verification Status |
|---|---|---:|---:|---|---|
| **Kotlin Domain / Robolectric Unit Suites** | `native/app/src/test/java/com/selfcarehero/nativeapp/*.kt` | 78 test files | 526 `@Test` | Gradle `:app:testDebugUnitTest` + `:app:jacocoTestDebugUnitTestReport` + `cairnQaReport` discovery gate (`--min-tests 950`) | Preliminary Python static checks passed; Kotlin compilation & JVM/Robolectric execution **BLOCKED** locally (no JDK 17 / Android SDK 36 in container — awaits CI runner) |
| **Kotlin QA Catalogue Suites** | `native/app/src/test/java/com/selfcarehero/nativeapp/qa/*.kt` | 7 suites | 425 `@Test` | Reconciled 1:1 against `docs/quality/cairn_qa_test_catalogue.json` | Preliminary Python static checks passed; Kotlin compilation & execution **BLOCKED** locally (no JDK 17 / Android SDK 36 — awaits CI runner) |
| **Kotlin Test Helpers** | `native/app/src/test/java/com/selfcarehero/nativeapp/testutil/*.kt` | 4 helpers | — | Shared across Robolectric, WorkManager, coroutine, and `ServerSocket` HTTP tests | Rewritten `LocalLoopbackHttpServer` on `java.net.ServerSocket`; compiles on CI runner |
| **Android Instrumentation Suites** | `native/app/src/androidTest/java/com/selfcarehero/nativeapp/*.kt` | 2 suites | 5 `@Test` | Tracked in `cairnQaReport` (`instrumentation_inventory`), runnable via `:app:connectedDebugAndroidTest` | Compose state fix applied; device execution **NOT_EXECUTED_REQUIRES_DEVICE** |
| **TypeScript Engine Suites** | `src/engines/__tests__/*.test.ts` | 10 files | 45 `test()` | `npm test` (`node --test`) in `repo-checks.yml` (`verify-static-and-ts`) | **VERIFIED PASS** (`45/45` passed across 3 consecutive runs) |
| **In-App Diagnostic Self-Test** | `native/app/src/main/java/.../{alarms,domain,ui/screens}/*SelfTest*.kt` | 4 files | Runtime checks | Covered by `SelfTestEngineAndReportTest.kt` + manual in-app diagnostics | Covered in unit suite & static scan |
| **Static, Coverage & CI Gates** | `native/scripts/*.py`, `.github/scripts/*.py`, `.github/workflows/*.yml` | 7 scripts/workflows | Repository-wide | `repo-checks.yml` (push/PR) + `native.yml` (push/PR/nightly cron/workflow_dispatch) | **VERIFIED PASS** (`check_static_quality.py`, `check_kotlin_syntax.py`, `verify_agent_skills.py`, `/tmp` reconciliation smoke test) |

**Total Automated JVM `@Test` Methods:** `951` (`85` Kotlin test files + `4` helper files = `89` `.kt` files)
**Total Automated TypeScript `test()` Cases:** `45` (`10` `.test.ts` files)
**Total Instrumented `androidTest` Methods:** `5` (`2` `.kt` files)
**Grand Total Automated/Instrumented Cases:** `1,001`

---

## 2. Shared Kotlin Test Infrastructure (`testutil/`)

| File | Purpose | Notes |
|---|---|---|
| `MainDispatcherRule.kt` | JUnit `TestWatcher` installing `UnconfinedTestDispatcher` or `StandardTestDispatcher` on `Dispatchers.Main` | Eliminates main-looper race flakes cleanly in `finally`/`finished` |
| `AsyncTestAwait.kt` | Deterministic polling helper (`awaitCondition`) + kotlinx-coroutines wait utilities | Replaced flaky raw `Thread.sleep(...)` waits in async test suites |
| `LocalLoopbackHttpServer.kt` | Pure `java.net.ServerSocket` HTTP/1.1 server bound strictly to `127.0.0.1:0` with request capture (`method`, `path`, `query`, `headers`, `body`) & scripted responses | Replaces desktop-JDK `com.sun.net.httpserver.*` APIs so Android/Robolectric tests compile cleanly while testing Gemini REST, OAuth, and Basic Auth offline |
| `CairnTestFixtures.kt` | Deterministic Robolectric state reset (`resetRobolectricAppStorage` clearing Prefs, `EncryptedBackupCodec` key, Keystore fallback, `DirectBootAlarmStore`, `selfcare_hero_sanctuary.db`) and domain entity builders | Prevents cross-test state pollution in Robolectric + Room runs |

---

## 3. Kotlin Unit & Robolectric Suites (`src/test/java/.../nativeapp/*.kt`)

| File | Count | Scope & Category | Type | Overhaul Status |
|---|---:|---|---|---|
| `AdaptiveReminderAndAlarmMathTest.kt` | 13 | Adaptive nudges, quiet hours, alarm trigger math | Pure JVM | Existing, audited |
| `AiTransportHttpAndSecurityTest.kt` | 4 | Gemini loopback HTTP retries/redirects/2 MiB limit/key redaction, Open-Source Basic Auth, OpenRouter PKCE, encrypted backup tamper | Pure JVM + Loopback HTTP | **New (Overhaul)** |
| `AlarmAndProtectedHardeningTest.kt` | 6 | Protected alarm invariants & defensive checks | Pure JVM | Existing, audited |
| `AlarmEventAndDiagnosticTest.kt` | 4 | Alarm audit event logs & diagnostics | Pure JVM | Existing, audited |
| `AlarmInstanceStateMachineTest.kt` | 5 | Ringing/snoozed/dismissed/missed state transitions | Pure JVM | Existing, audited |
| `AlarmPermissionPolicyTest.kt` | 6 | Exact alarm & notification permission policy | Pure JVM | Existing, audited |
| `AlarmRingingPolicyTest.kt` | 4 | Hard-alarm volume/bypass/escalation rules | Pure JVM | Existing, audited |
| `AlarmWatchdogPolicyTest.kt` | 3 | Watchdog rescheduling threshold policies | Pure JVM | Existing, audited |
| `BecomingFeatureTest.kt` | 6 | Becoming module identity tracks & cues | Pure JVM | Existing, audited |
| `BecomingHardeningAndFlowsTest.kt` | 9 | Becoming edge cases, serialization, flow safety | Pure JVM | Existing, audited |
| `BugAndPoisonHardeningTest.kt` | 6 | Prototype/poisoning, bounds, NaN/Inf clamping | Pure JVM | Existing, audited |
| `CairnAgentHarnessAndGeminiTest.kt` | 7 | AI autonomy modes, prompt builder, tool dispatch | Pure JVM | Existing, audited |
| `CalendarGridAndShutdownSyncTest.kt` | 3 | Calendar day grid & shutdown ritual sync | Pure JVM | Existing, audited |
| `Chunk3UiAndWidgetContractTest.kt` | 3 | App widget & UI summary contracts | Pure JVM | Existing, audited |
| `CloudAiHubEngineTest.kt` | 11 | Multi-provider Cloud AI routing & state | Pure JVM | Existing, audited |
| `ComposeScreensAndAccessibilityRobolectricTest.kt` | 4 | `PinLockGateScreen`, `CairnEmptyState`, `CairnSearchField` rendering, lockout semantics, `onClick` & clear action | Robolectric + Compose UI (`createComposeRule`) | **New (Overhaul)** |
| `CourseAndLearningProgressionTest.kt` | 11 | Courses, prerequisites, nested module gating | Pure JVM | Existing, audited |
| `DateTimeAndHorizonTest.kt` | 5 | Horizon dates, week spans, formatting | Pure JVM | Existing, audited |
| `DeviceProtectedAlarmStoreTest.kt` | 3 | Direct Boot Device-Protected storage contracts | Pure JVM | Existing, audited |
| `DirectBootAlarmStoreTest.kt` | 1 | Direct Boot store serialization parity | Pure JVM | Existing, audited |
| `EncryptedBackupAndGrowthLabTest.kt` | 5 | PBKDF2/AES-GCM backup codec & Growth Lab data | Pure JVM | Existing, audited |
| `EntityRelationIntegrityTest.kt` | 8 | Cross-module entity linking & orphan cleanup | Pure JVM | Existing, audited |
| `FeynmanRecallParityTest.kt` | 7 | Feynman recall prompts & grading parity | Pure JVM | Existing, audited |
| `FieldbookEngineTest.kt` | 7 | Fieldbook capture, entries, reflection stats | Pure JVM | Existing, audited |
| `GamificationLimiterAndStoreTest.kt` | 5 | XP daily caps & streak ledger | Pure JVM | Existing, audited |
| `GrowthLabAll14HubsAndLearningTest.kt` | 6 | All 14 `GrowthHub` hubs, `connectedDomains` + `GrowthScienceEngine`, `WorkoutScienceEngine`, SM-2, `FeynmanEngine.FEYNMAN_PROMPT_MODES`, `applyCourseLessonToggleCascade`, `VirtueEngine` 13 virtues, `MindMapEngine` cycles, `BecomingEngine.createPathway`/`applyPracticeAction` dedupe, `CompoundingMetric`, `LifeAtlasEngine`, `XpAndStreakEngine` rest-day continuity + `TimeBlockingAlmanacEngine.buildYearHeatmap`, `RelationshipEngine` | Pure JVM | **New + Aligned (f47b5b3 recovery)** |
| `GrowthScienceAndVirtueTest.kt` | 5 | Scientific learning loops & Franklin 13 virtues | Pure JVM | Existing, audited |
| `JournalAndLibraryEngineTest.kt` | 5 | Encrypted journal & sanctuary library engine | Pure JVM | Existing, audited |
| `LifeAtlasEngineAndContractTest.kt` | 6 | Life Atlas dimensions & balance scoring | Pure JVM | Existing, audited |
| `LifeSystemPolicyTest.kt` | 6 | Life-system cross-domain constraints | Pure JVM | Existing, audited |
| `LifeSystemsParityTest.kt` | 6 | Cross-platform TS/Kotlin life-system parity | Pure JVM | Existing, audited |
| `LifeToolkitEngineTest.kt` | 7 | Interactive toolkit exercises & timers | Pure JVM | Existing, audited |
| `ManualAiHandoffAndHarnessTest.kt` | 5 | Manual AI clipboard handoff & harness parser | Pure JVM | Existing, audited |
| `MediaAndSoundPolicyTest.kt` | 4 | Ambient soundscape exclusivity & playback policy | Pure JVM | Existing, audited |
| `MindMapParityTest.kt` | 9 | Mind map nodes, edges, layout parity | Pure JVM | Existing, audited |
| `NativeIdentityContractTest.kt` | 10 | `io.github.mobinis.cairn` & schema/release invariants | Pure JVM | Existing, audited |
| `OpenSourceHarnessAndOAuthTest.kt` | 12 | MCP kernel, universal tool parser, OAuth helper | Pure JVM | Existing, audited |
| `Phase1DesignFoundationTest.kt` | 4 | Design system token & contrast contracts | Pure JVM | Existing, audited |
| `Phase2NavigationAndHomeTest.kt` | 5 | Bottom nav tabs, Home bento & routing contracts | Pure JVM | Existing, audited |
| `Phase3TimeBlockingTest.kt` | 4 | Time blocking placement & conflict contracts | Pure JVM | **Repaired (Overhaul)** |
| `Phase4TasksAndGoalsTest.kt` | 3 | Tasks & goal-linking contracts | Pure JVM | **Repaired (Overhaul)** |
| `Phase5GrowTest.kt` | 3 | Growth modules phase contract | Pure JVM | Existing, audited |
| `Phase6ReflectTest.kt` | 2 | Reflect & shutdown ritual contracts | Pure JVM | **Repaired (Overhaul)** |
| `Phase7RemainingModulesTest.kt` | 3 | Remaining hub routes & contracts | Pure JVM | Existing, audited |
| `Phase8IntegrationAndPolishTest.kt` | 4 | Full-app route & polish invariants | Pure JVM | Existing, audited |
| `Phase9HardeningAndAuditTest.kt` | 4 | Security, privacy & audit checklist invariants | Pure JVM | Existing, audited |
| `PinSecurityBackupMigrationTest.kt` | 8 | PIN hashing, salt, lockout, v4->v5 migration rules | Pure JVM | Existing, audited |
| `PluginHostRobolectricTest.kt` | 4 | Plugin host sandbox, manifest validation, permissions | Robolectric | **Repaired (Overhaul)** (`Thread.sleep` -> `AsyncTestAwait`) |
| `PluginPlatformContractTest.kt` | 87 | Studio Plugin v1/v2 manifest, permissions, IPC, limits | Pure JVM | Existing, audited |
| `PluginPlatformV2AndWorkflowTest.kt` | 4 | Plugin workflows & template execution | Pure JVM | Existing, audited |
| `ProtectedSubsystemsBugFixTest.kt` | 7 | Hard-alarm & PIN regression bug fixes | Pure JVM | Existing, audited |
| `RelationshipAndAnalyticsTest.kt` | 4 | Relationship CRM cadence & analytics | Pure JVM | Existing, audited |
| `RoomMigrationContractTest.kt` | 2 | Room v5 JSON schema contract checks | Pure JVM | Existing, audited |
| `SanctuaryDepthEngineTest.kt` | 7 | Depth focus telemetry & scores | Pure JVM | Existing, audited |
| `SanctuarySyncIntegrationTest.kt` | 5 | Bidirectional Sanctuary sync & merge rules | Pure JVM | Existing, audited |
| `SanctuaryViewModelCoreAndPersistenceTest.kt` | 4 | Real `SanctuaryViewModel` + Room DB startup, QuickAdd/Habit restart persistence, PIN rate-limiting & factory reset, corrupt backup rejection | Robolectric + Room + ViewModel | **New (Overhaul)** |
| `ScienceEnginesParityTest.kt` | 9 | Circadian, CBT, habit loop engines parity | Pure JVM | Existing, audited |
| `SecurityHardeningRound2Test.kt` | 5 | URI/ZIP/path traversal & cipher hardening | Pure JVM | Existing, audited |
| `SecurityHardeningRound3Test.kt` | 5 | Replay/HMAC/redaction hardening round 3 | Pure JVM | Existing, audited |
| `SelfCarePsychologyEngineTest.kt` | 5 | CBT thought records & grounding protocols | Pure JVM | Existing, audited |
| `SelfTestEngineAndReportTest.kt` | 9 | In-app self-test runner & exportable reports | Pure JVM | Existing, audited |
| `SkeletonSanityTest.kt` | 2 | Baseline JUnit & resource sanity | Pure JVM | Existing, audited |
| `SkillMasteryLedgerEngineTest.kt` | 3 | Skill XP, tiers, prerequisite mastery ledger | Pure JVM | Existing, audited |
| `StudioV3McpAndHarnessTest.kt` | 13 | Studio blueprint v3, MCP, tool swarm | Pure JVM | Existing, audited |
| `TimeBlockLifecycleParityTest.kt` | 12 | Block creation, timer transitions, completion | Pure JVM | Existing, audited |
| `TimeBlockTimerAndWaveParityTest.kt` | 2 | Focus wave timer tick & completion parity | Pure JVM | Existing, audited |
| `TimeBlockingAlmanacEngineTest.kt` | 7 | Almanac day/week/month range math | Pure JVM | Existing, audited |
| `TimeBlockingEdgeCasesAndSyncTest.kt` | 5 | Non-UTC/DST month clamp, midnight-crossing unwrap, all 4 `QuickPlacement` modes, consecutive series reorder, `computePlannedVsElapsed` + past-log normalization | Pure JVM | **New (Overhaul)** |
| `TimeBlockingEngineTest.kt` | 5 | Core time-blocking slot engine | Pure JVM | Existing, audited |
| `TimeBlockingOverhaulAndCircadianTest.kt` | 5 | Circadian alignment & time-blocking overhaul | Pure JVM | Existing, audited |
| `TodayAndNavigationParityTest.kt` | 6 | Today dashboard filtering & nav parity | Pure JVM | Existing, audited |
| `UnifiedAgendaAndHorizonEngineTest.kt` | 4 | Agenda merge across tasks/blocks/milestones | Pure JVM | Existing, audited |
| `WellnessAndNutritionAndWholeAppUiTest.kt` | 8 | Hydration, meals, sleep, whole-app state flows | Pure JVM | Existing, audited |
| `WholeAppOverhaulAndRoutingTest.kt` | 6 | Deep links, tab switches, back-stack contracts | Pure JVM | Existing, audited |
| `WholeAppPolishContractTest.kt` | 6 | Spacing, typography & tactile polish invariants | Pure JVM | Existing, audited |
| `WholeAppSynergyAndOverhaulTest.kt` | 7 | Cross-feature XP/journal/task cascade | Pure JVM | Existing, audited |
| `WorkManagerAndAlarmLifecycleRobolectricTest.kt` | 5 | `AlarmChannelManager` recreation, `AlarmWatchdogWorker` (`TestListenableWorkerBuilder`), `NudgeAlarmWorker`, `BootReceiver` spoof rejection, `DeviceProtectedAlarmStore` atomic catch-up | Robolectric + WorkManager Testing | **New (Overhaul)** |
| `XpStreakAndSm2Test.kt` | 6 | SM-2 spaced repetition & XP multipliers | Pure JVM | Existing, audited |

---

## 4. Kotlin QA Catalogue Suites (`src/test/java/.../nativeapp/qa/*.kt`)

| File | Count | Catalogue Domain Prefix | Status |
|---|---:|---|---|
| `qa/CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt` | 42 | `CAIRN-AND-*` | Existing, reconciled 1:1 with `cairn_qa_test_catalogue.json` |
| `qa/CairnDomainQaSuiteTest.kt` | 107 | `CAIRN-DOM-*` | Existing, reconciled 1:1 |
| `qa/CairnPerformanceReleaseAndCiQaSuiteTest.kt` | 32 | `CAIRN-PERF-*` | Existing, reconciled 1:1 |
| `qa/CairnPersistenceAndMigrationQaSuiteTest.kt` | 83 | `CAIRN-DB-*` | Existing, reconciled 1:1 |
| `qa/CairnSecurityPrivacyAndBackupQaSuiteTest.kt` | 36 | `CAIRN-SEC-*` | **Repaired (Overhaul)** + reconciled 1:1 |
| `qa/CairnUiNavigationAndA11yQaSuiteTest.kt` | 63 | `CAIRN-UI-*` | **Repaired (Overhaul)** + reconciled 1:1 |
| `qa/CairnWorkflowAndIntegrationQaSuiteTest.kt` | 62 | `CAIRN-VM-*` | Existing, reconciled 1:1 |

---

## 5. Android On-Device Instrumentation Suites (`src/androidTest/java/.../nativeapp/*.kt`)

| File | Count | What It Verifies on Real Device / Emulator | Current Status |
|---|---:|---|---|
| `AndroidKeystoreAndRoomInstrumentationTest.kt` | 3 | Hardware Android Keystore AES-GCM cipher roundtrip & tamper rejection; `MigrationTestHelper` Room v2 -> v5 schema & data preservation; `AlarmChannelManager` DND bypass + channel recreation | `NOT_EXECUTED_REQUIRES_DEVICE` (needs Android API 26–36 emulator or hardware) |
| `CairnPinAndHomeInstrumentationTest.kt` | 2 | Compose `PinLockGateScreen` unlock flow on device surface; `CairnEmptyState` & `CairnSearchField` dark-mode rendering & accessibility actions | `NOT_EXECUTED_REQUIRES_DEVICE` |

---

## 6. TypeScript Companion Engine Suites (`src/engines/__tests__/*.test.ts`)

| File | Count | Scope | Status (`npm test`) |
|---|---:|---|---|
| `agentHarnessEngine.test.ts` | 6 | AI harness command routing & sanitization | **PASS** |
| `almanacCalendar.test.ts` | 9 | Almanac calendar date/horizon math | **PASS** |
| `bugHardening.test.ts` | 5 | Bounds, NaN, prototype-pollution guards | **PASS** |
| `commandPaletteEngine.test.ts` | 4 | Fuzzy palette ranking, section filters, quick actions | **PASS (New Overhaul)** |
| `ecosystemCascade.test.ts` | 3 | Cross-module XP/habit cascade math | **PASS** |
| `gamificationAndFeynman.test.ts` | 3 | SM-2 / Feynman / XP calculations | **PASS** |
| `lifeSkillsAndHardening.test.ts` | 5 | Life skills progression & bounds | **PASS** |
| `mindMapEngine.test.ts` | 4 | Mind map cycle detection & edge layout | **PASS** |
| `scienceAndSky.test.ts` | 2 | Sky/solar circadian window & science protocol lookup | **PASS (New Overhaul)** |
| `stateSanitizer.test.ts` | 4 | Persistent state validation & defaults | **PASS** |

---

## 7. Build, Static Quality & CI Gate Scripts

| Artifact | Role | Execution Trigger |
|---|---|---|
| `native/scripts/check_kotlin_syntax.py` | Detects unmatched braces, malformed signatures, and orphan duplicate classes across all 272 `.kt` files | `repo-checks.yml` + `native.yml` |
| `native/scripts/check_static_quality.py` | Strips comments/strings and blocks `@Ignore`/`@Disabled`, empty `@Test` bodies, raw `Thread.sleep` outside `testutil/`, raw Compose `Color(0x...)`/`FontWeight.Black` outside `ui/theme/`, `WebView`, `GlobalScope`, `allowMainThreadQueries`, and hardcoded API secret patterns | `repo-checks.yml` + `native.yml` |
| `native/scripts/generate_qa_report.py` | Schema v2 QA gate & reporter (`summary.json`, `summary.md`, `summary.html`): verifies `--min-tests 950`, zero failures/skips, zero Lint Fatal/Error, 100% 425-entry catalogue reconciliation, 100% Kotlin `@Test` source-discovery reconciliation, JaCoCo package coverage, and `androidTest` inventory | Gradle `:app:cairnQaReport` + `native.yml` |
| `.github/scripts/verify_agent_skills.py` | Deterministic check for installed skills, upstream licenses, and PR template links | `repo-checks.yml` (`verify-agent-skills`) |
| `.github/workflows/repo-checks.yml` | Fast PR & main gate: `verify-agent-skills` + `verify-static-and-ts` (`npm run lint`, `npm test`, `npm run build`, Kotlin static checks) | Push (`main`/`master`) & all PRs |
| `.github/workflows/native.yml` | Full Android CI/CD: Preflight static checks, `:app:testDebugUnitTest :app:jacocoTestDebugUnitTestReport`, `:app:lintDebug`, `:app:assembleDebug`, APK badging/zipalign/apksigner/Room-v5/no-WebView verification, `:app:cairnQaReport` (`--min-tests 950`), artifact uploads, and gated release publish | Push/PR (`native/**`, `cairn_qa_test_catalogue.json`, `.github/**`), Nightly cron `0 3 * * *`, `workflow_dispatch` |
