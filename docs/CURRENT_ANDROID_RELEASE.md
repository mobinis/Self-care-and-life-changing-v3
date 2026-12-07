# Current Android Release & Build Identity — Cairn (v3.5.0)

Status: **Canonical Current Source of Truth** (`CONFIRMED` from source & filesystem on 2026-12-05)

---

## 1. Official Native Build Identity (`native/app/build.gradle.kts`)

| Property | Current Source Value (`native/app/build.gradle.kts`) | Remote `4acb002` Value | Status |
|---|---|---|---|
| `applicationId` | `io.github.mobinis.cairn` (line 39) | `io.github.mobinis.cairn` | `CONFIRMED` |
| `namespace` | `com.selfcarehero.nativeapp` (line 35) | `com.selfcarehero.nativeapp` | `CONFIRMED` (`PROTECTED`) |
| `versionCode` | `36` (line 42) | `35` (`DOCUMENTED-CONFLICT` with `4acb002`) | `CONFIRMED` |
| `versionName` | `"3.5.0"` (line 43) | `"3.5.0"` | `CONFIRMED` |
| `minSdk` | `26` (line 40) | `26` | `CONFIRMED` |
| `compileSdk` | `36` (line 36) | `36` | `CONFIRMED` |
| `targetSdk` | `36` (line 41) | `36` | `CONFIRMED` |
| `release.isMinifyEnabled` | `true` (line 90, `isShrinkResources = true`) | `false` | `CONFIRMED` |
| `BUILD_TYPE_LABEL` | `"Native build"` (line 47) | `"Native build"` | `CONFIRMED` |
| `APP_DISPLAY_NAME` | `"Cairn"` (line 46, `strings.xml` `<string name="app_name">Cairn</string>`) | `"Cairn"` | `CONFIRMED` |

---

## 2. Signing Configuration & Permanent Keystore (`OPEN-001` Option B — Policy `CONFIRMED`; Files `ABSENT` Locally)

- **Debug Signing:** `native/debug-only.keystore` (`storePassword = "android"`, `keyAlias = "androiddebugkey"`, `keyPassword = "android"`, V1/V2/V3 enabled) is committed in the repository (`native/app/build.gradle.kts:57-66`).
- **Release Signing:** `native/app/build.gradle.kts:52-80` activates `signingConfigs.release` when `RELEASE_KEYSTORE_PATH` (or Gradle `RELEASE_STORE_FILE`) points to an existing keystore file.
- **Permanent Release Keystore Policy (`OPEN-001` Option B):**
  - **Recorded Offline Keystore Fingerprint (`DEC-006`):** `PKCS12`, RSA-2048, `keyAlias = cairn_release`, cert SHA-256 `D9:15:9D:33:C6:C0:A6:3B:00:22:5B:5B:1C:78:40:CE:C4:41:C6:08:FA:DA:EA:B1:37:23:2F:9C:98:4C:E9:72` (never committed to Git).
  - **Current Container Disk State (`2026-12-05`):** `.local-signing/` and `native/.local-signing/` are **NOT present** in `/app/applet`. Per `AI_CORE_OPERATING_RULES.md` Rules 5 & 9, no script or AI session may silently regenerate a replacement keystore.
  - **No Auto-Regeneration:** `scripts/build_native_signed_apk.sh` enforces `.local-signing/cairn-release.keystore` / `RELEASE_KEYSTORE_PATH` and exits with an error rather than generating an ephemeral `/tmp` keystore. OpenJDK 17 (`/opt/jdk-17`) + Android SDK 35/36 (`/opt/android-sdk`) were provisioned (`native/local.properties` kept absent) to compile, test, and package `Cairn-v3.5.0-debug.apk` + R8 release compilation (`app-release-unsigned.apk`), while Release APK signing remains **`BLOCKED`**.

---

## 3. Binary & Deliverable Reality Check (`2026-12-05`)

