# Current Android Release & Build Identity — Cairn (v3.5.0)

Status: **Canonical Current Source of Truth** (`CONFIRMED` from source & filesystem on 2026-11-29)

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

## 2. Signing Configuration & Keystore Risk (`CONFIRMED` / `NEEDS DECISION`)

- **Debug Signing:** `native/debug-only.keystore` (`storePassword = "android"`, `keyAlias = "androiddebugkey"`, `keyPassword = "android"`, V1/V2/V3 enabled) is committed in the repository (`native/app/build.gradle.kts:57-66`).
- **Release Signing:** `native/app/build.gradle.kts:52-80` activates `signingConfigs.release` only when `RELEASE_KEYSTORE_PATH` (or Gradle `RELEASE_STORE_FILE`) points to an existing keystore file.
- **Ephemeral Keystore Risk (`DOCUMENTED-CONFLICT` / `NEEDS DECISION`):**
  - `scripts/build_native_signed_apk.sh:38` hardcodes `KEYSTORE_PATH="/tmp/cairn-release.keystore"`.
  - `/tmp/cairn-release.keystore` **does not exist** in this environment (`CONFIRMED`).
  - Any future release APK built with a newly generated `/tmp/cairn-release.keystore` will have a **different signing certificate** than Build #36 (`5f21c4f5e93efdc3ce5e58bb75eae72b8710aa13e5b2a556fe4dc775ad4767df` as `REPORTED` in `mirrors.json`), breaking Android upgrade installs (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`).
  - A persistent external release keystore policy is **`NEEDS DECISION`**.

---

## 3. Binary & Deliverable Reality Check

| Deliverable | Documented Claim (`mirrors.json`, `SESSION_HANDOFF.md`) | Actual Local Disk State (`/app/applet`) | Status |
|---|---|---|---|
| `Cairn-v3.5.0-release.apk` | Historically claimed `3,298,493` B, SHA-256 `a3dcd4de...`, in `README.txt` & Build #36 docs | **0 `.apk` files exist anywhere locally**; `.sha256` sidecar only; `mirrors.json` updated (`localApkAvailable: false`) | `DOCUMENTED-CONFLICT` / `REPORTED` |
| `Cairn-v3.5.0-debug.apk` | Historically claimed `22,124,640` B, SHA-256 `ae2d4489...` | **0 `.apk` files exist locally**; `.sha256` sidecar only; `mirrors.json` updated (`localDebugApkAvailable: false`) | `DOCUMENTED-CONFLICT` / `REPORTED` |
| Gofile Mirror (`https://gofile.io/d/hOSD9Z7w`) | `docs/FUTURE_AI_PLAYBOOK.md:83` notes download-back hit HTTP `429` / `error-notPremium` | **Removed from `public/downloads/mirrors.json`** (`"mirrors": []`) so unverified mirrors are not advertised | `CONFIRMED` (reconciled) |
| `BloomQuest-v3.5.0-Source-and-AndroidCI.zip` & `Cairn-v3.5.0-Complete-Release.zip` | Active ZIPs (`5,310,940` B, SHA-256 `2a39cc7e...`) | Present on disk (`CONFIRMED`); preserved until replacement archives are built | `CONFIRMED` |
| `BloomQuest-v3.5.0-Web-and-Docs.zip` & `Cairn-v3.5.0-Offline-Web.zip` | Active ZIPs (`1,175,755` B, SHA-256 `98c2ab6c...`) | Present on disk (`CONFIRMED`); preserved until replacement archives are built | `CONFIRMED` |
| Physical Device & R8 Runtime Verification | `SESSION_HANDOFF.md` lists phone checks as remaining | **Never run on device for Build #36**; R8 runtime unverified (`needs phone test`) | `BLOCKED` |

---

## 4. Build & Packaging Scripts

- **Official Native Build Workflow (CI):** `.github/workflows/native.yml` (runs `testDebugUnitTest`, `lintDebug`, `assembleDebug` with JDK 17 + Android SDK 36; does not build release APK).
- **Local Release/Debug Script:** `scripts/build_native_signed_apk.sh` (`BLOCKED` locally without JDK 17 + Android SDK 36; creates ephemeral `/tmp/cairn-release.keystore` unless `RELEASE_KEYSTORE_PATH` is changed).
- **Disabled Legacy Script:** `scripts/build_real_apk.sh` & `tmp/build_real_apk.sh` exit `1` (`CONFIRMED`).
- **Archive Script (`scripts/package_deliverables.py`):** Updated under `OPEN-002` so it no longer writes `dist/` into frozen `app/src/main/assets/web` (note `README.txt` template at line 190 still prints `versionCode 35`, and `public/downloads/README.txt` retains historical Build #36 text). Do **not** publish deliverables until native builds and replacement bundles are verified.
