# Cairn / BloomQuest — Remaining Work & Next Session Execution Guide
**Document Date:** 2026-12-12T08:20:00-08:00  
**Current Release Version:** v3.5.0 (`versionCode = 36`, `io.github.mobinis.cairn`, `com.selfcarehero.nativeapp`)  
**Status Baseline:** Journal Hub & Systems Library Overhaul Verified (`400/400` Web tests pass, `23/23` reality audit pass, `7/7` alarm-lock pass, Playwright Chromium round pass with `0` console errors and `0px` overflow at `360x800`).

---

## 1. What Was Just Completed & Verified
1. **Pre-Overhaul Checkpoint:** Verified durable snapshot at `/app/applet/checkpoints/pre-overhaul-2026-12-12/` (1,572 files, sha256 checksums verified 100% OK, `UNCONFIRMED / NO_GIT` sync state).
2. **Private Journal Hub:** Local-first reflection center (`src/components/journal/JournalHubView.tsx`, `src/utils/journalHubEngine.ts`), 5-level mood check-in, Lieberman (2007) affect labeling, on-device Beck (1976) CBT pattern check, entity links (Goals, Roadmaps, Time Blocks, Books, Videos), diacritic-insensitive (NFD) token search, folder filters (Recent, Calendar, Linked, Archive, Trash), Reader modal, and checksummed JSON export/restore.
3. **Home Screen Privacy Guard:** Converted Today quick access tile to count-only (`0 today`), keeping private reflection text completely off Home overview cards (`src/screens/TodayScreen.tsx`).
4. **Systems Library (Books & Videos):** Custom book creator with 18 emoji covers, reading progress %, live chapter checkbox toggles, and direct "Write Private Note" link to Journal Hub (`src/screens/BookLibraryScreen.tsx`). Masterclass video link importer with strict `http:`/`https:` validation, dynamic lecture counts, linear progress bars with percentage, Mark Complete / Reset Progress, offline stream error message, and confirmed sample cleanup (`src/screens/VideoLibraryScreen.tsx`).
5. **Native Android Parity (`N-BUG-001` Resolved):** Created `JournalHubEngine.kt` and `LibraryResourceEngine.kt` in `native/app/src/main/java/com/selfcarehero/nativeapp/domain/`, backed by `JournalAndLibraryEngineTest.kt`. Updated `SanctuaryViewModel.kt`, `ReflectScreen.kt`, `GrowthScreen.kt` (adding library search bar, sample guide badges, and video progress tracking), and `TodayScreen.kt`. All 7 Kotlin files lexically scanned and verified 100% balanced.
6. **Defects Repaired:** Fixed duplicate `<select>` fragment in `BookLibraryScreen.tsx` (`WEB-BUG-001`), modal accessibility labeling and form `noValidate` (`WEB-BUG-002`), search diacritic folding (`WEB-BUG-003`), reading page limit validation (`WEB-BUG-004`), and video URL scheme validation (`WEB-BUG-005`).

---

## 2. What Remains To Be Done (Detailed Breakdown)

### A. Release Milestone 24: Native Android APK Compilation & Toolchain Setup
- **Current State:** The Kotlin domain code, Jetpack Compose screens, and Room v4 database schemas are complete and statically verified on disk.
- **The Blocker:** In the default AI Studio sandbox, JDK 17, Android SDK 36, Gradle, and adb are not pre-installed. The project instructions strictly forbid installing them without explicit user authorization, and running the full Gradle daemon on a 4 GiB RAM / 0-swap container risks Out-Of-Memory termination.
- **What Remains:**
  1. Either grant explicit authorization to install the lightweight OpenJDK 17 + Android SDK 36 toolchain in the sandbox, OR execute `./gradlew -p native :app:assembleDebug :app:testDebugUnitTest` in GitHub Actions (`.github/workflows/native.yml`) or an external developer workstation (>= 8 GiB RAM).
  2. Verify that `:app:assembleDebug` produces `Cairn-v3.5.0-debug.apk` without errors.

### B. Release Signing (`DEC-006`): Permanent Production Keystore
- **Current State:** The sandbox contains a debug-only keystore (`native/debug-only.keystore`).
- **The Blocker:** The permanent release keystore (`.local-signing/cairn-release.keystore`) is not present in the workspace. Automatically generating a replacement release key is strictly prohibited by project security rules (`AI_CORE_OPERATING_RULES.md`).
- **What Remains:** Mount the official release keystore into `.local-signing/` and run `apksigner` to produce the verified release APK.

### C. Physical Hardware Testing on Samsung Galaxy M31s (`needs phone test`)
- **Current State:** The responsive UI, touch targets (>= 44px on Web, >= 48dp on Native), 150%/200% font scaling, and Dark Mode are verified in headless Chromium with **0px horizontal overflow** at Galaxy M31s portrait dimensions (`360x800`).
- **The Blocker:** No physical Android hardware or adb connection exists in the container.
- **What Remains:**
  1. Direct Boot pre-unlock alarms (confirming alarms fire after cold phone reboot before device passcode entry).
  2. Doze Mode / Deep Sleep alarm reliability (OEM battery optimization exemption).
  3. Physical TalkBack screen-reader gesture traversal and audio announcements.
  4. Hardware vibration motor and ringer-volume override verification on a physical Galaxy M31s device.

### D. Planned Product Scope: Section 14 Cloud AI Hub & Cairn Agent Gateway
- **Current State:** The `DeterministicRuleDistiller` is 100% complete, local, deterministic, and operates with zero AI or network connectivity. The Cloud AI Hub is reserved in the canonical roadmap (`docs/ROADMAP.md` Section 14) as planned product scope.
- **What Remains:**
  1. Provider/Account/Model selector (OpenAI, Anthropic, Google Gemini, Ollama/Local) with credential storage.
  2. Mid-chat provider switching with conversation, approved context, and drafts preservation.
  3. Pre-flight redaction diff viewer (showing exactly what context leaves the device, ensuring private journal entries remain excluded by default).
  4. Allowlisted Cairn agent tools: goal/roadmap adjustments (with undo history), reminder scheduling (with user approval), user-selected journal rewrite (with side-by-side diff), and declarative `.bloomplugin` draft generator.

### E. Upstream Git Synchronization
- **Current State:** The workspace operates without an active `.git` repository (`UNCONFIRMED / NO_GIT`).
- **What Remains:** When network or git access is provided, initialize/attach the git remote (`https://github.com/mobinis/Self-care-and-life-changing-v3.git`), stage non-protected changes, verify diff against baseline, and confirm clean upstream push.

---

## 3. Prioritized Action Plan for Next Session

| Priority | Task Name | Prerequisites | Target Deliverable |
|---|---|---|---|
| **P1** | **Native Android Compilation & APK Verification** | Explicit toolchain authorization or external CI runner | Run `./gradlew -p native :app:assembleDebug`, verify APK identity (`io.github.mobinis.cairn`, `v3.5.0`, `versionCode = 36`) |
| **P2** | **Physical Device QA (Samsung Galaxy M31s)** | Physical M31s hardware + adb install | Execute checklists `C1–C18`, `GD1–GD20`, `AD1–AD20`, and `PHONE_TEST_LIST.md` |
| **P3** | **Cloud AI Hub & Cairn Agent Gateway** | Cloud API credentials / provider keys | Implement provider switcher, pre-flight context redaction modal, and allowlisted agent tools |
| **P4** | **Permanent Release Signing** | Mount `.local-signing/cairn-release.keystore` | Run `apksigner` and generate production release APK |
| **P5** | **Upstream Git Remote Sync** | Git credentials / upstream access | Confirm visible git push to `origin/main` |
