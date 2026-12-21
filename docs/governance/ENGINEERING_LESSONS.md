# Cairn — Permanent Governance Engineering Lessons

**Purpose:** Permanent institutional memory of failures, root causes, broken test patterns, and architectural traps across Cairn.  
**Relationship to Pre-Existing Knowledge Base:** [`docs/engineering/ENGINEERING_LESSONS.md`](../engineering/ENGINEERING_LESSONS.md) holds the detailed 11-point technical post-mortems `EL-001` through `EL-012` (referenced by `AGENTS.md`) and **remains intact**. This governance register synthesizes those verified lessons alongside Phase 0–2.5 architectural & testing lessons so future sessions never repeat the same mistakes.

---

## 1. Core Verified Lessons (`EL-001`–`EL-012` Synthesized + Phase 0–2.5 Lessons)

### `GL-001` (From `EL-004`, `EL-010`, `EL-012`, Phase 0): Never Confuse Static Checks, Self-Tests, or Script Exit Codes with Android Verification
- **What Happened:** CI Run `#10` (`c087a38`) failed `:app:compileDebugKotlin` (`N-BUG-11`, `N-BUG-12`), CI Run `#13` (`cca1ef6`) failed `:app:compileDebugAndroidTestKotlin` (`N-BUG-19`..`N-BUG-21`), and earlier `generate-bug-report.py` reported `CLEAN` when 0 JUnit XML files existed (`B-015`). Meanwhile, `86/1,034` (`8.3%`) JVM tests read raw `.kt`/`AndroidManifest.xml` source text via `.readText()`, and `verify_uiautomator_screen.py` only ran `--self-test` against synthetic XML fixtures (`TEST_TRUST_AUDIT.md`).
- **Root Cause:** Treating regex/brace Python scanners (`check_kotlin_syntax.py`), missing-output `0 failures` reports, and synthetic fixtures as substitutes for real `kotlinc`, Compose runtime rendering, and real `uiautomator dump` XML.
- **Why Previous Safeguards Failed:** Absence of local JDK 17 / Android SDK / KVM led agents and scripts to mistake Tier-1 static green checks for runtime health.
- **Generalizable Failure Pattern:** **Placebo Verification Theater** (counting source-text scans, silent `ifPresent` skips, `hasText("")` assertions, or `runCatching { ... assertTrue(true) }` as test coverage).
- **Other Locations Where Pattern Exists:** `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt` (`*IfPresent`, `hasText("")`), `CairnAggressiveEmulatorChaosInstrumentationTest.kt` (silent skips, missing seeded-data checks), `CairnEndToEndJourneysInstrumentationTest.kt` (encoding `P-02`), `39` JVM test files reading `.kt` source text.
- **Corrective Principle:** Always separate **Static/Syntax** vs **Pure-Engine Unit Tests** vs **Kotlin Compilation** vs **Real Android Instrumentation/Emulator/Device Verification**. Ban source-text assertions from behavioral test counts, fail loudly on missing test outputs (`--require-tests`), and require explicit destination & process-death (`am kill`) assertions.
- **Verification Evidence:** Documented in `docs/quality/PHASE_0_BASELINE.md` & `TEST_TRUST_AUDIT.md`; `generate-bug-report.py --require-tests` verified on failure fixtures (`EL-004`).

### `GL-002` (From Phase 2.5 Audit): Inspect Actual Codebase LOC & Inbound Imports Before Classifying or Pruning Subsystems
- **What Happened:** Earlier Phase 1/2 documents dismissed `Fieldbook` and `Life Atlas` as minor duplicate notes wrappers and assumed `plugins/` (`17.3k` LOC) could be quickly quarantined.
- **Root Cause:** Estimating subsystem coupling from screen labels instead of auditing full package dependencies and line counts.
- **Actual Codebase Reality (`VERIFIED`):**
  - `Fieldbook` (`8,807` LOC) + `Life Atlas` (`3,598` LOC) = **`12,405` LOC** deeply wired into `TodayScreen.kt`, `TimeBlocking*` (`linkedEntityType == "fieldbook"`), and `ReflectScreen.kt`.
  - `plugins/` (`17,260` LOC engine + `11,340` LOC UI/VM = **`28,600` LOC**) is imported by **`25` external files**, including `Theme.kt` and `ThemePresets.kt` (`PluginThemePack`, `PluginFontPack`).
  - `SanctuaryRepository.kt:160-280` dual-writes `state_vault.fullStateJson` alongside 12 normalized Room tables and `companion_stores`.
- **Corrective Principle:** Before recommending deletion, quarantine, or merger of any subsystem in Cairn, audit **every inbound import**, **every persistence key/table**, and **actual LOC/usage** in live source files.
- **Regression Protection:** Phase 3 Stage 1 explicitly extracts `:core:designsystem` before any `plugins/` removal and runs `MigrationTestHelper` against a real Room `5.json` fixture before retiring `state_vault`.

