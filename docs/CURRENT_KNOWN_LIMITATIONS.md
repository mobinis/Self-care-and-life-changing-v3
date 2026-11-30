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
   - Also note `origin/main` is `1feaf906` (`2026-11-29`, 143 files changed vs audited `4acb002`), and `/app/applet` adds 5 local-vs-`1feaf906` differences (`bun.lock`, `app/google-services.json`, 3 absent large ZIPs).
3. **Zero Local `.apk` Binaries (`DOCUMENTED-CONFLICT` / `BLOCKED`):**
   - `0` `.apk` files exist anywhere in `/app/applet`. `public/downloads/mirrors.json` has been updated under `OPEN-005` to stop advertising missing local APKs or unverified Gofile links (`"localApkAvailable": false`, `"mirrors": []`). Only `.apk.sha256` sidecars and historical Build #36 `README.txt` remain locally.
4. **External Gofile Mirror Unverified (`UNVERIFIED` / Reconciled):**
   - `docs/FUTURE_AI_PLAYBOOK.md:83` records that Gofile download-back failed (`HTTP 429` / `error-notPremium`). Unverified Gofile entries have been removed from `public/downloads/mirrors.json`.
5. **No Physical Device, Emulator, or Instrumentation Suite (`BLOCKED`):**
   - `native/app/src/androidTest/` **does not exist**.
   - Physical-device checklists (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `PHONE_TEST_LIST.md` #1–#14), Direct Boot reboot alarms, Doze/DND delivery, Play Protect / sideloading flow, and R8 release runtime behavior remain **`BLOCKED` (`needs phone test`)**.

---

## 2. Repository & Test Conflicts (`CONFIRMED` Failures & `DOCUMENTED-CONFLICT`)

6. **`expensive-device-reality-audit.test.ts` Bloat Check Resolved (`CONFIRMED` `23/23` PASS):**
   - Resolved under `OPEN-002`: stale ZIP bloat (`bloomquest-release.zip`, `downloads/`, `assets/aistudio/*.zip`) was removed from `app/src/main/assets/web`, while the `:app` skeleton and `app/google-services.json` (used by `app/build.gradle.kts:6`) remain preserved. Re-running the audit passes **23/23**.
7. **Package Manager & CI Lockfile (`CONFIRMED` Resolved — `bun.lock` Pending Review):**
   - `package-lock.json` was generated reproducibly and `npm ci` succeeded (`560` packages, `OPEN-004`). `bun.lock` (`179 KB`, differs locally from `1feaf906`) is retained temporarily until its diff & references are reviewed before deletion.
8. **Missing `native/app/schemas/.../1.json` (`CONFIRMED`):**
   - `2.json`, `3.json`, `4.json` exist; `1.json` is missing (`RoomMigrationContractTest` covers `2 -> 4` only).
9. **`scripts/package_deliverables.py` Decoupled from `app/` (`CONFIRMED`):**
   - Updated under `OPEN-002` so it no longer writes `dist/` into `app/src/main/assets/web` (note `README.txt` template at line 190 still prints `versionCode 35`).
10. **Active-Doc Stale Claims (`DOCUMENTED-CONFLICT`):**
    - `docs/COHESION_PROGRESS.md` §2 table stops at Chunk 3 metrics despite Chunk 4/Cohesion completion; Gofile URL in `SESSION_HANDOFF.md` / `COHESION_PROGRESS.md` is truncated or assumes local APKs; `docs/DESIGN_TOKENS.md:5` lists `native/` as excluded despite Ink & Ember migration.

---

## 3. Remaining Decisions Needed (`NEEDS DECISION`)

1. **`OPEN-001` — Persistent Android Release Keystore (`RELEASE_KEYSTORE_PATH`):** Still **`NEEDS DECISION`** (`[CHOOSE ONE: A / B / C]` was not selected in the batch prompt; `/tmp/cairn-release.keystore` is absent locally). Choose whether to locate Build #36's original keystore, generate a new permanent keystore, or defer release signing to debug builds only.
2. **`OPEN-002` & `OPEN-003` — Deferred Full Retirement of `app/` & `android/`:** Staged cleanup of `app/src/main/assets/web` ZIP bloat and `package_deliverables.py` is complete; `app/` skeleton (with `app/google-services.json`, referenced by `app/build.gradle.kts:6`) and `android/` + root Capacitor files remain frozen until explicitly retired later.
3. **`OPEN-004` — Final Removal of `bun.lock`:** Confirm removal of `bun.lock` now that its diff (`425` unified lines vs `1feaf906`) and references have been documented and `package-lock.json` + `npm ci` passed.
4. **`OPEN-005` — Active ZIP Rebuild:** Active v3.5.0 release archives remain preserved until replacement archives are built after remodeling.
5. **`OPEN-006` — Plugin Platform Blocked Decisions:** Plugin manifest format/signing, isolated storage quotas, UI slot choice, host selector scope, and whether/when plugin work begins after remodeling (`BLOCKED` — do not invent).
