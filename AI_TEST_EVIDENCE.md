# AI Test Evidence — BloomQuest / Cairn

Verified: 2026-12-05 (**LIVE CONFIRMED** in current container for Batch 8 Plugin Platform, Visual Drag-and-Drop Builder & Shared `plugin-contract-v1.json` + Time Blocking Parity: `npm test` **`348/348` PASS** across `47` suites incl. `tests/pluginPlatformParity.test.ts` `7/7` and `tests/timeBlockTimerAndWaveParity.test.ts` `5/5`, `bun x tsc --noEmit` **`0` errors**, `vite build` **PASS**, `npm run verify:alarm-lock` **`7/7` OK**, `expensive-device-reality-audit.test.ts` **`23/23` PASS**, Headless Chromium (`playwright-cli` `1440x900` & `390x844`) **0 console/page errors**; **Native Kotlin Compile / Gradle Unit Tests / Android Lint / APK / Device QA = `BLOCKED`** in container due to missing JDK/Android SDK/Gradle/ADB/APK)

---

## 1. Environment Reality (Observed `2026-12-05`)

- **Host OS & Node:** Linux container, Node / `npm` (`package-lock.json`) / `bun`, `node_modules/` installed, Playwright Chromium available. `.git` is absent inside `/app/applet` (`GIT=NO`).
- **Java / Android Toolchain (`BLOCKED` in Current Container):**
  - `command -v java javac gradle adb aapt2 apksigner` -> ALL **`MISSING`**.
  - `/opt/android-sdk` -> **`MISSING`**.
  - `native/app/build/outputs/apk/debug/app-debug.apk` -> **`MISSING`**.
  - `native/local.properties` -> **`ABSENT`**.
  - `.local-signing/` and `native/.local-signing/` -> **`ABSENT`**.

---

## 2. Executed Commands & Observed Outputs (`2026-12-05`)

### A. Web Parity, Contract Fixtures, TypeScript, Build & Protected Boundary Checks (`COMPLETE`)

| Command / Check | Scope | Observed Result (`2026-12-05`) | Status |
|---|---|---|---|
| `npx tsx --test tests/pluginPlatformParity.test.ts` | Shared `plugin-contract-v1.json`, canonical `daily-calm-checkin.bloomplugin` SHA-256 parity across `samples/`, `public/`, `native/assets/`, ZIP bomb/path-traversal/executable rejection, deny-by-default permissions, isolated `cairn_plugins_v1` storage + backup/restore, lifecycle/rollback/auto-quarantine, deterministic simulator, visual DnD + outline builder, nav routes, Ink & Ember tokens | **`7 / 7` PASS, `0` fail, `0` skipped** | **`COMPLETE`** |
| `npx tsx --test tests/timeBlockTimerAndWaveParity.test.ts` | Shared `timeblocking-contract-v25.json` (`21` cases), `timeBlockTimerEngine.ts`, `timeBlockLifecycle.ts`, `timeBlockingAnalytics.ts`, UI Ink & Ember invariants | **`5 / 5` PASS, `0` fail, `0` skipped** | **`COMPLETE`** |
| `npm test` | All `47` Web & parity test files | **`348 / 348` PASS, `0` fail, `0` skipped** | **`COMPLETE`** |
| `lint_applet` (`bun x tsc --noEmit`) | Project-wide TypeScript static typecheck | **`0` errors** (`exit 0`) | **`COMPLETE`** |
| `npm run build` / `compile_applet` (`vite build`) | Production bundle compilation (`dist/`) | **PASS** (`23` PWA precache entries incl. `daily-calm-checkin.bloomplugin`) | **`COMPLETE`** |
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files (`scripts/verify-alarm-lock.mjs`) | **`7 / 7` OK** (`[ALARM-LOCK OK]`, `exit 0`) | **`COMPLETE`** |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Device reality & protected-boundary static audit (`4` suites) | **`23 / 23` PASS, `0` fail** | **`COMPLETE`** |
| `python3 scripts/package_deliverables.py` + ZIP Audit | Web-and-Docs (`3,647,906` B) & Source-and-AndroidCI (`13,235,455` B, `674` entries incl. `samples/`) | **PASS** (zero `.apk`/`.local-signing/`, SHA-256 matched in `mirrors.json` & `README.txt`) | **`COMPLETE`** |
| Kotlin Lexer-Aware Delimiter & Symbol Audit | All `121` `.kt` files under `native/app/src/` after `PluginsScreens.kt` `rememberSaveable` fix | **`121` files, `0` errors**, `0` missing symbols or theme violations | **`COMPLETE`** (static) |
| Sample `.bloomplugin` SHA-256 Parity Audit | `samples/plugins/daily-calm-checkin.bloomplugin`, `public/assets/sample_plugins/daily-calm-checkin.bloomplugin`, `native/app/src/main/assets/sample_plugins/daily-calm-checkin.bloomplugin` | Byte-identical **`5,104` bytes**, SHA-256 `b83b11b4967ee881ee2a67cbc2bc182078b5ace940cd8352bc24d08cca1748b6` | **`COMPLETE`** |

