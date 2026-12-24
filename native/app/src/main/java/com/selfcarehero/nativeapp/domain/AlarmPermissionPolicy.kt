package com.selfcarehero.nativeapp.domain

/**
 * Pure JVM-testable permission, OS API-level capability, notification channel,
 * and preflight decision rules for alarms and reminders (Android 8–17 / API 26–37).
 */
object AlarmPermissionPolicy {
    const val ANDROID_8_O = 26
    const val ANDROID_9_P = 28
    const val ANDROID_11_R = 30
    const val ANDROID_12_S = 31
    const val ANDROID_13_TIRAMISU = 33
    const val ANDROID_14_UPSIDE_DOWN_CAKE = 34
    const val IMPORTANCE_HIGH = 4

    enum class PermissionFixAction {
        RUNTIME_NOTIFICATION_PROMPT,
        NOTIFICATION_SETTINGS,
        CHANNEL_SETTINGS,
        EXACT_ALARM_SETTINGS,
        FULL_SCREEN_INTENT_SETTINGS,
        BATTERY_OPTIMIZATION_SETTINGS,
        APP_DETAILS_SETTINGS,
        POWER_SAVER_SETTINGS,
        SOUND_SETTINGS
    }

    data class RawAlarmSystemSignals(
        val sdkInt: Int,
        val postNotificationsPermissionGranted: Boolean,
        val canScheduleExactAlarms: Boolean,
        val canUseFullScreenIntent: Boolean,
        val ignoringBatteryOptimizations: Boolean,
        val notificationsEnabledInSystem: Boolean,
        val hardChannelExists: Boolean,
        val hardChannelImportance: Int,
        val normalChannelExists: Boolean,
        val normalChannelImportance: Int,
        val hardChannelBypassDnd: Boolean,
        val backgroundRestricted: Boolean,
        val powerSaveModeActive: Boolean,
        val dndActive: Boolean,
        val alarmVolumeLevel: Int,
        val unusedAppHibernationExempt: Boolean = true
    )

    data class EvaluatedPermissionHealth(
        val notificationsGranted: Boolean,
        val shouldPromptRuntimeNotifications: Boolean,
        val exactAlarmGranted: Boolean,
        val fullScreenIntentGranted: Boolean,
        val ignoringBatteryOptimizations: Boolean,
        val hardChannelUsable: Boolean,
        val normalChannelUsable: Boolean,
        val batteryHealthy: Boolean,
        val powerSaveHealthy: Boolean,
        val dndHealthy: Boolean,
        val isAlarmVolumeZero: Boolean,
        val unusedAppHibernationExempt: Boolean,
        val passedChecksCount: Int,
        val totalChecksCount: Int,
        val allCriticalReady: Boolean,
        val preflightWarnings: List<String>,
        val recommendedPrimaryFix: PermissionFixAction?
    )

