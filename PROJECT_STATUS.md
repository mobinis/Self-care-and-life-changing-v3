# Cairn (BloomQuest) — Project Status & Durable Repository Memory

**Project Name:** Cairn (formerly BloomQuest / Self-Care Hero)  
**Current Release Version:** v3.5.0  
**Android Identity:** `io.github.mobinis.cairn` (Gradle namespace `com.selfcarehero.nativeapp`, `versionCode = 36`, targetSdk 36, minSdk 26)  
**Web & PWA Architecture:** React 19 / TypeScript / Vite / Tailwind CSS v4 (`Ink & Ember` palette)  
**Native Android Architecture:** Pure Kotlin & Jetpack Compose in `native/` (Zero WebView, Zero Cordova/Capacitor in native builds)  
**Database & Vault Versions:** Room `AppDatabase` v4, Portable JSON Vault `STORAGE_VERSION = 25`, Plugin Storage `cairn_plugins_v1`  
**Active Milestone:** Plugin Platform Phases 0–8 Complete on Web & Disk (`Host Contributions + Declarative Appearance & Media Packs + Full Parity & 19-Section Fresh-AI Export`)  
**Current Active Task:** Milestone 24 Partial Verification Complete in Sandbox (`208/208` Pure-Kotlin JVM Tests PASS) — Full AGP/Android SDK 36 Gradle, Robolectric (`10` suites), Signed APK & Physical Phone QA Gated on External `>= 8 GiB` CI  
**Date of Record:** 2026-12-11  
**Design Authority:** Ink & Ember (`#F6F5F2` paper, `#151515` ink, `#E4572E` ember; zero-pill discipline, 48dp minimum touch targets)  

---

## 1. Executive Summary

Cairn is a privacy-first, offline behavioral companion uniting habit automaticity, structured time-blocking, calisthenics progression, emotional resilience, spaced repetition, reflective journaling, and an isolated declarative plugin platform into a single cohesive architecture.

All core operational systems, Time Blocking Slices 1 & 2, Native Ink & Ember UI Overhaul (Areas 1–3), and Plugin Transformation Phases 0 through 8 (including Drag & Drop + Outline parity, 15-entry version history, crash recovery, Multi-Screen Route Manager, Tier-2 hubs, Tier-3 Safe Host Contributions & Command Broker, Tier-4 Declarative Appearance & Media Extensions, Dark Mode WCAG AA + `2.0x` Scaling + Reduced Motion persistence, and 19-Section Fresh-AI Context Export) are **COMPLETE on Web & `JVM_VERIFIED` (`208/208` pure-Kotlin tests across `23` suites via OpenJDK 17 + `kotlinc 2.0.21`) / `COMPLETE_ON_DISK` (Compose UI) on Native**. Web unit/parity suites pass **`375/375` across `50` suites (`52` test files)**, the asset reality audit passes **`23/23`**, and the alarm safety lock is **`7/7`**. Full AGP/KSP/Android SDK 36 Gradle builds (`10` Android/Room/Robolectric/`BuildConfig` suites, Compose UI compilation, lint, APK signing) and physical phone QA remain **`BLOCKED` / `CI GATED`** because this `4,096 MiB / 0 swap` RAM-overlay container cannot provision external `>= 8 GiB` VMs or survive full AGP/KSP without OOM (`[D-001]`).

---

## 2. Comprehensive Inventory: Steps & Phases Already Done

