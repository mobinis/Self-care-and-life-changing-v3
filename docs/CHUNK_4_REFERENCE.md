# CHUNK_4_REFERENCE.md — Cairn Requirements, Architecture, Changes & Maintainer Guide

> **DOCUMENTED-CONFLICT & UNVERIFIED NOTICE (2026-11-29):**  
> Preserved Chunk 4 reference. Note that OpenJDK 17 and Android SDK 36 are **absent** in this container (`BLOCKED` for Gradle/APK steps), `0` `.apk` files exist locally, and `npm run verify:all` omits `tests/audit/expensive-device-reality-audit.test.ts` (which currently fails `22/23` on frozen `app/src/main/assets/web` ZIP bloat). Canonical truth: [`docs/CURRENT_TESTING.md`](CURRENT_TESTING.md) & [`docs/CURRENT_ANDROID_RELEASE.md`](CURRENT_ANDROID_RELEASE.md).

Last Updated: 2026-11-27  
App Name: **Cairn** (*Small stones, steady days.*)  
Package ID: `io.github.mobinis.cairn` • Version: `3.5.0` (`versionCode = 36`)

---

## 1. What Was Demanded vs. What Existed Before

### Problems Found Earlier
1. **Wrong Legacy APK Wrapper**: Older builds packaged the Capacitor WebView bundle from `app/` / `android/` (`BloomQuest-v2.5.0.apk`), lacking the native Kotlin/Compose alarm engine, Direct Boot storage, and on-device `AD1–AD20` / `GD1–GD20` verification suite.
2. **Stale Theme & Half-Finished Cohesion (`src/` + `native/`)**: While Ink & Ember tokens existed in design docs (`docs/COHESION_PROGRESS.md`, `docs/DESIGN_TOKENS.md`), legacy `"BloomQuest"` / `"Sanctuary"` strings lingered in 6 web files, stale icon drawables (`ic_stat_sanctuary.xml`, `ic_launcher_background.xml`) conflicted with `NativeIdentityContractTest`, 14 Compose screens still used heavy `FontWeight.Black`, and `native/app/build.gradle.kts` had `isMinifyEnabled = false` on release builds.
3. **Toolchain Missing in Container**: Fresh container restarts do not pre-install OpenJDK 17 or Android SDK 36 unless provisioned into `/opt/android-sdk`.

---

## 2. What Changed & Why (Both Web Preview & Native Kotlin App)

### A. Web Preview & Safety Lock (`src/` — Zero Alarm-Locked Edits)
- Updated visible branding to **Cairn** / **Workspace** across 6 unlocked files (`HeaderBar.tsx`, `App.tsx`, `SettingsScreen.tsx`, `ApkExportModal.tsx`, `VisualAnalyticsView.tsx`, `DataSafeguardsHub.tsx`) while leaving all `7/7` alarm-protected files in `scripts/verify-alarm-lock.mjs` completely unchanged.
- Verified Ink & Ember tokens, flat `1px solid var(--line)` cards, zero gradients/blur overlays, and full science-backed workflows in `npm run verify:all` (`315/315` tests, `0` TypeScript errors, PWA build clean).

### B. Native Kotlin + Jetpack Compose App (`native/`)
- **Typography & Asset Cleanup**: Replaced all remaining `FontWeight.Black` usages across 14 Compose UI files with `FontWeight.Bold` to enforce the 2-weight (`SemiBold`/`Bold`) Ink & Ember scale; deleted conflicting `ic_stat_sanctuary.xml` and `ic_launcher_background.xml` so monochrome/adaptive/notification icons (`ic_stat_cairn.xml`) remain pure solid vector shapes.
- **Release Hardening & Upgrade Continuity**: Bumped `versionCode = 36` (`versionName = "3.5.0"`), enabled R8 (`isMinifyEnabled = true`, `isShrinkResources = true`, `proguard-android-optimize.txt`), and added `-keepclassmembers class com.selfcarehero.nativeapp.domain.**$Companion { kotlinx.serialization.KSerializer serializer(...); }` to `proguard-rules.pro`.
- **Test Contract Sync**: Updated `SkeletonSanityTest.buildConfigUsesCleanNativePackageSuffix()` to accept `3.*` and `versionCode >= 36`.
- **Toolchain Provisioning**: Installed OpenJDK `17.0.21.1+2` + Android SDK 36 (`cmdline-tools/latest`, `platforms;android-36`, `build-tools;36.0.0`, `platform-tools`) without writing `native/local.properties`.

### C. Research & Science Grounding (`docs/research/RESEARCH_REGISTER.md`)
All major behavioral loops in both `src/` and `native/` trace to peer-reviewed protocols:
- **Habit Automaticity & Single-Miss Resilience** (`Lally et al. 2010`): `HabitAutomaticityAndCbtEngine.kt` / `TodayScreen.kt`.
- **Implementation Intentions & WOOP** (`Gollwitzer & Sheeran 2006`; `Oettingen 2014`): `FocusSessionEngine.kt`, `FutureHorizonPlan` If-Then statements.
- **Affect Labeling & CBT Thought Records** (`Lieberman et al. 2007`; `Beck 1976`; `Burns 1980`): 8-chip affect tagging + live distortion spotting in `ReflectScreen.kt`.
- **Cyclic Sighing & Slow Breathing** (`Balban et al. 2023`; `Jerath et al. 2006`): `BreathProtocolEngine.kt` + Urge Surfing cue.
- **Metacognitive Calibration & Spaced Retrieval** (`Dunlosky et al. 2013`; `Rohrer & Taylor 2007`): `FeynmanEngine.kt` 18-mode studio + `Sm2SpacedRepetitionEngine.kt`.
- **Circadian Sleep Windowing & Restorative Breaks** (`Kleitman 1963`; `Ariga & Lleras 2011`): `CircadianSleepEngine.kt` + 90m ultradian focus blocks.
- **Weekly Strength Stimulus Zones & RPE/RIR** (`Schoenfeld 2017`; `WHO`; `Helms/Zourdos`): `WorkoutScienceEngine.kt` + `WorkoutPlayerDialog`.

---

## 3. Build, Verify & Package Instructions for Future Sessions

```bash
# 1. Always verify web alarm lock + TypeScript + Vitest + PWA dist/
npm run verify:all

# 2. Set JDK 17 + Android SDK 36 via env vars (do NOT commit native/local.properties)
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export ANDROID_HOME=/opt/android-sdk
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/build-tools/36.0.0:$ANDROID_HOME/platform-tools:$JAVA_HOME/bin:$PATH"

# 3. Run unit tests & lint separately (--no-daemon keeps container RAM safe)
./native/gradlew -p native testDebugUnitTest --no-daemon --console=plain
./native/gradlew -p native lintDebug --no-daemon --console=plain

# 4. Build V2+V3 PKCS12-signed release + debug APKs & verify (never run scripts/package_deliverables.py!)
bash scripts/build_native_signed_apk.sh
zipalign -c -P 16 -v 4 public/downloads/Cairn-v3.5.0-release.apk
./native/gradlew -p native --stop
```

**Important Script Warning**: Do **not** run `scripts/package_deliverables.py` directly because line 142 writes web assets into `app/src/main/assets/web`. Always stage APKs directly via `scripts/build_native_signed_apk.sh`.
