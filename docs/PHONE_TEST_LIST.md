# PHONE_TEST_LIST.md — Real-Device Alarm Verification Checklist

> **Consolidation Note (2026-11-29):** Quick 14-scenario physical-device alarm checklist (complementary to the broader master checklist [`docs/PHONE_TEST_CHECKLIST.md`](PHONE_TEST_CHECKLIST.md)). All 14 checks remain **`BLOCKED` (`needs phone test`)** until run on a real Android phone. See [`docs/CURRENT_TESTING.md`](CURRENT_TESTING.md).

Run these 14 checks on a physical Android phone once an APK is installed. Every test should be verified with both **Normal Reminder** and **🚨 Hard Lockscreen Alarm** modes where applicable, using the **Alarms & Reminders -> Health Check** diagnostics & **Copy Log** button to record any failure.

| # | Scenario | How to Test on Phone | Expected Result | Status |
|---|---|---|---|---|
| 1 | Test alarm, screen on | Keep phone unlocked on Home or inside another app, tap **Test alarm in 10 seconds** | Alarm rings on time at ~10s, opens `HardAlarmActivity`, loops alarm audio/vibration until Dismiss/Snooze/Done | [ ] |
| 2 | Test alarm, screen locked | Tap **Test alarm in 10 seconds**, immediately press Power button to lock screen | Screen wakes up via Full-Screen Intent (`showWhenLocked` + `turnScreenOn`), ringing & showing alarm controls without unlocking | [ ] |
| 3 | App swiped away | Schedule a 10s or +2m test alarm, open Recents and swipe Self-Care Hero away, lock screen | Alarm still fires via `AlarmReceiver` -> `AlarmRingingService` (Note: OS **Force stop** stops all alarms until reopened) | [ ] |
| 4 | After reboot, before unlock | Set a hard alarm for +3 minutes, reboot phone, leave it on PIN/pattern lock screen (**do not unlock**) | `LOCKED_BOOT_COMPLETED` -> `BootReceiver` -> `DeviceProtectedAlarmStore` reschedules and alarm fires before first unlock | [ ] |
| 5 | After reboot, after unlock | Reboot phone, unlock screen, wait 1–2 minutes and check **Health Check -> Active queued schedules** | `BOOT_COMPLETED` reschedules Room alarms cleanly, recovers any pending snooze, shows next `AlarmClock` trigger | [ ] |
| 6 | Do Not Disturb (DND) on | Enable Android Do Not Disturb, trigger 10s Hard Alarm (and verify a 10s Normal Reminder) | Hard Alarm breaks through DND (when channel DND override is ON); Health Check warns if DND blocks channel | [ ] |
| 7 | Battery saver on | Turn ON Android Battery Saver, trigger 10s Hard Alarm | Hard Alarm still fires on time via `AlarmManager.setAlarmClock()`; Health Check notes Battery Saver state | [ ] |
| 8 | Two alarms in the same minute | Create two alarms (e.g., `09:00` Meds & `09:00` Water) for the next minute | Both persist distinct `alarm_instances`, first starts ringing, second supersedes with a "Missed alarm" notification for the first without losing either | [ ] |
| 9 | Change time zone | Set an alarm, switch Android Date & Time timezone (+3h), wait 5s | `TIMEZONE_CHANGED` triggers `BootReceiver`, updating `nextAlarmClock` trigger timestamps cleanly | [ ] |
| 10 | Change the clock | Set an alarm, advance Android system clock manually forward then back | `TIME_SET` triggers `BootReceiver` reschedule; overdue missed alarms post Missed notification instead of stalling | [ ] |
| 11 | Notifications off | Turn OFF App notifications in Android Settings, open Alarms tab & tap Test | Health Check flags notification permission/OS switch red with 1-tap **Fix**, and warns before starting 10s test | [ ] |
| 12 | Exact alarm permission off | Revoke Alarms & Reminders permission (if toggleable on your OS/build), reopen Alarms tab | Health Check flags Exact Alarms red with **Allow Exact Alarms** fix button and falls back cleanly without crashing | [ ] |
| 13 | Airplane mode | Enable Airplane Mode and trigger 10s Hard Alarm | Fires locally 100% offline with sound/vibration/lockscreen UI | [ ] |
| 14 | Phone call during an alarm | Place or receive a voice call just before or while Hard Alarm rings | `AudioManager.OnAudioFocusChangeListener` pauses/ducks alarm audio during `AUDIOFOCUS_LOSS_TRANSIENT` and resumes cleanly or stops safely on permanent focus loss | [ ] |

---

## Reporting a Failure Without a Computer
1. Open **Alarms & Reminders -> Health Check**.
2. Tap **Copy Log** (exports only technical alarm IDs, OS settings, and non-PII event transitions from `alarm_events`).
3. Paste the diagnostic log alongside which row (#1–#14) failed.
