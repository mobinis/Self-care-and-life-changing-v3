# Cairn — Android Quality Recovery Verification Evidence

**Date:** 2026-12-21  
**Workspace:** `/app/applet` (`mobinis/Self-care-and-life-changing-v3`)  
**Phase 3 (`Stages 1–5`) Authorization:** **`NOT AUTHORIZED`**  
**Evidence Rule:** Every entry below comes from direct CLI execution on `2026-12-21` **after** applying the two unit-test repairs (`N-BUG-23`, `N-BUG-24`). Blocked commands are recorded explicitly as **`BLOCKED`** or **`SKIP_ENVIRONMENT`**—never `PASS`.

---

## 1. Repository / Git State & Toolchain Probes

| Probe | Exact Command | Working Dir | Exit Code | Verbatim Output / Observed Reality |
|---|---|---|---|---|
| **Git Branch** | `git rev-parse --abbrev-ref HEAD` | `/app/applet` | `128` | `fatal: not a git repository (or any of the parent directories): .git` (`GIT_ABSENT`) |
| **Git HEAD** | `git rev-parse HEAD` | `/app/applet` | `128` | `fatal: not a git repository (or any of the parent directories): .git` |
| **Git Status** | `git status --short` | `/app/applet` | `128` | `fatal: not a git repository (or any of the parent directories): .git` |
| **Git Log** | `git log -n 5` | `/app/applet` | `128` | `fatal: not a git repository (or any of the parent directories): .git` |
| **Git Remotes** | `git remote -v` | `/app/applet` | `128` | `fatal: not a git repository (or any of the parent directories): .git` |
| **Git Refs** | `git show-ref` | `/app/applet` | `128` | `fatal: not a git repository (or any of the parent directories): .git` |
| **Binary Tools** | `which java javac gradle adb emulator` | `/app/applet` | `1` | *(empty — none of `java`, `javac`, `gradle`, `adb`, `emulator` present in `$PATH`)* |
| **Java Version** | `java -version` | `/app/applet` | `127` | `/bin/sh: 1: java: not found` |
| **Env Vars** | `env \| grep -E 'JAVA_HOME\|ANDROID_HOME\|ANDROID_SDK_ROOT' \|\| true` | `/app/applet` | `0` *(empty)* | `JAVA_HOME`, `ANDROID_HOME`, and `ANDROID_SDK_ROOT` are all unset |
| **KVM Device** | `ls -la /dev/kvm` | `/app/applet` | `2` | `ls: cannot access '/dev/kvm': No such file or directory` |

*Discrepancy Note:* Because `.git` is absent from `/app/applet`, remote GitHub commit `3909343249dae050603f5facc48d6e68913d97b1` and CI Run `#18` (`50783748711`) commit provenance cannot be verified via local Git commands.

---

## 2. Android Gradle Commands (Every Task Explicitly Attempted Post-Repair)

All 8 Gradle verification tasks were invoked via `sh native/gradlew -p native <task> --no-daemon`:

| Gradle Task | Exact Command | Exit Code | Status | Verbatim Output |
|---|---|---|---|---|
| **`:app:compileDebugKotlin`** | `sh native/gradlew -p native :app:compileDebugKotlin --no-daemon` | `1` | **`BLOCKED`** | `ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.` |
| **`:app:compileDebugUnitTestKotlin`** | `sh native/gradlew -p native :app:compileDebugUnitTestKotlin --no-daemon` | `1` | **`BLOCKED`** | `ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.` |
| **`:app:compileDebugAndroidTestKotlin`** | `sh native/gradlew -p native :app:compileDebugAndroidTestKotlin --no-daemon` | `1` | **`BLOCKED`** | `ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.` |
| **`:app:assembleDebug`** | `sh native/gradlew -p native :app:assembleDebug --no-daemon` | `1` | **`BLOCKED`** | `ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.` |
| **`:app:assembleDebugAndroidTest`** | `sh native/gradlew -p native :app:assembleDebugAndroidTest --no-daemon` | `1` | **`BLOCKED`** | `ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.` |
| **`:app:testDebugUnitTest`** | `sh native/gradlew -p native :app:testDebugUnitTest --no-daemon` | `1` | **`BLOCKED`** | `ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.` |
| **`:app:lintDebug`** | `sh native/gradlew -p native :app:lintDebug --no-daemon` | `1` | **`BLOCKED`** | `ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.` |
| **`:app:check`** | `sh native/gradlew -p native :app:check --no-daemon` | `1` | **`BLOCKED`** | `ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.` |

**Result:** `0` Android Kotlin files compiled locally; `0 / 1,034` JVM unit tests executed locally; `0 / 84` instrumentation tests executed locally; `0` Android Lint checks executed locally; `0` APK builds or emulator runs executed locally.

