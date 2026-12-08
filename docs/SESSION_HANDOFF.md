# Cairn Session Handoff

> **RECONCILED NOTICE (2026-12-05):**  
> Lines 6–49 below preserve the historical Build #36 handoff (`REPORTED`). Current verified state lives in [`AI_CURRENT_STATE.md`](../AI_CURRENT_STATE.md), [`docs/CURRENT_TESTING.md`](CURRENT_TESTING.md), [`docs/CURRENT_ANDROID_RELEASE.md`](CURRENT_ANDROID_RELEASE.md), and Section "Current Post-Batch-8 State (2026-12-05)" below. Signed Debug APK (`Cairn-v3.5.0-debug.apk`, `23,356,465` B) is built, `apksigner` v2+v3 verified, hosted at `/downloads/Cairn-v3.5.0-debug.apk` & `https://gofile.io/d/lTIjvjqJ`; Release APK signing (`Cairn-v3.5.0-release.apk`) remains **`BLOCKED`** pending `.local-signing/cairn-release.keystore` (`DEC-006`).

**Mandatory Pre-Read:** Read `docs/FUTURE_AI_PLAYBOOK.md` and `docs/BRAND_CAIRN.md` before running any build or editing any file.  
Updated: 2026-11-27 UTC  
Repository: `mobinis/Self-care-and-life-changing-v3`  
Primary App Name: **Cairn** (`Small stones, steady days.`)  
Package / Application ID: `io.github.mobinis.cairn` (Gradle namespace `com.selfcarehero.nativeapp`)  
Current Release Identity: `versionCode = 36`, `versionName = "3.5.0"`  
Exact Build Info Line: `Cairn Native · v3.5.0 (36) · 2026-11-28T05:01:44Z · 55845be6c356`

---

## Current Phase
**Chunk 4 & Ink-and-Ember Cohesion Complete (`compiled and tested here`); physical alarm & launcher tests (`needs phone test`).**

---

## Key Architecture & Safety Rules (Do Not Violate)
1. **Pure Native Android Only (`native/`)**: Never package `dist/`, `app/`, `android/`, Capacitor, or `WebView` into any APK. Zero `WebView` anywhere in `native/`.
2. **Legacy Directories Frozen**: Never edit `app/`, `android/`, `.github/workflows/`, or run `scripts/package_deliverables.py` (which writes into `app/src/main/assets/web`). Use `bash scripts/build_native_signed_apk.sh` instead.
3. **Web Alarm Lock (`scripts/verify-alarm-lock.mjs`)**: `7/7` alarm-protected files in `src/` must remain untouched (`npm run verify:alarm-lock`).
4. **Locked Internal Identifiers (`BRAND_CAIRN.md`)**: Never rename `com.selfcarehero.nativeapp`, `Sanctuary*` classes, Room DB `selfcare_hero_sanctuary.db`, DataStore `selfcare_hero_settings`, or Keystore alias `selfcare_hero_journal_aes_v1`.
5. **No `native/local.properties` in Git**: Supply `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64` and `ANDROID_HOME=/opt/android-sdk` via environment variables.

---

## Completed & Verified Work
- **Web App (`src/`) Cohesion**: Completed **Cairn / Ink & Ember** visible branding in `HeaderBar.tsx`, `App.tsx`, `SettingsScreen.tsx`, `ApkExportModal.tsx`, `VisualAnalyticsView.tsx`, and `DataSafeguardsHub.tsx` while keeping all `7/7` alarm-locked files untouched.
- **Native Android App (`native/`)**:
  - Migrated to **Ink & Ember** Light (`#F6F5F2` paper / `#151515` ink / `#E4572E` ember) & Dark (`#0C0C0C` / `#161616` / `#FF7A45`) palettes across `Color.kt`, `ThemePresets.kt`, and 14 Compose UI files (`0` remaining `FontWeight.Black`).
  - Removed stale drawables `ic_stat_sanctuary.xml` & `ic_launcher_background.xml`; all adaptive/monochrome/splash/notification icons (`ic_stat_cairn.xml`) are gradient-free solid flat shapes.
  - Peer-reviewed science engines wired into both domain and UI (`Lally 2010` automaticity & single-miss grace, `Gollwitzer 2006` WOOP/If-Then, `Beck 1976 / Burns 1980` CBT distortion reframe, `Lieberman 2007` affect labeling, `Balban 2023 / Jerath 2006` breathwork, `Dunlosky 2013` calibration & Feynman retrieval, `Schoenfeld 2017 / WHO` workout volume + RPE/RIR, Circadian & Sleep windowing).
  - Updated `SkeletonSanityTest.kt`, enabled R8 (`isMinifyEnabled = true`, `isShrinkResources = true`), added `$Companion` `kotlinx.serialization` keep rules in `proguard-rules.pro`, and bumped `versionCode = 36`.
