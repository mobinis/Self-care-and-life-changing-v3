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

## 2. Signing Configuration & Permanent Keystore (`OPEN-001` Option B — `CONFIRMED`)

- **Debug Signing:** `native/debug-only.keystore` (`storePassword = "android"`, `keyAlias = "androiddebugkey"`, `keyPassword = "android"`, V1/V2/V3 enabled) is committed in the repository (`native/app/build.gradle.kts:57-66`).
- **Release Signing:** `native/app/build.gradle.kts:52-80` activates `signingConfigs.release` when `RELEASE_KEYSTORE_PATH` (or Gradle `RELEASE_STORE_FILE`) points to an existing keystore file.
- **Permanent Release Keystore Generated (`OPEN-001` Option B):**
  - **Location (outside `/tmp/` and gitignored via `.local-signing/` + `*.keystore`):** `/app/applet/.local-signing/cairn-release.keystore` (`PKCS12`, RSA-2048, `keyAlias = cairn_release`, valid `2026-11-30` to `2054-04-17`, `2,734` B, file SHA-256 `baca88eaeefbc2e9bf8f4b11ff31b8025214c3b548b7c5583e1599171807f9c8`).
  - **Certificate SHA-256 Fingerprint:** `D9:15:9D:33:C6:C0:A6:3B:00:22:5B:5B:1C:78:40:CE:C4:41:C6:08:FA:DA:EA:B1:37:23:2F:9C:98:4C:E9:72` (`d9159d33c6c0a63b00225b5b1c7840cec441c608fadaeab137232f9c984ce972`).
  - **Credentials Hygiene:** Passwords exist **only** in `/app/applet/.local-signing/.env.release-signing` (`chmod 600`, gitignored by `.local-signing/` and `.env*`). Neither keystore nor passwords are placed in Git.
  - **Upgrade Compatibility Note (Accepted):** Because Build #36 (`5f21c4f5...` as `REPORTED` historically) used an unpreserved `/tmp` keystore, existing Build #36 release installations may require one-time uninstall/reinstall before upgrading to future release APKs signed with this permanent keystore.
  - **No Auto-Regeneration:** `scripts/build_native_signed_apk.sh` has been updated to use `.local-signing/cairn-release.keystore` / `RELEASE_KEYSTORE_PATH` and **refuses** to auto-generate a replacement keystore. Building/signing APKs remains **`BLOCKED`** here due to missing JDK 17 & Android SDK 36.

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
