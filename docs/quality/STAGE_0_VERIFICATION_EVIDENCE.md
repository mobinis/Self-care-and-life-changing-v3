# Cairn — Stage 0 Verification Evidence

**Date:** 2026-12-21  
**Authorization:** `Stage 0 — Readiness and Verification` (**AUTHORIZED**); `Phase 3 (Stages 1–5)` (**`NOT AUTHORIZED`**)  
**Environment:** Local sandbox (`/app/applet`) — `Python 3.11.2`, `Node v22.24.0`, `npm 10.9.9`; JDK 17, Android SDK 36, `adb`, `emulator`, `/dev/kvm`, and `.git` **absent**.  
**Parent Report:** [`STAGE_0_READINESS_REPORT.md`](STAGE_0_READINESS_REPORT.md) · [`VERIFICATION_LEDGER.md`](../governance/VERIFICATION_LEDGER.md)

**Evidence Discipline:** Every entry distinguishes direct CLI execution from historical CI logs and static scans. No skipped or blocked Android command is reported as `PASS`.

---

## 1. Direct CLI & Script Executions (`2026-12-21`)

### A. Passing Local Checks (Static Analysis, Web Build/Tests & QA Tooling Self-Tests)

| Check | Exact Command | Working Dir | Exit Code | Observed Result & Scope Limit |
|---|---|---|---|---|
| **Git / Agent Skills Verification** | `python3 .github/scripts/verify_agent_skills.py` | `/app/applet` | `0` | `OK: verified 16 skill files, 4 license files, and 3 workflow docs.` |
| **Kotlin Regex Syntax Trap Check** | `python3 native/scripts/check_kotlin_syntax.py native/app/src` | `/app/applet` | `0` | `OK: 0 syntax/duplicate traps across 295 Kotlin file(s).` *(Regex/brace check only — NOT `kotlinc`.)* |
| **Static Quality Policy** | `python3 native/scripts/check_static_quality.py` | `/app/applet` | `0` | `OK: 0 static quality violations across 182 main, 100 unit test, and 13 androidTest file(s).` |
| **Test Inventory Integrity** | `python3 scripts/quality/validate-test-inventory.py` | `/app/applet` | `0` | `100` unit files (`1,034 @Test`), `13` `androidTest` files (`84 @Test`, `84` discovered), `13` TS test files (`64` cases), `errors: []`. |
| **Shell Script Syntax** | `bash -n scripts/quality/*.sh` | `/app/applet` | `0` | All shell scripts in `scripts/quality/` parsed with zero syntax errors. |
| **Web TypeScript Typecheck** | `npm run lint` (`tsc --noEmit`) | `/app/applet` | `0` | Clean exit; zero TypeScript errors across `src/` (`51` `.ts`/`.tsx` files). |
| **Web Production Build** | `npm run build` (`vite build`) | `/app/applet` | `0` | Built `dist/` in `1.13s` (`dist/` ignored by `.gitignore:4`). |
| **Web Engine & UI Unit Tests** | `npm test` (`node scripts/quality/run-web-tests.mjs`) | `/app/applet` | `0` | `64 / 64` tests passed across `13` TS test files (`1925.6 ms`, TAP v13). *(Does not prove Android Compose UI.)* |
| **Unified Tier-1 QA Runner** | `bash scripts/quality/run-qa.sh --tier 1` | `/app/applet` | `0` | `7/7` Tier-1 checks `[PASS]` (`exit=0`). |
| **Unified Tier-3 QA Runner** | `bash scripts/quality/run-qa.sh --tier 3` | `/app/applet` | `0` | Tier-1 (`7/7`) + Web `npm run build` `[PASS]`; all `4` Android lanes reported `[SKIP_ENVIRONMENT]` honestly. |
| **UIAutomator Verifier Self-Test** | `python3 scripts/quality/verify_uiautomator_screen.py --self-test` | `/app/applet` | `0` | `[self-test] PASS` *(Synthetic XML fixtures only — NOT live device XML.)* |
| **Instrumentation Fast Verifier Self-Test** | `python3 scripts/quality/run-android-instrumentation-fast.py --self-test` | `/app/applet` | `0` | `[self-test] PASS` (`5/5` synthetic checks). |
| **Bug Radar Self-Test** | `python3 scripts/quality/generate-bug-report.py --self-test` | `/app/applet` | `0` | `[self-test] PASS` (verifies `BUILD_OR_INFRA_FAILED` & `ZERO_TESTS_EXECUTED` refusal on synthetic inputs). |
| **GitHub Sync Script Syntax** | `node --check scripts/quality/sync-bugs-to-github-issues.js` | `/app/applet` | `0` | Valid JavaScript syntax. |

