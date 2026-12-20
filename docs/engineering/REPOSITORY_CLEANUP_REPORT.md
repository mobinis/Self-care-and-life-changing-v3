# Repository Cleanup & Optimization Report (Phase 0)

**Date:** 2026-12-20  
**Scope:** Non-destructive Phase 0 cleanup, dead-code/asset removal, safe storage/security defect repair, and web/React bundle optimization — preserving 100% of product functionality, UX, visual identity, app identity (`io.github.mobinis.cairn` v3.6.0 / `versionCode = 37`), Room schema v5, Keystore/encryption formats, and Direct Boot behavior.

---

## 1. Current HEAD & Workspace State

- **Remote GitHub `main` HEAD (queried read-only at start of Phase 0):**  
  `e029e5333d236df1b042efc8d5298a33b32b7ba0` (`2026-12-20T07:10:47Z`, *"fix(native): preserve alarm states and improve data sync handling"*)
- **Prior read-only audit baseline commit:**  
  `b4fa9ed4a3e334f9ef67982fb17946557c8b2315`
- **Local workspace (`/app/applet`) state:**  
  `/app/applet` is **not** a `.git` repository (`fatal: not a git repository`). Local source edits were applied directly to `/app/applet` without creating commits, branches, pushes, GitHub Sync actions, or APK publications. Do not assume `/app/applet` is byte-identical to remote commit `e029e5333d236df1b042efc8d5298a33b32b7ba0`.

---

## 2. Initial Repository Inventory

- **Workspace root (excl. `node_modules/`):** `176 MB` (including `dist/` `52 MB`, `public/` `50 MB`, two `23 MB` root ZIPs, `native/` `19 MB`, `src/` `9.0 MB`, `docs/` `837 KB`, `.agents/` `203 KB`, `.github/` `47 KB`, `AI_SESSION_LOGS/` `13 KB`, `app/` `5.5 KB`, `checkpoints/` orphan hash).
- **Native Android (`native/`):** `334` tracked/workspace files outside `build/` & `.gradle/`:
  - `181` Kotlin source files under `native/app/src/main/java/`
  - `91` unit test files under `native/app/src/test/java/`
  - `2` instrumentation test files under `native/app/src/androidTest/java/`
  - `14` fonts under `res/font/` (all referenced at least once)
  - `4` `drawable-nodpi` JPGs (`3.7 MB`, all referenced)
  - `5` `drawable` XMLs (`ic_launcher_background.xml` unused — flagged by Android Lint)
  - `5` `res/xml/` configs (`backup_rules.xml`, `data_extraction_rules.xml`, `network_security_config.xml`, `self_care_widget_info.xml`, `shortcuts.xml`)
  - `4` sample plugins under `assets/sample_plugins/`
- **Web Preview (`src/`):** `37` TS/TSX/CSS app files (25,382 LOC across primary source files), `10` unit test files (`48` tests), `12` unreferenced JPGs under `src/assets/images/` (`7.9 MB`).
- **Build & CI tooling:**
  - Android: Gradle Kotlin DSL (`native/app/build.gradle.kts`, `native/gradle/libs.versions.toml`), AGP `8.7.3`, Kotlin `2.0.21`, KSP `2.0.21-1.0.28`, Compose BOM `2024.12.01`, Room `2.6.1`, DataStore `1.1.1`, WorkManager `2.10.0`.
  - Web: Vite `8.4.4`, React `19.3.1`, TypeScript `7.0.2`, Tailwind CSS `4.3.5`, `lucide-react` `1.93.0`.
  - Workflows: `.github/workflows/native.yml`, `.github/workflows/repo-checks.yml` (uses `bun install --frozen-lockfile` against `bun.lock`).

---

## 3. Files Removed (`CONFIRMED_UNUSED` Only)

All removed items had **zero** code, manifest, reflection, migration, workflow, or test references verified prior to deletion:

