# Cairn — Current Project State (Authoritative Snapshot)

**Last Updated:** 2026-12-21  
**Current Development Phase:** `Phase 2.5 — Product Decision Reconciliation, Architecture Challenge, and Implementation Readiness` (**Documentation-Only**)  
**Phase 2.5 Deliverable Status:** `UNDER REVIEW` (14 specification files authored under `docs/product/phase_2_5/`, linked to `docs/governance/`)  
**Phase 3 Implementation Authorization:** **`NOT AUTHORIZED`** (Phase 3 code implementation, deletion of legacy AI/Plugin modules, or Room v5->v6 migrations MUST NOT start without explicit owner sign-off and entry-criteria clearance)

---

## 1. Current Approved Architecture vs. What Is Actually Implemented

Never confuse **Phase 2.5 Target Architecture (`PROPOSED` / `APPROVED` Direction)** with **Current Repository Code (`IMPLEMENTED` / `PARTIALLY VERIFIED`)**:

| Area | What Actually Exists in Code Right Now (`VERIFIED FACT`) | Phase 2.5 Target Architecture Status (`PROPOSED`) |
|---|---|---|
| **App Shell & Navigation** | 12 `SanctuaryRoute`s, 14 `GrowthHub`s, monolithic screens (`GrowthScreen.kt` 5,584 LOC, `TodayScreen.kt` 3,881 LOC, `SanctuaryViewModel.kt` 4,680 LOC). Known bug `P-02`: bottom tab `"Reflect"` routes to `INSIGHTS` (`AppShellChrome.kt:931-938`). | Unified 5-tab architecture (`Today`, `Plan`, `Learn`, `Vault`, `You`) + modular feature ViewModels. **`PROPOSED` — NOT IMPLEMENTED.** |
| **Persistence & Migration** | Room v5 (`13` entities) in `AppDatabase.kt`, dual-writing entire `AppState` JSON inside `state_vault.fullStateJson` + 12 mirrored tables + 4 `companion_stores` blobs (`SanctuaryRepository.kt:160-280`). Keystore AES-GCM + Biometric/PIN + `.scb` backup present in code. | Single-truth normalized Room v6 cutover retiring `state_vault` dual-write safely with pre-migration `.scb` checkpoint. **`PROPOSED` — NOT IMPLEMENTED.** |
| **Plugins & Builder (`OD-02`)** | **`28,600` LOC** core (`17,260` across 13 `plugins/` + `plugins/studio/` files + `11,340` across 7 dedicated plugin UI/VM files), or **`30,330` LOC** incl. host bridges (`SanctuaryViewModelPlatformV2` 743 + `PluginHostAndAppearanceComponents` 987). **`25`** external files import `plugins.*` (`18` excluding dedicated plugin UI/VM files), incl. `Theme.kt`/`ThemePresets.kt`. Known bug `N-BUG-22`: `MainActivity.kt:171` breaks `plugin://` intent extra. | Extract `:core:designsystem`, retire 3-era plugin/canvas bloat, ship pure-Kotlin Declarative Extension Platform + Guided Studio. **`PROPOSED` — NOT IMPLEMENTED.** |
| **AI Infrastructure (`OD-03`)** | **`14,274` LOC** across `20` files (`domain/harness/` `3,024` [8 files] + `domain/` AI `6,853` [6 files] + AI UI/VM/dialogs `4,397` [6 files]) with `McpProtocolKernel`, `MultiAgentSwarmEngine`, `OpenRouterOAuthHelper` (`cairn://auth/callback`), and `WholeAppControlRegistry` (`34` direct mutations). External callers: `8` outside `harness/`+`WholeAppControlRegistry` (`4` AI + `4` non-AI); `9` non-AI `.kt` files outside all 20 AI files (`+ AndroidManifest.xml:49`). | Retire legacy harness/swarm/MCP/OAuth; ship scoped BYOK AI Gateway with Journal isolation and Proposal Diff confirmation. **`PROPOSED` — NOT IMPLEMENTED.** |
| **Knowledge & Life Atlas (`OD-10`)** | Two large separate subsystems totaling **`12,405` LOC**: `Fieldbook` (`8,807` LOC) + `Life Atlas` (`3,598` LOC), wired into `Today`, `TimeBlocking`, and `Reflect`. | Merge into unified `Vault` (`Playbooks`, `Notes & Concepts`, `Life Ledger`, `Journal`, `Recordings`). **`PROPOSED` — NOT IMPLEMENTED.** |
| **Time Blocking (`OD-09`)** | **`10,097` LOC** UI across 6 files + 4 domain engines (including 24h dial/wave grids alongside genuine duration & alarm features). | Redesigned calm Day/Week/Horizon planner with energy tags, dependencies, and missed-block recovery. **`PROPOSED` — NOT IMPLEMENTED.** |
| **Universal Learning & Video (`OD-04`, `OD-06`)** | `CourseAndLearningProgressionEngine`, `Sm2SpacedRepetitionEngine` (still exposes 2 public APIs `SM2Algorithm` & `SpacedRepetitionEngine`), `LibraryResourceEngine.kt` (URL validator + `VideoPlaybackProgress`; no player/timestamp notes; sample `BigBuckBunny.mp4` in seed code). | Subject-independent `.clx` package engine, single SM-2 queue, external/SAF video + clickable timestamped notes + offline fallbacks. **`PROPOSED` — NOT IMPLEMENTED.** |
| **Gamification (`OD-08`)** | `XpAndStreakEngine.kt` + `RewardStoreModal` (XP/coins/shop model). | 7-stage Competence Progression + guilt-free Weekly Consistency; coins/shop retired. **`PROPOSED` — NOT IMPLEMENTED.** |
| **Voice & Speech (`OD-11`)** | **`NONE_FOUND`** (`0` `RECORD_AUDIO`, `MediaRecorder`, `AudioRecord`, `SpeechRecognizer`, or `TextToSpeech` calls anywhere). | Local-first M4A/PCM practice, on-device DSP metrics, optional consent-gated STT/AI + self-rubric. **`PROPOSED` — NOT IMPLEMENTED.** |
| **Web Companion (`OD-05`)** | React/Vite `51` TS/TSX files (`30,565` LOC), plaintext `localStorage` across `5+` keys, `64/64` pure TS engine tests pass; mobile bottom nav omits Reflect; `0` CI Playwright E2E tests. | Freeze Web product expansion; keep only as optional stateless desktop `.clx`/`.cxext` authoring/inspection companion later. **`PROPOSED` — NOT EXECUTED.** |

