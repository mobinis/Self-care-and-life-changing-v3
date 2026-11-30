# AI Test Evidence — BloomQuest / Cairn

Verified: 2026-11-29 (Post-Cleanup Decisions `OPEN-001`–`OPEN-005` Execution Suite)

---

## 1. Environment Reality

- **Host OS & Node:** Linux x64, Node `v22.23.5`, npm `10.9.9`, Bun present, Python 3 present, `node_modules/` installed cleanly via `npm ci`.
- **Java / Android SDK:** `JAVA_HOME` empty, `ANDROID_HOME` empty, `ANDROID_SDK_ROOT` empty; `java`, `javac`, `gradle`, `adb`, `apksigner` **NOT installed** (`BLOCKED`). `native/gradlew` has mode `-rw-r--r--`.
- **Android Devices / Emulators:** None (`BLOCKED`).

---

## 2. Executed Commands & Observed Outputs (`CONFIRMED`)

| Command | Scope | Observed Result | Status |
|---|---|---|---|
| `npm ci --no-audit --no-fund` | Clean deterministic install from newly generated `package-lock.json` | **`added 560 packages in 28s`** (`exit 0`) | `CONFIRMED` (PASS) |
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files (`scripts/verify-alarm-lock.mjs`) | **`7 / 7` OK** (`exit 0`) | `CONFIRMED` (PASS) |
| `npm test` (`npx tsx --test tests/*.test.ts`) | `43` test files (`42` suites, `315` subtests) | **`315 / 315` PASS, `0` fail, `0` skipped** (`exit 0`) | `CONFIRMED` (PASS) |
| `npm run lint` (`npx tsc --noEmit`) | Project-wide TypeScript static typecheck | **`0` errors** (`exit 0`) | `CONFIRMED` (PASS) |
| `npm run build` (`tsc && vite build`) | Production Web & Workbox PWA build (`dist/`, `22` precache entries / `4554.38 KiB`) | **PASS** (`15.71s`, `exit 0`) | `CONFIRMED` (PASS) |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Device reality static audit (`23` checks, `4` suites) | **`23 / 23` PASS, `0` FAIL** (`exit 0`) | `CONFIRMED` (PASS) |
| `GET http://localhost:3000/api/apk-status` | Live dev server download API after `mirrors.json` reconciliation | **`200 OK`**, `apkAvailable: false`, `debugApkAvailable: false`, `mirrors: []`, `zipAvailable: true` | `CONFIRMED` (PASS) |
| Archive SHA-256 verification script | All `56` files moved to `docs/archive/` | **`56 / 56` SHA-256 hashes 100% identical before vs after** | `CONFIRMED` (PASS) |

---

## 3. Blocked Tests & Unverified Claims (`BLOCKED` / `REPORTED`)

| Category | Exact Suite / Target | Blocker | Status |
|---|---|---|---|
| **JVM / Robolectric Native Unit Tests** | `./native/gradlew -p native testDebugUnitTest --no-daemon` (`24` test files; `122/122` claimed in Build #36 docs) | Missing JDK 17 & Android SDK 36 in container | `BLOCKED` (`REPORTED` historically, unverified here) |
| **Android Lint** | `./native/gradlew -p native lintDebug --no-daemon` (`0 errors / 81 warnings` claimed) | Missing JDK 17 & Android SDK 36 | `BLOCKED` |
| **Native Debug & Release APK Builds** | `./native/gradlew -p native assembleDebug` / `assembleRelease` | Missing JDK 17, Android SDK 36, and `OPEN-001` persistent release keystore | `BLOCKED` |
| **Room Schema v1 -> v4 Migration** | `RoomMigrationContractTest` (`schemas/2.json`, `3.json`, `4.json` exist; **`1.json` absent**) | Blocked on JDK/SDK + missing `1.json` baseline | `BLOCKED` |
| **Encrypted `.scb` Backup / Import Tests** | `EncryptedBackupAndGrowthLabTest`, `PinSecurity`, SAF round-trip | Blocked on JDK/SDK (and SAF UI requires device/emulator) | `BLOCKED` |
| **Android Instrumentation (`androidTest`)** | `native/app/src/androidTest/` | Directory does not exist + no emulator/device | `BLOCKED` |
| **Emulator / Physical-Device / Release-Runtime Tests** | `PHONE_TEST_CHECKLIST.md` (`C1–C18`, `GD1–GD20`), `PHONE_TEST_LIST.md` (`#1–#14`), `SELFTEST_SPEC.md` (`A1–A13`, `AD1–AD20`), Direct Boot reboot, Doze, DND, R8 runtime | Zero Android devices/emulators; zero `.apk` binaries on disk | `BLOCKED` (`needs phone test`) |
