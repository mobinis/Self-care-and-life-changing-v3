# ANDROID_PLAYBOOK.md: step by step, with options, sources to borrow from, and what to change

Save this file as `docs/ANDROID_PLAYBOOK.md` in the repo. It is the detailed "how" behind the hardening work in `HANDOFF.md`. Follow `AI_WORKFLOW.md` for how to work (small steps, green build, Sync, session log, no APK until the user says).

## How to use this playbook

For each step below you get: **Goal**, **Options** (with the pick we recommend), **Borrow / inspiration**, **Change here** (files in `native/`, find the closest equivalent if a name differs), and **Done when**.

- Where options are listed, take the recommended one unless you find a real reason not to. Write your choice and reason in `docs/HARDENING.md`.
- `docs/HARDENING.md` is the scoreboard: one line per step with a status: `done+tested`, `done, needs phone test`, or `skipped (reason)`.
- No fake code, no placeholders, no layers you cannot test or explain. Anything that only a real phone can prove is `needs phone test`.
- Check the current Android documentation (developer.android.com) before relying on any API detail in this file. Android changes every year. If you have no network, say so and mark the item `verify`.
- Do not edit `app/`, `android/` or `src/`.

### License rules for borrowing code

| License | What you may do |
|---|---|
| Apache-2.0, MIT, BSD | Copy or adapt the code. Keep the license header and add the project to `THIRD_PARTY_NOTICES.md`. |
| GPL, AGPL | **Study only.** Read it, learn the approach, write our own version. Copy nothing unless the user says OK in writing. |
| Unknown or no license | Study only. |

Confirm each license in the repo before copying. The licenses listed in Part 8 are what we believe, not guaranteed.

---

## Part 1: Install, distribution and signing (decide these first)

### Step 1.1: Know the new Android install rules
- **Goal:** the app installs on the user's phone without surprises.
- **What changed:** Google is rolling out "developer verification". Apps installed on certified Android devices must come from a registered developer. Enforcement started Sept 30, 2026 in Brazil, Indonesia, Singapore and Thailand, with a global rollout planned for 2027. Unverified apps can still be installed through an "advanced flow" or ADB. Students, hobbyists and personal-use developers can register a **limited distribution** account with no identity check. Read the current rules at developer.android.com/developer-verification/guides.
- **Options:**
  - A (recommended): register a limited-distribution account in the Android Developer Console, and register the app's package name and signing key. The **user** does the registration. The AI writes the exact tap-by-tap steps and never asks for identity documents in chat.
  - B: use the phone's advanced sideloading flow (it adds a waiting period and warnings).
  - C: ADB install from a computer (user has no computer, so not practical).
  - D: Google Play internal testing (needs a paid developer account; later, only if wanted).
- **Done when:** the user knows which option applies to their phone and country, and the steps are written in the docs.

### Step 1.2: Pick the final applicationId now
- **Why:** the current id (`com.aistudio.selfcarehero.kzpvqw.native`) looks like a placeholder. The id and signing key are what registration and updates are tied to. Changing them later means uninstalling the app, which deletes its data.
- **Options:** keep the current id (works, ugly), or choose a clean permanent id with the user (for example one based on the app name). Recommended: choose a clean id **before the first real install**, ask the user once.
- **Change here:** `native/app/build.gradle.kts` (`applicationId`, `namespace`), manifest, and any hard-coded package strings. Keep the Kotlin source package as it is unless a rename is clean and fully tested.

### Step 1.3: One real release key
- **Goal:** every APK the user installs for real is signed with the same key, so updates install over the old app.
- **Options:** (A, recommended) the user creates a release keystore, keeps it and its password, and never shares it in chat. The AI writes the steps and the Gradle setup that reads the key from a local file or environment. (B) keep the `debug-only.keystore` for throwaway test builds only. Never use it for the user's real app.
- **Important:** switching keys later forces an uninstall. Make the **backup export** (Part 3) work first.
- **Done when:** release builds sign with the release key, `apksigner verify` passes, the key fingerprint is recorded in the docs (fingerprint only, never the key).

### Step 1.4: targetSdk and compileSdk
- **Facts:** Google Play now requires new apps and updates to target Android 16 (API level 36). The app is sideloaded, so Play's rule does not force us, but a top app follows it.
- **Options:** (A, recommended) move `compileSdk` and `targetSdk` to 36, read the Android 16 behavior-changes page, and fix what breaks (back handling, edge-to-edge, foreground services, alarms). (B) stay on 35 and write down why. Keep `minSdk` 26 unless a reason is found.
- **Also:** check whether a newer Android version than 16 is out, and read its behavior changes.
- **Done when:** the app builds, all tests pass, lint is clean at the chosen target, and the behavior changes that touch alarms, foreground services and back are listed in `HARDENING.md`.