    fun evaluate(signals: RawAlarmSystemSignals): EvaluatedPermissionHealth {
        val notificationsGranted = if (signals.sdkInt >= ANDROID_13_TIRAMISU) {
            signals.postNotificationsPermissionGranted
        } else {
            true
        }
        val shouldPromptRuntimeNotifications =
            signals.sdkInt >= ANDROID_13_TIRAMISU && !signals.postNotificationsPermissionGranted

        val exactGranted = if (signals.sdkInt >= ANDROID_12_S) {
            signals.canScheduleExactAlarms
        } else {
            true
        }

        val fullScreenGranted = if (signals.sdkInt >= ANDROID_14_UPSIDE_DOWN_CAKE) {
            signals.canUseFullScreenIntent
        } else {
            true
        }

        val bgRestricted = if (signals.sdkInt >= ANDROID_9_P) {
            signals.backgroundRestricted
        } else {
            false
        }

        val hibernationExempt = if (signals.sdkInt >= ANDROID_11_R) {
            signals.unusedAppHibernationExempt
        } else {
            true
        }

        val hardChannelUsable = AlarmRingingPolicy.isChannelImportanceUsable(
            channelExists = signals.hardChannelExists,
            importance = signals.hardChannelImportance,
            requiredMinImportance = IMPORTANCE_HIGH
        )
        val normalChannelUsable = AlarmRingingPolicy.isChannelImportanceUsable(
            channelExists = signals.normalChannelExists,
            importance = signals.normalChannelImportance,
            requiredMinImportance = IMPORTANCE_HIGH
        )

        val batteryHealthy = signals.ignoringBatteryOptimizations && !bgRestricted
        val powerSaveHealthy = !signals.powerSaveModeActive || signals.ignoringBatteryOptimizations
        val dndHealthy = !signals.dndActive || signals.hardChannelBypassDnd
        val alarmVolumeZero = signals.alarmVolumeLevel <= 0

        val checks = listOf(
            notificationsGranted && signals.notificationsEnabledInSystem,
            hardChannelUsable && normalChannelUsable,
            exactGranted,
            fullScreenGranted,
            batteryHealthy,
            !alarmVolumeZero,
            dndHealthy,
            powerSaveHealthy
        )

        val allCriticalReady = notificationsGranted &&
            signals.notificationsEnabledInSystem &&
            hardChannelUsable &&
            exactGranted &&
            fullScreenGranted &&
            !alarmVolumeZero

        val preflightWarnings = buildList {
            if (!exactGranted) {
                add("Exact Alarms denied -> 10s test falls back to delayed inexact timing.")
            }
            if (!notificationsGranted || !signals.notificationsEnabledInSystem) {
                add("Notifications disabled -> test alerts cannot be displayed.")
            }
            if (!hardChannelUsable) {
                add("Hard Lockscreen Alarm channel is muted or deleted -> sound/full-screen UI will be suppressed.")
            }
            if (!fullScreenGranted) {
                add("Full-Screen Alerts denied -> lockscreen test posts banner only.")
            }
            if (alarmVolumeZero) {
                add("Alarm Volume is 0 -> hard alarm will vibrate/flash silently.")
            }
            if (!hibernationExempt) {
                add("Unused-app hibernation active (Android 11+) -> OS can pause alarms if app stays unopened for months.")
            }
        }

        val primaryFix = when {
            !notificationsGranted -> notificationFixAction(signals.sdkInt)
            !signals.notificationsEnabledInSystem -> PermissionFixAction.NOTIFICATION_SETTINGS
            !hardChannelUsable || !normalChannelUsable -> PermissionFixAction.CHANNEL_SETTINGS
            !exactGranted -> exactAlarmFixAction(signals.sdkInt)
            !fullScreenGranted -> fullScreenIntentFixAction(signals.sdkInt)
            bgRestricted -> PermissionFixAction.APP_DETAILS_SETTINGS
            !signals.ignoringBatteryOptimizations -> PermissionFixAction.BATTERY_OPTIMIZATION_SETTINGS
            alarmVolumeZero -> PermissionFixAction.SOUND_SETTINGS
            !dndHealthy -> PermissionFixAction.CHANNEL_SETTINGS
            !powerSaveHealthy -> PermissionFixAction.POWER_SAVER_SETTINGS
            !hibernationExempt -> PermissionFixAction.APP_DETAILS_SETTINGS
            else -> null
        }

        return EvaluatedPermissionHealth(
            notificationsGranted = notificationsGranted,
            shouldPromptRuntimeNotifications = shouldPromptRuntimeNotifications,
            exactAlarmGranted = exactGranted,
            fullScreenIntentGranted = fullScreenGranted,
            ignoringBatteryOptimizations = signals.ignoringBatteryOptimizations,
            hardChannelUsable = hardChannelUsable,
            normalChannelUsable = normalChannelUsable,
            batteryHealthy = batteryHealthy,
            powerSaveHealthy = powerSaveHealthy,
            dndHealthy = dndHealthy,
            isAlarmVolumeZero = alarmVolumeZero,
            unusedAppHibernationExempt = hibernationExempt,
            passedChecksCount = checks.count { it },
            totalChecksCount = checks.size,
            allCriticalReady = allCriticalReady,
            preflightWarnings = preflightWarnings,
            recommendedPrimaryFix = primaryFix
        )
    }

    fun notificationFixAction(sdkInt: Int): PermissionFixAction =
        if (sdkInt >= ANDROID_13_TIRAMISU) {
            PermissionFixAction.RUNTIME_NOTIFICATION_PROMPT
        } else {
            PermissionFixAction.NOTIFICATION_SETTINGS
        }

    fun exactAlarmFixAction(sdkInt: Int): PermissionFixAction =
        if (sdkInt >= ANDROID_12_S) {
            PermissionFixAction.EXACT_ALARM_SETTINGS
        } else {
            PermissionFixAction.APP_DETAILS_SETTINGS
        }

    fun fullScreenIntentFixAction(sdkInt: Int): PermissionFixAction =
        if (sdkInt >= ANDROID_14_UPSIDE_DOWN_CAKE) {
            PermissionFixAction.FULL_SCREEN_INTENT_SETTINGS
        } else {
            PermissionFixAction.NOTIFICATION_SETTINGS
        }

    fun quickTestWarningMessage(
        health: EvaluatedPermissionHealth,
        delaySeconds: Int,
        hardMode: Boolean
    ): String {
        return when {
            !health.exactAlarmGranted ->
                "⚠️ Exact Alarms denied — test scheduled inexact (~${delaySeconds}s+)! Tap Allow Exact Alarms below."
            !health.notificationsGranted || !health.hardChannelUsable ->
                "⚠️ Notifications or alarm channel disabled — fix them so the ${delaySeconds}s test alert is visible!"
            hardMode && !health.fullScreenIntentGranted ->
                "⚠️ ${delaySeconds}s Hard test armed (notification-only until Full-Screen Intent is allowed)."
            hardMode ->
                "🚨 Hard lockscreen test alarm armed for ${delaySeconds}s — lock screen now to verify!"
            else ->
                "🔔 Normal exact reminder test armed for ${delaySeconds}s"
        }
    }

