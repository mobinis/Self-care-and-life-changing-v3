# AI Blockers and Unknowns — BloomQuest / Cairn

Status: **Verified Blockers & Unknowns Ledger** (Updated 2026-11-29 — Part 2)  
Rule: Never convert `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` into `CONFIRMED` or `PASS`.

---

## 1. Environment & Toolchain Blockers (`BLOCKED`)

1. **JDK 17 & Android SDK 36 Absent Locally (`BLOCKED`):**
   - `JAVA_HOME`, `ANDROID_HOME`, and `ANDROID_SDK_ROOT` are unset; `java`, `javac`, `gradle`, `adb`, and `apksigner` are missing.
   - `native/gradlew` has mode `-rw-r--r--` locally.
   - Blocked checks: `./native/gradlew -p native testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`.
2. **Release Keystore Absent Locally (`BLOCKED` / `NEEDS DECISION` — `OPEN-001`):**
   - `scripts/build_native_signed_apk.sh:38` uses `/tmp/cairn-release.keystore` (does not exist here; only `native/debug-only.keystore` exists).
   - `OPEN-001` (`A` / `B` / `C`) remains unselected by the user, so release signing continuity stays `BLOCKED`.
3. **Zero Physical Devices, Emulators, or Android Instrumentation Tests (`BLOCKED`):**
   - `native/app/src/androidTest/` does not exist (`BLOCKED`).
   - All physical-phone checks (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `PHONE_TEST_LIST.md` #1–#14), Direct Boot pre-unlock alarms, Doze/DND behavior, OEM battery killing, and R8 release-APK runtime execution are `BLOCKED` (`needs phone test`).
4. **No `.git` Repository in `/app/applet` (`CONFIRMED` Workspace Constraint):**
   - `git status` inside `/app/applet` fails (`fatal: not a git repository`). Diffs and commit provenance must be verified via external upstream clone (`/tmp/repo-4acb002`).

---

## 2. Resolved vs Remaining Integrity & Schema Issues

5. **RESOLVED — `tests/audit/expensive-device-reality-audit.test.ts` Now Passes `23/23` (`CONFIRMED` PASS):**
   - Removing `12` stale bloat files (`~22.52 MiB` / `23,618,067` B) from `app/src/main/assets/web` and updating `scripts/package_deliverables.py` (`OPEN-002`) resolved the line `88` failure.
6. **RESOLVED — CI `npm ci` Conflict Backed by `package-lock.json` (`CONFIRMED` PASS):**
   - Generated `package-lock.json` (`176,897` B) and verified `npm ci --no-audit --no-fund` (`added 560 packages`, exit `0`). `bun.lock` (`179,333` B, `425` unified diff lines vs `1feaf906`) remains temporarily on disk pending user review before any removal.
7. **RESOLVED — `mirrors.json` vs Local APKs / Gofile Conflict (`CONFIRMED`):**
   - **`0` `.apk` binaries exist locally** (Build #36 `.apk.sha256` sidecars remain in `public/downloads/`). Updated `public/downloads/mirrors.json` (`localApkAvailable: false`, `localDebugApkAvailable: false`, `mirrors: []`), bringing `GET /api/apk-status` into exact alignment with disk and removing unverified external Gofile claims.
8. **Missing `native/app/schemas/.../1.json` (`CONFIRMED` Schema Gap):**
   - Room exported schemas `2.json`, `3.json`, `4.json` exist; `1.json` is absent. Automated upgrade verification from Room `v1 -> v2 -> v4` is incomplete (`UNKNOWN` whether `v1` devices exist in the wild).
9. **Preserved Local `app/google-services.json` Nuance (`CONFIRMED` / Frozen with `app/`):**
   - `/app/applet/app/google-services.json` exists locally while absent from `1feaf906` (`origin/main`), targeting `project_id = gen-lang-client-0884523962` (`Istabart.self.hero` & `com.aistudio.selfcarehero.kzpvqw`). Confirmed unused by `src/` and `native/`, **but** applied by `app/build.gradle.kts:6` (`alias(libs.plugins.google.services)`) and `app/.../FirestoreSyncRepository.kt`. Preserved under the strict `unused` guard while `:app` skeleton stays frozen.

---

## 3. Reported-Only & Unknown Items (`REPORTED` / `UNKNOWN`)

- **`122/122` Native Unit Tests & `0` Lint Errors / `81` Warnings:** `REPORTED` in Build #36 docs (`docs/SESSION_HANDOFF.md`, `FEATURE_AND_IDEA_LEDGER.md`); `BLOCKED` in this container.
- **Exact Byte-Level Parity of Build #36 Release Keystore:** Keystore SHA-256 `5f21c4f5...` is `REPORTED` in `ANDROID_COMPLETENESS.md` and `RELEASE_APK_CHECKLIST`, not verifiable locally without the keystore or `.apk` binary (`UNKNOWN` if original `/tmp/cairn-release.keystore` still exists externally).
- **Upstream Commit Divergence Reasons:** `origin/main` moved from audited `4acb002` to `1feaf906` (`143` files changed) before cleanup; `bun.lock` (`@babel/*` entries), `app/google-services.json`, and 3 absent upstream ZIPs pre-dated cleanup (`UNKNOWN` why workspace was synced without `.git` and those 3 ZIPs).
