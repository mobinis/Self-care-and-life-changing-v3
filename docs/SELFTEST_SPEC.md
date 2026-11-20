# SELFTEST_SPEC.md — Device Self-Test & Checklist Specification

Created: 2026-11-19  
Target UI Location: `Settings -> Device self-test & checklist` (sub-tab `"selftest"`)  
Core Guarantee: **Never fake a pass.** Any check that cannot run reports `COULD NOT RUN` with the concrete reason. Never touch or mutate real user data, user PINs, or real alarms; all temporary probes use `__selftest_*` prefixes and are cleaned up in `finally`.

---

## A) Automatic Checks (`Run all automatic tests`)

Statuses: `PASS`, `FAIL`, `NEEDS ATTENTION`, `COULD NOT RUN` (plus `NOT RUN` before execution).  
Each item renders a concise 1-line technical reason and a 1-tap `Fix` action button where remediation exists.

1. **App and device info** (`A01_APP_DEVICE_INFO`)
   - Captures version name, build number (`versionCode`), Android version & API SDK, manufacturer/model, time zone ID + offset, and active locale.
2. **Database (Room v4)** (`A02_DATABASE`)
   - Writes, reads back, verifies, and deletes a tagged `alarm_instances` probe row (`instanceId = "__selftest_probe_row__"`). Reports Room schema version (`AppDatabase.VERSION = 4`). Cleans up in `finally`.
3. **Settings storage (DataStore)** (`A03_DATASTORE`)
   - Writes a fresh token to key `__selftest_probe_token`, reads it back to confirm equality, and removes the key in `finally`. Never modifies real preferences.
4. **Encrypted backup round trip (in memory)** (`A04_ENCRYPTED_BACKUP`)
   - Runs `EncryptedBackupCodec.encryptBackupArchive(...)` and `decryptBackupArchive(...)` completely in memory (0 file writes, synthetic copy, never touches user backups or DB): verifies decrypted inventory matches, verifies wrong passphrase is rejected, and verifies single-byte ciphertext tamper is rejected by AES-GCM authentication. Note: Uses fast PBKDF2 work factor or standard work factor off-UI on `Dispatchers.Default`.
5. **PIN hash and verify round trip** (`A05_PIN_ROUNDTRIP`)
   - Hashes synthetic PIN `"7391"` via `PinSecurity.hashPin(...)` and checks `verifyPin("7391", hash) == true`, `verifyPin("0000", hash) == false`, and `verifyPin("7391", "malformed") == false`. Never reads or modifies real `PIN_HASH` or lockout counters.
6. **Alarm time math on device** (`A06_ALARM_MATH`)
   - Executes real on-device unit verification of `AlarmNextTriggerCalculator` across weekday wrapping, month-end/leap-day rollover, DST spring-forward/fall-back, and timezone shifts. Fails immediately if any case computes the wrong epoch.
7. **Real scheduling (1-hour end-to-end probe)** (`A07_REAL_SCHEDULING`)
   - Schedules a temporary hard test alarm (`uniqueKey = "__selftest_sched_1h"`) 1 hour ahead through `NativeAlarmScheduler` + inserts a temporary Room `alarm_instances` row and `DeviceProtectedAlarmStore` entry. Confirms:
     1) `PendingIntent.getBroadcast(..., FLAG_NO_CREATE)` exists in `AlarmManager`.
     2) `AlarmManager.getNextAlarmClock()` shows the probe timestamp (within ±5s), or if an earlier legitimate alarm masks `getNextAlarmClock()`, honestly reports `NEEDS ATTENTION` (never faking a `PASS`).
     3) Room row & `DeviceProtectedAlarmStore` snapshot contain `__selftest_sched_1h`.
   - Always cancels PendingIntent, removes Room row, and removes Direct Boot snapshot copy in `finally`.
8. **Permissions & OS settings** (`A08_PERMISSIONS_SETTINGS`)
   - Evaluates exact alarms (`canScheduleExactAlarms()`), `POST_NOTIFICATIONS` + system notifications toggle, `canUseFullScreenIntent()`, existence + non-muted importance (`>= HIGH`) of `selfcare_hard_alarms_v2` / `selfcare_normal_reminders_v1` / `selfcare_missed_alarms_v1`, battery optimization exemption, Do Not Disturb interruption filter (with hard-channel DND bypass check), and `STREAM_ALARM > 0`. Provides exact Settings Fix buttons (`EXACT_ALARM_SETTINGS`, `FULL_SCREEN_INTENT_SETTINGS`, `NOTIFICATION_SETTINGS`, `CHANNEL_SETTINGS`, `BATTERY_OPTIMIZATION_SETTINGS`, `SOUND_SETTINGS`).
9. **Watchdog WorkManager job** (`A09_WATCHDOG`)
   - Queries `WorkManager.getInstance(context).getWorkInfosForUniqueWork("selfcare_alarm_watchdog_15m")`: passes only if a work entry exists in `ENQUEUED` or `RUNNING` state; `Fix` button triggers `AlarmWatchdogWorker.ensureScheduled(context)` + recheck.
