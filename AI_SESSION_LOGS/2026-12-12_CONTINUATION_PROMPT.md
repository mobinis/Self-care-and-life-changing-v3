# Master Continuation Prompt — Cairn / BloomQuest v3.5.0 (Post-Journal Hub Overhaul)

Use this exact prompt in your next session or CI/workstation environment after syncing `/app/applet`:

```text
Continue Cairn / BloomQuest (io.github.mobinis.cairn, namespace com.selfcarehero.nativeapp, version 3.5.0, versionCode 36) in /app/applet from verified Journal Hub & Systems Library Overhaul completion.

Before editing or running anything, read:
- AI_CURRENT_STATE.md
- PROJECT_STATUS.md
- AI_TEST_EVIDENCE.md
- AI_BLOCKERS_AND_UNKNOWNs.md
- docs/JOURNAL_HUB_OVERHAUL_REPORT_2026-12-12.md
- docs/REMAINING_WORK_AND_NEXT_SESSION_GUIDE_2026-12-12.md
- AI_SESSION_LOGS/2026-12-12_journal-hub-and-library-overhaul.md

Verified Ground Truth on Disk (as of 2026-12-12):
1. Complete & Verified Features:
   - Private Journal Hub (5-level mood check-in, affect labeling, Beck CBT pattern check, entity links, NFD diacritic search, folders, Reader modal, JSON backup/restore).
   - Home Screen Privacy Guard (count-only badge '0 today', no note snippets on Home).
   - Systems Library Books & Videos (custom book creator, reading progress %, live chapter checkboxes, dynamic lecture count, linear progress bars with Mark Complete / Reset, offline stream error message, confirmed sample cleanup).
   - Native Android Parity: N-BUG-001 resolved; JournalHubEngine.kt and LibraryResourceEngine.kt written on disk with JUnit suite; SanctuaryViewModel.kt, ReflectScreen.kt, GrowthScreen.kt, and TodayScreen.kt updated (7/7 Kotlin files lexically balanced).
   - Web checks PASS: `npm run verify:alarm-lock` (7/7), `npm test` (400/400 across 51 suites), `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` (23/23), `compile_applet` and `lint_applet` (0 errors), and headless Chromium browser journeys (0 console errors, 0px horizontal overflow on Galaxy M31s 360x800).
   - Recovery Checkpoint: Verified at `/app/applet/checkpoints/pre-overhaul-2026-12-12/` (1,572 files, SHA-256 OK).

2. Protected Boundaries (NEVER MODIFY WITHOUT AUTHORIZATION):
   - `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/*` (all 12 files) & `DirectBootAlarmCodec.kt`
   - `native/app/src/main/java/com/selfcarehero/nativeapp/data/*` & `native/app/schemas/*` (Room v4)
   - `AndroidManifest.xml`, `native/app/build.gradle.kts`, `native/gradle/libs.versions.toml`, `native/gradle.properties`
   - `.local-signing/` (never auto-generate a fake release keystore), `native/debug-only.keystore`
   - `src/types/index.ts`, `src/services/storagePersistence.ts` (`STORAGE_VERSION = 25`), `metadata.json` (`"name": "BloomQuest"`), and all 7 Web `verify:alarm-lock` files.
   - Never create `native/local.properties` inside committed workspace; ensure `test ! -e native/local.properties`.

3. What Remains To Be Done:
   - Priority 1 (Native Android APK Compilation): When running in an environment with JDK 17 + Android SDK 36 (or if explicitly authorized to install the lightweight toolchain), run `./gradlew -p native :app:assembleDebug :app:testDebugUnitTest --no-daemon`. Verify APK identity (`io.github.mobinis.cairn`, `v3.5.0`, `versionCode = 36`).
   - Priority 2 (Physical Device QA): Test on a physical Samsung Galaxy M31s covering Direct Boot pre-unlock alarms, Doze/DND battery optimization exemption, TalkBack navigation, and 2.0x text scaling.
   - Priority 3 (Section 14 Cloud AI Hub & Cairn Agent Gateway): Implement provider/account/model switching, pre-flight data redaction diff viewer, and allowlisted agent tools for goals, roadmaps, reminders, and journal rewrites (while keeping `DeterministicRuleDistiller` 100% deterministic and offline).
   - Priority 4 (Permanent Release Signing): Mount official `.local-signing/cairn-release.keystore` and sign release APK.
   - Priority 5 (Upstream Sync): When git access is available, confirm visible sync with `origin/main`.

Execute the remaining work systematically, preserve all checkpoints, and maintain the modern monochrome Ink & Ember visual style.
```
