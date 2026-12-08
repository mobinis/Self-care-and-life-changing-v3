package com.selfcarehero.nativeapp.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.alarms.NativeAlarmScheduler
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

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
            "Settings -> Battery -> Background usage limits -> turn OFF 'Put unused apps to sleep' or add Cairn to 'Never auto sleeping apps'.",
            "Settings -> Battery -> Adaptive battery / Sleeping apps -> ensure Cairn is NOT listed under Sleeping or Deep sleeping apps."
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
            "Recent Apps -> swipe down or tap menu on Cairn -> Lock card if available."
        )
    ),
    OemGuideEntry(
        id = "vivo",
        brandLabel = "Vivo / iQOO",
        summary = "FuntouchOS / OriginOS stops alarms if High Background Power Consumption is blocked.",
        steps = listOf(
            "App Info -> Battery -> select 'Unrestricted' (or Settings -> Battery -> High background power consumption -> turn ON Cairn).",
            "iManager -> App management -> Autostart -> enable Cairn.",
            "App Info -> Permissions -> allow floating/lockscreen notifications if shown."
        )
    ),
    OemGuideEntry(
        id = "huawei",
        brandLabel = "Huawei / Honor",
        summary = "EMUI / MagicOS PowerGenie aggressively kills background alarms under automatic App Launch management.",
        steps = listOf(
            "Settings -> Battery -> App launch -> find Cairn -> switch from 'Manage automatically' to 'Manage manually'.",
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
            "Settings -> Battery -> More battery settings -> Optimize battery use -> set Cairn to 'Don't optimize'.",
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
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val detectedBrandId = remember { detectDeviceBrandId() }
    var selectedBrandId by remember { mutableStateOf(detectedBrandId) }
    val activeEntry = OEM_GUIDE_ENTRIES.firstOrNull { it.id == selectedBrandId } ?: OEM_GUIDE_ENTRIES.first()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            color = style.bg,
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = style.surface,
                    tonalElevation = 0.dp
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Phone Kill-Protection Guide",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Text(
                                    text = "Detected device: ${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    color = style.text2
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = CairnIcons.X,
                                    contentDescription = "Close Guide",
                                    tint = style.text
                                )
                            }
                        }
                        HorizontalDivider(color = style.line)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CairnCard(
                        color = style.surface,
                        borderColor = style.ember.copy(alpha = 0.45f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = CairnIcons.Smartphone,
                                contentDescription = null,
                                tint = style.emberText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Brand-Specific Battery Steps",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                        }
                        Text(
                            text = "Android phone makers add extra task killers beyond standard Doze. Pick your phone brand below and set it once (concepts referenced from dontkillmyapp.com).",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CairnPrimaryButton(
                                onClick = { launchGuideIntent(context, scheduler.buildAppDetailsSettingsIntent(), scheduler) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(CairnIcons.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open App Info", fontSize = 12.sp)
                            }
                            CairnSecondaryButton(
                                onClick = { launchGuideIntent(context, scheduler.buildBatteryOptimizationSettingsIntent(), scheduler) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(CairnIcons.Zap, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Battery List", fontSize = 12.sp)
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OEM_GUIDE_ENTRIES.forEach { entry ->
                            CairnSelectChip(
                                label = if (entry.id == detectedBrandId) "${entry.brandLabel} (This phone)" else entry.brandLabel,
                                selected = selectedBrandId == entry.id,
                                onClick = { selectedBrandId = entry.id }
                            )
                        }
                    }

                    CairnSunkenBox(
                        borderColor = style.lineStrong,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(
                            text = activeEntry.brandLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = activeEntry.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        HorizontalDivider(color = style.line)
                        activeEntry.steps.forEachIndexed { idx, step ->
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = style.text
                            )
                        }
                    }

                    // Unused-app restrictions & hibernation
                    CairnCard {
                        Text(
                            text = "Unused-App Auto-Hibernation (Android 11+)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = "If an app is not opened for 2–3 months, Android automatically revokes permissions, stops background jobs, and clears scheduled alarms. In App Info -> Unused app settings, turn OFF 'Pause app activity if unused'.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }

                    // Do Not Disturb vs "Treat as Alarm"
                    CairnCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = CairnIcons.Bell,
                                contentDescription = null,
                                tint = style.text2,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Do Not Disturb vs Reminders",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                        }
                        Text(
                            text = "• Hard Alarms use Android's Alarm Clock path (setAlarmClock) + Alarm audio stream and can bypass Do Not Disturb if 'Alarms' are allowed in DND settings.\n" +
                                "• Normal Reminders follow notification DND rules and may stay silent while DND is ON.\n" +
                                "• Tip: Turn ON 'Treat as Hard Alarm' on any important Quick/Med/Prayer alert in the Alarms tab so it rings loudly on the Alarm stream.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }

                    // OS Force-Stop limitation (Playbook 2.6 & 2.7)
                    CairnCard(
                        color = style.dangerSoft,
                        borderColor = style.danger.copy(alpha = 0.55f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = CairnIcons.AlertTriangle,
                                contentDescription = null,
                                tint = style.danger,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Android OS Limit: Force Stop",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.danger
                            )
                        }
                        Text(
                            text = "Swiping the app away from Recents is safe — scheduled alarms stay armed. However, tapping 'Force stop' inside Android App Info puts the app into a stopped state where Android cancels every alarm and blocks boot/watchdog recovery until you open the app again manually.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text
                        )
                    }

                    CairnPrimaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Done")
                    }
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
