# Cairn Test Gaps & Environment Blockers

Honest record of execution checks **blocked in this container** and remaining test-coverage gaps across Native Android and Web Companion.

---

## 1. Environment Blockers in This Sandbox (gVisor Container)

- **No JDK 17 / Android SDK 36 / Gradle Execution:** `java`, `javac`, `kotlinc`, `gradle`, `adb`, and `emulator` are not installed (`ANDROID_HOME` and `JAVA_HOME` unset). `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, and `:app:compileDebugAndroidTestKotlin` **did not run locally** and require GitHub Actions CI (`.github/workflows/native.yml` & `.github/workflows/cairn-qa-emulator.yml`).
- **No `/dev/kvm`:** Hardware-accelerated Android emulators (`x86_64`) cannot boot inside the sandbox.
- **No `.git` / Remote Push Access:** Workspace has no git remote credentials; deliverables are inspected as local file diffs and archived in `public/downloads/CAIRN_MAIN_AGGRESSIVE_QA_SYSTEM.zip`.

---

## 2. Unverified or Partially Covered Test Surfaces

### Native Android
1. **Compose Interactive UI Coverage on Hubs (`QA-NATIVE-01` — ADDRESSED):**
   - Added `native/app/src/test/java/com/selfcarehero/nativeapp/ComposeHubsAndFormsRobolectricTest.kt` exercising Compose interactive UI, button clicks, and empty form validation rules across Life Atlas, Becoming Studio, Fieldbook, and Library/Courses.
   - Added Phase 3.1 engineering foundation test suites (`ErrorHandlingHardeningTest.kt`, `ComposeNavigationAndDeepLinkRobolectricTest.kt`, `PersistenceAndProcessDeathRecoveryRobolectricTest.kt`) and 2 new instrumentation tests in `CairnPersistenceMigrationAndRecoveryInstrumentationTest.kt` while strengthening navigation/fuzz assertions in existing instrumentation suites without altering catalogue test names.
   - Total native test suite now includes 103 unit test files (`1,070` `@Test` methods) and 13 instrumentation test files (`87` `@Test` methods). Execution of all Kotlin compile, JVM unit, Lint, and `androidTest` targets remains blocked locally (`CI_PENDING`) until run under JDK 17 + Android SDK 36.
2. **Real Live LLM HTTP Endpoints:** Automated tests intentionally run against `LoopbackHttpTestServer` to stay offline, zero-cost, and deterministic; live Gemini / OpenRouter / Groq / Anthropic / Ollama network verification remains a manual opt-in check.
3. **Physical-Device Power Cycle & OEM Doze Immunity:** True reboot `LOCKED_BOOT_COMPLETED` Direct Boot delivery and One UI / Xiaomi / MIUI background battery killer behavior cannot be fully proven on a cloud emulator.
4. **Hardware `BiometricPrompt` UI:** Emulator cannot validate real fingerprint/face sensor failures and OS credential fallbacks.
5. **Real `DocumentsUI` SAF Picker Round-Trip:** Crash safety on missing picker (`ActivityNotFoundException`), bitmap `OutOfMemoryError`, and corrupt stream decoding are unit/instrumentation tested, while external Gallery/Files provider return intents depend on a real OS picker package.
6. **Compose Accessibility Test Framework (ATF API 34+):** Meaningful ATF checks require real API 34+ emulator/device runs (Robolectric ATF results are inconclusive per `enabling-accessibility-checks` skill).
7. **`Square24HourDayGrid` Pixel-Diff Goldens:** Interactive open/occupied slot clicks and date switches are verified in UI instrumentation (`CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest`), while visual pixel-diff baselines remain a future add-on.
8. **Release APK R8 Runtime Verification:** `:app:assembleRelease` (`isMinifyEnabled = true`, `isShrinkResources = true`) runs only in `.github/workflows/native.yml` with keystore/JVM CI.
9. **CI Run #13 Re-Run & Phase 3.1 Navigation/Persistence Suites Pending Live JDK 17 + Emulator Run:** Decoupled `.github/workflows/{native.yml,cairn-qa-emulator.yml}`, `prune_legacy_files.sh`, new Robolectric navigation/persistence/error-handling unit suites, and upgraded instrumentation assertions have **not** executed against real JDK 17 Gradle or an API 35/34/26 emulator yet. See `docs/quality/EMULATOR_QA_PIPELINE_REPORT.md`.
10. **`plugin://` Deep-Link Runtime Verification (`N-BUG-22` & `QA-PHASE31-NAV` — FIXED LOCALLY, CI PENDING):** `MainActivity.sanitizeNavExtra` accepts strictly validated `plugin://<id>[/<screen>]` URIs and defers consumption until `!isStateLoading`; Robolectric Compose (`ComposeNavigationAndDeepLinkRobolectricTest.kt`) and `Phase2NavigationAndHomeTest.kt` regression checks were added, while real emulator navigation into an installed plugin remains pending CI execution.

### Web Companion
1. **Interactive Form Validation & Action Logic (`actionValidationEngine.ts` — COVERED):**
   - Added `src/engines/actionValidationEngine.ts` covering CBT thought isolation, reminder time normalization, past-midnight split block clamping, completed workout set counts, exact-ID AI Undo targeting, unsupported agent tool refusal, and monotonic ID generation (`src/engines/__tests__/actionValidationEngine.test.ts`).
   - Total web suite includes 14 test files (`68` unit test cases) passing under `node scripts/quality/run-web-tests.mjs`.
   - Live browser interactions, modal escape resets, and accessibility labels verified via headless Chromium (`playwright-cli`).
2. **Web Audio Oscillator & Browser Notifications:** Headless Chromium cannot inspect speaker audio frequency fidelity or OS notification tray UI directly; verified only up to browser API call boundaries without exceptions.
3. **Browser Quota Exhaustion (`QuotaExceededError`):** Simulated via storage guard tests, while physical browser disk-full behavior varies by engine.
