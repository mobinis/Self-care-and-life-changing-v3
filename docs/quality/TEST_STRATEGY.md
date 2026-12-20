# Test Strategy

Cairn uses a 4-layer defense-in-depth QA strategy enforcing zero silent skips and zero fake passes:

1. **Static & Policy Gates (fast, no JDK required)**
   - `python3 .github/scripts/verify_agent_skills.py`
   - `python3 native/scripts/check_kotlin_syntax.py native/app/src`
   - `python3 native/scripts/check_static_quality.py` (blocks `@Ignore`, `@Disabled`, `Thread.sleep`, raw colors/`FontWeight.Black` outside `ui/theme/`, `WebView`, `GlobalScope`, `allowMainThreadQueries`, hardcoded secrets)
   - `python3 scripts/quality/validate-test-inventory.py` (verifies counts & catches unescaped JSON string literal traps)
   - `bash -n scripts/quality/*.sh`
2. **Web Companion Verification**
   - `npm run lint` (`tsc --noEmit`), `npm test` (52 engine/UI tests), `npm run build` (`vite build`)
3. **Android JVM Unit, Robolectric, Coverage & Lint (JDK 17 + SDK 36)**
   - `:app:testDebugUnitTest` (97 files, 1021 `@Test` methods, including `CairnAggressiveWholeAppFuzzAndStressTest`)
   - `:app:jacocoTestDebugUnitTestReport`
   - `:app:lintDebug`
   - `:app:cairnQaReport` (`--min-tests 950`)
   - `scripts/quality/generate-bug-report.py` aggregates JVM failures into `BUG_LOG.md` + `bug-log.json`
4. **Cloud Android Emulator Instrumentation & Chaos Lab (GitHub Actions KVM runner)**
   - `.github/workflows/cairn-qa-emulator.yml` runs `:app:connectedDebugAndroidTest` (8 files / 7 test classes, 28 `@Test` methods) on API 35 for every PR/push on `main`, and API 34 + API 26 (`minSdk`) nightly.
   - `scripts/quality/run-aggressive-emulator-chaos.sh` runs deep-link fuzzing, orientation/font-scale stress, and scoped `adb shell monkey` (`1500` events default) while the emulator is live (reinstalling `app-debug.apk` if `connectedDebugAndroidTest` uninstalled it).
   - `scripts/quality/collect-android-diagnostics.sh` dumps Logcat, `dumpsys`, memory info, crash triage, and screenshot PNG **inside** the emulator runner before teardown.
   - `scripts/quality/generate-bug-report.py` merges emulator JUnit XML, `monkey.txt`, and `logcat.txt` into deduplicated `BUG_LOG.md` + `bug-log.json` appended to `$GITHUB_STEP_SUMMARY`.
   - `native/scripts/summarize_android_tests.py` fails non-zero if fewer than 26 tests run, any discovered `@Test` is missing, or any test fails/errors/skips.

## Protected Invariants
Never modify Room schema `v5` JSON, Keystore cipher implementations, Direct Boot alarm storage layout, `AndroidManifest.xml` exported components/permissions, `applicationId` (`io.github.mobinis.cairn`), or release signing config to make tests pass.
