# Engineering Lessons & Root-Cause Knowledge Base

> **Mandatory Pre-Task Reading:** Per [AGENTS.md](../../AGENTS.md), every agent and engineer MUST inspect this document alongside [docs/quality/BUG_REGISTER.md](../quality/BUG_REGISTER.md) and [docs/quality/TEST_GAPS.md](../quality/TEST_GAPS.md) **before** modifying code for any substantial change or bug fix.

This knowledge base captures real defects, test traps, and CI failures across **Cairn** (`io.github.mobinis.cairn`) and its web companion. Rather than merely logging symptoms, each entry records the underlying mechanism, why prior safeguards missed it, and the permanent engineering rule that prevents the same class of mistake elsewhere.

---

## Lesson Template (Mandatory for New Meaningful Defects)

When a new meaningful defect is discovered and fixed, append an entry containing:
1. **Bug Identifier & Date**
2. **Root Cause & Technical Explanation** (including the underlying mechanism)
3. **Why Previous Safeguards Failed to Catch It**
4. **Incorrect Assumption or Implementation Pattern**
5. **Impact, Consequences & Scope**
6. **Actual Correction & Regression Test Added** (plus alternatives considered)
7. **Verification Status** (`VERIFIED` vs `PARTIALLY VERIFIED` with exact runnable vs blocked checks)
8. **Affected Components & Related Risks**
9. **Reusable Prevention Rule** (and links to related incidents)

---

## Recorded Engineering Lessons

### EL-001 — Shared Mutable Catalog Fallbacks & Stale Selected Model IDs Across Providers
- **Bug Identifiers & Date:** `B-001`, `B-006`, `CI #123+ / Hardening Cycle` (2026-12)
- **Root Cause & Technical Explanation:** `AiHubV3Screen.kt` rendered `OpenRouterOAuthHelper.OPENROUTER_RECOMMENDED_MODELS` as curated chips across multiple AI Hub sections, while `selectDirectAiProvider` changed the active provider without re-validating or replacing `customServerModel` when switching away from OpenRouter. Consequently, OpenRouter model slugs (e.g., `:free` identifiers) stayed selected in non-OpenRouter providers (Google Gemini, Anthropic, Groq, Ollama), and OpenRouter-only model names dominated UI chip rows.
- **Why Previous Safeguards Failed to Catch It:** No automated UI or unit test switched providers sequentially in the BYOK Vault card and asserted that each provider displayed only its own scoped catalog while rejecting foreign provider model IDs at both UI selection and agent dispatch (`SanctuaryViewModelAgentHarness.kt`).
- **Incorrect Assumption or Implementation Pattern:** Assuming a single static convenience list from one OAuth provider helper (`OpenRouterOAuthHelper`) is safe to reuse as a shared UI catalog, and assuming a `customServerModel` string remains valid when `DirectAiProviderKind` changes.
- **Impact, Consequences & Scope:** Users selecting Google Gemini, Anthropic, Groq, or custom OpenAI-compatible servers saw OpenRouter model names and risked failed requests or unintended routing when dispatching AI workflows.
- **Actual Correction & Regression Test Added:**
  - Introduced `ProviderModelCatalog.kt` strictly scoping model specs by `DirectAiProviderKind` and `BYOK_PRESETS` host.
  - Updated `selectDirectAiProvider` and `SanctuaryViewModelAgentHarness.kt` to sanitize `customServerModel` on switch and immediately before `CairnAgentHarnessEngine.runAgentLoop(...)`.
  - Added `ProviderModelCatalogAndSafetyTest.kt` (unit), `CairnAiProvidersAndAdversarialInstrumentationTest.kt`, and scoped Card 4 assertions in `CairnWholeAppChaosReceiversAndAccessibilityInstrumentationTest.kt`.
- **Verification Status:** **PARTIALLY VERIFIED** (static Kotlin syntax + quality policy + test inventory checks PASS locally; Gradle unit tests & Android emulator instrumentation tests awaiting JDK 17 / Android SDK / KVM CI).
- **Affected Components & Related Risks:** `AiHubV3Screen.kt`, `ProviderModelCatalog.kt`, `SanctuaryViewModelAgentHarness.kt`, `ReflectScreen.kt`, `CloudAiHubDialogContent.kt`.
- **Reusable Prevention Rule:** Whenever a domain enum or provider selector switches context, store/catalog lookup MUST be keyed cleanly by that selector and **always sanitize dependent child fields both on state transition and at execution boundary**. Never share one provider's helper constants as global defaults.
- **Related Incidents:** `B-005`, `B-010`, `B-014`, `B-017`, `QA-UI-01`.

---

### EL-002 — Unguarded `.first()` Calls & Property Drift on Dynamic Catalogs
- **Bug Identifiers & Date:** `B-005`, `B-010`, `B-014`, `B-017` (2026-12)
- **Root Cause & Technical Explanation:**
  1. `ReflectScreen.kt` (`B-005`, `B-017`) and `CloudAiHubDialogContent.kt` (`B-010`) called Kotlin's throwing `.first()` directly on `catalog.providers` and `activeProvider.models`, risking `NoSuchElementException` when search filtering, offline presets, or provider selection yielded an empty list.
  2. `ProviderModelCatalog.kt:107` (`B-014`) referenced `spec.notes` instead of `CloudModelSpec.costHint`, breaking `:app:compileDebugKotlin` across all CI jobs because no local Kotlin compiler ran before pushing.
- **Why Previous Safeguards Failed to Catch It:** First-pass fixes audited only one `ReflectScreen.kt` call site rather than all `catalog.providers.first` / `.models.first` sites in the same file (`B-017` at line `1831` remained until a full grep sweep). Separately, static regex checks did not resolve cross-file Kotlin data-class property names (`spec.notes` vs `costHint`).
- **Incorrect Assumption or Implementation Pattern:** Assuming catalog providers/models lists are always non-empty, fixing only the first reported line instead of auditing the whole family of call sites, and assuming edits to Kotlin data-model consumers compile without a cross-file typecheck.
- **Impact, Consequences & Scope:** Any empty filtered provider list or offline configuration crashes Reflect or Cloud AI dialogs with `NoSuchElementException`; a single unresolved property blocks 100% of unit and emulator tests (`0` tests executed).
- **Actual Correction & Regression Test Added:**
  - Replaced `.first()` with `.firstOrNull()` and explicit empty-state handling in `ReflectScreen.kt` (both catalog selection and provider-sync `onSuccess` at line `1831`) and `CloudAiHubDialogContent.kt`.
  - Fixed `spec.costHint` in `ProviderModelCatalog.kt:107`.
- **Verification Status:** **PARTIALLY VERIFIED** (`check_kotlin_syntax.py` & `check_static_quality.py` PASS locally; `:app:compileDebugKotlin` & Gradle unit tests awaiting JDK 17 CI).
- **Affected Components & Related Risks:** All UI dialogs consuming dynamic `providers` / `models` lists (`ReflectScreen.kt`, `CloudAiHubDialogContent.kt`, `AiHubV3Screen.kt`).
- **Reusable Prevention Rule:** Treat `.first()`, `.last()`, `!!`, and unindexed `[0]` on dynamic/filtered collections as crash defects unless structurally guaranteed non-empty at compile time. Whenever fixing one instance, grep the entire repository for the same pattern (`Scope` step in 11-point investigation) before declaring the class of bug fixed.
- **Related Incidents:** `B-001`, `B-007`, `B-013`.

---

### EL-003 — Unguarded Android Activity Launchers, Bitmap Decoding & Collection Bounds Under Stress
- **Bug Identifiers & Date:** `B-002`, `B-007`, `B-008`, `B-011`, `B-012`, `B-013` (2026-12)
- **Root Cause & Technical Explanation:**
  1. Custom icon picking (`imagePicker.launch(arrayOf("image/*"))`) and 19 other SAF/permission/ZIP `ActivityResultLauncher.launch(...)` calls across `SettingsScreen.kt`, `ThemeAndSafeguardsPanels.kt`, `SelfTestSection.kt`, `RemindersScreen.kt`, `PluginsScreens.kt`, `PluginEditorDialogs.kt`, `PluginVisualEditorScreen.kt`, `MainActivity.kt`, and `AlarmHealthCheckSection.kt` lacked `runCatching` handling for `ActivityNotFoundException` (common on minimal emulators, managed profiles, or devices without a matching handler) and `SecurityException`.
  2. `BackupSafManager.validateAndCopyCustomIcon` caught `Exception` instead of `Throwable`/`OutOfMemoryError` when decoding huge user images, and avatar decoding did not validate `outWidth > 0 && outHeight > 0` before computing `inSampleSize`.
  3. Rapid double-taps or stale Compose recompositions invoked `removeAt(idx)` without checking `idx in list.indices` (`TimeBlockingModals.kt`, `PluginWorkspaceV2Screens.kt`, `FieldbookModals.kt`).
- **Why Previous Safeguards Failed to Catch It:** JVM unit tests stubbed Android `ActivityResultLauncher` and did not exercise Android `DocumentsUI`/custom image-picker edge cases, stripped emulator profiles, OOM `Error` subclasses, or rapid multi-tap Compose frames.
- **Incorrect Assumption or Implementation Pattern:** Assuming Android always has an external Activity matching an implicit chooser (`image/*`, `OPEN_DOCUMENT`, `CREATE_DOCUMENT`), assuming catching `Exception` protects against bitmap `OutOfMemoryError`, and assuming a button lambda index captured during composition is still valid when tapped twice quickly.
- **Impact, Consequences & Scope:** Instant uncaught runtime crashes when picking custom icons (explicitly reported by user), exporting/importing encrypted backups, requesting permissions, or deleting items rapidly.
- **Actual Correction & Regression Test Added:**
  - Wrapped all 20 SAF/image/permission `launch(...)` sites in `runCatching` with user-visible fallback UI (`Toast` / `launchSafeSettings`).
  - Added `OutOfMemoryError` handling in `BackupSafManager.validateAndCopyCustomIcon` and positive dimension guards in `SettingsScreen.kt`.
  - Guarded all mutable `removeAt(idx)` callbacks with bounds + minimum-size checks (`idx in segments.indices && segments.size > 1`, `idx in 1 until list.size`, `idx in 1 until steps.size`).
  - Added coverage in `ProviderModelCatalogAndSafetyTest.kt` and `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt`.
- **Verification Status:** **PARTIALLY VERIFIED** (static Kotlin checks PASS locally; emulator & Robolectric/Gradle execution pending CI).
- **Affected Components & Related Risks:** Every `ManagedActivityResultLauncher.launch`, `BitmapFactory` decode, and indexed list mutation across Jetpack Compose screens.
- **Reusable Prevention Rule:** On Android: (a) every `launcher.launch(...)` targeting external packages or OS dialogs MUST be wrapped in `runCatching` with non-fatal user feedback; (b) large bitmap decodes MUST check `outWidth > 0 && outHeight > 0` with `inJustDecodeBounds = true` first and handle `OutOfMemoryError`; (c) Compose tap callbacks mutating lists by index MUST re-validate bounds inside the click handler at execution time.
- **Related Incidents:** `B-014`, `EL-002`.

---

### EL-004 — Tests & CI Reports Masking Failures (False `CLEAN`, Silent Skip Helpers, Unscoped Logcat, Shell Portability)
- **Bug Identifiers & Date:** `B-003`, `B-004`, `B-009`, `B-015`, `B-016`, `QA-UI-01`, `QA-LOGCAT-01` (2026-12)
- **Root Cause & Technical Explanation:**
  1. **`B-015` (False `CLEAN`):** When Gradle failed before emitting any `TEST-*.xml` (e.g., `B-014`), `generate-bug-report.py` counted 0 JUnit failures and reported `Status: CLEAN`, filing `0` bugs while `instrumentation-smoke` continued running Monkey without a fresh test pass.
  2. **`B-016` (POSIX Shell Trap):** `reactivecircus/android-emulator-runner@v2` executes `script:` under `/usr/bin/sh` (`dash`), not `bash`. Using `GRADLE_RC=${PIPESTATUS[0]}` or bash arrays crashes with `Bad substitution` under `dash`.
  3. **`QA-UI-01` (Weak / Ambiguous Test Selectors & Silent Helpers):** Helpers like `clickTextIfPresent` silently returned without clicking when tabs/buttons didn't match; `dismissOpenOverlayIfAny` missed real close button labels/back actions; `aiHubRapidProviderSwitchingLoopNeverLeaksOpenRouterOrCrashes` asserted `"OpenRouter models"` wasn't visible without distinguishing Card 1's permanent `OpenRouter OAuth (PKCE)` section from Card 4's scoped catalog.
  4. **`QA-LOGCAT-01` (Noisy Unfiltered Logcat):** `CRASH_LINE_RE` flagged unrelated Android OS / GMS background `SecurityException` or `AndroidRuntime` lines in emulator logcat as app bugs rather than tracking `io.github.mobinis.cairn` PIDs and grouping `FATAL EXCEPTION` stack blocks.
  5. **`B-003` / `B-009` (Uncompiled Instrumentation Code):** Test edits introduced Kotlin syntax/constructor errors (`"{"v":25}"`, wrong `AlertItem` named args) without `kotlinc`/static validation.
- **Why Previous Safeguards Failed to Catch It:** Pipeline checks validated workflow YAML syntax or presence of scripts, not POSIX `/bin/sh -n` execution semantics, JUnit artifact presence (`--require-tests`), PID-scoped crash parsing, or strict non-optional UI assertions.
- **Incorrect Assumption or Implementation Pattern:** Treating "0 failure XML records found" as "0 bugs", assuming GitHub Action inline scripts run `bash`, allowing optional/if-present helpers in core navigation assertions, and regex-matching raw system logcat without package/PID attribution.
- **Impact, Consequences & Scope:** Broken builds reported `CLEAN`, real UI regressions could silently pass via `clickTextIfPresent`, and noisy OS logcat entries risked burying real `io.github.mobinis.cairn` crashes and flooding GitHub Issues.
- **Actual Correction & Regression Test Added:**
  - `generate-bug-report.py`: Added `--require-tests`, Gradle compiler/build error extraction, PID-tracked `parse_logcat_crashes()` grouping `FATAL EXCEPTION` stack blocks + Cairn ANRs while ignoring unrelated OS chatter.
  - `cairn-qa-emulator.yml`: Converted emulator scripts to POSIX-safe `.rc` exit-code capture (verified via `/bin/sh -n`), gated Monkey on `GRADLE_RC == 0`, and enabled matrix GitHub Issue sync.
  - `CairnUiTestDriver.kt` & instrumentation tests: Added strict `requireClickTab`, `requireClickText`, `requireClickContentDesc`, comprehensive modal dismissal with `KEYCODE_BACK` fallback, scoped BYOK Card 4 assertions, and `Square24HourDayGrid` open/occupied slot coverage.
  - `scripts/quality/validate-test-inventory.py`: Added unescaped-JSON syntax trap detection, `@Ignore`/`@Disabled`/`Thread.sleep(` bans, `--min-android-tests 80`, and exact `@Test` parity with `summarize_android_tests.py` (`84 == 84`).
- **Verification Status:** **`B-015`, `B-016`, `QA-LOGCAT-01`: VERIFIED** (`bash scripts/quality/run-qa.sh` 8/8 runnable checks PASS, `/bin/sh -n` on both emulator blocks PASS, synthetic logcat OS-noise vs Cairn-crash tests PASS). **`QA-UI-01` instrumentation selectors: PARTIALLY VERIFIED** (static quality & test discovery PASS; awaiting live Android API 35 emulator run).
- **Affected Components & Related Risks:** `.github/workflows/cairn-qa-emulator.yml`, `scripts/quality/*`, `native/app/src/androidTest/**`.
- **Reusable Prevention Rule:** CI reporters MUST fail loudly when expected test outputs are missing (`--require-tests`), shell blocks run in third-party runners MUST be verified against `/bin/sh -n`, UI tests MUST assert navigation transitions with strict `require*` helpers (never silent `ifPresent` skips on primary paths), and log parsers MUST attribute crashes by package/PID and group stack traces rather than matching raw system strings.
- **Related Incidents:** `CI-001`, `RM-001`.

---

### EL-005 — CI Runner Toolchain Drift, Memory Exhaustion & Missing Room Migration Paths
- **Bug Identifiers & Date:** `CI-001` (`setup-android@v3`), `CI-002` (Daemon OOM), `CI-003` (`npm ci` vs `bun.lock`), `RM-001` (`MIGRATION_4_5`), `CI #64` (`SanctuaryViewModel` import) — Historical CI Post-Mortems (consolidated in [`TEST_ARCHITECTURE.md`](../quality/TEST_ARCHITECTURE.md))
- **Root Cause & Technical Explanation:**
  - Third-party `android-actions/setup-android@v3` broke on upstream Google `sdkmanager` package aliases (`tools` deprecation).
  - Tight container JVM heap limits (`-Xmx768m` / `-Xmx512m`) caused Kotlin 2.0.21 FIR compiler `GC overhead limit exceeded` on 6,000+ line Kotlin files (`SanctuaryViewModel.kt`) and Robolectric OOM on the 512 MB default test worker.
  - Workflows had `continue-on-error: true` on unit tests/lint, silently masking failures, while `RoomMigrationContractTest` omitted `MIGRATION_4_5` after bumping `AppDatabase` to `version = 5`.
- **Why Previous Safeguards Failed to Catch It:** External action wrappers hid SDK layout assumptions; `continue-on-error: true` suppressed failures instead of surfacing root causes; lockfile drift (`package-lock` vs `bun.lock`) wasn't blocked in CI.
- **Incorrect Assumption or Implementation Pattern:** Relying on unpinned third-party SDK setup actions, keeping `continue-on-error: true` in CI to stay green, tuning CI Gradle heaps too low for Kotlin 2.x + Robolectric, and adding schema migrations without updating all sequential migration contract test lists.
- **Impact, Consequences & Scope:** Broken CI builds, silent unit/lint failure masking, and untested Room schema `v4 -> v5` migrations risking user data loss on upgrades.
- **Actual Correction & Regression Test Added:**
  - Replaced `setup-android@v3` with deterministic Google `commandlinetools-linux-11076708_latest.zip`.
  - Tuned 7 GB runner memory (`-Xmx2560m` Gradle, `-Xmx2048m` Kotlin daemon, `--max-workers=1`, Robolectric `maxHeapSize = "1536m"`).
  - Removed all `continue-on-error: true` flags in `.github/workflows/native.yml`.
  - Registered `MIGRATION_4_5` in `RoomMigrationContractTest.kt` and verified `companion_stores` and `ecosystem_feed`.
- **Verification Status:** **VERIFIED** in GitHub Actions `Native Android APK` Run `#122` and `Repository Checks` Run `#40` (baseline `8c49dd04b6c5`, prior to Phase 3 + QA harness expansions).
- **Affected Components & Related Risks:** `.github/workflows/native.yml`, `.github/workflows/cairn-qa-emulator.yml`, `native/gradle.properties`, `native/app/build.gradle.kts`, `RoomMigrationContractTest.kt`.
- **Reusable Prevention Rule:** Never silence CI failures with `continue-on-error` or bypass flags; keep Room schema contract tests synchronized with every migration version without altering protected schema `5.json`; provision Android SDK deterministically from official Google archives.

