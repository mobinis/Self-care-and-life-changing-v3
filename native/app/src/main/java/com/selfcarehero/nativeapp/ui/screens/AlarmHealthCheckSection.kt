package com.selfcarehero.nativeapp.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.alarms.AlarmChannelManager
import com.selfcarehero.nativeapp.alarms.AlarmHealthReport
import java.util.Locale
import com.selfcarehero.nativeapp.alarms.NativeAlarmScheduler
import com.selfcarehero.nativeapp.data.AlarmEventEntity
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AlarmHealthCheckSection(
    health: AlarmHealthReport,
    scheduler: NativeAlarmScheduler,
    alarmEvents: List<AlarmEventEntity> = emptyList(),
    onBuildDiagnosticLog: () -> String = { scheduler.buildDiagnosticReportText(health, alarmEvents) },
    onRefresh: () -> Unit,
    onTriggerQuickTest: (delaySeconds: Int, hardMode: Boolean) -> Unit,
    onToast: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var testCountdownSec by remember { mutableIntStateOf(0) }
    var testModeLabel by remember { mutableStateOf("") }
    var showOemGuideModal by remember { mutableStateOf(false) }
    var showEventHistory by remember { mutableStateOf(false) }

    val requestNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefresh()
        onToast(if (granted) "Notifications granted!" else "Notification permission denied — tap Fix to open Settings")
    }

    LaunchedEffect(testCountdownSec) {
        if (testCountdownSec > 0) {
            delay(1000L)
            testCountdownSec--
        }
    }

    val scoreRatio = (health.passedChecksCount.toFloat() / health.totalChecksCount.coerceAtLeast(1)).coerceIn(0f, 1f)
    val accentStatusColor = if (health.allCriticalReady) style.ok else style.danger

    // 1. Readiness Overview & 10-Second Live Test Card
    CairnCard(
        color = if (health.allCriticalReady) style.surface else style.dangerSoft,
        borderColor = if (health.allCriticalReady) style.ok else style.danger
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Icon(
                    imageVector = if (health.allCriticalReady) CairnIcons.Shield else CairnIcons.AlertTriangle,
                    contentDescription = null,
                    tint = accentStatusColor,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = if (health.allCriticalReady) "ALARM HEALTH READY" else "ACTION NEEDED FOR RELIABLE ALARMS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentStatusColor,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${health.passedChecksCount}/${health.totalChecksCount} reliability checks passing",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                }
            }
            CairnSecondaryButton(
                onClick = {
                    onRefresh()
                    onToast("Alarm health refreshed")
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Recheck", fontSize = 11.sp)
            }
        }

        CairnProgressTrack(
            progress = scoreRatio,
            modifier = Modifier.fillMaxWidth(),
            indicatorColor = if (health.allCriticalReady) style.ok else style.ember,
            trackColor = style.lineStrong
        )

        // Live Schedule Telemetry Strip
        CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
            val nextStr = health.nextAlarmAtMs?.let { ms ->
                "${formatEpochShort(ms)} (${health.nextAlarmTitle ?: "Scheduled"})"
            } ?: "None queued in AlarmManager"
            Text(
                text = "• Active queued schedules: ${health.scheduledCount} (${health.lastScheduleMode})",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                fontWeight = FontWeight.SemiBold,
                color = style.text
            )
            Text(
                text = "• Next system AlarmClock: $nextStr",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                color = style.text2
            )
            if (health.lastRescheduledAtMs > 0L) {
                Text(
                    text = "• Last rescheduled: ${formatEpochShort(health.lastRescheduledAtMs)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.text2
                )
            }
            if (health.lastFiredAtMs > 0L) {
                Text(
                    text = "• Last fired: ${formatEpochShort(health.lastFiredAtMs)} — ${health.lastFiredTitle ?: "OK"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.text2
                )
            }
            Text(
                text = "• Last alarm result: ${health.lastResultSummary}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                fontWeight = FontWeight.SemiBold,
                color = style.emberText
            )
        }

        HorizontalDivider(color = style.line)

        Text(
            text = "Live phone verification",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.text2
        )
        val preflightWarnings = buildList {
            if (!health.permissions.exactAlarmGranted) {
                add("Exact Alarms denied — tap Allow Exact Alarms below, enable Alarms & reminders, then re-test.")
            }
            if (!health.permissions.notificationsGranted || !health.notificationsEnabledInSystem) {
                add("Notifications disabled — tap Fix Notifications or Enable in Settings below so alerts can appear.")
            }
            if (!health.permissions.fullScreenIntentGranted) {
                add("Full-Screen Alerts denied — tap Allow Full-Screen below so lockscreen alarms wake full-screen.")
            }
            if (health.isAlarmVolumeZero) {
                add("Alarm Volume is 0 — tap Sound Settings below and raise the Alarm slider so hard alarms ring aloud.")
            }
        }
        if (preflightWarnings.isNotEmpty()) {
            CairnCard(
                color = style.dangerSoft,
                borderColor = style.danger.copy(alpha = 0.6f),
                cornerRadius = style.controlCorner,
                contentPadding = PaddingValues(10.dp)
            ) {
                Text(
                    text = preflightWarnings.joinToString("\n• ", prefix = "• "),
                    style = MaterialTheme.typography.labelSmall,
                    color = style.danger
                )
            }
        }
        if (testCountdownSec > 0) {
            CairnCard(
                color = style.emberSoft,
                borderColor = style.ember.copy(alpha = 0.45f),
                cornerRadius = style.controlCorner,
                contentPadding = PaddingValues(10.dp)
            ) {
                Text(
                    text = "$testModeLabel firing in ${testCountdownSec}s — lock your phone screen now or swipe app away to test!",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = style.emberText
                )
            }
        }
        CairnPrimaryButton(
            onClick = {
                testModeLabel = "Hard Lockscreen Test Alarm"
                testCountdownSec = 10
                onTriggerQuickTest(10, true)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(CairnIcons.Clock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Test alarm in 10 seconds", fontWeight = FontWeight.SemiBold)
        }
        CairnSecondaryButton(
            onClick = {
                testModeLabel = "10s Normal Reminder"
                testCountdownSec = 10
                onTriggerQuickTest(10, false)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(CairnIcons.Bell, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Test notification reminder in 10 seconds")
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            CairnSecondaryButton(
                onClick = {
                    val logText = onBuildDiagnosticLog()
                    clipboardManager.setText(AnnotatedString(logText))
                    onToast("Copied non-PII diagnostic log (${alarmEvents.size} events)")
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Log", fontSize = 12.sp)
            }
            CairnSecondaryButton(
                onClick = { showEventHistory = !showEventHistory },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (showEventHistory) "Hide Events" else "Events (${alarmEvents.size})", fontSize = 12.sp)
            }
        }

        if (showEventHistory) {
            CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                Text(
                    text = "Alarm diagnostic events (zero personal text)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2,
                    modifier = Modifier.semantics { heading() }
                )
                if (alarmEvents.isEmpty()) {
                    Text(
                        text = "No events recorded yet.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                } else {
                    alarmEvents.take(20).forEach { ev ->
                        Text(
                            text = "${formatEpochShort(ev.timestampMs)} • ${ev.eventType} • ${ev.alarmId}${if (ev.detail.isNotBlank()) " (${ev.detail})" else ""}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = if (ev.eventType == "error" || ev.eventType == "missed") style.danger else style.text2
                        )
                    }
                }
            }
        }
    }

    // 2. Detailed Per-Setting Diagnostic List with 1-Tap Fix Buttons
    SanctuarySectionCard(
        title = "ALARM HEALTH CHECK DIAGNOSTICS",
        actionLabel = "App Settings",
        onAction = { launchSafeSettings(context, scheduler.buildAppDetailsSettingsIntent(), scheduler) }
    ) {
        HealthCheckRow(
            title = "1. Notification Permission (Android 13+)",
            detail = when {
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ->
                    "Auto-granted on Android 12 and older (no runtime prompt). Control alerts via System App Notifications."
                health.permissions.notificationsGranted ->
                    "Runtime POST_NOTIFICATIONS permission is granted."
                else ->
                    "Blocked: without this, reminders and foreground alarm controls cannot appear. Tap Fix Notifications to grant it."
            },
            healthy = health.permissions.notificationsGranted,
            fixLabel = "Fix Notifications",
            onFix = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    runCatching {
                        requestNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }.onFailure {
                        launchSafeSettings(context, scheduler.buildNotificationSettingsIntent(), scheduler)
                    }
                } else {
                    launchSafeSettings(context, scheduler.buildNotificationSettingsIntent(), scheduler)
                }
            }
        )

        HealthCheckRow(
            title = "2. System App Notifications Enabled",
            detail = if (health.notificationsEnabledInSystem) {
                "App-wide OS notification toggle is ON."
            } else {
                "Notifications are turned off at OS level. Tap Enable in Settings and turn Allow notifications ON."
            },
            healthy = health.notificationsEnabledInSystem,
            fixLabel = "Enable in Settings",
            onFix = { launchSafeSettings(context, scheduler.buildNotificationSettingsIntent(), scheduler) }
        )

        HealthCheckRow(
            title = "3. Alarm & Reminder Channels Importance",
            detail = when {
                health.hardChannelUsable && health.normalChannelUsable ->
                    "Hard alarm & normal reminder channels are active at High importance."
                !health.hardChannelUsable ->
                    "Hard Lockscreen Alarm channel is blocked or muted. Tap Fix Channel and set importance to High with sound on."
                else ->
                    "Normal Reminders channel is disabled or silenced. Tap Fix Channel and restore High importance."
            },
            healthy = health.hardChannelUsable && health.normalChannelUsable,
            fixLabel = "Fix Channel",
            onFix = {
                val targetChannel = if (!health.hardChannelUsable) {
                    AlarmChannelManager.CHANNEL_HARD_ALARMS
                } else {
                    AlarmChannelManager.CHANNEL_NORMAL_REMINDERS
                }
                launchSafeSettings(context, scheduler.buildChannelSettingsIntent(targetChannel), scheduler)
            }
        )

        HealthCheckRow(
            title = "4. Exact Alarms Permission (Android 12–15)",
            detail = if (health.permissions.exactAlarmGranted) {
                "Allowed: uses AlarmManager.setAlarmClock() so Doze cannot delay alarms."
            } else {
                "Denied: alarms fall back to delayed inexact timing. Tap Allow Exact Alarms and enable Alarms & reminders."
            },
            healthy = health.permissions.exactAlarmGranted,
            fixLabel = "Allow Exact Alarms",
            onFix = { launchSafeSettings(context, scheduler.buildExactAlarmSettingsIntent(), scheduler) }
        )

        HealthCheckRow(
            title = "5. Full-Screen Lockscreen Alerts (Android 14+)",
            detail = when {
                Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                    "Auto-granted on Android 13 and older: hard alarms wake the lockscreen via Full-Screen Intent (no overlay permission)."
                health.permissions.fullScreenIntentGranted ->
                    "Allowed: hard alarms wake the lockscreen via Full-Screen Intent (no overlay permission)."
                else ->
                    "Denied: lockscreen wake posts a banner only. Tap Allow Full-Screen and enable Full screen intents."
            },
            healthy = health.permissions.fullScreenIntentGranted,
            fixLabel = "Allow Full-Screen",
            onFix = { launchSafeSettings(context, scheduler.buildFullScreenIntentSettingsIntent(), scheduler) }
        )

        val batteryExempt = health.permissions.ignoringBatteryOptimizations
        HealthCheckRow(
            title = "6. Battery Optimization Exemption",
            detail = if (batteryExempt) {
                "Unrestricted: system Doze exemption granted for reliable background wake."
            } else {
                "Restricted/Optimized: OS may delay background alarms after sleep. Tap Unrestrict Battery and choose Unrestricted."
            },
            healthy = batteryExempt,
            fixLabel = "Unrestrict Battery",
            onFix = { launchSafeSettings(context, scheduler.buildBatteryOptimizationSettingsIntent(), scheduler) }
        )

        HealthCheckRow(
            title = "7. Background Restriction Check",
            detail = if (!health.backgroundRestricted) {
                "Allowed to run Foreground Service in background when alarm fires."
            } else {
                "Background Restricted is ON in App Info. Tap Open App Info > App battery usage > Unrestricted."
            },
            healthy = !health.backgroundRestricted,
            fixLabel = "Open App Info",
            onFix = { launchSafeSettings(context, scheduler.buildAppDetailsSettingsIntent(), scheduler) }
        )

        val powerHealthy = !health.powerSaveModeActive || batteryExempt
        HealthCheckRow(
            title = "8. Battery Saver Mode",
            detail = when {
                !health.powerSaveModeActive -> "Battery Saver is OFF."
                batteryExempt -> "Battery Saver is ON, but app is battery-exempt (verify setAlarmClock in 10s test)."
                else -> "Battery Saver is ON without exemption — tap Battery Saver to disable it or unrestrict Cairn."
            },
            healthy = powerHealthy,
            fixLabel = "Battery Saver",
            onFix = { launchSafeSettings(context, scheduler.buildPowerSaverSettingsIntent(), scheduler) }
        )

        val dndHealthy = !health.dndActive || health.hardChannelBypassDnd
        HealthCheckRow(
            title = "9. Do Not Disturb & Bypass Status",
            detail = when {
                !health.dndActive -> "Do Not Disturb is OFF (Channel bypass DND: ${if (health.hardChannelBypassDnd) "ON" else "OFF"})."
                health.hardChannelBypassDnd -> "DND is ON, and Hard Alarms channel is allowed to bypass DND."
                else -> "DND is ON — tap Configure DND Bypass and enable Override Do Not Disturb for Hard Alarms."
            },
            healthy = dndHealthy,
            fixLabel = "Configure DND Bypass",
            onFix = {
                launchSafeSettings(
                    context,
                    scheduler.buildChannelSettingsIntent(AlarmChannelManager.CHANNEL_HARD_ALARMS),
                    scheduler
                )
            }
        )

        HealthCheckRow(
            title = "10. Alarm Audio Stream Volume",
            detail = if (!health.isAlarmVolumeZero) {
                "Alarm stream volume is ${health.alarmVolumeLevel}/${health.alarmVolumeMax}."
            } else {
                "MUTED (0/${health.alarmVolumeMax})! Tap Sound Settings and raise the Alarm volume slider so alarms are audible."
            },
            healthy = !health.isAlarmVolumeZero,
            fixLabel = "Sound Settings",
            onFix = { launchSafeSettings(context, scheduler.buildSoundSettingsIntent(), scheduler) }
        )

        HealthCheckRow(
            title = "11. Unused-App Hibernation Exemption (Android 11+)",
            detail = if (health.unusedAppHibernationExempt) {
                "Exempt: Android will not auto-pause alarms or strip permissions when unused."
            } else {
                "Pause app activity if unused is ON — tap Open App Info and turn it OFF so alarms stay active."
            },
            healthy = health.unusedAppHibernationExempt,
            fixLabel = "Open App Info",
            onFix = { launchSafeSettings(context, scheduler.buildAppDetailsSettingsIntent(), scheduler) }
        )

        CairnSecondaryButton(
            onClick = { showOemGuideModal = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Phone Battery Survival Guide (7 Brands + DND Rules)")
        }
    }

    if (showOemGuideModal) {
        Dialog(onDismissRequest = { showOemGuideModal = false }) {
            CairnCard(
                color = style.surface,
                borderColor = style.lineStrong,
                modifier = Modifier.imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Phone Settings That Stop Alarms (7 Brands)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Reference summary adapted from dontkillmyapp.com & Android OS alarm rules. Pick your phone brand below and set App Battery to Unrestricted.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )

                    listOf(
                        "Samsung (One UI 4.1 / Android 12+)" to "App Info > Battery > Unrestricted. Also open Settings > Battery and device care > Battery > Background usage limits > Never sleeping apps and add Cairn. Turn OFF Put unused apps to sleep, and allow Settings > Apps > Special access > Alarms & reminders.",
                        "Xiaomi / MIUI / HyperOS / POCO" to "App Info > Autostart ON, Battery saver > No restrictions. Also App Info > Other permissions > Show on Lock screen + Display pop-up windows while running in background. Lock app card in Recents.",
                        "Oppo / Realme (ColorOS)" to "App Info > Battery usage > Allow foreground & background activity + Allow auto-launch. Turn OFF Sleep standby optimization in Battery > More settings, and lock app in Recents.",
                        "Vivo / iQOO (FuntouchOS / OriginOS)" to "iManager / Settings > Battery > Background power consumption management > set Cairn to High background power usage. Enable Autostart in Permissions.",
                        "Huawei / Honor (EMUI / MagicOS)" to "Settings > Apps > App launch > switch Cairn to Manage manually, and enable Auto-launch, Secondary launch, and Run in background.",
                        "OnePlus (OxygenOS)" to "App Info > Battery usage > Allow background activity + Allow auto-launch. In Settings > Battery > More settings, disable Sleep standby optimization.",
                        "Google Pixel / Stock Android" to "App Info > App battery usage > Allow background usage > tap text and select Unrestricted (not Optimized). Keep Hard Alarms channel enabled to bypass Do Not Disturb.",
                        "Unused-App Hibernation (Android 11+)" to "In App Info > turn OFF 'Pause app activity if unused'. Android can revoke alarm & notification permissions after months of inactivity if enabled.",
                        "Do Not Disturb & Reminder Strength" to "Android normally lets real Clock/Alarm channels ring during DND while silencing normal reminders. Toggle 'Alarm' ON for critical Quick Alerts or choose Hard Lockscreen mode, and enable 'Override Do Not Disturb' on Hard Lockscreen Alarms channel.",
                        "Force Stop vs Swiping App Away" to "Swiping an app out of Recents preserves scheduled AlarmManager alarms. Using 'Force stop' in App Info stops all receivers & alarms until you manually open the app again."
                    ).forEach { (brand, steps) ->
                        CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                            Text(
                                text = brand,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = steps,
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CairnSecondaryButton(
                            onClick = { launchSafeSettings(context, scheduler.buildAppDetailsSettingsIntent(), scheduler) },
                            modifier = Modifier.weight(1f)
                        ) { Text("App Info", fontSize = 11.sp) }
                        CairnSecondaryButton(
                            onClick = { launchSafeSettings(context, scheduler.buildBatteryOptimizationSettingsIntent(), scheduler) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Battery", fontSize = 11.sp) }
                    }
                    CairnPrimaryButton(
                        onClick = { showOemGuideModal = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close Guide")
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthCheckRow(
    title: String,
    detail: String,
    healthy: Boolean,
    fixLabel: String,
    onFix: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val statusColor = if (healthy) style.ok else style.danger
    val statusBg = if (healthy) style.okSoft else style.dangerSoft

    CairnCard(
        color = if (healthy) style.surfaceSunken else style.dangerSoft,
        borderColor = if (healthy) style.line else style.danger.copy(alpha = 0.55f),
        cornerRadius = style.controlCorner,
        contentPadding = PaddingValues(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Icon(
                    imageVector = if (healthy) CairnIcons.CheckCircle2 else CairnIcons.AlertTriangle,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CairnTagBadge(
                        text = if (healthy) "READY" else "FIX NEEDED",
                        tint = statusColor,
                        background = statusBg,
                        border = statusColor.copy(alpha = 0.35f)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (healthy) style.text2 else style.danger
                    )
                }
            }
            if (healthy) {
                CairnSecondaryButton(
                    onClick = onFix,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Inspect", fontSize = 11.sp)
                }
            } else {
                CairnPrimaryButton(
                    onClick = onFix,
                    containerColor = style.danger,
                    contentColor = style.onPrimary,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(fixLabel, fontSize = 11.sp)
                }
            }
        }
    }
}

private fun launchSafeSettings(context: Context, intent: Intent, scheduler: NativeAlarmScheduler) {
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        runCatching {
            context.startActivity(scheduler.buildAppDetailsSettingsIntent())
        }
    }
}

private fun formatEpochShort(epochMs: Long): String {
    return runCatching {
        Instant.ofEpochMilli(epochMs)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MMM d, HH:mm:ss", Locale.US))
    }.getOrDefault(epochMs.toString())
}
