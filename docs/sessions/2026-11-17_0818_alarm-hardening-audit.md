# Session 2026-11-17 08:18 alarm-hardening-audit
Tool/account tag: ai-studio (AI Studio Build, Alarm Hardening Audit Pass vs DeskClock & Fossify Clock)
Chunk: 4 (Top-Priority Alarm Hardening)  Last commit: (AI Studio mode — pending user sync to main)
## Done
- Downloaded and audited **AOSP DeskClock** (Apache 2.0, `platform/packages/apps/DeskClock`) and **Fossify Clock** (GPL-3.0, behavioral comparison only — zero GPL source copied) side-by-side against `native/` alarm scheduling, FGS ringing, klaxon audio/vibration, lockscreen activity, reboot/time/timezone/update recovery, and Android 12–15 permission handling.
- Closed 7 reliability gaps discovered during the comparison:
  1. `AlarmReceiver.kt`: wrapped `startForegroundService` in `runCatching` and added `postHardFallbackNotification()` (`CHANNEL_HARD_ALARMS` Full-Screen Intent notification + best-effort klaxon) so `ForegroundServiceStartNotAllowedException` (e.g., if `SCHEDULE_EXACT_ALARM` is denied) never crashes or silently drops an alarm; also clears firing/completed/dismissed snoozes and guards `nm.notify`/`nm.cancel`.
  2. `AdaptiveReminderEngine.kt` + `NativeAlarmScheduler.kt`: added `@Serializable PendingSnoozeRecord`, `pruneActiveSnoozes()`, and `toScheduledInstance()`; persisted active snoozes in `SharedPreferences` (`KEY_PENDING_SNOOZES`) and merged them into `scheduleAllFromRoom()` so snoozed alarms survive reboots, clock/timezone shifts, and intermediate saves; added `clearPendingSnooze()` / `clearAllPendingSnoozes()`.
  3. `NativeAlarmScheduler.kt` + `MainActivity.kt`: updated `AlarmClockInfo.showIntent` (and normal notification tap) with `MainActivity.EXTRA_OPEN_ROUTE = "reminders"` and handled `onNewIntent()` so tapping the OS lockscreen/status-bar alarm icon opens **Alarms & Reminders** directly.
  4. `AlarmRingingService.kt`: added overlapping-alarm handoff (cancels old ringing notification and posts a `CHANNEL_MISSED_ALARMS` notice when a new alarm supersedes an active ring), `ACTION_RESUME_RINGING` (`resumeRinging()`), permission-safe `nm.notify`, and companion flag resets (`isRinging`/`isSilenced`/`activeSourceId`) if `stopService` fails.
  5. `AlarmKlaxonPlayer.kt`: released failed candidate `MediaPlayer` instances in catch blocks to prevent native resource leaks, and checked `vib.hasVibrator()` before vibrating.
  6. `HardAlarmActivity.kt`: bound `volumeControlStream = AudioManager.STREAM_ALARM`, wrapped standalone FGS start in `runCatching`, used `AlarmRingingService.resumeRinging()`, and cleared pending snoozes on complete/dismiss.
  7. `SanctuaryViewModel.kt` + `AlarmHealthCheckSection.kt`: added `rescheduleAlarms = true` in `completeTimeBlockWithCheckIn` and `performDailyShutdown`, cleared snoozes on alarm pause/delete/factory reset, and surfaced explicit preflight warnings above **"Test alarm in 10 seconds"** whenever Exact Alarms, Notifications, FSI, or Alarm Volume are missing.
- Updated `THIRD_PARTY_NOTICES.md`, `HANDOFF.md` (Progress table + accurate `BootReceiver` `BOOT_COMPLETED` / `isUserUnlocked` note without false `LOCKED_BOOT_COMPLETED` claim), `docs/ARCHITECTURE.md`, and `docs/PARITY.md` (including physical phone test list in `docs/ARCHITECTURE.md` §9).
- Left `app/`, `android/`, `src/`, `package.json`, and prior session logs completely untouched.
## Tested
- Unit tests: pass **45/45** across 10 suites (`AdaptiveReminderAndAlarmMathTest` 11, `CalendarGridAndShutdownSyncTest` 3, `Chunk3UiAndWidgetContractTest` 3, `DateTimeAndHorizonTest` 5, `EncryptedBackupAndGrowthLabTest` 3, `PinSecurityBackupMigrationTest` 4, `RelationshipAndAnalyticsTest` 3, `SkeletonSanityTest` 2, `TimeBlockingEngineTest` 5, `XpStreakAndSm2Test` 6) via `./gradlew -p native testDebugUnitTest --no-daemon`.
- Build & Lint: `assembleDebug` succeeded (`19,596,206` bytes `app-debug.apk`); `lintDebug` passed with **0 errors, 59 warnings**; web workspace `compile_applet` + `tsc --noEmit` succeeded.
- On a real phone: **no** (no physical device attached in container; alarm behavior on screen on, screen locked, app swiped away, reboot, DND, and battery saver awaits phone verification per `docs/ARCHITECTURE.md` §9).
## Not done / next steps (in order)
1. User presses **Sync** in AI Studio GitHub tab and confirms it shows `"in sync"`.
2. When user requests `"give me the APK"`, compile, verify (`zipalign`, `apksigner`, `aapt2`), and upload the signed release APK.
3. Run the `docs/ARCHITECTURE.md` §9 physical phone test checklist (screen on, screen locked, app swiped away, after reboot, Do Not Disturb, battery saver).
## Broken or risky
- Release APK (`assembleRelease`) was intentionally NOT rebuilt/uploaded yet (`No APK until I say`); run full R8 release verification before sharing when the user requests the APK.
- `AlarmReceiver` FGS fallback cannot force background FGS audio indefinitely if Android 12+ revokes `SCHEDULE_EXACT_ALARM` and OEM stops background execution, so granting Exact Alarms in Alarm Health Check remains strongly advised.
## Decisions made
- Kept `LOCKED_BOOT_COMPLETED` out of `BootReceiver` / `AndroidManifest.xml` (and corrected docs to match) because Room habit/alarm data lives in credential-encrypted storage unlocked at first user unlock.
- Replicated proven AOSP DeskClock (Apache 2.0) patterns only; avoided copying any Fossify Clock (GPL-3.0) code.
## Questions for the user
- Press **Sync** in AI Studio and say when you want the APK or if you have physical phone test feedback.
## APK (if any)
- Held per instructions (`No APK until I say`; debug APK built locally at `native/app/build/outputs/apk/debug/app-debug.apk`, `19,596,206` bytes, not uploaded, tested on phone: no).
