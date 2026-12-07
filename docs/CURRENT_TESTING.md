# Current Testing & Verification Truth — BloomQuest / Cairn

Status: **Canonical Current Source of Truth** (`CONFIRMED` from direct execution on 2026-12-05)

---

## 1. Environment Reality in This Workspace

- **Node.js & Tooling:** Node / `npm` (`package-lock.json` canonical per `DEC-009`), `python3`, `curl`, and headless Chromium (`playwright-cli`) are available — `CONFIRMED`.
- **Java / Android SDK (Provisioned in Container):** OpenJDK `17.0.21.1+2` (`/opt/jdk-17`), Android SDK (`platform-tools`, `platforms;android-35`, `platforms;android-36`, `build-tools;36.0.0`, `build-tools;34.0.0` at `/opt/android-sdk`), and Gradle `8.10.2` configured via shell environment (`native/local.properties` kept **ABSENT**; Gradle daemons stopped via `--stop`). `.local-signing/` remains **ABSENT** (release signing **`BLOCKED`**), and no physical phone/`adb`/KVM is attached (`needs phone test`).
- **Git:** No `.git` inside `/app/applet` (`GIT=NO`); upstream `origin/main` reached `f97a299eb274408dc26403b63867d92dea617e24`.

---

## 2. Executed Commands & Observed Results (2026-12-05)

| Check / Command | Scope | Result | Status | Notes |
|---|---|---|---|---|
| `sh native/gradlew -p native testDebugUnitTest --no-daemon` | `32` native JUnit 4 suites (incl. `PluginPlatformContractTest`, `TimeBlockTimerAndWaveParityTest`, `TimeBlockLifecycleParityTest`, `Chunk3UiAndWidgetContractTest`) | **176 / 176 PASS (`0` fail, `0` errors, `0` skipped)** | `CONFIRMED` | Executed cleanly with JDK 17 & SDK 36 |
| `sh native/gradlew -p native lintDebug --no-daemon` | Native Android Lint | **0 errors (`86` warnings, `1` info)** | `CONFIRMED` | Clean debug lint pass |
| `sh native/gradlew -p native assembleDebug --no-daemon` | Signed Debug APK (`native/debug-only.keystore`) | **PASS (`23,356,465` B)** | `CONFIRMED` | `aapt2`, `zipalign`, `apksigner` (v2+v3), zero `.html`/`.js`/`WebView` verified |
| `sh native/gradlew -p native assembleRelease --no-daemon` | Release R8 minify, resource shrink & `lintVitalRelease` | **PASS (`app-release-unsigned.apk` `3,641,483` B)** | `CONFIRMED` | Compile & R8 verification only; unsigned because `.local-signing/` is absent |
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files in `src/` | **7 / 7 match baseline SHA-256** | `CONFIRMED` | `scripts/verify-alarm-lock.mjs` exits `0` |
| `npm test` (`npx tsx --test tests/*.test.ts`) | `47` top-level test files | **348 / 348 PASS (`0` fail, `0` skipped)** | `CONFIRMED` | Runs Node built-in `node:test` via `tsx` |
| `npx tsc --noEmit` | TypeScript static typecheck across project | **0 errors** | `CONFIRMED` | Clean exit `0` |
| `npm run build` (`tsc && vite build`) | Production Web & Workbox PWA build -> `dist/` | **PASS (`23` precache entries incl. `.bloomplugin`)** | `CONFIRMED` | Clean production build |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Static device reality audit (`23` checks across `4` suites) | **22 / 23 PASS** | `CONFIRMED` | `/api/apk-status` PASS; 1 pre-existing fail on untouched frozen `app/src/main/assets/web` zip check |
| `playwright-cli` Headless Chromium QA | Desktop (`1440x900`) on `http://localhost:3000` | **0 console/page errors** | `CONFIRMED` | Verified Downloads Hub displays `Debug APK (22.27 MB)` + Gofile mirror `https://gofile.io/d/lTIjvjqJ` |

---

## 3. Remaining Blocked Verification Suites (`BLOCKED`)

| Check / Command | Why Blocked | Required Environment | Status |
|---|---|---|---|
| **Signed Release APK (`Cairn-v3.5.0-release.apk`)** | `.local-signing/cairn-release.keystore` (`DEC-006`) absent in workspace | User supplies offline `.local-signing/cairn-release.keystore` + runs `scripts/build_native_signed_apk.sh` | `BLOCKED` |
| `RoomMigrationContractTest` (`schemas/1.json -> 2.json`) | **`schemas/1.json` is absent** (`2.json`, `3.json`, `4.json` exist & pass `2->3->4`) | Historical v1 schema JSON if needed | `BLOCKED` (partial schema gap) |
| Android instrumentation tests (`androidTest`) | **`native/app/src/androidTest` does not exist**; no emulator/device/`adb`/`/dev/kvm` | Write instrumentation tests + emulator/device | `BLOCKED` (not implemented + no device) |
| Physical-device alarm, Direct Boot, Doze, DND, TalkBack, R8 runtime (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `A1–A13`) | No physical Android phone attached in container | Real physical Android device + signed APK | `BLOCKED` (`needs phone test`) |

---

## 4. Historical Conflict Resolution (`DOCUMENTED-CONFLICT`)

- Archived docs (`docs/archive/root-docs/TESTING.md`, `RELEASE_CHECKLIST.md`) reflect historical `22/22` and `v19` states.
- Earlier 2026-12-03/12-04 logs were reconciled on 2026-12-05 by installing OpenJDK 17 + Android SDK 35/36 cleanly without `native/local.properties` and running the complete current suite (`176/176` native unit tests, `lintDebug` 0 errors, `assembleDebug`, R8 `assembleRelease`, and `348/348` web tests). Physical device QA and release signing remain honestly **`BLOCKED`**.

---

## 5. Companion QA Specifications (Preserved in `docs/`)

- `docs/SELFTEST_SPEC.md` — in-app `A1–A13`, `AD1–AD20`, `FEAT_*`, and 8-route Screen Tour specification.
- `docs/PHONE_TEST_CHECKLIST.md` & `docs/PHONE_TEST_LIST.md` — physical-device `C1–C18` & `GD1–GD20` verification checklists.
- `docs/ANDROID_COMPLETENESS_CHECKLIST.md` & `docs/ANDROID_COMPLETENESS.md` — 160-item Android readiness rubric & matrix.
