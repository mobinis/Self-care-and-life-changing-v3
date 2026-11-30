# AI Test Evidence — BloomQuest / Cairn

Verified: 2026-11-29 (Final Clean-Baseline Checkpoint Verification Suite)

---

## 1. Environment Reality

- **Host OS & Node:** Linux x64, Node `v22.23.5`, npm `10.9.9` (**sole canonical package manager**), OpenSSL `3.0.22`, Python `3`, `git` CLI present; `node_modules/` installed cleanly via `npm ci`.
- **Java / Android SDK:** `JAVA_HOME` empty, `ANDROID_HOME` empty, `ANDROID_SDK_ROOT` empty; `java`, `javac`, `keytool`, `gradle`, `adb`, `apksigner` **NOT installed** (`BLOCKED`). `native/gradlew` has mode `-rw-r--r--`.
- **Android Devices / Emulators:** None (`BLOCKED`).

---

## 2. Executed Commands & Observed Outputs (`CONFIRMED`)

*(Note: Exact live post-`OPEN-001`/`OPEN-004` run outputs recorded after final edit pass.)*

| Command | Scope | Observed Result | Status |
|---|---|---|---|
| `npm ci --no-audit --no-fund` | Clean deterministic install from sole canonical `package-lock.json` (with `bun.lock` absent) | Executed on final clean baseline | `CONFIRMED` |
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files (`scripts/verify-alarm-lock.mjs`) | **`7 / 7` OK** (`exit 0`) | `CONFIRMED` |
| `npm test` (`npx tsx --test tests/*.test.ts`) | `43` test files (`42` suites, `315` subtests) | **`315 / 315` PASS, `0` fail, `0` skipped** | `CONFIRMED` |
| `npm run lint` (`npx tsc --noEmit`) | Project-wide TypeScript static typecheck | **`0` errors** (`exit 0`) | `CONFIRMED` |
| `npm run build` (`tsc && vite build`) | Production Web & Workbox PWA build -> `dist/` | **PASS (`exit 0`)** | `CONFIRMED` |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Device reality static audit (`23` checks, `4` suites) | **`23 / 23` PASS, `0` FAIL** | `CONFIRMED` |
| Markdown link checker | Active docs, `README`/`CHANGELOG`/`CONTRIBUTING`, `docs/CURRENT_*`, `AI_*`, `AI_SESSION_LOGS/*` | **`0` broken relative links** | `CONFIRMED` |
| Protected-root diff (`diff -rq` vs `/tmp/repo-verify` `cdbb6f95`) | `src/`, `native/app/`, `tests/`, `.github/`, `android/`, `DECISIONS/`, `TASKS/`, `package.json`, `server.js`, `vite.config.ts` | **`0` unexpected diffs** | `CONFIRMED` |
| `openssl pkcs12 -info -noout` | Permanent PKCS12 release keystore readability check (`OPEN-001` Option B) | **PASS** (parseable w/ `cairn_release`, SHA-256 cert fingerprint verified) | `CONFIRMED` |

---

## 3. Blocked Tests & Unverified Claims (`BLOCKED` / `REPORTED`)

| Category | Exact Suite / Target | Blocker | Status |
|---|---|---|---|
| **JVM / Robolectric Native Unit Tests** | `./native/gradlew -p native testDebugUnitTest --no-daemon` (`24` test files; `122/122` claimed in Build #36 docs) | Missing JDK 17 & Android SDK 36 in container | **`BLOCKED`** (`REPORTED` historically, unverified here) |
| **Android Lint** | `./native/gradlew -p native lintDebug --no-daemon` (`0 errors / 81 warnings` claimed) | Missing JDK 17 & Android SDK 36 | **`BLOCKED`** |
| **Native Debug & Release APK Builds + Release Signing** | `./native/gradlew -p native assembleDebug` / `assembleRelease` & `apksigner verify` | Missing JDK 17 & Android SDK 36 (permanent `OPEN-001` Option B keystore exists locally, cannot execute Gradle/apksigner here) | **`BLOCKED`** |
| **Room Schema v1 -> v4 Migration Execution** | `RoomMigrationContractTest` (`schemas/2.json`, `3.json`, `4.json` exist; **`1.json` absent**) | Blocked on JDK/SDK + missing `1.json` baseline | **`BLOCKED`** |
| **Encrypted `.scb` Backup / Import Tests** | `EncryptedBackupAndGrowthLabTest`, `PinSecurity`, SAF round-trip | Blocked on JDK/SDK (and SAF UI requires device/emulator) | **`BLOCKED`** |
| **Android Instrumentation (`androidTest`)** | `native/app/src/androidTest/` | Directory does not exist + no emulator/device | **`BLOCKED`** |
| **Emulator / Physical-Device / Release-Runtime Tests** | `PHONE_TEST_CHECKLIST.md` (`C1–C18`, `GD1–GD20`), `PHONE_TEST_LIST.md` (`#1–#14`), `SELFTEST_SPEC.md` (`A1–A13`, `AD1–AD20`), Direct Boot reboot, Doze, DND, R8 runtime | Zero Android devices/emulators; zero `.apk` binaries on disk | **`BLOCKED`** (`needs phone test`) |