---

## Part 2: Alarm and reminder engine (the most important part)

Reference apps: Android's own **DeskClock** (Apache-2.0, safe to copy with credit) for structure and states, and **Fossify Clock** (GPL-3.0, study only) for how a modern, actively maintained app handles recent Android rules. Also read: developer.android.com pages "Schedule alarms", "Direct Boot", "Foreground service types", and "Behavior changes".

### Step 2.1: The scheduling call
- **Goal:** alarms fire on time, including in Doze and with the screen off.
- **Options:**
  - A (recommended for hard alarms): `AlarmManager.setAlarmClock()`. It is what stock clock apps use, it is treated as a user-visible alarm and shows the alarm icon.
  - B (for soft reminders): `setExactAndAllowWhileIdle()`. Works, but is throttled in deep Doze.
  - C: inexact alarms or WorkManager for gentle nudges that can be late. Never for real alarms.
- **Borrow / inspiration:** DeskClock's alarm scheduling and its "alarm instance" idea.
- **Change here:** `NativeAlarmScheduler.kt`. Route by type: hard alarm → A, reminder → B (or A if the user marks it "treat as alarm"), nudge → C.
- **Done when:** a unit test proves each type uses the right call (use a fake scheduler interface), and the next-trigger math is tested for weekdays, repeats, month ends, leap day, DST gaps and overlaps, and time zone changes.

### Step 2.2: Persisted alarm state machine
- **Goal:** one source of truth for what each alarm is doing, surviving reboots and crashes.
- **Idea:** store each upcoming occurrence as an "instance" with a state, for example: scheduled → ringing → snoozed → dismissed or missed. DeskClock uses the same idea (instances with states such as fired, snoozed, missed, dismissed).
- **Options:** (A, recommended) a Room table `alarm_instances` with state, planned time, snooze-until, created and updated times. (B) derive everything from settings every time (simpler, but loses snooze and missed state across reboots).
- **Change here:** `data/Entities.kt`, `SanctuaryDao.kt`, `AppDatabase.kt` (add a migration with a test), `NativeAlarmScheduler.kt`, `AlarmReceiver.kt`.
- **Done when:** state transitions are unit-tested, including "reboot while snoozed" and "two alarms at the same minute".

### Step 2.3: Ringing: service, notification, screen
- **Goal:** the alarm rings loudly and visibly, even on a locked phone, and always can be stopped.
- **Options:**
  - A (recommended, the DeskClock and Fossify pattern): a foreground service plays sound and vibration, shows a high-priority full-screen notification, and opens the alarm screen over the lock screen.
  - B: an activity only. Fails when the phone is locked or Android blocks background starts.
  - C: a plain notification only. Easy to miss.
- **Details to get right:**
  - Foreground service with the **correct type** declared (Android 14 and up), and the matching permission. Check the docs for which type fits. Do not start it from a boot receiver (Android 15 limits some types there). The boot receiver only reschedules.
  - If Android refuses to start the service, fall back to a full-screen notification with sound (this fallback was already added once; keep it and test it).
  - Audio: alarm usage attributes (alarm stream), audio focus, a default alarm sound if the chosen sound is missing or fails, a last-resort beep, volume ramp, and respect the alarm stream volume.
  - Vibration pattern with a `hasVibrator()` guard.
  - Wake lock **with a timeout**, released in `finally`.
  - Ring timeout (for example 10 minutes) → state becomes missed, sound stops, notification stays.
  - Phone calls and other alarms: handle audio focus loss and overlapping alarms.
  - Dismiss, snooze (persisted), and a way to stop that works even if the activity crashed (notification action and service stop).
  - Notification channels: separate ones for Alarm (high importance, alarm category), Reminder, and Missed. Recreate a channel if the user deleted it. Remember a channel's sound cannot be changed after creation.
- **Change here:** `AlarmRingingService.kt`, `AlarmKlaxonPlayer.kt`, `HardAlarmActivity.kt`, `AlarmChannelManager.kt`, `AlarmReceiver.kt`.
- **Done when:** unit tests cover state and timeout logic, and the phone test list (Step 2.9) is written for the rest.

