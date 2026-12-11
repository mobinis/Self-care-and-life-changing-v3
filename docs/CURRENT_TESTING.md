# Current Testing & Verification Truth — BloomQuest / Cairn

Status: **Canonical Current Source of Truth** (`CONFIRMED` from direct execution on 2026-12-10)

---

## 1. Environment Reality in This Workspace

- **Node.js & Tooling:** Node / `npm` (`package-lock.json` canonical per `DEC-009`), `python3`, `curl`, and headless Chromium (`playwright-cli`) are available — `CONFIRMED`.
- **Java / Android SDK (`BLOCKED` — Absent & Do Not Install Without Permission):** `which java javac gradle adb aapt2 apksigner` returns empty. Neither `native/local.properties`, `.local-signing/`, `native/app/build/`, nor `public/downloads/*.apk` exists on disk. No physical phone/`adb`/KVM is attached (`needs phone test`). Per explicit user instruction (*"do not installs sdk jdk or any other dependencies without explicite permission"*), Android SDK/JDK must not be installed automatically.
- **Git:** No `.git` inside `/app/applet` (`GIT=NO`).

---

## 2. Executed Commands & Observed Results (2026-12-10)

| Check / Command | Scope | Result | Status | Notes |
|---|---|---|---|---|
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files in `src/` | **7 / 7 match baseline SHA-256** | `CONFIRMED` | `scripts/verify-alarm-lock.mjs` exits `0` |
| `npx tsc --noEmit` | TypeScript static typecheck across project | **0 errors** | `CONFIRMED` | Clean exit `0` |
| `npm test` (`npx tsx --test tests/*.test.ts`) | `51` test suites | **373 / 373 PASS (`0` fail, `0` skipped)** | `CONFIRMED` | Includes Phases 1–7 parity, builder, host slots, WCAG contrast/media suites |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Device Claim & Asset Hygiene audit (`4` suites) | **23 / 23 PASS (`0` fail)** | `CONFIRMED` | Confirms `app/src/main/assets/web/` clean of ZIP bloat & `/api/apk-status` accuracy |
| `npm run build` (`tsc && vite build`) | Production Web & Workbox PWA build -> `dist/` | **PASS (`26` precache entries)** | `CONFIRMED` | Clean production build |
| `compile_applet` & `lint_applet` | Vite production check & syntax/import lint | **PASS** | `CONFIRMED` | Clean |
| `playwright-cli` (`1440x900` & `390x844`) | Headless Chromium verification of Today slots, Appearance studio, Contrast rollback, Builder & Runner | **PASS (`0` console errors / warnings)** | `CONFIRMED` | Zero horizontal overflow on mobile `390x844` |
| Native Kotlin static polish & delimiter check | Kotlin `.kt` files under `native/app/src/` | **0 Ink & Ember violations; balanced braces** | `CONFIRMED` | Static inspection only; Kotlin compiler absent |

---

## 3. Blocked Verification Suites (`BLOCKED` / `NOT_RUN`)

| Check / Command | Why Blocked | Required Environment | Status |
|---|---|---|---|
| `sh native/gradlew -p native testDebugUnitTest --no-daemon` | OpenJDK 17 and Android SDK 36 are absent in container | JDK 17 + Android SDK 36 or GitHub Actions CI | **`BLOCKED` / `NOT_RUN`** |
| `sh native/gradlew -p native lintDebug assembleDebug assembleRelease --no-daemon` | Same missing JDK 17 / Android SDK 36 toolchain | JDK 17 + Android SDK 36 | **`BLOCKED` / `NOT_RUN`** |
| **Signed Release APK (`Cairn-v3.5.0-release.apk`)** | Missing Android toolchain here AND `.local-signing/cairn-release.keystore` (`DEC-006`) absent | User supplies offline `.local-signing/cairn-release.keystore` + authorizes `scripts/build_native_signed_apk.sh` | **`BLOCKED`** |
| `RoomMigrationContractTest` (`schemas/1.json -> 2.json`) | **`schemas/1.json` is absent** (`2.json`, `3.json`, `4.json` exist on disk) | Historical v1 schema JSON if needed | **`BLOCKED`** (partial schema gap) |
| Android instrumentation tests (`androidTest`) | **`native/app/src/androidTest` does not exist**; no emulator/device/`adb`/`/dev/kvm` | Write instrumentation tests + emulator/device | **`BLOCKED`** (not implemented + no device) |
| Physical-device alarm, Direct Boot, Doze, DND, TalkBack, R8 runtime (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `A1–A13`) | No physical Android phone attached in container | Real physical Android device + compiled APK | **`BLOCKED` (`needs phone test`)** |

---

## 4. Historical Conflict Resolution & Companion QA Specs

- Earlier 2026-12-05 logs recorded a temporary JDK 17 / Android SDK setup (`176/176` unit tests + `Cairn-v3.5.0-debug.apk`). Following container reset and Phases 1–7 plugin platform work, JDK/SDK and `.apk` binaries are absent again; native Gradle compilation and tests are strictly **`BLOCKED` / `NOT_RUN`**.
- Companion QA specs in `docs/`: `SELFTEST_SPEC.md`, `PHONE_TEST_CHECKLIST.md`, `PHONE_TEST_LIST.md`, `ANDROID_COMPLETENESS_CHECKLIST.md`, `ANDROID_COMPLETENESS.md`.
