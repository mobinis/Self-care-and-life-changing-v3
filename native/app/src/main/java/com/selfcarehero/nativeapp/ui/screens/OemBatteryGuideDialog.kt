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
import com.selfcarehero.nativeapp.domain.OemBatteryGuideCatalog
import com.selfcarehero.nativeapp.domain.OemBrandId
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OemBatteryGuideDialog(
    scheduler: NativeAlarmScheduler,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val detectedBrandId = remember {
        OemBatteryGuideCatalog.detectSuggestedBrand(Build.MANUFACTURER, Build.BRAND)
    }
    var selectedBrandId by remember { mutableStateOf(detectedBrandId) }
    val activeEntry = remember(selectedBrandId) {
        OemBatteryGuideCatalog.findById(selectedBrandId)
    }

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
                        OemBatteryGuideCatalog.brands.forEach { entry ->
                            CairnSelectChip(
                                label = if (entry.id == detectedBrandId) "${entry.brandTitle} (This phone)" else entry.brandTitle,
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
                            text = activeEntry.brandTitle,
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

                    OemBatteryGuideCatalog.systemRules.forEach { rule ->
                        val isDanger = rule.id == "force_stop_limit"
                        CairnCard(
                            color = if (isDanger) style.dangerSoft else null,
                            borderColor = if (isDanger) style.danger.copy(alpha = 0.55f) else null
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDanger) CairnIcons.AlertTriangle else if (rule.id == "do_not_disturb") CairnIcons.Bell else CairnIcons.Shield,
                                    contentDescription = null,
                                    tint = if (isDanger) style.danger else style.text2,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = rule.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDanger) style.danger else style.text
                                )
                            }
                            Text(
                                text = "${rule.summary}\n${rule.actionHint}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDanger) style.text else style.text2
                            )
                        }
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

private fun launchGuideIntent(context: Context, intent: Intent, scheduler: NativeAlarmScheduler) {
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        runCatching { context.startActivity(scheduler.buildAppDetailsSettingsIntent()) }
    }
}
