# Current Known Limitations & Open Blockers — BloomQuest / Cairn

Status: **Canonical Current Source of Truth** (`CONFIRMED` on 2026-12-05)  
Vocabulary: `CONFIRMED`, `REPORTED`, `DOCUMENTED-CONFLICT`, `BLOCKED`, `UNKNOWN`, `PROPOSED`, `NEEDS DECISION`, `PROTECTED`.

---

## 1. Environment & Build Blockers (`BLOCKED`)

1. **No JDK or Android SDK in This Workspace (`BLOCKED`):**
   - `JAVA_HOME`, `ANDROID_HOME`, and `ANDROID_SDK_ROOT` are unset; `java`, `javac`, `gradle`, `adb`, `aapt2`, and `apksigner` are absent.
   - `native/gradlew` has executable permissions (`-rwxr-xr-x`), yet Gradle cannot run without a JDK.
   - Result: All native Gradle checks (`compileDebugKotlin`, `testDebugUnitTest` across `32` test files incl. `PluginPlatformContractTest.kt`, `lintDebug`, `assembleDebug`, `assembleRelease`) are **`BLOCKED`** here.
2. **No `.git` Directory Inside `/app/applet` (`CONFIRMED`):**
   - Running `git status` in `/app/applet` returns `fatal: not a git repository`.
   - Upstream `origin/main` reached `f97a299eb274408dc26403b63867d92dea617e24` (`2026-11-30`, `build: enforce persistent release signing`).
3. **Zero Local `.apk` Binaries (`BLOCKED`):**
   - `0` `.apk` files exist anywhere in `/app/applet`. `public/downloads/mirrors.json` accurately advertises `"localApkAvailable": false`, `"localDebugApkAvailable": false`, `"mirrors": []`. Historical Build #36 `.apk.sha256` sidecars remain preserved on disk.
4. **External Gofile Mirror Unverified (`RECONCILED`):**
   - `docs/FUTURE_AI_PLAYBOOK.md:83` records that Gofile download-back failed (`HTTP 429` / `error-notPremium`). Unverified Gofile entries are removed from `public/downloads/mirrors.json`.
5. **No Physical Device, Emulator, or Instrumentation Suite (`BLOCKED`):**
   - `native/app/src/androidTest/` **does not exist**.
   - Physical-device checklists (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `PHONE_TEST_LIST.md` #1–#14), Direct Boot reboot alarms, Doze/DND delivery, TalkBack, process death, and R8 release runtime behavior remain **`BLOCKED` (`needs phone test`)**.

---

## 2. Repository & Test Conflicts (`CONFIRMED` Resolved & `DOCUMENTED-CONFLICT`)

6. **`expensive-device-reality-audit.test.ts` Bloat Check Resolved (`CONFIRMED` `23/23` PASS):**
   - Resolved under `OPEN-002`; passes **`23/23`** on `2026-12-05`.
7. **Package Manager & CI Lockfile (`CONFIRMED` — `npm` Sole Canonical):**
   - `package-lock.json` is the canonical lockfile (`npm test`, `npm run build`, `.github/workflows/web.yml`); `bun.lock` also exists locally for `bun x tsc --noEmit` (`lint_applet`).
8. **Permanent Release Keystore (`OPEN-001` Option B — Policy Confirmed, Files `ABSENT` Locally):**
   - Permanent release keystore cert SHA-256 (`D9:15:9D:33:C6:C0:A6:3B:00:22:5B:5B:1C:78:40:CE:C4:41:C6:08:FA:DA:EA:B1:37:23:2F:9C:98:4C:E9:72`) is documented under `DEC-006`, while `.local-signing/` and `native/.local-signing/` are **absent** in this workspace mount. Never auto-generate a replacement keystore; release signing remains **`BLOCKED`** here.
9. **Missing `native/app/schemas/.../1.json` (`CONFIRMED`):**
   - `2.json`, `3.json`, `4.json` exist; `1.json` is missing (`RoomMigrationContractTest` covers `2 -> 4` only).
10. **`scripts/package_deliverables.py` Updated (`CONFIRMED`):**
    - Packages `samples/`, `versionCode 36` in generated `README.txt`, syncs `public/downloads/` to `dist/downloads/`, and never writes `dist/` into `app/src/main/assets/web`.
11. **Working Ledger Reconciliation (`CONFIRMED`):**
    - `docs/COHESION_PROGRESS.md`, `docs/SESSION_HANDOFF.md`, `docs/CURRENT_*.md`, and `docs/README.md` are reconciled (`2026-12-05`) with live post-Batch-8 Web PASS / Native `BLOCKED` facts.

---

## 3. Remaining Decisions Needed (`NEEDS DECISION`)

1. **`OPEN-002b` & `OPEN-003` — Deferred Full Retirement of `app/` & `android/`:** Staged cleanup complete; `app/` skeleton (with `app/google-services.json`) and `android/` + root Capacitor files remain frozen until explicitly retired later.
2. **`OPEN-006` — External Plugin Signing Trust & Distribution Policy:** Core `.bloomplugin` runtime, isolated `cairn_plugins_v1` storage, deny-by-default capability consent, and Visual Drag-and-Drop Builder are **implemented** (`DEC-021`); external publisher cryptographic key pinning stays `local_unsigned_dev` until an external release key authority is chosen.
3. **`OPEN-007` — Native Android Verification & APK Signing:** Run `./native/gradlew -p native testDebugUnitTest lintDebug assembleDebug` (and release build once `.local-signing/` is restored) on a machine/runner with JDK 17 + Android SDK 36, then verify physical-device checklists.
4. **`OPEN-008` — Batch 8 Slice A Compatibility & Migration Gate (`NEEDS_DECISION` / `DEFERRED`):** Dedicated `PracticeRecord` / `TransformationExperiment` / `CapacityMode` models (`v25 -> v26`, Room `v4 -> v5`) remain **unapproved and untouched** (`docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md`).
