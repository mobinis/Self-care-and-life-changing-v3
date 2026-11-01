# BloomQuest Changelog

All notable changes, bug fixes, and feature additions to BloomQuest are documented here.

---

## [Version 1.6.0-native] - 2026-11-01

### 🚀 Major Milestone: Full Native Android APK Compiled & Installed
- **Installed Native Build Environment**:
  - Configured OpenJDK 17 (`openjdk-17-jdk-headless`).
  - Installed Android Command Line Tools (`cmdline-tools/latest`) and Android Platform 35 (`platforms;android-35`, `build-tools;35.0.0`).
- **Resolved Kotlin & Android Build Issues**:
  - Added `androidx.webkit:webkit:1.12.1` dependency in `app/build.gradle.kts`.
  - Configured Java target compatibility to Java 17 (`sourceCompatibility = JavaVersion.VERSION_17`, `jvmTarget = "17"`).
  - Resolved duplicate `SageGreenPrimary` declarations in `ui/theme/Color.kt`.
  - Added dynamic resource lookup for `default_web_client_id` in `FirestoreSyncRepository.kt`.
  - Restored `ForestSage900` reference in `Color.kt`.
- **Successful APK Output**:
  - Successfully ran `./gradlew assembleDebug`.
  - Generated full 31.2 MB installable package (`BloomQuest.apk`).
  - Uploaded to direct CDN mirrors with instant 1-tap installation on Samsung / Android devices.

---

## [Version 1.5.0] - Earlier Checkpoint
- **Interactive Habit Dashboard**:
  - Daily habit check-ins with sound effects and confetti celebrations.
  - Urge Surfing module with interactive breathing timer and distress reduction graph.
  - Video and Audio meditation libraries with offline support.
  - Focus mode and Life Sprint progression tracking.
  - PWA offline service worker and local IndexedDB storage.
