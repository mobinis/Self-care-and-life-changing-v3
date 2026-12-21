# Cairn — Phase 0 Verification Evidence Log

**Audit Date:** 2026-12-20 (container clock)  
**Purpose:** Separate **actually executed checks** from **static scripts**, **self-tests**, **remote CI history**, and **blocked/unexecuted Android runtime checks**. Never treat a static script or synthetic self-test as proof of Android behavior.

---

## 1. Environment & Tooling Inventory

| Check / Tool | Observed Result | Status | Impact |
|---|---|---|---|
| `git` binary | `2.34.1` present | `VERIFIED` | Binary exists, but repo metadata absent |
| `.git` directory | `GIT_ABSENT` (`test -d .git` failed) | `BLOCKED` | Cannot inspect `HEAD`, `git log`, `git diff`, commit SHA, or push status |
| `node` / `npm` / `bun` | `v22.24.0` / `10.9.9` / `1.4.5` | `VERIFIED` | Web `tsc`, `npm test`, and JS syntax checks can run |
| `python3` | `3.11.2` (no `PyYAML`) | `VERIFIED` | Static QA Python scripts run; YAML validated structurally only |
| `playwright-cli` | `0.1.22` | `VERIFIED` | CLI installed, **no Web E2E test suite wired into CI** |
| `java` / `javac` / `kotlinc` / `gradle` | **NOT INSTALLED** | `BLOCKED` | Zero Kotlin compilation, unit tests, lint, or APK builds locally |
| `adb` / `emulator` | **NOT INSTALLED** | `BLOCKED` | Zero emulator boot, install, logcat, or instrumentation runs locally |
| `JAVA_HOME` / `ANDROID_HOME` / `ANDROID_SDK_ROOT` | **UNSET** | `BLOCKED` | No Android SDK 36 toolchain |
| `/dev/kvm` | **ABSENT** | `BLOCKED` | Hardware-accelerated x86_64 emulator impossible in sandbox |
| `ruby` / `yq` | **NOT INSTALLED** | `BLOCKED` | YAML schema tools unavailable locally |

---

## 2. Exact Repository File & LOC Counts (Observed Directly)

| Surface | Count | Details | Status |
|---|---:|---|---|
| Native `main` Kotlin (`native/app/src/main/java/`) | **182 files / 176,629 LOC** | `domain` (+ `domain/harness`) = 71, `ui/screens` = 39, `plugins` = 13, `alarms` = 12 | `VERIFIED` |
| Native JVM tests (`native/app/src/test/`) | **100 files / 1,034 `@Test`** | Inventory parsed via `validate-test-inventory.py` (**not compiled/run**) | `VERIFIED` (inventory only) |
| Native `androidTest` (`native/app/src/androidTest/`) | **13 files / 84 `@Test`** | Inventory parsed via `validate-test-inventory.py` (**not compiled/run**) | `VERIFIED` (inventory only) |
| Web `src/` **all** TS/TSX | **51 files / 30,565 LOC** | Non-test + test combined | `VERIFIED` |
| Web `src/` **non-test** TS/TSX | **38 files / 28,452 LOC** | Excludes `*.test.ts(x)`, `*.spec.ts(x)`, `__tests__` | `VERIFIED` |
| Web `src/` **test** TS/TSX | **13 files / 2,113 LOC / 64 cases** | Executed via `npm test` (`64/64 PASS`) | `VERIFIED` |
| `docs/product/` | **14 files** | All cited source paths exist (`0 MISSING`) | `VERIFIED` |
| `docs/quality/` | **15 files** (before Phase 0) | +4 Phase 0 deliverables = 19 files | `VERIFIED` |
| `public/downloads/` | **1 file** (`BloomQuest-App-Release.zip`, 23M) | `CAIRN_MAIN_AGGRESSIVE_QA_SYSTEM.zip` **MISSING** | `VERIFIED` |
| Root non-source clutter | Present | `AI_SESSION_LOGS`, `app`, `bloomquest-release.zip`, `BloomQuest-Restored-Checkpoint-Android.zip`, `checkpoints`, `walkthrough.md` | `VERIFIED` |

---

## 3. Checks Actually Executed & Observed Results

### 3.1 Runtime Test Execution

