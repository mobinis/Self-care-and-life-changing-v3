package com.selfcarehero.nativeapp.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.alarms.AlarmChannelManager
import com.selfcarehero.nativeapp.alarms.AlarmHealthReport
import com.selfcarehero.nativeapp.alarms.NativeAlarmScheduler
import com.selfcarehero.nativeapp.data.AlarmEventEntity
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

    // 1. Readiness Overview & 10-Second Live Test Card
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (health.allCriticalReady) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
        border = BorderStroke(
            1.dp,
            if (health.allCriticalReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (health.allCriticalReady) Icons.Default.Security else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (health.allCriticalReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    Column {
                        Text(
                            text = if (health.allCriticalReady) "ALARM HEALTH READY" else "ACTION NEEDED FOR RELIABLE ALARMS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = if (health.allCriticalReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "${health.passedChecksCount}/${health.totalChecksCount} reliability checks passing",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        onRefresh()
                        onToast("Alarm health refreshed")
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Recheck", fontSize = 11.sp)
                }
            }

            LinearProgressIndicator(
                progress = { scoreRatio },
                modifier = Modifier.fillMaxWidth()
            )

            // Live Schedule Telemetry Strip
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val nextStr = health.nextAlarmAtMs?.let { ms ->
                        "${formatEpochShort(ms)} (${health.nextAlarmTitle ?: "Scheduled"})"
                    } ?: "None queued in AlarmManager"
                    Text("• Active queued schedules: ${health.scheduledCount} (${health.lastScheduleMode})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    Text("• Next system AlarmClock: $nextStr", style = MaterialTheme.typography.labelSmall)
                    if (health.lastRescheduledAtMs > 0L) {
                        Text("• Last rescheduled: ${formatEpochShort(health.lastRescheduledAtMs)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (health.lastFiredAtMs > 0L) {
                        Text("• Last fired: ${formatEpochShort(health.lastFiredAtMs)} — ${health.lastFiredTitle ?: "OK"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = "• Last alarm result: ${health.lastResultSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            HorizontalDivider()

            Text("LIVE PHONE VERIFICATION", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
            val preflightWarnings = buildList {
                if (!health.permissions.exactAlarmGranted) {
                    add("Exact Alarms denied -> 10s test falls back to delayed inexact timing.")
                }
                if (!health.permissions.notificationsGranted || !health.notificationsEnabledInSystem) {
                    add("Notifications disabled -> test alerts cannot be displayed.")
                }
                if (!health.permissions.fullScreenIntentGranted) {
                    add("Full-Screen Alerts denied -> lockscreen test posts banner only.")
                }
                if (health.isAlarmVolumeZero) {
                    add("Alarm Volume is 0 -> hard alarm will vibrate/flash silently.")
                }
            }
            if (preflightWarnings.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = preflightWarnings.joinToString("\n• ", prefix = "• "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
            }
            if (testCountdownSec > 0) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = "⏳ $testModeLabel firing in ${testCountdownSec}s — lock your phone screen now or swipe app away to test!",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
            }
            Button(
                onClick = {
                    testModeLabel = "Hard Lockscreen Test Alarm"
                    testCountdownSec = 10
                    onTriggerQuickTest(10, true)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Test alarm in 10 seconds", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    testModeLabel = "10s Normal Reminder"
                    testCountdownSec = 10
                    onTriggerQuickTest(10, false)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Test notification reminder in 10 seconds")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val logText = onBuildDiagnosticLog()
                        clipboardManager.setText(AnnotatedString(logText))
                        onToast("📋 Copied non-PII diagnostic log (${alarmEvents.size} events)")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Log", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Log", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { showEventHistory = !showEventHistory },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (showEventHistory) "Hide Events" else "Events (${alarmEvents.size})", fontSize = 12.sp)
                }
            }

            if (showEventHistory) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("ALARM DIAGNOSTIC EVENTS (ZERO PERSONAL TEXT)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                        if (alarmEvents.isEmpty()) {
                            Text("No events recorded yet.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            alarmEvents.take(20).forEach { ev ->
                                Text(
                                    text = "${formatEpochShort(ev.timestampMs)} • ${ev.eventType} • ${ev.alarmId}${if (ev.detail.isNotBlank()) " (${ev.detail})" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ev.eventType == "error" || ev.eventType == "missed") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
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
            detail = if (health.permissions.notificationsGranted) {
                "Runtime POST_NOTIFICATIONS permission is granted."
            } else {
                "Blocked: without this, reminders and foreground alarm controls cannot appear."
            },
            healthy = health.permissions.notificationsGranted,
            fixLabel = "Fix Notifications",
            onFix = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    requestNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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
                "Notifications are turned off at OS level for this app."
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
                    "Hard Lockscreen Alarm channel is blocked or muted in Android settings."
                else ->
                    "Normal Reminders channel is disabled or lowered to silent."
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
                "Denied: Android 12+ forces alarms into delayed inexact windows until enabled."
            },
            healthy = health.permissions.exactAlarmGranted,
            fixLabel = "Allow Exact Alarms",
            onFix = { launchSafeSettings(context, scheduler.buildExactAlarmSettingsIntent(), scheduler) }
        )

        HealthCheckRow(
            title = "5. Full-Screen Lockscreen Alerts (Android 14+)",
            detail = if (health.permissions.fullScreenIntentGranted) {
                "Allowed: hard alarms wake the lockscreen via Full-Screen Intent (no overlay permission)."
            } else {
                "Denied: lockscreen wake will only post a notification banner instead of full-screen."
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
                "Restricted/Optimized: phone may throttle background alarm start after sleep."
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
                "Background Restricted is ON in App Info — Foreground Alarm Service may be blocked."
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
                else -> "Battery Saver is ON without exemption — alarms can be deferred."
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
                else -> "DND is ON! Enable 'Override Do Not Disturb' on Hard Lockscreen Alarms channel."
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
                "MUTED (0/${health.alarmVolumeMax})! Raise Android's Alarm volume slider or hard alarms will be silent."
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
                "Pause app activity if unused is ON — disable in App Info so Android never hibernates scheduled alarms."
            },
            healthy = health.unusedAppHibernationExempt,
            fixLabel = "Open App Info",
            onFix = { launchSafeSettings(context, scheduler.buildAppDetailsSettingsIntent(), scheduler) }
        )

        OutlinedButton(
            onClick = { showOemGuideModal = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Text("Phone Battery Survival Guide (7 Brands + DND Rules)")
        }
    }

    if (showOemGuideModal) {
        Dialog(onDismissRequest = { showOemGuideModal = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Phone Settings That Stop Alarms (7 Brands)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Text(
                        "Reference summary adapted from dontkillmyapp.com & Android OS alarm rules. Pick your phone brand below and set App Battery to Unrestricted.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    listOf(
                        "Samsung (One UI)" to "App Info > Battery > Unrestricted. Also open Settings > Battery > Background usage limits > Never auto sleeping apps and add Cairn. Turn OFF Put unused apps to sleep.",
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
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(brand, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text(steps, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { launchSafeSettings(context, scheduler.buildAppDetailsSettingsIntent(), scheduler) },
                            modifier = Modifier.weight(1f)
                        ) { Text("App Info", fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = { launchSafeSettings(context, scheduler.buildBatteryOptimizationSettingsIntent(), scheduler) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Battery", fontSize = 11.sp) }
                    }
                    Button(onClick = { showOemGuideModal = false }, modifier = Modifier.fillMaxWidth()) {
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
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (healthy) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
        border = BorderStroke(
            1.dp,
            if (healthy) MaterialTheme.colorScheme.outline.copy(alpha = 0.4f) else MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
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
                    imageVector = if (healthy) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (healthy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (healthy) "READY" else "FIX NEEDED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = if (healthy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                        Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (healthy) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                    )
                }
            }
            if (healthy) {
                OutlinedButton(
                    onClick = onFix,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Inspect", fontSize = 11.sp)
                }
            } else {
                Button(
                    onClick = onFix,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.heightIn(min = 48.dp),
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
            .format(DateTimeFormatter.ofPattern("MMM d, HH:mm:ss"))
    }.getOrDefault(epochMs.toString())
}
