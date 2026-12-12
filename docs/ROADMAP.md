# Cairn (BloomQuest) — Canonical Product & Engineering Roadmap

**Document Authority:** Cairn Canonical Product, Design & Engineering Specification  
**Current Release Version:** v3.5.0 (`versionCode = 36`)  
**Execution Standard:** One Task At A Time. Verification must be proven and documented before the next task begins.  
**Allowed Task Statuses:** `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IMPLEMENTED — NOT VERIFIED`, `VERIFIED`, `REGRESSION FOUND`, `DEFERRED — APPROVED`  

---

## 1. Roadmap Architecture & High-Level Milestone Structure

The Cairn roadmap establishes an offline-first personal life operating system, uniting evidence-based behavioral psychology with an isolated declarative plugin platform.

```
Milestones 1–8:   Core Architecture, Habits & Analytics ──► [BQ-001 -> BQ-023] (VERIFIED)
Milestones 9–14:  Compounding Analytics, SM-2, Safeguards ─► [Milestones 9–14] (VERIFIED)
Milestone 15:     Time Blocking Slices 1 & 2 Overhaul ────► [Now/Plan/Review + Past-Time] (VERIFIED)
Milestone 16:     Ink & Ember Design Cohesion ────────────► [Zero-Pill + 132 Modules] (VERIFIED)
Milestone 17:     Plugin Platform Phase 1 ────────────────► [Security & Protected Boundaries] (VERIFIED)
Milestone 18:     Plugin Platform Phase 2 ────────────────► [Core Engine, Dual Validator & Store] (VERIFIED)
Milestone 19:     Plugin Platform Phase 3 ────────────────► [Context Export, Draft Import, Builder v1] (VERIFIED)
Milestone 20:     Plugin Platform Phase 4 ────────────────► [Tier-2 Multi-Screen Big Hubs] (VERIFIED)
Milestone 21:     Plugin Platform Phase 5/6 ──────────────► [Host Extension Surfaces & S13 Parity] (VERIFIED WEB / COMPLETE ON DISK NATIVE)
Milestone 22:     Plugin Platform Phase 7 ────────────────► [Themes, Fonts, Audio Packs & Dials] (VERIFIED WEB / COMPLETE ON DISK NATIVE)
Milestone 23:     Plugin Platform Phase 8 ────────────────► [Full Parity, Accessibility, Recovery, Fresh AI] (VERIFIED WEB / COMPLETE ON DISK NATIVE)
Milestone 24:     Release Verification & Physical QA ─────► [CI Native Build & Phone Tests] (BLOCKED / CI GATED)
Milestone 25:     Journal Hub & Systems Library Overhaul ─► [Privacy Guard, Library Search, Progress Bar] (VERIFIED WEB / COMPLETE ON DISK NATIVE)
```

---

## 2. Detailed Milestone Register: Every Phase Already Done

### Milestones 1–8: Core System Foundation & Evidence-Based Engines (VERIFIED)
- [x] **BQ-001: Existing Project Audit and Verified Baseline** — `VERIFIED` (`BQ-001_AUDIT_REPORT.md`, entry point mapping, security review).
- [x] **BQ-002: Feature Register and Regression-Test Baseline** — `VERIFIED` (`FEATURE_REGISTER.md`, `tests/regression-baseline.test.ts`).
- [x] **BQ-003: Repository Documentation Structure** — `VERIFIED` (`PROJECT_STATUS.md`, `ROADMAP.md`, `ARCHITECTURE.md`, `DESIGN_SYSTEM.md`, `TESTING.md`).
- [x] **BQ-004: Evidence-Based Research Architecture** — `VERIFIED` (Lally automaticity, Gollwitzer implementation intentions, Beck/Burns CBT, Lieberman affect labeling, Kleitman ultradian breaks, Deci/Ryan SDT).
- [x] **BQ-005: Relational Task, Goal, Habit & Block Model** — `VERIFIED` (Formal TypeScript relational interfaces, entity detachment, bidirectional adapters).
- [x] **BQ-006: Safe Data Migration Pipeline** — `VERIFIED` (Non-destructive legacy data preservation across schema versions).
- [x] **BQ-007: Shared Task & Goal Data Model** — `VERIFIED` (`tests/bq-007-task-goal-model.test.ts`).
- [x] **BQ-008: Universal Quick Add & Multi-Target Linking** — `VERIFIED` (`tests/bq-008-quick-add.test.ts`).
- [x] **BQ-009: Time Blocking Day View** — `VERIFIED` (`tests/bq-009-day-view.test.ts`).
- [x] **BQ-010: Week, Agenda & Backlog Views** — `VERIFIED` (`tests/bq-010-week-agenda.test.ts`).
- [x] **BQ-011: Time Boxing & Focus Sessions** — `VERIFIED` (`tests/bq-011-focus-session.test.ts`).
- [x] **BQ-012: Cross-Domain Interconnection** — `VERIFIED` (Contextual "Add to Schedule" across Skill Trees, Habits, Active Recall, Book Guides).
- [x] **BQ-013: Cross-Screen Event Harmony** — `VERIFIED` (Real-time progress synchronization across Today, Growth, and Reflect).
- [x] **BQ-014–BQ-017: Personal Transformation Studio** — `VERIFIED` (14 custom domains, flexible non-punitive cycles, direct scheduling).
- [x] **BQ-018–BQ-020: Advanced Analytics, progression & Reviews** — `VERIFIED` (Preserved heatmaps, category distribution charts, guided reflection wizard).
- [x] **BQ-021: Safeguards, Backup, Privacy & Offline Operation** — `VERIFIED` (10-slot snapshot vault, side-by-side diff comparison, verified export/import).
- [x] **BQ-022–BQ-023: Full Verification, Polish & Release** — `VERIFIED` (Full regression suite passing, documentation synchronized).