10. **Receivers & Direct Boot flags** (`A10_RECEIVERS_DIRECT_BOOT`)
    - Queries `PackageManager` (`PackageManager.GET_RECEIVERS` / `MATCH_DISABLED_COMPONENTS`) and `queryBroadcastReceivers` across:
      - `LOCKED_BOOT_COMPLETED`, `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED` targeting `BootReceiver`
      - `directBootAware` flag (`ApplicationInfo` / `ComponentInfo` / `flags` / `directBootAware` API or `splitMetaData` -> specifically `ComponentInfo.directBootAware` or API reflection/flag `0x00080000` `FLAG_DIRECT_BOOT_AWARE`) verified on `BootReceiver`, `AlarmReceiver`, `AlarmRingingService`, and `HardAlarmActivity`.
11. **Default alarm sound resolves & prepares** (`A11_DEFAULT_SOUND`)
    - Resolves `RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)` (fallback `TYPE_RINGTONE`), prepares a silent `MediaPlayer` with `AudioAttributes.USAGE_ALARM` (without starting playback), confirms non-zero duration / valid preparation, and releases in `finally`. Reports `COULD NOT RUN` or `FAIL` with reason if null or prepare throws.
12. **Alarm event log writable** (`A12_EVENT_LOG`)
    - Inserts a tagged row (`alarmId = "__selftest_log_probe"`) into `alarm_events`, queries recent rows to confirm persistence, and deletes `__selftest_log_probe` in `finally`.
13. **Free storage & app file write probe** (`A13_STORAGE`)
    - Inspects `context.filesDir.usableSpace` (fails/warns if `< 50 MiB`), writes a temporary 1 KB probe file inside `context.filesDir`, reads back and compares bytes, and deletes it in `finally`.

---

## B) Guided Live Tests (Interactive Yes / No / Skip)

App drives real device hardware/OS triggers; user answers `Yes` / `No` / `Skip` per question, saved persistently to DataStore:

1. **B1 — Ring test, screen on (+10s hard alarm)**
   - Sub-questions (each Yes/No/Skip):
     - Did it ring loudly?
     - Did the alarm screen show?
     - Does Dismiss work?
     - Does Snooze work?
2. **B2 — Ring test, locked screen (+30s hard alarm)**
   - User locks the phone during countdown.
   - Question: Did the screen turn on and show the alarm?
3. **B3 — Swiped-away test (+60s hard alarm)**
   - User swipes the app away from Recents during countdown.
   - Question: Did it ring?
4. **B4 — Vibration test**
   - Plays a 2-second non-looping `USAGE_ALARM` vibration waveform (`hasVibrator()` checked).
   - Question: Did you feel the vibration pattern?
5. **B5 — Notification test**
   - Posts a real reminder notification on `CHANNEL_NORMAL_REMINDERS`.
   - Question: Did the reminder notification appear with alert tone/banner?
6. **B6 — Missed-alarm test (+10s alarm, auto-timeout 12s)**
   - Schedules a real hard test alarm (`sourceType = "test"`, `EXTRA_RING_TIMEOUT_MS = 12_000L`) that the user leaves unanswered. After 12s of ringing, `AlarmRingingService` stops ringing and posts the real `CHANNEL_MISSED_ALARMS` notification + `missed` event.
   - Question: Did a "Missed alarm" notification appear after ringing stopped?

---

## C) Interactive Phone Test Checklist (12 Scenarios)

Saved persistently on the device (and mirrored in `docs/PHONE_TEST_CHECKLIST.md`). Every item includes clear how-to steps, status (`Not tried` / `Pass` / `Fail`), and a saved note field:

1. **Reboot before unlock** (`C01_REBOOT_BEFORE_UNLOCK`)
2. **Reboot after unlock (interactive 3-minute probe)** (`C02_REBOOT_AFTER_UNLOCK`)
   - Includes a button **"Set 3-Min Reboot Alarm"**: arms `__selftest_reboot_3m` 3 minutes ahead in `AlarmManager`, Room `alarm_instances`, and `DeviceProtectedAlarmStore`, and saves the armed timestamp.
   - Includes a button **"Check Reboot Log"** (and auto-refreshes when opened): inspects `alarm_events` & `alarm_instances` after `armedAtMs` to report explicitly whether `BootReceiver` rescheduled after boot and whether `__selftest_reboot_3m` fired / started ringing / missed.
3. **Do Not Disturb on** (`C03_DND_ON`)
4. **Battery saver on** (`C04_BATTERY_SAVER_ON`)
5. **Airplane mode** (`C05_AIRPLANE_MODE`)
6. **Change time zone** (`C06_CHANGE_TIMEZONE`)
7. **Change the clock** (`C07_CHANGE_CLOCK`)
8. **Phone call during an alarm** (`C08_PHONE_CALL`)
9. **Notifications off** (`C09_NOTIFICATIONS_OFF`)
10. **Exact alarm permission off** (`C10_EXACT_ALARM_OFF`)
11. **Two alarms in the same minute** (`C11_TWO_SAME_MINUTE`)
12. **Install over an older build keeps my data** (`C12_UPGRADE_KEEPS_DATA`)

---

## D) Summary & Copyable Report (Zero Personal Text)

- Headline summary across Automatic + Guided + Checklist: e.g., `"12 passed, 2 failed, 3 need me"`.
- `"Copy report"` copies a structured plain-text diagnostics bundle containing:
  - Device info & app version
  - Overall counts & timestamp
  - All A1–A13 results with status, timestamp, and reason
  - All B1–B6 guided test answers with timestamps
  - All C1–C12 checklist statuses & reboot probe findings
  - **Last 100 entries from `alarm_events`**, formatted strictly with technical IDs/event types/details and **zero personal text**.