- **Verified Deliverables**:
  - **Signed Release APK (`Cairn-v3.5.0-release.apk`)**: `3,298,493` bytes (R8 minified, V2+V3 PKCS12 signed, SHA-256 `a3dcd4dede4adfe1a0e8acbf87ff526e27ea18333f60a3b80f5a1a12247b5ca4`, signing cert SHA-256 `5f21c4f5e93efdc3ce5e58bb75eae72b8710aa13e5b2a556fe4dc775ad4767df`).
  - **Debug APK (`Cairn-v3.5.0-debug.apk`)**: `22,124,640` bytes (SHA-256 `ae2d448921fb6c8b925285d67902eb55c3074dd7ee1faf2c1ba6e9a4680a3152`).
  - **Gofile Download Folder**: `https://gofile.io/d/hOSD9Z7w` (hosts `Cairn-v3.5.0-release.apk`, `.sha256`, and `Cairn-v3.5.0-debug.apk`).
  - **Unit Tests & Lint**: `./native/gradlew -p native testDebugUnitTest` **122/122** passed; `lintDebug` **0 errors**; `npm test` **315/315** passed.

---

## Remaining Phone-Only Verification (`needs phone test`)
1. Install `Cairn-v3.5.0-release.apk` (upgrade check over any prior Build 35 install) and inspect launcher icon, Material You monochrome tint, SplashScreen transition, and status bar white-only notification icon (`Check 1–3`).
2. Open **More Utilities → Settings & Themes → Device self-test & checklist → Run everything** and confirm `A1–A13`, `AD1–AD20`, `FEAT_*`, and 8-route Screen Tour pass on physical hardware.
3. Run Guided Live Phone Tests **`GD1–GD20`** & Checklist **`C1–C18`** (locked screen, Doze, DND, Bluetooth, 3-min reboot / Direct Boot, phone call interruption, 2.0x font scale, Play Protect notice).

---

## Current Post-Batch-8 State (`2026-12-05` — Reconciled)
- **Web PWA & Shared Contracts (`COMPLETE`):** Batches 1–8 Time Blocking Parity + Plugin Platform & Visual Drag-and-Drop Builder (`src/plugins/*`, `src/components/plugins/*`, `samples/plugins/daily-calm-checkin.bloomplugin`, `tests/fixtures/plugin-contract-v1.json`, `tests/fixtures/timeblocking-contract-v25.json`) verified live via `npm test` (**`348 / 348`**), `npm run verify:alarm-lock` (**`7 / 7` OK**), `npx tsc --noEmit` (**`0` errors**), `vite build` (**PASS**), and Chromium headless QA.
- **Native Android (`compiled and tested here`, `needs phone test`):** Provisioned JDK 17 + Android SDK 35/36 (`native/local.properties` kept absent); `:app:testDebugUnitTest` **`176 / 176` PASS** across `32` suites, `:app:lintDebug` **`0` errors**, `:app:assembleDebug` built `Cairn-v3.5.0-debug.apk` (`23,356,465` B, SHA-256 `2079a1a7adc8a982077ce6d9db0b9f5dab943910f7bbf81f1cdfb499c1ed3946`, hosted at `/downloads/Cairn-v3.5.0-debug.apk` & Gofile `https://gofile.io/d/lTIjvjqJ`), and `:app:assembleRelease` passed R8 compile/shrink (`app-release-unsigned.apk`). Release APK signing (`Cairn-v3.5.0-release.apk`) remains **`BLOCKED`** without `.local-signing/cairn-release.keystore` (`DEC-006`), and physical phone QA remains **`needs phone test`**.
- **Protected Persistence & Decisions:** Room `AppDatabase` stays **`version = 4`**, portable JSON stays **`STORAGE_VERSION = 25`**, plugin storage stays strictly isolated under `cairn_plugins_v1`, and `OPEN-008` remains **`NEEDS_DECISION`**.
- **Phase 4 Declarative Plugin Platform (Tier 2 Multi-Screen Big Hubs — 2026-12-07):** Added Tier-2 runtime (`PluginTier2DomainEngine.kt`), multi-screen sub-routing (`routeId`, `routeStack`, `routeArgs`), Tier-2 quotas (2 MiB state / 5,000 records), offline search, `[[WikiLink]]` backlink indexing & dangling note creation, bounded 1–30m in-memory countdown, 9-step deterministic rule-based distiller (zero AI), 3 reference plugins (`org.cairn.psycho-cybernetics`, `org.cairn.second-brain`, `org.cairn.journal-hub`), starter templates, and tests #65–#77.