### A. Core Architecture & Evidence-Based Engines (Milestones 1–14 & BQ-024)
- [x] **Habit Automaticity Engine**: Implemented Lally et al. (2010) asymptotic curve $A(d) = 1 - e^{-d/22}$ (~95% near 66 days) with single-miss resilience (`src/utils/habitAutomaticity.ts`, `native/.../domain/HabitAutomaticityAndCbtEngine.kt`).
- [x] **Implementation Intentions**: Gollwitzer & Sheeran (2006) explicit `If [Anchor Cue] -> Then [Action]` formatting across habits and time blocks.
- [x] **CBT Cognitive Distortion Classifiers**: Beck (1976) & Burns (1980) 8 offline local regex classifiers (All-or-Nothing, Catastrophizing, Overgeneralization, Shoulds, Mind Reading, Mental Filtering, Emotional Reasoning, Personalization) (`src/utils/cbtReframeEngine.ts`).
- [x] **Affect Labeling**: Lieberman et al. (2007) one-tap affect chips activating RVLPFC down-regulation within seconds.
- [x] **Restorative Breaks & Ultradian Rhythms**: Kleitman (1963) & Ariga & Lleras (2011) scaled recovery recommendations proportional to sprint duration (2m breath, 5m posture check, 15m physical reset, 20m non-screen recovery).
- [x] **SDT 4-Pillar Zero-Baseline Radar**: Deci & Ryan (2000) self-determination theory radar weighted by active pillar coverage; unlogged pillars score 0 without artificial inflation (`src/utils/pillarBalanceEngine.ts`).
- [x] **Spaced Repetition (SM-2)**: Active recall deck, supermemo SM-2 interval progression, Feynman technique review.
- [x] **Offline Procedural Audio Engine**: Web Audio API synthesizer for focus chimes and timer bells without external binary audio files.
- [x] **Data Safeguards Hub**: 10-slot local snapshot vault, pre-restore side-by-side diff comparison, verified export/import.

### B. Ink & Ember Design Cohesion
- [x] **Zero Legacy Tokens**: All 132 modules in `src/` migrated to semantic tokens (`--surface`, `--surface-raised`, `--surface-sunken`, `--line`, `--text`, `--text-2`, `--ok`, `--warn`, `--danger`, `--ember`).
- [x] **Zero-Pill Discipline**: Removed all `rounded-full` pill badges and chips in favor of `rounded-lg` and `rounded-2xl` flat card containers.
- [x] **Icon Standardization**: Replaced all decorative AI sparkle icons with purposeful Lucide/semantic glyphs (`Target`, `Compass`, `Flame`, `BookOpen`).
- [x] **Touch Targets**: Strictly enforced >= 48dp interactive touch target areas across all mobile views and plugin slots.

### C. Time Blocking Overhaul (Slices 1 & 2)
- [x] **Now / Plan / Review Architecture**: Clear three-layer day structure separating current focus, upcoming scheduled commitments, and past-block review.
- [x] **Energy Wave & Horizon Timeline**: Day timeline visually reflecting circadian energy peaks and troughs without overlapping blocks or microscopic labels.
- [x] **Radial Dial & Focus Arc**: Interactive visual dial for focal block countdown with accessible card/list alternative for screen readers.
- [x] **Work / Rest Timer**: Built-in sprint timer with pause, resume, finish, and recovery break prompts.
- [x] **Planned vs. Actual Tracking**: Distinct measurement of planned duration versus actual time spent; overlap math and backlog assignment.
- [x] **Past-Time Logging (Slice 2)**: Exact vs. approximate past-time logging, immutable planned block links, edit history ledger, and orphan block reconciliation.
- [x] **Interruption & Friction Tracking**: Capture friction causes, unexpected interruptions, and next small adjustments.
- [x] **Process-Death & Offline Safety**: In-memory state surviving backgrounding, local persistence in AppState v25, zero network dependencies.

### D. Declarative Offline Plugin Platform (Phases 1–4)
- [x] **Phase 1: Protected Boundaries & Security Inventory**:
  - Established deny-by-default capability catalog (`plugin.metadata`, `plugin.storage`, `plugin.themeTokens`, `plugin.localComputation`).
  - Audited 21 protected native files (Room `AppDatabase` v4, Direct Boot, `AlarmManager`, `HardAlarmActivity`, `AlarmRingingService`, notification channels, Keystore, PIN security).
  - Enforced zero raw access to Room, Vault, alarms, network, reflection, or shell commands.
