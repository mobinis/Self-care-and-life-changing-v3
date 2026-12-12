# AI Current State — Cairn / BloomQuest (v3.5.0)

Last Verified: 2026-12-11 (**`375/375` WEB UNIT TESTS PASS ACROSS `50` SUITES (`52` TEST FILES), `23/23 PASS` ON `expensive-device-reality-audit.test.ts`, ALARM LOCK `7/7`, NATIVE PURE-KOTLIN JVM 17 VERIFICATION `208/208 PASS` ACROSS `23` SUITES (`87/87` `PluginPlatformContractTest` `#01–#90` + `121/121` DOMAIN/PARITY TESTS) VIA CHUNKED `kotlinc 2.0.21`; FULL AGP/KSP/ANDROID SDK 36 GRADLE, ROBOLECTRIC (`10` SUITES), SIGNED RELEASE APK & PHYSICAL PHONE QA REMAIN `BLOCKED` ON EXTERNAL `>= 8 GiB` RUNNER / CI**)

---

## 1. Repository, Git & Toolchain State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`main`) | `CONFIRMED` |
| **Local Workspace `.git` & `local.properties`** | Absent (`NO_GIT`); `native/local.properties` absent; `/tmp/cairn-checkpoints` cleared after sync. | `CONFIRMED` |
| **Web Runtime, Build & Tests** | `npm run verify:alarm-lock` **PASS (`7/7`)**; `npx tsc --noEmit` **PASS (`0` errors)**; `npm test` **PASS (`375/375` across `50` suites / `52` files)**; `npm run build`, `compile_applet` & `lint_applet` **PASS**. | `COMPLETE` |
| **Expensive-Device Reality Audit** | `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` **`23/23 PASS`** across `4` suites (`app/src/main/assets/web/` clean of ZIP bloat). | `PASS` (`23/23`) |
| **Native Pure-Kotlin JVM 17 Compilation & Tests** | Installed OpenJDK `17.0.21.1` + `kotlinc 2.0.21` (`/opt/kotlin-cli`, `90 MiB`) + JUnit/kotlinx Maven JARs (`/tmp/kotlinc_deps`, `2.5 MiB`) per explicit user authorization: **compiled `33/34` `domain/*.kt` + `9/9` `plugins/*.kt` + `ui/theme/{Color,Type,ThemePresets}.kt` (`0` errors)** and passed **`208/208` JUnit tests across `23` native suites** (`87/87` `PluginPlatformContractTest` `#01–#90` + `121/121` domain/parity tests); fixed 4 pre-existing compiler errors + stale Phase 1–4 assertions in `PluginPlatformContractTest.kt` and synced 6 stale generated files in `docs/plugin-context/`. | `PASS` (`208/208` JVM) |
| **Container Limits & External Resources** | Container has `4,096 MiB` total RAM / `0` swap on an in-RAM `overlay` filesystem (`2,623 MiB` free) and zero external cloud/VM/Git CLI tools (`gh`, `gcloud`, `aws`, `az`, `ssh`, `docker`, `podman` absent). Cannot auto-provision external `>= 8 GiB` VMs or survive full AGP + KSP + Android SDK 36 (`1.5 GiB+` disk cache + heap = OOM). Full `:app:testDebugUnitTest` (incl. `10` Android/Room/Robolectric suites), `:app:lintDebug`, and `.bloomplugin` / APK assembly require `.github/workflows/native.yml` or user's external `>= 8 GiB` host. | `BLOCKED` (Full AGP / SDK / Signing / Phone) |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` (`PROTECTED`) | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + Vault `STORAGE_VERSION = 25` + isolated `filesDir/cairn_plugins_v1` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` | N/A | `3.5.0` | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4 |

---

## 3. Master Phased Plan (`docs/PHASE_0_REPORT.md` – `docs/PHASE_8_REPORT.md`)
- **Phases 0–5 (`COMPLETE` on Web / `JVM_VERIFIED` Pure Kotlin + `COMPLETE_ON_DISK` Compose):** Audit, shared contract, isolated store & engine, visual builder, drag-and-drop & 15-entry history, autosave recovery, multi-screen navigation & Tier-2 inline tools.
- **Phase 6 (`COMPLETE` on Web / `JVM_VERIFIED` Domain + `COMPLETE_ON_DISK` Compose):** Safe Host Contributions (redacted projections with `{{host.*}}` preservation, 8 error-isolated host slots, federated local search, confirmed 3/60s rate-limited command broker). See `docs/PHASE_6_REPORT.md`.
- **Phase 7 (`COMPLETE` on Web / `JVM_VERIFIED` Domain + `COMPLETE_ON_DISK` Compose):** Declarative Appearance & Media Extensions (WCAG AA theme pack auditor + auto-rollback, allowlisted local font packs + `0.9x..2.0x` scaling, <=350ms motion presets + reduced motion, offline non-alarm audio chimes, guarded ringtone API, watch dial catalog). See `docs/PHASE_7_REPORT.md`.
- **Phase 8 (`COMPLETE` on Web / `JVM_VERIFIED` ThemePresets & `#90` + `COMPLETE_ON_DISK` Compose):** Full End-to-End Web & Native Parity, Accessibility (`0.85f..2.0f` scale, Dark Mode, Reduced Motion, `44px`/`48dp` targets), Process-Death / Reload Recovery, Fresh-AI 19-Section Context Export Parity, and Deep Audit. See `docs/PHASE_8_REPORT.md`.
- **Milestone 24 (`PARTIAL_PASS_IN_SANDBOX` / `CI GATED`):** `23/33` pure-Kotlin Native JUnit suites (`208/208` tests) verified live on OpenJDK 17 + `kotlinc 2.0.21`; remaining `10` Android/Room/Robolectric/`BuildConfig` suites, Compose UI compilation, `:app:lintDebug`, signed release APK (`.local-signing/`), and physical phone QA require external `>= 8 GiB` CI (`.github/workflows/native.yml`) or user hardware.

---

## 4. Protected Boundaries & Contract Invariants
- **Never Modify:** `native/.../alarms/*`, `DirectBootAlarmCodec.kt`, `native/.../data/*`, `native/app/schemas/*`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, `src/types/index.ts`, `storagePersistence.ts` (`STORAGE_VERSION = 25`), or the 7 Web `verify:alarm-lock` files.
- **UI Contract Rules:** Zero `Color.White`, `Color.Black`, `Color(0x`, or `FontWeight.Black` outside `ui/theme/`. Minimum `48.dp` touch targets (`44px` on Web). Zero gradients, zero blur overlays, zero `rounded-full` pills.