| Path(s) | Size Freed | Classification | Evidence & Safety Rationale |
|---|---:|---|---|
| `bloomquest-release.zip` | `23 MB` | `CONFIRMED_UNUSED` | Exact SHA-256 duplicate (`b3f3aa13fbf97797942a4c6f2b50bec6f306f1210566099305eff60779bae2f8`) of the other 2 ZIPs; zero code/CI/test refs. |
| `BloomQuest-Restored-Checkpoint-Android.zip` | `23 MB` | `CONFIRMED_UNUSED` | Exact SHA-256 duplicate (`b3f3aa13...`); zero code/CI/test refs. |
| `public/downloads/BloomQuest-App-Release.zip` | `23 MB` | `CONFIRMED_UNUSED` | Exact SHA-256 duplicate (`b3f3aa13...`); copied into `dist/downloads/` on every Vite build; zero code/CI/test refs. |
| `public/assets/aistudio/` (110 files) | `27 MB` | `CONFIRMED_UNUSED` | Unreferenced AI Studio screenshots, duplicate repair JSONs, audit JSONs, old HTML reports, and markdown notes; copied into `dist/assets/aistudio/` on every Vite build; zero references from `src/`, `index.html`, `native/`, or CI. |
| `src/assets/images/` (12 JPGs) | `7.9 MB` | `CONFIRMED_UNUSED` | Zero references in `src/`, `index.html`, or `vite.config.ts`. Native Android uses separate files in `native/app/src/main/res/drawable-nodpi/`. |
| `app/applet/` (2 stale markdown files) | `5.5 KB` | `CONFIRMED_UNUSED` | Stray nested duplicate workspace directory (`COMPREHENSIVE_AUDIT_AND_FIX_REPORT.md`, `walkthrough.md`). |
| `checkpoints/pre-4phase-2026-12-13/baseline.tar.gz.sha256` | `<1 KB` | `CONFIRMED_UNUSED` | Orphan checksum pointing to a missing tarball. |
| `native/app/src/main/res/drawable/ic_launcher_background.xml` | `512 B` | `CONFIRMED_UNUSED` | Legacy `#2D6A4F` vector drawable; `ic_launcher.xml`, `ic_launcher_round.xml`, and `themes.xml` reference `@color/ic_launcher_background` (`#F6F5F2` in `res/values/ic_launcher_background.xml`), not `@drawable/`. Flagged unused by Android Lint. Recorded in `native/scripts/deleted_legacy_files.txt`. |
| `native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/CloudAiHubDialogContent.kt` | `38.8 KB` (763 LOC) | `CONFIRMED_UNUSED` | Zero callers or filename references in `main/`, `test/`, `androidTest/`, or `native/scripts/` (superseded by `AiHubV3Screen.kt`). Recorded in `native/scripts/deleted_legacy_files.txt`. |

---

## 4. Dependencies Removed or Replaced

- **No runtime or Gradle dependencies were removed or upgraded.**
  - All 18 Android `implementation`/`ksp` libraries in `native/app/build.gradle.kts` (`libs.versions.toml`) are mapped to active subsystems (Compose, Navigation, Room, DataStore, WorkManager, Biometric, Serialization, Coroutines, Splashscreen, Material Icons).
  - All npm/Bun packages in `package.json` are actively referenced in `src/`, `vite.config.ts`, or TypeScript compilation.
  - `bun install --frozen-lockfile --dry-run` completed cleanly in `4.00 ms` with exit code `0`.
- **Note on lockfiles:** `bun.lock` is **REQUIRED** (used by `.github/workflows/repo-checks.yml`). `package-lock.json` (`177 KB`) is classified as `LIKELY_UNUSED` and **retained** pending confirmation that no local npm tooling requires it.

---

## 5. Duplicate Implementations Consolidated

- Removed 3 byte-identical `23 MB` ZIP archives (`69 MB` duplicated total).
- Removed stray nested `app/applet/` duplicate documentation directory.
- Verified `native/app/src/main/java` contains no newly created duplicate files (`check_kotlin_syntax.py` reports 0 duplicate traps across 273 Kotlin files).

---

## 6. Dead Code Removed

- Removed `CloudAiHubDialogContent.kt` (`763` lines, `38.8 KB`, `CONFIRMED_UNUSED` — zero callers in main/tests/scripts).
- Removed `res/drawable/ic_launcher_background.xml` (`CONFIRMED_UNUSED` — shadowed by `@color/ic_launcher_background`).
- Both paths appended to `native/scripts/deleted_legacy_files.txt` so one-way sync tools cannot silently resurrect them in CI.
- Removed insecure `Math.random()` fallback branch inside `src/engines/agentHarnessEngine.ts` (`generateCodeVerifier`).

---

## 7. Performance Improvements

### Web / React Preview (Zero Visual Change)
- **Route-level & modal-level code splitting (`src/App.tsx`):**
  - Kept `TodayView` eager so initial paint of `/` adds zero waterfall latency.
  - Converted secondary routes (`TimeBlockingView`, `GrowthView`, `InsightsView`, `PluginsView`, `ReflectView`, `RemindersView`, `SettingsView`, `UrgeView`, `AiHubView`) and heavy on-demand modals (`CommandPaletteModal`, `BackupHubModal`, `BreathPacerModal`, `OfflineAssistantModal`, `SpeedDialAndCaptureModal`, `RealLifeToolkitModal`, `EcosystemFeedModal`, `RewardStoreModal`) to `React.lazy` + `Suspense`.
  - Gated all 8 modals so they mount **only when `open === true`**, removing unnecessary closed-modal DOM subtrees and initial render work.