### Step 2.4: Receivers: reboot, time, update, permission changes
- **Goal:** alarms survive everything that makes Android forget them.
- **Facts:** Android clears all alarms on reboot, and app update. Time and timezone changes can shift them.
- **Do:** register receivers for boot, locked boot, time set, timezone changed, app updated, and exact-alarm permission state changed. All of them only **reschedule**, quickly, then finish.
- **Direct boot (important):** after a reboot, before the user first unlocks the phone, normal app storage is locked. To ring in that window, mark the boot receiver, alarm receiver, ringing service and alarm activity as direct-boot aware, and keep a small copy of the next alarms in **device-protected storage** (for example a small file or SharedPreferences created with the device-protected context). Options: (A, recommended) a small JSON of the next N alarms in device-protected storage, rebuilt whenever alarms change; (B) a second small Room database in device-protected storage (heavier); (C) skip it and document that alarms wait for first unlock (not acceptable for an alarm app).
- **Change here:** `BootReceiver.kt`, the manifest, a new `DeviceProtectedAlarmStore.kt`.
- **Done when:** unit tests cover the store, and "reboot before unlock" is on the phone test list.

### Step 2.5: Permissions flow
- **Goal:** every permission has a clear state and a one-tap fix.
- **Items:**
  - **Exact alarms.** Options: (A, recommended for this personal app) declare `USE_EXACT_ALARM` (granted automatically, cannot be revoked; Google Play limits it to alarm and calendar apps, which matters only if the app is ever published there). (B) `SCHEDULE_EXACT_ALARM` plus a screen to enable it (user can revoke it). Either way, call `canScheduleExactAlarms()` before scheduling and show the state.
  - **Notifications** (Android 13 and up): runtime request, explain why, re-check on every resume.
  - **Full-screen notifications** (Android 14 and up): can be turned off by the user; check `canUseFullScreenIntent()` and link to the settings page.
  - **Battery optimization.** Options: (A, recommended) show the status (`isIgnoringBatteryOptimizations`) and a guide plus a button that opens the right settings page; (B) also ask for the exemption (sideload only, Google Play restricts it); (C) OEM-specific auto-start intents (fragile, never rely on them).
  - **No** `SYSTEM_ALERT_WINDOW`.
- **Change here:** `MainActivity.kt`, `ui/screens/AlarmHealthCheckSection.kt`, `SanctuaryViewModel.kt`.

### Step 2.6: Watchdog and missed-alarm detection (belt and suspenders)
- **Goal:** if everything above somehow fails, the app notices and recovers.
- **Do:**
  1. On every app open: compare stored alarms with what is scheduled (`AlarmManager.getNextAlarmClock()` and our own bookkeeping) and reschedule anything missing.
  2. A periodic WorkManager job (15 minutes is the minimum) does the same check in the background.
  3. Missed-alarm detection: if an instance was due and never reached "ringing", show a "Missed alarm" notification at the next chance and mark it missed.
- **Limit to document:** if the user force-stops the app, Android cancels its alarms and nothing can run until the app is opened again.
- **Change here:** new `AlarmWatchdogWorker.kt`, `NativeAlarmScheduler.kt`.

### Step 2.7: Phone settings that kill alarms
- **Goal:** help the user fix battery limits that vary by brand.
- **Do:** an in-app guide screen with short, brand-specific steps (Samsung, Xiaomi, Oppo/Realme, Vivo, Huawei, OnePlus, Pixel). Use dontkillmyapp.com as a read-only source for the wording. Also mention unused-app restrictions (Android can pause apps that are not opened for months), and Do Not Disturb (alarms are normally allowed, plain reminders may be silenced; offer "treat this reminder as an alarm").
- **Done when:** the guide screen exists and is linked from the Alarm health check.

### Step 2.8: Alarm health check and event log
- **Alarm health check screen:** shows each requirement as green or red with a fix button: exact alarms, notifications, full-screen notifications, battery optimization, alarm channel on and not muted, alarm volume, Do Not Disturb status, "last alarm result". Has a **Test alarm in 10 seconds** button that goes through the real path, and warns before it fires if something is red.
- **Event log:** a Room table `alarm_events` (time, alarm id, event: scheduled, rescheduled, fired, ringing started, snoozed, dismissed, missed, error with message). Keep the latest 2,000 rows. A "Copy log" button puts it on the clipboard so the user can send it to the AI. No personal text in the log.
- **Why:** this lets the user report exactly what failed without a computer.

### Step 2.9: Tests and the phone test list
- **Unit tests (must exist):** next-trigger math, DST, state machine, snooze persistence, store, watchdog logic, channel/permission decision logic.
- **Optional:** Robolectric tests for receivers if it works in this environment.
- **Phone test list (write into `docs/`):** 1) test alarm, screen on; 2) screen locked; 3) app swiped away; 4) after reboot, before unlock; 5) after reboot, after unlock; 6) Do Not Disturb on; 7) battery saver on; 8) two alarms in the same minute; 9) change time zone; 10) change the clock; 11) notifications off; 12) exact alarm permission off; 13) airplane mode; 14) phone call during an alarm.

