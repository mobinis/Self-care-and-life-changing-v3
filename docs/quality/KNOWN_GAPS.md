# Known Gaps & Blocked Checks

Honest record of checks that **could not execute** in the gVisor workspace snapshot and remaining test coverage gaps:

## Environment Blockers in This Workspace
- **No JDK 17 / Android SDK / Gradle execution:** `java`, `javac`, `kotlinc`, `gradle`, `adb`, and `emulator` are absent (`ANDROID_HOME`/`JAVA_HOME` unset). `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, and `:app:compileDebugAndroidTestKotlin` are **NOT executed** here — they must run in GitHub Actions (`.github/workflows/cairn-qa-emulator.yml` & `.github/workflows/native.yml`).
- **No `/dev/kvm`:** Hardware-accelerated Android emulator cannot run in gVisor sandbox.
- **No `.git` metadata or GitHub push access:** Changes are delivered in the canonical workspace archive (`public/downloads/CAIRN_MAIN_AGGRESSIVE_QA_SYSTEM.zip`) or via AI Studio GitHub sync to `main`.

## Remaining Test Coverage Gaps
- **Live cloud LLM integration tests:** CI tests use `LoopbackHttpTestServer` to avoid external API charges/flakes and secret exposure. Real provider API calls (Gemini, OpenRouter, Groq, Anthropic, Ollama) remain manual opt-in checks.
- **Physical-device power-cycle / OEM Doze tests:** True reboot Direct Boot firing and OEM battery killer immunity cannot be proven by emulator alone.
- **BiometricPrompt hardware UI:** Emulator cannot prove real fingerprint/face sensor fallback paths.
- **Custom image picker end-to-end SAF result:** Picker launch crash protection (`ActivityNotFoundException` & `OutOfMemoryError`) and descriptor/dimension validation are covered, but real DocumentsUI intent round-trip depends on device gallery/files provider.
- **Accessibility Test Framework (ATF API 34+):** Meaningful Compose ATF runs require real API 34+ device/emulator execution (`enabling-accessibility-checks` skill).
- **`Square24HourDayGrid` pixel-diff screenshot goldens:** Interactive Compose open/occupied slot behavior is tested in instrumentation UI tests; visual pixel-diff baselines remain a future add-on once API 35 smoke baselines stabilize.
