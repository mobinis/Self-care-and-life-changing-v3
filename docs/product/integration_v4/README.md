# Cairn — Whole-Application Integration, Gap Analysis & Architecture Reconciliation (`integration_v4`)

**Package Status:** `UNDER REVIEW` *(Read-Only Reconciliation Documentation — Zero Application Code Modified)*  
**Target App Identity:** `io.github.mobinis.cairn` (`namespace = "com.selfcarehero.nativeapp"`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`)  
**Reconciliation Date:** `2026-12-22`  
**VCS State:** `GIT_ABSENT` (`.git` directory is absent in this container; local files cannot be cryptographically matched against remote commit `ca9a0d7f66df2042792bcc55dda8858f04772f06` cited in the attached V4 audit)  
**Attached Reference Inputs Reconciled (Treated as Context, Verified Against Disk):**
- `public/assets/aistudio/CAIRN_REPO_AWARE_INTEGRATION_AUDIT_V4_4f833e50.md`
- `public/assets/aistudio/CAIRN_WHOLE_APP_INTEGRATION_MASTER_SPEC_V4_f83ccc18.md`
- `public/assets/aistudio/CAIRN_REPO_AWARE_IMPLEMENTATION_PROMPT_V4_fc2c09ae.md`

---

## 1. Governance Authority & Active Stop Condition

| Authority / Rule | Current State | Operational Meaning |
|---|---|---|
| `OD-01`–`OD-11` (`docs/governance/DECISION_REGISTER.md`) | `APPROVED` (2026-12-21) | Binding product decisions. Cannot be silently reversed. |
| `AD-04` (Supersede `docs/redesign/*`) | `APPROVED` (`DEPRECATED` files kept on disk) | Pre-Phase-0 directives locking legacy plugins/MCP/OAuth are superseded. |
| `AD-01` (5-tab shell), `AD-02` (Room v6), `AD-03` (Declarative Extensions) | `PROPOSED` | Direction proposed by Phase 2.5; not yet implemented or cut over. |
| `docs/governance/CURRENT_PROJECT_STATE.md:6` | **CONFLICT FLAGGED** (dated `2026-12-21`) | States Phase 3 `Stages 1–5 NOT AUTHORIZED`. |
| `docs/engineering/POST_PHASE_3_TASK_REGISTRY.json:16` | **CONFLICT FLAGGED** (dated `2026-12-22`) | Notes the hold sentence was lifted on `2026-12-22`, while keeping `P3-ARCH-01`, `P3-VOICE-01`, `P3-UX-01`, `P3-CONTENT-01` at `AWAITING_OWNER_APPROVAL` and `P3-REL-01` at `BLOCKED`. |
| **This Package (`integration_v4`)** | **READ-ONLY DOCUMENTATION ONLY** | **STOP CONDITION:** Zero edits to `native/`, `src/`, `AndroidManifest.xml`, Room schema `5.json`, migrations, signing/security configs, existing governance docs, `docs/product/phase_2_5/`, or root archives/folders. |

---

## 2. Executive Summary — Top 10 Highest-Impact Verified Findings

1. **Significant Unaudited Codebase Growth Since the V4 Audit (`ca9a0d7f`):** Live disk contains **`195` main `.kt` files (`194,468` LOC)**, **`110` unit test files (`35,739` LOC, `1,120 @Test`)**, **`13` `androidTest` files (`3,850` LOC, `87 @Test`)**, and **`54` Web `.ts`/`.tsx` files (`31,503` LOC, `14` test files, `69` cases)** — materially larger than `CURRENT_PROJECT_STATE.md` (`182` main / `176,629` LOC / `1,047 @Test`) and ahead of the V4 baseline.
2. **Phase 4 (`English Practice Studio`) & Phase 5 (`Personal Development Ecosystem` + `Ultimate Upgrade`) Are Already Present on Disk:**
   - Phase 4: `6` files / `7,758` LOC (`7` levels, `13` modules, `26` lessons, `39` exercises, `13` scenarios, `17` playbooks, `26` cues) + `15` tests (`12` engine + `3` Robolectric).
   - Phase 5: `7` files / `8,369` LOC (`6` domains, `6` pathways, `18` stages, `18` modules, `48` lessons [`42` core + `6` optional], `96` exercises, `24` competencies, `12` scenarios [`24` turns, `60` options], `8` acyclic `crossDomainLinks`, `PersonalDevelopmentAssessmentEngine`, `by lazy` indexes, `dismissedRecommendationIds`) + `23` tests (`19` engine + `4` Robolectric).
3. **Prior `NONE_FOUND` Voice Claim Is Partially Stale (`EnglishSpeechAndVoiceBridge.kt` Exists):** `native/app/src/main/java/com/selfcarehero/nativeapp/ui/EnglishSpeechAndVoiceBridge.kt` (`252` LOC) already implements **`EnglishTtsController`** (real Android `android.speech.tts.TextToSpeech`) and **`VoiceCaptureCapabilityInspector`** (honestly returning `MANIFEST_GATED` because `RECORD_AUDIO` is absent from `AndroidManifest.xml`). Actual mic recording (`MediaRecorder`/`AudioRecord`) and STT (`SpeechRecognizer`) remain **`MISSING`**.
4. **Dead Legacy AI File Already Deleted:** `CloudAiHubDialogContent.kt` is gone (`BUG_REGISTER.md` `QA-PHASE31-CI`), reducing current AI infrastructure to **`19` files / `13,542` LOC** (down from `20` files / `14,274` LOC). However, `OpenRouterOAuthHelper` (`MainActivity.kt:71,168,200`, `AndroidManifest.xml` `cairn://auth/callback`) and `McpProtocolKernel` / `WholeAppControlRegistry` remain active.
5. **Dual-Truth Persistence Is Actually Three-Way + Unmirrored Fields:** `Room` schema **v5** (`13` tables, `identityHash = 09205b0892ad3aba1e7b7ea51d981e92`) is distinct from **`AppState.v = 23`** (`117` fields). `SanctuaryRepository.persistFullState` (`SanctuaryRepository.kt:208-399`) encrypts the entire `AppState` JSON into `state_vault.fullStateJson`, replaces `9` mirrored tables atomically, leaves `3` operational tables (`alarm_instances`, `alarm_events`, `companion_stores`), and syncs `SettingsDataStore`. Newer rich domains (`lifeAtlasItems`, `fieldbookGuides`, `becomingPathways`, `courses`, `relationshipContacts`, `identityCompass`, `connectedGoals/Tasks/TimeBlocks`, `englishPracticeStudio`, `learningEcosystem`) exist **only inside `state_vault.fullStateJson`**.
6. **Hidden 5th `companion_stores` Key:** `CompanionStorageContract.ALL_COMPANION_KEYS` (`PinSecurityAndBackupEngine.kt`) lists `4` keys (`journal_hub_json`, `video_progress_json`, `cloud_ai_hub_json`, `manual_ai_handoff_json`), but `SanctuaryViewModel.kt` and `SanctuaryViewModelAgentHarness.kt` persist a **5th** row directly under `"cairn_ai_agent_vault_json"` outside `ALL_COMPANION_KEYS`.
7. **`EntityRelationEngine.kt` (`562` LOC) Exists, With Coverage Gaps:** Referential integrity and cascade deletion already exist for `nodes`, `habitStacks`, `systems`, `connectedTasks`, `timeBlocks`, `connectedTimeBlocks`, `habitContracts`, `roadmapGoals`, `roadmapSteps`, `measurableTargets`, `courses`, `explorationItems`, `compoundingMetrics`, `bookResources`, `becomingPathways`, and `FieldbookEngine.repairReferentialIntegrity`. Missing coverage: `lifeAtlasItems`/`lifeAtlasLogs`, `relationshipContacts`, `journal_entries`, `englishPracticeStudio`, `learningEcosystem`, and `videoResources` cascades.
8. **Money & Finance Blueprints Already Exist in `LifeAtlasCatalog.kt`, But Venture/Ledger Systems Are `MISSING`:** `LifeAtlasCatalog.kt:23-32` already defines `10` `MONEY_ASSETS` blueprints (hardcoded `"$"` currency, `METRIC`/`BUDGET_CAP`/`CADENCE_DUE`/`COLLECTION`). Genuinely missing: `BDT`/multi-currency support, transaction ledger, paid vs. committed expense, received vs. expected revenue, gross vs. profit, cash vs. net worth, personal vs. business separation, client/lead/offer/delivery/portfolio CRM, content pipeline, and the configurable 90-day short-form editing programme (`M0–M8`).
9. **Still-Active Design-System Coupling & Sample Video Dishonesty:** `25` files outside `plugins/` still import `com.selfcarehero.nativeapp.plugins.*`, including `Theme.kt` (`PluginFontPack`, `PluginThemePack`) and `ThemePresets.kt` (`PluginAppearanceAndMediaEngine`, `PluginFontPack`, `PluginThemePack`). `PinSecurityAndBackupEngine.kt` still seeds sample Google MP4 cartoon URLs (`BigBuckBunny.mp4`, `ForBiggerBlazes.mp4`, `ElephantsDream.mp4`, `TearsOfSteel.mp4`).
10. **Factual Drift in `CURRENT_PROJECT_STATE.md` Cleanup & Governance Records:** `CURRENT_PROJECT_STATE.md:67` reports that `bloomquest-release.zip`, `BloomQuest-Restored-Checkpoint-Android.zip`, `app/`, and `checkpoints/` were removed on `2026-12-21`, yet all four are **still present** at workspace root (with `checkpoints/pre-4phase-2026-12-13/baseline.tar.gz.sha256` inside). Similarly, `CURRENT_PROJECT_STATE.md` (2026-12-21) conflicts with `POST_PHASE_3_TASK_REGISTRY.json` (2026-12-22) on whether the Phase 3 hold sentence was lifted.

---

## 3. Document Index (`13` Files)

| # | Document | Primary Purpose |
|---|---|---|
| 1 | [`README.md`](README.md) | Governance authority, stop conditions, executive summary, index |
| 2 | [`CURRENT_APP_FEATURE_INVENTORY.md`](CURRENT_APP_FEATURE_INVENTORY.md) | Source-level inventory of routes, hubs, ViewModels, engines, persistence, Web companion, tests |
| 3 | [`COHABITATION_AND_PRESERVATION_MATRIX.md`](COHABITATION_AND_PRESERVATION_MATRIX.md) | Disposition matrix mapping current subsystems → target roles (`KEEP_AS_IS` .. `UNVERIFIED_NEEDS_RUNTIME_TEST` + A–H) |
| 4 | [`CANONICAL_DATA_OWNERSHIP.md`](CANONICAL_DATA_OWNERSHIP.md) | Authoritative write owner across all 18 overlapping record families (Room v5 vs `AppState.v = 23`) |
| 5 | [`WHOLE_LIFE_INFORMATION_ARCHITECTURE.md`](WHOLE_LIFE_INFORMATION_ARCHITECTURE.md) | Reconciliation of 12 `SanctuaryRoute`s + 14 `GrowthHub`s + overlays into `Today / Plan / Learn / Vault / You` + design-system integration |
| 6 | [`CROSS_DOMAIN_RELATIONSHIP_MODEL.md`](CROSS_DOMAIN_RELATIONSHIP_MODEL.md) | Typed link graph, endpoint integrity, cascade/archive semantics, cycle rules, privacy inheritance |
| 7 | [`FEATURE_REQUIREMENTS_TRACEABILITY.md`](FEATURE_REQUIREMENTS_TRACEABILITY.md) | Full requirement-to-source-to-target-to-test-to-gate matrix (17 domains, `.clx` vs `.cxext`, `O-01`..`O-12`, `IA-01`..`IA-20`) |
| 8 | [`USER_JOURNEYS_AND_SCREEN_CONTRACTS.md`](USER_JOURNEYS_AND_SCREEN_CONTRACTS.md) | `J-01`–`J-12` workflows + screen-level contracts & all required non-happy states |
| 9 | [`CURRICULUM_AND_CONTENT_GAP_REGISTER.md`](CURRICULUM_AND_CONTENT_GAP_REGISTER.md) | Exact current vs missing curriculum across all 17 domains (separating English vs Communication & Personal Dev) |
| 10 | [`MONEY_AND_VENTURE_WORKSPACE_SPEC.md`](MONEY_AND_VENTURE_WORKSPACE_SPEC.md) | Gap analysis & design for finance/venture workspace, BDT + multi-currency, accounting distinctions, configurable 90-day editing path (`M0–M8`) |
| 11 | [`DATA_MIGRATION_AND_PRIVACY_RECONCILIATION.md`](DATA_MIGRATION_AND_PRIVACY_RECONCILIATION.md) | Dual-truth v5 persistence lineage, backup/encryption, Journal/Voice/finance privacy exclusions, rollback plan |
| 12 | [`IMPLEMENTATION_ROADMAP_AND_TEST_GATES.md`](IMPLEMENTATION_ROADMAP_AND_TEST_GATES.md) | Ordered gated roadmap (`G0`–`G8`) reconciled with `PRODUCT_ROADMAP.md` & `POST_PHASE_3_TASK_REGISTRY.json` |
| 13 | [`OPEN_DECISIONS_AND_RISKS.md`](OPEN_DECISIONS_AND_RISKS.md) | Reconciled `OD-01`–`OD-11`, `TD-01`–`TD-07`, new integration decisions, risk register, and mandatory adversarial review |

---

## 4. Status Labels Used Throughout This Package

| Label | Meaning |
|---|---|
| `OBSERVED` | Directly verified in checked-out source files on disk (`2026-12-22`). |
| `APPROVED` | Explicitly approved owner decision in `docs/governance/DECISION_REGISTER.md`. |
| `PROPOSED` | Architectural recommendation not yet implemented or cut over. |
| `ASSUMPTION` | Explicit working assumption requiring owner confirmation before implementation. |
| `UNVERIFIED` | Requires runtime, JDK 17 compilation, emulator, or real-device execution (unavailable in this container). |
| `MISSING` | Confirmed absent after repository-wide search. |
| `PARTIAL` | Exists in source (catalog, model, or subset of UI/engine) but incomplete against V4 requirements. |
| `DUPLICATED` | Two or more competing implementations or stores exist for the same concept. |
| `BROKEN` | Confirmed defect or contradiction recorded in `BUG_REGISTER.md` or directly observed. |
| `DEFERRED` | Deliberately held behind a governance gate, hardware spike, or later phase. |
