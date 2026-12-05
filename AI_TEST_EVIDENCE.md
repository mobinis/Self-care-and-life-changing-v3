# AI Test Evidence — BloomQuest / Cairn

Verified: 2026-12-04 (**LIVE CONFIRMED** in current container for Batch 8 Web Preview Parity + Shared `v25` Contract: `npm test` **`341/341` PASS** across `46` suites incl. `tests/timeBlockTimerAndWaveParity.test.ts` `5/5`, `bun x tsc --noEmit` **`0` errors**, `vite build` **PASS**, `npm run verify:alarm-lock` **`7/7` OK**, `expensive-device-reality-audit.test.ts` **`23/23` PASS**, Headless Chromium (`playwright-cli` `1280x800` & `390x844`) **0 console/page errors**; **Native Kotlin Compile / Gradle Unit Tests / Android Lint / APK / Device QA = `BLOCKED`** in container due to missing JDK/Android SDK/Gradle/ADB/APK)

---

## 1. Environment Reality (Observed `2026-12-04`)

- **Host OS & Node:** Linux container, Node / `npm` (`package-lock.json`) / `bun`, `node_modules/` installed, Playwright Chromium available. `.git` is absent inside `/app/applet` (`GIT=NO`).
- **Java / Android Toolchain (`BLOCKED` in Current Container):**
  - `command -v java javac gradle adb aapt2 apksigner` -> ALL **`MISSING`**.
  - `/opt/android-sdk` -> **`MISSING`**.
  - `native/app/build/outputs/apk/debug/app-debug.apk` -> **`MISSING`**.
  - `native/local.properties` -> **`ABSENT`**.
  - `.local-signing/` and `native/.local-signing/` -> **`ABSENT`**.

---

## 2. Executed Commands & Observed Outputs (`2026-12-04`)

### A. Web Parity, Contract Fixture, TypeScript, Build & Protected Boundary Checks (`COMPLETE`)

| Command / Check | Scope | Observed Result (`2026-12-04`) | Status |
|---|---|---|---|
| `npx --yes tsx --test tests/timeBlockTimerAndWaveParity.test.ts` | Shared `timeblocking-contract-v25.json` (`21` cases), `timeBlockTimerEngine.ts`, `timeBlockLifecycle.ts`, `timeBlockingAnalytics.ts`, UI Ink & Ember invariants | **`5 / 5` PASS, `0` fail, `0` skipped** | **`COMPLETE`** |
| `npm test` | All `46` Web & parity test files | **`341 / 341` PASS, `0` fail, `0` skipped** | **`COMPLETE`** |
| `lint_applet` (`bun x tsc --noEmit`) | Project-wide TypeScript static typecheck | **`0` errors** (`exit 0`) | **`COMPLETE`** |
| `compile_applet` (`vite build`) | Production bundle compilation | **PASS** (`Build succeeded - the applet is compiled`) | **`COMPLETE`** |
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files (`scripts/verify-alarm-lock.mjs`) | **`7 / 7` OK** (`[ALARM-LOCK OK]`, `exit 0`) | **`COMPLETE`** |
| `npx --yes tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Device reality & protected-boundary static audit (`4` suites) | **`23 / 23` PASS, `0` fail** | **`COMPLETE`** |
| Protected Boundary SHA-256 & Mtime Audit | 28 native/web protected files listed in `docs/BATCH8_IMPLEMENTATION_RECORD.md` | Zero edits made during Batch 8 (timestamps pre-session `02:57 UTC`; `AlarmKlaxonPlayer.kt`, `AlarmReceiver.kt`, `AlarmWatchdogWorker.kt`, `BootReceiver.kt`, `NativeAlarmScheduler.kt` table transcription typos in `BATCH8_IMPLEMENTATION_RECORD.md` corrected to exact disk SHA-256) | **`COMPLETE`** |

### B. Headless Chromium Runtime Verification (`playwright-cli` against `http://localhost:3000`) (`COMPLETE`)

| Check | Viewport | Observed Outcome | Status |
|---|---|---|---|
| Navigation -> `Time Blocking` -> Default `Plan` canvas | `1280x800` | `waveTabSelected=true` (`Wave Horizon` is default, replacing giant calendar); `0` console/page errors | **`COMPLETE`** |
| Future Horizon (`Copy Day -> Next`) & `Radial Dial` view | `1280x800` | Today blocks copy cleanly to Tomorrow; 24h SVG `Radial Dial` renders `2` arc paths cleanly with unclipped cardinal hour labels (`00:00`, `06:00`, `12:00`, `18:00`) | **`COMPLETE`** |
| Live Timer + Reload Persistence + Finish Session | `1280x800` | Clicking `Start Timer` from Wave Horizon / Dial immediately opens `FocusSessionModal`; `Short Rest`, `Back to Work`, `Pause`, full `page.reload()` (`Restored timer across reload`), and `Finish Session` (`#focus-logged-minutes` = `22` -> `Completed`) all persisted | **`COMPLETE`** |
| `Review` Tab + Past-Time Log + Energy Check-Ins | `1280x800` | `Log past time` dialog (`role="dialog"`) captures `steady -> high` energy pair and renders `Review Insights & Energy Patterns` | **`COMPLETE`** |
| Responsive Mobile Layout & Plan Toolbar Wrapping | `390x844` | Fixed `overflow-x-auto` clipping `"Shutdown"` button -> `flex-wrap`; re-verified screenshot `.playwright-cli/r5-plan-mobile.png` shows `Ideas`, `Split`, `Unplanned`, and `Shutdown` unclipped across 2 clean rows with `0px` horizontal overflow and `0` console errors | **`COMPLETE`** |

---

### C. Native Android Verification (`BLOCKED` in Current Container)

| Category | Exact Suite / Target | Blocker | Status |
|---|---|---|---|
| **Native Kotlin Compile & KSP** | `./native/gradlew -p native compileDebugKotlin` | No JDK (`java`/`javac`), no Android SDK 36, no Gradle runtime installed in container | **`BLOCKED`** |
| **Native JUnit 4 Unit Suites (`31` suites incl. `TimeBlockTimerAndWaveParityTest.kt`)** | `./native/gradlew -p native testDebugUnitTest` | Missing JDK 17 + Android SDK 36 in container | **`BLOCKED`** |
| **Native Android Lint** | `./native/gradlew -p native lintDebug` | Missing JDK 17 + Android SDK 36 in container | **`BLOCKED`** |
| **Native Debug & Release APK Assembly** | `./native/gradlew -p native assembleDebug` / `assembleRelease` | Missing JDK 17 + Android SDK 36; `.local-signing/` release keystore absent | **`BLOCKED`** |
| **Emulator / Physical Device / TalkBack / Direct Boot / Process Death** | `adb`, Instrumentation, `PHONE_TEST_CHECKLIST.md` (`C1–C18`, `GD1–GD20`), Direct Boot reboot | Zero `adb` binary, zero devices, zero `/dev/kvm`, zero `androidTest/` | **`BLOCKED`** |
