# Current Known Limitations & Open Blockers — BloomQuest / Cairn

Status: **Canonical Current Source of Truth** (`CONFIRMED` on 2026-12-07)  
Vocabulary: `CONFIRMED`, `REPORTED`, `DOCUMENTED-CONFLICT`, `BLOCKED`, `UNKNOWN`, `PROPOSED`, `NEEDS DECISION`, `PROTECTED`.

---

## 1. Environment & Build Blockers (`BLOCKED`)

1. **No JDK or Android SDK in This Workspace (`BLOCKED`):**
   - `JAVA_HOME`, `ANDROID_HOME`, and `ANDROID_SDK_ROOT` are unset; `java`, `javac`, `gradle`, `adb`, `aapt2`, and `apksigner` are absent in this container.
   - `native/gradlew` has executable permissions (`-rwxr-xr-x`), yet Gradle cannot run without a JDK.
   - Result: All native Gradle checks (`compileDebugKotlin`, `testDebugUnitTest` across `33` test files incl. `PluginPlatformContractTest.kt` with tests #01–#76 and `PluginHostRobolectricTest.kt` test #77, `lintDebug`, `assembleDebug`, `assembleRelease`) are **`BLOCKED`** in this container and must run in CI (`.github/workflows/native.yml`) or external workstation (`[D-001]`).
2. **No `.git` Directory Inside `/app/applet` (`CONFIRMED`):**
   - Running `git status` in `/app/applet` returns `fatal: not a git repository`.
   - Upstream `origin/main` reached `f97a299eb274408dc26403b63867d92dea617e24` (`2026-11-30`, `build: enforce persistent release signing`).
3. **Zero Local `.apk` Binaries (`BLOCKED`):**
   - `0` `.apk` files exist anywhere in `/app/applet`. `public/downloads/mirrors.json` accurately advertises `"localApkAvailable": false`, `"localDebugApkAvailable": false`, `"mirrors": []`. Historical Build #36 `.apk.sha256` sidecars remain preserved on disk.
4. **Permanent Release Keystore (`[D-002]` / `DEC-006` — Policy Confirmed, Files `ABSENT` Locally):**
   - Permanent release keystore cert SHA-256 (`D9:15:9D:33:C6:C0:A6:3B:00:22:5B:5B:1C:78:40:CE:C4:41:C6:08:FA:DA:EA:B1:37:23:2F:9C:98:4C:E9:72`) is documented under `DEC-006`, while `.local-signing/` and `native/.local-signing/` are **absent** in this workspace mount. Never auto-generate a replacement keystore; release signing remains **`BLOCKED`** here.
5. **No Physical Device, Emulator, or Instrumentation Suite (`BLOCKED`):**
   - `native/app/src/androidTest/` **does not exist**.
   - Physical-device checklists (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `PHONE_TEST_LIST.md` #1–#14), Direct Boot reboot alarms, Doze/DND delivery, TalkBack, process death, and R8 release runtime behavior remain **`BLOCKED` (`needs phone test`)**.

---

## 2. Implemented & Verified Status (Phases 1–4)

6. **Web Unit & Parity Tests (`CONFIRMED` `348/348` PASS):**
   - All 47 test suites pass cleanly via `npm test`.
7. **Alarm Safety Lock Guard (`CONFIRMED` `7/7` PASS):**
   - `npm run verify:alarm-lock` confirms all 7 alarm-locked files match baseline SHA-256 checksums.
8. **Protected Native Files (`CONFIRMED` `21/21` PASS):**
   - All 21 native files (Room `AppDatabase` v4, Direct Boot, `AlarmManager`, Keystore, PIN security) are byte-identical to baseline.
9. **Plugin Platform Phases 1–4d (`CONFIRMED ON DISK`):**
   - Core runtime, dual validator, isolated storage, lifecycle, Export Context, Import AI Draft, Visual Drag-and-Drop + Outline Builder v1, and Phase 4 Tier-2 Big Hubs (`org.cairn.psycho-cybernetics`, `org.cairn.second-brain`, `org.cairn.journal-hub`) are completely implemented, with deterministic `.bloomplugin` assets and regenerated 15-file context pack.

---

## 3. Comprehensive Register of Deferred Items (`DEFERRED` / `NEEDS DECISION`)

1. **`[D-001]` Native Gradle Toolchain (`DEFERRED to CI / External`):**
   - Unit tests (`PluginPlatformContractTest.kt`, `PluginHostRobolectricTest.kt`), linting, and APK builds deferred to GitHub Actions or external workstation.
2. **`[D-002]` Release APK Signing Keystore (`BLOCKED / DEFERRED`):**
   - Permanent release key is not mounted. Generating fake keys is prohibited.
3. **`[D-003]` Missing S13 PDF Blueprint (`DEFERRED / UNKNOWN`):**
   - Zero `.pdf` files exist on disk, and `BLOOMPLUGIN_WHOLE_APP_PLATFORM_HANDOFF_FINAL.md` is absent.
4. **`[D-004]` Local AI Inference (`plugin.localAiAssist = UNAVAILABLE_NEEDS_DECISION`):**
   - Local on-device LLM inference is deferred. Note distillation runs via 9 deterministic rule-based local steps with an explicit banner stating zero AI was used.
5. **`[D-005]` 4th Tab Title & Home Layout Identity (`NEEDS_DECISION / DEFERRED to Phase 5c`):**
   - Choosing between `Growth` and `Systems` as the 4th bottom nav tab, Home card section ordering, and 4 vs 5 radar axes.
6. **`[D-006]` Wearable Watch Sync & OS Ringtone (`DEFERRED to Phase 6d/6e`):**
   - Physical watch hardware sync and OS ringtone selection require separate SDK selection and user confirmations.
7. **Tier 3 Capabilities (`DEFERRED to Phase 5`):**
   - Host surface projections (`HOME_CARD`, `QUICK_ACTION`, `GROWTH_HUB`, `SYSTEMS_SPECIALIST_HUB`).
8. **Tier 4 Capabilities (`DEFERRED to Phase 6`):**
   - Host-mediated theme packs, font packs, and audio styling packs.
9. **Tier 5 Capabilities (`DEFERRED to Phase 6`):**
   - OS ringtone assignment and wearable dial synchronization.
10. **`OPEN-008` Schema Migration Proposal (`DEFERRED / UNAPPROVED`):**
    - Batch 8 Slice A schema migration proposal (`v25 -> v26`, Room `v4 -> v5`) for `PracticeRecord` remains unapproved; Room `v4` and Vault v25 are strictly preserved.
11. **`OPEN-006` Third-Party Signature Pinning (`DEFERRED`):**
    - Cryptographic public-key infrastructure for third-party plugin publishers is deferred; all packages and AI drafts are stamped `local_unsigned_dev`.
12. **`OPEN-002b` / `OPEN-003` Legacy Directories (`DEFERRED`):**
    - Full deletion of legacy `app/` and `android/` folders is deferred; folders remain frozen and excluded from compilation.
13. **Prohibited Execution (`PERMANENTLY BLOCKED`):**
    - Dynamic code execution (APK/DEX loading, Kotlin/Java reflection, ClassLoader, `.so` libraries, shell commands, WebViews) is permanently prohibited.

