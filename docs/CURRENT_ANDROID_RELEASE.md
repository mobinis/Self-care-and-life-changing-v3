# Current Android Release & Build Identity — Cairn (v3.5.0)

Status: **Canonical Current Source of Truth** (`CONFIRMED` from source & filesystem on 2026-12-10)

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
  - **Current Container Disk State (`2026-12-10`):** `.local-signing/` and `native/.local-signing/` are **NOT present** in `/app/applet`, and OpenJDK/Android SDK are absent in this container (must NOT be installed without explicit permission). Per `AI_CORE_OPERATING_RULES.md` Rules 5 & 9, no script or AI session may silently regenerate a replacement keystore.
  - **No Auto-Regeneration:** `scripts/build_native_signed_apk.sh` enforces `.local-signing/cairn-release.keystore` / `RELEASE_KEYSTORE_PATH` and exits with an error rather than generating an ephemeral `/tmp` keystore.

---

## 3. Binary & Deliverable Reality Check (`2026-12-10`)

| Deliverable | Expected Source / Target | Actual Local Disk State (`/app/applet`) | Status |
|---|---|---|---|
| `Cairn-v3.5.0-debug.apk` | `:app:assembleDebug` (`native/debug-only.keystore`) | **NOT PRESENT** (`public/downloads/Cairn-v3.5.0-debug.apk` and `native/app/build/` absent; OpenJDK/Android SDK absent in container); `mirrors.json` sets `"localDebugApkAvailable": false`, `"mirrors": []` | **`BLOCKED` / `NOT_RUN`** |
| `Cairn-v3.5.0-release.apk` (Signed Release APK) | `:app:assembleRelease` + `.local-signing/cairn-release.keystore` | **NOT PRESENT** (`"localApkAvailable": false`; missing both Android toolchain here and `.local-signing/cairn-release.keystore` per `DEC-006`) | **`BLOCKED`** |
| `BloomQuest-v3.5.0-Source-and-AndroidCI.zip` & `Cairn-v3.5.0-Complete-Release.zip` | Complete source & native CI bundle in `public/downloads/` | **`16,537,395` bytes**, SHA-256 `8150ed4fa7a14de4a2508a25b4fb35355132cd75779c376567efd0913aee37d2` (`.zip.sha256` & `mirrors.json` reconciled) | **`CONFIRMED`** |
| `BloomQuest-v3.5.0-Web-and-Docs.zip` & `Cairn-v3.5.0-Offline-Web.zip` | Production offline-first Web/PWA bundle + docs in `public/downloads/` | **`3,832,562` bytes**, SHA-256 `8685a047a6b7760a751eeb5b110e9576f4c016ecfe51e54f39e80df2ab31c15d` | **`CONFIRMED`** |
| Physical Device & R8 Runtime Verification | `SESSION_HANDOFF.md` phone checklists | Never run on physical phone (`needs phone test`); R8 release runtime unverified | **`BLOCKED` (`needs phone test`)** |

---

## 4. Build & Packaging Scripts

- **Official Native Build Workflow (CI):** `.github/workflows/native.yml` (runs `testDebugUnitTest`, `lintDebug`, `assembleDebug` with JDK 17 + Android SDK 36; does not build signed release APK).
- **Local Release/Debug Script:** `scripts/build_native_signed_apk.sh` (builds Debug APK when JDK 17 + Android SDK 36 are installed; release signing remains **`BLOCKED`** without `.local-signing/cairn-release.keystore`).
- **Disabled Legacy Script:** `scripts/build_real_apk.sh` & `tmp/build_real_apk.sh` exit `1` (`CONFIRMED`).
- **Archive Script (`scripts/package_deliverables.py`):** Packages `dist/`, `src/`, `public/`, `app/`, `native/`, `samples/`, `docs/`, `tests/`, `scripts/`, `gradle/`, `.github/` (never writing to `app/src/main/assets/web`).
