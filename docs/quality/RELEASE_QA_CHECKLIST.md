# Release QA Checklist

Run before cutting a release APK/tag of **Cairn** (`io.github.mobinis.cairn`):

- [ ] `bash scripts/quality/run-qa.sh` shows **0 FAIL** (and on release host/CI, **0 SKIP_ENVIRONMENT**).
- [ ] `.github/workflows/repo-checks.yml` green on `main` (`verify-agent-skills` + `verify-static-and-ts`).
- [ ] `.github/workflows/native.yml` green on `main` (`:app:testDebugUnitTest`, `:app:lintDebug`, `:app:cairnQaReport`, `:app:assembleDebug`).
- [ ] `.github/workflows/cairn-qa-emulator.yml` green on `main` for API 35 smoke **plus** manual/nightly API 34 & API 26 (`minSdk`) matrix.
- [ ] `instrumentation-summary.md` confirms `>= 26` executed tests, `0` failed, `0` errored, `0` skipped, `0` missing discovered `@Test` methods.
- [ ] `BUG_LOG.md` confirms `CLEAN` (`0` unique findings across JVM tests, emulator tests, Monkey chaos, and Logcat).
- [ ] Manual spot-check on a physical Android device:
  - [ ] Hard alarm rings under Doze & after device reboot (Direct Boot).
  - [ ] PIN + biometric lock/unlock & 5-attempt cooldown work.
  - [ ] Settings → Profile → **Choose icon** selects a valid PNG/JPG and rejects oversized/corrupt files cleanly (and shows toast if no picker app exists).
  - [ ] AI Hub → switching between Gemini, OpenRouter, Groq, DeepSeek, Anthropic, Ollama, and OpenCode shows **only** that provider's models (zero OpenRouter leakage).
  - [ ] Time Blocking → `24h Blocks` square grid opens Hour Detail sheet smoothly in light & dark mode at large font scale (`1.3x`–`2.0x`).
  - [ ] Encrypted `.scb` backup export & restore succeed with passphrase and reject wrong passphrase.
- [ ] Verify protected invariants unchanged: Room schema v5, Keystore ciphers, Direct Boot storage layout, `AndroidManifest.xml` exported components/permissions, `applicationId`.
