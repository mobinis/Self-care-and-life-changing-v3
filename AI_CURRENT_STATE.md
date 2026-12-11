# AI Current State — Cairn / BloomQuest (v3.5.0)

Last Verified: 2026-12-10 (**PHASES 1–7 REDO & PARITY COMPLETE ON WEB / COMPLETE_ON_DISK ON NATIVE — `373/373` UNIT TESTS ACROSS `51` SUITES, `23/23` REALITY AUDIT, BROWSER E2E PASS (`0` ERRORS), ALARM LOCK `7/7`; NATIVE BUILD `BLOCKED` PENDING USER-APPROVED JDK 17 / ANDROID SDK PROVISIONING**)

---

## 1. Repository, Git & Toolchain State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`main`) | `CONFIRMED` |
| **Local Workspace `.git` & `local.properties`** | Absent (`NO_GIT`). | `CONFIRMED` |
| **Web Runtime, Build & Tests** | `npm run verify:alarm-lock` **PASS (`7/7`)**; `npx tsc --noEmit` **PASS (`0` errors)**; `npm test` **PASS (`373/373` across `51` suites)**; `expensive-device-reality-audit.test.ts` **PASS (`23/23`)**; `compile_applet` & `lint_applet` **PASS**. | `COMPLETE` |
| **Phases 1–7 Plugin Platform & Appearance Redo** | All Phases 1–7 engines, modular Web UI (`PluginBuilderView.tsx`, `PluginBuilderAppearanceTab.tsx`, `PluginBuilderBlockInspector.tsx`, `AppearanceMediaStudioPanel.tsx`, `IsolatedPluginSlotSection.tsx`, `PluginRunnerModal.tsx`, `PluginsWorkspaceView.tsx`) and Native Kotlin 1:1 components (`PluginHostContributionsEngine.kt`, `PluginAppearanceAndMediaEngine.kt`, `PluginHostAndAppearanceComponents.kt`, `TodayScreen.kt`, `TimeBlockingScreen.kt`, `PluginsScreens.kt`, `SanctuaryViewModel.kt`) verified on disk (`{{host.*}}` interpolation fixed, `"Deterministic Non-AI Extraction"` restored, `assets/web/` ~33 MB bloat purged). | `COMPLETE` (Web) / `COMPLETE_ON_DISK` (Native) |
| **Container Android Toolchain** | `java`, `javac`, `gradle`, `adb`, `apksigner` absent. **Strict rule active: do NOT install JDK/SDK/deps without explicit permission.** | `BLOCKED` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` (`PROTECTED`) | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + Vault `STORAGE_VERSION = 25` + isolated `filesDir/cairn_plugins_v1` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` | N/A | `3.5.0` | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4 |

---

## 3. Master Phased Plan (`docs/PHASE_0_REPORT.md` – `docs/PHASE_7_REPORT.md`)
- **Phases 0–5 (`COMPLETE` on Web / `COMPLETE_ON_DISK` on Native):** Audit, shared contract, isolated store & engine, visual builder, drag-and-drop & 15-entry history, autosave recovery, multi-screen navigation & Tier-2 inline tools.
- **Phase 6 (`COMPLETE` on Web / `COMPLETE_ON_DISK` on Native):** Safe Host Contributions (redacted projections with `{{host.*}}` preservation, 8 error-isolated host slots, federated local search, confirmed 3/60s rate-limited command broker). See `docs/PHASE_6_REPORT.md`.
- **Phase 7 (`COMPLETE` on Web / `COMPLETE_ON_DISK` on Native):** Declarative Appearance & Media Extensions (WCAG AA theme pack auditor + auto-rollback, allowlisted local font packs + `0.9x..2.0x` scaling, <=350ms motion presets + reduced motion, offline non-alarm audio chimes, guarded ringtone API, watch dial catalog). See `docs/PHASE_7_REPORT.md`.
- **Milestone 23 (`BLOCKED` / `CI GATED`):** Native Gradle compilation, JUnit/Robolectric verification (`#01–#85+`), lint, signed APK assembly (`.local-signing/`), and physical phone QA.

---

## 4. Protected Boundaries & Contract Invariants
- **Never Modify:** `native/.../alarms/*`, `DirectBootAlarmCodec.kt`, `native/.../data/*`, `native/app/schemas/*`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, `src/types/index.ts`, `storagePersistence.ts` (`STORAGE_VERSION = 25`), or the 7 Web `verify:alarm-lock` files.
- **UI Contract Rules:** Zero `Color.White`, `Color.Black`, `Color(0x`, or `FontWeight.Black` outside `ui/theme/`. Minimum `48.dp` touch targets (`44px` on Web). Zero gradients, zero blur overlays, zero `rounded-full` pills.
