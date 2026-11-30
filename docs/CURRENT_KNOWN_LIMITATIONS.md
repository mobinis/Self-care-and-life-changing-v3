# Current Known Limitations & Open Blockers — BloomQuest / Cairn

Status: **Canonical Current Source of Truth** (`CONFIRMED` on 2026-11-29)  
Vocabulary: `CONFIRMED`, `REPORTED`, `DOCUMENTED-CONFLICT`, `BLOCKED`, `UNKNOWN`, `PROPOSED`, `NEEDS DECISION`, `PROTECTED`.

---

## 1. Environment & Build Blockers (`BLOCKED`)

1. **No JDK or Android SDK in This Workspace (`BLOCKED`):**
   - `JAVA_HOME`, `ANDROID_HOME`, and `ANDROID_SDK_ROOT` are unset; `java`, `javac`, `gradle`, `adb`, and `apksigner` are absent.
   - `native/gradlew` lacks executable permissions locally (`-rw-r--r--`).
   - Result: All native Gradle checks (`testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`) are **`BLOCKED`** here. Historical claims of `122/122` tests and `0` lint errors / `81` warnings remain `REPORTED` (unreproducible in this container).
2. **No `.git` Directory Inside `/app/applet` (`CONFIRMED`):**
   - Running `git status` in `/app/applet` returns `fatal: not a git repository`.
   - Repository provenance is verified against an external clean clone of `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`4acb002` & `1feaf906`).
   - Also note upstream `origin/main` is now `cdbb6f95` (`2026-11-30`, pushed prior cleanup checkpoint) following `1feaf906` and audited `4acb002`.
3. **Zero Local `.apk` Binaries (`DOCUMENTED-CONFLICT` / `BLOCKED`):**
   - `0` `.apk` files exist anywhere in `/app/applet`. `public/downloads/mirrors.json` has been updated under `OPEN-005` to stop advertising missing local APKs or unverified Gofile links (`"localApkAvailable": false`, `"mirrors": []`). Only `.apk.sha256` sidecars and historical Build #36 `README.txt` remain locally.
4. **External Gofile Mirror Unverified (`UNVERIFIED` / Reconciled):**
   - `docs/FUTURE_AI_PLAYBOOK.md:83` records that Gofile download-back failed (`HTTP 429` / `error-notPremium`). Unverified Gofile entries have been removed from `public/downloads/mirrors.json`.
5. **No Physical Device, Emulator, or Instrumentation Suite (`BLOCKED`):**
   - `native/app/src/androidTest/` **does not exist**.
   - Physical-device checklists (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `PHONE_TEST_LIST.md` #1–#14), Direct Boot reboot alarms, Doze/DND delivery, Play Protect / sideloading flow, and R8 release runtime behavior remain **`BLOCKED` (`needs phone test`)**.

---

## 2. Repository & Test Conflicts (`CONFIRMED` Resolved & `DOCUMENTED-CONFLICT`)

6. **`expensive-device-reality-audit.test.ts` Bloat Check Resolved (`CONFIRMED` `23/23` PASS):**
   - Resolved under `OPEN-002`: stale ZIP bloat (`bloomquest-release.zip`, `downloads/`, `assets/aistudio/*.zip`) was removed from `app/src/main/assets/web`, while the `:app` skeleton and `app/google-services.json` (used by `app/build.gradle.kts:6`) remain preserved. Re-running the audit passes **23/23**.
7. **Package Manager & CI Lockfile (`CONFIRMED` Resolved — `npm` Sole Canonical):**
   - `package-lock.json` is the sole canonical lockfile (`npm ci` passes `560` packages); unused `bun.lock` (`179,333` B) was confirmed unused by runtime, CI, build scripts, or release tooling and removed (`OPEN-004`).
8. **Permanent Release Keystore (`OPEN-001` Option B — `CONFIRMED` Generated Outside `/tmp/`):**
   - Generated one permanent PKCS12 keystore at `/app/applet/.local-signing/cairn-release.keystore` (`2,734` B, SHA-256 `baca88eaeefbc2e9bf8f4b11ff31b8025214c3b548b7c5583e1599171807f9c8`, cert SHA-256 fingerprint `D9:15:9D:33:C6:C0:A6:3B:00:22:5B:5B:1C:78:40:CE:C4:41:C6:08:FA:DA:EA:B1:37:23:2F:9C:98:4C:E9:72`), gitignored via `.local-signing/`. Build #36 release users may require one-time uninstall/reinstall. Actual APK release signing remains **`BLOCKED`** here without JDK 17 & Android SDK 36.
9. **Missing `native/app/schemas/.../1.json` (`CONFIRMED`):**
   - `2.json`, `3.json`, `4.json` exist; `1.json` is missing (`RoomMigrationContractTest` covers `2 -> 4` only).
10. **`scripts/package_deliverables.py` Decoupled from `app/` (`CONFIRMED`):**
    - Updated under `OPEN-002` so it no longer writes `dist/` into `app/src/main/assets/web` (note `README.txt` template at line 190 still prints `versionCode 35`).
11. **Active-Doc Stale Claims (`DOCUMENTED-CONFLICT`):**
    - `docs/COHESION_PROGRESS.md` §2 table stops at Chunk 3 metrics despite Chunk 4/Cohesion completion; Gofile URL in `SESSION_HANDOFF.md` / `COHESION_PROGRESS.md` is truncated or assumes local APKs; `docs/DESIGN_TOKENS.md:5` lists `native/` as excluded despite Ink & Ember migration.

---

## 3. Remaining Decisions Needed (`NEEDS DECISION`)

1. **`OPEN-002` & `OPEN-003` — Deferred Full Retirement of `app/` & `android/`:** Staged cleanup of `app/src/main/assets/web` ZIP bloat and `package_deliverables.py` is complete; `app/` skeleton (with `app/google-services.json`, referenced by `app/build.gradle.kts:6`) and `android/` + root Capacitor files remain frozen until explicitly retired later.
2. **`OPEN-005` — Active ZIP Rebuild:** Active v3.5.0 release archives remain preserved until replacement archives are built after remodeling.
3. **`OPEN-006` — Plugin Platform Blocked Decisions:** Plugin manifest format/signing, isolated storage quotas, UI slot choice, host selector scope, and whether/when plugin work begins after remodeling (`BLOCKED` — do not invent).
