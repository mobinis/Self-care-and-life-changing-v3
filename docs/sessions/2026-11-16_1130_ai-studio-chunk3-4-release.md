# Session 2026-11-16 11:30 ai-studio-chunk3-4-release
Tool/account tag: ai-studio (AI Studio Build, Chunk 3 completion + Chunk 4 hardening & signed release build)
Chunk: 3 & 4  Last commit: (AI Studio mode — pending user sync to main)
## Done
- Wired `InsightsScreen`, `RemindersScreen`, and `SettingsScreen` into `MainActivity.kt` `NavHost`, removed placeholder screen, exposed `MetricMiniPill` in `TimeBlockingScreen.kt`, fixed `"mda:"` / `"rm:"` entity key lookups in `RemindersScreen.kt`, and replaced deprecated `Icons.Default.OpenInNew` with `Icons.AutoMirrored.Filled.OpenInNew` in `GrowthScreen.kt`.
- Verified `SelfCareHeroWidgetProvider` (`ACTION_WIDGET_UPDATE`, `RemoteViews`, `PendingIntent.FLAG_IMMUTABLE`) and bumped `native/app/build.gradle.kts` to `versionCode = 3`, `versionName = "3.0.0"`.
- Enabled R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) in `native/app/build.gradle.kts` with explicit keep rules in `native/app/proguard-rules.pro` for `kotlinx.serialization`, Room (`AppDatabase`, DAOs, entities), Manifest activities/receivers/widget, and DataStore protobufs.
- Generated external release keystore `/opt/selfcarehero-release.jks` (PKCS12, RSA 2048-bit, alias `selfcarehero_release`) and `/opt/selfcarehero-release.env` outside `/app/applet` so zero secrets enter the repo; wired env-guarded `signingConfigs.release`.
- Added `Chunk3UiAndWidgetContractTest.kt` (3 tests), bringing unit coverage to **39/39 passing across 10 suites**.
- Updated `docs/PARITY.md` (all implemented items ticked; skipped items documented with explicit reasons) and `docs/ARCHITECTURE.md` (decision log, §8 Manifest/SDK/Play caveats, §9 Manual Physical Phone Test Checklist).
- Ran `testDebugUnitTest lintDebug assembleRelease` and verified `native/app/build/outputs/apk/release/app-release.apk` with `zipalign`, `apksigner verify`, and `aapt2 dump badging`.
- Kept `app/`, `android/`, `src/`, and `build_apk_tmp/` completely untouched per `HANDOFF.md` until the user tests and confirms the native release APK on their phone.
## Tested
- Unit tests: pass **39/39** across 10 suites (`AdaptiveReminderAndAlarmMathTest` 5, `CalendarGridAndShutdownSyncTest` 3, `Chunk3UiAndWidgetContractTest` 3, `DateTimeAndHorizonTest` 5, `EncryptedBackupAndGrowthLabTest` 3, `PinSecurityBackupMigrationTest` 4, `RelationshipAndAnalyticsTest` 3, `SkeletonSanityTest` 2, `TimeBlockingEngineTest` 5, `XpStreakAndSm2Test` 6).
- Lint: `lintVitalRelease` passed; `lintDebug` reported **0 errors**, 56 warnings (`native/app/build/reports/lint-results-debug.html`).
- Release APK build (`assembleRelease` with R8 + resource shrinking): `BUILD SUCCESSFUL` (2,141,904 bytes; down from 18,149,394-byte debug build).
- APK checks: `zipalign -c -P 16 -v 4` passed (`Verification succesful`); `apksigner verify --verbose --print-certs` verified v2 & v3 (Signer #1 SHA-256 `0793d3466781a7f2a4938658a665851e88cc1f3c32f7377278fbe30af7a2a071`); `aapt2 dump badging` confirmed `com.aistudio.selfcarehero.kzpvqw.native`, `versionCode='3'`, `versionName='3.0.0'`, `minSdkVersion:'26'`, `targetSdkVersion:'35'`, `SYSTEM_ALERT_WINDOW_COUNT=0`.
- On a real phone: **no** (APK upload held by rule until user says `"give me the APK"`).
## Not done / next steps (in order)
1. User presses **Sync** in AI Studio and confirms it says "in sync".
2. Wait for the user to reply `"give me the APK"`, then upload `native/app/build/outputs/apk/release/app-release.apk` (named `SelfCareHero-Native-v3.0.0-release.apk`) to two tested mirrors and share both links with exact byte size and SHA-256.
3. User runs the `docs/ARCHITECTURE.md` §9 manual checklist on their phone (Android 12–15 install speed, denied permissions recovery, locked-screen 5s hard alarm, Doze/swipe-away, reboot persistence, legacy JSON SAF import).
4. After user confirms the native release APK works on their phone, remove legacy `app/`, `android/`, `src/`, and `build_apk_tmp/` if requested.
## Broken or risky
- Release build uses R8 minification (`app-release.apk`) and has not yet been smoke-tested on a physical phone; keep `proguard-rules.pro` under watch if any runtime reflection edge case appears during phone testing.
- `/opt/android-sdk`, `/opt/selfcarehero-release.jks`, and `/opt/selfcarehero-release.env` reside outside `/app/applet` (to avoid committing secrets/SDK to GitHub) and will be lost on container reset unless backed up externally.
- `USE_EXACT_ALARM` in `AndroidManifest.xml` is auto-granted for sideloading; if publishing to Google Play as a habit app later, remove `USE_EXACT_ALARM` and use `SCHEDULE_EXACT_ALARM` only.
## Decisions made
- Skipped remote Firebase/Drive cloud backup (`DataSafeguardsHub` sync slots), offline connectivity banner, and external HTTP clock ping in favor of `docs/ARCHITECTURE.md` §3 offline-first zero-Firebase architecture (PBKDF2-SHA256 + AES-GCM-256 Base64 sync tokens kept locally).
- Skipped Android instrumented `androidTest` inside the headless build container (no emulator); logic, migrations, and UI state contracts are covered in JVM JUnit + lint + R8 verification plus the manual device checklist.
- Left legacy `app/`, `android/`, `src/`, and `build_apk_tmp/` untouched until user confirms phone test results.
## Questions for the user
- Press **Sync** in AI Studio, then say `"give me the APK"` whenever you want the signed v3.0.0 download links.
## APK (if any)
- Local verified artifact (held, NOT uploaded yet per rule): `native/app/build/outputs/apk/release/app-release.apk` (`SelfCareHero-Native-v3.0.0-release.apk`), `versionName = 3.0.0`, `versionCode = 3`, size **2,141,904 bytes**, SHA-256 `8761a831917af8dc3b8af85b519ba392cb75f29d0f504d23645e77765d678991`, cert SHA-256 `0793d3466781a7f2a4938658a665851e88cc1f3c32f7377278fbe30af7a2a071`, link: none (held until `"give me the APK"`), tested on phone: **no**.