---

## Part 3: Data safety

### Step 3.1: Backup and restore
- **Goal:** the user can never lose their data, even when changing keys, phones or accounts.
- **Do:** versioned export (JSON in a zip) through the Storage Access Framework, **encrypted** with AES-256-GCM. Derive the key from a password with PBKDF2-HMAC-SHA256 and a high iteration count (current OWASP guidance is several hundred thousand; check the number), a random salt and a random nonce stored in the file header. Authenticated encryption means tampered files are rejected.
- **Import safety:** check the size limit, the schema version, and the structure before touching the database. Import inside one database transaction. Never crash on a bad file. Offer a preview and a restore-point of the current data first.
- **Options for the crypto code:** (A, recommended) JCA with `AES/GCM/NoPadding` and `PBKDF2WithHmacSHA256`, wrapped in one small tested class; (B) Google Tink (Apache-2.0) for AEAD primitives if it fits.
- **Change here:** `importexport/BackupSafManager.kt`, `domain/PinSecurityAndBackupEngine.kt`.
- **Done when:** round-trip, wrong-password, tampered-file and truncated-file tests pass.

### Step 3.2: Database safety
- Room schema export on, a migration test for every version bump, write operations atomic, no work on the main thread, state restored after process death.
- **Auto-backup rules (`backup_rules.xml`, `data_extraction_rules.xml`):** decide deliberately. Options: (A, recommended) exclude the database and device-protected alarm store from automatic cloud backup, and rely on the encrypted export; (B) include everything (simple, but data leaves the phone unencrypted by our code).

### Step 3.3: Local-at-rest protection
- **Options:** (A, recommended) rely on Android's built-in file-based encryption, plus field-level AEAD (Android Keystore key) for the most private text such as journal notes; (B) encrypt the whole database with SQLCipher (stronger, but adds size, build complexity and a license to check); (C) nothing extra (not recommended for journal-type data).
- Do not claim protection against a rooted or compromised phone.

### Step 3.4: Multi-device sync (later, only if the user asks)
No own server. Options: end-to-end encrypted backup file placed in a folder the user already syncs (through the Storage Access Framework), or the Google Drive app-data folder with an encrypted blob. Write the design in `docs/ARCHITECTURE.md` first. Do not build it during hardening.

---

## Part 4: Security layers (map to OWASP MASVS)

Use the OWASP MASVS (Mobile Application Security Verification Standard) categories as the checklist: storage, crypto, auth, network, platform, code quality, resilience, privacy. Aim for L1, plus the L2 items that make sense for a personal offline app. Record each item's status in `HARDENING.md`.

