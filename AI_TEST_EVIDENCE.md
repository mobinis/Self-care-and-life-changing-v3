# AI Test Evidence — BloomQuest / Cairn

Last Audited: 2026-12-10 (Phases 1–7 Comprehensive Redo, Parity Audit & Bundle Verification)

---

## 1. Environment Reality (Observed `2026-12-10`)

- **Workspace:** `/app/applet` (`.git` absent; `native/local.properties` absent).
- **Java / Android Toolchain:** **ABSENT** on current container (`command -v java javac gradle adb apksigner` -> `NONE_FOUND`; `NO_LOCAL_APK`). Intentionally **NOT installed** per user instruction (*"do not installs sdk jdk or any other dependencies without explicite permission"*). All native Gradle/JVM/APK checks remain `BLOCKED` / `NOT_RUN`.
- **Static Kotlin Integrity Verification:** Balanced braces (`{ == }`), Ink & Ember token compliance (`0` raw `Color.White`/`Color.Black`/`Color(0x`/`FontWeight.Black`), verified `CairnIcons.*` references, `storeLock`/`.tmp`/`renameTo`, `pluginIoDispatcher`, `savedStateHandle["selectedPluginId"]`, and Phase 5/6/7 UI + contract parity markers verified across all `.kt` files.

---

## 2. Verified Checks (`2026-12-10`)

| Command / Check | Scope | Result | Notes |
|---|---|---|---|
| `npm run verify:alarm-lock` | 7 protected Web alarm/bridge/media files | **`PASS` (`7 / 7`)** | Exact baseline SHA-256 match |
| `npx tsc --noEmit` | Web TypeScript typecheck | **`PASS` (`0` errors)** | Zero compilation errors across `src/` & `tests/` |
| `npm test` | Full Web Node test suite (`51` suites) | **`PASS` (`373 / 373`)** | Includes `pluginPlatformParity.test.ts` (`8/8`), `pluginPhase2Phase3.test.ts` (`5/5`), `pluginPhase4.test.ts` (`4/4`), `pluginPhase5.test.ts` (`3/3`), `pluginPhase6Phase7.test.ts` (`6/6`), `0` failed, `0` skipped |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Claim vs Reality + Asset Bundle Hygiene (`4` suites) | **`PASS` (`23 / 23`)** | Verifies zero ZIP bloat inside `app/src/main/assets/web/`, clean `/api/apk-status`, and `package_deliverables.py` parity |
| `compile_applet` & `lint_applet` | Production Vite build & lint | **`PASS`** | Verified clean build & lint |
| `playwright-cli` (`1440x900` & `390x844`) | Headless Chromium UI E2E audit across Today slots, Plugins Studio segmented switcher (`Add-On Library & Slots` / `Appearance & Media Packs`), Contrast Auto-Rollback, Font Scale, Non-Alarm Chime, Watch Dial, 3-step Visual Builder & Runner | **`PASS` (`0` console errors / `0` warnings)** | Verified desktop & mobile responsiveness (`scrollWidth <= innerWidth`) |
| Native `:app:compileDebugKotlin` / `:app:testDebugUnitTest` / `:app:lintDebug` / `:app:assembleDebug` / `:app:assembleRelease` | Native Kotlin, unit/Robolectric suites, lint, Debug & Signed Release APKs | **`BLOCKED` / `NOT_RUN`** | Missing JDK 17, Android SDK 36, Gradle, and `.local-signing/` keystore; prohibited from installing without permission |
| Physical Device / Emulator / TalkBack / `GD1–GD20` | Real Android hardware & accessibility | **`NOT_RUN`** | Requires emulator or physical Android phone |

---

## 3. Protected Boundaries Verified Intact (`2026-12-10`)

- Confirmed `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/*` (`12` files), `data/*`, `schemas/{2,3,4}.json`, `AndroidManifest.xml`, `native/app/build.gradle.kts` (`io.github.mobinis.cairn`, `versionCode = 36`, `3.5.0`), `src/types/index.ts`, `storagePersistence.ts` (`STORAGE_VERSION = 25`), `app/` Java/Gradle sources, and all `7` `verify:alarm-lock` Web files remain untouched.
