package com.selfcarehero.nativeapp.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.selfcarehero.nativeapp.plugins.DeterministicRuleDistiller
import com.selfcarehero.nativeapp.plugins.InstalledPluginRecord
import com.selfcarehero.nativeapp.plugins.OrphanedPluginDataSummary
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginHostCommandTrigger
import com.selfcarehero.nativeapp.plugins.PluginLifecycleState
import com.selfcarehero.nativeapp.plugins.PluginNodeType
import com.selfcarehero.nativeapp.plugins.PluginRecordItem
import com.selfcarehero.nativeapp.plugins.PluginRenderResult
import com.selfcarehero.nativeapp.plugins.PluginRenderedNode
import com.selfcarehero.nativeapp.plugins.PluginScreenPhase
import com.selfcarehero.nativeapp.plugins.PluginTier2SearchEngine
import com.selfcarehero.nativeapp.plugins.PluginValueType
import com.selfcarehero.nativeapp.plugins.SearchQueryOptions
import com.selfcarehero.nativeapp.ui.*
import com.selfcarehero.nativeapp.ui.components.AppearanceAndMediaStudioSection
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.screens.studio.PluginHubV3Screen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import androidx.compose.foundation.selection.toggleable

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PluginsManagerScreen(
    viewModel: SanctuaryViewModel,
    onOpenRunner: (String) -> Unit,
    onOpenVisualEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    PluginHubV3Screen(
        viewModel = viewModel,
        onOpenRunner = onOpenRunner,
        onOpenStudio = onOpenVisualEditor,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegacyPluginsManagerScreenRemovedPlaceholder(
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
                        fillMaxWidth = false,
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
                        text = "Protected boundaries enforced: zero code execution, zero WebView, zero internet access for plugins, zero alarm or Room table mutations.",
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
                        onClick = {
                            runCatching { openZipLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }
                                .onFailure { viewModel.showToast("No file picker available on this device.") }
                        }
                    ) {
                        Icon(CairnIcons.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import .bloomplugin")
                    }
                    CairnSecondaryButton(
                        onClick = {
                            runCatching { openFolderLauncher.launch(null) }
                                .onFailure { viewModel.showToast("No folder picker available on this device.") }
                        }
                    ) {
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
                                            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { selectedCaps[capId] = it })
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = null,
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
                                        runCatching {
                                            openZipLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                                            viewModel.showToast("Select replacement package to validate re-link compatibility")
                                        }.onFailure {
                                            viewModel.showToast("No file picker available on this device.")
                                        }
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
    val activeV2Package by viewModel.activePluginV2Package.collectAsState()
    if (activeV2Package != null) {
        PluginWorkspaceV2RunnerScreen(
            viewModel = viewModel,
            onOpenHub = onOpenManager,
            onOpenVisualStudio = { onNavigateRoute(SanctuaryRoute.PLUGIN_EDITOR) }
        )
        return
    }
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
        } else {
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
            } else {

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

