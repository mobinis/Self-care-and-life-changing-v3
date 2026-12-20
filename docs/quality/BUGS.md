# Bugs Found & Fixed

## Fixed in This QA & Hardening Cycle
| ID | Severity | Area | Root Cause | Fix & Regression Test |
|---|---|---|---|---|
| **B-001** | High | AI Hub Model Selector (`AiHubV3Screen.kt`, `SanctuaryViewModelAgentHarness.kt`) | Only `OpenRouterOAuthHelper.OPENROUTER_RECOMMENDED_MODELS` was rendered as curated model chips; switching providers left stale `customServerModel` (e.g., `:free` OpenRouter IDs) active in non-OpenRouter providers and OpenCode/Ollama bridges. | Added `ProviderModelCatalog.kt` strictly scoping models by `DirectAiProviderKind` and `BYOK_PRESETS` host (preserving `gemini-4-hydrogen`, `gemini-helium`, `gemini-3.5-flash-lite`), synced `customServerModel` via `LaunchedEffect`, updated `selectDirectAiProvider` to sanitize stale IDs, and rendered provider-scoped model chips in BYOK Vault. Verified by `ProviderModelCatalogAndSafetyTest.kt` and `CairnAiProvidersAndAdversarialInstrumentationTest.kt`. |
| **B-002** | High | Icon & SAF File Picker Crash (`SettingsScreen.kt`, `ThemeAndSafeguardsPanels.kt`, `BackupSafManager.kt`) | `imagePicker.launch(arrayOf("image/*"))` and 5 backup/restore SAF `launch(...)` calls were unguarded against `ActivityNotFoundException` / `SecurityException`; `validateAndCopyCustomIcon` only caught `Exception` (missing `OutOfMemoryError`); avatar decode didn't verify `outWidth > 0 && outHeight > 0` before sampling. | Wrapped all 6 document/image picker launches in `runCatching` with toast fallbacks, caught `OutOfMemoryError` in `BackupSafManager.validateAndCopyCustomIcon`, added dimension positivity guard in `SettingsScreen.kt`, and added edge-case assertions in `ProviderModelCatalogAndSafetyTest.kt` + `CairnAiProvidersAndAdversarialInstrumentationTest.kt`. |
| **B-003** | High | Instrumentation Suite Compile Error (unapplied `CAIRN_COMPLETE_QA_DELIVERY.zip`) | `CairnPersistenceMigrationAndRecoveryInstrumentationTest.kt:70` had unescaped quotes inside a Kotlin string literal (`"{"v":25,"coins":42}"`). | Fixed to `"""{"v":25,"coins":42}"""` upon integration and added trap detection to `scripts/quality/validate-test-inventory.py`. |
| **B-004** | High | Emulator CI Workflow (unapplied `CAIRN_COMPLETE_QA_DELIVERY.zip`) | Used broken `android-actions/setup-android@v3`, ran diagnostics after emulator teardown, and targeted `qa/cloud-emulator-foundation` instead of `main`. | Rebuilt `.github/workflows/cairn-qa-emulator.yml` on `main` using Google `commandlinetools-linux-11076708_latest.zip`, in-emulator `collect-android-diagnostics.sh`, API 35 smoke + API 34/26 nightly matrix. |

## Previously Applied Hardening Verified Present in Live Repo
- **N-004:** Strict OAuth callback URI parser in `OpenRouterOAuthHelper.parseCallbackCode`.
- **N-005:** Hardened SSRF IPv4/IPv6/NAT64/Teredo/6to4 host filtering in `CloudAiHubEngine.kt`.
- **N-006:** Typed `DirectBootLoadResult` handling in `DeviceSelfTestRunner.kt`.
- **N-007:** Cross-date guard in `TimeBlockLifecycleEngine.combineAdjacentBlocks`.