| Area | What to do |
|---|---|
| Components | Every activity, service, receiver and provider is `exported="false"` unless it must be reachable. Receivers that must be exported (boot, time) check the incoming action. |
| Intents | `PendingIntent` is immutable unless mutability is needed. Validate any data that arrives in an intent. |
| Network | The app should need no network. If it declares `INTERNET`, justify it. Add a network security config with cleartext traffic off. |
| App lock | Optional PIN or biometric lock using BiometricPrompt (AndroidX). PIN stored only as a salted slow hash, never plain. Rate-limit wrong attempts. |
| Screens | `FLAG_SECURE` on the lock and PIN screens. Hide content in the recents screen if the lock is on. |
| Logging | No personal data in logs. Debug logs off in release. |
| Build | R8 minify on, keep rules tested, debuggable off in release, no secrets in the code or in git, only needed permissions. |
| Dependencies | Pin versions in the version catalog. Check for known vulnerabilities (for example with Google's OSV-Scanner or OWASP dependency-check if they run offline). Update anything flagged. |
| Backups | See Part 3. |
| Resilience | Do not add root detection or fake anti-tamper. It gives false confidence for a personal app. |

---

## Part 5: Android version compatibility

Check each row against the current official docs. Test mentally or with unit tests where possible, and list the rest as `needs phone test`.

| Android | Things that matter for this app |
|---|---|
| 8 (26) | Notification channels required. Background service limits. A foreground service must call `startForeground` quickly. |
| 9 (28) | Foreground service permission needed. |
| 10 (29) | Background activity launches are restricted, so use the full-screen notification path. |
| 11 (30) | Unused-app hibernation (permissions removed, alarms possibly cancelled). Package visibility rules. |
| 12 (31) | `PendingIntent` mutability flags required. Exact alarm permission appears. Starting foreground services from the background is restricted (alarm receivers have an exemption). Notification trampolines blocked. |
| 13 (33) | `POST_NOTIFICATIONS` runtime permission. `USE_EXACT_ALARM` exists. |
| 14 (34) | Foreground service types required. Exact alarm permission is off by default for new installs that need it. Full-screen notification permission can be revoked. |
| 15 (35) | Edge-to-edge enforced. Boot receivers cannot start some foreground service types. Some foreground service types have time limits. |
| 16 (36) | Play's target. Read the behavior-changes page: back handling (use the AndroidX back callback, predictive back), edge-to-edge, foreground services, alarms. |
| Newer | Check whether a newer Android is out and read its changes. |

---

## Part 6: UI compatibility and accessibility

- Predictive back and system back through Navigation or `OnBackPressedCallback`. No old `onBackPressed` overrides.
- Edge-to-edge with proper insets (status bar, navigation bar, keyboard, display cutouts).
- Phones, foldables, tablets, landscape, split screen: layouts adapt (window size classes).
- Font scaling up to 200% without clipped text, display size changes, dark mode and light mode.
- TalkBack: every control has a content description, a logical focus order, 48dp touch targets, enough colour contrast, nothing relies on colour alone.
- Right-to-left layouts and long translations do not break screens.
- State survives rotation, process death and low memory (`rememberSaveable`, ViewModel `SavedStateHandle`).
- No blocking work on the main thread. Enable StrictMode in debug builds and fix what it reports.

---

## Part 7: Quality gate and tools

- `lintDebug` with 0 errors. Fix real warnings, record the ones you accept and why.
- Add **detekt** and **ktlint** if they run offline here. Fix real findings only.
- Debug-only **LeakCanary** for memory leaks, if it fits.
- **Paparazzi** (Cash App, renders Compose screens to PNG on a computer, no phone needed): try it. If it works, produce screenshots of the main screens so the user can see them without an APK. If it does not work in this environment, say so.
- Remove dead code and unused dependencies. Keep the APK small.
- Update `docs/ARCHITECTURE.md`, `docs/PARITY.md`, `docs/HARDENING.md`, and write the session log.

---

## Part 8: Where to borrow from (with licenses we believe, confirm before copying)

| Source | License (confirm) | Use it for | How |
|---|---|---|---|
| AOSP DeskClock (android.googlesource.com/platform/packages/apps/DeskClock) | Apache-2.0 | Alarm instance states, scheduling, ringing service, notifications | Copy or adapt with credit |
| Fossify Clock (github.com/FossifyOrg/Clock) | GPL-3.0 | How a maintained app handles current Android rules | Study only |
| Now in Android (github.com/android/nowinandroid) | Apache-2.0 | App architecture, Compose, Room, DataStore, WorkManager structure | Copy or adapt with credit |
| Android architecture samples and Compose samples (github.com/android) | Apache-2.0 | Patterns, testing setup | Copy or adapt with credit |
| Tasks.org, Etar Calendar | GPL (believed) | Reminder and notification edge cases | Study only |
| Aegis Authenticator, Bitwarden Android | GPL (believed) | Encrypted vault and backup design, biometric lock | Study only |
| Signal-Android | AGPL (believed) | App lock and secure storage ideas | Study only |
| AndroidX Room, WorkManager, DataStore, Biometric | Apache-2.0 | Core libraries, use them instead of writing our own | Use as dependencies |
| Google Tink | Apache-2.0 | AEAD encryption primitives | Optional dependency |
| SQLCipher | BSD-style (confirm) | Encrypted database | Optional, see Step 3.3 |
| OWASP MASVS and MASTG | CC (documentation) | Security checklist | Follow |
| developer.android.com docs | Documentation | Rules and API details | Read before coding |
| dontkillmyapp.com | Website | OEM battery wording | Read-only reference |

---

## Part 9: Order of work and definition of done

1. Part 1 decisions (write them down, ask the user only what only they can answer: the application id and registration).
2. Part 2 steps 2.1 to 2.9, in order. Green build after each.
3. Part 3.
4. Part 4.
5. Parts 5 and 6.
6. Part 7, then write "ready for the APK" and wait for the user to ask.

**Done when:** every step has a line in `docs/HARDENING.md` with an honest status, all unit tests pass, lint has 0 errors, nothing in `native/` is a placeholder or stub, the phone test list exists, `THIRD_PARTY_NOTICES.md` credits everything copied, and the user has been told in plain English what could only be proven on a real phone.
