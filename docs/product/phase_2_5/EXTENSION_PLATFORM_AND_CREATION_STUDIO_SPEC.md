# Cairn — Extension Platform and Creation Studio Specification

**Phase:** 2.5 | **Status:** `PROPOSED` *(Documentation-Only; Phase 3 NOT Authorized)* | **Reconciles:** `OD-02` (Complete replacement of current `28,600` LOC plugin/builder stack; extensibility is must-have), `OD-01`, `OD-07`  
**Date:** 2026-12-21  
**Research Grounding:** Android dynamic code loading security guidance (`developer.android.com`, accessed `2026-12-21`) and direct audit of `native/app/.../plugins/*`.  
**Governance Authority:** [`CAIRN_MASTER_CONTEXT.md`](../../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../../governance/PRODUCT_ROADMAP.md) · [`ENGINEERING_LESSONS.md`](../../governance/ENGINEERING_LESSONS.md) · [`VERIFICATION_LEDGER.md`](../../governance/VERIFICATION_LEDGER.md)

---

## 1. Honest Audit of Existing Plugin Stack (`VERIFIED FACT`)

Before replacing it, Phase 2.5 records what the existing codebase got right and why it still must be replaced:
- **What Existing Code Got Right:** `PluginWorkspaceV2Models.kt` & `PluginWorkspaceV2Engine.kt` explicitly forbid arbitrary Kotlin/JS/DEX/APK/WebView/shell execution, enforce `hardDeniedCapabilityPrefixes` (blocking private journal, credentials, alarms, raw Room, network, shell), sanitize HTML/CSV/URI schemes (`PluginTextSanitizer`), and compute permission diffs (`PluginWorkspacePermissionBroker`).
- **Why Existing Stack Fails (`28,600` LOC core plugin/builder; `30,330` LOC including host bridges):**
  1. **Three conflicting eras stacked together:** `17,260` LOC in `plugins/` (`PluginSchemaAndProfile.kt` 4,267 v1, `PluginWorkspaceV2Engine.kt` 2,063 v2, `StudioBlueprintEngine.kt` 952 v3, etc.) + `11,340` LOC in 7 dedicated plugin UI/VM files (`PluginVisualEditorScreen.kt` 3,237, `StudioCanvasV3Screen.kt` 1,333, `PluginsScreens.kt` 1,953, `PluginWorkspaceV2Screens.kt` 1,632, `SanctuaryViewModelPlugins.kt` 1,851, `PluginEditorDialogs.kt` 702, `PluginHubV3Screen.kt` 632) + `1,730` LOC in host bridges (`SanctuaryViewModelPlatformV2.kt` 743, `PluginHostAndAppearanceComponents.kt` 987).
  2. **Broken dependency direction:** `25` files outside `plugins/` import `plugins.*` (`18` excluding the 7 dedicated plugin UI/VM files), notably `Theme.kt` and `ThemePresets.kt` importing `PluginThemePack` / `PluginFontPack`—making it impossible to isolate or replace extensions cleanly without breaking core theming.
  3. **Hostile Mobile Authoring UX:** Exposes dense JSON schemas, node trees, and fiddly mobile drag-and-drop canvases that require programmer mental models for simple custom trackers or drills.

---

## 2. A — Extension Platform Architecture

### 2.1 Core Metadata, Identity & Versioning
Every extension is a single signed or verified portable bundle (`.cxext` zip or canonical `.cxext.json`):
- `id`: reverse-DNS immutable identifier (e.g., `org.cairn.ext.posture_timer` or `local.owner.pitch_log`).
- `schemaVersion`: platform contract version (e.g., `1`).
- `extensionVersion`: strict SemVer (`1.2.0`), strictly monotonic on upgrade unless user triggers explicit rollback.
- `minCoreApiVersion` / `maxTestedCoreApiVersion`: compatibility check against host Cairn runtime.
- `author` & `provenance`: `BUILTIN` | `USER_CREATED` | `COMMUNITY_VERIFIED` | `UNVERIFIED_LOCAL` + optional Ed25519 signature over canonical manifest + assets.

