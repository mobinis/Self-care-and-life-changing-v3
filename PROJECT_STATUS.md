# Cairn (BloomQuest) — Project Status & Durable Repository Memory

**Project Name:** Cairn (formerly BloomQuest / Self-Care Hero)  
**Current Release Version:** v3.5.0  
**Android Identity:** `io.github.mobinis.cairn` (Gradle namespace `com.selfcarehero.nativeapp`, `versionCode = 36`, targetSdk 36, minSdk 26)  
**Web & PWA Architecture:** React 19 / TypeScript / Vite / Tailwind CSS v4 (`Ink & Ember` palette)  
**Native Android Architecture:** Pure Kotlin & Jetpack Compose in `native/` (Zero WebView, Zero Cordova/Capacitor in native builds)  
**Database & Vault Versions:** Room `AppDatabase` v4, Portable JSON Vault `STORAGE_VERSION = 25`, Plugin Storage `cairn_plugins_v1`  
**Active Milestone:** Plugin Platform Phases 1–7 Redo Complete on Web & Disk (`Host Contributions + Declarative Appearance & Media Packs`)  
**Current Active Task:** Milestone 23 Verification Gates — Awaiting User Permission / CI for Native Gradle Build & Signed APK (`BLOCKED`)  
**Date of Record:** 2026-12-10  
**Design Authority:** Ink & Ember (`#F6F5F2` paper, `#151515` ink, `#E4572E` ember; zero-pill discipline, 48dp minimum touch targets)  

---

## 1. Executive Summary

Cairn is a privacy-first, offline behavioral companion uniting habit automaticity, structured time-blocking, calisthenics progression, emotional resilience, spaced repetition, reflective journaling, and an isolated declarative plugin platform into a single cohesive architecture.

All core operational systems, Time Blocking Slices 1 & 2, and Plugin Transformation Phases 1 through 7 (including Drag & Drop + Outline parity, 15-entry version history, crash recovery, Multi-Screen Route Manager, Tier-2 hubs, Tier-3 Safe Host Contributions & Command Broker, and Tier-4 Declarative Appearance & Media Extensions) are **COMPLETE on Web & `COMPLETE_ON_DISK` on Native**. Web unit/parity suites pass **`373/373` across `51` suites**, the asset reality audit passes **`23/23`**, and the alarm safety lock is **`7/7`**. Native APK compilation and physical device testing remain **`BLOCKED` / `NOT_RUN`** pending user-approved JDK 17 + Android SDK provisioning (`[D-001]`).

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

### A. Phase 5: Host Extension Surfaces & S13 UI Parity
- [ ] **Phase 5a: Redacted Projections & Typed Host Command Broker**:
  - Implement read-only non-sensitive summary projections: `TodaySummaryProjection` (open/done block counts, active habit count, current energy tier), `TimeBlockSummaryProjection` (next block title, start/end time, category).
  - Implement typed host command broker for plugin actions (e.g., requesting to queue an uncommitted check-in suggestion) requiring explicit user confirmation and rate limiting.
  - Strictly deny raw access to Room, Vault, PIN, Keystore, alarms, or personal note contents.
- [ ] **Phase 5b: Contribution Registry & Error-Isolated Slots**:
  - Implement host integration slots: `HOME_CARD`, `QUICK_ACTION`, `SYSTEMS_SPECIALIST_HUB`, `GROWTH_HUB`, `INSIGHTS_TOOL`, `TIME_BLOCK_COMPANION`, `SETTINGS_SECTION`, `SEARCH_PROVIDER`.
  - Enforce per-slot memory and execution time budget caps.
  - Implement isolated error fallback cards preventing plugin crashes from affecting host screen rendering.
- [ ] **Phase 5c: Host Surface Parity (S13)**:
  - Reconcile 4th bottom navigation tab title (`Growth` vs `Systems`) based on user decision `[D-005]`.
  - Reconcile Home card section ordering and quick action grid layout.
  - Align Insights radar axes (4 vs 5 axes).
  - Review and align against S13 visual references if provided.

### B. Phase 6: Visual/Audio Packs, Dials & Final Release Hardening
- [ ] **6a: Theme Packs & Theme Editor**:
  - Material 3 semantic token override bundles.
  - WCAG contrast verification engine with automatic dark/light rollback on unreadable color combinations.
- [ ] **6b: Font Packs & Font Editor**:
  - Font bundle validator enforcing system scaling support and fallback font safety.
- [ ] **6c: Animation Style Packs & Editor**:
  - Motion presets enforcing `AccessibilityManager` reduced-motion overrides.
- [ ] **6d: Offline Non-Alarm Audio Packs**:
  - Bounded local audio playback broker for ambient focus sounds.
  - Optional OS ringtone assignment (separate isolated native module requiring explicit user confirmation; alarm audio channels stay protected).
- [ ] **6e: Watch / Dial Catalog Chooser**:
  - Preview-only watch faces and radial app-dial layouts first; physical hardware sync gated on concrete wearable SDK.
- [ ] **6f: Final Builder Workspaces & Release Hardening**:
  - Complete all 10 visual builder workspaces: `Overview`, `Screen Layout`, `Flow Logic`, `Data Schema`, `Appearance`, `Permissions`, `Tests & Simulator`, `Export Context`, `Package Review`, `Conflicts & Rollback`.
  - Execute full host regression test suite across all subsystems.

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
| **`[D-001]` Native Gradle Toolchain** | Environment | `DEFERRED (CI / EXTERNAL)` | The AI Studio web container lacks OpenJDK 17, Android SDK 36, and Gradle. Running `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:assembleDebug` is deferred to CI or external workstation. |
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
| **Web Unit & Parity Tests** | **348 / 348 PASS** (47 suites) | `npm test` | All contract, Time Blocking, science, and plugin tests pass with 0 failures |
| **Alarm Lock Integrity** | **7 / 7 PASS** | `npm run verify:alarm-lock` | All 7 protected web/alarm files match baseline SHA-256 |
| **Protected Native Files** | **21 / 21 PASS** | `sha256sum` audit | All 21 protected native Kotlin/Gradle files byte-identical to baseline |
| **Plugin Alarm Grep Audit** | **0 Violations** | `grep -rnE 'AlarmManager...' native/.../plugins` | Zero AlarmManager, DirectBoot, or Service calls in plugin runtime |
| **TypeScript Compilation** | **0 Errors** | `npx tsc --noEmit` | Clean type-check across entire frontend codebase |
| **Applet Compilation** | **Success** | `compile_applet` | Build succeeded - applet compiled cleanly |
| **Applet Linting** | **Success** | `lint_applet` | Linting completed successfully with zero warnings/errors |
| **Deterministic Sample Packages** | **100% Match** | `python3 scripts/generate_tier2_assets.py` | All 3 `.bloomplugin` packages verify with valid SHA256SUMS and 1980-01-01 timestamps |
| **Context Pack Synchronization** | **15 / 15 Synced** | `PluginContextPackGenerator` audit | All 15 files in `docs/plugin-context/` match Phase 4 schemas and quotas |
