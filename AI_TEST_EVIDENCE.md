# AI Test Evidence — BloomQuest / Cairn

Verified: 2026-12-05 (**SIGNED DEBUG APK BUILT & VERIFIED:** `:app:testDebugUnitTest` **`176 / 176` PASS** across **`32` suites**, `:app:lintDebug` **`0` errors** (`86` warnings, `1` info), `:app:assembleDebug` **PASS** -> `Cairn-v3.5.0-debug.apk` (`23,356,465` B, v2+v3 verified, staged `/downloads/Cairn-v3.5.0-debug.apk` + Gofile `https://gofile.io/d/lTIjvjqJ`), `:app:assembleRelease` (`lintVitalRelease` + `minifyReleaseWithR8` + `shrinkReleaseRes`) **PASS** (`app-release-unsigned.apk` `3,641,483` B), `npm test` **`348/348` PASS**, `npx tsc --noEmit` **`0` errors**, `vite build` **PASS**, `npm run verify:alarm-lock` **`7/7` OK**, Chromium QA `0` errors; **Signed Release APK = `BLOCKED`** (`.local-signing/` absent per `DEC-006`); **Physical Device QA = `BLOCKED` (`needs phone test`)**)

---

## 1. Environment Reality (Observed `2026-12-05`)

- **Host OS & Node:** Linux container, Node / `npm` (`package-lock.json`), `python3`, `node_modules/` installed, Playwright Chromium available. `.git` is absent inside `/app/applet` (`GIT=NO`).
- **Java / Android Toolchain (`CONFIRMED` Installed for Debug & R8 Compilation):**
  - OpenJDK `17.0.21.1+2` at `/opt/jdk-17`
  - Android SDK at `/opt/android-sdk` (`platform-tools`, `platforms;android-35`, `platforms;android-36`, `build-tools;36.0.0`, `build-tools;34.0.0`)
  - Gradle `8.10.2` (daemons stopped cleanly via `--stop`)
  - `native/local.properties`: **`ABSENT`**
  - `.local-signing/` and `native/.local-signing/`: **`ABSENT`** (Release signing remains **`BLOCKED`** per `DEC-006`)
  - `adb` attached device / `/dev/kvm` / `native/app/src/androidTest/`: **`ABSENT`** (Device/emulator QA remains **`BLOCKED` (`needs phone test`)**)

---

## 2. Executed Commands & Observed Outputs (`2026-12-05`)

### A. Native Android Gradle Verification & APK Inspection (`CONFIRMED`)

| Command / Check | Scope | Observed Result (`2026-12-05`) | Status |
|---|---|---|---|
| `sh native/gradlew -p native testDebugUnitTest --no-daemon` | All `32` native JUnit 4 suites (incl. `PluginPlatformContractTest`, `TimeBlockTimerAndWaveParityTest`, `TimeBlockLifecycleParityTest`, `Chunk3UiAndWidgetContractTest`, `WholeAppPolishContractTest`) | **`176 / 176` PASS, `0` fail, `0` errors, `0` skipped** | **`COMPLETE`** |
| `sh native/gradlew -p native lintDebug --no-daemon` | Android Lint across `debug`, `unitTest`, `androidTest` lint models | **PASS (`0` errors, `86` warnings, `1` info)** | **`COMPLETE`** |
| `sh native/gradlew -p native assembleDebug --no-daemon` | Signed Debug APK (`native/debug-only.keystore`) | **PASS** -> `native/app/build/outputs/apk/debug/app-debug.apk` (`23,356,465` B, SHA-256 `2079a1a7adc8a982077ce6d9db0b9f5dab943910f7bbf81f1cdfb499c1ed3946`) | **`COMPLETE`** |
| `aapt2 dump badging` / `zipalign -c -v 4` / `apksigner verify` / `unzip -l` | APK manifest, alignment, signature, asset purity | `io.github.mobinis.cairn`, `versionCode=36`, `versionName=3.5.0`, `minSdk=26`, `targetSdk=36`, label `Cairn`; `zipalign` OK; `apksigner` Verified v2+v3 (`CN=SelfCareHero Debug`, cert SHA-256 `1d7d2ecb97ab4b799cac1259369c9e98368cb41d273d252423350983bd99fe48`); **0** `.html`/`.js`/`WebView`; `sample_plugins/daily-calm-checkin.bloomplugin` & Room `schemas/{2,3,4}.json` present | **`COMPLETE`** |
| `sh native/gradlew -p native assembleRelease --no-daemon` | Release Kotlin/KSP, `lintVitalRelease`, R8 minify & resource shrink | **PASS** (`app-release-unsigned.apk` `3,641,483` B; **NOT signed or distributed** because `.local-signing/cairn-release.keystore` is absent) | **`COMPLETE`** (compile/R8 only) |