### B. Failing / Blocked Local Checks (Git & Android Toolchain)

| Check | Exact Command | Working Dir | Exit Code | Verbatim Failure / Blocker Output |
|---|---|---|---|---|
| **Git Repository Probe** | `git rev-parse --is-inside-work-tree` | `/app/applet` | `128` | `fatal: not a git repository (or any of the parent directories): .git` (`GIT_ABSENT`) |
| **Android Binary Toolchain Probe** | `which java javac gradle adb emulator` | `/app/applet` | `1` | No `java`, `javac`, `gradle`, `adb`, or `emulator` in `$PATH`. |
| **Java Runtime Probe** | `java -version` | `/app/applet` | `127` | `/bin/sh: 1: java: not found` |
| **Environment Vars Probe** | `env \| grep -E 'JAVA_HOME\|ANDROID_HOME\|ANDROID_SDK_ROOT' \|\| true` | `/app/applet` | `0` *(empty)* | `JAVA_HOME`, `ANDROID_HOME`, and `ANDROID_SDK_ROOT` are all unset. |
| **KVM Hardware Acceleration Probe** | `ls -la /dev/kvm` | `/app/applet` | `2` | `ls: cannot access '/dev/kvm': No such file or directory` |
| **Android Gradle Tasks (`8` tasks)** | `sh native/gradlew -p native <task> --no-daemon` (`:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin`, `:app:compileDebugAndroidTestKotlin`, `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:check`) | `/app/applet` | `1` | `ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.` |
| **API 35 Emulator Instrumentation** | Attempted via `run-qa.sh --tier 3` | `/app/applet` | `SKIP_ENVIRONMENT` | Blocked by missing `adb`, `emulator`, Android SDK, and `/dev/kvm`. |

---

## 2. Signing, Schema, & Fixture Inspection Evidence

| Gate | Inspected Paths | Observed Empirical Facts |
|---|---|---|
| **`P3-GATE-03` (Signing)** | `native/app/build.gradle.kts:63-111`, `.github/workflows/native.yml:369-384`, `native/debug-only.keystore` | `native/debug-only.keystore` exists (`2,698` bytes). `build.gradle.kts` reads `RELEASE_KEYSTORE_PATH` / `RELEASE_STORE_FILE`. If missing (`hasReleaseSigning == false`), `buildTypes.release` **silently omits `signingConfig`** rather than throwing a build error. `native.yml:380-383` exits `0` (`has_release=false`) when GitHub secrets are unset. |
| **`P3-GATE-04` (Room v5 & Backups)** | `native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/`, `**/*.scb`, `**/*.db`, `res/xml/backup_rules.xml` | Exported schemas exist for `2.json`, `3.json`, `4.json`, `5.json` (`5.json` = `36,496` bytes, `1,167` lines; `1.json` absent). Glob search across entire repo found **`0` `.scb` files** and **`0` `.db`/`.sqlite` files**. `backup_rules.xml` excludes databases, sharedprefs, `datastore`, `restore_points`, `imported_media`, and Direct Boot JSONs. Existing `MigrationTestHelper` tests construct minimal rows in code only. |
| **`P3-GATE-05` (Theme Coupling)** | `ui/theme/Theme.kt`, `ui/theme/ThemePresets.kt`, `plugins/PluginAppearanceAndMediaEngine.kt` | `plugins/` -> `ui.theme` = **`0` imports**. `ui.theme/` -> `plugins/` = **`5` imports**: `Theme.kt:13-14` (`PluginFontPack`, `PluginThemePack`) and `ThemePresets.kt:20-22` (`PluginAppearanceAndMediaEngine`, `PluginFontPack`, `PluginThemePack`). Only runtime call from `ThemePresets.kt` into `PluginAppearanceAndMediaEngine` is line `295` (`auditAndApplyThemePack(it)`). Inbound references: `SelfCareHeroNativeTheme` (`8` files), `PluginThemePack` (`5` files), `PluginFontPack` (`4` files), `PluginAppearanceAndMediaEngine` (`10` files). |