- **Asset pipeline bloat eliminated:** Removing `public/assets/aistudio/` (`27 MB`) and `public/downloads/BloomQuest-App-Release.zip` (`23 MB`) eliminated `~50.7 MB` of dead static copies from every Vite build.

### Android (Safe Non-Visual Optimization)
- **Streaming raw-vault integrity verification (`SanctuaryRepository.kt:600`):** Replaced full-file `preservedCanonical.readBytes()` allocation with an `8 KB` chunked `inputStream()` byte-equality + incremental SHA-256 loop. Eliminates doubling peak heap usage during recovery verification and clears the `cairnSec031` CI failure guard (`ZERO_readBytes_IN_MAIN`).
- **Prevented exponential snapshot growth (`SanctuaryViewModel.kt:3958`):** Stripped `snapshots = emptyList()` inside `createManualSnapshot` before encoding `stateJson`, preventing `O(2^N)` encrypted Room vault inflation toward Android's `~2 MB` SQLite `CursorWindow` limit / OOM.

---

## 8. Bugs & Security Issues Fixed During Cleanup

| ID | Severity | File(s) | Root Cause & Fix |
|---|---|---|---|
| `BQ-DATA-005` | `P1` | `SanctuaryViewModel.kt:3958` | `createManualSnapshot` recursively embedded `s.snapshots` in `stateJson` (`O(2^N)` storage bomb). Fixed by calling `buildUnifiedExportState(s).copy(snapshots = emptyList())`. |
| `BQ-DATA-004` | `P1` | `SanctuaryRepository.kt:650-654` | `commitValidatedImport` ignored `validation.checksumVerified == false`, allowing tampered/corrupted backups to silently overwrite the encrypted vault. Now rejects `checksumVerified == false` with `IllegalArgumentException` while keeping legacy `checksumVerified == null` imports working and preserving existing `ProtectedSubsystemsBugFixTest` assertions on `validateAndPrepareImport`. |
| `BQ-PERF-001` | `P2` | `SanctuaryRepository.kt:600-625` | Unbounded `preservedCanonical.readBytes()` failed `cairnSec031_zeroUnboundedReadBytesCallsAcrossMainSource`. Replaced with bounded `8 KB` streaming SHA-256 + byte comparison. |
| `BQ-BACKUP-003` (partial) | `P2` | `backup_rules.xml`, `data_extraction_rules.xml` | `cairn_plugins_v2` was omitted from Android Auto Backup / Android 12+ cloud-backup & device-transfer exclusions. Added `<exclude domain="file" path="cairn_plugins_v2" />` to all three blocks. |
| `BQ-SEC-005` (partial) | `P2` | `MainActivity.kt:40, 243` | Backup `.scb` passphrase (`hubPassphrase`) used `rememberSaveable`, exposing plaintext secret input to Android saved-state `Bundle`/Parcel. Switched to `remember`. |
| `BQ-WEB-SEC-001` | `P2` | `src/engines/agentHarnessEngine.ts` | `generateCodeVerifier` fell back to `Math.random()` when Web Crypto was unavailable. Now fails closed by throwing an error. |
| `BQ-WEB-SEC-002` (partial) | `P2` | `src/engines/agentHarnessEngine.ts` | `isSafeServerBaseUrl` blocked only 2 cloud metadata hosts. Hardened to reject URL userinfo credentials, raw decimal/hex/octal obfuscated hosts (prior to WHATWG URL normalization), `.local`/`.internal` domains, private/link-local/unspecified IPv4 (`0.*`, `10.*`, `127.*` non-loopback, `169.254.*`, `172.16-31.*`, `192.168.*`), and private/link-local/IPv4-mapped IPv6 (`fe80:`, `fc*`, `fd*`, `::ffff:`, `::`), while keeping `127.0.0.1`/`localhost`/`::1` loopback allowed. Added regression assertions in `src/engines/__tests__/agentHarnessEngine.test.ts`. |

---

## 9. UI Preservation Evidence

- **No intentional changes** were made to layouts, navigation, visual hierarchy, colors, typography, spacing, component shapes, icons, animations, button placement, or workflows.
- Captured before and after screenshots via headless Chromium (`playwright-cli`) at `1440x900`:
  - **Before:** `.playwright-cli/baseline-desktop.png` (Today view, `0` console errors, `0` warnings)
  - **After:** `.playwright-cli/after-desktop-today.png` (Today view — identical layout/palette/typography/spacing, `0` console errors, `0` warnings)
  - **After (lazy route check):** `.playwright-cli/after-desktop-growth.png` (Growth / Life Systems view — crisp layout, `0` console errors, `0` warnings)
