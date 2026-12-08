package com.selfcarehero.nativeapp.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.font.FontFamily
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
import com.selfcarehero.nativeapp.plugins.DraftLoadIntoBuilderResult
import com.selfcarehero.nativeapp.plugins.EditorCanvasMode
import com.selfcarehero.nativeapp.plugins.ExportContextPreview
import com.selfcarehero.nativeapp.plugins.InstalledPluginRecord
import com.selfcarehero.nativeapp.plugins.OrphanedPluginDataSummary
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginLifecycleState
import com.selfcarehero.nativeapp.plugins.PluginNodeDef
import com.selfcarehero.nativeapp.plugins.PluginNodeType
import com.selfcarehero.nativeapp.plugins.PluginRecordItem
import com.selfcarehero.nativeapp.plugins.PluginRenderResult
import com.selfcarehero.nativeapp.plugins.PluginRenderedNode
import com.selfcarehero.nativeapp.plugins.PluginScreenPhase
import com.selfcarehero.nativeapp.plugins.PluginSimulationPreset
import com.selfcarehero.nativeapp.plugins.PluginTier2SearchEngine
import com.selfcarehero.nativeapp.plugins.PluginValidationIssue
import com.selfcarehero.nativeapp.plugins.PluginValueType
import com.selfcarehero.nativeapp.plugins.PluginVariableDef
import com.selfcarehero.nativeapp.plugins.PluginVisualBuilderEngine
import com.selfcarehero.nativeapp.plugins.PluginVisualEditorEngine
import com.selfcarehero.nativeapp.plugins.PreExportGateReport
import com.selfcarehero.nativeapp.plugins.SearchQueryOptions
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PluginsManagerScreen(
    viewModel: SanctuaryViewModel,
    onOpenRunner: (String) -> Unit,
    onOpenVisualEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val registry by viewModel.pluginRegistry.collectAsState()
    val orphanedData by viewModel.orphanedPluginData.collectAsState()
    val pendingReport by viewModel.pendingStagedPluginReport.collectAsState()
    val pendingRelink by viewModel.pendingRelinkPreview.collectAsState()
    val pendingDataImport by viewModel.pendingDataImportPreview.collectAsState()
    val exportPreview by viewModel.pluginDataExportPreview.collectAsState()
    val exportContextPreview by viewModel.exportContextPreview.collectAsState()
    val pendingAiDraftPreview by viewModel.pendingAiDraftPreview.collectAsState()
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
            .imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Offline Plugin & Add-On Studio",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = "API v${hostProfile.pluginApiVersion} • Host v${hostProfile.hostVersionName} (${hostProfile.hostVersionCode}) • Declarative schema only",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Extension,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Text(
                        text = "Protected boundaries enforced: zero code execution, zero WebView, zero internet permissions, zero alarm or Room table mutations.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenVisualEditor,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Visual Drag & Drop Builder")
                        }
                        OutlinedButton(
                            onClick = { viewModel.loadBundledSamplePlugin() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Load Sample .bloomplugin")
                        }
                        OutlinedButton(
                            onClick = { openZipLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import .bloomplugin")
                        }
                        OutlinedButton(
                            onClick = { openFolderLauncher.launch(null) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Folder")
                        }
                        OutlinedButton(
                            onClick = { viewModel.prepareExportContextPreview() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export Context")
                        }
                        OutlinedButton(
                            onClick = { showImportAiDraftDialog = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import AI Draft")
                        }
                    }

                    HorizontalDivider()
                    Text(
                        text = "Bundled Offline Reference Hubs (Tier 1 & Tier 2 — zero AI, zero network):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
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
                            OutlinedButton(
                                onClick = { viewModel.loadBundledSamplePlugin(assetName) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(label, fontSize = 12.sp)
                            }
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
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (report.valid) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(
                        1.dp,
                        if (report.valid) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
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
                            modifier = Modifier.semantics { heading() }
                        )

                        if (report.isDevelopmentWarningRequired) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Local unsigned development package — verify requested permissions carefully before activating.",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (!report.valid) {
                            report.issues.filter { it.severity == "error" }.forEach { issue ->
                                Text(
                                    text = "• [${issue.code}] ${issue.message}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.dismissStagedPlugin() },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Dismiss Rejected Package") }
                        } else if (manifest != null) {
                            Text(
                                text = "Data effect: ${report.dataEffectSummary}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Permissions (deny-by-default — approve what you trust):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (manifest.requestedCapabilities.isEmpty()) {
                                Text(
                                    text = "None requested (display-only declarative layout).",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            } else {
                                manifest.requestedCapabilities.forEach { capId ->
                                    val cap = PluginCapability.fromId(capId)
                                    val checked = selectedCaps[capId] == true
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable(role = Role.Checkbox) { selectedCaps[capId] = !checked },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { selectedCaps[capId] = it }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(cap?.title ?: capId, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                            Text(cap?.description ?: "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val granted = selectedCaps.filterValues { it }.keys.toList()
                                        viewModel.approveAndActivateStagedPlugin(granted, enableImmediately = true)
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Approve & Enable") }
                                OutlinedButton(
                                    onClick = {
                                        val granted = selectedCaps.filterValues { it }.keys.toList()
                                        viewModel.approveAndActivateStagedPlugin(granted, enableImmediately = false)
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Install Off") }
                            }
                            OutlinedButton(
                                onClick = { viewModel.dismissStagedPlugin() },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Cancel Stage") }

                            pendingRelink?.takeIf { it.first.pluginId == manifest.pluginId }?.let { (orphan, relink) ->
                                HorizontalDivider()
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (relink.allowed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (relink.allowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (relink.allowed) "Preserved Orphaned Data Ready to Re-link" else "Re-link Blocked by Validation Policy",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Records: ${relink.recordCount} • Old Schema: v${relink.oldSchemaVersion} -> New: v${relink.newSchemaVersion} • Old SHA: ${relink.oldPackageFingerprint.take(12).ifBlank { "none" }} -> New: ${relink.newPackageFingerprint.take(12)}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        relink.warnings.forEach { w ->
                                            Text(
                                                text = "Notice: $w",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        if (!relink.allowed) {
                                            Text(
                                                text = relink.blockReason ?: "Replacement package cannot re-link preserved data.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        } else {
                                            Button(
                                                onClick = {
                                                    val granted = selectedCaps.filterValues { it }.keys.toList()
                                                    viewModel.confirmAndExecuteRelink(orphan, granted, enableImmediately = true)
                                                },
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                            ) { Text("Confirm Re-link & Enable (${orphan.recordCount} records)") }
                                        }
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    orphanedData.forEach { orphan ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${orphan.displayName} (${orphan.pluginId})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Records: ${orphan.recordCount} • Schema v${orphan.dataSchemaVersion} • Size: ${orphan.byteSize} B • Fingerprint: ${orphan.packageFingerprint.take(12).ifBlank { "unknown" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.exportOrphanedPluginDataToPreview(orphan.pluginId, orphan.installationId)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Export JSON") }
                                    OutlinedButton(
                                        onClick = {
                                            openZipLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                                            viewModel.showToast("Select replacement package to validate re-link compatibility")
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Re-link Plugin") }
                                    OutlinedButton(
                                        onClick = { orphanDeleteConfirmTarget = orphan },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete Plugin Data")
                                    }
                                }
                            }
                        }
                    }

                    orphanDeleteConfirmTarget?.let { target ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Permanently delete ${target.recordCount} preserved record(s) for ${target.pluginId}?",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            viewModel.deleteOrphanedPluginDataConfirmed(target.pluginId, target.installationId)
                                            orphanDeleteConfirmTarget = null
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Confirm Delete") }
                                    OutlinedButton(
                                        onClick = { orphanDeleteConfirmTarget = null },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Cancel") }
                                }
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    registry.forEach { rec ->
                        val isEnabled = rec.lifecycleState == PluginLifecycleState.ENABLED.id
                        val isQuarantined = rec.lifecycleState == PluginLifecycleState.QUARANTINED.id
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isQuarantined) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "${rec.displayName} (v${rec.activeVersion})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${rec.pluginId} • Tier ${rec.tier} • State: ${rec.lifecycleState} • ${rec.provenance}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (rec.lifecycleState in setOf(
                                            PluginLifecycleState.ENABLED.id,
                                            PluginLifecycleState.DISABLED.id,
                                            PluginLifecycleState.INSTALLED.id
                                        )
                                    ) {
                                        Switch(
                                            checked = isEnabled,
                                            onCheckedChange = { viewModel.togglePluginEnabled(rec.pluginId, it) },
                                            modifier = Modifier.semantics {
                                                contentDescription = "Toggle ${rec.displayName}"
                                                stateDescription = if (isEnabled) "Enabled" else "Disabled"
                                            }
                                        )
                                    }
                                }
                                Text(rec.description, style = MaterialTheme.typography.bodySmall)
                                if (!rec.lastError.isNullOrBlank()) {
                                    Text(
                                        text = "Last status: ${rec.lastError}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isEnabled || rec.lifecycleState == PluginLifecycleState.INSTALLED.id) {
                                        Button(
                                            onClick = { onOpenRunner(rec.pluginId) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Open")
                                        }
                                    }
                                    if (!rec.previousVersion.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = { viewModel.rollbackPluginVersion(rec.pluginId) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Rollback v${rec.previousVersion}")
                                        }
                                    }
                                    if (isQuarantined) {
                                        OutlinedButton(
                                            onClick = { viewModel.recoverQuarantinedPlugin(rec.pluginId) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Re-validate")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.exportPluginDataOnlyToPreview(rec.pluginId) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Export Data") }
                                    OutlinedButton(
                                        onClick = { uninstallConfirmTarget = rec },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Uninstall")
                                    }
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
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Uninstall ${target.displayName}?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Choose whether to preserve isolated plugin data for future reinstall or wipe its namespace completely.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.uninstallPluginPackage(target.pluginId, wipeData = false)
                                    uninstallConfirmTarget = null
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Keep Data") }
                            Button(
                                onClick = {
                                    viewModel.uninstallPluginPackage(target.pluginId, wipeData = true)
                                    uninstallConfirmTarget = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Wipe Data") }
                        }
                        OutlinedButton(
                            onClick = { uninstallConfirmTarget = null },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Cancel") }
                    }
                }
            }
        }

        // Plugin-only data export/import panel
        item {
            SanctuarySectionCard(title = "PLUGIN-ONLY DATA BACKUP (ISOLATED)") {
                if (!exportPreview.isNullOrBlank()) {
                    Text(
                        text = exportPreview.orEmpty().take(360) + if ((exportPreview?.length ?: 0) > 360) "..." else "",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(exportPreview.orEmpty()))
                                viewModel.showToast("Plugin backup JSON copied")
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy Export")
                        }
                        OutlinedButton(
                            onClick = { viewModel.clearPluginDataExportPreview() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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
                Button(
                    onClick = {
                        if (backupImportText.isBlank()) {
                            backupImportError = "Paste exported plugin data JSON first"
                        } else {
                            viewModel.stagePluginDataImportForPreview(backupImportText)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Stage & Preview Data Restore") }

                pendingDataImport?.let { staged ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (staged.valid) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(
                            1.dp,
                            if (staged.valid) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (staged.valid) {
                                    "Staged Backup Ready: ${staged.pluginId} (${staged.incomingRecordCount} records, ${staged.incomingBytes} B, Schema v${staged.schemaVersion})"
                                } else {
                                    "Staged Backup Rejected"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            staged.issues.filter { it.severity == "error" }.forEach { issue ->
                                Text(
                                    text = "• [${issue.code}] ${issue.message}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (staged.valid) {
                                    Button(
                                        onClick = {
                                            viewModel.confirmStagedDataImport()
                                            backupImportText = ""
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Confirm Restore") }
                                }
                                OutlinedButton(
                                    onClick = { viewModel.dismissStagedDataImport() },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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
    val slotUiState by viewModel.activePluginSlotUiState.collectAsState()
    val bundle = slotUiState.bundle
    val renderResult = slotUiState.renderResult
    val instanceState = slotUiState.instanceState

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        color = if (slotUiState.phase == PluginScreenPhase.STORAGE_QUOTA_REACHED) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }
                    )
                    Text(
                        text = bundle.manifest.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (slotUiState.phase == PluginScreenPhase.STORAGE_QUOTA_REACHED) {
                        Text(
                            text = slotUiState.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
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
    initialValues: Map<String, String>,
    onExecuteAction: (nodeId: String, inputs: Map<String, String>, cancelled: Boolean) -> Unit,
    onDeleteRecord: (nodeId: String, recordId: String, confirmed: Boolean, cancelled: Boolean) -> Unit = { _, _, _, _ -> },
    onNavigatePluginRoute: (targetRouteId: String, args: Map<String, String>) -> Unit = { _, _ -> },
    onNavigateBack: () -> Unit = {},
    onCreateWikiNote: (targetTitle: String) -> Unit = {},
    onToggleRecordFlag: (collection: String, recordId: String, favorite: Boolean?, archived: Boolean?, draft: Boolean?) -> Unit = { _, _, _, _, _ -> },
    onRunDistill: (nodeId: String, sourceText: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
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
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            ) {
                Text(
                    text = renderResult.errorMessage ?: "Plugin render halted cleanly",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(12.dp)
                )
            }
            return@Column
        }

        if (renderResult.availableRoutes.size > 1) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hub Screens (${renderResult.activeRouteId})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                        if (renderResult.routeStack.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onNavigateBack,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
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
                            FilterChip(
                                selected = isActive,
                                onClick = { onNavigatePluginRoute(route.routeId, emptyMap()) },
                                label = { Text(route.title, fontSize = 12.sp) },
                                modifier = Modifier.heightIn(min = 48.dp).semantics {
                                    selected = isActive
                                    contentDescription = "Open ${route.title} screen"
                                }
                            )
                        }
                    }
                }
            }
        }

        if (renderResult.visibleNodes.isEmpty()) {
            Text(
                text = "No visible plugin blocks for current screen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }

        pendingDeleteRecord?.let { (delNodeId, recId, summary) ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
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
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onDeleteRecord(delNodeId, recId, true, false)
                                pendingDeleteRecord = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Confirm Delete") }
                        OutlinedButton(
                            onClick = {
                                onDeleteRecord(delNodeId, recId, false, true)
                                pendingDeleteRecord = null
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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
            val cardColor = when (node.themeToken) {
                "primary" -> MaterialTheme.colorScheme.primaryContainer
                "secondary" -> MaterialTheme.colorScheme.secondaryContainer
                "error" -> MaterialTheme.colorScheme.errorContainer
                "surface" -> MaterialTheme.colorScheme.surface
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardColor,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                        modifier = Modifier.semantics { heading() }
                    )
                    if (rendered.resolvedBody.isNotBlank()) {
                        Text(
                            text = rendered.resolvedBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (node.type == PluginNodeType.CONTAINER.id) {
                        val children = renderResult.visibleNodes.filter { it.node.parentId == node.nodeId }
                        if (children.isEmpty()) {
                            Text(
                                text = "Empty section container.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    fontWeight = FontWeight.SemiBold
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
                                                .clip(RoundedCornerShape(12.dp))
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
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isPicked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                if (isPicked) 2.dp else 1.dp,
                                                if (isPicked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                                            )
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium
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
                                        .clickable(role = Role.Switch) {
                                            val next = if (currentVal == "true") "false" else "true"
                                            formDraft[field.targetVariable] = next
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(field.label, style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = currentVal == "true",
                                        onCheckedChange = { formDraft[field.targetVariable] = if (it) "true" else "false" }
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
                                                color = if (overLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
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
                        Button(
                            onClick = {
                                if (destRoute.isNotBlank()) {
                                    onNavigatePluginRoute(destRoute, node.targetRouteArgs)
                                    onExecuteAction(node.nodeId, mapOf("targetRouteId" to destRoute), false)
                                }
                            },
                            enabled = destRoute.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(node.actionLabel.ifBlank { "Open $destRoute" })
                        }
                    }

                    if (node.type == PluginNodeType.TIMER_COUNTDOWN.id) {
                        val initialSecs = node.timerMinutes.coerceIn(1, 30) * 60
                        var remainingSecs by rememberSaveable(pluginId, node.nodeId) { mutableIntStateOf(initialSecs) }
                        var isRunning by rememberSaveable(pluginId, node.nodeId) { mutableStateOf(false) }

                        LaunchedEffect(isRunning, remainingSecs) {
                            if (isRunning && remainingSecs > 0) {
                                delay(1000L)
                                remainingSecs -= 1
                            } else if (isRunning && remainingSecs <= 0) {
                                isRunning = false
                                onExecuteAction(node.nodeId, mapOf("completed" to "true"), false)
                            }
                        }

                        val mins = remainingSecs / 60
                        val secs = remainingSecs % 60
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Text(
                                        text = String.format(java.util.Locale.US, "%02d:%02d", mins, secs),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.semantics {
                                            liveRegion = LiveRegionMode.Polite
                                            contentDescription = "Countdown remaining $mins minutes $secs seconds"
                                        }
                                    )
                                }
                                Text(
                                    text = "In-memory UI countdown only (1-30 min max; zero alarms, foreground services, or notifications).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { isRunning = !isRunning },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isRunning) "Pause" else "Start")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            isRunning = false
                                            remainingSecs = initialSecs
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reset")
                                    }
                                }
                            }
                        }
                    }

                    if (node.type == PluginNodeType.SEARCH_BAR.id) {
                        var query by rememberSaveable(pluginId, node.nodeId) { mutableStateOf("") }
                        var paraFilter by rememberSaveable(pluginId, node.nodeId) { mutableStateOf("") }
                        var favOnly by rememberSaveable(pluginId, node.nodeId) { mutableStateOf(false) }
                        var draftOnly by rememberSaveable(pluginId, node.nodeId) { mutableStateOf(false) }
                        var includeArch by rememberSaveable(pluginId, node.nodeId) { mutableStateOf(false) }

                        val collectionKey = node.recordCollection?.takeIf { it.isNotBlank() }
                        val matches = remember(renderResult.recordCollections, collectionKey, query, paraFilter, favOnly, draftOnly, includeArch) {
                            PluginTier2SearchEngine.searchRecords(
                                recordsByCollection = renderResult.recordCollections,
                                options = SearchQueryOptions(
                                    queryText = query,
                                    collectionId = collectionKey,
                                    paraFilter = paraFilter.ifBlank { null },
                                    favoritesOnly = favOnly,
                                    draftsOnly = draftOnly,
                                    includeArchived = includeArch,
                                    limit = 20
                                )
                            )
                        }

                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            label = { Text("Search keywords or tags") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = favOnly,
                                onClick = { favOnly = !favOnly },
                                label = { Text("Favorites", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = draftOnly,
                                onClick = { draftOnly = !draftOnly },
                                label = { Text("Drafts", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = includeArch,
                                onClick = { includeArch = !includeArch },
                                label = { Text("Include Archived", fontSize = 11.sp) }
                            )
                            if (collectionKey == "notes" || collectionKey == null) {
                                listOf("Project", "Area", "Resource", "Archive").forEach { para ->
                                    FilterChip(
                                        selected = paraFilter == para,
                                        onClick = { paraFilter = if (paraFilter == para) "" else para },
                                        label = { Text(para, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${matches.size} matching entry(ies)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                        matches.take(12).forEach { hit ->
                            val item = hit.record
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${item.summary} [${hit.collectionId}]",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (hit.matchSnippet.isNotBlank() && hit.matchSnippet != item.summary) {
                                        Text(hit.matchSnippet, style = MaterialTheme.typography.labelSmall)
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
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val totalBacklinks = idxReport.backlinksByRecordId.values.sumOf { it.size }
                            Text(
                                text = "Indexed ${idxReport.totalNotes} note(s) • $totalBacklinks resolved backlink(s) • ${idxReport.danglingLinks.size} uncreated link(s)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            idxReport.backlinksByRecordId.forEach { (_, refs) ->
                                if (refs.isNotEmpty()) {
                                    val first = refs.first()
                                    Text(
                                        text = "• [[${first.targetTitle}]] <- linked from ${refs.joinToString { "[[${it.sourceTitle}]]" }}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            idxReport.danglingLinks.forEach { dangling ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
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
                                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                                            Column {
                                                Text("[[${dangling.targetTitle}]] (uncreated)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                                Text("Referenced in ${dangling.referencedByIds.size} note(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { onCreateWikiNote(dangling.targetTitle) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Create Note") }
                                    }
                                }
                            }
                        }
                    }

                    if (node.type == PluginNodeType.DISTILL_NOTE.id) {
                        var distillInput by rememberSaveable(pluginId, node.nodeId) { mutableStateOf("") }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                        ) {
                            Text(
                                text = DeterministicRuleDistiller.NON_AI_NOTICE,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            )
                        }
                        OutlinedTextField(
                            value = distillInput,
                            onValueChange = { distillInput = it },
                            label = { Text("Paste note or transcript text") },
                            placeholder = { Text("# Heading\n- Key bullet\nAction: Next step\nOpen question?\n[[WikiLink]]") },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 200.dp)
                        )
                        Button(
                            onClick = { onRunDistill(node.nodeId, distillInput) },
                            enabled = distillInput.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text(node.actionLabel.ifBlank { "Run 9-Step Rule Distillation" }) }
                        val latestOut = renderResult.resolvedVariables["distill_output"].orEmpty()
                        if (latestOut.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = latestOut,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            records.take(15).forEach { entry ->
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
                            Button(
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
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(node.actionLabel.ifBlank { "Apply" })
                            }
                            if (node.type == PluginNodeType.CONFIRMATION.id) {
                                OutlinedButton(
                                    onClick = { onExecuteAction(node.nodeId, formDraft.toMap(), true) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Cancel") }
                            }
                        }
                    }
                    if (fieldError != null && node.fields.isNotEmpty()) {
                        Text(
                            text = fieldError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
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
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                    Text(entry.summary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    Text(
                        text = entry.createdAt,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (hasDelete) {
                    IconButton(
                        onClick = onRequestDelete,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete ${entry.summary}",
                            tint = MaterialTheme.colorScheme.error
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
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = entry.isFavorite,
                    onClick = onToggleFavorite,
                    label = { Text(if (entry.isFavorite) "Starred" else "Star", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = entry.isDraft,
                    onClick = onToggleDraft,
                    label = { Text(if (entry.isDraft) "Draft" else "Mark Draft", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = entry.isArchived,
                    onClick = onToggleArchived,
                    label = { Text(if (entry.isArchived) "Archived" else "Archive", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(14.dp)) }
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
    val session by viewModel.pluginEditorSession.collectAsState()
    val compatReport by viewModel.editorCompatibilityReport.collectAsState()
    val gateReport by viewModel.editorGateReport.collectAsState()
    val exportedDraftJson by viewModel.editorExportedBloomDraftJson.collectAsState()
    val simReport by viewModel.pluginSimulationReport.collectAsState()
    val drafts by viewModel.pluginDrafts.collectAsState()
    val registry by viewModel.pluginRegistry.collectAsState()
    val exportContextPreview by viewModel.exportContextPreview.collectAsState()
    val clipboard = LocalClipboardManager.current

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
    val selectedNode = orderedNodes.firstOrNull { it.nodeId == session.selectedNodeId }

    var insertPlacement by rememberSaveable { mutableStateOf(BuilderDropPlacement.AFTER) }
    var pendingDeleteImpact by remember { mutableStateOf<DeleteImpactReport?>(null) }
    var showLoadDraftDialog by rememberSaveable { mutableStateOf(false) }
    var showAddChildSheetForId by remember { mutableStateOf<String?>(null) }
    var showAllCompatDetails by rememberSaveable { mutableStateOf(false) }

    var newVarKey by rememberSaveable { mutableStateOf("") }
    var newVarLabel by rememberSaveable { mutableStateOf("") }
    var newVarType by rememberSaveable { mutableStateOf(PluginValueType.TEXT.id) }
    var connectFromId by rememberSaveable { mutableStateOf(orderedNodes.firstOrNull()?.nodeId.orEmpty()) }
    var connectToId by rememberSaveable { mutableStateOf(orderedNodes.lastOrNull()?.nodeId.orEmpty()) }
    var connectType by rememberSaveable { mutableStateOf(PluginValueType.TEXT.id) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = PluginVisualBuilderEngine.LOCAL_DRAFT_TRUST_BANNER,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = draft.originType,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Visual Plugin Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "${compatReport.nodeCount} blocks • Tier ${draft.tier} • ${compatReport.blockingErrors.size} err • ${compatReport.warnings.size} warn",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (compatReport.blockingErrors.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                        )
                    }

                    session.lastContextVersionWarning?.let { staleWarn ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                Text(staleWarn, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    session.lastActionNotice?.let { notice ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(notice, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { viewModel.dismissEditorNotice() },
                                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss studio notice")
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            EditorCanvasMode.VISUAL_DRAG_DROP to "Visual Canvas (Drag & Drop)",
                            EditorCanvasMode.ACCESSIBLE_OUTLINE to "Accessible Outline / List"
                        ).forEach { (mode, label) ->
                            val isSelected = session.mode == mode
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(role = Role.Tab) { viewModel.setEditorCanvasMode(mode) }
                                    .semantics {
                                        role = Role.Tab
                                        selected = isSelected
                                        contentDescription = label
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.undoEditor() },
                            enabled = session.undoStack.isNotEmpty(),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Undo (${session.undoStack.size})")
                        }
                        OutlinedButton(
                            onClick = { viewModel.redoEditor() },
                            enabled = session.redoStack.isNotEmpty(),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Redo (${session.redoStack.size})")
                        }
                        OutlinedButton(
                            onClick = { viewModel.saveEditorDraft() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save Draft")
                        }
                        OutlinedButton(
                            onClick = { showLoadDraftDialog = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Load .bloomdraft")
                        }
                        OutlinedButton(
                            onClick = { viewModel.prepareExportBloomDraftJson() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export .bloomdraft")
                        }
                        OutlinedButton(
                            onClick = { viewModel.evaluateEditorPreExportGates() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("10-Gate Export Check")
                        }
                        OutlinedButton(
                            onClick = {
                                val rep = viewModel.evaluateEditorPreExportGates()
                                if (rep.allPassed) {
                                    exportZipLauncher.launch("${draft.pluginId.ifBlank { "custom-addon" }}.bloomplugin")
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export .bloomplugin")
                        }
                        OutlinedButton(
                            onClick = { viewModel.prepareExportContextPreview() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export Context")
                        }
                        Button(
                            onClick = {
                                val rep = viewModel.evaluateEditorPreExportGates()
                                if (rep.allPassed) {
                                    viewModel.stageCompiledEditorDraftForInstall()
                                    onOpenManager()
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Install & Review")
                        }
                    }
                }
            }
        }

        item {
            LiveCompatibilityCard(
                report = compatReport,
                expanded = showAllCompatDetails,
                onToggleExpand = { showAllCompatDetails = !showAllCompatDetails },
                onClickIssue = { issue -> viewModel.openValidationError(issue) },
                onCopyErrors = {
                    val txt = compatReport.blockingErrors.joinToString("\n") { "[${it.code}] ${it.message}" }
                    clipboard.setText(AnnotatedString(txt))
                    viewModel.showToast("Validation errors copied")
                }
            )
        }

        item {
            SanctuarySectionCard(title = "PACKAGE IDENTITY, TIER, TEMPLATES & SAVED DRAFTS") {
                Text(
                    text = "Plugin Tier:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        1 to "Tier 1 (Single Screen, 64 KB)",
                        2 to "Tier 2 (Multi-Screen Hub, 2 MB)"
                    ).forEach { (tierNum, label) ->
                        FilterChip(
                            selected = draft.tier == tierNum,
                            onClick = { viewModel.setEditorDraftTier(tierNum) },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }
                if (draft.document.routes.isNotEmpty()) {
                    Text(
                        text = "Declared Sub-Screens (${draft.document.routes.size}): ${draft.document.routes.joinToString { "${it.title} (${it.routeId})" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PluginVisualEditorEngine.starterTemplates.forEach { tpl ->
                        FilterChip(
                            selected = draft.draftId == tpl.draft.draftId,
                            onClick = { viewModel.loadEditorTemplate(tpl) },
                            label = { Text(tpl.title, fontSize = 11.sp) }
                        )
                    }
                }
                if (drafts.isNotEmpty()) {
                    Text("Reopen Offline Draft:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        drafts.forEach { saved ->
                            FilterChip(
                                selected = saved.draftId == draft.draftId && saved.pluginId == draft.pluginId,
                                onClick = { viewModel.openSavedEditorDraft(saved) },
                                label = { Text(saved.displayName.ifBlank { saved.pluginId }, fontSize = 11.sp) }
                            )
                        }
                    }
                }
                val nameError = if (draft.displayName.isBlank()) "Plugin name is required" else null
                OutlinedTextField(
                    value = draft.displayName,
                    onValueChange = { viewModel.updateEditorDraftMetadata(displayName = it) },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg) } },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.pluginId,
                    onValueChange = { viewModel.updateEditorDraftMetadata(pluginId = it) },
                    label = { Text("Plugin ID (lowercase letters, digits, dots, hyphens)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.description,
                    onValueChange = { viewModel.updateEditorDraftMetadata(description = it) },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            SanctuarySectionCard(title = "BLOCK PALETTE (PRE-COMMIT VALIDATED PLACEMENT)") {
                OutlinedTextField(
                    value = session.paletteQuery,
                    onValueChange = { viewModel.setEditorPaletteFilter(it, session.paletteCategory) },
                    label = { Text("Search blocks...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PluginVisualEditorEngine.paletteCategories.forEach { cat ->
                        FilterChip(
                            selected = session.paletteCategory == cat,
                            onClick = { viewModel.setEditorPaletteFilter(session.paletteQuery, cat) },
                            label = { Text(cat, fontSize = 11.sp) }
                        )
                    }
                }
                Text(
                    text = "Insertion Placement relative to '${selectedNode?.title ?: "end of screen"}':",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BuilderDropPlacement.entries.forEach { placement ->
                        val insideBlocked = placement == BuilderDropPlacement.INSIDE &&
                            selectedNode?.type != PluginNodeType.CONTAINER.id
                        FilterChip(
                            selected = insertPlacement == placement,
                            onClick = { insertPlacement = placement },
                            label = {
                                Text(
                                    text = if (insideBlocked) "${placement.label} (Select Container)" else placement.label,
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }
                val filteredPalette = PluginVisualEditorEngine.paletteItems.filter { item ->
                    (session.paletteCategory == "All" || item.category == session.paletteCategory) &&
                        (session.paletteQuery.isBlank() ||
                            item.title.contains(session.paletteQuery, ignoreCase = true) ||
                            item.description.contains(session.paletteQuery, ignoreCase = true))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredPalette.forEach { item ->
                        val dropBlockReason = remember(draft, selectedNode, insertPlacement, item) {
                            PluginVisualBuilderEngine.validateDropPlacement(
                                draft = draft,
                                movingNodeId = null,
                                targetNodeId = selectedNode?.nodeId,
                                placement = insertPlacement,
                                candidateNode = PluginNodeDef(
                                    nodeId = "probe",
                                    type = item.nodeType.id,
                                    title = item.defaultTitle,
                                    capabilityRequired = item.capabilityRequired
                                )
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.insertEditorPaletteItemRelative(item, selectedNode?.nodeId, insertPlacement) },
                            border = BorderStroke(
                                1.dp,
                                if (dropBlockReason == null) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(item.title, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            SanctuarySectionCard(
                title = if (session.mode == EditorCanvasMode.VISUAL_DRAG_DROP) {
                    "DRAG-AND-DROP CANVAS (HOLD & DRAG OR USE PLACEMENT CONTROLS)"
                } else {
                    "ACCESSIBLE OUTLINE / TREE (COMPLETE NON-DRAG EDITING)"
                }
            ) {
                if (orderedNodes.isEmpty()) {
                    Text(
                        text = "Canvas is empty — tap any block above to begin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    if (session.mode == EditorCanvasMode.ACCESSIBLE_OUTLINE) {
                        val opAvail = BuilderOutlineOp.entries
                            .filter { it != BuilderOutlineOp.SELECT }
                            .map { it to viewModel.getEditorOutlineOpAvailability(selectedNode?.nodeId, it) }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Outline Actions for: ${selectedNode?.title ?: "(Select a block below)"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    opAvail.forEach { (op, avail) ->
                                        OutlinedButton(
                                            onClick = {
                                                val id = selectedNode?.nodeId ?: return@OutlinedButton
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
                                            enabled = avail.enabled,
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(op.label, fontSize = 11.sp)
                                        }
                                    }
                                }
                                val disabledReasons = opAvail.filter { !it.second.enabled && !it.second.disabledReason.isNullOrBlank() }
                                if (disabledReasons.isNotEmpty()) {
                                    Text(
                                        text = "Unavailable here: " + disabledReasons.joinToString(" • ") {
                                            "${it.first.label}: ${it.second.disabledReason}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    orderedNodes.forEachIndexed { idx, node ->
                        val isSelected = node.nodeId == session.selectedNodeId
                        val depth = remember(orderedNodes, node.nodeId) {
                            (PluginVisualBuilderEngine.computeHierarchyDepthOfNode(nodeMap, node.nodeId) - 1).coerceAtLeast(0)
                        }
                        val isContainer = node.type == PluginNodeType.CONTAINER.id
                        var dragOffsetY by remember(node.nodeId, orderedNodes.size) { mutableFloatStateOf(0f) }
                        val spokenSummary = remember(node, idx, orderedNodes.size, depth) {
                            "Level $depth, ${PluginVisualEditorEngine.describeNodeForAccessibility(node, idx, orderedNodes.size)}"
                        }

                        if (isSelected && session.mode == EditorCanvasMode.VISUAL_DRAG_DROP) {
                            Text(
                                text = "▼ Insertion marker (${insertPlacement.label.uppercase()}) anchored here",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = (depth * 18).coerceAtMost(72).dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.selectEditorNode(node.nodeId) }
                                .then(
                                    if (session.mode == EditorCanvasMode.VISUAL_DRAG_DROP) {
                                        Modifier.pointerInput(node.nodeId, idx, orderedNodes.size) {
                                            detectDragGesturesAfterLongPress(
                                                onDragEnd = {
                                                    val stepShift = (dragOffsetY / 110f).roundToInt()
                                                    if (stepShift != 0) {
                                                        viewModel.moveEditorNodeToIndex(node.nodeId, idx + stepShift)
                                                    }
                                                    dragOffsetY = 0f
                                                },
                                                onDragCancel = { dragOffsetY = 0f },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffsetY += dragAmount.y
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
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                isContainer -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                if (isSelected) 2.dp else 1.dp,
                                when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isContainer -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            )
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
                                            if (isContainer) Icons.Default.Layers else Icons.Default.DragHandle,
                                            contentDescription = "Drag handle for ${node.title}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text(
                                            text = "L$depth",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(node.title.ifBlank { "(Untitled block)" }, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        val parentTag = node.parentId?.let { pid -> "Inside ${nodeMap[pid]?.title ?: pid} • " } ?: ""
                                        Text(
                                            text = "$parentTag${PluginNodeType.fromId(node.type)?.label ?: node.type} • ${node.capabilityRequired ?: "Display only"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    ) { Icon(Icons.Default.ArrowUpward, contentDescription = "Move ${node.title} up") }
                                    IconButton(
                                        onClick = { viewModel.moveEditorNodeByStep(node.nodeId, 1) },
                                        enabled = downAvail.enabled,
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) { Icon(Icons.Default.ArrowDownward, contentDescription = "Move ${node.title} down") }
                                    IconButton(
                                        onClick = { viewModel.duplicateEditorNode(node.nodeId) },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) { Icon(Icons.Default.ContentCopy, contentDescription = "Copy ${node.title}") }
                                    IconButton(
                                        onClick = {
                                            val impact = viewModel.getEditorDeleteImpact(node.nodeId)
                                            if (impact.hasWarnings) pendingDeleteImpact = impact
                                            else viewModel.deleteEditorNode(node.nodeId)
                                        },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) { Icon(Icons.Default.Delete, contentDescription = "Delete ${node.title}", tint = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
        }

        selectedNode?.let { sel ->
            item {
                val propertySpecs = remember(draft, sel) {
                    viewModel.getPropertySpecsForSelectedNode(sel)
                }
                PropertyFormInspectorCard(
                    node = sel,
                    specs = propertySpecs,
                    onApplyValues = { editedMap -> viewModel.applyEditorPropertyValues(sel.nodeId, editedMap) }
                )
            }
        }

        item {
            SanctuarySectionCard(title = "COMPONENTS, VARIABLES & GRAPH CONNECTIONS") {
                if (draft.components.isNotEmpty()) {
                    Text(
                        text = "Extracted Components (${draft.components.size}): ${draft.components.joinToString { it.name }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    HorizontalDivider()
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        PluginValueType.TEXT.id,
                        PluginValueType.ENUM.id,
                        PluginValueType.NUMBER.id,
                        PluginValueType.BOOLEAN.id
                    ).forEach { vt ->
                        FilterChip(selected = newVarType == vt, onClick = { newVarType = vt }, label = { Text(vt, fontSize = 11.sp) })
                    }
                }
                OutlinedButton(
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Add Typed Variable") }

                if (orderedNodes.size >= 2) {
                    HorizontalDivider()
                    Text("Connect Nodes (checked for cycles, depth & port type compatibility):", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        orderedNodes.take(6).forEach { n ->
                            FilterChip(
                                selected = connectFromId == n.nodeId,
                                onClick = { connectFromId = n.nodeId },
                                label = { Text("From: ${n.title.take(12)}", fontSize = 10.sp) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        orderedNodes.take(6).forEach { n ->
                            FilterChip(
                                selected = connectToId == n.nodeId,
                                onClick = { connectToId = n.nodeId },
                                label = { Text("To: ${n.title.take(12)}", fontSize = 10.sp) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                if (connectFromId.isNotBlank() && connectToId.isNotBlank()) {
                                    viewModel.connectEditorNodes(connectFromId, connectToId, connectType)
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Connect ($connectType)") }
                        FilterChip(
                            selected = connectType == PluginValueType.TEXT.id,
                            onClick = { connectType = if (connectType == PluginValueType.TEXT.id) PluginValueType.ENUM.id else PluginValueType.TEXT.id },
                            label = { Text("Type: $connectType") }
                        )
                    }
                }
            }
        }

        item {
            SanctuarySectionCard(title = "DETERMINISTIC PLUGIN SIMULATOR") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PluginSimulationPreset.entries.forEach { preset ->
                        Button(
                            onClick = { viewModel.runEditorSimulation(preset) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(preset.label, fontSize = 12.sp) }
                    }
                }
                simReport?.let { rep ->
                    Text(
                        text = "Preset: ${rep.preset.label} • Status: ${rep.simulatedActionStatus} • ${rep.simulatedActionMessage}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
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

    pendingDeleteImpact?.let { impact ->
        Dialog(onDismissRequest = { pendingDeleteImpact = null }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Confirm Delete: ${impact.nodeTitle}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    impact.warnings.forEach { w ->
                        Text("• $w", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                viewModel.deleteEditorNode(impact.nodeId)
                                pendingDeleteImpact = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Delete Block") }
                        OutlinedButton(
                            onClick = { pendingDeleteImpact = null },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Cancel") }
                    }
                }
            }
        }
    }

    showAddChildSheetForId?.let { containerId ->
        Dialog(onDismissRequest = { showAddChildSheetForId = null }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Child inside Container", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    PluginVisualEditorEngine.paletteItems.forEach { item ->
                        OutlinedButton(
                            onClick = {
                                viewModel.addEditorChildNode(containerId, item)
                                showAddChildSheetForId = null
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Add ${item.title}") }
                    }
                    OutlinedButton(
                        onClick = { showAddChildSheetForId = null },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Cancel") }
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
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (report.valid) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, if (report.valid) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (report.valid) "LIVE COMPATIBILITY: VALID" else "LIVE COMPATIBILITY: BLOCKED (${report.blockingErrors.size} error(s))",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (report.valid) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                )
                OutlinedButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(if (expanded) "Hide Metrics" else "All 12 Checks") }
            }

            Text(
                text = "Native: ${report.nativeSupport}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Preview: ${report.previewSupport}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (expanded || !report.valid || report.warnings.isNotEmpty()) {
                Text("Capabilities: ${report.requiredCapabilities.joinToString { it.id }.ifBlank { "none" }}", style = MaterialTheme.typography.labelSmall)
                if (report.undeclaredCapabilities.isNotEmpty() || report.deniedCapabilities.isNotEmpty()) {
                    Text(
                        text = "Undeclared: ${report.undeclaredCapabilities.joinToString().ifBlank { "none" }} • Denied: ${report.deniedCapabilities.joinToString().ifBlank { "none" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Text(
                    text = "Host Projections: ${report.hostProjectionsRequested.ifEmpty { listOf("none (Tier 1 clean)") }.joinToString()} • Host Commands: ${report.hostCommandsRequested.ifEmpty { listOf("none") }.joinToString()}",
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = "Storage Est: ${report.estimatedStorageBytes}/${report.storageQuotaBytes} B • Assets: ${report.assetBytes}/${report.maxAssetBytes} B • Pkg: ${report.estimatedPackageBytes}/${report.packageQuotaBytes} B",
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = "Nodes: ${report.nodeCount}/${report.maxNodeCount} • Max Depth: ${report.graphDepth}/${report.maxGraphDepth}",
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = "Accessibility: ${report.accessibilitySummary}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (report.accessibilityPassed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                )
            }

            if (report.blockingErrors.isNotEmpty()) {
                HorizontalDivider()
                Text("Tap any blocking error to inspect its block:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                report.blockingErrors.forEach { err ->
                    OutlinedButton(
                        onClick = { onClickIssue(err) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "[${err.code}] ${err.message}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                OutlinedButton(
                    onClick = onCopyErrors,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Validation Errors")
                }
            }

            if (report.warnings.isNotEmpty()) {
                report.warnings.forEach { warn ->
                    Text(
                        text = "[WARN ${warn.code}] ${warn.message}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.clickable { onClickIssue(warn) }
                    )
                }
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
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Allowed: ${spec.allowedValuesOrRange} • A11y: ${spec.accessibilityMeaning} • Impact: ${spec.capabilityImpact}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                when (spec.kind) {
                    BuilderPropertyFieldKind.ENUM_CHIPS, BuilderPropertyFieldKind.VARIABLE_PICKER -> {
                        if (spec.allowedValues.isEmpty()) {
                            Text("Declare a variable first in the section below.", style = MaterialTheme.typography.labelSmall)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                spec.allowedValues.forEach { option ->
                                    FilterChip(
                                        selected = currentVal == option,
                                        onClick = { formValues[spec.key] = option },
                                        label = { Text(option, fontSize = 11.sp) }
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
                                .clickable(role = Role.Switch) { formValues[spec.key] = if (isTrue) "false" else "true" },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (isTrue) "Enabled (true)" else "Disabled (false)", style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = isTrue,
                                onCheckedChange = { formValues[spec.key] = if (it) "true" else "false" }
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
                            OutlinedButton(
                                onClick = { formValues[spec.key] = (num - 4).coerceIn(range).toString() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("-4") }
                            Text("${num}dp", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            OutlinedButton(
                                onClick = { formValues[spec.key] = (num + 4).coerceIn(range).toString() },
                                modifier = Modifier.heightIn(min = 48.dp)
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
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
            HorizontalDivider()
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onApplyValues(formValues.toMap()) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Apply Properties")
            }
            OutlinedButton(
                onClick = { specs.forEach { formValues[it.key] = it.defaultValue } },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Defaults") }
            OutlinedButton(
                onClick = { specs.forEach { formValues[it.key] = it.currentValue } },
                modifier = Modifier.heightIn(min = 48.dp)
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
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Load .bloomdraft.json into Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
                }
                Text(
                    text = "Validates strict JSON/S2/v1 schema BEFORE opening. Invalid external drafts are rejected without overwriting your current studio draft.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { openLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Pick File") }
                    Button(
                        onClick = {
                            val res = onLoadJson(rawJson)
                            lastResult = res
                            if (res.accepted) onDismiss()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Draft Rejected (active studio draft unchanged):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            Text(failed.rejectionReason ?: "Invalid draft", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            OutlinedButton(
                                onClick = { onCopyErrors(failed.issues.joinToString("\n") { "[${it.code}] ${it.message}" }.ifBlank { failed.rejectionReason.orEmpty() }) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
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
    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onSaveToUri(uri)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Export Draft ($fileName)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
                }
                Text("Status: ${PluginVisualBuilderEngine.LOCAL_DRAFT_TRUST_BANNER}. Shareable with another AI for edits.", style = MaterialTheme.typography.labelSmall)
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Text(
                        text = rawJson.take(2_500) + if (rawJson.length > 2_500) "\n... (${rawJson.length - 2_500} more chars)" else "",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { saveLauncher.launch(fileName) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Save .bloomdraft.json") }
                    OutlinedButton(onClick = onCopy, modifier = Modifier.heightIn(min = 48.dp)) { Text("Copy") }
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
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (report.allPassed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error)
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
                        color = if (report.allPassed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                    )
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
                }

                report.gates.forEach { gate ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (gate.passed) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, if (gate.passed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    if (gate.passed) Icons.Default.CheckCircle else Icons.Default.Error,
                                    contentDescription = if (gate.passed) "Passed" else "Failed",
                                    tint = if (gate.passed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("${gate.gateNumber}. ${gate.name}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(gate.detail, style = MaterialTheme.typography.labelSmall)
                            gate.blockingIssues.firstOrNull()?.let { firstErr ->
                                Text(
                                    text = "Inspect [${firstErr.code}] ->",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable { onClickIssue(firstErr) }
                                )
                            }
                        }
                    }
                }

                if (report.allPassed) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onProceedExportZip, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Save .bloomplugin")
                        }
                        Button(onClick = onProceedStage, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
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
                .padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                        modifier = Modifier.semantics { heading() }
                    )
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Close") }
                }

                Text(
                    text = "File: ${preview.fileName} • Size: $kbText (${preview.byteSize} bytes • ${preview.lineCount} lines)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Privacy & Redaction Guard: ${if (preview.redactionPassed) "VERIFIED CLEAN" else "BLOCKED"}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(preview.privacyNotice, style = MaterialTheme.typography.labelSmall)
                    }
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
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = includeInstalledMeta,
                        onCheckedChange = {
                            includeInstalledMeta = it
                            onRegenerate(promptText, it, attachedPluginId)
                        }
                    )
                }

                if (installedPlugins.isNotEmpty()) {
                    Text(
                        text = "Optionally attach one plugin's package files (never its stored records):",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = attachedPluginId == null,
                            onClick = {
                                attachedPluginId = null
                                onRegenerate(promptText, includeInstalledMeta, null)
                            },
                            label = { Text("None", fontSize = 11.sp) }
                        )
                        installedPlugins.forEach { rec ->
                            FilterChip(
                                selected = attachedPluginId == rec.pluginId,
                                onClick = {
                                    attachedPluginId = rec.pluginId
                                    onRegenerate(promptText, includeInstalledMeta, rec.pluginId)
                                },
                                label = { Text("${rec.displayName} v${rec.activeVersion}", fontSize = 11.sp) }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { onRegenerate(promptText, includeInstalledMeta, attachedPluginId) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Update Preview with Request & Options")
                }

                Text("Included:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                preview.includedSummary.forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.labelSmall)
                }
                Text("Strictly Excluded:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                preview.excludedSummary.forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.labelSmall)
                }

                Text("Markdown Preview:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 200.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        Text(
                            text = preview.markdownContent.take(6_000) + if (preview.markdownContent.length > 6_000) "\n\n... (${preview.markdownContent.length - 6_000} more characters in saved file) ..." else "",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { saveMarkdownLauncher.launch(preview.fileName) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save .md File")
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(preview.markdownContent))
                            onRegenerate(promptText, includeInstalledMeta, attachedPluginId)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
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
                .padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Close") }
                }

                Text(
                    text = "Text files only (.json, .md, .txt, static .svg). Cairn validates against S2/v1 rules first, computes real SHA-256 checksums, and marks the package local and unsigned.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { openDraftLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Choose .bloomdraft.json")
                    }
                    Button(
                        onClick = { onValidateText(draftText) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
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
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(warnMsg, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (res.valid) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(
                            1.dp,
                            if (res.valid) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                        ),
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
                                    color = MaterialTheme.colorScheme.error
                                )
                                res.issues.filter { it.severity == "error" }.forEach { err ->
                                    Text(
                                        text = "• [${err.code}] ${err.message}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onCopyErrors(res.copyableErrorText) },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy errors")
                                }
                            } else {
                                Text(
                                    text = "${res.displayName} (v${res.version}) • ${res.layoutType}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Plugin ID: ${res.pluginId} • Trust: LOCAL & UNSIGNED (${res.signatureLabel})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Data Summary: ${res.dataEffectSummary} • Storage Namespace: ${res.storageNamespace} (${res.storageQuotaBytes} B max)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = "Capabilities Requested: ${res.requestedCapabilities.joinToString().ifBlank { "none" }} • Slots: ${res.targetSlots.joinToString()}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = "Checksums Generated After Validation: ${res.generatedSha256Sums.size} file(s) hashed • Manifest SHA-256: ${res.manifestSha256.take(16)}...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                res.issues.filter { it.severity == "warning" && it.code != "OLDER_CONTEXT_VERSION" }.forEach { warn ->
                                    Text("• [${warn.code}] ${warn.message}", style = MaterialTheme.typography.labelSmall)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = onOpenInBuilder,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Text("Open in Builder")
                                    }
                                    Button(
                                        onClick = onStageDraft,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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