- [x] **Phase 2 (2a–2f): Core Engine, Dual Validator & Conformance Runner**:
  - `PluginArchiveValidator`: Strict ZIP central-directory & filesystem traversal, symlink (`SYMLINK_PROHIBITED`), special file (`FIFO`/`CHR`/`BLK`/`SOCK`), duplicate path, and compression bomb (>25x) rejection.
  - S2 & Native v1 Dual Package Normalizer: Supports both S2 layout (`manifest.json`, `graph/*.json`, `checksums.sha256`) and Native v1 layout (`manifest.json`, `document.json`, `SHA256SUMS.json`).
  - `PluginCapabilityBroker`: Deny-by-default authorization before staging, rendering, or action execution.
  - `IsolatedPluginStore`: Private JSON file storage under `cairn_plugins_v1/state/<pluginId>__<instId>.json`.
  - Orphan Data Lifecycle: Preservation of orphaned records upon uninstall, with validated `Re-link Plugin`, `Export JSON`, and confirmed `Delete Data`.
  - `PluginSlotRenderer` & Screen State Machine: Shared states (`UNINITIALIZED`, `LOADING`, `READY`, `EMPTY`, `VALIDATION_ERROR`, `STORAGE_QUOTA_REACHED`, `DISABLED`, `QUARANTINED`, `REMOVED`).
  - `PluginLifecycleManager`: Clean transitions (`DISCOVERED`, `VALIDATED`, `STAGED`, `INSTALLED`, `ENABLED`, `DISABLED`, `QUARANTINED`, `REMOVED`, `UNINSTALLED`), transactional activation with smoke tests, rollback snapshots, and repeated-crash auto-quarantine.
  - `PluginTestRunner`: Offline deterministic executor for `tests/*.json` conformance fixtures.
- [x] **Phase 3a: Export Context Generator (S9.1–S9.5, S9.7)**:
  - Generates `cairn-ai-context_v3.5.0_<YYYY-MM-DD>.md` for clean offline AI prompting.
  - Includes live capability catalog, availability table, validation rules, working example, and automated redaction self-test.
- [x] **Phase 3b: Import AI Draft (S9.6)**:
  - Supports loading `.bloomdraft.json` or pasted text into builder or staging.
  - Pre-checksum validation, strict file count checks, automatic `local_unsigned_dev` stamping, capability summary, and `Copy errors` diagnostic.
- [x] **Phase 3c: Visual Drag-and-Drop & Accessible Outline Builder v1 (S8/S9)**:
  - Authoritative draft model (`PluginVisualBuilderContracts.kt`).
  - Section container nesting (`container`) with pre-commit drop and connection guardrails.
  - Dual-mode parity: Visual Canvas (Drag-and-Drop) and Accessible Outline / List with full add/reorder/nest/wrap/delete actions.
  - Schema-driven property form inspector, live 12-metric compatibility checker, and 10-gate pre-export verification pipeline.
  - `SavedStateHandle` + disk recovery preserving incomplete or invalid local drafts through process death.