| Command / Suite | Observed Output | What It Actually Proves | What It Does **NOT** Prove | Status |
|---|---|---|---|---|
| `npm test` (Web Companion) | **64/64 PASS**, 13 test files, `2,042.89 ms` | Pure TypeScript domain/engine logic passes unit tests under Node | Does **not** prove React DOM rendering, mobile nav layout, browser persistence, or real user flows | `VERIFIED` (engine logic only) |

### 3.2 Static Analysis, Syntax & Script Self-Tests (NOT Android Runtime Proof)

| Check | Observed Result | Limitation | Status |
|---|---|---|---|
| `bash scripts/quality/run-qa.sh --tier 1` | **7/7 PASS**: `verify_agent_skills.py`, `check_kotlin_syntax.py` (295 `.kt` files), `check_static_quality.py` (0 violations across 182 main / 100 unit / 13 `androidTest`), `validate-test-inventory.py` (100 unit/`1034`, 13 `androidTest`/`84`, 13 TS/`64`), Web `tsc`, Web `npm test` (`64/64`) | Python syntax check is **not** `kotlinc`; cannot catch type errors, missing args, or non-exhaustive `when` | `VERIFIED` (static/web only) |
| `bash -n scripts/quality/*.sh` | **PASS** | Shell syntax only; does not execute `adb` or emulator | `VERIFIED` (syntax only) |
| POSIX `/bin/sh -n` on 3 inline `android-emulator-runner` blocks | **PASS** | Shell syntax only | `VERIFIED` (syntax only) |
| `python3 scripts/quality/verify_uiautomator_screen.py --self-test` | **PASS** | Synthetic hand-crafted XML fixtures only — **not** real Compose `uiautomator dump` output | `VERIFIED` (synthetic self-test only) |
| `python3 scripts/quality/run-android-instrumentation-fast.py --self-test` | **PASS** | Script logic self-test only — **no** emulator ran | `VERIFIED` (synthetic self-test only) |
| `python3 scripts/quality/generate-bug-report.py --self-test` | **PASS** | Parser self-test only | `VERIFIED` (synthetic self-test only) |
| `node --check scripts/quality/sync-bugs-to-github-issues.js` | **PASS** | JS syntax only | `VERIFIED` (syntax only) |

### 3.3 Direct Production Source Scans (Read-Only Evidence)

| Scan | Exact Result | Exact Locations / Notes | Status |
|---|---|---|---|
| `AppDatabase` version & schemas | Version `5` (`2.json`, `3.json`, `4.json`, `5.json`) | Under `native/app/schemas/` | `VERIFIED` |
| `runBlocking` in `native/app/src/main/java/` | **`0`** | None found | `VERIFIED` |
| `fallbackToDestructiveMigration` / `allowMainThreadQueries` | **`0`** | None found | `VERIFIED` |
| `TODO` / `FIXME` / `HACK` / `XXX` markers | **`0`** in `native/app/src/main/java/`, **`0`** in `src/` | None found | `VERIFIED` |
| Empty `catch` blocks in `native/app/src/main/java/` | **`11` total** (`9` bare empty, `2` commented swallows) | `AlarmKlaxonPlayer.kt`: L334, L510, L547, L605, L617, L624, L630; `AlarmRingingService.kt`: L469; `BootReceiver.kt`: L55 (bare), L174 (commented); `SelfCareHeroWidgetProvider.kt`: L82 (commented) | `VERIFIED` |
| `.first(...)` / `.last(...)` calls in `native/app/src/main/java/` | **`111` calls** | Individual guard review not yet performed | `VERIFIED` (count only) |
| `MainActivity.kt` `plugin://` deep link extra | **`N-BUG-22` confirmed** | `L171` `SAFE_NAV_EXTRA_REGEX = Regex("^[a-z0-9_]{1,48}$")`, `L175` trims/filters, `L400` checks `pendingRoute.startsWith("plugin://")` (unreachable via `EXTRA_OPEN_ROUTE`) | `VERIFIED` |
| `AppShellChrome.kt` bottom tab `"Reflect"` | **`P-02` confirmed** | `L931-938`: `label = "Reflect"`, `selected = activeNavGroup == BottomNavGroupId.INSIGHTS`, `onSelectRoute(SanctuaryRoute.INSIGHTS)` | `VERIFIED` |
| `src/App.tsx` mobile bottom nav | **Confirmed omission** | `L565-572`: `Home`, `Schedule`, `+`, `Growth`, `Insights` (no `Reflect`/Journal) | `VERIFIED` |
| `PinSecurityAndBackupEngine.kt` seed data | **Confirmed** | `BigBuckBunny.mp4` (`L972, L976`); `Daily Prayer (Namaz)` (`L672, L680`); `Hike Pacific Crest Trail Section` (`L495, L985`) | `VERIFIED` |
| `docs/quality/TEST_GAPS.md:11` dead zip path | **Confirmed** | References `public/downloads/CAIRN_MAIN_AGGRESSIVE_QA_SYSTEM.zip` (absent) | `VERIFIED` |
| `docs/product/EXISTING_PRODUCT_AUDIT.md:18` Web LOC | **Confirmed stale** | Claims `34` files / `25,418` LOC; actual `38` non-test (`28,452` LOC) / `51` total (`30,565` LOC) | `VERIFIED` |

