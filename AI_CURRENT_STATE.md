# AI Current State — BloomQuest / Cairn (v3.5.0)

Last Verified: 2026-12-01 (Post-Batch-2 Today & Navigation Web Slice Complete; `AI_CORE_OPERATING_RULES.md` Enforced)

---

## 1. Repository, Git & Provenance State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Original Audited Commit** | `4acb002a7d874002e47889840411d3874b7ab7e8` (`2026-11-28`, `chore: rebrand to Cairn and update to v3.5.0`) | `CONFIRMED` |
| **Cleanup Commits Upstream** | `cdbb6f95` (`2026-11-30`) -> **`f97a299eb274408dc26403b63867d92dea617e24`** (`2026-11-30 10:24:19 +0600`, `build: enforce persistent release signing`) | `CONFIRMED` |
| **Local Workspace `.git`** | **Absent** (`git status` fails: `fatal: not a git repository`). Diffs verified against external clone `/tmp/repo-verify` at `f97a299`. | `CONFIRMED` |
| **Unpushed / Workspace Delta vs `f97a299`** | **Batch 1 Time Blocking (`src/` & `tests/`):** `src/utils/timeBlockLifecycle.ts` (new), `src/components/timeblocking/TimeBlockEditSheet.tsx` (new), `tests/timeblocking-remodel-batch1.test.ts` (new), `src/components/timeblocking/BetaTimeBlockAgenda.tsx` (modified), `src/components/timeblocking/TimeBlockingView.tsx` (modified). **Batch 2 Today & Navigation (`src/` & `tests/`):** `src/utils/todayNavigation.ts` (new), `tests/today-nav-remodel-batch2.test.ts` (new), `src/App.tsx`, `src/components/HeaderBar.tsx`, `src/components/BottomNav.tsx`, `src/components/ActionSheet.tsx`, `src/screens/TodayScreen.tsx` (modified; `src/components/systems/TodaysSystemCard.tsx` reverted to `f97a299` so zero Life Systems files are altered). **Permanent Rules & Continuity (2026-12-01):** `AI_CORE_OPERATING_RULES.md` (new), `AI_PROJECT_CONTRACT.md`, `AI_CURRENT_STATE.md`, `AI_CHANGE_LEDGER.md`, `AI_DECISION_LOG.md`, `AI_BLOCKERS_AND_UNKNOWNs.md`, `AI_TEST_EVIDENCE.md`, `AI_FILE_OWNERSHIP_MAP.md`, `docs/README.md`, `AI_SESSION_LOGS/2026-12-01_0135_core-operating-rules-and-batch1-handoff.md`, `AI_SESSION_LOGS/2026-12-01_0235_batch2-today-nav-start.md`, `AI_SESSION_LOGS/2026-12-01_0955_batch2-today-nav-complete.md`. **Environment/External diffs:** `bun.lock` (`103,268` B on disk differs from `f97a299`), local `app/google-services.json`, and 3 absent upstream large ZIPs (`bloomquest-release.zip`, `BloomQuest-Restored-Checkpoint-Android.zip`, `public/downloads/BloomQuest-App-Release.zip`). | `CONFIRMED` |
| **Current Task Stage** | **Batch 2 (`Today & Primary Navigation`) Web Vertical Slice `COMPLETE` -> Next batch: `Batch 3 — Feynman Recall` (plus native `OPEN-007` parity deferred)** | `CONFIRMED` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + DataStore |
| **Web PWA & Preview (`src/`)** | `self-care-hero` (`core` preset uses `io.github.mobinis.cairn`) | N/A | `3.5.0` (`STORAGE_VERSION = 23`) | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4, `vite-plugin-pwa` |
| **Legacy `app/` (`OPEN-002` staged)** | `com.aistudio.selfcarehero.kzpvqw` | `com.example.selfcarehero` | `25` / `"2.5.0"` | `24 / 35 / 35` Kotlin/Compose WebView host; `12` stale `assets/web` bloat files removed; skeleton + `google-services.json` kept frozen |
| **Legacy `android/` (`OPEN-003` frozen)** | `com.bloomquest.app` | `com.bloomquest.app` | `26` / `"3.4.0"` | `22 / 34 / 34` Capacitor 8.6 Java wrapper (frozen, disabled in CI) |

