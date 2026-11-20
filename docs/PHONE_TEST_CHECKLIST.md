# PHONE_TEST_CHECKLIST.md — Physical Phone Verification Checklist (12 Scenarios)

Created: 2026-11-19  
In-App Mirror: **Settings → Self-Test → My Phone Checklist** (interactive saved status + notes + 3-minute reboot probe log reader)

> **Install Rule:** Before testing, uninstall any old v2.5.0 WebView APK or Chunk 1/Chunk 2 skeleton APKs. Use the signed v3.0.0 Tester APK (`com.aistudio.selfcarehero.kzpvqw.native`).

| # | Scenario | How-To Steps | Status (`Not tried` / `Pass` / `Fail`) | Notes |
|---|---|---|---|---|
| 1 | **Reboot before unlock** | Arm a normal or hard test alarm (3–5 min ahead) or active daily alarm, **restart the phone**, and **do NOT unlock the PIN/biometric lockscreen**. Wait past the trigger time and verify `DeviceProtectedAlarmStore` + `LOCKED_BOOT_COMPLETED` fires it. | `Not tried` | |
| 2 | **Reboot after unlock (3-min probe)** | Inside **Settings → Self-Test → Checklist #2**, tap **Set 3-Min Reboot Alarm**, immediately reboot the phone, unlock it once booted, wait ~3 minutes for the alarm to ring, then open **Settings → Self-Test** and tap **Check Reboot Log** to verify `boot_receiver rescheduled` + `fired`. | `Not tried` | |
| 3 | **Do Not Disturb on** | Enable phone Do Not Disturb (Alarms exception ON or OFF to verify DND bypass on `Hard Lock-Screen Alarms`), trigger **B1** (+10s screen-on alarm), and confirm the hard alarm still rings and displays full-screen. | `Not tried` | |
| 4 | **Battery saver on** | Turn on system **Battery Saver / Power Saving** mode, trigger **B2** (+30s locked-screen alarm) and lock the phone. Confirm `setAlarmClock` wakes the screen and rings cleanly. | `Not tried` | |
| 5 | **Airplane mode** | Enable **Airplane Mode**, trigger **B1** or a scheduled alarm. Confirm 100% offline AlarmManager + Ringtone + Vibration work with zero network permissions. | `Not tried` | |
| 6 | **Change time zone** | Have a recurring daily alarm enabled (e.g. `10:00`). In Android Date & Time settings, change time zone (e.g. +3h). Return to App/Health Check and confirm `BootReceiver` (`TIMEZONE_CHANGED`) rescheduled `nextAlarmClock` to match the new local wall-clock time. | `Not tried` | |
| 7 | **Change the clock** | Turn off automatic time, move clock forward or back by 1 hour, wait 5 seconds, then check **Alarms → Health Check** or **Self-Test Report** to verify `TIME_SET` rescheduled upcoming alarms cleanly without double-firing. | `Not tried` | |
| 8 | **Phone call during an alarm** | While on an active voice call (or simulated call audio focus test), let a hard alarm trigger. Confirm alarm respects transient call audio focus without crashing, and resumes cleanly after hang-up if still ringing. | `Not tried` | |
| 9 | **Notifications off** | Disable app notifications in Android App Info, then run **Self-Test Check #8** and **B5**. Confirm Check #8 turns `FAIL`/`NEEDS ATTENTION` with a working **Fix** button back to Settings, and never falsely claims Pass. | `Not tried` | |
| 10 | **Exact alarm permission off** | Revoke **Alarms & reminders** in Android Settings, then run **Self-Test Check #7 / #8**. Confirm Check #8 warns honestly with a working **Fix** button, and Alarms fall back safely without crashing (`ForegroundServiceStartNotAllowedException` fallback notification). | `Not tried` | |
| 11 | **Two alarms in the same minute** | Schedule two enabled hard alarms for the same HH:MM. Confirm Alarm #1 rings, and when Alarm #2 triggers concurrently, `AlarmRingingService` supersedes cleanly and posts a `Missed alarm` notification for Alarm #1 instead of silently dropping it. | `Not tried` | |
| 12 | **Install over an older build keeps my data** | Create a sample habit/journal/alarm entry, close the app, then install a newer build signed with the **same** keystore over the existing install (no uninstall). Open and verify all habits, Room data, PIN, and Self-Test progress stayed intact. | `Not tried` | |