### 2.2 Capability & Permission Model
Zero ambient authority. Extensions declare minimum capabilities; host enforces an immutable **Never-Grant Denylist** (cannot be granted even if requested):
- **Never-Grant Denylist (Hard Kernel Block):** Raw Room SQL, private `Journal` read/write, raw `Voice` audio file bytes, Android Keystore/PIN/Biometric secrets, arbitrary HTTP/network sockets, external APK/DEX execution, `WebView`, background exact-alarm hijacking.
- **Explicitly Grantable Capabilities (User-Approved via Diff Prompt):**
  - `storage.extension_kv` (private namespaced state, quota-capped).
  - `today.card_slot` / `plan.create_task` (propose adding card or task; user confirms mutations outside extension sandbox).
  - `vault.read_tagged:{tag}` / `vault.append_note` (scoped only to declared tags or user-selected item, **never** full Vault).
  - `learn.emit_practice_evidence` (logs practice duration/self-rating into Competence engine).
  - `reminder.request_schedule` (delegates to host Scheduler with global rate limit; no raw alarm access).
  - `ai.scoped_prompt` (runs only through host AI Gateway with user-visible prompt template).

### 2.3 Declarative UI, Actions, Resources & Lifecycle
- **UI Primitives (Declarative Component Tree):** `Screen`, `Card`, `Row`, `Column`, `Text` (semantic typography tokens only—no arbitrary pixel/hex overrides outside theme tokens), `MetricBadge`, `InputField`, `Toggle`, `Select`, `TimerWidget`, `Checklist`, `AudioCueButton`, `ChartSparkline` (bounded data points).
- **Expression & Action AST:** Pure, deterministic, non-Turing-complete AST (`set_state`, `increment`, `append_log`, `filter_list`, `aggregate`, `if/else`, `emit_evidence`, `open_route`, `propose_plan_block`) evaluated in a step-budgeted Kotlin interpreter (`maxOpsPerEval = 2,000`, `maxStateBytes = 2 MB`).
- **Lifecycle Hooks:** `onInstall -> validateManifest -> reviewPermissions -> activate -> onRender -> onAction -> onPause/disable -> onUninstall(keepData | purgeData)`.

---

## 3. B — Creation Studio UX Evaluation & Recommendation

| Authoring Approach | Strengths | Failure Modes on Android | Role in Cairn Creation Studio |
|---|---|---|---|
| **1. Pure Drag-and-Drop Visual Canvas** (current v3) | Looks impressive in demos | Unusable on 6" phone screens; breaks font scaling/TalkBack; hard to diff/version | **RETIRE** |
| **2. Raw JSON / Code Editor** | Expressive | High error rate; hostile to non-programmer moments; typo friction on phone keyboard | **OPTIONAL INSPECTOR ONLY** (Read/Export/Advanced edit) |
| **3. Structured Template + Form Wizard** | Zero syntax errors; 100% accessible; works offline; deterministic output | Rigid if templates are too narrow | **PRIMARY LAYER 1** (Start from *Tracker*, *Drill Timer*, *Decision Matrix*, *Checklist*, *Habit Companion*) |
| **4. Conversational AI Co-Author** (`OD-03`) | Fastest way to describe a bespoke workflow in plain English | Can hallucinate fields or unsupported primitives | **PRIMARY LAYER 2** (AI generates strict schema-validated JSON -> user previews live safe sandbox -> 1-tap edit/install) |
| **5. Visual Rule Builder (When -> Then Cards)** | Easy logic without code | Needs clean linear cards, not 2D graph wires | **PRIMARY LAYER 3** (Add triggers/conditions cleanly in linear vertical list) |

---

## 4. C — Android Runtime & Isolation Architecture Comparison

