# AI Test Evidence — BloomQuest / Cairn

Last Audited: 2026-12-12 UTC (Exhaustive Audit Sections 0–20 + Post-Fix Verification Round `docs/EXHAUSTIVE_AUDIT_REPORT_2026-12-11.md`)

---

## 1. Environment Reality (Observed `2026-12-12 UTC`)

- **Workspace & Checkpoint:** `/app/applet` (`.git` absent; `native/local.properties` absent). Durable pre-audit snapshot created at `/app/.cairn-checkpoints/pre-audit-2026-12-11/` (`1,021` files verified `ALL_1021_FILES_VERIFIED_OK`).
- **Active Tools in Current Container:** Node `v22.23.5`, npm `10.9.9`, tsx `v4.23.15`, `playwright-cli 0.1.22` + Chromium, **OpenJDK `17.0.21.1`**, **Android SDK 36** (`platforms;android-36`, `build-tools;36.0.0`, `platform-tools`, `apksigner 0.9`, `aapt2 2.20`, `zipalign`), Gradle `8.10.2`.
- **Absent (`BLOCKED` Signing/Device):** `.local-signing/cairn-release.keystore` (`DEC-006`), physical Android phone (`Galaxy M31s`), `/dev/kvm`, `git`/`gh`.

---

## 2. Verified Checks (Final Post-Fix Run `2026-12-12 UTC`)

| Command / Check | Scope | Result | Notes |
|---|---|---|---|
| `./native/gradlew -p native testDebugUnitTest` | All `33` Native Kotlin/Robolectric JUnit suites | **`PASS` (`261 / 261`)** | `0` failed, `0` skipped after fixing `PluginDeclarativeRenderer.kt`, `SanctuaryViewModel.kt`, `PluginsScreens.kt`, `daily-calm-checkin-1.0.0/`, and `PluginHostRobolectricTest #77` |
| `./native/gradlew -p native assembleDebug` + `apksigner` + `aapt2` + `unzip` | Installable Native Android Debug APK | **`PASS` (`Cairn-v3.5.0-debug.apk`)** | `27,256,307` B; SHA-256 `d4ce1a7ceedce8eddbb54676219f832dab703cfd4f4e912c117a83ff9a3bb6e0`; `io.github.mobinis.cairn` `v3.5.0 (36)`; `WEB_ASSETS_FOUND=NONE`; Gofile: `https://gofile.io/d/9H1JDwv2` |
| `npm run verify:alarm-lock` | 7 protected Web alarm/bridge/media files | **`PASS` (`7 / 7`)** | Exact baseline SHA-256 match (exit `0`) |
| `npx tsc --noEmit` & `lint_applet` | Web TypeScript typecheck | **`PASS` (`0` errors)** | Zero compilation errors across `src/` & `tests/` |
| `npm test` | Full Web Node test suite (`tests/*.test.ts`) | **`PASS` (`387 / 387`)** | `51` suites, `0` failed |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Claim vs Reality + Asset Bundle Hygiene (`4` suites) | **`PASS` (`23 / 23`)** | Clean pass across all 4 audit suites |
| `npm run build` & `compile_applet` | Production Vite + Workbox PWA build | **`PASS`** | Re-run cleanly |
| Release Signing & Physical Galaxy M31s QA | `.local-signing/cairn-release.keystore` & real device | **`BLOCKED` / `NOT RUN`** | Release keystore & phone hardware absent (`DEC-006`) |

---

## 3. Protected Boundaries Verified Intact (`2026-12-12 UTC`)

- Confirmed `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/*` (`12` files), `data/*`, `schemas/{2,3,4}.json`, `AndroidManifest.xml`, `native/app/build.gradle.kts` (`io.github.mobinis.cairn`, `versionCode = 36`, `3.5.0`), `src/types/index.ts`, `storagePersistence.ts` (`STORAGE_VERSION = 25`), `metadata.json`, `scripts/verify-alarm-lock.mjs`, and all `7` `verify:alarm-lock` Web files remain completely untouched.

---

## 4. Verified Checks — Journal Hub & Systems Library Overhaul (`2026-12-12 UTC`)

| Command / Check | Scope | Result | Evidence / Log Path |
|---|---|---|---|
| `npm run verify:alarm-lock` | 7 protected Web alarm/bridge files | **`PASS` (`7 / 7`)** | Exit code `0` |
| `npm test` | Full Web Node test suite | **`PASS` (`400 / 400`)** | `51` suites, `0` failed |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Device Reality Audit | **`PASS` (`23 / 23`)** | `4` suites, exit code `0` |
| `playwright-cli` Chromium Headless | 11 browser journeys (Journal, Books, Videos, Dark, 360x800) | **`PASS`** | `.playwright-cli/r4-*.png` (4 captures), `0` console errors, `0px` horizontal overflow on Galaxy M31s |
| Kotlin Lexical & Invariant Scan | 7 Native Kotlin source files | **`PASS` (`7 / 7`)** | All balanced, zero forbidden color/weight tokens |
| Native Gradle Compile & APK | `:app:assembleDebug` | **`BLOCKED`** | JDK 17, Android SDK 36, Gradle absent; installation forbidden per constraints |

---

## 5. Verified Checks — Section 14 Cloud AI Hub, Google Sign-In & Universal Platforms (`2026-12-12 UTC`)

| Command / Check | Scope | Result | Evidence / Log Path |
|---|---|---|---|
| `npm run verify:alarm-lock` | 7 protected Web alarm/bridge files | **`PASS` (`7 / 7`)** | Baseline SHA-256 matched, exit code `0` |
| `npm test` | Full Web Node test suite | **`PASS` (`416 / 416`)** | `51` suites, `0` failed |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Device Reality Audit | **`PASS` (`23 / 23`)** | `4` suites, exit code `0` |
| `npx tsx --test tests/audit/kotlin-parity-and-contract.test.ts` | Low-resource Kotlin lexical balance & contract audit | **`PASS` (`5 / 5`)** | Container-safe (<60MB RAM, 260ms), handles string templates `${...}` & contracts |
| `npx tsx --test tests/cloud-ai-hub.test.ts` | Cloud AI Hub engine & HTTP bridge tests | **`PASS` (`17 / 17`)** | Covers 11 platforms, auth modes, no-key presets, diff & proposals |
| `compile_applet` & `lint_applet` | TypeScript & ESLint builds | **`PASS` (`0` errors)** | Clean exit `0` |
| `playwright-cli` Chromium Headless | Desktop (1440x900) & Mobile (390x844) | **`PASS`** | `.playwright-cli/cloud-ai-hub-*.png`, `0` console errors, `0px` horizontal overflow |
| Full Architecture & Audit Report | Section 14 Complete Report | **`CONFIRMED`** | `/docs/SECTION_14_CLOUD_AI_HUB_REPORT_2026-12-12.md` |
| Physical Samsung Galaxy M31s QA | Hardware testing | **`BLOCKED`** | Physical device & adb absent |
