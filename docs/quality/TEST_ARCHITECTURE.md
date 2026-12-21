# Cairn Test Architecture

Canonical verification architecture across **Cairn Native Android (`native/`, `io.github.mobinis.cairn`, `v3.6.0`, `versionCode = 37`)** and **Cairn Web Companion (`src/`, Vite + React + TypeScript SPA)**.

---

## 1. Unified 3-Tier Execution Model

Every check produces explicit, honest outcomes (`PASS`, `FAIL`, `SKIP_ENVIRONMENT`) via `scripts/quality/run-qa.sh`. Missing JDK 17, Android SDK 36, `adb`, or KVM is **never** treated as a passing run.

| Tier | Command / CI Workflow | Scope | Speed | Enforced Gates |
|---|---|---|---|---|
| **Tier 1: Fast Feedback** | `bash scripts/quality/run-qa.sh --tier 1`<br>(`.github/workflows/repo-checks.yml`) | Static integrity + Web logic & types | ~5–15s | `verify_agent_skills.py`, `check_kotlin_syntax.py`, `check_static_quality.py`, `validate-test-inventory.py`, `bash -n scripts/quality/*.sh`, `npm run lint` (`tsc --noEmit`), `npm test` (`scripts/quality/run-web-tests.mjs`) |
| **Tier 2: PR Verification** | `bash scripts/quality/run-qa.sh --tier 2`<br>(`.github/workflows/native.yml`, `static-and-unit` in `cairn-qa-emulator.yml`) | Tier 1 + Web bundle + Android JVM, Robolectric, Room migration, Android Lint, Debug APK | ~3–8m (JDK 17 CI) | `npm run build`, `./gradlew :app:testDebugUnitTest :app:jacocoTestDebugUnitTestReport :app:lintDebug :app:cairnQaReport :app:assembleDebug`, `generate-bug-report.py --require-tests` |
| **Tier 3: Nightly / Emulator / Release** | `bash scripts/quality/run-qa.sh --tier 3`<br>(`.github/workflows/cairn-qa-emulator.yml`) + Playwright live crawl | Connected Android instrumentation + chaos + compatibility matrix + Live Chromium E2E UI verification | ~15–35m | `:app:connectedDebugAndroidTest`, `summarize_android_tests.py --min-tests 80 --require-all-discovered`, `run-aggressive-emulator-chaos.sh`, `collect-android-diagnostics.sh`, `generate-bug-report.py`, `sync-bugs-to-github-issues.js`, headless Chromium `playwright-cli` walkthroughs |

