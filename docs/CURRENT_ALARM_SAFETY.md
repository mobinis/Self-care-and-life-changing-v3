# Current Alarm Safety & Protected Boundaries — BloomQuest / Cairn

Status: **Canonical Current Source of Truth** (`PROTECTED` — zero modifications allowed during cleanup)

---

## 1. Web Alarm-Lock Protection (`scripts/verify-alarm-lock.mjs`)

All **7** protected web alarm, bridge, and media files match their canonical SHA-256 baselines (`npm run verify:alarm-lock` -> **7/7 OK**, `CONFIRMED`, identical between `4acb002`, `1feaf906`, and `/app/applet`):

1. `src/services/nativeReminderBridge.ts` (`a2793791...`)
2. `src/services/NativeAlarmBridge.ts` (`e7036344...`)
3. `src/utils/adaptiveReminderEngine.ts` (`fa8f073a...`)
4. `src/services/mediaStore.ts` (`1b58c1ab...`)
5. `src/components/reminders/AdaptiveReminderCenterModal.tsx` (`7b35affb...`)
6. `src/components/reminders/HighPriorityAlarmModal.tsx` (`37f07bee...`)
7. `src/components/reminders/MultiDayAlarmManager.tsx` (`969aba5b...`)

---

## 2. Native Android Alarm Subsystem (`native/.../alarms/` & `domain/`)

Zero modifications were made to native alarm files between `4acb002`, `1feaf906`, and `/app/applet` (`CONFIRMED`).

| File | Protected Responsibility | Status |
|---|---|---|
| `native/app/src/main/AndroidManifest.xml` | Declares `MainActivity`, `HardAlarmActivity` (`exported=false`, `directBootAware=true`, `showWhenLocked`, `turnScreenOn`, `excludeFromRecents`), `AlarmRingingService` (`exported=false`, `directBootAware=true`, `foregroundServiceType="mediaPlayback"`), `AlarmReceiver` (`exported=false`, `directBootAware=true`), `BootReceiver` (`exported=true`, `directBootAware=true` with `LOCKED_BOOT_COMPLETED`, `BOOT_COMPLETED`, `QUICKBOOT_POWERON`, `TIME_SET`, `TIMEZONE_CHANGED`, `LOCALE_CHANGED`, `MY_PACKAGE_REPLACED`, `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`), `SelfCareHeroWidgetProvider`. Zero `SYSTEM_ALERT_WINDOW`, zero `INTERNET`. | `PROTECTED` / `CONFIRMED` |
| `alarms/NativeAlarmScheduler.kt` | `AlarmManager.setAlarmClock` (hard), `setExactAndAllowWhileIdle` (normal) with inexact fallback, snooze persistence (`selfcare_alarm_reliability_prefs`), CE-vs-DE safety (`selfcare_direct_boot_prefs`) | `PROTECTED` |
| `alarms/AlarmScheduleGateway.kt` & `NudgeAlarmWorker.kt` | Routing between hard alarm, exact reminder, and WorkManager nudge (`nudge:${sourceId}`) | `PROTECTED` |
| `alarms/AlarmReceiver.kt` | Receives trigger/done/snooze/dismiss actions (`ACTION_TRIGGER_ALARM` etc.), fail-closed allowlist, 65s anti-refire lead, starts `AlarmRingingService` with FSI fallback | `PROTECTED` |
| `alarms/BootReceiver.kt` & `DeviceProtectedAlarmStore.kt` | Pre-unlock Direct Boot scheduling from device-protected JSON snapshot (`direct_boot_alarm_events.json`, 15m boot catch-up `+8s`), serialized boot mutex | `PROTECTED` |
| `alarms/AlarmRingingService.kt` & `AlarmKlaxonPlayer.kt` | Foreground media-playback ringing service, `WakeLock`, `HandlerThread` `USAGE_ALARM` audio + crescendo + URI fallback, `USAGE_ALARM` vibration, 5m auto-silence to `CHANNEL_MISSED_ALARMS` | `PROTECTED` |
| `alarms/HardAlarmActivity.kt` | Lock-screen alarm UI (`STREAM_ALARM` volume key binding, `OnBackPressedCallback`, `EXTRA_PREVIEW_ONLY` support) | `PROTECTED` |
| `alarms/AlarmChannelManager.kt` | Channels `selfcare_normal_reminders_v1`, `selfcare_hard_alarms_v2`, `selfcare_missed_alarms_v1` | `PROTECTED` |
| `alarms/AlarmWatchdogWorker.kt` | 15m periodic WorkManager (`selfcare_alarm_watchdog_15m`) | `PROTECTED` |
| `alarms/DeviceSelfTestRunner.kt` | On-device probes `A1–A13` & `AD1–AD20` | `PROTECTED` |
| `domain/AlarmInstanceStateMachine.kt`, `AlarmPermissionPolicy.kt`, `AlarmRingingPolicy.kt`, `AlarmWatchdogPolicy.kt`, `AlarmEventDiagnosticPolicy.kt`, `DirectBootAlarmCodec.kt`, `AdaptiveReminderEngine.kt` | Pure Kotlin alarm state transitions, permission checks (API 26–37), ringing policy, watchdog evaluation, diagnostics, Direct Boot codec, next-trigger math | `PROTECTED` |

---

## 3. Verification Boundaries

- **Web Alarm Lock:** `CONFIRMED` (`7/7` pass).
- **Native Alarm Unit Tests:** `BLOCKED` locally (no JDK/SDK; 8+ alarm test suites exist in `native/app/src/test/`).
- **Real-Device Alarm Delivery (Doze, Lockscreen, Direct Boot Reboot, Bluetooth, DND):** `BLOCKED` (`needs phone test` — never verified on Build #36).
- **Plugin Isolation Rule:** Future plugins must **never** be granted access to `AlarmManager`, `BootReceiver`, `AlarmReceiver`, `AlarmRingingService`, `HardAlarmActivity`, `AlarmWatchdogWorker`, `DeviceProtectedAlarmStore`, notification channels, or `nativeReminderBridge.ts`.
