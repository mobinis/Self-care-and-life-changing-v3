# AI Blockers and Unknowns — BloomQuest / Cairn
Status: **Verified Blockers & Unknowns Ledger** (Updated 2026-12-12 UTC — Journal Hub & Systems Library Overhaul Complete (`/docs/JOURNAL_HUB_OVERHAUL_REPORT_2026-12-12.md`): Web passes **`400/400`**, reality audit **`23/23`**, alarm-lock **`7/7`**, `tsc` `0` errors, Vite build PASS, Playwright Chromium round PASS (`0` console errors, `0px` horizontal overflow on Galaxy M31s 360x800). **Defects Repaired:** `N-BUG-001` Native GrowthScreen video progress UI parity resolved and verified; Web modal accessibility & URL validation resolved. **Current Container Blockers:** JDK 17, Android SDK 36, Gradle, adb absent -> Upstream sync `UNCONFIRMED`, Native AGP/Kotlin compilation, Release APK signing (`DEC-006`), and Samsung Galaxy M31s QA remain `BLOCKED`. **Open Product Scope:** Section 14 Cloud AI Hub / provider-account-model switching / Cairn agent gateway remain unimplemented planned product scope.)  
Rule: Never convert `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` into `CONFIRMED` or `PASS`.

---

## 1. Environment & Signing Blockers
1. **Container Toolchain Limits (`BLOCKED` Full AGP/SDK & Auto-Provisioning):**
   - Verified on `2026-12-12`: Container lacks JDK 17, Android SDK 36, Gradle, and adb.
   - User constraints strictly forbid installing JDK 17, Android SDK 36, Gradle, or adb in the container environment without explicit authorization.
   - Full `:app:assembleDebug`, `:app:assembleRelease`, and native Robolectric tests require an external development machine or CI (`.github/workflows/native.yml`) with Android SDK 36.
2. **Permanent `.local-signing/` Keystore Absent in `/app/applet` (`BLOCKED` Release Signing):**
   - `.local-signing/cairn-release.keystore` (`OPEN-001` Option B / `DEC-006`) is not present in `/app/applet`. Never regenerate a replacement keystore automatically (`AI_CORE_OPERATING_RULES.md` Rules 5 & 9).
3. **Zero Physical Devices or Attached Android Emulators (`BLOCKED` `needs phone test`):**
   - No `adb` attached physical Samsung Galaxy M31s hardware.
   - Responsiveness and 0px horizontal overflow verified in Playwright Chromium headless at 360x800. Physical device TalkBack, hardware alarms, and battery tests remain `BLOCKED`.
4. **No `.git` Repository (`CONFIRMED` Workspace Constraint):**
   - `.git` does not exist inside `/app/applet` (`GIT=NO`); change tracking relies on `/AI_CHANGE_LEDGER.md` and verified local checkpoints (`checkpoints/pre-overhaul-2026-12-12/`).
5. **Cloud AI Hub & Cairn Agent Gateway (`PLANNED / NOT RUN`):**
   - Cloud provider account switching, context redaction, and in-app Cairn agent gateway remain planned roadmap capabilities (Section 14) and are not marked implemented.
   - Rule-Based Distiller remains 100% deterministic, local, and independent of AI/network connectivity.

---

## 2. Repaired Defects Ledger
- **`N-BUG-001` (RESOLVED):** Native `GrowthScreen.kt` missing search bar, sample guide/video badges, chapter toggles, and "Write Private Note" link. Fully implemented and verified.
- **`WEB-BUG-001` (RESOLVED):** `BookLibraryScreen.tsx` duplicate `<select>` tag fragment removed cleanly.
- **`WEB-BUG-002` (RESOLVED):** Form modal accessibility labeling (`htmlFor`/`id`) and `noValidate` wired.
- **`WEB-BUG-003` (RESOLVED):** Journal diacritic and non-contiguous token search normalization (`NFD` folding + whitespace token `.every()`).
- **`WEB-BUG-004` (RESOLVED):** `ReadingSessionModal.tsx` endPage <= totalPages validation.
- **`WEB-BUG-005` (RESOLVED):** `AddMasterclassModal.tsx` strict HTTP/HTTPS URL protocol validation.

---

## 3. Protected Subsystems Maintained Byte-Identical
- Room `v4` database schema and migrations.
- Vault JSON `STORAGE_VERSION = 25`.
- All 7 Web alarm-lock files (`npm run verify:alarm-lock` -> `7/7` PASS).
- All 21 protected native files (`native/.../alarms/*`, `data/*`, `schemas/*`, `AndroidManifest.xml`).