### Milestones 9–14: Advanced Compounding & Specialized Engines (VERIFIED)
- [x] **Milestone 9: Shared Data Architecture & Schema v21 Migration** — `VERIFIED` (`tests/bq-next-phase-milestone-9.test.ts`).
- [x] **Milestone 10: Advanced Reminders, Sounds & Multi-Quiet Hours** — `VERIFIED` (`tests/bq-milestones-10-11-12.test.ts`).
- [x] **Milestone 11: Deep Learning Engine & SM-2 Spaced Repetition** — `VERIFIED` (`tests/bq-milestones-10-11-12.test.ts`).
- [x] **Milestone 12: Explorations / Bucket List** — `VERIFIED` (`tests/bq-milestones-10-11-12.test.ts`).
- [x] **Milestone 13: Time Block Multi-Task Stacking & Overlap Detection** — `VERIFIED` (`tests/bq-milestones-13-14.test.ts`).
- [x] **Milestone 14: Cumulative Compounding Analytics & Privacy Audit** — `VERIFIED` (`tests/bq-milestones-13-14.test.ts`).

### Milestone 15: Time Blocking Overhaul & Past-Time Logging (VERIFIED)
- [x] **Now / Plan / Review Architecture**: Separates happening now, upcoming schedule, and review history (`TodayScreen.tsx`, `TodayNavigationEngine.kt`).
- [x] **Energy Wave & Horizon Timeline**: Dynamic visual wave representing energy capacity throughout the waking day.
- [x] **Radial Dial & Focus Arc**: Radial visual timer for focal blocks with accessible card/list fallback.
- [x] **Work / Rest Timer**: In-session timer with pause, resume, finish, and recovery interval prompts.
- [x] **Planned vs. Actual Tracking**: Distinct accounting of planned duration versus actual time spent; overlap math and backlog assignment.
- [x] **Past-Time Logging (Slice 2)**: Exact vs. approximate past-time logging, immutable planned block links, edit history ledger, and orphan block reconciliation.
- [x] **Interruption & Friction Tracking**: Logging friction causes, interruptions, and next small adjustments.

### Milestone 16: Ink & Ember Design Cohesion (VERIFIED)
- [x] **Full 132-Module Token Migration**: Migrated all CSS tokens to semantic Material 3/Ink & Ember (`--surface`, `--line`, `--text`, `--ember`, `--ok`, `--warn`, `--danger`).
- [x] **Zero-Pill Discipline**: Eliminated `rounded-full` pills in favor of flat `rounded-lg` and `rounded-2xl` containers.
- [x] **Semantic Icons**: Replaced decorative sparkle icons with semantic Lucide glyphs.
- [x] **Accessibility Touch Targets**: Enforced >= 48dp minimum touch targets across all interactive controls.

### Milestones 17–22: Declarative Offline Plugin Platform (`VERIFIED` ON WEB / `COMPLETE ON DISK` ON NATIVE)
- [x] **Milestone 17 (Phase 1): Security Audit & Protected Boundary Inventory** (`VERIFIED`):
  - Deny-by-default capability catalog (`plugin.metadata`, `plugin.storage`, `plugin.themeTokens`, `plugin.localComputation`).
  - Protected boundary registry safeguarding 21 native files, Room `v4`, Direct Boot, `AlarmManager`, Keystore, and PIN security.
