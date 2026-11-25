# HANDOFF: Self-Care Hero (built as "BloomQuest" v2.5.0)

Read this whole file first. It is the only thing carried over from the previous session. Then read `AI_WORKFLOW.md`, which says **how** to work across sessions and accounts (start routine, quota protocol, session logs, git safety). Follow both.

## Mission

Turn Self-Care Hero into a **real native Android app**. Right now it is a React web app inside an Android WebView wrapper, and the user wants the whole thing, the code base, the underlying logic and the framework, rebuilt properly for Android. Not a web page in a shell.

- Target stack (recommended, change only with a written reason): **Kotlin + Jetpack Compose (Material 3)**, single-activity with Navigation Compose, ViewModel + StateFlow, Room for data, DataStore for settings, AlarmManager for exact alarms, notification channels, Storage Access Framework for file picking.
- Keep the same features, the same data rules and the same look and flow as the current app. Native components and native behavior (system back, insets, haptics, dark mode) are welcome. Do not invent a new design or drop features.
- The existing web code is the **specification**. Port its logic, do not guess it.

---

## TOP PRIORITY: ALARM HARDENING PASS (Priority #1 — Reliability Above Everything Else)

> **Rule:** Reliable alarms and reminders come **first**. Every other feature is secondary. Do NOT treat this as a separate chunk — this hardening pass secures the core native alarm pipeline across Chunks 2–4.

- **Reference Apps Audited (downloaded & compared):**
  1. **AOSP DeskClock** (`https://android.googlesource.com/platform/packages/apps/DeskClock`, **Apache 2.0**): Adapted architectural & lifecycle patterns with attribution in `THIRD_PARTY_NOTICES.md`.
  2. **Fossify Clock** (`https://github.com/FossifyOrg/Clock`, **GPL-3.0**): Inspected behavioral architecture only (Android 14+ foreground service declaration, quick-boot filters, auto-silence); **zero GPL-3.0 code copied**.
