# AI Test Evidence — BloomQuest / Cairn

Last Audited: 2026-12-11 (Phase 8 End-to-End Parity, Accessibility, Recovery & Fresh-AI Context Export Verification Pass)

---

## 1. Environment Reality (Observed `2026-12-11`)

- **Workspace:** `/app/applet` (`.git` absent; `native/local.properties` absent; recoverable baseline saved at `/tmp/cairn-checkpoints/cairn-phase8-baseline-2026-12-11.tar.gz`).
- **Java / Android Toolchain:** **ABSENT** on current container (`command -v java javac gradle adb apksigner` -> `NONE_FOUND`; `NO_LOCAL_APK`). Intentionally **NOT installed** per user instruction (*"do not install JDK, Android SDK, Gradle, or adb unless I explicitly authorize it"*). All native Gradle/JVM/APK checks remain `BLOCKED` / `NOT_RUN`.
- **Static Kotlin Integrity Verification:** Balanced braces (`{ == }`), Ink & Ember token compliance (`0` raw `Color.White`/`Color.Black`/`Color(0x`/`FontWeight.Black`), verified `CairnIcons.*` references, `storeLock`/`.tmp`/`renameTo`, `pluginIoDispatcher`, `savedStateHandle["selectedPluginId"]`, and Phase 5/6/7/8 UI + contract parity markers verified across `.kt` files. Note unused `native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/PluginDeclarativeRenderer.kt` (`20K`, 0 imports) still sits on disk untouched.

---

## 2. Verified Checks (`2026-12-11`)

| Command / Check | Scope | Result | Notes |
|---|---|---|---|
| `npm run verify:alarm-lock` | 7 protected Web alarm/bridge/media files | **`PASS` (`7 / 7`)** | Exact baseline SHA-256 match |
| `npx tsc --noEmit` | Web TypeScript typecheck | **`PASS` (`0` errors)** | Zero compilation errors across `src/` & `tests/` |
| `npm test` | Full Web Node test suite (`51` suites) | **`PASS` (`379 / 379`)** | Includes `pluginPlatformParity.test.ts` (`8/8`), `pluginPhase2Phase3.test.ts` (`5/5`), `pluginPhase4.test.ts` (`4/4`), `pluginPhase5.test.ts` (`4/4`), `pluginPhase6Phase7.test.ts` (`6/6`), `pluginPhase8Parity.test.ts` (`5/5`), `0` failed, `0` skipped |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Claim vs Reality + Asset Bundle Hygiene (`4` suites) | **`FAIL` (`22 / 23`)** | Subtest `2.3` (`app/src/main/assets/web` ZIP bloat check) fails: `bloomquest-release.zip` (5.8M) and `downloads/` (12M) are still present on disk (retained without silent deletion; `22` other subtests pass) |
| `compile_applet` & `lint_applet` | Production Vite build & lint | **`PASS`** | Clean Vite build & ESLint validation |
| `playwright-cli` (`1440x900` & `390x844`) | Live Chromium behavioral audit on `http://localhost:3000`: 19-section Fresh-AI export spec preview & redaction banner, Theme Pack CSS variable dominance on `documentElement` + `body`, contrast auto-rollback, `2.00x` text scaling (`rootFontSize: 32px`), reduced-motion lock, post-reload theme/font/motion persistence in Dark Mode, and mobile `390x844` responsive layout | **`PASS` (`0` console errors / `0` warnings)** | Desktop `1440x900` + Mobile `390x844` (`scrollWidth === 390, innerWidth === 390, overflowPx === 0`) visually inspected via attached screenshots |
| Native `:app:compileDebugKotlin` / `:app:testDebugUnitTest` (`#01–#90`) / `:app:lintDebug` / `:app:assembleDebug` / `:app:assembleRelease` | Native Kotlin, unit/Robolectric suites, lint, Debug & Signed Release APKs | **`BLOCKED` / `NOT_RUN`** | Missing JDK 17, Android SDK 36, Gradle, and `.local-signing/` keystore; prohibited from installing without permission |
| Physical Device / Emulator / TalkBack / `GD1–GD20` | Real Android hardware & accessibility | **`NOT_RUN`** | Requires emulator or physical Android phone |
| Physical Device / Emulator / TalkBack / `GD1–GD20` | Real Android hardware & accessibility | **`NOT_RUN`** | Requires emulator or physical Android phone |

---

## 3. Protected Boundaries Verified Intact (`2026-12-11`)

- Confirmed `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/*` (`12` files), `data/*`, `schemas/{2,3,4}.json`, `AndroidManifest.xml`, `native/app/build.gradle.kts` (`io.github.mobinis.cairn`, `versionCode = 36`, `3.5.0`), `src/types/index.ts`, `storagePersistence.ts` (`STORAGE_VERSION = 25`), `app/` Java/Gradle sources, and all `7` `verify:alarm-lock` Web files remain untouched.
