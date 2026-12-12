package com.selfcarehero.nativeapp.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.plugins.AiDraftValidationPreview
import com.selfcarehero.nativeapp.plugins.BuilderCompatibilityReport
import com.selfcarehero.nativeapp.plugins.BuilderDropPlacement
import com.selfcarehero.nativeapp.plugins.BuilderOutlineOp
import com.selfcarehero.nativeapp.plugins.BuilderPropertyFieldKind
import com.selfcarehero.nativeapp.plugins.BuilderPropertySpec
import com.selfcarehero.nativeapp.plugins.DeleteImpactReport
import com.selfcarehero.nativeapp.plugins.DeterministicRuleDistiller
import com.selfcarehero.nativeapp.plugins.DraftHistoryCheckpoint
import com.selfcarehero.nativeapp.plugins.DraftLoadIntoBuilderResult
import com.selfcarehero.nativeapp.plugins.EditorCanvasMode
import com.selfcarehero.nativeapp.plugins.ExportContextPreview
import com.selfcarehero.nativeapp.plugins.InstalledPluginRecord
import com.selfcarehero.nativeapp.plugins.OrphanedPluginDataSummary
import com.selfcarehero.nativeapp.plugins.PluginActionExecutionContext
import com.selfcarehero.nativeapp.plugins.PluginAppearanceAndMediaEngine
import com.selfcarehero.nativeapp.plugins.PluginAppearancePackBundle
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginHostCommandTrigger
import com.selfcarehero.nativeapp.plugins.PluginInstanceState
import com.selfcarehero.nativeapp.plugins.PluginInterpreter
import com.selfcarehero.nativeapp.plugins.PluginLifecycleState
import com.selfcarehero.nativeapp.plugins.PluginNodeDef
import com.selfcarehero.nativeapp.plugins.PluginNodeType
import com.selfcarehero.nativeapp.plugins.PluginRecordItem
import com.selfcarehero.nativeapp.plugins.PluginRenderResult
import com.selfcarehero.nativeapp.plugins.PluginRenderedNode
import com.selfcarehero.nativeapp.plugins.PluginScreenPhase
import com.selfcarehero.nativeapp.plugins.PluginScreenRouteDef
import com.selfcarehero.nativeapp.plugins.PluginSimulationPreset
import com.selfcarehero.nativeapp.plugins.PluginSlotId
import com.selfcarehero.nativeapp.plugins.PluginThemeTokenRegistry
import com.selfcarehero.nativeapp.plugins.PluginTier2SearchEngine
import com.selfcarehero.nativeapp.plugins.PluginValidationIssue
import com.selfcarehero.nativeapp.plugins.PluginValueType
import com.selfcarehero.nativeapp.plugins.PluginVariableDef
import com.selfcarehero.nativeapp.plugins.PluginVisualBuilderEngine
import com.selfcarehero.nativeapp.plugins.PluginVisualEditorEngine
import com.selfcarehero.nativeapp.plugins.PreExportGateReport
import com.selfcarehero.nativeapp.plugins.SearchQueryOptions
import com.selfcarehero.nativeapp.plugins.WatchDialPreset
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.AppearanceAndMediaStudioSection
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnKickerHeader
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PluginsManagerScreen(
    viewModel: SanctuaryViewModel,
    onOpenRunner: (String) -> Unit,
    onOpenVisualEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val registry by viewModel.pluginRegistry.collectAsState()
    val orphanedData by viewModel.orphanedPluginData.collectAsState()
    val pendingReport by viewModel.pendingStagedPluginReport.collectAsState()
    val pendingRelink by viewModel.pendingRelinkPreview.collectAsState()
    val pendingDataImport by viewModel.pendingDataImportPreview.collectAsState()
    val exportPreview by viewModel.pluginDataExportPreview.collectAsState()
    val exportContextPreview by viewModel.exportContextPreview.collectAsState()
    val pendingAiDraftPreview by viewModel.pendingAiDraftPreview.collectAsState()
    val pluginsStudioTab by viewModel.pluginsStudioTab.collectAsState()
    val discoveredAppearanceCatalog by viewModel.discoveredAppearanceCatalog.collectAsState()
    val latestTodayProjection by viewModel.latestTodayProjection.collectAsState()
    val latestTimeBlockProjection by viewModel.latestTimeBlockProjection.collectAsState()
    val activeAppearanceSelection by viewModel.activeAppearanceSelection.collectAsState()
    val activeThemePack by viewModel.activeThemePack.collectAsState()
    val lastThemeAuditReport by viewModel.lastThemeAuditReport.collectAsState()
    val resolvedFontScale by viewModel.resolvedFontScale.collectAsState()
    val resolvedMotionRuntime by viewModel.resolvedMotionRuntime.collectAsState()
    val lastRingtoneStatusMessage by viewModel.lastRingtoneStatusMessage.collectAsState()
    val hostProfile = viewModel.hostCompatibilityProfile
    val clipboard = LocalClipboardManager.current

    var backupImportText by rememberSaveable { mutableStateOf("") }
    var backupImportError by rememberSaveable { mutableStateOf<String?>(null) }
    var uninstallConfirmTarget by remember { mutableStateOf<InstalledPluginRecord?>(null) }
    var orphanDeleteConfirmTarget by remember { mutableStateOf<OrphanedPluginDataSummary?>(null) }
    var showImportAiDraftDialog by rememberSaveable { mutableStateOf(false) }

    val openZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importPluginZipFromUri(uri)
    }

    val openFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) viewModel.importPluginFolderFromTreeUri(treeUri)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
            .imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        item {
            CairnSunkenBox(contentPadding = PaddingValues(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "library" to "Add-On Library & Slots",
                        "appearance" to "Appearance & Media Packs"
                    ).forEach { (tabId, tabLabel) ->
                        val isTabActive = pluginsStudioTab == tabId
                        Surface(
                            shape = RoundedCornerShape(style.smallCorner),
                            color = if (isTabActive) style.primary else style.surfaceSunken,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.smallCorner))
                                .clickable(role = Role.Tab) { viewModel.setPluginsStudioTab(tabId) }
                                .semantics {
                                    role = Role.Tab
                                    selected = isTabActive
                                    contentDescription = tabLabel
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = tabLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isTabActive) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isTabActive) style.onPrimary else style.text2
                                )
                            }
                        }
                    }
                }
            }
        }

        if (pluginsStudioTab == "appearance") {
            item(key = "appearance-media-studio") {
                AppearanceAndMediaStudioSection(
                    selection = activeAppearanceSelection,
                    activeThemePack = activeThemePack,
                    themeAudit = lastThemeAuditReport,
                    resolvedFontScale = resolvedFontScale,
                    resolvedMotion = resolvedMotionRuntime,
                    ringtoneStatusMessage = lastRingtoneStatusMessage,
                    onSelectThemePack = { viewModel.selectThemePack(it) },
                    onTestLowContrast = { viewModel.runContrastRollbackSelfTest(testLowContrast = true) },
                    onRestoreCrispInk = { viewModel.selectThemePack("ink_ember_classic") },
                    onSelectFontPack = { viewModel.selectFontPack(it) },
                    onUpdateFontScale = { viewModel.updateFontScale(it) },
                    onSelectMotionPack = { viewModel.selectMotionPack(it) },
                    onToggleReducedMotion = { viewModel.toggleReducedMotion(it) },
                    onPreviewTone = { viewModel.previewMindfulnessTone(it) },
                    onAssignMindfulnessCue = { viewModel.assignMindfulnessCue(it, isAlarmChannelTarget = false) },
                    onSelectWatchDial = { viewModel.selectWatchDialPreview(it) },
                    onResetDefaults = { viewModel.resetAppearanceDefaults() },
                    catalog = discoveredAppearanceCatalog,
                    todayProjection = latestTodayProjection,
                    timeBlockProjection = latestTimeBlockProjection
                )
            }
        }

        if (pluginsStudioTab != "appearance") {
            item {
            CairnCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Offline Plugin & Add-On Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "API v${hostProfile.pluginApiVersion} • Host v${hostProfile.hostVersionName} (${hostProfile.hostVersionCode}) • Declarative schema only",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                    CairnSunkenBox(
                        cornerRadius = style.controlCorner,
                        contentPadding = PaddingValues(9.dp),
                        modifier = Modifier.width(40.dp)
                    ) {
                        Icon(
                            imageVector = CairnIcons.Puzzle,
                            contentDescription = null,
                            tint = style.emberText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                CairnSunkenBox(
                    borderColor = style.ember.copy(alpha = 0.3f),
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Text(
                        text = "Protected boundaries enforced: zero code execution, zero WebView, zero internet permissions, zero alarm or Room table mutations.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.emberText
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnPrimaryButton(onClick = onOpenVisualEditor) {
                        Icon(CairnIcons.Edit3, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Visual Drag & Drop Builder")
                    }
                    CairnSecondaryButton(onClick = { viewModel.loadBundledSamplePlugin() }) {
                        Icon(CairnIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Load Sample .bloomplugin")
                    }
                    CairnSecondaryButton(
                        onClick = { openZipLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }
                    ) {
                        Icon(CairnIcons.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import .bloomplugin")
                    }
                    CairnSecondaryButton(onClick = { openFolderLauncher.launch(null) }) {
                        Icon(CairnIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import Folder")
                    }
                    CairnSecondaryButton(onClick = { viewModel.prepareExportContextPreview() }) {
                        Icon(CairnIcons.FileText, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export Context")
                    }
                    CairnSecondaryButton(onClick = { showImportAiDraftDialog = true }) {
                        Icon(CairnIcons.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import AI Draft")
                    }
                }

                HorizontalDivider(color = style.line)
                Text(
                    text = "Bundled Offline Reference Hubs (Tier 1 & Tier 2 — zero AI, zero network):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "psycho-cybernetics.bloomplugin" to "Psycho-Cybernetics (T2)",
                        "second-brain.bloomplugin" to "Second Brain Notes (T2)",
                        "journal-hub.bloomplugin" to "Journal Hub (T2)"
                    ).forEach { (assetName, label) ->
                        CairnSecondaryButton(onClick = { viewModel.loadBundledSamplePlugin(assetName) }) {
                            Icon(CairnIcons.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Staged validation / permission confirmation panel
        pendingReport?.let { report ->
            item {
                val manifest = report.manifest
                val selectedCaps = remember(report.manifestSha256) {
                    mutableStateMapOf<String, Boolean>().apply {
                        manifest?.requestedCapabilities?.forEach { put(it, true) }
                    }
                }
                CairnCard(
                    color = if (report.valid) style.surface else style.dangerSoft,
                    borderColor = if (report.valid) style.ember.copy(alpha = 0.5f) else style.danger.copy(alpha = 0.6f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (report.valid) {
                                "Staged Add-On Ready: ${manifest?.displayName ?: "Package"} v${manifest?.version ?: ""}"
                            } else {
                                "Validation Blocked Package"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (report.valid) style.text else style.danger,
                            modifier = Modifier.semantics { heading() }
                        )

                        if (report.isDevelopmentWarningRequired) {
                            CairnSunkenBox(
                                borderColor = style.warn.copy(alpha = 0.45f),
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        CairnIcons.AlertTriangle,
                                        contentDescription = null,
                                        tint = style.warn,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Local unsigned development package — verify requested permissions carefully before activating.",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                }
                            }
                        }

                        if (!report.valid) {
                            report.issues.filter { it.severity == "error" }.forEach { issue ->
                                Text(
                                    text = "• [${issue.code}] ${issue.message}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.danger
                                )
                            }
                            CairnSecondaryButton(
                                onClick = { viewModel.dismissStagedPlugin() },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Dismiss Rejected Package") }
                        } else if (manifest != null) {
                            Text(
                                text = "Data effect: ${report.dataEffectSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                            Text(
                                text = "Permissions (deny-by-default — approve what you trust):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            if (manifest.requestedCapabilities.isEmpty()) {
                                Text(
                                    text = "None requested (display-only declarative layout).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            } else {
                                manifest.requestedCapabilities.forEach { capId ->
                                    val cap = PluginCapability.fromId(capId)
                                    val checked = selectedCaps[capId] == true
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(style.smallCorner))
                                            .clickable(role = Role.Checkbox) { selectedCaps[capId] = !checked }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { selectedCaps[capId] = it },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = style.ember,
                                                uncheckedColor = style.text2,
                                                checkmarkColor = style.onEmber
                                            )
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                cap?.title ?: capId,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = style.text
                                            )
                                            Text(
                                                cap?.description ?: "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = style.text2
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CairnPrimaryButton(
                                    onClick = {
                                        val granted = selectedCaps.filterValues { it }.keys.toList()
                                        viewModel.approveAndActivateStagedPlugin(granted, enableImmediately = true)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Approve & Enable") }
                                CairnSecondaryButton(
                                    onClick = {
                                        val granted = selectedCaps.filterValues { it }.keys.toList()
                                        viewModel.approveAndActivateStagedPlugin(granted, enableImmediately = false)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Install Off") }
                            }
                            CairnSecondaryButton(
                                onClick = { viewModel.dismissStagedPlugin() },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Cancel Stage") }

                            pendingRelink?.takeIf { it.first.pluginId == manifest.pluginId }?.let { (orphan, relink) ->
                                HorizontalDivider(color = style.line)
                                CairnSunkenBox(
                                    borderColor = if (relink.allowed) style.ok.copy(alpha = 0.55f) else style.danger.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = if (relink.allowed) "Preserved Orphaned Data Ready to Re-link" else "Re-link Blocked by Validation Policy",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (relink.allowed) style.ok else style.danger
                                    )
                                    Text(
                                        text = "Records: ${relink.recordCount} • Old Schema: v${relink.oldSchemaVersion} -> New: v${relink.newSchemaVersion} • Old SHA: ${relink.oldPackageFingerprint.take(12).ifBlank { "none" }} -> New: ${relink.newPackageFingerprint.take(12)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = style.text2
                                    )
                                    relink.warnings.forEach { w ->
                                        Text(
                                            text = "Notice: $w",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.warn
                                        )
                                    }
                                    if (!relink.allowed) {
                                        Text(
                                            text = relink.blockReason ?: "Replacement package cannot re-link preserved data.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.danger
                                        )
                                    } else {
                                        CairnPrimaryButton(
                                            onClick = {
                                                val granted = selectedCaps.filterValues { it }.keys.toList()
                                                viewModel.confirmAndExecuteRelink(orphan, granted, enableImmediately = true)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Confirm Re-link & Enable (${orphan.recordCount} records)") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // S4 Non-blocking Orphaned Plugin Data Alert(s)
        if (orphanedData.isNotEmpty()) {
            item {
                SanctuarySectionCard(title = "PRESERVED ORPHANED PLUGIN DATA (${orphanedData.size})") {
                    Text(
                        text = "These isolated plugin-owned records were preserved when a plugin was uninstalled or went missing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    orphanedData.forEach { orphan ->
                        CairnSunkenBox(
                            borderColor = style.warn.copy(alpha = 0.45f),
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Text(
                                text = "${orphan.displayName} (${orphan.pluginId})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "Records: ${orphan.recordCount} • Schema v${orphan.dataSchemaVersion} • Size: ${orphan.byteSize} B • Fingerprint: ${orphan.packageFingerprint.take(12).ifBlank { "unknown" }}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CairnSecondaryButton(
                                    onClick = {
                                        viewModel.exportOrphanedPluginDataToPreview(orphan.pluginId, orphan.installationId)
                                    }
                                ) { Text("Export JSON") }
                                CairnSecondaryButton(
                                    onClick = {
                                        openZipLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                                        viewModel.showToast("Select replacement package to validate re-link compatibility")
                                    }
                                ) { Text("Re-link Plugin") }
                                CairnSecondaryButton(
                                    onClick = { orphanDeleteConfirmTarget = orphan }
                                ) {
                                    Icon(CairnIcons.Trash2, contentDescription = null, modifier = Modifier.size(16.dp), tint = style.danger)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Delete Plugin Data", color = style.danger)
                                }
                            }
                        }
                    }

                    orphanDeleteConfirmTarget?.let { target ->
                        CairnSunkenBox(borderColor = style.danger.copy(alpha = 0.6f)) {
                            Text(
                                text = "Permanently delete ${target.recordCount} preserved record(s) for ${target.pluginId}?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = style.danger
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                CairnPrimaryButton(
                                    onClick = {
                                        viewModel.deleteOrphanedPluginDataConfirmed(target.pluginId, target.installationId)
                                        orphanDeleteConfirmTarget = null
                                    },
                                    containerColor = style.danger,
                                    contentColor = style.onPrimary,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Confirm Delete") }
                                CairnSecondaryButton(
                                    onClick = { orphanDeleteConfirmTarget = null },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Cancel") }
                            }
                        }
                    }
                }
            }
        }

        // Installed / lifecycle list
        item {
            SanctuarySectionCard(title = "INSTALLED PLUGINS (${registry.size})") {
                if (registry.isEmpty()) {
                    Text(
                        text = "No plugins installed yet. Load the bundled sample or create your own in the Visual Builder.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                } else {
                    registry.forEach { rec ->
                        val isEnabled = rec.lifecycleState == PluginLifecycleState.ENABLED.id
                        val isQuarantined = rec.lifecycleState == PluginLifecycleState.QUARANTINED.id
                        CairnSunkenBox(
                            borderColor = if (isQuarantined) style.danger else style.lineStrong
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${rec.displayName} (v${rec.activeVersion})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    Text(
                                        text = "${rec.pluginId} • Tier ${rec.tier} • State: ${rec.lifecycleState} • ${rec.provenance}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2
                                    )
                                }
                                if (rec.lifecycleState in setOf(
                                        PluginLifecycleState.ENABLED.id,
                                        PluginLifecycleState.DISABLED.id,
                                        PluginLifecycleState.INSTALLED.id
                                    )
                                ) {
                                    CairnSwitch(
                                        checked = isEnabled,
                                        onCheckedChange = { viewModel.togglePluginEnabled(rec.pluginId, it) },
                                        contentDescriptionLabel = "Toggle ${rec.displayName}"
                                    )
                                }
                            }
                            Text(rec.description, style = MaterialTheme.typography.bodySmall, color = style.text2)
                            if (!rec.lastError.isNullOrBlank()) {
                                Text(
                                    text = "Last status: ${rec.lastError}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.danger
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isEnabled || rec.lifecycleState == PluginLifecycleState.INSTALLED.id) {
                                    CairnPrimaryButton(
                                        onClick = { onOpenRunner(rec.pluginId) }
                                    ) {
                                        Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Open")
                                    }
                                }
                                if (!rec.previousVersion.isNullOrBlank()) {
                                    CairnSecondaryButton(
                                        onClick = { viewModel.rollbackPluginVersion(rec.pluginId) }
                                    ) {
                                        Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Rollback v${rec.previousVersion}")
                                    }
                                }
                                if (isQuarantined) {
                                    CairnSecondaryButton(
                                        onClick = { viewModel.recoverQuarantinedPlugin(rec.pluginId) }
                                    ) {
                                        Icon(CairnIcons.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Re-validate")
                                    }
                                }
                                CairnSecondaryButton(
                                    onClick = { viewModel.exportPluginDataOnlyToPreview(rec.pluginId) }
                                ) { Text("Export Data") }
                                CairnSecondaryButton(
                                    onClick = { uninstallConfirmTarget = rec }
                                ) {
                                    Icon(CairnIcons.Trash2, contentDescription = null, modifier = Modifier.size(16.dp), tint = style.danger)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Uninstall", color = style.danger)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Uninstall policy selector
        uninstallConfirmTarget?.let { target ->
            item {
                CairnCard(
                    color = style.dangerSoft,
                    borderColor = style.danger.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "Uninstall ${target.displayName}?",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = style.danger
                    )
                    Text(
                        text = "Choose whether to preserve isolated plugin data for future reinstall or wipe its namespace completely.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.uninstallPluginPackage(target.pluginId, wipeData = false)
                                uninstallConfirmTarget = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Keep Data") }
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.uninstallPluginPackage(target.pluginId, wipeData = true)
                                uninstallConfirmTarget = null
                            },
                            containerColor = style.danger,
                            contentColor = style.onPrimary,
                            modifier = Modifier.weight(1f)
                        ) { Text("Wipe Data") }
                    }
                    CairnSecondaryButton(
                        onClick = { uninstallConfirmTarget = null },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Cancel") }
                }
            }
        }

        // Plugin-only data export/import panel
        item {
            SanctuarySectionCard(title = "PLUGIN-ONLY DATA BACKUP (ISOLATED)") {
                if (!exportPreview.isNullOrBlank()) {
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        Text(
                            text = exportPreview.orEmpty().take(360) + if ((exportPreview?.length ?: 0) > 360) "..." else "",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text2
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(exportPreview.orEmpty()))
                                viewModel.showToast("Plugin backup JSON copied")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy Export")
                        }
                        CairnSecondaryButton(
                            onClick = { viewModel.clearPluginDataExportPreview() },
                            modifier = Modifier.weight(1f)
                        ) { Text("Close") }
                    }
                }
                OutlinedTextField(
                    value = backupImportText,
                    onValueChange = {
                        backupImportText = it
                        backupImportError = if (it.isNotBlank() && !it.trim().startsWith("{")) "Must be valid JSON envelope" else null
                    },
                    isError = backupImportError != null,
                    supportingText = backupImportError?.let { err -> { Text(err) } },
                    label = { Text("Paste cairn_plugin_data_v1 JSON to restore") },
                    modifier = Modifier.fillMaxWidth()
                )
                CairnPrimaryButton(
                    onClick = {
                        if (backupImportText.isBlank()) {
                            backupImportError = "Paste exported plugin data JSON first"
                        } else {
                            viewModel.stagePluginDataImportForPreview(backupImportText)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Stage & Preview Data Restore") }

                pendingDataImport?.let { staged ->
                    CairnSunkenBox(
                        borderColor = if (staged.valid) style.ok.copy(alpha = 0.55f) else style.danger.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = if (staged.valid) {
                                "Staged Backup Ready: ${staged.pluginId} (${staged.incomingRecordCount} records, ${staged.incomingBytes} B, Schema v${staged.schemaVersion})"
                            } else {
                                "Staged Backup Rejected"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (staged.valid) style.ok else style.danger
                        )
                        staged.issues.filter { it.severity == "error" }.forEach { issue ->
                            Text(
                                text = "• [${issue.code}] ${issue.message}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.danger
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (staged.valid) {
                                CairnPrimaryButton(
                                    onClick = {
                                        viewModel.confirmStagedDataImport()
                                        backupImportText = ""
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Confirm Restore") }
                            }
                            CairnSecondaryButton(
                                onClick = { viewModel.dismissStagedDataImport() },
                                modifier = Modifier.weight(1f)
                            ) { Text("Cancel") }
                        }
                    }
                }
            }
        }
        }
    }

    exportContextPreview?.let { preview ->
        ExportContextDialog(
            preview = preview,
            installedPlugins = registry,
            onRegenerate = { prompt, incMeta, attId ->
                viewModel.prepareExportContextPreview(prompt, incMeta, attId)
            },
            onSaveToUri = { uri -> viewModel.saveExportContextToUri(uri) },
            onDismiss = { viewModel.dismissExportContextPreview() }
        )
    }

    if (showImportAiDraftDialog) {
        ImportAiDraftDialog(
            preview = pendingAiDraftPreview,
            onChooseFile = { uri, updateText -> viewModel.importAiDraftFromUri(uri, updateText) },
            onValidateText = { text -> viewModel.validateAiDraftText(text) },
            onCopyErrors = { errText ->
                clipboard.setText(AnnotatedString(errText))
                viewModel.showToast("Copied draft errors to clipboard")
            },
            onStageDraft = {
                viewModel.stageValidatedAiDraft()
                showImportAiDraftDialog = false
            },
            onOpenInBuilder = {
                viewModel.loadValidatedAiDraftPreviewIntoEditor {
                    showImportAiDraftDialog = false
                    onOpenVisualEditor()
                }
            },
            onDismiss = {
                viewModel.dismissAiDraftPreview()
                showImportAiDraftDialog = false
            }
        )
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun PluginDetailScreen(
    viewModel: SanctuaryViewModel,
    onOpenManager: () -> Unit,
    onNavigateRoute: (SanctuaryRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val slotUiState by viewModel.activePluginSlotUiState.collectAsState()
    val pendingProposals by viewModel.pendingHostCommandProposals.collectAsState()
    val bundle = slotUiState.bundle
    val renderResult = slotUiState.renderResult
    val instanceState = slotUiState.instanceState

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
            .imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        if (bundle == null || renderResult == null || slotUiState.phase in setOf(
                PluginScreenPhase.UNINITIALIZED,
                PluginScreenPhase.LOADING,
                PluginScreenPhase.DISABLED,
                PluginScreenPhase.QUARANTINED,
                PluginScreenPhase.REMOVED,
                PluginScreenPhase.RECOVERABLE_ERROR
            )
        ) {
            item {
                SanctuarySectionCard(
                    title = "SLOT: ${slotUiState.slotId.uppercase()} (${slotUiState.phase.id})",
                    actionLabel = slotUiState.recoveryActionLabel ?: "Open Manager",
                    onAction = onOpenManager
                ) {
                    Text(
                        text = slotUiState.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
        } else {
            item {
                SanctuarySectionCard(
                    title = "${bundle.manifest.displayName} (v${bundle.manifest.version})",
                    actionLabel = "All Plugins",
                    onAction = onOpenManager
                ) {
                    Text(
                        text = "Slot: ${slotUiState.slotId} • Tier ${bundle.manifest.tier} • ${if (slotUiState.isOffline) "Offline" else "Local"} • Phase: ${slotUiState.phase.id} • Quota: ${slotUiState.quotaUsedBytes}/${slotUiState.quotaLimitBytes} B",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = if (slotUiState.phase == PluginScreenPhase.STORAGE_QUOTA_REACHED) {
                            style.danger
                        } else {
                            style.emberText
                        }
                    )
                    Text(
                        text = bundle.manifest.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    val matchingProposals = pendingProposals.filter { it.pluginId == bundle.manifest.pluginId }
                    matchingProposals.forEach { prop ->
                        CairnSunkenBox(
                            borderColor = style.ember.copy(alpha = 0.45f),
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Text(
                                text = "Confirm Add-On Suggestion: ${prop.title}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = prop.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CairnPrimaryButton(
                                    onClick = { viewModel.confirmHostCommandProposal(prop.proposalId, true, onNavigateRoute) },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Approve & Continue") }
                                CairnSecondaryButton(
                                    onClick = { viewModel.confirmHostCommandProposal(prop.proposalId, false, onNavigateRoute) },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Decline") }
                            }
                        }
                    }
                    if (slotUiState.phase == PluginScreenPhase.STORAGE_QUOTA_REACHED) {
                        Text(
                            text = slotUiState.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.danger,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                    PluginDeclarativeRenderer(
                        pluginId = bundle.manifest.pluginId,
                        renderResult = renderResult,
                        initialValues = instanceState?.values.orEmpty(),
                        onExecuteAction = { nodeId, inputs, cancelled ->
                            viewModel.executePluginNodeAction(
                                pluginId = bundle.manifest.pluginId,
                                nodeId = nodeId,
                                formInputs = inputs,
                                confirmed = !cancelled,
                                cancelled = cancelled
                            )
                        },
                        onDeleteRecord = { nodeId, recordId, confirmed, cancelled ->
                            viewModel.executePluginNodeAction(
                                pluginId = bundle.manifest.pluginId,
                                nodeId = nodeId,
                                formInputs = emptyMap(),
                                targetRecordId = recordId,
                                confirmed = confirmed,
                                cancelled = cancelled
                            )
                        },
                        onNavigatePluginRoute = { targetRouteId, args ->
                            viewModel.navigatePluginRoute(bundle.manifest.pluginId, targetRouteId, args)
                        },
                        onNavigateBack = {
                            viewModel.navigatePluginBack(bundle.manifest.pluginId)
                        },
                        onCreateWikiNote = { targetTitle ->
                            viewModel.createNoteFromDanglingWikiLink(bundle.manifest.pluginId, targetTitle)
                        },
                        onToggleRecordFlag = { collection, recordId, fav, arch, draft ->
                            viewModel.togglePluginRecordFlag(
                                pluginId = bundle.manifest.pluginId,
                                collection = collection,
                                recordId = recordId,
                                favorite = fav,
                                archived = arch,
                                draft = draft
                            )
                        },
                        onRunDistill = { nodeId, sourceText ->
                            viewModel.runRuleBasedDistillation(bundle.manifest.pluginId, nodeId, sourceText)
                        },
                        onStageHostCommand = { trigger ->
                            viewModel.stageHostCommandProposal(
                                pluginId = bundle.manifest.pluginId,
                                approvedCapabilities = bundle.manifest.requestedCapabilities,
                                commandType = trigger.commandType,
                                title = trigger.title,
                                summary = trigger.summary,
                                targetRoute = trigger.targetRoute,
                                suggestionKind = trigger.suggestionKind,
                                suggestionDurationMin = trigger.suggestionDurationMin
                            )
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PluginDeclarativeRenderer(
    pluginId: String,
    renderResult: PluginRenderResult,
    initialValues: Map<String, String> = renderResult.resolvedVariables,
    onExecuteAction: (nodeId: String, inputs: Map<String, String>, cancelled: Boolean) -> Unit,
    onDeleteRecord: (nodeId: String, recordId: String, confirmed: Boolean, cancelled: Boolean) -> Unit = { _, _, _, _ -> },
    onNavigatePluginRoute: (targetRouteId: String, args: Map<String, String>) -> Unit = { _, _ -> },
    onNavigateBack: () -> Unit = {},
    onCreateWikiNote: (targetTitle: String) -> Unit = {},
    onToggleRecordFlag: (collection: String, recordId: String, favorite: Boolean?, archived: Boolean?, draft: Boolean?) -> Unit = { _, _, _, _, _ -> },
    onRunDistill: (nodeId: String, sourceText: String) -> Unit = { _, _ -> },
    compact: Boolean = false,
    onStageHostCommand: (PluginHostCommandTrigger) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val formDraft = remember(pluginId, initialValues) {
        mutableStateMapOf<String, String>().apply {
            putAll(renderResult.resolvedVariables)
            putAll(initialValues)
        }
    }
    var fieldError by rememberSaveable(pluginId) { mutableStateOf<String?>(null) }
    var pendingDeleteRecord by remember(pluginId) {
        mutableStateOf<Triple<String, String, String>?>(null) // nodeId, recordId, summary
    }

    val deleteNode = renderResult.visibleNodes.firstOrNull {
        it.node.type == PluginNodeType.DELETE_RECORD.id
    }?.node

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!renderResult.ok) {
            Surface(
                shape = RoundedCornerShape(style.controlCorner),
                color = style.dangerSoft,
                border = BorderStroke(1.dp, style.danger.copy(alpha = 0.6f)),
                tonalElevation = 0.dp
            ) {
                Text(
                    text = renderResult.errorMessage ?: "Plugin render halted cleanly",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.danger,
                    modifier = Modifier.padding(12.dp)
                )
            }
            return@Column
        }

        if (renderResult.availableRoutes.size > 1) {
            CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hub Screens (${renderResult.activeRouteId})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (renderResult.routeStack.isNotEmpty()) {
                        CairnSecondaryButton(onClick = onNavigateBack) {
                            Icon(CairnIcons.ChevronLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Back (${renderResult.routeStack.last()})")
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    renderResult.availableRoutes.forEach { route ->
                        val isActive = route.routeId == renderResult.activeRouteId
                        CairnSelectChip(
                            label = route.title,
                            selected = isActive,
                            onClick = { onNavigatePluginRoute(route.routeId, emptyMap()) },
                            isEmberHighlight = true,
                            modifier = Modifier.semantics {
                                contentDescription = "Open ${route.title} screen"
                            }
                        )
                    }
                }
            }
        }

        if (renderResult.visibleNodes.isEmpty()) {
            Text(
                text = "No visible plugin blocks for current screen.",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
            return@Column
        }

        pendingDeleteRecord?.let { (delNodeId, recId, summary) ->
            Surface(
                shape = RoundedCornerShape(style.controlCorner),
                color = style.dangerSoft,
                border = BorderStroke(1.dp, style.danger.copy(alpha = 0.6f)),
                tonalElevation = 0.dp,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = deleteNode?.confirmationPrompt?.ifBlank { null }
                            ?: "Delete this entry from plugin storage?",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = style.danger
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnPrimaryButton(
                            onClick = {
                                onDeleteRecord(delNodeId, recId, true, false)
                                pendingDeleteRecord = null
                            },
                            containerColor = style.danger,
                            contentColor = style.onPrimary,
                            modifier = Modifier.weight(1f)
                        ) { Text("Confirm Delete") }
                        CairnSecondaryButton(
                            onClick = {
                                onDeleteRecord(delNodeId, recId, false, true)
                                pendingDeleteRecord = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Cancel") }
                    }
                }
            }
        }

        val visibleIds = renderResult.visibleNodes.map { it.node.nodeId }.toSet()
        val rootRendered = renderResult.visibleNodes.filter {
            it.node.parentId.isNullOrBlank() || it.node.parentId !in visibleIds
        }

        @Composable
        fun RenderNodeCard(rendered: PluginRenderedNode) {
            val node = rendered.node
            if (node.type == PluginNodeType.DELETE_RECORD.id) {
                return
            }
            val (cardColor, cardBorder) = when (node.themeToken) {
                "primary" -> style.surfaceRaised to style.lineStrong
                "secondary" -> style.emberSoft to style.ember.copy(alpha = 0.4f)
                "error" -> style.dangerSoft to style.danger.copy(alpha = 0.5f)
                "surface" -> style.surface to style.line
                else -> style.surfaceSunken to style.line
            }
            Surface(
                shape = RoundedCornerShape(style.controlCorner),
                color = cardColor,
                border = BorderStroke(1.dp, cardBorder),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .semantics {
                            if (node.accessibilityLabel.isNotBlank()) {
                                contentDescription = node.accessibilityLabel
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = rendered.resolvedTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (node.themeToken == "error") style.danger else style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (rendered.resolvedBody.isNotBlank()) {
                        Text(
                            text = rendered.resolvedBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                    if (node.type == PluginNodeType.CONTAINER.id) {
                        val children = renderResult.visibleNodes.filter { it.node.parentId == node.nodeId }
                        if (children.isEmpty()) {
                            Text(
                                text = "Empty section container.",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        } else {
                            children.forEach { childRendered ->
                                RenderNodeCard(childRendered)
                            }
                        }
                    }

                    node.fields.forEach { field ->
                        val currentVal = formDraft[field.targetVariable].orEmpty()
                        when (field.valueType) {
                            PluginValueType.ENUM.id -> {
                                Text(
                                    text = if (field.required) "${field.label} *" else field.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    field.enumOptions.forEach { option ->
                                        val isPicked = currentVal == option
                                        Surface(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(style.smallCorner))
                                                .clickable(role = Role.RadioButton) {
                                                    formDraft[field.targetVariable] = option
                                                    fieldError = null
                                                }
                                                .semantics {
                                                    role = Role.RadioButton
                                                    selected = isPicked
                                                    contentDescription = "${field.label}: $option"
                                                    stateDescription = if (isPicked) "Selected" else "Not selected"
                                                },
                                            shape = RoundedCornerShape(style.smallCorner),
                                            color = if (isPicked) style.emberSoft else style.surface,
                                            border = BorderStroke(
                                                if (isPicked) 1.5.dp else 1.dp,
                                                if (isPicked) style.ember else style.lineStrong
                                            ),
                                            tonalElevation = 0.dp
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isPicked) style.emberText else style.text
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            PluginValueType.BOOLEAN.id -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(style.smallCorner))
                                        .clickable(role = Role.Switch) {
                                            val next = if (currentVal == "true") "false" else "true"
                                            formDraft[field.targetVariable] = next
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(field.label, style = MaterialTheme.typography.bodySmall, color = style.text)
                                    CairnSwitch(
                                        checked = currentVal == "true",
                                        onCheckedChange = { formDraft[field.targetVariable] = if (it) "true" else "false" },
                                        contentDescriptionLabel = field.label
                                    )
                                }
                            }
                            else -> {
                                val maxChars = field.maxLength
                                val countCp = currentVal.codePointCount(0, currentVal.length)
                                val overLimit = maxChars != null && countCp > maxChars
                                OutlinedTextField(
                                    value = currentVal,
                                    onValueChange = {
                                        formDraft[field.targetVariable] = it
                                        fieldError = null
                                    },
                                    label = { Text(field.label) },
                                    placeholder = { if (field.placeholder.isNotBlank()) Text(field.placeholder) },
                                    supportingText = maxChars?.let { max ->
                                        {
                                            Text(
                                                text = "$countCp / $max characters",
                                                fontFamily = CairnMonoFamily,
                                                color = if (overLimit) style.danger else style.text2
                                            )
                                        }
                                    },
                                    isError = overLimit || (fieldError != null && field.required && currentVal.isBlank()),
                                    singleLine = maxChars == null || maxChars <= 80,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    if (node.type == PluginNodeType.NAVIGATE_ROUTE.id) {
                        val destRoute = node.targetRouteId.orEmpty()
                        CairnPrimaryButton(
                            onClick = {
                                if (destRoute.isNotBlank()) {
                                    onExecuteAction(node.nodeId, mapOf("targetRouteId" to destRoute), false)
                                }
                            },
                            enabled = destRoute.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(node.actionLabel.ifBlank { "Open $destRoute" })
                        }
                    }

                    if (node.type == PluginNodeType.TIMER_COUNTDOWN.id) {
                        val initialSecs = node.timerMinutes.coerceIn(1, 30) * 60
                        var remainingSecs by rememberSaveable(pluginId, node.nodeId, initialSecs) { mutableIntStateOf(initialSecs) }
                        var isRunning by rememberSaveable(pluginId, node.nodeId, initialSecs) { mutableStateOf(false) }

                        DisposableEffect(node.autoPause, renderResult.activeRouteId) {
                            onDispose {
                                if (node.autoPause) {
                                    isRunning = false
                                }
                            }
                        }

                        LaunchedEffect(isRunning, remainingSecs) {
                            if (isRunning && remainingSecs > 0) {
                                delay(1000L)
                                remainingSecs -= 1
                            } else if (isRunning && remainingSecs <= 0) {
                                isRunning = false
                                val timerInputs = buildMap {
                                    put("completed", "true")
                                    node.soundHook?.takeIf { it.isNotBlank() && it != "none" }?.let {
                                        put("soundHook", it)
                                    }
                                }
                                onExecuteAction(node.nodeId, timerInputs, false)
                            }
                        }

                        val mins = remainingSecs / 60
                        val secs = remainingSecs % 60
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.surface,
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(CairnIcons.Timer, contentDescription = null, tint = style.emberText, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = String.format(java.util.Locale.US, "%02d:%02d", mins, secs),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontFamily = CairnMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = style.text,
                                        modifier = Modifier.semantics {
                                            liveRegion = LiveRegionMode.Polite
                                            contentDescription = "Countdown remaining $mins minutes $secs seconds"
                                        }
                                    )
                                }
                                Text(
                                    text = "In-memory UI countdown only (1-30 min max; zero alarms, foreground services, or notifications).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    CairnPrimaryButton(
                                        onClick = {
                                            if (isRunning) {
                                                isRunning = false
                                            } else {
                                                if (remainingSecs <= 0) remainingSecs = initialSecs
                                                isRunning = true
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            if (isRunning) CairnIcons.Pause else CairnIcons.Play,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isRunning) "Pause" else if (remainingSecs <= 0) "Restart" else "Start")
                                    }
                                    CairnSecondaryButton(
                                        onClick = {
                                            isRunning = false
                                            remainingSecs = initialSecs
                                        }
                                    ) {
                                        Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reset")
                                    }
                                }
                            }
                        }
                    }

                    if (node.type == PluginNodeType.SEARCH_BAR.id) {
                        val queryTargetVar = node.targetVariable?.takeIf { it.isNotBlank() } ?: "search_query"
                        val clampedDebounceMs = node.debounceMs.coerceIn(100, 1000)
                        var query by rememberSaveable(pluginId, node.nodeId) { mutableStateOf(formDraft[queryTargetVar].orEmpty()) }
                        var debouncedQuery by rememberSaveable(pluginId, node.nodeId) { mutableStateOf(query) }
                        var paraFilter by rememberSaveable(pluginId, node.nodeId) { mutableStateOf("") }
                        var favOnly by rememberSaveable(pluginId, node.nodeId) { mutableStateOf(false) }
                        var draftOnly by rememberSaveable(pluginId, node.nodeId) { mutableStateOf(false) }
                        var includeArch by rememberSaveable(pluginId, node.nodeId) { mutableStateOf(false) }

                        LaunchedEffect(query, clampedDebounceMs) {
                            delay(clampedDebounceMs.toLong())
                            debouncedQuery = query
                            formDraft[queryTargetVar] = query
                        }

                        val collectionKey = node.recordCollection?.takeIf { it.isNotBlank() }
                        val matches = remember(renderResult.recordCollections, collectionKey, debouncedQuery, paraFilter, favOnly, draftOnly, includeArch) {
                            PluginTier2SearchEngine.searchRecords(
                                recordsByCollection = renderResult.recordCollections,
                                options = SearchQueryOptions(
                                    queryText = debouncedQuery,
                                    collectionId = collectionKey,
                                    paraFilter = paraFilter.ifBlank { null },
                                    favoritesOnly = favOnly,
                                    draftsOnly = draftOnly,
                                    includeArchived = if (node.excludeArchived) false else includeArch,
                                    limit = 20
                                )
                            )
                        }

                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            leadingIcon = { Icon(CairnIcons.Search, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp)) },
                            label = { Text("Search keywords or tags") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CairnSelectChip(
                                label = "Favorites",
                                selected = favOnly,
                                onClick = { favOnly = !favOnly },
                                isEmberHighlight = true
                            )
                            CairnSelectChip(
                                label = "Drafts",
                                selected = draftOnly,
                                onClick = { draftOnly = !draftOnly },
                                isEmberHighlight = true
                            )
                            if (!node.excludeArchived) {
                                CairnSelectChip(
                                    label = "Include Archived",
                                    selected = includeArch,
                                    onClick = { includeArch = !includeArch },
                                    isEmberHighlight = true
                                )
                            }
                            if (collectionKey == "notes" || collectionKey == null) {
                                listOf("Project", "Area", "Resource", "Archive").forEach { para ->
                                    CairnSelectChip(
                                        label = para,
                                        selected = paraFilter == para,
                                        onClick = { paraFilter = if (paraFilter == para) "" else para }
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${matches.size} matching entry(ies)",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = style.emberText,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                        matches.take(12).forEach { hit ->
                            val item = hit.record
                            Surface(
                                shape = RoundedCornerShape(style.smallCorner),
                                color = style.surface,
                                border = BorderStroke(1.dp, style.line),
                                tonalElevation = 0.dp
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${item.summary} [${hit.collectionId}]",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    if (hit.matchSnippet.isNotBlank() && hit.matchSnippet != item.summary) {
                                        Text(hit.matchSnippet, style = MaterialTheme.typography.labelSmall, color = style.text2)
                                    }
                                    val badges = buildList {
                                        if (item.isFavorite) add("Favorite")
                                        if (item.isDraft) add("Draft")
                                        if (item.isArchived) add("Archived")
                                        if (item.tags.isNotEmpty()) addAll(item.tags.map { "#$it" })
                                    }
                                    if (badges.isNotEmpty()) {
                                        Text(
                                            text = badges.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text2
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (node.type == PluginNodeType.WIKILINK_INDEX.id) {
                        val idxReport = renderResult.wikiLinkIndex
                        if (idxReport == null) {
                            Text(
                                text = "Grant Storage permission to index [[WikiLinks]] across isolated plugin notes.",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        } else {
                            val totalBacklinks = idxReport.backlinksByRecordId.values.sumOf { it.size }
                            Text(
                                text = "Indexed ${idxReport.totalNotes} note(s) • $totalBacklinks resolved backlink(s) • ${idxReport.danglingLinks.size} uncreated link(s)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText
                            )
                            if (node.includeBacklinks) {
                                idxReport.backlinksByRecordId.forEach { (_, refs) ->
                                    if (refs.isNotEmpty()) {
                                        val first = refs.first()
                                        Text(
                                            text = "• [[${first.targetTitle}]] <- linked from ${refs.joinToString { "[[${it.sourceTitle}]]" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text2
                                        )
                                    }
                                }
                            }
                            if (node.allowDanglingCreation) {
                                idxReport.danglingLinks.forEach { dangling ->
                                    Surface(
                                        shape = RoundedCornerShape(style.smallCorner),
                                        color = style.surface,
                                        border = BorderStroke(1.dp, style.ember.copy(alpha = 0.45f)),
                                        tonalElevation = 0.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(CairnIcons.Link2, contentDescription = null, modifier = Modifier.size(16.dp), tint = style.emberText)
                                                Column {
                                                    Text("[[${dangling.targetTitle}]] (uncreated)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                                                    Text("Referenced in ${dangling.referencedByIds.size} note(s)", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                                }
                                            }
                                            CairnSecondaryButton(
                                                onClick = { onCreateWikiNote(dangling.targetTitle) }
                                            ) { Text("Create Note") }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (node.type == PluginNodeType.DISTILL_NOTE.id) {
                        var distillInput by rememberSaveable(pluginId, node.nodeId) { mutableStateOf("") }
                        CairnSunkenBox(
                            borderColor = style.ember.copy(alpha = 0.4f),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Text(
                                text = DeterministicRuleDistiller.NON_AI_NOTICE,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = style.emberText
                            )
                        }
                        OutlinedTextField(
                            value = distillInput,
                            onValueChange = { distillInput = it },
                            label = { Text("Paste note or transcript text") },
                            placeholder = { Text("# Heading\n- Key bullet\nAction: Next step\nOpen question?\n[[WikiLink]]") },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 200.dp)
                        )
                        CairnPrimaryButton(
                            onClick = { onRunDistill(node.nodeId, distillInput) },
                            enabled = distillInput.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(node.actionLabel.ifBlank { "Run 9-Step Rule Distillation" }) }
                        val latestOut = renderResult.resolvedVariables["distill_output"].orEmpty()
                        if (latestOut.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(style.smallCorner),
                                color = style.surface,
                                border = BorderStroke(1.dp, style.line),
                                tonalElevation = 0.dp
                            ) {
                                Text(
                                    text = latestOut,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    color = style.text,
                                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                                )
                            }
                        }
                    }

                    if (node.type == PluginNodeType.RECORD_LIST.id) {
                        val collectionKey = node.recordCollection.orEmpty()
                        val records = renderResult.recordCollections[collectionKey].orEmpty()
                        if (records.isEmpty()) {
                            Text(
                                text = node.emptyStateMessage.ifBlank { "No saved entries yet." },
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        } else {
                            records.take(if (compact) 4 else 15).forEach { entry ->
                                PluginRecordCardRow(
                                    entry = entry,
                                    hasDelete = deleteNode != null,
                                    onToggleFavorite = {
                                        onToggleRecordFlag(collectionKey, entry.id, !entry.isFavorite, null, null)
                                    },
                                    onToggleDraft = {
                                        onToggleRecordFlag(collectionKey, entry.id, null, null, !entry.isDraft)
                                    },
                                    onToggleArchived = {
                                        onToggleRecordFlag(collectionKey, entry.id, null, !entry.isArchived, null)
                                    },
                                    onRequestDelete = {
                                        deleteNode?.let { dn ->
                                            pendingDeleteRecord = Triple(dn.nodeId, entry.id, entry.summary)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    val hasAction = node.type in setOf(
                        PluginNodeType.FORM.id,
                        PluginNodeType.STATE_WRITE.id,
                        PluginNodeType.VARIABLE_SET.id,
                        PluginNodeType.CONFIRMATION.id
                    )
                    if (hasAction) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CairnPrimaryButton(
                                onClick = {
                                    val missing = node.fields.firstOrNull {
                                        it.required && formDraft[it.targetVariable].orEmpty().isBlank()
                                    }
                                    val overLen = node.fields.firstOrNull { f ->
                                        val v = formDraft[f.targetVariable].orEmpty()
                                        f.maxLength != null && v.codePointCount(0, v.length) > f.maxLength
                                    }
                                    val badEnum = node.fields.firstOrNull { f ->
                                        val v = formDraft[f.targetVariable].orEmpty()
                                        f.valueType == PluginValueType.ENUM.id && v.isNotBlank() && v !in f.enumOptions
                                    }
                                    when {
                                        missing != null -> fieldError = "${missing.label} is required"
                                        badEnum != null -> fieldError = "${badEnum.label} must be one of ${badEnum.enumOptions.joinToString(", ")}"
                                        overLen != null -> fieldError = "${overLen.label} exceeds ${overLen.maxLength} characters"
                                        else -> {
                                            onExecuteAction(node.nodeId, formDraft.toMap(), false)
                                            node.fields.forEach { f ->
                                                if (!f.required) formDraft[f.targetVariable] = ""
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(node.actionLabel.ifBlank { "Apply" })
                            }
                            if (node.type == PluginNodeType.CONFIRMATION.id) {
                                CairnSecondaryButton(
                                    onClick = { onExecuteAction(node.nodeId, formDraft.toMap(), true) }
                                ) { Text("Cancel") }
                            }
                        }
                    }
                    if (fieldError != null && node.fields.isNotEmpty()) {
                        Text(
                            text = fieldError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = style.danger,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                    node.hostCommand?.let { hostCmd ->
                        CairnSecondaryButton(
                            onClick = { onStageHostCommand(hostCmd) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Sparkles, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = hostCmd.label.ifBlank { hostCmd.title },
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        rootRendered.forEach { rendered ->
            RenderNodeCard(rendered)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PluginRecordCardRow(
    entry: PluginRecordItem,
    hasDelete: Boolean,
    onToggleFavorite: () -> Unit,
    onToggleDraft: () -> Unit,
    onToggleArchived: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        shape = RoundedCornerShape(style.smallCorner),
        color = style.surface,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(entry.summary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)
                    Text(
                        text = entry.createdAt,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = style.text3
                    )
                }
                if (hasDelete) {
                    IconButton(
                        onClick = onRequestDelete,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = CairnIcons.Trash2,
                            contentDescription = "Delete ${entry.summary}",
                            tint = style.danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            if (entry.tags.isNotEmpty() || entry.wikiLinks.isNotEmpty() || entry.isDraft || entry.isFavorite || entry.isArchived) {
                val metaParts = buildList {
                    if (entry.isFavorite) add("Favorite")
                    if (entry.isDraft) add("Draft")
                    if (entry.isArchived) add("Archived")
                    if (entry.tags.isNotEmpty()) add("Tags: ${entry.tags.joinToString()}")
                    if (entry.wikiLinks.isNotEmpty()) add("Links: ${entry.wikiLinks.joinToString { "[[$it]]" }}")
                }
                Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = style.emberText
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnSelectChip(
                    label = if (entry.isFavorite) "Starred" else "Star",
                    selected = entry.isFavorite,
                    onClick = onToggleFavorite,
                    isEmberHighlight = true
                )
                CairnSelectChip(
                    label = if (entry.isDraft) "Draft" else "Mark Draft",
                    selected = entry.isDraft,
                    onClick = onToggleDraft
                )
                CairnSelectChip(
                    label = if (entry.isArchived) "Archived" else "Archive",
                    selected = entry.isArchived,
                    onClick = onToggleArchived,
                    icon = CairnIcons.Archive
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PluginVisualEditorScreen(
    viewModel: SanctuaryViewModel,
    onOpenManager: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val session by viewModel.pluginEditorSession.collectAsState()
    val compatReport by viewModel.editorCompatibilityReport.collectAsState()
    val gateReport by viewModel.editorGateReport.collectAsState()
    val exportedDraftJson by viewModel.editorExportedBloomDraftJson.collectAsState()
    val simReport by viewModel.pluginSimulationReport.collectAsState()
    val drafts by viewModel.pluginDrafts.collectAsState()
    val registry by viewModel.pluginRegistry.collectAsState()
    val exportContextPreview by viewModel.exportContextPreview.collectAsState()
    val draftHistory by viewModel.draftHistory.collectAsState()
    val lastAutosaveEpochMs by viewModel.lastAutosaveEpochMs.collectAsState()
    val pendingRecoveryPrompt by viewModel.pendingRecoveryPrompt.collectAsState()
    val clipboard = LocalClipboardManager.current
    val editorScope = rememberCoroutineScope()

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) viewModel.exportEditorDraftZipToUri(uri)
    }

    val draft = session.draft
    val orderedNodes = remember(draft.document.nodes) {
        draft.document.nodes.sortedBy { it.orderIndex }
    }
    val nodeMap = remember(orderedNodes) { orderedNodes.associateBy { it.nodeId } }
    val declaredRoutes = remember(draft.document.routes) {
        draft.document.routes.ifEmpty {
            listOf(PluginScreenRouteDef("main", "Main Screen", "Primary landing screen"))
        }
    }
    var builderStep by rememberSaveable { mutableIntStateOf(1) }
    var activeRouteId by rememberSaveable(draft.draftId) {
        mutableStateOf(declaredRoutes.first().routeId)
    }
    val currentRouteId = remember(activeRouteId, declaredRoutes) {
        if (declaredRoutes.any { it.routeId == activeRouteId }) activeRouteId else declaredRoutes.first().routeId
    }
    val screenNodes = remember(orderedNodes, currentRouteId) {
        orderedNodes.filter { (it.routeId.ifBlank { "main" }) == currentRouteId }
    }
    val selectedNode = orderedNodes.firstOrNull { it.nodeId == session.selectedNodeId }

    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var insertPlacement by rememberSaveable { mutableStateOf(BuilderDropPlacement.AFTER) }
    var pendingDeleteImpact by remember { mutableStateOf<DeleteImpactReport?>(null) }
    var showLoadDraftDialog by rememberSaveable { mutableStateOf(false) }
    var showAddChildSheetForId by remember { mutableStateOf<String?>(null) }
    var showHistoryDialog by rememberSaveable { mutableStateOf(false) }
    var showScreenManagerDialog by rememberSaveable { mutableStateOf(false) }
    var checkpointReasonInput by rememberSaveable { mutableStateOf("Manual Snapshot") }
    var draggingNodeId by remember { mutableStateOf<String?>(null) }
    var dragTargetIndex by remember { mutableStateOf<Int?>(null) }
    var showAllCompatDetails by rememberSaveable { mutableStateOf(false) }
    var activeSimPreset by remember { mutableStateOf(PluginSimulationPreset.EMPTY_OFFLINE) }

    var newVarKey by rememberSaveable { mutableStateOf("") }
    var newVarLabel by rememberSaveable { mutableStateOf("") }
    var newVarType by rememberSaveable { mutableStateOf(PluginValueType.TEXT.id) }
    var connectFromId by rememberSaveable { mutableStateOf(orderedNodes.firstOrNull()?.nodeId.orEmpty()) }
    var connectToId by rememberSaveable { mutableStateOf(orderedNodes.lastOrNull()?.nodeId.orEmpty()) }
    var connectType by rememberSaveable { mutableStateOf(PluginValueType.TEXT.id) }

    // Interactive sandbox state for Step 2 Live Preview (strictly in-memory sandbox, isolated from host data)
    var previewState by remember {
        mutableStateOf(
            PluginInstanceState(
                pluginId = draft.pluginId,
                installationId = "live_preview",
                dataSchemaVersion = 1,
                displayName = draft.displayName,
                values = draft.document.variables.associate { it.key to it.defaultValue },
                activeRouteId = draft.document.routes.firstOrNull()?.routeId ?: "main"
            )
        )
    }
    var previewNotice by rememberSaveable {
        mutableStateOf("Interactive offline preview — try tapping buttons or saving an entry.")
    }

    fun selectBuilderRoute(routeId: String) {
        activeRouteId = routeId
        if (previewState.activeRouteId != routeId) {
            previewState = previewState.copy(activeRouteId = routeId)
            previewNotice = "Switched preview to screen '$routeId'."
        }
        val firstOnRoute = orderedNodes.firstOrNull { (it.routeId.ifBlank { "main" }) == routeId }
        viewModel.selectEditorNode(firstOnRoute?.nodeId)
    }

    LaunchedEffect(draft.pluginId, draft.document.routes) {
        val validRoutes = draft.document.routes.map { it.routeId }.toSet()
        val nextRoute = if (
            previewState.pluginId == draft.pluginId &&
            (validRoutes.isEmpty() || previewState.activeRouteId in validRoutes)
        ) {
            previewState.activeRouteId
        } else {
            draft.document.routes.firstOrNull()?.routeId ?: "main"
        }
        val nextValues = LinkedHashMap<String, String>(draft.document.variables.size).apply {
            draft.document.variables.forEach { v ->
                put(v.key, previewState.values[v.key] ?: v.defaultValue)
            }
        }
        if (
            previewState.pluginId != draft.pluginId ||
            previewState.activeRouteId != nextRoute ||
            previewState.values != nextValues
        ) {
            previewState = previewState.copy(
                pluginId = draft.pluginId,
                displayName = draft.displayName,
                activeRouteId = nextRoute,
                values = nextValues
            )
        }
    }

    LaunchedEffect(builderStep, draft, activeSimPreset) {
        if (builderStep == 3) {
            viewModel.runEditorSimulation(activeSimPreset)
        }
    }

    LaunchedEffect(draft.draftId) {
        viewModel.refreshDraftHistoryForCurrentDraft()
    }

    val compiledPair = remember(draft) {
        PluginVisualEditorEngine.compileDraftToManifestAndDoc(draft)
    }
    val livePreviewRender = remember(compiledPair, previewState) {
        PluginInterpreter.render(
            manifest = compiledPair.first,
            document = compiledPair.second,
            instanceState = previewState,
            approvedCapabilities = compiledPair.first.requestedCapabilities.toSet()
        )
    }

    fun executePreviewInteraction(
        nodeId: String,
        inputs: Map<String, String>,
        targetRecordId: String? = null,
        confirmed: Boolean = false,
        cancelled: Boolean = false
    ) {
        val targetNode = compiledPair.second.nodes.firstOrNull { it.nodeId == nodeId }
        val res = PluginInterpreter.executeAction(
            manifest = compiledPair.first,
            document = compiledPair.second,
            currentState = previewState,
            approvedCapabilities = compiledPair.first.requestedCapabilities.toSet(),
            nodeId = nodeId,
            formInputs = inputs,
            context = PluginActionExecutionContext(
                pluginId = compiledPair.first.pluginId,
                installationId = "live_preview",
                schemaVersion = 1,
                capabilityName = targetNode?.capabilityRequired ?: PluginCapability.PLUGIN_STORAGE.id,
                correlationId = "preview_${System.currentTimeMillis()}_${targetNode?.nodeId ?: nodeId}",
                nowEpochMs = System.currentTimeMillis(),
                targetRecordId = targetRecordId,
                confirmed = confirmed,
                cancelled = cancelled
            )
        )
        previewState = res.nextState
        previewNotice = res.reason
    }

    fun isFormOrRecordNode(node: PluginNodeDef): Boolean =
        node.type == PluginNodeType.FORM.id ||
            node.type == PluginNodeType.STATE_WRITE.id ||
            node.type == PluginNodeType.RECORD_LIST.id ||
            node.type == PluginNodeType.DELETE_RECORD.id ||
            node.type == PluginNodeType.SEARCH_BAR.id ||
            node.type == PluginNodeType.WIKILINK_INDEX.id

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
            .imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // Header Toolbar, Guided 3-Step Navigation & Collapsible Advanced Controls
        item {
            CairnCard {
                pendingRecoveryPrompt?.let { recoverySnap ->
                    val recTime = remember(recoverySnap.savedAtEpochMs) {
                        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(recoverySnap.savedAtEpochMs))
                    }
                    CairnSunkenBox(
                        borderColor = style.primary,
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Text(
                            text = "Autosave recovered ($recTime)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = "Uncommitted local changes for '${recoverySnap.draft.displayName.ifBlank { recoverySnap.draft.pluginId }}' were restored.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CairnPrimaryButton(onClick = { viewModel.dismissRecoveryPrompt() }) {
                                Text("Keep Editing")
                            }
                            CairnSecondaryButton(onClick = { viewModel.revertToLastSavedDraft() }) {
                                Text("Revert to Saved")
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Create or Customize Add-On",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                        val statusSummary = if (compatReport.blockingErrors.isEmpty()) {
                            "Ready to install"
                        } else {
                            "${compatReport.blockingErrors.size} quick fix(es) needed"
                        }
                        val autosaveText = lastAutosaveEpochMs?.let { ts ->
                            val hhmm = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))
                            "Autosaved · $hhmm"
                        } ?: "Autosave ready"
                        Text(
                            text = "${compatReport.nodeCount} block(s) · 100% offline · $statusSummary · $autosaveText",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = if (compatReport.blockingErrors.isNotEmpty()) style.danger else style.text2
                        )
                    }
                    if (showAdvanced) {
                        CairnTagBadge(text = draft.originType)
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = { viewModel.undoEditor() },
                        enabled = session.undoStack.isNotEmpty()
                    ) {
                        Icon(CairnIcons.Undo2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Undo (${session.undoStack.size})")
                    }
                    CairnSecondaryButton(
                        onClick = { viewModel.redoEditor() },
                        enabled = session.redoStack.isNotEmpty()
                    ) {
                        Icon(CairnIcons.Redo2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Redo (${session.redoStack.size})")
                    }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.refreshDraftHistoryForCurrentDraft()
                            showHistoryDialog = true
                        }
                    ) {
                        Icon(CairnIcons.Clock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("History (${draftHistory.size})")
                    }
                    CairnSecondaryButton(onClick = { viewModel.saveEditorDraft() }) {
                        Icon(CairnIcons.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save Draft")
                    }
                    CairnSecondaryButton(
                        onClick = { showAdvanced = !showAdvanced },
                        isActive = showAdvanced,
                        modifier = Modifier.semantics {
                            stateDescription = if (showAdvanced) "Advanced controls expanded" else "Advanced controls collapsed"
                        }
                    ) {
                        Icon(CairnIcons.SlidersHorizontal, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (showAdvanced) "Hide Advanced Controls" else "Show Advanced Controls")
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            if (showAdvanced) CairnIcons.ChevronUp else CairnIcons.ChevronDown,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                session.lastContextVersionWarning?.let { staleWarn ->
                    CairnSunkenBox(
                        borderColor = style.warn.copy(alpha = 0.5f),
                        contentPadding = PaddingValues(10.dp),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(CairnIcons.AlertTriangle, contentDescription = null, tint = style.warn, modifier = Modifier.size(16.dp))
                            Text(staleWarn, style = MaterialTheme.typography.labelSmall, color = style.text, modifier = Modifier.weight(1f))
                        }
                    }
                }

                session.lastActionNotice?.let { notice ->
                    CairnSunkenBox(
                        borderColor = style.lineStrong,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(notice, style = MaterialTheme.typography.labelSmall, color = style.text2, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = { viewModel.dismissEditorNotice() },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(CairnIcons.X, contentDescription = "Dismiss studio notice", tint = style.text2, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // 3-Step Guided Stepper
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(style.controlCorner),
                    color = style.surfaceSunken,
                    border = BorderStroke(1.dp, style.line),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            1 to "1. Pick Template & Name",
                            2 to "2. Design & Preview",
                            3 to "3. Check & Install"
                        ).forEach { (stepNum, stepLabel) ->
                            val isSelected = builderStep == stepNum
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.smallCorner))
                                    .clickable(role = Role.Tab) { builderStep = stepNum }
                                    .semantics {
                                        role = Role.Tab
                                        selected = isSelected
                                        contentDescription = stepLabel
                                    },
                                shape = RoundedCornerShape(style.smallCorner),
                                color = if (isSelected) style.primary else Color.Transparent,
                                tonalElevation = 0.dp
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
                                    Text(
                                        text = stepLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) style.onPrimary else style.text2
                                    )
                                }
                            }
                        }
                    }
                }

                if (showAdvanced) {
                    HorizontalDivider(color = style.line)
                    CairnSunkenBox(
                        borderColor = style.ember.copy(alpha = 0.35f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = PluginVisualBuilderEngine.LOCAL_DRAFT_TRUST_BANNER,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.emberText
                        )
                    }
                    Text(
                        text = "Tier ${draft.tier} · ${draft.document.variables.size} var(s) · ${draft.document.connections.size} edge(s)",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = style.text2
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnSecondaryButton(onClick = { showLoadDraftDialog = true }) {
                            Icon(CairnIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Load .bloomdraft")
                        }
                        CairnSecondaryButton(onClick = { viewModel.prepareExportBloomDraftJson() }) {
                            Icon(CairnIcons.Code2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export .bloomdraft")
                        }
                        CairnSecondaryButton(onClick = { viewModel.evaluateEditorPreExportGates() }) {
                            Icon(CairnIcons.CheckCircle2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("10-Gate Export Check")
                        }
                        CairnSecondaryButton(
                            onClick = {
                                val rep = viewModel.evaluateEditorPreExportGates()
                                if (rep.allPassed) {
                                    exportZipLauncher.launch("${draft.pluginId.ifBlank { "custom-addon" }}.bloomplugin")
                                }
                            }
                        ) {
                            Icon(CairnIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export .bloomplugin")
                        }
                        CairnSecondaryButton(onClick = { viewModel.prepareExportContextPreview() }) {
                            Icon(CairnIcons.FileText, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export Context")
                        }
                    }
                }
            }
        }

        // STEP 1: Pick Template & Name
        if (builderStep == 1) {
            item {
                SanctuarySectionCard(title = "START FROM A READY-MADE TEMPLATE") {
                    Text(
                        text = "Choose what matches your goal, then give it your own name below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )

                    PluginVisualEditorEngine.starterTemplates.forEach { tpl ->
                        val isSelectedTemplate = draft.pluginId == tpl.draft.pluginId ||
                            draft.draftId == tpl.id ||
                            draft.draftId == tpl.draft.draftId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .clickable(role = Role.Button) {
                                    viewModel.loadEditorTemplate(tpl)
                                    previewState = PluginInstanceState(
                                        pluginId = tpl.draft.pluginId,
                                        installationId = "live_preview",
                                        dataSchemaVersion = 1,
                                        displayName = tpl.draft.displayName,
                                        values = tpl.draft.document.variables.associate { it.key to it.defaultValue },
                                        activeRouteId = tpl.draft.document.routes.firstOrNull()?.routeId ?: "main"
                                    )
                                    previewNotice = "Loaded template into interactive preview."
                                }
                                .semantics {
                                    selected = isSelectedTemplate
                                    contentDescription = "${tpl.title}: ${PluginVisualBuilderEngine.describeTemplateGoal(tpl.id)}"
                                },
                            shape = RoundedCornerShape(style.controlCorner),
                            color = if (isSelectedTemplate) style.surfaceRaised else style.surfaceSunken,
                            border = BorderStroke(
                                if (isSelectedTemplate) 1.5.dp else 1.dp,
                                if (isSelectedTemplate) style.primary else style.line
                            ),
                            tonalElevation = 0.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tpl.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    if (isSelectedTemplate) {
                                        Icon(
                                            CairnIcons.CheckCircle2,
                                            contentDescription = "Selected template",
                                            tint = style.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = PluginVisualBuilderEngine.describeTemplateGoal(tpl.id),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                        }
                    }

                    if (drafts.isNotEmpty()) {
                        HorizontalDivider(color = style.line)
                        Text(
                            text = "Or reopen a saved local draft",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            drafts.forEach { saved ->
                                CairnSelectChip(
                                    label = saved.displayName.ifBlank { saved.pluginId },
                                    selected = saved.draftId == draft.draftId && saved.pluginId == draft.pluginId,
                                    onClick = {
                                        viewModel.openSavedEditorDraft(saved)
                                        previewState = PluginInstanceState(
                                            pluginId = saved.pluginId,
                                            installationId = "live_preview",
                                            dataSchemaVersion = 1,
                                            displayName = saved.displayName,
                                            values = saved.document.variables.associate { it.key to it.defaultValue },
                                            activeRouteId = saved.document.routes.firstOrNull()?.routeId ?: "main"
                                        )
                                        previewNotice = "Loaded saved draft '${saved.displayName.ifBlank { saved.pluginId }}'."
                                    },
                                    isEmberHighlight = true
                                )
                            }
                        }
                    }
                }
            }

            item {
                SanctuarySectionCard(title = "NAME YOUR ADD-ON") {
                    val nameError = if (draft.displayName.isBlank()) "Give your add-on a name before installing." else null
                    OutlinedTextField(
                        value = draft.displayName,
                        onValueChange = { viewModel.updateEditorDraftMetadata(displayName = it) },
                        isError = nameError != null,
                        supportingText = nameError?.let { msg -> { Text(msg) } },
                        label = { Text("Add-On Name") },
                        placeholder = { Text("e.g. Evening Calm Check-in") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.description,
                        onValueChange = { viewModel.updateEditorDraftMetadata(description = it) },
                        label = { Text("Short Description") },
                        placeholder = { Text("What this offline add-on helps you do") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (showAdvanced) {
                        HorizontalDivider(color = style.line)
                        OutlinedTextField(
                            value = draft.pluginId,
                            onValueChange = { viewModel.updateEditorDraftMetadata(pluginId = it) },
                            label = { Text("Plugin ID (lowercase letters, digits, dots, hyphens)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draft.version,
                            onValueChange = { viewModel.updateEditorDraftMetadata(version = it) },
                            label = { Text("Version (e.g. 1.0.0)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Plugin Tier:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                1 to "Tier 1 (Single Screen, 64 KB)",
                                2 to "Tier 2 (Multi-Screen Hub, 2 MB)",
                                3 to "Tier 3 (Host Slot Contribution, 2 MB)",
                                4 to "Tier 4 (Appearance & Media Pack, 4 MB)"
                            ).forEach { (tierNum, label) ->
                                CairnSelectChip(
                                    label = label,
                                    selected = draft.tier == tierNum,
                                    onClick = { viewModel.setEditorDraftTier(tierNum) },
                                    isEmberHighlight = true
                                )
                            }
                        }
                        if (draft.tier >= 3) {
                            Text(
                                text = "Target Host Contribution Slots:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                PluginSlotId.entries.filter { it.isTier3Contribution }.forEach { slot ->
                                    CairnSelectChip(
                                        label = "${slot.label} (${slot.id})",
                                        selected = slot.id in draft.targetSlots,
                                        onClick = { viewModel.toggleEditorTargetSlot(slot.id) },
                                        isEmberHighlight = true
                                    )
                                }
                            }
                        }
                        if (draft.document.routes.isNotEmpty()) {
                            Text(
                                text = "Declared Sub-Screens (${draft.document.routes.size}): ${draft.document.routes.joinToString { "${it.title} (${it.routeId})" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.emberText
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        CairnPrimaryButton(onClick = { builderStep = 2 }) {
                            Text("Continue to Design & Preview")
                            Spacer(Modifier.width(6.dp))
                            Icon(CairnIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // STEP 2: Design & Interactive Live Preview
        if (builderStep == 2) {
            item {
                SanctuarySectionCard(
                    title = "LIVE INTERACTIVE PREVIEW",
                    actionLabel = "Reset Preview",
                    onAction = {
                        previewState = PluginInstanceState(
                            pluginId = draft.pluginId,
                            installationId = "live_preview",
                            dataSchemaVersion = 1,
                            displayName = draft.displayName,
                            values = draft.document.variables.associate { it.key to it.defaultValue },
                            activeRouteId = draft.document.routes.firstOrNull()?.routeId ?: "main"
                        )
                        previewNotice = "Preview reset cleanly."
                    }
                ) {
                    Text(
                        text = "${draft.displayName.ifBlank { "Untitled Add-On" }} · Preview entries stay in this sandbox",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    Text(
                        text = previewNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.emberText,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    PluginDeclarativeRenderer(
                        pluginId = draft.pluginId,
                        renderResult = livePreviewRender,
                        initialValues = previewState.values,
                        onExecuteAction = { nodeId, inputs, cancelled ->
                            executePreviewInteraction(nodeId = nodeId, inputs = inputs, cancelled = cancelled)
                        },
                        onDeleteRecord = { nodeId, recordId, confirmed, cancelled ->
                            executePreviewInteraction(
                                nodeId = nodeId,
                                inputs = emptyMap(),
                                targetRecordId = recordId,
                                confirmed = confirmed,
                                cancelled = cancelled
                            )
                        },
                        onNavigatePluginRoute = { targetRouteId, args ->
                            val navNode = compiledPair.second.nodes.firstOrNull {
                                it.type == PluginNodeType.NAVIGATE_ROUTE.id
                            }
                            if (navNode != null) {
                                executePreviewInteraction(
                                    nodeId = navNode.nodeId,
                                    inputs = mapOf("targetRouteId" to targetRouteId) + args
                                )
                            } else {
                                previewState = previewState.copy(
                                    routeStack = (previewState.routeStack + previewState.activeRouteId).takeLast(16),
                                    activeRouteId = targetRouteId,
                                    routeArgs = args
                                )
                                previewNotice = "Opened sub-screen '$targetRouteId'."
                            }
                        },
                        onNavigateBack = {
                            val res = PluginInterpreter.navigateBack(previewState, compiledPair.second)
                            previewState = res.nextState
                            previewNotice = res.reason
                        },
                        onCreateWikiNote = { targetTitle ->
                            val wikiNode = compiledPair.second.nodes.firstOrNull {
                                it.type == PluginNodeType.WIKILINK_INDEX.id
                            }
                            if (wikiNode != null) {
                                executePreviewInteraction(
                                    nodeId = wikiNode.nodeId,
                                    inputs = mapOf("create_title" to targetTitle)
                                )
                            }
                        },
                        onRunDistill = { nodeId, sourceText ->
                            executePreviewInteraction(
                                nodeId = nodeId,
                                inputs = mapOf("source_text" to sourceText)
                            )
                        },
                        onStageHostCommand = { trigger ->
                            previewNotice = "Preview staged '${trigger.title}' (${trigger.commandType}) — confirmation required on host."
                        }
                    )
                }
            }

            item {
                val activeScreenTitle = declaredRoutes.firstOrNull { it.routeId == currentRouteId }?.title ?: currentRouteId
                SanctuarySectionCard(
                    title = "SCREENS & NAVIGATION (${declaredRoutes.size})",
                    actionLabel = "Manage Screens",
                    onAction = { showScreenManagerDialog = true }
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        declaredRoutes.forEach { r ->
                            val isSelectedRoute = r.routeId == currentRouteId
                            val countForRoute = orderedNodes.count { (it.routeId.ifBlank { "main" }) == r.routeId }
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.smallCorner))
                                    .clickable(role = Role.Tab) { selectBuilderRoute(r.routeId) }
                                    .semantics {
                                        role = Role.Tab
                                        selected = isSelectedRoute
                                        contentDescription = "${r.title}, $countForRoute blocks"
                                    },
                                shape = RoundedCornerShape(style.smallCorner),
                                color = if (isSelectedRoute) style.primary else style.surfaceSunken,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelectedRoute) style.primary else style.line
                                ),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = r.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelectedRoute) style.onPrimary else style.text
                                    )
                                    Text(
                                        text = countForRoute.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = if (isSelectedRoute) style.onPrimary else style.text2
                                    )
                                }
                            }
                        }
                        CairnSecondaryButton(onClick = { showScreenManagerDialog = true }) {
                            Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Screen")
                        }
                    }
                    Text(
                        text = if (declaredRoutes.size <= 1) {
                            "Single-screen Tier-1 layout. Add a sub-screen to build multi-page hubs with Navigate Buttons."
                        } else {
                            "Editing screen '$activeScreenTitle' (@$currentRouteId). New blocks below will be placed here."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
            }

            item {
                val activeScreenTitle = declaredRoutes.firstOrNull { it.routeId == currentRouteId }?.title ?: currentRouteId
                SanctuarySectionCard(title = "YOUR SCREEN BLOCKS · ${activeScreenTitle.uppercase()}") {
                    Text(
                        text = if (session.mode == EditorCanvasMode.VISUAL_DRAG_DROP) {
                            "Long-press and drag any block to reorder on @$currentRouteId, or use the outline actions below."
                        } else {
                            "Accessible outline tree for @$currentRouteId: nest inside containers, move out, wrap, or reorder without dragging."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.surfaceSunken,
                        border = BorderStroke(1.dp, style.line),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                EditorCanvasMode.VISUAL_DRAG_DROP to "Drag & Drop",
                                EditorCanvasMode.ACCESSIBLE_OUTLINE to "Outline List"
                            ).forEach { (mode, label) ->
                                val isSelected = session.mode == mode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(style.smallCorner))
                                        .clickable(role = Role.Tab) { viewModel.setEditorCanvasMode(mode) }
                                        .semantics {
                                            role = Role.Tab
                                            selected = isSelected
                                            contentDescription = label
                                        },
                                    shape = RoundedCornerShape(style.smallCorner),
                                    color = if (isSelected) style.primary else Color.Transparent,
                                    tonalElevation = 0.dp
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) style.onPrimary else style.text2
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (screenNodes.isEmpty()) {
                        Text(
                            text = "No blocks on this screen yet. Tap a block in Add a Block below to place one onto $activeScreenTitle.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    } else {
                        val opAvail = BuilderOutlineOp.entries
                            .filter { op ->
                                op != BuilderOutlineOp.SELECT &&
                                    (showAdvanced || op != BuilderOutlineOp.EXTRACT_COMPONENT)
                            }
                            .map { it to viewModel.getEditorOutlineOpAvailability(selectedNode?.nodeId, it) }
                        CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                            Text(
                                text = "Outline Actions for: ${selectedNode?.title ?: "(Select a block below)"}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = style.text
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                opAvail.forEach { (op, avail) ->
                                    CairnSecondaryButton(
                                        onClick = {
                                            val id = selectedNode?.nodeId ?: return@CairnSecondaryButton
                                            when (op) {
                                                BuilderOutlineOp.ADD_CHILD -> showAddChildSheetForId = id
                                                BuilderOutlineOp.MOVE_UP -> viewModel.moveEditorNodeByStep(id, -1)
                                                BuilderOutlineOp.MOVE_DOWN -> viewModel.moveEditorNodeByStep(id, 1)
                                                BuilderOutlineOp.INDENT -> viewModel.indentEditorNode(id)
                                                BuilderOutlineOp.OUTDENT -> viewModel.outdentEditorNode(id)
                                                BuilderOutlineOp.WRAP_IN_CONTAINER -> viewModel.wrapEditorNodeInContainer(id)
                                                BuilderOutlineOp.EXTRACT_COMPONENT -> viewModel.extractEditorComponent(id)
                                                BuilderOutlineOp.DUPLICATE -> viewModel.duplicateEditorNode(id)
                                                BuilderOutlineOp.DELETE -> {
                                                    val impact = viewModel.getEditorDeleteImpact(id)
                                                    if (impact.hasWarnings) pendingDeleteImpact = impact
                                                    else viewModel.deleteEditorNode(id)
                                                }
                                                BuilderOutlineOp.SELECT -> {}
                                            }
                                        },
                                        enabled = avail.enabled
                                    ) {
                                        Text(op.label, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        draggingNodeId?.let { activeDragId ->
                            val targetPos = (dragTargetIndex ?: screenNodes.indexOfFirst { it.nodeId == activeDragId }).coerceIn(0, (screenNodes.size - 1).coerceAtLeast(0))
                            CairnSunkenBox(
                                borderColor = style.ember,
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Text(
                                    text = "Moving '${nodeMap[activeDragId]?.title ?: activeDragId}' -> drop at slot ${targetPos + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.emberText
                                )
                            }
                        }

                        screenNodes.forEachIndexed { idx, node ->
                            val isSelected = node.nodeId == session.selectedNodeId
                            val isDraggingSelf = draggingNodeId == node.nodeId
                            val isDragTarget = draggingNodeId != null && dragTargetIndex == idx && !isDraggingSelf
                            val depth = remember(orderedNodes, node.nodeId) {
                                (PluginVisualBuilderEngine.computeHierarchyDepthOfNode(nodeMap, node.nodeId) - 1).coerceAtLeast(0)
                            }
                            val isContainer = node.type == PluginNodeType.CONTAINER.id
                            var dragOffsetY by remember(node.nodeId, screenNodes.size) { mutableFloatStateOf(0f) }
                            val spokenSummary = remember(node, idx, screenNodes.size, depth) {
                                "Level $depth, ${PluginVisualEditorEngine.describeNodeForAccessibility(node, idx, screenNodes.size)}"
                            }

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = (depth * 18).coerceAtMost(72).dp)
                                    .clip(RoundedCornerShape(style.controlCorner))
                                    .clickable { viewModel.selectEditorNode(node.nodeId) }
                                    .then(
                                        if (session.mode == EditorCanvasMode.VISUAL_DRAG_DROP) {
                                            Modifier.pointerInput(node.nodeId, idx, screenNodes.size) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        draggingNodeId = node.nodeId
                                                        dragTargetIndex = idx
                                                        dragOffsetY = 0f
                                                    },
                                                    onDragEnd = {
                                                        val stepShift = (dragOffsetY / 110f).roundToInt()
                                                        val destIdx = (idx + stepShift).coerceIn(0, (screenNodes.size - 1).coerceAtLeast(0))
                                                        val destNode = screenNodes.getOrNull(destIdx)
                                                        if (destNode != null && destNode.nodeId != node.nodeId) {
                                                            val placement = if (destIdx > idx) BuilderDropPlacement.AFTER else BuilderDropPlacement.BEFORE
                                                            viewModel.moveEditorNodeRelative(node.nodeId, destNode.nodeId, placement)
                                                        }
                                                        dragOffsetY = 0f
                                                        draggingNodeId = null
                                                        dragTargetIndex = null
                                                    },
                                                    onDragCancel = {
                                                        dragOffsetY = 0f
                                                        draggingNodeId = null
                                                        dragTargetIndex = null
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragOffsetY += dragAmount.y
                                                        val stepShift = (dragOffsetY / 110f).roundToInt()
                                                        dragTargetIndex = (idx + stepShift).coerceIn(0, (screenNodes.size - 1).coerceAtLeast(0))
                                                    }
                                                )
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .semantics(mergeDescendants = false) {
                                        contentDescription = spokenSummary
                                        selected = isSelected
                                    },
                                shape = RoundedCornerShape(style.controlCorner),
                                color = when {
                                    isDraggingSelf -> style.surfaceRaised
                                    isDragTarget -> style.surfaceRaised
                                    isSelected -> style.surfaceRaised
                                    isContainer -> style.surface
                                    else -> style.surfaceSunken
                                },
                                border = BorderStroke(
                                    if (isDraggingSelf || isDragTarget || isSelected) 2.dp else 1.dp,
                                    when {
                                        isDraggingSelf -> style.primary
                                        isDragTarget -> style.ember
                                        isSelected -> style.primary
                                        else -> style.line
                                    }
                                ),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (session.mode == EditorCanvasMode.VISUAL_DRAG_DROP) {
                                            Icon(
                                                CairnIcons.Menu,
                                                contentDescription = null,
                                                tint = style.text2,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = if (depth > 0) "L$depth" else "${idx + 1}.",
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = CairnMonoFamily,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = style.emberText
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                node.title.ifBlank { "(Untitled block)" },
                                                fontWeight = FontWeight.SemiBold,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = style.text
                                            )
                                            val parentTag = if (node.parentId != null) {
                                                "Inside ${nodeMap[node.parentId]?.title ?: node.parentId} · "
                                            } else ""
                                            val capTag = if (showAdvanced && !node.capabilityRequired.isNullOrBlank()) {
                                                " · ${node.capabilityRequired}"
                                            } else ""
                                            val routeTag = if (showAdvanced && node.routeId.isNotBlank() && node.routeId != "main") {
                                                " · @${node.routeId}"
                                            } else ""
                                            Text(
                                                text = "$parentTag${PluginNodeType.fromId(node.type)?.label ?: node.type} · ${PluginVisualBuilderEngine.describeBlockInPlainEnglish(node.type)}$routeTag$capTag",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = style.text2
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val upAvail = viewModel.getEditorOutlineOpAvailability(node.nodeId, BuilderOutlineOp.MOVE_UP)
                                        val downAvail = viewModel.getEditorOutlineOpAvailability(node.nodeId, BuilderOutlineOp.MOVE_DOWN)
                                        IconButton(
                                            onClick = { viewModel.moveEditorNodeByStep(node.nodeId, -1) },
                                            enabled = upAvail.enabled,
                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        ) { Icon(CairnIcons.ArrowUp, contentDescription = "Move ${node.title} up", tint = if (upAvail.enabled) style.text else style.text3, modifier = Modifier.size(18.dp)) }
                                        IconButton(
                                            onClick = { viewModel.moveEditorNodeByStep(node.nodeId, 1) },
                                            enabled = downAvail.enabled,
                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        ) { Icon(CairnIcons.ArrowDown, contentDescription = "Move ${node.title} down", tint = if (downAvail.enabled) style.text else style.text3, modifier = Modifier.size(18.dp)) }
                                        IconButton(
                                            onClick = { viewModel.duplicateEditorNode(node.nodeId) },
                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        ) { Icon(CairnIcons.Copy, contentDescription = "Copy ${node.title}", tint = style.text2, modifier = Modifier.size(18.dp)) }
                                        IconButton(
                                            onClick = {
                                                val impact = viewModel.getEditorDeleteImpact(node.nodeId)
                                                if (impact.hasWarnings) pendingDeleteImpact = impact
                                                else viewModel.deleteEditorNode(node.nodeId)
                                            },
                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        ) { Icon(CairnIcons.Trash2, contentDescription = "Delete ${node.title}", tint = style.danger, modifier = Modifier.size(18.dp)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                SanctuarySectionCard(title = "CUSTOMIZE SELECTED BLOCK") {
                    if (selectedNode == null) {
                        Text(
                            text = "Tap any block in Your Screen Blocks above to edit its wording.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    } else {
                        OutlinedTextField(
                            value = selectedNode.title,
                            onValueChange = { viewModel.updateEditorNode(selectedNode.copy(title = it)) },
                            label = { Text("Block Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = selectedNode.body,
                            onValueChange = { viewModel.updateEditorNode(selectedNode.copy(body = it)) },
                            label = { Text("Guidance Copy") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        val showActionField = selectedNode.actionLabel.isNotBlank() ||
                            selectedNode.type in setOf(
                                PluginNodeType.FORM.id,
                                PluginNodeType.STATE_WRITE.id,
                                PluginNodeType.DELETE_RECORD.id,
                                PluginNodeType.VARIABLE_SET.id,
                                PluginNodeType.CONFIRMATION.id,
                                PluginNodeType.NAVIGATE_ROUTE.id,
                                PluginNodeType.TIMER_COUNTDOWN.id,
                                PluginNodeType.DISTILL_NOTE.id,
                                PluginNodeType.WIKILINK_INDEX.id
                            )
                        if (showActionField) {
                            OutlinedTextField(
                                value = selectedNode.actionLabel,
                                onValueChange = { viewModel.updateEditorNode(selectedNode.copy(actionLabel = it)) },
                                label = { Text("Action Button Label") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (declaredRoutes.size > 1) {
                            Text(
                                text = "Screen Location",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                declaredRoutes.forEach { r ->
                                    CairnSelectChip(
                                        label = r.title,
                                        selected = (selectedNode.routeId.ifBlank { "main" }) == r.routeId,
                                        onClick = {
                                            viewModel.setEditorNodeRoute(selectedNode.nodeId, r.routeId)
                                            selectBuilderRoute(r.routeId)
                                        },
                                        isEmberHighlight = true
                                    )
                                }
                            }
                        }

                        if (selectedNode.type == PluginNodeType.NAVIGATE_ROUTE.id) {
                            CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
                                Text(
                                    text = "Navigation Target Settings",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = style.text
                                )
                                Text(
                                    text = "Choose Destination Screen:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    declaredRoutes.forEach { r ->
                                        CairnSelectChip(
                                            label = "${r.title} (@${r.routeId})",
                                            selected = selectedNode.targetRouteId == r.routeId,
                                            onClick = {
                                                viewModel.updateEditorNode(selectedNode.copy(targetRouteId = r.routeId))
                                            },
                                            isEmberHighlight = true
                                        )
                                    }
                                }
                                val formattedRouteArgs = remember(selectedNode.targetRouteArgs) {
                                    selectedNode.targetRouteArgs.entries.joinToString(", ") { "${it.key}=${it.value}" }
                                }
                                var routeArgsDraft by remember(selectedNode.nodeId, formattedRouteArgs) {
                                    mutableStateOf(formattedRouteArgs)
                                }
                                OutlinedTextField(
                                    value = routeArgsDraft,
                                    onValueChange = { raw ->
                                        routeArgsDraft = raw
                                        val parsedArgs = LinkedHashMap<String, String>()
                                        raw.split(',').forEach { part ->
                                            val eq = part.indexOf('=')
                                            if (eq > 0) {
                                                val k = part.substring(0, eq).trim()
                                                val v = part.substring(eq + 1).trim()
                                                if (k.isNotBlank()) parsedArgs[k] = v
                                            }
                                        }
                                        viewModel.updateEditorNode(selectedNode.copy(targetRouteArgs = parsedArgs))
                                    },
                                    label = { Text("Route Parameters (key=value, ...)") },
                                    placeholder = { Text("tab=overview, focus=calm") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        if (selectedNode.type == PluginNodeType.TIMER_COUNTDOWN.id) {
                            CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
                                Text(
                                    text = "Bounded Timer Configuration (${selectedNode.timerMinutes.coerceIn(1, 30)} min, screen-only)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = style.text
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            val nextMin = (selectedNode.timerMinutes - 1).coerceIn(1, 30)
                                            viewModel.updateEditorNode(selectedNode.copy(timerMinutes = nextMin))
                                        }
                                    ) { Text("-1 min") }
                                    Text(
                                        text = "${selectedNode.timerMinutes.coerceIn(1, 30)} min",
                                        fontFamily = CairnMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = style.text
                                    )
                                    CairnSecondaryButton(
                                        onClick = {
                                            val nextMin = (selectedNode.timerMinutes + 1).coerceIn(1, 30)
                                            viewModel.updateEditorNode(selectedNode.copy(timerMinutes = nextMin))
                                        }
                                    ) { Text("+1 min") }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(style.smallCorner))
                                        .clickable(role = Role.Switch) {
                                            viewModel.updateEditorNode(selectedNode.copy(autoPause = !selectedNode.autoPause))
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Auto-Pause on Screen Switch",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text,
                                        modifier = Modifier.weight(1f)
                                    )
                                    CairnSwitch(
                                        checked = selectedNode.autoPause,
                                        onCheckedChange = {
                                            viewModel.updateEditorNode(selectedNode.copy(autoPause = it))
                                        },
                                        contentDescriptionLabel = "Auto-Pause on Screen Switch"
                                    )
                                }
                                Text(
                                    text = "Completion Sound Hook (non-alarm UI cue):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "none" to "None",
                                        "calm_bell" to "Calm Bell",
                                        "soft_chime" to "Soft Chime",
                                        "gentle_gong" to "Gentle Gong"
                                    ).forEach { (hookId, hookLabel) ->
                                        val currentHook = selectedNode.soundHook ?: "none"
                                        CairnSelectChip(
                                            label = hookLabel,
                                            selected = currentHook == hookId,
                                            onClick = {
                                                viewModel.updateEditorNode(selectedNode.copy(soundHook = hookId))
                                            },
                                            isEmberHighlight = true
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedNode.type == PluginNodeType.SEARCH_BAR.id) {
                            CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
                                Text(
                                    text = "Offline Search Bar Settings",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = style.text
                                )
                                OutlinedTextField(
                                    value = selectedNode.recordCollection.orEmpty(),
                                    onValueChange = {
                                        viewModel.updateEditorNode(
                                            selectedNode.copy(recordCollection = it.ifBlank { null })
                                        )
                                    },
                                    label = { Text("Target Collection (Blank = All)") },
                                    placeholder = { Text("notes") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = selectedNode.targetVariable ?: "search_query",
                                    onValueChange = {
                                        viewModel.updateEditorNode(
                                            selectedNode.copy(targetVariable = it.ifBlank { "search_query" })
                                        )
                                    },
                                    label = { Text("Query Variable Key") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Debounce:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2
                                    )
                                    CairnSecondaryButton(
                                        onClick = {
                                            val nextMs = (selectedNode.debounceMs - 100).coerceIn(100, 1000)
                                            viewModel.updateEditorNode(selectedNode.copy(debounceMs = nextMs))
                                        }
                                    ) { Text("-100ms") }
                                    Text(
                                        text = "${selectedNode.debounceMs.coerceIn(100, 1000)} ms",
                                        fontFamily = CairnMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = style.text
                                    )
                                    CairnSecondaryButton(
                                        onClick = {
                                            val nextMs = (selectedNode.debounceMs + 100).coerceIn(100, 1000)
                                            viewModel.updateEditorNode(selectedNode.copy(debounceMs = nextMs))
                                        }
                                    ) { Text("+100ms") }
                                }
                            }
                        }

                        if (selectedNode.type == PluginNodeType.DISTILL_NOTE.id) {
                            CairnSunkenBox(
                                borderColor = style.ember.copy(alpha = 0.45f),
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Text(
                                    text = "Rule-Based Note Distiller Settings",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = style.text
                                )
                                Text(
                                    text = DeterministicRuleDistiller.NON_AI_NOTICE + " (9-step local markdown parser extracting headings, bullets, action prefixes, questions, and [[WikiLinks]]).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.emberText
                                )
                                OutlinedTextField(
                                    value = selectedNode.sourceNodeId.orEmpty(),
                                    onValueChange = {
                                        viewModel.updateEditorNode(
                                            selectedNode.copy(sourceNodeId = it.ifBlank { null })
                                        )
                                    },
                                    label = { Text("Source Input Field / Variable Key") },
                                    placeholder = { Text("source_text") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = selectedNode.recordCollection.orEmpty(),
                                    onValueChange = {
                                        viewModel.updateEditorNode(
                                            selectedNode.copy(recordCollection = it.ifBlank { null })
                                        )
                                    },
                                    label = { Text("Destination Collection (e.g. notes)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        if (selectedNode.type == PluginNodeType.WIKILINK_INDEX.id) {
                            CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
                                Text(
                                    text = "[[WikiLink]] Graph Index Settings",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = style.text
                                )
                                OutlinedTextField(
                                    value = selectedNode.recordCollection ?: selectedNode.linkTargetCollection ?: "notes",
                                    onValueChange = {
                                        val cleaned = it.ifBlank { "notes" }
                                        viewModel.updateEditorNode(
                                            selectedNode.copy(
                                                recordCollection = cleaned,
                                                linkTargetCollection = cleaned
                                            )
                                        )
                                    },
                                    label = { Text("Notes Collection to Index") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                listOf(
                                    Triple("Include Reverse Backlinks", selectedNode.includeBacklinks) { nextVal: Boolean ->
                                        viewModel.updateEditorNode(selectedNode.copy(includeBacklinks = nextVal))
                                    },
                                    Triple("Exclude Archived Notes", selectedNode.excludeArchived) { nextVal: Boolean ->
                                        viewModel.updateEditorNode(selectedNode.copy(excludeArchived = nextVal))
                                    },
                                    Triple("Allow Creating Stub Notes", selectedNode.allowDanglingCreation) { nextVal: Boolean ->
                                        viewModel.updateEditorNode(selectedNode.copy(allowDanglingCreation = nextVal))
                                    }
                                ).forEach { (switchLabel, checked, onToggle) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(style.smallCorner))
                                            .clickable(role = Role.Switch) { onToggle(!checked) },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = switchLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.text,
                                            modifier = Modifier.weight(1f)
                                        )
                                        CairnSwitch(
                                            checked = checked,
                                            onCheckedChange = onToggle,
                                            contentDescriptionLabel = switchLabel
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedNode.type == PluginNodeType.DELETE_RECORD.id) {
                            OutlinedTextField(
                                value = selectedNode.confirmationPrompt,
                                onValueChange = {
                                    viewModel.updateEditorNode(
                                        selectedNode.copy(
                                            requiresConfirmation = true,
                                            confirmationPrompt = it
                                        )
                                    )
                                },
                                label = { Text("Confirmation Prompt") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (showAdvanced) {
                            HorizontalDivider(color = style.line)
                            Text("Theme Token:", style = MaterialTheme.typography.labelSmall, color = style.text2)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                PluginThemeTokenRegistry.allowedTokens.forEach { tok ->
                                    CairnSelectChip(
                                        label = tok,
                                        selected = selectedNode.themeToken == tok,
                                        onClick = { viewModel.updateEditorNode(selectedNode.copy(themeToken = tok)) },
                                        isEmberHighlight = true
                                    )
                                }
                            }
                            Text("Capability:", style = MaterialTheme.typography.labelSmall, color = style.text2)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CairnSelectChip(
                                    label = "Default",
                                    selected = selectedNode.capabilityRequired.isNullOrBlank(),
                                    onClick = { viewModel.updateEditorNode(selectedNode.copy(capabilityRequired = null)) },
                                    isEmberHighlight = true
                                )
                                PluginCapability.entries.forEach { cap ->
                                    CairnSelectChip(
                                        label = cap.id,
                                        selected = selectedNode.capabilityRequired == cap.id,
                                        onClick = { viewModel.updateEditorNode(selectedNode.copy(capabilityRequired = cap.id)) },
                                        isEmberHighlight = true
                                    )
                                }
                            }
                            if (isFormOrRecordNode(selectedNode)) {
                                OutlinedTextField(
                                    value = selectedNode.recordCollection.orEmpty(),
                                    onValueChange = {
                                        viewModel.updateEditorNode(
                                            selectedNode.copy(recordCollection = it.ifBlank { null })
                                        )
                                    },
                                    label = { Text("Isolated Collection Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (selectedNode.type == PluginNodeType.NAVIGATE_ROUTE.id) {
                                OutlinedTextField(
                                    value = selectedNode.targetRouteId.orEmpty(),
                                    onValueChange = {
                                        viewModel.updateEditorNode(
                                            selectedNode.copy(targetRouteId = it.ifBlank { null })
                                        )
                                    },
                                    label = { Text("Target Sub-Screen Route ID") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            val propertySpecs = remember(draft, selectedNode) {
                                viewModel.getPropertySpecsForSelectedNode(selectedNode)
                            }
                            PropertyFormInspectorCard(
                                node = selectedNode,
                                specs = propertySpecs,
                                onApplyValues = { editedMap -> viewModel.applyEditorPropertyValues(selectedNode.nodeId, editedMap) }
                            )
                        }

                        HorizontalDivider(color = style.line)
                        val curCmd = selectedNode.hostCommand
                        CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Host Command Suggestion (Phase 6)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = style.text
                                )
                                if (curCmd == null) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            viewModel.updateEditorNode(
                                                selectedNode.copy(
                                                    hostCommand = PluginHostCommandTrigger(
                                                        label = "Queue Focus Step",
                                                        commandType = "queue_suggestion",
                                                        title = "Optional Focus Draft",
                                                        summary = "User-confirmed suggestion from ${draft.displayName.ifBlank { "Add-On" }}",
                                                        suggestionKind = "timeblock",
                                                        suggestionDurationMin = 25
                                                    )
                                                )
                                            )
                                        }
                                    ) { Text("Attach Suggestion") }
                                } else {
                                    CairnSecondaryButton(
                                        onClick = { viewModel.updateEditorNode(selectedNode.copy(hostCommand = null)) }
                                    ) { Text("Remove", color = style.danger) }
                                }
                            }
                            if (curCmd != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "queue_suggestion" to "Queue Draft",
                                        "open_host_route" to "Open Host Screen"
                                    ).forEach { (cmdTypeId, cmdLabel) ->
                                        CairnSelectChip(
                                            label = cmdLabel,
                                            selected = curCmd.commandType == cmdTypeId,
                                            onClick = {
                                                viewModel.updateEditorNode(
                                                    selectedNode.copy(
                                                        hostCommand = curCmd.copy(
                                                            commandType = cmdTypeId,
                                                            targetRoute = if (cmdTypeId == "open_host_route") (curCmd.targetRoute ?: "today") else null
                                                        )
                                                    )
                                                )
                                            },
                                            isEmberHighlight = true
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = curCmd.label,
                                    onValueChange = {
                                        viewModel.updateEditorNode(selectedNode.copy(hostCommand = curCmd.copy(label = it)))
                                    },
                                    label = { Text("Trigger Button Label") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = curCmd.title,
                                    onValueChange = {
                                        viewModel.updateEditorNode(selectedNode.copy(hostCommand = curCmd.copy(title = it)))
                                    },
                                    label = { Text("Confirmation Headline") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (curCmd.commandType == "open_host_route") {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("today", "timeblocking", "growth", "insights", "settings").forEach { routeKey ->
                                            CairnSelectChip(
                                                label = routeKey,
                                                selected = curCmd.targetRoute == routeKey,
                                                onClick = {
                                                    viewModel.updateEditorNode(
                                                        selectedNode.copy(hostCommand = curCmd.copy(targetRoute = routeKey))
                                                    )
                                                },
                                                isEmberHighlight = true
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tier-4 Appearance & Media Pack Authoring Card
            item(key = "tier4-appearance-authoring") {
                val appPack = draft.document.appearancePack
                val cleanIdPrefix = draft.pluginId.replace(Regex("[^a-zA-Z0-9_]"), "_").ifBlank { "custom_pack" }
                SanctuarySectionCard(title = "TIER-4 APPEARANCE & MEDIA PACKS") {
                    if (appPack == null) {
                        Text(
                            text = "Attach offline WCAG-audited themes, allowlisted typography scales, <=350ms reduced-motion presets, non-alarm meditation audio cues, and preview-only Watch dials.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.updateEditorDraftAppearancePack(
                                    PluginAppearancePackBundle(
                                        themePack = PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS.first().copy(
                                            packId = "${cleanIdPrefix}_theme",
                                            name = "${draft.displayName.ifBlank { "Custom" }} Theme"
                                        ),
                                        fontPack = PluginAppearanceAndMediaEngine.BUILTIN_FONT_PACKS.first().copy(
                                            packId = "${cleanIdPrefix}_font",
                                            name = "Builder Typography Pack"
                                        ),
                                        motionPack = PluginAppearanceAndMediaEngine.BUILTIN_MOTION_PACKS[1].copy(
                                            packId = "${cleanIdPrefix}_motion",
                                            name = "Gentle Motion (180ms)"
                                        ),
                                        watchCatalog = listOf(
                                            PluginAppearanceAndMediaEngine.BUILTIN_WATCH_DIAL_CATALOG.first().copy(
                                                dialId = "${cleanIdPrefix}_dial_1",
                                                name = "${draft.displayName.ifBlank { "Calm" }} Focus Dial",
                                                syncStatus = "PREVIEW_ONLY_NO_WEARABLE_SDK"
                                            )
                                        )
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Enable Tier-4 Appearance & Media Bundle")
                        }
                    } else {
                        val themeAudit = remember(appPack.themePack) {
                            appPack.themePack?.let { PluginAppearanceAndMediaEngine.auditAndApplyThemePack(it) }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CairnTagBadge(
                                text = if (themeAudit?.passedWcagAa != false) "WCAG AA PASS" else "CONTRAST FIX NEEDED",
                                isEmber = themeAudit?.passedWcagAa == false,
                                tint = if (themeAudit?.passedWcagAa != false) style.ok else style.danger
                            )
                            CairnSecondaryButton(
                                onClick = { viewModel.updateEditorDraftAppearancePack(null) }
                            ) { Text("Remove Bundle", color = style.danger) }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS.forEach { preset ->
                                CairnSelectChip(
                                    label = "Theme: ${preset.name}",
                                    selected = appPack.themePack?.description == preset.description,
                                    onClick = {
                                        viewModel.updateEditorDraftAppearancePack(
                                            appPack.copy(
                                                themePack = preset.copy(
                                                    packId = appPack.themePack?.packId ?: "${cleanIdPrefix}_theme",
                                                    name = appPack.themePack?.name?.ifBlank { preset.name } ?: preset.name
                                                )
                                            )
                                        )
                                    },
                                    isEmberHighlight = true
                                )
                            }
                        }

                        appPack.themePack?.let { tp ->
                            OutlinedTextField(
                                value = tp.name,
                                onValueChange = {
                                    viewModel.updateEditorDraftAppearancePack(appPack.copy(themePack = tp.copy(name = it)))
                                },
                                label = { Text("Theme Pack Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        appPack.fontPack?.let { fp ->
                            Text("Allowlisted Font Scale (${String.format(Locale.US, "%.2f", fp.scaleFactor)}x):", style = MaterialTheme.typography.labelSmall, color = style.text2)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                PluginAppearanceAndMediaEngine.ALLOWLISTED_FONT_STACK_LABELS.forEach { (stack, label) ->
                                    CairnSelectChip(
                                        label = label,
                                        selected = fp.displayFont == stack,
                                        onClick = {
                                            viewModel.updateEditorDraftAppearancePack(
                                                appPack.copy(fontPack = fp.copy(displayFont = stack))
                                            )
                                        },
                                        isEmberHighlight = true
                                    )
                                }
                            }
                        }

                        appPack.motionPack?.let { mp ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Motion: ${mp.durationMs}ms", fontFamily = CairnMonoFamily, style = MaterialTheme.typography.labelSmall, color = style.text)
                                listOf(0 to "0ms Static", 120 to "120ms Crisp", 240 to "240ms Smooth").forEach { (ms, label) ->
                                    CairnSelectChip(
                                        label = label,
                                        selected = mp.durationMs == ms,
                                        onClick = {
                                            viewModel.updateEditorDraftAppearancePack(
                                                appPack.copy(motionPack = mp.copy(durationMs = ms, obeysReducedMotion = true))
                                            )
                                        },
                                        isEmberHighlight = true
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (appPack.audioPack == null) {
                                CairnSecondaryButton(
                                    onClick = {
                                        viewModel.updateEditorDraftAppearancePack(
                                            appPack.copy(
                                                audioPack = PluginAppearanceAndMediaEngine.BUILTIN_AUDIO_PACK.copy(
                                                    packId = "${cleanIdPrefix}_audio",
                                                    name = "${draft.displayName.ifBlank { "Calm" }} Audio Cues",
                                                    alarmChannelTouched = false
                                                )
                                            )
                                        )
                                    }
                                ) { Text("Add Audio Cue Pack") }
                            } else {
                                CairnSecondaryButton(
                                    onClick = {
                                        val tone = appPack.audioPack.tones.firstOrNull()
                                        if (tone != null) {
                                            editorScope.launch(Dispatchers.Default) {
                                                PluginAppearanceAndMediaEngine.previewAudioToneSafe(tone)
                                            }
                                            previewNotice = "Previewed non-alarm cue '${tone.label}'."
                                        }
                                    }
                                ) {
                                    Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Preview Tone")
                                }
                                CairnSecondaryButton(
                                    onClick = { viewModel.updateEditorDraftAppearancePack(appPack.copy(audioPack = null)) }
                                ) { Text("Remove Audio", color = style.danger) }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Watch Dial Presets (${appPack.watchCatalog.orEmpty().size}) · PREVIEW_ONLY",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2
                            )
                            CairnSecondaryButton(
                                onClick = {
                                    val existing = appPack.watchCatalog.orEmpty()
                                    val nextIdx = existing.size + 1
                                    viewModel.updateEditorDraftAppearancePack(
                                        appPack.copy(
                                            watchCatalog = existing + WatchDialPreset(
                                                dialId = "${cleanIdPrefix}_dial_$nextIdx",
                                                name = "Dial Preset $nextIdx",
                                                layout = "ring_focus",
                                                accentToken = "secondary",
                                                showsHabitRatio = true,
                                                showsNextBlockWindow = true,
                                                syncStatus = "PREVIEW_ONLY_NO_WEARABLE_SDK"
                                            )
                                        )
                                    )
                                }
                            ) { Text("Add Watch Dial") }
                        }
                    }
                }
            }

            if (showAdvanced) {
                item {
                    SanctuarySectionCard(title = "COMPONENTS, VARIABLES & GRAPH CONNECTIONS") {
                        if (draft.components.isNotEmpty()) {
                            Text(
                                text = "Extracted Components (${draft.components.size}): ${draft.components.joinToString { it.name }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.emberText
                            )
                            HorizontalDivider(color = style.line)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = newVarKey,
                                onValueChange = { newVarKey = it },
                                label = { Text("Var Key") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = newVarLabel,
                                onValueChange = { newVarLabel = it },
                                label = { Text("Label") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                PluginValueType.TEXT.id,
                                PluginValueType.ENUM.id,
                                PluginValueType.NUMBER.id,
                                PluginValueType.BOOLEAN.id
                            ).forEach { vt ->
                                CairnSelectChip(
                                    label = vt,
                                    selected = newVarType == vt,
                                    onClick = { newVarType = vt },
                                    isEmberHighlight = true
                                )
                            }
                        }
                        CairnSecondaryButton(
                            onClick = {
                                if (newVarKey.isNotBlank()) {
                                    viewModel.addEditorVariable(
                                        PluginVariableDef(
                                            key = newVarKey.trim().lowercase().replace(' ', '_'),
                                            label = newVarLabel.ifBlank { newVarKey.trim() },
                                            type = newVarType,
                                            enumOptions = if (newVarType == PluginValueType.ENUM.id) listOf("calm", "mixed", "strained") else emptyList()
                                        )
                                    )
                                    newVarKey = ""
                                    newVarLabel = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Add Typed Variable") }

                        if (orderedNodes.size >= 2) {
                            HorizontalDivider(color = style.line)
                            Text("Connect Nodes (checked for cycles, depth & port type compatibility):", style = MaterialTheme.typography.labelSmall, color = style.text2)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                orderedNodes.take(6).forEach { n ->
                                    CairnSelectChip(
                                        label = "From: ${n.title.take(12)}",
                                        selected = connectFromId == n.nodeId,
                                        onClick = { connectFromId = n.nodeId },
                                        isEmberHighlight = true
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                orderedNodes.take(6).forEach { n ->
                                    CairnSelectChip(
                                        label = "To: ${n.title.take(12)}",
                                        selected = connectToId == n.nodeId,
                                        onClick = { connectToId = n.nodeId },
                                        isEmberHighlight = true
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                CairnSecondaryButton(
                                    onClick = {
                                        if (connectFromId.isNotBlank() && connectToId.isNotBlank()) {
                                            viewModel.connectEditorNodes(connectFromId, connectToId, connectType)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Connect ($connectType)") }
                                CairnSelectChip(
                                    label = "Type: $connectType",
                                    selected = connectType == PluginValueType.TEXT.id,
                                    onClick = { connectType = if (connectType == PluginValueType.TEXT.id) PluginValueType.ENUM.id else PluginValueType.TEXT.id },
                                    isEmberHighlight = true
                                )
                            }
                        }
                    }
                }
            }

            item {
                SanctuarySectionCard(title = "ADD A BLOCK") {
                    Text(
                        text = "Tap any block below to add it to your screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    OutlinedTextField(
                        value = session.paletteQuery,
                        onValueChange = { viewModel.setEditorPaletteFilter(it, session.paletteCategory) },
                        label = { Text("Filter blocks...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PluginVisualEditorEngine.paletteCategories.forEach { cat ->
                            CairnSelectChip(
                                label = cat,
                                selected = session.paletteCategory == cat,
                                onClick = { viewModel.setEditorPaletteFilter(session.paletteQuery, cat) },
                                isEmberHighlight = true
                            )
                        }
                    }

                    val scopedSelectedNode = selectedNode?.takeIf {
                        (it.routeId.ifBlank { "main" }) == currentRouteId
                    }
                    Text(
                        text = "Insertion Placement relative to '${scopedSelectedNode?.title ?: "end of screen"}':",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BuilderDropPlacement.entries.forEach { placement ->
                            val insideBlocked = placement == BuilderDropPlacement.INSIDE &&
                                scopedSelectedNode?.type != PluginNodeType.CONTAINER.id
                            CairnSelectChip(
                                label = if (insideBlocked) "${placement.label} (Select Container)" else placement.label,
                                selected = insertPlacement == placement,
                                onClick = { insertPlacement = placement },
                                isEmberHighlight = true
                            )
                        }
                    }

                    val activePlacement = if (insertPlacement == BuilderDropPlacement.INSIDE && scopedSelectedNode?.type != PluginNodeType.CONTAINER.id) {
                        BuilderDropPlacement.AFTER
                    } else {
                        insertPlacement
                    }
                    val filteredPalette = PluginVisualEditorEngine.paletteItems.filter { item ->
                        (session.paletteCategory == "All" || item.category == session.paletteCategory) &&
                            (session.paletteQuery.isBlank() ||
                                item.title.contains(session.paletteQuery, ignoreCase = true) ||
                                PluginVisualBuilderEngine.describeBlockInPlainEnglish(item.nodeType.id)
                                    .contains(session.paletteQuery, ignoreCase = true))
                    }
                    filteredPalette.forEach { item ->
                        val dropBlockReason = remember(draft, scopedSelectedNode, activePlacement, currentRouteId, item) {
                            PluginVisualBuilderEngine.validateDropPlacement(
                                draft = draft,
                                movingNodeId = null,
                                targetNodeId = scopedSelectedNode?.nodeId,
                                placement = activePlacement,
                                candidateNode = PluginNodeDef(
                                    nodeId = "probe",
                                    type = item.nodeType.id,
                                    title = item.defaultTitle,
                                    routeId = currentRouteId,
                                    capabilityRequired = item.capabilityRequired
                                )
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .clickable(role = Role.Button) {
                                    viewModel.insertEditorPaletteItemRelative(
                                        item,
                                        scopedSelectedNode?.nodeId,
                                        activePlacement,
                                        currentRouteId
                                    )
                                },
                            shape = RoundedCornerShape(style.controlCorner),
                            color = if (dropBlockReason == null) style.surfaceSunken else style.dangerSoft,
                            border = BorderStroke(
                                1.dp,
                                if (dropBlockReason == null) style.line else style.danger
                            ),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (dropBlockReason == null) style.text else style.danger
                                    )
                                    Text(
                                        text = dropBlockReason ?: PluginVisualBuilderEngine.describeBlockInPlainEnglish(item.nodeType.id),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (dropBlockReason == null) style.text2 else style.danger
                                    )
                                }
                                Icon(
                                    CairnIcons.Plus,
                                    contentDescription = "Add ${item.title}",
                                    tint = if (dropBlockReason == null) style.primary else style.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = style.line)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CairnSecondaryButton(onClick = { builderStep = 1 }) {
                            Icon(CairnIcons.ChevronLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Back to Name")
                        }
                        CairnPrimaryButton(onClick = { builderStep = 3 }) {
                            Text("Check & Install")
                            Spacer(Modifier.width(6.dp))
                            Icon(CairnIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // STEP 3: Plain-English Readiness, Offline Permissions, Scenario Check & Install
        if (builderStep == 3) {
            item {
                val hasErrors = compatReport.blockingErrors.isNotEmpty()
                SanctuarySectionCard(
                    title = if (!hasErrors) "READY TO INSTALL" else "${compatReport.blockingErrors.size} QUICK FIX(ES) BEFORE INSTALLING"
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (!hasErrors) CairnIcons.CheckCircle2 else CairnIcons.AlertTriangle,
                            contentDescription = null,
                            tint = if (!hasErrors) style.ok else style.danger,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (!hasErrors) {
                                "All offline safety, touch-target, and layout checks passed cleanly."
                            } else {
                                "Resolve the items below, then return here to install your add-on."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }

                    val allIssues = compatReport.blockingErrors + compatReport.warnings
                    allIssues.forEach { issue ->
                        val explained = PluginVisualBuilderEngine.explainIssueInPlainEnglish(issue)
                        CairnSunkenBox(
                            borderColor = if (issue.severity == "error") style.danger.copy(alpha = 0.55f) else style.ember.copy(alpha = 0.45f),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Text(
                                text = explained.headline,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = explained.fixHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                            if (showAdvanced) {
                                Text(
                                    text = explained.technicalDetail,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                            if (!issue.nodeId.isNullOrBlank()) {
                                CairnSecondaryButton(
                                    onClick = {
                                        viewModel.openValidationError(issue)
                                        builderStep = 2
                                    }
                                ) { Text("Go to Block") }
                            }
                        }
                    }

                    if (showAdvanced) {
                        LiveCompatibilityCard(
                            report = compatReport,
                            expanded = showAllCompatDetails,
                            onToggleExpand = { showAllCompatDetails = !showAllCompatDetails },
                            onClickIssue = { issue ->
                                viewModel.openValidationError(issue)
                                builderStep = 2
                            },
                            onCopyErrors = {
                                val txt = compatReport.blockingErrors.joinToString("\n") { "[${it.code}] ${it.message}" }
                                clipboard.setText(AnnotatedString(txt))
                                viewModel.showToast("Validation errors copied")
                            }
                        )
                    }

                    HorizontalDivider(color = style.line)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(CairnIcons.Shield, contentDescription = null, tint = style.ok, modifier = Modifier.size(18.dp))
                        Text(
                            text = "What this add-on can do (100% Offline)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                    compatReport.requiredCapabilities.forEach { cap ->
                        CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                            Text(
                                text = PluginVisualBuilderEngine.describePermissionInPlainEnglish(cap.id),
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text
                            )
                            if (showAdvanced) {
                                Text(
                                    text = cap.id,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                        }
                    }
                    Text(
                        text = "No internet access · No alarms or background jobs · Never touches your private Cairn vault.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )

                    HorizontalDivider(color = style.line)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CairnSecondaryButton(onClick = { builderStep = 2 }) {
                            Icon(CairnIcons.ChevronLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Back to Design")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CairnSecondaryButton(onClick = { viewModel.saveEditorDraft() }) {
                                Icon(CairnIcons.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save Draft")
                            }
                            CairnPrimaryButton(
                                enabled = !hasErrors,
                                onClick = {
                                    val rep = viewModel.evaluateEditorPreExportGates()
                                    if (rep.allPassed) {
                                        viewModel.stageCompiledEditorDraftForInstall()
                                        onOpenManager()
                                    }
                                }
                            ) {
                                Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Install & Open Add-On")
                            }
                        }
                    }
                }
            }

            item {
                SanctuarySectionCard(title = "TEST DIFFERENT SCENARIOS") {
                    val presetInfo = when (activeSimPreset) {
                        PluginSimulationPreset.EMPTY_OFFLINE -> "First Run" to "Shows what a new user sees on first launch."
                        PluginSimulationPreset.SAVED_RECORD -> "After Saving" to "Shows an example entry already saved locally."
                        PluginSimulationPreset.MISSING_PERMISSIONS -> "No Permission" to "Verifies the add-on blocks cleanly without permission."
                        PluginSimulationPreset.BOUNDARY_QUOTA -> "Long Input Check" to "Verifies text limits stay safe inside quotas."
                    }
                    Text(
                        text = presetInfo.second,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            PluginSimulationPreset.EMPTY_OFFLINE to "First Run",
                            PluginSimulationPreset.SAVED_RECORD to "After Saving",
                            PluginSimulationPreset.MISSING_PERMISSIONS to "No Permission",
                            PluginSimulationPreset.BOUNDARY_QUOTA to "Long Input Check"
                        ).forEach { (preset, friendlyLabel) ->
                            CairnSecondaryButton(
                                onClick = {
                                    activeSimPreset = preset
                                    viewModel.runEditorSimulation(preset)
                                },
                                isActive = activeSimPreset == preset
                            ) { Text(friendlyLabel, style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                    simReport?.let { rep ->
                        val statusSuffix = if (showAdvanced) " (${rep.simulatedActionStatus})" else ""
                        Text(
                            text = "Check result: ${rep.simulatedActionMessage}$statusSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.emberText,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                        PluginDeclarativeRenderer(
                            pluginId = draft.pluginId,
                            renderResult = rep.renderResult,
                            initialValues = rep.renderResult.resolvedVariables,
                            onExecuteAction = { _, _, _ -> }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteImpact?.let { impact ->
        Dialog(onDismissRequest = { pendingDeleteImpact = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.danger.copy(alpha = 0.65f)),
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Confirm Delete: ${impact.nodeTitle}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = style.danger
                    )
                    impact.warnings.forEach { w ->
                        Text("• $w", style = MaterialTheme.typography.bodySmall, color = style.text)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.deleteEditorNode(impact.nodeId)
                                pendingDeleteImpact = null
                            },
                            containerColor = style.danger,
                            contentColor = style.onPrimary,
                            modifier = Modifier.weight(1f)
                        ) { Text("Delete Block") }
                        CairnSecondaryButton(
                            onClick = { pendingDeleteImpact = null },
                            modifier = Modifier.weight(1f)
                        ) { Text("Cancel") }
                    }
                }
            }
        }
    }

    showAddChildSheetForId?.let { containerId ->
        Dialog(onDismissRequest = { showAddChildSheetForId = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 580.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Add Child inside Container", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = style.text)
                    PluginVisualEditorEngine.paletteItems.forEach { item ->
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.addEditorChildNode(containerId, item, currentRouteId)
                                showAddChildSheetForId = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Add ${item.title}") }
                    }
                    CairnSecondaryButton(
                        onClick = { showAddChildSheetForId = null },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Cancel") }
                }
            }
        }
    }

    if (showHistoryDialog) {
        Dialog(onDismissRequest = { showHistoryDialog = false }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 600.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Version History (${draftHistory.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = style.text
                            )
                            Text(
                                text = "Up to 15 local snapshots per draft. Restoring stays on Undo stack.",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                        IconButton(
                            onClick = { showHistoryDialog = false },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(CairnIcons.X, contentDescription = "Close Version History", tint = style.text2)
                        }
                    }

                    OutlinedTextField(
                        value = checkpointReasonInput,
                        onValueChange = { checkpointReasonInput = it },
                        label = { Text("Snapshot note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CairnPrimaryButton(
                        onClick = { viewModel.saveManualDraftCheckpoint(checkpointReasonInput) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(CairnIcons.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Snapshot Now")
                    }

                    HorizontalDivider(color = style.line)

                    if (draftHistory.isEmpty()) {
                        Text(
                            text = "No snapshots saved yet. Tap Save Draft or Save Snapshot Now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    } else {
                        draftHistory.forEach { cp ->
                            val tsText = remember(cp.savedAtEpochMs) {
                                SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(cp.savedAtEpochMs))
                            }
                            val diffText = remember(cp, draft) {
                                PluginVisualBuilderEngine.summarizeDraftDiff(cp.draft, draft)
                            }
                            CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "${cp.reason} · $tsText",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.text
                                        )
                                        Text(
                                            text = cp.summary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text2
                                        )
                                        Text(
                                            text = "vs current: $diffText",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = CairnMonoFamily,
                                            color = style.emberText
                                        )
                                    }
                                    CairnSecondaryButton(
                                        onClick = {
                                            viewModel.restoreDraftCheckpoint(cp)
                                            showHistoryDialog = false
                                        }
                                    ) {
                                        Text("Restore")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLoadDraftDialog) {
        LoadBloomDraftIntoBuilderDialog(
            onChooseFile = { uri, onResult -> viewModel.loadBloomDraftIntoEditorFromUri(uri, onResult) },
            onLoadJson = { raw -> viewModel.loadBloomDraftJsonIntoEditor(raw) },
            onCopyErrors = { err ->
                clipboard.setText(AnnotatedString(err))
                viewModel.showToast("Draft errors copied")
            },
            onDismiss = { showLoadDraftDialog = false }
        )
    }

    exportedDraftJson?.let { rawJson ->
        ExportBloomDraftDialog(
            fileName = "${draft.pluginId.ifBlank { "custom-addon" }}.bloomdraft.json",
            rawJson = rawJson,
            onSaveToUri = { uri -> viewModel.saveBloomDraftJsonToUri(uri) },
            onCopy = {
                clipboard.setText(AnnotatedString(rawJson))
                viewModel.showToast("Copied .bloomdraft.json")
            },
            onDismiss = { viewModel.dismissExportBloomDraftJson() }
        )
    }

    gateReport?.let { rep ->
        PreExportGatesDialog(
            report = rep,
            onClickIssue = { issue ->
                viewModel.dismissEditorGateReport()
                viewModel.openValidationError(issue)
                builderStep = 2
            },
            onProceedExportZip = {
                viewModel.dismissEditorGateReport()
                exportZipLauncher.launch("${draft.pluginId.ifBlank { "custom-addon" }}.bloomplugin")
            },
            onProceedStage = {
                viewModel.dismissEditorGateReport()
                viewModel.stageCompiledEditorDraftForInstall()
                onOpenManager()
            },
            onDismiss = { viewModel.dismissEditorGateReport() }
        )
    }

    exportContextPreview?.let { preview ->
        ExportContextDialog(
            preview = preview,
            installedPlugins = registry,
            onRegenerate = { prompt, incMeta, attId ->
                viewModel.prepareExportContextPreview(prompt, incMeta, attId)
            },
            onSaveToUri = { uri -> viewModel.saveExportContextToUri(uri) },
            onDismiss = { viewModel.dismissExportContextPreview() }
        )
    }

    if (showScreenManagerDialog) {
        ScreenManagerDialog(
            routes = declaredRoutes,
            orderedNodes = orderedNodes,
            activeRouteId = currentRouteId,
            onSelectRoute = { selectBuilderRoute(it) },
            onAddRoute = { id, title, desc ->
                viewModel.addEditorRoute(id, title, desc)
                selectBuilderRoute(id)
            },
            onUpdateRoute = { id, title, desc -> viewModel.updateEditorRoute(id, title, desc) },
            onDeleteRoute = { id ->
                viewModel.deleteEditorRoute(id, "main")
                if (activeRouteId == id) {
                    selectBuilderRoute("main")
                }
            },
            onDismiss = { showScreenManagerDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScreenManagerDialog(
    routes: List<PluginScreenRouteDef>,
    orderedNodes: List<PluginNodeDef>,
    activeRouteId: String,
    onSelectRoute: (String) -> Unit,
    onAddRoute: (routeId: String, title: String, description: String) -> Unit,
    onUpdateRoute: (routeId: String, title: String, description: String) -> Unit,
    onDeleteRoute: (routeId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var renamingRouteId by rememberSaveable { mutableStateOf<String?>(null) }
    var renameTitleInput by rememberSaveable { mutableStateOf("") }
    var renameDescInput by rememberSaveable { mutableStateOf("") }
    var confirmDeleteRoute by remember { mutableStateOf<PluginScreenRouteDef?>(null) }
    var newRouteIdInput by rememberSaveable { mutableStateOf("") }
    var newRouteTitleInput by rememberSaveable { mutableStateOf("") }
    var newRouteDescInput by rememberSaveable { mutableStateOf("") }
    var routeFormError by rememberSaveable { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(14.dp).imePadding(),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 660.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(CairnIcons.Layers, contentDescription = null, tint = style.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Manage Screens & Sub-Routes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    CairnSecondaryButton(onClick = onDismiss) { Text("Close") }
                }

                Text(
                    text = "Build multi-screen hubs offline. Deleting any custom screen safely reassigns its blocks to Main Screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                Text(
                    text = "Current Screens (${routes.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = style.text
                )

                routes.forEach { route ->
                    val blockCount = orderedNodes.count { (it.routeId.ifBlank { "main" }) == route.routeId }
                    val isMain = route.routeId == "main"
                    val isEditing = renamingRouteId == route.routeId
                    CairnSunkenBox(
                        borderColor = if (route.routeId == activeRouteId) style.primary else style.line,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        if (isEditing) {
                            OutlinedTextField(
                                value = renameTitleInput,
                                onValueChange = { renameTitleInput = it },
                                label = { Text("Screen Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = renameDescInput,
                                onValueChange = { renameDescInput = it },
                                label = { Text("Description (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                CairnPrimaryButton(
                                    onClick = {
                                        if (renameTitleInput.isNotBlank()) {
                                            onUpdateRoute(route.routeId, renameTitleInput.trim(), renameDescInput.trim())
                                            renamingRouteId = null
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Save") }
                                CairnSecondaryButton(
                                    onClick = { renamingRouteId = null },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Cancel") }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "${route.title} (@${route.routeId})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    if (route.description.isNotBlank()) {
                                        Text(
                                            text = route.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text2
                                        )
                                    }
                                    Text(
                                        text = "$blockCount block(s) assigned",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = style.emberText
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (route.routeId != activeRouteId) {
                                        CairnSecondaryButton(onClick = { onSelectRoute(route.routeId) }) {
                                            Text("Open")
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            renamingRouteId = route.routeId
                                            renameTitleInput = route.title
                                            renameDescInput = route.description
                                        },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(CairnIcons.Edit3, contentDescription = "Rename ${route.title}", tint = style.text, modifier = Modifier.size(18.dp))
                                    }
                                    if (!isMain && routes.size > 1) {
                                        IconButton(
                                            onClick = { confirmDeleteRoute = route },
                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        ) {
                                            Icon(CairnIcons.Trash2, contentDescription = "Delete ${route.title}", tint = style.danger, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                confirmDeleteRoute?.let { deleting ->
                    val affectedCount = orderedNodes.count { (it.routeId.ifBlank { "main" }) == deleting.routeId }
                    CairnSunkenBox(
                        borderColor = style.danger,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(
                            text = "Confirm Deleting Screen '${deleting.title}'",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = style.danger
                        )
                        Text(
                            text = "$affectedCount block(s) currently placed here will be safely moved to Main Screen so no work is lost.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            CairnPrimaryButton(
                                onClick = {
                                    onDeleteRoute(deleting.routeId)
                                    confirmDeleteRoute = null
                                },
                                containerColor = style.danger,
                                contentColor = style.onPrimary,
                                modifier = Modifier.weight(1f)
                            ) { Text("Delete & Reassign") }
                            CairnSecondaryButton(
                                onClick = { confirmDeleteRoute = null },
                                modifier = Modifier.weight(1f)
                            ) { Text("Cancel") }
                        }
                    }
                }

                HorizontalDivider(color = style.line)
                Text(
                    text = "Add New Sub-Screen",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = style.text
                )
                OutlinedTextField(
                    value = newRouteIdInput,
                    onValueChange = { raw ->
                        newRouteIdInput = raw.lowercase().replace(Regex("[^a-z0-9_-]"), "")
                        routeFormError = null
                    },
                    label = { Text("Route ID (slug, e.g. rehearsal)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newRouteTitleInput,
                    onValueChange = {
                        newRouteTitleInput = it
                        routeFormError = null
                    },
                    label = { Text("Screen Title (e.g. Action Rehearsal)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newRouteDescInput,
                    onValueChange = { newRouteDescInput = it },
                    label = { Text("Description (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                routeFormError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
                }
                CairnPrimaryButton(
                    onClick = {
                        val slug = newRouteIdInput.trim().lowercase()
                        val title = newRouteTitleInput.trim()
                        if (!slug.matches(Regex("^[a-z0-9_-]{1,32}$"))) {
                            routeFormError = "Route ID must be 1–32 lowercase letters, digits, hyphens, or underscores."
                        } else if (title.isBlank()) {
                            routeFormError = "Screen title is required."
                        } else if (routes.any { it.routeId == slug }) {
                            routeFormError = "Route '$slug' already exists."
                        } else {
                            onAddRoute(slug, title, newRouteDescInput.trim())
                            onSelectRoute(slug)
                            newRouteIdInput = ""
                            newRouteTitleInput = ""
                            newRouteDescInput = ""
                            routeFormError = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Screen Route")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveCompatibilityCard(
    report: BuilderCompatibilityReport,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onClickIssue: (PluginValidationIssue) -> Unit,
    onCopyErrors: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    CairnCard(
        color = if (report.valid) style.surface else style.dangerSoft,
        borderColor = if (report.valid) style.ok.copy(alpha = 0.55f) else style.danger.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (report.valid) "LIVE COMPATIBILITY: VALID" else "LIVE COMPATIBILITY: BLOCKED (${report.blockingErrors.size} error(s))",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (report.valid) style.ok else style.danger,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            CairnSecondaryButton(onClick = onToggleExpand) {
                Text(if (expanded) "Hide Metrics" else "All 12 Checks")
            }
        }

        Text(
            text = "Native: ${report.nativeSupport}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = style.text
        )
        Text(
            text = "Preview: ${report.previewSupport}",
            style = MaterialTheme.typography.labelSmall,
            color = style.text2
        )

        if (expanded || !report.valid || report.warnings.isNotEmpty()) {
            Text("Capabilities: ${report.requiredCapabilities.joinToString { it.id }.ifBlank { "none" }}", style = MaterialTheme.typography.labelSmall, color = style.text2)
            if (report.undeclaredCapabilities.isNotEmpty() || report.deniedCapabilities.isNotEmpty()) {
                Text(
                    text = "Undeclared: ${report.undeclaredCapabilities.joinToString().ifBlank { "none" }} • Denied: ${report.deniedCapabilities.joinToString().ifBlank { "none" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.danger
                )
            }
            Text(
                text = "Host Projections: ${report.hostProjectionsRequested.ifEmpty { listOf("none (Tier 1 clean)") }.joinToString()} • Host Commands: ${report.hostCommandsRequested.ifEmpty { listOf("none") }.joinToString()}",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
            Text(
                text = "Storage Est: ${report.estimatedStorageBytes}/${report.storageQuotaBytes} B • Assets: ${report.assetBytes}/${report.maxAssetBytes} B • Pkg: ${report.estimatedPackageBytes}/${report.packageQuotaBytes} B",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = CairnMonoFamily,
                color = style.text2
            )
            Text(
                text = "Nodes: ${report.nodeCount}/${report.maxNodeCount} • Max Depth: ${report.graphDepth}/${report.maxGraphDepth}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = CairnMonoFamily,
                color = style.text2
            )
            Text(
                text = "Accessibility: ${report.accessibilitySummary}",
                style = MaterialTheme.typography.labelSmall,
                color = if (report.accessibilityPassed) style.ok else style.danger
            )
        }

        if (report.blockingErrors.isNotEmpty()) {
            HorizontalDivider(color = style.line)
            Text("Tap any blocking error to inspect its block:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = style.text)
            report.blockingErrors.forEach { err ->
                CairnSecondaryButton(
                    onClick = { onClickIssue(err) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "[${err.code}] ${err.message}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.danger
                    )
                }
            }
            CairnSecondaryButton(
                onClick = onCopyErrors,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Validation Errors")
            }
        }

        if (report.warnings.isNotEmpty()) {
            report.warnings.forEach { warn ->
                Text(
                    text = "[WARN ${warn.code}] ${warn.message}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.warn,
                    modifier = Modifier.clickable { onClickIssue(warn) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PropertyFormInspectorCard(
    node: PluginNodeDef,
    specs: List<BuilderPropertySpec>,
    onApplyValues: (Map<String, String>) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val formValues = remember(node.nodeId, node) {
        mutableStateMapOf<String, String>().apply {
            specs.forEach { put(it.key, it.currentValue) }
        }
    }

    SanctuarySectionCard(title = "SCHEMA PROPERTY FORM: ${node.nodeId}") {
        specs.forEach { spec ->
            val currentVal = formValues[spec.key] ?: spec.currentValue
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${spec.label} ${if (spec.required) "(Required)" else "(Optional)"}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = "Allowed: ${spec.allowedValuesOrRange} • A11y: ${spec.accessibilityMeaning} • Impact: ${spec.capabilityImpact}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )

                when (spec.kind) {
                    BuilderPropertyFieldKind.ENUM_CHIPS, BuilderPropertyFieldKind.VARIABLE_PICKER -> {
                        if (spec.allowedValues.isEmpty()) {
                            Text("Declare a variable first in the section below.", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                spec.allowedValues.forEach { option ->
                                    CairnSelectChip(
                                        label = option,
                                        selected = currentVal == option,
                                        onClick = { formValues[spec.key] = option },
                                        isEmberHighlight = true
                                    )
                                }
                            }
                        }
                    }
                    BuilderPropertyFieldKind.BOOLEAN -> {
                        val isTrue = currentVal == "true"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.smallCorner))
                                .clickable(role = Role.Switch) { formValues[spec.key] = if (isTrue) "false" else "true" },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (isTrue) "Enabled (true)" else "Disabled (false)", style = MaterialTheme.typography.bodySmall, color = style.text)
                            CairnSwitch(
                                checked = isTrue,
                                onCheckedChange = { formValues[spec.key] = if (it) "true" else "false" },
                                contentDescriptionLabel = spec.label
                            )
                        }
                    }
                    BuilderPropertyFieldKind.INT_STEPPER -> {
                        val num = currentVal.toIntOrNull() ?: 48
                        val range = spec.intRange ?: 32..96
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CairnSecondaryButton(
                                onClick = { formValues[spec.key] = (num - 4).coerceIn(range).toString() }
                            ) { Text("-4") }
                            Text("${num}dp", fontWeight = FontWeight.Bold, fontFamily = CairnMonoFamily, style = MaterialTheme.typography.bodyMedium, color = style.text)
                            CairnSecondaryButton(
                                onClick = { formValues[spec.key] = (num + 4).coerceIn(range).toString() }
                            ) { Text("+4") }
                        }
                    }
                    BuilderPropertyFieldKind.TEXT, BuilderPropertyFieldKind.MULTILINE -> {
                        OutlinedTextField(
                            value = currentVal,
                            onValueChange = { formValues[spec.key] = it },
                            singleLine = spec.kind == BuilderPropertyFieldKind.TEXT,
                            isError = spec.validationError != null,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                spec.validationError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.danger,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
            HorizontalDivider(color = style.line)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CairnPrimaryButton(
                onClick = { onApplyValues(formValues.toMap()) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Apply Properties")
            }
            CairnSecondaryButton(
                onClick = { specs.forEach { formValues[it.key] = it.defaultValue } }
            ) { Text("Defaults") }
            CairnSecondaryButton(
                onClick = { specs.forEach { formValues[it.key] = it.currentValue } }
            ) { Text("Reset") }
        }
    }
}

@Composable
private fun LoadBloomDraftIntoBuilderDialog(
    onChooseFile: (android.net.Uri, (DraftLoadIntoBuilderResult) -> Unit) -> Unit,
    onLoadJson: (String) -> DraftLoadIntoBuilderResult,
    onCopyErrors: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var rawJson by rememberSaveable { mutableStateOf("") }
    var lastResult by remember { mutableStateOf<DraftLoadIntoBuilderResult?>(null) }

    val openLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onChooseFile(uri) { res ->
                lastResult = res
                if (res.accepted) onDismiss()
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(14.dp).imePadding(),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Load .bloomdraft.json into Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = style.text, modifier = Modifier.weight(1f).padding(end = 8.dp))
                    CairnSecondaryButton(onClick = onDismiss) { Text("Close") }
                }
                Text(
                    text = "Validates strict JSON/S2/v1 schema BEFORE opening. Invalid external drafts are rejected without overwriting your current studio draft.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = { openLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Pick File") }
                    CairnPrimaryButton(
                        onClick = {
                            val res = onLoadJson(rawJson)
                            lastResult = res
                            if (res.accepted) onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Load Text") }
                }
                OutlinedTextField(
                    value = rawJson,
                    onValueChange = { rawJson = it },
                    label = { Text("Paste .bloomdraft.json") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 200.dp)
                )
                lastResult?.takeIf { !it.accepted }?.let { failed ->
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.dangerSoft,
                        border = BorderStroke(1.dp, style.danger.copy(alpha = 0.65f)),
                        tonalElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Draft Rejected (active studio draft unchanged):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = style.danger)
                            Text(failed.rejectionReason ?: "Invalid draft", style = MaterialTheme.typography.labelSmall, color = style.danger)
                            CairnSecondaryButton(
                                onClick = { onCopyErrors(failed.issues.joinToString("\n") { "[${it.code}] ${it.message}" }.ifBlank { failed.rejectionReason.orEmpty() }) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Copy errors") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportBloomDraftDialog(
    fileName: String,
    rawJson: String,
    onSaveToUri: (android.net.Uri) -> Unit,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onSaveToUri(uri)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(14.dp).imePadding(),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Export Draft ($fileName)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = style.text, modifier = Modifier.weight(1f).padding(end = 8.dp))
                    CairnSecondaryButton(onClick = onDismiss) { Text("Close") }
                }
                Text("Status: ${PluginVisualBuilderEngine.LOCAL_DRAFT_TRUST_BANNER}. Shareable with another AI for edits.", style = MaterialTheme.typography.labelSmall, color = style.text2)
                CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                    Text(
                        text = rawJson.take(2_500) + if (rawJson.length > 2_500) "\n... (${rawJson.length - 2_500} more chars)" else "",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.text
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnPrimaryButton(onClick = { saveLauncher.launch(fileName) }, modifier = Modifier.weight(1f)) { Text("Save .bloomdraft.json") }
                    CairnSecondaryButton(onClick = onCopy) { Text("Copy") }
                }
            }
        }
    }
}

@Composable
private fun PreExportGatesDialog(
    report: PreExportGateReport,
    onClickIssue: (PluginValidationIssue) -> Unit,
    onProceedExportZip: () -> Unit,
    onProceedStage: () -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, if (report.allPassed) style.ok.copy(alpha = 0.6f) else style.danger.copy(alpha = 0.7f)),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 680.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (report.allPassed) "All 10 Export Gates Passed" else "Export Blocked (Fix Failing Gates)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (report.allPassed) style.ok else style.danger,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    CairnSecondaryButton(onClick = onDismiss) { Text("Close") }
                }

                report.gates.forEach { gate ->
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = if (gate.passed) style.okSoft else style.dangerSoft,
                        border = BorderStroke(1.dp, if (gate.passed) style.ok.copy(alpha = 0.45f) else style.danger.copy(alpha = 0.55f)),
                        tonalElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    if (gate.passed) CairnIcons.CheckCircle2 else CairnIcons.AlertTriangle,
                                    contentDescription = if (gate.passed) "Passed" else "Failed",
                                    tint = if (gate.passed) style.ok else style.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("${gate.gateNumber}. ${gate.name}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = style.text)
                            }
                            Text(gate.detail, style = MaterialTheme.typography.labelSmall, color = style.text2)
                            gate.blockingIssues.firstOrNull()?.let { firstErr ->
                                Text(
                                    text = "Inspect [${firstErr.code}] ->",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.danger,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable { onClickIssue(firstErr) }
                                )
                            }
                        }
                    }
                }

                if (report.allPassed) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = onProceedExportZip, modifier = Modifier.weight(1f)) {
                            Text("Save .bloomplugin")
                        }
                        CairnPrimaryButton(onClick = onProceedStage, modifier = Modifier.weight(1f)) {
                            Text("Stage for Install")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExportContextDialog(
    preview: ExportContextPreview,
    installedPlugins: List<InstalledPluginRecord>,
    onRegenerate: (prompt: String, includeInstalledMetadata: Boolean, attachedPluginId: String?) -> Unit,
    onSaveToUri: (android.net.Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val clipboard = LocalClipboardManager.current
    var promptText by rememberSaveable { mutableStateOf("") }
    var includeInstalledMeta by rememberSaveable { mutableStateOf(false) }
    var attachedPluginId by rememberSaveable { mutableStateOf<String?>(null) }

    val saveMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            onSaveToUri(uri)
        }
        // If uri == null (user cancelled), do nothing and never report success (S9.2).
    }

    val kbText = String.format(java.util.Locale.US, "%.1f KB", preview.byteSize / 1024.0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .imePadding(),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Export Context (Offline AI Spec)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = style.text,
                        modifier = Modifier.weight(1f).padding(end = 8.dp).semantics { heading() }
                    )
                    CairnSecondaryButton(onClick = onDismiss) { Text("Close") }
                }

                Text(
                    text = "File: ${preview.fileName} • Size: $kbText (${preview.byteSize} bytes • ${preview.lineCount} lines)",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = CairnMonoFamily,
                    color = style.emberText,
                    fontWeight = FontWeight.SemiBold
                )

                CairnSunkenBox(
                    borderColor = if (preview.redactionPassed) style.ok.copy(alpha = 0.45f) else style.danger.copy(alpha = 0.6f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Text(
                        "Privacy & Redaction Guard: ${if (preview.redactionPassed) "VERIFIED CLEAN" else "BLOCKED"}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (preview.redactionPassed) style.ok else style.danger
                    )
                    Text(preview.privacyNotice, style = MaterialTheme.typography.labelSmall, color = style.text2)
                }

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text("What do you want to make? (optional)") },
                    placeholder = { Text("e.g., A quiet breathing reflection timer or habit check-in...") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.smallCorner))
                        .clickable(role = Role.Switch) {
                            includeInstalledMeta = !includeInstalledMeta
                            onRegenerate(promptText, includeInstalledMeta, attachedPluginId)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Include installed plugin IDs & versions (metadata only)",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text,
                        modifier = Modifier.weight(1f)
                    )
                    CairnSwitch(
                        checked = includeInstalledMeta,
                        onCheckedChange = {
                            includeInstalledMeta = it
                            onRegenerate(promptText, it, attachedPluginId)
                        },
                        contentDescriptionLabel = "Include installed plugin IDs and versions"
                    )
                }

                if (installedPlugins.isNotEmpty()) {
                    Text(
                        text = "Optionally attach one plugin's package files (never its stored records):",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSelectChip(
                            label = "None",
                            selected = attachedPluginId == null,
                            onClick = {
                                attachedPluginId = null
                                onRegenerate(promptText, includeInstalledMeta, null)
                            },
                            isEmberHighlight = true
                        )
                        installedPlugins.forEach { rec ->
                            CairnSelectChip(
                                label = "${rec.displayName} v${rec.activeVersion}",
                                selected = attachedPluginId == rec.pluginId,
                                onClick = {
                                    attachedPluginId = rec.pluginId
                                    onRegenerate(promptText, includeInstalledMeta, rec.pluginId)
                                },
                                isEmberHighlight = true
                            )
                        }
                    }
                }

                CairnSecondaryButton(
                    onClick = { onRegenerate(promptText, includeInstalledMeta, attachedPluginId) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Update Preview with Request & Options")
                }

                Text("Included:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = style.text)
                preview.includedSummary.forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.labelSmall, color = style.text2)
                }
                Text("Strictly Excluded:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = style.emberText)
                preview.excludedSummary.forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.labelSmall, color = style.text2)
                }

                Text("Markdown Preview:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = style.text)
                CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 200.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = preview.markdownContent.take(6_000) + if (preview.markdownContent.length > 6_000) "\n\n... (${preview.markdownContent.length - 6_000} more characters in saved file) ..." else "",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnPrimaryButton(
                        onClick = { saveMarkdownLauncher.launch(preview.fileName) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(CairnIcons.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save .md File")
                    }
                    CairnSecondaryButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(preview.markdownContent))
                            onRegenerate(promptText, includeInstalledMeta, attachedPluginId)
                        }
                    ) {
                        Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy All")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImportAiDraftDialog(
    preview: AiDraftValidationPreview?,
    onChooseFile: (android.net.Uri, (String) -> Unit) -> Unit,
    onValidateText: (String) -> Unit,
    onCopyErrors: (String) -> Unit,
    onStageDraft: () -> Unit,
    onOpenInBuilder: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var draftText by rememberSaveable { mutableStateOf("") }
    val openDraftLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onChooseFile(uri) { loaded -> draftText = loaded }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .imePadding(),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Import AI Draft (.bloomdraft.json)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = style.text,
                        modifier = Modifier.weight(1f).padding(end = 8.dp).semantics { heading() }
                    )
                    CairnSecondaryButton(onClick = onDismiss) { Text("Close") }
                }

                Text(
                    text = "Text files only (.json, .md, .txt, static .svg). Cairn validates against S2/v1 rules first, computes real SHA-256 checksums, and marks the package local and unsigned.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = { openDraftLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                    ) {
                        Icon(CairnIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Choose .bloomdraft.json")
                    }
                    CairnPrimaryButton(
                        onClick = { onValidateText(draftText) }
                    ) {
                        Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Validate Draft")
                    }
                }

                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    label = { Text("Paste .bloomdraft.json text") },
                    placeholder = { Text("""{"draftFormat":1,"contextVersion":"3.5.0/api-1","files":[...]}""") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 200.dp)
                )

                preview?.let { res ->
                    res.contextVersionWarning?.let { warnMsg ->
                        CairnSunkenBox(
                            borderColor = style.warn.copy(alpha = 0.5f),
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    CairnIcons.AlertTriangle,
                                    contentDescription = null,
                                    tint = style.warn,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(warnMsg, style = MaterialTheme.typography.labelSmall, color = style.text)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = if (res.valid) style.surfaceRaised else style.dangerSoft,
                        border = BorderStroke(
                            1.dp,
                            if (res.valid) style.ok.copy(alpha = 0.5f) else style.danger.copy(alpha = 0.65f)
                        ),
                        tonalElevation = 0.dp,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!res.valid) {
                                Text(
                                    text = "Draft Validation Rejected",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = style.danger
                                )
                                res.issues.filter { it.severity == "error" }.forEach { err ->
                                    Text(
                                        text = "• [${err.code}] ${err.message}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.danger
                                    )
                                }
                                CairnSecondaryButton(
                                    onClick = { onCopyErrors(res.copyableErrorText) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy errors")
                                }
                            } else {
                                Text(
                                    text = "${res.displayName} (v${res.version}) • ${res.layoutType}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = style.text
                                )
                                Text(
                                    text = "Plugin ID: ${res.pluginId} • Trust: LOCAL & UNSIGNED (${res.signatureLabel})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                Text(
                                    text = "Data Summary: ${res.dataEffectSummary} • Storage Namespace: ${res.storageNamespace} (${res.storageQuotaBytes} B max)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                                Text(
                                    text = "Capabilities Requested: ${res.requestedCapabilities.joinToString().ifBlank { "none" }} • Slots: ${res.targetSlots.joinToString()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                                Text(
                                    text = "Checksums Generated After Validation: ${res.generatedSha256Sums.size} file(s) hashed • Manifest SHA-256: ${res.manifestSha256.take(16)}...",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.ok
                                )
                                res.issues.filter { it.severity == "warning" && it.code != "OLDER_CONTEXT_VERSION" }.forEach { warn ->
                                    Text("• [${warn.code}] ${warn.message}", style = MaterialTheme.typography.labelSmall, color = style.warn)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    CairnSecondaryButton(
                                        onClick = onOpenInBuilder,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Open in Builder")
                                    }
                                    CairnPrimaryButton(
                                        onClick = onStageDraft,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Stage Validated Draft")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
