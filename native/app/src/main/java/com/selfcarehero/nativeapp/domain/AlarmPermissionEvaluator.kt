package com.selfcarehero.nativeapp.domain

enum class AlarmPermissionFixAction {
    REQUEST_POST_NOTIFICATIONS,
    OPEN_NOTIFICATION_SETTINGS,
    OPEN_HARD_CHANNEL_SETTINGS,
    OPEN_NORMAL_CHANNEL_SETTINGS,
    OPEN_EXACT_ALARM_SETTINGS,
    OPEN_FULL_SCREEN_INTENT_SETTINGS,
    OPEN_BATTERY_OPTIMIZATION_SETTINGS,
    OPEN_APP_INFO,
    OPEN_POWER_SAVER_SETTINGS,
    OPEN_SOUND_SETTINGS
}

data class AlarmHealthInputs(
    val sdkInt: Int,
    val notificationsRuntimeGranted: Boolean,
    val systemNotificationsEnabled: Boolean,
    val hardChannelUsable: Boolean,
    val normalChannelUsable: Boolean,
    val hardChannelBypassDnd: Boolean,
    val exactAlarmGranted: Boolean,
    val fullScreenIntentGranted: Boolean,
    val ignoringBatteryOptimizations: Boolean,
    val backgroundRestricted: Boolean,
    val powerSaveModeActive: Boolean,
    val dndActive: Boolean,
    val alarmVolumeLevel: Int,
    val alarmVolumeMax: Int
)

data class AlarmDiagnosticItem(
    val id: String,
    val title: String,
    val detail: String,
    val isHealthy: Boolean,
    val isCritical: Boolean,
    val fixLabel: String,
    val fixAction: AlarmPermissionFixAction
)

data class AlarmHealthEvaluation(
    val items: List<AlarmDiagnosticItem>,
    val passedChecksCount: Int,
    val totalChecksCount: Int,
    val allCriticalReady: Boolean,
    val preflightWarnings: List<String>
)

/**
 * Pure JVM-testable permission, channel, battery, and audio diagnostic evaluator.
 * Provides a single source of truth for AlarmHealthCheckSection UI, preflight warnings,
 * and API-level requirement checks across Android 8 (API 26) through Android 17 (API 37).
 */
object AlarmPermissionEvaluator {
    fun requiresPostNotificationsRuntime(sdkInt: Int): Boolean = sdkInt >= 33
    fun requiresExactAlarmGrantCheck(sdkInt: Int): Boolean = sdkInt >= 31
    fun requiresFullScreenIntentCheck(sdkInt: Int): Boolean = sdkInt >= 34

