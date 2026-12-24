package com.selfcarehero.nativeapp.domain

import java.util.Locale

enum class OemBrandId {
    SAMSUNG,
    XIAOMI,
    OPPO_REALME,
    VIVO,
    HUAWEI,
    ONEPLUS,
    PIXEL
}

data class OemBatteryGuideEntry(
    val id: OemBrandId,
    val brandTitle: String,
    val aliases: List<String>,
    val summary: String,
    val steps: List<String>
)

data class AndroidSystemRule(
    val id: String,
    val title: String,
    val summary: String,
    val actionHint: String
)

/**
 * Brand-specific background-restriction and alarm-reliability guide for Part 2 Step 2.7.
 * Wording aligned cleanly with Android platform docs and public dontkillmyapp.com guidance.
 */
object OemBatteryGuideCatalog {

    val brands: List<OemBatteryGuideEntry> = listOf(
        OemBatteryGuideEntry(
            id = OemBrandId.SAMSUNG,
            brandTitle = "Samsung (One UI)",
            aliases = listOf("samsung"),
            summary = "One UI (including One UI Core 4.1 on Android 12) moves quiet apps into Sleeping or Deep Sleeping lists, which blocks alarms and receivers.",
            steps = listOf(
                "Open App Info -> Battery -> select Unrestricted.",
                "Open Phone Settings -> Battery and device care -> Battery -> Background usage limits -> Never sleeping apps -> add Cairn.",
                "Make sure Cairn is NOT inside Deep sleeping apps or Sleeping apps.",
                "On Android 12+, allow Settings -> Apps -> Special access -> Alarms & reminders for Cairn.",
                "If alarms still miss overnight, turn off Adaptive Battery under Battery -> More battery settings."
            )
        ),
        OemBatteryGuideEntry(
            id = OemBrandId.XIAOMI,
            brandTitle = "Xiaomi / Redmi / POCO (MIUI / HyperOS)",
            aliases = listOf("xiaomi", "redmi", "poco"),
            summary = "MIUI & HyperOS block lockscreen wake-ups and boot receivers unless Autostart and Pop-up permissions are turned on.",
            steps = listOf(
                "Open App Info -> enable Autostart (Background autostart).",
                "Open App Info -> Battery saver -> select No restrictions.",
                "Open App Info -> Other permissions -> turn ON Show on Lock screen and Display pop-up windows while running in the background.",
                "Open Recent Apps, long-press Cairn, and tap the Lock icon so system cleanups keep it alive."
            )
        ),
        OemBatteryGuideEntry(
            id = OemBrandId.OPPO_REALME,
            brandTitle = "Oppo / Realme (ColorOS / Realme UI)",
            aliases = listOf("oppo", "realme"),
            summary = "ColorOS kills background wake-ups aggressively unless Auto-launch and Background activity are both allowed.",
            steps = listOf(
                "Open App Info -> Battery usage -> enable Allow background activity and Allow foreground activity.",
                "Open Phone Manager / Settings -> App management -> Auto-launch -> allow Cairn.",
                "Open Recent Apps -> tap the menu on Cairn -> tap Lock to protect it from RAM cleanup."
            )
        ),
        OemBatteryGuideEntry(
            id = OemBrandId.VIVO,
            brandTitle = "Vivo / iQOO (FuntouchOS / OriginOS)",
            aliases = listOf("vivo", "iqoo"),
            summary = "FuntouchOS & OriginOS restrict background alarms unless High background power usage and Autostart are enabled.",
            steps = listOf(
                "Open App Info -> Battery -> select Unrestricted or Allow high background power usage.",
                "Open iManager -> App manager -> Autostart -> enable Cairn.",
                "Open App Info -> Permissions -> turn ON Floating window / Lock screen display if listed."
            )
        ),
        OemBatteryGuideEntry(
            id = OemBrandId.HUAWEI,
            brandTitle = "Huawei / Honor (EMUI / MagicOS)",
            aliases = listOf("huawei", "honor"),
            summary = "EMUI PowerGenie stops background receivers unless App launch is switched from Automatic to Manual.",
            steps = listOf(
                "Open Phone Settings -> Battery -> App launch -> find Cairn.",
                "Switch Manage automatically OFF so Manage manually opens.",
                "Turn ON all three toggles: Auto-launch, Secondary launch, and Run in background."
            )
        ),
        OemBatteryGuideEntry(
            id = OemBrandId.ONEPLUS,
            brandTitle = "OnePlus (OxygenOS)",
            aliases = listOf("oneplus"),
            summary = "OxygenOS Battery optimization and Sleep standby optimization can delay or silence early-morning alarms.",
            steps = listOf(
                "Open App Info -> Battery usage -> turn ON Allow background activity (or select Don't optimize).",
                "Open Recent Apps -> tap the three-dot menu on Cairn -> tap Lock.",
                "In Phone Settings -> Battery -> More settings, disable Sleep standby optimization if alarms delay overnight."
            )
        ),
        OemBatteryGuideEntry(
            id = OemBrandId.PIXEL,
            brandTitle = "Google Pixel / Stock Android",
            aliases = listOf("google", "pixel"),
            summary = "Stock Android handles AlarmClock reliably once Battery usage is Unrestricted and Unused-App Hibernation is off.",
            steps = listOf(
                "Open App Info -> App battery usage -> allow background usage, then tap 'Allow background usage' text and choose Unrestricted.",
                "Turn OFF 'Pause app activity if unused' in App Info so long breaks never cancel your alarms.",
                "On Android 14+, verify Notifications and Full-screen notifications remain Allowed in Alarm Health Check."
            )
        )
    )

    val systemRules: List<AndroidSystemRule> = listOf(
        AndroidSystemRule(
            id = "unused_app_hibernation",
            title = "Unused-App Hibernation (Android 11+)",
            summary = "If you do not open the app for several months, Android pauses it, revokes runtime permissions, and can stop scheduled reminders.",
            actionHint = "Open App Info -> turn OFF 'Pause app activity if unused'."
        ),
        AndroidSystemRule(
            id = "do_not_disturb",
            title = "Do Not Disturb (DND)",
            summary = "Alarms using Hard Alarm mode normally ring even during Do Not Disturb (when DND allows Alarms). Plain reminder notifications may be silenced.",
            actionHint = "For critical medicine or daily routines, turn ON 'Treat this reminder as an alarm' on that reminder."
        ),
        AndroidSystemRule(
            id = "force_stop_limit",
            title = "Force-Stop Android Limit",
            summary = "Swiping the app away from Recent Apps keeps your alarms active. Tapping 'Force stop' in App Info tells Android to cancel all alarms and boot receivers until you manually open the app again.",
            actionHint = "Avoid tapping 'Force stop' in App Info; reopen Cairn afterward if you ever do."
        )
    )

    fun findById(id: OemBrandId): OemBatteryGuideEntry {
        return brands.firstOrNull { it.id == id } ?: brands.first()
    }

    fun detectSuggestedBrand(manufacturer: String?, brand: String?): OemBrandId {
        val combined = listOfNotNull(manufacturer, brand)
            .joinToString(" ")
            .lowercase(Locale.ROOT)
        if (combined.isBlank()) return OemBrandId.PIXEL
        return brands.firstOrNull { entry ->
            entry.aliases.any { alias -> combined.contains(alias) }
        }?.id ?: OemBrandId.PIXEL
    }
}
