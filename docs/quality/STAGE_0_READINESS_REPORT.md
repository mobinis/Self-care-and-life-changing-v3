# Cairn — Stage 0 Readiness Report

**Audit Date:** 2026-12-21  
**Target Repository:** `mobinis/Self-care-and-life-changing-v3` (`io.github.mobinis.cairn` / `com.selfcarehero.nativeapp`)  
**Authorized Scope:** `Stage 0 — Readiness and Verification` (**AUTHORIZED**)  
**Implementation Scope:** `Phase 3 (Stages 1–5)` (**`NOT AUTHORIZED`**)  
**Final Stage 0 Verdict:** **`STAGE 0 VERIFIED WITH BLOCKERS`**  

**Governance Cross-References:**  
[`CAIRN_MASTER_CONTEXT.md`](../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../governance/PRODUCT_ROADMAP.md) · [`ENGINEERING_LESSONS.md`](../governance/ENGINEERING_LESSONS.md) · [`VERIFICATION_LEDGER.md`](../governance/VERIFICATION_LEDGER.md)

**Companion Stage 0 & Recovery Deliverables:**  
[`STAGE_0_VERIFICATION_EVIDENCE.md`](STAGE_0_VERIFICATION_EVIDENCE.md) · [`STAGE_0_BLOCKERS_AND_REMEDIATION.md`](STAGE_0_BLOCKERS_AND_REMEDIATION.md) · [`STAGE_0_INDEPENDENT_AUDIT.md`](STAGE_0_INDEPENDENT_AUDIT.md) · [`ANDROID_QUALITY_RECOVERY_REPORT.md`](ANDROID_QUALITY_RECOVERY_REPORT.md)

---

## 1. Executive Summary & Authorization Boundary

Stage 0 execution completed all permitted local readiness inspections, static quality checks, Web companion builds/tests, technical-inventory counts, gate assessments, and remediation specifications without modifying any production code, CI workflows, manifests, Room schemas, or signing configuration (subsequent Android Quality Recovery patched two unit-test compile errors `N-BUG-23`/`N-BUG-24` from CI Run `#18` in `native/app/src/test/`).

- **Stage 0 (`Readiness and Verification`)**: **`AUTHORIZED`** and executed cleanly across every check possible in the local environment.
- **Phase 3 (`Stages 1–5` Implementation, Architecture Refactoring, Migrations, Deletions, or Feature Work)**: **`NOT AUTHORIZED`**. Separate explicit owner authorization is required before entering Stage 1 (or any subsequent stage).
- **Why the verdict is `STAGE 0 VERIFIED WITH BLOCKERS` (and NOT `STAGE 0 VERIFIED`):**
  1. Local container lacks JDK 17 (`java`/`javac`), Android SDK 36 (`ANDROID_HOME`), `adb`, `emulator`, and `/dev/kvm`, so `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:compileDebugAndroidTestKotlin`, and API 35 emulator instrumentation are **`BLOCKED`** locally and remain unexecuted after Run `#13` / Run `#18` (`P3-GATE-02`).
  2. `.git` is absent from the workspace (`GIT_ABSENT`), preventing local `git status`/`git diff`/`git log` comparison against remote `mobinis/Self-care-and-life-changing-v3` (`main` HEAD `ab3af74a7063bd92bfad97f9900f579621838fe5`).
  3. Canonical release keystore continuity (`P3-GATE-03` / `TD-02`) is **not enforced** in `native/app/build.gradle.kts:63-111` (unsigned release APK possible when `RELEASE_KEYSTORE_PATH` is absent) and GitHub release secrets/cert fingerprint cannot be verified locally.
  4. No real-user Room v5 database or `.scb` backup fixture exists in the repository (`P3-GATE-04` / `TD-01`).

---

## 2. Repository State & Evidence Provenance Matrix

