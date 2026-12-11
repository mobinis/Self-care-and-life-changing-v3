# AI Current State — Cairn / BloomQuest (v3.5.0)

Last Verified: 2026-12-11 (**PHASE 8 END-TO-END PARITY, ACCESSIBILITY, PROCESS RECOVERY & FRESH-AI EXPORT COMPLETE ON WEB / COMPLETE_ON_DISK ON NATIVE — `379/379` WEB UNIT TESTS ACROSS `51` SUITES (`tests/pluginPhase8Parity.test.ts` `5/5`), `22/23 FAIL` ON `expensive-device-reality-audit.test.ts` (SUBTEST `2.3` RETAINED `assets/web/` ZIP BLOAT), BROWSER E2E PASS (`0` ERRORS) AT `2.0x` SCALE DARK MODE & MOBILE, ALARM LOCK `7/7`; NATIVE BUILD `BLOCKED` PENDING USER-APPROVED JDK 17 / ANDROID SDK PROVISIONING**)

---

## 1. Repository, Git & Toolchain State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`main`) | `CONFIRMED` |
| **Local Workspace `.git` & `local.properties`** | Absent (`NO_GIT`); recoverable tarball saved at `/tmp/cairn-checkpoints/cairn-phase8-baseline-2026-12-11.tar.gz`. | `CONFIRMED` |
| **Web Runtime, Build & Tests** | `npm run verify:alarm-lock` **PASS (`7/7`)**; `npx tsc --noEmit` **PASS (`0` errors)**; `npm test` **PASS (`379/379` across `51` suites)**; `compile_applet` & `lint_applet` **PASS**. | `COMPLETE` |
| **Expensive-Device Reality Audit** | `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` **`22/23 FAIL`** — Subtest `2.3` (`app/src/main/assets/web` ZIP bloat check) fails because `bloomquest-release.zip` (5.8M) and `downloads/` (12M) remain on disk (preserved intentionally without silent deletion). | `FAIL` (`22/23`) |
| **Phase 8 Parity, Accessibility & Fresh-AI Context Export** | Built 19-section Fresh-AI export specification (`generatePluginExportContext`, `ExportContextModal.tsx`, redaction self-test banner, 0 private state keys); ensured Tier-4 appearance CSS variable dominance onto both `documentElement.style` and `body.style` with persistent `reducedMotionEnabled`; wired `AppContext.tsx` theme bootloader to preserve theme pack, font scale (`0.9x..2.0x`), and reduced motion across dark mode toggles and reloads; added Light vs Dark palette authoring tabs in `PluginBuilderAppearanceTab.tsx`; scoped `HostCommandBroker` proposals strictly by slot/plugin ID; wired Native `ThemePresets.kt`, `Theme.kt`, `Type.kt` (`0.85f..2.0f` scale, `mapTier4FontPackToPresetId`, zero raw `Color.White`), `MainActivity.kt`, and `PluginPlatformContractTest.kt` (Test `#90`); verified E2E via `tests/pluginPhase8Parity.test.ts` (`5/5`) and headless Playwright CLI browser captures on Desktop and Mobile (`overflow: 0px`). | `COMPLETE` (Web) / `COMPLETE_ON_DISK` (Native) |
| **Container Android Toolchain** | `java`, `javac`, `gradle`, `adb`, `apksigner` absent. **Strict rule active: do NOT install JDK/SDK/deps without explicit permission.** | `BLOCKED` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` (`PROTECTED`) | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + Vault `STORAGE_VERSION = 25` + isolated `filesDir/cairn_plugins_v1` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` | N/A | `3.5.0` | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4 |

---

## 3. Master Phased Plan (`docs/PHASE_0_REPORT.md` – `docs/PHASE_8_REPORT.md`)
- **Phases 0–5 (`COMPLETE` on Web / `COMPLETE_ON_DISK` on Native):** Audit, shared contract, isolated store & engine, visual builder, drag-and-drop & 15-entry history, autosave recovery, multi-screen navigation & Tier-2 inline tools.
- **Phase 6 (`COMPLETE` on Web / `COMPLETE_ON_DISK` on Native):** Safe Host Contributions (redacted projections with `{{host.*}}` preservation, 8 error-isolated host slots, federated local search, confirmed 3/60s rate-limited command broker). See `docs/PHASE_6_REPORT.md`.
- **Phase 7 (`COMPLETE` on Web / `COMPLETE_ON_DISK` on Native):** Declarative Appearance & Media Extensions (WCAG AA theme pack auditor + auto-rollback, allowlisted local font packs + `0.9x..2.0x` scaling, <=350ms motion presets + reduced motion, offline non-alarm audio chimes, guarded ringtone API, watch dial catalog). See `docs/PHASE_7_REPORT.md`.
- **Phase 8 (`COMPLETE` on Web / `COMPLETE_ON_DISK` on Native):** Full End-to-End Web & Native Parity, Accessibility (`0.85f..2.0f` scale, Dark Mode, Reduced Motion, `44px`/`48dp` targets), Process-Death / Reload Recovery, Fresh-AI 19-Section Context Export Parity, and Deep Audit. See `docs/PHASE_8_REPORT.md`.
- **Milestone 23 (`BLOCKED` / `CI GATED`):** Native Gradle compilation, JUnit/Robolectric verification (`#01–#90+`), lint, signed APK assembly (`.local-signing/`), and physical phone QA.

---

## 4. Protected Boundaries & Contract Invariants
- **Never Modify:** `native/.../alarms/*`, `DirectBootAlarmCodec.kt`, `native/.../data/*`, `native/app/schemas/*`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, `src/types/index.ts`, `storagePersistence.ts` (`STORAGE_VERSION = 25`), or the 7 Web `verify:alarm-lock` files.
- **UI Contract Rules:** Zero `Color.White`, `Color.Black`, `Color(0x`, or `FontWeight.Black` outside `ui/theme/`. Minimum `48.dp` touch targets (`44px` on Web). Zero gradients, zero blur overlays, zero `rounded-full` pills.