| Runtime Option | Security & Isolation | Google Play (`OD-07` future) & Android OS Rules | Performance & Maintenance | Verdict |
|---|---|---|---|---|
| **A. Dynamic DEX / APK (`DexClassLoader`)** | **High Risk:** Full JVM/Android API surface inside process; arbitrary file/reflection abuse; hard to audit imported `.dex` | **Banned by Google Play** policy for remote executable code (`developer.android.com`, accessed `2026-12-21`); fragile across Android ART versions | Crashy across OS upgrades | **REJECTED** |
| **B. Embedded JS Runtime (QuickJS / WebView)** | Medium if QuickJS (needs strict JNI memory caps); Poor if WebView (DOM/XSS/WebView explicitly avoided in Cairn) | QuickJS native `.so` allowed if no remote code download issues *unless* script alters core store behavior; adds ABI `.so` bloat | Bridge serialization overhead; harder Compose integration | **DEFERRED** (only consider if v2 complex math ever exceeds AST) |
| **C. Pure-Kotlin Declarative Schema + Bounded AST Interpreter** | **Highest Security:** Zero arbitrary code, zero JNI, zero WebView, zero reflection; deterministic step & memory limits | **100% Play-safe & Sideload-safe**; data/DSL only, native Material 3 Compose rendering with full TalkBack & 2.0× font scaling | Fast, minimal APK size, unit-testable in pure JVM (`node`/`JUnit`) | **SELECTED** |

---

## 5. D & E — Safety, Quotas, Rollback & Clean Separation

### 5.1 Sandboxing, Quotas & Fault Recovery
- **Hard Execution Quotas:** Max `256` UI nodes per extension screen, max `2,000` AST operations per event, max `2 MB` local KV state, max `1` pending host-proposal dialog per trigger, max `3` reminder requests/day.
- **Fault Quarantine & Safe Boot:** Any extension throwing a schema/AST error or exceeding `16 ms` render budget twice is **auto-quarantined** (`status = QUARANTINED`), never crashing `Today` or blocking startup. Rollback retains last known-good version manifest + backup snapshot of its KV namespace.

### 5.2 Core Kernel vs. Built-in Modules vs. Extensions
1. **Core Kernel (`core:*`):** Auth/Lock, Keystore Cipher, Room Database, `.scb` Backup, Theme Design Tokens (extracted out of old `plugins/`!), Unified Navigation, AI Gateway, SM-2 & Competence Engine, Extension Interpreter.
2. **Built-in First-Party Modules:** `Today`, `Plan` (Time Blocking), `Learn` (`.clx` + Video), `Vault` (Merged Fieldbook + Life Atlas + Journal), `Voice Practice`.
3. **Optional Extensions (`OD-02`):** Custom domain trackers, specialized practice timers, communication scorecards, posture check-ins, theme packs (pure data tokens in `core:designsystem`), custom checklists.

---

## 6. F — Three Grounded Multi-Extension Composable Workflows

1. **Communication & Voice Drill Pack + Vault Linker (`OD-06`, `OD-11`):**
   - *Extension 1 (`assertive_boundary_scenarios`)* presents randomized social/manipulation-defense prompts and a self-check rubric -> emits `PracticeAttempt` to `Learn` -> passes user's written takeaway to *Extension 2 (`vault_cue_pinner`)* which formats a 1-line cue card pinned to `Today` for tomorrow morning.
2. **Video Study Extractor + Plan Scheduler (`OD-04`, `OD-09`):**
   - User captures timestamped video notes in `Learn` -> *Extension (`spaced_synthesis_builder`)* extracts unanswered `DECIDE` / `RECALL` questions via host contract -> proposes a 20-minute review `TimeBlock` in `Plan` (user confirms with 1 tap).
3. **Life Admin Renewal Companion + Custom Checklist (`OD-10`):**
   - *Extension (`visa_tax_checklist`)* tracks multi-step document prep inside its private KV + emits non-urgent reminder proposals to `Plan` / `Vault -> Life Ledger` without ever seeing unrelated personal journal data.

---

## 7. G — Retirement & Decoupling Plan for Current `28,600` LOC
1. Extract `ThemePack` / `FontPack` value classes from `plugins/` into `core:designsystem` so `Theme.kt` & `ThemePresets.kt` have **zero** imports from `plugins/` (`25` external imports reduced systematically).
2. Read-only migrate any user-created v1/v2 custom plugins into portable JSON backup exports or mapped v3 Extension schemas where compatible; flag unmappable custom scripts transparently during Phase 3 migration.
3. Retire `PluginSchemaAndProfile.kt` (`4,267` LOC), `PluginVisualBuilderContracts.kt` (`2,123` LOC), `StudioBlueprintEngine.kt` (`952` LOC), `PluginVisualEditorScreen.kt` (`3,237` LOC), and `StudioCanvasV3Screen.kt` (`1,333` LOC).
