# Third-Party Notices

This project adapts architectural patterns and alarm playback/lifecycle mechanisms from the following open-source software:

## Android Open Source Project (AOSP) — DeskClock
- Source: https://android.googlesource.com/platform/packages/apps/DeskClock
- License: Apache License, Version 2.0 (http://www.apache.org/licenses/LICENSE-2.0)
- Copyright (C) 2020 The Android Open Source Project
- Adapted components in `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/`:
  - `AlarmKlaxonPlayer.kt`: Dedicated background `HandlerThread` alarm ringtone playback, `AudioAttributes.USAGE_ALARM`, gradual volume ramp, `USAGE_ALARM` vibration attributes, and multi-tier fallback audio URI resolution inspired by AOSP DeskClock's `AsyncRingtonePlayer.kt` and `AlarmKlaxon.kt`.
  - `AlarmRingingService.kt`: Foreground service alarm ringing lifecycle, persistent `CATEGORY_ALARM` full-screen notification with inline Snooze/Dismiss actions, partial CPU wake lock acquisition during ringing, and coordinated stop/dismiss teardown inspired by AOSP DeskClock's `AlarmService.kt`, `AlarmNotifications.kt`, and `AlarmAlertWakeLock.kt`.
  - `BootReceiver.kt` & `HardAlarmActivity.kt`: `ACTION_LOCALE_CHANGED` / `ACTION_TIME_CHANGED` / `ACTION_MY_PACKAGE_REPLACED` reschedule flow and `setShowWhenLocked` + `setTurnScreenOn` + `FLAG_KEEP_SCREEN_ON` + `FLAG_ALLOW_LOCK_WHILE_SCREEN_ON` lockscreen window configuration inspired by `AlarmInitReceiver.kt` and `AlarmActivity.kt`.

## License Compliance Note
- **Fossify Clock** (`https://github.com/FossifyOrg/Clock`, GPL-3.0) was inspected strictly for behavioral comparison (Android 14+ foreground service declaration, quick-boot intent actions, and auto-silence behavior). **No GPL-3.0 source code was copied into this repository.** All `native/` code remains original or Apache-2.0-adapted as credited above.