- [x] **Milestone 18 (Phase 2): Core Runtime, Dual Validator & Conformance Runner** (`VERIFIED`):
  - `PluginArchiveValidator` (ZIP central directory + folder traversal, symlink, and compression bomb checks).
  - S2 & Native v1 Dual Package Normalizer.
  - `IsolatedPluginStore` (private JSON storage in `cairn_plugins_v1/state/`).
  - Orphan Data Lifecycle (`Export JSON`, validated `Re-link Plugin`, confirmed `Delete Data`).
  - `PluginSlotRenderer` shared 9-state machine inside host slot `approved.plugin.detail`.
  - `PluginLifecycleManager` (smoke testing, rollback snapshots, auto-quarantine).
  - `PluginTestRunner` executing S10 offline test fixtures.
- [x] **Milestone 19 (Phase 3): Context Export, AI Draft Import & Visual Builder v1** (`VERIFIED`):
  - *Phase 3a*: Offline `Export Context` generator creating `cairn-ai-context_v3.5.0_<date>.md` with redaction self-test.
  - *Phase 3b*: `Import AI Draft` parsing `.bloomdraft.json` or text, pre-checksum validation, local/unsigned stamping.
  - *Phase 3c*: Visual Drag-and-Drop + Accessible Outline Builder v1 with section container nesting (`container`), 12-metric compatibility checker, catalog property form inspector, SavedStateHandle + disk recovery, and 10-gate pre-export verification.
- [x] **Milestone 20 (Phases 4–5): Tier 2 Multi-Screen Local-Domain Big Hubs & Route Manager** (`VERIFIED ON WEB / COMPLETE ON DISK ON NATIVE`):
  - *Phase 4a–4d Runtime & Hubs*: Multi-screen routing (`routeId`, `routeStack`, `routeArgs`, back navigation), Tier-2 quotas (2 MiB state / 5,000 records / 64 package files / 12,000 char payload), offline local search (`SEARCH_BAR`), `[[WikiLink]]` backlink indexer and dangling note creator (`WIKILINK_INDEX`), bounded 1–30 min in-memory UI countdown (`TIMER_COUNTDOWN`) with zero system alarms, 9-step deterministic non-AI note distiller (`DISTILL_NOTE`) with explicit **Deterministic Non-AI Extraction** notice, and reference `.bloomplugin` hubs (`psycho-cybernetics`, `second-brain`, `journal-hub`).
  - *Multi-Screen Route Manager (Phase 5 Track)*: Interactive `Manage Screens & Sub-Routes`, route-scoped block filtering, inline Tier-2 authoring panels (`src/components/plugins/`, `native/.../PluginsScreens.kt`).
- [x] **Milestone 21 (Phase 6): Safe Host Contributions, Projections & Command Broker** (`VERIFIED ON WEB / COMPLETE ON DISK ON NATIVE` — `docs/PHASE_6_REPORT.md`):
  - Read-only redacted projections (`TodaySummaryProjection`, `TimeBlockSummaryProjection`) with `{{host.*}}` interpolation preservation and zero raw Room/Vault/PIN/Keystore/alarm access.
  - Error-isolated slot containers & contribution budgets across all 8 Tier-3 host extension slots (`home.card`, `quick.action`, `growth.hub`, `systems.specialist_hub`, `insights.tool`, `time_block.companion`, `settings.section`, `search.provider`), plus local Federated Search.
  - Rate-limited (`3 / 60s`), confirmation-gated `HostCommandBroker` blocking protected subsystem targets (`alarm`, `directboot`, `room`, `keystore`, `pin_lock`, `backup`, `sql`).
- [x] **Milestone 22 (Phase 7): Declarative Appearance & Media Extensions** (`VERIFIED ON WEB / COMPLETE ON DISK ON NATIVE` — `docs/PHASE_7_REPORT.md`):
  - Semantic theme pack overrides with real WCAG AA relative-luminance auditing (4.5:1 text / 3.0:1 UI) and automatic rollback to Ink & Ember Classic defaults.
  - Allowlisted local typography stacks (`0.9x..2.0x`), bounded `<=350ms` animation packs collapsing to `0ms` under reduced motion, procedural offline non-alarm audio synthesis (`AudioTrack` `USAGE_MEDIA` / Web Audio), confirmation-guarded ringtone cue catalog, and preview-only Watch/Dial catalog (`PREVIEW_ONLY_NO_WEARABLE_SDK`).
  - Modular Web Studio & Builder (`AppearanceMediaStudioPanel.tsx`, `PluginBuilderAppearanceTab.tsx`, `PluginsWorkspaceView.tsx`) and Native 1:1 `AppearanceAndMediaStudioSection` + Step 2 Tier-4 authoring card.