    data class OemBatteryKillerGuide(
        val vendorName: String,
        val hasAggressiveKiller: Boolean,
        val summary: String,
        val steps: List<String>
    )

    fun resolveOemBatteryGuide(manufacturer: String, brand: String = ""): OemBatteryKillerGuide {
        val id = "$manufacturer $brand".lowercase(java.util.Locale.ROOT)
        return when {
            "samsung" in id -> OemBatteryKillerGuide(
                vendorName = "Samsung (One UI / Android 12+)",
                hasAggressiveKiller = true,
                summary = "One UI Core 4.1+ can freeze alarms if Cairn lands in Sleeping or Deep Sleeping apps.",
                steps = listOf(
                    "Open Battery and device care -> Battery -> Background usage limits -> Never sleeping apps and add Cairn.",
                    "Open App Info -> Battery and choose Unrestricted.",
                    "On Android 12+, open Settings -> Apps -> Special access -> Alarms & reminders and allow Cairn.",
                    "Keep Remove permissions if app is unused turned off."
                )
            )
            "xiaomi" in id || "redmi" in id || "poco" in id -> OemBatteryKillerGuide(
                vendorName = "Xiaomi / Redmi / POCO (MIUI / HyperOS)",
                hasAggressiveKiller = true,
                summary = "MIUI and HyperOS block background alarm launches unless Autostart and Lockscreen display are enabled.",
                steps = listOf(
                    "Open App Info -> Autostart and turn it on.",
                    "Open App Info -> Battery saver and choose No restrictions.",
                    "Open Other permissions and allow Show on Lock screen and Display pop-up windows."
                )
            )
            "oneplus" in id || "oppo" in id || "realme" in id -> OemBatteryKillerGuide(
                vendorName = "OnePlus / Oppo / Realme (ColorOS / OxygenOS)",
                hasAggressiveKiller = true,
                summary = "ColorOS and OxygenOS pause background apps aggressively overnight unless auto-launch is allowed.",
                steps = listOf(
                    "Open App Info -> Battery usage -> Allow background activity and Allow auto-launch.",
                    "Turn off Sleep standby optimization if alarms still slip overnight.",
                    "Lock Cairn in the Recent Apps switcher if needed."
                )
            )
            "huawei" in id || "honor" in id -> OemBatteryKillerGuide(
                vendorName = "Huawei / Honor (EMUI / MagicOS)",
                hasAggressiveKiller = true,
                summary = "Automatic App Launch management can cancel alarm broadcasts when the screen stays off.",
                steps = listOf(
                    "Open Settings -> Battery -> App launch -> find Cairn.",
                    "Switch to Manage manually and keep Auto-launch, Secondary launch, and Run in background enabled."
                )
            )
            "vivo" in id || "iqoo" in id -> OemBatteryKillerGuide(
                vendorName = "Vivo / iQOO (FuntouchOS / OriginOS)",
                hasAggressiveKiller = true,
                summary = "High background power usage limits can suppress locked alarms overnight.",
                steps = listOf(
                    "Open Settings -> Battery -> Background power consumption management -> allow Cairn.",
                    "Enable Autostart in App Info -> Permissions."
                )
            )
            "asus" in id -> OemBatteryKillerGuide(
                vendorName = "Asus (ZenUI / ROG)",
                hasAggressiveKiller = true,
                summary = "Auto-start Manager and PowerMaster can block overnight alarm receivers.",
                steps = listOf(
                    "Allow Cairn in Auto-start Manager and set Battery mode to Unrestricted."
                )
            )
            "motorola" in id -> OemBatteryKillerGuide(
                vendorName = "Motorola",
                hasAggressiveKiller = false,
                summary = "Usually follows standard Android Doze, though Background battery optimization should be Unrestricted.",
                steps = listOf(
                    "Open App Info -> App battery usage and select Unrestricted."
                )
            )
            "google" in id || "pixel" in id -> OemBatteryKillerGuide(
                vendorName = "Google Pixel",
                hasAggressiveKiller = false,
                summary = "Uses standard Android Doze rules. Keep Unrestricted battery and Exact Alarms enabled.",
                steps = listOf(
                    "Open App Info -> App battery usage and choose Unrestricted.",
                    "Do not Force Stop Cairn—Android pauses all scheduled alarms after Force Stop until you reopen the app."
                )
            )
            else -> OemBatteryKillerGuide(
                vendorName = manufacturer.ifBlank { "Android" },
                hasAggressiveKiller = true,
                summary = "Some Android phones add extra background limits beyond standard battery optimization.",
                steps = listOf(
                    "Set Cairn battery usage to Unrestricted in App Info.",
                    "Check phone Battery settings for any Sleeping apps, Autostart, or Background limits list and exempt Cairn.",
                    "Avoid Force Stop in Settings—it disables all scheduled alarms until you reopen Cairn."
                )
            )
        }
    }
}