---

## 4. Remote CI History vs Local Disk State

| CI Run / Commit | Job | Observed Result | Notes |
|---|---|---|---|
| Run `#10` (`c087a38`) | Native compile (`:app:compileDebugKotlin`) | **`FAILED`** | `ProviderModelCatalog.kt:128` non-exhaustive `when`, `RemindersScreen.kt:1271` unresolved `viewModel`; 0 JUnit XML executed |
| Run `#13` (`cca1ef6`, run `50749832649`) | APK build / `:app:compileDebugAndroidTestKotlin` | **`FAILED`** | 3 API-drift errors: `CairnAiProvidersAndAdversarialInstrumentationTest.kt:205-211`, `CairnPersistenceMigrationAndRecoveryInstrumentationTest.kt:208`, `CairnWholeAppDataAndPersistenceVariationsInstrumentationTest.kt:69` |
| Run `#13` (`cca1ef6`) | Emulator Smoke & Chaos / Compatibility Matrix | **`SKIPPED`** | Blocked by failed `:app:compileDebugAndroidTestKotlin` |
| Local disk patches (`N-BUG-19`..`N-BUG-21`) | Fix 3 Run `#13` test compile errors | **`BLOCKED` (uncompiled)** | Present on disk, **never** compiled with JDK 17; `.git` absent so commit inclusion unknown |

---

## 5. Checks NOT Executed (Blocked)

| Check | Status | Blocker |
|---|---|---|
| `:app:compileDebugKotlin` | **`BLOCKED`** | No JDK 17 / Android SDK 36 |
| `:app:assembleDebug` / `:app:assembleRelease` | **`BLOCKED`** | No JDK 17 / Android SDK 36 |
| `:app:lintDebug` | **`BLOCKED`** | No JDK 17 / Android SDK 36 |
| `:app:testDebugUnitTest` (1,034 `@Test`) | **`BLOCKED`** | No JDK 17 / Gradle |
| `:app:compileDebugAndroidTestKotlin` (84 `@Test`) | **`BLOCKED`** | No JDK 17 / Android SDK 36 |
| Emulator `adb install` + cold launch (API 35/34/26) | **`BLOCKED`** | No `adb`, `emulator`, `/dev/kvm` |
| Real `uiautomator dump` hierarchy verification | **`BLOCKED`** | No running emulator |
| UI-driven `am kill` process-death verification | **`BLOCKED`** | No running emulator + no existing test |
| Compose Accessibility Test Framework (API 34+) | **`BLOCKED`** | Requires API 34+ emulator/device |
| Web Playwright E2E suite in CI | **`UNVERIFIED`** | No CI E2E suite exists |

---

## 6. Evidence Summary Table

| Category | Count / Scope |
|---|---|
| **`VERIFIED`** | Web `npm test` (`64/64`), Tier-1 static checks (`7/7`), shell/JS syntax checks, script `--self-test`s, file/LOC counts, source-level defects (`N-BUG-22`, `P-02`, Web mobile nav, doc drift, 11 empty catches, 111 `.first()`/`.last()`). |
| **`FAILED`** | Remote CI Run `#13` (`:app:compileDebugAndroidTestKotlin`, 3 errors); earlier Run `#10` (`:app:compileDebugKotlin`). |
| **`BLOCKED`** | Git commit check (`.git` absent), ALL Gradle/Kotlin/Lint/APK builds, ALL JVM unit runs (1,034 `@Test`), ALL `androidTest` runs (84 `@Test`), ALL emulator runs. |
| **`UNVERIFIED`** | Real Android UI behavior, real `uiautomator` XML matching, process-death data survival, hardware biometrics/SAF/reboot alarms, live LLM API calls, Web UI/mobile rendering. |
