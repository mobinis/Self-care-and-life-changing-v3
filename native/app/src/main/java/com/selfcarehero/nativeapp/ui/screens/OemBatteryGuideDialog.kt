package com.selfcarehero.nativeapp.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.alarms.NativeAlarmScheduler

private data class OemGuideEntry(
    val id: String,
    val brandLabel: String,
    val summary: String,
    val steps: List<String>
)

private val OEM_GUIDE_ENTRIES = listOf(
    OemGuideEntry(
        id = "samsung",
        brandLabel = "Samsung",
        summary = "One UI moves unused or battery-optimized apps into Sleeping / Deep Sleeping Apps, stopping alarms and background services.",
        steps = listOf(
            "App Info -> Battery -> select Unrestricted.",
            "Settings -> Battery -> Background usage limits -> turn OFF 'Put unused apps to sleep' or add Self-Care Hero to 'Never auto sleeping apps'.",
            "Settings -> Battery -> Adaptive battery / Sleeping apps -> ensure Self-Care Hero is NOT listed under Sleeping or Deep sleeping apps."
        )
    ),
    OemGuideEntry(
        id = "xiaomi",
        brandLabel = "Xiaomi / POCO",
        summary = "MIUI / HyperOS blocks lock-screen alarm UIs and background receivers unless Autostart and lock-screen popups are turned on.",
        steps = listOf(
            "App Info -> enable Autostart (or Background autostart).",
            "App Info -> Battery saver -> select 'No restrictions'.",
            "App Info -> Other permissions -> allow 'Show on Lock screen', 'Display pop-up windows while running in the background', and 'Display pop-up windows'."
        )
    ),
    OemGuideEntry(
        id = "oppo_realme",
        brandLabel = "Oppo / Realme",
        summary = "ColorOS / Realme UI pauses background wakeups shortly after the screen turns off unless auto-launch and foreground activity are allowed.",
        steps = listOf(
            "App Info -> Battery usage -> turn ON 'Allow foreground activity' and 'Allow background activity'.",
            "App Info -> Battery usage -> enable 'Allow auto launch' (Auto-launch apps).",
            "Recent Apps -> swipe down or tap menu on Self-Care Hero -> Lock card if available."
        )
    ),
    OemGuideEntry(
        id = "vivo",
        brandLabel = "Vivo / iQOO",
        summary = "FuntouchOS / OriginOS stops alarms if High Background Power Consumption is blocked.",
        steps = listOf(
            "App Info -> Battery -> select 'Unrestricted' (or Settings -> Battery -> High background power consumption -> turn ON Self-Care Hero).",
            "iManager -> App management -> Autostart -> enable Self-Care Hero.",
            "App Info -> Permissions -> allow floating/lockscreen notifications if shown."
        )
    ),
    OemGuideEntry(
        id = "huawei",
        brandLabel = "Huawei / Honor",
        summary = "EMUI / MagicOS PowerGenie aggressively kills background alarms under automatic App Launch management.",
        steps = listOf(
            "Settings -> Battery -> App launch -> find Self-Care Hero -> switch from 'Manage automatically' to 'Manage manually'.",
            "Enable all three manual toggles: Auto-launch, Secondary launch, and Run in background.",
            "Settings -> Apps -> App info -> Battery -> ensure Power usage alerts / launch stays unrestricted."
        )
    ),
    OemGuideEntry(
        id = "oneplus",
        brandLabel = "OnePlus",
        summary = "OxygenOS aggressive battery optimization & Sleep Standby Optimization can hold alarms until the screen turns on.",
        steps = listOf(
            "App Info -> Battery usage -> allow Background activity and Auto-launch.",
            "Settings -> Battery -> More battery settings -> Optimize battery use -> set Self-Care Hero to 'Don't optimize'.",
            "Turn OFF 'Sleep standby optimization' under Advanced battery settings if morning alarms arrive late."
        )
    ),
    OemGuideEntry(
        id = "pixel",
        brandLabel = "Pixel / Stock",
        summary = "Stock Android enforces Doze and App Standby buckets; setAlarmClock() wakes Doze automatically when App Battery is Unrestricted.",
        steps = listOf(
            "App Info -> App battery usage -> allow background usage -> tap 'Allow background usage' text -> choose Unrestricted.",
            "App Info -> Alarms & reminders -> verify allowed.",
            "App Info -> Notifications -> allow Full-screen intents / Lock screen alerts."
        )
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OemBatteryGuideDialog(
    scheduler: NativeAlarmScheduler,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val detectedBrandId = remember { detectDeviceBrandId() }
    var selectedBrandId by remember { mutableStateOf(detectedBrandId) }
    val activeEntry = OEM_GUIDE_ENTRIES.firstOrNull { it.id == selectedBrandId } ?: OEM_GUIDE_ENTRIES.first()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                Surface(tonalElevation = 2.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Phone Kill-Protection Guide",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                "Detected device: ${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close Guide")
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("Brand-Specific Battery Steps", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
                        }
                        Text(
                            "Android phone makers add extra task killers beyond standard Doze. Pick your phone brand below and set it once (concepts referenced from dontkillmyapp.com).",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { launchGuideIntent(context, scheduler.buildAppDetailsSettingsIntent(), scheduler) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open App Info", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { launchGuideIntent(context, scheduler.buildBatteryOptimizationSettingsIntent(), scheduler) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Battery List", fontSize = 12.sp)
                            }
                        }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OEM_GUIDE_ENTRIES.forEach { entry ->
                        FilterChip(
                            selected = selectedBrandId == entry.id,
                            onClick = { selectedBrandId = entry.id },
                            label = {
                                Text(
                                    if (entry.id == detectedBrandId) "${entry.brandLabel} (This phone)" else entry.brandLabel,
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            activeEntry.brandLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            activeEntry.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider()
                        activeEntry.steps.forEachIndexed { idx, step ->
                            Text(
                                "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Unused-app restrictions & hibernation
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Unused-App Auto-Hibernation (Android 11+)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "If an app is not opened for 2–3 months, Android automatically revokes permissions, stops background jobs, and clears scheduled alarms. In App Info -> Unused app settings, turn OFF 'Pause app activity if unused'.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // Do Not Disturb vs "Treat as Alarm"
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.NotificationsOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                "Do Not Disturb vs Reminders",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            "• Hard Alarms use Android's Alarm Clock path (setAlarmClock) + Alarm audio stream and can bypass Do Not Disturb if 'Alarms' are allowed in DND settings.\n" +
                                "• Normal Reminders follow notification DND rules and may stay silent while DND is ON.\n" +
                                "• Tip: Turn ON 'Treat as Hard Alarm' on any important Quick/Med/Prayer alert in the Alarms tab so it rings loudly on the Alarm stream.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // OS Force-Stop limitation (Playbook 2.6 & 2.7)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Text(
                                "Android OS Limit: Force Stop",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Text(
                            "Swiping the app away from Recents is safe — scheduled alarms stay armed. However, tapping 'Force stop' inside Android App Info puts the app into a stopped state where Android cancels every alarm and blocks boot/watchdog recovery until you open the app again manually.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }

                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Done")
                }
            }
        }
    }
}

private fun detectDeviceBrandId(): String {
    val maker = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
    return when {
        "samsung" in maker -> "samsung"
        "xiaomi" in maker || "redmi" in maker || "poco" in maker -> "xiaomi"
        "oppo" in maker || "realme" in maker -> "oppo_realme"
        "vivo" in maker || "iqoo" in maker -> "vivo"
        "huawei" in maker || "honor" in maker -> "huawei"
        "oneplus" in maker -> "oneplus"
        else -> "pixel"
    }
}

private fun launchGuideIntent(context: Context, intent: Intent, scheduler: NativeAlarmScheduler) {
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        runCatching { context.startActivity(scheduler.buildAppDetailsSettingsIntent()) }
    }
}