---

## 3. Signing, Binaries, Lockfiles, Remodeling & Plugin Status

- **Permanent Release Keystore (`OPEN-001` Option B — `CONFIRMED` Absence Locally):**
  - `f97a299` enforces reading `.local-signing/cairn-release.keystore` without auto-regeneration (Rule 5 compliant).
  - **Current workspace status:** `/app/applet/.local-signing/` is **NOT present** in this container mount (`CONFIRMED` via `ls`), because it is gitignored and did not travel through remote sync. Under Rule 5 & Rule 9, **do NOT regenerate** a replacement automatically; restore from the owner's offline backup when building/signing a release APK. Actual APK signing remains **`BLOCKED`** here without JDK 17, Android SDK 36, and the keystore.
- **Local APKs & Download Manifest (`OPEN-005`):** **`0` `.apk` files exist locally**. `public/downloads/mirrors.json` sets `localApkAvailable: false`, `localDebugApkAvailable: false`, `mirrors: []`.
- **Package Manager / Lockfiles (`OPEN-004`):** **`npm` (`package-lock.json`, `176,897` B) is the sole canonical package manager** (`DEC-009`). Note: `bun.lock` (`103,268` B) is currently present on disk again (`CONFIRMED` — container/remote state), while `npm ci` / `npm test` remain canonical.
- **Verification Gate (`npm` / Web):** `npm ci` PASS, `verify:alarm-lock` **`7/7`**, `npm test` **`329/329`** (`45` suites across `45` test files incl. `today-nav-remodel-batch2.test.ts`), focused 5-file regression **`35/35`**, `lint_applet` **`0` errors**, `compile_applet` **PASS**, `expensive-device-reality-audit.test.ts` **`23/23` PASS**, headless Chromium (`playwright-cli`) final mobile (`390x844`) captures (`b2-final-today-390.png`, `b2-final-today-layers-390.png`, `b2-final-nav-back-390.png`) **PASS** (`0` console errors, `0` warnings, `scrollWidth === 390`, BottomNav `69px`, `0` `<44px` buttons). Native Gradle/device/signing execution remains **`BLOCKED`**.
- **Remodeling Status:**
  - **Batch 1 — Time Blocking:** Web (`src/` + `tests/`) **`COMPLETE`**; Native Android (`native/`) parity **`NOT_STARTED` / `DEFERRED`** (`OPEN-007`, `BLOCKED` locally for build/test).
  - **Batch 2 — Today & Navigation:** Web (`src/` + `tests/`) **`COMPLETE`** (explicit `Happening now` / `Next` / `Planned today` / `Completed today` / `More for today` layers, loading/error/empty states, unified `Low-Energy / MVD` banner & `HeaderBar` toggle, multi-step history Back, `ActionSheet` Focus Timer wiring); Native Android (`native/`) parity **`NOT_STARTED` / `DEFERRED`** (`OPEN-007`, `BLOCKED` locally for build/test).
- **Plugin Platform:** **Zero plugin code exists** (`CONFIRMED`). Static `APP_VARIANTS` in `src/config.ts` are boolean feature-flag presets, not plugins.

---

## 4. Next Action (`GATE`)

- **Next action:** Wait for user instruction to start **`Batch 3 — Feynman Recall`** (or native Android Kotlin parity porting for `TimeBlockingScreen.kt`, `TodayScreen.kt`, `AppShellChrome.kt`, `MainActivity.kt` under `OPEN-007`), and preserve the Batch 2 snapshot (`/tmp/cairn-batch2-today-nav-2026-12-01.tar.gz`).
- **Prohibited without authorization:** Silently regenerating `.local-signing/` keystore, altering the 7 `verify:alarm-lock` files or `native/` alarms/Direct Boot/Room migrations/`STORAGE_VERSION`, modifying Life Systems/Mind Map/Feynman Recall/plugins prematurely, leaving unfinished code silently, or pushing/publishing APKs.