    fun evaluate(inputs: AlarmHealthInputs): AlarmHealthEvaluation {
        val notifOk = !requiresPostNotificationsRuntime(inputs.sdkInt) || inputs.notificationsRuntimeGranted
        val exactOk = !requiresExactAlarmGrantCheck(inputs.sdkInt) || inputs.exactAlarmGranted
        val fsiOk = !requiresFullScreenIntentCheck(inputs.sdkInt) || inputs.fullScreenIntentGranted
        val safeMaxVol = inputs.alarmVolumeMax.coerceAtLeast(1)
        val volumeOk = inputs.alarmVolumeLevel > 0
        val batteryHealthOk = inputs.ignoringBatteryOptimizations && !inputs.backgroundRestricted
        val channelsOk = inputs.hardChannelUsable && inputs.normalChannelUsable
        val powerSaverHealthy = !inputs.powerSaveModeActive || inputs.ignoringBatteryOptimizations
        val dndHealthy = !inputs.dndActive || inputs.hardChannelBypassDnd

        val items = listOf(
            AlarmDiagnosticItem(
                id = "post_notifications",
                title = "1. Notification Permission (Android 13+)",
                detail = if (notifOk) {
                    if (requiresPostNotificationsRuntime(inputs.sdkInt)) {
                        "Runtime POST_NOTIFICATIONS permission is granted."
                    } else {
                        "Granted automatically on Android ${inputs.sdkInt}."
                    }
                } else {
                    "Needed so reminders and foreground alarm controls can appear cleanly."
                },
                isHealthy = notifOk,
                isCritical = true,
                fixLabel = "Allow Notifications",
                fixAction = AlarmPermissionFixAction.REQUEST_POST_NOTIFICATIONS
            ),
            AlarmDiagnosticItem(
                id = "system_notifications",
                title = "2. System App Notifications Enabled",
                detail = if (inputs.systemNotificationsEnabled) {
                    "App-wide OS notification toggle is ON."
                } else {
                    "Notifications are turned off in Android settings for this app."
                },
                isHealthy = inputs.systemNotificationsEnabled,
                isCritical = true,
                fixLabel = "Enable in Settings",
                fixAction = AlarmPermissionFixAction.OPEN_NOTIFICATION_SETTINGS
            ),
            AlarmDiagnosticItem(
                id = "notification_channels",
                title = "3. Alarm & Reminder Channels Importance",
                detail = when {
                    channelsOk -> "Hard alarm & normal reminder channels are active at High importance."
                    !inputs.hardChannelUsable -> "Hard Lockscreen Alarm channel is blocked or lowered below High importance."
                    else -> "Normal Reminders channel is disabled or lowered below High importance."
                },
                isHealthy = channelsOk,
                isCritical = true,
                fixLabel = "Fix Channel",
                fixAction = if (!inputs.hardChannelUsable) {
                    AlarmPermissionFixAction.OPEN_HARD_CHANNEL_SETTINGS
                } else {
                    AlarmPermissionFixAction.OPEN_NORMAL_CHANNEL_SETTINGS
                }
            ),
            AlarmDiagnosticItem(
                id = "exact_alarms",
                title = "4. Exact Alarms Permission (Android 12+)",
                detail = if (exactOk) {
                    "Allowed: uses AlarmManager.setAlarmClock() so Doze cannot delay alarms."
                } else {
                    "Denied: Android 12+ delays reminders into inexact windows until enabled."
                },
                isHealthy = exactOk,
                isCritical = true,
                fixLabel = "Allow Exact Alarms",
                fixAction = AlarmPermissionFixAction.OPEN_EXACT_ALARM_SETTINGS
            ),
            AlarmDiagnosticItem(
                id = "full_screen_intent",
                title = "5. Full-Screen Lockscreen Alerts (Android 14+)",
                detail = if (fsiOk) {
                    "Allowed: hard alarms wake the lockscreen via Full-Screen Intent (no overlay needed)."
                } else {
                    "Denied: lockscreen wake will only post a notification banner instead of full-screen."
                },
                isHealthy = fsiOk,
                isCritical = true,
                fixLabel = "Allow Full-Screen",
                fixAction = AlarmPermissionFixAction.OPEN_FULL_SCREEN_INTENT_SETTINGS
            ),
            AlarmDiagnosticItem(
                id = "battery_optimization",
                title = "6. Battery Optimization Exemption",
                detail = if (inputs.ignoringBatteryOptimizations) {
                    "Unrestricted: system Doze exemption granted for reliable background wake."
                } else {
                    "Optimized: phone may delay background work or throttle alarm recovery after sleep."
                },
                isHealthy = inputs.ignoringBatteryOptimizations,
                isCritical = false,
                fixLabel = "Unrestrict Battery",
                fixAction = AlarmPermissionFixAction.OPEN_BATTERY_OPTIMIZATION_SETTINGS
            ),
            AlarmDiagnosticItem(
                id = "background_restricted",
                title = "7. Background Restriction Check",
                detail = if (!inputs.backgroundRestricted) {
                    "Allowed to run Foreground Alarm Service in background when alarm fires."
                } else {
                    "Background Restricted is ON in App Info — Foreground Alarm Service may be blocked."
                },
                isHealthy = !inputs.backgroundRestricted,
                isCritical = false,
                fixLabel = "Open App Info",
                fixAction = AlarmPermissionFixAction.OPEN_APP_INFO
            ),
            AlarmDiagnosticItem(
                id = "battery_saver",
                title = "8. Battery Saver Mode",
                detail = when {
                    !inputs.powerSaveModeActive -> "Battery Saver is OFF."
                    inputs.ignoringBatteryOptimizations -> "Battery Saver is ON, but app is battery-exempt (verify setAlarmClock in 10s test)."
                    else -> "Battery Saver is ON without exemption — alarms can be deferred."
                },
                isHealthy = powerSaverHealthy,
                isCritical = false,
                fixLabel = "Battery Saver",
                fixAction = AlarmPermissionFixAction.OPEN_POWER_SAVER_SETTINGS
            ),
            AlarmDiagnosticItem(
                id = "dnd_bypass",
                title = "9. Do Not Disturb & Bypass Status",
                detail = when {
                    !inputs.dndActive -> "Do Not Disturb is OFF (Hard channel DND bypass: ${if (inputs.hardChannelBypassDnd) "ON" else "OFF"})."
                    inputs.hardChannelBypassDnd -> "DND is ON, and Hard Alarms channel is allowed to bypass DND."
                    else -> "DND is ON! Enable 'Override Do Not Disturb' on Hard Lockscreen Alarms channel."
                },
                isHealthy = dndHealthy,
                isCritical = false,
                fixLabel = "Configure DND Bypass",
                fixAction = AlarmPermissionFixAction.OPEN_HARD_CHANNEL_SETTINGS
            ),
            AlarmDiagnosticItem(
                id = "alarm_volume",
                title = "10. Alarm Audio Stream Volume",
                detail = if (volumeOk) {
                    "Alarm stream volume is ${inputs.alarmVolumeLevel}/$safeMaxVol."
                } else {
                    "MUTED (0/$safeMaxVol)! Raise Android's Alarm volume slider or alarms will ring silently."
                },
                isHealthy = volumeOk,
                isCritical = true,
                fixLabel = "Sound Settings",
                fixAction = AlarmPermissionFixAction.OPEN_SOUND_SETTINGS
            )
        )

        val coreScoreChecks = listOf(
            notifOk && inputs.systemNotificationsEnabled,
            channelsOk,
            exactOk,
            fsiOk,
            batteryHealthOk,
            volumeOk,
            dndHealthy,
            powerSaverHealthy
        )
        val passedCount = coreScoreChecks.count { it }
        val allCritical = notifOk &&
            inputs.systemNotificationsEnabled &&
            inputs.hardChannelUsable &&
            exactOk &&
            fsiOk &&
            volumeOk

        val preflightWarnings = buildList {
            if (!exactOk) {
                add("Exact Alarms denied -> 10s test falls back to delayed inexact timing.")
            }
            if (!notifOk || !inputs.systemNotificationsEnabled) {
                add("Notifications disabled -> test alerts cannot be displayed.")
            }
            if (!fsiOk) {
                add("Full-Screen Alerts denied -> lockscreen test posts banner only.")
            }
            if (!volumeOk) {
                add("Alarm Volume is 0 -> hard alarm will vibrate/flash silently.")
            }
        }

        return AlarmHealthEvaluation(
            items = items,
            passedChecksCount = passedCount,
            totalChecksCount = coreScoreChecks.size,
            allCriticalReady = allCritical,
            preflightWarnings = preflightWarnings
        )
    }
}