### `GL-003` (From `EL-002`, `EL-003`, `EL-009`, Phase 0): Repo-Wide Pattern Sweeps & Static Rules Must Accompany Bug Fixes
- **What Happened:** Fixing one `.first()` call left a sibling `.first()` crash at `ReflectScreen.kt:1831` (`B-017`); fixing `N-BUG-08` raw timestamp IDs in 3 ViewModels left **56 siblings** across 13 files (`N-BUG-10`). `PHASE_0_BASELINE.md` still shows **`11` empty catch blocks** (`9` bare empty in `alarms/` & `BootReceiver.kt`) and **`111` `.first()`/`.last()` calls** across main Kotlin.
- **Root Cause:** Patching only the single reported stack-trace line without grepping the entire codebase for identical anti-patterns or enforcing a static rule.
- **Corrective Principle:** Every bug fix requires searching the entire codebase for the same pattern (`AGENTS.md` §0 Scope rule), fixing all unsafe siblings together, and adding a targeted rule in `scripts/quality/` where feasible.
- **Verification Evidence:** `N-BUG-10` static rule #6 (`RAW_TIMESTAMP_ID_RE`) active in `native/scripts/check_static_quality.py`; `11` empty catches & `111` `.first()`/`.last()` logged in `VERIFICATION_EVIDENCE.md` for Stage 0/1 audit.

### `GL-004` (From `EL-011`): Numeric Boundaries (`NaN`, `Infinity`, Div-by-Zero, Overflow) Must Fail Safe Before `.roundToInt()` or Persistence
- **What Happened:** `Double.NaN.coerceIn(0.0, 1.0)` returns `NaN`, crashing Kotlin `.roundToInt()` (`Sm2SpacedRepetitionEngine.kt`, `AnalyticsAndReviewEngine.kt`, `WellnessAndNutritionEngine.kt`, `GrowthScienceEngine.kt`) and corrupting Web `localStorage` (`"NaN-NaN-NaN"`).
- **Corrective Principle:** Guard every division and `.roundToInt()` / state serialization path with explicit `isFinite()` (`Number.isFinite()`), positive denominators, and bounded intervals (`1..3650` days for SM-2).

### `GL-005` (From `EL-001`, `EL-006`, `EL-008`, `EL-009`): State Transitions, Undo, and Security Parsers Must Never Rely on Positional Indices or Lossy Nulls
- **What Happened:** Switching AI providers leaked stale `customServerModel` IDs (`EL-001`); Web AI Undo used `timeBlocks.length - 1` (`W-BUG-12`), deleting unrelated user blocks; `DirectBootLoadResult` callers used lossy `null` collapse (`N-006`); `OpenRouterOAuthHelper` allowed duplicate query params (`N-004`).
- **Corrective Principle:** Match Undo strictly by immutable entity ID; sanitize dependent state fields on selector transitions *and* execution boundaries; return typed sealed results (`Valid` / `Empty` / `Corrupt`) from storage loaders instead of swallowing corruption as `null`.

### `GL-006` (From `EL-007`, Phase 2.5): External Launchers, Overlays & Android API 34+ Permissions Require Explicit Graceful Fallbacks
- **What Happened:** 20 Android `ActivityResultLauncher.launch(...)` sites lacked `ActivityNotFoundException`/`SecurityException` handling (`EL-003`); Web dialogs missed `Escape` dismissal (`EL-007`); future Voice recording (`OD-11`) introduces `RECORD_AUDIO` and API 34+ `FOREGROUND_SERVICE_MICROPHONE` rules (`developer.android.com`, `2026-12-21`).
- **Corrective Principle:** Wrap every external intent/launcher in `runCatching` with visible user feedback, keep foreground recording strictly opt-in with timer fallback when denied, and never allow missing OEM components (`DocumentsUI`, `SpeechRecognizer`, `BiometricPrompt`) to crash primary flows.

### `GL-007` (From `EL-004`, `EL-005`): Shell Portability, Runner Concurrency, and APK Signing Must Be Treated as Build Correctness Code
- **What Happened:** `android-emulator-runner@v2` executes inline scripts under `/usr/bin/sh` (`dash`), breaking bashisms like `${PIPESTATUS[0]}` (`B-016`); `build.gradle.kts` falls back to `debug-only.keystore` if release env vars are missing, creating a sideload upgrade incompatibility risk (`OD-07`).
- **Corrective Principle:** Verify every CI inline shell block with `/bin/sh -n`, pair `build-app-apk` separately from `build-test-apk` (`QA-CI-01`), and enforce deterministic release keystore validation before distributing sideloaded APKs (`TD-02`).

---

## 2. Detailed Lesson Index Reference
For line-by-line historical fixes `EL-001` through `EL-012`, inspect [`docs/engineering/ENGINEERING_LESSONS.md`](../engineering/ENGINEERING_LESSONS.md).