---

### EL-006 — Security Validation Parity Gaps, Unchecked URIs & Cross-Date State Corruption
- **Bug Identifiers & Date:** `N-004`, `N-005`, `N-006`, `N-007` (Phase 3 Audit — [FULL_REPOSITORY_AUDIT_REPORT.md](FULL_REPOSITORY_AUDIT_REPORT.md))
- **Root Cause & Technical Explanation:**
  - `OpenRouterOAuthHelper.parseCallbackCode()` accepted duplicate `code`/`state` parameters, explicit ports, `userInfo`, malformed percent-encoding, and case/encoded parameter variants (`%63ode`, `CODE`).
  - `CloudAiHubEngine.kt` SSRF host validation lagged behind web `agentHarnessEngine.ts` on trailing-dot hosts, zoned IPv6 (`%`), bare single-label remote hosts, internal domains (`.home.arpa`, `metadata`), and special-use IPv4/IPv6 transition prefixes (NAT64, Teredo, 6to4, TEST-NET).
  - `DeviceSelfTestRunner.kt` used lossy `directBootStore.loadSnapshot()` calls that could misclassify corrupt snapshots as empty/cleaned up.
  - `TimeBlockLifecycleEngine.combineAdjacentBlocks()` did not enforce `first.date == second.date`, risking cross-day block deletion.
- **Why Previous Safeguards Failed to Catch It:** Original tests tested happy-path URIs and same-day blocks without adversarial parameter-pollution inputs, IPv6 transition ranges, corrupt Direct Boot payloads, or cross-date boundary inputs.
- **Incorrect Assumption or Implementation Pattern:** Implementing security/validation checks once in web TypeScript and loosely re-typing them in Kotlin without cross-platform test parity, and calling convenience loaders that collapse `Corrupt` and `Empty` into `null`.
- **Impact, Consequences & Scope:** OAuth callback confusion, SSRF bypass vectors on self-hosted AI URLs, silent Direct Boot self-test false positives, and unexpected loss of adjacent day time blocks.
- **Actual Correction & Regression Test Added:**
  - Hardened `OpenRouterOAuthHelper.parseCallbackCode` (`11` adversarial tests in `OpenSourceHarnessAndOAuthTest.kt`).
  - Closed native SSRF parity gaps in `CloudAiHubEngine.kt` (`17` regression assertions in `CloudAiHubEngineTest.kt`).
  - Migrated `DeviceSelfTestRunner.kt` probes to typed `DirectBootLoadResult` + added date equality guard in `TimeBlockLifecycleEngine.combineAdjacentBlocks()` (`Phase3AuditRegressionTest.kt`).
- **Verification Status:** **PARTIALLY VERIFIED** (static Kotlin syntax & quality policy PASS locally; `OpenSourceHarnessAndOAuthTest`, `CloudAiHubEngineTest`, and `Phase3AuditRegressionTest` awaiting JDK 17 Gradle execution in CI).
- **Affected Components & Related Risks:** `OpenRouterOAuthHelper.kt`, `CloudAiHubEngine.kt`, `DeviceSelfTestRunner.kt`, `TimeBlockLifecycleEngine.kt`.
- **Reusable Prevention Rule:** Security parsers (OAuth callbacks, SSRF URL filters, storage loaders) MUST use explicit typed error states rather than lossy nulls, reject ambiguous/duplicate query keys and special-use IP ranges consistently across Android & Web engines, and enforce date/tenant invariants at the domain engine boundary.

---

### EL-007 — Web Overlay Focus Trapping (`Escape` Dismissal) & Async Route Flash
- **Bug Identifiers & Date:** `W-001`, `W-002`, `W-003` (2026-12)
- **Root Cause & Technical Explanation:** Verified via live Playwright browser inspection: pressing `Escape` did not dismiss the Tools & Settings menu (`moreOpen` in `src/App.tsx`) or Almanac Block Editor / Planner Preferences dialogs (`src/components/almanac/AlmanacPrimitives.tsx`), leaving overlays intercepting subsequent clicks; `<Suspense fallback={null}>` in `src/App.tsx` briefly cleared `<main>` when navigating to lazy-loaded routes.
- **Why Previous Safeguards Failed to Catch It:** Engine unit tests (`npm test`) only tested pure TypeScript domain logic and did not drive rendered DOM overlay interactions in a browser.
- **Incorrect Assumption or Implementation Pattern:** Building custom modal/popover overlays with only click buttons and assuming `Suspense fallback={null}` is imperceptible.
- **Impact, Consequences & Scope:** Keyboard users could become trapped behind open menus/dialogs, and screen readers/visual users saw blank flashes during route chunk loading.
- **Actual Correction & Regression Test Added:** Added `Escape` dismissal for `moreOpen`, `useDialogEscape(true, onClose)` + backdrop dismissal in `AlmanacPrimitives.tsx`, and an accessible `Loading workspace...` fallback in `src/App.tsx`.
- **Verification Status:** **VERIFIED** (`npm run lint`, `npm test` `52/52`, `npm run build`, and live Playwright verification executed; needs re-check only if web UI is subsequently modified).
- **Affected Components & Related Risks:** `src/App.tsx`, `src/components/almanac/AlmanacPrimitives.tsx`.
- **Reusable Prevention Rule:** Every custom menu, drawer, or dialog overlay MUST support `Escape` key dismissal and predictable backdrop closure, and `<Suspense>` boundaries wrapping primary views MUST render an accessible non-empty fallback.

---

### EL-008 — Form Submission Isolation, Cascade Zero-Guard, Monotonic IDs, Model Fallback & Robolectric UI Coverage
- **Bug Identifiers & Date:** `W-BUG-04` .. `W-BUG-11`, `N-BUG-08` .. `N-BUG-09`, `QA-NATIVE-01` (2026-12)
- **Root Cause & Technical Explanation:**
  1. **`W-BUG-04` (CBT Reframe Empty Input Isolation):** `ReflectView.submit()` in `InsightsReflectSettings.tsx` fell back to `text.trim()` (hidden Daily Note draft) when `thoughtAuto` was empty, or silently no-oped when only `thoughtBalanced` was filled, lacking inline validation error feedback.
  2. **`W-BUG-05` (Multi-Modal Escape Leakage):** Global `keydown` handler in `App.tsx` dismissed only `moreOpen` and `paletteOpen`. If a user pressed `Escape` while an async route or modal (`breathOpen`, `rewardOpen`, `toolkitOpen`, `assistantOpen`, etc.) was still resolving, the modal popped open immediately upon resolution.
  3. **`W-BUG-06` (Reward Store Screen-Reader Label):** Coin badge button in `TodayView.tsx` rendered only its numeric text (`"65"`) without an informative `aria-label` or `title`, violating WCAG 4.1.2 name-role-value accessibility.
  4. **`W-BUG-07` (SM-2 Flashcard Revealed State Leak):** `GrowthView.tsx` did not purge `item.id` from `revealedIds` upon grading (`Again`/`Good`/`Easy`), causing re-queued cards to render in an already-revealed state during the same session.
  5. **`W-BUG-08` (Feynman Studio XP UI Copy Drift):** `FeynmanStudio.tsx` displayed `(+25 XP)` on its primary CTA button while `AppStore.tsx` awarded `20 XP`, producing visual dissonance.
  6. **`W-BUG-09` (Roadmap Goal Domain Selector Absence):** `GrowthView.tsx` roadmap creation form lacked a domain selector, passing unvalidated or orphaned domain IDs into `addRoadmapGoal`.
  7. **`W-BUG-10` (Silent Form Submission Failures & Non-Validated Time Boundaries):** Habit stacks, roadmap goals, exploration ideas, and reminders failed silently on empty submits without inline error alerts; `splitBlockPure` wrapped past midnight into the next day without clamping; `addReminder` accepted malformed non-`HH:mm` strings.
  8. **`W-BUG-11` (Zero-Set / Zero-Rep Workout XP Exploit):** `WorkoutPlayerModal.tsx` allowed clicking `Complete Workout (0 sets)` and `applyWorkoutCompletedCascade` credited full 25 XP, 5 coins, and weekly quest progress without logging any completed workout sets.
  9. **`N-BUG-08` (Non-Monotonic Entity ID Generation & TOCTOU State Reads):** `SanctuaryViewModelGrowth.kt`, `SanctuaryViewModelFieldbook.kt`, and `SanctuaryViewModelLifeAtlas.kt` used raw `System.currentTimeMillis()` / `nowMs` string interpolation for entity IDs (`"atlas_custom_$nowMs"`, Fieldbook notes, growth entities), risking primary key collision on batch actions; Fieldbook also read `appState.value` outside `updateState { ... }`.
  10. **`N-BUG-09` (Blank Model ID Fallback Leakage in Direct AI Client):** `DirectAiTransportClient.kt` computed `safeModelId = modelId.trim().ifBlank { providerKind.defaultModelId }` but forwarded raw, un-trimmed `modelId` across Gemini, OpenRouter, OpenAI, Anthropic, and Gateway dispatch builders, risking empty strings or provider mismatch.
  11. **`QA-NATIVE-01` (Compose Interactive Robolectric Test Gaps on Hubs):** `LifeAtlasSection`, `BecomingStudioSection`, `FieldbookSection`, and `Courses` lacked automated interactive Robolectric tests exercising user button taps, form validations, and Compose semantic state updates.
- **Why Previous Safeguards Failed to Catch It:**
  - Web unit tests tested pure calculation engines but did not test form submission validation logic or rendered DOM interactions (`actionValidationEngine.ts` was not yet created).
  - Native tests tested happy-path CRUD and provider loops but did not test rapid single-millisecond ID generation loops or blank/whitespace model dispatch branches.
  - Previous QA passes focused on static Kotlin file regexes rather than interactive Robolectric UI test rules (`composeTestRule`).
- **Incorrect Assumption or Implementation Pattern:**
  - Assuming UI forms will never be submitted blank by users without explicit validation guards.
  - Assuming `System.currentTimeMillis()` is unique across rapid consecutive calls on modern multi-core devices.
  - Computing a sanitized variable (`safeModelId`) but inadvertently passing the raw parameter name into downstream function calls.
  - Assuming workout completion cascades don't need to assert `completedSets > 0`.
- **Impact, Consequences & Scope:**
  - Web users encountered confusing silent failures, inaccurate accessibility tree names, ghost XP farming from empty workouts, and mislabeled journal reframes.
  - Native users risked database primary key collisions and AI request failures due to blank model IDs.
- **Actual Correction & Regression Test Added:**
  - Created `src/engines/actionValidationEngine.ts` implementing `buildJournalSubmission`, `normalizeReminderTime`, `splitTimeBlockPure`, and `countCompletedWorkoutSets`.
  - Wired explicit `role="alert"` visual error feedback across `InsightsReflectSettings.tsx` and `GrowthView.tsx`.
  - Added `aria-label` to TodayView coin badge, reset `revealedIds` on SM-2 grading, aligned Feynman Studio CTA copy to `(+20 XP)`.
  - Guarded `WorkoutPlayerModal.tsx` and `applyWorkoutCompletedCascade` to reject workouts with 0 completed sets.
  - Replaced raw `$nowMs` with monotonic `DateTimeUtils.nextUniqueId(...)` across `SanctuaryViewModelLifeAtlas.kt`, `SanctuaryViewModelFieldbook.kt`, and `SanctuaryViewModelGrowth.kt`.
  - Fixed `DirectAiTransportClient.kt` to forward `safeModelId` uniformly across all provider dispatch builders.
  - Added unit regression tests: `src/engines/__tests__/actionValidationEngine.test.ts` (14 cases), `ecosystemCascade.test.ts` (workout 0-set regression test).
  - Added native tests: `DirectAiAndViewModelHardeningTest.kt` (model fallback & monotonic ID uniqueness) and `ComposeHubsAndFormsRobolectricTest.kt` (interactive Robolectric Compose UI test).
- **Verification Status:**
  - **`W-BUG-04` .. `W-BUG-11`: VERIFIED** (`npm test` 57/57 PASS, `npm run lint` 0 errors, `npm run build` PASS, and live Playwright verification confirming modal escape, aria-labels, CBT validation, habit stack alerts, and theme toggling).
  - **`N-BUG-08`, `N-BUG-09`, `QA-NATIVE-01`: PARTIALLY VERIFIED** (all 294 Kotlin files pass static syntax checker, 0 static quality violations, test inventory verified with 1027 unit + 84 androidTest tests; awaiting JDK 17 / Android SDK CI for full Gradle execution).
- **Affected Components & Related Risks:**
  - Web: `src/types.ts`, `src/engines/actionValidationEngine.ts`, `src/views/InsightsReflectSettings.tsx`, `src/App.tsx`, `src/views/TodayView.tsx`, `src/views/GrowthView.tsx`, `src/components/FeynmanStudio.tsx`, `src/components/WorkoutPlayerModal.tsx`, `src/engines/ecosystemCascadeEngine.ts`, `src/store/AppStore.tsx`.
  - Native: `native/.../DirectAiTransportClient.kt`, `SanctuaryViewModelLifeAtlas.kt`, `SanctuaryViewModelFieldbook.kt`, `SanctuaryViewModelGrowth.kt`, `ComposeHubsAndFormsRobolectricTest.kt`, `DirectAiAndViewModelHardeningTest.kt`.
- **Reusable Prevention Rule:**
  - All form submissions MUST validate inputs through pure action-validation helpers and provide visible, accessible inline error feedback (`role="alert"`).
  - Rewards and progression cascades MUST enforce non-zero completion preconditions before awarding XP, coins, or quest advancement.
  - Entity IDs MUST be generated using monotonic generators (`DateTimeUtils.nextUniqueId`), never raw timestamp strings.
  - Sanitized/normalized parameters MUST be checked at function boundaries to ensure raw unsanitized identifiers cannot leak into downstream API calls.
- **Related Incidents:** `B-001`, `B-002`, `B-007`, `EL-001`, `EL-003`, `EL-007`.

---

### EL-009 — Destructive Index/Tail Undo, Silent Unsupported Tool Execution & Incomplete Timestamp-ID Sweep
- **Bug Identifiers & Date:** `W-BUG-12`, `W-BUG-13`, `N-BUG-10` (2026-12)
- **Root Cause & Technical Explanation:**
  1. **`W-BUG-12` (Web AI Hub Undo Deleting Unrelated Block + Silent False Execution of Unknown Tools):** In `src/views/AiHubView.tsx`, `handleApproveProposal` stored `undoTargetId` as `${prevIds.length}` (an array length!) instead of the newly created block's ID because `AppStore.createTimeBlock` returned `void`. The Executed History `Undo` button then ignored `undoTargetId` altogether and deleted `state.timeBlocks[state.timeBlocks.length - 1]`, destroying an unrelated user block whenever another block was added or the AI block was removed. In addition, unknown tool names staged via the Zero-API Round-Trip parser fell through the `if/else` chain and were silently removed from `proposals` and appended to `executedActions` as if executed. Clicking an OpenRouter recommended model chip also updated `selectedModel` without setting `selectedByokId: 'openrouter'`.
  2. **`W-BUG-13` (Remaining Web Raw `Date.now()` Entity IDs):** `RealLifeToolkit.tsx` (`mx-${Date.now()}`) and `AiHubView.tsx` (`sys_`, `usr_`, `clr_`, `exec_`, `rt_`) generated entity IDs directly from millisecond timestamps, risking React key and deletion collisions under rapid consecutive actions.
  3. **`N-BUG-10` (Incomplete `N-BUG-08` Scope — 56 Remaining Raw Timestamp IDs Across 13 Native Files):** Earlier `N-BUG-08` remediated only 3 ViewModels (`SanctuaryViewModelFieldbook.kt`, `SanctuaryViewModelLifeAtlas.kt`, `SanctuaryViewModelGrowth.kt`). An exhaustive grep across `native/app/src/main/java` uncovered **56** more raw timestamp entity IDs across 13 files (`CloudAiHubEngine.kt`, `CrossHubSynergyEngine.kt`, `EncryptedBackupAndCopilotEngine.kt`, `GamificationAndRewardEngine.kt`, `SanctuaryViewModel.kt`, `FieldbookModals.kt`, `GrowthScreen.kt`, `LifeSystemsSection.kt`, `MindMapSection.kt`, `PluginWorkspaceV2Screens.kt`, `ProgressionLabOverhaul.kt`, `RemindersScreen.kt`, `TodayScreen.kt`), including `blk_${System.currentTimeMillis() % 100000L}` (wraps every 100 seconds!) and `${size}` suffixes that collide after delete-then-re-add.
- **Why Previous Safeguards Failed to Catch It:**
  - `check_static_quality.py` lacked a rule banning raw `id = "...$now..."` / `System.currentTimeMillis()` entity IDs, allowing `N-BUG-08` to appear fixed while 56 siblings remained.
  - Web tests did not exercise AI Hub proposal approval, unsupported tool rejection, or multi-block Undo ordering in `actionValidationEngine.test.ts` or Playwright.
- **Incorrect Assumption or Implementation Pattern:**
  - Treating array position / array length (`timeBlocks.length - 1`) as a stable Undo target in a mutable list.
  - Treating fallthrough `else` branches on tool dispatch as "successfully executed".
  - Patching only the first few files where a defect pattern is spotted instead of grepping the entire repository and locking it down with a static check.
- **Impact, Consequences & Scope:**
  - Web users could lose unrelated scheduled time blocks when undoing an AI action, or be misled into believing an unsupported tool ran.
  - Rapid double-taps or batch operations in both Web and Native could produce colliding entity IDs (corrupting keys, updates, or deletes).
- **Actual Correction & Regression Test Added:**
  - Added pure helpers `nextMonotonicId`, `canExecuteWebAgentTool`, and `resolveAiUndoBlockTarget` in `src/engines/actionValidationEngine.ts`.
  - Updated `AppStore.createTimeBlock` to return `string | null` (the created `task.id`).
  - Updated `src/views/AiHubView.tsx` to refuse unsupported tools honestly (leaving them queued with a toast), record the exact created block ID for Undo, delete strictly by exact ID (never falling back to the tail element), sync `selectedByokId: 'openrouter'` on OpenRouter model chips, and use `nextMonotonicId`.
  - Updated `src/components/RealLifeToolkit.tsx` to use `nextMonotonicId('mx')`.
  - Replaced all 56 remaining raw timestamp entity IDs across 13 Native Kotlin files with `DateTimeUtils.nextUniqueId(...)`.
  - Added **3 Web unit tests** in `src/engines/__tests__/actionValidationEngine.test.ts` (`60/60` total), **1 Native unit test** (`nBug10DomainEnginesGenerateUniqueIdsAtIdenticalTimestamp`) in `DirectAiAndViewModelHardeningTest.kt`, and **rule #6 (`RAW_TIMESTAMP_ID_RE`)** in `native/scripts/check_static_quality.py` (enforced on every CI/Tier-1 run).