---

## 3. Repository QA, Static Checks & Web Companion Execution (Post-Repair)

| Check | Exact Command | Working Dir | Exit Code | Result & Scope Limit |
|---|---|---|---|---|
| **Agent Skills & Links** | `python3 .github/scripts/verify_agent_skills.py` | `/app/applet` | `0` (`PASS`) | `OK: verified 16 skill files, 4 license files, and 3 workflow docs.` |
| **Kotlin Regex Syntax Check** | `python3 native/scripts/check_kotlin_syntax.py native/app/src` | `/app/applet` | `0` (`PASS`) | `OK: 0 syntax/duplicate traps across 295 Kotlin file(s).` *(NOT semantic `kotlinc`.)* |
| **Static Quality Policy** | `python3 native/scripts/check_static_quality.py` | `/app/applet` | `0` (`PASS`) | `OK: 0 static quality violations across 182 main, 100 unit test, and 13 androidTest file(s).` |
| **Test Inventory Integrity** | `python3 scripts/quality/validate-test-inventory.py` | `/app/applet` | `0` (`PASS`) | `100` unit files (`1,034 @Test`), `13` `androidTest` files (`84 @Test`, `84` discovered), `13` TS test files (`64` cases), `errors: []`. |
| **Unified Tier-1 QA** | `bash scripts/quality/run-qa.sh --tier 1` | `/app/applet` | `0` (`PASS` static/Web) | `7/7` Tier-1 checks `[PASS]`. |
| **Unified Tier-3 QA** | `bash scripts/quality/run-qa.sh --tier 3` | `/app/applet` | `0` (`PASS` static/Web; `SKIP_ENVIRONMENT` Android) | Tier-1 (`7/7`) + Web `npm run build` `[PASS]`; all `4` Android lanes (`unit tests`, `lint`, `debug APK`, `instrumentation`) explicitly logged `[SKIP_ENVIRONMENT]`. |
| **Web Typecheck** | `npm run lint` (`tsc --noEmit`) | `/app/applet` | `0` (`PASS`) | Zero TypeScript errors across `src/`. |
| **Web Unit Tests** | `npm test` (`node scripts/quality/run-web-tests.mjs`) | `/app/applet` | `0` (`PASS`) | `64 / 64` tests passed across `13` TS files (`2569.9 ms`). *(Pure TS engine/utility logic only; does not verify Android Compose.)* |
| **Web Production Build** | `npm run build` (`vite build`) | `/app/applet` | `0` (`PASS`) | Built `dist/` cleanly in `1.39s` (`2263` modules transformed; `dist/` gitignored). |
| **Shell Syntax** | `bash -n scripts/quality/*.sh` | `/app/applet` | `0` (`PASS`) | Clean syntax across all quality shell scripts. |
| **QA Tooling Self-Tests** | `verify_uiautomator_screen.py --self-test`, `run-android-instrumentation-fast.py --self-test`, `generate-bug-report.py --self-test`, `node --check scripts/quality/sync-bugs-to-github-issues.js` | `/app/applet` | `0` (`PASS` synthetic) | Synthetic XML/log fixtures & JS syntax checks passed cleanly; not live emulator evidence. |

---

## 4. Protected Baseline Files SHA-256 Verification (`6/6 MATCH`)

| Protected File | SHA-256 Digest (`2026-12-21`) | Baseline Match |
|---|---|---|
| `native/app/build.gradle.kts` | `ec68d86085151b1f92643d105248a144400dc9b11da49aaffbb52c81c920e901` | **MATCH (`UNCHANGED`)** |
| `native/app/src/main/AndroidManifest.xml` | `5eea358fb4b1ad76aff4f965c01ebb130a67001d1388795e6bd65fb6352cb72e` | **MATCH (`UNCHANGED`)** |
| `native/app/src/main/java/com/selfcarehero/nativeapp/data/AppDatabase.kt` | `2ae18716e61acd412a8fbf828a2ba8d43193eafb8365347e29f2e38882ee92ce` | **MATCH (`UNCHANGED`)** |
| `native/app/src/main/java/com/selfcarehero/nativeapp/data/Entities.kt` | `2280cc76654dac808478c9a5f1cd0e004b71968014f23c3254206af7d5760bd7` | **MATCH (`UNCHANGED`)** |
| `.github/workflows/cairn-qa-emulator.yml` | `4ecc1c6147cf333c946985482dc9344b4e34330aa24c873a7114d4286648e4ce` | **MATCH (`UNCHANGED`)** |
| `.github/workflows/native.yml` | `bd0fe3e4a23a2ef4fa66d35f7795037dffc3b5c0ba9b8131652de78d5ef6d766` | **MATCH (`UNCHANGED`)** |