### B. Headless Chromium Runtime Verification (`playwright-cli` against `http://localhost:3000`) (`COMPLETE`)

| Check | Viewport | Observed Outcome | Status |
|---|---|---|---|
| Batch 8 Time Blocking Runtime (`Wave Horizon`, `Radial Dial`, Epoch Timer + Reload, `Review Insights`, `390x844` Toolbar) | `1280x800` & `390x844` | Verified live `2026-12-04`; `0` console/page errors, `0px` horizontal overflow | **`COMPLETE`** |
| Speed Dial -> `Plugins & Studio` -> Load `.bloomplugin` -> Deny-by-Default Approval -> `Today` Slot -> Isolated Execution | `1440x900` & `390x844` | Verified live `2026-12-05`: `Load Sample .bloomplugin` staged `Daily Calm Check-In`, deny-by-default capability consent enabled it into `Today` Quick-Action slot, submitting `"5m calm breath reset"` updated `Recent Check-Ins (Isolated)` (`Executed declaratively within bounds`); `0` console/page errors | **`COMPLETE`** |
| Visual Drag-and-Drop Builder (`Accessible Outline / List`, Reorder, Undo/Redo, Save, Compile & Stage) & Downloads Hub Check | `1440x900` & `390x844` | Verified live `2026-12-05` after final restart: switched `Visual Canvas (Drag & Drop)` <-> `Accessible Outline / List`, Downloads Hub displays honest `"No Local APK Binary"` + exact freshly packaged ZIP sizes, `scrollWidth <= innerWidth` = `true`, `0` console/page errors | **`COMPLETE`** |

---

### C. Native Android Verification (`BLOCKED` in Current Container)

| Category | Exact Suite / Target | Blocker | Status |
|---|---|---|---|
| **Native Kotlin Compile & KSP** | `./native/gradlew -p native compileDebugKotlin` | No JDK (`java`/`javac`), no Android SDK 36, no Gradle runtime installed in container | **`BLOCKED`** |
| **Native JUnit 4 Unit Suites (`32` suites incl. `PluginPlatformContractTest.kt` & `TimeBlockTimerAndWaveParityTest.kt`)** | `./native/gradlew -p native testDebugUnitTest` | Missing JDK 17 + Android SDK 36 in container | **`BLOCKED`** |
| **Native Android Lint** | `./native/gradlew -p native lintDebug` | Missing JDK 17 + Android SDK 36 in container | **`BLOCKED`** |
| **Native Debug & Release APK Assembly** | `./native/gradlew -p native assembleDebug` / `assembleRelease` | Missing JDK 17 + Android SDK 36; `.local-signing/` release keystore absent | **`BLOCKED`** |
| **Emulator / Physical Device / TalkBack / Direct Boot / Process Death** | `adb`, Instrumentation, `PHONE_TEST_CHECKLIST.md` (`C1–C18`, `GD1–GD20`), Direct Boot reboot | Zero `adb` binary, zero devices, zero `/dev/kvm`, zero `androidTest/` | **`BLOCKED`** |
