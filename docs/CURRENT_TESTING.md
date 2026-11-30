# Current Testing & Verification Truth — BloomQuest / Cairn

Status: **Canonical Current Source of Truth** (`CONFIRMED` from direct execution on 2026-11-29)

---

## 1. Environment Reality in This Workspace

- **Node.js:** `v22.23.5` (`npm 10.9.9`, `bun` present, `python3` present, `node_modules/` installed) — `CONFIRMED`.
- **Java / Android SDK:** `JAVA_HOME` empty, `java`/`javac`/`gradle`/`adb`/`apksigner` **NOT installed**, `ANDROID_HOME`/`ANDROID_SDK_ROOT` empty — `CONFIRMED` (`BLOCKED` for all native Gradle & APK verification).
- **Git / Lockfiles:** No `.git` inside `/app/applet`; **`package-lock.json` is now canonical** for `npm ci` (`OPEN-004`); `bun.lock` (`179 KB`) is retained temporarily until its diff & references are reviewed before deletion.

---

## 2. Executed Commands & Observed Results (2026-11-29)

| Check / Command | Scope | Result | Status | Notes |
|---|---|---|---|---|
| `npm ci --no-audit --no-fund` | Reproducible install from newly generated `package-lock.json` (`OPEN-004`) | **560 packages installed, exit `0`** | `CONFIRMED` | Resolves `.github/workflows/web.yml:31` lockfile blocker |
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files in `src/` | **7 / 7 match baseline SHA-256** | `CONFIRMED` | `scripts/verify-alarm-lock.mjs` exits `0` |
| `npm test` (`npx tsx --test tests/*.test.ts`) | `43` top-level test files (`42` suites, `315` tests) | **315 / 315 PASS (`0` fail, `0` skipped)** | `CONFIRMED` | Runs Node built-in `node:test` via `tsx` |
| `npm run lint` (`npx tsc --noEmit`) | TypeScript static typecheck across project | **0 errors** | `CONFIRMED` | Clean exit `0` |
| `npm run build` (`tsc && vite build`) | Production Web & Workbox PWA build -> `dist/` | **PASS (`22` precache entries, `15.71s`)** | `CONFIRMED` | Re-verified post-cleanup (`dist/` is `.gitignore`d) |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Static device reality audit (`23` checks across `4` suites) | **23 / 23 PASS (`0` fail)** | `CONFIRMED` | Line `88` resolved after removing stale ZIP bloat from `app/src/main/assets/web` under `OPEN-002` |

---

## 3. Blocked Verification Suites (`BLOCKED`)

| Check / Command | Why Blocked | Required Environment | Status |
|---|---|---|---|
| `./native/gradlew -p native testDebugUnitTest --no-daemon` | Missing JDK 17 (`JAVA_HOME`) and Android SDK 36 (`ANDROID_HOME`); `native/gradlew` also lacks `+x` mode locally (`-rw-r--r--`) | JDK 17 + Android SDK `platforms;android-36` + `build-tools;36.0.0` (e.g. `.github/workflows/native.yml`) | `BLOCKED` |
| `./native/gradlew -p native lintDebug --no-daemon` | Same missing JDK 17 + Android SDK 36 | Same | `BLOCKED` |
| `./native/gradlew -p native assembleDebug` / `assembleRelease` | Same + missing release keystore (`/tmp/cairn-release.keystore` absent) | JDK 17 + SDK 36 (+ persistent keystore for release) | `BLOCKED` |
| `RoomMigrationContractTest` (`2.json -> 4.json`) | Part of `testDebugUnitTest` (Robolectric); additionally **`schemas/1.json` is absent** (`2.json`, `3.json`, `4.json` exist) | JDK 17 + Android SDK 36 | `BLOCKED` (partial schema gap) |
| Android instrumentation tests (`androidTest`) | **`native/app/src/androidTest` does not exist**; no emulator/device | Write instrumentation tests + emulator/device | `BLOCKED` (not implemented + no device) |
| Physical-device alarm, Direct Boot, Doze, DND, R8 runtime (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `A1–A13`) | No physical Android phone or APK runtime verified in this environment | Real physical Android device + signed APK | `BLOCKED` (`needs phone test`) |

---

## 4. Stale Claims in Older Documentation (`DOCUMENTED-CONFLICT`)

- `TESTING.md` (archived) & `RELEASE_CHECKLIST.md` (archived) claim `22/22` tests and schema `v19`.
- `docs/COHESION_PROGRESS.md`, `docs/SESSION_HANDOFF.md`, `docs/ANDROID_COMPLETENESS.md`, and `docs/FEATURE_AND_IDEA_LEDGER.md` claim `122/122` native tests and `0` lint errors as currently verified (`REPORTED` / `UNVERIFIED` in this container because JDK/SDK are absent and `24` native test files exist without a live run here).
- `expensive-device-reality-audit.test.ts` now passes `23/23` after removing stale ZIP bloat from `app/src/main/assets/web` under `OPEN-002` (prior to `OPEN-002`, it failed `22/23` at line `88`).

---

## 5. Companion QA Specifications (Preserved in `docs/`)

- `docs/SELFTEST_SPEC.md` — in-app `A1–A13`, `AD1–AD20`, `FEAT_*`, and 8-route Screen Tour specification.
- `docs/PHONE_TEST_CHECKLIST.md` & `docs/PHONE_TEST_LIST.md` — physical-device `C1–C18` & `GD1–GD20` verification checklists.
- `docs/ANDROID_COMPLETENESS_CHECKLIST.md` & `docs/ANDROID_COMPLETENESS.md` — 160-item Android readiness rubric & matrix.