### B. Web Parity, Contract Fixtures, Packaging & Server/Browser QA (`COMPLETE`)

| Command / Check | Scope | Observed Result (`2026-12-05`) | Status |
|---|---|---|---|
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files in `src/` | **`7 / 7` OK** (`[ALARM-LOCK OK]`, `exit 0`) | **`COMPLETE`** |
| `npx tsc --noEmit` | Project-wide TypeScript static typecheck | **`0` errors** (`exit 0`) | **`COMPLETE`** |
| `npm test` | All `47` Web & parity test files | **`348 / 348` PASS, `0` fail, `0` skipped** | **`COMPLETE`** |
| `npm run build` (`vite build`) | Production bundle compilation (`dist/`) | **PASS** (`23` PWA precache entries incl. `daily-calm-checkin.bloomplugin`) | **`COMPLETE`** |
| `curl` Gofile & local server (`localhost:3000`) + `playwright-cli` (`1440x900`) | Gofile upload `https://gofile.io/d/lTIjvjqJ`, `GET /api/apk-status`, `HEAD /downloads/Cairn-v3.5.0-debug.apk`, Downloads modal | Gofile HTTP `200`; `/api/apk-status` `200` (`debugApkAvailable: true`, `apkAvailable: false`); `HEAD` APK `200` (`23356465` B); Chromium `0` console/page errors | **`COMPLETE`** |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Static device reality & `/api/apk-status` audit (`4` suites) | **`22 / 23` PASS** (`ApkExportModal`, `HeaderBar`, `/api/apk-status`, `package_deliverables` PASS; 1 pre-existing fail on untouched frozen `app/src/main/assets/web` zip check) | **`COMPLETE`** (with known frozen `app/` exception) |

---

## 3. Blocked Verification Suites (`BLOCKED`)

| Check / Command | Why Blocked | Required Environment / Action | Status |
|---|---|---|---|
| **Signed Release APK Signing & Distribution (`Cairn-v3.5.0-release.apk`)** | `.local-signing/cairn-release.keystore` (`DEC-006`) is absent in workspace | User supplies offline `.local-signing/cairn-release.keystore` + runs `scripts/build_native_signed_apk.sh` | **`BLOCKED`** |
| **`RoomMigrationContractTest` (`schemas/1.json -> 2.json`)** | `native/app/schemas/.../1.json` is absent (`2.json`, `3.json`, `4.json` exist and pass `2->3->4`) | Export/provide historical v1 schema JSON if `v1 -> v2` test coverage is needed | **`BLOCKED`** (partial schema gap) |
| **Android Instrumentation (`androidTest`) & Physical Phone QA (`C1–C18`, `GD1–GD20`, Direct Boot, TalkBack, Doze/DND, R8 runtime)** | Zero `adb` device, zero `/dev/kvm`, zero `native/app/src/androidTest/` | Physical Android phone + `Cairn-v3.5.0-debug.apk` (or offline release APK) | **`BLOCKED`** (`needs phone test`) |