---

## 2. Phase Progression Summary

| Phase | Status | Authoritative Artifacts | Notes |
|---|---|---|---|
| **Phase 0 (Real Baseline)** | `VERIFIED` *(Audit Complete)* | `docs/quality/PHASE_0_BASELINE.md`, `VERIFICATION_EVIDENCE.md`, `UNVERIFIED_FEATURES.md`, `TEST_TRUST_AUDIT.md` | Exposed CI failure, `.git` absence, `86` source-read JVM tests, false-pass `androidTest` patterns, `N-BUG-22`, `P-02`. |
| **Phase 1 (Strategy & Decisions)** | `APPROVED` *(Superseded by 2.5 Reconciliation)* | `docs/product/PHASE_1_PRODUCT_STRATEGY.md`, `PHASE_1_OPEN_DECISIONS.md` (+ 4 companion docs) | Defined outcomes & `OD-01`–`OD-11`; owner approved all 11 decisions cleanly. |
| **Phase 2 (Provisional Design)** | `IMPLEMENTED` *(Doc Phase Complete; Partially Superseded by 2.5)* | `docs/product/PHASE_2_ARCHITECTURE.md` (+ 9 companion docs) | Created provisional 4-tab design prior to `OD-01`–`OD-11` approval; challenged/reconciled in Phase 2.5. |
| **Phase 2.5 (Reconciliation & Readiness)** | `UNDER REVIEW` *(Current Phase)* | `docs/product/phase_2_5/*.md` (14 files) + `docs/governance/*.md` (6 files) | Reconciled all `OD-01`–`OD-11`, audited contradictions, set `CONDITIONALLY READY` gate for Phase 3. **Documentation-only.** |
| **Phase 3 (Implementation)** | **`BLOCKED / NOT AUTHORIZED`** | `docs/product/phase_2_5/IMPLEMENTATION_ROADMAP_AND_PHASE_3_READINESS.md` | Requires owner approval + CI compilation fix + canonical keystore + v5 fixture before coding begins. |

*(Historical note: Pre-Phase-0 documents under `docs/redesign/` are `DEPRECATED` / superseded where they conflict with `OD-01`–`OD-11` and `docs/product/phase_2_5/`, but are preserved untouched for audit traceability.)*

---

## 3. Verified Repository State & Build Snapshot

- **Workspace Counts (`VERIFIED` 2026-12-21):** `182` native main `.kt` (`176,629` LOC), `100` unit test `.kt` (`1,034 @Test`), `13` `androidTest` `.kt` (`84 @Test`), `51` Web `.ts`/`.tsx` (`30,565` LOC), `42` `docs/product` `.md` (`28` Phase 1/2 + `14` Phase 2.5), `19` `docs/quality` files (`18` `.md` + `1` `.json`), `6` `docs/governance` `.md`.
- **VCS State:** **`GIT_ABSENT`** (`.git` missing from sandbox; exact commit SHA / push status cannot be checked locally).
- **Last Known Real Android CI Builds:**
  - `Cairn Android Emulator QA Lab` Run `#10` (`c087a38`): **`FAILED`** at `:app:compileDebugKotlin` (`N-BUG-11`, `N-BUG-12`).
  - `Cairn Android Emulator QA Lab` Run `#13` (`cca1ef6`, run `50749832649`): **`FAILED`** at `:app:compileDebugAndroidTestKotlin` (3 API-drift errors: `N-BUG-19`..`N-BUG-21`); `Emulator Smoke & Chaos` and `Compatibility Matrix` **`SKIPPED`**.
  - Local disk contains uncompiled fixes for `N-BUG-11`, `N-BUG-12`, `N-BUG-19`..`N-BUG-21` — status **`PARTIALLY VERIFIED` / `BLOCKED`** locally because JDK 17 / Android SDK / `adb` / KVM are absent in this environment.
