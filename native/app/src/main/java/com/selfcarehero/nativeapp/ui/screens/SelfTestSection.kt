package com.selfcarehero.nativeapp.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.alarms.AlarmChannelManager
import com.selfcarehero.nativeapp.alarms.NativeAlarmScheduler
import com.selfcarehero.nativeapp.data.AlarmEventEntity
import com.selfcarehero.nativeapp.domain.AlarmPermissionPolicy
import com.selfcarehero.nativeapp.domain.ChecklistStatus
import com.selfcarehero.nativeapp.domain.CrashReportSnapshot
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FeatureCoverageResult
import com.selfcarehero.nativeapp.domain.GuidedAnswer
import com.selfcarehero.nativeapp.domain.GuidedQuestion
import com.selfcarehero.nativeapp.domain.GuidedTestItem
import com.selfcarehero.nativeapp.domain.LocalCrashReporter
import com.selfcarehero.nativeapp.domain.PersistedSelfTestState
import com.selfcarehero.nativeapp.domain.PhoneChecklistItem
import com.selfcarehero.nativeapp.domain.QaContractRegistry
import com.selfcarehero.nativeapp.domain.QaFindingClass
import com.selfcarehero.nativeapp.domain.QaFindingRecord
import com.selfcarehero.nativeapp.domain.QaVerificationLayer
import com.selfcarehero.nativeapp.domain.RebootProbeState
import com.selfcarehero.nativeapp.domain.ScreenTourEntry
import com.selfcarehero.nativeapp.domain.SelfTestAutoResult
import com.selfcarehero.nativeapp.domain.SelfTestEngine
import com.selfcarehero.nativeapp.domain.SelfTestFixAction
import com.selfcarehero.nativeapp.domain.SelfTestInspectorSnapshot
import com.selfcarehero.nativeapp.domain.SelfTestStatus
import com.selfcarehero.nativeapp.domain.SelfTestSummary
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.selfTestAndChecklistItems(
    viewModel: SanctuaryViewModel,
    state: PersistedSelfTestState,
    isRunning: Boolean,
    countdownSeconds: Int,
    countdownLabel: String,
    inspector: SelfTestInspectorSnapshot? = null,
    lastProbeOutput: String = "",
    recentEvents: List<AlarmEventEntity> = emptyList(),
    crashReport: CrashReportSnapshot? = null,
    onDismissCrashReport: () -> Unit = {}
) {
    val summary = SelfTestEngine.computeSummary(state)

    item(key = "selftest_summary_header") {
        SelfTestSummaryCard(
            viewModel = viewModel,
            state = state,
            summary = summary,
            isRunning = isRunning,
            countdownSeconds = countdownSeconds,
            countdownLabel = countdownLabel,
            onRunEverything = { viewModel.runEverythingSelfTest() },
            onRunAllAuto = { viewModel.runAllAutomaticSelfTests() },
            onBuildCopyReport = { viewModel.buildFullSelfTestCopyReport() },
            onToast = { viewModel.showToast(it) }
        )
    }

    val crashSummaryText = crashReport?.takeIf { it.hasCrash }?.let {
        LocalCrashReporter.formatCrashSummary(it)
    } ?: state.lastCrashSummary?.takeIf { it.isNotBlank() }

    if (!crashSummaryText.isNullOrBlank()) {
        item(key = "selftest_crash_recovery") {
            CrashRecoveryCard(
                crashSummaryText = crashSummaryText,
                activeRoute = crashReport?.activeScreenTourRoute,
                onClearCrash = onDismissCrashReport,
                onToast = { viewModel.showToast(it) }
            )
        }
    }

    val openFindings = SelfTestEngine.collectOpenFindings(state)
    if (openFindings.isNotEmpty()) {
        item(key = "selftest_open_findings") {
            OpenFindingsCard(findings = openFindings)
        }
    }

    item(key = "selftest_verification_layers") {
        QaLayersAndCoverageCard(summary = summary)
    }

    item(key = "selftest_route_contracts") {
        RouteAndHubContractCard()
    }

    item(key = "selftest_feature_coverage") {
        FeatureCoverageCard(
            features = state.featureCoverage,
            summary = summary
        )
    }

    item(key = "selftest_screen_tour") {
        ScreenTourCard(
            entries = state.screenTourResults,
            summary = summary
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

    item(key = "selftest_oem_battery_guide") {
        val style = LocalSanctuaryStyle.current
        val guide = remember {
            AlarmPermissionPolicy.resolveOemBatteryGuide(Build.MANUFACTURER.orEmpty(), Build.BRAND.orEmpty())
        }
        val context = LocalContext.current
        CairnCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "PHONE BATTERY TIPS · ${guide.vendorName.uppercase(Locale.ROOT)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.emberText
                )
                Text(
                    text = guide.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                guide.steps.forEachIndexed { idx, step ->
                    Text(
                        text = "${idx + 1}. $step",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                CairnSecondaryButton(
                    onClick = {
                        runCatching { context.startActivity(viewModel.scheduler.buildAppDetailsSettingsIntent()) }
                    }
                ) {
                    Text("Open App Info")
                }
            }
        }
    }

    item(key = "selftest_section_deep_title") {
        val style = LocalSanctuaryStyle.current
        Text(
            text = "1) DEEP ALARM TESTS AD1-AD20 (${summary.deepPassed}/${summary.deepTotal})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.emberText,
            modifier = Modifier
                .padding(top = 4.dp)
                .semantics { heading() }
        )
    }

    items(state.deepAlarmResults, key = { it.id }) { deepItem ->
        SelfTestAutoCheckCard(
            prefix = "AD",
            item = deepItem,
            scheduler = viewModel.scheduler,
            onEnsureWatchdog = { viewModel.ensureWatchdogAndRecheck() },
            onRunAll = { viewModel.runEverythingSelfTest() },
            onToast = { viewModel.showToast(it) }
        )
    }

    item(key = "selftest_section_auto_title") {
        val style = LocalSanctuaryStyle.current
        Text(
            text = "2) AUTOMATIC DEVICE CHECKS A1-A13 (${summary.autoPassed}/${summary.autoTotal})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.emberText,
            modifier = Modifier
                .padding(top = 6.dp)
                .semantics { heading() }
        )
    }

    items(state.autoResults, key = { it.id }) { autoItem ->
        SelfTestAutoCheckCard(
            prefix = "A",
            item = autoItem,
            scheduler = viewModel.scheduler,
            onEnsureWatchdog = { viewModel.ensureWatchdogAndRecheck() },
            onRunAll = { viewModel.runAllAutomaticSelfTests() },
            onToast = { viewModel.showToast(it) }
        )
    }

    item(key = "selftest_section_guided_title") {
        val style = LocalSanctuaryStyle.current
        Text(
            text = "3) GUIDED LIVE PHONE TESTS GD1-GD20 (${summary.guidedPassed}/${summary.guidedTotal})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.emberText,
            modifier = Modifier
                .padding(top = 8.dp)
                .semantics { heading() }
        )
    }

    items(state.guidedTests, key = { it.id }) { guidedItem ->
        SelfTestGuidedCard(
            prefix = "GD",
            item = guidedItem,
            onTrigger = { viewModel.triggerGuidedSelfTest(guidedItem.id) },
            onAnswer = { qId, ans -> viewModel.answerGuidedQuestion(guidedItem.id, qId, ans) }
        )
    }

    item(key = "selftest_section_checklist_title") {
        val style = LocalSanctuaryStyle.current
        Text(
            text = "4) MY PHONE CHECKLIST C1-C18 (${summary.checklistPassed}/${summary.checklistTotal})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.emberText,
            modifier = Modifier
                .padding(top = 8.dp)
                .semantics { heading() }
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
    summary: SelfTestSummary,
    isRunning: Boolean,
    countdownSeconds: Int,
    countdownLabel: String,
    onRunEverything: () -> Unit,
    onRunAllAuto: () -> Unit,
    onBuildCopyReport: () -> String,
    onToast: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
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

    CairnCard(
        color = style.surface,
        borderColor = style.lineStrong
    ) {
        Text(
            text = "Device self-test & checklist",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.emberText,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = summary.headline,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = style.text
        )
        Text(
            text = summary.fullChecklistHeadline,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = style.text
        )
        Text(
            text = summary.detailedCountsLine,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
            color = style.text2
        )
        Text(
            text = "Auto ${summary.autoPassed}/${summary.autoTotal} · Deep ${summary.deepPassed}/${summary.deepTotal} · Features ${summary.featureCovered}/${summary.featureTotal} · Legacy Tour ${summary.tourPassed}/${summary.tourTotal} · Guided ${summary.guidedPassed}/${summary.guidedTotal} · Checklist ${summary.checklistPassed}/${summary.checklistTotal}",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily),
            color = style.text2
        )
        CairnSunkenBox(
            borderColor = style.lineStrong,
            contentPadding = PaddingValues(10.dp)
        ) {
            Text(
                text = QaContractRegistry.ON_DEVICE_LIMITATION_DISCLOSURE,
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
        }
        if (state.lastAutoRunAtMs > 0L) {
            Text(
                text = "Last run: ${formatSelfTestTimestamp(state.lastAutoRunAtMs)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                color = style.text3
            )
        }
        if (isRunning) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = style.ember,
                trackColor = style.lineStrong
            )
        }
        if (countdownSeconds > 0 && countdownLabel.isNotBlank()) {
            CairnSunkenBox(
                borderColor = style.ember.copy(alpha = 0.45f),
                contentPadding = PaddingValues(10.dp)
            ) {
                Text(
                    text = "$countdownLabel — ${countdownSeconds}s left",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = style.emberText
                )
            }
        }
        CairnPrimaryButton(
            onClick = onRunEverything,
            enabled = !isRunning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isRunning) "Running full suite..." else "Run everything",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSecondaryButton(
                onClick = onRunAllAuto,
                enabled = !isRunning
            ) {
                Text("Run automatic only", fontSize = 12.sp)
            }
            CairnSecondaryButton(
                onClick = {
                    val txt = onBuildCopyReport()
                    clipboard.setText(AnnotatedString(txt))
                    onToast("Full self-test report + last 100 events copied (zero PII)")
                }
            ) {
                Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Copy report", fontSize = 12.sp)
            }
            CairnSecondaryButton(
                onClick = {
                    val txt = onBuildCopyReport()
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Cairn Native Self-Test Report")
                        putExtra(Intent.EXTRA_TEXT, txt)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, "Share Self-Test Report"))
                    }.onFailure {
                        onToast("No share target available — use Copy report")
                    }
                }
            ) {
                Icon(CairnIcons.Share2, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Share", fontSize = 12.sp)
            }
            CairnSecondaryButton(
                onClick = {
                    runCatching { exportJsonLauncher.launch("cairn-selftest-${DateTimeUtils.todayStr()}.json") }
                        .onFailure { onToast("No file picker available — use Copy report") }
                }
            ) {
                Text("Export JSON", fontSize = 12.sp)
            }
            CairnSecondaryButton(
                onClick = {
                    runCatching { exportMdLauncher.launch("cairn-selftest-${DateTimeUtils.todayStr()}.md") }
                        .onFailure { onToast("No file picker available — use Copy report") }
                }
            ) {
                Text("Export Markdown", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun CrashRecoveryCard(
    crashSummaryText: String,
    activeRoute: String?,
    onClearCrash: () -> Unit,
    onToast: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val clipboard = LocalClipboardManager.current
    CairnCard(
        color = style.dangerSoft,
        borderColor = style.danger
    ) {
        Text(
            text = "CRASH RECOVERY LOG${activeRoute?.let { " — Screen: $it" } ?: ""}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.danger
        )
        Text(
            text = crashSummaryText.take(1200),
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily),
            color = style.text
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            CairnSecondaryButton(
                onClick = {
                    clipboard.setText(AnnotatedString(crashSummaryText))
                    onToast("Crash log copied")
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Copy Crash Log", fontSize = 12.sp)
            }
            CairnPrimaryButton(
                onClick = onClearCrash,
                containerColor = style.danger,
                contentColor = style.onPrimary,
                modifier = Modifier.weight(1f)
            ) {
                Text("Clear Crash Log", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun FeatureCoverageCard(
    features: List<FeatureCoverageResult>,
    summary: SelfTestSummary
) {
    val style = LocalSanctuaryStyle.current
    var showAll by remember { mutableStateOf(false) }
    val uncoveredOrFailed = features.filter { !it.covered || it.status == SelfTestStatus.FAIL }
    val visibleItems = if (showAll) features else uncoveredOrFailed
    val progress = if (summary.featureTotal > 0) {
        summary.featureCovered.toFloat() / summary.featureTotal.toFloat()
    } else 0f

    CairnCard(
        color = style.surface,
        borderColor = if (uncoveredOrFailed.isNotEmpty()) style.danger else style.line
    ) {
        Text(
            text = "FEATURE TEST REGISTRY (${summary.featureCovered} of ${summary.featureTotal} features covered)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (uncoveredOrFailed.isNotEmpty()) style.danger else style.ok
        )
        CairnProgressTrack(
            progress = progress,
            modifier = Modifier.fillMaxWidth(),
            indicatorColor = if (uncoveredOrFailed.isNotEmpty()) style.ember else style.ok,
            trackColor = style.lineStrong
        )
        Text(
            text = "Passed: ${summary.featurePassed} · Failed: ${summary.featureFailed} · Uncovered: ${(summary.featureTotal - summary.featureCovered).coerceAtLeast(0)}",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily),
            color = style.text2
        )

        visibleItems.forEach { feat ->
            val isUncovered = !feat.covered
            val (badgeColor, badgeBg) = when {
                isUncovered || feat.status == SelfTestStatus.FAIL -> style.danger to style.dangerSoft
                feat.status == SelfTestStatus.PASS -> style.ok to style.okSoft
                else -> style.warn to style.warnSoft
            }
            val badgeText = if (isUncovered) "NOT COVERED" else feat.status.name
            CairnSunkenBox(
                borderColor = style.line,
                contentPadding = PaddingValues(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${feat.title} [${feat.paritySection}]",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    CairnTagBadge(
                        text = badgeText,
                        tint = badgeColor,
                        background = badgeBg,
                        border = badgeColor.copy(alpha = 0.35f)
                    )
                }
                Text(
                    text = feat.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
        }

        CairnSecondaryButton(
            onClick = { showAll = !showAll },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (showAll) {
                    "Show uncovered / failed only (${uncoveredOrFailed.size})"
                } else {
                    "Show all ${features.size} parity feature checks"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ScreenTourCard(
    entries: List<ScreenTourEntry>,
    summary: SelfTestSummary
) {
    val style = LocalSanctuaryStyle.current
    CairnCard {
        Text(
            text = "LEGACY 8-ROUTE SMOKE TOUR (${summary.tourPassed}/${summary.tourTotal} routes)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.emberText
        )
        Text(
            text = "Checks basic layout composition on 8 legacy routes without verifying required controls or persistence. Full 16-route & 14-hub verification requires external Android instrumentation and emulator exploration.",
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )
        entries.forEach { entry ->
            val (badgeColor, badgeBg, badgeLabel) = statusColorsAndLabel(entry.status)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = "${entry.title} (/${entry.route})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = entry.detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                CairnTagBadge(
                    text = badgeLabel,
                    tint = badgeColor,
                    background = badgeBg,
                    border = badgeColor.copy(alpha = 0.35f)
                )
            }
        }
    }
}

@Composable
private fun QaLayersAndCoverageCard(summary: SelfTestSummary) {
    val style = LocalSanctuaryStyle.current
    CairnCard {
        Text(
            text = "VERIFICATION LAYERS (A–F)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.emberText,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = "Contracts registered: ${summary.routeContractsCount} SanctuaryRoutes · ${summary.hubContractsCount} GrowthHubs. Lower layers never replace runtime proof.",
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )
        QaVerificationLayer.entries.forEach { layer ->
            val layerStatus = when (layer) {
                QaVerificationLayer.ON_DEVICE_SELF_INSPECTION -> "ON-DEVICE"
                QaVerificationLayer.UNIT_DOMAIN -> "IN-MEMORY ${summary.featurePassed}/${summary.featureTotal}"
                QaVerificationLayer.COMPOSE_ROBOLECTRIC,
                QaVerificationLayer.ANDROID_INSTRUMENTATION,
                QaVerificationLayer.MODEL_EXPLORATION,
                QaVerificationLayer.VISUAL_VERIFICATION -> "EXTERNAL CI"
            }
            val tint = if (layer == QaVerificationLayer.ON_DEVICE_SELF_INSPECTION) style.emberText else style.text2
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = layer.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = layer.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                CairnTagBadge(
                    text = layerStatus,
                    tint = tint,
                    background = style.surfaceSunken,
                    border = style.lineStrong
                )
            }
        }
    }
}

@Composable
private fun OpenFindingsCard(findings: List<QaFindingRecord>) {
    val style = LocalSanctuaryStyle.current
    var expandedId by remember { mutableStateOf<String?>(null) }
    CairnCard(borderColor = style.ember.copy(alpha = 0.45f)) {
        Text(
            text = "OPEN FINDINGS (${findings.size})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.emberText,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = "Classified as App Defect, Test Harness Defect, Infra Failure, or Inconclusive. Tap any item for evidence and repro.",
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )
        findings.take(16).forEach { f ->
            val isOpen = expandedId == f.id
            val classColor = when (f.findingClass) {
                QaFindingClass.APP_DEFECT -> style.danger
                QaFindingClass.INFRA_FAILURE -> style.emberText
                QaFindingClass.TEST_HARNESS_DEFECT -> style.warn
                QaFindingClass.INCONCLUSIVE -> style.text2
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = f.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = "${f.layer.label} · ${f.routeOrArea}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3
                        )
                    }
                    CairnTagBadge(
                        text = f.findingClass.label,
                        tint = classColor,
                        background = style.surfaceSunken,
                        border = classColor.copy(alpha = 0.35f)
                    )
                }
                CairnSecondaryButton(
                    onClick = { expandedId = if (isOpen) null else f.id },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (isOpen) "Hide details" else "View evidence & repro", fontSize = 12.sp)
                }
                if (isOpen) {
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        Text(
                            text = "Evidence: ${f.evidence}",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text
                        )
                        Text(
                            text = "Repro: ${f.reproCommand}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text2
                        )
                    }
                }
                HorizontalDivider(color = style.lineStrong.copy(alpha = 0.4f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RouteAndHubContractCard() {
    val style = LocalSanctuaryStyle.current
    var showHubs by remember { mutableStateOf(false) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    val contracts = if (showHubs) QaContractRegistry.GROWTH_HUB_CONTRACTS else QaContractRegistry.ROUTE_CONTRACTS

    CairnCard {
        Text(
            text = "RUNTIME CONTRACT REGISTRY (${QaContractRegistry.ROUTE_CONTRACTS.size} routes · ${QaContractRegistry.GROWTH_HUB_CONTRACTS.size} hubs)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.emberText,
            modifier = Modifier.semantics { heading() }
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSelectChip(
                label = "Routes (${QaContractRegistry.ROUTE_CONTRACTS.size})",
                selected = !showHubs,
                onClick = { showHubs = false; expandedId = null }
            )
            CairnSelectChip(
                label = "GrowthHubs (${QaContractRegistry.GROWTH_HUB_CONTRACTS.size})",
                selected = showHubs,
                onClick = { showHubs = true; expandedId = null }
            )
        }
        contracts.forEach { c ->
            val isOpen = expandedId == c.id
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "${c.titleAnchor} (${c.id})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = "${c.requiredControls.size} required controls · ${c.owningTestSuite}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                    CairnSecondaryButton(
                        onClick = { expandedId = if (isOpen) null else c.id },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (isOpen) "Hide" else "Contract", fontSize = 11.sp)
                    }
                }
                if (isOpen) {
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        Text(
                            text = "Controls: ${c.requiredControls.joinToString(", ") { "${it.label} [${it.role}]" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text
                        )
                        Text(
                            text = "Persistence: ${c.stateAndPersistenceExpectations}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        Text(
                            text = "Edge states: ${c.edgeStateBehavior}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        Text(
                            text = "Privacy: ${c.privacyAndDestructiveGuards}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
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
    val style = LocalSanctuaryStyle.current
    CairnCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Diagnostics lab & live inspector",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.emberText,
                modifier = Modifier.weight(1f)
            )
            CairnSecondaryButton(
                onClick = onRefreshInspector,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Refresh", fontSize = 12.sp)
            }
        }

        if (inspector != null) {
            CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                val nextStr = inspector.nextSystemAlarmClockMs?.let { formatSelfTestTimestamp(it) } ?: "none"
                Text(
                    text = "Next OS AlarmClock: $nextStr",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = "Watchdog: ${inspector.watchdogStates.ifEmpty { listOf("NONE") }.joinToString(", ")} | Pending Snoozes: ${inspector.pendingSnoozeCount}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.text2
                )
                Text(
                    text = "Room active instances: ${inspector.activeRoomInstances.size} | Direct Boot snapshot: ${inspector.directBootInstanceCount}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.text2
                )
                Text(
                    text = "Trigger drift: ${inspector.recentDriftSummary}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.emberText
                )
                Text(
                    text = "Vault dual-truth: ${inspector.vaultDriftSummary}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.text2
                )
            }
        }

        Text(
            text = "Firing Matrix & Wakeup Drift Probes",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.text
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSecondaryButton(onClick = { onFireMatrix(5, false) }) {
                Text("5s Normal", fontSize = 12.sp)
            }
            CairnSecondaryButton(onClick = { onFireMatrix(5, true) }) {
                Text("5s Hard", fontSize = 12.sp)
            }
            CairnSecondaryButton(onClick = { onFireMatrix(15, true) }) {
                Text("15s Hard", fontSize = 12.sp)
            }
            CairnSecondaryButton(onClick = { onFireMatrix(60, true) }) {
                Text("60s Hard", fontSize = 12.sp)
            }
        }

        Text(
            text = "Subsystem Verification Probes",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.text
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSecondaryButton(onClick = onProbeSoundFallback) {
                Text("Test Presets & Missing Fallback", fontSize = 12.sp)
            }
            CairnSecondaryButton(onClick = onProbeCollision) {
                Text("Test Same-Minute Collision", fontSize = 12.sp)
            }
            CairnSecondaryButton(onClick = onVisualPreview) {
                Text("Visual FSI Preview (Muted)", fontSize = 12.sp)
            }
        }

        if (lastProbeOutput.isNotBlank()) {
            CairnSunkenBox(
                borderColor = style.ember.copy(alpha = 0.45f),
                contentPadding = PaddingValues(10.dp)
            ) {
                Text(
                    text = lastProbeOutput,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = style.emberText
                )
            }
        }

        if (recentEvents.isNotEmpty()) {
            HorizontalDivider(color = style.line)
            Text(
                text = "Recent Technical Events & Trigger Drift (last ${recentEvents.take(8).size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text
            )
            recentEvents.take(8).forEach { ev ->
                Text(
                    text = "[${formatSelfTestTimestamp(ev.timestampMs)}] ${ev.eventType} (${ev.alarmId}) ${ev.detail}".trim(),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.text2
                )
            }
        }
    }
}

@Composable
private fun SelfTestAutoCheckCard(
    prefix: String,
    item: SelfTestAutoResult,
    scheduler: NativeAlarmScheduler,
    onEnsureWatchdog: () -> Unit,
    onRunAll: () -> Unit,
    onToast: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToast(if (granted) "Notification permission granted" else "Notification permission denied")
        onRunAll()
    }

    val (badgeColor, badgeBg, badgeLabel) = statusColorsAndLabel(item.status)
    val displayTitle = if (item.title.startsWith("$prefix${item.number}:")) {
        item.title
    } else {
        "$prefix${item.number}. ${item.title}"
    }

    CairnCard(
        contentPadding = PaddingValues(12.dp)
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
                StatusIcon(item.status, badgeColor)
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
            }
            CairnTagBadge(
                text = badgeLabel,
                tint = badgeColor,
                background = badgeBg,
                border = badgeColor.copy(alpha = 0.35f)
            )
        }

        Text(
            text = item.reason,
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )

        val fixAction = item.fixAction
        if (fixAction != null && item.status != SelfTestStatus.PASS) {
            CairnSecondaryButton(
                onClick = {
                    dispatchSelfTestFixAction(
                        context = context,
                        scheduler = scheduler,
                        action = fixAction,
                        requestNotifPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                runCatching { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                                    .onFailure { onToast("Could not open notification permission prompt.") }
                            }
                        },
                        onEnsureWatchdog = onEnsureWatchdog,
                        onRunAll = onRunAll,
                        onToast = onToast
                    )
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(CairnIcons.SlidersHorizontal, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(item.fixLabel ?: "Fix", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelfTestGuidedCard(
    prefix: String,
    item: GuidedTestItem,
    onTrigger: () -> Unit,
    onAnswer: (questionId: String, answer: GuidedAnswer) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val (badgeColor, badgeBg, badgeLabel) = statusColorsAndLabel(item.overallStatus)
    val displayTitle = if (item.title.startsWith("$prefix${item.number}:")) {
        item.title
    } else {
        "$prefix${item.number}. ${item.title}"
    }
    CairnCard(
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            CairnTagBadge(
                text = badgeLabel,
                tint = badgeColor,
                background = badgeBg,
                border = badgeColor.copy(alpha = 0.35f)
            )
        }

        Text(
            text = item.instructions,
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )

        CairnPrimaryButton(
            onClick = onTrigger,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(item.actionLabel, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }

        HorizontalDivider(color = style.line)

        item.questions.forEach { q: GuidedQuestion ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = q.prompt,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        GuidedAnswer.YES to "Yes",
                        GuidedAnswer.NO to "No",
                        GuidedAnswer.SKIP to "Skip"
                    ).forEach { (choice, lbl) ->
                        CairnSelectChip(
                            label = lbl,
                            selected = q.answer == choice,
                            onClick = { onAnswer(q.id, choice) },
                            isEmberHighlight = choice == GuidedAnswer.YES
                        )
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
    val style = LocalSanctuaryStyle.current
    var noteDraft by remember(item.id) { mutableStateOf(item.note) }
    val (statusColor, statusBg, statusLabel) = when (item.status) {
        ChecklistStatus.PASS -> Triple(style.ok, style.okSoft, "PASS")
        ChecklistStatus.FAIL -> Triple(style.danger, style.dangerSoft, "FAIL")
        ChecklistStatus.NOT_TRIED -> Triple(style.text2, style.surfaceSunken, "NOT TRIED")
    }

    CairnCard(
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "C${item.number}. ${item.title}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            CairnTagBadge(
                text = statusLabel,
                tint = statusColor,
                background = statusBg,
                border = statusColor.copy(alpha = 0.35f)
            )
        }

        Text(
            text = item.howTo,
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )

        if (item.id == SelfTestEngine.CHECKLIST_C02_REBOOT_AFTER_UNLOCK ||
            item.id == SelfTestEngine.CHECKLIST_C01_REBOOT_BEFORE_UNLOCK
        ) {
            CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                Text(
                    text = "Reboot Probe: ${rebootProbe.summary}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CairnPrimaryButton(
                        onClick = onArm3MinReboot,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Set 3-Min Reboot Alarm", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    CairnSecondaryButton(
                        onClick = onCheckRebootLog,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Check Reboot Log", fontSize = 11.sp)
                    }
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                ChecklistStatus.NOT_TRIED to "Not tried",
                ChecklistStatus.PASS to "Pass",
                ChecklistStatus.FAIL to "Fail"
            ).forEach { (st, lbl) ->
                CairnSelectChip(
                    label = lbl,
                    selected = item.status == st,
                    onClick = { onStatusChange(st) },
                    isEmberHighlight = st == ChecklistStatus.PASS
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
            shape = RoundedCornerShape(style.controlCorner),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = style.text,
                unfocusedTextColor = style.text,
                focusedBorderColor = style.ember,
                unfocusedBorderColor = style.lineStrong,
                focusedContainerColor = style.surfaceSunken,
                unfocusedContainerColor = style.surfaceSunken
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        )
    }
}

@Composable
private fun StatusIcon(status: SelfTestStatus, tint: Color) {
    val vector = when (status) {
        SelfTestStatus.PASS -> CairnIcons.CheckCircle2
        SelfTestStatus.FAIL,
        SelfTestStatus.NEEDS_ATTENTION,
        SelfTestStatus.COULD_NOT_RUN,
        SelfTestStatus.NOT_RUN -> CairnIcons.AlertTriangle
    }
    Icon(vector, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
}

@Composable
private fun statusColorsAndLabel(status: SelfTestStatus): Triple<Color, Color, String> {
    val style = LocalSanctuaryStyle.current
    return when (status) {
        SelfTestStatus.PASS -> Triple(style.ok, style.okSoft, "PASS")
        SelfTestStatus.FAIL -> Triple(style.danger, style.dangerSoft, "FAIL")
        SelfTestStatus.NEEDS_ATTENTION -> Triple(style.warn, style.warnSoft, "NEEDS ATTENTION")
        SelfTestStatus.COULD_NOT_RUN -> Triple(style.danger, style.dangerSoft, "COULD NOT RUN")
        SelfTestStatus.NOT_RUN -> Triple(style.text2, style.surfaceSunken, "NOT RUN")
    }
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
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US))
}.getOrDefault(epochMs.toString())
