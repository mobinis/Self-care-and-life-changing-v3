# Current Testing & Verification Truth — BloomQuest / Cairn

Status: **Canonical Current Source of Truth** (`CONFIRMED` from direct execution on 2026-12-07)

---

## 1. Environment Reality in This Workspace

- **Node.js & Tooling:** Node / `npm` (`package-lock.json` canonical per `DEC-009`), `python3`, `curl`, and headless Chromium (`playwright-cli`) are available — `CONFIRMED`.
- **Java / Android SDK (`BLOCKED` — Absent on `2026-12-07`):** `which java javac gradle adb aapt2 apksigner` returns empty. Neither `native/local.properties`, `.local-signing/`, `native/app/build/`, nor `public/downloads/*.apk` exists on disk. No physical phone/`adb`/KVM is attached (`needs phone test`).
- **Git:** No `.git` inside `/app/applet` (`GIT=NO`); upstream `origin/main` reached `f97a299eb274408dc26403b63867d92dea617e24`.

---

## 2. Executed Commands & Observed Results (2026-12-07)

| Check / Command | Scope | Result | Status | Notes |
|---|---|---|---|---|
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files in `src/` | **7 / 7 match baseline SHA-256** | `CONFIRMED` | `scripts/verify-alarm-lock.mjs` exits `0` |
| `npx tsc --noEmit` | TypeScript static typecheck across project | **0 errors** | `CONFIRMED` | Clean exit `0` |
| `npm test` (`npx tsx --test tests/*.test.ts`) | `47` top-level test files | **353 / 353 PASS (`0` fail, `0` skipped)** | `CONFIRMED` | Runs Node built-in `node:test` via `tsx` |
| `npm run build` (`tsc && vite build`) | Production Web & Workbox PWA build -> `dist/` | **PASS (`23` precache entries incl. `.bloomplugin`)** | `CONFIRMED` | Clean production build |
| Native Kotlin static polish & delimiter check | `127` `.kt` files under `native/app/src/` | **0 Ink & Ember violations; 0 delimiter mismatches** | `CONFIRMED` | Static inspection only; Kotlin compiler absent |

---

## 3. Blocked Verification Suites (`BLOCKED` / `NOT_RUN`)

| Check / Command | Why Blocked | Required Environment | Status |
|---|---|---|---|
| `sh native/gradlew -p native testDebugUnitTest --no-daemon` | OpenJDK 17 and Android SDK 36 are absent in container | JDK 17 + Android SDK 36 or GitHub Actions CI | **`BLOCKED` / `NOT_RUN`** |
| `sh native/gradlew -p native lintDebug assembleDebug assembleRelease --no-daemon` | Same missing JDK 17 / Android SDK 36 toolchain | JDK 17 + Android SDK 36 | **`BLOCKED` / `NOT_RUN`** |
| **Signed Release APK (`Cairn-v3.5.0-release.apk`)** | Missing Android toolchain here AND `.local-signing/cairn-release.keystore` (`DEC-006`) absent | User supplies offline `.local-signing/cairn-release.keystore` + runs `scripts/build_native_signed_apk.sh` | **`BLOCKED`** |
| `RoomMigrationContractTest` (`schemas/1.json -> 2.json`) | **`schemas/1.json` is absent** (`2.json`, `3.json`, `4.json` exist on disk) | Historical v1 schema JSON if needed | **`BLOCKED`** (partial schema gap) |
| Android instrumentation tests (`androidTest`) | **`native/app/src/androidTest` does not exist**; no emulator/device/`adb`/`/dev/kvm` | Write instrumentation tests + emulator/device | **`BLOCKED`** (not implemented + no device) |
| Physical-device alarm, Direct Boot, Doze, DND, TalkBack, R8 runtime (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `A1–A13`) | No physical Android phone attached in container | Real physical Android device + compiled APK | **`BLOCKED` (`needs phone test`)** |

---

## 4. Historical Conflict Resolution (`DOCUMENTED-CONFLICT`)

- Archived docs (`docs/archive/root-docs/TESTING.md`, `RELEASE_CHECKLIST.md`) reflect historical `22/22` and `v19` states.
- Earlier 2026-12-05 logs recorded a temporary JDK 17 / Android SDK setup (`176/176` unit tests + `Cairn-v3.5.0-debug.apk`). After container reset and subsequent Kotlin plugin/test additions (`2026-12-07`), JDK/SDK and `.apk` binaries are absent again; native Gradle compilation and tests are therefore **`BLOCKED` / `NOT_RUN`** until re-executed in an Android build environment.

---

## 5. Companion QA Specifications (Preserved in `docs/`)

- `docs/SELFTEST_SPEC.md` — in-app `A1–A13`, `AD1–AD20`, `FEAT_*`, and 8-route Screen Tour specification.
- `docs/PHONE_TEST_CHECKLIST.md` & `docs/PHONE_TEST_LIST.md` — physical-device `C1–C18` & `GD1–GD20` verification checklists.
- `docs/ANDROID_COMPLETENESS_CHECKLIST.md` & `docs/ANDROID_COMPLETENESS.md` — 160-item Android readiness rubric & matrix.
