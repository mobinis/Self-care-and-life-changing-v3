# AI Current State — Cairn / BloomQuest (v3.5.0)

Last Verified: 2026-12-10 02:05 PST (**PHASE 4 COMPLETE ON WEB / COMPLETE_ON_DISK ON NATIVE — `364/364` UNIT TESTS ACROSS `49` SUITES (`8/8` PARITY, `5/5` PHASE 2/3, `4/4` PHASE 4), BROWSER E2E PASS (`0` ERRORS), ALARM LOCK `7/7`; NATIVE BUILD `BLOCKED` PENDING USER-APPROVED JDK 17 / ANDROID SDK PROVISIONING**)

---

## 1. Repository, Git & Toolchain State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`main` @ `973c142`, ahead of `f0245e0`) | `CONFIRMED` |
| **Local Workspace `.git` & `local.properties`** | Absent (`NO_GIT`; `test ! -e native/local.properties` = `OK`). | `CONFIRMED` |
| **Duplicate Native File Cleanup** | Stale `native/.../ui/components/PluginDeclarativeRenderer.kt` deleted (`PluginsScreens.kt` is canonical). Minor resource diff remains (`res/drawable/ic_launcher_background.xml` absent while `res/values/ic_launcher_background.xml` defines `#F6F5F2`). | `COMPLETE` |
| **Web Runtime, Build & Tests** | `npm run verify:alarm-lock` **PASS (`7/7`)**; `npx tsc --noEmit` **PASS (`0` errors)**; `npm test` **PASS (`364/364` across `49` suites)**; `tests/pluginPlatformParity.test.ts` **PASS (`8/8`)**; `tests/pluginPhase2Phase3.test.ts` **PASS (`5/5`)**; `tests/pluginPhase4.test.ts` **PASS (`4/4`)**; `compile_applet` & `lint_applet` **PASS**; Playwright Desktop (`1440x900`) & Mobile (`390x844`) **PASS (`0` console errors/warnings)**. | `COMPLETE` |
| **Web vs Native Plugin Contract, Builder & Drag/Outline/History** | Web (`src/plugins/*`, `src/components/plugins/*`, `TodayScreen.tsx`) & Native (`native/.../plugins/*`, `SanctuaryViewModel.kt`, `PluginsScreens.kt`, `PluginPlatformContractTest.kt` `#1–#82`) share 1:1 contract, hardening, 3-step guided builder, drag-and-drop & outline ops, recovery autosave, and 15-entry FIFO version history. | `COMPLETE` (Web) / `COMPLETE_ON_DISK` (Native) |
| **Container Android Toolchain** | `java`, `javac`, `gradle`, `adb`, `apksigner` are **currently absent** (`NONE_FOUND` / `TOOLCHAIN_MISSING`). **Do NOT install JDK/SDK until user instructs.** | `BLOCKED` |
| **Current Native APK Artifacts** | `native/app/build/outputs/apk/debug/app-debug.apk` **absent** (`NO_LOCAL_APK`). Native compilation/tests remain `NOT_RUN` / `UNVERIFIED` until toolchain is provisioned. | `UNVERIFIED` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` (`PROTECTED`) | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + Vault `STORAGE_VERSION = 25` + isolated `filesDir/cairn_plugins_v1` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` (`core` preset uses `io.github.mobinis.cairn`) | N/A | `3.5.0` (`STORAGE_VERSION = 25`, isolated `cairn_plugins_v1::`) | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4, `vite-plugin-pwa` |
| **Legacy `app/` / `android/`** | Frozen / disabled | N/A | Frozen | Must never be used for official native build |

---

## 3. Master Phased Plan (`docs/PHASE_0_REPORT.md` – `docs/PHASE_4_REPORT.md`)

- **Phase 0 (`COMPLETE`):** Authoritative audit, GitHub `973c142` vs `/app/applet` diff, Web `354/354` baseline verification, plugin schema conflict inventory.
- **Phase 1 (`COMPLETE` on Web & Disk; Native Build `BLOCKED`):** Shared plugin contract unified 1:1 with `HOST_COMPATIBILITY_PROFILE.json`. See `docs/PHASE_1_REPORT.md`.
- **Phase 2 (`COMPLETE_ON_DISK`; Native JVM `NOT_RUN` / `BLOCKED`):** Thread-safe `IsolatedPluginStore` (`storeLock` + `.tmp`/`renameTo`), `pluginIoDispatcher` + `savedStateHandle["selectedPluginId"]`, non-archived `[[WikiLink]]` target check, Contract Test #35 repaired + Tests #77–#79 added. See `docs/PHASE_2_REPORT.md`.
- **Phase 3 (`COMPLETE` on Web; `COMPLETE_ON_DISK` on Native):** Guided 3-step `PluginVisualEditorScreen`, starter `PluginFieldDef`/`note` auto-sync on `form`/`state_write`, shared plain-English helpers, interactive Live Preview, collapsible Advanced Controls. See `docs/PHASE_3_REPORT.md`.
- **Phase 4 (`COMPLETE` on Web; `COMPLETE_ON_DISK` on Native):** Full Drag & Drop + Accessible Outline Non-Drag Parity, relative palette placement, wrap/extract, duplicate subtree, safe child-promoting delete, 800ms debounced autosave/recovery prompt, and 15-entry FIFO version history with repeat dedupe. See `docs/PHASE_4_REPORT.md`.
- **Phase 5–9 (`NEXT` -> Phase 5):** Multi-screen nested hubs (routes, collections, links, search, timers, workflows, migrations, exports, test runner) -> Safe Host Contributions -> Declarative Appearance & Media -> Web/Native 1:1 parity -> Full Native, APK, Accessibility & Device verification.

---

## 4. Protected Boundaries & Contract Invariants

- **Never Modify:** `native/.../alarms/*`, `DirectBootAlarmCodec.kt`, `native/.../data/*`, `native/app/schemas/*`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, `native/gradle/libs.versions.toml`, `native/gradle.properties`, `.local-signing/`, `native/debug-only.keystore`, `src/types/index.ts`, or the 7 Web `verify:alarm-lock` files.
- **UI Contract Rules:** Zero `Color.White`, `Color.Black`, `Color(0x`, or `FontWeight.Black` outside `ui/theme/`. Minimum `48.dp` touch targets (`44px` on Web).
- **Toolchain Rule:** Do not install JDK or Android SDK until explicitly requested by the user.