- [x] **Phase 4 (4a–4d): Tier 2 Multi-Screen Local-Domain Big Hubs**:
  - *Phase 4a Runtime Schema*: Multi-screen internal routing (`routeId`, `routeStack`, `routeArgs`, back navigation bar) inside `approved.plugin.detail`; Tier-2 quota caps (2 MiB state / 5,000 records per collection / 64 package files / 250 nodes / 320 edges / 64 variables / 12,000 char payload); offline local search engine (`SEARCH_BAR`); `[[WikiLink]]` backlink indexer and dangling note creator (`WIKILINK_INDEX`); bounded 1–30 min in-memory UI countdown (`TIMER_COUNTDOWN`) with zero system alarms; 9-step deterministic non-AI note distiller (`DISTILL_NOTE`) with explicit non-AI notice; `localAiAssist` set to `UNAVAILABLE_NEEDS_DECISION`.
  - *Phase 4b Psycho-Cybernetics (`org.cairn.psycho-cybernetics`)*: Bundled reference hub featuring Self-Image Belief Audit, Theater of the Mind (4-step guided rehearsal with 5m countdown), Success Log & Course-Correction loop, full S10 test fixtures, and verified `.bloomplugin` binary.
  - *Phase 4c Second Brain Notes (`org.cairn.second-brain`)*: Bundled reference hub featuring Daily Scratchpad, Atomic Notes (PARA tags + `[[WikiLinks]]`), dangling note instantiation, 9-step rule distiller, offline local search, and verified `.bloomplugin` binary.
  - *Phase 4d Journal Hub (`org.cairn.journal-hub`)*: Bundled reference hub featuring multi-screen chronological entry feed, structured reflection templates, user-authored mood labels, drafts/tags/favorites, search, reflection prompts, privacy guide, and verified `.bloomplugin` binary.
  - *Builder Tier-2 Upgrades*: Draft tier selector (Tier 1 vs Tier 2), 5 new palette blocks under "Tier-2 Hubs", 3 starter templates, and 10-gate export verification honoring Tier-2 quotas.
  - *Sample Bundles & Published Specs*: Deterministic ZIP packages generated in `native/assets/sample_plugins/`, `public/assets/sample_plugins/`, `samples/plugins/`, unpacked folders in `samples/plugins/`, and all 15 files in `docs/plugin-context/` regenerated.

---

## 3. Comprehensive Inventory: Steps & Phases Left to Do

### E. Phases 5–8: Host Extension Surfaces, Appearance Packs & Full Parity (`COMPLETE` Web / `COMPLETE_ON_DISK` Native)
- [x] **Phase 5: Multi-Screen Route Manager & Tier-2 Visual Builder Tools** (`docs/PHASE_5_REPORT.md`):
  - Route manager inside editor (`routes` array, screen switcher, safe route removal), `navigate_route` configurator, bounded `timer_countdown` (`1–30m` + non-alarm chime hook), `search_bar` debounce/reset, 9-step deterministic `distill_note` with explicit `"Deterministic Non-AI Extraction"` notice, and `wikilink_index`.
- [x] **Phase 6: Safe Host Contributions, Redacted Projections & Confirmed Command Broker** (`docs/PHASE_6_REPORT.md`):
  - `TodaySummaryProjection` and `TimeBlockSummaryProjection` with safe `{{host.*}}` interpolation and strict zero-leak guarantees for Room, Vault, PIN, Keystore, alarms, or personal notes.
  - All 8 error-isolated host integration slots (`home.card`, `quick.action`, `growth.hub`, `systems.specialist_hub`, `insights.tool`, `time_block.companion`, `settings.section`, `search.provider`), federated local search, and slot-scoped `HostCommandBroker` (`3/60s` rate limit, explicit Approve/Decline UI).
- [x] **Phase 7: Declarative Appearance, Motion, Non-Alarm Audio & Watch Dial Catalog** (`docs/PHASE_7_REPORT.md`):
  - WCAG AA theme pack contrast auditor with auto-rollback to Ink & Ember Classic, allowlisted local fonts (`0.9x..2.0x`), `<=350ms` reduced-motion-safe animation presets, procedural `USAGE_MEDIA` mindfulness chimes + guarded ringtone catalog (alarms isolated), and preview-only watch dials (`PREVIEW_ONLY_NO_WEARABLE_SDK`).
- [x] **Phase 8: Full Web & Native Parity, Accessibility, Process Recovery & Fresh-AI Export** (`docs/PHASE_8_REPORT.md`):
  - 19-section Fresh-AI Markdown specification export (`cairn-ai-context_v3.5.0_<date>.md`, `ExportContextModal.tsx`, live redaction verification), Tier-4 CSS variable dominance across reloads & dark mode, `0.85f..2.0f` Native Compose font scale + `ThemePresets.kt` / `Theme.kt` / `MainActivity.kt` wiring, and `PluginPlatformContractTest.kt` `#90`.