### Single-Responsibility Automation Scripts
- `scripts/quality/run-qa.sh [--tier 1|2|3]` — Unified honest runner across static, web, JVM, and connected Android layers.
- `scripts/quality/run-web-tests.mjs` — Discovers every `src/**/*.test.{ts,tsx}` file dynamically and executes them via `tsx --test`. Ensures no web test directory is ever silently orphaned.
- `scripts/quality/validate-test-inventory.py` — Scans Kotlin unit (`>= 1000` `@Test`), `androidTest` (`>= 80` `@Test` with exact `summarize_android_tests.py` parity), TS tests, enforces zero `@Ignore`/`@Disabled`/`Thread.sleep(` and unescaped-JSON literals, and confirms `package.json` `"test"` executes every `src/**/*.test.ts*` file.
- `native/scripts/check_kotlin_syntax.py` — Template-aware Kotlin syntax, delimiter, duplicate top-level type, and `->`/`to` trap checker.
- `native/scripts/check_static_quality.py` — Enforces zero `!!` in production Kotlin, zero raw `Color(...)` / `FontWeight.Black` outside `ui/theme/`, zero `WebView` / `GlobalScope` / `allowMainThreadQueries` / hardcoded secrets, and zero banned test patterns.
- `scripts/quality/generate-bug-report.py` — Aggregates JUnit XML, Gradle build logs, `chaos-failures.txt`, `monkey.txt`, and Cairn-PID-scoped `logcat.txt` into `BUG_LOG.md` + `bug-log.json` (`--require-tests` refuses false `CLEAN` when 0 XML tests executed).
- `scripts/quality/verify_uiautomator_screen.py` — Parses Android `uiautomator dump` XML (`--self-test`) to assert non-blank UI, foreground package, zero OS crash/ANR dialogs, and exact destination title/subtitle for all 12 `SanctuaryRoute`s & 14 `GrowthHub`s.
- `scripts/quality/collect-android-diagnostics.sh` & `scripts/quality/run-aggressive-emulator-chaos.sh` — Runs **inside** `reactivecircus/android-emulator-runner@v2` (`dash`-safe POSIX `/bin/sh` wrappers) before emulator teardown, checking ADB exit codes explicitly (`diagnostics-errors.txt` / `run_checked_adb`), capturing per-route screenshots + `ui-dumps/`, checking logcat deltas, and running strict deterministic Monkey without `--ignore-security-exceptions`.
- `.github/workflows/cairn-qa-emulator.yml` — Decouples `build-app-apk` (`:app:assembleDebug`) from `build-test-apk` (`:app:assembleDebugAndroidTest`) so `emulator-app-exploration` runs even if `androidTest` fails to compile; `instrumentation-smoke` and `instrumentation-matrix` require both APKs; `qa-quality-gate` (`if: always()`) fails loudly if any required lane did not succeed. PR-only `cancel-in-progress` prevents cancelling scheduled/main investigations.

---

## 2. Device & Browser Compatibility Matrix

| Target | Profile / Environment | Execution Cadence | Purpose & Covered Surfaces |
|---|---|---|---|
| **Cloud Emulator Smoke** | API 35 (Android 15), `x86_64`, `pixel_6`, `google_apis` | PR & push to `main` | Edge-to-edge (`targetSdk = 36`), Hardware Keystore, Compose UI matrix across all 12 routes & 14 Growth hubs, WorkManager, Loopback HTTP |
| **Cloud Compatibility A** | API 34 (Android 14), `x86_64`, `pixel_6`, `google_apis` | Nightly (`04:20 UTC`) & manual | Android 14 exact-alarm (`SCHEDULE_EXACT_ALARM`) & `canUseFullScreenIntent()` gates |
| **Cloud Compatibility B** | API 26 (Android 8.0, `minSdk`), `x86_64`, `pixel_6`, `google_apis` | Nightly (`04:20 UTC`) & manual | Notification channel creation, baseline Keystore, legacy storage APIs |
| **Physical Reference Device** | Samsung Galaxy M31s (`360x800 dp`, Android 12 / One UI 4.1) & API 31–36 ARM64 | Manual pre-release | Real reboot Direct Boot firing, One UI battery killer / Doze alarm delivery, hardware `BiometricPrompt`, real `DocumentsUI` SAF picker, TalkBack & `1.3x–2.0x` font scale |
| **Web Companion Browser** | Headless Chromium (`1440x900` desktop + `390x844` mobile), dark/light mode | Every web verification round via `playwright-cli` | All routes, modals, CBT/Journal, Time Blocking drag/split, Growth hubs, Settings JSON backup import/export, zero uncaught console/page errors |

---

## 3. Protected Architecture Invariants (Do Not Alter Unless Explicitly Requested)