| Aspect | Observed Reality (`2026-12-21`) | Provenance Category |
|---|---|---|
| **Local Git Metadata (`.git`)** | **Absent (`GIT_ABSENT`)** — `git rev-parse --is-inside-work-tree` failed (`exit=128`); no local branch, HEAD SHA, remote config, or `git diff` exists in sandbox. | Local inspection + CLI command |
| **Remote GitHub Baseline** | Remote `mobinis/Self-care-and-life-changing-v3` `main` inspected separately at HEAD `ab3af74a7063bd92bfad97f9900f579621838fe5` (`2026-12-21 09:55:37 UTC`), holding `6/6` governance + `14/14` Phase 2.5 docs (`CAIRN_GITHUB_SYNC_MANIFEST.md` PR sync pending). **Local-to-remote byte equality is unverified.** | Remote manifest audit (carried with explicit provenance) |
| **Checkpoints (`checkpoints/`)** | Contains **only** `checkpoints/pre-4phase-2026-12-13/baseline.tar.gz.sha256`. Does **not** archive Phases 0–2.5, Stage 0, or `docs/governance/`. | Local filesystem inspection |
| **Governance & Phase 2.5 Docs** | `6/6` `docs/governance/*.md` + `14/14` `docs/product/phase_2_5/*.md` present, cross-linked (`0` broken links), and explicitly barring Phase 3 implementation. | Local script + file audit |
| **Protected Source Baseline** | `native/app/build.gradle.kts`, `AndroidManifest.xml`, `AppDatabase.kt`, `Entities.kt`, `.github/workflows/cairn-qa-emulator.yml`, `.github/workflows/native.yml` match baseline SHA-256 checksums verbatim (`6/6` unchanged). | Local `sha256sum` check |
| **Static QA & Web Companion** | `bash scripts/quality/run-qa.sh --tier 3` (`Tier 1`+Web `build` pass; Android lanes `SKIP_ENVIRONMENT`), `npm run lint` (`exit=0`), `npm run build` (`exit=0`), `npm test` (`64/64 PASS`, `exit=0`). | Direct local CLI execution (`2026-12-21`) |
| **Android Gradle / Emulator** | All `8` Gradle commands (`:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin`, `:app:compileDebugAndroidTestKotlin`, `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:check`) failed (`exit=1`: `JAVA_HOME is not set`). CI Run `#10` (`c087a38`) failed `:app:compileDebugKotlin`; CI Run `#13` (`cca1ef6`) failed `:app:compileDebugAndroidTestKotlin`; CI Run `#18` (`50783748711`) failed `:app:compileDebugUnitTestKotlin`. Local fixes (`N-BUG-19`..`21`, `N-BUG-23`, `N-BUG-24`) exist on disk, **uncompiled locally**. | Direct CLI failure + historical CI record |

---

## 3. Five Phase 3 Readiness Gates (`P3-GATE-01`–`P3-GATE-05`)

| Gate ID | Gate Name | Status (`2026-12-21`) | Verified Evidence & Remaining Gap |
|---|---|---|---|
| **`P3-GATE-01`** | **Owner Stage Authorization** | **`PASS (Stage 0 Authorized Only)` / `PENDING (Phase 3 Stages 1–5 NOT Authorized)`** | Owner explicitly authorized **Stage 0 — Readiness and Verification**. Phase 3 (`Stages 1–5`) implementation, migrations, deletions, and refactoring remain **strictly prohibited** until separate explicit owner approval is granted after Stage 0 blockers are cleared. |
| **`P3-GATE-02`** | **Android CI & Compilation Baseline** | **`FAIL / BLOCKED`** | `./gradlew :app:assembleDebug` failed locally (`exit=1`: missing `java`/`JAVA_HOME`); `run-qa.sh --tier 3` skipped JVM unit tests, Lint, Debug APK, and instrumentation (`SKIP_ENVIRONMENT`). Last observed CI Run `#13` (`cca1ef6`) failed `:app:compileDebugAndroidTestKotlin`. Re-verification of `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebugAndroidTest`, and API 35 emulator instrumentation in GitHub Actions CI is required. |
| **`P3-GATE-03`** | **Release Keystore Continuity (`TD-02`, `OD-07`)** | **`FAIL / PENDING`** | `native/app/build.gradle.kts:63-111` checks `RELEASE_KEYSTORE_PATH` / `RELEASE_STORE_FILE`; when missing, `buildTypes.release` **does not fail**—it builds without a release signingConfig (and `.github/workflows/native.yml:380-383` skips release APK cleanly). `native/debug-only.keystore` (`2,698` bytes) is present for debug builds. Canonical release keystore existence in GitHub Secrets, safe hard-fail enforcement (`TD-02`), and upgrade certificate fingerprint continuity remain unverified. *(Zero secret values printed or modified.)* |
| **`P3-GATE-04`** | **Golden Room v5 Fixture (`TD-01`)** | **`FAIL / PENDING`** | `native/app/schemas/.../AppDatabase/` contains `2.json`–`5.json` (`5.json` = `36,496` bytes, `1,167` lines), and `RoomMigrationContractTest` / `CairnPersistenceAndMigrationQaSuiteTest` / `androidTest` use `MigrationTestHelper` with synthetic in-code fixtures. **Zero** real `.scb`, `.db`, or `.sqlite` user-populated backups (`**/*.scb` = `0`, `**/*.db` = `0`) exist in the repository to represent authentic historical `state_vault` + `companion_stores` + `Fieldbook` + `Life Atlas` state. |
| **`P3-GATE-05`** | **Theme Decoupling Plan (`Stage 1` Pre-Step)** | **`DOCUMENTED ONLY (Execution NOT Verified)`** | Verified dependency graph cleanly: `plugins/` -> `ui.theme` = **`0` imports**; `ui.theme/` -> `plugins/` = **`5` imports** across `Theme.kt:13-14` (`PluginThemePack`, `PluginFontPack`) & `ThemePresets.kt:20-22` (`PluginAppearanceAndMediaEngine`, `PluginThemePack`, `PluginFontPack`). Inbound callers mapped (`SelfCareHeroNativeTheme` = `8` files; `PluginThemePack` = `5`; `PluginFontPack` = `4`; `PluginAppearanceAndMediaEngine` = `10`). Extraction map & acceptance criteria documented in [`STAGE_0_BLOCKERS_AND_REMEDIATION.md`](STAGE_0_BLOCKERS_AND_REMEDIATION.md); **no code extracted yet**. |

