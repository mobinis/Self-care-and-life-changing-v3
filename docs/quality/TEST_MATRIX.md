# Test Matrix

Maps real repository test suites to features and risk areas. All file paths exist in the repository.

| Suite File | Layer | `@Test` Count | Coverage Focus |
|---|---|---:|---|
| `native/app/src/androidTest/java/com/selfcarehero/nativeapp/CairnEndToEndJourneysInstrumentationTest.kt` | Instrumentation (Compose UI) | 3 | Cold launch, Home/Plan/Grow/Reflect nav, Quick Add & More sheet (`SanctuaryMoreMenuSheet`) → AI Co-Pilot, dark mode recreation persistence, `EXTRA_OPEN_ROUTE` deep link |
| `native/app/src/androidTest/java/com/selfcarehero/nativeapp/CairnPinAlarmsAndWorkersInstrumentationTest.kt` | Instrumentation (Compose + WorkManager) | 4 | PIN lockout after 5 wrong taps + unlock, `AlarmWatchdogWorker` channel restore + periodic enqueue, `NudgeAlarmWorker` empty/valid inputs, `BootReceiver` spoof rejection + alarm health/state machine |
| `native/app/src/androidTest/java/com/selfcarehero/nativeapp/CairnPersistenceMigrationAndRecoveryInstrumentationTest.kt` | Instrumentation (Room + Keystore + DE) | 5 | Room stepwise migration 2→3→4→5 preserving `state_vault`, corrupted encrypted vault fail-closed (`LockedOrCorrupt`), companion store GCM tamper detection, `.scb` backup round-trip/bit-flip, Direct Boot `.bak` recovery & corrupt event quarantine |
| `native/app/src/androidTest/java/com/selfcarehero/nativeapp/CairnAiProvidersAndAdversarialInstrumentationTest.kt` | Instrumentation (Loopback HTTP + Security) | 5 | Real `HttpURLConnection` Gemini `x-goog-api-key` loopback, OpenAI 302 redirect block + secret redaction + cancel flag, OpenCode serve health/session + traversal ID rejection, SSRF + preflight diary redaction + OAuth PKCE callback rules, `ProviderModelCatalog` OpenRouter isolation + `CairnIcons.forEmojiOrKey` + `MediaValidationPolicy` |
| `native/app/src/androidTest/java/com/selfcarehero/nativeapp/CairnPinAndHomeInstrumentationTest.kt` | Instrumentation (Compose + A11y) | 2 | PIN unlock on device surface, dark-mode empty state & search field accessibility contracts |
| `native/app/src/androidTest/java/com/selfcarehero/nativeapp/AndroidKeystoreAndRoomInstrumentationTest.kt` | Instrumentation (Hardware Keystore + Room) | 3 | Android Keystore cipher encrypt/decrypt/tamper rejection, Room 2→5 migration, hard-alarm notification channel DND bypass + recreation |
| `native/app/src/test/java/com/selfcarehero/nativeapp/ProviderModelCatalogAndSafetyTest.kt` | JVM Unit | 5 | Strict OpenRouter non-leakage across all `DirectAiProviderKind` and `BYOK_PRESETS`, Gemini free-tier preservation, stale model sanitization, `MediaValidationPolicy` icon edge cases |
| `native/app/src/test/java/com/selfcarehero/nativeapp/**` (remaining 95 files) | JVM / Robolectric | 1008 | Domain engines, alarms, backups, security hardening, AI transport, UI/navigation QA suites |
| `src/engines/__tests__/*.test.ts` (10 files) | Node `tsx --test` | 50 | Web companion core engines |

Total discovered: **1013 JVM `@Test` + 22 Android `@Test` + 50 TS cases**.