### C. External Verification & CI Gates (Outside AI Studio Sandbox)
- [ ] **External CI Build & Unit Tests (`[D-001]`)**:
  - Execute `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` in GitHub Actions (`.github/workflows/native.yml`) or external workstation with OpenJDK 17 + Android SDK 36.
- [ ] **S9.8 Fresh-AI External Benchmark**:
  - Feed exported `cairn-ai-context_v3.5.0_*.md` to external AI models and verify correct adherence to schemas and zero capability hallucinations.
- [ ] **Physical Phone Testing (`needs phone test`)**:
  - Execute checklists `C1–C18`, `GD1–GD20`, `AD1–AD20`, and `PHONE_TEST_LIST.md` on physical hardware (Direct Boot alarms after cold reboot, Doze/DND behavior, lockscreen interactions, TalkBack navigation, 2.0x font scaling).

---

## 4. Comprehensive Inventory: Every Deferred Item (Small & Big)

| Item / Decision ID | Scope | Current Status | Description & Rationale |
|---|---|---|---|
| **`[D-001]` Native Full Gradle Toolchain (`>= 8 GiB` RAM Required)** | Environment | `PARTIAL_JVM_DONE / CI GATED` | Chunked OpenJDK `17.0.21.1` + `kotlinc 2.0.21` compiled `33/34` `domain/*.kt` + `9/9` `plugins/*.kt` + `ui/theme/{Color,Type,ThemePresets}.kt` and passed `208/208` JUnit tests across `23` pure-Kotlin suites here. Full AGP/KSP + Android SDK 36 (`:app:testDebugUnitTest` incl. `10` Android/Room/Robolectric/`BuildConfig` suites, Compose screens, `:app:lintDebug`, `:app:assembleDebug`) exceeds `4,096 MiB / 0 swap` RAM-overlay limits and must run on `.github/workflows/native.yml` or an external `>= 8 GiB` host (container lacks `gh`/`gcloud`/`aws`/`ssh`/`docker`). |
| **`[D-002]` Release APK Signing Keystore** | Security / Release | `BLOCKED / DEFERRED` | Permanent release keystore (`.local-signing/cairn-release.keystore`) is not mounted in the sandbox. Generating a fake key is strictly prohibited (`DEC-006`). Official release signing is deferred until the key is mounted. |
| **`[D-003]` Missing S13 PDF Blueprint** | Design / Specs | `DEFERRED / UNKNOWN` | Zero `.pdf` files exist on disk, and `BLOOMPLUGIN_WHOLE_APP_PLATFORM_HANDOFF_FINAL.md` is absent. S13 UI alignment relies on in-tree specs until attachments are provided. |
| **`[D-004]` Local AI Inference (`plugin.localAiAssist`)** | AI / Runtime | `DEFERRED / UNAVAILABLE` | Explicitly set to `UNAVAILABLE_NEEDS_DECISION`. Note distillation runs via 9 deterministic rule-based local steps with an explicit banner stating zero AI was used. Local LLM/GGUF/ONNX integration is deferred. |
| **`[D-005]` 4th Tab Title & Home Layout Identity** | Navigation / UI | `NEEDS_DECISION / DEFERRED` | Choosing between `Growth` and `Systems` as the 4th bottom nav tab, Home card section ordering, and 4 vs 5 radar axes is deferred to Phase 5c. |
| **`[D-006]` Wearable Watch Sync & OS Ringtone** | Hardware / OS | `DEFERRED` | Wearable hardware sync and OS ringtone selection are deferred to Phase 6d/6e. Both require concrete wearable SDK decisions and explicit user confirmations. |
| **Tier 3 Capabilities** | Plugin Platform | `DEFERRED TO PHASE 5` | Host surface projections (`HOME_CARD`, `QUICK_ACTION`, `GROWTH_HUB`, `SYSTEMS_SPECIALIST_HUB`) are marked `NOT SUPPORTED` in Tier 1/2 and deferred to Phase 5. |
| **Tier 4 Capabilities** | Plugin Platform | `DEFERRED TO PHASE 6` | Host-mediated theme packs, font packs, and audio styling packs are deferred to Phase 6a–6d. |
| **Tier 5 Capabilities** | Plugin Platform | `DEFERRED TO PHASE 6` | OS ringtone assignment and wearable dial synchronization are deferred to Phase 6e/6f. |
| **`OPEN-008` Schema Migration Proposal** | Data / Room | `DEFERRED / UNAPPROVED` | Batch 8 Slice A schema migration proposal (`v25 -> v26`, Room `v4 -> v5`) for `PracticeRecord` remains unapproved; Room `v4` and Vault v25 are strictly preserved. |
| **`OPEN-006` Third-Party Signature Pinning** | Cryptography | `DEFERRED` | Cryptographic public-key infrastructure for third-party plugin publishers is deferred; all packages and AI drafts are stamped `local_unsigned_dev` / `UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED`. |
| **`OPEN-002b` / `OPEN-003` Legacy Directories** | Repository | `DEFERRED` | Full deletion of legacy `app/` and `android/` folders is deferred; folders remain frozen and excluded from compilation. |
| **Arbitrary Code Execution** | Security Policy | `PROHIBITED / BLOCKED` | Loading arbitrary APK/DEX binaries, Kotlin/Java reflection, ClassLoader, native `.so` libraries, shell commands, Node/Python runtime, unrestricted JavaScript, or WebViews is permanently blocked by security policy. |
| **Direct Boot & Alarm Subsystem Access** | Safety Policy | `PROHIBITED / PROTECTED` | Direct Boot storage, AlarmManager, ringing services, full-screen alarm activities, and watchdog workers remain strictly protected; zero plugin access is allowed. |