---

## 3. Historical CI & Remote Audit Provenance (Not Re-Executed Here)

- **CI Run `#10` (`c087a38`, Historical):** Failed `:app:compileDebugKotlin` (`N-BUG-11` in `ProviderModelCatalog.kt:128`, `N-BUG-12` in `RemindersScreen.kt:1271`). Local disk fixes exist; uncompiled locally.
- **CI Run `#13` (`cca1ef6`, run `50749832649`, Historical):** Failed `:app:compileDebugAndroidTestKotlin` (`N-BUG-19`..`21`), skipping emulator jobs. Local disk fixes exist; uncompiled locally.
- **CI Run `#18` (`50783748711`, Historical):** Failed `:app:compileDebugUnitTestKotlin` (`N-BUG-23` in `ComposeHubsAndFormsRobolectricTest.kt:37`, `N-BUG-24` in `DirectAiAndViewModelHardeningTest.kt:173`). Both unit tests fixed on local disk (`2026-12-21`), cross-checked statically across all `113` test files (`0` remaining import/enum/signature defects); Gradle compilation blocked locally. See [`ANDROID_QUALITY_RECOVERY_REPORT.md`](ANDROID_QUALITY_RECOVERY_REPORT.md).
- **Remote GitHub Audit (`CAIRN_GITHUB_SYNC_MANIFEST.md`):** Inspected `mobinis/Self-care-and-life-changing-v3` `main` at HEAD `ab3af74a7063bd92bfad97f9900f579621838fe5` (`2026-12-21 09:55:37 UTC`), independently corroborating `6/6` governance docs, `14/14` Phase 2.5 docs, and exact plugin/AI LOC (`28,600` / `30,330` and `14,274`), with a doc-only PR manifest pending review. *(Remote presence does NOT prove byte-for-byte parity with local `.git`-less disk.)*

---

## 4. Protected Baseline Files Integrity (`sha256sum`)

All 6 baseline files remain **bit-for-bit identical** before and after Stage 0:

| Protected File | Verified SHA-256 |
|---|---|
| `native/app/build.gradle.kts` | `ec68d86085151b1f92643d105248a144400dc9b11da49aaffbb52c81c920e901` |
| `native/app/src/main/AndroidManifest.xml` | `5eea358fb4b1ad76aff4f965c01ebb130a67001d1388795e6bd65fb6352cb72e` |
| `native/app/src/main/java/com/selfcarehero/nativeapp/data/AppDatabase.kt` | `2ae18716e61acd412a8fbf828a2ba8d43193eafb8365347e29f2e38882ee92ce` |
| `native/app/src/main/java/com/selfcarehero/nativeapp/data/Entities.kt` | `2280cc76654dac808478c9a5f1cd0e004b71968014f23c3254206af7d5760bd7` |
| `.github/workflows/cairn-qa-emulator.yml` | `4ecc1c6147cf333c946985482dc9344b4e34330aa24c873a7114d4286648e4ce` |
| `.github/workflows/native.yml` | `bd0fe3e4a23a2ef4fa66d35f7795037dffc3b5c0ba9b8131652de78d5ef6d766` |
