# AI Blockers and Unknowns — BloomQuest / Cairn

Status: **Verified Blockers & Unknowns Ledger** (Updated 2026-11-29 — Final Clean-Baseline Checkpoint)  
Rule: Never convert `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` into `CONFIRMED` or `PASS`.

---

## 1. Environment & Toolchain Blockers (`BLOCKED`)

1. **JDK 17 & Android SDK 36 Absent Locally (`BLOCKED`):**
   - `JAVA_HOME`, `ANDROID_HOME`, and `ANDROID_SDK_ROOT` are unset; `java`, `javac`, `gradle`, `adb`, `apksigner`, and `keytool` are missing.
   - `native/gradlew` has mode `-rw-r--r--` locally.
   - Blocked checks: `./native/gradlew -p native testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`, and live APK release signing (`OPEN-001` Option B keystore exists locally, but cannot sign an APK here without JDK 17 + Android SDK 36).
2. **Zero Physical Devices, Emulators, or Android Instrumentation Tests (`BLOCKED`):**
   - `native/app/src/androidTest/` does not exist (`BLOCKED`).
   - All physical-phone checks (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `PHONE_TEST_LIST.md` #1–#14), Direct Boot pre-unlock alarms, Doze/DND behavior, OEM battery killing, and R8 release-APK runtime execution are `BLOCKED` (`needs phone test`).
3. **No `.git` Repository in `/app/applet` (`CONFIRMED` Workspace Constraint):**
   - `git status` inside `/app/applet` fails (`fatal: not a git repository`). Diffs and commit provenance must be verified via external upstream clone (`/tmp/repo-verify` at `origin/main` `cdbb6f95`). Direct `git commit` inside `/app/applet` is unavailable; changes must be saved via AI Studio Sync or a separate clean clone.

---

## 2. Resolved Baseline Issues & Preserved Nuances (`CONFIRMED`)

4. **RESOLVED — `OPEN-001` Option B Keystore Generated Outside `/tmp/` (`CONFIRMED`, APK Signing Still `BLOCKED` on Toolchain):**
   - Generated one permanent PKCS12 keystore at `/app/applet/.local-signing/cairn-release.keystore` (`2,734` B, `keyAlias = cairn_release`, cert SHA-256 `D9:15:9D:33:C6:C0:A6:3B:00:22:5B:5B:1C:78:40:CE:C4:41:C6:08:FA:DA:EA:B1:37:23:2F:9C:98:4C:E9:72`), gitignored via `.local-signing/`, with passwords kept solely in `/app/applet/.local-signing/.env.release-signing` (`chmod 600`). `scripts/build_native_signed_apk.sh` refuses auto-regeneration.
5. **RESOLVED — `OPEN-004` `npm` Sole Canonical & `bun.lock` Removed (`CONFIRMED`):**
   - `package-lock.json` (`176,897` B) verified with `npm ci`; unused `bun.lock` (`179,333` B, `0aef9eaa...` local / `46832a4e...` upstream) deleted after confirming zero runtime/CI/build/release references.
6. **RESOLVED — `tests/audit/expensive-device-reality-audit.test.ts` Passes `23/23` (`CONFIRMED`):**
   - Removing `12` stale bloat files (`23,618,067` B) from `app/src/main/assets/web` and updating `scripts/package_deliverables.py` (`OPEN-002`) resolved the prior line `88` failure.
7. **RESOLVED — `mirrors.json` vs Local APKs / Gofile (`CONFIRMED`):**
   - `0` `.apk` binaries exist locally; `public/downloads/mirrors.json` sets `localApkAvailable: false`, `localDebugApkAvailable: false`, `mirrors: []`.
8. **Missing `native/app/schemas/.../1.json` (`CONFIRMED` Schema Gap):**
   - Room exported schemas `2.json`, `3.json`, `4.json` exist; `1.json` is absent. Automated upgrade verification from Room `v1 -> v2 -> v4` is `BLOCKED` (`UNKNOWN` whether `v1` devices exist in the wild).
9. **Preserved Local `app/google-services.json` Nuance (`CONFIRMED` / Frozen with `app/`):**
   - Local-only vs `cdbb6f95` / `1feaf906` / `4acb002`, targeting `project_id = gen-lang-client-0884523962`. Unused by `src/` and `native/`, **but** applied by `app/build.gradle.kts:6` (`alias(libs.plugins.google.services)`) and `app/.../FirestoreSyncRepository.kt`. Preserved while `:app` skeleton stays frozen.

---

## 3. Reported-Only & Unknown Items (`REPORTED` / `UNKNOWN`)

- **`122/122` Native Unit Tests & `0` Lint Errors / `81` Warnings:** `REPORTED` in Build #36 docs; **`BLOCKED`** in this container without JDK 17 & Android SDK 36.
- **OpenSSL-Generated PKCS12 Keystore Gradle Verification:** Generated keystore parses cleanly under `openssl pkcs12 -info` using JDK 17-compatible `AES-256-CBC` + `HmacSHA256`, **but** actual `./native/gradlew -p native assembleRelease` and `apksigner verify` are **`BLOCKED`** here until JDK 17 + Android SDK 36 run it.
- **Historical Upstream Divergence:** `origin/main` moved `4acb002 -> 1feaf906 -> cdbb6f95` (pushed Parts 1 & 2 cleanup). Pre-cleanup `bun.lock` (`@babel/*` delta) is now superseded by deletion under `OPEN-004`.
