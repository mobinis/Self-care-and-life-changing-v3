# Current Testing & Verification Truth — BloomQuest / Cairn

Status: **Canonical Current Source of Truth** (`CONFIRMED` from direct execution on 2026-12-05)

---

## 1. Environment Reality in This Workspace

- **Node.js & Tooling:** Node / `npm` (`package-lock.json` canonical per `DEC-009`), `python3`, `bun`, and headless Chromium (`playwright-cli`) are available — `CONFIRMED`.
- **Java / Android SDK:** `JAVA_HOME` empty, `java`/`javac`/`gradle`/`adb`/`aapt2`/`apksigner` **NOT installed**, `ANDROID_HOME`/`ANDROID_SDK_ROOT` empty, `.local-signing/` absent — `CONFIRMED` (`BLOCKED` for all native Gradle, Kotlin compile, lint, and APK verification). `native/gradlew` has executable permissions (`-rwxr-xr-x`).
- **Git:** No `.git` inside `/app/applet` (`GIT=NO`); upstream `origin/main` reached `f97a299eb274408dc26403b63867d92dea617e24`.

---

## 2. Executed Commands & Observed Results (2026-12-05)

| Check / Command | Scope | Result | Status | Notes |
|---|---|---|---|---|
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files in `src/` | **7 / 7 match baseline SHA-256** | `CONFIRMED` | `scripts/verify-alarm-lock.mjs` exits `0` |
| `npm test` (`npx tsx --test tests/*.test.ts`) | `47` top-level test files (incl. `pluginPlatformParity.test.ts` & `timeBlockTimerAndWaveParity.test.ts`) | **348 / 348 PASS (`0` fail, `0` skipped)** | `CONFIRMED` | Runs Node built-in `node:test` via `tsx` |
| `npx tsc --noEmit` / `lint_applet` | TypeScript static typecheck across project | **0 errors** | `CONFIRMED` | Clean exit `0` |
| `npm run build` (`tsc && vite build`) | Production Web & Workbox PWA build -> `dist/` | **PASS** (includes `bloomplugin` precache) | `CONFIRMED` | Re-verified post-final edit (`dist/` is `.gitignore`d) |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Static device reality audit (`23` checks across `4` suites) | **23 / 23 PASS (`0` fail)** | `CONFIRMED` | Confirms `app/` clean, `native/` zero WebView, `/api/apk-status` + `404` APK safety |
| `playwright-cli` Headless Chromium QA | Desktop (`1440x900`) & Mobile (`390x844`) on `http://localhost:3000` | **0 console/page errors** | `CONFIRMED` | Verified `Plugins & Studio`, `.bloomplugin` load -> deny-by-default enable -> `Today` slot, Visual Builder, Time Blocking, Downloads modal |

---

## 3. Blocked Verification Suites (`BLOCKED` in Current Container)

| Check / Command | Why Blocked | Required Environment | Status |
|---|---|---|---|
| `./native/gradlew -p native compileDebugKotlin` | Missing JDK 17 (`JAVA_HOME`) and Android SDK 36 (`ANDROID_HOME`) | JDK 17 + Android SDK `platforms;android-36` + `build-tools;36.0.0` (e.g. `.github/workflows/native.yml`) | `BLOCKED` |
| `./native/gradlew -p native testDebugUnitTest --no-daemon` | Same missing JDK 17 + Android SDK 36 (`32` test files incl. `PluginPlatformContractTest.kt` & `TimeBlockTimerAndWaveParityTest.kt` await execution) | Same | `BLOCKED` |
| `./native/gradlew -p native lintDebug --no-daemon` | Same missing JDK 17 + Android SDK 36 | Same | `BLOCKED` |
| `./native/gradlew -p native assembleDebug` / `assembleRelease` | Same + `.local-signing/cairn-release.keystore` absent in workspace | JDK 17 + SDK 36 (+ restored keystore for release) | `BLOCKED` |
| `RoomMigrationContractTest` (`2.json -> 4.json`) | Part of `testDebugUnitTest`; additionally **`schemas/1.json` is absent** (`2.json`, `3.json`, `4.json` exist) | JDK 17 + Android SDK 36 | `BLOCKED` (partial schema gap) |
| Android instrumentation tests (`androidTest`) | **`native/app/src/androidTest` does not exist**; no emulator/device/`adb`/`/dev/kvm` | Write instrumentation tests + emulator/device | `BLOCKED` (not implemented + no device) |
| Physical-device alarm, Direct Boot, Doze, DND, R8 runtime (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `A1–A13`) | No physical Android phone or APK runtime verified in this environment | Real physical Android device + signed APK | `BLOCKED` (`needs phone test`) |

---

## 4. Historical Conflict Resolution (`DOCUMENTED-CONFLICT`)

- Archived docs (`docs/archive/root-docs/TESTING.md`, `RELEASE_CHECKLIST.md`) reflect historical `22/22` and `v19` states.
- Some earlier handoff sections (`2026-11-28` / `2026-12-03`) recorded transient container builds (`122/122`, `165/165`, `app-debug.apk` `47ad128d...`). In the current container (`2026-12-04`–`2026-12-05`), no JDK/Android SDK/APK binaries exist, so ALL native compile/test/lint/APK/device items remain strictly **`BLOCKED`** until re-executed in a provisioned Android runner.

---

## 5. Companion QA Specifications (Preserved in `docs/`)

- `docs/SELFTEST_SPEC.md` — in-app `A1–A13`, `AD1–AD20`, `FEAT_*`, and 8-route Screen Tour specification.
- `docs/PHONE_TEST_CHECKLIST.md` & `docs/PHONE_TEST_LIST.md` — physical-device `C1–C18` & `GD1–GD20` verification checklists.
- `docs/ANDROID_COMPLETENESS_CHECKLIST.md` & `docs/ANDROID_COMPLETENESS.md` — 160-item Android readiness rubric & matrix.
