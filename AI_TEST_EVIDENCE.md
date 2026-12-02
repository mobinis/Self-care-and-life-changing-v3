# AI Test Evidence — BloomQuest / Cairn

Verified: 2026-12-01 (Post-Batch-2 Today & Navigation Remodel Web Slice)

---

## 1. Environment Reality

- **Host OS & Node:** Linux x64, Node `v22.23.5`, npm `10.9.9` (canonical), OpenSSL, Python `3`, `git` CLI, headless Chromium (`playwright-cli`) present; `node_modules/` installed cleanly via `npm ci`.
- **Java / Android SDK:** `JAVA_HOME` empty, `ANDROID_HOME` empty, `ANDROID_SDK_ROOT` empty; `java`, `javac`, `keytool`, `gradle`, `adb`, `apksigner` **NOT installed** (`BLOCKED`). `native/gradlew` has mode `-rw-r--r--`.
- **Android Devices / Emulators:** None (`BLOCKED`).

---

## 2. Executed Commands & Observed Outputs (`CONFIRMED`, Post-Batch-2 Final Edit)

| Command | Scope | Observed Result | Status |
|---|---|---|---|
| `npm ci --no-audit --no-fund` | Baseline clean deterministic install | **`EXIT 0`** (run on pre-Batch-1 baseline) | `CONFIRMED` |
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files (`scripts/verify-alarm-lock.mjs`) | **`7 / 7` OK** (`exit 0`) | `CONFIRMED` |
| `npm test` (`npx tsx --test tests/*.test.ts`) | `45` test files (`45` suites, incl. 8 `today-nav-remodel-batch2.test.ts` + Batch 1 tests) | **`329 / 329` PASS, `0` fail, `0` skipped** | `CONFIRMED` |
| `npx --yes tsx --test tests/today-nav-remodel-batch2.test.ts tests/timeblocking-remodel-batch1.test.ts tests/ink-ember-chunk2.test.ts tests/ink-ember-chunk3.test.ts tests/beta-redesign-enforcement.test.ts` | Focused 5-file Batch 1 + Batch 2 + Ink & Ember + baseline safety regression | **`35 / 35` PASS, `0` fail** | `CONFIRMED` |
| `lint_applet` (`npm run lint` / `tsc --noEmit`) | Project-wide TypeScript static typecheck | **`0` errors** (`exit 0`) | `CONFIRMED` |
| `compile_applet` / `npm run build` | Production Web & Workbox PWA build (`vite build`) | **PASS** (build succeeded) | `CONFIRMED` |
| `npx --yes tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Device reality static audit (`23` checks, `4` suites) | **`23 / 23` PASS, `0` FAIL** | `CONFIRMED` |
| `playwright-cli` Browser E2E (Final Mobile `390x844` + Earlier `1440x900`) | `http://localhost:3000` mobile `390x844` captures (`.playwright-cli/b2-final-today-390.png`, `.playwright-cli/b2-final-today-layers-390.png`, `.playwright-cli/b2-final-nav-back-390.png`): Home priority render, `Happening now` / `Next` / `Planned today` / `Completed today` + `Reopen` transitions, real UI block creation (`Plan a block` + `+ -> Quick Add -> Time Block`), `Start` & `Complete`, `reload()` IndexedDB persistence, `More for today` disclosure, unified `Low-Energy / Minimum Viable Day` banner & single `Low-Energy / MVD` menuitem, `ActionSheet -> Focus Timer -> Escape`, multi-step Back (`Time Blocking -> Urge Surfing -> Back to Time Blocking -> Back to Insights -> Back to Home`), `BottomNav` height (`69px`, `8.2% <= 15%`), `0` buttons `< 44px` | **PASS (`0` console errors, `0` warnings, `scrollWidth === 390`)** | `CONFIRMED` |
| Protected-root & upstream `f97a299` diff audit | `diff -rq /tmp/repo-verify/{src,native,app,tests}` + `verify:alarm-lock` | **`0` diffs in `native/`, `TodaysSystemCard.tsx`, `storagePersistence.ts`, `types/index.ts`, and all 7 alarm-locked files** | `CONFIRMED` |

---

## 3. Blocked Tests & Unverified Claims (`BLOCKED` / `REPORTED`)

| Category | Exact Suite / Target | Blocker | Status |
|---|---|---|---|
| **JVM / Robolectric Native Unit Tests** | `./native/gradlew -p native testDebugUnitTest --no-daemon` (`24` test files; `122/122` claimed in Build #36 docs) | Missing JDK 17 & Android SDK 36 in container | **`BLOCKED`** (`REPORTED` historically, unverified here) |
| **Android Lint** | `./native/gradlew -p native lintDebug --no-daemon` (`0 errors / 81 warnings` claimed) | Missing JDK 17 & Android SDK 36 | **`BLOCKED`** |
| **Native Debug & Release APK Builds + Release Signing** | `./native/gradlew -p native assembleDebug` / `assembleRelease` & `apksigner verify` | Missing JDK 17 & Android SDK 36; `.local-signing/` keystore currently absent in workspace | **`BLOCKED`** |
| **Room Schema v1 -> v4 Migration Execution** | `RoomMigrationContractTest` (`schemas/2.json`, `3.json`, `4.json` exist; **`1.json` absent**) | Blocked on JDK/SDK + missing `1.json` baseline | **`BLOCKED`** |
| **Encrypted `.scb` Backup / Import Tests** | `EncryptedBackupAndGrowthLabTest`, `PinSecurity`, SAF round-trip | Blocked on JDK/SDK (and SAF UI requires device/emulator) | **`BLOCKED`** |
| **Android Instrumentation (`androidTest`)** | `native/app/src/androidTest/` | Directory does not exist + no emulator/device | **`BLOCKED`** |
| **Emulator / Physical-Device / Release-Runtime Tests** | `PHONE_TEST_CHECKLIST.md` (`C1–C18`, `GD1–GD20`), `PHONE_TEST_LIST.md` (`#1–#14`), `SELFTEST_SPEC.md` (`A1–A13`, `AD1–AD20`), Direct Boot reboot, Doze, DND, R8 runtime | Zero Android devices/emulators; zero `.apk` binaries on disk | **`BLOCKED`** (`needs phone test`) |
