# Cairn Whole-App Audit & Safe Fixes Session Log (2026-12-16)

## 1. Baseline & Environment
- **Workspace:** `/app/applet` (synced to upstream `https://github.com/mobinis/Self-care-and-life-changing-v3` `main` commit `20812d9`; `.git` not present in container).
- **Platforms:**
  - `native/` — Official Native Android (`io.github.mobinis.cairn`, `v3.6.0`, `versionCode = 37`, Room v5, Kotlin 2.0.21, Compose BOM `2024.12.01`, 40 test files).
  - `src/` — Separate Web PWA (`cairn-native-android@3.6.0`, React 19, Vite 8, Tailwind 4, 14 unit tests).
  - `app/` & `android/` — Removed upstream (`c4042e5`). C#/.NET — `NOT APPLICABLE`.
- **Toolchain:** `node`, `npm`, `npx tsx`, `python3`, `playwright-cli` + Chromium **AVAILABLE**. `java`, `javac`, `ANDROID_HOME`, `ANDROID_SDK_ROOT`, `adb` **ABSENT** (`BLOCKED`).
- **Catalog & Root Docs Integrity (`DOCUMENTED-CONFLICT`):**
  - `docs/quality/catalog/` (formerly 10 JSONL files / 1,450 records) and root `AI_*.md` files were removed upstream in commit `c4042e5`. Reported honestly as `NOT PRESENT` (not regenerated or faked).
  - `native/app/src/main/AndroidManifest.xml:16-17` declares `INTERNET` and `ACCESS_NETWORK_STATE`, contradicting older 2026-12-13 overhaul notes.

## 2. Protected Files Verification (13/13 Byte-for-Byte Match)
All 13 protected files remained untouched before and after edits:
- `native/app/src/main/AndroidManifest.xml`: `781003ed23c1fff16726aa4f449533f4d6bd738db3d49f1f650e5e1b0df63487`
- `native/app/build.gradle.kts`: `ba4325d3711bdeda979162b898ae290c2e213057f2f6bb1335b82437978f0b55`
- `native/app/src/main/java/com/selfcarehero/nativeapp/data/AppDatabase.kt`: `2ae18716e61acd412a8fbf828a2ba8d43193eafb8365347e29f2e38882ee92ce`
- `native/app/src/main/java/com/selfcarehero/nativeapp/data/Entities.kt`: `2280cc76654dac808478c9a5f1cd0e004b71968014f23c3254206af7d5760bd7`
- `native/app/src/main/java/com/selfcarehero/nativeapp/data/SanctuaryDao.kt`: `10d7498523b62d02f8b60c87bd34feeeda7973f873116ee08178d56b45493e41`
- `native/app/src/main/java/com/selfcarehero/nativeapp/data/SanctuaryRepository.kt`: `2fd6b4e5be1ce0ec9de3a008c0c274f24e0ddd7aa7d82c7a467e4b4c40dc70a3`
- `native/app/src/main/java/com/selfcarehero/nativeapp/data/SettingsDataStore.kt`: `46904e1578c0deeb331a68c295b07a234b37571c59cbad3e702cb28f608da52e`
- `native/app/src/main/java/com/selfcarehero/nativeapp/data/AndroidKeystoreJournalCipher.kt`: `3114696420855537d1d98db473139cef85d5a222ed094bbfc6b699bbb5923f85`
- `native/app/src/main/java/com/selfcarehero/nativeapp/data/AlarmInstanceMapper.kt`: `25387eb9a38ba73daa8bb661a0983e32e0bc0e3e4ee26a4bcf983bbc21cc79b0`
- `native/app/src/main/java/com/selfcarehero/nativeapp/domain/DirectBootAlarmCodec.kt`: `42cdc87ba58b24c88de8f6bbb2ee139250db21d68704c8d53d813761e8923f9e`
- `native/app/src/main/java/com/selfcarehero/nativeapp/domain/PinSecurityAndBackupEngine.kt`: `f14730b676e1d23c6c914438f318800eab24917ca02859ed217fbb26e8a029fd`
- `native/app/src/main/java/com/selfcarehero/nativeapp/domain/EncryptedBackupAndCopilotEngine.kt`: `c9b2726954160660fd5f5215c2b46fb3125a6609cfa5feb05c97bceed3bc96be`
- `metadata.json`: `a800f6dc1eaad94b62ba15910c96feba7fca3ac91511aefc7a63ee4909405558`

