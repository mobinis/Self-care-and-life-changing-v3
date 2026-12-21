# Cairn — Open Technical Decisions and Ranked Risk Register

**Phase:** 2.5 | **Status:** `UNDER REVIEW` *(Documentation-Only; Phase 3 NOT Authorized)* | **Date:** 2026-12-21  
**Purpose:** Track only remaining engineering/implementation decisions (`TD-*`), prototypes needed, deferred work, and ranked technical/product risks—without reopening approved owner product decisions (`OD-01`–`OD-11`).  
**Governance Authority:** [`CAIRN_MASTER_CONTEXT.md`](../../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../../governance/PRODUCT_ROADMAP.md) · [`ENGINEERING_LESSONS.md`](../../governance/ENGINEERING_LESSONS.md) · [`VERIFICATION_LEDGER.md`](../../governance/VERIFICATION_LEDGER.md)

---

## 1. Remaining Technical Decisions (`TD-01`–`TD-07`)

| ID | Technical Question | Options | Default Recommendation | Blocking? |
|---|---|---|---|---|
| **`TD-01`** | **v5 -> v6 Dual-Truth Conflict Precedence** (`state_vault.fullStateJson` vs normalized Room tables in `SanctuaryRepository.kt:160-280`) | A) Trust `state_vault` everywhere<br>B) Field-level merge preferring newer timestamps & non-empty collections | **Option B** with pre-cutover `.scb` snapshot & `legacy_state_vault_snapshot` preservation | **YES (Blocks Stage 1)** |
| **`TD-02`** | **Release Keystore Continuity Enforcement** (`build.gradle.kts:63-110`) | A) Keep fallback to `debugOnly`<br>B) Hard-fail `assembleRelease` if `RELEASE_KEYSTORE_PATH` unset | **Option B** (`OD-07` sideload upgrade protection) | **YES (Blocks Release APK)** |
| **`TD-03`** | **Local Video Player Strategy (`OD-04`)** | A) External intent + SAF `Media3`/`ExoPlayer` local viewer only<br>B) Embedded Media3 for local SAF files + honest link launcher for YouTube/Web URLs | **Option B** (zero DRM/ToS violations for YouTube while supporting seamless local files + in-app timestamp notes) | **Stage 2** |
| **`TD-04`** | **Extension AST Capability Ceiling (`OD-02`)** | A) Pure JSON + AST interpreter only<br>B) Pure AST in v1 + optional sandboxed QuickJS gate evaluated in v2 | **Option A** for v1 (`EXTENSION_PLATFORM_AND_CREATION_STUDIO_SPEC.md`) | **Stage 3** |
| **`TD-05`** | **Voice PCM Analysis & File Encryption (`OD-11`)** | A) Plain M4A in private `filesDir` (backup-excluded)<br>B) Dual-stream PCM DSP + AES-GCM encrypted M4A via `MediaDataSource` | **Option B** (protects sensitive audio even on rooted/ADB dumps; prototype seek latency first) | **Stage 5** |
| **`TD-06`** | **Optional OpenRouter OAuth Retention (`OD-03`)** | A) Retire `OpenRouterOAuthHelper` & `cairn://auth/callback` completely in favor of pure BYOK keys<br>B) Re-implement PKCE behind isolated `feature:ai` | **Option A** (simpler, zero manifest deep-link surface, BYOK works across Gemini/OpenAI/Anthropic/Local) | **Stage 4** |
| **`TD-07`** | **React Web Companion End-State (`OD-05`)** | A) Freeze `src/` read-only archive after porting `lifeSkillsPlaybook.ts`<br>B) Convert `src/` later into pure stateless `.clx`/`.cxext` desktop studio | **Option A immediately, Option B optional after Android Stage 3 stabilizes** | **No (Non-blocking)** |

---

## 2. Ranked Risk Register

| Rank | Risk | Likelihood × Impact | Root Cause / Evidence | Mitigation Owner & Gate |
|---|---|---|---|---|
| **R-01** | **Silent Data Loss During v5 -> v6 Cutover or `plugins/` Deletion** | High × Critical | `state_vault` + `companion_stores` + `Fieldbook` (`8.8k`) + `Life Atlas` (`3.6k`) + `25` external `plugins/` imports (`VERIFIED FACT`) | Stage 1 `.scb` auto-backup, `MigrationTestHelper` with real `5.json` fixture, keep `legacy_state_vault_snapshot` read-only. |
| **R-02** | **Sideload Signature Mismatch (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`)** | Medium × Critical | `build.gradle.kts` exposes both `debugOnly` and optional env `release` signing (`OD-07`) | Hard-fail release builds without canonical keystore; document fingerprint verification before Stage 2 distribution. |
| **R-03** | **Broken CI / Unverified Build Masking Regressions** | High × High | Run `#13` failed `:app:compileDebugAndroidTestKotlin`; local JDK/emulator unavailable (`PHASE_0_BASELINE.md`) | Stage 0 repairs test compilation and bans non-behavioral source-text unit tests (`TEST_TRUST_AUDIT.md`). |
| **R-04** | **Scope Creep Re-Creating 176k LOC Monolith** | High × High | Rebuilding `Plan`, `Vault`, `.clx`, `Extensions`, `AI`, and `Voice` simultaneously | Strict staged gates; enforce retiring legacy AI (`11.4k`) & Plugins (`28.6k`) as parts of Stages 3–4, not stacking on top. |
| **R-05** | **AI / Psychology Safety or Privacy Breach** | Medium × Critical | Deep psychology/manipulation defense (`OD-06`) + Journal/Voice data (`OD-03`, `OD-11`) | Hard repository block on automatic Journal/Voice AI reads; strict non-clinical disclaimers; coercion prohibition; visible `AI-Generated Draft` tags. |
| **R-06** | **OEM `SpeechRecognizer` & Background Mic Failures (API 34–36)** | High × Medium | Missing offline speech packs on OEMs; strict `foregroundServiceType="microphone"` rules (`developer.android.com`, `2026-12-21`) | Foreground-only recording default; dependable Tier 1 DSP + Tier 3 self-rubric regardless of STT availability. |
| **R-07** | **Accessibility / 2.0× Font Regression in Complex Screens (`Plan` / `Learn`)** | Medium × Medium | Tight grids and dense modals (`TimeBlocking*` `10.1k` LOC history) | Flat `LazyColumn` layouts, `48dp` targets, mandatory `2.0×` font + TalkBack check on emulator in Stage 2. |
