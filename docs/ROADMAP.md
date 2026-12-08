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
Milestone 20:     Plugin Platform Phase 4 ────────────────► [Tier-2 Multi-Screen Big Hubs] (VERIFIED ON DISK)
Milestone 21:     Plugin Platform Phase 5 ────────────────► [Host Extension Surfaces & S13 Parity] (LEFT TO DO)
Milestone 22:     Plugin Platform Phase 6 ────────────────► [Themes, Fonts, Audio Packs & Dials] (LEFT TO DO)
Milestone 23:     Release Verification & Physical QA ─────► [CI Native Build & Phone Tests] (LEFT TO DO / CI)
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

### Milestones 17–20: Declarative Offline Plugin Platform (VERIFIED ON DISK)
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
- [x] **Milestone 20 (Phase 4): Tier 2 Multi-Screen Local-Domain Big Hubs** (`VERIFIED ON DISK`):
  - *Phase 4a Runtime*: Multi-screen routing (`routeId`, `routeStack`, `routeArgs`, back navigation), Tier-2 quotas (2 MiB state / 5,000 records / 64 package files / 12,000 char payload), offline local search (`SEARCH_BAR`), `[[WikiLink]]` backlink indexer and dangling note creator (`WIKILINK_INDEX`), bounded 1–30 min in-memory UI countdown (`TIMER_COUNTDOWN`) with zero system alarms, 9-step deterministic non-AI note distiller (`DISTILL_NOTE`) with explicit non-AI notice; `localAiAssist = UNAVAILABLE_NEEDS_DECISION`.
  - *Phase 4b Psycho-Cybernetics*: Non-clinical Belief Audit (fact vs opinion split, optional reframe), Theater of the Mind (4-step rehearsal + 5m countdown), Success Log & Course-Correction loop, full S10 fixtures, compiled `.bloomplugin` binary.
  - *Phase 4c Second Brain Notes*: Daily Scratchpad, Atomic Notes (PARA tags + `[[WikiLinks]]`), dangling note creation, 9-step rule distiller, offline local search, compiled `.bloomplugin` binary.
  - *Phase 4d Journal Hub*: Chronological entry feed, structured templates, user-authored mood labels, drafts/tags/favorites, search, prompts, privacy disclosure, compiled `.bloomplugin` binary.
  - *Builder Tier-2 Upgrades*: Tier 1 vs Tier 2 draft selector, 5 new palette blocks ("Tier-2 Hubs"), 3 starter templates, 10-gate export verification honoring Tier-2 quotas.
  - *Published Assets*: Deterministic `.bloomplugin` ZIP files in native assets, public assets, and samples, plus all 15 files updated in `docs/plugin-context/`.

---

## 3. Detailed Milestone Register: Every Phase Left to Do

### Milestone 21: Phase 5 — Host Extension Surfaces & S13 UI Parity (LEFT TO DO)
*Goal: Provide controlled, safe host surfaces for plugin projections and reconcile host layout parity.*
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

### Milestone 22: Phase 6 — Visual/Audio Packs, Dials & Final Release Hardening (LEFT TO DO)
*Goal: Complete visual/audio asset packs, wearable chooser, and all 10 builder workspaces.*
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

### Milestone 23: Release Verification & Physical QA (LEFT TO DO / CI GATED)
*Goal: Final end-to-end native build verification and real-world device testing.*
- [ ] **External CI Build & Unit Tests (`[D-001]`)**:
  - Execute `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` in GitHub Actions (`.github/workflows/native.yml`) or external workstation with OpenJDK 17 + Android SDK 36.
- [ ] **S9.8 Fresh-AI External Benchmark**:
  - Feed exported `cairn-ai-context_v3.5.0_*.md` to external AI models and verify correct adherence to schemas and zero capability hallucinations.
- [ ] **Physical Phone Testing (`needs phone test`)**:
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
7. **Tier 3 Host Projections & Contributions (DEFERRED to Phase 5)**:
   - Projections into Home cards, Quick Actions, Growth Hub, and Systems Specialist Hub are marked `NOT SUPPORTED` in Tier 1/2 and deferred to Phase 5.
8. **Tier 4 Theme/Font/Audio Packs (DEFERRED to Phase 6)**:
   - Host-mediated theme packs, font packs, and audio styling packs are deferred to Phase 6a–6d.
9. **Tier 5 Native-Only Extensions (DEFERRED to Phase 6)**:
   - OS ringtone assignment and wearable dial synchronization are deferred to Phase 6e/6f.
10. **`OPEN-008` Schema Migration Proposal (DEFERRED / UNAPPROVED)**:
    - Batch 8 Slice A schema migration proposal (`v25 -> v26`, Room `v4 -> v5`) for `PracticeRecord` and `TransformationExperiment` remains unapproved; Room `v4` and Vault v25 are strictly preserved.
11. **`OPEN-006` Third-Party Signature Pinning (DEFERRED)**:
    - Cryptographic public-key infrastructure for third-party plugin publishers is deferred; all packages and AI drafts are stamped `local_unsigned_dev` / `UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED`.
12. **`OPEN-002b` / `OPEN-003` Legacy Directories (DEFERRED)**:
    - Full deletion of legacy `app/` and `android/` folders is deferred; folders remain frozen and excluded from compilation.

### C. Permanently Prohibited & Protected Boundaries (Non-Negotiable)
13. **Arbitrary Code Execution (PROHIBITED & BLOCKED)**:
    - Loading arbitrary APK/DEX binaries, Kotlin/Java reflection, ClassLoader, native `.so` libraries, shell commands, Node/Python runtime, unrestricted JavaScript, or WebViews is permanently blocked by security policy.
14. **Direct Boot & Alarm Subsystem Protection (PROHIBITED & PROTECTED)**:
    - Direct Boot storage, AlarmManager, ringing services, full-screen alarm activities, and watchdog workers remain strictly protected; zero plugin access is allowed.
15. **Host Persistence Protection (PROHIBITED & PROTECTED)**:
    - Plugins are permanently forbidden from reading or writing host Room `AppDatabase`, DataStore, or portable JSON Vault. Plugin data resides exclusively in `cairn_plugins_v1/state/`.