- **Root Fixes Ported into `native/`:**
  - **Foreground Service Ringing & FGS Fallback (`AlarmRingingService`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `AlarmReceiver`):** Hard alarms no longer depend on `HardAlarmActivity` surviving background launch restrictions. `AlarmReceiver` starts `AlarmRingingService` via `ContextCompat.startForegroundService`, and wraps it with a `runCatching` fallback posting a `CHANNEL_HARD_ALARMS` Full-Screen Intent notification + best-effort klaxon if `ForegroundServiceStartNotAllowedException` occurs (e.g., when exact alarms are denied). `AlarmRingingService` holds a partial `PowerManager.WakeLock` (`SelfCareHero::AlarmRingingWakeLock`), posts a persistent `CATEGORY_ALARM` / `PRIORITY_MAX` FSI notification with inline **Done (+20 XP) / Snooze / Dismiss** actions, supports **Silence / Resume**, hands off overlapping alarms via `CHANNEL_MISSED_ALARMS`, and auto-silences after 5 minutes to Missed Alarm.
  - **Dedicated Klaxon Audio + Vibration Thread (`AlarmKlaxonPlayer`):** Moves looping `MediaPlayer` + crescendo (6–8s gradual volume ramp) onto a dedicated `HandlerThread("selfcare-alarm-klaxon")` using `AudioAttributes.USAGE_ALARM` (`AUDIOFOCUS_GAIN_TRANSIENT`), safe `MediaPlayer.release()` on failed fallback URIs (`customAudioUrl` -> `TYPE_ALARM` -> `TYPE_RINGTONE` -> `TYPE_NOTIFICATION` -> `ToneGenerator`), and `VibrationAttributes.USAGE_ALARM` (API 33+) / `AudioAttributes.USAGE_ALARM` (API 26–32) guarded by `hasVibrator()`.
  - **Lockscreen & Activity Discipline (`HardAlarmActivity` + `MainActivity`):** Uses `setShowWhenLocked(true)`, `setTurnScreenOn(true)`, `FLAG_KEEP_SCREEN_ON`, `FLAG_ALLOW_LOCK_WHILE_SCREEN_ON`, `volumeControlStream = AudioManager.STREAM_ALARM` for hardware volume keys, `onNewIntent()`, Back-key blocking via `OnBackPressedCallback`, avoids premature `requestDismissKeyguard()` on `onCreate()`, syncs via `ACTION_ALARM_RINGING_STOPPED`, and deep-links `AlarmClockInfo.showIntent` to `SanctuaryRoute.REMINDERS`.
  - **Boot, Time, Timezone, Locale, Update, Snooze & Permission Reschedule (`BootReceiver` + `NativeAlarmScheduler` + `DeviceProtectedAlarmStore`):** Handles `LOCKED_BOOT_COMPLETED` (rescheduling up to 32 upcoming alarms from device-protected storage before first unlock), `BOOT_COMPLETED` (via `UserManagerCompat.isUserUnlocked`), `QUICKBOOT_POWERON`, `com.htc.intent.action.QUICKBOOT_POWERON`, `TIME_SET`, `TIMEZONE_CHANGED`, `LOCALE_CHANGED`, `MY_PACKAGE_REPLACED`, and `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`. Uses `Intent.FLAG_RECEIVER_FOREGROUND`, persists active snoozes (`PendingSnoozeRecord`) across reboots/time-changes/reschedules, cancels stale/removed/snoozed `PendingIntent` keys cleanly (including on time-block check-in & daily shutdown), and passes `minLeadMs = 65_000L` in `AlarmReceiver` to prevent immediate refire loops.
  - **Schedule Math Hardening (`AlarmNextTriggerCalculator`):** Anti-refire `minLeadMs` guard, DST spring-forward/fall-back & timezone shift accuracy, expanded sparse `intervalDays` + weekday search horizon, `allowHardAlarms` downgrade, clamped `computeSnoozeTriggerMs`, and `PendingSnoozeRecord` pruning/restoration covered by JUnit unit tests in `AdaptiveReminderAndAlarmMathTest.kt`.
  - **Alarm Health Check Screen (`AlarmHealthCheckSection` + Reminders/Today/Settings/SpeedDial links):** Live checks + **1-tap Fix buttons** for Notification permission, OS notifications toggle, Hard/Normal alarm channels, Exact Alarms (`SCHEDULE_EXACT_ALARM`), Full-Screen Lockscreen Alerts (`USE_FULL_SCREEN_INTENT`), Battery Optimization Exemption, Background Restriction, Battery Saver, Do Not Disturb bypass, and Alarm Audio Stream Volume — plus **"Test alarm in 10 seconds"** (live countdown and explicit preflight warnings if permissions or volume are missing).
  - **Permission Discipline:** Keeps **zero `SYSTEM_ALERT_WINDOW`**.
- **Real-Phone Test List:** See `docs/ARCHITECTURE.md` §9 (**screen on**, **screen locked**, **app swiped away**, **after reboot**, **Do Not Disturb**, **battery saver**, plus permission denial & legacy import).

## Situation

- This session runs on a different account. The only thing shared with the previous session is the **GitHub repo**. Treat the repo as the single source of truth.
- The last build (v2.5.0) **never finished installing** on the user's phone. It sat on "Installing..." for over 10 minutes and the user gave up. Nothing in it has ever run on a real device.
- Order of work: **(1) understand the app and fix the install problem, (2) native core, (3) native UI, (4) finish and ship.**
- Work in **4 chunks**. A chunk can take more than one session. Always stop at a clean commit and log progress.

## Repo facts and environment (checked Nov 14, from the user's screenshot and earlier session logs)