---

## 5. Current Test & Health Verification Ledger

| Verification Gate | Result | Command | Evidence |
|---|---|---|---|
| **Web Unit & Parity Tests** | **416 / 416 PASS** (`51` suites / `53` files) | `npm test` | All contract, Time Blocking, science, Phase 1–8 plugin, Journal Hub, and Cloud AI Hub tests pass with 0 failures |
| **Native Pure-Kotlin JVM 17 Suites** | **208 / 208 PASS** (`23` / `33` suites) | `kotlinc 2.0.21` + `JUnitCore` (`-Xmx512m`) | `87/87` `PluginPlatformContractTest` (`#01–#90`) + `121/121` domain/parity/alarm-policy/self-test suites |
| **Kotlin Parity & Contract Audit** | **5 / 5 PASS** | `npx tsx --test tests/audit/kotlin-parity-and-contract.test.ts` | Low-resource (<60MB RAM) lexical scanner & cross-platform contract verification |
| **Expensive-Device Reality Audit** | **23 / 23 PASS** (`4` suites) | `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Asset bundle hygiene, bridge checks & reality audit pass with 0 failures |
| **Alarm Lock Integrity** | **7 / 7 PASS** | `npm run verify:alarm-lock` | All 7 protected web/alarm files match baseline SHA-256 |
| **Native Static Kotlin Audit** | **135 / 135 PASS** | Python lexer + token grep | Zero unbalanced braces/strings, zero raw Color.White/Black/0x/FontWeight.Black outside theme/tests |
| **TypeScript Compilation** | **0 Errors** | `npx tsc --noEmit` | Clean type-check across entire frontend codebase |
| **Production Build & Applet Checks** | **Success** | `npm run build`, `compile_applet`, `lint_applet` | Clean Vite + Workbox PWA build (`26` precache entries) & lint pass |
| **Headless Browser Verification** | **PASS (`0` errors)** | `playwright-cli` (`1440x900` & `390x844`) | Zero console errors/warnings, `hOverflow: 0`, Ink & Ember surface & persistence verified |