- [x] **Milestone 23 (Phase 8): Full Web & Native Parity, Accessibility, Recovery & Fresh-AI Context Export** (`VERIFIED ON WEB / COMPLETE ON DISK ON NATIVE` — `docs/PHASE_8_REPORT.md`):
  - 19-Section Fresh-AI Export Specification Engine (`pluginExportContext.ts`, `ExportContextModal.tsx`, live sample reference, redaction self-test banner, 0 private state keys).
  - Tier-4 CSS dominance on both `documentElement` and `body`, dynamic text scaling up to `2.0x` (`rootFontSize: 32px` on Web, `0.85f..2.0f` on Native), persistent `reducedMotionEnabled`, and Dark Mode post-reload bootloader in `AppContext.tsx`.
  - Light vs Dark palette authoring in `PluginBuilderAppearanceTab.tsx`, slot-scoped `HostCommandBroker` proposals, Native `ThemePresets.kt`/`Theme.kt`/`MainActivity.kt` Tier-4 wiring, zero raw `Color.White`, and Contract Test `#90`.
  - Automated tests (`tests/pluginPhase8Parity.test.ts` 5/5, full suite `375/375` passing across `50` suites / `52` files, reality audit `23/23`) and Playwright browser verification (desktop + 390x844 mobile 0px overflow).

---

## 3. Verification Gates Left to Do (`BLOCKED` Outside Android Toolchain)

### Milestone 24: Native Build Verification, External Benchmarking & Physical QA (`BLOCKED` / `CI GATED`)
*Goal: End-to-end native Android Gradle compilation, unit/Robolectric tests, signed release APK, and real-world device testing once toolchain and keystore exist.*
- [ ] **External CI Build & Unit Tests (`[D-001]`):**
  - Execute `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` in GitHub Actions (`.github/workflows/native.yml`) or external workstation with OpenJDK 17 + Android SDK 36 (**`BLOCKED`** in offline container without user permission).
- [ ] **Permanent Release Keystore Signing (`[D-002]`):**
  - Sign `Cairn-v3.5.0-release.apk` with `.local-signing/cairn-release.keystore` (`DEC-006`).
- [ ] **S9.8 Fresh-AI External Benchmark:**
  - Feed exported `cairn-ai-context_v3.5.0_*.md` to external AI models and verify adherence to schemas and zero capability hallucinations.
- [ ] **Physical Phone Testing (`needs phone test`):**
  - Execute checklists `C1–C18`, `GD1–GD20`, `AD1–AD20`, and `PHONE_TEST_LIST.md` on physical hardware (Direct Boot alarms after cold reboot, Doze/DND behavior, lockscreen interactions, TalkBack navigation, 2.0x font scaling).

---

## 4. Comprehensive Inventory: Every Deferred Item (Small & Big)