## 3. Safe Changes Applied (Non-Protected Files Only)
1. **Deleted duplicate `native/app/src/main/java/com/selfcarehero/nativeapp/domain/CopilotRoutingAndBreathEngine.kt` (P0 Compile Fix):** Removed 6 duplicate top-level Kotlin declarations that conflicted with canonical declarations in `EncryptedBackupAndCopilotEngine.kt` and `PinSecurityAndBackupEngine.kt`.
2. **Encrypted Companion Stores (`SanctuaryViewModel.kt`, `SanctuaryViewModelCloudAi.kt`) (P1 Privacy Fix):** Routed `journal_hub_json`, `video_progress_json`, and `cloud_ai_hub_json` through Room v5's AES-256-GCM `repository.loadEncryptedCompanionStore()`, `repository.saveEncryptedCompanionStore()`, and `repository.deleteCompanionStore()`, with one-time legacy `SharedPreferences` migration/purge, mutex-serialized IO writes, and atomic factory-reset cleanup.
3. **Cloud AI Hub SSRF & Redirect Hardening (`CloudAiHubEngine.kt`, `CloudAiHubEngineTest.kt`) (P1 Security Fix):** Blocked IPv6 mapped/uncompressed loopback, ULA/link-local, obfuscated numeric IPv4 literals, and trailing-dot localhost without DNS lookups on domain names; set `instanceFollowRedirects = false` and rejected `3xx` responses; removed stale `(DEF-NAT-001)` tracking text from user-facing error copy.
4. **Home-Screen Widget Habit Accuracy (`SelfCareHeroWidgetProvider.kt`) (P1 Data Fix):** Fixed habit completion count to sum daily event counts (`sumOf { it.c } >= h.g.coerceAtLeast(1)`) matching `TodayScreen.kt`.
5. **Urge Wave Battery & Reduced-Motion Fix (`UrgeSurfingScreen.kt`) (P1 Perf Fix):** Gated the 32ms wave animation loop on `running && !style.reducedMotion`.
6. **Test & Script Hygiene (`package.json`, `WholeAppOverhaulAndRoutingTest.kt`):** Added `"test": "npx tsx --test src/engines/__tests__/*.test.ts"` and added contract assertions covering the deleted duplicate domain file, encrypted companion store wiring, and redirect blocking.

## 4. Verification Summary
- Protected file SHA-256 verification: **PASS** (13/13 unchanged)
- Static Kotlin duplicate-type & design-token scan: **PASS** (`654` types, `0` duplicates, `0` raw colors outside `ui/theme/`, all static contracts pass)
- `npm test`: **PASS** (14/14 Web domain/sanitizer unit tests)
- `npm audit --omit=dev --audit-level=moderate`: **PASS** (`0` vulnerabilities)
- Playwright live browser check (`http://localhost:3000`): **PASS** (`0` console errors, `0` warnings)
- `compile_applet` + `lint_applet`: Run at end of session
- Native Gradle compile / JUnit / Android Lint / Emulator / Galaxy M31s hardware checks: **BLOCKED / NOT RUN** (no JDK or Android SDK in container)

## 5. Approval-Gated Remaining Work
1. `SanctuaryRepository.kt` (PROTECTED): Prevent `ensureInitialized()` from wiping local user data on transient Keystore/decode errors.
2. `AndroidKeystoreJournalCipher.kt` (PROTECTED): Prevent silent plaintext fallback on Keystore encryption error.
3. Repo binary cleanup (`NEEDS DECISION`): ~106 MB of tracked legacy ZIPs/PDF (`bloomquest-release.zip`, `BloomQuest-Restored-Checkpoint-Android.zip`, `public/downloads/BloomQuest-App-Release.zip`, `public/assets/aistudio/BLOOMPLUGIN_HANDOFF_GEMINI_COMPATIBLE_e2fb5a13.pdf`).
4. Native CI verification: Push/run `.github/workflows/native.yml` (`./gradlew testDebugUnitTest assembleDebug`) and test on Galaxy M31s hardware.
