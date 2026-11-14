# Session 2026-11-14 02:27 ai-studio-chunk1-built
Tool/account tag: ai-studio (AI Studio Build, local compile pass)
Chunk: 1  Last commit: (AI Studio mode — pending user sync to main)
## Done
- Installed OpenJDK 17 (`17.0.21.0.3`), Android SDK 35 (`platforms;android-35`, `build-tools;35.0.0`, `platform-tools`) to `/opt/android-sdk`, and added gitignored `native/local.properties`.
- Ran `native/` unit tests (`./gradlew testDebugUnitTest`) and compiled debug APK (`./gradlew assembleDebug`), signed with `native/debug-only.keystore`.
- Verified APK with `apksigner verify` (v2 valid, cert SHA-256 `e970fa...22b`), `aapt2 dump badging` (`minSdk=26`, `targetSdk=35`, only AndroidX `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`), and `zipalign -c -P 16 -v 4` (exit 0).
- Copied `SelfCareHero-Native-Chunk1-debug.apk` + `.sha256` to `public/downloads/`, uploaded to `kappa.lol` and `temp.sh` (plus Gofile/Buzzheavier), and verified full 9,455,142-byte download + SHA-256 match.
- Updated `AI_WORKFLOW.md`, `HANDOFF.md`, and `docs/ARCHITECTURE.md` so local AI Studio compilation is the main build path and `.github/workflows/native.yml` is backup only.
## Tested
- Native unit tests: passed 2/2 (`SkeletonSanityTest`, `testDebugUnitTest`).
- Legacy web unit tests: `npm test` passed 201/201 across 29 suites (`src/`, `app/`, `android/` untouched).
- On a real phone: no (awaiting user install test of Chunk 1 APK before starting Chunk 2).
## Not done / next steps (in order)
1. Wait for user confirmation that `SelfCareHero-Native-Chunk1-debug.apk` installs cleanly on phone + phone model / Android version / which v2.5.0 file hung.
2. Only after confirmation, start Chunk 2 (native core: Room DB, DataStore, Kotlin business rules + tests, AlarmManager, SAF JSON importer).
## Broken or risky
- `/opt/android-sdk` lives outside `/app/applet` and resets if container restarts (documented reinstall path in `AI_WORKFLOW.md`).
- Old v2.5.0 artifacts still in `public/downloads/` should not be used.
## Decisions made
- Set local AI Studio compile (`ANDROID_HOME=/opt/android-sdk`, `./native/gradlew`) as primary workflow and `.github/workflows/native.yml` as CI backup.
## Questions for the user
- Does `SelfCareHero-Native-Chunk1-debug.apk` install quickly on your phone, and what is your phone model, Android version, and which exact v2.5.0 file hung before?
## APK (if any)
- Name: `SelfCareHero-Native-Chunk1-debug.apk`, version `3.0.0-chunk1` (`versionCode = 1`, 9,455,142 bytes), SHA-256: `87af2512b5d952052a6c817b9feb1bf53d1d0c8abc85299c1d5bc48a71755cdc`, direct links: `https://kappa.lol/aMWrxP` (GET 9,455,142 B verified) and `https://temp.sh/tkcCQ/SelfCareHero-Native-Chunk1-debug.apk` (POST download 9,455,142 B verified), tested on phone: no.