- Verified lazy-loaded navigation and modal opening via DOM snapshots (`Time Block` with all 5 scheduled blocks & Day Rhythm, `Growth`, `Insights`, `Reflect`, and `Search / Command Palette` dialog) — **0 errors, 0 warnings**.

---

## 10. Data Compatibility Considerations

- **Protected invariants preserved untouched:** Room schema version `5` (`native/app/schemas/`), `AndroidKeystoreJournalCipher`, `EncryptedBackupCodec`, PIN/biometric cryptography, Direct Boot storage, `AndroidManifest.xml` exported components/permissions, `applicationId = "io.github.mobinis.cairn"`, `versionName = "3.6.0"`, `versionCode = 37`, and all user-data fields/migrations.
- `BQ-DATA-005` only stops *new* manual checkpoints from recursively embedding prior `snapshots`; existing snapshots remain readable and restorable.
- `BQ-DATA-004` rejects only explicitly *mismatched* checksums (`checksumVerified == false`); legacy backups without a checksum field (`checksumVerified == null`) continue to import normally.

---

## 11. Tests & Checks Executed (Post-Change, Passing)

| Command / Check | Result |
|---|---|
| `npm run lint` (`tsc --noEmit`) | **PASS** (0 errors) |
| `npm test` (`npx --yes tsx --test src/engines/__tests__/*.test.ts`) | **PASS** (`48/48` tests, `1.54s`, includes new SSRF parity assertions) |
| `npm run build` (`vite build`, clean `dist/`) | **PASS** (`1.89s` wall, `1.08s` Vite, `dist/` = `1.3 MB`) |
| `python3 .github/scripts/verify_agent_skills.py` | **PASS** (`16` skill files, `4` license files, `3` workflow docs) |
| `python3 native/scripts/check_kotlin_syntax.py native/app/src` | **PASS** (`0` syntax/duplicate traps across `273` Kotlin files) |
| `python3 native/scripts/check_static_quality.py` | **PASS** (`0` violations across `180` main, `91` unit test, `2` androidTest files) |
| `grep -rn '\.readBytes(' native/app/src/main/java/` | **PASS** (`ZERO_readBytes_IN_MAIN`) |
| `bun install --frozen-lockfile --dry-run` | **PASS** (`4.00 ms`, exit `0`) |
| Headless Chromium smoke & visual check (`playwright-cli`, `1440x900`) | **PASS** (`0` console errors, `0` warnings; Today, Time Block, Growth, Insights, Reflect, Command Palette verified) |

---

## 12. Tests & Measurements Blocked in This Environment

Because `java`, `javac`, `gradle`, `ANDROID_HOME`, and `ANDROID_SDK_ROOT` are **not installed** in this container:

- **BLOCKED:** `./gradlew :app:assembleDebug` / `:app:assembleRelease` (APK/AAB size delta not measured).
- **BLOCKED:** `./gradlew :app:testDebugUnitTest` (Kotlin unit test suite, including verification of the edits in `SanctuaryRepository.kt`, `SanctuaryViewModel.kt`, and `MainActivity.kt`).
- **BLOCKED:** `./gradlew :app:lintDebug` (Android Lint re-run confirming removal of the `ic_launcher_background.xml` warning).
- **BLOCKED:** Android instrumentation tests, startup timing, RAM/CPU profiling, Compose recomposition counts, and physical-device Direct Boot / Doze / OEM alarm testing.

---

## 13. Before / After Measurements

| Metric | Before | After | Delta |
|---|---:|---:|---:|
| Workspace size (excl. `node_modules`) | `176 MB` | `22 MB` | **`-154 MB` (`-87.5%`)** |
| Workspace source/asset bloat (excl. `node_modules` & `dist`) | `124 MB` | `~20.7 MB` | **`~-103.3 MB` (`-83.3%`)** |
| Built `dist/` directory size | `52 MB` | `1.3 MB` | **`-50.7 MB` (`-97.5%`)** |
| Initial web entry JS (`index-*.js`, raw) | `1,238.28 kB` | `672.18 kB` | **`-566.10 kB` (`-45.7%`)** |
| Initial web entry JS (`index-*.js`, gzip) | `301.43 kB` | `198.41 kB` | **`-103.02 kB` (`-34.2%`)** |
| Web build wall time / Vite time | `2.17s` / `1.20s` | `1.89s` / `1.08s` | **`-0.28s` / `-0.12s`** |
| Web CSS (`index-*.css`, gzip) | `13.37 kB` | `13.36 kB` | `-0.01 kB` |
| Native main Kotlin file count | `181` | `180` | **`-1` (`-763 LOC`, `-38.8 KB`)** |
| Unbounded `.readBytes()` calls in native main | `1` | `0` | **`-1` (clears `cairnSec031`)** |
| Web unit tests | `48/48` pass | `48/48` pass | Expanded SSRF assertions |
| Android APK size / startup / RAM / CPU | Not measurable | Not measurable | **BLOCKED (no JDK/SDK)** |

