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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.alarms.AlarmChannelManager
import com.selfcarehero.nativeapp.alarms.NativeAlarmScheduler
import com.selfcarehero.nativeapp.data.AlarmEventEntity
import com.selfcarehero.nativeapp.domain.ChecklistStatus
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.GuidedAnswer
import com.selfcarehero.nativeapp.domain.GuidedQuestion
import com.selfcarehero.nativeapp.domain.GuidedTestItem
import com.selfcarehero.nativeapp.domain.PersistedSelfTestState
import com.selfcarehero.nativeapp.domain.PhoneChecklistItem
import com.selfcarehero.nativeapp.domain.RebootProbeState
import com.selfcarehero.nativeapp.domain.SelfTestAutoResult
import com.selfcarehero.nativeapp.domain.SelfTestEngine
import com.selfcarehero.nativeapp.domain.SelfTestFixAction
import com.selfcarehero.nativeapp.domain.SelfTestInspectorSnapshot
import com.selfcarehero.nativeapp.domain.SelfTestStatus
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.selfTestAndChecklistItems(
    viewModel: SanctuaryViewModel,
    state: PersistedSelfTestState,
    isRunning: Boolean,
    countdownSeconds: Int,
    countdownLabel: String,
    inspector: SelfTestInspectorSnapshot? = null,
    lastProbeOutput: String = "",
    recentEvents: List<AlarmEventEntity> = emptyList()
) {
    val summary = SelfTestEngine.computeSummary(state)

    item(key = "selftest_summary_header") {
        SelfTestSummaryCard(
            viewModel = viewModel,
            state = state,
            summaryHeadline = summary.headline,
            summaryBreakdown = "Auto ${summary.autoPassed}/${summary.autoTotal} · Guided ${summary.guidedPassed}/${summary.guidedTotal} · Checklist ${summary.checklistPassed}/${summary.checklistTotal}",
            isRunning = isRunning,
            countdownSeconds = countdownSeconds,
            countdownLabel = countdownLabel,
            onRunAllAuto = { viewModel.runAllAutomaticSelfTests() },
            onBuildCopyReport = { viewModel.buildFullSelfTestCopyReport() },
            onToast = { viewModel.showToast(it) }
        )
    }

    item(key = "selftest_diagnostics_lab") {
        SelfTestDiagnosticsLabCard(
            inspector = inspector,
            lastProbeOutput = lastProbeOutput,
            recentEvents = recentEvents,
            onRefreshInspector = { viewModel.refreshSelfTestInspector() },
            onFireMatrix = { delaySec, hardMode -> viewModel.triggerFiringMatrixTest(delaySec, hardMode) },
            onProbeSoundFallback = { viewModel.runSoundAndFallbackProbe() },
            onProbeCollision = { viewModel.runSameMinuteCollisionProbe() },
            onVisualPreview = { viewModel.launchLockscreenFsiVisualPreview() }
        )
    }

    item(key = "selftest_section_auto_title") {
        Text(
            text = "A) AUTOMATIC DEVICE CHECKS (${summary.autoPassed}/${summary.autoTotal})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 4.dp)
        )
    }

    items(state.autoResults, key = { it.id }) { autoItem ->
        SelfTestAutoCheckCard(
            item = autoItem,
            scheduler = viewModel.scheduler,
            onEnsureWatchdog = { viewModel.ensureWatchdogAndRecheck() },
            onRunAll = { viewModel.runAllAutomaticSelfTests() },
            onToast = { viewModel.showToast(it) }
        )
    }

    item(key = "selftest_section_guided_title") {
        Text(
            text = "B) GUIDED LIVE PHONE TESTS (${summary.guidedPassed}/${summary.guidedTotal})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 8.dp)
        )
    }

    items(state.guidedTests, key = { it.id }) { guidedItem ->
        SelfTestGuidedCard(
            item = guidedItem,
            onTrigger = { viewModel.triggerGuidedSelfTest(guidedItem.id) },
            onAnswer = { qId, ans -> viewModel.answerGuidedQuestion(guidedItem.id, qId, ans) }
        )
    }

    item(key = "selftest_section_checklist_title") {
        Text(
            text = "C) MY PHONE CHECKLIST (${summary.checklistPassed}/${summary.checklistTotal})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 8.dp)
        )
    }

    items(state.checklist, key = { it.id }) { checkItem ->
        SelfTestChecklistCard(
            item = checkItem,
            rebootProbe = state.rebootProbe,
            onStatusChange = { status -> viewModel.setChecklistItemStatus(checkItem.id, status) },
            onNoteChange = { note -> viewModel.updateChecklistItemNote(checkItem.id, note) },
            onArm3MinReboot = { viewModel.arm3MinRebootProbe() },
            onCheckRebootLog = { viewModel.check3MinRebootProbeLog() }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelfTestSummaryCard(
    viewModel: SanctuaryViewModel,
    state: PersistedSelfTestState,
    summaryHeadline: String,
    summaryBreakdown: String,
    isRunning: Boolean,
    countdownSeconds: Int,
    countdownLabel: String,
    onRunAllAuto: () -> Unit,
    onBuildCopyReport: () -> String,
    onToast: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportDiagnosticReportToUri(uri, asJson = true)
        }
    }
    val exportMdLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            viewModel.exportDiagnosticReportToUri(uri, asJson = false)
        }
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "DEVICE SELF-TEST & CHECKLIST",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = summaryHeadline,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black
            )
            Text(
                text = summaryBreakdown,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (state.lastAutoRunAtMs > 0L) {
                Text(
                    text = "Last automatic run: ${formatSelfTestTimestamp(state.lastAutoRunAtMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isRunning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (countdownSeconds > 0 && countdownLabel.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = "⏳ $countdownLabel — ${countdownSeconds}s left",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().padding(10.dp)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onRunAllAuto,
                    enabled = !isRunning,
                    modifier = Modifier.weight(1.3f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isRunning) "Running..." else "Run all automatic tests",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = {
                        val txt = onBuildCopyReport()
                        clipboard.setText(AnnotatedString(txt))
                        onToast("Full self-test report + last 100 events copied (zero PII)")
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy report", fontSize = 12.sp)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        exportJsonLauncher.launch("selfcare-hero-selftest-${DateTimeUtils.todayStr()}.json")
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Export JSON", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = {
                        exportMdLauncher.launch("selfcare-hero-selftest-${DateTimeUtils.todayStr()}.md")
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Export Markdown", fontSize = 12.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelfTestDiagnosticsLabCard(
    inspector: SelfTestInspectorSnapshot?,
    lastProbeOutput: String,
    recentEvents: List<AlarmEventEntity>,
    onRefreshInspector: () -> Unit,
    onFireMatrix: (delaySec: Int, hardMode: Boolean) -> Unit,
    onProbeSoundFallback: () -> Unit,
    onProbeCollision: () -> Unit,
    onVisualPreview: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DIAGNOSTICS LAB & LIVE INSPECTOR",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedButton(
                    onClick = onRefreshInspector,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Refresh", fontSize = 12.sp)
                }
            }

            if (inspector != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val nextStr = inspector.nextSystemAlarmClockMs?.let { formatSelfTestTimestamp(it) } ?: "none"
                        Text("Next OS AlarmClock: $nextStr", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Watchdog: ${inspector.watchdogStates.ifEmpty { listOf("NONE") }.joinToString(", ")} | Pending Snoozes: ${inspector.pendingSnoozeCount}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            "Room active instances: ${inspector.activeRoomInstances.size} | Direct Boot snapshot: ${inspector.directBootInstanceCount}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            "Trigger drift: ${inspector.recentDriftSummary}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Text(
                text = "Firing Matrix & Wakeup Drift Probes",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(onClick = { onFireMatrix(5, false) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("5s Normal", fontSize = 12.sp)
                }
                OutlinedButton(onClick = { onFireMatrix(5, true) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("5s Hard", fontSize = 12.sp)
                }
                OutlinedButton(onClick = { onFireMatrix(15, true) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("15s Hard", fontSize = 12.sp)
                }
                OutlinedButton(onClick = { onFireMatrix(60, true) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("60s Hard", fontSize = 12.sp)
                }
            }

            Text(
                text = "Subsystem Verification Probes",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(onClick = onProbeSoundFallback, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Test Presets & Missing Fallback", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onProbeCollision, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Test Same-Minute Collision", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onVisualPreview, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Visual FSI Preview (Muted)", fontSize = 12.sp)
                }
            }

            if (lastProbeOutput.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = lastProbeOutput,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth().padding(10.dp)
                    )
                }
            }

            if (recentEvents.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Recent Technical Events & Trigger Drift (last ${recentEvents.take(8).size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                recentEvents.take(8).forEach { ev ->
                    Text(
                        text = "[${formatSelfTestTimestamp(ev.timestampMs)}] ${ev.eventType} (${ev.alarmId}) ${ev.detail}".trim(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SelfTestAutoCheckCard(
    item: SelfTestAutoResult,
    scheduler: NativeAlarmScheduler,
    onEnsureWatchdog: () -> Unit,
    onRunAll: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToast(if (granted) "Notification permission granted" else "Notification permission denied")
        onRunAll()
    }

    val (badgeColor, badgeLabel) = statusColorAndLabel(item.status)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StatusIcon(item.status, badgeColor)
                    Text(
                        text = "${item.number}. ${item.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = item.reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val fixAction = item.fixAction
            if (fixAction != null && item.status != SelfTestStatus.PASS) {
                OutlinedButton(
                    onClick = {
                        dispatchSelfTestFixAction(
                            context = context,
                            scheduler = scheduler,
                            action = fixAction,
                            requestNotifPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onEnsureWatchdog = onEnsureWatchdog,
                            onRunAll = onRunAll,
                            onToast = onToast
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(item.fixLabel ?: "Fix", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelfTestGuidedCard(
    item: GuidedTestItem,
    onTrigger: () -> Unit,
    onAnswer: (questionId: String, answer: GuidedAnswer) -> Unit
) {
    val (badgeColor, badgeLabel) = statusColorAndLabel(item.overallStatus)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "B${item.number}. ${item.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = item.instructions,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onTrigger,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(item.actionLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            HorizontalDivider()

            item.questions.forEach { q: GuidedQuestion ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = q.prompt,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            GuidedAnswer.YES to "Yes",
                            GuidedAnswer.NO to "No",
                            GuidedAnswer.SKIP to "Skip"
                        ).forEach { (choice, lbl) ->
                            FilterChip(
                                selected = q.answer == choice,
                                onClick = { onAnswer(q.id, choice) },
                                label = { Text(lbl, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelfTestChecklistCard(
    item: PhoneChecklistItem,
    rebootProbe: RebootProbeState,
    onStatusChange: (ChecklistStatus) -> Unit,
    onNoteChange: (String) -> Unit,
    onArm3MinReboot: () -> Unit,
    onCheckRebootLog: () -> Unit
) {
    var noteDraft by remember(item.id) { mutableStateOf(item.note) }
    val statusColor = when (item.status) {
        ChecklistStatus.PASS -> Color(0xFF1E7E4E)
        ChecklistStatus.FAIL -> MaterialTheme.colorScheme.error
        ChecklistStatus.NOT_TRIED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "C${item.number}. ${item.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = when (item.status) {
                            ChecklistStatus.PASS -> "PASS"
                            ChecklistStatus.FAIL -> "FAIL"
                            ChecklistStatus.NOT_TRIED -> "NOT TRIED"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = item.howTo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (item.id == SelfTestEngine.CHECKLIST_C02_REBOOT_AFTER_UNLOCK ||
                item.id == SelfTestEngine.CHECKLIST_C01_REBOOT_BEFORE_UNLOCK
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Reboot Probe: ${rebootProbe.summary}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onArm3MinReboot,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Set 3-Min Reboot Alarm", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onCheckRebootLog,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Check Reboot Log", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    ChecklistStatus.NOT_TRIED to "Not tried",
                    ChecklistStatus.PASS to "Pass",
                    ChecklistStatus.FAIL to "Fail"
                ).forEach { (st, lbl) ->
                    FilterChip(
                        selected = item.status == st,
                        onClick = { onStatusChange(st) },
                        label = { Text(lbl, fontSize = 11.sp) }
                    )
                }
            }

            OutlinedTextField(
                value = noteDraft,
                onValueChange = {
                    noteDraft = it
                    onNoteChange(it)
                },
                label = { Text("Note (saved on device; omitted from Copy report)") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StatusIcon(status: SelfTestStatus, tint: Color) {
    val vector = when (status) {
        SelfTestStatus.PASS -> Icons.Default.CheckCircle
        SelfTestStatus.FAIL -> Icons.Default.Error
        SelfTestStatus.NEEDS_ATTENTION,
        SelfTestStatus.COULD_NOT_RUN,
        SelfTestStatus.NOT_RUN -> Icons.Default.Warning
    }
    Icon(vector, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
}

@Composable
private fun statusColorAndLabel(status: SelfTestStatus): Pair<Color, String> = when (status) {
    SelfTestStatus.PASS -> Color(0xFF1E7E4E) to "PASS"
    SelfTestStatus.FAIL -> MaterialTheme.colorScheme.error to "FAIL"
    SelfTestStatus.NEEDS_ATTENTION -> Color(0xFFB76E00) to "NEEDS ATTENTION"
    SelfTestStatus.COULD_NOT_RUN -> MaterialTheme.colorScheme.error to "COULD NOT RUN"
    SelfTestStatus.NOT_RUN -> MaterialTheme.colorScheme.onSurfaceVariant to "NOT RUN"
}

private fun dispatchSelfTestFixAction(
    context: Context,
    scheduler: NativeAlarmScheduler,
    action: SelfTestFixAction,
    requestNotifPermission: () -> Unit,
    onEnsureWatchdog: () -> Unit,
    onRunAll: () -> Unit,
    onToast: (String) -> Unit
) {
    fun launchSettings(intent: Intent) {
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching { context.startActivity(scheduler.buildAppDetailsSettingsIntent()) }
                .onFailure { onToast("Unable to open Android Settings on this device") }
        }
    }

    when (action) {
        SelfTestFixAction.RUN_AUTO_TESTS -> onRunAll()
        SelfTestFixAction.REQUEST_NOTIFICATION_PERMISSION -> requestNotifPermission()
        SelfTestFixAction.OPEN_NOTIFICATION_SETTINGS -> launchSettings(scheduler.buildNotificationSettingsIntent())
        SelfTestFixAction.OPEN_EXACT_ALARM_SETTINGS -> launchSettings(scheduler.buildExactAlarmSettingsIntent())
        SelfTestFixAction.OPEN_FULL_SCREEN_INTENT_SETTINGS -> launchSettings(scheduler.buildFullScreenIntentSettingsIntent())
        SelfTestFixAction.OPEN_HARD_CHANNEL_SETTINGS -> launchSettings(scheduler.buildChannelSettingsIntent(AlarmChannelManager.CHANNEL_HARD_ALARMS))
        SelfTestFixAction.OPEN_NORMAL_CHANNEL_SETTINGS -> launchSettings(scheduler.buildChannelSettingsIntent(AlarmChannelManager.CHANNEL_NORMAL_REMINDERS))
        SelfTestFixAction.OPEN_BATTERY_OPTIMIZATION_SETTINGS -> launchSettings(scheduler.buildBatteryOptimizationSettingsIntent())
        SelfTestFixAction.OPEN_SOUND_SETTINGS -> launchSettings(scheduler.buildSoundSettingsIntent())
        SelfTestFixAction.OPEN_POWER_SAVER_SETTINGS -> launchSettings(scheduler.buildPowerSaverSettingsIntent())
        SelfTestFixAction.OPEN_APP_DETAILS_SETTINGS -> launchSettings(scheduler.buildAppDetailsSettingsIntent())
        SelfTestFixAction.ENSURE_WATCHDOG_WORK -> onEnsureWatchdog()
    }
}

private fun formatSelfTestTimestamp(epochMs: Long): String = runCatching {
    Instant.ofEpochMilli(epochMs)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
}.getOrDefault(epochMs.toString())
