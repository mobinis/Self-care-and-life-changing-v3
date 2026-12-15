# AI Blockers and Unknowns — BloomQuest / Cairn
Status: **Verified Blockers & Unknowns Ledger** (Updated 2026-12-15 UTC — Native CI #64 & Verification Update: `kotlinc 2.0.21` main frontend passes with `0` errors; `domain/`, `plugins/`, `data/`, `ui/theme/` emit `1,315` `.class` files; `34/39` pure-Kotlin & contract JUnit suites (`279/279` tests) PASS; Web `npm test` `462/462 PASS`, `verify:alarm-lock` `7/7 PASS`. **CI-Gated:** `5` Robolectric/BuildConfig/UI suites, `:app:lintDebug`, and `:app:assembleDebug` execute off-host in GitHub Actions (`.github/workflows/native.yml`); physical Samsung Galaxy M31s QA is `NOT RUN`; Release signing keystore `.local-signing/cairn-release.keystore` is `BLOCKED`.)
Rule: Never convert `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` into `CONFIRMED` or `PASS`.

---

## 1. Environment & Signing Blockers
1. **Container Build Limits (`CI-GATED` Full AGP/KSP/Robolectric/Lint/APK):**
   - Verified on `2026-12-15`: External container tools in `/opt/` provide OpenJDK `17.0.21.1` + `kotlinc 2.0.21` + Compose `2.0.21` compiler plugin + `android-35.jar` + 68 Maven/AndroidX runtime JARs (`34/39` JUnit suites = `279/279` PASS, `0` frontend errors across all main Kotlin sources).
   - Full Gradle/AGP/KSP/Robolectric (`5` Robolectric/UI/BuildConfig suites) and `:app:lintDebug` / `:app:assembleDebug` exceed the 4 GB / 0-swap container ceiling and execute off-host in `.github/workflows/native.yml`.
2. **Permanent `.local-signing/` Keystore Absent in `/app/applet` (`BLOCKED` Release Signing):**
   - `.local-signing/cairn-release.keystore` is not present in `/app/applet`.
3. **Zero Physical Devices or Attached Android Emulators (`NOT RUN` Physical Phone Tests):**
   - No `adb` attached physical Samsung Galaxy M31s hardware.
   - Viewport 360x800 and 0px horizontal overflow verified in Playwright Chromium headless. Hardware-specific checks remain cataloged as `NOT RUN`.
4. **No `.git` Repository (`CONFIRMED` Workspace Constraint):**
   - `.git` does not exist inside `/app/applet` (`GIT=NO`); change tracking relies on `/AI_CHANGE_LEDGER.md` and verified local checkpoints (`checkpoints/`).
5. **Authorization-Gated Constraints (`DEF-UI-001` Protected Alarm Lock):**
   - `DEF-UI-001`: Sage green hex tokens in `AdaptiveReminderCenterModal.tsx` and `HighPriorityAlarmModal.tsx` are intentionally locked by SHA-256 `verify:alarm-lock` (`7/7` PASS).

---

## 2. Repaired Defects Ledger (2026-12-13 & 2026-12-15)
- **`CI-64-001` (RESOLVED 2026-12-15):** Verified/preserved `EcosystemCascadeAndUndoEngine` import in `SanctuaryViewModel.kt`, resolving `Unresolved reference 'EcosystemCascadeAndUndoEngine'`.
- **`CI-64-002` (RESOLVED 2026-12-15):** Added optional `linkedEntityType`/`linkedEntityId` to `QuickCreateBlockInput` (`TimeBlockLifecycleEngine.kt`), propagated in `createTimeBlockTask` and `RelationshipEngine.kt`, resolving secondary compile error at `SanctuaryViewModel.kt:3118`.
- **`CI-64-003` (RESOLVED 2026-12-15):** Fixed `CrossHubSynergyEngine.applyReadingLoggedCascade` (2 failures in `WholeAppSynergyAndOverhaulTest:197, 202`).
- **`CI-64-004` (RESOLVED 2026-12-15):** Added `AppDatabase.MIGRATION_4_5` and Room v5 table assertions in `RoomMigrationContractTest.kt`.
- **`CI-64-005` (RESOLVED 2026-12-15):** Removed `continue-on-error: true` masking in `.github/workflows/native.yml`, fixed `$GITHUB_ENV`/`$GITHUB_PATH` + `set +o pipefail` SDK setup, added `maxHeapSize = "1536m"` in `native/app/build.gradle.kts`, aligned `native/gradle.properties` OOM ceilings, and switched `.github/workflows/web.yml` `tsx` install to global.
- **`DEF-WEB-003` (RESOLVED):** 14-day PlannedVsActualBarChart horizontal scroll container constraint (`overflow-x-auto min-w-[420px]`).
- **`DEF-SEC-002` (RESOLVED):** Video & Book Library URL sanitization preventing `javascript:` and `data:` schemes.
- **`DEF-SEC-001` (RESOLVED):** Cloud AI Hub SSRF prevention blocking RFC1918, loopback, link-local, and cloud metadata hosts.
- **`DEF-WEB-001` (RESOLVED):** Fallback provider catalog with unconfigured default status when AI Gateway is offline.
- **`DEF-WEB-002` (RESOLVED):** Double-click idempotency guard on proposal execution in `CloudAiHubPanel.tsx`.
- **`DEF-NAT-003` (RESOLVED):** Reverting goal/roadmap adjustment updates proposal status to "undone" in `CloudAiHubEngine.kt`.
- **`DEF-NAT-004` (RESOLVED):** Added `record_list` and `timer_countdown` capability derivation in `buildAndValidatePluginDraft`.
- **`DEF-NAT-002` (RESOLVED):** `CloudContextSharePolicy` default opt-in privacy set to `false`.

---

## 3. Protected Subsystems Maintained Byte-Identical
- Room `v5` database schema (`native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json`) and migrations (`MIGRATION_1_2`..`MIGRATION_4_5`).
- Vault JSON `STORAGE_VERSION = 25`.
- All 7 Web alarm-lock files (`npm run verify:alarm-lock` -> `7/7` PASS).
- All protected native alarm files (`native/.../alarms/*`), `metadata.json`, `src/types/index.ts`, `native/debug-only.keystore`, and absence of `native/local.properties`.

---

## 4. Whole-App Native Overhaul & Cleanup Ledger
- **`DEF-NAT-005`..`DEF-NAT-011` (RESOLVED):** Copilot action routing, Breath Pacer persistence, Insights PIN gate, Reminders pause/hard-alarm chip, factory reset cleanup, dead `PluginDeclarativeRenderer.kt` removal, calm copy & scrollable modals.
- **Bloat Cleanup (RESOLVED 2026-12-15):** Removed restored zip/bloat directories (`app/src/main/assets/web/bloomquest-release.zip`, `app/src/main/assets/web/downloads/`, `app/applet/`, `bloomquest-dist-web.zip`, `build_apk_tmp/`, `extracted_prompt/`, unused `FrictionGateModal.tsx` and `src/components/pwa/`), bringing Web suite to `462/462 PASS`.