### A. Architectural & Environmental Deferrals
1. **`[D-001]` Native Gradle Toolchain (DEFERRED to CI / External)**:
   - The AI Studio web container lacks OpenJDK 17, Android SDK 36, and Gradle daemons.
   - Running `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, and `:app:assembleRelease` is deferred to GitHub Actions or an external developer workstation.
2. **`[D-002]` Release APK Signing Keystore (BLOCKED / DEFERRED)**:
   - The permanent release keystore (`.local-signing/cairn-release.keystore`) is not mounted in the sandbox.
   - Generating a temporary or fake release key is strictly prohibited (`DEC-006`). Official release signing is deferred until the persistent key is mounted.
3. **`[D-003]` Missing S13 PDF Blueprint (DEFERRED / UNKNOWN)**:
   - Zero `.pdf` files exist on disk, and `BLOOMPLUGIN_WHOLE_APP_PLATFORM_HANDOFF_FINAL.md` / `FULL_VISUAL_BUILDER_ARCHITECTURAL_BLUEPRINT.md` are absent.
   - S13 UI alignment relies on in-tree specs until attachments are provided.

### B. Functional & Capability Deferrals
4. **`[D-004]` Local AI Inference (`plugin.localAiAssist` = UNAVAILABLE_NEEDS_DECISION)**:
   - On-device LLM/GGUF/ONNX integration is deferred.
   - Note distillation runs strictly via 9 deterministic rule-based local steps with an explicit banner stating zero AI was used.
5. **`[D-005]` 4th Tab Title & Home Layout Identity (NEEDS_DECISION / DEFERRED)**:
   - Choosing between `Growth` and `Systems` as the 4th bottom nav tab, Home card section ordering, and 4 vs 5 radar axes is deferred to Phase 5c.
6. **`[D-006]` Wearable Watch Sync & OS Ringtone Integration (DEFERRED)**:
   - Wearable hardware sync and OS ringtone selection are deferred to Phase 6d/6e.
   - Both require concrete wearable SDK decisions and explicit user confirmations.
7. **Tier 3 Host Projections & Contributions (`IMPLEMENTED IN MILESTONE 21 / PHASE 6` — Web Verified / Native Complete on Disk & Blocked for Full AGP)**:
   - Originally deferred in Phase 1–4; implemented in Milestone 21 (`docs/PHASE_6_REPORT.md`) across 8 host extension slots with redacted projections and confirmation-gated `HostCommandBroker`.
8. **Tier 4 Theme/Font/Audio Packs (`IMPLEMENTED IN MILESTONE 22 / PHASE 7` — Web Verified / Native Complete on Disk & Blocked for Full AGP)**:
   - Originally deferred in Phase 1–4; implemented in Milestone 22 (`docs/PHASE_7_REPORT.md`) with WCAG AA auditing, allowlisted typography, reduced-motion collapse, and offline audio packs.
9. **Tier 5 Native-Only Extensions (OS Ringtone & Wearable Dial Hardware Sync — `DEFERRED / PREVIEW-ONLY`)**:
   - Confirmation-guarded ringtone cue catalog and `PREVIEW_ONLY_NO_WEARABLE_SDK` watch-dial previews exist; actual OS ringtone writer and physical wearable SDK sync remain deferred (`[D-006]`).
10. **Planned Product Scope — Section 14 Cloud AI Hub (`UNIMPLEMENTED / PLANNED SCOPE`)**:
    - Section 14 Cloud AI Hub, real provider/account/model switching, mid-chat state transfer, cloud prompt redaction diff viewer, and Cairn agent gateway remain unimplemented planned product scope (while `DeterministicRuleDistiller` remains 100% offline/deterministic).
    - `N-BUG-001` (RESOLVED in Milestone 25): Native `GrowthScreen.kt` video progress bar, resume, mark-complete, topic search, and sample badges fully implemented with parity to Web (`VideoLibraryScreen.tsx`).
11. **`OPEN-008` Schema Migration Proposal (DEFERRED / UNAPPROVED)**:
    - Batch 8 Slice A schema migration proposal (`v25 -> v26`, Room `v4 -> v5`) for `PracticeRecord` and `TransformationExperiment` remains unapproved; Room `v4` and Vault v25 are strictly preserved.
12. **`OPEN-006` Third-Party Signature Pinning (DEFERRED)**:
    - Cryptographic public-key infrastructure for third-party plugin publishers is deferred; all packages and AI drafts are stamped `local_unsigned_dev` / `UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED`.
13. **`OPEN-002b` / `OPEN-003` Legacy Directories (DEFERRED)**:
    - Full deletion of legacy `app/` and `android/` folders is deferred; folders remain frozen and excluded from compilation.

### C. Permanently Prohibited & Protected Boundaries (Non-Negotiable)
14. **Arbitrary Code Execution (PROHIBITED & BLOCKED)**:
    - Loading arbitrary APK/DEX binaries, Kotlin/Java reflection, ClassLoader, native `.so` libraries, shell commands, Node/Python runtime, unrestricted JavaScript, or WebViews is permanently blocked by security policy.
15. **Direct Boot & Alarm Subsystem Protection (PROHIBITED & PROTECTED)**:
    - Direct Boot storage, AlarmManager, ringing services, full-screen alarm activities, and watchdog workers remain strictly protected; zero plugin access is allowed.
16. **Host Persistence Protection (PROHIBITED & PROTECTED)**:
    - Plugins are permanently forbidden from reading or writing host Room `AppDatabase`, DataStore, or portable JSON Vault. Plugin data resides exclusively in `cairn_plugins_v1/state/`.