---

## 4. Technical Decision Register Preservation (`TD-01`–`TD-07`)

All seven technical decisions in [`DECISION_REGISTER.md`](../governance/DECISION_REGISTER.md) and [`OPEN_TECHNICAL_DECISIONS_AND_RISKS.md`](../product/phase_2_5/OPEN_TECHNICAL_DECISIONS_AND_RISKS.md) were audited and confirmed intact without ID reassignment or altered meaning:

| ID | Canonical Decision | Verified Stage / Blocking Scope |
|---|---|---|
| **`TD-01`** | Room v5 -> v6 dual-truth conflict precedence (`state_vault.fullStateJson` vs. 12 mirrored tables in `SanctuaryRepository.kt:160-280`) | **Blocks Stage 1** (requires `P3-GATE-04` golden v5 fixture & `MigrationTestHelper` spike) |
| **`TD-02`** | Release keystore continuity enforcement (`build.gradle.kts:63-111` hard-fail when `RELEASE_KEYSTORE_PATH` unset) | **Blocks Release APK / `P3-GATE-03`** |
| **`TD-03`** | Local video player strategy (`OD-04` — SAF `Media3`/`ExoPlayer` vs. external launcher boundary) | **Stage 2** |
| **`TD-04`** | Extension AST capability ceiling (`OD-02` — pure AST vs. deferred sandboxed QuickJS gate) | **Stage 3** |
| **`TD-05`** | Voice PCM DSP analysis & encrypted `.m4a` `MediaDataSource` seek behavior (`OD-11`) | **Blocks Stage 5 Only** *(NOT a global Stage 0–4 blocker)* |
| **`TD-06`** | Optional OpenRouter OAuth retention vs. complete `OpenRouterOAuthHelper` / `cairn://auth/callback` retirement (`OD-03`) | **Stage 4** |
| **`TD-07`** | React Web companion end-state (`OD-05` — read-only freeze vs. optional stateless `.clx`/`.cxext` authoring tool) | **Non-blocking** (post-Stage-3 option) |

---

## 5. Independent Source Inventory Verification

All source metrics were independently recomputed on local Kotlin/TypeScript trees (`wc -l` / newline counts match remote audit figures to the exact line):

- **Plugin & Studio Footprint (`OD-02`):**
  - `plugins/*.kt` (`11` files = `16,053` LOC) + `plugins/studio/*.kt` (`2` files = `1,207` LOC) = **`13` files / `17,260` LOC**.
  - Dedicated plugin UI/VM (`7` files, excl. `AiHubV3Screen.kt`) = **`7` files / `11,340` LOC**.
  - **Core Plugin/Studio Total:** **`20` files / `28,600` LOC**.
  - Host-bridge files (`PluginHostAndAppearanceComponents.kt` `987` + `SanctuaryViewModelPlatformV2.kt` `743`) = **`2` files / `1,730` LOC**.
  - **Expanded Plugin Footprint:** **`22` files / `30,330` LOC**.
  - **Reproducible Importers (`import com.selfcarehero.nativeapp.plugins`):** **`25`** external `.kt` files outside `plugins/` (**`18`** excluding the `7` dedicated plugin UI/VM files; `0` FQN-only references). *(Carried with explicit local-scan provenance — not yet re-run on remote GitHub.)*
- **AI Infrastructure Footprint (`OD-03`):**
  - `domain/harness/` = **`8` files / `3,024` LOC**.
  - AI domain engines (`AiContextGraphBuilder`, `CairnAgentHarnessEngine`, `CloudAiHubEngine`, `DirectAiTransportClient`, `ManualAiHandoffEngine`, `WholeAppControlRegistry`) = **`6` files / `6,853` LOC**.
  - AI UI/VM/dialogs (`AiHubV3Screen`, `SanctuaryViewModelAgentHarness`, `CloudAiHubDialogContent`, `ManualAiHandoffContent`, `SanctuaryViewModelCloudAi`, `AiCommandCenterScreen`) = **`6` files / `4,397` LOC**.
  - **Total AI Infrastructure:** **`20` files / `14,274` LOC**.
  - **Reproducible Callers:** **`8`** `.kt` files outside `domain/harness/` & `WholeAppControlRegistry` (`4` inside the 20-file AI stack + `4` outside); **`9`** non-AI `.kt` files outside all `20` AI files (`+ AndroidManifest.xml:49` `cairn://auth/callback`).

---

## 6. Required Pre-Stage-1 Actions

Before requesting Phase 3 Stage 1 authorization, the repository must clear:
1. Manual Git sync by owner reviewing local uncommitted docs/fixes against `mobinis/Self-care-and-life-changing-v3` (`main` HEAD `ab3af74a`).
2. Green GitHub Actions execution (`native.yml` & `cairn-qa-emulator.yml`) proving Run `#13` fixes compile and API 35 emulator instrumentation passes (`P3-GATE-02`).
3. Owner confirmation/provisioning of canonical release keystore policy (`P3-GATE-03` / `TD-02`) and golden Room v5 `.scb`/DB fixture (`P3-GATE-04` / `TD-01`).