- **Open Known Defects & Hazards:**
  - `N-BUG-22` (`MainActivity.kt:171,175,400` strips `plugin://` intent extra).
  - `P-02` (`AppShellChrome.kt:931-938` routes `"Reflect"` tab to `INSIGHTS`).
  - `11` empty `catch` blocks (`9` bare empty in `alarms/` + `BootReceiver.kt`), `111` `.first()`/`.last()` calls awaiting guard audit.
  - `86/1,034` JVM tests read `.kt`/manifest source text rather than executing behavior; `androidTest` contains `hasText("")`, `*IfPresent`, and `0` UI-driven process-death (`am kill`) tests (`TEST_TRUST_AUDIT.md`).
  - `SeedDataFactory` contains sample `BigBuckBunny.mp4` and hardcoded personal items (`PinSecurityAndBackupEngine.kt`).

- **Workspace vs. Checkpoint vs. GitHub Persistence Reality (`VERIFIED` 2026-12-21):**
  - **Active Workspace Disk:** All 14 `docs/product/phase_2_5/*.md` specs and 6 `docs/governance/*.md` files exist locally with reconciled audit metrics; `.git` is absent locally (`GIT_ABSENT`), preventing byte-for-byte `git diff` from inside this container.
  - **Repository `checkpoints/` Folder:** Contains **only** the older marker `checkpoints/pre-4phase-2026-12-13/baseline.tar.gz.sha256`—it does **not** snapshot Phase 0–2.5 or `docs/governance/`.
  - **AI Studio / Container Checkpoints:** Any platform checkpoint snapshots workspace disk locally inside AI Studio only—it is **not** a Git commit, and recoverability is not independently verified by remote Git presence.
  - **Remote GitHub Persistence (`mobinis/Self-care-and-life-changing-v3`):** Remote `main` exists at HEAD `ab3af74a7063bd92bfad97f9900f579621838fe5` (`2026-12-21 09:55:37 UTC`) containing `6/6` governance and `14/14` Phase 2.5 docs (`PR` sync pending via `CAIRN_GITHUB_SYNC_MANIFEST.md` for latest `TD-*`/LOC/gate corrections). Remote presence does **not** guarantee uncommitted local workspace changes match remote HEAD byte-for-byte.

---

## 4. Top Current Risks & Blocked Tasks

1. **Blocked Tasks:** Any Gradle build, Kotlin/Compose compilation, `:app:testDebugUnitTest`, `:app:lintDebug`, or Android emulator instrumentation in this sandbox (`BLOCKED` by missing JDK 17 / Android SDK 36 / `adb` / KVM).
2. **Highest Technical Risks (`OPEN_TECHNICAL_DECISIONS_AND_RISKS.md`):**
   - `R-01`: Silent data loss during Room v5 -> v6 dual-truth (`state_vault` vs. mirrored tables) migration or legacy `plugins/` cleanup.
   - `R-02`: Sideloaded APK signature mismatch (`RELEASE_KEYSTORE_PATH` vs `debug-only.keystore`).
   - `R-03`: Unverified CI build/emulator suite masking regressions.
   - `R-04`: Monolith scope creep re-creating 176k LOC sprawl if stages are merged.

---

## 5. Exact Next Recommended Action

1. **Reconcile Remote GitHub Docs via PR:** Approve and merge the documentation-only PR scoped in `CAIRN_GITHUB_SYNC_MANIFEST.md` (on a dedicated branch preserving `main` at `ab3af74...`) and verify any local workspace edits against GitHub before starting Stage 0.
2. **Owner Gate Decision (`P3-GATE-01` & `P3-GATE-03`):** Owner reviews Phase 2.5 specs + `docs/governance/`, confirms canonical release keystore policy (`TD-02`) and `TD-01` default, and explicitly authorizes **Stage 0 Only** (CI/build stabilization & Web freeze—no feature architecture rewrites yet).
3. **First Authorized Technical Execution (Once Stage 0 Approved):** Run GitHub Actions CI (`native.yml` & `cairn-qa-emulator.yml`) on JDK 17 + Android SDK 36 + API 35 emulator to clear `P3-GATE-02` before any Stage 1 refactor begins.
