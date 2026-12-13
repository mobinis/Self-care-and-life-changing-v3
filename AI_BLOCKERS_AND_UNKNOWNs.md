# AI Blockers and Unknowns — BloomQuest / Cairn
Status: **Verified Blockers & Unknowns Ledger** (Updated 2026-12-13 UTC — Quality Catalog & Defect Repairs: Web passes **`461/461`**, alarm-lock **`7/7`**, `tsc` `0` errors, quality check catalog **`1,450/1,450`**, Playwright Chromium round PASS (`0` console errors, `0px` horizontal overflow on Galaxy M31s 360x800). **Defects Repaired:** `DEF-WEB-003`, `DEF-SEC-002`, `DEF-SEC-001`, `DEF-WEB-001`, `DEF-WEB-002`, `DEF-NAT-003`, `DEF-NAT-004`, `DEF-NAT-002`. **Authorization-Gated Defects:** `DEF-NAT-001` [missing INTERNET permission in protected `AndroidManifest.xml`], `DEF-UI-001` [sage-green tokens in locked alarm modals]. **Current Container Blockers:** JDK 17, Android SDK 36, Gradle, adb absent -> Native Gradle compilation/JUnit execution honestly reported as `BLOCKED`, and physical Samsung Galaxy M31s hardware tests reported as `NOT RUN`.)  
Rule: Never convert `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` into `CONFIRMED` or `PASS`.

---

## 1. Environment & Signing Blockers
1. **Container Toolchain Limits (`BLOCKED` Full AGP/SDK & Auto-Provisioning):**
   - Verified on `2026-12-13`: Container lacks JDK 17, Android SDK 36, Gradle, and adb.
   - User constraints strictly forbid installing JDK 17, Android SDK 36, Gradle, or adb in the container environment without explicit authorization.
   - Native Gradle and JVM checks are cataloged with status `BLOCKED` to maintain absolute honesty.
2. **Permanent `.local-signing/` Keystore Absent in `/app/applet` (`BLOCKED` Release Signing):**
   - `.local-signing/cairn-release.keystore` is not present in `/app/applet`.
3. **Zero Physical Devices or Attached Android Emulators (`NOT RUN` Physical Phone Tests):**
   - No `adb` attached physical Samsung Galaxy M31s hardware.
   - Viewport 360x800 and 0px horizontal overflow verified in Playwright Chromium headless. Hardware-specific checks cataloged as `NOT RUN`.
4. **No `.git` Repository (`CONFIRMED` Workspace Constraint):**
   - `.git` does not exist inside `/app/applet` (`GIT=NO`); change tracking relies on `/AI_CHANGE_LEDGER.md` and verified local checkpoints (`checkpoints/pre-audit-2026-12-13/`).
5. **Authorization-Gated Constraints (`FAIL` on Protected Files):**
   - `DEF-NAT-001`: `AndroidManifest.xml` lacks `android.permission.INTERNET`. Protected boundary prevents modification without authorization.
   - `DEF-UI-001`: Sage green hex tokens in `AdaptiveReminderCenterModal.tsx` and `HighPriorityAlarmModal.tsx` locked by SHA-256 `verify:alarm-lock`.

---

## 2. Repaired Defects Ledger (Audit Round 2026-12-13)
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
- Room `v4` database schema and migrations.
- Vault JSON `STORAGE_VERSION = 25`.
- All 7 Web alarm-lock files (`npm run verify:alarm-lock` -> `7/7` PASS).
- All 21 protected native files (`native/.../alarms/*`, `data/*`, `schemas/*`, `AndroidManifest.xml`).

---

## 4. Whole-App Native Overhaul Ledger (`2026-12-13 UTC`)

### Resolved (Statically Verified; Native Build `BLOCKED`)
- **`DEF-NAT-005`:** Offline Copilot briefing routing ignored `suggestedActionType` (`urge_surf`, `log_habit`, `review_sm2`, `create_time_block`) in `MainActivity.kt` -> extracted unit-testable `CopilotRoutingEngine` in `CopilotRoutingAndBreathEngine.kt`.
- **`DEF-NAT-006`:** Breath Pacer awarded fake `+10 XP` toast without persisting `EventRecord` + duplicate dialog on `TodayScreen.kt` -> unified via `SanctuaryViewModel.completeBreathPacerSession()` and `BreathSessionEngine`.
- **`DEF-NAT-007`:** `InsightsScreen.kt` did not enforce `lockReviews` PIN lock, and `ThemeAndSafeguardsPanels.kt` defaulted toggle to `true` -> gated `InsightsScreen` behind `PinLockGateScreen` and aligned default to `false`.
- **`DEF-NAT-008`:** `RemindersScreen.kt` Quick Alerts lacked a dedicated Active/Pause toggle -> added `toggleQuickAlertActive()` + separated Hard Alarm mode chip.
- **`DEF-NAT-009`:** `SanctuaryViewModel.performFactoryReset()` left `cloud_ai_hub_json` stale -> cleared all 3 companion keys and reset in-memory Cloud AI state.
- **`DEF-NAT-010`:** Deleted dead 420-line duplicate `ui/components/PluginDeclarativeRenderer.kt`.
- **`DEF-NAT-011`:** Grouped Growth Hub navigation cleanly, stripped academic author citations/developer jargon across 7 screens, and added `verticalScroll`+`imePadding` to remaining modal dialogs.

### Approval-Gated Decisions Remaining (`NEEDS DECISION`)
1. `AndroidManifest.xml` (`android.permission.INTERNET`) for optional external Cloud AI Hub connectivity.
2. Room/`BackupEngine` schema v5 unification to export `journal_hub_json`, `video_progress_json`, and `cloud_ai_hub_json` inside `.scb`/`.json` backups.
3. Removal of stray duplicate files under `app/applet/`.