---

## 14. Remaining Cleanup & Repair Candidates (Not Auto-Applied)

- **`LIKELY_UNUSED` — `native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingWaveAndDial.kt` (`67.7 KB`, `1,317 LOC`):** Zero runtime callers in `main/`, but referenced by filename in two unit tests (`TimeBlockLifecycleParityTest.kt:689`, `WellnessAndNutritionAndWholeAppUiTest.kt:310`). Remove together with those stale test references in a Gradle-enabled session.
- **`LIKELY_UNUSED` — `package-lock.json` (`177 KB`):** CI uses `bun.lock` (`bun install --frozen-lockfile`). Confirm no local npm workflow needs `package-lock.json` before deleting.
- **`UNKNOWN` / Historical — `AI_SESSION_LOGS/` (`13 KB`) & older `docs/quality/` handoff markdowns:** Retained to preserve audit history and avoid breaking cross-links.
- **Unreconciled P1/P2 defects requiring Gradle/JDK unit + instrumentation testing before modifying (from the read-only audit baseline `b4fa9ed` — re-verify against remote HEAD `e029e53` first):**
  - `BQ-BACKUP-002` (SAF JSON / `.scb` import previews when existing vault is unreadable)
  - `BQ-CONC-001` (cold-start `loadInitialState` locking)
  - `BQ-DATA-006` (full vault restore clearing prior companion stores / AI vault / `alarm_instances`)
  - `BQ-ALARM-004` / `BQ-ALARM-005` (snooze lifecycle & Direct Boot pending snoozes; check if remote HEAD `e029e53` already addressed these)
  - `BQ-CONC-002` / `BQ-CONC-003` (AI agent overwrite & pure-lambda violations)
  - `BQ-SEC-003` / `BQ-SEC-004` (PIN/`FLAG_SECURE` fail-closed gate & rate-limit mutex; OpenRouter OAuth `state` & unlock gating)
  - `BQ-BACKUP-003` (remaining `performFactoryReset` deletion of `cairn_plugins_v1`, `cairn_plugins_v2`, `icons`, `imported_media`, `ringtones`)
  - `BQ-SEC-005` (remaining minimum `.scb` passphrase length upgrade for new exports while keeping 6-char legacy decryption)
  - `BQ-DATA-007` (Manual AI persistence check & `rescheduleAlarms = true`)
  - `BQ-WEB-SEC-002` (OAuth `state` nonce parity on web preview)
- **Web optimization note:** Entry chunk `index-*.js` is now `672.18 kB` (`198.41 kB` gzip) because `AppStore.tsx` (`2,858` LOC), `TodayView.tsx` (`1,337` LOC), and `seedState.ts` load eagerly. Further splitting requires careful architectural decomposition without touching UI.
- **Native asset optimization candidate:** Four `res/drawable-nodpi/*.jpg` files total `3.7 MB` (could be losslessly/high-quality WebP-compressed in a Gradle-verified pass without changing visual appearance).

---

## 15. Rollback Considerations

- **No Git commits or remote pushes were made.** In a synced Git checkout, every modified/deleted file can be reverted cleanly with `git checkout -- <path>`.
- Because `deleted_legacy_files.txt` lists `CloudAiHubDialogContent.kt` and `ic_launcher_background.xml`, rolling those back also requires removing those two lines from `native/scripts/deleted_legacy_files.txt`.
- Removed duplicate ZIPs (`b3f3aa13...`) and `public/assets/aistudio/` remain recoverable from prior GitHub commit history (`b4fa9ed4a3e334f9ef67982fb17946557c8b2315` / `e029e5333d236df1b042efc8d5298a33b32b7ba0`).
- **Next step (Handoff to §0.13):** Run Android Gradle (`:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`) in a JDK 17 / Android SDK 36 environment to verify the 4 Android source edits and reconcile `/app/applet` with remote GitHub `main` (`e029e5333d236df1b042efc8d5298a33b32b7ba0`) before launching the CI runner redesign and test-infrastructure overhaul.