1. Room database schema version `5` (`native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json`) — strictly additive migrations (`MIGRATION_1_2`..`MIGRATION_4_5`), zero `fallbackToDestructiveMigration`.
2. Fail-closed encrypted `state_vault` (`AndroidKeystoreJournalCipher`, AES-256-GCM) and `.scb` PBKDF2 + AES-GCM `EncryptedBackupCodec`.
3. Direct Boot Device-Protected Storage (`DeviceProtectedAlarmStore`, `noBackupFilesDir`, `AtomicFile`, zero journals/PINs/credentials in DPS).
4. `AndroidManifest.xml` exported components (`.MainActivity`, `.alarms.BootReceiver`, `.widget.SelfCareHeroWidgetProvider`) and non-exported alarm components (`.alarms.HardAlarmActivity`, `.alarms.AlarmRingingService`, `.alarms.AlarmReceiver`).
5. Package identity `io.github.mobinis.cairn` and release R8/signing configuration.
6. Non-destructive CI provisioning: official Google `commandlinetools-linux-11076708_latest.zip` + `actions/cache@v6`, runner-aware Kotlin/Gradle memory sizing (`-Xmx3072m` Gradle / `-Xmx4096m` Kotlin baseline), zero `continue-on-error: true`.

---

## 4. Failure Triage & Historical CI Root Causes

### Triage Order When `cairn-qa-emulator.yml` Fails
1. Inspect `BUG_LOG.md` (checks `BUILD_OR_INFRA_FAILED` vs `BUGS_FOUND` vs `CLEAN`) and `instrumentation-summary.md` (verifies `>= 80` executed tests and 0 missing `@Test` methods).
2. Read `crash-triage.txt` and Cairn-PID-filtered `logcat.txt` findings (`FATAL EXCEPTION`, `ANR`, `OutOfMemoryError`, `SecurityException`).
3. Inspect `final-screen.png` for blocking OS dialogs, permission prompts, lock screen, or modal traps.
4. Cross-check `activities.txt`, `alarms.txt`, `notifications.txt`, `meminfo.txt`, `monkey.txt`, and `run-meta.txt` (`GRADLE_RC`).

### Key CI Infrastructure Lessons Preserved
- **SDK setup:** Never use unpinned `android-actions/setup-android@v3`; use official `commandlinetools-linux-11076708_latest.zip`.
- **Emulator runner shell:** `reactivecircus/android-emulator-runner@v2` executes `script:` via `/usr/bin/sh` (`dash`), so `PIPESTATUS` and bash arrays fail with `Bad substitution`; always capture `.rc` files under POSIX `/bin/sh -n` and collect diagnostics **before** teardown.
- **Dependency lockfile:** `bun.lock` is the single dependency lockfile (`bun install --frozen-lockfile`).
- **One-way sync orphan guard:** `native/scripts/deleted_legacy_files.txt` explicitly guards deleted Kotlin files (`CopilotRoutingAndBreathEngine.kt`, `PluginDeclarativeRenderer.kt`, `ic_stat_sanctuary.xml`) until `git rm` cleans remote sync drift.

---

## 5. Pre-Release Sign-Off Checklist

- [ ] `bash scripts/quality/run-qa.sh` shows **0 FAIL** and **0 SKIP_ENVIRONMENT** on release CI host.
- [ ] `.github/workflows/repo-checks.yml` green on `main`.
- [ ] `.github/workflows/native.yml` green on `main` (`:app:testDebugUnitTest`, `:app:lintDebug`, `:app:cairnQaReport`, `:app:assembleDebug`).
- [ ] `.github/workflows/cairn-qa-emulator.yml` green on `main` for API 35 smoke **plus** API 34 & API 26 (`minSdk`) matrix.
- [ ] `instrumentation-summary.md` confirms `>= 80` executed tests (`84+` discovered), `0` failed/errored/skipped.
- [ ] `BUG_LOG.md` confirms `CLEAN` (`0` unique findings across JVM, Emulator, Monkey, and Logcat).
- [ ] Web Playwright desktop (`1440x900`) & mobile (`390x844`) crawl clean with zero console/page errors.
- [ ] Manual physical-device spot check passes: Hard alarm under Doze + reboot Direct Boot, PIN + Biometric lock & 5-attempt cooldown, custom icon picker + error fallback, scoped AI Hub provider catalogs, `24h Blocks` square grid at `1.3x–2.0x` font scale, `.scb` export & restore, and protected invariants unchanged.