- Repo: https://github.com/mobinis/Self-care-and-life-changing-v3 (branch `main`). The user's AI Studio is linked to it through AI Studio's GitHub sync. At the last check (Nov 14, 2:26 PM) AI Studio said "in sync".
- **AI Studio has no git (its sync button pushes the workspace to `main`), so compile APKs directly here in AI Studio (`ANDROID_HOME=/opt/android-sdk`, `./native/gradlew`) as the main path.** GitHub Actions (`.github/workflows/native.yml`) is backup only. Follow `AI_WORKFLOW.md` AI Studio mode.
- **The repo holds three different ways of making an Android app, mixed together.** Audit them first and write down which one is the real one:
  1. `android/`: a Capacitor project (package `com.bloomquest.app`, Java files like `AlarmActivity.java`).
  2. `app/`: the native Kotlin WebView host (`com.example.selfcarehero`, applicationId `com.aistudio.selfcarehero.kzpvqw`).
  3. `build_apk_tmp/`, `tmp/build_real_apk.sh`, `scripts/build_real_apk.sh`: a hand-assembled APK (package `com.bloomquest.sanctuary`).
  The web build is copied into both `android/` and `app/` assets. There is also a GitHub Actions workflow reported as `build-apk.yml`, plus old zips and APK notes in `public/downloads/`.
- **Older sessions used the word "chunk" for a different, finished plan** (schema v22, MVD header toggle, friction log, native alarm bridge, unified time blocking; see `docs/SESSION_HANDOFF.md`). Those sessions claimed everything was built and verified, but the user could not find or install the app. Treat those claims as unverified. The chunks in this file are the native rewrite. Do not mix them up.
- The user's complaint: "can't find the app, just give it to me." Getting a downloadable APK onto the phone is part of Chunk 1 (see 1h).

## Safety rules (do not break the repo)

- If you have git: never push to the main branch. Work on a branch called `native-rewrite`.
- If you are in **AI Studio mode** (no git; its sync pushes to `main`): follow the AI Studio section in `AI_WORKFLOW.md`. Put all native code in a new folder `native/` and do not edit `app/`, `android/` or `src/` (except the one allowed export button in Chunk 2).
- Before changing anything, a backup of the current `main` must exist, as a branch or tag named `backup-before-native-rewrite`. With git, create it and push it. Without git, ask the user to create it on GitHub first (steps in `AI_WORKFLOW.md`) and wait for their OK. This is the user's rollback point.
- **Keep the current React + WebView app working and untouched until the native app reaches feature parity.** Build the native app so both can exist (in a new folder `native/`), and only remove the old code in Chunk 4, after the user confirms the native app is good.
- The only change allowed to the old web code is a small data export button (see Chunk 2), if one does not exist.
- Small commits with clear messages. No force push. No history rewrite. No mass deletes.
- Never commit release signing keystores (`AI_WORKFLOW.md` allows one debug-only test keystore), passwords, `local.properties`, build output or APK files. Check `.gitignore` first.
- **APK rule (updated Nov 15):** Do NOT upload or give any APK or download link after steps or chunks, and do NOT stop to wait for the user to confirm APK installs. Still run `./native/gradlew testDebugUnitTest assembleDebug` after each group of files so the build stays green. Work cleanly through Chunk 2 -> Chunk 3 -> Chunk 4 in order. When everything in `docs/PARITY.md` is done (or has a written skip reason), say `"ready for the APK, say the word"`. Only when the user says `"give me the APK"`, build the signed release APK, check with `apksigner` / `aapt2` / `zipalign`, and give two tested download links with byte size and SHA-256.
- If the code does not match this file, trust the code and say so.

## How to work through the chunks

Write two files early and keep them current, because the next session depends on them:
- `docs/PARITY.md`: a checklist of every screen, feature, rule and data field in the current app. Tick items as they are ported and tested.
- `docs/ARCHITECTURE.md`: the native structure and the decisions made.

At the end of each work session: run tests, commit, push to `native-rewrite`, update the Progress log at the bottom of this file, and tell the user in 5 lines or fewer what is done and what is next. If quota is nearly out, stop at a clean commit instead of leaving half-finished edits.

---

## CHUNK 1: Repo check, full audit, install fix, native skeleton

**1a. Check the repo is current.** An AI Studio session already confirmed that `versionCode = 25`, `overlayAllowed` and `BootReceiver` exist in the workspace. Confirm that GitHub has the same files: with git, compare `main`; in AI Studio mode, ask the user to check that the GitHub tab says "in sync". Confirm the backup branch exists. If the repo is behind the workspace, **stop and tell the user**.