| Deliverable | Measured Value / Source | Actual Local Disk State (`/app/applet`) | Status |
|---|---|---|---|
| `Cairn-v3.5.0-debug.apk` (`native/app/build/outputs/apk/debug/app-debug.apk` & `public/downloads/Cairn-v3.5.0-debug.apk`) | Built `2026-12-05` via `:app:assembleDebug` (`native/debug-only.keystore`, `CN=SelfCareHero Debug, O=SelfCareHero, C=US`) | **`23,356,465` bytes** (`22.27 MB`), SHA-256 `2079a1a7adc8a982077ce6d9db0b9f5dab943910f7bbf81f1cdfb499c1ed3946`; `aapt2` / `zipalign` / `apksigner` (v2+v3, cert SHA-256 `1d7d2ecb97ab4b799cac1259369c9e98368cb41d273d252423350983bd99fe48`) / zero-WebView verified; `mirrors.json` sets `"localDebugApkAvailable": true` | **`CONFIRMED`** (`compiled and tested here`) |
| Gofile Debug APK Mirror (`https://gofile.io/d/lTIjvjqJ`) | Uploaded verified `Cairn-v3.5.0-debug.apk` on `2026-12-05` | Temporary guest upload (`HTTP 200` verified); listed in `public/downloads/mirrors.json` (historical dead link `hOSD9Z7w` remains removed) | **`CONFIRMED`** |
| `Cairn-v3.5.0-release.apk` (Release R8 Build) | `:app:assembleRelease` (`compileReleaseKotlin`, `lintVitalRelease`, `minifyReleaseWithR8`, `shrinkReleaseRes`, `packageRelease`) | R8 compilation & shrinking succeeded (`native/app/build/outputs/apk/release/app-release-unsigned.apk`, `3,641,483` B); **NOT signed or distributed** (`"localApkAvailable": false`) because `.local-signing/cairn-release.keystore` is absent | **`BLOCKED`** (signing) / **`CONFIRMED`** (R8 compile) |
| `BloomQuest-v3.5.0-Source-and-AndroidCI.zip` & `Cairn-v3.5.0-Complete-Release.zip` | Source, `native/`, `samples/`, `docs/`, `tests/`, `.github/`, `dist/` | Re-packaged via `scripts/package_deliverables.py`; SHA-256 `5f52dc48325444248fb21c21e73f744ed3ce3fef866125820722164bdaf867e7` | `CONFIRMED` |
| `BloomQuest-v3.5.0-Web-and-Docs.zip` & `Cairn-v3.5.0-Offline-Web.zip` | Production offline-first Web/PWA (`dist/`) + documentation | Re-packaged via `scripts/package_deliverables.py`; SHA-256 `f765274d3bf995c926fa933089953426c0529cb1a3605086cf80c4d863a9a978` | `CONFIRMED` |
| Physical Device & R8 Runtime Verification | `SESSION_HANDOFF.md` phone checklists | Never run on physical phone (`needs phone test`); R8 release runtime unverified | **`BLOCKED` (`needs phone test`)** |

---

## 4. Build & Packaging Scripts

- **Official Native Build Workflow (CI):** `.github/workflows/native.yml` (runs `testDebugUnitTest`, `lintDebug`, `assembleDebug` with JDK 17 + Android SDK 36; does not build signed release APK).
- **Local Release/Debug Script:** `scripts/build_native_signed_apk.sh` (can build Debug APK; release signing remains **`BLOCKED`** without `.local-signing/cairn-release.keystore`).
- **Disabled Legacy Script:** `scripts/build_real_apk.sh` & `tmp/build_real_apk.sh` exit `1` (`CONFIRMED`).
- **Archive Script (`scripts/package_deliverables.py`):** Packages `dist/`, `src/`, `public/`, `app/`, `native/`, `samples/`, `docs/`, `tests/`, `scripts/`, `gradle/`, `.github/` (never writing to `app/src/main/assets/web`). Note: running it overwrites `public/downloads/README.txt`, so keep `Cairn-v3.5.0-debug.apk` metadata aligned if re-run.