- **Verification Status:**
  - **`W-BUG-12`, `W-BUG-13`: VERIFIED** (`npm test` `60/60` PASS, `bash scripts/quality/run-qa.sh --tier 1` PASS, `compile_applet` PASS, live Playwright end-to-end test confirming `unknown_future_tool` stayed queued with toast, Undo on `"PW AI First Block"` removed it while preserving `"PW AI Second Block"`, `0` console errors/warnings).
  - **`N-BUG-10`: PARTIALLY VERIFIED** (all 56 replacements verified via grep -> `0` remaining, rule #6 in `check_static_quality.py` PASS, `check_kotlin_syntax.py` PASS, `validate-test-inventory.py` `1028` unit `@Test` / `84` androidTest `@Test` PASS; Gradle JDK 17 compilation/unit test execution remains blocked in this container).
- **Affected Components & Related Risks:**
  - Web: `src/engines/actionValidationEngine.ts`, `src/store/AppStore.tsx`, `src/views/AiHubView.tsx`, `src/components/RealLifeToolkit.tsx`, `src/engines/__tests__/actionValidationEngine.test.ts`.
  - Native: 13 files listed above, `native/app/src/test/java/com/selfcarehero/nativeapp/DirectAiAndViewModelHardeningTest.kt`, `native/scripts/check_static_quality.py`.
- **Reusable Prevention Rule:**
  - Every Undo action MUST capture and match an immutable entity ID (`undoTargetId`) — never list length or tail index — and gracefully treat missing targets as stale no-ops.
  - Every tool/action dispatcher MUST explicitly reject unsupported commands instead of logging them as executed.
  - Whenever fixing a codebase-wide anti-pattern (like raw timestamp IDs), run a repo-wide grep AND add a permanent static policy rule in `check_static_quality.py` so regressions fail deterministically.
- **Related Incidents:** `N-BUG-08`, `EL-008`.

---

### EL-010 — Two Kotlin Compile Errors Caught by CI Run #10 (`c087a38`): Non-Exhaustive `String?` `when` & Out-of-Scope `viewModel`
- **Bug Identifiers & Date:** `N-BUG-11`, `N-BUG-12` (2026-12-21)
- **Root Cause & Technical Explanation:**
  1. **`N-BUG-11` (`ProviderModelCatalog.kt:128:55`):** In `modelsFor(...)`, `when (resolveOpenAiPresetId(baseUrl))` returned a value over `String?` and ended with `"openai", "openrouter", null -> fromCatalog("openai")` instead of `else -> fromCatalog("openai")`. Kotlin requires an `else` branch for `when` expressions over open types like `String?`.
  2. **`N-BUG-12` (`RemindersScreen.kt:1271:42`):** When `B-008` wrapped `audioLauncher.launch(...)` inside `private fun MultiDayAlarmDialog(...)`, it added `.onFailure { viewModel.showToast(...) }` without checking that `MultiDayAlarmDialog` receives callbacks (`isMediaReadable`, `onPreviewSound`, `onStopPreview`, `onDismiss`, `onPickRingtone`, `onSave`) rather than a `viewModel` parameter.
  3. **Cascading CI Impact:** Because `:app:compileDebugKotlin` failed, all 4 jobs in `Cairn Android Emulator QA Lab #10` (`Static QA, Web & JVM Verification`, `API 35`, `API 34`, `API 26`) aborted with `BUILD_OR_INFRA_FAILED` / `ZERO_TESTS_EXECUTED`.
- **Why Previous Safeguards Failed to Catch It:**
  - Static Python syntax/policy checkers (`check_kotlin_syntax.py`, `check_static_quality.py`) cannot perform Kotlin semantic typechecking, exhaustiveness checks, or lexical scope resolution. Only `kotlinc` / Gradle under JDK 17 catches these classes of errors.
- **Incorrect Assumption or Implementation Pattern:**
  - Treating `B-008` toast-wrapping as mechanical copy-paste without checking each enclosing composable's parameter list.
  - Listing known string values + `null` in a value-returning `when (String?)` instead of `else ->`.
- **Actual Correction & Safeguard:**
  - Replaced `"openai", "openrouter", null -> fromCatalog("openai")` with `else -> fromCatalog("openai")` in `ProviderModelCatalog.kt`.
  - Added `onToast: (String) -> Unit = {}` to `MultiDayAlarmDialog`, passed `onToast = { message -> viewModel.showToast(message) }` at its single call site (`RemindersScreen.kt:853`), and replaced line 1271 with `onToast(...)`.
  - Verified repo-wide that `0` other top-level composables/functions in `ui/` reference an undeclared `viewModel.` and all other string-value `when` blocks in `domain/` include `else ->`.
- **Verification Status:** **PARTIALLY VERIFIED** locally (`check_kotlin_syntax.py`, `check_static_quality.py`, `run-qa.sh --tier 1` PASS; full verification requires pushing these fixes to GitHub and re-running `Cairn Android Emulator QA Lab`).
- **Affected Components & Related Risks:** `ProviderModelCatalog.kt`, `RemindersScreen.kt`.
- **Reusable Prevention Rule:**
  - Always use `else ->` for value-returning `when` expressions on non-sealed/non-enum types (`String`, `String?`, `Int`).
  - When adding error feedback inside a composable without JDK 17 compilation available locally, always inspect that function's own parameter list and pass a callback (`onToast`) rather than assuming a parent screen's `viewModel` is in scope.
  - Treat `B-001`..`B-017` and any JDK-blocked fix as `PARTIALLY VERIFIED` until GitHub Actions `:app:compileDebugKotlin` and test jobs actually pass.
- **Related Incidents:** `B-001`, `B-008`, `EL-001`, `EL-003`.

---

### EL-011 — Inner Logic Hardening: `NaN`/`Infinity` `.roundToInt()` Crashes, Div-by-Zero, SM-2 Overflow & Fake-Green `assertTrue(true)` Tests
- **Bug Identifiers & Date:** `N-BUG-13` .. `N-BUG-18`, `QA-NATIVE-02`, `W-BUG-14`, `W-BUG-15` (2026-12-21)
- **Root Cause & Technical Explanation:**
  1. **`N-BUG-13` / `W-BUG-14` (SM-2 `NaN`/Negative/Overflow Corruption):** `Sm2SpacedRepetitionEngine.kt` (`SM2Algorithm.calculate` & `SpacedRepetitionEngine.calculateSM2`) and both duplicated Web `applySm2Review` functions (`src/engines/feynmanAndSm2Engine.ts` & `src/engines/scienceAndSky.ts`) failed to reject `NaN`/`Infinity`, negative `repetitions`, or zero/negative `intervalDays`, and had no upper interval cap. On Kotlin, `Double.NaN <= 0.0` is `false`, so `NaN.roundToInt()` crashed with `IllegalArgumentException`; unbounded intervals eventually overflowed `Int`/`LocalDate`. On Web, `NaN` permanently corrupted `localStorage` (`nextReviewDate: "NaN-NaN-NaN"`).
  2. **`N-BUG-14` (`AnalyticsAndReviewEngine.kt:523-540`):** `computeMultiAxisPillarRadar` divided by raw `days` (`30.0 / days`) while `computeRadialGauges` right above it guarded `days.coerceAtLeast(1)`. Passing `days <= 0` produced `0 * Infinity = NaN` and crashed `.roundToInt()`.
  3. **`N-BUG-15` (`WellnessAndNutritionEngine.kt`):** Unchecked `NaN`/`Infinity` tracker `delta`/`targetValue`/`todayValue` propagated through `.coerceIn(0.0, 1.0)` (`NaN` stays `NaN`) and crashed `.roundToInt()` across lines 192, 195, 219, 226, and 230.
  4. **`N-BUG-16` / `W-BUG-15` (`GrowthScienceEngine.kt`, `src/engines/scienceAndSky.ts`):** Poisoned `NaN`/`Infinity` metric values or a single corrupted `easeFactor` crashed `.roundToInt()` and poisoned cohort averages on both platforms.
  5. **`N-BUG-17` (`CourseAndLearningProgressionEngine.kt:979`, `CrossHubSynergyEngine.kt:612`):** Unsafe `.first { ... }` calls risked `NoSuchElementException` under missing/mutated IDs.
  6. **`N-BUG-18` (`DateTimeUtils.kt:187`):** `formatTimeSlotLabel` did not clamp parsed hour/minute bounds, allowing malformed clock strings like `"1:125 PM"`.
  7. **`QA-NATIVE-02` (`CairnWholeAppChaosReceiversAndAccessibilityInstrumentationTest.kt:107-131`):** Two receiver instrumentation tests wrapped `onReceive(...)` in `runCatching {}` and asserted literal `assertTrue(true)`, masking real crashes as green passes.
  8. **Bug Radar Logcat Fix (`scripts/quality/generate-bug-report.py`):** Self-test caught consecutive `FATAL EXCEPTION` crashes from different PIDs (`AndroidRuntime` tag) merging together and misattributing an unrelated GMS crash to Cairn.
- **Why Previous Safeguards Failed to Catch It:** Happy-path unit tests never fed `NaN`, `Infinity`, `Int.MAX_VALUE`, `days = 0`, or poisoned tracker cohorts into calculation engines; static checks did not detect `assertTrue(true)` paired with `runCatching`.
- **Actual Correction & Regression Tests Added:**
  - Fixed all root causes across `Sm2SpacedRepetitionEngine.kt`, `AnalyticsAndReviewEngine.kt`, `WellnessAndNutritionEngine.kt`, `GrowthScienceEngine.kt`, `CourseAndLearningProgressionEngine.kt`, `CrossHubSynergyEngine.kt`, `DateTimeUtils.kt`, `feynmanAndSm2Engine.ts`, `scienceAndSky.ts`, and `generate-bug-report.py`.
  - Replaced both vacuous `assertTrue(true)` tests in `CairnWholeAppChaosReceiversAndAccessibilityInstrumentationTest.kt` with strict exception-capturing assertions.
  - Added deep property/invariant/corruption hunter suites: `native/app/src/test/java/com/selfcarehero/nativeapp/qa/CairnDeepInvariantAndCorruptionHunterTest.kt` and `src/engines/__tests__/deepInvariantHunter.test.ts` (including 500-step deterministic SM-2 walks and hostile `NaN`/`Infinity`/prototype-pollution/JSON-bomb corpora).
- **Verification Status:**
  - **`W-BUG-14`, `W-BUG-15`, Bug Radar Logcat Fix: VERIFIED** (Web `npm test` `64/64` + `tsc` + `compile_applet` + `generate-bug-report.py --self-test` PASS).
  - **`N-BUG-13` .. `N-BUG-18`, `QA-NATIVE-02`: PARTIALLY VERIFIED** (Kotlin static syntax, static quality, and test inventory PASS; awaiting GitHub Actions JDK 17 / Android Emulator execution).
- **Reusable Prevention Rule:** Never trust `coerceIn` to neutralize `NaN` (`Double.NaN.coerceIn(0.0, 1.0)` returns `NaN`!) — always gate numeric domain inputs with `isFinite()` / `Number.isFinite()` before `.roundToInt()` or division, cap exponential intervals (e.g., SM-2 max `3650` days), and ban `runCatching` + `assertTrue(true)` in tests.
- **Related Incidents:** `B-005`, `B-010`, `B-015`, `EL-002`, `EL-004`, `EL-009`.

---

### EL-012 — Coupled APK Builds, `androidTest` API Drift & Process-Alive False-Green Chaos Checks (CI Run #13)
- **Bug Identifiers & Date:** `N-BUG-19`, `N-BUG-20`, `N-BUG-21`, `N-BUG-22`, `QA-CI-01`, `QA-CHAOS-01` (2026-12-21)
- **Root Cause & Technical Explanation:**
  1. **Run #13 `:app:compileDebugAndroidTestKotlin` API Drift (`N-BUG-19`..`N-BUG-21`):** Three `androidTest` callers drifted from current production APIs: `customRedactions` passed to `buildPreflightContextDiff(...)` instead of `CloudContextSharePolicy(...)`, `nowMs` passed to zero-arg `DeviceProtectedAlarmStore.loadSnapshotResult()`, and `SanctuaryDao.getStateVaultSync()` called instead of `getPrimaryVaultSync()`.
  2. **Coupled Build Graph & Concurrency (`QA-CI-01`):** `.github/workflows/cairn-qa-emulator.yml` compiled `:app:assembleDebug` and `:app:assembleDebugAndroidTest` in a single job, so test compile failures blocked app-only emulator exploration too; `cancel-in-progress: true` cancelled scheduled/manual deep investigations; no final lane-aggregation gate enforced non-green states loudly.
  3. **Process-Alive False Greens & Swallowed Failures (`QA-CHAOS-01`):** `run-aggressive-emulator-chaos.sh` used `pidof` as its sole `"PASS"` check (missing blank screens, wrong destinations, and ANR dialogs), swallowed command failures with `|| true`, passed `--ignore-security-exceptions` to Monkey, left hostile payloads like `<script>` unquoted for Android's remote `/system/bin/sh`, and lacked per-route screenshots or repro metadata. `collect-android-diagnostics.sh` similarly silenced failed `adb` captures with `|| true`.
  4. **Unreachable `plugin://` Route Branch (`N-BUG-22`):** `MainActivity.kt:171` restricts `EXTRA_OPEN_ROUTE` to `^[a-z0-9_]{1,48}$`, making `pendingRoute.startsWith("plugin://")` at line `400` unreachable via that extra.
- **Why Previous Safeguards Failed to Catch It:** Local sandbox lacks JDK 17 / `kotlinc` / `adb` / KVM, so cross-file Kotlin parameter/method mismatches in `androidTest` weren't caught until CI. Chaos script checks only asserted process survival rather than parsing real `uiautomator dump` XML.
- **Actual Correction & Regression Safeguards Added:**
  - Fixed all 3 `androidTest` callers (`CairnAiProvidersAndAdversarialInstrumentationTest.kt`, `CairnPersistenceMigrationAndRecoveryInstrumentationTest.kt`, `CairnWholeAppDataAndPersistenceVariationsInstrumentationTest.kt`).
  - Split `build-app-apk` and `build-test-apk` in `.github/workflows/cairn-qa-emulator.yml`, added independent `emulator-app-exploration`, scoped `cancel-in-progress` to PRs only, and added truthful `qa-quality-gate` (`if: always()`).
  - Created `scripts/quality/verify_uiautomator_screen.py` (with `--self-test`), upgraded `run-aggressive-emulator-chaos.sh` (real UI destination/ANR/blank assertions, `run_checked_adb`, `shell_quote`, per-route screenshots, logcat delta checks, strict Monkey without `--ignore-security-exceptions`, reproducible `chaos-meta.json`), and upgraded `collect-android-diagnostics.sh` (`diagnostics-errors.txt`, `ui-dump-final.xml`).
- **Verification Status:** **PARTIALLY VERIFIED** (YAML/job graph validation, `bash -n`, `/bin/sh -n` on inline runner blocks, `verify_uiautomator_screen.py --self-test`, `generate-bug-report.py --self-test`, Kotlin syntax & static quality checks PASS locally; live Gradle `:app:compileDebugAndroidTestKotlin` / `:app:assembleDebug` and emulator runs remain blocked in this JDK-less/KVM-less sandbox).
- **Reusable Prevention Rule:** Never couple app APK builds with instrumentation test APK builds; never treat `pidof` alone or `--ignore-security-exceptions` as proof of healthy runtime UX; always shell-quote hostile inputs sent through `adb shell`; log every failed diagnostic command explicitly instead of swallowing errors with `|| true`; and always verify workflow lanes with a final `if: always()` aggregator gate.
- **Related Incidents:** `B-014`, `B-015`, `B-016`, `EL-004`, `EL-010`, `EL-011`.

---

### EL-013 — Unit-Test API Drift Caught by CI Run `#18` (`50783748711`): Stray Member-Method Import & Nonexistent Enum Constant
- **Bug Identifiers & Date:** `N-BUG-23`, `N-BUG-24` (2026-12-21)
- **Root Cause & Technical Explanation:**
  1. **`N-BUG-23` (`ComposeHubsAndFormsRobolectricTest.kt:37`):** Imported `com.selfcarehero.nativeapp.ui.selectGrowthHub`. `selectGrowthHub(hub: GrowthHub)` is declared as a member function inside `class SanctuaryViewModel` (`SanctuaryViewModel.kt:882`), not a top-level or extension function in package `com.selfcarehero.nativeapp.ui`.
  2. **`N-BUG-24` (`DirectAiAndViewModelHardeningTest.kt:173`):** Passed `LifeRealm.FINANCE_ADMIN` to `vm.saveLifeAtlasItem(...)`. `enum class LifeRealm` (`LifeAtlasModels.kt:10-28`) defines 12 realms including `MONEY_ASSETS` and `DOCS_ADMIN`, with `LifeAtlasCatalog.kt:31-32` using `LifeRealm.MONEY_ASSETS` for finance/assets—`FINANCE_ADMIN` never existed.
- **Why Previous Safeguards Failed to Catch It:** Local container lacks JDK 17 (`JAVA_HOME` unset), and `check_kotlin_syntax.py` / `check_static_quality.py` only parse single-file syntax/policies without resolving cross-file package-level vs member declarations or enum member sets.
- **Incorrect Assumption or Implementation Pattern:** Treating `SanctuaryViewModel` member methods like extension functions (`SanctuaryViewModelFieldbook.kt` extensions require package imports; `SanctuaryViewModel` members do not), and writing enum constants from memory without checking the enum declaration.
- **Impact, Consequences & Scope:** Aborted `:app:compileDebugUnitTestKotlin`, blocking execution of all `1,034` JVM unit tests (`100` files) in CI Run `#18` (`50783748711`). Full cross-file scan across all `100` unit + `13` `androidTest` `.kt` files confirmed `0` other invalid package imports or enum constants.
- **Actual Correction & Regression Test Added:**
  - Removed line `37` in `ComposeHubsAndFormsRobolectricTest.kt` (preserving `vm.selectGrowthHub(GrowthHub.LIBRARY)` at line `197` and all `4` Robolectric Compose tests).
  - Updated `LifeRealm.FINANCE_ADMIN` -> `LifeRealm.MONEY_ASSETS` in `DirectAiAndViewModelHardeningTest.kt:173` (preserving all rapid-ID uniqueness assertions).
  - Documented full investigation in [`ANDROID_TEST_FAILURE_REGISTER.md`](../quality/ANDROID_TEST_FAILURE_REGISTER.md).
- **Verification Status:** **`PARTIALLY VERIFIED`** (`check_kotlin_syntax.py`, `check_static_quality.py`, `validate-test-inventory.py` `1,034` unit / `84` `androidTest` / `64` TS, cross-file import & 103-enum checks, `run-qa.sh --tier 1` & `--tier 3`, Web `lint`/`test`/`build` all PASS; all `8` Gradle tasks remain **`BLOCKED`** locally with `exit=1` due to missing JDK 17 / Android SDK 36).
- **Affected Components & Related Risks:** `ComposeHubsAndFormsRobolectricTest.kt`, `DirectAiAndViewModelHardeningTest.kt`.
- **Reusable Prevention Rule:** When writing Kotlin tests in a JDK-less sandbox, verify every package-level `com.selfcarehero.nativeapp.*` import resolves to a genuine top-level or extension declaration (not a class member) and cross-check every `Enum.CONSTANT` and named argument against the live `main/` declaration before handoff. Never mark test fixes `VERIFIED` until real `:app:testDebugUnitTest` executes in CI.
- **Related Incidents:** `B-009`, `B-014`, `N-BUG-11`, `N-BUG-12`, `N-BUG-19`..`N-BUG-21`, `EL-010`, `EL-012`.

---

### EL-014 — Silent Unsigned Release APKs, Unchecked CI Keystore States & Partial Migration Coverage (`TD-02`, `P3-GATE-04`)
- **Bug Identifiers & Date:** `N-BUG-25` (`TD-02` / `P3-GATE-03`), `P3-GATE-04` synthetic check (2026-12-21)
- **Root Cause & Technical Explanation:**
  1. **`N-BUG-25` (Silent Unsigned Release Build + Permissive CI Release Gate):** In `native/app/build.gradle.kts`, `buildTypes.release` only assigned `signingConfig = signingConfigs.getByName("release")` inside `if (hasReleaseSigning)`. When `RELEASE_KEYSTORE_PATH`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_PASSWORD`, or the keystore file were missing or blank, Gradle succeeded and emitted an unsigned release APK (`-unsigned.apk`) that fails sideload upgrades (`OD-07`, `TD-02`). Throwing at Gradle configuration time was rejected because `:app:assembleDebug`, `:app:testDebugUnitTest`, and `:app:lintDebug` must remain runnable without release secrets. Meanwhile `.github/workflows/native.yml` checked `if [ -n "$RELEASE_KEYSTORE_BASE64" ] && [ -n "$RELEASE_KEYSTORE_PASSWORD" ]` without failing on partial secrets (`XOR`) or tagged `refs/tags/v*` builds, did not strip newlines on `base64 -d`, skipped verification if `apksigner` was missing, and allowed `publish-release` to run without verifying a signed release artifact.
  2. **`P3-GATE-04` Migration Coverage Gap:** `RoomMigrationContractTest.kt` asserted `v2 -> v5` migration row preservation for `companion_stores` and `ecosystem_feed`, leaving the 9 baseline v2 tables (`skill_nodes`, `xp_events`, `time_blocks`, `alarm_reminders`, `future_plans`, `learned_items`, `journal_entries`, `friction_logs`, `state_vault`) and remaining v5 tables without explicit `SELECT COUNT(*)` / `PRAGMA integrity_check` / `PRAGMA foreign_key_check` / `SanctuaryDao` hydration coverage. Note: a unit-test SQLite fixture cannot prove compatibility with an actual historical user database without the owner's real `.scb` / SQLite snapshot.
- **Why Previous Safeguards Failed to Catch It:** No static check inspected `native/app/build.gradle.kts` for task-gated release signing enforcement, CI tested PR debug builds without enforcing tagged release invariants, and `RoomMigrationContractTest` relied on two focused v4/v5 table checks.
- **Incorrect Assumption or Implementation Pattern:** Conditioning `signingConfig` assignment silently on `hasReleaseSigning` (emitting unsigned release outputs when misconfigured) and assuming a non-PR workflow run with missing keystore secrets should skip signing without failing release tasks.
- **Impact, Consequences & Scope:** Tagged or local release builds could produce unsigned APKs unusable for sideloaded upgrades (`OD-07`), partial secrets silently fell back to unsigned builds, and debug-signed artifacts were only loosely distinguished from release builds.
- **Actual Correction & Safeguards Added:**
  - Added `missingReleaseSigningFields` and task `verifyReleaseSigning` (`doLast` failing with missing/invalid property/env names only — zero secrets) in `native/app/build.gradle.kts`, wired via `tasks.configureEach` to release packaging/bundling/signing tasks while leaving debug/test/lint tasks unblocked without secrets.
  - Hardened `.github/workflows/native.yml`: fail on partial signing secrets, fail on `refs/tags/v*` if release signing is unconfigured, strip whitespace on `base64 -d` + verify non-empty keystore file, require `apksigner`, reject `CN=Android Debug` certificates on release APKs, print release APK + cert SHA-256 digests to `$GITHUB_STEP_SUMMARY`, and gate `publish-release` on `HAS_RELEASE == 'true'`.
  - Added static rule #7 in `native/scripts/check_static_quality.py` requiring `verifyReleaseSigning`, `missingReleaseSigningFields`, `"assembleRelease"`, and `"bundleRelease"` to stay present in `native/app/build.gradle.kts`.
  - Added `migrate2To5PreservesAllV2TablesAndOpensAllThirteenV5TablesThroughDao` to `RoomMigrationContractTest.kt` (explicitly marked synthetic schema-verified test data, not an owner historical DB fixture).
- **Verification Status:** **`PARTIALLY VERIFIED`** (static rule #7, Kotlin syntax, `run-qa.sh --tier 1` & `--tier 3`, `1,035` unit / `84` `androidTest` inventory, YAML/bash syntax PASS; `:app:verifyReleaseSigning`, `:app:assembleRelease`, `RoomMigrationContractTest`, and live CI release signing remain **`BLOCKED`** locally due to missing JDK 17 / Android SDK 36 / owner `RELEASE_KEYSTORE_*` secrets / owner `.scb` fixture).
- **Affected Components & Related Risks:** `native/app/build.gradle.kts`, `.github/workflows/native.yml`, `native/scripts/check_static_quality.py`, `RoomMigrationContractTest.kt`.
- **Reusable Prevention Rule:** Enforce release signing via an execution-time (`doLast`) Gradle task attached strictly to release packaging/signing tasks so misconfigured release builds fail loudly without breaking debug/test/lint tasks; validate partial secrets, `apksigner` presence, and non-debug certificates in CI; and clearly label synthetic migration contract fixtures separately from authentic production data snapshots.
- **Related Incidents:** `RM-01`, `EL-005`, `TD-01`, `TD-02`, `P3-GATE-03`, `P3-GATE-04`.

---

### EL-015 — Unisolated Robolectric Singletons, Stale Room Schema Hash, Broken `android-emulator-runner` Script Splitting & Silent Zero-Step Exploration (`Run #21`)
- **Bug Identifiers & Date:** Run `#21` (`50799784536`, commit `e1e1ce22b2442f38e2e11712db1e86803481630e`), `N-BUG-22`, `P-02`, `QA-CI-02` (2026-12-21)
- **Root Cause & Technical Explanation:**
  1. **Shared `AppDatabase.INSTANCE` & Uncancelled `SanctuaryViewModel` IO Coroutines (Failures 2, 4, 5–10 of 10):** `CairnTestFixtures.resetRobolectricAppStorage()` deleted `"selfcare_hero_sanctuary.db"` and app files between tests without cancelling active `viewModelScope` IO coroutines or closing/resetting `AppDatabase.INSTANCE`. In `VaultImportSafeguardTest`, `seedVm` also remained alive while the test created `vm` against the same Room singleton, causing cross-test and intra-test races against closed/deleted SQLite files.
  2. **Duplicate Compose Text Node (Failure 1):** `ComposeHubsAndFormsRobolectricTest.becomingStudioTogglesPromptsAndSwitchesSubTabs` used `.onNodeWithText("Neuroplasticity", substring = true)` after `BecomingSourcesTabBody()` rendered `"Neuroplasticity"` in two visible nodes.
  3. **Stale Room v5 `identityHash` (Failure 3):** `native/app/schemas/.../5.json` lines `5` and `1164` carried the copy-pasted v4 hash `"6a58c4bb2d3210006b6c9fd3137afe51"` instead of the v5 KSP hash `"09205b0892ad3aba1e7b7ea51d981e92"` reported by Run `#21` CI.
  4. **Multi-Line `reactivecircus/android-emulator-runner@v2` Script Splitting & Zero-Work `CLEAN` Reporting (`QA-CI-02`):** Inline `script: |` blocks execute line-by-line in separate `/usr/bin/sh -c` calls, losing shell variables (`DIAG_DIR`, `XML_DIR`, `APP_APK`, `TEST_APK`, `CHAOS_RC`, `INSTR_RC`). Meanwhile `run-aggressive-emulator-chaos.sh` exited `0` (`SKIP_ENVIRONMENT`) when `adb` or a device was missing, and `generate-bug-report.py` lacked `--require-exploration-steps` / `--chaos-rc` guards.
  5. **Deep-Link Sanitizer (`N-BUG-22`) & Bottom-Nav Misroute (`P-02`):** `MainActivity.sanitizeNavExtra` stripped `:` and `/`, making `plugin://` unreachable via `EXTRA_OPEN_ROUTE`, and `SanctuaryAppRoot` consumed `plugin://` links before `!isStateLoading`. `AppShellChrome.kt` routed the `"Reflect"` tab to `SanctuaryRoute.INSIGHTS` instead of `SanctuaryRoute.REFLECT`.
- **Why Previous Safeguards Failed to Catch It:** Local container has no JDK 17, Android SDK, `adb`, or KVM, so Robolectric execution, KSP Room schema verification, and `android-emulator-runner` execution never ran locally; `generate-bug-report.py` enforced `--require-tests` for JUnit XML but not exploration step counts.
- **Actual Correction & Regression Tests Added:**
  - Added `@VisibleForTesting internal fun resetInstanceForTesting()` in `AppDatabase.kt` and public `ViewModelProvider`/`ViewModelStore` tracking (`trackForCleanup`, `clearTrackedViewModels`) in `CairnTestFixtures.kt`; wrapped all `SanctuaryViewModel` instances across 7 Robolectric test suites and cleared `seedVm`/prior VMs before restarts.
  - Disambiguated `ComposeHubsAndFormsRobolectricTest.kt` to assert `"Evidence & scope transparency"` and the first `"Neuroplasticity"` node.
  - Updated `5.json` lines `5` and `1164` to `"09205b0892ad3aba1e7b7ea51d981e92"` (pending JDK 17 KSP confirmation in CI).
  - Fixed `N-BUG-22` (`MainActivity.sanitizeNavExtra` allowing strictly validated `plugin://<id>[/<screen>]` URIs + deferring consumption until `!isStateLoading`) and `P-02` (`"Reflect"` tab -> `SanctuaryRoute.REFLECT` with `"Insights & Analytics"` preserved in `SanctuaryMoreMenuSheet`), aligned `androidTest` assertions (`"Reflect & Journal"`), and added regression tests in `Phase2NavigationAndHomeTest.kt`.
  - Extracted single-process scripts (`wait-for-android-emulator.sh`, `run-cairn-emulator-exploration.sh`, `run-cairn-emulator-instrumentation.sh`), added `REQUIRE_DEVICE=1` fail-closed mode in `run-aggressive-emulator-chaos.sh`, wired single-line `script:` calls in `.github/workflows/cairn-qa-emulator.yml`, and added `--chaos-events` / `--chaos-rc` / `--require-exploration-steps` guards + self-tests in `generate-bug-report.py`.
- **Verification Status:** **`PARTIALLY VERIFIED`** (local `bash -n`, `generate-bug-report.py --self-test`, `validate-test-inventory.py` `100` unit / `1,036 @Test` / `84` `androidTest` / `64` TS, static/syntax checks PASS; JDK 17 Gradle, Robolectric, KSP schema verification, and API 35/34/26 emulators remain **`BLOCKED`** locally — verdict **`ANDROID BASELINE NOT VERIFIED`**).
- **Reusable Prevention Rule:** Always cancel test-created `ViewModel`s via `ViewModelStore.clear()` and close/reset process-wide Room singletons before deleting database files; never pass multi-line stateful shell logic inline to `reactivecircus/android-emulator-runner@v2`; and always fail closed when CI runners execute zero tests or zero exploration steps.
- **Related Incidents:** `N-BUG-22`, `P-02`, `QA-CI-01`, `QA-CHAOS-01`, `EL-012`, `EL-014`.

---

### EL-016 — Null `goAsync()` Inside Coroutine Launchers, `NavHost` Readiness / Process-Death Default Masking, `AtomicFile` `.bak` Lifecycle & Duplicate `contentDescription` (`Run #22`)
- **Bug Identifiers & Date:** Run `#22` (`50807224963`, commit `a27df15`), `N-BUG-26`..`N-BUG-30`, `QA-RUN22-TESTS` (2026-12-21)
- **Root Cause & Technical Explanation:**
  1. **`N-BUG-26` (`AlarmReceiver.kt:37` NPE & Suite Abort):** Direct unit/instrumentation calls to `receiver.onReceive(ctx, intent)` return `null` from `goAsync()`. Because `BootReceiver.runWithWakeLockAndFinish` declared `pendingResult: PendingResult` as non-null, Kotlin threw `NullPointerException` inside `receiverScope.launch` (escaping the outer `try/catch`), killing PID `3071`, cascading into `widgetProviderIgnoresSpoofedAct`, and aborting API 35 instrumentation at `45/84` tests (`33 passed, 11 failed, 1 error`).
  2. **`N-BUG-27` (`NavController` Unset Graph & `process_death_relaunch` `WRONG_DESTINATION`):** On initial composition before `NavHost` attached its graph (`backStackEntry == null`), `MainActivity` defaulted `currentRouteStr` to `SanctuaryRoute.TODAY.route`. After `am kill` on `insights`, relaunching with `extra_open_route = "today"` compared `"today" == "today"`, returned silently as a no-op, consumed `pendingRoute`, and then `NavHost` restored `insights` (`"Daily Pace: 0/150 XP"`). Four `androidTest` cases also hit `IllegalArgumentException: Navigation graph has not been set`.
  3. **`N-BUG-28` (Duplicate TalkBack `contentDescription`):** Inline `TodayScreen.kt:398` button and bottom-bar Speed Dial FAB (`AppShellChrome.kt:928`) both used `contentDescription = "Quick Add"`, causing `quickAddSpeedDialAndMoreOptionsSheetRouteToAiCopilot` to click the wrong node and time out waiting for `"Close action sheet"`.
  4. **`N-BUG-29` & `N-BUG-30` (Empty Gemini Success & Remote MCP Export):** `DirectAiTransportClient.dispatchTurn` returned `Result.success` on `200 {"candidates":[]}` / safety-blocked empty responses, and `McpProtocolKernel.exportMcpJsonConfig` exported untrusted remote bridge URLs (`https://evil.example/untrusted`).
  5. **`QA-RUN22-TESTS` (`AtomicFile` `.bak` Trap, Scroll/Semantics, OAuth/Env-Var Contracts):** In `CairnPersistenceMigrationAndRecoveryInstrumentationTest`, calling `savePlan(secondInstance)` *after* `storeFile.copyTo(.bak)` let `AtomicFile.finishWrite()` delete `.bak`, leaving only `.corrupt`. Two Robolectric tests needed `performScrollTo()` and `onNodeWithContentDescription("Courses")` (to avoid colliding with `"Courses & Library Studio"`). Two `androidTest` assertions contradicted production contracts (`{8,512}` OAuth code length and optional-sentinel `""`/`"NONE"` env-var name).
  6. **API 34 / API 26 Evidence Gap:** Run `#22` reported API 34 and API 26 compatibility matrix lanes `FAILED`, but downloadable artifact logs for those two lanes are not present in this local sandbox.
- **Why Previous Safeguards Failed to Catch It:** Local container lacks JDK 17, Android SDK 36, and emulators; `summarize_android_tests.py` did not print `unexecuted_count`; and `run-android-instrumentation-fast.py` exited on `runner_error` without an explicit `RUNNER_ABORTED_OR_ERROR` stderr diagnostic.
- **Actual Correction & Regression Tests Added:**
  - `BootReceiver.kt`, `AlarmReceiver.kt`, `SelfCareHeroWidgetProvider.kt`: nullable `PendingResult?`, `context.applicationContext ?: context`, `AppWidgetManager.getInstance(context) ?: return`, and `runCatching { pendingResult?.finish() }`.
  - `MainActivity.kt`: `isNavGraphReady = backStackEntry != null`, `navigateTo(): Boolean` reading live `navController.graph` and `navController.currentDestination?.route`, `popBackStack(TODAY, inclusive = false)` fallback, and gating all 4 navigation `LaunchedEffect`s without consuming `pendingRoute` when unready.
  - `TodayScreen.kt:398`: renamed inline quick-add `contentDescription` to `"Quick Add Item"`.
  - `DirectAiTransportClient.kt`: throw `IllegalStateException` (with redacted `blockReason`) on empty Gemini turn inside `dispatchTurn` while preserving lenient `parseGeminiResponse`.
  - `McpProtocolKernel.kt`: added `isLocalBridgeUrl` loopback-only guard with safe default fallback.
  - Fixed all 4 test files without deleting, skipping, or weakening tests, and added 4 new regression tests (`Phase2AuditRegressionTest.alarmReceiverAndBootReceiverHandleNullPendingResultSafely`, `Phase2NavigationAndHomeTest.mainActivityGatesNavigationOnNavGraphReadinessAndDisambiguatesQuickAdd`, `StudioV3McpAndHarnessTest.localBridgeUrlValidationAndGeminiEmptyCandidateFailure`, `CairnWholeAppChaosReceiversAndAccessibilityInstrumentationTest.bootReceiverIgnoresSpoofedActionsAndMissingExtrasSafely`).
  - Added `unexecuted_count` to `summarize_android_tests.py` and `RUNNER_ABORTED_OR_ERROR` logging to `run-android-instrumentation-fast.py`.
- **Verification Status:** **`PARTIALLY VERIFIED`** (local static/syntax/inventory/self-tests pending below; JDK 17 Gradle, Robolectric, Android Lint, and API 35/34/26 emulators remain **`BLOCKED`** locally — verdict **`ANDROID BASELINE NOT VERIFIED`** until Run `#23+` CI passes all lanes).
- **Reusable Prevention Rule:** Treat `BroadcastReceiver.goAsync()` as nullable (`PendingResult?`) everywhere; never default Compose `currentRoute` to a destination before `backStackEntry != null` when deciding whether to consume a deep-link/relaunch route; keep TalkBack `contentDescription`s unique for primary chrome controls; never call `AtomicFile.finishWrite()` after staging a synthetic `.bak` fixture; and always surface `unexecuted_count` when an instrumentation runner aborts mid-suite.
- **Related Incidents:** `QA-NATIVE-02`, `EL-011`, `EL-015`.

---

### EL-017 — Empty Password `PBKDF2` Android Crash, Unbounded Media Duration, Nested `LazyRow`/`LazyColumn` Test Scrolling & False-Positive `System` Finalizer Logs (`Run #23`)
- **Bug Identifiers & Date:** Run `#23` (`50816074584`, commit `9c3c949`), `N-BUG-31`, `N-BUG-32`, `QA-RUN23-TESTS`, `QA-LOGCAT-02` (2026-12-21)
- **Root Cause & Technical Explanation:**
  1. **`N-BUG-31` (`PinSecurity.verifyPin` Empty Input on Android Conscrypt/BouncyCastle):** `verifyPin("", hash)` skipped empty-input validation and passed `CharArray(0)` into `PBEKeySpec` + `PBKDF2WithHmacSHA256`, which throws `InvalidKeySpecException: Could not generate secret key` on real Android runtimes (while passing or differing on desktop JVM stubs).
  2. **`N-BUG-32` (`MediaValidationPolicy.validateAudioDurationMs` Missing Max Bound):** Duration validation rejected `null`/`<= 0L` but allowed arbitrary multi-hour values (`99_999_999L` ms).
  3. **`QA-RUN23-TESTS` (Nested Scroll Axis Bug + Default/Selector/Contract Drift):**
     - `CairnUiTestDriver.clickByMatcher` ran `swipeUp()` blindly right after `swipeLeft()` on `scrollables[0]` (the outer vertical `LazyColumn`), scrolling horizontal `CairnDomainTabStrip` `LazyRow`s off the top of the screen before reaching tab index 4–5 (`"Themes & UI"`, `"Self-Test"`, `"Data & Privacy"`, `"Compounding"` on API 26).
     - `TimeBlockingAlmanacViews` defaults `viewMode` to `"timeline"` (requiring `"24h Grid"` tap before `Square24HourDayGrid` mounts) and uses `"Previous date"` / `"Next date"` in `AlmanacHeaderCard`.
     - `RemindersScreen` renders `"Default: Hard Lockscreen"` under `"Health Check"`, not `"Adaptive"`.
     - `TimeBlockTask.actualDurationMinutes` defaults to `30`, not `0` — omitting it on a completed 60m test fixture caused `computeDayRhythm` to count `30m`.
     - `BackupEngine.validateAndPrepareImport` intentionally returns `valid = true, checksumVerified = false, integritySource = "failed"` (for UI warning preview) while `SanctuaryRepository.commitValidatedImport` rejects the commit; one instrumentation test contradicted 5 JVM tests by asserting `tampered.valid == false`.
     - `BootReceiver` source-text check (`pendingResult.finish()`) broke when Run #22 correctly changed it to null-safe `pendingResult?.finish()`.
     - `run-aggressive-emulator-chaos.sh` waited only `0.35s` after `am start -W` before dumping `uiautomator`, catching `TodayScreen` mid-transition on `route:timeblocking`.
  4. **`QA-LOGCAT-02` (API 26 ART `FinalizerDaemon` Warning):** `E System  : java.lang.IllegalStateException: Binder has been finalized!` carries no Cairn frame and is non-fatal OS GC noise on API 26, yet PID matching flagged it as `CRASH`.
- **Why Previous Safeguards Failed to Catch It:** Local container lacks JDK 17, Android SDK 36, and emulators; Android Conscrypt differs from JVM JCE on empty `PBEKeySpec`; and `CairnUiTestDriver` did not distinguish horizontal vs vertical scroll axes.
- **Actual Correction & Regression Tests Added:** See [`docs/quality/run23-repair-ledger.json`](../quality/run23-repair-ledger.json) for full item-by-item tracking across all 17 findings (`JVM-01`..`02`, `EXP-01`, `INST-01`..`13`, `LOGCAT-01`).
- **Verification Status:** **`PARTIALLY VERIFIED`** (`CI_PENDING` — Run `#24+` required on JDK 17 + API 35/34/26 emulators).
- **Reusable Prevention Rule:** Reject empty secrets before `PBEKeySpec`; enforce both lower and upper bounds on user media metadata; never apply vertical swipes when searching a horizontal `LazyRow` inside a `LazyColumn`; explicitly verify repository commit-boundary rejection alongside validation flags; and keep logcat noise exemptions narrowly scoped to exact tag + message with zero app frames.
- **Related Incidents:** `N-BUG-26`, `N-BUG-27`, `QA-LOGCAT-01`, `EL-004`, `EL-016`.

---

### EL-018 — Fail-Open Empty-Vault Seeding Wiping `SettingsDataStore` PIN & Non-Scrolling `LazyColumn` Assertions (`Run #24`)
- **Bug Identifiers & Date:** Run `#24` (`50829846657`, commit `d4d2a58a`), `N-BUG-33`, `QA-RUN24-BYOK` (2026-12-21)
- **Root Cause & Technical Explanation:**
  1. **`N-BUG-33` (`SanctuaryRepository.ensureInitialized` Fail-Open PIN Wipe):** `ensureInitialized()` seeded a default PIN-less `AppState` when Room `primary` vault was `null` and immediately invoked `persistFullState(seed)` -> `SettingsDataStore.syncFromAppState(seed)`. That `else` branch cleared `PIN_LOCK_ENABLED`, `PIN_HASH`, and all lock booleans from DataStore, so `MainActivity` failed open without presenting `PinLockGateScreen` (causing `moreOptionsShowsLockAppNowWhenPinEnabledAndLocksScreen` to time out waiting for keypad `"2"` on all three API levels).
  2. **`QA-RUN24-BYOK` (`AiHubV3Screen` `LazyColumn` Off-Screen Wait):** `CairnAggressiveEmulatorChaosInstrumentationTest` used non-scrolling `waitUntilAtLeastOneExists(hasText("BYOK Provider Vault (Encrypted)"))` even though item #4 sits below three tall cards inside `AiHubV3Screen`'s `LazyColumn` and is uncomposed until scrolled.
- **Why Previous Safeguards Failed to Catch It:** `AuditRootFixRegressionTest` tested `syncFromAppState(noPinState)` directly (which *should* clear stale PINs on explicit reset/import) and `SanctuaryViewModelCoreAndPersistenceTest` configured PIN *after* `ensureInitialized()` had already seeded Room. Neither tested a pre-existing valid `SettingsDataStore` PIN during initial empty-vault seeding.
- **Incorrect Assumption / Pattern:** Assuming `SeedDataFactory.createInitialState()` can overwrite `SettingsDataStore` before reconciling pre-existing security flags, and assuming `waitUntilAtLeastOneExists` searches uncomposed `LazyColumn` items.
- **Actual Correction & Regression Tests Added:** See [`docs/quality/run24-repair-ledger.json`](../quality/run24-repair-ledger.json). Reconciled valid `SettingsDataStore` PIN hash/flags inside `ensureInitialized()` (`vault == null` only), strengthened `moreOptionsShowsLockAppNowWhenPinEnabledAndLocksScreen` to assert `"Locked"`, unlock subtitle, `"2"`, and absence of `"More Options"` while locked (both at launch and after `"Lock App Now"`), added `AuditRootFixRegressionTest#ensureInitializedPreservesValidPinFromSettingsDataStoreWhenVaultIsEmpty`, and switched `aiHubByokVaultNeverLeaksOpenRouterModelsWhenSwitchingProviders` to `CairnUiTestDriver.requireClickText` / `assertTextVisibleOrScroll`.
- **Verification Status:** **`PARTIALLY VERIFIED`** (`CI_PENDING` — Run `#25+` required on JDK 17 + API 35/34/26 emulators).
- **Reusable Prevention Rule:** Never let initial default seeding erase valid security/auth preferences stored in a secondary store (`SettingsDataStore`); always assert both lock-gate UI *and* absence of protected app chrome in lock-screen tests; and never call non-scrolling `waitUntilAtLeastOneExists` on items inside a `LazyColumn` or `LazyRow`.
- **Related Incidents:** `N-BUG-31`, `QA-RUN23-TESTS`, `EL-017`.

---

### EL-019 — Populated-Vault Fixture Split-Brain (`SettingsDataStore` vs Room `AppState`) & Cold-Launch Home Flash (`Run #25`)
- **Bug Identifiers & Date:** Run `#25` (`50835856228`, commit `1ff95dd9`), `QA-RUN25-LOCKTEST`, `N-BUG-34` (2026-12-21)
- **Root Cause & Technical Explanation:**
  1. **`QA-RUN25-LOCKTEST` (Class A — App Really Not Locked):** `SyntheticQaHarness.resetSharedAppStorage()` (`InstrumentationTestHelpers.kt:55-67`) calls `repo.persistFullState(fresh)`, so the Room primary vault is **populated** (NOT empty) with `pinLockEnabled = false`. The test then called `SettingsDataStore.setPin(...)` directly without updating canonical Room `AppState`. On launch, `SanctuaryRepository.ensureInitialized()` saw `vault != null`, returned the PIN-less Room state (never entering Run #24's `vault == null` branch), and `MainActivity` opened unlocked Home — causing `ContentDescription = 'Locked'` to time out on API 35, 34, and 26 (`84/85` passing).
  2. **`N-BUG-34` (Cold-Launch Flash of Protected Home):** Before Room emits `VaultLoadState.Ready`, `appState` defaults to `SeedDataFactory.createInitialState()` (`pinLockEnabled = false`), so `MainActivity` briefly rendered `Scaffold`/`NavHost`/`"More Options"` before showing `PinLockGateScreen`.
- **Why Previous Safeguards Failed to Catch It:** Run #24 reasoned from `ensureInitialized()`'s `vault == null` path without reading `SyntheticQaHarness.resetSharedAppStorage()`, and the JVM regression test exercised an empty DB (`getPrimaryVaultSync() == null`) rather than the populated DB that `@Before resetFixtures()` creates in instrumentation.
- **Incorrect Assumption / Pattern:** Assuming `resetSharedAppStorage` leaves Room empty, assuming writing only to `SettingsDataStore` configures the app's canonical PIN state, and rendering `Scaffold` while `vaultLoadState` is still `Loading`.
- **Actual Correction & Regression Tests Added:** See [`docs/quality/run25-repair-ledger.json`](../quality/run25-repair-ledger.json). Updated `moreOptionsShowsLockAppNowWhenPinEnabledAndLocksScreen` to persist PIN via canonical `SanctuaryRepository.persistFullState(...)` and cover wrong PIN (`0000`), `scenario.recreate()` while locked, and fresh launch re-lock. Added `isVaultAwaitingInitialHydration(...)` loading gate and pure `shouldShowAppLaunchPinGate(...)` helper in `MainActivity.kt` (keeping Room `AppState` as the single source of truth), plus two new JVM tests in `AuditRootFixRegressionTest.kt`.
- **Verification Status:** **`FIXED_PENDING_VERIFICATION`** (`CI_PENDING` — Run `#26+` required on JDK 17 + API 35/34/26 emulators).
- **Reusable Prevention Rule:** Always trace `@Before` test fixtures end-to-end before attributing a failure to an empty-DB code path; mutate canonical `SanctuaryRepository` state (never mirror-only `SettingsDataStore`) in end-to-end tests; and never render protected app chrome before initial vault hydration completes.
- **Related Incidents:** `N-BUG-33`, `QA-RUN24-BYOK`, `EL-018`.

---

### EL-020 — API 34 Lock-Unlock Input Sync, Platform Launcher ANR Misattribution & Startup Main-Thread StrictMode Disk I/O (`Run #26`)
- **Bug Identifiers & Date:** Run `#26` (`50846562274` & `50846562304`, commit `e490c6c2`), `QA-RUN26-API34-LOCK-SYNC`, `QA-CHAOS-02`, `N-BUG-35` (2026-12-21)
- **Root Cause & Technical Explanation:**
  1. **`QA-RUN26-API34-LOCK-SYNC` (API 34 `waitForHomeChrome` Timeout After Valid PIN Unlock):** Run `#26` proved `1,042/1,042` JVM tests, API 35 `85/85`, and API 26 `85/85` pass, isolating a single failure on API 34 (`84/85`): `moreOptionsShowsLockAppNowWhenPinEnabledAndLocksScreen` entered `"2468"` after `"0000"` and timed out at `12000 ms` waiting for `"More Options"`. Entering keypad digits blindly without verifying each button's enabled/idle state plus tight `12000 ms` Home wait budget left API 34 vulnerable when `PBKDF2WithHmacSHA256` + Activity/Compose settle ran alongside a redundant `resetPinAttempts()` write inside `markUnlocked()`.
  2. **`QA-CHAOS-02` (Pixel Launcher ANR Cascade Across 45 Exploration Steps):** In API 35 exploration (`156934823877`), Android's `"Pixel Launcher isn't responding"` (`com.google.android.apps.nexuslauncher`, window package `android`) modal stayed onscreen while `run-aggressive-emulator-chaos.sh` kept advancing through 45 routes/hubs/font-scales/rotations. `verify_uiautomator_screen.py` collapsed any ANR/crash modal into a single Cairn defect without attributing the owner process, and the runner never dismissed or recovered the OS modal before continuing.
  3. **`N-BUG-35` (Startup Main-Thread `StrictMode` Disk Reads/Writes):** `SanctuaryViewModel` property initializers synchronously called `application.getSharedPreferences("cairn_companion_hub_v1", ...)` (`getString(...)`) and `discoverInstalledAppearanceCatalog(...)`, while `IsolatedPluginStore` and `PluginWorkspaceV2Store` eagerly ran `mkdirs()` in constructors — all executing on the main thread during startup before `loadInitialState(Dispatchers.IO)` hydrated the exact same stores.
- **Why Previous Safeguards Failed to Catch It:** Chaos scripts verified screen dumps step-by-step without owner-process attribution or recovery; `IsolatedPluginStore`/`PluginWorkspaceV2Store` did `mkdirs()` unconditionally on construction; and Kotlin startup tests didn't assert zero eager disk directory creation on store construction.
- **Incorrect Assumption / Pattern:** Treating every `"isn't responding"` system modal on an Android emulator as a separate Cairn bug per route, clicking Compose PIN buttons in rapid succession without per-digit enabled/idle sync, and eagerly touching `filesDir`/`SharedPreferences` in ViewModel field initializers when async `Dispatchers.IO` hydration already owns them.
- **Actual Correction & Regression Tests Added:**
  - `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt`: added `waitForLockedPinScreen` + `enterPinDigitsSafely` (button enabled + `waitForIdle()` per click) and `20000 ms` `waitForHomeChrome` margin while keeping all security/lock assertions intact; guarded `markUnlocked()` to skip redundant `resetPinAttempts()` writes when attempt counters are zero.
  - `scripts/quality/{verify_uiautomator_screen.py,collect-android-diagnostics.sh,wait-for-android-emulator.sh,run-aggressive-emulator-chaos.sh,generate-bug-report.py}`: added 8-class screen/modal attribution (`CAIRN_ANR`, `CAIRN_CRASH`, `LAUNCHER_ANR`, `SYSTEM_ANR`, `AMBIGUOUS_SYSTEM_DIALOG`, `PERMISSION_DIALOG`, etc.), `--find-button` bounds clicking, single-incident diagnostics + deduplication + controlled recovery/relaunches in chaos exploration, Bug Radar `INFRA` separation, and 8 synthetic self-test fixtures.
  - `PluginSchemaAndProfile.kt`, `PluginWorkspaceV2Engine.kt`, `PluginAppearanceAndMediaEngine.kt`, `SanctuaryViewModel.kt`: lazy `ensureDirectoriesInitialized()`, pure `builtinAppearanceCatalog()`, lazy `companionPrefs`, and async-only companion store hydration. Added 3 JVM regression tests in `AuditRootFixRegressionTest.kt` (`1,045 @Test`).
- **Verification Status:** **`FIXED_PENDING_VERIFICATION`** (`verify_uiautomator_screen.py --self-test` 8 fixtures PASS, `generate-bug-report.py --self-test` PASS, `run-qa.sh --tier 1` `7/7` PASS, `validate-test-inventory.py` `1,045` unit / `85` androidTest / `64` TS PASS, `npm run build` PASS; JDK 17 Gradle & API 26/34/35 emulators `CI_PENDING` for Run #27+).
- **Reusable Prevention Rule:** Distinguish Cairn process failures from OS/Launcher ANRs by window/dialog owner and attempt controlled recovery once instead of duplicating 45 identical findings; synchronize Compose PIN keypad clicks cleanly; and keep all disk `mkdirs()`/`SharedPreferences`/`filesDir` I/O off `ViewModel` constructors and main-thread property initializers.
- **Related Incidents:** `QA-CHAOS-01`, `QA-RUN25-LOCKTEST`, `N-BUG-34`, `EL-012`, `EL-019`.

---

### EL-021 — Dependency/Lockfile Reconciliation, Decoupled CI Lanes, `PinLockScreen` Click-Drop & Residual Main-Thread `StrictMode` I/O (`Run #28`)
- **Bug Identifiers & Date:** `QA-BUILD-01`, `N-BUG-36`, `N-BUG-37`, `QA-RUNNER-01`, `QA-RUN26-API34-LOCK-SYNC` (2026-12-21)
- **Root Cause & Technical Explanation:**
  1. **Bun Frozen-Lockfile & Monolithic CI Failure (`QA-BUILD-01`):** `package.json` mixed build/test tooling (`vite`, `typescript`, `tailwindcss`, `@types/*`) into `dependencies`, omitted `tsx` from `devDependencies`, and coexisted with stale `package-lock.json` alongside `bun.lock`. Worse, `.github/workflows/cairn-qa-emulator.yml` ran Web and Android static/JVM verification inside a single coupled job (`static-and-unit`), so Bun's frozen-lockfile abort skipped Android JVM compilation/tests completely while `setup-node@v4` and `github-script@v7` still targeted Node 20.
  2. **Compile Mistake in `AuditRootFixRegressionTest.kt:469` & `PinLockScreen` Click-Drop (`N-BUG-37`):** `AuditRootFixRegressionTest.kt:469` called nonexistent `recordFailedPinAttempt` instead of `SettingsDataStore.recordPinFailure(nowMs)`. Separately, `PinLockScreen.kt` kept `padEnabled = true` during the `750ms` `isError` lockout animation while `handleDigit` silently discarded taps, lacked explicit `pinInput` clearing on unlock, and exposed no accessibility progress on the 4 PIN dots.
  3. **Residual Startup `StrictMode` Disk & Crypto Hits (`N-BUG-36`):** Even after plugin store lazy init (`N-BUG-35`), `DeviceProtectedAlarmStore(context)` resolved `createDeviceProtectedStorageContext().noBackupFilesDir` synchronously on constructor, `DeviceSelfTestRunner` eagerly constructed duplicate `SanctuaryRepository` / `NativeAlarmScheduler` / `DeviceProtectedAlarmStore` instances at `SanctuaryViewModel` startup, `SanctuaryRepository.vaultLoadStateFlow` lacked `.flowOn(ioDispatcher)`, and `SanctuaryViewModel.appState` maintained a second cold `repository.appStateFlow` subscription (running redundant AES-GCM decrypt + JSON parse on startup).
  4. **Misleading `OVERALL: OK` in `scripts/quality/run-qa.sh` (`QA-RUNNER-01`):** `run-qa.sh` printed `OVERALL: OK` even when Android checks reported `SKIP_ENVIRONMENT`.
- **Actual Correction & Regression Safeguards Added:** See [`docs/quality/run28-engineering-decision-ledger.json`](../quality/run28-engineering-decision-ledger.json). Fixed `package.json` + regenerated clean `bun.lock` (`rm package-lock.json`), pinned `bun-version: "1.4.5"`, split `web-companion` from `android-static-and-jvm` and upgraded all GitHub Actions to Node 24 (`@v6`/`@v7`/`@v8`/`@v2`), removed 48 MB of unused legacy zips (`bloomquest-release.zip`, `BloomQuest-Restored-Checkpoint-Android.zip`), `app/`, and `checkpoints/`, repaired `AuditRootFixRegressionTest.kt:469`, `PinLockScreen.kt`, `SanctuaryViewModel.kt`, `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt`, `DeviceProtectedAlarmStore.kt`, `DeviceSelfTestRunner.kt`, and `SanctuaryRepository.kt` (+2 JVM regression tests), and fixed `run-qa.sh` to report `OVERALL: PARTIAL` when any check skips.
- **Verification Status:** Web (`bun install --frozen-lockfile`, `lint`, `test` `64/64`, `build`, `npm test`), static/inventory (`100` unit / `1,047 @Test`, `85` `androidTest`, `64` TS), all 3 `--self-test` scripts, `compile_applet` + `lint_applet`, and live Playwright Chromium audit (`1440x900` & `390x844`, zero console errors/overflow) **`VERIFIED LOCALLY`**. Android Gradle/Lint/JVM/Instrumentation lanes **`BLOCKED` locally / `CI_PENDING`**.
- **Reusable Prevention Rule:** Never couple Web dependency gates to Android JVM test execution in CI; maintain a single package lockfile (`bun.lock`); never keep Compose buttons enabled while their click handler discards input; and wrap every lazy storage/binder constructor (`DeviceProtectedAlarmStore`, `DeviceSelfTestRunner`) plus Room/Keystore Flow decrypts on `Dispatchers.IO`.
- **Related Incidents:** `QA-RUN26-API34-LOCK-SYNC`, `N-BUG-35`, `EL-020`.

---

### EL-022 — Multi-Stage Diagnostic Truncation, Recovered OS ANR Exit Codes, `PinLockScreen` `try/finally`, Dead Asset Bloat & CSS Grid Mobile Overflow (`Run #29 Audit & GitHub Redesign`)
- **Bug Identifiers & Date:** `QA-DIAG-TRUNC-01`, `QA-RUN26-API34-LOCK-SYNC` (`#74`), `N-BUG-38`, `QA-CHAOS-03` (`#101`), `ASSET-BLOAT-01`, `BRAND-01`, `SITE-MOBILE-OVERFLOW-01` (2026-12-22)
- **Root Cause & Technical Explanation:**
  1. **Triple Diagnostic Truncation (`QA-DIAG-TRUNC-01`):** `run-android-instrumentation-fast.py` clipped failure messages at `240` chars, `sync-bugs-to-github-issues.js` clipped repro comments at `400` chars, and `generate-bug-report.py` clipped Bug Radar JSON/Markdown at `500` chars. Meanwhile `waitForHomeChromeWithDiagnostics` placed `uiSnapshot=[...]` *after* `err.message`, so Issue `#74` on API 34 (`50962003041`) lost its entire UI dump at `uiSnapshot=[nodes=1`.
  2. **Recovered OS Modal Failing Chaos Exit Code (`QA-CHAOS-03`):** `run-aggressive-emulator-chaos.sh` called `record_failure` (forcing `CHAOS_RC=1`) even after cleanly recovering from a non-Cairn OS `Pixel Launcher` ANR (`#101`, `recovery=RECOVERED`).
  3. **`PinLockScreen` Verification Flag Guard (`N-BUG-38`):** `isVerifying = false` ran outside `try/finally`, risking a frozen keypad if `onAttemptPin` threw or cancelled.
  4. **Residual Unreferenced Asset Bloat (`ASSET-BLOAT-01`):** `public/downloads/BloomQuest-App-Release.zip` (`23M`), `public/assets/aistudio/` (`22M`, 101 files), and 12 unreferenced JPGs in `src/assets/images/` (`7.9M`) remained on disk and bloated Vite `dist/` to `~47M`.
  5. **Mobile CSS Grid Overflow & Gutter Override (`SITE-MOBILE-OVERFLOW-01`):** On the new `docs/site/` page, wide `<pre>`/`<table>` grid items pushed mobile width to `635px` without `min-width: 0`, and shorthand `padding: ... 0` on `.hero-grid`/`.spec-row` overrode `.wrap` `24px` gutters.
- **Actual Correction & Safeguards Added:** Raised all three reporter caps to `1500` chars and moved `uiSnapshot` first in `waitForHomeChromeWithDiagnostics`; wrapped `PinLockScreen` verification in `try/finally`; logged recovered non-Cairn OS modals as `WARN_INFRA_RECOVERED` (`chaos-infra-recovered.txt`) while keeping unrecovered modals and all Cairn failures hard-failing; removed `~52.9M` of dead assets (`dist/` now `1.3M`); updated `InsightsReflectSettings.tsx:1373`; built `docs/site/` + `.github/workflows/pages.yml` + overhauled `README.md`; and fixed mobile CSS grid `min-width: 0` + `padding-block`.
- **Verification Status:** **`PARTIALLY VERIFIED`** (local static/syntax/inventory/self-tests, Bun `64/64` + `1.3M` build, `run-qa.sh --tier 1` `7/7`, and Chromium verification on `docs/site/` + `:3000` PASS; JDK 17 Gradle, API 34 `#74`, API 35 exploration `#101`, and live GitHub Pages deployment remain `CI_PENDING` / `BLOCKED` locally).
- **Reusable Prevention Rule:** Put the highest-signal diagnostic snapshot *first* in assertion messages and keep reporter limits consistent end-to-end; preserve recovered OS-infra incidents as explicit audit warnings rather than conflating them with app defects; always wrap Compose async busy flags in `try/finally`; and verify every responsive site in real mobile Chromium for `scrollWidth <= innerWidth` and computed gutters.
- **Related Incidents:** `QA-RUN26-API34-LOCK-SYNC`, `QA-CHAOS-02`, `EL-020`, `EL-021`.

---

### EL-023 — Unclipped `PIN entry 0 of 4 digits` Evidence Disproves Stuck-`isVerifying`, Sibling `SettingsScreen` `try/finally` Gap & Live Pages Elevation (`Run 50971666463`)
- **Bug Identifiers & Date:** `QA-RUN26-API34-LOCK-SYNC` (`#74`), `N-BUG-39`, `QA-CHAOS-03` (`#101` `VERIFIED`), `GH-PRESENCE-01` (live confirmed), `BUILD-ACT-NODE20-01` (`ACCEPTED_RISK`) (2026-12-22)
- **Root Cause & Technical Explanation:**
  1. **Issue `#101` (`QA-CHAOS-03`) Confirmed `CLEAN`:** On commit `5f278f4f1f9ecf61e95f5ae74676d60117be4ea8`, `Cairn Android Emulator QA Lab` Run `50971666463` job `157360065748` (`Emulator App Exploration & Chaos (API 35)`) **passed** with `#101` marked **`CLEAN`**.
  2. **Issue `#74` (`post_recreate_unlock`) Now Unclipped on Both API 34 & API 35:** Lifting the `240`/`400`/`500` → `1500` char caps (`EL-022`) returned the full Compose tree on both API 35 (`157360085245`, `04:36:35Z`) and API 34 (`157360085160`, `04:37:08Z`): `nodes=19: desc=[Locked] | text=[Cairn] | text=[Enter your 4-digit PIN to unlock] | desc=[PIN entry 0 of 4 digits] | 1..9, 0 | desc=[Delete PIN digit,Delete]`. This **disproves** the hypothesis that `PinLockScreen` froze on `"Verifying PIN..."`: the screen is idle at default subtitle (`0 of 4` digits, not `"Incorrect PIN"`, not lockout). Four mathematically possible branches remain after `scenario.recreate()` + `enterPinDigitsSafely`: `VERIFY_RETURNED_FALSE` (`prefsFailed=1`), `CANCELLED_OR_DISPOSED` (`prefsFailed=0, isUnlocked=false, sawUnlocked=false`), `VERIFY_THREW`, or `UNLOCKED_THEN_RELOCKED` (`sawUnlocked=true, isUnlocked=false`).
  3. **Stale-Callback Hazard (`PinLockScreen.kt`):** Async PBKDF2 completion inside `handleDigit` invoked `onAttemptPin` / `onUnlocked` directly instead of `rememberUpdatedState` references, risking stale lambda execution across recompositions.
  4. **Confirmed Sibling Defect (`N-BUG-39`, `SettingsScreen.kt:1120–1128`):** The `Confirm Factory Reset` dialog called `viewModel.verifyPinWithRateLimit(pinInput)` without `try/finally { verifyingPin = false }`, mirroring `N-BUG-38`.
  5. **Safe DOM / Layout Discipline on `docs/site/`:** During the v2 site elevation (interactive `Full-Energy Day` ↔ `Low-Energy (MVD)` conceptual switcher + animated SVG data-flow diagram + progressive scroll reveals), caught and immediately fixed a missing `.arch-grid` closing `</div>` and replaced `innerHTML` with `document.createElement` + `replaceChildren`.
- **Actual Correction & Safeguards Added:**
  - `PinLockScreen.kt`: Added `rememberUpdatedState` for `onAttemptPin` and `onUnlocked` while keeping `try/finally { isVerifying = false }`.
  - `SettingsScreen.kt`: Wrapped `viewModel.verifyPinWithRateLimit(pinInput)` in `try/finally { verifyingPin = false }`.
  - `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt`: Added zero-secret `entryTrace=[sawFour,sawVerifying,sawIncorrect,sawLockout,sawUnlocked]` from `enterPinDigitsSafely` and `collectSafeVmPinDiagnostics` (`isUnlocked,pinEnabled,lockLaunch,hashPresent,hashMatchesSeed,prefsFailed,lockedOut,vault,loading`) wired into both `initial_unlock` and `post_recreate_unlock` failure messages (~780 chars, never logs PIN digits or hashes; zero sleeps, zero weakened assertions).
  - `AuditRootFixRegressionTest.kt`: Added `pinUnlockRelockAndRetryLifecyclePreservesHashAndClearsAttempts` (`1,048` unit `@Test`).
  - `docs/site/` & `README.md`: Synced to `5f278f4f1f` / Run `50971666463`, linked live Pages URL `https://mobinis.github.io/Self-care-and-life-changing-v3/` (`HTTP/2 200`, deployed by run `50971666444`), added conceptual MVD switcher + animated SVG diagram with `prefers-reduced-motion: reduce`.
  - Workflow audit (`BUILD-ACT-NODE20-01`): Noted Node 20 deprecation warnings on artifact/pages actions; left pins untouched pending verified upstream Node 24 tags (`ACCEPTED_RISK`).
- **Verification Status:** **`PARTIALLY VERIFIED`** (`#101` **`VERIFIED`** in CI `50971666463`; live Pages `HTTP/2 200` confirmed in Chromium; updated `docs/site/`, web, static/inventory, self-tests, and `run-qa.sh` verified locally — JDK 17 compilation of the 4 edited `.kt` files, `1,048` JVM tests, API 26/34/35 emulators, and live Pages redeploy remain **`CI_PENDING` / `BLOCKED`**).
- **Reusable Prevention Rule:** When unclipped UI snapshots disprove an initial root-cause hypothesis, instrument **state transitions** (`entryTrace`) and **canonical boolean/enum state** (`vm=[...]`) strictly without secrets — never add blind sleeps or relax assertions. Whenever fixing a `try/finally` busy-flag bug in one composable, grep every sibling `verifyPin*` caller across the app.
- **Related Incidents:** `QA-DIAG-TRUNC-01`, `N-BUG-38`, `QA-CHAOS-03`, `EL-022`.

---

### EL-024 — Green Baseline `3f57e83b3e` (9/9 CI), Silent Catch Elimination (`N-BUG-40`), Rule #8 & Post-Phase-3 Findings
- **Bug Identifiers & Date:** `N-BUG-40`, `CONTENT-SAMPLE-VIDEO-01` (`AWAITING_OWNER_APPROVAL`), `P3-QA-01` (`READY`), green baseline `3f57e83b3e7c6a4e90685df3c1aacdded609ab93` (2026-12-22)
- **Baseline Context:** On commit `3f57e83b3e7c6a4e90685df3c1aacdded609ab93`, **all three remote workflows passed**: `Repository Checks` (`50980784874`), `Deploy GitHub Pages` (`50980784837`), and `Cairn Android Emulator QA Lab` (`50980784781`, **9/9 jobs**, including API 26, 34, and 35). Issue `#74` (`moreOptionsShowsLockAppNowWhenPinEnabledAndLocksScreen`) received a **`CLEAN`** comment (`2026-12-22T05:37:38Z`), and `#101` remained **`CLEAN`**.
- **Root Cause & Technical Explanation:**
  1. **Silent Exception Swallowing in Alarm/Boot/Widget Paths (`N-BUG-40`):** A full multi-line scan across `native/app/src/main/java/` found **`11` empty `catch` blocks** (plus `7` comment-only graceful-fallback catches in `src/` — `localStorage` quota, JSON candidate parsing, and audio cue fallbacks — left untouched outside Rule #8's Android scope): `AlarmKlaxonPlayer.kt` (`7`: lines `334, 510, 547, 605, 617, 624, 630`), `AlarmRingingService.kt` (`1`: line `469`), `BootReceiver.kt` (`2`: lines `55, 174`), and `SelfCareHeroWidgetProvider.kt` (`1`: line `82`). Failures in emergency fallback audio, vibration, WakeLock release, Direct Boot event flushing, boot broadcast handling, and widget updates were silently discarded with zero diagnostics.
  2. **Why Previous Safeguards Failed:** `native/scripts/check_static_quality.py` lacked a rule banning empty `catch { }` blocks (including comment-only blocks), so empty catches bypassed static QA unnoticed even while CI passed.
  3. **Sample Cartoon Seeded Videos (`CONTENT-SAMPLE-VIDEO-01`):** Audit of `PinSecurityAndBackupEngine.kt:970-978` discovered **all `7`** seeded Library video URLs point to Google's sample cartoon MP4 bucket (`BigBuckBunny.mp4`, `ForBiggerBlazes.mp4`, `ElephantsDream.mp4`, `TearsOfSteel.mp4`). Left untouched pending owner content/license decision (`AWAITING_OWNER_APPROVAL`).
  4. **Stale Auto-QA Issue Backlog (`P3-QA-01`):** `40` open `cairn-auto-qa` issues (`#63`–`#102`) remain open despite `#74` and `#101` posting `CLEAN` on `3f57e83b3e`.
- **Actual Correction & Safeguards Added (`P3-BATCH-01`):**
  - `AlarmKlaxonPlayer.kt`: Added `android.util.Log` + `TAG`, passed `context: Context? = null` to `startEmergencyToneFallback` from all 3 call sites, replaced all 7 empty catches with sanitized `Log.w(TAG, "...: ${e::class.java.simpleName}")`, and persisted `EVENT_ERROR` via `DeviceProtectedAlarmStore(context).appendEvent(...)` on emergency tone and vibration failures (never logs raw `e.message` or PII).
  - `AlarmRingingService.kt`: Replaced empty catch in `releaseRingingWakeLock` with sanitized `Log.w` + persistent `EVENT_ERROR` (`wakelock_release_failed=...`), preserving `finally { wakeLock = null }`.
  - `BootReceiver.kt`: Replaced both empty catches (`flushDirectBootEventsToRoom`, `runWithWakeLockAndFinish`) with sanitized `Log.w` + persistent `EVENT_ERROR`, preserving `CancellationException` rethrow and single `onFinish()`.
  - `SelfCareHeroWidgetProvider.kt`: Replaced empty catch in widget update loop with sanitized `Log.w`.
  - `native/scripts/check_static_quality.py`: Added **Rule #8** (`EMPTY_CATCH_RE`) blocking empty and comment-only `catch (...) { }` blocks across `native/app/src/main/java/**/*.kt`.
  - `Phase2AuditRegressionTest.kt`: Added `p3Batch01_bootReceiverRecordsSanitizedErrorWithoutLeakingMessage` (`1,049` unit `@Test` total), verifying `onFinish()` runs once and `DeviceProtectedAlarmStore` records `EVENT_ERROR` with `IllegalStateException` without leaking `"secret-user-text-do-not-log"`.
- **Verification Status:** **`FIXED_UNVERIFIED` / `CI_PENDING`** locally until pushed over `3f57e83b3e` and compiled/tested under JDK 17 + Android SDK/emulators (`GIT_ABSENT`, no JDK/SDK in sandbox). Local static/syntax/inventory/tier-1 checks run after edits.
- **Reusable Prevention Rule:** Enforce empty-catch prohibition mechanically in static QA (after stripping comments/strings) so comment-only catches cannot hide failures. On background/alarm/boot paths, log only `e::class.java.simpleName` plus a fixed label — never raw `e.message` — and persist critical alarm/boot failures to `DeviceProtectedAlarmStore` for post-mortem diagnostics.
- **Related Incidents:** `B-003` (`EL-004`), `N-BUG-38`/`N-BUG-39` (`EL-022`/`EL-023`), `POST_PHASE_3_MASTER_ROADMAP.md`.

---

### EL-025 — `#74` Smoking-Gun Reproduction (`10a61293c7`) & Time Blocking Hardening (`P3-TB-01` / `N-BUG-41`)
- **Bug Identifiers & Date:** `QA-RUN26-API34-LOCK-SYNC` (`#74`, **reproduced & deferred to stabilization**), `N-BUG-41` (`P3-TB-01`, `FIXED_UNVERIFIED`) (2026-12-22)
- **Root Cause & Technical Explanation:**
  1. **Intermittent `#74` Smoking Gun (`10a61293c7`, CI Run `50992431866`):** Although `3f57e83b3e` passed 9/9 jobs, `10a61293c7` reproduced `#74` on **both** API 34 (`06:51:27Z`) and API 35 (`06:52:37Z`) with `vm=[isUnlocked=true,pinEnabled=true,lockLaunch=true,hashPresent=true,hashMatchesSeed=true,prefsFailed=0,lockedOut=false,vault=Ready,loading=false]` while `uiSnapshot` still showed `desc=[Locked] | text=[Cairn] | desc=[PIN entry 0 of 4 digits]`. Preserved honestly without weakening assertions and deferred to the dedicated stabilization stage per owner directive.
  2. **Time Blocking Edge-Case Defects (`P3-TB-01` / `N-BUG-41`):** Audit of `DateTimeUtils.kt`, `TimeBlockingEngine.kt`, `TimeBlockLifecycleEngine.kt`, `CircadianSleepEngine.kt`, and `SanctuaryViewModelTimeBlocking.kt` uncovered 9 concrete defects: overwriting recorded `actualDurationMinutes` on completed blocks during resize/reschedule; overnight `splitTimeBlock` keeping Part 2 on yesterday's date; missing midnight end-time unwrapping in sorting & auto-slot; `prepareDailyShutdownRollover` resurrecting skipped/cancelled/retired blocks onto tomorrow; inactive blocks polluting overlap/auto-slot/circadian fit + missed prev-day spillover; overnight active `computePlannedVsElapsed` clamping to `0m`; unclamped `createConsecutiveBlockSeries` duration; missing `moodRating.coerceIn(0, 4)` on Journal update; and `rescheduleAlarms = false` on start/resume/recovery/variant-switch.
- **Actual Correction & Safeguards Added:** Fixed all 9 defects with zero schema/Room `5.json` changes, added DST-aware `DateTimeUtils.wallDurationMinutesBetween` & `computeOvernightElapsedMinutes`, and added 7 regression tests in `TimeBlockingEdgeCasesAndSyncTest.kt` (`1,058` unit `@Test`).
- **Reusable Prevention Rule:** Treat any state-mutation helper that updates planned fields (`estimatedDurationMinutes`, `plannedEndTime`) on a `TimeBlockTask` as forbidden from overwriting `actualDurationMinutes` once `completed`/`done`/`partly_done`/`overran`. Every terminal/inactive status (`skipped`, `cancelled`, `retired`) must be filtered identically across rollover, overlap, auto-slot, and circadian scoring. Any Time-Blocking ViewModel mutation that creates, replaces, places, or resizes a block must set `rescheduleAlarms = true`.
- **Related Incidents:** `N-007` (`EL-006`), `N-BUG-40` (`EL-024`), `POST_PHASE_3_MASTER_ROADMAP.md`.

---

### EL-026 — Phase 3.1 Android Engineering Foundation: Companion Decode Overwrite Protection, Dead File Pruning & Behavioral Navigation/Persistence Suites (`Phase 3.1`)
- **Bug Identifiers & Date:** `N-BUG-42`, `N-BUG-43`, `N-BUG-44`, `QA-PHASE31-NAV`, `QA-PHASE31-PERSIST`, `QA-PHASE31-CI` (2026-12-22)
- **Root Cause & Technical Explanation:**
  1. **Silent Reset Hazard on Corrupted Decoded Companion JSON (`N-BUG-42`):** While `loadEncryptedCompanionStoreChecked` protected against Keystore `DecryptFailed` errors, `hydrateAndMigrateEncryptedCompanionStores` still relied on lossy decoders (`JournalHubEngine.deserializeStoreSnapshot`, `LibraryResourceEngine.deserializeVideoProgressStore`, and unguarded JSON fallbacks across Cloud AI Hub, Manual AI Handoff, and AI Agent Vault) that defaulted malformed decrypted JSON back to empty defaults without inserting the key into `companionStoreDecryptBlockedKeys`—meaning the next edit could overwrite corrupt-but-recoverable SQLite rows.
  2. **Compile/Aggregation Hazard in `performFactoryReset` & Empty `screens` Indexing (`N-BUG-43`, `N-BUG-44`):** `performFactoryReset` previously left `companionResetFailures` undeclared/unaggregated into `totalResetIssues`, `PluginWorkspaceV2Engine.installOrUpdate` risked `.first()` on `stamped.screens` (`firstOrNull()?.id ?: "main"`), and `BootReceiver` needed sanitized exception-type-only `Log.w` reporting during Room-to-DirectBoot fallback.
  3. **Stale Dead Source File & Missing `androidTest` Compile Lane (`QA-PHASE31-CI`):** Dead `ui/components/CloudAiHubDialogContent.kt` lingered in main sources, CI workflows duplicated inline deletion lists instead of a shared prune script, and `.github/workflows/native.yml` did not compile `:app:compileDebugAndroidTestKotlin` as a distinct fast CI gate before `publish-release`.
  4. **Weak Whole-App Navigation Assertions & Missing Process-Death Behavioral Coverage (`QA-PHASE31-NAV`, `QA-PHASE31-PERSIST`):** Matrix instrumentation checks relied heavily on non-empty `"More Options"` presence (`hasText("")`/chrome existence) without verifying exact destination titles, `Back to ` breadcrumbs, `"Insights & Analytics"` vs `"Reflect & Journal"` distinction, or deep-link/hostile-extra safe fallbacks; unit/instrumentation suites also lacked unified Robolectric `SanctuaryAppRoot` + `StateRestorationTester` navigation tests and explicit process-death (`SavedStateHandle` + `AppDatabase.resetInstanceForTesting()`) / interrupted `.pre_import_candidate_` / Direct Boot `.bak` rollback tests.
- **Actual Correction & Safeguards Added:**
  - Deleted dead `CloudAiHubDialogContent.kt`, added `native/scripts/prune_legacy_files.sh`, and wired it + `verify-android-test-compile` (`:app:compileDebugAndroidTestKotlin`) into `.github/workflows/native.yml` and `.github/workflows/cairn-qa-emulator.yml`.
  - Added `decodeStoreSnapshotResult` (`JournalHubEngine.kt`) and `decodeVideoProgressStoreResult` (`LibraryResourceEngine.kt`), updated `hydrateAndMigrateEncryptedCompanionStores` across all 5 encrypted companion stores to record malformed JSON keys in `companionStoreDecryptBlockedKeys`, added sanitized `SanctuaryViewModel.logSanitizedWarning`, fixed `performFactoryReset` `companionResetFailures` aggregation, guarded `PluginWorkspaceV2Engine` `firstOrNull()?.id ?: "main"`, and sanitized `BootReceiver` fallback logging.
  - Annotated `SanctuaryAppRoot` `@VisibleForTesting internal` in `MainActivity.kt`, strengthened assertions in `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt` & `CairnWholeAppChaosReceiversAndAccessibilityInstrumentationTest.kt` (preserving every catalogue `@Test` method name), and added `ErrorHandlingHardeningTest.kt`, `ComposeNavigationAndDeepLinkRobolectricTest.kt`, `PersistenceAndProcessDeathRecoveryRobolectricTest.kt`, plus 2 recovery/mutex `@Test`s in `CairnPersistenceMigrationAndRecoveryInstrumentationTest.kt` (`1,070` unit `@Test`, `87` `androidTest`).
- **Verification Status:** **`PARTIALLY VERIFIED` / `PHASE 3.1 COMPLETE WITH BLOCKERS`** — all Python/Bash static QA scripts, syntax checks, skill checks, test inventory checks, all 4 `--self-test` harnesses, `run-qa.sh --tier 3`, and Web checks passed locally; Kotlin compilation, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, `:app:compileDebugAndroidTestKotlin`, and emulator instrumentation remain blocked in this JDK-less/SDK-less sandbox (`CI_PENDING`).
- **Reusable Prevention Rule:** Treat JSON decode failure on an encrypted companion row identically to Keystore decryption failure—record the key in `companionStoreDecryptBlockedKeys` and emit an overwrite-protection warning instead of hydrating an empty default. Always assert concrete destination titles and back-stack breadcrumbs in navigation tests, never chrome existence alone.
- **Related Incidents:** `N-BUG-33` (`EL-018`), `QA-UI-01` (`EL-004`), `N-BUG-40` (`EL-024`).

---

### EL-027 — Phase 3 Performance Scaling, Accessibility (`fontScale=2.0f`/Reduced Motion), Separable QA Reconciliation Helper & Logcat Block Boundary (`P3-PERF-01`, `P3-A11Y-01`, `P3-QA-01`)
- **Bug Identifiers & Date:** `P3-PERF-01`, `P3-A11Y-01`, `P3-QA-01` (separable helper/test only; bulk auto-close gated), `QA-LOGCAT-STRICTMODE-01` (2026-12-22)
- **Root Cause & Technical Explanation:**
  1. **Quadratic Scaling & Unbounded Cache/Worker Costs (`P3-PERF-01`):** `AnalyticsAndReviewEngine` repeatedly re-scanned event lists inside per-day/per-axis loops (`computeAnalytics`, `computePlannedVsActualExecution`, `computeHabitMoodTrendSeries`, `computeTargetProjections`, `computeUnifiedHeatmap98Days`, `computeRollingStreakRecap`); `SanctuaryRepository` decrypted/re-encrypted journal entries repeatedly without bounded LRU memoization; `InsightsScreen` computed `radar` & `analytics` before active-tab branching; `SettingsScreen` decoded 48dp avatars at full ARGB_8888; `AlarmRingingService` lacked bounded WakeLock acquire timeouts and release-before-acquire hygiene; `AlarmWatchdogWorker` lacked an upper retry cap (`MAX_RETRY_ATTEMPTS = 5`); and `SelfCareHeroApp` StrictMode missed `.detectDiskReads()` while `generate-bug-report.py` lacked `STRICT_MODE` parsing.
  2. **Logcat `FATAL EXCEPTION` Block Boundary Absorbing Adjacent `StrictMode` Line (`QA-LOGCAT-STRICTMODE-01`):** During `generate-bug-report.py --self-test`, `parse_logcat_crashes()` terminated `FATAL EXCEPTION` blocks only on another `"FATAL EXCEPTION"`, PID change, or blank line. When Cairn (`PID 5555`) emitted a `StrictMode` log line right after an `AndroidRuntime` fatal stack trace with the same PID, the `StrictMode` line was swallowed into Bug #5's `CRASH` message and never classified as `STRICT_MODE`.
  3. **Accessibility Hitboxes, Reduced Motion & Font Scale (`P3-A11Y-01`):** Multiple interactive controls used `< 48.dp` click targets across 11 UI files, navigation/segment labels lacked `maxLines = 2`, several `AnimatedVisibility`/breathing animations skipped `style.reducedMotion`, `PinLockScreen`/`AlarmHealthCheckSection`/`ThemeAndSafeguardsPanels` missed semantic `heading()`/`LiveRegionMode.Assertive` or had duplicate icon labels, and recovery messages lacked actionable instructions.
  4. **Separable QA Issue Reconciliation Logic (`P3-QA-01`):** Bulk-closing stale open issues `#63`–`#102` requires explicit owner approval, but `sync-bugs-to-github-issues.js` lacked deterministic helper functions to compute consecutive clean runs across repro lanes (`extractReproLanes`, `computeLaneCleanStreaks`, `evaluateIssueCleanReconciliation`) with `autoCloseResolved = false` by default.
- **Actual Correction & Safeguards Added:**
  - Optimized `AnalyticsAndReviewEngine` via pre-grouped maps/sets, added bounded 1,024-entry SHA-256-keyed journal cipher LRU cache in `SanctuaryRepository`, moved `InsightsScreen` tab memoization inside active tab branches, switched 48dp avatar decoding to `RGB_565`, bounded `AlarmRingingService` WakeLock + `AlarmWatchdogWorker` retry cap (`5`), added `.detectDiskReads()` in `SelfCareHeroApp`, and added `PerformanceScalingAndResourceBudgetTest.kt` (`4` `@Test`s).
  - Applied semantic headings/live-region/recovery copy, `style.reducedMotion` animation guards, `maxLines = 2` truncation protection, and >= 48dp touch targets across `PinLockScreen.kt`, `AppShellChrome.kt`, `CairnDesignKit.kt`, `SanctuaryDepthWidgets.kt`, `TimeBlockingWaveAndDial.kt`, `TodayScreen.kt`, `RewardStoreModal.kt`, `AlarmHealthCheckSection.kt`, `ThemeAndSafeguardsPanels.kt`, `MainActivity.kt`, and 11 interactive component/screen files, with `AccessibilityAndScaleComplianceTest.kt` (`3` `@Test`s at `fontScale = 2.0f` & `reducedMotion = true`).
  - Fixed `parse_logcat_crashes()` in `scripts/quality/generate-bug-report.py` to terminate `FATAL EXCEPTION` accumulation on `"StrictMode policy violation"`, `"ANR in "`, or any differing logcat tag (`nxt_tag != tag`) even within the same PID.
  - Added opt-in clean-streak helper exports (`autoCloseResolved = false` default) to `scripts/quality/sync-bugs-to-github-issues.js` + `scripts/quality/sync-bugs-to-github-issues.test.js` (`5` `node:test` tests wired into `.github/workflows/cairn-qa-emulator.yml`), audited `proguard-rules.pro` for `@Serializable` coverage (0 uncovered classes), and updated `POST_PHASE_3_TASK_REGISTRY.json`.
- **Verification Status:** **`PARTIALLY VERIFIED`** (`FIXED_UNVERIFIED` for Android changes pending JDK 17 + API 26/34/35 CI; Python/Node/Bash static QA, syntax, test inventory, `generate-bug-report.py --self-test`, `node --test`, Web checks, and `run-qa.sh --tier 1` executed locally).
- **Reusable Prevention Rule:** Logcat stack-block parsers must break not only on PID changes and blank lines, but also on logcat tag changes (`nxt_tag != tag`) and distinct fault headers (`FATAL EXCEPTION`, `StrictMode policy violation`, `ANR in `) because multiple Android runtime subsystems (`AndroidRuntime`, `StrictMode`) emit sequentially from the same app PID.
- **Related Incidents:** `EL-024`, `EL-025`, `EL-026`, `POST_PHASE_3_TASK_REGISTRY.json`.

---

### EL-028 — Phase 4 Flagship Experience: Everyday English Speaking & Confident Conversation Studio
- **Identifiers & Date:** `Phase 4` (`Everyday English Speaking & Confident Conversation`), `P3-VOICE-01` (manifest-gated compliance) (2026-12-22)
- **Architectural & Engineering Takeaways:**
  1. **Zero-Friction Integration Without Contract Drift:** Extending `AppState` with a single nullable `@Serializable val englishPracticeStudio: EnglishPracticeStudioState? = null` (sanitized lazily at read/mutation boundaries) and rendering `EnglishPracticeStudioWorkspaceOverlay` inside `MainActivity` + `TodayScreen` + `GrowthHub.LIBRARY` kept Room schema v5 (`5.json`), the 14 `GrowthHub` tabs, the 12 `SanctuaryRoute` entries, and existing Time-Blocking / Recall (`LearnedItem`) / Gamification engines 100% intact.
  2. **Strict Separation of Written Structure Checks vs. Audio Voice Evaluation:** Because `RECORD_AUDIO` remains owner-gated under `P3-VOICE-01` and omitted from `AndroidManifest.xml`, `VoiceCaptureCapabilityInspector` inspects hardware + manifest + runtime permission explicitly (`MANIFEST_GATED` vs `READY`) and never fakes voice capture. Written phrasing diagnostics (`evaluateSpokenDraftText`) are explicitly labeled *"Text Structure & Phrasing Check — offline rule check only (does NOT evaluate spoken voice, accent, or audio pronunciation)"*, while `EnglishTtsController` wraps Android `TextToSpeech` with `0.85x`/`1.0x` rates and `shutdown()` lifecycle cleanup.
  3. **Pure-Kotlin Engine & Evidence-Gated Mastery:** Keeping all 5 curriculum levels, 10 modules, 22 interactive lessons, 10 three-turn conversation scenarios, 16 ported Real-Life Playbook scripts, SM-2 mistake-queue scheduling (`reviewMistakeQueueItem`), low-energy (`<= 2m`) adaptation, and monotonic elapsed-time speaking timer tracking inside pure `EnglishPracticeStudioEngine` + `EnglishFlagshipCurriculumCatalog` enabled fast, deterministic verification (9 unit tests + 2 Robolectric Compose navigation/UI tests) decoupled from platform audio services.
- **Verification Status:** **`PARTIALLY VERIFIED` / `PARTIALLY COMPLETE`** (`108` unit files / `1,093` `@Test`, `0` syntax/static violations locally; JDK 17 Gradle compile/test/Lint and API 26/34/35 emulator instrumentation remain `CI_PENDING` in this JDK-less/SDK-less container).
- **Reusable Prevention Rule:** Never declare or infer pronunciation/voice fluency from rule-based text checks or ungranted hardware capabilities; always surface manifest/permission gating explicitly in UI state, and place new interactive studio workflows on additive nullable `AppState` fields + pure engines so Room schema invariants stay untouched until dedicated migrations are approved.
- **Related Scope:** `P3-VOICE-01`, `GrowthHub.LIBRARY`, `LearnedItem`, `SpacedRepetitionEngine`, `TimeBlockingEngine`.


---

### EL-029 — Phase 4 Master Implementation 2.0: Honest Evidence Gates, Async TTS Race Guard & 6-Level Curriculum Integrity
- **Identifiers & Date:** `Phase 4 2.0` (`Everyday English Speaking & Confident Conversation — Deep Hardening`), `P3-VOICE-01` (2026-12-22)
- **Root Causes & Defects Found in Prior Phase 4 Pass:**
  1. **Fabricated Speaking Duration Fallback (`EnglishPracticeStudioPracticeViews.kt`):** Saving a speaking drill substituted `targetDurationSeconds` (e.g., `60s`) when `elapsedSeconds < 10`, inventing unpracticed speaking minutes.
  2. **Zero-Evidence Lesson Completion & Duplicate Speaking Submissions (`EnglishPracticeStudioEngine.kt` & `SanctuaryViewModelEnglishStudio.kt`):** `completeLessonCascade` allowed marking lessons `completed = true` without attempting an exercise or speaking drill, and `recordSpeakingPracticeCascade` lacked `clientSubmissionId` idempotency against double-taps.
  3. **Async TTS Init-After-Shutdown Race (`EnglishSpeechAndVoiceBridge.kt`):** Calling `shutdown()` before Android `TextToSpeech`'s async `onInit` callback fired allowed late callbacks to overwrite `_availability` back to `READY` and leak the native engine.
  4. **Substring Signal False Positives & Midnight Staleness (`EnglishPracticeStudioEngine.kt` & `EnglishPracticeStudioScreen.kt`):** Unbounded substring matching let `"dislike"` match `"like"`, `remember { DateTimeUtils.todayStr() }` went stale across midnight, `summary = remember(appState, today)` recomputed on unrelated `AppState` changes, and `summary.levelSnapshots.first { ... }` risked `NoSuchElementException`.
  5. **Test-Catalog Contract Mismatch Caught During Inspection:** New assertions initially targeted `l_1_clarify_repeat`, `sampleStrongResponse` on `fill_blank`, and `"everyday_conversation"` before `grep` verification caught the real IDs (`l_1_requests_help`, `acceptedAlternatives`, `"clarity_pacing"`).
- **Actual Correction & Safeguards Added:**
  - Extended `EnglishFlagshipCurriculumCatalog` to **6 levels / 12 modules / 25 lessons / 12 scenarios / 16 playbooks** with Level 6 (`Advanced Communication`), 7 exercise kinds (`choice`, `upgrade`, `open_draft`, `sentence_build`, `fill_blank`, `order_words`, `error_correction`), `by lazy` O(1) caches, and a 3-color DFS DAG validator `validateCurriculumIntegrity()`.
  - Hardened `EnglishPracticeStudioEngine` with apostrophe/quote normalization, word-boundary signal checks, per-type evaluators, real-evidence lesson completion guard, honest `MIN_VALID_SPEAKING_SECONDS = 5` check, `clientSubmissionId` deduplication, bounded lists, `applySelfBaselinePlacement`, `logRealWorldApplicationCascade` (`Applied` -> `Consistent`), and `validateStateInvariants`.
  - Fixed `EnglishTtsController` with an `AtomicBoolean` `isShutdown` guard across `init`, locale setup, utterance callbacks, `speak()`, and `shutdown()`, and added `ON_PAUSE` timer/TTS stops + `ON_RESUME` midnight refresh + `LockedOrCorrupt` ViewModel guards.
  - Upgraded `EnglishPracticeStudioScreen` & `EnglishPracticeStudioPracticeViews` with baseline placement card, 6-level path with safe `.firstOrNull()`, interactive `order_words`/`fill_blank`/`error_correction`/`sentence_build` widgets, evaluated dimension tags, `LiveRegionMode.Polite` banners, rotation-safe scenario outcomes, `conversationalObjective`, and the Real-World Application logger.
  - Expanded `EnglishPracticeStudioEngineTest` (+3 comprehensive test methods -> 12 total) and `EnglishPracticeStudioUiAndNavigationRobolectricTest` (+1 test method -> 3 total).
- **Verification Status:** **`PARTIALLY VERIFIED` / `PARTIALLY COMPLETE`** (local Python/Node/Bash static QA, Kotlin syntax, static quality, and test inventory checks pass; JDK 17 Gradle compile/test/Lint and API 26/34/35 emulator instrumentation remain `CI_PENDING` in this JDK-less/SDK-less container).
- **Reusable Prevention Rule:** Never fall back to target timer durations on premature save, never mark lessons complete without learner evidence (unless explicitly low-energy adapted), always guard async platform service callbacks with an `AtomicBoolean` shutdown flag, and always verify literal catalog IDs/dimension keys against source definitions when authoring tests without a local compiler.
- **Related Incidents:** `EL-028`, `P3-VOICE-01`.

---

### EL-030 — Web Companion `GrowthView` Crash on Partial Nested Arrays (`stateSanitizer.ts`)
- **Identifiers & Date:** `W-BUG-GROWTHVIEW-LEN-01` (2026-12-22)
- **Root Cause & Technical Explanation:** `sanitizeImportedSnapshot` in `src/engines/stateSanitizer.ts` shallow-copied legacy/partial persisted arrays without normalizing required nested arrays (`formCues`, `exercises`, `newPersonalBests`, etc.), causing `TypeError: Cannot read properties of undefined (reading 'length')` in `src/views/GrowthView.tsx`.
- **Actual Correction & Safeguards Added:** Normalized nested arrays inside `src/engines/stateSanitizer.ts` across `roadmapGoals`, `calisthenicsExercises`, `workoutTemplates`, `workoutSessions`, `transformationCycles`, `bookResources`, and `explorationItems`; added defensive `Array.isArray` / `?? []` guards in `src/views/GrowthView.tsx`; and added a regression test in `src/engines/__tests__/stateSanitizer.test.ts` (`69` TS tests total).
- **Verification Status:** **`VERIFIED`** (`compile_applet`, `lint_applet`, `npm test` 69/69, and live Playwright `addInitScript` browser verification with `errors: []`).
- **Reusable Prevention Rule:** Snapshot sanitizers must normalize nested required arrays inside persisted collection items, not only top-level array fields.

---

### EL-031 — Phase 5 Personal Development Ecosystem: Shared Architecture, Epistemic Honesty & `CairnDesignKit` API Verification
- **Identifiers & Date:** `Phase 5` (`Personal Development Ecosystem — Domains A–F`, `TRANSFORMATION_ROADMAP` Phase 5 honest progress + Journal->Practice loop) (2026-12-22)
- **Architectural & Engineering Takeaways:**
  1. **Single Reusable Multi-Domain Learning Core (Zero Schema Drift):** Extended `AppState` with a single nullable `@Serializable val learningEcosystem: LearningEcosystemState? = null` (keeping Room at `v5`, `GrowthHub` at `14`, `SanctuaryRoute` at `12`, and `RECORD_AUDIO` absent from `AndroidManifest.xml`). Reused `EnglishPracticeStudioEngine.normalizeForMatch`, `SpacedRepetitionEngine.calculateSM2`, `GamificationAndRewardEngine`, `TimeBlockingEngine`, and `DateTimeUtils` rather than duplicating engines.
  2. **Epistemic Honesty, Ethical Boundaries & Privacy Separation:** Every one of the 36 lessons across Domains A–F carries an explicit `researchTag` and `researchNote` (zero invented studies/citations/authors). Domain B frames manipulation/coercion awareness strictly as defensive autonomy protection. Domain C cross-links to real Phase 4 English Studio scenario IDs (`sc_everyday_small_talk`, `sc_make_clear_requests`, `sc_express_preferences`, `sc_disagree_respectfully`, `sc_explain_complex_idea`, `sc_join_discussion`) while reading Phase 4 progress read-only so language fluency is never conflated with general interpersonal skill. Domain F enforces an explicit non-clinical disclaimer. Personal reflection notes (`privateReflectionNote`) remain local and are never scored or leaked into mastery metrics.
  3. **Exact Compose Component Signature Check Caught Before CI:** Without a local Kotlin compiler, grepping `CairnDesignKit.kt` and `CairnIcons.kt` caught 6 API mismatches before finalizing (`CairnIcons.Close` -> `CairnIcons.ChevronLeft`, `CairnPrimaryButton`/`CairnSecondaryButton` slot lambdas instead of `label`, `CairnStatPill` required `categoryKey`, `CairnTagBadge` omitting `categoryKey`, `CairnProgressTrack` `indicatorColor`, and `style.border` -> `style.line`), plus a stray parameter in `PersonalDevelopmentScenariosCatalog.kt`.
- **Verification Status:** **`PARTIALLY VERIFIED` / `PARTIALLY COMPLETE`** (local static QA suite, Kotlin syntax check, static quality policy, test inventory validator `110` unit files / `1,114` `@Test` / `13` `androidTest` / `87` `@Test` / `14` TS files / `69` cases, `generate-bug-report.py --self-test`, `node --test` 5/5, `run-qa.sh --tier 1`, and `npm run lint` passed; JDK 17 Gradle compile/test/Lint and Android emulator instrumentation remain `CI_PENDING`).
- **Reusable Prevention Rule:** When authoring Jetpack Compose screens in a JDK-less container, always verify exact composable parameter signatures, icon names, and style-token fields directly via `grep`/`view_file` against `CairnDesignKit.kt` and `CairnIcons.kt` before closing the turn.
- **Related Incidents:** `EL-028`, `EL-029`, `P3-VOICE-01`.

---

### EL-032 — Phase 5 Ultimate Upgrade: Split Assessment Engine, Versioned History Preservation, O(1) Catalog Indexes & Honest Multi-Facet Evidence
- **Identifiers & Date:** `Phase 5 Ultimate Upgrade` (`Personal Development Intelligence & Learning Ecosystem — Domains A–F`) (2026-12-22)
- **Concrete Defects & Gaps Found in Previous Phase 5 Implementation:**
  1. **Overwritten Completion & Attempt History (`Models.kt`, `PersonalDevelopmentEcosystemEngine.kt`):** Retries and lesson `contentVersion` updates overwrote `contentVersion`, `exerciseCorrect`, and `exerciseSelectedText` without archiving historical completion versions or recording append-only attempt logs.
  2. **Monolithic Exercise Evaluator & Missing Structured Feedback:** A single `when` block graded all exercise kinds without structured 5-part rubric feedback (`understoodCorrectly`, `whatWasMissing`, `whyItMatters`, `alternativeExplanation`, `howToImprove`) or dedicated argument-evaluation / multi-step evaluators.
  3. **Repeated O(N) Catalog Filtering:** `lessonsForDomain`, `lessonsForModule`, `scenariosForDomain`, and `computeCompetencySnapshots` re-scanned full lists on every call instead of using `by lazy` pre-grouped maps.
  4. **Stale Preview-vs-Live Divergence (`SanctuaryViewModelPersonalDev.kt`):** `submitPersonalDevExercise` and `advancePersonalDevScenario` evaluated against a pre-mutation snapshot before re-evaluating inside `updateState`, risking contradictory return values when vault locks or duplicate keys changed concurrently.
  5. **Empty Stat Pill Label & Missing UI Affordances (`PersonalDevelopmentPracticeViews.kt`, `PersonalDevelopmentEcosystemScreen.kt`):** `CairnStatPill(label = "", value = comp.evidenceStage, ...)` rendered an empty label; recommendations lacked a Dismiss/Restore flow; Path tab did not label `Optional` vs `Core` lessons or unmet prerequisites; Review tab collapsed competency uncertainty into one badge without multi-facet evidence flags.
  6. **Curriculum Depth Gaps:** Missing dedicated lessons on working memory/cognitive load, conditioning & dual-process limits, gaslighting as a repeated pattern, conflicts of interest/framing, nonverbal caveats (explicitly rejecting mind-reading claims), audience adaptation, long-term maintenance, habit-formula limits, argument structure/source verification, forecasting/belief revision, communicating emotional needs, and non-clinical limits of brain hacks.
- **Actual Correction & Safeguards Added:**
  - Upgraded `Models.kt` backward-compatibly (`LearningCrossDomainLink`, `isOptional`, `sourceValidationStatus`, `rubricCriteria`/`argumentPremises`/`multiStepPrompts`, scenario `learningObjective`/`relevantInformation`/`decisionOpportunity`/`evaluationCriteria`/`transferableLesson`, `LearningCompletionSnapshot`, `LearningAssessmentAttempt`, `completedContentVersion`, `archivedCompletionHistory`, `assessmentHistory`, `dismissedRecommendationIds`).
  - Expanded `PersonalDevelopmentCurriculumCatalog.kt` from 36 → **48 deep lessons** (8/domain: 42 core + 6 optional enrichments), added acyclic `crossDomainLinks` with educational reasons, added **`by lazy` O(1) index caches**, and hardened `validateCurriculumIntegrity()`. Enriched all 12 scenarios in `PersonalDevelopmentScenariosCatalog.kt`.
  - Split assessment logic into `PersonalDevelopmentAssessmentEngine.kt` with dedicated per-type evaluators (`OpenReflectionHandler`, `ChoiceOptionEvaluator`, `ScenarioAnalysisEvaluator`, `ArgumentEvaluationEvaluator`, `ReasoningRewriteEvaluator`, `MultiStepExerciseEvaluator`), honest deterministic rubric labeling, and bounded append-only history helpers.
  - Upgraded `PersonalDevelopmentEcosystemEngine.kt`, `SanctuaryViewModelPersonalDev.kt`, `PersonalDevelopmentEcosystemScreen.kt`, and `PersonalDevelopmentPracticeViews.kt` (fixing empty `CairnStatPill` label -> `"Evidence"`, adding Dismiss/Restore, Optional/Core badges, unmet prerequisite names, 5-part rubric feedback, version preservation notes, scenario objectives/transferable lessons, and multi-facet competency breakdown).
  - Extended `native/scripts/check_static_quality.py` with `check_phase5_curriculum()` verifying unique Phase 5 IDs, Domain F `nonClinicalDisclaimer`, valid `researchTag` values, and real Phase 4 English scenario references.
  - Expanded `PersonalDevelopmentEcosystemEngineTest.kt` (+5 tests -> 19 total) and `PersonalDevelopmentEcosystemUiRobolectricTest.kt` (+1 test -> 4 total).
- **Verification Status:** **`PARTIALLY VERIFIED` / `PARTIALLY COMPLETE`** (local Python/Node/Bash static QA, Kotlin syntax, static quality + Phase 5 curriculum validator, test inventory validator, and web lint pass; JDK 17 Gradle compile/test/Lint and Android emulator instrumentation remain `CI_PENDING` in this JDK-less/SDK-less container).
- **Reusable Prevention Rule:** Never overwrite historical learner completion/attempt state on retries or content updates; keep exercise evaluators modular and honest about deterministic vs AI grading; return live-evaluated outcomes from state mutation blocks rather than stale pre-mutation snapshots; and never render empty labels inside stat pills or collapse multi-facet evidence uncertainty into one misleading score.
- **Related Incidents:** `EL-029`, `EL-031`, `P3-VOICE-01`.

---

### EL-027 (2026-12-22) — Stale Unlock Callback, Pre-Unmount PIN Clear & Accessibility Copy Drift (`QA-RUN26-API34-LOCK-SYNC`)
- **Bug ID & Date:** `QA-RUN26-API34-LOCK-SYNC` (`#74`) — 2026-12-22.
- **Root Cause & Technical Explanation:** Three interacting issues affected the PIN unlock flow: (1) `PinLockScreen.kt` invoked stale raw `onUnlocked()` inside biometric `onSuccess` instead of `currentOnUnlocked()` (`rememberUpdatedState`); (2) the verified-PIN path reset `pinInput = ""` immediately before calling `currentOnUnlocked()`, triggering an unnecessary pre-unmount recomposition of `"PIN entry 0 of 4 digits"`; and (3) `P3-A11Y-01` updated the wrong-PIN error string to `"Incorrect PIN. Re-enter your 4-digit PIN."` without updating stale `"Incorrect PIN. Try again."` assertions in `ComposeScreensAndAccessibilityRobolectricTest.kt` and `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt`.
- **Why Previous Safeguards Failed:** Local container lacks JDK 17 + Android SDK, so copy-only edits during accessibility hardening were not re-executed against Robolectric or instrumentation tests.
- **Actual Correction:** Switched biometric `onSuccess` to `currentOnUnlocked()`, moved `pinInput = ""` cleanup into `DisposableEffect(Unit) { onDispose { pinInput = "" } }`, and aligned both Robolectric and instrumentation wrong-PIN assertions to match the updated accessibility copy.
- **Verification Status:** **`PARTIALLY VERIFIED`** (local `check_kotlin_syntax.py` and `check_static_quality.py` pass; JDK 17 Gradle & API 34/35 emulator instrumentation remain `CI_PENDING`).
- **Reusable Prevention Rule:** Always invoke `rememberUpdatedState` callbacks across async/biometric boundaries, defer secret state clearing to `onDispose` rather than mutating Compose state before an unmount callback, and grep all unit/instrumentation tests whenever changing user-facing error copy.
- **Related Incidents:** `EL-020`, `EL-021`, `EL-023`, `EL-025`.

---

### EL-033 — Feature Completion & UX/UI Reconstruction: 5-Destination IA, Money Scope Isolation & Honest First-Launch Defaults
- **Identifiers & Date:** `Phase: Feature Completion & UX/UI Reconstruction` (2026-12-22)
- **Root Causes & Defects Resolved:**
  1. **Personal vs. Business Cash Contamination (`MoneyPillarEngine.kt`, `src/engines/moneyPillarEngine.ts`, `MoneyPillarScreen.kt`):** `buildOverviewSummary` combined or misattributed `ALL` scope / business cash when estimating personal runway and savings rate. Fixed on both Native Kotlin and Web TypeScript to compute `runwayMonthsEstimate` and `actualSavingsRatePercent` **strictly from `PERSONAL` scope**, while surfacing `personalPrimaryCashMinor`, `businessPrimaryCashMinor`, `businessPrimaryNetMinor`, and explicit UI disclosure.
  2. **Self-Rated Opportunity Validation Without Observed Evidence (`MoneyPillarEngine.kt`, `src/engines/moneyPillarEngine.ts`):** `scoreOpportunity` classified high self-rated opportunities as `"Strong Candidate"` even with empty `evidenceNote`. Fixed on both platforms to require `evidenceNote.trim().length >= 10` before promoting above `"Unvalidated / Self-Rated"`.
  3. **Forced Niche Defaults & Sample Cartoon Videos (`MoneyPillarModels.kt`, `SanctuaryViewModelWholeLife.kt`, `WholeLifeDomainsAtlas.tsx`, `PinSecurityAndBackupEngine.kt`):** Default `activePathwayId` and Whole-Life Money block scheduling hardcoded `"prog_editing_90d"`; `SeedDataFactory` forced faith/prayer/medication defaults on all new users and shipped 7 `gtv-videos-bucket/sample/*.mp4` cartoon URLs. Changed pathway default to blank `""` (preserving existing saved selections), wired Whole-Life Money scheduling to the user's selected `activePathwayId` (nullable when unset), converted faith/medication packs into explicit opt-in starter templates in `YouHubScreen`, and replaced sample MP4 URLs with honest blank placeholders.
  4. **Hidden Discoverability & Navigation Mismatch (`TodayNavigationEngine.kt`, `SanctuaryViewModel.kt`, `AppShellChrome.kt`, `MainActivity.kt`, `LearnHubScreen.kt`, `VaultHubScreen.kt`, `YouHubScreen.kt`, `MoneyPillarScreen.kt`):** Buried core ecosystems inside stacked Today promo cards and a 7-tab horizontal `LazyRow` inside Money, while bottom navigation had a 4-tab Reflect/Insights mismatch. Rebuilt primary navigation into 5 equal-width destinations (**Today · Plan · Learn · Vault · You**) reusing existing ViewModels/engines with zero duplicate data owners, promoted Personal Development (with honest evidence-method disclosure & `.firstOrNull()` guard) into **Learn**, and replaced Money's 7-tab `LazyRow` with 4 visible top-level sections (`Overview`, `Ledger`, `Ventures`, `Learn & Tools`) plus in-section switchers.
- **Verification Status:** **`PARTIALLY VERIFIED`** (Web `bun install --frozen-lockfile`, `bun run lint`, `bun run test` `92/92`, `bun run build`, `check_kotlin_syntax.py` `347` files, `check_static_quality.py` `0` violations, `validate-test-inventory.py` `116` unit / `1,162` `@Test` / `13` androidTest / `87` `@Test` / `18` TS / `92` cases, `verify_agent_skills.py`, and `run-qa.sh --tier 3` runnable checks PASS; JDK 17 Gradle compile, `testDebugUnitTest`, `lintDebug`, `assembleDebug`, and Android instrumentation/emulator screenshots remain **`BLOCKED / NOT VERIFIED LOCALLY`** because JDK 17, Android SDK, `adb`, and `/dev/kvm` are absent in this container).
- **Reusable Prevention Rule:** Never blend Business and Personal ledger cash into personal runway/savings metrics; never classify self-rated scores as validated without observed evidence; keep first-launch seed data neutral with opt-in domain templates; and never hardcode one optional pathway ID as a global fallback across unrelated schedulers.
- **Related Incidents:** `P-02`, `P3-CONTENT-01`, `EL-002`, `EL-032`.