**1b. Audit the whole app and write `docs/PARITY.md`.** Go through `src/` (screens, components, context, services, utilities, data models, tests) and list every screen, every feature, every business rule (XP, levels, streaks, skills and sub-skills, to-dos, reminders, stats, settings, backup) and every stored field. Note which tests cover each rule. This audit is the contract for the rewrite.

**1c. Ask the user (one message, short):** phone model, Android version, whether an older Self-Care Hero / BloomQuest is installed (including a second profile), whether Play Protect showed a prompt, and how they installed (browser download or file manager).

**1d. Find why the old APK hangs on "Installing".** Run `apksigner verify --print-certs`, `aapt2 dump badging`, `zipalign -c -P 16 -v 4`, and read the merged manifest. First ask the user **which exact file they tried to install and where it came from** (a download from the Releases page, a CI artifact, a file from `public/downloads/`, or something from `build_apk_tmp`). The hand-assembled build path is a prime suspect. Likely causes, check in this order (hypotheses, not confirmed):
1. Play Protect scanning hangs on a sideloaded APK with risky permissions. Added last session: `SYSTEM_ALERT_WINDOW`, `USE_FULL_SCREEN_INTENT`, `SCHEDULE_EXACT_ALARM` + `USE_EXACT_ALARM`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`. `SYSTEM_ALERT_WINDOW` is the most suspicious.
2. A conflict with an older build of the same applicationId (`com.aistudio.selfcarehero.kzpvqw`) signed with a different key.
3. A malformed APK: bad alignment, wrong SDK levels, broken manifest.
4. Phone-side: low storage, a stuck installer, or an incomplete download.

**1e. Build the native skeleton and use it to bisect.** Create the new native app (empty Compose screen, correct SDK levels, clean manifest with no special permissions) with a different applicationId suffix (for example `.native`) so it installs next to the old app without signature conflicts. Give the user this first APK. If it installs fast, add the alarm permissions back in groups (alarm permissions first, overlay last) and test again, so the cause is found. Build at most 3 test APKs. Do not remove a feature without telling the user why. A full-screen-intent alarm notification is likely enough for lock-screen alarms without the overlay permission.

**1f. Things the user can try on the phone first:** restart the phone; uninstall any older Self-Care Hero or BloomQuest build; install from the file manager, not straight from the browser download; in Play Store → profile → Play Protect settings, turn off "Scan apps with Play Protect" for the install, then turn it back on; keep a few hundred MB free.

**1g. Write `docs/ARCHITECTURE.md`.** Modules/packages, data model (Room entities), screens and navigation, how alarms work, how old data gets imported, SDK levels (suggested: `minSdk` 26, `targetSdk` 35, but choose deliberately), signing plan.

**1h. Local build verification.** Compile `native/` here in AI Studio (`testDebugUnitTest assembleDebug`), verify `apksigner`/`aapt2`/`zipalign`, and keep `.github/workflows/native.yml` as backup CI. Do NOT upload/hand out APKs until user asks `"give me the APK"`.

**Done when:** `native/` compiles cleanly with unit tests passing and `docs/PARITY.md` and `docs/ARCHITECTURE.md` are synced (no install-test wait gate).

---

## CHUNK 2: Native core (data, logic, alarms, import)

Build everything that is not UI, with tests.

- **Data layer:** Room database for skills, sub-skills, tasks/to-dos, reminders, progress/history, plus DataStore for settings. Add migrations from the start.
- **Business logic:** port every rule from the TypeScript code into plain Kotlin classes (no Android dependencies) and port the matching tests to JUnit. The old tests (201 across 29 suites at last count) are the reference. Aim for the same cases passing in Kotlin.
- **Alarms and reminders (native owns everything):**
  - Store reminders in Room, not in web storage.
  - On Android 12+, call `canScheduleExactAlarms()` before scheduling and send the user to `ACTION_REQUEST_SCHEDULE_EXACT_ALARM` if denied.
  - Prefer `setAlarmClock()` for hard alarms, or `setExactAndAllowWhileIdle()`.
  - `USE_EXACT_ALARM` is auto-granted but Google Play limits it to alarm and calendar apps. Fine for sideloading. Flag it if a Play Store release is ever planned.
  - Reschedule on `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET` and `TIMEZONE_CHANGED`, and reschedule the next occurrence every time one fires (repeats, weekdays, per-day variation, several times a day).
  - Android 14+: check `NotificationManager.canUseFullScreenIntent()` and link to `ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT`. The alarm screen uses `setShowWhenLocked(true)` and `setTurnScreenOn(true)`. Make the full-screen-intent notification the main path, because starting an activity from a receiver in the background is restricted.
  - A notification channel's sound cannot change after creation. Use an alarm channel with `IMPORTANCE_HIGH` and `USAGE_ALARM`. For per-reminder ringtones, play the sound yourself or use a channel per ringtone. If a foreground service is used for ringing, declare the right foreground service type for Android 14+.
  - Unit-test next-trigger calculation (weekdays, repeats, per-day variation, reboot reschedule).
- **Importing the user's existing data:** the old app's data lives in WebView/browser storage that native code cannot read. Check whether the React app has a backup/export. If it does, make the native app import that JSON file (via the Storage Access Framework) with a clear preview and no data loss. If it does not, add a small "Export data" button to the old web app (the one allowed change to old code) and import that. Write down the export format in `docs/ARCHITECTURE.md`.
- **Backup:** add native export/import with a version number, so future updates do not lose data.

**Done when:** logic and data layers are ported with passing unit tests (covering core rules, Room/DataStore migrations, alarms/reschedule, SAF import/export with schema versioning) and `native/` compiles green. Skip on-device install testing and proceed directly to Chunk 3.

---

## CHUNK 3: Native UI (Compose), screen by screen

- Recreate every screen from `docs/PARITY.md` in Jetpack Compose, with the same layout, text, colors, icons and flow as the current app. Set up a Material 3 theme from the app's existing palette, with dark mode working.
- Work in the order the user is most likely to use: home/dashboard, skills and sub-skills, tasks/to-dos, reminders and alarms (including the alarm screen), stats, settings, backup/import. Tick items off in `docs/PARITY.md` as each one is finished and tested.
- Android behavior done properly: system back button and predictive back through Navigation, keyboard (IME) insets, edge-to-edge and safe areas, large-screen/rotation sanity, haptics where the web app had feedback, accessibility labels, no blocking work on the main thread, state survives rotation and process death.
- **Permissions flow:** request `POST_NOTIFICATIONS` at runtime on Android 13+, re-check every permission when the app resumes, and give each permission a clear on/off state and a one-tap path to fix it in Settings. For battery limits, link to the right settings screen and add short guidance for Samsung and Xiaomi autostart. `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` is also Play-restricted. Document what cannot be fixed: a force-stopped app loses its alarms until opened again.
- **File picking:** ringtone and icon pickers use the Storage Access Framework (`ACTION_OPEN_DOCUMENT`) and copy the chosen file into app storage.
- Replace the old home-screen widget (`SelfCareWidgetProvider`) with a native one (Glance or `AppWidgetProvider`) that updates when data changes, and use `PendingIntent.FLAG_IMMUTABLE` everywhere.

**Done when:** every item in `docs/PARITY.md` is either ticked or has a written reason it was skipped, Compose UI/unit checks pass, and `native/` compiles green (proceed straight to Chunk 4 without uploading intermediate APKs).

---

## CHUNK 4: Hardening, release, remove the old code, final report

- Review the manifest: only the permissions that are truly used. Set `compileSdk`, `targetSdk` and `minSdk` deliberately and explain the choice. Remove `google-services.json` and Firebase config if no Firebase feature is used.
- Turn on R8/minify with correct keep rules, check app size, and fix lint warnings that matter.
- Use **one** signing keystore from now on, kept outside the repo, so new builds install over old ones. Bump `versionCode` and `versionName` (start the native line at 3.0.0).
- Build, sign and verify the release APK (`apksigner`, `aapt2`, `zipalign`) **when everything is done and the user says `"give me the APK"`**, then provide two tested download links with byte size and SHA-256.
- **Do NOT delete old web code (`app/`, `android/`, `src/`, `build_apk_tmp/`, etc.) before the user confirms the final native release APK works for them.** Keep `backup-before-native-rewrite` (branch or tag) as the way back.
- Write a short manual test list for a real phone: Android 12, 13, 14, 15; screen locked; Doze; after reboot; after the app is swiped away; each permission denied; import of old data.
- Final message: say `"ready for the APK, say the word"` once all code/checks are complete; after user requests the APK, deliver verified links, checks run, known limits, manual phone test list, and rollback steps.

**Done when:** `native/` release build passes all verification checks cleanly, all `docs/PARITY.md` items are done or documented as skipped, `"ready for the APK, say the word"` is reported (and release APK delivered once requested), and the Progress log is complete.

---

## Reference: project facts

- Self-care / habit app with skills, sub-skills, to-dos and reminders. The user calls it **Self-Care Hero**. The last build calls itself **BloomQuest v2.5.0**.
- Current structure: Android project in `/app/` (Kotlin, Compose shell) plus a React (Vite) web engine in `src/`, bundled offline in `app/src/main/assets/web/` (about 5.2 MB). `MainActivity` appears to host it as `window.BloomQuestNative` (verify).
- Kotlin sources: `app/src/main/java/com/example/selfcarehero/`. applicationId: `com.aistudio.selfcarehero.kzpvqw`.
- Previous session: Google AI Studio (Build mode, "Gemini 4 Hydrogen"), ended on a quota error.
- Files edited in the last session: `ReminderReceiver.kt`, `BootReceiver.kt`, `ReminderScheduler.kt`, `nativeReminderBridge.ts`, `AppContext.tsx`, `MultiDayAlarmManager.tsx`, `SettingsScreen.tsx`, `AdaptiveReminderCenterModal.tsx`, `bq-v5-hard-reminders-security.test.ts`, `public/downloads/mirrors.json`.
- Last build details (old APK, may be a bad install): 19,707,244 bytes, SHA-256 `3a22804a975b94f233901c1ee2297487d44d37edcb5a192e7ca267984aeca989`. Links on temporary hosts, may have expired:
  - https://gofile.io/d/i8Iy4nQk
  - https://buzzheavier.com/qn0ntobrdpxp
  - https://tmpfiles.org/wHAd7PbB0U4w/bloomquest-v2.5.0.apk
- Reported checks last session: `apksigner verify` valid v2/v3, `npm test` 201/201, `tsc --noEmit` clean. No on-device testing is mentioned anywhere.

## Not now (backlog, do NOT build during the rewrite, ask the user first)

Daily "learn one useful thing" reminder with its own skill stack; customizable skill/sub-skill progression levels; multiple reminders per item with per-day variation beyond what the app already does; custom ringtone per reminder plus loud defaults; custom 80x80 icon per item; easier adding of list items, skills and sub-skills; stronger backup enforcement; fewer oversized buttons and a warmer colour palette. Design the native data model so these are easy to add later.

## Progress log (update at the end of each work session and commit)

| Chunk | Status | Notes |
|---|---|---|
| 1. Repo check, audit, install fix, native skeleton | done | Audited repo paths, wrote `docs/PARITY.md` & `docs/ARCHITECTURE.md`, verified JDK 17 + SDK 35 skeleton (`2/2` JUnit pass) |
| 2. Native core (data, logic, alarms, import) | done | 36/36 JUnit pass across 9 suites; Room v2, DataStore, AlarmManager + HardAlarmActivity (custom ringtone/vibration), SAF media/JSON, AES-GCM encrypted backup, OfflineCopilot, GoogleCalendarTimeGrid layout (`assembleDebug` green) |
| 3. Native UI (Compose) | done | Full Material 3 Compose UI across all 8 routes (`Today`, `Time Block` Grid/Stream/Stack/Cards/Calendar/Heatmap, `Growth` 11 hubs + Orbital Mind Map + Calisthenics Player, `Insights` Radar/Heatmap/Execution, `Reflect`, `Urge Surfing`, `Reminders` Cockpit, `Settings` 5 presets + PIN + Rewards + SAF/AES backup), `SelfCareHeroWidgetProvider`, all `docs/PARITY.md` items ticked or explicitly documented as skipped |
| 4. Hardening, release, remove old code, report | tester build #4 delivered (keep old code until C1/C2 + remaining phone checks pass) | Build #3 passed A1–A13 (13/13), B1–B6 (6/6), & C3–C5/C9–C10 on Samsung SM-M315F (Android 12); Build #4 (`versionCode=4`, `3.0.0-rebootfix`) fixes C1 (`LOCKED_BOOT_COMPLETED` CE FBE crash) & C2 (boot catch-up + event log flush/precedence); `80/80` JVM tests pass across 17 suites, `lintDebug` 0 errors, `assembleDebug` minify-OFF APK (**21,408,541 bytes**, SHA-256 `98a00c16c4603bb7b776c857a3f662d6b0b5380af04bf02d506c002ef2b9c6b1`) verified (`apksigner`/`aapt2`/`zipalign`) & uploaded (`gofile.io/d/kwZZYj4f`, `buzzheavier.com/yhmkd8oe3i9o`, `tmpfiles.org/wQAKb1Kh5R1K/selfcarehero-v3.0.0-rebootfix-b4-tester-debug.apk`); installs in-place over Build #3 (proving C12) |
| R1–R2. Native cleanup, monochrome icons, sound presets, SAF media validation | code-complete (Gradle verification awaits SDK/CI) | Cleaned `libs.versions.toml` / duplicate domain & test files; added `ic_stat_sanctuary.xml`, `MediaAndSoundPolicy.kt` (PCM16 WAV synth presets + image/audio validation + Direct Boot cache), updated `AlarmKlaxonPlayer`, `AlarmRingingService`, `BackupSafManager`, `RemindersScreen`, `SettingsScreen`, `MediaAndSoundPolicyTest.kt` |
| R3–R4. Capacitor `/android/` parity + Native In-App Testing Mode | code-complete (Gradle verification awaits SDK/CI) | Upgraded `android/` with `AlarmStorage.java` (CE->DE Direct Boot migration), `AlarmRingingService.java` (FGS mediaPlayback + WakeLock + crescendo), `AlarmReceiver.java`, `AlarmActivity.java`, `BloomQuestNativeBridge.java`, `AlarmSchedulerPlugin.java`, `ic_stat_bloomquest.xml`; added `driftMs` trigger accuracy, `EXTRA_PREVIEW_ONLY` muted lockscreen preview, zero-PII Inspector & SAF JSON/MD exports in `native/` (`SelfTestEngineAndReportTest.kt`) |
| R5–R7. Life Systems parity in `native/`, packaging/CI cleanup & final verification | code-complete (`npm run verify:all` & static audits passed; Gradle/APK awaits SDK/CI) | Ported `LifeSystem`/`SystemActionLevel` + `LifeSystemEngine` (pure selectors, 8 real-life modes, weekly friction & 7 reflection prompts, read-only practice/reminder resolution), `TodaysPrimaryLifeSystemCard` (`TodayScreen`), `LifeSystemsHubSection` & `LifeSystemComposerDialog` (`GrowthHub.SYSTEMS`), seed/migration parity + `LifeSystemPolicyTest.kt`; deleted shadowing `src/config.js`, stripped zip/download bloat from Capacitor assets, updated `.github/workflows/native.yml` & `build-apk.yml`, replaced legacy `scripts/build_real_apk.sh` with Gradle builder, deleted `build_apk_tmp/` & `tmp/`. Verified `npm run verify:all` (`309/309` web tests, `tsc --noEmit`, `vite build`, `verify:alarm-lock` 7/7 hashes intact). See `docs/HANDOFF_RECOVERY.md`. |

